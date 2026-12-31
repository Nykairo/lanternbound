"""Everything with a trunk. A crown is made of clumps, a clump is made of small bunches of leaves, and every bunch is
round at the edge, lit at its upper left and throws a little shade on the next one. Trunks fork into the crown, spread
into roots and have bark on them. Kinds that stand about in numbers come in a few shapes: "tree_oak~1" is an oak too.
"""
import math

import numpy as np

import palette as P
from clay import hashes, noise
from px import Pix, darker, hash2, mix, poly, rgba

INK = P.INK


def ramp(*cols):
    return [rgba(c) for c in cols]


# greens lean toward blue in the shade and toward yellow in the light
OAK = ramp("12292a", "1a4033", "27603a", "3f863f", "69ad47", "a3d15f")
OLD_OAK = ramp("14282a", "1d3d33", "2c5b38", "47803c", "74a645", "b0cc5c")
YOUNG = ramp("173330", "20503a", "337441", "549a45", "85bf50", "c2e074")
MOSSY = ramp("1d2a22", "2c4026", "435c2c", "627c36", "8ba048", "bcc468")
BIRCH = ramp("1b4034", "28603a", "418444", "66a84e", "98cb62", "d0ea8c")
WILLOW = ramp("1a3a32", "28533a", "3d7044", "5b914f", "84b361", "b8d585")
FIR = ramp("0f2628", "163a32", "20543a", "327240", "56934a", "8dba5c")
FROSTED = ramp("10282e", "193e3e", "27594c", "3f7a60", "68a07c", "9cc6a2")
SNOW = ramp("7f9ec8", "adc7e4", "d6e6f5", "f4faff")
STARRY = ramp("1f1740", "35235f", "553687", "7e54b2", "ad86d8", "dfc8f6")
TEAL = ramp("0f343e", "155458", "1f7f7a", "36aa9c", "76d8c6", "ccf8ee")
MIRROR = ramp("55688a", "7d90ae", "a5b7cd", "cbd8e8", "e8f0f8", "ffffff")
NIGHT = ramp("0b1030", "141d4c", "22306e", "354892", "5268b6", "8198dc")
WET_INK = ramp("0a0812", "151024", "221a38", "322850", "4a3e6e", "6a5a92")
OWLISH = ramp("0a1a18", "11291f", "1a3b29", "295036", "3f6a45", "5f8c5c")
REMEMBERED = ramp("1f5457", "2f7c74", "58a892", "8ccfae", "c0ecca", "f0ffe4")

BARK = ramp("2c1a20", "472a26", "694030", "8f5b3c", "ba824f")
OLD_BARK = ramp("261c22", "3d2c2a", "5a4236", "7b5e46", "a0825c")
PAPER = ramp("6e6a80", "a19cab", "d0ccd0", "f0ece6", "fffdf6")
GREY = ramp("34303f", "524e60", "767286", "9f9cae", "cbc9d6")
DARK_BARK = ramp("140e1c", "231a30", "352a44", "4a3c58", "66567a")
INK_BARK = ramp("08060e", "120d1a", "1f1829", "30273c", "463a54")
PALE = ramp("3f3a4a", "645d70", "8f879c", "bdb4c6", "e6e0ea")


# --- crowns ------------------------------------------------------------------------------------------------

class Crown:
    """Clumps from back to front. Each is kept as a set of bunches, so its edge is scalloped and never a circle."""

    def __init__(self, w, h, seed, size=3.7):
        self.w, self.h, self.seed, self.size = w, h, seed, size
        self.y, self.x = (a + 0.5 for a in np.mgrid[0:h, 0:w].astype(float))
        self.of = np.full((h, w), -1)
        self.k = np.zeros((h, w))
        self.n = 0
        self.dots = []

    def clump(self, cx, cy, rx, ry, mid=0.52, gain=1.0, size=None):
        size = size or self.size
        s = self.seed * 7 + self.n * 13
        gx, gy = self.x / size, self.y / (size * 0.82)
        best = np.full((self.h, self.w), 99.0)
        bx, by, who = np.zeros_like(best), np.zeros_like(best), np.zeros_like(best)
        inside = np.zeros((self.h, self.w), dtype=bool)
        for oy in (-1, 0, 1):
            for ox in (-1, 0, 1):
                ix, iy = np.floor(gx) + ox, np.floor(gy) + oy
                px_ = ix + 0.5 * (iy % 2) + 0.1 + 0.5 * hashes(ix, iy, s + 1)
                py_ = iy + 0.2 + 0.6 * hashes(ix, iy, s + 2)
                q = (gx - px_) ** 2 + (gy - py_) ** 2
                # a bunch belongs to the clump if its middle lies in it
                wx, wy = (px_ * size - cx) / rx, (py_ * size * 0.82 - cy) / ry
                there = wx * wx + wy * wy < 0.94
                nearer = q < best
                take = nearer & there & (q < 0.62)
                best = np.where(take, q, best)
                bx, by = np.where(take, gx - px_, bx), np.where(take, gy - py_, by)
                who = np.where(take, hashes(ix, iy, s + 3), who)
                inside |= take
        dx, dy = (self.x - cx) / rx, (self.y - cy) / ry
        d = dx * dx + dy * dy
        inside = inside & (d < 1.22) | (d < 0.66)
        # round, and lit from the upper left; the far side gets a little light back from the ground
        turn = dx * 0.24 + dy * 0.34
        k = mid - np.where(turn > 0.3, 0.3 - (turn - 0.3) * 0.5, turn) * gain - (bx * 0.8 + by) * 0.26 + (who - 0.5) * 0.12
        # what lies just below and right of the clump in front is in its shade
        before = inside
        low = np.zeros_like(inside)
        for (sx, sy, much) in ((1, 2, 1), (0, 1, 1), (1, 1, 1)):
            low |= np.roll(np.roll(before, sy, 0), sx, 1)
        ring = low & ~inside & (self.of >= 0)
        self.k[ring] -= 0.24
        rim = (np.roll(before, -1, 0) | np.roll(before, 1, 1) | np.roll(before, -1, 1)) & ~inside & (self.of >= 0) & ~ring
        self.k[rim] -= 0.1
        self.k[inside] = k[inside]
        self.of[inside] = self.n
        self.n += 1
        return self

    def paint(self, p, r, lift=0.0, low=0.12, leaves=0.05):
        there = self.of >= 0
        if not there.any():
            return
        ys, xs = np.nonzero(there)
        y0, y1, x0, x1 = ys.min(), ys.max(), xs.min(), xs.max()
        n = len(r) - 1
        k = self.k + lift - low * (self.y - y0) / max(1, y1 - y0) - 0.08 * (self.x - x0) / max(1, x1 - x0) + 0.08
        # the hem of the crown, where no light gets to
        under = there & ~np.pad(there, ((0, 2), (0, 0)))[2:]
        k = np.where(under, k - 0.12, k)
        for y in range(self.h):
            for x in range(self.w):
                if there[y, x]:
                    p.set(x, y, r[int(max(0, min(n, round(float(k[y, x]) * n))))])
        # single leaves that stick out
        for y in range(1, self.h - 1):
            for x in range(1, self.w - 1):
                if there[y, x] or hash2(x, y, self.seed + 71) > leaves:
                    continue
                for (dx, dy) in ((1, 0), (-1, 0), (0, 1)):
                    if there[y + dy, x + dx]:
                        p.set(x, y, r[int(max(1, min(n, round(float(k[y + dy, x + dx]) * n))))])
                        break


def crown(p, clumps, r, seed=0, size=3.7, lift=0.0, low=0.12, leaves=0.05):
    c = Crown(p.w, p.h, seed, size)
    for q in clumps:
        c.clump(*q)
    c.paint(p, r, lift, low, leaves)
    return c


# --- trunks ------------------------------------------------------------------------------------------------

def bole(p, ax, top, foot, w, r=BARK, flare=2.4, bend=0.0, roots=3, seed=5, knots=()):
    """A trunk with its foot in the ground: a bit thinner in the middle, wide where the roots begin."""
    tall = foot - top
    n = len(r) - 1
    for y in range(top, foot + 1):
        t = (y - top) / tall
        half = w / 2.0 * (1.0 - 0.12 * math.sin(t * math.pi)) + flare * max(0, t - 0.62) ** 2 / 0.145
        mid = ax + bend * math.sin(t * math.pi) * 2
        lo, hi = mid - half, mid + half
        for x in range(int(round(lo)), int(round(hi))):
            # between two roots there is earth, not wood
            if y >= foot - 1 and (y == foot or hash2(x, seed, 13) > 0.6) and hash2(x // 2, seed, 12) < 0.45:
                continue
            d = (x + 0.5 - lo) / max(1.0, hi - lo)
            k = 3.3 - d * 2.7
            # grooves run down the bark
            g = noise(np.array([(x - mid) * 1.9 + 40.0]), np.array([y * 0.33]), 1.7, seed)[0]
            k += -0.9 if g > 0.66 else 0.5 if g < 0.24 else 0
            p.set(x, y, r[int(max(0, min(n, round(k))))])
    for i in range(roots):
        side = -1 if i % 2 == 0 else 1
        reach = w / 2.0 + flare + 0.6 + (i // 2) * 1.2 + hash2(i, seed, 9) * 1.4
        x0 = ax + side * (w / 2.0 - 0.4)
        for s in range(9):
            t = s / 8.0
            x, y = x0 + side * (reach - w / 2.0) * t, foot - 3 + 3 * t ** 0.6
            p.set(int(round(x)), int(round(y)), r[3 if side < 0 else 2])
            p.set(int(round(x)), int(round(y)) + 1, r[1]) if y + 1 <= foot else None
    for (x, y) in knots:
        p.set(x, y, r[0])
        p.set(x + 1, y, r[0])
        p.set(x, y - 1, r[1])
        p.set(x + 1, y + 1, r[4])


def limb(p, pts, r, w0, w1):
    """A branch through points, getting thinner, lit from the upper left."""
    n = len(pts) - 1
    long = sum(math.hypot(b[0] - a[0], b[1] - a[1]) for a, b in zip(pts, pts[1:]))
    steps = max(4, int(long * 2))
    for i in range(steps + 1):
        t = i / steps * n
        j = min(n - 1, int(t))
        f = t - j
        x, y = pts[j][0] + (pts[j + 1][0] - pts[j][0]) * f, pts[j][1] + (pts[j + 1][1] - pts[j][1]) * f
        w = w0 + (w1 - w0) * i / steps
        flat = abs(pts[j + 1][0] - pts[j][0]) > abs(pts[j + 1][1] - pts[j][1])
        m = max(1, int(round(w)))
        for q in range(m):
            c = r[3] if q == 0 else r[1] if q == m - 1 and m > 1 else r[2]
            if flat:
                p.set(int(round(x)), int(round(y - w / 2 + q)), c)
            else:
                p.set(int(round(x - w / 2 + q)), int(round(y)), c)


def under(p, y0, y1, much=0.5, x0=0, x1=None):
    """The crown throws its shadow on the top of the trunk. The shade is a cool one."""
    for y in range(y0, y1 + 1):
        for x in range(x0, p.w if x1 is None else x1):
            c = p.get(x, y)
            if c[3]:
                p.p[x, y] = mix(c, rgba("171431"), much * (1 - (y - y0) / (y1 - y0 + 1.0)))


def finished(p, ax, foot):
    p.outline(INK)
    return p, ax, foot + 1


# --- the kinds -----------------------------------------------------------------------------------------------

def oak(shape=0, r=OAK, bark=BARK):
    p = Pix(42, 52)
    ax, foot = 21, 50
    bole(p, ax, 26, foot, 5, bark, seed=5 + shape, bend=(0, 0.5, -0.5)[shape % 3])
    forks = (((ax - 1, 34, ax - 7, 26), (ax + 1, 33, ax + 7, 25)), ((ax - 1, 35, ax - 8, 27), (ax + 1, 32, ax + 5, 24)),
             ((ax - 1, 33, ax - 5, 25), (ax + 1, 35, ax + 9, 27)))[shape % 3]
    for (x0, y0, x1, y1) in forks:
        limb(p, [(x0, y0), ((x0 + x1) / 2.0 + (1 if x1 < x0 else -1), (y0 + y1) / 2.0), (x1, y1)], bark, 2.6, 1.6)
    under(p, 26, 37)
    clumps = {
        0: [(ax, 18, 13, 11), (ax + 9, 21, 7.6, 6.4), (ax - 9, 22, 7.8, 6.4), (ax + 3, 10, 8.4, 6.4), (ax - 5, 13, 8.4, 6.8), (ax + 4, 23.5, 7, 5.2), (ax - 3, 25, 5.4, 3.8)],
        1: [(ax, 17, 12, 11), (ax - 10, 20, 8, 6.6), (ax + 9, 17, 7.6, 6.8), (ax - 2, 9.5, 9, 6.6), (ax + 7, 24, 6.2, 4.8), (ax - 4, 24, 7.4, 5), (ax + 3, 17, 6, 4.6)],
        2: [(ax, 19, 13, 9.6), (ax + 10, 23, 7, 5.8), (ax - 9, 17, 8, 7), (ax + 4, 12, 9, 7.4), (ax - 6, 25, 6.4, 4.6), (ax + 3, 24, 7.4, 5), (ax - 3, 10, 5.6, 4.6)],
    }[shape % 3]
    crown(p, clumps, r, 11 + shape * 7)
    return finished(p, ax, foot)


def big(shape=0):
    p = Pix(56, 66)
    ax, foot = 28, 64
    bole(p, ax, 34, foot, 9, OLD_BARK, flare=3.6, roots=4, seed=15 + shape, knots=((ax - 2, 50),) if shape else ((ax + 1, 53),))
    for (x0, y0, x1, y1, w) in ((ax - 2, 45, ax - 13, 32, 3.4), (ax + 2, 44, ax + 13, 31, 3.4), (ax, 42, ax + 1, 30, 4)):
        limb(p, [(x0, y0), ((x0 + x1) / 2.0 + (1.5 if x1 < x0 else -1.5), (y0 + y1) / 2.0), (x1, y1)], OLD_BARK, w, 2)
    under(p, 32, 48, 0.55)
    if shape == 0:
        clumps = [(ax, 24, 20, 17), (ax - 15, 28, 10.5, 8.6), (ax + 15, 27, 10.5, 8.6), (ax + 5, 11, 12, 8.6), (ax - 8, 15, 12, 9.4), (ax + 11, 18, 9.6, 7.4),
                  (ax - 8, 32, 9.6, 6.4), (ax + 7, 32, 10, 6.6), (ax, 24, 9, 6.4)]
    else:
        clumps = [(ax, 25, 20, 16), (ax - 16, 24, 10, 8.8), (ax + 16, 29, 9.8, 7.8), (ax - 4, 11.5, 13, 9), (ax + 10, 17, 11.4, 9), (ax - 10, 20, 9.6, 7.4),
                  (ax + 4, 33, 10.6, 6.4), (ax - 10, 33, 9, 5.8), (ax + 2, 24, 8.4, 6)]
    crown(p, clumps, OLD_OAK, 31 + shape * 5, 4.3)
    return finished(p, ax, foot)


APPLES = ((-9, 15), (-2, 10), (6, 13), (12, 20), (-12, 23), (-4, 20), (4, 24), (9, 27), (-7, 28))


def orchard(r=YOUNG, bark=BARK, fruit=True):
    """The fruit tree, and the same one as somebody in the Still Court remembers it: the shapes have to match."""
    p = Pix(40, 50)
    ax, foot = 20, 48
    bole(p, ax, 28, foot, 5, bark, seed=8, bend=-0.4)
    limb(p, [(ax - 1, 36), (ax - 4, 32), (ax - 9, 28)], bark, 2.6, 1.6)
    limb(p, [(ax + 1, 35), (ax + 4, 31), (ax + 8, 27)], bark, 2.6, 1.6)
    under(p, 28, 38)
    crown(p, [(ax, 19, 13, 10.6), (ax + 9, 22, 7, 6.4), (ax - 9, 23, 7, 6), (ax + 4, 12, 8.4, 6.6), (ax - 5, 14, 8.6, 7), (ax, 25, 7.6, 5)], r, 23)
    if fruit:
        for i, (x, y) in enumerate(APPLES):
            x += ax
            red = P.RED if i % 4 != 2 else P.LANTERN
            for (dx, dy, k) in ((0, 0, 4), (1, 0, 3), (0, 1, 3), (1, 1, 2)):
                p.set(x + dx, y + dy, red[k])
            p.set(x + 1, y - 1, r[1])
            p.set(x, y + 2, r[1])
            p.set(x + 1, y + 2, r[0])
    return finished(p, ax, foot)


def birch(shape=0):
    p = Pix(34, 54)
    ax, foot = 17, 52
    bole(p, ax, 14, foot, 4, PAPER, flare=1.2, roots=2, seed=3, bend=(0.5, -0.6)[shape % 2])
    for (x0, y0, x1, y1) in ((ax - 1, 36, ax - 8, 27), (ax + 1, 31, ax + 8, 22), (ax - 1, 26, ax - 6, 17)):
        limb(p, [(x0, y0), (x1, y1)], PAPER, 1.4, 1)
    # its marks: short dark lines that go a bit round the trunk
    for i, y in enumerate(range(30, foot - 1, 4)):
        x = ax - 2 + (i * 2 + shape) % 3
        p.set(x, y, rgba("2e2838"))
        p.set(x + 1, y, rgba("4a4352"))
        if i % 2:
            p.set(x, y + 1, rgba("6e6a80"))
    under(p, 24, 34, 0.42)
    if shape == 0:
        clumps = [(ax, 15, 9, 11), (ax + 6, 21, 6.8, 5.6), (ax - 6, 25, 7, 5.4), (ax - 4, 15.5, 6.6, 5.4), (ax + 3, 8, 6.4, 5.4), (ax + 5, 14.5, 5.4, 4.4)]
    else:
        clumps = [(ax, 15, 8.6, 11), (ax - 6, 20, 6.6, 5.6), (ax + 7, 25, 6.6, 5.2), (ax + 4, 16, 6.4, 5.4), (ax - 2, 8, 6.6, 5.6), (ax - 1, 25, 5.4, 4)]
    crown(p, clumps, BIRCH, 41 + shape * 3, 3.2, leaves=0.1)
    return finished(p, ax, foot)


def mossy(shape=0):
    """Old and bent, with beards of moss hanging from it."""
    p = Pix(44, 52)
    ax, foot = 22, 50
    side = -1 if shape else 1
    bole(p, ax, 26, foot, 6, OLD_BARK, flare=3, bend=1.1 * side, roots=4, seed=19, knots=((ax - 1 + side, 41),))
    for (dx0, y0, dx1, y1, w) in ((-1, 36, -10, 28, 3), (1, 34, 9, 25, 3), (3, 39, 9, 36, 1.6)):
        limb(p, [(ax + dx0 * side, y0), (ax + (dx0 + dx1) / 2.0 * side, (y0 + y1) / 2.0 + 1), (ax + dx1 * side, y1)], OLD_BARK, w, 1.4)
    for (x, y) in ((ax - 3, 47), (ax - 2, 46), (ax - 4, 49), (ax - 2, 48), (ax + 2 * side, 37), (ax + 3 * side, 38), (ax - 2, 43)):
        p.set(x, y, P.MOSS[3])
        p.set(x, y + 1, P.MOSS[2])
    under(p, 26, 37)
    clumps = [(ax, 18, 14, 9.6), (ax - 11 * side, 20, 8, 6.6), (ax + 11 * side, 18, 7.8, 6.8), (ax - 4 * side, 11, 9.6, 6.8), (ax + 6 * side, 12, 7.4, 5.6),
              (ax + 3 * side, 24, 7.4, 4.8), (ax - 6 * side, 25, 6.4, 4)]
    c = crown(p, clumps, MOSSY, 53 + shape, 3.6)
    beards(p, c, MOSSY, 0.42, 9, 3 + shape)
    return finished(p, ax, foot)


def beards(p, c, r, often, long, seed, light=3):
    """Strands from the hem of a crown, two pixels wide at the top, thin at the end."""
    there = c.of >= 0
    x = 1
    while x < c.w - 2:
        ys = np.nonzero(there[:, x])[0]
        if len(ys) and hash2(x, seed, 7) < often + 0.25:
            y = int(ys.max())
            n = 3 + int(hash2(x, seed, 8) * long)
            for k in range(n):
                p.set(x, y + k, r[light if k % 4 else light + 1] if k < n - 1 else r[light - 1])
                if k < n * 0.55:
                    p.set(x + 1, y + k, r[light - 1 if k % 3 else light - 2])
            x += 3
        else:
            x += 1


def willow(shape=0):
    """A curtain: long strands in bundles, darker between them, and the trunk behind."""
    p = Pix(48, 54)
    ax, foot = 24, 52
    bole(p, ax, 22, foot, 5, OLD_BARK, flare=2.4, bend=(-0.7, 0.8)[shape], seed=27)
    under(p, 22, 44, 0.6)
    back = ramp("16302f", "1d4236", "28563c", "356a42")
    # behind the trunk, then in front of it
    for i in range(15):
        x = ax - 17 + i * 2.4
        top, n = 16 + abs(x - ax) * 0.3, 17 + hash2(i, 3, shape) * 7
        for k in range(int(n)):
            for q in (0, 1):
                p.set(int(x + q), int(top + k), back[(0 if k > n - 3 else 1) + (q == 0 and i % 3 == 0)]) if abs(x + q - ax) > 3.4 or k < 7 else None
    crown(p, [(ax, 14, 15, 9.4), (ax - 11, 17, 8, 6.2), (ax + 11, 17, 8, 6.2), (ax - 4, 9, 9.4, 6.4), (ax + 6, 11, 7.6, 5.6)], WILLOW, 61 + shape, 3.6, low=0.1)
    for i in range(18):
        x = ax - 20 + i * 2.35 + hash2(i, 5, shape + 40) * 0.8
        off = abs(x - ax) / 20.0
        if 0.02 < off < 0.17 and (i + shape) % 2:
            continue
        top = 10 + off * off * 9 + hash2(i, 6, shape + 40) * 3
        n = 20 + hash2(i, 7, shape + 40) * 10 - off * 3
        lit = 3.4 - (x - ax) / 20.0 * 1.1
        for k in range(int(n)):
            t = k / n
            xx = x + (x - ax) * 0.06 * math.sin(t * 2.4) + (0.8 * math.sin(k * 0.5 + i) if t > 0.4 else 0)
            j = lit + (0.9 if (k + i * 2) % 5 == 0 else 0) - (0.9 if (k + i * 2) % 5 == 3 else 0) - t * 0.7
            p.set(int(round(xx)), int(top + k), WILLOW[int(max(1, min(5, round(j))))])
            if t < 0.82:
                p.set(int(round(xx)) + 1, int(top + k), WILLOW[int(max(1, min(4, round(j - 1.2))))])
    return finished(p, ax, foot)


def dead(shape=0):
    """Nothing on it any more but the wind. One bough is broken off short."""
    p = Pix(40, 50)
    ax, foot = 20, 48
    side = -1 if shape else 1
    bole(p, ax, 22, foot, 5, GREY, flare=2.6, bend=0.9 * side, roots=4, seed=33, knots=((ax - 1, 36),))
    p.set(ax - 1, 37, GREY[0])
    p.set(ax, 37, GREY[0])

    def go(pts, w0, w1):
        limb(p, [(ax + x * side, y) for (x, y) in pts], GREY, w0, w1)
    go([(0, 26), (-1, 19), (1, 12), (0, 6)], 3.4, 1)
    go([(-1, 31), (-6, 25), (-9, 17), (-14, 12)], 3, 1)
    go([(1, 28), (6, 23), (10, 15), (10, 8)], 3, 1)
    go([(-7, 23), (-12, 22), (-17, 19)], 1.6, 1)
    go([(-9, 17), (-8, 11), (-10, 7)], 1.4, 1)
    go([(9, 17), (14, 14), (18, 9)], 1.6, 1)
    go([(12, 15), (17, 16)], 1.1, 1)
    go([(0, 16), (-4, 11), (-3, 7)], 1.3, 1)
    go([(1, 12), (5, 8), (5, 4)], 1.2, 1)
    # the stump of a bough, with fresh wood where it broke
    go([(2, 35), (7, 32)], 2.6, 2.4)
    p.set(ax + 8 * side, 31, GREY[4])
    p.set(ax + 8 * side, 32, P.WOOD[4])
    p.set(ax + 8 * side, 33, P.WOOD[3])
    return finished(p, ax, foot)


def fir(shape=0, snowy=False):
    """Skirts of needles, one over the other. Every tip is lit, and the underside of each skirt lies in shade."""
    p = Pix(38, 56)
    ax, foot = 19, 54
    bole(p, ax, 42, foot, 4, BARK, flare=1.6, roots=2, seed=44)
    under(p, 42, 50, 0.6)
    r = FROSTED if snowy else FIR
    rows = {0: ((31, 47, 15.5), (24, 39, 13), (17, 31, 10.6), (10, 23, 7.8), (3, 15, 5)),
            1: ((33, 46, 13.6), (26, 40, 12.4), (19, 33, 10.2), (12, 26, 8), (6, 18, 5.6), (1, 10, 3.2))}[shape]
    n = len(r) - 1
    white = {}
    for i, (top, low, half) in enumerate(rows):
        for x in range(int(ax - half - 1), int(ax + half + 2)):
            d = (x + 0.5 - ax - 0.5) / half
            if abs(d) > 1:
                continue
            # boughs hang in points, longer in the middle, and curl up a little at the ends
            j = (x - ax + i * 3 + 60) % 5
            tip = (0, 1.4, 2.4, 1.4, 0.2)[j]
            hem = low - 2.4 + tip - 3.6 * abs(d) ** 1.6 + (hash2(x // 5, i, 3 + shape) - 0.5) * 1.4
            head = top + (low - top) * abs(d) ** 1.25 * 0.86
            for y in range(int(round(head)), int(round(hem)) + 1):
                t = (y - head) / max(1.0, hem - head)
                k = 2.5 - d * 1.5 + t * 0.7
                # each point has a lit side and a dark side, and the light catches its end
                k += (0.7, 0.8, 0.2, -0.6, -0.9)[j] * t * t
                if y > hem - 1.4:
                    k += 0.8 if j < 3 else 0
                p.set(x, y, r[int(max(0, min(n, round(k))))])
            # the skirt below lies in the shade of this one
            for q in range(1, 6):
                y = int(round(hem)) + q
                c = p.get(x, y)
                if c[3] and i:
                    # snow in the shade is blue
                    p.p[x, y] = mix(c, SNOW[0] if c[2] > 170 else r[0], (0.95, 0.8, 0.55, 0.35, 0.15)[q - 1])
            if snowy:
                deep = (hem - head) * (0.62 if d < 0.2 else 0.42) * (0.72 + 0.5 * hash2((x + i) // 3, i, 21))
                white[i, x] = (int(round(head)), int(round(head + deep)), d)
        if snowy:
            for x in range(int(ax - half - 1), int(ax + half + 2)):
                if (i, x) not in white:
                    continue
                y0, y1, d = white[i, x]
                for y in range(y0, y1 + 1):
                    if p.get(x, y)[3]:
                        k = 3.3 - d * 1.6 - (y - y0) / max(1.0, y1 - y0) * 1.4
                        p.set(x, y, SNOW[int(max(0, min(3, round(k))))])
    if snowy:
        for x in range(ax - 5, ax + 6):
            if hash2(x, 4, 4) > 0.2:
                p.set(x, foot, SNOW[2 if x < ax else 1])
    return finished(p, ax, foot)


def shard(p, x, y, a, long, wide, r):
    """A column of crystal: a light face, a middle one and a dark one, and a point that catches the sun."""
    ux, uy = math.cos(a), math.sin(a)
    vx, vy = -uy, ux
    if vx > 0:
        vx, vy = -vx, -vy
    neck = max(0.45, 1 - 1.5 * wide / long)

    def at(t, q):
        return x + ux * long * t + vx * wide * q, y + uy * long * t + vy * wide * q
    tip = at(1, 0.1)
    poly(p, [at(0, 1), at(neck, 1), tip, at(neck, 0.25), at(0, 0.25)], r[4])
    poly(p, [at(0, 0.25), at(neck, 0.25), tip, at(neck, -0.45), at(0, -0.45)], r[3])
    poly(p, [at(0, -0.45), at(neck, -0.45), tip, at(neck, -1), at(0, -1)], r[2])
    (ax, ay), (bx, by) = at(0.12, 0.8), at(neck, 0.8)
    p.line(ax, ay, bx, by, r[5])
    p.line(bx, by, tip[0], tip[1], r[5])


def cluster(p, x, y, long, seed, r, lean=0.0, count=5):
    """Crystals growing out of the end of a bough: the long one stands in the middle, in front."""
    order = sorted(range(count), key=lambda i: -abs(i - (count - 1) / 2.0))
    for i in order:
        off = i - (count - 1) / 2.0
        a = -math.pi / 2 + lean + off * (1.05 if count > 3 else 0.8) * 2 / count + (hash2(i, seed, 3) - 0.5) * 0.16
        f = 1 - 0.17 * abs(off) - 0.12 * hash2(i, seed, 4)
        one = Pix(p.w, p.h)
        shard(one, x + off * 1.5, y - (0 if abs(off) > 0.6 else -1), a, long * f, 2.3 if abs(off) < 0.6 else 1.9, r if off < 0.6 else [mix(c, r[1], 0.22) for c in r])
        one.outline(r[0])
        p.paste(one, 0, 0)


def crystal(shape=0):
    """It grew like any other tree. But where the leaves should be there is something that rings in the wind."""
    p = Pix(46, 56)
    ax, foot = 23, 54
    side = -1 if shape else 1

    def go(pts, w0, w1):
        limb(p, [(ax + x * side, y) for (x, y) in pts], GREY, w0, w1)
    bole(p, ax, 28, foot, 5, GREY, seed=51, bend=0.6 * side, roots=4)
    go([(0, 31), (-1, 25), (0, 20)], 4, 2.6)
    go([(-1, 37), (-6, 32), (-12, 28)], 3, 2)
    go([(1, 34), (7, 29), (12, 23)], 3, 2)
    go([(-1, 30), (-5, 25), (-7, 20)], 2.4, 1.6)
    under(p, 24, 36, 0.35)
    deep = [mix(c, TEAL[0], 0.3) for c in TEAL]
    cluster(p, ax - 6 * side, 21, 11, 3 + shape, deep, -0.34 * side)
    cluster(p, ax + 6 * side, 22, 10, 5 + shape, deep, 0.3 * side)
    cluster(p, ax + 13 * side, 25, 13, 7 + shape, TEAL, 0.42 * side)
    cluster(p, ax - 13 * side, 30, 12.5, 9 + shape, TEAL, -0.42 * side)
    cluster(p, ax, 22, 18, 11 + shape, TEAL, 0.03 * side)
    cluster(p, ax + 5 * side, 31, 6.4, 13 + shape, TEAL, 0.5 * side, 3)
    for (x, y) in ((ax - 12 * side, 18), (ax + 1, 6), (ax + 15 * side, 14)):
        p.set(x, y, P.WHITE)
        for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            p.set(x + dx, y + dy, TEAL[5])
    return finished(p, ax, foot)


def blossom(p, x, y, r, core):
    """A star of a flower: five pixels and a heart."""
    for (dx, dy, k) in ((0, -1, 2), (-1, 0, 2), (1, 0, 1), (0, 1, 0)):
        p.set(x + dx, y + dy, r[k])
    p.set(x, y, core)


def star(shape=0):
    p, ax, foot = oak(shape, STARRY, DARK_BARK)
    gold = ramp("b87a2c", "eab64a", "ffe486")
    at = {0: ((-13, 21), (-8, 11), (-3, 17), (1, 7), (6, 13), (11, 19), (4, 23), (-6, 25), (14, 25)),
          1: ((-14, 18), (-7, 8), (-9, 24), (-1, 14), (5, 8), (9, 15), (2, 20), (10, 24), (-3, 26)),
          2: ((-12, 15), (-6, 9), (4, 10), (10, 15), (13, 23), (3, 18), (-4, 19), (-7, 26), (4, 26))}[shape]
    for i, (x, y) in enumerate(at):
        if i % 3 == 2:
            p.set(ax + x, y, gold[2])
            p.set(ax + x, y + 1, STARRY[1])
        else:
            blossom(p, ax + x, y, gold, P.WHITE)
    return p, ax, foot


def mirror(shape=0):
    """Its leaves are looking glasses. Bend down to one and it shows you the sky behind you, never yourself."""
    p, ax, foot = oak(shape + 1, MIRROR, GREY)
    at = {0: ((-9, 8, 5), (-3, 13, 6), (4, 11, 4), (-13, 19, 4), (6, 20, 6), (-6, 25, 4), (12, 17, 3)), 1: ((-11, 14, 5), (0, 8, 5), (6, 14, 6), (-4, 20, 5), (11, 23, 4), (3, 25, 4), (-9, 24, 3))}[shape]
    for (x, y, n) in at:
        # two gleams side by side, a broad one and a thin one
        for k in range(n):
            for (off, c) in ((0, P.WHITE), (1, P.WHITE), (3, MIRROR[4])):
                xx, yy = ax + x + k + off, y - k + n // 2
                if p.get(xx, yy)[3] and p.get(xx, yy)[:3] != INK[:3]:
                    p.set(xx, yy, c)
    # a bit of blue sky and a bit of evening in some of them
    for i in range(16):
        a, q = hash2(i, 1, 90 + shape) * math.tau, math.sqrt(hash2(i, 2, 90 + shape))
        x, y = int(ax + math.cos(a) * 13 * q), int(17 + math.sin(a) * 10 * q)
        for (dx, dy) in ((0, 0), (1, 0), (0, 1)):
            c = p.get(x + dx, y + dy)
            if c[3] and c[:3] != INK[:3] and c != P.WHITE:
                p.set(x + dx, y + dy, mix(c, rgba("7fb8f0" if i % 3 else "f0a8c8"), 0.55))
    return p, ax, foot


def still():
    return orchard(P.STILL + [rgba("e8e6ee")], GREY, False)


def grandmother():
    """She was here before the wood was. Everything about her is broad."""
    p = Pix(108, 126)
    ax, foot = 54, 123
    r = BARK
    n = len(r) - 1
    # thick roots, the outer ones first, then the trunk they run up into
    for (side, reach, low, thick) in ((-1, 34, 0, 7), (1, 36, 0, 7), (-1, 23, 1, 8.4), (1, 24, 1, 8.4), (-1, 11, 2, 8.4), (1, 12, 2, 8.4)):
        for i in range(80):
            t = i / 79.0
            x = ax + side * (8 + (reach - 8) * t ** 1.5) + math.sin(t * 7 + reach) * 0.7
            y = foot - 27 + 26 * math.sqrt(t) + low
            w = thick * (1 - t * 0.72) / 2 + 0.6
            for dy in range(int(-w), int(w) + 2):
                for dx in range(int(-w), int(w) + 1):
                    k = 2.8 - (dx * 0.7 + dy * 1.2) / (w + 1) * 1.0 - (0.5 if side > 0 else 0)
                    if y + dy <= foot:
                        p.set(int(x + dx), int(y + dy), r[int(max(0, min(n, round(k))))])
    ys, xs = np.mgrid[0:p.h, 0:p.w].astype(float)
    groove = noise((xs - ax) * 1.4 + 90, ys * 0.17, 2.4, 9)
    fine = noise((xs - ax) * 2.2 + 50, ys * 0.4, 1.8, 4)
    for y in range(54, foot - 5):
        half = 11.5 + max(0, y - 92) * 0.38 + max(0, 66 - y) * 0.42
        for x in range(int(ax - half), int(ax + half) + 1):
            d = (x - ax) / half
            g = groove[y, x]
            k = 2.7 - d * 1.35 - (1.2 if g > 0.66 else -0.5 if g < 0.3 else 0) - (0.5 if fine[y, x] > 0.72 else 0)
            p.set(x, y, r[int(max(0, min(n, round(k))))])
    # between the two big roots it goes in a little way, and it's dark there
    for y in range(foot - 9, foot - 1):
        half = 5.4 - max(0, foot - 6 - y) * 1.5
        for x in range(int(ax - half), int(ax + half) + 1):
            p.set(x, y, r[0] if y > foot - 7 else r[1])
    # her boughs
    for pts, w in ((((ax - 7, 72), (ax - 18, 62), (ax - 27, 52)), 6), (((ax + 7, 71), (ax + 18, 60), (ax + 28, 50)), 6), (((ax - 2, 64), (ax - 7, 54), (ax - 10, 44)), 6), (((ax + 3, 64), (ax + 9, 54), (ax + 13, 44)), 6)):
        limb(p, list(pts), r, w, 3)
    # the hollow where the wood keeps what it was told
    for y in range(88, 98):
        for x in range(ax - 4, ax + 4):
            q = ((x + 0.5 - ax) / 3.4) ** 2 + ((y + 0.5 - 93) / 4.8) ** 2
            if q < 1:
                p.set(x, y, r[0] if q < 0.62 else darker(r[0], 0.0))
            elif q < 1.55:
                p.set(x, y, r[3] if x < ax else r[4] if y > 95 else r[1])
    for (x, y) in ((ax - 9, 106), (ax - 8, 105), (ax - 10, 108), (ax + 6, 114), (ax + 7, 113), (ax - 22, 119), (ax - 21, 118), (ax + 20, 119), (ax - 12, 84), (ax - 11, 85),
                   (ax - 15, 114), (ax + 12, 104)):
        for (dx, dy) in ((0, 0), (1, 0), (0, 1), (-1, 0)):
            if p.get(x + dx, y + dy)[3]:
                p.set(x + dx, y + dy, P.MOSS[3 if dy == 0 and dx < 1 else 2])
    under(p, 54, 86, 0.6)
    crown(p, [(ax, 38, 46, 28), (ax - 34, 48, 17, 12.5), (ax + 34, 46, 17, 12.5), (ax - 22, 36, 18, 13), (ax + 23, 34, 18, 13), (ax + 9, 16, 21, 12.5), (ax - 13, 20, 21, 14),
              (ax + 25, 24, 14, 10), (ax - 30, 27, 13, 9.5), (ax - 20, 54, 16, 9.5), (ax + 21, 54, 17, 9.5), (ax + 2, 36, 17, 11), (ax, 53, 16, 9.5)], OAK, 9, 4.8, lift=0.03, leaves=0.07)
    for i in range(18):
        a, q = hash2(i, 31, 1) * math.tau, math.sqrt(hash2(i, 31, 2))
        x, y = int(ax + math.cos(a) * 42 * q), int(38 + math.sin(a) * 26 * q)
        if p.get(x, y)[3]:
            p.set(x, y, P.LANTERN[4])
            p.set(x, y + 1, P.LANTERN[2])
    p.outline(INK)
    return p, ax, foot


def mangrove(shape=0):
    """It stands on its toes, because of the water."""
    p = Pix(38, 46)
    ax, top = 19, 24
    for (x0, x1, w) in ((-1, -14, 1.6), (1, 14, 1.6), (-1, -9, 2), (1, 10, 2), (0, -4, 2.2), (0, 5, 2.2)):
        limb(p, [(ax + x0, top + 3), (ax + x1 * 0.8, top + 9), (ax + x1, 44)], OLD_BARK, w + 0.8, 1.2)
    bole(p, ax, 16, 31, 5, OLD_BARK, flare=0.6, roots=0, seed=12)
    limb(p, [(ax - 1, 24), (ax - 7, 19)], OLD_BARK, 2, 1.2)
    limb(p, [(ax + 1, 23), (ax + 7, 18)], OLD_BARK, 2, 1.2)
    under(p, 16, 27)
    crown(p, [(ax, 12, 13, 7.6), (ax - 9, 15, 7, 5.2), (ax + 9, 14, 7, 5.2), (ax - 4, 8, 8.4, 5.4), (ax + 5, 9.5, 6.8, 4.8), (ax, 17, 6.4, 3.8)], MOSSY, 77 + shape, 3.4)
    # wet up to here
    for y in range(41, 45):
        for x in range(p.w):
            c = p.get(x, y)
            if c[3]:
                p.p[x, y] = mix(c, rgba("16303a"), 0.42)
    p.outline(INK)
    return p, ax, 44


def bush(kind, shape=0):
    p = Pix(24, 20)
    r = {"bush": OAK, "bush_berry": YOUNG, "bush_thorn": ramp("1a201f", "293328", "3d4832", "586242", "78805a", "a0a67c")}[kind]
    clumps = {0: [(12, 12, 9, 5.8), (6.5, 13.5, 5, 4), (17.5, 13.5, 5, 4), (10, 8, 6, 4.4), (14.5, 9.5, 4.8, 3.6)],
              1: [(12, 13, 9, 5), (7, 11, 5.6, 4.8), (17, 14, 5, 3.6), (14, 8.5, 5.6, 4.6), (11, 14.5, 5, 3.2)]}[shape]
    crown(p, clumps, r, 71 + shape, 3.2, leaves=0.08)
    if kind == "bush_berry":
        for (x, y) in (((5, 11), (10, 6), (15, 8), (8, 14), (13, 13), (18, 14)) if shape == 0 else ((6, 9), (13, 6), (17, 10), (9, 14), (14, 14), (4, 13))):
            p.set(x, y, P.RED[5])
            p.set(x + 1, y, P.RED[3])
            p.set(x, y + 1, P.RED[3])
            p.set(x + 1, y + 1, P.RED[1])
    if kind == "bush_thorn":
        for i in range(9):
            a = -0.2 + i * math.pi * 1.1 / 4 + shape * 0.2
            x, y = 12 + math.cos(a) * 9, 11 + math.sin(a) * 6
            if y < 16:
                p.line(x, y, 12 + math.cos(a) * 11.4, 11 + math.sin(a) * 8.6, GREY[4] if math.sin(a) < 0 else GREY[2])
    p.outline(INK)
    return p, 12, 19


def night():
    p, ax, foot = oak(0, NIGHT, DARK_BARK)
    gold = ramp("8c5a2c", "d8a040", "ffd766")
    for i, (x, y) in enumerate(((-12, 18), (-6, 10), (2, 6), (8, 12), (13, 21), (-2, 17), (5, 21), (-9, 26), (2, 27), (11, 27))):
        if i % 3 == 2:
            p.set(ax + x, y, rgba("ffe9a8"))
        else:
            blossom(p, ax + x, y, gold, rgba("fff6d2"))
    return p, ax, foot


def ink(shape=0):
    """Drawn once, in a hurry, and still wet."""
    p = Pix(42, 52)
    ax, foot = 21, 50
    bole(p, ax, 26, foot, 5, INK_BARK, seed=66, bend=0.5)
    limb(p, [(ax - 1, 35), (ax - 6, 30), (ax - 9, 26)], INK_BARK, 2.6, 1.6)
    limb(p, [(ax + 1, 34), (ax + 5, 29), (ax + 8, 25)], INK_BARK, 2.6, 1.6)
    c = crown(p, [(ax, 18, 13, 10), (ax + 9, 20, 7.4, 6.6), (ax - 9, 21, 7.6, 6.2), (ax + 3, 10, 8.4, 6.2), (ax - 5, 13, 8.6, 6.8), (ax + 2, 24, 7.4, 4.6)], WET_INK, 67, 3.8, leaves=0.12)
    beards(p, c, WET_INK, 0.2, 10, 5, 2)
    for i in range(9):
        a, q = hash2(i, 44, 1) * math.tau, math.sqrt(hash2(i, 44, 2))
        p.set(int(ax + math.cos(a) * 12 * q), int(17 + math.sin(a) * 9 * q), rgba("f2e8cc"))
    # a splash where the drops land
    for (x, y, w) in ((7, 49, 3), (30, 50, 4), (12, 50, 1), (36, 48, 2)):
        p.hline(x, x + w - 1, y, WET_INK[1])
        p.set(x, y, WET_INK[3])
    return finished(p, ax, foot)


def memory():
    """As tall as somebody standing at a gate, waiting for you to come home."""
    p = Pix(44, 56)
    ax, foot = 22, 53
    bole(p, ax, 28, foot, 5, PALE, seed=71, bend=-0.5)
    limb(p, [(ax - 1, 38), (ax - 5, 33), (ax - 10, 29)], PALE, 2.6, 1.6)
    limb(p, [(ax + 1, 37), (ax + 5, 32), (ax + 9, 28)], PALE, 2.6, 1.6)
    under(p, 28, 40, 0.4)
    crown(p, [(ax, 20, 14, 11.4), (ax + 10, 23, 7.8, 6.6), (ax - 10, 24, 7.8, 6.4), (ax + 4, 11, 9, 7), (ax - 5, 14, 9, 7.4), (ax + 3, 26, 7.6, 5), (ax - 4, 27, 5.6, 4)], REMEMBERED, 73, 3.7)
    # leaves that aren't quite leaves: small lit windows
    for (x, y) in ((-10, 15), (4, 10), (10, 22), (-13, 25), (-1, 21), (6, 27), (-6, 29), (0, 5), (13, 28)):
        p.set(ax + x, y, P.LANTERN[5])
        p.set(ax + x + 1, y, P.LANTERN[4])
        p.set(ax + x, y + 1, P.LANTERN[3])
        p.set(ax + x + 1, y + 1, P.LANTERN[2])
    return finished(p, ax, foot)


def worried():
    """All twigs and eyes. It bites its nails."""
    p = Pix(46, 54)
    ax, foot = 23, 52
    r = ramp("18171f", "2b2a34", "434250", "605f6e", "84838f")
    bole(p, ax, 24, foot, 6, r, flare=2.8, bend=0.8, roots=4, seed=81)
    tips = []

    def twig(x, y, a, long, w, deep):
        x1, y1 = x + math.cos(a) * long, y + math.sin(a) * long
        limb(p, [(x, y), ((x + x1) / 2 + math.sin(a) * 1.2, (y + y1) / 2), (x1, y1)], r, w, max(1, w * 0.55))
        if deep:
            for turn in (-0.62, 0.5):
                twig(x1, y1, a + turn + (hash2(int(x1), int(y1), 5) - 0.5) * 0.5, long * 0.68, max(1, w * 0.55), deep - 1)
        else:
            tips.append((x1, y1))
    for (a, long, w) in ((-2.75, 9, 2.6), (-2.2, 10, 3), (-1.6, 10, 3), (-1.0, 10, 3), (-0.42, 9, 2.6)):
        twig(ax, 28, a, long, w, 2)
    # its fingers curl in at the ends
    for (x, y) in tips:
        p.set(int(round(x)), int(round(y)) + 1, r[3])
    big = ("..kkkk..", ".kwwwwk.", "kwwwvvwk", "kwwwvkwk", "kwwwvvwk", ".kswwwk.", "..kkkk..")
    small = (".kkkk.", "kwwwwk", "kwwkwk", "kwwkwk", ".kswk.", "..kk..")
    tiny = (".kkk.", "kwwwk", "kwkwk", ".kkk.")
    look = {"k": r[0], "w": P.WHITE, "s": rgba("b9b6cc"), "v": rgba("8a5fb8")}
    # all of them look the same way, and it's not at you
    for (x, y, eye) in ((ax - 4, 28, big), (ax - 5, 37, small), (ax, 43, tiny), (ax - 14, 14, small), (ax + 8, 11, small), (ax - 3, 7, tiny), (ax + 13, 21, tiny)):
        p.grid(eye, look, x, y)
    return finished(p, ax, foot)


def owl(frame):
    """A hollow, and somebody in it, watching."""
    p = Pix(46, 58)
    ax, foot = 23, 56
    bole(p, ax, 32, foot, 7, ramp("120e12", "211a1a", "342a24", "4a3c30", "66543f"), flare=2.8, roots=4, seed=91)
    under(p, 32, 42)
    crown(p, [(ax, 21, 15, 13), (ax - 11, 26, 8, 6.6), (ax + 11, 25, 8, 6.6), (ax + 4, 10, 10, 7), (ax - 6, 13, 9.4, 7.4), (ax + 9, 16, 7.4, 6), (ax + 4, 31, 8, 4.6), (ax - 5, 31, 7, 4.2)], OWLISH, 93, 3.9)
    hole = ramp("04080a", "0a1512", "142621")
    for y in range(p.h):
        for x in range(p.w):
            d = ((x + 0.5 - ax - 0.5) / 9.2) ** 2 + ((y + 0.5 - 21.5) / 6.4) ** 2
            if d < 1:
                p.set(x, y, hole[0] if d < 0.72 else hole[1] if y < 22 else hole[2])
    gold = ramp("8c5a2c", "d8a040", "ffd766", "fff2bc")
    for ex in (ax - 4, ax + 5):
        if frame == 0:
            for y in range(17, 27):
                for x in range(ex - 4, ex + 5):
                    d = math.hypot(x - ex, y - 21)
                    if d < 3.3:
                        p.set(x, y, gold[1] if d > 2.5 else gold[2] if x + y > ex + 20 else gold[3])
            p.rect(ex, 20, 2, 3, INK)
            p.set(ex, 20, P.WHITE)
        else:
            p.hline(ex - 2, ex + 2, 22, gold[1])
            p.set(ex - 3, 21, gold[0])
            p.set(ex + 3, 21, gold[0])
    for (x, y, c) in ((ax, 23, 2), (ax + 1, 23, 1), (ax, 24, 1), (ax + 1, 24, 0)):
        p.set(x, y, P.LANTERN[c])
    # two tufts, where somebody keeps their ears
    for (x, y) in ((ax - 7, 16), (ax - 6, 17), (ax + 8, 16), (ax + 7, 17)):
        p.set(x, y, OWLISH[4])
    return finished(p, ax, foot)


def shapes():
    """Every tree by the name of the thing on the map. Shapes after the first are for where many stand together."""
    out = {"tree_oak": oak(0), "tree_oak~1": oak(1), "tree_oak~2": oak(2), "tree_big": big(0), "tree_big~1": big(1), "tree_fruit": orchard(), "tree_still": still(),
           "tree_birch": birch(0), "tree_birch~1": birch(1), "tree_mossy": mossy(0), "tree_mossy~1": mossy(1), "tree_willow": willow(0), "tree_willow~1": willow(1),
           "tree_dead": dead(0), "tree_dead~1": dead(1), "tree_pine": fir(0), "tree_pine~1": fir(1), "tree_snow": fir(0, True), "tree_snow~1": fir(1, True),
           "tree_crystal": crystal(0), "tree_crystal~1": crystal(1), "tree_star": star(0), "tree_star~1": star(1), "tree_star~2": star(2),
           "tree_mirror": mirror(0), "tree_mirror~1": mirror(1), "tree_grandmother": grandmother(), "mangrove": mangrove(0), "mangrove~1": mangrove(1),
           "night_tree": night(), "ink_tree": ink(), "tree_memory": memory(), "worry_tree": worried()}
    for k in ("bush", "bush_berry", "bush_thorn"):
        out[k] = bush(k)
        out[k + "~1"] = bush(k, 1)
    return out
