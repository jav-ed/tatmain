package com.example.quran.core.design.motion

import androidx.compose.ui.graphics.GraphicsLayerScope
import kotlin.math.abs

/** Pan a centered illustration by fractions of its frame. Uniform overscan covers both edges. */
internal fun GraphicsLayerScope.panWithinFrame(
    horizontal: Float = 0f,
    vertical: Float = 0f,
    margin: Float = maxOf(abs(horizontal), abs(vertical)),
) {
    require(margin.isFinite() && margin >= abs(horizontal) && margin >= abs(vertical)) {
        "Pan ($horizontal, $vertical) would expose the edge of a layer with margin $margin"
    }
    scaleX = 1f + 2f * margin
    scaleY = scaleX
    translationX = size.width * horizontal
    translationY = size.height * vertical
}
