package com.example.quran.feature.surahlist.search.results

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.components.rows.places.PlaceRow
import com.example.quran.core.design.components.rows.places.RowDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.loading.LoadingBanner
import com.example.quran.core.design.components.loading.QuranTextComing
import com.example.quran.core.design.components.rows.places.SurahRow
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.search.translation.TranslationHit
import com.example.quran.core.search.translation.TranslationResults
import com.example.quran.feature.surahlist.search.match.JumpTarget
import com.example.quran.feature.surahlist.search.match.SearchSource
import com.example.quran.feature.surahlist.search.match.isTranslationQuery

/** How many ayat of a text search are listed. The count of all of them is told, and one more word narrows it down. */
const val SEARCH_RESULT_LIMIT = 50

private const val MATCH_FILL_ALPHA = 0.30f

/**
 * Everything the home list shows while something is typed: the places it can mean, then the ayat of the installed
 * translation that contain the words, then one line saying what is missing when nothing was found. The places come from the tables and open without the text; while the text is on
 * its way ([textComing]) a search for words says so instead of looking.
 */
fun LazyListScope.typedResults(
    typed: String,
    targets: List<JumpTarget>,
    source: SearchSource,
    found: TranslationResults?,
    /** Arabic results (feature N4) can coexist with translation results for an Arabic-script keyboard. */
    arabicFound: ArabicSearchFound?,
    metadata: QuranMetadata,
    textComing: Boolean,
    onOpenTranslation: (TranslationHit) -> Unit,
    onOpen: (surah: Int, ayah: Int) -> Unit,
) {
    items(targets, key = { "place:${it.unit?.kind}:${it.unit?.number}:${it.surah.number}:${it.ayah}" }) { target ->
        val unit = target.unit
        if (unit == null) {
            SurahRow(
                surah = target.surah,
                onClick = { onOpen(target.surah.number, target.ayah) },
                detail = "${target.surah.englishName}\nAyah ${target.ayah} of ${target.surah.ayahCount}",
                note = null,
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
        RowDivider()
    }
    if (textComing && isTranslationQuery(typed)) {
        item(key = "coming") { QuranTextComing() }
        return
    }
    if (arabicFound != null) arabicHits(arabicFound, metadata, onOpen)
    if (found != null && found.total > 0) {
        item(key = "found-count") {
            val shown = found.hits.size
            val note = if (found.total > shown) "Showing the first $shown of ${found.total} matches. Add a word to narrow it down." else "${found.total} matches in installed translations"
            Note(note, Modifier.padding(top = Spacing.m))
        }
        items(found.hits, key = { "hit:${it.source.id}:${it.ref.surah}:${it.ref.ayah}" }) { hit ->
            SearchHitRow(hit, metadata.surah(hit.ref.surah).transliteratedName, onClick = { onOpenTranslation(hit) })
            RowDivider()
        }
    }
    // Existing loading treatment also covers a translation query while Arabic hits are already available.
    if (isTranslationQuery(typed) && source is SearchSource.Ready && found == null) {
        item(key = "loading") { LoadingBanner("Looking in installed translations", Modifier.padding(horizontal = Spacing.pageSide, vertical = Spacing.l)) }
    } else if (targets.isEmpty() && (found == null || found.total == 0) && (arabicFound == null || arabicFound.results.total == 0)) {
        item(key = "nothing") { Note(nothingFoundText(typed, source, arabic = arabicFound != null)) }
    }
}

// What to tell the reader when there is nothing to list, including why the text could not be searched.
private fun nothingFoundText(typed: String, source: SearchSource, arabic: Boolean): String = when {
    arabic && source is SearchSource.NoneInstalled -> "Nothing found in the Arabic text. Try fewer letters or another word."
    !isTranslationQuery(typed) -> "Nothing found. Try a surah number, a place like 2:34, a page like p50 or a juz like j5."
    source is SearchSource.NoneInstalled -> "Nothing found. Install a translation in Downloads to search its words."
    else -> "Nothing found. Try another word, or a place like 2:34."
}

@Composable
private fun Note(text: String, modifier: Modifier = Modifier) {
    QuranText(text, QuranTheme.typography.caption, modifier.fillMaxWidth().padding(horizontal = Spacing.pageSide, vertical = Spacing.s), color = QuranTheme.colors.textSecondary)
}

/** One found ayah: where it is, then its translation with the typed words marked. */
@Composable
private fun SearchHitRow(hit: TranslationHit, surahName: String, onClick: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val marked = remember(hit, colors.ornament) {
        buildAnnotatedString {
            append(hit.text)
            for (range in hit.ranges) {
                addStyle(SpanStyle(background = colors.ornament.copy(alpha = MATCH_FILL_ALPHA), fontWeight = FontWeight.SemiBold), range.first, range.last + 1)
            }
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = Spacing.pageSide, vertical = Spacing.m),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Spacing.xs),
    ) {
        val sourceName = listOf(hit.source.language, hit.source.name, hit.source.translator).distinct().joinToString(" · ")
        QuranText("$surahName ${hit.ref.surah}:${hit.ref.ayah} · $sourceName", typography.caption, color = colors.ornamentText)
        QuranText(text = marked, style = typography.translation.copy(textDirection = TextDirection.Content))
    }
}
