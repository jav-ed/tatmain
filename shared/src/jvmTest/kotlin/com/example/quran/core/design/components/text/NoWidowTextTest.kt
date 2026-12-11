package com.example.quran.core.design.components.text

import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.thanks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NoWidowTextTest {
    @Test
    fun theLastTwoWordsStayTogetherAndArRahmanIsNotSplitAtItsHyphen() {
        val sentence = DataProvider.Tanzil.thanks()
        val drawn = noWidow(sentence)
        assertTrue(drawn.endsWith("the next."), drawn)
        assertTrue(drawn.contains("Ar‑Rahman"), drawn)
        // Only the kind of space and hyphen changes, never a letter of the words.
        assertEquals(sentence, drawn.replace(' ', ' ').replace('‑', '-'))
    }

    @Test
    fun aSentenceWithOneWordIsLeftAsItIs() {
        assertEquals("Thanks", noWidow("Thanks"))
    }
}
