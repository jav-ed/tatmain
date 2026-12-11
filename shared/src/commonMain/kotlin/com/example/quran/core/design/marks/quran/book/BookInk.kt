package com.example.quran.core.design.marks.quran.book

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.quran.core.design.theme.QuranTheme

/**
 * The materials of the book, as `ink_Piece.css` of the Rishta Web site mixes them, in the colours of this app: the line is the text colour, the cloth is the deep green of the deep card, the gold is
 * the gold of that card, the gilded page edges and the ribbon are paler golds (the web's #e0cd96 and #eee4c6 are the gold turned that much toward white), and the tint under a line of writing is a wash
 * of the app's green over the ground (more of it on a dark ground, where a quarter of the green does not stand off it).
 */
internal class BookInk(
    val line: Color,
    val ground: Color,
    val stone: Color,
    val cloth: Color,
    val gold: Color,
    val edge: Color,
    val ribbon: Color,
)

private const val STONE_LIGHT = 0.24f
private const val STONE_DARK = 0.42f
private const val EDGE_PALE = 0.3f
private const val RIBBON_PALE = 0.62f

/** [ground] is the colour of what the book stands on: it fills the page and the holes of the drawing. */
@Composable
internal fun rememberBookInk(ground: Color): BookInk {
    val colors = QuranTheme.colors
    return remember(ground, colors.text, colors.accent, colors.heroDeep, colors.heroOrnament, colors.isDark) {
        BookInk(
            line = colors.text,
            ground = ground,
            stone = lerp(ground, colors.accent, if (colors.isDark) STONE_DARK else STONE_LIGHT),
            cloth = colors.heroDeep,
            gold = colors.heroOrnament,
            edge = lerp(colors.heroOrnament, Color.White, EDGE_PALE),
            ribbon = lerp(colors.heroOrnament, Color.White, RIBBON_PALE),
        )
    }
}
