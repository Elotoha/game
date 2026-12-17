"""Supply the path to the Piper en_US-lessac-medium model."""
import subprocess
import sys
import numpy as np
from piper_tts import PiperVoice

voice=PiperVoice.load(sys.argv[1])
for i,phrase in enumerate(["Triple shot!", "Rapid fire!", "Shield!", "Extra life!",
                           "Engine upgrade!", "Plasma fire!", "Missiles online!", "Laser cannon!", "Nova, online!",
                           "Ten seconds remaining!", "Critical damage!", "Boss approaching!",
                           "Sector cleared!", "Massive asteroid detected!", "Maximum firepower!", "Gravity pulse!"]):
    if i < int(sys.argv[2] if len(sys.argv)>2 else 0): continue
    samples=np.concatenate([chunk.audio_float_array for chunk in voice.synthesize(phrase)])
    active=np.flatnonzero(abs(samples)>.012)
    samples=samples[max(0,active[0]-620):active[-1]+2200]
    subprocess.run(['ffmpeg','-loglevel','error','-y','-f','f32le','-ar','22050','-i','-',
        '-af','asetrate=24400,aresample=44100,highpass=f=140,acompressor=threshold=0.1:ratio=4:makeup=2,aecho=0.83:0.87:75:0.19,alimiter=limit=0.82:level=false',
        '-c:a','libvorbis','-q:a','6',f'assets/voice{i}.ogg'],input=samples.astype('<f').tobytes(),check=True)
