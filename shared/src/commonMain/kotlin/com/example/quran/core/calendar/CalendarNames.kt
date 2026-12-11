package com.example.quran.core.calendar

import com.example.quran.core.calendar.count.HijriConverter

/**
 * How the way of counting is named wherever a date is shown, so a Hijri date is never taken for the only way to count: "Umm al-Qura", "Tabular, civil · 1 day later". The calendar pages
 * and the prayer times page say it the same way. The adjustment is said in words and not in signs: a country that begins a month a day after the count is "1 day later" (the converter's -1).
 */
object CalendarNames {
    fun countLine(settings: CalendarSettings): String =
        if (settings.adjustmentDays == 0) settings.count.displayName else "${settings.count.displayName} · ${adjustment(settings.adjustmentDays).replaceFirstChar { it.lowercase() }}"

    fun adjustment(days: Int): String {
        require(days in -HijriConverter.MAX_ADJUSTMENT_DAYS..HijriConverter.MAX_ADJUSTMENT_DAYS) { "The adjustment of the Hijri date is at most ${HijriConverter.MAX_ADJUSTMENT_DAYS} days either way, $days was given" }
        return when {
            days == 0 -> "As counted"
            days == 1 -> "1 day earlier"
            days == -1 -> "1 day later"
            days > 0 -> "$days days earlier"
            else -> "${-days} days later"
        }
    }
}
