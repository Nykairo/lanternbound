"""Trophies as the ledger shows them, up close (36x40, standing on the bottom row). On the shelf in the
house they are the little ones from home.py.
"""
import math

import numpy as np

from px import mix
import palette as P
from clay import Clay, rough, both
from faces import BONE, BRASS, PINK, RED, VIOLET, WHITE, WOOD, cap, hues
from houses import ramp

INK = P.INK
W, H = 36, 40
BRONZE = ramp("3c1c12", "74401f", "b06c36", "dc9a5a", "ffd6a0")
SILVER = ramp("3a3a54", "6e6e8a", "a6a8bc", "dcdeea", "ffffff")
TEAL = hues(P.TEAL[4])
SEA = ramp("16244a", "28488c", "4a80cc", "88b8ec", "d0ecfc")


def mirrored(c, pts, colours, **kw):
    """The same limb on the left and on the right of the middle."""
    c.limb(pts, colours, **kw)
    c.limb([(36 - q[0],) + tuple(q[1:]) for q in pts], colours, **kw)


def stand(c, wide=8.0, top=33.0):
    c.cloth([(top, 18 - wide + 1.4, 18 + wide - 1.4), (top + 2.4, 18 - wide, 18 + wide), (40, 18 - wide - 1, 18 + wide + 1)], WOOD, z=2, mid=2.6, look=rough(0.5, 3, 4))
    c.ball(18, top, wide - 1.4, 1.5, WOOD, z=7, mid=3.5)


def cup(metal):
    def sculpt(c):
        c.cloth([(5, 7, 29), (11, 7.4, 28.6), (18, 11, 25), (22, 15.4, 20.6)], metal, z=6, mid=2.5, gain=2.4)
        mirrored(c, [(8.4, 7, 1.5), (3.6, 7.6, 1.5), (2.6, 12, 1.5), (5.4, 16.4, 1.4), (10.6, 17.6, 1.2)], metal, z=3, mid=2.8)
        c.ball(18, 5, 11.4, 2.5, metal, z=16, rz=2, mid=3.2)
        c.ball(18, 5.2, 9.4, 1.6, metal, z=20, rz=1, mid=1.0)
        c.limb([(18, 22, 2.0), (18, 28, 1.7)], metal, z=6, mid=2.6)
        c.ball(18, 25, 3.0, 1.9, metal, z=8, mid=3.0, shine=1.0)
        c.cloth([(27.6, 14.4, 21.6), (31, 11, 25)], metal, z=6, mid=2.7)
        stand(c, 8.6, 32)

    def hand(p):
        # a star on the bowl, and the gleam down its side
        for (x, y) in ((18, 9), (17, 10), (18, 10), (19, 10), (15, 11), (16, 11), (17, 11), (18, 11), (19, 11), (20, 11), (21, 11), (16, 12), (17, 12), (18, 12), (19, 12), (20, 12),
                       (16, 13), (17, 13), (19, 13), (20, 13), (15, 14), (16, 14), (20, 14), (21, 14)):
            p.set(x, y, mix(p.get(x, y), metal[4] if x < 19 else metal[3], 0.85))
            if p.get(x + 1, y + 1)[3] and (x, y) in ((16, 14), (21, 14), (20, 13), (21, 11)):
                p.set(x + 1, y + 1, mix(p.get(x + 1, y + 1), metal[0], 0.4))
        for y in range(9, 17):
            p.set(10 + (y - 9) // 4, y, metal[4])
    return sculpt, hand


def gem():
    ice = ramp("1a3a86", "3a6ccc", "78a8f0", "b8dcff", "f4ffff")

    def sculpt(c):
        top, mid, low = 6, 12, 32
        crown = [(9, top), (14, top), (22, top), (27, top)]
        girdle = [(4, mid), (11, mid), (18, mid), (25, mid), (32, mid)]
        for i, (a, b, k) in enumerate(((0, 1, 3.6), (1, 2, 4.0), (2, 3, 2.8))):
            c.slab([crown[a], crown[b], (girdle[i + 1][0] + 3.5, mid), (girdle[i + 1][0] - 3.5, mid)], ice, z=5 + i * 0.1, mid=k)
        c.slab([crown[0], (7.6, mid), girdle[0]], ice, z=5.4, mid=3.0)
        c.slab([crown[3], (28.6, mid), girdle[4]], ice, z=5.4, mid=1.6)
        for i, k in enumerate((3.2, 3.8, 2.2, 1.2)):
            c.slab([girdle[i], girdle[i + 1], (18, low)], ice, z=5 + i * 0.1, mid=k, down=0.8)
        stand(c, 8, 32)

    def hand(p):
        for (x, y) in ((12, 8), (13, 8), (12, 9), (10, 15), (11, 16), (12, 18)):
            p.set(x, y, P.WHITE)
        for i in range(9):
            p.set(18 - (i // 4), 13 + i, mix(p.get(18 - (i // 4), 13 + i), P.WHITE, 0.4))
    return sculpt, hand


def egg():
    def sculpt(c):
        spots = lambda x, y: np.where(np.hypot(x - 13, y - 10) < 2.6, -1.6, 0) + np.where(np.hypot(x - 23, y - 14) < 3.2, -1.6, 0) \
            + np.where(np.hypot(x - 13.4, y - 21) < 3.0, -1.6, 0) + np.where(np.hypot(x - 21, y - 25) < 2.0, -1.6, 0)
        c.ball(18, 19, 10.2, 11.6, TEAL, z=6, mid=3.0, look=spots, shine=0.6)
        cap(c, 18, 15, 8.8, 12.4, TEAL, 6.4, lambda x, y: y < 15, mid=3.0, look=spots, shine=0.6)
        for i in range(11):
            a = i / 10 * math.pi
            c.limb([(18 - math.cos(a) * 10.5, 31 + math.sin(a) * 1.6, 1.3), (18 - math.cos(a + 0.5) * 11, 30 + math.sin(a) * 3, 0.8)], ramp("4a2e16", "7c5226", "ac7c3a", "d8aa5c"), z=16 + i % 3, mid=2.6)
        stand(c, 9, 33.4)

    def hand(p):
        for (x, y) in ((13, 6), (12, 7), (12, 8), (11, 10)):
            p.set(x, y, P.WHITE)
        # it is cracked, just a little
        for (x, y) in ((21, 5), (20, 6), (21, 7), (22, 8), (21, 9), (22, 10)):
            p.set(x, y, TEAL[0])
    return sculpt, hand


def scale():
    r = VIOLET

    def sculpt(c):
        def rows(x, y):
            row = np.floor((y - 4) / 5)
            xx = (x + (row % 2) * 3.5) % 7 - 3.5
            dy = (y - 4) % 5
            return np.where(dy + np.abs(xx) * 0.55 > 4.6, -1.3, 0.3) + (np.abs(xx) < 0.6) * 0.5
        c.cloth([(3, 14, 22), (8, 7.6, 28.4), (18, 7, 29), (26, 11, 25), (33, 17, 19)], r, z=5, mid=2.7, gain=2.6, look=rows)
        c.limb([(18, 4, 1.0), (18, 31, 0.8)], r, z=17, mid=3.8)
        mirrored(c, [(14, 3.6, 1.0), (7.6, 8, 1.2), (6.8, 18, 1.2), (11, 26.6, 1.1), (17.6, 33.4, 0.9)], BRASS, z=9, mid=2.8)
        stand(c, 8, 33)
    return sculpt, lambda p: None


def tooth():
    def sculpt(c):
        c.limb([(17, 27.4, 6.6), (16, 20, 5.8), (17.4, 11, 4.2), (22, 3.0, 0.8)], BONE, z=4, mid=2.9, look=both(rough(0.4, 4, 2), lambda x, y: np.where(np.floor(x * 0.9 + y * 0.1) % 4 == 0, -0.35, 0.1)))
        c.cloth([(28.6, 9.4, 24.6), (34, 8, 26)], ramp("5a1410", "a03018", "e0581e", "ffa040", "ffe090"), z=12, folds=8, deep=0.7, mid=2.6, deepen=3)
        stand(c, 9.6, 34)

    def hand(p):
        for (x, y) in ((13, 18), (13, 19), (12, 21), (12, 22), (12, 23), (14, 15)):
            p.set(x, y, P.WHITE)
        for (x, y) in ((19, 24), (20, 23), (19, 22), (20, 21)):
            p.set(x, y, BONE[1])
    return sculpt, hand


def medal():
    def sculpt(c):
        for s in (-1, 1):
            c.slab([(18 + s * 2, 20), (18 + s * 11, 1), (18 + s * 5.4, 1), (18 - s * 2.4, 16)], RED, z=3 + s, mid=2.7 + s * -0.4, across=0.6)
            c.slab([(18 + s * 0.6, 18.6), (18 + s * 8.8, 1), (18 + s * 7.4, 1), (18 - s * 0.8, 17.4)], WHITE, z=3.4 + s, mid=2.9)
        c.ball(18, 28, 10.8, 10.8, BRASS, z=6, rz=4, mid=2.6)
        c.ball(18, 28, 8.4, 8.4, BRASS, z=12, rz=2, mid=3.2)
        c.ball(18, 17.6, 2.4, 2.0, BRASS, z=14, mid=2.8)

    def hand(p):
        star(p, 18, 28, 6.4, BRASS)
        for (x, y) in ((11, 22), (10, 23), (12, 21)):
            p.set(x, y, P.WHITE)
    return sculpt, hand


def star(p, cx, cy, r, colours):
    """A bevelled star: every arm has a lit and a dark half."""
    for y in range(int(cy - r - 1), int(cy + r + 2)):
        for x in range(int(cx - r - 1), int(cx + r + 2)):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            k = (math.atan2(dy, dx) + math.pi / 2) / math.tau * 5
            f = k % 1
            edge = min(f, 1 - f)
            inner = r * 0.44
            # the straight line from a point to the next notch
            a = edge * math.tau / 5
            lim = r * inner * math.sin(math.pi / 5) / (inner * math.sin(math.pi / 5 - a) + r * math.sin(a) + 1e-9)
            if d <= lim:
                lit = f < 0.5
                p.set(x, y, colours[4] if lit and dy < 1 else colours[3] if lit else colours[2] if dy < 1 else colours[1])


def skull():
    def sculpt(c):
        c.ball(18, 14.6, 11.4, 10.6, BONE, z=5, mid=2.9, look=rough(0.35, 4, 6))
        mirrored(c, [(10, 21, 3.6), (12.4, 25, 2.8)], BONE, z=6, mid=2.6)
        c.cloth([(22, 11.4, 24.6), (30, 12.6, 23.4)], BONE, z=8, mid=2.8)
        mirrored(c, [(12.4, 27, 1.7), (14.4, 32, 1.9), (18, 32.8, 2.0)], BONE, z=6, mid=2.2)
        stand(c, 8.6, 34)

    def hand(p):
        for (x0, s) in ((12.6, 1), (23.4, -1)):
            for y in range(12, 21):
                for x in range(7, 29):
                    if ((x + 0.5 - x0) / 3.6) ** 2 + ((y + 0.5 - 16) / 3.3) ** 2 <= 1:
                        p.set(x, y, INK if y > 13 else BONE[0])
        for (x, y) in ((17, 20), (18, 20), (17, 21), (18, 21), (16, 22), (19, 22), (17, 22), (18, 22)):
            p.set(x, y, INK)
        for x in range(12, 25):
            for y in range(25, 30):
                if (x - 12) % 3 == 0 or y == 27:
                    p.set(x, y, BONE[0])
                elif p.get(x, y)[3]:
                    p.set(x, y, BONE[4] if x < 20 else BONE[3])
        for (x, y) in ((22, 5), (21, 6), (22, 7), (23, 8), (22, 9)):
            p.set(x, y, BONE[1])
        # somebody left a light in it
        p.set(13, 17, P.LANTERN[4])
        p.set(23, 17, P.LANTERN[4])
    return sculpt, hand


def shell():
    def sculpt(c):
        n = 9
        for i in range(n):
            a = math.pi * (0.1 + 0.8 * i / (n - 1))
            far = 20.5 - abs(i - 4) * 0.7
            r = PINK if i % 2 == 0 else [mix(q, P.WHITE, 0.5) for q in PINK]
            c.limb([(18, 30, 1.4), (18 - math.cos(a) * far * 0.72, 30 - math.sin(a) * far * 0.72, 2.5), (18 - math.cos(a) * far * 0.8, 30 - math.sin(a) * far, 2.8)], r, z=4 + (i % 2) * 1.0, mid=2.9,
                   look=lambda x, y: np.where(np.floor(np.hypot(x - 18, y - 30)) % 5 == 0, -0.6, 0.1))
        c.slab([(12, 29), (24, 29), (22, 33), (14, 33)], PINK, z=12, mid=2.8, bevel=0.6)
        c.ball(18, 25.6, 3.0, 3.0, WHITE, z=14, mid=3.2, shine=1.2)
        stand(c, 8, 33)
    return sculpt, lambda p: None


def fish():
    def sculpt(c):
        mail = lambda x, y: np.where((np.floor(x / 2) + np.floor(y / 2)) % 2 == 0, 0.35, -0.25)
        c.ball(15.4, 15.4, 12.6, 7.4, SEA, z=5, mid=3.0, look=mail, turn=-0.12, shine=0.4)
        c.slab([(26, 14), (35, 6), (33, 14), (35.4, 23)], SEA, z=4, mid=2.8, across=1.2)
        c.slab([(9, 9.4), (17, 2), (23, 9.6)], SEA, z=3, mid=2.4, down=-0.8)
        c.slab([(14, 21), (19, 28), (21, 20.4)], SEA, z=3, mid=2.0)
        c.slab([(14, 15), (22, 17.6), (15, 20)], SEA, z=13, mid=3.4, across=0.8)
        c.ball(12, 19.4, 7.6, 2.6, WHITE, z=9, rz=3, mid=2.6)
        c.limb([(17, 23, 1.1), (18, 33, 1.1)], BRASS, z=1, mid=2.8)
        stand(c, 8, 33)

    def hand(p):
        for y in range(10, 15):
            for x in range(4, 9):
                if math.hypot(x - 6, y - 12) <= 2.2:
                    p.set(x, y, P.WHITE)
        p.rect(5, 12, 2, 2, INK)
        for (x, y) in ((2, 17), (3, 18), (4, 18), (5, 17)):
            p.set(x, y, SEA[0])
        for i in range(5):
            p.set(29 + i, 13, SEA[1])
    return sculpt, hand


def ribbon():
    blue = ramp("12264e", "1f4a8c", "3a7cc8", "74b0ec", "c8e6ff")

    def sculpt(c):
        for s in (-1, 1):
            c.slab([(18 + s * 1, 20), (18 + s * 8, 18), (18 + s * 12, 38), (18 + s * 8, 35.4), (18 + s * 4.6, 39.4)], blue, z=1 + s * 0.2, mid=2.6 - s * 0.4, across=0.8)
        for i in range(14):
            a = i / 14 * math.tau
            c.ball(18 + math.cos(a) * 9.6, 14 + math.sin(a) * 9.6, 3.8, 3.8, blue, z=5 + i % 2, rz=2.4, mid=2.8)
        c.ball(18, 14, 8.0, 8.0, blue, z=9, rz=2, mid=2.2)
        c.ball(18, 14, 6.6, 6.6, WHITE, z=13, rz=2, mid=3.2)

    def hand(p):
        star(p, 18, 14, 5.4, BRASS)
    return sculpt, hand


def star_trophy():
    def sculpt(c):
        c.limb([(18, 27, 1.6), (18, 33, 1.6)], BRASS, z=1, mid=2.6)
        stand(c, 8.6, 32.6)

    def hand(p):
        star(p, 18, 16, 15.4, BRASS)
        for (x, y) in ((16, 9), (15, 11), (16, 10), (14, 13)):
            p.set(x, y, P.WHITE)
    return sculpt, hand


BIG = {
    "cup_bronze": cup(BRONZE), "cup_silver": cup(SILVER), "cup_gold": cup(BRASS), "gem": gem(), "egg": egg(), "scale": scale(), "tooth": tooth(),
    "medal": medal(), "skull": skull(), "shell": shell(), "fish": fish(), "ribbon": ribbon(), "star": star_trophy(),
}


def big(kind):
    sculpt, hand = BIG[kind]
    c = Clay(W, H, steps=3)
    sculpt(c)
    p = c.done(outline=None, line=0.5)
    hand(p)
    p.outline(INK)
    return p
