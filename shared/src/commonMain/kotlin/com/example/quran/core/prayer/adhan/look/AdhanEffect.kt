package com.example.quran.core.prayer.adhan.look

import com.example.quran.core.language.words.PrayerAdhanPlayerText


/**
 * The effects of the adhan screen that belong to the call itself: drawn over the picture it stands on and chosen apart from it, so the reader can combine them (owner, 2026-12-03: "let him combine
 * these effects"). The picture, its light and its movement are the drawn scenes of the home (core/home); these are the adhan's own.
 */
enum class AdhanEffect(private val labelWords: () -> String, private val lineWords: () -> String) {
    LightFromTheCall({ PrayerAdhanPlayerText.lightFromCall }, { PrayerAdhanPlayerText.lightAbout });

    val label: String get() = labelWords()
    val line: String get() = lineWords()

    companion object {
        // "The lights answer the call" lit the windows of the drawn places, which left with them (owner, 2026-12-18): a choice saved with it is dropped.
        internal fun savedOrNull(name: String): AdhanEffect? = if (name == "LightsAnswer") null else valueOf(name)
    }
}
