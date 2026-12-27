package com.example.quran.core.audio

import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata

/** The ayat [ayahs] of one surah, one part of a [PlaySpan]. The part knows the name and size of its surah, so the player can go on to it without asking anyone. */
data class SpanPart(val surah: Int, val ayahs: IntRange, val surahName: String, val surahAyahCount: Int)

/**
 * A run of ayat that may cross surahs, a page or a juz (feature A8), as the parts the player plays one after the other: each part is a surah
 * and the ayat of it that belong to the run. [title] names it for the player, like "Page 12" or "Juz 3". Why parts and not one queue: Project_Manag/Docs/Decisions/play_Spans.md.
 */
data class PlaySpan(val title: String, val parts: List<SpanPart>) {
    init {
        require(parts.isNotEmpty()) { "A span of ayat needs at least one part ($title)" }
        parts.zipWithNext().forEach { (before, after) ->
            require(after.surah == before.surah + 1 && after.ayahs.first == 1) { "The parts of $title must follow each other, but ${after.surah}:${after.ayahs.first} comes after ${before.surah}:${before.ayahs.last}" }
        }
    }

    /** How many ayat the whole span holds. */
    val ayahCount: Int get() = parts.sumOf { it.ayahs.count() }
}

/** The span of the page of the Madinah Mushaf that holds [ref], from the first ayah that begins on the page to the last one before the next page begins. */
fun QuranMetadata.pageSpanOf(ref: AyahRef): PlaySpan = pageSpan(pageOf(ref))

/** The span of page [page] (1..604). */
fun QuranMetadata.pageSpan(page: Int): PlaySpan = spanBetween(SharedPagesText.page(page), pageStarts, page)

/** The span of the juz that holds [ref]. */
fun QuranMetadata.juzSpanOf(ref: AyahRef): PlaySpan = juzSpan(juzOf(ref))

/** The span of juz [juz] (1..30). */
fun QuranMetadata.juzSpan(juz: Int): PlaySpan = spanBetween(SharedPlacesText.juzNumber(juz), juzStarts, juz)

// The place numbered [number] begins at starts[number - 1] and goes on to the ayah before the next place begins, or to the end of the Quran for the last one.
private fun QuranMetadata.spanBetween(title: String, starts: List<AyahRef>, number: Int): PlaySpan {
    require(number in 1..starts.size) { "$title does not exist, there are ${starts.size}" }
    val first = starts[number - 1]
    val last = if (number == starts.size) lastAyah else checkNotNull(ayahBefore(starts[number])) { "Nothing comes before ${starts[number]}, so $title cannot end there" }
    return spanOf(title, first, last)
}

/** The span called [title] from the ayah [first] to the ayah [last], cut into one part per surah it touches. Any run of ayat can be played this way: a hizb quarter, a ruku, a manzil. */
fun QuranMetadata.spanOf(title: String, first: AyahRef, last: AyahRef): PlaySpan {
    require(first <= last) { "$title cannot begin at $first and end at $last" }
    return PlaySpan(title, (first.surah..last.surah).map { inSurah ->
        val info = surah(inSurah)
        SpanPart(inSurah, (if (inSurah == first.surah) first.ayah else 1)..(if (inSurah == last.surah) last.ayah else info.ayahCount), info.transliteratedName, info.ayahCount)
    })
}
