package com.example.quran.feature.reader.actions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.audio.CANNOT_START_AT_AYAH
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.ReaderActionsText

/**
 * What a tap on an ayah offers (feature R14), standing in the ayah's own card under its text (owner, 2026-12-11: no second bar over the player, no loud button, nothing covering the Arabic): a hairline,
 * then one sentence of plain words in the accent, "Listen from here", "Save", "More", set from the start edge 24 dp apart. The most common wish is to start the recitation at the ayah being read, which used
 * to need a hidden long press and a search in a tall sheet. A voice that cannot start at an ayah (a recording in one file whose times are missing or do not fit) would start at the beginning of the surah,
 * so the first words say that, "Listen from the start", and a line over the row says why: the offer never promises what the recording cannot do. Holding an ayah still opens the whole sheet at once, and
 * More opens it from here. At a large text the words wrap onto a second line between the three, never inside a word.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AyahActionsRow(
    saved: Boolean,
    /** False when the voice cannot start this surah at an ayah: the first words then listen from the start and the row says why. */
    startsAtAyah: Boolean,
    onListenFromHere: () -> Unit,
    onToggleSaved: () -> Unit,
    /** Opens the whole sheet of this ayah. */
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(horizontal = Spacing.l)) {
        // English words read left to right in any layout, like the rows of the sheets.
        if (!startsAtAyah) NoWidowText(CANNOT_START_AT_AYAH, QuranTheme.typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = QuranTheme.colors.textSecondary, modifier = Modifier.padding(bottom = Spacing.xs))
        HairlineDivider()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xl), verticalArrangement = Arrangement.Center, itemVerticalAlignment = Alignment.CenterVertically) {
            Word(LucideIcons.PlayFilled, if (startsAtAyah) ReaderActionsText.listenFromHere else ReaderActionsText.listenFromStart, onListenFromHere, bold = true)
            Word(if (saved) LucideIcons.StarFilled else LucideIcons.Star, if (saved) ReaderActionsText.saved else ReaderActionsText.save, onToggleSaved, description = if (saved) ReaderActionsText.unsave else ReaderActionsText.saveAyah)
            Word(null, ReaderActionsText.more, onMore)
        }
    }
}

/** One action as plain words in the accent, with a small glyph before it where it has one: no fill, a 48 dp target. */
@Composable
private fun Word(icon: ImageVector?, words: String, onClick: () -> Unit, bold: Boolean = false, description: String? = null) {
    val colors = QuranTheme.colors
    Row(
        modifier = Modifier
            .heightIn(min = Spacing.touchTarget)
            .clip(ControlStyle.compact)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { if (description != null) contentDescription = description }
            .padding(horizontal = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        if (icon != null) LucideIcon(icon, colors.accent, size = IconSize.inline)
        QuranText(words, QuranTheme.typography.body.let { if (bold) it.copy(fontWeight = FontWeight.SemiBold) else it }, color = colors.accent)
    }
}
