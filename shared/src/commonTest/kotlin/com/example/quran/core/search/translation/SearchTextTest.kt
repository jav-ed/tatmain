package com.example.quran.core.search.translation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** Synthetic words and scalar sequences only. Protects exact display offsets rather than restating the fold implementation. */
class SearchTextTest {
    @Test
    fun accentsCaseCompatibilityAndExpandedLettersShareKeys() {
        assertEquals("cafe strasse ffi", translationSearchKey("CAFÉ Straße ﬃ"))
        assertEquals("cafe", translationSearchKey("Cafe\u0301"))
        assertEquals("full", translationSearchKey("ＦＵＬＬ"))
        assertEquals(translationSearchKey("σ"), translationSearchKey("ς"))
    }

    @Test
    fun punctuationAndUnicodeWhitespaceSeparateWords() {
        assertEquals(listOf("alpha", "beta", "cant"), translationSearchWords("ALPHA\u00a0beta—can't\nalpha"))
    }

    @Test
    fun highlightingKeepsWholeAccentsAndOriginalExpandedLetters() {
        val original = "😀 Cafe\u0301 and Straße"
        val mapped = SearchText.from(original)
        assertEquals(translationSearchKey(original), mapped.key)
        assertEquals(listOf(3..7, 13..18), mapped.ranges(translationSearchWords("cafe STRASSE")))
        assertEquals("Cafe\u0301", original.substring(3..7))
        assertEquals("Straße", original.substring(13..18))
    }

    @Test
    fun supplementaryLettersKeepBothSurrogatesInTheirRange() {
        val original = "😀 \uD801\uDC00b"
        val words = translationSearchWords("\uD801\uDC28b")
        assertEquals(listOf(3..5), SearchText.from(original).ranges(words))
    }

    @Test
    fun urduKeyboardVariantsAndVowelMarksMatchWithoutChangingTheSource() {
        // Ordinary synthetic keyboard vocabulary; never Quran text or a published translation.
        val original = "كِيبورڈ"
        val key = translationSearchKey("کیبورڈ")
        assertEquals(key, translationSearchKey(original))
        assertEquals(listOf(original.indices), SearchText.from(original).ranges(listOf(key)))
        assertNotEquals(translationSearchKey("ے"), translationSearchKey("ی"))
        assertNotEquals(translationSearchKey("ھ"), translationSearchKey("ہ"))
    }

    @Test
    fun essentialVowelSignsInOtherScriptsAreRetained() {
        assertNotEquals(translationSearchKey("\u0915"), translationSearchKey("\u0915\u093f"))
    }
}
