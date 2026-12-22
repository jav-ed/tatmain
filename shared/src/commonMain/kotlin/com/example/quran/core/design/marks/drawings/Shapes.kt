package com.example.quran.core.design.marks.drawings

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path

internal fun at(x: Float, y: Float) = Offset(x, y)

internal fun polygon(vararg corners: Pair<Float, Float>): Path {
    require(corners.size >= 3) { "A polygon needs at least three corners, got ${corners.size}" }
    return Path().apply {
        moveTo(corners[0].first, corners[0].second)
        for (index in 1 until corners.size) lineTo(corners[index].first, corners[index].second)
        close()
    }
}

internal fun circle(center: Offset, radius: Float) = Path().apply { addOval(Rect(center, radius)) }

/** A straight bar of [width] between two points, with square ends. */
internal fun bar(from: Offset, to: Offset, width: Float): Path {
    val along = to - from
    val length = along.getDistance()
    require(length > 0f) { "A bar needs two different points, got $from twice" }
    val half = Offset(-along.y / length, along.x / length) * (width / 2)
    val corners = listOf(from + half, to + half, to - half, from - half)
    return polygon(*corners.map { it.x to it.y }.toTypedArray())
}

/**
 * A leaf from [base] to [tip]: two curves that bulge to either side by about half of [width] and meet in two points. [droop] pulls the middle down, so a
 * frond of a palm hangs. Screen coordinates, y grows downwards.
 */
internal fun leaf(base: Offset, tip: Offset, width: Float, droop: Float = 0f): Path {
    val along = tip - base
    val length = along.getDistance()
    require(length > 0f) { "A leaf needs a base and a tip that differ, got $base twice" }
    val side = Offset(-along.y / length, along.x / length) * width
    val middle = (base + tip) / 2f + Offset(0f, droop)
    return Path().apply {
        moveTo(base.x, base.y)
        quadraticTo(middle.x + side.x, middle.y + side.y, tip.x, tip.y)
        quadraticTo(middle.x - side.x, middle.y - side.y, base.x, base.y)
        close()
    }
}

/** A curve in two segments for a stem: a quadratic from [from] to [to] bent toward [control]. */
internal fun curve(from: Offset, control: Offset, to: Offset) = Path().apply {
    moveTo(from.x, from.y)
    quadraticTo(control.x, control.y, to.x, to.y)
}

/** A straight line from [from] to [to]. A part with a stroke width draws it with round ends, so a thick one is a capsule: a palm, a finger. */
internal fun line(from: Offset, to: Offset): Path {
    require(from != to) { "A line needs two different points, got $from twice" }
    return Path().apply {
        moveTo(from.x, from.y)
        lineTo(to.x, to.y)
    }
}

/** An ellipse around [center], [radiusX] wide and [radiusY] high. Drawn as a line it is a ring seen from a slant, the ripple of a drop. */
internal fun ellipse(center: Offset, radiusX: Float, radiusY: Float): Path {
    require(radiusX > 0f && radiusY > 0f) { "An ellipse needs radii above zero, got $radiusX by $radiusY" }
    return Path().apply { addOval(Rect(center.x - radiusX, center.y - radiusY, center.x + radiusX, center.y + radiusY)) }
}

/**
 * A piece of the circle around [center]: it begins at [startDegrees] and goes [sweepDegrees] on. Screen angles: 0 is right, 90 is down, and a positive sweep turns clockwise, so
 * 180 and 180 is the upper half from the left end to the right. Drawn as a line it is an arc, filled it closes straight across (a half disc).
 */
internal fun arc(center: Offset, radius: Float, startDegrees: Float, sweepDegrees: Float): Path {
    require(radius > 0f) { "An arc needs a radius above zero, got $radius" }
    return Path().apply { arcTo(Rect(center, radius), startDegrees, sweepDegrees, forceMoveTo = true) }
}
