"""Lanternbound's soundtrack, written as notes and rendered with synth.py.

Each track is a short score: a key and mode, chords one bar at a time, and a tune in
scale degrees (1 to 7, ' for an octave up, , for down, # and b for sharp and flat,
- to hold, . to rest). The arranger turns that into parts (pad, broken chords, bass,
drums and the tune itself), plays them with the voices below and mixes them down.
"""
import re

import numpy as np

from synth import (RATE, adsr, axis, bandpass, chorus, decay, drive, env, fade_out, fm,
                   glide, highpass, hz, limit, lowpass, mix_into, n_of, noise, peak, pulse,
                   reseed, reverb, rng, saw, sine, sweep_filter, triangle, vibrato)

MODES = {
    "major": [0, 2, 4, 5, 7, 9, 11],
    "minor": [0, 2, 3, 5, 7, 8, 10],
    "dorian": [0, 2, 3, 5, 7, 9, 10],
    "lydian": [0, 2, 4, 6, 7, 9, 11],
    "phrygian": [0, 1, 3, 5, 7, 8, 10],
    "harmonic": [0, 2, 3, 5, 7, 8, 11],
    "mixolydian": [0, 2, 4, 5, 7, 9, 10],
}


# ---------------------------------------------------------------- voices

def _ring(dur, extra):
    return dur + extra


def v_pluck(f, dur, vel, tau=0.5, bright=0.6, extra=0.4, harmonics=12):
    total = _ring(dur, extra)
    t = axis(total)
    out = np.zeros(len(t))
    for k in range(1, harmonics + 1):
        if f * k > RATE * 0.42:
            break
        amp = bright ** (k - 1) / k
        out += amp * np.sin(2 * np.pi * f * k * t * (1 + 0.0003 * k * k)) * np.exp(-t * k ** 0.6 / tau)
    out *= np.clip(t / 0.002, 0, 1)
    damp = np.clip(1 - (t - dur) / max(extra, 1e-3), 0, 1) ** 2
    return out * damp * vel


def v_harp(f, dur, vel):
    return v_pluck(f, max(dur, 1.2), vel, tau=0.9, bright=0.5, extra=0.8)


def v_guitar(f, dur, vel):
    return v_pluck(f, dur, vel, tau=0.55, bright=0.62, extra=0.35)


def v_banjo(f, dur, vel):
    x = v_pluck(f, dur, vel, tau=0.2, bright=0.78, extra=0.15)
    return peak(x, 2400, 3, 0.6)


def v_pizz(f, dur, vel):
    return lowpass(v_pluck(f, 0.12, vel, tau=0.13, bright=0.5, extra=0.25), 3200)


def v_piano(f, dur, vel):
    total = dur + 0.5
    t = axis(total)
    out = np.zeros(len(t))
    for k in range(1, 13):
        if f * k > RATE * 0.42:
            break
        amp = 1.0 / k ** 1.4
        slow = np.exp(-t * k ** 0.5 / 1.6)
        fast = np.exp(-t * k ** 0.5 / 0.18)
        out += amp * np.sin(2 * np.pi * f * k * t * (1 + 0.00045 * k * k)) * (0.35 * slow + 0.65 * fast)
    out *= np.clip(t / 0.003, 0, 1)
    out *= np.clip(1 - (t - dur) / 0.5, 0, 1)
    return lowpass(out, 5500) * vel


def v_celesta(f, dur, vel):
    total = max(dur, 0.5) + 0.9
    t = axis(total)
    x = fm(f, total, 4.0, 1.3, 0.07) * np.exp(-t / 0.7) + 0.4 * np.sin(2 * np.pi * f * t) * np.exp(-t / 1.1)
    return x * np.clip(t / 0.002, 0, 1) * vel


def v_musicbox(f, dur, vel):
    total = 1.7
    t = axis(total)
    x = np.sin(2 * np.pi * f * t) * np.exp(-t / 0.8) + 0.3 * fm(f, total, 5.4, 0.9, 0.03) * np.exp(-t / 0.25)
    return x * np.clip(t / 0.0015, 0, 1) * vel


def v_glass(f, dur, vel):
    total = max(dur, 0.6) + 1.2
    t = axis(total)
    x = np.sin(2 * np.pi * f * t) + 0.25 * np.sin(2 * np.pi * 2.0 * f * t) * np.exp(-t / 0.5)
    x += 0.15 * fm(f, total, 7.0, 0.6, 0.05)
    return x * np.exp(-t / 1.3) * np.clip(t / 0.008, 0, 1) * vel


def v_marimba(f, dur, vel):
    total = 0.7
    t = axis(total)
    x = np.sin(2 * np.pi * f * t) * np.exp(-t / 0.33) + 0.35 * np.sin(2 * np.pi * 4 * f * t) * np.exp(-t / 0.06)
    x[: n_of(0.004)] += bandpass(noise(0.004), 1000, 5000) * 0.3
    return x * np.clip(t / 0.0015, 0, 1) * vel


def v_kalimba(f, dur, vel):
    total = 1.0
    t = axis(total)
    x = np.sin(2 * np.pi * f * t) * np.exp(-t / 0.6) + 0.25 * np.sin(2 * np.pi * 6.27 * f * t) * np.exp(-t / 0.05)
    return x * np.clip(t / 0.0015, 0, 1) * vel


def v_bell(f, dur, vel):
    total = 3.0
    t = axis(total)
    x = fm(f, total, 1.4, 2.0, 0.4) * np.exp(-t / 1.2) + 0.3 * np.sin(np.pi * f * t) * np.exp(-t / 1.8)
    return x * np.clip(t / 0.002, 0, 1) * vel


def v_flute(f, dur, vel):
    total = dur + 0.12
    fr = vibrato(f, total, 5.0, 0.005, 0.22)
    x = sine(fr, total) + 0.22 * sine(fr * 2, total) + 0.06 * sine(fr * 3, total)
    breath = bandpass(noise(total), f * 1.5, f * 3.5) * 0.07
    e = adsr(total, a=0.06, d=0.1, s=0.85, r=0.12)
    return (x + breath) * e * vel


def v_clarinet(f, dur, vel):
    total = dur + 0.1
    fr = vibrato(f, total, 4.6, 0.004, 0.3)
    x = sine(fr, total) + 0.33 * sine(fr * 3, total) + 0.16 * sine(fr * 5, total) + 0.07 * sine(fr * 7, total)
    e = adsr(total, a=0.05, d=0.1, s=0.8, r=0.1)
    return lowpass(x, 2600) * e * vel


def v_reed(f, dur, vel):
    total = dur + 0.06
    x = pulse(f * 0.9975, total, 0.32) + pulse(f * 1.0025, total, 0.32)
    x *= 1 + 0.12 * np.sin(2 * np.pi * 6.0 * axis(total))
    e = adsr(total, a=0.025, d=0.05, s=0.85, r=0.06)
    return lowpass(x, 2000, order=3) * e * vel * 0.55


def v_fiddle(f, dur, vel):
    total = dur + 0.12
    x = saw(vibrato(f, total, 5.6, 0.007, 0.12), total)
    x = peak(peak(x, 480, 2.5, 0.8), 2800, 2.5, 0.5)
    e = adsr(total, a=0.06, d=0.08, s=0.85, r=0.12)
    return lowpass(x, 4000) * e * vel * 0.5


def v_brass(f, dur, vel):
    total = dur + 0.12
    e = adsr(total, a=0.04, d=0.15, s=0.75, r=0.12)
    x = saw(vibrato(f, total, 5.0, 0.004, 0.25), total) + 0.5 * saw(f * 1.002, total)
    return sweep_filter(x, e * (0.55 + 0.4 * vel), 350.0, 3600.0) * e * vel * 0.5


def v_lead(f, dur, vel):
    total = dur + 0.06
    x = pulse(vibrato(f, total, 5.5, 0.005, 0.2), total, 0.5)
    e = adsr(total, a=0.01, d=0.08, s=0.8, r=0.06)
    return lowpass(x, 2300) * e * vel * 0.5


def v_sawlead(f, dur, vel):
    total = dur + 0.08
    fr = vibrato(f, total, 5.8, 0.005, 0.15)
    x = saw(fr * 0.997, total) + saw(fr * 1.003, total)
    e = adsr(total, a=0.012, d=0.12, s=0.8, r=0.08)
    return drive(lowpass(x, 3500) * 0.45, 1.4) * e * vel


def v_choir(f, dur, vel):
    total = dur + 0.4
    fr = vibrato(f, total, 4.8, 0.006, 0.1)
    src = saw(fr, total) + saw(fr * 1.004, total)
    x = bandpass(src, 560, 900) + 0.6 * bandpass(src, 950, 1350) + 0.25 * bandpass(src, 2300, 3000)
    e = adsr(total, a=0.25, d=0.2, s=0.9, r=0.4)
    return x * e * vel * 0.6


def v_organ(f, dur, vel):
    total = dur + 0.15
    t = axis(total)
    x = np.zeros(len(t))
    for k, g in ((1, 1.0), (2, 0.7), (3, 0.45), (4, 0.35), (6, 0.18), (8, 0.14)):
        if f * k < RATE * 0.42:
            x += g * np.sin(2 * np.pi * f * k * t)
    e = adsr(total, a=0.03, d=0.05, s=0.95, r=0.15)
    return x * e * vel * 0.4


def v_pad(f, dur, vel):
    total = dur + 0.9
    x = saw(f * 0.996, total) + saw(f, total) + saw(f * 1.004, total) + 0.6 * sine(f * 0.5, total)
    e = adsr(total, a=0.5, d=0.3, s=0.85, r=0.9)
    return lowpass(x, 1500) * e * vel * 0.3


def v_strings(f, dur, vel):
    total = dur + 0.7
    fr = vibrato(f, total, 5.2, 0.005, 0.3)
    x = saw(fr * 0.997, total) + saw(fr * 1.003, total)
    e = adsr(total, a=0.35, d=0.2, s=0.9, r=0.7)
    return lowpass(x, 2400) * e * vel * 0.35


def v_warm(f, dur, vel):
    total = dur + 1.0
    x = triangle(f * 0.998, total) + triangle(f * 1.002, total) + 0.3 * sine(f * 2, total)
    e = adsr(total, a=0.7, d=0.3, s=0.9, r=1.0)
    return x * e * vel * 0.4


def v_bass(f, dur, vel):
    total = dur + 0.08
    x = sine(f, total) + 0.25 * triangle(f, total) + 0.18 * lowpass(saw(f, total), 600)
    e = adsr(total, a=0.006, d=0.12, s=0.8, r=0.08)
    return drive(x * 0.7, 1.3) * e * vel


def v_pluckbass(f, dur, vel):
    body = v_pluck(f, dur, vel, tau=0.35, bright=0.45, extra=0.15, harmonics=8)
    sub = sine(f, len(body) / RATE) * decay(len(body) / RATE, 0.4)
    return body * 0.8 + sub * 0.5 * vel


def v_sawbass(f, dur, vel):
    total = dur + 0.06
    e = adsr(total, a=0.004, d=0.18, s=0.6, r=0.06)
    x = saw(f, total) + 0.5 * sine(f, total)
    return drive(sweep_filter(x, e, 180.0, 1500.0) * 0.6, 1.5) * e * vel * 0.75


def v_sub(f, dur, vel):
    total = dur + 0.3
    e = adsr(total, a=0.08, d=0.2, s=0.9, r=0.3)
    return sine(f, total) * e * vel * 0.7


VOICES = {
    "harp": v_harp, "guitar": v_guitar, "banjo": v_banjo, "pizz": v_pizz, "piano": v_piano,
    "celesta": v_celesta, "musicbox": v_musicbox, "glass": v_glass, "marimba": v_marimba,
    "kalimba": v_kalimba, "bell": v_bell, "flute": v_flute, "clarinet": v_clarinet,
    "reed": v_reed, "fiddle": v_fiddle, "brass": v_brass, "lead": v_lead, "sawlead": v_sawlead,
    "choir": v_choir, "organ": v_organ, "pad": v_pad, "strings": v_strings, "warm": v_warm,
    "bass": v_bass, "pluckbass": v_pluckbass, "sawbass": v_sawbass, "sub": v_sub,
}


# ---------------------------------------------------------------- drums

def d_kick(vel):
    t = axis(0.4)
    x = sine(glide(130, 42, 0.09), 0.4)
    return x * np.exp(-t / 0.16) * vel


def d_snare(vel):
    t = axis(0.25)
    tone = np.sin(2 * np.pi * 190 * t) * np.exp(-t / 0.05)
    rattle = bandpass(noise(0.25), 1200, 7000) * np.exp(-t / 0.08)
    return (0.5 * tone + rattle) * vel * 0.8


def d_brush(vel):
    x = lowpass(noise(0.2), 4500) * env(0.2, [(0, 0), (0.02, 1), (0.2, 0)])
    return x * vel * 0.45


def d_hat(vel):
    return highpass(noise(0.06), 7000) * decay(0.06, 0.018) * vel * 0.5


def d_ohat(vel):
    return highpass(noise(0.35), 6500) * decay(0.35, 0.12) * vel * 0.35


def d_shaker(vel):
    return bandpass(noise(0.09), 4000, 11000) * env(0.09, [(0, 0), (0.02, 1), (0.09, 0)]) * vel * 0.4


def d_tom(vel):
    t = axis(0.5)
    x = sine(glide(140, 90, 0.5, 0.5), 0.5) * np.exp(-t / 0.18)
    return (x + 0.3 * lowpass(noise(0.5), 1500) * np.exp(-t / 0.04)) * vel * 0.8


def d_taiko(vel):
    t = axis(0.8)
    x = sine(glide(95, 58, 0.6, 0.6), 0.8) * np.exp(-t / 0.28)
    slap = lowpass(noise(0.8), 900) * np.exp(-t / 0.05)
    return (x + 0.45 * slap) * vel


def d_timp(vel):
    t = axis(1.4)
    x = np.zeros(len(t))
    for ratio, g in ((1.0, 1.0), (1.5, 0.5), (1.99, 0.3)):
        x += g * np.sin(2 * np.pi * 73.4 * ratio * t) * np.exp(-t / (0.9 / ratio))
    return (x + 0.3 * lowpass(noise(1.4), 700) * np.exp(-t / 0.03)) * vel * 0.6


def d_anvil(vel):
    t = axis(0.7)
    x = np.zeros(len(t))
    for ratio, g, tau in ((1.0, 1.0, 0.4), (2.76, 0.6, 0.25), (5.4, 0.35, 0.12)):
        x += g * np.sin(2 * np.pi * 900 * ratio * t) * np.exp(-t / tau)
    return x * vel * 0.18


def d_wood(vel):
    t = axis(0.08)
    return np.sin(2 * np.pi * 1250 * t) * np.exp(-t / 0.015) * vel * 0.4


def d_frame(vel):
    t = axis(0.4)
    x = np.sin(2 * np.pi * 105 * t) * np.exp(-t / 0.14) + 0.4 * lowpass(noise(0.4), 1800) * np.exp(-t / 0.03)
    return x * vel * 0.7


def d_tick(vel):
    t = axis(0.03)
    return highpass(noise(0.03), 5000) * np.exp(-t / 0.004) * vel * 0.5 + np.sin(2 * np.pi * 3100 * t) * np.exp(-t / 0.006) * vel * 0.2


def d_sleigh(vel):
    out = np.zeros(n_of(0.25))
    for k in range(5):
        f = 5200 + 1400 * rng().random()
        j = n_of(0.012 * k)
        c = fm(f, 0.2, 1.41, 2.0, 0.03) * decay(0.2, 0.05)
        out[j: j + len(c)] += c[: len(out) - j]
    return out * vel * 0.12


def d_clap(vel):
    out = np.zeros(n_of(0.2))
    for k in range(3):
        j = n_of(0.009 * k)
        b = bandpass(noise(0.15), 900, 4500) * decay(0.15, 0.02 if k < 2 else 0.06)
        out[j: j + len(b)] += b[: len(out) - j]
    return out * vel * 0.6


def d_cym(vel):
    t = axis(1.6)
    return highpass(noise(1.6), 5000) * np.exp(-t / 0.6) * vel * 0.25


DRUMS = {
    "kick": d_kick, "snare": d_snare, "brush": d_brush, "hat": d_hat, "ohat": d_ohat,
    "shaker": d_shaker, "tom": d_tom, "taiko": d_taiko, "timp": d_timp, "anvil": d_anvil,
    "wood": d_wood, "frame": d_frame, "tick": d_tick, "sleigh": d_sleigh, "clap": d_clap,
    "cym": d_cym,
}


# ---------------------------------------------------------------- reading the score

_NOTE = re.compile(r"^([#b]?)([1-7])(['\,]*)$")
_CHORD = re.compile(r"^([#b]?)([1-7])([Mmd+]?)(7|9|a9|s2|s4|6)?$")


def scale_pitch(mode, degree, octave=0, accidental=0):
    d = degree - 1
    return mode[d % 7] + 12 * (d // 7) + 12 * octave + accidental


def parse_tune(text, mode):
    """Returns [(step, length, semitones from the key root)] and the step count."""
    notes = []
    step = 0
    current = None
    for tok in text.replace("|", " ").split():
        if tok == "-":
            if current is not None:
                current[1] += 1
        elif tok == ".":
            current = None
        else:
            m = _NOTE.match(tok)
            if not m:
                raise ValueError("bad note %r" % tok)
            acc = {"#": 1, "b": -1, "": 0}[m.group(1)]
            octave = m.group(3).count("'") - m.group(3).count(",")
            current = [step, 1, scale_pitch(mode, int(m.group(2)), octave, acc)]
            notes.append(current)
        step += 1
    return [tuple(n) for n in notes], step


def chord_tones(token, mode):
    """Semitone offsets from the key root, root first."""
    m = _CHORD.match(token)
    if not m:
        raise ValueError("bad chord %r" % token)
    acc_s, deg_s, quality, ext = m.groups()
    deg = int(deg_s)
    acc = {"#": 1, "b": -1, "": 0}[acc_s]
    diatonic = not quality and not acc
    root = scale_pitch(mode, deg) + acc
    if diatonic:
        third = scale_pitch(mode, deg + 2)
        fifth = scale_pitch(mode, deg + 4)
    else:
        q = quality or "M"
        third = root + (3 if q in "md" else 4)
        fifth = root + {"M": 7, "m": 7, "d": 6, "+": 8}[q]
    tones = [root, third, fifth]
    if ext == "s2":
        tones[1] = scale_pitch(mode, deg + 1) if diatonic else root + 2
    elif ext == "s4":
        tones[1] = scale_pitch(mode, deg + 3) if diatonic else root + 5
    elif ext == "7":
        tones.append(scale_pitch(mode, deg + 6) if diatonic else root + 10)
    elif ext == "9":
        tones.append(scale_pitch(mode, deg + 6) if diatonic else root + 10)
        tones.append(scale_pitch(mode, deg + 8) if diatonic else root + 14)
    elif ext == "a9":
        tones.append(scale_pitch(mode, deg + 8) if diatonic else root + 14)
    elif ext == "6":
        tones.append(scale_pitch(mode, deg + 5) if diatonic else root + 9)
    base = root - (root % 12)
    return [t - base for t in tones]


def voice_chord(tones, key, prev, low=53, center=62):
    pcs = [(key + t) % 12 for t in tones]
    best, best_cost = None, None
    for r in range(len(pcs)):
        order = pcs[r:] + pcs[:r]
        for start in (low, low + 5):
            notes = []
            n = start
            for pc in order:
                while n % 12 != pc:
                    n += 1
                notes.append(n)
                n += 1
            if prev:
                a, b = sorted(notes), sorted(prev)
                k = min(len(a), len(b))
                cost = sum(abs(a[i] - b[i]) for i in range(k)) + abs(np.mean(a) - center) * 0.3
            else:
                cost = abs(np.mean(notes) - center)
            if best_cost is None or cost < best_cost:
                best, best_cost = notes, cost
    return sorted(best)


# ---------------------------------------------------------------- the arranger

class Track:
    def __init__(self, name, bpm, key, mode, a, b, beats=4, sub=2, lead="flute", lead2=None,
                 harmony=None, pad="pad", arp=None, arp_sub=2, bass=None, bass_sub=2,
                 bass_voice="bass", drums=None, drum_sub=2, form=("intro", "A", "B", "A2", "outro"),
                 intro_bars=4, swing=0.0, room=2.0, wet=0.28, loud=1.0, extras=(),
                 lead_octave=0, lead2_octave=0, arp_voice="harp", outro=("1",), quiet_in=(),
                 final_note=None, pad_low=53):
        self.__dict__.update(locals())
        del self.__dict__["self"]
        self.mode_steps = MODES[mode]


def _swing(pos_beats, amount):
    frac = pos_beats % 1.0
    if abs(frac - 0.5) < 1e-6:
        return amount / 6.0
    if abs(frac - 0.25) < 1e-6 or abs(frac - 0.75) < 1e-6:
        return amount / 12.0
    return 0.0


def _bar_chords(entry, mode):
    parts = entry.split("/")
    return [(i / len(parts), 1.0 / len(parts), chord_tones(p, mode)) for i, p in enumerate(parts)]


def _pattern_tokens(pattern):
    return pattern.replace("|", " ").split()


def arrange(tr):
    mode = tr.mode_steps
    beat = 60.0 / tr.bpm
    bar = beat * tr.beats
    tune_a, steps_a = parse_tune(tr.a[1], mode)
    tune_b, steps_b = parse_tune(tr.b[1], mode)
    per_bar = tr.beats * tr.sub
    for label, steps, chords in (("A", steps_a, tr.a[0]), ("B", steps_b, tr.b[0])):
        if steps != per_bar * len(chords):
            raise ValueError("%s %s: tune has %d steps for %d bars" % (tr.name, label, steps, len(chords)))

    sections = []
    for name in tr.form:
        if name == "intro":
            chords = list(tr.a[0][: tr.intro_bars])
            sections.append((name, chords, None))
        elif name in ("A", "A2"):
            sections.append((name, list(tr.a[0]), tune_a))
        elif name in ("B", "B2"):
            sections.append((name, list(tr.b[0]), tune_b))
        elif name == "outro":
            sections.append((name, list(tr.outro), None))
    events = {"lead": [], "lead2": [], "pad": [], "arp": [], "bass": [], "drums": []}
    r = rng()
    t0 = 0.0
    prev_voicing = None
    sustained = {}
    for name, chords, tune in sections:
        quiet = name in tr.quiet_in
        for bi, entry in enumerate(chords):
            bar_start = t0 + bi * bar
            for frac, length, tones in _bar_chords(entry, mode):
                start = bar_start + frac * bar
                dur = length * bar
                voicing = voice_chord(tones, tr.key, prev_voicing, low=tr.pad_low)
                prev_voicing = voicing
                held = dur if name != "outro" else dur * 1.6
                for m in voicing:
                    open_note = sustained.get(m)
                    if open_note is not None and abs(open_note[0] + open_note[1] - start) < 1e-6 and name != "outro":
                        open_note[1] += held  # same note again: tie it instead of re-bowing
                    else:
                        open_note = [start, held, m, 0.55 if name == "intro" else 0.65]
                        events["pad"].append(open_note)
                        sustained[m] = open_note
                # broken chords
                if tr.arp and name != "outro":
                    toks = _pattern_tokens(tr.arp)
                    step = beat / tr.arp_sub
                    count = int(round(dur / step))
                    first = int(round(frac * tr.beats * tr.arp_sub))
                    last = None
                    for i in range(count):
                        tok = toks[(first + i) % len(toks)]
                        when = start + i * step
                        pos = (when - bar_start) / beat
                        when += _swing(pos, tr.swing) * beat
                        if tok == "-":
                            if last is not None:
                                last[1] += step
                            continue
                        if tok == ".":
                            last = None
                            continue
                        vel = (0.75 if i % tr.arp_sub == 0 else 0.6) * (0.7 if quiet else 1.0)
                        group = tok.split("+")
                        for one in group:
                            idx = int(one.rstrip("'"))
                            up = one.count("'")
                            n = voicing[idx % len(voicing)] + 12 * (idx // len(voicing) + up)
                            last = [when, step, n, vel / (1.0 + 0.35 * (len(group) - 1))]
                            events["arp"].append(last)
                # bass line
                if tr.bass and name == "outro":
                    root = tr.key + tones[0]
                    while root >= 48:
                        root -= 12
                    while root < 36:
                        root += 12
                    events["bass"].append([start, dur * 1.5, root, 0.8])
                elif tr.bass and name != "intro":
                    toks = _pattern_tokens(tr.bass)
                    step = beat / tr.bass_sub
                    count = int(round(dur / step))
                    first = int(round(frac * tr.beats * tr.bass_sub))
                    root = tr.key + tones[0]
                    while root >= 48:
                        root -= 12
                    while root < 36:
                        root += 12
                    last = None
                    for i in range(count):
                        tok = toks[(first + i) % len(toks)]
                        when = start + i * step
                        if tok == "-":
                            if last is not None:
                                last[1] += step
                            continue
                        if tok == ".":
                            last = None
                            continue
                        n = {"R": root, "8": root + 12, "5": root + (tones[2] - tones[0]),
                             "3": root + (tones[1] - tones[0]),
                             "7": root + ((tones[3] - tones[0]) if len(tones) > 3 else 12),
                             "r": root - 12 if root - 12 >= 28 else root}[tok]
                        last = [when, step, n, 0.85 if i == 0 else 0.7]
                        events["bass"].append(last)
            # drums, one bar at a time
            if tr.drums and name not in ("intro", "outro") and not quiet:
                for kit, pattern in tr.drums.items():
                    if kit == "fill":
                        continue
                    use = pattern
                    if bi == len(chords) - 1 and "fill" in tr.drums and kit in tr.drums["fill"]:
                        use = tr.drums["fill"][kit]
                    step = beat / tr.drum_sub
                    for i, ch in enumerate(use.replace(" ", "").replace("|", "")):
                        if ch == ".":
                            continue
                        when = bar_start + i * step
                        when += _swing((i * step) / beat, tr.swing) * beat
                        vel = {"x": 0.7, "X": 1.0, "o": 0.35}[ch]
                        events["drums"].append((when, kit, vel))
        # the tune
        if tune is not None:
            step = beat / tr.sub
            for s, length, semis in tune:
                when = t0 + s * step
                pos = (s % per_bar) / tr.sub
                when += _swing(pos, tr.swing) * beat
                accent = 1.0 if s % per_bar == 0 else 0.88
                midi = tr.key + 12 + semis
                if name in ("A2", "B2") and tr.lead2:
                    events["lead2"].append((when, length * step * 0.95, midi + 12 * tr.lead2_octave, accent))
                    events["lead"].append((when, length * step * 0.95, midi + 12 * tr.lead_octave, accent * 0.7))
                else:
                    events["lead"].append((when, length * step * 0.95, midi + 12 * tr.lead_octave, accent))
        if name == "outro" and tr.final_note is not None:
            semis = parse_tune(tr.final_note, mode)[0][0][2]
            events["lead"].append((t0, bar * 1.4, tr.key + 12 + semis + 12 * tr.lead_octave, 0.8))
        t0 += len(chords) * bar
    return events, t0


# ---------------------------------------------------------------- ambience

def amb_wind(total, tr):
    x = noise(total)
    out = np.zeros(len(x))
    t = axis(total)
    for lo, hi, rate, ph in ((250, 600, 0.07, 0.0), (500, 1300, 0.05, 2.0), (900, 2400, 0.09, 4.0)):
        out += bandpass(x, lo, hi) * (0.5 + 0.5 * np.sin(2 * np.pi * rate * t + ph))
    return lowpass(out, 1800) * 0.03


def amb_drips(total, tr):
    out = np.zeros(n_of(total + 1))
    when = 1.0
    while when < total:
        f = 1300 + 1500 * rng().random()
        d = sine(glide(f, f * 0.55, 0.06), 0.12) * decay(0.12, 0.03) * (0.06 + 0.06 * rng().random())
        j = n_of(when)
        out[j: j + len(d)] += d
        when += 0.6 + 2.2 * rng().random()
    return out


def amb_birds(total, tr):
    out = np.zeros(n_of(total + 1))
    when = 2.0
    while when < total - 1:
        for k in range(2 + int(rng().random() * 3)):
            f = 2800 + 900 * rng().random()
            c = sine(glide(f, f * (1.2 + 0.3 * rng().random()), 0.06), 0.08) * decay(0.08, 0.035) * 0.035
            j = n_of(when + 0.11 * k)
            out[j: j + len(c)] += c
        when += 3.0 + 5.0 * rng().random()
    return out


def amb_crackle(total, tr):
    x = highpass(noise(total), 1500) * (rng().random(n_of(total)) > 0.996) * 0.5
    return lowpass(x, 6000) + lowpass(noise(total), 300) * 0.03


def amb_shimmer(total, tr):
    out = np.zeros(n_of(total + 2))
    when = 1.0
    picks = [scale_pitch(tr.mode_steps, d) for d in (1, 2, 3, 5)]
    while when < total:
        f = hz(tr.key + 36 + picks[int(rng().random() * len(picks))] + 12 * int(rng().random() * 2))
        c = v_glass(f, 0.3, 0.05)
        j = n_of(when)
        out[j: j + len(c)] += c
        when += 0.8 + 1.8 * rng().random()
    return out


AMBIENCE = {"wind": amb_wind, "drips": amb_drips, "birds": amb_birds, "crackle": amb_crackle,
            "shimmer": amb_shimmer}

GAINS = {"lead": 0.42, "lead2": 0.36, "pad": 0.17, "arp": 0.2, "bass": 0.36, "drums": 0.42}
SENDS = {"lead": 0.32, "lead2": 0.32, "pad": 0.55, "arp": 0.4, "bass": 0.05, "drums": 0.14}


def render(tr, seed):
    reseed(seed)
    events, total = arrange(tr)
    tail = 3.0
    n = n_of(total + tail)
    dry = np.zeros(n)
    send = np.zeros(n)
    voices = {"lead": tr.lead, "lead2": tr.lead2, "pad": tr.pad, "arp": tr.arp_voice, "bass": tr.bass_voice}
    r = rng()
    for part, notes in events.items():
        buf = np.zeros(n)
        if part == "drums":
            for when, kit, vel in notes:
                vel *= 1.0 + 0.08 * (r.random() - 0.5)
                when += r.normal(0, 0.003)
                buf = mix_into(buf, DRUMS[kit](vel), max(0, n_of(when)))
        else:
            name = voices.get(part)
            if not name:
                continue
            fn = VOICES[name]
            for when, length, midi, vel in notes:
                vel = vel * (1.0 + 0.1 * (r.random() - 0.5))
                when = max(0.0, when + r.normal(0, 0.004))
                buf = mix_into(buf, fn(float(hz(midi)), max(0.05, length), vel), n_of(when))
        buf = buf[:n] if len(buf) >= n else np.concatenate([buf, np.zeros(n - len(buf))])
        dry += buf * GAINS[part]
        send += buf * GAINS[part] * SENDS[part]
    for name in tr.extras:
        a = AMBIENCE[name](total, tr)[:n]
        dry[: len(a)] += a
        send[: len(a)] += a * 0.5
    wet = reverb(send, tr.room, 1.0, 0.45)[:n]
    out = dry + wet * tr.wet * 2.0
    out = highpass(out, 35.0)
    out = fade_out(out[: n_of(total + tail)], tail)
    rms = np.sqrt(np.mean(out[n_of(2): n_of(max(3, total - 2))] ** 2)) + 1e-9
    out *= (0.13 * tr.loud) / rms
    return limit(out, 0.96, 0.72)
