package com.example.quran

import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.Reciters
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.ThemeMode
import com.example.quran.core.audio.SecondPlayer
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.download.DownloadSupport
import com.example.quran.core.personal.PersonalData
import com.example.quran.core.prayer.call.CallScheduler
import com.example.quran.core.prayer.place.PlaceLocator
import com.example.quran.core.prayer.qibla.QiblaCompass
import com.example.quran.feature.personal.backup.BackupFiles
import com.example.quran.feature.reader.share.ImageSharer
import com.example.quran.core.personal.createJvmPersonalData
import com.example.quran.feature.surahlist.SURAH_SEARCH_HINT
import com.example.quran.testing.ReadingText
import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.time.ZonedClock
import com.example.quran.core.time.deviceZonedClock
import com.example.quran.navigation.HomePage
import com.example.quran.navigation.MainMenu
import com.example.quran.navigation.Route
import com.example.quran.navigation.SurahList
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.assertEquals

/**
 * The base of the flow tests: runs the whole app headless, on a phone-sized screen, with no real input, and has the
 * helpers that look at names, numbers and screen titles only, never at Quran text, so a failure cannot print any.
 * The player is a [PlaybackController] over a silent fake engine unless the test brings its own.
 */
@org.junit.experimental.categories.Category(com.example.quran.testing.UiTests::class)
@OptIn(ExperimentalTestApi::class)
open class FlowTest {
    // A store of a reader who has been here before: the first-run page was seen, so the app opens on the list as the tests expect.
    // A test of the first run itself asks for [firstRun].
    protected fun newStore(firstRun: Boolean = false): SettingsStore {
        val file = File.createTempFile("flow", ".preferences_pb").apply { delete(); deleteOnExit() }
        val store = SettingsStore(PreferenceDataStoreFactory.create(produceFile = { file }))
        if (!firstRun) runBlocking { store.saveWelcomed() }
        return store
    }

    // Tests that count files or assert engine indexes need one file per ayah, regardless of the app default.
    protected val perAyahVoice = Reciters.Sudais

    protected fun perAyahStore(settings: ReadingSettings = ReadingSettings()) = newStore().also {
        runBlocking { it.saveSettings(settings.copy(reciterId = perAyahVoice.id)) }
    }

    // Desktop key events do not reach the system Back handlers. Use the same dispatcher as the app.
    private val backInput = object : NavigationEventInput() {
        fun press() = dispatchOnBackCompleted()
    }

    protected fun SkikoComposeUiTest.systemBack() = runOnIdle { backInput.press() }

    // The reader's own data of this test, in memory: a new one for every test, because the test class is made again for each test.
    protected val personalData: PersonalData = createJvmPersonalData()

    // Runs the app on a phone-sized screen until the Quran is loaded, which is when [ready] (a text or a description that the first screen shows) is on screen.
    // Without [ready] it is the sign of one of the three places a test usually starts at: the title of the All surahs page, or the gear of the main menu and of the reader.
    // The tests start on the All surahs page with the main menu under it, because most of them begin at the list of surahs. A test of the launch itself
    // passes [startRoutes] = null, and the app then opens as it does for a reader.
    protected fun runApp(
        store: SettingsStore,
        ready: String? = null,
        startRoutes: List<Route>? = ALL_SURAHS_PAGE,
        systemDark: Boolean = false,
        // The app as on a phone with animations turned off: a flow asks what happens and not how it moves, and every frame of a sheet that slides in is drawn on the processor. A test of a motion
        // itself passes false.
        reducedMotion: Boolean = true,
        onThemeBrightness: (Boolean) -> Unit = {},
        onThemeMode: (ThemeMode) -> Unit = {},
        player: PlaybackController = PlaybackController(FakeAudioEngine(), FakeAudioLibrary(surahs = setOf(1, 2, 18))),
        shareText: ((String) -> Unit)? = null,
        shareImage: ImageSharer? = null,
        backupFiles: BackupFiles? = null,
        link: String? = null,
        keepScreenOn: (Boolean) -> Unit = {},
        downloads: DownloadSupport? = null,
        // The app does not carry the Quran text: it is installed before the test from the held files (ReadingText), into the store of [downloads] or into one that all tests read. A test of the first run
        // itself passes false and brings a store without it.
        textInstalled: Boolean = true,
        haptic: HapticFeedback? = null,
        uriHandler: UriHandler? = null,
        zonedClock: ZonedClock = deviceZonedClock(),
        placeLocator: PlaceLocator? = null,
        qiblaCompass: QiblaCompass? = null,
        callScheduler: CallScheduler? = null,
        duasFile: String? = null,
        // The second player of a dua heard beside the recitation: a test that listens to a dua hands in one made of two fake engines; the others have none and the page offers no Listen.
        secondPlayer: SecondPlayer? = null,
        appIcons: com.example.quran.core.settings.AppIcons? = null,
        flow: SkikoComposeUiTest.() -> Unit,
    ) {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        if (downloads != null && textInstalled) ReadingText.install(downloads.store)
        val platform = PlatformServices(
            appIcons = appIcons,
            onThemeBrightness = { isDark, _ -> onThemeBrightness(isDark) },
            onThemeMode = onThemeMode,
            systemIsDark = { systemDark },
            systemReducesMotion = { reducedMotion },
            shareText = shareText,
            shareImage = shareImage,
            backupFiles = backupFiles,
            keepScreenOn = keepScreenOn,
            downloads = downloads,
            quranTextStore = if (downloads == null) ReadingText.shared else null,
            zonedClock = zonedClock,
            placeLocator = placeLocator,
            qiblaCompass = qiblaCompass,
            callScheduler = callScheduler,
            duasFile = duasFile,
            secondPlayer = secondPlayer,
        )
        runSkikoComposeUiTest(size = Size(824f, 1784f), density = Density(2f), effectContext = if (reducedMotion) NoMotion else EmptyCoroutineContext) {
            setContent {
                val dispatcher = checkNotNull(LocalNavigationEventDispatcherOwner.current) {
                    "The test scene needs a navigation dispatcher to deliver Back to the active screen"
                }.navigationEventDispatcher
                androidx.compose.runtime.DisposableEffect(dispatcher) {
                    dispatcher.addInput(backInput)
                    onDispose { dispatcher.removeInput(backInput) }
                }
                // A check can listen for the light ticks: the one it is given stands in for the phone's.
                val feedback = haptic ?: LocalHapticFeedback.current
                // Likewise the links: a check hands in its own opener, so that no real app (a browser, an email app) opens on the machine that runs it.
                val links = uriHandler ?: LocalUriHandler.current
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalHapticFeedback provides feedback, LocalUriHandler provides links) { App(store, personalData, player, startRoutes, platform, link = link) }
            }
            val signs = ready?.let(::listOf) ?: READY_SIGNS
            waitUntil(timeoutMillis = LOAD_TIMEOUT_MILLIS) { signs.any { onAllNodesWithText(it).isNotEmpty() || onAllNodesWithContentDescription(it).isNotEmpty() } }
            flow()
        }
    }

    protected fun SkikoComposeUiTest.onAllNodesWithText(text: String, substring: Boolean = false) =
        onAllNodes(androidx.compose.ui.test.hasText(text, substring = substring)).fetchSemanticsNodes()

    protected fun SkikoComposeUiTest.onAllNodesWithContentDescription(text: String, substring: Boolean = false) =
        onAllNodes(androidx.compose.ui.test.hasContentDescription(text, substring = substring)).fetchSemanticsNodes()

    protected fun SkikoComposeUiTest.assertShown(text: String, substring: Boolean = false) {
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText(text, substring).isNotEmpty() }
    }

    // For buttons, which have a description and no text.
    protected fun SkikoComposeUiTest.assertDescribed(description: String, substring: Boolean = false) {
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription(description, substring).isNotEmpty() }
    }

    protected fun SkikoComposeUiTest.assertNotDescribed(description: String, substring: Boolean = false) {
        assertEquals(0, onAllNodesWithContentDescription(description, substring).size, "'$description' should not be on screen")
    }

    protected fun SkikoComposeUiTest.assertMissing(text: String, substring: Boolean = false) {
        assertEquals(0, onAllNodesWithText(text, substring).size, "'$text' should not be on screen")
    }

    // The All surahs page is known by its search field: its title is also the name of the row and the buttons that open it, so the title cannot tell it from them.
    protected fun SkikoComposeUiTest.assertOnAllSurahs() = assertDescribed(SURAH_SEARCH_HINT)

    // The search of the All surahs page opens from its door, which says what the field says. On an open search a tap on the field only focuses it.
    protected fun SkikoComposeUiTest.openSurahSearch() {
        onNode(androidx.compose.ui.test.hasContentDescription(SURAH_SEARCH_HINT)).performClick()
        waitForIdle()
    }

    protected fun SkikoComposeUiTest.searchSurahs(typed: String) {
        openSurahSearch()
        onNode(androidx.compose.ui.test.hasContentDescription(SURAH_SEARCH_HINT)).performTextInput(typed)
    }

    // From a page that was opened from the main menu back to it. The main menu is known by the row that opens the All surahs page, once that page has gone.
    protected fun SkikoComposeUiTest.backToMainMenu() {
        onNode(androidx.compose.ui.test.hasContentDescription("Back")).performClick()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText(SharedPagesText.allSurahs).isNotEmpty() && onAllNodesWithContentDescription(SURAH_SEARCH_HINT).isEmpty() }
    }

    // From the All surahs page to the settings page: back to the main menu and through its gear. The settings page is known by its last group.
    protected fun SkikoComposeUiTest.openSettingsFromAllSurahs() {
        backToMainMenu()
        onNode(androidx.compose.ui.test.hasContentDescription("Settings")).performClick()
        assertShown("About")
    }

    /** Goes past the first question of the app, which language, with the one that is selected. */
    protected fun SkikoComposeUiTest.passLanguage() {
        assertShown("Choose your language")
        onNodeWithText("Continue").performClick()
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Choose your language").isEmpty() && onAllNodesWithText("Skip").isNotEmpty() }
    }

    // What Android hands to Compose when the animations of the phone are off: every animation ends with its first frame.
    private object NoMotion : MotionDurationScale {
        override val scaleFactor = 0f
    }

    protected companion object {
        /** The All surahs page over the page of all features and the home, where a test starts unless it says otherwise. */
        val ALL_SURAHS_PAGE: List<Route> = listOf(HomePage, MainMenu, SurahList)

        /** The title of the All surahs page, and the gear of the main menu and of the reader. */
        val READY_SIGNS = listOf(SharedPagesText.allSurahs, "Settings")
        const val LOAD_TIMEOUT_MILLIS = 60_000L
        const val FLOW_TIMEOUT_MILLIS = 15_000L
    }
}
