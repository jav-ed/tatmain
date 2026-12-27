package com.example.quran.core.calendar

import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.language.words.SharedTimeText
import com.example.quran.core.time.CalendarDay

/** A month of a Hijri year (month 1 Muharram to 12 Dhul Hijjah), the unit the calendar page shows. */
data class HijriMonth(val year: Int, val month: Int) : Comparable<HijriMonth> {
    init {
        require(year >= 1) { "Hijri year $year does not exist: the calendar begins with year 1" }
        require(month in 1..12) { "Hijri month $month of the year $year does not exist: a month is 1 to 12" }
    }

    val name: String get() = HijriDate.MONTH_NAMES[month - 1]

    /** "Rabi' al-Thani 1448". */
    override fun toString(): String = SharedTimeText.monthOfYear(name, year)

    fun next(): HijriMonth = if (month == 12) HijriMonth(year + 1, 1) else HijriMonth(year, month + 1)

    fun previous(): HijriMonth = if (month == 1) HijriMonth(year - 1, 12) else HijriMonth(year, month - 1)

    override fun compareTo(other: HijriMonth): Int = compareValuesBy(this, other, { it.year }, { it.month })
}

/** One day of the grid: its date in both calendars. [confirmed] is false for an Umm al-Qura date outside the years that two sources agree on. */
data class DayCell(val hijri: HijriDate, val gregorian: CalendarDay, val confirmed: Boolean)

/**
 * A Hijri month laid out in weeks, the way the calendar page draws it: [blanksBefore] empty places in the first week (the days of the week before the first day of the month, counted
 * from the day the reader's weeks begin on) and then one [DayCell] for every day of the month, in order. A week is seven places, so the last week may end with empty places too.
 * Built from the Hijri dates and turned into Gregorian days by [HijriConverter], so the count and the reader's adjustment decide where the month begins.
 */
class MonthGrid private constructor(val month: HijriMonth, val count: HijriCount, val adjustmentDays: Int, val blanksBefore: Int, val days: List<DayCell>) {

    /** The Gregorian days of the month, first to last. */
    val first: CalendarDay get() = days.first().gregorian
    val last: CalendarDay get() = days.last().gregorian

    /** The days in rows of seven, with null for the empty places at the start and the end. */
    val weeks: List<List<DayCell?>>
        get() {
            val places: List<DayCell?> = List(blanksBefore) { null } + days
            return places.chunked(DAYS_IN_WEEK).map { week -> week + List(DAYS_IN_WEEK - week.size) { null } }
        }

    /** The cell of a Gregorian day, or null when the day is not in this month. */
    fun cellOf(day: CalendarDay): DayCell? = days.firstOrNull { it.gregorian == day }

    companion object {
        const val DAYS_IN_WEEK = 7

        /**
         * The month in this count and adjustment, with weeks that begin on [weekStart]. A month the count cannot answer (outside the table of Umm al-Qura, before year 1) stops with
         * the message of the count: the page offers only months [canShow] says yes to.
         */
        fun of(month: HijriMonth, count: HijriCount, adjustmentDays: Int, weekStart: WeekStart): MonthGrid {
            val length = HijriConverter.monthLength(month.year, month.month, count)
            val confirmed = HijriConverter.isConfirmed(month.year, count)
            val days = (1..length).map { day ->
                val hijri = HijriDate(month.year, month.month, day)
                DayCell(hijri, HijriConverter.toGregorian(hijri, count, adjustmentDays), confirmed)
            }
            val blanks = (days.first().gregorian.dayOfWeek - weekStart.isoDay).mod(DAYS_IN_WEEK)
            return MonthGrid(month, count, adjustmentDays, blanks, days)
        }

        /** Whether the page can show this month in this count: inside the years the count can answer (see [HijriConverter.firstYear]). */
        fun canShow(month: HijriMonth, count: HijriCount): Boolean = month.year in HijriConverter.firstYear(count)..HijriConverter.lastYear(count)

        /** Whether there is a month before this one that the page can show: the arrow back is on only then. */
        fun hasPrevious(month: HijriMonth, count: HijriCount): Boolean = month.year > HijriConverter.firstYear(count) || month.month > 1

        /** Whether there is a month after this one that the page can show: the arrow forward is on only then. */
        fun hasNext(month: HijriMonth, count: HijriCount): Boolean = month.year < HijriConverter.lastYear(count) || month.month < 12

        /** The month a Gregorian day falls in, in this count and adjustment. A day the count cannot answer stops with its message. */
        fun monthOf(day: CalendarDay, count: HijriCount, adjustmentDays: Int): HijriMonth =
            HijriConverter.toHijri(day, count, adjustmentDays).date.let { HijriMonth(it.year, it.month) }
    }
}
