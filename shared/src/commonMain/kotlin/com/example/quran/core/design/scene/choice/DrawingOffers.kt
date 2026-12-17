package com.example.quran.core.design.scene.choice

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.downloads.fraction
import com.example.quran.core.design.components.downloads.mark
import com.example.quran.core.design.components.rows.PackRow
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.download.actionWord
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.rowWords
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.scene.ReadyPlaces

/**
 * The drawn places and painted landscapes that are not on the phone yet (owner, 2026-12-03: our own drawings, served from our server; 2026-12-17: the paintings), on every page that chooses a scene (the home's and the adhan's): one row each
 * under the pictures that fetches it, with its size, and where it stands while it comes. Once a drawing is here and read ([drawn]), its place is a card among the pictures and its row is gone.
 * A device that cannot download ([center] null) says so in one line.
 */
@Composable
fun DrawingOffers(center: DownloadCenter?, ready: ReadyPlaces) {
    val missing = ScenePicture.entries.filter { it.pack != null && !ready.has(it) }
    if (missing.isEmpty()) return
    if (center == null) {
        Caption(DRAWINGS_UNAVAILABLE)
        return
    }
    val states by center.states.collectAsState()
    missing.forEach { picture ->
        val pack = picture.pack ?: error("${picture.name} is in the app itself and is never offered for download")
        val state = states.getValue(pack.id)
        fun act() = when (state) {
            PackState.NotYet, is PackState.Paused, is PackState.Failed -> center.get(pack.id)
            PackState.Waiting, PackState.WaitingForWifi, is PackState.Working -> center.pause(pack.id)
            PackState.Ready -> Unit
        }
        PackRow(
            title = picture.label,
            line = if (state == PackState.NotYet) "${picture.line} · ${formatBytes(pack.bytes)}" else pack.rowWords(state, builtIn = false),
            mark = state.mark(pack), progress = state.fraction(pack), action = state.actionWord(),
            onClick = ::act, onAction = ::act,
            modifier = Modifier.padding(horizontal = Spacing.l),
        )
    }
}

private const val DRAWINGS_UNAVAILABLE = "The drawn and painted places are downloaded from our server, which this device cannot do."
