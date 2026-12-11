package com.example.quran.feature.calendar.convert

import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.time.CalendarDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The converter's logic without a screen. The dates are proven in the core against two independent witnesses (HijriConverterTest); here the reference is the same day the calendar
 * flow test uses: Monday 12 October 2026 is 1 Jumada al-Ula 1448 by Umm al-Qura, and Sunday 11 October is the 30th of the month before.
 */
class DateConversionTest {
    private val ummAlQura = CalendarSettings()

    private fun shown(entry: DateEntry, settings: CalendarSettings = ummAlQura) = assertIs<Conversion.Shown>(DateConversion.convert(entry, settings))

    private fun problem(entry: DateEntry, settings: CalendarSettings = ummAlQura) = assertIs<Conversion.Problem>(DateConversion.convert(entry, settings)).message

    @Test
    fun aGregorianDateGivesTheHijriDateWithTheCountItIsIn() {
        val answer = shown(DateEntry(fromHijri = false, day = 12, month = 10, year = "2026"))
        assertEquals("Hijri date", answer.label)
        assertEquals("1 Jumada al-Ula 1448", answer.date)
        assertEquals("Umm al-Qura", answer.detail)
        assertNull(answer.note, "1448 is inside the years two sources agree on")
    }

    @Test
    fun aHijriDateGivesTheGregorianDateWithItsWeekday() {
        val answer = shown(DateEntry(fromHijri = true, day = 1, month = 5, year = "1448"))
        assertEquals("Gregorian date", answer.label)
        assertEquals("12 October 2026", answer.date)
        assertEquals("Monday · Umm al-Qura", answer.detail)
    }

    @Test
    fun theAdjustmentMovesTheHijriDateAndNeverTheGregorianOne() {
        val earlier = CalendarSettings(adjustmentDays = -1)
        assertEquals("30 Rabi' al-Thani 1448", shown(DateEntry(false, 12, 10, "2026"), earlier).date)
        assertEquals("12 October 2026", shown(DateEntry(true, 30, 4, "1448"), earlier).date, "with the same adjustment the way back lands on the day it came from")
    }

    @Test
    fun aTabularCountAnswersWhereUmmAlQuraHasNoTable() {
        val old = DateEntry(false, 1, 1, "1800")
        assertTrue("outside the Umm al-Qura table" in problem(old))
        assertEquals("Hijri date", shown(old, CalendarSettings(count = HijriCount.TabularCivil)).label)
    }

    @Test
    fun aYearThatIsNotAYearIsNamedAndNothingIsConverted() {
        assertEquals("Type the year.", problem(DateEntry(false, 1, 1, "  ")))
        assertEquals("The year is a whole number, like 2026.", problem(DateEntry(false, 1, 1, "20x6")))
        assertEquals("The year is from 1 to 9999.", problem(DateEntry(false, 1, 1, "0")))
        assertEquals("The Umm al-Qura count opens the Hijri years 1300 to 1600.", problem(DateEntry(true, 1, 1, "1700")))
        assertEquals("The Tabular, civil count opens the Hijri years 1 to 3000.", problem(DateEntry(true, 1, 1, "3001"), CalendarSettings(count = HijriCount.TabularCivil)))
    }

    @Test
    fun aYearOutsideTheStatedYearsIsConvertedWithTheLineThatSaysItIsNotConfirmed() {
        val answer = shown(DateEntry(true, 1, 1, "1310"))
        assertNotNull(answer.note)
        assertTrue("Not confirmed" in answer.note!!)
    }

    @Test
    fun theLengthOfAMonthIsTheCountsOwn() {
        assertEquals(28, DateConversion.daysInMonth(fromHijri = false, month = 2, year = 2026, count = HijriCount.UmmAlQura))
        assertEquals(29, DateConversion.daysInMonth(fromHijri = false, month = 2, year = 2028, count = HijriCount.UmmAlQura), "2028 is a leap year")
        // 29 or 30 by the table: Rabi' al-Thani 1448 has a 30th, because 11 October 2026 is it (CalendarFlowTest).
        assertEquals(30, DateConversion.daysInMonth(fromHijri = true, month = 4, year = 1448, count = HijriCount.UmmAlQura))
    }

    @Test
    fun aSwitchCarriesTheSameDayOverAndBack() {
        val gregorian = DateEntry(false, 12, 10, "2026")
        val hijri = assertNotNull(DateConversion.sameDayInOther(gregorian, ummAlQura))
        assertEquals(true, hijri.fromHijri)
        assertEquals(Triple(1, 5, "1448"), Triple(hijri.day, hijri.month, hijri.year))
        val back = assertNotNull(DateConversion.sameDayInOther(hijri, ummAlQura))
        assertEquals(Triple(12, 10, "2026"), Triple(back.day, back.month, back.year))
    }

    @Test
    fun noDayIsCarriedOverWhenTheCountHasNone() {
        assertNull(DateConversion.sameDayInOther(DateEntry(false, 1, 1, "1800"), ummAlQura))
        assertNull(DateConversion.sameDayInOther(DateEntry(false, 1, 1, ""), ummAlQura))
        assertNull(DateConversion.entryOf(CalendarDay(1800, 1, 1), hijri = true, ummAlQura))
    }
}
