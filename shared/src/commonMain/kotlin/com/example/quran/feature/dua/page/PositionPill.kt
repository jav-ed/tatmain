package com.example.quran.feature.dua.page

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.quran.core.design.components.controls.buttons.PillButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.dua.DuaWords

/** A card of a passage that is on screen: its number (1 for the first passage) and how far its top lies from the head of the list, in pixels (zero or less once it has reached it). */
internal class VisibleCard(val number: Int, val top: Int)

/**
 * The passage the reader is at in a dua of [total] passages: the last card whose top has reached the head of the list. Null while no card has (the hero is still there, or the whole dua is in view), so the
 * pill is not shown then. At the end of the list ([atEnd]) it is the last passage even when that card is too short to reach the head, so the number never stays one behind what the reader sees.
 */
internal fun currentPassage(cards: List<VisibleCard>, total: Int, atEnd: Boolean): Int? {
    val reached = cards.filter { it.top <= 0 }.maxOfOrNull { it.number } ?: return null
    return if (atEnd) total else reached
}

/**
 * The cards of the passages among the items in view ([total] of them, right after the hero). A card's top is measured from the head of the list's content, which stands under the padding the page keeps
 * above its first item: that is where a jump puts a card, so a card that was jumped to counts as reached.
 */
internal fun visibleCards(info: LazyListLayoutInfo, total: Int): List<VisibleCard> =
    info.visibleItemsInfo.filter { it.index in 1..total }.map { VisibleCard(it.index, it.offset - info.beforeContentPadding) }

/**
 * The pill that says which passage the reader is at ("3 / 15", and a chevron that says it opens something) and opens the list to jump between them. It rises into view once the first passage has reached
 * the head of the list, leaves when the reader is back at the top, and its digit rolls up (or down) when the number changes. With [current] null it is not there. It keeps its last number while it
 * leaves, because the number is already gone then.
 */
@Composable
internal fun BoxScope.PositionPill(current: Int?, total: Int, onClick: () -> Unit) {
    var shown by remember { mutableIntStateOf(current ?: 1) }
    LaunchedEffect(current) { if (current != null) shown = current }
    AnimatedVisibility(
        visible = current != null,
        modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(Spacing.m),
        enter = fadeIn(motionSpec(Motion.STANDARD_MILLIS)) + slideInVertically(motionSpec(Motion.STANDARD_MILLIS)) { it },
        exit = fadeOut(motionSpec(Motion.QUICK_MILLIS)) + slideOutVertically(motionSpec(Motion.QUICK_MILLIS)) { it },
    ) {
        Pill(shown, total, onClick)
    }
}

@Composable
private fun Pill(number: Int, total: Int, onClick: () -> Unit) {
    val colors = QuranTheme.colors
    val style = QuranTheme.typography.body.copy(fontFeatureSettings = TABULAR_FIGURES)
    PillButton(
        onClick,
        Modifier.semantics { contentDescription = DuaWords.passageOf(number, total) },
        onClickLabel = DuaWords.JUMP_TO_PASSAGE,
        contentPadding = PaddingValues(start = Spacing.l, end = Spacing.m),
        gap = Spacing.xs,
    ) {
        // What the pill says is its one description above; the parts say nothing of their own.
        RollingNumber(number, Modifier.clearAndSetSemantics {})
        QuranText("/ $total", style, Modifier.clearAndSetSemantics {}, color = colors.textSecondary)
        LucideIcon(LucideIcons.ChevronDown, colors.ornament, Modifier.clearAndSetSemantics {}, size = IconSize.inline)
    }
}

// The figure rolls up when the number grows and down when it shrinks, clipped to its own box; with less motion it changes at once (motionSpec snaps).
@Composable
private fun RollingNumber(number: Int, modifier: Modifier) {
    val style = QuranTheme.typography.body.copy(fontFeatureSettings = TABULAR_FIGURES)
    val slide = motionSpec<IntOffset>(Motion.QUICK_MILLIS)
    val fade = motionSpec<Float>(Motion.QUICK_MILLIS)
    val size = motionSpec<IntSize>(Motion.QUICK_MILLIS)
    AnimatedContent(
        targetState = number,
        modifier = modifier,
        transitionSpec = {
            val up = targetState > initialState
            (slideInVertically(slide) { if (up) it else -it } + fadeIn(fade)) togetherWith (slideOutVertically(slide) { if (up) -it else it } + fadeOut(fade)) using SizeTransform(clip = true) { _, _ -> size }
        },
        label = "passage number",
    ) { n -> QuranText(n.toString(), style, color = QuranTheme.colors.text) }
}

// Figures of one width, so the pill does not jitter as the number changes.
private const val TABULAR_FIGURES = "tnum"
