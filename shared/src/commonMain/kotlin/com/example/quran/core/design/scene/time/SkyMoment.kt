package com.example.quran.core.design.scene.time

/**
 * The sky at one moment of the day: its [tone] and [dayShare], how far the wall clock of the place has come from midnight to midnight. The day is the six prayer times of the place,
 * so the light follows the hour wherever the reader is. The paintings draw their own sun and moon by [paintedHour]; the drawn sun and moon with their paths left with the drawn
 * pictures (2026-12-18).
 */
class SkyMoment(
    val tone: SkyTone,
    val dayShare: Float,
    /** The hour a painted landscape's shader is drawn in, 0 to 24 ([paintedHour]); the wall clock where no prayer times stand behind the moment. */
    val paintedHour: Float = dayShare * 24f,
) {
    internal fun withTone(light: SkyTone) = SkyMoment(light, dayShare, paintedHour = paintedHour)

    companion object {
        /** The sky of a reader whose prayer times are not known. Only the landscape illustration supplies its own sunset. */
        val Unset = SkyMoment(SkyTone.Unset, dayShare = 0f, paintedHour = NOON)

        /** The light that stays: a bright day sky with no sun and no moon, whatever the hour is. */
        val Fixed = SkyMoment(SkyTone.Day, dayShare = 0f, paintedHour = NOON)

        /** The night of the picture "Moon of the month": the sky of the dark of the night, with the moon drawn by the picture itself. */
        val Night = SkyMoment(SkyTone.Night, dayShare = 0f)

        fun of(times: DayTimes, nowUtcSeconds: Long): SkyMoment {
            // Everything is counted from Fajr around the clock of one day, so a night that crosses midnight is one stretch.
            val since = (nowUtcSeconds - times.fajr).mod(SECONDS_PER_DAY)
            return SkyMoment(
                tone = toneAt(times, since),
                dayShare = (nowUtcSeconds - times.midnight).mod(SECONDS_PER_DAY) / SECONDS_PER_DAY.toFloat(),
                paintedHour = paintedHour(times, nowUtcSeconds),
            )
        }
    }
}
