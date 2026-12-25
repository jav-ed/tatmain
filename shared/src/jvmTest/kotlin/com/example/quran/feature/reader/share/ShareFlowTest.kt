package com.example.quran.feature.reader.share

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.navigation.parseStartRoute
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Sharing an ayah from the actions that open when it is held (P8). The shared text is compared with the imported file, never typed. */
@OptIn(ExperimentalTestApi::class)
class ShareFlowTest : FlowTest() {
    private fun SkikoComposeUiTest.holdFirstAyah() {
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[0].performTouchInput { longClick() }
    }

    @Test
    fun sharingHandsTheArabicAndTheCreditToTheShareSheetAndClosesTheActions() {
        val shared = mutableListOf<String>()
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), shareText = { shared += it }) {
            holdFirstAyah()
            onNodeWithText("Share").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { shared.isNotEmpty() }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Share").isEmpty() }
        }

        val text = shared.single()
        // The place the text names is the ayah that was held, and the Arabic at the start is that ayah of the imported file, as it is.
        val ayah = Regex("\nAl-Baqara 2:(\\d+)\n").find(text)!!.groupValues[1].toInt()
        val imported = File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-uthmani.txt").readLines(Charsets.UTF_8)
            .first { it.startsWith("2|$ayah|") }.substringAfter("2|$ayah|")
        assertTrue(text.startsWith(imported), "the shared text does not start with the imported Arabic of 2:$ayah")
        assertTrue(text.contains("Arabic text: Tanzil Project, tanzil.net"), "the credit line is missing")
    }

    @Test
    fun theSharedTextCarriesTheChosenTranslationAndItsCredit() {
        val shared = mutableListOf<String>()
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), shareText = { shared += it }) {
            // The translation is read in the background, and a text shared before it is there has no translation in it.
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Loading the translation…").isEmpty() }
            holdFirstAyah()
            onNodeWithText("Share").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { shared.isNotEmpty() }
        }

        // The chosen translation is part of it once it is loaded, and the line after it names the translation and where it comes from.
        assertTrue(shared.single().contains("\nTranslation: "), "the translation credit is missing")
        assertTrue(shared.single().contains(", QuranEnc.com, version "), "the source of the translation is missing")
    }

    @Test
    fun withoutAShareSheetOnThePlatformThereIsNoShareAction() {
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            holdFirstAyah()

            assertShown("Copy with reference")
            assertEquals(0, onAllNodesWithText("Share").size)
        }
    }
}
