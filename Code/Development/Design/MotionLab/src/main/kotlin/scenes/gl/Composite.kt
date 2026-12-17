package com.javedab.motionlab.scenes.gl

import com.javedab.motionlab.scenes.Attribute
import com.javedab.motionlab.scenes.Blending
import com.javedab.motionlab.scenes.MeshData

// Our own last step, how the web canvas meets the page. Neither is a website shader: the browser does this in CSS.

/** `#lights{mix-blend-mode:screen}`: the light screened over the painting `<img>` (every scene but Al-Aqsa). */
internal val SCREEN = quad(
    """uniform sampler2D painting, light; varying vec2 coord;
    void main(){vec3 base=texture2D(painting,coord).rgb; vec3 l=texture2D(light,coord).rgb; gl_FragColor=vec4(base+(1.-base)*l,1.);}""",
    listOf("painting", "light"),
)

/** Al-Aqsa's canvas shown whole with `object-fit:fill` and normal blending (landscapes.css): the browser stretches it. */
internal val COPY = quad(
    """uniform sampler2D light; varying vec2 coord;
    void main(){gl_FragColor=vec4(texture2D(light,coord).rgb,1.);}""",
    listOf("light"),
)

private fun quad(fragment: String, uniforms: List<String>) = MeshData(
    vertex = "varying vec2 coord; void main(){coord=uv; gl_Position=vec4(position.xy,0.,1.);}",
    fragment = fragment,
    defines = emptyList(),
    blending = Blending.None,
    depthTest = false,
    depthWrite = false,
    live = false,
    uniformNames = uniforms,
    fixed = emptyMap(),
    attributes = mapOf(
        "position" to Attribute(3, floatArrayOf(-1f, -1f, 0f, 1f, -1f, 0f, -1f, 1f, 0f, 1f, 1f, 0f)),
        "uv" to Attribute(2, floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f)),
    ),
    index = shortArrayOf(0, 1, 2, 2, 1, 3),
)
