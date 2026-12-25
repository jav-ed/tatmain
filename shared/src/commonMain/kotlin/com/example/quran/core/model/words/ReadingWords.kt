package com.example.quran.core.model.words

import com.example.quran.core.model.SurahInfo

/**
 * The words that name where the reader is, said the same on the main menu's card, the All surahs page and the Continue reading widget on the home screen.
 * The features cannot import each other, so they live here once.
 */
object ReadingWords {
    /** Before the first reading. */
    const val START = "Start reading"
    const val CONTINUE = "Continue reading"

    /** "Ayah 34 of 286". */
    fun ayahOf(ayah: Int, surah: SurahInfo): String = "Ayah $ayah of ${surah.ayahCount}"

    /** The page of the Madinah Mushaf, "Page 6". */
    fun page(page: Int): String = "Page $page"
}
