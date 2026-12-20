package com.example.quran.core.design.scene.painted

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.scene.painted.PaintedCache
import com.example.quran.core.scene.painted.PaintedFiles
import com.example.quran.core.scene.painted.pack
import com.example.quran.core.scene.web.BackgroundCatalogue
import com.example.quran.core.scene.web.WebPlace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.FileSystem

/** Only installed, verified files. A launcher redraw never starts a download or a continuous animation. */
class WidgetPaintings(private val store: DownloadStore) {
    private val cache = PaintedCache { landscape ->
        val pack = checkNotNull(landscape.pack) { "No download pack for ${landscape.id}" }
        PaintedFiles(store.readVerified(pack, checkNotNull(landscape.painting)), landscape.guide?.let { store.readVerified(pack, it) })
    }

    /** Null means the picture is not installed. The caller must offer a download. */
    suspend fun still(picture: ScenePicture, sky: SkyNow, width: Int, height: Int): Bitmap? = withContext(Dispatchers.IO) {
        val landscape = picture.painted
        if (landscape != null) {
            if (landscape.pack?.let { !store.isReady(it) } == true) return@withContext null
            return@withContext PaintedStills.render(landscape, cache.images(landscape), loadShaders(landscape),
                PaintedLight(sky.moment.paintedHour, 0f, sky.moon), width, height)
        }
        val place = requireNotNull(picture.place) { "A solid widget background has no painting ($picture)" }
        panorama(place)
    }

    /** The notification and the widget use the same verified wide frame, independently of Home's sky. */
    suspend fun panorama(place: WebPlace): Bitmap? = withContext(Dispatchers.IO) {
        val manifest = store.root / BackgroundCatalogue.FOLDER / "manifest.json"
        if (!FileSystem.SYSTEM.exists(manifest)) return@withContext null
        val pack = BackgroundCatalogue.parse(FileSystem.SYSTEM.read(manifest) { readUtf8() })
            .singleOrNull { it.id == place.pack } ?: return@withContext null
        if (!store.isReady(pack)) return@withContext null
        val data = store.readVerified(pack, BackgroundCatalogue.frame(pack, portrait = false))
        checkNotNull(BitmapFactory.decodeByteArray(data, 0, data.size)) { "Cannot decode the verified wide painting for ${place.pack}" }
    }
}
