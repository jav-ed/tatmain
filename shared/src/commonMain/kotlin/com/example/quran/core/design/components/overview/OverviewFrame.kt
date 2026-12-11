package com.example.quran.core.design.components.overview

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.feedback.rememberTicks
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.scrollFade
import com.example.quran.core.design.theme.QuranTheme

private val CORNER = 28.dp

// On a wide window (a tablet, a desktop) an overview keeps the width of a phone page: a sheet stands in the middle of the bottom or the top, a panel is no wider than this.
// (The share of the height or the width that an overview takes at most is OverviewSlides.SHEET_HEIGHT_SHARE and SIDE_WIDTH_SHARE, because the finger travels the same depth.)
private val SHEET_MAX_WIDTH = 640.dp
internal val PANEL_MAX_WIDTH = 420.dp

/**
 * The open overview: it comes in from the side the slide comes from (a slide up brings a sheet from the bottom, a slide down one from the top, a slide right a panel from the left
 * and a slide left one from the right), whichever view the screen put on that direction. It is placed by how far the slide has come ([OverviewSlides.progress]), so it follows
 * the finger and no animation of its own is needed. A sheet is as tall as its content, up to [OverviewSlides.SHEET_HEIGHT_SHARE] of the height, and says how tall it is ([OverviewSlides.reportExtent])
 * so the finger and its edge travel together. The frame has no gesture of its own for closing: the finger that takes it back is the screen's one finger ([OverviewSlides], [overviewFinger]), on the view, on its
 * grip or on the dim area, and a sheet's scrolling content passes on what it cannot use ([OverviewPull]). A tap on the dim layer and Back close it too ([OverviewHost]). The content is the overview's own
 * and scrolls when it is longer than the overview. A sheet and a panel stand on the physical side they came from, also in a right-to-left layout, because a finger has no start and end.
 * [fullScreen] opens the full page of the view, or is null where the view has none; the header of the view puts the button for it in place ([OverviewHeader]), the same in every view. A finger that
 * pulls the open view on the way it came in (holding its grip is the way to do it, anywhere on the view does the same) is the other way to that page ([OverviewSlides]): the view grows with the
 * finger towards the full screen ([GrowingFrame]), the button grows and takes the accent as the pull nears the point where lifting the finger opens the page, and the phone ticks once when it is there.
 */
@Composable
internal fun BoxScope.OverviewFrame(slides: OverviewSlides<*>, direction: FingerDirection, spec: FiniteAnimationSpec<Float>, fullScreen: (() -> Unit)?, foot: Dp, content: @Composable () -> Unit) {
    val ticks = rememberTicks()
    LaunchedEffect(slides, ticks) { snapshotFlow { slides.fullPull >= 1f }.collect { reached -> if (reached) ticks.fullPageReached() } }
    val pull = remember(slides) { { slides.fullPull } }
    CompositionLocalProvider(LocalOverviewFullScreen provides fullScreen, LocalOverviewPull provides pull) {
        when (direction) {
            FingerDirection.Up -> Sheet(slides, spec, fromBottom = true, foot, content)
            FingerDirection.Down -> Sheet(slides, spec, fromBottom = false, foot, content)
            FingerDirection.Right -> SidePanel(slides, fromLeft = true, foot, content)
            FingerDirection.Left -> SidePanel(slides, fromLeft = false, foot, content)
        }
    }
}

// A sheet rises from the bottom or comes down from the top; its grip is on the edge that leads back out. The sheet from the top starts below the status bar, so the sky keeps the
// clock and the icons their colors; the one from the bottom stops below it when it has grown as far as it can.
@Composable
private fun BoxScope.Sheet(slides: OverviewSlides<*>, spec: FiniteAnimationSpec<Float>, fromBottom: Boolean, foot: Dp, content: @Composable () -> Unit) {
    val colors = QuranTheme.colors
    val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current)
    val shape = if (fromBottom) RoundedCornerShape(topStart = CORNER, topEnd = CORNER) else RoundedCornerShape(bottomStart = CORNER, bottomEnd = CORNER)
    val pull = remember(slides, fromBottom, spec) { OverviewPull(slides, fromBottom, spec) }
    GrowingFrame(
        slides,
        if (fromBottom) FingerDirection.Up else FingerDirection.Down,
        freeAbove = if (fromBottom) statusBar else 0,
        modifier = Modifier.align(if (fromBottom) Alignment.BottomCenter else Alignment.TopCenter).widthIn(max = SHEET_MAX_WIDTH).fillMaxWidth()
            .then(if (fromBottom) Modifier else Modifier.statusBarsPadding())
            .nestedScroll(pull)
            // Open the sheet is at its edge, closed it is out of sight past it. What a finger pulls it on by is not a movement of the sheet: it is the sheet growing (GrowingFrame).
            .graphicsLayer { translationY = (if (fromBottom) 1f else -1f) * (1f - slides.progress) * (size.height + if (fromBottom) 0f else statusBar.toFloat()) }
            .clip(shape).background(colors.background),
        grip = { Grip() },
    ) {
        // The sheet from below reaches the bottom of the screen, so its last row stays clear of the system's navigation bar, or of what floats above that. The sheet from above never gets there.
        Scrolling(if (!fromBottom) Modifier else if (foot > 0.dp) Modifier.padding(bottom = foot) else Modifier.navigationBarsPadding(), content)
    }
}

// The panel comes in from its own side and goes back there. It is placed by the physical side, never by start and end: the finger that brought it and the finger that takes it back
// move on the glass, which does not turn round in a right-to-left layout.
@Composable
private fun BoxScope.SidePanel(slides: OverviewSlides<*>, fromLeft: Boolean, foot: Dp, content: @Composable () -> Unit) {
    val colors = QuranTheme.colors
    val side = if (fromLeft) -1f else 1f
    val shape = if (fromLeft) AbsoluteRoundedCornerShape(topRight = CORNER, bottomRight = CORNER) else AbsoluteRoundedCornerShape(topLeft = CORNER, bottomLeft = CORNER)
    GrowingFrame(
        slides,
        if (fromLeft) FingerDirection.Right else FingerDirection.Left,
        freeAbove = 0,
        // The panel starts below the status bar, so the sky stays behind the clock and the icons and they keep their colors; it ends above what floats at the foot.
        modifier = Modifier.align(if (fromLeft) AbsoluteAlignment.CenterLeft else AbsoluteAlignment.CenterRight).fillMaxHeight().statusBarsPadding().padding(bottom = foot)
            .graphicsLayer { translationX = side * (1f - slides.progress) * size.width }
            .clip(shape).background(colors.background),
        // The sheets' grip turned on its side, on the edge that leads back out: the way back is seen on all four.
        grip = { SideGrip() },
    ) {
        Scrolling(Modifier.fillMaxSize().then(if (foot > 0.dp) Modifier else Modifier.navigationBarsPadding()), content)
    }
}

@Composable
private fun Scrolling(modifier: Modifier, content: @Composable () -> Unit) {
    val scroll = rememberScrollState()
    // The view ends above what floats at the foot, so a line still to come fades out there instead of being cut through.
    Column(modifier.scrollFade(scroll).verticalScroll(scroll).padding(horizontal = Spacing.xl, vertical = Spacing.l)) { content() }
}

// The grip at the top of a sheet: a short bar that says the sheet can be pulled back, and the one to hold to pull it on to its full page. It is a picture of the way out and says nothing to a screen reader,
// which closes the overview by its own action. It takes no touch of its own: a finger anywhere on the overview takes it back.
@Composable
private fun Grip() {
    Box(Modifier.fillMaxWidth().height(GRIP_AREA).semantics { }, contentAlignment = Alignment.Center) {
        Box(Modifier.width(GRIP_LENGTH).height(GRIP_THICKNESS).clip(RoundedCornerShape(GRIP_THICKNESS / 2)).background(QuranTheme.colors.divider))
    }
}

// The same bar standing on the inner edge of a panel, in a strip as wide as the sheet's is tall.
@Composable
private fun SideGrip() {
    Box(Modifier.width(GRIP_AREA).height(GRIP_LENGTH).semantics { }, contentAlignment = Alignment.Center) {
        Box(Modifier.width(GRIP_THICKNESS).height(GRIP_LENGTH).clip(RoundedCornerShape(GRIP_THICKNESS / 2)).background(QuranTheme.colors.divider))
    }
}

private val GRIP_AREA = 28.dp
private val GRIP_LENGTH = 36.dp
private val GRIP_THICKNESS = 4.dp
