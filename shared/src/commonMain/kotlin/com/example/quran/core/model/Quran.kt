package com.example.quran.core.model

import com.example.quran.core.model.text.ArabicScript
import com.example.quran.core.model.text.Passages

/**
 * The Madani and Indo-Pak editions are read exactly as imported. [arabicSearch] is used only for matching.
 * Check both editions and the search index against the same surah and ayah counts before the reader opens.
 */
class Quran(val metadata: QuranMetadata, val arabic: Passages, val arabicSearch: Passages, val arabicIndoPakSigns: Passages) {
    init {
        for (surah in metadata.surahs) {
            for ((name, text) in listOf("text" to arabic, "search text" to arabicSearch, "Indo-Pak text with signs" to arabicIndoPakSigns)) {
                val textCount = text.surah(surah.number).size
                require(textCount == surah.ayahCount) {
                    "Surah ${surah.number}: the metadata says ${surah.ayahCount} ayat but the $name has $textCount"
                }
            }
        }
    }

    /** The Arabic text in [script], the one a reader reads. The Madani text stays the reference for everything that is not reading (word counts, the brand name, the search). */
    fun arabicIn(script: ArabicScript): Passages = when (script) {
        ArabicScript.Madani -> arabic
        ArabicScript.IndoPakSigns -> arabicIndoPakSigns
    }

    // Use the complete imported Tanzil ayah. The Indo-Pak edition includes its own number and needs its paired font.
    val bismillah: String = arabic.ayah(AyahRef(1, 1))

    /** Keep the existing rules for surahs that already contain the Bismillah or have no separate opening. */
    fun cardBismillah(script: ArabicScript, surah: Int): String? =
        if (script.bismillahInFirstAyah || surah == 1 || surah == 9) null else bismillah
}
