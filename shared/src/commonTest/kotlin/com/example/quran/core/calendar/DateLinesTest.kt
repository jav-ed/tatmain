package com.example.quran.core.calendar

import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.time.CalendarDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * A day told in both calendars, the calendar the reader put first leading: the Hijri date by default, the Gregorian one when chosen, both always there, and the Gregorian date alone
 * where the count has no Hijri date. Monday 12 October 2026 is 1 Jumada al-Ula 1448 by Umm al-Qura.
 */
class DateLinesTest {
    private val monday = CalendarDay(2026, 10, 12)
    private val hijri = HijriDate(1448, 5, 1)

    @Test
    fun theHijriDateLeadsByDefaultAndTheGregorianOneIsBesideIt() {
        assertEquals(DateLead.Hijri, CalendarSettings().lead)
        val lines = DateLines.of(monday, hijri, DateLead.Hijri)
        assertEquals("Monday", lines.weekday)
        assertEquals("1 Jumada al-Ula 1448", lines.lead)
        // The home sets the figure of the day large and the month with its year under it.
        assertEquals("1", lines.leadDay)
        assertEquals("Jumada al-Ula 1448", lines.leadRest)
        assertEquals("12 October 2026", lines.other)
        assertEquals("Monday, 1 Jumada al-Ula 1448", lines.headline)
    }

    @Test
    fun theGregorianDateLeadsWhereTheReaderPutItFirst() {
        val lines = DateLines.of(monday, hijri, DateLead.Gregorian)
        assertEquals("12 October 2026", lines.lead)
        assertEquals("12", lines.leadDay)
        assertEquals("October 2026", lines.leadRest)
        assertEquals("1 Jumada al-Ula 1448", lines.other)
        assertEquals("Monday, 12 October 2026", lines.headline)
    }

    @Test
    fun omittingTheGregorianYearKeepsTheHijriYearByDefault() {
        assertEquals("12 October", DateLines.of(monday, hijri, DateLead.Hijri, gregorianYear = false).other)
        assertEquals("12 October", DateLines.of(monday, hijri, DateLead.Gregorian, gregorianYear = false).lead)
        assertEquals("1 Jumada al-Ula 1448", DateLines.of(monday, hijri, DateLead.Gregorian, gregorianYear = false).other)
    }

    @Test
    fun overviewCanShowBothDatesWithoutYearsInEitherOrder() {
        val first = DateLines.of(monday, hijri, DateLead.Hijri, gregorianYear = false, hijriYear = false)
        val second = DateLines.of(monday, hijri, DateLead.Gregorian, gregorianYear = false, hijriYear = false)
        assertEquals("1 Jumada al-Ula", first.lead)
        assertEquals("12 October", first.other)
        assertEquals(first.lead, second.other)
        assertEquals(first.other, second.lead)
        val single = DateLines.of(monday, null, DateLead.Hijri, gregorianYear = false, hijriYear = false)
        assertEquals("12 October", single.lead)
        assertNull(single.other)
    }

    @Test
    fun whereTheCountHasNoHijriDateTheGregorianDateStandsAloneWhicheverLeads() {
        for (lead in DateLead.entries) {
            val lines = DateLines.of(monday, null, lead)
            assertEquals("12 October 2026", lines.lead, "$lead")
            assertNull(lines.other, "$lead")
        }
    }

    @Test
    fun theOtherCalendarOfTheLeadIsTheOtherOne() {
        assertEquals(DateLead.Gregorian, DateLead.Hijri.other)
        assertEquals(DateLead.Hijri, DateLead.Gregorian.other)
    }

    @Test
    fun theSettingsTellADayInTheReadersCountAndAdjustmentAndLead() {
        assertEquals("1 Jumada al-Ula 1448", CalendarSettings().dateLines(monday).lead)
        // A country that begins the months a day later has the 30th of Rabi' al-Thani on this day.
        assertEquals("30 Rabi' al-Thani 1448", CalendarSettings(adjustmentDays = -1).dateLines(monday).lead)
        assertEquals("12 October 2026", CalendarSettings(lead = DateLead.Gregorian).dateLines(monday).lead)
        val outside = CalendarSettings().dateLines(CalendarDay(1800, 1, 1))
        assertEquals("1 January 1800", outside.lead)
        assertNull(outside.other, "the Umm al-Qura table begins in 1300 AH, so 1800 has no Hijri date in it")
    }
}
