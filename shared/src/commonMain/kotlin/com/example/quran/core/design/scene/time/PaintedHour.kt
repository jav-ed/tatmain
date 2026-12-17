package com.example.quran.core.design.scene.time

internal const val NOON = 12f

// The hour each prayer time stands for in a painted landscape's light model (the designer's table, 2026-12-17). They only light the picture and are
// never a source of prayer times: the moments come from the place's own times, so the painted sun rises at its sunrise wherever the reader is.
private val ANCHOR_HOURS = floatArrayOf(5f, 6f, 12f, 15.5f, 18f, 19.5f, 29f)

/**
 * The hour of a painted landscape at [nowUtcSeconds]: the prayer times of the day from Fajr to the next Fajr, each mapped to its hour above, and the
 * moment between them interpolated, so the light changes continuously. The stretch after Isha runs past midnight (19.5 to 29) and wraps into the day.
 */
internal fun paintedHour(times: DayTimes, nowUtcSeconds: Long): Float {
    val anchors = longArrayOf(0, times.sunrise - times.fajr, times.dhuhr - times.fajr, times.asr - times.fajr, times.maghrib - times.fajr,
        times.isha - times.fajr, SECONDS_PER_DAY)
    require((1 until anchors.size).all { anchors[it] > anchors[it - 1] }) {
        "The prayer times from Fajr to the next Fajr are not in order (${anchors.joinToString()} seconds after Fajr); a painted landscape cannot be lit by them"
    }
    val since = (nowUtcSeconds - times.fajr).mod(SECONDS_PER_DAY)
    val segment = (1 until anchors.size).first { since < anchors[it] }
    val share = (since - anchors[segment - 1]).toFloat() / (anchors[segment] - anchors[segment - 1])
    val hour = ANCHOR_HOURS[segment - 1] + share * (ANCHOR_HOURS[segment] - ANCHOR_HOURS[segment - 1])
    return hour.mod(24f)
}
