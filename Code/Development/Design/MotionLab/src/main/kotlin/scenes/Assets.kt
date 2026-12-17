package com.javedab.motionlab.scenes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory

// The web draws at 30 frames a second while the adhan plays (display.ts tick).
internal const val FRAME_NANOS = 1_000_000_000L / 30

/** A hosted WebP copied by web_scenes.py, decoded at its own size like the web's `<img>`. */
internal fun loadPainting(context: Context, name: String): Bitmap {
    val path = "web_scenes/$name.webp"
    val options = BitmapFactory.Options().apply {
        inScaled = false
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val bitmap = try {
        context.assets.open(path).use { BitmapFactory.decodeStream(it, null, options) }
    } catch (e: java.io.IOException) {
        throw IllegalStateException("Missing $path. Run uv run Code/Development/Design/MotionLab/art/web_scenes.py.", e)
    }
    return checkNotNull(bitmap) { "$path did not decode" }
}
