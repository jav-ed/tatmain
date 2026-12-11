package com.example.quran.core.time

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TimeTextTest {
    @Test
    fun aDayIsSaidWithItsWeekday() {
        assertEquals("Friday 9 October 2026", TimeText.dayText(CalendarDay(2026, 10, 9)))
        assertEquals("Sunday 1 February 2026", TimeText.dayText(CalendarDay(2026, 2, 1)))
    }

    @Test
    fun aShortDateHasNoWeekdayAndNoYear() {
        assertEquals("13 Oct", TimeText.shortDate(CalendarDay(2026, 10, 13)))
        assertEquals("1 Sep", TimeText.shortDate(CalendarDay(2026, 9, 1)))
        assertEquals("5 Jun", TimeText.shortDate(CalendarDay(2026, 6, 5)))
    }

    @Test
    fun theMonthsADateRangeFallsInAreNamedOnceOrTwice() {
        assertEquals("March 2026", TimeText.monthSpan(CalendarDay(2026, 3, 1), CalendarDay(2026, 3, 30)))
        assertEquals("September to October 2026", TimeText.monthSpan(CalendarDay(2026, 9, 12), CalendarDay(2026, 10, 11)))
        assertEquals("December 2026 to January 2027", TimeText.monthSpan(CalendarDay(2026, 12, 10), CalendarDay(2027, 1, 8)))
    }

    @Test
    fun monthsAndWeekdaysHaveTheirNamesLongAndShort() {
        assertEquals("October", TimeText.monthName(10))
        assertEquals("Mon", TimeText.weekdayShort(1))
        assertEquals("Sun", TimeText.weekdayShort(7))
        assertEquals("Friday", TimeText.weekdayName(5))
        assertFailsWith<IllegalArgumentException> { TimeText.monthName(13) }
        assertFailsWith<IllegalArgumentException> { TimeText.weekdayShort(0) }
        assertFailsWith<IllegalArgumentException> { TimeText.weekdayName(8) }
    }

    @Test
    fun the24HourClockHasTwoDigitsForTheHour() {
        assertEquals("05:07", TimeText.clockText(5 * 3600 + 7 * 60, use24Hours = true))
        assertEquals("00:00", TimeText.clockText(0, use24Hours = true))
        assertEquals("23:59", TimeText.clockText(23 * 3600 + 59 * 60 + 59, use24Hours = true))
    }

    @Test
    fun the12HourClockHasNoZeroHourAndNoLeadingZero() {
        assertEquals("12:00 AM", TimeText.clockText(0, use24Hours = false))
        assertEquals("5:07 AM", TimeText.clockText(5 * 3600 + 7 * 60, use24Hours = false))
        assertEquals("12:00 PM", TimeText.clockText(12 * 3600, use24Hours = false))
        assertEquals("12:45 PM", TimeText.clockText(12 * 3600 + 45 * 60, use24Hours = false))
        assertEquals("11:59 PM", TimeText.clockText(23 * 3600 + 59 * 60, use24Hours = false))
    }

    @Test
    fun aTimeAfterMidnightOnTheWallCountsOnFromTheNextDay() {
        // An Isha that falls at 00:30 on the wall of the day before is shown as 00:30, the clock reads it so.
        assertEquals("00:30", TimeText.clockText(CalendarDay.SECONDS_PER_DAY.toInt() + 30 * 60, use24Hours = true))
    }

    @Test
    fun theTimeLeftCountsMinutesUpLikeTheDifferenceOfTwoClockFaces() {
        assertEquals("in less than a minute", TimeText.timeLeftText(59))
        assertEquals("in 1 min", TimeText.timeLeftText(60))
        assertEquals("in 15 min", TimeText.timeLeftText(14 * 60 + 20))
        assertEquals("in 59 min", TimeText.timeLeftText(59 * 60))
        assertEquals("in 1 h", TimeText.timeLeftText(3600))
        assertEquals("in 2 h 14 min", TimeText.timeLeftText(2 * 3600 + 13 * 60 + 30))
        assertEquals("in 2 h", TimeText.timeLeftText(2 * 3600 - 10))
    }

    @Test
    fun theSpokenTimeLeftSpellsTheUnitsOutAndAgreesInNumber() {
        assertEquals("in 1 minute", TimeText.timeLeftSpoken(60))
        assertEquals("in 40 minutes", TimeText.timeLeftSpoken(40 * 60))
        assertEquals("in 1 hour", TimeText.timeLeftSpoken(3600))
        assertEquals("in 1 hour 1 minute", TimeText.timeLeftSpoken(3660))
        assertEquals("in 2 hours 14 minutes", TimeText.timeLeftSpoken(2 * 3600 + 14 * 60))
    }

    @Test
    fun aTimeThatHasPassedIsNotATimeLeft() {
        assertFailsWith<IllegalArgumentException> { TimeText.timeLeftText(-1) }
    }

    @Test
    fun theOffsetOfAClockFromTheWorldsIsSaidInHoursAndOnlyTheMinutesThatAreThere() {
        assertEquals("UTC", TimeText.utcOffsetText(0))
        assertEquals("UTC+3", TimeText.utcOffsetText(3 * 3600))
        assertEquals("UTC-4", TimeText.utcOffsetText(-4 * 3600))
        assertEquals("UTC+5:30", TimeText.utcOffsetText(5 * 3600 + 1800))
        assertEquals("UTC-3:30", TimeText.utcOffsetText(-(3 * 3600 + 1800)))
        assertEquals("UTC+12:45", TimeText.utcOffsetText(12 * 3600 + 2700))
        assertEquals("UTC+14", TimeText.utcOffsetText(14 * 3600))
    }
}
