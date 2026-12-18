package com.example.quran.core.design.gl

import android.opengl.GLES30.*
import com.example.quran.core.scene.FireflySettings
import com.example.quran.core.scene.SnowSettings
import com.example.quran.core.scene.LeafPalette
import com.example.quran.core.scene.LeafSettings
import com.example.quran.core.scene.PetalPalette
import com.example.quran.core.scene.PetalSettings
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** One triangle strip per particle, sized by the longer screen edge in either orientation. */
internal class ParticlePass<T> private constructor(
    private val program: GlProgram,
    private val vertices: Int = 4,
    private val advance: (FloatArray, Float, T) -> Float,
) {
    private val frame = FloatArray(4)

    // Integrate rates rather than multiplying elapsed time by the latest slider value.
    // Changing wind or pulse after several minutes must not move every particle at once.
    private val motion = FloatArray(4)

    fun draw(delta: Float, width: Int, height: Int, share: Float, settings: T) {
        val long = max(width, height).toFloat()
        frame[0] = width / long
        frame[1] = height / long
        frame[2] = 1f / long
        val density = advance(motion, delta, settings)
        // Reset the viewport after the landscape's own crop, including a wide adhan frame.
        glViewport(0, 0, width, height)
        glDisable(GL_DEPTH_TEST)
        glEnable(GL_BLEND)
        glBlendEquation(GL_FUNC_ADD)
        glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA)
        glUseProgram(program.id)
        program.set("frame", frame)
        program.set("motion", motion)
        glDrawArraysInstanced(GL_TRIANGLE_STRIP, 0, vertices, (density * min(width, height) / long * share).roundToInt().coerceAtLeast(1))
        glDisable(GL_BLEND)
    }

    companion object {
        fun snow() = ParticlePass<SnowSettings>(GlProgram("Snow", VERTEX, FRAGMENT)) { motion, delta, snow ->
            motion[0] += delta * (.2f + .016f * snow.speed)
            motion[1] += delta * .001f * snow.wind
            motion[2] = .35f + .013f * snow.size
            20f + 8f * snow.amount
        }

        fun leaves() = ParticlePass<LeafSettings>(
            GlProgram("Leaves", FALLING_VERTEX, LEAF_FRAGMENT), vertices = 26,
        ) { motion, delta, leaves ->
            motion[0] += delta * (.24f + .017f * leaves.speed)
            motion[1] += delta * .0014f * leaves.wind
            motion[2] = .42f + .0116f * leaves.size
            motion[3] = when (leaves.palette) {
                LeafPalette.Spring -> 0f
                LeafPalette.Autumn -> 1f
                LeafPalette.Golden -> 2f
            }
            5f + .86f * leaves.amount
        }

        fun petals() = ParticlePass<PetalSettings>(
            GlProgram("Petals", FALLING_VERTEX, PETAL_FRAGMENT, listOf("#define PETALS")), vertices = 26,
        ) { motion, delta, petals ->
            motion[0] += delta * (.24f + .017f * petals.speed)
            motion[1] += delta * .0012f * petals.wind
            motion[2] = .42f + .0116f * petals.size
            motion[3] = when (petals.palette) {
                PetalPalette.Blush -> 0f
                PetalPalette.Ivory -> 1f
                PetalPalette.Rose -> 2f
            }
            8f + 1.05f * petals.amount
        }

        fun fireflies() = ParticlePass<FireflySettings>(
            GlProgram("Fireflies", VERTEX, FRAGMENT, listOf("#define FIREFLIES")),
        ) { motion, delta, lights ->
            motion[0] += delta * (.2f + .016f * lights.movement)
            motion[1] += delta * (.2f + .016f * lights.pulse)
            motion[2] = lights.glow * .01f
            6f + lights.amount
        }
    }
}

private const val VERTEX = """
uniform vec4 frame;
uniform vec4 motion;
varying vec2 local;
varying vec2 light;
float hash(float n){
    vec3 p=fract(n*vec3(.1031,.103,.0973));
    p+=dot(p,p.yzx+33.33);
    return fract((p.x+p.y)*p.z);
}
void main(){
    float i=float(gl_InstanceID)+1.;
    float t=motion.x;
    float z=pow(hash(i),2.6);
    float phase=6.2831853*hash(i+37.);
    local=vec2(float(gl_VertexID%2),float(gl_VertexID/2))*2.-1.;
#ifdef FIREFLIES
    // Separate wander and pulse clocks. Keep the brightest lights low in the scene.
    float a=phase+t*(.49+.46*hash(i+29.));
    vec2 p=vec2(hash(i+71.),.43+.46*hash(i+26.))*frame.xy;
    p+=vec2(.048*sin(a)+.012*sin(2.7*a),.031*cos(1.37*a)+.006*sin(4.1*a));
    float beat=motion.y*(1.16+1.49*hash(i+9.))+phase;
    float glow=.5+.5*sin(beat+.35*sin(.73*beat+phase));
    light=vec2((.36+.64*z)*smoothstep(.19,.97,glow)*(.36+1.12*motion.z),hash(i+81.));
    float radius=(.009+.012*z)*(.64+.7*motion.z);
#else
    // Near flakes fall faster and soften out of focus. A broad gust carries the whole shower.
    float speed=.043+.043*hash(i+77.)+.091*z;
    float cycle=hash(i+71.)+t*speed/(frame.y+.04);
    float y=fract(cycle)*(frame.y+.04)-.02;
    float a=phase+t*(.92+.84*hash(i+8.));
    float x=hash(i+floor(cycle)*.73+23.)*(frame.x+.05)+motion.y*(.65+.7*z)+
        .037*sin(.49*t-1.6*y)+(.009+.016*z)*sin(a);
    vec2 p=vec2(mod(x,frame.x+.05)-.025,y);
    float blur=smoothstep(.72,1.,z);
    float radius=max(1.08*frame.z,motion.z*(.00091+.0024*z+.004*blur));
    light=vec2((.26+.54*z)*(.76+.24*cos(a*1.41))*(1.-.56*blur),blur);
    float stretch=.8+.2*sin(a*1.7);
#endif
    vec2 offset=local*radius;
#ifndef FIREFLIES
    offset.x*=stretch;
#endif
    gl_Position=vec4(((p+offset)/frame.xy*2.-1.)*vec2(1.,-1.),0.,1.);
}
"""

private const val FRAGMENT = """
varying vec2 local;
varying vec2 light;
void main(){
    float d=dot(local,local);
#ifdef FIREFLIES
    float core=exp(-174.*d), halo=exp(-6.8*d);
    vec3 amber=mix(vec3(1.,.72,.23),vec3(1.,.92,.47),light.y);
    gl_FragColor=vec4(mix(amber,vec3(1.,1.,.79),core),min(1.,light.x*(.26*halo+.74*core)));
#else
    float edge=mix(1.-smoothstep(.12,1.,d),exp(-3.1*d),light.y);
    gl_FragColor=vec4(.9,.95,1.,edge*light.x);
#endif
}
"""
