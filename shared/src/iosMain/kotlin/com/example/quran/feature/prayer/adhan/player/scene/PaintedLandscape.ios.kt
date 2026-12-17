package com.example.quran.feature.prayer.adhan.player.scene

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.example.quran.feature.prayer.adhan.player.FlagLayout
import com.example.quran.feature.prayer.adhan.player.LandscapeLight

// No OpenGL scene here yet: the painting and the Compose studies of the website's light.
@Composable
internal actual fun PaintedLandscape(pack: String, image: ImageBitmap, moving: Boolean, flag: FlagLayout) {
    Image(image, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    LandscapeLight(pack, moving, flag)
}
