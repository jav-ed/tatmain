package com.example.quran.feature.surahlist.search.match

import com.example.quran.core.model.text.Passages
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.search.translation.translationSearchWords

/** Installed search sources and, independently, the currently displayed translation for Arabic result previews. */
sealed interface SearchSource {
    /** No verified translation is installed. Choosing a reader translation is not required for search. */
    data object NoneInstalled : SearchSource

    data class Ready(val choices: List<TranslationChoice>, val selected: Passages?) : SearchSource
}

private const val MIN_QUERY_LETTERS = 3

/**
 * True when what was typed is something to look for in the text: it holds a letter, and at least three characters
 * once the spaces are left out. Shorter or number-only input is for the quick jump (2, 2:34), and so is a page or a
 * juz by prefix (p50, j5). A search for a single letter would only list half of the Quran.
 */
fun isTextQuery(query: String): Boolean {
    val compact = translationSearchWords(query).joinToString("")
    return compact.length >= MIN_QUERY_LETTERS && compact.any { it.isLetter() } && parseUnitRequest(query) == null
}

/** Arabic-script keyboards include Urdu, so the same query can search both the Arabic index and translations. */
fun isTranslationQuery(query: String): Boolean = isTextQuery(query) || isArabicQuery(query)

/** The ranges sorted, with the ones that overlap or touch joined into one. */
fun joinRanges(ranges: List<IntRange>): List<IntRange> {
    val joined = ArrayList<IntRange>()
    for (range in ranges.sortedBy { it.first }) {
        val last = joined.lastOrNull()
        if (last != null && range.first <= last.last + 1) joined[joined.lastIndex] = last.first..maxOf(last.last, range.last) else joined.add(range)
    }
    return joined
}
