package com.example.quran.feature.prayer.adhan.player.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.buttons.SymbolButton
import com.example.quran.core.design.components.text.FitText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.adhan.*
import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.language.words.PrayerAdhanPlayerText
import com.example.quran.core.prayer.adhan.words.ListeningTimeline
import com.example.quran.core.design.scene.web.Dusk
import com.example.quran.feature.prayer.call.voices.ringOf
import com.example.quran.feature.prayer.call.voices.ringWords

/** The time and the waveform. They stay while the other controls rest, because the waveform shows the adhan's way (owner, 2026-12-17). */
@Composable
internal fun ListeningTrack(
    voice: AdhanVoice, playback: AdhanPlayback, position: () -> Int, length: Int, ready: Boolean,
    seek: (Int) -> Unit, onDrag: (Int?) -> Unit,
) {
    val type = QuranTheme.typography
    // The clock changes once a second, the position ten times: only a new second recomposes the times.
    val read by rememberUpdatedState(position)
    val elapsed by remember { derivedStateOf { adhanClock(read()) } }
    val left by remember(length) { derivedStateOf { adhanClock((length - read()).coerceAtLeast(0)) } }
    val label = when (playback) {
        is AdhanPlayback.Failed -> PrayerCallPageText.couldNotPlay
        is AdhanPlayback.Loading -> PrayerCallPageText.preparing
        else -> elapsed
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val large = isLargeText()
        if (ready && large) VoiceTrack(voice, position, length, Dusk.gold, Dusk.quiet, onDrag, seek)
        Row(Modifier.fillMaxWidth().heightIn(min = Spacing.touchTarget), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            QuranText(label, type.caption, color = Dusk.ink)
            if (ready && !large) VoiceTrack(voice, position, length, Dusk.gold, Dusk.quiet, onDrag, seek, Modifier.weight(1f))
            else Spacer(Modifier.weight(1f))
            QuranText("−$left", type.caption, color = Dusk.ink, modifier = Modifier.clearAndSetSemantics { contentDescription = PrayerAdhanPlayerText.remaining(left) })
        }
    }
}

/** Speed, the phrase steps, play and repeat. */
@Composable
internal fun ListeningControls(
    voice: AdhanVoice, player: AdhanPlayer, playback: AdhanPlayback, position: () -> Int, length: Int, ready: Boolean,
    timeline: ListeningTimeline?, toggle: () -> Unit, seek: (Int) -> Unit,
) {
    val type = QuranTheme.typography
    val options by player.options.collectAsState()
    fun configure(value: PreviewOptions) {
        val current = player.state.value
        if (current.isPreview && current.recordingId == voice.id && current !is AdhanPlayback.Loading) player.configurePreview(value)
    }
    val read by rememberUpdatedState(position)
    // The buttons change only when the phrase does.
    val index by remember(timeline) { derivedStateOf { timeline?.indexAt(read()) ?: 0 } }
    val playing = playback is AdhanPlayback.Playing
    val large = isLargeText()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(Modifier.fillMaxWidth().padding(vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly) {
            SymbolButton(PrayerAdhanPlayerText.speed(options.rate.label), { configure(options.copy(rate = options.rate.next())) },
                Modifier.size(Spacing.touchTarget), enabled = ready) {
                FitText(options.rate.label, type.label, color = Dusk.quiet)
            }
            Step(-1, timeline, index, position, length, ready, seek)
            Box(
                Modifier.size(if (large) 58.dp else 72.dp).clip(CircleShape).background(Dusk.gold)
                    .semantics { contentDescription = ringWords(voice, ringOf(voice.id, playback)) }
                    .clickable(role = Role.Button, onClick = toggle),
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(when (playback) {
                    is AdhanPlayback.Loading -> LucideIcons.Square
                    is AdhanPlayback.Failed -> LucideIcons.RefreshCw
                    else -> if (playing) LucideIcons.PauseFilled else LucideIcons.PlayFilled
                }, Dusk.lake, size = Spacing.xxl)
            }
            Step(1, timeline, index, position, length, ready, seek)
            val repeat = options.loop != null
            val canRepeat = ready && (repeat || timeline == null || index in timeline.cues.indices)
            SymbolButton(if (timeline == null) PrayerAdhanPlayerText.repeatRecording else PrayerAdhanPlayerText.repeatPhrase, {
                val loop = if (repeat) null else timeline?.interval(index, length) ?: PreviewLoop(0, length)
                configure(options.copy(loop = loop))
            }, Modifier.size(Spacing.touchTarget).semantics { selected = repeat }, enabled = canRepeat) {
                LucideIcon(LucideIcons.RefreshCw, when {
                    !canRepeat -> Dusk.quiet.copy(alpha = .4f)
                    repeat -> Dusk.gold
                    else -> Dusk.quiet
                })
            }
        }
    }
}

@Composable
private fun Step(
    delta: Int, timeline: ListeningTimeline?, index: Int, position: () -> Int, length: Int, ready: Boolean, seek: (Int) -> Unit,
) {
    val next = delta > 0
    val phrase = timeline?.cues?.getOrNull(index + delta)
    val label = if (timeline == null) {
        if (next) PrayerAdhanPlayerText.forward else PrayerAdhanPlayerText.backward
    } else if (next) PrayerAdhanPlayerText.nextPhrase else PrayerAdhanPlayerText.previousPhrase
    val enabled = ready && (timeline == null || phrase != null)
    SymbolButton(label, { seek(phrase?.startMs ?: (position() + delta * 10_000).coerceIn(0, length)) },
        Modifier.size(Spacing.touchTarget), enabled = enabled) {
        val ink = if (enabled) Dusk.ink else Dusk.quiet.copy(alpha = .4f)
        if (timeline == null) QuranText(if (next) "+10" else "−10", QuranTheme.typography.label, color = ink)
        else LucideIcon(if (next) LucideIcons.SkipForwardFilled else LucideIcons.SkipBackFilled, ink)
    }
}
