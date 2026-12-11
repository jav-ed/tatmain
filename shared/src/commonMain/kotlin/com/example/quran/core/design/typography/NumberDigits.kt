package com.example.quran.core.design.typography

/**
 * Which digits the number of an ayah is written with in the Arabic text (feature R10). It changes only how our own
 * marker looks: the number comes from the count of the ayah, never from the text files.
 */
enum class NumberDigits(val displayName: String) {
    /** The digits printed Mushafs use. */
    ArabicIndic("Arabic-Indic"),

    /** 0 to 9, as used in most of the world. */
    Western("Western"),
}

/** The number written with the chosen digits. */
fun Int.written(digits: NumberDigits): String = when (digits) {
    NumberDigits.ArabicIndic -> toArabicIndic()
    NumberDigits.Western -> toString()
}
