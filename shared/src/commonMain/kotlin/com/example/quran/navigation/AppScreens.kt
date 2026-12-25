package com.example.quran.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.navigation3.runtime.NavKey
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import com.example.quran.core.design.components.SurahNumberHost
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.model.AyahRef
import com.example.quran.entries.ScreenWiring
import com.example.quran.entries.dua.duaCatalogOrNull
import com.example.quran.entries.dua.duaEntries
import com.example.quran.entries.home.MainMenuEntry
import com.example.quran.entries.home.homeEntries
import com.example.quran.entries.personalEntries
import com.example.quran.entries.prayer.prayerAndCalendarEntries
import com.example.quran.entries.quranEntries
import com.example.quran.entries.settingsEntries
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed

// Tells the saved-state machinery how to store and restore the routes on every platform.
// subclassesOfSealed is still marked experimental in kotlinx.serialization, and is the documented way to register a sealed route type.
@OptIn(ExperimentalSerializationApi::class)
private val navigationConfig = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) { subclassesOfSealed<Route>() }
    }
}

/** The back stack of the app, started with [startRoutes] and kept through a turn of the phone and the end of the process. Made by whoever shows the screens, so it can hand it on. */
@Composable
internal fun rememberAppBackStack(startRoutes: List<Route>): MutableList<NavKey> = rememberNavBackStack(navigationConfig, *startRoutes.toTypedArray())

/**
 * Shows the page of all surahs. It is where Back from the reader leads: when it lies below, what is above it is left, as if Back had been pressed to it, so a surah chosen there does not stack a
 * second list and a stale reader. From a place with no list below (the reader opened from the main menu) it opens over that place, and Back returns there.
 */
internal fun MutableList<NavKey>.showAllSurahs(onHomeSlide: Boolean = false) {
    val list = lastIndexOf(SurahList).let { if (it < 0 && onHomeSlide) lastIndexOf(HomePage) else it }
    if (list < 0) add(SurahList) else repeat(size - list - 1) { removeAt(lastIndex) }
}

/**
 * The screens of the app on one navigation back stack, with the wiring between features: the features never import each
 * other, so what one needs from another (the reader's audio, the quick sheet, the menu's topics) is handed in here.
 * The others ask the back stack for a place through [requests] (the player going on to another surah, the player sheet asking for the reciters, a link from outside).
 */
@Composable
internal fun Screens(wiring: State<ScreenWiring>, backStack: MutableList<NavKey>, requests: NavigationRequests, testingAdhan: Boolean) {
    LaunchedEffect(requests) {
        requests.incoming.collect { request ->
            when (request) {
                // The reader that shows the old surah gives way to the one that shows the new surah, so Back does not walk back through every surah skipped to.
                is NavigationRequest.ReaderAt -> {
                    val reader = Reader(request.surah, 1)
                    if (backStack.lastOrNull() is Reader) backStack.replaceTopWith(reader) else backStack.goOnTo(reader)
                }
                // The reader on top gives way to the one at the playing ayah, so Back returns to the screen the reader was opened over; from any other screen the reader opens over it.
                is NavigationRequest.ReaderAtAyah -> {
                    val reader = Reader(request.ref.surah, request.ref.ayah)
                    if (backStack.lastOrNull() is Reader) backStack.replaceTopWith(reader) else backStack.goOnTo(reader)
                }
                NavigationRequest.Reciters -> backStack.add(RecitersPage)
                is NavigationRequest.KeepTranslation -> backStack.goOnTo(SpokenVoicePage(request.voiceId))
                NavigationRequest.AllSurahs -> wiring.value.showAllSurahs()
                is NavigationRequest.Notice -> {
                    val route = when (request.destination) {
                        com.example.quran.core.notifications.NoticeDestination.ActiveAdhan -> {
                            // A call can finish while the app loads. Do not open a stale Stop button.
                            val prayer = wiring.value.platform.adhanPlayer?.state?.value?.activePrayer ?: return@collect
                            if (backStack.lastOrNull() is AdhanPage && backStack.last() != AdhanPage(prayer.name)) backStack.removeLastOrNull()
                            AdhanPage(prayer.name)
                        }
                        com.example.quran.core.notifications.NoticeDestination.PrayerTimes -> PrayerTimesPage
                        com.example.quran.core.notifications.NoticeDestination.Calendar -> CalendarPage
                    }
                    if (backStack.lastOrNull() != route) backStack.add(route)
                }
                // A link from outside the app (N9) opens the reader at the place it names, on top of where the reader was, so Back returns there. A link that names nothing the Quran has is ignored.
                // A reader that already shows that place stays alone: the Continue reading widget opens the app at the place the app itself opens at after a cold start.
                is NavigationRequest.Link -> parseReaderLink(request.text, wiring.value.state.metadata)?.let { place ->
                    if (!backStack.readerIsAt(place, wiring.value.position)) backStack.goOnTo(Reader(place.surah, place.ayah, place.lastAyah))
                }
            }
        }
    }
    // How the screens give way to each other, see ScreenTransitions.kt.
    val reducedMotion = LocalSystemReducesMotion.current
    // Only a tap on the drop supplies an origin. An expanded overview and a restored stack use ordinary navigation.
    var menuDot by remember { mutableStateOf<Offset?>(null) }
    val current = backStack.lastOrNull()
    LaunchedEffect(current) { if (current != MainMenu) menuDot = null }
    val origin = menuDot.takeUnless { reducedMotion }
    val opening = (current as? Reader)?.takeIf { it.ayah == 1 }?.surah
    SurahNumberHost(opening) { fromNumber ->
        NavDisplay(
            // Screen-local ViewModels survive configuration changes and are cleared on pop.
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            // The test follows playback, even when it starts in the background. Stop reveals the same page.
            backStack = if (testingAdhan) backStack + AdhanTestPage else backStack,
            onBack = {
                if (testingAdhan) wiring.value.platform.adhanPlayer?.let { if (it.state.value.testing) it.stop() }
                else backStack.removeLastOrNull()
            },
            transitionSpec = { if (fromNumber) surahArrives() else screenArrives(reducedMotion) },
            popTransitionSpec = { screenReturns(reducedMotion) },
            predictivePopTransitionSpec = { screenReturns(reducedMotion) },
            entryProvider = entryProvider {
                entry<MainMenu>(metadata = if (origin != null) menuArrival else emptyMap()) {
                    MenuArrival(origin) {
                        with(wiring.value) { MainMenuEntry(state, position, personal, prayer, calendar, platform.today, open = { open(it) }, back = { back() }, duas = duaCatalogOrNull(this), update = update) }
                    }
                }
                homeEntries(wiring) { dot ->
                    check(dot.isSpecified) { "Overview opened before the Home drop had a position" }
                    menuDot = dot
                    wiring.value.open(MainMenu)
                }
                quranEntries(wiring)
                settingsEntries(wiring)
                prayerAndCalendarEntries(wiring)
                personalEntries(wiring)
                duaEntries(wiring)
            },
        )
    }
}

// The home is under everything, so Back always ends there: under the first-run page on the very first launch, and under the reader when the app opens where the reader stopped
// (R12), which it still does. A reader who has not read yet opens on the home itself.
internal fun routesAfterLaunch(lastPosition: AyahRef?, firstRun: Boolean = false): List<Route> = when {
    firstRun -> listOf(HomePage, Welcome)
    lastPosition == null -> listOf(HomePage)
    else -> listOf(HomePage, Reader(lastPosition.surah, lastPosition.ayah))
}
