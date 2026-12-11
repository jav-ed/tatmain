package com.example.quran.feature.settings.reading.controls.typography

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.settings.ReadingSettings

/**
 * The fonts of the reader (features R5, R18 and R19): the Arabic style ([ArabicStyleList], each shown in its own font with its script), and the faces for Latin letters ([LatinFontChoice]):
 * one for the text of the interface and one for the translations in Latin script, chosen in one list.
 */
@Composable
fun FontControls(settings: ReadingSettings, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        // A style of another script is a text of its own (R18): the list shows each style with the Bismillah of its script, so the difference is seen, not explained.
        ArabicStyleList(settings.arabicFont) { font -> onChange { it.copy(arabicFont = font) } }
        LatinFontChoice(settings, onChange)
    }
}
