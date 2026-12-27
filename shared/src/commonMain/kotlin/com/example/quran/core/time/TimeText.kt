package com.example.quran.core.time

import com.example.quran.core.language.words.SharedTimeText
import kotlin.math.abs

/**
 * The words of times and dates, in one place so every screen says them the same way. They are our own words around numbers and
 * the names of days and months; the sentences are in words/<language>/shared/time.json.
 */
object TimeText {
    private val WEEKDAYS get() = listOf(SharedTimeText.monday, SharedTimeText.tuesday, SharedTimeText.wednesday, SharedTimeText.thursday, SharedTimeText.friday, SharedTimeText.saturday, SharedTimeText.sunday)
    private val WEEKDAYS_SHORT get() = listOf(SharedTimeText.mon, SharedTimeText.tue, SharedTimeText.wed, SharedTimeText.thu, SharedTimeText.fri, SharedTimeText.sat, SharedTimeText.sun)
    private val MONTHS
        get() = with(SharedTimeText) { listOf(january, february, march, april, may, june, july, august, september, october, november, december) }
    private val MONTHS_SHORT get() = with(SharedTimeText) { listOf(jan, feb, mar, apr, mayShort, jun, jul, aug, sep, oct, nov, dec) }

    /** "Tuesday 13 October 2026". */
    fun dayText(day: CalendarDay): String = SharedTimeText.fullDay(WEEKDAYS[day.dayOfWeek - 1], day.day, MONTHS[day.month - 1], day.year)

    /** "13 Oct": a day without its weekday and its year, for a line that already says which year it is. */
    fun shortDate(day: CalendarDay): String = SharedTimeText.shortDay(day.day, monthShort(day.month))

    /** "13 October 2026": a day without its weekday. */
    fun dateText(day: CalendarDay): String = SharedTimeText.day(day.day, monthName(day.month), day.year)

    /** "October 2026". */
    fun monthOfYear(month: Int, year: Int): String = SharedTimeText.monthOfYear(monthName(month), year)

    /** "October 2026", "September to October 2026" or "December 2026 to January 2027": the Gregorian months the days from [first] to [last] fall in, each month named once. */
    fun monthSpan(first: CalendarDay, last: CalendarDay): String = when {
        first.year == last.year && first.month == last.month -> monthOfYear(first.month, first.year)
        first.year == last.year -> SharedTimeText.monthsInYear(monthName(first.month), monthName(last.month), first.year)
        else -> SharedTimeText.months(monthName(first.month), first.year, monthName(last.month), last.year)
    }

    /** "October", the name of a month of the Gregorian calendar (1 to 12). */
    fun monthName(month: Int): String {
        require(month in 1..MONTHS.size) { "Month $month does not exist: a month is 1 to 12" }
        return MONTHS[month - 1]
    }

    /** "Oct", for a narrow place. */
    fun monthShort(month: Int): String {
        require(month in 1..MONTHS_SHORT.size) { "Month $month does not exist: a month is 1 to 12" }
        return MONTHS_SHORT[month - 1]
    }

    /** "Mon" for ISO day 1 to "Sun" for 7: the head of a column of a month grid. */
    fun weekdayShort(isoDay: Int): String {
        require(isoDay in 1..WEEKDAYS.size) { "Day of the week $isoDay does not exist: Monday is 1 and Sunday is 7" }
        return WEEKDAYS_SHORT[isoDay - 1]
    }

    /** "Monday" for ISO day 1 to "Sunday" for 7. */
    fun weekdayName(isoDay: Int): String {
        require(isoDay in 1..WEEKDAYS.size) { "Day of the week $isoDay does not exist: Monday is 1 and Sunday is 7" }
        return WEEKDAYS[isoDay - 1]
    }

    /** "UTC+3", "UTC+5:30", "UTC-4" or "UTC": how far a place's clock is from the world's, which says more to a reader than the name of a time zone. */
    fun utcOffsetText(offsetSeconds: Int): String {
        if (offsetSeconds == 0) return "UTC"
        val totalMinutes = abs(offsetSeconds) / SECONDS_PER_MINUTE
        val minutes = totalMinutes % MINUTES_PER_HOUR
        return "UTC" + (if (offsetSeconds > 0) "+" else "-") + totalMinutes / MINUTES_PER_HOUR + if (minutes == 0) "" else ":" + minutes.toString().padStart(2, '0')
    }

    /** "05:12" in the 24-hour style and "5:12 AM" in the 12-hour one, for a number of seconds since midnight on the wall. A time past midnight (a day that ends late) counts on. */
    fun clockText(secondOfDay: Int, use24Hours: Boolean): String {
        val minuteOfDay = (secondOfDay.mod(CalendarDay.SECONDS_PER_DAY.toInt())) / SECONDS_PER_MINUTE
        val hour = minuteOfDay / MINUTES_PER_HOUR
        val minute = minuteOfDay % MINUTES_PER_HOUR
        val minutes = minute.toString().padStart(2, '0')
        if (use24Hours) return "${hour.toString().padStart(2, '0')}:$minutes"
        val shownHour = if (hour % HALF_DAY_HOURS == 0) HALF_DAY_HOURS else hour % HALF_DAY_HOURS
        return "$shownHour:$minutes ${if (hour < HALF_DAY_HOURS) "AM" else "PM"}"
    }

    /**
     * How long until a time, in the words of a clock face: "in 2 h 14 min", "in 40 min", "in less than a minute". The minutes count up (14 min 20 s is 15 min), because
     * the times are shown to the minute and the reader reads the difference of two clock faces. [seconds] is not negative: a time that has come is no longer ahead.
     */
    fun timeLeftText(seconds: Long): String = timeLeft(seconds, spoken = false)

    /** The same as [timeLeftText] for a screen reader, with the units spelled out ("in 2 hours 14 minutes"). */
    fun timeLeftSpoken(seconds: Long): String = timeLeft(seconds, spoken = true)

    private fun timeLeft(seconds: Long, spoken: Boolean): String {
        require(seconds >= 0) { "A time that is ahead has not passed: $seconds seconds left" }
        if (seconds < SECONDS_PER_MINUTE) return SharedTimeText.inAMoment
        val minutes = ((seconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE).toInt()
        val hours = minutes / MINUTES_PER_HOUR
        val rest = minutes % MINUTES_PER_HOUR
        return when {
            hours == 0 -> if (spoken) SharedTimeText.inTime(SharedTimeText.minuteCount(rest)) else SharedTimeText.inMinutes(rest)
            rest == 0 -> if (spoken) SharedTimeText.inTime(SharedTimeText.hourCount(hours)) else SharedTimeText.inHours(hours)
            spoken -> SharedTimeText.inHoursAndMinutes(SharedTimeText.hourCount(hours), SharedTimeText.minuteCount(rest))
            else -> SharedTimeText.inHoursMinutes(hours, rest)
        }
    }

    private const val SECONDS_PER_MINUTE = 60
    private const val MINUTES_PER_HOUR = 60
    private const val HALF_DAY_HOURS = 12
}
