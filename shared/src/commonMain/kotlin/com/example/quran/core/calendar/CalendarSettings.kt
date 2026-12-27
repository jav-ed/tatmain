package com.example.quran.core.calendar

import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.language.words.CalendarDaysText
import com.example.quran.core.language.words.SharedTimeText

/** The day a week begins on in the month grid. The reader chooses, because the weeks of a Muslim reader begin on a Saturday, a Sunday or a Monday (owner's rule: a setting beats a fixed taste). */
enum class WeekStart(private val labelWords: () -> String, val isoDay: Int) {
    Saturday({ SharedTimeText.saturday }, 6),
    Sunday({ SharedTimeText.sunday }, 7),
    Monday({ SharedTimeText.monday }, 1);

    val label: String get() = labelWords()
}

/**
 * Which calendar a date is written in first, with the other one always beside it and never left out. The app is for Muslims, so the Hijri date leads until the reader chooses the
 * Gregorian one (owner's rule, 2026-10-12: a reader should not meet the Gregorian calendar pushed ahead of their own).
 */
enum class DateLead(private val labelWords: () -> String) {
    Hijri({ CalendarDaysText.hijri }),
    Gregorian({ CalendarDaysText.gregorian });

    val label: String get() = labelWords()

    val other: DateLead get() = if (this == Hijri) Gregorian else Hijri
}

/**
 * What the reader chose for the Islamic calendar: the way of counting, the adjustment of the Hijri date in days (the sign is [HijriConverter]'s: +1 puts the date a day ahead, so
 * a reader whose country begins a month a day after the count needs -1), the day the weeks of the month grid begin on, and which calendar a date is written in first ([DateLead]).
 * The defaults are the way the app counted before the reader could choose: Umm al-Qura, no adjustment (Project_Manag/Docs/Calendar/calculations.md), with the Hijri date leading.
 * The adjustment moves the Hijri date only, never the Gregorian one. [dayMoons] shows the moon of its night on every day of the month grid; off by default, so the figures stay calm.
 */
data class CalendarSettings(
    val count: HijriCount = HijriCount.UmmAlQura,
    val adjustmentDays: Int = 0,
    val weekStart: WeekStart = WeekStart.Monday,
    val lead: DateLead = DateLead.Hijri,
    val dayMoons: Boolean = false,
) {
    init {
        require(adjustmentDays in -HijriConverter.MAX_ADJUSTMENT_DAYS..HijriConverter.MAX_ADJUSTMENT_DAYS) {
            "The adjustment of the Hijri date is at most ${HijriConverter.MAX_ADJUSTMENT_DAYS} days either way, $adjustmentDays was given"
        }
    }
}
