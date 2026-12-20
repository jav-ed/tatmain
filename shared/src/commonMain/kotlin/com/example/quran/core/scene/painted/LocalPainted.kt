package com.example.quran.core.scene.painted

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.scene.ReadyPlaces
import com.example.quran.core.scene.web.LocalPlaces
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.compose.resources.decodeToImageBitmap

/** The two images of a painted landscape as installed: the painting, and the guide when the scene has one. */
class PaintedFiles(val painting: ByteArray, val guide: ByteArray?)

/** The two images decoded, at exactly the size their pin says; none for a landscape drawn by its shader alone. */
class PaintedImages(val painting: ImageBitmap?, val guide: ImageBitmap?)

/**
 * The painted landscapes whose files are installed ([ready]), and their images, read when a picture draws them (a few hundred KB each), not at the
 * start. Each is read, proven against its pin and decoded once, and the last [KEPT] stay decoded (about 13 MB each in
 * memory): the cards of the choices and the picture behind them share one copy.
 */
class PaintedShelf(val ready: Set<PaintedLandscape>, private val cache: PaintedCache) {
    suspend fun images(landscape: PaintedLandscape): PaintedImages {
        check(landscape in ready) { "The painted landscape '${landscape.id}' is drawn before its files are installed; ask ReadyPlaces first" }
        return cache.images(landscape)
    }

    companion object {
        /** A device that cannot download: only the landscapes drawn by their shader alone are ready. */
        val Empty = PaintedShelf(PaintedLandscape.entries.filter { it.painting == null }.toSet(), PaintedCache { error("No painted landscape can be read on a device that cannot download") })
    }
}

/** The decoded images of the last landscapes drawn, kept across changes of the ready set. */
class PaintedCache(private val read: suspend (PaintedLandscape) -> PaintedFiles) {
    private val lock = Mutex()
    private val kept = LinkedHashMap<PaintedLandscape, PaintedImages>()

    suspend fun images(landscape: PaintedLandscape): PaintedImages = lock.withLock {
        if (landscape.painting == null) return@withLock PaintedImages(null, null)
        val images = kept.remove(landscape) ?: decoded(landscape, read(landscape))
        kept[landscape] = images
        while (kept.size > KEPT) kept.remove(kept.keys.first())
        images
    }
}

private const val KEPT = 2

private fun decoded(landscape: PaintedLandscape, files: PaintedFiles) =
    PaintedImages(sized(landscape, "painting", files.painting.decodeToImageBitmap()), files.guide?.let { sized(landscape, "guide", it.decodeToImageBitmap()) })

// The shader samples both images at the size the designer made them; a decoder that scaled one would misplace every guide channel.
private fun sized(landscape: PaintedLandscape, role: String, image: ImageBitmap): ImageBitmap {
    check(image.width == landscape.width && image.height == landscape.height) {
        "The $role of '${landscape.id}' decoded to ${image.width} × ${image.height}, its pin says ${landscape.width} × ${landscape.height}"
    }
    return image
}

val LocalPainted = compositionLocalOf { PaintedShelf.Empty }

/** The shelf of the app, following the download center: a landscape is ready once its pack is. A file that changed on the phone is taken off it by the store, and offered again. */
@Composable
fun rememberPainted(center: DownloadCenter?, store: DownloadStore?): PaintedShelf {
    if (center == null || store == null) return PaintedShelf.Empty
    val states by center.states.collectAsState()
    val ready by remember { derivedStateOf { PaintedLandscape.entries.filter { it.painting == null || states[it.packId] == PackState.Ready }.toSet() } }
    val cache = remember(center, store) {
        PaintedCache { landscape ->
            try {
                store.paintingFiles(landscape)
            } catch (changed: DownloadFailure.ChangedAtSource) {
                center.recheck(landscape.packId)
                throw changed
            }
        }
    }
    return remember(ready, cache) { PaintedShelf(ready, cache) }
}

/** The paintings and the website backgrounds on the phone, as every page that offers or draws a picture needs them. */
@Composable
fun readyPlaces(): ReadyPlaces = ReadyPlaces(LocalPainted.current.ready, LocalPlaces.current.ready)

internal suspend fun DownloadStore.paintingFiles(landscape: PaintedLandscape): PaintedFiles {
    val pack = checkNotNull(landscape.pack) { "'${landscape.id}' has no files to read" }
    return PaintedFiles(readVerified(pack, checkNotNull(landscape.painting)), landscape.guide?.let { readVerified(pack, it) })
}
