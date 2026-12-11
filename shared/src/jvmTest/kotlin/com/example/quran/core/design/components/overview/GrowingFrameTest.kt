package com.example.quran.core.design.components.overview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.example.quran.core.design.gestures.FingerDirection
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The frame that grows with the finger (owner, 2026-11-02), laid out for real in a window of 400 by 800 pixels (one pixel a dp, no bars): a sheet with a content 100 tall and a grip 28 tall is 128
 * deep open, a panel is 344 wide open (0.86 of the width) with a grip of 28 by 36. A pull on makes it grow by what the finger pulled until it fills the window, the grip stays on the edge that
 * follows the finger, and the content keeps the width it had.
 */
@OptIn(ExperimentalTestApi::class)
@org.junit.experimental.categories.Category(com.example.quran.testing.UiTests::class)
class GrowingFrameTest {
    private val window = Size(400f, 800f)

    private fun BoxScope.where(direction: FingerDirection): Modifier = when (direction) {
        FingerDirection.Up -> Modifier.align(Alignment.BottomCenter).fillMaxWidth()
        FingerDirection.Down -> Modifier.align(Alignment.TopCenter).fillMaxWidth()
        FingerDirection.Right -> Modifier.align(AbsoluteAlignment.CenterLeft).fillMaxHeight()
        FingerDirection.Left -> Modifier.align(AbsoluteAlignment.CenterRight).fillMaxHeight()
    }

    private fun isSheet(direction: FingerDirection) = direction == FingerDirection.Up || direction == FingerDirection.Down

    // The views of a screen have a page, so the finger can pull on; [contentHeight] is how tall a sheet's content wants to be.
    private fun SkikoComposeUiTest.show(direction: FingerDirection, freeAbove: Int = 0, contentHeight: Int = 100): OverviewSlides<Shown> {
        val slides = OverviewSlides<Shown>(fullPageOf = { _ -> { } })
        slides.restore(OpenSlide(direction, Shown.Times))
        setContent {
            Box(Modifier.fillMaxSize()) {
                GrowingFrame(
                    slides, direction, freeAbove, where(direction).testTag(FRAME),
                    grip = { Box((if (isSheet(direction)) Modifier.fillMaxWidth().height(28.dp) else Modifier.size(28.dp, 36.dp)).testTag(GRIP)) },
                    content = { Box((if (isSheet(direction)) Modifier.fillMaxWidth().height(contentHeight.dp) else Modifier.fillMaxSize()).testTag(CONTENT)) },
                )
            }
        }
        waitForIdle()
        return slides
    }

    // The finger pulls the view on by [distance] pixels, as the one finger of the screen does.
    private fun SkikoComposeUiTest.pullOn(slides: OverviewSlides<Shown>, distance: Float) {
        slides.closeDrag(-distance, slides.reportedExtent, slides.reportedReach)
        waitForIdle()
    }

    private fun SkikoComposeUiTest.bounds(tag: String) = onNodeWithTag(tag).getBoundsInRoot()

    // The frame is [depth] along the way it grows, stands on the edge it came from, its grip is on the edge that follows the finger and its content starts at the top or the left.
    private fun SkikoComposeUiTest.assertFrame(direction: FingerDirection, depth: Float, at: String) {
        val frame = bounds(FRAME)
        val grip = bounds(GRIP)
        val content = bounds(CONTENT)
        when (direction) {
            FingerDirection.Up -> {
                assertEquals(depth, frame.height.value, 0.5f, "$at: depth from $direction")
                assertEquals(800f, frame.bottom.value, 0.5f, "$at: stands on its edge from $direction")
                assertEquals(frame.top.value, grip.top.value, 0.5f, "$at: the grip is on the edge of the finger from $direction")
                assertEquals(frame.top.value + 28f, content.top.value, 0.5f, "$at: the content hangs from the grip from $direction")
            }
            FingerDirection.Down -> {
                assertEquals(depth, frame.height.value, 0.5f, "$at: depth from $direction")
                assertEquals(0f, frame.top.value, 0.5f, "$at: stands on its edge from $direction")
                assertEquals(frame.bottom.value, grip.bottom.value, 0.5f, "$at: the grip is on the edge of the finger from $direction")
                assertEquals(0f, content.top.value, 0.5f, "$at: the content starts at the top from $direction")
            }
            FingerDirection.Right -> {
                assertEquals(depth, frame.width.value, 0.5f, "$at: depth from $direction")
                assertEquals(0f, frame.left.value, 0.5f, "$at: stands on its edge from $direction")
                assertEquals(frame.right.value, grip.right.value, 0.5f, "$at: the grip is on the edge of the finger from $direction")
                assertEquals(344f, content.width.value, 0.5f, "$at: nothing reflows from $direction")
                assertEquals(0f, content.left.value, 0.5f, "$at: the content starts at the left from $direction")
            }
            FingerDirection.Left -> {
                assertEquals(depth, frame.width.value, 0.5f, "$at: depth from $direction")
                assertEquals(400f, frame.right.value, 0.5f, "$at: stands on its edge from $direction")
                assertEquals(frame.left.value, grip.left.value, 0.5f, "$at: the grip is on the edge of the finger from $direction")
                assertEquals(344f, content.width.value, 0.5f, "$at: nothing reflows from $direction")
                assertEquals(frame.left.value, content.left.value, 0.5f, "$at: the content starts at the left from $direction")
            }
        }
    }

    @Test
    fun theFrameGrowsWithTheFingerUntilItFillsTheWindowAndItsGripStaysOnTheEdgeThatFollowsIt() {
        for (direction in FingerDirection.entries) {
            runSkikoComposeUiTest(size = window, density = Density(1f)) {
                val open = if (isSheet(direction)) 128f else 344f
                val room = if (isSheet(direction)) 672f else 56f
                val slides = show(direction)
                assertFrame(direction, open, "open")
                pullOn(slides, 30f)
                assertFrame(direction, open + 30f, "pulled by 30")
                // The finger goes on past the room that is left: the view stops at the full window.
                pullOn(slides, 5_000f)
                assertFrame(direction, open + room, "pulled past the room")
            }
        }
    }

    @Test
    fun aListInASheetShowsMoreOfItselfAsTheSheetGrowsAndStopsBelowTheStatusBar() = runSkikoComposeUiTest(size = window, density = Density(1f)) {
        // A list that is longer than the sheet: the open sheet is 0.84 of the height (672), its content has what is left of that after the grip. The status bar is 50 pixels, so the sheet grows to 750.
        val slides = show(FingerDirection.Up, freeAbove = 50, contentHeight = 1_000)
        assertEquals(644f, bounds(CONTENT).height.value, 0.5f, "open")
        pullOn(slides, 60f)
        assertEquals(704f, bounds(CONTENT).height.value, 0.5f, "the list shows more of itself as the sheet grows")
        assertEquals(732f, bounds(FRAME).height.value, 0.5f)
        pullOn(slides, 5_000f)
        assertEquals(750f, bounds(FRAME).height.value, 0.5f, "the sheet stops below the status bar")
        assertEquals(50f, bounds(FRAME).top.value, 0.5f)
    }

    private companion object {
        const val FRAME = "frame"
        const val GRIP = "grip"
        const val CONTENT = "content"
    }
}
