package com.example.quran.core.audio.timing.qud

import com.example.quran.core.audio.AudioShape
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.TimesSource
import com.example.quran.core.audio.timing.BadTimesFile
import com.example.quran.core.download.kinds.RecitationPacks
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.policy.DownloadPolicy
import com.example.quran.core.download.policy.PolicyFileFetcher
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.FileFetcher
import com.example.quran.core.download.transfer.Retry
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okio.FileSystem
import okio.GzipSource
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.buffer
import okio.openZip
import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * QUD's times on this phone: one zip (about 0.7 MB) for each voice, as QUD publishes it, fetched from QUD's own release when the first surah of the voice is played or downloaded and kept from then on,
 * so a downloaded surah is followed offline. It is no pack of the download pages: it is a part of the voice, with no export. The file has no pinned size or hash, because it is QUD's and may change
 * with a release; the parse of what arrived is its check, and nothing is kept that does not pass it. [root] is the folder of the app's own files.
 */
class QudTimesStore(root: String, private val fetcher: FileFetcher, private val files: FileSystem = FileSystem.SYSTEM, private val waits: List<Duration> = listOf(1.seconds, 3.seconds)) {
    private val folder = root.toPath() / "RecitationTimes" / "Qud"
    private val lock = Mutex()
    private val policy = CompletableDeferred<DownloadPolicy>()

    // A few voices are enough: the one that plays, the one that is sampled, and the ones just left.
    @Volatile private var read: Map<String, QudRecitation> = emptyMap()

    fun configure(value: DownloadPolicy) { policy.complete(value) }

    /** What [prepare] has read, for the player's thread: no disk is touched here. */
    fun prepared(voice: QudVoice): QudRecitation? = read[voice.recitation]

    /** Has the times of [voice] on the phone and read, fetching them when they are not there. */
    suspend fun prepare(voice: QudVoice, onRetry: (Retry) -> Unit = {}) {
        if (prepared(voice) != null) return
        withContext(Dispatchers.IO) { lock.withLock { if (prepared(voice) == null) load(voice, onRetry) } }
    }

    /** The same for a download: the surah of a voice that takes QUD's times is only ready when they are here too. A pack of any other kind needs nothing. */
    suspend fun prepareFor(pack: DownloadPack, onRetry: (Retry) -> Unit = {}) {
        if (!pack.id.startsWith(RecitationPacks.ID_PREFIX)) return
        val (reciterId, surah) = RecitationPacks.reciterAndSurah(pack.id)
        val reciter = Reciters.byId(reciterId)
        if (reciter.timesFrom(surah) == TimesSource.Qud) prepare(checkNotNull((reciter.shape as AudioShape.PerSurah).qud), onRetry)
    }

    private suspend fun load(voice: QudVoice, onRetry: (Retry) -> Unit) {
        val target = folder / "${voice.recitation}.zip"
        val recitation = if (files.exists(target)) held(voice, target) else fetched(voice, target, onRetry)
        read = (read.entries.toList().takeLast(MAX_READ - 1).associate { it.key to it.value }) + (voice.recitation to recitation)
    }

    private fun held(voice: QudVoice, target: Path): QudRecitation = try {
        parse(voice, target)
    } catch (bad: BadTimesFile) {
        files.delete(target) // Say it now; only the next deliberate Play or Get fetches it again.
        throw DownloadFailure.ChangedAtSource(target.name, bad.message)
    }

    private suspend fun fetched(voice: QudVoice, target: Path, onRetry: (Retry) -> Unit): QudRecitation {
        files.createDirectories(folder)
        val partial = folder / "${voice.recitation}.part"
        val gate = withTimeout(POLICY_WAIT_MILLIS) { policy.await() }
        try {
            fetchWithRetries(PolicyFileFetcher(fetcher, gate), FetchRequest(voice.url, partial, SIZE_HINT, sizeIsHint = true), onRetry)
            val recitation = try {
                parse(voice, partial)
            } catch (bad: BadTimesFile) {
                throw DownloadFailure.ChangedAtSource(target.name, bad.message)
            }
            files.atomicMove(partial, target)
            return recitation
        } finally {
            files.delete(partial, mustExist = false)
        }
    }

    // GitHub answers a release file with 500 now and then and serves it a moment later (seen on 2026-12-01), so it is asked three times before the reader's own "Try again" (owner, 2026-12-01).
    // Only a fault of the server or of the connection is worth asking again: a missing file or one that is not the right kind stays what it is.
    private suspend fun fetchWithRetries(guarded: FileFetcher, request: FetchRequest, onRetry: (Retry) -> Unit) {
        for ((index, wait) in waits.withIndex()) {
            try {
                guarded.fetch(request)
                return
            } catch (failure: DownloadFailure) {
                val passing = failure is DownloadFailure.NoConnection || failure is DownloadFailure.ServerSaid && failure.code >= SERVER_FAULT
                if (!passing) throw failure
                onRetry(Retry(index + 2, waits.size + 1))
                delay(wait)
            }
        }
        guarded.fetch(request)
    }

    private fun parse(voice: QudVoice, path: Path): QudRecitation = try {
        val zip = files.openZip(path)
        val catalog = zip.read("/catalog.json".toPath()) { readUtf8() }
        val times = zip.read("/verse_timestamps.json.gz".toPath()) { GzipSource(this).buffer().readUtf8() }
        val words = zip.read("/word_timestamps.json.gz".toPath()) { GzipSource(this).buffer().readUtf8() }
        QudTimesParser.parse(voice, catalog, times, words)
    } catch (broken: IOException) {
        throw BadTimesFile("The times of ${voice.recitation} are not the zip QUD publishes: ${broken.message}")
    }

    private companion object {
        const val SIZE_HINT = 700_000L // only for the bar and the bound (eight times that), never a size of QUD's list
        const val MAX_READ = 4
        const val SERVER_FAULT = 500
        const val POLICY_WAIT_MILLIS = 30_000L
    }
}
