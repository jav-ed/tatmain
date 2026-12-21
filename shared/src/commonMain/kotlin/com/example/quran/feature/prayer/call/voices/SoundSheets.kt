package com.example.quran.feature.prayer.call.voices

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.window.SceneView
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.downloads.pack.PackSheetLayer
import com.example.quran.core.design.components.downloads.pick.PickSheetLayer
import com.example.quran.core.design.components.downloads.isOffline
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.AdhanVoices
import com.example.quran.core.prayer.adhan.isCall
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.feature.prayer.call.CallControl

/** What of the sound sheets is open and where the reader is in it. Plain values, so it survives a turn of the phone. */
internal data class SheetState(
    val open: Boolean = false,
    val prayer: Prayer? = null,
    /** The voice whose download sheet is open. */
    val pack: String? = null,
    /** The voice in hand: the one in the player at the foot of the list. */
    val heard: String? = null,
    /** The second step is open: for which prayers the voice in hand is used. */
    val choosing: Boolean = false,
    /** The ask for all the voices that are missing is open. */
    val asking: Boolean = false,
    val expanded: Boolean = false,
    val filter: VoiceFilter = VoiceFilter.All,
    val query: String = "",
    val searching: Boolean = false,
    val selectingDefault: Boolean = false,
) {
    companion object {
        val Saver = listSaver<SheetState, Any?>(
            save = { listOf(it.open, it.prayer?.name, it.pack, it.heard, it.choosing, it.asking, it.expanded, it.filter.name, it.query, it.searching, it.selectingDefault) },
            restore = { SheetState(it[0] as Boolean, (it[1] as String?)?.let(Prayer::valueOf), it[2] as String?, it[3] as String?, it[4] as Boolean, it[5] as Boolean,
                it[6] as Boolean, VoiceFilter.valueOf(it[7] as String), it[8] as String, it[9] as Boolean, it[10] as Boolean) },
        )
    }
}

/**
 * Which of the sound sheets of a page is open: the adhan voices (with a prayer in front of the reader, or without one where [prayer] is null) and, in place of them for a while, the sheet of one voice's
 * download (behind its Get) or the ask for all the voices that are missing. Each of those takes the place of the voices and gives it back when it closes, with the voice in hand still in hand. What is
 * open survives a turn of the phone.
 */
class SoundSheets internal constructor(private val state: MutableState<SheetState>, internal val scroll: ScrollState) {
    internal val library get() = state.value
    internal fun expand(expanded: Boolean) { state.value = state.value.copy(expanded = expanded) }
    internal fun filter(filter: VoiceFilter) { state.value = state.value.copy(filter = filter) }
    internal fun search(query: String, searching: Boolean = true) {
        state.value = state.value.copy(query = query, searching = searching, filter = VoiceFilter.All)
    }
    val open: Boolean get() = state.value.open
    val prayer: Prayer? get() = state.value.prayer
    val pack: String? get() = state.value.pack
    internal val heard: String? get() = state.value.heard
    internal val choosing: Boolean get() = state.value.choosing
    internal val asking: Boolean get() = state.value.asking

    /** Opens the voices with [prayer] in front of the reader, or without one. A voice is in hand only once the reader presses one. */
    fun show(prayer: Prayer?) { state.value = SheetState(open = true, prayer = prayer) }

    /** Enter the same listening session straight from Sound. A missing file still needs explicit confirmation. */
    internal fun listen(voice: AdhanVoice, call: CallControl) {
        val audio = checkNotNull(call.audio)
        val center = checkNotNull(call.downloads)
        if (audio.state.value.isCall || voice.pack.id in center.removalState.value?.ids.orEmpty()) return
        if (center.stateOf(voice.pack.id) == com.example.quran.core.download.model.PackState.Ready) {
            state.value = SheetState(open = true, heard = voice.id, expanded = true)
            audio.preview(voice.id)
        } else state.value = SheetState(pack = voice.pack.id, expanded = true)
    }

    fun chooseDefault() { state.value = SheetState(open = true, selectingDefault = true) }

    internal fun close() { state.value = state.value.copy(open = false, heard = null, choosing = false) }
    internal fun hear(voiceId: String) { state.value = state.value.copy(heard = voiceId) }
    internal fun choose() { state.value = state.value.copy(choosing = true) }
    internal fun unchoose() { state.value = state.value.copy(choosing = false) }
    internal fun openPack(id: String) { state.value = state.value.copy(open = false, pack = id) }
    internal fun closePack() {
        // Only Sound can open a download straight into full screen. Cancelling returns to Sound.
        val now = state.value
        state.value = if (now.expanded && now.heard == null) SheetState() else now.copy(pack = null, open = true)
    }
    internal fun askAll() { state.value = state.value.copy(open = false, asking = true) }
    internal fun stopAsking() { state.value = state.value.copy(asking = false, open = true) }

    /** The system Back: out of an ask or a download into the voices, out of the second step into the list, and out of the list. */
    internal fun back() {
        val now = state.value
        when {
            now.pack != null -> closePack()
            now.asking -> stopAsking()
            now.choosing -> unchoose()
            now.expanded -> expand(false)
            now.searching -> search("", false)
            else -> close()
        }
    }
}

@Composable
fun rememberSoundSheets(): SoundSheets {
    val state = rememberSaveable(stateSaver = SheetState.Saver) { mutableStateOf(SheetState()) }
    // A pack or assignment temporarily replaces the list. Keep the viewport with its owner.
    val scroll = androidx.compose.runtime.key(state.value.filter, state.value.query) { rememberScrollState() }
    return remember(state, scroll) { SoundSheets(state, scroll) }
}

/** Draws the sheets over the page that holds [sheets], for a call control that has the downloads and the phone's player (the voices need both). */
@Composable
fun BoxScope.SoundSheetLayers(call: CallControl, sheets: SoundSheets, window: SceneView, previewSky: SkyNow = window.sky) {
    val center = checkNotNull(call.downloads) { "The sound sheets need the download centre" }
    val voices by produceState<List<AdhanVoice>?>(null) { value = AdhanVoices.load() }
    val states by center.states.collectAsState()
    val removing by center.removalState.collectAsState()
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = sheets.open || sheets.pack != null || sheets.asking, onBackCompleted = sheets::back)
    // Reset only for an intentional search or filter change. Pack details leave this effect mounted.
    val browsing = sheets.open || sheets.asking || sheets.pack != null
    LaunchedEffect(browsing) { if (!browsing) sheets.scroll.scrollTo(0) }
    val visible = voices?.let { sheets.library.visibleVoices(it, call.settings, states, removing?.ids.orEmpty()) }
    val player = checkNotNull(call.audio) { "The sound sheets need this platform's audio player" }
    val playback by player.state.collectAsState()
    val listening = sheets.library.expanded && !sheets.choosing && !playback.isCall && sheets.heard != null && voices != null
    // Keep one host alive across both sizes. Removing the host would stop the preview.
    SheetHost(sheets.open, onDismiss = { if (listening) sheets.expand(false) else sheets.close() }, showGrip = !listening) {
        VoicesSheet(call, sheets, voices, visible, window, listening, previewSky)
    }
    // A voice that has just come is heard next: back in the list with it in hand and playing, where the bar under it offers its prayers. A call that sounds at its time is not interrupted.
    PackSheetLayer(
        center, sheets.pack, onClose = sheets::closePack,
        onUse = { pack ->
            val voice = checkNotNull(voices?.firstOrNull { it.pack.id == pack.id }) { "No adhan voice has the pack ${pack.id}; the adhan catalogue and the download packs must agree" }
            sheets.hear(voice.id)
            if (!player.state.value.isCall) player.preview(voice.id)
        },
        useWords = "Hear it",
    )
    // The ask for the voices that are missing is the one every list of downloads shows: the count, the size, where they come from and under which terms, before anything starts.
    val missing = visible?.let { voicesToGet(it, states, removing?.ids.orEmpty()) }.orEmpty().map { it.pack }
    LaunchedEffect(sheets.asking, voices != null, missing.isEmpty()) {
        if (voices != null && sheets.asking && missing.isEmpty()) sheets.stopAsking()
    }
    PickSheetLayer(
        sheets.asking && missing.isNotEmpty(), missing, center.isOffline(), onClose = sheets::stopAsking,
        onGet = { center.getAll(missing.map { it.id }); sheets.stopAsking() },
        heading = { "${it.size} voices" },
        getWords = { "Get ${it.size}" },
    )
}
