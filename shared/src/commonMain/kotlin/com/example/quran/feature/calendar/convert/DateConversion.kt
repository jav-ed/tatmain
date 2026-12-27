package com.example.quran.feature.calendar.convert

import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.language.words.CalendarPageText
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.TimeText
import com.example.quran.feature.calendar.CalendarWords

/** What the converter page was given: a date of one calendar, as the fields hold it. The year is the text the reader typed, because a half typed year is not yet a number. */
class DateEntry(val fromHijri: Boolean, val day: Int, val month: Int, val year: String)

/** What the converter says about an entry: the date in the other calendar with the words around it, or the one reason it cannot. Nothing is guessed for an entry that has no answer. */
sealed interface Conversion {
    /** [label] names the calendar of the answer, [date] is the answer, [detail] says which count it is in (or the day of the week), [note] is a line when the date is not confirmed. */
    class Shown(val label: String, val date: String, val detail: String, val note: String?) : Conversion

    class Problem(val message: String) : Conversion
}

/**
 * The converter of features C2: a Gregorian date to the Hijri one in the reader's count and with the reader's adjustment, and back. It uses [HijriConverter] and asks it whether the
 * count has the day before it converts, so the page says why in words instead of catching an error. The years are limited to what the count states: Umm al-Qura inside its table,
 * the tabular counts to the years the calendar pages open, the Gregorian years to [FIRST_GREGORIAN_YEAR] to [LAST_GREGORIAN_YEAR].
 */
object DateConversion {
    const val FIRST_GREGORIAN_YEAR = 1
    const val LAST_GREGORIAN_YEAR = 9999

    /** The year as a number, or null when the text is not a whole number. */
    fun yearOf(text: String): Int? = text.trim().toIntOrNull()

    /** What is wrong with the year the reader typed, in words, or null when it is a year the calendar can take. */
    fun yearProblem(fromHijri: Boolean, text: String, count: HijriCount): String? {
        val year = yearOf(text) ?: return if (text.isBlank()) CalendarPageText.yearNeeded else CalendarPageText.yearWhole
        if (!fromHijri) return if (year in FIRST_GREGORIAN_YEAR..LAST_GREGORIAN_YEAR) null else CalendarPageText.yearFrom(FIRST_GREGORIAN_YEAR, LAST_GREGORIAN_YEAR)
        val first = HijriConverter.firstYear(count)
        val last = HijriConverter.lastYear(count)
        return if (year in first..last) null else CalendarPageText.countOpens(count.displayName, first, last)
    }

    /** How many days the month of this entry has, so the day never goes past the end of it. A year that cannot be taken has no length: the caller checks [yearProblem] first. */
    fun daysInMonth(fromHijri: Boolean, month: Int, year: Int, count: HijriCount): Int =
        if (fromHijri) HijriConverter.monthLength(year, month, count) else CalendarDay.daysInMonth(year, month)

    /** The answer for an entry, or why there is none. The day of the entry must be a day of its month: the page keeps it so, and a day that is not stops here with the message of the date. */
    fun convert(entry: DateEntry, settings: CalendarSettings): Conversion {
        yearProblem(entry.fromHijri, entry.year, settings.count)?.let { return Conversion.Problem(it) }
        val year = yearOf(entry.year)!!
        return if (entry.fromHijri) toGregorian(HijriDate(year, entry.month, entry.day), settings) else toHijri(CalendarDay(year, entry.month, entry.day), settings)
    }

    /** The entry that holds this Gregorian day in the calendar asked for, or null when the count has no Hijri date for it (the page then says so and keeps the fields it has). */
    fun entryOf(day: CalendarDay, hijri: Boolean, settings: CalendarSettings): DateEntry? {
        if (!hijri) return DateEntry(false, day.day, day.month, day.year.toString())
        if (!HijriConverter.canAnswer(day, settings.count, settings.adjustmentDays)) return null
        val date = HijriConverter.toHijri(day, settings.count, settings.adjustmentDays).date
        return DateEntry(true, date.day, date.month, date.year.toString())
    }

    /** The same day written in the other calendar, so a switch of the "from" choice carries the day over. Null when the entry has no answer to carry. */
    fun sameDayInOther(entry: DateEntry, settings: CalendarSettings): DateEntry? {
        if (yearProblem(entry.fromHijri, entry.year, settings.count) != null) return null
        val year = yearOf(entry.year)!!
        val gregorian = if (entry.fromHijri) HijriConverter.toGregorian(HijriDate(year, entry.month, entry.day), settings.count, settings.adjustmentDays) else CalendarDay(year, entry.month, entry.day)
        return entryOf(gregorian, hijri = !entry.fromHijri, settings)
    }

    private fun toHijri(day: CalendarDay, settings: CalendarSettings): Conversion {
        if (!HijriConverter.canAnswer(day, settings.count, settings.adjustmentDays)) return Conversion.Problem(CalendarWords.outsideCount(day, settings))
        val hijri = HijriConverter.toHijri(day, settings.count, settings.adjustmentDays)
        val note = if (hijri.confirmed) null else CalendarWords.notConfirmed(settings.count)
        return Conversion.Shown(CalendarPageText.hijriDate, hijri.date.toString(), CalendarWords.countLine(settings), note)
    }

    private fun toGregorian(date: HijriDate, settings: CalendarSettings): Conversion {
        val day = HijriConverter.toGregorian(date, settings.count, settings.adjustmentDays)
        val note = if (HijriConverter.isConfirmed(date.year, settings.count)) null else CalendarWords.notConfirmed(settings.count)
        return Conversion.Shown(CalendarPageText.gregorianDate, TimeText.dateText(day), "${TimeText.weekdayName(day.dayOfWeek)} · ${CalendarWords.countLine(settings)}", note)
    }
}
