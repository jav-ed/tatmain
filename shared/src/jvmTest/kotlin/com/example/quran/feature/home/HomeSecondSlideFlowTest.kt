package com.example.quran.feature.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.quran.FlowTest
import com.example.quran.core.design.feedback.RecordingHaptics
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.home.HomeContent
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.time.JavaZonedClock
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/**
 * The second slide the same way (owner, 2026-11-01: swiping two times in one direction gives the full screen too), as a reader meets it: the first slide brings the view, the second the
 * full page of that view, Back from the page lands on the view and the opposite swipe takes it home. A short second slide leaves the view open, a view without a page stays open, and the phone
 * ticks once where lifting the finger would open the page.
 */
@OptIn(ExperimentalTestApi::class)
class HomeSecondSlideFlowTest : FlowTest() {
    private val friday = JavaZonedClock(now = { Instant.parse("2026-10-09T12:30:00Z").epochSeconds })
    private val seen = HomeSettings(hintSeen = true)

    private fun storeWith(home: HomeSettings) = newStore().also { runBlocking { it.home.save(home) } }

    // The head of a view has the button for its page and the page has none, so the button tells which of the two is on screen.
    private fun SkikoComposeUiTest.waitForView() = waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription("Open in full screen").size == 1 }

    private fun SkikoComposeUiTest.waitForPage() = waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription("Open in full screen").isEmpty() }

    @Test
    fun aSecondSlideTheSameWayOpensTheFullPageAndBackLandsOnTheViewInAllFourDirections() = runApp(storeWith(seen), ready = "All features", startRoutes = null, zonedClock = friday) {
        for (way in homeWays()) {
            onRoot().performTouchInput { way.out(this) }
            assertShown(way.marker)
            waitForView()
            onRoot().performTouchInput { way.out(this) }
            waitForPage()
            // The page of all features leads home by its own pill, the other pages by Back; either lands on the view the reader left.
            if (way.marker == "All features") onNodeWithText("Home").performClick() else onNodeWithContentDescription("Back").performClick()
            waitForView()
            assertShown(way.marker)
            onRoot().performTouchInput { way.back(this) }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText(way.marker).isEmpty() }
        }
    }

    @Test
    fun aShortSecondSlideLeavesTheViewOpen() = runApp(storeWith(seen), ready = "All features", startRoutes = null, zonedClock = friday) {
        onRoot().performTouchInput { swipeUp() }
        assertShown("Prayer times")
        waitForView()
        // A tall sheet has little room left to grow, so a third of the way to the full screen is not far: three per cent of the height stays short of it with room to spare.
        onRoot().performTouchInput { swipeUp(startY = height * 0.9f, endY = height * 0.87f, durationMillis = 400) }
        waitForIdle()
        waitForView()
        assertShown("Prayer times")
    }

    @Test
    fun aViewWithoutAFullPageStaysOpenWhenItIsSlidAgain() = runApp(storeWith(seen.assign(FingerDirection.Up, HomeContent.Yours)), ready = "All features", startRoutes = null) {
        onRoot().performTouchInput { swipeUp() }
        assertShown("What you saved and wrote")
        onRoot().performTouchInput { swipeUp() }
        waitForIdle()
        assertShown("Saved ayat")
        assertNotDescribed("Open in full screen")
    }

    @Test
    fun thePhoneTicksOnceWhereLiftingTheFingerWouldOpenThePage() {
        val haptics = RecordingHaptics()
        runApp(storeWith(seen), ready = "All features", startRoutes = null, zonedClock = friday, haptic = haptics) {
            onRoot().performTouchInput { swipeUp() }
            waitForView()
            // A second finger goes up in many small steps, as a finger does, and stays down.
            onRoot().performTouchInput {
                down(Offset(centerX, height * 0.9f))
                repeat(30) { moveBy(Offset(0f, -height * 0.02f)) }
            }
            waitForIdle()
            // The page opens when the finger is lifted, not before.
            assertEquals(1, onAllNodesWithContentDescription("Open in full screen").size, "the page is open while the finger is still down")
            assertEquals(listOf(HapticFeedbackType.GestureThresholdActivate), haptics.given.filter { it != HapticFeedbackType.LongPress })
            onRoot().performTouchInput { up() }
            waitForPage()
        }
    }
}
