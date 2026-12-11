package com.example.quran.core.audio.engine

import com.example.quran.core.audio.timing.AyahTimes
import com.example.quran.core.audio.timing.AyahTimesParser
import com.example.quran.core.audio.Reciter
import com.example.quran.core.download.transfer.Retry
import com.example.quran.core.model.AyahRef
import okio.FileSystem
import okio.Path.Companion.toPath

/** Where the audio files of this device are. */
interface AudioLibrary {
    /** Local libraries require no preparation; provider-backed ones verify small timing responses before queue composition. */
    fun needsPreparation(reciter: Reciter, surah: Int, ayahCount: Int): Boolean = false
    /** [onRetry] is told, off the player's thread, each time a server that did not answer is asked again. */
    suspend fun prepare(reciter: Reciter, surah: Int, ayahCount: Int, onRetry: (Retry) -> Unit) = Unit

    /** Explicit optional streaming capability; these methods never change whether an original is installed. */
    fun streamOf(reciter: Reciter, ref: AyahRef): com.example.quran.core.audio.streaming.StreamSource? = null
    fun surahStreamOf(reciter: Reciter, surah: Int): com.example.quran.core.audio.streaming.StreamSource? = null

    /** The absolute path of the file for [ref] in [reciter]'s voice, or null when this device does not have it. */
    fun fileOf(reciter: Reciter, ref: AyahRef): String?

    /** The absolute path of the file of the whole [surah] in [reciter]'s voice, or null when this device does not have it. */
    fun surahFileOf(reciter: Reciter, surah: Int): String?

    /**
     * The source start and end of each of the [ayahCount] ayat of [surah], or null when this device does not have the times.
     * Times that are there but cannot be read are a [BadTimesFile].
     */
    fun timesOf(reciter: Reciter, surah: Int, ayahCount: Int): AyahTimes?
}

/**
 * The library kept in a folder: one subfolder per reciter ([Reciter.folder]), one mp3 per ayah or per surah inside it,
 * and for a recitation per surah a second subfolder with the ayah times ([Reciter.timesFolder]). On Android that is the
 * app's own folder on shared storage, which `adb push` can fill and a later download can fill the same way.
 */
class FolderAudioLibrary(private val root: String) : AudioLibrary {
    override fun fileOf(reciter: Reciter, ref: AyahRef): String? = existing(reciter.folder, reciter.fileName(ref))

    override fun surahFileOf(reciter: Reciter, surah: Int): String? = existing(reciter.folder, reciter.surahFileName(surah))

    override fun timesOf(reciter: Reciter, surah: Int, ayahCount: Int): AyahTimes? {
        val path = existing(reciter.timesFolder, reciter.timesFileName(surah)) ?: return null
        return AyahTimesParser.parse(FileSystem.SYSTEM.read(path.toPath()) { readUtf8() }, ayahCount)
    }

    private fun existing(folder: String, name: String): String? {
        val file = root.toPath().resolve(folder).resolve(name)
        return file.toString().takeIf { FileSystem.SYSTEM.exists(file) }
    }
}
