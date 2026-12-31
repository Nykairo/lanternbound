"""Land in the sky and the cloud it floats in. Rock hangs down in ribs, each one lit from the left like a post, turf laps
over the edge in tufts, and clouds are heaps of round heads in a few clear steps of light, never in specks.
"""
import math

import numpy as np

from px import Pix, mix, hash2, smooth_noise


def step(r, k, parts=2):
    """A colour of a ramp in whole or half steps, so that every patch keeps a clean edge."""
    k = max(0.0, min(len(r) - 1.0, round(k * parts) / float(parts)))
    i = int(k)
    return r[i] if i >= len(r) - 1 else mix(r[i], r[i + 1], k - i)


def ribs(p, x0, x1, front, depth, rock, seed, wide=8.0, rim=None, much=0.5, lobes=3.0):
    """The underside of a floating island, from x0 to x1: one wedge of rock, split into big upright blocks.

    front(x) is where the rock begins under the turf, depth how far down it goes at its deepest. rim is a light
    from below (a sunset, a fire) that catches the lower end of every block.
    """
    span = float(x1 - x0)

    def deep(x):
        t = min(0.999, max(0.001, (x - x0) / span))
        side = math.sin(t * math.pi)
        return depth * side ** 0.85 * (0.5 + 0.5 * smooth_noise(x - x0, 0, span / lobes, seed)) + 1.5

    # what lies behind, in the dark
    for xx in range(int(x0), int(x1) + 1):
        for d in range(int(deep(xx) * 0.72) + 1):
            p.set(xx, front(xx) + d, rock[1] if d < 3 else rock[0])
    blocks = []
    x, i = x0 + wide * 0.35, 0
    while x < x1 - wide * 0.15:
        half = wide * (0.5 + 0.34 * hash2(i, 1, seed))
        blocks.append((x, half, deep(x) * (0.74 + 0.3 * hash2(i, 2, seed)) + 1, i))
        x += half * 1.5
        i += 1
    # the shallow ones at the ends stand behind, the deep ones in the middle in front
    blocks.sort(key=lambda q: q[2])
    for (cx, half, long, i) in blocks:
        lean = (hash2(i, 3, seed) - 0.5) * 0.22 + ((cx - x0) / span - 0.5) * 0.22
        crack = 4 + int(hash2(i, 6, seed) * 5)
        for d in range(int(long) + 1):
            t = d / long
            h = half * (1 - max(0.0, t - 0.35) ** 1.5 * 1.3) if t < 1 else 0
            h = max(0.6, h + (hash2(d // 3, i, seed + 4) - 0.5) * 1.1)
            mid = cx - lean * d
            y = front(int(round(min(x1, max(x0, cx))))) + d
            ledge = (d + i * 2) % crack
            for xx in range(int(math.ceil(mid - h)), int(math.floor(mid + h)) + 1):
                if not (x0 <= xx <= x1) or y < front(xx):
                    continue
                u = (xx + 0.5 - mid) / max(0.8, h)
                k = len(rock) - 1.6 - (u + 1) * 0.95 - t * 1.35
                if ledge == 0 and d > 2:
                    k -= 1.0
                elif ledge == 1 and d > 2 and u < 0.4:
                    k += 0.5
                if u > 0.66 and h > 2:
                    k -= 0.8
                c = step(rock, k)
                if rim is not None:
                    left = long - d
                    if left < 1.5:
                        c = mix(c, rim, much)
                    elif left < 3.2:
                        c = mix(c, rim, much * 0.4)
                p.set(xx, y, c)


def drape(p, x0, x1, front, grass, seed, long=4, shade=None):
    """Turf hanging over the edge: tufts of different lengths, dark at their tips, with their shadow on the rock."""
    for xx in range(int(x0), int(x1) + 1):
        y = front(xx)
        n = smooth_noise(xx * 1.0, 2, 2.3, seed)
        tuft = 1 + int(n * long)
        for d in range(tuft):
            k = 2.0 - d * 0.7 + (0.7 if hash2(xx, 5, seed) > 0.72 else 0)
            p.set(xx, y + d, step(grass, k))
        if shade is not None and p.get(xx, y + tuft)[3]:
            p.set(xx, y + tuft, mix(p.get(xx, y + tuft), shade, 0.55))


PAD = 24


def _mask(w, h, balls, wrap=False, below=False, wide=1.06):
    """Which pixels lie in any of the balls. With below, everything under a ball counts as well."""
    yy, xx = np.mgrid[-PAD:h + PAD, -PAD:w + PAD]
    m = np.zeros(xx.shape, bool)
    for (cx, cy, r) in balls:
        dx = xx + 0.5 - cx
        if wrap:
            dx = (dx + w / 2.0) % w - w / 2.0
        dy = yy + 0.5 - cy
        d = (dx / (r * wide)) ** 2 + (dy / r) ** 2 <= 1
        if below:
            d |= (np.abs(dx) <= r * wide) & (dy > 0)
        m |= d
    return m


def _moved(m, dx, dy):
    """The same shape, dx to the right and dy further down."""
    return np.roll(np.roll(m, dy, 0), dx, 1)


def _knobs(balls, seed, much=0.36):
    """Smaller heads growing out of the upper side of bigger ones."""
    out = list(balls)
    for n, (cx, cy, r) in enumerate(balls):
        if r < 4.5:
            continue
        for s in range(3):
            q = max(1.6, r * (much + 0.16 * hash2(n * 3 + s, 3, seed)))
            a = -math.pi * (0.12 + 0.34 * s + 0.12 * hash2(n * 3 + s, 4, seed))
            out.append((cx + math.cos(a) * (r - q * 0.45), cy + math.sin(a) * (r - q * 0.45), q))
    return out


def _lay(k, m, body, size, gap=1.0, lit=None):
    """Lays one group of heads over what is there: a bright crescent, a lighter one, the body, and a shadow behind.
    lit says where the light reaches at all."""
    reach = max(1, int(round(size)))
    behind = _moved(m, 0, -1) | _moved(m, -1, 0)
    if size > 1.3:
        behind |= _moved(m, -1, -1) | _moved(m, 0, -2)
    if lit is None:
        lit = np.ones(m.shape, bool)
    dark = behind & ~m & (k > -50) & lit
    k[dark] -= gap
    k[m] = body
    k[m & lit & ~_moved(m, 2 * reach, 4 * reach)] = body + 1
    k[m & lit & ~_moved(m, reach, int(round(1.7 * reach)))] = body + 2
    return k


def _paint(w, h, k, r, rim=None, parts=2):
    p = Pix(w, h)
    for x in range(w):
        first = True
        for y in range(h):
            v = k[y + PAD, x + PAD]
            if v > -50:
                p.set(x, y, rim if first and rim is not None else step(r, v, parts))
                first = False
    return p


def sea(w, h, rows, r, seed, rim=None):
    """A strip of a sea of cloud that joins on to itself: rows of heaps, one in front of the other. The light lies on
    every heap in crescents, and further down it sinks into the shadow of its row.

    rows: (how far down, smallest heap, biggest heap, tone of the body)
    """
    k = np.full((h + 2 * PAD, w + 2 * PAD), -99.0)
    yy = np.mgrid[-PAD:h + PAD, -PAD:w + PAD][0]
    for n, (down, small, big, body) in enumerate(rows):
        heaps, x, i = [], 0.0, 0
        while x < w - small * 0.6:
            q = hash2(i, n, seed)
            size = small + (big - small) * q * q
            swell = math.sin((x / w * 2 + n * 0.37) * math.tau) * 2.0 + math.sin((x / w * 5 + n * 0.6) * math.tau) * 1.0
            heaps.append((x, down + swell + (big - size) * 0.45 + size * 1.25, size, i))
            x += size * (1.15 + 0.4 * hash2(i, n, seed + 4))
            i += 1
        heaps.sort(key=lambda t: (hash2(t[3], n, seed + 7) > 0.5, t[1]))
        lot = np.zeros(k.shape, bool)
        for (cx, cy, size, i) in heaps:
            balls = [(cx, cy, size), (cx - size * 0.82, cy + size * 0.42, size * 0.62), (cx + size * 0.8, cy + size * 0.5, size * 0.55)]
            m = _mask(w, h, _knobs(balls, seed + i), True, True)
            _lay(k, m, body, max(1.0, size / 9.0), 1.0, yy < cy + size * (0.05 + 0.3 * hash2(i, n, seed + 8)))
            foot = m & (yy > cy + size * 0.55 + np.sin((np.mgrid[-PAD:h + PAD, -PAD:w + PAD][1] % w) * math.tau * 9 / w + i) * 1.2)
            k[foot] = body - 0.5
            lot |= m
        deep = yy - down - big * 2.1
        k[lot & (deep > 0)] = np.minimum(k, body - 1)[lot & (deep > 0)]
    return _paint(w, h, k, r, rim)


def cumulus(w, h, groups, r, seed, foot=1.0):
    """One cloud by itself, white where the light is and blue underneath.

    groups: from the back to the front, each a list of heads (x, y, radius); every group is lit as one shape.
    """
    k = np.full((h + 2 * PAD, w + 2 * PAD), -99.0)
    yy, xx = np.mgrid[-PAD:h + PAD, -PAD:w + PAD]
    size = h / 26.0
    # a flat bed, so that no sky shows through between the heads in front
    whole = (np.abs(xx + 0.5 - w / 2.0) < w * 0.4) & (yy > h * 0.6)
    k[whole] = 2
    for n, balls in enumerate(groups):
        m = _mask(w, h, _knobs(balls, seed + n * 7))
        whole |= m
        _lay(k, m, 2, size)
    floor = h - 2.2 + np.sin(xx * 0.42 + seed) * 0.9 - (np.abs(xx + 0.5 - w / 2.0) / w * 2.0) ** 3 * 2.5
    k[yy > floor] = -99
    # the foot lies in the cloud's own shadow
    low = yy > floor - 4.2 * size * foot + np.sin(xx * 0.8 + seed) * 0.8
    k[(k > -50) & low] = np.minimum(k, 1)[(k > -50) & low]
    k[(k > -50) & (yy > floor - 1.6 * size)] = 0
    return _paint(w, h, k, r, None, 1)
