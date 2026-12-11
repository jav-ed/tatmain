package com.example.quran.core.calendar

import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.calendar.count.HijriWitnessFixture
import com.example.quran.core.calendar.count.HijriWitnessLine
import com.example.quran.core.time.CalendarDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The month as the page draws it: the first day is where the witnesses put it, the weeks follow the day the reader's weeks begin on, and the edges of each count are hard errors. */
class MonthGridTest {
    private val witnesses = HijriWitnessLine.parse(HijriWitnessFixture.ummAlQura).filter { it.hijri.day == 1 && it.hijri.year in 1420..1450 }

    private fun grid(year: Int, month: Int, count: HijriCount = HijriCount.UmmAlQura, adjustment: Int = 0, weekStart: WeekStart = WeekStart.Monday) =
        MonthGrid.of(HijriMonth(year, month), count, adjustment, weekStart)

    @Test
    fun theFirstDayOfEveryMonthIsTheDayTheWitnessesGive() {
        assertTrue(witnesses.size > 300, "the fixture holds the first day of the months of 1420 to 1450")
        for (witness in witnesses) {
            val month = grid(witness.hijri.year, witness.hijri.month)
            assertEquals(witness.gregorian, month.first, "${witness.hijri}")
        }
    }

    @Test
    fun aMonthEndsTheDayBeforeTheNextOneBegins() {
        for (witness in witnesses.zipWithNext().filter { (a, b) -> HijriMonth(a.hijri.year, a.hijri.month).next() == HijriMonth(b.hijri.year, b.hijri.month) }) {
            val month = grid(witness.first.hijri.year, witness.first.hijri.month)
            assertEquals(witness.second.gregorian.plusDays(-1), month.last)
            assertEquals(month.days.size, (month.last.epochDay - month.first.epochDay).toInt() + 1)
        }
    }

    @Test
    fun theWeeksBeginOnTheDayTheReaderChose() {
        // 1 Ramadan 1447 is Wednesday 18 February 2026.
        val ramadan = grid(1447, 9, weekStart = WeekStart.Monday)
        assertEquals(CalendarDay(2026, 2, 18), ramadan.first)
        assertEquals(2, ramadan.blanksBefore, "Monday and Tuesday come before the Wednesday")
        assertEquals(3, grid(1447, 9, weekStart = WeekStart.Sunday).blanksBefore)
        assertEquals(4, grid(1447, 9, weekStart = WeekStart.Saturday).blanksBefore)
    }

    @Test
    fun theWeeksAreSevenPlacesWideAndHoldEveryDayOnceInOrder() {
        for (weekStart in WeekStart.entries) {
            val month = grid(1447, 9, weekStart = weekStart)
            assertTrue(month.weeks.all { it.size == 7 })
            val cells = month.weeks.flatten().filterNotNull()
            assertEquals(month.days, cells)
            // The column of the first day is the number of days since the week began.
            assertEquals(month.blanksBefore, month.weeks.first().indexOfFirst { it != null })
            // A week that holds the first of the month is not empty and the last row is not an empty week.
            assertTrue(month.weeks.last().any { it != null })
        }
    }

    @Test
    fun theAdjustmentMovesTheMonthOnTheGregorianCalendarAndNotTheDaysOfIt() {
        val asCounted = grid(1447, 9)
        val later = grid(1447, 9, adjustment = -1)
        assertEquals(asCounted.first.plusDays(1), later.first)
        assertEquals(asCounted.days.map { it.hijri }, later.days.map { it.hijri })
        assertEquals(asCounted.first.plusDays(-1), grid(1447, 9, adjustment = 1).first)
    }

    @Test
    fun theTabularCountsGiveMonthsOf29And30DaysAndTheAstronomicalOneIsADayFurtherOn() {
        val civil = grid(1447, 9, HijriCount.TabularCivil)
        val astronomical = grid(1447, 9, HijriCount.TabularAstronomical)
        assertEquals(civil.first.plusDays(-1), astronomical.first)
        assertTrue(civil.days.size in 29..30)
        assertTrue(civil.days.all { it.confirmed })
    }

    @Test
    fun aDayOfUmmAlQuraOutsideTheConfirmedYearsIsMarkedNotConfirmed() {
        assertTrue(grid(1447, 9).days.all { it.confirmed })
        assertTrue(grid(1419, 9).days.none { it.confirmed })
        assertTrue(grid(1451, 1).days.none { it.confirmed })
        assertTrue(grid(1419, 9, HijriCount.TabularCivil).days.all { it.confirmed }, "the tabular counts are exact to their rule")
    }

    @Test
    fun cellOfFindsADayOfTheMonthAndNothingElse() {
        val month = grid(1447, 9)
        assertEquals(HijriDate(1447, 9, 3), month.cellOf(CalendarDay(2026, 2, 20))?.hijri)
        assertNull(month.cellOf(CalendarDay(2026, 2, 17)))
        assertNotNull(month.cellOf(month.last))
        assertNull(month.cellOf(month.last.plusDays(1)))
    }

    @Test
    fun monthOfAGregorianDayFollowsTheCountAndTheAdjustment() {
        // 30 Rabi' al-Thani 1448 is Sunday 11 October 2026 by Umm al-Qura, the next day begins Jumada al-Ula.
        val sunday = CalendarDay(2026, 10, 11)
        assertEquals(HijriMonth(1448, 4), MonthGrid.monthOf(sunday, HijriCount.UmmAlQura, 0))
        assertEquals(HijriMonth(1448, 5), MonthGrid.monthOf(sunday, HijriCount.UmmAlQura, 1))
        assertEquals("Rabi' al-Thani 1448", HijriMonth(1448, 4).toString())
    }

    @Test
    fun theMonthsTheCountCannotAnswerAreRefusedWithTheRange() {
        assertTrue(MonthGrid.canShow(HijriMonth(1300, 1), HijriCount.UmmAlQura))
        assertFalse(MonthGrid.canShow(HijriMonth(1299, 12), HijriCount.UmmAlQura))
        assertFalse(MonthGrid.canShow(HijriMonth(1601, 1), HijriCount.UmmAlQura))
        assertTrue(MonthGrid.canShow(HijriMonth(1601, 1), HijriCount.TabularCivil))
        assertFalse(MonthGrid.canShow(HijriMonth(3001, 1), HijriCount.TabularCivil))
        val message = assertFailsWith<IllegalArgumentException> { grid(1299, 12) }.message.orEmpty()
        assertTrue("1300 to 1600" in message, message)
    }

    @Test
    fun hijriMonthsWalkForwardAndBackAcrossTheYear() {
        assertEquals(HijriMonth(1448, 1), HijriMonth(1447, 12).next())
        assertEquals(HijriMonth(1447, 12), HijriMonth(1448, 1).previous())
        assertTrue(HijriMonth(1447, 12) < HijriMonth(1448, 1))
        assertFailsWith<IllegalArgumentException> { HijriMonth(1447, 13) }
    }
}
