package com.example.quran.core.design.components.loading

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val PETALS = 6
private const val PETAL_SWEEP = 120f
private const val PETAL_REACH = 60f

/**
 * The six-petal rosette of classical geometry as one closed outline around [center], its petal tips at [radius]: the outline of six circles of equal size that each pass through the
 * middle, which is the kernel of the circle lattice of the deep cards. Every petal is one arc of 120 degrees and the arcs meet in a soft point between two petals. It is the shape the
 * install scene draws along as the bytes arrive, so one shape stays in every picture of waiting.
 */
fun rosettePath(center: Offset, radius: Float): Path = Path().apply {
    // Each circle has half the radius and its center half the radius from the middle, so its far side reaches [radius].
    val r = radius / 2
    for (petal in 0 until PETALS) {
        val angle = -90f + petal * (360f / PETALS)
        val c = Offset(center.x + r * cos(angle * PI.toFloat() / 180f), center.y + r * sin(angle * PI.toFloat() / 180f))
        arcTo(Rect(c.x - r, c.y - r, c.x + r, c.y + r), angle - PETAL_REACH, PETAL_SWEEP, forceMoveTo = petal == 0)
    }
    close()
}
