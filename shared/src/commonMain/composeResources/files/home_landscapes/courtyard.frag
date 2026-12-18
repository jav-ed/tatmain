#define COURTYARD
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

// The courtyard tree grows from the right. Fruit loads the inner branches while
// the shoots at the skyline follow the breeze. Axes are in the original painting.
void bough(inout vec3 field,vec2 pos,vec2 joint,vec2 endPoint,float radius,float phase,float force){
    vec2 span=endPoint-joint;
    vec2 q=pos-joint;
    float u=sat(dot(q,span)/dot(span,span));
    vec2 d=q-span*u;
    float weight=1.-smoothstep(.06,1.,dot(d,d)/(radius*radius));
    if(weight*u<=0.)return;
    float lag=phase-.74*u;
    float load=force+.104*wind*sin(2.06*t+lag)+.047*wind*sin(3.21*t+lag*1.41);
    float turn=.032*load;
    vec2 motion=turn*vec2(q.y,-q.x)+vec2(-1.6,.38)*load;
    field+=weight*vec3(motion*u,1.);
}
vec2 citrus(vec2 p){
    vec2 size=vec2(863.,1823.);
    vec2 pos=p*size;
    if(pos.x<465.||pos.y<705.||pos.y>1240.)return p;
    float force=gust(p.x,.17)-.29*wind;
    vec3 field=vec3(0.);
    if(pos.y<1030.){
        bough(field,pos,vec2(752,922),vec2(628,855),46.,1.4,force);
        bough(field,pos,vec2(789,960),vec2(739,824),44.,4.7,force);
        bough(field,pos,vec2(817,914),vec2(811,793),45.,.4,force);
        bough(field,pos,vec2(853,910),vec2(864,775),41.,3.8,force);
        bough(field,pos,vec2(683,964),vec2(570,913),46.,2.8,force);
    }
    if(pos.y>880.){
        bough(field,pos,vec2(688,1002),vec2(564,992),44.,.91,force);
        bough(field,pos,vec2(646,1016),vec2(527,1042),46.,3.7,force);
        bough(field,pos,vec2(720,1047),vec2(575,1078),53.,5.4,force*.74);
        bough(field,pos,vec2(738,1092),vec2(625,1155),40.,2.,force*.82);
        bough(field,pos,vec2(809,1104),vec2(691,1182),39.,.46,force*.61);
        bough(field,pos,vec2(811,1048),vec2(809,948),59.,3.1,force*.58);
    }
    return p-field.xy/max(1.,field.z)/size;
}

// The longer the chain, the slower its response. Use an underdamped swing driven by the passing gust.
float swing(float x,float lengthScale){
    float s=t+1.6*x;
    float angle=.085*gust(x,.56*lengthScale)-.057*gust(x,1.51*lengthScale);
    return angle+.027*wind*sin(3.21*s/sqrt(lengthScale)+.68*sin(.86*s))*(.21+gust(x,.73));
}
float lantern(inout vec3 ink,vec2 p,vec2 anchor,float len,float radius){
    float angle=swing(anchor.x,len/.038);
    float dx=-sin(angle)*len/ratio;
    vec2 d=(p-anchor)*vec2(ratio,1.);
    if(abs(d.x)>radius*1.98||d.y<-.001||d.y>len+radius*2.39) return dx;
    // Rigid pendulum in painting space. Sample the wall either side to fill only the exposed sliver.
    vec2 source=anchor+mat2(cos(angle),-sin(angle),sin(angle),cos(angle))*d/vec2(ratio,1.);
    float oldShape=marks(p).b;
    float shape=marks(source).b;
    float spread=radius*1.24/ratio;
    vec3 wall=mix(pigment(vec2(anchor.x-spread,p.y)),pigment(vec2(anchor.x+spread,p.y)),sat(.5+.5*d.x/radius));
    ink=mix(mix(ink,wall,oldShape),pigment(source),shape);
    return dx;
}
float bloom(vec2 p,vec2 lamp,float radius){
    vec2 d=(p-lamp)*vec2(ratio,1.)/radius;
    return bell(length(d))+.27*bell(length(.42*d))+.26*bell(d.y*12.)*bell(d.x*.51);
}
float glimmer(vec2 p,float x,float dx){
    float w=.017+.13*(p.y-.735);
    return bell((p.x-x-dx)/w);
}
// Retain the pattern between the wet speculars while the lamps are out.
vec3 floorStone(vec2 p,vec3 ink,float patio){
    if(patio<.001) return ink;
    float warm=smoothstep(.086,.39,ink.r-ink.b);
    float glare=smoothstep(.427,.89,luma(ink))*smoothstep(.09,.3,ink.r-ink.b);
    float pitch=.014+.052*(p.y-.743);
    vec3 sides=.5*(pigment(p+vec2(pitch,.0))+pigment(p-vec2(pitch,.0)));
    float matte=min(.42,luma(sides))+.19*(luma(ink)-.36);
    vec3 stone=mix(vec3(.961,.937,.892),vec3(.526,.893,.981),.55)*matte;
    return mix(ink,stone,patio*max(.77*warm,glare));
}
vec3 tiledCourt(vec2 p,vec3 ink,float tree){
    float y=luma(ink);
    float amber=smoothstep(.15,.55,ink.r-ink.b);
    float tile=smoothstep(.568,.758,p.y);
    float wall=smoothstep(.488,.568,p.y);
    float patio=smoothstep(.744,.751,p.y-.112*max(0.,.31-p.x));
    float warm=amber*(1.-tree);
    vec3 stone=floorStone(p,ink,patio);
    // Brass retains its body color when the flame is out. Wet tiles reflect the open sky.
    vec3 plaster=mix(stone,vec3(luma(stone))*vec3(1.13,1.044,.866),.85*warm*(1.-patio));
    float hot=smoothstep(.61,.91,y)*(1.-tree)*wall*(1.-patio);
    plaster=mix(plaster,vec3(.33,.31,.234),hot);
    vec3 unlit=plaster*vec3(.82,.93,1.06);
    unlit=mix(unlit,vec3(.408,.346,.225),hot*warm*.81);
    float sunX=cos(PI*arc);
    float q=p.x+.27*sunX+drift*.15+.014*gust(p.x,.36);
    float shadows=cloud(vec2(q*16.+.059*sin(1.47*t+p.y*8.),p.y*41.));
    float light=smoothstep(.37,.602,shadows);
    float flecks=noise(vec2(53.*q,122.*p.y)+1.4*shadows);
    light=mix(light,smoothstep(.28,.65,.43*shadows+.57*flecks),.49);
    // The portico shelters the back wall. A patch of sunlight moves across the paving.
    float boundary=.689+.207*sq(sunX)+.29*sunX*(p.x-.5);
    float entry=smoothstep(boundary-.012,boundary+.032,p.y)*patio;
    float arch=abs(p.x-.51-.52*sunX);
    float floorSun=entry*(1.-.73*smoothstep(.22,.297,arch-.2*(p.y-.77)));
    float sideSun=smoothstep(.13,.96,-sunX)*(1.-smoothstep(.187,.335,p.x));
    float wallSun=smoothstep(.012,.065,.63+.12*sunX*(p.x-.52)-p.y);
    float beam=max(floorSun,max(wallSun,sideSun))*(.85+.11*light);
    float leafShadow=smoothstep(.58,.894,p.x+.21*sunX-.32*(p.y-.57))*(1.-tree);
    beam*=1.-leafShadow*(.86-.75*light);
    beam*=1.-overcast*.87;
    vec3 mint=vec3(.019,.065,.072);
    vec3 noon=unlit*(vec3(.82,.953,1.067)+beam*vec3(.573,.418,.214))+.048;
    noon+=mint*tile*(1.-amber)+patio*vec3(.106,.133,.16)*floorSun;
    noon*=mix(vec3(.92,1.015,1.058),vec3(1.122,1.,.877),evening);
    noon+=beam*vec3(.092,.066,.029)*smoothstep(.72,.901,p.y)*(1.-overcast);
    // A soft broken reflection of the bright opening crosses the tiles with the sun.
    float path=bell((p.x-.477+.286*sunX-.28*(p.y-.74))/.137);
    float facets=smoothstep(.12,.58,luma(stone));
    noon+=vec3(.359,.355,.281)*path*facets*floorSun*(1.-.86*overcast);
    noon+=tree*(.42*light+.21)*ink*vec3(.876,1.25,.566);
    vec3 blue=unlit*vec3(.44,.597,.88)+vec3(.021,.055,.118);
    float sunsetOn=1.-smoothstep(.062,.502,altitude);
    vec3 dusk=mix(stone,ink,sunsetOn);
    vec3 late=mix(dusk*vec3(.756,.93,1.12),dusk,evening);
    late+=beam*vec3(.31,.123,.036)*(.29+.78*y);
    vec3 dark=ink*vec3(.176,.322,.52)+vec3(.006,.026,.067);
    vec3 c=day*noon+night*dark+blueHour*blue+low*late;
    c=mix(c,vec3(.77,.94,1.09)*luma(c),.41*overcast);
    // Only the lanterns and their reflected pools stay warm after dark.
    float windows=pool(p,vec2(.278,.494),vec2(.039,.012));
    float lit=1.-smoothstep(-.053,.29,altitude);
    float warmth=smoothstep(.056,.364,ink.r-ink.b)*smoothstep(.21,.72,ink.r);
    float lightMask=max(windows*1.47,wall*warmth*(1.-tree*.89));
    return mix(c,ink,lit*sat(lightMask))+.26*lit*windows*vec3(1.,.452,.06);
}
// A loose leaf rolls around its stem as it follows the recirculation under the arches.
vec3 passingLeaf(vec3 c,vec2 p,float seed){
    float cycle=floor((t+seed)/16.);
    float driftX=hash(vec2(cycle,seed))-.5;
    float age=fract((t+seed)/16.);
    float a=age*(3.04+.56*driftX);
    if(a>=1.||weather==0.)return c;
    float x=.745-(.345+.21*driftX)*a+.052*sin(9.*a+seed+driftX);
    float y=.572+.251*a-.018*sin(12.*a);
    vec2 d=(p-vec2(x,y))*vec2(ratio,1.);
    float turn=sin(a*16.)*.96+.35;
    d=mat2(cos(turn),sin(turn),-sin(turn),cos(turn))*d;
    float side=cos(21.*a+seed);
    d.y+=.0013*sq(d.x/.005);
    float dist=length(d/vec2(.006,.00065+.002*abs(side)));
    float alpha=(1.-smoothstep(.7,1.26,dist))*smoothstep(0.,.06,a)*(1.-smoothstep(.92,1.,a));
    vec3 color=mix(vec3(.154,.169,.054),vec3(.793,.557,.14),.5+.5*side);
    return mix(c,color*(1.-.61*night),alpha);
}
vec3 landscape(vec2 p){
    vec3 ink=pigment(p);
    if(p.y<.392) return heavens(p,ink)+overcast*rainVeil(p);
    vec2 uv=citrus(p);
    vec3 moved=pigment(uv);
    float green=smoothstep(-.024,.048,moved.g-moved.b);
    float fruit=smoothstep(.064,.36,moved.r-moved.g);
    float tree=marks(uv).g;
    float crown=max(tree,smoothstep(.587,.704,p.x)*smoothstep(.413,.455,p.y)*(1.-smoothstep(.517,.567,p.y)));
    float leaves=crown*max(green,fruit)*(1.-smoothstep(.3,.49,moved.b));
    // Include both sides of the silhouette so the previous edge cannot linger.
    float outline=max(marks(p).g,tree);
    ink=mix(ink,moved,max(outline,crown));
    float sky=marks(p).r;
    if(p.x>.606&&p.y>.398){
        float openSky=smoothstep(.277,.418,moved.b);
        float extent=smoothstep(.617,.674,p.x)*smoothstep(.407,.429,p.y)*(1.-smoothstep(.493,.526,p.y));
        sky=mix(sky,openSky,extent);
        sky*=1.-leaves;
    }
    float a=lantern(ink,p,vec2(.0719,.545),.050,.0119);
    float b=lantern(ink,p,vec2(.186,.582),.042,.0085);
    float d=lantern(ink,p,vec2(.263,.614),.028,.0056);
    float e=lantern(ink,p,vec2(.415,.610),.037,.0087);
    float f=lantern(ink,p,vec2(.622,.607),.031,.009);
    vec3 c=tiledCourt(p,ink,leaves);
    if(sky>.001)c=mix(c,heavens(p,ink),sky);
    float lamps=bloom(p,vec2(.072+a,.595),.024)+.76*bloom(p,vec2(.186+b,.624),.016);
    lamps+=.58*bloom(p,vec2(.263+d,.642),.013)+bloom(p,vec2(.415+e,.647),.022);
    lamps+=bloom(p,vec2(.622+f,.638),.022)+.43*bloom(p,vec2(.846,.649),.014);

    float on=1.-smoothstep(.02,.426,altitude);
    // Independent small variations keep the five lights from pulsing in unison.
    float flicker=.88+.012*sin(3.91*t+17.*p.x)+.013*sin(5.7*t-8.*p.x);
    float polish=0.;
    if(p.y>.748){
        float r=rings(p)*overcast*smoothstep(.762,.82,p.y);
        float paths=glimmer(p,.414,e)+glimmer(p,.625,f)+glimmer(p,.156,a)+glimmer(p,.274,b)*.72;
        float scatter=noise(vec2(47.*p.x,268.*p.y)+vec2(.42*t,-1.16*t));
        polish=smoothstep(.748,.779,p.y)*paths*(.082+.51*scatter+.49*r);
        c+=r*vec3(.18,.24,.31);
    }
    c+=on*flicker*vec3(1.,.491,.097)*(.386*lamps+.49*polish);
    c+=overcast*rainVeil(p)*vec3(.863,.93,1.)*(.54+2.1*lamps+polish);
    return passingLeaf(c,p,3.8);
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
