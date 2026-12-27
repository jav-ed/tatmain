package com.example.quran.feature.prayer.call.voices

import androidx.compose.foundation.layout.fillMaxSize
import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.language.words.SharedStatesText
import com.example.quran.core.prayer.model.Prayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.layout.isLargeText
import androidx.compose.foundation.layout.padding
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.window.SceneView
import com.example.quran.core.prayer.adhan.isPreview
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.components.text.QuranText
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

// The list, selection and expanded player share one preview lifetime. Closing a sheet never stops a scheduled call.
@Composable
internal fun VoicesSheet(call: CallControl, sheets: SoundSheets, voices: List<AdhanVoice>?,
    visible: List<AdhanVoice>?, window: SceneView, listening: Boolean, previewSky: SkyNow) {
    val center = checkNotNull(call.downloads) { "The adhan voices need the download centre" }
    val player = checkNotNull(call.audio) { "The adhan voices need this platform's audio player" }
    // Leaving a preview stops only that preview; a newly started scheduled adhan keeps its own foreground lifetime.
    DisposableEffect(player) { onDispose { player.stopPreview() } }
    val typography = QuranTheme.typography
    val prayer = sheets.prayer
    val heard = voices?.firstOrNull { it.id == sheets.heard }
    val change = rememberSettingsChange(call) { sheets.close() }
    BoxWithConstraints {
        val safeTop = with(LocalDensity.current) { WindowInsets.safeDrawing.getTop(this).toDp() }
        val height = (maxHeight - safeTop - Spacing.s).coerceAtLeast(0.dp)
        // Cap the whole sheet. SheetSurface adds bottom navigation insets outside its content height.
        val compact = height < 420.dp || isLargeText()
        if (listening) {
            Column(Modifier.fillMaxSize()) {
                VoiceList(call, center, player, sheets, checkNotNull(visible), checkNotNull(heard), change, window, compact, previewSky)
            }
        } else SheetSurface(modifier = Modifier.heightIn(max = height), scrolls = false, avoidKeyboard = true) {
            when {
                voices == null -> {
                    LibraryHeader(sheets, canSearch = false)
                    QuranText(CallPageWords.LOADING_RECORDINGS, typography.caption)
                }
                sheets.library.selectingDefault -> DefaultVoiceChoices(call, checkNotNull(visible), sheets::close)
                sheets.choosing && heard != null -> ChoosePrayersStep(
                    call.settings, heard, voices, prayer, onBack = sheets::unchoose, onClose = sheets::close,
                    onUse = { chosen -> change { it.useVoice(heard, chosen) } },
                )
                else -> VoiceList(call, center, player, sheets, checkNotNull(visible), heard, change, window, compact, previewSky)
            }
        }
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
    window: SceneView,
    compact: Boolean,
    previewSky: SkyNow,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val states by center.states.collectAsState()
    val removing by center.removalState.collectAsState()
    val playback by player.state.collectAsState()
    val prayer = sheets.prayer
    // A call that sounds at its time is not interrupted by a hearing: the line above the list says so and offers Stop.
    val callPlaying = playback.isCall
    val library = sheets.library
    val focus = LocalFocusManager.current
    fun play(voice: AdhanVoice) {
        if (player.state.value.isCall) return
        focus.clearFocus()
        sheets.hear(voice.id)
        if (compact || prayer == Prayer.FAJR || (prayer != null && voices.size == 1)) sheets.expand(true)
        val current = playback.recordingId == voice.id
        when {
            current && playback is AdhanPlayback.Playing -> player.pause()
            current && playback is AdhanPlayback.Paused -> player.resume()
            current && playback is AdhanPlayback.Loading -> player.stop()
            else -> player.preview(voice.id)
        }
    }
    val expanded = heard != null && library.expanded && !callPlaying
    if (!expanded) {
        LibraryHeader(sheets, canSearch = prayer == null)
        Column(Modifier.weight(1f, fill = prayer == null && !compact).verticalScroll(sheets.scroll)) {
            CallStatusLine(player, withFailure = false)
            if (prayer == null && !library.searching) {
                if (library.filter == VoiceFilter.All && !compact) {
                    VoiceLandscape(window, ready = voices.any { states[it.pack.id] == PackState.Ready })
                }
                VoiceFilters(sheets)
                center.timings?.let { com.example.quran.feature.downloads.hub.TimingNotice(it) }
            }
            if (voices.isEmpty()) {
                val empty = when {
                    library.searching -> PrayerCallPageText.noMatch
                    library.filter == VoiceFilter.Saved -> PrayerCallPageText.noneSaved
                    library.filter == VoiceFilter.Offline -> PrayerCallPageText.noneOffline
                    else -> PrayerCallPageText.noneForPrayer
                }
                QuranText(empty, typography.body, Modifier.padding(vertical = Spacing.l))
            }
            if (prayer != null) {
                ChoiceRow(SharedStatesText.off, call.settings.kindOf(prayer) == CallKind.Off, { call.change { it.with(prayer, CallKind.Off) }; sheets.close() })
                HairlineDivider()
                ChoiceRow(PrayerCallPageText.quietNotice, call.settings.kindOf(prayer) == CallKind.Notice, { change { it.with(prayer, CallKind.Notice) } }) {
                    QuranText(PrayerCallPageText.quietAbout, typography.caption, color = colors.textSecondary)
                }
                HairlineDivider()
            }
            voices.forEachIndexed { index, voice ->
                val state = checkNotNull(states[voice.pack.id]) { "The download centre does not know ${voice.pack.id}; the adhan catalogue and the download packs must agree" }
                val row = voiceRowState(voice, state, voice.pack.id in removing?.ids.orEmpty(), playback, call.settings.usingVoice(voice))
                val hint = library.voiceHint(voice, call.settings)
                VoiceRow(voice, if (hint == null) row else row.copy(line = "$hint · ${row.line}"), canPlay = !callPlaying, onPlay = { play(voice) }, onGet = { sheets.openPack(voice.pack.id) }, onAction = { onWord(center, voice.pack, state) { sheets.openPack(voice.pack.id) } })
                // The player under the list has a hairline of its own, so the last row needs none: two lines stood a hand apart where the whole list fitted.
                if (index < voices.lastIndex) HairlineDivider()
            }
            val toGet = voicesToGet(voices, states, removing?.ids.orEmpty())
            if (toGet.size >= 2 && !library.searching && library.filter == VoiceFilter.All) {
                HairlineDivider()
                MissingVoicesLine(toGet, onAsk = sheets::askAll)
            }
        }
    }
    if (heard != null && !callPlaying) {
        // The Fajr filter supplies context for the note only. The picker preselects an explicit prayer.
        val previewContext = if (library.browsingFajr && heard.optionalForFajr(Prayer.FAJR)) Prayer.FAJR else prayer
        VoicePlayerBar(
            heard, previewContext, playback, player, center, call, previewSky,
            expanded = expanded, onExpand = sheets::expand,
            favourite = heard.id in call.settings.favouriteVoices,
            onFavourite = { call.change { it.toggleFavourite(heard.id) } },
            onToggle = { play(heard) },
            onSeek = { ms ->
                val now = player.state.value
                if (now.isPreview && now.recordingId == heard.id && now !is AdhanPlayback.Loading) {
                    val options = player.options.value
                    if (options.loop?.contains(ms) == false) player.configurePreview(options.copy(loop = null))
                    player.seekTo(ms)
                }
            },
            canAssign = call.settings.availablePrayers(heard).isNotEmpty(),
            onChoosePrayers = sheets::choose,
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
                val permissions = call.scheduler.permissions.value
                if (!call.settings.anyOn && !permissions.noticesAllowed && permissions.blockedCategory == null) call.scheduler.askNotices()
            } finally {
                busy.value = false
            }
            onDone()
        }
    }
}
