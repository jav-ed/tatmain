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
    #ifdef COURTYARD
    p.x+=.71;
    p.y+=.023*sin(3.9*p.x);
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
    bg+=.22*(brush-pigment(p+vec2(.0006,.0023)))*smoothstep(.23,.44,p.y);
    vec2 d=(p-sun)*vec2(ratio,1.);
    #ifdef COURTYARD
    d.x+=.053;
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

// Model each culm in portrait-height units. Stiffness is highest near the rooted end.
// The seed head follows the tangent. The root and seed positions share the same wind.
vec3 reeds(vec3 under,vec2 p){
    if(p.x<.56||p.y<.721||p.y>.932) return under;
    float px=abs(dyPixel.y);
    vec3 base=vec3(.066,.099,.063)*(.53+.47*day);
    vec3 gold=day*vec3(.784,.732,.364)+low*vec3(1.,.624,.215)
             +night*vec3(.21,.30,.367)+blueHour*vec3(.53,.524,.456);
    vec2 pos=p*vec2(ratio,1.);
    for(int i=0;i<9;i++){
        float k=float(i);
        float seed=hash(vec2(k,64.));
        float r=.813+.184*hash(vec2(k,81.));
        float h=.059+.061*seed;
        vec2 root=vec2(r*ratio,.919-.035*(r-.76));
        float a=(root.y-pos.y)/h;
        if(a<0.||a>1.12) continue;
        float lengthAbove=min(1.,a);
        float force=gust(r,seed*.21);
        float rebound=.0013*sin(t*(2.5+.62*seed)+11.*r+seed*3.)*wind;
        float bend=-.017-.025*hash(vec2(k,8.))-.009*force+rebound;
        float lean=.056*(r-.86)+.052*(hash(vec2(k,22.))-.48);
        float axis=root.x+lengthAbove*lean+bend*sq(lengthAbove);
        float taper=mix(.00086,.00026,lengthAbove);
        float distanceToStem=abs(pos.x-axis);
        float stem=(1.-smoothstep(max(0.,taper-.53*px),taper+.52*px,distanceToStem))*(1.-smoothstep(.97,1.,a));
        vec2 head=root+vec2(lean+bend,-h);
        vec2 along=normalize(vec2(lean+2.*bend,-h));
        vec2 delta=pos-head;
        float v=dot(delta,along);
        float u=dot(delta,vec2(-along.y,along.x));
        float plume=(1.-smoothstep(.0,.012,abs(v-.001)));
        float barb=.54+.46*sin(v*1807.+abs(u)*1612.+seed*21.);
        float ear=plume*(1.-smoothstep(.0,.0024+.5*px,abs(u)))*(.57+.43*barb);
        float gleam=(.14+.68*seed+.13*sin(6.*force+seed))*(1.-.53*overcast);
        vec3 straw=mix(base,gold,gleam);
        float fade=smoothstep(.04,.33,a);
        under=mix(under,mix(base,straw,.31),.72*stem*fade);
        under=mix(under,straw,ear);
    }
    return under;
}

vec3 rockLight(vec3 ink,vec2 p){
    float v=luma(ink);
    float forest=smoothstep(.467,.64,p.y)*(1.-smoothstep(.17,.48,v));
    float warm=smoothstep(.02,.197,ink.r-ink.b);
    vec3 snow=mix(ink,vec3(v),.56)*vec3(.93,1.116,1.24);
    // Preserve facet detail without turning every warm stroke into permanently glowing snow.
    float rock=1.-smoothstep(.525,.603,p.y);
    float facing=mix(.22,1.,smoothstep(.16,.86,arc))*rock;
    snow+=vec3(.088,.133,.119)*warm*(.35+.65*facing);
    snow*=1.-.145*rock*warm*(1.-facing);
    snow+=vec3(.036,.077,.015)*forest;
    float shadow=cloud(vec2(p.x*3.1+drift*4.,p.y*9.+.8*p.x));
    float angle=sin(p.x*13.+arc*4.8);
    float pass=smoothstep(.34,.74,shadow+.09*angle);
    vec3 noon=snow*(.84+.37*pass)+vec3(.043,.079,.102);
    noon*=mix(vec3(.886,1.032,1.058),vec3(1.112,1.,.878),evening);
    // Light strikes snow first and works down the slopes.
    float level=.476+.216*max(0.,altitude)+.038*(p.x-.5)*cos(arc*PI);
    float lit=1.-smoothstep(level-.052,level+.054,p.y+.029*(shadow-.5));
    vec3 sideLight=mix(vec3(1.,.693,.431),vec3(1.,.439,.238),evening);
    vec3 gold=mix(ink*.89,snow*.86,.88-.69*evening)+.11*sideLight*lit*(.35+pass);
    float east=smoothstep(.34,.72,p.x)*(1.-evening);
    gold+=sideLight*lit*rock*(.148*east+.089*warm*facing)*(.45+.55*pass);
    gold+=vec3(.045,.018,.056);
    vec3 blue=snow*vec3(.524,.617,.87)+vec3(.019,.046,.138);
    vec3 moonlight=vec3(.012,.036,.082)+v*vec3(.276,.461,.667);
    vec3 outColor=noon*day+gold*low+blue*blueHour+moonlight*night;
    vec3 wet=vec3(.023,.055,.091)+vec3(.68,.86,.984)*v*(.34+.59*day+.46*low+.31*blueHour);
    return mix(outColor,wet,.73*overcast);
}
vec3 valley(vec2 p,vec3 ink){
    float mask=marks(p).r;
    vec3 c=rockLight(ink,p);
    float mistA=cloud(vec2(p.x*4.7+drift*6.,p.y*53.+.3*sin(t*.37)));
    float mistB=cloud(vec2(p.x*6.2+drift*9.,p.y*97.+mistA));
    float front=.533+.057*sin(2.8*p.x)+.025*(mistA-.5);
    float fog=bell((p.y-front)/.02)*smoothstep(.19,.8,mistA);
    fog+=bell((p.y-.618+.022*(mistB-.5))/.013)*mistB;
    float distant=smoothstep(.11,.34,luma(ink));
    vec3 mistColor=mix(vec3(.798,.831,.958),edgeColor(),.41)*(.99-.63*night-.27*blueHour);
    float haze=.27+.24*overcast+.26*low*(1.-evening);
    c=mix(c,mistColor,haze*fog*(.18+.82*distant));
    // Dappled shafts appear only in the humid valley.
    float x=(p.x-sun.x)/(p.y-sun.y+.225);
    float slit=cloud(vec2(x*3.3+drift*3.,.5));
    float shaft=smoothstep(.46,.79,slit)*bell(x/1.26)*smoothstep(.48,.62,p.y);
    c+=vec3(.98,.606,.274)*shaft*(.15*low+.072*day)*(1.-overcast);
    if(mask>.001) c=mix(c,heavens(p,ink),mask);
    float afterglow=pool(p,vec2(sun.x,.516),vec2(.132,.066));
    c+=vec3(1.,.512,.197)*afterglow*low*.19*(1.-.88*overcast);
    return c;
}
vec3 water(vec2 p){
    float depth=max(0.,p.y-.635);
    float w=gust(p.x,.43+depth*4.6);
    float z=log(1.+depth*11.);
    vec2 q=vec2(36.*p.x,z*46.);
    // Two wave trains pass through one another. Attenuate fine light near the far shore.
    float a=noise(q*vec2(.45,.59)+vec2(.65,-.42)*t);
    float b=noise(q*vec2(.86,.74)+vec2(.41,.64)*t+1.14*a);
    float fineness=smoothstep(.003,.051,depth);
    float phase=q.y*3.52+4.4*a+1.76*b-2.67*t;
    float ripple=.71*sin(phase)+.29*sin(1.43*phase+2.34*t+q.x*.47);
    float slope=ripple*.34+.71*(b-.5)+.46*(a-.5);
    float chop=(.18+.64*w)*smoothstep(0.,.03,depth);
    vec2 offset=vec2(.014*(a-.5),.003*slope)*chop;
    vec2 samplePoint=p+offset;
    vec3 lake=pigment(samplePoint);
    // Suppress the painted sunset streak using the diffuse lake on either side.
    // Always retain a fraction of each stroke for texture at the forest and water boundary.
    float painted=smoothstep(.021,.24,lake.r-lake.b);
    float fixedPath=bell((p.x-.729)/(.058+.245*depth));
    float remove=max(painted,fixedPath*smoothstep(.32,.68,luma(lake)));
    vec3 diffuse=mix(pigment(vec2(.574+offset.x,samplePoint.y)),
                     pigment(vec2(.887+offset.x,samplePoint.y)),smoothstep(.53,.915,p.x));
    float value=luma(lake);
    float shade=mix(value,min(.49,luma(diffuse))+.14*(value-.51),.83*fixedPath);
    lake=mix(lake,vec3(.676,.847,1.04)*shade,remove);
    vec2 across=vec2(p.x+offset.x*2.,.635-.76*depth+offset.y*2.);
    vec3 reflection=rockLight(pigment(across),across);
    vec3 c=rockLight(lake,p);
    c=mix(c,reflection*vec3(.54,.74,.92),.27*smoothstep(0.,.053,depth));
    c=mix(c,edgeColor()*(.56+.21*slope),(.25+.21*day)*smoothstep(.017,.218,depth));
    c+=day*vec3(.006,.069,.075);
    float x=(p.x-sun.x)+slope*(.049+.45*depth)*(.49+w);
    float trail=bell(x/(.029+.28*depth));
    float glint=smoothstep(.32,.85,.67*ripple+.67*b);
    float broken=smoothstep(.18,.69,noise(q*vec2(.46,2.4)+vec2(.39*t,.74*t)));
    float shine=trail*(.103+(.31+.48*broken)*glint+.25*smoothstep(.56,.94,a)*glint);
    shine+=.19*bell(x/.216)*glint*w;
    // Snow peaks occlude the light before the sun comes into view.
    // Average the skyline across the disk so the reflection fades behind a peak.
    float visible=textureGrad(guide,vec2(sun.x,1.-sun.y),vec2(.064,0.),vec2(0.,.03)).r;
    float direct=smoothstep(.018,.134,abs(altitude))*(.29+.71*visible);
    shine*=direct*(.13+.87*fineness)*(1.-smoothstep(.136,.293,depth));
    vec3 light=day*vec3(.89,.99,1.)+low*vec3(1.,.538,.179)+night*vec3(.46,.704,.95)+blueHour*vec3(.59,.418,.52);
    c+=light*shine*(.72-.55*overcast)*sq(1.-blueHour);
    c+=low*(.41+.59*direct)*vec3(.228,.072,.013)*bell(x/.128)*(1.-smoothstep(.06,.246,depth))*(1.-overcast);
    if(overcast>.5)c+=vec3(.16,.244,.326)*rings(p)*smoothstep(.04,.12,depth);
    return c;
}
vec3 landscape(vec2 p){
    vec3 ink=pigment(p);
    if(p.y<.633){
        if(p.y<.386) return heavens(p,ink)+overcast*rainVeil(p);
        return valley(p,ink)+overcast*rainVeil(p);
    }
    // A branch is held at its trunk. Grasses bend from the root, with the highest seed heads moving first.
    float left=(1.-smoothstep(.19,.33,p.x))*smoothstep(.734,.782,p.y);
    float right=smoothstep(.696,.935,p.x)*smoothstep(.748,.847,p.y);
    float stems=right*(1.-smoothstep(.795,.942,p.y));
    float reach=left*smoothstep(.0,.238,p.x)*(1.-smoothstep(.842,.905,p.y));
    float s=gust(p.x,0.)-.31*wind;
    float flutter=sin(t*3.3+p.x*39.+p.y*18.)*wind;
    float fan=sin(9.3*p.y+34.*p.x+sin(t*1.7))*.0016*wind;
    vec2 bend=vec2(.014*s+.0018*flutter+fan,-.003*s)*stems;
    bend+=vec2(.001*flutter,.0054*s+.00058*flutter)*reach;
    vec2 uv=p+bend;
    vec3 leaf=pigment(uv);
    // Gold in the lake should ripple with the water even where it shines through the grasses.
    float behind=smoothstep(.066,.142,leaf.b)*smoothstep(-.044,.012,leaf.b-leaf.r);
    behind=max(behind,smoothstep(.21,.325,leaf.g));
    float shore=max(smoothstep(.731,.779,p.y)*(1.-smoothstep(.229,.346,p.x)),
                    smoothstep(.765,.797,p.y)*smoothstep(.694,.846,p.x));
    float lake=marks(uv).g;
    lake=mix(lake,behind,shore);
    float rock=smoothstep(.848,.914,p.y);
    lake*=1.-rock;
    vec3 c=mix(rockLight(leaf,uv)*.84,leaf*vec3(.95,1.08,.96),.54*(1.-night));
    if(lake>.001) c=mix(c,water(p),lake);
    c+=vec3(.182,.088,.017)*smoothstep(.097,.35,leaf.r-leaf.b)*stems*(.5+s)*(1.-night);
    return reeds(c,p)+overcast*rainVeil(p)*vec3(.76,.87,.96);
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
