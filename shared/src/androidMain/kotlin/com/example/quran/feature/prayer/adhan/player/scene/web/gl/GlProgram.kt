package com.example.quran.feature.prayer.adhan.player.scene.web.gl

import android.opengl.GLES30.*

// The lines Three.js 0.180 puts before a ShaderMaterial's own text on WebGL 2. WebGL 2 is OpenGL ES 3.0, so
// with the same prelude the website's shaders compile here unchanged. Unused uniforms are dropped by the driver.
private const val VERTEX_PRELUDE = """#version 300 es
#define attribute in
#define varying out
#define texture2D texture
precision highp float;
precision highp int;
precision highp sampler2D;
uniform mat4 modelMatrix;
uniform mat4 modelViewMatrix;
uniform mat4 projectionMatrix;
uniform mat4 viewMatrix;
uniform mat3 normalMatrix;
uniform vec3 cameraPosition;
uniform bool isOrthographic;
in vec3 position;
in vec3 normal;
in vec2 uv;
"""

private const val FRAGMENT_PRELUDE = """#version 300 es
#define varying in
layout(location = 0) out highp vec4 pc_fragColor;
#define gl_FragColor pc_fragColor
#define texture2D texture
precision highp float;
precision highp int;
precision highp sampler2D;
uniform mat4 viewMatrix;
uniform vec3 cameraPosition;
uniform bool isOrthographic;
"""

/** A linked program with its active uniforms, set by name and by the type the shader declares. */
internal class GlProgram(name: String, vertex: String, fragment: String, defines: List<String> = emptyList()) {
    val id: Int
    private val uniforms = HashMap<String, Pair<Int, Int>>()

    init {
        val head = defines.joinToString("\n", postfix = "\n")
        val vs = compile(GL_VERTEX_SHADER, VERTEX_PRELUDE + head + vertex, name)
        val fs = compile(GL_FRAGMENT_SHADER, FRAGMENT_PRELUDE + head + fragment, name)
        id = glCreateProgram()
        glAttachShader(id, vs)
        glAttachShader(id, fs)
        glLinkProgram(id)
        val status = IntArray(1)
        glGetProgramiv(id, GL_LINK_STATUS, status, 0)
        check(status[0] == GL_TRUE) { "$name failed to link: ${glGetProgramInfoLog(id)}" }
        glDeleteShader(vs)
        glDeleteShader(fs)
        val count = IntArray(1)
        glGetProgramiv(id, GL_ACTIVE_UNIFORMS, count, 0)
        val size = IntArray(1)
        val type = IntArray(1)
        for (i in 0 until count[0]) {
            val uniform = glGetActiveUniform(id, i, size, 0, type, 0)
            uniforms[uniform] = glGetUniformLocation(id, uniform) to type[0]
        }
    }

    fun attribute(name: String) = glGetAttribLocation(id, name)

    /** Sets a uniform the shader uses. A name the driver dropped as unused is skipped, which is GL's own rule. */
    fun set(name: String, value: FloatArray) {
        val (location, type) = uniforms[name] ?: return
        val size = when (type) {
            GL_FLOAT, GL_BOOL, GL_INT, GL_SAMPLER_2D -> 1
            GL_FLOAT_VEC4 -> 4
            else -> error("Uniform $name has GL type $type, which the scene renderer does not set")
        }
        check(value.size == size) { "Uniform $name takes $size numbers, the frame gives ${value.size}" }
        when (type) {
            GL_FLOAT -> glUniform1f(location, value[0])
            GL_FLOAT_VEC4 -> glUniform4fv(location, 1, value, 0)
            else -> glUniform1i(location, value[0].toInt())
        }
    }

    fun setMatrix(name: String, value: FloatArray) {
        val (location, type) = uniforms[name] ?: return
        check(type == GL_FLOAT_MAT4) { "Uniform $name is not a mat4" }
        glUniformMatrix4fv(location, 1, false, value, 0)
    }

    private fun compile(kind: Int, source: String, name: String): Int {
        val shader = glCreateShader(kind)
        glShaderSource(shader, source)
        glCompileShader(shader)
        val status = IntArray(1)
        glGetShaderiv(shader, GL_COMPILE_STATUS, status, 0)
        check(status[0] == GL_TRUE) {
            val stage = if (kind == GL_VERTEX_SHADER) "vertex" else "fragment"
            "$name $stage shader failed: ${glGetShaderInfoLog(shader)}"
        }
        return shader
    }
}
