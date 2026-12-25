package com.example.quran

import com.example.quran.core.language.InterfaceLanguages
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.window.ComposeUIViewController
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.SecondPlayer
import com.example.quran.core.audio.engine.FolderAudioLibrary
import com.example.quran.core.audio.resting.ListeningMemory
import com.example.quran.core.audio.spoken.SpokenFiles
import com.example.quran.core.audio.timing.qud.QudAudioLibrary
import com.example.quran.core.download.IosDownloads
import com.example.quran.core.model.EpochDay
import com.example.quran.core.prayer.place.IosPlaceLocator
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.example.quran.core.personal.SqlPersonalData
import com.example.quran.core.personal.db.PersonalDatabase
import com.example.quran.core.settings.createSettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSTimeZone
import platform.Foundation.localTimeZone
import platform.Foundation.secondsFromGMT
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidEnterBackgroundNotification

// One store for the whole process: Swift may ask for a new view controller more than once, two stores on one file would fail.
private val settingsStore by lazy {
    val documents = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true).first() as String
    createSettingsStore("$documents/reading.preferences_pb")
}

// One database of the reader's own data for the whole process, for the same reason. Compiles on Linux (2026-12-17) but has never run, like the engine.
private val personalData by lazy { SqlPersonalData(PersonalDatabase(NativeSqliteDriver(PersonalDatabase.Schema, "personal.db"))) }

// One folder, one transfer and one pace of requests for the whole process, for the same reason.
private val downloads by lazy { IosDownloads() }

// The recitations are where the downloads put them, for both players.
private val audioLibrary by lazy { QudAudioLibrary(FolderAudioLibrary("${downloads.root}/Audio"), downloads.qudTimes) }

// One player for the whole process too, for the same reason.
private val player by lazy {
    // The sleep timer runs on the main thread, where AVPlayer may be called.
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    val engine = AvQueueAudioEngine()
    PlaybackController(engine, audioLibrary, scope, spoken = SpokenFiles(catalogue = null, downloads.root), memory = ListeningMemory(settingsStore.listening)).also { LockScreen(it, engine, scope) }
}

// The second player, for a passage of a dua heard beside the recitation (Project_Manag/Docs/Dua/Redesign/listening_To_A_Dua.md): a queue player of its own over the same folder, and one for the whole process like the first.
// It stops when the app goes to the background, as on Android (MainActivity.onStop): only the recitation goes on there.
private val secondPlayer by lazy {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    SecondPlayer(player, PlaybackController(AvQueueAudioEngine(), audioLibrary, scope), scope).also { second ->
        NSNotificationCenter.defaultCenter.addObserverForName(UIApplicationDidEnterBackgroundNotification, `object` = null, queue = NSOperationQueue.mainQueue) { _ -> second.stop() }
    }
}

// One reader of the phone's approximate place for the whole process, like the other things above (asks the reader only when "Use my place" is tapped).
private val placeLocator by lazy { IosPlaceLocator() }

// Swift calls this as MainViewControllerKt.MainViewController() from iosApp/iosApp/ContentView.swift
fun MainViewController() = ComposeUIViewController {
    // Compiles on Linux only as far as the Kotlin goes and has never run on a phone, like the engine.
    InterfaceLanguages.phoneTag = Locale.current.language
    App(settingsStore, personalData, player, platform = phoneServices)
}

// What the phone brings to the app, made once for the whole process like the things above.
private val phoneServices by lazy {
    PlatformServices(appIcons = iosAppIcons(), systemReducesMotion = { systemReducesMotion() }, shareText = ::shareText, shareImage = ::shareImage, backupFiles = iosBackupFiles, keepScreenOn = ::keepScreenOn, today = ::localToday, downloads = downloads.support, placeLocator = placeLocator, secondPlayer = secondPlayer)
}

// Less motion is asked for by the accessibility setting only; the low power mode does not remove the app's animations (owner, 2026-11-04). Read each time the app composes, not observed:
// it compiles but has never run, like the engine, see Project_Manag/Live_Working/open_Issues.md.
private fun systemReducesMotion(): Boolean = UIAccessibilityIsReduceMotionEnabled()

// While the reader is open and the reader asked for it, the screen does not dim (feature R13). Compiles on Linux (2026-12-17) but has never run, like the engine.
private fun keepScreenOn(on: Boolean) {
    UIApplication.sharedApplication.idleTimerDisabled = on
}

// The day it is now in the phone's own time zone, for the reading goal (feature P6). Compiles on Linux (2026-12-17) but has never run, like the engine.
private fun localToday(): Long = EpochDay.of(kotlin.time.Clock.System.now().toEpochMilliseconds(), NSTimeZone.localTimeZone.secondsFromGMT * 1000L)
