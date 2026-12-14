package com.example.quran.core.settings

import com.example.quran.core.settings.translation.AdditionalTranslationSizes

/** A gesture changes only these values. Clamp each step so reversing at a limit responds immediately. */
data class ReadingSizes(val arabic: Float, val translation: Float, val additional: AdditionalTranslationSizes) {
    fun zoomed(ids: List<String>, factor: Float): ReadingSizes = ReadingSizes(
        (arabic * factor).coerceIn(MIN_ARABIC_SIZE, MAX_ARABIC_SIZE),
        (translation * factor).coerceIn(MIN_TRANSLATION_SIZE, MAX_TRANSLATION_SIZE),
        additional.zoomed(ids, factor),
    )
}
