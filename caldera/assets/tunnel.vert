#version 300 es
precision highp float;
precision highp int;
layout(location=0) in vec3 position;
layout(location=1) in vec3 normal;
layout(location=2) in vec4 surface;
uniform mat4 projection;
uniform vec3 eye;
uniform vec4 pose;
uniform vec3 rotation;
uniform float time;
out vec3 local, point, norm, albedo;
flat out int kind;
mat2 turn(float a) { return mat2(cos(a),sin(a),-sin(a),cos(a)); }
void main() {
    kind=int(surface.w+.5);
    albedo=surface.rgb;
    local=position;
    norm=normal;
    vec3 p=position*pose.w;
    if(kind==6) p.z*=1.+.09*sin(67.*time);
    p.yz=turn(rotation.x)*p.yz;
    norm.yz=turn(rotation.x)*norm.yz;
    p.xz=turn(rotation.y)*p.xz;
    norm.xz=turn(rotation.y)*norm.xz;
    p.xy=turn(rotation.z)*p.xy;
    norm.xy=turn(rotation.z)*norm.xy;
    point=p+pose.xyz;
    // Curved conduit with a straight approach at the flight plane.
    float z=max(point.z,0.);
    point.xy+=vec2(.52*sin(.67*time+z*.44),.36*cos(.84*time+.31*z))*smoothstep(1.,9.,z);
    // Flare the conduit just behind the flight plane, keeping the chase
    // camera inside the wall even at the upper limit of the joystick.
    if(kind==2 || kind==8) point.xy*=1.+.54*smoothstep(.0,.97,-point.z);
    gl_Position=projection*vec4(point-eye,1.);
    // Separate the dark reticle outline from its fill on 16-bit depth buffers.
    if(kind==9) gl_Position.z+=.00025*gl_Position.w;
}
