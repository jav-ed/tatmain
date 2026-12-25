package com.example.quran

import com.example.quran.core.language.InterfaceLanguages
import com.example.quran.core.language.Words
import com.example.quran.feature.home.rememberHomeSlides
import com.example.quran.core.home.HomeContent
import com.example.quran.navigation.AdhanPage
import com.example.quran.core.design.glass.LocalBackdropBlur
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
import com.example.quran.feature.settings.about.news.HomeNotice
import com.example.quran.core.design.layout.interfaceDirection
import com.example.quran.core.scene.painted.LocalPainted
import com.example.quran.core.scene.painted.rememberPainted
import com.example.quran.core.scene.web.LocalPlaces
import com.example.quran.core.scene.web.rememberPlaces
import com.example.quran.core.design.feedback.rememberGatedHaptics
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.LocalBarLift
import com.example.quran.core.design.theme.LocalFullScreenClaims
import com.example.quran.core.design.theme.LocalBarStands
import com.example.quran.core.design.theme.LocalSystemBarsClaims
import com.example.quran.core.design.theme.SystemBarsClaims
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
import com.example.quran.core.design.typography.typography
import com.example.quran.core.model.text.QuranTextState
import com.example.quran.core.personal.PersonalData
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.themeMode
import com.example.quran.core.settings.translation.LocalTranslationSizeChoices
import com.example.quran.core.settings.SettingsStore
import com.example.quran.entries.dua.SecondPlayerStaysOnTheDuaPage
import com.example.quran.entries.rememberScreenWiring
import com.example.quran.feature.player.FollowPosition
import com.example.quran.feature.player.PlayerBarHost
import com.example.quran.core.design.marks.ReciterPortrait
import com.example.quran.feature.player.PlayerFollowsReciter
import com.example.quran.feature.player.PlayerFollowsSettings
import com.example.quran.feature.player.PlayerRemembers
import com.example.quran.navigation.NavigationRequest
import com.example.quran.navigation.NavigationRequests
import com.example.quran.navigation.Route
import com.example.quran.navigation.Screens
import com.example.quran.navigation.rememberAppBackStack
import com.example.quran.navigation.routesAfterLaunch
import com.example.quran.viewmodel.AppViewModel
import com.example.quran.core.app.AppState
import com.example.quran.core.fonts.LocalDownloadedFonts
import com.example.quran.core.design.components.fonts.FontDownloadsHost
import com.example.quran.core.design.components.fonts.FontRecoveryScreen

/**
 * The whole app: loads the Quran and the saved choices (the settings in [settingsStore], the reader's own data in [personalData]), applies the reader's theme and font, and shows the
 * screen on top of the back stack, with the [player] bar under it while something is loaded. It opens where the reader stopped last time, with the main menu under it, and on
 * the main menu itself before the first reading, unless [startRoutes] says otherwise, which only the development aid in StartRoute.kt does.
 *
 * What the device brings (sharing, the backup file, downloads, the clock, the call to prayer and more) is in [platform], see [PlatformServices].
 * [link] is a link from outside that the app was asked to open (see [parseReaderLink]); [onLinkHandled] is told when it has been taken in, so it is not opened twice.
 * [layoutDirection] is given only by the offscreen driver, to look at a mirrored layout; with none the layout runs the way of the language the app speaks ([interfaceDirection]).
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
    layoutDirection: LayoutDirection? = null,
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
    // The view model speaks the saved language before the first words are shown; from then on the choice in the settings, and a phone that changes its language, are followed here.
    if (chosen != null) LaunchedEffect(chosen.interfaceLanguage, InterfaceLanguages.phoneTag) { Words.speak(chosen.interfaceLanguage ?: InterfaceLanguages.forPhone) }
    LaunchedEffect(platform, Words.language) { platform.onInterfaceLanguage(Words.language) }
    val settings = chosen ?: ReadingSettings()
    CompositionLocalProvider(LocalDownloadedFonts provides fonts, LocalTranslationSizeChoices provides viewModel.translationSizes) {
        // The normal font check belongs to the loading screen. Only a verified missing choice needs recovery.
        val needsRecovery = fonts.checked && fonts.missing(settings).isNotEmpty()
        // Only the explicitly labelled recovery page uses these bundled faces. No reading content enters this branch.
        val typography = if (needsRecovery) settings.copy(interfaceFont = LatinFont.Figtree, translationFont = LatinFont.System).typography() else settings.typography()
        val theme = settings.themeFor(platform.systemIsDark())
        val colors = theme.colors
        // A screen that is drawn over a background of its own (the home's sky) can say its brightness instead of the theme's, for as long as it is shown.
        val barsClaims = remember { SystemBarsClaims() }
        val barsAreOverDark = barsClaims.isDark ?: colors.isDark
        val navigationIsOverDark = barsClaims.navigationIsDark ?: colors.isDark
        LaunchedEffect(barsAreOverDark, navigationIsOverDark) { platform.onThemeBrightness(barsAreOverDark, navigationIsOverDark) }

        QuranTheme(theme, typography) {
            CompositionLocalProvider(LocalLayoutDirection provides (layoutDirection ?: interfaceDirection()), LocalSystemReducesMotion provides platform.systemReducesMotion(), LocalHapticFeedback provides rememberGatedHaptics(settings.touchFeedback), LocalSystemBarsClaims provides barsClaims, LocalBackdropBlur provides platform.blursBackdrop) {
                FontDownloadsHost((state as? AppState.Ready)?.downloads, viewModel.reading::update) {
                    if (needsRecovery) FontRecoveryScreen(settings, fonts, (state as? AppState.Ready)?.let { viewModel.reading::update }, opening = state !is AppState.Ready)
                    else AppContent(state, viewModel, platform, player, startRoutes, link, onLinkHandled)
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
        PlayerRemembers(state.settings.reciter, state.metadata, player)
        NoticesFollowChoices(viewModel, platform, state.downloads)
        val adhanChoices by viewModel.call.state.collectAsState()
        val savedAdhanChoices by viewModel.call.saved.collectAsState()
        com.example.quran.feature.prayer.call.voices.ProtectAdhan(adhanChoices, savedAdhanChoices, state.downloads, platform.adhanPlayer)
        // The player sheet and a link from outside cannot open a page themselves, the back stack is in the screens: they ask and the screens do it.
        val requests = remember { NavigationRequests() }
        val sheet = remember(requests) { PlayerSheetState(requests) }
        LaunchedEffect(platform.noticeNavigation, requests) {
            platform.noticeNavigation?.incoming?.collect { sheet.ask(NavigationRequest.Notice(it)) }
        }
        LaunchedEffect(link) {
            val text = link ?: return@LaunchedEffect
            sheet.ask(NavigationRequest.Link(text))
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
        val inReader = backStack.lastOrNull() is Reader
        // On the home and in the reader over a scene the bar floats over the picture (PlayerBarPlace); everywhere else it takes its own room under the screens.
        val barPlace = rememberPlayerBarPlace(mayFloat = onHome || inReader, barShown = playerShown && !loaderShown, behindPage = slide?.fullSize == true)
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).then(if ((playerShown && !barPlace.floating) || loaderShown) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier)) {
                    CompositionLocalProvider(LocalBarStands provides barPlace.stands, LocalBarLift provides barPlace.lift, LocalFullScreenClaims provides fullScreenClaims) { Screens(wiring, backStack, requests, testingAdhan) }
                }
                ReadingLoaderBar(viewModel.readingLoader, onOpenDownloads = { wiring.value.open(DownloadsPage) }, hidden = hideReadingBar, aboveSystemBar = !playerShown)
                barPlace.Reserve()
            }
            // A bar that is not drawn leaves no room behind it either.
            LaunchedEffect(fullScreen) { if (fullScreen) barPlace.height.intValue = 0 }
            if (!fullScreen) PlayerBarHost(
                playerState, { surah -> state.metadata.surah(surah).transliteratedName }, { reciter -> ReciterPortrait(reciter, 40.dp, round = true) }, player,
                selector = state.settings.quickSelector,
                onOpen = sheet::openPlayer,
                onOpenReader = if (onHome) sheet::showInReader else null,
                modifier = Modifier.align(Alignment.BottomCenter).onSizeChanged { barPlace.height.intValue = it.height }, onStand = barPlace.standForBar,
            )
            if (platform.feedbackVersion != null) {
                HomeNotice(
                    // A recitation that only rests does not hold a notice back: for someone who listens every day the notice would never come.
                    eligible = onHome && slide == null && (!playerShown || playerState is PlayerState.Resting) && !loaderShown && link == null,
                    latest = { platform.updatePreview ?: platform.githubVersion?.let { viewModel.availableUpdate(it, platform.today()) } },
                    markShown = viewModel.updates::markShown,
                    claim = { viewModel.feedback.claim(platform.today(), onHome = true) },
                    onOpen = { wiring.value.open(com.example.quran.navigation.AppNews) },
                )
            }
            AppPlayerSheet(sheet, playerState, state, player, wiring, actions, inReader)
            CompositionLocalProvider(LocalFullScreenClaims provides fullScreenClaims) { AppFullPlayer(sheet, playerState, state, player, wiring.value, callShown = onCall, inReader = inReader) }
        }
    }
}
