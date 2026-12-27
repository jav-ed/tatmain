package com.example.quran.entries

import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.quran.feature.reader.ReaderMistakes
import com.example.quran.feature.reader.correction.CorrectionSource
import com.example.quran.navigation.KnownMistakesPage
import com.example.quran.core.design.backdrop.ReaderBackground
import com.example.quran.core.app.AppState
import com.example.quran.core.design.backdrop.scene.OnBackground
import com.example.quran.core.design.components.loading.QuranTextPage
import com.example.quran.entries.home.WithPageScene
import com.example.quran.entries.home.rememberHomeMoment
import com.example.quran.navigation.AppNews
import com.example.quran.navigation.HomePicturePage
import com.example.quran.navigation.Reader
import com.example.quran.navigation.RecitersPage
import com.example.quran.navigation.ReadingAppearance
import com.example.quran.navigation.SurahFactsPage
import com.example.quran.navigation.SurahList
import com.example.quran.navigation.Welcome
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.juzSpanOf
import com.example.quran.core.audio.pageSpanOf
import com.example.quran.core.model.translation.FoundText
import com.example.quran.feature.reader.ReaderAudio
import com.example.quran.feature.reader.ReaderDevice
import com.example.quran.feature.reader.ReaderPersonal
import com.example.quran.feature.reader.ReaderScreen
import com.example.quran.feature.surahfacts.SurahFactsScreen
import com.example.quran.feature.surahlist.search.SearchControl
import com.example.quran.feature.surahlist.search.match.SearchSource
import com.example.quran.feature.surahlist.SurahListScreen
import com.example.quran.feature.surahsheet.SurahDoor
import com.example.quran.feature.surahsheet.SurahSheet
import com.example.quran.feature.settings.about.news.EarlyReleaseNotice
import com.example.quran.feature.welcome.WelcomeBackground
import com.example.quran.feature.welcome.WelcomeScreen

/** The Quran: the list of surahs and its search, the facts of a surah, the first-run page and the reader, with what the reader needs from the other features (the player, the quick sheet, the personal data) handed in here. */
internal fun EntryProviderScope<NavKey>.quranEntries(wiring: State<ScreenWiring>) {
    entry<SurahList> { wiring.value.AllSurahsContent { wiring.value.back() } }
    entry<SurahFactsPage> { route ->
        with(wiring.value) {
            // The words of a surah are counted from the text, so the page waits for it.
            QuranTextPage(state.text, state.metadata.surah(route.surah).transliteratedName, onBack = { back() }) { quran ->
                SurahFactsScreen(quran, route.surah, onBack = { back() })
            }
        }
    }
    entry<Welcome> {
        with(wiring.value) {
            WithTranslationPicker { openTranslations ->
                WelcomeScreen(
                    text = state.text,
                    settings = state.settings,
                    translations = state.translationChoices,
                    onOpenTranslations = openTranslations,
                    onOpenReciters = { open(RecitersPage) },
                    onShown = actions.markWelcomed,
                    releaseNotice = { content -> EarlyReleaseNotice(onFeedback = { open(AppNews) }, content) },
                    background = state.downloads?.let { center ->
                        { onBack, onContinue, onSkip ->
                            WelcomeBackground(home.chosen, state.settings.background == ReaderBackground.HomeScene, center, rememberHomeMoment(prayer, calendar).sky,
                                onChoose = { picture -> home.change { it.withPicture(picture) } },
                                onBehindReading = { on -> actions.changeSettings { it.copy(background = if (on) ReaderBackground.HomeScene else ReaderBackground.Plain) } },
                                onOpenAll = { open(HomePicturePage()) }, onBack, onContinue, onSkip)
                        }
                    },
                    // "Start reading" does what it says: the Quran opens at its first ayah with the home under it. "Skip" goes to the home.
                    onStart = { replaceTop(Reader(surah = 1, ayah = 1)) },
                    onSkip = { back() },
                    onChange = actions.changeSettings,
                )
            }
        }
    }
    entry<Reader> { route ->
        with(wiring.value) {
            // The word recited now changes several times a second; only the ayah that plays reads it (ReaderAudio.word).
            val litWord = player.word.collectAsState()
            // Kept while the reader is open, because it follows an update on its way.
            val corrections = remember(contentUpdates, state.downloads) {
                contentUpdates?.let { updates -> state.downloads?.let { center -> CorrectionSource(updates, center.states) { center.pack(it).bytes } } }
            }
            // The reader is drawn from the text: until it is here the page keeps the surah's name and the way back, and opens by itself when the text arrives.
            QuranTextPage(state.text, state.metadata.surah(route.surah).transliteratedName, onBack = { back() }) { quran ->
                WithPageScene {
                    OnBackground(state.settings.background) {
                        ReaderScreen(
                            state = state,
                            quran = quran,
                            surah = route.surah,
                            startAyah = route.ayah,
                            lastStartAyah = route.lastAyah,
                            found = route.found,
                            onBack = { back() },
                            onPositionChange = actions.savePosition,
                            onZoomText = actions::zoomText,
                            onOpenFacts = { open(SurahFactsPage(it)) },
                            device = ReaderDevice(platform.shareText, platform.shareImage, platform.keepScreenOn, platform.appVersion),
                            mistakes = ReaderMistakes(
                                onOpenAll = { open(KnownMistakesPage) },
                                corrections = corrections,
                            ),
                            offer = translationOffer,
                            loadTranslation = actions.loadTranslation,
                            // The reader follows the player into the next surah by itself (R12), so the app only says what the player holds.
                            audio = ReaderAudio(
                                held = (playerState as? PlayerState.Playing)?.ayah,
                                following = (playerState as? PlayerState.Playing)?.following == true,
                                isPlaying = (playerState as? PlayerState.Playing)?.isPlaying == true,
                                onPlayFrom = { place ->
                                    val surah = state.metadata.surah(place.surah)
                                    player.playFrom(state.settings.reciter, place.surah, surah.transliteratedName, place.ayah, surah.ayahCount)
                                },
                                // A translation heard alone needs no ayah times of the reciter.
                                startsAtAyah = { surah -> state.settings.playMode.heard.aloneVoice != null || state.settings.reciter.startsAtAyah(surah) },
                                onChooseReciter = { open(RecitersPage) },
                                onPlayRange = { first, last ->
                                    val surah = state.metadata.surah(first.surah)
                                    player.playRange(state.settings.reciter, first.surah, surah.transliteratedName, first.ayah, last.ayah, surah.ayahCount)
                                },
                                onPlayPage = { place -> player.playSpan(state.settings.reciter, state.metadata.pageSpanOf(place)) },
                                onPlayJuz = { place -> player.playSpan(state.settings.reciter, state.metadata.juzSpanOf(place)) },
                                onGoToAyah = player::goToAyah,
                                onToggle = player::toggle,
                                onShowHeld = {
                                    val held = checkNotNull((playerState as? PlayerState.Playing)?.ayah) { "The way to the playing ayah was asked for with nothing playing" }
                                    replaceTop(Reader(held.surah, held.ayah))
                                },
                                word = { litWord.value },
                            ),
                            personal = ReaderPersonal(
                                personal.highlights, actions.setHighlight, personal.notes, actions.addNote, actions.editNote, actions.deleteNote, personal.collections, actions.addCollection, actions.addToCollection, actions.removeFromCollection,
                                favorites = state.favorites, onToggleFavorite = actions.toggleFavorite, onSavePassage = actions.savePassage,
                            ),
                            onOpenReading = { open(ReadingAppearance) },
                            // "Go to a surah" from the name on the top bar: it opens a surah to read and plays nothing. The reader gives way to the new one, so Back does not walk back through every surah.
                            surahSheet = { current, onClose ->
                                SurahSheet(
                                    metadata = state.metadata,
                                    current = current,
                                    door = SurahDoor.Reader,
                                    onChoose = { chosen ->
                                        onClose()
                                        replaceTop(Reader(chosen.number, 1))
                                    },
                                    onAllSurahs = {
                                        onClose()
                                        showAllSurahs()
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

// Installed sources are searchable independently of which translation the reader has chosen to display.
private fun searchSourceOf(state: AppState.Ready): SearchSource {
    return if (state.translationChoices.isEmpty()) SearchSource.NoneInstalled
    else SearchSource.Ready(state.translationChoices, state.translation?.plain)
}

@Composable
internal fun ScreenWiring.AllSurahsContent(onReturn: () -> Unit) {
    SurahListScreen(
        metadata = state.metadata,
        text = state.text,
        continueFrom = position,
        recentPlaces = recentPlaces,
        onClearRecentPlaces = actions.clearRecentPlaces,
        search = SearchControl(
            source = searchSourceOf(state),
            translations = actions.searchTranslations,
            // The translation of a result is shown at its ayah only. What the reader chose to read with never changes by a search (owner, 2026-12-23).
            onOpenTranslation = { hit -> open(Reader(hit.ref.surah, hit.ref.ayah, found = FoundText(hit.ref, hit.source.id))) },
            onOpenExplanation = { hit -> open(Reader(hit.place.ref.surah, hit.place.ref.ayah, found = FoundText(hit.place.ref, hit.place.translationId, hit.place.number))) },
            recent = state.recentSearches,
            onSearched = actions.rememberSearch,
            onClearRecent = actions.clearRecentSearches,
        ),
        onOpen = { surah, ayah -> open(Reader(surah, ayah)) },
        onBack = onReturn,
        onOpenFacts = { open(SurahFactsPage(it)) },
        // The play buttons of the rows: what plays shows on its row, see ListenFromLists.kt.
        onListen = { browseBy, index -> listenFromList(player, playerState, state.settings.reciter, state.metadata, browseBy, index) },
        audioOf = { browseBy, index -> rowAudio(playerState, browseBy, index) },
        playButtons = state.settings.playOnSurahRows,
    )
}
