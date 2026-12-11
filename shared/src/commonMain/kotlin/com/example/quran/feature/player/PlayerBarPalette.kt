package com.example.quran.feature.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.PictureInk
import com.example.quran.core.design.theme.QuranTheme

/** The colors of the bar: [page] under the card (and the system navigation bar), the [card] with its [edge], the [text] and the [quiet] line, the round [button] with its [glyph], and the progress [track] and [fill]. */
internal class BarPalette(
    val page: Color, val card: Color, val edge: Color, val text: Color, val quiet: Color, val button: Color, val glyph: Color, val track: Color, val fill: Color,
)

// The bar on a picture has no card and no page: a thin ring of the ink, as the line at the bottom of the home has (a wash would turn the picture behind it to mud). The colors that are not drawn
// keep the color of the theme at no opacity, so the change from the card to the picture is a fade and never a pass through another color.
private const val RING_ALPHA = 0.42f
private const val TRACK_ALPHA = 0.2f
private const val FILL_ALPHA = 0.75f

// The glyph of the round button is the other tone of the ink: dark on a light ink (a night picture), light on a dark one.
private val DARK_GLYPH = Color(0xFF0F1512)
private val LIGHT_GLYPH = Color(0xFFFBF7EE)

/** The colors of the bar for the theme's card, or, when [onPicture] has the ink of the picture behind the bar, for the bar written on that picture. The change between them is animated. */
@Composable
internal fun rememberBarPalette(onPicture: PictureInk?): BarPalette {
    val theme = QuranTheme.colors
    val target = if (onPicture == null) {
        BarPalette(theme.background, theme.surface, theme.divider, theme.text, theme.textSecondary, theme.accent, theme.onAccent, theme.divider, theme.ornament)
    } else {
        val ink = onPicture.ink
        val glyph = if (ink.luminance() > 0.5f) DARK_GLYPH else LIGHT_GLYPH
        BarPalette(theme.background.copy(alpha = 0f), theme.surface.copy(alpha = 0f), ink.copy(alpha = RING_ALPHA), ink, onPicture.quiet, ink, glyph, ink.copy(alpha = TRACK_ALPHA), ink.copy(alpha = FILL_ALPHA))
    }
    val spec = motionSpec<Color>()
    return BarPalette(
        animateColorAsState(target.page, spec).value, animateColorAsState(target.card, spec).value, animateColorAsState(target.edge, spec).value,
        animateColorAsState(target.text, spec).value, animateColorAsState(target.quiet, spec).value, animateColorAsState(target.button, spec).value,
        animateColorAsState(target.glyph, spec).value, animateColorAsState(target.track, spec).value, animateColorAsState(target.fill, spec).value,
    )
}
