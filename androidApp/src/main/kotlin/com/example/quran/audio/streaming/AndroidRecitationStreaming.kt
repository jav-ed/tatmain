package com.example.quran.audio.streaming

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import com.example.quran.core.audio.engine.FolderAudioLibrary
import com.example.quran.core.audio.spoken.SpokenFiles
import com.example.quran.core.audio.streaming.RecitationStreaming
import com.example.quran.core.audio.timing.qud.QudAudioLibrary
import com.example.quran.core.audio.timing.qud.QudTimesStore
import com.example.quran.core.audio.streaming.StreamCatalogue
import com.example.quran.core.audio.streaming.StreamTimings
import com.example.quran.core.audio.streaming.StreamingAudioLibrary
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.policy.DownloadPolicy
import com.example.quran.core.download.transfer.FileFetcher
import com.example.quran.core.download.transfer.pace.RequestPace
import com.example.quran.download.AndroidDownloadNetwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Couples one process's native cache with its shared pinned catalogue; never publishes into installed Audio/. */
@UnstableApi
class AndroidRecitationStreaming(context: Context, root: String, fetcher: FileFetcher, network: AndroidDownloadNetwork, qudTimes: QudTimesStore, pace: RequestPace) : RecitationStreaming {
    private val catalogue = StreamCatalogue()
    private val timings = StreamTimings(context.cacheDir.absolutePath, fetcher)
    @Volatile private var policy: DownloadPolicy? = null
    private val connections = ProviderConnection(network, pace) { checkNotNull(policy) { "Streaming has no loaded network policy" } }
    private val cache = RecitationCache(context, DataSource.Factory { ProviderDataSource(catalogue, connections) })
    val dataSourceFactory = DataSource.Factory { StreamDataSource(catalogue, cache) }
    override val library = QudAudioLibrary(StreamingAudioLibrary(FolderAudioLibrary("$root/Audio"), catalogue, timings), qudTimes)

    /** The readings of the translations, from the phone or through the same cache and the same network rules. */
    val spoken = SpokenFiles(catalogue, root)

    /** The reader asked to clear the temporary listening cache in the downloads center. */
    fun clearListeningCache() = cache.clear()

    override suspend fun configure(packs: List<DownloadPack>, policy: DownloadPolicy) {
        this.policy = policy
        timings.configure(policy)
        // Catalogue indexing and URL identities are CPU work; neither freezes the reader's first usable frame.
        withContext(Dispatchers.Default) { catalogue.register(packs) }
    }
}
