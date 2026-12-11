package com.example.quran.core.time

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CalendarDayTest {
    @Test
    fun theEpochIsDayZeroAndTheDaysAroundItCountOnBothSides() {
        assertEquals(0L, CalendarDay(1970, 1, 1).epochDay)
        assertEquals(1L, CalendarDay(1970, 1, 2).epochDay)
        assertEquals(-1L, CalendarDay(1969, 12, 31).epochDay)
        assertEquals(CalendarDay(1969, 12, 31), CalendarDay.fromEpochDay(-1))
    }

    @Test
    fun knownDaysHaveTheirKnownCounts() {
        // 2000-01-01 is 10957 days after the epoch, 2000-03-01 follows the leap day, 2038-01-19 is 2^31 seconds.
        assertEquals(10_957L, CalendarDay(2000, 1, 1).epochDay)
        assertEquals(CalendarDay(2000, 2, 29), CalendarDay(2000, 3, 1).plusDays(-1))
        assertEquals(CalendarDay(2038, 1, 19), CalendarDay.fromEpochDay(Int.MAX_VALUE.toLong() / 86_400))
    }

    @Test
    fun everyDayOfSixHundredYearsGoesThereAndBackAndFollowsItsNeighbour() {
        var previous = CalendarDay(1700, 1, 1)
        for (offset in 1..219_000) {
            val day = previous.plusDays(1)
            assertEquals(previous.epochDay + 1, day.epochDay, "after $previous")
            assertEquals(day, CalendarDay.fromEpochDay(day.epochDay))
            assertTrue(day > previous)
            previous = day
        }
    }

    @Test
    fun theDayOfTheYearCountsFromOneAndLeapYearsFollowTheGregorianRule() {
        assertEquals(1, CalendarDay(2026, 1, 1).dayOfYear)
        assertEquals(365, CalendarDay(2026, 12, 31).dayOfYear)
        assertEquals(366, CalendarDay(2028, 12, 31).dayOfYear)
        assertTrue(CalendarDay.isLeapYear(2000))
        assertTrue(!CalendarDay.isLeapYear(1900))
        assertTrue(CalendarDay.isLeapYear(2024))
    }

    @Test
    fun aMomentIsTheDayOfTheWallClockOfThePlace() {
        // 2026-10-11 22:30 UTC is already the 12th in Makkah (UTC+3) and still the 11th in New York (UTC-4).
        val moment = CalendarDay(2026, 10, 11).startUtcSeconds + 22 * 3600 + 30 * 60
        assertEquals(CalendarDay(2026, 10, 12), CalendarDay.fromUtcSeconds(moment, 3 * 3600))
        assertEquals(CalendarDay(2026, 10, 11), CalendarDay.fromUtcSeconds(moment, -4 * 3600))
    }

    @Test
    fun aDayThatDoesNotExistStopsWithAMessageThatNamesIt() {
        assertTrue(assertFailsWith<IllegalArgumentException> { CalendarDay(2026, 2, 29) }.message!!.contains("2026"))
        assertTrue(assertFailsWith<IllegalArgumentException> { CalendarDay(2026, 13, 1) }.message!!.contains("13"))
    }

    @Test
    fun aDayIsWrittenAsItsIsoDate() {
        assertEquals("2026-10-09", CalendarDay(2026, 10, 9).toString())
    }

    @Test
    fun theDayOfTheWeekCountsFromMondayAsOne() {
        // 1970-01-01 was a Thursday, 2026-10-09 is a Friday, 2000-01-01 was a Saturday, 2026-10-11 is a Sunday.
        assertEquals(4, CalendarDay(1970, 1, 1).dayOfWeek)
        assertEquals(5, CalendarDay(2026, 10, 9).dayOfWeek)
        assertEquals(6, CalendarDay(2000, 1, 1).dayOfWeek)
        assertEquals(7, CalendarDay(2026, 10, 11).dayOfWeek)
        assertEquals(1, CalendarDay(2026, 10, 12).dayOfWeek)
        assertEquals(3, CalendarDay(1969, 12, 31).dayOfWeek)
    }
}
