package com.example.quran.feature.player.sheet.pages

import com.example.quran.core.design.components.cards.PageCard
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PlayerControlsText

/**
 * The first door of the Go to page, and the strongest: the reader at the ayah that plays ([line] says which), as the one card of the page, with how far through the surah the recitation is as the
 * rule at its foot ([progress], in gold). The owner wants this door clearly stronger than the way to All surahs (2026-12-05), which is a quiet row among the other surahs below it.
 */
@Composable
internal fun ReaderDoor(line: String, progress: Float, onShowInReader: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    PageCard(Modifier.fillMaxWidth(), footRule = false) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onShowInReader).semantics(mergeDescendants = true) {}.padding(vertical = Spacing.xl),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                Column(Modifier.weight(1f)) {
                    QuranText(PlayerControlsText.showInReader, typography.entry)
                    QuranText(line, typography.caption, color = colors.textSecondary)
                }
                LucideIcon(LucideIcons.ArrowRight, colors.text, size = IconSize.large)
            }
            // A playback position can be a hair past the end, and a fraction outside 0 to 1 stops the layout, so it is held inside.
            Box(Modifier.fillMaxWidth().height(SEAM_HEIGHT).background(colors.divider)) {
                Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(SEAM_HEIGHT).background(colors.ornament))
            }
        }
    }
}

private val SEAM_HEIGHT = 2.dp
