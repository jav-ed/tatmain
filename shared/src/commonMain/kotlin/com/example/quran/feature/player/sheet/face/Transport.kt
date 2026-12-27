package com.example.quran.feature.player.sheet.face

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.design.components.PlayPauseIcon
import com.example.quran.core.language.words.PlayerControlsText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.feature.player.sheet.GlyphButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.components.controls.seek.bar.AyahSlider
import com.example.quran.feature.player.sheet.TransportActions

/**
 * The controls of the face of the full player: the seek bar over the ayat, and under it the ayah before, the pause or play and the ayah after, all bare solid glyphs of one weight (the craft pass of 2026-12-11;
 * a pressed disc and a target of 48 dp or more, see [GlyphButton]). While a finger holds the bar at another ayah, a gold notch keeps the place of the one that plays ([AyahSlider]). The skips by five and ten ayat are on
 * "Go to", because they are rarer. [onScrub] says which ayah the finger is at while it drags the bar, so the face can show it before the recitation goes there.
 */
@Composable
internal fun Transport(state: PlayerState.Playing, onScrub: (Int?) -> Unit, actions: TransportActions, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        if (state.isBuffering && state.isPlaying) QuranText(PlayerControlsText.loading, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)

        // A seek bar over the ayat of the surah. A recitation played whole, without marks, has no ayat to go to. A range has its own few ayat to move between, with the step buttons, and the bar would
        // span the whole surah. A page or a juz is moved through with the step buttons too.
        if (state.following && !state.isRange && state.span == null) AyahSlider(state.ayah.ayah, state.ayahCount, actions.onGoToAyah, onDrag = onScrub, keepsPlace = true)

        // A surah without ayah marks moves by time and never pretends to know which ayah is playing.
        if (!state.following) {
            key(state.reciter.id, state.ayah.surah) {
                RecordingControls(state, actions) { PauseButton(state.isPlaying, actions.onToggle) }
            }
            return@Column
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.Center) {
            StepButton(PlayerControlsText.previousAyah, LucideIcons.SkipBackFilled, state.hasPrevious, Modifier.weight(1f)) { actions.onSkipBy(-1) }
            PauseButton(state.isPlaying, actions.onToggle)
            StepButton(PlayerControlsText.nextAyah, LucideIcons.SkipForwardFilled, state.hasNext, Modifier.weight(1f)) { actions.onSkipBy(1) }
        }
    }
}

// Pause while it plays and play while it waits: the heaviest glyph of the face, in a target of 64 dp.
@Composable
private fun PauseButton(isPlaying: Boolean, onToggle: () -> Unit) {
    GlyphButton(if (isPlaying) SharedActionsText.pause else SharedActionsText.play, onToggle, Modifier.size(PLAY_TARGET)) { PlayPauseIcon(isPlaying, QuranTheme.colors.text, size = PLAY_GLYPH) }
}

// One step of the face: the skip glyph with its words under it, because a glyph alone does not say whether it steps an ayah or a surah. It stays in place but dimmed where there is no ayah to go to. The glyph
// stands as high as the pause is, and the two steps share the room the pause leaves (weight), so at a large text size their words wrap between the words and never inside one ("Previou" over "s ayah"). The words keep clear of the rounded corners of the pressed disc, which would cut a letter at the edge.
@Composable
private fun StepButton(label: String, icon: ImageVector, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = QuranTheme.colors
    Box(modifier, contentAlignment = Alignment.TopCenter) {
        GlyphButton(label, onClick, Modifier.widthIn(min = STEP_MIN_WIDTH), enabled, RoundedCornerShape(STEP_CORNER)) {
            Column(Modifier.padding(start = Spacing.m, end = Spacing.m, top = (PLAY_TARGET - STEP_GLYPH) / 2, bottom = Spacing.s), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs / 2)) {
                LucideIcon(icon, if (enabled) colors.text else colors.disabled, size = STEP_GLYPH)
                QuranText(label, QuranTheme.typography.caption, color = if (enabled) colors.textSecondary else colors.disabled, textAlign = TextAlign.Center)
            }
        }
    }
}

private val PLAY_TARGET = 64.dp
private val PLAY_GLYPH = 36.dp
private val STEP_GLYPH = 28.dp
private val STEP_CORNER = 24.dp
private val STEP_MIN_WIDTH = 96.dp
