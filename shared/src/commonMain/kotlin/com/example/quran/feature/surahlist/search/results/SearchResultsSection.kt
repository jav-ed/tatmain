package com.example.quran.feature.surahlist.search.results

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.components.rows.places.PlaceRow
import com.example.quran.core.design.components.text.MistakeNotice
import com.example.quran.core.design.components.text.QuranText
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import com.example.quran.core.design.components.loading.QuranTextComing
import com.example.quran.core.design.components.rows.places.SurahRow
import com.example.quran.core.language.words.SurahsListText
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.search.translation.TranslationHit
import com.example.quran.core.search.translation.TranslationResults
import com.example.quran.feature.surahlist.search.match.JumpTarget
import com.example.quran.feature.surahlist.search.match.SearchSource
import com.example.quran.feature.surahlist.search.match.isTranslationQuery
import com.example.quran.core.search.translation.ExplanationHit

/** How many ayat of a text search are listed. The count of all of them is told, and one more word narrows it down. */
const val SEARCH_RESULT_LIMIT = 50

/**
 * Everything the home list shows while something is typed: the places it can mean, then the ayat of the installed
 * translation that contain the words, then the ayat where only an explanation of the translators does, then one line saying what is missing when nothing was found. The places come from the tables and open without the text; while the text is on
 * its way ([textComing]) a search for words says so instead of looking.
 */
fun LazyListScope.typedResults(
    typed: String,
    targets: List<JumpTarget>,
    source: SearchSource,
    found: TranslationResults?,
    /** Arabic results (feature N4) can coexist with translation results for an Arabic-script keyboard. */
    arabicFound: ArabicSearchFound?,
    arabicPending: Boolean,
    metadata: QuranMetadata,
    textComing: Boolean,
    onOpenTranslation: (TranslationHit) -> Unit,
    onOpenExplanation: (ExplanationHit) -> Unit,
    onOpen: (surah: Int, ayah: Int) -> Unit,
) {
    items(targets, key = { "place:${it.unit?.kind}:${it.unit?.number}:${it.surah.number}:${it.ayah}" }) { target ->
        val unit = target.unit
        if (unit == null) {
            SurahRow(
                surah = target.surah,
                onClick = { onOpen(target.surah.number, target.ayah) },
                detail = if (target.ayahSpecified) SurahsListText.ayahOf(target.surah.englishName, target.ayah, target.surah.ayahCount) else target.surah.englishName,
            )
        } else {
            // A page or a juz is shown as the browse lists show it: where it begins.
            PlaceRow(
                badge = unit.kind.badge(unit.number - 1),
                title = unit.kind.title(unit.number - 1),
                detail = unit.kind.detail(metadata, unit.number - 1),
                arabicName = target.surah.arabicName,
                onClick = { onOpen(target.surah.number, target.ayah) },
            )
        }
    }
    if (textComing && isTranslationQuery(typed)) {
        item(key = "coming") { QuranTextComing() }
        return
    }
    if (arabicPending) {
        item(key = "arabic-loading") { Note(SurahsListText.searchingArabic, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        return
    }
    if (arabicFound != null) arabicHits(arabicFound, metadata, onOpen)
    if (found != null && found.total > 0) translationHits(typed, source, found, metadata, onOpenTranslation)
    if (found != null && found.explainedTotal > 0) explanationHits(found, metadata, namesSource = (source as? SearchSource.Ready)?.choices?.size != 1, onOpenExplanation)
    // The wait is one quiet line, also while Arabic hits are already listed.
    if (isTranslationQuery(typed) && source is SearchSource.Ready && found == null) {
        item(key = "loading") { Note(SurahsListText.searchingTranslations, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
    } else if (targets.isEmpty() && (found == null || found.total + found.explainedTotal == 0) && (arabicFound == null || arabicFound.results.total == 0)) {
        item(key = "nothing") { NothingFound(typed, nothingFoundAdvice(typed, source, arabic = arabicFound != null)) }
    }
}

// The translation results by surah, each under its heading. With one translation installed it is named once, in the count line, and a result is only its number; with several each says which it is from.
private fun LazyListScope.translationHits(typed: String, source: SearchSource, found: TranslationResults, metadata: QuranMetadata, onOpen: (TranslationHit) -> Unit) {
    val complete = found.total == found.hits.size
    val single = (source as? SearchSource.Ready)?.choices?.size == 1
    item(key = "found-count") {
        val shown = found.hits.size
        val name = found.hits.first().source.name
        val note = when {
            single && complete -> SurahsListText.inOne(found.total, name)
            single -> SurahsListText.firstInOne(shown, found.total, name)
            complete -> SurahsListText.inSeveral(found.total)
            else -> SurahsListText.firstInSeveral(shown, found.total)
        }
        Note(note, Modifier.padding(top = Spacing.m))
    }
    for ((surah, hits) in found.hits.groupBy { it.ref.surah }) {
        item(key = "surah:$surah") { SurahHeading(metadata.surah(surah).transliteratedName, count = hits.size.takeIf { complete }) }
        items(hits, key = { "hit:${it.source.id}:${it.ref.surah}:${it.ref.ayah}" }) { hit -> SearchHitRow(hit, namesSource = !single, onClick = { onOpen(hit) }) }
    }
}

// What to try when there is nothing to list, including why the text could not be searched.
private fun nothingFoundAdvice(typed: String, source: SearchSource, arabic: Boolean): String = when {
    arabic && source is SearchSource.NoneInstalled -> SurahsListText.tryFewer
    !isTranslationQuery(typed) -> SurahsListText.tryNumber
    source is SearchSource.NoneInstalled -> SurahsListText.tryInstall
    else -> SurahsListText.tryPlace
}

// Said as the page says a thing: what was looked for, in the voice of the app, and under it what to try.
@Composable
private fun NothingFound(typed: String, advice: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.pageSide, vertical = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        QuranText(SurahsListText.nothingFor(typed), QuranTheme.typography.entry, Modifier.semantics { heading() })
        QuranText(advice, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
    }
}

@Composable
internal fun Note(text: String, modifier: Modifier = Modifier) {
    QuranText(text, QuranTheme.typography.caption, modifier.fillMaxWidth().padding(horizontal = Spacing.pageSide, vertical = Spacing.s), color = QuranTheme.colors.textSecondary)
}

/** One found ayah: its number (and its translation's name where several are searched), then the translation with the typed words marked. */
@Composable
private fun SearchHitRow(hit: TranslationHit, namesSource: Boolean, onClick: () -> Unit) {
    val typography = QuranTheme.typography
    val place = "${hit.ref.surah}:${hit.ref.ayah}"
    val reference = if (namesSource) "$place · ${hit.source.name}" else place
    SearchResultRow(reference, onClick) {
        hit.mistake?.let { MistakeNotice(it, link = null) }
        MatchedText(hit.text, hit.ranges, typography.translation.copy(textDirection = TextDirection.Content))
    }
}
