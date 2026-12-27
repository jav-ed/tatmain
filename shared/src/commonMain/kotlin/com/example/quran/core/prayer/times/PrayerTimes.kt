// Taken over from Adhan (https://github.com/batoulapps/adhan-kotlin, commit e23d143, file adhan/src/commonMain/kotlin/com/batoulapps/adhan2/PrayerTimes.kt).
// MIT License, Copyright (c) 2016 Batoul Apps. The full notice is AdhanLicense.MIT, shown on the credits page, and the decision is Project_Manag/Docs/Decisions/prayer_And_Calendar_Code.md.
// Changed by us: our CalendarDay and whole seconds since 1970 in UTC instead of kotlinx-datetime; a Maghrib angle (Tehran, Jafari); a message that names the day, the place,
// the method and what failed instead of an empty IllegalStateException; the seasonal twilight lives in SeasonalTwilight.kt; the times say whether Fajr or Isha were held back by the rule
// for far north places (fajrLimitedByRule), so the screen can tell the reader; the joint calendar of Europe (EuropeanJointCalendar.kt). The order of the steps and the numbers are Adhan's.
package com.example.quran.core.prayer.times

import com.example.quran.core.language.words.PrayerNamesText
import com.example.quran.core.language.words.PrayerReasonsText
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.CalculationParameters
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.solar.SolarTime
import com.example.quran.core.time.CalendarDay

/**
 * The times of the prayers on one [day] at one place, in whole seconds since 1970-01-01T00:00:00Z (UTC). The day is the date on the wall at the place, and
 * its start is taken as UTC midnight of that date, as Adhan does, which is right for the sun formulas and is shown in the place's own time zone by the caller.
 * A day on which the sun does not give a full set of times (above the polar circle, or a rule that leaves two times too close) stops with a
 * [PrayerTimesUnavailable] that says why. The app never shows a made up time.
 */
data class PrayerTimes(
    val coordinates: Coordinates,
    val day: CalendarDay,
    val calculationParameters: CalculationParameters,
) {
    val fajr: Long
    val sunrise: Long
    val dhuhr: Long
    val asr: Long
    val maghrib: Long
    val isha: Long

    /** True when the angle gave no Fajr (or one too early) and the rule for far north places set it instead: the screen says so. Never true for the Moonsighting Committee and Diyanet, Europe, which bring their own seasonal rule. */
    val fajrLimitedByRule: Boolean

    /** The same for Isha. An Isha that is a set number of minutes after Maghrib is never limited. */
    val ishaLimitedByRule: Boolean

    init {
        val raw = RawTimes.of(coordinates, day, calculationParameters)
        raw.requireComplete(coordinates, day, calculationParameters)
        val personal = calculationParameters.prayerAdjustments
        val method = calculationParameters.methodAdjustments
        val rounding = calculationParameters.rounding
        fajr = roundedToMinute(raw.fajr!! + (personal.fajr + method.fajr) * SECONDS_PER_MINUTE, rounding)
        sunrise = roundedToMinute(raw.sunrise!! + (personal.sunrise + method.sunrise) * SECONDS_PER_MINUTE, rounding)
        dhuhr = roundedToMinute(raw.dhuhr!! + (personal.dhuhr + method.dhuhr) * SECONDS_PER_MINUTE, rounding)
        asr = roundedToMinute(raw.asr!! + (personal.asr + method.asr) * SECONDS_PER_MINUTE, rounding)
        maghrib = roundedToMinute(raw.maghrib!! + (personal.maghrib + method.maghrib) * SECONDS_PER_MINUTE, rounding)
        isha = roundedToMinute(raw.isha!! + (personal.isha + method.isha) * SECONDS_PER_MINUTE, rounding)
        fajrLimitedByRule = raw.fajrLimited
        ishaLimitedByRule = raw.ishaLimited
    }

    /** The prayer that has begun at [utcSeconds] and not ended: [Prayer.NONE] before Fajr, and Isha lasts until the next day's Fajr. */
    fun currentPrayer(utcSeconds: Long): Prayer = when {
        utcSeconds >= isha -> Prayer.ISHA
        utcSeconds >= maghrib -> Prayer.MAGHRIB
        utcSeconds >= asr -> Prayer.ASR
        utcSeconds >= dhuhr -> Prayer.DHUHR
        utcSeconds >= sunrise -> Prayer.SUNRISE
        utcSeconds >= fajr -> Prayer.FAJR
        else -> Prayer.NONE
    }

    /** The prayer that comes next at [utcSeconds]: [Prayer.NONE] after Isha, when the next one is tomorrow's Fajr. */
    fun nextPrayer(utcSeconds: Long): Prayer = when {
        utcSeconds >= isha -> Prayer.NONE
        utcSeconds >= maghrib -> Prayer.ISHA
        utcSeconds >= asr -> Prayer.MAGHRIB
        utcSeconds >= dhuhr -> Prayer.ASR
        utcSeconds >= sunrise -> Prayer.DHUHR
        utcSeconds >= fajr -> Prayer.SUNRISE
        else -> Prayer.FAJR
    }

    fun timeForPrayer(prayer: Prayer): Long? = when (prayer) {
        Prayer.FAJR -> fajr
        Prayer.SUNRISE -> sunrise
        Prayer.DHUHR -> dhuhr
        Prayer.ASR -> asr
        Prayer.MAGHRIB -> maghrib
        Prayer.ISHA -> isha
        Prayer.NONE -> null
    }
}

/**
 * The six times before the adjustments and the rounding, each null where the sun does not give it. This is Adhan's body of the constructor, in the same
 * order: transit, sunrise and sunset first, then Asr, then Fajr with its safe bound, then Isha (an interval after Maghrib, or an angle with its safe bound).
 */
internal class RawTimes(
    val fajr: Long?, val sunrise: Long?, val dhuhr: Long?, val asr: Long?, val maghrib: Long?, val isha: Long?,
    val fajrLimited: Boolean = false,
    val ishaLimited: Boolean = false,
) {
    /** Every time is there and each is at least five minutes after the one before it, or this stops and says which one is not. */
    fun requireComplete(coordinates: Coordinates, day: CalendarDay, parameters: CalculationParameters) {
        val named = listOf(PrayerNamesText.fajr to fajr, PrayerNamesText.sunriseInSentence to sunrise, PrayerNamesText.dhuhr to dhuhr, PrayerNamesText.asr to asr, PrayerNamesText.maghrib to maghrib, PrayerNamesText.isha to isha)
        val missing = named.filter { it.second == null }.map { it.first }
        if (missing.isNotEmpty()) throw unavailable(coordinates, day, parameters, PrayerReasonsText.sunDoesNotReach(missing.joinToString(", ")))
        for ((before, after) in named.zipWithNext()) {
            val gap = after.second!! - before.second!!
            if (gap < MIN_PRAYER_GAP_SECONDS) {
                throw unavailable(coordinates, day, parameters, PrayerReasonsText.tooClose(after.first, gap / SECONDS_PER_MINUTE, before.first, MIN_PRAYER_GAP_SECONDS / SECONDS_PER_MINUTE))
            }
        }
    }

    companion object {
        /** Adhan's own guard against times that fall on top of each other: five minutes between two prayers or the result is not trusted. */
        internal const val MIN_PRAYER_GAP_SECONDS = 5 * SECONDS_PER_MINUTE

        fun of(coordinates: Coordinates, day: CalendarDay, parameters: CalculationParameters): RawTimes {
            // The joint calendar of Europe counts the sun its own way and brings its own summer rule, so the reader's rule for far north places does not apply and nothing is marked as limited.
            if (parameters.method == CalculationMethod.DiyanetEurope) return EuropeanJointCalendar.rawTimes(coordinates, day, parameters)
            val dayStart = day.startUtcSeconds
            val tomorrow = day.plusDays(1)
            val solarTime = SolarTime(day, coordinates)
            val transit = utcSecondsAt(solarTime.transit, dayStart)
            val sunrise = utcSecondsAt(solarTime.sunrise, dayStart)
            val sunset = utcSecondsAt(solarTime.sunset, dayStart)
            val tomorrowSunrise = utcSecondsAt(SolarTime(tomorrow, coordinates).sunrise, tomorrow.startUtcSeconds)
            // The sun does not rise or set (a polar day or night), so there is nothing to find Fajr or Isha from. Adhan throws here without a word, we say why.
            if (transit == null || sunrise == null || sunset == null) {
                throw unavailable(coordinates, day, parameters, PrayerReasonsText.polar, sunDoesNotRiseOrSet = true)
            }
            if (tomorrowSunrise == null) {
                throw unavailable(coordinates, day, parameters, PrayerReasonsText.noNextSunrise, sunDoesNotRiseOrSet = true)
            }

            val asr = utcSecondsAt(solarTime.afternoon(parameters.madhab.shadowLength), dayStart)
            val maghrib = if (parameters.maghribAngle > 0) utcSecondsAt(solarTime.timeForSolarAngle(-parameters.maghribAngle, true), dayStart) else sunset
            // The night in milliseconds, from sunset to the next sunrise, as Adhan counts it.
            val night = (tomorrowSunrise - sunset) * MILLIS_PER_SECOND
            val moonsighting = parameters.method == CalculationMethod.MoonsightingCommittee
            val farNorth = moonsighting && coordinates.latitude >= MOONSIGHTING_FIXED_NIGHT_FROM_LATITUDE
            val nightPortions = parameters.nightPortions(coordinates)

            var fajr = utcSecondsAt(solarTime.timeForSolarAngle(-parameters.fajrAngle, false), dayStart)
            if (farNorth) fajr = sunrise - (night / MOONSIGHTING_NIGHT_DIVISOR).toInt()
            val safeFajr = if (moonsighting) {
                SeasonalTwilight.morning(coordinates.latitude, day.dayOfYear, day.year, sunrise)
            } else {
                sunrise - (nightPortions.fajr * night / MILLIS_PER_SECOND).toLong().toInt()
            }
            val fajrLimited = !moonsighting && (fajr == null || fajr < safeFajr || !inOrder(fajr, sunrise))
            if (fajr == null || fajr < safeFajr || !inOrder(fajr, sunrise)) fajr = safeFajr

            var ishaLimited = false
            val isha = if (parameters.ishaInterval > 0) {
                maghrib?.let { it + parameters.ishaInterval * SECONDS_PER_MINUTE }
            } else {
                var angleIsha = utcSecondsAt(solarTime.timeForSolarAngle(-parameters.ishaAngle, true), dayStart)
                if (farNorth) angleIsha = sunset + (night / MOONSIGHTING_NIGHT_DIVISOR).toInt()
                val safeIsha = if (moonsighting) {
                    SeasonalTwilight.evening(coordinates.latitude, day.dayOfYear, day.year, sunset, parameters.shafaq)
                } else {
                    sunset + (nightPortions.isha * night / MILLIS_PER_SECOND).toLong().toInt()
                }
                val limited = angleIsha == null || maghrib == null || !inOrder(maghrib, angleIsha) || angleIsha > safeIsha
                ishaLimited = limited && !moonsighting
                if (limited) safeIsha else angleIsha
            }
            return RawTimes(fajr, sunrise, transit, asr, maghrib, isha, fajrLimited, ishaLimited)
        }

        private fun inOrder(before: Long, after: Long): Boolean = after - before >= MIN_PRAYER_GAP_SECONDS

        // The Moonsighting Committee fixes Fajr and Isha at a seventh of the night from this latitude on (Adhan, as the committee's method says).
        private const val MOONSIGHTING_FIXED_NIGHT_FROM_LATITUDE = 55
        private const val MOONSIGHTING_NIGHT_DIVISOR = 7000
        private const val MILLIS_PER_SECOND = 1000L
    }
}
