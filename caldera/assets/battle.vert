#version 300 es
layout(location=0) in vec3 position;
layout(location=1) in vec3 normal;
layout(location=2) in vec4 paint;
uniform vec4 pose;
uniform vec3 angles;
uniform vec4 view;
uniform int pass;
out vec3 localPos, world, surface;
out vec4 alloy;
out vec3 shadowCoord;
mat2 rot(float a) {
    return mat2(cos(a),sin(a),-sin(a),cos(a));
}
vec3 rotate(vec3 v) {
    v.yz=rot(angles.x)*v.yz;
    v.zx=rot(angles.y)*v.zx;
    v.xy=rot(angles.z)*v.xy;
    return v;
}
void main() {
    localPos=position;
    alloy=paint;
    surface=rotate(normal);
    world=pose.xyz+pose.w*rotate(position);
    vec2 resolution=vec2(view.x,600.);
    // Sheared parallel projection seen from the key light.
    shadowCoord=vec3((world.xy+world.z*vec2(1.38,.83)+170.)/(resolution+340.),.5-world.z/480.);
    if(pass==0) gl_Position=vec4(shadowCoord*2.-1.,1.);
    else if(pass==1) gl_Position=vec4(position.xy,.9999,1.);
    else gl_Position=vec4(((world.xy+view.zw)/resolution*2.-1.)*vec2(1,-1),-world.z/240.,1.);
}
