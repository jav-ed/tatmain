package com.example.quran.feature.dua

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * A row of a list of duas: the name in the serif voice (it never ends a line with one word alone), under it the line that says what the dua is ([DuaLine]), and the gold chevron that says "open". [topic] names the dua's topic in gold before that
 * line, for a list that mixes topics (the search of the first page); inside a topic it is left out. The row is one target for a screen reader: the name and the line, merged.
 */
@Composable
internal fun DuaRow(title: String, line: String, onClick: () -> Unit, modifier: Modifier = Modifier, topic: String? = null) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Row(
        modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).semantics(mergeDescendants = true) {}.padding(vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            NoWidowText(title, typography.entry)
            DuaLine(line, typography.caption, topic = topic)
        }
        LucideIcon(LucideIcons.ChevronRight, colors.ornament, size = 24.dp)
    }
}
