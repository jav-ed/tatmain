package com.example.quran.feature.settings.reading

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.settings.ReaderLayout
import com.example.quran.core.settings.SettingsStore
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.assertEquals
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
    fun theFourTabsOpenOnSizesAndFonts() = runAppearance {
        assertShown("Text")
        assertShown("Theme")
        assertShown("Layout")
        assertShown("Translations")
        assertMissing("Line spacing")
        assertShown("Translation font")
        assertShown("Arabic size")
        assertShown("Translation size")
        assertDescribed("All settings")
        // The choices that are made once are in the settings, outside Aa.
        assertMissing("Reciter")
        assertMissing("Keep the screen on while reading")
        assertMissing("Show between and under the ayat")
    }

    @Test
    fun fontSelectionReturnsToTextAndBackKeepsTheReadingPlace() {
        val store = newStore()
        runAppearance(store) {
            onNodeWithText("Translation font").performScrollTo().performClick()
            onNodeWithText("Newsreader").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.translationFont.name == "Newsreader" }
            systemBack()
            assertShown("How you read")
            assertShown("Newsreader")
            onNodeWithContentDescription("Back").performClick()
            assertShown("2. Al-Baqara")
        }
    }

    @Test
    fun theThemeTabHoldsTheThemesAndTheBackgroundAndAChoiceIsSaved() {
        val store = newStore()
        runAppearance(store) {
            onNodeWithText("Theme").performClick()

            assertShown("Light papers")
            assertShown("Change with the phone")
            assertShown("Background")
            assertMissing("Arabic size")
            onNodeWithContentDescription("Night").performScrollTo().performClick()
            // The app follows the phone from the start, so a palette for a dark phone is its dark face, and the light face stays one of the same look.
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.darkTheme == AppTheme.Night }
            assertEquals(AppTheme.Light, runBlocking { store.load() }.settings.lightTheme)
        }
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

    @Test
    fun theWayToAllSettingsStaysInPlaceUnderEveryTabAndOpensTheSettings() = runAppearance {
        onNodeWithText("Theme").performClick()
        assertDescribed("All settings")
        onNodeWithText("Layout").performClick()
        assertDescribed("All settings")

        onNodeWithContentDescription("All settings").performClick()

        // The settings open, with the way to the page that holds all the reading choices.
        assertShown("All reading settings")
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("How you read").isEmpty() }
    }
}
