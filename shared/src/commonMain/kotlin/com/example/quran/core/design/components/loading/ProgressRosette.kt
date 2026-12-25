package com.example.quran.core.design.components.loading

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import kotlinx.coroutines.launch

/** What the rosette is doing: each is a moment of the install story (Project_Manag/Docs/Investigation/Downloads/install_Experience.md). */
enum class RosetteMood {
    /** Waiting its turn: only the faint outline. */
    Waiting,

    /** The outline is drawn along as the bytes arrive. */
    Tracing,

    /** Checking or making ready: the rosette turns slowly, calmly. */
    Turning,

    /** Putting it in place: the rosette pulses once. */
    Pulsing,

    /** Done: the rosette fills, two soft rings go outward, a fine keyline draws itself round inside its edge and a tick is drawn in the middle. */
    Done,

    /** It did not work: the rosette dims and rests. No red, no shaking. */
    Settled,
}

/**
 * The scene of the install: the six-petal rosette of the circle keyline (see [rosettePath]), which replaced the eight-pointed star of the icon on 2026-10-12 because the star was overused. [fraction] is how much of the outline is drawn while [mood] is
 * [RosetteMood.Tracing]. It is decorative, a screen reader hears the steps in words instead. With less motion asked for
 * ([LocalSystemReducesMotion]) nothing loops or travels: the outline takes its length at once and the fill simply appears.
 */
@Composable
fun ProgressRosette(mood: RosetteMood, fraction: Float, modifier: Modifier = Modifier, size: Dp = 168.dp) {
    val colors = QuranTheme.colors
    val reduced = LocalSystemReducesMotion.current

    // The outline travels to each new length instead of jumping: the bytes arrive in bursts, the line should not.
    val traced by animateFloatAsState(
        targetValue = when (mood) {
            RosetteMood.Waiting -> 0f
            RosetteMood.Tracing -> fraction.coerceIn(0f, 1f)
            RosetteMood.Settled -> fraction.coerceIn(0f, 1f)
            else -> 1f
        },
        animationSpec = motionSpec(Motion.SLOW_MILLIS),
    )
    val turning = if (mood == RosetteMood.Turning && !reduced) {
        val transition = rememberInfiniteTransition()
        transition.animateFloat(0f, FULL_TURN, infiniteRepeatable(tween(Motion.SLOW_TURN_MILLIS, easing = LinearEasing), RepeatMode.Restart)).value
    } else {
        0f
    }
    val pulse = remember { Animatable(1f) }
    val fill = remember { Animatable(0f) }
    val rings = remember { Animatable(0f) }
    val keyline = remember { Animatable(0f) }
    LaunchedEffect(mood, reduced) {
        when (mood) {
            RosetteMood.Pulsing -> if (!reduced) {
                // One breath, in and out, with no overshoot: the language of the app is never bouncy (owner's design language Q1, decided 2026-10-10).
                pulse.animateTo(PULSE_PEAK, tween(Motion.STANDARD_MILLIS, easing = FastOutSlowInEasing))
                pulse.animateTo(1f, tween(Motion.SLOW_MILLIS, easing = FastOutSlowInEasing))
            }
            RosetteMood.Done -> {
                pulse.snapTo(1f)
                if (reduced) {
                    fill.snapTo(1f)
                    keyline.snapTo(1f)
                } else {
                    fill.animateTo(1f, tween(Motion.DONE_MILLIS))
                    rings.snapTo(0f)
                    // The rings go out while the keyline is drawn round inside.
                    launch { keyline.animateTo(1f, tween(Motion.CELEBRATION_MILLIS, easing = FastOutSlowInEasing)) }
                    rings.animateTo(1f, tween(Motion.CELEBRATION_MILLIS))
                }
            }
            else -> {
                pulse.snapTo(1f)
                fill.snapTo(0f)
                rings.snapTo(0f)
                keyline.snapTo(0f)
            }
        }
    }

    // A rosette that rests after a failure is dimmer than a waiting one, and still there to be seen.
    val outline = if (mood == RosetteMood.Settled) colors.ornament.copy(alpha = SETTLED_OUTLINE_ALPHA) else colors.divider.copy(alpha = OUTLINE_ALPHA)
    Canvas(
        modifier = modifier.size(size).graphicsLayer { rotationZ = turning; scaleX = pulse.value; scaleY = pulse.value }.clearAndSetSemantics { },
    ) {
        val center = Offset(this.size.width / 2, this.size.height / 2)
        val radius = this.size.minDimension / 2 * ROSETTE_SHARE
        val rosette = rosettePath(center, radius)
        val line = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        // The rings of a finished install: the same rosette, bigger and fainter, twice, one after the other.
        if (rings.value > 0f && rings.value < 1f) {
            for ((delay, strength) in listOf(0f to RING_STRENGTH, RING_LAG to RING_STRENGTH / 2)) {
                val t = ((rings.value - delay) / (1f - delay)).coerceIn(0f, 1f)
                if (t > 0f && t < 1f) {
                    drawPath(rosettePath(center, radius * (1f + RING_GROWTH * t)), colors.accent.copy(alpha = strength * (1f - t)), style = line)
                }
            }
        }
        drawPath(rosette, outline, style = line)
        if (traced > 0f) {
            drawPath(rosette.upTo(traced, closed = true), colors.accent.copy(alpha = if (mood == RosetteMood.Settled) SETTLED_ALPHA else 1f), style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        if (fill.value > 0f) {
            drawPath(rosette, colors.accent.copy(alpha = fill.value))
        }
        // The finished seal: a fine keyline of the ornament gold inlaid near the edge (gold lines on the deep color), drawn once round after the fill, as a line is cut into a tile. The six circles the rosette is made of
        // were tried here first and read as the "seed of life" figure of esoteric geometry, a symbol we keep away from as we keep away from the single eye (design review of the install sheet, 2026-12-02).
        if (keyline.value > 0f) {
            val inlay = rosettePath(center, radius * KEYLINE_SHARE)
            // In a dark theme the accent is light and the gold sinks into it, so the line takes the color on the accent there.
            val ink = if (colors.isDark) colors.onAccent else colors.ornament
            drawPath(inlay.upTo(keyline.value, closed = true), ink.copy(alpha = fill.value * KEYLINE_ALPHA), style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            // The tick says that it is done: a filled rosette alone was a large shape without a meaning (owner, 2026-12-25). It stands while the keyline is still on its way.
            val tick = tickPath(center, radius).upTo((keyline.value / TICK_SHARE_OF_KEYLINE).coerceAtMost(1f), closed = false)
            drawPath(tick, colors.onAccent, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** The first [share] of this line, as a pen has drawn it so far. */
private fun Path.upTo(share: Float, closed: Boolean): Path {
    val measure = PathMeasure().also { it.setPath(this, closed) }
    return Path().also { measure.getSegment(0f, measure.length * share, it, true) }
}

private fun tickPath(center: Offset, radius: Float) = Path().apply {
    moveTo(center.x - radius * 0.30f, center.y + radius * 0.02f)
    lineTo(center.x - radius * 0.08f, center.y + radius * 0.24f)
    lineTo(center.x + radius * 0.32f, center.y - radius * 0.20f)
}

private const val FULL_TURN = 360f
private const val PULSE_PEAK = 1.06f
private const val OUTLINE_ALPHA = 0.6f
private const val SETTLED_ALPHA = 0.45f
private const val SETTLED_OUTLINE_ALPHA = 0.4f
private const val ROSETTE_SHARE = 0.72f
private const val RING_GROWTH = 0.42f
private const val RING_STRENGTH = 0.5f
private const val RING_LAG = 0.3f
private const val KEYLINE_ALPHA = 0.95f
private const val KEYLINE_SHARE = 0.8f
private const val TICK_SHARE_OF_KEYLINE = 0.5f
