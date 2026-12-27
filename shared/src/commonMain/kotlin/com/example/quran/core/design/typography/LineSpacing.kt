package com.example.quran.core.design.typography

import com.example.quran.core.language.words.DownloadsFontsText
import com.example.quran.core.language.words.PlayerQueueText

/**
 * How much room there is between the lines of the Arabic and of the translation (feature R6), chosen apart from the size.
 * [factor] multiplies the line height the text styles are built with, so Normal is the line height the app was designed
 * with. The marks above and below the Arabic letters need room: Tight is the closest that still keeps them apart.
 */
enum class LineSpacing(private val displayNameWords: () -> String, val factor: Float) {
    Tight({ DownloadsFontsText.tight }, 0.88f),
    Normal({ PlayerQueueText.normal }, 1f),
    Roomy({ DownloadsFontsText.roomy }, 1.2f);

    val displayName: String get() = displayNameWords()
}
