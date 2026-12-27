package com.example.quran.feature.reader.list

import com.example.quran.core.design.components.cards.PageCard
import com.example.quran.core.design.components.HEADER_NUMBER_SIZE
import com.example.quran.core.design.components.SurahHeaderNumber
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.ReaderPageText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.SurahInfo

/**
 * The card that opens a surah: the plain card of the app (the one of Continue reading on the main menu) with the surah name in Arabic, its transliteration and translation in the
 * serif, and where it was revealed and how long it is underneath. The names are the metadata source's own words. The Bismillah is drawn under the card only when the script has it apart from the
 * first ayah ([bismillah], the imported Tanzil ayah at 1:1, see R18); where the text has it, it is already the beginning of the first ayah (Docs/Descr/Features/Reading_Views/the_Reader.md).
 * A tap on the card opens the facts of the surah (S13).
 */
@Composable
fun SurahHeader(surah: SurahInfo, onOpenFacts: () -> Unit, modifier: Modifier = Modifier, bismillah: String? = null) {
    Column(modifier.fillMaxWidth().padding(horizontal = Spacing.l).padding(top = Spacing.xs, bottom = Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        Box(Modifier.fillMaxWidth()) {
            Box(Modifier.padding(top = HEADER_NUMBER_SIZE / 2)) { SurahCard(surah, onOpenFacts) }
            SurahHeaderNumber(surah.number, Modifier.align(Alignment.TopCenter))
        }
        if (bismillah != null) QuranText(bismillah, QuranTheme.typography.bismillah, modifier = Modifier.fillMaxWidth(), color = QuranTheme.colors.ornament, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SurahCard(surah: SurahInfo, onOpenFacts: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    PageCard(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = ReaderPageText.facts, onClick = onOpenFacts),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.l),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            // The Arabic name keeps the generous line of the Arabic face, so no mark above or below a letter is cut.
            QuranText(surah.arabicName, typography.surahTitle, textAlign = TextAlign.Center)
            QuranText("${surah.transliteratedName} · ${surah.englishName}", typography.entry, textAlign = TextAlign.Center)
            QuranText(
                text = surah.revelationPlace.placeName + " · " + SharedPlacesText.ayatCount(surah.ayahCount),
                style = typography.caption,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            QuranText(ReaderPageText.factsMore, typography.caption, color = colors.ornamentText, textAlign = TextAlign.Center, modifier = Modifier.padding(top = Spacing.xs))
        }
    }
}
