package com.example.quran.core.design.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/** Whether this device can blur what lies behind a surface (PlatformServices.blursBackdrop): Android below 12 cannot, and its glass is a stronger tint instead. */
val LocalBackdropBlur = staticCompositionLocalOf { true }

private val BLUR = 20.dp

/**
 * Draws under its content the part of [behind] that lies under it, blurred, under the same veil an open view has laid on it: the frost of a piece of glass over a picture. The caller clips it to the glass's
 * shape and tints it. Where the device cannot blur it draws nothing and the picture itself shows through the tint. It is our own and small, and not a library (Decisions/ui_Helpers.md).
 */
@Composable
fun Modifier.frostedBehind(behind: PictureBehind?): Modifier {
    if (behind == null || !LocalBackdropBlur.current) return this
    val frost = rememberGraphicsLayer()
    var origin by remember { mutableStateOf(Offset.Zero) }
    val radius = with(LocalDensity.current) { BLUR.toPx() }
    return onGloballyPositioned { origin = it.positionInRoot() }.drawWithContent {
        frost.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
        frost.record { translate(behind.origin.x - origin.x, behind.origin.y - origin.y) { drawLayer(behind.layer) } }
        drawLayer(frost)
        drawRect(behind.dim())
        drawContent()
    }
}
