package com.example.quran.feature.reader

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.quran.FlowTest
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertTrue

/** The reader that runs on from the end of a surah into the next one without a stop (R12). Only titles and numbers are looked at. */
@OptIn(ExperimentalTestApi::class)
class ContinuousReadingFlowTest : FlowTest() {
    // These look at the bar that names the surah in view while the reader scrolls on, so the capsules must not step away (the focus mode is on unless the reader turns it off, 2026-12-11).
    private fun barStaysStore() = newStore().also { runBlocking { it.saveSettings(ReadingSettings(focusMode = false)) } }

    // Swipes the list up until [title] is on screen or the swipes run out.
    private fun SkikoComposeUiTest.swipeUntilShown(title: String, swipes: Int = 40): Boolean {
        repeat(swipes) {
            if (onAllNodesWithText(title).isNotEmpty()) return true
            onAllNodes(hasScrollAction())[0].performTouchInput { swipeUp() }
            waitForIdle()
        }
        return onAllNodesWithText(title).isNotEmpty()
    }

    @Test
    fun scrollingPastTheEndOfASurahCarriesOnIntoTheNextAndTheBarNamesIt() {
        runApp(barStaysStore(), ready = "1. Al-Faatiha", startRoutes = parseStartRoute("reader:1:1")) {
            assertShown("1. Al-Faatiha")

            // The header of the next surah comes after the last ayah of this one, in the same list.
            assertTrue(swipeUntilShown("2. Al-Baqara"), "the bar never named the next surah")
        }
    }

    @Test
    fun theSavedPlaceFollowsTheListIntoTheNextSurah() {
        val store = barStaysStore()
        runApp(store, ready = "1. Al-Faatiha", startRoutes = parseStartRoute("reader:1:1")) {
            assertTrue(swipeUntilShown("2. Al-Baqara"))

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.lastPosition?.surah == 2 }
        }
    }
}
