package com.example.quran.core.design.typography

import com.example.quran.core.language.words.DownloadsFontsText

/**
 * Which digits the number of an ayah is written with in the Arabic text (feature R10). It changes only how our own
 * marker looks: the number comes from the count of the ayah, never from the text files.
 */
enum class NumberDigits(private val displayNameWords: () -> String) {
    /** The digits printed Mushafs use. */
    ArabicIndic({ DownloadsFontsText.arabicIndic }),

    /** 0 to 9, as used in most of the world. */
    Western({ DownloadsFontsText.western });

    val displayName: String get() = displayNameWords()
}

/** The number written with the chosen digits. */
fun Int.written(digits: NumberDigits): String = when (digits) {
    NumberDigits.ArabicIndic -> toArabicIndic()
    NumberDigits.Western -> toString()
}
