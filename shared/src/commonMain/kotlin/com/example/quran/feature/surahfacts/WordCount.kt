package com.example.quran.feature.surahfacts

import com.example.quran.core.model.text.Passages

/** The words of the Bismillah that Tanzil's text puts in front of the first ayah of every surah except 1 and 9. */
const val BISMILLAH_WORDS = 4

/**
 * The number of words in an ayah text, by the rule in Project_Manag/Docs/Decisions/word_Count.md: a word is a piece of the
 * text between two spaces that holds at least one letter. The stop and prostration signs that stand alone between two
 * spaces hold no letter and are not words. The text is only read, never changed.
 */
fun countWords(text: String): Int = text.split(' ').count { piece -> piece.any(Char::isLetter) }

/**
 * The number of words of a surah as it is usually counted: the ayat of the surah, without the Bismillah that opens
 * the first ayah of every surah but Al-Faatiha (where it is the first ayah itself) and At-Tawba (which has none). The
 * prefix is always [BISMILLAH_WORDS] words, which a test checks for all 112 surahs against the text of 1:1.
 */
fun wordsInSurah(arabic: Passages, surah: Int): Int {
    val counted = arabic.surah(surah).sumOf(::countWords)
    return if (surah == 1 || surah == 9) counted else counted - BISMILLAH_WORDS
}
