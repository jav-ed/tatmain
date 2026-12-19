package com.example.quran.core.audio.streaming

import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.queue.ayahQueueFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import com.example.quran.core.audio.TimesSource
import com.example.quran.core.audio.engine.AudioLibrary
import com.example.quran.core.audio.timing.AyahTimes
import com.example.quran.core.audio.timing.AyahTimesParser
import com.example.quran.core.download.transfer.Retry
import com.example.quran.core.model.AyahRef

/** Installed-file queries stay local; only queue composition explicitly asks for a provider stream. */
class StreamingAudioLibrary(
    private val local: AudioLibrary,
    private val catalogue: StreamCatalogue,
    private val timings: StreamTimings,
) : AudioLibrary {
    // Mutated on the controller's thread; preparation performs only transfer and verification off that thread.
    private val prepared = linkedMapOf<String, AyahTimes>()

    override fun fileOf(reciter: Reciter, ref: AyahRef) = local.fileOf(reciter, ref)
    override fun surahFileOf(reciter: Reciter, surah: Int) = local.surahFileOf(reciter, surah)
    override fun timesOf(reciter: Reciter, surah: Int, ayahCount: Int): AyahTimes? =
        local.timesOf(reciter, surah, ayahCount) ?: prepared[timesPath(reciter, surah)]

    override fun streamOf(reciter: Reciter, ref: AyahRef): StreamSource? = catalogue.source("Audio/${reciter.folder}/${reciter.fileName(ref)}")
    override fun surahStreamOf(reciter: Reciter, surah: Int): StreamSource? = catalogue.source("Audio/${reciter.folder}/${reciter.surahFileName(surah)}")

    override fun needsPreparation(reciter: Reciter, surah: Int, ayahCount: Int): Boolean =
        !catalogue.ready || needsTimes(reciter, surah) && timesOf(reciter, surah, ayahCount) == null

    override suspend fun prepare(reciter: Reciter, surah: Int, ayahCount: Int, onRetry: (Retry) -> Unit) {
        // A widget can start before the stream index is ready. Only a wholly local queue may bypass that wait.
        if (!catalogue.ready && installed(reciter, surah, ayahCount)) return
        catalogue.awaitReady()
        if (!needsTimes(reciter, surah) || timesOf(reciter, surah, ayahCount) != null) return
        val path = timesPath(reciter, surah)
        prepared[path] = AyahTimesParser.parse(timings.read(catalogue.file(path)), ayahCount)
        // More than the Quran's 114 surahs fit, so a span can preflight all its parts without evicting its own timings.
        while (prepared.size > MAX_PREPARED) prepared.remove(prepared.keys.first())
    }

    private suspend fun installed(reciter: Reciter, surah: Int, ayahCount: Int): Boolean = withContext(Dispatchers.IO) {
        when (reciter.timesFrom(surah)) {
            TimesSource.Files -> ayahQueueFiles(surah, 1..ayahCount).all { local.fileOf(reciter, it) != null }
            TimesSource.None, TimesSource.Qud -> local.surahFileOf(reciter, surah) != null
            TimesSource.Published -> local.surahFileOf(reciter, surah) != null &&
                local.timesOf(reciter, surah, ayahCount) != null
        }
    }

    // A surah without accepted times fetches no table, because there is none we may use: it is never prepared and plays whole (Reciter.startsAtAyah). "Not downloaded" never changes that.
    // QUD's times are prepared by the library around this one (QudAudioLibrary).
    private fun needsTimes(reciter: Reciter, surah: Int): Boolean = reciter.timesFrom(surah) == TimesSource.Published

    private fun timesPath(reciter: Reciter, surah: Int) = "Audio/${reciter.timesFolder}/${reciter.timesFileName(surah)}"
    private companion object { const val MAX_PREPARED = 256 }
}
