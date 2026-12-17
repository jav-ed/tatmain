package com.example.quran.feature.prayer.adhan.player.scene

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import com.example.quran.feature.prayer.adhan.player.FlagLayout

/**
 * The chosen painting with its light, full size behind the adhan's words. On Android the website's own shaders draw
 * both on OpenGL ES (Investigation/Ui_Assets/Animation/Web_Scenes); on desktop and iOS the painting stays an Image
 * under the Compose studies of LandscapeLight. [moving] is the stage's wish; the reader's "remove animations" and a
 * screen in the background still it on every platform.
 */
@Composable
internal expect fun PaintedLandscape(pack: String, image: ImageBitmap, moving: Boolean, flag: FlagLayout)
