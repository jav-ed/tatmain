package com.example.quran.core.design.motion

import androidx.compose.ui.graphics.GraphicsLayerScope
import kotlin.math.abs

/**
 * Pan a centered illustration by fractions of its frame. Uniform overscan covers both edges.
 * [margin] is the largest share the pan will ever reach, fixed for the whole gesture: a margin that grew with the pan would zoom the picture with the finger and read as a stretch from
 * one pinned edge (the Home swipe, owner 2026-12-18), so it has no default.
 */
internal fun GraphicsLayerScope.panWithinFrame(
    horizontal: Float = 0f,
    vertical: Float = 0f,
    margin: Float,
) {
    require(margin.isFinite() && margin >= abs(horizontal) && margin >= abs(vertical)) {
        "Pan ($horizontal, $vertical) would expose the edge of a layer with margin $margin"
    }
    scaleX = 1f + 2f * margin
    scaleY = scaleX
    translationX = size.width * horizontal
    translationY = size.height * vertical
}
