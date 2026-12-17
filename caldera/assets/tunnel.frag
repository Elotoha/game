#version 300 es
precision highp float;
precision highp int;
in vec3 local,point,norm,albedo;
flat in int kind;
uniform vec3 eye;
uniform vec4 occluder;
uniform float time,travel;
uniform float cue;
uniform vec4 pose;
out vec4 color;

float hash(vec2 p) {
    vec3 u=fract(vec3(p.xyx)*vec3(.1031,.1030,.0973));
    u+=dot(u,u.yzx+33.33);
    return fract((u.x+u.y)*u.z);
}
// Volumetric mottling, fixed to the rock as it spins.
float stoneNoise(vec3 p) {
    vec3 i=floor(p),u=fract(p);
    u=u*u*(3.-2.*u);
    vec2 k=i.xy+vec2(37.,17.)*i.z;
    vec2 b=k+vec2(37.,17.);
    float a=mix(mix(hash(k),hash(k+vec2(1,0)),u.x),
                mix(hash(k+vec2(0,1)),hash(k+1.),u.x),u.y);
    float c=mix(mix(hash(b),hash(b+vec2(1,0)),u.x),
                mix(hash(b+vec2(0,1)),hash(b+1.),u.x),u.y);
    return mix(a,c,u.z);
}
float line(float d,float w) {return 1.-smoothstep(w,w+max(.001,fwidth(d)),d);}
vec3 wall() {
    float a=atan(local.y,local.x)*5.092958;
    float z=(local.z+travel)*1.32;
    vec2 uv=vec2(a,z);
    vec2 cell=floor(uv);
    vec2 q=abs(fract(uv)-.5);
    float h=hash(cell);
    float bevel=max(q.x,q.y);
    float gap=line(.5-bevel,.018);
    float edge=line(abs(.452-bevel),.009);
    float stripe=line(abs(.32-q.x),.008)*step(.38,h);
    vec3 metal=mix(vec3(.026,.05,.101),vec3(.105,.18,.27),h);
    metal*=.76+.24*cos(a*1.571);
    metal*=1.-gap*.94;
    metal+=vec3(.10,.16,.22)*(edge*.42+stripe*.3);
    vec3 neon=mix(vec3(.06,.64,1.),vec3(.55,.21,.98),.5+.5*sin(z*.23+time*.41+a*.393));
    float track=abs(mod(a+2.,4.)-2.);
    float beam=line(track,.027)*(.53+.47*step(.12,fract(z*.5)));
    float rib=abs(mod(z+3.,6.)-3.);
    float vault=line(rib,.13);
    metal=mix(metal,vec3(.018,.035,.065),vault);
    float flash=line(abs(rib-.11),.016);
    float ports=step(.73,h)*line(q.x,.105)*line(q.y,.023);
    float haze=.32*exp(-6.*track)+.14*exp(-5.*rib);
    vec3 lit=metal+neon*(haze+beam*.97+flash*.52)+vec3(.42,.8,1.)*beam*.36;
    lit+=vec3(.99,.48,.21)*ports;
    float edgeSpeed=1.-smoothstep(.0,1.9,point.z);
    float marks=line(track,.14)*line(abs(fract(z*.25)-.5),.09);
    lit+=neon*(edgeSpeed*.2+marks*.78);
    return lit*(.68+.17*sin(time*1.7+a*.785));
}
// A rail light casts the nearest passing rock's penumbra onto the conduit.
float shadow() {
    if(occluder.w<=0.) return 1.;
    vec3 lamp=vec3(-.72,-.63,occluder.z-.53);
    vec3 ray=point-lamp;
    float t=clamp(dot(occluder.xyz-lamp,ray)/max(dot(ray,ray),.0001),0.,1.);
    float d=distance(lamp+ray*t,occluder.xyz);
    float amount=1.-smoothstep(.54*occluder.w,1.62*occluder.w,d);
    return 1.-.75*amount*smoothstep(-.25,.04,occluder.z)*(1.-smoothstep(2.,2.8,occluder.z));
}
void main() {
    vec3 n=normalize(norm),v=normalize(eye-point);
    if(dot(n,v)<0.) n=-n;
    vec3 light=normalize(vec3(-.55,-.84,-.3));
    float diffuse=max(dot(n,light),0.);
    float rim=pow(1.-clamp(dot(n,v),0.,1.),2.);
    float shine=pow(max(0.,dot(n,normalize(light+v))),18.);
    vec3 rgb=albedo;
    float alpha=1.;
    if(kind==2) rgb=wall()*shadow();
    else if(kind==8) rgb=albedo*(.62+.57*diffuse)*shadow();
    else if(kind==0) {
        rgb=albedo*(.32+.69*diffuse)+.44*shine+rim*vec3(.09,.34,.63);
        float sweep=pow(max(0.,dot(reflect(-v,n),normalize(vec3(.8,-.4,sin(travel*1.44))))),18.);
        rgb+=vec3(.5,.8,1.)*sweep;
        rgb+=max(n.x,0.)*vec3(.24,.09,.04);
    } else if(kind==3) {
        float grain=.53*stoneNoise(local*5.)+.29*stoneNoise(local*16.)+.18*stoneNoise(local*39.);
        vec3 base=mix(vec3(.20,.135,.13),vec3(.95,.62,.34),smoothstep(.27,.75,grain));
        // Key, cool bounce from the rails and passing red warning lights.
        vec3 key=normalize(vec3(-.72,-.63,pose.z-.53)-point);
        n=normalize(mix(n,normalize(point-pose.xyz),.26));
        float fill=max(0.,dot(n,normalize(vec3(.93,.19,-.25))));
        float red=max(0.,dot(n,normalize(vec3(.22,.74,.5))));
        vec3 headlamp=eye+vec3(0.,.39,.92);
        float beam=pow(max(0.,dot(n,normalize(headlamp-point))),2.)/(1.+3.*distance(point,headlamp));
        float cavity=smoothstep(.68,1.04,length(local));
        rgb=base*(vec3(.16,.18,.27)+vec3(1.51,1.29,1.06)*max(0.,dot(n,key)))*(.63+.45*cavity);
        rgb+=vec3(.14,.34,.61)*fill*fill*(.73+.27*cos(travel*1.9))+.16*shine;
        rgb+=vec3(1.,.21,.04)*(.35+cue*.38)*(red*red+.46*rim);
        rgb+=vec3(.33,.47,.61)*beam;
        rgb+=vec3(.92,.12,.02)*cue*(.08+.07*sin(time*13.));
    } else if(kind==7) {
        vec2 d=vec2(abs(local.x)-.067,local.y)/.069;
        alpha=.74*exp(-3.3*dot(d,d))+.15*exp(-17.*abs(d.y));
        rgb=vec3(.19,.81,1.);
    } else if(kind==4) {
        float r=length(local.xy);
        alpha=.48*exp(-11.*abs(r-1.09));
        if(alpha<.025) discard;
    } else if(kind==5) {
        float d=length(local.xy);
        rgb=vec3(.037,.08,.23)+vec3(.14,.43,.78)*exp(-d*2.7)+vec3(.9)*exp(-d*11.);
    } else if(kind==6) {
        float f=clamp((-local.z-.125)/.187,0.,1.);
        rgb=mix(vec3(.92,1.,1.),vec3(.05,.46,1.),smoothstep(0.,.61,f));
        alpha=1.-f*f;
    }
    if((kind==1 || kind==4) && cue>1.5) rgb=mix(rgb,vec3(.18,1.,.54),.77);
    float fog=smoothstep(2.,11.,point.z);
    if(cue==0. && (kind==1 || kind==4) && point.z>2.) rgb*=.52;
    if(kind!=5 && kind!=9) rgb=mix(rgb,vec3(.095,.23,.47),fog*.83);
    if(kind==3 || kind==4 || kind==1) alpha*=smoothstep(-.32,-.05,point.z);
    if(alpha<.012) discard;
    color=vec4(rgb,alpha);
}
