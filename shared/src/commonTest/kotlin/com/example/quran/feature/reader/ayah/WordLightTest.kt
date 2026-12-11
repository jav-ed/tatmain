package com.example.quran.feature.reader.ayah

import com.example.quran.core.audio.LitWord
import com.example.quran.core.model.AyahRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 7/10: a wrong range lights a wrong word of an ayah. Made-up Latin words stand in for the text; no Quran text is typed here. */
class WordLightTest {
    private val ref = AyahRef(2, 1)

    @Test
    fun aSignBetweenSpacesIsNoWordAndTheLeadingWordsCanBeLeftOut() {
        val text = "one two ۚ three"
        assertEquals(listOf(0..2, 4..6, 10..14), wordRanges(text))
        assertEquals(listOf(10..14), wordRanges(text, skip = 2))
    }

    @Test
    fun aWordIsLitOnlyWhereTheTextCountsAsManyWordsAsTheTimes() {
        val text = "one two three"
        val whole = wordRanges(text)
        assertEquals(4..6, litRange(text, whole, LitWord(ref, 2, 3)))
        assertNull(litRange(text, whole, LitWord(ref, 2, 4)), "Another count: only the ayah is marked")
        assertNull(litRange(text, whole, null))
        // The last word set on its own line: the range is moved into that piece, and the other piece lights nothing.
        assertEquals(0..4, litRange("three", whole, LitWord(ref, 3, 3), offset = 8))
        assertNull(litRange("one two ", whole, LitWord(ref, 3, 3)))
    }
}
