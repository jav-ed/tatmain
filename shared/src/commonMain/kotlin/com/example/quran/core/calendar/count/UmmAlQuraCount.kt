package com.example.quran.core.calendar.count

/**
 * The Umm al-Qura count, read from [UmmAlQuraTable]: the table says on which day each year begins and how long each month is, and a date is found by looking it up.
 * Only the years of the table (1300 to 1600 AH) can be answered, and only [UmmAlQuraTable.FIRST_CONFIRMED_YEAR] to [UmmAlQuraTable.LAST_CONFIRMED_YEAR] are confirmed by two
 * independent sources. A year outside the table is a hard error with a message, never a guess.
 */
internal object UmmAlQuraCount {
    fun isConfirmed(year: Int): Boolean = year in UmmAlQuraTable.FIRST_CONFIRMED_YEAR..UmmAlQuraTable.LAST_CONFIRMED_YEAR

    fun monthLength(year: Int, month: Int): Int {
        requireInTable(year)
        require(month in 1..12) { "Hijri month $month does not exist: a month is 1 to 12" }
        return if ((UmmAlQuraTable.MONTH_MASKS[index(year)] shr (12 - month)) and 1 == 1) 30 else 29
    }

    fun toEpochDay(date: HijriDate): Long {
        requireInTable(date.year)
        require(date.day <= monthLength(date.year, date.month)) { "${date.day} ${date.monthName} ${date.year} does not exist in the Umm al-Qura count: the month has ${monthLength(date.year, date.month)} days" }
        val monthsBefore = (1 until date.month).sumOf { monthLength(date.year, it) }
        return UmmAlQuraTable.START_EPOCH_DAYS[index(date.year)] + monthsBefore + date.day - 1L
    }

    private val firstEpochDay: Long get() = UmmAlQuraTable.START_EPOCH_DAYS.first().toLong()
    private val lastEpochDay: Long get() = UmmAlQuraTable.START_EPOCH_DAYS.last() + (1..12).sumOf { monthLength(UmmAlQuraTable.LAST_YEAR, it) } - 1L

    /** Whether the table has the day: from the first day of 1300 AH to the last day of 1600 AH. */
    fun coversEpochDay(epochDay: Long): Boolean = epochDay in firstEpochDay..lastEpochDay

    fun toHijri(epochDay: Long): HijriDate {
        val years = UmmAlQuraTable.START_EPOCH_DAYS
        require(coversEpochDay(epochDay)) {
            "Day $epochDay (counted from 1970-01-01) is outside the Umm al-Qura table, which covers the Hijri years ${UmmAlQuraTable.FIRST_YEAR} to ${UmmAlQuraTable.LAST_YEAR}"
        }
        // The last year that begins on or before the day, by bisection over the sorted starts.
        var low = 0
        var high = years.size - 1
        while (low < high) {
            val middle = (low + high + 1) / 2
            if (years[middle] <= epochDay) low = middle else high = middle - 1
        }
        val year = UmmAlQuraTable.FIRST_YEAR + low
        var dayOfYear = (epochDay - years[low]).toInt()
        for (month in 1..12) {
            val length = monthLength(year, month)
            if (dayOfYear < length) return HijriDate(year, month, dayOfYear + 1)
            dayOfYear -= length
        }
        error("Day $epochDay is not inside the Hijri year $year of the Umm al-Qura table: the table has a gap")
    }

    private fun index(year: Int) = year - UmmAlQuraTable.FIRST_YEAR

    private fun requireInTable(year: Int) = require(year in UmmAlQuraTable.FIRST_YEAR..UmmAlQuraTable.LAST_YEAR) {
        "The Umm al-Qura table covers the Hijri years ${UmmAlQuraTable.FIRST_YEAR} to ${UmmAlQuraTable.LAST_YEAR}, year $year is outside it"
    }
}
