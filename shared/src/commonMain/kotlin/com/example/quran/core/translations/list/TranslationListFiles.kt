package com.example.quran.core.translations.list

import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.install.readUnlessLost
import com.example.quran.core.download.install.writeAtomically
import okio.FileSystem
import okio.Path

/**
 * The newer list of translations that came from our address, kept beside the downloads. The app ships one of its own ([TranslationList]), and the one with the higher release is used. A list that
 * arrives waits for the next start, because the center of the downloads cannot swap a pack it holds.
 */
class TranslationListFiles(private val store: DownloadStore, private val files: FileSystem = FileSystem.SYSTEM) {
    private val folder: Path = store.root / DownloadStore.DOWNLOADS_DIR / "lists"
    private val kept = folder / "translations_v$FORMAT.txt"
    private val lastLook = folder / "translations_v$FORMAT.day"

    /** Where a list is written while it arrives. */
    val arriving: Path = folder / "translations_v$FORMAT.arriving"

    /** The newer of the [shipped] list and the kept one. After an update of the app the shipped one may be newer again; then the kept one has done its work. */
    fun newest(shipped: String): TranslationList {
        val own = TranslationList.parse(shipped)
        val other = TranslationList.parse(files.readUnlessLost(kept, lines = true) ?: return own)
        if (other.release > own.release && other.holdsAllOf(own)) return other
        files.delete(kept)
        return own
    }

    /** Takes the list that has just arrived, if it is newer than [current]. One that cannot be read, or that lacks a translation, is thrown away and named: it must not stop the app at its next start. */
    fun keepArrived(current: TranslationList) {
        val text = read(arriving)
        val problem = try {
            val arrived = TranslationList.parse(text)
            when {
                arrived.release <= current.release -> null
                !arrived.holdsAllOf(current) -> "it lacks translations the app knows"
                else -> { files.writeAtomically(kept, text); null }
            }
        } catch (broken: IllegalArgumentException) {
            broken.message
        } catch (broken: IllegalStateException) {
            broken.message
        }
        files.delete(arriving)
        if (problem != null) println("The new list of translations was not taken: $problem")
    }

    /** The day of the last answered look at our address, or null before the first. */
    fun lookedOn(): Long? = files.readUnlessLost(lastLook, lines = true)?.trim()?.toLong()

    fun setLookedOn(day: Long) = files.writeAtomically(lastLook, "$day\n")

    // A phone can hold every translation the app ever listed, so a list may change what is current but never forget a text.
    private fun TranslationList.holdsAllOf(other: TranslationList): Boolean = packs.map { it.id }.containsAll(other.packs.map { it.id })

    private fun read(path: Path): String = files.read(path) { readUtf8() }

    companion object {
        /** The shape of the lines. A new shape gets a new number and a new address, so an app never meets a list it cannot read.
         * 2 since 0.17.0: it offers texts of QuranEnc for download, which an app before that takes for a file of Tanzil. */
        private const val FORMAT = 2
        const val URL = "https://assets.tatmain.javedab.com/translations/v$FORMAT/list.txt"
        const val SIZE_GUESS = 30_000L
    }
}
