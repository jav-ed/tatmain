package com.example.quran.core.design.components.sheets

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import com.example.quran.core.design.gestures.SlideDecision

/**
 * How far a sheet is pulled down by the finger, and what happens when the finger lets go: past a third of the sheet's height, or with a quick
 * downward flick, the sheet is dismissed from where it is (it carries on out of the screen from there), otherwise it glides back up. The two
 * numbers are [SlideDecision]'s, the same as for the swipe views.
 * The sheet is pulled by dragging it, and by pulling down on its own content when that is already at the top, so a scrolling sheet and a
 * pulled sheet never fight: the content scrolls first, the sheet takes what is left.
 *
 * A sheet that has a larger place behind it ([onPullUp], the player's full reader) can also be pulled up: [offset] goes below zero and the sheet rises with the finger, and a finger that lets go past
 * [liftToOpen] or flicks up opens that place, otherwise it sinks back (owner, 2026-12-03). Only a drag on the sheet itself lifts it, never what is left of a scroll of its content, so scrolling to the end of
 * a page never opens anything. The sheet is moved as a picture, as when it is pulled down, and is not made taller: a sheet that grew from its top moved its own top under the finger, and followed at half the pace.
 */
@Stable
internal class SheetPull(private val onDismiss: () -> Unit) {
    /** What a pull upwards opens, or null for a sheet that is only pulled down. Set by the host. */
    var onPullUp: (() -> Unit)? = null

    /** How far up a finger must pull before letting go opens [onPullUp], in pixels. Set by the host from dp. */
    var liftToOpen = 0f

    /** How far down the sheet is now, in pixels. Negative only for a sheet that can be pulled up ([onPullUp]). */
    var offset by mutableFloatStateOf(0f)
        private set

    /** The sheet's own height in pixels, as measured. */
    var height by mutableFloatStateOf(0f)

    /** The sheet is open again: it sits where it belongs. */
    fun reset() {
        offset = 0f
    }

    /** The finger moved by [delta] pixels, down is positive. */
    fun drag(delta: Float) {
        // At most its own height up: a sheet pulled that far has long passed the point that opens.
        offset = (offset + delta).coerceAtLeast(if (onPullUp != null) -height else 0f)
    }

    /** The finger let go at [velocity] pixels a second (down is positive). */
    suspend fun release(velocity: Float, back: FiniteAnimationSpec<Float>) {
        if (offset < 0f) {
            val open = onPullUp
            if (open != null && (-offset > liftToOpen || velocity < -SlideDecision.FLING_VELOCITY)) {
                open()
                return
            }
            animate(offset, 0f, animationSpec = back) { value, _ -> offset = value }
            return
        }
        if (offset <= 0f) return
        if (offset > height * SlideDecision.SHARE || velocity > SlideDecision.FLING_VELOCITY) {
            onDismiss()
            return
        }
        animate(offset, 0f, animationSpec = back) { value, _ -> offset = value }
    }

    /** Hands what a scrolling content could not use to the sheet, and takes back what the sheet was given first. */
    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput || offset <= 0f || available.y >= 0f) return Offset.Zero
            val taken = maxOf(available.y, -offset)
            drag(taken)
            return Offset(0f, taken)
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput || available.y <= 0f || offset < 0f) return Offset.Zero
            drag(available.y)
            return Offset(0f, available.y)
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            if (offset <= 0f) return Velocity.Zero
            release(available.y, spec)
            return available
        }
    }

    // The spring back of a fling that ended on the sheet itself: set by the host, which knows the reader's motion setting.
    var spec: FiniteAnimationSpec<Float> = snap()
}
