package com.example.quran.feature.surahsheet

import com.example.quran.core.language.words.SurahsListText
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.RevelationPlace
import com.example.quran.core.model.SurahInfo

/** A row of the sheet that goes straight to a surah. [surah] is null where there is none ahead, and [line] then says so. */
data class SurahChoice(val title: String, val surah: SurahInfo?, val line: String)

/**
 * The rows of the sheet seen from the surah [current] (feature A18): the next surah with the place it was revealed in, and the next one of the other place, so the two never name the same
 * surah. The order is the order of the Quran, and after the last of a place the row says so instead of going round to the start. At the last surah there is one row.
 */
fun surahChoices(metadata: QuranMetadata, current: Int): List<SurahChoice> {
    val next = metadata.surahs.getOrNull(current) ?: return listOf(SurahChoice(NEXT, null, SurahsListText.isLast))
    val other = if (next.revelationPlace == RevelationPlace.Meccan) RevelationPlace.Medinan else RevelationPlace.Meccan
    val ahead = metadata.nextRevealedAt(other, current)
    val last = metadata.surahs.last { it.revelationPlace == other }
    return listOf(
        SurahChoice(NEXT, next, "${next.number}. ${next.transliteratedName} · ${next.revelationPlace.placeName}"),
        SurahChoice(SurahsListText.nextFrom(other.placeName), ahead, ahead?.let { "${it.number}. ${it.transliteratedName}" } ?: SurahsListText.noneAfter(last.number)),
    )
}

private val NEXT: String get() = SurahsListText.next
