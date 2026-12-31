"""Recipes for every sound effect the game plays.

Each recipe is a small function that returns a mono array. They share one palette so
the game sounds like one place: glass and brass for good news, wood and felt for menus,
breath and grit for fighting. RECIPES maps sound ids to recipes; build.py renders them.
"""
import numpy as np

from synth import (RATE, adsr, at, axis, bandpass, chorus, concat, decay, drive, echo,
                   env, fade_out, fm, glide, highpass, hz, layer, lowpass, n_of, noise,
                   peak, pulse, reverb, rng, saw, sine, sweep_filter, triangle, vibrato)

RECIPES = {}


def sound(*names):
    def wrap(fn):
        for name in names:
            RECIPES[name] = fn
        return fn
    return wrap


# ---------------------------------------------------------------- building blocks

def svf(x, cutoff, q=0.8, mode="band"):
    """Zavalishin's state variable filter with a cutoff that may change every sample."""
    n = len(x)
    fc = np.broadcast_to(np.asarray(cutoff, dtype=float), (n,)) if np.ndim(cutoff) == 0 else cutoff[:n]
    g = np.tan(np.pi * np.clip(fc, 20.0, RATE * 0.45) / RATE)
    k = 1.0 / q
    a1 = 1.0 / (1.0 + g * (g + k))
    a2 = g * a1
    a3 = g * a2
    out = np.empty(n)
    ic1 = ic2 = 0.0
    want = {"low": 0, "band": 1, "high": 2}[mode]
    for i in range(n):
        v3 = x[i] - ic2
        v1 = a1[i] * ic1 + a2[i] * v3
        v2 = ic2 + a2[i] * ic1 + a3[i] * v3
        ic1 = 2.0 * v1 - ic1
        ic2 = 2.0 * v2 - ic2
        if want == 0:
            out[i] = v2
        elif want == 1:
            out[i] = v1
        else:
            out[i] = x[i] - k * v1 - v2
    return out


def chime(f, dur=0.7, tau=0.28, bright=1.0):
    """Glass and little bells: a sine body with a quick inharmonic shimmer on top."""
    body = sine(f, dur) * decay(dur, tau)
    shine = fm(f, dur, 3.5, 1.4 * bright, index_decay=0.05) * decay(dur, tau * 0.45)
    over = sine(f * 2.76, dur) * decay(dur, tau * 0.3) * 0.25 * bright
    return 0.6 * body + 0.3 * shine + over


def bell(f, dur=3.0, tau=1.2, ratio=1.4, index=2.2):
    """A struck bell, the big kind; ratio 1.4 gives the hum-and-strike partials."""
    t = axis(dur)
    a = fm(f, dur, ratio, index, index_decay=tau * 0.35) * np.exp(-t / tau)
    hum = sine(f * 0.5, dur) * np.exp(-t / (tau * 1.6)) * 0.35
    strike = sine(f * 2.0, dur) * np.exp(-t / (tau * 0.25)) * 0.3
    return a + hum + strike


def pluck(f, dur=0.5, tau=0.25, bright=1.0, harmonics=10):
    """Additive plucked string: higher partials fade sooner, like a real one."""
    t = axis(dur)
    out = np.zeros(len(t))
    for k in range(1, harmonics + 1):
        if f * k > RATE * 0.42:
            break
        amp = (bright ** (k - 1)) / k ** 1.1
        out += amp * np.sin(2 * np.pi * f * k * t * (1 + 0.0004 * k * k)) * np.exp(-t * k ** 0.7 / tau)
    click = bandpass(noise(0.006), 1500, 7000) * 0.3
    out[: len(click)] += click
    return out * np.clip(t / 0.002, 0, 1)


def thump(f0=120.0, f1=45.0, dur=0.3, tau=0.12):
    body = sine(glide(f0, f1, 0.08), dur) * decay(dur, tau)
    felt = lowpass(noise(0.02), 1200) * decay(0.02, 0.005)
    return layer(body, felt * 0.6)


def click(dur=0.012, lo=1500.0, hi=6000.0):
    return bandpass(noise(dur), lo, hi) * decay(dur, dur / 3)


def knock(f=220.0, dur=0.12):
    """A knuckle on wood: two damped modes and a little click."""
    t = axis(dur)
    modes = np.sin(2 * np.pi * f * t) * np.exp(-t / 0.03) + 0.6 * np.sin(2 * np.pi * f * 2.3 * t) * np.exp(-t / 0.018)
    return layer(modes, click(0.008, 800, 4000) * 0.7)


def whoosh(dur, lo, hi, peak_at=0.5, q=1.2, level=1.0, down_after=True):
    """Air moving: noise through a band that sweeps up (and back down)."""
    t = np.linspace(0, 1, n_of(dur))
    if down_after:
        shape = np.where(t < peak_at, t / peak_at, 1 - (t - peak_at) / (1 - peak_at + 1e-9))
    else:
        shape = t
    cutoff = lo * (hi / lo) ** np.clip(shape, 0, 1)
    amp = np.sin(np.pi * np.clip(t, 0, 1)) ** 1.5
    return svf(noise(dur), cutoff, q, "band") * amp * level


def rumble(dur, f=50.0, tau=None):
    tau = tau or dur / 3
    x = lowpass(noise(dur), 160.0, order=4) * 3.0 + 0.4 * sine(f, dur)
    return x * decay(dur, tau, attack=0.05)


def sparkle(dur=0.8, count=7, lo=1800.0, hi=4200.0, tau=0.12, start=0.0):
    out = np.zeros(n_of(dur + 0.4))
    r = rng()
    for i in range(count):
        when = start + r.random() * (dur - start)
        f = lo * (hi / lo) ** r.random()
        c = chime(f, 0.35, tau, bright=0.6) * (0.4 + 0.6 * r.random())
        j = n_of(when)
        out[j: j + len(c)] += c[: len(out) - j]
    return out


def arpeggio(midis, step, voice, gain_fall=1.0, **kw):
    parts = []
    for i, m in enumerate(midis):
        parts.append(at(voice(hz(m), **kw) * gain_fall ** i, step * i))
    return layer(*parts)


def brass(f, dur, bright=0.8):
    """A soft horn: saw through a lowpass that opens with the breath."""
    e = adsr(dur, a=0.04, d=0.15, s=0.75, r=0.12)
    x = saw(vibrato(f, dur, 5.0, 0.004, 0.2), dur) + 0.5 * saw(f * 1.002, dur)
    return sweep_filter(x, e * bright, 400.0, 3800.0) * e


def growl(f0, f1, dur, vowel=(600, 1000, 2400), roughness=0.4):
    """Throaty voices for beasts: a buzzy source through mouth-shaped bands."""
    f = glide(f0, f1, dur, 0.8)
    f = f * (1 + roughness * 0.02 * rng().standard_normal(len(f)).cumsum() / np.sqrt(np.arange(1, len(f) + 1)))
    src = saw(f, dur) + 0.6 * pulse(f * 0.5, dur, 0.3) + roughness * lowpass(noise(dur), 2500)
    out = np.zeros(len(src))
    for i, form in enumerate(vowel):
        out += bandpass(src, form * 0.8, form * 1.25) * (1.0 / (i + 1))
    return out


# ---------------------------------------------------------------- menus and paper

@sound("select")
def _select():
    return layer(chime(hz(88), 0.4, 0.12) * 0.7, at(chime(hz(95), 0.5, 0.15) * 0.6, 0.045))


@sound("tick")
def _tick():
    return knock(1400, 0.04) * 0.5


@sound("tab")
def _tab():
    return layer(knock(520, 0.09), at(knock(780, 0.07) * 0.5, 0.03))


@sound("type")
def _type():
    return layer(click(0.01, 2000, 7000) * 0.6, knock(900, 0.03) * 0.4)


@sound("back")
def _back():
    a = pluck(hz(79), 0.3, 0.09, 0.4, 6)
    b = pluck(hz(72), 0.4, 0.12, 0.4, 6)
    return lowpass(layer(a * 0.7, at(b * 0.7, 0.06)), 3500)


@sound("deny")
def _deny():
    one = lowpass(pulse(hz(45), 0.09, 0.3), 900) * adsr(0.09, 0.005, 0.03, 0.8, 0.02)
    return concat(one * 0.6, one * 0.5, gap=0.035)


@sound("page")
def _page():
    a = whoosh(0.16, 1500, 6000, 0.35, 0.9)
    b = whoosh(0.12, 2500, 7000, 0.3, 0.9) * 0.6
    return layer(a, at(b, 0.07)) * 0.9


@sound("map")
def _map():
    parts = [at(whoosh(0.2 + 0.08 * i, 900 + 300 * i, 4500 + 500 * i, 0.4, 0.9) * (0.9 - 0.15 * i), 0.09 * i) for i in range(4)]
    return layer(*parts, at(knock(260, 0.12) * 0.4, 0.42))


@sound("board")
def _board():
    pin = layer(knock(330, 0.14), at(click(0.01, 3000, 8000) * 0.4, 0.002))
    rustle = at(whoosh(0.25, 1200, 5000, 0.3, 0.9) * 0.5, 0.05)
    return layer(pin, rustle)


@sound("menu_open")
def _menu_open():
    air = whoosh(0.28, 500, 3500, 0.7, 1.0, down_after=False) * 0.5
    ring = at(chime(hz(84), 0.6, 0.2) * 0.5, 0.16)
    return layer(air, ring)


@sound("pause")
def _pause():
    a = pluck(hz(72), 0.5, 0.18, 0.5, 6)
    b = pluck(hz(79), 0.5, 0.18, 0.5, 6)
    return lowpass(layer(a, b * 0.8), 3000) * 0.7


@sound("unlock")
def _unlock():
    key = layer(knock(1800, 0.05), at(knock(1200, 0.06) * 0.8, 0.07))
    up = at(arpeggio([79, 84, 88, 91], 0.06, chime, 0.9, dur=0.6, tau=0.2), 0.12)
    return layer(key * 0.6, up * 0.6)


@sound("delete")
def _delete():
    crumple = whoosh(0.35, 3000, 600, 0.15, 0.8) * 0.7
    return layer(thump(150, 60, 0.35, 0.1) * 0.8, crumple)


@sound("talk_open")
def _talk_open():
    up = sine(glide(380, 620, 0.09), 0.14) * adsr(0.14, 0.006, 0.05, 0.5, 0.06)
    return layer(up * 0.6, at(chime(hz(81), 0.3, 0.08) * 0.25, 0.05))


@sound("talk_next")
def _talk_next():
    return sine(glide(560, 720, 0.03), 0.07) * decay(0.07, 0.025) * 0.5


@sound("emote")
def _emote():
    pop = sine(glide(500, 1000, 0.05, 0.6), 0.1) * decay(0.1, 0.035)
    return layer(pop * 0.6, at(sine(1300, 0.06) * decay(0.06, 0.015) * 0.2, 0.04))


@sound("chapter")
def _chapter():
    notes = [62, 69, 74, 78, 81]
    pad = np.zeros(n_of(3.4))
    for m in notes:
        x = saw(hz(m), 3.4) + saw(hz(m) * 1.004, 3.4)
        pad += lowpass(x, 1800) * env(3.4, [(0, 0), (0.9, 1), (2.2, 0.8), (3.4, 0)]) * 0.12
    strike = at(bell(hz(74), 3.0, 1.0) * 0.35, 0.6)
    return reverb(layer(pad, strike, at(sparkle(1.4, 6, 2200, 5000), 0.7) * 0.3), 2.4, 0.35)


@sound("begin")
def _begin():
    up = arpeggio([62, 66, 69, 74, 78, 81], 0.11, chime, 0.93, dur=1.0, tau=0.35)
    return reverb(layer(up * 0.6, at(sparkle(0.8, 6) * 0.25, 0.5)), 1.8, 0.3)


# ---------------------------------------------------------------- quests and rewards

@sound("quest_new")
def _quest_new():
    call = layer(brass(hz(67), 0.22), at(brass(hz(72), 0.55), 0.2))
    return reverb(layer(lowpass(call, 3500) * 0.5, at(sparkle(0.5, 4, 2500, 5000) * 0.25, 0.25)), 1.4, 0.25)


@sound("quest_done")
def _quest_done():
    up = arpeggio([72, 76, 79, 84], 0.075, chime, 0.95, dur=1.0, tau=0.3)
    return reverb(layer(up * 0.6, at(sparkle(0.6, 6, 2500, 5500) * 0.25, 0.25)), 1.6, 0.28)


@sound("quest_done_big")
def _quest_done_big():
    up = arpeggio([60, 64, 67, 72, 76, 79], 0.07, chime, 0.95, dur=1.2, tau=0.35)
    chord = np.zeros(n_of(2.6))
    for m in (60, 64, 67, 72):
        chord += brass(hz(m), 2.6, 0.7) * env(2.6, [(0, 1), (1.8, 0.8), (2.6, 0)]) * 0.25
    swell = highpass(noise(2.0), 5000) * env(2.0, [(0, 0), (0.45, 0.25), (2.0, 0)])
    return reverb(layer(up * 0.55, at(chord, 0.42) * 0.55, at(swell, 0.1), at(sparkle(1.2, 10) * 0.25, 0.5)), 2.2, 0.3)


@sound("level_up")
def _level_up():
    run = arpeggio([67, 71, 74, 79, 83, 86], 0.06, chime, 0.96, dur=0.9, tau=0.25)
    chord = layer(*[chime(hz(m), 1.6, 0.6, 0.7) for m in (79, 83, 86, 91)]) * 0.3
    return reverb(layer(run * 0.6, at(chord, 0.38), at(sparkle(1.0, 9, 2500, 6000) * 0.3, 0.35)), 2.0, 0.3)


@sound("coin")
def _coin():
    a = pulse(hz(83), 0.06, 0.5) * decay(0.06, 0.05)
    b = pulse(hz(88), 0.35, 0.5) * decay(0.35, 0.12)
    return lowpass(concat(a, b), 5000) * 0.35


@sound("buy")
def _buy():
    coins = layer(*[at(_coin() * (0.9 - 0.15 * i), 0.07 * i) for i in range(3)])
    ring = at(chime(hz(84), 0.9, 0.3), 0.25) * 0.4
    return layer(coins, ring)


@sound("shop_bell")
def _shop_bell():
    one = chime(hz(93), 0.9, 0.35, 0.8) + 0.5 * chime(hz(100), 0.9, 0.3, 0.6)
    trem = 1 + 0.25 * np.sin(2 * np.pi * 14 * axis(0.9))
    one = one * trem
    return reverb(layer(one * 0.4, at(one * 0.28, 0.16)), 1.2, 0.25)


@sound("equip")
def _equip():
    clank = layer(knock(900, 0.08), at(chime(hz(76), 0.25, 0.06, 0.5) * 0.4, 0.01))
    cloth = at(whoosh(0.16, 800, 3500, 0.3, 0.8) * 0.5, 0.03)
    return layer(clank * 0.7, cloth)


@sound("use_item")
def _use_item():
    pop = sine(glide(300, 700, 0.08), 0.12) * decay(0.12, 0.05)
    return layer(pop * 0.6, at(sparkle(0.45, 5, 2000, 4500) * 0.35, 0.04))


@sound("pickup")
def _pickup():
    return layer(pluck(hz(84), 0.25, 0.08, 0.7, 8) * 0.5, at(pluck(hz(91), 0.35, 0.1, 0.7, 8) * 0.5, 0.05))


@sound("chest")
def _chest():
    f = 90 + 40 * np.sin(np.linspace(0, 7, n_of(0.45))) + 15 * rng().standard_normal(n_of(0.45))
    creak = bandpass(saw(lowpass(f, 30), 0.45), 400, 2200) * env(0.45, [(0, 0), (0.05, 1), (0.4, 0.8), (0.45, 0)])
    thud = at(knock(160, 0.15), 0.42)
    glow = at(arpeggio([76, 83, 88], 0.08, chime, 0.9, dur=0.9, tau=0.3), 0.48)
    return layer(creak * 0.35, thud * 0.7, glow * 0.45)


@sound("crate")
def _crate():
    crack = lowpass(noise(0.25), 2500) * decay(0.25, 0.05)
    bits = layer(*[at(knock(180 + 90 * i, 0.1) * (0.7 - 0.1 * i), 0.03 * i + 0.02 * rng().random()) for i in range(5)])
    return layer(crack * 0.7, bits * 0.6)


@sound("drink")
def _drink():
    gulps = []
    for i in range(3):
        g = sine(glide(260 + 20 * i, 150, 0.1), 0.13) * adsr(0.13, 0.01, 0.05, 0.6, 0.05)
        gulps.append(at(g, 0.2 * i))
    ahh = at(sparkle(0.4, 3, 1800, 3000) * 0.2, 0.62)
    return layer(*gulps, ahh) * 0.7


@sound("heal")
def _heal():
    t = 1.1
    swell = np.zeros(n_of(t))
    for m in (72, 76, 79, 83):
        swell += sine(vibrato(hz(m), t, 5, 0.004, 0.1), t) * env(t, [(0, 0), (0.35, 1), (1.1, 0)]) * 0.18
    return reverb(layer(swell, at(sparkle(0.8, 8, 2000, 5000) * 0.3, 0.1)), 1.8, 0.35)


@sound("rest")
def _rest():
    lull = arpeggio([76, 72, 67], 0.32, chime, 1.0, dur=1.2, tau=0.5)
    breath = at(lowpass(noise(1.2), 900) * env(1.2, [(0, 0), (0.6, 0.3), (1.2, 0)]), 0.9)
    return reverb(layer(lull * 0.5, breath * 0.4), 2.2, 0.35)


@sound("relight")
def _relight():
    strike = highpass(noise(0.06), 2500) * decay(0.06, 0.02)
    flame = at(lowpass(noise(0.9), 900) * env(0.9, [(0, 0), (0.15, 1), (0.9, 0)]), 0.04)
    hum = at(sine(hz(57), 1.1) * env(1.1, [(0, 0), (0.3, 1), (1.1, 0)]) * 0.25, 0.1)
    glow = at(chime(hz(81), 0.9, 0.35) * 0.35, 0.2)
    return reverb(layer(strike * 0.6, flame * 0.5, hum, glow), 1.4, 0.25)


@sound("lantern_fall")
def _lantern_fall():
    fall = sine(glide(1400, 300, 0.55, 1.4), 0.6) * env(0.6, [(0, 0), (0.05, 0.4), (0.5, 0.3), (0.6, 0)])
    clink = at(chime(hz(91), 0.5, 0.1, 1.2) * 0.5, 0.58)
    thud = at(thump(140, 55, 0.3) * 0.7, 0.58)
    return layer(fall * 0.5, clink, thud)


@sound("travel")
def _travel():
    return reverb(whoosh(1.1, 200, 2800, 0.55, 1.4) * 0.9, 1.6, 0.25)


@sound("blink")
def _blink():
    zap = fm(glide(500, 1600, 0.12), 0.22, 1.5, 3.0, 0.08) * decay(0.22, 0.07)
    return lowpass(zap, 6000) * 0.5


@sound("flare")
def _flare():
    burst = whoosh(0.45, 300, 5000, 0.25, 1.0) * 0.8
    ping = layer(*[chime(hz(m), 1.0, 0.35) for m in (79, 86, 91)]) * 0.25
    return reverb(layer(burst, at(ping, 0.05)), 1.4, 0.25)


@sound("dawn")
def _dawn():
    t = 2.6
    pad = np.zeros(n_of(t))
    for m in (60, 67, 72, 76):
        pad += lowpass(saw(hz(m), t) + saw(hz(m) * 1.003, t), 1500) * env(t, [(0, 0), (1.2, 1), (2.6, 0)]) * 0.1
    birds = np.zeros(n_of(t))
    for k in range(4):
        start = 0.7 + 0.42 * k + 0.1 * rng().random()
        f0 = 2600 + 700 * rng().random()
        chirp = sine(glide(f0, f0 * 1.35, 0.07), 0.09) * decay(0.09, 0.04)
        birds[n_of(start): n_of(start) + len(chirp)] += chirp * 0.25
    return reverb(layer(pad, birds), 2.0, 0.3)


@sound("sunset")
def _sunset():
    t = 2.6
    pad = np.zeros(n_of(t))
    for i, m in enumerate((64, 69, 72, 76)):
        f = glide(hz(m), hz(m - 2), t, 1.5)
        pad += lowpass(saw(f, t) + saw(f * 1.003, t), 1300) * env(t, [(0, 0), (0.8, 1), (2.6, 0)]) * 0.1
    crickets = np.zeros(n_of(t))
    for k in range(6):
        start = 1.0 + 0.25 * k
        c = sine(4300, 0.06) * (0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 60 * axis(0.06)))) * decay(0.06, 0.03)
        crickets[n_of(start): n_of(start) + len(c)] += c * 0.08
    return reverb(layer(pad, crickets), 2.2, 0.3)


@sound("bell_toll")
def _bell_toll():
    return reverb(bell(hz(50), 4.5, 1.8) * 0.6, 3.0, 0.35)


@sound("vision")
def _vision():
    t = 2.6
    swell = np.zeros(n_of(t))
    for m in (69, 74, 76, 81, 86):
        swell += chorus(sine(hz(m), t), 0.006, 0.4) * env(t, [(0, 0), (1.4, 1), (2.6, 0)]) * 0.12
    rev = chime(hz(93), 1.0, 0.4)[::-1] * 0.4
    return reverb(layer(swell, at(rev, 0.4), at(sparkle(1.2, 8, 2500, 6000) * 0.25, 1.2)), 2.6, 0.4)


@sound("victory")
def _victory():
    line = [(67, 0.0, 0.18), (72, 0.18, 0.18), (76, 0.36, 0.18), (79, 0.54, 1.1)]
    horn = layer(*[at(brass(hz(m), d, 0.85), s) for m, s, d in line])
    chord = at(layer(*[brass(hz(m), 1.1, 0.6) * 0.3 for m in (60, 64, 67)]), 0.54)
    return reverb(layer(lowpass(horn, 4000) * 0.45, chord * 0.5, at(sparkle(0.9, 8) * 0.25, 0.6)), 1.8, 0.28)


@sound("defeat")
def _defeat():
    line = [(69, 0.0, 0.4), (68, 0.4, 0.4), (67, 0.8, 0.4), (66, 1.2, 1.0)]
    sad = layer(*[at(lowpass(pulse(vibrato(hz(m), d, 4.5, 0.008, 0.1), d, 0.4), 1500) * adsr(d, 0.03, 0.1, 0.7, 0.15), s) for m, s, d in line])
    low = at(sine(hz(42), 1.6) * env(1.6, [(0, 0), (0.3, 1), (1.6, 0)]) * 0.4, 0.6)
    return reverb(layer(sad * 0.35, low), 2.0, 0.3)


@sound("revive")
def _revive():
    beat = layer(thump(90, 50, 0.25, 0.08), at(thump(80, 45, 0.25, 0.08) * 0.7, 0.22))
    rise = at(arpeggio([67, 71, 74, 79, 83], 0.09, chime, 0.95, dur=0.9, tau=0.3), 0.45)
    return reverb(layer(beat * 0.8, rise * 0.5), 1.8, 0.3)


@sound("patrol_start")
def _patrol_start():
    roll = np.zeros(n_of(0.8))
    for i in range(14):
        hit = bandpass(noise(0.06), 200, 2500) * decay(0.06, 0.02) * (0.3 + 0.05 * i)
        j = n_of(0.05 * i)
        roll[j: j + len(hit)] += hit[: len(roll) - j]
    horn = at(layer(brass(hz(62), 0.25), at(brass(hz(69), 0.7), 0.24)), 0.7)
    return reverb(layer(roll * 0.6, lowpass(horn, 3500) * 0.5, at(thump(100, 45, 0.4) * 0.6, 0.7)), 1.6, 0.25)


@sound("wave")
def _wave():
    horn = brass(hz(57), 0.6, 0.9) + 0.6 * brass(hz(64), 0.6, 0.9)
    return reverb(layer(lowpass(horn, 3000) * 0.4, thump(110, 45, 0.45, 0.15) * 0.7), 1.4, 0.25)


@sound("echo_rain")
def _echo_rain():
    drone = at(sine(hz(57), 2.0) * env(2.0, [(0, 0), (0.6, 1), (2.0, 0)]) * 0.15, 0.1)
    return reverb(layer(sparkle(2.4, 26, 1600, 5200, 0.14) * 0.35, drone), 2.0, 0.35)


@sound("echo_land")
def _echo_land():
    return layer(chime(hz(86), 0.7, 0.25) * 0.5, thump(130, 60, 0.25, 0.08) * 0.4)


@sound("echo_land_big")
def _echo_land_big():
    chord = layer(*[chime(hz(m), 1.4, 0.5) for m in (74, 81, 86, 90)]) * 0.25
    return reverb(layer(chord, thump(110, 40, 0.6, 0.2) * 0.7, at(sparkle(0.9, 8) * 0.25, 0.1)), 1.8, 0.3)


# ---------------------------------------------------------------- voices (one short blip per letter)

def _blip(wave, f, dur, glide_to=None, soft=False):
    freq = glide(f, glide_to, dur) if glide_to else f
    x = {"sine": sine, "tri": triangle}[wave](freq, dur) if wave in ("sine", "tri") else lowpass(pulse(freq, dur, 0.3), 2200)
    a = 0.012 if soft else 0.003
    return x * env(dur, [(0, 0), (a, 1), (dur * 0.55, 0.6), (dur, 0)])


@sound("blip_bright")
def _blip_bright():
    return (_blip("tri", 880, 0.05) + 0.3 * _blip("sine", 1760, 0.05)) * 0.35


@sound("blip_firm")
def _blip_firm():
    return _blip("pulse", 300, 0.055) * 0.32


@sound("blip_hero")
def _blip_hero():
    return _blip("tri", 520, 0.05, 545) * 0.4


@sound("blip_low")
def _blip_low():
    return (_blip("sine", 180, 0.065) + 0.4 * lowpass(_blip("pulse", 180, 0.065), 900)) * 0.45


@sound("blip_round")
def _blip_round():
    return _blip("sine", 420, 0.055, 480) * 0.45


@sound("blip_soft")
def _blip_soft():
    breath = bandpass(noise(0.06), 1500, 4000) * env(0.06, [(0, 0), (0.02, 0.15), (0.06, 0)])
    return (_blip("sine", 660, 0.06, soft=True) + breath) * 0.4


@sound("blip_tiny")
def _blip_tiny():
    return _blip("sine", 1480, 0.032) * 0.3


# ---------------------------------------------------------------- feet

@sound("step_grass")
def _step_grass():
    out = np.zeros(n_of(0.14))
    for i in range(5):
        b = bandpass(noise(0.03), 1200, 4500) * decay(0.03, 0.008)
        j = n_of(0.012 * i + 0.004 * rng().random())
        out[j: j + len(b)] += b * (0.8 - 0.12 * i)
    return lowpass(out, 3500) * 0.5


@sound("step_sand")
def _step_sand():
    return bandpass(noise(0.15), 900, 3800) * env(0.15, [(0, 0), (0.03, 1), (0.15, 0)]) * 0.3


@sound("step_snow")
def _step_snow():
    out = lowpass(noise(0.16), 2500) * env(0.16, [(0, 0), (0.02, 0.6), (0.16, 0)]) * 0.5
    for i in range(8):
        c = click(0.004, 2000, 6000) * 0.6
        j = n_of(0.015 * i + 0.006 * rng().random())
        out[j: j + len(c)] += c[: len(out) - j]
    return out * 0.5


@sound("step_stone")
def _step_stone():
    return layer(click(0.02, 1500, 5000), knock(1700, 0.05) * 0.3, thump(90, 60, 0.06, 0.02) * 0.4) * 0.5


@sound("step_wood")
def _step_wood():
    return layer(knock(170, 0.1), knock(410, 0.06) * 0.4) * 0.55


# ---------------------------------------------------------------- fighting

@sound("swing")
def _swing():
    return whoosh(0.18, 500, 2600, 0.45, 1.6) * 0.8


@sound("swing_heavy")
def _swing_heavy():
    return whoosh(0.32, 250, 1500, 0.5, 1.8) * 0.9


@sound("hit")
def _hit():
    smack = lowpass(noise(0.05), 3000) * decay(0.05, 0.012)
    return layer(smack * 0.8, thump(140, 60, 0.16, 0.05) * 0.8)


@sound("hit_crit")
def _hit_crit():
    ring = chime(hz(88), 0.45, 0.15, 1.3) * 0.35
    return layer(_hit() * 1.1, click(0.015, 3000, 9000) * 0.6, at(ring, 0.01))


@sound("hurt")
def _hurt():
    yelp = lowpass(pulse(glide(620, 300, 0.16), 0.18, 0.35), 2000) * adsr(0.18, 0.005, 0.05, 0.6, 0.08)
    return layer(thump(120, 55, 0.2, 0.06) * 0.6, yelp * 0.3)


@sound("down")
def _down():
    fall = lowpass(pulse(glide(500, 140, 0.5, 0.7), 0.55, 0.4), 1500) * adsr(0.55, 0.01, 0.1, 0.6, 0.2)
    return layer(thump(110, 40, 0.5, 0.15) * 0.8, fall * 0.25)


@sound("die")
def _die():
    poof = lowpass(noise(0.35), 1800) * decay(0.35, 0.09)
    blip = sine(glide(700, 180, 0.25), 0.28) * decay(0.28, 0.1)
    return layer(poof * 0.6, blip * 0.4)


@sound("die_big")
def _die_big():
    poof = lowpass(noise(0.9), 1400) * decay(0.9, 0.25)
    groan = growl(160, 70, 0.8, (500, 900, 2200), 0.3) * env(0.8, [(0, 0), (0.05, 1), (0.8, 0)])
    return layer(poof * 0.6, groan * 0.25, rumble(1.0, 45) * 0.4)


@sound("roll")
def _roll():
    return layer(whoosh(0.22, 400, 2200, 0.4, 1.2) * 0.7, at(thump(100, 60, 0.12, 0.04) * 0.4, 0.17))


@sound("dive")
def _dive():
    return layer(whoosh(0.28, 700, 3200, 0.35, 1.4) * 0.7, at(thump(90, 50, 0.2, 0.06) * 0.6, 0.22))


@sound("hop")
def _hop():
    return sine(glide(280, 620, 0.1, 0.7), 0.14) * decay(0.14, 0.06) * 0.45


@sound("leap")
def _leap():
    return layer(whoosh(0.35, 300, 2500, 0.7, 1.2, down_after=False) * 0.6, sine(glide(200, 500, 0.3), 0.3) * decay(0.3, 0.12) * 0.2)


@sound("lunge")
def _lunge():
    return layer(whoosh(0.28, 300, 2200, 0.35, 1.5) * 0.7, growl(140, 110, 0.25, (550, 950, 2300), 0.5) * decay(0.25, 0.1) * 0.25)


@sound("charge")
def _charge():
    t = 0.8
    build = lowpass(noise(t), 400) * env(t, [(0, 0), (0.7, 1), (0.8, 0)]) * 1.5
    whine = sine(glide(150, 600, t, 1.3), t) * env(t, [(0, 0), (0.7, 0.5), (0.8, 0)])
    return layer(build * 0.5, whine * 0.3)


@sound("slam")
def _slam():
    boom = thump(90, 30, 0.9, 0.3)
    debris = at(lowpass(noise(0.6), 2200) * decay(0.6, 0.15), 0.01)
    return layer(boom * 0.9, debris * 0.5, rumble(0.9, 40) * 0.4)


@sound("thud")
def _thud():
    return layer(thump(100, 50, 0.22, 0.07), lowpass(noise(0.05), 800) * decay(0.05, 0.015) * 0.5) * 0.8


@sound("shoot")
def _shoot():
    pew = sine(glide(950, 320, 0.12), 0.16) * decay(0.16, 0.07)
    air = bandpass(noise(0.1), 1500, 5000) * decay(0.1, 0.03)
    return layer(pew * 0.45, air * 0.25)


@sound("bolt")
def _bolt():
    zap = fm(glide(1200, 300, 0.22), 0.25, 2.01, 4.0, 0.1) * decay(0.25, 0.09)
    crackle = highpass(noise(0.2), 3000) * decay(0.2, 0.05)
    return layer(lowpass(zap, 6000) * 0.45, crackle * 0.2)


@sound("summon")
def _summon():
    t = 0.95
    swirl = np.zeros(n_of(t))
    for m in (55, 58, 62, 65):
        swirl += sine(vibrato(hz(m), t, 7, 0.02, 0.0), t) * env(t, [(0, 0), (0.6, 1), (0.95, 0)]) * 0.15
    air = whoosh(t, 300, 2500, 0.8, 1.0, down_after=False) * 0.4
    return reverb(layer(swirl, air), 1.4, 0.3)


@sound("boss_shot")
def _boss_shot():
    pew = sine(glide(520, 160, 0.18), 0.24) * decay(0.24, 0.1)
    grit = lowpass(saw(glide(260, 80, 0.2), 0.24), 1200) * decay(0.24, 0.08)
    return layer(pew * 0.45, grit * 0.25, bandpass(noise(0.12), 800, 3000) * decay(0.12, 0.04) * 0.2)


@sound("boss_wind")
def _boss_wind():
    t = 0.7
    rise = sine(glide(180, 900, t, 1.2), t) * env(t, [(0, 0), (0.6, 0.6), (0.7, 0)])
    air = whoosh(t, 200, 2000, 0.85, 1.0, down_after=False) * 0.5
    return layer(rise * 0.3, air)


@sound("boss_hit_final")
def _boss_hit_final():
    crunch = layer(_hit() * 1.2, lowpass(noise(0.3), 4000) * decay(0.3, 0.06) * 0.6)
    ring = layer(*[chime(hz(m), 1.6, 0.6, 1.2) for m in (81, 88)]) * 0.3
    slow = at(whoosh(1.0, 1500, 150, 0.1, 1.2) * 0.4, 0.15)
    return reverb(layer(crunch, at(ring, 0.02), slow, rumble(1.4, 40) * 0.4), 2.2, 0.3)


@sound("boss_die")
def _boss_die():
    t = 3.2
    fall = layer(*[at(chime(hz(m), 1.4, 0.5) * 0.25, 0.35 * i) for i, m in enumerate((72, 67, 64, 60, 55))])
    groan = growl(130, 45, 1.6, (450, 800, 2000), 0.4) * env(1.6, [(0, 0), (0.1, 1), (1.6, 0)]) * 0.3
    return reverb(layer(rumble(t, 38, 1.2) * 0.6, groan, fall, at(sparkle(1.6, 14, 1800, 5200) * 0.3, 1.3)), 2.6, 0.35)


@sound("boss_intro")
def _boss_intro():
    stab = layer(*[brass(hz(m), 0.9, 1.0) for m in (45, 52, 57, 60)]) * 0.25
    roll = np.zeros(n_of(1.8))
    for i in range(22):
        hit = thump(70 + 6 * (i % 2), 45, 0.2, 0.06) * (0.15 + 0.035 * i)
        j = n_of(0.06 * i + 0.4)
        roll[j: j + len(hit)] += hit[: len(roll) - j]
    return reverb(layer(lowpass(stab, 2500), roll * 0.7, at(thump(80, 30, 0.9, 0.3) * 0.9, 1.72)), 2.0, 0.3)


@sound("boss_roar")
def _boss_roar():
    roar = growl(220, 90, 1.2, (650, 1080, 2500), 0.6) * env(1.2, [(0, 0), (0.15, 1), (0.8, 0.8), (1.2, 0)])
    return reverb(layer(drive(roar * 0.5, 1.6) * 0.5, rumble(1.2, 45) * 0.4), 1.6, 0.25)


# ---------------------------------------------------------------- the big ones by name

@sound("hollow_roar")
def _hollow_roar():
    t = 1.6
    f = 70 + 25 * np.sin(np.linspace(0, 5, n_of(t))) + 6 * rng().standard_normal(n_of(t))
    creak = bandpass(saw(lowpass(f, 25), t), 150, 1400) * env(t, [(0, 0), (0.2, 1), (1.2, 0.8), (1.6, 0)])
    groan = growl(110, 60, t, (300, 700, 1800), 0.5) * env(t, [(0, 0), (0.3, 1), (1.6, 0)])
    return reverb(layer(creak * 0.45, groan * 0.3, rumble(t, 40) * 0.3), 1.8, 0.3)


@sound("stag_call")
def _stag_call():
    t = 1.5
    f = env(t, [(0, 380), (0.35, 760), (0.9, 820), (1.5, 420)])
    call = sine(vibrato(f, t, 6.5, 0.012, 0.3), t) + 0.35 * sine(vibrato(f * 2, t, 6.5, 0.012, 0.3), t)
    breath = bandpass(noise(t), 900, 3500) * 0.18
    shape = env(t, [(0, 0), (0.12, 1), (1.1, 0.85), (1.5, 0)])
    return reverb((call * 0.35 + breath) * shape, 2.4, 0.35)


@sound("vey_hiss")
def _vey_hiss():
    t = 1.0
    hiss = highpass(noise(t), 3500) * env(t, [(0, 0), (0.1, 1), (0.8, 0.7), (1.0, 0)])
    trem = 1 + 0.45 * np.sin(2 * np.pi * 21 * axis(t))
    rattle = bandpass(noise(t), 2000, 6000) * (np.sin(2 * np.pi * 34 * axis(t)) > 0.6) * 0.4
    return (hiss * trem + rattle) * 0.4


@sound("qorrath_roar")
def _qorrath_roar():
    t = 1.8
    roar = growl(160, 55, t, (500, 900, 2300), 0.8) * env(t, [(0, 0), (0.2, 1), (1.2, 0.8), (1.8, 0)])
    fire = lowpass(noise(t), 3000) * (rng().random(n_of(t)) > 0.985) * 3.0
    return reverb(layer(drive(roar * 0.6, 2.0) * 0.45, lowpass(fire, 5000) * 0.3, rumble(t, 35) * 0.45), 1.8, 0.3)


@sound("seraph_cry")
def _seraph_cry():
    t = 1.5
    f = env(t, [(0, hz(84)), (0.4, hz(88)), (1.5, hz(81))])
    voice = growl(f[0], f[-1], t, (800, 1150, 2900), 0.1) * 0.3 + sine(vibrato(f, t, 6, 0.01, 0.2), t) * 0.4
    shape = env(t, [(0, 0), (0.25, 1), (1.1, 0.7), (1.5, 0)])
    return reverb(chorus(voice * shape, 0.006, 0.9), 2.8, 0.45)


@sound("unwound_tick")
def _unwound_tick():
    out = np.zeros(n_of(0.5))
    for i, (f, g) in enumerate(((3200, 0.6), (2400, 0.45), (3200, 0.6), (2000, 0.5))):
        c = layer(click(0.008, f * 0.6, f * 1.5), knock(f, 0.03) * 0.4) * g
        j = n_of(0.12 * i)
        out[j: j + len(c)] += c[: len(out) - j]
    return out * 0.6


@sound("vigil_rise")
def _vigil_rise():
    t = 3.2
    swell = np.zeros(n_of(t))
    for m in (38, 45, 50, 57, 62):
        x = saw(hz(m), t) + saw(hz(m) * 1.004, t)
        swell += lowpass(x, 900) * env(t, [(0, 0), (2.2, 1), (3.2, 0)]) * 0.08
    choir = np.zeros(n_of(t))
    for m in (62, 65, 69):
        choir += growl(hz(m), hz(m), t, (700, 1150, 2700), 0.05) * env(t, [(0, 0), (1.8, 1), (3.2, 0)]) * 0.07
    toll = at(bell(hz(38), 2.5, 1.2) * 0.4, 1.9)
    return reverb(layer(swell, choir, toll, rumble(t, 35, 2.0) * 0.3), 3.0, 0.4)


@sound("warden_wake")
def _warden_wake():
    t = 2.0
    grind = bandpass(noise(t), 200, 1200) * env(t, [(0, 0), (0.3, 1), (1.4, 0.8), (2.0, 0)])
    grind *= 1 + 0.5 * np.sin(2 * np.pi * 9 * axis(t))
    horn = at(brass(hz(41), 1.4, 0.7) + 0.5 * brass(hz(48), 1.4, 0.6), 0.5)
    return reverb(layer(grind * 0.5, lowpass(horn, 1800) * 0.35, rumble(t, 40) * 0.3), 2.0, 0.3)


@sound("thresher_wake")
def _thresher_wake():
    t = 1.6
    spin = saw(glide(30, 140, 1.2, 0.7), t) * env(t, [(0, 0), (1.0, 1), (1.6, 0)])
    whir = bandpass(spin, 150, 2400)
    clanks = layer(*[at(knock(900 + 200 * i, 0.08) * 0.5, 0.25 * i + 0.2) for i in range(5)])
    return layer(whir * 0.4, clanks * 0.5, rumble(t, 50) * 0.3)


@sound("prism_hum")
def _prism_hum():
    t = 1.6
    hum = np.zeros(n_of(t))
    for m, d in ((76, 0.0), (83, 0.6), (88, -0.4), (95, 0.9)):
        hum += sine(hz(m) + d, t) * 0.18
    shape = env(t, [(0, 0), (0.4, 1), (1.2, 0.9), (1.6, 0)])
    return reverb(chorus(hum * shape, 0.003, 0.5), 2.0, 0.35)


@sound("wolf_howl")
def _wolf_howl():
    t = 2.0
    f = env(t, [(0, 320), (0.35, 560), (1.3, 600), (2.0, 360)])
    howl = sine(vibrato(f, t, 5.2, 0.01, 0.4), t) + 0.3 * sine(vibrato(f * 2, t, 5.2, 0.01, 0.4), t)
    breath = bandpass(noise(t), 600, 2500) * 0.15
    shape = env(t, [(0, 0), (0.3, 1), (1.5, 0.8), (2.0, 0)])
    return reverb((howl * 0.35 + breath) * shape, 3.0, 0.45)


def _clang(f, dur=0.8, bright=1.0):
    t = axis(dur)
    out = np.zeros(len(t))
    for ratio, g, tau in ((1.0, 1.0, 0.5), (2.76, 0.6, 0.3), (5.40, 0.4, 0.18), (8.93, 0.25 * bright, 0.1)):
        out += g * np.sin(2 * np.pi * f * ratio * t) * np.exp(-t / tau)
    return layer(out, click(0.006, 2000, 9000) * 0.8)


@sound("hammer")
def _hammer():
    return _clang(520, 0.6, 0.8) * 0.4


@sound("anvil")
def _anvil():
    return reverb(_clang(780, 0.9, 1.2) * 0.4, 1.0, 0.15)


@sound("forge")
def _forge():
    t = 1.0
    bellows = lowpass(noise(t), 700) * env(t, [(0, 0), (0.4, 1), (1.0, 0)])
    crackle = highpass(noise(t), 2000) * (rng().random(n_of(t)) > 0.99) * 2.0
    return layer(bellows * 0.6, crackle * 0.3)


@sound("forge_wake")
def _forge_wake():
    t = 2.0
    flame = lowpass(noise(t), 1200) * env(t, [(0, 0), (0.6, 1), (2.0, 0)])
    ring = at(_clang(390, 1.4, 0.8) * 0.35, 0.7)
    return reverb(layer(rumble(t, 40) * 0.4, flame * 0.5, ring), 1.8, 0.3)


# the Night Road's sounds and every boss's own move live next door; they add themselves to RECIPES
import nightsfx  # noqa: E402,F401
import sagasfx  # noqa: E402,F401
import ambience  # noqa: E402,F401  the isles on their own
