package com.example.quran.core.prayer.schedule

import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.DateLead
import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.calendar.HijriMonth
import com.example.quran.core.prayer.PolarChoice
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.FakeZonedClock
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The month table without a screen. The times themselves are proven against Adhan in the core; here the table must be the same numbers the page of one day gives, because both ask
 * the same function, and it must say why a day has no times instead of showing a made up one.
 */
class PrayerMonthTest {
    private val clock = FakeZonedClock(0)
    private val makkah = PrayerSettings(place = PrayerPlace("Makkah", "Saudi Arabia", Coordinates(21.4225, 39.8262), "Asia/Riyadh"), method = CalculationMethod.UmmAlQura)

    private fun ready(settings: PrayerSettings, year: Int, month: Int) = assertIs<MonthOutlook.Ready>(prayerMonth(settings, clock, year, month))

    private val ummAlQura = CalendarSettings()
    private val gregorianFirst = CalendarSettings(lead = DateLead.Gregorian)

    @Test
    fun aMonthHasARowForEveryDayOfIt() {
        assertEquals(31, ready(makkah, 2026, 10).days.size)
        assertEquals(28, ready(makkah, 2026, 2).days.size)
        assertEquals(29, ready(makkah, 2028, 2).days.size)
        assertEquals((1..31).toList(), ready(makkah, 2026, 10).days.map { it.day.day })
    }

    @Test
    fun everyDayOfTheTableIsTheSameAsThePageOfThatDay() {
        val month = ready(makkah, 2026, 10)
        for (number in listOf(1, 9, 12, 31)) {
            val row = assertIs<MonthDay.Times>(month.days[number - 1])
            // Nine o'clock UTC is noon in Makkah: the wall date there is the date of the row.
            val page = assertIs<PrayerOutlook.Ready>(prayerOutlook(makkah, clock, Instant.parse("2026-10-%02dT09:00:00Z".format(number)).epochSecond))
            assertEquals(page.times, row.times, "day $number")
        }
    }

    @Test
    fun theSixTimesComeInTheOrderOfTheClockAndTheDayCarriesTheReadersHijriDate() {
        val row = assertIs<MonthDay.Times>(ready(makkah, 2026, 10).days[11])
        assertEquals(listOf(Prayer.FAJR, Prayer.SUNRISE, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA), row.times.map { it.prayer })
        assertEquals(row.times.sortedBy { it.utcSeconds }, row.times)
        assertEquals("1 Jumada al-Ula 1448", row.hijri!!.date.toString())
    }

    @Test
    fun aMissingChoiceIsAskedForAndNothingIsMadeUp() {
        assertEquals(MonthOutlook.NotSet(needsPlace = true, needsMethod = true), prayerMonth(PrayerSettings(), clock, 2026, 10))
        assertEquals(MonthOutlook.NotSet(needsPlace = false, needsMethod = true), prayerMonth(PrayerSettings(place = makkah.place), clock, 2026, 10))
    }

    @Test
    fun ishaOfTheMakkahMethodIsLongerInRamadanAndOnlyThen() {
        // Ramadan 1447 began on 18 February 2026 by Umm al-Qura.
        val ramadan = assertIs<MonthDay.Times>(ready(makkah, 2026, 3).days[0])
        assertTrue(ramadan.ramadanIsha)
        assertEquals(RAMADAN_ISHA_MINUTES * 60L, ramadan.times.single { it.prayer == Prayer.ISHA }.utcSeconds - ramadan.times.single { it.prayer == Prayer.MAGHRIB }.utcSeconds)
        assertTrue(ready(makkah, 2026, 10).days.filterIsInstance<MonthDay.Times>().none { it.ramadanIsha })
    }

    @Test
    fun whereTheSunDoesNotSetTheDaysSayWhyUnlessTheReaderChoseTheParallel() {
        val tromso = PrayerPlace("Tromso", null, Coordinates(69.6492, 18.9553), "Arctic/Longyearbyen")
        val message = PrayerSettings(place = tromso, method = CalculationMethod.MuslimWorldLeague)
        val june = ready(message, 2026, 6).days
        val without = june.filterIsInstance<MonthDay.NoTimes>()
        assertTrue(without.isNotEmpty() && without.all { it.reason.isNotBlank() }, "the midnight sun days have no times and say why")

        val parallel = ready(message.copy(polar = PolarChoice.Parallel48), 2026, 6).days
        assertTrue(parallel.filterIsInstance<MonthDay.Times>().any { it.parallel == 48.0 }, "the days of the 48th parallel are named as that")
    }

    @Test
    fun aHijriMonthHasARowForEveryDayOfItAndTheRowsAreTheGregorianDaysItFallsOn() {
        // Jumada al-Ula 1448 begins on Monday 12 October 2026 and has 30 days by Umm al-Qura.
        val month = assertIs<MonthOutlook.Ready>(prayerHijriMonth(makkah, clock, HijriMonth(1448, 5), ummAlQura))
        assertEquals(DateLead.Hijri, month.lead)
        assertEquals(1448 to 5, month.year to month.month)
        assertEquals(30, month.days.size)
        assertEquals(CalendarDay(2026, 10, 12), month.days.first().day)
        assertEquals(CalendarDay(2026, 11, 10), month.days.last().day)
        assertEquals((1..30).toList(), month.days.map { it.hijri!!.date.day })
    }

    @Test
    fun aDayOfAHijriMonthIsTheSameRowAsTheGregorianTableGivesForThatDay() {
        val hijri = assertIs<MonthOutlook.Ready>(prayerHijriMonth(makkah, clock, HijriMonth(1448, 5), ummAlQura))
        val gregorian = ready(makkah, 2026, 10)
        assertEquals(gregorian.days[11], hijri.days.first(), "12 October is the first of Jumada al-Ula and the twelfth row of October")
        assertEquals(gregorian.days[30], hijri.days[19], "31 October is the twentieth of Jumada al-Ula")
    }

    @Test
    fun aHijriMonthTheCountCannotStateIsNamedAndNoTableOfGuessesIsMade() {
        val outside = assertIs<MonthOutlook.OutsideCount>(prayerHijriMonth(makkah, clock, HijriMonth(1601, 1), ummAlQura))
        assertTrue("1300 to 1600" in outside.reason && "Umm al-Qura" in outside.reason && "Muharram 1601" in outside.reason, outside.reason)
        assertIs<MonthOutlook.Ready>(prayerHijriMonth(makkah, clock, HijriMonth(1601, 1), CalendarSettings(count = HijriCount.TabularCivil)), "a tabular count has no such end")
    }

    @Test
    fun theMonthAroundADayIsTheOneOfTheCalendarThatLeads() {
        val day = CalendarDay(2026, 10, 20)
        val hijri = assertIs<MonthOutlook.Ready>(prayerMonthAround(makkah, clock, day, ummAlQura))
        assertEquals(DateLead.Hijri, hijri.lead)
        assertEquals(1448 to 5, hijri.year to hijri.month)
        val gregorian = assertIs<MonthOutlook.Ready>(prayerMonthAround(makkah, clock, day, gregorianFirst))
        assertEquals(DateLead.Gregorian, gregorian.lead)
        assertEquals(2026 to 10, gregorian.year to gregorian.month)
    }

    @Test
    fun aDayTheCountCannotStateHasNoHijriMonthAroundItButItsGregorianMonthIsThere() {
        val old = CalendarDay(1800, 1, 1)
        assertIs<MonthOutlook.OutsideCount>(prayerMonthAround(makkah, clock, old, ummAlQura))
        assertIs<MonthOutlook.Ready>(prayerMonthAround(makkah, clock, old, gregorianFirst))
    }

    @Test
    fun theNeighbouringMonthsBeginOnTheirFirstDayInTheCalendarThatLeads() {
        val day = CalendarDay(2026, 10, 20)
        assertEquals(CalendarDay(2026, 11, 11), adjacentMonthStart(day, ummAlQura, 1), "1 Jumada al-Akhirah 1448")
        assertEquals(CalendarDay(2026, 9, 12), adjacentMonthStart(day, ummAlQura, -1), "1 Rabi' al-Thani 1448")
        assertEquals(CalendarDay(2026, 11, 1), adjacentMonthStart(day, gregorianFirst, 1))
        assertEquals(CalendarDay(2026, 9, 1), adjacentMonthStart(day, gregorianFirst, -1))
        assertEquals(CalendarDay(2027, 1, 1), adjacentMonthStart(CalendarDay(2026, 12, 5), gregorianFirst, 1))
        assertEquals(CalendarDay(2025, 12, 1), adjacentMonthStart(CalendarDay(2026, 1, 5), gregorianFirst, -1))
    }

    @Test
    fun theEndsOfTheUmmAlQuraTableHaveNoMonthBeyondThem() {
        val lastMonth = HijriConverter.toGregorian(HijriDate(1600, 12, 1), HijriCount.UmmAlQura)
        assertNull(adjacentMonthStart(lastMonth, ummAlQura, 1))
        val firstMonth = HijriConverter.toGregorian(HijriDate(1300, 1, 1), HijriCount.UmmAlQura)
        assertNull(adjacentMonthStart(firstMonth, ummAlQura, -1))
        assertEquals(CalendarDay(2027, 1, 1), adjacentMonthStart(CalendarDay(2026, 12, 31), gregorianFirst, 1), "a Gregorian month always has a neighbour")
    }
}
