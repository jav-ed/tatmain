package com.example.quran.feature.home

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.quran.FlowTest
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.home.HomeContent
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.time.JavaZonedClock
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/**
 * The home as a reader meets it (Project_Manag/Docs/Design/Home/linker_Home.md): the app opens on it, the corner button leads to the page of all features and the pill back, a slide
 * brings what the reader chose for that direction (by a finger or by a tap on the arrow at its edge), the home teaches until a finger has slid it once, and the choices are made and kept on the pages of the settings. A clock that stands still
 * gives the same date on every machine.
 */
@OptIn(ExperimentalTestApi::class)
class HomeFlowTest : FlowTest() {
    // Friday 9 October 2026 at 12:30 UTC: 28 Rabi' al-Thani 1448 by Umm al-Qura.
    private val friday = JavaZonedClock(now = { Instant.parse("2026-10-09T12:30:00Z").epochSeconds })

    private fun storeWith(home: HomeSettings) = newStore().also { runBlocking { it.home.save(home) } }

    private val seen = HomeSettings(hintSeen = true)

    @Test
    fun theAppOpensOnTheHomeWithTheDayAndTheLineThatAsksForAPlace() = runApp(storeWith(seen), ready = "Overview", startRoutes = null, zonedClock = friday) {
        // The figure, the month and the year are one date for a screen reader: the day is told in one sentence.
        assertDescribed("28 Rabi' al-Thani 1448, Friday, 9 October")
        assertShown("Choose a place for the prayer times")
        assertDescribed("Overview")
    }

    @Test
    fun theDropLeadsToAllFeaturesAndTheHomeButtonBringsTheReaderBack() = runApp(storeWith(seen), ready = "Overview", startRoutes = null) {
        onNodeWithContentDescription("Overview").performClick()
        assertShown("All surahs")
        assertDescribed("Home")

        onNodeWithContentDescription("Home").performClick()

        assertDescribed("Overview")
        assertMissing("All surahs")
    }

    @Test
    fun aSlideUpBringsWhatTheReaderPutThere() = runApp(storeWith(seen.assign(FingerDirection.Up, HomeContent.Yours)), ready = "Overview", startRoutes = null) {
        onRoot().performTouchInput { swipeUp() }
        assertShown("What you saved and wrote")
        assertShown("Saved ayat")
    }

    @Test
    fun eachSwipeOpensThePageAndItsOwnBackActionGoesStraightHome() = runApp(storeWith(seen), ready = "Overview", startRoutes = null, zonedClock = friday) {
        for (view in homeWays()) {
            onRoot().performTouchInput { view.out(this) }
            assertShown(view.marker)
            assertNotDescribed("Open in full screen")
            if (view.marker == "Overview") onNodeWithContentDescription("Home").performClick() else onNodeWithContentDescription("Back").performClick()
            assertDescribed("Overview")
            assertMissing(view.marker)
        }
    }

    // The arrows of a reader who has slid are there only when the switch keeps them.
    private val kept = seen.copy(showArrows = true)

    @Test
    fun theSettingsSayWhatTheHomeIsAndTheChoicesAreKept() {
        val store = newStore()
        runApp(store, ready = "About", startRoutes = parseStartRoute("settings:topics")) {
            assertShown("Ebru · 4 slides")
            onNodeWithText("Ebru · 4 slides").performClick()
            assertShown("Slide up")

            // The Quran is on the right; putting it up swaps the two, and the page of the slide says so.
            onNodeWithText("Slide up").performClick()
            assertShown("Now on slide right. The two swap places")
            onNodeWithText("All surahs").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.home.load() }.up == HomeContent.Quran }
            assertEquals(HomeContent.Prayer, runBlocking { store.home.load() }.right)

            onNodeWithContentDescription("Back").performClick()
            onNodeWithText("Ebru").performClick()
            // The page is the home with a sheet of choices over it: the backgrounds are the cards of its Background tab.
            onNodeWithText("Background").performClick()
            // A picture inside the app: the painted landscapes wait for their download, which a test never makes.
            onNodeWithText("Quiet page").performScrollTo().performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.home.load() }.picture == ScenePicture.Quiet }
        }
    }
}
