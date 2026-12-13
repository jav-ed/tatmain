package com.example.quran.feature.player.sheet

/** Seconds as minutes and seconds, for example 12:05. */
internal fun countdown(seconds: Int): String = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"

internal fun timeLabel(millis: Int): String {
    val seconds = millis / 1000
    return if (seconds < 3600) countdown(seconds) else "${seconds / 3600}:${countdown(seconds % 3600).padStart(5, '0')}"
}
