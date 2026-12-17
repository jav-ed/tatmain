package com.javedab.motionlab.scenes.gl

import android.graphics.Bitmap
import android.opengl.GLES30.*
import android.opengl.GLSurfaceView
import android.os.SystemClock
import com.javedab.motionlab.scenes.AqsaShot
import com.javedab.motionlab.scenes.FrameStats
import com.javedab.motionlab.scenes.SceneData
import com.javedab.motionlab.scenes.WebScene
import com.javedab.motionlab.scenes.objects
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Draws one Tatmain_Web scene the way Landscapes/renderer.ts and display.ts do: the passes into their
 * targets, then the canvas onto the screen as the page's CSS places it, screened over the full-resolution
 * painting (`#lights{mix-blend-mode:screen}`) or, for Al-Aqsa, shown whole. Only that last step and Al-Aqsa's
 * per-frame JavaScript (AqsaShot) are ours; every scene shader is the website's text.
 */
internal class SceneRenderer(
    private val scene: WebScene,
    private val data: SceneData,
    private val painting: Bitmap,
    private val density: Float,
    val stats: FrameStats,
    held: Float?,
) : GLSurfaceView.Renderer {
    private lateinit var passes: List<Pair<RenderTarget, List<GlMesh>>>
    private lateinit var composite: GlMesh
    private var paintingId = 0
    private val targets = HashMap<String, RenderTarget>()
    private val canvas: String
    private val fullFrame = data.frame == "screen"
    private val aqsa: AqsaShot?
    private var cloth: GlMesh? = null
    private var lightSize = ""
    private var screenW = 0
    private var screenH = 0
    private var scriptMillis = 0f

    // The web's clock: it advances by the real time between drawn frames, at most 140 ms, and never wraps.
    private var seconds = held ?: 0f
    private var last = 0L
    private val frozen = held != null

    init {
        canvas = when (data.composite) {
            "screen" -> "light"
            "copy" -> "frame"
            else -> error("${data.name} has composite ${data.composite}, which the prototype does not know")
        }
        check(data.passes.any { it.target == canvas }) { "${data.name} composites $canvas but has no pass drawing it" }
        check(fullFrame || data.frame == "painting") { "${data.name} has frame ${data.frame}" }
        val live = data.passes.flatMap { it.meshes }.filter { it.live }
        aqsa = if (data.reference == null) {
            check(live.isEmpty()) { "${data.name} has a cloth that moves but no Al-Aqsa port to move it" }
            null
        } else {
            // Al-Aqsa: one live cloth, moved by our port of the website's JavaScript, proven before it draws.
            check(live.size == 1) { "${data.name} needs exactly one live cloth mesh, it has ${live.size}" }
            check(painting.width == 863 && painting.height == 1823) {
                "The Al-Aqsa references were made for an 863×1823 portrait, this painting is ${painting.width}×${painting.height}"
            }
            val index = live[0].index
            for (reference in data.reference.objects()) {
                AqsaShot(reference.getBoolean("twilight"), painting.width, painting.height, index).check(reference)
            }
            AqsaShot(scene == WebScene.AqsaBlue, painting.width, painting.height, index)
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        targets.clear()
        passes = data.passes.map { pass ->
            val target = targets.getOrPut(pass.target) { RenderTarget(pass.mipmaps, pass.depth) }
            target to pass.meshes.mapIndexed { i, m -> GlMesh("${data.name} ${pass.target} mesh $i", m) }
        }
        cloth = passes.flatMap { it.second }.firstOrNull { it.data.live }
        composite = GlMesh("${data.composite} composite", if (data.composite == "screen") SCREEN else COPY)
        paintingId = paintingTexture(painting)
        glDisable(GL_DEPTH_TEST)
        glDisable(GL_CULL_FACE)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        screenW = width
        screenH = height
        // display.ts size(): the long side in CSS pixels times at most 1.65, between 800 and 1640, in the canvas's
        // shape: the painting's, or the screen's for Al-Aqsa (at quality 1, above its floor of .8).
        val aspect = if (fullFrame) width.toFloat() / height else painting.width.toFloat() / painting.height
        val cssLong = max(width, height) / density
        val long = min(1640, max(800, (cssLong * min(density, 1.65f)).roundToInt()))
        val w = (long * min(aspect, 1f)).roundToInt()
        val h = (long * min(1f / aspect, 1f)).roundToInt()
        for (target in targets.values) target.resize(w, h)
        lightSize = "${w}×$h $canvas on ${width}×$height"
    }

    override fun onDrawFrame(gl: GL10?) {
        val start = SystemClock.elapsedRealtimeNanos()
        val now = SystemClock.uptimeMillis()
        if (last != 0L && !frozen) seconds += min(now - last, 140L) * .001f
        last = now
        val frame = frameUniforms()
        for ((target, meshes) in passes) {
            target.begin()
            targets["emission"]?.let { if (it !== target) bind(1, it.texture) }
            bind(0, paintingId)
            for (mesh in meshes) mesh.draw(frame, data.projection)
            target.end()
        }
        drawComposite(frame)
        stats.drew((SystemClock.elapsedRealtimeNanos() - start) / 1e6f, lightSize, scriptMillis)
    }

    // renderer.ts draw(): painting scenes feed `t` as seconds·π/12, the Fjord `seconds`, Al-Aqsa its own update().
    private fun frameUniforms(): Map<String, FloatArray> {
        val portrait = if (painting.height > painting.width) 1f else 0f
        val frame = hashMapOf(
            "seconds" to floatArrayOf(seconds), "t" to floatArrayOf((seconds * PI / 12).toFloat()),
            "portrait" to floatArrayOf(portrait), "vertical" to floatArrayOf(portrait),
            "strength" to floatArrayOf(1f), "intensity" to floatArrayOf(1f), "overlay" to floatArrayOf(1f),
            "painting" to floatArrayOf(0f), "emission" to floatArrayOf(1f), "light" to floatArrayOf(2f),
        )
        if (aqsa == null) return frame
        val target = targets.getValue(canvas)
        val start = SystemClock.elapsedRealtimeNanos()
        aqsa.update(seconds.toDouble(), target.width, target.height)
        scriptMillis = (SystemClock.elapsedRealtimeNanos() - start) / 1e6f
        frame.putAll(aqsa.uniforms(seconds))
        val mesh = cloth ?: error("Al-Aqsa's cloth mesh was not built")
        mesh.update("position", aqsa.position)
        mesh.update("normal", aqsa.normal)
        return frame
    }

    // object-fit: cover with the scene's object-position for the painting scenes; Al-Aqsa's canvas fills the screen.
    private fun drawComposite(frame: Map<String, FloatArray>) {
        glBindFramebuffer(GL_FRAMEBUFFER, 0)
        glDisable(GL_DEPTH_TEST)
        glViewport(0, 0, screenW, screenH)
        glClearColor(0f, 0f, 0f, 1f)
        glClear(GL_COLOR_BUFFER_BIT)
        if (!fullFrame) {
            val scale = max(screenW.toFloat() / painting.width, screenH.toFloat() / painting.height)
            val w = (painting.width * scale).roundToInt()
            val h = (painting.height * scale).roundToInt()
            val x = ((screenW - w) * scene.focusX).roundToInt()
            // GL counts y from the bottom, CSS from the top.
            val y = screenH - h - ((screenH - h) * scene.focusY).roundToInt()
            glViewport(x, y, w, h)
        }
        bind(0, paintingId)
        bind(2, targets.getValue(canvas).texture)
        composite.draw(frame, null)
    }

    private fun bind(unit: Int, texture: Int) {
        glActiveTexture(GL_TEXTURE0 + unit)
        glBindTexture(GL_TEXTURE_2D, texture)
    }
}
