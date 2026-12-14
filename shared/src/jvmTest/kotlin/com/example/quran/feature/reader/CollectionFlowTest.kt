package com.example.quran.feature.reader

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The reader's collections (feature P2): an ayah or a run put in one or several, a new one made on the spot, the Collections page with a page for
 * each collection (rename, delete after a question, take a place out, open the reader there). The names are the reader's own, never Quran text.
 */
@OptIn(ExperimentalTestApi::class)
class CollectionFlowTest : FlowTest() {
    private fun collections() = runBlocking { personalData.collections().first() }

    private val ayah34 = SavedPassage(AyahRef(2, 34))

    private fun SkikoComposeUiTest.holdFirstAyah() {
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[0].performTouchInput { longClick() }
        assertShown("Ayah 34")
    }

    @Test
    fun aCollectionMadeFromTheActionsHoldsTheAyahAndLaterAyahsCanJoinIt() = runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
        holdFirstAyah()
        onNodeWithText("Add to a collection").performClick()
        assertShown("You have no collection yet. Name the first one below.")
        onNodeWithText("Create").assertIsNotEnabled()

        onNodeWithContentDescription("Name a new collection").performTextInput("Patience")
        onNodeWithText("Create").performClick()

        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { collections().singleOrNull()?.passages == listOf(ayah34) }
        assertEquals("Patience", collections().single().name)
        // The sheet stays open and shows the new collection as checked, with one place in it.
        assertShown("1 place")
    }

    @Test
    fun anExistingCollectionIsCheckedAndUncheckedByATap() {
        val made = runBlocking { personalData.addCollection("Patience") }
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            holdFirstAyah()
            onNodeWithText("Add to a collection").performClick()
            assertShown("Nothing in it yet")

            onNodeWithText("Patience").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { collections().single().passages == listOf(ayah34) }
            assertShown("1 place")

            onNodeWithText("Patience").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { collections().single().passages.isEmpty() }
            assertEquals(made.id, collections().single().id)
        }
    }

    // With collections already made the field for a name does not stand under the list: it opens from "New collection" and closes once the collection is made.
    @Test
    fun withCollectionsAlreadyMadeTheNameFieldOpensFromNewCollection() {
        runBlocking { personalData.addCollection("Patience") }
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            holdFirstAyah()
            onNodeWithText("Add to a collection").performClick()
            assertShown("Patience")
            assertNotDescribed("Name a new collection")

            onNodeWithText("New collection").performClick()
            onNodeWithContentDescription("Name a new collection").performTextInput("For my mother")
            onNodeWithText("Create").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { collections().map { it.name } == listOf("Patience", "For my mother") }
            assertEquals(listOf(ayah34), collections().last().passages)
            assertShown("New collection")
            assertNotDescribed("Name a new collection")
        }
    }

    @Test
    fun theActionsSayHowManyCollectionsHoldTheAyah() {
        runBlocking {
            val one = personalData.addCollection("One")
            val two = personalData.addCollection("Two")
            personalData.addToCollection(one.id, ayah34)
            personalData.addToCollection(two.id, ayah34)
        }
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            holdFirstAyah()
            assertShown("In 2 collections")
        }
    }

    @Test
    fun aChosenRunCanBePutInACollectionFromTheRangeBar() {
        runBlocking { personalData.addCollection("For my teacher") }
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            holdFirstAyah()
            onNodeWithText("Choose a range from here").performClick()
            assertShown("Collect")

            onNodeWithText("Collect").performClick()
            assertShown("Al-Baqara ayah 34")
            onNodeWithText("For my teacher").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { collections().single().passages == listOf(ayah34) }
        }
    }

    @Test
    fun theCollectionsPageListsThemAndMakesANewOne() {
        runBlocking {
            val made = personalData.addCollection("Patience")
            personalData.addToCollection(made.id, ayah34)
            personalData.addToCollection(made.id, SavedPassage(AyahRef(18, 10)))
        }
        runApp(newStore(), ready = "Collections", startRoutes = parseStartRoute("collections")) {
            assertShown("Patience")
            assertShown("2 places")

            // The field for a name opens with the plus on top, and closes again once the collection is made.
            onNodeWithContentDescription("New collection").performClick()
            onNodeWithContentDescription("Name of the collection").performTextInput("For my mother")
            onNodeWithText("Create").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { collections().map { it.name } == listOf("Patience", "For my mother") }
            assertShown("Nothing in it yet")
        }
    }

    @Test
    fun theMainMenuLeadsToTheCollectionsPageWhichSaysSoWhenThereAreNone() = runApp(newStore()) {
        backToMainMenu()
        onNodeWithText("Collections").performScrollTo().performClick()
        assertShown("No collections yet")
        assertShown("Name your first collection, or hold an ayah while you read and choose Add to a collection.")
    }

    @Test
    fun aCollectionPageListsItsPlacesOpensTheReaderAndTakesAPlaceOut() {
        runBlocking {
            val made = personalData.addCollection("Patience")
            personalData.addToCollection(made.id, ayah34)
            personalData.addToCollection(made.id, SavedPassage(AyahRef(18, 10), AyahRef(18, 12)))
        }
        runApp(newStore(), ready = "Collections", startRoutes = parseStartRoute("collections")) {
            onNodeWithText("Patience").performClick()
            assertShown("Ayah 34 of 286")
            assertShown("Ayat 10 to 12 of 110")

            onNodeWithText("Ayah 34 of 286", useUnmergedTree = true).performTouchInput { longClick() }
            onNodeWithText("Remove").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { collections().single().passages == listOf(SavedPassage(AyahRef(18, 10), AyahRef(18, 12))) }
            assertEquals(0, onAllNodesWithText("Ayah 34 of 286").size)

            onNodeWithText("Ayat 10 to 12 of 110").performClick()
            assertShown("18. Al-Kahf")
        }
    }

    @Test
    fun aCollectionIsRenamedAndDeletedOnlyAfterTheQuestion() {
        runBlocking { personalData.addCollection("Patience") }
        runApp(newStore(), ready = "Collections", startRoutes = parseStartRoute("collections")) {
            onNodeWithText("Patience").performClick()

            onNodeWithText("Rename").performClick()
            onNodeWithContentDescription("Name of the collection").performTextInput(" and trust")
            onNodeWithText("Save name").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { collections().single().name == "Patience and trust" }

            onNodeWithContentDescription("Delete this collection").performClick()
            assertShown("Delete this collection?")
            onNodeWithText("Keep").performClick()
            assertEquals(1, collections().size)

            onNodeWithContentDescription("Delete this collection").performClick()
            onNodeWithText("Delete").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { collections().isEmpty() }
            // The page of a collection that is gone leaves by itself, back to the list.
            assertShown("No collections yet")
            assertShown("Name your first collection, or hold an ayah while you read and choose Add to a collection.")
        }
    }
}
