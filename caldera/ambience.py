"""Offline soundtrack and spatial cues. Requires numpy, scipy and ffmpeg."""
import numpy as np
from scipy.signal import butter,sosfilt
import subprocess
R=44100
rng=np.random.default_rng(42)
def save(name,x):
    x=np.tanh(x)
    subprocess.run(['ffmpeg','-loglevel','error','-y','-f','f32le','-ar',str(R),'-ac',str(x.ndim),'-i','-','-c:a','libvorbis','-q:a','5','assets/'+name+'.ogg'],input=x.astype('<f').tobytes(),check=True)
def tone(p): return np.sin(2*np.pi*p)
def noise(t,f):
    n=sosfilt(butter(3,f,fs=R,output='sos'),rng.normal(size=len(t)))
    return n/np.std(n)
t=np.arange(R*3)/R
env=(1-np.exp(-65*t))*np.exp(-2.2*t)
sub=env*(1.12*tone(39*t-2.7*np.exp(-30*t))+.53*noise(t,123)+.24*noise(t,700))
for i,(name,base) in enumerate([('shale',83),('frost',355),('metal',166),('prism',845),('collapse',56)]):
    out=sub.copy()
    for j in range(10):
        d=np.maximum(t-rng.random()**2*.65,0)
        f=base*[1,1.495,2.01,2.72,3.98][j%5]*(1+.01*rng.random())
        out+=(1-np.exp(-96*d))*np.exp(-d*(2.9+j*.46))*(.36*tone(f*d)+(.09 if i!=3 else .025)*noise(t,1700))
    if i==4: out+=np.roll(sub,20000)+.7*np.roll(sub,32500)
    save(name,out)
save('pass',np.sin(np.pi*t/3)**4*(.45*noise(t,114)+.32*tone(100*t-11*t*t)))
t=np.arange(R*2)/R
save('ray',.24*tone(96*t+.2*tone(9*t))+.12*tone(192*t)+.06*tone(385*t))
drum=(tone(52*t-2*np.exp(-40*t))+.2*noise(t,340))*np.exp(-9*t)
save('urgency',sum(np.roll(drum,int(R*j)) for j in [0,.37,.75,1,1.37,1.62,1.75]))
save('jet',(.42*noise(t,660)+.22*tone(155*t-96*t*t))*np.exp(-9*t))
# Iron Crown, 160 bpm. Interlocking low strings, brass, toms and stereo echoes.
s=R*15/160
mix=np.zeros((round(32*16*s),2))
def add(at,w,pan=0):
    idx=(round(at*s)+np.arange(len(w)))%len(mix)
    mix[idx]+=w[:,None]*np.sqrt([1-pan,1+pan])
snare=(.35*noise(t,5500)+tone(184*t))*np.exp(-15*t)
for bar in range(32):
    b=16*bar
    f=55*2**([0,-4,-2,-5,0,3,-2,-1][bar%8]/12)
    for k in [0,6,8,11,14] if bar%8!=7 else [0,4,8,10,12,13,14,15]:
        add(b+k,drum)
    for k in [4,12]:add(b+k,.62*snare)
    for j in range(8):
        g=f*[1,2,1.5,2,1,3,2,1.5][j]
        add(b+j*2,.37*(tone(g*t)+.45*tone(2*g*t)+.2*tone(3*g*t))*np.exp(-10*t),(-1)**j*.45)
    for ratio in [1,1.5,2,2.99]:
        g=f*ratio
        add(b,.22*sum(tone(g*i*t+.02*tone(4*t))/i for i in range(1,9))*(1-np.exp(-14*t))*np.exp(-1.6*t),ratio*.5-.9)
    if 7<bar<31:
        for j,k in enumerate([0,5,8,12]):
            g=220*2**(([7,12,15,14,12,10,7,3][(bar+j)%8])/12)
            w=.23*(tone(g*t)+tone(g*1.004*t)+.47*tone(g*2*t))*np.exp(-4*t)*(1-np.exp(-70*t))
            add(b+k,w,.23)
            add(b+k+3,.36*w,-.72)
save('crown',mix*.81)
