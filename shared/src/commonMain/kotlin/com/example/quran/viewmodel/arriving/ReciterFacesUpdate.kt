package com.example.quran.viewmodel.arriving

import com.example.quran.core.audio.faces.ReciterFaceFiles
import com.example.quran.core.audio.faces.ReciterFaces
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.FileFetcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import okio.FileSystem

/**
 * The faces of the reciters arrive by themselves, once (owner, 2026-12-02: small, so they are fetched in the background; the reader still sees them in Downloads and
 * can fetch or remove them there). At each start the list is asked from our server: the first list joins the center at once and the faces are fetched; a newer
 * one waits for the next start ([ReciterFaceFiles.applyNext]). A reader who removed the faces is not overruled: they come back only when the reader asks for them.
 * [onFirstList] tells the app that faces are known now, so the reciter lists can show them without a restart.
 */
internal class ReciterFacesUpdate(
    private val files: ReciterFaceFiles,
    private val fetcher: FileFetcher,
    private val center: DownloadCenter,
    private val scope: CoroutineScope,
    private val onFirstList: () -> Unit,
) {
    fun start() {
        scope.launch {
            val known = center.packs.any { it.id == ReciterFaces.PACK_ID }
            if (known) {
                watchRemoval()
                fetchIfWanted()
            }
            val arrived = fetchList() ?: return@launch
            if (arrived == files.currentText()) {
                FileSystem.SYSTEM.delete(files.arriving, mustExist = false)
                return@launch
            }
            files.keepArrived(firstList = !known)
            if (known) return@launch
            center.add(listOf(ReciterFaces.pack(checkNotNull(files.current()) { "The first list of faces was kept but cannot be read back" })))
            onFirstList()
            watchRemoval()
            fetchIfWanted()
        }
    }

    private fun fetchIfWanted() {
        if (!files.removedByReader() && center.stateOf(ReciterFaces.PACK_ID) != PackState.Ready) center.get(ReciterFaces.PACK_ID)
    }

    /** Ready, then not there any more, is the reader's removal (a failed try is Failed, not NotYet); asking for them again lifts it. */
    private fun watchRemoval() {
        scope.launch {
            var before: PackState? = null
            center.states.map { it.getValue(ReciterFaces.PACK_ID) }.distinctUntilChanged().collect { state ->
                if (before == PackState.Ready && state == PackState.NotYet) files.setRemovedByReader(true)
                if (state == PackState.Waiting || state == PackState.WaitingForWifi) files.setRemovedByReader(false)
                before = state
            }
        }
    }

    /**
     * The list as the server has it now, or null when it cannot be reached. No connection is an ordinary moment, not broken data: the faces on the phone stay, and the next
     * start asks again. A list that arrives and cannot be read is broken data, so [ReciterFaceFiles.keepArrived] stops on it.
     */
    private suspend fun fetchList(): String? {
        FileSystem.SYSTEM.createDirectories(checkNotNull(files.arriving.parent) { "No folder for the list of faces" })
        FileSystem.SYSTEM.delete(files.arriving, mustExist = false)
        return try {
            fetcher.fetch(FetchRequest(ReciterFaces.LIST_URL, files.arriving, ReciterFaces.LIST_SIZE_GUESS, sizeIsHint = true))
            FileSystem.SYSTEM.read(files.arriving) { readUtf8() }
        } catch (failure: DownloadFailure) {
            println("The list of faces could not be fetched, the next start asks again: ${failure.message}")
            null
        }
    }
}
