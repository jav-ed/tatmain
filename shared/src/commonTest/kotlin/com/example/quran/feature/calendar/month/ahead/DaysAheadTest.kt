package com.example.quran.feature.calendar.month.ahead

import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.time.CalendarDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the top of the calendar counts to. The dates of the days themselves are proven with the count (SpecialDayDates). */
class DaysAheadTest {
    private val settings = CalendarSettings()

    private fun opening(day: CalendarDay): String {
        val days = DaysAhead.from(day, settings)
        return DaysAhead.sentence(checkNotNull(DaysAhead.opening(days, day, settings)))
    }

    // Umm al-Qura: Ramadan 1448 begins on 8 February 2027, Shawwal on 9 March.
    @Test
    fun itOpensOnRamadanAndInRamadanOnTheEidThatEndsIt() {
        assertEquals("Ramadan inshallah in 46 days", opening(CalendarDay(2026, 12, 24)))
        assertEquals("Ramadan inshallah tomorrow", opening(CalendarDay(2027, 2, 7)))
        assertTrue(opening(CalendarDay(2027, 2, 8)).startsWith("Eid al-Fitr inshallah in "))
        assertEquals("Eid al-Fitr is today", opening(CalendarDay(2027, 3, 9)))
        assertTrue(opening(CalendarDay(2027, 3, 10)).startsWith("Ramadan inshallah in 3"), "the next year's Ramadan")
    }

    @Test
    fun allThreeAreAlwaysAheadAndTheNearestComesFirst() {
        val days = DaysAhead.from(CalendarDay(2027, 6, 1), settings)
        assertEquals(3, days.size)
        assertEquals(days.sortedBy { it.daysLeft }, days)
        assertTrue(days.all { it.wayBehind in 0f..1f }, "$days")
    }

    @Test
    fun aDayOutsideTheCountHasNothingAhead() = assertEquals(emptyList(), DaysAhead.from(CalendarDay(1800, 1, 1), settings))
}
