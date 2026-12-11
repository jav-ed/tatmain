package com.example.quran.core.design.components.pickers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText

/**
 * Choices shown as pictures over their names ([PreviewChoice]: the layouts and backgrounds of the reader, the looks of a shared card), [columns] to a row, each row sharing the width. The last row keeps the width of a card for
 * each missing one, so the cards stay one size. From large text the row has [largeColumns] (one fewer by default), so a name keeps the width of its longest word: at twice the text size
 * "Translation" and "Photographic" broke in the middle of the word in a third or a half of the page.
 */
@Composable
fun <T> PictureGrid(
    items: List<T>,
    columns: Int,
    modifier: Modifier = Modifier,
    largeColumns: Int = (columns - 1).coerceAtLeast(1),
    gap: Dp = Spacing.m,
    rowGap: Dp = Spacing.l,
    item: @Composable (T, Modifier) -> Unit,
) {
    val perRow = if (isLargeText()) largeColumns else columns
    Column(modifier, verticalArrangement = Arrangement.spacedBy(rowGap)) {
        items.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { item(it, Modifier.weight(1f)) }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
