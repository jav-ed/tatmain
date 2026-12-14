package com.example.quran.feature.home.slides

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.icons.withLineWidth
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.design.theme.pictureVeil

/** The room an arrow stands in: a finger's width square, which is also its target. */
internal val ARROW_SLOT = Spacing.touchTarget

// An arrow is one fine Lucide chevron of the way the finger goes. It says "this way" without being a button: a ring or a box round a symbol reads as a thing to press (owner, 2026-11-01: the rings
// felt like a click). It was a line of three heavy ones, which read as noise on the picture; one thinner one is calm and still seen at once (owner, 2026-12-11).
private val CHEVRON = 24.dp
private const val CHEVRON_LINE = 1.4f

// The chevron stands this far from the middle of its slot towards the edge of the glass.
private val CHEVRON_OUT = 6.dp

/** How far the centre of the chevron stands from the outer edge of the slot, where the hand's curve begins. */
internal val CHEVRON_FROM_EDGE = ARROW_SLOT / 2 - CHEVRON_OUT

// How bright the chevron is, at rest and while a finger or the hand is on it.
private const val REST_ALPHA = 0.78f
private const val HELD_ALPHA = 1f
private val HOLD_SHIFT = 3.dp

// A soft veil of the opposite tone stands behind the chevron (as under a name), so a chevron of ink keeps its contrast on a bright sky. It has no edge and is no shape.
private val BLOOM = 28.dp
private val BLOOM_OUT = 4.dp
private const val BLOOM_ALPHA = 0.2f

/**
 * The arrow of [direction] in [ink], in a slot of [ARROW_SLOT]. While [pressed] it brightens and comes a little way in, so a finger that rests on it is answered at once. While the home teaches,
 * [guide] brings the hand over it along a curve that runs far beyond the slot, drawn from the chevron. Everything moving is read in the draw block, so a frame costs a redraw of this one
 * arrow and no recomposition. The chevrons are a place on the glass and do not turn round in a right-to-left layout: the marks sit in a left-to-right provider ([EdgeMarks]).
 */
@Composable
internal fun EdgeArrow(direction: FingerDirection, ink: Color, guide: HandGuide, pressed: Boolean, aside: Dp = 0.dp) {
    val chevron = rememberVectorPainter(remember(direction) { HomeDirections.chevronOf(direction).withLineWidth(CHEVRON_LINE) })
    val hand = rememberVectorPainter(LucideIcons.Pointer)
    val curve = remember { Path() }
    val hold = animateFloatAsState(if (pressed) 1f else 0f, motionSpec(Motion.QUICK_MILLIS))
    val veil = remember(ink) { ink.pictureVeil() }
    Spacer(Modifier.size(ARROW_SLOT).drawBehind { drawArrow(chevron, hand, curve, direction, ink, veil, guide, hold.value, aside.toPx()) })
}

private fun DrawScope.drawArrow(chevron: Painter, hand: Painter, curve: Path, direction: FingerDirection, ink: Color, veil: Color, guide: HandGuide, hold: Float, aside: Float) {
    val box = CHEVRON.toPx()
    // The way the finger goes on the glass, as one step.
    val inward = when (direction) {
        FingerDirection.Right -> Offset(1f, 0f)
        FingerDirection.Left -> Offset(-1f, 0f)
        FingerDirection.Down -> Offset(0f, 1f)
        FingerDirection.Up -> Offset(0f, -1f)
    }
    val middle = Offset(size.width / 2, size.height / 2)
    val rest = middle - inward * CHEVRON_OUT.toPx()

    val bloom = middle - inward * BLOOM_OUT.toPx()
    drawCircle(Brush.radialGradient(listOf(veil.copy(alpha = BLOOM_ALPHA), Color.Transparent), bloom, BLOOM.toPx()), BLOOM.toPx(), bloom)

    val along = guide.along(direction)
    // The arrow answers the hand as it answers a finger: it brightens while the hand shows its slide.
    val lit = maxOf(hold, HandPass.hand(along) * guide.remaining)
    val centre = rest + inward * (hold * HOLD_SHIFT.toPx())
    translate(centre.x - box / 2, centre.y - box / 2) {
        with(chevron) { draw(Size(box, box), alpha = REST_ALPHA + (HELD_ALPHA - REST_ALPHA) * lit, colorFilter = ColorFilter.tint(ink)) }
    }
    if (along > 0f) drawHand(hand, curve, if (aside > 0f) asideWay(rest, aside) else straightWay(rest, inward), ink, along, guide.remaining)
}
