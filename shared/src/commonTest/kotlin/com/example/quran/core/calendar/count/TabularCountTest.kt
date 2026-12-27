package com.example.quran.core.calendar.count

import com.example.quran.core.time.CalendarDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.test.fail

/** The tabular rule: the 30 year cycle, the epochs and a round trip over thousands of years. Against Aladhan's conversion it is in [HijriConverterTest]. */
class TabularCountTest {
    private val epochs = TabularCount.Epoch.entries

    @Test
    fun aCycleOf30YearsHas11LeapYearsAndTheDaysOfTheRule() {
        // Wikipedia, Islamic calendar: leap years 2, 5, 7, 10, 13, 16, 18, 21, 24, 26 and 29 of each cycle.
        val leap = (1..30).filter { TabularCount.isLeapYear(it) }
        assertEquals(listOf(2, 5, 7, 10, 13, 16, 18, 21, 24, 26, 29), leap)
        assertEquals(10_631, (1..30).sumOf { year -> (1..12).sumOf { TabularCount.monthLength(year, it) } })
        // The pattern repeats: year 31 is year 1 of the next cycle.
        for (year in 1..30) assertEquals(TabularCount.isLeapYear(year), TabularCount.isLeapYear(year + 30), "year $year")
    }

    @Test
    fun monthsAlternate30And29AndTheLastOfALeapYearHas30() {
        for (month in 1..11) assertEquals(if (month % 2 == 1) 30 else 29, TabularCount.monthLength(1, month))
        assertEquals(29, TabularCount.monthLength(1, 12))
        assertEquals(30, TabularCount.monthLength(2, 12))
    }

    @Test
    fun theCivilEpochIsFriday16July622JulianWhichIsThe19thOfJulyGregorian() {
        // The civil epoch is the Friday the Hijri calendar begins on, the astronomical one the Thursday before it.
        val civil = TabularCount.toEpochDay(HijriDate(1, 1, 1), TabularCount.Epoch.Civil)
        val astronomical = TabularCount.toEpochDay(HijriDate(1, 1, 1), TabularCount.Epoch.Astronomical)
        assertEquals(CalendarDay(622, 7, 19).epochDay, civil)
        assertEquals(civil - 1, astronomical)
        assertEquals(5, CalendarDay.fromEpochDay(civil).dayOfWeek, "the civil epoch is a Friday")
        assertEquals(4, CalendarDay.fromEpochDay(astronomical).dayOfWeek, "the astronomical epoch is a Thursday")
    }

    @Test
    fun everyDayFrom622To4000GoesToHijriAndBackToTheSameDay() {
        for (epoch in epochs) {
            val first = TabularCount.toEpochDay(HijriDate(1, 1, 1), epoch)
            val last = CalendarDay(4000, 1, 1).epochDay
            var previous: HijriDate? = null
            for (epochDay in first..last) {
                val hijri = TabularCount.toHijri(epochDay, epoch)
                // Over a million days: the message is only written for a day that fails.
                if (TabularCount.toEpochDay(hijri, epoch) != epochDay) fail("$epoch: round trip of epoch day $epochDay ($hijri)")
                if (hijri.day > TabularCount.monthLength(hijri.year, hijri.month)) fail("$epoch: $hijri has more days than its month")
                previous?.let { if (hijri <= it) fail("$epoch: $hijri does not come after $it") }
                previous = hijri
            }
        }
    }

    @Test
    fun theDayBeforeTheEpochIsAHardError() {
        for (epoch in epochs) {
            val first = TabularCount.toEpochDay(HijriDate(1, 1, 1), epoch)
            val error = assertFailsWith<IllegalArgumentException> { TabularCount.toHijri(first - 1, epoch) }
            assertTrue("begins on epoch day $first" in error.message!!, error.message)
        }
    }

    @Test
    fun theThirtiethOfAMonthOf29DaysDoesNotExist() {
        val error = assertFailsWith<IllegalArgumentException> { TabularCount.toEpochDay(HijriDate(1, 2, 30), TabularCount.Epoch.Civil) }
        assertTrue("the month has 29 days" in error.message!!, error.message)
    }
}
