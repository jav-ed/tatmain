package com.example.quran.feature.prayer.call.voices

import com.example.quran.core.prayer.model.PrayerNames
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.example.quran.core.design.components.controls.buttons.PlayRing
import com.example.quran.core.design.components.controls.buttons.PlayRingState
import com.example.quran.core.design.components.controls.buttons.pullRingEnd
import com.example.quran.core.design.components.downloads.pack.fraction
import com.example.quran.core.design.components.loading.MarkKind
import com.example.quran.core.design.components.downloads.pack.PackRow
import com.example.quran.core.download.actionWord
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.model.joinedWithAnd
import com.example.quran.core.download.rowWords
import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.adhanClock
import com.example.quran.core.prayer.adhan.recordingId
import com.example.quran.core.prayer.model.Prayer

/** What one row of a voice shows: its line, and at its end the play ring of a voice that is here or the word of the one thing to do with a voice that is not. */
internal data class VoiceRowState(val line: String, val ring: PlayRingState?, val word: String?, val progress: Float?)

/** The ring of a voice from what the player does: only the voice the player is about moves, the others wait. */
internal fun ringOf(voiceId: String, playback: AdhanPlayback): PlayRingState = when {
    playback.recordingId != voiceId -> PlayRingState.Ready
    playback is AdhanPlayback.Loading -> PlayRingState.Getting(null)
    playback is AdhanPlayback.Playing -> PlayRingState.Playing
    playback is AdhanPlayback.Paused -> PlayRingState.Paused
    playback is AdhanPlayback.Failed -> PlayRingState.Problem
    else -> PlayRingState.Ready
}

/**
 * The row of a voice. One that is here says how long it is, and where it is in use; one that is not says how long and how big it is, or where its download stands, in the words every list of downloads
 * uses. A voice whose removal was asked for is offered again, as the lists of downloads do.
 */
internal fun voiceRowState(voice: AdhanVoice, state: PackState, removing: Boolean, playback: AdhanPlayback, usedFor: List<Prayer>): VoiceRowState {
    val length = adhanClock(voice.lengthMs)
    if (state == PackState.Ready && !removing) {
        val names = usedFor.map { PrayerNames.title(it) }
        return VoiceRowState(if (names.isEmpty()) length else PrayerCallPageText.inUseFor(length, names.joinedWithAnd()), ringOf(voice.id, playback), null, null)
    }
    val offered = if (state == PackState.Ready) PackState.NotYet else state
    val line = if (offered == PackState.NotYet) "$length · ${formatBytes(voice.pack.bytes)}" else "$length · ${voice.pack.rowWords(offered, builtIn = false)}"
    return VoiceRowState(line, null, offered.actionWord(), offered.fraction(voice.pack))
}

/** The voices the reader can still get: not here, paused or failed on the way, or being removed. Those on their way are left out, they come by themselves. */
internal fun voicesToGet(voices: List<AdhanVoice>, states: Map<String, PackState>, removing: Set<String>): List<AdhanVoice> = voices.filter { voice ->
    when (val state = checkNotNull(states[voice.pack.id]) { "The download centre does not know ${voice.pack.id}; the adhan catalogue and the download packs must agree" }) {
        PackState.NotYet, is PackState.Paused, is PackState.Failed -> true
        PackState.Ready -> voice.pack.id in removing
        PackState.Waiting, PackState.WaitingForWifi, is PackState.Working -> false
    }
}

/** What a press on the ring does, in the words a screen reader says. The row and the player of a voice have the same ring, so they say the same thing. */
internal fun ringWords(voice: AdhanVoice, ring: PlayRingState): String = when (ring) {
    PlayRingState.Ready, PlayRingState.Paused -> PrayerCallPageText.play(voice.name)
    PlayRingState.Playing -> PrayerCallPageText.pause(voice.name)
    is PlayRingState.Getting -> PrayerCallPageText.stop(voice.name)
    PlayRingState.Problem -> PrayerCallPageText.tryVoice(voice.name)
}

/**
 * One voice in the list. A tap anywhere on a row that is here plays it, or pauses it when it plays; the row of a voice that is not here asks, in the sheet of its download, whether to get it. A screen
 * reader says what a press does, and then the row's line (how long the voice is, where it is in use, where its download stands) as the state of the row.
 */
@Composable
internal fun VoiceRow(voice: AdhanVoice, row: VoiceRowState, canPlay: Boolean, onPlay: () -> Unit, onGet: () -> Unit, onAction: () -> Unit) {
    if (!canPlay && row.ring != null) {
        Column(Modifier.padding(vertical = Spacing.m)) {
            QuranText(voice.name, QuranTheme.typography.body)
            QuranText(PrayerCallPageText.afterCall, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
        }
        return
    }
    val ring = row.ring
    val description = if (ring == null) PrayerCallPageText.get(voice.name) else ringWords(voice, ring)
    PackRow(
        title = voice.name,
        line = row.line,
        mark = MarkKind.Offer,
        modifier = Modifier.semantics {
            contentDescription = description
            stateDescription = row.line
        },
        progress = row.progress,
        action = row.word,
        onAction = onAction,
        onClick = if (ring == null) onGet else onPlay,
        end = ring?.let { { PlayRing(it, Modifier.pullRingEnd()) } },
    )
}
