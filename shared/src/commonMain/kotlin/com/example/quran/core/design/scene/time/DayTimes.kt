package com.example.quran.core.design.scene.time

import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.schedule.PrayerOutlook

internal const val SECONDS_PER_DAY = 86_400L

/**
 * The six times of one day at the place that shape its light, as moments in whole seconds since 1970 in UTC, so a night that crosses midnight needs no special case. [midnight] is the
 * moment the wall clock of the place showed 00:00 on that date: the turning of the stars is counted from it.
 */
class DayTimes(
    val midnight: Long,
    val fajr: Long,
    val sunrise: Long,
    val dhuhr: Long,
    val asr: Long,
    val maghrib: Long,
    val isha: Long,
) {
    init {
        require(fajr < sunrise && sunrise < dhuhr && dhuhr < asr && asr < maghrib && maghrib < isha) {
            "The six times of a day must follow each other, but fajr=$fajr sunrise=$sunrise dhuhr=$dhuhr asr=$asr maghrib=$maghrib isha=$isha"
        }
        require(isha - fajr < SECONDS_PER_DAY) { "Fajr ($fajr) and Isha ($isha) are a day or more apart, so this day has no night to draw" }
    }

    companion object {
        fun of(outlook: PrayerOutlook.Ready): DayTimes {
            val fajr = outlook.timeOf(Prayer.FAJR)
            return DayTimes(
                midnight = fajr.utcSeconds - fajr.secondOfDay,
                fajr = fajr.utcSeconds,
                sunrise = outlook.timeOf(Prayer.SUNRISE).utcSeconds,
                dhuhr = outlook.timeOf(Prayer.DHUHR).utcSeconds,
                asr = outlook.timeOf(Prayer.ASR).utcSeconds,
                maghrib = outlook.timeOf(Prayer.MAGHRIB).utcSeconds,
                isha = outlook.timeOf(Prayer.ISHA).utcSeconds,
            )
        }
    }
}
