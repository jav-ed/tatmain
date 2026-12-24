package com.example.quran

import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.res.useResource
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.example.quran.audio.JLayerAudioEngine
import com.example.quran.catalogue.ComponentCatalogue
import com.example.quran.core.audio.engine.FolderAudioLibrary
import com.example.quran.core.audio.timing.qud.QudAudioLibrary
import com.example.quran.core.audio.timing.qud.QudTimesStore
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.SecondPlayer
import com.example.quran.core.download.DownloadSupport
import com.example.quran.core.download.transfer.KtorFileFetcher
import com.example.quran.core.download.transfer.pace.PacedFileFetcher
import com.example.quran.core.download.transfer.pace.RequestPace
import com.example.quran.core.personal.createJvmPersonalData
import com.example.quran.core.settings.createSettingsStore
import com.example.quran.core.model.EpochDay
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File
import java.util.TimeZone

// The desktop app is a development tool, its saved choices live in the user's data folder.
private val settingsFile = File(System.getProperty("user.home"), ".local/share/quran-app/reading.preferences_pb")
private val personalFile = File(System.getProperty("user.home"), ".local/share/quran-app/personal.db")

// What is downloaded goes into the same folder as the settings, under Downloads/.
private val dataFolder = File(System.getProperty("user.home"), ".local/share/quran-app")

// The recitations are looked for in the user's data folder too, or in the folder of the quran.audio.dir property.
// Fill it with Code/Development/Device_Checks/install_audio.py, it holds one folder per reciter.
private val audioFolder = System.getProperty("quran.audio.dir") ?: File(System.getProperty("user.home"), ".local/share/quran-app/Audio").path

// The day it is now in the computer's time zone, for the reading goal (feature P6).
private fun localToday(): Long {
    val now = System.currentTimeMillis()
    return EpochDay.of(now, TimeZone.getDefault().getOffset(now).toLong())
}

// The window icon, drawn by Code/Development/Brand/make_icons.py. A missing file stops the app, so it cannot go unnoticed.
private val windowIcon = BitmapPainter(useResource("icon.png", ::loadImageBitmap))

// An optional first argument picks the start screen, see parseStartRoute. No argument opens where the reader stopped.
fun main(args: Array<String>) {
    // Keep the catalogue independent of the reader's data, network and audio engines.
    if (args.firstOrNull() == "components") {
        require(args.size == 1) { "The components window takes no additional arguments. Received ${args.drop(1)}" }
        application {
            Window(onCloseRequest = ::exitApplication, title = "Tatmain · Components", icon = windowIcon) {
                ComponentCatalogue()
            }
        }
        return
    }
    settingsFile.parentFile.mkdirs()
    val settingsStore = createSettingsStore(settingsFile.absolutePath)
    val personalData = createJvmPersonalData(personalFile.absolutePath)
    val fetcher = PacedFileFetcher(KtorFileFetcher(), RequestPace())
    val qudTimes = QudTimesStore(dataFolder.absolutePath, fetcher)
    val library = QudAudioLibrary(FolderAudioLibrary(audioFolder), qudTimes)
    val player = PlaybackController(JLayerAudioEngine(), library, memory = com.example.quran.core.audio.resting.ListeningMemory(settingsStore.listening))
    // The second player, for a passage of a dua heard beside the recitation (Project_Manag/Docs/Dua/Redesign/listening_To_A_Dua.md): a decoder of its own over the same folder. Its coordination runs on the window's thread.
    val secondPlayer = SecondPlayer(player, PlaybackController(JLayerAudioEngine(), library), CoroutineScope(SupervisorJob() + Dispatchers.Main))
    val startRoutes = args.firstOrNull()?.let(::parseStartRoute)
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Tatmain",
            icon = windowIcon,
        ) {
            App(settingsStore, personalData, player, startRoutes, PlatformServices(today = ::localToday, downloads = DownloadSupport(dataFolder.absolutePath, fetcher, qudTimes = qudTimes, freeBytes = { dataFolder.usableSpace }), secondPlayer = secondPlayer))
        }
    }
}
