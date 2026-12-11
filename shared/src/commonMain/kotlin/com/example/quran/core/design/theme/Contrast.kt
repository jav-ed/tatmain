package com.example.quran.core.design.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * A little above the 4.5 that WCAG asks of small text, so the strokes of a 14 sp label, thinned by the smoothing of the letters, still read and the rounding of a test cannot tip a color
 * under the limit. The colors below are made to this; ThemeContrastTest holds every theme to 4.5.
 */
internal const val READABLE_CONTRAST = 4.6

/** The WCAG 2 contrast ratio of two opaque colors, from 1 to 21: the measure the themes are held to. */
internal fun contrastRatio(a: Color, b: Color): Double {
    val lighter = maxOf(luminance(a), luminance(b))
    val darker = minOf(luminance(a), luminance(b))
    return (lighter + 0.05) / (darker + 0.05)
}

private fun luminance(color: Color): Double = 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)

private fun channel(value: Float): Double = if (value <= 0.04045f) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)

/**
 * [color] moved toward [toward] by the least share (in steps of 1%) that makes it read at [READABLE_CONTRAST] on every one of the surfaces [on], and [color] itself where it reads already.
 * A theme gets the darkening or the brightening its own palette needs and no more, so the gold of a theme that reads keeps its look. It fails loudly where no share is enough: that palette
 * has a surface its text color cannot be read on, and a new palette color is the fix.
 */
internal fun readable(color: Color, toward: Color, on: List<Color>): Color {
    if (on.all { contrastRatio(color, it) >= READABLE_CONTRAST }) return color
    for (percent in 1..100) {
        val moved = lerp(color, toward, percent / 100f)
        if (on.all { contrastRatio(moved, it) >= READABLE_CONTRAST }) return moved
    }
    error("$color cannot be read at $READABLE_CONTRAST:1 on $on even when it is all $toward, so this palette needs another color there")
}

/** The least opacity of [ink], from [floor] up (in steps of 1%), at which it reads at [READABLE_CONTRAST] on [surface]. */
internal fun quietOpacity(ink: Color, surface: Color, floor: Float): Float {
    for (percent in (floor * 100).roundToInt()..100) {
        val opacity = percent / 100f
        if (contrastRatio(ink.copy(alpha = opacity).compositeOver(surface), surface) >= READABLE_CONTRAST) return opacity
    }
    error("$ink cannot be read at $READABLE_CONTRAST:1 on $surface even when it is fully opaque, so this palette needs another color there")
}
