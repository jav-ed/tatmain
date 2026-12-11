package com.example.quran.feature.prayer.times

import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.model.Prayer

/**
 * Where things stand on the arc of the day, each as a share of the way from Fajr (0) to Isha (1). The share is the true share of the time between the two, only the height of the
 * arc is a drawing: it says where the day stands, not where the sun is in the sky.
 *
 * [prayers] are the five prayers with a dot (sunrise is a time and not a prayer, so it has none). [now] is null before Fajr and after Isha, when the day is not on the arc,
 * and [passed] says it is after Isha, so that the whole arc is drawn as lived. [next] is the prayer whose dot is in the accent: the next one of today, and none after Isha, when
 * the next is the Fajr of tomorrow and not the dot at the start of this arc.
 */
class SunArcMarks(val prayers: List<Mark>, val now: Float?, val passed: Boolean, val next: Prayer?) {
    class Mark(val prayer: Prayer, val share: Float)

    companion object {
        /**
         * An ordinary day as a drawing, for the page that has no place yet: the five prayers at the shares a day of 12 hours of daylight gives (Dhuhr near the middle, Asr, Maghrib and
         * Isha after it), no sun and no next prayer. It is a picture of what the page will show and holds no time, so nothing in it can be taken for a prayer time.
         */
        fun typicalDay() = SunArcMarks(
            prayers = listOf(Prayer.FAJR to 0f, Prayer.DHUHR to 0.49f, Prayer.ASR to 0.72f, Prayer.MAGHRIB to 0.89f, Prayer.ISHA to 1f).map { (prayer, share) -> Mark(prayer, share) },
            now = null,
            passed = false,
            next = null,
        )

        private val WITH_A_DOT = listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)

        fun of(outlook: PrayerOutlook.Ready): SunArcMarks {
            val fajr = outlook.timeOf(Prayer.FAJR).utcSeconds
            val isha = outlook.timeOf(Prayer.ISHA).utcSeconds
            val span = isha - fajr
            require(span > 0) { "Isha ($isha) is not after Fajr ($fajr), so there is no day to draw an arc for" }
            fun share(utcSeconds: Long) = (utcSeconds - fajr).toFloat() / span
            val now = outlook.nowUtcSeconds
            val next = outlook.next?.takeIf { !it.tomorrow && it.prayer in WITH_A_DOT }?.prayer
            return SunArcMarks(
                prayers = WITH_A_DOT.map { Mark(it, share(outlook.timeOf(it).utcSeconds)) },
                now = if (now in fajr..isha) share(now) else null,
                passed = now > isha,
                next = next,
            )
        }
    }
}
