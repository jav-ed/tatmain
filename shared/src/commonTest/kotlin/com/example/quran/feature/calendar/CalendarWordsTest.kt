package com.example.quran.feature.calendar

import com.example.quran.core.calendar.CalendarNames
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.DayTiming
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.calendar.SpecialDay
import com.example.quran.core.calendar.SpecialDayCalendar
import com.example.quran.core.calendar.SpecialDays
import com.example.quran.core.time.CalendarDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The words of the calendar: the adjustment in words and not in signs, the lists of dates and the times left. */
class CalendarWordsTest {
    private fun named(name: String) = SpecialDays.all.single { it.name == name }

    @Test
    fun theAdjustmentIsSaidInWordsAndNeverInSigns() {
        assertEquals("As counted", CalendarNames.adjustment(0))
        assertEquals("1 day earlier", CalendarNames.adjustment(1))
        assertEquals("2 days earlier", CalendarNames.adjustment(2))
        assertEquals("1 day later", CalendarNames.adjustment(-1))
        assertEquals("2 days later", CalendarNames.adjustment(-2))
        assertFailsWith<IllegalArgumentException> { CalendarNames.adjustment(3) }
    }

    @Test
    fun theCountIsNamedWithItsAdjustmentWhereverADateIsShown() {
        assertEquals("Umm al-Qura", CalendarNames.countLine(CalendarSettings()))
        assertEquals("Tabular, civil · 1 day later", CalendarNames.countLine(CalendarSettings(HijriCount.TabularCivil, -1)))
        assertEquals("Umm al-Qura · 2 days earlier", CalendarNames.countLine(CalendarSettings(adjustmentDays = 2)))
    }

    @Test
    fun whenADayFallsInTheHijriYearIsSaidAsTheSourcesGiveIt() {
        assertEquals("10 Muharram", CalendarWords.hijriWhen(named("Ashura")))
        assertEquals("20 or 21 Safar", CalendarWords.hijriWhen(named("Arba'een")))
        assertEquals("21, 23, 25, 27 or 29 Ramadan", CalendarWords.hijriWhen(named("Laylat al-Qadr")))
        assertEquals("8 to 13 Dhul Hijjah", CalendarWords.hijriWhen(named("Hajj")))
        assertEquals("The last Friday of Ramadan", CalendarWords.hijriWhen(named("Jumu'atul-Wida")))
    }

    @Test
    fun theGregorianDatesAreAllGivenAndAStretchIsNamedByItsEnds() {
        val year = SpecialDayCalendar.ofYear(1447, HijriCount.UmmAlQura, 0)
        fun entry(name: String) = year.single { it.day.name == name }
        assertEquals("18 Feb", CalendarWords.gregorianWhen(entry("Ramadan begins")))
        assertEquals("10, 12, 14, 16 or 18 Mar", CalendarWords.gregorianWhen(entry("Laylat al-Qadr")))
        assertEquals("25 to 30 May", CalendarWords.gregorianWhen(entry("Hajj")))
    }

    @Test
    fun theNoteOfAListedDaySaysWhatItsOneFigureCannot() {
        assertEquals("26 or 27. The date is disputed", CalendarWords.dayNote(named("Laylat al-Mi'raj (Isra and Mi'raj)")))
        assertEquals("20 or 21. Primarily Shia", CalendarWords.dayNote(named("Arba'een")))
        assertEquals("One of 21, 23, 25, 27 or 29. Most often 23 for Shia and 27 for Sunni", CalendarWords.dayNote(named("Laylat al-Qadr")))
        assertEquals("Days 8 to 13", CalendarWords.dayNote(named("Hajj")))
        assertEquals("The last Friday of the month", CalendarWords.dayNote(named("Jumu'atul-Wida")))
        assertNull(CalendarWords.dayNote(named("Ashura")))
    }

    @Test
    fun theTimeLeftIsSaidInTheWordsOfADate() {
        val friday = CalendarDay(2026, 12, 11)
        assertEquals("Today", CalendarWords.timing(DayTiming.Today, friday))
        assertEquals("Tomorrow", CalendarWords.timing(DayTiming.Upcoming(1), friday))
        assertEquals("Sunday", CalendarWords.timing(DayTiming.Upcoming(2), friday))
        assertEquals("Thursday", CalendarWords.timing(DayTiming.Upcoming(6), friday))
        assertEquals("in 7 days", CalendarWords.timing(DayTiming.Upcoming(7), friday))
        assertEquals("Over", CalendarWords.timing(DayTiming.Passed, friday))
    }

    @Test
    fun aDayOutsideTheCountSaysWhereTheTableEndsAndTheWayOut() {
        val ummAlQura = CalendarWords.outsideCount(CalendarDay(1800, 1, 1), CalendarSettings())
        assertTrue("Umm al-Qura table" in ummAlQura && "1300 to 1600 AH" in ummAlQura && "November 1882" in ummAlQura && "Calendar settings" in ummAlQura, ummAlQura)
        val civil = CalendarWords.outsideCount(CalendarDay(500, 1, 1), CalendarSettings(HijriCount.TabularCivil))
        assertTrue("before the first day" in civil && "July 622" in civil, civil)
    }

    @Test
    fun aDayOfTheGridIsSpokenWithBothDatesAndWhatMattersOnIt() {
        val spoken = CalendarWords.cellSpoken(CalendarDay(2026, 2, 18), HijriDate(1447, 9, 1), today = true, special = listOf(named("Ramadan begins")))
        assertEquals("Wednesday 18 February 2026, 1 Ramadan 1447, today, Ramadan begins", spoken)
        assertEquals("Thursday 19 February 2026, 2 Ramadan 1447", CalendarWords.cellSpoken(CalendarDay(2026, 2, 19), HijriDate(1447, 9, 2), false, emptyList()))
    }

    @Test
    fun theSourcesNoteStaysTheSourcesWords() {
        assertEquals("Primarily Shia", named("Tasu'a").note)
        assertNull(named("Ashura").note)
    }

    @Test
    fun theUnconfirmedLineNamesTheRangeAndOnlyBelongsToUmmAlQura() {
        assertTrue("1420 to 1450" in CalendarWords.notConfirmed(HijriCount.UmmAlQura).orEmpty())
        assertNull(CalendarWords.notConfirmed(HijriCount.TabularCivil))
    }

    @Test
    fun theExplanationOfADayNamesTheCountAndSaysWhySeveralDatesAreShown() {
        val (short, long) = CalendarWords.dayExplanation(named("Laylat al-Qadr"), CalendarSettings(adjustmentDays = -1))
        assertEquals("The date follows your count, Umm al-Qura · 1 day later.", short)
        assertTrue("more than one date" in long && "Calendar settings" in long, long)
        assertTrue("more than one date" !in CalendarWords.dayExplanation(named("Ashura"), CalendarSettings()).second)
    }

    @Test
    fun everyCountHasAShortAndALongerText() {
        for (count in HijriCount.entries) {
            assertTrue(CalendarWords.countShort(count).isNotBlank() && CalendarWords.countLong(count).length > CalendarWords.countShort(count).length, "$count")
            assertTrue(CalendarWords.rangeLine(count).isNotBlank(), "$count")
        }
        assertTrue("1420 to 1450 AH" in CalendarWords.countLong(HijriCount.UmmAlQura))
    }
}
