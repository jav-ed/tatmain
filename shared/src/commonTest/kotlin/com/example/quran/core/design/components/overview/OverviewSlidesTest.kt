package com.example.quran.core.design.components.overview

import androidx.compose.animation.core.snap
import androidx.compose.runtime.MonotonicFrameClock
import com.example.quran.core.design.gestures.FingerDirection
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The slides of a screen without a screen: what a direction brings is the screen's choice, how far an overview follows the finger, what lifting the finger does at a third of the way,
 * that a direction, once the finger has chosen it, does not change until the finger is lifted, and that a slide that brings nothing does nothing. The screen is 400 by 800 pixels, so a
 * sheet is 672 pixels deep (0.84 of the height) and the side overviews 344 (0.86 of the width).
 */
class OverviewSlidesTest {
    private val width = 400f
    private val height = 800f
    private val sheetDepth = height * OverviewSlides.SHEET_HEIGHT_SHARE
    private val sideDepth = width * OverviewSlides.SIDE_WIDTH_SHARE
    private val sideReach = OverviewSlides.reachOf(FingerDirection.Right, width, height)

    // A frame clock that gives every frame at once, so an animation with a snap spec ends in the first frame and a test does not wait for time.
    private val immediateFrames = object : MonotonicFrameClock {
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R = onFrame(0L)
    }

    // These tests are about the way in and the way back; the pull on towards a page has its own (OverviewSlidesFullPageTest), so no view has a page here.
    private val noPages: (Shown) -> (() -> Unit)? = { null }

    private val slides = OverviewSlides(noPages)

    private fun drag(dx: Float, dy: Float, bringing: (FingerDirection) -> Shown? = bringsByDefault) {
        slides.beginDrag()
        slides.drag(dx, dy, width, height, bringing)
    }

    private suspend fun release() = withContext(immediateFrames) { slides.release(snap()) }

    @Test
    fun anOverviewThatSaysHowDeepItIsIsFollowedByThatDepthAndNotByTheLargestOne() {
        // A short sheet (300 pixels deep, as the sheet of Yours is) reports its depth once it is laid out; the finger and its edge then travel together.
        drag(0f, -30f)
        slides.reportExtent(300f)
        slides.drag(0f, -120f, width, height, bringsByDefault)
        assertEquals(0.5f, slides.progress, 0.001f)
        slides.drag(0f, -150f, width, height, bringsByDefault)
        assertEquals(1f, slides.progress, 0.001f)
    }

    @Test
    fun aThirdOfTheWayIsAThirdOfTheDepthThatWasReported() = runTest {
        drag(0f, -10f)
        slides.reportExtent(300f)
        slides.drag(0f, -95f, width, height, bringsByDefault)
        release()
        assertEquals(1f, slides.progress, 0.001f)
        // The next finger starts again from the largest depth: a depth reported for one overview is not kept for the next one.
        withContext(immediateFrames) { slides.close(snap()) }
        drag(0f, -sheetDepth / 2)
        assertEquals(0.5f, slides.progress, 0.001f)
    }

    @Test
    fun anOverviewFollowsTheFingerByTheShareOfItsDepth() {
        drag(0f, -sheetDepth / 2)
        assertEquals(OpenSlide(FingerDirection.Up, Shown.Times), slides.slide)
        assertEquals(0.5f, slides.progress, 0.001f)
        val side = OverviewSlides(noPages)
        side.beginDrag()
        side.drag(sideDepth / 4, 0f, width, height, bringsByDefault)
        assertEquals(OpenSlide(FingerDirection.Right, Shown.Surahs), side.slide)
        assertEquals(0.25f, side.progress, 0.001f)
    }

    @Test
    fun whatAnOverviewIsComesFromTheChoiceOfTheScreenForThatDirection() {
        drag(0f, -sheetDepth / 2) { direction -> if (direction == FingerDirection.Up) Shown.Saved else bringsByDefault(direction) }
        assertEquals(OpenSlide(FingerDirection.Up, Shown.Saved), slides.slide)
        // A slide down brings a sheet from the top when the screen put an overview there; it follows the finger the same way.
        val top = OverviewSlides(noPages)
        top.beginDrag()
        top.drag(0f, sheetDepth / 4, width, height) { direction -> if (direction == FingerDirection.Down) Shown.Times else bringsByDefault(direction) }
        assertEquals(OpenSlide(FingerDirection.Down, Shown.Times), top.slide)
        assertEquals(0.25f, top.progress, 0.001f)
    }

    @Test
    fun theDirectionDoesNotChangeUntilTheFingerIsLifted() {
        drag(0f, -sheetDepth / 4)
        slides.drag(sideDepth, 0f, width, height, bringsByDefault)
        assertEquals(FingerDirection.Up, slides.slide?.direction)
    }

    @Test
    fun anOverviewThatCameAThirdOfTheWayOpensAndOneThatDidNotGoesBack() = runTest {
        drag(0f, -sheetDepth * 0.4f)
        release()
        assertEquals(Shown.Times, slides.slide?.content)
        assertEquals(1f, slides.progress)

        val other = OverviewSlides(noPages)
        other.beginDrag()
        other.drag(sideDepth * 0.2f, 0f, width, height, bringsByDefault)
        withContext(immediateFrames) { other.release(snap()) }
        assertNull(other.slide)
        assertEquals(0f, other.progress)
    }

    @Test
    fun aSlideDownBringsASheetFromTheTopThatFollowsTheFingerLikeEveryOtherView() = runTest {
        // No page is asked for: the view follows the finger and opens from a third of the way.
        drag(0f, sheetDepth / 2)
        assertEquals(OpenSlide(FingerDirection.Down, Shown.Menu), slides.slide)
        assertEquals(0.5f, slides.progress, 0.001f)
        release()
        assertEquals(1f, slides.progress)

        val short = OverviewSlides(noPages)
        short.beginDrag()
        short.drag(0f, sheetDepth * 0.1f, width, height, bringsByDefault)
        withContext(immediateFrames) { short.release(snap()) }
        assertNull(short.slide, "a short slide goes back, as for every other view")
    }

    @Test
    fun aSlideThatBringsNothingDoesNothingNoMatterHowFarTheFingerGoes() = runTest {
        drag(width, 0f) { direction -> if (direction == FingerDirection.Right) null else bringsByDefault(direction) }
        assertNull(slides.slide)
        assertEquals(0f, slides.progress)
        assertEquals(false, slides.fingerBringsSomething)
        release()
        assertNull(slides.slide)
    }

    @Test
    fun anOpenOverviewIsDraggedBackAndClosesFromAThirdOfTheWay() = runTest {
        withContext(immediateFrames) { slides.open(FingerDirection.Right, Shown.Surahs, snap()) }
        assertEquals(1f, slides.progress)

        slides.closeDrag(sideDepth * 0.1f, sideDepth, sideReach)
        withContext(immediateFrames) { slides.releaseClose(snap()) }
        assertEquals(Shown.Surahs, slides.slide?.content)
        assertEquals(1f, slides.progress)

        slides.closeDrag(sideDepth * 0.5f, sideDepth, sideReach)
        assertEquals(0.5f, slides.progress, 0.001f)
        withContext(immediateFrames) { slides.releaseClose(snap()) }
        assertNull(slides.slide)
        assertEquals(0f, slides.progress)
    }

    // The way of the finger that brought each overview, as one step: up, right, left, down.
    private val ways = mapOf(
        FingerDirection.Up to (0f to -1f),
        FingerDirection.Right to (1f to 0f),
        FingerDirection.Left to (-1f to 0f),
        FingerDirection.Down to (0f to 1f),
    )

    private suspend fun openedFrom(direction: FingerDirection): OverviewSlides<Shown> = OverviewSlides(noPages).also { withContext(immediateFrames) { it.open(direction, Shown.Times, snap()) } }

    @Test
    fun aFingerGoingBackTakesTheOverviewWithItInAllFourDirectionsAndAFingerGoingOnLeavesItOpen() = runTest {
        for ((direction, way) in ways) {
            val open = openedFrom(direction)
            val depth = OverviewSlides.extentOf(direction, width, height)
            val (ux, uy) = way
            // Back is the opposite of the way that brought it: 40 per cent of the depth back leaves 60 per cent of the overview.
            open.beginDrag()
            open.drag(-ux * depth * 0.4f, -uy * depth * 0.4f, width, height, bringsByDefault)
            assertEquals(0.6f, open.progress, 0.001f, "going back from $direction")
            // Going on the way it came in does not push it further than open.
            open.drag(ux * depth, uy * depth, width, height, bringsByDefault)
            assertEquals(1f, open.progress, 0.001f, "going on from $direction")
        }
    }

    @Test
    fun aFingerThatComesDownOnAnOpenOverviewTakesItBackAndStartsNoNewSlide() = runTest {
        // A swipe down over the open sheet used to be a new slide of the home (down brings all features); it takes the sheet back and nothing else.
        val open = openedFrom(FingerDirection.Up)
        open.beginDrag()
        open.drag(0f, sheetDepth * 0.6f, width, height, bringsByDefault)
        assertEquals(OpenSlide(FingerDirection.Up, Shown.Times), open.slide)
        assertEquals(0.4f, open.progress, 0.001f)
        assertEquals(false, open.fingerBringsSomething)
        withContext(immediateFrames) { open.release(snap()) }
        assertNull(open.slide, "the sheet was taken back beyond a third")
    }

    @Test
    fun aMovementAcrossTheWayBackDoesNotMoveTheOverview() = runTest {
        val sheet = openedFrom(FingerDirection.Up)
        sheet.beginDrag()
        sheet.drag(sideDepth, 0f, width, height, bringsByDefault)
        assertEquals(1f, sheet.progress, 0.001f)
        val panel = openedFrom(FingerDirection.Right)
        panel.beginDrag()
        panel.drag(0f, sheetDepth, width, height, bringsByDefault)
        assertEquals(1f, panel.progress, 0.001f)
    }

    @Test
    fun theDepthThatTheOverviewReportedIsKeptForTheFingerThatTakesItBack() = runTest {
        val open = openedFrom(FingerDirection.Up)
        open.reportExtent(300f)
        open.beginDrag()
        open.drag(0f, 150f, width, height, bringsByDefault)
        assertEquals(0.5f, open.progress, 0.001f)
    }

    @Test
    fun aQuickFlickDecidesWhenTheFingerCameShortAndASlowOneDoesNot() = runTest {
        // Going back: a short pull back of a panel with a quick flick closes it, the same pull slowly lets it settle open again.
        val quick = openedFrom(FingerDirection.Right)
        quick.beginDrag()
        quick.drag(-sideDepth * 0.1f, 0f, width, height, bringsByDefault)
        withContext(immediateFrames) { quick.release(snap(), velocityX = -2_000f) }
        assertNull(quick.slide)

        val slow = openedFrom(FingerDirection.Right)
        slow.beginDrag()
        slow.drag(-sideDepth * 0.1f, 0f, width, height, bringsByDefault)
        withContext(immediateFrames) { slow.release(snap(), velocityX = -100f) }
        assertEquals(1f, slow.progress)

        // Coming in: a short pull up with a quick flick opens the sheet, and a long pull with a quick flick back closes it.
        val flick = OverviewSlides(noPages)
        flick.beginDrag()
        flick.drag(0f, -sheetDepth * 0.1f, width, height, bringsByDefault)
        withContext(immediateFrames) { flick.release(snap(), velocityY = -2_000f) }
        assertEquals(1f, flick.progress)
        assertEquals(Shown.Times, flick.slide?.content)

        val back = OverviewSlides(noPages)
        back.beginDrag()
        back.drag(0f, -sheetDepth * 0.6f, width, height, bringsByDefault)
        withContext(immediateFrames) { back.release(snap(), velocityY = 2_000f) }
        assertNull(back.slide)
    }

    @Test
    fun theDepthOfAnOverviewIsASheetShareFromAboveAndBelowAndASideShareFromTheSides() {
        assertEquals(sheetDepth, OverviewSlides.extentOf(FingerDirection.Up, width, height))
        assertEquals(sheetDepth, OverviewSlides.extentOf(FingerDirection.Down, width, height))
        assertEquals(sideDepth, OverviewSlides.extentOf(FingerDirection.Left, width, height))
        assertEquals(sideDepth, OverviewSlides.extentOf(FingerDirection.Right, width, height))
    }
}
