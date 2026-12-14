package com.example.quran.core.design.marks.quran.book

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.QuranTheme

val QURAN_BOOK_WIDTH = 176.dp

// Let the reader see the greeting first. Regular startup begins with the illuminated binding immediately.
const val QURAN_BOOK_WAIT_SECONDS = 1f

/** Shared by startup, Reading preferences and the full-page wait. It never gates navigation. */
@Composable
fun QuranBook(modifier: Modifier = Modifier, startDelaySeconds: Float = 0f) {
    val reduced = LocalSystemReducesMotion.current
    val clock = remember { Animatable(if (reduced) BOOK_TOTAL_SECONDS else 0f) }
    LaunchedEffect(reduced, startDelaySeconds) {
        if (reduced) clock.snapTo(BOOK_TOTAL_SECONDS)
        else if (clock.value < BOOK_TOTAL_SECONDS) {
            clock.animateTo(
                BOOK_TOTAL_SECONDS, tween(
                    durationMillis = ((BOOK_TOTAL_SECONDS - clock.value) * 1000).toInt(),
                    delayMillis = (startDelaySeconds * 1000).toInt(),
                    easing = LinearEasing,
                )
            )
        }
    }
    val dark = QuranTheme.colors.isDark
    val leaf = remember { LeafGeometry() }
    // Read the clock only while drawing. The open book has no running animation.
    Canvas(modifier.aspectRatio(BOOK_VIEW_WIDTH / BOOK_VIEW_HEIGHT)) {
        drawBook(BookPose(if (reduced) BOOK_TOTAL_SECONDS else clock.value), dark, leaf)
    }
}
