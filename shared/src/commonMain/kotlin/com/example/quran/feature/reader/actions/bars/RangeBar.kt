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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.cards.paper
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.DrawOnIcon
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme
import kotlinx.coroutines.delay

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
    val shape = RoundedCornerShape(16.dp)
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (!copied) return@LaunchedEffect
        delay(COPIED_SHOWN_MILLIS)
        onClose()
    }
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
                    QuranText(if (chosen.isSingleAyah) "Ayah ${chosen.first.ayah}" else "Ayat ${chosen.first.ayah} to ${chosen.last.ayah}", typography.entry.copy(fontSize = TITLE_SIZE, lineHeight = TITLE_LINE, textDirection = TextDirection.ContentOrLtr))
                    QuranText(
                        if (chosen.isSingleAyah) "$surahName. Tap the last ayah of the range." else "$surahName. Tap another ayah to change the end.",
                        typography.caption.copy(textDirection = TextDirection.ContentOrLtr),
                        color = colors.textSecondary,
                    )
                }
                IconSymbolButton(LucideIcons.X, "Cancel choosing a range", onClose)
            }
            // Equal-width actions retain the normal row. Large text gets at most three per row so labels stay readable and targets stay usable.
            FlowRow(Modifier.fillMaxWidth(), maxItemsInEachRow = if (isLargeText()) 3 else 6) {
                BarAction("Listen", onListen, Modifier.weight(1f)) { LucideIcon(LucideIcons.PlayFilled, colors.accent, size = 20.dp) }
                BarAction("Save", onSave, Modifier.weight(1f)) { LucideIcon(LucideIcons.Star, colors.accent, size = 20.dp) }
                BarAction("Collect", onCollect, Modifier.weight(1f)) { LucideIcon(LucideIcons.FolderPlus, colors.accent, size = 20.dp) }
                BarAction("Note", onNote, Modifier.weight(1f)) { LucideIcon(LucideIcons.NotebookPen, colors.accent, size = 20.dp) }
                BarAction(if (copied) "Copied" else "Copy", { if (!copied) { onCopy(); copied = true } }, Modifier.weight(1f)) {
                    if (copied) DrawOnIcon(LucideIcons.Check, colors.accent, size = 20.dp) else LucideIcon(LucideIcons.Copy, colors.accent, size = 20.dp)
                }
                if (onShare != null) BarAction("Share", onShare, Modifier.weight(1f)) { LucideIcon(LucideIcons.Share2, colors.accent, size = 20.dp) }
            }
        }
    }
}

// The title of the bar is a name of a place, in the serif of the app like the title of the sheet of the same ayah.
private val TITLE_SIZE = 20.sp
private val TITLE_LINE = 24.sp

// How long "Copied" stays before the choosing ends: long enough to read, short enough not to hold the reader up.
private const val COPIED_SHOWN_MILLIS = 700L

@Composable
private fun BarAction(label: String, onClick: () -> Unit, modifier: Modifier, icon: @Composable () -> Unit) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        icon()
        QuranText(label, QuranTheme.typography.caption)
    }
}
