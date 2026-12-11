package com.example.quran.feature.settings.reading.controls

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.pickers.PictureGrid
import com.example.quran.core.design.components.pickers.PreviewChoice
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.ThemePalette

/** Palettes as a grid of small pages, [COLUMNS] to a row ([PictureGrid]: two to a row from large text). [chosen] is marked only if it is one of them. */
@Composable
fun ThemeGrid(themes: List<AppTheme>, chosen: AppTheme, onPick: (AppTheme) -> Unit) {
    PictureGrid(themes, COLUMNS) { theme, modifier -> ThemePreviewCard(theme, theme.displayName, theme == chosen, { onPick(theme) }, modifier) }
}

/**
 * A theme that previews itself as a small page drawn in its own colors: the paper, two lines of Arabic and two of translation in its ink, a hairline in its gold and a button in its accent.
 * The page, the ring of the chosen one and the name are those of every choice shown as a picture of itself ([PreviewChoice]). With [night] the right half of the page is drawn in that
 * face: the look as it is when the phone decides between light and dark.
 */
@Composable
fun ThemePreviewCard(theme: AppTheme, name: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, night: AppTheme? = null) {
    val palette = theme.palette
    PreviewChoice(name, selected, onClick, PAGE_HEIGHT, palette.paper, palette.ink.copy(alpha = EDGE_ALPHA), modifier) {
        drawTheme(palette)
        if (night != null) {
            clipRect(left = size.width / 2) {
                drawRect(night.palette.paper)
                drawTheme(night.palette)
            }
        }
    }
}

private fun DrawScope.drawTheme(palette: ThemePalette) {
    val pad = PAD.toPx()
    val width = size.width - pad * 2
    val thick = THICK.toPx()
    val thin = THIN.toPx()
    // The Arabic is set from the right, the translation from the left, as the reader sets them.
    fun bar(color: Color, y: Float, height: Float, share: Float, fromRight: Boolean) {
        val length = width * share
        drawRoundRect(color, Offset(if (fromRight) size.width - pad - length else pad, y), Size(length, height), CornerRadius(height / 2))
    }
    bar(palette.ink, pad, thick, 1f, true)
    bar(palette.ink, pad + thick * 2, thick, 0.78f, true)
    drawLine(palette.gold, Offset(pad, pad + thick * 4.2f), Offset(size.width - pad, pad + thick * 4.2f), strokeWidth = 1.dp.toPx())
    bar(palette.ink.copy(alpha = TRANSLATION_ALPHA), pad + thick * 5.4f, thin, 0.9f, false)
    bar(palette.ink.copy(alpha = TRANSLATION_ALPHA), pad + thick * 5.4f + thin * 2.4f, thin, 0.6f, false)
    bar(palette.accent, size.height - pad - BUTTON.toPx(), BUTTON.toPx(), 0.42f, false)
}

internal const val COLUMNS = 3
private val PAGE_HEIGHT = 92.dp
private val PAD = 10.dp
private val THICK = 5.dp
private val THIN = 3.dp
private val BUTTON = 8.dp
private const val EDGE_ALPHA = 0.18f
private const val TRANSLATION_ALPHA = 0.45f
