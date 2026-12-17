"""Bake a rolling turbulent fireball and expanding debris halo."""
import numpy as np
from scipy.ndimage import map_coordinates
from PIL import Image

rng=np.random.default_rng(42)
size=192
atlas=Image.new("RGBA",(size*6,size*6))
y,x=np.mgrid[-1:1:complex(size),-1:1:complex(size)]
r=np.hypot(x,y)
field=rng.standard_normal((64,64,64))
for i,t in enumerate(np.linspace(.015,1,36)):
    extent=.13+.77*t**.48
    cloud=np.zeros_like(x)
    for f in [3,6,12,24,48]:
        uv=[np.full_like(x,7+t*f*.55),y*f/extent+f*1.173,x*f/extent+f*2.319]
        cloud+=map_coordinates(field,uv,order=1,mode='wrap')*(3/f)**.68
    density=1-r/extent+.19*cloud
    hot=np.clip(density+.64-1.42*t,0,1)
    glow=np.exp(-r*r/(extent*extent)*2.5)
    alpha=np.clip(density*6,0,1)+glow*.52
    alpha*=np.clip((1-r)*9,0,1)*min(1,(1-t)*2.6)
    pixels=np.stack([.12+hot*2.7,.08+hot**1.45*1.25,.1+hot**4,alpha],axis=-1)
    frame=Image.fromarray((255*np.clip(pixels,0,1)).astype('uint8'))
    atlas.paste(frame,(i%6*size,i//6*size))
atlas.save('assets/blast.webp',quality=93)
