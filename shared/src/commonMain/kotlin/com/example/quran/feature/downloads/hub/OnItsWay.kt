package com.example.quran.feature.downloads.hub

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.downloads.pack.fraction
import com.example.quran.core.design.components.downloads.pack.mark
import com.example.quran.core.design.components.downloads.pack.PackRow
import com.example.quran.core.download.actionWord
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.rowWords
import com.example.quran.core.language.words.DownloadsPageText

/** What is running, waiting, paused or failed, with the one word that acts at the end of each row. It shows only when there is something. */
@Composable
internal fun OnItsWay(center: DownloadCenter, active: List<DownloadPack>, states: Map<String, PackState>, onOpen: (String) -> Unit) {
    Column {
        SectionLabel(DownloadsPageText.coming)
        active.forEach { pack ->
            ActivePackRow(center, pack, states.getValue(pack.id), onOpen)
            HairlineDivider()
        }
    }
}

// Read progress inside the row so the other requests stay still.
@Composable
private fun ActivePackRow(center: DownloadCenter, pack: DownloadPack, state: PackState, onOpen: (String) -> Unit) {
    PackRow(
        title = pack.title,
        line = pack.rowWords(state, builtIn = false),
        mark = state.mark(pack),
        progress = state.fraction(pack),
        action = state.actionWord(),
        onAction = { onRowAction(center, pack, state) { onOpen(pack.id) } },
        onClick = { onOpen(pack.id) },
    )
}
