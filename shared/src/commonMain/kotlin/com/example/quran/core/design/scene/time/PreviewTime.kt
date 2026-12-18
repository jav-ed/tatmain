package com.example.quran.core.design.scene.time

import com.example.quran.core.design.scene.SkyNow

internal const val SAMPLE_SUNSET = 17 * 60

/** A preview never changes the clock. Only a known day can supply prayer times. */
internal fun SkyNow.previewAt(minute: Int?): SkyNow {
    if (minute == null) return this
    require(minute in 0 until MINUTES_PER_DAY) { "Preview minute must be within one day, got $minute" }
    return SkyNow(day?.skyAt(minute) ?: illustratedSky(minute), moon, day)
}

// Color stops for a day with no location, with the same painted sunset as Home.
private val stops = listOf(
    0 to SkyTone.Night, 300 to SkyTone.Night, 360 to SkyTone.Dawn,
    480 to SkyTone.Day, 780 to SkyTone.Day, 915 to SkyTone.Afternoon,
    SAMPLE_SUNSET to SkyTone.Dusk, 1170 to SkyTone.Night, MINUTES_PER_DAY to SkyTone.Night,
)

internal fun illustratedSky(minute: Int): SkyMoment {
    val index = stops.indexOfFirst { it.first > minute }
    val (start, from) = stops[index - 1]
    val (end, to) = stops[index]
    val fraction = (minute - start).toFloat() / (end - start)
    val tone = mixed(from, to, fraction * fraction * (3 - 2 * fraction))
    return SkyMoment(tone, minute.toFloat() / MINUTES_PER_DAY)
}
