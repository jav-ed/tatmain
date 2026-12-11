package com.example.quran.feature.settings.reading.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.controls.UnderlineTabs
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.pickers.TabsSection
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.settings.ReadingSettings

/**
 * The choice of the design theme (feature R8): fixed or following the system as two underline tabs, then each theme as a small page drawn in its own paper, ink, gold and accent ([ThemeGrid]),
 * so the reader sees the look before choosing it. When the reader follows the system, one theme is chosen for a light system and one for a dark one. On a page of its own ([alone]) the tabs
 * have no label above them, because it would repeat the title of the page.
 */
@Composable
fun ThemeControls(settings: ReadingSettings, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit, alone: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        val ways = listOf("Fixed", "Follow the system")
        val chosen = if (settings.followSystem) 1 else 0
        val choose = { index: Int -> onChange { it.copy(followSystem = index == 1) } }
        if (alone) UnderlineTabs(ways, chosen, choose) else TabsSection("Theme", ways, chosen, choose)
        if (settings.followSystem) {
            ThemeSection("When the system is light", AppTheme.entries.filter { !it.colors.isDark }, settings.lightTheme) { theme -> onChange { it.copy(lightTheme = theme) } }
            ThemeSection("When the system is dark", AppTheme.entries.filter { it.colors.isDark }, settings.darkTheme) { theme -> onChange { it.copy(darkTheme = theme) } }
        } else {
            ThemeSection("Look", AppTheme.entries, settings.theme) { theme -> onChange { it.copy(theme = theme) } }
        }
    }
}

@Composable
private fun ThemeSection(title: String, themes: List<AppTheme>, selected: AppTheme, onPick: (AppTheme) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        QuranText(title, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText)
        ThemeGrid(themes, selected, onPick)
    }
}
