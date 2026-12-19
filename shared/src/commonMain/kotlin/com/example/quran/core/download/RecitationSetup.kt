package com.example.quran.core.download

import com.example.quran.core.audio.streaming.RecitationStreaming
import com.example.quran.core.audio.timing.qud.QudTimesStore
import com.example.quran.core.data.QuranRepository
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.policy.DownloadNetwork
import com.example.quran.core.download.policy.DownloadPolicy
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.settings.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The UI and a cold widget start share the same policy and pinned recording catalogue. */
class RecitationSetup(
    private val settings: SettingsStore,
    private val scope: CoroutineScope,
    private val network: StateFlow<DownloadNetwork>?,
    private val times: QudTimesStore?,
    private val streams: RecitationStreaming?,
) {
    private val policyLock = Mutex()
    private val catalogueLock = Mutex()
    private val streamLock = Mutex()
    private var loaded: DownloadPolicy? = null
    private var catalogue: List<DownloadPack>? = null
    private var registered = false

    suspend fun policy(): DownloadPolicy = policyLock.withLock {
        loaded ?: DownloadPolicy(settings.downloads, network, scope).also {
            it.load()
            times?.configure(it)
            loaded = it
        }
    }

    suspend fun packs(repository: QuranRepository, metadata: QuranMetadata): List<DownloadPack> =
        catalogueLock.withLock {
            catalogue ?: repository.recitationPacks(metadata).also { catalogue = it }
        }

    suspend fun register(packs: List<DownloadPack>) = streamLock.withLock {
        if (!registered) {
            streams?.configure(packs, policy())
            registered = true
        }
    }
}
