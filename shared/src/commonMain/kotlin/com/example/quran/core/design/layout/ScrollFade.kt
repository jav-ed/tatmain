package com.example.quran.core.design.layout

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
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

private val SCROLL_FADE_LENGTH = 24.dp
