package com.example.quran.core.design.scene.time

internal const val MINUTES_PER_DAY = 1_440
private const val SECONDS_PER_MINUTE = 60L

/**
 * The day of a place at one moment: its six times ([times]) and the moment itself ([nowUtcSeconds]). The settings try other hours of the day with it, so an hour is a minute of the wall
 * clock of the place, counted from the midnight that began the day of the times.
 */
class DayNow(val times: DayTimes, val nowUtcSeconds: Long) {
    /** The minute of the wall clock of the place that it is now. */
    val nowMinute: Int get() = minuteOf(nowUtcSeconds)

    /** The minute of the wall clock of the place that [instant] falls on; a time past midnight (a late Isha in the north) counts on from the midnight that began the day. */
    fun minuteOf(instant: Long): Int = ((instant - times.midnight) / SECONDS_PER_MINUTE).mod(MINUTES_PER_DAY.toLong()).toInt()

    /** The sky at [minute] of the wall clock of the place on this day. */
    fun skyAt(minute: Int): SkyMoment {
        require(minute in 0 until MINUTES_PER_DAY) { "A minute of the day is 0 to ${MINUTES_PER_DAY - 1}, but it is $minute" }
        return SkyMoment.of(times, times.midnight + minute * SECONDS_PER_MINUTE)
    }
}
