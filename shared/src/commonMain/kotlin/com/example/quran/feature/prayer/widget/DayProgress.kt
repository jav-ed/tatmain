package com.example.quran.feature.prayer.widget

/**
 * Where the day stands between two of its six times, for a line that moves on steadily instead of jumping from one time to the next.
 * [reached] is the last time that has come. It is -1 on the way to the first Fajr, which begins at Isha: before Fajr, and in the evening once Isha has come.
 * [share] is the part of the way from there to the next time, from 0 to 1. [prayerShare] is the same from one prayer to the next: sunrise lies on the way and does not end it.
 */
data class DayProgress(val reached: Int, val share: Float, val prayerShare: Float, private val fromUtcSeconds: Long, private val toUtcSeconds: Long) {
    /** How long a drawn line may stand still: a sixteenth of the way, which is about 4 dp between two columns, and never under ten minutes. */
    val stepSeconds: Long get() = ((toUtcSeconds - fromUtcSeconds) / STEPS).coerceAtLeast(SHORTEST_STEP_SECONDS)

    private companion object {
        const val STEPS = 16
        const val SHORTEST_STEP_SECONDS = 600L
    }
}

/** The progress at [now] over the six [times] of the day at the place. [tomorrowFajr] is set once Isha has come and Fajr is the next prayer. */
internal fun dayProgress(times: List<Long>, now: Long, tomorrowFajr: Long?): DayProgress {
    require(times.size == 6) { "The day has six times including sunrise, got ${times.size}" }
    val reached = if (tomorrowFajr != null) -1 else times.indexOfLast { it <= now }
    val from = when {
        tomorrowFajr != null -> times.last()
        // Yesterday's Isha is not in today's outlook. Today's, a day earlier, is a minute or two off, far less than the line can show.
        reached < 0 -> times.last() - SECONDS_PER_DAY
        else -> times[reached]
    }
    val to = tomorrowFajr ?: checkNotNull(times.getOrNull(reached + 1)) { "Isha has come at $now, so the progress needs the Fajr of tomorrow" }
    check(to > from) { "The times of the day are not in order: $from to $to in $times" }
    fun share(from: Long, to: Long) = ((now - from).toFloat() / (to - from)).coerceIn(0f, 1f)
    val way = share(from, to)
    return DayProgress(reached, way, if (reached == FAJR || reached == SUNRISE) share(times[FAJR], times[DHUHR]) else way, from, to)
}

// The places of the first three in the day's order.
private const val FAJR = 0
private const val SUNRISE = 1
private const val DHUHR = 2

private const val SECONDS_PER_DAY = 86_400L
