package com.example.quran.core.design.scene

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.backdrop.OliveGroveBackdrop
import com.example.quran.core.design.backdrop.PatternBackdrop
import com.example.quran.core.design.theme.QuranTheme

// The pictures that live on the theme's paper, not in a sky: they do not follow the hour and the light and movement of the home do not touch them. The grove and the pattern are the reader's
// own backdrops, drawn still (the home is not a place for a running animation, Q13), with a veil under the date and the line so the words never depend on the picture.
@Composable
internal fun GroveLook() {
    Box(Modifier.fillMaxSize()) {
        OliveGroveBackdrop(animate = false)
        ThemeVeil()
    }
}

@Composable
internal fun PatternLook() {
    Box(Modifier.fillMaxSize()) {
        PatternBackdrop()
        ThemeVeil()
    }
}

// The paper of the theme comes back over the picture: nearly whole at the top and the bottom, where the date and the line stand, and as a light wash in the middle, so the branches
// and the lattice stay a quiet picture and never cross a word.
@Composable
private fun ThemeVeil() {
    val paper = QuranTheme.colors.background
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                0f to paper.copy(alpha = 0.98f), 0.28f to paper.copy(alpha = 0.92f), 0.46f to paper.copy(alpha = 0.4f), 0.7f to paper.copy(alpha = 0.34f), 0.86f to paper.copy(alpha = 0.78f), 1f to paper.copy(alpha = 0.96f),
            ),
        ),
    )
}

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
