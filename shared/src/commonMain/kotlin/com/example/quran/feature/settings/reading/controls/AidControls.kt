package com.example.quran.feature.settings.reading.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.pickers.TabsSection
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SettingsReadingText
import com.example.quran.core.settings.AutoScrollSpeed
import com.example.quran.core.settings.ReadingSettings

/** The reading aids of the reader (feature R13): the two switches (the screen that stays on, the focus mode) and the speed of the scrolling that moves by itself, with its note under it. */
@Composable
internal fun AidControls(settings: ReadingSettings, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit) {
    val speeds = AutoScrollSpeed.entries
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Column {
            SwitchRow(SettingsReadingText.keepScreenOn, settings.keepScreenOn, { on -> onChange { it.copy(keepScreenOn = on) } })
            HairlineDivider()
            SwitchRow(
                SettingsReadingText.focusMode,
                settings.focusMode,
                { on -> onChange { it.copy(focusMode = on) } },
                description = SettingsReadingText.focusModeLine,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            TabsSection(SettingsReadingText.autoScroll, speeds.map { it.displayName }, speeds.indexOf(settings.autoScroll), onSelect = { index -> onChange { it.copy(autoScroll = speeds[index]) } })
            NoWidowText(
                SettingsReadingText.autoScrollLine,
                QuranTheme.typography.caption,
                color = QuranTheme.colors.textSecondary,
            )
        }
    }
}
