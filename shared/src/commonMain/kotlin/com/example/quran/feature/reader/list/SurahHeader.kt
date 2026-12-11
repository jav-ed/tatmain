package com.example.quran.feature.reader.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.cards.DeepCardSurface
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.SurahInfo

/**
 * The card that opens a surah: the deep green card of the app (the one of Continue reading on the main menu) with the surah name in Arabic, its transliteration and translation in the
 * serif, and where it was revealed and how long it is underneath. The names are the metadata source's own words. The Bismillah is drawn under the card only when the script has it apart from the
 * first ayah ([bismillah], the text of 1:1 of that script, see R18); where the text has it, it is already the beginning of the first ayah (Docs/Descr/Features/Reading_Views/the_Reader.md).
 * A tap on the card opens the facts of the surah (S13).
 */
@Composable
fun SurahHeader(surah: SurahInfo, onOpenFacts: () -> Unit, modifier: Modifier = Modifier, bismillah: String? = null) {
    Column(modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        SurahCard(surah, onOpenFacts)
        if (bismillah != null) QuranText(bismillah, QuranTheme.typography.arabicTitle, modifier = Modifier.fillMaxWidth(), color = QuranTheme.colors.ornament, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SurahCard(surah: SurahInfo, onOpenFacts: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    DeepCardSurface(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClickLabel = "Facts about this surah", onClick = onOpenFacts),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xl, vertical = Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            // The Arabic name keeps the generous line of the Arabic face, so no mark above or below a letter is cut.
            QuranText(surah.arabicName, typography.arabicTitle.copy(fontSize = 40.sp, lineHeight = 60.sp), color = colors.onHero, textAlign = TextAlign.Center)
            QuranText("${surah.transliteratedName} · ${surah.englishName}", typography.entry, color = colors.onHero, textAlign = TextAlign.Center)
            QuranText(
                text = "${surah.revelationPlace.placeName} · ${surah.ayahCount} ayat",
                style = typography.caption,
                color = colors.heroQuiet,
                textAlign = TextAlign.Center,
            )
            QuranText("Facts about this surah ›", typography.caption, color = colors.heroOrnament, textAlign = TextAlign.Center, modifier = Modifier.padding(top = Spacing.xs))
        }
    }
}
