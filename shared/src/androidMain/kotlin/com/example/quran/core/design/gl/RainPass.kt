package com.example.quran.core.design.gl

import android.opengl.GLES30.*
import com.example.quran.core.scene.RainSettings
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** One instanced draw after the landscape. Only pixels along a drop run the fragment shader. */
internal class RainPass {
    private val program = GlProgram("Rain over the landscape", RAIN_VERTEX, RAIN_FRAGMENT)
    private val view = FloatArray(4)
    private val style = FloatArray(4)
    private var last = 0f
    private var travel = 0f

    fun draw(seconds: Float, width: Int, height: Int, rain: RainSettings, share: Float) {
        val long = max(width, height).toFloat()
        val speed = .36f + .012f * rain.speed
        // Integrate speed so changing it does not jump every drop to a new position.
        travel += (seconds - last).coerceIn(0f, .14f) * speed
        last = seconds
        view[0] = width / long
        view[1] = height / long
        view[2] = 1f / long
        view[3] = travel
        style[0] = rain.amount * .01f
        style[1] = rain.wind * .006f
        style[2] = rain.size * .01f
        style[3] = speed

        // The website painting may have an oversized, off-centre viewport. Rain covers the visible glass.
        glViewport(0, 0, width, height)
        glDisable(GL_DEPTH_TEST)
        glEnable(GL_BLEND)
        glBlendEquation(GL_FUNC_ADD)
        glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA)
        glUseProgram(program.id)
        program.set("frame", view)
        program.set("rain", style)
        val count = ((200 + 2450 * style[0]) * share * min(width, height) / long).roundToInt()
        glDrawArraysInstanced(GL_TRIANGLE_STRIP, 0, 4, count)
        glDisable(GL_BLEND)
    }
}

// One long edge is one unit in either orientation. Each new flight starts above the frame,
// with its own crosswind. The changing gust is integrated into the path and its tangent.
private const val RAIN_VERTEX = """
uniform vec4 frame, rain;
varying vec2 local;
varying vec3 optics;

float seed(float id) {
    vec3 p=fract(id*vec3(.1031,.1030,.0973));
    p+=dot(p,p.yzx+33.33);
    return fract((p.x+p.y)*p.z);
}

void main(){
    float id=float(gl_InstanceID)+1.;
    float depth=pow(seed(id),2.3);
    float velocity=mix(.39,1.48,depth)*(.76+.46*seed(id+35.));
    float path=frame.y+.18;
    float flight=frame.w*velocity/path+seed(id+79.);
    float y=fract(flight)*path-.09;
    float cycle=id+floor(flight)*.3187;
    float crossWind=rain.y+(.036+.06*abs(rain.y))*(seed(cycle+5.)-.5);
    float phase=1.81*frame.w+3.1*seed(cycle+7.);
    float sway=.013*abs(rain.y);
    float x=seed(cycle+133.)*(frame.x+.2)+crossWind*y+sway*sin(phase);
    x=mod(x,frame.x+.2)-.1;
    vec2 dir=normalize(vec2(crossWind+1.81*sway*cos(phase)/velocity,1.));
    vec2 normal=vec2(dir.y,-dir.x);

    // Distant drizzle, crisp middle streaks, and the occasional defocused drop very close by.
    float soft=smoothstep(.72,1.,depth);
    float radius=(.00028+.00062*depth)*(.48+1.15*rain.z)+soft*.0016;
    float width=max(frame.z*.93,radius*1.6);
    float lengthAlong=.003+velocity*(.009+.014*rain.z)*rain.w;
    local=vec2(float(gl_VertexID%2),float(gl_VertexID/2))*2.-1.;
    vec2 p=vec2(x,y)+normal*local.x*width+dir*local.y*lengthAlong;
    gl_Position=vec4((p/frame.xy*2.-1.)*vec2(1.,-1.),0.,1.);

    float gleam=.55+.45*seed(cycle+66.);
    float opacity=(.21+.32*depth)*(.73+.44*rain.x)*gleam*radius/width;
    optics=vec3(opacity*(1.-soft*.66),soft,seed(cycle+68.));
}
"""

private const val RAIN_FRAGMENT = """
varying vec2 local;
varying vec3 optics;
void main(){
    float fall=smoothstep(-1.,.28,local.y)*(1.-smoothstep(.48,1.,local.y));
    float focus=mix(5.4,2.7,optics.y);
    float line=exp(-focus*local.x*local.x);
    float glint=1.-smoothstep(.0,.32,abs(local.y-.39));
    float alpha=line*fall*optics.x*(.72+.55*glint);
    vec3 light=mix(vec3(.64,.76,.87),vec3(.94,.96,1.),optics.z);
    gl_FragColor=vec4(light,alpha);
}
"""
