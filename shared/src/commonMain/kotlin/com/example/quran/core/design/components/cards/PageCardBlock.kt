package com.example.quran.core.design.components.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.quran.QuranMark
import com.example.quran.core.design.theme.QuranTheme

/**
 * The card of a page with the row of the whole Quran joined to it: [card] on top, under it the line that shows how far through the surah the reader or the listener is ([progress], from 0 to 1,
 * in gold), and under that the row that opens the list of all surahs, with its [rowTitle], its [rowLine] and the mark of the Quran. The main menu stands "Continue reading" over it and the
 * Go to page of the player sheet "Show in the reader", so the way to the list is the same in both places. [card] brings its own shape of content and its click.
 */
@Composable
fun PageCardBlock(progress: Float, rowTitle: String, rowLine: String, onRowClick: () -> Unit, modifier: Modifier = Modifier, card: @Composable () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    PageCard(modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            card()
            // The line between the card and the row. A playback position can be a hair past the end, and a fraction outside 0 to 1 stops the layout, so it is held inside.
            Box(Modifier.fillMaxWidth().height(SEAM_HEIGHT).background(colors.divider)) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(SEAM_HEIGHT).background(colors.ornament))
            }
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onRowClick).semantics(mergeDescendants = true) {}.heightIn(min = 70.dp).padding(vertical = Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.l),
            ) {
                Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) { QuranMark() }
                Column(Modifier.weight(1f)) {
                    QuranText(rowTitle, typography.entry)
                    QuranText(rowLine, typography.caption, color = colors.textSecondary)
                }
                LucideIcon(LucideIcons.ChevronRight, colors.textSecondary, size = IconSize.regular)
            }
        }
    }
}

private val SEAM_HEIGHT = 2.dp
