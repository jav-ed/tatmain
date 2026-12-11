package com.example.quran.core.prayer.schedule

import com.example.quran.core.calendar.count.HijriDay
import com.example.quran.core.prayer.model.HighLatitudeRule
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.prayer.model.CalculationMethod

/** One of the six times of a day: the prayer, the moment in whole seconds since 1970 in UTC, and the seconds since midnight on the wall of the place at that moment. */
data class TimedPrayer(val prayer: Prayer, val utcSeconds: Long, val secondOfDay: Int)

/** The prayer that comes next, with the time left from the moment the outlook was made. [tomorrow] says it is the Fajr of the next day. */
data class UpcomingPrayer(val prayer: Prayer, val utcSeconds: Long, val secondOfDay: Int, val secondsLeft: Long, val tomorrow: Boolean)

/** The middle of the night and the start of its last third, as moments and as the clock of the place shows them. */
data class NightOutlook(val middle: TimedMoment, val lastThird: TimedMoment, val endsAtFajr: Boolean)

data class TimedMoment(val utcSeconds: Long, val secondOfDay: Int)

/** What the page tells the reader besides the times, where the day is not the plain case. */
sealed interface RuleNote {
    /** Fajr or Isha (or both) were set by the rule for far north places because the twilight does not reach the angle there today. */
    data class LimitedByRule(val prayers: List<Prayer>, val rule: HighLatitudeRule) : RuleNote

    /** The sun does not rise or set at the place today, and the reader chose the 48th parallel: the times are those of that latitude at the same longitude. */
    data class ParallelUsed(val latitude: Double) : RuleNote

    /** Isha of the Makkah method is [minutes] after Maghrib today, because it is Ramadan. */
    data class RamadanIsha(val minutes: Int) : RuleNote
}

/** What the prayer times page can be showing. Built by [prayerOutlook]. */
sealed interface PrayerOutlook {
    /** The reader has not chosen what the times need: the page asks, it does not guess. */
    data class NotSet(val needsPlace: Boolean, val needsMethod: Boolean) : PrayerOutlook

    /**
     * The sun and the rules give no times for this day and place. [reason] says why, [sunDoesNotRiseOrSet] is true for a polar day or night, where the reader can choose to
     * see the times of the 48th parallel.
     */
    data class Unavailable(val place: PrayerPlace, val day: CalendarDay, val reason: String, val sunDoesNotRiseOrSet: Boolean) : PrayerOutlook

    data class Ready(
        val place: PrayerPlace,
        val method: CalculationMethod,
        /** The wall date at the place. */
        val day: CalendarDay,
        /** The Hijri date of [day] in the reader's way of counting and with the reader's adjustment (Project_Manag/Docs/Calendar/calculations.md), or null where that count cannot answer. */
        val hijri: HijriDay?,
        /** Fajr, sunrise, Dhuhr, Asr, Maghrib and Isha of [day], in that order. */
        val times: List<TimedPrayer>,
        /** The prayer that comes next, or null when the next day's times cannot be worked out (said in [notes]). */
        val next: UpcomingPrayer?,
        /** The prayer that began last today, or [Prayer.NONE] before Fajr. */
        val current: Prayer,
        val night: NightOutlook?,
        /** Whether [day] is a Friday at the place: Dhuhr is then the Jumu'ah prayer. */
        val friday: Boolean,
        /** The direction of the Kaaba in degrees clockwise from true north. */
        val qiblaDegrees: Double,
        val notes: List<RuleNote>,
        /** The moment the outlook was made for, in whole seconds since 1970 in UTC. */
        val nowUtcSeconds: Long,
    ) : PrayerOutlook {
        fun timeOf(prayer: Prayer): TimedPrayer = times.single { it.prayer == prayer }
    }
}
