package com.example.quran.feature.menu

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Arrangement
import com.example.quran.core.design.components.cards.PageCardBlock
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.text.FitText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.PageNames

/**
 * The Quran's place on top of the main menu, one plain card of two parts: the way back to where the reader stopped, and joined to it the row that opens the whole Quran. The line between the two is
 * the progress through the surah, in gold. The block itself, with its line and its row, is [PageCardBlock], which the Go to page of the player sheet shares; what is the menu's own is the part
 * about the reading place below.
 */
@Composable
internal fun ReadingBlock(reading: ReadingPlace, quranLine: String, onOpenQuran: () -> Unit, modifier: Modifier = Modifier, title: String = PageNames.ALL_SURAHS) {
    PageCardBlock(reading.progress, title, quranLine, onOpenQuran, modifier) { ContinueReading(reading) }
}

// The name of the surah in Arabic at the end of its line, as the Arabic reads, under it the name in our letters and the line that says where, and the arrow that says "go on".
@Composable
private fun ContinueReading(reading: ReadingPlace) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = reading.onOpen).semantics(mergeDescendants = true) {}.padding(top = Spacing.s, bottom = Spacing.l)) {
        // The Arabic name is a label of the surah list, shown in the reader's Arabic face. It keeps the generous line of Arabic so no mark is cut.
        FitText(reading.arabicName, typography.arabicTitle.copy(fontSize = 40.sp, lineHeight = 60.sp), Modifier.fillMaxWidth(), textAlign = TextAlign.End)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
            Column(Modifier.weight(1f)) {
                FitText(reading.name, typography.entry)
                QuranText(reading.line, typography.label, color = colors.textSecondary, modifier = Modifier.padding(top = Spacing.xs))
            }
            LucideIcon(LucideIcons.ArrowRight, colors.text, size = 24.dp)
        }
    }
}
