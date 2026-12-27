package com.example.quran.feature.surahlist.search.results

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.language.words.SurahsListText
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.search.translation.ExplanationHit
import com.example.quran.core.search.translation.TranslationResults

/**
 * The ayat where only an explanation of the translators holds the typed words (owner, 2026-12-23). They stand after every match in a translation, under a line of their own, and each says that it is an
 * explanation, so its words are never taken for the words of the ayah.
 */
internal fun LazyListScope.explanationHits(found: TranslationResults, metadata: QuranMetadata, namesSource: Boolean, onOpen: (ExplanationHit) -> Unit) {
    item(key = "explained-count") {
        val ayat = SharedPlacesText.ayatCount(found.explainedTotal)
        val note = SurahsListText.inExplanations(ayat)
        Note(if (found.explained.size < found.explainedTotal) SurahsListText.firstOnly(note, found.explained.size) else note, Modifier.padding(top = Spacing.l))
    }
    items(found.explained, key = { "explained:${it.source.id}:${it.place.ref}" }) { hit ->
        val ref = hit.place.ref
        val reference = SurahsListText.explanationAt(metadata.surah(ref.surah).transliteratedName, ref.surah, ref.ayah, hit.place.number)
        SearchResultRow(if (namesSource) "$reference · ${hit.source.name}" else reference, { onOpen(hit) }) {
            MatchWindow(hit.text, hit.ranges, QuranTheme.typography.translation.copy(textDirection = TextDirection.Content))
        }
    }
}
