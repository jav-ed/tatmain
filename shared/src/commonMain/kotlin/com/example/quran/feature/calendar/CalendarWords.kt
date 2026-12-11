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
        if (count != HijriCount.UmmAlQura) return "$dayText is before the first day of the ${count.displayName} count, which begins in July 622. A date after it can always be counted."
        val first = HijriConverter.toGregorian(HijriDate(HijriConverter.firstYear(count), 1, 1), count)
        val lastYear = HijriConverter.lastYear(count)
        val last = HijriConverter.toGregorian(HijriDate(lastYear, 12, HijriConverter.monthLength(lastYear, 12, count)), count)
        return "$dayText is outside the Umm al-Qura table. The table covers the Hijri years ${HijriConverter.firstYear(count)} to $lastYear AH, " +
            "${TimeText.monthName(first.month)} ${first.year} to ${TimeText.monthName(last.month)} ${last.year}. The tabular counts have no such end: choose one of them under Calendar settings."
    }

    /** What a screen reader says for a day of the grid: the day in both calendars, whether it is today and the days that matter on it. */
    fun cellSpoken(gregorian: CalendarDay, hijri: HijriDate, today: Boolean, special: List<SpecialDay>): String =
        buildList {
            add(TimeText.dayText(gregorian))
            add(hijri.toString())
            if (today) add("today")
            special.forEach { add(it.name) }
        }.joinToString(", ")

    /** When in the Hijri year a special day falls, in the way the sources give it: "10 Muharram", "20 or 21 Safar", "8 to 13 Dhul Hijjah", "The last Friday of Ramadan". */
    fun hijriWhen(day: SpecialDay): String {
        val rule = day.rule
        val month = HijriDate.MONTH_NAMES[rule.month - 1]
        return when (rule) {
            is SpecialDay.Rule.OnDay -> "${rule.day} $month"
            is SpecialDay.Rule.OneOf -> "${orList(rule.days.map { it.toString() })} $month"
            is SpecialDay.Rule.Range -> "${rule.firstDay} to ${rule.lastDay} $month"
            is SpecialDay.Rule.LastFridayOf -> "The last Friday of $month"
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
            return "$from to ${TimeText.shortDate(entry.last)}"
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
            listOfNotNull(if (rule.days.size == 2) days else "One of $days", day.note).joinToString(". ")
        }
        is SpecialDay.Rule.Range -> listOfNotNull("Days ${rule.firstDay} to ${rule.lastDay}", day.note).joinToString(". ")
        is SpecialDay.Rule.LastFridayOf -> listOfNotNull("The last Friday of the month", day.note).joinToString(". ")
    }

    /** "Today", "Tomorrow", the weekday within the coming week ("Thursday"), "in 12 days" beyond it, or "Over". */
    fun timing(timing: DayTiming, today: CalendarDay): String = when (timing) {
        DayTiming.Today -> "Today"
        DayTiming.Passed -> "Over"
        is DayTiming.Upcoming -> when {
            timing.daysLeft == 1 -> "Tomorrow"
            // A week from today has the same weekday as today, so from there on the days are counted.
            timing.daysLeft < DAYS_OF_A_WEEK -> TimeText.weekdayName(today.plusDays(timing.daysLeft).dayOfWeek)
            else -> "in ${timing.daysLeft} days"
        }
    }

    /** The line that says a date is not backed by two sources, with the range that is. */
    fun notConfirmed(count: HijriCount): String? {
        if (count != HijriCount.UmmAlQura) return null
        return "Not confirmed for this year. The two tables the app can compare agree only for ${UmmAlQuraTable.FIRST_CONFIRMED_YEAR} to ${UmmAlQuraTable.LAST_CONFIRMED_YEAR} AH, so every date outside it is a calculation to take with care."
    }

    /** What the reader can read under a special day on the calendar: that the date follows the count and the adjustment, and why a day can be a day away. */
    fun dayExplanation(day: SpecialDay, settings: CalendarSettings): Pair<String, String> {
        val short = "The date follows your count, ${countLine(settings)}."
        val several = if (day.rule is SpecialDay.Rule.OneOf) "The sources give more than one date for this day, so every one of them is shown. " else ""
        val long = several + "Communities that begin a month by sighting the moon can keep this day a day earlier or later than a calendar that is counted. " +
            "To follow your own community, choose the adjustment under Calendar settings: it moves every Hijri date of the app by the same days."
        return short to long
    }

    /** The three ways of counting in two sizes: a short text and a longer one behind "Read more". The facts are from Project_Manag/Docs/Calendar/calculations.md. */
    fun countShort(count: HijriCount): String = when (count) {
        HijriCount.UmmAlQura -> "The calendar Saudi Arabia uses for its dates, from a table of the day each month begins."
        HijriCount.TabularCivil -> "A fixed rule with no table: months of 30 and 29 days in turn, and a cycle of 30 years with 11 leap years."
        HijriCount.TabularAstronomical -> "The same fixed rule, with the first year beginning a day earlier: every date is a day further on than in the civil count."
    }

    fun countLong(count: HijriCount): String = when (count) {
        HijriCount.UmmAlQura ->
            "Since 1423 AH a month begins when the conjunction comes before sunset and the moon sets after the sun at Makkah. The app holds the table of month starts. " +
                "Two independent copies of that table agree for ${UmmAlQuraTable.FIRST_CONFIRMED_YEAR} to ${UmmAlQuraTable.LAST_CONFIRMED_YEAR} AH (April 1999 to May 2029) and not outside it, " +
                "so the app states Umm al-Qura only for those years and marks every other date as not confirmed. The table itself reaches ${UmmAlQuraTable.FIRST_YEAR} to ${UmmAlQuraTable.LAST_YEAR} AH. " +
                "A community that begins its months by sighting the moon can be a day away from it: use the adjustment for that."
        HijriCount.TabularCivil ->
            "It works for every year, in the past and in the future, and always gives the same date. It can differ from the months seen with the moon by up to two days, " +
                "so it is the way to count when a date is far away or the table of Umm al-Qura does not reach it. The civil count begins the first year on Friday, 16 July 622 (Julian)."
        HijriCount.TabularAstronomical ->
            "Some references begin the first year on Thursday, 15 July 622 (Julian), a day before the civil count, so every date comes a day further on. " +
                "It is a fixed rule like the civil count, with no table, and works for every year."
    }

    /** The range the chosen count can state, said plainly. */
    fun rangeLine(count: HijriCount): String = when (count) {
        HijriCount.UmmAlQura -> "The app states ${UmmAlQuraTable.FIRST_CONFIRMED_YEAR} to ${UmmAlQuraTable.LAST_CONFIRMED_YEAR} AH. The pages open ${HijriConverter.firstYear(count)} to ${HijriConverter.lastYear(count)} AH, and dates outside the stated years say so."
        HijriCount.TabularCivil, HijriCount.TabularAstronomical -> "Every date is exact to the rule. The pages open ${HijriConverter.firstYear(count)} to ${HijriConverter.lastYear(count)} AH."
    }

    /** "a", "a or b", "a, b or c". */
    private fun orList(items: List<String>): String = if (items.size == 1) items.first() else items.dropLast(1).joinToString(", ") + " or " + items.last()
}
