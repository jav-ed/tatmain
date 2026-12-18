#define OLIVE
#define ART_RATIO (862./1825.)
// Top-left art coordinates. The native host supplies the same day position as the preview slider.
varying vec2 coord;
uniform sampler2D painting, guide;
uniform float t, hour, weather, aspect, home;
const float ratio=ART_RATIO;
const float PI=3.14159265;
float day,night,low,evening,wind,overcast,altitude,arc,blueHour,drift;
vec2 sun;
// Compute the footprint before the skyline and leaf branches diverge on the GPU.
vec2 dxPixel,dyPixel;
vec3 pigment(vec2 p){return textureGrad(painting,vec2(p.x,1.-p.y),dxPixel,dyPixel).rgb;}
float sq(float x){return x*x;}
float bell(float x){return exp(-x*x);}
float pool(vec2 p,vec2 center,vec2 radius){
    vec2 d=(p-center)/radius;
    return exp(-dot(d,d));
}
float hash(vec2 p){
    vec3 a=fract(p.xyx*vec3(.1031,.1030,.0973));
    a+=dot(a,a.yzx+33.33);
    return fract((a.x+a.y)*a.z);
}
float noise(vec2 p){
    vec2 i=floor(p),f=fract(p);
    f=f*f*(3.-2.*f);
    return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+1.),f.x),f.y);
}
float cloud(vec2 p){
    mat2 m=mat2(1.71,-1.23,1.23,1.71);
    float v=.52*noise(p);
    p=m*p+13.; v+=.26*noise(p);
    p=m*p+17.; v+=.14*noise(p);
    return v+.08*noise(m*p);
}
float stars(vec2 p,float scale){
    vec2 st=p*vec2(ratio,1.)*scale;
    vec2 cell=floor(st);
    float seed=hash(cell);
    vec2 delta=fract(st)-.22-.56*vec2(hash(cell+.41),hash(cell+6.21));
    float size=.028+.061*pow(seed,40.);
    return smoothstep(.91,1.,seed)*bell(length(delta)/size)*(.74+.21*cos(t*1.1+120.*seed));
}
float rain(vec2 p,float scale,float speed){
    vec2 grid=vec2((p.x+.32*p.y)*scale,(p.y-t*speed)*scale*.052);
    float id=hash(floor(grid));
    vec2 d=fract(grid)-vec2(.16+.68*id,.5);
    return smoothstep(.82,.99,id)*bell(d.x/.116)*bell(d.y/.27);
}
float rings(vec2 p){
    vec2 grid=p*vec2(12.,56.);
    float seed=hash(floor(grid));
    float life=fract(t*.89+seed*14.);
    vec2 local=fract(grid)-.5-.24*vec2(seed-.5,hash(floor(grid)+1.)-.5);
    float r=length(local);
    return bell((r-.306*life)/.043)*sin(life*PI)*(1.-life)*step(.48,seed);
}
float luma(vec3 c){return dot(c,vec3(.26,.64,.1));}
float sat(float v){return clamp(v,0.,1.);}
vec3 marks(vec2 p){return textureGrad(guide,vec2(p.x,1.-p.y),dxPixel,dyPixel).rgb;}
// One softly rising gust travels right to left. The two frequencies let it die away between waves.
float gust(float x,float delay){
    float s=t-delay+1.6*x;
    float envelope=.5+.5*sin(.87*s+.9*sin(.38*s));
    return wind*(.14+.68*sq(envelope)+.12*sin(2.07*s)+.06*sin(3.21*s+.47));
}
void climate(){
    altitude=cos((hour-12.)*PI/12.);
    arc=clamp((hour-6.)/12.,0.,1.);
    day=smoothstep(.03,.61,altitude);
    night=1.-smoothstep(-.49,-.13,altitude);
    blueHour=(1.-night)*(1.-smoothstep(-.16,-.005,altitude));
    low=max(0.,1.-day-night-blueHour);
    evening=smoothstep(8.,16.,hour);
    // Keep both bodies below the date. The moon continues uninterrupted across midnight.
    float lunar=fract((hour+6.)/24.)*2.;
    float k=mix(arc,lunar,1.-smoothstep(-.233,-.06,altitude));
    sun=vec2(.335+.413*k,.535-.12*abs(altitude));
#ifdef OLIVE
    sun=vec2(.107+.415*k,.607-.206*abs(altitude));
#endif
#ifdef OASIS
    sun=vec2(.392+.437*k,.564-.158*abs(altitude));
#endif
#ifdef COAST
    sun=vec2(.384+.361*k,.583-.163*abs(altitude));
#endif
    overcast=weather==2.?1.:0.;
    wind=weather==0.?.18:weather==1.?1.:1.19;
    drift=(.013*t+.011*sin(t*.71))*wind;
}
float rainVeil(vec2 p){
    return (.185*rain(p,142.,.56)+.093*rain(p,196.,.43))*smoothstep(.26,.57,p.y);
}

// The sky and its reflection share a light source, but clouds move at different heights.
vec3 highColor(){
    vec3 sunrise=mix(vec3(.048,.186,.315),vec3(.098,.136,.312),evening);
    return day*mix(vec3(.021,.284,.425),vec3(.046,.203,.487),evening)+low*sunrise+blueHour*vec3(.021,.071,.209)+night*vec3(.003,.018,.062);
}
vec3 edgeColor(){
    return day*mix(vec3(.753,.957,.961),vec3(1.,.839,.677),evening)+low*mix(vec3(1.,.817,.55),vec3(1.,.551,.302),evening)
        +blueHour*vec3(.86,.43,.423)+night*vec3(.119,.238,.354);
}
float vapour(vec2 p){
    #ifdef COAST
    p.x+=.71;
    p.y+=.023*sin(3.9*p.x);
#endif
    #ifdef OLIVE
    p.x-=.51;
#endif
#ifdef OASIS
    p.x+=.29;
#endif
    vec2 uv=vec2(p.x*3.1+drift*2.7,p.y*16.+.61*sin(3.8*p.x+drift));
    float base=cloud(uv);
    float billows=cloud(uv*1.52+base*2.+vec2(.9*drift,.15*sin(t*.27)));
    return .57*base+.43*billows;
}
vec3 heavens(vec2 p,vec3 brush){
    float h=smoothstep(.106,.557,p.y);
    vec3 bg=mix(highColor(),edgeColor(),pow(h,1.95+blueHour*2.5));
    vec3 blush=mix(vec3(.87,.341,.216),vec3(.98,.362,.28),evening);
    bg+=low*blush*bell((p.y-.458)/.064)*.20;
    // Keep a little of the brushwork in the cirrus, without retaining its old sun.
    #if !defined(OLIVE) && !defined(OASIS)
    bg+=.19*(brush-pigment(p+vec2(.0006,.0023)))*smoothstep(.23,.44,p.y);
    #endif
    vec2 d=(p-sun)*vec2(ratio,1.);
    #ifdef COAST
    d.x-=.044;
    #endif
    float r=length(d);
    float moon=1.-smoothstep(-.18,-.045,altitude);
    float body=smoothstep(-.014,.078,altitude)+smoothstep(.18,.37,-altitude);
    vec3 fire=mix(vec3(1.,.642,.28),vec3(.296,.562,.934),moon);
    float haze=bell(r/.112)*(1.-blueHour);
    bg+=fire*(.11*day+.39*low+.13*night)*haze;
    if(night+blueHour>.0){
        vec2 st=p+vec2(.012*sin(hour*PI/12.),.02*cos(hour*PI/12.));
        float galaxy=cloud(p*vec2(12.,18.)+2.)*bell((p.x-.17-p.y*.94)/.19);
        bg+=night*vec3(.049,.063,.12)*galaxy;
        bg+=(night+.32*blueHour)*(stars(st,49.)+.46*stars(st,91.))*vec3(.86,.91,1.)*(.44+.55*smoothstep(.29,.384,p.y));
    }
    float disc=1.-smoothstep(.0145,.0157,r);
    vec3 face=mix(vec3(1.,1.,.967),vec3(.822,.884,.939)*(.92+.17*cloud(d*160.)),moon);
    bg+=fire*body*(.17*bell(r/.039)+.19*bell(r/.018));
    bg=min(bg,vec3(.997,.895,.729)+moon*.21);
    
    float n=vapour(p);
    float edge=vapour(p+vec2(.002,-.006));
    float bank=smoothstep(.433,.681,n+.081*overcast)*smoothstep(.181,.427,p.y);
    float silver=smoothstep(-.01,.115,n-edge);
    vec3 cloudTop=day*vec3(.99,.994,1.)+low*vec3(1.,.722,.51)+night*vec3(.22,.37,.52)+blueHour*vec3(.75,.49,.608);
    vec3 shade=mix(highColor(),edgeColor(),.24+.32*h);
    vec3 cloudColor=mix(shade,cloudTop,.13+.38*silver+.23*haze);
    bg=mix(bg,cloudColor,bank*(.58+.21*day));
    float thin=cloud(vec2(p.x*5.+drift*2.,p.y*41.+p.x*3.)+n*2.);
    bg=mix(bg,cloudTop,.32*smoothstep(.47,.78,thin)*smoothstep(.286,.462,p.y));
    bg=mix(bg,face,disc*body*(1.-bank*.67));
    vec3 wet=mix(vec3(.027,.058,.116),vec3(.48,.616,.68),day+.68*low+.43*blueHour);
    return mix(bg,wet*(.39+.72*n+.27*thin+.29*h),overcast*.86);
}

// Display-space pigments. The reflected and directly lit sides share the same solar hour.
vec3 lightOn(vec3 ink,float exposure){
    float y=luma(ink);
    vec3 noon=mix(ink,vec3(y),.17)*mix(vec3(.86,1.02,1.12),vec3(1.02,1.01,.92),evening);
    noon+=vec3(.043,.079,.095);
    vec3 dusk=ink*mix(vec3(.87,1.01,1.15),vec3(1.04,.996,.966),evening);
    vec3 blue=ink*vec3(.38,.51,.73)+vec3(.018,.047,.128);
    vec3 moonlight=vec3(.009,.028,.071)+y*vec3(.27,.463,.705)+.052*ink;
    vec3 outColor=(day*noon+low*dusk)*exposure+blueHour*blue+night*moonlight;
    return mix(outColor,vec3(.757,.898,1.05)*luma(outColor),.49*overcast);
}
float shade(vec2 p){
    return smoothstep(.26,.71,cloud(vec2(p.x*3.1+drift*4.,p.y*9.+.8*p.x)));
}
vec3 skyOver(vec2 p,vec3 ink){
    vec3 c=heavens(p,ink);
    float glow=bell((p.y-.56)/.094);
#ifdef OASIS
    c=mix(c,c*vec3(.37,1.16,.93)+vec3(.0,.12,.087),.73*(1.-smoothstep(.242,.481,p.y))*(1.-night));
    c+=low*glow*vec3(.02,.06,.021);
#endif
#ifdef OLIVE
    c=mix(c,c*vec3(.89,1.08,.94)+vec3(.061,.108,.096),.78*(day+low));
    c+=low*glow*vec3(.024,.123,.066);
#endif
#ifdef DUNES
    c=mix(c,c*vec3(.14,1.11,1.03),.83*(1.-smoothstep(.19,.434,p.y)));
#endif
#ifdef COAST
    float disk=bell(length((p-sun)*vec2(ratio,1.)-vec2(.044,0.))/.041);
    c=mix(c*vec3(.82,.934,1.15)+low*vec3(.082,.036,.16),c,disk);
#endif
    return c;
}

// Branch joints are in the painting's native pixel coordinates, before the portrait crop.
const vec2 artSize=vec2(862.,1825.);

// Each shoot turns around its woody joint. The load builds toward the tip.
// Blend overlapping foliage instead of adding the displacements at crossings.
void shoot(inout vec4 acc, vec2 pos, vec2 joint, vec2 endPoint, float width, float phase, float force){
    vec2 span=endPoint-joint;
    vec2 q=pos-joint;
    float along=dot(q,span)/dot(span,span);
    vec2 d=q-span*clamp(along,0.,1.);
    float weight=1.-smoothstep(.085,1.,dot(d,d)/(width*width));
    if(weight<=0.||along<=0.)return;
    float u=sat(along);
    float flex=u*(1.55-.55*u);
    float sway=force+.095*wind*sin(2.41*t+phase-.65*u);
    // Shoots that point into the breeze lift. Upright ones bend downwind.
    float turn=sign(span.y)*(.031*sway+.005*wind*sin(3.13*t+phase-.83*u));
    vec2 tangent=vec2(-q.y,q.x);
    vec2 travel=turn*tangent+vec2(-1.65,-.25)*sway;
    float roll=sin(phase+2.67*t+1.4*sway-u);
    acc+=weight*vec4(flex*travel,flex*roll,1.);
}

vec3 crown(vec2 pos){
    vec4 acc=vec4(0.);
    float force=gust(pos.x/artSize.x,.24)-.31*wind;
    if(pos.y>900. && pos.x<540.){
        shoot(acc,pos,vec2(348,1064),vec2(124,1030),61.,1.4,force);
        shoot(acc,pos,vec2(275,1062),vec2(177,990),51.,3.1,force);
        shoot(acc,pos,vec2(338,1057),vec2(165,1104),45.,4.7,force);
        shoot(acc,pos,vec2(345,1056),vec2(242,1130),40.,2.2,force);
        shoot(acc,pos,vec2(487,1106),vec2(353,1190),50.,.6,force);
    }
    if(pos.y<1030. && pos.x<700.){
        shoot(acc,pos,vec2(437,966),vec2(242,929),53.,.4,force);
        shoot(acc,pos,vec2(409,952),vec2(292,852),55.,2.9,force);
        shoot(acc,pos,vec2(419,934),vec2(365,812),50.,3.6,force);
        shoot(acc,pos,vec2(412,961),vec2(414,783),52.,1.7,force);
        shoot(acc,pos,vec2(434,946),vec2(461,802),40.,2.8,force);
        shoot(acc,pos,vec2(468,955),vec2(526,785),65.,4.9,force);
        shoot(acc,pos,vec2(495,951),vec2(592,843),53.,.8,force);
    }
    if(pos.x>540. && pos.y<1040.){
        shoot(acc,pos,vec2(761,822),vec2(615,774),50.,2.1,force);
        shoot(acc,pos,vec2(779,881),vec2(671,727),52.,3.4,force);
        shoot(acc,pos,vec2(754,874),vec2(748,702),53.,5.3,force);
        shoot(acc,pos,vec2(777,857),vec2(819,688),58.,3.9,force);
        shoot(acc,pos,vec2(785,935),vec2(867,767),62.,1.1,force);
        shoot(acc,pos,vec2(738,921),vec2(635,858),48.,.35,force);
    }
    return acc.xyz/max(1.,acc.w);
}

vec3 landscape(vec2 p){
    vec3 plate=pigment(p);
    if(p.y<.353)return skyOver(p,plate)+overcast*rainVeil(p);
    vec2 pos=p*artSize;
    vec3 leaf=vec3(0.);
    if(pos.y<1250.)leaf=crown(pos);
    vec2 uv=p-leaf.xy/artSize;

    // The dry meadow leans with the same gust. Keep its movement off rocks and roots.
    float grass=smoothstep(.745,.841,p.y)*(1.-smoothstep(.903,.986,p.y));
    if(grass>0.){
        float strip=smoothstep(.768,.826,p.y-.093*smoothstep(.34,.67,p.x));
        float flowers=smoothstep(.79,.875,p.y)*smoothstep(.72,.9,p.x);
        float sweep=gust(p.x,.44+1.45*(1.-p.y))-.27*wind;
        float bend=3.7*sweep+.62*wind*sin(27.*p.x+19.*p.y+2.34*t);
        uv-=grass*max(strip,flowers)*vec2(-bend,.33*bend)/artSize;
    }
    vec3 ink=pigment(uv);
    float v=luma(ink);
    float alpha=smoothstep(.331,.561,ink.b)*smoothstep(-.046,.043,ink.b-ink.g+.053);
    alpha=max(alpha,smoothstep(.569,.719,ink.b)*smoothstep(.633,.79,v));
    float sky=mix(1.,alpha,smoothstep(.353,.367,p.y))*(1.-smoothstep(.611,.625,p.y));
    sky*=1.-smoothstep(.13,.281,ink.g-ink.b);
    float light=shade(p);
    vec3 c=lightOn(ink,.846+.26*light);
    // A leaf catches the light as it turns. Keep highlights attached to the painted leaf.
    float silver=smoothstep(.17,.5,v)*(1.-sky)*(1.-.6*overcast);
    c+=vec3(.084,.098,.079)*silver*(.32+.56*wind*leaf.z)*(day+low)*smoothstep(.05,.17,ink.g-ink.b)*(1.-smoothstep(.53,.61,p.y));
    float gold=smoothstep(.07,.31,ink.r-ink.b);
    c+=vec3(.128,.078,.026)*gold*(.18+light)*grass*(day+low);
    if(sky>.001)c=mix(c,skyOver(p,plate),sky);
    return c+overcast*rainVeil(p);
}

vec3 landscape(vec2 p);
void main(){
    climate();
    vec2 crop=min(vec2(1.),vec2(aspect/ratio,ratio/aspect));
    vec2 p=(coord-.5)*crop+.5;
    dxPixel=dFdx(p);dyPixel=-dFdy(p);
    vec3 c=clamp(landscape(p),0.,1.);
    // Keep the first glance calm behind the two small lines of text.
    float veil=max(1.-smoothstep(.345,.399,coord.y),smoothstep(.738,.835,coord.y));
    float luma=dot(c,vec3(.24,.68,.08));
    float ceiling=.312+.066*(1.-exp(-max(0.,luma-.312)*12.));
    c*=mix(1.,min(1.,ceiling/max(.001,luma)),home*veil);
    c*=1.-home*.24*smoothstep(.745,.858,coord.y);
    c+=(hash(gl_FragCoord.xy)-.5)/255.;
    gl_FragColor=vec4(c,1.);
}
