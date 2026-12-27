package com.example.quran.feature.settings.reading.controls.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.pickers.RingedPage
import com.example.quran.core.design.components.rows.SwitchRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SettingsReadingText
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.ThemeMode
import com.example.quran.core.settings.withMode
import com.example.quran.core.settings.withTheme

/**
 * The choice of the design theme (feature R8), without modes (owner, 2026-12-22): the reader takes a paper and it stays, light or dark. One switch makes a pair of it, a light and a dark paper that
 * change with the phone, and then one is chosen in each row. The stage above shows the outcome. Ink has two faces that belong together, so in a pair choosing the one chooses the other too
 * ([withTheme]). On a page of its own ([alone]) no title stands above, because it would repeat the title of the page.
 */
@Composable
fun ThemeControls(settings: ReadingSettings, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit, alone: Boolean = false) {
    val isDark = QuranTheme.colors.isDark
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        if (!alone) QuranText(SettingsReadingText.theme, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText)
        ThemeStage(settings)
        // Switched off, the page stays as it is drawn at this moment.
        SwitchRow(SettingsReadingText.withPhone, settings.followSystem, { on -> onChange { it.withMode(if (on) ThemeMode.Follow else if (isDark) ThemeMode.Dark else ThemeMode.Light) } },
            description = SettingsReadingText.withPhoneLine)
        val pick = { theme: AppTheme -> onChange { it.withTheme(theme) } }
        Papers(SettingsReadingText.lightPapers, dark = false, if (settings.followSystem) settings.lightTheme else settings.theme, pick)
        Papers(SettingsReadingText.darkPapers, dark = true, if (settings.followSystem) settings.darkTheme else settings.theme, pick)
    }
}

/** One row of papers. They are too small for names, so the chosen one is named beside the title, and a screen reader says each. */
@Composable
private fun Papers(title: String, dark: Boolean, chosen: AppTheme, onPick: (AppTheme) -> Unit) {
    val colors = QuranTheme.colors
    val label = QuranTheme.typography.label
    val papers = AppTheme.entries.filter { it.colors.isDark == dark }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            QuranText(title, label, color = colors.ornamentText)
            if (chosen in papers) QuranText(chosen.displayName, label.copy(fontWeight = FontWeight.SemiBold), color = colors.accent)
        }
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(PAPER_GAP)) {
            for (paper in papers) {
                val palette = paper.palette
                RingedPage(paper == chosen, PAPER_HEIGHT, palette.paper, palette.ink.copy(alpha = EDGE_ALPHA),
                    Modifier.weight(1f).selectable(paper == chosen, role = Role.RadioButton) { onPick(paper) }.semantics { contentDescription = paper.displayName }) {
                    Canvas(Modifier.fillMaxSize()) { drawSmallPage(palette) }
                }
            }
            // The shorter row keeps the pages the size of the longer one.
            repeat(LONGEST_ROW - papers.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

private val LONGEST_ROW = AppTheme.entries.groupBy { it.colors.isDark }.values.maxOf { it.size }
private val PAPER_GAP = 4.dp
private val PAPER_HEIGHT = 58.dp
private const val EDGE_ALPHA = 0.18f
