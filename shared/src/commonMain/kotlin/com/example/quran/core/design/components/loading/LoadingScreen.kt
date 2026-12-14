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
import com.example.quran.core.design.marks.quran.book.QURAN_BOOK_WIDTH
import com.example.quran.core.design.marks.quran.book.QuranBook
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.signature.TatmainName
import com.example.quran.core.design.signature.TatmainReflection
import com.example.quran.core.design.theme.QuranTheme
import kotlinx.coroutines.delay

private const val MESSAGE = "Getting everything ready"
private const val LATE_MILLIS = 1_500L

/** Only the status waits. The app can leave this screen on any frame. */
@Composable
fun LoadingScreen(modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    BoxWithConstraints(modifier.fillMaxSize().background(colors.background).safeDrawingPadding()) {
        val landscape = maxWidth >= Spacing.wideScreenFrom && maxHeight < 540.dp
        // Give enlarged text the room first. Very short windows can still scroll.
        val compact = maxHeight < 720.dp && (isLargeText() || !landscape && maxHeight < 540.dp)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
                .padding(vertical = if (compact) Spacing.s else Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (landscape) {
                Row(Modifier.widthIn(max = 780.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    LoadingMark(compact, Modifier.weight(1f))
                    LoadingWords(compact, Modifier.weight(1f))
                }
            } else {
                LoadingMark(compact)
                Spacer(Modifier.height(if (compact) Spacing.s else Spacing.l))
                LoadingWords(compact)
            }
            LoadingStatus(compact)
        }
    }
}

@Composable
private fun LoadingMark(compact: Boolean, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        QuranText("Bismillah", QuranTheme.typography.title, color = QuranTheme.colors.ornamentText)
        Spacer(Modifier.height(if (compact) Spacing.m else Spacing.xxl))
        QuranBook(Modifier.width(if (compact) 106.dp else QURAN_BOOK_WIDTH))
    }
}

@Composable
private fun LoadingWords(compact: Boolean, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        TatmainName(QuranTheme.colors.text)
        Spacer(Modifier.height(if (compact) Spacing.m else Spacing.xl))
        TatmainReflection(QuranTheme.colors.text)
    }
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
