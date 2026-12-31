"""Lamps, wells, stalls, fences, stones: the things that stand around in the world. Same light as the
houses (upper left), same outlines, and every one of them round or square enough to stand on the ground.
"""
import math

from px import Pix, rgba, mix, darker, hash2, smooth_noise
import palette as P
from houses import tone, ramp, finish, shingle, GLOW, THATCH

INK = P.INK
IRON = ramp("1c1b2c", "2e2d42", "45445c", "63627c", "8a89a2", "b8b8cb")
BRASS = ramp("5a3a10", "8a5c18", "bd8926", "e4b741", "fbe08a", "fff4c8")
MOSSY = ramp("2f4422", "46632b", "648a37", "8aab48", "b2cc68")


def cylinder(p, cx, y0, y1, half, r, mid=2.6, flare=0.0):
    """Something round standing upright, lit from the left."""
    for y in range(y0, y1 + 1):
        w = half + flare * (y - y0)
        for x in range(int(round(cx - w)), int(round(cx + w)) + 1):
            d = (x - cx) / max(0.6, w)
            p.set(x, y, tone(r, mid - d * 1.5 - (0.5 if d > 0.75 else 0) + (0.4 if -0.75 < d < -0.35 else 0)))


def ring(p, cx, cy, rx, ry, r, mid=2.6, wide=7):
    """Stones in a ring, seen from above: the wall of a well or the rim of a basin."""
    for y in range(int(cy - ry - 1), int(cy + ry + 2)):
        for x in range(int(cx - rx - 1), int(cx + rx + 2)):
            dx, dy = (x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry
            if dx * dx + dy * dy <= 1:
                a = math.atan2(dy, dx) / (2 * math.pi) * (rx * 6.2 / wide)
                joint = abs(a - round(a)) < 0.09
                p.set(x, y, tone(r, mid - dx * 0.7 - dy * 0.4 - (1.1 if joint else 0) + (hash2(int(round(a - 0.5)), 1, 3) - 0.5) * 0.5))


def boulder(p, cx, cy, rx, ry, r, seed=0):
    """A rock with flat faces instead of a ball."""
    faces = []
    n = 6
    for i in range(n):
        a = i / n * 2 * math.pi + hash2(i, seed, 1) * 0.7
        d = 0.35 + hash2(i, seed, 2) * 0.35
        faces.append((cx + math.cos(a) * rx * d, cy + math.sin(a) * ry * d, i))
    faces.append((cx - rx * 0.12, cy - ry * 0.35, n))
    for y in range(int(cy - ry - 1), int(cy + ry + 2)):
        for x in range(int(cx - rx - 1), int(cx + rx + 2)):
            dx, dy = (x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry
            ang = math.atan2(dy, dx)
            edge = 1 + 0.1 * math.sin(ang * 3 + seed) + 0.07 * math.sin(ang * 5 + seed * 2)
            if dx * dx + dy * dy > edge or (dy > 0.72):
                continue
            order = sorted((math.hypot(x - fx, (y - fy) * 1.25), fx, fy, i) for (fx, fy, i) in faces)
            d0, fx, fy, i = order[0]
            k = 2.9 - (fx - cx) / rx * 1.5 - (fy - cy) / ry * 1.7 + (hash2(i, seed, 5) - 0.5) * 0.5
            if order[1][0] - d0 < 0.8:
                k += 0.6 if (x - cx) + (y - cy) < 0 else -0.6
            if dy > 0.5:
                k -= 0.7
            p.set(x, y, tone(r, k))


# what lies about the feet of things: grass, and where none grows a pebble or a bit of snow (props.build draws all three)
FOOT = "grass"


def tufts(p, y, spots, r=P.LEAF):
    """Grass that has grown up around the foot of something."""
    if FOOT == "bare":
        for x in spots[::2]:
            p.set(x, y, P.STONE[3])
            p.set(x + 1, y, P.STONE[1])
        return
    if FOOT == "snow":
        for x in spots:
            for (dx, dy, c) in ((-1, 0, 0), (0, 0, 1), (1, 0, 1), (2, 0, 0), (0, -1, 2), (1, -1, 1)):
                p.set(x + dx, y + dy, (rgba("a9c0e0"), rgba("d6e4f4"), rgba("f6faff"))[c])
        return
    for x in spots:
        p.set(x, y, r[2])
        p.set(x, y - 1, r[3])
        p.set(x + 1, y, r[3])
        p.set(x - 1, y - 1, r[4])
        p.set(x + 1, y - 2, r[4])


# --- lights ---------------------------------------------------------------------------------

def lantern_box(p, cx, y, w, h, frame, metal=IRON):
    """Glass on four sides, a flame inside, a little roof with a ring on top."""
    x0 = cx - w // 2
    flick = (0, 1, 0, -1)[frame % 4]
    for yy in range(h):
        for xx in range(w):
            edge = xx in (0, w - 1) or yy == h - 1
            if edge:
                c = metal[3 if xx == 0 else 1]
            else:
                d = math.hypot(xx - (w - 1) / 2.0, (yy - h * 0.6) * 0.8)
                c = tone(GLOW, 4.3 - d / (w * 0.5) * (2.6 + flick * 0.35))
            p.set(x0 + xx, y + yy, c)
    p.hline(x0 - 1, x0 + w, y - 1, metal[3])
    p.hline(x0, x0 + w - 1, y - 2, metal[2])
    p.hline(x0 + 2, x0 + w - 3, y - 3, metal[4])
    p.set(cx, y - 4, metal[3])
    p.hline(x0 - 1, x0 + w, y + h, metal[1])


def lamp(frame, hang=False):
    p = Pix(18, 40)
    cx = 8
    cylinder(p, cx, 13, 38, 1, IRON, 3)
    p.hline(cx - 1, cx + 1, 24, IRON[5])
    p.hline(cx - 1, cx + 1, 25, IRON[2])
    for i, w in enumerate((2, 3, 4)):
        p.hline(cx - w, cx + w, 36 + i, IRON[4 - i])
    if hang:
        # an arm that curls over and holds the light out
        for (x, y) in ((9, 8), (10, 7), (11, 7), (12, 7), (13, 8), (8, 9), (8, 10), (8, 11), (8, 12)):
            p.set(x, y, IRON[4])
        p.set(9, 11, IRON[3])
        p.set(10, 10, IRON[3])
        lantern_box(p, 13, 13, 7, 7, frame)
    else:
        for (x, y) in ((cx - 3, 13), (cx + 3, 13), (cx - 2, 14), (cx + 2, 14)):
            p.set(x, y, IRON[3])
        lantern_box(p, cx, 5, 9, 8, frame)
    return finish(p), cx, 39


def great_lantern(frame):
    """The oldest thing in the valley: brass, glass, and a light that never went out by itself."""
    p = Pix(42, 78)
    cx, base = 20, 76
    # three steps of stone
    for k, (half, top) in enumerate(((17, base - 5), (14, base - 10), (11, base - 14))):
        for y in range(top, top + 6):
            for x in range(cx - half, cx + half + 1):
                t = (x - cx + half) / (2.0 * half)
                kk = 4.4 if y == top else 3.4 if y == top + 1 else 2.5 - t * 0.9 - (0.8 if (x + k * 5) % 9 == 0 else 0)
                p.set(x, y, tone(P.STONE, kk))
    # the foot: a bundle of brass stems around a column
    cylinder(p, cx, 36, base - 14, 4, P.STONE, 2.8)
    for y in range(38, base - 14):
        bow = int(round(math.sin((y - 38) / (base - 52.0) * math.pi) * 3))
        for s, k in ((-1, 3.8), (1, 1.8)):
            p.set(cx + s * (4 + bow), y, tone(BRASS, k))
            p.set(cx + s * (5 + bow), y, tone(BRASS, k - 0.9))
    for (y, w) in ((36, 9), (37, 8), (base - 16, 8), (base - 15, 9)):
        p.hline(cx - w, cx + w, y, BRASS[3 if y in (36, base - 16) else 1])
    # the lantern itself
    flick = (0, 0.5, 0.15, -0.35)[frame]
    for y in range(14, 36):
        half = 11 - abs(y - 25) * 0.12
        for x in range(int(cx - half), int(cx + half) + 1):
            d = math.hypot((x - cx) * 0.85, y - 26.5)
            p.set(x, y, tone(GLOW, 4.6 - d / 4.4 + flick * 0.5))
    # the flame
    for y in range(17, 32):
        t = (y - 17) / 14.0
        w = math.sin(min(1, t * 1.25) * math.pi * 0.62) * 3.6
        sway = math.sin(y * 0.6 + frame * 1.7) * (1 - t) * 1.6
        for x in range(int(round(cx + sway - w)), int(round(cx + sway + w)) + 1):
            p.set(x, y, P.WHITE if abs(x - cx - sway) < w * 0.45 and t > 0.4 else P.LANTERN[5])
    for x, k in ((cx - 11, 4), (cx - 10, 2.6), (cx - 4, 3.2), (cx + 4, 2.4), (cx + 10, 2), (cx + 11, 1)):
        for y in range(14, 36):
            if abs(x - cx) > 5 or y < 17 or y > 32:
                p.set(x, y, tone(BRASS, k))
    for y, half, k in ((12, 13, 4), (13, 13, 1.6), (34, 12, 3.4), (35, 13, 1.4)):
        for x in range(cx - half, cx + half + 1):
            p.set(x, y, tone(BRASS, k - (x - cx) / half * 0.7))
    # its roof, with a sun on top
    for y in range(5, 12):
        half = 4 + (y - 5) * 1.35
        for x in range(int(cx - half), int(cx + half) + 1):
            d = (x - cx) / half
            p.set(x, y, tone(BRASS, 3.1 - d * 1.5 - (0.8 if (y - 5) % 3 == 2 else 0)))
    p.ellipse(cx + 0.5, 3.5, 2.6, 2.6, BRASS[3])
    p.set(cx, 2, BRASS[5])
    p.set(cx - 1, 3, BRASS[4])
    for (x, y) in ((cx - 13, 14), (cx + 13, 14)):
        p.set(x, y, BRASS[3])
        p.set(x, y + 1, BRASS[2])
        p.set(x, y + 2, BRASS[4])
    return finish(p), cx, base + 1


def lantern_ground():
    p = Pix(14, 16)
    lantern_box(p, 6, 6, 7, 7, 0)
    p.set(4, 2, IRON[3])
    p.set(5, 1, IRON[4])
    p.set(6, 1, IRON[4])
    p.set(7, 1, IRON[4])
    p.set(8, 2, IRON[3])
    return finish(p), 6, 14


def campfire(frame):
    p = Pix(24, 26)
    cx, base = 11, 23
    # a ring of stones, the far ones first
    for i in range(10):
        a = -math.pi / 2 + i / 10.0 * 2 * math.pi
        x, y = cx + math.cos(a) * 8.5, base - 4 + math.sin(a) * 3.4
        if math.sin(a) < 0.1:
            p.ellipse(x + 0.5, y, 2, 1.6, P.STONE[2])
            p.set(int(x), int(y - 1), P.STONE[4])
    p.ellipse(cx + 0.5, base - 3.5, 7, 2.4, rgba("2a1a18"))
    for (x0, y0, x1, y1, k) in ((4, 20, 16, 16, 3), (18, 20, 6, 16, 2), (8, 21, 14, 15, 1)):
        p.line(x0, y0, x1, y1, P.WOOD[k])
        p.line(x0, y0 + 1, x1, y1 + 1, P.WOOD[max(0, k - 1)])
    flame(p, cx, base - 4, 5.2, 14, frame)
    for i in range(10):
        a = -math.pi / 2 + i / 10.0 * 2 * math.pi
        x, y = cx + math.cos(a) * 8.5, base - 4 + math.sin(a) * 3.4
        if math.sin(a) >= 0.1:
            p.ellipse(x + 0.5, y, 2.2, 1.8, P.STONE[3])
            p.set(int(x), int(y - 1), P.STONE[5])
            p.set(int(x) + 1, int(y + 1), P.STONE[1])
    return finish(p), cx, base + 1


def flame(p, cx, base, half, tall, frame, r=None):
    r = r or [P.EMBER[2], P.EMBER[3], P.EMBER[4], P.EMBER[5], P.LANTERN[5]]
    for y in range(int(base - tall), base + 1):
        t = (base - y) / float(tall)
        w = half * math.sin(min(1, (1 - t) * 1.35 + 0.05) * math.pi * 0.6)
        sway = math.sin(t * 5 + frame * 1.6) * 1.7 * t
        lick = math.sin(t * 9 - frame * 2.1) * 0.9
        for x in range(int(round(cx + sway - w - lick * 0.5)), int(round(cx + sway + w + lick * 0.5)) + 1):
            d = abs(x - cx - sway) / max(0.6, w)
            p.set(x, y, tone(r, 4.4 - d * 2.4 - t * 2.2))


def brazier(frame):
    p = Pix(18, 30)
    cx, base = 8, 28
    for (x0, x1) in ((cx, cx - 4), (cx, cx + 4)):
        p.line(x0, 20, x1, base, IRON[3 if x1 < cx else 1])
        p.line(x0 + 1, 20, x1 + 1, base, IRON[2 if x1 < cx else 1])
    p.vline(cx, 19, base - 1, IRON[2])
    p.hline(cx - 2, cx + 2, 24, IRON[4])
    flame(p, cx, 14, 4.4, 12, frame)
    for y in range(13, 20):
        half = 6.2 - (y - 13) * 0.75
        for x in range(int(cx - half), int(cx + half) + 1):
            d = (x - cx) / half
            p.set(x, y, tone(IRON, 3 - d * 1.5 + (1 if y == 13 else 0)))
    for x in range(cx - 4, cx + 5, 2):
        p.set(x, 13, P.EMBER[4 if x % 4 else 5])
    return finish(p), cx, base + 1


def forge(frame):
    """Brick and iron, a chimney, and a mouth full of fire."""
    p = Pix(36, 46)
    base = 44
    brick = ramp("33201f", "50302a", "6e4338", "8c5a48", "aa765e")
    for y in range(17, base + 1):
        for x in range(2, 33):
            row = (base - y) // 4
            xx = x + (row % 2) * 4
            k = 2.7 - (x - 17) / 15.0 * 0.8 + (hash2(xx // 8, row, 4) - 0.5) * 0.8
            if (base - y) % 4 == 3 or xx % 8 == 0:
                k -= 1.2
            p.set(x, y, tone(brick, k))
    for y in range(4, 18):
        half = 5 + max(0, y - 11) * 1.4
        for x in range(int(17 - half), int(17 + half) + 1):
            d = (x - 17) / half
            k = 2.7 - d * 1.2 - (1.1 if y % 4 == 3 or (x + (y // 4 % 2) * 3) % 6 == 0 else 0)
            p.set(x, y, tone(brick, k))
    p.hline(10, 24, 3, P.STONE[4])
    p.hline(10, 24, 4, P.STONE[2])
    p.hline(1, 33, 17, P.STONE[4])
    p.hline(1, 33, 18, P.STONE[2])
    # the mouth, an arch
    for y in range(23, 39):
        half = 9 if y > 28 else 9 * math.sqrt(max(0, 1 - ((28.5 - y) / 6.0) ** 2))
        for x in range(int(17 - half - 1.5), int(17 + half + 2.5)):
            d = abs(x - 17)
            if d > half:
                p.set(x, y, P.STONE[3 if x < 17 else 1])
            else:
                heat = 1.4 - (38 - y) * 0.06
                p.set(x, y, tone(P.EMBER, heat))
    for i, cx in enumerate((12, 17, 22)):
        flame(p, cx, 38, 3.2, 9 + (i == 1) * 3, frame + i * 2)
    p.hline(6, 28, 39, P.STONE[4])
    p.hline(6, 28, 40, P.STONE[1])
    for x in range(9, 27, 2):
        p.set(x, 41, P.EMBER[3 if (x + frame) % 3 else 4])
    return finish(p), 17, base + 1


# --- water ----------------------------------------------------------------------------------

def fountain(frame):
    """Three bowls, one over the other, the water walking down."""
    p = Pix(54, 56)
    cx, cy = 26, 42
    w = P.WATER
    # the basin: a thick stone rim, darker front wall below it
    for y in range(cy + 1, cy + 12):
        for x in range(2, 51):
            dx = (x + 0.5 - cx) / 24.0
            dy = (y + 0.5 - cy - 5) / 10.5
            if dx * dx + dy * dy <= 1:
                k = 2.2 - dx * 0.8 - (0.9 if (x + 3) % 8 == 0 else 0)
                p.set(x, y, tone(P.STONE, k))
    ring(p, cx, cy, 24, 10.5, P.STONE, 3.9, 7)
    p.ellipse(cx, cy + 0.6, 20.6, 8, P.STONE[1])
    p.ellipse(cx, cy + 1, 20, 7.4, w[2])
    p.ellipse(cx, cy + 1.6, 17, 5.6, w[3])
    for r0 in (0, 1):
        rr = (frame / 3.0 + r0 * 0.5) % 1.0
        for i in range(44):
            a = i / 44.0 * 2 * math.pi
            x, y = cx + math.cos(a) * (8 + rr * 10), cy + 1.4 + math.sin(a) * (2.8 + rr * 3.6)
            if (i + r0 * 3) % 4 != 0:
                p.set(int(x), int(y), w[4] if rr < 0.6 else mix(w[3], w[4], 0.5))
    # a column with a wide bowl, a thin one with a small bowl
    cylinder(p, cx, 26, cy + 1, 3, P.STONE, 3.3)
    p.hline(cx - 5, cx + 4, cy + 1, P.STONE[4])
    p.hline(cx - 5, cx + 4, cy + 2, P.STONE[2])
    for (y0, half, tall) in ((22, 12, 5), (11, 6.5, 4)):
        for y in range(y0, y0 + tall):
            hw = half * math.cos((y - y0) / tall * math.pi / 2 * 0.9)
            for x in range(int(cx - hw), int(cx + hw) + 1):
                d = (x - cx) / half
                p.set(x, y, tone(P.STONE, 3.5 - d * 1.3 - (y - y0) * 0.25))
        p.ellipse(cx, y0, half + 0.6, 2, P.STONE[5])
        p.ellipse(cx, y0 + 0.2, half - 0.8, 1.4, w[4])
    cylinder(p, cx, 14, 21, 2, P.STONE, 3.4)
    # the jet, and curtains of water between the bowls
    for k in range(7):
        p.set(cx - 1 + (k + frame) % 2, 4 + k, w[5])
        p.set(cx, 4 + k, P.WHITE if (k + frame) % 3 == 0 else w[5])
    for s in (-1, 1):
        for k in range(4):
            p.set(cx + s * (1 + k), 4 + k + (k == 3), w[5])
        for (x0, y0, y1) in ((6, 13, 22), (12, 24, cy)):
            for y in range(y0, y1):
                if (y + frame * 2 + (s > 0)) % 6 != 0:
                    p.set(cx + s * x0, y, w[5] if (y + frame) % 3 else P.WHITE)
                if (y + frame * 2) % 5 < 3:
                    p.set(cx + s * (x0 - 1), y, w[4])
        p.hline(cx + s * 12 - 2, cx + s * 12 + 2, cy + (frame % 2), P.WHITE)
    return finish(p), cx, cy + 11


def well():
    p = Pix(34, 44)
    cx, cy = 16, 30
    for y in range(cy, cy + 12):
        for x in range(2, 31):
            dx = (x + 0.5 - cx) / 14.0
            dy = (y + 0.5 - cy - 6) / 6.4
            if abs(dx) <= 1 and (y <= cy + 6 or dx * dx + dy * dy <= 1):
                row = (y - cy) // 4
                k = 2.8 - dx * 1.2 - (1 if (x + row * 4) % 8 == 0 or (y - cy) % 4 == 3 else 0) + (hash2((x + row * 4) // 8, row, 2) - 0.5) * 0.7
                p.set(x, y, tone(P.STONE, k))
    ring(p, cx, cy, 14, 6, P.STONE, 4, 7)
    p.ellipse(cx, cy + 0.4, 10.6, 4, P.STONE[0])
    p.ellipse(cx, cy + 1.4, 9.4, 2.8, P.WATER[1])
    p.hline(cx - 4, cx, cy + 1, P.WATER[3])
    for x in (4, 26):
        for y in range(9, cy + 1):
            p.set(x, y, P.WOOD[3])
            p.set(x + 1, y, P.WOOD[2])
            p.set(x + 2, y, P.WOOD[1])
    p.hline(5, 27, 14, P.WOOD[3])
    p.hline(5, 27, 15, P.WOOD[1])
    for x in range(12, 20):
        p.set(x, 13, P.SAND[3 if x % 2 else 1])
        p.set(x, 14, P.SAND[2 if x % 2 else 1])
        p.set(x, 15, P.SAND[3 if x % 2 else 1])
    p.vline(cx, 16, 21, P.SAND[2])
    for y in range(21, 27):
        half = 3.4 - (y - 21) * 0.18
        for x in range(int(cx - half), int(cx + half) + 1):
            p.set(x, y, tone(P.WOOD, 3.4 - (x - cx) / half * 1.2))
    p.hline(cx - 3, cx + 3, 23, IRON[4])
    # shingled roof
    for y in range(2, 11):
        half = 9 + (y - 2) * 0.85
        for x in range(int(cx - half), int(cx + half) + 1):
            p.set(x, y, shingle(x, y, cx - 16, cx + 16, 2, 10, P.RED, 6, 5, 3))
    p.hline(cx - 9, cx + 9, 1, P.RED[4])
    p.hline(cx - 16, cx + 16, 11, P.WOOD[1])
    tufts(p, cy + 11, (4, 27))
    return finish(p), cx, cy + 12


def trough():
    p = Pix(30, 18)
    for y in range(6, 16):
        for x in range(1, 28):
            k = 2.7 - (x - 14) / 26.0 - (1.2 if (y - 6) % 4 == 3 else 0)
            p.set(x, y, tone(P.WOOD, k))
    p.hline(1, 27, 5, P.WOOD[4])
    p.hline(1, 27, 4, P.WOOD[3])
    p.rect(3, 5, 23, 3, P.WATER[2])
    p.hline(3, 25, 5, P.WATER[1])
    p.hline(5, 11, 6, P.WATER[4])
    p.hline(17, 20, 7, P.WATER[4])
    for x in (3, 24):
        p.vline(x, 8, 15, IRON[4])
        p.vline(x + 1, 8, 15, IRON[2])
    for x in (2, 25):
        p.rect(x, 15, 3, 2, P.WOOD[1])
    return finish(p), 14, 17


# --- wood -------------------------------------------------------------------------------------

def plank(p, x0, x1, y, tall, r=P.WOOD, mid=2.8, seed=0):
    for yy in range(tall):
        for x in range(x0, x1 + 1):
            k = mid + (0.9 if yy == 0 else -1.0 if yy == tall - 1 else 0) - (x - x0) / float(x1 - x0 + 1) * 0.5
            if smooth_noise(x * 0.35, yy * 2 + y, 1.8, seed) > 0.74:
                k -= 0.5
            p.set(x, y + yy, tone(r, k))


def post(p, x, y0, y1, w=2, r=P.WOOD):
    for y in range(y0, y1 + 1):
        for i in range(w):
            p.set(x + i, y, r[3 if i == 0 else 2 if i < w - 1 else 1])


def bench():
    p = Pix(28, 20)
    for x in (4, 21):
        p.rect(x, 2, 2, 16, IRON[2])
        p.vline(x, 2, 17, IRON[4])
        p.set(x - 1, 18, IRON[2])
        p.set(x + 2, 18, IRON[2])
        p.set(x - 1, 1, IRON[4])
    plank(p, 1, 26, 3, 3, seed=1)
    plank(p, 1, 26, 7, 3, seed=2)
    plank(p, 0, 27, 12, 3, mid=3.4, seed=3)
    p.hline(1, 26, 15, P.WOOD[0])
    return finish(p), 13, 19


def notice_board():
    p = Pix(32, 38)
    for x in (4, 25):
        post(p, x, 8, 36, 3)
    for y in range(9, 26):
        for x in range(2, 30):
            k = 2.4 - (0.9 if (y - 9) % 5 == 4 else 0) - (x - 16) / 40.0
            p.set(x, y, tone(P.EARTH, k + 0.6))
    for x in range(2, 30):
        p.set(x, 9, P.WOOD[4])
        p.set(x, 25, P.WOOD[1])
    for y in range(9, 26):
        p.set(2, y, P.WOOD[4])
        p.set(29, y, P.WOOD[1])
    for (x, y, w, h, c, pin) in ((5, 11, 7, 8, P.BONE, P.RED), (13, 10, 6, 6, P.SAND, P.TEAL), (20, 12, 7, 7, P.BONE, P.RED), (12, 17, 8, 6, P.SAND, P.LANTERN),
                                 (5, 20, 5, 4, P.PINK, P.VIOLET), (21, 20, 6, 4, P.BONE, P.TEAL)):
        for yy in range(h):
            for xx in range(w):
                p.set(x + xx, y + yy, c[-1] if xx < w - 1 and yy < h - 1 else c[-2])
        for k in range(2, h - 1, 2):
            p.hline(x + 1, x + w - 3 - (k % 3), y + k, mix(c[1], c[-1], 0.35))
        p.set(x + w // 2, y, pin[3])
    # a small roof keeps the rain off the news
    for y in range(3, 9):
        half = 12 + (y - 3) * 0.8
        for x in range(int(16 - half), int(16 + half) + 1):
            p.set(x, y, shingle(x, y, 0, 32, 3, 8, P.WOOD, 3, 5, 3))
    p.hline(4, 28, 2, P.WOOD[4])
    tufts(p, 36, (3, 29))
    return finish(p), 16, 37


def sign():
    p = Pix(24, 24)
    post(p, 10, 3, 22, 3)
    p.hline(10, 12, 2, P.WOOD[4])
    for y in range(6, 14):
        tip = 3 - abs(y - 9.5) * 0.8
        for x in range(2, int(20 + tip)):
            k = 3 + (0.9 if y == 6 else -1 if y == 13 else 0) - x / 40.0
            if smooth_noise(x * 0.4, y * 2, 2, 5) > 0.72:
                k -= 0.5
            p.set(x, y, tone(P.WOOD, k))
    p.hline(5, 9, 9, P.WOOD[0])
    p.hline(11, 17, 9, P.WOOD[0])
    p.hline(5, 14, 11, P.WOOD[0])
    p.set(11, 7, IRON[4])
    tufts(p, 22, (8, 14))
    return finish(p), 11, 23


def crate():
    p = Pix(20, 22)
    for y in range(3, 9):
        for x in range(1, 18):
            p.set(x, y, tone(P.WOOD, 3.9 - (0.9 if (x - 1) % 4 == 3 else 0) - (y - 3) * 0.05))
    for y in range(9, 21):
        for x in range(1, 18):
            k = 2.5 - (0.9 if (y - 9) % 4 == 3 else 0) - (x - 9) / 24.0
            p.set(x, y, tone(P.WOOD, k))
    for i in range(12):
        for j in range(3):
            p.set(3 + int(i * 1.05) + j, 9 + i, P.WOOD[3 if j == 0 else 1 if j == 2 else 2])
    for x in (1, 2, 16, 17):
        p.vline(x, 9, 20, P.WOOD[4 if x == 1 else 3 if x in (2, 16) else 2])
    for y in (9, 10, 19, 20):
        p.hline(1, 17, y, P.WOOD[4 if y == 9 else 3 if y in (10, 19) else 1])
    for (x, y) in ((2, 10), (16, 10), (2, 19), (16, 19)):
        p.set(x, y, IRON[5])
    p.hline(1, 17, 3, P.WOOD[4])
    return finish(p), 9, 21


def barrel():
    p = Pix(18, 22)
    cx = 8
    for y in range(4, 21):
        half = 6 + 1.4 * math.sin((y - 4) / 16.0 * math.pi)
        for x in range(int(round(cx - half)), int(round(cx + half)) + 1):
            d = (x - cx) / half
            k = 2.7 - d * 1.5 - (0.7 if int((d + 1.2) * 4) % 2 == 0 and abs((d + 1.2) * 4 % 1) < 0.25 else 0)
            hoop = y in (7, 8, 16, 17)
            p.set(x, y, tone(IRON, k + 1.4 - (0.9 if y in (8, 17) else 0)) if hoop else tone(P.WOOD, k))
    p.ellipse(cx + 0.5, 4, 6.4, 2.4, P.WOOD[1])
    p.ellipse(cx + 0.5, 4, 5.4, 1.7, P.WOOD[4])
    p.hline(cx - 3, cx + 3, 4, P.WOOD[3])
    return finish(p), cx, 21


def cart():
    p = Pix(38, 30)
    # shafts, then the box, then the near wheel
    p.line(29, 17, 36, 21, P.WOOD[2])
    p.line(29, 18, 36, 22, P.WOOD[1])
    for y in range(6, 19):
        for x in range(2, 30):
            k = 2.8 - (1.1 if (y - 6) % 4 == 3 else 0) - (x - 16) / 40.0
            p.set(x, y, tone(P.WOOD, k))
    for x in (2, 15, 28):
        p.vline(x, 4, 18, P.WOOD[4])
        p.vline(x + 1, 4, 18, P.WOOD[1])
    p.hline(1, 30, 5, P.WOOD[4])
    p.hline(1, 30, 6, P.WOOD[2])
    # what's in it: hay and a few pumpkins
    for x in range(4, 28):
        top = 3 - int(math.sin((x - 4) / 23.0 * math.pi) * 2 + hash2(x, 1, 1) * 1.6)
        for y in range(top + 1, 5):
            p.set(x, y, tone(THATCH, 3.6 - (y - top) * 0.4 + hash2(x, y, 2) * 0.8))
    for cx in (8, 23):
        cy = 21
        p.ellipse(cx + 0.5, cy + 0.5, 6.4, 6.4, P.WOOD[1])
        p.ellipse(cx + 0.5, cy + 0.5, 5.2, 5.2, P.WOOD[3])
        p.ellipse(cx + 0.5, cy + 0.5, 4, 4, INK)
        for k in range(8):
            a = k / 8.0 * 2 * math.pi
            for r in range(1, 5):
                p.set(int(round(cx + math.cos(a) * r)), int(round(cy + math.sin(a) * r)), P.WOOD[3 if k % 2 else 2])
        p.ellipse(cx + 0.5, cy + 0.5, 1.6, 1.6, IRON[4])
    return finish(p), 17, 28


def fence(kind):
    if kind == "fence_post":
        p = Pix(8, 20)
        post(p, 2, 4, 18, 3)
        p.hline(2, 4, 3, P.WOOD[4])
        p.set(3, 2, P.WOOD[4])
        return finish(p), 3, 19
    if kind == "fence_h":
        # rails from edge to edge and a post in the middle, so a run of them is one fence
        p = Pix(16, 20)
        for (y, k) in ((7, 3.1), (12, 2.8)):
            plank(p, 0, 15, y, 3, mid=k, seed=y)
        post(p, 6, 4, 18, 4)
        p.hline(6, 9, 3, P.WOOD[4])
        p.hline(7, 8, 2, P.WOOD[4])
        for y in (8, 13):
            p.set(7, y, IRON[5])
        p.set(11, 18, P.LEAF[3])
        p.set(12, 17, P.LEAF[4])
        p.set(13, 18, P.LEAF[2])
        return finish(p), 8, 19
    p = Pix(8, 30)
    for y in range(8, 28):
        p.set(3, y, P.WOOD[4 if y % 7 else 3])
        p.set(4, y, P.WOOD[2])
        p.set(5, y, P.WOOD[0])
    for y in (4, 19):
        post(p, 2, y, y + 9, 3)
        p.hline(2, 4, y - 1, P.WOOD[4])
        p.set(3, y - 2, P.WOOD[4])
    return finish(p), 3, 29


def stump(shape=0):
    p = Pix(22, 18)
    for y in range(6, 16):
        half = 7 + (1.6 if y > 13 else 0)
        for x in range(int(10 - half), int(10 + half) + 1):
            d = (x - 10) / half
            p.set(x, y, tone(P.WOOD, 2.4 - d * 1.2 - (0.9 if smooth_noise(x * 2, y * 0.5, 2, 3 + shape) > 0.66 else 0)))
    p.ellipse(10.5, 6, 7.4, 3.4, P.WOOD[1])
    p.ellipse(10.5, 6, 6.4, 2.7, P.EARTH[5])
    p.ellipse(10.5, 6, 4.4, 1.8, P.EARTH[4])
    p.ellipse(10.5, 6, 3.2, 1.2, P.EARTH[5])
    p.set(10, 5, P.EARTH[3])
    p.set(10, 6, P.EARTH[3])
    p.line(12, 5, 16, 4, P.EARTH[3])
    if shape:
        # a new shoot on the old wood
        for (x, y, c) in ((14, 4, 2), (14, 3, 3), (14, 2, 3), (13, 1, 4), (12, 1, 4), (15, 1, 5), (16, 1, 4), (13, 0, 5), (15, 0, 5)):
            p.set(x, y, P.LEAF[c])
        for (x, y) in ((13, 12), (14, 11), (15, 11), (15, 12), (14, 12), (16, 13)):
            p.set(x, y, MOSSY[3 if y < 12 else 2])
        p.set(6, 10, P.WOOD[0])
        p.set(6, 11, P.WOOD[0])
        p.set(7, 10, P.WOOD[1])
    else:
        for (x, y) in ((4, 11), (5, 12), (4, 12)):
            p.set(x, y, MOSSY[3])
        p.hline(14, 16, 12, P.MUSHROOM[4])
        p.hline(14, 16, 11, P.MUSHROOM[3])
    p.set(3, 16, P.WOOD[1])
    p.set(18, 16, P.WOOD[0])
    return finish(p), 10, 16


def log():
    p = Pix(36, 18)
    for y in range(4, 16):
        for x in range(4, 30):
            t = (y - 4) / 11.0
            k = 3.4 - t * 2.4 - (0.7 if smooth_noise(x * 0.35, y * 1.6, 1.6, 6) > 0.62 else 0)
            p.set(x, y, tone(P.WOOD, k))
    p.ellipse(4, 10, 3, 6, P.WOOD[1])
    p.ellipse(30, 10, 4, 6, P.WOOD[1])
    p.ellipse(30, 10, 3, 4.8, P.EARTH[5])
    p.ellipse(30, 10, 2, 3.2, P.EARTH[4])
    p.ellipse(30, 10, 1, 1.6, P.EARTH[5])
    for x in range(7, 22):
        n = smooth_noise(x, 1, 4, 8)
        if n > 0.42:
            for k in range(1 + int(n * 3)):
                p.set(x, 4 + k, MOSSY[3 if k == 0 else 2])
    for (x, y) in ((23, 3), (25, 4)):
        p.hline(x - 1, x + 1, y - 1, P.MUSHROOM[3])
        p.set(x, y, P.BONE[4])
    p.rect(13, 1, 2, 3, P.WOOD[2])
    p.set(13, 0, P.WOOD[3])
    return finish(p), 17, 16


def haybale():
    p = Pix(24, 20)
    # a round bale: straw wound up, the end of the spiral toward us
    for y in range(2, 19):
        for x in range(1, 22):
            dx, dy = (x + 0.5 - 11) / 10.4, (y + 0.5 - 10.4) / 8.3
            d = dx * dx + dy * dy
            if d <= 1:
                a = math.atan2(dy, dx)
                r = math.sqrt(d)
                coil = math.sin(r * 17 - a)
                k = 3.1 - dx * 0.9 - dy * 1.1 + coil * 0.55 + (hash2(x, y, 3) - 0.5) * 0.6 - (0.7 if d > 0.82 else 0)
                p.set(x, y, tone(THATCH, k))
    for x in (6, 16):
        for y in range(3, 18):
            if p.get(x, y)[3]:
                p.set(x, y, THATCH[0] if y % 3 else P.RED[2])
    for (x, y) in ((1, 18), (4, 19), (20, 18), (23, 18), (17, 19)):
        p.set(x, y, THATCH[3])
        p.set(x + 1, y - 1, THATCH[4])
    return finish(p), 11, 19


def scarecrow():
    p = Pix(28, 38)
    cx = 13
    post(p, cx - 1, 14, 36, 2)
    p.hline(2, 24, 16, P.WOOD[3])
    p.hline(2, 24, 17, P.WOOD[1])
    # the coat hangs off the crossbar, sleeves full of straw
    for y in range(14, 28):
        half = 5 + (y - 14) * 0.18
        for x in range(int(cx - half), int(cx + half) + 1):
            d = (x - cx) / half
            p.set(x, y, tone(P.RED, 2.6 - d * 1.1 - (0.7 if x == cx else 0)))
    for s in (-1, 1):
        for k in range(8):
            x = cx + s * (5 + k)
            for y in range(14 + k // 5, 20 + k // 4):
                p.set(x, y, tone(P.RED, 2.8 if s < 0 else 1.9))
        for (dx, dy) in ((13, 0), (14, 1), (13, 2), (14, 3), (12, 4)):
            p.set(cx + s * dx, 15 + dy, THATCH[4 if s < 0 else 3])
    for x in range(cx - 5, cx + 6):
        if hash2(x, 3, 3) > 0.35:
            p.set(x, 28, THATCH[4])
            p.set(x, 29, THATCH[3]) if x % 2 else None
    p.rect(cx + 1, 21, 3, 3, P.TEAL[3])
    p.set(cx + 1, 21, P.TEAL[4])
    p.hline(cx - 5, cx + 5, 24, P.WOOD[1])
    # a head of sackcloth
    p.ellipse(cx + 0.5, 9.5, 5, 4.6, P.SAND[2])
    p.ellipse(cx - 0.5, 8.5, 3.6, 3.4, P.SAND[3])
    for ex in (cx - 2, cx + 2):
        p.set(ex, 9, INK)
        p.set(ex, 8, INK)
    p.hline(cx - 2, cx + 2, 12, P.WOOD[1])
    p.set(cx - 2, 11, P.WOOD[1])
    p.set(cx + 2, 11, P.WOOD[1])
    p.hline(cx - 4, cx + 4, 14, THATCH[3])
    for x in range(cx - 8, cx + 9):
        p.set(x, 6, THATCH[2 if x % 3 else 1])
        p.set(x, 5, THATCH[4 if x < cx else 3])
    for y in range(1, 5):
        half = 3 + y * 0.35
        for x in range(int(cx - half), int(cx + half) + 1):
            p.set(x, y, tone(THATCH, 3.7 - (x - cx) / half))
    p.hline(cx - 4, cx + 4, 4, P.RED[3])
    tufts(p, 36, (cx - 4, cx + 3))
    return finish(p), cx, 37


def stall(kind):
    """A market stall: scalloped awning, a counter with a skirt, goods in crates."""
    fruit = kind == "stall_fruit"
    a, b = (P.RED, P.BONE) if fruit else (P.VIOLET, P.LANTERN)
    p = Pix(52, 48)
    base = 46
    for x in (4, 45):
        post(p, x, 10, base, 3)
    # crates on the counter, heaped up
    goods = ((P.RED, 3), (P.LANTERN, 3), (P.GRASS, 4), (P.VIOLET, 3)) if fruit else ((P.TEAL, 3), (P.PINK, 3), (P.LANTERN, 4), (P.WATER, 3))
    for i, (r, k) in enumerate(goods):
        x0 = 5 + i * 11
        if fruit:
            for (dx, dy) in ((4, -1), (2, 1), (6, 1), (0, 3), (4, 3), (8, 3)):
                p.ellipse(x0 + dx + 1, 24 + dy, 2.2, 2.1, r[k - 1])
                p.ellipse(x0 + dx + 0.6, 23.6 + dy, 1.4, 1.4, r[k])
                p.set(x0 + dx, 23 + dy, r[min(5, k + 1)] if len(r) > k + 1 else r[k])
        else:
            for j in range(3):
                y = 21 + j * 2
                for x in range(x0 + j, x0 + 9 - (j == 0)):
                    p.set(x, y, r[min(len(r) - 1, k + 1)])
                    p.set(x, y + 1, r[k - (j == 2)])
                p.ellipse(x0 + 8.5, y + 1, 1.5, 1.4, r[k - 1])
        for y in range(27, 31):
            for x in range(x0 - 1, x0 + 10):
                p.set(x, y, P.WOOD[4 if y == 27 else 2 if x % 5 else 1])
    # the counter
    for y in range(31, base):
        for x in range(2, 50):
            k = 2.6 - (1.2 if (x - 2) % 6 == 5 else 0) - (x - 26) / 60.0 - (0.5 if y > base - 3 else 0)
            p.set(x, y, tone(P.WOOD, k))
    p.hline(1, 50, 30, P.WOOD[4])
    p.hline(1, 50, 31, P.WOOD[3])
    p.hline(1, 50, 32, P.WOOD[0])
    for x in range(3, 49):
        t = (x - 3) % 12
        drop = 34 + int(math.sin(t / 11.0 * math.pi) * 3.4)
        for y in range(33, drop + 1):
            p.set(x, y, tone(a, 2.7 - (y - 33) * 0.3))
        p.set(x, drop, P.GOLD[3])
    # awning
    for y in range(2, 15):
        inset = max(0, (6 - (y - 2)) // 3)
        for x in range(inset, 52 - inset):
            stripe = ((x + 1) // 5) % 2
            r = b if stripe else a
            top = 4.0 if r is P.BONE else 3.9 if r is P.LANTERN else 3.2
            k = top - (y - 2) * 0.09 - (x - 26) / 60.0
            p.set(x, y, tone(r, k))
    for x in range(0, 52):
        stripe = ((x + 1) // 5) % 2
        r = b if stripe else a
        t = (x + 1) % 5
        for k in range(1 + (0, 1, 2, 1, 0)[t] + 1):
            p.set(x, 14 + k, tone(r, 2.6 if r is not P.BONE else 3.0))
        for y in range(18, 23):
            c = p.get(x, y)
            if c[3]:
                p.set(x, y, darker(c, 0.34 - (y - 18) * 0.06))
    p.hline(2, 49, 1, P.WOOD[3])
    return finish(p), 25, base + 1


def patrol_post():
    """A rack of spears, a flag, a drum and a map nobody folds properly."""
    p = Pix(40, 46)
    base = 44
    for i, x in enumerate((6, 10, 14)):
        p.vline(x, 9 + i % 2, 34, P.WOOD[3])
        p.vline(x + 1, 9 + i % 2, 34, P.WOOD[1])
        for (dx, dy, k) in ((0, -5, 5), (0, -4, 5), (0, -3, 4), (1, -3, 3), (-1, -2, 4), (0, -2, 4), (1, -2, 2), (0, -1, 3), (1, -1, 2)):
            p.set(x + dx, 9 + i % 2 + dy, IRON[k])
    p.vline(23, 1, 36, P.WOOD[4])
    p.vline(24, 1, 36, P.WOOD[1])
    p.set(23, 0, P.GOLD[3])
    for x in range(25, 38):
        wave = int(round(math.sin((x - 25) * 0.55) * 1.2))
        for y in range(3, 13):
            if x < 34 or abs(y - 7.5) > (x - 33) * 1.1:
                p.set(x, y + wave, tone(P.RED, 3.1 - (x - 25) * 0.09 + (0.5 if wave < 0 else 0)))
    for (x, y) in ((29, 6), (30, 5), (30, 7), (31, 6), (30, 6)):
        p.set(x, y, P.LANTERN[4])
    for y in range(26, base + 1):
        for x in range(2, 36):
            k = 2.7 - (1.2 if (x - 2) % 6 == 5 else 0) - (x - 19) / 50.0
            p.set(x, y, tone(P.WOOD, k))
    p.hline(1, 36, 25, P.WOOD[4])
    p.hline(1, 36, 26, P.WOOD[3])
    p.hline(1, 36, 27, P.WOOD[0])
    p.hline(2, 35, base, P.WOOD[0])
    p.ellipse(18.5, 35.5, 6, 6, P.STONE[1])
    p.ellipse(18.5, 35.5, 5, 5, P.LANTERN[3])
    p.ellipse(17.5, 34.5, 3, 3, P.LANTERN[4])
    p.vline(18, 32, 38, P.LANTERN[1])
    p.hline(15, 21, 35, P.LANTERN[1])
    p.rect(26, 22, 8, 3, P.BONE[4])
    p.hline(26, 33, 24, P.BONE[2])
    p.hline(27, 30, 23, P.RED[3])
    return finish(p), 19, base + 1


def support_beam():
    """Pit props: two posts, a beam, and a lantern hanging from the middle."""
    p = Pix(34, 48)
    base = 46
    for x in (3, 26):
        post(p, x, 8, base, 4)
        p.set(x + 1, 20, P.WOOD[0])
        p.set(x + 1, 21, P.WOOD[0])
    for y in range(4, 10):
        for x in range(0, 33):
            k = 3.1 + (0.9 if y == 4 else -1 if y == 9 else 0) - x / 60.0 - (0.5 if smooth_noise(x * 0.35, y * 2, 2, 7) > 0.7 else 0)
            p.set(x, y, tone(P.WOOD, k))
    p.line(7, 17, 13, 10, P.WOOD[3])
    p.line(7, 18, 14, 10, P.WOOD[1])
    p.line(25, 17, 19, 10, P.WOOD[2])
    p.line(25, 18, 18, 10, P.WOOD[1])
    for x in (5, 28):
        p.set(x, 6, IRON[5])
    p.vline(16, 10, 13, IRON[3])
    lantern_box(p, 16, 17, 7, 6, 0)
    return finish(p), 16, base + 1


# --- stone --------------------------------------------------------------------------------------

def pillar(kind):
    broken = kind == "pillar_broken"
    r = P.STONE
    if kind == "end_pillar":
        r = ramp("1f1535", "33214f", "4e3170", "6f4b93", "a87fd0", "d8c0ef")
    p = Pix(20, 44)
    cx, base = 9, 42
    top = 16 if broken else 7
    for y in range(top, base - 3):
        for x in range(cx - 5, cx + 6):
            d = (x - cx) / 5.5
            # grooves run down the shaft
            k = 3.1 - d * 1.3 + (0.45 if (x - cx) % 3 == 0 else -0.45 if (x - cx) % 3 == 1 else 0)
            if (y - top) % 11 == 10:
                k -= 0.8
            p.set(x, y, tone(r, k))
    if broken:
        for x in range(cx - 5, cx + 6):
            n = int(3.5 + math.sin(x * 1.3) * 2.2 + hash2(x, 2, 2) * 2)
            for y in range(top - 1, top + n):
                p.p[x, y] = (0, 0, 0, 0)
            p.set(x, top + n, r[5 if x < cx + 2 else 4])
        for (x, y) in ((cx + 2, 24), (cx + 1, 25), (cx + 1, 26), (cx, 27), (cx, 28), (cx - 1, 29)):
            p.set(x, y, r[0])
        p.rect(cx + 6, base - 2, 4, 3, r[3])
        p.hline(cx + 6, cx + 9, base - 2, r[4])
    else:
        for (y, half, k) in ((2, 7, 4.6), (3, 7, 3.2), (4, 6, 2.2), (5, 6, 3.6), (6, 5, 1.6)):
            for x in range(cx - half, cx + half + 1):
                p.set(x, y, tone(r, k - (x - cx) / 14.0))
    for (y, half, k) in ((base - 3, 6, 4.2), (base - 2, 7, 3.4), (base - 1, 8, 2.6), (base, 8, 1.8)):
        for x in range(cx - half, cx + half + 1):
            if not (broken and x > cx + 5):
                p.set(x, y, tone(r, k - (x - cx) / 14.0))
    if kind == "end_pillar":
        for (x, y) in ((cx, 14), (cx - 2, 21), (cx + 2, 28), (cx, 34)):
            p.set(x, y, rgba("d8c0ef"))
            p.set(x, y + 1, rgba("a87fd0"))
    else:
        for (x, y) in ((cx - 5, base - 5), (cx - 4, base - 5), (cx - 5, base - 6), (cx - 6, base - 3), (cx - 5, base - 3)):
            p.set(x, y, MOSSY[3])
    return finish(p), cx, base + 1


def statue(kind):
    """Somebody important, or, at the still court, somebody who was in the middle of a step."""
    still = kind == "still_statue"
    r = ramp("4a4858", "6a6878", "8a889a", "aaa8b8", "cac8d6", "ecebf4") if still else P.STONE
    p = Pix(26, 44)
    cx, base = 12, 42
    for y in range(base - 9, base + 1):
        half = 9 if y > base - 2 or y < base - 7 else 8
        for x in range(cx - half, cx + half + 1):
            d = (x - cx) / 9.0
            p.set(x, y, tone(r, 2.9 - d * 0.9 + (1.4 if y == base - 9 else -0.8 if y == base - 7 or y == base - 2 else 0)))
    if not still:
        p.hline(cx - 4, cx + 4, base - 4, r[1])
        p.hline(cx - 3, cx + 3, base - 5, r[1])
    # a long coat, a face, hair
    for y in range(13, base - 9):
        half = 3.6 + max(0, y - 20) * 0.2
        for x in range(int(cx - half), int(cx + half) + 1):
            d = (x - cx) / half
            p.set(x, y, tone(r, 3.3 - d * 1.4 - (0.8 if (x - cx) in (1, -3) and y > 20 else 0)))
    p.hline(cx - 3, cx + 3, 21, r[1])
    p.ellipse(cx + 0.5, 8.5, 4, 4.2, r[3])
    p.ellipse(cx - 0.3, 7.6, 2.8, 3, r[4])
    p.hline(cx - 3, cx + 3, 4, r[2])
    p.hline(cx - 4, cx + 4, 5, r[2])
    p.set(cx - 2, 8, r[1])
    p.set(cx + 1, 8, r[1])
    p.hline(cx - 1, cx, 11, r[2])
    if still:
        # an arm flung up, one foot off the ground
        p.line(cx + 4, 15, cx + 8, 9, r[4])
        p.line(cx + 5, 15, cx + 9, 9, r[2])
        p.set(cx + 9, 7, r[4])
        p.set(cx + 8, 8, r[5])
        p.line(cx - 4, 15, cx - 7, 21, r[4])
        p.line(cx - 3, 15, cx - 6, 21, r[2])
        for (x, y) in ((cx - 7, 5), (cx + 6, 3), (cx + 10, 14), (cx - 9, 14)):
            p.set(x, y, rgba("ecebf4", 200))
    else:
        # one hand on a sword, a cloak behind
        for y in range(14, base - 9):
            for x in (cx - 5 - (y - 14) // 9, cx + 5 + (y - 14) // 9):
                p.set(x, y, r[3 if x < cx else 1])
        p.line(cx - 4, 15, cx - 5, 21, r[4])
        p.line(cx + 4, 15, cx + 4, 20, r[2])
        p.vline(cx, 20, base - 10, r[5])
        p.vline(cx + 1, 21, base - 10, r[2])
        p.hline(cx - 2, cx + 3, 20, r[4])
        for (x, y) in ((cx - 9, base - 1), (cx - 8, base - 1), (cx - 9, base - 2), (cx + 7, base), (cx + 8, base), (cx - 3, base - 9), (cx - 4, base - 9)):
            p.set(x, y, MOSSY[3])
    return finish(p), cx, base + 1


def frog_statue():
    p = Pix(24, 28)
    cx, base = 11, 26
    r = ramp("2c3a30", "42584a", "5e7a62", "7f9c7c", "a4bf9a", "cfe2bc")
    for y in range(base - 7, base + 1):
        half = 9 if y > base - 2 or y < base - 5 else 8
        for x in range(cx - half, cx + half + 1):
            p.set(x, y, tone(P.STONE, 2.9 - (x - cx) / 10.0 + (1.3 if y == base - 7 else -0.8 if y == base - 5 else 0)))
    p.ellipse(cx + 0.5, 14, 8, 6, r[2])
    p.ellipse(cx - 0.5, 13, 6.4, 4.8, r[3])
    p.ellipse(cx + 0.5, 16.5, 4.6, 3, r[4])
    for s in (-1, 1):
        p.ellipse(cx + 0.5 + s * 5, 7.5, 2.8, 2.8, r[3 if s < 0 else 2])
        p.ellipse(cx + 0.3 + s * 5, 7.2, 1.7, 1.7, r[5])
        p.set(cx + s * 5, 7, r[0])
        p.ellipse(cx + 0.5 + s * 7, 17, 3, 2.6, r[2 if s < 0 else 1])
        p.hline(cx + s * 5 - 1, cx + s * 5 + 1, 19, r[4])
    p.hline(cx - 4, cx + 4, 12, r[0])
    p.set(cx - 5, 11, r[0])
    p.set(cx + 5, 11, r[0])
    # a coin in its mouth for luck
    p.set(cx, 13, P.GOLD[4])
    p.set(cx + 1, 13, P.GOLD[2])
    for x in (cx - 8, cx - 7, cx + 6):
        p.set(x, base - 7, MOSSY[3])
        p.set(x, base - 6, MOSSY[2])
    return finish(p), cx, base + 1


def grave(kind, shape=0):
    p = Pix(20, 26)
    cx, base = 9, 23
    r = P.STONE
    if kind == "gravestone" and shape:
        # square shoulders, sunk in on one side, with a star over the name
        for y in range(3, base + 1):
            half = 6 if y > 6 else 4
            slip = int((base - y) * 0.09)
            for x in range(cx - half + slip, cx + half + 1 + slip):
                d = (x - cx - slip) / 6.0
                k = 3.0 - d * 1.2 - (0.8 if d > 0.8 else 0) + (0.8 if y in (3, 7) and d < 0.6 else 0) + (hash2(x, y, 8) - 0.5) * 0.4
                p.set(x, y, tone(r, k))
        for (x, y) in ((cx + 1, 6), (cx, 7), (cx + 1, 7), (cx + 2, 7), (cx + 1, 8)):
            p.set(x, y, r[1])
        p.hline(cx - 2, cx + 4, 11, r[1])
        p.hline(cx - 1, cx + 2, 13, r[1])
        p.line(cx - 4, 12, cx - 2, 17, r[0])
        p.set(cx - 3, 13, r[4])
    elif kind == "gravestone":
        for y in range(3, base + 1):
            half = 6 if y > 8 else 6 * math.sqrt(max(0, 1 - ((8.5 - y) / 6.0) ** 2))
            for x in range(int(round(cx - half)), int(round(cx + half)) + 1):
                d = (x - cx) / 6.0
                k = 3.2 - d * 1.1 - (0.8 if abs(d) > 0.8 and d > 0 else 0) + (0.7 if y < 5 and d < 0.4 else 0) + (hash2(x, y, 3) - 0.5) * 0.5
                p.set(x, y, tone(r, k))
        p.hline(cx - 3, cx + 3, 10, r[1])
        p.hline(cx - 2, cx + 2, 12, r[1])
        p.hline(cx - 3, cx + 1, 14, r[1])
        p.line(cx + 4, 4, cx + 2, 9, r[0])
    else:
        for y in range(2, base + 1):
            for x in range(cx - 1, cx + 3):
                p.set(x, y, tone(r, 3.4 - (x - cx + 1) * 0.7))
        for y in range(7, 11):
            for x in range(cx - 5, cx + 7):
                p.set(x, y, tone(r, 3.5 - (y - 7) * 0.6 - (x - cx) * 0.06))
        p.ellipse(cx + 1, 9, 2, 2, r[1])
        p.set(cx, 8, r[4])
    # earth, grass, and somebody still brings flowers
    p.ellipse(cx + 0.5, base, 9, 2, P.EARTH[1])
    p.ellipse(cx + 0.5, base - 0.4, 8, 1.4, P.EARTH[2])
    tufts(p, base, (2, 6, 15))
    for (x, y, c) in ((12, base - 2, P.PINK), (14, base - 3, P.LANTERN)) if not shape else ((4, base - 2, P.VIOLET), (7, base - 1, P.PINK)):
        p.set(x, y, c[3])
        p.set(x, y + 1, P.LEAF[3])
    for (x, y) in ((cx - 5, 17), (cx - 5, 18), (cx - 4, 18), (cx - 5, 19)) if kind == "gravestone" and not shape else ((cx + 5, 19), (cx + 5, 20), (cx + 4, 20), (cx + 6, 21)) if shape else ((cx - 1, 18), (cx - 1, 19), (cx, 19)):
        p.set(x, y, MOSSY[3])
    return finish(p), cx, base + 1


def sarcophagus():
    p = Pix(34, 30)
    r = P.STONE
    for y in range(12, 28):
        for x in range(2, 31):
            d = (x - 16) / 15.0
            k = 2.5 - d * 0.8 - (0.9 if y in (18, 27) or (x - 2) % 10 == 9 else 0)
            p.set(x, y, tone(r, k))
    for i, x in enumerate((5, 15, 25)):
        p.ellipse(x + 1.5, 22, 2.6, 3, r[1])
        p.set(x + 1, 21, r[4])
        p.set(x + 1, 22, r[4])
        p.set(x, 23, r[3])
        p.set(x + 2, 23, r[3])
    # the lid, and whoever lies under it carved on top
    for y in range(4, 13):
        for x in range(0, 33):
            k = 4.0 - (x - 16) / 30.0 - (1.8 if y == 12 else 1.0 if y == 11 else 0)
            p.set(x, y, tone(r, k))
    p.ellipse(7, 7, 3.4, 2.8, r[5])
    p.set(6, 7, r[2])
    p.set(8, 7, r[2])
    for x in range(11, 28):
        half = 2.8 - (x - 11) * 0.06
        for y in range(int(7 - half), int(7 + half) + 1):
            p.set(x, y, tone(r, 4.6 - (y - 4) * 0.35))
    p.hline(12, 17, 7, r[2])
    p.vline(16, 5, 9, r[2])
    p.hline(3, 29, 4, r[5])
    for (x, y) in ((1, 26), (2, 26), (1, 25), (28, 27), (29, 27), (29, 26)):
        p.set(x, y, MOSSY[2])
    return finish(p), 16, 28


def anvil():
    """On a stump with an iron hoop round it: horn to the left, a face worn bright, and a hammer that somebody will want back."""
    p = Pix(30, 29)
    # the stump
    for y in range(17, 27):
        for x in range(7, 22):
            d = (x - 14) / 8.0
            k = 2.7 - d * 1.1 - (1.0 if (x + (1 if y > 21 else 0)) % 4 == 0 else 0) - (0.7 if y > 24 else 0)
            p.set(x, y, tone(P.WOOD, k))
    p.hline(8, 20, 17, P.WOOD[5] if len(P.WOOD) > 5 else P.WOOD[4])
    p.hline(7, 21, 18, tone(P.WOOD, 3.4))
    for x in range(7, 22):
        p.set(x, 21, tone(IRON, 4.0 - (x - 7) * 0.13))
        p.set(x, 22, tone(IRON, 2.4 - (x - 7) * 0.1))
    p.set(11, 21, IRON[5])
    p.set(18, 21, IRON[5])
    # the iron: foot, waist, body, and the face with its horn
    for (y, x0, x1, k) in ((16, 7, 21, 2.2), (15, 8, 20, 3.8), (14, 9, 19, 2.6), (13, 10, 17, 2.4), (12, 10, 17, 2.8), (11, 8, 19, 2.0), (10, 5, 21, 2.6), (9, 2, 22, 3.4),
                           (8, 0, 22, 4.4), (7, 4, 22, 5.0)):
        for x in range(x0, x1 + 1):
            p.set(x + 2, y, tone(IRON, k - (x - 11) / 14.0))
    p.hline(8, 22, 7, rgba("f0f2fa"))
    p.set(22, 8, IRON[1])
    p.set(23, 8, IRON[1])
    # the hammer across it
    for (x, y, k) in ((13, 3, 5), (14, 3, 4), (15, 3, 4), (16, 3, 3), (13, 4, 4), (14, 4, 3), (15, 4, 3), (16, 4, 2), (13, 5, 3.4), (14, 5, 2.6), (15, 5, 2.6), (16, 5, 1.6),
                      (13, 6, 2.6), (14, 6, 2), (15, 6, 2), (16, 6, 1.2)):
        p.set(x, y, tone(IRON, k))
    for i in range(9):
        y = 5 - i // 4
        p.set(17 + i, y, P.WOOD[4])
        p.set(17 + i, y + 1, P.WOOD[2])
    return finish(p), 14, 27


def mine_cart():
    p = Pix(28, 26)
    cx = 13
    # ore heaped over the edge
    for (x, y, c) in ((6, 6, P.STONE), (11, 4, P.GOLD), (16, 5, P.STONE), (20, 7, P.CRYSTAL), (9, 7, P.CRYSTAL), (14, 7, P.STONE), (18, 8, P.GOLD)):
        p.ellipse(x + 0.5, y + 0.5, 3, 2.6, c[1])
        p.ellipse(x, y, 2, 1.7, c[3])
        p.set(x - 1, y - 1, c[-1])
    for y in range(9, 20):
        half = 11 - (y - 9) * 0.25
        for x in range(int(cx - half), int(cx + half) + 1):
            d = (x - cx) / half
            p.set(x, y, tone(IRON, 2.9 - d * 1.1 - (0.9 if y == 14 else 0)))
    p.hline(1, 25, 8, IRON[5])
    p.hline(1, 25, 9, IRON[3])
    p.hline(1, 25, 10, IRON[1])
    for x in (4, 13, 21):
        p.vline(x, 10, 19, IRON[4])
        p.vline(x + 1, 10, 19, IRON[1])
        p.set(x, 12, IRON[5])
        p.set(x, 17, IRON[5])
    for x in (7, 19):
        p.ellipse(x + 0.5, 21, 3.4, 3.4, IRON[1])
        p.ellipse(x + 0.5, 21, 2.2, 2.2, IRON[4])
        p.set(x, 21, IRON[1])
    return finish(p), cx, 24


def rock(kind, shape=0):
    lava = ramp("140e10", "221a1c", "322628", "463438", "5e484e", "7a6268")
    if kind == "basalt":
        p = Pix(22, 30)
        for i, (x, top, w) in enumerate((((8, 6, 4), (2, 13, 4), (14, 11, 4), (5, 18, 4), (11, 17, 4)), ((4, 8, 4), (13, 4, 4), (9, 10, 4), (1, 17, 4), (15, 16, 4), (6, 20, 4)))[shape]):
            for y in range(top, 28):
                for xx in range(x, x + w + 1):
                    k = 3.2 - (xx - x) * 0.55 + (1.2 if y < top + 2 else 0) - (0.4 if y > 24 else 0)
                    p.set(xx, y, tone(lava, k))
                p.set(x, y, lava[1]) if y > top + 1 else None
                p.set(x + 1, y, lava[4]) if y > top + 1 and hash2(i, y // 4, 3) > 0.45 else None
        return finish(p), 10, 28
    sizes = {"rock_s": (22, 18), "rock_l": (36, 28), "rock_mossy": (36, 28), "ore_rock": (26, 22), "lava_rock": (28, 22)}
    w, h = sizes[kind]
    p = Pix(w, h)
    r = lava if kind == "lava_rock" else P.STONE
    cx = w / 2.0
    seed = {"rock_s": (2, 6, 1), "rock_l": (1, 6, 18), "rock_mossy": (5, 17, 12), "ore_rock": (9, 4), "lava_rock": (4, 10)}[kind][shape]
    if w > 30:
        boulder(p, cx + (9 if shape != 1 else -10), h * 0.62, 7, 7, r, seed + 6)
    boulder(p, cx - ((2, -3, 2)[shape] if w > 30 else 0), h / 2.0 + 0.5, w / 2.0 - (5 if w > 30 else 2), h / 2.0 - 2.5, r, seed)
    if w > 30:
        # a crack, and a few spots of lichen
        x, y = cx - 6 + shape * 4, h * 0.3
        for k in range(6):
            p.set(int(x), int(y), r[1]) if p.get(int(x), int(y))[3] else None
            x, y = x + (hash2(k, seed, 21) - 0.35) * 1.8, y + 1
        for k in range(5):
            x, y = int(cx - 10 + hash2(k, seed, 22) * 16), int(h * 0.35 + hash2(k, seed, 23) * 8)
            if p.get(x, y)[3]:
                p.set(x, y, MOSSY[4] if k % 2 else P.BONE[3])
    if kind == "rock_mossy":
        for x in range(w):
            for y in range(h):
                c = p.get(x, y)
                if c[3]:
                    deep = 0
                    while deep < 9 and p.get(x, y - deep)[3]:
                        deep += 1
                    if deep < 2.5 + smooth_noise(x, 1, 4, 7) * 5:
                        p.set(x, y, MOSSY[4 if deep == 1 else 3 if deep < 4 else 2])
    if kind == "ore_rock":
        for (x, y, c) in (((8, 8, P.GOLD), (14, 6, P.GOLD), (17, 11, P.CRYSTAL), (10, 13, P.CRYSTAL), (6, 12, P.GOLD)),
                          ((6, 9, P.CRYSTAL), (11, 6, P.GOLD), (16, 8, P.GOLD), (13, 12, P.GOLD), (8, 14, P.CRYSTAL), (19, 13, P.CRYSTAL)))[shape]:
            p.rect(x, y, 2, 2, c[2])
            p.set(x, y, c[4])
            p.set(x + 1, y + 1, c[1])
    if kind == "lava_rock":
        veins, hot, dim = ((((6, 9, 11, 13), (11, 13, 17, 9), (17, 9, 21, 12), (11, 13, 10, 17)), ((11, 13), (17, 9), (12, 12)), ((7, 10), (13, 12), (19, 11))),
                           (((5, 12, 10, 8), (10, 8, 14, 12), (14, 12, 22, 10), (14, 12, 15, 17)), ((10, 8), (14, 12), (15, 13)), ((7, 11), (12, 11), (19, 11))))[shape]
        for (x0, y0, x1, y1) in veins:
            p.line(x0, y0, x1, y1, P.EMBER[4])
        for (x, y) in hot:
            p.set(x, y, P.LANTERN[4])
        for (x, y) in dim:
            p.set(x, y + 1, P.EMBER[2])
    elif kind != "ore_rock":
        base = max(y for y in range(h) for x in range(w) if p.get(x, y)[3])
        tufts(p, base, (int(cx - w * 0.36), int(cx + w * 0.3)))
    base = max(y for y in range(h) for x in range(w) if p.get(x, y)[3])
    return finish(p), int(cx), base + 1


def crystal(kind, shape=0):
    big = kind == "crystal_l"
    r = {"crystal_violet": P.VIOLET}.get(kind, ramp("2a2f6b", "3e4fa3", "5d7fd6", "8db5f0", "cce4ff", "ffffff"))
    w, h = (32, 38) if big else (24, 28)
    p = Pix(w, h)
    cx, base = w // 2 - 1, h - 3
    # (foot x, lean, half width, height), the ones at the back first
    shards = ((cx - 6, -5, 3, 18), (cx + 6, 5, 3, 16), (cx + 1, 1, 4.4, 32), (cx - 4, -2, 3, 22), (cx + 5, 3, 3, 11)) if big and not shape \
        else ((cx - 7, -4, 2.8, 13), (cx + 5, 4, 3.4, 25), (cx - 3, -3, 4.2, 30), (cx + 7, 5, 2.6, 13), (cx + 1, 1, 3, 15)) if big \
        else (((cx - 5, -4, 2.4, 12), (cx + 5, 3, 2.4, 13), (cx, 0, 3.4, 23), (cx - 3, -2, 2, 9)),
              ((cx + 5, 4, 2.6, 17), (cx - 6, -3, 2.2, 10), (cx - 2, -2, 3.2, 21), (cx + 3, 1, 2.2, 10)),
              ((cx - 4, -4, 2.8, 18), (cx + 6, 3, 2, 9), (cx + 2, 1, 3.2, 20), (cx - 1, 0, 2.2, 11)))[shape]
    for (fx, lean, half, tall) in shards:
        for y in range(base - tall, base + 1):
            t = (base - y) / float(tall)
            hw = half * (min(1, (1 - t) * 3.4) if t > 0.7 else 1.0 - 0.12 * t)
            mx = fx + lean * t
            for x in range(int(round(mx - hw)), int(round(mx + hw)) + 1):
                d = (x - mx) / max(0.7, half)
                k = 4.2 if d < -0.25 else 3.0 if d < 0.3 else 1.6
                if t > 0.7:
                    k += 0.8 if d < 0.2 else 0.2
                k -= (1 - t) * 0.6
                p.set(x, y, tone(r, k))
            p.set(int(round(mx - hw * 0.35)), y, tone(r, 5 if t > 0.25 else 4.2))
    p.ellipse(cx + 0.5, base, w * 0.36, 2, P.STONE[2])
    p.ellipse(cx - 0.5, base - 0.5, w * 0.28, 1.2, P.STONE[3])
    return finish(p), cx, base + 2


def ice_spike(shape=0):
    p = Pix(26, 32)
    r = ramp("4a6c94", "6b93ba", "94bdd9", "c4e0f0", "eef8ff", "ffffff")
    cx, base = 12, 29
    for (fx, lean, half, tall) in (((cx - 6, -2, 2.6, 15), (cx + 6, 2, 2.8, 17), (cx, 0, 3.6, 27), (cx + 3, 2, 2, 9), (cx - 3, -1, 2, 8)),
                                   ((cx + 5, 3, 3, 21), (cx - 7, -2, 2.2, 11), (cx - 3, -2, 3.4, 25), (cx + 2, 1, 2.4, 13), (cx + 8, 2, 1.8, 8)))[shape]:
        for y in range(base - tall, base + 1):
            t = (base - y) / float(tall)
            hw = half * (1 - t) ** 0.8
            mx = fx + lean * t
            for x in range(int(round(mx - hw)), int(round(mx + hw)) + 1):
                d = (x - mx) / max(0.6, half)
                p.set(x, y, tone(r, 4.2 - (d + 0.4) * 2.2 + t * 0.6))
    p.ellipse(cx + 0.5, base, 10, 2, r[3])
    p.ellipse(cx - 1.5, base - 0.4, 7, 1.2, r[5])
    return finish(p), cx, base + 2


def beehive():
    p = Pix(20, 26)
    cx = 9
    for y in range(3, 20):
        band = (y - 3) // 3
        half = (3.4, 5.4, 6.8, 7.4, 7.2, 6.4)[min(5, band)]
        for x in range(int(round(cx - half)), int(round(cx + half)) + 1):
            d = (x - cx) / half
            k = 3.4 - d * 1.4 + (0.7 if (y - 3) % 3 == 0 else -0.9 if (y - 3) % 3 == 2 else 0)
            p.set(x, y, tone(THATCH, k))
    p.ellipse(cx + 0.5, 15.5, 2.2, 2.2, INK)
    plank(p, 1, 17, 20, 2, mid=3)
    for x in (3, 14):
        p.rect(x, 22, 2, 3, P.WOOD[2])
    for (x, y) in ((3, 6), (16, 11), (14, 3)):
        p.set(x, y, P.LANTERN[4])
        p.set(x + 1, y, INK)
        p.set(x, y - 1, rgba("ffffff", 190))
    return finish(p), cx, 25


def pumpkin(shape=0):
    """Ribs, from the outer ones in. No two in a row should look alike, so there are three."""
    p = Pix(24, 22)
    cx = 11
    r = ramp("5e2114", "9c3d1a", "cf611c", "ee8a2a", "ffb648", "ffdc8c")
    wide, y0, y1, ribs = ((10, 6, 18, (-6.4, 6.4, -3.4, 3.4, 0)), (8.4, 3.6, 18, (-5, 5, -2.6, 2.6, 0)), (9, 8, 18, (-6, 6, -3, 3, 0.4)))[shape]
    mid, half_tall = (y0 + y1) / 2.0, (y1 - y0) / 2.0
    for dx in ribs:
        half = wide * 0.4
        for y in range(int(y0) - 1, int(y1) + 1):
            t = (y + 0.5 - mid) / half_tall
            if abs(t) >= 1:
                continue
            hw = half * math.sqrt(1 - t * t) * (1 - 0.06 * abs(dx) / 3)
            for x in range(int(round(cx + dx - hw)), int(round(cx + dx + hw))):
                d, e = (x + 0.5 - cx) / wide, (x + 0.5 - cx - dx) / half
                k = 3.5 - d * 1.5 - t * 1.1 - (1.3 if e > 0.55 else 0.5 if e > 0.2 else -0.5 if -0.5 < e < -0.1 and t < 0.2 else 0)
                p.set(x, y, tone(r, k))
    top = int(y0)
    # the stalk is dry and bent, with one leaf and a bit of vine left on it
    bend = (1, -1, 1)[shape]
    for (dx, dy, c) in ((0, 0, 1), (1, 0, 0), (0, -1, 2), (1, -1, 1), (0, -2, 3), (1, -2, 1), (bend, -3, 4), (bend + 1, -3, 2)):
        p.set(cx - 1 + dx, top + dy, (P.LEAF[1], P.LEAF[2], P.LEAF[3], P.LEAF[4], P.LEAF[5])[c])
    leaf = ((3, -1, 4), (4, -2, 5), (5, -2, 4), (6, -1, 3), (4, -1, 4), (5, -1, 3), (5, 0, 2), (6, 0, 2))
    for (dx, dy, c) in leaf if shape != 2 else ():
        p.set(cx - 1 + (dx if bend > 0 else 1 - dx), top + dy, P.LEAF[c])
    if shape == 2:
        for (dx, dy) in ((-2, -1), (-3, -2), (-4, -2), (-5, -1), (-5, 0), (-4, 0)):
            p.set(cx - 1 + dx, top + dy, P.LEAF[4 if dy < -1 else 3])
    return finish(p), cx, 19


def garden_bed():
    p = Pix(38, 24)
    for y in range(9, 20):
        for x in range(2, 34):
            row = (y - 9) % 4
            p.set(x, y, tone(P.EARTH, (1.7, 1.2, 0.8, 1.4)[row] + (hash2(x // 2, y, 2) - 0.5) * 0.6))
    for (y, x0, x1) in ((8, 1, 34), (20, 1, 34)):
        plank(p, x0, x1, y, 2 if y == 8 else 3, mid=3)
    for x in (1, 33):
        p.vline(x, 8, 21, P.WOOD[4 if x == 1 else 2])
        p.vline(x + 1, 8, 21, P.WOOD[2 if x == 1 else 1])
    # lettuces behind, carrots and strawberries in front
    for x in (6, 13, 20, 27):
        p.ellipse(x + 0.5, 9, 3, 2.6, P.LEAF[2])
        p.ellipse(x, 8.4, 2, 1.8, P.LEAF[4])
        p.set(x, 8, P.LEAF[5])
        p.set(x + 1, 9, P.LEAF[3])
    for i, x in enumerate((5, 10, 15, 20, 25, 30)):
        p.set(x, 15, P.LEAF[4])
        p.set(x - 1, 14, P.LEAF[3])
        p.set(x + 1, 14, P.LEAF[4])
        p.set(x, 13, P.LEAF[5])
        p.set(x, 16, P.LANTERN[2] if i % 2 else P.RED[3])
        p.set(x, 17, P.LANTERN[1] if i % 2 else P.RED[2])
        if i % 2 == 0:
            p.set(x + 1, 16, P.RED[4])
    return finish(p), 17, 23


def rocking_chair():
    p = Pix(22, 28)
    # seen a little from the side: runners, seat, a tall back with slats, a folded blanket
    for x in range(1, 20):
        y = 25 - int(round(((x - 10) / 9.0) ** 2 * 3))
        p.set(x, y, P.WOOD[3])
        p.set(x, y + 1, P.WOOD[1])
    for (x, y0, y1) in ((4, 12, 23), (15, 15, 23)):
        p.vline(x, y0, y1, P.WOOD[3])
        p.vline(x + 1, y0, y1, P.WOOD[1])
    for k in range(4):
        x = 3 + k * 3
        p.line(x, 14, x - 1 + (k == 0), 3, P.WOOD[3 if k < 2 else 2])
        p.line(x + 1, 14, x + (k == 0), 3, P.WOOD[1])
    p.hline(2, 13, 2, P.WOOD[4])
    p.hline(2, 13, 3, P.WOOD[2])
    p.hline(3, 13, 8, P.WOOD[3])
    plank(p, 2, 17, 15, 3, mid=3.3)
    p.hline(11, 18, 11, P.WOOD[4])
    p.hline(11, 18, 12, P.WOOD[1])
    p.vline(17, 12, 15, P.WOOD[2])
    for y in range(13, 19):
        for x in range(4, 11):
            p.set(x, y, tone(P.TEAL, 3.4 - (0.9 if (x + y) % 3 == 0 else 0)))
    p.hline(4, 10, 19, P.TEAL[1])
    return finish(p), 10, 27


def tent():
    """Red canvas over two poles, a flap thrown open."""
    p = Pix(46, 40)
    cx, base = 22, 37
    for y in range(4, base + 1):
        t = (y - 4) / float(base - 4)
        hw = 1 + 20 * (t ** 1.12)
        for x in range(int(cx - hw), int(cx + hw) + 1):
            d = (x - cx) / hw
            stripe = int(abs(d) * 4.2) % 2
            r = P.RED if stripe == 0 else P.SAND
            p.set(x, y, tone(r, (2.9 if r is P.RED else 3.4) - d * 1.0 - (0.5 if abs(d) > 0.94 else 0)))
    for y in range(14, base + 1):
        hw = (y - 14) * 0.36
        for x in range(int(cx - hw), int(cx + hw) + 1):
            p.set(x, y, tone(ramp("150c16", "241420", "3a1e2a", "5a3034"), 0.3 + (y - 14) / 12.0))
        p.set(int(cx + hw) + 1, y, P.RED[4])
        p.set(int(cx + hw) + 2, y, P.RED[3])
        p.set(int(cx + hw) + 3, y, P.RED[1])
    p.line(cx - 17, 30, cx - 21, base + 1, P.BONE[2])
    p.line(cx + 17, 30, cx + 21, base + 1, P.BONE[2])
    p.vline(cx, 0, 5, P.WOOD[2])
    p.set(cx + 1, 1, P.LANTERN[4])
    p.set(cx + 2, 1, P.LANTERN[3])
    p.set(cx + 1, 2, P.LANTERN[3])
    return finish(p), cx, base + 1


def banner():
    p = Pix(20, 44)
    p.vline(3, 2, 42, P.WOOD[4])
    p.vline(4, 2, 42, P.WOOD[2])
    p.vline(5, 3, 42, P.WOOD[0])
    p.rect(3, 0, 2, 2, P.GOLD[3])
    p.hline(3, 17, 4, P.WOOD[3])
    p.hline(3, 17, 5, P.WOOD[1])
    for y in range(6, 28):
        for x in range(7, 17):
            cut = abs(x - 11.5) * 0.9
            if y < 23 + cut:
                k = 2.8 - (x - 7) * 0.1 + (0.5 if (x + y // 5) % 5 == 0 else 0)
                p.set(x, y, P.GOLD[3] if x in (7, 16) else tone(P.RED, k))
    for (x, y, c) in ((11, 11, 4), (12, 11, 4), (10, 12, 3), (11, 12, 5), (12, 12, 5), (13, 12, 3), (10, 13, 3), (11, 13, 4), (12, 13, 4), (13, 13, 3), (11, 14, 2), (12, 14, 2),
                      (11, 9, 3), (12, 9, 3), (8, 12, 3), (15, 12, 3), (11, 16, 3), (12, 16, 3)):
        p.set(x, y, P.LANTERN[c])
    p.hline(1, 7, 42, IRON[3])
    p.hline(1, 7, 43, IRON[1])
    return finish(p), 4, 43


def chest(opened):
    p = Pix(22, 22)
    base = 19
    for y in range(11, base + 1):
        for x in range(2, 19):
            k = 2.7 - (x - 10) / 18.0 - (1 if y == 15 else 0)
            p.set(x, y, tone(P.WOOD, k))
    if opened:
        for y in range(2, 9):
            for x in range(2, 19):
                p.set(x, y, tone(P.WOOD, 1.7 - (y - 2) * 0.1))
        p.hline(2, 18, 2, P.WOOD[3])
        p.rect(3, 9, 15, 3, INK)
        for (x, y) in ((6, 10), (9, 10), (13, 10), (11, 11), (7, 11)):
            p.set(x, y, P.GOLD[3])
        for x in (2, 18):
            p.vline(x, 2, 10, P.GOLD[2])
    else:
        for y in range(3, 11):
            arch = 0 if y > 5 else (1 if y == 5 else 2 if y == 4 else 3)
            for x in range(2 + arch, 19 - arch):
                p.set(x, y, tone(P.WOOD, 3.8 - (y - 3) * 0.2 - (x - 10) / 18.0))
        p.hline(5, 15, 3, P.WOOD[4])
    p.hline(2, 18, 11, P.GOLD[3])
    p.hline(2, 18, 12, P.GOLD[1])
    for x in (2, 3, 17, 18):
        p.vline(x, 12, base, P.GOLD[3 if x in (2, 17) else 1])
    if not opened:
        for x in (5, 15):
            p.vline(x, 4, 10, P.GOLD[2])
        p.rect(9, 9, 3, 5, P.GOLD[3])
        p.set(10, 11, INK)
        p.set(10, 12, INK)
        p.set(9, 9, P.GOLD[4])
    p.hline(2, 18, base, P.WOOD[0])
    return finish(p), 10, base + 1


def bed():
    p = Pix(24, 36)
    for y in range(6, 33):
        for x in range(2, 21):
            p.set(x, y, P.WOOD[2])
    for y in range(1, 8):
        for x in range(1, 22):
            p.set(x, y, tone(P.WOOD, 3.4 - (y - 1) * 0.25 - x / 40.0))
    p.hline(1, 21, 1, P.WOOD[4])
    for x in (1, 21):
        p.set(x, 0, P.GOLD[3])
    p.rect(4, 8, 15, 6, P.BONE[4])
    p.hline(4, 18, 13, P.BONE[3])
    p.vline(11, 8, 13, P.BONE[3])
    for y in range(14, 31):
        for x in range(3, 20):
            check = ((x - 3) // 4 + (y - 14) // 4) % 2
            p.set(x, y, tone(P.TEAL, (3.2 if check else 2.4) - (x - 11) / 20.0 - (0.4 if y > 28 else 0)))
    p.hline(3, 19, 14, P.TEAL[5])
    p.hline(3, 19, 15, P.TEAL[4])
    for y in range(31, 35):
        for x in range(1, 22):
            p.set(x, y, tone(P.WOOD, 3.4 - (y - 31) * 0.7))
    return finish(p), 11, 35


def portal(frame):
    """A stone ring with something violet turning in it."""
    p = Pix(44, 52)
    cx, cy, base = 21, 24, 49
    for y in range(2, base):
        for x in range(1, 42):
            dx, dy = (x + 0.5 - cx) / 14.5, (y + 0.5 - cy) / 18.5
            d = math.sqrt(dx * dx + dy * dy)
            a = math.atan2(dy, dx)
            if d <= 0.86:
                swirl = math.sin(a * 3 + d * 9 - frame * math.pi / 2)
                k = 3.4 - d * 2.6 + swirl * 0.75
                p.set(x, y, tone(P.VIOLET, max(0.2, k + (1.6 if d < 0.18 else 0))))
            elif d <= 1.12:
                seg = a / (2 * math.pi) * 16
                joint = abs(seg - round(seg)) < 0.09
                p.set(x, y, tone(P.STONE, 3.0 - dx * 0.9 - dy * 0.7 - (1.3 if joint else 0) + (0.6 if d > 1.05 else 0)))
    for i in range(8):
        a = i / 8.0 * 2 * math.pi + math.pi / 8
        x, y = int(cx + math.cos(a) * 14.4), int(cy + math.sin(a) * 18.4)
        c = P.VIOLET[5] if (i + frame) % 4 == 0 else P.VIOLET[4]
        p.set(x, y, c)
        p.set(x, y + 1, c)
    for i in range(7):
        a = i * 2.4 + frame * 0.5
        r = 3 + (i * 37 % 9)
        p.set(int(cx + math.cos(a) * r), int(cy + math.sin(a) * r * 1.25), P.VIOLET[5])
    for k, (half, y) in enumerate(((13, base - 5), (15, base - 3), (17, base - 1))):
        for yy in range(2):
            for x in range(cx - half, cx + half + 1):
                p.set(x, y + yy, tone(P.STONE, (4.2 if yy == 0 else 2.4) - (x - cx) / 40.0))
    return finish(p), cx, base + 1


# --- small green things ---------------------------------------------------------------------------

def wheat(kind=0):
    # a clump as wide as a tile: straw standing close at the foot, three rows of ears over it
    p = Pix(20, 26)
    r = ramp("7a5a22", "9c7830", "bf9840", "dcb858", "f0d684", "fdeebc")
    q = kind * 40
    for x in range(1, 19):
        top = 12 + int(hash2(x, 3 + q, 1) * 3)
        for y in range(top, 26):
            p.set(x, y, tone(r, (1.9 if x % 3 == 0 else 1.1 if x % 3 == 1 else 0.6) - max(0, y - 21) * 0.12))
    for row, (y0, start, k0) in enumerate(((1, 2, 2.5), (5, 0, 3.1), (9, 2, 3.7))):
        for i in range(5):
            x = 1 + start // 2 + i * 4 + int(hash2(i, row + q, 5) * 2) - (row == 1)
            y = y0 + int(hash2(i, row + q, 7) * 3)
            lean = 1 if hash2(i, row + q, 9) > 0.45 else -1
            for k in range(7):
                xx = x + (lean if k < 2 else 0)
                p.set(xx, y + k, tone(r, k0 + 0.8 - (k % 2) * 0.35))
                if 0 < k < 6:
                    p.set(xx + 1, y + k, tone(r, k0 - 0.5 - (k % 2) * 0.35))
            p.set(x + lean, y - 1, tone(r, k0 + 1.0))
    return p, 9, 25


def cactus():
    p = Pix(24, 34)
    g = ramp("1b3b33", "2a5a3a", "3d7a46", "569a50", "7cba62", "a8d884")
    def arm(x0, y0, y1, half):
        for y in range(y0, y1 + 1):
            hw = half if y > y0 + 1 else half - 1
            for x in range(int(x0 - hw), int(x0 + hw) + 1):
                d = (x - x0) / max(1.0, half)
                p.set(x, y, tone(g, 3.1 - d * 1.4 - (0.8 if (x - int(x0)) % 2 == 1 else 0)))
    arm(11, 4, 32, 4)
    arm(3.5, 12, 20, 2)
    arm(19, 9, 17, 2)
    p.rect(4, 18, 4, 4, g[2])
    p.hline(4, 7, 18, g[4])
    p.rect(15, 15, 4, 4, g[2])
    p.hline(15, 18, 15, g[3])
    for (x, y) in ((9, 8), (13, 12), (9, 17), (13, 22), (9, 26), (3, 14), (19, 11)):
        p.set(x, y, P.SAND[4])
    for (x, y) in ((10, 2), (11, 1), (12, 2), (11, 3)):
        p.set(x, y, P.PINK[3])
    p.set(11, 2, P.LANTERN[4])
    p.set(3, 10, P.PINK[4])
    p.set(4, 10, P.PINK[3])
    return finish(p), 11, 33


def made():
    out = {"sign": sign(), "well": well(), "crate": crate(), "barrel": barrel(), "haybale": haybale(), "scarecrow": scarecrow(),
           "bench": bench(), "notice_board": notice_board(), "patrol_post": patrol_post(), "cart": cart(), "trough": trough(),
           "beehive": beehive(), "anvil": anvil(), "mine_cart": mine_cart(), "support_beam": support_beam(),
           "sarcophagus": sarcophagus(), "tent_red": tent(), "banner": banner(), "chest": chest(False), "chest_open": chest(True),
           "bed": bed(), "garden_bed": garden_bed(), "rocking_chair": rocking_chair(), "lantern_ground": lantern_ground(),
           "log": log(), "frog_statue": frog_statue(), "cactus": cactus()}
    for n in ("pillar", "pillar_broken", "end_pillar"):
        out[n] = pillar(n)
    for n in ("statue", "still_statue"):
        out[n] = statue(n)
    for n in ("fence_h", "fence_v", "fence_post"):
        out[n] = fence(n)
    for n in ("gravestone", "grave_cross"):
        out[n] = grave(n)
    out["gravestone~1"] = grave("gravestone", 1)
    for n in ("stall_fruit", "stall_cloth"):
        out[n] = stall(n)
    # one shape over and over looks stamped, so what stands about in numbers comes in a few (the game picks by where it stands)
    for (n, draw, count) in (("rock_s", rock, 3), ("rock_l", rock, 3), ("rock_mossy", rock, 3), ("ore_rock", rock, 2), ("lava_rock", rock, 2), ("basalt", rock, 2),
                             ("crystal_s", crystal, 3), ("crystal_l", crystal, 2), ("crystal_violet", crystal, 3)):
        for kind in range(count):
            out[n if kind == 0 else "%s~%d" % (n, kind)] = draw(n, kind)
    for (n, draw, count) in (("wheat", wheat, 4), ("pumpkin", pumpkin, 3), ("stump", stump, 2), ("ice_spike", ice_spike, 2)):
        for kind in range(count):
            out[n if kind == 0 else "%s~%d" % (n, kind)] = draw(kind)
    return out


def animated():
    return {"lamp": lambda f: lamp(f), "lamp_hang": lambda f: lamp(f, True), "great_lantern": great_lantern, "fountain": fountain,
            "forge": forge, "campfire": campfire, "brazier": brazier, "portal": portal}
