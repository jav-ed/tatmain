package com.example.quran.core.prayer.schedule

import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.calendar.hijriOf
import com.example.quran.core.prayer.PolarChoice
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.CalculationParameters
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.times.NightTimes
import com.example.quran.core.prayer.times.PrayerTimes
import com.example.quran.core.prayer.times.PrayerTimesUnavailable
import com.example.quran.core.prayer.times.Qibla
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.ZonedClock
import com.example.quran.core.time.dayAt
import kotlin.math.abs

/** The minutes between Maghrib and Isha of the Makkah method in Ramadan (90 on the other days), praytimes.org (Project_Manag/Docs/Azan/Prayer_Times/calculation_Methods.md). */
internal const val RAMADAN_ISHA_MINUTES = 120

private const val RAMADAN = 9
private const val PARALLEL_LATITUDE = 48.0

// The six times of a day in the order of the clock; sunrise is a time, not a prayer.
private val DAY_ORDER = listOf(Prayer.FAJR, Prayer.SUNRISE, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)

/**
 * What the prayer times page shows at the moment [nowUtcSeconds] for the reader's choices: the six times of the wall date at the place, the prayer that comes next with
 * the time left (the Fajr of tomorrow after Isha), the night, the Hijri date and what rule set a time, if one did. A missing choice is [PrayerOutlook.NotSet], a day without
 * times is [PrayerOutlook.Unavailable] with the reason in words, and nothing is ever made up. The Makkah method adds its 30 minutes to Isha in Ramadan, by the Umm al-Qura calendar.
 * Pure: the same inputs give the same answer, so the page calls it again each minute and a test calls it for any moment.
 */
fun prayerOutlook(settings: PrayerSettings, clock: ZonedClock, nowUtcSeconds: Long = clock.nowUtcSeconds(), calendar: CalendarSettings = CalendarSettings()): PrayerOutlook {
    val place = settings.place
    val method = settings.method
    if (place == null || method == null) return PrayerOutlook.NotSet(needsPlace = place == null, needsMethod = method == null)

    val day = clock.dayAt(place.zoneId, nowUtcSeconds)
    val today = try {
        timesOf(settings, method, place.coordinates, day)
    } catch (stop: PrayerTimesUnavailable) {
        return PrayerOutlook.Unavailable(place, day, stop.reason, stop.sunDoesNotRiseOrSet)
    } catch (stop: UmmAlQuraOutOfRange) {
        return PrayerOutlook.Unavailable(place, day, stop.message, sunDoesNotRiseOrSet = false)
    }

    fun timed(utcSeconds: Long) = TimedMoment(utcSeconds, secondOfDayAt(clock, place.zoneId, utcSeconds))
    val times = DAY_ORDER.map { prayer -> today.times.timeForPrayer(prayer)!!.let { TimedPrayer(prayer, it, timed(it).secondOfDay) } }
    val tomorrow = try {
        timesOf(settings, method, place.coordinates, day.plusDays(1))
    } catch (stop: PrayerTimesUnavailable) {
        null
    } catch (stop: UmmAlQuraOutOfRange) {
        null
    }

    val notes = mutableListOf<RuleNote>()
    val limited = buildList {
        if (today.times.fajrLimitedByRule) add(Prayer.FAJR)
        if (today.times.ishaLimitedByRule) add(Prayer.ISHA)
    }
    if (limited.isNotEmpty()) notes += RuleNote.LimitedByRule(limited, settings.highLatitudeRule)
    today.parallel?.let { notes += RuleNote.ParallelUsed(it) }
    if (today.ramadanIsha) notes += RuleNote.RamadanIsha(RAMADAN_ISHA_MINUTES)

    return PrayerOutlook.Ready(
        place = place,
        method = method,
        day = day,
        // The date is a line beside the times, not something they depend on: where the reader's count cannot answer there is no date and the times are still right.
        hijri = calendar.hijriOf(day),
        times = times,
        next = nextPrayer(times, tomorrow, nowUtcSeconds, ::timed),
        current = today.times.currentPrayer(nowUtcSeconds),
        night = tomorrow?.let { nightOf(today.times, it.times, method, ::timed) },
        friday = day.dayOfWeek == FRIDAY,
        qiblaDegrees = Qibla(place.coordinates).direction,
        notes = notes,
        nowUtcSeconds = nowUtcSeconds,
    )
}

/** The six times of one day, and whether a rule of ours was applied to get them. */
internal class DayTimes(val times: PrayerTimes, val parallel: Double?, val ramadanIsha: Boolean)

/** The Makkah method needs the Hijri date to know whether it is Ramadan, and the table of Umm al-Qura does not reach this day. */
internal class UmmAlQuraOutOfRange(override val message: String) : RuntimeException(message)

internal fun timesOf(settings: PrayerSettings, method: CalculationMethod, coordinates: Coordinates, day: CalendarDay): DayTimes {
    val ramadanIsha = method == CalculationMethod.UmmAlQura && isRamadan(day)
    val parameters = parametersOf(settings, method, ramadanIsha)
    return try {
        DayTimes(PrayerTimes(coordinates, day, parameters), parallel = null, ramadanIsha)
    } catch (stop: PrayerTimesUnavailable) {
        // The reader chose to see the 48th parallel where the sun does not rise or set. Only that case, only then: any other failure stays what it is.
        if (settings.polar != PolarChoice.Parallel48 || !stop.sunDoesNotRiseOrSet || abs(coordinates.latitude) <= PARALLEL_LATITUDE) throw stop
        val parallel = Coordinates(if (coordinates.latitude > 0) PARALLEL_LATITUDE else -PARALLEL_LATITUDE, coordinates.longitude)
        val times = try {
            PrayerTimes(parallel, day, parameters)
        } catch (second: PrayerTimesUnavailable) {
            throw PrayerTimesUnavailable(second.message!!, "the sun does not rise or set here, and the times of the 48th parallel are not available either: ${second.reason}", sunDoesNotRiseOrSet = false)
        }
        DayTimes(times, PARALLEL_LATITUDE, ramadanIsha)
    }
}

private fun parametersOf(settings: PrayerSettings, method: CalculationMethod, ramadanIsha: Boolean): CalculationParameters {
    val base = method.parameters.copy(
        madhab = settings.madhab,
        highLatitudeRule = settings.highLatitudeRule,
        prayerAdjustments = settings.adjustments,
        shafaq = settings.shafaq,
    )
    return if (ramadanIsha) base.copy(ishaInterval = RAMADAN_ISHA_MINUTES) else base
}

// Ramadan by the Umm al-Qura count, the calendar of the Makkah method itself, with no adjustment: the method names the authority, not the reader's own calendar choice.
private fun isRamadan(day: CalendarDay): Boolean = try {
    HijriConverter.toHijri(day, HijriCount.UmmAlQura).date.month == RAMADAN
} catch (outside: IllegalArgumentException) {
    throw UmmAlQuraOutOfRange("The Makkah method needs the Umm al-Qura calendar to know whether it is Ramadan, and the calendar does not reach $day: ${outside.message}")
}

internal fun secondOfDayAt(clock: ZonedClock, zoneId: String, utcSeconds: Long): Int =
    (utcSeconds + clock.offsetSeconds(zoneId, utcSeconds)).mod(CalendarDay.SECONDS_PER_DAY).toInt()

private fun nextPrayer(times: List<TimedPrayer>, tomorrow: DayTimes?, now: Long, timed: (Long) -> TimedMoment): UpcomingPrayer? {
    // The next prayer is a prayer: sunrise is a time on the page, but the call is not made for it.
    times.filter { it.prayer != Prayer.SUNRISE }.firstOrNull { it.utcSeconds > now }?.let {
        return UpcomingPrayer(it.prayer, it.utcSeconds, it.secondOfDay, it.utcSeconds - now, tomorrow = false)
    }
    val fajr = tomorrow?.times?.fajr ?: return null
    return UpcomingPrayer(Prayer.FAJR, fajr, timed(fajr).secondOfDay, fajr - now, tomorrow = true)
}

private fun nightOf(today: PrayerTimes, tomorrow: PrayerTimes, method: CalculationMethod, timed: (Long) -> TimedMoment): NightOutlook {
    val night = NightTimes(today, tomorrow, method)
    return NightOutlook(timed(night.middleOfTheNight), timed(night.lastThirdOfTheNight), night.endsAtFajr)
}

internal const val FRIDAY = 5
