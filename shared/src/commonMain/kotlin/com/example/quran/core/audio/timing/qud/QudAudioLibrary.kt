package com.example.quran.core.audio.timing.qud

import com.example.quran.core.audio.AudioShape
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.TimesSource
import com.example.quran.core.audio.engine.AudioLibrary
import com.example.quran.core.audio.timing.AyahTimes
import com.example.quran.core.audio.timing.BadTimesFile
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.transfer.Retry
import kotlin.concurrent.Volatile

/** Any library, with QUD's times for the surahs that take them ([Reciter.timesFrom]). Every other surah is answered by [base] as before: a surah has one source of times, never two. */
class QudAudioLibrary(private val base: AudioLibrary, private val times: QudTimesStore) : AudioLibrary by base {
    // QUD's file of a voice that was refused (a newer release that no longer fits, a file that is not QUD's), by recitation, with the reason. Its surahs then play whole and the
    // player says why (owner, 2026-12-03: show the error and still let it be heard). Kept for this run of the app; the next start asks again.
    // Written off the player's thread (prepare) and read on it (timesOf): a whole new map each time, behind a volatile reference.
    @Volatile private var refused: Map<String, String> = emptyMap()

    override fun needsPreparation(reciter: Reciter, surah: Int, ayahCount: Int): Boolean =
        base.needsPreparation(reciter, surah, ayahCount) || voiceOf(reciter, surah)?.let { it.recitation !in refused && times.prepared(it) == null } == true

    override suspend fun prepare(reciter: Reciter, surah: Int, ayahCount: Int, onRetry: (Retry) -> Unit) {
        base.prepare(reciter, surah, ayahCount, onRetry)
        val voice = voiceOf(reciter, surah) ?: return
        try {
            times.prepare(voice, onRetry)
        } catch (changed: DownloadFailure.ChangedAtSource) {
            refused = refused + (voice.recitation to changed.message.orEmpty())
        }
    }

    override fun timesOf(reciter: Reciter, surah: Int, ayahCount: Int): AyahTimes? {
        val voice = voiceOf(reciter, surah) ?: return base.timesOf(reciter, surah, ayahCount)
        refused[voice.recitation]?.let { throw BadTimesFile(it) }
        return times.prepared(voice)?.timesOf(surah, ayahCount)
    }

    private fun voiceOf(reciter: Reciter, surah: Int): QudVoice? =
        if (reciter.timesFrom(surah) == TimesSource.Qud) (reciter.shape as AudioShape.PerSurah).qud else null
}
