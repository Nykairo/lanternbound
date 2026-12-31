"""Draws the Lanternbound icon: a lit lantern on an island of its own, over the sea of cloud from the title page.
64x64 pixels, saved at 128x128. The painters are the same ones that paint the game.

    python3 tools/package/icon.py src/main/resources/assets/lanternbound
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "art"))

from px import Pix, hash2, mix, rgba  # noqa: E402
import aloft  # noqa: E402
import palette as P  # noqa: E402
from aloft import step  # noqa: E402
from houses import ramp  # noqa: E402

W = 64
INK = rgba("1b0f1c")
SKY = ramp("090719", "100c28", "1c1440", "37205a", "6a3a68", "b4665e", "e89a62")
CLOUD = ramp("161130", "221a44", "33265a", "4a3670", "6e4e84", "a06a88")
GRASS = ramp("1f4a2e", "2f6b38", "4a9443", "74bd4e", "b2e06a")
ROCK = ramp("2a1a24", "46302f", "6a4a40", "8f6a55", "b89072")
BRASS = ramp("3e1d10", "7c4317", "bb7320", "f0b03c", "ffdd84", "fff7d8")
GLASS = ramp("7a2c10", "b8501a", "e07e24", "f6a934", "ffd05c", "ffe9a0", "fffbe8")


def lantern(p, cx, top, big=1.0):
    """The lantern itself, 27 wide and 40 tall at full size: ring, cap, a bulging glass with a flame in it, and a foot."""
    s = lambda v: v * big
    half = s(12.4)
    for y in range(int(s(9)) + 1):
        for x in range(int(cx - s(6)), int(cx + s(6)) + 1):
            q = math.hypot((x + 0.5 - cx) / s(4.8), (y + 0.5 - s(4.8)) / s(4.6))
            if 0.6 < q <= 1:
                p.set(x, top + y, step(BRASS, 3.6 - (x - cx) * 0.2 / big - (y - s(5)) * 0.2 / big))
    y0 = int(s(9))
    for k in range(int(s(6))):
        h = s(3.4) + k * 1.9
        for x in range(int(round(cx - h)), int(round(cx + h))):
            p.set(x, top + y0 + k, step(BRASS, 4.6 - (x - cx + h) / h * 1.4 - (1.2 if k == int(s(6)) - 1 else 0)))
    y1 = y0 + int(s(6))
    tall = int(s(21))
    for y in range(tall):
        t = (y + 0.5 - tall / 2.0) / (tall / 2.0)
        h = half * math.sqrt(max(0.0, 1 - (t * 0.6) ** 2))
        for x in range(int(cx - half - 1), int(cx + half + 2)):
            u = (x + 0.5 - cx) / h
            if abs(u) > 1:
                continue
            if abs(u) > 1 - 2.2 / h:
                p.set(x, top + y1 + y, step(BRASS, 3.8 if u < 0 else 1.8))
                continue
            d = math.hypot(u * 0.95, (y - tall * 0.58) / (tall * 0.5))
            p.set(x, top + y1 + y, step(GLASS, 6.7 - d * 5.4))
        if big > 0.8:
            for side in (-1, 1):
                x = int(round(cx + side * h * 0.52 - 0.5))
                p.set(x, top + y1 + y, step(BRASS, 1.7 if side > 0 else 2.6))
    if big > 0.8:
        for y in range(4, 11):
            p.set(int(cx - half + 3.5), top + y1 + y, rgba("fffbe8"))
    # the flame
    flame = ["...6...", "...66..", "..666..", "..6666.", ".66w66.", ".6www66", "66www66", ".6www6.", "..www.."] if big > 0.8 else ["..6..", ".66..", ".6w6.", "66w66", ".www."]
    fx, fy = int(round(cx - len(flame[0]) / 2.0)), top + y1 + int(tall * 0.36)
    for yy, row in enumerate(flame):
        for xx, ch in enumerate(row):
            if ch != ".":
                p.set(fx + xx, fy + yy, rgba("fffdf4") if ch == "w" else rgba("ff9a3c") if yy < 2 else rgba("ffc860"))
    y2 = y1 + tall
    for k in range(int(s(4.6))):
        h = (s(11.2), s(12.6), s(12.6), s(10.0))[min(3, k)]
        for x in range(int(round(cx - h)), int(round(cx + h))):
            p.set(x, top + y2 + k, step(BRASS, (4.6, 3.3, 2.2, 1.0)[min(3, k)] - (x - cx + h) / h * 0.9))
    return top + y2 + int(s(4.6))


def draw(sky=True, w=W):
    """The icon, 64 or 32 pixels wide; with sky=False the evening is left out so it can sit on other art."""
    small = w < 64
    p = Pix(w, w)
    cx = w / 2.0
    core = w * 0.43
    if sky:
        for y in range(w):
            for x in range(w):
                k = (y / (w - 1.0)) ** 1.25 * 6.4
                k += (hash2(x // 6, y // 2, 3) - 0.5) * 0.5 if y > w * 0.55 else 0
                p.set(x, y, step(SKY, k, 2))
        stars = ((3, 3), (27, 2), (24, 7), (6, 9), (29, 12), (2, 17), (21, 1)) if small else \
            ((6, 5), (14, 12), (54, 4), (47, 9), (58, 17), (5, 23), (10, 33), (57, 31), (50, 2), (3, 13), (61, 25), (18, 3))
        for n, (x, y) in enumerate(stars):
            p.set(x, y, rgba("fff1d2") if n % 3 else rgba("ffd36b"))
            if not small and n in (1, 4):
                for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    p.set(x + dx, y + dy, mix(p.get(x + dx, y + dy), rgba("fff1d2"), 0.4))
    # light round it, in rings, like the lamps in the game
    for (r, much) in ((w * 0.47, 0.13), (w * 0.37, 0.18), (w * 0.28, 0.24)):
        for y in range(w):
            for x in range(w):
                if math.hypot(x + 0.5 - cx, (y + 0.5 - core) * 1.04) < r:
                    c = p.get(x, y)
                    p.p[x, y] = mix(c, rgba("ffb858"), much) if c[3] else rgba("ffc45c", int(255 * much))
    if sky and not small:
        bank = aloft.sea(w, 13, ((1, 2.4, 5, 3.2), (6, 4, 8, 2.0)), CLOUD, 5, rgba("f0b090"))
        p.paste(bank, 0, w - 12)
    # the island
    y0 = 24 if small else 47
    x0, x1 = (4, 27) if small else (8, 55)
    isle = Pix(w, w)
    dip = lambda x: y0 + int(round((1 - math.sin((x + 0.5 - x0) / (x1 - x0 + 1) * math.pi) ** 0.5) * (1.6 if small else 3)))
    aloft.ribs(isle, x0 + 1, x1 - 1, lambda x: dip(x) + 1, 6 if small else 13, ROCK, 11, 5.0 if small else 8.0, rgba("e8955c"), 0.35, 2.0)
    for x in range(x0, x1 + 1):
        for d in range(2 if small else 3):
            isle.set(x, dip(x) + d, step(GRASS, 3.8 - d * 0.8 - (x - x0) / (x1 - x0) * 0.7))
    if not small:
        aloft.drape(isle, x0, x1, lambda x: dip(x) + 3, GRASS, 4, 3.4, ROCK[0])
        for (x, c) in ((13, P.RED[4]), (17, P.LANTERN[5]), (50, P.PINK[4])):
            isle.set(x, dip(x) - 1, GRASS[2])
            isle.set(x, dip(x) - 2, GRASS[3])
            isle.set(x, dip(x) - 3, c)
            isle.set(x + 1, dip(x) - 3, c)
    isle.outline(INK)
    p.paste(isle, 0, 0)
    lamp = Pix(w, w)
    foot = lantern(lamp, cx, 0, 0.56 if small else 1.0)
    lamp.outline(INK)
    p.paste(lamp, 0, y0 + (1 if small else 2) - foot)
    return p.img


if __name__ == "__main__":
    img = draw()
    img.resize((W * 2, W * 2), 0).save(os.path.join(sys.argv[1], "icon.png"))
    print("ok")
