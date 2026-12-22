package com.example.quran.feature.dua.page

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.audio.CANNOT_START_AT_AYAH
import com.example.quran.core.design.components.PlayPauseIcon
import com.example.quran.core.design.components.cards.stage.StagePill
import com.example.quran.core.design.components.controls.buttons.PLAY_RING_TARGET
import com.example.quran.core.design.components.controls.buttons.PlayRing
import com.example.quran.core.design.components.controls.buttons.PlayRingState
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.controls.buttons.pullRingStart
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.dua.DuaHearing
import com.example.quran.feature.dua.DuaLine
import com.example.quran.feature.dua.DuaWords

/** What the Listen of a passage (or of the whole dua) shows. */
internal sealed interface ListenState {
    /** The voice cannot start the passage's surah at an ayah: a sentence says so, with the way to another reciter, and there is no button to press. */
    data object Unavailable : ListenState

    data object Ready : ListenState

    /** The sound is being got ready; [retry] says that a server is asked again, so the wait is not silent (2026-12-02). */
    data class Starting(val retry: String? = null) : ListenState

    /** [ayah] is the one the sound is at, shown only where the passage has several. */
    data class Playing(val ayah: Int?) : ListenState

    data class Paused(val ayah: Int?) : ListenState

    /** [message] says why it could not be heard, in our own words. */
    data class Failed(val message: String) : ListenState
}

/**
 * The Listen of the passage number [passage] (from 0): what [hearing] says of it, or Ready when the sound is elsewhere or silent. A passage of [ayat] ayat shows the ayah that is heard; [canStart] is whether
 * the voice can start the passage's surah at an ayah, which a recording in one file per surah cannot always do.
 */
internal fun listenStateOf(hearing: DuaHearing, passage: Int, ayat: Int, canStart: Boolean): ListenState = when {
    !canStart -> ListenState.Unavailable
    hearing is DuaHearing.Starting && hearing.passage == passage -> ListenState.Starting(hearing.retry)
    hearing is DuaHearing.Hearing && hearing.passage == passage -> hearing.ayah.takeIf { ayat > 1 }.let { if (hearing.isPlaying) ListenState.Playing(it) else ListenState.Paused(it) }
    hearing is DuaHearing.Problem && hearing.passage == passage -> ListenState.Failed(hearing.message)
    else -> ListenState.Ready
}

/**
 * The Listen of the whole dua, on its stage: it follows whatever of the dua is heard (Pause and Go on control the same sound as the passage's own button), and is Ready again after a problem, which the
 * card of the passage that failed carries.
 */
internal fun listenStateOfDua(hearing: DuaHearing): ListenState = when (hearing) {
    DuaHearing.Silent, is DuaHearing.Problem -> ListenState.Ready
    is DuaHearing.Starting -> ListenState.Starting(hearing.retry)
    is DuaHearing.Hearing -> if (hearing.isPlaying) ListenState.Playing(null) else ListenState.Paused(null)
}

/** The Listen of one passage: what it shows and what its buttons do. */
internal class PassageListening(val state: ListenState, val onListen: () -> Unit, val onPause: () -> Unit, val onResume: () -> Unit, val onChooseReciter: () -> Unit)

// What the button shows and does in one state: the ring, the word, and the press (none while the sound is only being got ready).
private class Face(val ring: PlayRingState, val word: String, val onClick: (() -> Unit)?)

private fun faceOf(state: ListenState, readyLabel: String, onListen: () -> Unit, onPause: () -> Unit, onResume: () -> Unit): Face = when (state) {
    ListenState.Ready -> Face(PlayRingState.Ready, readyLabel, onListen)
    is ListenState.Starting -> Face(PlayRingState.Getting(null), state.retry ?: DuaWords.STARTING, null)
    is ListenState.Playing -> Face(PlayRingState.Playing, DuaWords.PAUSE, onPause)
    is ListenState.Paused -> Face(PlayRingState.Paused, DuaWords.GO_ON, onResume)
    is ListenState.Failed -> Face(PlayRingState.Problem, DuaWords.TRY_AGAIN, onListen)
    ListenState.Unavailable -> error("A passage the voice cannot start has no button to press: the page draws the sentence of CannotListen instead")
}

/**
 * The play button of a passage: the one ring of the app ([PlayRing]) with its word beside it, both one target. The word is [readyLabel] while nothing of this plays, and Pause, Go on or Try again after.
 * A dua of several passages says which passage a button belongs to ([passageNumber], from 1) to a screen reader, because each of them would otherwise be "Listen".
 */
@Composable
internal fun ListenButton(state: ListenState, readyLabel: String, passageNumber: Int?, onListen: () -> Unit, onPause: () -> Unit, onResume: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val face = faceOf(state, readyLabel, onListen, onPause, onResume)
    // The word says it all for a dua of one passage; with several the description names the passage.
    val description = passageNumber?.let { DuaWords.forPassage(face.word, it) }
    Row(
        modifier
            .pullRingStart()
            .heightIn(min = PLAY_RING_TARGET)
            .clip(ControlStyle.standard)
            .then(face.onClick?.let { Modifier.clickable(role = Role.Button, onClick = it) } ?: Modifier)
            .semantics(mergeDescendants = true) { description?.let { contentDescription = it } }
            .padding(end = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        PlayRing(face.ring)
        // The word changes with a crossfade, in the quick time of the app, as the symbol in the ring does (block Z-D15); no loop, because the player already shows what plays.
        Crossfade(face.word, animationSpec = motionSpec(Motion.QUICK_MILLIS), label = "listen word") { word -> QuranText(word, typography.label, color = colors.accent) }
        val line = when (state) {
            is ListenState.Playing -> state.ayah?.let(DuaWords::hearingAyah)
            is ListenState.Paused -> state.ayah?.let(DuaWords::pausedAtAyah)
            else -> null
        }
        line?.let { DuaLine(it, typography.caption, Modifier.padding(start = Spacing.xs)) }
    }
}

/** The Listen of the whole dua as the button of its stage, with the same states and words as the button of a passage. */
@Composable
internal fun ListenPill(state: ListenState, readyLabel: String, onListen: () -> Unit, onPause: () -> Unit, onResume: () -> Unit) {
    val colors = QuranTheme.colors
    val face = faceOf(state, readyLabel, onListen, onPause, onResume)
    StagePill({ face.onClick?.invoke() }, filled = true, enabled = face.onClick != null) {
        if (face.onClick != null) PlayPauseIcon(face.ring == PlayRingState.Playing, colors.heroDeep, size = IconSize.small)
        Crossfade(face.word, animationSpec = motionSpec(Motion.QUICK_MILLIS), label = "listen word") { word -> QuranText(word, QuranTheme.typography.label, color = colors.heroDeep) }
    }
}

/** The sentence for a passage that the voice cannot start, in the reader's own words, and the way to another reciter. */
@Composable
internal fun CannotListen(onChooseReciter: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        // English words read left to right in any layout, like the rows of the sheets.
        NoWidowText(CANNOT_START_AT_AYAH, QuranTheme.typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = QuranTheme.colors.textSecondary)
        TextButton(DuaWords.CHOOSE_RECITER, onChooseReciter, atStart = true)
    }
}
