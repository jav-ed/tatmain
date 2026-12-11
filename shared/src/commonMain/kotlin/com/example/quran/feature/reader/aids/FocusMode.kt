package com.example.quran.feature.reader.aids

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.quran.core.design.layout.statusBarInsets
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme

/**
 * Whether the capsules at the top of the reader are shown, and the listener of the reader's scrolling that decides it (the focus mode of feature R13, on by default since 2026-12-11).
 * Reading forward by [awayAfter] without turning sends them away, and scrolling back by [backAfter] (half as far) brings them back; the distance is counted from the last turn of the finger, so a
 * hand that rocks a little never makes them flicker (owner's manager, 2026-12-11). Only a finger counts: the list that follows the recitation by itself scrolls through [ScrollableState] and never
 * through this listener, so a recitation never brings them back.
 */
@Stable
class TopBarFocus(private val awayAfter: Float, private val backAfter: Float) {
    var shown by mutableStateOf(true)
        internal set

    // Positive while the finger reads forward, negative while it scrolls back, from the last turn.
    private var travel = 0f

    /** False while the reader has turned the focus mode off: then nothing sends the capsules away. */
    var enabled = true

    /** The reader moved by [forward] pixels (negative: back). */
    fun moved(forward: Float) {
        if (!enabled || forward == 0f) return
        travel = if (travel == 0f || (forward > 0f) == (travel > 0f)) travel + forward else forward
        if (travel >= awayAfter) shown = false else if (travel <= -backAfter) shown = true
    }

    internal fun show() {
        travel = 0f
        shown = true
    }

    /** Put this on the list: what the list consumed is what the finger moved. A drag up is a negative y and reads forward. */
    val connection = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            moved(-consumed.y)
            return Offset.Zero
        }
    }
}

/** How far the reader reads forward before the capsules go, and how far back before they return. */
private val AWAY_AFTER = 24.dp
private val BACK_AFTER = 12.dp

/**
 * The focus of the reader's capsules. With [focusMode] off they always are shown. With it on they step away while the reader reads forward ([TopBarFocus]) and come back on a small scroll back, on a tap on
 * an ayah ([tapped]) and at the very start of the list. Where the reader opens (a jump to an ayah) is not a scroll, so they are shown there until the reader moves.
 */
@Composable
fun rememberTopBarFocus(listState: LazyListState, focusMode: Boolean, tapped: Any? = null): TopBarFocus {
    val density = LocalDensity.current
    val focus = remember(density) { TopBarFocus(with(density) { AWAY_AFTER.toPx() }, with(density) { BACK_AFTER.toPx() }) }
    SideEffect { focus.enabled = focusMode }
    LaunchedEffect(focus, listState, focusMode) {
        if (!focusMode) {
            focus.show()
            return@LaunchedEffect
        }
        snapshotFlow { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 }.collect { atStart -> if (atStart) focus.show() }
    }
    // A tap on the page brings them back too: the reader who touches the text is looking for something to do with it.
    LaunchedEffect(tapped) { if (tapped != null) focus.show() }
    return focus
}

/**
 * The capsules that the focus mode can send away. The room the system's status bar needs is kept in either case, as a veil of the page, and while the capsules are away it fades out at its lower edge
 * over the text, so no line of the Arabic ever stands under the clock and the battery. [shown] says whether the capsules are there.
 */
@Composable
fun FocusableBar(shown: Boolean, bar: @Composable () -> Unit) {
    val slide = motionSpec<IntSize>()
    val fade = motionSpec<Float>()
    val veil = QuranTheme.colors.veil
    val edge by animateFloatAsState(if (shown) 0f else 1f, motionSpec())
    val fadePx = with(LocalDensity.current) { VEIL_FADE.toPx() }
    Column {
        // Above the list, so the fade lies over its first lines.
        Box(
            Modifier.fillMaxWidth().windowInsetsTopHeight(statusBarInsets()).zIndex(1f).drawBehind {
                drawRect(veil)
                if (edge > 0f) drawRect(Brush.verticalGradient(listOf(veil, Color.Transparent), startY = size.height, endY = size.height + fadePx), Offset(0f, size.height), Size(size.width, fadePx), alpha = edge)
            },
        )
        AnimatedVisibility(visible = shown, enter = expandVertically(slide) + fadeIn(fade), exit = shrinkVertically(slide) + fadeOut(fade)) { bar() }
    }
}

// The soft edge of the veil under the status bar.
private val VEIL_FADE = 10.dp
