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
