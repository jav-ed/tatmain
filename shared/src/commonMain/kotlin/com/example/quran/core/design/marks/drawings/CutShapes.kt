package com.example.quran.core.design.marks.drawings

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser
import com.example.quran.core.design.marks.MARK_FRAME
import com.example.quran.core.design.marks.MarkPart
import com.example.quran.core.design.marks.MarkTone
import com.example.quran.core.design.marks.Wake
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

// The hand all marks are drawn in is cut gold: every form is cut along its middle into a side the light falls on and a side in shade, so a flat drawing reads as worked metal at any size. The light
// comes from the left. The second side of a form is joined to the first (MarkPart.joined): the two are drawn on and wake as one piece, or a gap would open along the cut.

internal val LIT = MarkTone.Strong
internal val HALF_LIT = MarkTone.Light
internal val SHADED = MarkTone.Shade

/** A shape written as the path data of an SVG, in the frame of a mark. For a form with a contour of its own (a hand, a lantern); what repeats along a rule is made by the shapes below. */
internal fun drawn(data: String): Path = PathParser().parsePathString(data).toPath()

/** The same shape on the other side of the middle of the frame. */
internal fun Path.mirrored(): Path = Path().also { other ->
    other.addPath(this)
    other.transform(Matrix().apply { translate(x = MARK_FRAME); scale(x = -1f) })
}

/** The two sides of one form, given as shapes: the [lit] one and the [shaded] one. */
internal fun cut(lit: Path, shaded: Path, wake: Wake = Wake.None, pivot: Offset? = null) =
    listOf(MarkPart(lit, LIT, wake = wake, pivot = pivot), MarkPart(shaded, SHADED, wake = wake, pivot = pivot, joined = true))

/**
 * A leaf from [base] to [tip] along a rib that is bent toward [bend], [width] wide at its widest place ([fullest], a share of the way from the base), cut along the rib. A ray and a kernel are leaves
 * too. It sways about its base.
 */
internal fun cutLeaf(base: Offset, bend: Offset, tip: Offset, width: Float, fullest: Float, wake: Wake = Wake.None): List<MarkPart> {
    require(base != tip) { "A leaf needs a base and a tip that differ, got $base twice" }
    require(fullest > 0f && fullest < 1f) { "A leaf is widest somewhere between its base and its tip, got $fullest" }
    val left = mutableListOf<Offset>()
    val rib = mutableListOf<Offset>()
    val right = mutableListOf<Offset>()
    for (step in 0..LEAF_STEPS) {
        val t = step / LEAF_STEPS.toFloat()
        val along = alongCurve(base, bend, tip, t)
        val swell = if (t < fullest) sin(PI / 2 * t / fullest) else cos(PI / 2 * (t - fullest) / (1 - fullest))
        val out = Offset(along.y, -along.x) * (width / 2 * max(swell, 0.0).pow(LEAF_ROUNDNESS).toFloat())
        val point = onCurve(base, bend, tip, t)
        left += point + out
        rib += point
        right += point - out
    }
    return cut(outline(left + rib.reversed()), outline(rib + right.reversed()), wake, base)
}

/** A finger from [base] to [tip]: a bar that narrows from [baseWidth] to [tipWidth] and has a round tip. Its left two thirds are lit. */
internal fun finger(base: Offset, tip: Offset, baseWidth: Float, tipWidth: Float): List<MarkPart> = listOf(
    MarkPart(roundedBar(base, tip, baseWidth, tipWidth, share = 1f), SHADED),
    MarkPart(roundedBar(base, tip, baseWidth, tipWidth, share = FINGER_LIT), LIT, joined = true),
)

// The left [share] of a bar with a round tip.
private fun roundedBar(base: Offset, tip: Offset, baseWidth: Float, tipWidth: Float, share: Float): Path {
    val along = (tip - base) / (tip - base).getDistance()
    val toRight = Offset(-along.y, along.x).let { if (it.x < 0f) it * -1f else it }
    val radius = tipWidth * share / 2
    val roundness = tip + toRight * (tipWidth * (share / 2 - 0.5f))
    val start = atan2(-toRight.y, -toRight.x) * 180f / PI.toFloat()
    return Path().apply {
        val left = base - toRight * (baseWidth / 2)
        moveTo(left.x, left.y)
        arcTo(Rect(roundness, radius), start, 180f, forceMoveTo = false)
        val right = base + toRight * (baseWidth * (share - 0.5f))
        lineTo(right.x, right.y)
        close()
    }
}

/** The point at [t] (0 to 1) of the curve from [from] to [to] that is bent toward [bend]. */
internal fun onCurve(from: Offset, bend: Offset, to: Offset, t: Float): Offset = from * ((1 - t) * (1 - t)) + bend * (2 * (1 - t) * t) + to * (t * t)

/** The way the same curve goes at [t], as a step of length one. */
internal fun alongCurve(from: Offset, bend: Offset, to: Offset, t: Float): Offset =
    ((bend - from) * (1 - t) + (to - bend) * t).let { it / it.getDistance() }

internal fun outline(points: List<Offset>): Path = polygon(*points.map { it.x to it.y }.toTypedArray())

/** A step of length one at [degrees], in screen angles: 0 is right, 90 is down. */
internal fun toward(degrees: Float): Offset = (degrees * PI.toFloat() / 180f).let { Offset(cos(it), sin(it)) }

private const val LEAF_STEPS = 16
private const val LEAF_ROUNDNESS = 0.8
private const val FINGER_LIT = 0.66f
