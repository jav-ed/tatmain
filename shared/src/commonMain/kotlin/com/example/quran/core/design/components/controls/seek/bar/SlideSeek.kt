package com.example.quran.core.design.components.controls.seek.bar

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.example.quran.core.design.components.controls.seek.lens.FloatingLens
import com.example.quran.core.design.components.controls.seek.lens.Ruler
import com.example.quran.core.design.components.controls.seek.lens.ScrubGear
import com.example.quran.core.design.components.controls.seek.lens.ScrubState
import com.example.quran.core.design.components.controls.seek.lens.SeekRuler
import com.example.quran.core.design.components.controls.seek.selector.SelectorBackground
import com.example.quran.core.design.components.controls.seek.selector.SelectorFace
import com.example.quran.core.design.components.controls.seek.selector.SelectorStyle
import com.example.quran.core.design.feedback.Ticks
import com.example.quran.core.design.feedback.rememberTicks
import kotlin.math.roundToInt

/**
 * A sideways slide over something that is not a seek bar steers it like one (owner, 2026-12-04: the middle of the player bar, between the reciter's face and the play button, moves the recitation
 * ayah by ayah). The finger may come down anywhere on it and starts at the step that is now ([rememberSlideSeek]'s value), not at a step under it, since nothing under it is a track; its sideways
 * travel across the whole area covers all the steps once, and going up steers finer ([ScrubGear]), as on the bar. While it slides the lens of the seek bar stands over [SlideSeekLens]; the step is
 * handed on when the finger lets go, and a finger taken away moves nothing. A tap and a finger that first goes up are left to what is under it ([detectScrub] with sideways).
 *
 * Only crossing into precision or cancellation changes the hints. Ordinary moves draw directly from [ScrubState].
 */
@Stable
class SlideSeek internal constructor(
    internal val min: Int,
    internal val max: Int,
    internal val words: SeekRuler,
    internal val style: SelectorStyle,
    private val direction: LayoutDirection,
) {
    internal val scrub = ScrubState()
    private val ticker = StepTicker()

    // How many dp of sideways travel one step takes before the finger goes up: the width of the area over all the steps. The lens reads it when it comes, so it is state.
    internal var coarseDpPerStep by mutableFloatStateOf(1f)
        private set

    internal var value by mutableIntStateOf(min)
    internal var cancelling by mutableStateOf(false)
        private set
    internal var frame: LayoutCoordinates? = null
    internal var input: LayoutCoordinates? = null
    internal var onSeek: (Int) -> Unit = {}
    internal var ticks: Ticks? = null

    /** How far along the steps the finger is while it slides (0 at the first, 1 at the last), null while it does not. Read it in drawing, so a move draws and composes nothing. */
    fun fraction(): Float? = if (!scrub.holding || cancelling) null else ((scrub.position - min) / (max - min)).coerceIn(0f, 1f)

    internal fun begin(widthPx: Float, density: Density): Float {
        cancelling = false
        coarseDpPerStep = with(density) { widthPx.toDp().value } / (max - min)
        val start = value.coerceIn(min, max).toFloat()
        ticker.reset(start, Ruler.finestUnit(ScrubGear.dpPerStep(0f, coarseDpPerStep)))
        return start
    }

    // The drag begins on the words, but the ribbon is aligned with the whole bar, including its portrait and play control.
    internal fun overCancel(point: Offset, density: Density): Boolean {
        val anchor = checkNotNull(frame) { "A quick ayah drag needs the player or preview frame before it can locate Cancel" }
        val origin = checkNotNull(input) { "A quick ayah drag needs the location of the words under the finger" }
        val local = anchor.localPositionOf(origin, point)
        val width = anchor.size.width.toFloat()
        val leading = if (direction == LayoutDirection.Rtl) width - local.x else local.x
        val scale = density.density
        val inside = style.cancels(leading / scale, local.y / scale, width / scale, cancelling)
        if (inside && !cancelling) checkNotNull(ticks) { "Cancel was reached before touch feedback was attached" }.done()
        cancelling = inside
        return inside
    }

    internal fun steer(position: Float, dx: Float, lift: Float, density: Density): Float =
        with(density) { ScrubGear.move(position, dx.toDp().value, lift.toDp().value, coarseDpPerStep, min, max) }

    internal fun change(position: Float, lift: Float, density: Density) {
        val liftDp = with(density) { lift.toDp().value }
        scrub.hold(position, liftDp)
        if (cancelling) return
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
fun rememberSlideSeek(value: Int, min: Int, max: Int, words: SeekRuler, style: SelectorStyle, onSeek: (Int) -> Unit): SlideSeek {
    require(max > min) { "A slide needs at least two steps to move between, it was given $min to $max" }
    val direction = LocalLayoutDirection.current
    val seek = remember(min, max, words, style, direction) { SlideSeek(min, max, words, style, direction) }
    val ticks = rememberTicks()
    SideEffect {
        seek.value = value
        seek.onSeek = onSeek
        seek.ticks = ticks
    }
    return seek
}

internal fun Modifier.selectorAnchor(seek: SlideSeek?): Modifier =
    if (seek == null) this else onPlaced { seek.frame = it }

/** The area the finger slides on: put it on the part that takes the slide (the middle of the player bar), the lens goes with [SlideSeekLens] on the part it should stand over. */
fun Modifier.slideSeek(seek: SlideSeek): Modifier = onPlaced { seek.input = it }.pointerInput(seek) {
    detectScrub(
        begin = { seek.begin(size.width.toFloat(), this) },
        steer = { position, dx, lift -> seek.steer(position, dx, lift, this) },
        onChange = { position, lift -> seek.change(position, lift, this) },
        onEnd = seek::end,
        sideways = true,
        cancelAt = { seek.overCancel(it, this) },
    )
}

@Composable
fun BoxScope.SlideSeekLens(seek: SlideSeek, background: SelectorBackground) {
    FloatingLens(seek.scrub.holding) { SelectorFace(seek, background) }
}
