package com.example.quran.core.calendar

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The Arabic names of the Hijri months are our own labels for the twelve months: one for each, and none for a month that does not exist. */
class MonthNamesTest {
    @Test
    fun theTwelveMonthsHaveTheirArabicNames() {
        assertEquals(12, (1..12).map { MonthNames.arabic(it) }.distinct().size)
        assertFailsWith<IllegalArgumentException> { MonthNames.arabic(13) }
    }
}
