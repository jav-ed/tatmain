package com.example.quran.core.design.backdrop

import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.components.eightPointedStar

/**
 * A quiet lattice of eight-pointed stars in the ornament color, the same star as the ayah markers. Every
 * second row is shifted by half a step, which gives the pattern its rhythm. It is faint on purpose: the reading
 * text sits on a veil above it, and the pattern only gives the page a little depth.
 */
@Composable
fun PatternBackdrop(modifier: Modifier = Modifier) {
    val color = QuranTheme.colors.ornament.copy(alpha = PATTERN_ALPHA)
    Spacer(modifier.fillMaxSize().drawWithCache {
        // Give the small cards the rhythm of a full page as well.
        val step = minOf(STEP.toPx(), size.minDimension / 3.5f).coerceAtLeast(1f)
        val lines = Path()
        val rosettes = Path()
        val radius = step * STAR_RADIUS_SHARE
        val stroke = Stroke(width = minOf(1.dp.toPx(), step * .023f))
        var row = 0
        var y = 0f
        while (y < size.height + step) {
            var x = if (row % 2 == 0) 0f else step / 2
            while (x < size.width + step) {
                val center = Offset(x, y)
                lines.addPath(eightPointedStar(center, radius))
                if (row % 2 == 0) rosettes.addPath(eightPointedStar(center, radius * .29f))
                x += step
            }
            y += step / 2
            row++
        }
        onDrawBehind {
            drawPath(lines, color, style = stroke)
            drawPath(rosettes, color, alpha = .48f, style = stroke)
        }
    })
}

private val STEP = 64.dp
private const val STAR_RADIUS_SHARE = 0.36f
private const val PATTERN_ALPHA = 0.55f
