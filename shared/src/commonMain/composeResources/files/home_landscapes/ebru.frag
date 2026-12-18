#define EBRU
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

// Inspired by combed marbling. Nested vortices transport the bands, and very thin veins catch light.
vec2 curlAt(vec2 p,vec2 center,float size,float turns){
    vec2 v=p-center;
    float a=turns*exp(-dot(v,v)/(size*size));
    return center+mat2(cos(a),sin(a),-sin(a),cos(a))*v;
}
vec3 landscape(vec2 p){
    float flow=.072*t;
    vec2 q=(p-.5)*vec2(ratio,1.);
    q.y+=.018*sin(q.x*12.+flow);
    q=curlAt(q,vec2(.151,.037+.017*sin(flow)),.137,2.77+.23*cos(flow));
    q=curlAt(q,vec2(-.142,.193),.185,-3.36+.32*sin(flow*.76));
    q=curlAt(q,vec2(.048,.282),.136,2.75+.29*sin(flow+.7));
    q=curlAt(q,vec2(-.207,-.028),.099,2.6+.54*cos(flow*.82));
    q.y+=.028*sin(19.*q.x+flow*.71)+.011*sin(q.x*36.+1.16);
    float marble=cloud(q*vec2(12.,18.)+flow*.37);
    float vein=q.y+.36*q.x+.023*(marble-.5);
    float bands=.5+.5*cos(vein*91.+2.*sin(vein*19.)+1.23);
    float footprint=fwidth(vein);
    float fine=.5+.5*cos(vein*443.)*(1.-smoothstep(1.7,4.2,443.*footprint));
    float broad=.5+.5*cos(vein*28.+1.7);
    vec3 ground=mix(vec3(.009,.051,.082),vec3(.026,.144,.159),day+.46*low);
    vec3 pigment=mix(vec3(.022,.174,.198),vec3(.044,.593,.526),bands*.67+fine*.15+.18*marble);
    vec3 jade=mix(pigment,vec3(.781,.861,.742),smoothstep(.48,.98,broad)*(.21+.73*bands));
    vec3 ink=mix(ground,jade,smoothstep(.18,.79,bands+.14*marble)*(.41+.59*broad));
    float gilded=abs(fract(vein*7.+.21)-.5);
    float width=clamp(footprint*7.,.002,.089);
    float gold=1.-smoothstep(.003,.011+width,gilded);
    gold+=.57*(1.-smoothstep(.0,.004+.58*width,abs(gilded-.039)));
    // Gold travels with the combed pigment. Reduce contrast below a pixel.
    gold*=.022/(.022+.59*width);
    float fleck=noise(q*vec2(241.,275.));
    float particles=smoothstep(.32,.92,fleck);
    gold+=.68*smoothstep(.91,.995,fleck)*bell(gilded/.098)*(1.-smoothstep(.015,.048,width));
    vec3 foil=mix(vec3(.585,.319,.117),vec3(1.,.857,.509),.51+.33*cos(flow*2.+7.*p.x+12.*p.y)+.16*particles);
    vec3 c=mix(ink,foil,sat(gold));
    float edge=.315+.131*cos(p.x*3.1-1.42);
    float show=smoothstep(edge-.086,edge+.155,p.y)*(1.-smoothstep(.715,.999,p.y));
    return mix(ground,c,show*(.72+.28*(day+low)));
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
