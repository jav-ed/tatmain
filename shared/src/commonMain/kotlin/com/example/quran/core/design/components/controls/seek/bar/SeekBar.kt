package com.example.quran.core.design.components.controls.seek.bar

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.seek.lens.Ruler
import com.example.quran.core.design.components.controls.seek.lens.ScrubGear
import com.example.quran.core.design.components.controls.seek.lens.ScrubLens
import com.example.quran.core.design.components.controls.seek.lens.ScrubState
import com.example.quran.core.design.components.controls.seek.lens.SeekRuler
import com.example.quran.core.design.feedback.rememberTicks
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import kotlin.math.abs
import kotlin.math.roundToInt

private val ThumbSize = 16.dp
private val HeldThumbSize = 22.dp
private val TrackHeight = 3.dp
private val TrackCorner = 2.dp

// The notch that keeps the place of what plays while a finger holds another step: 1.5 times the track above and below it, so it reads at arm's length (manager, 2026-12-11).
private val NotchWidth = 3.dp
private val NotchHeight = TrackHeight * 4

// A finger that comes down this close to the thumb takes the thumb where it is: on a bar of 286 steps the thumb is 16 dp wide, and a finger that lands at its edge must not make the recitation jump
// by the ayat that 8 dp hold.
private val GrabRadius = 24.dp

/**
 * A seek bar over whole steps from [min] to [max]: a thin track with a thumb at [value], and the part that has been played in the accent. It is the bar of the recitation player (the
 * ayat of a surah), of the adhan player (the milliseconds of a recording) and of the home's hour of the day. A tap or a drag picks a step, and [onSeek] is told when the finger lets go (a drag does not restart what
 * plays at every step it passes). While the finger is down the thumb stays under it and [onDrag] says where it is (null when it lets go), so a time beside the bar can follow it. The screen
 * reader gets the same through its own set-progress action, with [description] as the name of the bar and [stateText] as what a step is called ("Ayah 3 of 7").
 *
 * A bar with many steps (the 286 ayat of Al-Baqarah are about 1 dp each) cannot be aimed at with a fingertip, so it can be given a [ruler]: while the finger is down a lens rises over the bar with the step
 * under the finger in large figures and the ruler of the steps around it, and a finger that goes up from the bar steers finer, one step for a few dp, as far as the ruler under it shows ([ScrubGear],
 * [ScrubLens]). With [keepsPlace] a gold notch stays where the value is while the finger holds another step, so the listener sees what plays and where they are going; it goes when the finger lets go. Such a bar keeps its thumb where it was when the finger comes down close to it, and carries the finger's moves on from there, and still goes where the finger taps. A bar without a
 * ruler is the plain bar: the thumb is where the finger is.
 *
 *
 * A move of the finger changes the position at every frame, and it composes nothing: the position is state ([ScrubState]) that the placing of the thumb, the drawing of the played part and of the lens, and the
 * screen reader read, so a drag is a few placements and a few drawings and not a recomposition of the bar and its lens at every frame.
 */
@Composable
fun SeekBar(
    // Read in layout, drawing and semantics only: a playing recording moves the thumb without composing the bar again.
    value: () -> Int,
    min: Int,
    max: Int,
    onSeek: (Int) -> Unit,
    description: String,
    stateText: (Int) -> String,
    modifier: Modifier = Modifier,
    onDrag: (Int?) -> Unit = {},
    ruler: SeekRuler? = null,
    keepsPlace: Boolean = false,
    // The steps a screen reader hears. A bar over milliseconds speaks whole seconds: each change it reports makes Android
    // re-check the whole screen for every accessibility service (a password manager too), ten times a second while it plays.
    spokenStep: Int = 1,
    // Custom tracks share the same touch, keyboard and accessibility range. They draw their own playhead.
    track: (@Composable (fraction: () -> Float) -> Unit)? = null,
) {
    require(max >= min) { "A seek bar needs a last step ($max) that is not before its first ($min)" }
    val colors = QuranTheme.colors
    val density = LocalDensity.current
    val latestSeek by rememberUpdatedState(onSeek)
    val latestDrag by rememberUpdatedState(onDrag)
    val latestValue by rememberUpdatedState(value)
    var width by remember { mutableStateOf(0) }
    val scrub = remember { ScrubState() }
    val ticker = remember { StepTicker() }
    // The tick of the phone is read when the finger passes a step, not when the drag began: the reader may switch the vibration while they hold the bar.
    val ticks by rememberUpdatedState(rememberTicks())
    val thumbPx = if (track == null) with(density) { ThumbSize.toPx() } else 0f
    val grabPx = with(density) { GrabRadius.toPx() }
    val steps = (max - min).coerceAtLeast(1)

    // The room the finger has for each step on the bar itself: the thumb's own width is not part of the track.
    fun span() = (width - thumbPx).coerceAtLeast(1f)

    fun stepAt(x: Float): Int = (((x - thumbPx / 2) / span()).coerceIn(0f, 1f) * (max - min)).roundToInt() + min

    fun coarseDpPerStep() = with(density) { (span() / steps).toDp().value }

    // Where the bar stands, in steps: under the finger while it holds the bar, otherwise where the recitation is. Only the layout, the drawing and the screen reader read this, never the composition.
    fun position(): Float = if (scrub.holding) scrub.position else latestValue().toFloat()
    val spoken by remember(spokenStep) { derivedStateOf { position().roundToInt() / spokenStep * spokenStep } }

    // The middle of the thumb, and so the end of the played part, in pixels from the start of the bar.
    fun centre(): Float = thumbPx / 2 + (position().coerceIn(min.toFloat(), max.toFloat()) - min) / steps * span()

    fun hold(position: Float, liftDp: Float) {
        val before = if (scrub.holding) scrub.position.roundToInt() else null
        scrub.hold(position, liftDp)
        if (position.roundToInt() != before) latestDrag(position.roundToInt())
    }

    fun letGo(position: Float?) {
        scrub.release()
        latestDrag(null)
        // Only a finger that lets go moves the recitation; one that was taken away (a cancel) leaves everything where it was.
        if (position != null) latestSeek(position.roundToInt())
    }

    fun plainDrag() = Modifier.pointerInput(min, max) {
        detectHorizontalDragGestures(
            onDragStart = { hold(stepAt(it.x).toFloat(), 0f) },
            onHorizontalDrag = { change, _ -> change.consume(); hold(stepAt(change.position.x).toFloat(), 0f) },
            onDragEnd = { letGo(if (scrub.holding) scrub.position else null) },
            onDragCancel = { letGo(null) },
        )
    }
    // Where the thumb stands while nothing holds it, in pixels from the start of the bar.
    fun restingCentre(): Float = thumbPx / 2 + (latestValue() - min).toFloat() / steps * span()

    // A finger that starts near the thumb keeps the thumb where it was and moves it from there; one that starts elsewhere takes the step under it.
    fun begin(x: Float): Float {
        val start = if (abs(x - restingCentre()) <= grabPx) latestValue() else stepAt(x)
        ticker.reset(start.toFloat(), Ruler.finestUnit(ScrubGear.dpPerStep(0f, coarseDpPerStep())))
        return start.toFloat()
    }

    fun steer(position: Float, dx: Float, lift: Float): Float = with(density) { ScrubGear.move(position, dx.toDp().value, lift.toDp().value, coarseDpPerStep(), min, max) }

    fun change(position: Float, lift: Float) {
        val liftDp = with(density) { lift.toDp().value }
        hold(position, liftDp)
        val unit = Ruler.finestUnit(ScrubGear.dpPerStep(ScrubGear.zoom(liftDp), coarseDpPerStep()))
        if (ticker.crossed(position, unit)) ticks.step(fine = unit == 1)
    }

    fun rulerDrag() = Modifier.pointerInput(min, max) { detectScrub(::begin, ::steer, ::change, ::letGo) }

    val thumbSize by animateDpAsState(if (scrub.holding && ruler != null) HeldThumbSize else ThumbSize, motionSpec(Motion.QUICK_MILLIS))
    val thumbSizePx = with(density) { thumbSize.toPx() }
    val accent = colors.accent

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .onSizeChanged { width = it.width }
            .pointerInput(min, max) { detectTapGestures { latestSeek(stepAt(it.x)) } }
            .then(if (ruler == null) plainDrag() else rulerDrag())
            // A node of its own: the sheet around it merges everything that does not stand alone, which would hide the bar from a screen reader. The position is read here as state, so the screen reader
            // hears the steps a finger passes without the bar being composed again for them.
            .semantics(mergeDescendants = true) {
                val shown = spoken
                contentDescription = description
                stateDescription = stateText(shown)
                progressBarRangeInfo = ProgressBarRangeInfo(shown.toFloat(), min.toFloat()..max.toFloat())
                setProgress { target -> latestSeek(target.roundToInt().coerceIn(min, max)); true }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (track != null) {
            track { ((position() - min) / steps).coerceIn(0f, 1f) }
            return@Box
        }
        Box(Modifier.fillMaxWidth().height(TrackHeight).clip(RoundedCornerShape(TrackCorner)).background(colors.divider))
        // The played part ends under the middle of the thumb. It is drawn to that length (the drawing reads the position), not given it as a width, which would be a recomposition at every move.
        Box(Modifier.fillMaxWidth().height(TrackHeight).drawBehind { drawRoundRect(accent, size = Size(centre(), size.height), cornerRadius = CornerRadius(TrackCorner.toPx())) })
        if (keepsPlace && scrub.holding) {
            val notch = with(density) { NotchWidth.toPx() }
            Box(Modifier.offset { IntOffset((restingCentre() - notch / 2).roundToInt(), 0) }.size(NotchWidth, NotchHeight).clip(RoundedCornerShape(TrackCorner)).background(colors.ornament))
        }
        Box(
            Modifier
                .offset { IntOffset((centre() - thumbSizePx / 2).roundToInt(), 0) }
                .size(thumbSize)
                .clip(CircleShape)
                .background(colors.accent),
        )
        if (ruler != null) ScrubLens(scrub, min, max, coarseDpPerStep(), ruler)
    }
}
