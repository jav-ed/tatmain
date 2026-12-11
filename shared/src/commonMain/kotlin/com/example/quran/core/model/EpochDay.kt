package com.example.quran.core.model

/**
 * A day of the calendar as the days since 1970-01-01 (day 0), counted in the reader's own time zone, which is how the reading goal (feature P6) counts days.
 * Only whole days are kept, so there is no time zone in the number and a phone that crosses a time zone does not lose a day.
 */
object EpochDay {
    /** The day that holds the moment [epochMillis], where [offsetMillis] is how far the reader's time zone is ahead of UTC at that moment. */
    fun of(epochMillis: Long, offsetMillis: Long): Long = (epochMillis + offsetMillis).floorDiv(MILLIS_PER_DAY)

    /** The date of [day] written as "14 April 2027". */
    fun text(day: Long): String {
        val (year, month, dayOfMonth) = civil(day)
        return "$dayOfMonth ${MONTHS[month - 1]} $year"
    }

    /** The date of [day] written as "2027-04-14", for names of files. */
    fun iso(day: Long): String {
        val (year, month, dayOfMonth) = civil(day)
        return "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-${dayOfMonth.toString().padStart(2, '0')}"
    }

    // The civil date of a day count, by the well known days-to-civil algorithm: the year starts in March, so the leap day is the last day of it.
    internal fun civil(day: Long): Triple<Int, Int, Int> {
        val shifted = day + 719_468
        val era = shifted.floorDiv(146_097)
        val dayOfEra = shifted - era * 146_097
        val yearOfEra = (dayOfEra - dayOfEra / 1_460 + dayOfEra / 36_524 - dayOfEra / 146_096) / 365
        val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
        val monthIndex = (5 * dayOfYear + 2) / 153
        val dayOfMonth = (dayOfYear - (153 * monthIndex + 2) / 5 + 1).toInt()
        val month = (if (monthIndex < 10) monthIndex + 3 else monthIndex - 9).toInt()
        val year = (yearOfEra + era * 400 + if (month <= 2) 1 else 0).toInt()
        return Triple(year, month, dayOfMonth)
    }

    private const val MILLIS_PER_DAY = 86_400_000L

    private val MONTHS = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
}
