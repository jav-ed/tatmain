package com.example.quran.core.time

/**
 * One day of the Gregorian calendar, with no time of day and no time zone: the date a reader sees on a wall. It is the one date type of the prayer times
 * and the Islamic calendar, so the two never meet a second time model (Project_Manag/Docs/Decisions/prayer_And_Calendar_Code.md).
 * The arithmetic is the civil calendar algorithm with days counted from 1970-01-01 (the "epoch day"), valid for every year the app can be asked about.
 * A date that does not exist (the 30th of February) is broken data, so it stops with a message.
 */
data class CalendarDay(val year: Int, val month: Int, val day: Int) : Comparable<CalendarDay> {
    init {
        require(month in 1..12) { "Month $month of the year $year does not exist: a month is 1 to 12" }
        require(day in 1..daysInMonth(year, month)) { "Day $day does not exist in month $month of $year: it has ${daysInMonth(year, month)} days" }
    }

    /** 1 for the first of January. */
    val dayOfYear: Int
        get() = (1 until month).sumOf { daysInMonth(year, it) } + day

    /** Days since 1970-01-01, negative before it. */
    val epochDay: Long
        get() {
            // March is the first month of the counting year, so the leap day is its last day.
            val y = (if (month <= 2) year - 1 else year).toLong()
            val era = y.floorDiv(YEARS_PER_ERA)
            val yearOfEra = y - era * YEARS_PER_ERA
            val dayOfCountingYear = (153L * (if (month > 2) month - 3 else month + 9) + 2) / 5 + day - 1
            val dayOfEra = yearOfEra * 365 + yearOfEra / 4 - yearOfEra / 100 + dayOfCountingYear
            return era * DAYS_PER_ERA + dayOfEra - DAYS_FROM_YEAR_0_TO_1970
        }

    /** 1 for Monday to 7 for Sunday (ISO 8601). 1970-01-01 was a Thursday. */
    val dayOfWeek: Int
        get() = (epochDay + 3).mod(7L).toInt() + 1

    /** The start of this day in UTC, in seconds since 1970-01-01T00:00:00Z. */
    val startUtcSeconds: Long get() = epochDay * SECONDS_PER_DAY

    fun plusDays(days: Int): CalendarDay = fromEpochDay(epochDay + days)

    override fun compareTo(other: CalendarDay): Int = epochDay.compareTo(other.epochDay)

    override fun toString(): String = "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"

    companion object {
        const val SECONDS_PER_DAY = 86_400L
        private const val YEARS_PER_ERA = 400L
        private const val DAYS_PER_ERA = 146_097L
        private const val DAYS_FROM_YEAR_0_TO_1970 = 719_468L

        fun isLeapYear(year: Int): Boolean = year % 4 == 0 && !(year % 100 == 0 && year % 400 != 0)

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> error("Month $month does not exist: a month is 1 to 12")
        }

        fun fromEpochDay(epochDay: Long): CalendarDay {
            val shifted = epochDay + DAYS_FROM_YEAR_0_TO_1970
            val era = shifted.floorDiv(DAYS_PER_ERA)
            val dayOfEra = shifted - era * DAYS_PER_ERA
            val yearOfEra = (dayOfEra - dayOfEra / 1460 + dayOfEra / 36524 - dayOfEra / 146096) / 365
            val dayOfCountingYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
            val monthFromMarch = (5 * dayOfCountingYear + 2) / 153
            val day = (dayOfCountingYear - (153 * monthFromMarch + 2) / 5 + 1).toInt()
            val month = (if (monthFromMarch < 10) monthFromMarch + 3 else monthFromMarch - 9).toInt()
            val year = (yearOfEra + era * YEARS_PER_ERA).toInt() + if (month <= 2) 1 else 0
            return CalendarDay(year, month, day)
        }

        /** The day that [utcSeconds] falls on at a place whose clock is [offsetSeconds] ahead of UTC: how a reader's wall date follows from a moment. */
        fun fromUtcSeconds(utcSeconds: Long, offsetSeconds: Int): CalendarDay = fromEpochDay((utcSeconds + offsetSeconds).floorDiv(SECONDS_PER_DAY))
    }
}
