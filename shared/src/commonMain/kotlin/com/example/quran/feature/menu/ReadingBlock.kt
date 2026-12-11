package com.example.quran.feature.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.cards.DeepCardBlock
import com.example.quran.core.design.components.cards.DeepCardSurface
import com.example.quran.core.design.components.text.FitText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.PageNames

/**
 * The Quran's place on top of the main menu, one block of two parts: the deep card that takes the reader back to where they stopped, and joined to it the row that opens
 * the whole Quran. The line between the two is the progress through the surah, in gold. It is the only boxed thing on the page and the only deep color, so it is what the
 * eye meets first, and nothing else is ever added to it. The block itself, with its seam and its row, is [DeepCardBlock], which the Go to page of the player sheet shares;
 * what is the menu's own is the deep card of the reading place below.
 */
@Composable
internal fun ReadingBlock(reading: ReadingPlace, quranLine: String, onOpenQuran: () -> Unit, modifier: Modifier = Modifier, title: String = PageNames.ALL_SURAHS) {
    DeepCardBlock(reading.progress, title, quranLine, onOpenQuran, modifier) { DeepCard(reading) }
}

// The deep card: the name of the surah on the shared deep surface, the round gold mark that says "go on" at its top corner, and under them the line that says where. The mark is in the corner and
// not beside the line so the line has the whole width of the card: in the narrow panel of the home it would wrap, with the mark beside it.
@Composable
private fun DeepCard(reading: ReadingPlace) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    DeepCardSurface(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = reading.onOpen)
            .semantics(mergeDescendants = true) {},
    ) {
        Column(Modifier.fillMaxWidth().padding(start = Spacing.xl, end = Spacing.xl, top = Spacing.s, bottom = Spacing.l + Spacing.xs)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    // The Arabic name is a label of the surah list, shown in the reader's Arabic face. It keeps the generous line of Arabic so no mark is cut.
                    FitText(reading.arabicName, typography.arabicTitle.copy(fontSize = 40.sp, lineHeight = 60.sp), color = colors.onHero)
                    FitText(reading.name, typography.entry, color = colors.onHero)
                }
                // The thin gold frame of the card is 8 dp inside its edge: the mark stands as far below its line as it stands from the line on its end side, about 15 dp.
                Box(Modifier.padding(top = Spacing.l).size(48.dp).clip(CircleShape).background(colors.heroOrnament), contentAlignment = Alignment.Center) {
                    LucideIcon(LucideIcons.ArrowRight, colors.heroDeep, size = 24.dp)
                }
            }
            QuranText(reading.line, typography.caption, color = colors.heroQuiet, modifier = Modifier.padding(top = Spacing.xs))
        }
    }
}
