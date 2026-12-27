package com.example.quran.feature.calendar

import com.example.quran.core.calendar.CalendarNames
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.DayTiming
import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.calendar.SpecialDay
import com.example.quran.core.calendar.SpecialDayInYear
import com.example.quran.core.calendar.count.UmmAlQuraTable
import com.example.quran.core.language.words.CalendarPageText
import com.example.quran.core.language.words.CalendarSettingsText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.SharedStatesText
import com.example.quran.core.language.words.SharedTimeText
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.TimeText

/**
 * Everything the calendar pages say in words, in one place so every page says the same thing the same way, in the natural voice (Project_Manag/Docs/Brand/natural_Voice.md): the page
 * says what it knows and what it does not. Nothing here is Quran text, and nothing about what a day means is written: that needs a source the owner chooses (Project_Manag/Docs/Calendar/special_Days.md).
 */
object CalendarWords {

    private const val DAYS_OF_A_WEEK = 7

    /** The name of the way of counting with the adjustment, said wherever a date is shown (see [CalendarNames]). */
    fun countLine(settings: CalendarSettings): String = CalendarNames.countLine(settings)

    /** The adjustment in words and not in signs (see [CalendarNames]). */
    fun adjustment(days: Int): String = CalendarNames.adjustment(days)

    /**
     * Why the count has no date for a day, in words a reader can follow: where its table ends and the way out. The page shows it in place of the month, and nothing is made up
     * for the day (the converter's own message names a day number, which says nothing to a reader).
     */
    fun outsideCount(day: CalendarDay, settings: CalendarSettings): String {
        val count = settings.count
        val dayText = TimeText.dayText(day)
        if (count != HijriCount.UmmAlQura) return CalendarPageText.beforeFirst(dayText, count.displayName)
        val first = HijriConverter.toGregorian(HijriDate(HijriConverter.firstYear(count), 1, 1), count)
        val lastYear = HijriConverter.lastYear(count)
        val last = HijriConverter.toGregorian(HijriDate(lastYear, 12, HijriConverter.monthLength(lastYear, 12, count)), count)
        return CalendarPageText.outsideTable(dayText, HijriConverter.firstYear(count), lastYear, TimeText.monthName(first.month), first.year, TimeText.monthName(last.month), last.year)
    }

    /** What a screen reader says for a day of the grid: the day in both calendars, whether it is today and the days that matter on it. */
    fun cellSpoken(gregorian: CalendarDay, hijri: HijriDate, today: Boolean, special: List<SpecialDay>): String =
        buildList {
            add(TimeText.dayText(gregorian))
            add(hijri.toString())
            if (today) add(CalendarPageText.todayInSentence)
            special.forEach { add(it.name) }
        }.joinToString(", ")

    /** When in the Hijri year a special day falls, in the way the sources give it: "10 Muharram", "20 or 21 Safar", "8 to 13 Dhul Hijjah", "The last Friday of Ramadan". */
    fun hijriWhen(day: SpecialDay): String {
        val rule = day.rule
        val month = HijriDate.MONTH_NAMES[rule.month - 1]
        return when (rule) {
            is SpecialDay.Rule.OnDay -> SharedTimeText.shortDay(rule.day, month)
            is SpecialDay.Rule.OneOf -> SharedTimeText.shortDay(orList(rule.days.map { it.toString() }), month)
            is SpecialDay.Rule.Range -> CalendarPageText.daysOfMonth(rule.firstDay, rule.lastDay, month)
            is SpecialDay.Rule.LastFridayOf -> CalendarPageText.lastFridayOf(month)
        }
    }

    /**
     * The Gregorian days of a special day in a year, each month named once: "18 Feb", every date the sources give ("4 or 5 Jan", "28 Feb, 2, 4, 6 or 8 Mar"), or the stretch
     * ("25 to 30 May", "27 May to 1 Jun").
     */
    fun gregorianWhen(entry: SpecialDayInYear): String {
        val dates = entry.dates
        if (entry.day.rule is SpecialDay.Rule.Range) {
            val from = if (entry.first.month == entry.last.month) "${entry.first.day}" else TimeText.shortDate(entry.first)
            return CalendarPageText.stretch(from, TimeText.shortDate(entry.last))
        }
        return orList(dates.mapIndexed { index, date -> if (dates.getOrNull(index + 1)?.month == date.month) "${date.day}" else TimeText.shortDate(date) })
    }

    /**
     * The line under the dates in a list of days, for what the one figure of a day cannot say: the other days the sources give, how far a stretch goes, and the sources' note.
     * The Hijri month is not said again, it stands under the figure. Null when the figure says it all.
     */
    fun dayNote(day: SpecialDay): String? = when (val rule = day.rule) {
        is SpecialDay.Rule.OnDay -> day.note
        is SpecialDay.Rule.OneOf -> {
            val days = orList(rule.days.map { it.toString() })
            // The days first and the note after, in every kind of rule: the notes are the sources' own words and only framed.
            listOfNotNull(if (rule.days.size == 2) days else CalendarPageText.oneOf(days), day.note).joinToString(". ")
        }
        is SpecialDay.Rule.Range -> listOfNotNull(CalendarPageText.daysTo(rule.firstDay, rule.lastDay), day.note).joinToString(". ")
        is SpecialDay.Rule.LastFridayOf -> listOfNotNull(CalendarPageText.lastFriday, day.note).joinToString(". ")
    }

    /** "Today", "Tomorrow", the weekday within the coming week ("Thursday"), "in 12 days" beyond it, or "Over". */
    fun timing(timing: DayTiming, today: CalendarDay): String = when (timing) {
        DayTiming.Today -> SharedPagesText.today
        DayTiming.Passed -> CalendarPageText.over
        is DayTiming.Upcoming -> when {
            timing.daysLeft == 1 -> SharedTimeText.tomorrow
            // A week from today has the same weekday as today, so from there on the days are counted.
            timing.daysLeft < DAYS_OF_A_WEEK -> TimeText.weekdayName(today.plusDays(timing.daysLeft).dayOfWeek)
            else -> CalendarPageText.inDays(timing.daysLeft)
        }
    }

    /** The line that says a date is not backed by two sources, with the range that is. */
    fun notConfirmed(count: HijriCount): String? {
        if (count != HijriCount.UmmAlQura) return null
        return CalendarPageText.notConfirmed(UmmAlQuraTable.FIRST_CONFIRMED_YEAR, UmmAlQuraTable.LAST_CONFIRMED_YEAR)
    }

    /** What the reader can read under a special day on the calendar: that the date follows the count and the adjustment, and why a day can be a day away. */
    fun dayExplanation(day: SpecialDay, settings: CalendarSettings): Pair<String, String> {
        val short = CalendarPageText.followsCount(countLine(settings))
        val several = if (day.rule is SpecialDay.Rule.OneOf) CalendarPageText.severalDates + " " else ""
        val long = several + CalendarPageText.whyDiffers
        return short to long
    }

    /** The three ways of counting in two sizes: a short text and a longer one behind "Read more". The facts are from Project_Manag/Docs/Calendar/calculations.md. */
    fun countShort(count: HijriCount): String = when (count) {
        HijriCount.UmmAlQura -> CalendarSettingsText.aboutUmmAlQura
        HijriCount.TabularCivil -> CalendarSettingsText.aboutCivil
        HijriCount.TabularAstronomical -> CalendarSettingsText.aboutAstronomical
    }

    fun countLong(count: HijriCount): String = when (count) {
        HijriCount.UmmAlQura ->
            CalendarSettingsText.moreUmmAlQura(UmmAlQuraTable.FIRST_CONFIRMED_YEAR, UmmAlQuraTable.LAST_CONFIRMED_YEAR, UmmAlQuraTable.FIRST_YEAR, UmmAlQuraTable.LAST_YEAR)
        HijriCount.TabularCivil ->
            CalendarSettingsText.moreCivil
        HijriCount.TabularAstronomical ->
            CalendarSettingsText.moreAstronomical
    }

    /** The range the chosen count can state, said plainly. */
    fun rangeLine(count: HijriCount): String = when (count) {
        HijriCount.UmmAlQura -> CalendarSettingsText.rangeUmmAlQura(UmmAlQuraTable.FIRST_CONFIRMED_YEAR, UmmAlQuraTable.LAST_CONFIRMED_YEAR, HijriConverter.firstYear(count), HijriConverter.lastYear(count))
        HijriCount.TabularCivil, HijriCount.TabularAstronomical -> CalendarSettingsText.rangeTabular(HijriConverter.firstYear(count), HijriConverter.lastYear(count))
    }

    /** "a", "a or b", "a, b or c". */
    private fun orList(items: List<String>): String = if (items.size == 1) items.first() else SharedTimeText.or(items.dropLast(1).reduce { first, second -> SharedStatesText.comma(first, second) }, items.last())
}
