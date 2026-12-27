package com.example.quran.feature.reader.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.ReaderNotesText
import com.example.quran.core.personal.Note

/**
 * The small mark of the notes under an ayah (feature P4): the pen icon and the first line of the note, or how many notes there are. A tap opens
 * the notes of the ayah. It shows the reader's own words and nothing of the Quran.
 */
@Composable
fun NoteMark(notes: List<Note>, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val text = if (notes.size == 1) notes.single().body.trim().lineSequence().first() else ReaderNotesText.count(notes.size)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = ReaderNotesText.openNotes, onClick = onClick)
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        LucideIcon(LucideIcons.NotebookPen, colors.ornament, size = IconSize.small)
        QuranText(text, QuranTheme.typography.caption, modifier = Modifier.weight(1f), color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
