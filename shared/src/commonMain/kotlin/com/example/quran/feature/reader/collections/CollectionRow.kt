package com.example.quran.feature.reader.collections

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.pickers.ChosenRing
import com.example.quran.core.design.components.pickers.ChosenRingSquare
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.personal.AyahCollection
import com.example.quran.core.personal.placesText

/**
 * One collection of the sheet as a row on the paper, built as the rows of a single choice are ([com.example.quran.core.design.components.rows.ChoiceRow]): the name in semibold, in the accent while the place is in
 * the collection, how many places it holds under it, and a mark at the end (a [ChosenRing] with the square corners of [ChosenRingSquare], the mark of a choice among many). The whole row is the target of the tap, and a screen
 * reader hears a check box that is checked or not. The sheet puts a hairline between the rows and keeps them in one column.
 */
@Composable
internal fun CollectionRow(collection: AyahCollection, member: Boolean, onToggle: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val ink by animateColorAsState(if (member) colors.accent else colors.text, motionSpec<Color>(Motion.QUICK_MILLIS))
    // The mark is level with the first line and not with the middle of the row: a name of two or three lines keeps it by its first.
    Row(
        modifier = Modifier.fillMaxWidth().toggleable(value = member, role = Role.Checkbox) { onToggle() }.padding(vertical = Spacing.m),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // The reader names a collection, so the name can be a phrase: it keeps a hyphen whole and does not end on a word alone. A screen reader and a test see the name as it was typed.
            NameText(collection.name, typography.body.copy(fontWeight = FontWeight.SemiBold), color = ink, noWidow = true)
            QuranText(collection.placesText(), typography.caption, color = colors.textSecondary)
        }
        ChosenRing(member, Modifier.align(Alignment.Top), shape = ChosenRingSquare)
    }
}
