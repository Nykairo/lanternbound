"""Sounds for the long stories: a goose, a gate, an anvil that knows a tune, and a kettle.

Same palette as sfx.py, which imports this at the bottom so the recipes land in the same RECIPES table.
"""
import numpy as np

from synth import (RATE, at, bandpass, decay, env, glide, highpass, hz, layer, lowpass, noise, n_of, pulse, reverb, rng, saw, sine,
                   triangle, vibrato)
from sfx import _clang, bell, chime, click, knock, rumble, sound, sparkle, thump, whoosh


def _reed(f, dur, shape, nose=(950, 1900, 3100), rough=0.03):
    """A goose, near enough: something buzzy squeezed through a nose."""
    f = np.asarray(f)
    f = f * (1 + rough * np.sin(2 * np.pi * 47 * np.arange(len(f)) / float(RATE)))
    src = 0.8 * saw(f, dur) + 0.5 * pulse(f, dur, 0.18)
    out = np.zeros(len(src))
    for i, n in enumerate(nose):
        out += bandpass(src, n * 0.78, n * 1.28) * (1.0, 0.55, 0.22)[i]
    return out * env(dur, shape)


@sound("honk")
def _honk():
    """Honk. It breaks upwards in the middle, as if the goose were surprised at itself."""
    a = _reed(np.concatenate([glide(360, 385, 0.07), glide(560, 500, 0.13)])[: n_of(0.2)], 0.2, [(0, 0), (0.012, 0.8), (0.07, 0.6), (0.085, 1), (0.2, 0)])
    b = _reed(np.concatenate([glide(380, 395, 0.05), glide(540, 440, 0.17)])[: n_of(0.22)], 0.22, [(0, 0), (0.01, 0.7), (0.05, 0.5), (0.06, 1), (0.15, 0.7), (0.22, 0)])
    return reverb(layer(a, at(b, 0.24)), 0.7, 0.14)


@sound("blip_goose")
def _blip_goose():
    d = 0.052
    return _reed(glide(430, 390, d), d, [(0, 0), (0.004, 1), (0.03, 0.7), (d, 0)]) * 0.4


@sound("letterbox")
def _letterbox():
    """Paper going in, and the little brass flap falling shut behind it."""
    paper = highpass(noise(0.12), 2500) * env(0.12, [(0, 0), (0.04, 0.5), (0.12, 0)])
    flap = layer(_clang(1350, 0.3, 0.5) * 0.5, knock(420, 0.1) * 0.8, at(_clang(1290, 0.25, 0.4) * 0.22, 0.07))
    return reverb(layer(paper, at(flap, 0.09)), 0.5, 0.12)


@sound("bump")
def _bump():
    """Running into somebody soft: a thump and all the air going out of a coat."""
    puff = bandpass(noise(0.22), 500, 2400) * env(0.22, [(0, 0), (0.015, 1), (0.22, 0)])
    return layer(thump(190, 70, 0.22, 0.07), puff * 0.4, click(0.01, 900, 3000) * 0.4)


@sound("letter_open")
def _letter_open():
    """A seal cracks, and an old letter is unfolded, once and then again."""
    out = [click(0.012, 1200, 5200) * 0.9, at(knock(900, 0.05) * 0.4, 0.004)]
    r = rng()
    for start, long, level in ((0.1, 0.26, 0.6), (0.42, 0.2, 0.45)):
        crackle = highpass(noise(long), 1800) * (0.35 + 0.65 * (lowpass(np.abs(r.standard_normal(n_of(long))), 60) > 0.78))
        out.append(at(crackle * env(long, [(0, 0), (long * 0.3, 1), (long, 0)]) * level, start))
    return reverb(layer(*out), 0.5, 0.1)


@sound("anvil_note")
def _anvil_note():
    """An anvil that somebody has tuned: the blow, and then a long clear A."""
    body = sine(440, 2.2) * decay(2.2, 0.7) + 0.35 * sine(880.8, 2.2) * decay(2.2, 0.45) + 0.16 * sine(1321.5, 2.2) * decay(2.2, 0.28)
    strike = _clang(1760, 0.5, 0.9) * 0.3 + layer(click(0.01, 2000, 8000) * 0.5, np.zeros(n_of(0.5)))[: n_of(0.5)]
    return reverb(layer(body * 0.8, strike), 2.4, 0.3)


@sound("gate_squeak")
def _gate_squeak():
    """Eee-urk. Then it swings back, and says it again. Exactly the same."""
    def eee(up):
        d = 0.42
        f = np.concatenate([glide(820, 1290, d * 0.6), glide(1290, 760, d * 0.4)])[: n_of(d)] * up
        stick = 0.6 + 0.4 * np.sign(np.sin(2 * np.pi * 63 * np.arange(len(f)) / float(RATE)))
        x = bandpass(saw(f, d), 1400, 4200) + 0.4 * sine(f * 2, d)
        return x * stick * env(d, [(0, 0), (0.06, 0.7), (0.22, 1), (0.34, 0.6), (d, 0)])

    def urk():
        d = 0.16
        return bandpass(saw(glide(520, 300, d), d), 600, 2200) * env(d, [(0, 0), (0.01, 1), (d, 0)])
    one = layer(eee(1.0), at(urk() * 0.9, 0.44), at(knock(150, 0.12) * 0.5, 0.6))
    return reverb(layer(one, at(one * 0.85, 0.95)), 0.6, 0.1)


@sound("kettle")
def _kettle():
    """It starts to sing, and then it means it."""
    d = 2.4
    f = glide(900, 2350, d, 0.45)
    steam = bandpass(noise(d), 2600, 7000) * env(d, [(0, 0.1), (1.2, 0.5), (d, 0)])
    song = (sine(vibrato(f, d, 6.5, 0.012), d) + 0.3 * sine(f * 1.5, d)) * env(d, [(0, 0), (0.5, 0.2), (1.5, 0.9), (2.0, 1), (d, 0)])
    rattle = np.zeros(n_of(d))
    r = rng()
    for _ in range(16):
        k = n_of(r.random() * 1.8)
        j = knock(1900 + r.random() * 700, 0.03) * 0.2
        rattle[k: k + len(j)] += j[: len(rattle) - k]
    return reverb(layer(steam * 0.35, song * 0.4, rattle), 1.0, 0.18)


@sound("row")
def _row():
    """Two strokes, and the lamp on its hook."""
    def stroke():
        dip = bandpass(noise(0.5), 350, 1500) * env(0.5, [(0, 0), (0.05, 1), (0.2, 0.5), (0.5, 0)])
        creak = bandpass(saw(glide(150, 118, 0.4), 0.4), 380, 1200) * env(0.4, [(0, 0), (0.1, 0.6), (0.4, 0)])
        drops = sparkle(0.6, 6, 900, 2200, 0.05, 0.25)
        return layer(dip, creak * 0.3, at(drops * 0.2, 0.2))
    return reverb(layer(stroke(), at(stroke() * 0.9, 1.05), at(_clang(2100, 0.3, 0.3) * 0.08, 0.7)), 1.4, 0.25)


@sound("colour")
def _colour():
    """The colour coming back: everything that was one note finds out it's a chord."""
    d = 3.2
    parts = [whoosh(2.2, 300, 5200, peak_at=0.8, q=0.8) * 0.35]
    for i, m in enumerate((55, 62, 67, 71, 74, 79, 83)):
        start = 0.16 * i
        long = d - start
        parts.append(at(sine(hz(m), long) * env(long, [(0, 0), (0.25, 0.6), (long * 0.6, 0.45), (long, 0)]) * 0.3, start))
        parts.append(at(chime(hz(m + 12), 1.1, 0.4) * 0.3, start + 0.1))
    parts.append(at(sparkle(1.8, 18, 1800, 5200, 0.12) * 0.35, 1.0))
    return reverb(layer(*parts), 2.8, 0.4)


@sound("forget")
def _forget():
    """You were going to say something. It's gone."""
    d = 1.3
    breath = whoosh(d, 2600, 260, peak_at=0.7, q=1.1) * 0.7
    word = sum(sine(glide(f, f * 0.93, d), d) for f in (311, 370, 415)) * env(d, [(0, 0), (0.6, 0.4), (1.05, 0.7), (1.1, 0), (d, 0)])
    return reverb(layer(breath, word * 0.25), 2.2, 0.4)


@sound("name_called")
def _name_called():
    """A whole village shouting one word: too many voices to make it out, and you know what it was."""
    d = 0.75
    out = np.zeros(n_of(d + 0.2))
    r = rng()
    for i in range(9):
        f0 = 150 * 2 ** (r.random() * 1.5)
        f = np.concatenate([glide(f0, f0 * 1.22, d * 0.35), glide(f0 * 1.22, f0 * 0.9, d * 0.65)])[: n_of(d)]
        src = saw(f, d) + 0.3 * noise(d)[: len(f)]
        v = bandpass(src, 560, 900) + 0.7 * bandpass(src, 1050, 1500) + 0.25 * bandpass(src, 2300, 2900)
        k = n_of(r.random() * 0.09)
        out[k: k + len(v)] += v * env(d, [(0, 0), (0.05, 1), (0.4, 0.8), (d, 0)]) * (0.5 + 0.5 * r.random())
    return reverb(out, 1.6, 0.3)


@sound("bees")
def _bees():
    """All of them, all at once, and in a very good mood."""
    d = 2.6
    t = np.arange(n_of(d)) / float(RATE)
    out = np.zeros(len(t))
    r = rng()
    for i in range(14):
        f = 190 + r.random() * 90
        wob = 1 + 0.03 * np.sin(2 * np.pi * (2 + r.random() * 5) * t + r.random() * 6)
        out += saw(f * wob, d)[: len(t)] * (0.4 + 0.6 * np.abs(np.sin(np.pi * (0.2 + r.random() * 0.5) * t + r.random() * 6)))
    out = bandpass(out, 180, 1500)
    return reverb(out * env(d, [(0, 0), (0.7, 0.8), (1.6, 1), (d, 0)]), 1.2, 0.15)


@sound("gust")
def _gust():
    """The wind gets up."""
    return reverb(layer(whoosh(1.9, 260, 1900, peak_at=0.45, q=0.8), at(whoosh(1.0, 700, 3000, peak_at=0.4, q=1.4) * 0.4, 0.5)), 1.4, 0.2)


@sound("knocker")
def _knocker():
    """Three knocks on a front door that isn't there any more."""
    one = layer(_clang(620, 0.4, 0.6) * 0.35, knock(140, 0.2), thump(120, 60, 0.18, 0.06) * 0.7)
    return reverb(layer(one, at(one * 0.95, 0.34), at(one, 0.68)), 1.1, 0.22)


@sound("last_grey_wake")
def _last_grey_wake():
    """It doesn't roar. It's what a room sounds like when somebody has just stopped talking."""
    d = 2.8
    hum = sum(sine(glide(f, f * 0.97, d), d) for f in (98, 103.8, 147, 155.6)) * env(d, [(0, 0), (1.4, 1), (2.5, 0.8), (d, 0)])
    back = whoosh(d, 220, 3200, peak_at=0.92, q=0.9)
    return reverb(layer(hum * 0.3, back * 0.6, rumble(d, 34) * 0.35), 3.0, 0.4)


@sound("snore")
def _snore():
    """Dunstan, asleep on a cart, as advertised."""
    d = 1.5
    drag = bandpass(noise(0.8), 220, 1100) * (0.55 + 0.45 * np.sin(2 * np.pi * 27 * np.arange(n_of(0.8)) / float(RATE))) * env(0.8, [(0, 0), (0.5, 1), (0.8, 0)])
    puff = whoosh(0.6, 900, 300, peak_at=0.2, q=0.9) * 0.45
    whistle = sine(glide(1400, 1150, 0.5), 0.5) * env(0.5, [(0, 0), (0.1, 0.25), (0.5, 0)])
    return reverb(layer(drag, at(puff, 0.9), at(whistle * 0.3, 0.95)), 0.8, 0.15)[: n_of(d + 0.6)]


@sound("boo")
def _boo():
    """Boo. By a scarecrow, who means it: hollow, a bit too long, and with straw in it."""
    d = 0.75
    f = np.concatenate([glide(118, 172, 0.12), glide(172, 96, d - 0.12)])[: n_of(d)] * (1 + 0.02 * np.sin(2 * np.pi * 6 * np.arange(n_of(d)) / float(RATE)))
    src = saw(f, d) * 0.7 + pulse(f, d, 0.3) * 0.4
    vowel = bandpass(src, 230, 420) + 0.55 * bandpass(src, 620, 980) + 0.12 * bandpass(src, 2100, 2600)
    voice = vowel * env(d, [(0, 0), (0.03, 1), (0.25, 0.9), (d, 0)])
    straw = highpass(noise(0.5), 3200) * (0.3 + 0.7 * (lowpass(np.abs(rng().standard_normal(n_of(0.5))), 70) > 0.8)) * env(0.5, [(0, 0), (0.05, 1), (0.5, 0)])
    return reverb(layer(voice, straw * 0.25, thump(120, 50, 0.3, 0.1) * 0.7), 1.2, 0.22)


@sound("whale")
def _whale():
    """Lull sings one note. It starts somewhere under your feet and ends somewhere over your head."""
    t = 4.2
    f = np.concatenate([glide(58, 74, 1.1), glide(74, 71, 1.2), glide(71, 112, 0.9, 1.4), glide(112, 104, 1.0)])[: n_of(t)]
    f = vibrato(f, len(f) / float(RATE), 3.1, 0.012, 0.6)
    shape = [(0, 0), (0.5, 0.7), (1.6, 1), (2.9, 0.95), (3.5, 0.6), (t, 0)]
    low = (sine(f, t) + 0.55 * triangle(f * 2, t) + 0.16 * sine(f * 3.01, t)) * env(t, shape)
    voice = bandpass(saw(f * 4, t), 260, 900) * env(t, [(0, 0), (1.3, 0.2), (2.3, 1), (3.0, 0.8), (t, 0)])
    far = sine(np.concatenate([glide(420, 560, 0.5), glide(560, 390, 0.7)])[: n_of(1.2)], 1.2) * env(1.2, [(0, 0), (0.4, 1), (1.2, 0)])
    lights = sparkle(1.8, 12, 1400, 4200) * 0.16
    return reverb(layer(low * 0.7, voice * 0.22, at(far * 0.1, 2.6), at(lights, 2.2)), 3.4, 0.42)


@sound("humming")
def _humming():
    """A whole town humming in its sleep, one note, somewhere under the floor. Mmmm."""
    t = 3.4
    out = np.zeros(n_of(t))
    for i, (m, level) in enumerate(((45, 0.5), (45.12, 0.45), (52, 0.3), (57, 0.22), (57.1, 0.18))):
        f = vibrato(np.full(n_of(t), hz(m)), t, 4.2 + i * 0.35, 0.009, 0.3)
        mouth = bandpass(saw(f, t), 180, 620) + 0.5 * sine(f, t)
        out += mouth * env(t, [(0, 0), (0.7 + i * 0.08, 1), (2.3, 0.9), (t, 0)]) * level
    return reverb(lowpass(out, 900) * 0.55, 2.6, 0.34)


# --- everything that runs away when you come too close -----------------------------------------------------

@sound("wild_flutter")
def _wild_flutter():
    """A small bird deciding to be somewhere else."""
    out = []
    for i in range(7):
        d = 0.05
        out.append(at(bandpass(noise(d), 700 + i * 60, 3800) * env(d, [(0, 0), (0.012, 1), (d, 0)]) * (0.9 - i * 0.1), i * 0.052 + 0.004 * (i % 2)))
    chirp = sine(glide(3100, 4300, 0.05), 0.05) * env(0.05, [(0, 0), (0.01, 1), (0.05, 0)])
    return reverb(layer(*out, chirp * 0.25, at(chirp * 0.2, 0.09)), 0.4, 0.1)


@sound("wild_cluck")
def _wild_cluck():
    parts = []
    for i, (f, d) in enumerate(((520, 0.045), (560, 0.045), (780, 0.12))):
        x = _reed(glide(f, f * (1.35 if i < 2 else 0.8), d), d, [(0, 0), (0.006, 1), (d * 0.5, 0.7), (d, 0)], nose=(1100, 2300, 3400), rough=0.05)
        parts.append(at(x, (0, 0.09, 0.19)[i]))
    return reverb(layer(*parts), 0.35, 0.08)


@sound("wild_croak")
def _wild_croak():
    d = 0.2
    f = glide(150, 118, d)
    gate = 0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 34 * np.arange(n_of(d)) / float(RATE)))
    src = lowpass(gate, 300) * (pulse(f, d, 0.2) * 0.7 + saw(f * 2, d) * 0.3)
    return reverb((bandpass(src, 380, 820) + 0.5 * bandpass(src, 1100, 1700)) * env(d, [(0, 0), (0.02, 1), (0.14, 0.8), (d, 0)]), 0.4, 0.12)


@sound("wild_caw")
def _wild_caw():
    parts = []
    for i in range(2):
        d = 0.19
        x = _reed(np.concatenate([glide(420, 540, 0.05), glide(540, 400, d - 0.05)])[: n_of(d)], d, [(0, 0), (0.015, 1), (0.1, 0.8), (d, 0)], nose=(1200, 1900, 2900), rough=0.12)
        parts.append(at(x * (1 - i * 0.25), i * 0.25))
    return reverb(layer(*parts), 0.8, 0.2)


@sound("wild_squeak")
def _wild_squeak():
    a = sine(glide(2100, 2900, 0.06), 0.06) * env(0.06, [(0, 0), (0.008, 1), (0.06, 0)])
    b = sine(glide(2700, 2200, 0.05), 0.05) * env(0.05, [(0, 0), (0.008, 0.8), (0.05, 0)])
    return reverb(layer(a, at(b, 0.08), at(a * 0.5, 0.15)), 0.3, 0.1)


@sound("wild_baa")
def _wild_baa():
    d = 0.52
    f = vibrato(glide(330, 285, d), d, 11, 0.035, 0.03)
    src = saw(f, d) * 0.7 + pulse(f, d, 0.25) * 0.4
    voice = bandpass(src, 520, 900) + 0.6 * bandpass(src, 1300, 1900) + 0.25 * bandpass(src, 2500, 3200)
    return reverb(voice * env(d, [(0, 0), (0.04, 1), (0.36, 0.8), (d, 0)]), 0.5, 0.12)
