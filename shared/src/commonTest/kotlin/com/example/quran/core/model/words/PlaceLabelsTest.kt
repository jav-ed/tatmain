package com.example.quran.core.model.words

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.testMetadata
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class PlaceLabelsTest {
    @Test
    fun anOrdinalHasTheRightEnding() {
        assertEquals(listOf("1st", "2nd", "3rd", "4th"), (1..4).map { it.ordinal() })
        assertEquals(listOf("11th", "12th", "13th"), (11..13).map { it.ordinal() })
        assertEquals(listOf("21st", "22nd", "23rd", "24th"), (21..24).map { it.ordinal() })
        assertEquals(listOf("101st", "111th", "112th", "113th", "114th"), listOf(101, 111, 112, 113, 114).map { it.ordinal() })
        assertFailsWith<IllegalArgumentException> { (-1).ordinal() }
    }

    @Test
    fun aHizbQuarterSaysHowFarIntoItsHizbItIs() {
        assertEquals(listOf("Hizb 1", "Hizb 1 · ¼", "Hizb 1 · ½", "Hizb 1 · ¾", "Hizb 2"), (0..4).map(::hizbQuarterLabel))
        assertFailsWith<IllegalArgumentException> { hizbQuarterLabel(-1) }
    }

    @Test
    fun theAyahBeforeAnAyahIsTheLastOfTheSurahBeforeWhereASurahBegins() {
        val metadata = testMetadata(ayahCount = 5)

        assertEquals(AyahRef(3, 2), metadata.ayahBefore(AyahRef(3, 3)))
        assertEquals(AyahRef(2, 5), metadata.ayahBefore(AyahRef(3, 1)))
        assertNull(metadata.ayahBefore(AyahRef(1, 1)))
        assertEquals(AyahRef(114, 5), metadata.lastAyah)
    }
}
