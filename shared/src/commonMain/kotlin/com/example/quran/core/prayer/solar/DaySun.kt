package com.example.quran.core.prayer.solar

import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.time.CalendarDay
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * The sun of one day the way Diyanet's tables count it: the transit is Adhan's, and every other time is the transit plus or minus the hour angle of the sun's declination
 * at 0h UTC, one declination for the whole day. SolarTime follows the declination to the hour of each time instead, which is closer to the sky and puts Asr, Maghrib and
 * Isha up to 3 minutes away from Diyanet's tables in spring and autumn; this form meets them within a minute (EuropeanJointCalendarTest). Ours, not Adhan's.
 * Hours count from midnight UTC of the day, as in SolarTime; NaN where the sun does not reach the angle.
 */
internal class DaySun(day: CalendarDay, private val coordinates: Coordinates) {
    private val declination = SolarCoordinates(CalendricalHelper.julianDay(day.year, day.month, day.day)).declination
    val transit: Double = SolarTime(day, coordinates).transit
    val sunrise: Double = timeForSolarAngle(SUNRISE_ALTITUDE, afterTransit = false)
    val sunset: Double = timeForSolarAngle(SUNRISE_ALTITUDE, afterTransit = true)

    fun timeForSolarAngle(angle: Double, afterTransit: Boolean): Double {
        val latitude = coordinates.latitude.toRadians()
        val cosine = (sin(angle.toRadians()) - sin(latitude) * sin(declination.toRadians())) / (cos(latitude) * cos(declination.toRadians()))
        if (abs(cosine) > 1.0) return Double.NaN
        val hours = acos(cosine).toDegrees() / DEGREES_PER_HOUR
        return if (afterTransit) transit + hours else transit - hours
    }

    /** Asr: the sun as high as an object's shadow at noon plus [shadowLength] times the object, the same altitude as SolarTime.afternoon. */
    fun afternoon(shadowLength: ShadowLength): Double {
        val altitude = atan(1.0 / (shadowLength.shadowLength + tan(abs(coordinates.latitude - declination).toRadians()))).toDegrees()
        return timeForSolarAngle(altitude, afterTransit = true)
    }

    private companion object {
        // The upper edge of the sun with refraction, as SolarTime has it.
        const val SUNRISE_ALTITUDE = -50.0 / 60.0
        const val DEGREES_PER_HOUR = 15.0
    }
}
