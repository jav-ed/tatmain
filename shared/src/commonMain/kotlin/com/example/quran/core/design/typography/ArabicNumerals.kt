package com.example.quran.core.design.typography

/**
 * The number written with Arabic-Indic digits, as printed Mushafs number their ayat. This is our own
 * interface marker, not Quran text: the digits come from the number, never from the text files.
 */
fun Int.toArabicIndic(): String {
    require(this >= 0) { "Only non-negative numbers can be written as Arabic-Indic digits, got $this" }
    return toString().map { digit -> ARABIC_INDIC_ZERO + (digit - '0') }.joinToString("")
}

// U+0660 is ARABIC-INDIC DIGIT ZERO, the nine digits after it follow in order.
private const val ARABIC_INDIC_ZERO = '٠'
