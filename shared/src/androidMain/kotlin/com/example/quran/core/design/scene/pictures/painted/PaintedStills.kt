package com.example.quran.core.design.scene.pictures.painted

import android.graphics.Bitmap
import android.graphics.Matrix
import android.opengl.GLES30.*
import android.os.Handler
import android.os.HandlerThread
import com.example.quran.core.design.gl.Egl
import com.example.quran.core.scene.painted.PaintedImages
import com.example.quran.core.scene.painted.PaintedLandscape
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * The still frames of the cards of the choices: each painted landscape drawn once by its own shader at a card's size, in the hour and the weather
 * the card shows, so a card looks like the picture above it. One thread and one off-screen context serve every card (a context per card would cost
 * a texture upload each); the programs and textures of the last [KEPT] landscapes stay uploaded, so a row of cards uploads each painting once.
 */
internal object PaintedStills {
    private val handler by lazy { Handler(HandlerThread("Painted stills").apply { start() }.looper) }
    private val egl by lazy { Egl(null, "the painted stills") }
    private val renderers = LinkedHashMap<PaintedLandscape, Pair<PaintedImages, PaintedRenderer>>()

    suspend fun render(landscape: PaintedLandscape, images: PaintedImages, shaders: Shaders, light: PaintedLight, width: Int, height: Int): Bitmap =
        suspendCancellableCoroutine { done ->
            handler.post {
                if (!done.isActive) return@post
                runCatching { draw(renderer(landscape, images, shaders), light, width, height) }
                    .onSuccess(done::resume).onFailure(done::resumeWithException)
            }
        }

    private fun renderer(landscape: PaintedLandscape, images: PaintedImages, shaders: Shaders): PaintedRenderer {
        egl
        renderers.remove(landscape)?.let { (made, renderer) ->
            if (made === images) return renderer.also { renderers[landscape] = made to it }
            renderer.release()
        }
        val renderer = PaintedRenderer(landscape, shaders.vertex, shaders.fragment, images.painting?.let { uploadable(it, landscape) }, images.guide?.let { uploadable(it, landscape) })
        renderers[landscape] = images to renderer
        while (renderers.size > KEPT) renderers.remove(renderers.keys.first())?.second?.release()
        return renderer
    }

    private fun draw(renderer: PaintedRenderer, light: PaintedLight, width: Int, height: Int): Bitmap {
        val ids = IntArray(2)
        glGenTextures(1, ids, 0)
        glBindTexture(GL_TEXTURE_2D, ids[0])
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE, null)
        glGenFramebuffers(1, ids, 1)
        glBindFramebuffer(GL_FRAMEBUFFER, ids[1])
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, ids[0], 0)
        check(glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE) { "The framebuffer of a painted card ($width × $height) is not complete" }
        renderer.framebuffer = ids[1]
        renderer.light = light
        renderer.resize(width, height)
        // A still is the frame at the start of the scene's clock, as the cards of the drawn pictures are.
        renderer.draw(0f)
        val pixels = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
        glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, pixels)
        glDeleteFramebuffers(1, ids, 1)
        glDeleteTextures(1, ids, 0)
        val upsideDown = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { copyPixelsFromBuffer(pixels) }
        // GL counts rows from the bottom.
        return Bitmap.createBitmap(upsideDown, 0, 0, width, height, Matrix().apply { preScale(1f, -1f) }, false).also { upsideDown.recycle() }
    }
}

private const val KEPT = 2
