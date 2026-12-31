"""The memories and dreams (192x108): small paintings that tell what happened long ago, up to the first
morning. The people in them are cut from the same cloth as the great foes, everything else comes off the maps.
"""
import math

import numpy as np

from px import Pix, rgba, mix, darker, hash2, smooth_noise
import palette as P
from clay import Clay, fur
from houses import ramp, tone
from painter import Easel, rolling, crowns, pines, lit, put, halo, flame, across
import aloft
import title

VW, VH = 192, 108
INK = P.INK

SKIN = ramp("6e4a42", "9c6a56", "cc9676", "ecc09c", "fbe0c4")
GOLD = ramp("4a2f12", "7c521a", "b4801f", "dca838", "f6d470", "fff0b8")
WHITE = ramp("5c5870", "8c88a2", "bcb8cc", "e2e0ec", "fbfaff")
BROWN = ramp("2a1814", "46281e", "6a3e2a", "8e5a3c", "b08058")
RUST = ramp("3a1614", "6a2a1e", "9c4428", "c86a3c", "e89a64")
SKY = ramp("1e2c4e", "2e4a78", "4a78a6", "78aed0", "b0dcec", "e6f8fa")
BLUE = ramp("16203e", "22345e", "345488", "5080b4", "84b2d8")
PLUM = ramp("241636", "3c2452", "5c3a78", "82589e", "ac84c4")
POLE = ramp("1a1426", "2c2238", "46384e", "66566a")


# --- the people --------------------------------------------------------------------------------------

def vigil(pose="stand", old=True, w=56, h=52):
    """The lamplighter: a tall hat, a long robe, a staff with a lantern. Stands with his feet on the last row."""
    c = Clay(w, h, steps=3)
    x, b = w // 2, h - 1
    hair = WHITE if old else BROWN
    robe = GOLD
    if pose == "back":
        c.limb([(x - 6, b - 27, 2.6), (x - 8, b - 19, 2.4), (x - 7, b - 13, 2.0)], robe, z=1)
        c.cloth([(b - 30, x - 5, x + 5), (b - 20, x - 6.5, x + 6.5), (b, x - 10, x + 10)], robe, z=3, folds=5, deep=0.9, phase=0.5)
        c.ball(x, b - 35, 4.6, 5, hair, z=6)
        c.cloth([(b - 35, x - 4.6, x + 4.6), (b - 27, x - 5.4, x + 5.4), (b - 21, x - 3, x + 3)], hair, z=6.5, folds=4, deep=0.7)
        c.limb([(x + 6, b - 27, 2.6), (x + 9, b - 22, 2.3), (x + 11, b - 20, 1.9)], robe, z=5)
        c.ball(x + 12, b - 20, 1.6, 1.6, SKIN, z=8)
        staff = x + 12
    elif pose == "reach":
        c.cloth([(b - 30, x - 5, x + 5), (b - 20, x - 6.5, x + 6), (b, x - 11, x + 9)], robe, z=2, folds=5, deep=0.9, phase=0.2, sway=0.6)
        c.limb([(x - 5, b - 27, 2.6), (x - 9, b - 21, 2.4), (x - 10, b - 14, 1.9)], robe, z=1)
        c.ball(x - 10.5, b - 12.5, 1.6, 1.6, SKIN, z=4)
        c.ball(x + 1, b - 35, 4.4, 4.8, SKIN, z=6)
        c.ball(x - 1.4, b - 35.5, 4.6, 5, hair, z=5.4)
        c.cloth([(b - 35, x - 6, x - 1), (b - 24, x - 7, x - 1)], hair, z=5, folds=3)
        c.limb([(x + 2.5, b - 32, 2.8), (x + 3, b - 27, 2.2), (x + 3.4, b - 23, 0.8)], hair, z=9)
        # the sleeve falls back from the arm that holds the sun
        c.limb([(x + 5, b - 28, 2.8), (x + 10, b - 34, 2.6), (x + 12, b - 39, 2.8)], robe, z=7)
        c.limb([(x + 12, b - 39, 1.3), (x + 13, b - 44, 1.2)], SKIN, z=9)
        c.ball(x + 13.4, b - 45.5, 1.9, 1.6, SKIN, z=10)
        staff = None
    else:
        c.limb([(x - 5, b - 27, 2.6), (x - 9, b - 21, 2.4), (x - 7, b - 15, 2.0)], robe, z=1)
        c.cloth([(b - 30, x - 5, x + 5), (b - 20, x - 6.5, x + 6.5), (b, x - 10, x + 10)], robe, z=2, folds=5, deep=0.9, phase=0.2)
        c.ball(x + 0.6, b - 35, 4.4, 4.8, SKIN, z=6)
        c.ball(x - 1.6, b - 35.6, 4.6, 5, hair, z=5.4)
        c.cloth([(b - 35, x - 6, x - 1), (b - 25, x - 6.4, x - 1)], hair, z=5, folds=3)
        if old:
            c.limb([(x + 2, b - 32, 2.9), (x + 2.6, b - 26, 2.4), (x + 3, b - 20, 0.8)], hair, z=9)
        else:
            c.limb([(x + 1.6, b - 31.6, 2.7), (x + 2.2, b - 29.4, 1.4)], hair, z=9)
        c.limb([(x + 5, b - 27, 2.6), (x + 9, b - 22, 2.3), (x + 11, b - 21, 1.9)], robe, z=7)
        c.ball(x + 12, b - 21, 1.6, 1.6, SKIN, z=9)
        staff = x + 12
    # the hat
    c.ball(x + 0.4, b - 38.4, 8, 1.7, robe, z=11, rz=2, mid=2.4)
    c.limb([(x + 0.4, b - 39.5, 3.8), (x + 0.4, b - 45, 2.6)], robe, z=10)
    if staff:
        c.limb([(staff, b - 1, 0.8), (staff, b - 38, 0.8)], BROWN, z=8.5)
    p = c.done()
    if pose == "stand":
        p.set(x + 3, b - 35, INK)
        p.set(x + 3, b - 34, INK)
    if staff:
        cage(p, staff, b - 40)
    return p


def cage(p, x, y, on=True):
    """The lantern on top of a staff."""
    for yy in range(-2, 4):
        for xx in range(-2, 3):
            if abs(xx) == 2 and yy in (-2, 3):
                continue
            c = P.LANTERN[5] if abs(xx) < 1 and 0 <= yy < 3 else P.LANTERN[4] if abs(xx) < 2 and -1 <= yy < 3 else POLE[1]
            p.set(x + xx, y + yy, c if on or c == POLE[1] else POLE[2])
    p.hline(x - 1, x + 1, y - 3, POLE[1])


def ama(pose="stand", w=44, h=44):
    """She laughed at everything: red hair, a sky blue dress, bare arms."""
    c = Clay(w, h, steps=3)
    x, b = w // 2, h - 1
    if pose == "lying":
        c = Clay(48, 20, steps=3)
        c.limb([(9, 14, 3.4), (20, 14.4, 4.0), (30, 15, 3.4), (41, 16, 2.0)], SKY, z=2, look=fur(0.1, 0.6, 3, 9, 2))
        c.ball(6, 11.4, 3.6, 3.4, SKIN, z=6)
        c.ball(4.4, 11, 4.2, 3.8, RUST, z=4)
        c.limb([(3, 13, 2.6), (1.5, 16, 1.6)], RUST, z=5)
        c.limb([(12, 11.4, 1.5), (18, 11, 1.3), (22, 11.8, 1.4)], SKIN, z=8)
        c.ball(42.4, 15.6, 1.6, 1.4, SKIN, z=5)
        p = c.done()
        p.hline(6, 7, 11, darker(SKIN[2], 0.35))
        return p
    if pose == "back":
        c.cloth([(b - 25, x - 4, x + 4), (b - 17, x - 3.6, x + 3.6), (b - 3, x - 8.5, x + 8.5)], SKY, z=2, folds=5, deep=0.9, phase=1.0)
        c.ball(x, b - 30, 4.4, 4.6, RUST, z=6)
        c.cloth([(b - 30, x - 4.6, x + 4.6), (b - 20, x - 5, x + 5), (b - 15, x - 2.6, x + 2.6)], RUST, z=6.5, folds=5, deep=0.8)
        c.limb([(x - 4, b - 23, 1.6), (x - 7.5, b - 18, 1.3), (x - 7, b - 13, 1.2)], SKIN, z=1)
        c.limb([(x + 4, b - 23, 1.6), (x + 8, b - 19, 1.3), (x + 11, b - 20, 1.2)], SKIN, z=1)
        c.limb([(x - 2, b - 4, 1.2), (x - 2, b, 1.1)], SKIN, z=1)
        c.limb([(x + 2, b - 4, 1.2), (x + 2, b, 1.1)], SKIN, z=1)
        return c.done()
    c.cloth([(b - 25, x - 4, x + 4), (b - 17, x - 3.6, x + 3.6), (b - 3, x - 8.5, x + 7.5)], SKY, z=2, folds=5, deep=0.9, phase=0.6, sway=-0.8)
    c.ball(x - 0.8, b - 30, 4.0, 4.4, SKIN, z=6)
    c.ball(x + 1.2, b - 30.8, 4.6, 4.8, RUST, z=5.4)
    c.cloth([(b - 31, x + 1, x + 6.4), (b - 21, x + 1.6, x + 8.4), (b - 16, x + 4, x + 7)], RUST, z=5, folds=4, deep=0.8)
    c.limb([(x + 3, b - 23, 1.6), (x + 7, b - 19, 1.3), (x + 11, b - 22, 1.2)], SKIN, z=8)
    c.limb([(x - 3, b - 23, 1.6), (x - 7, b - 20, 1.3), (x - 11, b - 24, 1.2)], SKIN, z=8)
    c.limb([(x - 2, b - 4, 1.2), (x - 3, b, 1.1)], SKIN, z=1)
    c.limb([(x + 2, b - 4, 1.2), (x + 3, b, 1.1)], SKIN, z=1)
    p = c.done()
    p.set(x - 3, b - 31, INK)
    p.set(x - 3, b - 30, INK)
    p.hline(x - 4, x - 3, b - 28, P.RED[2])
    return p


def girl(pose="stand", w=36, h=34):
    """Odile, sixty years ago: a coat that is a little too big, her hair in a bun, a lantern held out in front."""
    c = Clay(w, h, steps=3)
    x, b = w // 2, h - 1
    s = 1 if pose == "stand" else -1
    c.limb([(x - 2, b - 5, 1.4), (x - 2.2 * s, b, 1.3)], BROWN, z=1)
    c.limb([(x + 2, b - 5, 1.4), (x + 2.6 * s, b, 1.3)], BROWN, z=1)
    c.cloth([(b - 18, x - 3.6, x + 3.6), (b - 11, x - 4.4, x + 4.4), (b - 4, x - 6.4, x + 6.4)], BLUE, z=2, folds=4, deep=0.8, phase=0.4)
    c.ball(x + 0.6 * s, b - 22, 3.7, 4.0, SKIN, z=6)
    c.ball(x - 1.0 * s, b - 22.8, 4.0, 4.2, BROWN, z=5.4)
    c.ball(x - 2.6 * s, b - 27, 2.1, 2.0, BROWN, z=6)
    c.limb([(x - 3 * s, b - 17.4, 1.8), (x + 3 * s, b - 16.6, 1.8)], ramp("4a1420", "7c2430", "ac3c40", "d8645a"), z=8)
    c.limb([(x + 3 * s, b - 16, 1.7), (x + 7 * s, b - 13, 1.5), (x + 9 * s, b - 15, 1.2)], BLUE, z=7)
    c.ball(x + 10 * s, b - 15.4, 1.2, 1.2, SKIN, z=9)
    p = c.done()
    lx, ly = x + 10 * s, b - 12
    p.vline(lx, ly - 2, ly - 1, POLE[1])
    for yy in range(5):
        for xx in range(-1, 2):
            p.set(lx + xx, ly + yy, P.LANTERN[5] if xx == 0 and 0 < yy < 4 else P.LANTERN[3] if 0 < yy < 4 else POLE[1])
    p.set(x + int(2.4 * s), b - 22, INK)
    p.set(x + int(2.4 * s), b - 21, INK)
    return p, lx - x, h - 1 - ly - 2


# --- small things in the distance --------------------------------------------------------------------

def post(p, x, base, tall, on, size=1):
    """A lamp by the road. Near ones are taller and have a proper head on them."""
    for y in range(int(base - tall), int(base) + 1):
        p.set(x, y, POLE[1])
        if size > 1:
            p.set(x + 1, y, POLE[0])
    top = int(base - tall)
    if size > 1:
        p.hline(x - 1, x + 2, int(base), POLE[2])
        for yy in range(5):
            for xx in range(-1, 3):
                inside = 0 <= xx <= 1 and 0 < yy < 4
                p.set(x + xx, top - 4 + yy, (P.LANTERN[5 if xx == 0 else 4] if on else POLE[3]) if inside else POLE[1])
        p.hline(x, x + 1, top - 5, POLE[1])
        if on:
            halo(p, x + 1, top - 2, 15, 12, P.LANTERN[3], 0.55)
            for yy in range(1, 4):
                p.set(x, top - 4 + yy, P.LANTERN[5])
                p.set(x + 1, top - 4 + yy, P.LANTERN[4])
    elif on:
        flame(p, x, top - 1, 5 + tall * 0.6, 0.6)
    else:
        p.set(x, top - 1, POLE[2])


def isle(e, cx, y, w, grass, rock, seed, air, much, deep=0.8, under=None):
    """Another island floating a long way off: the same ribs of rock and lip of turf as everywhere, seen through the
    air of the scene."""
    seed = int(seed)
    x0, x1 = int(cx - w / 2), int(cx + w / 2)
    cap = max(1, int(round(w * 0.05)))

    def top(x):
        t = max(-0.999, min(0.999, (x + 0.5 - cx) / (w / 2)))
        return y - math.sqrt(1 - t * t) * w * 0.05 + (smooth_noise(x, 1, max(2.0, w / 6.0), seed) - 0.5) * w * 0.07

    p = Pix(e.w, e.h)
    aloft.ribs(p, x0 + 1, x1 - 1, lambda x: int(top(x)) + cap, w * deep * 0.62, rock, seed, wide=max(3.0, w / 11.0), rim=rgba(under) if under else None,
               much=0.62, lobes=2.6)
    for x in range(x0, x1 + 1):
        t = (x + 0.5 - cx) / (w / 2)
        for yy in range(int(top(x)), int(top(x)) + cap + 1):
            k = len(grass) - 1.1 - t * 0.5 - (yy - int(top(x))) * 0.6 + (0.5 if hash2(x // 2, 3, seed) > 0.7 else 0)
            p.set(x, yy, aloft.step(grass, k))
    aloft.drape(p, x0 + 1, x1 - 1, lambda x: int(top(x)) + cap, grass, seed, long=max(2, int(w / 18)), shade=rock[0])
    far = np.array(rgba(air)[:3], dtype=float)
    for x in range(max(0, x0 - 1), min(e.w, x1 + 2)):
        for yy in range(max(0, int(y - w * 0.2)), min(e.h, int(y + w * deep) + 6)):
            q = p.p[x, yy]
            if q[3]:
                c = np.array(q[:3], dtype=float)
                e.c[yy, x] = c + (far - c) * much
    return lambda x: top(max(0, min(e.w - 1, int(x))))


def heads(p, x0, x1, y, seed, r, colours, much=1.0):
    """Tufts of cloud along a line, for standing knee deep in."""
    x = x0
    i = 0
    while x < x1:
        q = r * (0.6 + 0.8 * hash2(i, 1, seed))
        cy = y + hash2(i, 2, seed) * r * 0.5
        for yy in range(int(-q), int(q * 0.7)):
            for xx in range(int(-q * 1.7), int(q * 1.7) + 1):
                d = (xx / (q * 1.7)) ** 2 + (yy / q) ** 2
                if d <= 1:
                    k = 2.4 - yy / q * 1.3 - xx / q * 0.3
                    p.set(int(x + xx), int(cy + yy), tone(colours, k))
        x += q * 1.8
        i += 1


NIGHT = ["05040f", "0b0920", "151236", "231c50", "3a2c68"]
LATE = ["1a1440", "44285e", "8c4668", "dc8064", "fbc684"]
EMBER = ["1c0f30", "4a1c40", "8c343e", "d0603a", "f8a850", "ffdc90"]


# --- two lamplighters -----------------------------------------------------------------------------------

def lamplighters_1(S):
    """They walk the isles together, and wherever they went, lanterns came alight behind them."""
    e = Easel(VW, VH)
    e.sky(LATE, 78, 0.13, 3)
    e.stars(60, 40, 5)
    e.glow(168, 74, 110, 46, "ffe2b0", 0.7)
    isle(e, 36, 30, 34, ramp("2a3a4e", "3c5460", "58746c"), ramp("2a1c3e", "44305a", "60486e"), 4, "8c5a78", 0.45, under="f0a070")
    isle(e, 82, 20, 20, ramp("2a3a4e", "3c5460", "58746c"), ramp("2a1c3e", "44305a", "60486e"), 8, "8c5a78", 0.6, under="f0a070")
    far = crowns(rolling(VW, 72, (4, 150, 0.4), (1.5, 47, 1)), 4, 2, 5, 0.8)
    e.land(far, ramp("4a2c58", "6a3c62", "98566a", "d08470"), 3, 1.6, rim=1.0, mist="e08a68", thick=0.7, deep=16)
    mid = crowns(rolling(VW, 80, (5, 170, 2.6), (1.6, 60, 0.2)), 9, 2, 6, 0.35, x0=96)
    e.land(mid, ramp("2c1f44", "443058", "6a4866", "a86c6a"), 5, 1.8, rim=1.0, mist="a0606c", thick=0.35, deep=24)
    near = rolling(VW, 93, (3.5, 210, 3.6), (1.2, 70, 1))
    e.land(near, ramp("1a1430", "2a2442", "3c3a50", "5a5a5c", "88785e"), 7, 2.0, rim=1.3, grain=0.7, size=4, deep=22)
    # the road, winding back to where they came from
    for x in range(VW):
        t = max(0.0, min(1.0, x / 130.0))
        y0 = near[x] + 1.5 + t * 3
        w = 1.2 + t * 5.5
        for y in range(int(y0), min(VH, int(y0 + w) + 1)):
            k = 2.0 + (hash2(x // 2, y, 3) - 0.5) * 1.2 + (0.8 if y == int(y0) else 0)
            e.c[y, x] = np.array(tone(ramp("4a3444", "6a4c50", "94705c", "c49c70"), k)[:3], dtype=float)
    p = e.done()
    for (x, tall, size) in ((6, 9, 1), (20, 11, 1), (37, 14, 1), (58, 18, 1), (84, 24, 2)):
        post(p, x, near[x] + 1, tall, True, size)
    post(p, 172, near[172] + 2, 30, False, 2)
    put(p, lit(vigil("stand", old=False).img, rgba("2a1c3e"), 0.42, rgba("ffc88a"), 1, 0.6, keep=225), 118, near[118] + 7)
    put(p, lit(ama("stand").img, rgba("2a1c3e"), 0.34, rgba("ffc88a"), 1, 0.6), 146, near[146] + 7)
    halo(p, 130, near[118] - 32, 16, 13, P.LANTERN[3], 0.5)
    for x in range(0, VW, 3):
        tuft(p, x + int(hash2(x, 1, 2) * 3), VH - int(hash2(x, 2, 2) * 5), 2 + int(hash2(x, 3, 2) * 4), (rgba("140f26"), rgba("241d3a")))
    return p


def tuft(p, x, y, tall, colours):
    for k in range(3):
        lean = (k - 1) * 0.35
        for i in range(tall - (k % 2)):
            p.set(int(x + k - 1 + lean * i), y - i, colours[1 if i > tall - 3 else 0])


def lamplighters_2(S):
    """The moment the sun touches the edge of the world: two people sit on the rim and look."""
    e = Easel(VW, VH)
    e.sky(EMBER, 74, 0.1, 5)
    e.stars(36, 26, 7, 0.7)
    e.glow(120, 72, 120, 60, "ffe9b0", 0.85, 1.6)
    e.disc(120, 70, 17)
    e.rays(120, 70, "fff0c0", 0.28, 3, 120)
    for (x, y, w) in ((30, 46, 30), (168, 40, 24), (70, 58, 16)):
        isle(e, x, y, w, ramp("3a2a48", "5a3e54", "84585a"), ramp("2e1838", "4a2844", "74404a"), int(x), "c8603c", 0.35, under="ffc070")
    p = e.done()
    # a sea of cloud with the sun half in it
    sea(p, 74, ramp("3a1c3e", "6a2e48", "a84a48", "e08a50", "fcc878", "fff0c0"), 4, sun=120)
    for (x, y) in ((24, 45), (33, 45), (166, 39), (71, 57)):
        flame(p, x, int(y) - 2, 6, 0.6)
    # the edge of the island they sit on
    for x in range(0, 108):
        y0 = 88 + math.sin(x * 0.06) * 1.4 + max(0, x - 92) * 0.5
        for y in range(int(y0), VH):
            d = y - y0
            gone = 107 - x - d * 0.55 - hash2(x // 3, y // 3, 4) * 3
            if gone < 0:
                continue
            k = (2.6 - d * 0.5 if d < 5 else 1.6 - d * 0.05) + (hash2(x, y, 5) - 0.5) * 0.8 + (1.4 if gone < 2 else 0)
            p.set(x, y, tone(ramp("140c22", "241636", "3a2444", "684048", "c07a50") if d >= 5 else ramp("1a1430", "2a2840", "44444a", "8a6c50", "e0a860"), k))
        if hash2(x, 7, 1) > 0.5:
            tuft(p, x, int(y0), 2 + int(hash2(x, 8, 1) * 3), (rgba("1e1a34"), rgba("5a4446")))
    him = vigil("back", old=False).img.crop((0, 0, 56, 38))
    her = ama("back").img.crop((0, 0, 44, 32))
    put(p, lit(him, rgba("241236"), 0.55, rgba("ffcf88"), 1, 0.8, keep=225), 66, 90)
    put(p, lit(her, rgba("241236"), 0.5, rgba("ffcf88"), 1, 0.8), 87, 90)
    halo(p, 78, 61, 13, 11, P.LANTERN[3], 0.4)
    return p


def sea(p, y0, colours, seed, sun=None, h=None):
    """Clouds from a line down to the bottom of the picture, brightest where the sun is on them."""
    rows = []
    y, r = y0, 2.6
    while y < (h or p.h) + r:
        x = -r
        i = 0
        while x < p.w + r:
            q = r * (0.7 + 0.7 * hash2(i, int(y), seed))
            rows.append((x, y + q * 0.6 + hash2(i, int(y), seed + 1) * r * 0.5, q))
            x += q * 1.7
            i += 1
        y += r * 0.85
        r *= 1.22
    for (cx, cy, q) in rows:
        near = max(0.0, 1 - abs(cx - sun) / (p.w * 0.45)) if sun is not None else 0.4
        far = 1 - (cy - y0) / max(1.0, (h or p.h) - y0)
        for yy in range(int(-q), int(q * 1.6)):
            for xx in range(int(-q * 1.5), int(q * 1.5) + 1):
                dx, dy = xx / (q * 1.5), yy / q
                if dx * dx + min(0, dy) ** 2 > 1 or int(cy + yy) < y0:
                    continue
                k = 0.5 + near * 2.4 * (0.35 + 0.65 * far) + far * 0.8 - max(-0.8, dy) * 0.9
                k = math.floor(k * 2 + (((int(cx + xx) * 2 + int(cy + yy) * 3) % 4) + 0.5) / 4) / 2
                p.set(int(cx + xx), int(cy + yy), tone(colours, k))


def lamplighters_3(S):
    """The top of the sky in winter. She is gone, and he has reached up and caught the sun."""
    e = Easel(VW, VH)
    e.sky(["0a0618", "1e0e30", "4a1c40", "8c3a44", "d8743e"], 96, 0.08, 8)
    e.stars(70, 50, 11)
    sx, sy = 113, 34
    e.glow(sx, sy, 100, 74, "ffb060", 0.62, 1.5)
    e.glow(sx, sy, 48, 38, "ffe6a8", 0.85, 1.5)
    e.rays(sx, sy, "ffeec0", 0.45, 5, 96, 11)
    ridge = pines(rolling(VW, 88, (5, 130, 1.9), (2, 44, 0.4)), 3, 7, 13, 0.4)
    e.land(ridge, ramp("1e1230", "34203e", "583446", "9c5c4c"), 4, 1.4, rim=1.2, mist="a04c48", thick=0.4, deep=20)
    snow = rolling(VW, 90, (5, 230, 3.9), (1.2, 61, 2))
    e.land(snow, ramp("3a2c52", "5e4a70", "8c7490", "c8aeb0", "f4dcc0"), 6, 2.0, rim=1.4, grain=0.35, size=9, deep=26, fall=1.6)
    p = e.done()
    put(p, lit(ama("lying").img, rgba("3a2248"), 0.42, rgba("ffd9a0"), -1, 0.5), 146, snow[146] + 5)
    # his staff lies in the snow, its light gone into his hand
    for i in range(30):
        x = 62 + i
        y = snow[x] + 3 - i * 0.05
        p.set(x, int(y), BROWN[2])
        p.set(x, int(y) + 1, BROWN[0])
    cage(p, 60, int(snow[60]) + 1, on=False)
    him = vigil("reach").img
    put(p, lit(him, rgba("2a1438"), 0.46, rgba("ffdc98"), 1, 0.85), 99, snow[99] + 3)
    for y in range(-9, 10):
        for x in range(-9, 10):
            d = math.hypot(x, y)
            if d <= 7.4:
                p.set(sx + x, sy - 2 + y, P.WHITE if d < 3.6 else P.LANTERN[5] if d < 5.8 else P.LANTERN[4])
    # fingers over the light
    for (x, y) in ((-3, 5), (-2, 6), (0, 6), (2, 6), (3, 5), (-3, 6), (3, 6)):
        p.set(sx + x, sy - 2 + y, SKIN[3])
    for i in range(46):
        x, y = int(hash2(i, 1, 6) * VW), int(hash2(i, 2, 6) * VH)
        p.set(x, y, rgba("fff4e0", 210) if math.hypot(x - sx, y - sy) < 60 else rgba("c8b4d0", 170))
    return p


# --- the journal ----------------------------------------------------------------------------------------

def journal_1(S):
    """A desk at the top of the sky: the book, a candle, and a window with a sunset that doesn't move."""
    e = Easel(VW, VH)
    e.c = across(["160f1e", "241724", "36222a"], (e.y / VH))
    e.c = e.c * (1 - 0.18 * ((np.floor(e.x / 17) % 2 == 0) & (e.y < 78)))[..., None]
    e.glow(150, 58, 110, 70, "b8703a", 0.55, 1.4)
    p = e.done()
    # the window
    w = Easel(46, 52)
    w.sky(EMBER, 50, 0.1, 4)
    w.disc(23, 43, 9)
    w.glow(23, 43, 40, 34, "ffe6a8", 0.6)
    pic = w.done()
    p.rect(17, 8, 52, 58, BROWN[0])
    p.rect(18, 9, 50, 56, BROWN[2])
    p.rect(19, 10, 48, 54, BROWN[1])
    p.paste(pic, 20, 11)
    p.vline(42, 11, 62, BROWN[1])
    p.vline(43, 11, 62, BROWN[2])
    p.hline(20, 65, 34, BROWN[1])
    p.hline(20, 65, 35, BROWN[2])
    p.rect(14, 66, 58, 3, BROWN[3])
    p.hline(14, 71, 69, BROWN[0])
    # light from it on the desk
    for y in range(78, VH):
        for x in range(VW):
            board = (y - 78) // 7
            end = (x + board * 37) % 96
            k = 1.9 + (hash2((x + board * 37) // 96, board, 4) - 0.5) * 0.6 + (hash2(x // 11, y, 6) - 0.5) * 0.35 + (0.5 if y == 78 else 0)
            k -= 0.8 if (y - 78) % 7 == 6 or end == 0 else 0
            k += 1.1 * max(0.0, 1 - math.hypot((x - 146) / 60, (y - 86) / 24)) + 0.7 * max(0.0, 1 - math.hypot((x - 44) / 40, (y - 84) / 14))
            k -= max(0, y - 94) * 0.05
            k = math.floor(k * 2 + (((x * 2 + y * 3) % 4) + 0.5) / 4) / 2
            p.set(x, y, tone(ramp("20120f", "3a2018", "5a3424", "825034", "b07a4c", "dca668"), k))
    # the book, open in the candle light
    paper = ramp("7c5e42", "a88860", "d0b484", "ecd8ac", "fbf0d0")
    for side in (-1, 1):
        for i in range(44):
            lift = math.sin(min(1, i / 16) * math.pi / 2) * 3 - i * 0.03
            x = 92 + side * i
            top, bottom = 72 - lift + i * 0.02, 96 - lift * 0.6 + i * 0.05
            for y in range(int(top), int(bottom) + 1):
                k = 3.0 + (0.6 if side > 0 else -0.15) - (1.4 if i < 2 else 0.7 if i < 5 else 0) + (0.3 if i > 14 else 0)
                p.set(x, y, tone(paper, k))
            for y in range(int(bottom) + 1, int(bottom) + 4):
                p.set(x, y, paper[1] if y % 2 else paper[0])
            p.set(x, int(bottom) + 4, INK)
    for side in (-1, 1):
        for row in range(6):
            n = (24, 30, 27, 31, 22, 14)[(row + (side > 0) * 2) % 6]
            for i in range(n):
                if hash2(i // 1, row * 7 + side, 3) > 0.26:
                    x = 92 - 38 + i if side < 0 else 92 + 8 + i
                    lift = math.sin(min(1, abs(x - 92) / 16) * math.pi / 2) * 3
                    p.set(x, int(76 + row * 3.2 - lift), rgba("5a4034"))
    # candle
    cx, cy = 152, 84
    p.ellipse(cx, cy + 1, 8, 2.6, P.GOLD[1])
    p.ellipse(cx, cy, 7, 2, P.GOLD[3])
    for y in range(cy - 20, cy):
        for x in range(-3, 4):
            p.set(cx + x, y, tone(ramp("a07850", "d0b080", "f0dcae", "fff6dc"), 2.6 - x * 0.35 - (y - cy + 20) * 0.03))
    p.set(cx - 3, cy - 12, rgba("fff6dc"))
    p.vline(cx, cy - 22, cy - 21, INK)
    halo(p, cx, cy - 26, 34, 30, P.LANTERN[3], 0.55)
    for (dy, r) in ((-23, 1.2), (-25, 1.8), (-27, 1.4), (-29, 0.8)):
        p.ellipse(cx + 0.5, cy + dy, r, 1.3, P.LANTERN[4])
    p.vline(cx, cy - 27, cy - 24, P.LANTERN[5])
    # ink and a feather
    p.rect(166, 80, 9, 8, POLE[1])
    p.rect(168, 77, 5, 3, POLE[2])
    p.hline(167, 172, 81, POLE[3])
    for i in range(24):
        t = i / 24
        x, y = 170 + int(t * t * 9), 78 - i
        half = max(0, math.sin(t * math.pi) * 2.8)
        for xx in range(int(-half), int(half) + 1):
            p.set(x + xx, y, tone(WHITE, 3.4 - xx * 0.4 - (1 if (i + xx) % 4 == 0 else 0)))
        p.set(x, y, WHITE[1])
    halo(p, 92, 84, 60, 20, P.LANTERN[4], 0.16)
    return p


def journal_2(S):
    """He holds on. Below him the lanterns go out, one by one."""
    e = Easel(VW, VH)
    e.sky(["12081e", "34122e", "7a2c38", "c8582e", "f6a048", "ffdf94"], 82, 0.1, 9)
    e.glow(96, 52, 120, 70, "ffdf98", 0.75, 1.5)
    e.disc(96, 50, 23)
    e.rays(96, 50, "fff2c8", 0.3, 9, 110, 13)
    for (x, y, w) in ((26, 78, 40), (166, 74, 36), (60, 92, 26), (136, 94, 30), (6, 98, 24), (188, 98, 26)):
        isle(e, x, y, w, ramp("1a1024", "2a1a30", "462a34"), ramp("140a1e", "22122a", "3c1e30"), x, "7a2c38", 0.12, under="d06a38")
    p = e.done()
    sea(p, 90, ramp("16091c", "2c1022", "4a1a28", "742c2c", "a84a32"), 21, sun=96)
    # most of them are dark now
    for (x, y, on) in ((18, 75, 0), (28, 75, 1), (36, 75, 0), (160, 71, 0), (170, 71, 0), (58, 89, 0), (66, 90, 0), (132, 91, 1), (142, 91, 0)):
        p.vline(x, y - 1, y + 2, INK)
        if on:
            flame(p, x, y - 2, 6, 0.55)
        else:
            p.set(x, y - 2, rgba("6a4a50"))
            p.set(x, y - 4, rgba("8a6a70", 150))
            p.set(x + 1, y - 6, rgba("8a6a70", 110))
            p.set(x, y - 8, rgba("8a6a70", 70))
    # the last step of the Still Court
    gold = ramp("241018", "4a2420", "8a4e28", "cc8a38", "f8cc70", "fff2c0")
    for y in range(84, VH):
        half = 34 + (y - 84) * 1.5
        for x in range(int(96 - half), int(96 + half) + 1):
            step = (y - 84) // 6
            k = 2.0 + (1.5 if (y - 84) % 6 == 0 else 0) - step * 0.3 + max(0.0, 1 - abs(x - 96) / 16) * 0.8
            k -= 0.6 if (x - 96 + 200) % 14 == 0 and (y - 84) % 6 else 0
            k = math.floor(k * 2 + (((x * 2 + y * 3) % 4) + 0.5) / 4) / 2
            p.set(x, y, tone(gold, k))
    for x in (56, 136):
        put(p, lit(S["p.still_statue"][0], rgba("30161e"), 0.5, rgba("ffcf88"), 1 if x < 96 else -1, 0.7), x, 90)
    put(p, lit(vigil("back").img, rgba("200c1c"), 0.62, rgba("ffe2a4"), 0, 0.85, keep=225), 96, 88)
    return p


# --- Odile ----------------------------------------------------------------------------------------------

def court(e, sx):
    """The golden path at the top of the sky, running up to the sun."""
    e.sky(EMBER, 72, 0.12, 6)
    e.stars(30, 24, 5, 0.6)
    e.glow(sx, 58, 130, 64, "ffe6a8", 0.8, 1.6)
    e.disc(sx, 54, 18)
    e.rays(sx, 54, "fff2c8", 0.26, 12, 120, 12)


def path(p, sx, y0, seed=3):
    gold = ramp("3a1a24", "6a3428", "a8642c", "e0a040", "fcd880", "fff6cc")
    sea(p, y0 - 4, ramp("2e1434", "562440", "92403e", "d47c44", "f8c070", "ffecb8"), seed, sun=sx)
    for y in range(y0, p.h):
        t = (y - y0) / (p.h - y0)
        mid = sx + (96 - sx) * t ** 1.3
        half = 5 + t ** 1.25 * 58
        row = math.log(1 + t * 9) * 5.2
        for x in range(int(mid - half), int(mid + half) + 1):
            u = (x - mid) / half
            k = 3.1 - t * 1.0 - abs(u) * 0.9 + (0.5 if u < 0 else 0)
            k -= 0.9 if row % 1 < 0.16 else 0
            k -= 0.6 if int((u + 1) * 3 + (int(row) % 2) * 0.5) != int((u + 1 - 1.1 / half) * 3 + (int(row) % 2) * 0.5) else 0
            k += 1.0 if abs(u) > 0.93 else 0
            k = math.floor(k * 2 + (((x * 2 + y * 3) % 4) + 0.5) / 4) / 2
            p.set(x, y, tone(gold, k))


def odile_1(S):
    """She asks him to come home. He doesn't turn around."""
    e = Easel(VW, VH)
    court(e, 138)
    p = e.done()
    path(p, 138, 70)
    put(p, lit(vigil("back").img, rgba("2a1024"), 0.6, rgba("ffe2a4"), 0, 0.85, keep=225), 138, 84)
    who, lx, ly = girl("stand")
    put(p, lit(who.img, rgba("2e1430"), 0.4, rgba("ffd9a0"), 1, 0.75, keep=225), 84, 97)
    halo(p, 84 + lx, 97 - ly, 17, 14, P.LANTERN[3], 0.5)
    # her shadow, long behind her
    for i in range(40):
        for y in range(3):
            x = 78 - i
            c = p.get(x, 96 + y + i // 12)
            if c[3] and hash2(x, y, 3) > i / 44:
                p.set(x, 96 + y + i // 12, mix(c, rgba("2a1028"), 0.45))
    return p


def odile_2(S):
    """Halfway down she stops and looks back."""
    e = Easel(VW, VH)
    court(e, 152)
    e.wash("2a1238", np.clip((90 - e.x) / 130, 0, 0.5))
    p = e.done()
    path(p, 152, 66, 7)
    put(p, lit(vigil("back").img.resize((38, 35), 0), rgba("2a1024"), 0.66, rgba("ffe2a4"), 0, 0.8, keep=225), 152, 74)
    who, lx, ly = girl("turned")
    # she faces him, but her feet still point the other way
    img = who.img.transpose(0)
    put(p, lit(img, rgba("2e1430"), 0.46, rgba("ffd9a0"), 1, 0.75, keep=225), 76, 102)
    halo(p, 76 - lx, 102 - ly, 18, 15, P.LANTERN[3], 0.55)
    # a tear, and nobody there to see it
    p.set(80, 81, rgba("d8f0ff"))
    return p


# --- the lanterns come back -------------------------------------------------------------------------------

def dawn_1(S):
    """On every isle, all at once, the lanterns come alight."""
    e = Easel(VW, VH)
    e.sky(NIGHT, VH, 0)
    e.band("5a4c98", 0.75, 0.42, 0.34, 9, 0.42)
    e.stars(190, 150, 12)
    spots = [(26, 84, 40), (58, 58, 26), (94, 76, 46), (76, 32, 18), (124, 46, 30), (152, 74, 34), (170, 36, 26), (118, 96, 24), (182, 98, 26), (20, 40, 20), (46, 18, 12), (144, 16, 14)]
    grass, rock = ramp("16283a", "22424a", "34625a", "58907a"), ramp("140f28", "221a3e", "36295a", "4c3c74")
    tops = [isle(e, x, y, w, grass, rock, x + y, "2a2260", 0.1 + max(0, 26 - w) * 0.02) for (x, y, w) in spots]
    p = e.done()
    # threads of light from isle to isle
    for (a, b) in ((0, 1), (1, 2), (1, 9), (9, 10), (3, 1), (3, 4), (2, 4), (4, 5), (5, 6), (6, 11), (2, 7), (5, 8)):
        (ax, ay, _), (bx, by, _) = spots[a], spots[b]
        n = int(math.hypot(bx - ax, by - ay) / 3)
        for i in range(1, n):
            t = i / n
            x, y = ax + (bx - ax) * t, ay - 3 + (by - ay) * t + math.sin(t * math.pi) * 5
            c = p.get(int(x), int(y))
            p.set(int(x), int(y), mix(c, P.LANTERN[3], 0.75 if i % 2 else 0.35))
    for (x, y, w), top in zip(spots, tops):
        n = max(1, w // 9)
        for i in range(n):
            px = int(x + (i - (n - 1) / 2) * w / (n + 0.6))
            py = int(top(px))
            if w > 24 and i % 2 == 0:
                hut(p, px + 3, py + 1, 5 + w // 14)
            p.vline(px, py - 3, py, POLE[2])
            flame(p, px, py - 5, 5 + w * 0.16, 0.75)
    return p


def hut(p, x, y, w):
    h = max(3, w * 2 // 3)
    p.rect(x, y - h, w, h, POLE[2])
    for k in range(h):
        p.hline(x - 1 + k, x + w - k, y - h - k, POLE[1] if k else POLE[3])
        if x - 1 + k >= x + w - k:
            break
    p.set(x + w // 2, y - h + 1, P.LANTERN[4])
    p.set(x + w // 2, y - h + 2, P.LANTERN[3])


def dawn_2(S):
    """Hearthstead: an old woman with a teapot steps outside, looks up, and laughs out loud."""
    e = Easel(VW, VH)
    e.sky(["070614", "100c2a", "1e1644", "35265e", "5c3a70"], 88, 0)
    e.band("6a5aa8", 0.5, -0.3, 0.3, 5, 0.3)
    e.stars(110, 80, 4)
    far = crowns(rolling(VW, 78, (4, 160, 1), (2, 50, 2)), 6, 3, 7, 0.8)
    e.land(far, ramp("16122e", "221c40", "322a54"), 4, 1.4, deep=22, mist="4a3264", thick=0.5)
    ground = rolling(VW, 88, (2, 200, 2.4))
    e.land(ground, ramp("12182a", "1c2a38", "2a4244", "446450", "7c9a60"), 9, 1.7, rim=0.6, grain=0.6, size=4, deep=30)
    e.glow(128, 92, 74, 26, "ffc868", 0.5, 1.5, e.y > 86)
    p = e.done()
    put(p, lit(S["p.tree_big"][0], rgba("141030"), 0.62, rgba("ffcf88"), 1, 0.25), 18, 92)
    put(p, lit(S["p.hearth_house"][0], rgba("1a1438"), 0.5, keep=205), 142, 95)
    put(p, lit(S["p.lamp"][0], rgba("1a1438"), 0.4, keep=205), 184, 98)
    halo(p, 184, 64, 16, 14, P.LANTERN[3], 0.5)
    # the light out of the window, and her in it
    halo(p, 122, 98, 34, 11, P.LANTERN[3], 0.5, 1.4)
    odile = S["npc.odile.l0"][0]
    put(p, lit(odile, rgba("1a1438"), 0.16, rgba("ffdc98"), 1, 0.55), 112, 101)
    # the teapot, held up like a toast, and steam from it
    p.line(108, 93, 105, 90, P.VIOLET[3])
    p.line(108, 94, 105, 91, P.VIOLET[2])
    p.rect(103, 88, 2, 2, SKIN[3])
    pot = [".....gg.....", "....kTTk....", "..kkTwttkk..", ".kTTwttttkkk", "kkTwttttdk.k", "kTTttttddk.k", ".kttttddkkk.", "..kggggk...."]
    for yy, line in enumerate(pot):
        for xx, ch in enumerate(line):
            c = {"k": rgba("173c44"), "T": P.TEAL[5], "t": P.TEAL[4], "d": P.TEAL[3], "w": P.WHITE, "g": P.GOLD[3]}.get(ch)
            if c:
                p.set(91 + xx, 81 + yy, c)
    halo(p, 97, 85, 11, 10, P.LANTERN[4], 0.22)
    for i in range(9):
        p.set(int(89 + math.sin(i * 0.8) * 1.8), 83 - i, (244, 240, 255, 200 - i * 20))
    # lanterns, every one that ever went out
    spots = [(12, 30), (30, 14), (44, 40), (58, 24), (74, 10), (80, 46), (96, 30), (104, 14), (120, 22), (146, 12), (166, 26), (182, 10), (66, 58), (36, 58), (158, 40), (88, 62), (132, 34), (8, 50)]
    for i, (x, y) in enumerate(spots):
        halo(p, x + 1, y + 1, 9, 8, P.LANTERN[3], 0.6)
        big = i % 3 == 0
        im, ox, oy = title.lantern(big)
        put(p, im.img, x + 1, y + (7 if big else 4))
    return p


def dawn_3(S):
    """High above the Still Court, two new stars, very close together."""
    e = Easel(VW, VH)
    e.sky(["04030c", "08071c", "100d30", "1c1748", "2e2562"], VH, 0)
    e.band("5448a0", 0.9, 0.5, 0.36, 14, 0.34)
    e.stars(230, 170, 6)
    e.glow(97, 30, 60, 46, "a890e0", 0.3, 1.4)
    ground = rolling(VW, 95, (3, 260, 0.6))
    e.land(ground, ramp("0a0818", "14102a", "221c40", "3a3260"), 5, 1.5, rim=1.0, grain=0.4, size=6, deep=16)
    p = e.done()
    for (x, name, flip) in ((26, "p.pillar_broken", False), (56, "p.pillar", False), (138, "p.pillar", True), (168, "p.pillar", True)):
        put(p, lit(S[name][0], rgba("0e0b20"), 0.72, rgba("b4a4ec"), 1 if x < 96 else -1, 0.5), x, ground[x] + 4, flip)
    put(p, lit(S["p.still_gate"][0], rgba("0e0b20"), 0.74, rgba("b4a4ec"), 0, 0.5), 97, ground[97] + 4)
    # the two of them
    for (x, y, big, colour) in ((92, 27, 1.0, "fff0c0"), (102, 31, 0.85, "cfe6ff")):
        halo(p, x + 0.5, y + 0.5, 20 * big, 18 * big, rgba(colour), 0.6, 2.4)
        for k in range(1, int(8 * big)):
            a = max(0, 230 - k * 28)
            for (dx, dy) in ((k, 0), (-k, 0), (0, k), (0, -k)):
                p.set(x + dx, y + dy, rgba(colour, a))
        p.rect(x - 1, y - 1, 3, 3, P.WHITE)
    return p


# --- the first morning --------------------------------------------------------------------------------------

def morning_1(S):
    """The sun comes up over the rim, and the Hours stand along the edge of the night and squint."""
    e = Easel(VW, VH)
    e.sky(["1c2058", "4c3a7c", "a85c84", "f09a78", "ffd896", "fff2c4"], 84, 0.1, 4)
    e.stars(60, 40, 9, 0.8)
    e.glow(96, 80, 130, 66, "fff6d0", 0.85, 1.5)
    e.disc(96, 78, 24)
    e.rays(96, 78, "fffbe0", 0.35, 6, 130, 15)
    p = e.done()
    sea(p, 76, ramp("5a3a68", "a05c78", "e08c78", "fcc088", "ffe8b4", "fffbe4"), 11, sun=96)
    edge = [90 + 5 * math.cos((x - 96) / 96 * 1.3) - 5 + (hash2(x // 4, 1, 3) - 0.5) * 1.4 for x in range(VW)]
    for x in range(VW):
        for y in range(int(edge[x]), VH):
            d = y - edge[x]
            k = 1.7 + (1.9 if d < 1 else 0.9 if d < 2.2 else 0) * max(0.25, 1 - abs(x - 96) / 100) - d * 0.09 + (hash2(x // 3, y // 2, 8) - 0.5) * 0.7
            p.set(x, y, tone(ramp("120c26", "20173c", "342656", "6a4872", "e09a80", "ffe0a8"), k))
    row = ["ladle", "nan", "talon", "madame_moth", "tock", "grist", "fret", "hoar", "lark", "moon", "gloam", "nell"]
    row = [n for n in row if "npc.%s.d0" % n in S]
    n = len(row)
    for i, who in enumerate(row):
        x = 10 + i * (VW - 20) / (n - 1)
        if abs(x - 96) < 11:
            x += 6 if x >= 96 else -6
        img = S["npc.%s.u0" % who][0]
        put(p, lit(img, rgba("1a1236"), 0.62, rgba("ffe2a8"), 1 if x < 96 else -1, 0.85), x, edge[int(x)] + 3)
        # a long shadow back into the night
        for k in range(14):
            for w in range(-4, 5):
                sx = int(x + w + (x - 96) * 0.02 * k)
                y = int(edge[int(x)] + 4 + k)
                c = p.get(sx, y)
                if c[3] and hash2(sx, y, 2) > k / 15:
                    p.set(sx, y, mix(c, rgba("0c081c"), 0.5))
    return p


def morning_2(S):
    """The light goes from isle to isle, and everywhere somebody blows out a lantern."""
    e = Easel(VW, VH)
    e.sky(["5c86cc", "8cb4e0", "c0d8e8", "f4dcc4", "ffd8a4"], VH, 0.12, 5, 30)
    e.glow(12, 26, 150, 100, "fff0c4", 0.75, 1.4)
    e.disc(14, 24, 13)
    e.rays(14, 24, "fffbe4", 0.5, 4, 190, 9)
    grass = {"g": ramp("2f6a3b", "478c41", "6fae4a", "a6d064"), "s": ramp("8a6a34", "b8924a", "dcb868", "f6de98"), "w": ramp("8a9cc0", "b4c4de", "dce8f4", "ffffff"),
             "v": ramp("4a3c78", "6c5aa0", "9280c4", "bcaee4"), "r": ramp("5a2c2a", "84443a", "b0664c", "dc9468")}
    rock = ramp("4a3440", "6a4c50", "8c6a60", "b08c74", "d4b48c")
    spots = [(40, 74, 50, "g"), (78, 42, 34, "s"), (112, 80, 44, "v"), (140, 36, 40, "w"), (174, 66, 40, "r"), (72, 98, 26, "g"), (156, 100, 30, "s")]
    tops = [isle(e, x, y, w, grass[k], rock, x, "f0dcc8", 0.12 + (0.14 if w < 36 else 0), 0.75) for (x, y, w, k) in spots]
    p = e.done()
    who = ["tamsin", "tuck", "marigold", "ysolde", "orrin", None, None]
    for (x, y, w, k), top, name in zip(spots, tops, who):
        if name is None or "npc.%s.l0" % name not in S:
            px = x + 3
            p.vline(px, int(top(px)) - 6, int(top(px)), POLE[2])
            p.set(px, int(top(px)) - 7, POLE[3])
            smoke(p, px, int(top(px)) - 9)
            continue
        px = x + {"marigold": -4, "ysolde": -5}.get(name, 6)
        put(p, lit(S["npc.%s.l0" % name][0], rgba("8a6a78"), 0.14, rgba("fff0c0"), -1, 0.7), px, top(px) + 2)
        lx = px - 12
        p.vline(lx, int(top(lx)) - 11, int(top(lx)) + 1, POLE[1])
        p.rect(lx - 1, int(top(lx)) - 15, 3, 4, POLE[1])
        p.vline(lx, int(top(lx)) - 14, int(top(lx)) - 13, POLE[3])
        smoke(p, lx, int(top(lx)) - 17)
    for (name, x, i) in (("p.tree_oak", 26, 0), ("p.tree_pine", 153, 3), ("p.tree_star", 126, 2)):
        img = lit(S[name][0], rgba("8a7a88"), 0.2, rgba("fff0c0"), -1, 0.4)
        put(p, img, x, tops[i](x) + 2)
    return p


def smoke(p, x, y):
    for i in range(7):
        p.set(int(x + math.sin(i * 0.9) * 1.6), y - i, (250, 246, 240, 210 - i * 26))


def morning_3(S):
    """In Hearthstead the bees come out to see what all the fuss is about."""
    e = Easel(VW, VH)
    e.sky(["58a4e0", "88c4ee", "b8e0f2", "e6f2e4", "fff0c8"], 74, 0.07, 6, 34)
    e.glow(158, 20, 110, 80, "fff6d0", 0.75, 1.4)
    e.disc(158, 20, 13)
    e.rays(158, 20, "fffbe4", 0.32, 8, 150, 12)
    isle(e, 26, 24, 30, ramp("6a9a78", "8cba86", "b4d89c"), ramp("7a7898", "9c9ab0", "c0bcc4"), 5, "c8e4f0", 0.45)
    isle(e, 98, 14, 18, ramp("6a9a78", "8cba86", "b4d89c"), ramp("7a7898", "9c9ab0", "c0bcc4"), 9, "c8e4f0", 0.6)
    far = crowns(rolling(VW, 66, (6, 170, 1.4), (2, 60, 0)), 4, 3, 7, 0.55)
    e.land(far, ramp("4c8a5c", "6aa868", "94c47c", "c4e09c"), 5, 1.8, rim=0.9, mist="d8ecd0", thick=0.5, deep=24)
    near = rolling(VW, 80, (3, 190, 2.8), (1, 50, 1))
    e.land(near, ramp("2c6a34", "44883c", "64a844", "8cc654", "bce070"), 8, 2.3, rim=0.9, grain=0.8, size=5, deep=36, fall=0.9)
    p = e.done()
    put(p, S["p.tree_fruit"][0], 14, near[14] + 7)
    put(p, S["p.hearth_house"][0], 62, near[62] + 11)
    # a path up to the door
    for y in range(int(near[62]) + 12, VH):
        t = (y - near[62] - 12) / 16
        for x in range(int(61 + t * 16 - 4 - t * 5), int(61 + t * 16 + 5 + t * 5)):
            p.set(x, y, tone(ramp("a07c50", "c4a06c", "e0c48c", "f4e0b0"), 1.7 + (hash2(x // 2, y, 4) - 0.5) * 1.6))
    put(p, S["p.beehive"][0], 122, near[122] + 12)
    put(p, S["p.beehive"][0], 144, near[144] + 16)
    put(p, S["p.fence_h"][0], 172, near[172] + 9)
    put(p, S["p.fence_h"][0], 187, near[187] + 9)
    names = [n for n in ("p.flowers_a", "p.flowers_b", "p.flowers_c") if n in S]
    for i in range(16):
        x = int(hash2(i, 1, 8) * VW)
        y = near[min(VW - 1, x)] + 9 + hash2(i, 2, 8) * 20
        if (not 40 < x < 100 or y > 104) and not (108 < x < 158 and y < near[x] + 22):
            put(p, S[names[i % len(names)]][0], x, y)
    for i in range(13):
        a = i * 2.4
        x = int(130 + math.cos(a) * (8 + i * 2.6))
        y = int(76 + math.sin(a) * (5 + i * 1.6))
        p.set(x, y, INK)
        p.set(x + 1, y, P.LANTERN[3])
        p.set(x + (i % 2), y - 1, rgba("ffffff", 220))
        # the wobbly way it came
        for k in range(1, 5):
            p.set(int(x + 2 + k * 2), int(y + math.sin(k + i) * 1.6), rgba("ffffff", 120 - k * 22))
    return p


VISIONS = {
    "lamplighters_1": lamplighters_1, "lamplighters_2": lamplighters_2, "lamplighters_3": lamplighters_3,
    "journal_1": journal_1, "journal_2": journal_2, "odile_1": odile_1, "odile_2": odile_2,
    "dawn_1": dawn_1, "dawn_2": dawn_2, "dawn_3": dawn_3,
    "morning_1": morning_1, "morning_2": morning_2, "morning_3": morning_3,
}


def build(sprites):
    import sagamemories  # the long stories bring a few of their own
    import storypictures  # and the big moments of the road get one each
    VISIONS.update(sagamemories.PICTURES)
    VISIONS.update(storypictures.PICTURES)
    for name, fn in VISIONS.items():
        sprites["vision." + name] = (fn(sprites).img, 0, 0)
    storypictures.layers(sprites)
