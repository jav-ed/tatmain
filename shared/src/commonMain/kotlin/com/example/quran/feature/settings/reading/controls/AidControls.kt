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
import com.example.quran.core.settings.AutoScrollSpeed
import com.example.quran.core.settings.ReadingSettings

/** The reading aids of the reader (feature R13): the two switches (the screen that stays on, the focus mode) and the speed of the scrolling that moves by itself, with its note under it. */
@Composable
internal fun AidControls(settings: ReadingSettings, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit) {
    val speeds = AutoScrollSpeed.entries
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Column {
            SwitchRow("Keep the screen on while reading", settings.keepScreenOn, { on -> onChange { it.copy(keepScreenOn = on) } })
            HairlineDivider()
            SwitchRow(
                "Focus mode",
                settings.focusMode,
                { on -> onChange { it.copy(focusMode = on) } },
                description = "Focus mode sends the buttons at the top away while you read forward. They come back when you scroll back, or tap the text.",
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            TabsSection("Auto-scroll speed", speeds.map { it.displayName }, speeds.indexOf(settings.autoScroll), onSelect = { index -> onChange { it.copy(autoScroll = speeds[index]) } })
            NoWidowText(
                "With a speed chosen, the reader shows a play button. It scrolls on its own until you touch the text or press the button again.",
                QuranTheme.typography.caption,
                color = QuranTheme.colors.textSecondary,
            )
        }
    }
}
