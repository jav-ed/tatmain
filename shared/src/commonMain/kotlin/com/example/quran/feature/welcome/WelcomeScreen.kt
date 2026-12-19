package com.example.quran.feature.welcome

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
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.quran.book.QURAN_BOOK_WAIT_SECONDS
import com.example.quran.core.design.marks.quran.book.QURAN_BOOK_WIDTH
import com.example.quran.core.design.marks.quran.book.QuranBook
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.QuranTextState
import com.example.quran.core.model.TranslationChoice
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.feature.settings.about.news.EarlyReleaseNotice

/** Both steps share one first-run entry so Skip and Start reading leave Home underneath. */
@Composable
fun WelcomeScreen(
    text: QuranTextState,
    settings: ReadingSettings,
    translations: List<TranslationChoice>,
    onOpenTranslations: () -> Unit,
    onOpenReciters: () -> Unit,
    onShown: () -> Unit,
    onFeedback: () -> Unit,
    onStart: () -> Unit,
    onSkip: () -> Unit,
) {
    LaunchedEffect(Unit) { onShown() }
    // Returning from the reciter picker must leave the reader on the choices step.
    var choosing by rememberSaveable { mutableStateOf(false) }
    val back = { choosing = false }
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = choosing, onBackCompleted = back)
    val quran = (text as? QuranTextState.Available)?.quran
    Crossfade(choosing, animationSpec = motionSpec(), label = "Welcome steps") { preferences ->
        if (preferences) {
            EarlyReleaseNotice(onFeedback) { onRelease ->
                ReadingPreferences(quran?.bismillah, settings, translations, onOpenTranslations, onOpenReciters,
                    onRelease, back, onStart, onSkip)
            }
        } else {
            WelcomeIntroduction(settings.welcomeScene, quran, onContinue = { choosing = true }, onSkip = onSkip)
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
    onRelease: (() -> Unit)?,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onSkip: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(QuranTheme.colors.background).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = Spacing.readingColumn).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                IconSymbolButton(LucideIcons.ArrowLeft, "Back", onBack, Modifier.size(Spacing.touchTarget))
                QuranText("Reading preferences", QuranTheme.typography.barTitle, Modifier.weight(1f))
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
                WelcomeChoices(settings, translations, onOpenTranslations, onOpenReciters)
                if (onRelease != null) {
                    MenuRow("About this release", "Tatmain’s first public release. Your feedback helps us improve it.",
                        onRelease, icon = LucideIcons.ScrollText)
                }
            }
            StartBar(onStart)
        }
    }
}
