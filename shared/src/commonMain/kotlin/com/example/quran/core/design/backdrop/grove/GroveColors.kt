package com.example.quran.core.design.backdrop.grove

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.quran.core.design.theme.QuranColors

/** The colors of the grove on the paper of a theme: the green of an olive tree with a little of the theme's accent in it, the silver underside of its leaves, the wood, and a green and a ripe olive. */
internal class GroveColors(theme: QuranColors) {
    val paper = theme.background
    val isDark = theme.isDark
    val sun = theme.ornament
    private val olive = lerp(if (isDark) Color(0xFF7E9662) else Color(0xFF687A42), theme.accent, .22f)

    /** The upper sides, from the shaded leaf to the one in the sun. */
    val leaves = listOf(0f, .5f, 1f).map { light -> lerp(lerp(olive, sun, .10f + .16f * light), paper, if (isDark) .34f - .16f * light else .20f - .10f * light) }
    val underside = lerp(if (isDark) Color(0xFFB0BCA0) else Color(0xFFC4C498), paper, if (isDark) .30f else .12f)
    val wood = lerp(lerp(Color(0xFF80684A), theme.accent, .10f), paper, if (isDark) .35f else .15f)
    val greenOlive = lerp(Color(0xFF586834), paper, .2f)
    val ripeOlive = lerp(Color(0xFF462E48), paper, .2f)

    fun lit(leaf: Color) = lerp(leaf, if (isDark) Color(0xFFFFFAE1) else Color(0xFFFFFCE6), if (isDark) .20f else .26f)
    fun shaded(leaf: Color) = lerp(leaf, if (isDark) paper else Color(0xFF28321E), if (isDark) .34f else .22f)

    /** What a letter can stand on besides the paper: the lightest and the darkest place of the drawing. */
    val extremes: List<Color> get() = listOf(lit(underside), if (isDark) paper else ripeOlive)
}
