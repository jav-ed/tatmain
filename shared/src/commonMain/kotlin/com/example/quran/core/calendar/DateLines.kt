package com.example.quran.core.calendar

import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.calendar.count.HijriDay
import com.example.quran.core.language.words.SharedTimeText
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.TimeText

/**
 * One day told in both calendars, the calendar that leads first. [weekday] is the same in both. [other] is null where the reader's count has no Hijri date for the day: the Gregorian
 * date then stands alone, and the page that cares says why (the calendar page does). Pages build their lines from these parts, so every page puts the same calendar first. The date that
 * leads is kept in two parts, the figure of the day ([leadDay]) and the month with its year ([leadRest]), for a page that sets the figure large (the home).
 */
class DateLines(val weekday: String, val leadDay: String, val leadRest: String, val other: String?) {
    /** "1 Jumada al-Ula 1448": the date that leads, in one piece. */
    val lead: String get() = SharedTimeText.shortDay(leadDay, leadRest)

    /** "Monday, 1 Jumada al-Ula 1448": the weekday and the date that leads, the way a line about today begins. */
    val headline: String get() = SharedTimeText.weekdayDate(weekday, lead)

    /** "1 Jumada al-Ula 1448 (12 October 2026)": the date that leads with the other one beside it in brackets, for a sentence that names a day. */
    val inBoth: String get() = if (other == null) lead else "$lead ($other)"

    companion object {
        /** [gregorianYear] false leaves the year off the Gregorian date, for a line that is short because the year is known ("12 October"). Overview omits both years to keep the two dates legible beside the prayer time. */
        fun of(day: CalendarDay, hijri: HijriDate?, lead: DateLead, gregorianYear: Boolean = true, hijriYear: Boolean = true): DateLines {
            val gregorianRest = TimeText.monthName(day.month) + if (gregorianYear) " ${day.year}" else ""
            val weekday = TimeText.weekdayName(day.dayOfWeek)
            if (hijri == null) return DateLines(weekday, day.day.toString(), gregorianRest, null)
            val hijriRest = hijri.monthName + if (hijriYear) " ${hijri.year}" else ""
            return when (lead) {
                DateLead.Hijri -> DateLines(weekday, hijri.day.toString(), hijriRest, SharedTimeText.shortDay(day.day, gregorianRest))
                DateLead.Gregorian -> DateLines(weekday, day.day.toString(), gregorianRest, SharedTimeText.shortDay(hijri.day, hijriRest))
            }
        }
    }
}

/** The Hijri date of [day] in the reader's count and with the reader's adjustment, or null where the count cannot answer (the calendar page says why in words). */
fun CalendarSettings.hijriOf(day: CalendarDay): HijriDay? = if (HijriConverter.canAnswer(day, count, adjustmentDays)) HijriConverter.toHijri(day, count, adjustmentDays) else null

/** [day] told in both calendars with the one the reader put first leading, in the reader's count and adjustment. */
fun CalendarSettings.dateLines(day: CalendarDay, gregorianYear: Boolean = true, hijriYear: Boolean = true): DateLines = DateLines.of(day, hijriOf(day)?.date, lead, gregorianYear, hijriYear)
