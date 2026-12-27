package com.example.quran.feature.reader.aids

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.ReaderPageText
import com.example.quran.core.settings.AutoScrollSpeed

/**
 * The reader's auto-scroll (feature R13): a round button over the bottom end of the text, and the scrolling it starts. It is only there while a
 * [speed] is chosen. It starts paused, so opening the reader never sets the text moving. A finger on the text stops it, the button starts it
 * again from where the text is, and it stops by itself at the end of the Quran. While a recitation plays [recitationPlaying] the reader
 * already moves with the voice, so the two never fight: the scrolling waits and goes on after the recitation. A run of ayat being chosen
 * ([hidden]) takes the button away.
 */
@Composable
fun BoxScope.AutoScrollControl(listState: LazyListState, speed: AutoScrollSpeed, recitationPlaying: Boolean, hidden: Boolean) {
    if (speed == AutoScrollSpeed.Off) return
    var started by remember { mutableStateOf(false) }
    val running = started && !recitationPlaying && !hidden
    val pixelsPerSecond = with(LocalDensity.current) { speed.dpPerSecond.dp.toPx() }

    LaunchedEffect(listState, running) {
        if (!running) return@LaunchedEffect
        listState.interactionSource.interactions.collect { if (it is DragInteraction.Start) started = false }
    }
    LaunchedEffect(running, pixelsPerSecond) {
        if (!running) return@LaunchedEffect
        var before = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val step = pixelsPerSecond * (now - before) / NANOS_PER_SECOND
            before = now
            // A step that moved nothing is the end of the Quran.
            if (step > 0f && listState.scrollBy(step) == 0f) {
                started = false
                return@LaunchedEffect
            }
        }
    }

    if (hidden) return
    val colors = QuranTheme.colors
    Box(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(Spacing.l)
            .size(BUTTON_SIZE)
            .clip(CircleShape)
            .background(if (started) colors.accent else colors.surface)
            .border(HAIRLINE, if (started) colors.accent else colors.divider, CircleShape)
            .semantics { contentDescription = if (started) ReaderPageText.pauseScroll else ReaderPageText.startScroll }
            .clickable(role = Role.Button) { started = !started },
        contentAlignment = Alignment.Center,
    ) {
        LucideIcon(LucideIcons.ChevronsDown, if (started) colors.onAccent else colors.accent, size = IconSize.large)
    }
}

private val BUTTON_SIZE = 52.dp
private const val NANOS_PER_SECOND = 1_000_000_000f
