package com.example.quran.core.calendar.count

import com.example.quran.core.language.words.CalendarDaysText
import com.example.quran.core.time.CalendarDay

/** The ways of counting the Hijri months, named wherever a date is shown (Project_Manag/Docs/Calendar/calculations.md). */
enum class HijriCount(private val displayNameWords: () -> String) {
    /** The calendar of Saudi Arabia from a table of the month starts. Confirmed only for 1420 to 1450 AH (17 April 1999 to 13 May 2029). */
    UmmAlQura({ CalendarDaysText.ummAlQura }),

    /** The fixed rule of the 30 year cycle with the epoch on Friday, 16 July 622 (Julian). */
    TabularCivil({ CalendarDaysText.civil }),

    /** The same rule with the epoch a day earlier, Thursday 15 July 622. */
    TabularAstronomical({ CalendarDaysText.astronomical });

    val displayName: String get() = displayNameWords()
}

/** A Hijri date and whether it can be trusted: `confirmed` is false for an Umm al-Qura year that two independent sources do not agree on, and the screen says so. */
data class HijriDay(val date: HijriDate, val confirmed: Boolean)

/**
 * Gregorian to Hijri and back, in the way of counting the reader chose and with the reader's own adjustment of up to [MAX_ADJUSTMENT_DAYS] days. The adjustment moves the Hijri date
 * of a day, never the Gregorian date, and it moves it forward the way Aladhan's does: with +1 the Hijri date of today is the one the count gives for tomorrow, with -1 the one it gave
 * yesterday. A reader whose country begins a month a day after the count needs -1. A day or a month the count cannot answer stops with a message that says why (no guess,
 * Project_Manag/Docs/Decisions/prayer_And_Calendar_Code.md).
 */
object HijriConverter {
    const val MAX_ADJUSTMENT_DAYS = 2
    const val TABULAR_LAST_PAGE_YEAR = 3000

    fun toHijri(day: CalendarDay, count: HijriCount, adjustmentDays: Int = 0): HijriDay {
        requireAdjustment(adjustmentDays)
        val epochDay = day.epochDay + adjustmentDays
        return when (count) {
            HijriCount.UmmAlQura -> UmmAlQuraCount.toHijri(epochDay).let { HijriDay(it, UmmAlQuraCount.isConfirmed(it.year)) }
            HijriCount.TabularCivil -> HijriDay(TabularCount.toHijri(epochDay, TabularCount.Epoch.Civil), confirmed = true)
            HijriCount.TabularAstronomical -> HijriDay(TabularCount.toHijri(epochDay, TabularCount.Epoch.Astronomical), confirmed = true)
        }
    }

    fun toGregorian(date: HijriDate, count: HijriCount, adjustmentDays: Int = 0): CalendarDay {
        requireAdjustment(adjustmentDays)
        val epochDay = when (count) {
            HijriCount.UmmAlQura -> UmmAlQuraCount.toEpochDay(date)
            HijriCount.TabularCivil -> TabularCount.toEpochDay(date, TabularCount.Epoch.Civil)
            HijriCount.TabularAstronomical -> TabularCount.toEpochDay(date, TabularCount.Epoch.Astronomical)
        }
        return CalendarDay.fromEpochDay(epochDay - adjustmentDays)
    }

    /**
     * Whether the count can say the Hijri date of this Gregorian day with this adjustment: Umm al-Qura only inside its table, a tabular count from its first day on. The pages ask
     * before they convert and say why in words when the answer is no, and [toHijri] still stops with a message for a caller that did not ask.
     */
    fun canAnswer(day: CalendarDay, count: HijriCount, adjustmentDays: Int = 0): Boolean {
        requireAdjustment(adjustmentDays)
        val epochDay = day.epochDay + adjustmentDays
        return when (count) {
            HijriCount.UmmAlQura -> UmmAlQuraCount.coversEpochDay(epochDay)
            HijriCount.TabularCivil -> TabularCount.coversEpochDay(epochDay, TabularCount.Epoch.Civil)
            HijriCount.TabularAstronomical -> TabularCount.coversEpochDay(epochDay, TabularCount.Epoch.Astronomical)
        }
    }

    /** How many days a month of the Hijri year has (29 or 30) in this way of counting. */
    fun monthLength(year: Int, month: Int, count: HijriCount): Int = when (count) {
        HijriCount.UmmAlQura -> UmmAlQuraCount.monthLength(year, month)
        HijriCount.TabularCivil, HijriCount.TabularAstronomical -> TabularCount.monthLength(year, month)
    }

    /** The first Hijri year the calendar page lets the reader open in this count: the start of the table for Umm al-Qura, the first year for the tabular counts. */
    fun firstYear(count: HijriCount): Int = when (count) {
        HijriCount.UmmAlQura -> UmmAlQuraTable.FIRST_YEAR
        HijriCount.TabularCivil, HijriCount.TabularAstronomical -> 1
    }

    /**
     * The last Hijri year the calendar page lets the reader open: the end of the table for Umm al-Qura. The tabular counts have no end, the page stops at
     * [TABULAR_LAST_PAGE_YEAR] (about the year 3530 CE) because nobody reads further and a limit is clearer than an arrow that never ends.
     */
    fun lastYear(count: HijriCount): Int = when (count) {
        HijriCount.UmmAlQura -> UmmAlQuraTable.LAST_YEAR
        HijriCount.TabularCivil, HijriCount.TabularAstronomical -> TABULAR_LAST_PAGE_YEAR
    }

    /** Whether a date of this Hijri year can be trusted in this count: Umm al-Qura only inside the years two independent sources agree on, the tabular counts always (exact to their rule). */
    fun isConfirmed(year: Int, count: HijriCount): Boolean = count != HijriCount.UmmAlQura || UmmAlQuraCount.isConfirmed(year)

    private fun requireAdjustment(days: Int) = require(days in -MAX_ADJUSTMENT_DAYS..MAX_ADJUSTMENT_DAYS) {
        "The adjustment of the Hijri date is at most $MAX_ADJUSTMENT_DAYS days either way, $days was asked for"
    }
}
