package com.example.quran.core.settings

import com.example.quran.core.language.words.SettingsChoicesText
import com.example.quran.core.language.words.SharedStatesText

/**
 * How fast the reader scrolls by itself (feature R13), in density-independent pixels a second. [Off] means the reader offers no auto-scroll.
 * With the Arabic at its default size a screen is read in about half a minute at Slow, in a quarter of a minute at Medium and a few seconds
 * faster than that at Fast, which is meant for a reader who knows the text.
 */
enum class AutoScrollSpeed(private val displayNameWords: () -> String, val dpPerSecond: Float) {
    Off({ SharedStatesText.off }, 0f),
    Slow({ SettingsChoicesText.slow }, 24f),
    Medium({ SettingsChoicesText.medium }, 48f),
    Fast({ SettingsChoicesText.fast }, 96f);

    val displayName: String get() = displayNameWords()
}
