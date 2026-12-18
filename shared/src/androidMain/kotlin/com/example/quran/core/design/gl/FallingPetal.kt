package com.example.quran.core.design.gl

// The rounded, sometimes notched upper lip catches light. The pinched base is more saturated.
internal const val PETAL_FRAGMENT = """
uniform vec4 motion;
varying vec2 paper;
varying vec4 material;
varying float shade;

vec3 petalColour(float value){
    vec3 base, rim;
    if(motion.w<.5){
        base=vec3(.94,.39,.56); rim=vec3(1.,.92,.91);
    }else if(motion.w<1.5){
        base=vec3(.94,.72,.43); rim=vec3(1.,1.,.96);
    }else{
        base=vec3(.56,.055,.17); rim=vec3(1.,.48,.63);
    }
    return mix(base,rim,value);
}
void main(){
    float kind=material.x;
    float y=paper.y;
    float x=paper.x+.14*(kind-.5)*y*y;
    float notch=smoothstep(.35,.8,kind)*.15*exp(-60.*x*x);
    float v=y-notch+.044*sin(x*6.+material.y*5.);
    float w=(.48+.15*kind)*(1.-.39*v);
    vec2 q=vec2(x/w,v/.91);
    float edge=length(q)-1.;
    float blur=smoothstep(.75,1.,material.z);
    float aa=clamp(.65*fwidth(edge),.015,.15)+.25*blur;
    float alpha=1.-smoothstep(-aa,aa,edge);

    float lip=smoothstep(-.35,-.02,edge);
    float fold=exp(-19.*(x-.13*y)*(x-.13*y));
    float tint=clamp(.27+.36*material.y-.25*v+.20*lip-.13*fold,.025,1.);
    float light=.92+.24*(shade-.7)+.09*q.x;
    vec3 pigment=petalColour(tint)*light+vec3(.05,.037,.026)*lip;
    gl_FragColor=vec4(pigment,alpha*material.w*(.97-.15*lip)*(1.-.46*blur));
}
"""
