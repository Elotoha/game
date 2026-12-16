"""Generate six separate nebula and orbital layers in linear colour."""
import numpy as np
from PIL import Image
rng=np.random.default_rng(815)
def fractal(h,w):
    out=0
    for i in range(9):
        n=2<<i
        tile=Image.fromarray(rng.normal(size=(n,n*w//h)).astype('f'))
        out=out+np.asarray(tile.resize((w,h),Image.Resampling.BICUBIC))*.67**i
    return (out-out.mean())/out.std()
def rgb(x):return x[:,:,None]
def pixels(x):return np.clip(x,0,255).astype('uint8')
for i,col in enumerate([(32,108,205),(243,48,20),(140,81,196),(15,144,139),(60,66,192),(229,102,24)]):
    c=np.array(col)
    y,x=np.mgrid[-1:1:720j,-2:2:1440j]
    f=fractal(*x.shape)
    density=np.exp(-abs(y+.37*x*(-1)**i+.24*f)*2.8)
    gas=np.exp(-abs(fractal(*x.shape)-.6)*1.8)*density
    bg=[3,6,16]+rgb(.65*gas+.12*density)*c+rgb(85*gas**3)*[1,.76,.58]
    for _ in range(2200):
        u,v=rng.integers(2,1438),rng.integers(2,718)
        bg[v,u]+=rng.uniform(14,150)
    Image.fromarray(pixels(bg)).save(f'assets/space{i}.jpg',quality=92)
    y,x=np.mgrid[-1.28:1.28:640j,-1.28:1.28:640j]
    r=np.hypot(x,y)
    z=np.sqrt(np.clip(1-r*r,0,1))
    clouds=fractal(*x.shape)
    light=np.clip(-.76*x-.55*y-.28*z,0,1)
    rim=np.exp(-28*abs(r-1))
    if i==2:clouds=np.sin(43*(y+.17*x)+clouds*.65)+.45*np.cos(123*y+21*x)
    land=np.clip((clouds+.35)*1.4,0,1)
    rock=rgb(.46+.22*clouds)*c+rgb(land)*[55,65,57]
    body=[4,8,18]+rgb(light**.72)*rock+rgb(rim*(.15+1.6*light))*([80,110,120]+c)
    alpha=np.where(r<1,1,rim)
    if i in (1,5):
        body=rgb(np.exp(-1.5*abs(r-.95))*(1+.20*clouds))*[250,94,29]+rgb(rim)*[130,138,52]
        alpha=np.where(r<1,1,np.exp(-np.maximum(0,r-1)*(14+3*clouds)))
        if i==1:body[r<.98]=[10,5,14]
    if i==4:
        rad=np.hypot(x,y*4)
        band=np.exp(-abs(rad-.95)*5)*(1+.3*np.sin(90*rad+.5*clouds))
        band=np.where((y<0)&(r<.61),0,band)
        flash=band+np.exp(-abs(r-.64)*26)*1.7
        body=rgb(flash)*[240,135,69]+rgb(flash**3)*[28,45,87]
        alpha=np.where(r<.64,1,np.minimum(1,flash*3))
    Image.fromarray(pixels(np.dstack((body,alpha*255)))).save(f'assets/world{i}.webp',quality=94)
