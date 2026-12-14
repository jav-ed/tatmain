package com.example.quran.feature.player.bar

import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import com.example.quran.core.design.glass.LocalBackdropBlur
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.BarStand
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.theme.isLightInk

/**
 * The colors of the bar: [page] under it (and the system navigation bar), the [fill] of the card or the glass with its edge ([edgeTop] fading to [edge] downwards), the [text] and the
 * [quiet] line, the [face] of the round button with its [glyph], and the ring of how far the surah is, [ring] on [track].
 */
internal class BarPalette(
    val page: Color, val fill: Color, val edgeTop: Color, val edge: Color, val text: Color, val quiet: Color, val face: Color, val glyph: Color, val ring: Color, val track: Color,
)

// The glass over a picture, written in the picture's ink. By day the ink is dark and the glass a pale frost; at night, and over a picture an open view has dimmed, the ink is light and the
// glass only a breath of white. Where the device cannot blur, the tint alone keeps the words readable, so it is stronger. The gold of the ring is fixed: the glass stands on the picture, not on the theme.
private val GOLD_BY_DAY = Color(0xFFA98530)
private val GOLD_BY_NIGHT = Color(0xFFD9B66A)

private class Glass(val frost: Color, val noBlur: Color, val edgeTop: Float, val edge: Float, val face: Float, val track: Color, val ring: Color)

private val DAY = Glass(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.7f), edgeTop = 0.85f, edge = 0.45f, face = 0.5f, track = Color.Black.copy(alpha = 0.24f), ring = GOLD_BY_DAY)
private val NIGHT = Glass(Color.White.copy(alpha = 0.13f), Color.Black.copy(alpha = 0.42f), edgeTop = 0.36f, edge = 0.14f, face = 0.16f, track = Color.White.copy(alpha = 0.32f), ring = GOLD_BY_NIGHT)

/**
 * The colors for where the bar stands ([stand]): with none, the theme's card on the theme's page; over a view of the theme's on a screen with a picture, the same card with no page of its
 * own; over the picture itself, glass written in the picture's ink. The change between them is animated.
 */
@Composable
internal fun rememberBarPalette(stand: BarStand?): BarPalette {
    val theme = QuranTheme.colors
    val ink = stand?.ink
    val target = if (ink == null) {
        val page = if (stand == null) theme.background else theme.background.copy(alpha = 0f)
        BarPalette(page, theme.surface, theme.divider, theme.divider, theme.text, theme.textSecondary, theme.accent, theme.onAccent, theme.ornament, theme.divider)
    } else {
        val glass = if (ink.ink.isLightInk()) NIGHT else DAY
        BarPalette(
            theme.background.copy(alpha = 0f), if (LocalBackdropBlur.current) glass.frost else glass.noBlur, Color.White.copy(alpha = glass.edgeTop), Color.White.copy(alpha = glass.edge),
            ink.ink, ink.quiet, Color.White.copy(alpha = glass.face), ink.ink, glass.ring, glass.track,
        )
    }
    val spec = motionSpec<Color>()
    return BarPalette(
        animateColorAsState(target.page, spec).value, animateColorAsState(target.fill, spec).value, animateColorAsState(target.edgeTop, spec).value,
        animateColorAsState(target.edge, spec).value, animateColorAsState(target.text, spec).value, animateColorAsState(target.quiet, spec).value,
        animateColorAsState(target.face, spec).value, animateColorAsState(target.glyph, spec).value, animateColorAsState(target.ring, spec).value,
        animateColorAsState(target.track, spec).value,
    )
}
