package com.example.quran.core.design.components.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedPagesText

/**
 * A sheet that slides up from the bottom over a dim layer, inside a [Box] that fills the screen. A tap on the dim layer
 * calls [onDismiss], and so does pulling the sheet down: it follows the finger (by its grip at the top, by dragging anywhere on it, or by pulling
 * its content down once that is at the top), the dim layer fades as it goes, and it lets go of the screen when pulled far enough or flicked
 * (see [SheetPull]). With [onPullUp] (what a screen reader calls it, and what it opens) the sheet can also be pulled up into a larger place: it rises with the finger, its paper
 * reaching on under it, and opens that place when let go high enough. The reader's sheets, the player sheet and the sheets of the downloads are hosted by this and draw their paper with [SheetSurface], so they all open, look, follow the finger and close alike.
 *
 * Back closes an open sheet and never the page under it. [onBack] is for a sheet with a second level inside, which goes one step back first.
 */
@Composable
fun BoxScope.SheetHost(visible: Boolean, onDismiss: () -> Unit, onPullUp: Pair<String, () -> Unit>? = null, showGrip: Boolean = true, onBack: () -> Unit = onDismiss, content: @Composable () -> Unit) {
    // Asked for only while the sheet is open, so it is the newest handler then: it comes before those of the page, and those inside the sheet come before it.
    if (visible) NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = true, onBackCompleted = onBack)
    // With less motion asked for the sheet appears and goes at once: no slide, no fade. Following the finger is not an animation, it stays.
    val reduced = LocalSystemReducesMotion.current
    val latestDismiss = rememberUpdatedState(onDismiss)
    val pull = remember { SheetPull(onDismiss = { latestDismiss.value() }) }
    pull.spec = motionSpec()
    val paper = QuranTheme.colors.surface
    pull.onPullUp = onPullUp?.second
    pull.liftToOpen = with(LocalDensity.current) { LIFT_TO_OPEN.toPx() }
    // A sheet that was pulled away and is opened again sits where it belongs.
    LaunchedEffect(visible, showGrip) { if (visible) pull.reset() }

    AnimatedVisibility(visible = visible, enter = fadeIn(if (reduced) snap() else spring()), exit = fadeOut(if (reduced) snap() else spring())) {
        // The dim layer lightens as the sheet is pulled down, so the way out is seen on the whole screen.
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { alpha = 1f - DIM_RELEASE * (pull.offset / pull.height.coerceAtLeast(1f)).coerceIn(0f, 1f) }
                .background(QuranTheme.colors.scrim)
                .clearAndSetSemantics { }
                .clickable(onClick = onDismiss),
        )
    }
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = if (reduced) fadeIn(snap()) else slideInVertically { it } + fadeIn(),
        exit = if (reduced) fadeOut(snap()) else slideOutVertically { it } + fadeOut(),
    ) {
        Box(
            Modifier
                .onSizeChanged { pull.height = it.height.toFloat() }
                .graphicsLayer { translationY = pull.offset }
                // A sheet pulled up keeps its paper under it down to the edge of the screen, so it reads as a sheet that grows and not as one that floats.
                .drawBehind { if (pull.offset < 0f) drawRect(paper, topLeft = Offset(0f, size.height - 1f), size = Size(size.width, -pull.offset + 1f)) }
                .nestedScroll(pull.connection)
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta -> pull.drag(delta) },
                    onDragStopped = { velocity -> pull.release(velocity, pull.spec) },
                )
                // A screen reader's own way to close a sheet, and to open the place behind it, since it cannot pull one.
                .semantics {
                    dismiss(label = SharedPagesText.close) { onDismiss(); true }
                    if (onPullUp != null) customActions = listOf(CustomAccessibilityAction(onPullUp.first) { onPullUp.second(); true })
                },
        ) {
            content()
            // The grip at the top: it says the sheet can be pulled, and sits in the room that SheetSurface keeps above its first line (24 dp, the grip ends at 12).
            if (showGrip) Box(
                Modifier.align(Alignment.TopCenter).padding(top = GRIP_TOP).size(GRIP_WIDTH, GRIP_HEIGHT).clip(CircleShape).background(QuranTheme.colors.edge),
            )
        }
    }
}

private const val DIM_RELEASE = 0.7f
// A pull of this much opens the place behind the sheet: more than a slip of the finger, less than a reach across the screen.
private val LIFT_TO_OPEN = 96.dp
private val GRIP_TOP = 8.dp
private val GRIP_WIDTH = 40.dp
private val GRIP_HEIGHT = 4.dp
