"""The golden chest a lucky echo leaves behind: a small one for the grass and a large one for the moment it is opened.
The stone in its lock tells how lucky it was.
"""
import math

import numpy as np

from px import Pix, mix, rgba
import palette as P
from clay import Clay, rough, both
from faces import WOOD, hues
from houses import ramp, tone

INK = P.INK
GOLD = ramp("4e2e0c", "8a5714", "c98d26", "eec04a", "ffeda0", "fffbe0")
VELVET = ramp("2c0c1c", "561428", "8c2438", "b8404a", "e07a6c")
STONES = {1: hues(P.TEAL[4]), 2: ramp("162a66", "2c54b0", "5a92ec", "a4d0ff", "f0faff"), 3: ramp("3c1466", "7030b4", "a868ec", "d8b0ff", "f8eeff"),
          4: ramp("5a0c1c", "a81c34", "ec4a4a", "ff9a84", "fff0e4")}
W, H = 76, 70
SMALL = (22, 22)


def _planks(x, y):
    return np.where(np.floor(y - 1) % 8 == 0, -0.9, np.where(np.floor(y - 1) % 8 == 1, 0.35, 0))


def _box(c, stone):
    c.slab([(8, 40), (68, 40), (66.6, 64), (9.4, 64)], GOLD, z=2, mid=2.3, across=0.9, down=0.9, look=both(_planks, rough(0.35, 4, 3)))
    for x in (18, 52):
        c.slab([(x, 40), (x + 6, 40), (x + 6, 64), (x, 64)], WOOD, z=5, mid=2.5, across=0.8, down=0.6)
        for y in (45, 53, 60):
            c.ball(x + 3, y, 1.4, 1.4, GOLD, z=9, mid=3.6)
    for s in (0, 1):
        x = 7 if s == 0 else 61
        c.slab([(x, 58), (x + 8, 58), (x + 8, 65.4), (x, 65.4)], GOLD, z=6, mid=3.2 - s * 0.7, bevel=0.6)
    for x in (13, 63):
        c.ball(x, 66.4, 4.4, 2.2, WOOD, z=3, mid=2)
    c.slab([(5.6, 36), (70.4, 36), (70.4, 41.4), (5.6, 41.4)], GOLD, z=8, mid=3.4, across=1.0, bevel=0.7)
    # the lock, a shield with the stone in it
    c.cloth([(32.4, 31.4, 44.6), (41, 31, 45), (47, 33.4, 42.6), (50, 37, 39)], GOLD, z=12, mid=3.2, gain=1.4)
    c.ball(38, 40, 4.6, 4.6, GOLD, z=20, mid=2.0, gain=1.6)
    c.ball(38, 40, 3.5, 3.5, stone, z=25, mid=2.6, shine=1.6)


def closed(tier):
    c = Clay(W, H, steps=3)
    stone = STONES[tier]
    dome = lambda x, y: 1.5 - (y - 9) / 28.0 * 2.4
    c.cloth([(9, 20, 56), (11, 15.4, 60.6), (15, 11, 65), (21, 8, 68), (37, 6.4, 69.6)], GOLD, z=3, mid=2.2, gain=1.1, look=both(dome, _planks, rough(0.3, 4, 5)))
    for x in (18, 52):
        c.cloth([(9.4, x, x + 6), (37, x - 0.4, x + 6.4)], WOOD, z=24, mid=2.3, gain=0.9, look=dome)
        for y in (15, 24, 32):
            c.ball(x + 3, y, 1.4, 1.4, GOLD, z=34, mid=3.6)
    # stones along the lid, one for every step of luck
    for i in range(tier):
        x = 38 + (i - (tier - 1) / 2) * 7
        c.ball(x, 20, 2.6, 2.6, GOLD, z=30, mid=2.2)
        c.ball(x, 20, 1.8, 1.8, stone, z=34, mid=2.8, shine=1.4)
    _box(c, stone)
    return c.done(line=0.5)


def opened(tier):
    c = Clay(W, H, steps=3)
    stone = STONES[tier]
    # the lid from the inside, thrown back
    c.cloth([(1.4, 18, 58), (4, 13, 63), (9, 9.4, 66.6), (27, 6.4, 69.6)], GOLD, z=0, mid=2.7, gain=1.4, look=rough(0.3, 4, 5))
    c.cloth([(5.6, 18, 58), (9, 14.4, 61.6), (26, 11.6, 64.4)], VELVET, z=14, mid=1.7, gain=1.0, folds=7, deep=0.55, look=lambda x, y: (y - 14) * 0.07)
    # the heap
    coins = [(15, 36, 5), (22, 33.4, 5.4), (30, 32, 5.8), (38, 31, 6.4), (46, 32, 5.8), (54, 33.4, 5.4), (61, 36, 5), (26, 36.6, 5), (50, 36.6, 5), (38, 36, 6)]
    for i, (x, y, r) in enumerate(coins):
        c.ball(x, y, r, r * 0.62, GOLD, z=18 + i % 3, turn=(-1) ** i * 0.3, mid=3.5, gain=1.7, shine=0.9)
    for (x, y, g) in ((24, 29.4, STONES[1]), (44.6, 27.8, stone), (55, 30, STONES[2]), (34, 27, STONES[4])):
        c.slab([(x - 3, y), (x - 1.4, y - 2.4), (x + 1.6, y - 2.4), (x + 3, y), (x, y + 4)], g, z=30, mid=3.0, across=1.6, bevel=0.5)
    _box(c, stone)
    p = c.done(line=0.5)
    # light from inside: strongest just over the rim, on the velvet and on the coins
    for y in range(4, 36):
        for x in range(8, 68):
            q = p.p[x, y]
            if q[3] and q[:3] != INK[:3]:
                k = max(0.0, 1 - math.hypot((x - 38) / 34.0, (y - 34) / 22.0))
                k = math.floor(k * 6 + (((x * 2 + y * 3) % 4) + 0.5) / 4) / 6
                p.p[x, y] = mix(q, (255, 244, 190, 255), min(0.75, k * 0.9))
    return p


def small(frame, open_=False):
    """The one in the grass, with a glint walking round it."""
    p = Pix(*SMALL)
    base = 19
    for y in range(11, base + 1):
        for x in range(2, 19):
            p.set(x, y, tone(GOLD, 2.6 - (x - 10) / 12.0 - (0.9 if y == 15 else 0)))
    if open_:
        for y in range(2, 9):
            for x in range(2, 19):
                inside = 3 <= x <= 17 and y > 3
                p.set(x, y, tone(VELVET, 1.4 + (y - 4) * 0.45) if inside else tone(GOLD, 3.6 - (x - 10) / 14.0))
        for x in range(3, 18):
            for y in range(8, 11):
                p.set(x, y, GOLD[5] if y == 10 or (x + y) % 3 else GOLD[4])
        for (x, y, c) in ((6, 8, P.TEAL[4]), (14, 8, P.RED[4]), (10, 7, GOLD[4]), (9, 8, GOLD[4]), (11, 8, GOLD[4])):
            p.set(x, y, c)
    else:
        for y in range(3, 11):
            arch = 0 if y > 5 else (1 if y == 5 else 2 if y == 4 else 3)
            for x in range(2 + arch, 19 - arch):
                p.set(x, y, tone(GOLD, 4.0 - (y - 3) * 0.22 - (x - 10) / 12.0))
        p.hline(5, 13, 3, GOLD[5])
    p.hline(2, 18, 11, GOLD[4])
    p.hline(2, 18, 12, GOLD[1])
    for x in (5, 15):
        for y in range(4 if not open_ else 13, base + 1):
            if y not in (11, 12):
                p.set(x, y, P.WOOD[2 if y < 11 else 1])
    for x in (2, 18):
        p.vline(x, 13, base, GOLD[3 if x == 2 else 1])
    p.rect(9, 10, 3, 4, GOLD[4])
    p.set(10, 11, P.RED[4])
    p.set(10, 12, P.RED[3])
    p.set(9, 10, GOLD[5])
    p.hline(2, 18, base, GOLD[0])
    p.outline(INK)
    if open_:
        # the light pouring up out of it goes on after the outline, so it stays soft
        for x, top in ((5, 2), (8, 0), (11, 1), (15, 0)):
            for y in range(top, 8):
                if not p.get(x, y)[3]:
                    p.set(x, y, rgba("ffd860", 60 + (y - top) * 20))
        spots = ((18, 7), (2, 6))
    else:
        spots = (((3, 3), (17, 9)), ((17, 3), (4, 13)), ((19, 8), (2, 7)), ((6, 2), (16, 15)))[frame]
    for i, (x, y) in enumerate(spots):
        r = 1 if i or open_ else 2
        for k in range(1, r + 1):
            for (dx, dy) in ((k, 0), (-k, 0), (0, k), (0, -k)):
                p.set(x + dx, y + dy, P.LANTERN[5])
        p.set(x, y, P.WHITE)
    return p, 10, base + 1


def build_ui(sprites):
    for t in range(1, 5):
        sprites["ui.lucky.%d" % t] = (closed(t).img, W // 2, H - 1)
        sprites["ui.lucky.%d.open" % t] = (opened(t).img, W // 2, H - 1)
