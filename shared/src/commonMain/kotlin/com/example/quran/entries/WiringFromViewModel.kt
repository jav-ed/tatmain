package com.example.quran.entries

import com.example.quran.core.language.Words
import com.example.quran.core.settings.translation.languageTag
import com.example.quran.core.settings.translation.translationToOffer
import com.example.quran.core.settings.withReadingSource
import com.example.quran.feature.reader.offer.TranslationOffer
import com.example.quran.feature.settings.about.news.waitingUpdate
import com.example.quran.core.design.components.overview.OverviewSlides
import com.example.quran.core.home.HomeContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigation3.runtime.NavKey
import com.example.quran.AppActions
import com.example.quran.PlatformServices
import com.example.quran.core.app.AppState
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.scene.painted.readyPlaces
import com.example.quran.feature.calendar.CalendarControl
import com.example.quran.feature.home.HomeControl
import com.example.quran.feature.prayer.PrayerControl
import com.example.quran.feature.prayer.call.CallControl
import com.example.quran.feature.prayer.place.SavedPlacesControl
import com.example.quran.viewmodel.AppViewModel
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The wiring of the screens, made from what the view model keeps now: the subjects that change by themselves (the place the reader is at, what the reader owns, the prayer times, the
 * call to prayer, the calendar, the home) are read here, each from its own part of the view model, so a screen is never handed a state it did not ask for and the app shell does not
 * pass them down one by one. The controls (a subject's state with the way to change it) are made again only when what they hold changes. Whoever shows the screens makes this once.
 */
@Composable
internal fun rememberScreenWiring(
    state: AppState.Ready,
    viewModel: AppViewModel,
    actions: AppActions,
    platform: PlatformServices,
    player: PlaybackController,
    playerState: PlayerState,
    backStack: MutableList<NavKey>,
    slides: OverviewSlides<HomeContent>,
): State<ScreenWiring> {
    val position by viewModel.places.position.collectAsState()
    val recentPlaces by viewModel.places.recent.collectAsState()
    val personal by viewModel.personal.state.collectAsState()
    val prayerSettings by viewModel.prayer.state.collectAsState()
    val prayerPlaces by viewModel.prayer.places.collectAsState()
    val calendarSettings by viewModel.calendar.state.collectAsState()
    val calendarNoticeSettings by viewModel.calendarNotices.state.collectAsState()
    val callSettings by viewModel.call.state.collectAsState()
    val homeSettings by viewModel.home.state.collectAsState()
    val adhanLookSettings by viewModel.adhanLook.state.collectAsState()
    val needs by viewModel.needs.state.collectAsState()
    val contentUpdates by viewModel.contentUpdates.collectAsState()
    val waitingUpdates by remember(contentUpdates) { contentUpdates?.waiting ?: MutableStateFlow(emptyList()) }.collectAsState()
    val clock = platform.zonedClock
    val drawn = readyPlaces()
    val call = remember(callSettings, platform.callScheduler, state.downloads, platform.adhanPlayer, platform.oursDrafts, adhanLookSettings, homeSettings, drawn) {
        platform.callScheduler?.let {
            CallControl(callSettings, viewModel.call::update, it, state.downloads, platform.adhanPlayer,
                platform.oursDrafts, adhanLookSettings, homeSettings.drawableWith(drawn), viewModel.adhanLook::update)
        }
    }
    val savedPlaces = remember(prayerPlaces, viewModel) { SavedPlacesControl(prayerPlaces, viewModel.prayer::add, viewModel.prayer::select, viewModel.prayer::rename, viewModel.prayer::remove) }
    val prayer = remember(prayerSettings, savedPlaces, clock, platform.placeLocator, calendarSettings, call) { PrayerControl(prayerSettings, viewModel.prayer::update, clock, savedPlaces, platform.placeLocator, calendarSettings, call) }
    val notices = remember(calendarNoticeSettings, platform.calendarNotices) { platform.calendarNotices?.let {
        com.example.quran.feature.calendar.notices.CalendarNoticeControl(calendarNoticeSettings, viewModel.calendarNotices::update, it)
    } }
    val calendar = remember(calendarSettings, clock, notices) { CalendarControl(calendarSettings, viewModel.calendar::update, clock, notices) }
    // The home and every page that draws it get the scene the drawings on the phone can draw; a change still goes to the saved choices.
    val home = remember(homeSettings, drawn, slides) { HomeControl(homeSettings.drawableWith(drawn), slides, viewModel.home::update, chosen = homeSettings.picture) }
    val adhanLook = remember(adhanLookSettings) { com.example.quran.feature.prayer.adhan.AdhanLookControl(adhanLookSettings, viewModel.adhanLook::update) }
    val pastOffers by viewModel.translationOffers.past.collectAsState()
    val translationOffer = remember(state.settings, state.translationChoices, pastOffers, Words.language) {
        state.settings.translationToOffer(Words.language, state.translationChoices, pastOffers)?.let { choice ->
            TranslationOffer(choice, onSeen = { viewModel.translationOffers.seen(choice.languageTag) }, onClose = { viewModel.translationOffers.answered(choice.languageTag) }, onTake = {
                viewModel.translationOffers.answered(choice.languageTag)
                actions.changeSettings { it.withReadingSource(choice.id) }
            })
        }
    }
    return rememberUpdatedState(ScreenWiring(state, position, recentPlaces, personal, player, playerState, actions, platform, prayer, calendar, home, adhanLook, needs, { need, missing -> viewModel.needs.update { it.declining(need, missing) } }, waitingUpdate(platform.updatePreview, platform.githubVersion, viewModel.updates), contentUpdates, waitingUpdates, translationOffer, backStack))
}
