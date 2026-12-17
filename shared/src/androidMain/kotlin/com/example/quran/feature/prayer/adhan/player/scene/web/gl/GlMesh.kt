package com.example.quran.feature.prayer.adhan.player.scene.web.gl

import android.opengl.GLES30.*
import com.example.quran.feature.prayer.adhan.player.scene.web.SceneMesh
import com.example.quran.core.design.gl.GlProgram
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/** One exported mesh with its program, its vertex buffers in a VAO and the blending and depth Three.js gave it. */
internal class GlMesh(name: String, val data: SceneMesh) {
    val program = GlProgram(name, data.vertex, data.fragment, data.defines)
    private val vao: Int
    private val count = data.index.size
    private val buffers = HashMap<String, Pair<Int, FloatBuffer>>()
    private val fixed = data.uniforms.fixed.mapValues { floatArrayOf(it.value) }

    init {
        val ids = IntArray(1)
        glGenVertexArrays(1, ids, 0)
        vao = ids[0]
        glBindVertexArray(vao)
        for ((attribute, values) in data.attributes) {
            val location = program.attribute(attribute)
            // Three.js geometry carries normals and uvs a shader may not read; those have no location.
            if (location < 0) continue
            val created = IntArray(1)
            glGenBuffers(1, created, 0)
            glBindBuffer(GL_ARRAY_BUFFER, created[0])
            // A live cloth's points come empty from the file and are filled every frame (update).
            val numbers = values.size * values.count
            val bytes = direct(numbers * 4).asFloatBuffer()
            if (values.data.isNotEmpty()) bytes.put(values.data.toFloatArray()).position(0)
            glBufferData(GL_ARRAY_BUFFER, numbers * 4, bytes, if (data.live) GL_DYNAMIC_DRAW else GL_STATIC_DRAW)
            glEnableVertexAttribArray(location)
            glVertexAttribPointer(location, values.size, GL_FLOAT, false, 0, 0)
            buffers[attribute] = created[0] to bytes
        }
        val elements = IntArray(1)
        glGenBuffers(1, elements, 0)
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, elements[0])
        val indices = direct(count * 2).asShortBuffer().put(ShortArray(count) { data.index[it].toShort() }).position(0)
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, count * 2, indices, GL_STATIC_DRAW)
        glBindVertexArray(0)
    }

    /** Replaces a vertex attribute for this frame, as Three.js does when `needsUpdate` is set (the Al-Aqsa cloth). */
    fun update(attribute: String, values: FloatArray) {
        val (id, bytes) = buffers[attribute] ?: error("This mesh has no attribute $attribute that its shader reads")
        check(values.size == bytes.capacity()) { "Attribute $attribute holds ${bytes.capacity()} values, got ${values.size}" }
        bytes.position(0)
        bytes.put(values).position(0)
        glBindBuffer(GL_ARRAY_BUFFER, id)
        glBufferSubData(GL_ARRAY_BUFFER, 0, values.size * 4, bytes)
    }

    /** Draws with the values the frame provides; a mesh's own fixed values (a curtain's layer) win. */
    fun draw(frame: Map<String, FloatArray>, projection: FloatArray?) {
        glUseProgram(program.id)
        for (name in data.uniforms.names) {
            val value = fixed[name] ?: frame[name] ?: error("The frame gives no value for uniform $name")
            program.set(name, value)
        }
        if (projection != null) {
            program.setMatrix("projectionMatrix", projection)
            program.setMatrix("modelViewMatrix", IDENTITY)
        }
        blend(data.blending)
        // Three.js: depth test with LessEqual when the material asks for it, depth writes as the material says.
        if (data.depthTest) {
            glEnable(GL_DEPTH_TEST)
            glDepthFunc(GL_LEQUAL)
        } else {
            glDisable(GL_DEPTH_TEST)
        }
        glDepthMask(data.depthWrite)
        glBindVertexArray(vao)
        glDrawElements(GL_TRIANGLES, count, GL_UNSIGNED_SHORT, 0)
        glBindVertexArray(0)
    }
}

// The three blendings as Three.js sets them for a material that is not premultiplied (WebGLState.setBlending).
private fun blend(blending: String) {
    when (blending) {
        "none" -> glDisable(GL_BLEND)
        "additive" -> {
            glEnable(GL_BLEND)
            glBlendEquation(GL_FUNC_ADD)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE)
        }
        "normal" -> {
            glEnable(GL_BLEND)
            glBlendEquation(GL_FUNC_ADD)
            glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA)
        }
        else -> error("Unknown blending $blending")
    }
}

private val IDENTITY = floatArrayOf(1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f)

internal fun direct(bytes: Int): ByteBuffer = ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder())
