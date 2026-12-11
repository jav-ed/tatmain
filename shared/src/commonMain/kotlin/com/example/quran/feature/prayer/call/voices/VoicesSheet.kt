package com.example.quran.feature.prayer.call.voices

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.components.pages.SheetSurface
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.core.prayer.adhan.AdhanPlayer
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.isCall
import com.example.quran.core.prayer.adhan.recordingId
import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.feature.prayer.call.CallControl
import com.example.quran.feature.prayer.call.CallPageWords
import kotlinx.coroutines.launch

// About two thirds of a tall phone: the list scrolls in what the header and the player leave.
private val SHEET_HEIGHT = 640.dp

/**
 * The adhan voices, to hear and to choose in two steps that never mix. The list is for hearing: every voice with how long it is, a ring that plays it (or the word Get for one that is not on the phone,
 * and one question for all of them when several are missing), and the player pinned under it for the voice in hand. Choosing is the second step ([ChoosePrayersStep]) or, with a prayer in front of the
 * reader (the door of the prayer times page), one press for that prayer. Hearing never changes a prayer. [prayer] null is the sheet without a prayer in front of it.
 */
@Composable
internal fun VoicesSheet(call: CallControl, sheets: SoundSheets, voices: List<AdhanVoice>?) {
    val center = checkNotNull(call.downloads) { "The adhan voices need the download centre" }
    val player = checkNotNull(call.audio) { "The adhan voices need this platform's audio player" }
    // Leaving a preview stops only that preview; a newly started scheduled adhan keeps its own foreground lifetime.
    DisposableEffect(player) { onDispose { player.stopPreview() } }
    val typography = QuranTheme.typography
    val prayer = sheets.prayer
    val heard = voices?.firstOrNull { it.id == sheets.heard }
    val change = rememberSettingsChange(call) { sheets.close() }
    SheetSurface(maxHeight = SHEET_HEIGHT, scrolls = false) {
        when {
            voices == null -> {
                Header(onClose = sheets::close)
                QuranText(CallPageWords.LOADING_RECORDINGS, typography.caption)
            }
            sheets.choosing && heard != null -> ChoosePrayersStep(
                call.settings, heard, voices, prayer, onBack = sheets::unchoose, onClose = sheets::close,
                onUse = { chosen -> change { it.useVoice(heard, chosen) } },
            )
            else -> VoiceList(call, center, player, sheets, voices, heard, change)
        }
    }
}

@Composable
private fun Header(onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        QuranText(CallPageWords.VOICES_TITLE, QuranTheme.typography.title, modifier = Modifier.weight(1f))
        IconSymbolButton(LucideIcons.X, "Close the adhan voices", onClose)
    }
}

@Composable
private fun ColumnScope.VoiceList(
    call: CallControl,
    center: DownloadCenter,
    player: AdhanPlayer,
    sheets: SoundSheets,
    voices: List<AdhanVoice>,
    heard: AdhanVoice?,
    change: ((CallSettings) -> CallSettings) -> Unit,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val states by center.states.collectAsState()
    val removing by center.removalState.collectAsState()
    val playback by player.state.collectAsState()
    val progress by player.progress.collectAsState()
    val prayer = sheets.prayer
    // A call that sounds at its time is not interrupted by a hearing: the line above the list says so and offers Stop.
    val callPlaying = playback.isCall
    val here = heard != null && playback.recordingId == heard.id
    fun play(voice: AdhanVoice) {
        if (callPlaying) return
        sheets.hear(voice.id)
        val current = playback.recordingId == voice.id
        when {
            current && playback is AdhanPlayback.Playing -> player.pause()
            current && playback is AdhanPlayback.Paused -> player.resume()
            current && playback is AdhanPlayback.Loading -> player.stop()
            else -> player.preview(voice.id)
        }
    }
    Header(onClose = sheets::close)
    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
        CallStatusLine(player, withFailure = false)
        // With a prayer in front of the reader its two answers that need no voice come first, as at the door they were first: what the prayer does is seen at once, and it is one press either way.
        if (prayer != null) {
            QuranText(CallPageWords.soundTitle(prayer), typography.caption, color = colors.textSecondary)
            ChoiceRow("Off", call.settings.kindOf(prayer) == CallKind.Off, { call.change { it.with(prayer, CallKind.Off) }; sheets.close() })
            HairlineDivider()
            ChoiceRow("Quiet notice", call.settings.kindOf(prayer) == CallKind.Notice, { change { it.with(prayer, CallKind.Notice) } }) {
                QuranText("A notice without the adhan recording", typography.caption, color = colors.textSecondary)
            }
            HairlineDivider()
        }
        val toGet = voicesToGet(voices, states, removing?.ids.orEmpty())
        if (toGet.size >= 2) {
            MissingVoicesLine(toGet, onAsk = sheets::askAll)
            HairlineDivider()
        }
        voices.forEachIndexed { index, voice ->
            val state = checkNotNull(states[voice.pack.id]) { "The download centre does not know ${voice.pack.id}; the adhan catalogue and the download packs must agree" }
            val row = voiceRowState(voice, state, voice.pack.id in removing?.ids.orEmpty(), playback, call.settings.usingVoice(voice))
            VoiceRow(voice, row, onPlay = { play(voice) }, onGet = { sheets.openPack(voice.pack.id) }, onAction = { onWord(center, voice.pack, state) { sheets.openPack(voice.pack.id) } })
            // The player under the list has a hairline of its own, so the last row needs none: two lines stood a hand apart where the whole list fitted.
            if (index < voices.lastIndex) HairlineDivider()
        }
    }
    if (heard != null) {
        val use = barUse(heard, prayer, call.settings)
        VoicePlayerBar(
            heard, prayer, use, playback, progress,
            onToggle = { play(heard) },
            // A track that is touched before the voice plays starts it, from its beginning: a press is always answered.
            onSeek = { ms -> if (here && (playback is AdhanPlayback.Playing || playback is AdhanPlayback.Paused)) player.seekTo(ms) else play(heard) },
            onUse = {
                check(use is BarUse.Offer) { "Only a voice that fits the prayer in front of the reader is used in one press, the bar offers $use" }
                change { it.useVoice(heard, listOf(use.prayer)) }
            },
            onOtherPrayers = sheets::choose,
        )
    }
}

// The word at the end of a row of a voice that is not here: the ask is the sheet of its download, the rest happens at once, as in the lists of downloads.
private fun onWord(center: DownloadCenter, pack: DownloadPack, state: PackState, ask: () -> Unit) {
    when (state) {
        PackState.NotYet, PackState.Ready -> ask()
        PackState.Waiting, PackState.WaitingForWifi, is PackState.Working -> center.pause(pack.id)
        is PackState.Paused, is PackState.Failed -> center.get(pack.id)
    }
}

/**
 * Makes a change of the call settings and, when it turns a prayer on while the phone shows no notices, asks for them at that moment, in the phone's own question and with this sheet still open, as the
 * switch of the call page does. The sheet closes after it. A second press while the first is working does nothing.
 */
@Composable
internal fun rememberSettingsChange(call: CallControl, onDone: () -> Unit): ((CallSettings) -> CallSettings) -> Unit {
    val scope = rememberCoroutineScope()
    val busy = remember { mutableStateOf(false) }
    return { change ->
        if (!busy.value) scope.launch {
            busy.value = true
            try {
                call.change(change)
                if (!call.scheduler.permissions.value.noticesAllowed) call.scheduler.askNotices()
            } finally {
                busy.value = false
            }
            onDone()
        }
    }
}
