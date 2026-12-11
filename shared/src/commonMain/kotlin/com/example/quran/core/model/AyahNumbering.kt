package com.example.quran.core.model

/**
 * The ayat of the Quran counted in reading order from 0: 1:1 is 0, the last ayah of Al-Faatiha (1:7) is 6, 2:1 is 7, and 114:6 is the last
 * number. A plan that walks through the Quran by a number of ayat a day (feature P6) needs this, because a day's portion can cross from one surah
 * into the next. It only counts places, it never reads the text.
 */
class AyahNumbering(private val metadata: QuranMetadata) {
    // The number of the first ayah of each surah: starts[0] is 0, starts[1] is the length of surah 1, and so on.
    private val starts: IntArray = IntArray(SURAH_COUNT).also { starts ->
        var next = 0
        metadata.surahs.forEachIndexed { index, surah ->
            starts[index] = next
            next += surah.ayahCount
        }
    }

    /** How many ayat the Quran has. */
    val total: Int = metadata.surahs.sumOf { it.ayahCount }

    /** The number of [ref], counted from 0. */
    fun indexOf(ref: AyahRef): Int {
        require(metadata.contains(ref)) { "$ref is not an ayah of the Quran" }
        return starts[ref.surah - 1] + ref.ayah - 1
    }

    /** The ayah with this number (0 until [total]). */
    fun refAt(index: Int): AyahRef {
        require(index in 0 until total) { "Ayah number $index is outside 0 until $total" }
        val surah = starts.indexOfLast { it <= index }
        return AyahRef(surah + 1, index - starts[surah] + 1)
    }
}
