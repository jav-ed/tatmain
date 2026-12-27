package com.example.quran.feature.player.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.design.components.PlayPauseIcon
import com.example.quran.core.design.components.sheets.SHEET_SIDES
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.feature.player.sheet.face.WHOLE_SURAH

/**
 * The one line that stays at the foot of the sheet once the controls are out of sight (the face scrolled down to read, or a page opened by a door): how far through the surah the recitation is as a fine rule along its
 * top, the name of the surah, the ayah and the pause. It says what plays and lets the listener stop it without going back up (owner's pick "B tight", 2026-12-11). A recording played whole has no place to show,
 * so its rule is the bare line.
 */
@Composable
internal fun PinnedLine(state: PlayerState.Playing, surahName: String, actions: PlayerActions, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    Column(modifier.fillMaxWidth().background(colors.surface)) {
        Box(Modifier.fillMaxWidth().height(RULE).background(colors.divider)) {
            // A playback position can be a hair past the end, and a fraction outside 0 to 1 stops the layout, so it is held inside.
            if (state.following) Box(Modifier.fillMaxWidth(state.progress.coerceIn(0f, 1f)).height(RULE).background(colors.accent))
        }
        Row(Modifier.fillMaxWidth().padding(start = SHEET_SIDES, end = SHEET_SIDES - Spacing.xs, top = Spacing.xs, bottom = Spacing.xs), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                QuranText(surahName, QuranTheme.typography.entry, Modifier.weight(1f, fill = false))
                QuranText(if (state.following) SharedPlacesText.ayah(state.ayah.ayah) else WHOLE_SURAH, QuranTheme.typography.caption, Modifier.padding(bottom = Spacing.xs), color = colors.textSecondary)
            }
            GlyphButton(if (state.isPlaying) SharedActionsText.pause else SharedActionsText.play, actions.onToggle, Modifier.size(Spacing.controlHeight)) { PlayPauseIcon(state.isPlaying, colors.text, size = PAUSE_GLYPH) }
        }
    }
}

private val RULE = 2.dp
private val PAUSE_GLYPH = 28.dp
