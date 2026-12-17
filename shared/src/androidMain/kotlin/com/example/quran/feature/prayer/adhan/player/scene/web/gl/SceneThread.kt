package com.example.quran.feature.prayer.adhan.player.scene.web.gl

import android.graphics.Bitmap
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.os.Handler
import android.os.HandlerThread
import android.view.Choreographer
import android.view.Surface
import com.example.quran.feature.prayer.adhan.player.scene.web.SceneFile
import com.example.quran.feature.prayer.adhan.player.scene.web.WebPlace
import kotlin.math.min

/**
 * One OpenGL ES 3 context on its own thread, drawing one scene into one Surface. Frames follow the display's vsync
 * (Choreographer of this thread) and are drawn at display.ts's pace: 30 a second, a frame once at least the
 * interval less a millisecond has passed. The clock advances by the real time between drawn frames, at most
 * 140 ms, only while [moving]; a still scene draws once after every change. Every call returns at once.
 */
internal class SceneThread(
    place: WebPlace, data: SceneFile, painting: Bitmap, density: Float, surface: Surface,
    /** Called once on this thread after the first frame reached the surface. */
    private val onFirstFrame: () -> Unit,
) {
    private val thread = HandlerThread("Adhan scene ${place.file}").apply { start() }
    private val handler = Handler(thread.looper)
    private lateinit var egl: Egl
    private lateinit var renderer: SceneRenderer
    private lateinit var choreographer: Choreographer

    // Read and written on the scene thread only.
    private var moving = false
    private var hoist: FloatArray? = null
    private var seconds = 0f
    private var last = 0L
    private var scheduled = false
    private var stopped = false
    private var first = true

    init {
        handler.post {
            egl = Egl(surface)
            renderer = SceneRenderer(place, data, painting, density)
            choreographer = Choreographer.getInstance()
        }
    }

    fun resize(width: Int, height: Int) = handler.post {
        renderer.resize(width, height)
        schedule()
    }

    fun moving(on: Boolean) = handler.post {
        moving = on
        last = 0L
        schedule()
    }

    /** The app screen's own room for the flag (FlagLayout), or null for the website's own placement. */
    fun hoist(room: FloatArray?) = handler.post {
        hoist = room
        schedule()
    }

    /** Releases the context and ends the thread; the Surface is the caller's. */
    fun stop() = handler.post {
        stopped = true
        choreographer.removeFrameCallback(frame)
        egl.release()
        thread.quitSafely()
    }

    private val frame = Choreographer.FrameCallback { nanos ->
        scheduled = false
        if (stopped) return@FrameCallback
        val now = nanos / 1_000_000
        val due = last == 0L || now - last >= INTERVAL_MILLIS - 1
        if (!due) return@FrameCallback schedule()
        if (moving && last != 0L) seconds += min(now - last, 140L) * .001f
        last = now
        renderer.draw(seconds, hoist)
        egl.swap()
        if (first) {
            first = false
            onFirstFrame()
        }
        if (moving) schedule()
    }

    private fun schedule() {
        if (scheduled || stopped) return
        scheduled = true
        choreographer.postFrameCallback(frame)
    }
}

private const val INTERVAL_MILLIS = 1000L / 30

/** An EGL display, an OpenGL ES 3 context and a window surface, as GLSurfaceView would make them. */
private class Egl(surface: Surface) {
    private val display: EGLDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
    private val context: EGLContext
    private val window: EGLSurface

    init {
        val version = IntArray(2)
        check(EGL14.eglInitialize(display, version, 0, version, 1)) { "EGL did not start: ${EGL14.eglGetError()}" }
        val configs = arrayOfNulls<EGLConfig>(1)
        val count = IntArray(1)
        val wanted = intArrayOf(
            EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR, EGL14.EGL_NONE,
        )
        check(EGL14.eglChooseConfig(display, wanted, 0, configs, 0, 1, count, 0) && count[0] == 1) {
            "This phone offers no OpenGL ES 3 RGBA8888 configuration, which the adhan scenes need: ${EGL14.eglGetError()}"
        }
        val config = checkNotNull(configs[0])
        context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0)
        check(context != EGL14.EGL_NO_CONTEXT) { "No OpenGL ES 3 context: ${EGL14.eglGetError()}" }
        window = EGL14.eglCreateWindowSurface(display, config, surface, intArrayOf(EGL14.EGL_NONE), 0)
        check(window != EGL14.EGL_NO_SURFACE) { "No EGL surface for the adhan scene: ${EGL14.eglGetError()}" }
        check(EGL14.eglMakeCurrent(display, window, window, context)) { "The adhan scene's context did not start: ${EGL14.eglGetError()}" }
    }

    fun swap() {
        // A surface that went away between frames ends here; stop() follows from its owner.
        EGL14.eglSwapBuffers(display, window)
    }

    fun release() {
        EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
        EGL14.eglDestroySurface(display, window)
        EGL14.eglDestroyContext(display, context)
        EGL14.eglReleaseThread()
    }
}
