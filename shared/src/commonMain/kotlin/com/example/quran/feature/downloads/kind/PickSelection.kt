package com.example.quran.feature.downloads.kind

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.language.words.DownloadsPageText

/**
 * The Select mode of one list of a kind: whether it is on and which packs are ticked. It is saved with the screen, so a rotation or a kill in the background costs the reader nothing.
 * Leaving the mode forgets the ticks: a mode that came back with old ticks would ask for things the reader no longer has in mind.
 */
@Stable
internal class PickSelection(picking: Boolean = false, chosen: Set<String> = emptySet()) {
    var picking by mutableStateOf(picking)
        private set
    var chosen by mutableStateOf(chosen)
        private set

    fun start() { picking = true }

    fun stop() {
        picking = false
        chosen = emptySet()
    }

    fun toggle(id: String) { chosen = if (id in chosen) chosen - id else chosen + id }

    /** Ticks every one of [ids], or takes the tick off every one of them. The ticks of packs that are not in [ids] (filtered out of sight) stay as they are. */
    fun setAll(ids: Collection<String>, on: Boolean) { chosen = if (on) chosen + ids else chosen - ids.toSet() }

    companion object {
        val Saver = listSaver<PickSelection, Any>(
            save = { listOf(it.picking) + it.chosen },
            restore = { PickSelection(it[0] as Boolean, it.drop(1).map { id -> id as String }.toSet()) },
        )
    }
}

@Composable
internal fun rememberPickSelection(): PickSelection = rememberSaveable(saver = PickSelection.Saver) { PickSelection() }

/** A pack can be picked while nothing of it is here or on its way: not yet got, stopped half way, or failed. One that is here or running has nothing left to ask for. */
internal fun PackState.canBePicked(): Boolean = this == PackState.NotYet || this is PackState.Paused || this is PackState.Failed

/** The packs of [ofKind] that are ticked and can still be picked: a pack that started meanwhile (from the sheet of a row, from another page) is no longer asked for twice. */
internal fun PickSelection.picked(ofKind: List<DownloadPack>, states: Map<String, PackState>): List<DownloadPack> =
    ofKind.filter { it.id in chosen && states.getValue(it.id).canBePicked() }

/** What the bar says about the picked packs in total, "143 KB in total". */
internal fun List<DownloadPack>.totalWords(): String = DownloadsPageText.inTotal(formatBytes(sumOf { it.bytes }))
