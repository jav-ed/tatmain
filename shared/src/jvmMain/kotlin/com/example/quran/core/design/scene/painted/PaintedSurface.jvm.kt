package com.example.quran.core.design.scene.painted

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.example.quran.core.scene.painted.PaintedImages
import com.example.quran.core.scene.painted.PaintedLandscape

// No OpenGL ES host here yet: the painting alone, without its shader's light and weather (the phone draws them); a landscape drawn by its shader
// alone (Ebru) shows the background under it.
@Composable
internal actual fun PaintedSurface(landscape: PaintedLandscape, images: PaintedImages, light: PaintedLight, moving: Boolean, halfPace: Boolean) {
    val painting = images.painting ?: return
    Image(painting, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
}

// The card shows the painting alone here too.
@Composable
internal actual fun PaintedCard(landscape: PaintedLandscape, images: PaintedImages, light: PaintedLight) =
    PaintedSurface(landscape, images, light, moving = false, halfPace = false)
