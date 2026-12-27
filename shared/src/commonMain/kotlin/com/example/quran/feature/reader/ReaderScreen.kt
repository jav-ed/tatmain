package com.example.quran.feature.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.quran.core.app.AppState
import com.example.quran.core.design.feedback.rememberTicks
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.backdrop.Backdrop
import com.example.quran.core.design.glass.rememberPictureBehind
import com.example.quran.core.design.theme.BarOverPicture
import com.example.quran.core.design.theme.LocalBarLift
import com.example.quran.core.design.theme.LocalFullScreenClaims
import com.example.quran.core.design.layout.isWideScreen
import com.example.quran.core.language.words.ReaderPageText
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.Quran
import com.example.quran.core.model.translation.Translation
import com.example.quran.feature.reader.ayah.rememberSavedAyahs
import com.example.quran.core.settings.ReaderLayout
import com.example.quran.core.settings.ReadingSizes
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.feature.reader.actions.AyahActionsRow
import com.example.quran.feature.reader.actions.bars.RangeBar
import com.example.quran.feature.reader.aids.AutoScrollControl
import com.example.quran.feature.reader.aids.ReaderEdgeSlider
import com.example.quran.feature.reader.aids.BackToPlaying
import com.example.quran.feature.reader.correction.CorrectionCard
import com.example.quran.feature.reader.correction.rememberReaderCorrection
import com.example.quran.core.design.components.text.NoticeLink
import com.example.quran.core.settings.shownTranslationIds
import com.example.quran.feature.reader.aids.FocusableBar
import com.example.quran.feature.reader.aids.KeepScreenOnWhile
import com.example.quran.feature.reader.aids.rememberTopBarFocus
import com.example.quran.feature.reader.aids.sideOf
import com.example.quran.feature.reader.actions.bars.RangeSelection
import com.example.quran.feature.reader.actions.passageText
import com.example.quran.feature.reader.list.ListMarks
import com.example.quran.feature.reader.list.ListTouches
import com.example.quran.feature.reader.list.ReaderList
import com.example.quran.feature.reader.list.ReaderSections
import com.example.quran.feature.reader.list.LoadReaderEdges
import com.example.quran.feature.reader.list.rememberReaderWindow
import com.example.quran.feature.reader.list.visibleRef
import com.example.quran.feature.reader.list.FollowRecitation
import com.example.quran.feature.reader.list.travelToTop
import com.example.quran.feature.reader.offer.TranslationOffer
import com.example.quran.feature.reader.offer.TranslationOfferCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import com.example.quran.core.model.translation.FoundText
import com.example.quran.feature.reader.sheets.ReaderSheets
import com.example.quran.feature.reader.sheets.ReaderSheetState

/**
 * The reader: the surah it was opened at as a list of ayat under its decorated header, and, as the reader comes to the end
 * of it, the next surah and the one after, without a stop in either direction (feature R12). It has the bar on top, the quick view switch that
 * slides up over the text, and the actions of an ayah that open when it is held. It opens at [startAyah]; for ayah 1 that is the
 * header. While [audio] holds an ayah of a surah in the list the reader follows it: that ayah is marked, and the list scrolls to
 * it whenever it is not fully in view.
 */
@Composable
fun ReaderScreen(
    state: AppState.Ready,
    /** The Quran with its text: the reader is only drawn once the text is here, see [com.example.quran.core.design.components.loading.QuranTextPage]. */
    quran: Quran,
    surah: Int,
    startAyah: Int,
    /** The last ayah of a range the reader was sent to by a link, or [startAyah] when it is one ayah. */
    lastStartAyah: Int,
    /** What the search found that sent the reader here, or null. */
    found: FoundText?,
    onBack: () -> Unit,
    /** Told the ayah at the top after the list settles: it may be in an earlier or later surah than [surah]. */
    onPositionChange: (AyahRef) -> Unit,
    /** Two fingers on the text change its size: told the factor of each step (above 1 spreads, below 1 pinches). */
    onZoomText: (sizes: ReadingSizes) -> Unit,
    audio: ReaderAudio,
    /** What the reader keeps (saved places, marks, notes, collections), and how to change it. */
    personal: ReaderPersonal,
    /** What the device gives: sharing and keeping the screen on. */
    device: ReaderDevice,
    /** Where the notice at a wrong ayah leads. */
    mistakes: ReaderMistakes,
    /** A translation in the language of the phone, offered once to a reader who reads another, or null. */
    offer: TranslationOffer?,
    /** Opens the facts of a surah, from its header. */
    onOpenFacts: (surah: Int) -> Unit,
    /** Reads a bundled translation by its id, for comparing an ayah in all of them (feature S2). */
    loadTranslation: suspend (id: String) -> Translation,
    /** Open the full page of reading choices, keeping the reader at this place. */
    onOpenReading: () -> Unit,
    /** The sheet "Go to a surah", opened by the name of the surah on the top bar and given that surah and the way to close it. It is shared with the player, so it is handed in here. */
    surahSheet: @Composable (current: Int, onClose: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val metadata = state.metadata
    val savedAyahs = rememberSavedAyahs(personal.favorites, state.metadata)
    val notesByFirstAyah = remember(personal.notes) { personal.notes.groupBy { it.passage.first } }
    require(metadata.contains(AyahRef(surah, startAyah))) { "$surah:$startAyah does not exist" }
    require(lastStartAyah >= startAyah && metadata.contains(AyahRef(surah, lastStartAyah))) { "The range $surah:$startAyah to $lastStartAyah does not exist" }
    val colors = QuranTheme.colors
    // Side by side needs room for two columns of text. On a narrow screen the saved choice stays as it is, and the
    // reader shows the stacked view until the screen is wide enough (a turned phone, a tablet).
    val layout = if (state.settings.layout == ReaderLayout.SideBySide && !isWideScreen()) ReaderLayout.Stacked else state.settings.layout
    val columnWidth = if (layout == ReaderLayout.SideBySide) Spacing.sideBySideColumn else Spacing.readingColumn
    // The one plain-text clipboard call that every target has in common code. Its replacement (LocalClipboard) needs a
    // platform class per target to build the entry, and the iOS one cannot be built or tried on this machine yet.
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    // The sheets over the reader and the place each one is about, see ReaderSheets.
    val sheets = rememberSaveable(surah, startAyah, saver = ReaderSheetState.Saver) { ReaderSheetState(AyahRef(surah, startAyah)) }
    // The run of ayat being chosen (feature P1), started from the actions of an ayah. Null when no run is being chosen.
    var selection by rememberSaveable(surah, startAyah, stateSaver = RangeSelection.Saver) { mutableStateOf<RangeSelection?>(null) }
    // The inline actions belong to this reader position. A jump or a tap on another control lets them go.
    var tapped by remember(surah, startAyah) { mutableStateOf<AyahRef?>(null) }
    val closeCard = { tapped = null }
    // Both edges grow around the opened surah; the saved window and the list's saved index describe the same position.
    val window = rememberReaderWindow(metadata, surah)
    val sections = window.sections
    val currentSections by rememberUpdatedState(sections)
    // The header of the opened surah is item 0 and its ayah n is item n, so the start ayah is also its item index.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = if (startAyah <= 1) 0 else startAyah)
    // The place at the top of the list: the surah the bar names, and what is saved as where the reader is. A header is the first ayah of its surah.
    val top by remember { derivedStateOf { currentSections.visibleRef(listState) } }
    val topSurah = metadata.surah(top.surah)
    // The ayah of the surah in view that the recitation holds, playing or paused: the edge slider stands at it and moves the recitation. Null when the recitation is of another surah or cannot say its ayah.
    val recitedHere = audio.current?.takeIf { it.surah == top.surah }?.ayah

    KeepScreenOnWhile(state.settings.keepScreenOn, device.keepScreenOn)
    // A finger dragging the list means the reader moved on. Only a finger: the list that follows the recitation by itself must not take the bar away.
    LaunchedEffect(listState) { listState.interactionSource.interactions.collect { if (it is DragInteraction.Start) tapped = null } }
    // Back closes the row of the tapped ayah before it leaves the reader.
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = tapped != null && selection == null, onBackCompleted = { tapped = null })
    LoadReaderEdges(listState, window)
    FollowRecitation(listState, window, audio.held, audio.current)
    val reducedMotion = LocalSystemReducesMotion.current
    val ticks = rememberTicks()
    // Where the ayah that plays lies when none of it is on screen: the reader may have moved on by hand, or the recitation is paused and nothing pulls the list back (feature A20).
    val currentAudio by rememberUpdatedState(audio)
    val playingSide by remember { derivedStateOf { currentAudio.current?.let { currentSections.indexOf(it) }?.let { listState.sideOf(it) } } }
    val scope = rememberCoroutineScope()
    // A newer version of a translation on the page, offered here and at every ayah it corrects.
    val correction = rememberReaderCorrection(mistakes.corrections, state.settings.shownTranslationIds)
    val noticeLink = remember(correction, sheets) {
        NoticeLink(words = { if (correction.canTake(it.translationId)) ReaderPageText.getCorrected else ReaderPageText.why }) {
            tapped = null
            if (correction.canTake(it.translationId)) correction.take(it.translationId) else sheets.openMistake(it)
        }
    }
    // Once the reader stops moving for a moment, the first ayah in view is the place to open at next time.
    LaunchedEffect(listState) {
        snapshotFlow { currentSections.visibleRef(listState) }.collectLatest { ref ->
            delay(POSITION_SETTLE_MILLIS)
            onPositionChange(ref)
        }
    }

    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        // What the reader chose to have behind the text. The top bar and the reading column below lay a veil of the
        // page color over it, so the text is always read on a calm surface.
        // A device that asks for less motion keeps the background still, whatever the reader chose.
        // What lies behind comes alive with the recitation and rests while the reader only reads: each picture of it draws the page of words again, which costs battery (owner, 2026-12-22).
        // Under a player that takes the whole window it rests too: that one shows a scene of its own.
        val alive = audio.isPlaying && LocalFullScreenClaims.current.intValue == 0
        Backdrop(state.settings.background, alive && state.settings.animateBackground && !LocalSystemReducesMotion.current)
        // It reaches to the foot of the screen, under the player bar; the words end above the bar, so none of them ever stands behind it.
        if (state.settings.background.fillsTheScreen) BarOverPicture(ink = null, rememberPictureBehind { Color.Transparent })
        val barLift by LocalBarLift.current
        val foot = if (barLift > 0.dp) Modifier.navigationBarsPadding().padding(bottom = barLift) else Modifier
        if (barLift > 0.dp) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(colors.veil).navigationBarsPadding().height(barLift))
        Column(Modifier.fillMaxSize().then(foot)) {
            val focus = rememberTopBarFocus(listState, state.settings.focusMode, tapped)
            FocusableBar(shown = focus.shown) {
                ReaderTopBar(
                    surah = topSurah,
                    // The button is on the bar while the player holds nothing; with a surah in it, the player bar has the play and the pause.
                    showListen = audio.held == null,
                    onBack = { if (tapped != null) closeCard() else onBack() },
                    // It plays from the first ayah in view.
                    onListen = { closeCard(); audio.onPlayFrom(top) },
                    onOpenViewSwitch = { closeCard(); onOpenReading() },
                    onOpenSurahs = { closeCard(); sheets.surahsOpen = true },
                )
            }
            Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                // Lines of text stay readable on wide screens when the content never grows past the reading column.
                ReaderList(
                    listState = listState,
                    window = window,
                    state = state,
                    quran = quran,
                    layout = layout,
                    columnWidth = columnWidth,
                    endsInTheOpen = barLift > 0.dp,
                    // The scrolling of a finger decides whether the capsules at the top stay (the recitation moving the list does not).
                    modifier = Modifier.nestedScroll(focus.connection),
                    // The start ayah of a jump (or the whole range of a link) is marked until something is recited, then the recited one is.
                    marked = ListMarks(
                        startRange = if (startAyah > 1 || lastStartAyah > startAyah) AyahRef(surah, startAyah)..AyahRef(surah, lastStartAyah) else null,
                        found = found,
                        current = audio.current,
                        word = audio.word,
                        savedAyahs = savedAyahs,
                        highlights = personal.highlights,
                        // A note is marked under the first ayah it lies on.
                        notes = notesByFirstAyah,
                        selection = selection?.range ?: tapped?.let { it..it },
                        tapped = tapped.takeIf { selection == null },
                    ),
                    loadTranslation = loadTranslation,
                    touches = ListTouches(
                        onOpenFacts = onOpenFacts,
                        onAyahLongClick = { ref ->
                            tapped = null
                            sheets.openActions(ref)
                        },
                        onNotesClick = { closeCard(); sheets.openNotes(it) },
                        // A tap moves the end of the run while one is being chosen, otherwise it chooses the ayah (a second tap on it lets it go).
                        onAyahClick = selection?.let { current -> { ref -> selection = current.extendedTo(ref) ?: current } } ?: { ref -> tapped = if (tapped == ref) null else ref },
                        notice = noticeLink,
                        onZoomText = onZoomText,
                        onTapOutsideCard = closeCard,
                        // The card of the tapped ayah offers to listen from it, to save it and to open the whole sheet.
                        actions = { ref ->
                            val saved = ref in savedAyahs
                            AyahActionsRow(
                                saved = saved,
                                startsAtAyah = audio.startsAtAyah(ref.surah),
                                onListenFromHere = {
                                    audio.onPlayFrom(ref)
                                    tapped = null
                                },
                                onToggleSaved = {
                                    if (saved) ticks.unsaved() else ticks.saved()
                                    personal.onToggleFavorite(ref)
                                },
                                onMore = {
                                    tapped = null
                                    sheets.openActions(ref)
                                },
                            )
                        },
                    ),
                )
                // The quick scroll on the left edge goes through the ayat of the surah the top bar names and stops at its ends, with the lens of the player bar while it is held (owner, 2026-12-05).
                // The hold that brought a wider slider under the text is gone (owner, 2026-12-05): the player bar is slid while listening, and this thumb is the slider the rest of the time.
                ReaderEdgeSlider(listState, currentSections, topSurah, recitedHere ?: top.ayah, onSeekRecitation = audio.onGoToAyah.takeIf { recitedHere != null }, onMove = closeCard)
                AutoScrollControl(listState, state.settings.autoScroll, recitationPlaying = audio.isPlaying, hidden = selection != null || tapped != null)
                // The way back to the ayah that plays, over the edge it lies beyond. The bars of a chosen ayah or run take the bottom of the reader, so it waits for them.
                val playing = audio.current
                BackToPlaying(
                    side = playingSide.takeIf { selection == null && tapped == null },
                    label = playing?.let { backLabel(sections, state, it) } ?: "",
                    onClick = {
                        val ref = checkNotNull(audio.current) { "The way back was pressed with nothing playing" }
                        val target = checkNotNull(currentSections.topItemFor(ref)) { "The way back was pressed for $ref, which is not in the list" }
                        scope.launch { listState.travelToTop(target, reducedMotion) }
                    },
                )
                // Another surah is being recited, one that is not in the list: say so, and offer to change over to the one on screen.
                val held = audio.held
                val recitesElsewhere = held != null && held.surah !in sections.firstSurah..sections.lastSurah
                // One thing at a time over the foot of the page, and none while somebody listens or reads on.
                val footIsFree = focus.shown && !audio.isPlaying && !recitesElsewhere && selection == null && tapped == null
                CorrectionCard(correction, visible = footIsFree, Modifier.align(Alignment.BottomCenter))
                TranslationOfferCard(offer, visible = footIsFree && correction.shown == null, Modifier.align(Alignment.BottomCenter))
                if (held != null && recitesElsewhere) {
                    SwitchSurahBanner(
                        playingName = metadata.surah(held.surah).transliteratedName,
                        thisName = topSurah.transliteratedName,
                        // A recitation that cannot say which ayah it is at leads to the start of its surah.
                        showLabel = if (audio.following) ReaderPageText.goToAyah(held.ayah) else ReaderPageText.goTo(metadata.surah(held.surah).transliteratedName),
                        onSwitch = { audio.onPlayFrom(top) },
                        onShow = audio.onShowHeld,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
                selection?.let { chosen ->
                    RangeBar(
                        surahName = metadata.surah(chosen.anchor.surah).transliteratedName,
                        selection = chosen,
                        onListen = {
                            audio.onPlayRange(chosen.passage.first, chosen.passage.last)
                            selection = null
                        },
                        onSave = {
                            ticks.saved()
                            personal.onSavePassage(chosen.passage)
                            selection = null
                        },
                        onCollect = {
                            sheets.openCollect(chosen.passage)
                            selection = null
                        },
                        onNote = {
                            sheets.openNotes(chosen.passage)
                            selection = null
                        },
                        onCopy = { clipboard.setText(AnnotatedString(passageText(state, quran, chosen.passage))) },
                        onShare = if (device.shareImage != null) {
                            { sheets.sharing.openShare(chosen.passage) }
                        } else device.shareText?.let { share ->
                            {
                                share(passageText(state, quran, chosen.passage))
                                selection = null
                            }
                        },
                        onClose = { selection = null },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }

        ReaderSheets(
            sheets = sheets,
            state = state,
            quran = quran,
            personal = personal,
            audio = audio,
            onChooseRange = {
                tapped = null
                selection = RangeSelection(it)
            },
            onRangeShared = { selection = null },
            device = device,
            mistakes = mistakes,
            correction = correction,
            loadTranslation = loadTranslation,
            surah = topSurah.number,
            surahSheet = surahSheet,
        )
    }
}

// How long the list must stand still before its position is saved, so scrolling does not write on every ayah.
private const val POSITION_SETTLE_MILLIS = 600L

// "Back to ayah 34", with the surah when the list holds several.
private fun backLabel(sections: ReaderSections, state: AppState.Ready, ref: AyahRef): String =
    if (sections.loaded == 1) ReaderPageText.backToAyah(ref.ayah) else ReaderPageText.backTo(state.metadata.surah(ref.surah).transliteratedName, ref.ayah)
