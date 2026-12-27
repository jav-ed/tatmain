package com.example.quran.feature.prayer.adhan.settings

import com.example.quran.core.language.words.PrayerLookText

/** Keep Sound beside the scene choices, including when a custom picture offers Light and Motion. */
enum class AdhanTab(private val labelWords: () -> String) {
    Sound({ PrayerLookText.sound }),
    Display({ PrayerLookText.display });

    val label: String get() = labelWords()
}
