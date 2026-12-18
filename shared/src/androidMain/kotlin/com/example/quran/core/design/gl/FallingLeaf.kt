package com.example.quran.core.design.gl

// A flexible strip with 12 sections. Flight and projection are independent of the silhouette.
internal const val FALLING_VERTEX = """
uniform vec4 frame;
uniform vec4 motion;
varying vec2 paper;
varying vec4 material;
varying float shade;

float seed(float n){
    vec3 p=fract(n*vec3(.1031,.103,.0973));
    p+=dot(p,p.yzx+33.33);
    return fract((p.x+p.y)*p.z);
}
mat2 rotateBy(float a){
    float c=cos(a), s=sin(a);
    return mat2(c,s,-s,c);
}
void main(){
    float i=float(gl_InstanceID)+1.;
    float path=i;
#ifdef PETALS
    // A few petals share the same current. They separate as their individual rolls change.
    float companion=max(0.,mod(i,8.)-5.);
    path-=companion;
#endif
    float depth=pow(seed(path+9.),1.55);
    float t=motion.x;
    float phase=6.2831853*seed(i+21.);
    float beat=phase+t*(1.12+.78*seed(i+5.));
    float speed=.043+.029*seed(path+12.)+.061*depth;
#ifdef PETALS
    speed*=.71;
    beat*=.83;
#endif
    // Reset height and change the entry point only when the entire strip is offscreen.
    float flight=seed(path+17.)+t*speed/(frame.y+.18);
    float y=fract(flight)*(frame.y+.18)-.09;
    float sway=sin(beat+.35*sin(.54*beat));
    float gustPhase=.87*t-1.6*y;
    float gust=pow(.5+.5*sin(gustPhase),4.);
    float drift=motion.y*(.67+.55*depth)+.081*gust+.024*sin(.55*t-y);
    float span=frame.x+.18;
    float swing=(.019+.031*depth)*sway;
    float lift=.009*cos(beat*2.)-.022*gust;
#ifdef PETALS
    swing=1.48*swing+.018*companion+.012*sin(.47*beat+phase);
    lift+=.013*companion+.007*sin(beat);
#endif
    float x=mod(seed(path+31.+floor(flight)*.83)*span+drift+swing,span)-.09;
    vec2 center=vec2(x,y+lift);

    float v=float(gl_VertexID/2)/12.;
    paper=vec2((float(gl_VertexID%2)*2.-1.)*.79,mix(-1.16,1.34,v));
    float turn=phase+t*(.49+.87*seed(i+42.))+.72*sway;
    float pitch=.55*sin(1.34*beat)+.24;
    float yaw=phase+.88*sway+.52*gust+.29*t*(seed(i+15.)-.5);
    // Turn the curved midrib and twist the blade, exposing its lighter reverse.
    float curl=.25*(paper.y*paper.y-.36);
    float twist=turn+.38*paper.y;
#ifdef PETALS
    // A shallow cup rocks in the air with occasional slow turns.
    twist=phase+.82*sway+.29*paper.y+t*(.15+.24*seed(i+42.));
    pitch=.43*sin(beat)+.12;
    yaw=phase+.72*sway+.35*gust+.17*t*(seed(i+15.)-.5);
    curl=.38*paper.y*paper.y+.10*paper.y;
#endif
    vec3 point=vec3(paper,curl);
    point.xz=rotateBy(twist)*point.xz;
    point.yz=rotateBy(pitch)*point.yz;
    float radius=motion.z*(.0052+.0084*depth+.007*smoothstep(.81,1.,depth));
#ifdef PETALS
    radius*=1.11+.18*seed(i+82.);
#endif
    vec2 p=center+rotateBy(yaw)*point.xy*radius;
    shade=.82+.17*cos(twist-.62)+.08*sin(pitch+paper.y*.44);
    // Keep the upper band quiet behind the date.
    float opacity=(.62+.31*depth)*(.71+.29*smoothstep(.25,.55,center.y/frame.y));
    material=vec4(seed(i+61.),seed(i+77.),depth,opacity);
    gl_Position=vec4((p/frame.xy*2.-1.)*vec2(1.,-1.),0.,1.);
}
"""

internal const val LEAF_FRAGMENT = """
uniform vec4 motion;
varying vec2 paper;
varying vec4 material;
varying float shade;

vec3 pigment(float tint){
    vec3 dark, mid, light;
    if(motion.w<.5){
        dark=vec3(.27,.44,.17); mid=vec3(.62,.72,.24); light=vec3(.98,.89,.45);
    }else if(motion.w<1.5){
        dark=vec3(.67,.18,.062); mid=vec3(.94,.43,.105); light=vec3(1.,.75,.22);
    }else{
        dark=vec3(.76,.39,.105); mid=vec3(1.,.72,.24); light=vec3(1.,.91,.56);
    }
    return mix(mix(dark,mid,smoothstep(0.,.55,tint)),light,smoothstep(.55,1.,tint));
}
void main(){
    float y=paper.y;
    float u=(y+.075)/.89;
    float arch=max(0.,1.-u*u);
    float x=paper.x-.096*arch*(material.x*2.-1.);
    float d=abs(x);
    // Lanceolate, rounded and shallow-lobed leaves, each tapering into a fine stem.
    float w;
    if(material.x<.34) w=.31*arch*(1.-.18*u);
    else if(material.x<.68) w=.515*pow(arch,.72)*(1.+.22*u);
    else w=.58*pow(arch,.77)*(.89+.11*cos(14.*u+.7*x)+.05*cos(25.*u));
    float blade=max(d-w,abs(u)-1.);
    float stem=max(abs(x-.085*(y-.8))-.024,abs(y-.953)-.223);
    float edge=min(blade,stem);
    float blur=smoothstep(.78,1.,material.z);
    float aa=clamp(.65*fwidth(edge),.012,.13)+.18*blur;
    float alpha=1.-smoothstep(-aa,aa,edge);
    float rib=1.-smoothstep(.008,.025+aa,d);
    float vein=abs(fract((y+.66*d)*3.25)-.5);
    float veins=(1.-smoothstep(.01,.08,vein))*(1.-smoothstep(.03,.095,aa));
    vec3 c=pigment(material.y)*shade*(.91+.12*smoothstep(-.06,.06,x)+.09*veins);
    c=mix(c,vec3(1.,.92,.59),.28*rib);
    gl_FragColor=vec4(c,alpha*material.w*(1.-.46*blur));
}
"""
