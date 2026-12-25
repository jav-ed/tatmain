package com.example.quran.feature.reader.list

import com.example.quran.core.design.layout.SCROLL_FADE_LENGTH
import com.example.quran.core.design.components.text.NoticeLink
import com.example.quran.core.design.layout.footFade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.onConsumedWindowInsetsChanged
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.quran.core.design.theme.TypographyPreview
import com.example.quran.core.design.typography.resized
import com.example.quran.core.design.typography.translationFace
import com.example.quran.core.settings.translation.AdditionalTranslationSizes
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.app.AppState
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.audio.LitWord
import com.example.quran.core.model.AyahRef
import com.example.quran.feature.reader.ayah.WordLight
import com.example.quran.feature.reader.ayah.bismillahWords
import com.example.quran.feature.reader.ayah.mayCarryBismillah
import com.example.quran.core.model.Quran
import com.example.quran.core.model.Sajdah
import com.example.quran.core.settings.ReaderLayout
import com.example.quran.core.settings.ReadingSizes
import com.example.quran.core.settings.ReaderMark
import com.example.quran.core.model.SavedAyahIndex
import com.example.quran.core.personal.HighlightColor
import com.example.quran.core.personal.Note
import com.example.quran.feature.reader.marks.BoundaryStrip
import com.example.quran.feature.reader.ayah.AyahRow
import com.example.quran.feature.reader.ayah.translation.shownTranslations
import com.example.quran.feature.reader.marks.boundaryLabels
import com.example.quran.feature.reader.marks.sajdahsOf
import com.example.quran.core.model.translation.FoundText
import com.example.quran.core.model.translation.Translation
import com.example.quran.feature.reader.ayah.translation.foundTranslation

// The strips and the prostration notes of one surah (R10), made once per surah and not once per ayah.
private class SurahMarks(val boundaries: Map<Int, String>, val sajdahs: Map<Int, Sajdah>)

/** What is marked on the list: the ayah a jump arrived at, the one being recited, the saved places, the colours, the notes and the run being chosen. */
internal class ListMarks(
    /** The ayah (or the range) a jump arrived at, marked until something is recited. */
    val startRange: ClosedRange<AyahRef>?,
    val current: AyahRef?,
    val savedAyahs: SavedAyahIndex,
    /** The colours the reader marked ayat with (feature P5). */
    val highlights: Map<AyahRef, HighlightColor>,
    /** The reader's notes by the first ayah they lie on (feature P4). */
    val notes: Map<AyahRef, List<Note>>,
    /** The run of ayat being chosen (feature P1), marked above everything else, or null. */
    val selection: ClosedRange<AyahRef>?,
    /** The ayah whose actions stand open in its card (feature R14), or null. */
    val tapped: AyahRef? = null,
    /** What the search found that sent the reader here. */
    val found: FoundText? = null,
    /** The word recited now, read only by the ayah of [current]. */
    val word: () -> LitWord? = { null },
)

/** What a touch on the list does. */
internal class ListTouches(
    val onOpenFacts: (surah: Int) -> Unit,
    val onAyahLongClick: (AyahRef) -> Unit,
    /** A tap on the mark of the notes under an ayah. */
    val onNotesClick: (AyahRef) -> Unit,
    /** A tap opens the actions or sets the end of a range. */
    val onAyahClick: ((AyahRef) -> Unit)?,
    val onZoomText: (sizes: ReadingSizes) -> Unit,
    /** A tap on the page outside the open card of the tapped ayah. */
    val onTapOutsideCard: () -> Unit,
    /** The way on beside the notice of a mistake we know of. */
    val notice: NoticeLink,
    /** What the open card of the tapped ayah holds (feature R14). */
    val actions: @Composable (AyahRef) -> Unit,
)

/**
 * The list of the reader (feature R12): each surah of [window] as its decorated header and its ayat, one after the
 * other, so the reader scrolls from the end of a surah into the next without a stop. An ayah is one item, and its
 * strip, if it has one, belongs to that item. [marked] says what is marked and [touches] what a touch does.
 */
@Composable
internal fun ReaderList(
    listState: LazyListState,
    window: ReaderWindowState,
    state: AppState.Ready,
    quran: Quran,
    layout: ReaderLayout,
    columnWidth: Dp,
    marked: ListMarks,
    touches: ListTouches,
    loadTranslation: suspend (id: String) -> Translation,
    modifier: Modifier = Modifier,
    /** Whether a picture goes on under the foot of the list (the floating player bar): its last line then fades instead of being cut. */
    endsInTheOpen: Boolean = false,
) {
    val sections = window.sections
    val marks = state.settings.marks
    val marksBySurah = remember(sections.firstSurah, sections.lastSurah, marks) {
        (sections.firstSurah..sections.lastSurah).associateWith { surah ->
            SurahMarks(boundaryLabels(quran.metadata, surah, marks), if (ReaderMark.Sajdah in marks) sajdahsOf(quran.metadata, surah) else emptyMap())
        }
    }
    val settings = state.settings
    // Pointer moves stay local. Publishing settings here would recompose the app and enqueue writes for every move.
    var preview by remember(settings.arabicSize, settings.translationSize, settings.extraTranslationIds) { mutableStateOf<ReadingSizes?>(null) }
    val typography = QuranTheme.typography
    val type = preview?.let { typography.resized(it.arabic, it.translation, translationFace(settings.translationId, settings.translationFont), settings.lineSpacing) } ?: typography
    // The Madani text carries the Bismillah in the first ayah of a surah; the word times count it apart, so its words are left out there.
    val script = settings.arabicFont.script
    val bismillahWords = remember(quran, script) { bismillahWords(quran, script) }
    val translations = shownTranslations(state, preview)
    val beside = foundTranslation(state, marked.found, layout, preview?.translation ?: settings.translationSize, loadTranslation)
    val choices = translations.sizeChoices
    val gestures = modifier.widthIn(max = columnWidth).fillMaxSize().background(QuranTheme.colors.veil)
        .closeOnTapOutsideCard(marked.tapped, listState, touches.onTapOutsideCard)
        .pinchToZoom(onFinish = { completed ->
            val sizes = preview
            preview = null
            if (completed && sizes != null) {
                choices?.commitZoom(sizes.additional)
                touches.onZoomText(sizes)
            }
        }) { factor ->
            val sizes = preview ?: ReadingSizes(settings.arabicSize, settings.translationSize, choices?.state?.value ?: AdditionalTranslationSizes())
            preview = sizes.zoomed(settings.extraTranslationIds, factor)
        }
    // With no player bar the list reaches the foot of the screen, and the words fade out behind the buttons of the phone. A bar that stands below the screen has taken that room already.
    var taken by remember { mutableStateOf(WindowInsets(0, 0, 0, 0)) }
    val buttons = WindowInsets.navigationBars.exclude(taken).asPaddingValues().calculateBottomPadding()
    // The words are gone where the marks of the buttons begin, a quarter into their bar.
    val clear = if (endsInTheOpen) 0.dp else buttons * 0.75f
    val fade = if (endsInTheOpen) SCROLL_FADE_LENGTH else if (buttons > 0.dp) clear + SCROLL_FADE_LENGTH else 0.dp
    // Keep the touch surface outside the changing type preview so both fingers stay tracked across reflow.
    Box(gestures.onConsumedWindowInsetsChanged { taken = it }) {
        TypographyPreview(type) {
            LazyColumn(state = listState, modifier = if (fade > 0.dp) Modifier.fillMaxSize().footFade(listState, fade, clear) else Modifier.fillMaxSize()) {
                for (surah in sections.firstSurah..sections.lastSurah) {
                    val info = quran.metadata.surah(surah)
                    val arabicAyahs = quran.arabicIn(settings.arabicFont.script).surah(surah)
                    val translationTexts = translations.textsOf(state, surah)
                    val surahMarks = marksBySurah.getValue(surah)
                    item(key = "header:$surah") { SurahHeader(info, onOpenFacts = { touches.onOpenFacts(surah) }, bismillah = quran.cardBismillah(settings.arabicFont.script, surah)) }
                    items(arabicAyahs.size, key = { ayahItemKey(surah, it + 1) }) { index ->
                        val ayah = index + 1
                        val ref = AyahRef(surah, ayah)
                        // The strip belongs to the item of the ayah, so an ayah is still one item.
                        surahMarks.boundaries[ayah]?.let { BoundaryStrip(it) }
                        val found = marked.found?.takeIf { it.ref == ref }
                        // Somebody who reads the Arabic alone sees a translation only at the ayah where the search found it.
                        val foundAlone = beside.takeIf { found != null && !layout.showsTranslation }
                        AyahRow(
                            // Stable metadata identity for headless/device automation; lazy-list neighbours are not fixed numeric indexes.
                            modifier = Modifier.testTag("reader-ayah-$ref"),
                            ayah = ayah,
                            arabic = arabicAyahs[index],
                            translations = if (foundAlone != null) listOf(foundAlone) else translations.linesOf(translationTexts, index, found, beside.takeIf { found != null }),
                            layout = if (foundAlone != null) ReaderLayout.Stacked else layout,
                            highlighted = if (marked.selection != null) ref in marked.selection else if (marked.current != null) marked.current == ref else marked.startRange?.contains(ref) == true,
                            playing = marked.current == ref,
                            following = marked.current != null,
                            light = if (marked.current == ref) WordLight(if (ref.mayCarryBismillah) bismillahWords else 0) { marked.word()?.takeIf { it.ayah == ref } } else null,
                            saved = ref in marked.savedAyahs,
                            mark = marked.highlights[ref],
                            notes = marked.notes[ref] ?: emptyList(),
                            onNotesClick = { touches.onNotesClick(ref) },
                            sajdah = surahMarks.sajdahs[ayah],
                            digits = state.settings.digits,
                            onLongClick = { touches.onAyahLongClick(ref) },
                            onClick = touches.onAyahClick?.let { click -> { click(ref) } },
                            actions = { touches.actions(ref) },
                            actionsShown = marked.tapped == ref,
                            notice = touches.notice,
                        )
                    }
                }
            }
        }
    }
    // The LazyColumn has now composed its new provider; apply the pending index before its next measurement, not against the old item count.
    SideEffect { window.applyAnchor(listState) }
}
