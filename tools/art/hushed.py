"""What the isles look like before their lanterns burn again, and what they get back afterwards.

A cold forge as tall as a house, green wheat that never ripens, windows with nobody behind them, people
asleep in the shallows. Hush.java says which of these stands in for what, and until when.
"""
import math

from px import Pix, rgba, mix, darker, hash2, smooth_noise
import palette as P
import houses as H
from houses import tone, GLOW
import things as T
from things import IRON, BRASS, cylinder, flame, lantern_box
from props import finish, foliage

INK = P.INK
COLD = H.ramp("0f1426", "18203a", "26324f", "3a4a6c", "56698c")
SILVER = H.ramp("5c6a94", "8c9cc4", "bccbe8", "e6eefc", "ffffff")


def recoloured(p, change):
    out = Pix(p.w, p.h)
    for y in range(p.h):
        for x in range(p.w):
            c = p.get(x, y)
            if c[3]:
                out.p[x, y] = change(x, y, c)
    return out


def warm(c):
    return c[0] > 150 and c[0] > c[2] + 40


# --- Lanternvale: "It's flickering a little. Hardly at all. Barely." -----------------------------------

def great_lantern_low(frame):
    """The same old lantern with almost nothing in it: a flame that ducks, and sits up, and ducks again."""
    p, cx, base = T.great_lantern(0)
    high = (5, 3, 7, 2, 4, 1)[frame]
    lean = (0, 1, 0, -1, 0, 1)[frame]
    for y in range(14, 36):
        for x in range(cx - 10, cx + 11):
            c = p.get(x, y)
            if not c[3] or abs(x - cx) >= 10 or y in (34, 35):
                continue
            if x in (cx - 4, cx + 4) and (y < 17 or y > 32):
                continue
            # dark glass, and what light there is lies at the bottom of it
            d = math.hypot((x - cx) * 0.8, (y - 32) * 0.9)
            near = max(0, 1 - d / (5 + high * 1.1))
            k = 1.2 + (2.4 - math.hypot((x - cx + 4) * 0.7, y - 19) / 6.0) * 0.55
            p.p[x, y] = mix(tone(COLD, k), P.LANTERN[3], near * 0.8)
    for q in range(high):
        w = 1 if q < high * 0.6 else 0
        for dx in range(-w, w + 1):
            p.set(cx + dx + (lean if q > high * 0.5 else 0), 32 - q, P.LANTERN[5] if dx == 0 and q < high * 0.7 else P.LANTERN[4])
    p.set(cx, 33, P.LANTERN[4])
    return p, cx, base


# --- Haybarrow: every morning is the second Tuesday of spring ------------------------------------------

GREEN = H.ramp("2a4426", "3c6430", "56863a", "7cab4a", "a6cc68", "cfe69a")


def unripe(img):
    """The same field with the summer taken out of it."""
    out = img.copy()
    q = out.load()
    for y in range(out.size[1]):
        for x in range(out.size[0]):
            r, g, b, a = q[x, y]
            if a:
                l = (r * 3 + g * 6 + b) / 2550.0
                q[x, y] = tone(GREEN, l * 5.6 - 0.5)[:3] + (a,)
    return out


# --- Anvilheart: the heart of the kingdom --------------------------------------------------------------

def great_forge(frame):
    return _great_forge(frame, True)


def great_forge_cold():
    return _great_forge(0, False)


def _great_forge(frame, lit):
    """As tall as a house: a mouth you could walk into, chains, bellows, and a hood that goes up into the dark."""
    p = Pix(92, 96)
    cx, base = 46, 92
    stone = H.ramp("1c1a24", "2e2b38", "46424f", "625d6a", "837e88", "a8a4aa")
    iron = IRON
    glow = 1.0 if lit else 0.0
    # the hood and the chimney over it
    for y in range(2, 40):
        half = 10 if y < 16 else 10 + (y - 16) * 1.05
        for x in range(int(cx - half), int(cx + half) + 1):
            d = (x - cx) / half
            row = y // 5
            k = 2.7 - d * 1.3 - (1.1 if y % 5 == 4 or (x + (row % 2) * 4) % 9 == 0 else 0) + (hash2((x + (row % 2) * 4) // 9, row, 3) - 0.5) * 0.7
            p.set(x, y, tone(stone, k))
    for (y, half) in ((2, 12), (3, 12), (15, 12), (16, 12)):
        for x in range(cx - half, cx + half + 1):
            p.set(x, y, tone(iron, 3.4 - (x - cx) / half * 1.1 - (1.4 if y in (3, 16) else 0)))
    # the body
    H.ashlar(p, 8, 83, 38, base, stone, 17, 11, 7, 2.9)
    for x in range(6, 86):
        d = (x - cx) / 40.0
        p.set(x, 37, tone(iron, 4.0 - d))
        p.set(x, 38, tone(iron, 2.8 - d))
        p.set(x, 39, tone(iron, 1.4 - d * 0.5))
        if x % 8 == 3:
            p.set(x, 38, iron[5])
    # the mouth
    top, floor, wide = 50, base - 9, 23
    for y in range(top - 6, floor + 1):
        t = (top + 17 - y) / 23.0
        half = wide if t <= 0 else wide * math.sqrt(max(0, 1 - t * t))
        rim = wide + 5 if t <= 0 else (wide + 5) * math.sqrt(max(0, 1 - ((top + 17 - y) / 28.0) ** 2))
        for x in range(int(cx - rim), int(cx + rim) + 1):
            d = abs(x - cx)
            if d > half:
                a = math.atan2(y - top - 17, x - cx) if t > 0 else 0
                k = 3.6 - (x - cx) / rim * 1.1 - (1.2 if (int(a * 9) % 3 == 0 if t > 0 else y % 7 == 6) else 0)
                p.set(x, y, tone(stone, k + 0.6 * glow))
            elif lit:
                deep = (floor - y) / float(floor - top + 6)
                p.set(x, y, tone(P.EMBER, 2.9 - deep * 2.0 - d / wide * 0.7 + (smooth_noise(x, y + frame * 3, 5, 4) - 0.5) * 1.1))
            else:
                deep = (floor - y) / float(floor - top + 6)
                p.set(x, y, tone(COLD, 1.5 - deep * 1.4 - d / wide * 0.6 + (smooth_noise(x, y, 5, 4) - 0.5) * 0.5))
    # what lies in it
    for i in range(15):
        x = cx - 19 + i * 2.7
        h = 3 + int(hash2(i, 2, 5) * 4)
        for q in range(h):
            for z in range(3):
                c = tone(P.EMBER, 1.4 + (q == h - 1) * 1.6 + hash2(i, q + frame, 7) * 1.4) if lit else tone(stone, 0.8 + (q == h - 1) * 0.9 + (z == 0) * 0.4)
                p.set(int(x + z), floor - q, c)
    if lit:
        for i, (x, w, h) in enumerate(((cx - 14, 5.5, 18), (cx + 14, 5.5, 17), (cx - 6, 6.5, 26), (cx + 7, 6.5, 25), (cx, 7, 31))):
            flame(p, x, floor - 3, w, h + (frame * 2 + i * 3) % 4, frame + i * 1.7)
    else:
        # frost on the coals, and a little of the light from outside
        for i in range(12):
            x, y = cx - 18 + int(hash2(i, 5, 3) * 36), floor - 2 - int(hash2(i, 6, 3) * 5)
            p.set(x, y, COLD[4])
    # an iron grate across the bottom of the mouth
    for x in range(cx - 21, cx + 22, 6):
        p.vline(x, floor - 5, floor, tone(iron, 1.6 if lit else 2.2))
        p.set(x, floor - 6, tone(iron, 3))
    p.hline(cx - 24, cx + 24, floor + 1, iron[4])
    p.hline(cx - 24, cx + 24, floor + 2, iron[2])
    # bellows on the left, a wheel and a chain on the right
    for y in range(66, 84):
        half = 5.5 + (1.5 if (y // 3) % 2 else 0)
        for x in range(int(13 - half), int(13 + half) + 1):
            p.set(x, y, tone(P.WOOD if (y // 3) % 2 else P.RED, 2.4 - (x - 13) / half * 0.9))
    p.hline(6, 20, 65, P.WOOD[4])
    p.hline(6, 20, 84, P.WOOD[2])
    p.rect(18, 73, 5, 3, iron[3])
    for i in range(40):
        a = i * math.pi / 20
        p.set(int(round(78 + math.cos(a) * 6)), int(round(58 + math.sin(a) * 6)), iron[4 if a > math.pi else 2])
    for i in range(6):
        a = i * math.pi / 3 + (frame * 0.26 if lit else 0.2)
        p.line(78, 58, int(round(78 + math.cos(a) * 5)), int(round(58 + math.sin(a) * 5)), iron[3])
    for y in range(65, 82):
        p.set(78 + (y % 4 in (0, 1)), y, iron[4 if y % 2 else 2])
    p.rect(75, 82, 7, 4, iron[2])
    p.hline(75, 81, 82, iron[4])
    # the hammer over the mouth, which is what's on the kingdom's coins
    for (dx, dy, w) in ((-5, 43, 11), (-5, 44, 11), (-5, 45, 11)):
        p.hline(cx + dx, cx + dx + w - 1, dy, BRASS[4 if dy == 43 else 3 if dy == 44 else 1])
    p.rect(cx - 1, 40, 3, 3, BRASS[2])
    # steps
    for k, (half, y) in enumerate(((40, base - 2), (36, base - 5))):
        pass
    for x in range(4, 88):
        d = (x - cx) / 42.0
        p.set(x, base - 1, tone(stone, 4 - d))
        p.set(x, base, tone(stone, 2.4 - d))
        p.set(x, base + 1, tone(stone, 1.2 - d))
    if lit:
        # light on everything that faces the fire
        for y in range(floor + 3, base + 1):
            for x in range(cx - 30, cx + 31):
                c = p.get(x, y)
                k = max(0, 1 - abs(x - cx) / 30.0) * 0.45
                if c[3]:
                    p.p[x, y] = mix(c, P.EMBER[4], k)
        for i in range(7):
            x = cx - 16 + (i * 23 + frame * 5) % 33
            y = top - 4 - (i * 11 + frame * 7) % 34
            if abs(x - cx) < 14 + max(0, y - 16) * 0.9:
                p.set(x, y, P.EMBER[4 if (i + frame) % 2 else 5])
    return finish(p), cx, base + 2


# --- Cinder Reach: the last flame, and what it turned into -----------------------------------------------

def brazier_low(frame):
    p, cx, base = T.brazier(0)
    for y in range(0, 13):
        for x in range(p.w):
            p.p[x, y] = (0, 0, 0, 0)
    flame(p, cx, 13, 2.6, 5 + frame % 2, frame)
    for x in range(cx - 4, cx + 5, 2):
        p.set(x, 13, P.EMBER[2 if (x + frame) % 4 else 3])
    p.outline(INK)
    return p, cx, base


WHITE_FIRE = [rgba("88a8e0"), rgba("b8d4f8"), rgba("e4f0ff"), rgba("fff8e4"), rgba("ffffff")]


def brazier_white(frame):
    p, cx, base = T.brazier(0)
    for y in range(0, 14):
        for x in range(p.w):
            p.p[x, y] = (0, 0, 0, 0)
    flame(p, cx, 14, 4.4, 12, frame, WHITE_FIRE)
    for x in range(cx - 4, cx + 5):
        p.set(x, 13, tone(IRON, 4) if (x + frame) % 2 else WHITE_FIRE[3])
    p.outline(INK)
    return p, cx, base


# --- Starfall Rim: the tall stone -------------------------------------------------------------------------

def obelisk(frame):
    return _obelisk(frame, False)


def obelisk_lit(frame):
    return _obelisk(frame, True)


def _obelisk(frame, lit):
    """Older than the Rim. It's cut from something that isn't quite stone, and somebody has written on it."""
    p = Pix(34, 74)
    cx, base = 17, 70
    r = H.ramp("17122a", "272042", "3d3263", "5a4b88", "8272b0", "b4a6d8")
    for y in range(12, base - 6):
        t = (y - 12) / float(base - 18)
        half = 3.2 + t * 4.6
        for x in range(int(cx - half), int(cx + half) + 1):
            left = x < cx - half * 0.12
            k = (3.6 if left else 1.9) - (0.5 if (y + (0 if left else 3)) % 13 == 0 else 0) + (smooth_noise(x * 1.4, y * 0.5, 4, 6) - 0.5) * 1.1
            if x == int(cx - half):
                k += 0.9
            p.set(x, y, tone(r, k))
    # the point
    for y in range(6, 12):
        half = (y - 5) * 0.5
        for x in range(int(cx - half), int(cx + half) + 1):
            p.set(x, y, tone(r, 4.6 if x < cx else 2.8))
    # writing nobody reads any more, a line of it down each face
    glow = (P.VIOLET[3], P.VIOLET[4], P.VIOLET[5])[frame] if not lit else (SILVER[2], SILVER[3], SILVER[4])[frame]
    marks = (((0, 0), (1, 0), (0, 1), (0, 2)), ((0, 0), (1, 1), (0, 2)), ((0, 1), (1, 0), (1, 2)), ((0, 0), (0, 1), (1, 1), (1, 2)))
    for i in range(6):
        for (dx, dy) in marks[i % 4]:
            p.set(cx - 4 + dx, 18 + i * 7 + dy, glow)
        for (dx, dy) in marks[(i + 2) % 4]:
            p.set(cx + 2 + dx, 21 + i * 7 + dy, mix(glow, r[1], 0.35))
    for k, (half, y) in enumerate(((10, base - 6), (12, base - 3))):
        for yy in range(y, y + 4):
            for x in range(cx - half, cx + half + 1):
                p.set(x, yy, tone(r, 4.2 - (x - cx) / half * 0.9 if yy == y else 2.4 - (x - cx) / half * 0.9))
    out = finish(p)
    if lit:
        # the lantern at its tip: cold and silver, like a star that came to sit down
        for yy in range(0, 16):
            for xx in range(cx - 9, cx + 10):
                d = math.hypot(xx - cx, yy - 6)
                k = max(0, 1 - d / 9.0) * (0.55 + 0.12 * frame)
                k = math.floor(k * 6 + ((xx + yy * 2) % 4) / 4.0) / 6
                if k > 0 and out.get(xx, yy)[3] == 0:
                    out.set(xx, yy, SILVER[3][:3] + (int(255 * k),))
        for (dx, dy) in ((0, -5), (0, -4), (0, 4), (0, 5), (-5, 0), (-4, 0), (4, 0), (5, 0)):
            if frame or abs(dx) + abs(dy) < 5:
                out.set(cx + dx, 6 + dy, SILVER[3])
        p.ellipse(cx + 0.5, 6.5, 2.6, 2.6, SILVER[4])
        for (dx, dy) in ((-3, 0), (3, 0), (0, -3), (0, 3)):
            out.set(cx + dx, 6 + dy, SILVER[3])
    return out, cx, base + 1


def light_leak(frame):
    """A thread of light running over the edge of the world, and away down into nothing."""
    p = Pix(16, 34)
    for (x, off, long) in ((4, 0, 26), (8, 9, 33), (11, 17, 22)):
        for y in range(1, long):
            t = y / float(long)
            wob = int(round(math.sin(y * 0.34 + off) * 1.3))
            run = (y - frame * 4 + off) % 16
            k = (1 - t) * (0.95 if run < 3 else 0.6 if run < 6 else 0.3)
            if k > 0.04:
                p.set(x + wob, y, P.LANTERN[5 if run < 2 else 4][:3] + (int(255 * k),))
    for x in range(1, 15):
        if hash2(x, 1, 4) > 0.35:
            p.set(x, 0, P.LANTERN[4][:3] + (190,))
    return p, 8, 4


# --- the Seam: sewn shut ----------------------------------------------------------------------------------

def rift_stitched():
    """Where a tear was: a neat silver seam, a bit crooked, with the thread still on it."""
    p = Pix(20, 28)
    for y in range(3, 25):
        x = 10 + int(round(math.sin(y * 0.45) * 1.4))
        p.set(x, y, P.VIOLET[2])
        p.set(x + 1, y, P.VIOLET[1])
        if y % 4 == 0:
            for (dx, dy, c) in ((-3, -1, 2), (-2, -1, 3), (-1, 0, 4), (0, 0, 4), (1, 0, 3), (2, 1, 3), (3, 1, 2)):
                p.set(x + dx, y + dy, SILVER[c])
    p.set(12, 25, SILVER[3])
    p.set(13, 26, SILVER[2])
    p.set(14, 25, SILVER[3])
    return p, 10, 27


# --- Whisperwood: a lantern in the oldest branches ----------------------------------------------------------

def tree_grandmother_lit(oak):
    p, ax, foot = oak
    lx, ly = ax + 9, 47
    for y in range(p.h):
        for x in range(p.w):
            c = p.get(x, y)
            if c[3]:
                d = math.hypot((x - lx) / 30.0, (y - ly) / 26.0)
                k = max(0, 1 - d) ** 1.3 * 0.62
                k = math.floor(k * 7 + ((x + y * 2) % 4) / 4.0) / 7
                if k > 0:
                    p.p[x, y] = mix(c, rgba("e6f08a"), k)
    p.vline(lx, ly - 13, ly - 6, P.WOOD[1])
    lantern_box(p, lx, ly - 3, 7, 7, 0)
    for y in range(ly - 4, ly + 6):
        for x in range(lx - 4, lx + 5):
            c = p.get(x, y)
            if warm(c):
                p.p[x, y] = mix(c, rgba("f0ffb0"), 0.5)
    for (dx, dy) in ((-12, -9), (13, -5), (-7, 11), (10, 9), (-17, 3), (19, 5), (2, -18)):
        p.set(lx + dx, ly + dy, rgba("f4ffc0"))
    return p, ax, foot


# --- Silkthorn: it hangs over everything ---------------------------------------------------------------------

def silk_lantern(frame):
    """Spun like a cocoon round a little flame, and hung from a bent twig."""
    return _silk_lantern(frame, True)


def silk_lantern_cold():
    return _silk_lantern(0, False)


def _silk_lantern(frame, lit):
    p = Pix(24, 46)
    twig = P.WOOD
    for i in range(40):
        t = i / 39.0
        x = 5 + math.sin(t * math.pi * 0.62) * 3 + max(0, t - 0.72) * 26
        y = 43 - t * 36 + max(0, t - 0.8) * 26
        p.set(int(x), int(y), twig[3])
        p.set(int(x) + 1, int(y), twig[1])
    for (x, y) in ((4, 30), (3, 29), (9, 22), (10, 21)):
        p.set(x, y, twig[2])
    p.vline(15, 11, 15, P.SILK[3])
    for y in range(15, 29):
        t = (y - 15) / 13.0
        half = math.sin(min(1, 0.18 + t * 0.95) * math.pi * 0.86 + 0.1) * 5.6
        for x in range(int(15 - half), int(15 + half) + 1):
            d = (x - 15) / max(1.0, half)
            wrap = (y + d * d * 3) % 4 < 1
            if lit:
                g = max(0, 1 - math.hypot((x - 15) / 5.0, (y - 22.5) / 6.5))
                k = 2.4 + g * 2.6 + (0.3 if frame else 0) - (0.9 if wrap else 0)
                p.set(x, y, tone(GLOW, k))
            else:
                p.set(x, y, tone(P.SILK, 2.4 - d * 1.0 - (0.9 if wrap else 0)))
    p.vline(15, 29, 32, P.SILK[2])
    p.set(15, 33, P.SILK[4])
    for (x, c) in ((3, 2), (4, 3), (6, 2), (7, 3), (8, 1)):
        p.set(x, 43, P.MOSS[c] if hasattr(P, "MOSS") else twig[c])
    return finish(p), 5, 44


def silk_veil():
    """A curtain of it, so thin you can see through, and nobody has ever drawn it back."""
    p = Pix(46, 52)
    for x in range(1, 45):
        fold = math.sin(x * 0.55) * 0.5 + math.sin(x * 0.21 + 1) * 0.6
        top = 2 + int(5 * math.sin(x / 45.0 * math.pi))
        low = 47 - int(abs(math.sin(x * 0.37)) * 7) - int(hash2(x, 1, 8) * 4)
        for y in range(top, low):
            t = (y - top) / float(low - top)
            thread = (x + int(math.sin(y * 0.08) * 2)) % 5 == 0
            a = (0.40 + fold * 0.16) * (1 - t * 0.35) + (0.22 if thread else 0)
            a = math.floor(a * 8 + ((x + y * 2) % 4) / 4.0) / 8
            if a > 0.06:
                p.set(x, y, tone(P.SILK, 2.6 + fold * 1.2 + (0.8 if thread else 0))[:3] + (int(200 * min(1, a)),))
    for x in range(0, 46):
        y = 2 + int(5 * math.sin(x / 45.0 * math.pi))
        p.set(x, y, P.SILK[4])
    return p, 23, 50


# --- Mirefen: not to drown, to sleep ----------------------------------------------------------------------------

def sleeper(kind):
    """Somebody lying in the shallows with the water up to their ears, as comfortable as anything."""
    p = Pix(30, 15)
    skin = (rgba("e8b896"), rgba("b87c5c"), rgba("f2ccae"))[kind]
    hair = (rgba("6a3a24"), rgba("2a2028"), rgba("d8d4dc"))[kind]
    coat = ((rgba("3c5c7c"), rgba("54789c")), (rgba("7c3440"), rgba("a04c50")), (rgba("4a6a44"), rgba("668a58")))[kind]
    water, light = rgba("2e6472"), rgba("8cc8c8")
    for y in range(3, 14):
        for x in range(0, 30):
            d = math.hypot((x - 15) / 15.0, (y - 9) / 5.0)
            if d < 1 and (d < 0.75 or (x + y) % 2 == 0):
                p.set(x, y, (light if abs(d - 0.86) < 0.1 else water)[:3] + (150,))
    # head on the left, a tummy, and two toes
    p.ellipse(6.5, 7.5, 3.4, 3.2, hair)
    p.ellipse(7.4, 7.8, 2.6, 2.6, skin)
    p.hline(6, 7, 8, darker(skin, 0.5))
    p.hline(9, 9, 8, darker(skin, 0.5))
    p.set(8, 10, darker(skin, 0.3))
    for x in range(11, 22):
        h = int(round(2.6 * math.sin((x - 10) / 12.0 * math.pi)))
        for q in range(-1, h + 1):
            p.set(x, 9 - q, coat[1 if q >= h - 1 else 0])
    p.rect(24, 7, 2, 3, coat[0])
    p.set(24, 6, coat[1])
    p.set(25, 6, coat[1])
    p.outline(INK)
    for x in range(3, 28):
        if (x * 7) % 5 < 3:
            p.set(x, 11, light[:3] + (200,))
    return p, 15, 13


# --- Frostbell: it only wakes up in winter ------------------------------------------------------------------------

def snow_house_dark(house):
    """Nobody up yet: no light in the windows, and nothing out of the chimney."""
    p, ax, ay = house
    def off(x, y, c):
        if warm(c) and 38 < y < 50 and not 22 < x < 37 or c[0] > 210 and c[2] < 150 and 38 < y < 50:
            return COLD[2 if (x + y) % 5 else 3]
        return c
    return recoloured(p, off), ax, ay


def made():
    import props
    return {"great_forge_cold": great_forge_cold(), "rift_stitched": rift_stitched(), "tree_grandmother_lit": tree_grandmother_lit(props.tree_grandmother()),
            "silk_lantern_cold": silk_lantern_cold(), "silk_veil": silk_veil(), "sleeper_a": sleeper(0), "sleeper_b": sleeper(1), "sleeper_c": sleeper(2),
            "snow_house_dark": snow_house_dark(H.snow_house())}


def animated():
    return {"great_lantern_low": great_lantern_low, "great_forge": great_forge, "brazier_low": brazier_low, "brazier_white": brazier_white,
            "obelisk": obelisk, "obelisk_lit": obelisk_lit, "light_leak": light_leak, "silk_lantern": silk_lantern}


def finishing(sprites):
    """The green wheat comes out of the ripe one, every shape of it and every way the wind bends it."""
    for name in [n for n in sprites if n == "p.wheat" or n.startswith("p.wheat.") or n.startswith("p.wheat~")]:
        img, ox, oy = sprites[name]
        sprites[name.replace("p.wheat", "p.wheat_green", 1)] = (unripe(img), ox, oy)
