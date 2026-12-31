"""What grows low and what lies about: flowers, ferns, reeds, mushrooms, lily pads, leaves, pebbles and webs.
Nearly all of it comes in three shapes, because there is a lot of it: "fern~1" is a fern as well, and the game picks.
"""
import math

from px import Pix, hash2, mix, rgba
import palette as P

INK = P.INK


def ramp(*cols):
    return [rgba(c) for c in cols]


BLADE = ramp("1f4a38", "2c6a3f", "459048", "76b452", "b2d96c")
FERN = ramp("12302c", "1d4a35", "2f6d3f", "4c9448", "86bd57", "bfe07a")
REED = ramp("1c4536", "2b633f", "468548", "74a855", "a9cc72")
CAP = ramp("4a1530", "842339", "bd3a40", "e2614c", "fb9a6e", "ffd0a4")
GLOWCAP = ramp("0f3444", "15565e", "1f8580", "38b3a4", "7be0cc", "d2fbf0")
CREAM = ramp("6f5b5e", "a18a7c", "cfb99a", "eedfc0", "fffaea")
FOAM = ramp("2b7f7c", "56b5a8", "93e0cf", "cdf8ec", "ffffff")


# --- flowers --------------------------------------------------------------------------------------------------

# what one of them looks like: L light, m middle, d dark petals, h and H the heart
HEADS = {
    "small": (".L.", "LhM", ".d."),
    "daisy": (".L.L.", "LLhLM", ".LHM.", ".M.d."),
    "cup": ("L.M", "LMM", ".d."),
    "bud": ("L", "M"),
    "bell": (".L.", "LMM", "Lhd"),
    "spike": (".L", "LM", ".L", "LM", "Md", ".M", "Md"),
}


def flowers(kind, shape):
    p = Pix(20, 19)
    petal = {0: ramp("a83f74", "de78a4", "ffc2d8"), 1: ramp("d9a53a", "f7d872", "fff7dc"), 2: ramp("6a3fa6", "9f74d6", "d9c0f6")}[kind]
    heart = {0: ramp("e08a22", "ffe07a"), 1: ramp("a85418", "e8861e"), 2: ramp("e8a030", "ffe07a")}[kind]
    big = ("daisy", "daisy", "bell")[kind]
    beds = {
        0: ((3, 5, 4, "small"), (11, 2, 5, big), (16, 7, 4, "small"), (7, 9, 4, "small"), (2, 13, 3, "bud"), (13, 12, 4, "small")),
        1: ((5, 3, 5, "small"), (13, 5, 4, "cup"), (2, 9, 4, "small"), (9, 10, 5, big), (17, 11, 4, "small"), (5, 14, 2, "bud")),
        2: ((8, 4, 5, "small"), (15, 3, 5, "small"), (3, 7, 4, big), (12, 9, 4, "cup"), (7, 13, 3, "small"), (17, 13, 3, "bud")),
    }[shape]
    if kind == 2 and shape == 1:
        beds = ((4, 2, 4, "spike"), (8, 5, 4, "spike"), (13, 1, 5, "spike"), (16, 6, 3, "spike"), (2, 12, 3, "small"), (11, 13, 3, "small"))
    look = {"L": petal[2], "M": petal[1], "d": petal[0], "h": heart[1], "H": heart[0]}
    for i, (x, y, stem, what) in enumerate(beds):
        head = HEADS[what]
        w, h = len(head[0]), len(head)
        mid = x + w // 2
        for k in range(stem):
            p.set(mid, y + h + k, BLADE[2 if k < stem - 1 else 1])
        if stem > 2:
            side = -1 if i % 2 else 1
            p.set(mid + side, y + h + stem - 2, BLADE[3])
            p.set(mid - side, y + h + stem - 1, BLADE[1])
        p.grid(head, look, x, y)
    return p, 10, 17


# --- grass, reeds and ferns ---------------------------------------------------------------------------------------

def blade(p, x, foot, tall, bend, r, wide=False):
    """One blade: dark where it comes out of the ground, light at the tip, and bent over by its own weight."""
    for k in range(tall):
        t = k / max(1.0, tall - 1.0)
        xx = int(round(x + bend * t * t))
        c = r[4 if t > 0.86 else 3 if t > 0.55 else 2 if t > 0.2 else 1]
        p.set(xx, foot - k, c)
        if wide and t < 0.72:
            p.set(xx + 1, foot - k, r[1 if t > 0.2 else 0])


def grass(shape):
    p = Pix(20, 15)
    beds = {0: ((3, 6, -2), (6, 9, -2), (9, 12, 0.6), (11, 8, 2), (14, 9, 2.4), (16, 5, 2), (7, 5, 1), (12, 5, -1)),
            1: ((2, 5, -1), (5, 8, -2.4), (8, 7, 1), (10, 11, -1), (12, 10, 2), (15, 8, 2.4), (17, 4, 1), (9, 4, 1)),
            2: ((4, 8, -2.6), (7, 6, -1), (8, 10, 1.4), (11, 6, 1), (12, 8, 3), (15, 5, 2), (5, 4, 1))}[shape]
    for (x, tall, bend) in beds:
        blade(p, x, 13, tall, bend, BLADE)
    return p, 9, 13


def cattail(shape):
    p = Pix(20, 30)
    beds = {0: ((3, 15, -2.4), (14, 17, 3), (6, 20, -1.4), (11, 19, 2), (8, 12, 1), (16, 11, 2)),
            1: ((2, 12, -1), (5, 18, -3), (13, 21, 1.6), (15, 14, 3), (9, 16, -2), (11, 11, 2))}[shape]
    for (x, tall, bend) in beds:
        blade(p, x, 28, tall, bend, REED, True)
    for (x, top, n) in {0: ((7, 3, 7), (12, 1, 7)), 1: ((6, 5, 6), (10, 1, 7), (15, 7, 5))}[shape]:
        for y in range(top + n, 28):
            p.set(x, y, REED[3 if y < 20 else 2])
        p.set(x, top - 1, P.WOOD[4])
        for y in range(top, top + n):
            p.set(x, y, P.WOOD[3 if top < y < top + n - 1 else 2])
            p.set(x + 1, y, P.WOOD[1])
        p.set(x, top + 1, P.WOOD[4])
    return p, 9, 28


def frond(p, x, y, reach, high, r, leaf=2.8):
    """A stalk that goes up, over and down again, with leaflets on both sides that get smaller toward the end."""
    n = int(max(abs(reach), high) * 1.5) + 4
    was = None
    for i in range(n + 1):
        t = i / n
        xx, yy = x + reach * t, y - high * (2.6 * t - 1.9 * t * t)
        at = (int(round(xx)), int(round(yy)))
        if at == was:
            continue
        was = at
        long = leaf * (1 - t) ** 0.7 + 0.4 if t > 0.1 else 0
        if i % 2 == 0:
            for side in (-1, 1):
                for k in range(1, int(round(long)) + 1):
                    lx = at[0] + (k // 2 if reach > 0 else -(k // 2))
                    p.set(lx, at[1] + side * k, r[(4 if k == 1 else 5) if side < 0 else 2 if k == 1 else 1])
        p.set(at[0], at[1], r[3])


def fern(shape):
    p = Pix(30, 20)
    x, y = 14, 17
    beds = {0: ((-3, 14), (4, 13), (-8, 11), (9, 11), (-12, 6.5), (12, 6), (-7, 3), (6, 2.6), (1, 7)),
            1: ((2, 13), (-6, 12), (7, 10), (-11, 8), (12, 7), (-8, 3), (7, 2.6), (-1, 6.6)),
            2: ((-1, 12), (6, 12), (-7, 9), (11, 8), (-12, 5.4), (6, 3), (-6, 2.6), (2, 7.4))}[shape]
    for i, (reach, high) in enumerate(beds):
        back = i < 2
        r = [mix(c, FERN[1], 0.3) for c in FERN] if back else FERN
        frond(p, x, y, reach, high, r, 2.2 if back else 2.6)
    p.outline(FERN[0])
    return p, x, 18


# --- mushrooms ------------------------------------------------------------------------------------------------------

def toadstool(p, cx, top, rx, ry, foot, r, spots, flesh, wide=2.2, lean=0.0, lit=False):
    """A cap with a rim and gills under it, on a stalk with a frill."""
    rim = top + ry * 1.62
    # the stalk
    for y in range(int(rim) - 2, foot + 1):
        t = (y - rim) / max(1.0, foot - rim)
        half = wide * (0.86 + 0.42 * max(0, t) ** 2)
        mid = cx + lean * (1 - t)
        for x in range(int(round(mid - half)), int(round(mid + half))):
            d = (x + 0.5 - mid) / half
            k = 3.4 - (d + 1) * 1.15 - (0.9 if t < 0.22 else 0)
            p.set(x, y, flesh[int(max(0, min(4, round(k))))])
    frill = int(rim + (foot - rim) * 0.34)
    for x in range(int(cx + lean * 0.6 - wide - 1), int(cx + lean * 0.6 + wide + 1)):
        p.set(x, frill, flesh[4 if x < cx else 2])
        if (x + frill) % 2:
            p.set(x, frill + 1, flesh[2 if x < cx else 1])
    cx += lean
    # the gills, seen just under the rim
    for y in range(int(rim) - 2, int(rim) + 3):
        for x in range(int(cx - rx), int(cx + rx) + 1):
            dx, dy = (x + 0.5 - cx) / (rx * 0.82), (y + 0.5 - rim) / 2.6
            if dx * dx + dy * dy < 1:
                p.set(x, y, flesh[(3 if lit else 1) - (1 if x % 2 else 0)])
    # the cap
    cy = top + ry
    for y in range(int(top) - 1, int(rim) + 2):
        for x in range(int(cx - rx) - 1, int(cx + rx) + 2):
            dx, dy = (x + 0.5 - cx) / rx, (y + 0.5 - cy) / (ry if y < cy else ry * 0.62)
            d = dx * dx + dy * dy
            if d > 1:
                continue
            k = 3.1 - dx * 1.5 - dy * 1.5 - (0.7 if d > 0.8 and dx + dy > 0.2 else 0)
            if y > cy and d > 0.78 and dx < 0.5:
                k += 1.0  # the rim turns up a little and catches the light
            p.set(x, y, r[int(max(0, min(5, round(k))))])
    for (sx, sy, a, b) in spots:
        for y in range(int(cy + sy - b) - 1, int(cy + sy + b) + 2):
            for x in range(int(cx + sx - a) - 1, int(cx + sx + a) + 2):
                dx, dy = (x + 0.5 - cx - sx) / a, (y + 0.5 - cy - sy) / b
                q = ((x + 0.5 - cx) / rx) ** 2 + ((y + 0.5 - cy) / (ry if y < cy else ry * 0.62)) ** 2
                if dx * dx + dy * dy <= 1 and q <= 0.97:
                    p.set(x, y, flesh[4 if dx + dy < 0.5 and q < 0.75 or lit else 3])


def mushroom_big(shape):
    p = Pix(28, 28)
    if shape == 0:
        toadstool(p, 13, 2, 11, 9, 25, CAP, ((-5.5, -2.5, 2.1, 1.6), (0.6, -5.4, 2, 1.3), (4.6, -1, 1.9, 1.7), (-1.6, 1.6, 1.8, 1.4), (-8.4, 1.6, 1.1, 1.3), (8.4, 2.2, 1.1, 1.3)), CREAM, 2.6)
    else:
        # a mother with a child beside her
        toadstool(p, 21, 12, 5.4, 4.6, 25, CAP, ((-1.8, -1.2, 1.2, 1), (1.8, 0.6, 1.1, 0.9)), CREAM, 1.6)
        toadstool(p, 11, 2, 9.6, 8.4, 24, CAP, ((-4, -3.4, 2, 1.5), (2.6, -3.8, 1.9, 1.3), (-6.6, 1.4, 1.4, 1.3), (-0.4, 0.8, 1.9, 1.5), (6, 1, 1.4, 1.4)), CREAM, 2.4, 0.6)
    p.outline(INK)
    return p, 13, 26


def mushroom_glow(shape):
    p = Pix(24, 26)
    if shape == 0:
        toadstool(p, 11, 3, 9, 7.6, 23, GLOWCAP, ((-4.2, -2, 1.3, 1.1), (1.4, -4, 1.2, 0.9), (3.8, 0, 1.3, 1.1), (-1, 1.4, 1.2, 1)), FOAM, 2, 0, True)
    else:
        toadstool(p, 18, 12, 4.6, 4, 23, GLOWCAP, ((-1.2, -0.8, 1, 0.9),), FOAM, 1.3, 0, True)
        toadstool(p, 5, 10, 4.4, 4, 22, GLOWCAP, ((1, -0.8, 1, 0.9),), FOAM, 1.3, 0, True)
        toadstool(p, 11, 2, 7.6, 7, 24, GLOWCAP, ((-3, -2.4, 1.2, 1), (2.4, -2, 1.2, 1), (-0.4, 1.2, 1.2, 1)), FOAM, 1.9, 0, True)
    p.outline(rgba("0c2233"))
    return p, 11, 24


def mushroom_s(shape):
    p = Pix(17, 16)
    look = {"r": CAP[3], "R": CAP[4], "d": CAP[2], "w": CREAM[4], "s": CREAM[3], "t": CREAM[1], "o": CAP[1]}
    big = (".rRr.", "rRwrd", "rrrdd", ".tst.", "..st.", "..st.")
    mid = (".Rr.", "Rwrd", "oddo", ".st.", ".st.")
    small = (".R.", "Rrd", ".s.", ".t.")
    for (what, x, y) in {0: ((big, 5, 5), (small, 2, 9), (mid, 11, 8)), 1: ((mid, 3, 6), (mid, 9, 4), (small, 7, 11), (small, 13, 9)), 2: ((small, 3, 7), (big, 8, 6), (small, 5, 11))}[shape]:
        p.grid(what, look, x, y)
    return p, 8, 15


# --- what floats and what lies about --------------------------------------------------------------------------------

def pad(p, cx, cy, rx, ry, notch, r):
    for y in range(int(cy - ry) - 1, int(cy + ry) + 2):
        for x in range(int(cx - rx) - 1, int(cx + rx) + 2):
            dx, dy = (x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry
            d = dx * dx + dy * dy
            if d > 1:
                continue
            a = math.atan2(dy, dx)
            off = abs((a - notch + math.pi) % math.tau - math.pi)
            if off < 0.3 and d > 0.06:
                continue
            vein = abs((a * 7 / math.tau + 100) % 1 - 0.5) > 0.41 and d > 0.12
            k = 2 if vein else 4 if d > 0.72 and dx + dy < -0.2 else 3
            if d > 0.72 and dx + dy > 0.4:
                k = 1
            p.set(x, y, r[k])


def lily(shape):
    p = Pix(20, 16)
    r = ramp("1a4a3c", "2a6d44", "3f8e4c", "62b058", "a2d874")
    if shape == 0:
        pad(p, 8, 9.5, 6.6, 4.2, -0.5, r)
        pad(p, 15.6, 5.6, 3.6, 2.4, 2.2, r)
    elif shape == 1:
        pad(p, 10, 10, 7, 4.4, 2.5, r)
        look = {"w": P.WHITE, "p": rgba("ffc4da"), "q": rgba("e886ae"), "y": P.LANTERN[4], "d": rgba("b05a88")}
        p.grid(("...w...", ".w.p.w.", ".pwpwq.", "wpqyqpq", ".pqyqd.", "..qqd.."), look, 7, 4)
    else:
        pad(p, 6, 6, 5, 3.4, 0.6, r)
        pad(p, 13.4, 10.6, 5.2, 3.4, -2.4, r)
        pad(p, 5.6, 12.6, 2.8, 1.9, 0, r)
    return p, 9, 15


def leaves(shape):
    """Fallen, some of them face down."""
    p = Pix(18, 17)
    warm = (ramp("8a3a18", "d06a24", "f6a544"), ramp("701c2c", "b33038", "e4604a"), ramp("8a5a18", "d29a2c", "fbd668"), ramp("53301f", "8a5230", "b87a48"))
    forms = (("Lm.", ".md"), (".L", "Lm", "d."), ("LLm", ".d."), ("L.", "mm", ".d"), (".Lm", "md."))
    for i in range(8):
        x, y = 1 + int(hash2(i, 4 + shape, 1) * 14), 1 + int(hash2(i, 4 + shape, 2) * 13)
        r = warm[int(hash2(i, 4 + shape, 3) * 4)]
        p.grid(forms[(i + shape) % 5], {"L": r[2], "m": r[1], "d": r[0]}, x, y)
    return p, 8, 15


def pebbles(shape):
    p = Pix(17, 16)
    r = ramp("3d3a55", "6b6985", "9a9ab0", "cfd1dc")
    forms = (("LMd", "ddd"), (".LM.", "LMMd", ".ddd"), ("LM", "dd"), ("M",), ("LMMd", ".ddd"))
    beds = {0: ((2, 3, 2), (8, 1, 1), (12, 6, 0), (4, 9, 4), (10, 11, 2), (14, 11, 3), (7, 6, 3)), 1: ((4, 2, 0), (11, 3, 4), (1, 8, 2), (7, 8, 1), (13, 10, 2), (4, 13, 3)),
            2: ((1, 5, 1), (7, 3, 2), (12, 2, 3), (10, 8, 4), (5, 11, 0), (14, 12, 2))}[shape]
    for (x, y, f) in beds:
        p.grid(forms[f], {"L": r[3], "M": r[2], "d": r[0]}, x, y)
        if f in (1, 4):
            p.set(x + 1, y + 1, r[2])
            p.set(x + 2, y + 1, r[1])
    return p, 8, 15


def web(shape):
    """Spokes, and threads that sag between them. Drawn into a list first, so no thread is counted twice."""
    p = Pix(32, 30)
    seed = 6 + shape * 5
    cx, cy = 15.5, 14.5
    line = {}

    def thread(x0, y0, x1, y1, much):
        n = int(max(abs(x1 - x0), abs(y1 - y0))) + 1
        for i in range(n + 1):
            x, y = int(round(x0 + (x1 - x0) * i / n)), int(round(y0 + (y1 - y0) * i / n))
            line[x, y] = max(line.get((x, y), 0), much)
    spokes = [(k * math.tau / 8 + 0.2 + (hash2(k, 1, seed) - 0.5) * 0.3, 11.4 + hash2(k, 2, seed) * 3) for k in range(8)]
    for (a, r) in spokes:
        thread(cx, cy, cx + math.cos(a) * r, cy + math.sin(a) * r * 0.88, 190)
    for j, step in enumerate((0.3, 0.55, 0.82)):
        for k in range(8):
            if hash2(k, j, seed) < 0.1:
                continue
            (a0, r0), (a1, r1) = spokes[k], spokes[(k + 1) % 8]
            x0, y0 = cx + math.cos(a0) * r0 * step, cy + math.sin(a0) * r0 * step * 0.88
            x1, y1 = cx + math.cos(a1) * r1 * step, cy + math.sin(a1) * r1 * step * 0.88
            mx, my = cx + ((x0 + x1) / 2 - cx) * 0.86, cy + ((y0 + y1) / 2 - cy) * 0.86
            thread(x0, y0, mx, my, 135)
            thread(mx, my, x1, y1, 135)
    for (x, y), a in line.items():
        p.set(x, y, rgba("e6e4f2", a))
    # dew
    for k in range(4):
        a, r = spokes[(k * 2 + shape) % 8]
        p.set(int(cx + math.cos(a) * r * 0.55), int(cy + math.sin(a) * r * 0.55 * 0.88), rgba("ffffff"))
    return p, 15, 20


def shapes():
    out = {}

    def many(name, draw, n):
        for i in range(n):
            out[name if i == 0 else "%s~%d" % (name, i)] = draw(i)
    for i, n in enumerate(("flowers_a", "flowers_b", "flowers_c")):
        many(n, lambda s, k=i: flowers(k, s), 3)
    many("grass_tuft", grass, 3)
    many("cattail", cattail, 2)
    many("fern", fern, 3)
    many("mushroom_big", mushroom_big, 2)
    many("mushroom_glow", mushroom_glow, 2)
    many("mushroom_s", mushroom_s, 3)
    many("lily", lily, 3)
    many("leaves", leaves, 3)
    many("pebbles", pebbles, 3)
    many("web", web, 2)
    return out
