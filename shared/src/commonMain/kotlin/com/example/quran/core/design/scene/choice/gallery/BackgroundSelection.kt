package com.example.quran.core.design.scene.choice.gallery

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.PackState
import com.example.quran.core.design.components.downloads.pack.fraction
import com.example.quran.core.language.words.LookScenesText
import com.example.quran.core.language.words.ReaderMistakesText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.scene.ReadyPlaces
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.scene.painted.readyPlaces
import com.example.quran.core.scene.web.RequestBackgrounds

class BackgroundSelection internal constructor(
    val selected: ScenePicture?,
    val ready: ReadyPlaces,
    val center: DownloadCenter?,
    val states: Map<String, PackState>,
    val expanded: MutableState<Boolean>,
    private val pending: MutableState<String?>,
    private val chooseAtOnce: Boolean,
    private val onChoose: (ScenePicture) -> Unit,
) {
    fun dismiss() {
        expanded.value = false
        pending.value = null
    }

    fun tap(picture: ScenePicture) {
        if (ready.has(picture)) {
            dismiss()
            onChoose(picture)
            return
        }
        val store = checkNotNull(center) { "Downloading $picture requires a download center" }
        val id = checkNotNull(picture.packId) { "Built-in picture $picture cannot need a download" }
        val state = states[id]
        if (chooseAtOnce && state != null && selected != picture) {
            onChoose(picture)
            // One that is already on its way stays so: this tap chooses it and does not pause it.
            if (state == PackState.NotYet || state is PackState.Paused || state is PackState.Failed) store.get(id)
            return
        }
        when (state) {
            null -> checkNotNull(store.backgrounds) { "Missing catalogue for $id" }.open(store)
            PackState.NotYet, is PackState.Paused, is PackState.Failed -> {
                pending.value = picture.name
                store.get(id)
            }
            PackState.Waiting, PackState.WaitingForWifi, is PackState.Working -> {
                if (pending.value == picture.name) pending.value = null
                store.pause(id)
            }
            PackState.Ready -> Unit // The shelf publishes the verified picture on the next composition.
        }
    }

    @Composable
    fun status(picture: ScenePicture): String? {
        if (ready.has(picture)) return null
        val id = checkNotNull(picture.packId) { "Built-in picture $picture is missing" }
        if (center == null) return LookScenesText.unavailable
        val state = states[id]
        if (state == null) {
            val catalogue = center.backgrounds ?: return LookScenesText.unavailable
            val problem by catalogue.problem.collectAsState()
            return if (problem == null) LookScenesText.loading else LookScenesText.retry
        }
        val pack = center.pack(id)
        return when (state) {
            PackState.NotYet -> formatBytes(pack.bytes)
            PackState.Waiting -> LookScenesText.queued
            PackState.WaitingForWifi -> ReaderMistakesText.waitingWifi
            is PackState.Working -> state.fraction(pack)?.let { "${(it * 100).toInt()}%" } ?: LookScenesText.preparing
            is PackState.Paused -> SharedActionsText.goOn
            is PackState.Failed -> LookScenesText.retry
            PackState.Ready -> LookScenesText.preparing
        }
    }
}

/** Only an explicit tap in this picker can select an arriving picture. A later choice or
 * dismissal cancels that intent without cancelling the download itself.
 * With [chooseAtOnce] a tap is the choice even before the picture is here, for a page the reader leaves right away (the welcome page). */
@Composable
fun rememberBackgroundSelection(
    center: DownloadCenter?, selected: ScenePicture?, chooseAtOnce: Boolean = false, onChoose: (ScenePicture) -> Unit,
): BackgroundSelection {
    val ready = readyPlaces()
    val states = center?.states?.collectAsState()?.value.orEmpty()
    val expanded = rememberSaveable { mutableStateOf(false) }
    val pending = rememberSaveable { mutableStateOf<String?>(null) }
    val selection = BackgroundSelection(selected, ready, center, states, expanded, pending, chooseAtOnce, onChoose)
    val wanted = pending.value?.let(ScenePicture::valueOf)
    if (wanted != null && ready.has(wanted)) {
        LaunchedEffect(wanted) {
            if (pending.value == wanted.name) selection.tap(wanted)
        }
    }
    return selection
}

@Composable
internal fun CatalogueNotice(selection: BackgroundSelection) {
    val center = selection.center ?: return
    RequestBackgrounds(center)
    val catalogue = center.backgrounds ?: return
    val error by catalogue.problem.collectAsState()
    if (error != null && ScenePicture.entries.any { it.place != null && it.packId !in selection.states }) {
        com.example.quran.core.design.scene.choice.Caption(checkNotNull(error))
    }
}
