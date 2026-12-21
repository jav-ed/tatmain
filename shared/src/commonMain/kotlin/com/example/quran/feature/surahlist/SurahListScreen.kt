package com.example.quran.feature.surahlist

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.rows.places.RowAudio
import com.example.quran.feature.surahlist.search.start.RecentPlacesSection
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.QuranTextState
import com.example.quran.feature.surahlist.search.SearchControl
import com.example.quran.feature.surahlist.search.SearchView

/**
 * Continue reading and browse by surah, juz, hizb, page, ruku or manzil in [BrowseList].
 * [SearchView] replaces the list while searching and includes earlier places and searches.
 */
@Composable
fun SurahListScreen(
    metadata: QuranMetadata,
    /** Search in Arabic becomes available once the words of the Quran are ready. */
    text: QuranTextState,
    /** A first visit has no saved place, so the list starts with search. */
    continueFrom: AyahRef?,
    /** Newest first. Continue reading already offers the current surah. */
    recentPlaces: List<AyahRef>,
    onClearRecentPlaces: () -> Unit,
    search: SearchControl,
    onOpen: (surah: Int, ayah: Int) -> Unit,
    onBack: () -> Unit,
    /** Opens the facts of a surah, from a long press on its row. */
    onOpenFacts: (surah: Int) -> Unit,
    /** Starts the recitation of a surah, a juz, a page and so on (the [BrowseBy] list and the index of the entry in it, counted from 0), from the sheet of a held row or the play glyph on it. */
    onListen: (BrowseBy, index: Int) -> Unit,
    /** What the player does with an entry, so its row shows the bars and its glyph pause on the one that plays. */
    audioOf: (BrowseBy, index: Int) -> RowAudio,
    /** The reader's setting: a play glyph on every row. Off, a held row offers Play. */
    playButtons: Boolean,
    modifier: Modifier = Modifier,
) {
    var browseBy by rememberSaveable { mutableStateOf(BrowseBy.Surah) }
    val listState = rememberLazyListState()
    // The search stays open, with what was typed, while the reader is in an ayah it found, and comes back with it. Only a tap on the door brings the keyboard up.
    var searching by rememberSaveable { mutableStateOf(false) }
    var typed by rememberSaveable { mutableStateOf("") }
    var takeKeyboard by remember { mutableStateOf(false) }
    // A separate way back to recent places keeps the first surahs in view and row taps at the start of each surah.
    var showRecent by rememberSaveable { mutableStateOf(false) }
    val earlier = recentPlaces.filter { it.surah != continueFrom?.surah }
    var held by remember { mutableStateOf<HeldPlace?>(null) }

    // The sheet of a held row stands outside the safe area, over the whole screen, as every sheet does.
    Box(modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize().background(QuranTheme.colors.background).safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            // Lines of text stay readable on wide screens when the content never grows past the reading column.
            Crossfade(searching, Modifier.widthIn(max = Spacing.readingColumn).fillMaxSize(), motionSpec(Motion.QUICK_MILLIS)) { open ->
                if (open) {
                    SearchView(
                        typed = typed,
                        onTyped = { typed = it },
                        metadata = metadata,
                        text = text,
                        search = search,
                        places = earlier,
                        onClearPlaces = onClearRecentPlaces,
                        onOpen = onOpen,
                        onClose = { searching = false },
                        takeKeyboard = takeKeyboard,
                        onKeyboardTaken = { takeKeyboard = false },
                    )
                } else {
                    BrowseList(
                        continueFrom = continueFrom,
                        metadata = metadata,
                        browseBy = browseBy,
                        onRecent = if (earlier.isEmpty()) null else { { showRecent = true } },
                        onBrowseBy = { browseBy = it },
                        listState = listState,
                        onSearch = {
                            // Emptied on the way in and not on the way out, so the fading search keeps what it showed.
                            typed = ""
                            takeKeyboard = true
                            searching = true
                        },
                        onOpen = onOpen,
                        onBack = onBack,
                        onHold = { held = it },
                        playButtons = playButtons,
                        onListen = onListen,
                        audioOf = audioOf,
                    )
                }
            }
        }
        val recentOpen = showRecent && earlier.isNotEmpty()
        NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = recentOpen, onBackCompleted = { showRecent = false })
        SheetHost(visible = recentOpen, onDismiss = { showRecent = false }) {
            SheetSurface(verticalArrangement = Arrangement.Top) {
                RecentPlacesSection(
                    earlier, metadata,
                    onOpen = { showRecent = false; onOpen(it.surah, it.ayah) },
                    onClear = { showRecent = false; onClearRecentPlaces() },
                )
            }
        }
        PlaceSheet(held, metadata, audioOf, onOpen = onOpen, onListen = onListen, onOpenFacts = onOpenFacts, onClose = { held = null })
    }
}

/** What the field of the All surahs page says before anything is typed, and to a screen reader: one line that holds at the width of a phone. It is the name of the field and of its door in the tests. */
internal const val SURAH_SEARCH_HINT = "Search, or go to 2:34"

/** What the field shows instead at the larger text sizes; what it can do beyond that is told by the search's own examples. */
internal const val SURAH_SEARCH_SHORT_HINT = "Search"
