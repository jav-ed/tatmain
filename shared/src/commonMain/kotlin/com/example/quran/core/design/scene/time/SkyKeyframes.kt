package com.example.quran.core.design.scene.time

private class Keyframe(val at: Long, val tone: SkyTone)

/** The moment [share] of the way from [from] to [to], where [share] may leave 0..1 (the last keyframe stands past the isha). */
private fun between(from: Long, to: Long, share: Double): Long = from + ((to - from) * share).toLong()

/**
 * The skies of the day, each at its moment counted in seconds from Fajr. The night holds until Fajr, the dawn stands halfway to the sunrise, the day is complete 27 % of the way from the
 * sunrise to Dhuhr and holds to 16 % of the way from Dhuhr to Asr, the afternoon stands halfway from Asr to Maghrib, the dusk halfway from Maghrib to Isha, and the night is back two
 * thirds of the Maghrib to Isha span after Isha. Every moment is a share of the stretch between two prayers, so a short winter day and a long summer day each get the whole sequence
 * in their own length.
 */
private fun keyframes(times: DayTimes): List<Keyframe> {
    val sunrise = times.sunrise - times.fajr
    val dhuhr = times.dhuhr - times.fajr
    val asr = times.asr - times.fajr
    val maghrib = times.maghrib - times.fajr
    val isha = times.isha - times.fajr
    return listOf(
        Keyframe(0, SkyTone.Night),
        Keyframe(between(0, sunrise, 0.5), SkyTone.Dawn),
        Keyframe(between(sunrise, dhuhr, 0.27), SkyTone.Day),
        Keyframe(between(dhuhr, asr, 0.16), SkyTone.Day),
        Keyframe(between(asr, maghrib, 0.5), SkyTone.Afternoon),
        Keyframe(between(maghrib, isha, 0.5), SkyTone.Dusk),
        Keyframe(between(maghrib, isha, 1.66).coerceAtMost(SECONDS_PER_DAY), SkyTone.Night),
        Keyframe(SECONDS_PER_DAY, SkyTone.Night),
    )
}

/** The sky [sinceFajr] seconds after Fajr (0 up to a day): the two keyframes around that moment, blended along a smooth step so the colors ease in and out of each sky. */
internal fun toneAt(times: DayTimes, sinceFajr: Long): SkyTone {
    require(sinceFajr in 0 until SECONDS_PER_DAY) { "The moment must lie within a day after Fajr, but it is $sinceFajr seconds after" }
    val keys = keyframes(times)
    var i = 0
    while (i < keys.size - 2 && sinceFajr >= keys[i + 1].at) i++
    val from = keys[i]
    val to = keys[i + 1]
    val share = if (to.at == from.at) 1f else smoothStep((sinceFajr - from.at).toFloat() / (to.at - from.at))
    return mixed(from.tone, to.tone, share)
}
