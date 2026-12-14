package com.example.quran.feature.player.bar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.PlayPauseIcon
import com.example.quran.core.design.layout.Spacing

// Thick enough to be seen at arm's length: at 5 % of the surah the gold is still a dot with a round end, and the full circle under it (the rule tone of the ink) says where it will go.
private val RING = 3.dp
private val GAP = 4.5.dp

/**
 * The bar's one round button, Play or Pause, inside the ring of how far the surah (or the page or the juz) the ayah is: [progress] is read while drawing, so a finger that slides through the
 * ayat composes nothing.
 */
@Composable
internal fun RingPlayButton(playing: Boolean, progress: () -> Float, palette: BarPalette) {
    Box(
        Modifier.size(Spacing.compactTarget).drawBehind {
            val width = RING.toPx()
            val corner = Offset(width / 2, width / 2)
            val circle = Size(size.width - width, size.height - width)
            drawCircle(palette.face, radius = size.minDimension / 2 - GAP.toPx())
            drawArc(palette.track, startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = corner, size = circle, style = Stroke(width))
            drawArc(palette.ring, startAngle = -90f, sweepAngle = 360f * progress(), useCenter = false, topLeft = corner, size = circle, style = Stroke(width, cap = StrokeCap.Round))
        },
        contentAlignment = Alignment.Center,
    ) { PlayPauseIcon(playing, palette.glyph) }
}
