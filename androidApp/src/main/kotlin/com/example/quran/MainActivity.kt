package com.example.quran

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import com.example.quran.core.notifications.NoticeDestination
import android.app.UiModeManager
import android.os.Build
import com.example.quran.adhan.AdhanStatus
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.quran.call.AndroidCallScheduler
import com.example.quran.core.audio.SecondPlayer
import com.example.quran.core.model.EpochDay
import com.example.quran.core.settings.ThemeMode
import com.example.quran.navigation.parseStartRoute
import com.example.quran.qibla.AndroidQiblaCompass
import java.util.TimeZone

// `adb shell am start -n <activity> --es start_route reader:2:34` opens that screen, see parseStartRoute. A tap on a notice of the call to prayer opens the prayer times the same way.
internal const val START_ROUTE_EXTRA = "start_route"

// `--es update_preview 0.9.1` makes a test build treat that version as published, to see the update notice and its line in About the app.
internal const val UPDATE_PREVIEW_EXTRA = "update_preview"
internal const val OPEN_NOTICE_ACTION = "com.example.quran.OPEN_NOTICE"

class MainActivity : ComponentActivity() {
    private val noticeNavigation = com.example.quran.core.notifications.NoticeNavigation()
    // A link that was asked for and not opened yet. Set when the activity starts from a link and when a link arrives while it runs.
    private var link by mutableStateOf<String?>(null)

    // Made in onCreate (see there) and read again on every return to the front.
    private lateinit var callScheduler: AndroidCallScheduler
    private lateinit var calendarNotices: com.example.quran.calendar.notices.AndroidCalendarNotices
    private lateinit var secondPlayer: SecondPlayer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SpokenLanguage.followPhone()
        // A turn of the phone starts the activity again with the same intent: the link was opened the first time and must not be opened again.
        if (savedInstanceState == null) link = intent.dataString
        // Until the saved theme is known the bars follow the system, then the app reports each theme change.
        enableEdgeToEdge()
        val startRoutes = intent.getStringExtra(START_ROUTE_EXTRA)?.let(::parseStartRoute)
        // Made now, while the activity is created, because the result handlers of the file chooser must be known before it starts.
        val backupFiles = BackupFileChooser(this).files
        val shareImage = ShareImage(this)::share
        // Made now for the same reason: the question of the phone about the approximate place has its result handler registered with the activity.
        val placeLocator = AndroidPlaceLocator(this)
        // The same for the question of the phone about notices (Android 13 and newer), for the calls to prayer.
        val noticeAccess = com.example.quran.notifications.NoticeAccess(this)
        callScheduler = AndroidCallScheduler(this, noticeAccess)
        calendarNotices = com.example.quran.calendar.notices.AndroidCalendarNotices(noticeAccess, (application as QuranApplication).calendarNotices)
        val settingsStore = (application as QuranApplication).settingsStore
        val personalData = (application as QuranApplication).personalData
        // First use of the player, on the main thread, as ExoPlayer wants.
        val player = (application as QuranApplication).player
        secondPlayer = (application as QuranApplication).secondPlayer
        val downloads = (application as QuranApplication).downloads
        // Made once, outside the composition, so the app sees the same object on every recomposition.
        val platform = PlatformServices(
            widgets = { center, sky, close -> com.example.quran.widget.studio.WidgetStudio(center, sky, close, noticeAccess, callScheduler::openExactAlarmSettings) },
            appIcons = com.example.quran.launcher.AndroidAppIcons(applicationContext),
            onThemeBrightness = ::matchSystemBarsTo,
            onThemeMode = ::matchLaunchThemeTo,
            onLaunchTheme = ::matchSplashTo,
            onInterfaceLanguage = { SpokenLanguage.remember(applicationContext, it) },
            systemReducesMotion = { rememberSystemReducesMotion() },
            blursBackdrop = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            shareText = ::shareText,
            shareImage = shareImage,
            backupFiles = backupFiles,
            keepScreenOn = ::keepScreenOn,
            today = ::localToday,
            githubVersion = BuildConfig.VERSION_NAME.takeUnless { BuildConfig.TEST_BUILD },
            // Another app may start ours with any extra, so a published build never reads this one.
            updatePreview = intent.getStringExtra(UPDATE_PREVIEW_EXTRA).takeIf { BuildConfig.TEST_BUILD },
            appVersion = "Tatmain ${BuildConfig.VERSION_NAME}",
            feedbackVersion = "Tatmain ${BuildConfig.VERSION_NAME} · Android ${Build.VERSION.RELEASE}",
            downloads = downloads,
            placeLocator = placeLocator,
            qiblaCompass = AndroidQiblaCompass(this),
            callScheduler = callScheduler,
            calendarNotices = calendarNotices,
            noticeNavigation = noticeNavigation,
            adhanPlayer = (application as QuranApplication).adhanPlayer,
            secondPlayer = secondPlayer,
            // Only the builds for our own phones hold the file (androidApp/build.gradle.kts, localDuas); a release build has no duas section.
            oursDrafts = if (BuildConfig.DEBUG) com.example.quran.core.dua.ours.Drafts.Allowed else com.example.quran.core.dua.ours.Drafts.Refused,
            duasFile = if (BuildConfig.LOCAL_DUAS) assets.open("duas.json").bufferedReader().use { it.readText() } else null,
        )
        // Loading and playback share one route. Returning after Hide must leave the call in the background.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                (application as QuranApplication).adhanPlayer.state.map { it.activePrayer }.distinctUntilChanged().collect {
                    if (it != null && AdhanStatus.hidden != AdhanStatus.generation) noticeNavigation.open(NoticeDestination.ActiveAdhan)
                }
            }
        }
        lifecycleScope.launch { com.example.quran.widget.design.publishPickerPreviews(application as QuranApplication) }
        setContent {
            App(settingsStore, personalData, player, startRoutes, platform, link = link, onLinkHandled = { link = null })
        }
    }

    override fun onPause() {
        AdhanStatus.foreground = false
        super.onPause()
    }

    // Refresh permissions after a visit to Android settings.
    override fun onResume() {
        super.onResume()
        AdhanStatus.foreground = true
        callScheduler.refresh()
        calendarNotices.refresh()
        (application as QuranApplication).timetable.refresh()
        if (Build.VERSION.SDK_INT >= 36) (application as QuranApplication).countdown.refresh()
    }

    // A passage of a dua is heard only while the app is on the screen: it has no notification or lock-screen entry to stop it from, so leaving the screen (another app, the lock) ends it, and the recitation that
    // waited for it goes on. A turn of the phone also stops the activity, and must not end the sound.
    // The widgets are drawn again too: the reader may have read on, or changed the place, the method, the calendar or the theme (nothing happens without a widget).
    override fun onStop() {
        if (!isChangingConfigurations) {
            secondPlayer.stop()
            com.example.quran.widget.redraw.WidgetRedraw.request(this)
            (application as QuranApplication).timetable.refresh()
            if (Build.VERSION.SDK_INT >= 36) (application as QuranApplication).countdown.refresh()
        }
        super.onStop()
    }

    // The app is already open and another app sends a link to it (launch mode singleTask).
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        link = intent.dataString
        if (intent.action == OPEN_NOTICE_ACTION) {
            val route = intent.getStringExtra(START_ROUTE_EXTRA)
            val destination = when (route) {
                "prayer" -> if ((application as QuranApplication).adhanPlayer.state.value.activePrayer != null)
                    NoticeDestination.ActiveAdhan else NoticeDestination.PrayerTimes
                "calendar" -> NoticeDestination.Calendar
                else -> error("A notification opened unsupported route '$route'; expected prayer or calendar")
            }
            noticeNavigation.open(destination)
        }
    }

    // The day it is now in the phone's own time zone, for the reading goal (feature P6). java.time needs Android 8, so the old calendar classes do it.
    private fun localToday(): Long {
        val now = System.currentTimeMillis()
        return EpochDay.of(now, TimeZone.getDefault().getOffset(now).toLong())
    }

    // The system's share sheet with a plain text, to any app that takes text (feature P8).
    private fun shareText(text: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        startActivity(Intent.createChooser(send, null))
    }

    // Android draws the splash before Compose can read the preferences. Keep its per-app override in sync.
    private fun matchLaunchThemeTo(mode: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val nightMode = when (mode) {
            ThemeMode.Light -> UiModeManager.MODE_NIGHT_NO
            ThemeMode.Dark -> UiModeManager.MODE_NIGHT_YES
            ThemeMode.Follow -> UiModeManager.MODE_NIGHT_AUTO // Release the override and follow the device again.
        }
        checkNotNull(getSystemService(UiModeManager::class.java)) { "Android UI mode service unavailable" }
            .setApplicationNightMode(nightMode)
    }

    // Android draws its splash before the app can read the settings. From Android 13 it keeps the style named here for the next start, so the drop
    // stands on the reader's own page and the loading screen takes over on the same colours (Design/Navigation/loading_Screen.md).
    private fun matchSplashTo(launch: com.example.quran.core.settings.LaunchTheme) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val name = when (launch) {
            is com.example.quran.core.settings.LaunchTheme.Chosen -> "Splash_${launch.theme.name}"
            is com.example.quran.core.settings.LaunchTheme.Follow -> "Splash_Follow_${launch.light.name}_${launch.dark.name}"
        }
        // The resources live under the build's namespace, not the application id, so the package is asked of a style we know.
        // A name built at run time is invisible to the release build's resource shrinker: res/raw/keep_splash.xml keeps the styles.
        val style = resources.getIdentifier(name, "style", resources.getResourcePackageName(R.style.Theme_Tatmain))
        check(style != 0) { "No splash style $name in splash_themes.xml; run SplashThemesTest and copy the files it writes" }
        splashScreen.setSplashScreenTheme(style)
    }

    // The window flag that keeps the screen on while the reader is open (feature R13). It goes away with the reader, so the phone sleeps as usual elsewhere.
    private fun keepScreenOn(on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    // What the app last said about the bars; null until the saved theme is known.
    private var barsAreDark: Pair<Boolean, Boolean>? = null

    // The first enableEdgeToEdge() of onCreate leaves a hidden view in the window that repeats that first call after every configuration change (androidx.activity 1.13), and a new theme is one
    // (matchLaunchThemeTo). It would bring back the white scrim under the three buttons on a light page, so ours is set again right after it.
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        window.decorView.post { barsAreDark?.let { (status, navigation) -> matchSystemBarsTo(status, navigation) } }
    }

    // Edge to edge with transparent bars, and icons that are light on a dark theme and dark on a light one.
    // The theme decides, not the system setting, because the reader can pick a dark theme in a light system.
    private fun matchSystemBarsTo(isDark: Boolean, navigationIsDark: Boolean) {
        barsAreDark = isDark to navigationIsDark
        enableEdgeToEdge(statusBarStyle = barStyle(isDark), navigationBarStyle = barStyle(navigationIsDark))
    }

    private fun barStyle(isDark: Boolean): SystemBarStyle =
        if (isDark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
}
