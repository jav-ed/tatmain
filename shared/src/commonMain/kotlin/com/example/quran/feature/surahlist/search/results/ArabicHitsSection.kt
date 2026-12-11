package com.example.quran.feature.surahlist.search.results

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.Passages
import com.example.quran.core.model.QuranMetadata
import com.example.quran.feature.surahlist.search.match.ArabicHit
import com.example.quran.feature.surahlist.search.match.ArabicResults
import com.example.quran.feature.surahlist.search.match.arabicHighlight

private const val MATCH_FILL_ALPHA = 0.30f

/** What an Arabic search found and what the rows need to show it: the text as the reader sees it, and the translation to put under it when one is chosen. */
class ArabicSearchFound(val results: ArabicResults, val words: List<String>, val shown: Passages, val translation: Passages?)

/**
 * The ayat that hold the Arabic words typed (feature N4): how many there are, then each one with its reference, its Arabic text exactly as
 * imported with the words marked, and the chosen translation under it. A tap opens the reader on that ayah.
 */
fun LazyListScope.arabicHits(found: ArabicSearchFound, metadata: QuranMetadata, onOpen: (surah: Int, ayah: Int) -> Unit) {
    val results = found.results
    if (results.total == 0) return
    item(key = "arabic-count") {
        val shown = results.hits.size
        val note = if (results.total > shown) "Showing the first $shown of ${results.total} ayat. Add a word to narrow it down." else "${results.total} ayat in the Arabic text"
        QuranText(note, QuranTheme.typography.caption, Modifier.fillMaxWidth().padding(horizontal = Spacing.pageSide, vertical = Spacing.s).padding(top = Spacing.s), color = QuranTheme.colors.textSecondary)
    }
    val complete = results.total == results.hits.size
    for ((surah, hits) in results.hits.groupBy { it.ref.surah }) {
        item(key = "arabic-surah:$surah") { SurahHeading(metadata.surah(surah).transliteratedName, count = hits.size.takeIf { complete }) }
        items(hits, key = { "arabic:${it.ref.surah}:${it.ref.ayah}" }) { hit -> ArabicHitRow(found, hit, onClick = { onOpen(hit.ref.surah, hit.ref.ayah) }) }
    }
}

@Composable
private fun ArabicHitRow(found: ArabicSearchFound, hit: ArabicHit, onClick: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val arabic = found.shown.ayah(hit.ref)
    val marked = remember(hit, found.words) {
        buildAnnotatedString {
            append(arabic)
            for (range in arabicHighlight(arabic, hit.form, found.words)) {
                addStyle(SpanStyle(background = colors.ornament.copy(alpha = MATCH_FILL_ALPHA)), range.first, range.last + 1)
            }
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = Spacing.pageSide, vertical = Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        QuranText("${hit.ref.surah}:${hit.ref.ayah}", typography.caption, color = colors.ornamentText)
        // A result is a line to recognise an ayah by, so the Arabic is smaller than in the reader (which follows the size the reader chose).
        QuranText(text = marked, style = typography.arabicMadani.copy(fontSize = 24.sp, lineHeight = 44.sp), modifier = Modifier.fillMaxWidth())
        found.translation?.let { QuranText(it.ayah(hit.ref), typography.caption, color = colors.textSecondary) }
    }
}
