// Top-left art coordinates. The native host supplies the same day position as the preview slider.
varying vec2 coord;
uniform sampler2D painting, guide;
uniform float t, hour, weather, aspect, home;
const float ratio=863./1823.;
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
    overcast=weather==2.?1.:0.;
    wind=weather==0.?.18:weather==1.?1.:1.19;
    drift=(.013*t+.011*sin(t*.71))*wind;
}
float rainVeil(vec2 p){
    return (.185*rain(p,142.,.56)+.093*rain(p,196.,.43))*smoothstep(.26,.57,p.y);
}

// Look through nested shells of a rotating column. Sample the front at its true cylindrical angle.
float eddy(vec2 p,float turn){
    vec2 v=vec2(cos(turn),sin(turn));
    return cloud(vec2(v.x*2.7+.47*v.y+p.x,v.y*1.6+p.y));
}
vec3 funnel(vec3 background,vec2 p,vec3 shadow,vec3 light){
    float z=(.725-p.y)/.177;
    float h=sat(z);
    // Let the column lean under shear while keeping its track across the ground gradual.
    float track=.443+.021*sin(.29*t)+.009*sin(.47*t+.5);
    float axis=track+.128*h+.041*sin(3.9*h+.47*t)*sin(PI*h)+.013*h*sin(.34*t);
    float radius=.021+.021*h+.077*h*h+.189*pow(h,7.);
    float x=(p.x-axis)/radius;
    float band=cloud(vec2(p.x*7.+t*.21,p.y*39.+.23*t));
    float density=0.;
    vec3 mass=vec3(0.);
    for(int j=0;j<5;j++){
        float k=float(j)/4.;
        float extent=1.38-.71*k;
        float offset=x+(band-.5)*.49+.07*sin(18.*h+.81*t);
        float u=offset/extent;
        if(abs(u)>1.24) continue;
        float angle=asin(clamp(u,-1.,1.));
        float spin=angle-t*(.964+.41*k)+5.6*h+2.6*k;
        float strands=eddy(vec2(.73*k,z*7.-t*.56),spin);
        float fiber=eddy(vec2(.6*k,z*19.-t*1.15),spin*2.+strands);
        float field=.71*strands+.29*fiber;
        float layer=1.-smoothstep(.41,1.21,abs(u)+.45*(.5-field));
        layer*=smoothstep(.28,.65,field+.33*k)*(.48+.22*k);
        float rim=smoothstep(-.38,1.1,u)*(.22+.89*field);
        vec3 col=mix(shadow,light,.055+.174*field+.43*rim);
        mass+=col*layer*(1.-density);
        density+=layer*(1.-density);
    }
    float top=smoothstep(.479,.557,p.y+.043*(band-.5));
    float foot=smoothstep(-.098,.089,z);
    vec3 c=mix(background,background*(1.-density)+mass,top*foot);
    // The inflow spreads into the shelf above and lifts dust at the foot.
    float ring=length(vec2((p.x-axis)*.51,(p.y-.542)*4.7));
    float crown=bell((ring-.137+.057*band)/.092);
    float spiral=cloud(vec2((p.x-axis)*6.-.49*t,ring*23.+band*1.2));
    c=mix(c,mix(shadow,light,.075+.31*spiral),crown*(.32+.51*spiral));
    float dusty=cloud(vec2(p.x*19.+t*.91,p.y*112.+band*2.+t*.4));
    float plume=pool(p,vec2(track,.715+.011*(dusty-.5)),vec2(.058+.088*dusty,.007+.017*band));
    c=mix(c,mix(shadow,light,.14+.39*dusty),sat(plume*(.51+.74*dusty)));
    return c;
}
vec3 landscape(vec2 p){
    vec3 ink=pigment(p);
    // The creek and hills are further away than the grasses. Wind only moves the meadow.
    float depth=smoothstep(.805,.944,p.y+.012*sin(6.4*p.x));
    float grass=noise(vec2(11.*p.x+1.23*t,p.y*57.));
    if(depth>0.){
        float tilt=sin(t*2.35+15.*p.x+.76*(grass-.5));
        ink=pigment(p+depth*vec2(.0038*tilt+.008*gust(p.x,.4),-.0014*tilt));
    }
    float v=luma(ink);
    vec3 shadow=vec3(.039,.071,.112)*(.63+.57*day);
    vec3 light=mix(vec3(1.,.693,.383),vec3(.778,.863,.907),day);
    light=mix(light,vec3(.202,.328,.476),night+.55*blueHour);
    vec3 c=mix(ink,vec3(.924,1.,1.05)*v,.71*day+.24*overcast);
    c=mix(c,v*vec3(.28,.441,.61)+vec3(.012,.029,.068),night+.59*blueHour);
    float clouds=cloud(vec2(p.x*4.-.26*t,p.y*28.+.38*sin(4.*p.x+t*.5)));
    c+=vec3(.082,.104,.138)*(clouds-.37)*smoothstep(.214,.461,p.y)*(1.-smoothstep(.49,.59,p.y));
    if(p.y>.375&&p.y<.793)c=funnel(c,p,shadow,light);
    float curtains=cloud(vec2(p.x*26.+p.y*9.+.47*t,p.y*3.4));
    c=mix(c,light,(.14+.24*overcast)*curtains*bell((p.y-.648)/.065)*smoothstep(.12,.34,abs(p.x-.5)));
    c+=light*.12*(grass-.54)*depth;
    return c+overcast*.54*rainVeil(p);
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
