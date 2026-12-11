package com.example.quran.feature.reader.marks

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.Sajdah
import com.example.quran.core.model.testMetadata
import com.example.quran.core.settings.ReaderMark
import kotlin.test.Test
import kotlin.test.assertEquals

/** The labels of the strips and the prostration notes (R10), on made-up structure data with no text and no real boundaries. */
class BoundaryLabelsTest {
    private val metadata = testMetadata(
        pageStarts = listOf(AyahRef(1, 1), AyahRef(2, 1), AyahRef(4, 1), AyahRef(4, 9)),
        juzStarts = listOf(AyahRef(1, 1), AyahRef(4, 1)),
        // Five quarters: the fifth is the beginning of the second hizb.
        hizbQuarterStarts = listOf(AyahRef(1, 1), AyahRef(2, 1), AyahRef(3, 1), AyahRef(3, 10), AyahRef(4, 1), AyahRef(4, 3), AyahRef(4, 5), AyahRef(4, 7), AyahRef(4, 9)),
        manzilStarts = listOf(AyahRef(1, 1), AyahRef(4, 5)),
        rukuStarts = listOf(AyahRef(1, 1), AyahRef(4, 1), AyahRef(4, 6), AyahRef(4, 12)),
        sajdahs = listOf(Sajdah(AyahRef(4, 6), obligatory = false), Sajdah(AyahRef(5, 2), obligatory = true)),
    )
    private val all = ReaderMark.entries.toSet()

    @Test
    fun aQuarterOfAHizbSaysHowFarIntoTheHizbItIs() {
        val labels = boundaryLabels(metadata, 4, setOf(ReaderMark.Hizb))

        assertEquals("Hizb 2", labels[1])
        assertEquals("Hizb 2 · ¼", labels[3])
        assertEquals("Hizb 2 · ½", labels[5])
        assertEquals("Hizb 2 · ¾", labels[7])
        assertEquals("Hizb 3", labels[9])
    }

    @Test
    fun placesThatBeginAtTheSameAyahAreOneStripInTheOrderPageJuzHizbManzilRuku() {
        assertEquals("Page 3 · Juz 2 · Hizb 2 · Ruku 1 of 3", boundaryLabels(metadata, 4, all)[1])
        assertEquals("Hizb 2 · ½ · Manzil 2", boundaryLabels(metadata, 4, all)[5])
    }

    @Test
    fun aRukuIsCountedInsideItsSurah() {
        val labels = boundaryLabels(metadata, 4, setOf(ReaderMark.Ruku))

        assertEquals(mapOf(1 to "Ruku 1 of 3", 6 to "Ruku 2 of 3", 12 to "Ruku 3 of 3"), labels)
        assertEquals(mapOf(1 to "Ruku 1 of 1"), boundaryLabels(metadata, 1, setOf(ReaderMark.Ruku)))
    }

    @Test
    fun onlyTheChosenMarksAreShownAndOnlyForTheSurahOpen() {
        assertEquals(emptyMap(), boundaryLabels(metadata, 4, emptySet()))
        assertEquals(emptyMap(), boundaryLabels(metadata, 4, setOf(ReaderMark.Sajdah)))
        assertEquals(mapOf(1 to "Juz 2"), boundaryLabels(metadata, 4, setOf(ReaderMark.Juz)))
        assertEquals(emptyMap(), boundaryLabels(metadata, 6, all))
    }

    @Test
    fun theProstrationsOfASurahAreFoundByAyah() {
        assertEquals(mapOf(6 to Sajdah(AyahRef(4, 6), obligatory = false)), sajdahsOf(metadata, 4))
        assertEquals(mapOf(2 to Sajdah(AyahRef(5, 2), obligatory = true)), sajdahsOf(metadata, 5))
        assertEquals(emptyMap(), sajdahsOf(metadata, 1))
    }
}
