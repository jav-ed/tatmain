package com.example.quran.feature.dua.page

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.controls.AaButton
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.pages.SheetHost
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.emblems.emblemMark
import com.example.quran.core.design.marks.markDrawOnMillis
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.pageIsArriving
import com.example.quran.core.design.motion.riseIn
import com.example.quran.core.dua.Dua
import com.example.quran.core.dua.DuaCatalog
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.settings.ReaderLayout
import com.example.quran.feature.dua.DuaListening
import com.example.quran.feature.dua.DuaSharing
import com.example.quran.feature.dua.DuaWords
import com.example.quran.feature.dua.SavedDuas
import com.example.quran.feature.dua.emblemOfTopic
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * One dua (Project_Manag/Docs/Dua/Redesign/pages.md): a list that builds only the cards in view, so a dua of twenty-two passages does not compose them all. It begins with the hero (the topic, the name
 * and what the dua is), has a card for each passage, and ends with the foot that leads to the dua before and after it in its topic. The bar says "Duas" until the dua's name has scrolled away and then
 * says the name. A dua of more than [PILL_FROM] passages shows a pill that says which passage the reader is at and opens a sheet to jump to another. A dua of the Sunnah is one card with its wording.
 *
 * It opens on [startId]; the foot changes the dua on this page, so Back leaves for where the reader came from and does not walk back through every dua looked at. A passage of the Quran is drawn by
 * [passageText], which the entry fills with the reader's own text (the Arabic and the translations the reader chose, exactly as imported): this feature never holds Quran text. [onOpenInReader]
 * opens the reader at the passage, and Back from there returns to this page. At the last dua of its topic the foot leads back to the topic ([onOpenTopic]).
 *
 * The "Aa" button on the bar opens the sheet of the reader's own choices ([readingSheet], handed in by the entry because the features never import each other): the size, the theme and what the cards
 * show, the Arabic, the translation or both ([layout]). One set of choices for the reader and for the duas, so the two can never disagree.
 *
 * [listening] is what the page knows about hearing the dua (null where the build cannot): each passage has its Listen under its card, and a dua of several passages has one on its hero that plays them all,
 * passage after passage, with the page bringing each card into view as its turn comes. The foot ends what is heard before it changes the dua.
 *
 * [sharing] is what the page knows about sending a passage out (null where the build cannot): each card has its Share, which opens the reader's own sheets (the choice of text or picture, the card of the
 * picture), hosted over the page like its own. Back closes them before it leaves the page.
 *
 * [saved] is what the reader saved of the duas: the heart on the bar saves this dua or takes it out of the reader's duas, and the first page shows what was saved (block Z-D14 of the duas redesign).
 */
@Composable
fun DuaScreen(
    catalog: DuaCatalog,
    metadata: QuranMetadata,
    startId: String,
    layout: ReaderLayout,
    passageText: @Composable (SavedPassage) -> Unit,
    readingSheet: @Composable (onClose: () -> Unit) -> Unit,
    listening: DuaListening?,
    sharing: DuaSharing?,
    saved: SavedDuas,
    onOpenInReader: (SavedPassage) -> Unit,
    onOpenTopic: (categoryId: String) -> Unit,
    onBack: () -> Unit,
) {
    var currentId by rememberSaveable { mutableStateOf(startId) }
    val dua = catalog.dua(currentId)
    val topic = catalog.category(dua.categoryId)
    val siblings = catalog.inCategory(topic.id)
    val index = siblings.indexOf(dua)
    val passages = (dua as? Dua.FromQuran)?.passages.orEmpty()
    val emblem = remember(topic.id) { emblemOfTopic(topic.id) }
    val emblemParts = remember(emblem) { emblemMark(emblem).parts.size }
    // A new dua starts at its top, with a list state of its own and its own measure of the hero.
    val state = key(currentId) { rememberLazyListState() }
    var titleHeight by remember(currentId) { mutableIntStateOf(0) }
    val nameShown by remember(state) { derivedStateOf { heroTitleIsGone(state.layoutInfo, titleHeight) } }
    val current by remember(state, passages.size) {
        derivedStateOf { if (passages.size > PILL_FROM) currentPassage(visibleCards(state.layoutInfo, passages.size), passages.size, atEnd = !state.canScrollForward) else null }
    }
    val arriving = pageIsArriving(DuaDelays.settledAfter(maxOf(passages.size, 1), emblemParts))

    var jumpOpen by rememberSaveable { mutableStateOf(false) }
    var readingOpen by rememberSaveable { mutableStateOf(false) }
    var jumped by remember(currentId) { mutableIntStateOf(NO_CARD) }
    val scope = rememberCoroutineScope()
    val reduced = LocalSystemReducesMotion.current
    // The gold edge of the card jumped to stays for about a second, then goes.
    LaunchedEffect(jumped) {
        if (jumped == NO_CARD) return@LaunchedEffect
        delay(JUMP_GOLD_MILLIS)
        jumped = NO_CARD
    }
    // The hero is item 0 and the cards follow it, so the card of passage n is item n. With less motion the list is simply there.
    val jump = { number: Int ->
        jumpOpen = false
        jumped = number
        scope.launch { if (reduced) state.scrollToItem(number) else state.animateScrollToItem(number) }
        Unit
    }

    // True while the whole dua is heard from the hero (and not one passage from its card): only then the page follows the sound from card to card.
    var wholeRun by remember(currentId) { mutableStateOf(false) }
    val sounding = listening?.hearing?.sounding
    LaunchedEffect(sounding, wholeRun) {
        val passage = sounding ?: return@LaunchedEffect
        // The first card is where the reader is; the card of a passage is item passage + 1, after the hero.
        if (!wholeRun || passage == 0) return@LaunchedEffect
        if (reduced) state.scrollToItem(passage + 1) else state.animateScrollToItem(passage + 1)
    }
    val wholeDua: (@Composable () -> Unit)? = if (listening != null && passages.size > 1 && passages.all { listening.startsAtAyah(it.surah) }) {
        {
            ListenButton(
                listenStateOfDua(listening.hearing), DuaWords.LISTEN_TO_DUA, passageNumber = null,
                onListen = { wholeRun = true; listening.onListen(passages, 0, true) }, onPause = listening.onPause, onResume = listening.onResume,
            )
        }
    } else null

    BoxWithConstraints(Modifier.fillMaxSize()) {
        LazyPageScaffold(
            onBack,
            barTitle = { room -> DuaBarTitle(dua.title, nameShown, room) },
            state = state,
            // The heart saves this dua, "Aa" opens the reader's choices; the arrow of the bar is the only one on top.
            actions = {
                SaveHeart(saved.isSaved(dua.id)) { nowSaved -> saved.set(dua.id, nowSaved) }
                AaButton({ readingOpen = true })
            },
        ) {
            item(key = "${dua.id}:hero") { DuaHero(emblem, topic.title, dua.title, DuaWords.sizeLine(dua, metadata), arriving, { titleHeight = it }, Modifier.riseIn(0, arriving), action = wholeDua) }
            when (dua) {
                is Dua.FromQuran -> itemsIndexed(passages, key = { number, _ -> "${dua.id}:$number" }) { number, passage ->
                    PassageCard(
                        number = if (passages.size > 1) number + 1 else null,
                        place = DuaWords.passagePlace(passage, metadata),
                        jumped = jumped == number + 1,
                        heard = sounding == number,
                        listening = listening?.let { heard ->
                            PassageListening(
                                state = listenStateOf(heard.hearing, number, passage.ayahCount, heard.startsAtAyah(passage.surah)),
                                onListen = { wholeRun = false; heard.onListen(passages, number, false) },
                                onPause = heard.onPause, onResume = heard.onResume, onChooseReciter = heard.onChooseReciter,
                            )
                        },
                        onShare = sharing?.let { send -> { send.share(passage) } },
                        onOpenInReader = { onOpenInReader(passage) },
                        modifier = Modifier.padding(bottom = Spacing.l).riseIn(DuaDelays.card(number), arriving),
                    ) { passageText(passage) }
                }
                is Dua.FromSunnah -> item(key = "${dua.id}:wording") { SunnahCard(dua, layout, Modifier.padding(bottom = Spacing.l).riseIn(DuaDelays.card(0), arriving)) }
            }
            item(key = "${dua.id}:foot") {
                val next = siblings.getOrNull(index + 1)
                // The last dua of a topic has no next one: its card leads back to the topic instead.
                val card = if (next != null) FootCard(DuaWords.NEXT_DUA, next.title, DuaWords.sizeLine(next, metadata), LucideIcons.ArrowRight) else FootCard(DuaWords.BACK_TO, topic.title, null, LucideIcons.ArrowLeft)
                DuaFoot(
                    hasPrevious = index > 0,
                    position = DuaWords.position(index + 1, siblings.size),
                    card = card,
                    onPrevious = { listening?.onStop?.invoke(); currentId = siblings[index - 1].id },
                    onCard = { if (next != null) { listening?.onStop?.invoke(); currentId = next.id } else onOpenTopic(topic.id) },
                    modifier = Modifier.riseIn(DuaDelays.foot(maxOf(passages.size, 1)), arriving),
                )
            }
            // The pill floats over the foot of the list at its end, so the list keeps that room free for the card under it.
            if (passages.size > PILL_FROM) item(key = "${dua.id}:pill-room") { Spacer(Modifier.height(PILL_ROOM)) }
        }
        PositionPill(current, passages.size) { jumpOpen = true }
        // Back closes the sheet that is open before it leaves the page. Only one of them can be open: the dim layer of the one covers the buttons that open the others.
        NavigationBackHandler(
            rememberNavigationEventState(NavigationEventInfo.None),
            isBackEnabled = jumpOpen || readingOpen || sharing?.isOpen == true,
            onBackCompleted = { jumpOpen = false; readingOpen = false; sharing?.close?.invoke() },
        )
        SheetHost(visible = jumpOpen, onDismiss = { jumpOpen = false }) {
            JumpSheet(passages, metadata, current ?: 1, minOf(SHEET_HEIGHT, maxHeight * SHEET_SHARE), onJump = jump, onClose = { jumpOpen = false })
        }
        SheetHost(visible = readingOpen, onDismiss = { readingOpen = false }) { readingSheet { readingOpen = false } }
        sharing?.sheets?.invoke(this)
    }
}

/** A dua with more passages than this has the pill and its sheet; one with up to three is seen without them. */
private const val PILL_FROM = 3

// The room the pill needs at the end of the list: its own height (48 dp) and the margin around it.
private val PILL_ROOM = 72.dp

// The sheet is as high as its rows need, at most this, and never more than this share of the screen (the same 640 dp as the other sheets that hold a list).
private val SHEET_HEIGHT = 640.dp
private const val SHEET_SHARE = 0.85f

private const val NO_CARD = 0
private const val JUMP_GOLD_MILLIS = 1000L

/**
 * When the parts of the page of a dua arrive (Project_Manag/Docs/Dua/Redesign/emblems_And_Motion.md): the hero at once while its emblem draws itself on, then the first three cards 40 ms apart and the foot
 * after the last of them; a card past the third comes with the third, because the cards below the screen when the page opens are not waited for. It plays once when the page opens and not again after a
 * turn of the phone, a scroll, a jump or a step to the next dua.
 */
internal object DuaDelays {
    private const val CARDS_START = 60
    private const val CARD_STEP = 40
    private const val STAGGERED_CARDS = 3
    private const val SETTLE_MARGIN = 100

    /** When the card of the passage at [index] (from 0) comes in. */
    fun card(index: Int) = CARDS_START + CARD_STEP * index.coerceAtMost(STAGGERED_CARDS - 1)

    /** When the foot comes in, after the last of the [cards] that wait their turn. */
    fun foot(cards: Int) = CARDS_START + CARD_STEP * cards.coerceAtMost(STAGGERED_CARDS)

    /** The moment everything has arrived, when the page stops counting as arriving: the foot has come in and the emblem of the hero (of [emblemParts] parts) has finished drawing itself. */
    fun settledAfter(cards: Int, emblemParts: Int) = maxOf(foot(cards) + Motion.STANDARD_MILLIS, markDrawOnMillis(emblemParts)) + SETTLE_MARGIN
}
