package com.example.quran.core.calendar.count

import com.example.quran.core.time.CalendarDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The table's own rules (a year of 354 or 355 days, a month of 29 or 30, no gap between years) and the lookup in both directions over every day it holds. */
class UmmAlQuraCountTest {
    private val years = UmmAlQuraTable.FIRST_YEAR..UmmAlQuraTable.LAST_YEAR

    private fun yearLength(year: Int) = (1..12).sumOf { UmmAlQuraCount.monthLength(year, it) }

    @Test
    fun everyMonthHas29Or30DaysAndEveryYear354Or355() {
        for (year in years) {
            for (month in 1..12) assertTrue(UmmAlQuraCount.monthLength(year, month) in 29..30, "month $month of $year")
            assertTrue(yearLength(year) in 354..355, "year $year has ${yearLength(year)} days")
        }
    }

    @Test
    fun eachYearBeginsTheDayAfterThePreviousOneEnds() {
        for (year in years.first until years.last) {
            val nextStart = UmmAlQuraCount.toEpochDay(HijriDate(year + 1, 1, 1))
            val thisStart = UmmAlQuraCount.toEpochDay(HijriDate(year, 1, 1))
            assertEquals(thisStart + yearLength(year), nextStart, "the end of year $year and the start of ${year + 1} have a gap or overlap")
        }
    }

    @Test
    fun everyDayOfTheTableGoesToHijriAndBackToTheSameDay() {
        val first = UmmAlQuraCount.toEpochDay(HijriDate(years.first, 1, 1))
        val last = UmmAlQuraCount.toEpochDay(HijriDate(years.last, 12, UmmAlQuraCount.monthLength(years.last, 12)))
        var previous: HijriDate? = null
        for (epochDay in first..last) {
            val hijri = UmmAlQuraCount.toHijri(epochDay)
            assertEquals(epochDay, UmmAlQuraCount.toEpochDay(hijri), "round trip of epoch day $epochDay ($hijri)")
            // The day after is the next day of the month, or the first of the next one.
            previous?.let { assertTrue(hijri > it, "$hijri does not come after $it") }
            previous = hijri
        }
        assertEquals(HijriDate(years.first, 1, 1), UmmAlQuraCount.toHijri(first))
        assertEquals(HijriDate(years.last, 12, UmmAlQuraCount.monthLength(years.last, 12)), UmmAlQuraCount.toHijri(last))
    }

    @Test
    fun theConfirmedRangeIs1420To1450() {
        assertFalse(UmmAlQuraCount.isConfirmed(1419))
        assertTrue(UmmAlQuraCount.isConfirmed(1420))
        assertTrue(UmmAlQuraCount.isConfirmed(1450))
        assertFalse(UmmAlQuraCount.isConfirmed(1451))
    }

    @Test
    fun theConfirmedRangeBeginsAndEndsOnTheDatesTheDocsState() {
        // Project_Manag/Docs/Calendar/calculations.md: 17 April 1999 to 13 May 2029.
        assertEquals(CalendarDay(1999, 4, 17).epochDay, UmmAlQuraCount.toEpochDay(HijriDate(1420, 1, 1)))
        val lastDay = HijriDate(1450, 12, UmmAlQuraCount.monthLength(1450, 12))
        assertEquals(CalendarDay(2029, 5, 13).epochDay, UmmAlQuraCount.toEpochDay(lastDay))
    }

    @Test
    fun aYearOutsideTheTableStopsWithAMessageThatNamesTheRange() {
        val before = assertFailsWith<IllegalArgumentException> { UmmAlQuraCount.monthLength(1299, 1) }
        assertTrue("1300 to 1600" in before.message!! && "1299" in before.message!!, before.message)
        val after = assertFailsWith<IllegalArgumentException> { UmmAlQuraCount.toEpochDay(HijriDate(1601, 1, 1)) }
        assertTrue("1601" in after.message!!, after.message)
        val tooEarlyDay = assertFailsWith<IllegalArgumentException> { UmmAlQuraCount.toHijri(CalendarDay(1800, 1, 1).epochDay) }
        assertTrue("outside the Umm al-Qura table" in tooEarlyDay.message!!, tooEarlyDay.message)
        val tooLateDay = assertFailsWith<IllegalArgumentException> { UmmAlQuraCount.toHijri(CalendarDay(2300, 1, 1).epochDay) }
        assertTrue("outside the Umm al-Qura table" in tooLateDay.message!!, tooLateDay.message)
    }

    @Test
    fun theThirtiethOfA29DayMonthDoesNotExist() {
        val month29 = (1..12).first { UmmAlQuraCount.monthLength(1445, it) == 29 }
        val error = assertFailsWith<IllegalArgumentException> { UmmAlQuraCount.toEpochDay(HijriDate(1445, month29, 30)) }
        assertTrue("the month has 29 days" in error.message!!, error.message)
    }
}
