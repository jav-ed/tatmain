package com.example.quran.core.audio.faces

import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.install.moveOnDisk
import com.example.quran.core.download.install.readUnlessLost
import com.example.quran.core.download.model.PackFile
import okio.FileSystem
import okio.Path

/**
 * The list of faces on the phone, beside the faces in the downloads folder. [CURRENT] is the list the app shows and the center knows; a newer list from the server
 * waits as [NEXT] until the next start, because the download center cannot swap a pack it already holds. [applyNext] then removes the faces the new list no
 * longer names, which is how a take-down reaches a phone. [REMOVED] remembers that the reader removed the faces in Downloads, so the app does not fetch them again by itself.
 */
class ReciterFaceFiles(private val store: DownloadStore, private val files: FileSystem = FileSystem.SYSTEM) {
    private val current: Path = store.root / ReciterFaces.FOLDER / CURRENT
    private val next: Path = store.root / ReciterFaces.FOLDER / NEXT
    private val removed: Path = store.root / ReciterFaces.FOLDER / REMOVED

    /** Where a list from the server is written while it arrives; it is checked before it becomes [NEXT] or [CURRENT]. */
    val arriving: Path = store.root / ReciterFaces.FOLDER / ARRIVING

    /** The list the app shows, or null before the first one arrived. A saved list that cannot be read is broken data, so this stops. */
    fun current(): ReciterFaces.FaceList? = currentText()?.let(ReciterFaces::parse)

    fun currentText(): String? = files.readUnlessLost(current)

    /** Takes the list that just arrived: as [CURRENT] when there was none (nothing is installed yet), else as [NEXT] for the next start. */
    fun keepArrived(firstList: Boolean) {
        ReciterFaces.parse(read(arriving))
        files.moveOnDisk(arriving, if (firstList) current else next)
    }

    /** At the start, before the center is built: a waiting list becomes the current one, and the faces it no longer names leave the phone. */
    suspend fun applyNext() {
        val newer = ReciterFaces.parse(files.readUnlessLost(next) ?: return)
        val kept = newer.faces.map { it.file }.toSet()
        current()?.faces?.filter { it.file !in kept }?.forEach { gone ->
            // Through the store, so its receipts know the file is gone and the pack is no longer ready.
            store.invalidate(PackFile("${ReciterFaces.ORIGIN}/${gone.file}", ReciterFaces.pathOf(gone.file), gone.sha256, gone.bytes))
        }
        files.atomicMove(next, current)
    }

    fun removedByReader(): Boolean = files.exists(removed)

    fun setRemovedByReader(value: Boolean) {
        if (value) {
            files.createDirectories(checkNotNull(removed.parent) { "The faces folder has no parent: $removed" })
            files.write(removed) { writeUtf8("The reader removed the faces in Downloads; the app does not fetch them again by itself.\n") }
        } else {
            files.delete(removed, mustExist = false)
        }
    }

    private fun read(path: Path): String = files.read(path) { readUtf8() }

    private companion object {
        const val CURRENT = "manifest.json"
        const val NEXT = "manifest.next.json"
        const val ARRIVING = "manifest.arriving.json"
        const val REMOVED = "removed_by_reader"
    }
}
