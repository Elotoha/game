"""Twenty seconds of gated synths, stereo arpeggios, breakbeats and a rising rush."""
import numpy as np
from scipy.signal import butter,sosfilt
from subprocess import run
R=44100
rng=np.random.default_rng(4113)
x=np.arange(20*R)/R
t=x[:R]
tau=np.pi*2
def osc(p):return np.sin(tau*p)
def noise(t,f):
    w=sosfilt(butter(2,f,fs=R,output='sos'),rng.normal(size=len(t)))
    return w/w.std()
rush=np.sin(np.pi*x/20)**.7*(noise(x,650)*.09+.045*noise(x,4100))
m=np.stack([rush,rush],axis=1)
def add(pos,w,pan=0):
    idx=(round(pos*R/12)+np.arange(len(w)))%len(m)
    m[idx]+=w[:,None]*np.sqrt([1-pan,1+pan])
kick=osc(52*t-3*np.exp(-56*t))*np.exp(-10*t)
snare=(.37*noise(t,7200)+osc(185*t))*np.exp(-16*t)
hat=noise(t,12000)*np.exp(-56*t)
for i in range(240):
    f=55*2**([0,-4,3,-2,0,7,-4,-2,0,3,-2,0,7,10,12][i//16]/12)
    if i%16 in [0,6,8,11,14]:add(i,.92*kick)
    if i%8==4:add(i,.65*snare)
    if i%2 or i>180:add(i,.18*hat,.35*(-1)**(i//2))
    if i%2==0:
        add(i,.52*np.tanh(2*osc(f*t)+.64*osc(2*f*t))*np.exp(-13*t))
    g=f*[4,6,8,9,12,8,6,8][i%8]
    voice=(osc(g*t)+.5*osc(2.003*g*t)+.3*osc(g*.996*t))*(1-np.exp(-300*t))*np.exp(-19*t)
    add(i,.25*voice,(-1)**i*.6)
    add(i+3,.11*voice,(-1)**(i+1)*.52)
    if i%8==0:
        for j in [2,3,4,6]:
            add(i,.125*sum(osc(f*j*t*k)/k for k in range(1,6))*np.exp(-2*t),.17*(j-4))
m*=np.minimum(1,(20-x)*3)[:,None]
run(['ffmpeg','-loglevel','error','-y','-f','f32le','-ar',str(R),'-ac','2','-i','-','-c:a','libvorbis','-q:a','6','assets/pursuit.ogg'],input=np.tanh(m).astype('<f').tobytes(),check=True)
