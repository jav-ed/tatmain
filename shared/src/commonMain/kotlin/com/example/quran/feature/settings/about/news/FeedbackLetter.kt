package com.example.quran.feature.settings.about.news

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.theme.QuranTheme

// The folded letter from the Tatmain website's Contact page, in the reader's chosen colours.
private fun path(data: String) = PathParser().parsePathString(data).toPath()
private val trail = path("M-90 107C67 42 150 134 206 74C242 35 186 14 178 59S258 115 320 45")
private val paper = path("M303 23L382 6L345 64L332 38Z")
private val wing = path("M303 23L382 6L332 38Z")
private val crease = path("M332 38L322 58L338 45L382 6Z")
private val fold = path("M338 45L382 6L345 64Z")
private val star = path("M146 17q0 7 6 7q-6 0-6 7q0-7-6-7q6 0 6-7Z")

@Composable
internal fun FeedbackLetter() {
    val colors = QuranTheme.colors
    val gold = colors.ornamentText
    Canvas(Modifier.width(216.dp).aspectRatio(400f / 124f)) {
        scale(size.width / 400f, pivot = Offset.Zero) {
            drawPath(trail, Brush.horizontalGradient(0f to colors.accent.copy(alpha = 0f), .55f to colors.accent,
                1f to gold, endX = 320f), style = Stroke(1.7f))
            drawPath(paper, gold)
            drawPath(wing, lerp(gold, colors.onHero, .68f))
            drawPath(crease, lerp(gold, colors.heroDeep, .48f))
            drawPath(fold, colors.heroOrnament)
            drawPath(star, gold)
            drawCircle(gold, 1.4f, Offset(92f, 50f))
            drawCircle(gold, 1.7f, Offset(274f, 32f))
            drawCircle(gold, 1f, Offset(242f, 110f))
        }
    }
}
