package com.example.quran.core.design.motion.canvas

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.scene.Lcg
import com.example.quran.core.design.theme.QuranTheme

/** A decorative sunrise on the host's paper. A moving sun is read at draw time, with the hills cached. */
@Composable
internal fun DawnLandscape(paper: Color, progress: () -> Float = { 1f }) {
    val ink = QuranTheme.colors.accent
    val sun = QuranTheme.colors.ornament
    Spacer(Modifier.fillMaxWidth().height(68.dp).drawWithCache {
        val scale = minOf(size.width / 300f, size.height / 68f)
        val far = Path().apply {
            moveTo(5f, 47f)
            lineTo(40f, 33f)
            lineTo(51f, 35f)
            lineTo(81f, 18f)
            lineTo(103f, 31f)
            lineTo(113f, 30f)
            lineTo(149f, 45f)
            lineTo(181f, 29f)
            lineTo(195f, 32f)
            lineTo(215f, 21f)
            lineTo(258f, 41f)
            lineTo(295f, 47f)
            close()
        }
        val shore = Path().apply {
            moveTo(2f, 47f)
            quadraticTo(46f, 22f, 137f, 47f)
            moveTo(163f, 47f)
            quadraticTo(247f, 19f, 298f, 47f)
            val seed = Lcg(191L)
            repeat(17) { i ->
                val x = seed.between(36f, 83f)
                fir(seed, if (i % 2 == 0) x else 300f - x, 44f, seed.between(5f, 20f))
            }
        }
        val edges = Brush.horizontalGradient(listOf(paper, ink, ink, paper), 0f, 300f)
        val horizon = Brush.horizontalGradient(listOf(paper, sun, paper), 0f, 300f)
        val rippleWidths = floatArrayOf(22f, 14f, 19f, 9f, 4f)
        onDrawBehind {
            val t = progress()
            val left = (size.width - 300f * scale) / 2f
            withTransform({ translate(left, 0f); scale(scale, scale, Offset.Zero) }) {
                val center = Offset(150f, 60f - 35f * t)
                clipRect(0f, 0f, 300f, 47f) {
                    // Fade out by the upper edge even at the highest point of the sunrise.
                    val glow = center.y
                    drawCircle(Brush.radialGradient(listOf(sun.copy(.34f), sun.copy(0f)), center, glow), glow, center)
                    drawCircle(sun, 13f, center)
                    drawCircle(sun, 18f, center, alpha = .44f * t, style = Stroke(.7f))
                    drawPath(far, paper)
                    drawPath(far, edges, alpha = .16f)
                    drawPath(far, edges, alpha = .36f, style = Stroke(.7f))
                    drawPath(shore, paper)
                    drawPath(shore, edges, alpha = .56f)
                }
                drawLine(horizon, Offset(0f, 47f), Offset(300f, 47f), 1f)
                rippleWidths.forEachIndexed { i, width ->
                    val length = width * ((t - .05f * i) / (1f - .05f * i)).coerceAtLeast(0f)
                    val at = Offset(150f + if (i % 2 == 0) -1.5f else 2f, 50f + i * 3.2f)
                    val dx = Offset(length, 0f)
                    drawLine(sun, at - dx, at + dx, 1.3f, StrokeCap.Round, alpha = t * (.88f - .14f * i))
                }
            }
        }
    })
}
