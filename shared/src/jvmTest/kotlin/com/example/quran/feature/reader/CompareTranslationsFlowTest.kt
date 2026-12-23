package com.example.quran.feature.reader

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import com.example.quran.testing.AssetFiles
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

/** One ayah in every bundled translation (S2): each translation is shown exactly as imported, under its own language and translator. */
@OptIn(ExperimentalTestApi::class)
class CompareTranslationsFlowTest : FlowTest() {
    // The text of 2:34 in one imported translation file. The files are read here, nothing is typed.
    private fun imported(id: String): String =
        AssetFiles.file("Translations/Tanzil/$id.txt").readLines(Charsets.UTF_8).first { it.startsWith("2|34|") }.substringAfter("2|34|")

    private fun SkikoComposeUiTest.holdTheFirstAyah() =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[0].performTouchInput { longClick() }

    @Test
    fun theHeldAyahIsShownInEveryTranslationAsImported() {
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(translationId = "en.sahih")) }
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            holdTheFirstAyah()
            onNodeWithText("Compare translations").performClick()
            assertShown("Translations of ayah 34")
            assertShown("English · Rowwad Translation Center")
            assertShown("English · Saheeh International")
            assertShown("German · Abu Rida")
            // The English one is also under the Arabic in the reader, so the sheet makes it appear twice.
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText(imported("de.aburida")).isNotEmpty() && onAllNodesWithText(imported("ur.jalandhry")).isNotEmpty() }
            assertTrue(onAllNodesWithText(imported("en.sahih")).size >= 2, "the sheet does not show the English translation as imported")
        }
    }
}
