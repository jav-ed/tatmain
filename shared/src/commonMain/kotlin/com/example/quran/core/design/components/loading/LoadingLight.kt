package com.example.quran.core.design.components.loading

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.theme.QuranTheme

// The light that crosses the text: a gold band drawn only over the letters, from one side to the other, then again after a pause.
@Composable
internal fun Modifier.loadingLight(): Modifier {
    if (LocalSystemReducesMotion.current) return this
    val band = QuranTheme.colors.accent
    val sweep by rememberInfiniteTransition().animateFloat(
        initialValue = -BAND,
        targetValue = 1f + BAND,
        animationSpec = infiniteRepeatable(tween(Motion.LIGHT_CROSSING_MILLIS, easing = LinearEasing), RepeatMode.Restart),
    )
    // The offscreen layer the band is blended in is as large as the line of text, and the face of the Quran draws its marks beyond the line (the kasra under the letters were cut off
    // at the bottom, seen on 2026-10-22), so the layer gets room above and below the text and the layout gives that room back at once.
    return this
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            val room = LIGHT_ROOM.roundToPx()
            layout(placeable.width, placeable.height - 2 * room) { placeable.place(0, -room) }
        }
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val center = size.width * sweep
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(band.copy(alpha = 0f), band.copy(alpha = BAND_STRENGTH), band.copy(alpha = 0f)),
                    startX = center - size.width * BAND,
                    endX = center + size.width * BAND,
                ),
                blendMode = BlendMode.SrcAtop,
            )
        }
        .padding(vertical = LIGHT_ROOM)
}


private val LIGHT_ROOM = 16.dp
private const val BAND = 0.25f
private const val BAND_STRENGTH = 0.85f
