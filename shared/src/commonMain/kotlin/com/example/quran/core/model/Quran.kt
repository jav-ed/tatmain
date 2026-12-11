package com.example.quran.core.model

/**
 * The Quran as the app holds it: its structure ([metadata]), the Arabic text ([arabic], the Madani script) with the same ayat in the two Indo-Pak texts ([arabicIndoPak], [arabicIndoPakSigns], feature R18) and the same ayat as the search looks in them
 * ([arabicSearch], feature N4: Tanzil's clean script, folded by [ArabicFold], never shown to anyone).
 * They come from separate files, so they are checked against each other here: if a surah's number of
 * ayat differs between them, something is wrong with a file and the app must not start.
 */
class Quran(val metadata: QuranMetadata, val arabic: Passages, val arabicSearch: Passages, val arabicIndoPak: Passages, val arabicIndoPakSigns: Passages) {
    init {
        for (surah in metadata.surahs) {
            for ((name, text) in listOf("text" to arabic, "search text" to arabicSearch, "Indo-Pak text" to arabicIndoPak, "Indo-Pak text with signs" to arabicIndoPakSigns)) {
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
        ArabicScript.IndoPak -> arabicIndoPak
        ArabicScript.IndoPakSigns -> arabicIndoPakSigns
    }

    /**
     * The Bismillah the card of [surah] has to draw: the text of 1:1 in [script] (or the one that stands for it on its own, [ArabicScript.apart]), exactly as imported, for a script that does not carry it in the first ayah. It is null for a script that does (the ayah itself
     * shows it), and for Al-Fatiha, whose Bismillah is its own first ayah, and At-Tawba, which has none.
     */
    fun cardBismillah(script: ArabicScript, surah: Int): String? =
        if (script.bismillahInFirstAyah || surah == 1 || surah == 9) null else arabicIn(script.apart).ayah(AyahRef(1, 1))
}
