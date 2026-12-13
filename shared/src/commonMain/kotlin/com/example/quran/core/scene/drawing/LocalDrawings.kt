package com.example.quran.core.scene.drawing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.produceState
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.transfer.DownloadFailure

/**
 * The drawings of ours that are on the phone and read, none before. The app provides them at its root; a scene that draws a drawing missing here is a mistake of the caller, which shows the
 * reader's home picture instead until it is downloaded (owner, 2026-12-03).
 */
val LocalDrawings = compositionLocalOf<Map<OurDrawing, Drawing>> { emptyMap() }

/**
 * How far the call has gone, 0 to 1, while a drawn place answers it (the adhan's effect "The lights answer the call"): null on every other screen, and where the reader turned the effect off.
 * It is state that only the drawing reads, so the place of the call, which moves four times a second, redraws the picture and composes nothing.
 */
val LocalCallShare = compositionLocalOf<FloatState?> { null }

/**
 * The drawings as the app holds them: read and checked each time the set of ready packs changes, none on a platform that cannot download. Null until the first read is done, so the app
 * waits for it before a scene that stands on a drawing shows. A file that changed on the phone is removed by the store and left out, so the reader can fetch it once more; a file that breaks
 * the form stops the app with the reason, as it is ours and pinned.
 */
@Composable
fun rememberDrawings(center: DownloadCenter?, store: DownloadStore?): State<Map<OurDrawing, Drawing>?> {
    val states = center?.states?.collectAsState()
    val ready = remember(states) {
        derivedStateOf { OurDrawing.entries.filter { states?.value?.get(it.packId) == PackState.Ready }.toSet() }
    }.value
    return produceState<Map<OurDrawing, Drawing>?>(null, center, store, ready) {
        value = if (center == null || store == null) emptyMap() else ready.mapNotNull { drawing ->
            try {
                drawing to Drawing.parse(store.readVerified(drawing.pack, drawing.file).decodeToString())
            } catch (changed: DownloadFailure.ChangedAtSource) {
                // The store took it off the phone; the center follows, so the adhan's page offers the drawing to fetch again.
                center.recheck(drawing.packId)
                null
            }
        }.toMap()
    }
}
