package com.example.quran.core.prayer.times

import com.example.quran.core.prayer.model.CalculationParameters
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.solar.DaySun
import com.example.quran.core.time.CalendarDay

/**
 * The six times of the joint prayer calendar of Europe (Diyanet with DITIB, IGMG and other communities, in use since 2023), from its published criteria (awqatsalah.com,
 * "Vakit Tespit Kriterleri") as we read them. Checked against Diyanet's own 2026 tables of nine cities from 48° to 60° north (Project_Manag/Docs/Azan/Prayer_Times/calculation_Methods.md).
 *
 * - Fajr and Isha are the real ones, the sun 18° and 16° below the horizon, where that Isha is not later and that Fajr not earlier than the estimate.
 * - The estimate starts at 44.5° north. Isha is one third of the night after Maghrib, Fajr is that third times 18/16 (the "2 degree difference") before sunrise. The night runs
 *   from Maghrib to the next Fajr, and Maghrib and sunrise carry the method's precaution minutes.
 * - Where Fajr forms all summer, the estimate is the one of 21 June. Where it does not, the night before the last Fajr of spring gives the share of the night
 *   (one third of it, over the time from Maghrib to sunrise), and that share holds until Fajr forms again.
 * - The real time glides into the estimate from 20 minutes away, day by day in a straight line, so no day jumps.
 *
 * The sun is DaySun, the one Diyanet's tables are counted with. Its hours run from midnight UTC of each day: one clock for the whole year, so the change to summer time moves nothing.
 */
internal class EuropeanJointCalendar private constructor(
    private val coordinates: Coordinates,
    private val day: CalendarDay,
    private val parameters: CalculationParameters,
) {
    private val suns = HashMap<CalendarDay, DaySun>()
    private val maghribMinutes = parameters.methodAdjustments.maghrib
    private val sunriseMinutes = parameters.methodAdjustments.sunrise
    private val fajrShare = parameters.fajrAngle / parameters.ishaAngle

    private fun sun(of: CalendarDay) = suns.getOrPut(of) { DaySun(of, coordinates) }

    private fun maghrib(of: CalendarDay) = sun(of).sunset + maghribMinutes / 60.0

    private fun sunrise(of: CalendarDay) = sun(of).sunrise + sunriseMinutes / 60.0

    private fun realIsha(of: CalendarDay): Double? = sun(of).timeForSolarAngle(-parameters.ishaAngle, true).takeIf { it.isFinite() }

    private fun realFajr(of: CalendarDay): Double? = sun(of).timeForSolarAngle(-parameters.fajrAngle, false).takeIf { it.isFinite() }

    /** The shar'i night that begins on the evening of [evening]: from its Maghrib to the Fajr of the next morning, or null where that Fajr does not form. */
    private fun night(evening: CalendarDay): Double? = realFajr(evening.plusDays(1))?.let { it + HOURS_PER_DAY - maghrib(evening) }

    private fun nightToSunrise(evening: CalendarDay): Double = sunrise(evening.plusDays(1)) + HOURS_PER_DAY - maghrib(evening)

    /** The six times of [day] before the method's minutes and the rounding, as RawTimes.of gives them for every other method. */
    fun rawTimes(): RawTimes {
        val today = sun(day)
        if (today.sunrise.isNaN() || today.sunset.isNaN()) {
            throw unavailable(coordinates, day, parameters, "the sun does not rise or set on this day at this latitude (a polar day or a polar night)", sunDoesNotRiseOrSet = true)
        }
        val fajr = season(isha = false).timeOn(day, realFajr(day), "Fajr")
        val isha = season(isha = true).timeOn(day, realIsha(day), "Isha")
        val start = day.startUtcSeconds
        return RawTimes(
            fajr = utcSecondsAt(fajr, start),
            sunrise = utcSecondsAt(today.sunrise, start),
            dhuhr = utcSecondsAt(today.transit, start),
            asr = utcSecondsAt(today.afternoon(parameters.madhab.shadowLength), start),
            maghrib = utcSecondsAt(today.sunset, start),
            isha = utcSecondsAt(isha, start),
        )
    }

    private fun season(isha: Boolean): Season {
        if (coordinates.latitude < ESTIMATE_FROM_LATITUDE) return Season(null, null, null)
        val year = day.year
        val june = CalendarDay(year, 6, 21)
        // The solstice falls on 20 or 21 June, so both nights are looked at: a latitude where only one of them has no Fajr counts as one without.
        val deepest = listOf(june.plusDays(-1), june).firstOrNull { night(it) == null }
        val first = CalendarDay(year, 1, 1)
        val last = CalendarDay(year, 12, 31)

        val springEvening: CalendarDay
        val autumnEvening: CalendarDay
        val estimate: (CalendarDay) -> Double
        if (deepest == null) {
            springEvening = june
            autumnEvening = june
            estimate = if (isha) { d -> maghrib(d) + night(d)!! / 3 } else { d -> sunrise(d) - night(d.plusDays(-1))!! / 3 * fajrShare }
        } else {
            val noFajr = { evening: CalendarDay -> night(evening) == null }
            springEvening = firstTrue(first, deepest, noFajr)!!
            autumnEvening = lastTrue(deepest, last, noFajr)!!
            val lastNight = springEvening.plusDays(-1)
            val share = night(lastNight)!! / 3 / nightToSunrise(lastNight)
            estimate = if (isha) { d -> maghrib(d) + share * nightToSunrise(d) } else { d -> sunrise(d) - share * nightToSunrise(d.plusDays(-1)) * fajrShare }
        }

        // Isha belongs to its evening; Fajr to the morning after it. The autumn anchor is the first day the estimate is needed no more, as the tables show.
        val (spring, autumn) = if (isha) springEvening to autumnEvening else springEvening.plusDays(1) to autumnEvening.plusDays(1)
        val autumnAnchorDay = if (deepest == null) autumn else autumn.plusDays(1)
        val springAnchor = estimate(spring)
        val autumnAnchor = estimate(autumnAnchorDay)
        val lead = if (isha) -LEAD_HOURS else LEAD_HOURS
        // A day is in the ramp once its real time is within the lead of the anchor; a missing real time (no twilight end) is further in than any anchor.
        fun near(anchor: Double): (CalendarDay) -> Boolean = { d ->
            val real = if (isha) realIsha(d) else realFajr(d)
            real == null || (if (isha) real >= anchor + lead else real <= anchor + lead)
        }
        val springStart = firstTrue(first, spring, near(springAnchor))
        val autumnEnd = lastTrue(autumn, last, near(autumnAnchor))
        if (deepest != null && (springStart == null || autumnEnd == null)) {
            throw unavailable(coordinates, day, parameters, "the real ${if (isha) "Isha" else "Fajr"} never comes within 20 minutes of the estimate of the joint calendar in $year, which its criteria do not foresee")
        }
        return Season(
            springRamp = springStart?.let { Ramp(it, spring, springAnchor + lead, springAnchor) },
            estimate = if (deepest == null) null else EstimateSpan(spring, autumn, estimate),
            autumnRamp = autumnEnd?.let { Ramp(autumn, it, autumnAnchor, autumnAnchor + lead) },
        )
    }

    private class Ramp(val from: CalendarDay, val to: CalendarDay, val fromHours: Double, val toHours: Double) {
        fun at(of: CalendarDay): Double {
            val days = to.epochDay - from.epochDay
            if (days == 0L) return toHours
            return fromHours + (toHours - fromHours) * (of.epochDay - from.epochDay) / days
        }
    }

    /** The days strictly between [from] and [to] take the estimate itself. */
    private class EstimateSpan(val from: CalendarDay, val to: CalendarDay, val hours: (CalendarDay) -> Double)

    private inner class Season(val springRamp: Ramp?, val estimate: EstimateSpan?, val autumnRamp: Ramp?) {
        fun timeOn(of: CalendarDay, real: Double?, name: String): Double {
            springRamp?.let { if (of >= it.from && of <= it.to) return it.at(of) }
            estimate?.let { if (of > it.from && of < it.to) return it.hours(of) }
            autumnRamp?.let { if (of >= it.from && of <= it.to) return it.at(of) }
            return real ?: throw unavailable(coordinates, day, parameters, "the sun does not reach the angle of $name on this day, and the joint calendar's estimate does not cover it")
        }
    }

    companion object {
        private const val ESTIMATE_FROM_LATITUDE = 44.5
        /** Above this the calendar keeps day and night at 5 hours or more by a rule we have not matched yet (Trondheim and Tromsø in Diyanet's tables). */
        private const val CHECKED_UP_TO_LATITUDE = 60.0
        private const val LEAD_HOURS = 20.0 / 60.0
        private const val HOURS_PER_DAY = 24.0

        fun rawTimes(coordinates: Coordinates, day: CalendarDay, parameters: CalculationParameters): RawTimes {
            if (coordinates.latitude > CHECKED_UP_TO_LATITUDE) {
                throw unavailable(coordinates, day, parameters, "the joint calendar of Europe is worked out up to ${CHECKED_UP_TO_LATITUDE.toInt()}° north, where it matches Diyanet's tables; further north it keeps day and night at least 5 hours long by a rule the app does not have yet, so please choose another method")
            }
            if (coordinates.latitude < -ESTIMATE_FROM_LATITUDE) {
                throw unavailable(coordinates, day, parameters, "the joint calendar of Europe sets its summer by 21 June, so it does not fit this far south of the equator; please choose another method")
            }
            return EuropeanJointCalendar(coordinates, day, parameters).rawTimes()
        }

        /** The first day in [from]..[to] where [holds] is true, for a [holds] that turns true once and stays so; null where it never does. */
        private fun firstTrue(from: CalendarDay, to: CalendarDay, holds: (CalendarDay) -> Boolean): CalendarDay? {
            if (!holds(to)) return null
            var low = from.epochDay
            var high = to.epochDay
            while (low < high) {
                val middle = (low + high) / 2
                if (holds(CalendarDay.fromEpochDay(middle))) high = middle else low = middle + 1
            }
            return CalendarDay.fromEpochDay(low)
        }

        /** The last day in [from]..[to] where [holds] is true, for a [holds] that is true at first and turns false once; null where it never is. */
        private fun lastTrue(from: CalendarDay, to: CalendarDay, holds: (CalendarDay) -> Boolean): CalendarDay? {
            if (!holds(from)) return null
            var low = from.epochDay
            var high = to.epochDay
            while (low < high) {
                val middle = (low + high + 1) / 2
                if (holds(CalendarDay.fromEpochDay(middle))) low = middle else high = middle - 1
            }
            return CalendarDay.fromEpochDay(low)
        }
    }
}
