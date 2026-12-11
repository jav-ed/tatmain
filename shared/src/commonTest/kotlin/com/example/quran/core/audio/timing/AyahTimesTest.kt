package com.example.quran.core.audio.timing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AyahTimesTest {
    // Three ayat, the first of which starts after some words that the recording opens with.
    private val times = AyahTimes(listOf(4300, 7300, 12560), listOf(7000, 12000, 16000))

    @Test
    fun theAyahAtAMomentIsTheLastOneThatHasStarted() {
        assertEquals(1, times.ayahAt(0))
        assertEquals(1, times.ayahAt(4299))
        assertEquals(1, times.ayahAt(7299))
        assertEquals(2, times.ayahAt(7300))
        assertEquals(2, times.ayahAt(12559))
        assertEquals(3, times.ayahAt(12560))
        assertEquals(3, times.ayahAt(9_999_999))
    }

    @Test
    fun ayahOneStartsAtTheBeginningSoTheOpeningWordsAreHeard() {
        assertEquals(0, times.startOf(1))
        assertEquals(7300, times.startOf(2))
        assertEquals(12560, times.startOf(3))
    }

    @Test
    fun anAyahOutsideTheSurahIsRejected() {
        assertFailsWith<IllegalArgumentException> { times.startOf(0) }
        assertFailsWith<IllegalArgumentException> { times.startOf(4) }
    }

    @Test
    fun startsThatGoBackAreRejected() {
        assertFailsWith<IllegalArgumentException> { AyahTimes(listOf(0, 5000, 4000), listOf(1000, 6000, 7000)) }
        assertFailsWith<IllegalArgumentException> { AyahTimes(emptyList(), emptyList()) }
    }
}
