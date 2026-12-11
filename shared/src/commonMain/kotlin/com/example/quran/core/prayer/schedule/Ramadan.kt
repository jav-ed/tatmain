package com.example.quran.core.prayer.schedule

import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.times.SECONDS_PER_MINUTE

/** Where the day is in the fast. */
enum class FastPhase {
    /** Before the fast begins: the time of suhoor. */
    BeforeFast,

    /** From the beginning of the fast to Maghrib. */
    Fasting,

    /** From Maghrib: the fast of the day is over. */
    Broken,
}

/**
 * The fast of one day of Ramadan: the Hijri year, the day of the month and how many days the month has in the reader's count, when the fast begins (Fajr, or Imsak when the reader
 * chose some minutes before it), the iftar (Maghrib) and where the day is now. [secondsLeft] is the time to the next change, the beginning of the fast before it and the iftar
 * during it, and null once the fast is over. [progress] is how far the fast of the day has gone, 0 before it and 1 after it.
 */
data class RamadanDay(
    val hijriYear: Int,
    val dayNumber: Int,
    val daysInMonth: Int,
    val fajr: TimedMoment,
    /** Imsak, [PrayerSettings.imsakMinutes] before Fajr, or null when the reader chose none. */
    val imsak: TimedMoment?,
    val iftar: TimedMoment,
    val phase: FastPhase,
    val secondsLeft: Long?,
    val progress: Float,
) {
    /** When the fast begins: Imsak where the reader chose one, otherwise Fajr. */
    val fastBegins: TimedMoment get() = imsak ?: fajr
}

private const val RAMADAN = 9

/**
 * The Ramadan helper (feature Z10) for the day the prayer times page shows: null outside Ramadan, by the reader's own count of the Hijri date (the same date the page shows under the
 * place). It adds nothing to the calculation: Fajr and Maghrib are the times of the page, Imsak is the minutes the reader chose before Fajr, and the phase and the time left come from the moment
 * the outlook was made for. A day for which the count has no Hijri date is no Ramadan day: the helper does not guess.
 */
fun ramadanOf(outlook: PrayerOutlook.Ready, imsakMinutes: Int, daysInMonth: Int): RamadanDay? {
    val hijri = outlook.hijri?.date ?: return null
    if (hijri.month != RAMADAN) return null
    val fajr = outlook.timeOf(Prayer.FAJR)
    val iftar = outlook.timeOf(Prayer.MAGHRIB)
    val imsak = if (imsakMinutes == 0) null else TimedMoment(fajr.utcSeconds - imsakMinutes * SECONDS_PER_MINUTE, (fajr.secondOfDay - imsakMinutes * SECONDS_PER_MINUTE.toInt()).mod(SECONDS_PER_DAY))
    val begins = imsak?.utcSeconds ?: fajr.utcSeconds
    val now = outlook.nowUtcSeconds
    val phase = when {
        now < begins -> FastPhase.BeforeFast
        now < iftar.utcSeconds -> FastPhase.Fasting
        else -> FastPhase.Broken
    }
    val left = when (phase) {
        FastPhase.BeforeFast -> begins - now
        FastPhase.Fasting -> iftar.utcSeconds - now
        FastPhase.Broken -> null
    }
    val progress = when (phase) {
        FastPhase.BeforeFast -> 0f
        FastPhase.Fasting -> ((now - begins).toDouble() / (iftar.utcSeconds - begins)).toFloat()
        FastPhase.Broken -> 1f
    }
    return RamadanDay(hijri.year, hijri.day, daysInMonth, TimedMoment(fajr.utcSeconds, fajr.secondOfDay), imsak, TimedMoment(iftar.utcSeconds, iftar.secondOfDay), phase, left, progress)
}

private const val SECONDS_PER_DAY = 86_400
