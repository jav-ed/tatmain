package com.example.quran.core.scene.web

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The website backgrounds whose files are installed ([ready]) and their pictures, read when a page draws them (owner, 2026-12-18: the home offers them too). A frame of a few hundred KB
 * decodes to about 6 MB, so only the last [KEPT] stay decoded; a card of the choices gets a small copy ([still]), made once from the upright frame and kept, so a row of nine cards
 * never holds nine full pictures.
 */
class PlaceShelf(val ready: Set<WebPlace>, private val cache: PlaceCache) {
    suspend fun frame(place: WebPlace, portrait: Boolean): ImageBitmap {
        check(place in ready) { "The background '${place.pack}' is drawn before its files are installed; ask ReadyPlaces first" }
        return cache.frame(place, portrait)
    }

    suspend fun still(place: WebPlace): ImageBitmap {
        check(place in ready) { "The card of the background '${place.pack}' is drawn before its files are installed; ask ReadyPlaces first" }
        return cache.still(place)
    }

    companion object {
        /** A device that cannot download: no website background is ready. */
        val Empty = PlaceShelf(emptySet(), PlaceCache { _, _ -> error("No website background can be read on a device that cannot download") })
    }
}

/** The decoded frames of the last backgrounds drawn and the small copies of the cards, kept across changes of the ready set. */
class PlaceCache(private val read: suspend (WebPlace, Boolean) -> ImageBitmap) {
    private val lock = Mutex()
    private val kept = LinkedHashMap<Pair<WebPlace, Boolean>, ImageBitmap>()
    private val stills = HashMap<WebPlace, ImageBitmap>()

    suspend fun frame(place: WebPlace, portrait: Boolean): ImageBitmap = lock.withLock {
        val key = place to portrait
        val image = kept.remove(key) ?: read(place, portrait)
        kept[key] = image
        while (kept.size > KEPT) kept.remove(kept.keys.first())
        image
    }

    suspend fun still(place: WebPlace): ImageBitmap = lock.withLock {
        stills.getOrPut(place) { smaller(kept[place to true] ?: read(place, true)) }
    }

    /** Forget what was decoded for a background that left the phone, so a new download of it is read again. */
    fun keepOnly(ready: Set<WebPlace>) {
        kept.keys.removeAll { it.first !in ready }
        stills.keys.removeAll { it !in ready }
    }
}

private const val KEPT = 2

// A card is about a sixth of the screen wide: a quarter of the upright frame (216 px of 863) stays sharp on it.
private const val STILL_SHARE = 4

private fun smaller(image: ImageBitmap): ImageBitmap {
    val size = IntSize(image.width / STILL_SHARE, image.height / STILL_SHARE)
    val small = ImageBitmap(size.width, size.height)
    Canvas(small).drawImageRect(image, IntOffset.Zero, IntSize(image.width, image.height), IntOffset.Zero, size, Paint().apply { filterQuality = FilterQuality.Medium })
    return small
}

val LocalPlaces = compositionLocalOf { PlaceShelf.Empty }

/** The shelf of the app, following the download center: a background is ready once its pack is. A frame that no longer decodes is reported to the catalogue, which offers it again. */
@Composable
fun rememberPlaces(center: DownloadCenter?): PlaceShelf {
    val art = center?.backgrounds ?: return PlaceShelf.Empty
    val states by center.states.collectAsState()
    val ready by remember { derivedStateOf { WebPlace.entries.filter { states[it.pack] == PackState.Ready }.toSet() } }
    val cache = remember(center) {
        PlaceCache { place, portrait ->
            val pack = packOf(center, place)
            try {
                art.bitmap(pack, portrait)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                art.reportUnreadable(pack, failure)
                throw failure
            }
        }
    }
    return remember(ready, cache) { cache.keepOnly(ready); PlaceShelf(ready, cache) }
}

/** The download of [place] in the catalogue the center holds; a background is ready only once its pack is listed, so a missing one is a broken contract. */
fun packOf(center: DownloadCenter, place: WebPlace): DownloadPack =
    checkNotNull(center.packsByKind[AssetKind.Background]?.singleOrNull { it.id == place.pack }) { "The background ${place.pack} is not in the catalogue of the download center" }

/** Only a page the reader opened asks for the catalogue of the backgrounds, once per visit and again when the network allows it. The call always reads local state, even on first launch. */
@Composable
fun RequestBackgrounds(center: DownloadCenter) {
    val policy = center.policy?.state?.collectAsState()?.value
    LaunchedEffect(center, policy) { center.backgrounds?.open(center) }
}
