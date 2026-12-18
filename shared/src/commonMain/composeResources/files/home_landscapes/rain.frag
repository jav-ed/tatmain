#define RAIN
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

// Nearest lens center, radius and opacity. Each bead holds, slips, then collects anew.
vec4 bead(vec2 pos,float gridSize,float speed,float seed){
    vec2 uv=pos*gridSize+seed;
    uv.y+=hash(vec2(floor(uv.x),seed));
    vec2 cell=floor(uv);
    float id=hash(cell+seed);
    float cycle=t*speed*(.67+.55*id)+7.*id;
    float path=fract(cycle);
    // Pick a different landing point after the previous bead has faded.
    float landing=hash(cell+floor(cycle)+7.);
    float growth=smoothstep(.0,.28,path)*(1.-smoothstep(.907,1.,path));
    float drop=smoothstep(.56+.20*landing,.98,path);
    float slip=.048*sin(path*11.+69.*id)*drop;
    vec2 center=vec2(.28+.44*landing+slip,.253+.427*drop);
    vec2 d=fract(uv)-center;
    float size=(.059+.128*sq(id))*(.61+.39*growth);
    d.x+=.094*sin(15.*d.y+seed)*d.y;
    d.y*=.896-.24*drop;
    vec2 q=d/size;
    float r=length(q);
    float visibility=growth*smoothstep(.14,.46,id);
    return vec4(q,r,visibility*(1.-smoothstep(.861,1.044,r)));
}
vec3 glass(vec3 c,vec2 p,vec4 lens,float scale){
    if(lens.w<.001)return c;
    vec2 q=lens.xy;
    float h=sqrt(max(.0,1.-dot(q,q)));
    vec2 uv=p-vec2(q.x/ratio,q.y)*scale*(.47+.63*h);
    vec3 inside=pigment(uv);
    float lower=pool(q,vec2(.13,.5),vec2(.61,.32));
    float rim=bell((lens.z-.828)/.119);
    float highlight=pool(q,vec2(-.327,-.533),vec2(.235,.144));
    vec3 light=mix(vec3(.66,.886,.98),vec3(1.,.787,.436),smoothstep(.09,.47,c.r));
    vec3 color=mix(c,inside,.59)*(.78+.46*lower-.48*rim)+light*(.63*highlight+.086*rim+.12*lower);
    return mix(c,color,lens.a);
}
// A heavy drop slowly lets go. Surface tension leaves a thin track and a few tiny beads.
vec3 runoff(vec3 c,vec2 p,vec2 pos,float x,float offset){
    // Independent release times and paths prevent paired drops repeating like clockwork.
    float cycle=t*(.073+.024*offset)+offset;
    float age=fract(cycle);
    float seed=hash(vec2(floor(cycle),offset));
    float onset=.13+.13*seed;
    float run=smoothstep(onset,.95,age);
    // A brief hesitation as the contact line catches on the glass.
    float stick=.26+.38*seed;
    run-=.053*smoothstep(stick,stick+.09,run)*(1.-smoothstep(stick+.09,stick+.26,run));
    float head=mix(.255+.11*seed,1.055,run);
    x+=.118*(seed-.5);
    float tail=head-p.y;
    float lane=x+.0047*sin(22.*p.y+offset*11.+seed*4.)+.0018*sin(56.*p.y);
    float across=(pos.x-lane);
    float speed=sin(run*PI);
    vec2 delta=vec2(across,tail/(1.+speed*.56));
    vec2 q=delta/.0076;
    float r=length(q);
    float alpha=smoothstep(.0,onset,age)*(1.-smoothstep(.88,1.,age));
    float path=smoothstep(0.,.019,tail)*(1.-smoothstep(.037,.21,tail));
    float beadlets=pow(.5+.5*cos(p.y*326.+sin(226.*p.y)),6.);
    float wet=path*bell(across/(.0012+.0016*beadlets));
    c=mix(c,pigment(p+vec2(.01*sign(across),-.008))+.096,wet*.5*alpha);
    return glass(c,p,vec4(q,r,alpha*(1.-smoothstep(.881,1.063,r))),.071);
}
vec3 landscape(vec2 p){
    float breeze=gust(.167,.34);
    float branch=pool(p,vec2(.404,.554),vec2(.25,.041));
    vec3 ink=pigment(p+vec2(.006,.0025)*branch*breeze);
    vec3 c=ink*mix(vec3(.49,.673,.829),vec3(1.04,1.14,1.11),day+.73*low);
    float lamp=pool(p,vec2(.768,.654),vec2(.104,.063));
    c+=vec3(1.,.431,.091)*lamp*(.24+.32*night+.04*sin(t*1.78));
    c+=vec3(.062,.092,.063)*day*smoothstep(.354,.631,p.y);
    vec2 q=p*vec2(ratio,1.);
    float weight=weather==0.?.48:weather==1.?.816:1.;
    float room=.18+.82*smoothstep(.282,.466,p.y);
    vec3 glassColor=glass(c,p,bead(q,61.,.037,7.),.016);
    glassColor=glass(glassColor,p,bead(q,25.,.068,2.),.042);
    glassColor=glass(glassColor,p,bead(q,14.,.083,15.),.075);
    if(weather>.5){
        glassColor=runoff(glassColor,p,q,.122,.16);
        glassColor=runoff(glassColor,p,q,.344,.69);
    }
    return mix(c,glassColor,weight*room);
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
