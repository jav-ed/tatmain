package com.example.quran.core.design.scene.web.gl

import android.graphics.Bitmap
import android.opengl.GLES30.*
import com.example.quran.core.design.gl.GlDrawing
import com.example.quran.core.design.gl.paintingTexture
import com.example.quran.core.design.scene.web.flag.AqsaCloth
import com.example.quran.core.design.scene.web.SceneFile
import com.example.quran.core.scene.web.WebPlace
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Draws one Tatmain_Web scene the way Landscapes/renderer.ts and display.ts do: the passes into their targets,
 * then the canvas onto the screen as the page's CSS places it, screened over the full-resolution painting
 * (`#lights{mix-blend-mode:screen}`) or shown whole: Al-Aqsa, and a painting whose leaves move (Andalusia's garden,
 * which the scene file marks with composite "copy" and a fixed `overlay` of 0). Only that last step and Al-Aqsa's per-frame
 * JavaScript (AqsaCloth) are ours; every scene shader is the website's text. Lives on the GL thread only.
 */
internal class SceneRenderer(private val place: WebPlace, private val data: SceneFile, private val painting: Bitmap, private val density: Float) : GlDrawing {
    /** The app screen's own room for the flag (FlagLayout), or null for the website's own placement. */
    var hoist: FloatArray? = null

    private val passes: List<Pair<RenderTarget, List<GlMesh>>>
    private val nativePetals: GlMesh?
    private val composite: GlMesh
    private val paintingId: Int
    private val targets = HashMap<String, RenderTarget>()
    private val canvas = if (data.composite == "screen") "light" else "frame"
    private val fullFrame = data.frame == "screen"
    private val projection = data.projection?.toFloatArray()
    private val cloth: GlMesh?
    private val aqsa: AqsaCloth?
    private var screenW = 0
    private var screenH = 0
    private val portrait = if (painting.height > painting.width) 1f else 0f

    init {
        passes = data.passes.map { pass ->
            val target = targets.getOrPut(pass.target) { RenderTarget(pass.mipmaps, pass.depth) }
            target to pass.meshes.mapIndexed { i, m -> GlMesh("${place.file} ${pass.target} mesh $i", m) }
        }
        composite = GlMesh("${data.composite} composite", if (data.composite == "screen") SCREEN else COPY)
        val meshes = passes.flatMap { it.second }
        // Only Andalusia exports a separate petal mesh. The adjustable layer takes its place.
        nativePetals = meshes.singleOrNull { "#define PETAL 1" in it.data.defines }
        check((place == WebPlace.Andalusia) == (nativePetals != null)) {
            "Expected one PETAL mesh for Andalusia only, check the exported scene for ${place.pack}"
        }
        cloth = meshes.firstOrNull { it.data.live }
        aqsa = cloth?.let { AqsaCloth(place == WebPlace.AqsaBlue, painting.width, painting.height, it.data.index.toIntArray()) }
        check(place.aqsa == (aqsa != null)) { "${place.pack} and its scene file disagree on whether a cloth moves" }
        paintingId = paintingTexture(painting)
        glDisable(GL_CULL_FACE)
    }

    /** display.ts size(): the long side in CSS pixels times at most 1.65, between 800 and 1640, in the canvas's shape. */
    override fun resize(width: Int, height: Int) {
        screenW = width
        screenH = height
        // The painting's shape, or the screen's for Al-Aqsa (at quality 1, above its floor of .8).
        val aspect = if (fullFrame) width.toFloat() / height else painting.width.toFloat() / painting.height
        val cssLong = max(width, height) / density
        val long = min(1640, max(800, (cssLong * min(density, 1.65f)).roundToInt()))
        val w = (long * min(aspect, 1f)).roundToInt()
        val h = (long * min(1f / aspect, 1f)).roundToInt()
        for (target in targets.values) target.resize(w, h)
    }

    /** One frame at [seconds] of the web's clock, with the flag in [hoist] if the screen keeps a room for it. */
    override fun draw(seconds: Float, replacePetals: Boolean) {
        check(screenW > 0) { "The scene was drawn before it knew its size" }
        val frame = frameUniforms(seconds, hoist)
        for ((target, meshes) in passes) {
            target.begin()
            targets["emission"]?.let { if (it !== target) bind(1, it.texture) }
            bind(0, paintingId)
            for (mesh in meshes) {
                if (replacePetals && mesh === nativePetals) continue
                mesh.draw(frame, projection)
            }
            target.end()
        }
        drawComposite(frame)
    }

    // renderer.ts draw(): painting scenes feed `t` as seconds·π/12, the Fjord `seconds`, Al-Aqsa its own update().
    // `overlay` is not fed: each scene file fixes it (light only, or the whole picture), as the website chooses per scene.
    private fun frameUniforms(seconds: Float, hoist: FloatArray?): Map<String, FloatArray> {
        val frame = hashMapOf(
            "seconds" to floatArrayOf(seconds), "t" to floatArrayOf((seconds * PI / 12).toFloat()),
            "portrait" to floatArrayOf(portrait), "vertical" to floatArrayOf(portrait),
            "strength" to floatArrayOf(1f), "intensity" to floatArrayOf(1f),
            "painting" to floatArrayOf(0f), "emission" to floatArrayOf(1f), "light" to floatArrayOf(2f),
        )
        if (aqsa == null || cloth == null) return frame
        val target = targets.getValue(canvas)
        aqsa.update(seconds.toDouble(), target.width, target.height, hoist)
        frame.putAll(aqsa.uniforms(seconds))
        cloth.update("position", aqsa.position)
        cloth.update("normal", aqsa.normal)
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
            val (focusX, focusY) = place.focus(screenH > screenW)
            val scale = max(screenW.toFloat() / painting.width, screenH.toFloat() / painting.height)
            val w = (painting.width * scale).roundToInt()
            val h = (painting.height * scale).roundToInt()
            val x = ((screenW - w) * focusX).roundToInt()
            // GL counts y from the bottom, CSS from the top.
            val y = screenH - h - ((screenH - h) * focusY).roundToInt()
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
