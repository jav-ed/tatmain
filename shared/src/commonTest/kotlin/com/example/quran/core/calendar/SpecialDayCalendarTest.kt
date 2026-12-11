package com.example.quran.core.calendar

import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.calendar.count.HijriWitnessFixture
import com.example.quran.core.calendar.count.HijriWitnessLine
import com.example.quran.core.time.CalendarDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The special days laid on a year, on the days that are coming and on a month, checked against the first days of the months the witnesses give. */
class SpecialDayCalendarTest {
    private fun start(year: Int, month: Int): CalendarDay =
        HijriWitnessLine.parse(HijriWitnessFixture.ummAlQura).single { it.hijri == HijriDate(year, month, 1) }.gregorian

    private fun named(entries: List<SpecialDayInYear>, name: String) = entries.single { it.day.name == name }

    @Test
    fun aYearHoldsEverySpecialDayInTheOrderOfItsFirstDate() {
        val year = SpecialDayCalendar.ofYear(1447, HijriCount.UmmAlQura, 0)
        assertEquals(SpecialDays.all.map { it.name }.toSet(), year.map { it.day.name }.toSet())
        assertEquals(year.map { it.first }.sorted(), year.map { it.first })
        assertEquals("Islamic New Year", year.first().day.name)
        assertEquals(start(1447, 1), year.first().first)
        assertEquals(start(1447, 9), named(year, "Ramadan begins").first)
        assertEquals(5, named(year, "Laylat al-Qadr").dates.size, "every date the sources give is there")
        assertEquals(6, named(year, "Hajj").dates.size)
        assertEquals(8, named(year, "Hajj").firstHijriDay)
        // The last Friday has no day of its own in the rule: the figure is read from its date, 25 days after the first of Ramadan or more.
        val lastFriday = named(year, "Jumu'atul-Wida")
        assertEquals((lastFriday.first.epochDay - start(1447, 9).epochDay).toInt() + 1, lastFriday.firstHijriDay)
    }

    @Test
    fun theTimingSaysPassedTodayOrDaysLeft() {
        val ramadan = named(SpecialDayCalendar.ofYear(1447, HijriCount.UmmAlQura, 0), "Ramadan begins")
        val first = start(1447, 9)
        assertEquals(DayTiming.Upcoming(5), ramadan.timing(first.plusDays(-5)))
        assertEquals(DayTiming.Today, ramadan.timing(first))
        assertEquals(DayTiming.Passed, ramadan.timing(first.plusDays(1)))
    }

    @Test
    fun aDayWithManyDatesIsTodayOnEachOfThemAndUpcomingBetween() {
        val qadr = named(SpecialDayCalendar.ofYear(1447, HijriCount.UmmAlQura, 0), "Laylat al-Qadr")
        val ramadan = start(1447, 9)
        assertEquals(DayTiming.Upcoming(1), qadr.timing(ramadan.plusDays(19)))
        assertEquals(DayTiming.Today, qadr.timing(ramadan.plusDays(20)))
        assertEquals(DayTiming.Upcoming(1), qadr.timing(ramadan.plusDays(21)), "between two dates the next one is a day away")
        assertEquals(DayTiming.Passed, qadr.timing(ramadan.plusDays(29)))
    }

    @Test
    fun theComingDaysBeginWithTheNearestAndNeverShowOneThatIsOver() {
        val today = start(1447, 9).plusDays(-5)
        val coming = SpecialDayCalendar.coming(today, HijriCount.UmmAlQura, 0, limit = 4)
        assertEquals(4, coming.size)
        assertEquals("Ramadan begins", coming.first().day.name)
        assertTrue(coming.all { it.timing(today) !is DayTiming.Passed })
        assertEquals(coming.map { it.nextDate(today) }.sortedBy { it!!.epochDay }, coming.map { it.nextDate(today) })
    }

    @Test
    fun aDayThatIsTodayComesFirstAndAStretchThatHasBegunIsStillToday() {
        val eid = start(1447, 12).plusDays(9)
        val coming = SpecialDayCalendar.coming(eid, HijriCount.UmmAlQura, 0, limit = 3)
        assertEquals(setOf("Hajj", "Eid al-Adha"), coming.take(2).map { it.day.name }.toSet())
        assertTrue(coming.take(2).all { it.timing(eid) == DayTiming.Today })
    }

    @Test
    fun afterTheLastDayOfTheYearTheListContinuesWithTheNextYear() {
        val lateInTheYear = start(1448, 1).plusDays(-3)
        val coming = SpecialDayCalendar.coming(lateInTheYear, HijriCount.UmmAlQura, 0, limit = 2)
        assertEquals("Islamic New Year", coming.first().day.name)
        assertEquals(1448, coming.first().year)
        assertEquals(DayTiming.Upcoming(3), coming.first().timing(lateInTheYear))
    }

    @Test
    fun theAdjustmentMovesTheComingDaysAndTheirCountdown() {
        val today = start(1447, 9).plusDays(-5)
        val later = SpecialDayCalendar.coming(today, HijriCount.UmmAlQura, -1, limit = 1).single()
        assertEquals("Ramadan begins", later.day.name)
        assertEquals(DayTiming.Upcoming(6), later.timing(today), "a country that begins a day after the count is a day further away")
    }

    @Test
    fun theLastYearOfTheTableHasNoNextYearAndStillAnswers() {
        val inTheLastYear = SpecialDayCalendar.ofYear(1600, HijriCount.UmmAlQura, 0).last().last
        val coming = SpecialDayCalendar.coming(inTheLastYear.plusDays(-1), HijriCount.UmmAlQura, 0, limit = 50)
        assertTrue(coming.isNotEmpty())
        assertTrue(coming.all { it.year == 1600 })
    }

    @Test
    fun aYearOutsideTheCountIsRefusedWithTheRangeAndALimitOfZeroIsABug() {
        val message = assertFailsWith<IllegalArgumentException> { SpecialDayCalendar.ofYear(1299, HijriCount.UmmAlQura, 0) }.message.orEmpty()
        assertTrue("1300 to 1600" in message, message)
        assertFailsWith<IllegalArgumentException> { SpecialDayCalendar.coming(CalendarDay(2026, 10, 11), HijriCount.UmmAlQura, 0, limit = 0) }
    }

    @Test
    fun aMonthMapsEachGregorianDayToTheSpecialDaysOnIt() {
        val ramadan = SpecialDayCalendar.inMonth(HijriMonth(1447, 9), HijriCount.UmmAlQura, 0)
        val first = start(1447, 9)
        assertEquals(listOf("Ramadan begins"), ramadan.getValue(first).map { it.name })
        assertEquals(listOf("Laylat al-Qadr"), ramadan.getValue(first.plusDays(22)).map { it.name })
        assertTrue(ramadan.keys.all { it >= first && it < start(1447, 10) })
        assertTrue(ramadan.values.flatten().any { it.name == "Jumu'atul-Wida" })
        assertTrue(SpecialDayCalendar.inMonth(HijriMonth(1447, 6), HijriCount.UmmAlQura, 0).isEmpty(), "Jumada al-Akhirah has no day in the list")
    }
}
