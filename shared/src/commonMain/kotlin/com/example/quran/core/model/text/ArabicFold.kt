package com.example.quran.core.model.text

/**
 * How Arabic is made comparable for the search (feature N4): the vowel marks and the other small signs fall away, and the letters that
 * look alike or are typed in more than one way become one letter. Both sides go through it, the typed words and the text that is looked
 * in, so a word typed without vowels finds the word written with them, an alef with a hamza finds an alef without, and a Persian or
 * Urdu keyboard finds the same words as an Arabic one.
 *
 * This only ever makes a copy for comparing. The Arabic text itself is never replaced by it
 * (Project_Manag/Docs/Decisions/quran_Text_Boundary.md), what the reader sees stays the text exactly as imported.
 */
object ArabicFold {
    /** The letters of a text folded and the words separated by one space. Nothing else is kept: no marks, no signs, no digits. */
    fun fold(text: String): String {
        val folded = StringBuilder(text.length)
        var wordBreak = false
        for (ch in text) {
            if (ch.isWhitespace()) {
                wordBreak = folded.isNotEmpty()
                continue
            }
            val letter = foldLetter(ch) ?: continue
            if (wordBreak) folded.append(' ')
            wordBreak = false
            folded.append(letter)
        }
        return folded.toString()
    }

    /**
     * The folded form of one character, or null when it takes no part in the comparison: a mark, a sign, a digit, a joiner or the
     * stretching line (tatweel). White space is for the caller, it is not a letter.
     */
    fun foldLetter(ch: Char): Char? {
        if (ch == TATWEEL || ch == ZERO_WIDTH_NON_JOINER || ch == ZERO_WIDTH_JOINER || ch == SMALL_WAW || ch == SMALL_YEH) return null
        if (!ch.isLetter()) return null
        return when (ch) {
            // Every alef: with a hamza above or below, with a madda, the alef wasla of the Uthmani script.
            'آ', 'أ', 'إ', 'ٱ', 'ٲ', 'ٳ' -> 'ا'
            // Yeh in its Arabic, Persian and Urdu shapes, the alef maqsura and the yeh with a hamza.
            'ى', 'ی', 'ې', 'ے', 'ۍ', 'ئ' -> 'ي'
            'ؤ' -> 'و'
            // Teh marbuta and the heh of the Urdu and Persian keyboards.
            'ة', 'ۃ', 'ہ', 'ھ', 'ۂ', 'ۀ' -> 'ه'
            // Kaf in its Persian and Urdu shapes.
            'ک', 'ڪ' -> 'ك'
            else -> ch
        }
    }

    /** True for a letter of the Arabic script, which is what tells a typed word from one of the translation's languages. */
    fun isArabicLetter(ch: Char): Boolean = ch.isLetter() && (ch in '؀'..'ۿ' || ch in 'ݐ'..'ݿ')

    private const val TATWEEL = 'ـ'
    private const val ZERO_WIDTH_NON_JOINER = '‌'
    private const val ZERO_WIDTH_JOINER = '‍'
    private const val SMALL_WAW = 'ۥ'
    private const val SMALL_YEH = 'ۦ'
}
