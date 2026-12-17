package com.javedab.motionlab.scenes.gl

import android.opengl.GLSurfaceView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.javedab.motionlab.scenes.FRAME_NANOS
import com.javedab.motionlab.scenes.FrameStats
import com.javedab.motionlab.scenes.WebScene
import com.javedab.motionlab.scenes.loadPainting
import com.javedab.motionlab.scenes.loadScene

/**
 * Option B: the website's GLSL on OpenGL ES 3. GLSurfaceView keeps the prototype short; the app would use
 * AndroidExternalSurface with its own EGL instead. Frames are requested at the web's 30 per second.
 */
@Composable
internal fun GlSceneView(scene: WebScene, stats: FrameStats, held: Float?) {
    val context = LocalContext.current
    val view = remember(scene) {
        val renderer = SceneRenderer(scene, loadScene(context, scene), loadPainting(context, scene.portrait), context.resources.displayMetrics.density, stats, held)
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(3)
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
        }
    }
    AndroidView({ view }, Modifier.fillMaxSize())
    DisposableEffect(view) { onDispose { view.onPause() } }

    // display.ts draws when at least the interval less a millisecond has passed since the last frame.
    LaunchedEffect(view) {
        var last = 0L
        while (true) withFrameNanos { now ->
            if (now - last >= FRAME_NANOS - 1_000_000) {
                view.requestRender()
                last = now
            }
        }
    }
}
