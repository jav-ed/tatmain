package com.example.quran.feature.calendar

import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.DayTiming
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.calendar.HijriMonth
import com.example.quran.core.calendar.count.UmmAlQuraTable
import com.example.quran.core.time.CalendarDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** What the pages are given: the month of the selected day, the move to the next month, the days that are coming, the year of days, and the count's own message where it cannot answer. */
class CalendarViewTest {
    // Sunday 11 October 2026 is the last day of Rabi' al-Thani 1448 by Umm al-Qura.
    private val today = CalendarDay(2026, 10, 11)
    private val defaults = CalendarSettings()

    private fun shown(day: CalendarDay = today, settings: CalendarSettings = defaults) = assertIs<MonthView.Shown>(CalendarView.monthOf(day, settings))

    @Test
    fun theMonthOfADayIsLaidOutAroundIt() {
        val view = shown()
        assertEquals(HijriMonth(1448, 4), view.grid.month)
        assertEquals(CalendarDay(2026, 9, 12), view.grid.first)
        assertEquals(today, view.grid.last)
        assertTrue(view.hasPrevious && view.hasNext)
        assertTrue(view.special.isEmpty(), "Rabi' al-Thani has no day that matters")
    }

    @Test
    fun theAdjustmentMovesTheMonthAWholeDay() {
        assertEquals(HijriMonth(1448, 5), shown(settings = defaults.copy(adjustmentDays = 1)).grid.month)
        assertEquals(CalendarDay(2026, 9, 13), shown(settings = defaults.copy(adjustmentDays = -1)).grid.first)
    }

    @Test
    fun aDayBeforeTheTableGetsTheMessageOfTheCountAndNoMonth() {
        val view = assertIs<MonthView.Unavailable>(CalendarView.monthOf(CalendarDay(1800, 1, 1), defaults))
        assertTrue("1300 to 1600" in view.message && "Wednesday 1 January 1800" in view.message, view.message)
        assertTrue("Day -" !in view.message, "the reader is not told a day number of the converter")
        assertIs<MonthView.Shown>(CalendarView.monthOf(CalendarDay(1800, 1, 1), defaults.copy(count = HijriCount.TabularCivil)))
    }

    @Test
    fun turningToAnotherMonthKeepsTheNumberOfTheDayAndGoesToTodayWhereItIs() {
        val month = shown().grid.month
        val seventh = shown().grid.days[6].gregorian
        val next = CalendarView.dayIn(month.next(), seventh, today, defaults)
        assertEquals(7, assertNotNull(shown(next).grid.cellOf(next)).hijri.day)
        assertEquals(today, CalendarView.dayIn(month, next, today, defaults), "today is in Rabi' al-Thani")
        // A month of 29 days has no 30th: the last day stands for it.
        val short = generateSequence(month.next()) { it.next() }.first { CalendarView.show(it, defaults).grid.days.size == 29 }
        assertEquals(CalendarView.show(short, defaults).grid.last, CalendarView.dayIn(short, today, today, defaults), "today is the 30th")
    }

    @Test
    fun theArrowsStopAtTheEdgesOfTheCount() {
        val firstDay = CalendarDay.fromEpochDay(UmmAlQuraTable.START_EPOCH_DAYS.first().toLong())
        val first = shown(firstDay)
        assertEquals(HijriMonth(1300, 1), first.grid.month)
        assertFalse(first.hasPrevious)
        assertTrue(first.hasNext)
        val civil = defaults.copy(count = HijriCount.TabularCivil)
        assertTrue(shown(CalendarDay(1800, 1, 1), civil).hasPrevious)
    }

    @Test
    fun theComingDaysBeginWithTheNearest() {
        val view = assertIs<ComingView.Shown>(CalendarView.comingFrom(today, defaults))
        assertEquals(CalendarView.COMING_COUNT, view.days.size)
        assertEquals("Laylat al-Raghaib", view.days.first().day.name)
        assertEquals(DayTiming.Upcoming(61), view.days.first().timing(today))
    }

    @Test
    fun theComingDaysOfADayTheCountCannotAnswerAreItsMessage() {
        val view = assertIs<ComingView.Unavailable>(CalendarView.comingFrom(CalendarDay(1800, 1, 1), defaults))
        assertTrue("1300 to 1600" in view.message, view.message)
    }

    @Test
    fun aYearOfDaysOpensOnTheYearOfTodayAndMovesWithinTheCount() {
        val now = assertIs<YearView.Shown>(CalendarView.yearOf(null, today, defaults))
        assertEquals(1448, now.year)
        assertEquals(16, now.entries.size)
        assertEquals(CalendarDay(2026, 6, 16), now.first)
        assertTrue(now.hasPrevious && now.hasNext)
        assertEquals(1449, assertIs<YearView.Shown>(CalendarView.yearOf(1449, today, defaults)).year)
        assertFalse(assertIs<YearView.Shown>(CalendarView.yearOf(1300, today, defaults)).hasPrevious)
        assertFalse(assertIs<YearView.Shown>(CalendarView.yearOf(1600, today, defaults)).hasNext)
        assertFailsWith<IllegalArgumentException> { CalendarView.yearOf(1299, today, defaults) }
        assertTrue("1300 to 1600" in assertIs<YearView.Unavailable>(CalendarView.yearOf(null, CalendarDay(1800, 1, 1), defaults)).message)
    }

    @Test
    fun theLineOfTheSettingsPageSaysWhatTodayIsInTheCountAsItIsNow() {
        assertEquals("Today is 30 Rabi' al-Thani 1448 in this count.", CalendarView.todayLine(today, defaults))
        assertEquals("Today is 29 Rabi' al-Thani 1448 in this count.", CalendarView.todayLine(today, defaults.copy(adjustmentDays = -1)))
        assertTrue("1300 to 1600" in CalendarView.todayLine(CalendarDay(1800, 1, 1), defaults))
    }
}
