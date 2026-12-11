// Taken over from Adhan (https://github.com/batoulapps/adhan-kotlin, commit e23d143, files data/TimeComponents.kt and data/CalendarUtil.kt).
// MIT License, Copyright (c) 2016 Batoul Apps. The full notice is AdhanLicense.MIT, shown on the credits page, and the decision is Project_Manag/Docs/Decisions/prayer_And_Calendar_Code.md.
// Changed by us: the time is whole seconds since 1970 in UTC (Long) instead of kotlinx-datetime's LocalDateTime and Instant, the arithmetic is the same.
package com.example.quran.core.prayer.times

import com.example.quran.core.prayer.model.Rounding
import kotlin.math.floor

/**
 * The moment, in whole seconds since 1970-01-01T00:00:00Z, of [hours] after the start of a UTC day. The sun formulas give the hours as a number such as
 * 12.3456 that can be below 0 or above 24 near the date line. The hour, the minute and the second are floored one after the other exactly as Adhan does,
 * so the seconds are the ones of the library. A number that is not a number (the sun never gets there) is null.
 */
internal fun utcSecondsAt(hours: Double, dayStartUtcSeconds: Long): Long? {
    if (hours.isInfinite() || hours.isNaN()) return null
    val wholeHours = floor(hours)
    val minutes = floor((hours - wholeHours) * 60.0)
    val seconds = floor((hours - (wholeHours + minutes / 60.0)) * 60 * 60)
    return dayStartUtcSeconds + wholeHours.toLong() * 3600 + minutes.toLong() * 60 + seconds.toLong()
}

/** The moment cut to a whole minute the way the method rounds: to the nearest (30 seconds up), always up, or not at all. */
internal fun roundedToMinute(utcSeconds: Long, rounding: Rounding): Long {
    val second = utcSeconds.mod(SECONDS_PER_MINUTE)
    val wholeMinute = utcSeconds - second
    return when (rounding) {
        Rounding.NEAREST -> if (second >= SECONDS_PER_MINUTE / 2) wholeMinute + SECONDS_PER_MINUTE else wholeMinute
        Rounding.UP -> if (second > 0) wholeMinute + SECONDS_PER_MINUTE else wholeMinute
        Rounding.NONE -> utcSeconds
    }
}

internal const val SECONDS_PER_MINUTE = 60L
