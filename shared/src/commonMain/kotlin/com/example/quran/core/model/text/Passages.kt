package com.example.quran.core.model.text

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SURAH_COUNT

/**
 * The text of every ayah of one Tanzil file (the Arabic text or one translation), kept exactly as
 * imported: nothing is trimmed, normalized or re-encoded. Rule: Project_Manag/Docs/Decisions/quran_Text_Boundary.md
 *
 * [bySurah] holds one list per surah, in order, and each list holds the ayat of that surah in order.
 */
class Passages(private val bySurah: List<List<String>>) {
    init {
        require(bySurah.size == SURAH_COUNT) { "Text has ${bySurah.size} surahs, expected $SURAH_COUNT" }
    }

    /** The ayat of a surah (surah number 1..114). */
    fun surah(number: Int): List<String> {
        require(number in 1..SURAH_COUNT) { "Surah $number is outside 1..$SURAH_COUNT" }
        return bySurah[number - 1]
    }

    fun ayah(ref: AyahRef): String {
        val ayahs = surah(ref.surah)
        require(ref.ayah <= ayahs.size) { "$ref does not exist: surah ${ref.surah} has ${ayahs.size} ayat" }
        return ayahs[ref.ayah - 1]
    }

    /** The same text with [transform] applied to every ayah, for a view of it that is derived from the imported lines and never replaces them. */
    fun map(transform: (String) -> String): Passages = Passages(bySurah.map { ayahs -> ayahs.map(transform) })

    val ayahCount: Int get() = bySurah.sumOf { it.size }
}
