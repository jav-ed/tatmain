package com.example.quran.audio

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.quran.QuranApplication
import com.example.quran.core.scene.painted.PaintedLandscape
import com.example.quran.core.scene.painted.pack
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The picture of the media panel and the lock screen: the painting the reader chose for the Home, so the recitation looks like the app
 * wherever it shows. It is the painting alone, without the light of the hour its shader adds on the Home.
 *
 * There is none while the Home shows a picture that is not a painting (the quiet page, a drawn scene, a website background), a painting
 * drawn by its shader alone (Ebru), or a painting not yet on the phone. The cover inside a sound file is never shown instead (SessionPlayer).
 */
class PanelPicture(private val app: QuranApplication) {
    // A start of the service and a start of the recitation can ask at once.
    private val lock = Mutex()
    private var landscape: PaintedLandscape? = null
    private var bytes: ByteArray? = null

    /** The picture for the choice saved now. Reads the settings each time, the painting only when the choice changed. Call it away from the main thread. */
    suspend fun load(): ByteArray? = lock.withLock {
        val chosen = app.settingsStore.home.load().picture.painted?.takeIf { it.painting != null }
        val pack = chosen?.let { checkNotNull(it.pack) { "The painted landscape '${it.id}' has a painting but no download pack" } }
        if (chosen == null || pack == null || !app.downloads.store.isReady(pack)) {
            landscape = null
            bytes = null
            return@withLock null
        }
        if (chosen == landscape) return@withLock bytes
        // A file that changed on the phone throws here, as on the Home; the store has then removed it, so the Home offers it again.
        val painting = app.downloads.store.readVerified(pack, checkNotNull(chosen.painting))
        bytes = square(chosen, painting)
        landscape = chosen
        bytes
    }

    // The panel crops to a square anyway and every byte travels to the system's process, so it gets the middle of the painting at half size
    // (about 430 px a side, some 40 KB): around the horizon, where each painting has its subject.
    private fun square(landscape: PaintedLandscape, painting: ByteArray): ByteArray {
        val half = checkNotNull(BitmapFactory.decodeByteArray(painting, 0, painting.size, BitmapFactory.Options().apply { inSampleSize = 2 })) {
            "The painting of '${landscape.id}' could not be decoded for the media panel"
        }
        val side = minOf(half.width, half.height)
        val cut = Bitmap.createBitmap(half, (half.width - side) / 2, (half.height - side) / 2, side, side)
        val out = ByteArrayOutputStream()
        check(cut.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) { "The square of '${landscape.id}' could not be encoded for the media panel" }
        if (cut !== half) cut.recycle()
        half.recycle()
        return out.toByteArray()
    }

    private companion object {
        const val JPEG_QUALITY = 88
    }
}
