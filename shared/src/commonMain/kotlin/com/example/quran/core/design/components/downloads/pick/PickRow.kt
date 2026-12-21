package com.example.quran.core.design.components.downloads.pick

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.pickers.ChosenRing
import com.example.quran.core.design.components.pickers.ChosenRingSize
import com.example.quran.core.design.components.pickers.ChosenRingSquare
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * A row of a list while the reader picks several (packs to get, prayers to use a voice for): a square [ChosenRing] at the start (one of several that can all be on, as the collections of an ayah), the name and a line under it.
 * The whole row is the target and a screen reader hears a checkbox that is ticked or not. A row that cannot be picked ([onToggle] null: it is here already or on its way) keeps the place of the ring
 * and says where it stands in its line, in the quieter ink, so the rows that can be picked are the ones that stand out. The page puts a hairline between the rows.
 */
@Composable
fun PickRow(title: String, line: String, picked: Boolean, modifier: Modifier = Modifier, onToggle: (() -> Unit)? = null) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val base = modifier.fillMaxWidth().heightIn(min = 64.dp)
    Row(
        modifier = (if (onToggle != null) base.toggleable(value = picked, role = Role.Checkbox, onValueChange = { onToggle() }) else base).padding(vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        if (onToggle != null) ChosenRing(picked, shape = ChosenRingSquare) else Spacer(Modifier.size(ChosenRingSize))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            NameText(title, typography.body.copy(fontWeight = FontWeight.SemiBold), color = if (onToggle != null) colors.text else colors.textSecondary)
            NameText(line, typography.caption, color = colors.textSecondary, noWidow = true)
        }
    }
}
