package com.example.quran.core.design.scene

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.theme.QuranTheme

// The quiet page lives on the theme's paper, not in a sky: it does not follow the hour, and the light and movement of the home do not touch it.
// Two faint gold arcs, as of two large circles meeting behind the date: the calmest picture, for a reader who wants nothing that looks like a scene.
@Composable
internal fun QuietLook(modifier: Modifier = Modifier) {
    val gold = QuranTheme.colors.ornament
    Canvas(modifier.fillMaxSize()) {
        val stroke = Stroke(width = minOf(1.dp.toPx(), size.width * .004f), cap = StrokeCap.Round)
        val radius = minOf(size.width * .62f, size.height * .28f)
        val fade = Brush.horizontalGradient(listOf(gold.copy(alpha = .04f), gold.copy(alpha = .36f), gold.copy(alpha = .04f)))
        drawArc(fade, 200f, 140f, useCenter = false, topLeft = Offset(size.width * 0.5f - radius, size.height * 0.30f - radius), size = Size(radius * 2, radius * 2), style = stroke)
        val inner = radius * .74f
        drawArc(fade, alpha = .60f, startAngle = 205f, sweepAngle = 130f, useCenter = false, topLeft = Offset(size.width * 0.5f - inner, size.height * 0.30f - inner), size = Size(inner * 2, inner * 2), style = stroke)
    }
}
