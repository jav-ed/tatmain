package com.example.quran.feature.prayer.call.voices

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.PLAY_RING_ROOM
import com.example.quran.core.design.components.controls.PlayRing
import com.example.quran.core.design.components.controls.PrimaryButton
import com.example.quran.core.design.components.controls.seek.bar.SeekBar
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.core.prayer.adhan.AdhanProgress
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.adhanClock
import com.example.quran.core.prayer.adhan.recordingId
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.feature.prayer.PrayerNames
import kotlinx.coroutines.flow.StateFlow

/**
 * The player of the sheet, pinned at its foot while a voice is in hand: its name and what it is for, the ring that plays and pauses it, a track with its time and its length, and the one action
 * of the sheet, to use the voice. It stands under the list, which scrolls above it, so the voice in hand and its action never leave the screen and the rows keep their places. A press on the ring
 * only plays: nothing is changed until the reader uses the voice.
 */
@Composable
internal fun VoicePlayerBar(
    voice: AdhanVoice,
    context: Prayer?,
    use: BarUse,
    playback: AdhanPlayback,
    position: StateFlow<AdhanProgress?>,
    onToggle: () -> Unit,
    onSeek: (Int) -> Unit,
    onUse: () -> Unit,
    onOtherPrayers: () -> Unit,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    // What the reader hears runs from the reviewed opening to the end; before the player has said where it is, the bar stands at the start of the length the catalogue gives.
    // Collect here so position ticks never rebuild the voice list or its download controls.
    val progress = if (playback.recordingId == voice.id) position.collectAsState().value else null
    val length = progress?.lengthMs ?: voice.lengthMs
    val shown = progress?.positionMs ?: 0
    var dragged by remember(voice.id) { mutableStateOf<Int?>(null) }
    val failed = playback is AdhanPlayback.Failed && playback.voiceId == voice.id
    HairlineDivider()
    Column(Modifier.fillMaxWidth().padding(top = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            NameText(voice.name, typography.body.copy(fontWeight = FontWeight.SemiBold))
            QuranText(if (failed) "It could not play. Try again." else fitWords(voice, context), typography.caption, color = colors.textSecondary)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            val ring = ringOf(voice.id, playback)
            PlayRing(ring, Modifier.offset(x = -PLAY_RING_ROOM).semantics { contentDescription = ringWords(voice, ring) }.clickable(role = Role.Button, onClick = onToggle))
            Column(Modifier.weight(1f)) {
                SeekBar(
                    value = shown.coerceIn(0, length), min = 0, max = length, onSeek = onSeek,
                    description = "Move through ${voice.name}", stateText = { "${adhanClock(it)} of ${adhanClock(length)}" },
                    onDrag = { dragged = it },
                )
                Row(Modifier.fillMaxWidth()) {
                    QuranText(adhanClock(dragged ?: shown), typography.caption, color = colors.textSecondary, modifier = Modifier.weight(1f))
                    QuranText(adhanClock(length), typography.caption, color = colors.textSecondary)
                }
            }
        }
        val action: @Composable (Modifier) -> Unit = { modifier ->
            when (use) {
                is BarUse.InUse -> QuranText("In use for ${PrayerNames.title(use.prayer)}", typography.label, color = colors.accent, modifier = modifier)
                is BarUse.Offer -> PrimaryButton("Use for ${PrayerNames.title(use.prayer)}", onUse, modifier)
                BarUse.Ask -> PrimaryButton("Use for…", onOtherPrayers, modifier)
            }
        }
        // At the larger text sizes the one action has the whole width and the other way stands under it: side by side, "Use for Maghrib" broke into lines.
        if (isLargeText()) {
            Column(Modifier.fillMaxWidth().padding(bottom = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                action(Modifier.fillMaxWidth())
                if (use !is BarUse.Ask) TextButton("Other prayers", onOtherPrayers)
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(bottom = Spacing.s), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                action(Modifier.weight(1f))
                if (use !is BarUse.Ask) TextButton("Other prayers", onOtherPrayers)
            }
        }
    }
}
