"""The title screen: islands asleep over a sea of cloud, with the last light of a sunset that never ends behind them."""
import math

from px import Pix, rgba, mix, hash2, smooth_noise
import palette as P
from houses import ramp, tone

GRASS = ramp("120f28", "1b1a3a", "26304e", "35495e", "4d6a6c")
ROCK = ramp("0f0b22", "1a1334", "281d48", "3a2a5c", "54406e")
WALL = ramp("1c1638", "2c2450", "43386a", "5e5284")
ROOF = ramp("140f2c", "221a44", "352a60", "4c3f7c")
EMBER = rgba("e08a5c")
WARM = P.LANTERN[4]


class Isle:
    """A floating island in the dark: cool on top, warm along its underside where the sunset reaches it."""

    def __init__(self, w, up, deep, seed, bumps=2.0):
        self.w, self.up, self.seed = w, up, seed
        self.p = Pix(w, up + deep + 6)
        self.top = []
        for x in range(w):
            t = (x + 0.5) / w
            side = math.sin(t * math.pi)
            hill = (smooth_noise(x, 1, w / 4.0, seed) - 0.5) * 2 * bumps * side
            y0 = up + int(round((1 - side ** 0.6) * 5 - hill))
            self.top.append(y0)
            # a few big teeth of rock hang down, longest near the middle
            tooth = smooth_noise(x, 0, w / 7.0, seed + 2)
            long = side ** 1.15 * deep * (0.42 + 0.58 * tooth) + 2.5 * smooth_noise(x, 5, 2.2, seed)
            bottom = int(y0 + 4 + long)
            for y in range(y0, bottom + 1):
                d = y - y0
                if d < 4 + smooth_noise(x, 9, 3, seed) * 2:
                    c = tone(GRASS, 3.4 - d * 0.75 - t * 0.7 + (hash2(x, y, seed) - 0.5) * 0.7)
                else:
                    left = smooth_noise(x + y * 0.35, y * 0.3, 4.5, seed + 3)
                    k = 2.3 - (d / max(1.0, long)) * 1.1 + (left - 0.5) * 2.6 - (t - 0.5) * 0.8
                    c = tone(ROCK, k)
                    gone = bottom - y
                    if gone < 4:
                        c = mix(c, EMBER, (0.5 - gone * 0.12) * (0.4 + 0.6 * tooth))
                self.p.set(x, y, c)

    def ground(self, x):
        return self.top[max(0, min(self.w - 1, int(x)))]

    def glow(self, x, y, r=5, much=0.5):
        for yy in range(int(y - r), int(y + r) + 1):
            for xx in range(int(x - r), int(x + r) + 1):
                d = math.hypot(xx - x, yy - y) / r
                c = self.p.get(xx, yy)
                if d < 1 and c[3] == 255 and c[:3] != WARM[:3]:
                    self.p.set(xx, yy, mix(c, P.LANTERN[2], (1 - d) ** 1.6 * much))

    def house(self, x, w=9, h=6, roof=6, lights=((2, 2), (6, 2)), door=4):
        y = self.ground(x + w // 2) + 1
        for yy in range(h):
            for xx in range(w):
                self.p.set(x + xx, y - yy, tone(WALL, 2.4 - xx / w * 1.6 - (0.6 if yy == h - 1 else 0)))
        for k in range(roof):
            inset = int(k * (w / 2 + 1) / roof)
            for xx in range(-1 + inset, w + 1 - inset):
                self.p.set(x + xx, y - h - k, tone(ROOF, 2.8 - (xx + 1) / (w + 2) * 1.5 - (0.6 if (y - h - k) % 2 else 0)))
        for (xx, yy) in lights:
            self.p.set(x + xx, y - yy - 1, WARM)
            self.p.set(x + xx, y - yy, P.LANTERN[3])
        if door is not None:
            self.p.set(x + door, y, ROOF[0])
            self.p.set(x + door, y - 1, ROOF[0])
        for (xx, yy) in lights:
            self.glow(x + xx, y - yy, 5, 0.45)
        return x + w // 2, y - h - roof

    def tree(self, x, r=4, trunk=4, firs=False):
        y = self.ground(x) + 1
        if firs:
            for k in range(r * 3):
                half = (r * 3 - k) * 0.33 - (0.8 if k % 3 == 2 else 0)
                for xx in range(-int(half), int(half) + 1):
                    self.p.set(x + xx, y - 2 - k, tone(GRASS, 2.5 - xx * 0.3 - (0.7 if k % 3 == 0 else 0)))
            self.p.vline(x, y - 2, y, ROCK[1])
            return
        self.p.vline(x, y - trunk, y, ROCK[1])
        for yy in range(-r, r + 1):
            for xx in range(-r, r + 1):
                d = xx * xx / (r + 0.4) ** 2 + yy * yy / (r * 0.86 + 0.3) ** 2
                if d <= 1:
                    k = 2.5 - xx / r * 0.8 - yy / r * 1.0 + (hash2(x + xx, yy, self.seed) - 0.5) * 0.9
                    self.p.set(x + xx, y - trunk - r + 1 + yy, tone(GRASS, k))

    def lamp(self, x, tall=6):
        y = self.ground(x)
        self.p.vline(x, y - tall, y, ROOF[0])
        self.p.set(x, y - tall - 1, WARM)
        self.p.set(x, y - tall, P.LANTERN[3])
        self.glow(x, y - tall, 5, 0.4)

    def string(self, x0, y0, x1, y1, sag=4, every=5):
        """Lanterns on a line between two roofs."""
        n = int(abs(x1 - x0))
        for i in range(n + 1):
            t = i / max(1, n)
            y = y0 + (y1 - y0) * t + math.sin(t * math.pi) * sag
            x = int(x0 + (x1 - x0) * t)
            self.p.set(x, int(y), ROOF[2])
            if i % every == every // 2:
                self.p.set(x, int(y) + 1, WARM)
                self.p.set(x, int(y) + 2, P.LANTERN[2])

    def fall(self, x, y0, tall):
        """Water off the edge, thinning into mist."""
        for y in range(y0, min(self.p.h, y0 + tall)):
            t = (y - y0) / tall
            for xx in range(2):
                if hash2(x + xx, y, 5) > t * 0.9:
                    self.p.set(x + xx, y, mix(rgba("8fa4d8"), rgba("3a2a5c"), t)[:3] + (int(230 * (1 - t)) + 25,))


def town():
    """Hearthstead: a street of lit windows and a bell tower."""
    i = Isle(132, 34, 52, 4, 1.5)
    i.tree(13, 4)
    i.tree(21, 3, 3)
    i.house(27, 11, 7, 7, ((2, 3), (8, 3)), 5)
    b = i.house(41, 9, 10, 6, ((2, 3), (6, 3), (2, 7), (6, 7)), 4)
    # the tower, with the bell showing against the sky
    y = i.ground(57) + 1
    for yy in range(22):
        for xx in range(6):
            i.p.set(54 + xx, y - yy, tone(WALL, 2.7 - xx * 0.35 - (0.5 if yy % 4 == 0 else 0)))
    for yy in range(16, 20):
        for xx in range(1, 5):
            i.p.set(54 + xx, y - yy, ROOF[0])
    i.p.set(56, y - 17, P.GOLD[3])
    i.p.set(57, y - 17, P.GOLD[2])
    i.p.set(56, y - 18, P.GOLD[3])
    for k in range(7):
        for xx in range(-1 + k // 2, 7 - k // 2):
            i.p.set(54 + xx, y - 22 - k, tone(ROOF, 2.8 - xx * 0.25))
    i.p.set(57, y - 6, WARM)
    i.p.set(57, y - 5, P.LANTERN[3])
    c = i.house(64, 13, 8, 8, ((2, 3), (6, 3), (10, 3)), None)
    i.house(80, 9, 6, 6, ((2, 2), (6, 2)), 4)
    i.tree(94, 5, 5)
    i.lamp(102)
    i.tree(110, 3, 3)
    i.lamp(118, 5)
    i.string(b[0], b[1] + 6, 56, i.ground(57) - 14, 3, 4)
    i.string(60, i.ground(57) - 14, c[0], c[1] + 5, 3, 4)
    i.fall(8, i.top[8] + 4, 34)
    return i.p


def mill():
    """Haybarrow: a windmill, a barn and stacks of straw."""
    i = Isle(88, 34, 38, 9, 2.2)
    x, y = 30, i.ground(30) + 1
    for yy in range(18):
        half = 5 - yy * 0.13
        for xx in range(-int(half), int(half) + 1):
            i.p.set(x + xx, y - yy, tone(WALL, 2.4 - xx * 0.28 - (0.5 if yy % 5 == 0 else 0)))
    for k in range(5):
        for xx in range(-4 + k, 5 - k):
            i.p.set(x + xx, y - 18 - k, tone(ROOF, 2.7 - xx * 0.25))
    i.p.set(x, y - 6, WARM)
    i.p.set(x, y - 5, P.LANTERN[3])
    i.glow(x, y - 5, 5, 0.45)
    hub = (x, y - 17)
    for (dx, dy) in ((0.82, -0.57), (0.57, 0.82), (-0.82, 0.57), (-0.57, -0.82)):
        for k in range(1, 14):
            px, py = hub[0] + dx * k, hub[1] + dy * k
            i.p.set(int(round(px)), int(round(py)), GRASS[4])
            if k > 3:
                for off in (1, 2):
                    if (k + off) % 3:
                        i.p.set(int(round(px - dy * off)), int(round(py + dx * off)), GRASS[3])
    i.p.set(hub[0], hub[1], P.GOLD[2])
    i.house(46, 15, 7, 8, ((3, 3), (11, 3)), 7)
    for (sx, r) in ((67, 3), (73, 4)):
        yy0 = i.ground(sx) + 1
        for yy in range(r + 1):
            for xx in range(-r, r + 1):
                if xx * xx + yy * yy <= r * r + 1:
                    i.p.set(sx + xx, yy0 - yy, tone(ramp("2c2448", "4a3a5c", "6c5668", "8c7472"), 2.4 - xx * 0.3))
    i.tree(14, 4)
    i.lamp(82, 5)
    return i.p


def oak():
    """The Whisperwood: one great tree with lanterns hung in it."""
    i = Isle(74, 42, 34, 15, 1.6)
    y = i.ground(36) + 1
    for yy in range(16):
        half = 2.4 + (max(0, 4 - yy) * 0.9) + (max(0, yy - 11) * 0.5)
        for xx in range(-int(half), int(half) + 1):
            i.p.set(36 + xx, y - yy, tone(ROCK, 2.6 - xx * 0.4))
    for (cx, cy, r) in ((36, -26, 11), (25, -20, 8), (47, -21, 9), (36, -17, 9), (30, -28, 7), (43, -29, 7)):
        for yy in range(-r, r + 1):
            for xx in range(-r - 2, r + 3):
                d = xx * xx / (r + 1.6) ** 2 + yy * yy / (r * 0.82) ** 2
                if d <= 1:
                    k = 2.7 - xx / r * 0.8 - yy / r * 1.1 + (hash2((cx + xx) // 2, (cy + yy) // 2, 3) - 0.5) * 1.3
                    i.p.set(cx + xx, y + cy + yy, tone(GRASS, k))
    for (lx, ly) in ((24, -14), (31, -10), (42, -11), (50, -15), (37, -20), (29, -23), (45, -25)):
        i.p.vline(lx, y + ly - 2, y + ly - 1, ROOF[1])
        i.p.set(lx, y + ly, WARM)
        i.p.set(lx, y + ly + 1, P.LANTERN[2])
        i.glow(lx, y + ly, 5, 0.5)
    i.tree(10, 3, 3)
    i.tree(62, 4, 3, firs=True)
    i.tree(68, 3, 3, firs=True)
    return i.p


def light():
    """A lighthouse on a rock of its own."""
    i = Isle(48, 38, 26, 21, 1.0)
    x, y = 22, i.ground(22) + 1
    for yy in range(24):
        half = 3.6 - yy * 0.07
        for xx in range(-int(half), int(half) + 1):
            stripe = (yy // 5) % 2
            i.p.set(x + xx, y - yy, tone(WALL if stripe else ramp("2a1636", "4a2446", "6e3854", "8c5060"), 2.5 - xx * 0.42))
    for xx in range(-4, 5):
        i.p.set(x + xx, y - 24, ROOF[2])
    for yy in range(25, 29):
        for xx in range(-2, 3):
            i.p.set(x + xx, y - yy, P.LANTERN[5] if abs(xx) < 2 else P.LANTERN[3])
    for k in range(3):
        for xx in range(-3 + k, 4 - k):
            i.p.set(x + xx, y - 29 - k, ROOF[2])
    i.glow(x, y - 27, 9, 0.5)
    i.house(31, 8, 5, 5, ((2, 2), (5, 2)), None)
    i.tree(9, 3, 3)
    return i.p


def firs():
    """A little one with nobody on it but firs and somebody's lamp."""
    i = Isle(36, 20, 20, 27, 1.0)
    i.tree(8, 3, firs=True)
    i.tree(15, 4, firs=True)
    i.tree(27, 3, firs=True)
    i.lamp(21, 5)
    return i.p


CLOUD = ramp("0d0a1e", "161130", "221a44", "33265a", "4a3670", "6e4e84", "a06a88")


BAYER = ((0, 8, 2, 10), (12, 4, 14, 6), (3, 11, 1, 9), (15, 7, 13, 5))


def bank(w, h, seed, rows):
    """A strip of the sea of cloud. It runs on without a seam, so it can go by for ever.

    rows, from the far one to the near one: (how far down it lies, smallest head, biggest head, brightness, relief)
    """
    p = Pix(w, h)
    heads = []
    for r, (down, small, big, light, relief) in enumerate(rows):
        x, i = 0.0, 0
        while x < w:
            size = small + (big - small) * hash2(i, r, seed) ** 1.6
            swell = math.sin((x / w * 2 + r * 0.37) * math.tau) * 2.2 + math.sin((x / w * 5 + r * 0.6) * math.tau) * 1.4
            heads.append((x, down + size * 0.8 + swell + hash2(i, r, seed + 1) * 3, size, light, r, relief))
            # a smaller one half behind its shoulder
            if hash2(i, r, seed + 2) > 0.35:
                q = size * (0.45 + 0.2 * hash2(i, r, seed + 3))
                heads.append((x + size * (0.7 if i % 2 else -0.7), down + size * 0.55 + swell + 1, q, light + 0.15, r - 0.5, relief))
            x += size * (0.9 + 0.5 * hash2(i, r, seed + 4))
            i += 1
    heads.sort(key=lambda q: q[4])
    deepest = max(q[1] for q in heads)
    for x in range(w):
        for y in range(h):
            k = None
            for (hx, hy, size, light, r, relief) in heads:
                dx = ((x + 0.5 - hx + w / 2) % w - w / 2) / (size * 1.25)
                if abs(dx) >= 1:
                    continue
                dy = (y + 0.5 - hy) / size
                if dy < -math.sqrt(1 - dx * dx):
                    continue
                edge = dy + math.sqrt(1 - dx * dx)      # how far under its own upper edge, in heads
                k = light - max(0.0, y - hy) / h * 2.4
                # only the round top stands out; further down one head melts into the next
                top = max(0.0, 1 - max(0.0, dy + 0.15) * 2.2) * relief
                k += (max(0.0, 1 - edge * size / 1.6) * 0.9 + max(0.0, 1 - edge * 1.15) * 1.25 - dx * 0.4 * max(0.0, 1 - edge * 0.7)) * top
            if k is None:
                if y > deepest:
                    k = rows[-1][3] - 1.2
                else:
                    continue
            k += (smooth_noise(x % w, y * 2.6, 16, seed) - 0.5) * 0.5
            # in halves of a step, the change between them dithered
            k = math.floor(k * 2 + (BAYER[y & 3][x & 3] + 0.5) / 16) / 2
            p.set(x, y, tone(CLOUD, k))
    return p


def lantern(big):
    """A paper lantern on its way up."""
    p = Pix(9, 13) if big else Pix(6, 9)
    if big:
        for y in range(1, 10):
            half = 3 if 2 < y < 8 else 2
            for x in range(4 - half, 5 + half):
                k = 4.4 - abs(x - 4) * 0.8 - abs(y - 7) * 0.35
                p.set(x, y, P.LANTERN[max(1, min(5, int(round(k))))])
        p.hline(3, 5, 0, P.EMBER[1])
        p.hline(3, 5, 10, P.EMBER[1])
        p.set(4, 11, P.LANTERN[4])
        p.set(4, 12, P.LANTERN[2])
        return p, 4, 6
    p.rect(1, 1, 4, 6, P.LANTERN[2])
    p.rect(2, 2, 2, 4, P.LANTERN[4])
    p.rect(2, 4, 2, 2, P.LANTERN[5])
    p.hline(2, 3, 0, P.EMBER[1])
    p.hline(1, 4, 7, P.EMBER[1])
    p.set(2, 8, P.LANTERN[3])
    return p, 3, 4


def build(sprites):
    for i, fn in enumerate((town, mill, oak, light, firs)):
        p = fn()
        sprites["title.isle%d" % i] = (p.img, 0, 0)
    sprites["title.bank0"] = (bank(256, 48, 3, ((3, 3, 9, 3.9, 1.0), (10, 4, 13, 3.1, 0.9), (21, 6, 17, 2.4, 0.7))).img, 0, 0)
    sprites["title.bank1"] = (bank(320, 46, 8, ((3, 5, 15, 2.3, 0.6), (15, 9, 24, 1.5, 0.35))).img, 0, 0)
    for big in (False, True):
        p, ox, oy = lantern(big)
        sprites["title.lantern_big" if big else "title.lantern"] = (p.img, ox, oy)
