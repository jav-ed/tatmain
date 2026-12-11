package com.example.quran.feature.settings.reading.controls.typography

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
import com.example.quran.core.design.typography.LineSpacing

/** The choice of the space between the lines: a small page for each, drawn with three lines of Arabic set that far apart, so the reader sees the difference. Nothing in the drawings is text. */
@Composable
fun LineSpacingPicker(selected: LineSpacing, onSelect: (LineSpacing) -> Unit) {
    val colors = QuranTheme.colors
    val ink = colors.text.copy(alpha = INK_ALPHA)
    PictureGrid(LineSpacing.entries, LineSpacing.entries.size, Modifier.fillMaxWidth(), largeColumns = 2, gap = Spacing.s, rowGap = Spacing.m) { spacing, cell ->
        PreviewChoice(spacing.displayName, spacing == selected, { onSelect(spacing) }, PAGE_HEIGHT, colors.surface, colors.divider, cell) {
            inset(PAGE_PAD.toPx(), 0f) { drawLines(spacing, ink) }
        }
    }
}

// Three lines from the right, as Arabic is set, centred in the card. The real factors (0.88 to 1.2) would hardly show at this size, so the gap between lines is stretched to be seen.
private fun DrawScope.drawLines(spacing: LineSpacing, ink: Color) {
    val bar = BAR.toPx()
    val pitch = bar + (spacing.factor - GAP_ORIGIN) * GAP_STRETCH.toPx()
    val top = (size.height - (pitch * (SHARES.size - 1) + bar)) / 2
    SHARES.forEachIndexed { index, share ->
        val length = size.width * share
        drawRoundRect(ink, Offset(size.width - length, top + index * pitch), Size(length, bar), CornerRadius(bar / 2))
    }
}

private val PAGE_HEIGHT = 72.dp
private val PAGE_PAD = 10.dp
private val BAR = 5.dp
private val GAP_STRETCH = 28.dp
private const val GAP_ORIGIN = 0.7f
private const val INK_ALPHA = 0.8f
private val SHARES = listOf(0.95f, 0.7f, 0.85f)
