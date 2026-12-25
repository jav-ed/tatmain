package com.example.quran.feature.reader.actions

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Choosing a run of ayat from the actions of an ayah, saving it, sharing it, and finding it again on the Saved ayat page (P1). */
@OptIn(ExperimentalTestApi::class)
class RangeFlowTest : FlowTest() {
    // The ayat of the reader are the ones with a long click, so the n-th of them is the n-th ayah in view: the one the reader opened at, then the next ones.
    private fun SkikoComposeUiTest.ayah(index: Int) = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[index]

    private fun SkikoComposeUiTest.startChoosingFromTheFirstAyah() {
        ayah(0).performTouchInput { longClick() }
        onNodeWithText("Choose a range from here").performClick()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Choose a range from here").isEmpty() }
    }

    @Test
    fun aRunIsChosenByTappingTheLastAyahAndSavedWithOneTap() {
        val store = newStore()
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            startChoosingFromTheFirstAyah()
            // One ayah is chosen at first, and the bar says what to do next.
            assertShown("Ayah 34")
            assertShown("Al-Baqara. Tap the last ayah of the range.")

            // The third ayah starts near the bottom edge and runs on below the screen, so the middle of it is out of reach of a tap until the list is scrolled to it.
            onNodeWithTag("reader-ayah-2:36").performScrollTo().performClick()
            assertShown("Ayat 34 to 36")
            // A later tap moves the end, it does not add a second run. The list has moved on, so the ayah is found by its tag and not by its place in the list.
            onNodeWithTag("reader-ayah-2:35").performClick()
            assertShown("Ayat 34 to 35")

            onNodeWithText("Save").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { personalData.savedPassages() }.isNotEmpty() }
            assertEquals(setOf(SavedPassage(AyahRef(2, 34), AyahRef(2, 35))), runBlocking { personalData.savedPassages() })
            // Saving ends the choosing.
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Ayat 34 to 35").isEmpty() }
        }
    }

    @Test
    fun holdingAnAyahOfASavedRunOffersToRemoveTheWholeRun() {
        val store = newStore()
        runBlocking { personalData.replaceSavedPassages(setOf(SavedPassage(AyahRef(2, 34), AyahRef(2, 36)))) }
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            ayah(1).performTouchInput { longClick() }
            onNodeWithText("Remove ayat 34 to 36 from saved ayat").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { personalData.savedPassages() }.isEmpty() }
        }
    }

    @Test
    fun cancellingLeavesNothingSaved() {
        val store = newStore()
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            startChoosingFromTheFirstAyah()
            ayah(1).performClick()
            assertShown("Ayat 34 to 35")

            onNodeWithContentDescription("Cancel choosing a range").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Ayat 34 to 35").isEmpty() }
        }
        assertEquals(emptySet(), runBlocking { personalData.savedPassages() })
    }

    @Test
    fun aSharedRunIsTheImportedArabicOfEachAyahAndNamesTheWholeRun() {
        val shared = mutableListOf<String>()
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), shareText = { shared += it }) {
            // The translation is read in the background, and a text shared before it is there has no translation in it.
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Loading the translation…").isEmpty() }
            startChoosingFromTheFirstAyah()
            ayah(1).performClick()
            assertShown("Ayat 34 to 35")

            onNodeWithText("Share").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { shared.isNotEmpty() }
        }

        // The Arabic of both ayat is the imported text, as it is, and the place names the run. The files are read here, nothing is typed.
        val imported = File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-uthmani.txt").readLines(Charsets.UTF_8)
        fun arabic(ayah: Int) = imported.first { it.startsWith("2|$ayah|") }.substringAfter("2|$ayah|")
        val text = shared.single()
        assertTrue(text.startsWith(arabic(34)), "the shared text does not start with the imported Arabic of 2:34")
        assertTrue(text.contains("\n\n" + arabic(35)), "the imported Arabic of 2:35 is not the next ayah of the shared text")
        assertTrue(text.contains("\nAl-Baqara 2:34-35\n"), "the place of the run is missing")
        assertTrue(text.contains("Arabic text: Tanzil Project, tanzil.net"), "the credit line is missing")
        assertTrue(text.contains("\nTranslation: "), "the translation credit is missing")
    }

    @Test
    fun theSavedAyahsPageListsARunAndOpensTheReaderAtItWithTheRunMarked() {
        val store = newStore()
        runBlocking { personalData.replaceSavedPassages(setOf(SavedPassage(AyahRef(2, 5), AyahRef(2, 9)), SavedPassage(AyahRef(18, 10)))) }
        runApp(store, ready = "Saved ayat", startRoutes = parseStartRoute("saved")) {
            assertShown("Ayat 5 to 9 of 286")
            assertShown("Ayah 10 of 110")

            onNodeWithText("Ayat 5 to 9 of 286", substring = true).performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("2. Al-Baqara").isNotEmpty() }
        }
    }

    @Test
    fun holdingARunAndChoosingRemoveTakesTheWholeRunOutOfTheSavedAyahs() {
        val store = newStore()
        runBlocking { personalData.replaceSavedPassages(setOf(SavedPassage(AyahRef(2, 5), AyahRef(2, 9)), SavedPassage(AyahRef(18, 10)))) }
        runApp(store, ready = "Saved ayat", startRoutes = parseStartRoute("saved")) {
            onNodeWithText("Ayat 5 to 9 of 286", useUnmergedTree = true).performTouchInput { longClick() }
            onNodeWithText("Remove").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { personalData.savedPassages() }.size == 1 }
            assertMissing("Ayat 5 to 9 of 286")
            assertEquals(setOf(SavedPassage(AyahRef(18, 10))), runBlocking { personalData.savedPassages() })
        }
    }
}
