package com.example.quran

import com.example.quran.feature.home.rememberHomeSlides
import com.example.quran.core.home.HomeContent
import com.example.quran.navigation.AdhanPage
import com.example.quran.feature.surahsheet.SurahSheet
import com.example.quran.feature.surahsheet.SurahDoor
import com.example.quran.core.design.glass.LocalBackdropBlur
import com.example.quran.core.model.SurahInfo
import com.example.quran.core.design.scene.window.SceneView
import com.example.quran.entries.home.rememberHomeMoment
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.LocalReciterPictures
import com.example.quran.core.audio.ReciterPictures
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigationevent.NavigationEventInfo
import com.example.quran.feature.settings.about.news.HomeNotice
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.layout.InterfaceLayoutDirection
import com.example.quran.core.scene.painted.LocalPainted
import com.example.quran.core.scene.painted.readyPlaces
import com.example.quran.core.scene.painted.rememberPainted
import com.example.quran.core.scene.web.LocalPlaces
import com.example.quran.core.scene.web.rememberPlaces
import com.example.quran.core.design.feedback.rememberGatedHaptics
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.LocalBarLift
import com.example.quran.core.design.theme.LocalFullScreenClaims
import com.example.quran.core.design.theme.LocalBarStandSink
import com.example.quran.core.design.theme.LocalSystemBarsOverride
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.components.loading.LoadingScreen
import com.example.quran.core.design.components.loading.LocalBismillah
import com.example.quran.core.design.components.loading.LocalReadingLoader
import com.example.quran.core.design.components.loading.ReadingLoaderBar
import com.example.quran.core.download.ReadingLoad
import com.example.quran.navigation.DownloadsPage
import com.example.quran.navigation.HomePage
import com.example.quran.navigation.PrayerMethodPage
import com.example.quran.navigation.PrayerMonthPage
import com.example.quran.navigation.PrayerPlacePage
import com.example.quran.navigation.PrayerSettingsPage
import com.example.quran.navigation.PrayerTimesPage
import com.example.quran.navigation.QiblaPage
import com.example.quran.navigation.Reader
import com.example.quran.navigation.Welcome
import kotlinx.coroutines.flow.map
import com.example.quran.core.design.typography.LocalArabicSamples
import com.example.quran.core.design.typography.rememberArabicSamples
import com.example.quran.core.design.typography.LatinFont
import com.example.quran.core.design.typography.family
import com.example.quran.core.design.typography.wordsFamily
import com.example.quran.core.design.typography.quranTypography
import com.example.quran.core.design.typography.translationFace
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranTextState
import com.example.quran.core.personal.PersonalData
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.themeMode
import com.example.quran.core.settings.translation.LocalTranslationSizeChoices
import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.design.components.pages.SheetHost
import com.example.quran.entries.dua.SecondPlayerStaysOnTheDuaPage
import com.example.quran.entries.rememberScreenWiring
import com.example.quran.feature.player.FollowPosition
import com.example.quran.feature.player.PlayerBarHost
import com.example.quran.core.design.marks.ReciterPortrait
import com.example.quran.entries.player.PlayerAyahLens
import com.example.quran.feature.player.PlayerFollowsReciter
import com.example.quran.feature.player.PlayerFollowsSettings
import com.example.quran.feature.player.PlayerSheetContent
import com.example.quran.feature.player.readerPlace
import com.example.quran.feature.player.sheet.OPEN_IN_READER
import com.example.quran.feature.prayer.call.KeepCallsSet
import com.example.quran.navigation.NavigationRequest
import com.example.quran.navigation.NavigationRequests
import com.example.quran.navigation.Route
import com.example.quran.navigation.Screens
import com.example.quran.navigation.rememberAppBackStack
import com.example.quran.navigation.routesAfterLaunch
import com.example.quran.viewmodel.AppViewModel
import com.example.quran.core.app.AppState
import com.example.quran.core.fonts.LocalDownloadedFonts
import com.example.quran.core.fonts.FontSnapshot
import com.example.quran.core.design.components.fonts.FontDownloadsHost
import com.example.quran.core.design.components.fonts.FontRecoveryScreen

/**
 * The whole app: loads the Quran and the saved choices (the settings in [settingsStore], the reader's own data in [personalData]), applies the reader's theme and font, and shows the
 * screen on top of the back stack, with the [player] bar under it while something is loaded. It opens where the reader stopped last time, with the main menu under it, and on
 * the main menu itself before the first reading, unless [startRoutes] says otherwise, which only the development aid in StartRoute.kt does.
 *
 * What the device brings (sharing, the backup file, downloads, the clock, the call to prayer and more) is in [platform], see [PlatformServices].
 * [link] is a link from outside that the app was asked to open (see [parseReaderLink]); [onLinkHandled] is told when it has been taken in, so it is not opened twice.
 * [layoutDirection] is the direction of the layout of the interface, left to right while the interface is English only ([InterfaceLayoutDirection]); only the offscreen driver gives another, to look at a mirrored layout.
 */
@Composable
fun App(
    settingsStore: SettingsStore,
    personalData: PersonalData,
    player: PlaybackController,
    startRoutes: List<Route>? = null,
    platform: PlatformServices = PlatformServices(),
    link: String? = null,
    onLinkHandled: () -> Unit = {},
    layoutDirection: LayoutDirection = InterfaceLayoutDirection,
) {
    val viewModel = viewModel { AppViewModel(settingsStore, personalData, platform.downloads, platform.quranTextStore) }
    val state by viewModel.state.collectAsState()
    val fonts by viewModel.fonts.state.collectAsState()

    // The reader's own choices dress the app as soon as they are read, the splash included. In the first moments before that nothing is known and the system's light or dark setting decides.
    val shown = state
    val chosen = when (shown) {
        is AppState.Ready -> shown.settings
        is AppState.Loading -> shown.settings
    }
    // Report only a loaded choice. Publishing a temporary Follow here would erase the next launch’s dark mode.
    chosen?.themeMode?.let { mode ->
        LaunchedEffect(platform, mode) { platform.onThemeMode(mode) }
    }
    chosen?.launchTheme?.let { launch ->
        LaunchedEffect(platform, launch) { platform.onLaunchTheme(launch) }
    }
    val settings = chosen ?: ReadingSettings()
    CompositionLocalProvider(LocalDownloadedFonts provides fonts, LocalTranslationSizeChoices provides viewModel.translationSizes) {
        // The normal font check belongs to the loading screen. Only a verified missing choice needs recovery.
        val needsRecovery = fonts.checked && fonts.missing(settings).isNotEmpty()
        // Only the explicitly labelled recovery page uses these bundled faces. No reading content enters this branch.
        val typography = if (needsRecovery) settings.copy(interfaceFont = LatinFont.Figtree, translationFont = LatinFont.System).typography() else settings.typography()
        val theme = settings.themeFor(platform.systemIsDark())
        val colors = theme.colors
        // A screen that is drawn over a background of its own (the home's sky) can say its brightness instead of the theme's, for as long as it is shown.
        var screenIsDark by remember { mutableStateOf<Boolean?>(null) }
        val barsAreOverDark = screenIsDark ?: colors.isDark
        LaunchedEffect(barsAreOverDark) { platform.onThemeBrightness(barsAreOverDark) }

        QuranTheme(theme, typography) {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection, LocalSystemReducesMotion provides platform.systemReducesMotion(), LocalHapticFeedback provides rememberGatedHaptics(settings.touchFeedback), LocalSystemBarsOverride provides { screenIsDark = it }, LocalBackdropBlur provides platform.blursBackdrop) {
                FontDownloadsHost((state as? AppState.Ready)?.downloads, viewModel.reading::update) {
                    if (needsRecovery) FontRecoveryScreen(settings, fonts, (state as? AppState.Ready)?.let { viewModel.reading::update }, opening = state !is AppState.Ready)
                    else AppContent(state, viewModel, platform, player, startRoutes, link, onLinkHandled)
                }
            }
        }
    }
}

// The app and desktop previews share the same serif for titles and figures, whatever face the reader chose for the interface.
@Composable
fun ReadingSettings.typography() =
    quranTypography(
        arabicFont.family(), arabicSize, translationSize, translationFace(translationId, translationFont), lineSpacing, interfaceFont.family(), voiceFont = LatinFont.Newsreader.family(),
        wordsFont = arabicFont.wordsFamily(), madaniFont = arabicFont.madani.family(), arabicEndsAyah = arabicFont.script.endsAyah,
    )

/**
 * The splash on its own, dressed with the saved choices of [settings] as the app dresses it once they are read. The offscreen driver cannot hold the app in its loading state, so it shows this to photograph
 * what every reader sees first (`splash: on`, see desktop_Setup.md).
 */
@Composable
fun SplashPreview(settings: ReadingSettings, platform: PlatformServices) {
    val fonts = LocalDownloadedFonts.current
    val missing = fonts.missing(settings).isNotEmpty()
    QuranTheme(settings.themeFor(platform.systemIsDark()), typography = (if (missing) settings.copy(interfaceFont = LatinFont.Figtree, translationFont = LatinFont.System) else settings).typography()) {
        CompositionLocalProvider(LocalSystemReducesMotion provides platform.systemReducesMotion()) {
            if (missing) FontRecoveryScreen(settings, FontSnapshot(checked = true, problems = fonts.missing(settings).associateWith { "This splash preview has no installed copy of the selected font." }), null) else LoadingScreen()
        }
    }
}

/**
 * The bar of the first-run loader on its own, over the page, in moments of the first start that the driver cannot hold (`loader: checking`, or every moment one under the other with
 * `loader: all`, see desktop_Setup.md): the steps pass in milliseconds on a fast line. It is the same bar the app shows, with a loader that stands still.
 */
@Composable
fun LoaderPreview(loads: List<com.example.quran.core.download.ReadingLoad>, settings: ReadingSettings, platform: PlatformServices) {
    QuranTheme(settings.themeFor(platform.systemIsDark()), settings.typography()) {
        CompositionLocalProvider(LocalSystemReducesMotion provides platform.systemReducesMotion()) {
            Column(Modifier.fillMaxSize().background(QuranTheme.colors.background)) {
                Box(Modifier.weight(1f))
                loads.forEachIndexed { index, load ->
                    ReadingLoaderBar(com.example.quran.core.download.ReadingLoader(kotlinx.coroutines.flow.MutableStateFlow(load)) { }, onOpenDownloads = { }, hidden = false, aboveSystemBar = index == loads.lastIndex)
                }
            }
        }
    }
}

// The splash while the Quran loads, then the app: the splash gives way with a fade (at once when less motion is asked for).
@Composable
private fun AppContent(state: AppState, viewModel: AppViewModel, platform: PlatformServices, player: PlaybackController, startRoutes: List<Route>?, link: String?, onLinkHandled: () -> Unit) {
    // The list of the pictures of the reciters is a few lines, read at launch. Until it is read every reciter shows its mark.
    // Read again when the first list of faces arrives from our server (ReciterFacesUpdate), so the faces show without a restart.
    val facesRevision by viewModel.facesRevision.collectAsState()
    val reciterPictures by produceState(ReciterPictures.None, facesRevision) { value = ReciterPictures.load(platform.downloads?.store) }
    // Keep an opaque surface behind fading pages even when the window and the reader's theme differ.
    Crossfade(
        targetState = state is AppState.Ready,
        modifier = Modifier.fillMaxSize().background(QuranTheme.colors.background),
        animationSpec = motionSpec(),
    ) { ready ->
        if (ready) ReadyApp(state as AppState.Ready, viewModel, platform, player, startRoutes, link, onLinkHandled, reciterPictures) else LoadingScreen()
    }
}

// The screens with the player bar under them and the full player over them, once the Quran and the saved choices are read.
@Composable
private fun ReadyApp(state: AppState.Ready, viewModel: AppViewModel, platform: PlatformServices, player: PlaybackController, startRoutes: List<Route>?, link: String?, onLinkHandled: () -> Unit, reciterPictures: ReciterPictures) {
    // Once the Quran text is here every loading banner shows the Bismillah as the text of the chosen script has it, ayah 1:1 exactly as imported. Until then the banners say the word in our own letters and the Arabic styles have no sample.
    val quran = (state.text as? QuranTextState.Available)?.quran
    // The painted landscapes are ready with their packs; their images are read only where a picture draws them.
    val painted = rememberPainted(state.downloads, platform.downloads?.store)
    val places = rememberPlaces(state.downloads)
    CompositionLocalProvider(LocalPainted provides painted, LocalPlaces provides places, LocalBismillah provides quran?.bismillah, LocalReciterPictures provides reciterPictures, LocalArabicSamples provides quran?.let { rememberArabicSamples(it) }, LocalReadingLoader provides viewModel.readingLoader) {
        val playerState by player.state.collectAsState()
        FollowPosition(playerState, player::followPosition)
        PlayerFollowsReciter(state.settings.reciter, state.metadata, player)
        PlayerFollowsSettings(state.settings, state.metadata, player)
        NoticesFollowChoices(viewModel, platform, state.downloads)
        val adhanChoices by viewModel.call.state.collectAsState()
        val savedAdhanChoices by viewModel.call.saved.collectAsState()
        com.example.quran.feature.prayer.call.voices.ProtectAdhan(adhanChoices, savedAdhanChoices, state.downloads, platform.adhanPlayer)
        var playerSheetOpen by remember { mutableStateOf(false) }
        // The player's "Go to a surah" changes the sheet over to the one for moving between surahs; every opening of the sheet starts at the player again.
        var choosingSurah by remember { mutableStateOf(false) }
        // The player sheet and a link from outside cannot open a page themselves, the back stack is in the screens: they ask and the screens do it.
        val requests = remember { NavigationRequests() }
        LaunchedEffect(platform.noticeNavigation, requests) {
            platform.noticeNavigation?.incoming?.collect {
                playerSheetOpen = false
                requests.ask(NavigationRequest.Notice(it))
            }
        }
        LaunchedEffect(link) {
            val text = link ?: return@LaunchedEffect
            requests.ask(NavigationRequest.Link(text))
            onLinkHandled()
        }
        val backStack = rememberAppBackStack(startRoutes ?: routesAfterLaunch(state.lastPosition, state.firstRun))
        SecondPlayerStaysOnTheDuaPage(platform.secondPlayer, backStack.lastOrNull())
        val actions = remember(viewModel) { viewModel.actions() }
        val homeSlides = rememberHomeSlides()
        val wiring = rememberScreenWiring(state, viewModel, actions, platform, player, playerState, backStack, homeSlides)
        // With a bar below, the bar itself sits above the system navigation bar, so the screen above must not. The first-install bar stands above the player.
        // The Home entry also hosts pages that follow a swipe. Once one covers the home, treat it like its standalone page.
        val slide = homeSlides.slide.takeIf { backStack.lastOrNull() == HomePage }
        // The home stays the home until its page covers it whole: the player bar keeps floating over it while the page slides, so nothing on the home moves (owner, 2026-12-11, 2026-12-18).
        // Derived, so the app recomposes when the page covers the home or leaves it, not on every frame of the slide.
        val homeCovered by remember(homeSlides) { derivedStateOf { homeSlides.slide?.fullSize == true && homeSlides.progress >= 1f } }
        val onHome = backStack.lastOrNull() == HomePage && !(slide != null && homeCovered)
        val testingAdhan = platform.adhanPlayer?.let { audio ->
            remember(audio) { audio.state.map { it.testing } }.collectAsState(audio.state.value.testing).value
        } == true
        val onCall = testingAdhan || backStack.lastOrNull() is AdhanPage
        // A call, or a screen that claims the whole window (the full-screen adhan player), hides the bars that belong to the pages under it.
        val fullScreenClaims = remember { mutableIntStateOf(0) }
        val fullScreen = onCall || fullScreenClaims.intValue > 0
        val playerShown = !fullScreen && playerState !is PlayerState.Idle
        // Place search and prayer times work offline. A reading download error here looks like the place failed to save.
        // Leave the download running and show its status again when the reader leaves this flow.
        val hideReadingBar = fullScreen || (slide?.fullSize == true && slide.content == HomeContent.Prayer) || when (backStack.lastOrNull()) {
            Welcome, QiblaPage, PrayerTimesPage, PrayerPlacePage, PrayerSettingsPage, PrayerMethodPage, PrayerMonthPage -> true
            else -> false
        }
        LaunchedEffect(viewModel) {
            if (platform.feedbackVersion != null) viewModel.feedback.claim(platform.today(), onHome = false)
        }
        val loaderActive by remember(viewModel) { viewModel.readingLoader.load.map { it !is ReadingLoad.Quiet } }.collectAsState(false)
        val loaderShown = loaderActive && !hideReadingBar
        // On the home the bar floats over its picture (PlayerBarPlace); everywhere else it takes its own room under the screens.
        val barPlace = rememberPlayerBarPlace(onHome = onHome, barShown = playerShown && !loaderShown, behindPage = slide?.fullSize == true)
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).then(if ((playerShown && !barPlace.floating) || loaderShown) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier)) {
                    CompositionLocalProvider(LocalBarStandSink provides barPlace.sink, LocalBarLift provides barPlace.lift, LocalFullScreenClaims provides fullScreenClaims) { Screens(wiring, backStack, requests, testingAdhan) }
                }
                ReadingLoaderBar(viewModel.readingLoader, onOpenDownloads = { wiring.value.open(DownloadsPage) }, hidden = hideReadingBar, aboveSystemBar = !playerShown)
                barPlace.Reserve()
            }
            val showPlayingInReader = { place: AyahRef ->
                playerSheetOpen = false
                requests.ask(NavigationRequest.ReaderAtAyah(place))
            }
            val openPlayer = {
                choosingSurah = false
                playerSheetOpen = true
            }
            val inReader = backStack.lastOrNull() is Reader
            // A bar that is not drawn leaves no room behind it either.
            LaunchedEffect(fullScreen) { if (fullScreen) barPlace.height.intValue = 0 }
            if (!fullScreen) PlayerBarHost(
                playerState, { surah -> state.metadata.surah(surah).transliteratedName }, { reciter -> ReciterPortrait(reciter, 40.dp, round = true) }, player,
                selector = state.settings.quickSelector,
                onOpen = openPlayer,
                onOpenReader = if (onHome) showPlayingInReader else null,
                modifier = Modifier.align(Alignment.BottomCenter).onSizeChanged { barPlace.height.intValue = it.height }, onStand = barPlace.standForBar,
            )
            val pullUp = (playerState as? PlayerState.Playing)?.takeUnless { choosingSurah || inReader }?.let { playing -> OPEN_IN_READER to { showPlayingInReader(playing.readerPlace()) } }
            val showAllSurahs = {
                playerSheetOpen = false
                requests.ask(NavigationRequest.AllSurahs)
            }
            // Going on to another surah starts it in the chosen voice and shows it in the reader.
            val playSurah = { surah: SurahInfo ->
                player.playFrom(state.settings.reciter, surah.number, surah.transliteratedName, 1, surah.ayahCount)
                requests.ask(NavigationRequest.ReaderAt(surah.number))
            }
            if (platform.feedbackVersion != null) {
                HomeNotice(
                    eligible = onHome && slide == null && !playerShown && !loaderShown && link == null,
                    latest = { platform.updatePreview ?: platform.githubVersion?.let { viewModel.availableUpdate(it, platform.today()) } },
                    markShown = viewModel.updates::markShown,
                    claim = { viewModel.feedback.claim(platform.today(), onHome = true) },
                    onOpen = { wiring.value.open(com.example.quran.navigation.AppNews) },
                )
            }
            SheetHost(visible = playerSheetOpen && playerState is PlayerState.Playing, onDismiss = { playerSheetOpen = false }, onPullUp = pullUp) {
                val playing = playerState as? PlayerState.Playing
                if (choosingSurah && playing != null) {
                    // Back leaves the list of surahs for the player, as it leaves a page of a door; without this it would go to the screen under the sheet and leave the sheet open.
                    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = true, onBackCompleted = { choosingSurah = false })
                    SurahSheet(
                        metadata = state.metadata,
                        current = playing.ayah.surah,
                        door = SurahDoor.Player,
                        // Back to the player, which now plays the chosen surah.
                        onChoose = { surah ->
                            playSurah(surah)
                            choosingSurah = false
                        },
                        onAllSurahs = showAllSurahs,
                    )
                } else {
                    // The head of the player stands on the home's own picture at this hour (owner, 2026-12-05): one library of scenes for every screen that shows one. Made only while the sheet is open.
                    val homeMoment = rememberHomeMoment(wiring.value.prayer, wiring.value.calendar)
                    // A chosen picture that is not on the phone yet shows the starting scene, as on the home.
                    val homeScene = SceneView.of(wiring.value.home.settings.drawableWith(readyPlaces()).scene, homeMoment.sky)
                    PlayerSheetContent(
                        state = playerState,
                        metadata = state.metadata,
                        player = player,
                        settings = state.settings,
                        onChangeSettings = actions.changeSettings,
                        reciterMark = { reciter, side -> ReciterPortrait(reciter, side) },
                        // The ayat around the one that is recited are drawn here, where the player and the reader meet: the features never import each other.
                        ayahLens = if (inReader) null else { ayah, onNow -> PlayerAyahLens(state, ayah, onNow) },
                        onShowInReader = showPlayingInReader,
                        onGoToSurah = playSurah,
                        onGoToASurah = { choosingSurah = true },
                        onOpenReciters = {
                            playerSheetOpen = false
                            requests.ask(NavigationRequest.Reciters)
                        },
                        onClose = { playerSheetOpen = false },
                        homeScene = homeScene,
                    )
                }
            }
        }
    }
}

// The notices on the phone follow the choices. Only once they are read (the Ready branch of the app): before that the defaults have no place, and the notices that are set would be taken away for nothing.
@Composable
private fun NoticesFollowChoices(viewModel: AppViewModel, platform: PlatformServices, downloads: com.example.quran.core.download.install.DownloadCenter?) {
    val scheduler = platform.callScheduler ?: return
    val prayerSettings by viewModel.prayer.state.collectAsState()
    val callSettings by viewModel.call.state.collectAsState()
    val available = downloads?.states?.collectAsState()
    val selected = callSettings.voiceIds
    val voices by remember(available, selected) {
        androidx.compose.runtime.derivedStateOf {
            selected.values.filter { available?.value?.get("adhan:$it") == com.example.quran.core.download.model.PackState.Ready }.toSet()
        }
    }
    KeepCallsSet(prayerSettings, callSettings, scheduler, platform.zonedClock, voices)
}
