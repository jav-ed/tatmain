#define DUNES
#define ART_RATIO (863./1823.)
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

// On the slip face the narrow curling lip is lit even as the hollow turns blue.
float summit(float x){
    return .546+.136*(.907-x)+.068*sq(x-.907);
}
vec3 landscape(vec2 p){
    vec3 ink=pigment(p);
    float skyline=.52+.01*sq(p.x-.374);
    float sky=1.-smoothstep(skyline-.011,skyline+.012,p.y);
    if(p.y<.481)return skyOver(p,ink);
    float windward=smoothstep(.17,.79,ink.r-ink.b);
    float edge=smoothstep(.628,.99,ink.r)*smoothstep(.22,.47,ink.r-ink.b);
    float y=luma(ink);
    vec3 sand=mix(ink,vec3(1.08,.79,.51)*sqrt(y),.59*day+.24*(1.-evening)*low);
    vec3 c=lightOn(sand,.89+.18*shade(p));
    float path=bell((p.x-.13-.77*arc)/.21);
    c+=vec3(.142,.116,.061)*path*(windward+.45*edge)*day;
    if(sky>.001)c=mix(c,skyOver(p,ink),sky);
    float windField=gust(p.x,.21);
    float rise=summit(p.x)-p.y;
    float lip=1.-smoothstep(.854,.938,p.x);
    vec2 flow=vec2(p.x*11.+drift*31.,rise*83.-drift*24.);
    float veil=cloud(flow+vec2(0.,2.2*sin(8.*p.x+drift*13.)));
    float streak=noise(flow*vec2(.42,2.4)+2.*veil);
    float plume=bell((rise-.014*windField-.012*veil)/(.007+.011*windField))*lip*smoothstep(.16,.53,p.x);
    float trail=.699+.201*pow(max(0.,.72-p.x),.65)-.072*(.72-p.x);
    plume+=bell((p.y-trail+.017*veil)/.012)*(1.-smoothstep(.56,.74,p.x));
    // Grains skim the crest in short bursts. Keep the dune itself fixed.
    float sandFlow=.59*t+.094*sin(1.71*t);
    float driftLine=rise+.019*(veil-.63);
    float plumeTip=noise(vec2(30.*p.x+sandFlow,driftLine*335.-t*.76));
    float spray=bell((driftLine-.009*windField)/.009)*smoothstep(.24,.683,p.x)*lip;
    plume+=.638*spray*smoothstep(.24,.748,plumeTip);
    float dust=plume*smoothstep(.245,.73,.62*veil+.38*streak)+edge*streak*.32;
    vec3 lit=mix(vec3(1.,.61,.192),vec3(.24,.43,.66),night+.65*blueHour);
    c+=lit*dust*windField*.43;
    c+=lit*.123*bell((p.y-.54+.034*(veil-.5))/.026)*veil;
    if(overcast>.5){
        float n=cloud(vec2(p.x*3.+t*.29,p.y*21.)+veil);
        c=mix(c,lit*.82,(.12+.55*n)*bell((p.y-.59)/.13)*smoothstep(.481,.535,p.y));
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
