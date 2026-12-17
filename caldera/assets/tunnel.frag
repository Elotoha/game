#version 300 es
precision highp float;
precision highp int;
in vec3 local,point,norm,albedo;
flat in int kind;
uniform vec3 eye;
uniform float time,travel;
uniform float cue;
out vec4 color;

float hash(vec2 p) {
    vec3 u=fract(vec3(p.xyx)*vec3(.1031,.1030,.0973));
    u+=dot(u,u.yzx+33.33);
    return fract((u.x+u.y)*u.z);
}
float noise(vec2 p) {
    vec2 i=floor(p),u=fract(p);u=u*u*(3.-2.*u);
    return mix(mix(hash(i),hash(i+vec2(1,0)),u.x),
               mix(hash(i+vec2(0,1)),hash(i+vec2(1)),u.x),u.y);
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
    return lit*(.8+.2*sin(time*1.7+a*.785));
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
    if(kind==2) rgb=wall();
    else if(kind==0) {
        rgb=albedo*(.48+.65*diffuse)+.58*shine+rim*vec3(.09,.36,.83);
        rgb+=max(n.x,0.)*vec3(.24,.09,.04);
    } else if(kind==3) {
        vec2 uv=local.xy*3.+local.z*vec2(1.7,-2.3);
        float h=noise(uv*2.)+.41*noise(uv*5.)+.18*noise(uv*11.);
        float crack=abs(h-.63);
        rgb=vec3(.27,.18,.21)*(.58+h)*(.43+diffuse)+shine*.12;
        rgb+=vec3(1.,.165,.028)*(.88*exp(-34.*crack)+.29*exp(-7.*crack)+.82*rim+.17*cue);
    } else if(kind==4) {
        float r=length(local.xy);
        alpha=.48*exp(-11.*abs(r-1.09));
        if(alpha<.025) discard;
    } else if(kind==5) {
        float d=length(local.xy);
        rgb=vec3(.037,.08,.23)+vec3(.14,.43,.78)*exp(-d*2.7)+vec3(.9)*exp(-d*11.);
    } else if(kind==6) {
        float f=clamp((-local.z-.12)/.19,0.,1.);
        rgb=mix(vec3(.92,1.,1.),vec3(.05,.46,1.),smoothstep(0.,.61,f));
        alpha=1.-f*f;
    }
    if((kind==1 || kind==4) && cue>1.5) rgb=mix(rgb,vec3(.18,1.,.54),.77);
    float fog=smoothstep(2.,11.,point.z);
    if(cue==0. && (kind==1 || kind==4) && point.z>2.) rgb*=.52;
    if(kind!=5) rgb=mix(rgb,vec3(.095,.23,.47),fog*.83);
    if(kind!=2 && kind!=5) alpha*=smoothstep(-.65,-.13,point.z);
    if(alpha<.012) discard;
    color=vec4(rgb,alpha);
}
