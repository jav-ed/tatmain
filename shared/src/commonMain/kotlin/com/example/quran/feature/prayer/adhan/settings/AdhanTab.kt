package com.example.quran.feature.prayer.adhan.settings

import com.example.quran.core.language.words.PrayerAdhanLookText

/** Keep Sound beside the scene choices, including when a custom picture offers Light and Motion. */
enum class AdhanTab(private val labelWords: () -> String) {
    Sound({ PrayerAdhanLookText.sound }),
    Display({ PrayerAdhanLookText.display });

    val label: String get() = labelWords()
}
