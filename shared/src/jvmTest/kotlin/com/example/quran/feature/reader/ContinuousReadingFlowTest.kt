package com.example.quran.feature.reader

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.swipeDown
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

    @Test
    fun theHeaderOfTheNextSurahCanBeOpenedForItsFacts() {
        runApp(barStaysStore(), ready = "1. Al-Faatiha", startRoutes = parseStartRoute("reader:1:1")) {
            // Surah 1 is its header and seven ayat, so the header of surah 2 is the ninth item of the list.
            onAllNodes(hasScrollAction())[0].performScrollToIndex(8)
            assertShown("2. Al-Baqara")

            // The header of the surah that came in is the one that can be pressed and holds its name without the number (the bar, which opens "Go to a surah", says the number as well).
            onNode(hasClickAction() and hasText("Al-Baqara", substring = true) and !hasText("2. Al-Baqara")).performClick()

            assertShown("Revealed in")
        }
    }

    @Test
    fun theReaderOpenedInTheLastSurahStopsThere() {
        runApp(barStaysStore(), ready = "114. An-Naas", startRoutes = parseStartRoute("reader:114:1")) {
            repeat(5) { onAllNodes(hasScrollAction())[0].performTouchInput { swipeUp() } }

            assertShown("114. An-Naas")
        }
    }

    /** Benefit 9/10: the previous surah has 287 list items; checking a real backwards gesture catches lost anchors and wrong saved references. */
    @Test
    fun anEarlierSurahCanBeReadAndSavedWithoutLeavingTheReader() {
        val store = barStaysStore()
        runApp(store, ready = "3. Aal-i-Imraan", startRoutes = parseStartRoute("reader:3:1")) {
            assertShown("3. Aal-i-Imraan")
            // A premature scroll request used to clamp to the old last item: its bar still said surah 3, but the opening card was gone.
            assertShown("Facts about this surah ›")
            onAllNodes(hasScrollAction())[0].performTouchInput { swipeDown() }
            waitForIdle()
            assertShown("2. Al-Baqara")
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.lastPosition?.surah == 2 }
            assertTrue(swipeUntilShown("3. Aal-i-Imraan", swipes = 8), "forward reading did not return to the opened surah")
        }
    }
}
