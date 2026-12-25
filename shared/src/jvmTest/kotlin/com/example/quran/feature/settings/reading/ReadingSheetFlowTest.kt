package com.example.quran.feature.settings.reading

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.settings.ReaderLayout
import com.example.quran.core.settings.SettingsStore
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test

/** The full page from Aa keeps the reader underneath. Font choices return to Text and changes persist. */
@OptIn(ExperimentalTestApi::class)
class ReadingSheetFlowTest : FlowTest() {
    private fun runAppearance(store: SettingsStore = newStore(), flow: SkikoComposeUiTest.() -> Unit) =
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            onNodeWithContentDescription("Change how the Quran is shown").performClick()
            assertShown("How you read")
            flow()
        }

    @Test
    fun layoutAndTranslationsAreSeparateAndAChoiceIsSaved() {
        val store = newStore()
        runAppearance(store) {
            onNodeWithText("Layout").performClick()

            assertShown("Stacked")
            assertShown("Line spacing")
            assertMissing("Translation language")
            onNodeWithText("Roomy").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.lineSpacing.displayName == "Roomy" }
            onNodeWithText("Arabic").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.layout == ReaderLayout.ArabicOnly }
            onNodeWithText("Translations").performClick()
            assertShown("Translation language")
            assertShown("English · Rowwad Translation Center")
        }
    }
}
