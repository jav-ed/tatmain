package com.example.quran.core.calendar

import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.calendar.count.HijriWitnessFixture
import com.example.quran.core.calendar.count.HijriWitnessLine
import com.example.quran.core.time.CalendarDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The special days land on the Gregorian days of the count, the last Friday of Ramadan is a Friday inside Ramadan, and a date a month does not have is left out. */
class SpecialDaysTest {
    private val year = 1447
    private fun named(name: String) = SpecialDays.all.single { it.name == name }
    private fun fixtureStart(month: Int): CalendarDay =
        HijriWitnessLine.parse(HijriWitnessFixture.ummAlQura).single { it.hijri == HijriDate(year, month, 1) }.gregorian

    @Test
    fun ramadanBeginsAndEidAlFitrComesOnTheDayAladhanGivesForTheFirstOfThoseMonths() {
        assertEquals(listOf(fixtureStart(9)), named("Ramadan begins").occurrences(year, HijriCount.UmmAlQura))
        assertEquals(listOf(fixtureStart(10)), named("Eid al-Fitr").occurrences(year, HijriCount.UmmAlQura))
    }

    @Test
    fun theDaysOfDhulHijjahFollowEachOther() {
        val start = fixtureStart(12)
        assertEquals(listOf(start.plusDays(8)), named("Day of Arafah").occurrences(year, HijriCount.UmmAlQura))
        assertEquals(listOf(start.plusDays(9)), named("Eid al-Adha").occurrences(year, HijriCount.UmmAlQura))
        assertEquals((7..12).map { start.plusDays(it) }, named("Hajj").occurrences(year, HijriCount.UmmAlQura))
    }

    @Test
    fun aDayThatSourcesDisagreeOnGivesAllItsDates() {
        val ramadan = fixtureStart(9)
        assertEquals(listOf(20, 22, 24, 26, 28).map { ramadan.plusDays(it) }, named("Laylat al-Qadr").occurrences(year, HijriCount.UmmAlQura))
        val rajab = HijriWitnessLine.parse(HijriWitnessFixture.ummAlQura).single { it.hijri == HijriDate(year, 7, 1) }.gregorian
        assertEquals(listOf(25, 26).map { rajab.plusDays(it) }, named("Laylat al-Mi'raj (Isra and Mi'raj)").occurrences(year, HijriCount.UmmAlQura))
    }

    @Test
    fun theLastFridayOfRamadanIsAFridayInTheLastWeekOfTheMonth() {
        for (count in HijriCount.entries) {
            for (adjustment in -2..2) {
                val (friday) = named("Jumu'atul-Wida").occurrences(year, count, adjustment)
                assertEquals(5, friday.dayOfWeek, "$count $adjustment")
                val hijri = HijriConverter.toHijri(friday, count, adjustment).date
                assertEquals(9, hijri.month, "$count $adjustment: $friday is $hijri")
                assertTrue(hijri.day >= HijriConverter.monthLength(year, 9, count) - 6, "$count $adjustment: $hijri is not in the last week")
            }
        }
    }

    @Test
    fun theAdjustmentMovesEveryDay() {
        for (special in SpecialDays.all) {
            val table = special.occurrences(year, HijriCount.UmmAlQura, 0)
            val later = special.occurrences(year, HijriCount.UmmAlQura, -1)
            if (special.rule is SpecialDay.Rule.LastFridayOf) continue
            assertEquals(table.map { it.plusDays(1) }, later, special.name)
        }
    }

    @Test
    fun aDateThatTheMonthDoesNotHaveIsLeftOut() {
        val rule = SpecialDay({ "Test day" }, SpecialDay.Rule.OneOf(month = 1, days = listOf(29, 30)))
        for (count in HijriCount.entries) {
            val expected = HijriConverter.monthLength(year, 1, count) - 28
            assertEquals(expected, rule.occurrences(year, count).size, "$count")
        }
    }

    @Test
    fun everySpecialDayHasAMonthOfTheCalendarAndDaysOfThatMonth() {
        for (special in SpecialDays.all) {
            val (month, days) = when (val rule = special.rule) {
                is SpecialDay.Rule.OnDay -> rule.month to listOf(rule.day)
                is SpecialDay.Rule.OneOf -> rule.month to rule.days
                is SpecialDay.Rule.Range -> rule.month to listOf(rule.firstDay, rule.lastDay)
                is SpecialDay.Rule.LastFridayOf -> rule.month to emptyList()
            }
            assertTrue(month in 1..12 && days.all { it in 1..29 }, "${special.name}: month $month, days $days")
        }
    }
}
