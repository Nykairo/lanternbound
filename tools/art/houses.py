"""Every building in the world. Seen from the front with the roof leaning toward you, light from the
upper left. Walls, roofs, windows and doors come from a small kit, but no two houses use it alike.
"""
import math

from px import Pix, rgba, mix, darker, lighter, hash2, smooth_noise
import palette as P

INK = P.INK


def ramp(*hexes):
    return [rgba(h) for h in hexes]


PLASTER = ramp("8a745c", "b49a78", "d8c19a", "ecdcb8", "f8efd6")
CREAM = ramp("94806a", "bda98a", "dfd0b0", "f0e6cc", "fbf6e6")
BRICK = ramp("4a1c22", "6e2a2c", "8f3c38", "ac5548", "c87862")
SLATE = ramp("20202a", "30303c", "444452", "5c5c6c", "787888", "9a9aa8")
THATCH = ramp("5a3e22", "80592e", "a87c3e", "caa054", "e6c678", "f6e2a4")
TIMBER = ramp("2e1c1a", "46291f", "62392a", "83503a", "a56c4c")
GLASS = ramp("2a4a5a", "3e6e7a", "5c9a9c", "8ec8c0", "c4ecdf", "f0fff8")
GLOW = ramp("b25a17", "e08a22", "f6b93b", "ffe07a", "fff6d2")


def tone(r, k):
    """A colour between the steps of a ramp, in thirds, so shading stays soft but never muddy."""
    k = max(0.0, min(len(r) - 1.0, round(k * 3) / 3.0))
    i = int(k)
    return r[i] if i >= len(r) - 1 else mix(r[i], r[i + 1], k - i)


def finish(p):
    p.outline(INK)
    return p


# --- roofs ------------------------------------------------------------------------------

def shingle(x, y, x0, x1, y0, y1, r, seed, wide=6, tall=4):
    """One pixel of a roof laid in overlapping rows, counted from the eave up."""
    row = (y1 - y) // tall
    dy = tall - 1 - (y1 - y) % tall
    xx = x - x0 + (row % 2) * (wide // 2) + 600
    col, dx = xx // wide, xx % wide
    k = 2.55 + (hash2(col, row, seed) - 0.5) * 0.8
    k += (0.5 - (x - x0) / max(1.0, x1 - x0)) * 0.9 + (0.45 - (y - y0) / max(1.0, y1 - y0)) * 0.6
    if dy == 0:
        k -= 0.75
    elif dy == tall - 1:
        k += 0.35
    if dx == 0:
        k -= 0.85
    if dy == tall - 1 and dx in (0, wide - 1):
        k -= 0.6
    return tone(r, k)


def slope(p, x0, x1, y0, y1, r, seed=0, inset=0, wide=6, tall=4, trim=TIMBER, ridge=True):
    """The side of a roof that faces you, from the ridge at y0 to the eave at y1."""
    for y in range(y0, y1 + 1):
        cut = int(round((y1 - y) / max(1.0, y1 - y0) * inset))
        for x in range(x0 + cut, x1 - cut + 1):
            p.set(x, y, shingle(x, y, x0, x1, y0, y1, r, seed, wide, tall))
        if trim and not inset:
            for i, c in ((0, trim[3]), (1, trim[1])):
                p.set(x0 + i, y, c)
                p.set(x1 - i, y, trim[2] if i == 0 else trim[0])
    if ridge:
        for x in range(x0 + inset, x1 - inset + 1):
            p.set(x, y0, tone(r, 4.2 if (x // 3) % 2 else 3.6))
            p.set(x, y0 + 1, tone(r, 3 if (x // 3) % 2 else 2.4))
            p.set(x, y0 + 2, tone(r, 0.8))


def thatch(p, x0, x1, y0, y1, seed=0, inset=4):
    """Straw, thick and round at the edges."""
    for y in range(y0, y1 + 1):
        t = (y - y0) / max(1.0, y1 - y0)
        cut = int(round(inset * (1 - math.sqrt(min(1, t * 1.6)))))
        for x in range(x0 + cut, x1 - cut + 1):
            k = 3.1 + (0.5 - (x - x0) / (x1 - x0)) * 1.1 + (0.4 - t) * 0.7
            k += (smooth_noise(x * 2.2, y * 0.5, 2.4, seed) - 0.5) * 1.8
            if (y1 - y) % 8 == 0 and y < y1 - 2:
                k -= 0.9
            if x - (x0 + cut) < 2 or (x1 - cut) - x < 2:
                k -= 0.5
            p.set(x, y, tone(THATCH, k))
    for x in range(x0 + 1, x1):
        if hash2(x, 3, seed) > 0.45:
            p.set(x, y1 + 1, tone(THATCH, 1.4 if x % 2 else 2.0))
    for x in range(x0 + inset + 1, x1 - inset):
        z = (x - x0) % 6
        p.set(x, y0, tone(THATCH, 4.6))
        p.set(x, y0 + 1 + min(z, 5 - z), tone(THATCH, 1))


def gable(p, cx, half, y0, y1, r, band=7, seed=0, trim=TIMBER):
    """A roof seen from its end: two slopes that meet at a peak, with the wall between them left open."""
    for y in range(y0, y1 + 1):
        out = (y - y0) / max(1.0, y1 - y0) * half
        inner = out - band
        for x in range(int(cx - out), int(cx + out) + 1):
            d = abs(x - cx)
            if d <= inner:
                continue
            side = -1 if x < cx else 1
            along = (out - d)
            k = (3.0 if side < 0 else 2.1) + (hash2(int(y // 3), side, seed) - 0.5) * 0.7
            if y % 3 == 0:
                k -= 0.9
            if along < 1.5:
                k += 0.8
            p.set(x, y, tone(r, k))
        if trim and inner > 0:
            for side in (-1, 1):
                p.set(int(round(cx + side * inner)), y, trim[3] if side < 0 else trim[1])
                p.set(int(round(cx + side * (inner - 1))), y, trim[1])
    p.set(cx, y0 - 1, tone(r, 4))
    p.set(cx, y0, tone(r, 4))


def eave(p, x0, x1, y, r, shade_to=4):
    """The edge of the roof, the beam ends under it and the shadow it throws on the wall."""
    for x in range(x0, x1 + 1):
        p.set(x, y, tone(r, 0.4))
        c = p.get(x, y + 1)
        if c[3]:
            p.set(x, y + 1, TIMBER[0] if (x - x0) % 6 not in (2, 3) else TIMBER[3])
        for k in range(2, 2 + shade_to):
            c = p.get(x, y + k)
            if c[3]:
                p.set(x, y + k, darker(c, 0.42 - (k - 2) * 0.1))


def chimney(p, x, y0, y1, w=7, r=BRICK):
    for y in range(y0, y1 + 1):
        for i in range(w):
            joint = (y - y0) % 3 == 2 or (i + ((y - y0) // 3 % 2) * 2) % 4 == 0
            k = 1.1 if joint else 2.6 + (hash2(i // 4, (y - y0) // 3, x) - 0.5)
            p.set(x + i, y, tone(r, k + (0.7 if i < 2 else -0.7 if i >= w - 2 else 0)))
    p.hline(x - 1, x + w, y0 - 1, P.STONE[3])
    p.hline(x - 1, x + w, y0 - 2, P.STONE[4])
    p.hline(x + 1, x + w - 2, y0 - 3, INK)


# --- walls ------------------------------------------------------------------------------

def wall_light(x, x0, x1):
    """Lighter on the left, darker around the right-hand corner."""
    t = (x - x0) / max(1.0, x1 - x0)
    return 0.35 - 0.7 * t - (0.5 if t > 0.93 else 0) + (0.25 if t < 0.05 else 0)


def plaster(p, x0, x1, y0, y1, r=PLASTER, seed=0):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            k = 2.7 + wall_light(x, x0, x1) + (smooth_noise(x, y, 5, seed) - 0.5) * 0.7
            p.set(x, y, tone(r, k))
    # where the plaster has come off, the bricks show
    for i in range(2):
        bx = x0 + 4 + int(hash2(i, seed, 1) * (x1 - x0 - 12))
        by = y0 + 5 + int(hash2(i, seed, 2) * max(1, y1 - y0 - 10))
        for (dx, dy, n) in ((0, 0, 3), (4, 0, 2), (-1, 2, 2), (2, 2, 3)):
            for k in range(n):
                p.set(bx + dx + k, by + dy, tone(r, 1.3))


def frame(p, x0, x1, y0, y1, posts, rails=(), braces=(), r=TIMBER):
    """Timber over plaster: posts, rails and slanting braces (x, y, x, y)."""
    for (ax, ay, bx, by) in braces:
        p.line(ax, ay, bx, by, r[2])
        p.line(ax + 1, ay, bx + 1, by, r[1])
    for y in rails:
        p.hline(x0, x1, y, r[3])
        p.hline(x0, x1, y + 1, r[1])
    for x in posts:
        for y in range(y0, y1 + 1):
            p.set(x, y, r[3])
            p.set(x + 1, y, r[2])
            p.set(x + 2, y, r[1])


def logs(p, x0, x1, y0, y1, r=P.WOOD, seed=0):
    for y in range(y0, y1 + 1):
        row, dy = (y1 - y) // 4, 3 - (y1 - y) % 4
        for x in range(x0, x1 + 1):
            k = (3.1, 2.5, 1.9, 0.6)[dy] + wall_light(x, x0, x1) * 0.8
            if smooth_noise(x * 0.4, y * 3, 2, seed + row) > 0.72:
                k -= 0.5
            p.set(x, y, tone(r, k))
        # the logs cross at the corners and show their ends
        for (cx, out) in ((x0, -1), (x1, 1)):
            if dy < 3:
                p.set(cx + out, y, tone(r, 3.6 if dy == 1 else 2.8))
                p.set(cx, y, tone(r, 2.2 if dy == 1 else 3.2))


def ashlar(p, x0, x1, y0, y1, r=P.STONE, seed=0, wide=9, tall=5, mid=2.7):
    """Cut stone in even rows."""
    for y in range(y0, y1 + 1):
        row, dy = (y1 - y) // tall, tall - 1 - (y1 - y) % tall
        for x in range(x0, x1 + 1):
            xx = x - x0 + (row % 2) * (wide // 2) + 900
            col, dx = xx // wide, xx % wide
            k = mid + wall_light(x, x0, x1) + (hash2(col, row, seed) - 0.5) * 0.7
            if dy == tall - 1 or dx == 0:
                k -= 1.1
            elif dy == 0 or dx == 1:
                k += 0.4
            p.set(x, y, tone(r, k))


def boards(p, x0, x1, y0, y1, r, seed=0, wide=5):
    for x in range(x0, x1 + 1):
        col, dx = (x - x0) // wide, (x - x0) % wide
        for y in range(y0, y1 + 1):
            k = 2.6 + wall_light(x, x0, x1) + (hash2(col, 1, seed) - 0.5) * 0.6
            if dx == wide - 1:
                k -= 1.3
            elif dx == 0:
                k += 0.4
            if smooth_noise(x * 3, y * 0.35, 2.2, seed + col) > 0.76:
                k -= 0.45
            p.set(x, y, tone(r, k))


def plinth(p, x0, x1, y, tall=4, r=P.STONE, seed=5):
    """The stones a house stands on."""
    for yy in range(y - tall + 1, y + 1):
        for x in range(x0, x1 + 1):
            xx = x - x0 + (3 if (y - yy) >= tall / 2 else 0)
            k = 2.4 + wall_light(x, x0, x1) * 0.7 + (hash2(xx // 6, yy // 3, seed) - 0.5) * 0.8
            if xx % 6 == 0 or yy == y - tall // 2:
                k -= 0.9
            if yy == y - tall + 1:
                k = 3.6 + wall_light(x, x0, x1)
            p.set(x, yy, tone(r, k))


# --- windows and doors --------------------------------------------------------------------

def window(p, x, y, w=9, h=9, wood=TIMBER, shutters=None, flowers=None, arched=False, glow=GLOW, dark=False):
    """A window with its corner at (x, y); shutters and the flower box lie outside of w and h."""
    lit = SLATE if dark else glow
    for yy in range(h):
        for xx in range(w):
            edge = xx in (0, w - 1) or yy in (0, h - 1)
            if arched and yy == 0 and xx in (0, 1, w - 2, w - 1):
                if xx in (0, w - 1):
                    continue
                edge = True
            if arched and yy == 1 and xx in (1, w - 2):
                edge = True
            if edge:
                c = wood[3] if yy == 0 or xx == 0 else wood[1]
            elif xx == w // 2 or yy == h // 2:
                c = wood[2]
            else:
                c = tone(lit, 3.4 - (xx + yy) / (w + h) * 2.6)
            p.set(x + xx, y + yy, c)
    p.hline(x - 1, x + w, y + h, wood[3])
    p.hline(x - 1, x + w, y + h + 1, wood[0])
    if shutters:
        for side in (-1, 1):
            sx = x - 4 if side < 0 else x + w
            for yy in range(h):
                for i in range(4):
                    k = 2.6 + (0.6 if i == 0 else -0.7 if i == 3 else 0) - (0.9 if yy % 3 == 2 else 0)
                    p.set(sx + i, y + yy, tone(shutters, k))
    if flowers:
        for i in range(-1, w + 1):
            p.set(x + i, y + h + 1, P.LEAF[3] if (i + x) % 3 else P.LEAF[4])
            p.set(x + i, y + h + 2, P.WOOD[2] if i % 4 else P.WOOD[1])
            if (i * 7 + x) % 3 != 1:
                p.set(x + i, y + h + (0 if (i + x) % 2 else 1), flowers[(i + x) % len(flowers)])


def door(p, cx, base, w=10, h=15, wood=TIMBER, leaf=P.WOOD, arched=True, step=True, glass=False):
    """A door that stands on the ground at row base."""
    x0 = cx - w // 2
    for yy in range(h):
        y = base - h + 1 + yy
        cut = (2 if yy == 0 else 1 if yy == 1 else 0) if arched else 0
        for xx in range(cut, w - cut):
            edge = xx < cut + 1 or xx >= w - cut - 1 or yy == 0 or (arched and yy == 1 and xx in (cut, w - cut - 1))
            if edge:
                c = wood[4] if xx < w // 2 and yy else wood[3] if yy == 0 else wood[1]
            else:
                k = 2.2 + (0.4 if xx < w // 2 else -0.3) - (0.9 if xx % 3 == 0 else 0)
                c = tone(leaf, k)
            p.set(x0 + xx, y, c)
    if glass:
        for (dx, dy) in ((3, 4), (4, 4), (5, 4), (6, 4), (3, 5), (4, 5), (5, 5), (6, 5)):
            if dx < w - 2:
                p.set(x0 + dx, base - h + 1 + dy, GLOW[3 if dx < 5 else 2])
    p.set(x0 + w - 3, base - h // 2 + 1, P.GOLD[4])
    p.set(x0 + w - 3, base - h // 2 + 2, P.GOLD[1])
    for y in (base - h + 5, base - 3):
        p.set(x0 + 1, y, P.STONE[1])
        p.set(x0 + 2, y, P.STONE[1])
    if step:
        p.hline(x0 - 1, x0 + w, base, P.STONE[4])
        p.hline(x0 - 1, x0 + w, base + 1, P.STONE[2])


def wall_lamp(p, x, y):
    """A small lantern on a hook."""
    p.hline(x - 1, x + 1, y, TIMBER[0])
    p.set(x, y - 1, TIMBER[0])
    for (dx, dy, c) in ((-1, 1, 3), (0, 1, 4), (1, 1, 3), (-1, 2, 2), (0, 2, 3), (1, 2, 2)):
        p.set(x + dx, y + dy, GLOW[c])
    p.hline(x - 1, x + 1, y + 3, TIMBER[0])


ICONS = {
    "coin": ["..gg..", ".gGGg.", "gGyGGg", "gGGGGg", ".gGGg.", "..gg.."],
    "book": ["rrr.rrr", "rwwrwwr", "rwwrwwr", "rwwrwwr", ".rrrrr."],
    "mug": ["wwww..", "ayyaww", "ayya.w", "ayyaw.", "aaaa.."],
    "anvil": ["ssssss", ".Sssss", "..Ss..", "..Ss..", ".SSss."],
    "bag": ["..aa..", ".a..a.", "rrrrrr", "rRrrrr", "rRrrrr", ".rrrr."],
    "flame": ["..e...", ".ee.e.", ".eyee.", "eyyye.", ".eye.."],
    "gear": [".s.s..", "sssss.", ".s.ss.", "sssss.", ".s.s.."],
}
ICON_COLOURS = {"g": P.GOLD[1], "G": P.GOLD[3], "y": P.LANTERN[5], "r": P.RED[2], "R": P.RED[4], "w": P.BONE[4], "a": P.LANTERN[2],
                "s": P.STONE[4], "S": P.STONE[2], "e": P.EMBER[4]}


def sign(p, x, y, icon, out=1):
    """A board on an iron arm; x is where the arm leaves the wall."""
    p.hline(min(x, x + out * 13), max(x, x + out * 13), y, P.STONE[1])
    p.set(x + out * 2, y + 1, P.STONE[1])
    left = x + (2 if out > 0 else -13)
    for yy in range(9):
        for xx in range(11):
            edge = xx in (0, 10) or yy in (0, 8)
            p.set(left + xx, y + 2 + yy, P.WOOD[4 if yy == 0 or xx == 0 else 1] if edge else P.WOOD[2])
    p.set(left + 2, y + 1, P.STONE[1])
    p.set(left + 8, y + 1, P.STONE[1])
    rows = ICONS[icon]
    ox = left + 1 + (9 - len(rows[0])) // 2
    oy = y + 3 + (7 - len(rows)) // 2
    p.grid(rows, ICON_COLOURS, ox, oy)


def board(p, cx, y, w, icon, colour=P.WOOD):
    """A painted board flat over the door."""
    for yy in range(8):
        for xx in range(w):
            edge = xx in (0, w - 1) or yy in (0, 7)
            p.set(cx - w // 2 + xx, y + yy, colour[4 if yy == 0 or xx == 0 else 1] if edge else colour[2])
    rows = ICONS[icon]
    p.grid(rows, ICON_COLOURS, cx - len(rows[0]) // 2, y + 4 - (len(rows) + 1) // 2)


def ivy(p, spots, seed=0):
    """Green that climbs: each spot is (x, y, how far)."""
    for i, (x, y, n) in enumerate(spots):
        for k in range(n):
            xx = x + int(smooth_noise(k, i, 2.5, seed) * 5) - 2
            for (dx, dy) in ((0, 0), (1, 0), (0, 1), (-1, 0)):
                if hash2(xx + dx, y + k + dy, seed) > 0.25 and p.get(xx + dx, y + k + dy)[3]:
                    p.set(xx + dx, y + k + dy, P.LEAF[2 + (dx <= 0) + (hash2(xx, k + dy, seed + 1) > 0.6)])


def moss(p, x0, x1, y0, y1, seed=0, much=0.66, r=P.MOSS):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            n = smooth_noise(x, y, 5, seed)
            if n > much and p.get(x, y)[3]:
                p.set(x, y, r[3] if smooth_noise(x, y - 1, 5, seed) <= much else r[2])


# --- one by one ---------------------------------------------------------------------------

def hearth_house():
    """Home: blue slate, warm plaster, flowers under the windows, smoke in the chimney."""
    p = Pix(58, 60)
    blue = ramp("243250", "33486e", "466490", "6286b2", "8aaccf", "b8d2e8")
    base = 57
    chimney(p, 42, 5, 24)
    plaster(p, 3, 54, 34, base, PLASTER, 4)
    frame(p, 3, 54, 34, base, (3, 19, 36, 52), rails=(36,), braces=((6, 55, 18, 38), (51, 55, 39, 38)))
    slope(p, 0, 57, 8, 33, blue, 3)
    # a little gable in the roof with a round window
    gable(p, 20, 9, 9, 22, blue, 4, 8)
    for y in range(15, 24):
        for x in range(20 - (y - 13) + 3, 20 + (y - 13) - 2):
            if 13 < x < 27:
                p.set(x, y, tone(PLASTER, 2.6))
    p.ellipse(20.5, 19.5, 3, 3, TIMBER[2])
    p.ellipse(20.5, 19.5, 2, 2, GLOW[3])
    p.set(20, 19, GLOW[4])
    eave(p, 0, 57, 34, blue)
    plinth(p, 2, 55, base, 3)
    window(p, 8, 41, flowers=(P.PINK[3], P.PINK[4], P.LANTERN[4]))
    window(p, 41, 41, flowers=(P.LANTERN[4], P.RED[3], P.PINK[4]))
    door(p, 29, base, 11, 16, leaf=P.TEAL, glass=True)
    wall_lamp(p, 37, 41)
    ivy(p, ((53, 35, 14), (51, 35, 8)), 3)
    return finish(p), 29, base + 1


def house_cottage():
    """A thatched cottage, roof pulled low over the door."""
    p = Pix(58, 56)
    base = 53
    chimney(p, 40, 6, 22, 7, P.STONE)
    plaster(p, 4, 53, 30, base, CREAM, 9)
    frame(p, 4, 53, 30, base, (4, 51), rails=(43,), braces=((8, 52, 14, 45), (49, 52, 43, 45)))
    thatch(p, 0, 57, 7, 32, 5)
    # the straw curls up over the door
    for x in range(21, 38):
        lift = int(round(math.sqrt(max(0, 1 - ((x - 29) / 8.5) ** 2)) * 5))
        for y in range(33 - lift, 34):
            p.set(x, y, tone(CREAM, 1.8))
        for k in range(3):
            p.set(x, 32 - lift - k, tone(THATCH, 2.2 + k * 0.7))
    for x in range(2, 56):
        if not 20 < x < 38:
            for k in range(1, 4):
                c = p.get(x, 33 + k)
                if c[3]:
                    p.set(x, 33 + k, darker(c, 0.4 - k * 0.1))
    plinth(p, 3, 54, base, 3)
    window(p, 9, 38, 8, 8, shutters=P.RED, flowers=(P.RED[3], P.LANTERN[4]))
    window(p, 41, 38, 8, 8, shutters=P.RED, flowers=(P.LANTERN[4], P.RED[3]))
    door(p, 29, base, 10, 16, leaf=P.RED)
    ivy(p, ((5, 34, 12),), 8)
    return finish(p), 29, base + 1


def house_town():
    """A tall town house: stone below, timber above, a violet roof with two dormers."""
    p = Pix(66, 66)
    base = 63
    v = P.VIOLET
    chimney(p, 50, 6, 24)
    ashlar(p, 3, 62, 50, base, P.STONE, 3)
    plaster(p, 3, 62, 36, 49, CREAM, 12)
    frame(p, 3, 62, 36, 49, (3, 16, 31, 46, 60), rails=(48,), braces=((6, 47, 15, 38), (59, 47, 49, 38)))
    slope(p, 0, 65, 9, 35, v, 7)
    for cx in (17, 48):
        gable(p, cx, 8, 13, 24, v, 4, cx)
        p.rect(cx - 4, 20, 9, 8, tone(CREAM, 2.4))
        window(p, cx - 3, 19, 7, 8)
    eave(p, 0, 65, 36, v, 3)
    for x in range(3, 63):
        p.set(x, 50, darker(p.get(x, 50), 0.4))
    window(p, 20, 39, 8, 7)
    window(p, 36, 39, 8, 7)
    window(p, 9, 53, 9, 7)
    window(p, 48, 53, 9, 7)
    door(p, 33, base, 11, 14, leaf=v)
    wall_lamp(p, 24, 52)
    wall_lamp(p, 42, 52)
    return finish(p), 33, base + 1


def house_shop():
    """The shop: striped awning, goods in a wide window."""
    p = Pix(66, 64)
    base = 61
    r = P.RED
    plaster(p, 3, 62, 34, base, PLASTER, 21)
    frame(p, 3, 62, 34, base, (3, 60), rails=())
    # the end of the house looks at the street
    for y in range(12, 35):
        w = int((y - 6) * 1.12)
        for x in range(33 - w, 33 + w + 1):
            if 3 <= x <= 62:
                p.set(x, y, tone(PLASTER, 2.9 + wall_light(x, 3, 62)))
    frame(p, 12, 53, 27, 28, (), rails=(27,))
    p.line(33, 14, 33, 27, TIMBER[2])
    p.line(34, 14, 34, 27, TIMBER[1])
    p.line(20, 27, 32, 17, TIMBER[2])
    p.line(47, 27, 35, 17, TIMBER[2])
    gable(p, 33, 33, 4, 34, r, 8, 6)
    window(p, 29, 17, 9, 8, arched=True)
    # awning
    for x in range(5, 61):
        c = P.BONE if ((x - 5) // 5) % 2 else r
        for y in range(36, 43):
            k = 3.4 - (y - 36) * 0.22 + (0.3 if x < 33 else -0.1)
            p.set(x, y, tone(c, k))
        drop = (0, 1, 2, 1, 0)[(x - 5) % 5]
        for k in range(drop):
            p.set(x, 43 + k, tone(c, 1.6))
        p.set(x, 35, TIMBER[1])
        for y in range(44, 48):
            q = p.get(x, y)
            if q[3] and y > 43 + drop:
                p.set(x, y, darker(q, 0.38 - (y - 44) * 0.08))
    window(p, 8, 47, 18, 9, wood=P.WOOD)
    for i, c in enumerate((P.RED[3], P.LANTERN[3], P.GRASS[4], P.PINK[3], P.TEAL[4])):
        p.rect(10 + i * 3, 53, 2, 2, c)
    window(p, 46, 48, 10, 8, wood=P.WOOD, flowers=(P.PINK[3], P.LANTERN[4]))
    plinth(p, 2, 63, base, 3)
    door(p, 36, base, 11, 15, leaf=r, glass=True)
    return finish(p), 33, base + 1


def house_bank():
    """The bank: cut stone, columns, a golden roof that nobody needed."""
    p = Pix(66, 62)
    base = 59
    g = P.GOLD
    pale = ramp("6a6680", "8c88a2", "b0adc2", "d0cede", "eeedf6")
    ashlar(p, 3, 62, 30, base, pale, 9)
    slope(p, 0, 65, 6, 23, ramp("6b4612", "96671a", "c48f2a", "e6b945", "f8d874", "fff0a3"), 4, inset=9)
    # the front: a stone triangle with a coin in it
    for y in range(14, 31):
        w = int((y - 13) * 2.0)
        for x in range(33 - w, 34 + w):
            if 0 <= x <= 65:
                edge = abs(x - 33) > w - 3 or y > 28
                p.set(x, y, tone(pale, 3.7 if edge and x < 33 else 2.9 if edge else 2.2))
    p.ellipse(33.5, 24, 5, 4.6, g[1])
    p.ellipse(33.5, 24, 4, 3.6, g[3])
    p.set(32, 22, g[4])
    p.vline(33, 22, 26, g[1])
    for x in range(1, 65):
        p.set(x, 31, pale[4])
        p.set(x, 32, pale[1])
        for k in range(3):
            c = p.get(x, 33 + k)
            p.set(x, 33 + k, darker(c, 0.4 - 0.1 * k))
    for cx in (6, 20, 43, 57):
        for y in range(33, base - 1):
            for i, k in enumerate((3.4, 4, 3, 2, 1)):
                p.set(cx - 2 + i, y, tone(pale, k))
        p.hline(cx - 3, cx + 3, 33, pale[4])
        p.hline(cx - 3, cx + 3, 34, pale[2])
        p.hline(cx - 3, cx + 3, base - 2, pale[3])
    window(p, 10, 39, 7, 11, wood=g, arched=True)
    window(p, 47, 39, 7, 11, wood=g, arched=True)
    plinth(p, 1, 64, base, 3, pale)
    door(p, 32, base, 13, 18, wood=g, leaf=P.WOOD)
    p.vline(32, base - 15, base - 1, TIMBER[0])
    return finish(p), 33, base + 1


def house_library():
    """The library: tall arched windows, a teal roof and a round tower stuck to its side."""
    p = Pix(66, 70)
    base = 67
    t = P.TEAL
    lilac = ramp("4a3a5a", "64507a", "80699a", "9d86b6", "bca8d0")
    ashlar(p, 3, 48, 40, base, lilac, 6, 8, 5)
    slope(p, 0, 50, 13, 39, t, 9)
    eave(p, 0, 50, 40, t, 3)
    for x in (6, 17, 35):
        window(p, x, 45, 8, 14, arched=True)
    door(p, 30, base, 9, 15, leaf=t, arched=True)
    plinth(p, 2, 49, base, 3)
    # the tower
    ashlar(p, 47, 63, 26, base, lilac, 7, 6, 5, 2.9)
    for x in range(47, 64):
        for y in range(26, base + 1):
            k = (x - 47) / 16
            if k < 0.15:
                p.set(x, y, lighter(p.get(x, y), 0.12))
            elif k > 0.72:
                p.set(x, y, darker(p.get(x, y), 0.22))
    for y in range(3, 27):
        w = (y - 3) * 10.4 / 23
        for x in range(int(55.5 - w), int(55.5 + w) + 1):
            d = (x - 55.5) / max(1.0, w)
            k = 2.9 - d * 1.2 - (0.9 if (26 - y) % 4 == 0 else 0) + (hash2(int(d * 3 + 4), y // 4, 2) - 0.5) * 0.6
            p.set(x, y, tone(t, k))
    p.set(55, 2, P.GOLD[3])
    p.set(55, 1, P.GOLD[4])
    for x in range(46, 65):
        c = p.get(x, 28)
        p.set(x, 27, t[0])
        p.set(x, 28, darker(c, 0.4))
        p.set(x, 29, darker(p.get(x, 29), 0.25))
    window(p, 52, 33, 7, 10, arched=True)
    window(p, 52, 50, 7, 9, arched=True)
    plinth(p, 46, 64, base, 3)
    board(p, 30, 42, 13, "book")
    ivy(p, ((4, 41, 18), (62, 30, 20)), 12)
    return finish(p), 33, base + 1


def house_smith():
    """The smithy: a wide chimney that glows, an open front, soot everywhere."""
    p = Pix(66, 62)
    base = 59
    chimney(p, 8, 5, 30, 12, P.STONE)
    ashlar(p, 3, 62, 34, base, SLATE, 4, 8, 5, 3)
    slope(p, 0, 65, 11, 33, SLATE, 13)
    chimney(p, 8, 5, 22, 12, P.STONE)
    for (x, y) in ((10, 1), (13, 0), (16, 1), (12, 2), (15, 2)):
        p.set(x, y, P.EMBER[4])
    eave(p, 0, 65, 34, SLATE)
    # the forge mouth glows out of the open front
    for y in range(41, base):
        for x in range(8, 29):
            d = math.hypot(x - 18, (y - base + 2) * 1.1)
            p.set(x, y, tone(P.EMBER, 5 - d / 3.6) if d < 17 else P.EMBER[0])
    for x in range(8, 29):
        for k in range(2):
            p.set(x, 40 + k, TIMBER[3 - k * 2])
    for y in range(41, base):
        p.set(7, y, TIMBER[3])
        p.set(8, y, TIMBER[1])
        p.set(28, y, TIMBER[3])
        p.set(29, y, TIMBER[1])
    p.rect(14, base - 6, 10, 3, INK)
    p.rect(17, base - 3, 4, 3, INK)
    window(p, 48, 42, 9, 8, glow=P.EMBER)
    door(p, 39, base, 11, 15, leaf=SLATE, arched=False)
    sign(p, 46, 35, "anvil")
    plinth(p, 30, 63, base, 3)
    p.hline(3, 29, base, P.STONE[1])
    return finish(p), 33, base + 1


def house_inn():
    """The inn: two floors of timber frame, a mug on a sign and light in every window."""
    p = Pix(82, 72)
    base = 69
    m = P.MOSS
    chimney(p, 60, 5, 22)
    chimney(p, 14, 7, 22)
    plaster(p, 3, 78, 36, 54, CREAM, 31)
    logs(p, 4, 77, 55, base, P.WOOD, 3)
    frame(p, 3, 78, 36, 54, (3, 21, 39, 58, 76), rails=(37, 53),
          braces=((6, 52, 20, 40), (75, 52, 61, 40)))
    slope(p, 0, 81, 9, 35, m, 15)
    gable(p, 41, 14, 8, 27, m, 5, 3)
    for y in range(16, 30):
        w = min(8, (y - 14))
        for x in range(41 - w, 41 + w + 1):
            p.set(x, y, tone(CREAM, 2.7))
    window(p, 37, 19, 9, 9, arched=True)
    eave(p, 0, 81, 36, m, 3)
    for x in (9, 26, 45, 64):
        window(p, x, 41, 9, 9, flowers=(P.RED[3], P.LANTERN[4], P.PINK[4]) if x in (9, 64) else None)
    for x in range(3, 79):
        p.set(x, 55, darker(p.get(x, 55), 0.35))
    window(p, 11, 57, 10, 8, wood=TIMBER)
    window(p, 61, 57, 10, 8, wood=TIMBER)
    door(p, 41, base, 13, 14, leaf=m)
    wall_lamp(p, 31, 58)
    wall_lamp(p, 51, 58)
    sign(p, 53, 55, "mug")
    plinth(p, 3, 78, base, 2)
    return finish(p), 41, base + 1


def town_hall():
    """The town hall: steps, columns, banners, and the clock everybody sets their watch by."""
    p = Pix(98, 88)
    base = 85
    v = P.VIOLET
    pale = ramp("4c4866", "6a6684", "8e8aa6", "b4b1c6", "d8d6e4")
    ashlar(p, 3, 94, 46, base, pale, 14, 10, 6)
    slope(p, 0, 97, 16, 45, v, 17, inset=15)
    # clock tower over the front door
    ashlar(p, 38, 60, 20, base, pale, 15, 8, 6, 2.9)
    for y in range(3, 21):
        w = (y - 2) * 14 / 18
        for x in range(int(49 - w), int(49 + w) + 1):
            d = (x - 49) / max(1.0, w)
            k = 3 - d * 1.2 - (0.9 if (20 - y) % 4 == 0 else 0) + (hash2(int(d * 3 + 4), y // 4, 4) - 0.5) * 0.6
            p.set(x, y, tone(v, k))
    p.vline(49, 0, 3, P.GOLD[2])
    p.set(50, 0, P.RED[3])
    p.set(51, 0, P.RED[3])
    p.set(50, 1, P.RED[2])
    for x in range(35, 64):
        p.set(x, 21, v[0])
        p.set(x, 22, darker(p.get(x, 22), 0.4) if p.get(x, 22)[3] else None)
    p.ellipse(49.5, 32.5, 9, 9, P.GOLD[1])
    p.ellipse(49.5, 32.5, 8, 8, P.GOLD[3])
    p.ellipse(49.5, 32.5, 6.6, 6.6, P.BONE[4])
    for k in range(12):
        a = k / 12 * math.pi * 2
        p.set(int(49.5 + math.cos(a) * 5.6), int(32.5 + math.sin(a) * 5.6), P.WOOD[1])
    p.line(49, 32, 49, 28, INK)
    p.line(49, 32, 52, 34, INK)
    eave(p, 0, 37, 46, v, 3)
    eave(p, 61, 97, 46, v, 3)
    for x in range(37, 62):
        p.set(x, 46, pale[4])
        p.set(x, 47, pale[1])
    for x in (9, 23, 67, 81):
        window(p, x, 53, 9, 16, arched=True)
    for (x, c) in ((18, P.RED), (76, P.RED)):
        for y in range(50, 70):
            for i in range(4):
                if y < 67 + (i in (0, 3)) + 2 * (i in (1, 2)) - 1:
                    p.set(x + i, y, tone(c, 3.2 - i * 0.6))
        p.set(x + 1, 56, P.GOLD[4])
        p.set(x + 2, 57, P.GOLD[3])
    for cx in (41, 58):
        for y in range(50, base - 3):
            for i, k in enumerate((3.4, 4, 3, 1.6)):
                p.set(cx - 2 + i, y, tone(pale, k))
        p.hline(cx - 3, cx + 2, 49, pale[4])
        p.hline(cx - 3, cx + 2, 50, pale[1])
    door(p, 49, base - 2, 15, 22, wood=P.GOLD, leaf=P.WOOD, step=False)
    p.vline(49, base - 21, base - 3, TIMBER[0])
    p.set(47, base - 11, P.GOLD[4])
    plinth(p, 2, 36, base, 4, pale)
    plinth(p, 62, 95, base, 4, pale)
    for k in range(3):
        p.hline(38 - k * 2, 60 + k * 2, base - 2 + k, pale[4 - k])
    return finish(p), 49, base + 1


def barn():
    """The barn: red boards, white trim, big doors with a cross on each and hay under the roof."""
    p = Pix(82, 72)
    base = 69
    r = ramp("561722", "7a2230", "a23440", "bf4f4c", "d9735f")
    white = P.BONE
    boards(p, 4, 77, 30, base, r, 5)
    # a roof with a kink in it, seen from its end
    for y in range(4, 34):
        w = min(40, 20 + (y - 4) * 1.55 if y < 16 else 29 + (y - 14) * 0.62)
        for x in range(int(41 - w), int(41 + w) + 1):
            if abs(x - 41) > w - 7:
                side = x < 41
                k = (3.1 if side else 2.2) - (0.9 if y % 4 == 0 else 0) + (hash2(x // 4, y // 4, 5) - 0.5) * 0.5
                p.set(x, y, tone(P.WOOD, k))
            else:
                k = 2.6 + (hash2((x - 4) // 5, 1, 5) - 0.5) * 0.6 - (1.3 if (x - 4) % 5 == 4 else 0)
                p.set(x, y, tone(r, k + (0.2 if x < 41 else -0.2)))
        for s in (-1, 1):
            e = int(41 + s * (w - 7))
            if y > 8:
                p.set(e, y, white[4] if s < 0 else white[2])
                p.set(e - s, y, white[3] if s < 0 else white[1])
    # the loft
    p.rect(33, 16, 17, 13, white[3])
    p.rect(34, 17, 15, 11, INK)
    for x in range(34, 49):
        top = 23 + int(hash2(x, 2, 7) * 3)
        for y in range(top, 28):
            p.set(x, y, tone(THATCH, 3.4 - (y - top) * 0.3 + hash2(x, y, 3) * 0.8))
    p.hline(31, 51, 31, TIMBER[1])
    p.hline(31, 51, 30, white[4])
    # doors
    for (x0, x1) in ((24, 40), (42, 58)):
        for y in range(41, base):
            for x in range(x0, x1 + 1):
                edge = x in (x0, x1) or y in (41, 42, base - 1)
                p.set(x, y, white[4 if x == x0 or y == 41 else 2] if edge else tone(r, 1.9 - (0.8 if (x - x0) % 4 == 0 else 0)))
        p.line(x0 + 1, 43, x1 - 1, base - 2, white[3])
        p.line(x0 + 1, 44, x1 - 1, base - 1, white[1])
        p.line(x1 - 1, 43, x0 + 1, base - 2, white[4])
        p.line(x1 - 1, 44, x0 + 1, base - 1, white[1])
    p.vline(41, 41, base - 1, INK)
    p.set(39, 56, P.STONE[4])
    p.set(43, 56, P.STONE[4])
    for x in (3, 76):
        for y in range(33, base + 1):
            p.set(x, y, white[4] if x == 3 else white[2])
            p.set(x + 1, y, white[2] if x == 3 else white[1])
    window(p, 9, 45, 9, 9, wood=white)
    window(p, 64, 45, 9, 9, wood=white)
    p.hline(4, 77, base, r[0])
    return finish(p), 41, base + 1


def glasshouse():
    """A greenhouse: white iron, clear panes, and a small jungle pressed against them."""
    p = Pix(82, 60)
    base = 57
    iron = ramp("5a7a76", "86a8a2", "b4d0c8", "dcefe8", "ffffff")
    # what grows inside, then the glass over it
    for y in range(28, base):
        for x in range(4, 78):
            k = 2.0 - (y - 28) / 40
            p.set(x, y, tone(GLASS, k + (0.8 if (x + y) % 23 < 5 else 0)))
    for i in range(15):
        cx = 7 + i * 5
        top = 34 + int(hash2(i, 5, 1) * 12)
        rr = P.LEAF if i % 3 else P.MOSS
        for y in range(top, base):
            w = 3.2 * math.sin(min(1, (y - top + 1) / 7) * math.pi / 2)
            for x in range(int(cx - w), int(cx + w) + 1):
                if 4 <= x <= 77 and hash2(x, y, i) > 0.12:
                    p.set(x, y, tone(rr, 3.6 - (x - cx + 3) * 0.3 - (y - top) * 0.06 + (hash2(x, y, 9) - 0.5)))
        if i % 2 == 0:
            for k in range(3):
                p.set(cx - 2 + k * 2, top + 2 + (k * 5) % 7, (P.PINK[3], P.LANTERN[4], P.RED[3])[(i // 2 + k) % 3])
    # panes: the light lies across them in slanting bands
    for y in range(28, base):
        for x in range(4, 78):
            if (x + y) % 23 < 4:
                p.set(x, y, mix(p.get(x, y), GLASS[5], 0.38))
    for y in range(7, 28):
        cut = int((27 - y) * 0.45)
        for x in range(cut, 82 - cut):
            t = (y - 7) / 20
            c = tone(GLASS, 3.9 - t * 1.5 - (x / 82) * 0.7)
            if smooth_noise(x, y, 7, 3) > 0.62 and t > 0.35:
                c = mix(c, P.LEAF[3], 0.45)
            if (x + y) % 23 < 4:
                c = mix(c, GLASS[5], 0.6)
            p.set(x, y, c)
    for i in range(9):
        x0 = 9 + i * 8
        p.line(41 + int((x0 - 41) * 0.78), 7, x0, 27, iron[3])
    for y in (13, 20):
        cut = int((27 - y) * 0.45)
        p.hline(cut, 81 - cut, y, iron[2])
    p.hline(9, 72, 6, iron[4])
    p.hline(9, 72, 7, iron[1])
    for k in range(5):
        p.set(13 + k * 14, 5, iron[4])
        p.set(13 + k * 14, 4, iron[3])
    p.hline(0, 81, 27, iron[4])
    p.hline(0, 81, 28, iron[1])
    for x in range(4, 79, 8):
        p.vline(x, 29, base - 4, iron[4])
        p.vline(x + 1, 29, base - 4, iron[1])
    p.hline(4, 77, 40, iron[3])
    plinth(p, 3, 78, base, 4)
    for y in range(37, base + 1):
        for x in range(35, 48):
            edge = x in (35, 36, 46, 47) or y in (37, 38)
            if edge:
                p.set(x, y, iron[4] if x < 41 else iron[2])
    for y in range(39, base):
        for x in range(37, 46):
            p.set(x, y, tone(GLASS, 3.2 - (y - 39) * 0.06 + (0.9 if (x + y) % 9 < 2 else 0)))
    p.vline(41, 39, base - 1, iron[3])
    p.set(43, 48, P.GOLD[3])
    p.hline(34, 48, base, P.STONE[4])
    return finish(p), 41, base + 1


def dwarf_house():
    """A dwarf's front door: a stone face, a round door with a brass rim, a stubby roof."""
    p = Pix(58, 54)
    base = 51
    e = ramp("3a2422", "553327", "76482f", "9a6540", "bd8656", "dcae7a")
    chimney(p, 41, 5, 20, 8, P.STONE)
    ashlar(p, 3, 54, 27, base, P.STONE, 8, 9, 5)
    slope(p, 0, 57, 9, 26, e, 5, wide=7, tall=5)
    eave(p, 0, 57, 27, e)
    for r, c in ((10.5, P.GOLD[1]), (9.4, P.GOLD[3]), (8.2, P.WOOD[1])):
        p.ellipse(29.5, base - 7.5, r, r, c)
    for y in range(base - 15, base):
        for x in range(21, 38):
            if (x - 29.5) ** 2 + (y - base + 7.5) ** 2 < 56:
                p.set(x, y, tone(P.WOOD, 2.6 - (0.9 if x % 4 == 0 else 0) - (x - 21) * 0.04))
    p.set(33, base - 7, P.GOLD[4])
    p.set(33, base - 6, P.GOLD[1])
    for k in range(6):
        a = k / 6 * math.pi * 2 + 0.3
        p.set(int(29.5 + math.cos(a) * 9.6), int(base - 7.5 + math.sin(a) * 9.6), P.GOLD[4])
    plinth(p, 2, 55, base, 3)
    p.rect(22, base - 1, 15, 2, P.STONE[3])
    p.hline(22, 36, base - 1, P.STONE[4])
    for x in (7, 43):
        p.ellipse(x + 4, 37, 4.6, 4.6, P.GOLD[1])
        p.ellipse(x + 4, 37, 3.4, 3.4, GLOW[2])
        p.ellipse(x + 3.4, 36.4, 2, 2, GLOW[3])
        p.vline(x + 3, 33, 40, P.GOLD[1])
        p.hline(x, x + 7, 37, P.GOLD[1])
    p.hline(19, 21, 31, P.GOLD[2])
    for (x, y) in ((28, 29), (30, 29), (27, 30), (29, 30), (31, 30), (28, 31), (30, 31)):
        p.set(x, y, P.GOLD[3])
    p.hline(19, 21, 31, P.STONE[2])
    return finish(p), 29, base + 1


def stilt_house():
    """A house in the swamp: on legs, with a ladder, a jetty and moss up to the ridge."""
    p = Pix(58, 64)
    base = 61
    for x in (6, 20, 36, 50):
        for y in range(40, base + 1):
            p.set(x, y, P.WOOD[3])
            p.set(x + 1, y, P.WOOD[2])
            p.set(x + 2, y, P.WOOD[1])
    p.line(8, 44, 21, 57, P.WOOD[1])
    p.line(37, 57, 51, 44, P.WOOD[1])
    p.line(22, 44, 8, 57, P.WOOD[2])
    p.line(51, 57, 37, 44, P.WOOD[2])
    for y in range(41, base):
        p.set(26, y, P.WOOD[4])
        p.set(32, y, P.WOOD[2])
        if y % 4 == 1:
            p.hline(27, 31, y, P.WOOD[3])
    boards(p, 4, 53, 24, 38, P.WOOD, 7)
    slope(p, 0, 57, 5, 23, P.MOSS, 21, tall=4)
    moss(p, 2, 55, 5, 22, 6, 0.72, P.LEAF)
    for x in range(1, 57):
        n = int(hash2(x, 4, 9) * 5) if x % 3 == 0 else 0
        for k in range(n):
            p.set(x, 25 + k, P.MOSS[2 if k < n - 1 else 3])
    eave(p, 0, 57, 24, P.MOSS, 3)
    p.hline(1, 56, 39, P.WOOD[4])
    p.hline(1, 56, 40, P.WOOD[2])
    p.hline(1, 56, 41, P.WOOD[0])
    window(p, 9, 28, 8, 7)
    window(p, 41, 28, 8, 7)
    door(p, 29, 38, 9, 12, step=False, leaf=P.MOSS)
    p.set(3, 28, P.STONE[1])
    p.vline(3, 26, 28, P.STONE[1])
    p.rect(2, 29, 3, 3, GLOW[3])
    for x in (4, 18, 34, 48):
        p.hline(x, x + 6, base, P.MOSS[1])
        p.set(x + 1, base - 1, P.MOSS[3])
        p.set(x + 5, base - 2, P.MOSS[2])
    return finish(p), 29, base + 1


def silk_hut():
    """Spun, not built: wound silk over a frame of twigs, held down by threads."""
    p = Pix(50, 48)
    base = 45
    s = P.SILK
    for (x0, y0) in ((2, 20), (47, 18), (0, 32), (49, 31)):
        p.line(25, 6, x0, y0 + 14, rgba("b9b6c8", 170))
    for y in range(4, base + 1):
        t = (y - 4) / 41
        hw = math.sin(min(1, t * 1.25) * math.pi / 2) * 21
        for x in range(int(25 - hw), int(25 + hw) + 1):
            d = (x - 25) / max(1.0, hw)
            wrap = (y + d * d * 6 + smooth_noise(x, y, 6, 4) * 3) % 5
            k = 2.7 - d * 1.1 - (0.8 if wrap < 1 else 0) + (0.5 if 1 <= wrap < 2 else 0) - t * 0.3
            p.set(x, y, tone(s, k))
    p.ellipse(25, base - 6, 7.5, 9, s[1])
    p.ellipse(25, base - 5, 6, 8, rgba("2a2238"))
    p.ellipse(25, base - 3, 4, 5, rgba("171022"))
    for (x, y) in ((23, base - 8), (27, base - 8)):
        p.set(x, y, P.RED[3])
    for k in range(5):
        p.line(18 + k * 3, base - 13 + abs(k - 2), 19 + k * 3, base - 9 + abs(k - 2), s[3])
    p.ellipse(38, 27, 2.4, 3, s[3])
    p.ellipse(12, 31, 2, 2.6, s[4])
    p.vline(25, 1, 4, s[3])
    return finish(p), 25, base + 1


def ash_hall():
    """The hall in the cinders: black stone, a roof like banked embers, fire behind every window."""
    p = Pix(82, 72)
    base = 69
    dark = ramp("171214", "241c20", "34292e", "483a40", "605056")
    ember = ramp("2a0d10", "4a1214", "74201a", "9c3520", "c8562c", "f08a3c")
    ashlar(p, 3, 78, 38, base, dark, 23, 9, 6, 2.8)
    slope(p, 0, 81, 9, 37, ember, 11, inset=13)
    for i in range(16):
        x = 12 + int(hash2(i, 1, 6) * 58)
        y = 13 + int(hash2(i, 2, 6) * 20)
        p.set(x, y, P.EMBER[5 if i % 3 else 4])
    eave(p, 0, 81, 38, ember, 4)
    for x in (13, 66):
        for y in range(3, 12):
            for i in range(5):
                p.set(x - 2 + i, y + 5, tone(dark, 3 - i * 0.4))
        p.set(x, 5, P.EMBER[5])
        p.set(x - 1, 6, P.EMBER[4])
        p.set(x + 1, 6, P.EMBER[4])
        p.set(x, 6, P.EMBER[5])
        p.set(x, 4, P.EMBER[4])
    for x in (8, 23, 50, 65):
        window(p, x, 45, 9, 13, wood=dark, arched=True, glow=P.EMBER[1:])
    plinth(p, 2, 79, base, 4, dark)
    door(p, 41, base, 15, 21, wood=dark, leaf=ramp("1c1012", "2e1a1a", "442624", "5e3630", "7a4a40"))
    p.vline(41, base - 18, base - 1, INK)
    board(p, 41, 40, 15, "flame", dark)
    for x in (30, 51):
        p.rect(x, base - 9, 3, 9, dark[3])
        for (dx, dy, c) in ((0, 10, 4), (1, 11, 5), (2, 10, 4), (1, 10, 5), (1, 12, 4)):
            p.set(x + dx, base - dy, P.EMBER[c])
    return finish(p), 41, base + 1


def snow_house():
    """A log cabin under a thick white roof, icicles along the edge."""
    p = Pix(58, 58)
    base = 55
    w = ramp("8aa6c6", "aac4de", "cbdff0", "e4f0fa", "f6fbff", "ffffff")
    chimney(p, 41, 6, 22, 7, P.STONE)
    p.hline(40, 48, 3, P.WHITE)
    p.hline(41, 47, 2, P.WHITE)
    logs(p, 4, 53, 32, base, P.WOOD, 4)
    for y in range(7, 32):
        t = (y - 7) / 24
        cut = int(round(3 * (1 - math.sqrt(min(1, t * 2)))))
        for x in range(cut, 58 - cut):
            k = 3.3 + (0.5 - x / 58) * 1.6 - t * 1.1 + (smooth_noise(x, y * 1.4, 7, 5) - 0.5) * 1.4
            if t < 0.12:
                k = 4.8
            p.set(x, y, tone(w, k))
    for x in range(0, 58):
        bump = int(smooth_noise(x, 0, 6, 8) * 3)
        for k in range(bump):
            p.set(x, 32 + k, tone(w, 3 - k * 0.6))
        c = p.get(x, 32 + bump + 1)
        if c[3]:
            p.set(x, 32 + bump + 1, darker(c, 0.4))
        if x % 5 == 2 and hash2(x, 6, 1) > 0.25:
            for k in range(2 + int(hash2(x, 7, 1) * 4)):
                p.set(x, 32 + bump + k, P.ICE[4 if k < 2 else 3])
    window(p, 9, 40, 9, 8)
    window(p, 41, 40, 9, 8)
    for x in (9, 41):
        p.hline(x - 1, x + 9, 48, P.WHITE)
        p.hline(x, x + 8, 47, w[3])
    door(p, 29, base, 10, 15, leaf=P.RED)
    p.ellipse(29, 45.5, 2.4, 2.4, P.LEAF[3])
    p.set(28, 45, P.LEAF[1])
    p.set(29, 47, P.RED[4])
    for x in range(3, 55):
        if not 23 < x < 35:
            n = 1 + int(smooth_noise(x, 3, 5, 9) * 3)
            for k in range(n):
                p.set(x, base - k, tone(w, 4.4 - k * 0.3 if k == n - 1 else 3.4))
    return finish(p), 29, base + 1


def mirror_house():
    """Hearth House as the mirror has it: the same house, the colours gone cold, everything the wrong way round."""
    img, ax, ay = hearth_house()
    p = Pix(img.w, img.h)
    for y in range(img.h):
        for x in range(img.w):
            c = img.p[x, y]
            if c[3]:
                l = (c[0] * 3 + c[1] * 5 + c[2] * 2) / 2550.0
                cold = ramp("1b1426", "3a2c5c", "625290", "9488bc", "c8c0e0", "f4f0ff")
                p.p[img.w - 1 - x, y] = INK if c[:3] == INK[:3] else tone(cold, l * 5.4)
    return p, ax, ay


def crooked_house():
    """It leans because everyone who lives in it does."""
    q = Pix(46, 56)
    base = 53
    grey = ramp("26262e", "3a3a44", "52525c", "70707a", "90909a")
    roof = ramp("1a1a22", "282832", "3a3a46", "50505e", "6a6a78", "888896")
    chimney(q, 32, 5, 20, 6, grey)
    boards(q, 3, 42, 29, base, grey, 9, 4)
    slope(q, 0, 45, 9, 28, roof, 14, tall=4)
    for (x, y) in ((8, 14), (9, 14), (10, 15), (27, 20), (28, 20), (28, 21), (18, 24), (19, 24)):
        q.set(x, y, INK)
    eave(q, 0, 45, 29, roof)
    window(q, 7, 36, 8, 8)
    window(q, 31, 38, 8, 8, dark=True)
    q.line(30, 37, 39, 46, P.WOOD[2])
    q.line(39, 37, 30, 46, P.WOOD[1])
    door(q, 23, base, 10, 14, leaf=grey, step=False)
    p = Pix(58, 58)
    # lean every row a little more the higher it is
    for y in range(q.h):
        shift = int((q.h - y) * 0.17)
        for x in range(q.w):
            if q.p[x, y][3]:
                p.set(x + shift + 1, y + 2, q.p[x, y])
    return finish(p), 28, base + 3


def teacup_house():
    """Somebody lives in a cup."""
    p = Pix(34, 34)
    cup = ramp("6a7a9a", "8a9ab8", "b0bed6", "d8e2f0", "ffffff")
    base = 31
    # a saucer to stand on, a lid for a roof
    p.ellipse(15.5, base - 1, 14.5, 3, cup[1])
    p.ellipse(15.5, base - 2, 14.5, 2.6, cup[3])
    for y in range(12, base - 1):
        t = (y - 12) / 17
        hw = 11.5 - t * t * 4
        for x in range(int(15.5 - hw), int(15.5 + hw) + 1):
            d = (x - 15.5) / hw
            p.set(x, y, tone(cup, 3.2 - d * 1.5 - (0.5 if d > 0.8 else 0)))
    for y in range(4, 13):
        hw = 12.6 * math.sqrt(max(0, 1 - ((12.4 - y) / 9) ** 2))
        for x in range(int(15.5 - hw), int(15.5 + hw) + 1):
            d = (x - 15.5) / max(1, hw)
            p.set(x, y, tone(P.RED, 3.3 - d * 1.3 - (0.7 if (x + y) % 6 == 0 else 0)))
    p.hline(3, 28, 12, cup[4])
    p.ellipse(15.5, 3, 2, 1.8, P.GOLD[3])
    p.set(15, 2, P.GOLD[4])
    for x in range(6, 26, 4):
        p.set(x, 16, P.PINK[3])
        p.set(x + 1, 15, P.PINK[4])
        p.set(x + 1, 17, P.LEAF[3])
    door(p, 15, base - 2, 8, 11, step=False, leaf=P.TEAL)
    window(p, 20, 18, 5, 5)
    for k in range(26):
        a = k / 26 * math.pi * 2
        if math.cos(a) > -0.35:
            for r in (3.6, 4.6):
                p.set(int(round(27 + math.cos(a) * r)), int(round(20 + math.sin(a) * (r + 0.8))), cup[3 if r < 4 else 1])
    return finish(p), 15, base


def bell_tower():
    """Tall enough for the whole valley to hear it."""
    p = Pix(38, 86)
    base = 83
    v = P.VIOLET
    ashlar(p, 5, 32, 38, base, P.STONE, 12, 8, 5)
    for y in range(38, base + 1):
        for x in range(5, 33):
            if x > 27:
                p.set(x, y, darker(p.get(x, y), 0.2))
    for x in (4, 31):
        for y in range(50, base + 1):
            p.set(x, y, P.STONE[4] if x == 4 else P.STONE[2])
            p.set(x + 1, y, P.STONE[3] if x == 4 else P.STONE[1])
            p.set(x + 2, y, P.STONE[2] if x == 4 else P.STONE[1])
    # where the bell hangs: open on every side
    p.rect(7, 20, 24, 18, P.STONE[0])
    for y in range(20, 38):
        for (x, k) in ((6, 4), (7, 3), (8, 2), (29, 3), (30, 2), (31, 1)):
            p.set(x, y, P.STONE[k])
    p.ellipse(18.5, 28, 5, 5.4, P.GOLD[2])
    for y in range(28, 34):
        w = 5 + (y - 28) * 0.45
        for x in range(int(18.5 - w), int(18.5 + w) + 1):
            p.set(x, y, tone(P.GOLD, 3.2 - (x - 18.5 + w) / (2 * w) * 2))
    p.hline(11, 26, 34, P.GOLD[3])
    p.rect(17, 35, 3, 2, P.GOLD[1])
    p.hline(15, 22, 22, P.WOOD[2])
    for x in range(4, 34):
        p.set(x, 38, P.STONE[4])
        p.set(x, 39, P.STONE[1])
        p.set(x, 40, darker(p.get(x, 40), 0.3) if p.get(x, 40)[3] else None)
    for y in range(4, 21):
        w = (y - 3) * 17.5 / 17
        for x in range(int(18.5 - w), int(18.5 + w) + 1):
            d = (x - 18.5) / max(1.0, w)
            k = 3 - d * 1.2 - (0.9 if (20 - y) % 4 == 0 else 0) + (hash2(int(d * 4 + 5), y // 4, 4) - 0.5) * 0.6
            p.set(x, y, tone(v, k))
    p.vline(18, 1, 4, P.GOLD[3])
    p.hline(17, 19, 2, P.GOLD[3])
    window(p, 14, 46, 8, 10, arched=True, dark=True)
    plinth(p, 3, 34, base, 4)
    door(p, 18, base, 12, 18)
    ivy(p, ((7, 56, 24), (30, 44, 16)), 5)
    return finish(p), 19, base + 1


def windmill(frame):
    """A stone tower with four sails of cloth on lattice, turning."""
    p = Pix(68, 88)
    base = 85
    cx = 34
    for y in range(34, base + 1):
        hw = 9 + (y - 34) * 0.19
        for x in range(int(cx - hw), int(cx + hw) + 1):
            d = (x - cx) / hw
            row = (base - y) // 5
            col = int((x + (row % 2) * 4 + 40) // 8)
            k = 3.0 - d * 1.2 + (hash2(col, row, 6) - 0.5) * 0.6
            if (base - y) % 5 == 4 or (x + (row % 2) * 4 + 40) % 8 == 0:
                k -= 0.8
            p.set(x, y, tone(P.BONE, k))
    # the cap turns with the wind
    for y in range(22, 36):
        hw = 11 * math.sqrt(max(0, 1 - ((35 - y) / 14.0) ** 2)) + 1
        for x in range(int(cx - hw), int(cx + hw) + 1):
            d = (x - cx) / max(1, hw)
            p.set(x, y, tone(P.RED, 3.1 - d * 1.2 - (0.8 if (35 - y) % 4 == 0 else 0)))
    p.hline(cx - 12, cx + 12, 36, P.RED[0])
    window(p, cx - 4, 46, 8, 8, arched=True)
    window(p, cx - 4, 60, 8, 7)
    plinth(p, cx - 19, cx + 19, base, 3)
    door(p, cx, base, 10, 15)
    p.outline(INK)
    # sails: a spar, and a lattice on one side of it with cloth over the outer part
    hub = (cx, 32)
    sails = Pix(68, 88)
    for b in range(4):
        a = b * math.pi / 2 + frame * math.pi / 8 + 0.2
        ux, uy = math.cos(a), math.sin(a)
        for y in range(68):
            for x in range(68):
                dx, dy = x - hub[0], y - hub[1]
                i, j = dx * ux + dy * uy, dy * ux - dx * uy
                if not 0 <= i <= 31 or not -0.7 <= j <= 7.6:
                    continue
                if j < 0.8:
                    c = P.WOOD[1]
                elif i < 7:
                    continue
                elif i > 30 or i < 8 or j > 6.6:
                    c = P.WOOD[2]
                elif i % 6 < 0.9:
                    c = P.WOOD[3]
                else:
                    c = tone(P.SILK, 3.9 - j * 0.16 - (0.5 if i % 6 < 1.9 else 0))
                sails.set(x, y, c)
    sails.outline(INK)
    p.paste(sails, 0, 0)
    p.ellipse(hub[0] + 0.5, hub[1] + 0.5, 2.6, 2.6, P.WOOD[1])
    p.set(hub[0], hub[1], P.GOLD[3])
    return p, cx, base + 1


def gate(kind):
    """The two old doors: the crypt's, and the one to the place where time stands still."""
    still = kind == "still_gate"
    r = ramp("6a5636", "86704a", "a48c5e", "c2aa78", "dcc894", "f2e4ba") if still else P.STONE
    w, h = (82, 62) if still else (66, 56)
    p = Pix(w, h)
    base = h - 3
    cx = w // 2
    ashlar(p, 3, w - 4, 14, base, r, 19, 10, 6)
    # heavy blocks frame the way in
    half = 14 if still else 12
    for y in range(16, base + 1):
        for x in range(cx - half - 5, cx + half + 6):
            d = abs(x - cx)
            top = 28 - math.sqrt(max(0, (half + 5) ** 2 - d * d)) * 0.62
            if y >= top and d > half - 0.5 or y < 28 and y >= top and math.hypot(d, (y - 28) * 1.5) > half:
                k = 3.4 - (x - cx) / (half * 4) - (1.2 if (y % 7 == 0 or (y < 28 and (x - cx) % 6 == 0)) else 0)
                p.set(x, y, tone(r, k))
    inside = ramp("0c0814", "16101f", "221a30", "32284a")
    for y in range(16, base + 1):
        for x in range(cx - half + 1, cx + half):
            d = abs(x - cx)
            if y >= 28 or math.hypot(d, (y - 28) * 1.5) <= half:
                deep = (y - 16) / (base - 16)
                p.set(x, y, tone(inside, 0.4 + deep * 1.6 + (0.6 if d > half - 4 else 0)))
    # steps going down into the dark
    for k in range(4):
        y = base - k * 3
        p.hline(cx - half + 2 + k, cx + half - 2 - k, y, r[2 if k < 2 else 1])
        p.hline(cx - half + 2 + k, cx + half - 2 - k, y - 1, tone(r, 2.6 - k * 0.6))
    # a lintel over the whole width
    for y in range(6, 14):
        for x in range(0, w):
            k = 4 if y == 6 else 3.3 if y < 9 else 2.6 if y < 12 else 1.3
            p.set(x, y, tone(r, k - (x / w - 0.5) * 0.8))
    for x in range(3, w - 3):
        for k in range(3):
            p.set(x, 14 + k, darker(p.get(x, 14 + k), 0.4 - k * 0.12))
    if still:
        # a clock without hands
        p.ellipse(cx + 0.5, 10, 8, 8, r[1])
        p.ellipse(cx + 0.5, 10, 7, 7, r[4])
        p.ellipse(cx + 0.5, 10, 5.4, 5.4, P.BONE[4])
        for k in range(12):
            a = k / 12 * math.pi * 2
            p.set(int(cx + 0.5 + math.cos(a) * 4.6), int(10 + math.sin(a) * 4.6), r[0])
        p.set(cx, 10, P.GOLD[1])
        for (dx, dy) in ((0, 0), (-1, 1), (1, 1), (0, 2), (0, -1)):
            p.set(cx + dx, 34 + dy, GLOW[3 if dy else 4])
    else:
        # a skull keeps the door
        p.ellipse(cx + 0.5, 9, 5, 4.6, P.BONE[3])
        p.ellipse(cx - 0.5, 8, 3.6, 3, P.BONE[4])
        p.rect(cx - 2, 12, 5, 3, P.BONE[3])
        for x in (cx - 2, cx + 2):
            p.rect(x - 1 if x < cx else x, 8, 2, 2, INK)
        p.set(cx, 11, INK)
        p.set(cx - 1, 14, INK)
        p.set(cx + 1, 14, INK)
        for x in (8, w - 9):
            p.rect(x - 1, 30, 3, 2, P.STONE[1])
            for (dx, dy, c) in ((0, 29, 4), (0, 28, 5), (-1, 29, 3), (1, 29, 3), (0, 27, 4)):
                p.set(x + dx, dy, P.TEAL[c])
        moss(p, 3, cx - half - 2, 16, base, 11, 0.7)
        moss(p, cx + half + 2, w - 4, 16, base, 11, 0.7)
    plinth(p, 1, cx - half - 1, base, 3, r)
    plinth(p, cx + half + 1, w - 2, base, 3, r)
    return finish(p), cx, base + 1


def fortune_tent():
    """Violet cloth, gold stars, and a light inside that moves when nobody does."""
    p = Pix(42, 46)
    base = 43
    c = ramp("1e1238", "2e1c52", "42286e", "5a3a8e", "7854b0", "9c7cd0")
    for y in range(5, base + 1):
        t = (y - 5) / (base - 5)
        hw = 2 + t * 13 if t < 0.55 else 9.2 + (t - 0.55) * 17
        for x in range(int(20.5 - hw), int(20.5 + hw) + 1):
            d = (x - 20.5) / hw
            stripe = int((d + 1) * 3.5) % 2
            p.set(x, y, tone(c, (3.6 if stripe else 2.6) - d * 1.1))
    for x in range(7, 35):
        if 20 < base:
            y = 25 + (abs(x - 20) // 5)
            p.set(x, y, P.GOLD[3])
            if x % 4 == 0:
                p.set(x, y + 1, P.GOLD[1])
    for y in range(28, base + 1):
        hw = (y - 27) * 0.42
        for x in range(int(20.5 - hw), int(20.5 + hw) + 1):
            p.set(x, y, tone(GLOW, 1.0 + (y - 28) / 6))
        p.set(int(20.5 - hw) - 1, y, c[4])
        p.set(int(20.5 + hw) + 1, y, c[1])
    p.ellipse(20.5, base - 5, 2.4, 2.4, P.CRYSTAL[3])
    p.set(20, base - 6, P.WHITE)
    p.hline(18, 22, base - 2, P.GOLD[1])
    for (x, y) in ((14, 17), (25, 15), (11, 33), (30, 31), (20, 11), (28, 38), (12, 40)):
        p.set(x, y, P.LANTERN[5])
        p.set(x + 1, y, P.LANTERN[4])
        p.set(x, y - 1, P.LANTERN[4])
    p.vline(20, 1, 5, P.GOLD[2])
    p.set(21, 1, P.LANTERN[4])
    p.set(22, 2, P.LANTERN[4])
    p.set(21, 3, P.LANTERN[4])
    return finish(p), 20, base + 1


def made():
    out = {f.__name__: f() for f in (hearth_house, house_cottage, house_town, house_shop, house_bank, house_library, house_smith,
                                     house_inn, town_hall, barn, glasshouse, dwarf_house, stilt_house, silk_hut, ash_hall, snow_house,
                                     mirror_house, crooked_house, teacup_house, bell_tower, fortune_tent)}
    out["crypt_gate"] = gate("crypt_gate")
    out["still_gate"] = gate("still_gate")
    return out
