#version 300 es
precision highp int;
precision highp float;
precision highp sampler3D;
precision highp sampler2DShadow;
in vec3 localPos,world,surface,shadowCoord;
in vec4 alloy;
out vec4 pixel;
uniform vec4 view,sky,wave;
uniform vec2 state;
uniform vec3 angles;
uniform int pass,lit;
uniform vec4 lights[8],wells[8];
uniform int wellCount;
uniform sampler2D spaceMap,planet;
uniform sampler2DShadow depthMap;
uniform sampler3D grain;
const vec3 sun=vec3(-.727,-.437,.527);
const vec3 eye=vec3(0,0,1);
float hash(vec2 p) {return fract(52.982*fract(dot(p,vec2(.06711056,.00583715))));}
vec2 skyUV(vec2 p) {return (p+vec2(40,35)-sky.xy)/vec2(view.x+80.,670.);}
vec3 background(vec2 p) {
    float t=view.y;
    // Deflect only the sky, including its stars and planet. Never tint the surface.
    vec2 samplePoint=p;
    for(int i=0;i<wellCount;i++) {
        vec4 well=wells[i];
        vec2 d=p-view.zw-well.xy;
        vec2 size=vec2(view.x,600.);
        if(well.w<.5) d-=round(d/size)*size;
        float r=length(d)/well.z;
        if(r<2.35) {
            float bend=(1.-smoothstep(.76,2.35,r))/max(.48,r*r);
            samplePoint-=d*bend*1.35;
        }
    }
    p=samplePoint;
    if(wave.w>.0) {
        vec2 d=p-wave.xy;
        float dist=length(d);
        float offset=(dist-wave.z)/32.;
        p-=d*(13.*wave.w*exp(-offset*offset)/max(1.,dist));
    }
    vec3 rgb=texture(spaceMap,skyUV(p)).rgb;
    float region=sky.z;
    vec2 c=vec2(view.x*(mod(region,2.)<.5?.82:.15),mod(region,3.)<.5?457.:139.);
    float a=.21-.122*sin(t*.067);
    vec2 uv=mat2(cos(a),sin(a),-sin(a),cos(a))*(p-c+sky.xy)/sky.w;
    vec4 body=texture(planet,uv*.5+.5);
    float alpha=region==5.?.44:.75;
    rgb=rgb*(1.-body.a*alpha)+body.rgb*alpha;
    if(region==2.) {
        float d=length(uv*vec2(1,4.76));
        if(d>1.02 && d<1.6 && (uv.y>0. || length(uv)>1.))
            rgb+=vec3(.11,.095,.15)*(.62+.38*sin(d*448.));
    }
    if(region==1. || region>=4.) {
        float angle=atan(uv.y,uv.x)-t*(region==4.?.42:.087);
        rgb+=vec3(.53,.24,.1)*exp(-17.*abs(length(uv)-(region==4.?.5:.78)))*pow(.5+.5*cos(angle*4.),12.);
    }
    for(int i=0;i<2;i++) {
        vec2 cell=(p+vec2(t*3.,0.)-sky.xy)*(i==0?.015:.009);
        vec2 k=floor(cell);
        float seed=hash(k);
        float d=length(fract(cell)-.15-.7*vec2(seed,hash(k+5.)));
        rgb+=vec3(.58,.8,1.)*(.44+.38*sin(t*(1.+seed)+seed*62.))*(1.-smoothstep(.002,.021,d));
    }
    return rgb*.82;
}
float noise3(vec3 p) {return texture(grain,p).r;}
float visibility() {
    vec3 s=shadowCoord-vec3(0,0,.005);
    vec2 h=vec2(.00067,.001);
    return .25*(texture(depthMap,s+vec3(h,0))+texture(depthMap,s-vec3(h,0))+
                texture(depthMap,s+vec3(h.x,-h.y,0))+texture(depthMap,s-vec3(h.x,-h.y,0)));
}
mat2 spin(float a) {return mat2(cos(a),sin(a),-sin(a),cos(a));}
// Intersect the six square and eight triangular cuts in the gem's local frame.
vec3 crystal(vec3 n,vec3 env,float rim) {
    vec3 ray=refract(-eye,n,.417);
    ray.xy=spin(-angles.z)*ray.xy;
    ray.zx=spin(-angles.y)*ray.zx;
    ray.yz=spin(-angles.x)*ray.yz;
    vec3 p=localPos*.994;
    vec3 glint=vec3(0);
    for(int bounce=0;bounce<3;bounce++) {
        float nearest=100.;
        vec3 face=vec3(0);
        for(int i=0;i<14;i++) {
            vec3 plane=i<6?vec3(i/2==0,i/2==1,i/2==2)*(i%2==0?1.:-1.):
                .65*(vec3(i&1,(i>>1)&1,(i>>2)&1)*2.-1.);
            float d=(.84-dot(p,plane))/max(.0001,dot(ray,plane));
            if(d>0. && d<nearest) {nearest=d;face=plane;}
        }
        p=(p+ray*nearest)*.999;
        ray=reflect(ray,normalize(face));
        glint+=pow(abs(sin(ray*5.7+p*2.+vec3(.5,.8,1.1))),vec3(16.))*.19;
    }
    vec2 uv=skyUV(world.xy+ray.xy*189.);
    vec3 transmitted=texture(spaceMap,uv).rgb;
    transmitted.r=texture(spaceMap,uv+.032*n.xy).r;
    transmitted.b=texture(spaceMap,uv-.032*n.xy).b;
    return transmitted*.92+env*.78+glint+vec3(.032,.2,.34)+rim*.51;
}
vec4 glow(vec2 p) {
    float r=length(p);
    if(r>1.) discard;
    if(state.x<=-6.) {
        bool plasma=state.x==-8.;
        float d=plasma?r:length(vec2(p.x-clamp(p.x,-.54,.0),p.y));
        vec3 hue=state.x==-6.?vec3(.04,.64,1.):vec3(1.,.32,.024);
        float edge=plasma?.23:.045;
        float core=1.-smoothstep(edge*.52,edge*1.25,d);
        return vec4(mix(hue,vec3(1.),core),max(core,.84*exp(-d*(plasma?3.:9.))));
    }
    vec3 hue=state.x==-3.?vec3(.7,.19,1.):state.x==-2. || state.x==-5.?vec3(.1,.84,1.):vec3(1.,.23,.035);
    float v=.58*exp(-5.*r*r);
    if(state.x==-1.) v+=.42*exp(-39.*abs(p.y))*(1.-r);
    if(state.x==-2.) {
        float a=atan(p.y,p.x);
        float sweep=.53+.035*sin(view.y*5.);
        float arc=1.-smoothstep(.005,.042,abs(r-sweep));
        float lines=smoothstep(.04,.21,sin(6.*a+view.y*2.8));
        float field=1.-smoothstep(.02,.095,abs(r-.67));
        v+=state.y*(.78*arc*lines+.68*field*smoothstep(-.22,.84,p.x*2.)+.16*exp(-13.*abs(r-.62)));
    }
    return vec4(hue+max(0.,v-.68),min(.82,v));
}
void main() {
    if(pass==0) {pixel=vec4(0);return;}
    if(pass==1) {
        vec2 p=vec2((localPos.x+1.)*view.x*.5,(1.-localPos.y)*300.);
        pixel=vec4(background(p),1);
        return;
    }
    if(pass==3 && state.x<0.) {pixel=glow(localPos.xy);return;}
    if(pass==3) {
        float t=1.-state.y;
        vec2 p=localPos.xy;
        if(dot(p,p)>1.) discard;
        float depth=sqrt(max(0.,1.-dot(p,p))),opacity=0.;
        vec3 col=vec3(0);
        // Integrate an expanding turbulent gas sphere from the front.
        for(int i=0;i<8;i++) {
            vec3 q=vec3(p,depth*(.875-.25*float(i)));
            vec3 uv=q*.077+vec3(.07,t*.05,t*.08);
            float f=noise3(uv)*.68+noise3(uv*2.83)*.32;
            float density=smoothstep(.24,.76,f)*(1.-smoothstep(.38,1.,length(q)))*depth*.56;
            float heat=smoothstep(.14,.79,f+.4-t*.94);
            vec3 fire=mix(vec3(.94,.15,.025),vec3(1.,.88,.4),heat);
            if(state.x==3.) fire=vec3(.2,.8,1.);
            col+=(1.-opacity)*density*mix(vec3(.16,.18,.27),fire,heat);
            opacity+=(1.-opacity)*density;
        }
        pixel=vec4(col/max(.001,opacity),opacity*state.y);
        return;
    }
    if(state.x==-10.) {pixel=vec4(0.,0.,0.,1.);return;}
    if(state.x<0.) {
        pixel=vec4(vec3(.015,.028,.058)+alloy.rgb*.095*abs(surface.z),1.);
        return;
    }
    vec3 n=normalize(surface);
    if(n.z<0.) n=-n;
    vec3 base=alloy.rgb;
    bool rock=alloy.w>1.5;
    bool diamond=rock && state.x>2.5;
    float gloss=rock?.14:.78;
    if(rock && !diamond) {
        vec3 uv=localPos*.107;
        vec3 field=texture(grain,uv).rgb*.58+texture(grain,uv*3.4).rgb*.29+texture(grain,uv*10.4).rgb*.13;
        n=normalize(n+(field-.5)*1.13);
        float fleck=smoothstep(.36,.66,field.x);
        base*=mix(vec3(.22,.23,.27),vec3(.88,.81,.72),fleck);
        if(state.x==1.) base*=vec3(.31,.91,1.56);
        if(state.x==2.) {base*=vec3(1.65,1.1,.29);gloss=.66;}
    }
    float vis=visibility();
    float rim=pow(1.-clamp(n.z,0.,1.),3.);
    vec3 r=reflect(-eye,n);
    vec3 env=texture(spaceMap,.5+.46*r.xy).rgb;
    float key=max(0.,dot(n,sun))*vis;
    vec3 color=base*(vec3(.19,.235,.36)+vec3(1.23,1.1,.97)*key);
    color+=gloss*(env*.82+vec3(.96,.85,.77)*vis*pow(max(0.,dot(sun,r)),24.)*1.9);
    color+=vec3(.23,.71,1.)*(.14+gloss*.43)*pow(max(0.,dot(n,vec3(.87,.41,.27))),5.);
    color+=rim*vec3(.23,.58,.94)*.66;
    if(diamond) color=crystal(n,env,rim)+key*.27;
    if(!rock) {
        float brushed=noise3(localPos*.48);
        color*=.68+.21*brushed;
        color+=vec3(.61,.8,1.)*pow(max(0.,dot(r,normalize(vec3(.74,-.45,.7)))),28.);
    }
    for(int i=0;i<8;i++) {
        if(i>=lit) break;
        vec4 lamp=lights[i];
        vec3 d=vec3(lamp.xy,105.)-world;
        float fall=max(0.,1.-length(d.xy)/lamp.z);
        vec3 l=normalize(d);
        vec3 tint=lamp.w>0.?vec3(1.,.41,.09):vec3(.12,.68,1.);
        color+=tint*abs(lamp.w)*fall*fall*(.22+max(0.,dot(n,l))+gloss*pow(max(0.,dot(r,l)),9.));
    }
    if(alloy.w==1.) color=base*(1.18+.18*sin(view.y*6.));
    if(state.x==7. && alloy.w==0.) color*=.82;
    pixel=vec4(color+state.y*vec3(.61,.46,.32),1.);
}
