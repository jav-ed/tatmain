package com.example.quran.feature.surahlist.search.match

import com.example.quran.core.model.text.ArabicFold
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.text.Passages
import com.example.quran.core.model.SURAH_COUNT
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** One ayah that holds every typed word. [form] is the folded text the words were found in, [ref] says where it stands. */
class ArabicHit(val ref: AyahRef, val form: String)

/** The ayat found, in the order of the Quran. [hits] holds at most the limit asked for, [total] counts all of them. */
class ArabicResults(val total: Int, val hits: List<ArabicHit>)

// Two letters are enough for an Arabic word (min, kul), where a translation search needs three characters. The count tells how many there are.
private const val MIN_ARABIC_LETTERS = 2

/**
 * True when what was typed is Arabic to look for: it holds a letter of the Arabic script, and at least two letters once the marks and
 * the spaces are left out. Typed in any keyboard of the Arabic script, with or without the vowel marks.
 */
fun isArabicQuery(query: String): Boolean =
    query.any(ArabicFold::isArabicLetter) && ArabicFold.fold(query).count { it != ' ' } >= MIN_ARABIC_LETTERS

/** The typed words as the search compares them: folded, split at spaces. */
fun arabicSearchWords(query: String): List<String> = ArabicFold.fold(query).split(' ').filter { it.isNotEmpty() }

/**
 * Looks for the ayat that contain every typed word anywhere inside a word (so a word with its prefixes is found too: wa, al, bi, li).
 * [searchText] is the folded clean script ([com.example.quran.core.model.Quran.arabicSearch]). It only reads, nothing is changed, and what
 * a result shows is the Arabic text as imported. Counting continues past [limit] so the reader can be told how many there are in all.
 */
fun searchArabic(searchText: Passages, query: String, limit: Int): ArabicResults =
    searchArabic(searchText, query, limit) {}

/** A keyboard edit cancels the last scan. CPU loops need an explicit cancellation point even on a worker. */
internal suspend fun searchArabicAsync(searchText: Passages, query: String, limit: Int): ArabicResults =
    withContext(Dispatchers.Default) { searchArabic(searchText, query, limit) { ensureActive() } }

private inline fun searchArabic(searchText: Passages, query: String, limit: Int, checkActive: () -> Unit): ArabicResults {
    val words = arabicSearchWords(query)
    require(words.isNotEmpty()) { "A search needs at least one word" }
    var total = 0
    val hits = ArrayList<ArabicHit>()
    for (surah in 1..SURAH_COUNT) {
        checkActive()
        searchText.surah(surah).forEachIndexed { index, form ->
            if (words.all { form.contains(it) }) {
                total++
                if (hits.size < limit) hits.add(ArabicHit(AyahRef(surah, index + 1), form))
            }
        }
    }
    return ArabicResults(total, hits)
}
