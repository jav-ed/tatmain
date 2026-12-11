package com.example.quran.feature.welcome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.quran.book.QURAN_BOOK_WAIT_SECONDS
import com.example.quran.core.design.marks.quran.book.QURAN_BOOK_WIDTH
import com.example.quran.core.design.marks.quran.book.QuranBook
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranTextState
import com.example.quran.core.model.TranslationChoice
import com.example.quran.core.settings.ReadingSettings

/** The ayah that opens the Quran. Its text is the Bismillah, and it is shown exactly as imported. */
private val BISMILLAH = AyahRef(1, 1)

/**
 * The first-run page (feature SD5): the one deep card with the Bismillah, the greeting and the wish ([WelcomeCard]), the Quran opening under it ([QuranBook]), the two choices a reader makes first on the paper under it (the translation
 * and the reciter, [WelcomeChoices]) and the bar at the foot with "Start reading" ([StartBar]); "Skip" is at the top end. Skipping and starting both leave the page and change nothing the reader
 * did not choose. Each choice applies at once, over the same settings as the menu, so the reader can change any of it there later. The page tells [onShown] when it appears, so a launch that
 * was cut short does not bring it back: seeing it once is enough. The look and why: Project_Manag/Docs/Design/Navigation/welcome_Page.md.
 *
 * Not asked yet, each for a reason: the interface language (the app speaks English only for now), and a first download (downloads wait for
 * the audio route, see Project_Manag/Docs/Decisions/audio_Route.md).
 */
@Composable
fun WelcomeScreen(
    /** The Quran text, for the Bismillah on the card: the page opens without it, and the card says the word in our own letters until it is here. */
    text: QuranTextState,
    settings: ReadingSettings,
    translations: List<TranslationChoice>,
    onChange: ((ReadingSettings) -> ReadingSettings) -> Unit,
    /** Opens the page of the reciters, where a voice is chosen. */
    onOpenReciters: () -> Unit,
    onShown: () -> Unit,
    /** "Start reading": where the reading begins. */
    onStart: () -> Unit,
    /** "Skip": the page is left for the home, nothing begins. */
    onSkip: () -> Unit,
) {
    LaunchedEffect(Unit) { onShown() }
    Box(Modifier.fillMaxSize().background(QuranTheme.colors.background).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = Spacing.readingColumn).fillMaxSize()) {
            // The padding at the end hands back the room inside the button, so the word "Skip" stands on the margin of the page.
            Box(Modifier.fillMaxWidth().padding(end = Spacing.s), contentAlignment = Alignment.CenterEnd) { SkipButton(onSkip) }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.pageSide, vertical = Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.l),
            ) {
                WelcomeCard((text as? QuranTextState.Available)?.quran?.arabic?.ayah(BISMILLAH))
                // The Bismillah is the first thing the reader sees; the Quran opens under it after a moment, the one picture of the page that moves.
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { QuranBook(Modifier.width(QURAN_BOOK_WIDTH), startDelaySeconds = QURAN_BOOK_WAIT_SECONDS) }
                WelcomeChoices(settings, translations, onChange, onOpenReciters)
            }
            StartBar(onStart)
        }
    }
}
