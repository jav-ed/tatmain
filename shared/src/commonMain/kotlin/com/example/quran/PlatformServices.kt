package com.example.quran

import com.example.quran.core.language.words.InterfaceLanguage
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.download.DownloadSupport
import com.example.quran.core.model.EpochDay
import com.example.quran.core.prayer.call.CallScheduler
import com.example.quran.core.prayer.place.PlaceLocator
import com.example.quran.core.prayer.qibla.QiblaCompass
import com.example.quran.core.settings.ThemeMode
import com.example.quran.core.settings.LaunchTheme
import com.example.quran.core.time.ZonedClock
import com.example.quran.core.time.deviceZonedClock
import com.example.quran.feature.personal.backup.BackupFiles
import com.example.quran.feature.reader.share.ImageSharer

/**
 * What the platform (Android, iOS, the desktop, a test or a tool) brings to [App], in one object so the app does not grow a parameter with every device thing. Every one is
 * optional: where a platform cannot do something it passes nothing, and the app then offers nothing of it. Build it once, outside the composition, so it is the same object on every
 * recomposition.
 *
 * [onThemeBrightness] is told whenever the chosen theme is dark or light, so a platform can match what it draws itself: on Android the status and navigation bar icons must stay
 * readable on the theme's background, or on the picture a page has at that edge (the two edges are told apart). [systemIsDark] is the system's light or dark setting, which only a reader who follows the system is affected by; it is a parameter so a check
 * can say what the system would be. [systemReducesMotion] says whether the device asks for less motion (the setting that removes animations), see
 * [LocalSystemReducesMotion].
 *
 * [shareText] hands a text to the system's share sheet; with none the app offers no Share action. [shareImage] hands a picture of an ayah (feature P9) to it, and with none no card
 * is offered. [backupFiles] keeps the backup in a file the reader chooses and reads one back (see [BackupFiles]); with none the backup page offers only the text.
 * [keepScreenOn] is told to keep the screen on or to let it go (feature R13): the reader asks for it while it is open and the reader chose to.
 * [today] is the day it is now, as days since 1970 in the phone's own time zone (the reading goal counts days); the default is the day in UTC, which only the tests and tools use,
 * the Android and iOS apps hand in the real one.
 *
 * [downloads] is what the platform gives for downloading (see [DownloadSupport]); with none the app offers nothing to download. [zonedClock] is the time and the time zones of the
 * prayer times, this phone's own unless a test or a tool hands in a clock of its own. [placeLocator] is the phone's approximate place, asked only when "Use my place" is tapped.
 * [callScheduler] is the phone's way of making the call to prayer (notices at the minute, even when the app is closed); with none (the desktop) the prayer pages offer no call.
 * [quranTextStore] is where the installed Quran text is read from when [downloads] is null: only a test or a tool uses it, to read a text that was installed before it started without the
 * screens of the downloads (First run: Project_Manag/Docs/First_Run). A phone has [downloads], and its text lies in their store. With neither, the app cannot have a text and says so.
 * [duasFile] is the text of the duas file this build ships (Project_Manag/Docs/Dua/plan.md); with none the app has no duas section. [secondPlayer] plays a passage of a dua beside the recitation (Project_Manag/Docs/Dua/Redesign/listening_To_A_Dua.md); with none the page of a dua offers no Listen. [calendarNotices] follows saved calendar choices on a supported platform; with none its page is not offered. [noticeNavigation] queues typed notification destinations until the app is Ready, so an existing reader entry can stay on the back stack.
 */
class PlatformServices(
    val onThemeBrightness: (isDark: Boolean, navigationIsDark: Boolean) -> Unit = { _, _ -> },
    /** The app-wide choice for platform windows. A screen can override the bar brightness independently. */
    val onThemeMode: (ThemeMode) -> Unit = {},
    /** The reader's themes for the next start, so the platform's own splash already wears them: the one chosen, or the light and dark pair the phone picks from. */
    val onLaunchTheme: (LaunchTheme) -> Unit = {},
    /** The language the app speaks now, so the platform knows it when it makes a notice or a widget without the app being open. */
    val onInterfaceLanguage: (InterfaceLanguage) -> Unit = {},
    val systemIsDark: @Composable () -> Boolean = { isSystemInDarkTheme() },
    val systemReducesMotion: @Composable () -> Boolean = { false },
    /** Whether the device can blur what lies behind a surface (Android 12 and later can): without it the glass over the home is a stronger tint. */
    val blursBackdrop: Boolean = true,
    val shareText: ((text: String) -> Unit)? = null,
    val shareImage: ImageSharer? = null,
    val backupFiles: BackupFiles? = null,
    val keepScreenOn: (Boolean) -> Unit = {},
    val today: () -> Long = ::utcToday,
    /** Version shown in the editable feedback draft on Android. No device identifier. */
    val feedbackVersion: String? = null,
    /** The app and its version alone, for a letter about a mistake in an ayah: what the phone runs has nothing to do with it. */
    val appVersion: String? = null,
    /** Set only by the public GitHub build. A local preview never checks for releases. */
    val githubVersion: String? = null,
    /**
     * Test builds only: a version the app treats as published, so the update notice and its line in About the app can be seen before a release
     * (`adb shell am start -n <activity> --es update_preview 0.9.1`). A build that checks GitHub never has one.
     */
    val updatePreview: String? = null,
    val downloads: DownloadSupport? = null,
    val zonedClock: ZonedClock = deviceZonedClock(),
    val placeLocator: PlaceLocator? = null,
    val qiblaCompass: QiblaCompass? = null,
    val callScheduler: CallScheduler? = null,
    val calendarNotices: com.example.quran.core.calendar.notices.CalendarNoticeScheduler? = null,
    val noticeNavigation: com.example.quran.core.notifications.NoticeNavigation? = null,
    val adhanPlayer: com.example.quran.core.prayer.adhan.AdhanPlayer? = null,
    val duasFile: String? = null,
    /** Whether rows of ours the owner has not checked yet are shown (the words and the phrase times of the adhan): a test or debug build shows them, a public build never does. */
    val oursDrafts: com.example.quran.core.dua.ours.Drafts = com.example.quran.core.dua.ours.Drafts.Refused,
    val secondPlayer: com.example.quran.core.audio.SecondPlayer? = null,
    val appIcons: com.example.quran.core.settings.AppIcons? = null,
    val widgets: (@Composable (com.example.quran.core.download.install.DownloadCenter?, com.example.quran.core.design.scene.SkyNow, () -> Unit) -> Unit)? = null,
    val quranTextStore: com.example.quran.core.download.install.DownloadStore? = null,
) {
    init {
        require(updatePreview == null || githubVersion == null) { "update_preview $updatePreview was given to a build that checks GitHub; only test builds take a preview" }
        updatePreview?.let { com.example.quran.core.release.versionCode(it) }
    }
}

/** The day in UTC, which is the default of [PlatformServices.today] for the tests and the tools. A phone gives its own time zone's day instead. */
fun utcToday(): Long = EpochDay.of(kotlin.time.Clock.System.now().toEpochMilliseconds(), offsetMillis = 0)
