package com.example.quran.core.design.scene.choice

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.example.quran.core.design.layout.Spacing

// Let larger labels use more width without making the thumbnails push them below the sheet.
private const val MAX_PREVIEW_HEIGHT_SCALE = 1.5f
private const val MAX_CARD_WIDTH_SCALE = 1.8f

/**
 * A row of small pictures that slides sideways, a card for each choice, drawn by the same code as the home ([preview]). The [chosen] card is ringed and the row opens with it in view, so a long
 * row (the pictures) never hides what is chosen. A card is as wide as [CARD_WIDTH] at the normal text size and wider with larger text, so its name still fits under it. All the cards of a row
 * are made at once, as the rows of the page always were: a row has at most a dozen, and every card can then be reached, by a finger and by a screen reader, without the row having to find it first.
 */
@Composable
internal fun <T> ChoiceCards(items: List<T>, chosen: T?, label: (T) -> String, onChoose: (T) -> Unit, preview: @Composable (T, Modifier) -> Unit) {
    val density = LocalDensity.current
    val scale = density.fontScale.coerceIn(1f, MAX_CARD_WIDTH_SCALE)
    val width = CARD_WIDTH * scale
    val ratio = PREVIEW_RATIO * (scale / scale.coerceAtMost(MAX_PREVIEW_HEIGHT_SCALE))
    // The row opens with one card before the chosen one in view, so the reader sees that the row goes on to both sides.
    val opensAt = with(density) { ((width + Spacing.m) * (items.indexOf(chosen) - 1).coerceAtLeast(0)).roundToPx() }
    Row(Modifier.horizontalScroll(rememberScrollState(opensAt)).padding(horizontal = Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        items.forEach { item -> PreviewCard(label(item), selected = item == chosen, onClick = { onChoose(item) }, modifier = Modifier.width(width), ratio = ratio) { modifier -> preview(item, modifier) } }
    }
}
