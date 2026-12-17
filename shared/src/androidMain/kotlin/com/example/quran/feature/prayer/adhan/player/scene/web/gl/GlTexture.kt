package com.example.quran.feature.prayer.adhan.player.scene.web.gl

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

/**
 * An 8-bit colour target like Three.js's WebGLRenderTarget, so light clamps where it clamps on the web. With depth
 * it stands in for the web canvas's own depth buffer, which Al-Aqsa's folded cloth and leaves test against.
 */
internal class RenderTarget(private val mipmaps: Boolean, private val depth: Boolean) {
    var texture = 0
        private set
    private var framebuffer = 0
    private var depthBuffer = 0
    var width = 0
        private set
    var height = 0
        private set

    fun resize(w: Int, h: Int) {
        if (w == width && h == height) return
        release()
        width = w
        height = h
        texture = newTexture(mipmaps)
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, null)
        val ids = IntArray(1)
        glGenFramebuffers(1, ids, 0)
        framebuffer = ids[0]
        glBindFramebuffer(GL_FRAMEBUFFER, framebuffer)
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, texture, 0)
        if (depth) {
            glGenRenderbuffers(1, ids, 0)
            depthBuffer = ids[0]
            glBindRenderbuffer(GL_RENDERBUFFER, depthBuffer)
            glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT24, w, h)
            glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, depthBuffer)
        }
        val status = glCheckFramebufferStatus(GL_FRAMEBUFFER)
        check(status == GL_FRAMEBUFFER_COMPLETE) { "Render target ${w}x$h is incomplete: $status" }
        glBindFramebuffer(GL_FRAMEBUFFER, 0)
    }

    /** Binds and clears to black and far depth, as Three.js's autoClear does before every render. */
    fun begin() {
        glBindFramebuffer(GL_FRAMEBUFFER, framebuffer)
        glViewport(0, 0, width, height)
        glClearColor(0f, 0f, 0f, 1f)
        glDepthMask(true)
        glClearDepthf(1f)
        glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
    }

    /** Three.js regenerates a target's mipmaps after rendering into it; the Fjord's tone pass reads them. */
    fun end() {
        if (mipmaps) {
            glBindTexture(GL_TEXTURE_2D, texture)
            glGenerateMipmap(GL_TEXTURE_2D)
        }
        glBindFramebuffer(GL_FRAMEBUFFER, 0)
    }

    fun release() {
        if (texture != 0) glDeleteTextures(1, intArrayOf(texture), 0)
        if (framebuffer != 0) glDeleteFramebuffers(1, intArrayOf(framebuffer), 0)
        if (depthBuffer != 0) glDeleteRenderbuffers(1, intArrayOf(depthBuffer), 0)
        texture = 0
        framebuffer = 0
        depthBuffer = 0
    }
}

private fun newTexture(mipmaps: Boolean): Int {
    val ids = IntArray(1)
    glGenTextures(1, ids, 0)
    glBindTexture(GL_TEXTURE_2D, ids[0])
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, if (mipmaps) GL_LINEAR_MIPMAP_LINEAR else GL_LINEAR)
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE)
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE)
    return ids[0]
}
