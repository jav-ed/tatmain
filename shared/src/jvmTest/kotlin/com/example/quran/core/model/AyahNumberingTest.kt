package com.example.quran.core.model

import com.example.quran.core.data.TanzilMetadataParser
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Counting the ayat from 0 in reading order, on the real imported surah lengths: numbers and places only, no Quran text. */
class AyahNumberingTest {
    private val metadata = TanzilMetadataParser.parse(
        File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-data.xml").readBytes().decodeToString(throwOnInvalidSequence = true),
    )
    private val numbering = AyahNumbering(metadata)

    @Test
    fun theQuranHasSixThousandTwoHundredAndThirtySixAyahs() {
        assertEquals(6236, numbering.total)
    }

    @Test
    fun theEdgesAreCountedFromZero() {
        assertEquals(0, numbering.indexOf(AyahRef(1, 1)))
        assertEquals(6, numbering.indexOf(AyahRef(1, 7)))
        assertEquals(7, numbering.indexOf(AyahRef(2, 1)))
        assertEquals(6235, numbering.indexOf(metadata.lastAyah))
        assertEquals(AyahRef(114, 6), numbering.refAt(6235))
        assertEquals(AyahRef(2, 1), numbering.refAt(7))
    }

    @Test
    fun everyAyahHasItsOwnNumberAndComesBackFromIt() {
        var expected = 0
        for (surah in metadata.surahs) for (ayah in 1..surah.ayahCount) {
            val ref = AyahRef(surah.number, ayah)
            assertEquals(expected, numbering.indexOf(ref), "number of $ref")
            assertEquals(ref, numbering.refAt(expected), "ayah at $expected")
            expected++
        }
        assertEquals(numbering.total, expected)
    }

    @Test
    fun aPlaceThatDoesNotExistAndANumberOutsideTheQuranAreMistakes() {
        assertFailsWith<IllegalArgumentException> { numbering.indexOf(AyahRef(2, 287)) }
        assertFailsWith<IllegalArgumentException> { numbering.refAt(-1) }
        assertFailsWith<IllegalArgumentException> { numbering.refAt(6236) }
    }
}
