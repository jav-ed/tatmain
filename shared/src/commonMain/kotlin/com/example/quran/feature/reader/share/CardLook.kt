package com.example.quran.feature.reader.share

import androidx.compose.ui.graphics.Color
import com.example.quran.core.language.words.ReaderShareText

/**
 * The ways the card of an ayah can look (feature P9): a background and the colours that sit on it. The card has its own colours and does not
 * follow the reader's theme, because the picture is sent to somebody who has another one. Every pair of text and background has enough
 * contrast to be read on a phone in daylight (checked in `CardLookTest`).
 */
enum class CardLook(private val labelWords: () -> String, val background: Color, val text: Color, val secondary: Color, val ornament: Color) {
    Green({ ReaderShareText.green }, Color(0xFF0E5C4A), Color(0xFFFBF7EE), Color(0xFFC9DDD5), Color(0xFFE8C97C)),
    Paper({ ReaderShareText.paper }, Color(0xFFFBF7EE), Color(0xFF1F2420), Color(0xFF5E655F), Color(0xFF8A6A1F)),
    Night({ ReaderShareText.night }, Color(0xFF0B1220), Color(0xFFE6E9F0), Color(0xFF9AA5B8), Color(0xFFD4B36A)),
    Sand({ ReaderShareText.sand }, Color(0xFFF1E6CF), Color(0xFF2B2418), Color(0xFF6A5E48), Color(0xFF7D5F1B));

    val label: String get() = labelWords()
}
