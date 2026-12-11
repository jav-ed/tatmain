package com.example.quran.feature.player.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.design.components.PlayPauseIcon
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.components.controls.seek.bar.AyahSlider

/**
 * The foot of the full player, the same under every page so that pausing, stepping and moving along the surah are one touch wherever the listener is, and a change on the options page is heard at once: the seek bar
 * over the ayat, and under it the ayah before, the one round play or pause button and the ayah after. The skips by five and ten ayat are on the page "Go to", because they are rarer. [onScrub] says which ayah
 * the finger is at while it drags the bar, so the first page can show it before the recitation goes there.
 */
@Composable
internal fun Transport(state: PlayerState.Playing, onScrub: (Int?) -> Unit, actions: PlayerActions, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        if (state.isBuffering && state.isPlaying) QuranText("Loading audio", QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)

        // A seek bar over the ayat of the surah. A recitation played whole, without marks, has no ayat to go to. A range has its own few ayat to move between, with the step buttons, and the bar would
        // span the whole surah. A page or a juz is moved through with the step buttons too.
        if (state.following && !state.isRange && state.span == null) AyahSlider(state.ayah.ayah, state.ayahCount, actions.onGoToAyah, onDrag = onScrub)

        // A recording played whole has no ayah to step to: its foot is the round button alone, in the middle, and not two buttons that stay dimmed for as long as it plays.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (state.following) StepButton("Previous ayah", LucideIcons.SkipBack, state.hasPrevious, Modifier.weight(1f)) { actions.onSkipBy(-1) }
            PlayButton(state.isPlaying, actions.onToggle)
            if (state.following) StepButton("Next ayah", LucideIcons.SkipForward, state.hasNext, Modifier.weight(1f)) { actions.onSkipBy(1) }
        }
    }
}

// The round button of the foot: the accent, larger than the 48 dp a finger needs, with the pause or the play inside it.
@Composable
private fun PlayButton(isPlaying: Boolean, onToggle: () -> Unit) {
    val colors = QuranTheme.colors
    Box(
        modifier = Modifier
            .size(PLAY_SIZE)
            .clip(CircleShape)
            .background(colors.accent)
            .semantics { contentDescription = if (isPlaying) "Pause" else "Play" }
            .clickable(role = Role.Button, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        PlayPauseIcon(isPlaying, colors.onAccent, size = 28.dp)
    }
}

// One step of the foot: the skip symbol with its words under it, because a symbol alone does not say whether it steps an ayah or a surah. It stays in place but dimmed where there is no ayah to go to.
// The two steps share the room the round button leaves, so at a large text size their words wrap between the words and never inside one ("Previou" over "s ayah").
@Composable
private fun StepButton(label: String, icon: ImageVector, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = QuranTheme.colors
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .widthIn(min = STEP_MIN_WIDTH)
                .clip(RoundedCornerShape(14.dp))
                .semantics(mergeDescendants = true) {
                    contentDescription = label
                    if (!enabled) disabled()
                }
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = Spacing.s, vertical = Spacing.s),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs / 2),
        ) {
            LucideIcon(icon, if (enabled) colors.text else colors.text.copy(alpha = DIMMED_OPACITY), size = 24.dp)
            QuranText(label, QuranTheme.typography.caption, color = if (enabled) colors.textSecondary else colors.textSecondary.copy(alpha = DIMMED_OPACITY), textAlign = TextAlign.Center)
        }
    }
}

private val PLAY_SIZE = 64.dp
private val STEP_MIN_WIDTH = 96.dp
private const val DIMMED_OPACITY = 0.4f
