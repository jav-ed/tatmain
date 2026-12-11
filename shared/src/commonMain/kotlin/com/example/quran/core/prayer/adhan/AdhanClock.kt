package com.example.quran.core.prayer.adhan

/** A time in a recording as the reader reads it ("2:34"), to the nearest second, so a length in a list and the end of its player say the same. */
fun adhanClock(ms: Int): String {
    require(ms >= 0) { "A time in a recording cannot be negative: ${ms}ms" }
    val seconds = (ms + 500) / 1000
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}
