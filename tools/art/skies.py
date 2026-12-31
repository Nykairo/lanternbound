"""What drifts past the edge of the islands: clouds in three sizes and other islands, far away."""
import math

from px import Pix, rgba, mix, hash2, smooth_noise
import palette as P
from houses import tone, ramp

DAY = ramp("8fb6d8", "b4d2ea", "d6e8f4", "eef6fb", "ffffff")
DARK = ramp("1a1434", "241c46", "32285c", "423674", "57498e")


def cloud(w, h, seed, r):
    """Round heaps on a flat floor, bright on the upper left, thin at the bottom."""
    p = Pix(w, h)
    heaps = []
    n = max(4, w // 11)
    for i in range(n):
        t = (i + 0.5) / n
        big = math.sin(t * math.pi) ** 0.7
        rad = h * (0.24 + 0.24 * big) * (0.8 + 0.4 * hash2(i, seed, 1))
        cy = h - 2 - rad * 0.6 - big * h * 0.2 * hash2(i, seed, 2)
        heaps.append((t * (w - 2 * rad) + rad, max(cy, rad * 0.86 + 1), rad))
    for y in range(h):
        for x in range(w):
            best = None
            for (cx, cy, rad) in heaps:
                dx, dy = (x + 0.5 - cx) / rad, (y + 0.5 - cy) / (rad * 0.86)
                d = dx * dx + dy * dy
                if d <= 1 and (best is None or cy > best[0]):
                    best = (cy, dx, dy, d)
            floor = h - 2.5 + 1.2 * math.sin(x * 0.35 + seed)
            if best is None or y > floor:
                continue
            _, dx, dy, d = best
            k = 3.2 - dx * 0.7 - dy * 1.3 - (0.8 if d > 0.8 and dx + dy > 0 else 0) + (hash2(x, y, seed) - 0.5) * 0.35
            low = max(0.0, (y - h * 0.62) / (h * 0.38))
            c = tone(r, k - low * 1.4)
            p.set(x, y, c[:3] + (int(255 - low * 90),))
    return p


def far_isle(w, seed, what):
    """Another island a long way off: a cap of grass, a wedge of rock, haze over all of it."""
    h = int(w * 0.72) + 16
    p = Pix(w, h)
    top = 16
    grass, rock = ramp("2f6a3b", "478c41", "6fae4a", "a6d064"), ramp("3a2a34", "5a4246", "7c5e58", "a2806c")
    for x in range(w):
        t = (x + 0.5) / w
        side = math.sin(t * math.pi)
        y0 = top + int((1 - side) * 3)
        deep = side ** 1.3 * w * (0.34 + 0.22 * smooth_noise(x, 0, w / 5.0, seed) + 0.1 * smooth_noise(x, 3, 3, seed))
        for y in range(y0, int(y0 + deep) + 3):
            if y < y0 + 3:
                c = tone(grass, 2.6 - (y - y0) * 0.6 - t)
            else:
                lit = smooth_noise(x * 1.2, y * 0.5, 3, seed + 1)
                c = tone(rock, 2.2 - (y - y0) / max(1.0, deep) * 1.4 + (lit - 0.5) * 1.6 - t * 0.6)
            if y < h:
                p.set(x, y, c)
    def small_tree(x, y, r):
        p.vline(x, y - 3, y, P.WOOD[2])
        for yy in range(-5, 3):
            for xx in range(-3, 4):
                if xx * xx + yy * yy * 0.9 <= 9:
                    p.set(x + xx, y - 6 + yy, tone(P.LEAF, 3.2 - xx * 0.35 - yy * 0.3))
    if what == "trees":
        for (t, dy) in ((0.3, 0), (0.45, 1), (0.66, 0), (0.78, 1)):
            small_tree(int(w * t), top + dy, 3)
    elif what == "house":
        x = int(w * 0.42)
        p.rect(x, top - 5, 9, 6, P.SAND[3])
        for k in range(5):
            p.hline(x - 1 + k // 2, x + 9 - k // 2, top - 6 - k, P.RED[3 if k % 2 else 2])
        p.rect(x + 3, top - 3, 2, 4, P.WOOD[1])
        p.set(x + 7, top - 3, P.LANTERN[4])
        small_tree(int(w * 0.75), top + 1, 3)
    elif what == "tower":
        x = int(w * 0.5)
        p.rect(x, top - 11, 5, 12, P.STONE[3])
        p.vline(x + 4, top - 11, top, P.STONE[2])
        for k in range(4):
            p.hline(x - 1 + k, x + 5 - k, top - 12 - k, P.VIOLET[3])
        p.set(x + 2, top - 8, P.LANTERN[4])
        small_tree(int(w * 0.25), top + 1, 3)
    haze = rgba("a8cfe8")
    for y in range(h):
        for x in range(w):
            c = p.p[x, y]
            if c[3]:
                p.p[x, y] = mix(c, haze, 0.42)[:3] + (255,)
    return p


def held_sun():
    """One sunset, held for a thousand years: a sun as wide as a village, standing on the edge of the world."""
    w, h, r = 300, 176, 82
    p = Pix(w, h)
    cx, cy = w / 2.0, h - 26.0
    disc = ramp("ffb24a", "ffc864", "ffdc84", "ffeeb0", "fffbe4", "ffffff")
    for y in range(h):
        for x in range(w):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            # bars of cloud that stopped halfway across it
            bar = smooth_noise(x * 0.10 + 40, y * 1.0, 4.2, 9) + smooth_noise(x * 0.24, y * 1.7, 4, 5) * 0.35
            low = max(0.0, min(1.0, (dy + r * 0.5) / (r * 0.9)))
            if d < r:
                k = 4.9 - (d / r) ** 2 * 1.9 - low * 1.7
                if bar > 0.98 - low * 0.16:
                    k -= 1.8
                p.set(x, y, tone(disc, k))
                if d > r - 1.6:
                    p.set(x, y, rgba("fff0b8"))
            else:
                a = math.atan2(dy, dx)
                ray = 0.72 + 0.28 * math.sin(a * 17 + 0.6) * math.sin(a * 7 + 1.4)
                k = max(0.0, 1 - (d - r) / 62.0) ** 1.6 * ray
                k = math.floor(k * 9 + ((x + y * 2) % 4) / 4.0) / 9
                if k > 0:
                    p.set(x, y, mix(rgba("ff9a4a"), rgba("ffe9a8"), k)[:3] + (int(210 * k),))
    return p


def build(sprites):
    sprites["sky.heldsun"] = (held_sun().img, 0, 0)
    for i, (w, h) in enumerate(((46, 18), (74, 27), (112, 38))):
        sprites["sky.cloud%d" % i] = (cloud(w, h, 11 + i * 7, DAY).img, 0, 0)
        sprites["sky.dark%d" % i] = (cloud(w, h, 13 + i * 5, DARK).img, 0, 0)
    for i, (w, what) in enumerate(((38, "trees"), (54, "house"), (30, "tower"))):
        sprites["sky.isle%d" % i] = (far_isle(w, 3 + i * 4, what).img, 0, 0)
