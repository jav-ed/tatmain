package com.example.quran.core.scene.web

import androidx.compose.ui.graphics.ImageBitmap
import com.example.quran.core.download.install.moveOnDisk
import com.example.quran.core.download.install.readUnlessLost
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.policy.DownloadNetwork
import com.example.quran.core.download.policy.PolicyFileFetcher
import com.example.quran.core.download.policy.WifiRequired
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.language.words.LookScenesText
import com.example.quran.core.language.words.ReaderMistakesText
import com.example.quran.core.prayer.adhan.look.AdhanLookStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okio.FileSystem
import org.jetbrains.compose.resources.decodeToImageBitmap

/**
 * The catalogue of the website backgrounds and their downloads, for every page that offers or draws a background (the home's and the adhan's, owner 2026-12-18). Which background
 * is chosen lives in the choices of the home and of the adhan. Only an interactive screen may request a transfer. On first use the adhan takes Al-Aqsa at sunset ([firstChoice]), as
 * the website does.
 */
class WebBackgrounds internal constructor(
    private val store: DownloadStore, private val fetcher: PolicyFileFetcher,
    private val preferences: AdhanLookStore, private val scope: CoroutineScope,
    private val firstChoice: (WebPlace) -> Unit,
) {
    private val files = FileSystem.SYSTEM
    private val folder = store.root / BackgroundCatalogue.FOLDER
    private val current = folder / "manifest.json"
    private val next = folder / "manifest.next.json"
    private val arriving = folder / "manifest.part"
    internal val problem = MutableStateFlow<String?>(null)
    internal val loading = MutableStateFlow(false)
    private var checked = false
    private var replace: List<String> = emptyList()

    /** Register cached packs before restoring the queue. A running center never changes a pack's identity. */
    internal suspend fun restore(): List<DownloadPack> = withContext(Dispatchers.IO) {
        val previous = if (files.readUnlessLost(current) != null) read(current) else emptyList()
        if (files.readUnlessLost(next) == null) return@withContext previous
        val updated = read(next)
        val byId = updated.associateBy { it.id }
        val removed = previous.filter { old -> byId[old.id]?.files?.map { it.sha256 } != old.files.map { it.sha256 } }
        if (removed.isNotEmpty()) {
            val ids = removed.map { it.id }.toSet()
            store.saveQueue(store.savedQueue().filterNot { it in ids })
            // A background on the phone that was painted again is fetched again; one that left the list leaves the phone, and a choice of it shows the starting scene meanwhile.
            replace = removed.filter { it.id in byId && store.owns(it) }.map { it.id }
            removed.forEach { store.remove(it) }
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
            problem.value = if (route.network == DownloadNetwork.Offline) LookScenesText.offline else ReaderMistakesText.waitingWifi
            return
        }
        loading.value = true
        problem.value = null
        scope.launch {
            try {
                val first = withContext(Dispatchers.IO) { refresh() }
                if (first != null) center.add(first)
                checked = true
                replace.forEach { center.get(it) }
                replace = emptyList()
                // First use only: a reader who chose before, or removed the downloaded default, keeps that.
                if (!preferences.chosenBefore()) {
                    val first = checkNotNull(WebPlace.entries.firstOrNull { it.pack == BackgroundCatalogue.DEFAULT }) { "The default background ${BackgroundCatalogue.DEFAULT} is none of the website backgrounds in the app" }
                    firstChoice(first)
                    if (center.packs.any { it.id == first.pack } && center.stateOf(first.pack) == PackState.NotYet) center.get(first.pack)
                }
            } catch (_: WifiRequired) {
                problem.value = ReaderMistakesText.waitingWifi
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                println("Cannot load the adhan background catalogue: $failure")
                problem.value = LookScenesText.listFailed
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
            if (first) files.moveOnDisk(arriving, current)
            else if (files.read(current) { readByteString() } != files.read(arriving) { readByteString() }) {
                files.moveOnDisk(arriving, next)
            }
            return if (first) packs else null
        } finally {
            files.delete(arriving, mustExist = false)
        }
    }

    internal fun reportUnreadable(pack: DownloadPack, failure: Exception) {
        println("Cannot read verified player background ${pack.id}: $failure")
        problem.value = LookScenesText.notOpened(pack.title)
        checked = false
    }

    internal suspend fun bitmap(pack: DownloadPack, portrait: Boolean) = store.backgroundFrame(pack, portrait)
}

internal suspend fun DownloadStore.backgroundFrame(pack: DownloadPack, portrait: Boolean): ImageBitmap = withContext(Dispatchers.IO) {
    val file = BackgroundCatalogue.frame(pack, portrait)
    val bytes = readVerified(pack, file)
    try {
        bytes.decodeToImageBitmap()
    } catch (failure: IllegalArgumentException) {
        remove(pack)
        throw DownloadFailure.ChangedAtSource(file.path, "Cannot decode WebP: ${failure.message}")
    }
}
