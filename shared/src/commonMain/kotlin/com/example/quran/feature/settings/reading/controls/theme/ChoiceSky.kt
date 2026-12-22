package com.example.quran.feature.settings.reading.controls.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp

/**
 * The sky of [ThemeStage]. [night] is 0 for day alone, 1 for night alone, and at one half the day on the left meets the night on the right. Everything on the way between is a real sky too: the night
 * comes in from the right, the sun goes down on the left and the moon stands on the right.
 */
internal fun DrawScope.drawSky(night: Float) {
    val meets = 1.45f - 1.9f * night
    fun darkAt(x: Float) = ((x - meets) / TWILIGHT + .5f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
    val steps = List(STEPS + 1) { it.toFloat() / STEPS }
    drawRect(Brush.horizontalGradient(steps.map { skyAt(darkAt(it), HIGH) }))
    // The same sky nearer to the land, warm by day and at dusk, growing out of the high one towards the foot.
    val picture = Rect(Offset.Zero, size)
    drawContext.canvas.saveLayer(picture, Paint())
    drawRect(Brush.horizontalGradient(steps.map { skyAt(darkAt(it), LOW) }))
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), endY = size.height * .72f), blendMode = BlendMode.DstIn)
    drawContext.canvas.restore()
    for ((x, y, radius) in STARS) drawCircle(Color.White, radius * density, Offset(x * size.width, y * size.height), alpha = darkAt(x) * .85f)
    // Beside the pages, never behind them.
    sun(Offset(size.width * between(night, .13f, .075f, -.15f), size.height * between(night, .22f, .20f, .7f)))
    moon(Offset(size.width * between(night, 1.15f, .925f, .87f), size.height * between(night, .7f, .20f, .22f)))
    hill(Brush.horizontalGradient(steps.map { skyAt(darkAt(it), FAR_LAND) }), listOf(.80f, .66f, .76f, .62f, .74f))
    hill(SolidColor(LAND), listOf(.90f, .84f, .91f, .85f, .82f))
}

private fun skyAt(dark: Float, colors: List<Color>): Color = if (dark < .5f) lerp(colors[0], colors[1], dark * 2f) else lerp(colors[1], colors[2], dark * 2f - 1f)

/** The value for day alone, for both and for night alone, and straight between them. */
internal fun between(night: Float, day: Float, both: Float, dark: Float): Float = if (night < .5f) day + (both - day) * night * 2f else both + (dark - both) * (night * 2f - 1f)

private fun DrawScope.sun(at: Offset) {
    val radius = 11f * density
    val glow = radius * 5f
    drawCircle(Brush.radialGradient(listOf(SUN.copy(alpha = .75f), SUN.copy(alpha = .22f), SUN.copy(alpha = 0f)), at, glow), glow, at)
    drawCircle(Color(0xFFFFFBEC), radius, at)
}

private fun DrawScope.moon(at: Offset) {
    val radius = 11f * density
    val glow = radius * 3.6f
    drawCircle(Brush.radialGradient(listOf(MOON.copy(alpha = .26f), MOON.copy(alpha = 0f)), at, glow), glow, at)
    fun disc(center: Offset, r: Float) = Path().apply { addOval(Rect(center, r)) }
    drawPath(Path.combine(PathOperation.Difference, disc(at, radius), disc(at + Offset(radius * .5f, -radius * .22f), radius * .84f)), MOON)
}

// A line of soft hills through [heights], evenly spaced across the picture, filled down to its foot.
private fun DrawScope.hill(fill: Brush, heights: List<Float>) {
    val step = size.width / (heights.size - 1)
    val line = Path().apply {
        moveTo(0f, heights[0] * size.height)
        for (i in 1 until heights.size) {
            val from = heights[i - 1] * size.height
            val to = heights[i] * size.height
            cubicTo((i - .5f) * step, from, (i - .5f) * step, to, i * step, to)
        }
        lineTo(size.width, size.height + 1f)
        lineTo(0f, size.height + 1f)
        close()
    }
    drawPath(line, fill)
}

private val LAND = Color(0xFF14201D)
private const val STEPS = 16
private const val TWILIGHT = .8f

// Day, dusk and night.
private val HIGH = listOf(Color(0xFF7DB4D6), Color(0xFF6C6E98), Color(0xFF0C1530))
private val LOW = listOf(Color(0xFFF6E3B8), Color(0xFFE59A6C), Color(0xFF28365C))
private val FAR_LAND = listOf(Color(0xFF5B8070), Color(0xFF4A4A55), Color(0xFF1D2A3A))
private val SUN = Color(0xFFFFE9A8)
private val MOON = Color(0xFFF6EFD8)

/** Across, down and size of each star: by hand, away from where the moon stands in either picture. */
private val STARS = listOf(
    Triple(.07f, .20f, .9f), Triple(.16f, .42f, .7f), Triple(.24f, .14f, 1.2f), Triple(.33f, .34f, .8f), Triple(.40f, .12f, .7f), Triple(.60f, .16f, 1f),
    Triple(.66f, .42f, .7f), Triple(.72f, .20f, 1.2f), Triple(.77f, .50f, .7f), Triple(.90f, .14f, .8f), Triple(.94f, .46f, 1.1f), Triple(.97f, .24f, .7f),
)
