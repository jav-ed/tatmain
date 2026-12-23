package com.example.quran.feature.reader.share

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The small rules of the card (feature P9): its file name, how large the Arabic is set for a long or a short ayah, and its credit lines. */
class CardWordsTest {
    @Test
    fun theFileIsNamedAfterThePlace() {
        assertEquals("tatmain-2-34.png", cardFileName(2, 34))
        assertEquals("tatmain-114-6.png", cardFileName(114, 6))
        assertEquals("tatmain-2-34-35.png", cardFileName(2, 34, 35))
        assertEquals("tatmain-2-34-36.png", cardFileName(2, 34, 36))
    }

    @Test
    fun aLongerAyahIsSetSmallerAndNeverLarger() {
        val sizes = listOf(10, 70, 71, 160, 161, 320, 321, 2000).map { cardArabicSize(it) }
        assertEquals(sizes.sortedDescending(), sizes)
        assertEquals(34f, cardArabicSize(70))
        assertEquals(28f, cardArabicSize(71))
        assertTrue(cardArabicSize(2000) >= 18f, "even the longest ayah is set at a size that can be read")
    }

    @Test
    fun theCreditsNameTheArabicSourceAndTheTranslationWhenThereIsOne() {
        assertEquals(listOf("Arabic text: Tanzil Project, tanzil.net"), cardCredits("Tanzil Project, tanzil.net", null))
        assertEquals(
            listOf("Arabic text: Tanzil Project, tanzil.net", "Translation: Saheeh International, tanzil.net/trans"),
            cardCredits("Tanzil Project, tanzil.net", CardTranslation("en.sahih", "Saheeh International, tanzil.net/trans", "any text")),
        )
    }
}
