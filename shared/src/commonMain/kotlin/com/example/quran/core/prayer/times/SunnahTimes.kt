// Taken over from Adhan (https://github.com/batoulapps/adhan-kotlin, commit e23d143, file adhan/src/commonMain/kotlin/com/batoulapps/adhan2/SunnahTimes.kt).
// MIT License, Copyright (c) 2016 Batoul Apps. The full notice is AdhanLicense.MIT, shown on the credits page, and the decision is Project_Manag/Docs/Decisions/prayer_And_Calendar_Code.md.
// Changed by us: whole seconds since 1970 in UTC and our CalendarDay instead of kotlinx-datetime; the arithmetic is the same.
package com.example.quran.core.prayer.times

import com.example.quran.core.prayer.model.Rounding

/** The two times of the night that Adhan names, both in UTC seconds and rounded to the nearest minute. */
class SunnahTimes(prayerTimes: PrayerTimes) {
    /** The midpoint between Maghrib and Fajr. */
    val middleOfTheNight: Long

    /** The beginning of the last third of the period between Maghrib and Fajr, a recommended time to perform Qiyam. */
    val lastThirdOfTheNight: Long

    init {
        val tomorrowPrayerTimes = prayerTimes.copy(day = prayerTimes.day.plusDays(1))
        val nightDurationInSeconds = tomorrowPrayerTimes.fajr - prayerTimes.maghrib
        middleOfTheNight = roundedToMinute(prayerTimes.maghrib + (nightDurationInSeconds / 2.0).toInt(), Rounding.NEAREST)
        lastThirdOfTheNight = roundedToMinute(prayerTimes.maghrib + (nightDurationInSeconds * (2.0 / 3.0)).toInt(), Rounding.NEAREST)
    }
}
