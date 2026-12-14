package com.example.quran.feature.reader.marks

import androidx.compose.ui.graphics.Color
import com.example.quran.core.personal.HighlightColor

/**
 * What a highlight colour (feature P5) looks like: one soft hue each, laid over the page at a fixed opacity, so it works on every theme and
 * over a background picture. A dark page needs a little more opacity for the hue to show. The text on it keeps the theme's own colour, and
 * the reader screens never rely on the hue alone: the sheet names the colour and a screen reader hears it.
 */
fun HighlightColor.wash(isDark: Boolean): Color = hue().copy(alpha = if (isDark) DARK_WASH_OPACITY else LIGHT_WASH_OPACITY)

/** The same hue at full strength, for the chip that picks it. */
fun HighlightColor.hue(): Color = when (this) {
    HighlightColor.Gold -> Color(0xFFD9A441)
    HighlightColor.Green -> Color(0xFF5FA86B)
    HighlightColor.Blue -> Color(0xFF5B8FD6)
    HighlightColor.Rose -> Color(0xFFD9667F)
    HighlightColor.Violet -> Color(0xFF8C6BC8)
}

private const val LIGHT_WASH_OPACITY = 0.30f
private const val DARK_WASH_OPACITY = 0.36f

// The hues are all mid-light, so a dark check reads on every one of them in every theme.
internal val CHECK_ON_HUE = Color(0xFF1B1B1B)
