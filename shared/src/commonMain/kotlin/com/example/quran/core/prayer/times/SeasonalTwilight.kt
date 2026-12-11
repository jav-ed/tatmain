// Taken over from Adhan (https://github.com/batoulapps/adhan-kotlin, commit e23d143, file adhan/src/commonMain/kotlin/com/batoulapps/adhan2/PrayerTimes.kt, the companion object).
// MIT License, Copyright (c) 2016 Batoul Apps. The full notice is AdhanLicense.MIT, shown on the credits page, and the decision is Project_Manag/Docs/Decisions/prayer_And_Calendar_Code.md.
// Changed by us: moved out of PrayerTimes into its own file, the times are seconds since 1970 in UTC; the numbers and the formulas are untouched.
package com.example.quran.core.prayer.times

import com.example.quran.core.prayer.model.Shafaq
import com.example.quran.core.time.CalendarDay
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The seasonal twilight of the Moonsighting Committee: Fajr and Isha are not at an angle but a number of minutes before sunrise and after sunset that
 * depends on the latitude and on the days since the solstice (the formula and its constants are the ones Adhan has, equal to the committee's own London table).
 */
internal object SeasonalTwilight {
    fun morning(latitude: Double, day: Int, year: Int, sunriseUtcSeconds: Long): Long {
        val a: Double = 75 + 28.65 / 55.0 * abs(latitude)
        val b: Double = 75 + 19.44 / 55.0 * abs(latitude)
        val c: Double = 75 + 32.74 / 55.0 * abs(latitude)
        val d: Double = 75 + 48.10 / 55.0 * abs(latitude)
        return sunriseUtcSeconds - (interpolated(a, b, c, d, daysSinceSolstice(day, year, latitude)) * 60.0).roundToInt()
    }

    fun evening(latitude: Double, day: Int, year: Int, sunsetUtcSeconds: Long, shafaq: Shafaq): Long {
        val a: Double
        val b: Double
        val c: Double
        val d: Double
        when (shafaq) {
            Shafaq.GENERAL -> {
                a = 75 + 25.60 / 55.0 * abs(latitude)
                b = 75 + 2.050 / 55.0 * abs(latitude)
                c = 75 - 9.210 / 55.0 * abs(latitude)
                d = 75 + 6.140 / 55.0 * abs(latitude)
            }
            Shafaq.AHMER -> {
                a = 62 + ((17.40 / 55.0) * abs(latitude))
                b = 62 - ((7.160 / 55.0) * abs(latitude))
                c = 62 + ((5.120 / 55.0) * abs(latitude))
                d = 62 + ((19.44 / 55.0) * abs(latitude))
            }
            Shafaq.ABYAD -> {
                a = 75 + ((25.60 / 55.0) * abs(latitude))
                b = 75 + ((7.160 / 55.0) * abs(latitude))
                c = 75 + ((36.84 / 55.0) * abs(latitude))
                d = 75 + ((81.84 / 55.0) * abs(latitude))
            }
        }
        return sunsetUtcSeconds + (interpolated(a, b, c, d, daysSinceSolstice(day, year, latitude)) * 60.0).roundToInt()
    }

    // The minutes between the five fixed points of the year, a straight line from one to the next (the same in Adhan's two functions, written there twice).
    private fun interpolated(a: Double, b: Double, c: Double, d: Double, dyy: Int): Double = when {
        dyy < 91 -> a + (b - a) / 91.0 * dyy
        dyy < 137 -> b + (c - b) / 46.0 * (dyy - 91)
        dyy < 183 -> c + (d - c) / 46.0 * (dyy - 137)
        dyy < 229 -> d + (c - d) / 46.0 * (dyy - 183)
        dyy < 275 -> c + (b - c) / 46.0 * (dyy - 229)
        else -> b + (a - b) / 91.0 * (dyy - 275)
    }

    fun daysSinceSolstice(dayOfYear: Int, year: Int, latitude: Double): Int {
        var daysSinceSolstice: Int
        val northernOffset = 10
        val isLeapYear = CalendarDay.isLeapYear(year)
        val southernOffset = if (isLeapYear) 173 else 172
        val daysInYear = if (isLeapYear) 366 else 365
        if (latitude >= 0) {
            daysSinceSolstice = dayOfYear + northernOffset
            if (daysSinceSolstice >= daysInYear) {
                daysSinceSolstice -= daysInYear
            }
        } else {
            daysSinceSolstice = dayOfYear - southernOffset
            if (daysSinceSolstice < 0) {
                daysSinceSolstice += daysInYear
            }
        }
        return daysSinceSolstice
    }
}
