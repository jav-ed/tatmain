package com.example.quran.core.design.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot

/**
 * A screen's own picture, as a piece of glass that stands over it needs it ([frostedBehind]): its drawing, kept in [layer] while it is drawn ([recordedAsBehind]), where it stands in the
 * window ([origin]) and the veil an open view has laid over it ([dim], read while drawing, so a view that comes over the picture composes nothing).
 */
@Stable
class PictureBehind(val layer: GraphicsLayer, val dim: () -> Color) {
    var origin by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberPictureBehind(dim: () -> Color): PictureBehind {
    val layer = rememberGraphicsLayer()
    val current by rememberUpdatedState(dim)
    return remember(layer) { PictureBehind(layer) { current() } }
}

/** Draws what was drawn before, and keeps that drawing in [behind] for the glass over it. */
fun Modifier.recordedAsBehind(behind: PictureBehind): Modifier = onGloballyPositioned { behind.origin = it.positionInRoot() }.drawWithContent {
    behind.layer.record { this@drawWithContent.drawContent() }
    drawLayer(behind.layer)
}
