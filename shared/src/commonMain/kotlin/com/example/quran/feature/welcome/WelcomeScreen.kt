package com.example.quran.feature.welcome

import com.example.quran.core.language.words.WelcomeText
import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.quran.book.QURAN_BOOK_WAIT_SECONDS
import com.example.quran.core.design.marks.quran.book.QURAN_BOOK_WIDTH
import com.example.quran.core.design.marks.quran.book.QuranBook
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.text.QuranTextState
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.ReadingSettings

/**
 * The notice of an early release around the reading preferences. It belongs to About the app, so the entry hands it in (a feature never imports another):
 * it draws `content` and gives it the way to open the notice, or null when there is none.
 */
typealias ReleaseNotice = @Composable (content: @Composable (onOpenRelease: (() -> Unit)?) -> Unit) -> Unit

// The language comes first, because every later step is words (owner, 2026-12-25).
private enum class WelcomeStep { Language, Introduction, Background, Preferences }

/** The page of the background with its ways on: back, on to the next step and out. */
typealias BackgroundStep = @Composable (onBack: () -> Unit, onContinue: () -> Unit, onSkip: () -> Unit) -> Unit

/** The steps share one first-run entry so Skip and Start reading leave Home underneath. */
@Composable
fun WelcomeScreen(
    text: QuranTextState,
    settings: ReadingSettings,
    translations: List<TranslationChoice>,
    onOpenTranslations: () -> Unit,
    onOpenReciters: () -> Unit,
    onShown: () -> Unit,
    releaseNotice: ReleaseNotice,
    /** The step that asks for the background ([WelcomeBackground]), or null on a device that downloads nothing: then it is not asked. */
    background: BackgroundStep?,
    onStart: () -> Unit,
    onSkip: () -> Unit,
    onChange: ((ReadingSettings) -> ReadingSettings) -> Unit,
) {
    LaunchedEffect(Unit) { onShown() }
    // Returning from the reciter picker must leave the reader on the choices step.
    var step by rememberSaveable { mutableStateOf(WelcomeStep.Language) }
    val steps = WelcomeStep.entries.filter { it != WelcomeStep.Background || background != null }
    val back = { step = steps[steps.indexOf(step) - 1] }
    val next = { step = steps[steps.indexOf(step) + 1] }
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = step != WelcomeStep.Language, onBackCompleted = back)
    val quran = (text as? QuranTextState.Available)?.quran
    Crossfade(step, animationSpec = motionSpec(), label = "Welcome steps") { shown ->
        when (shown) {
            WelcomeStep.Language -> WelcomeLanguage(settings, translations, onChange, onContinue = next)
            WelcomeStep.Introduction -> WelcomeIntroduction(settings.welcomeScene, quran, onContinue = next, onSkip = onSkip)
            WelcomeStep.Background -> checkNotNull(background) { "The background is asked only where there is a step for it" }(back, next, onSkip)
            WelcomeStep.Preferences -> releaseNotice { onRelease ->
                ReadingPreferences(quran?.bismillah, settings, translations, onOpenTranslations, onOpenReciters, onChange,
                    onRelease, back, onStart, onSkip)
            }
        }
    }
}

@Composable
private fun ReadingPreferences(
    bismillah: String?,
    settings: ReadingSettings,
    translations: List<TranslationChoice>,
    onOpenTranslations: () -> Unit,
    onOpenReciters: () -> Unit,
    onChange: ((ReadingSettings) -> ReadingSettings) -> Unit,
    onRelease: (() -> Unit)?,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onSkip: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(QuranTheme.colors.background).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = Spacing.readingColumn).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                IconSymbolButton(LucideIcons.ArrowLeft, SharedPagesText.back, onBack, Modifier.size(Spacing.touchTarget))
                QuranText(WelcomeText.readingPreferences, QuranTheme.typography.barTitle, Modifier.weight(1f))
                SkipButton(onSkip)
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.pageSide, vertical = Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.l),
            ) {
                WelcomeCard(bismillah)
                // Reserve the book's space from the start so the choices stay still as it opens.
                QuranBook(
                    Modifier.align(Alignment.CenterHorizontally).width(QURAN_BOOK_WIDTH),
                    startDelaySeconds = QURAN_BOOK_WAIT_SECONDS,
                )
                WelcomeChoices(settings, translations, onOpenTranslations, onOpenReciters, onChange)
                if (onRelease != null) {
                    MenuRow(SharedPagesText.aboutThisRelease, WelcomeText.releaseLine,
                        onRelease, icon = LucideIcons.ScrollText)
                }
            }
            StartBar(onStart = onStart)
        }
    }
}
