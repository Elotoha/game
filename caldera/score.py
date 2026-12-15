"""Render the stereo score and SoundPool samples. Requires scipy and ffmpeg."""
import subprocess
import numpy as np
from scipy.signal import butter, sosfilt

rng = np.random.default_rng(42)
rate = 44100
tau = np.pi * 2
step = 15 / 150
length = int(64 * 16 * step * rate)
mix = np.zeros((length, 2), dtype=np.float32)


def time(seconds):
    return np.arange(round(seconds * rate)) / rate


def noise(t, cutoff, mode='low'):
    signal = sosfilt(butter(3, cutoff, mode, fs=rate, output='sos'), rng.normal(size=len(t)))
    return signal / signal.std()


def render(name, data):
    audio = np.tanh(data)
    if audio.ndim == 1:
        audio = np.column_stack([audio, audio])
    subprocess.run(['ffmpeg','-loglevel','error','-y','-f','f32le','-ar',str(rate),
                    '-ac','2','-i','-','-c:a','libvorbis','-q:a','6','assets/'+name+'.ogg'],
                   input=(audio*.61).astype('<f').tobytes(), check=True)


def add(beat, wave, pan=0):
    start = round(beat * step * rate) % length
    stereo = wave[:, None] * np.sqrt([1-pan,1+pan])
    count = min(len(wave), length-start)
    mix[start:start+count] += stereo[:count]
    mix[:len(wave)-count] += stereo[count:]


def pitch(note):
    return 440 * 2**((note-69)/12)


t = time(.5)
kick = np.sin(tau*(49*t-3.1*np.exp(-56*t)))*np.exp(-10*t) + .13*noise(t,8000)*np.exp(-240*t)
snare = (.61*noise(t,1600,'high')+.49*np.sin(tau*(183*t-.72*np.exp(-75*t))))*np.exp(-15*t)
hat = noise(t,8300,'high')
chords = [(26,57,62,65,76),(22,53,60,62,69),(29,57,60,65,72),(24,55,60,64,74),
          (26,53,57,64,74),(22,53,58,65,72),(19,55,58,62,69),(21,52,57,61,67)]
hook = [76,77,81,84,81,79,77,76,74,72,69,72,74,76,73,69]
for bar in range(64):
    section = bar//8
    pos = 16*bar
    root,*notes = chords[(bar//2)%8]
    if bar%2 == 0:
        u = time(3.9)
        for i,n in enumerate(notes):
            phase = tau*pitch(n)*u
            pad = sum(np.sin(phase*d+.5*np.sin(phase*2)) for d in (.996,1,1.005))
            env = np.minimum(1,u*2)*np.minimum(1,(3.9-u)*1.3)
            add(pos,pad*.036*env,(-1)**i*.68)
    if section != 4 or bar%8 >= 6:
        for i in ([0,7,10] if bar%2==0 else [0,3,6,10,14]):
            if section or i==0:
                add(pos+i,.85*kick)
        for i in ([4,12] if section else [12]):
            add(pos+i,.49*snare)
        for i in range(16):
            if section and (i%2==0 or section in [3,6,7]):
                add(pos+i,.072*hat*np.exp(-t*(23 if i%4==2 else 81)),.36*(-1)**(i//2))
        if bar%8==7:
            for i in range(12,16):
                add(pos+i,snare*.16*(i-11),.25*(i-13))
        for i in [0,3,6,8,11,14]:
            u=time(.18 if i in (6,14) else .27)
            phase=tau*pitch(root+(12 if i in (6,11) else 0))*u
            bass=np.sin(phase)+.42*np.sin(phase*2+.8*np.sin(phase*3))+.19*np.sin(phase*3.018)
            add(pos+i,.38*np.tanh(bass*1.6)*np.minimum(1,u*55)*np.minimum(1,(u[-1]-u)*35))
    for j,k in enumerate([0,2,1,3,2,1,0,1]):
        if section==4 and j%2:
            continue
        u=time(.57)
        phase=tau*pitch(notes[k]+(12 if section in (2,3,6,7) else 0))*u
        pluck=np.sin(phase+2.6*np.exp(-24*u)*np.sin(2*phase))*np.exp(-10*u)*np.minimum(1,u*320)
        add(pos+j*2,.125*pluck,(k-1.5)*.49)
        add(pos+j*2+3,.048*pluck,(1.5-k)*.49)
    if section in (2,3,5,6,7):
        for j,index in enumerate([0,6,9]):
            n=hook[(bar%8)*2+(j>0)] + (12 if j==2 and section==7 else 0)
            u=time([.58,.29,.72][j])
            phase=tau*pitch(n)*(u+.0006*np.sin(33*u)*u)
            env=np.minimum(1,u*40)*np.minimum(1,(u[-1]-u)*10)
            for detune,pan in [(.995,-.63),(1.004,.63),(1,0)]:
                voice=sum(np.sin(phase*detune*h)/h**1.25 for h in range(1,9))*env
                add(pos+index,voice*.083,pan)
                add(pos+index+3,voice*.029,-pan)
    if bar%8==7:
        u=time(1.6)
        add(pos,.098*noise(u,5400,'high')*u**3/4)
    if bar%8==0:
        u=time(2.4)
        add(pos,.16*noise(u,3900,'high')*np.exp(-2*u),-.3)

render('orbit',mix*1.22)
t=time(1.65)
for name,f in [('fracture',73),('impact',42)]:
    rumble=noise(t,117)
    crack=noise(t,2400)
    boom=np.sin(tau*(f*t-2*np.exp(-33*t)))
    render(name,(boom+rumble*.8)*np.exp(-4*t)+crack*np.exp(-11*t)+.26*noise(t,600)*np.exp(-3*t))
t=time(.25)
render('pulse',(.76*np.sin(tau*(120*t-27*np.exp(-36*t)))+.35*noise(t,4100))*np.exp(-24*t))
t=time(.95)
render('charge',sum(np.where(t>i*.069,np.sin(tau*pitch(n)*(t-i*.069))*np.exp(-7*(t-i*.069)),0)
                    for i,n in enumerate([74,81,86,89,93]))*.54)
