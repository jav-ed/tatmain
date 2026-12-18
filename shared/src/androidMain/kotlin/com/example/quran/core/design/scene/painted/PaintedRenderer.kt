package com.example.quran.core.design.scene.painted

import android.graphics.Bitmap
import android.opengl.GLES30.*
import com.example.quran.core.design.gl.GlDrawing
import com.example.quran.core.design.gl.GlProgram
import com.example.quran.core.design.gl.paintingTexture
import com.example.quran.core.calendar.MoonShape
import com.example.quran.core.design.scene.time.NOON
import com.example.quran.core.scene.painted.PaintedLandscape
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Draws one painted landscape as its designer's contract says (Integration.md of the package): a full-screen plane, the scene's fragment shader,
 * the painting on unit 0 and the guide on unit 1, no depth, no blending, no second crop (the shader crops to the screen itself) and `home` 1:
 * the shader's own calm behind the date and the prayer line, tuned to each painting, stands in for the app's veil (sceneLook lays none). Lives on the GL thread only.
 */
internal class PaintedRenderer(landscape: PaintedLandscape, vertex: String, fragment: String, painting: Bitmap?, guide: Bitmap?) : GlDrawing {
    /** What the scene is drawn in; set on the GL thread before a frame. */
    var light = PaintedLight(NOON, 0f, MoonShape(0f, waxing = true))
    /** Where it draws: the window (0), or a card's framebuffer for a still. */
    var framebuffer = 0
    private val program = GlProgram("Painted ${landscape.id}", vertex, fragment)
    private val paintingId = painting?.let(::paintingTexture)
    private val guideId = guide?.let(::paintingTexture)
    private val position = program.attribute("position")
    private val uv = program.attribute("uv")
    private var width = 0
    private var height = 0

    init {
        check(position >= 0 && uv >= 0) { "The plane of '${landscape.id}' has no position or uv input; its vertex shader is not the designer's plane.vert" }
    }

    override fun resize(width: Int, height: Int) {
        this.width = width
        this.height = height
    }

    override fun draw(seconds: Float, replacePetals: Boolean) {
        check(width > 0) { "The painted landscape was drawn before it knew its size" }
        glBindFramebuffer(GL_FRAMEBUFFER, framebuffer)
        glViewport(0, 0, width, height)
        glDisable(GL_DEPTH_TEST)
        glDisable(GL_BLEND)
        glDisable(GL_CULL_FACE)
        glUseProgram(program.id)
        // Units 0 and 1 belong to the painting and the guide during this draw; a scene without them (Ebru, the storm's guide) never reads them.
        if (paintingId != null) bind(0, paintingId)
        if (guideId != null) bind(1, guideId)
        program.set("painting", floatArrayOf(0f))
        program.set("guide", floatArrayOf(1f))
        // Unscaled seconds: the adhan's website scenes take seconds·π/12, these do not.
        program.set("t", floatArrayOf(seconds))
        program.set("hour", floatArrayOf(light.hour))
        program.set("aspect", floatArrayOf(width.toFloat() / height))
        program.set("weather", floatArrayOf(light.weather))
        // Only the Moon of the month reads these; the drivers drop them from the other programs, where setting them does nothing.
        program.set("moonLit", floatArrayOf(light.moon.lit))
        program.set("waxing", floatArrayOf(if (light.moon.waxing) 1f else 0f))
        program.set("home", floatArrayOf(1f))
        glEnableVertexAttribArray(position)
        glVertexAttribPointer(position, 3, GL_FLOAT, false, 0, PLANE)
        glEnableVertexAttribArray(uv)
        glVertexAttribPointer(uv, 2, GL_FLOAT, false, 0, PLANE_UV)
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4)
    }

    /** Frees the program and the textures; the context must be current. */
    fun release() {
        glDeleteProgram(program.id)
        val textures = listOfNotNull(paintingId, guideId).toIntArray()
        if (textures.isNotEmpty()) glDeleteTextures(textures.size, textures, 0)
    }

    private fun bind(unit: Int, texture: Int) {
        glActiveTexture(GL_TEXTURE0 + unit)
        glBindTexture(GL_TEXTURE_2D, texture)
    }
}

// The plane of the contract: bottom left (-1,-1,0) with uv (0,0), top right (1,1,0) with uv (1,1), as a strip of two triangles.
private val PLANE = floats(-1f, -1f, 0f, 1f, -1f, 0f, -1f, 1f, 0f, 1f, 1f, 0f)
private val PLANE_UV = floats(0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f)

private fun floats(vararg values: Float): FloatBuffer =
    ByteBuffer.allocateDirect(values.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(values); position(0) }
