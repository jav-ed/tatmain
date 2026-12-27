package com.example.quran.core.design.components.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.cards.paper
import com.example.quran.core.design.components.controls.selection.UnderlinedStrip
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedControlsText

private val CORNER = 24.dp
private val GRIP_AREA = 24.dp
private val GRIP_LENGTH = 36.dp
private val GRIP_THICKNESS = 4.dp

// A finger that has moved this far up or down on the head of the sheet has pulled it: the sheet goes the way the finger went.
private val PULL = 24.dp

// The sheet is never taller than this share of the room it has, so the screen it is there to show stays the larger part of the page; what does not fit scrolls inside it.
private const val MAX_SHARE = 0.6f

// In a short window (a phone on its side) the sheet may take this much: it opens down there, and a body that scrolled in a room that small would cut a name in half at the edge.
private const val MAX_SHARE_SHORT = 0.85f

/**
 * The choices of a page that shows the real screen they change, on a card that floats over its foot, so the page is the screen itself with the choices at hand (the home's starting picture, the
 * adhan screen). Its head, the grip and the tabs, is always there: with the sheet put down only the head stays ([expanded] false), and the screen keeps its lines just above it, as they stand above the
 * player bar. A tap on the grip, a pull on the head and a tap on a tab (which also brings the sheet up) are the ways to move it; the page lets a tap on the screen do the same. The tabs are [tabs], their
 * labels, with the one at [selected] chosen, and [body] is what the chosen tab shows. The height of the head, with the room under it, is told to [onPeekHeight], so the page keeps its lines above it. The
 * card floats with a margin (and not on the edge of the screen), so the system navigation bar stays over the screen, where the system bars of the page follow it. [short] is a window with no room for the
 * sheet and the screen together: the sheet may then be taller.
 */
@Composable
fun ChoicesSheet(
    tabs: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onPeekHeight: (Dp) -> Unit,
    short: Boolean,
    modifier: Modifier = Modifier,
    /** Told where the top of the card stands, in pixels from the top of the window, for a page whose screen keeps its words above the whole card (the adhan screen's middle). */
    onCardTop: (Float) -> Unit = {},
    body: @Composable ColumnScope.(Int) -> Unit,
) {
    val shape = RoundedCornerShape(CORNER)
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = Spacing.m, vertical = Spacing.s), contentAlignment = Alignment.BottomCenter) {
        Column(Modifier.widthIn(max = Spacing.readingColumn).fillMaxWidth().heightIn(max = maxHeight * (if (short) MAX_SHARE_SHORT else MAX_SHARE)).onGloballyPositioned { onCardTop(it.boundsInRoot().top) }.paper(shape)) {
            // The margin under the card and the gap over it are part of what the lines of the home keep above.
            Header(tabs, selected, expanded, onSelect, onExpandedChange, Modifier.onSizeChanged { onPeekHeight(with(density) { it.height.toDp() } + Spacing.s + Spacing.s) })
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(motionSpec()) + fadeIn(motionSpec()),
                exit = shrinkVertically(motionSpec()) + fadeOut(motionSpec()),
            ) {
                // A tab that is taller than another (the lights bring a second line of choices) takes its room gliding, and a sheet that has no room for all of it scrolls inside the card.
                Column(Modifier.animateContentSize(motionSpec()).verticalScroll(rememberScrollState()).padding(top = Spacing.xs, bottom = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    body(selected)
                }
            }
        }
    }
}

// The head: the grip over the tabs. A pull up or down anywhere on it puts the sheet up or down; the tabs inside keep their own taps and their sideways scroll at a large text size.
@Composable
private fun Header(tabs: List<String>, selected: Int, expanded: Boolean, onSelect: (Int) -> Unit, onExpandedChange: (Boolean) -> Unit, modifier: Modifier) {
    val threshold = with(LocalDensity.current) { PULL.toPx() }
    Column(
        modifier.pointerInput(expanded) {
            var pulled = 0f
            detectVerticalDragGestures(
                onDragStart = { pulled = 0f },
                onDragEnd = {
                    if (pulled > threshold) onExpandedChange(false) else if (pulled < -threshold) onExpandedChange(true)
                },
                onVerticalDrag = { _, delta -> pulled += delta },
            )
        },
    ) {
        Grip(expanded, tabs.size == 1) { onExpandedChange(!expanded) }
        // A tap on a tab chooses it and brings the sheet up, so the tabs of a sheet that is put down are the way back to the choices. The room under them keeps their line off the edge of the card.
        if (tabs.size > 1) UnderlinedStrip(tabs, selected, navigation = false, onSelect = { index -> onSelect(index); onExpandedChange(true) }, modifier = Modifier.padding(start = Spacing.m, end = Spacing.m, bottom = Spacing.s))
    }
}

@Composable
private fun Grip(expanded: Boolean, alone: Boolean, onToggle: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(if (alone) Spacing.touchTarget else GRIP_AREA)
            .semantics { contentDescription = SharedControlsText.choices }
            .clickable(onClickLabel = if (expanded) SharedControlsText.hideChoices else SharedControlsText.showChoices, role = Role.Button, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.width(GRIP_LENGTH).height(GRIP_THICKNESS).clip(CircleShape).background(QuranTheme.colors.divider))
    }
}
