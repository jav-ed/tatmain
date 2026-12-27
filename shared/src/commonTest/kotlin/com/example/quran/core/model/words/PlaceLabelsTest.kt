package com.example.quran.core.model.words

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.testMetadata
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class PlaceLabelsTest {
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
