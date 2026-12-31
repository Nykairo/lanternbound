"""What an isle sounds like when nobody is doing anything: a bird somewhere, a drop in a cave, the mill at work.

Short pieces, played now and then and never on top of each other, so there is no loop to get tired of.
Same palette as sfx.py, which imports this at the bottom.
"""
import numpy as np

from synth import (RATE, at, bandpass, decay, env, glide, highpass, layer, lowpass, noise, n_of, pulse, reverb, rng, saw, sine, triangle, vibrato)
from sfx import bell, chime, click, knock, rumble, sound, thump


def _swell(dur, up=0.35):
    return env(dur, [(0, 0), (dur * up, 1), (dur, 0)])


def _slow(dur, rate):
    """Something that wanders between 0 and 1 about rate times a second."""
    x = lowpass(rng().standard_normal(n_of(dur) + RATE), rate)[RATE:]
    x = x / (np.abs(x).max() + 1e-9)
    return 0.5 + 0.5 * x


def _chirp(f0, f1, d, level=1.0):
    return sine(glide(f0, f1, d), d) * env(d, [(0, 0), (d * 0.25, 1), (d * 0.7, 0.7), (d, 0)]) * level


@sound("amb_birds")
def _birds():
    """One small bird, pleased with itself, a few trees away."""
    out = []
    t = 0.0
    for f0, f1, d in ((2600, 3300, 0.09), (3300, 2900, 0.07), (2500, 3500, 0.12), (3400, 3400, 0.05), (3400, 3400, 0.05), (3000, 2300, 0.16)):
        out.append(at(_chirp(f0, f1, d), t))
        t += d + 0.06
    return reverb(layer(*out), 1.4, 0.27)


@sound("amb_birds_far")
def _birds_far():
    """Two of them, who have been having this conversation all morning."""
    out = []
    for i, base in enumerate((2100, 2100, 1700)):
        out.append(at(_chirp(base, base * 0.98, 0.13, 0.9), i * 0.2))
    for i, base in enumerate((2900, 3200, 2900, 3200)):
        out.append(at(_chirp(base, base * 1.05, 0.06, 0.35), 1.05 + i * 0.1))
    return lowpass(reverb(layer(*out), 1.8, 0.42), 5200)


@sound("amb_wind")
def _wind():
    d = 4.6
    body = bandpass(noise(d), 140, 620) * (0.5 + 0.5 * _slow(d, 0.9))
    whistle = bandpass(noise(d), 780, 900, 2) * _slow(d, 1.4) * 0.5
    return layer(body, whistle) * _swell(d, 0.45)


@sound("amb_leaves")
def _leaves():
    d = 3.0
    grain = 0.25 + 0.75 * _slow(d, 11) ** 2
    return bandpass(noise(d), 1500, 6500) * grain * _swell(d, 0.4)


@sound("amb_crickets")
def _crickets():
    d = 2.6
    n = np.arange(n_of(d)) / float(RATE)
    out = np.zeros(n_of(d))
    for f, rate, train, start, level in ((4350, 31, 2.1, 0.0, 1.0), (4720, 27, 1.7, 0.22, 0.45)):
        beat = (np.sin(2 * np.pi * rate * n) > 0.1).astype(float)
        calls = ((n + start) * train % 1 < 0.55).astype(float)
        out += np.sin(2 * np.pi * f * n) * lowpass(beat * calls, 160) * level
    return reverb(out * _swell(d, 0.3), 0.6, 0.2)


@sound("amb_frogs")
def _frogs():
    out = []
    for t, f, level in ((0.0, 168, 1.0), (0.32, 160, 0.8), (0.95, 118, 0.55), (1.3, 122, 0.5)):
        d = 0.19
        n = np.arange(n_of(d)) / float(RATE)
        gate = lowpass(0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 37 * n)), 280)
        src = gate * (pulse(np.full(n_of(d), f), d, 0.22) * 0.7 + saw(np.full(n_of(d), f * 2.0), d) * 0.3)
        out.append(at((bandpass(src, 400, 860) + 0.4 * bandpass(src, 1100, 1700)) * env(d, [(0, 0), (0.03, 1), (0.13, 0.8), (d, 0)]) * level, t))
    return lowpass(reverb(layer(*out), 1.1, 0.4), 3600)


@sound("amb_drip")
def _drip():
    """A drop, and the size of the cave it falls in."""
    d = 0.09
    drop = sine(glide(780, 1650, d, 0.6), d) * decay(d, 0.028)
    return reverb(layer(drop, at(drop * 0.35, 0.31)), 2.4, 0.6, 0.7)


@sound("amb_cave")
def _cave():
    d = 4.4
    air = bandpass(noise(d), 70, 260) * (0.5 + 0.5 * _slow(d, 0.7)) * _swell(d, 0.45)
    pebbles = layer(at(knock(520, 0.05) * 0.16, 2.1), at(knock(700, 0.04) * 0.1, 2.24), at(knock(610, 0.04) * 0.07, 2.31))
    return reverb(layer(air, pebbles), 2.4, 0.4, 0.3)


@sound("amb_crowd")
def _crowd():
    """Everybody talking and nobody saying anything in particular."""
    d = 3.8
    out = np.zeros(n_of(d))
    r = rng()
    for k in range(7):
        f0 = r.uniform(105, 250)
        talk = saw(vibrato(np.full(n_of(d), f0) * (1 + 0.12 * (_slow(d, 2.5) - 0.5)), d, 3.1 + k * 0.3, 0.02, 0.0), d)
        says = lowpass((_slow(d, 6) > 0.47).astype(float), 14)
        lo = r.uniform(320, 620)
        out += (bandpass(talk, lo, lo * 1.5) + 0.45 * bandpass(talk, lo * 2.6, lo * 3.4)) * says * r.uniform(0.4, 1.0)
    return lowpass(reverb(out * _swell(d, 0.4), 1.2, 0.5), 2600)


@sound("amb_machine")
def _machine():
    """One turn of something large that has been oiled this morning."""
    out = []
    for i in range(4):
        t = i * 0.62
        out.append(at(layer(thump(95, 60, 0.2, 0.07), knock(260 + 40 * (i % 2), 0.08) * 0.5), t))
        hiss = highpass(noise(0.3), 2400) * env(0.3, [(0, 0), (0.05, 0.4), (0.3, 0)])
        out.append(at(hiss * 0.35, t + 0.3))
    hum = lowpass(saw(np.full(n_of(2.8), 58.0), 2.8), 240) * _swell(2.8, 0.3) * 0.35
    return reverb(layer(*out, hum), 1.0, 0.3)


@sound("amb_water")
def _water():
    d = 3.6
    lap = bandpass(noise(d), 260, 1300) * _slow(d, 1.6) ** 1.5
    r = rng()
    blobs = [at(sine(glide(f, f * 1.5, 0.05), 0.05) * decay(0.05, 0.016) * 0.35, t) for f, t in zip(r.uniform(380, 760, 7), np.sort(r.uniform(0.4, 3.1, 7)))]
    return reverb(layer(lap * _swell(d, 0.4), *blobs), 0.8, 0.25)


@sound("amb_lava")
def _lava():
    r = rng()
    out = [bandpass(noise(2.4), 60, 210) * _swell(2.4, 0.4) * 0.7]
    for t in (0.2, 0.55, 0.7, 1.2, 1.65):
        f = r.uniform(70, 130)
        out.append(at(sine(glide(f, f * 1.9, 0.12), 0.12) * decay(0.12, 0.045), t))
    return reverb(layer(*out), 0.7, 0.25, 0.3)


@sound("amb_bell")
def _bell_far():
    """A bell on another isle. The wind brings half of it."""
    return lowpass(reverb(layer(bell(392, 2.6, 0.9), at(bell(330, 2.6, 0.9) * 0.6, 1.0)), 2.6, 0.7), 1900)


@sound("amb_owl")
def _owl():
    def hoo(f, d):
        return (sine(vibrato(glide(f * 1.03, f, d), d, 6, 0.008, 0.05), d) + 0.15 * triangle(np.full(n_of(d), f * 2.0), d)) * env(d, [(0, 0), (0.06, 1), (d * 0.7, 0.8), (d, 0)])
    return lowpass(reverb(layer(hoo(410, 0.28), at(hoo(400, 0.12) * 0.7, 0.5), at(hoo(385, 0.5), 0.68)), 2.2, 0.55), 2200)


@sound("amb_paper")
def _paper():
    """Pages that turn themselves."""
    out = []
    for t, d, level in ((0.0, 0.34, 1.0), (0.42, 0.26, 0.6), (1.1, 0.3, 0.8)):
        out.append(at(bandpass(noise(d), 1400, 7000) * _swell(d, 0.65) * (0.4 + 0.6 * _slow(d, 30)) * level, t))
        out.append(at(click(0.01, 900, 3500) * 0.25 * level, t + d * 0.9))
    return reverb(layer(*out), 0.9, 0.25)


@sound("amb_ice")
def _ice():
    """A frozen lake moving a little in its sleep: the high notes get there first."""
    d = 1.1
    crack = sine(glide(1900, 90, d, 0.28), d) * decay(d, 0.3)
    return reverb(layer(crack, at(sine(glide(1300, 70, d, 0.25), d) * decay(d, 0.22) * 0.5, 0.55)), 2.4, 0.5, 0.4)


@sound("amb_glass")
def _glass():
    """Light on something very thin."""
    r = rng()
    out = [at(chime(f, 1.4, 0.5, 0.8) * g, t) for f, t, g in ((1568, 0.0, 0.7), (2093, 0.34, 0.5), (1760, 0.9, 0.55), (2637, 1.3, 0.3))]
    return reverb(layer(*out, bandpass(noise(2.4), 5200, 7600) * _swell(2.4) * 0.03 * r.uniform(0.9, 1.1)), 2.6, 0.6)


@sound("amb_ticks")
def _ticks():
    """A clock that isn't sure: on, and on, and then a few back."""
    def tick(f):
        return layer(click(0.008, 1800, 5200), knock(f, 0.05) * 0.6)
    parts = [at(tick(900 if i % 2 else 760), i * 0.25) for i in range(5)]
    back = tick(830)[::-1]
    parts += [at(back * 0.7, 1.45 + i * 0.12) for i in range(4)]
    return reverb(layer(*parts), 1.3, 0.35)


@sound("amb_sleeper")
def _sleeper():
    """Something the size of a village breathes in, and after a while it breathes out."""
    d = 2.1
    a = bandpass(noise(d), 90, 330) * env(d, [(0, 0), (1.3, 1), (d, 0)])
    b = bandpass(noise(2.4), 60, 220) * env(2.4, [(0, 0), (0.5, 1), (2.4, 0)])
    song = sine(vibrato(glide(98, 82, 2.4), 2.4, 4, 0.012, 0.1), 2.4) * _swell(2.4, 0.3) * 0.35
    return reverb(layer(a, at(b, 2.2), at(song, 2.3)), 2.0, 0.4, 0.3)


@sound("amb_hearth")
def _hearth():
    """A fire that has nowhere else to be."""
    d = 3.4
    r = rng()
    glow = bandpass(noise(d), 90, 420) * (0.5 + 0.5 * _slow(d, 5)) * _swell(d, 0.3) * 0.5
    out = [glow]
    for t in np.sort(r.uniform(0.15, 3.1, 17)):
        out.append(at(click(0.006 + r.uniform(0, 0.008), 900, 5200) * r.uniform(0.2, 1.0), float(t)))
    return reverb(layer(*out), 0.4, 0.15)
