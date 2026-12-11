package com.example.quran.core.prayer.times

import com.example.quran.core.prayer.model.CalculationParameters
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.time.CalendarDay

/**
 * The sun and the rules do not give a full set of prayer times for this day and place: above the polar circle in midsummer or midwinter, or where a
 * rule leaves two times on top of each other. The message names the day, the place, the method and what failed, because a missing time is shown to the
 * reader as a question with a choice (another rule, another place), never replaced by a made up time (Project_Manag/Docs/Azan/Prayer_Times/location_And_Privacy.md).
 * Adhan throws an empty IllegalStateException here, which says nothing.
 */
class PrayerTimesUnavailable(
    message: String,
    /** What failed, without the day, the place and the method: the part a screen can put into its own sentence. */
    val reason: String,
    /** True when the sun does not rise or set at the place on this day (a polar day or night), the case the reader can answer with the 48th parallel. */
    val sunDoesNotRiseOrSet: Boolean = false,
) : IllegalStateException(message)

internal fun describe(coordinates: Coordinates, day: CalendarDay, parameters: CalculationParameters, reason: String): String =
    "Prayer times for $day at latitude ${coordinates.latitude} and longitude ${coordinates.longitude} " +
        "(method ${parameters.method.displayName}, high latitude rule ${parameters.highLatitudeRule ?: "the one that suits the latitude"}) are not available: $reason."

internal fun unavailable(coordinates: Coordinates, day: CalendarDay, parameters: CalculationParameters, reason: String, sunDoesNotRiseOrSet: Boolean = false): PrayerTimesUnavailable =
    PrayerTimesUnavailable(describe(coordinates, day, parameters, reason), reason, sunDoesNotRiseOrSet)
