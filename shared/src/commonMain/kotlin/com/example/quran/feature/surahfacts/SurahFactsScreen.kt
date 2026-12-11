package com.example.quran.feature.surahfacts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.Quran

private const val SOURCE_NOTE =
    "The place, the order, the rukus, the juz, the pages and the prostrations are as the metadata source states them. " +
        "The words are counted from the Arabic text, one word between two spaces. The Bismillah in front of the first ayah is not counted, " +
        "except in Al-Faatiha, where it is the first ayah."

/**
 * What is known about one surah at a glance (feature S13): the surah's name, its counts (ayat, words, rukus) as large figures, then where and when it was revealed, where it lies in the juz and the
 * Mushaf, and where a prostration is made, and last where the numbers come from. The page opens from the surah header in the reader and from a long press on a surah of the list.
 */
@Composable
fun SurahFactsScreen(quran: Quran, surah: Int, onBack: () -> Unit) {
    val facts = remember(quran, surah) { SurahFacts.of(quran, surah) }
    val sheet = remember(facts) { facts.sheet() }
    val typography = QuranTheme.typography
    PageScaffold(title = facts.surah.transliteratedName, onBack = onBack) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            QuranText(facts.surah.arabicName, typography.arabicTitle, textAlign = TextAlign.Center)
            QuranText(facts.surah.englishName, typography.body, color = QuranTheme.colors.textSecondary, textAlign = TextAlign.Center)
        }
        // The groups and the hairlines between them are one list with no gap of the page's own; each group has its own air.
        Column {
            HairlineDivider()
            CountsRow(sheet.counts)
            HairlineDivider()
            sheet.pairs.forEach { pair ->
                PairRow(pair)
                HairlineDivider()
            }
            FactCell(sheet.prostration, Modifier.padding(vertical = Spacing.l))
        }
        // No word alone on the last line and no break after the hyphen of "Al-Faatiha": NameText with noWidow does both.
        PageSection("Where this comes from") { NameText(SOURCE_NOTE, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary, noWidow = true) }
    }
}
