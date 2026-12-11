package com.example.quran.core.prayer.times

import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Rounding

/**
 * The middle of the night and the start of its last third, the time to stand for the night prayer. The night runs from Maghrib to the next **sunrise** (the usual way of the
 * sources, praytimes.org and Aladhan), and for the two methods of the Shia schools (the Institute of Geophysics of Tehran and Leva Institute of Qum) from Maghrib to the next
 * **Fajr**, the Jafari way. This is the owner's decision by default (2026-10-11); Adhan's own `SunnahTimes` takes every method the Jafari way. Both times are rounded to the
 * nearest minute, in whole seconds since 1970 in UTC.
 */
class NightTimes(today: PrayerTimes, tomorrow: PrayerTimes, method: CalculationMethod) {
    /** Whether the night ends at Fajr (the Jafari way) and not at sunrise. */
    val endsAtFajr: Boolean = method == CalculationMethod.Jafari || method == CalculationMethod.Tehran

    val middleOfTheNight: Long

    val lastThirdOfTheNight: Long

    init {
        val end = if (endsAtFajr) tomorrow.fajr else tomorrow.sunrise
        val length = end - today.maghrib
        require(length > 0) { "The night from Maghrib on ${today.day} ends before it begins (${tomorrow.day}): the times are not in order" }
        middleOfTheNight = roundedToMinute(today.maghrib + length / 2, Rounding.NEAREST)
        lastThirdOfTheNight = roundedToMinute(today.maghrib + length * 2 / 3, Rounding.NEAREST)
    }
}
