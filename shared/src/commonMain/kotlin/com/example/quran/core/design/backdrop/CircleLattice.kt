package com.example.quran.core.design.backdrop

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt

/**
 * A field of overlapping circles in thin lines of [color]: the six-fold lattice of classical geometry, every circle through the centers of its six neighbours. It is the
 * ornament of the deep card on the main menu, faint enough to be felt more than seen, and it is not the eight-pointed star, which the app uses in many places already.
 * It fills the box it is given and draws nothing outside it.
 */
@Composable
fun CircleLattice(color: Color, modifier: Modifier = Modifier) {
    // A canvas draws past its own edge unless it is told not to, and the circles at the border reach over it.
    Canvas(modifier.clipToBounds()) {
        val radius = RADIUS.toPx()
        val stroke = Stroke(width = 1.dp.toPx())
        // Rows of circles one radius times the root of three apart, every second row shifted by one radius: each center then lies on the circles around it.
        val rowStep = radius * sqrt(3f)
        var row = 0
        var y = 0f
        while (y < size.height + radius) {
            var x = if (row % 2 == 0) 0f else radius
            while (x < size.width + radius) {
                drawCircle(color, radius, Offset(x, y), style = stroke)
                x += radius * 2
            }
            y += rowStep
            row++
        }
    }
}

private val RADIUS = 26.dp
