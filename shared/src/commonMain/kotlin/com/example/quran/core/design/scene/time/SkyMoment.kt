package com.example.quran.core.design.scene.time

import kotlin.math.PI
import kotlin.math.sin

/**
 * Where the sun or the moon stands on its path from one side of the horizon to the other: [share] is 0 at the rise and 1 at the set, and it leaves that range a little while the
 * body goes under the land. The path says where the day stands, not where the sun really is in the sky, as the arc of the prayer page does.
 */
class Arc(val share: Float) {
    /** How high the body stands: 0 on the horizon, 1 at the top of its path. */
    val height: Float get() = sin(PI.toFloat() * share).coerceAtLeast(0f)

    /**
     * How much of the body shows. Behind the picture it fades only outside its path, where the land hides it anyway; in front of the picture it fades along the first and last stretch of
     * its path ([inFront]), so it never stands whole at the edge of its path and then jumps to the other side.
     */
    fun opacity(inFront: Boolean): Float {
        val outside = if (inFront) 0f else FADE_SHARE
        val rising = ((share + outside) / FADE_SHARE).coerceIn(0f, 1f)
        val setting = ((1f + outside - share) / FADE_SHARE).coerceIn(0f, 1f)
        return minOf(rising, setting)
    }
}

/** The sun or the moon as it is drawn now: where it stands on its path and how much of it shows. */
class Body(val isSun: Boolean, val arc: Arc, val opacity: Float)

/**
 * The sky at one moment of the day: its [tone], the sun and the moon on their paths and [dayShare], how far the wall clock of the place has come from midnight to midnight (the stars
 * turn with it). The sun goes from sunrise to Maghrib and the moon from Maghrib to the next Fajr; the day is the six prayer times of the place, so the sun follows the hour wherever the
 * reader is.
 */
class SkyMoment(
    val tone: SkyTone,
    private val sun: Arc?,
    private val moon: Arc?,
    val dayShare: Float,
    /** Where Dhuhr and Asr stand on the path of the sun, as shares of it (the marks of the sundial). */
    val dhuhrShare: Float = 0.5f,
    val asrShare: Float = 0.72f,
    // How grey the weather has made this sky (0 to 1): the sun and the moon show less under it.
    private val dull: Float = 0f,
    /** The hour a painted landscape's shader is drawn in, 0 to 24 ([paintedHour]); the wall clock where no prayer times stand behind the moment. */
    val paintedHour: Float = dayShare * 24f,
) {
    /** The one body that is drawn, the sun or the moon, whichever shows more (the sun when they show the same), or null when none shows. */
    fun lead(inFront: Boolean): Body? {
        val brightness = 1f - DULL_DIMMING * dull
        val bySun = sun?.let { Body(isSun = true, arc = it, opacity = it.opacity(inFront) * brightness) }
        val byMoon = moon?.let { Body(isSun = false, arc = it, opacity = it.opacity(inFront) * brightness) }
        val shown = if (bySun != null && (byMoon == null || bySun.opacity >= byMoon.opacity)) bySun else byMoon
        return shown?.takeIf { it.opacity >= MIN_OPACITY }
    }

    internal fun withTone(light: SkyTone) = SkyMoment(light, sun, moon, dayShare, dhuhrShare, asrShare, dull, paintedHour)

    /** The same moment under a sky of weather ([grayness], 0 to 1, see [SkyTone.overcast]): grey sky and lands, no stars, a dim sun and moon. */
    fun overcast(grayness: Float): SkyMoment = if (grayness <= 0f) this else SkyMoment(tone.overcast(grayness), sun, moon, dayShare, dhuhrShare, asrShare, grayness, paintedHour)

    companion object {
        /** The sky of a reader whose prayer times are not known: no calculated sun or moon. Only the landscape illustration supplies its own sunset. */
        val Unset = SkyMoment(SkyTone.Unset, sun = null, moon = null, dayShare = 0f, paintedHour = NOON)

        /** The light that stays: a bright day sky with no sun and no moon, whatever the hour is. */
        val Fixed = SkyMoment(SkyTone.Day, sun = null, moon = null, dayShare = 0f, paintedHour = NOON)

        /** The night of the picture "Moon of the month": the sky of the dark of the night, with the moon drawn by the picture itself. */
        val Night = SkyMoment(SkyTone.Night, sun = null, moon = null, dayShare = 0f)

        fun of(times: DayTimes, nowUtcSeconds: Long): SkyMoment {
            // Everything is counted from Fajr around the clock of one day, so a night that crosses midnight is one stretch.
            val since = (nowUtcSeconds - times.fajr).mod(SECONDS_PER_DAY)
            val sunrise = times.sunrise - times.fajr
            val maghrib = times.maghrib - times.fajr
            return SkyMoment(
                tone = toneAt(times, since),
                sun = arcAt(since, sunrise, maghrib),
                moon = arcAt(since, maghrib, SECONDS_PER_DAY),
                dayShare = (nowUtcSeconds - times.midnight).mod(SECONDS_PER_DAY) / SECONDS_PER_DAY.toFloat(),
                dhuhrShare = (times.dhuhr - times.sunrise).toFloat() / (times.maghrib - times.sunrise),
                asrShare = (times.asr - times.sunrise).toFloat() / (times.maghrib - times.sunrise),
                paintedHour = paintedHour(times, nowUtcSeconds),
            )
        }

        // The path from [from] to [to] (seconds after Fajr), or null when the body is further outside it than its fade reaches. A moment well before the start belongs to the path that
        // began the day before (the moon after Fajr), so it is moved a day on.
        private fun arcAt(since: Long, from: Long, to: Long): Arc? {
            val moment = if (since < from - EARLIER_PATH_SECONDS) since + SECONDS_PER_DAY else since
            val share = (moment - from).toFloat() / (to - from)
            return if (share < -FADE_SHARE || share > 1f + FADE_SHARE) null else Arc(share)
        }
    }
}

// A body fades over this share of its path, and a moment more than this far before the start of a path is taken to belong to the path of the day before.
private const val FADE_SHARE = 0.07f
private const val EARLIER_PATH_SECONDS = 12_000L
private const val MIN_OPACITY = 0.01f

// Under a fully grey sky the sun and the moon show a quarter of what they show under a clear one.
private const val DULL_DIMMING = 0.75f
