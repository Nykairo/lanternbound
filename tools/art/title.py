"""The title screen: islands asleep over a sea of cloud, with the last light of a sunset that never ends behind them,
and the name of the game cut out of lamplight."""
import math

from px import Pix, rgba, mix, hash2, smooth_noise
import aloft
import palette as P
from aloft import step
from houses import ramp

INK = P.INK
GRASS = ramp("120f28", "1b1d3c", "26344e", "355260", "4f7270")
ROCK = ramp("0f0b22", "1c1536", "2c2150", "413064", "5c4678")
WALL = ramp("1c1638", "2f2752", "493d70", "675a8c", "8a7ca8")
BEAM = ramp("120e26", "231a3c")
ROOF = ramp("140f2c", "231b48", "382c66", "524486", "7262a4")
RED = ramp("1e1030", "38183e", "5a2848", "7e3c54", "a05a62")
EMBER = rgba("e08a5c")
WARM = P.LANTERN[4]


class Isle:
    """A floating island in the dark: cool on top, warm along its underside where the sunset reaches it."""

    def __init__(self, w, up, deep, seed, bumps=2.0, rib=9.0, lobes=3.0):
        self.w, self.up, self.seed = w, up, seed
        self.p = Pix(w, up + deep + 8)
        self.top = []
        for x in range(w):
            side = math.sin((x + 0.5) / w * math.pi)
            hill = (smooth_noise(x, 1, w / 4.0, seed) - 0.5) * 2 * bumps * side
            self.top.append(up + int(round((1 - side ** 0.6) * 5 - hill)))
        aloft.ribs(self.p, 1, w - 2, lambda x: self.ground(x) + 2, deep, ROCK, seed + 2, rib, EMBER, 0.6, lobes)
        # what has come off and never fell
        for n in range(max(1, w // 40)):
            x = int(w * (0.22 + 0.56 * hash2(n, 9, seed)))
            foot = max(y for y in range(self.p.h) if self.p.get(x, y)[3])
            for (dx, dy, k) in ((0, 0, 3.4), (1, 0, 2.6), (0, 1, 2.2), (1, 1, 1.2)):
                if foot + 4 + dy < self.p.h:
                    self.p.set(x + dx, foot + 3 + dy + n, step(ROCK, k))
        for x in range(w):
            y = self.top[x]
            t = (x + 0.5) / w
            self.p.set(x, y, step(GRASS, 4.0 - t * 0.9))
            for d in range(1, 3):
                self.p.set(x, y + d, step(GRASS, 3.0 - d * 0.6 - t * 0.8 + (0.6 if hash2(x // 2, d, seed) > 0.7 else 0)))
        aloft.drape(self.p, 0, w - 1, lambda x: self.ground(x) + 3, GRASS, seed + 6, 4.6, ROCK[0])

    def ground(self, x):
        return self.top[max(0, min(self.w - 1, int(x)))]

    def glow(self, x, y, r=5, much=0.5):
        for yy in range(int(y - r), int(y + r) + 1):
            for xx in range(int(x - r), int(x + r) + 1):
                d = math.hypot(xx - x, yy - y) / r
                c = self.p.get(xx, yy)
                if d < 1 and c[3] == 255 and c[:3] != WARM[:3] and c[:3] != P.LANTERN[3][:3]:
                    # in two steps, like the light under a lamp in the streets
                    self.p.set(xx, yy, mix(c, P.LANTERN[2], much if d < 0.55 else much * 0.45))

    def pane(self, x, y, w=2, h=2):
        """A lit window, brighter at its foot."""
        for yy in range(h):
            for xx in range(w):
                self.p.set(x + xx, y + yy, WARM if yy == h - 1 else P.LANTERN[3])

    def house(self, x, w=13, wall=6, roof=7, panes=((2, 2), (9, 2)), door=6, roofs=ROOF, stack=None):
        """A cottage with its long side to us: courses of tiles with a lit ridge, eaves with a shadow, posts in the wall."""
        y = self.ground(x + w // 2)
        for yy in range(wall):
            for xx in range(w):
                k = 3.0 - xx / w * 1.5 - (1.0 if yy == wall - 1 else 0)
                self.p.set(x + xx, y - yy, step(WALL, k))
        for xx in (0, w // 2 if w > 14 else 0, w - 1):
            self.p.vline(x + xx, y - wall + 1, y, BEAM[1])
        self.p.hline(x, x + w - 1, y - wall + 1, BEAM[0])
        self.p.hline(x - 1, x + w, y + 1, step(GRASS, 1.0))
        for k in range(roof):
            inset = int(round((k / max(1.0, roof - 1.0)) ** 1.1 * w * 0.2))
            for xx in range(-1 + inset, w + 1 - inset):
                t = (xx + 1) / (w + 2.0)
                v = 3.0 - t * 1.4
                if k == roof - 1:
                    v += 1
                elif k == 0:
                    v -= 1
                elif (xx + (k % 2) * 2) % 4 == 0 and k % 2:
                    v -= 0.5
                elif k % 2 == 0:
                    v -= 0.5
                self.p.set(x + xx, y - wall - k, step(roofs, v))
        if stack is not None:
            for yy in range(4):
                self.p.set(x + stack, y - wall - roof - yy + 1, step(WALL, 2.0))
                self.p.set(x + stack + 1, y - wall - roof - yy + 1, step(WALL, 1.0))
            self.p.hline(x + stack, x + stack + 1, y - wall - roof - 3, step(WALL, 3.0))
            for (i, (dx, dy)) in enumerate(((0, -5), (1, -7), (0, -9), (-1, -11))):
                self.p.set(x + stack + dx, y - wall - roof + dy, rgba("8a7ca8", 150 - i * 30))
        if door is not None:
            self.p.rect(x + door, y - 3, 2, 4, BEAM[0])
            self.p.set(x + door + 1, y - 1, P.LANTERN[2])
        for (xx, yy) in panes:
            self.pane(x + xx, y - yy - 1)
        for (xx, yy) in panes:
            self.glow(x + xx + 1, y - yy, 4.6, 0.36)
        return x + w // 2, y - wall - roof

    def tree(self, x, r=4, trunk=4, firs=False):
        """A round crown in three steps of light, or a fir in skirts."""
        y = self.ground(x)
        if firs:
            tall = r * 3 + 1
            for k in range(tall):
                skirt = k % 3
                half = (tall - k) * 0.36 + (0.9 if skirt == 0 else 0.3 if skirt == 1 else -0.2)
                for xx in range(-int(half), int(half) + 1):
                    v = 2.9 - (xx + half) / max(1.0, half) * 0.9 - (0.9 if skirt == 0 else 0)
                    self.p.set(x + xx, y - 1 - k, step(GRASS, v))
            self.p.vline(x, y - 1, y, ROCK[1])
            return
        self.p.vline(x, y - trunk, y, ROCK[2])
        self.p.set(x + 1, y, ROCK[1])
        heads = [(0, 0, r), (-r * 0.6, r * 0.3, r * 0.6), (r * 0.6, r * 0.35, r * 0.55), (r * 0.1, -r * 0.45, r * 0.62)]
        cy = y - trunk - r + 1
        for yy in range(-r - 2, r + 2):
            for xx in range(-r - 2, r + 3):
                best = None
                for (hx, hy, hr) in heads:
                    u, v = (xx - hx) / (hr + 0.35), (yy - hy) / (hr * 0.9 + 0.35)
                    if u * u + v * v <= 1:
                        best = max(best or -9, 2.6 - u * 0.7 - v * 1.1)
                if best is not None:
                    self.p.set(x + xx, cy + yy, step(GRASS, best, 1))

    def lamp(self, x, tall=6):
        y = self.ground(x)
        self.p.vline(x, y - tall, y, ROOF[0])
        self.p.hline(x - 1, x + 1, y - tall - 3, ROOF[1])
        for (dx, dy, c) in ((0, -1, P.LANTERN[5]), (0, -2, WARM), (-1, -1, P.LANTERN[2]), (1, -1, P.LANTERN[2])):
            self.p.set(x + dx, y - tall + dy, c)
        self.glow(x, y - tall, 5, 0.32)

    def string(self, x0, y0, x1, y1, sag=4, every=5):
        """Lanterns on a line between two roofs."""
        n = int(abs(x1 - x0))
        for i in range(n + 1):
            t = i / max(1, n)
            y = y0 + (y1 - y0) * t + math.sin(t * math.pi) * sag
            x = int(x0 + (x1 - x0) * t)
            self.p.set(x, int(y), ROOF[3])
            if i % every == every // 2:
                self.p.set(x, int(y) + 1, WARM)
                self.p.set(x, int(y) + 2, P.LANTERN[2])

    def fall(self, x, y0, tall):
        """Water off the edge, thinning into mist."""
        for y in range(y0, min(self.p.h, y0 + tall)):
            t = (y - y0) / tall
            for xx in range(3):
                if t < 0.35 or hash2(x + xx, y // 2, 5) > t * 0.95:
                    c = mix(rgba("a8b8e8") if (xx + y // 3) % 3 else rgba("dce4fc"), rgba("4a3a70"), t)
                    self.p.set(x + xx, y, c[:3] + (int(235 * (1 - t)) + 20,))


def town():
    """Hearthstead: a street of lit windows and a bell tower."""
    i = Isle(140, 42, 50, 4, 1.5)
    i.tree(12, 5, 4)
    i.tree(21, 3, 3)
    i.house(27, 13, 6, 8, ((2, 2), (9, 2)), 6, RED, 9)
    i.tree(48, 4, 7)
    b = i.house(43, 11, 11, 6, ((2, 2), (7, 2), (2, 7), (7, 7)), None)
    # the tower, with the bell showing against the sky
    y = i.ground(62)
    for yy in range(25):
        for xx in range(8):
            k = 3.4 - xx * 0.36 - (0.5 if yy % 4 == 0 else 0) - (0.5 if (xx + yy // 4 * 2) % 5 == 0 and yy % 4 else 0)
            i.p.set(58 + xx, y - yy, step(WALL, k))
    i.p.hline(57, 66, y - 17, step(WALL, 3.6))
    i.p.hline(57, 66, y - 25, step(WALL, 3.6))
    for yy in range(18, 24):
        for xx in range(2, 6):
            if yy < 23 or xx in (3, 4):
                i.p.set(58 + xx, y - yy, ROOF[0])
    i.p.rect(61, y - 21, 2, 2, P.GOLD[3])
    i.p.hline(60, 63, y - 19, P.GOLD[2])
    i.p.set(61, y - 22, P.GOLD[4])
    for k in range(11):
        half = 5.4 * (1 - k / 11.0) ** 0.9
        for xx in range(-int(half), int(half) + 1):
            i.p.set(62 + xx, y - 26 - k, step(ROOF, 3.2 - (xx + half) / max(1, half) * 0.8 - (0.5 if k % 3 == 0 else 0)))
    i.p.vline(62, y - 40, y - 36, ROOF[3])
    i.p.set(63, y - 40, P.RED[4])
    i.p.set(64, y - 39, P.RED[3])
    i.p.set(63, y - 39, P.RED[3])
    i.pane(61, y - 11, 2, 3)
    i.pane(61, y - 5, 2, 3)
    i.glow(62, y - 9, 5, 0.3)
    i.glow(62, y - 3, 5, 0.3)
    c = i.house(70, 16, 8, 8, ((2, 3), (6, 3), (12, 3)), 9, ROOF, 11)
    i.house(90, 11, 6, 7, ((2, 2), (8, 2)), 5, RED)
    i.tree(105, 6, 5)
    i.lamp(114)
    i.tree(122, 3, 3)
    i.lamp(130, 5)
    i.string(b[0], b[1] + 5, 58, i.ground(62) - 15, 3, 4)
    i.string(66, i.ground(62) - 15, c[0], c[1] + 5, 3, 4)
    i.fall(8, i.top[8] + 5, 36)
    return i.p


def mill():
    """Haybarrow: a windmill, a barn and stacks of straw."""
    i = Isle(94, 40, 38, 9, 2.2)
    x, y = 32, i.ground(32)
    for yy in range(20):
        half = 6 - yy * 0.16
        for xx in range(-int(half), int(half) + 1):
            i.p.set(x + xx, y - yy, step(WALL, 3.2 - (xx + half) / half * 0.9 - (0.5 if yy % 5 == 0 else 0)))
    i.p.hline(x - 4, x + 4, y - 19, BEAM[1])
    for k in range(7):
        half = 4.6 * math.sqrt(max(0, 1 - (k / 7.0) ** 2))
        for xx in range(-int(half), int(half) + 1):
            i.p.set(x + xx, y - 20 - k, step(RED, 3.2 - (xx + half) / max(1, half) * 0.9))
    i.pane(x - 1, y - 13, 2, 3)
    i.p.rect(x - 1, y - 4, 3, 5, BEAM[0])
    i.pane(x - 3, y - 8, 2, 2)
    i.glow(x, y - 11, 5, 0.32)
    i.glow(x - 2, y - 7, 4, 0.3)
    hub = (x, y - 21)
    for (dx, dy) in ((0.82, -0.57), (0.57, 0.82), (-0.82, 0.57), (-0.57, -0.82)):
        for k in range(1, 18):
            px, py = hub[0] + dx * k, hub[1] + dy * k
            i.p.set(int(round(px)), int(round(py)), step(WALL, 4.0))
            if k > 4:
                for off in (1, 2, 3):
                    c = step(WALL, 1.6) if (k % 4 == 0 or off == 3) else step(WALL, 3.0)
                    i.p.set(int(round(px - dy * off)), int(round(py + dx * off)), c)
    i.p.rect(hub[0], hub[1], 2, 2, P.GOLD[3])
    i.house(50, 19, 8, 9, ((3, 3), (14, 3)), 8, RED, 15)
    straw = ramp("241c40", "43324e", "6c5264", "94786e", "b89a84")
    for (sx, r) in ((75, 4), (82, 5)):
        yy0 = i.ground(sx)
        for yy in range(r + 2):
            for xx in range(-r, r + 1):
                if (xx / (r + 0.4)) ** 2 + (yy / (r + 1.4)) ** 2 <= 1:
                    k = 3.4 - (xx + r) / r * 0.8 + yy * 0.1 - (1 if (xx * 2 + yy) % 5 == 0 else 0)
                    i.p.set(sx + xx, yy0 - yy, step(straw, k))
    i.tree(13, 5, 4)
    i.tree(20, 3, 3)
    i.lamp(90, 5)
    return i.p


def oak():
    """The Whisperwood: one great tree with lanterns hung in it."""
    i = Isle(80, 50, 34, 15, 1.6)
    x0 = 39
    y = i.ground(x0)
    for yy in range(18):
        half = 2.6 + max(0, 5 - yy) * 0.95 + max(0, yy - 12) * 0.6
        for xx in range(-int(half), int(half) + 1):
            k = 3.2 - (xx + half) / max(1, half) * 1.1 - (0.5 if (xx * 3 + yy // 3) % 4 == 0 else 0)
            i.p.set(x0 + xx, y - yy, step(ROCK, k))
    heads = [(-17, -21, 8), (17, -21, 8), (-10, -29, 9), (10, -30, 9), (0, -34, 9), (-12, -17, 6), (12, -18, 7), (0, -24, 10)]
    crown = {}
    for n, (cx, cy, r) in enumerate(heads):
        for yy in range(-r, r + 1):
            for xx in range(-r - 2, r + 3):
                u, v = xx / (r + 1.4), yy / (r * 0.84 + 0.3)
                wob = (smooth_noise(cx + xx + 40, cy + yy + 60, 2.2, 3) - 0.5) * 0.5
                d = math.hypot(u, v)
                if d <= 1 + wob * 0.24:
                    crown[(cx + xx, cy + yy)] = (2.7 - u * 0.9 - v * 1.35 + wob, n, d)
    for (xx, yy), (k, n, d) in crown.items():
        # where one bough hangs over another there is a line of shade
        for (dx, dy) in ((0, -1), (-1, 0)):
            q = crown.get((xx + dx, yy + dy))
            if q is not None and q[1] > n:
                k -= 0.9
                break
        i.p.set(x0 + xx, y + yy, step(GRASS, k, 1))
    for (lx, ly) in ((-14, -13), (-7, -9), (6, -10), (14, -14), (1, -19), (-9, -24), (8, -26), (-19, -19), (20, -19)):
        i.p.vline(x0 + lx, y + ly - 2, y + ly - 1, ROOF[0])
        i.p.set(x0 + lx, y + ly, WARM)
        i.p.set(x0 + lx, y + ly + 1, P.LANTERN[3])
        i.p.set(x0 + lx + 1, y + ly, P.LANTERN[2])
        i.glow(x0 + lx, y + ly, 4.6, 0.36)
    i.tree(10, 4, 3)
    i.tree(66, 4, 3, firs=True)
    i.tree(73, 3, 3, firs=True)
    i.lamp(56, 4)
    return i.p


def light():
    """A lighthouse on a rock of its own."""
    i = Isle(52, 46, 28, 21, 1.0, 7.0, 2.0)
    x, y = 23, i.ground(23)
    for yy in range(28):
        half = 4.4 - yy * 0.07
        for xx in range(-int(half), int(half) + 1):
            stripe = (yy // 6) % 2
            i.p.set(x + xx, y - yy, step(WALL if stripe else RED, 3.6 - (xx + half) / half * 1.1))
    i.p.hline(x - 5, x + 5, y - 28, step(ROOF, 3.6))
    i.p.hline(x - 5, x + 5, y - 27, step(ROOF, 1.4))
    for xx in (-5, -3, 3, 5):
        i.p.set(x + xx, y - 29, step(ROOF, 3.0))
    for yy in range(29, 34):
        for xx in range(-2, 3):
            i.p.set(x + xx, y - yy, P.LANTERN[5] if abs(xx) < 2 and yy not in (29, 33) else P.LANTERN[3])
    for k in range(4):
        for xx in range(-3 + k, 4 - k):
            i.p.set(x + xx, y - 34 - k, step(RED, 3.2 - (xx + 3) * 0.25))
    i.p.set(x, y - 38, ROOF[4])
    i.p.rect(x - 1, y - 4, 2, 5, BEAM[0])
    i.pane(x - 1, y - 16, 2, 2)
    i.glow(x, y - 31, 10, 0.34)
    i.house(32, 11, 5, 6, ((2, 1), (7, 1)), None, RED, 8)
    i.tree(10, 3, 3)
    return i.p


def firs():
    """A little one with nobody on it but firs and somebody's lamp."""
    i = Isle(40, 24, 22, 27, 1.0, 6.0, 2.0)
    i.tree(8, 3, firs=True)
    i.tree(16, 5, firs=True)
    i.tree(31, 4, firs=True)
    i.lamp(24, 5)
    return i.p


CLOUD = ramp("0d0a1e", "161130", "221a44", "33265a", "4a3670", "6e4e84", "a06a88")


def lantern(big):
    """A paper lantern on its way up: ribs of paper round a flame, a cap, and a tail of thread."""
    p = Pix(11, 16) if big else Pix(7, 11)
    if big:
        rows = ["...kkkkk...", "..k22222k..", ".k2233322k.", "k223343322k", "k233454332k", "k234454432k", "k234565432k", "k234666432k",
                ".k3466643k.", ".k2345432k.", "..k23332k..", "...krrrk...", "....rkr....", ".....a.....", ".....r.....", "......r...."]
        ox, oy = 5, 7
    else:
        rows = ["..kkk..", ".k222k.", "k23332k", "k23432k", "k24542k", "k35653k", ".k454k.", "..krk..", "...a...", "...r...", "....r.."]
        ox, oy = 3, 4
    pal = {"k": rgba("5a2414"), "2": P.LANTERN[1], "3": P.LANTERN[2], "4": P.LANTERN[3], "5": P.LANTERN[4], "6": P.LANTERN[5],
           "r": P.EMBER[2], "a": P.LANTERN[4]}
    p.grid(rows, pal)
    return p, ox, oy


# --- the name -------------------------------------------------------------------------------------------------------

HIGH = 30


def _poly(m, pts, on=True):
    """Fills a shape given by its corners, on whole pixels."""
    ys = [q[1] for q in pts]
    for y in range(int(math.floor(min(ys))), int(math.ceil(max(ys))) + 1):
        cy = y + 0.5
        cuts = []
        for n in range(len(pts)):
            (xa, ya), (xb, yb) = pts[n], pts[(n + 1) % len(pts)]
            if (ya <= cy) != (yb <= cy):
                cuts.append(xa + (cy - ya) * (xb - xa) / (yb - ya))
        cuts.sort()
        for a, b in zip(cuts[::2], cuts[1::2]):
            for x in range(int(math.ceil(a - 0.5)), int(math.floor(b - 0.5)) + 1):
                if on:
                    m.add((x, y))
                else:
                    m.discard((x, y))


def _oval(m, cx, cy, rx, ry, on=True, right=None):
    for y in range(int(cy - ry) - 1, int(cy + ry) + 2):
        for x in range(int(cx - rx) - 1, int(cx + rx) + 2):
            if right is not None and x + 0.5 < right:
                continue
            if ((x + 0.5 - cx) / rx) ** 2 + ((y + 0.5 - cy) / ry) ** 2 <= 1:
                if on:
                    m.add((x, y))
                else:
                    m.discard((x, y))


def _post(m, x, w=6, top=True, foot=True, y0=0, y1=HIGH):
    """An upright with little wedges at its ends."""
    _poly(m, [(x, y0), (x + w, y0), (x + w, y1), (x, y1)])
    if top:
        _poly(m, [(x - 2, y0), (x + w + 2, y0), (x + w, y0 + 4), (x, y0 + 4)])
    if foot:
        _poly(m, [(x, y1 - 4), (x + w, y1 - 4), (x + w + 2, y1), (x - 2, y1)])


def glyph(ch):
    """One letter as a set of pixels, and how wide it is. Broad strokes left, thin ones right, wedges at the ends."""
    m = set()
    if ch == "L":
        _post(m, 3)
        _poly(m, [(8, 25), (15, 25), (18, 18), (20, 18), (19, 30), (3, 30)])
        return m, 21
    if ch == "A":
        _poly(m, [(9, 0), (14, 0), (23, 30), (16, 30), (10, 7), (4.6, 30), (1, 30)])
        _poly(m, [(7, 18), (15, 18), (16, 21), (6.4, 21)])
        _poly(m, [(-1, 30), (1, 26.5), (5, 26.5), (7, 30)])
        _poly(m, [(13.4, 30), (15, 26.5), (22, 26.5), (25, 30)])
        return m, 25
    if ch == "N":
        _post(m, 3, 4)
        _post(m, 18, 4, True, False)
        _poly(m, [(1, 0), (9, 0), (22, 30), (17, 30), (3, 4)])
        return m, 24
    if ch == "T":
        _post(m, 8, 6, False)
        _poly(m, [(1, 0), (21, 0), (22, 9), (20, 9), (17, 4.4), (5, 4.4), (2, 9), (0, 9)])
        return m, 22
    if ch == "E":
        _post(m, 3)
        _poly(m, [(3, 0), (17, 0), (18, 8), (16, 8), (13.6, 4.2), (8, 4.2)])
        _poly(m, [(8, 13), (12.4, 13), (13, 10.4), (15, 10.4), (15, 19), (13, 19), (12.4, 16.6), (8, 16.6)])
        _poly(m, [(3, 30), (18.6, 30), (20, 21), (18, 21), (15, 25.8), (8, 25.8)])
        return m, 21
    if ch == "R":
        _post(m, 3)
        _oval(m, 10, 8, 9.4, 8, True, 8)
        _oval(m, 9.4, 8, 4.4, 4.3, False, 9)
        _poly(m, [(8, 14), (15, 13), (23, 30), (16, 30), (10, 16.5), (8, 16.5)])
        _poly(m, [(14, 30), (15.6, 27), (22, 27), (24.4, 30)])
        return m, 24
    if ch == "B":
        _post(m, 3, 6)
        _oval(m, 9.6, 7.4, 8.2, 7.4, True, 8)
        _oval(m, 10, 22, 10, 8, True, 8)
        _oval(m, 9.2, 7.8, 3.4, 3.8, False, 9)
        _oval(m, 9.4, 21.8, 4.8, 4.3, False, 9)
        return m, 21
    if ch == "U":
        _post(m, 3, 6, True, False, 0, 20)
        _post(m, 18, 4, True, False, 0, 20)
        _oval(m, 12.5, 19, 9.5, 11)
        _oval(m, 13.6, 18, 4.6, 7.6, False)
        _poly(m, [(9, 0), (18, 0), (18, 18), (9, 18)], False)
        _poly(m, [(1, 0), (11, 0), (9, 4), (3, 4)])
        _poly(m, [(16, 0), (24, 0), (22, 4), (18, 4)])
        return m, 25
    if ch == "D":
        _post(m, 3, 6)
        _oval(m, 9, 15, 14, 15, True, 8)
        _oval(m, 9, 15, 8, 10.6, False, 9)
        return m, 24
    raise KeyError(ch)


FACE = ramp("8a3a14", "c0621c", "e08e26", "f6b93b", "ffd766", "ffeeb0", "fffae4")


def _cast(p, cells, ox, oy):
    """Letters cast in lamplight: pale at the top, amber at the foot, with a lit edge, a dark one and a thick side."""
    has = lambda x, y: (x, y) in cells
    for (x, y) in cells:
        k = 5.6 - y / HIGH * 3.5
        # a band where the light of the sunset lies on it
        if 0.5 < y / HIGH < 0.56:
            k += 1.0
        k = round(k * 1.0)
        if not has(x, y - 1) or not has(x - 1, y):
            k = min(6, k + 1)
        elif not has(x + 1, y) or not has(x, y + 1):
            k -= 1.4
        p.set(ox + x, oy + y, step(FACE, k))


def lamp_o():
    """The O is a lantern, and it is lit."""
    p = Pix(28, 44)
    brass = ramp("4a2410", "8a4a18", "c87c22", "f6b93b", "ffe08a", "fff6d0")
    # the ring it hangs by
    for y in range(44):
        for x in range(28):
            q = math.hypot((x + 0.5 - 14) / 5.2, (y + 0.5 - 5) / 5.0)
            if 0.62 < q <= 1:
                p.set(x, y, step(brass, 3.6 - (x - 14) * 0.2 - (y - 5) * 0.2))
    p.rect(12, 9, 4, 2, brass[3])
    # its cap
    for k in range(5):
        half = 4.5 + k * 1.7
        for x in range(int(14 - half), int(14 + half)):
            p.set(x, 11 + k, step(brass, 4.4 - (x - 14 + half) / half * 1.4 - (1 if k == 4 else 0)))
    # the glass, bulging, with the flame in it
    for y in range(16, 38):
        t = (y - 27) / 11.0
        half = 11.6 * math.sqrt(max(0.0, 1 - (t * 0.62) ** 2))
        for x in range(28):
            u = (x + 0.5 - 14) / half
            if abs(u) > 1:
                continue
            if abs(u) > 1 - 2.1 / half:
                p.set(x, y, step(brass, 3.8 if u < 0 else 1.8))
                continue
            d = math.hypot(u * 0.95, (y - 28.5) / 10.5)
            c = step(ramp("7a2c10", "b8501a", "e07e24", "f6a934", "ffd05c", "ffe9a0", "fffbe8"), 6.6 - d * 5.6)
            p.set(x, y, c)
    # two bars, and the shine on the left of the glass
    for y in range(17, 37):
        t = (y - 27) / 11.0
        half = 11.6 * math.sqrt(max(0.0, 1 - (t * 0.62) ** 2))
        for s in (-1, 1):
            x = int(round(14 + s * half * 0.5 - 0.5))
            p.set(x, y, step(brass, 1.6 if s > 0 else 2.4))
    for y in range(20, 27):
        p.set(5 + (1 if y < 21 else 0), y, rgba("fffbe8"))
    flame = ["...6...", "...6...", "..66...", "..666..", ".66666.", ".66w66.", ".6www6.", ".6www6.", "..www.."]
    for yy, row in enumerate(flame):
        for xx, ch in enumerate(row):
            if ch != ".":
                p.set(10 + xx + (1 if ch else 0) - 1 + 1, 23 + yy, rgba("fffdf4") if ch == "w" else rgba("fff2c0"))
    # its foot
    for k in range(4):
        half = (10.5, 11.5, 11.5, 9.0)[k]
        for x in range(int(14 - half), int(14 + half)):
            p.set(x, 38 + k, step(brass, (4.4, 3.2, 2.2, 1.0)[k] - (x - 14 + half) / half * 0.9))
    return p


def logo():
    """LANTERNBOUND, with a lit lantern for its O and a string of small ones underneath."""
    word = "LANTERNB*UND"
    places, x = [], 0
    for ch in word:
        if ch == "*":
            places.append((ch, x, None))
            x += 27
            continue
        cells, w = glyph(ch)
        places.append((ch, x, cells))
        x += w + 1
    wide = x + 12
    up = 13
    p = Pix(wide, up + HIGH + 7)
    ox = 5
    cells = set()
    for (ch, at, m) in places:
        if m is not None:
            cells |= {(at + a, b) for (a, b) in m}
    # its thick side, seen from a little above: three steps down, darker each time
    side = ramp("2a1020", "4a1c1c", "74301a")
    solid = {(a + ox, b + up) for (a, b) in cells}
    lampx = [at for (ch, at, m) in places if ch == "*"][0] + ox - 1
    o = lamp_o()
    olamp = {(lampx + a, up - 12 + b) for a in range(o.w) for b in range(o.h) if o.p[a, b][3]}
    for d in (4, 3, 2, 1):
        for (a, b) in solid:
            p.set(a, b + d, side[0 if d == 4 else 1 if d == 3 else 2])
    _cast(p, cells, ox, up)
    p.outline(INK, True)
    p.outline(rgba("1b0f26"), False)
    # the lantern goes in last, with its own dark line
    for (a, b) in olamp:
        for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, 1), (1, -1), (-1, -1)):
            if (a + dx, b + dy) not in olamp:
                p.set(a + dx, b + dy, INK)
    p.paste(o, lampx, up - 12)
    return p, lampx + 14, up - 12 + 28


def build(sprites):
    for i, fn in enumerate((town, mill, oak, light, firs)):
        p = fn()
        sprites["title.isle%d" % i] = (p.img, 0, 0)
    sprites["title.bank0"] = (aloft.sea(256, 48, ((3, 3, 8, 3.6), (12, 5, 12, 2.8), (22, 8, 17, 1.9)), CLOUD, 3, rgba("d08a90")).img, 0, 0)
    sprites["title.bank1"] = (aloft.sea(320, 46, ((3, 6, 14, 2.0), (16, 9, 20, 1.0)), CLOUD, 8).img, 0, 0)
    for big in (False, True):
        p, ox, oy = lantern(big)
        sprites["title.lantern_big" if big else "title.lantern"] = (p.img, ox, oy)
    p, ox, oy = logo()
    # its anchor is the middle of the flame, so that the game can hang a glow there
    sprites["title.logo"] = (p.img, ox, oy)
