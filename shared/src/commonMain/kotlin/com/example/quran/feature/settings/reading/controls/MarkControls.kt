package com.example.quran.feature.settings.reading.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.NumberDigits
import com.example.quran.core.design.typography.written
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.components.pickers.TabsSection
import com.example.quran.core.language.words.SettingsReadingText
import com.example.quran.core.settings.ReaderMark
import com.example.quran.core.settings.ReadingSettings

/** The marks of the reader (feature R10): which places that begin something it marks, and the digits of the ayah numbers. */
@Composable
internal fun MarkControls(settings: ReadingSettings, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        // Each mark is its own switch, so any few of them can be on together, and each says in a line what it marks.
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText(SettingsReadingText.betweenAyat, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText)
            ReaderMark.entries.forEachIndexed { index, mark ->
                if (index > 0) HairlineDivider()
                val shown = mark in settings.marks
                SwitchRow(mark.displayName, shown, { onChange { it.copy(marks = if (shown) it.marks - mark else it.marks + mark) } }, description = mark.description)
            }
        }
        TabsSection(SettingsReadingText.ayahNumbers, NumberDigits.entries.map { it.displayName }, NumberDigits.entries.indexOf(settings.digits), onSelect = { index -> onChange { it.copy(digits = NumberDigits.entries[index]) } })
        // The choice shown on a number, so the reader sees what the digits look like in the ayah markers.
        QuranText(SettingsReadingText.marker(EXAMPLE_AYAH.written(settings.digits), EXAMPLE_AYAH), QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
    }
}

private const val EXAMPLE_AYAH = 12
