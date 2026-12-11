package com.example.quran.core.settings

import com.example.quran.core.model.AyahRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The history of places (P7): newest first, a surah once, ten at most. */
class RecentPlacesTest {
    @Test
    fun aNewPlaceGoesFirst() {
        assertEquals(listOf(AyahRef(36, 1), AyahRef(2, 34)), listOf(AyahRef(2, 34)).withPlace(AyahRef(36, 1)))
    }

    @Test
    fun readingOnInASurahMovesItsPlaceInsteadOfAddingAnother() {
        val history = listOf(AyahRef(2, 34), AyahRef(18, 10))
        assertEquals(listOf(AyahRef(18, 20), AyahRef(2, 34)), history.withPlace(AyahRef(18, 20)))
    }

    @Test
    fun theHistoryKeepsTheNewestTen() {
        val history = (1..RECENT_PLACES_LIMIT).map { AyahRef(it, 1) }
        val next = history.withPlace(AyahRef(RECENT_PLACES_LIMIT + 1, 1))
        assertEquals(RECENT_PLACES_LIMIT, next.size)
        assertEquals(AyahRef(RECENT_PLACES_LIMIT + 1, 1), next.first())
        assertEquals(AyahRef(RECENT_PLACES_LIMIT - 1, 1), next.last())
    }

    @Test
    fun aPlaceIsReadAsItIsWritten() {
        assertEquals(AyahRef(2, 255), parsePlace("2:255"))
        assertFailsWith<IllegalStateException> { parsePlace("2") }
        assertFailsWith<IllegalArgumentException> { parsePlace("x:1") }
    }
}
