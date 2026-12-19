package com.example.quran.core.design.scene.painted

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import com.example.quran.core.scene.painted.PaintedLandscape
import com.example.quran.resources.Res

/** A landscape's two shader sources, as the import script placed them in the app's files. */
internal class Shaders(val vertex: String, val fragment: String)

/** The shaders of [landscape], or null while they are read. */
@Composable
internal fun rememberShaders(landscape: PaintedLandscape): Shaders? {
    val shaders by produceState<Shaders?>(null, landscape) {
        value = loadShaders(landscape)
    }
    return shaders
}

private const val SHADERS = "files/home_landscapes"

// GL uploads only software pixels; an image decoded into graphics memory is copied once.
internal fun uploadable(image: ImageBitmap, landscape: PaintedLandscape): Bitmap {
    val bitmap = image.asAndroidBitmap()
    if (bitmap.config == Bitmap.Config.ARGB_8888) return bitmap
    return bitmap.copy(Bitmap.Config.ARGB_8888, false)
        ?: error("An image of '${landscape.id}' (${bitmap.width}×${bitmap.height}, ${bitmap.config}) could not be copied for OpenGL")
}

internal suspend fun loadShaders(landscape: PaintedLandscape) =
    Shaders(Res.readBytes("$SHADERS/plane.vert").decodeToString(), Res.readBytes("$SHADERS/${landscape.fragment}").decodeToString())
