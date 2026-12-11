package com.example.quran.core.design.components.loading

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import kotlinx.coroutines.delay

private const val MESSAGE = "Getting everything ready"
private const val LATE_MILLIS = 1_500L
private const val WORD_DP = 40
private const val WORD_LINE_DP = 48

/**
 * The first thing a reader sees, while the Quran is read (N11, 2026-10-22): the Bismillah in our own letters, large, on the paper of the reader's own theme, with the soft light of [LoadingBanner]
 * crossing it, and nothing else. The words of what is going on come in only when the wait is longer than usual: a load that lasts a second flashed a sentence nobody had the time to read. A screen reader
 * hears the sentence at once. The Quran is not loaded yet, so the word is Latin letters, which are ours to write (the Arabic as imported takes its place in every banner once it is there). The word is a
 * name and not a text to read, so it keeps its size at the largest text size, where the sentence under it takes the room it needs.
 */
@Composable
fun LoadingScreen(modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    var late by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(LATE_MILLIS)
        late = true
    }
    // A size in dp that the text size of the phone does not scale: the word is the one thing on the screen and would not fit at twice its size.
    val word = with(LocalDensity.current) { typography.title.copy(fontSize = WORD_DP.dp.toSp(), lineHeight = WORD_LINE_DP.dp.toSp()) }
    Box(
        modifier.fillMaxSize().background(colors.background).padding(horizontal = Spacing.pageSide).padding(bottom = Spacing.xxl).clearAndSetSemantics {
            contentDescription = "Bismillah. $MESSAGE"
            liveRegion = LiveRegionMode.Polite
        },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            QuranText("Bismillah", word, Modifier.loadingLight(), color = colors.ornament)
            AnimatedVisibility(late, enter = fadeIn(motionSpec())) {
                QuranText(MESSAGE, typography.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
            }
        }
    }
}
