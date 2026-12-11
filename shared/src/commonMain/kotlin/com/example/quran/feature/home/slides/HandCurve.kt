package com.example.quran.feature.home.slides

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp

// The hand follows a curve, not a straight line: a finger's way on the glass is an arc, and the bend says "slide" where a straight line would say "arrow" (owner, 2026-11-01: a hand that
// follows a curve, with its text).
private val CURVE_LENGTH = 140.dp
private val CURVE_BEND = 32.dp
private val CURVE_WIDTH = 3.dp
private const val CURVE_ALPHA = 0.6f

// The way round the line about the next prayer: where it starts beside the arrow, how far it rises and how much it bends.
private val ASIDE_START = 22.dp
private val ASIDE_RISE = 84.dp
private val ASIDE_BEND = 12.dp

// The touch under the fingertip, and the hand itself: the Lucide pointer, whose fingertip stands at 8 and 3 of its 24 units, so that the tip rests on the end of the curve.
private val TOUCH = 15.dp
private val HAND = 40.dp
private const val TIP_X = 8f / 24f
private const val TIP_Y = 3f / 24f
private const val TOUCH_FILL = 0.2f
private const val TOUCH_RING = 0.6f
private const val ARRIVE_SCALE = 0.9f

/** How far past the chevron of its arrow the ring of the hand reaches at the end of its curve, inward: the room a sentence must leave to the hand that goes that way. */
internal val HAND_REACH = CURVE_LENGTH + TOUCH

/** How far below the straight line of its way the hand reaches at the lowest, when the way is sideways: half the bend of the curve and the hand under its fingertip. */
internal val HAND_DROP = CURVE_BEND / 2 + HAND * (1f - TIP_Y)

/** The way of one pass: a quadratic curve from [start] over [control] to [end]. */
internal class HandWay(val start: Offset, val control: Offset, val end: Offset)

/** The way from [start] straight inward, [inward] the way the finger goes (a unit step). */
internal fun DrawScope.straightWay(start: Offset, inward: Offset): HandWay {
    val end = start + inward * CURVE_LENGTH.toPx()
    // The bend is to the right of the way the finger goes: all four curves turn the same way round, so the four passes read as one gesture shown from four sides.
    val right = Offset(-inward.y, inward.x)
    return HandWay(start, (start + end) / 2f + right * CURVE_BEND.toPx(), end)
}

/** The way up that goes round what stands on the arrow of the slide up: out to [aside] pixels beside it and only then up. */
internal fun DrawScope.asideWay(rest: Offset, aside: Float): HandWay = HandWay(
    rest + Offset(ASIDE_START.toPx(), 0f),
    rest + Offset(aside - ASIDE_BEND.toPx(), -ASIDE_BEND.toPx()),
    rest + Offset(aside, -ASIDE_RISE.toPx()),
)

/**
 * One moment of the pass of the hand over a slide: the curve of [way] drawn as far as the hand has come, and the touch and the hand at its end. [along] is how far the pass has come;
 * [remaining] fades the pass out when a touch has ended it ([HandGuide]). [curve] is reused from frame to frame, so a frame allocates no path.
 */
internal fun DrawScope.drawHand(hand: Painter, curve: Path, way: HandWay, ink: Color, along: Float, remaining: Float) {
    val presence = HandPass.hand(along) * remaining
    if (presence <= 0f) return
    val reach = HandPass.reach(along)
    val start = way.start
    val control = way.control
    val end = way.end
    // The part of a quadratic curve up to a point is again a quadratic curve, with its control moved by the same share: no measuring of the path is needed.
    val partControl = start + (control - start) * reach
    val at = start * ((1 - reach) * (1 - reach)) + control * (2 * reach * (1 - reach)) + end * (reach * reach)
    curve.rewind()
    curve.moveTo(start.x, start.y)
    curve.quadraticTo(partControl.x, partControl.y, at.x, at.y)
    drawPath(curve, ink.copy(alpha = CURVE_ALPHA * presence), style = Stroke(CURVE_WIDTH.toPx(), cap = StrokeCap.Round))
    drawCircle(ink.copy(alpha = TOUCH_FILL * presence), TOUCH.toPx(), at)
    drawCircle(ink.copy(alpha = TOUCH_RING * presence), TOUCH.toPx(), at, style = Stroke(1.2.dp.toPx()))
    val size = HAND.toPx() * (ARRIVE_SCALE + (1f - ARRIVE_SCALE) * presence)
    translate(at.x - size * TIP_X, at.y - size * TIP_Y) {
        with(hand) { draw(Size(size, size), alpha = presence, colorFilter = ColorFilter.tint(ink)) }
    }
}
