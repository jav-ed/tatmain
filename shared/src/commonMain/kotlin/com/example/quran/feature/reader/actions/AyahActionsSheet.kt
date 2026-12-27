package com.example.quran.feature.reader.actions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.example.quran.core.design.components.controls.rememberCopyFeedback
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.rows.RowGroup
import com.example.quran.core.design.feedback.rememberTicks
import com.example.quran.core.design.icons.DrawOnIcon
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.language.words.ReaderActionsText
import com.example.quran.core.language.words.ReaderShareText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.SurahInfo
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.personal.HighlightColor
import com.example.quran.core.contact.report.SOMETHING_WRONG

/** What the sheet says about the ayah it is for. */
class AyahSheetFacts(
    val surah: SurahInfo,
    val ayah: Int,
    /** The saved places that hold this ayah (none when it is not saved): the row offers to remove them, or to save the ayah. */
    val holding: List<SavedPassage>,
    /** The colour this ayah is marked with (feature P5), or null. */
    val highlight: HighlightColor?,
    /** How many notes the reader wrote on this ayah (feature P4). */
    val noteCount: Int,
    /** In how many of the reader's collections this ayah is (feature P2). */
    val collectionCount: Int,
    /** The page of the Madinah Mushaf (1..604) and the juz (1..30) that hold this ayah, so a row can say exactly what it plays. */
    val page: Int,
    val juz: Int,
    /** False when the voice chosen in the settings cannot start this surah at an ayah (a recording in one file without times that fit): the strip then offers the surah from its start and the way to another voice. */
    val startsAtAyah: Boolean,
)

/** What each row of the sheet does. A share row is offered only where the platform can share, so its action is null where it cannot. */
class AyahSheetActions(
    /** Marks the ayah with the colour, or takes the mark away when the colour is null. */
    val onHighlight: (HighlightColor?) -> Unit,
    /** Opens the notes on this ayah (feature P4). */
    val onNotes: () -> Unit,
    /** Opens the collections to put this ayah in or take it out (feature P2). */
    val onCollect: () -> Unit,
    val onPlayFromHere: () -> Unit,
    /** Plays this ayah alone, as often as the listener chose for a range (feature A8). */
    val onPlayThisOnly: () -> Unit,
    /** Plays the whole page that holds this ayah (feature A8). */
    val onPlayPage: () -> Unit,
    /** Plays the whole juz that holds this ayah (feature A8). */
    val onPlayJuz: () -> Unit,
    /** Opens the reciters, from the strip of a voice that cannot start at an ayah. */
    val onChooseReciter: () -> Unit,
    val onToggleSaved: () -> Unit,
    /** Starts choosing a run of ayat that begins at this one. */
    val onChooseRange: () -> Unit,
    /** Opens this ayah in every bundled translation, one under the other (feature S2). */
    val onCompare: () -> Unit,
    val onCopy: () -> Unit,
    /** Opens the system's share sheet with this ayah, or null where the platform has none: the row is then not offered. */
    val onShare: (() -> Unit)?,
    /** Opens the card of this ayah to send as a picture (feature P9), or null where the platform cannot share a picture: the row is then not offered. */
    val onShareImage: (() -> Unit)?,
    /** Opens the reasons to write to us about this ayah. */
    val onReport: () -> Unit,
)

/**
 * What can be done with one ayah, opened by holding it (feature R14). One sheet, the same everywhere. For now
 * the four ways to listen stand together in a strip at the top ([ListenStrip], feature A8), the ayah can be saved or taken out of the saved ayat, a run of ayat can be chosen from here
 * (feature P1), it can be marked with a soft colour (feature P5), the reader can write notes on it (feature P4), it can be put in collections (feature P2), it can be seen in every translation at once (feature S2), or the ayah can be copied with its reference and credit, or shared with the same text through the system's share sheet
 * (feature P8) or as a picture card (feature P9). The last row is the way to tell us that something is wrong (feature SD9). Notes and the rest get
 * their rows here when their features exist. After a copy the row says so for a moment and the sheet closes, because the
 * clipboard gives no sign of its own on every platform.
 */
@Composable
fun AyahActionsSheet(facts: AyahSheetFacts, actions: AyahSheetActions, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val ticks = rememberTicks()
    var copied by rememberCopyFeedback(onClose)
    SheetSurface(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                QuranText(SharedPlacesText.ayah(facts.ayah), typography.title)
                QuranText("${facts.surah.number}. ${facts.surah.transliteratedName}", typography.caption, color = colors.textSecondary)
            }
            IconSymbolButton(LucideIcons.X, SharedPagesText.close, onClose)
        }
        ListenStrip(facts, actions)
        // A hairline between the rows and none after the last: the sheet is one list, and the strip above is the one thing that stands out of it.
        RowGroup(title = null) {
            row {
                ActionRow(label = saveLabel(facts.holding), onClick = {
                    if (facts.holding.isEmpty()) ticks.saved() else ticks.unsaved()
                    actions.onToggleSaved()
                }) {
                    LucideIcon(if (facts.holding.isNotEmpty()) LucideIcons.StarFilled else LucideIcons.Star, colors.accent, size = IconSize.action)
                }
            }
            row { HighlightRow(selected = facts.highlight, onPick = actions.onHighlight) }
            row { ActionRow(label = if (facts.noteCount == 0) ReaderActionsText.writeNote else ReaderActionsText.notesHere(facts.noteCount), onClick = actions.onNotes) { LucideIcon(LucideIcons.NotebookPen, colors.accent, size = IconSize.action) } }
            row { ActionRow(label = collectLabel(facts.collectionCount), onClick = actions.onCollect) { LucideIcon(LucideIcons.FolderPlus, colors.accent, size = IconSize.action) } }
            row { ActionRow(label = ReaderActionsText.chooseRange, onClick = actions.onChooseRange) { LucideIcon(LucideIcons.ListChecks, colors.accent, size = IconSize.action) } }
            row { ActionRow(label = ReaderActionsText.compare, onClick = actions.onCompare) { LucideIcon(LucideIcons.Languages, colors.accent, size = IconSize.action) } }
            row {
                ActionRow(
                    label = if (copied) SharedActionsText.copied else ReaderActionsText.copyWithReference,
                    onClick = {
                        if (copied) return@ActionRow
                        actions.onCopy()
                        copied = true
                    },
                ) {
                    // The check mark draws itself when the copy is done.
                    if (copied) DrawOnIcon(LucideIcons.Check, colors.accent, size = IconSize.action) else LucideIcon(LucideIcons.Copy, colors.accent, size = IconSize.action)
                }
            }
            actions.onShare?.let { share -> row { ActionRow(label = SharedActionsText.share, onClick = share) { LucideIcon(LucideIcons.Share2, colors.accent, size = IconSize.action) } } }
            actions.onShareImage?.let { share -> row { ActionRow(label = ReaderShareText.asImage, onClick = share) { LucideIcon(LucideIcons.Image, colors.accent, size = IconSize.action) } } }
            row { ActionRow(label = SOMETHING_WRONG, onClick = actions.onReport) { LucideIcon(LucideIcons.MessageCircle, colors.accent, size = IconSize.action) } }
        }
    }
}

private fun collectLabel(count: Int): String = when (count) {
    0 -> ReaderActionsText.addToCollection
    1 -> ReaderActionsText.inOneCollection
    else -> ReaderActionsText.inCollections(count)
}

// A saved run says which ayat go when it is removed. Two saved places over one ayah are both taken out, so the row does not name one.
private fun saveLabel(holding: List<SavedPassage>): String = when {
    holding.isEmpty() -> ReaderActionsText.saveAyah
    holding.size == 1 && !holding.single().isSingleAyah -> ReaderActionsText.unsaveRange(holding.single().first.ayah, holding.single().last.ayah)
    else -> ReaderActionsText.unsaveAyat
}

/** One thing to do with an ayah: its icon and its name. */
@Composable
internal fun ActionRow(label: String, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        // A box of one size for every icon, so the labels start at the same place.
        Box(Modifier.size(IconSize.large), contentAlignment = Alignment.Center) { icon() }
        QuranText(text = label, style = QuranTheme.typography.body)
    }
}
