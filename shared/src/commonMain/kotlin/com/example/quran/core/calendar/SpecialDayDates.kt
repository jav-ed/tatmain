package com.example.quran.core.calendar

import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.time.CalendarDay

/** Where a special day stands from a given day: it has gone by this year, it is today, or it is some days away. */
sealed interface DayTiming {
    data object Passed : DayTiming
    data object Today : DayTiming
    data class Upcoming(val daysLeft: Int) : DayTiming
}

/**
 * One special day in one Hijri year: the Gregorian days it falls on in the reader's count and adjustment. A day that the sources give more than one date for has them all
 * (Laylat al-Qadr has five), a stretch has each day of it (Hajj), and they are in order. The reader sees every date, because the sources do not agree and the app does not pick one
 * (Project_Manag/Docs/Calendar/special_Days.md).
 * [firstHijriDay] is the day of the month of the first date, the figure a list shows: a rule gives it, except for the last Friday, whose day follows the year.
 */
data class SpecialDayInYear(val day: SpecialDay, val year: Int, val dates: List<CalendarDay>, val firstHijriDay: Int) {
    val first: CalendarDay get() = dates.first()
    val last: CalendarDay get() = dates.last()

    /** The day this one falls on next, counting [today] itself, or null when every date has gone by. */
    fun nextDate(today: CalendarDay): CalendarDay? = dates.firstOrNull { it >= today }

    fun timing(today: CalendarDay): DayTiming {
        val next = nextDate(today) ?: return DayTiming.Passed
        return if (next == today) DayTiming.Today else DayTiming.Upcoming((next.epochDay - today.epochDay).toInt())
    }
}

/** The special days laid on the calendar: a Hijri year of them, the ones coming, and the ones of a month. Everything follows the reader's count and adjustment. */
object SpecialDayCalendar {

    /** Every special day of a Hijri year, in the order of its first date. A year the count cannot answer stops with a message. */
    fun ofYear(year: Int, count: HijriCount, adjustmentDays: Int): List<SpecialDayInYear> {
        require(year in HijriConverter.firstYear(count)..HijriConverter.lastYear(count)) {
            "The ${count.displayName} count of the app covers the Hijri years ${HijriConverter.firstYear(count)} to ${HijriConverter.lastYear(count)}, year $year is outside it"
        }
        return SpecialDays.all
            .map {
                val dates = it.occurrences(year, count, adjustmentDays).sorted()
                require(dates.isNotEmpty()) { "${it.name} has no day in the Hijri year $year: the count has none of the dates the sources give" }
                SpecialDayInYear(it, year, dates, HijriConverter.toHijri(dates.first(), count, adjustmentDays).date.day)
            }
            .sortedBy { it.first }
    }

    /**
     * The special days that are not over on [today], the nearest first, at most [limit]: the ones of the Hijri year of [today] and of the next, as far as the count can answer
     * (the last year of the table of Umm al-Qura has no next one). A day that is today comes first.
     */
    fun coming(today: CalendarDay, count: HijriCount, adjustmentDays: Int, limit: Int): List<SpecialDayInYear> {
        require(limit > 0) { "The number of coming days to show is at least 1, $limit was asked for" }
        val year = HijriConverter.toHijri(today, count, adjustmentDays).date.year
        return listOf(year, year + 1)
            .filter { it <= HijriConverter.lastYear(count) }
            .flatMap { ofYear(it, count, adjustmentDays) }
            .mapNotNull { entry -> entry.nextDate(today)?.let { entry to it } }
            .sortedWith(compareBy({ it.second }, { it.first.year }))
            .take(limit)
            .map { it.first }
    }

    /** The special days of one month of the grid by the Gregorian day they fall on, for the marks in the grid and the panel of a day. */
    fun inMonth(month: HijriMonth, count: HijriCount, adjustmentDays: Int): Map<CalendarDay, List<SpecialDay>> =
        SpecialDays.all
            .filter { it.rule.month == month.month }
            .flatMap { day -> day.occurrences(month.year, count, adjustmentDays).map { it to day } }
            .groupBy({ it.first }, { it.second })
}
