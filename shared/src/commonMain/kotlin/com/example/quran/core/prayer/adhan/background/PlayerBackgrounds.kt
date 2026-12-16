package com.example.quran.core.prayer.adhan.background

import androidx.compose.ui.graphics.ImageBitmap
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.policy.DownloadNetwork
import com.example.quran.core.download.policy.PolicyFileFetcher
import com.example.quran.core.download.policy.WifiRequired
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.prayer.adhan.look.AdhanLookStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.FileSystem
import org.jetbrains.compose.resources.decodeToImageBitmap

/** One selection for the editor, voice previews and calls. Only an interactive screen may request a transfer. */
class PlayerBackgrounds internal constructor(
    private val store: DownloadStore, private val fetcher: PolicyFileFetcher,
    private val preferences: AdhanLookStore, private val scope: CoroutineScope,
) {
    private val files = FileSystem.SYSTEM
    private val folder = store.root / BackgroundCatalogue.FOLDER
    private val current = folder / "manifest.json"
    private val next = folder / "manifest.next.json"
    private val arriving = folder / "manifest.part"
    private val chosen = MutableStateFlow<String?>(null)
    internal val selection = chosen.asStateFlow()
    internal val problem = MutableStateFlow<String?>(null)
    internal val loading = MutableStateFlow(false)
    private var checked = false
    private var replace: String? = null

    /** Register cached packs before restoring the queue. A running center never changes a pack's identity. */
    internal suspend fun restore(): List<DownloadPack> = withContext(Dispatchers.IO) {
        // Respect a custom scene chosen before the illustrated presets existed.
        chosen.value = preferences.playerBackground() ?: CUSTOM.takeIf { preferences.load().picture != null }
        val previous = if (files.exists(current)) read(current) else emptyList()
        if (!files.exists(next)) return@withContext previous
        val updated = read(next)
        val byId = updated.associateBy { it.id }
        val removed = previous.filter { old -> byId[old.id]?.files?.map { it.sha256 } != old.files.map { it.sha256 } }
        if (removed.isNotEmpty()) {
            val ids = removed.map { it.id }.toSet()
            store.saveQueue(store.savedQueue().filterNot { it in ids })
            replace = removed.singleOrNull { it.id == chosen.value && it.id in byId && store.owns(it) }?.id
            removed.forEach { store.remove(it) }
            if (chosen.value in ids && replace == null) {
                chosen.value = PLAIN
                preferences.savePlayerBackground(PLAIN)
            }
        }
        files.atomicMove(next, current)
        updated
    }

    private fun read(path: okio.Path) = BackgroundCatalogue.parse(files.read(path) {
        readByteArray().decodeToString(throwOnInvalidSequence = true)
    })

    /** No app-start request. One manifest per listening session, with a policy-aware retry on reconnect. */
    internal fun open(center: DownloadCenter) {
        if (loading.value || checked) return
        val route = checkNotNull(center.policy).state.value
        if (!route.allowsTransfer || route.network == DownloadNetwork.Offline) {
            problem.value = if (route.network == DownloadNetwork.Offline) "Offline" else "Waiting for Wi-Fi"
            return
        }
        loading.value = true
        problem.value = null
        scope.launch {
            try {
                val first = withContext(Dispatchers.IO) { refresh() }
                if (first != null) center.add(first)
                checked = true
                replace?.takeIf { chosen.value == it }?.let { center.get(it) }
                // A missing preference means first use. Removing the downloaded default must stick.
                if (chosen.value == null) {
                    val id = BackgroundCatalogue.DEFAULT
                    if (center.packs.any { it.id == id }) {
                        choose(id)
                        if (center.stateOf(id) == PackState.NotYet) center.get(id)
                    } else choose(PLAIN)
                }
            } catch (_: WifiRequired) {
                problem.value = "Waiting for Wi-Fi"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                println("Cannot load the adhan background catalogue: $failure")
                problem.value = "Couldn’t load the background list."
            } finally {
                loading.value = false
            }
        }
    }

    private suspend fun refresh(): List<DownloadPack>? {
        files.createDirectories(folder)
        files.delete(arriving, mustExist = false)
        try {
            fetcher.fetch(FetchRequest(BackgroundCatalogue.BASE + "manifest.json", arriving,
                expectedBytes = 8192L, allowRedirects = false, sizeIsHint = true))
            val packs = read(arriving)
            val first = !files.exists(current)
            if (first) files.atomicMove(arriving, current)
            else if (files.read(current) { readByteString() } != files.read(arriving) { readByteString() }) {
                files.atomicMove(arriving, next)
            }
            return if (first) packs else null
        } finally {
            files.delete(arriving, mustExist = false)
        }
    }

    internal fun reportUnreadable(pack: DownloadPack, failure: Exception) {
        println("Cannot read verified player background ${pack.id}: $failure")
        problem.value = "Couldn’t open ${pack.title}. Download it again."
        checked = false
    }

    internal fun choose(id: String) {
        chosen.value = id
        scope.launch { preferences.savePlayerBackground(id) }
    }

    internal suspend fun bitmap(pack: DownloadPack, portrait: Boolean): ImageBitmap = withContext(Dispatchers.IO) {
        val file = BackgroundCatalogue.frame(pack, portrait)
        val bytes = store.readVerified(pack, file)
        try {
            bytes.decodeToImageBitmap()
        } catch (failure: IllegalArgumentException) {
            store.remove(pack)
            throw DownloadFailure.ChangedAtSource(file.path, "Cannot decode WebP: ${failure.message}")
        }
    }

    internal companion object {
        const val CUSTOM = "custom"
        const val PLAIN = "plain"
    }
}
