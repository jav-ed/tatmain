package com.example.quran.feature.settings.reading.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.controls.selection.UnderlineTabs
import com.example.quran.core.design.components.pickers.PictureGrid
import com.example.quran.core.design.components.pickers.TabsSection
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.theme.themes.Look
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.ThemeMode
import com.example.quran.core.settings.look
import com.example.quran.core.settings.themeMode
import com.example.quran.core.settings.withMode
import com.example.quran.core.settings.withTheme

/**
 * The choice of the design theme (feature R8): the switch (always light, always dark, follow the phone) as underline tabs, then the looks as small pages drawn in their own paper, ink, gold
 * and accent, so the reader sees a look before choosing it. A look with two faces is one page (split in two while the phone decides); Classic shows its palettes for the face or faces the
 * switch asks for. On a page of its own ([alone]) the tabs have no label above them, because it would repeat the title of the page.
 */
@Composable
fun ThemeControls(settings: ReadingSettings, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit, alone: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        val mode = settings.themeMode
        val labels = ThemeMode.entries.map { it.label }
        val choose = { index: Int -> onChange { it.withMode(ThemeMode.entries[index]) } }
        if (alone) UnderlineTabs(labels, mode.ordinal, choose) else TabsSection("Theme", labels, mode.ordinal, choose)
        val pick = { theme: AppTheme -> onChange { it.withTheme(theme) } }
        ThemeSection("Look") { InkLook(settings, pick) }
        if (mode == ThemeMode.Follow) {
            Classic("Classic, when the phone is light", dark = false, settings.lightTheme, pick)
            Classic("Classic, when the phone is dark", dark = true, settings.darkTheme, pick)
        } else {
            Classic("Classic", dark = mode == ThemeMode.Dark, settings.theme, pick)
        }
    }
}

@Composable
private fun InkLook(settings: ReadingSettings, onPick: (AppTheme) -> Unit) {
    val mode = settings.themeMode
    val face = if (mode == ThemeMode.Dark) AppTheme.InkNight else AppTheme.Ink
    PictureGrid(listOf(face), COLUMNS) { theme, modifier ->
        ThemePreviewCard(theme, Look.Ink.displayName, settings.look == Look.Ink, { onPick(theme) }, modifier, night = AppTheme.InkNight.takeIf { mode == ThemeMode.Follow })
    }
}

@Composable
private fun Classic(title: String, dark: Boolean, chosen: AppTheme, onPick: (AppTheme) -> Unit) {
    val palettes = AppTheme.entries.filter { it.look == Look.Classic && it.colors.isDark == dark }
    ThemeSection(title) { ThemeGrid(palettes, chosen, onPick) }
}

@Composable
private fun ThemeSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        QuranText(title, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText)
        content()
    }
}
