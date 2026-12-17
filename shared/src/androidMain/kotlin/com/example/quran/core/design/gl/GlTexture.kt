package com.example.quran.core.design.gl

import android.graphics.Bitmap
import android.graphics.Matrix
import android.opengl.GLES30.*
import android.opengl.GLUtils

/**
 * The painting as Three.js uploads a `new Texture(image)`: flipped so that v = 0 is the bottom row (flipY),
 * mipmapped and clamped. Without the flip every shader that reads the painting would look at the wrong place.
 */
internal fun paintingTexture(bitmap: Bitmap): Int {
    val flipped = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { preScale(1f, -1f) }, false)
    val id = newTexture(mipmaps = true)
    GLUtils.texImage2D(GL_TEXTURE_2D, 0, flipped, 0)
    glGenerateMipmap(GL_TEXTURE_2D)
    flipped.recycle()
    return id
}

internal fun newTexture(mipmaps: Boolean): Int {
    val ids = IntArray(1)
    glGenTextures(1, ids, 0)
    glBindTexture(GL_TEXTURE_2D, ids[0])
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, if (mipmaps) GL_LINEAR_MIPMAP_LINEAR else GL_LINEAR)
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE)
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE)
    return ids[0]
}
