package com.example.quran.feature.calendar

import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.calendar.HijriMonth
import com.example.quran.core.calendar.MonthGrid
import com.example.quran.core.calendar.SpecialDay
import com.example.quran.core.calendar.SpecialDayCalendar
import com.example.quran.core.calendar.SpecialDayInYear
import com.example.quran.core.time.CalendarDay

/**
 * What the month page shows for the day that is selected: the month of that day laid out in weeks with the special days on it, or the message of the count when it cannot answer
 * for that day (the calendar of a day before the table of Umm al-Qura, for instance). The message is the count's own words, the page shows it and offers the way back, nothing
 * is guessed in its place.
 */
sealed interface MonthView {
    data class Shown(val grid: MonthGrid, val special: Map<CalendarDay, List<SpecialDay>>, val hasPrevious: Boolean, val hasNext: Boolean) : MonthView
    data class Unavailable(val message: String) : MonthView
}

/** The days that are coming from today, or why the count cannot say. */
sealed interface ComingView {
    data class Shown(val days: List<SpecialDayInYear>) : ComingView
    data class Unavailable(val message: String) : ComingView
}

/** The days that matter of one Hijri year, or why the count cannot say. */
sealed interface YearView {
    data class Shown(val year: Int, val entries: List<SpecialDayInYear>, val first: CalendarDay, val last: CalendarDay, val hasPrevious: Boolean, val hasNext: Boolean) : YearView
    data class Unavailable(val message: String) : YearView
}

object CalendarView {
    const val COMING_COUNT = 4
    private const val MONTHS_IN_YEAR = 12

    /** The month of the selected day, or the words that say why the count has no date for the day (the page asks the count before it converts, nothing is caught and guessed). */
    fun monthOf(selected: CalendarDay, settings: CalendarSettings): MonthView {
        if (!HijriConverter.canAnswer(selected, settings.count, settings.adjustmentDays)) return MonthView.Unavailable(CalendarWords.outsideCount(selected, settings))
        return show(MonthGrid.monthOf(selected, settings.count, settings.adjustmentDays), settings)
    }

    /** The month in the reader's count, adjustment and week. A month the count cannot answer stops with its message: the page only asks for months it was told it can show. */
    fun show(month: HijriMonth, settings: CalendarSettings): MonthView.Shown {
        val grid = MonthGrid.of(month, settings.count, settings.adjustmentDays, settings.weekStart)
        return MonthView.Shown(
            grid = grid,
            special = SpecialDayCalendar.inMonth(month, settings.count, settings.adjustmentDays),
            hasPrevious = MonthGrid.hasPrevious(month, settings.count),
            hasNext = MonthGrid.hasNext(month, settings.count),
        )
    }

    /** The selected day after moving to the month [delta] months away (-1 or 1): today if it is in that month, else the first day of it. */
    fun dayAfterMoving(view: MonthView.Shown, delta: Int, today: CalendarDay, settings: CalendarSettings): CalendarDay {
        require(delta == -1 || delta == 1) { "The calendar moves one month at a time, $delta was asked for" }
        val target = if (delta < 0) view.grid.month.previous() else view.grid.month.next()
        val grid = MonthGrid.of(target, settings.count, settings.adjustmentDays, settings.weekStart)
        return if (grid.cellOf(today) != null) today else grid.first
    }

    /**
     * The days that matter of the Hijri year [chosen], or of the year [today] is in when none was chosen yet (null). A year the page offered is inside the count; one that is not
     * stops with the message of the count, and a today the count has no date for is told in words.
     */
    fun yearOf(chosen: Int?, today: CalendarDay, settings: CalendarSettings): YearView {
        val year = chosen ?: run {
            if (!HijriConverter.canAnswer(today, settings.count, settings.adjustmentDays)) return YearView.Unavailable(CalendarWords.outsideCount(today, settings))
            HijriConverter.toHijri(today, settings.count, settings.adjustmentDays).date.year
        }
        val lastDay = HijriConverter.monthLength(year, MONTHS_IN_YEAR, settings.count)
        return YearView.Shown(
            year = year,
            entries = SpecialDayCalendar.ofYear(year, settings.count, settings.adjustmentDays),
            first = HijriConverter.toGregorian(HijriDate(year, 1, 1), settings.count, settings.adjustmentDays),
            last = HijriConverter.toGregorian(HijriDate(year, MONTHS_IN_YEAR, lastDay), settings.count, settings.adjustmentDays),
            hasPrevious = year > HijriConverter.firstYear(settings.count),
            hasNext = year < HijriConverter.lastYear(settings.count),
        )
    }

    /** The Hijri date of today in the reader's count and adjustment ("30 Rabi' al-Thani 1448"), or null where the count has no date for it: [todayLine] then says why. */
    fun todayDate(today: CalendarDay, settings: CalendarSettings): String? {
        if (!HijriConverter.canAnswer(today, settings.count, settings.adjustmentDays)) return null
        return HijriConverter.toHijri(today, settings.count, settings.adjustmentDays).date.toString()
    }

    /** "Today is 30 Rabi' al-Thani 1448 in this count.", or the words that say why the count has no date for today, for the line of the settings page that shows what a choice does. */
    fun todayLine(today: CalendarDay, settings: CalendarSettings): String {
        val date = todayDate(today, settings) ?: return CalendarWords.outsideCount(today, settings)
        return "Today is $date in this count."
    }

    fun comingFrom(today: CalendarDay, settings: CalendarSettings): ComingView {
        if (!HijriConverter.canAnswer(today, settings.count, settings.adjustmentDays)) return ComingView.Unavailable(CalendarWords.outsideCount(today, settings))
        return ComingView.Shown(SpecialDayCalendar.coming(today, settings.count, settings.adjustmentDays, COMING_COUNT))
    }
}
