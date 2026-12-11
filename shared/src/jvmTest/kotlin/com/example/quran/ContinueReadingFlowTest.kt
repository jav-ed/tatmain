package com.example.quran

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.core.model.AyahRef
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test

/**
 * The card of the main menu takes the reader back to where they stopped (P3), and the All surahs page no longer has a row for it. The card itself (its words and where it leads)
 * is tested with the rest of the main menu in `MainMenuFlowTest`. Only names and numbers are looked at.
 */
@OptIn(ExperimentalTestApi::class)
class ContinueReadingFlowTest : FlowTest() {
    @Test
    fun theQuranPageHasNoRowToContinueFromBecauseTheMenuCardIsTheWayBack() {
        val store = newStore()
        runBlocking { store.savePosition(AyahRef(18, 10)) }
        runApp(store) {
            assertShown("Al-Faatiha")
            assertMissing("Continue reading")
        }
    }

    @Test
    fun theTypedPlaceGivesWayToTheResultsAndTheMenuCardStaysOnTheMenu() {
        val store = newStore()
        runBlocking { store.savePosition(AyahRef(18, 10)) }
        runApp(store) {
            searchSurahs("2:34")

            assertShown("Ayah 34 of 286")
            assertMissing("Continue reading")
        }
    }

    @Test
    fun comingBackFromTheReaderTheCardNamesTheAyahTheReaderReached() {
        val store = newStore()
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            // The place is saved once the list has stood still for a moment, and the card follows it.
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.lastPosition == AyahRef(2, 34) }

            // Back to the All surahs page, and from it to the main menu.
            onNodeWithContentDescription("Back").performClick()
            backToMainMenu()

            assertShown("Continue reading · ayah 34 of 286")
            onNodeWithText("Continue reading · ayah 34 of 286").performClick()
            assertShown("2. Al-Baqara")
        }
    }
}
