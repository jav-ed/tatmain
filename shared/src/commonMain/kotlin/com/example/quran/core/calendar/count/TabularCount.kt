package com.example.quran.core.calendar.count

/**
 * The tabular Hijri calendar: a fixed rule with no table. A cycle of 30 years holds 11 leap years of 355 days and 19 years of 354, months alternate 30 and 29 days, and
 * the twelfth has 30 in a leap year. It is exact to the rule and can differ from the sighted months by a day or two; it has no end in either direction, so it is what the
 * reader has where Umm al-Qura is not confirmed. The formulas are the arithmetic of Reingold and Dershowitz, *Calendrical Calculations*, with days counted from the
 * "rata die" of 1 January of year 1 of the Gregorian calendar and turned into our epoch days by one subtraction. [epoch] is the day on which year 1 begins: Friday 16 July 622
 * (Julian) for the civil count, and the day before it, Thursday 15 July, for the astronomical one. Both epochs are checked against Aladhan's conversion in the tests.
 */
internal object TabularCount {
    enum class Epoch(val rataDie: Long) {
        Civil(227_015),
        Astronomical(227_014),
    }

    // The rata die of 1970-01-01.
    private const val RATA_DIE_OF_EPOCH_DAY_ZERO = 719_163L

    fun isLeapYear(year: Int): Boolean = (14 + 11 * year).mod(30) < 11

    fun monthLength(year: Int, month: Int): Int = when {
        month % 2 == 1 -> 30
        month == 12 && isLeapYear(year) -> 30
        else -> 29
    }

    /** The epoch day (days since 1970-01-01) of a Hijri date of the tabular count. The day must exist in its month. */
    fun toEpochDay(date: HijriDate, epoch: Epoch): Long {
        require(date.day <= monthLength(date.year, date.month)) { "${date.day} ${date.monthName} ${date.year} does not exist in the tabular count: the month has ${monthLength(date.year, date.month)} days" }
        return rataDie(date.year, date.month, date.day, epoch) - RATA_DIE_OF_EPOCH_DAY_ZERO
    }

    /** Whether the count has the day: every day from the epoch on. */
    fun coversEpochDay(epochDay: Long, epoch: Epoch): Boolean = epochDay + RATA_DIE_OF_EPOCH_DAY_ZERO >= epoch.rataDie

    fun toHijri(epochDay: Long, epoch: Epoch): HijriDate {
        val date = epochDay + RATA_DIE_OF_EPOCH_DAY_ZERO
        require(coversEpochDay(epochDay, epoch)) { "The tabular Hijri calendar begins on epoch day ${epoch.rataDie - RATA_DIE_OF_EPOCH_DAY_ZERO}, day $epochDay is before it" }
        val year = ((30 * (date - epoch.rataDie) + 10_646).floorDiv(10_631)).toInt()
        val daysBeforeInYear = date - rataDie(year, 1, 1, epoch)
        val month = ((11 * daysBeforeInYear + 330).floorDiv(325)).toInt()
        val day = (date - rataDie(year, month, 1, epoch) + 1).toInt()
        return HijriDate(year, month, day)
    }

    private fun rataDie(year: Int, month: Int, day: Int, epoch: Epoch): Long =
        day + 29L * (month - 1) + month / 2 + 354L * (year - 1) + (3 + 11L * year).floorDiv(30) + epoch.rataDie - 1
}
