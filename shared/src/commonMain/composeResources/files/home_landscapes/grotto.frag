#define GROTTO
#define ART_RATIO (862./1824.)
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

// Horizontal ripples recede into depth. A gust first wrinkles and then breaks the reflection.
vec3 waves(vec2 p,float d){
    float z=log(1.+d*12.);
    vec2 q=vec2(34.*p.x,z*46.);
    float a=noise(q*vec2(.54,.65)+vec2(.81,-.59)*t);
    float b=noise(q+vec2(.64,1.08)*t+2.6*a);
    float slope=sin(q.y*4.6+a*8.+b*4.-3.73*t);
    float chop=(.18+.82*gust(p.x,.39+4.*d))*smoothstep(.0,.023,d);
    return vec3(vec2(.019*(a-.5),.003*slope+.002*(b-.5))*chop,smoothstep(.37,.99,.67*(slope+b))*a);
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

vec3 landscape(vec2 p){
    vec3 ink=pigment(p);
    float d=max(.0,p.y-.699);
    float water=smoothstep(.689,.708,p.y)*smoothstep(.043,.203,ink.b-ink.r);
    vec3 wave=vec3(0.);
    if(water>.0){
        wave=waves(p,d);
        ink=mix(ink,pigment(p+wave.xy*.81),water);
    }
    float light=day+.67*low+.21*blueHour+.117*night;
    float opening=smoothstep(.67,.92,luma(ink))*smoothstep(.615,.784,p.x);
    vec3 c=ink*(vec3(.69,.86,.992)+light*vec3(.32,.147,.053))*(.37+.63*light);
    if(p.y<.313)return c;
    // The entrance and submerged limestone feed different reflections.
    vec2 origin=vec2(.805,.445);
    vec2 delta=(p-origin)*vec2(ratio,1.);
    float a=atan(delta.y,-delta.x);
    float ray=cloud(vec2(a*22.+drift*4.,1.24));
    float cone=bell((a-.688-.098*(arc-.5))/.214)*smoothstep(.42,.52,p.y)*(1.-smoothstep(.595,.725,p.y));
    float shaft=cone*(.07+.24*ray)*light*(1.-.49*overcast);
    vec3 white=mix(vec3(.67,.896,1.),vec3(1.,.823,.53),evening*low);
    c+=white*(shaft+.16*opening*light);
    c+=white*2.7*shaft*stars(p+vec2(.0028*t,-.0046*t),34.);
    float stone=pool(p,vec2(.179,.602),vec2(.181,.068))*smoothstep(.04,.202,ink.g-ink.r);
    if(water+stone>.01){
        float cells=caustic(vec2(12.,38.)*p+wave.yx*28.+vec2(.084*t,.162*t));
        float shelf=smoothstep(.11,.431,ink.g)*smoothstep(.043,.151,d);
        c+=vec3(.185,.447,.42)*cells*(shelf*water+stone)*(.29+.71*light);
        c+=vec3(.246,.658,.79)*water*wave.z*(.11+.39*bell((p.x-.274)/.206));
        if(overcast>.5)c+=vec3(.12,.29,.32)*rings(p)*water;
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
