"""Props of the long stories: letterboxes, a post office for letters nobody got, a gate that squeaks, the step at the
end of Ama's round, everything in Wickby (where the houses look like beehives), and nine lanterns on a beam.

Same rules as props.py and houses.py: 3/4 view from above, lit from the upper left, outlined in ink, anchored at the feet.
"""
import math

from px import Pix, rgba, mix, darker, lighter, hash2, smooth_noise
import palette as P
import houses as H
from houses import tone, THATCH, TIMBER, CREAM, PLASTER, GLOW, SLATE, BRICK
import things as T
from things import IRON, BRASS, plank, post, cylinder, tufts, lantern_box
from props import finish, shaded_blob, foliage, bole, shade_under

INK = P.INK


def ramp(*hexes):
    return [rgba(h) for h in hexes]


POST_BLUE = ramp("16264a", "223c70", "34589a", "4c78bc", "7ea4d8", "b4cef0")
PAPER = ramp("8a7a66", "b8a688", "e0d2b4", "f4ead2", "fffaec")
WAX = ramp("8a5a1a", "c08a2e", "e8b84c", "f8da84", "fff4c4")
RIBBON = ramp("1e3a6a", "2f5fa0", "4a8ad0", "7ab0e8", "b4d8f8")
MEMORY = ramp("1e4a4a", "2f7068", "4c9c86", "7cc4a0", "b4e4b8", "f0fcd8")


def envelope(p, x, y, w=9, h=6, seal=True):
    for yy in range(h):
        for xx in range(w):
            p.set(x + xx, y + yy, PAPER[4] if yy == 0 or xx == 0 else PAPER[2] if yy == h - 1 or xx == w - 1 else PAPER[3])
    for i in range(w // 2 + 1):
        yy = min(h - 2, i * (h - 2) // max(1, w // 2))
        p.set(x + i, y + yy, PAPER[1])
        p.set(x + w - 1 - i, y + yy, PAPER[1])
    if seal:
        p.set(x + w // 2, y + h // 2 + 1, P.RED[3])


# --- the Goose Post -------------------------------------------------------------------------------------------

def letterbox():
    p = Pix(16, 26)
    post(p, 6, 13, 24, 3)
    for y in range(4, 15):
        for x in range(2, 13):
            k = 2.9 - (x - 2) / 11.0 * 1.5 + (0.9 if y == 6 else 0) - (0.9 if y == 14 else 0)
            p.set(x, y, tone(POST_BLUE, k))
    # a round top
    for (y, a, b) in ((2, 5, 9), (3, 3, 11), (4, 2, 12)):
        for x in range(a, b + 1):
            p.set(x, y, tone(POST_BLUE, 4.2 - (x - 2) / 11.0 * 1.6))
    p.hline(4, 10, 7, INK)
    p.hline(4, 10, 8, POST_BLUE[0])
    p.hline(3, 11, 6, P.GOLD[3])
    # somebody's letter hasn't quite gone in
    p.hline(5, 8, 7, PAPER[4])
    p.hline(5, 8, 6, PAPER[3])
    for (x, y, c) in ((7, 11, 4), (6, 11, 3), (8, 11, 2), (7, 10, 3), (7, 12, 2)):
        p.set(x, y, P.GOLD[c])
    tufts(p, 24, (4, 11))
    return finish(p), 7, 25


def letter_office():
    """The Dead Letter Office: a counter, a lamp, and pigeonholes that don't stop."""
    p = Pix(66, 74)
    base = 71
    v = P.VIOLET
    H.ashlar(p, 3, 62, 26, base, ramp("241d3a", "383054", "524874", "70669a", "9a90c0", "c8c0e0"), 5, 10, 6, 2.5)
    H.slope(p, 0, 65, 9, 25, v, 9)
    H.eave(p, 0, 65, 26, v, 3)
    # one tall slit of a tower in the middle, full of post
    for y in range(2, 20):
        for x in range(26, 40):
            edge = x in (26, 39)
            p.set(x, y, tone(P.STONE, 3.2 if x == 26 else 1.6) if edge else tone(SLATE, 0.8))
    for r in range(4):
        for c in range(4):
            x, y = 28 + c * 3, 4 + r * 4
            p.rect(x, y, 2, 3, SLATE[0])
            if hash2(c, r, 3) > 0.35:
                p.set(x, y + 1 + int(hash2(r, c, 4) * 2), PAPER[3])
                p.set(x + 1, y + 2, PAPER[2])
    H.slope(p, 24, 41, -2, 2, v, 4)
    # the open front
    for y in range(32, 58):
        for x in range(8, 40):
            p.set(x, y, tone(ramp("120e20", "1c1630", "2a2146"), 0.6 + (y - 32) / 26.0))
    for r in range(5):
        for c in range(7):
            x, y = 10 + c * 4, 34 + r * 4
            p.rect(x, y, 3, 3, ramp("3a2a22")[0])
            p.hline(x, x + 2, y + 3, P.WOOD[2])
            p.vline(x + 3, y, y + 3, P.WOOD[1])
            if hash2(c, r, 8) > 0.25:
                p.set(x, y + 1, PAPER[3])
                p.set(x, y + 2, PAPER[4])
                p.set(x + 1, y + 2, PAPER[2] if hash2(c, r, 9) > 0.5 else P.PINK[3])
    lantern_box(p, 34, 36, 5, 6, 0)
    p.vline(34, 32, 33, IRON[2])
    plank(p, 6, 41, 56, 4, mid=3.2, seed=4)
    for y in range(60, base + 1):
        for x in range(8, 40):
            p.set(x, y, tone(P.WOOD, 2.4 - (0.9 if (x - 8) % 6 == 5 else 0) - (x - 24) / 50.0))
    # a pile on the counter, a stamp, a bell
    for i in range(3):
        envelope(p, 11 + i, 53 - i * 2, 9, 4, False)
    p.rect(26, 53, 3, 3, P.RED[2])
    p.set(27, 52, P.WOOD[3])
    p.hline(31, 33, 55, P.GOLD[1])
    p.hline(31, 33, 54, P.GOLD[3])
    p.set(32, 53, P.GOLD[4])
    H.door(p, 52, base, 11, 20, leaf=v)
    # the sign over it all
    plank(p, 12, 53, 25, 7, mid=3.0, seed=7)
    for x in (13, 52):
        p.set(x, 28, P.GOLD[3])
    envelope(p, 28, 26, 9, 5)
    for (a, b) in ((16, 25), (39, 49)):
        p.hline(a, b, 28, P.WOOD[0])
    H.wall_lamp(p, 44, 40)
    for (x, y) in ((57, 58), (60, 63), (44, 66)):
        envelope(p, x - 4, y + 6, 6, 4, False)
    return finish(p), 33, base + 1


def loose_letter(f):
    p = Pix(18, 20)
    lean = (0, 1, 0, -1)[f]
    y0 = 6 + (0, -1, -2, -1)[f]
    for yy in range(8):
        for xx in range(12):
            x = 3 + xx + (lean if yy < 4 else 0)
            y = y0 + yy + (xx * lean) // 6
            k = 4 if yy == 0 or xx == 0 else 2 if yy == 7 or xx == 11 else 3
            p.set(x, y, PAPER[k])
    for i in range(6):
        p.set(3 + i + lean, y0 + i * 4 // 6 + (i * lean) // 6, PAPER[1])
        p.set(14 - i + lean, y0 + i * 4 // 6 + ((11 - i) * lean) // 6, PAPER[1])
    p.set(9, y0 + 4, P.RED[3])
    p.set(8, y0 + 4, P.RED[2])
    p.outline(INK)
    for x in range(5, 13):
        p.set(x, 18, (20, 14, 30, 70))
    return p, 9, 19


def anvil_plaque():
    p = Pix(46, 44)
    base = 41
    for y in range(6, base + 1):
        for x in range(3, 43):
            t = (x - 3) / 40.0
            k = 3.0 - t * 1.4 + (1.0 if y in (6, 7) else 0) - (0.8 if y == base else 0) + (smooth_noise(x, y, 4, 3) - 0.5) * 0.7
            p.set(x, y, tone(P.STONE, k))
    for (y, a, b) in ((2, 14, 31), (3, 10, 35), (4, 7, 38), (5, 5, 40)):
        for x in range(a, b + 1):
            p.set(x, y, tone(P.STONE, 4.0 - (x - 3) / 40.0 * 1.4))
    # an anvil in relief, then line after line, the letters still full of chalk
    for (y, a, b, c) in ((8, 16, 29, 4), (9, 15, 28, 3), (10, 19, 27, 2), (11, 20, 26, 2), (12, 18, 28, 3)):
        p.hline(a, b, y, P.GOLD[c])
    for i, wide in enumerate((26, 30, 24, 28, 0, 30, 25, 28)):
        if wide:
            x = 23 - wide // 2
            y = 16 + i * 3
            while x < 23 + wide // 2:
                n = 2 + int(hash2(x, i, 6) * 4)
                p.hline(x, min(23 + wide // 2, x + n - 1), y, P.STONE[0])
                p.hline(x, min(23 + wide // 2, x + n - 1), y + 1, P.STONE[5])
                x += n + 1
    for x in range(1, 45):
        p.set(x, base, tone(P.STONE, 2.0))
        p.set(x, base + 1, tone(P.STONE, 1.0))
    return finish(p), 23, base + 2


# --- Ama's Last Round --------------------------------------------------------------------------------------------

def field_gate(f):
    """Five bars between two posts. It swings a little, and it always says the same thing about it."""
    p = Pix(44, 30)
    swing = (0, 2, 4, 2)[f]
    post(p, 2, 4, 28, 4)
    p.hline(2, 5, 3, P.WOOD[4])
    post(p, 38, 5, 28, 4)
    p.hline(38, 41, 4, P.WOOD[4])
    x0, x1 = 7, 37 - swing
    for i, y in enumerate((9, 13, 17, 21)):
        for x in range(x0, x1 + 1):
            t = (x - x0) / float(x1 - x0)
            yy = y + int(round(t * swing * 0.5))
            k = 3.2 - t * 0.6 - (0.5 if smooth_noise(x * 0.4, y, 2, 3) > 0.7 else 0)
            p.set(x, yy, tone(P.WOOD, k + 0.6))
            p.set(x, yy + 1, tone(P.WOOD, k - 1.0))
    for i in range(x1 - x0):
        t = i / float(x1 - x0)
        y = 22 - int(round(t * 12)) + int(round(t * swing * 0.5))
        p.set(x0 + i, y, P.WOOD[3])
        p.set(x0 + i, y + 1, P.WOOD[1])
    for x in (x0, x1 - 1):
        t = 0 if x == x0 else 1
        for y in range(7, 25):
            p.set(x, y + int(t * swing * 0.5), P.WOOD[4])
            p.set(x + 1, y + int(t * swing * 0.5), P.WOOD[2])
    for y in (10, 20):
        p.hline(4, 9, y, IRON[4])
        p.hline(4, 9, y + 1, IRON[2])
    # the top of the left post is hollow, if you know where to look
    p.set(3, 4, INK)
    p.set(4, 4, INK)
    tufts(p, 28, (1, 7, 36, 42))
    return finish(p), 22, 29


def _step(p):
    for y in range(18, 27):
        for x in range(2, 46):
            k = (4.3 if y < 22 else 2.6) - (x - 2) / 44.0 * 0.9 - (0.7 if y == 22 else 0) + (smooth_noise(x, y, 5, 9) - 0.5) * 0.5
            p.set(x, y, tone(P.STONE, k))
    for x in (13, 31):
        p.vline(x, 23, 26, P.STONE[1])


def _cup(p, x, y, upside=False):
    if upside:
        p.hline(x, x + 5, y + 4, P.SILK[2])
        p.rect(x, y + 1, 6, 3, P.SILK[4])
        p.vline(x + 5, y + 1, y + 3, P.SILK[2])
        p.hline(x + 1, x + 4, y, P.SILK[3])
        return
    p.hline(x, x + 5, y, P.SILK[4])
    p.hline(x + 1, x + 4, y, P.EARTH[3])
    p.rect(x, y + 1, 6, 3, P.SILK[4])
    p.vline(x + 5, y + 1, y + 3, P.SILK[2])
    p.hline(x + 1, x + 4, y + 4, P.SILK[2])
    p.set(x + 6, y + 1, P.SILK[3])
    p.set(x + 7, y + 2, P.SILK[3])
    p.set(x + 6, y + 3, P.SILK[2])
    p.hline(x + 1, x + 4, y + 2, POST_BLUE[3])


def _steam(p, x, y, f):
    for i in range(6):
        dx = int(round(math.sin(i * 0.9 + f * 1.6) * 1.2))
        p.set(x + dx, y - i, (255, 255, 255, 150 - i * 22))


def _posy(p, x, y):
    for (dx, dy, c) in ((0, 0, P.PINK[3]), (3, -1, P.LANTERN[4]), (5, 1, P.PINK[4]), (2, 2, P.LANTERN[3]), (6, -2, P.VIOLET[4]), (-1, 3, P.VIOLET[4])):
        p.set(x + dx, y + dy, c)
        p.set(x + dx + 1, y + dy, c)
        p.set(x + dx, y + dy + 1, darker(c, 0.25))
    for i in range(6):
        p.set(x + 6 + i, y + 3 + i // 3, P.LEAF[3 if i % 2 else 4])
        p.set(x + 5 + i, y + 4 + i // 3, P.LEAF[2])
    p.rect(x + 7, y + 3, 2, 3, RIBBON[3])


def step_cups(f):
    p = Pix(48, 30)
    _step(p)
    _posy(p, 6, 13)
    _cup(p, 23, 14)
    _cup(p, 33, 15)
    q = finish(p)
    _steam(q, 26, 13, f)
    _steam(q, 36, 14, f + 1)
    return q, 24, 28


def step_gifts(f):
    p = Pix(48, 30)
    _step(p)
    _posy(p, 4, 14)
    _cup(p, 19, 14)
    _cup(p, 38, 15)
    # the scarf, folded, with one end hanging over the edge
    for y in range(13, 19):
        for x in range(26, 36):
            k = 3.4 - (x - 26) / 10.0 - (0.8 if y in (15, 18) else 0)
            p.set(x, y, tone(RIBBON, k))
    for y in range(18, 25):
        for x in range(27, 31):
            p.set(x, y, tone(RIBBON, 2.6 - (y - 18) * 0.1 - (0.7 if (y + x) % 3 == 0 else 0)))
    p.hline(27, 30, 25, RIBBON[4])
    # eleven letters in a ribbon, and a ring on top
    for i in range(4):
        p.hline(28, 35, 12 - i, PAPER[4 if i % 2 else 2])
    p.vline(31, 8, 12, RIBBON[3])
    p.vline(32, 8, 12, RIBBON[1])
    q = finish(p)
    for (x, y, c) in ((31, 7, 4), (32, 7, 3), (30, 6, 3), (33, 6, 2), (31, 5, 3), (32, 5, 2)):
        q.set(x, y, P.GOLD[c])
    if f % 2 == 0:
        q.set(30, 5, P.WHITE)
        q.set(30, 4, (255, 255, 255, 150))
        q.set(29, 5, (255, 255, 255, 150))
    _steam(q, 22, 13, f)
    _steam(q, 41, 14, f + 1)
    return q, 24, 28


def step_clean():
    p = Pix(48, 30)
    _step(p)
    _posy(p, 5, 13)
    _cup(p, 25, 14, True)
    _cup(p, 35, 14, True)
    for y in range(3):
        p.hline(20 + y, 27 + y, 19 + y, PAPER[4 if y < 2 else 2])
    p.hline(22, 26, 20, PAPER[1])
    return finish(p), 24, 28


def crypt_window():
    """The one window in the Ossuary, and the ledge under it that somebody paid for."""
    p = Pix(48, 70)
    base = 67
    H.ashlar(p, 2, 45, 6, base, P.STONE, 11, 9, 6, 2.1)
    for x in range(2, 46):
        p.set(x, 6, P.STONE[4])
        p.set(x, 7, P.STONE[3])
    cx = 23.5
    for y in range(12, 50):
        for x in range(10, 38):
            top = 24
            inside = abs(x + 0.5 - cx - 0.5) <= 10 if y >= top else (x + 0.5 - cx - 0.5) ** 2 / 100.0 + (y - top) ** 2 / 121.0 <= 1
            rim = abs(x + 0.5 - cx - 0.5) <= 12.4 if y >= top else (x + 0.5 - cx - 0.5) ** 2 / 154.0 + (y - top) ** 2 / 182.0 <= 1
            if inside:
                t = (y - 12) / 38.0
                c = mix(rgba("24306a"), rgba("e8a878"), max(0, t - 0.25) * 1.15) if t < 0.95 else rgba("f8d090")
                p.set(x, y, c)
            elif rim:
                p.set(x, y, tone(P.STONE, 4.4 - (x - 10) / 28.0 * 1.6 - (0.9 if (x + y) % 6 == 0 else 0)))
    # isles far below, each with a light on it
    for (x, y, w) in ((16, 44, 5), (25, 40, 4), (30, 46, 6), (20, 34, 3), (29, 32, 2)):
        for i in range(w):
            p.set(x + i, y, rgba("2a3a5a"))
            if 0 < i < w - 1:
                p.set(x + i, y + 1, rgba("22304c"))
        p.set(x + w // 2, y - 1, P.LANTERN[4])
    for (x, y) in ((17, 19), (22, 16), (28, 18), (31, 23), (15, 26), (25, 23)):
        p.set(x, y, P.WHITE)
    p.vline(23, 13, 49, P.STONE[2])
    p.vline(24, 13, 49, P.STONE[1])
    p.hline(14, 33, 31, P.STONE[2])
    # the ledge: swept, and empty
    for y in range(50, 58):
        for x in range(5, 43):
            p.set(x, y, tone(P.STONE, (4.6 if y < 53 else 3.0) - (x - 5) / 38.0 * 1.1 - (0.8 if y == 53 else 0)))
    q = finish(p)
    return q, 23, base + 1


# --- Wickby ---------------------------------------------------------------------------------------------------------

def skep(p, cx, top, base, half, seed=0, r=THATCH):
    """A beehive made of rope and straw, big enough to live in."""
    tall = base - top
    for y in range(top, base + 1):
        t = (y - top) / float(tall)
        w = half * min(1.0, (1 - (1 - min(1, t * 1.45)) ** 2.4)) ** 0.62
        band = (y - top) // 5
        dy = (y - top) % 5
        for x in range(int(round(cx - w)), int(round(cx + w)) + 1):
            d = (x - cx) / max(1.0, w)
            k = 3.1 - d * 1.5 + (0.45 - t) * 0.9 + (0.75 if dy == 0 else -1.0 if dy == 4 else 0.1)
            k += (hash2(x // 2 + band * 7, band, seed) - 0.5) * 0.7
            # the straw twists as it goes round
            if (x + band * 3 + dy) % 6 == 0:
                k -= 0.35
            if abs(d) > 0.9:
                k -= 0.5
            p.set(x, y, tone(r, k))


def hive_window(p, cx, cy, r=4):
    p.ellipse(cx + 0.5, cy + 0.5, r + 1, r + 1, TIMBER[2])
    p.ellipse(cx + 0.5, cy + 0.5, r, r, GLOW[2])
    p.ellipse(cx, cy, r - 1, r - 1, GLOW[3])
    p.vline(cx, cy - r + 1, cy + r - 1, TIMBER[3])
    p.hline(cx - r + 1, cx + r - 1, cy, TIMBER[2])
    p.hline(cx - r, cx + r, cy + r + 1, TIMBER[3])


def hive_house(leaf, seed, flip=False):
    p = Pix(62, 62)
    base = 59
    H.chimney(p, 41 if not flip else 14, 4, 20, 7, BRICK)
    skep(p, 30, 5, base, 27, seed)
    # an eyebrow of straw over the door
    for y in range(30, 42):
        w = 9.5 * math.sqrt(max(0, 1 - ((y - 42) / 13.0) ** 2))
        for x in range(int(30 - w), int(30 + w) + 1):
            p.set(x, y, tone(CREAM, 2.7 - (x - 30) / 14.0) if abs(x - 30) < w - 2 else tone(THATCH, 4.4 - (x - 30) / 9.0))
    H.door(p, 30, base, 13, 19, leaf=leaf)
    hive_window(p, 13, 42)
    hive_window(p, 47, 42)
    # flowers for the bees under both of them
    for x0 in (8, 42):
        for i in range(11):
            c = (P.PINK[3], P.LANTERN[4], P.VIOLET[4], P.WHITE)[(i * 3 + seed) % 4]
            p.set(x0 + i, 50, P.LEAF[4 if i % 2 else 3])
            p.set(x0 + i, 51, P.WOOD[2])
            p.set(x0 + i, 52, P.WOOD[1])
            if i % 2:
                p.set(x0 + i, 49, c)
    H.plinth(p, 4, 56, base, 3)
    for (x, y) in ((23, 15), (37, 24), (50, 30)):
        bee(p, x, y)
    return finish(p), 30, base + 1


def bee(p, x, y):
    p.set(x, y, P.LANTERN[4])
    p.set(x + 1, y, INK)
    p.set(x + 2, y, P.LANTERN[3])
    p.set(x + 1, y - 1, (255, 255, 255, 200))


def wickery():
    """Where the wicks are made: two hives grown together, with the day's work hung out to dry under the porch."""
    p = Pix(98, 76)
    base = 73
    H.chimney(p, 68, 6, 26, 8, BRICK)
    skep(p, 66, 14, base, 29, 5)
    skep(p, 34, 5, base, 33, 9)
    for y in range(36, 52):
        w = 12 * math.sqrt(max(0, 1 - ((y - 52) / 17.0) ** 2))
        for x in range(int(34 - w), int(34 + w) + 1):
            p.set(x, y, tone(CREAM, 2.7 - (x - 34) / 16.0) if abs(x - 34) < w - 2 else tone(THATCH, 4.4 - (x - 34) / 11.0))
    H.door(p, 34, base, 16, 23, leaf=P.TEAL, glass=True)
    hive_window(p, 13, 50, 5)
    hive_window(p, 54, 46, 4)
    # a porch on the right, with wicks in long white loops
    plank(p, 60, 96, 42, 4, mid=3.4, seed=2)
    for x in (62, 92):
        post(p, x, 46, base, 3)
    for y in range(47, base):
        for x in range(65, 92):
            p.set(x, y, tone(ramp("3a2a22", "5a4232"), 0.4 + (y - 47) / 30.0))
    for i in range(8):
        x = 67 + i * 3
        long = 13 + int(hash2(i, 4, 4) * 5)
        p.vline(x, 47, 47 + long, P.SILK[4])
        p.vline(x + 1, 47, 46 + long, P.SILK[2])
        p.set(x, 48 + long, WAX[3])
        p.set(x, 49 + long, WAX[2])
    # a bee over the door, burned into the wood
    plank(p, 25, 43, 29, 9, mid=3.6, seed=6)
    for (x, y, c) in ((31, 33, 0), (32, 33, 0), (33, 33, 0), (34, 33, 0), (35, 33, 0), (36, 33, 0), (32, 34, 0), (34, 34, 0), (36, 34, 0), (33, 31, 1), (34, 31, 1), (35, 32, 1), (33, 32, 1)):
        p.set(x, y, P.WOOD[c])
    H.plinth(p, 3, 94, base, 3)
    return finish(p), 48, base + 1


def wick_rack(f):
    """Candles in pairs, hung by one long wick."""
    p = Pix(44, 36)
    for x in (3, 38):
        post(p, x, 4, 34, 3)
    plank(p, 1, 42, 5, 3, mid=3.4)
    plank(p, 1, 42, 9, 2, mid=2.8)
    sway = (0, 1, 0, -1)[f]
    for i in range(10):
        x = 7 + i * 3
        s = sway if i % 2 else 0
        n = 10 + (i * 5) % 4
        p.set(x, 11, P.SILK[4])
        p.set(x, 12, P.SILK[3])
        for k in range(n):
            xx = x + (s if k > n * 0.5 else 0)
            c = WAX if i % 3 else ramp("7a2a3a", "a84a4a", "d87a5a", "f0a880", "ffd8b0") if i % 2 else P.SILK
            p.set(xx, 13 + k, c[3 if k < 2 else 2])
            p.set(xx + 1, 13 + k, c[1])
    return finish(p), 21, 35


def wax_vat(f):
    p = Pix(34, 36)
    cx = 16
    T.flame(p, cx - 5, 32, 3, 7, f)
    T.flame(p, cx + 5, 32, 3, 7, (f + 2) % 4)
    for y in range(11, 27):
        half = 12 - abs(y - 18) * 0.18
        for x in range(int(cx - half), int(cx + half) + 1):
            d = (x - cx) / half
            p.set(x, y, tone(ramp("4a1e14", "7a3820", "b45e34", "dc8a50", "f8bc88"), 2.7 - d * 1.6 + (0.8 if y in (12, 24) else 0)))
    p.ellipse(cx + 0.5, 11, 12.4, 4.2, ramp("8a4828")[0])
    p.ellipse(cx + 0.5, 11, 10.8, 3.2, WAX[2])
    for i in range(4):
        a = i * 1.7 + f * 0.8
        x, y = cx + math.cos(a) * 6, 11 + math.sin(a) * 1.7
        p.set(int(x), int(y), WAX[4])
        p.set(int(x) + 1, int(y), WAX[3])
    p.line(cx + 3, 10, cx + 13, 1, P.WOOD[3])
    p.line(cx + 4, 10, cx + 14, 1, P.WOOD[1])
    for x in (6, 25):
        post(p, x, 26, 33, 2, IRON)
    return finish(p), cx, 34


def washing_line(f):
    """It has been blowing sideways for a thousand years."""
    p = Pix(64, 42)
    post(p, 3, 5, 40, 3)
    post(p, 58, 5, 40, 3)
    for x in range(6, 58):
        t = (x - 6) / 51.0
        p.set(x, 7 + int(round(math.sin(t * math.pi) * 3)), P.SILK[1])
    blow = (1.0, 1.3, 0.8, 1.15)[f]
    for (x0, w, h, r) in ((9, 9, 15, P.SILK), (21, 8, 12, P.RED), (32, 10, 16, ramp("8a6a1a", "b8922e", "deba4c", "f4dc84", "fff2c0")), (45, 8, 11, POST_BLUE)):
        for y in range(h):
            t = y / float(h)
            for x in range(w):
                xx = x0 + x + int(round(t * t * 6 * blow + math.sin(y * 0.5 + f) * t))
                yy = 9 + y + (1 if 20 < x0 < 45 else 0) - int(round(t * 2 * blow))
                k = 3.2 - x / float(w) * 1.2 - (0.8 if (x + y // 3) % 4 == 0 else 0)
                p.set(xx, yy, tone(r, k))
        for x in (x0, x0 + w - 1):
            p.set(x, 8 + (1 if 20 < x0 < 45 else 0), P.WOOD[4])
    return finish(p), 32, 41


def hive_row():
    p = Pix(58, 36)
    plank(p, 2, 55, 24, 4, mid=3.2)
    for x in (6, 28, 49):
        post(p, x, 28, 34, 3)
    for i, cx in enumerate((11, 29, 47)):
        skep(p, cx, 5, 23, 8, 3 + i)
        p.ellipse(cx + 0.5, 20, 2, 2, INK)
    for (x, y) in ((20, 8), (38, 5), (54, 13), (3, 10), (30, 2)):
        bee(p, x, y)
    return finish(p), 28, 35


def ferry(f):
    """Coil's boat, low in the water, with a lamp in the bow."""
    p = Pix(64, 36)
    bob = (0, 1)[f % 2]
    y0 = 12 + bob
    for y in range(8):
        inset = int(y * 1.3)
        for x in range(4 + inset, 58 - inset):
            k = 3.0 - (x - 4) / 54.0 * 1.2 + (0.9 if y == 0 else -0.7 if y in (3, 6) else 0)
            p.set(x, y0 + 8 + y, tone(P.WOOD, k))
    for x in range(6, 56):
        p.set(x, y0 + 7, P.WOOD[1])
        p.set(x, y0 + 6, P.WOOD[0])
    for x in (18, 34):
        p.rect(x, y0 + 5, 7, 3, P.WOOD[3])
        p.hline(x, x + 6, y0 + 5, P.WOOD[4])
    p.line(12, y0 + 4, 40, y0 + 14, P.WOOD[4])
    p.vline(52, y0 - 6, y0 + 7, P.WOOD[2])
    p.vline(53, y0 - 6, y0 + 7, P.WOOD[1])
    lantern_box(p, 52, y0 - 4, 5, 6, f)
    q = finish(p)
    for x in range(2, 62):
        w = int(round(math.sin(x * 0.5 + f * 2) * 0.8))
        q.set(x, y0 + 17 + w, rgba("b9e6f5", 170 if x % 7 else 90))
    return q, 32, 31


def lantern_cold():
    """A great lantern with nothing in it: dark glass, and the little door standing open."""
    q, cx, base = T.great_lantern(0)
    p = q
    for y in range(14, 36):
        for x in range(cx - 11, cx + 12):
            c = p.get(x, y)
            if not c[3]:
                continue
            warm = c[0] > 150 and c[2] < 220 and c[0] - c[2] > 40 or c[:3] == P.WHITE[:3] or c[:3] == P.LANTERN[5][:3]
            if warm and abs(x - cx) < 10:
                d = math.hypot((x - cx + 3) * 0.8, y - 21)
                p.p[x, y] = tone(ramp("14182a", "222a42", "36425e", "566884"), 2.6 - d / 6.0)
    # the door, open to the right
    for y in range(17, 34):
        for i in range(6):
            p.set(cx + 12 + i, y + i // 2, tone(BRASS, 3.4 if i in (0, 5) or y in (17, 33) else 1.2))
    p.outline(INK)
    return p, cx, base


def lone_gate():
    """A garden gate, shut. There's no garden, and there's no fence."""
    p = Pix(38, 46)
    base = 43
    for x in (3, 30):
        post(p, x, 10, base, 4, P.SILK)
        p.ellipse(x + 2, 9, 2.4, 2.4, P.SILK[4])
    # the arch, with what's left of a rose on it
    for i in range(64):
        a = math.pi * i / 63
        x, y = 18.5 - math.cos(a) * 13.5, 12 - math.sin(a) * 9
        p.set(int(x), int(y), P.SILK[4])
        p.set(int(x), int(y) + 1, P.SILK[2])
    for (x, y) in ((7, 7), (11, 4), (24, 3), (29, 7), (18, 3), (5, 14), (33, 15), (31, 20)):
        p.set(x, y, P.LEAF[3])
        p.set(x + 1, y, P.LEAF[4])
        p.set(x, y + 1, P.LEAF[2])
    for (x, y) in ((12, 3), (27, 5)):
        p.set(x, y, P.PINK[3])
        p.set(x + 1, y, P.PINK[4])
    for i in range(6):
        x = 8 + i * 4
        top = 21 - (2 if i in (2, 3) else 1 if i in (1, 4) else 0)
        for y in range(top, base - 1):
            p.set(x, y, P.SILK[4])
            p.set(x + 1, y, P.SILK[3])
            p.set(x + 2, y, P.SILK[1])
        p.set(x + 1, top - 1, P.SILK[4])
    for y in (26, 36):
        p.hline(7, 30, y, P.SILK[3])
        p.hline(7, 30, y + 1, P.SILK[1])
    p.set(28, 31, P.GOLD[3])
    p.set(28, 32, P.GOLD[1])
    tufts(p, base, (2, 33))
    return finish(p), 18, base + 1


def white_sign():
    """Four arms: three with something on them, and one that has been painted over, again and again."""
    p = Pix(46, 48)
    post(p, 21, 3, 46, 4)
    p.hline(21, 24, 2, P.WOOD[4])
    p.set(22, 1, P.WOOD[4])
    p.set(23, 1, P.WOOD[4])

    def arm(y, left, r, words):
        for yy in range(7):
            tip = 3 - abs(yy - 3)
            a, b = (4 - tip, 22) if left else (23, 41 + tip)
            for x in range(a, b + 1):
                p.set(x, y + yy, tone(r, 3.0 + (0.9 if yy == 0 else -1 if yy == 6 else 0) - (x - a) / 50.0))
        if words:
            a, b = (7, 18) if left else (27, 38)
            x = a
            while x < b:
                n = 2 + int(hash2(x, y, 3) * 3)
                p.hline(x, min(b, x + n), y + 3, P.WOOD[0])
                x += n + 2
    arm(5, False, P.WOOD, True)
    arm(13, True, P.WOOD, True)
    arm(21, False, P.WOOD, True)
    arm(29, True, P.SILK, False)
    for (x, y) in ((8, 35), (13, 36), (12, 37), (17, 35)):
        p.set(x, y, P.SILK[4])
    tufts(p, 46, (18, 27))
    return finish(p), 22, 47


def mooring_post():
    p = Pix(34, 28)
    for (x, worn) in ((3, False), (23, True)):
        cylinder(p, x + 3, 6, 25, 3, P.WOOD, 2.7)
        p.ellipse(x + 3.5, 6, 3.4, 1.7, P.WOOD[4])
        if worn:
            for y in range(12, 18):
                deep = 2 if 13 <= y <= 16 else 1
                for i in range(deep):
                    p.p[x + i, y] = (0, 0, 0, 0)
                    p.p[x + 6 - i, y] = (0, 0, 0, 0)
                p.set(x + deep, y, P.WOOD[4])
                p.set(x + 6 - deep, y, P.WOOD[0])
    for i in range(3):
        for x in range(2, 11):
            p.set(x, 12 + i * 2 + (x // 5), ramp("6a5638", "a08860", "d0b88a")[2 if (x + i) % 3 else 1])
    for i in range(8):
        p.set(10 + i, 17 + i // 2, ramp("a08860")[0])
    return finish(p), 16, 26


def friday_crate():
    p = Pix(30, 34)
    # the lid, leaning against the back
    for y in range(2, 14):
        for x in range(4, 26):
            p.set(x, y, tone(P.WOOD, 3.3 - (0.9 if (x - 4) % 6 == 5 else 0) - (y - 2) * 0.06))
    for y in range(14, 20):
        for x in range(2, 28):
            p.set(x, y, tone(THATCH, 3.2 + (hash2(x, y, 4) - 0.5) * 2))
    for i in range(7):
        x = 4 + i * 3
        p.vline(x, 12 + i % 2, 18, WAX[3])
        p.vline(x + 1, 12 + i % 2, 18, WAX[1])
        p.set(x, 11 + i % 2, P.SILK[4])
    for y in range(19, 32):
        for x in range(2, 28):
            p.set(x, y, tone(P.WOOD, 2.7 - (0.9 if (y - 19) % 5 == 4 else 0) - (x - 14) / 34.0))
    for x in (2, 3, 26, 27):
        p.vline(x, 19, 31, P.WOOD[4 if x == 2 else 3 if x in (3, 26) else 1])
    # the bee burned into the front
    for (x, y) in ((12, 25), (13, 25), (14, 25), (15, 25), (16, 25), (17, 25), (13, 26), (15, 26), (17, 26), (13, 24), (15, 24)):
        p.set(x, y, P.WOOD[0])
    for (x, y) in ((14, 23), (15, 22), (16, 23), (13, 22)):
        p.set(x, y, P.WOOD[1])
    return finish(p), 14, 32


def memory_sapling():
    p = Pix(20, 26)
    for (x, y) in ((9, 23), (9, 22), (9, 21), (10, 20), (10, 19), (10, 18), (9, 17), (9, 16)):
        p.set(x, y, P.WOOD[3])
        p.set(x + 1, y, P.WOOD[1])
    foliage(p, [(9.5, 11, 5.5, 5.0), (6, 14, 3.2, 2.8), (13.4, 13.4, 3.2, 2.8)], MEMORY, 4, 3.0)
    for x in range(4, 16):
        p.set(x, 24, P.EARTH[2 if x % 3 else 3])
    p.hline(6, 13, 23, P.EARTH[3])
    return finish(p), 10, 25


def tree_memory():
    """As tall as somebody standing at a gate, waiting for you to come home."""
    p = Pix(40, 54)
    ax = 20
    bole(p, ax - 2, 30, 51, 4, ramp("4a4452", "766e80", "a8a0b0", "d8d2dc"))
    shade_under(p, 30, 37)
    foliage(p, [(ax, 19, 14, 13), (ax - 8, 25, 7.6, 6.6), (ax + 8, 24, 7.6, 6.6), (ax - 2, 14, 10, 8.4), (ax + 1, 28, 7, 5)], MEMORY, 21)
    # leaves that aren't quite leaves: small lit windows, a kettle, a door
    for (x, y) in ((12, 14), (24, 11), (29, 21), (9, 24), (19, 22), (26, 28), (15, 30), (21, 7)):
        p.set(x, y, P.LANTERN[5])
        p.set(x + 1, y, P.LANTERN[4])
        p.set(x, y + 1, P.LANTERN[3])
    return finish(p), ax, 52


# --- the Still Court, Whisperwood, Hearth House -------------------------------------------------------------------------

def picnic():
    p = Pix(56, 34)
    for y in range(10, 32):
        lean = (y - 10) // 4
        for x in range(4 + (5 - lean), 50 + (5 - lean) - 5):
            check = ((x + lean) // 5 + (y - 10) // 4) % 2
            c = P.RED[3] if check else P.SILK[4]
            p.set(x, y, c if (x + y) % 9 else darker(c, 0.12))
    for x in range(5, 50):
        p.set(x, 31, P.RED[1])
    # the basket, lid open, nothing left in it
    for y in range(6, 18):
        for x in range(30, 46):
            k = 2.8 + (0.6 if (x // 2 + y // 2) % 2 else -0.4) - (x - 30) / 20.0
            p.set(x, y, tone(THATCH, k))
    p.ellipse(38, 6, 8, 2.6, P.WOOD[0])
    for i in range(40):
        a = math.pi * i / 39
        p.set(int(38 - math.cos(a) * 7), int(6 - math.sin(a) * 5), THATCH[3])
    # crusts, a cup, one very old egg
    for (x, y) in ((14, 16), (17, 21), (22, 18), (12, 24)):
        p.rect(x, y, 3, 2, P.SAND[2])
        p.set(x, y, P.SAND[4])
    p.ellipse(25.5, 25, 2.2, 1.6, P.WHITE)
    p.set(25, 25, P.LANTERN[3])
    return finish(p), 27, 32


def easel(done):
    p = Pix(34, 46)
    for (a, b, c, d) in ((9, 8, 4, 43), (24, 8, 29, 43), (17, 4, 17, 42)):
        p.line(a, b, c, d, P.WOOD[2])
        p.line(a + 1, b, c + 1, d, P.WOOD[4])
    for y in range(7, 29):
        for x in range(5, 30):
            edge = x in (5, 29) or y in (7, 28)
            t = (y - 7) / 21.0
            c = P.WOOD[3] if edge else mix(rgba("6a3a7a"), rgba("f6a04a"), min(1, t * 1.7)) if t < 0.62 else mix(rgba("d8a85a"), rgba("8a5a3a"), (t - 0.62) * 2)
            p.set(x, y, c)
    p.ellipse(17.5, 19.5, 4, 4, P.LANTERN[4])
    p.ellipse(17.5, 19.5, 2.6, 2.6, P.LANTERN[5])
    p.hline(6, 28, 21, rgba("e8a050"))
    if not done:
        # a corner of it is still bare
        for y in range(20, 28):
            for x in range(18 + (27 - y), 29):
                p.set(x, y, P.SILK[4] if (x + y) % 7 else P.SILK[3])
    else:
        for (x, y, c) in ((13, 22, INK), (13, 23, INK), (15, 22, P.TEAL[4]), (15, 23, P.TEAL[4]), (15, 21, INK), (14, 21, INK), (16, 21, INK)):
            p.set(x, y, c)
    plank(p, 4, 30, 29, 3, mid=3.4)
    for (x, c) in ((8, P.RED[3]), (12, P.LANTERN[3]), (16, P.TEAL[3]), (20, P.VIOLET[3])):
        p.rect(x, 28, 2, 2, c)
    return finish(p), 17, 44


def oak_door():
    """An old oak with a front door in it. The tree came second."""
    p = Pix(76, 88)
    ax = 38
    bark = P.WOOD
    for y in range(40, 86):
        w = 15 + (3 if y > 80 else 0) - (2 if 48 < y < 70 else 0) + int(math.sin(y * 0.35) * 1.4)
        for x in range(ax - w, ax + w + 1):
            t = (x - ax + w) / (2.0 * w)
            k = 3.3 - t * 2.1 + (0.8 if smooth_noise(x * 1.8, y * 0.35, 2.2, 5) > 0.66 else -0.5 if smooth_noise(x * 1.8, y * 0.35, 2.2, 7) > 0.7 else 0)
            p.set(x, y, tone(bark, k))
    for (x, w) in ((ax - 21, 6), (ax + 15, 7)):
        for i in range(w):
            p.vline(x + i, 85 - (i if x < ax else w - i) // 2, 86, tone(bark, 2.2))
    shade_under(p, 40, 52, 0.55)
    foliage(p, [(38, 24, 32, 20), (18, 34, 15, 11), (58, 33, 15, 11), (30, 18, 22, 15), (42, 36, 14, 9)], [rgba("222f1c"), rgba("34461f"), rgba("4d632a"), rgba("6b8236"), rgba("8fa548"), rgba("b8c566")], 13, 4.2)
    # what's left of the house: a frame, a door gone grey, a step, and a knocker that somebody used to polish
    for y in range(55, 87):
        for x in range(29, 47):
            edge = x in (29, 30, 45, 46) or y in (55, 56)
            c = tone(P.STILL, 3.0 - (x - 29) / 18.0) if edge else tone(ramp("26343e", "3a4c58", "546a74", "748a92"), 2.4 - (0.9 if (x - 31) % 4 == 3 else 0) - (y - 56) / 60.0)
            p.set(x, y, c)
    # the bark has closed over one side of it
    for y in range(55, 87):
        n = 3 + int(math.sin(y * 0.4) * 2)
        for i in range(n):
            p.set(46 - i, y, tone(bark, 2.0 - i * 0.2))
    for (x, y, c) in ((36, 66, 4), (37, 66, 3), (35, 67, 3), (38, 67, 2), (35, 68, 3), (38, 68, 1), (36, 69, 2), (37, 69, 1)):
        p.set(x, y, P.GOLD[c])
    p.hline(27, 47, 86, P.STONE[4])
    H.moss(p, 27, 47, 78, 86, 3, 0.62)
    return finish(p), ax, 87


def wall_painting():
    """The sunset, in a frame, over the kettle. You have to come quite close to see who is on the step."""
    w, h = 28, 20
    p = Pix(w, h)
    for y in range(h):
        for x in range(w):
            edge = min(x, y, w - 1 - x, h - 1 - y)
            if edge < 2:
                p.set(x, y, tone(P.GOLD, 3.4 - (1.2 if edge == 1 else 0) - (x + y) / 40.0))
                continue
            t = (y - 2) / 15.0
            p.set(x, y, mix(rgba("5a3478"), rgba("f8a850"), min(1, t * 1.6)) if t < 0.65 else mix(rgba("dcae60"), rgba("8a5a3a"), (t - 0.65) * 2.4))
    p.ellipse(18, 11, 3.2, 3.2, P.LANTERN[4])
    p.ellipse(18, 11, 2, 2, P.LANTERN[5])
    p.hline(2, 25, 12, rgba("e8a050"))
    for (x, y, c) in ((8, 12, P.SILK[4]), (8, 13, P.GOLD[2]), (8, 14, P.GOLD[1]), (10, 11, INK), (9, 11, INK), (11, 11, INK), (10, 10, INK), (10, 12, P.PINK[4]), (10, 13, RIBBON[3]), (10, 14, RIBBON[2])):
        p.set(x, y, c)
    p.hline(6, 12, 15, P.STONE[4])
    # hung high above the floor it stands for
    return p, 14, 58


# --- Names in the Brass ---------------------------------------------------------------------------------------------------

def nine_lanterns(f):
    p = Pix(128, 46)
    base = 43
    for x in (3, 121):
        post(p, x, 6, base, 4)
        p.hline(x, x + 3, 5, P.WOOD[4])
    plank(p, 1, 126, 8, 4, mid=3.3, seed=3)
    for i in range(9):
        x = 14 + i * 12 + (1 if i > 4 else 0)
        drop = (0, 2, 1, 3, 0, 2, 1, 3, 1)[i]
        p.vline(x, 12, 14 + drop, IRON[3])
        lantern_box(p, x, 18 + drop, 7, 8, (f + i) % 4, BRASS)
    return finish(p), 63, base + 1


def second_throne():
    """A chair with a cloth over it. Everybody thinks it's a statue they don't like."""
    p = Pix(36, 48)
    base = 45
    cloth = ramp("5a5468", "7e788e", "a8a2b8", "d0cada", "f0ecf6")
    for y in range(4, base + 1):
        half = 9 if y < 24 else 12 + (y - 24) * 0.12
        if y < 8:
            half = 9 - (8 - y) * 1.2
        for x in range(int(17 - half), int(17 + half) + 1):
            d = (x - 17) / half
            fold = math.sin(x * 0.9 + (y > 24) * 1.2) * 0.7 * min(1, (y - 4) / 20.0)
            p.set(x, y, tone(cloth, 3.0 - d * 1.5 + fold - (0.8 if y in (24, 25) else 0)))
    for (x, y) in ((8, 6), (26, 6)):
        p.ellipse(x, y, 2.2, 2.2, cloth[3])
    p.hline(6, 29, base, cloth[1])
    for x in (7, 27):
        p.rect(x - 1, base - 1, 3, 2, P.GOLD[2])
    return finish(p), 17, base + 1


def dwarf_chair():
    """The same chair without the cloth: somebody has been polishing it in secret for forty years."""
    p = Pix(36, 48)
    base = 45
    dark = ramp("2a1410", "4a2618", "6e3a22", "96562e", "c07c46")
    for y in range(5, base + 1):
        half = 9 if y < 26 else 11
        for x in range(17 - half, 17 + half + 1):
            d = (x - 17) / float(half)
            seat = 26 <= y < 30
            p.set(x, y, tone(P.RED, 3.0 - d * 1.2) if (y < 24 and abs(x - 17) < 6 and y > 9) or seat and abs(x - 17) < 8 else tone(dark, 2.7 - d * 1.4 - (0.8 if y in (25, 30) else 0)))
    for y in range(34, base + 1):
        p.hline(11, 23, y, INK) if y > 36 else None
    for (x, y) in ((9, 5), (17, 3), (25, 5)):
        p.ellipse(x, y, 2.4, 2.4, P.GOLD[3])
        p.set(x - 1, y - 1, P.GOLD[4])
    for x in (6, 7, 27, 28):
        p.vline(x, 24, 34, tone(dark, 3.4 if x in (6, 27) else 1.6))
    p.hline(5, 8, 23, P.GOLD[2])
    p.hline(26, 29, 23, P.GOLD[2])
    lantern_box(p, 17, 17, 7, 9, 0, BRASS)
    return finish(p), 17, base + 1


def old_wall():
    """Dry stone, one side sooty, the other side covered in very small handwriting. There's a crack in the middle."""
    p = Pix(46, 34)
    base = 31
    for r in range(5):
        y0 = 7 + r * 5
        x = 1 + (r % 2) * 3
        while x < 44:
            w = 6 + int(hash2(x, r, 21) * 5)
            low = 7 + int(abs(x - 22) * 0.05 + hash2(x, 3, 5) * 3)
            for y in range(y0, y0 + 5):
                for xx in range(x, min(45, x + w)):
                    if y < low:
                        continue
                    k = 2.7 - (xx - x) / float(w) + (0.9 if y == y0 or xx == x else -1.0 if y == y0 + 4 or xx == x + w - 1 else 0)
                    c = tone(P.STONE, k)
                    p.set(xx, y, mix(c, rgba("2a1612"), max(0, 0.62 - xx / 34.0)))
            x += w
    # the crack
    for (x, y) in ((22, 9), (22, 10), (23, 11), (23, 12), (22, 13), (22, 14), (21, 15), (21, 16), (22, 17), (23, 18), (23, 19), (24, 20), (24, 21), (23, 22), (23, 23), (22, 24), (22, 25), (21, 26), (21, 27)):
        p.set(x, y, INK)
        p.set(x + 1, y, INK)
    # what the right side wrote about the left side
    for i in range(7):
        y = 12 + i * 2
        if i != 3:
            p.hline(29 + i % 2, 33 + int(hash2(i, 1, 1) * 8), y, P.BONE[4])
    # what the left side thinks of that
    for (x, y) in ((8, 14), (9, 13), (10, 13), (11, 14), (9, 16), (10, 16), (9, 18), (10, 19), (11, 18), (12, 16), (7, 16)):
        p.set(x, y, P.EMBER[4])
    return finish(p), 23, base + 2


def name_wall(whole=False):
    """The clan's names, one to a stone. One of them has its back to you."""
    p = Pix(62, 50)
    base = 47
    for r in range(4):
        for c in range(5):
            x0, y0 = 3 + c * 11 + (r % 2) * 2, 5 + r * 11
            turned = (r, c) == (1, 3) and not whole
            for y in range(10):
                for x in range(10):
                    k = 2.6 - x / 14.0 + (0.9 if y == 0 or x == 0 else -1.0 if y == 9 or x == 9 else 0) + (hash2(c, r, 5) - 0.5) * 0.7
                    p.set(x0 + x, y0 + y, tone(ramp("2a1c22", "46303a", "6a4c50", "927068", "bc9a88"), k - (0.8 if turned else 0)))
            if not turned:
                p.hline(x0 + 2, x0 + 4 + int(hash2(r, c, 7) * 4), y0 + 4, P.EMBER[4])
                p.hline(x0 + 2, x0 + 3 + int(hash2(c, r, 9) * 3), y0 + 6, P.EMBER[3])
            if whole and (r, c) == (1, 3):
                # the newest hand on the oldest stone: this one has been polished
                p.rect(x0 + 1, y0 + 1, 8, 8, P.EMBER[2])
                p.hline(x0 + 2, x0 + 7, y0 + 3, P.EMBER[5])
                p.hline(x0 + 2, x0 + 6, y0 + 5, P.EMBER[5])
                p.hline(x0 + 2, x0 + 7, y0 + 7, P.EMBER[4])
    return finish(p), 31, base + 2


def candle_stall(f):
    """Candles by the dozen, dipped, twisted and one shaped like a bee, under a honey-coloured awning."""
    p = Pix(52, 48)
    base = 46
    for x in (4, 45):
        post(p, x, 10, base, 3)
    colours = (WAX, ramp("7a2a3a", "a84a4a", "d87a5a", "f0a880", "ffd8b0"), ramp("2a4a5a", "3f7480", "6aa8a8", "a8d8cc", "e0f8ec"), P.SILK)
    # a step at the back for the tall ones
    for y in range(24, 31):
        p.hline(6, 45, y, P.WOOD[3 if y == 24 else 1])
    for i in range(9):
        x = 8 + i * 4
        c = colours[(i * 3) % 4]
        top = 17 + (i * 5) % 4
        for y in range(top, 24):
            p.set(x, y, c[3 if y < top + 2 else 2])
            p.set(x + 1, y, c[1])
        p.set(x, top - 1, INK)
        if i in (2, 6):
            T.flame(p, x, top - 1, 1, 3, (f + i) % 4)
    for i in range(7):
        x = 7 + i * 6
        c = colours[(i * 5 + 1) % 4]
        for y in range(26, 31):
            for d in range(3):
                p.set(x + d, y, c[(3, 2, 1)[d]])
        p.hline(x, x + 2, 26, c[4])
        p.set(x + 1, 25, INK)
    for y in range(31, base):
        for x in range(2, 50):
            k = 2.6 - (1.2 if (x - 2) % 8 == 7 else 0) - (x - 26) / 60.0 - (0.5 if y > base - 3 else 0)
            p.set(x, y, tone(P.WOOD, k))
    p.hline(1, 50, 30, P.WOOD[4])
    p.hline(1, 50, 31, P.WOOD[3])
    p.hline(1, 50, 32, P.WOOD[0])
    # the sign on the front: a bee, drawn by somebody who likes bees
    for y in range(35, 43):
        for x in range(19, 33):
            p.set(x, y, P.WOOD[4 if y == 35 else 3])
    p.ellipse(26, 39, 4, 2.6, WAX[3])
    for x in (24, 27):
        p.vline(x, 37, 41, INK)
    p.set(29, 38, INK)
    p.ellipse(25, 36.4, 1.8, 1.2, PAPER[4])
    # awning
    a, b = WAX, ramp("7a4a14", "b06a1e", "dc9430", "f4bc58", "ffe09a")
    for y in range(2, 14):
        inset = max(0, (6 - (y - 2)) // 3)
        for x in range(inset, 52 - inset):
            r = a if ((x + 1) // 5) % 2 else b
            p.set(x, y, tone(r, (3.9 if r is a else 2.9) - (y - 2) * 0.09 - (x - 26) / 60.0))
    for x in range(0, 52):
        r = a if ((x + 1) // 5) % 2 else b
        for k in range(1 + (0, 1, 2, 1, 0)[(x + 1) % 5] + 1):
            p.set(x, 13 + k, tone(r, 3.0 if r is a else 2.2))
    p.hline(2, 49, 1, P.WOOD[3])
    return finish(p), 25, base + 1


def lamp_cold():
    """A street lamp nobody has got round to for forty years."""
    img, ox, oy = T.lamp(0)
    p = img if isinstance(img, Pix) else None
    q = Pix(p.w, p.h) if p is not None else Pix(*img.size)
    src = img.img if hasattr(img, "img") else img
    glass = ramp("141a30", "1e2844", "2c3a5c", "46587c")
    # the lantern box sits inside the outline; everything warm in it goes dark
    for y in range(src.size[1]):
        for x in range(src.size[0]):
            c = src.getpixel((x, y))
            if c[3] and c[0] > 150 and c[0] > c[2] + 40:
                c = glass[3 if (x + y) % 7 == 0 else 2 if y % 5 == 0 else 1]
            q.img.putpixel((x, y), tuple(c))
    return q, ox, oy


def straw_friend():
    """Not much of a scarecrow: two sticks, a bundle of straw, and a face somebody was in a hurry about."""
    p = Pix(24, 28)
    cx = 11
    post(p, cx, 12, 26, 2)
    p.hline(3, 20, 15, P.WOOD[3])
    p.hline(3, 20, 16, P.WOOD[1])
    for y in range(12, 22):
        half = 3.4 + (y - 12) * 0.22
        for x in range(int(cx - half), int(cx + half) + 1):
            p.set(x, y, tone(THATCH, 3.6 - (x - cx) / half * 1.1 - (0.9 if (x + y // 3) % 3 == 0 else 0)))
    p.hline(cx - 4, cx + 4, 17, P.RED[2])
    p.hline(cx - 4, cx + 3, 16, P.RED[3])
    for s in (-1, 1):
        for (dx, dy) in ((7, 13), (8, 14), (8, 16), (9, 15), (7, 17), (9, 17)):
            p.set(cx + s * dx, dy, THATCH[4 if s < 0 else 3])
    for x in range(cx - 5, cx + 6):
        if hash2(x, 5, 3) > 0.3:
            p.set(x, 22, THATCH[4 if x < cx else 3])
            p.set(x, 23, THATCH[3]) if x % 2 else None
    p.ellipse(cx + 0.5, 7.5, 4.4, 4.2, P.SAND[2])
    p.ellipse(cx - 0.3, 6.7, 3.2, 3.0, P.SAND[3])
    p.set(cx - 2, 7, INK)
    p.set(cx + 2, 6, INK)
    p.hline(cx - 1, cx + 2, 9, P.WOOD[1])
    p.set(cx + 3, 8, P.WOOD[1])
    for (x, y) in ((cx - 2, 2), (cx, 1), (cx + 2, 2), (cx + 1, 1), (cx - 1, 2), (cx - 3, 3), (cx + 3, 3)):
        p.set(x, y, THATCH[4])
        p.set(x, y + 1, THATCH[3])
    return finish(p), cx, 26


def shoebox():
    """A box full of letters: the lid's leaning on it, and a goose feather keeps the place."""
    p = Pix(26, 24)
    card = [rgba("6a4426"), rgba("8f5f36"), rgba("b58150"), rgba("d4a470"), rgba("ecc793")]
    # the lid, leaning on the far side
    for y in range(9, 21):
        for x in range(19, 23):
            p.set(x + (20 - y) // 5, y, tone(card, 2.2 - (x - 19) * 0.4))
    # letters, standing in a row, not quite straight
    for (i, (x, top, c)) in enumerate(((5, 7, "fffaec"), (7, 5, "f2e6c8"), (9, 8, "ffeaa6"), (11, 6, "dcefF8"), (13, 7, "fffaec"), (15, 5, "e6eaf8"))):
        p.rect(x, top, 3, 12, rgba(c))
        p.vline(x + 2, top + 1, 13, rgba("b8a888"))
        p.hline(x, x + 1, top, rgba("ffffff"))
        if i in (1, 4):
            p.set(x, top + 2, rgba("d23a4a"))
            p.set(x + 1, top + 2, rgba("d23a4a"))
    # the feather
    for k in range(8):
        p.set(17 + k // 3, 10 - k, rgba("ffffff"))
        p.set(18 + k // 3, 10 - k, rgba("cfd4e4"))
    # the box itself, with a label
    p.rect(3, 13, 17, 8, card[2])
    p.hline(3, 19, 13, card[4])
    p.hline(3, 19, 20, card[0])
    p.vline(19, 14, 20, card[1])
    p.rect(8, 15, 7, 4, rgba("fffaec"))
    p.hline(9, 13, 16, rgba("6a5a78"))
    p.hline(9, 12, 18, rgba("6a5a78"))
    return finish(p), 12, 21


def flower_row():
    """What bees dream about, in a row."""
    p = Pix(52, 26)
    for y in range(14, 23):
        for x in range(3, 49):
            p.set(x, y, tone(P.EARTH, 1.9 - (y - 14) * 0.1 + (0.7 if hash2(x, y, 5) > 0.8 else 0)))
    for y in range(13, 25):
        p.set(2, y, P.WOOD[3])
        p.set(49, y, P.WOOD[1])
    p.hline(2, 49, 13, P.WOOD[2])
    p.hline(2, 49, 23, P.WOOD[4])
    p.hline(2, 49, 24, P.WOOD[2])
    lavender = ramp("4a2a7a", "7048a8", "9a74d0", "c8a8f0")
    kinds = (lavender, ramp("a86a14", "dc9a24", "f8c84c", "fff0a0"), ramp("8a2a5a", "c04a80", "e880a8", "ffc4d8"), ramp("7a8ab0", "b0bcd8", "dce4f4", "ffffff"))
    for i in range(11):
        x = 6 + i * 4
        c = kinds[(i * 3) % 4]
        top = 3 + int(hash2(i, 3, 9) * 4)
        for y in range(top + 3, 20):
            p.set(x, y, P.GRASS[3 if y % 2 else 2])
        for (dx, dy) in ((-1, 16), (1, 14), (-2, 15), (1, 18), (2, 17)):
            p.set(x + dx, dy, P.GRASS[4 if dx < 0 else 3])
        if c is lavender:
            for y in range(top, top + 7):
                p.set(x, y, c[3 if y < top + 2 else 2])
                p.set(x + (y % 2) * 2 - 1, y, c[1 if y % 2 else 2])
        else:
            p.ellipse(x + 0.5, top + 2, 2.2, 1.9, c[1])
            p.ellipse(x + 0.2, top + 1.6, 1.4, 1.2, c[2])
            p.set(x, top + 1, c[3])
    return finish(p), 25, 24


# what a place looks like that nobody has thought of for a thousand years
GREYED = ("lantern_cold", "hive_house_a", "hive_house_b", "hive_house_c", "wickery", "wick_rack", "wax_vat", "washing_line", "hive_row", "tree_fruit", "tree_birch", "tree_oak",
          "bush_berry", "bush", "fence_h", "fence_v", "fence_post", "lamp", "crate", "barrel", "well", "cart", "bench", "flowers_a", "flowers_b", "flowers_c", "pebbles", "notice_board",
          "grass_tuft", "beehive", "garden_bed", "rock_s", "sign", "candle_stall", "flower_row", "stump", "sack_pile", "haybale", "pot_plant", "mushroom_s",
          "fern", "log",
          # and what goes pale down in Prismdeep and under the grey moon
          "crystal_violet", "crystal_l", "crystal_s", "tree_crystal", "mushroom_glow")


def made():
    return {"letterbox": letterbox(), "letter_office": letter_office(), "anvil_plaque": anvil_plaque(), "court_clean": step_clean(),
            "crypt_window": crypt_window(), "hive_house_a": hive_house(P.TEAL, 1), "hive_house_b": hive_house(P.RED, 2, True),
            "hive_house_c": hive_house(POST_BLUE, 3), "wickery": wickery(), "hive_row": hive_row(), "lantern_cold": lantern_cold(),
            "lone_gate": lone_gate(), "white_sign": white_sign(), "mooring_post": mooring_post(), "friday_crate": friday_crate(),
            "memory_sapling": memory_sapling(), "tree_memory": tree_memory(), "picnic": picnic(), "easel": easel(False), "easel_done": easel(True),
            "oak_door": oak_door(), "wall_painting": wall_painting(), "second_throne": second_throne(), "name_wall": name_wall(),
            "name_wall_whole": name_wall(True), "dwarf_chair": dwarf_chair(), "old_wall": old_wall(), "flower_row": flower_row(), "lamp_cold": lamp_cold(), "straw_friend": straw_friend(), "shoebox": shoebox()}


def animated():
    return {"loose_letter": loose_letter, "field_gate": field_gate, "court_cups": step_cups, "court_gifts": step_gifts, "wick_rack": wick_rack,
            "wax_vat": wax_vat, "candle_stall": candle_stall, "washing_line": washing_line, "ferry": ferry, "nine_lanterns": nine_lanterns}


def greyed(sprites):
    """Every picture of these things once more without its colours, standing still."""
    from sagafolk import grey
    for name in GREYED:
        img, ox, oy = sprites["p." + name]
        sprites["p.%s.grey" % name] = (grey(img), ox, oy)
