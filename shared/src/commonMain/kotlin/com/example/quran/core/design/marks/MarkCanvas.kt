package com.example.quran.core.design.marks

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import kotlinx.coroutines.delay

/** How long one part of a mark takes to draw itself on: the slow movement of the app, the one the reader watches. */
const val MARK_PART_MILLIS = Motion.SLOW_MILLIS

/** How long after the part before it a part begins, so a mark is drawn one part after another and not all at once. */
const val MARK_PART_STAGGER_MILLIS = 24

/** How long a mark of so many [Mark.pieces] takes to draw itself on, from its first part beginning to its last one ending. */
fun markDrawOnMillis(pieces: Int): Int {
    require(pieces > 0) { "A mark has pieces, got $pieces" }
    return MARK_PART_MILLIS + (pieces - 1) * MARK_PART_STAGGER_MILLIS
}

// A filled part comes in from this share of its size, and with the small overshoot of this curve it settles into its place.
private const val GROW_FROM = 0.4f
private val GROW_EASING = CubicBezierEasing(0.2f, 0.9f, 0.3f, 1.15f)

/**
 * Draws [mark] into the square of this scope: every part in the [ornament] colour mixed into [behind] by its tone, strokes with round ends and joins. The colours are opaque on purpose: the parts of a mark
 * overlap, and a transparent overlap would show as a seam. The frame of the mark is scaled to the size of the scope by the canvas, so no path is changed and a mark can be kept and drawn again.
 *
 * [drawingMillis] is how long the mark has been drawing itself on, or null for a mark that is there. Each part begins [MARK_PART_STAGGER_MILLIS] after the one before and takes [MARK_PART_MILLIS]: a stroke is
 * drawn along its length as if by a pen, a filled part grows from its pivot (or the middle of its lower edge) and comes in.
 *
 * [wakeMillis] is how long the mark has been awake, or null for a mark at rest: the parts that carry a [Wake] move as `wakeFrame` says over [MARK_WAKE_MILLIS] and the others stand still.
 */
fun DrawScope.drawMark(mark: Mark, behind: Color, ornament: Color, drawingMillis: Float? = null, wakeMillis: Float? = null) {
    val factor = size.minDimension / MARK_FRAME
    withTransform({ scale(factor, factor, pivot = Offset.Zero) }) {
        // How many parts of each movement came before this one: the parts that move the same way follow each other, see wakeFrame.
        val seen = IntArray(Wake.entries.size)
        var piece = -1
        mark.parts.forEach { part ->
            // A joined part is drawn on and wakes in step with the part it belongs to.
            if (!part.joined) {
                piece++
                seen[part.wake.ordinal]++
            }
            val order = (seen[part.wake.ordinal] - 1).coerceAtLeast(0)
            val shown = if (drawingMillis == null) 1f else ((drawingMillis - piece * MARK_PART_STAGGER_MILLIS) / MARK_PART_MILLIS).coerceIn(0f, 1f)
            if (shown <= 0f) return@forEach
            val color = lerp(behind, ornament, part.tone.share)
            if (wakeMillis == null || part.wake == Wake.None) drawPart(part, color, shown)
            else withWake(part, wakeFrame(part.wake, wakeMillis / MARK_WAKE_MILLIS, order)) { drawPart(part, color, shown) }
        }
    }
}

// What stands on something (a leaf, a flame, the drop) turns and stretches about its foot, and what spreads, swells or breathes does it about its middle.
private fun DrawScope.withWake(part: MarkPart, frame: WakeFrame, draw: DrawScope.() -> Unit) {
    val box = part.bounds
    val pivot = part.pivot ?: if (part.wake in FOOTED) Offset(box.center.x, box.bottom) else box.center
    withTransform({
        translate(0f, frame.shiftY)
        rotate(frame.degrees, pivot)
        scale(frame.scaleX, frame.scaleY, pivot)
    }) { draw() }
}

private val FOOTED = setOf(Wake.Sway, Wake.Flicker, Wake.Fall)

// [shown] is how much of the part has been drawn on, from 0 to 1.
private fun DrawScope.drawPart(part: MarkPart, color: Color, shown: Float) {
    val width = part.stroke
    if (width != null) {
        // One dash as long as the pen has gone and a gap longer than the whole line: what the pen has not reached is not drawn.
        val dash = if (shown >= 1f) null else PathEffect.dashPathEffect(floatArrayOf(part.length * FastOutSlowInEasing.transform(shown), part.length * 4f))
        drawPath(part.path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash))
        return
    }
    if (shown >= 1f) return drawPath(part.path, color)
    val grown = GROW_FROM + (1f - GROW_FROM) * GROW_EASING.transform(shown)
    val base = part.pivot ?: Offset(part.bounds.center.x, part.bounds.bottom)
    // Transparent only while it comes in: a part at rest is as opaque as every part of a mark.
    withTransform({ scale(grown, grown, pivot = base) }) { drawPath(part.path, color, alpha = (shown * 2f).coerceAtMost(1f)) }
}

/**
 * A square [side] wide that draws [mark]. [drawOn] makes the mark draw itself on when it first appears, over [markDrawOnMillis]; with less motion asked for ([LocalSystemReducesMotion]) it is
 * there from the start. It is a picture, not a control: it says nothing to a screen reader, and the words beside it do.
 *
 * The mark wakes (block Z-D15 of the duas redesign): one run of [MARK_WAKE_MILLIS] in which its parts that carry a [Wake] move, no loop. It runs each time [wake] is raised (a press on the tile of an emblem), and
 * once when the drawing on has ended where [wakeAfterDrawOn] asks for it (an emblem that stands alone, as the hero of a dua does). With less motion asked for it never wakes.
 */
@Composable
fun MarkCanvas(mark: Mark, side: Dp, behind: Color, ornament: Color, modifier: Modifier = Modifier, drawOn: Boolean = false, wakeAfterDrawOn: Boolean = false, wake: Int = 0) {
    val total = markDrawOnMillis(mark.pieces).toFloat()
    val reduced = LocalSystemReducesMotion.current
    val drawing = drawOn && !reduced
    val clock = remember(mark, drawing) { Animatable(if (drawing) 0f else total) }
    if (drawing) LaunchedEffect(clock) { clock.animateTo(total, tween(total.toInt(), easing = LinearEasing)) }
    // At the end of its run a mark is at rest, which is also where it begins.
    val waking = remember(mark) { Animatable(MARK_WAKE_MILLIS.toFloat()) }
    // Decided once, when the mark first appears: a page stops arriving just as its emblem has been drawn on, and a decision that followed the page would cancel the wake it is waiting for.
    val wakesAfterDrawOn = remember(mark) { wakeAfterDrawOn && drawing && wake == 0 }
    LaunchedEffect(mark, wake, wakesAfterDrawOn) {
        if (reduced || (wake == 0 && !wakesAfterDrawOn)) return@LaunchedEffect
        if (wakesAfterDrawOn) delay(total.toLong())
        waking.snapTo(0f)
        waking.animateTo(MARK_WAKE_MILLIS.toFloat(), tween(MARK_WAKE_MILLIS, easing = LinearEasing))
    }
    // The clocks are read while drawing, so a frame of the movement draws again and nothing is composed again.
    Canvas(modifier.size(side)) {
        drawMark(mark, behind, ornament, drawingMillis = clock.value.takeIf { it < total }, wakeMillis = waking.value.takeIf { it < MARK_WAKE_MILLIS })
    }
}
