package com.example.quran.comparison

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The same illustration and type on both sides keep the comparison about the controls. */
@Composable
internal fun Landscape(goal: Goal) {
    val type = QuranTheme.typography
    Box(Modifier.fillMaxWidth().padding(top = Spacing.s, bottom = Spacing.m)) {
        Crossfade(goal.period, animationSpec = motionSpec(Motion.SLOW_MILLIS), modifier = Modifier.matchParentSize()) {
            Horizon(it)
        }
        Column(Modifier.align(Alignment.CenterStart).padding(top = Spacing.s, bottom = 54.dp)) {
            QuranText(goal.minutes.toString(), type.display)
            QuranText("minutes a day", type.body, color = QuranTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun Horizon(period: Period) {
    val ink = QuranTheme.colors.text
    val gold = QuranTheme.colors.ornament
    val paper = QuranTheme.colors.background
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val r = minOf(w * 0.084f, h * 0.18f)
        val sun = Offset(w * 0.735f, h * if (period == Period.Afternoon) 0.31f else 0.50f)
        clipRect {
            scale(if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, 1f) {
                drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = 0.16f), gold.copy(alpha = 0f)), sun, r * 2.8f), r * 2.8f, sun)
                drawCircle(gold, r, sun)
                if (period == Period.Evening) {
                    drawCircle(paper, r * 0.93f, sun - Offset(0.39f, 0.24f) * r)
                    for (n in 0..15) {
                        val point = Offset((0.42f + (n * 17 % 53) / 100f) * w, (0.08f + (n * 19 % 35) / 100f) * h)
                        if ((point - sun).getDistance() > r * 1.3f) drawCircle(gold, (if (n % 3 == 0) 1.2.dp else 0.65.dp).toPx(), point)
                    }
                } else {
                    drawCircle(gold.copy(alpha = 0.62f), r * 1.16f, sun, style = Stroke(0.65.dp.toPx()))
                    for (ray in 0 until 96) {
                        val angle = ray * PI / 48
                        val direction = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                        val length = if (ray % 4 == 0) 1.97f else if (ray % 2 == 0) 1.72f else 1.57f
                        drawLine(gold.copy(alpha = 0.52f), sun + direction * r * 1.27f, sun + direction * r * length, 0.56.dp.toPx())
                    }
                }
                // Each ridge masks the lines behind it. The engraving follows the curve of its own slope.
                for (ridge in 0..3) {
                    fun contour(t: Float) = Path().apply {
                        val drop = t * h
                        moveTo(0f, h * (0.87f + 0.03f * ridge) + drop)
                        when (ridge) {
                            0 -> cubicTo(w * 0.40f, h * 0.92f + drop, w * 0.57f, h * 0.42f + drop, w, h * 0.72f + drop)
                            1 -> cubicTo(w * 0.45f, h * 0.96f + drop, w * 0.67f, h * 0.78f + drop, w, h * 0.41f + drop)
                            2 -> cubicTo(w * 0.30f, h * 0.70f + drop, w * 0.62f, h * 0.85f + drop, w, h * 0.92f + drop)
                            3 -> cubicTo(w * 0.54f, h * 1.03f + drop, w * 0.73f, h * 0.88f + drop, w, h * 0.63f + drop)
                        }
                    }
                    val surface = contour(0f).apply {
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(surface, paper)
                    val tone = if (ridge == 0) gold else ink
                    drawPath(surface, tone.copy(alpha = 0.04f + ridge * 0.045f))
                    for (line in 0..19) {
                        drawPath(contour(line * 0.018f), tone.copy(alpha = if (line == 0) 0.52f else 0.19f), style = Stroke(0.55.dp.toPx()))
                    }
                }
            }
        }
    }
}
