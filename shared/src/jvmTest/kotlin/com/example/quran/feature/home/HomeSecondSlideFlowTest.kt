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

/** The pill remains a glance. A swipe or the expand button opens the page in one step. */
@OptIn(ExperimentalTestApi::class)
class HomeSecondSlideFlowTest : FlowTest() {
    private val friday = JavaZonedClock(now = { Instant.parse("2026-10-09T12:30:00Z").epochSeconds })
    private val seen = HomeSettings(hintSeen = true)

    private fun storeWith(home: HomeSettings) = newStore().also { runBlocking { it.home.save(home) } }

    // The head of a view has the button for its page and the page has none, so the button tells which of the two is on screen.
    private fun SkikoComposeUiTest.waitForView() = waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription("Open in full screen").size == 1 }

    private fun SkikoComposeUiTest.waitForPage() = waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription("Open in full screen").isEmpty() }

    @Test
    fun systemBackFromEachPageReturnsToHomeWithoutAnotherLayer() = runApp(storeWith(seen), ready = "All features", startRoutes = null, zonedClock = friday) {
        for (way in homeWays()) {
            onRoot().performTouchInput { way.out(this) }
            assertShown(way.marker)
            assertNotDescribed("Open in full screen")
            systemBack()
            assertDescribed("All features")
            assertMissing(way.marker)
        }
    }

    @Test
    fun thePillCanExpandOnceAndBackSkipsTheGlance() = runApp(storeWith(seen), ready = "All features", startRoutes = null) {
        onNodeWithText("Choose a place for the prayer times").performClick()
        waitForView()
        onNodeWithContentDescription("Open in full screen").performClick()
        waitForPage()
        assertDescribed("Search by city or country")
        systemBack()
        assertDescribed("All features")
    }

    @Test
    fun aShortSecondSlideLeavesTheViewOpen() = runApp(storeWith(seen), ready = "All features", startRoutes = null, zonedClock = friday) {
        onNodeWithText("Choose a place for the prayer times").performClick()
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
            onNodeWithText("Choose a place for the prayer times").performClick()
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
