"""Sounds for the Night Road and for every boss's own move.

Same palette as sfx.py: brass and glass for magic, wood for doors and gavels, breath and
grit for anything that wants to bite you. sfx.py imports this at the bottom, so the
recipes land in the same RECIPES table.
"""
import numpy as np

from synth import (RATE, adsr, at, axis, bandpass, decay, drive, echo, env, fm, glide, highpass, hz, layer,
                   lowpass, n_of, noise, reverb, rng, saw, sine, triangle, vibrato)
from sfx import _clang, arpeggio, bell, chime, click, growl, knock, rumble, sound, sparkle, thump, whoosh


# --- little things ---------------------------------------------------------------------------------

@sound("pip")
def _pip():
    """Pip, the firefly: two tiny bright chirps, the second higher."""
    def chirp(f0, f1):
        d = 0.07
        return sine(glide(f0, f1, d, 0.6), d) * decay(d, 0.035) + 0.3 * sine(glide(f0 * 2, f1 * 2, d), d) * decay(d, 0.02)
    return reverb(layer(chirp(2300, 3100), at(chirp(2700, 3600), 0.09) * 0.9, at(sparkle(0.25, 3, 3500, 5200), 0.05) * 0.25),
                  0.6, 0.18)


@sound("split")
def _split():
    """A prism shard breaking in three: a small, bright glass ping."""
    return layer(chime(2600, 0.3, 0.08), at(chime(3350, 0.3, 0.07), 0.012) * 0.7, click(0.01, 3000, 9000) * 0.5)


@sound("blackout")
def _blackout():
    """The lights going out: a soft downward whum and the air leaving the room."""
    whum = sine(glide(190, 38, 0.9, 0.7), 0.9) * env(0.9, [(0, 0), (0.03, 1), (0.9, 0)])
    air = whoosh(1.0, 2400, 300, peak_at=0.15, q=0.9) * 0.6
    return reverb(layer(whum * 0.8, air), 1.8, 0.3)


# --- bells, keys and wood --------------------------------------------------------------------------

@sound("feast_bell")
def _feast_bell():
    """The Gobbler's dinner bell: a hand bell rung three times, a bit too keen."""
    ding = bell(1180, 0.9, 0.3, 2.01, 1.2)
    return reverb(layer(ding, at(ding * 0.9, 0.18), at(ding * 0.8, 0.36)), 1.0, 0.2)


@sound("keys")
def _keys():
    """A ring of keys flung down: a scatter of little metal jingles."""
    out = np.zeros(n_of(0.7))
    r = rng()
    for i in range(9):
        when = r.random() * 0.35
        f = 2400 + r.random() * 2600
        j = _clang(f, 0.25, 0.6) * (0.3 + 0.4 * r.random())
        k = n_of(when)
        out[k: k + len(j)] += j[: len(out) - k]
    return reverb(out, 0.8, 0.15)


@sound("key_turn")
def _key_turn():
    """A key turning in an old lock: chk, then a heavier chunk."""
    first = layer(click(0.012, 2000, 7000), knock(900, 0.05) * 0.4)
    second = layer(knock(260, 0.12), _clang(1500, 0.18, 0.4) * 0.3)
    return layer(first * 0.8, at(second, 0.09))


@sound("gavel")
def _gavel():
    """The auctioneer's gavel coming down on the block."""
    hit = layer(knock(170, 0.25) * 1.2, lowpass(noise(0.05), 2500) * decay(0.05, 0.012) * 0.6)
    return reverb(layer(hit, at(knock(185, 0.12) * 0.25, 0.11)), 1.1, 0.22)


@sound("clang")
def _clang_sfx():
    """A blow turned by a raised shield."""
    ring = _clang(560, 0.7, 1.0)
    return reverb(layer(ring * 0.7, click(0.015, 1500, 8000) * 0.8), 0.9, 0.2)


@sound("cog")
def _cog():
    """A cogwheel clattering off a wall."""
    return layer(knock(310, 0.1), at(_clang(980, 0.25, 0.5) * 0.35, 0.005), at(knock(240, 0.08) * 0.5, 0.06))


# --- wet things, hungry things ---------------------------------------------------------------------

@sound("chomp")
def _chomp():
    """A big wet bite."""
    jaw = thump(150, 60, 0.25, 0.06)
    crunch = bandpass(noise(0.18), 300, 2200) * decay(0.18, 0.05)
    teeth = click(0.01, 2500, 7000)
    return layer(teeth * 0.6, at(jaw, 0.01), at(crunch * 0.7, 0.015), at(thump(120, 50, 0.2, 0.05) * 0.5, 0.12))


@sound("slurp")
def _slurp():
    """The Gulp breathing in: air rushing down a very big throat, and a swallow."""
    rush = whoosh(1.4, 180, 1400, peak_at=0.8, q=1.4) * env(1.4, [(0, 0.2), (1.0, 1), (1.4, 0)])
    throat = sine(glide(70, 110, 1.4), 1.4) * env(1.4, [(0, 0), (0.5, 0.5), (1.3, 0.4), (1.4, 0)])
    gulp = at(thump(180, 70, 0.3, 0.08), 1.25)
    return reverb(layer(rush * 0.8, throat * 0.4, gulp * 0.8), 1.4, 0.25)


@sound("magma")
def _magma():
    """Fire landing and staying: a deep bloop and a hiss."""
    bloop = sine(glide(90, 260, 0.25, 1.4), 0.3) * decay(0.3, 0.1)
    hiss = highpass(noise(0.7), 2500) * env(0.7, [(0, 0), (0.05, 0.4), (0.7, 0)])
    return layer(bloop, hiss * 0.35, rumble(0.6, 45) * 0.5)


# --- ice -------------------------------------------------------------------------------------------

def _crackle(dur, density, lo=3000, hi=9000):
    out = np.zeros(n_of(dur))
    r = rng()
    for i in range(int(dur * density)):
        k = n_of(r.random() * dur * 0.9)
        c = click(0.006 + r.random() * 0.01, lo, hi) * (0.3 + 0.7 * r.random())
        out[k: k + len(c)] += c[: len(out) - k]
    return out


@sound("crystal")
def _crystal():
    """Ice crystals pushing up out of the ground."""
    return reverb(layer(_crackle(0.6, 40) * 0.6, sparkle(0.6, 5, 2600, 5000) * 0.5), 1.0, 0.25)


@sound("shatter")
def _shatter():
    """A crystal going to pieces."""
    burst = highpass(noise(0.25), 1800) * decay(0.25, 0.06)
    return reverb(layer(burst * 0.8, _crackle(0.4, 50) * 0.7, at(sparkle(0.6, 6, 2000, 6000), 0.02) * 0.6), 1.0, 0.25)


@sound("rime")
def _rime():
    """Frost spreading across the floor, quickly, with a ringing edge."""
    spread = _crackle(1.0, 60, 4000, 11000) * np.linspace(0.3, 1, n_of(1.0)) * np.linspace(1, 0, n_of(1.0)) ** 0.5
    edge = chime(3100, 1.0, 0.5, 0.4) * 0.3
    return reverb(layer(spread * 0.7, at(edge, 0.1)), 1.5, 0.3)


# --- earth, wind, ink ------------------------------------------------------------------------------

@sound("roots")
def _roots():
    """Roots tearing up through packed earth."""
    out = rumble(1.0, 40) * 0.6
    r = rng()
    for i in range(6):
        k = n_of(0.08 + i * 0.13 + r.random() * 0.04)
        crack = bandpass(noise(0.07), 400, 2500) * decay(0.07, 0.02) * (0.6 + 0.4 * r.random())
        out[k: k + len(crack)] += crack[: len(out) - k]
    return out


@sound("gale")
def _gale():
    """Great wings beating once, and the wind it leaves behind."""
    beat = whoosh(0.5, 120, 900, peak_at=0.4, q=0.9) * 1.2
    wind = whoosh(2.2, 250, 1600, peak_at=0.4, q=0.7) * env(2.2, [(0, 0), (0.4, 1), (1.6, 0.7), (2.2, 0)])
    return reverb(layer(beat, at(wind * 0.8, 0.2), rumble(1.4, 35) * 0.3), 1.6, 0.25)


@sound("scribble")
def _scribble():
    """A nib scratching hard across paper, back and forth."""
    t = 0.9
    strokes = (np.sin(2 * np.pi * 11 * axis(t)) > -0.2).astype(float)
    scratch = bandpass(noise(t), 1800, 6500) * strokes * env(t, [(0, 0), (0.05, 1), (0.8, 0.8), (0.9, 0)])
    return layer(scratch * 0.7, at(click(0.01, 1000, 5000), 0.85) * 0.6)


@sound("stampede")
def _stampede():
    """A herd crossing: hooves in threes, coming closer, then gone past."""
    t = 1.8
    out = rumble(t, 40) * 0.5
    beat = 0.0
    while beat < t - 0.2:
        for k, off in enumerate((0.0, 0.07, 0.13)):
            hoof = thump(140 + k * 15, 55, 0.12, 0.03) * 0.5
            j = n_of(beat + off)
            out[j: j + len(hoof)] += hoof[: len(out) - j]
        beat += 0.22
    return out * env(t, [(0, 0.2), (0.7, 1), (1.3, 1), (1.8, 0)])


@sound("rewind")
def _rewind():
    """Time running backwards: ticks speeding up in reverse and a long rising sweep."""
    t = 1.0
    sweep = sine(glide(200, 1600, t, 0.6), t) * env(t, [(0, 0), (0.85, 0.7), (1.0, 0)]) * 0.4
    out = sweep
    when = 0.0
    gap = 0.16
    while when < t - 0.05:
        tick = click(0.008, 2500, 7000) * 0.8
        j = n_of(when)
        out[j: j + len(tick)] += tick[: len(out) - j]
        when += gap
        gap = max(0.03, gap * 0.8)
    return reverb(out, 0.8, 0.2)


# --- voices ----------------------------------------------------------------------------------------

@sound("screech")
def _screech():
    """Lady Talon finding you in the dark."""
    t = 0.7
    cry = growl(1100, 650, t, (1400, 2600, 4200), 0.7) * env(t, [(0, 0), (0.04, 1), (0.5, 0.7), (0.7, 0)])
    return reverb(drive(cry * 0.5, 1.4) * 0.6, 1.2, 0.25)


@sound("reap")
def _reap():
    """The Thresher's blades coming round: a long metal swish and the air it cuts."""
    swish = whoosh(0.45, 900, 5200, peak_at=0.55, q=2.2) * 1.1
    edge = at(_clang(1900, 0.35, 0.6) * 0.18, 0.2)
    return layer(swish, edge, at(thump(110, 50, 0.2, 0.06) * 0.5, 0.3))


@sound("chime")
def _chime():
    """One stroke of the midnight clock."""
    return reverb(bell(620, 1.6, 0.6, 1.4, 1.6) * 0.7, 1.8, 0.3)


@sound("shh")
def _shh():
    """The Hush, asking for quiet. Everyone does as they're told."""
    t = 1.3
    breath = bandpass(noise(t), 2000, 6500) * env(t, [(0, 0), (0.25, 1), (0.9, 0.8), (1.3, 0)])
    return reverb(breath * 0.6, 2.0, 0.35)


@sound("whisper")
def _whisper():
    """'What if...': three breathy syllables, almost words."""
    out = np.zeros(n_of(1.2))
    for i, (start, lo, hi) in enumerate(((0.0, 700, 2600), (0.28, 500, 2000), (0.55, 900, 3000))):
        d = 0.3 if i < 2 else 0.55
        syl = bandpass(noise(d), lo, hi) * env(d, [(0, 0), (0.05, 1), (d * 0.7, 0.6), (d, 0)])
        j = n_of(start)
        out[j: j + len(syl)] += syl[: len(out) - j]
    return reverb(out * 0.7, 1.6, 0.4)


# --- things you light, pop and pull on the Night Road ---------------------------------------------

@sound("pop")
def _pop():
    """A dream bubble popping in the Sea of Sleep: a soft wet plip with a breath of sparkle after."""
    d = 0.16
    plip = sine(glide(520, 1500, d, 0.35), d) * env(d, [(0, 0), (0.004, 1), (0.05, 0.35), (d, 0)])
    puff = bandpass(noise(0.05), 1800, 6500) * decay(0.05, 0.012) * 0.35
    return reverb(layer(plip * 0.85, puff, at(sparkle(0.35, 4, 2600, 4800, 0.08), 0.04) * 0.18), 1.2, 0.24)


@sound("lever")
def _lever():
    """A mill lever thrown over: a wooden creak, an iron clunk, and a cog catching."""
    creak = bandpass(saw(glide(140, 95, 0.18), 0.18), 300, 1600) * env(0.18, [(0, 0), (0.03, 0.5), (0.18, 0)]) * 0.35
    clunk = layer(thump(150, 55, 0.35, 0.09), _clang(420, 0.35, 0.4) * 0.35)
    catch = layer(knock(310, 0.1), click(0.01, 2000, 7000) * 0.5)
    return reverb(layer(creak, at(clunk, 0.15), at(catch * 0.7, 0.27)), 1.0, 0.18)


@sound("note")
def _note():
    """A note stone on the Choir Cliffs: one clear sung tone that blooms and hangs in the air."""
    d = 1.6
    f = vibrato(784.0, d, rate=5.2, depth=0.005, delay=0.35)
    voice = sine(f, d) + 0.35 * sine(f * 2, d) + 0.12 * sine(f * 3, d)
    voice = lowpass(voice, 3200) * env(d, [(0, 0), (0.12, 0.9), (0.5, 1), (d, 0)])
    ring = chime(1568, 1.0, 0.4, 0.5) * 0.25
    return reverb(layer(voice * 0.5, ring), 2.4, 0.38)


# --- the sky's gifts: lucky echoes and secrets -----------------------------------------------------

@sound("lucky")
def _lucky():
    """A golden echo: bright bells running up a major chord, a fistful of glitter, and one warm ring left hanging."""
    run = arpeggio([72, 76, 79, 84, 88], 0.05, chime, 0.95, dur=0.8, tau=0.22)
    ring = layer(chime(hz(96), 1.3, 0.55, 0.8) * 0.3, chime(hz(91), 1.3, 0.5, 0.6) * 0.22)
    glitter = sparkle(0.9, 10, 3200, 7200, 0.08)
    return reverb(layer(run * 0.55, at(ring, 0.24), at(glitter * 0.22, 0.12)), 1.8, 0.3)


@sound("lucky_big")
def _lucky_big():
    """A crazy rare drop: the golden run twice over, a shimmer that keeps climbing, and a low gong so it feels like treasure."""
    first = arpeggio([67, 71, 74, 79, 83, 86], 0.045, chime, 0.96, dur=0.9, tau=0.24)
    second = arpeggio([72, 76, 79, 84, 88, 91, 96], 0.045, chime, 0.96, dur=1.1, tau=0.3)
    gong = bell(hz(43), 2.6, 1.1, 1.4, 1.6) * 0.22
    climb = highpass(noise(1.8), 5500) * env(1.8, [(0, 0), (1.2, 0.3), (1.8, 0)])
    crown = layer(*[chime(hz(m), 1.8, 0.7, 0.7) for m in (84, 88, 91, 96)]) * 0.26
    return reverb(layer(first * 0.5, at(second * 0.5, 0.32), gong, at(climb, 0.1), at(crown, 0.72),
                        at(sparkle(1.4, 14, 3000, 7500, 0.09) * 0.25, 0.3)), 2.4, 0.33)


@sound("secret")
def _secret():
    """Something hidden, found: three soft notes climbing in a minor key, then the turn to major, rung like glass."""
    climb = arpeggio([69, 72, 76], 0.11, chime, 0.9, dur=0.6, tau=0.2, bright=0.6)
    found = layer(*[chime(hz(m), 1.4, 0.55, 0.9) for m in (73, 76, 81)]) * 0.32
    air = highpass(noise(0.8), 4000) * env(0.8, [(0, 0), (0.25, 0.12), (0.8, 0)])
    return reverb(layer(climb * 0.5, at(found, 0.34), at(air, 0.3), at(sparkle(0.6, 5, 3500, 6500, 0.08) * 0.18, 0.4)), 2.0, 0.34)


# --- keepsakes: the pet, the house, the hats, the bell -----------------------------------------------

@sound("pet_chirp")
def _pet_chirp():
    """A small winged thing being pleased: three quick chirrups, each with a little curl at the end."""
    def chirrup(f, d=0.085):
        up = glide(f, f * 1.38, d * 0.6, 0.7)
        down = glide(f * 1.38, f * 1.16, d * 0.4)
        curve = np.concatenate([up, down])[: n_of(d)]
        return (sine(curve, d) + 0.22 * sine(curve * 2, d)) * env(d, [(0, 0), (0.012, 1), (d * 0.7, 0.7), (d, 0)])
    return reverb(layer(chirrup(1750), at(chirrup(1980) * 0.9, 0.11), at(chirrup(2240, 0.11) * 0.8, 0.21)) * 0.7, 0.5, 0.14)


@sound("pet_purr")
def _pet_purr():
    """Something furry leaning into the hand: a questioning little trill that settles into a purr."""
    d = 0.24
    rise = glide(430, 690, d, 0.8)
    flutter = 0.72 + 0.28 * np.sin(2 * np.pi * 26 * axis(d))
    trill = lowpass(sine(rise, d) + 0.35 * sine(rise * 2, d) + 0.12 * sine(rise * 3, d), 2600) * flutter
    trill *= env(d, [(0, 0), (0.03, 1), (0.17, 0.8), (d, 0)])
    pd = 0.62
    beat = np.clip(np.sin(2 * np.pi * 23 * axis(pd)), 0, 1) ** 1.5
    purr = lowpass(noise(pd), 420) * beat * env(pd, [(0, 0), (0.12, 1), (0.42, 0.8), (pd, 0)]) * 2.4
    hum = sine(92, pd) * beat * env(pd, [(0, 0), (0.12, 0.5), (pd, 0)])
    return reverb(layer(trill * 0.6, at(purr + hum * 0.6, 0.18)), 0.4, 0.1)


@sound("pet_boop")
def _pet_boop():
    """A blob, a golem or a ghost, patted: two round notes, like a finger on a bubble."""
    def boop(f, d=0.15):
        c = glide(f * 0.86, f, d, 0.35)
        return (sine(c, d) + 0.18 * triangle(c * 2, d)) * env(d, [(0, 0), (0.008, 1), (0.06, 0.55), (d, 0)])
    return reverb(layer(boop(520), at(boop(780, 0.2) * 0.9, 0.12)) * 0.75, 0.7, 0.2)


@sound("yawn")
def _yawn():
    """The hero, with nothing to do: a sleepy breath in, and a long soft sigh coming down."""
    a = 0.55
    b = 0.95
    into = bandpass(noise(a), 500, 2200) * env(a, [(0, 0), (0.35, 0.8), (a, 0.1)]) * 0.5
    fall = glide(330, 165, b, 0.8) * (1 + 0.006 * np.sin(2 * np.pi * 5 * axis(b)))
    voice = saw(fall, b)
    ah = bandpass(voice, 420, 900) * 1.1 + bandpass(voice, 1000, 1500) * 0.35
    ah = ah * env(b, [(0, 0), (0.12, 1), (0.45, 0.7), (b, 0)])
    breath = bandpass(noise(b), 700, 3000) * env(b, [(0, 0), (0.1, 0.5), (b, 0)]) * 0.35
    return reverb(layer(into, at(ah * 0.55 + breath, 0.42)), 0.5, 0.12)


@sound("hat")
def _hat():
    """A hat going on: a soft puff of felt and a small, satisfied tap."""
    puff = bandpass(noise(0.16), 250, 1500) * env(0.16, [(0, 0), (0.03, 1), (0.16, 0)]) * 0.9
    tap = layer(knock(260, 0.07), sine(glide(240, 150, 0.09), 0.09) * decay(0.09, 0.03) * 0.5)
    tick = chime(1980, 0.35, 0.09, 0.5) * 0.16
    return reverb(layer(puff, at(tap * 0.7, 0.1), at(tick, 0.15)), 0.4, 0.12)


@sound("shutter")
def _shutter():
    """A brass box camera: the lever, the blade out and back, and the little spring settling."""
    out = click(0.012, 1800, 8000) * 0.9
    back = layer(click(0.01, 1200, 6000) * 0.8, knock(520, 0.05) * 0.5)
    whirr = bandpass(noise(0.09), 2500, 7000) * env(0.09, [(0, 0), (0.02, 0.35), (0.09, 0)])
    spring = _clang(2900, 0.2, 0.4) * 0.07
    return reverb(layer(knock(340, 0.05) * 0.4, at(out, 0.03), at(whirr, 0.035), at(back, 0.11), at(spring, 0.12)), 0.35, 0.1)


@sound("page_full")
def _page_full():
    """A page of the bestiary filled: a quick scratch of the pen, a stamp coming down, and a bright note of approval."""
    pen = bandpass(noise(0.3), 2600, 7000) * (0.4 + 0.6 * np.clip(np.sin(2 * np.pi * 15 * axis(0.3)), 0, 1)) * env(0.3, [(0, 0), (0.04, 0.5), (0.3, 0)])
    press = layer(thump(170, 70, 0.16, 0.05), knock(240, 0.09)) * 0.9
    note = arpeggio([76, 83, 88], 0.06, chime, 0.95, dur=0.9, tau=0.28)
    return reverb(layer(pen * 0.7, at(press, 0.32), at(note * 0.45, 0.42)), 1.4, 0.24)


@sound("trophy")
def _trophy():
    """One for the shelf: a small brass fanfare, two short and one long, with a polish of glitter."""
    def horn(midi, d):
        f = vibrato(hz(midi), d, rate=5.4, depth=0.004, delay=0.2)
        x = saw(f, d) * 0.6 + saw(f * 1.004, d) * 0.4
        body = lowpass(x, 900) + bandpass(x, 900, 2600) * env(d, [(0, 0), (0.05, 0.9), (d, 0.35)])
        return body * adsr(d, 0.018, 0.08, 0.75, 0.09)
    line = layer(horn(67, 0.13), at(horn(67, 0.13), 0.15), at(horn(74, 0.75), 0.3), at(horn(71, 0.75) * 0.6, 0.3), at(horn(62, 0.75) * 0.5, 0.3))
    ring = layer(chime(hz(86), 1.2, 0.45, 0.7), chime(hz(91), 1.2, 0.4, 0.6) * 0.7) * 0.22
    return reverb(layer(line * 0.4, at(ring, 0.32), at(sparkle(0.7, 7, 3400, 7000, 0.08) * 0.18, 0.4)), 1.6, 0.27)


@sound("unveil")
def _unveil():
    """The sheet comes off the statue: a sweep of cloth, then the whole square going 'ooh' in brass and bells."""
    cloth = whoosh(0.55, 500, 3600, peak_at=0.6, q=0.8) * 0.9
    chord = np.zeros(n_of(1.9))
    for k, m in enumerate((55, 62, 67, 71, 74, 79)):
        f = vibrato(hz(m), 1.9, rate=4.8, depth=0.004, delay=0.3)
        tone = lowpass(saw(f, 1.9), 1500) * env(1.9, [(0, 0), (0.09 + k * 0.015, 1), (0.9, 0.7), (1.9, 0)])
        chord += tone * (0.3 - k * 0.025)
    bells = arpeggio([79, 83, 86, 91], 0.07, chime, 0.95, dur=1.2, tau=0.4)
    return reverb(layer(cloth, at(chord * 0.6, 0.36), at(bells * 0.35, 0.42), at(sparkle(1.0, 10, 3200, 7200, 0.09) * 0.2, 0.5)), 2.0, 0.3)


@sound("party_horn")
def _party_horn():
    """Somebody unrolls a paper horn, the whole table claps, and the candles sparkle."""
    d = 0.6
    f = glide(330, 415, d, 0.3) * (1 + 0.02 * np.sin(2 * np.pi * 31 * axis(d)))
    toot = bandpass(drive(saw(f, d), 3.0), 500, 2800) * env(d, [(0, 0), (0.03, 1), (0.45, 0.9), (d, 0)])
    claps = np.zeros(n_of(1.1))
    r = rng()
    for i in range(26):
        k = n_of(0.35 + r.random() * 0.68)
        c = bandpass(noise(0.03), 900 + r.random() * 700, 3200) * decay(0.03, 0.008) * (0.4 + 0.6 * r.random())
        claps[k: k + len(c)] += c[: len(claps) - k]
    tune = arpeggio([72, 76, 79, 84], 0.09, chime, 0.95, dur=0.8, tau=0.24)
    return reverb(layer(toot * 0.5, claps * 0.8, at(tune * 0.38, 0.5), at(sparkle(0.6, 7, 3400, 7200, 0.08) * 0.2, 0.7)), 1.0, 0.2)


@sound("bell_ring")
def _bell_ring():
    """The rematch bell: the rope creaks, then two strokes of good brass, the second with somebody's name on it."""
    creak = bandpass(saw(glide(120, 150, 0.16), 0.16), 300, 1400) * env(0.16, [(0, 0), (0.05, 0.4), (0.16, 0)]) * 0.3
    stroke = layer(bell(392, 2.2, 0.8, 1.41, 1.8), bell(784, 1.6, 0.5, 2.0, 1.0) * 0.35, knock(500, 0.05) * 0.5)
    return reverb(layer(creak, at(stroke * 0.75, 0.12), at(stroke * 0.9, 0.52)), 1.9, 0.27)
