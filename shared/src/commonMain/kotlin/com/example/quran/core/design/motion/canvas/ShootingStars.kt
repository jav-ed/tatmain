package com.example.quran.core.design.motion.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope

/** A short, tapered meteor trail. The caller owns progress and can show a single static pose. */
fun DrawScope.shootingStar(start: Offset, end: Offset, progress: Float, color: Color) {
    if (progress <= 0f || progress >= 1f) return
    val direction = end - start
    val head = start + direction * progress
    val tail = start + direction * (progress - .36f).coerceAtLeast(0f)
    val width = size.minDimension / 400
    val intensity = minOf(1f, progress * 8, (1f - progress) * 5)
    val ink = color.copy(alpha = color.alpha * intensity)
    val trail = Brush.linearGradient(listOf(color.copy(alpha=0f), ink), start=tail, end=head)
    drawLine(trail, tail, head, width * 1.6f, StrokeCap.Round)
    drawCircle(ink.copy(alpha = ink.alpha * .22f), width * 4.8f, head)
    drawCircle(ink, width * 1.8f, head)
}
