package com.example.quran

import android.app.Application
import androidx.media3.exoplayer.ExoPlayer
import com.example.quran.audio.ExoPlayerAudioEngine
import com.example.quran.audio.createExoPlayer
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.SecondPlayer
import com.example.quran.audio.streaming.AndroidRecitationStreaming
import com.example.quran.core.audio.timing.qud.QudTimesStore
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.example.quran.core.download.DownloadSupport
import com.example.quran.core.download.transfer.pace.PacedFileFetcher
import com.example.quran.core.download.transfer.pace.RequestPace
import com.example.quran.core.download.access.TestAccess
import com.example.quran.download.AndroidCredentialVault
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
class QuranApplication : Application() {
    val settingsStore: SettingsStore by lazy { createSettingsStore(File(filesDir, "reading.preferences_pb").absolutePath) }

    val calendarNotices by lazy { com.example.quran.calendar.notices.CalendarNoticeDelivery(this, settingsStore) }
    internal val prayerTest by lazy { com.example.quran.call.AndroidPrayerTest(this) }
    val adhanPlayer by lazy { com.example.quran.adhan.AndroidAdhanPlayer(this) }

    override fun onCreate() {
        super.onCreate()
        // Start only the small preference/notice worker; the player and downloaded resources remain lazy.
        calendarNotices.refresh()
    }


    // The reader's own data, in a SQLite database of the app (the system's SQLite). One driver per process, for the same reason as the store.
    val personalData: PersonalData by lazy { SqlPersonalData(PersonalDatabase(AndroidSqliteDriver(PersonalDatabase.Schema, this, "personal.db"))) }

    // The recitations are in the app's own folder on shared storage (Android/data/<app>/files/Audio): it needs no permission,
    // `adb push` can fill it, and a later download can fill it the same way. Code/Development/Device_Checks/install_audio.py does the push.
    // The one ExoPlayer of the process. The playback service puts a media session around it, see PlaybackService.
    private val downloadNetwork by lazy { AndroidDownloadNetwork(this) }
    // Only a test build (debug, releaseCheck) has the password of the hosted files in the testing phase; a release build has none and never sends one.
    private val testAccess: TestAccess? by lazy { if (BuildConfig.TEST_ACCESS) TestAccess(AndroidCredentialVault(this)) else null }
    // One pace for the downloads and the player: the server of some recitations counts both together.
    private val requestPace = RequestPace()
    private val downloadFetcher by lazy { PacedFileFetcher(AndroidDownloadFetcher(downloadNetwork, testAccess), requestPace) }
    // One store for the player and the downloads, so a voice's times are fetched once.
    private val qudTimes by lazy { QudTimesStore(checkNotNull(getExternalFilesDir(null)) { "The app's folder on shared storage is not available" }.absolutePath, downloadFetcher) }
    val recitationStreaming by lazy {
        val root = checkNotNull(getExternalFilesDir(null)) { "The app's folder on shared storage is not available" }
        AndroidRecitationStreaming(this, File(root, "Audio").absolutePath, downloadFetcher, downloadNetwork, qudTimes, requestPace)
    }
    val exoPlayer: ExoPlayer by lazy { createExoPlayer(this, recitationStreaming.dataSourceFactory) }

    // What the downloads need: the same folder on shared storage (Downloads/ beside Audio/), the room left on it and the transfer. The backup rules leave the whole folder out.
    val downloads: DownloadSupport by lazy {
        val folder = checkNotNull(getExternalFilesDir(null)) { "The app's folder on shared storage is not available" }
        DownloadSupport(folder.absolutePath, downloadFetcher, freeBytes = { folder.usableSpace }, fontCacheRoot = cacheDir.absolutePath,
            network = downloadNetwork.state, recitationStreaming = recitationStreaming, qudTimes = qudTimes,
            // Draft adhan timings are for review only. Never enable other draft content through this switch.
            timingSource = if (BuildConfig.TEST_ACCESS) ({
                com.example.quran.core.prayer.adhan.timing.AdhanTimingUpdates(noBackupFilesDir.absolutePath)
            }) else null,
            onCatalogueTiming = com.example.quran.download.catalogueDiagnostics(),
            listeningCacheBytes = { com.example.quran.audio.streaming.listeningCacheBytes(this) },
            clearListeningCache = { recitationStreaming.clearListeningCache() }, testAccess = testAccess)
    }

    val player: PlaybackController by lazy {
        // The sleep timer runs on the main thread, where ExoPlayer may be called.
        PlaybackController(ExoPlayerAudioEngine(this, exoPlayer), recitationStreaming.library, CoroutineScope(SupervisorJob() + Dispatchers.Main))
    }

    // The second player, for a passage of a dua heard beside the recitation (Project_Manag/Docs/Dua/Redesign/listening_To_A_Dua.md): an ExoPlayer of its own over the same files and the same cache, and no
    // service, so the notification, the lock screen and the headset buttons stay with the recitation. It plays while the page of the dua is open; MainActivity stops it when the app leaves the screen.
    val secondPlayer: SecondPlayer by lazy {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        val engine = ExoPlayerAudioEngine(this, createExoPlayer(this, recitationStreaming.dataSourceFactory), serviceIntent = null)
        SecondPlayer(player, PlaybackController(engine, recitationStreaming.library, scope), scope)
    }
}
