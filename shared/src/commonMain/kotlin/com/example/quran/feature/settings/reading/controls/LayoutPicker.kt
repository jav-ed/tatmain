package com.example.quran.feature.settings.reading.controls

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.pickers.PictureGrid
import com.example.quran.core.design.components.pickers.PreviewChoice
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.settings.ReaderLayout

/**
 * The choice of how the reader shows a surah: one small page for each of the [layouts], each with a drawing of its lines (thick bars for the Arabic, thin ones for the translation,
 * as the reader sets them) over its name, so the reader chooses by seeing. The pages share the width. Nothing in the drawings is text.
 */
@Composable
fun LayoutPicker(selected: ReaderLayout, layouts: List<ReaderLayout>, onSelect: (ReaderLayout) -> Unit, modifier: Modifier = Modifier) {
    PictureGrid(layouts, layouts.size, modifier.fillMaxWidth(), largeColumns = 2, gap = Spacing.s, rowGap = Spacing.m) { layout, cell -> LayoutCard(layout, layout == selected, { onSelect(layout) }, cell) }
}

@Composable
private fun LayoutCard(layout: ReaderLayout, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = QuranTheme.colors
    val arabic = colors.text.copy(alpha = ARABIC_ALPHA)
    val translation = colors.textSecondary.copy(alpha = TRANSLATION_ALPHA)
    PreviewChoice(layout.displayName, selected, onClick, PAGE_HEIGHT, colors.surface, colors.divider, modifier) {
        inset(PAGE_PAD.toPx()) { drawPage(layout, arabic, translation) }
    }
}

// One bar of a drawing: A is a thick bar of the Arabic (set from the right), T a thin one of the translation (set from the left); the number is how much of the width it takes.
private enum class Kind { A, T }
private class Bar(val kind: Kind, val share: Float)

private val ARABIC_ONLY = listOf(Bar(Kind.A, .95f), Bar(Kind.A, .8f), Bar(Kind.A, .9f), Bar(Kind.A, .6f), Bar(Kind.A, .85f))
private val TRANSLATION_ONLY = listOf(Bar(Kind.T, .9f), Bar(Kind.T, .7f), Bar(Kind.T, .85f), Bar(Kind.T, .5f), Bar(Kind.T, .8f), Bar(Kind.T, .6f))
private val STACKED = listOf(Bar(Kind.A, .95f), Bar(Kind.A, .65f), Bar(Kind.T, .85f), Bar(Kind.T, .5f), Bar(Kind.A, .9f), Bar(Kind.T, .7f))

private fun DrawScope.drawPage(layout: ReaderLayout, arabic: Color, translation: Color) {
    when (layout) {
        ReaderLayout.ArabicOnly -> column(ARABIC_ONLY, 0f, 1f, arabic, translation)
        ReaderLayout.TranslationOnly -> column(TRANSLATION_ONLY, 0f, 1f, arabic, translation)
        ReaderLayout.Stacked -> column(STACKED, 0f, 1f, arabic, translation)
        // Arabic on the left and its translation on the right, ayah by ayah, as the reader sets it.
        ReaderLayout.SideBySide -> {
            column(ARABIC_ONLY, 0f, COLUMN_SHARE, arabic, translation)
            column(TRANSLATION_ONLY, 1f - COLUMN_SHARE, 1f, arabic, translation)
        }
    }
}

// The bars of one column, from the top, [from] to [to] being the part of the width the column has (0 to 1).
private fun DrawScope.column(bars: List<Bar>, from: Float, to: Float, arabic: Color, translation: Color) {
    val pitch = size.height / bars.size
    val left = size.width * from
    val width = size.width * (to - from)
    bars.forEachIndexed { index, bar ->
        val thick = bar.kind == Kind.A
        val height = (if (thick) THICK else THIN).toPx()
        val length = width * bar.share
        val y = index * pitch + (pitch - height) / 2
        val x = if (thick) left + width - length else left
        drawRoundRect(if (thick) arabic else translation, Offset(x, y), Size(length, height), CornerRadius(height / 2))
    }
}

private val PAGE_HEIGHT = 72.dp
private val PAGE_PAD = 10.dp
private val THICK = 5.dp
private val THIN = 3.dp
private const val COLUMN_SHARE = 0.46f
private const val ARABIC_ALPHA = 0.8f
private const val TRANSLATION_ALPHA = 0.45f
