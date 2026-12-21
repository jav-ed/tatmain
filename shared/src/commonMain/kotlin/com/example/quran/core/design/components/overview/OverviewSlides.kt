package com.example.quran.core.design.components.overview

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.design.gestures.SlideDecision
import com.example.quran.core.design.motion.fingerGlide
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs

/** A view that is shown over a screen and the side of the finger that brought it (which is where the view comes in from, opposite to the finger). [content] is the screen's own name for the view. */
data class OpenSlide<K : Any>(val direction: FingerDirection, val content: K, val fullSize: Boolean = false)

/**
 * A drag on the bare screen locks to one destination. The reverse drag dismisses it.
 * [progress] measures travel against the screen for a full page or the measured frame for a compact view.
 * [SlideDecision] owns the distance and speed thresholds.
 *
 * [fillsScreen] opens a page on the first swipe. A compact shortcut to that page (the Home prayer pill)
 * can grow in place so Back goes straight to Home. A standalone overview can instead supply [fullPageOf]
 * to put a separate page above it. A compact view without either stays at its natural size.
 */
@Stable
class OverviewSlides<K : Any>(
    private val fullPageOf: (K) -> (() -> Unit)?,
    private val fillsScreen: (K) -> Boolean = { false },
) {
    var slide: OpenSlide<K>? by mutableStateOf(null)
        private set
    var progress: Float by mutableFloatStateOf(0f)
        private set

    /**
     * How far, in pixels, a finger has pulled the open view on past open, the way it came in, towards its full page: the view grows by this much, one to one with the finger, until it fills the
     * screen. It relaxes to nothing when the finger is lifted short of the page.
     */
    var pulled: Float by mutableFloatStateOf(0f)
        private set

    /** How near the pull is to opening the page: 0 not pulled, 1 far enough that lifting the finger opens it. The view and its button answer by this. */
    val fullPull: Float
        get() {
            // Read on every call, before anything that is not state decides: a read that is skipped the first time is never observed, and the view and its button would never answer.
            val pulledNow = pulled
            return if (pullReach > 0f) (pulledNow / (SlideDecision.SHARE * pullReach)).coerceIn(0f, 1f) else 0f
        }

    private var travelX = 0f
    private var travelY = 0f
    private var direction: FingerDirection? = null
    private var brings: K? = null

    // The finger that is down came down on an overview and takes it back instead of bringing one. It is decided when the finger comes down and kept until it is lifted.
    private var closing = false

    // Counts the touches that took the overview over: a glide that began before the count changed ends where it is (settleAt), so a glide and a finger never write the progress together.
    private var takeovers = 0

    // How deep the overview really is, as its frame reports it once it is laid out (a sheet is as tall as its content up to SHEET_HEIGHT_SHARE, a panel as wide as the window allows).
    // Until it is known, and for a slide without a frame, the largest it can be.
    private var measuredExtent: Float? = null

    // How far the view can grow past open before it fills the screen, as its frame reports it (the room between its open depth and the whole screen). Until it is known, and for a slide without a frame,
    // what is left of the screen below the largest depth the view can have.
    private var measuredReach: Float? = null

    // The reach the last finger that took the view back worked with: the pull is measured against it.
    private var pullReach = 0f

    // How many pixels deep the view was for the last finger that moved it, so the glide after it knows how far it still has to go (fingerGlide).
    private var fingerExtent = 0f

    /** How deep the frame says the open view is, for the scrolling content of a sheet that shares the finger ([OverviewPull]); the frame reports it each time it is laid out. */
    internal val reportedExtent: Float get() = checkNotNull(measuredExtent) { "A sheet's content shares the finger only once its frame has said how deep the view is" }

    /** How far the frame says the open view can still grow, for the same content. */
    internal val reportedReach: Float get() = checkNotNull(measuredReach) { "A sheet's content shares the finger only once its frame has said how far the view can grow" }

    /** The finger on the screen has chosen a direction that brings a view: the reader has found a slide. */
    val fingerBringsSomething: Boolean get() = brings != null

    /** The finger came down. It takes back the overview that is open (or on its way), or else it will bring the one the screen chose for the way it goes. */
    fun beginDrag() {
        takeOver()
        travelX = 0f
        travelY = 0f
        direction = null
        brings = null
        closing = slide != null
        // A finger that brings a new overview starts from the largest depth it can have; one that takes the open overview back keeps the depth the frame reported.
        if (!closing) {
            measuredExtent = null
            measuredReach = null
        }
    }

    /** The frame of the overview says how many pixels deep it is laid out, so the edge of the overview and the finger travel together and a third of the way is a third of it. */
    fun reportExtent(extent: Float) {
        measuredExtent = extent
    }

    /** The frame says how many pixels the open overview can still grow before it fills the screen: a finger that pulls it on is followed by that much at most. */
    fun reportReach(reach: Float) {
        measuredReach = reach
    }

    /**
     * The finger moved by [dx] and [dy] pixels (down is positive). On the bare screen the first movement decides the direction, and so what it brings ([bringing] says it for a direction, null
     * for none), until the finger is lifted. On an open overview the movement takes it back (or lets it come out again, and then pulls it on towards its page) by the part of it that goes along
     * the way the overview came in.
     */
    fun drag(dx: Float, dy: Float, width: Float, height: Float, bringing: (FingerDirection) -> K?) {
        takeOver()
        if (closing) {
            val open = slide ?: return
            closeDrag(-open.direction.along(dx, dy), if (open.fullSize) pageExtent(open.direction, width, height) else measuredExtent ?: extentOf(open.direction, width, height),
                if (open.fullSize) 0f else measuredReach ?: reachOf(open.direction, width, height))
            return
        }
        travelX += dx
        travelY += dy
        val direction = direction ?: FingerDirection.of(travelX, travelY).also {
            this.direction = it
            brings = bringing(it)
        }
        val content = brings ?: return
        val page = fillsScreen(content)
        slide = OpenSlide(direction, content, page)
        val extent = if (page) pageExtent(direction, width, height) else measuredExtent ?: extentOf(direction, width, height)
        fingerExtent = extent
        progress = (direction.along(travelX, travelY) / extent).coerceIn(0f, 1f)
    }

    /**
     * The finger was lifted at [velocityX] and [velocityY] pixels a second (down and right are positive): the view opens or goes back, or, for a finger that took an open view back,
     * its page opens. A finger that was quick decides by its direction, a slow one by how far the view has come. With [followFinger] the view glides on at the finger's speed when it goes the way
     * the finger went ([fingerGlide]); without it, and always when it turns back, it takes [spec].
     */
    suspend fun release(spec: FiniteAnimationSpec<Float>, velocityX: Float = 0f, velocityY: Float = 0f, followFinger: Boolean = false) {
        if (closing) {
            closing = false
            val open = slide ?: return
            releaseClose(spec, open.direction.along(velocityX, velocityY), followFinger)
            return
        }
        val lifted = direction ?: return
        val content = brings
        direction = null
        brings = null
        if (content == null) return
        settleBy(spec, lifted.along(velocityX, velocityY), staysOpen = progress >= SlideDecision.SHARE, followFinger)
    }

    /** Opens [content] from the side of [direction] without a finger (a hint, a screen reader's action, a line of the screen). */
    suspend fun open(direction: FingerDirection, content: K, spec: FiniteAnimationSpec<Float>, compact: Boolean = false) {
        slide = OpenSlide(direction, content, !compact && fillsScreen(content))
        settleAt(1f, spec)
    }

    /** Shows [open] at once, fully open: the screen came back with the view the reader had open (a page they left it for was closed, a turn of the phone). */
    fun restore(open: OpenSlide<K>) {
        slide = open
        progress = 1f
    }

    /**
     * The open overview is dragged back by [delta] pixels along the way it came in (positive closes it, negative lets it out again, and once it is fully open pulls it on towards its page)
     * of an overview [extent] pixels deep that can grow [reach] pixels past open before it fills the screen. A finger that turns back first undoes what it pulled on. Gives the part of [delta]
     * that was used: a pull on a view without a page is not, and neither is what goes on past the full screen.
     */
    fun closeDrag(delta: Float, extent: Float, reach: Float): Float {
        takeOver()
        pullReach = reach
        fingerExtent = extent
        val unwound = if (delta > 0f) minOf(pulled, delta) else 0f
        pulled -= unwound
        val next = progress - (delta - unwound) / extent
        progress = next.coerceIn(0f, 1f)
        val past = maxOf(next - 1f, 0f) * extent
        if (past == 0f) return delta
        val open = slide ?: return delta + past
        if (open.fullSize || (!fillsScreen(open.content) && fullPageOf(open.content) == null)) return delta + past
        // The view follows the finger one to one until it fills the screen.
        val taken = minOf(past, maxOf(reach - pulled, 0f))
        pulled += taken
        return delta + (past - taken)
    }

    /**
     * The finger that was taking the overview back was lifted, moving [openingSpeed] pixels a second along the way the overview came in (negative: back out). A pull on towards the page
     * of the view opens that page. Otherwise the overview stays open from a third of the way back; a quick finger decides by its direction.
     */
    suspend fun releaseClose(spec: FiniteAnimationSpec<Float>, openingSpeed: Float = 0f, followFinger: Boolean = false) {
        val open = slide ?: return
        if (!open.fullSize && fillsScreen(open.content) && opensFullPage(openingSpeed)) {
            growToFull(spec)
            expand()
            return
        }
        val page = if (open.fullSize) null else fullPageOf(open.content)
        if (page != null && opensFullPage(openingSpeed)) {
            // The page comes over the view, which stays open under it and finishes filling the screen as the page arrives.
            page()
            growToFull(spec)
            return
        }
        settleBy(spec, openingSpeed, staysOpen = progress > 1f - SlideDecision.SHARE, followFinger)
    }

    /** Expand the compact view in place so Back needs only one step to reach Home. */
    fun expand() {
        val current = checkNotNull(slide) { "Cannot expand a closed slide" }
        check(fillsScreen(current.content)) { "No page for ${current.content}" }
        takeOver()
        restore(current.copy(fullSize = true))
        pulled = 0f
    }

    suspend fun close(spec: FiniteAnimationSpec<Float>) {
        settleAt(0f, spec)
        slide = null
    }

    // A view that came a third of the way to the full screen opens the page, and so does a quick finger that pulled a little (a touch that stopped a glide, or a scroll that ended at the end of a
    // list, moves too little to count). A finger that is quick the other way at the end decides alone, as for every view: it takes the view back.
    private fun opensFullPage(openingSpeed: Float): Boolean {
        if (pulled <= 0f || openingSpeed <= -SlideDecision.FLING_VELOCITY) return false
        return pulled >= SlideDecision.SHARE * pullReach || (openingSpeed >= SlideDecision.FLING_VELOCITY && pulled >= FULL_FLICK_FRACTION * pullReach)
    }

    // A quick finger decides by its direction (towards open or towards closed), a slow one by [staysOpen], which is the position's answer.
    // A finger that was still moving the way the view goes hands it its speed (fingerGlide), so a flick is not caught and started again from rest.
    private suspend fun settleBy(spec: FiniteAnimationSpec<Float>, openingSpeed: Float, staysOpen: Boolean, followFinger: Boolean) {
        val opens = when {
            openingSpeed >= SlideDecision.FLING_VELOCITY -> true
            openingSpeed <= -SlideDecision.FLING_VELOCITY -> false
            else -> staysOpen
        }
        val target = if (opens) 1f else 0f
        val towards = if (opens) openingSpeed else -openingSpeed
        val left = abs(target - progress) * fingerExtent
        val glide = if (followFinger && towards > 0f && left >= 1f) fingerGlide(left, towards) else spec
        if (opens) settleAt(1f, glide) else close(glide)
    }

    // The view glides to [target] and whatever was pulled on relaxes to nothing in the same time.
    private suspend fun settleAt(target: Float, spec: FiniteAnimationSpec<Float>) {
        val mine = takeovers
        val fromProgress = progress
        val fromPulled = pulled
        animate(0f, 1f, animationSpec = spec) { step, _ ->
            if (takeovers != mine) throw TakenOver()
            progress = fromProgress + (target - fromProgress) * step
            pulled = fromPulled * (1f - step)
        }
    }

    // The view finishes growing to fill the screen while the page comes over it, and is back at its open size once the page covers it, so Back from the page lands on the view as it was.
    private suspend fun growToFull(spec: FiniteAnimationSpec<Float>) {
        val mine = takeovers
        val from = pulled
        animate(0f, 1f, animationSpec = spec) { step, _ ->
            if (takeovers != mine) throw TakenOver()
            pulled = from + (pullReach - from) * step
        }
        pulled = 0f
    }

    // A touch on the overview stops the glide it was in: the glide ends where it is and the finger goes on from there.
    private fun takeOver() {
        takeovers++
    }

    // The glide that a finger took over. It ends the glide like any cancellation (nothing after it runs, and the coroutine that launched it ends quietly).
    private class TakenOver : CancellationException("A finger took the overview over")

    companion object {
        private fun pageExtent(direction: FingerDirection, width: Float, height: Float): Float = when (direction) {
            FingerDirection.Up, FingerDirection.Down -> height
            FingerDirection.Left, FingerDirection.Right -> width
        }

        // An overview from above or below is as tall as its content and at most this share of the height (enough for the next prayer, the arc and all six times of the home), which leaves the rest of
        // the scene to be seen and tapped; a panel from the side takes this share of the width, up to a limit on a wide window (OverviewFrame).
        const val SHEET_HEIGHT_SHARE = 0.84f
        const val SIDE_WIDTH_SHARE = 0.86f

        // The pull on towards the page opens it from a third of the way to the full screen (SlideDecision.SHARE, as it took a third to open the view); a quick finger needs an eighth of it, enough to be
        // sure it was a pull and no overshoot at the end of a list.
        const val FULL_FLICK_FRACTION = 0.125f

        /** How many pixels an overview that comes in from the side of [direction] has to travel at most to be fully open on a screen [width] by [height] pixels. */
        fun extentOf(direction: FingerDirection, width: Float, height: Float): Float = when (direction) {
            FingerDirection.Up, FingerDirection.Down -> height * SHEET_HEIGHT_SHARE
            FingerDirection.Right, FingerDirection.Left -> width * SIDE_WIDTH_SHARE
        }

        /** How many pixels the largest overview from the side of [direction] can still grow past open before it fills a screen [width] by [height] pixels, until its frame says what it really has. */
        fun reachOf(direction: FingerDirection, width: Float, height: Float): Float = when (direction) {
            FingerDirection.Up, FingerDirection.Down -> height
            FingerDirection.Right, FingerDirection.Left -> width
        } - extentOf(direction, width, height)

        /**
         * What a screen keeps of its slides when it is left for a page and when the phone turns: the view that is open and settled (direction and content), nothing for a screen alone or a view
         * that is still being dragged, which has no place to come back to (an empty list is no value to keep, so the screen then starts alone). [fullPageOf] is the one of the new state;
         * [nameOf] and [contentOf] turn a view into the text that is kept and back.
         */
        fun <K : Any> saver(fullPageOf: (K) -> (() -> Unit)?, nameOf: (K) -> String, contentOf: (String) -> K,
            fillsScreen: (K) -> Boolean = { false }): Saver<OverviewSlides<K>, Any> = listSaver<OverviewSlides<K>, String>(
            save = { slides -> slides.slide?.takeIf { slides.progress >= 1f }?.let { listOf(it.direction.name, nameOf(it.content), it.fullSize.toString()) } ?: emptyList() },
            restore = { saved ->
                check(saved.size in 2..3) { "Expected a direction, content and optional full-size flag for a saved slide, got $saved" }
                val content = contentOf(saved[1])
                // Older saves only kept the direction and destination.
                val full = if (saved.size == 2) fillsScreen(content) else saved[2].toBooleanStrict()
                OverviewSlides(fullPageOf, fillsScreen).also { it.restore(OpenSlide(FingerDirection.valueOf(saved[0]), content, full)) }
            },
        )
    }
}
