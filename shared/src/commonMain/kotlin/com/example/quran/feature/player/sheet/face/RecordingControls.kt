package com.example.quran.feature.player.sheet.face

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.language.words.PlayerControlsText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.feature.player.sheet.GlyphButton
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.design.components.controls.seek.bar.SeekBar
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.player.sheet.TransportActions
import com.example.quran.feature.player.sheet.timeLabel
import kotlinx.coroutines.delay

/** Only this open sheet needs a clock. A duration can arrive after playback starts, including while paused. */
@Composable
internal fun RecordingControls(state: PlayerState.Playing, actions: TransportActions, pause: @Composable () -> Unit) {
    var clock by remember { mutableStateOf(actions.recordingTime()) }
    LaunchedEffect(state.isPlaying, state.isBuffering) {
        while (true) {
            clock = actions.recordingTime()
            delay(if (state.isPlaying) 500L else 1000L)
        }
    }
    val time = clock
    if (time == null) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { pause() }
        return
    }

    val (position, duration) = time
    fun seek(millis: Int) {
        actions.seekRecording(millis)
        // Repeated taps can arrive before the next clock sample.
        clock = time.copy(position = millis)
    }
    fun step(delta: Int) {
        val current = checkNotNull(clock) { "A time step needs an active recording clock" }
        seek((current.position.toLong() + delta).coerceIn(0L, current.duration.toLong()).toInt())
    }
    var dragged by remember { mutableStateOf<Int?>(null) }
    val length = timeLabel(duration)
    SeekBar(
        value = { position }, min = 0, max = duration,
        onSeek = ::seek,
        description = PlayerControlsText.move,
        stateText = { SharedPlacesText.of(timeLabel(it), length) },
        onDrag = { dragged = it },
        modifier = Modifier.heightIn(min = Spacing.touchTarget),
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        QuranText(timeLabel(dragged ?: position), QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
        QuranText(length, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        TimeStep(PlayerControlsText.back10, "−10 s", Modifier.weight(1f)) { step(-STEP) }
        pause()
        TimeStep(PlayerControlsText.forward10, "+10 s", Modifier.weight(1f)) { step(STEP) }
    }
}

@Composable
private fun TimeStep(description: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier, contentAlignment = Alignment.Center) {
        GlyphButton(description, onClick, Modifier.heightIn(min = 64.dp)) {
            QuranText(label, QuranTheme.typography.label)
        }
    }
}

private const val STEP = 10_000
