package com.example.quran.audio.panel

import android.graphics.Bitmap
import com.example.quran.QuranApplication
import com.example.quran.core.audio.Reciter
import com.example.quran.core.calendar.MoonPhase
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.skyNowOf
import com.example.quran.core.time.deviceZonedClock
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.scene.STARTING_SCENE
import com.example.quran.core.scene.ScenePicture
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The picture of the media panel and the lock screen: the scene of the Home in the light of the hour, and the reciter in a gold ring where the phone leaves room ([PanelDesign]; owner, 2026-12-22). The
 * drawing itself is [panelArt]. The cover inside a sound file is never shown instead (SessionPlayer).
 *
 * A scene that is not on the phone gives way to the starting scene, which is inside the app, as on the Home. A reciter without a photograph leaves the scene alone.
 */
class PanelPicture(private val app: QuranApplication) {
    // Everything the picture is made from. The light of a painting moves on in quarters of an hour; between them the same bytes are handed out again.
    private data class Made(val scene: ScenePicture, val quarter: Long?, val photo: Bitmap?)

    private val design = PanelDesign.here()

    // A start of the service and a start of the recitation can ask at once.
    private val lock = Mutex()
    private var made: Made? = null
    private var bytes: ByteArray? = null

    /** A JPEG for [reciter] now, or for a voice that reads a translation alone: then [reciter] is null and the scene stands alone. Call it away from the main thread. */
    suspend fun load(reciter: Reciter?): ByteArray = lock.withLock {
        val scene = app.settingsStore.home.load().picture
        val now = deviceZonedClock().nowUtcSeconds()
        val wanted = Made(scene, if (scene.followsLight) now / QUARTER_SECONDS else null, if (design == PanelDesign.Google) reciter?.let { app.widgetDrawing.portraits.photo(it) } else null)
        bytes?.takeIf { made == wanted }?.let { return@withLock it }
        val art = panelArt(landscape(scene, sky(now)), scene.place?.focus(portrait = false), wanted.photo, design)
        val out = ByteArrayOutputStream()
        check(art.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) { "The picture of $scene could not be encoded for the media panel" }
        art.recycle()
        made = wanted
        out.toByteArray().also { bytes = it }
    }

    // Null for the two pictures that are only a ground: the quiet page and the plain sky.
    private suspend fun landscape(scene: ScenePicture, sky: SkyNow): Bitmap? {
        if (scene.painted == null && scene.place == null) return null
        val paintings = app.widgetDrawing.paintings
        return paintings.still(scene, sky, PANEL_SIDE, PANEL_SIDE)
            ?: checkNotNull(paintings.still(STARTING_SCENE.picture, sky, PANEL_SIDE, PANEL_SIDE)) { "The starting scene is inside the app, yet it has no picture for the media panel" }
    }

    private suspend fun sky(now: Long): SkyNow {
        val store = app.settingsStore
        return skyNowOf(prayerOutlook(store.prayer.load(app.personalData.prayerPlaces), deviceZonedClock(), now, store.calendar.load()), MoonPhase.of(now))
    }

    private companion object {
        const val JPEG_QUALITY = 88
        const val QUARTER_SECONDS = 900L
    }
}
