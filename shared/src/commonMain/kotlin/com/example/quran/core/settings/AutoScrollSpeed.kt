package com.example.quran.core.settings

/**
 * How fast the reader scrolls by itself (feature R13), in density-independent pixels a second. [Off] means the reader offers no auto-scroll.
 * With the Arabic at its default size a screen is read in about half a minute at Slow, in a quarter of a minute at Medium and a few seconds
 * faster than that at Fast, which is meant for a reader who knows the text.
 */
enum class AutoScrollSpeed(val displayName: String, val dpPerSecond: Float) {
    Off("Off", 0f),
    Slow("Slow", 24f),
    Medium("Medium", 48f),
    Fast("Fast", 96f),
}
