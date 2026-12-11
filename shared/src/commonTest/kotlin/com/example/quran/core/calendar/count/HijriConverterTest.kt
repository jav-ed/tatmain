package com.example.quran.core.calendar.count

import com.example.quran.core.time.CalendarDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The converter against independent witnesses ([HijriWitnessFixture]: Aladhan's conversion, and ICU's for the astronomical count Aladhan does not have), in both directions, and
 * its own rules: the reader's adjustment, the confirmed flag and the hard errors. The Umm al-Qura count is stated only where the sources agree, 1420 to 1450 AH
 * (Project_Manag/Docs/Calendar/calculations.md).
 */
class HijriConverterTest {
    private val ummAlQura = HijriWitnessLine.parse(HijriWitnessFixture.ummAlQura)
    private val tabularCivil = HijriWitnessLine.parse(HijriWitnessFixture.tabularCivil)
    private val tabularAstronomical = HijriWitnessLine.parse(HijriWitnessFixture.tabularAstronomical)

    @Test
    fun ummAlQuraEqualsAladhanOnEveryMonthStartOfThe372MonthsOf1420To1450() {
        val confirmedStarts = ummAlQura.filter { it.hijri.day == 1 && it.hijri.year in 1420..1450 }
        assertEquals(372, confirmedStarts.size, "the fixture should hold every month start of 1420 to 1450")
        for (line in confirmedStarts) {
            assertEquals(HijriDay(line.hijri, confirmed = true), HijriConverter.toHijri(line.gregorian, HijriCount.UmmAlQura), "${line.gregorian} to Hijri")
            assertEquals(line.gregorian, HijriConverter.toGregorian(line.hijri, HijriCount.UmmAlQura), "${line.hijri} to Gregorian")
        }
    }

    @Test
    fun ummAlQuraEqualsAladhanOnEveryDayThatTheFixtureHolds() {
        for (line in ummAlQura.filter { it.hijri.year in 1420..1450 }) {
            assertEquals(line.hijri, HijriConverter.toHijri(line.gregorian, HijriCount.UmmAlQura).date, "${line.gregorian}")
        }
    }

    @Test
    fun theDaysBetweenTheMonthStartsFollowByCounting() {
        // The fixture keeps month starts, so the length of each month is the distance to the next start: ours must give the same.
        val starts = ummAlQura.filter { it.hijri.day == 1 && it.hijri.year in 1420..1450 }
        for ((from, to) in starts.zipWithNext()) {
            assertEquals((to.gregorian.epochDay - from.gregorian.epochDay).toInt(), HijriConverter.monthLength(from.hijri.year, from.hijri.month, HijriCount.UmmAlQura), "length of ${from.hijri}")
        }
    }

    @Test
    fun aDayOutsideTheConfirmedYearsIsAnsweredButMarkedNotConfirmed() {
        val dayBefore = HijriConverter.toHijri(CalendarDay(1999, 4, 16), HijriCount.UmmAlQura)
        assertEquals(1419, dayBefore.date.year)
        assertFalse(dayBefore.confirmed)
        val firstConfirmed = HijriConverter.toHijri(CalendarDay(1999, 4, 17), HijriCount.UmmAlQura)
        assertEquals(HijriDate(1420, 1, 1), firstConfirmed.date)
        assertTrue(firstConfirmed.confirmed)
        val lastConfirmed = HijriConverter.toHijri(CalendarDay(2029, 5, 13), HijriCount.UmmAlQura)
        assertTrue(lastConfirmed.confirmed)
        val firstAfter = HijriConverter.toHijri(CalendarDay(2029, 5, 14), HijriCount.UmmAlQura)
        assertEquals(HijriDate(1451, 1, 1), firstAfter.date)
        assertFalse(firstAfter.confirmed)
    }

    @Test
    fun aDayBeyondTheTableStopsWithAMessageInsteadOfAGuess() {
        val error = assertFailsWith<IllegalArgumentException> { HijriConverter.toHijri(CalendarDay(2500, 1, 1), HijriCount.UmmAlQura) }
        assertTrue("1300 to 1600" in error.message!!, error.message)
    }

    @Test
    fun theCivilTabularCountEqualsAladhanAndIcuOnEveryDayTheFixtureHolds() = assertTabularEquals(HijriCount.TabularCivil, tabularCivil)

    @Test
    fun theAstronomicalTabularCountEqualsIcuOnEveryDayTheFixtureHolds() = assertTabularEquals(HijriCount.TabularAstronomical, tabularAstronomical)

    @Test
    fun theAstronomicalCountIsTheCivilCountOfTheNextDay() {
        // Its epoch is a day earlier, so every day is one day further into the count: the Hijri date of today is the civil date of tomorrow.
        for (line in tabularCivil) {
            assertEquals(
                HijriConverter.toHijri(line.gregorian.plusDays(1), HijriCount.TabularCivil).date,
                HijriConverter.toHijri(line.gregorian, HijriCount.TabularAstronomical).date,
                "${line.gregorian}",
            )
        }
    }

    private fun assertTabularEquals(count: HijriCount, lines: List<HijriWitnessLine>) {
        assertTrue(lines.size > 1_000, "the fixture of $count holds only ${lines.size} lines")
        for (line in lines) {
            assertEquals(HijriDay(line.hijri, confirmed = true), HijriConverter.toHijri(line.gregorian, count), "$count: ${line.gregorian} to Hijri")
            assertEquals(line.gregorian, HijriConverter.toGregorian(line.hijri, count), "$count: ${line.hijri} to Gregorian")
        }
    }

    @Test
    fun theTabularCountsNeverEndAndAreAlwaysConfirmedToTheirRule() {
        val day = CalendarDay(2500, 1, 1)
        for (count in listOf(HijriCount.TabularCivil, HijriCount.TabularAstronomical)) {
            val hijri = HijriConverter.toHijri(day, count)
            assertTrue(hijri.confirmed)
            assertEquals(day, HijriConverter.toGregorian(hijri.date, count))
        }
    }

    @Test
    fun theAdjustmentMovesTheHijriDateForwardAndNeverTheGregorianDay() {
        val day = CalendarDay(2026, 2, 17)
        for (count in HijriCount.entries) {
            for (adjustment in -2..2) {
                val adjusted = HijriConverter.toHijri(day, count, adjustment)
                assertEquals(HijriConverter.toHijri(day.plusDays(adjustment), count, 0), adjusted, "$count with $adjustment")
                // Back again: the adjusted Hijri date is the one of the very same Gregorian day.
                assertEquals(day, HijriConverter.toGregorian(adjusted.date, count, adjustment), "$count with $adjustment, back")
            }
        }
    }

    @Test
    fun aReaderWhoseCountryBeginsTheMonthADayLaterNeedsMinusOne() {
        val start = HijriConverter.toGregorian(HijriDate(1447, 9, 1), HijriCount.UmmAlQura)
        // With -1 the first of Ramadan falls a day after the table's first day.
        assertEquals(start.plusDays(1), HijriConverter.toGregorian(HijriDate(1447, 9, 1), HijriCount.UmmAlQura, adjustmentDays = -1))
        assertEquals(HijriDate(1447, 8, HijriConverter.monthLength(1447, 8, HijriCount.UmmAlQura)), HijriConverter.toHijri(start, HijriCount.UmmAlQura, adjustmentDays = -1).date)
    }

    @Test
    fun anAdjustmentOfMoreThanTwoDaysIsAHardError() {
        for (adjustment in listOf(-3, 3)) {
            val error = assertFailsWith<IllegalArgumentException> { HijriConverter.toHijri(CalendarDay(2026, 1, 1), HijriCount.UmmAlQura, adjustment) }
            assertTrue("at most 2 days" in error.message!!, error.message)
            assertFailsWith<IllegalArgumentException> { HijriConverter.toGregorian(HijriDate(1447, 1, 1), HijriCount.UmmAlQura, adjustment) }
        }
    }

    @Test
    fun aHijriDateThatCannotExistIsRefusedWithItsReason() {
        assertTrue("month 13" in assertFailsWith<IllegalArgumentException> { HijriDate(1447, 13, 1) }.message!!)
        assertTrue("Day 31" in assertFailsWith<IllegalArgumentException> { HijriDate(1447, 1, 31) }.message!!)
        assertTrue("year 0" in assertFailsWith<IllegalArgumentException> { HijriDate(0, 1, 1) }.message!!)
    }

    @Test
    fun aDateIsSaidWithItsMonthName() {
        assertEquals("26 Rabi' al-Thani 1448", HijriDate(1448, 4, 26).toString())
        assertEquals(listOf("Muharram", "Ramadan", "Dhul Hijjah"), listOf(1, 9, 12).map { HijriDate(1447, it, 1).monthName })
        assertEquals(12, HijriDate.MONTH_NAMES.size)
    }

    @Test
    fun theCountsSayWhetherTheyCanAnswerADayBeforeTheyAreAskedTo() {
        val first = CalendarDay.fromEpochDay(UmmAlQuraTable.START_EPOCH_DAYS.first().toLong())
        val lastYear = UmmAlQuraTable.LAST_YEAR
        val last = HijriConverter.toGregorian(HijriDate(lastYear, 12, HijriConverter.monthLength(lastYear, 12, HijriCount.UmmAlQura)), HijriCount.UmmAlQura)
        assertTrue(HijriConverter.canAnswer(first, HijriCount.UmmAlQura))
        assertFalse(HijriConverter.canAnswer(first.plusDays(-1), HijriCount.UmmAlQura))
        assertTrue(HijriConverter.canAnswer(last, HijriCount.UmmAlQura))
        assertFalse(HijriConverter.canAnswer(last.plusDays(1), HijriCount.UmmAlQura))
        // The adjustment moves the edge with the day: the day the count gives for tomorrow is the one the table needs.
        assertTrue(HijriConverter.canAnswer(first.plusDays(-1), HijriCount.UmmAlQura, adjustmentDays = 1))
        assertFalse(HijriConverter.canAnswer(first, HijriCount.UmmAlQura, adjustmentDays = -1))
        // What canAnswer says no to is what toHijri refuses, and what it says yes to is answered.
        assertFailsWith<IllegalArgumentException> { HijriConverter.toHijri(first.plusDays(-1), HijriCount.UmmAlQura) }
        assertEquals(HijriDate(UmmAlQuraTable.FIRST_YEAR, 1, 1), HijriConverter.toHijri(first, HijriCount.UmmAlQura).date)
    }

    @Test
    fun theTabularCountsAnswerFromTheirFirstDayOnAndTheAstronomicalOneBeginsADayEarlier() {
        val civilFirst = HijriConverter.toGregorian(HijriDate(1, 1, 1), HijriCount.TabularCivil)
        val astronomicalFirst = HijriConverter.toGregorian(HijriDate(1, 1, 1), HijriCount.TabularAstronomical)
        assertEquals(civilFirst.plusDays(-1), astronomicalFirst)
        assertTrue(HijriConverter.canAnswer(civilFirst, HijriCount.TabularCivil))
        assertFalse(HijriConverter.canAnswer(civilFirst.plusDays(-1), HijriCount.TabularCivil))
        assertTrue(HijriConverter.canAnswer(astronomicalFirst, HijriCount.TabularAstronomical))
        assertFalse(HijriConverter.canAnswer(astronomicalFirst.plusDays(-1), HijriCount.TabularAstronomical))
        assertTrue(HijriConverter.canAnswer(CalendarDay(4000, 1, 1), HijriCount.TabularCivil), "a tabular count has no end")
        assertFailsWith<IllegalArgumentException> { HijriConverter.canAnswer(civilFirst, HijriCount.TabularCivil, adjustmentDays = 3) }
    }

    @Test
    fun thePagesOfTheCalendarOpenTheYearsTheCountCanStateAndNoOthers() {
        assertEquals(UmmAlQuraTable.FIRST_YEAR, HijriConverter.firstYear(HijriCount.UmmAlQura))
        assertEquals(UmmAlQuraTable.LAST_YEAR, HijriConverter.lastYear(HijriCount.UmmAlQura))
        assertEquals(1, HijriConverter.firstYear(HijriCount.TabularCivil))
        assertEquals(HijriConverter.TABULAR_LAST_PAGE_YEAR, HijriConverter.lastYear(HijriCount.TabularAstronomical))
        assertTrue(HijriConverter.isConfirmed(1447, HijriCount.UmmAlQura))
        assertFalse(HijriConverter.isConfirmed(1419, HijriCount.UmmAlQura))
        assertFalse(HijriConverter.isConfirmed(1451, HijriCount.UmmAlQura))
        assertTrue(HijriConverter.isConfirmed(1451, HijriCount.TabularCivil))
    }
}
