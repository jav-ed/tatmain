package com.example.quran.core.design.components.controls.seek.edge

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.quran.core.design.components.controls.seek.bar.AYAH_SLIDER_DESCRIPTION
import com.example.quran.core.design.components.controls.seek.lens.SeekRuler
import com.example.quran.core.design.feedback.rememberTicks
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedControlsText
import com.example.quran.core.language.words.SharedPagesText
import kotlin.math.abs
import kotlin.math.roundToInt

/** The test tag of the reader's edge slider, see [EdgeSlider]. */
val EDGE_SLIDER_TAG: String get() = SharedControlsText.ayahSlider

private val StripWidth = 40.dp

private val ThumbWidth = 3.dp
private val HeldThumbWidth = 7.dp
private val ThumbHeight = 24.dp
private val HeldThumbHeight = 28.dp
private val ThumbLeft = Spacing.s

// A finger that comes down this close to the thumb takes it where it is, so the text does not jump by the ayat that a fingertip's width holds.
private val GrabRadius = 24.dp

// The gears of [EdgeSteer]: an ayah for every 8 dp in the slow one; fast from 350 dp a second, slow again under 160 once it has stayed there 140 ms. Tuned by hand on the desk; the phone has the last word.
private val FineStep = 8.dp

// The end zones at the top and the foot of the track (owner, 2026-12-05: "a bit of margin").
private val EndZone = 32.dp
private const val FAST_DP_PER_SECOND = 350f
private const val SLOW_DP_PER_SECOND = 160f
private const val SETTLE_MILLIS = 140L

/**
 * The ayah slider on the reader's edge (owner, 2026-12-05): the tiny gold thumb on the left edge, which shows while the reader's own finger moves the text ([rememberEdgeShown]), is a slider over
 * the steps [min] to [max] (the ayat of the surah in view), standing at [value]. Its track is the whole height of the text and the thumb rests where the reader is in the surah: at the top at its
 * start, at the foot near its end. So the room below a finger on it is the ayat ahead and the room above the ayat behind (owner, 2026-12-05: a thumb that started at the foot of a short track at the
 * bottom had no room left to go on). It never travels into another surah.
 *
 * While a finger holds it (the board "the mix", owner 2026-12-05): the thumb grows a little and stays under the finger, the text dims toward the edge, and the dark lens ([EdgeLens]) stands beside the
 * finger. How the finger becomes an ayah is [EdgeSteer]: slowly, ayah by ayah, wherever the finger is; fast, with the rest of the surah spread over the room that is left, so the edges of the screen
 * are its ends, by tens. The phone ticks
 * softly for each ayah, firmly for each ten, and once firmly at the first and the last ayah, where the thumb glows. [onDrag] gets the step at each new step (the text follows at once) and null when the
 * finger goes; [onSeek] gets the step it lets go at, before that null. A finger taken away moves nothing.
 *
 * It is the physical left in every layout direction: the Arabic lines start on the right and end short of the left, so that corner is the freest of the page. A screen reader finds it as "Go to an
 * ayah" with the set-progress action, at any time. Put it in the [Box] that holds the list, after the list. A move composes nothing: the thumb is drawn and the lens placed from [EdgeHold].
 */
@Composable
fun BoxScope.EdgeSlider(listState: LazyListState, value: Int, min: Int, max: Int, words: SeekRuler, onDrag: (Int?) -> Unit, onSeek: (Int) -> Unit, modifier: Modifier = Modifier) {
    require(max > min) { "An edge slider needs at least two steps, it was given $min to $max" }
    val colors = QuranTheme.colors
    val density = LocalDensity.current
    val hold = remember { EdgeHold() }
    val ticks by rememberUpdatedState(rememberTicks())
    val latestValue by rememberUpdatedState(value)
    val latestMin by rememberUpdatedState(min)
    val latestMax by rememberUpdatedState(max)
    val latestDrag by rememberUpdatedState(onDrag)
    val latestSeek by rememberUpdatedState(onSeek)
    val visible = rememberEdgeShown(listState, hold.holding)
    // These animated values are read only while drawing: the thumb grows, the text dims, the thumb glows at an end.
    val grow by animateFloatAsState(if (hold.holding) 1f else 0f, motionSpec(Motion.QUICK_MILLIS), label = "edge thumb")
    val dim by animateFloatAsState(if (hold.holding) 1f else 0f, motionSpec(Motion.QUICK_MILLIS), label = "edge dim")
    val glow by animateFloatAsState(if (hold.atEnd) 1f else 0f, motionSpec(Motion.QUICK_MILLIS), label = "edge end")
    // The height of the edge's box in pixels: the track runs over all of it.
    var boxHeight by remember { mutableIntStateOf(0) }
    val steering = remember { arrayOfNulls<EdgeSteer>(1) }
    val thumbPx = with(density) { ThumbHeight.toPx() }
    val grabPx = with(density) { GrabRadius.toPx() }

    fun restingTop(): Float = (latestValue.coerceIn(latestMin, latestMax) - latestMin).toFloat() / (latestMax - latestMin) * (boxHeight - thumbPx)
    fun stepAt(y: Float): Int = latestMin + (((y - thumbPx / 2) / (boxHeight - thumbPx)).coerceIn(0f, 1f) * (latestMax - latestMin)).roundToInt()

    fun show(step: Int, fine: Boolean) {
        if (step == hold.step) return
        hold.step = step
        latestDrag(step)
        val end = step == hold.min || step == hold.max
        // The end is felt once, firmly; on the way the tick is as fine as the gear.
        ticks.step(fine = fine && !(end && !hold.atEnd))
        hold.atEnd = end
    }

    // [at] is in the strip's own pixels: the strip is the whole height of the box.
    fun start(at: Offset, millis: Long) {
        val y = at.y
        val first = if (abs(y - restingTop() - thumbPx / 2) <= grabPx) latestValue.coerceIn(latestMin, latestMax) else stepAt(y)
        hold.begin(latestMin, latestMax)
        hold.position = first.toFloat()
        hold.fingerY = y
        hold.fine = true
        hold.step = Int.MIN_VALUE
        // The end zones: the last 32 dp of the track and all below it are the last ayah, the first 32 dp and all above the first, so the ends never need the very edge of the screen.
        val zone = with(density) { EndZone.toPx() }
        val steer = with(density) { EdgeSteer(latestMin, latestMax, zone, boxHeight - zone, FineStep.toPx(), FAST_DP_PER_SECOND.dp.toPx(), SLOW_DP_PER_SECOND.dp.toPx(), SETTLE_MILLIS) }
        steer.start(y, first.toFloat(), millis)
        steering[0] = steer
        show(first, fine = true)
    }

    fun move(at: Offset, millis: Long) {
        val steer = checkNotNull(steering[0]) { "The edge slider moved with no drag under way" }
        val y = at.y
        steer.move(y, millis)
        hold.fingerY = y
        hold.position = steer.position
        hold.fine = steer.fine
        show(steer.step(), steer.fine)
    }

    fun end(lifted: Boolean) {
        val step = hold.step
        steering[0] = null
        hold.release()
        // Only a finger that lets go moves anything; the step is told before the drag ends, so the screen still knows which surah it was in.
        if (lifted) latestSeek(step)
        latestDrag(null)
    }

    // The text dims toward the edge while the finger holds it, so the thumb, the lens and the line of the text that follows stand out.
    Box(Modifier.matchParentSize().graphicsLayer { alpha = dim }.background(Brush.horizontalGradient(listOf(colors.scrim, colors.scrim.copy(alpha = colors.scrim.alpha * DIM_FAR)))))
    // The edge catches a finger only while the thumb is there, so the text can be swiped right to its edge the rest of the time.
    val grab = if (visible) Modifier.pointerInput(Unit) { detectEdgeDrag(::start, ::move, ::end) } else Modifier
    Box(modifier.matchParentSize().navigationBarsPadding().padding(top = Spacing.l, bottom = Spacing.l).onSizeChanged { boxHeight = it.height }) {
        EdgeFade(visible, Modifier.align(AbsoluteAlignment.TopLeft).width(StripWidth).fillMaxHeight()) {
            Canvas(Modifier.width(StripWidth).fillMaxHeight()) {
                val bottom = size.height
                val x = ThumbLeft.toPx() + ThumbWidth.toPx() / 2f
                // The track: a hairline that fades at its two ends, so it reads as the height of the surah and not as a rule.
                val line = Brush.verticalGradient(0f to Color.Transparent, 0.06f to colors.divider, 0.94f to colors.divider, 1f to Color.Transparent, startY = 0f, endY = bottom)
                drawLine(line, Offset(x, 0f), Offset(x, bottom), strokeWidth = 1.dp.toPx())
                // The thumb: under the finger while it holds, at the value otherwise; wider and taller while held, with a halo that is brighter at an end.
                val width = lerp(ThumbWidth.toPx(), HeldThumbWidth.toPx(), grow)
                val height = lerp(ThumbHeight.toPx(), HeldThumbHeight.toPx(), grow)
                val thumbTop = if (hold.holding) (hold.fingerY - height / 2f).coerceIn(0f, bottom - height) else restingTop()
                val left = x - width / 2f
                if (grow > 0f) {
                    val halo = (HALO.toPx() * (1f + glow)).coerceAtLeast(0f)
                    drawRoundRect(colors.ornament.copy(alpha = (HALO_ALPHA + END_HALO_ALPHA * glow) * grow), Offset(left - halo, thumbTop - halo), Size(width + 2 * halo, height + 2 * halo), CornerRadius(width / 2f + halo))
                }
                // Gold: the green of the recited ayah's side bar stands on the same edge, and the gold of the thin rules tells the two apart.
                drawRoundRect(colors.ornament, Offset(left, thumbTop), Size(width, height), CornerRadius(width / 2f))
            }
        }
        Box(
            Modifier
                .align(AbsoluteAlignment.TopLeft)
                .width(StripWidth)
                .fillMaxHeight()
                .testTag(EDGE_SLIDER_TAG)
                // The step is read here as state, so the screen reader hears the ayat a finger passes without the slider being composed again for them.
                .semantics {
                    val shown = if (hold.holding) hold.step else latestValue.coerceIn(latestMin, latestMax)
                    val last = if (hold.holding) hold.max else latestMax
                    contentDescription = AYAH_SLIDER_DESCRIPTION
                    stateDescription = SharedPagesText.ayahOf(shown, last)
                    progressBarRangeInfo = ProgressBarRangeInfo(shown.toFloat(), (if (hold.holding) hold.min else latestMin).toFloat()..last.toFloat())
                    setProgress { target -> latestSeek(target.roundToInt().coerceIn(latestMin, latestMax)); true }
                }
                .then(grab),
        )
        EdgeLens(hold, words) { boxHeight }
    }
}

private const val DIM_FAR = 0.35f
private val HALO = 4.dp
private const val HALO_ALPHA = 0.14f
private const val END_HALO_ALPHA = 0.3f
