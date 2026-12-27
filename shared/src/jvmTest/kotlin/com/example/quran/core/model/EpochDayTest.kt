package com.example.quran.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

/** The calendar days of the reading goal: counted in the reader's time zone, written as a date. */
class EpochDayTest {
    @Test
    fun theDayOfAMomentFollowsTheTimeZone() {
        val hour = 3_600_000L
        // 23:30 in UTC on 1970-01-01 is already the next day for a reader three hours ahead, and still the same day for one who is behind.
        assertEquals(0, EpochDay.of(23 * hour + hour / 2, 0))
        assertEquals(1, EpochDay.of(23 * hour + hour / 2, 3 * hour))
        assertEquals(0, EpochDay.of(23 * hour + hour / 2, -5 * hour))
        // A moment before 1970 is in the day before day 0.
        assertEquals(-1, EpochDay.of(-1, 0))
        assertEquals(-1, EpochDay.of(0, -hour))
    }

    @Test
    fun aDayCountIsWrittenAsAnIsoDateForFileNames() {
        assertEquals("1970-01-01", EpochDay.iso(0))
        assertEquals("1969-12-31", EpochDay.iso(-1))
        assertEquals("2000-02-29", EpochDay.iso(11_016))
        assertEquals("2027-04-14", EpochDay.iso(20_922))
    }

    @Test
    fun everyDayOfALeapAndANormalYearIsInTheRightMonth() {
        // 1 March 2024 comes one day after 29 February 2024, and 1 March 2023 comes one day after 28 February 2023.
        val march2024 = 19_783L
        assertEquals("2024-02-29", EpochDay.iso(march2024 - 1))
        assertEquals("2024-03-01", EpochDay.iso(march2024))
        val march2023 = march2024 - 366
        assertEquals("2023-02-28", EpochDay.iso(march2023 - 1))
        assertEquals("2023-03-01", EpochDay.iso(march2023))
    }
}
