"""Things that were never alive until tonight: lamps that have got up and walked, candle ends, a quill in its inkwell,
a question that nobody asked. And the soft ones without a bone in them: worms, eels, leeches and jellyfish.

Everybody looks to the right. Poses: 0 and 1 are two beats of standing about, "wind" is the breath before an attack,
"act" the attack itself.
"""
import math

import numpy as np

from clay import Clay, Mini
from px import Pix, rgba
import palette as P

INK = P.INK
W = P.WHITE


def pal(*h):
    return [rgba(x) for x in h]


# --- lamps ----------------------------------------------------------------------------------------------------------

GLASS = pal("8a3a12", "c86a1c", "ee9c30", "fcc452", "ffe48c", "fffbe0")
IRON = pal("14121c", "26232f", "3c3848", "585366", "7e788e", "b0aac0")
BRASS = pal("2c1c10", "523618", "7e5826", "ac823c", "d6ae5c", "f4dc98")


def _pane(p, x0, y0, w, h, bright, hot=None):
    """A lit pane: brightest where the flame is, and that is a little below the middle."""
    hx, hy = hot or (x0 + w / 2.0 - 0.5, y0 + h * 0.6)
    for y in range(h):
        for x in range(w):
            d = math.hypot((x0 + x - hx) / (w * 0.62), (y0 + y - hy) / (h * 0.62))
            k = max(0.0, min(5.0, bright - d * 2.6))
            i = int(round(k))
            p.set(x0 + x, y0 + y, GLASS[i])


def lampwisp(pose):
    """A lantern nobody is holding. It has a face behind the glass and a tail of light where the hand should be."""
    p = Pix(20, 28)
    bob = {0: 0, 1: -1, "wind": 1, "act": -1}[pose]
    y = 2 + bob
    bright = {0: 4.4, 1: 4.8, "wind": 6.4, "act": 5.6}[pose]
    # ring, cap, body, foot
    for (dx, dy) in ((9, 0), (10, 0), (8, 1), (11, 1), (8, 2), (11, 2)):
        p.set(dx, y + dy, IRON[4] if dx < 10 else IRON[3])
    for (row, a, b, k) in ((3, 8, 11, 4), (4, 6, 13, 3), (5, 5, 14, 2)):
        for x in range(a, b + 1):
            p.set(x, y + row, IRON[max(0, min(5, k + (1 if x < 9 else -1 if x > 12 else 0)))])
    _pane(p, 5, y + 6, 10, 10, bright)
    for yy in range(6, 16):
        p.set(5, y + yy, IRON[3])
        p.set(14, y + yy, IRON[1])
    p.set(6, y + 7, rgba("fffbe8"))
    p.set(6, y + 8, rgba("fffbe8"))
    for (row, a, b, k) in ((16, 5, 14, 4), (17, 6, 13, 2)):
        for x in range(a, b + 1):
            p.set(x, y + row, IRON[max(0, min(5, k - (1 if x > 11 else 0)))])
    # the face: friendly on some evenings
    cross = pose in ("wind", "act")
    for ex in (7, 11):
        p.set(ex, y + 10, INK)
        p.set(ex + 1, y + 10, INK)
        p.set(ex + (0 if ex < 9 else 1), y + (9 if not cross else 11), INK)
    mouth = (8, 9, 10, 11)
    for x in mouth:
        p.set(x, y + 13, rgba("5a1c0c"))
    if pose == "act":
        for x in (8, 9, 10, 11):
            p.set(x, y + 14, rgba("a03414"))
    else:
        p.set(7, y + 12, rgba("5a1c0c"))
        p.set(12, y + 12, rgba("5a1c0c"))
    p.outline(INK)
    # its tail: three drops of light, one behind the other
    sway = {0: 0, 1: 1, "wind": 0, "act": -1}[pose]
    for k, (dx, dy, c) in enumerate(((9, 19, 4), (10, 19, 5), (9, 20, 4), (10, 20, 4), (9 + sway, 21, 3), (10 + sway, 22, 3), (9 + sway * 2, 23, 2))):
        p.set(dx, y + dy, GLASS[c])
    for (dx, dy) in ((6 - sway, 19), (13 + sway, 20)):
        p.set(dx, y + dy, GLASS[3])
    return p


def _head(c, cx, top, ramp, wide=5.4):
    """The iron of a street lamp: a pointed cap over four posts, and a collar underneath. Returns where the glass goes."""
    c.limb([(cx, top - 1.4, 0.9), (cx, top + 0.6, 0.9)], ramp, z=6, mid=3.6, part=60)
    c.slab([(cx - 1.4, top + 0.6), (cx + 1.4, top + 0.6), (cx + wide + 1.6, top + 4.2), (cx - wide - 1.6, top + 4.2)], ramp, z=5, mid=3.4, across=2.4, part=61)
    c.slab([(cx - wide - 1.8, top + 4.0), (cx + wide + 1.8, top + 4.0), (cx + wide + 1.8, top + 5.4), (cx - wide - 1.8, top + 5.4)], ramp, z=5.2, mid=4.2, across=2.4, part=62)
    c.slab([(cx - wide, top + 5), (cx + wide, top + 5), (cx + wide - 1.4, top + 13.6), (cx - wide + 1.4, top + 13.6)], ramp, z=4, mid=1.6, across=1.2, part=63)
    c.slab([(cx - wide + 0.8, top + 13), (cx + wide - 0.8, top + 13), (cx + wide - 2.4, top + 15.4), (cx - wide + 2.4, top + 15.4)], ramp, z=4.4, mid=3.4, across=2.0, part=64)


def _glass(p, cx, top, wide, bright):
    for row in range(8):
        half = wide - 1.5 - row * 0.17
        a, b = int(round(cx - half)), int(round(cx + half)) - 1
        for x in range(a, b + 1):
            d = math.hypot((x + 0.5 - cx) / 4.6, (row - 4.6) / 5.2)
            k = max(0, min(5, int(round(bright - d * 2.8))))
            p.set(x, int(top + 5.5) + row, GLASS[k])
    p.set(int(cx - wide + 2), int(top + 6.5), rgba("fffbe8"))
    p.set(int(cx - wide + 2), int(top + 7.5), rgba("fffbe8"))


def lamppost(pose):
    """It has stood on the corner for eighty years. Tonight it has had enough of the corner."""
    c = Clay(36, 44)
    act, wind = pose == "act", pose == "wind"
    lean = {0: 0.0, 1: 0.8, "wind": -2.0, "act": 3.4}[pose]
    step = 1.6 if pose == 1 else 0
    cx, g = 18.0, 42.0
    top = 1.8 + (1 if act else 0)
    hx = cx + lean
    # two feet of cast iron, each one a claw
    for s in (-1, 1):
        lift = step if s > 0 else 0
        c.limb([(cx + s * 1.4, g - 8, 1.8), (cx + s * 3.4, g - 4 - lift, 1.9), (cx + s * 4.0, g - 1.4 - lift, 2.0)], IRON, z=2 + s, mid=2.8, part=10 + s)
        c.limb([(cx + s * 3.0, g - 1.0 - lift, 1.4), (cx + s * 4.6 + 2.2, g - 1.0 - lift, 1.2)], IRON, z=4 + s, mid=3.0, part=10 + s)
    c.limb([(cx, g - 7, 3.0), (cx, g - 9.6, 2.4)], IRON, z=4, mid=3.0, part=1)
    c.limb([(cx, g - 9, 1.7), (cx + lean * 0.3, 27, 1.5), (hx, top + 16, 1.5)], IRON, z=4, mid=2.9, part=2)
    for t in (0.18, 0.62):
        x, y = cx + lean * t, (g - 10) + (top + 16 - g + 10) * t
        c.ball(x, y, 2.6, 1.3, IRON, z=6, mid=3.4, part=3 + int(t * 10))
    # arms like the scrolls it used to have
    for s in (-1, 1):
        sy = top + 19
        if act:
            hand = (hx + (9.5 if s > 0 else -7.5), sy + (5.5 if s > 0 else 0.5))
            mid = (hx + (6.5 if s > 0 else -5.0), sy - 1.0)
        elif wind:
            hand = (hx + (9.0 if s > 0 else -8.0), sy - (8.0 if s > 0 else -2.0))
            mid = (hx + s * 7.0, sy - 0.5)
        else:
            hand = (hx + s * 8.6, sy + 5.0 + (1 if (pose == 1) == (s > 0) else 0))
            mid = (hx + s * 6.4, sy + 0.4)
        c.limb([(hx + s * 1.0, sy, 1.0), mid + (0.9,), hand + (0.8,)], IRON, z=3 + s, mid=3.0, part=20 + s)
        c.ball(hand[0], hand[1], 1.6, 1.6, IRON, z=5 + s, mid=3.2, part=22 + s)
        c.limb([(hand[0], hand[1], 0.8), (hand[0] + 1.6, hand[1] + 2.0, 0.5)], IRON, z=5.4 + s, mid=3.0, part=22 + s)
    _head(c, hx, top, IRON)
    p = c.done(line=0.5)
    _glass(p, hx, top, 5.4, {0: 4.7, 1: 5.0, "wind": 6.6, "act": 5.8}[pose])
    # and a face, because somebody has to say it
    ix, iy = int(round(hx)), int(top + 5.5)
    for (a, b) in ((-3, -2), (1, 2)):
        p.set(ix + a, iy + 3, INK)
        p.set(ix + b, iy + 3, INK)
        p.set(ix + (b if a < 0 else a), iy + 2 + (1 if wind else 0), INK)
        p.set(ix + (a if a < 0 else b), iy + 1, rgba("7a3a10"))
        p.set(ix + (b if a < 0 else a), iy + 2, INK)
    for x in range(-2, 2):
        p.set(ix + x, iy + 6, rgba("4a180c"))
        if act:
            p.set(ix + x, iy + 5, rgba("a03414"))
    return p


def vigil_lamp(pose):
    """One of the lamps he left burning: brass, narrow, and very sure of itself."""
    c = Clay(24, 40)
    cx, g, top = 12.0, 38.0, 2.0
    c.slab([(cx - 5.4, g), (cx - 4.4, g - 2.6), (cx + 4.4, g - 2.6), (cx + 5.4, g)], BRASS, z=2, mid=2.6, across=1.8, part=1)
    c.slab([(cx - 3.6, g - 2.4), (cx - 2.4, g - 5.2), (cx + 2.4, g - 5.2), (cx + 3.6, g - 2.4)], BRASS, z=3, mid=3.4, across=1.8, part=2)
    c.limb([(cx, g - 5, 1.5), (cx, top + 16, 1.3)], BRASS, z=4, mid=3.0, part=3)
    for y in (g - 6.4, 24.0, top + 17.0):
        c.ball(cx, y, 2.4, 1.2, BRASS, z=6, mid=3.6, part=int(y))
    _head(c, cx, top, BRASS, 5.0)
    p = c.done(line=0.5)
    _glass(p, cx, top, 5.0, {0: 4.8, 1: 5.4, "wind": 7.0, "act": 7.6}[pose])
    fl = int(round(cx)) - 1
    tall = {0: 4, 1: 5, "wind": 5, "act": 6}[pose]
    for k in range(tall):
        p.set(fl, int(top + 12) - k, rgba("fffdf0"))
        if k < tall - 1:
            p.set(fl + 1, int(top + 12) - k, rgba("fffdf0"))
    return p


def wickling(pose):
    """The end of a candle, up and about. It drips when it is nervous."""
    p = Pix(18, 24)
    wax = pal("a88a62", "ceb488", "ecd9b2", "fdf2d8", "ffffff")
    hop = {0: 0, 1: -1, "wind": 1, "act": -2}[pose]
    squash = 1 if pose == "wind" else 0
    base = 20 + hop
    top = base - 9 + squash
    for y in range(top, base + 1):
        half = 3 + (1 if squash and y > top + 2 else 0)
        for x in range(9 - half, 9 + half):
            k = 3 - (x - 9 + half) * 0.42 + (1 if y == top else 0)
            p.set(x, y, wax[max(0, min(4, int(round(k))))])
    # wax that has run down and set
    for (x, a, b) in ((6, 0, 4), (8, 0, 2), (11, 0, 5)):
        for y in range(a, b):
            p.set(x, top + y, wax[4] if x < 9 else wax[2])
        p.set(x, top + b, wax[3] if x < 9 else wax[1])
    step = {0: 0, 1: 1, "wind": 0, "act": 1}[pose]
    foot = 21 + hop
    for x in (6 + step, 10 - step):
        p.set(x, foot, INK)
        p.set(x + 1, foot, INK)
    p.outline(INK)
    for x in (7, 10):
        p.set(x, top + 5, INK)
        p.set(x, top + 4, INK)
    p.set(8, top + 7, INK)
    p.set(9, top + 7, INK)
    if pose == "act":
        p.set(8, top + 8, INK)
        p.set(9, top + 8, INK)
    # the wick and its flame
    p.set(9, top - 1, INK)
    flame = {0: ["..3..", ".343.", ".354.", "..5.."], 1: ["...3.", "..34.", ".345.", ".355.", "..5.."], "wind": [".333.", "34543", ".454."],
             "act": ["..3..", "..3..", ".343.", ".3543", "34553", ".355.", "..5.."]}[pose]
    for yy, row in enumerate(flame):
        for xx, ch in enumerate(row):
            if ch != ".":
                p.set(7 + xx, top - 1 - len(flame) + yy, GLASS[int(ch)])
    return p


# --- pen and ink ----------------------------------------------------------------------------------------------------

def grim_quill(pose):
    """A black feather that stands in its inkwell and thinks of endings."""
    c = Clay(40, 57)
    act, wind = pose == "act", pose == "wind"
    lean = {0: 0.0, 1: 1.0, "wind": -4.0, "act": 7.0}[pose]
    glass = pal("0e0c20", "1c1a3a", "302c5c", "4e4a8c", "8480c4", "c8c8f4")
    vane = pal("0c0914", "1c1626", "322a42", "4e4464", "746a90", "a49cc0")
    bone = pal("8a7a96", "c4b8d0", "ece4f4", "ffffff")
    cx, g = 20.0, 54.0
    # the inkwell: a squat bottle of thick glass, and a brass collar
    c.slab([(cx - 7.6, g - 9), (cx + 7.6, g - 9), (cx + 9.4, g - 5), (cx + 9.0, g), (cx - 9.0, g), (cx - 9.4, g - 5)], glass, z=4, mid=2.0, across=1.4, down=1.6, part=1)
    c.slab([(cx - 5.6, g - 12), (cx + 5.6, g - 12), (cx + 7.6, g - 9), (cx - 7.6, g - 9)], glass, z=4, mid=3.4, across=1.6, part=2)
    c.limb([(cx - 4.6, g - 12.4, 1.2), (cx + 4.6, g - 12.4, 1.2)], P.GOLD, z=5, mid=2.4, part=3)
    # the shaft, bending, with the vane on both sides of it: barbs that all point up and out
    pts = []
    for k in range(11):
        t = k / 10.0
        pts.append((cx + lean * t * t, g - 12 - t * 31.0))
    for k in range(2, 11):
        x, y = pts[k]
        t = k / 10.0
        wide = 6.6 * math.sin(min(1.0, (t - 0.1) * 1.12) * math.pi) ** 0.6 + 0.8
        for s in (-1, 1):
            c.limb([(x, y + 1.4, 1.7), (x + s * wide * 0.62, y - 1.0, 1.5), (x + s * wide, y - 4.4, 0.7)], vane, z=2 - k * 0.1 + (0.3 if s < 0 else 0), mid=2.8 if s < 0 else 2.0, part=20 + k * 2 + (s > 0))
    c.limb([(q[0], q[1], 0.75) for q in pts] + [(pts[-1][0] + lean * 0.12, pts[-1][1] - 3, 0.5)], bone, z=6, mid=2.0, part=50)
    p = c.done(line=0.42)
    # a label nobody can read, a glint on the glass, and ink over the rim
    for (dx, dy) in ((-7, -7), (-7, -6), (-6, -7)):
        p.set(int(cx + dx), int(g + dy), rgba("c8c8f4"))
    for dy in range(4):
        p.set(int(cx + 5), int(g - 9 + dy), glass[0])
    p.set(int(cx + 4), int(g - 9), glass[0])
    ex, ey = pts[7]
    for s in (-1, 1):
        x = int(round(ex + s * 3.0 - 0.5))
        y = int(ey - 1)
        p.set(x, y, P.RED[4])
        p.set(x + (1 if s < 0 else -1), y, W if act or wind else rgba("ffb48a"))
        p.set(x, y - 1, vane[0])
        p.set(x + (1 if s < 0 else -1), y - 1, vane[0])
        p.set(x - (1 if s < 0 else -1), y - 2, vane[0])
    if act:
        for (dx, dy) in ((9, -14), (11, -16), (12, -13), (14, -15), (10, -11), (15, -12)):
            p.set(int(cx + dx), int(g + dy), glass[1])
            p.set(int(cx + dx) + 1, int(g + dy), glass[2])
    return p


def what_if(pose):
    """It starts small, and then it stands up."""
    c = Mini(28, 38, 0.88)
    act, wind = pose == "act", pose == "wind"
    lean = {0: 0.0, 1: 0.9, "wind": -1.6, "act": 3.2}[pose]
    r = pal("120e1c", "262038", "423a5e", "665c88", "948ab8", "c8c0e4")
    cx, g = 14.0, 35.4
    pts = []
    for k in range(13):
        a = -math.pi * 1.02 + k / 12.0 * math.pi * 1.52
        pts.append((cx + lean + math.cos(a) * 6.4, 11.5 + math.sin(a) * 6.4 * (0.94 if wind else 1.0), 2.5 + 0.5 * math.sin(k / 12.0 * math.pi)))
    pts += [(cx + lean * 0.6 + 0.4, 19.6, 2.5), (cx + lean * 0.3, 24.6, 1.9)]
    c.limb(pts, r, z=2, mid=2.9, shine=0.3, part=1)
    hop = -2.0 if pose == 1 else -3.4 if act else 0
    c.ball(cx + lean * 0.1, g - 3.2 + hop, 3.0, 2.8, r, z=2, mid=2.9, shine=0.3, part=2)
    p = c.done(line=0.4, outline=INK)
    ex, ey = c.px(cx + lean), c.px(5.6)
    for dx in (-2, 2):
        p.set(ex + dx, ey + 1, rgba("ffd0e8") if wind or act else rgba("ff8a7a"))
        p.set(ex + dx, ey, rgba("ff5a5a"))
        p.set(ex + dx + (1 if dx < 0 else -1), ey, rgba("5a1c34"))
    # rings of light round the dot when it has made up its mind
    if act:
        for (dx, dy) in ((-6, 0), (6, 0), (-5, -3), (5, -3), (-5, 3), (5, 3)):
            p.set(c.px(cx) + dx, c.px(g - 3 + hop) + dy, rgba("948ab8"))
    return p


# --- without a bone in them -----------------------------------------------------------------------------------------

EELS = {
    # skin from dark to light, belly, fins, how thick
    "mireleech": (pal("20141e", "3c2836", "5e4252", "866274", "b08c9c"), pal("5e4252", "8a6a72", "b89a98", "d8c0b4"), None, 1.12),
    "gulf_eel": (pal("06181c", "0e3234", "1c5450", "3a7e70", "72b49a"), pal("3a7e70", "7ab49a", "b8dcc0", "e4f4dc"), pal("0e3234", "2a8a80", "5cd0b4", "b0f4dc"), 1.0),
    "lantern_eel": (pal("0c1e3e", "173c6c", "2a669e", "4e98cc", "8cccec"), pal("4e98cc", "94ccea", "ccecf8", "f4fdff"), pal("173c6c", "3a7ec0", "7cc4f0", "d0f4ff"), 0.96),
}


def eel(kind, pose):
    """A long wave with a mouth at one end. The leech has no fins and is ruder about it."""
    skin, belly, fin, fat = EELS[kind]
    c = Mini(56, 40, 0.86)
    act, wind = pose == "act", pose == "wind"
    ph = {0: 0.0, 1: 2.0, "wind": 0.8, "act": 3.4}[pose]
    g = 24.0
    n = 19
    pts = []
    for k in range(n):
        t = k / (n - 1.0)
        x = 10 + t * (31.0 if not wind else 26.0) + (2 if act else 0)
        y = g + math.sin(t * 6.2 + ph) * 4.2 * (1 - 0.42 * t) - (5.5 * max(0.0, t - 0.55) / 0.45 if wind else 0) + (1.5 * max(0.0, t - 0.7) / 0.3 if act else 0)
        r = fat * (0.9 + 2.7 * min(1.0, t * 1.9) ** 0.8)
        pts.append((x, y, r))
    if fin:
        # one long fin down the back, and a paddle at the end
        for k in range(2, n - 4):
            x, y, r = pts[k]
            tall = r + 2.6 + 0.8 * math.sin(k * 1.7)
            c.slab([(x - 1.2, y - r * 0.5), (x - 1.8, y - tall), (x + 1.4, y - tall + 0.5), (x + 1.6, y - r * 0.5)], fin, z=-1, mid=2.6 - (k % 2) * 0.7, part=5)
        x, y, r = pts[0]
        c.slab([(x + 2.4, y), (x - 3.6, y - 4.2), (x - 2.2, y), (x - 3.8, y + 3.6)], fin, z=-1, mid=2.4, part=6)
        x, y, r = pts[-4]
        c.slab([(x, y + 1.0), (x - 4.2, y + 5.2), (x - 0.4, y + 5.6), (x + 1.6, y + 2.0)], fin, z=6, mid=2.6, down=0.8, part=7)
    if kind == "mireleech":
        look = lambda x, y: np.where(np.floor(x) % 3 == 0, -0.9, 0.12)
    elif kind == "gulf_eel":
        look = lambda x, y: np.where(np.floor(x + np.floor(y) * 0.5) % 6 < 1.6, -1.0, 0.1)
    else:
        look = None
    c.limb(pts, skin, z=0, mid=2.5, look=look, part=1)
    c.limb([(x, y + r * 0.62, max(0.6, r * 0.44)) for (x, y, r) in pts[3:]], belly, z=2.2, mid=2.0, part=2)
    hx, hy, r = pts[-1]
    if kind == "mireleech":
        c.limb([(hx - 1, hy, r), (hx + 2.4, hy + 0.4, r * 0.86)], skin, z=1, mid=2.7, part=3)
        c.ball(hx + 4.2, hy + 0.6, 1.9, r * 0.82, belly, z=5, rz=1, mid=2.0, part=4)
    else:
        c.limb([(hx + 0.6, hy + 1.8, 1.7), (hx + 5.4, hy + (4.2 if act else 2.4), 0.9)], belly, z=1, mid=1.6, part=3)
        c.limb([(hx - 1.0, hy, r), (hx + 2.6, hy - 0.2, r * 0.8), (hx + 6.0, hy + 0.4, 1.3)], skin, z=3, mid=2.9, part=4)
        c.slab([(hx - 2.6, hy - 1.6), (hx - 1.6, hy - 1.8), (hx - 2.0, hy + 2.2), (hx - 3.0, hy + 2.0)], skin, z=7, mid=0.6, part=8)
    lure = None
    if kind == "lantern_eel":
        lure = (hx + 7.0, hy - 5.6 + (0.8 if pose == 1 else 0))
        c.limb([(hx + 0.4, hy - 2.4, 0.8), (hx + 2.4, hy - 7.2, 0.6), (hx + 5.6, hy - 7.8, 0.55), (lure[0], lure[1], 0.55)], skin, z=6, mid=2.2, part=9)
    p = c.done(line=0.42)
    ix, iy = c.px(hx), c.px(hy)
    if kind == "mireleech":
        for (dx, dy) in ((3, -1), (3, 0), (3, 1), (4, 0), (4, 1), (4, -1)):
            p.set(ix + dx, iy + dy + 1, rgba("4a1626") if dx == 3 else rgba("7a2a3c"))
        for (dx, dy) in ((4, -2), (4, 2), (2, 0)) if act else ((4, -1), (4, 2)):
            p.set(ix + dx, iy + dy + 1, W)
        p.set(ix - 1, iy - 2, W)
        p.set(ix, iy - 2, INK)
        return p
    p.set(ix + 1, iy - 2, P.LANTERN[5] if kind == "gulf_eel" else W)
    p.set(ix + 2, iy - 2, INK)
    p.set(ix + 1, iy - 3, skin[0])
    p.set(ix + 2, iy - 3, skin[0])
    for k in range(3, 6):
        p.set(ix + k, iy + (2 if act else 1) + (1 if act and k > 4 else 0), rgba("6a1c34"))
    for k in (3, 5):
        p.set(ix + k, iy + (1 if act else 1), W if act or kind == "gulf_eel" else skin[0])
    if kind == "lantern_eel":
        for k in range(3, n - 3, 3):
            x, y, r = pts[k]
            p.set(c.px(x), c.px(y), rgba("d8fcff"))
        lx, ly = c.px(lure[0]), c.px(lure[1]) + 1
        for (dx, dy, col) in ((0, 0, "fffdf0"), (1, 0, "ffe48c"), (0, 1, "ffe48c"), (1, 1, "f6b93b"), (-1, 0, "ffe48c"), (0, -1, "ffe48c"), (-1, 1, "f6b93b"), (1, -1, "ffe48c"), (0, 2, "d9862a")):
            p.set(lx + dx, ly + dy, rgba(col))
        for (dx, dy) in ((-2, 0), (2, 0), (2, 1), (-2, 1), (-1, -1), (0, -2), (1, -2), (-1, 2), (1, 2), (0, 3)):
            if p.get(lx + dx, ly + dy)[3] == 0:
                p.set(lx + dx, ly + dy, INK)
    return p


def gutworm(pose):
    """It lives in there. It would like to know what you are doing in there."""
    c = Mini(36, 42, 0.92)
    act, wind = pose == "act", pose == "wind"
    r = pal("4a1626", "7c2c3e", "b0505e", "dc8286", "f8b8b0", "ffe0d4")
    rear = {0: 0.0, 1: 0.9, "wind": -3.4, "act": 6.0}[pose]
    g = 38.0
    pts = []
    for k in range(11):
        t = k / 10.0
        x = 16 + math.sin(t * 3.6 + (0.5 if pose == 1 else 0)) * 3.4 * (1 - t * 0.5) + rear * t * t
        y = g - 3.4 - t * (24.0 if not act else 20.0)
        pts.append((x, y, 4.6 - t * 1.0))
    # it lies in a coil at the bottom and stands up out of it
    c.limb([(10, g - 2.2, 2.4), (15, g - 2.0, 3.4), (21, g - 2.4, 3.0), (25, g - 3.2, 1.8), (27.6, g - 5.4, 0.9)], r, z=-2, mid=2.3, look=lambda x, y: np.where(np.floor(x) % 4 == 0, -1.0, 0.1), part=1)
    c.limb(pts, r, z=0, mid=2.7, look=lambda x, y: np.where(np.floor(y + x * 0.2) % 4 == 0, -1.1, np.where(np.floor(y + x * 0.2) % 4 == 1, 0.5, 0)), part=2)
    hx, hy, _ = pts[-1]
    c.ball(hx + 0.4, hy - 1.4, 4.9, 4.6, r, z=4, mid=3.0, part=3)
    c.ball(hx + 3.2, hy - 1.0, 3.0, 3.6, r, z=7, rz=1.0, mid=3.4, part=4)
    p = c.done(line=0.45)
    mx, my = c.px(hx + 3.6), c.px(hy - 1.0)
    # a round mouth with teeth all the way round it
    for dy in range(-3, 4):
        for dx in range(-2, 3):
            q = (dx / 2.2) ** 2 + (dy / 2.9) ** 2
            if q <= 1:
                p.set(mx + dx, my + dy, rgba("2a0814") if q < 0.45 else rgba("7a1c30"))
    for (dx, dy) in ((-1, -2), (1, -2), (-1, 2), (1, 2)) if not act else ((0, -3), (-2, -1), (2, -1), (-2, 1), (2, 1), (0, 3), (-1, -2), (1, 2)):
        p.set(mx + dx, my + dy, W)
    for dx in (-3, -1):
        p.set(c.px(hx) + dx + 1, c.px(hy) - 4, INK)
        p.set(c.px(hx) + dx + 1, c.px(hy) - 5 + (0 if not wind else 1), W)
    return p


def dream_jelly(pose):
    """What a pillow turns into around three in the morning."""
    pulse = {0: 0.0, 1: 1.0, "wind": -1.0, "act": 2.0}[pose]
    c = Mini(36, 44, 0.84)
    r = pal("4c2c78", "7a4eae", "a87cd8", "d0aef2", "f0dcfc", "ffffff")
    pink = pal("7a3a78", "b464a4", "e49cc8", "fcd0e4", "ffffff")
    cx, cy = 18.0, 12.0 - pulse * 0.6
    wide, tall = 10.0 - pulse * 0.9, 8.0 + pulse * 0.8
    # tentacles: two thick frilly ones and four threads
    for k in range(5):
        x0 = cx - wide * 0.72 + k * wide * 0.36
        long = (15 if k % 2 else 18) + pulse * 1.5
        pts = []
        for i in range(8):
            t = i / 7.0
            pts.append((x0 + math.sin(t * 5.0 + k * 1.3 + pulse * 1.1) * 1.7 * (0.4 + t) + (4.0 * t if pose == "act" else 0), cy + 1.5 + t * long, (1.25 if k % 2 else 0.75) * (1 - t * 0.5)))
        c.limb(pts, pink if k % 2 else r, z=-2 - (k % 2), mid=3.0 - (0.6 if k % 2 else 0), look=(lambda x, y: np.where(np.floor(y) % 3 == 0, 0.8, -0.2)) if k % 2 else None, part=20 + k)
    c.cloth([(cy - tall, cx - 1.6, cx + 1.6), (cy - tall * 0.82, cx - wide * 0.56, cx + wide * 0.56), (cy - tall * 0.5, cx - wide * 0.86, cx + wide * 0.86), (cy, cx - wide, cx + wide), (cy + 1.6, cx - wide * 0.98, cx + wide * 0.98)],
            r, z=0, mid=3.0, gain=2.4, look=lambda x, y: np.clip((cy - y) / tall, 0, 1) * 1.3 - 0.4, hem=lambda x: 1.1 * np.abs(np.sin((x - cx) * 0.62)), part=1)
    for (dx, dy, q) in ((-4.6, -3.4, 1.5), (0.6, -5.4, 1.2), (4.8, -2.8, 1.3)):
        c.ball(cx + dx, cy + dy, q * 1.2, q, pink, z=9, rz=0.4, mid=2.6, part=5)
    p = c.done(line=0.32, outline=rgba("38205c"))
    ix, iy = c.px(cx), c.px(cy - 1)
    # asleep, until it is not
    if pose in ("wind", "act"):
        for dx in (-3, 2):
            p.set(ix + dx, iy, INK)
            p.set(ix + dx + 1, iy, W)
            p.set(ix + dx, iy + 1, INK)
            p.set(ix + dx + 1, iy + 1, INK)
    else:
        for dx in (-4, 2):
            p.set(ix + dx, iy, rgba("38205c"))
            p.set(ix + dx + 1, iy + 1, rgba("38205c"))
            p.set(ix + dx + 2, iy, rgba("38205c"))
    for dx in (-5, 5):
        p.set(ix + dx, iy + 2, rgba("f8a0c8"))
    p.set(c.px(cx - wide * 0.5), c.px(cy - tall * 0.6), W)
    p.set(c.px(cx - wide * 0.5) + 1, c.px(cy - tall * 0.6) - 1, W)
    return p


FOES = {
    "lampwisp": lampwisp, "old_lamppost": lamppost, "vigil_lamp": vigil_lamp, "wickling": wickling, "grim_quill": grim_quill, "what_if": what_if,
    "gutworm": gutworm, "dream_jelly": dream_jelly,
    "mireleech": lambda pose: eel("mireleech", pose), "gulf_eel": lambda pose: eel("gulf_eel", pose), "lantern_eel": lambda pose: eel("lantern_eel", pose),
}
