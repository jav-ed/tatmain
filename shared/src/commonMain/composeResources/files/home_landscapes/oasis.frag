#define OASIS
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

// Horizontal ripples recede into depth. A gust first wrinkles and then breaks the reflection.
vec3 waves(vec2 p,float d){
    float z=log(1.+d*12.);
    vec2 q=vec2(34.*p.x,z*46.);
    // Open water takes a longer swell. Short ripples in the sheltered pools lose energy.
#ifdef COAST
    float clock=t*(.72+.21*wind);
    float strength=.93;
#else
    float clock=t*(.47+.18*wind);
    float strength=.77;
#endif
    float a=noise(q*vec2(.54,.65)+vec2(.72,-.51)*clock);
    float b=noise(q*vec2(.94,.89)+vec2(.53,.87)*clock+1.32*a);
    float phase=q.y*3.84+a*5.2+b*2.7-3.54*clock;
    float slope=.75*sin(phase)+.25*sin(1.38*phase+.61*q.x+2.03*clock);
    float reach=smoothstep(.002,.035,d);
    float chop=(.18+.82*gust(p.x,.39+4.*d))*reach*strength;
    float gleam=smoothstep(.34,.98,.69*(slope+b))*a;
    return vec3(vec2(.019*(a-.5),.0026*slope+.0016*(b-.5))*chop,gleam*strength*reach);
}
// Small moving caustic cells on the stone under shallow water.
float caustic(vec2 p){
    float near=4.,second=4.;
    vec2 cell=floor(p);
    for(int i=-1;i<=1;i++) for(int j=-1;j<=1;j++){
        vec2 delta=vec2(i,j);
        vec2 seed=vec2(hash(cell+delta),hash(cell+delta+6.21));
        vec2 q=delta+.5+.32*sin(6.283*seed+t*vec2(.76,.62))-fract(p);
        float d=dot(q,q);
        second=min(second,max(near,d)); near=min(near,d);
    }
    return bell((sqrt(second)-sqrt(near))/.069);
}

// The ribs are quadratic arcs in the original 863 x 1823 painting. The root
// is clamped, flex increases along the rib, and the trailing leaflets lag.
void frond(inout vec3 field,vec2 pos,vec2 root,vec2 tip,vec2 bow,float radius,float seed,float windNow){
    vec2 span=tip-root;
    vec2 local=pos-root;
    float u=sat(dot(local,span)/dot(span,span));
    vec2 tangent=span+4.*(1.-2.*u)*bow;
    vec2 delta=local-u*span-4.*u*(1.-u)*bow;
    u=sat(u+dot(delta,tangent)/dot(tangent,tangent));
    delta=local-u*span-4.*u*(1.-u)*bow;
    float w=1.-smoothstep(.29,1.,length(delta)/radius);
    vec2 normal=normalize(vec2(-span.y,span.x));
    float side=dot(normal,delta)/radius;
    float phase=t*(1.87+.19*sin(seed))-.83*u-abs(side)*.49+seed;
    float ripple=.63*sin(phase)+.27*sin(phase*1.72+seed);
    // Air pushes in one direction. The arched ribs convert some of that load into lift.
    float travel=u*u*(1.55-.55*u);
    float scale=clamp(length(span)/205.,.39,1.22);
    float push=windNow*(.83+.18*cos(seed))+.13*wind*ripple;
    vec2 lift=vec2(1.,.04)-normal*normal.x*.35+vec2(.0,.36*sign(span.x));
    vec2 flow=scale*travel*(lift*(7.4*push)+normal*(1.97*ripple+.62*side)*wind);
    field+=vec3(flow,1.)*w;
}
vec2 palms(vec2 p){
    vec2 pos=p*vec2(863.,1823.);
    if(pos.x>480.||pos.y<619.||pos.y>1239.)return vec2(0.);
    vec3 field=vec3(0.);
    if(pos.y<1068.){
        vec2 a=vec2(137.,866.);
        float g=gust(p.x,.27)-.27*wind;
        frond(field,pos,a,vec2(48.,699.),vec2(26.,-34.),38.,1.,g);
        frond(field,pos,a,vec2(173.,678.),vec2(-7.,-23.),31.,2.8,g);
        frond(field,pos,a,vec2(269.,691.),vec2(-18.,-38.),41.,3.7,g);
        frond(field,pos,a,vec2(327.,738.),vec2(-2.,-50.),43.,5.3,g);
        frond(field,pos,a,vec2(370.,806.),vec2(17.,-49.),39.,.23,g);
        frond(field,pos,a,vec2(385.,914.),vec2(34.,-48.),47.,2.1,g);
        frond(field,pos,a,vec2(16.,753.),vec2(-3.,-43.),36.,4.7,g);
        frond(field,pos,a,vec2(-28.,809.),vec2(-2.,-41.),35.,3.2,g);
        frond(field,pos,a,vec2(-12.,929.),vec2(-32.,-44.),42.,1.4,g);
        frond(field,pos,a,vec2(23.,1026.),vec2(-40.,-17.),35.,1.9,g);
    }
    if(pos.y>824.&&pos.y<1141.){
        vec2 b=vec2(248.,1015.);
        float g=gust(p.x,.48)-.27*wind;
        frond(field,pos,b,vec2(231.,873.),vec2(21.,-9.),32.,.37,g);
        frond(field,pos,b,vec2(353.,909.),vec2(-7.,-29.),32.,2.11,g);
        frond(field,pos,b,vec2(426.,974.),vec2(16.,-41.),33.,.88,g);
        frond(field,pos,b,vec2(422.,1058.),vec2(23.,-48.),32.,4.64,g);
        frond(field,pos,b,vec2(158.,952.),vec2(-2.,-18.),25.,1.13,g);
        frond(field,pos,b,vec2(148.,1082.),vec2(-22.,-30.),29.,5.24,g);
    }
    if(pos.y>1012.){
        vec2 c=vec2(319.,1123.);
        float g=gust(p.x,.62)-.27*wind;
        frond(field,pos,c,vec2(351.,1054.),vec2(-8.,-10.),22.,1.1,g);
        frond(field,pos,c,vec2(409.,1097.),vec2(1.,-23.),26.,2.8,g);
        frond(field,pos,c,vec2(415.,1152.),vec2(7.,-21.),25.,4.4,g);
        frond(field,pos,c,vec2(392.,1183.),vec2(15.,-15.),25.,.3,g);
        frond(field,pos,c,vec2(240.,1139.),vec2(-8.,-17.),26.,5.6,g);
    }
    // Normalize overlaps. No rotation of the crown or displacement of adjacent rock.
    return field.xy/max(1.,field.z)/vec2(863.,1823.);
}

vec3 landscape(vec2 p){
    vec3 original=pigment(p);
    if(p.y<.356)return skyOver(p,original)+overcast*rainVeil(p);
    vec2 uv=p+palms(p);
    vec3 moved=pigment(uv);
    // Only the foreground foliage moves at cliff height. Amber sandstone is stationary.
    float leaf=smoothstep(.002,.083,max(moved.g-moved.r,original.g-original.r));
    float keep=smoothstep(.532,.574,p.y)*(1.-leaf);
    vec3 ink=mix(moved,original,keep);
    float fan=length(uv-p)*114.;
    float crown=1.-smoothstep(.45,.526,p.x);
    float sky=1.-smoothstep(.546,.579,p.y);
    float key=smoothstep(.021,.162,ink.b-ink.r)*smoothstep(.108,.32,ink.g);
    key=max(key,smoothstep(.413,.618,ink.b)*smoothstep(.42,.736,ink.g));
    sky*=mix(1.,key,crown*smoothstep(.356,.377,p.y));
    float sunPath=bell((p.x-sun.x)/.29);
    vec3 c=lightOn(ink,.887+.14*shade(p)+.094*sunPath);
    c+=vec3(.11,.104,.032)*leaf*fan*(day+.52*low);
    if(sky>.001)c=mix(c,skyOver(p,ink),sky);
    float water=marks(p).g;
    if(water>.001){
        float d=max(.0,p.y-.666);
        vec3 wave=waves(p,d);
        // Reduce the high frequency refraction on an otherwise sheltered pool.
        float reeds=smoothstep(.815,.94,p.x)*smoothstep(.79,.894,p.y);
        vec3 poolInk=pigment(p+wave.xy*vec2(.42,.36)*(1.-reeds));
        water*=1.-reeds;
        float shallow=smoothstep(.745,.824,p.y)*smoothstep(.01,.13,poolInk.g-poolInk.r);
        vec3 surface=lightOn(poolInk,.927+.093*sunPath);
        float light=caustic(vec2(p.x*14.,p.y*55.)+wave.yx*7.);
        surface+=vec3(.145,.259,.188)*light*shallow*(.53+.47*shade(p))*(.16+.84*day+.44*low)*(1.-.7*overcast);
        float sheen=bell((p.x-sun.x+wave.y*16.)/(.063+d*.32));
        surface+=edgeColor()*wave.z*(.027+.34*sheen);
        surface+=overcast*.24*rings(p)*vec3(.73,.97,.92);
        c=mix(c,surface,water);
    }
    return c+overcast*rainVeil(p)*vec3(.76,.87,.96);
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
