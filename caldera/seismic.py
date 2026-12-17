"""Seismic, 176 BPM. Render the layered percussion and bass score offline."""
import subprocess
import numpy as np
from scipy.signal import butter, sosfilt

rate = 44100
step = 15/176
length = round(64*16*step*rate)
mix = np.zeros((length, 2))
rng = np.random.default_rng(59)
tau = 2*np.pi

def time(seconds):
    return np.arange(round(seconds*rate))/rate

def noise(t, cutoff, mode='low'):
    a = sosfilt(butter(3,cutoff,fs=rate,btype=mode,output='sos'),rng.normal(size=t.size))
    return a/a.std()

def add(pos, wave, pan=0):
    idx = (round(pos*step*rate)+np.arange(len(wave)))%length
    mix[idx] += wave[:,None]*np.sqrt([1-pan,1+pan])

t = time(.54)
kick = np.sin(tau*(49*t-3.7*np.exp(-56*t)))*np.exp(-8*t)
snare = (.51*noise(t,2400,'high')+.69*np.sin(tau*(179*t-.91*np.exp(-55*t))))*np.exp(-15*t)
hat = noise(t,7300,'high')
drums = []
for f in (75,116,173,228):
    phase=tau*(f*t-1.6*np.exp(-29*t))
    drums.append((np.sin(phase)+.42*np.sin(1.62*phase)+.19*noise(t,1850))*np.exp(-9*t))
for bar in range(64):
    start=bar*16
    section=bar//8
    root=[28,28,24,26,28,31,24,23][bar%8]
    drop=section in (2,3,6,7)
    breakbeat=section!=4 or bar%8>=5
    for j in ([0,6,10] if bar%2==0 else [0,3,9,14]) if breakbeat else [0]:
        add(start+j,.96*kick)
    for j in ([4,12] if breakbeat else [12]):
        add(start+j,.58*snare)
        add(start+j+.12,.21*snare,-.48)
    for i,j in enumerate([0,3,5,6,8,11,13,14,15]):
        k=[0,2,3,1,0,1,3,2,1][i]
        add(start+j+.04*(i%2),drums[k]*(.32 if j%2==0 else .19),.54*(-1)**k)
    for j in range(16):
        if j%2==0 or drop:
            add(start+j,hat*np.exp(-t*(23 if j%4==2 else 78))*(.063 if j%2==0 else .031),.5*(-1)**j)
    for i,j in enumerate([0,3,6,8,11,14]):
        u=time(step*(2 if i%3==2 else 3))
        freq=440*2**((root-69+(12 if j==11 else 0))/12)
        p=tau*u*freq
        growl=np.sin(2.01*p+1.6*np.sin(p*3)*np.cos(21*u))
        bass=np.sin(p)+.42*np.sin(2*p)+(.65 if drop else .28)*growl
        env=np.minimum(1,55*u)*np.minimum(1,56*(u[-1]-u))
        add(start+j,.54*env*np.tanh(1.4*bass))
    if section in (1,2,3,4,5,6,7):
        riff=[0,7,12,15,14,7,10,7] if bar%2==0 else [12,7,14,19,17,14,12,7]
        for j,n in enumerate(riff):
            u=time(.44)
            p=tau*u*440*2**((root+36+n-69)/12)
            tone=np.sin(p+1.7*np.exp(-24*u)*np.sin(2*p))*np.exp(-12*u)*np.minimum(1,u*190)
            add(start+2*j,.135*tone,.44*(-1)**j)
            add(start+2*j+3,.055*tone,-.44*(-1)**j)
    if drop:
        for j,n in enumerate([0,7,12]):
            u=time(.82)
            p=tau*u*440*2**((root+24+n-69)/12)
            brass=sum(np.sin(p*h)/h for h in range(1,8))
            add(start+2,brass*np.sin(np.pi*u/.82)**2*.112,(j-1)*.7)
    if bar%8==7:
        for j in range(8):
            add(start+8+j,drums[3-j//2]*(j+1)*.066,.65-j*.18)
        u=time(step*16)
        add(start,.14*noise(u,4100,'high')*(u/u[-1])**4)
    if bar%8==0:
        u=time(2)
        add(start,noise(u,6000,'high')*np.exp(-2.7*u)*.17)
subprocess.run(['ffmpeg','-loglevel','error','-y','-f','f32le','-ar',str(rate),'-ac','2',
    '-i','-','-c:a','libvorbis','-q:a','7','assets/seismic.ogg'],
    input=(np.tanh(mix)*.62).astype('<f').tobytes(),check=True)
