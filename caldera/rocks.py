"""Bake lit, tumbling rock meshes into 8x8 sprite sheets."""
import moderngl as gl
import numpy as np
from PIL import Image
from scipy.spatial import ConvexHull
from scipy.spatial.transform import Rotation
from scipy.ndimage import map_coordinates

ctx = gl.create_standalone_context(backend="egl")
ctx.enable(gl.DEPTH_TEST)
program = ctx.program(vertex_shader="""
#version 330
uniform mat3 spin;
in vec3 vertex;
out vec3 local;
out vec3 world;
void main(){
    local = vertex;
    world = spin * vertex;
    gl_Position = vec4(world.xy, -world.z, 1.);
}""",fragment_shader="""
#version 330
uniform sampler2D rock;
in vec3 world;
in vec3 local;
out vec4 color;
void main(){
    vec3 n=normalize(cross(dFdx(world),dFdy(world)));
    vec3 w=pow(abs(local),vec3(5.));
    w/=dot(w,vec3(1));
    vec3 p=.5+.4*local;
    vec3 albedo=texture(rock,p.yz).rgb*w.x+texture(rock,p.zx).rgb*w.y+texture(rock,p.xy).rgb*w.z;
    float light=max(0.,dot(n,normalize(vec3(-.6,.9,.45))));
    float rim=pow(1.-abs(n.z),2.);
    vec3 fill=mix(vec3(.18,.6,1.),vec3(1.,.49,.18),smoothstep(-.4,.4,world.x));
    color=vec4(albedo*(.48+light*1.35)+rim*fill*.59,1.);
}""")
atlas=Image.open("assets/atlas.png").convert("RGB")
rng=np.random.default_rng(42)
size=224
target=ctx.simple_framebuffer((size*2,size*2))
target.use()
for theme in range(3):
    x,y=627*(theme%2),627*(theme//2)
    tile=atlas.crop((x,y,x+627,y+627))
    texture=ctx.texture(tile.size,3,tile.tobytes())
    texture.build_mipmaps()
    texture.use()
    points=rng.normal(size=(3100,3))
    points/=np.linalg.norm(points,axis=1)[:,None]
    faces=ConvexHull(points).simplices
    radius=np.ones(len(points))
    for scale,amp in [(4,.22),(8,.093),(17,.045),(38,.02)]:
        field=rng.normal(size=(scale,)*3)
        radius+=amp*map_coordinates(field,(points.T+1)*(scale-1)/2,order=1)
    vertices=points*radius[:,None]*[[1,.81,.94],[.78,1,.96],[1,.97,.74]][theme]
    vertices*=.986/np.linalg.norm(vertices,axis=1).max()
    buffer=ctx.buffer(vertices[faces].astype('f4').tobytes())
    mesh=ctx.simple_vertex_array(program,buffer,'vertex')
    sheet=Image.new("RGBA",(size*8,size*8))
    for i in range(64):
        axis=np.array([.46,1,.22])
        spin=Rotation.from_rotvec(axis/np.linalg.norm(axis)*i*np.pi/32)
        program['spin'].write(spin.as_matrix().T.astype('f4').tobytes())
        target.clear()
        mesh.render()
        frame=Image.frombytes("RGBA",target.size,target.read(components=4)).transpose(Image.Transpose.FLIP_TOP_BOTTOM)
        sheet.paste(frame.resize((size,size),Image.Resampling.LANCZOS),(i%8*size,i//8*size))
    sheet.save(f"assets/rock{theme}.webp",quality=94)
