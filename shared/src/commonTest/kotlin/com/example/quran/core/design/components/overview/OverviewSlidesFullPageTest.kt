package com.example.quran.core.design.components.overview

import androidx.compose.animation.core.snap
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import com.example.quran.core.design.gestures.FingerDirection
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Direct pages use the full screen. Compact views can grow or stay open according to their destination. */
class OverviewSlidesFullPageTest {
    private val width = 400f
    private val height = 800f

    private val immediateFrames = object : MonotonicFrameClock {
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R = onFrame(0L)
    }

    // The pages that were asked for, and how far the view stood pulled on at that moment. Every view has one but Saved, as in the home, where Yours has none.
    private val opened = mutableListOf<Shown>()
    private val pulledWhenAsked = mutableListOf<Float>()
    private val pageOf: (Shown) -> (() -> Unit)? = { content -> if (content == Shown.Saved) null else ({ opened += content; pulledWhenAsked += slides.pulled }) }
    private val slides = OverviewSlides(pageOf)

    // The way of the finger that brought each view, as one step: up, right, left, down.
    private val ways = mapOf(
        FingerDirection.Up to (0f to -1f),
        FingerDirection.Right to (1f to 0f),
        FingerDirection.Left to (-1f to 0f),
        FingerDirection.Down to (0f to 1f),
    )

    @Test
    fun aScrollThatReachesTheEndCannotAlsoDismissThePage() = runTest {
        val state = OverviewSlides(pageOf) { true }
        for (direction in listOf(FingerDirection.Down, FingerDirection.Up)) {
            val fromBottom = direction == FingerDirection.Up
            val sign = if (fromBottom) 1f else -1f
            val pull = OverviewPull(state, fromBottom, snap())
            state.restore(OpenSlide(direction, Shown.Menu, fullSize = true))
            state.reportExtent(height)
            state.reportReach(0f)
            val drag = Offset(0f, sign * height / 2)
            val fast = Velocity(0f, sign * 3000f)
            val input = NestedScrollSource.UserInput
            assertEquals(Offset.Zero, pull.onPostScroll(Offset(0f, 20f * sign), drag, input))
            assertEquals(Offset.Zero, pull.onPostScroll(Offset.Zero, drag, input))
            assertEquals(Velocity.Zero, pull.onPreFling(fast))
            assertEquals(1f, state.progress)
            // The very next drag starts at the boundary. Reverse dismissal still works.
            assertEquals(drag, pull.onPostScroll(Offset.Zero, drag, input))
            withContext(immediateFrames) { pull.onPreFling(fast) }
            assertNull(state.slide)
        }
    }

    @Test
    fun directSlidesFollowTheScreenInEachDirectionWithoutASecondLayer() = runTest {
        val fills: (Shown) -> Boolean = { it != Shown.Saved }
        val state = OverviewSlides(pageOf, fills)
        val saver = OverviewSlides.saver(pageOf, { it.name }, Shown::valueOf, fills)
        for ((direction, unit) in ways) {
            val (x, y) = unit
            state.beginDrag()
            state.drag(x * width / 2, y * height / 2, width, height, bringsByDefault)
            assertEquals(.5f, state.progress, .001f)
            withContext(immediateFrames) { state.release(snap()) }
            assertEquals(true, state.slide?.fullSize)
            val saved = with(saver) { SaverScope { true }.save(state) }
            val restored = checkNotNull(with(saver) { restore(checkNotNull(saved)) })
            assertEquals(state.slide, restored.slide)
            state.beginDrag()
            state.drag(-x * width / 2, -y * height / 2, width, height, bringsByDefault)
            withContext(immediateFrames) { state.release(snap()) }
            assertNull(state.slide)
        }
        assertEquals(emptyList(), opened)
    }

    @Test
    fun thePrayerGlanceCanBecomeThePageWithoutOpeningAnotherRoute() = runTest {
        val state = OverviewSlides<Shown>({ null }, { true })
        withContext(immediateFrames) { state.open(FingerDirection.Up, Shown.Times, snap(), compact = true) }
        assertEquals(false, state.slide?.fullSize)
        state.expand()
        assertEquals(OpenSlide(FingerDirection.Up, Shown.Times, fullSize = true), state.slide)
        withContext(immediateFrames) { state.close(snap()) }
        assertNull(state.slide)
    }

    private suspend fun open(direction: FingerDirection, content: Shown = Shown.Times) {
        withContext(immediateFrames) { slides.open(direction, content, snap()) }
    }

    // A finger that comes down on the open view and goes [share] of the way to the full screen the way it came in (a negative share goes back), lifted at [speed] pixels a second along that way.
    private suspend fun pull(direction: FingerDirection, share: Float, speed: Float = 0f) {
        val (ux, uy) = ways.getValue(direction)
        val reach = OverviewSlides.reachOf(direction, width, height)
        slides.beginDrag()
        slides.drag(ux * reach * share, uy * reach * share, width, height, bringsByDefault)
        withContext(immediateFrames) { slides.release(snap(), velocityX = ux * speed, velocityY = uy * speed) }
    }

    @Test
    fun aSecondFingerThatPullsAThirdOfTheWayToTheFullScreenOpensThePageInAllFourDirectionsAndAShorterOneDoesNot() = runTest {
        for (direction in ways.keys) {
            opened.clear()
            pulledWhenAsked.clear()
            open(direction)
            pull(direction, 0.2f)
            assertEquals(emptyList(), opened, "a fifth of the way is too short from $direction")
            assertEquals(1f, slides.progress, "the view stays open from $direction")
            assertEquals(0f, slides.pulled, "what the finger grew it by relaxes")
            pull(direction, 0.4f)
            assertEquals(listOf(Shown.Times), opened, "two fifths of the way open the page from $direction")
            // The page is asked for at once, with the view standing where the finger left it; the view finishes filling the screen as the page arrives.
            assertEquals(OverviewSlides.reachOf(direction, width, height) * 0.4f, pulledWhenAsked.single(), 0.01f)
            assertEquals(OpenSlide(direction, Shown.Times), slides.slide, "the view stays open under its page, so Back lands on it")
            assertEquals(1f, slides.progress)
            assertEquals(0f, slides.pulled, "and is back at its open size once the page covers it")
            withContext(immediateFrames) { slides.close(snap()) }
        }
    }

    @Test
    fun theViewGrowsWithTheFingerOneToOneUntilItFillsTheScreenAndNoFurther() = runTest {
        open(FingerDirection.Down)
        // The frame says how deep the view is and how much room it has to grow, here a short sheet of 300 pixels with 120 pixels still to go.
        slides.reportExtent(300f)
        slides.reportReach(120f)
        slides.beginDrag()
        slides.drag(0f, 50f, width, height, bringsByDefault)
        assertEquals(50f, slides.pulled, 0.001f)
        slides.drag(0f, 40f, width, height, bringsByDefault)
        assertEquals(90f, slides.pulled, 0.001f)
        slides.drag(0f, 500f, width, height, bringsByDefault)
        assertEquals(120f, slides.pulled, 0.001f)
        // What goes on past the full screen is not used, so the scrolling content of a sheet may keep it.
        assertEquals(0f, slides.closeDrag(-10f, 300f, 120f), 0.001f)
    }

    @Test
    fun aQuickFingerOpensThePageAfterASmallPullAndASlowOneOrAMinimalPullDoesNot() = runTest {
        open(FingerDirection.Up)
        pull(FingerDirection.Up, 0.15f, speed = 2_000f)
        assertEquals(listOf(Shown.Times), opened, "a sixth of the way with a quick finger")
        opened.clear()
        pull(FingerDirection.Up, 0.15f, speed = 100f)
        assertEquals(emptyList(), opened, "the same pull slowly is no more than a nudge")
        pull(FingerDirection.Up, 0.1f, speed = 2_000f)
        assertEquals(emptyList(), opened, "a quick finger that pulled less than an eighth (the end of a list, a touch that stopped a glide) opens nothing")
        // A finger that pulled far and then flicks back decides alone, as for any view: it takes the view back and opens no page.
        pull(FingerDirection.Up, 0.6f, speed = -2_000f)
        assertEquals(emptyList(), opened)
        assertNull(slides.slide)
    }

    @Test
    fun aViewWithoutAPageIsNotPulledOnAndStaysOpen() = runTest {
        open(FingerDirection.Up, Shown.Saved)
        slides.beginDrag()
        slides.drag(0f, -2_000f, width, height, bringsByDefault)
        assertEquals(0f, slides.pulled)
        assertEquals(0f, slides.fullPull)
        withContext(immediateFrames) { slides.release(snap(), velocityY = -3_000f) }
        assertEquals(emptyList(), opened)
        assertEquals(1f, slides.progress)
        // What it did not use is not taken from the finger: the scrolling content of a sheet may keep it.
        assertEquals(0f, slides.closeDrag(-500f, 672f, 128f), 0.01f)
    }

    @Test
    fun theFingerThatBroughtAViewNeverOpensItsPageOnlyTheNextFingerDoes() = runTest {
        slides.beginDrag()
        slides.drag(0f, -4_000f, width, height, bringsByDefault)
        assertEquals(1f, slides.progress)
        assertEquals(0f, slides.pulled)
        withContext(immediateFrames) { slides.release(snap(), velocityY = -5_000f) }
        assertEquals(emptyList(), opened)
        assertEquals(OpenSlide(FingerDirection.Up, Shown.Times), slides.slide)
        pull(FingerDirection.Up, 0.4f)
        assertEquals(listOf(Shown.Times), opened)
    }

    @Test
    fun aMovementAcrossTheWayInPullsNothing() = runTest {
        open(FingerDirection.Up)
        slides.beginDrag()
        slides.drag(1_000f, 0f, width, height, bringsByDefault)
        assertEquals(0f, slides.pulled)
        withContext(immediateFrames) { slides.release(snap(), velocityX = 4_000f) }
        assertEquals(emptyList(), opened)
    }

    @Test
    fun aFingerThatTurnsBackUndoesThePullBeforeItTakesTheViewBack() = runTest {
        open(FingerDirection.Right)
        val depth = OverviewSlides.extentOf(FingerDirection.Right, width, height)
        val reach = OverviewSlides.reachOf(FingerDirection.Right, width, height)
        slides.beginDrag()
        slides.drag(reach * 0.5f, 0f, width, height, bringsByDefault)
        assertEquals(reach * 0.5f, slides.pulled, 0.01f)
        slides.drag(-reach * 0.25f, 0f, width, height, bringsByDefault)
        assertEquals(reach * 0.25f, slides.pulled, 0.01f)
        assertEquals(1f, slides.progress, 0.001f)
        // What is left of the way back after the pull is undone takes the view back.
        slides.drag(-reach * 0.25f - depth * 0.1f, 0f, width, height, bringsByDefault)
        assertEquals(0f, slides.pulled, 0.01f)
        assertEquals(0.9f, slides.progress, 0.001f)
    }

    @Test
    fun theNearnessToThePageRisesWithThePullToOneAtAThirdOfTheWayToTheFullScreenReportedByTheFrame() {
        runTest { open(FingerDirection.Left) }
        slides.reportExtent(300f)
        slides.reportReach(120f)
        slides.beginDrag()
        slides.drag(-19.8f, 0f, width, height, bringsByDefault)
        assertEquals(0.5f, slides.fullPull, 0.001f)
        slides.drag(-200f, 0f, width, height, bringsByDefault)
        assertEquals(1f, slides.fullPull)
    }

    @Test
    fun theOpenViewIsWhatAScreenKeepsAndOnlyWhenItIsSettled() = runTest {
        val saver = OverviewSlides.saver(pageOf, { it.name }, { Shown.valueOf(it) })
        val scope = SaverScope { true }
        open(FingerDirection.Right, Shown.Surahs)
        val saved = with(saver) { scope.save(slides) }
        val restored = checkNotNull(saved?.let { with(saver) { restore(it) } })
        assertEquals(OpenSlide(FingerDirection.Right, Shown.Surahs), restored.slide)
        assertEquals(1f, restored.progress)

        // A screen alone, and a view that is only being dragged, have nothing to come back to.
        for (alone in listOf(OverviewSlides(pageOf), OverviewSlides(pageOf).also { it.beginDrag(); it.drag(0f, -100f, width, height, bringsByDefault) })) {
            assertNull(with(saver) { scope.save(alone) })
        }
    }
}
