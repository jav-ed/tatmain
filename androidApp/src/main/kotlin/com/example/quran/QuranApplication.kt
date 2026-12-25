package com.example.quran

import android.app.Application
import androidx.media3.exoplayer.ExoPlayer
import com.example.quran.audio.ExoPlayerAudioEngine
import com.example.quran.audio.createExoPlayer
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.SecondPlayer
import com.example.quran.core.audio.resting.ListeningMemory
import com.example.quran.core.audio.loudness.VoiceLoudness
import com.example.quran.audio.streaming.AndroidRecitationStreaming
import com.example.quran.core.audio.timing.qud.QudTimesStore
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.example.quran.core.download.DownloadSupport
import com.example.quran.core.download.RecitationSetup
import com.example.quran.core.data.QuranRepository
import com.example.quran.core.model.QuranMetadata
import kotlinx.coroutines.launch
import com.example.quran.core.download.transfer.pace.PacedFileFetcher
import com.example.quran.core.download.transfer.pace.RequestPace
import com.example.quran.download.AndroidDownloadNetwork
import com.example.quran.download.AndroidDownloadFetcher
import com.example.quran.core.personal.PersonalData
import com.example.quran.core.personal.SqlPersonalData
import com.example.quran.core.personal.db.PersonalDatabase
import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.settings.createSettingsStore
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Holds the one settings store, the one database of the reader's own data and the one player of the process. An activity is recreated on rotation, and two
 * stores on the same file would fail, nor should a turn of the phone stop the recitation, so both belong here and
 * the activity only borrows them.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class QuranApplication : Application(), androidx.work.Configuration.Provider {
    internal val restoreStore by lazy { com.example.quran.backup.RestoreStore(this) }
    internal val timetable by lazy { com.example.quran.call.timetable.TimetableDelivery(this) }
    internal val countdown by lazy { com.example.quran.call.countdown.CountdownDelivery(this) }
    internal val widgetDrawing by lazy { com.example.quran.widget.design.drawing.WidgetDrawing(this) }
    val settingsStore: SettingsStore by lazy { createSettingsStore(File(filesDir, "reading.preferences_pb").absolutePath) }

    val calendarNotices by lazy { com.example.quran.calendar.notices.CalendarNoticeDelivery(this, settingsStore) }
    internal val prayerTest by lazy { com.example.quran.call.AndroidPrayerTest(this) }
    val adhanPlayer by lazy { com.example.quran.adhan.AndroidAdhanPlayer(this) }

    // WorkManager starts when Glance first asks for it (a placed prayer widget), not at every start of the app: its automatic start is removed in the manifest.
    override val workManagerConfiguration: androidx.work.Configuration get() = androidx.work.Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        SpokenLanguage.start(this)
        // Replay an already confirmed operation before any scheduler sees partial preferences.
        if (File(noBackupFilesDir, "restore.pending").exists()) {
            try {
                kotlinx.coroutines.runBlocking(Dispatchers.IO) { restoreStore.resume() }
            } catch (problem: Exception) {
                android.util.Log.e("TatmainRestore", "Pending restore needs attention: ${problem.javaClass.simpleName}")
            }
        }
        // Start only the small preference/notice worker; the player and downloaded resources remain lazy.
        calendarNotices.refresh()
    }


    // The reader's own data, in a SQLite database of the app (the system's SQLite). One driver per process, for the same reason as the store.
    val personalData: PersonalData by lazy { SqlPersonalData(PersonalDatabase(AndroidSqliteDriver(PersonalDatabase.Schema, this, "personal.db"))) }

    // The recitations are in the app's own folder on shared storage (Android/data/<app>/files/Audio): it needs no permission,
    // `adb push` can fill it, and a later download can fill it the same way. Code/Development/Device_Checks/install_audio.py does the push.
    // The one ExoPlayer of the process. The playback service puts a media session around it, see PlaybackService.
    private val downloadNetwork by lazy { AndroidDownloadNetwork(this) }
    // One pace for the downloads and the player: the server of some recitations counts both together.
    private val requestPace = RequestPace()
    private val downloadFetcher by lazy { PacedFileFetcher(AndroidDownloadFetcher(downloadNetwork), requestPace) }
    // One store for the player and the downloads, so a voice's times are fetched once.
    private val qudTimes by lazy { QudTimesStore(checkNotNull(getExternalFilesDir(null)) { "The app's folder on shared storage is not available" }.absolutePath, downloadFetcher) }
    val recitationStreaming by lazy {
        val root = checkNotNull(getExternalFilesDir(null)) { "The app's folder on shared storage is not available" }
        AndroidRecitationStreaming(this, root.absolutePath, downloadFetcher, downloadNetwork, qudTimes, requestPace)
    }
    private val playbackScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val recitationSetup by lazy {
        RecitationSetup(settingsStore, playbackScope, downloadNetwork.state, qudTimes, recitationStreaming)
    }

    // The widget may be the first entry point. Apply the saved network policy before preparing timings.
    internal fun prepareWidgetPlayback(metadata: QuranMetadata) {
        playbackScope.launch {
            recitationSetup.policy()
            val packs = recitationSetup.packs(QuranRepository(downloads.store), metadata)
            recitationSetup.register(packs)
        }
    }

    // One for both players: what one learns about a voice counts for the other.
    private val voiceLoudness by lazy {
        VoiceLoudness { learned -> playbackScope.launch { settingsStore.loudness.save(learned) } }.also { playbackScope.launch { it.recall(settingsStore.loudness.load()) } }
    }
    val exoPlayer: ExoPlayer by lazy { createExoPlayer(this, recitationStreaming.dataSourceFactory, voiceLoudness) }

    // What the downloads need: the same folder on shared storage (Downloads/ beside Audio/), the room left on it and the transfer. The backup rules leave the whole folder out.
    val downloads: DownloadSupport by lazy {
        val folder = checkNotNull(getExternalFilesDir(null)) { "The app's folder on shared storage is not available" }
        DownloadSupport(folder.absolutePath, downloadFetcher, freeBytes = { folder.usableSpace }, fontCacheRoot = cacheDir.absolutePath,
            network = downloadNetwork.state, recitationStreaming = recitationStreaming, qudTimes = qudTimes,
            recitationSetup = recitationSetup,
            // The words of the adhan light up in time in every build (owner, 2026-12-22: every approved voice has its timed words, and the times are checked).
            timingSource = { com.example.quran.core.prayer.adhan.timing.AdhanTimingUpdates(noBackupFilesDir.absolutePath) },
            onCatalogueTiming = com.example.quran.download.catalogueDiagnostics(),
            listeningCacheBytes = { com.example.quran.audio.streaming.listeningCacheBytes(this) },
            clearListeningCache = { recitationStreaming.clearListeningCache() })
    }

    internal val widgetPlayback by lazy { com.example.quran.widget.player.WidgetPlayback(this) }

    val player: PlaybackController by lazy {
        // The sleep timer runs on the main thread, where ExoPlayer may be called.
        PlaybackController(ExoPlayerAudioEngine(this, exoPlayer, voiceLoudness, keepService = { widgetPlayback.starting }), recitationStreaming.library, playbackScope, recitationStreaming.spoken, ListeningMemory(settingsStore.listening))
            .also(widgetPlayback::watchIfPlaced)
    }

    // The second player, for a passage of a dua heard beside the recitation (Project_Manag/Docs/Dua/Redesign/listening_To_A_Dua.md): an ExoPlayer of its own over the same files and the same cache, and no
    // service, so the notification, the lock screen and the headset buttons stay with the recitation. It plays while the page of the dua is open; MainActivity stops it when the app leaves the screen.
    val secondPlayer: SecondPlayer by lazy {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        val engine = ExoPlayerAudioEngine(this, createExoPlayer(this, recitationStreaming.dataSourceFactory, voiceLoudness), voiceLoudness, serviceIntent = null)
        SecondPlayer(player, PlaybackController(engine, recitationStreaming.library, scope), scope)
    }
}
