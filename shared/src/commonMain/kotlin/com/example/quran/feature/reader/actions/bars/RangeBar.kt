package com.example.quran.feature.reader.actions.bars

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.cards.paper
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.rememberCopyFeedback
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.DrawOnIcon
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.ReaderActionsText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SharedPlacesText

/**
 * Shown over the bottom of the reader, on the veil of the page ([BarVeil]), while a run of ayat is being chosen (feature P1). It says which ayat are chosen, and offers
 * to save them, put them in a collection, write a note, copy them with their reference and credit, or share them. A tap on another ayah of the surah moves the end of the run.
 * Saving ends the choosing at once; sharing ends it after handing over the content, so dismissing a format or preview keeps the range. After a copy the bar says so for a moment and then ends it, because the clipboard gives
 * no sign of its own on every platform.
 */
@Composable
fun RangeBar(
    surahName: String,
    selection: RangeSelection,
    /** Plays the chosen ayat, as often as the listener chose in the player, and ends the choosing. */
    onListen: () -> Unit,
    onSave: () -> Unit,
    /** Opens the collections to put the chosen run in (feature P2) and ends the choosing. */
    onCollect: () -> Unit,
    /** Opens the existing note editor for the chosen run (P4) and ends the choosing. */
    onNote: () -> Unit,
    onCopy: () -> Unit,
    /** Opens the format choice or the system's text share with these ayat; null where the platform cannot share. */
    onShare: (() -> Unit)?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val shape = ControlStyle.card
    var copied by rememberCopyFeedback(onClose)
    val chosen = selection.passage
    BarVeil(modifier) {
        Column(
            modifier = Modifier
                .widthIn(max = Spacing.readingColumn)
                .fillMaxWidth()
                // Without the player bar below, nothing else keeps the bar off the system's navigation bar or gesture handle.
                .navigationBarsPadding()
                .padding(Spacing.m)
                .paper(shape)
                .padding(horizontal = Spacing.l, vertical = Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    QuranText(if (chosen.isSingleAyah) SharedPlacesText.ayah(chosen.first.ayah) else SharedPlacesText.ayat(chosen.first.ayah, chosen.last.ayah), typography.barTitle)
                    QuranText(
                        if (chosen.isSingleAyah) ReaderActionsText.tapLast(surahName) else ReaderActionsText.tapOther(surahName),
                        typography.caption.copy(textDirection = TextDirection.ContentOrLtr),
                        color = colors.textSecondary,
                    )
                }
                IconSymbolButton(LucideIcons.X, ReaderActionsText.cancelRange, onClose)
            }
            // Equal-width actions retain the normal row. Large text gets at most three per row so labels stay readable and targets stay usable.
            FlowRow(Modifier.fillMaxWidth(), maxItemsInEachRow = if (isLargeText()) 3 else 6) {
                BarAction(SharedActionsText.listen, onListen, Modifier.weight(1f)) { LucideIcon(LucideIcons.PlayFilled, colors.accent, size = IconSize.regular) }
                BarAction(ReaderActionsText.save, onSave, Modifier.weight(1f)) { LucideIcon(LucideIcons.Star, colors.accent, size = IconSize.regular) }
                BarAction(ReaderActionsText.collect, onCollect, Modifier.weight(1f)) { LucideIcon(LucideIcons.FolderPlus, colors.accent, size = IconSize.regular) }
                BarAction(ReaderActionsText.note, onNote, Modifier.weight(1f)) { LucideIcon(LucideIcons.NotebookPen, colors.accent, size = IconSize.regular) }
                BarAction(if (copied) SharedActionsText.copied else SharedActionsText.copy, { if (!copied) { onCopy(); copied = true } }, Modifier.weight(1f)) {
                    if (copied) DrawOnIcon(LucideIcons.Check, colors.accent, size = IconSize.regular) else LucideIcon(LucideIcons.Copy, colors.accent, size = IconSize.regular)
                }
                if (onShare != null) BarAction(SharedActionsText.share, onShare, Modifier.weight(1f)) { LucideIcon(LucideIcons.Share2, colors.accent, size = IconSize.regular) }
            }
        }
    }
}

@Composable
private fun BarAction(label: String, onClick: () -> Unit, modifier: Modifier, icon: @Composable () -> Unit) {
    Column(
        modifier = modifier.clip(ControlStyle.inline).clickable(role = Role.Button, onClick = onClick).padding(vertical = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        icon()
        QuranText(label, QuranTheme.typography.caption)
    }
}
