#define MOON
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

// Same controls as MoonShape. The lit boundary is an ellipse projected from a sphere.
uniform float moonLit, waxing;
vec3 lunarDisc(vec2 q,float r){
    float z=sqrt(max(0.,1.-r*r));
    float side=2.*waxing-1.;
    float phase=2.*moonLit-1.;
    float incidence=q.x*side*sqrt(max(.0,1.-phase*phase))+z*phase;
    float light=smoothstep(-.023,.024,incidence);
    if(moonLit<=.005)light=0.;
    if(moonLit>=.995)light=1.;
    vec2 s=q/(1.+.61*z);
    float minerals=cloud(s*6.2+vec2(3.14,8.17))*.74+.26*cloud(s*22.2);
    float seas=smoothstep(.462,.67,minerals);
    float ground=.968-.235*seas+.077*noise(s*63.);
    vec3 face=vec3(1.,.942,.799)*ground*(.799+.226*sqrt(max(0.,incidence)));
    vec3 ash=vec3(.059,.103,.172)*ground*(1.17-.38*moonLit);
    return mix(ash,face,light);
}
vec3 landscape(vec2 p){
    vec3 ink=pigment(p);
    vec2 center=vec2(.541,.479);
    vec2 q=(p-center)*vec2(ratio,1.)/.083;
    float r=length(q);
    float haze=bell(r/1.76);
    vec3 c=ink*(.65+.38*moonLit);
    if(p.y<.624){
        float field=1.-smoothstep(.55,.604,p.y);
        vec2 st=p+vec2(sin(hour*PI/12.),cos(hour*PI/12.))*.033;
        float dust=cloud(st*vec2(21.,40.))*bell((p.x-.16-p.y*.82)/.116);
        float lights=stars(st,57.)+.69*stars(st+9.1,129.);
        c+=vec3(.34,.568,.98)*(lights+.127*dust)*field*(.32+.67*smoothstep(.31,.43,p.y));
        c+=vec3(.285,.516,.841)*(.042+.28*moonLit)*haze;
        c+=vec3(.694,.846,.986)*bell((r-1.)/.18)*moonLit*.16;
        if(r<1.028)c=mix(c,lunarDisc(q,r),1.-smoothstep(.987,1.012,r));
        float wisp=cloud(vec2(p.x*4.+drift*5.+.035*t,p.y*43.2+1.7*p.x));
        c=mix(c,vec3(.393,.542,.673),smoothstep(.52,.81,wisp)*bell((p.y-.545)/.04)*(.22+.16*overcast));
    }
    if(p.y>.529){
        float billow=cloud(vec2(6.*p.x+drift*5.,49.*p.y));
        float fog=cloud(vec2(3.9*p.x+drift*3.,21.*p.y+billow));
        float bank=smoothstep(.091,.31,luma(ink))*smoothstep(.608,.668,p.y);
        float edge=cloud(vec2(4.1*p.x+.145*t,38.*p.y+.87*billow));
        float mist=bell((p.y-.697+.052*sin(4.*p.x)+.041*(billow-.5))/.036);
        float front=bell((p.y-.804+.055*p.x+.038*(edge-.5))/.045);
        float layer=mist*smoothstep(.26,.705,edge)+front*smoothstep(.27,.674,billow);
        c=mix(c,vec3(.496,.676,.847),.36*layer*(.39+.61*bank)*(.58+.42*moonLit));
        c+=vec3(.42,.64,.87)*bank*(.19+.28*moonLit)*(fog-.26);
        c+=vec3(.193,.361,.53)*bell((p.y-.72+.086*(fog-.5))/.086)*billow*bank;
    }
    return c;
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
