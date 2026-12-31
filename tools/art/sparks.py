"""What flies about in a fight: the arc a blade leaves behind, puffs of dust, rings of light, petals and the
simpler shots. All of it is white or grey where the game dyes it.
"""
import math

import numpy as np

from px import Pix, mix, rgba, trim
import palette as P

INK = P.INK
W = P.WHITE
# the arc is drawn round the middle of whoever swings
SWING = 60
FRAMES = 4
FACING = {"d": math.pi / 2, "u": -math.pi / 2, "l": math.pi, "r": 0.0}
# how far round it goes, how far out, and how thick it is: one way, back again, and the heavy one
SWINGS = {"a": (1.28, 21.5, 6.4, 1), "b": (1.28, 21.5, 6.4, -1), "h": (1.75, 25.0, 9.0, 1)}


def swoosh(facing, kind, frame):
    """A crescent that runs ahead of its own tail: full at the blade, thin and faint where it came from."""
    half, out, thick, way = SWINGS[kind]
    p = Pix(SWING, SWING)
    base = FACING[facing]
    if facing == "l":
        way = -way
    go = (frame + 1) / FRAMES
    lead = -half + 2 * half * min(1.0, go * 1.12)
    tail = -half + 2 * half * max(0.0, go * 1.25 - 0.78)
    fade = 1.0 if frame < FRAMES - 1 else 0.62
    for y in range(SWING):
        for x in range(SWING):
            dx, dy = x + 0.5 - SWING / 2, (y + 0.5 - SWING / 2) / 0.86
            r = math.hypot(dx, dy)
            if r > out + 1 or r < out - thick - 1:
                continue
            a = (math.atan2(dy, dx) - base + math.pi) % (2 * math.pi) - math.pi
            a *= way
            if a > lead or a < tail:
                continue
            t = (a - tail) / max(0.2, lead - tail)
            # a point at the very front, then the full width, then nothing
            wide = thick * min(1.0, (1 - t) * 7 + 0.25) * t ** 0.85
            deep = out - r
            if deep < 0 or deep > wide:
                continue
            inner = deep / max(0.8, wide)
            k = (0.3 + 0.7 * t) * fade
            # three clear tones one inside the other: the edge itself, the light behind it, and a breath of air
            if inner > 0.72:
                k *= 0.34
            elif inner > 0.4:
                k *= 0.62
            elif deep < 1.2 and t > 0.45:
                k = min(1.0, k * 1.3)
            step = max(1, min(4, int(round(k * 4))))
            p.set(x, y, (255, 255, 255, 64 * step - 1))
    # two threads of wind that the blade has pulled loose
    for (far, start, long) in ((out - thick - 2.2, 0.16, 0.42), (out + 1.8, 0.3, 0.34)):
        if frame in (1, 2):
            for i in range(26):
                a = base + way * (tail + (lead - tail) * (start + long * i / 25.0))
                x, y = int(SWING / 2 + math.cos(a) * far), int(SWING / 2 + math.sin(a) * far * 0.86)
                if p.get(x, y)[3] == 0:
                    p.set(x, y, (255, 255, 255, 88 if 5 < i < 21 else 48))
    return p


def puff(f):
    """A ball of dust that swells and comes apart into smaller ones, lit from the upper left."""
    p = Pix(14, 14)
    r = (2.4, 3.8, 5.0, 5.8)[f]
    heads = ((0, 0, r), (-r * 0.45, r * 0.25, r * 0.72), (r * 0.5, -r * 0.1, r * 0.66), (0.1 * r, -r * 0.45, r * 0.6)) if f < 2 else \
        ((-2.8, 0.9, 2.9), (2.6, 1.4, 2.6), (0.4, -2.6, 2.7), (0.2, 3.4, 1.9)) if f == 2 else \
        ((-4.4, 1.6, 1.9), (4.0, 2.2, 1.7), (1.2, -4.4, 1.8), (-2.8, -3.6, 1.2), (0.4, 4.6, 1.2))
    for y in range(14):
        for x in range(14):
            dx, dy = x + 0.5 - 7, y + 0.5 - 7
            best = None
            for (hx, hy, hr) in heads:
                ux, uy = (dx - hx) / hr, (dy - hy) / hr
                d = ux * ux + uy * uy
                if d <= 1 and (best is None or d < best[0]):
                    best = (d, ux, uy)
            if best is None:
                continue
            k = 0.78 - best[1] * 0.16 - best[2] * 0.24
            v = 255 if k > 0.86 else 226 if k > 0.68 else 188
            p.set(x, y, (v, v, v, (240, 205, 150, 95)[f]))
    return p


def halo(f):
    """The ring an echo leaves while it falls."""
    p = Pix(15, 15)
    r = (2.6, 4.6, 6.6)[f]
    for y in range(15):
        for x in range(15):
            d = math.hypot(x - 7, y - 7)
            if abs(d - r) < 0.62:
                p.set(x, y, rgba("ffe07a", (240, 180, 110)[f]))
            elif d < r and f == 0:
                p.set(x, y, rgba("fff6d2", 230))
    return p


def petal():
    p = Pix(4, 3)
    for (x, y, a) in ((0, 0, 255), (1, 0, 255), (1, 1, 255), (2, 1, 255), (3, 1, 220), (2, 2, 220)):
        p.set(x, y, (255, 255, 255, a) if (x, y) != (1, 1) else (236, 236, 236, 255))
    return p


def orb(ramp, f):
    """A ball of fire, moonlight or spores with a hot middle."""
    p = Pix(12, 12)
    n = len(ramp) - 1
    for y in range(12):
        for x in range(12):
            dx, dy = x + 0.5 - 6, y + 0.5 - 6
            d = math.hypot(dx, dy)
            if d > 4.4 + f * 0.35:
                continue
            lit = d + (dx + dy) * 0.2
            c = W if lit < 0.7 else ramp[n] if lit < 1.9 + f * 0.4 else ramp[max(0, n - 1)] if lit < 3.0 else ramp[max(0, n - 2)] if lit < 4.3 else ramp[1]
            p.set(x, y, c)
    p.outline(mix(ramp[0], INK, 0.35))
    return p


def ring(ramp, f):
    p = Pix(12, 12)
    r = 3.7 + f * 0.5
    for y in range(12):
        for x in range(12):
            dx, dy = x + 0.5 - 6, y + 0.5 - 6
            d = math.hypot(dx, dy)
            if abs(d - r) < 0.66:
                p.set(x, y, W if dx + dy < -2.4 else ramp[-1] if dx + dy < 2.4 else ramp[-2])
            elif d < 1.6:
                p.set(x, y, ramp[-1] if dx + dy < 0 else ramp[2])
    p.outline(mix(ramp[0], INK, 0.35))
    return p


def shard(ramp, f):
    p = Pix(12, 12)
    n = len(ramp) - 1
    for y in range(12):
        half = min(y - 0.5, 10.5 - y) * 0.62
        for x in range(12):
            dx = x + 0.5 - 6
            if half > 0 and abs(dx) <= half:
                k = n if dx < -0.4 and y < 7 else n - 1 if dx < 0.6 else n - 2
                if y > 7 + f:
                    k -= 1
                p.set(x, y, ramp[max(1, k)])
    p.set(5, 3 + f, W)
    p.outline(mix(ramp[0], INK, 0.35))
    return p


def star(ramp, f):
    """Four long points and four short ones that take turns."""
    p = Pix(12, 12)
    n = len(ramp) - 1
    long, short = (5, 2) if f == 0 else (4, 3)
    for k in range(1, long + 1):
        c = ramp[n] if k < 3 else ramp[max(1, n - 1)]
        for (dx, dy) in ((k, 0), (-k, 0), (0, k), (0, -k)):
            p.set(6 + dx, 6 + dy, c)
    for k in range(1, short + 1):
        for (dx, dy) in ((k, k), (-k, k), (k, -k), (-k, -k)):
            p.set(6 + dx, 6 + dy, ramp[max(1, n - 1)])
    p.set(6, 6, W)
    for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        p.set(6 + dx, 6 + dy, ramp[n])
    p.outline(mix(ramp[0], INK, 0.35))
    return p


def web(ramp, f):
    p = Pix(12, 12)
    for a in range(6):
        ang = a * math.pi / 3 + f * 0.35
        for r in np.arange(0.5, 5.0, 0.5):
            p.set(int(6 + math.cos(ang) * r), int(6 + math.sin(ang) * r), ramp[-1])
        for r in (2.6, 4.4):
            for s in (0.34, 0.68):
                b = ang + math.pi / 3 * s
                rr = r * (0.9 if 0.3 < s < 0.7 else 1)
                p.set(int(6 + math.cos(b) * rr), int(6 + math.sin(b) * rr), ramp[-2][:3] + (215,))
    return p


def arrow(ramp, f):
    p = Pix(12, 12)
    p.hline(2, 9, 6, ramp[3])
    p.hline(2, 9, 7, ramp[1])
    for (x, y, c) in ((10, 6, P.STONE[5]), (9, 5, P.STONE[4]), (9, 8, P.STONE[3]), (10, 7, P.STONE[3]), (1, 5, P.RED[4]), (2, 5, P.RED[3]), (1, 8, P.RED[3]), (2, 8, P.RED[2]), (0, 5, P.RED[4]),
                      (0, 8, P.RED[2])):
        p.set(x, y, c)
    p.outline(INK)
    return p


BLADE = 46
TURNS = 24


def blade(turn, part):
    """A sword held out from the middle of the picture. The steel is grey, so every weapon can have its own."""
    p = Pix(BLADE, BLADE)
    a = turn * 2 * math.pi / TURNS
    ca, sa = math.cos(a), math.sin(a)
    # the lit edge is whichever one looks up and to the left
    lit = 1 if (-sa * -0.5 + ca * -0.66) > 0 else -1
    for y in range(BLADE):
        for x in range(BLADE):
            dx, dy = x + 0.5 - BLADE / 2, y + 0.5 - BLADE / 2
            along, aside = dx * ca + dy * sa, -dx * sa + dy * ca
            if part == "steel":
                wide = 1.55 if along < 16 else 1.55 * (20.6 - along) / 4.6
                if 7.6 <= along <= 20.6 and abs(aside) <= max(0.45, wide):
                    v = 255 if aside * lit > 0.35 else 218 if aside * lit > -0.7 else 158
                    p.set(x, y, (v, v, v, 255))
            elif 6.2 <= along < 7.9 and abs(aside) <= 3.1:
                p.set(x, y, P.GOLD[4] if aside * lit > 0.8 else P.GOLD[2])
            elif 2.6 <= along < 6.2 and abs(aside) <= 0.95:
                p.set(x, y, P.WOOD[2] if int(along) % 2 else P.WOOD[1])
    p.outline(INK)
    return p


def hammer(a):
    """A carpenter's mallet, held out from the middle of the picture."""
    p = Pix(30, 30)
    ca, sa = math.cos(a), math.sin(a)
    for y in range(30):
        for x in range(30):
            dx, dy = x + 0.5 - 15, y + 0.5 - 15
            along, aside = dx * ca + dy * sa, -dx * sa + dy * ca
            if 8.6 <= along <= 12.4 and -3.4 <= aside <= 3.9:
                p.set(x, y, rgba("ecc489") if along < 10.6 and -2.4 < aside < 2.9 else P.WOOD[4])
            elif 1.6 <= along < 8.6 and abs(aside) <= 0.95:
                p.set(x, y, P.WOOD[2] if aside < 0 else P.WOOD[1])
    p.outline(INK)
    return p


SHOTS = {"orb": orb, "ring": ring, "shard": shard, "star": star, "web": web, "arrow": arrow}


def build(sprites):
    for d in "dulr":
        for kind in "abh":
            for f in range(FRAMES):
                sprites["fx.swoosh.%s%s.%d" % (d, kind, f)] = trim(swoosh(d, kind, f).img, SWING // 2, SWING // 2)
    for k in range(TURNS):
        for part in ("steel", "hilt"):
            sprites["fx.%s.%d" % (part, k)] = trim(blade(k, part).img, BLADE // 2, BLADE // 2)
    for k, a in enumerate((-1.5, -0.6, 0.2)):
        sprites["fx.hammer.%d" % k] = trim(hammer(a).img, 15, 15)
    for f in range(4):
        sprites["fx.puff.%d" % f] = (puff(f).img, 7, 7)
    for f in range(3):
        sprites["fx.echo.%d" % f] = (halo(f).img, 7, 7)
    sprites["fx.petal"] = (petal().img, 2, 1)
