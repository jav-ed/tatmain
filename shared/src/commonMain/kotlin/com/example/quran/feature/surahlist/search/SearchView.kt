package com.example.quran.feature.surahlist.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.controls.BackButton
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.fields.SearchField
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.QuranTextState
import com.example.quran.core.search.translation.TranslationResults
import com.example.quran.feature.surahlist.SURAH_SEARCH_HINT
import com.example.quran.feature.surahlist.SURAH_SEARCH_SHORT_HINT
import com.example.quran.feature.surahlist.search.match.SearchSource
import com.example.quran.feature.surahlist.search.match.arabicSearchWords
import com.example.quran.feature.surahlist.search.match.findPlaces
import com.example.quran.feature.surahlist.search.match.isArabicQuery
import com.example.quran.feature.surahlist.search.match.isTranslationQuery
import com.example.quran.feature.surahlist.search.match.searchArabic
import com.example.quran.feature.surahlist.search.results.ArabicSearchFound
import com.example.quran.feature.surahlist.search.results.SEARCH_RESULT_LIMIT
import com.example.quran.feature.surahlist.search.results.typedResults
import com.example.quran.feature.surahlist.search.start.SearchStart
import kotlinx.coroutines.delay

/**
 * The search of the All surahs page, in place of the page while it is open: the way back and the field on top, and under them what was read and searched lately, or, once something is
 * typed, the places and ayat it can mean. Everything of the search lives here, so the surahs of the page are the first thing on it. Back closes the search before it leaves the page.
 */
@Composable
internal fun SearchView(
    typed: String,
    onTyped: (String) -> Unit,
    metadata: QuranMetadata,
    /** The Quran text, for the search in the Arabic. It comes after the tables: the quick jump works without it, and a search for words says that the text is on its way. */
    text: QuranTextState,
    search: SearchControl,
    /** The places the reader was at before the one to continue from, newest first (feature P7). */
    places: List<AyahRef>,
    onClearPlaces: () -> Unit,
    onOpen: (surah: Int, ayah: Int) -> Unit,
    onClose: () -> Unit,
    /** Set when a tap on the door opened the search: the field takes the keyboard once. A reader who comes back from the reader finds the search as it was, the keyboard down. */
    takeKeyboard: Boolean,
    onKeyboardTaken: () -> Unit,
) {
    val targets = remember(typed) { findPlaces(typed, metadata) }
    // Reset results synchronously with the request; a cancelled query must never show hits for the next text/source set.
    val translationIds = (search.source as? SearchSource.Ready)?.choices?.map { it.id } ?: emptyList()
    var found by remember(typed, translationIds) { mutableStateOf<TranslationResults?>(null) }
    LaunchedEffect(typed, translationIds, search.translations) {
        if (translationIds.isNotEmpty() && isTranslationQuery(typed)) {
            // A brief pause avoids re-indexing while the keyboard is still composing a word. Work itself stays off the UI thread.
            delay(150)
            found = search.translations(translationIds, typed, SEARCH_RESULT_LIMIT)
        }
    }
    // Arabic-script input can also be Urdu: Arabic results and translation results coexist (N4, N5).
    val arabicTyped = isArabicQuery(typed)
    val quran = (text as? QuranTextState.Available)?.quran
    val arabicFound = remember(typed, search.source, quran) {
        if (!arabicTyped || quran == null) null else ArabicSearchFound(
            results = searchArabic(quran.arabicSearch, typed, SEARCH_RESULT_LIMIT),
            words = arabicSearchWords(typed),
            // The hits stay in the Madani text whatever the script: their marks map the clean text onto it (Decisions/arabic_Scripts.md).
            shown = quran.arabic,
            translation = (search.source as? SearchSource.Ready)?.selected,
        )
    }

    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = true, onBackCompleted = onClose)
    val field = remember { FocusRequester() }
    LaunchedEffect(takeKeyboard) {
        if (takeKeyboard) {
            field.requestFocus()
            onKeyboardTaken()
        }
    }
    // Scrolling the results puts the keyboard away, so they have the whole screen; a tap on the field brings it back.
    val listState = rememberLazyListState()
    val focus = LocalFocusManager.current
    LaunchedEffect(listState) { snapshotFlow { listState.isScrollInProgress }.collect { scrolling -> if (scrolling) focus.clearFocus() } }

    // What opens from a search is remembered, so it can be repeated with one tap.
    fun openFound(surah: Int, ayah: Int) {
        search.onSearched(typed)
        onOpen(surah, ayah)
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            // As high as the head of the page, so the hairline under it stays where it is when the search opens.
            modifier = Modifier.fillMaxWidth().padding(start = Spacing.s, end = Spacing.pageSide, top = Spacing.xs, bottom = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackButton(onClick = onClose)
            SearchField(
                value = typed,
                onValueChange = onTyped,
                hint = SURAH_SEARCH_HINT,
                shortHint = SURAH_SEARCH_SHORT_HINT,
                // Enter opens the first of what was found: a place, else an ayah in the Arabic, else one in a translation.
                onGo = {
                    val firstPlace = targets.firstOrNull()
                    val firstArabic = arabicFound?.results?.hits?.firstOrNull()
                    val firstTranslation = found?.hits?.firstOrNull()
                    when {
                        firstPlace != null -> openFound(firstPlace.surah.number, firstPlace.ayah)
                        firstArabic != null -> openFound(firstArabic.ref.surah, firstArabic.ref.ayah)
                        firstTranslation != null -> {
                            search.onSearched(typed)
                            search.onOpenTranslation(firstTranslation)
                        }
                    }
                },
                modifier = Modifier.weight(1f).padding(start = Spacing.xs).focusRequester(field),
            )
        }
        HairlineDivider()
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            if (typed.isBlank()) {
                item(key = "start") {
                    SearchStart(
                        places = places,
                        recent = search.recent,
                        metadata = metadata,
                        translationReady = translationIds.isNotEmpty(),
                        onOpenPlace = { onOpen(it.surah, it.ayah) },
                        onClearPlaces = onClearPlaces,
                        onChoose = onTyped,
                        onClearRecent = search.onClearRecent,
                        modifier = Modifier.padding(horizontal = Spacing.pageSide).padding(top = Spacing.s, bottom = Spacing.l),
                    )
                }
            } else {
                typedResults(typed, targets, search.source, found, arabicFound, metadata, textComing = text is QuranTextState.Coming, onOpenTranslation = { hit ->
                    search.onSearched(typed)
                    search.onOpenTranslation(hit)
                }, onOpen = ::openFound)
            }
        }
    }
}
