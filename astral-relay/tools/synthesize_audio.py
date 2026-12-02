#!/usr/bin/env python3
"""Render Astral Relay's original score and effects with NumPy and ffmpeg."""

import argparse
from pathlib import Path
import subprocess
import tempfile
import wave

import numpy as np


SAMPLE_RATE = 44100
BPM = 174
BEAT = 60 / BPM
STEP = BEAT / 4
BARS = 32
TAU = 2 * np.pi
DESTINATION = Path(__file__).resolve().parents[1] / "assets" / "audio"
RNG = np.random.default_rng(6229)


def seconds(duration):
    return np.arange(round(duration * SAMPLE_RATE)) / SAMPLE_RATE


def hz(note):
    return 440 * 2 ** ((note - 69) / 12)


def sine(frequency, time, phase=0.0):
    return np.sin(TAU * frequency * time + phase)


def envelope(time, attack, decay):
    return np.minimum(time / attack, 1) * np.exp(-time / decay)


def taper(time, release):
    return np.clip((time[-1] - time) / release, 0, 1)


def noise(time):
    return RNG.uniform(-1, 1, time.size)


def high_noise(time):
    raw = noise(time)
    return np.diff(raw, prepend=raw[0]) * 0.6


def mix(target, signal, at, level=1.0, pan=0.0):
    """Add a mono voice, keeping its tail across the loop point."""
    start = round(at * SAMPLE_RATE) % target.shape[0]
    stereo = signal[:, None] * (level * np.sqrt([1 - pan, 1 + pan]))
    before_wrap = min(len(stereo), len(target) - start)
    target[start:start + before_wrap] += stereo[:before_wrap]
    target[:len(stereo) - before_wrap] += stereo[before_wrap:]


def kick():
    time = seconds(0.28)
    phase = TAU * (45 * time + 4.1 * (1 - np.exp(-time / 0.024)))
    core = np.tanh(1.55 * np.sin(phase)) * envelope(time, 0.0012, 0.067)
    snap = high_noise(time) * envelope(time, 0.0009, 0.01)
    return (core + 0.16 * snap) * taper(time, 0.026)


def snare(fill=False):
    time = seconds(0.24 if not fill else 0.14)
    body = sine(172, time) + 0.46 * sine(267, time)
    air = 0.54 * noise(time) + 0.75 * high_noise(time)
    clap = sum(envelope(np.maximum(time - offset, 0), 0.0007, 0.012)
               for offset in (0.0, 0.008, 0.017))
    return taper(time, 0.038) * (
        body * envelope(time, 0.0012, 0.052) * 0.42
        + air * (0.60 * envelope(time, 0.003, 0.060) + 0.21 * clap)
    )


def hat(open_hat=False):
    time = seconds(0.20 if open_hat else 0.074)
    metal = sum(sine(frequency, time) for frequency in (3398, 4513, 6797, 8437))
    return (0.76 * high_noise(time) + 0.060 * metal) * envelope(
        time, 0.0009, 0.068 if open_hat else 0.022
    ) * taper(time, 0.025)


def bass(note, duration, bright):
    time = seconds(duration)
    pitch = hz(note)
    phase = TAU * pitch * time
    drift = sine(4.2, time) * (0.11 if bright else 0.055)
    cutoff = 0.48 + 0.40 * np.exp(-time / 0.085)
    buzz = sum(np.sin(phase * harmonic + drift) * cutoff ** (harmonic - 1) / harmonic
              for harmonic in range(1, 9))
    signal = 0.60 * np.sin(phase) + 0.13 * np.sin(phase * 2) + 0.43 * np.tanh(1.4 * buzz)
    return signal * envelope(time, 0.008, 0.48) * taper(time, 0.034)


def pluck(note, duration, mellow=False):
    time = seconds(duration)
    pitch = hz(note)
    modulator = sine(pitch * 2, time) * (0.42 * np.exp(-time / 0.10))
    core = np.sin(TAU * pitch * time + modulator)
    harmonics = 0.34 * sine(pitch * 2.006, time) + 0.09 * sine(pitch * 3, time)
    decay = 0.15 if mellow else 0.085
    return (core + harmonics) * envelope(time, 0.009, decay) * taper(time, 0.035)


def pad(note, duration, detune):
    time = seconds(duration)
    pitch = hz(note) * detune
    drift = sine(0.7, time) * 0.13
    core = np.sin(TAU * pitch * time + drift) + 0.35 * sine(pitch * 2.005, time)
    upper = 0.16 * sine(pitch * 3, time) + 0.08 * sine(pitch * 4.009, time)
    return (core + upper) * envelope(time, 0.25, 2.8) * taper(time, 0.37)


def lead(note, duration):
    time = seconds(duration)
    pitch = hz(note)
    drift = sine(5.4, time) * np.minimum(time * 3.1, 0.48)
    phase = TAU * pitch * time + drift
    voice = np.sin(phase) + 0.33 * sine(pitch * 1.004, time)
    voice += (0.30 * np.sin(phase * 2) + 0.19 * np.sin(phase * 3)) * np.exp(-time / 0.36)
    return voice * envelope(time, 0.027, 0.60) * taper(time, 0.065)


def duck(bass_track, kicks):
    time = seconds(0.17)
    recovery = 1 - 0.50 * np.exp(-time / 0.049)
    for start in kicks:
        indices = (round(start * SAMPLE_RATE) + np.arange(len(time))) % len(bass_track)
        bass_track[indices] *= recovery[:, None]


def score():
    frames = round(BARS * 4 * BEAT * SAMPLE_RATE)
    drums = np.zeros((frames, 2), dtype=np.float32)
    bass_track = np.zeros_like(drums)
    harmony = np.zeros_like(drums)
    kick_sound, snare_sound, fill_sound = kick(), snare(), snare(fill=True)
    closed_hat, open_hat = hat(), hat(open_hat=True)
    kick_times = []
    chords = ((54, 57, 61, 64), (50, 54, 57, 61), (52, 57, 61, 64), (52, 56, 59, 64))
    bass_notes = (30, 26, 33, 28)
    leads = ((73, 76, 78), (76, 73, 69), (73, 76, 81), (80, 76, 71))
    kick_patterns = ((0, 6, 10), (0, 5, 10, 14), (0, 6, 10), (0, 7, 10, 15))
    bass_patterns = (
        ((0, 3.0, 0), (3.5, 1.9, 0), (6, 2.8, 12), (9, 2.6, 0), (13, 2.2, 7)),
        ((0, 3.7, 0), (4.5, 2.2, 0), (8, 1.7, 12), (10, 3.1, 0), (14, 1.6, 12)),
    )

    for bar in range(BARS):
        chord_index = bar % len(chords)
        start = bar * 4 * BEAT
        bridge = 16 <= bar < 20
        full = 4 <= bar < 16 or 20 <= bar

        kicks = (0, 9) if bridge else kick_patterns[bar % len(kick_patterns)]
        for step in kicks:
            at = start + step * STEP
            mix(drums, kick_sound, at, 0.54 if step == 0 else 0.43)
            kick_times.append(at)

        for step in (4, 12):
            mix(drums, snare_sound, start + step * STEP, 0.43 if step == 4 else 0.48)
        mix(drums, fill_sound, start + (11.30 if bar % 2 else 3.52) * STEP, 0.14, -0.18)
        if bar % 4 == 3 and not bridge:
            for step, level in ((13.5, 0.13), (14.4, 0.22), (15.25, 0.30)):
                mix(drums, fill_sound, start + step * STEP, level, 0.28)

        hat_steps = (2, 6, 10, 14) if bridge else (0, 2, 3, 5, 6, 8, 10, 11, 13, 14, 15)
        for step in hat_steps:
            accent = step in (2, 6, 10, 14)
            pan = 0.32 if step % 3 else -0.35
            voice = open_hat if accent else closed_hat
            mix(drums, voice, start + (step + (step % 2) * 0.14) * STEP,
                0.17 if accent else 0.09, pan)

        notes = ((0, 7.4, 0), (8, 6.8, 12)) if bridge else bass_patterns[bar % 2]
        for step, length, offset in notes:
            voice = bass(bass_notes[chord_index] + offset, STEP * length, full)
            mix(bass_track, voice, start + step * STEP, 0.28 if bridge else 0.35)

        chord = chords[chord_index]
        for index, note in enumerate(chord):
            spread = 0.34 + 0.10 * (index % 2)
            mix(harmony, pad(note, 4.9 * BEAT, 0.9973), start, 0.031, -spread)
            mix(harmony, pad(note, 4.9 * BEAT, 1.0023), start, 0.031, spread)

        arpeggio = (0, 2, 1, 3, 2, 1, 3, 2, 0, 2, 3, 1, 2, 3, 1, 2)
        for step, note_index in enumerate(arpeggio):
            if (full and step % 4 == 3) or (not full and step % 2):
                continue
            at = start + (step + 0.10) * STEP
            note = chord[note_index] + (24 if bridge and step in (4, 12) else 12)
            voice = pluck(note, 0.24, bridge)
            pan = 0.42 if step % 2 else -0.40
            mix(harmony, voice, at, 0.085 if step % 4 == 0 else 0.055, pan)
            mix(harmony, voice, at + 3 * STEP, 0.025, -pan)

        if bar >= 8 and not bridge:
            phrase = ((0.5, 3.8, 0), (6, 3.0, 1), (10.5, 4.5, 2))
            if bar % 2:
                phrase = ((0, 5.0, 0), (7.5, 2.0, 1), (12, 3.5, 2))
            for step, length, index in phrase:
                at = start + step * STEP
                voice = lead(leads[chord_index][index], length * STEP)
                mix(harmony, voice, at, 0.098, -0.10)
                mix(harmony, voice, at + 3 * STEP, 0.037, 0.64)
                mix(harmony, voice, at + 6 * STEP, 0.023, -0.61)

    duck(bass_track, kick_times)
    return np.tanh(0.86 * (drums + bass_track + harmony)) * 1.09


def additional_score(tempo, breaks):
    """Make a 24-bar electro or breakbeat track with a distinct melody."""
    step = 60 / tempo / 4
    bars = 24
    drums = np.zeros((round(bars * 16 * step * SAMPLE_RATE), 2), dtype=np.float32)
    bass_track = np.zeros_like(drums)
    harmony = np.zeros_like(drums)
    kick_sound = kick()
    snare_sound = snare()
    closed_hat, open_hat = hat(), hat(open_hat=True)
    kick_times = []
    if breaks:
        chords = ((57, 60, 64, 67), (53, 57, 60, 64), (55, 59, 62, 65), (52, 56, 59, 62))
        melody = (81, 84, 79, 76, 83, 79, 74, 76)
        beat = ((0, 6, 11), (0, 5, 10, 14))
    else:
        chords = ((55, 58, 62, 65), (51, 55, 58, 62), (53, 57, 60, 63), (50, 54, 57, 60))
        melody = (74, 79, 77, 74, 77, 81, 78, 74)
        beat = ((0, 4, 8, 12), (0, 4, 8, 12, 15))

    for bar in range(bars):
        start = bar * 16 * step
        chord = chords[bar % 4]
        breakdown = 12 <= bar < 16
        for index in ((0, 10) if breakdown else beat[bar % 2]):
            at = start + index * step
            mix(drums, kick_sound, at, 0.56 if index % 4 == 0 else 0.43)
            kick_times.append(at)
        for index in ((8,) if breakdown else (4, 12)):
            mix(drums, snare_sound, start + index * step, 0.49)
        if bar % 4 == 3:
            for index, level in ((13.5, 0.12), (14.5, 0.19), (15.2, 0.26)):
                mix(drums, snare_sound, start + index * step, level, 0.24)
        for index in range(2, 16, 2):
            open_voice = index % 4 == 2
            mix(drums, open_hat if open_voice else closed_hat, start + index * step,
                0.17 if open_voice else 0.095, 0.27 if open_voice else -0.32)
        notes = ((0, 6.0), (10, 4.5)) if breakdown else ((0, 3.5), (4.5, 2.1), (8, 2.4), (11.5, 3.5))
        for index, (position, length) in enumerate(notes):
            pitch = chord[0] - 24 + (12 if index == 2 else 0)
            mix(bass_track, bass(pitch, step * length, not breakdown), start + position * step, 0.40)

        for index, note in enumerate(chord):
            pan = 0.46 if index % 2 else -0.46
            if breakdown:
                mix(harmony, pad(note, step * 20, 0.998 if pan < 0 else 1.002), start, 0.075, pan)
            else:
                for position in ((2.3, 8, 13) if breaks else (2, 6, 10, 14)):
                    mix(harmony, pluck(note + 12, step * 2.6, breaks), start + position * step, 0.067, pan)

        if not breakdown:
            first_note = (bar % 4) * 2
            motif = melody[first_note:first_note + 2]
            for index, (position, length) in enumerate(((1.0, 3.5), (8.5, 4.0), (13.1, 1.8))):
                pitch = motif[index % 2] - (12 if index == 2 else 0)
                voice = lead(pitch, length * step)
                at = start + position * step
                mix(harmony, voice, at, 0.103 if bar < 16 else 0.139, -0.12)
                mix(harmony, voice, at + 2.5 * step, 0.038, 0.58)
                mix(harmony, voice, at + 5 * step, 0.022, -0.55)

    duck(bass_track, kick_times)
    return np.tanh(0.87 * (drums + bass_track + harmony)) * 0.98


def race_kick(hard):
    time = seconds(0.40 if hard else 0.24)
    phase = TAU * (46 * time + 3.9 * (1 - np.exp(-time / 0.023)))
    decay = 0.12 if hard else 0.058
    body = np.tanh(4.0 * np.sin(phase) * np.exp(-time / decay))
    click = 0.22 * high_noise(time) * envelope(time, 0.0007, 0.008)
    return (body + click) * np.minimum(time / 0.001, 1) * taper(time, 0.041)


def race_bass(note, duration, bite):
    time = seconds(duration)
    pitch = hz(note)
    phase = TAU * pitch * time
    cutoff = 0.47 + bite * 0.35 + 0.11 * sine(5.1, time)
    detuned = sum((np.sin(phase * harmonic + 0.22 * sine(8, time))
                   + np.sin(phase * harmonic * 1.014 + 0.8))
                  * cutoff ** (harmonic - 1) / harmonic for harmonic in range(1, 13))
    grind = np.sin(phase * 2.0 + 2.3 * np.sin(phase * 3.0) * np.exp(-time / 0.18))
    body = 0.40 * np.sin(phase) + 0.60 * np.tanh(2.3 * detuned + grind * bite * 0.58)
    return body * envelope(time, 0.006, 0.46) * taper(time, 0.025)


def rave_stab(note, duration):
    time = seconds(duration)
    pitch = hz(note)
    phase = TAU * pitch * time
    edge = 2.6 * sine(pitch * 1.499, time) * np.exp(-time / 0.093)
    signal = np.sin(phase + edge) + 0.34 * sine(pitch * 2.007, time) + 0.24 * sine(pitch * 2.997, time)
    return np.tanh(2.2 * signal) * envelope(time, 0.003, 0.108) * taper(time, 0.024)


def race_score(tempo, hard):
    """Produce hard techno or fast drum and bass with drums and bass up front."""
    step = 60 / tempo / 4
    bars = 28
    drums = np.zeros((round(bars * 16 * step * SAMPLE_RATE), 2), dtype=np.float32)
    bass_track = np.zeros_like(drums)
    texture = np.zeros_like(drums)
    hit = race_kick(hard)
    snare_hit = np.tanh(3.2 * snare())
    snare_ghost = snare(fill=True)
    closed_hat, open_hat = hat(), hat(open_hat=True)
    kicks = []
    breaks = ((0, 6, 10.1), (0, 5.5, 10, 14), (0, 7, 10), (0, 6, 10, 15.1))
    roots = (30, 30, 33, 28) if hard else (29, 29, 32, 27)

    for bar in range(bars):
        start = bar * 16 * step
        root = roots[(bar // 2) % 4]
        buildup = bar in (7, 15, 23)
        accent = (bar // 4) % 2 == 0
        kick_pattern = (0, 4, 8, 12) if hard else breaks[bar % 4]
        for index in kick_pattern:
            at = start + step * index
            mix(drums, hit, at, 0.68 if index == 0 else 0.56)
            kicks.append(at)
        for index in (4, 12):
            mix(drums, snare_hit, start + step * index, 0.28 if hard else 0.51, 0.07)
        for index in (3.4, 9.15, 11.6, 15.2):
            mix(drums, snare_ghost, start + step * index, 0.20 if not hard else 0.13, -0.21)
        if buildup:
            for index in (12.7, 13.4, 14.0, 14.5, 15.0, 15.5):
                mix(drums, snare_hit, start + step * index, 0.12 + (index - 12) * 0.051)
        for index in (0, 1.6, 2, 3, 5, 6, 7.5, 8, 10, 11.3, 13, 14, 15.25):
            open_voice = index in (2, 6, 10, 14)
            mix(drums, open_hat if open_voice else closed_hat, start + index * step,
                0.24 if open_voice else 0.14, 0.38 if index % 2 == 0 else -0.41)

        if hard:
            bass_pattern = ((1.85, 1.9, 0), (5.7, 2.1, 0), (9.8, 1.9, 0), (13.7, 2.05, 12 if accent else 0))
        else:
            bass_pattern = ((0, 3.8, 0), (4.65, 1.65, 12), (7.0, 2.1, 0), (10.4, 2.65, 0), (14.2, 1.75, 7))
        for position, length, shift in bass_pattern:
            voice = race_bass(root + shift, step * length, 0.82 if accent else 0.59)
            mix(bass_track, voice, start + position * step, 0.53)

        synth_pattern = (2.7, 7.8, 10.4, 14.5) if accent else (1.3, 6.3, 9.6, 12.7)
        for index, position in enumerate(synth_pattern):
            note = root + 24 + (7 if index % 3 == 2 else 0)
            voice = rave_stab(note, step * 2.75)
            at = start + position * step
            pan = -0.42 if index % 2 == 0 else 0.42
            mix(texture, voice, at, 0.19 if hard else 0.145, pan)
            mix(texture, voice, at + 2.5 * step, 0.043, -pan)
        if buildup:
            time = seconds(step * 8)
            rise = high_noise(time) * np.power(time / time[-1], 2) * taper(time, 0.020)
            mix(texture, rise, start + step * 8, 0.44)

    duck(bass_track, kicks)
    return np.tanh(1.37 * (drums + bass_track + texture)) * 0.61


def laser():
    time = seconds(0.135)
    phase = TAU * (280 * time + 24 * (1 - np.exp(-time / 0.026)))
    beam = np.sin(phase) + 0.40 * np.sin(1.48 * phase) + 0.14 * high_noise(time)
    return beam * envelope(time, 0.002, 0.032) * taper(time, 0.025) * 0.58


def impact():
    time = seconds(0.22)
    phase = TAU * (65 * time + 8.6 * (1 - np.exp(-time / 0.032)))
    pulse = np.sin(phase) + 0.41 * np.sin(2.18 * phase)
    scrape = 0.53 * high_noise(time) * np.exp(-time / 0.031)
    return (pulse + scrape) * envelope(time, 0.002, 0.058) * taper(time, 0.04) * 0.57


def chime(notes, spacing, duration, tone_length):
    signal = np.zeros(round(duration * SAMPLE_RATE))
    for index, note in enumerate(notes):
        start = round(index * spacing * SAMPLE_RATE)
        time = seconds(min(tone_length, duration - index * spacing))
        pitch = hz(note)
        bell = sine(pitch, time) + 0.30 * sine(pitch * 2.006, time) + 0.12 * sine(pitch * 3.98, time)
        voice = bell * envelope(time, 0.004, 0.092) * taper(time, 0.033)
        signal[start:start + min(len(voice), len(signal) - start)] += voice[:len(signal) - start]
    return signal


def pickup():
    return chime((76, 81, 85), 0.042, 0.30, 0.14) * 0.52


def boost():
    time = seconds(0.57)
    phrase = chime((61, 66, 69, 73, 78), 0.055, 0.57, 0.18)
    phase = TAU * (46 * time + 440 * time ** 2)
    acceleration = envelope(time, 0.12, 0.26) * taper(time, 0.13)
    rocket = (0.72 * np.sin(phase) + 0.42 * high_noise(time)) * acceleration
    return np.tanh(0.54 * phrase + 0.45 * rocket)


def crash():
    time = seconds(0.72)
    phase = TAU * (32 * time + 12 * (1 - np.exp(-time / 0.055)))
    body = np.tanh(2 * np.sin(phase)) * envelope(time, 0.004, 0.16)
    debris = (0.52 * noise(time) + 0.54 * high_noise(time)) * envelope(time, 0.002, 0.085)
    return (body * 0.63 + debris * 0.34) * taper(time, 0.15)


def wav(path, signal):
    with wave.open(str(path), "wb") as writer:
        writer.setnchannels(1 if signal.ndim == 1 else signal.shape[1])
        writer.setsampwidth(2)
        writer.setframerate(SAMPLE_RATE)
        writer.writeframes((np.clip(signal, -1, 1) * 32767).astype("<i2").tobytes())


def encode_score(filename, title, signal):
    with tempfile.TemporaryDirectory() as folder:
        intermediate = Path(folder) / "score.wav"
        wav(intermediate, signal)
        subprocess.run([
            "ffmpeg", "-loglevel", "error", "-y", "-i", str(intermediate),
            "-c:a", "libvorbis", "-q:a", "5", "-metadata", f"title={title}",
            str(DESTINATION / filename),
        ], check=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    selection = parser.add_mutually_exclusive_group()
    selection.add_argument("--additional-only", action="store_true", help="render the 1.1.0 tracks only")
    selection.add_argument("--race-only", action="store_true", help="render the current racing tracks only")
    args = parser.parse_args()
    DESTINATION.mkdir(parents=True, exist_ok=True)
    if not args.additional_only and not args.race_only:
        encode_score("redshift_relay.ogg", "Redshift Relay", score())
        for name, effect in (("fire", laser), ("hit", impact), ("pickup", pickup),
                             ("boost", boost), ("crash", crash)):
            wav(DESTINATION / f"{name}.wav", effect())
    if not args.race_only:
        encode_score("ion_rush.ogg", "Ion Rush", additional_score(148, breaks=False))
        encode_score("pulsar_drift.ogg", "Pulsar Drift", additional_score(166, breaks=True))
    if not args.additional_only:
        RNG.bit_generator.state = np.random.default_rng(6229).bit_generator.state
        encode_score("redline_impact.ogg", "Redline Impact", race_score(188, hard=False))
        encode_score("blackout_engine.ogg", "Blackout Engine", race_score(158, hard=True))


if __name__ == "__main__":
    main()
