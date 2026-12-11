package com.example.quran.feature.settings

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.settings.ReaderLayout
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.assertEquals
import kotlin.test.Test

/**
 * The sheet that opens over the reader from "Aa" (R4): three tabs by kind of choice (Text, Theme, View), each with the controls of its topics, and at the foot the way to all the settings, in place under every tab.
 * What is set once and not while reading is not in it.
 */
@OptIn(ExperimentalTestApi::class)
class ReadingSheetFlowTest : FlowTest() {
    private fun runSheet(store: com.example.quran.core.settings.SettingsStore = newStore(), flow: SkikoComposeUiTest.() -> Unit) =
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            onNodeWithContentDescription("Change how the Quran is shown").performClick()
            assertShown("How you read")
            flow()
        }

    @Test
    fun itHasThreeTabsAndOpensOnTheTextChoices() = runSheet {
        assertShown("Text")
        assertShown("Theme")
        assertShown("View")
        assertShown("Arabic size")
        assertShown("Translation size")
        assertShown("All settings")
        // The choices that are made once are in the settings, not in the sheet.
        assertMissing("Reciter")
        assertMissing("Keep the screen on while reading")
        assertMissing("Show between and under the ayat")
    }

    @Test
    fun theThemeTabHoldsTheThemesAndTheBackgroundAndAChoiceIsSaved() {
        val store = newStore()
        runSheet(store) {
            onNodeWithText("Theme").performClick()

            assertShown("Always light")
            assertShown("Follow the phone")
            assertShown("Background")
            assertMissing("Arabic size")
            onNodeWithText("Night").performScrollTo().performClick()
            // The app follows the phone from the start, so a palette for a dark phone is its dark face, and the light face stays one of the same look.
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.darkTheme == AppTheme.Night }
            assertEquals(AppTheme.Light, runBlocking { store.load() }.settings.lightTheme)
        }
    }

    @Test
    fun theViewTabHoldsTheLayoutAndTheTranslationAndAChoiceIsSaved() {
        val store = newStore()
        runSheet(store) {
            onNodeWithText("View").performClick()

            assertShown("Stacked")
            assertShown("Translation language")
            assertShown("Translator")
            onNodeWithText("Arabic").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.layout == ReaderLayout.ArabicOnly }
        }
    }

    @Test
    fun theWayToAllSettingsStaysInPlaceUnderEveryTabAndOpensTheSettings() = runSheet {
        onNodeWithText("Theme").performClick()
        assertShown("All settings")
        onNodeWithText("View").performClick()
        assertShown("All settings")

        onNodeWithText("All settings").performClick()

        // The sheet closes behind the choice and the settings open, with the way to the page that holds all the reading choices.
        assertShown("All the reading choices on one page")
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("How you read").isEmpty() }
    }
}
