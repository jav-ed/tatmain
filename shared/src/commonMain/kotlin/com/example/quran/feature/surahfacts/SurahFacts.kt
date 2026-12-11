package com.example.quran.feature.surahfacts

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.Quran
import com.example.quran.core.model.Sajdah
import com.example.quran.core.model.SurahInfo

/**
 * What is known about one surah at a glance (feature S13). The place, order, rukus, juz, pages and prostrations are the
 * metadata source's own statements. The words are counted from the imported Arabic text, beside it and never in its place.
 */
data class SurahFacts(
    val surah: SurahInfo,
    val wordCount: Int,
    val firstJuz: Int,
    val lastJuz: Int,
    val firstPage: Int,
    val lastPage: Int,
    val prostrations: List<Sajdah>,
) {
    companion object {
        fun of(quran: Quran, number: Int): SurahFacts {
            val metadata = quran.metadata
            val surah = metadata.surah(number)
            val first = AyahRef(number, 1)
            val last = AyahRef(number, surah.ayahCount)
            return SurahFacts(
                surah = surah,
                wordCount = wordsInSurah(quran.arabic, number),
                firstJuz = metadata.juzOf(first),
                lastJuz = metadata.juzOf(last),
                firstPage = metadata.pageOf(first),
                lastPage = metadata.pageOf(last),
                prostrations = metadata.sajdahs.filter { it.start.surah == number },
            )
        }
    }
}
