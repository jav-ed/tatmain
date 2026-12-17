package com.javedab.motionlab.scenes

import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.SystemClock
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.platform.LocalContext
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min

/**
 * Option A: the Makkah fragment shader translated to AGSL by art/to_agsl.py, drawn by Compose's own Canvas.
 * It runs at the screen's full resolution, where the web draws its light smaller (display.ts size()).
 */
@RequiresApi(33)
@Composable
internal fun AgslScene(scene: WebScene, stats: FrameStats, held: Float?) {
    check(scene == WebScene.Makkah) { "Only Makkah is translated to AGSL; the other scenes need a vertex stage" }
    val context = LocalContext.current
    val painting = remember { loadPainting(context, scene.portrait) }
    val shader = remember {
        val source = context.assets.open("web_scenes/makkah.agsl").bufferedReader().use { it.readText() }
        RuntimeShader(source).apply {
            setInputShader("painting", BitmapShader(painting, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                filterMode = BitmapShader.FILTER_MODE_LINEAR
            })
            setFloatUniform("paintingSize", painting.width.toFloat(), painting.height.toFloat())
            setFloatUniform("strength", 1f)
            setFloatUniform("vertical", 1f)
        }
    }
    val brush = remember { ShaderBrush(shader) }
    val seconds = remember { mutableFloatStateOf(held ?: 0f) }

    // The web's clock and pace: 30 frames a second, at most 140 ms per step.
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) withFrameNanos { now ->
            if (last == 0L || now - last >= FRAME_NANOS - 1_000_000) {
                if (last != 0L && held == null) seconds.floatValue += min(now - last, 140_000_000L) / 1e9f
                last = now
            }
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val start = SystemClock.elapsedRealtimeNanos()
        val scale = max(size.width / painting.width, size.height / painting.height)
        val w = painting.width * scale
        val h = painting.height * scale
        shader.setFloatUniform("frame", (size.width - w) * scene.focusX, (size.height - h) * scene.focusY, w, h)
        shader.setFloatUniform("t", (seconds.floatValue * PI / 12).toFloat())
        drawRect(brush)
        // Recording the draw call only: the shader itself runs later on the GPU and shows in the frame rate.
        stats.drew((SystemClock.elapsedRealtimeNanos() - start) / 1e6f, "AGSL at ${size.width.toInt()}×${size.height.toInt()}")
    }
}
