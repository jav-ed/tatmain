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
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The transliteration in the reader (feature S9): its underlined and bold letters are drawn and its tags never printed, so the text on screen
 * and the text that is shared are the file's own letters. Everything is compared with the imported file, nothing is typed.
 */
@OptIn(ExperimentalTestApi::class)
class TransliterationFlowTest : FlowTest() {
    private val tags = Regex("</?(u|b|i|strong)>", RegexOption.IGNORE_CASE)

    // The line of 2:34 in the imported file, and the same line without its tags.
    private val imported = File(System.getProperty("quran.assets.dir"), "Translations/Tanzil/en.transliteration.txt").readLines(Charsets.UTF_8)
        .first { it.startsWith("2|34|") }.substringAfter("2|34|")
    private val letters = imported.replace(tags, "")

    private fun storeWithTransliteration() = newStore().also { runBlocking { it.saveSettings(ReadingSettings(translationId = "en.transliteration")) } }

    private fun SkikoComposeUiTest.holdFirstAyah() {
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))[0].performTouchInput { longClick() }
    }

    @Test
    fun theLettersAreOnScreenAndNoTagIsPrinted() {
        assertTrue("<" in imported, "the line should carry markup, or this test proves nothing")
        runApp(storeWithTransliteration(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            assertShown(letters)
            assertEquals(0, onAllNodes(androidx.compose.ui.test.hasText("<u>", substring = true)).fetchSemanticsNodes().size, "a tag is printed")
            assertEquals(0, onAllNodes(androidx.compose.ui.test.hasText("</", substring = true)).fetchSemanticsNodes().size, "a closing tag is printed")
        }
    }

    @Test
    fun theSharedTextHasTheLettersAndNoTags() {
        val shared = mutableListOf<String>()
        runApp(storeWithTransliteration(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), shareText = { shared += it }) {
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Loading the translation…").isEmpty() }
            holdFirstAyah()
            onNodeWithText("Share").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { shared.isNotEmpty() }
        }

        val text = shared.single()
        assertTrue(letters in text, "the letters of the transliteration are not in the shared text")
        assertTrue("<u>" !in text && "</U>" !in text && "<b>" !in text, "a tag is in the shared text")
    }

    @Test
    fun theCompareSheetDrawsItToo() {
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            holdFirstAyah()
            onNodeWithText("Compare translations").performClick()
            assertShown("English · Transliteration")
            assertShown(letters)
        }
    }
}
