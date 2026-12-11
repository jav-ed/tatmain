package com.example.quran.core.design.components.controls.seek.bar

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Density
import com.example.quran.core.design.components.controls.seek.lens.Ruler
import com.example.quran.core.design.components.controls.seek.lens.ScrubGear
import com.example.quran.core.design.components.controls.seek.lens.ScrubLens
import com.example.quran.core.design.components.controls.seek.lens.ScrubState
import com.example.quran.core.design.components.controls.seek.lens.SeekRuler
import com.example.quran.core.design.feedback.Ticks
import com.example.quran.core.design.feedback.rememberTicks
import kotlin.math.roundToInt

/**
 * A sideways slide over something that is not a seek bar steers it like one (owner, 2026-12-04: the middle of the player bar, between the reciter's face and the play button, moves the recitation
 * ayah by ayah). The finger may come down anywhere on it and starts at the step that is now ([rememberSlideSeek]'s value), not at a step under it, since nothing under it is a track; its sideways
 * travel across the whole area covers all the steps once, and going up steers finer ([ScrubGear]), as on the bar. While it slides the lens of the seek bar stands over [SlideSeekLens]; the step is
 * handed on when the finger lets go, and a finger taken away moves nothing. A tap and a finger that first goes up are left to what is under it ([detectScrub] with sideways).
 *
 * Like the bar, a move composes nothing: the place is [ScrubState], read by the drawing of the lens and, through [fraction], by the drawing of the caller.
 */
@Stable
class SlideSeek internal constructor(internal val min: Int, internal val max: Int, internal val words: SeekRuler) {
    internal val scrub = ScrubState()
    private val ticker = StepTicker()

    // How many dp of sideways travel one step takes before the finger goes up: the width of the area over all the steps. The lens reads it when it comes, so it is state.
    internal var coarseDpPerStep by mutableFloatStateOf(1f)
        private set

    // The latest of what the caller gave, written after each composition: plain fields, read only when a finger comes, moves or goes.
    internal var value = min
    internal var onSeek: (Int) -> Unit = {}
    internal var ticks: Ticks? = null

    /** How far along the steps the finger is while it slides (0 at the first, 1 at the last), null while it does not. Read it in drawing, so a move draws and composes nothing. */
    fun fraction(): Float? = if (!scrub.holding) null else ((scrub.position - min) / (max - min)).coerceIn(0f, 1f)

    internal fun begin(widthPx: Float, density: Density): Float {
        coarseDpPerStep = with(density) { widthPx.toDp().value } / (max - min)
        val start = value.coerceIn(min, max).toFloat()
        ticker.reset(start, Ruler.finestUnit(ScrubGear.dpPerStep(0f, coarseDpPerStep)))
        return start
    }

    internal fun steer(position: Float, dx: Float, lift: Float, density: Density): Float =
        with(density) { ScrubGear.move(position, dx.toDp().value, lift.toDp().value, coarseDpPerStep, min, max) }

    internal fun change(position: Float, lift: Float, density: Density) {
        val liftDp = with(density) { lift.toDp().value }
        scrub.hold(position, liftDp)
        val unit = Ruler.finestUnit(ScrubGear.dpPerStep(ScrubGear.zoom(liftDp), coarseDpPerStep))
        if (ticker.crossed(position, unit)) checkNotNull(ticks) { "A slide moved before its first composition gave it the phone's ticks" }.step(fine = unit == 1)
    }

    internal fun end(position: Float?) {
        scrub.release()
        if (position != null) onSeek(position.roundToInt())
    }
}

/** A slide over the steps from [min] to [max] that stands at [value] and hands the step a finger lets go at to [onSeek]; [words] are those of its lens. */
@Composable
fun rememberSlideSeek(value: Int, min: Int, max: Int, words: SeekRuler, onSeek: (Int) -> Unit): SlideSeek {
    require(max > min) { "A slide needs at least two steps to move between, it was given $min to $max" }
    val seek = remember(min, max, words) { SlideSeek(min, max, words) }
    val ticks = rememberTicks()
    SideEffect {
        seek.value = value
        seek.onSeek = onSeek
        seek.ticks = ticks
    }
    return seek
}

/** The area the finger slides on: put it on the part that takes the slide (the middle of the player bar), the lens goes with [SlideSeekLens] on the part it should stand over. */
fun Modifier.slideSeek(seek: SlideSeek): Modifier = pointerInput(seek) {
    detectScrub(
        begin = { seek.begin(size.width.toFloat(), this) },
        steer = { position, dx, lift -> seek.steer(position, dx, lift, this) },
        onChange = { position, lift -> seek.change(position, lift, this) },
        onEnd = seek::end,
        sideways = true,
    )
}

/** The lens of [seek], standing over the top of this box as wide as it while a finger slides (the same dark glass as on the seek bar, [ScrubLens]). */
@Composable
fun BoxScope.SlideSeekLens(seek: SlideSeek) = ScrubLens(seek.scrub, seek.min, seek.max, seek.coarseDpPerStep, seek.words)
