package com.example.quran.core.design.layout

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Lets what a scrolling column holds fade out at the edge that has more of it beyond: at the top once the column is scrolled down, at the bottom while there is more below. A line that the edge cuts through
 * then reads as "there is more here" and not as a fault. Nothing fades where nothing lies beyond, so the first line of a page stands at full strength when the page is opened. Put it before `verticalScroll`
 * in the chain, so it draws around the viewport and not around the whole content.
 */
fun Modifier.scrollFade(state: ScrollState, length: Dp = SCROLL_FADE_LENGTH): Modifier = this
    // The fade is drawn over the content with the mask blend mode, which needs the content in a layer of its own.
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val fade = length.toPx()
        // Each edge fades in as the content moves away from it, so it does not jump on with the first pixel of a scroll.
        val above = (state.value / fade).coerceIn(0f, 1f)
        val below = ((state.maxValue - state.value) / fade).coerceIn(0f, 1f)
        fadeEdges(above, below, fade)
    }

/** Fades the upper and the lower edge of what was drawn, from 0 for not at all to 1 for wholly, over [fade] pixels. The content has to be in a layer of its own. */
internal fun DrawScope.fadeEdges(above: Float, below: Float, fade: Float) {
    if (above > 0f) {
        drawRect(
            brush = Brush.verticalGradient(0f to Color.Black.copy(alpha = 1f - above), 1f to Color.Black, startY = 0f, endY = fade),
            size = Size(size.width, fade),
            blendMode = BlendMode.DstIn,
        )
    }
    if (below > 0f) {
        drawRect(
            brush = Brush.verticalGradient(0f to Color.Black, 1f to Color.Black.copy(alpha = 1f - below), startY = size.height - fade, endY = size.height),
            topLeft = Offset(0f, size.height - fade),
            size = Size(size.width, fade),
            blendMode = BlendMode.DstIn,
        )
    }
}

/** The lower edge of [scrollFade] for a lazy list that ends in the open: the reader above the floating player bar, where a line cut straight through would show, and above the buttons of the phone. The last [clear] of
 * [length] holds nothing at all: that is where the buttons stand. */
internal fun Modifier.footFade(state: LazyListState, length: Dp = SCROLL_FADE_LENGTH, clear: Dp = 0.dp): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        if (!state.canScrollForward) return@drawWithContent
        val fade = length.toPx()
        drawRect(
            brush = Brush.verticalGradient(0f to Color.Black, 1f to Color.Transparent, startY = size.height - fade, endY = size.height - clear.toPx()),
            topLeft = Offset(0f, size.height - fade),
            size = Size(size.width, fade),
            blendMode = BlendMode.DstIn,
        )
    }

/**
 * [scrollFade] for a row that scrolls sideways (names that no longer fit at large text): the side with more beyond it fades, so a name the edge cuts reads as "scroll on". Mirrored with the layout,
 * where the row begins on the right. Put it before `horizontalScroll` in the chain.
 */
fun Modifier.sidewaysScrollFade(state: ScrollState, length: Dp = SIDEWAYS_FADE_LENGTH): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val fade = length.toPx()
        val scrolledPast = (state.value / fade).coerceIn(0f, 1f)
        val ahead = ((state.maxValue - state.value) / fade).coerceIn(0f, 1f)
        val rtl = layoutDirection == LayoutDirection.Rtl
        val left = if (rtl) ahead else scrolledPast
        val right = if (rtl) scrolledPast else ahead
        if (left > 0f) {
            drawRect(
                brush = Brush.horizontalGradient(0f to Color.Black.copy(alpha = 1f - left), 1f to Color.Black, startX = 0f, endX = fade),
                size = Size(fade, size.height),
                blendMode = BlendMode.DstIn,
            )
        }
        if (right > 0f) {
            drawRect(
                brush = Brush.horizontalGradient(0f to Color.Black, 1f to Color.Black.copy(alpha = 1f - right), startX = size.width - fade, endX = size.width),
                topLeft = Offset(size.width - fade, 0f),
                size = Size(fade, size.height),
                blendMode = BlendMode.DstIn,
            )
        }
    }

internal val SCROLL_FADE_LENGTH = 24.dp

// Longer than the upright fade: a word cut sideways needs more of it faded to read as running on.
internal val SIDEWAYS_FADE_LENGTH = 40.dp
