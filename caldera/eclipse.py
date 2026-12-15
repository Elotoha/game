"""Eclipse. Render with pyFluidSynth, TimGM6mb, numpy, scipy and FFmpeg."""
import subprocess
import numpy as np
from scipy.signal import butter, sosfilt
import fluidsynth

rate = 44100
synth = fluidsynth.Synth(samplerate=rate, gain=.45)
bank = synth.sfload('/usr/share/sounds/sf2/TimGM6mb.sf2')
for channel, (program, pan, volume) in enumerate([
    (48, 37, 92), (42, 84, 105), (60, 53, 105), (52, 73, 72),
    (49, 88, 85), (47, 42, 113), (61, 58, 76), (46, 28, 91),
    (43, 62, 107), (0, 64, 87), (40, 35, 83), (57, 78, 82)
]):
    synth.program_select(channel, bank, 128 if channel == 9 else 0, program)
    synth.cc(channel, 10, pan)
    synth.cc(channel, 7, volume)
    synth.cc(channel, 91, 48)

# Each step is a sixteenth, 64 bars at 136 BPM.
step = 15/136
length = round(1024*step*rate)
events = []
def note(at, channel, key, duration, intensity):
    events.append((at, channel, key, intensity))
    events.append((at+duration, channel, key, 0))

harmonies = [(38,53,57,62), (34,53,58,62), (29,53,57,60), (36,52,55,60),
             (31,50,55,58), (34,53,58,62), (36,52,55,60), (33,52,57,61)]
theme = [(62,69,72), (70,69,65), (69,72,77), (76,74,72),
         (70,67,62), (65,69,70), (72,76,79), (76,73,69)]
audio = np.zeros((length, 2))
rng = np.random.default_rng(16)
t = np.arange(rate*2)/rate
def hit(at, gain):
    phase = 2*np.pi*(47*t-2.7*np.exp(-42*t))
    noise = sosfilt(butter(2, 260, fs=rate, output='sos'),rng.normal(size=t.size))
    wave = np.sin(phase)*np.exp(-7*t) + noise*3*np.exp(-3.2*t)
    start = round(at*step*rate)
    audio[(start+np.arange(t.size))%length] += (gain*wave)[:,None]

for bar in range(64):
    start = bar*16
    section = bar//8
    chord = (bar//2)%8
    bass,*triad = harmonies[chord]
    quiet = section in (0,4)
    peak = section in (3,6,7)
    if bar%2 == 0:
        note(start,8,bass,30,98)
        for n in triad:
            note(start,4,n,31,92)
            if section>=2:
                note(start,3,n+12,31,101 if peak else 75)
    for j in range(16):
        if j in (0,3,6,8,11,14):
            note(start+j,1,bass+(12 if j in (6,14) else 0),1.6,112 if j%2==0 else 89)
        n = triad[[0,2,1,2,0,1,2,1][j%8]]
        if quiet:
            if j%3==0:
                note(start+j,7,n+12,4,91)
        elif peak or j%2==0:
            note(start+j,0,n+12,1.35,98 if j%4==0 else 73)
    if section in (1,2,3,5,6,7):
        line=theme[chord]
        melody=[(0,line[0],10),(10,line[1],3),(13,line[2],3)] if bar%2==0 else [
            (0,line[1],7),(7,line[0],5),(12,line[1],3.7)]
        for offset,n,duration in melody:
            note(start+offset,2,n-12,duration,118)
            note(start+offset,10,n,duration,102)
            if peak:
                note(start+offset,6,n-12,duration,104)
        if peak:
            for j in (0,6,12):
                note(start+j,11,bass+12,3,112)
    for j in ([0] if quiet else [0,6,10] if bar%2 else [0,3,8,14]):
        note(start+j,5,bass+12,2,117)
        note(start+j,9,36,1,114)
        hit(start+j,.17 if quiet else .28)
    if not quiet:
        for j in (4,12):
            note(start+j,9,38,1,108)
            note(start+j,9,41,1,114)
        for j in range(0,16,2):
            note(start+j,9,51,1,58 if j%4 else 77)
    if bar%8==0:
        note(start,9,49,6,109)
        hit(start,.23)
    if bar%8==7:
        for j in range(8):
            note(start+8+j,9,45 if j%2 else 38,.9,53+j*10)
        rise = sosfilt(butter(2, 4500, fs=rate, btype='high',output='sos'),rng.normal(size=t.size))
        end = round((start+16)*step*rate)
        audio[end-len(t):end] += (.039*rise*(t/2)**4)[:,None]

cursor=0
for beat,ch,key,v in sorted(events+[(1056,0,60,0)]):
    end=round(beat*step*rate)
    if end>cursor:
        sample=synth.get_samples(end-cursor).reshape(-1,2)/32768
        audio[np.arange(cursor,end)%length]+=sample
        cursor=end
    if v:
        synth.noteon(ch,key,v)
    else:
        synth.noteoff(ch,key)
synth.delete()
audio=np.tanh(audio*.24/np.sqrt(np.mean(audio**2)))*.8
subprocess.run(['ffmpeg','-loglevel','error','-y','-f','f32le','-ar',str(rate),
    '-ac','2','-i','-','-c:a','libvorbis','-q:a','7','assets/eclipse.ogg'],
    input=audio.astype('<f').tobytes(),check=True)
