package com.example.quran.feature.prayer.adhan.lock

import androidx.compose.runtime.*
import com.example.quran.core.calendar.MoonPhase
import com.example.quran.core.design.scene.skyNowOf
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.DownloadSupport
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.personal.PersonalData
import com.example.quran.core.prayer.adhan.*
import com.example.quran.feature.prayer.adhan.player.ScheduledPlayer
import com.example.quran.core.prayer.adhan.words.ListeningTimeline
import com.example.quran.core.prayer.adhan.words.ours.AdhanText
import com.example.quran.feature.prayer.adhan.AdhanShown
import com.example.quran.core.dua.ours.Drafts
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.scene.ReadyPlaces
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.scene.painted.*
import com.example.quran.core.scene.web.*
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.time.deviceZonedClock
import com.example.quran.feature.prayer.adhan.player.AdhanScene
import com.example.quran.core.design.typography.typography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import okio.FileSystem

/** Only the chosen scene and Home can be needed. Never open the catalogue, apply pending updates or start downloads. */
private class Shelves(val places: PlaceShelf, val painted: PaintedShelf) {
    val ready = ReadyPlaces(painted.ready, places.ready)
}

private fun DownloadStore.shelves(pictures: List<ScenePicture>): Shelves {
    val manifest = root / BackgroundCatalogue.FOLDER / "manifest.json"
    val files = FileSystem.SYSTEM
    val packs = if (pictures.any { it.place != null } && files.exists(manifest)) {
        BackgroundCatalogue.parse(files.read(manifest) { readUtf8() }).associateBy { it.id }
    } else emptyMap()
    val places = pictures.mapNotNull { it.place }.filter { packs[it.pack]?.let(::isReady) == true }
    val paintings = pictures.mapNotNull { it.painted }.filter { it.pack?.let(::isReady) != false }
    return Shelves(
        PlaceShelf(places.toSet(), PlaceCache { place, portrait -> backgroundFrame(packs.getValue(place.pack), portrait) }),
        PaintedShelf(paintings.toSet(), PaintedCache { paintingFiles(it) }),
    )
}

@Composable
fun OfflineAdhanPlayer(
    settings: SettingsStore, data: PersonalData, downloads: DownloadSupport, playing: AdhanPlayback.Playing, drafts: Drafts,
    progress: () -> AdhanProgress?, hide: () -> Unit, stop: () -> Unit,
) {
    val voice by produceState<AdhanVoice?>(null, playing) { value = AdhanVoices.byId(playing.voiceId) }
    val recording = voice ?: return
    val prayer = checkNotNull(playing.activePrayer)
    val prepared by produceState<Pair<Shelves, AdhanScene>?>(null) {
        value = withContext(Dispatchers.IO) {
            val look = settings.adhanLook.load()
            val home = settings.home.load()
            val shelves = downloads.store.shelves(listOfNotNull(look.picture?.picture, home.picture))
            val clock = deviceZonedClock()
            val now = clock.nowUtcSeconds()
            val outlook = prayerOutlook(settings.prayer.load(data.prayerPlaces), clock, now, settings.calendar.load())
            shelves to AdhanScene(null, look, home.drawableWith(shelves.ready), skyNowOf(outlook, MoonPhase.of(now)))
        }
    }
    val (shelves, scene) = prepared ?: return
    val shown by produceState<AdhanShown?>(null, recording) {
        value = withContext(Dispatchers.IO) {
            val timeline = downloads.timingSource?.invoke()?.local(recording.id) ?: ListeningTimeline.load(recording, null)
            if (timeline != null) AdhanShown.Timed(timeline)
            else AdhanShown.untimed(AdhanText.load(drafts), prayer, recording.supports(Prayer.FAJR))
        }
    }
    CompositionLocalProvider(LocalPlaces provides shelves.places, LocalPainted provides shelves.painted) {
        QuranTheme(AppTheme.InkNight, ReadingSettings().typography()) {
            ScheduledPlayer(scene, prayer, null, recording, shown, calling = true,
                position = { progress()?.positionMs ?: 0 }, stop = stop, hide = hide)
        }
    }
}
