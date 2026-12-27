package com.example.quran.core.download

import com.example.quran.core.download.transfer.FileFetcher
import com.example.quran.core.download.policy.DownloadNetwork
import kotlinx.coroutines.flow.StateFlow

/**
 * What a platform gives the app so the reader can download: the folder of the app's own files (on Android the app's folder on shared storage,
 * where the player already looks for its audio), how much room the phone has left, and the transfer itself. A platform that cannot download
 * passes null to `App` and the app then offers no download (Project_Manag/Docs/Decisions/downloads.md).
 */
class DownloadSupport(
    val root: String,
    /** Paced (PacedFileFetcher) wherever it reaches the internet, so there is no default. */
    val fetcher: FileFetcher,
    /** The free room on the phone in bytes, or null where the platform cannot say: the room is then not checked before a download. */
    val freeBytes: () -> Long? = { null },
    /** Android supplies its private cache directory for constructing a typeface from verified bytes, including API 24/25. */
    val fontCacheRoot: String = root,
    /** Null means this platform cannot offer Wi-Fi enforcement; unknown route values never qualify as Wi-Fi. */
    val network: StateFlow<DownloadNetwork>? = null,
    /** Supplied only when this platform has the corresponding native transport and bounded device cache. */
    val recitationStreaming: com.example.quran.core.audio.streaming.RecitationStreaming? = null,
    /** QUD's times of the voices, kept in [root]; null where the platform's player does not read them. */
    val qudTimes: com.example.quran.core.audio.timing.qud.QudTimesStore? = null,
    /** Explicit diagnostics only. Ordinary builds do not collect or publish preparation telemetry. */
    val onCatalogueTiming: ((CatalogueTiming) -> Unit)? = null,
    /** The size in bytes of the temporary listening cache, or null where the platform keeps none. Reads the disk, so call it off the main thread. */
    val listeningCacheBytes: (() -> Long)? = null,
    /** Removes what the listening cache holds, or null where the platform keeps none. Reads and writes the disk, so call it off the main thread. */
    val clearListeningCache: (() -> Unit)? = null,
    val timingSource: (() -> com.example.quran.core.prayer.adhan.words.TimingSource)? = null,
    /** Platforms with background entry points own this for the lifetime of the player. */
    val recitationSetup: RecitationSetup? = null,
) {
    /** One disk owner per platform support instance, shared by the UI queue and background audio validation. */
    val store: com.example.quran.core.download.install.DownloadStore by lazy { com.example.quran.core.download.install.DownloadStore(root) }

    /** Who may work in the folder of [store]: one start of the app at a time. */
    val turn = com.example.quran.core.download.install.center.DownloadTurn()
}
