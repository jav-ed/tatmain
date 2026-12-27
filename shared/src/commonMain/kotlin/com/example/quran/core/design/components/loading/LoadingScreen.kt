package com.example.quran.core.design.components.loading

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.marks.tatmain.TatmainDrop
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.signature.TatmainName
import com.example.quran.core.design.signature.TatmainReflection
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.DownloadsSheetText
import com.example.quran.core.language.words.PlayerQueueText
import kotlinx.coroutines.delay

private val MESSAGE: String get() = DownloadsSheetText.gettingReady
private const val LATE_MILLIS = 1_500L

// Android's splash draws the drop (splash_drop.xml) in the middle of the window, its 108-unit icon at 288 dp. The drop's 64-unit square is
// 48 of those units, so 128 dp tall and half as wide. The loading screen draws its drop on the same pixels in the same ink on the same page
// (splash_themes.xml), so the splash gives way without a move and only the words come in (owner, 2026-12-18).
private val DROP_HEIGHT = 288.dp * 48 / 108
private val DROP_WIDTH = DROP_HEIGHT / 2

/** Only the status waits. The app can leave this screen on any frame. */
@Composable
fun LoadingScreen(modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    // The words come in around the drop at once; with less motion they are simply there.
    var arrived by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { arrived = true }
    val words by animateFloatAsState(if (arrived) 1f else 0f, motionSpec(), label = "Loading words")
    BoxWithConstraints(modifier.fillMaxSize().background(colors.background)) {
        val landscape = maxWidth >= Spacing.wideScreenFrom && maxHeight < 540.dp
        // Give enlarged text the room first. Very short windows can still scroll.
        val compact = maxHeight < 720.dp && (isLargeText() || !landscape && maxHeight < 540.dp)
        // No insets here: the splash centres its drop in the whole window, so this one is centred in the whole window too.
        TatmainDrop(colors.text, Modifier.align(Alignment.Center).size(DROP_WIDTH, DROP_HEIGHT))
        val fade = Modifier.graphicsLayer { alpha = words }
        if (landscape) {
            Row(Modifier.fillMaxSize().safeDrawingPadding(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).padding(end = Spacing.xl), contentAlignment = Alignment.CenterEnd) { Bismillah(fade) }
                Spacer(Modifier.width(DROP_WIDTH))
                Column(Modifier.weight(1f).padding(start = Spacing.xl).then(fade), horizontalAlignment = Alignment.CenterHorizontally) {
                    LoadingWords(compact)
                }
            }
        } else {
            // Equal halves above and below the drop keep it where the splash drew it; only the sides keep clear of the system's cut-outs.
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
                Box(Modifier.weight(1f).fillMaxWidth().padding(bottom = if (compact) Spacing.m else Spacing.xl), contentAlignment = Alignment.BottomCenter) {
                    Bismillah(fade)
                }
                Spacer(Modifier.height(DROP_HEIGHT))
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = if (compact) Spacing.m else Spacing.xl).then(fade),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { LoadingWords(compact) }
            }
        }
    }
}

@Composable
private fun Bismillah(modifier: Modifier) {
    QuranText(PlayerQueueText.bismillah, QuranTheme.typography.title, modifier, color = QuranTheme.colors.ornamentText)
}

@Composable
private fun ColumnScope.LoadingWords(compact: Boolean) {
    TatmainName(QuranTheme.colors.text)
    Spacer(Modifier.height(if (compact) Spacing.m else Spacing.xl))
    TatmainReflection(QuranTheme.colors.text)
    LoadingStatus(compact)
}

@Composable
private fun LoadingStatus(compact: Boolean) {
    var late by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(LATE_MILLIS)
        late = true
    }
    val opacity by animateFloatAsState(if (late) 1f else 0f, motionSpec(), label = "Loading status")
    // Reserve the line so the composition stays still. Assistive technology gets the status immediately.
    QuranText(MESSAGE, QuranTheme.typography.caption,
        Modifier.padding(top = if (compact) Spacing.m else Spacing.xxl, start = Spacing.pageSide, end = Spacing.pageSide)
            .graphicsLayer { alpha = opacity }
            .clearAndSetSemantics {
                contentDescription = MESSAGE
                liveRegion = LiveRegionMode.Polite
            },
        color = QuranTheme.colors.textSecondary, textAlign = TextAlign.Center)
}
