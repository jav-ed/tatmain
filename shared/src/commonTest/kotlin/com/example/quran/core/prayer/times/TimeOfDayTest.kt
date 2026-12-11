package com.example.quran.core.prayer.times

import com.example.quran.core.prayer.model.Rounding
import com.example.quran.core.time.CalendarDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TimeOfDayTest {
    private val start = CalendarDay(2026, 3, 21).startUtcSeconds

    @Test
    fun hoursOfTheSunFormulasBecomeWholeSecondsAfterTheStartOfTheDay() {
        assertEquals(start + 45_000, utcSecondsAt(12.5, start))
        // Near the date line the hours run past 24 or below 0.
        assertEquals(start + 90_000, utcSecondsAt(25.0, start))
        assertEquals(start - 4_500, utcSecondsAt(-1.25, start))
    }

    @Test
    fun aTimeTheSunNeverReachesIsNullAndNotZero() {
        assertNull(utcSecondsAt(Double.NaN, start))
        assertNull(utcSecondsAt(Double.POSITIVE_INFINITY, start))
    }

    @Test
    fun theMinuteRoundsToTheNearestMinuteUpOrNotAtAll() {
        val minute = start + 600
        assertEquals(minute, roundedToMinute(minute + 29, Rounding.NEAREST))
        assertEquals(minute + 60, roundedToMinute(minute + 30, Rounding.NEAREST))
        assertEquals(minute, roundedToMinute(minute, Rounding.UP))
        assertEquals(minute + 60, roundedToMinute(minute + 1, Rounding.UP))
        assertEquals(minute + 59, roundedToMinute(minute + 59, Rounding.NONE))
        // Before 1970 the seconds count the same way.
        assertEquals(-60, roundedToMinute(-31, Rounding.NEAREST))
        assertEquals(0, roundedToMinute(-30, Rounding.NEAREST))
    }

    @Test
    fun daysSinceTheSolsticeCountFromTheNorthernWinterAndTheSouthernOne() {
        // 21 December is day 355 of an ordinary year and the end of the count of the north, 21 June is day 172 and the start of the south's.
        assertEquals(0, SeasonalTwilight.daysSinceSolstice(355, 2026, 51.5))
        assertEquals(0, SeasonalTwilight.daysSinceSolstice(172, 2026, -33.9))
        assertEquals(0, SeasonalTwilight.daysSinceSolstice(173, 2028, -33.9))
    }
}
