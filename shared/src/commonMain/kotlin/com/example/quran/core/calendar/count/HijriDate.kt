package com.example.quran.core.calendar.count

import com.example.quran.core.language.words.CalendarDaysText
import com.example.quran.core.language.words.SharedTimeText

/**
 * A day of the Hijri calendar: the year (1 or later), the month (1 Muharram to 12 Dhul Hijjah) and the day (1 to 30; whether a month has 30 days depends on
 * the way of counting, which [HijriConverter] knows). Month names are the usual transliterations, our own words around the Arabic names.
 */
data class HijriDate(val year: Int, val month: Int, val day: Int) : Comparable<HijriDate> {
    init {
        require(year >= 1) { "Hijri year $year does not exist: the calendar begins with year 1" }
        require(month in 1..12) { "Hijri month $month of the year $year does not exist: a month is 1 to 12" }
        require(day in 1..MAX_DAYS_IN_MONTH) { "Day $day of month $month of the Hijri year $year does not exist: a day is 1 to $MAX_DAYS_IN_MONTH" }
    }

    val monthName: String get() = MONTH_NAMES[month - 1]

    override fun compareTo(other: HijriDate): Int = compareValuesBy(this, other, { it.year }, { it.month }, { it.day })

    /** "26 Rabi' al-Thani 1448", the way a date is said in words. */
    override fun toString(): String = SharedTimeText.day(day, monthName, year)

    companion object {
        const val MAX_DAYS_IN_MONTH = 30

        val MONTH_NAMES: List<String> get() = listOf(
            CalendarDaysText.muharram, CalendarDaysText.safar, CalendarDaysText.rabiAwwal, CalendarDaysText.rabiThani, CalendarDaysText.jumadaUla, CalendarDaysText.jumadaAkhirah,
            CalendarDaysText.rajab, CalendarDaysText.shaban, CalendarDaysText.ramadan, CalendarDaysText.shawwal, CalendarDaysText.dhulQadah, CalendarDaysText.dhulHijjah,
        )
    }
}
