package com.example.quran.feature.prayer.adhan.player.controls

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.seek.bar.SeekBar
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.language.words.PrayerAdhanPlayerText
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.VoiceWaveform
import com.example.quran.core.prayer.adhan.adhanClock

/** Media time advances left to right. Only the playhead and the ink of passed bars change on a tick; the bar reads [position] while it lays out and draws, so a tick composes nothing. */
@Composable
internal fun VoiceTrack(
    voice: AdhanVoice,
    position: () -> Int,
    length: Int,
    played: Color,
    ahead: Color,
    onDrag: (Int?) -> Unit,
    onSeek: (Int) -> Unit,
    modifier: Modifier = Modifier,
) = key(voice.id) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        SeekBar(
            value = position, min = 0, max = length, onSeek = onSeek, modifier = modifier.height(Spacing.touchTarget),
            description = PrayerAdhanPlayerText.moveThrough(voice.name), spokenStep = 1000, stateText = { PrayerAdhanPlayerText.position(adhanClock(it), adhanClock(length)) },
            onDrag = onDrag,
        ) { fraction ->
            Waveform(voice, played, ahead, fraction = fraction)
        }
    }
}

/** A scheduled call displays the same measurements without a seek target. */
@Composable
internal fun Waveform(voice: AdhanVoice, played: Color, ahead: Color, lengthMs: Int = voice.lengthMs, fraction: () -> Float) {
    val waveform by produceState<VoiceWaveform?>(null, voice.id) { value = VoiceWaveform.forVoice(voice) }
    androidx.compose.foundation.layout.Spacer(
        Modifier.fillMaxWidth().height(Spacing.xxl).drawWithCache {
            val samples = waveform?.bars((size.width / 4.dp.toPx()).toInt().coerceAtLeast(1), lengthMs)
            val step = if (samples == null) 0f else size.width / samples.size
            val pen = step * .64f
            val needle = 2.dp.toPx()
            onDrawBehind {
                val x = size.width * fraction()
                samples?.forEachIndexed { index, level ->
                    val at = (index + .5f) * step
                    val half = (size.height * .41f * level).coerceAtLeast(1.dp.toPx())
                    drawLine(if (at < x) played else ahead, Offset(at, center.y - half), Offset(at, center.y + half), pen, StrokeCap.Round)
                }
                drawLine(played, Offset(x, 0f), Offset(x, size.height), needle, StrokeCap.Round)
            }
        },
    )
}
