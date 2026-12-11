package com.example.quran.core.design.scene.time

import androidx.compose.ui.graphics.Color

/**
 * [a] moved toward [b] by [share] (0 is [a], 1 is [b]), channel by channel in the colors as they are written. This is how the gradient of the sky is drawn and how `SkyColors.skyAt`
 * blends, so the colors the contrast is measured on are the colors on the screen.
 */
internal fun mixed(a: Color, b: Color, share: Float): Color = Color(
    red = a.red + (b.red - a.red) * share,
    green = a.green + (b.green - a.green) * share,
    blue = a.blue + (b.blue - a.blue) * share,
    alpha = a.alpha + (b.alpha - a.alpha) * share,
)
