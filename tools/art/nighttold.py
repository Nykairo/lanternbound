"""What the Night Road's chapters talk about, big enough to be what they say it is.

A whale the size of a village, a gate as tall as a tower, a mill with ON STRIKE on its door, a clock tower
that stopped at three, birds asleep in rows along the cliffs, hunters round a fire. night_extras.py puts
them on the maps, and says which of them change once the story has been there.
"""
import math


from px import Pix, rgba, mix, hash2, smooth_noise
import palette as P
import houses as H
from houses import tone, GLOW, TIMBER, SLATE
from clay import Clay, Mini, fur, rough, both

INK = P.INK


def ramp(*hexes):
    return [rgba(h) for h in hexes]


STAR = ramp("6b6a9a", "9a9ac8", "cdd0ee", "f4f0d0", "fff6b0", "ffffff")
NIGHT_STONE = ramp("14111f", "221e33", "332e4a", "4a4466", "686188", "8d87ad")
SILVER = ramp("4a5270", "6e789c", "9aa6c8", "c6d0e6", "eef4ff")
GREY_WOOD = ramp("2a2630", "3e3844", "565060", "726c7c", "928c9c")


# --- the Sea of Sleep: "A whale the size of a village, fast asleep." -------------------------------------

WHALE = ramp("101a3c", "18285a", "24397a", "34529a", "4e72ba", "7ea0d8")
BELLY = ramp("3c4c7c", "5a6e9e", "8498c4", "aebfe0", "d8e4f6")


def whale(frame):
    """Lull. He breathes: his back comes up a little, and goes down again, and the water knows it."""
    w, h = 190, 84
    up = (0, 1, 2, 1)[frame]
    c = Clay(w, h)
    skin = both(rough(0.35, 7, 4), rough(0.25, 2.5, 9))
    # the flukes, up out of the water behind him
    c.limb([(146, 62 - up * 0.3, 13), (162, 52, 8), (170, 40, 5), (172, 33, 4)], WHALE, z=-6, mid=2.5, look=skin)
    c.limb([(172, 33, 4), (162, 25, 5), (148, 22, 1.6)], WHALE, z=-3, mid=3.0, look=skin)
    c.limb([(172, 33, 4), (180, 26, 4.6), (188, 26, 1.4)], WHALE, z=-4, mid=2.4, look=skin)
    # the great round back of him
    c.ball(84, 56 - up, 78, 36 + up, WHALE, z=0, rz=30, mid=2.7, gain=2.6, look=skin)
    c.ball(40, 58 - up * 0.6, 37, 26 + up * 0.5, WHALE, z=8, rz=24, mid=2.8, gain=2.3, look=skin)
    # his chin and the folds under it
    c.ball(48, 72 - up * 0.4, 40, 15, BELLY, z=16, rz=14, mid=2.7, gain=1.8)
    p = c.done()
    for x in range(12, 88):
        for y in range(58, 84):
            q = p.get(x, y)
            if q[3] and q[2] > 120 and q[0] > 80 and (x - y // 3) % 6 == 0:
                p.set(x, y, mix(q, BELLY[0], 0.55))
    # the long line of his mouth, turned up at the end: it's a good dream by now, or a bad one
    for i in range(44):
        x = 6 + i
        y = int(61 - up * 0.4 - math.sin(i / 43 * 1.7) * 5)
        if p.get(x, y)[3]:
            p.set(x, y, WHALE[0])
            p.set(x, y - 1, mix(p.get(x, y - 1), WHALE[5], 0.35))
    # one closed eye, the size of a door
    ex, ey = 58, int(52 - up * 0.6)
    for i in range(-6, 7):
        y = ey + int(round(2.4 - (i / 6) ** 2 * 2.4))
        p.set(ex + i, y, INK)
        p.set(ex + i, y - 1, mix(p.get(ex + i, y - 1), WHALE[0], 0.5))
    for i in (-5, -2, 1, 4):
        p.set(ex + i, ey + 4 - abs(i) // 3, INK)
    for i in range(-7, 8):
        q = p.get(ex + i, ey - 4 + abs(i) // 3)
        p.set(ex + i, ey - 4 + abs(i) // 3, mix(q, WHALE[5], 0.45))
    # a thousand years of things that settled on him
    for (x, y, r) in ((92, 30, 3), (97, 33, 2), (104, 27, 2), (30, 40, 2), (34, 43, 1), (120, 38, 3), (126, 35, 2), (72, 27, 2)):
        yy = y - up
        p.ellipse(x, yy, r, max(1, r - 1), P.BONE[2])
        p.ellipse(x - 0.4, yy - 0.4, max(0.6, r - 1), max(0.5, r - 1.6), P.BONE[4])
        p.set(x, yy, P.BONE[0])
    for (x, n) in ((84, 7), (112, 5), (64, 4), (134, 4)):
        for i in range(n):
            hh = 2 + int(hash2(x + i, 3, 5) * 3)
            top = next(y for y in range(h) if p.get(x + i, y)[3])
            for k in range(hh):
                p.set(x + i, top - k, (P.TEAL if (x + i) % 3 else P.MOSS)[2 + (k > 1)])
    # the water he lies in: it climbs his side and takes the colour out of whatever is under it
    line = [int(75 + math.sin(x * 0.12 + frame * 1.57) * 1.6 + math.sin(x * 0.05) * 1.5) for x in range(w)]
    for x in range(w):
        for y in range(h):
            q = p.get(x, y)
            if not q[3]:
                continue
            under = y - line[x]
            if under >= 0:
                if under > 7:
                    p.p[x, y] = (0, 0, 0, 0)
                else:
                    a = int(150 - under * 19)
                    m = mix(q, rgba("3a3478"), 0.55)
                    p.p[x, y] = (m[0], m[1], m[2], max(0, a))
            elif under == -1:
                p.set(x, y, mix(q, rgba("c8c4f4"), 0.75))
            elif under == -2 and (x + frame) % 5:
                p.set(x, y, mix(q, rgba("8f8ad0"), 0.45))
    return p, 95, 76


def small_whale():
    """Lull from a long way off, for the card of his chapter."""
    c = Mini(190, 84, 0.56)
    skin = both(rough(0.3, 4, 4), rough(0.2, 1.8, 9))
    c.limb([(146, 62, 13), (162, 52, 8), (170, 40, 5.6), (172, 33, 4.8)], WHALE, z=-6, mid=2.5, look=skin)
    c.limb([(172, 33, 5), (162, 25, 5.6), (148, 22, 2.2)], WHALE, z=-3, mid=3.0, look=skin)
    c.limb([(172, 33, 5), (180, 26, 5), (188, 26, 2)], WHALE, z=-4, mid=2.4, look=skin)
    c.ball(84, 56, 78, 36, WHALE, z=0, rz=30, mid=2.7, gain=2.6, look=skin)
    c.ball(40, 58, 37, 26, WHALE, z=8, rz=24, mid=2.8, gain=2.3, look=skin)
    c.ball(48, 72, 40, 15, BELLY, z=16, rz=14, mid=2.7, gain=1.8)
    s, p = c.s, c.done()
    w, h = p.w, p.h
    for x in range(int(12 * s), int(88 * s)):
        for y in range(int(58 * s), h):
            q = p.get(x, y)
            if q[3] and q[2] > 120 and q[0] > 80 and (x - y // 3) % 4 == 0:
                p.set(x, y, mix(q, BELLY[0], 0.5))
    for i in range(25):
        x, y = 4 + i, int(34 - math.sin(i / 24 * 1.7) * 3)
        if p.get(x, y)[3]:
            p.set(x, y, WHALE[0])
    ex, ey = 33, 29
    for i in range(-3, 4):
        p.set(ex + i, ey + (1 if abs(i) < 3 else 0), INK)
        q = p.get(ex + i, ey - 2)
        p.set(ex + i, ey - 2, mix(q, WHALE[5], 0.4))
    for (x, y) in ((52, 17), (55, 19), (58, 15), (17, 23), (68, 21), (41, 15)):
        p.set(x, y, P.BONE[4])
        p.set(x + 1, y, P.BONE[2])
    line = [int(43 + math.sin(x * 0.22) * 0.9) for x in range(w)]
    for x in range(w):
        for y in range(h):
            q = p.get(x, y)
            under = y - line[x]
            if q[3] and under >= 0:
                m = mix(q, rgba("3a3478"), 0.55)
                p.p[x, y] = (0, 0, 0, 0) if under > 3 else (m[0], m[1], m[2], 150 - under * 36)
            elif q[3] and under == -1:
                p.set(x, y, mix(q, rgba("c8c4f4"), 0.75))
    # what he dreams
    for k, (zx, zy) in enumerate(((20, 13), (13, 6))):
        n = 2 + k
        p.hline(zx, zx + n, zy, rgba("e0ccf6"))
        p.line(zx + n, zy, zx, zy + n, rgba("e0ccf6"))
        p.hline(zx, zx + n, zy + n, rgba("e0ccf6"))
    return p, w // 2, 44


# --- the Long Table --------------------------------------------------------------------------------------

LINEN = ramp("8f8474", "b8ab95", "d8ccb4", "efe6d2", "fbf6ea")


def table(state, kind=0, frame=0):
    """state: waiting (plates and candles), laid (supper), dark (somebody has blown it all out), mess (somebody
    under it has stood up)."""
    p = Pix(58, 30)
    y0 = 10
    dark = state == "dark"
    for x in range(1, 57):
        fold = math.sin(x * 0.9 + kind) * 0.35 + (0.5 - x / 57.0) * 0.5
        for y in range(y0, y0 + 11):
            p.set(x, y, tone(LINEN, 3.5 + (0.5 if y == y0 else 0) - (y - y0) * 0.05 + (hash2(x, y, 7) - 0.5) * 0.2))
        for y in range(y0 + 11, y0 + 16 + (1 if math.sin(x * 0.55 + kind * 2) > 0.2 else 0)):
            p.set(x, y, tone(LINEN, 2.0 + fold - (0.7 if y == y0 + 11 else 0)))
        if x % 4 == 1:
            p.set(x, y0 + 13, P.RED[3])
            p.set(x + 1, y0 + 14, P.RED[2])
    for x in (4, 51):
        p.rect(x, y0 + 16, 3, 4, P.WOOD[1])
        p.vline(x, y0 + 16, y0 + 19, P.WOOD[3])
    # a runner of red down the middle
    for x in range(1, 57):
        p.set(x, y0 + 4, P.RED[2] if x % 3 else P.GOLD[3])
        p.set(x, y0 + 5, P.RED[3])
        p.set(x, y0 + 6, P.RED[1] if x % 3 else P.GOLD[2])

    def plate(cx, cy, food=None):
        p.ellipse(cx, cy + 0.6, 3.6, 2.1, LINEN[0])
        p.ellipse(cx, cy, 3.6, 2.0, P.WHITE)
        p.ellipse(cx, cy, 2.2, 1.1, rgba("dfe3ee"))
        if food:
            p.ellipse(cx, cy - 0.3, 2.4, 1.2, food[0])
            p.set(cx - 1, cy - 1, food[1])

    def candle(cx, foot, tall):
        p.hline(cx - 1, cx + 2, foot, P.GOLD[2])
        p.hline(cx - 1, cx + 1, foot - 1, P.GOLD[4])
        p.rect(cx, foot - 1 - tall, 2, tall, P.BONE[4])
        p.vline(cx + 1, foot - tall, foot - 2, P.BONE[3])
        if dark:
            p.set(cx, foot - 2 - tall, INK)
            for k in range(4):
                p.set(cx + (k // 2 % 2), foot - 4 - tall - k, P.SILK[1] if k < 2 else P.SILK[0])
        else:
            f = (frame + cx // 7) % 2
            p.set(cx + f, foot - 2 - tall, P.EMBER[4])
            p.set(cx, foot - 2 - tall, STAR[4])
            p.set(cx, foot - 3 - tall, STAR[5])
            p.set(cx + f, foot - 4 - tall, P.LANTERN[4])

    soup = ((rgba("c8873a"), rgba("f0c070")), (rgba("a3432c"), rgba("e88a5a")), (rgba("7f9440"), rgba("c4d47a")))
    if state == "mess":
        # it's on the floor. It's on the ceiling, and they haven't got a ceiling
        for (x, y, r, c) in ((12, 3, 4.4, 0), (33, 8, 5.2, 1), (47, 4, 3.6, 2), (24, 10, 3.2, 0)):
            p.ellipse(x + kind, y0 + y, r, r * 0.5, soup[(c + kind) % 3][0])
            p.ellipse(x + kind - 0.6, y0 + y - 0.4, r * 0.6, r * 0.25, soup[(c + kind) % 3][1])
            for k in range(3):
                p.set(int(x + kind + r + k * 1.6), int(y0 + y + k), soup[(c + kind) % 3][0])
        for (x, y) in ((20, 1), (40, 9), (6, 9)):       # a bowl on its rim, a plate face down
            p.ellipse(x, y0 + y, 3, 2.6, P.SILK[2])
            p.ellipse(x + 0.5, y0 + y, 1.8, 1.8, P.WHITE)
        for (x, y) in ((28, 3), (29, 4), (30, 3), (52, 8), (53, 8)):
            p.set(x - kind, y0 + y, P.EARTH[4])
        p.rect(38, y0 + 2, 8, 2, P.BONE[4])             # and a candle lying in the bread
        p.hline(38, 45, y0 + 3, P.BONE[2])
        p.set(46, y0 + 2, INK)
    elif state == "waiting" or dark:
        for x in (8, 22, 36, 50):
            plate(x, y0 + 2)
            plate(x, y0 + 9)
            p.vline(x + 5, y0 + 1, y0 + 3, P.SILK[2])
    else:
        for i, x in enumerate((8, 22, 36, 50)):
            plate(x, y0 + 2, soup[(i + kind) % 3])
            plate(x, y0 + 9, soup[(i + kind + 1) % 3])
            if (frame + i) % 2 == 0:
                p.set(x, y0 - 1, (255, 255, 255, 120))
                p.set(x + 1, y0 - 2, (255, 255, 255, 80))
    if state == "laid":
        if kind == 0:       # bread, and a jug
            p.ellipse(29, y0 + 4, 5.5, 2.6, P.EARTH[2])
            p.ellipse(28.5, y0 + 3.4, 5, 2, P.EARTH[4])
            for x in (26, 29, 32):
                p.set(x, y0 + 3, P.EARTH[5])
                p.set(x - 1, y0 + 4, P.EARTH[3])
            p.rect(42, y0 - 3, 4, 7, P.WATER[3])
            p.vline(42, y0 - 3, y0 + 3, P.WATER[5])
            p.hline(42, 45, y0 - 3, P.WATER[4])
            p.vline(46, y0 - 1, y0 + 1, P.WATER[2])
        elif kind == 1:     # a pie somebody has already started
            p.ellipse(29, y0 + 4.4, 6, 2.8, P.EARTH[1])
            p.ellipse(29, y0 + 3.6, 5.6, 2.3, P.EARTH[4])
            p.hline(25, 33, y0 + 3, P.EARTH[5])
            for x in (26, 29, 32):
                p.set(x, y0 + 4, P.EARTH[2])
            poly = ((30, 3), (31, 3), (32, 4), (33, 4), (32, 5))
            for (x, y) in poly:
                p.set(x, y0 + y - 1 + 1, P.RED[2])
        else:               # apples and a cheese
            for (x, y, c) in ((26, 2, P.RED), (29, 1, P.LEAF), (32, 2, P.RED), (28, 3, P.RED), (31, 3, P.LEAF)):
                p.ellipse(x, y0 + y, 1.6, 1.5, c[3])
                p.set(x - 1, y0 + y - 1, c[4])
            p.ellipse(29, y0 + 5, 5, 1.4, P.WOOD[2])
            p.rect(41, y0 + 1, 7, 4, P.GOLD[3])
            p.hline(41, 47, y0 + 1, P.GOLD[4])
            p.set(43, y0 + 3, P.GOLD[1])
            p.set(46, y0 + 3, P.GOLD[1])
    if state != "mess":
        candle(14, y0 + 6, 5)
        candle(43 if state != "laid" or kind == 1 else 36, y0 + 6, 6 if kind % 2 else 4)
    p.outline(INK)
    return p, 29, 28


# --- Storybook Vale: "the biggest book of all lies open on the ground" -------------------------------------

PAPER = ramp("8e8060", "b8a882", "dccfa6", "f2e8c8", "fffaea")


def great_book(page):
    """Lying open, wide enough to walk across. On the left page a wood, on the right a wolf; or the hole where he was;
    or, once somebody has written him an ending, a basket."""
    p = Pix(124, 62)
    for (y, half) in [(y, 58 + (y - 6) * 0.06) for y in range(6, 60)]:
        for x in range(int(62 - half), int(62 + half) + 1):
            p.set(x, y, tone(P.RED, 2.2 - (x - 62) / 80.0 - (1.2 if y > 56 else 0)))
    for y in range(3, 55):
        for x in range(7, 118):
            u = (x - 62) / 55.0
            curl = 3.5 * math.exp(-abs(u) * 9) - 1.6 * (1 - abs(u))
            yy = int(y + curl)
            k = 3.4 - abs(u) * 0.25 - 1.9 * math.exp(-abs(u) * 16) + (smooth_noise(x, y, 9, 3) - 0.5) * 0.35
            if y < 5:
                k += 0.6
            p.set(x, yy, tone(PAPER, k))
    for y in range(8, 58):          # the block of pages under it
        for i in range(3):
            p.set(118 + i, y, PAPER[2 - i] if y % 2 else PAPER[1])
            p.set(4 + i, y, PAPER[1 + i // 2] if y % 2 else PAPER[2])
    ink = rgba("2a2440")
    soft = rgba("6a6480")
    # once upon a time
    p.rect(13, 9, 7, 8, P.RED[3])
    p.rect(14, 10, 5, 6, P.GOLD[3])
    p.vline(16, 11, 14, P.RED[1])
    for (i, n) in enumerate((26, 30, 28)):
        for x in range(23, 23 + n):
            if hash2(x // 4, i, 8) > 0.16:
                p.set(x, 10 + i * 3, soft)
    # the wood
    for (x, y, h) in ((18, 46, 20), (28, 48, 24), (39, 45, 18), (48, 48, 22), (23, 50, 14), (34, 51, 15)):
        for k in range(h):
            half = (h - k) * 0.24
            for d in range(int(-half), int(half) + 1):
                if (k + d) % 3:
                    p.set(x + d, y - (h - 1 - k) - 1 + (h - 1) - (h - 1 - k) * 0, None)
        for k in range(h):
            half = k * 0.24
            for d in range(int(-half), int(half) + 1):
                if (k * 2 + d) % 3 or abs(d) >= int(half):
                    p.set(x + d, y - h + k, mix(ink, P.TEAL[1], 0.4))
        p.vline(x, y, y + 2, ink)
    for x in range(12, 56):
        p.set(x, 53 + int(math.sin(x * 0.3) * 1.2), soft)
    # and the other page
    if page == "puppy":
        for x in range(74, 107):        # a rug, and a basket, and what's asleep in the basket
            p.set(x, 50 + (x % 3 == 0), soft)
        for y in range(36, 50):
            half = 14 - (y - 36) * 0.18
            for x in range(int(90 - half), int(90 + half) + 1):
                k = 2.6 - (x - 90) * 0.05 - (0.9 if (x + (y // 3) * 2) % 5 == 0 or y % 3 == 2 else 0)
                p.set(x, y, tone(P.WOOD, k))
        p.ellipse(90, 36, 15, 4, P.WOOD[4])
        p.ellipse(90, 36, 13, 3, P.RED[2])
        w = Clay(34, 22)
        dark = ramp("14101f", "221c38", "342c54", "4a4074", "6a5e96")
        w.ball(19, 14, 11, 6, dark, z=0, look=fur(0.3, 0.9, 3))
        w.ball(9, 13, 6, 5, dark, z=5)
        w.ball(4, 15, 3, 2.2, dark, z=8)
        w.slab([(9, 9), (14, 6), (14, 13)], dark, z=9, mid=2.2)
        w.limb([(28, 14, 2), (31, 9, 1.4), (29, 5, 0.8)], dark, z=1)
        q = w.done()
        q.hline(6, 8, 12, P.SILK[2])
        q.set(1, 14, INK)
        p.paste(q, 72, 18)
        for i in range(20):             # the edge of the basket in front of him
            x = 76 + int(i * 1.45)
            p.set(x, 37 + int(2.4 * math.sin(i / 19 * math.pi)), P.WOOD[4])
            p.set(x, 38 + int(2.4 * math.sin(i / 19 * math.pi)), P.WOOD[2])
        for (x, y) in ((108, 20), (111, 16), (114, 11)):
            p.set(x, y, soft)
            p.set(x + 1, y, soft)
            p.set(x, y + 1, soft)
            p.set(x + 1, y + 1, soft)
    elif page == "empty":
        # he has gone out of it, and taken the ink with him
        for y in range(16, 50):
            for x in range(66, 114):
                d = math.hypot((x - 90) / 21.0, (y - 33) / 14.0) + (smooth_noise(x, y, 5, 6) - 0.5) * 0.7
                if d < 0.75:
                    p.set(x, y, mix(p.get(x, y), P.WHITE, 0.4))
                elif d < 0.92 and hash2(x, y, 4) > 0.45:
                    p.set(x, y, mix(p.get(x, y), ink, 0.55))
        for (x, y) in ((71, 47), (76, 51), (82, 48), (88, 52), (95, 50), (102, 53)):
            for (dx, dy) in ((0, 0), (1, 0), (0, 1), (-1, -2), (1, -2), (3, -1)):
                p.set(x + dx, y + dy, ink)
    else:
        w = Clay(48, 40)
        dark = ramp("14101f", "221c38", "342c54", "4a4074", "6a5e96")
        w.ball(26, 20, 13, 7, dark, z=0, turn=-0.12, look=fur(0.3, 1.0, 3))
        w.limb([(36, 16, 6), (42, 11, 4.5)], dark, z=2)
        w.ball(42, 9, 6, 4, dark, z=4, turn=0.3)
        w.limb([(14, 20, 4), (5, 13, 2.4), (1, 6, 1)], dark, z=-2, look=fur(0.8, 1, 5))
        for (x, y, fx, fy) in ((18, 25, 12, 36), (22, 25, 26, 37), (33, 24, 33, 36), (36, 22, 42, 34)):
            w.limb([(x, y, 2.8), ((x + fx) / 2 + 1, (y + fy) / 2, 1.9), (fx, fy, 1.5)], dark, z=1)
        w.slab([(39, 6), (40, 0), (43, 5)], dark, z=6, mid=3)
        q = w.done()
        q.set(43, 8, P.RED[4])
        q.set(44, 8, P.RED[4])
        p.paste(q, 66, 11)
    for (i, n) in enumerate((34, 22)):
        for x in range(74, 74 + n):
            if hash2(x // 4, i, 9) > 0.16:
                p.set(x, 8 + i * 3, soft)
    p.outline(INK)
    return p, 62, 58


# --- Owlwatch Wood: "Hunters sit about it, owls on the branches, foxes on the ground" -----------------------

FOX = ramp("4a1c12", "7c2f16", "b04c1e", "d8702c", "f09a4a", "ffc888")
CLOAK = (ramp("14261e", "1f3a2c", "2f543c", "467450", "6a9a6c"), ramp("2a1a2e", "3e2844", "57395e", "76527c", "9c78a0"))


def hunter(kind, frame):
    """A fox in a hunting cloak, sitting back on her heels with her spear against her shoulder, staring."""
    c = Clay(26, 34)
    cl = CLOAK[kind % 2]
    side = -1 if kind % 2 else 1
    bob = frame % 2
    cx = 13
    # the tail round her feet
    c.limb([(cx - side * 6, 27, 3), (cx - side * 9, 29, 3.4), (cx - side * 4, 31, 2.4)], FOX, z=6, look=fur(0.2, 0.8, 3))
    c.cloth([(14 + bob * 0.5, cx - 4, cx + 4), (22, cx - 7, cx + 7), (31, cx - 8, cx + 8)], cl, z=0, folds=4, deep=0.7)
    c.ball(cx, 11 + bob * 0.5, 6, 5.4, FOX, z=8, mid=3.0)
    c.ball(cx + side * 2.2, 13 + bob * 0.5, 3.2, 2.3, ramp("a08a78", "cbb9a4", "efe2d0", "fffaf2"), z=13)
    c.slab([(cx - 6, 8), (cx - 5, 1), (cx - 1, 6)], FOX, z=9, mid=3.2)
    c.slab([(cx + 6, 8), (cx + 5, 1), (cx + 1, 6)], FOX, z=9, mid=2.6)
    # the hood, back on her shoulders
    c.ball(cx, 16.5 + bob * 0.5, 6.4, 2.6, cl, z=9, mid=3.0)
    p = c.done()
    y = 10 + bob // 2
    p.set(cx - 2 + side, y, INK)
    p.set(cx + 2 + side, y, INK)
    p.set(cx - 2 + side, y - 1, STAR[4])
    p.set(cx + 2 + side, y - 1, STAR[4])
    p.set(cx + side * 4, y + 2, INK)
    for (x, yy) in ((cx - 5, 4), (cx + 5, 4)):
        p.set(x, yy, FOX[0])
    # the spear
    sx = cx + side * 9
    for yy in range(4, 32):
        p.set(sx, yy, P.WOOD[3] if yy % 5 else P.WOOD[1])
    for (dx, yy) in ((0, 0), (0, 1), (-1, 2), (0, 2), (1, 2), (-1, 3), (0, 3), (1, 3)):
        p.set(sx + dx, yy, SILVER[3] if dx < 0 else SILVER[4] if dx == 0 else SILVER[2])
    p.set(sx, 5, P.RED[3])
    p.set(sx + 1, 6, P.RED[2])
    p.outline(INK)
    return p, 13, 32


OWL = ramp("2e2a3a", "4a4458", "6c6478", "928a9c", "bcb4c2", "e4deea")


def perched(p, x, foot, tone_=0, awake=True, look=0):
    """A small owl on a branch; look -1, 0, 1 for where it is staring."""
    r = OWL if tone_ == 0 else ramp("3a2418", "5c3a24", "845636", "ac7a50", "d0a478", "ecd0a8")
    for y in range(10):
        half = 2.2 if y < 1 else 3.4 if y < 6 else 3.0 if y < 8 else 2.0
        for d in range(int(-half), int(half) + 1):
            k = 3.0 - d * 0.35 - y * 0.06 + (0.6 if y > 4 and abs(d) < 2 and (d + y) % 2 else 0)
            p.set(x + d, foot - 9 + y, tone(r, k))
    p.set(x - 3, foot - 10, r[2])
    p.set(x + 3, foot - 10, r[1])
    for d in (-1, 1):
        cx = x + d * 1 + (d > 0)
        if awake:
            p.set(x + d * 2, foot - 7, STAR[4])
            p.set(x + d * 2 + (look if look else 0), foot - 7, INK if look else STAR[4])
            p.set(x + d * 2, foot - 8, r[5])
        else:
            p.set(x + d * 2, foot - 7, r[0])
            p.set(x + d * 2 - d, foot - 7, r[0])
    p.set(x, foot - 6, P.GOLD[3])
    p.set(x - 1, foot, P.GOLD[2])
    p.set(x + 1, foot, P.GOLD[1])


def hunt_tree(frame):
    """The oldest tree in the wood, dead on its feet. The Lady's branch goes out to the left of it, low and wide."""
    c = Clay(112, 124)
    bark = ramp("16121e", "241d2c", "372d3e", "4e4252", "6c5e6c", "8f808a")
    grain = both(fur(1.55, 1.2, 7, 9, 2.2), rough(0.4, 3, 5))
    c.limb([(74, 118, 11), (73, 96, 8), (75, 70, 7.5), (78, 46, 6), (74, 26, 4.5), (78, 8, 2)], bark, z=0, look=grain)
    for (x, y) in ((60, 121), (88, 121), (68, 122), (82, 122)):
        c.limb([(74, 110, 6), ((74 + x) / 2, 116, 4), (x, y - 1, 2.2)], bark, z=3, look=grain)
    # hers
    c.limb([(74, 88, 6), (58, 91, 5), (38, 90, 4.4), (18, 93, 3.4), (5, 89, 1.4)], bark, z=6, look=fur(0.05, 1.1, 9, 9, 2))
    c.limb([(30, 90, 2.4), (24, 82, 1.8), (22, 74, 0.9)], bark, z=4)
    # and everybody else's
    c.limb([(77, 52, 4.6), (92, 42, 3.4), (106, 40, 1.6)], bark, z=3, look=grain)
    c.limb([(92, 42, 2.4), (98, 32, 1.4), (108, 26, 0.8)], bark, z=2)
    c.limb([(75, 40, 4.4), (58, 32, 3.2), (42, 34, 2.2), (32, 28, 1)], bark, z=3, look=grain)
    c.limb([(58, 32, 2.2), (52, 20, 1.4), (46, 12, 0.8)], bark, z=2)
    c.limb([(74, 24, 3), (64, 12, 1.8), (62, 4, 0.8)], bark, z=2)
    c.limb([(77, 14, 2), (88, 8, 1.2), (94, 2, 0.7)], bark, z=2)
    p = c.done()
    # a hollow with nobody in it, and moss where the wind doesn't come
    p.ellipse(75, 64, 3.4, 5, bark[0])
    p.ellipse(75.6, 64.6, 2.4, 4, INK)
    for y in range(20, 122):
        for x in range(56, 98):
            q = p.get(x, y)
            if q[3] and q != INK and smooth_noise(x, y, 6, 12) > 0.62 and x < 75 and hash2(x, y, 3) > 0.2:
                p.set(x, y, mix(q, P.MOSS[2 + (hash2(x, y, 5) > 0.6)], 0.6))
    for (x, y, kind, wake, look) in ((102, 38, 0, True, -1), (94, 39, 1, frame == 0, -1), (44, 31, 0, True, 1), (52, 29, 1, True, 1), (36, 29, 0, frame == 1, 1)):
        perched(p, x, y, kind, wake, look)
    # leaves that never got told
    for (x, y) in ((108, 27), (47, 12), (62, 5), (94, 3), (32, 28), (22, 74)):
        p.set(x, y + 1, P.EMBER[3])
        p.set(x + 1, y + 2, P.EMBER[2])
    return p, 74, 120


# --- the Midnight Market ----------------------------------------------------------------------------------

def _awning(p, x0, x1, y0, colours, tall=9):
    for x in range(x0, x1 + 1):
        band = (x - x0) // 5
        r = colours[band % 2]
        drop = tall + (1 if (x - x0) % 5 in (1, 2, 3) else 0)
        for y in range(y0, y0 + drop):
            k = 3.3 - (y - y0) * 0.16 - ((x - x0) % 5 == 0) * 0.8 - (1.0 if y == y0 + drop - 1 else 0)
            p.set(x, y, tone(r, k))
    p.hline(x0, x1, y0, P.GOLD[3])


def _counter(p, x0, x1, y0, y1, r=P.WOOD):
    H.boards(p, x0, x1, y0, y1, r, 4, 6)
    p.hline(x0 - 1, x1 + 1, y0, r[4])
    p.hline(x0 - 1, x1 + 1, y0 + 1, r[1])


def market_stall(kind, frame):
    """hours (wrapped in brown paper), masks, or slightly used yesterdays, each with whoever sells them."""
    p = Pix(48, 52)
    f = frame % 2
    cols = {"hours": (P.TEAL, P.BONE), "masks": (P.PINK, P.VIOLET), "yesterdays": (P.CRYSTAL, P.SILK)}[kind]
    for x in (4, 43):
        for y in range(12, 49):
            p.set(x, y, P.WOOD[3])
            p.set(x + 1, y, P.WOOD[1])
    p.rect(6, 14, 37, 20, INK)
    p.rect(6, 14, 37, 20, rgba("241c38"))
    # who is behind it
    if kind == "hours":             # a goblin, all ears
        g = ramp("28402a", "4a7040", "74a05a", "a0c878")
        p.ellipse(24, 26 + f * 0.6, 5, 4.4, g[2])
        for side in (-1, 1):
            for k in range(7):
                p.set(24 + side * (5 + k), 25 + k // 3 + f, g[2] if k < 5 else g[1])
                p.set(24 + side * (5 + k), 26 + k // 3 + f, g[1])
        p.set(22, 25 + f, STAR[4])
        p.set(26, 25 + f, STAR[4])
        p.hline(22, 26, 28 + f, INK)
        p.rect(19, 19 + f, 11, 3, P.RED[2])
        p.hline(17, 31, 22 + f, P.RED[1])
    elif kind == "masks":           # somebody with a mask on, naturally
        p.ellipse(24, 25 + f, 5, 5, P.VIOLET[1])
        p.ellipse(24, 26 + f, 3.8, 4, P.WHITE)
        p.set(22, 25 + f, INK)
        p.set(26, 25 + f, INK)
        p.set(23, 28 + f, P.RED[3])
        p.set(24, 29 + f, P.RED[3])
        p.set(25, 28 + f, P.RED[3])
    else:                           # a moth in a top hat
        m = ramp("4a4458", "7a7288", "a8a0b4", "d6d0de")
        for side in (-1, 1):
            p.ellipse(24 + side * 7, 28 - f, 5.5, 5, m[1])
            p.ellipse(24 + side * 7, 27.6 - f, 3.6, 3.2, m[2])
            p.set(24 + side * 7, 28 - f, P.GOLD[2])
        p.ellipse(24, 26, 4, 4.4, m[3])
        p.set(22, 25, INK)
        p.set(26, 25, INK)
        p.rect(21, 15, 7, 7, INK)
        p.rect(21, 15, 7, 6, rgba("3a3050"))
        p.hline(21, 27, 20, P.RED[3])
        p.hline(19, 29, 22, rgba("3a3050"))
        p.set(20, 23, m[2])
        p.set(28, 23, m[2])
    _awning(p, 2, 45, 4, cols)
    _counter(p, 5, 42, 34, 48)
    # what there is to buy
    if kind == "hours":
        for (x, w, h) in ((8, 6, 6), (16, 7, 8), (30, 6, 5), (37, 5, 7)):
            p.rect(x, 34 - h, w, h, P.EARTH[3])
            p.hline(x, x + w - 1, 34 - h, P.EARTH[4])
            p.vline(x + w // 2, 34 - h, 33, P.RED[3])
            p.hline(x, x + w - 1, 34 - h // 2 - 1, P.RED[3])
            p.vline(x + w - 1, 34 - h + 1, 33, P.EARTH[2])
        for (x, y) in ((13, 40), (24, 40), (35, 40)):       # and clock hands nailed to the front
            p.ellipse(x, y, 3, 3, P.BONE[4])
            p.set(x, y, INK)
            p.set(x, y - 1, INK)
            p.set(x + 1, y, INK)
    elif kind == "masks":
        for i, (x, c) in enumerate(((9, P.GOLD), (16, P.RED), (32, P.TEAL), (39, P.SILK))):
            p.ellipse(x, 31, 2.8, 3, c[3])
            p.set(x - 1, 30, INK)
            p.set(x + 1, 30, INK)
            p.set(x, 27 + i % 2, c[4 if len(c) > 4 else 3])
        for i, x in enumerate((10, 19, 28, 37)):
            c = (P.LEAF, P.VIOLET, P.EMBER, P.WATER)[i]
            p.ellipse(x, 41, 3.2, 3, c[3])
            p.ellipse(x - 0.4, 40.6, 2.4, 2, c[4])
            p.set(x - 1, 41, INK)
            p.set(x + 1, 41, INK)
    else:
        for i, (x, c) in enumerate(((9, P.LANTERN), (17, P.PINK), (31, P.CRYSTAL), (39, P.LANTERN))):
            # days, in jars: a bit of sky each
            p.rect(x - 2, 27, 6, 7, (200, 220, 240, 120))
            p.rect(x - 1, 29, 4, 4, c[3])
            p.hline(x - 1, x + 2, 29, c[4])
            p.hline(x - 2, x + 3, 26, P.WOOD[3])
            p.vline(x - 2, 27, 33, (240, 248, 255, 200))
        p.rect(14, 38, 20, 7, P.BONE[4])
        for i, w in enumerate((14, 9)):
            for x in range(17, 17 + w):
                if (x + i) % 4:
                    p.set(x, 40 + i * 3, P.EARTH[1])
    # a lantern of its own at the corner
    p.vline(43, 13, 15, P.GOLD[1])
    p.rect(41, 16, 5, 6, P.GOLD[1])
    p.rect(42, 17, 3, 4, P.LANTERN[4 + f])
    p.outline(INK)
    return p, 24, 49


def lantern_string(frame):
    """Paper lanterns on a rope between two poles, over everybody's heads."""
    p = Pix(116, 58)
    for x in (3, 111):
        for y in range(4, 56):
            p.set(x, y, P.WOOD[3])
            p.set(x + 1, y, P.WOOD[1])
        p.rect(x - 1, 2, 4, 3, P.GOLD[2])
    sag = [int(round(6 + 9 * (1 - ((x - 57.5) / 54.0) ** 2))) for x in range(4, 112)]
    for i, x in enumerate(range(4, 112)):
        p.set(x, sag[i], P.WOOD[1])
    kinds = (P.RED, P.LANTERN, P.TEAL, P.PINK, P.VIOLET, P.LANTERN, P.RED)
    for i in range(7):
        x = 13 + i * 15
        y = sag[x - 4] + 1
        c = kinds[i]
        sway = ((frame + i) % 4 == 1) - ((frame + i) % 4 == 3)
        p.set(x, y, P.GOLD[2])
        for k in range(9):
            half = (1.6, 2.8, 3.4, 3.6, 3.6, 3.4, 2.8, 1.8, 0.4)[k]
            for d in range(int(round(-half)), int(round(half)) + 1):
                glow = 1.2 - math.hypot(d, k - 4) * 0.22
                p.set(x + d + (sway if k > 4 else 0), y + 1 + k, mix(tone(c, 3.0 + (0.5 if k % 2 else 0)), STAR[4], max(0, min(0.75, glow * 0.7))))
        p.set(x + sway, y + 10, P.GOLD[3])
        p.set(x + sway, y + 11, P.RED[3])
    p.outline(INK)
    return p, 58, 55


# --- the Gulf: whatever anybody ever lost, still falling -------------------------------------------------

def drifting(kind, frame):
    """Lost things that never landed. They turn a little, and bob, and don't make a sound."""
    p = Pix(30, 34)
    dy = (0, 1, 2, 1)[frame]
    turn = (0, 0, 1, 1)[frame]
    if kind == 0:           # an umbrella, open
        for x in range(4, 26):
            h = int(round(7 * math.sqrt(max(0, 1 - ((x - 14.5) / 11.0) ** 2))))
            for y in range(12 - h, 13 + (1 if (x - 4) % 5 in (2, 3) else 0)):
                p.set(x, y + dy, tone(P.RED if (x - 4) // 5 % 2 else P.BONE, 3.3 - (x - 14) * 0.06 - (12 - y) * -0.02))
        p.vline(15, 3 + dy, 26 + dy, P.WOOD[2])
        p.hline(15, 18, 27 + dy, P.WOOD[3])
        p.set(18, 26 + dy, P.WOOD[3])
    elif kind == 1:         # one lantern, still trying
        p.ellipse(15, 8 + dy, 4, 4, None)
        for a in range(12):
            p.set(15 + int(round(math.cos(a / 11 * math.pi) * 4)), 9 + dy - int(round(math.sin(a / 11 * math.pi) * 4)), P.GOLD[1])
        p.rect(10, 10 + dy, 11, 2, P.GOLD[2])
        p.rect(11, 12 + dy, 9, 10, P.GOLD[1])
        p.rect(12, 13 + dy, 7, 8, P.LANTERN[2 + turn])
        p.rect(14, 15 + dy, 3, 5, P.LANTERN[4])
        p.vline(15, 16 + dy, 18 + dy, P.LANTERN[5])
        p.rect(10, 22 + dy, 11, 2, P.GOLD[2])
    elif kind == 2:         # a kitchen chair
        for x in (8, 18):
            p.rect(x, 4 + dy, 2, 24 - (x > 10) * 1, P.WOOD[3])
            p.vline(x + 1, 4 + dy, 26 + dy, P.WOOD[1])
        for y in (5, 9):
            p.rect(8, y + dy, 12, 2, P.WOOD[3])
        p.rect(7, 16 + dy, 14, 3, P.WOOD[4])
        p.hline(7, 20, 18 + dy, P.WOOD[1])
    elif kind == 3:         # half a pair of socks
        for y in range(6, 18):
            p.hline(12, 17, y + dy, (P.TEAL[3], P.BONE[4])[(y // 2) % 2])
        for x in range(12, 25):
            for y in range(18, 24):
                if (x - 21) ** 2 / 14 + (y - 20.5) ** 2 / 9 <= 1 or x < 20:
                    p.set(x, y + dy, P.TEAL[3] if x < 21 else P.RED[3])
    else:                   # a letter that never came
        p.rect(6, 9 + dy, 19, 13, P.BONE[4])
        for i in range(9):
            p.set(6 + i, 9 + i // 1 * 7 // 9 + dy, P.BONE[1])
            p.set(24 - i, 9 + i // 1 * 7 // 9 + dy, P.BONE[1])
        p.ellipse(15, 16 + dy, 2, 2, P.RED[3])
        p.hline(6, 24, 21 + dy, P.BONE[2])
    p.outline(INK)
    # further away than the stones you stand on
    for y in range(p.h):
        for x in range(p.w):
            q = p.get(x, y)
            if q[3]:
                m = mix(q, rgba("2a2450"), 0.28 if kind == 1 else 0.42)
                p.p[x, y] = (m[0], m[1], m[2], 235)
    return p, 15, 33


# --- the Night Mill: "Big ones, wooden and stone, with chimneys" -------------------------------------------

MILL_BRICK = ramp("2e1620", "4a2028", "682e30", "864240", "a65c52")
COLD_GLASS = ramp("141a2c", "1e2840", "2c3a58", "3e5074", "56698c")


def _smokestack(p, x, y0, y1, w=11, on=False):
    for y in range(y0, y1 + 1):
        t = (y - y0) / max(1, y1 - y0)
        half = w / 2.0 + t * 1.6
        cx = x + w / 2.0
        for xx in range(int(round(cx - half)), int(round(cx + half)) + 1):
            row = (y - y0) // 3
            d = (xx - cx) / half
            joint = (y - y0) % 3 == 2 or (xx + (row % 2) * 2) % 5 == 0
            p.set(xx, y, tone(MILL_BRICK, (1.3 if joint else 2.7 + (hash2((xx + (row % 2) * 2) // 5, row, 3) - 0.5)) - d * 0.9))
    for y in (y0, y0 + 1, y0 + 9):
        p.hline(x - 1, x + w + 1, y, P.STONE[3] if y == y0 else P.STONE[1])
    p.hline(x + 1, x + w - 1, y0 - 1, INK)
    if on:
        p.hline(x + 2, x + w - 2, y0 - 1, P.EMBER[3])


def mill_hall(on):
    """The front of the mill: stone below, timber above, two smokestacks, and a door with an opinion nailed to it."""
    p = Pix(134, 112)
    base = 108
    _smokestack(p, 22, 4, 52, 11, on)
    _smokestack(p, 98, 12, 52, 10, on)
    H.boards(p, 10, 123, 46, 74, P.WOOD, 6, 6)
    H.ashlar(p, 8, 125, 74, base, P.STONE, 4, 11, 6, 2.5)
    # a saw-tooth roof, the way mills have them
    for i in range(4):
        x0, x1 = 6 + i * 30, 36 + i * 30
        for x in range(x0, x1 + 1):
            t = (x - x0) / 30.0
            top = int(46 - 20 * t)
            for y in range(top, 48):
                if y < top + 7 or x1 - x < 3:
                    p.set(x, y, H.shingle(x, y, 6, 126, 26, 48, SLATE, i, 6, 4))
                else:
                    # glass on the steep side: dark until there's work on
                    g = GLOW if on else COLD_GLASS
                    p.set(x, y, tone(g, 2.4 - (y - top) * 0.05) if (x - x0) % 6 and (y - top) % 7 else TIMBER[1])
            p.set(x, top, tone(SLATE, 4.4))
    H.eave(p, 6, 127, 48, SLATE)
    for x in (10, 38, 66, 94, 121):
        for y in range(50, 74):
            p.set(x, y, TIMBER[3])
            p.set(x + 1, y, TIMBER[2])
            p.set(x + 2, y, TIMBER[0])
    p.hline(8, 125, 73, TIMBER[3])
    p.hline(8, 125, 74, TIMBER[0])
    for (x, w) in ((17, 15), (44, 9), (82, 9), (100, 15)):
        H.window(p, x, 55, w, 13, glow=GLOW, dark=not on)
    for x in (16, 101):
        H.window(p, x, 82, 15, 13, arched=True, glow=GLOW, dark=not on)
    # the big doors
    for y in range(76, base + 1):
        cut = max(0, 5 - (y - 76)) if y < 81 else 0
        for x in range(50 + cut, 84 - cut):
            leaf = x < 67
            k = 2.3 + (0.4 if leaf else -0.2) - (1.1 if (x - 50) % 5 == 4 else 0) - (0.9 if x in (66, 67) else 0)
            p.set(x, y, tone(P.WOOD, k))
        p.set(49 + cut, y, P.STONE[4])
        p.set(48 + cut, y, P.STONE[2])
        p.set(84 - cut, y, P.STONE[3])
        p.set(85 - cut, y, P.STONE[1])
    for y in (84, 101):
        for x in range(51, 83):
            if x not in (66, 67):
                p.set(x, y, P.STONE[1])
                p.set(x, y + 1, P.STONE[0])
    p.rect(64, 93, 2, 3, P.GOLD[3])
    p.rect(68, 93, 2, 3, P.GOLD[2])
    # the big wheel over it, a morning sun cast in iron
    for a in range(48):
        for r, c in ((9, P.STONE[3]), (8, P.STONE[1])):
            p.set(67 + int(round(math.cos(a / 48 * math.tau) * r)), 62 + int(round(math.sin(a / 48 * math.tau) * r)), P.GOLD[3] if on and r == 9 else c)
    p.ellipse(67, 62, 6, 6, P.GOLD[3] if on else P.STONE[2])
    p.ellipse(66.4, 61.4, 4.4, 4.4, P.GOLD[4] if on else P.STONE[3])
    for (x, y) in ((65, 61), (69, 61), (65, 64), (66, 65), (67, 65), (68, 65), (69, 64)):
        p.set(x, y, P.GOLD[0] if on else P.STONE[0])
    if not on:
        # ON STRIKE, in very large letters; and underneath, smaller, in a different hand
        for y in range(85, 101):
            for x in range(47, 88):
                edge = y in (85, 100) or x in (47, 87)
                p.set(x, y, P.BONE[2] if edge else P.BONE[4])
        text(p, "ON STRIKE", 67, 88, P.RED[2])
        for x in range(56, 79):
            if x % 5 and x % 7:
                p.set(x, 97, P.STONE[1])
        p.set(49, 87, P.STONE[0])
        p.set(85, 87, P.STONE[0])
    H.plinth(p, 6, 48, base, 4)
    H.plinth(p, 86, 127, base, 4)
    p.outline(INK)
    return p, 67, base + 1


LETTERS = {
    "O": ("###", "#.#", "#.#", "#.#", "###"), "N": ("#..#", "##.#", "#.##", "#..#", "#..#"), "S": ("###", "#..", "###", "..#", "###"),
    "T": ("###", ".#.", ".#.", ".#.", ".#."), "R": ("##.", "#.#", "##.", "#.#", "#.#"), "I": ("#", "#", "#", "#", "#"),
    "K": ("#.#", "#.#", "##.", "#.#", "#.#"), "E": ("###", "#..", "##.", "#..", "###"), " ": ("..", "..", "..", "..", ".."),
    "?": ("##.", "..#", ".#.", "...", ".#."), "W": ("#.#", "#.#", "###", "###", "#.#"), "H": ("#.#", "#.#", "###", "#.#", "#.#"),
    "A": (".#.", "#.#", "###", "#.#", "#.#"), "F": ("###", "#..", "##.", "#..", "#.."),
}


def text(p, words, cx, y, c):
    w = sum(len(LETTERS[q][0]) + 1 for q in words) - 1
    x = cx - w // 2
    for q in words:
        for r, row in enumerate(LETTERS[q]):
            for i, on in enumerate(row):
                if on == "#":
                    p.set(x + i, y + r, c)
        x += len(LETTERS[q][0]) + 1


def dawn_shed():
    """Taller than the mill. Its doors are folded back, and what stands inside needs all of it."""
    p = Pix(150, 134)
    base = 130
    cx = 75
    for y in range(6, 60):
        half = (y - 4) * 1.32
        for x in range(int(cx - min(half, 70)), int(cx + min(half, 70)) + 1):
            p.set(x, y, H.shingle(x, y, 4, 146, 6, 60, SLATE, 8, 7, 4) if y - 4 < 4 or min(half, 70) - abs(x - cx) < 9 else tone(P.WOOD, 2.2 - (x - cx) / 140.0 - (1.2 if (x - 4) % 6 == 0 else 0) + (hash2((x - 4) // 6, 2, 4) - 0.5) * 0.7))
    H.boards(p, 8, 142, 58, base, P.WOOD, 11, 6)
    # the dark inside, with the last light on the floor of it
    for y in range(44, base + 1):
        cut = 0 if y > 62 else int((62 - y) * 1.5)
        for x in range(27 + cut, 124 - cut):
            deep = (y - 44) / 86.0
            p.set(x, y, tone(ramp("0e0a18", "161022", "221a30", "32263e", "46344e"), 0.3 + deep * 1.9 - abs(x - cx) / 90.0 + (hash2(x // 9, y // 5, 3) - 0.5) * 0.3))
    for y in range(44, base + 1):
        cut = 0 if y > 62 else int((62 - y) * 1.5)
        for (x, c) in ((25 + cut, TIMBER[3]), (26 + cut, TIMBER[1]), (124 - cut, TIMBER[2]), (125 - cut, TIMBER[0])):
            p.set(x, y, c)
    p.hline(52, 98, 43, TIMBER[4])
    p.hline(52, 98, 44, TIMBER[1])
    # doors folded back on both sides
    for side in (-1, 1):
        x0 = 9 if side < 0 else 126
        for x in range(x0, x0 + 16):
            for y in range(66, base + 1):
                edge = x in (x0, x0 + 15) or y in (66, base) or (y - 66) % 21 == 0 or abs((x - x0) * 1.35 - ((y - 66) % 21)) < 1.2
                p.set(x, y, P.WOOD[4 if side < 0 else 3] if edge else tone(P.WOOD, 1.7 - (0.6 if (x - x0) % 4 == 3 else 0)))
    # chains, a hook, and a lamp nobody has lit
    for (x, n) in ((44, 26), (104, 34)):
        for k in range(n):
            if k % 3 != 2:
                p.set(x + k % 2, 50 + k, P.STONE[2])
    p.rect(102, 85, 5, 2, P.STONE[3])
    p.set(107, 87, P.STONE[3])
    p.ellipse(cx, 24, 8, 8, P.WOOD[1])
    p.ellipse(cx, 24, 6.4, 6.4, tone(COLD_GLASS, 2))
    p.vline(cx, 17, 31, P.WOOD[2])
    p.hline(cx - 7, cx + 7, 24, P.WOOD[2])
    p.outline(INK)
    return p, 75, base + 1


def cold_oven():
    """Nobody has baked a morning in it for a thousand years: ash in the mouth, and a spider with plans."""
    import nightprops
    p, ox, oy = nightprops.dawn_oven(0)
    q = Pix(p.w, p.h)
    for y in range(p.h):
        for x in range(p.w):
            c = p.get(x, y)
            if not c[3]:
                continue
            l = (c[0] * 3 + c[1] * 6 + c[2]) // 10
            q.p[x, y] = mix((int(l * 0.9), int(l * 0.84), int(l * 1.0), 255), c, 0.3)
    q.ellipse(17, 23, 6, 4, rgba("17121f"))
    q.ellipse(17, 26, 5, 1.4, P.STILL[1])
    q.ellipse(16, 25.6, 3, 0.8, P.STILL[2])
    q.set(16, 1, (0, 0, 0, 0))
    for (x, y) in ((12, 19), (13, 20), (14, 21), (12, 21), (14, 19)):
        q.set(x, y, P.SILK[1])
    return q, ox, oy


def still_wheel():
    import gates
    return gates.great_cog(0)


def mill_belt(on, frame):
    """A long belt between two iron legs, with loaves of nothing on it, until there's something."""
    p = Pix(80, 24)
    for x in (8, 38, 68):
        p.rect(x, 12, 3, 10, P.STONE[1])
        p.vline(x, 12, 21, P.STONE[3])
        p.hline(x - 2, x + 4, 21, P.STONE[2])
    p.rect(3, 6, 74, 7, SLATE[1])
    p.hline(3, 76, 6, SLATE[4])
    shift = frame * 2 if on else 0
    for x in range(3, 77):
        if (x + shift) % 8 == 0:
            p.set(x, 7, SLATE[3])
            p.set(x, 8, SLATE[3])
    for x in (4, 76):
        p.ellipse(x, 9.5, 3.4, 3.4, P.STONE[3])
        p.ellipse(x, 9.5, 1.4, 1.4, P.STONE[0])
    if on:
        for i in range(4):
            x = 6 + (i * 18 + shift * 1) % 66
            p.ellipse(x + 3, 4, 3.6, 2.6, P.EARTH[3])
            p.ellipse(x + 2.4, 3.4, 2.6, 1.6, P.GOLD[3])
    p.outline(INK)
    return p, 40, 21


# --- the Fretting Fields: "A clock tower with a cracked face, stopped at three." ----------------------------

def clock_tower(on, frame=0):
    p = Pix(52, 128)
    base = 124
    cx = 25
    lean = lambda y: int(round(math.sin((base - y) / 118.0 * 1.5) * 2.4))
    for y in range(32, base + 1):
        half = 14 + (y - 32) * 0.045
        for x in range(int(cx - half), int(cx + half) + 1):
            row = (base - y) // 6
            xx = x + (row % 2) * 5 + 40
            d = (x - cx) / half
            k = 2.3 - d * 1.0 + (hash2(xx // 10, row, 6) - 0.5) * 0.7 - (1.0 if (base - y) % 6 == 5 or xx % 10 == 0 else 0)
            p.set(x + lean(y), y, tone(NIGHT_STONE, k + 0.5))
    for y in range(33, base + 1):
        for x in range(p.w):
            q = p.get(x, y)
            if q[3]:
                much = max(0.0, (x - lean(y) - cx - 8) * 0.045)
                for ledge in (35, 68):
                    if 0 <= y - ledge < 4:
                        much += 0.36 - (y - ledge) * 0.09
                if much > 0:
                    p.set(x, y, mix(q, INK, min(0.5, much)))
    # a crack from the clock to the door that nobody has had the nerve to mention
    x = cx + 3
    for y in range(58, 108):
        x += (hash2(y, 3, 2) > 0.62) - (hash2(y, 5, 2) > 0.66)
        p.set(x + lean(y), y, INK)
        if y % 9 == 0:
            p.set(x + 1 + lean(y), y, INK)
            p.set(x + 2 + lean(y), y + 1, INK)
    # the roof, a red that has gone grey
    red = ramp("2c1a26", "48283a", "663a4a", "84505c", "a26c72") if not on else ramp("47142a", "6a2434", "8f3844", "b45a5a", "d48478")
    for y in range(4, 33):
        half = (y - 3) * 0.62
        for x in range(int(cx - half), int(cx + half) + 1):
            p.set(x + lean(y), y, tone(red, H.spire(x - cx, half, 33 - y, 4) - 0.2))
    p.vline(cx + lean(3), 0, 4, P.STONE[3])
    p.hline(cx - 2 + lean(3), cx + 2 + lean(3), 2, P.STONE[3])
    for y in (33, 34, 66, 67):
        for x in range(cx - 17, cx + 18):
            p.set(x + lean(y), y, NIGHT_STONE[4 if y % 2 else 1])
    # the face
    fx, fy = cx + lean(50), 50
    dial = ramp("6e6a58", "a29c80", "d2cba4", "f2ecc8", "fffbe2") if on else ramp("3a3a48", "565666", "787888", "9a9aa6", "b8b8c0")
    p.ellipse(fx, fy, 13.4, 13.4, P.GOLD[1] if on else NIGHT_STONE[1])
    p.ellipse(fx, fy, 12.2, 12.2, P.GOLD[3] if on else NIGHT_STONE[3])
    for y in range(fy - 11, fy + 12):
        for x in range(fx - 11, fx + 12):
            d = math.hypot(x - fx, y - fy)
            if d <= 10.6:
                p.set(x, y, tone(dial, 3.7 - (x - fx + y - fy) * 0.05 - (0.8 if d > 9.6 else 0)))
    for h in range(12):
        a = h / 12 * math.tau
        r0 = 8.6
        p.set(int(round(fx + math.sin(a) * r0)), int(round(fy - math.cos(a) * r0)), INK)
        if h % 3 == 0:
            p.set(int(round(fx + math.sin(a) * 7.6)), int(round(fy - math.cos(a) * 7.6)), INK)
    # three o'clock; or whatever it is by now
    hour, minute = (0.27, 0.12 + frame * 0.02) if on else (0.25, 0.0)
    for (t, r) in ((hour, 5.4), (minute, 8)):
        for k in range(int(r * 2)):
            q = k / 2.0
            p.set(int(round(fx + math.sin(t * math.tau) * q)), int(round(fy - math.cos(t * math.tau) * q)), INK)
    p.set(fx, fy, P.RED[3])
    if not on:
        for (x, y) in ((-7, -6), (-6, -5), (-5, -5), (-4, -4), (-3, -3), (-3, -2), (-2, -1), (-5, -3), (-6, -2), (-4, -6), (2, 2), (3, 3), (3, 4), (4, 5), (5, 5), (6, 7)):
            p.set(fx + x, fy + y, INK)
    H.window(p, cx - 4 + lean(80), 76, 8, 11, arched=True, dark=not on)
    H.door(p, cx + lean(118), base, 11, 17)
    H.plinth(p, cx - 19, cx + 19, base, 4, NIGHT_STONE)
    if on:          # the bell is allowed to ring again
        p.ellipse(cx + lean(36) + (frame - 0.5), 71, 0.1, 0.1, P.GOLD[3])
    p.outline(INK)
    return p, cx, base + 1


def worry_sign(kind):
    """Somebody has been round and put signs up. Nobody ever saw who."""
    p = Pix(24, 26)
    p.rect(10, 12, 3, 12, GREY_WOOD[1])
    p.vline(10, 12, 23, GREY_WOOD[3])
    words = ("WHAT IF?", "WAIT")[0:2]
    rows = (("W", "H", "A", "T"), ("I", "F", "?")) if kind == 0 else (("W", "A", "I", "T"),)
    tall = 8 if kind else 15
    y0 = 3 if kind else 1
    for y in range(y0, y0 + tall):
        for x in range(1, 23):
            edge = y in (y0, y0 + tall - 1) or x in (1, 22)
            p.set(x, y + (x // 9 if kind else (22 - x) // 12), GREY_WOOD[1] if edge else tone(GREY_WOOD, 3.4 - (0.7 if (y - y0) % 4 == 3 else 0)))
    for i, r in enumerate(rows):
        text(p, "".join(r), 12, y0 + 2 + i * 6 + 1 * (kind > 0), INK)
    p.outline(INK)
    return p, 12, 24


def fret_crop(kind):
    """Something was sown here, and it worried about the frost, and the birds, and the frost."""
    p = Pix(48, 18)
    r = ramp("26222c", "3a3642", "524e5a", "6e6a76", "8c8894")
    for i in range(12):
        x = 2 + i * 4
        h = 7 + int(hash2(i, kind, 3) * 6)
        lean = (hash2(i, kind, 9) - 0.5) * 3
        for k in range(h):
            xx = x + int(round(lean * (k / h) ** 1.5))
            p.set(xx, 15 - k, r[2 + (k > h * 0.6)])
        tx = x + int(round(lean))
        for (dx, dy) in ((-1, 0), (0, -1), (1, 0), (0, 0), (-1, 2), (1, 3)):
            p.set(tx + dx, 15 - h + dy, r[3 if dy <= 0 else 2])
        p.set(x - 1, 14, r[1])
        p.set(x + 1, 15, r[1])
    p.outline(INK)
    return p, 24, 16


# --- Rimeglass Mere ---------------------------------------------------------------------------------------

ICE_BLUE = ramp("2c4a72", "4a74a0", "78a6cc", "aed2ea", "e2f4fc", "ffffff")


def frost_fern(kind):
    """What the cold draws when nobody is looking: ferns, standing up out of the ground, all made of rime."""
    p = Pix(20, 20)
    stems = (((10, 0.0, 15),), ((8, -0.28, 12), (12, 0.3, 11)), ((6, -0.45, 9), (10, 0.02, 14), (14, 0.45, 9)))[kind]
    for (x0, lean, h) in stems:
        for k in range(h):
            x = x0 + lean * k
            y = 18 - k
            p.set(int(round(x)), y, ICE_BLUE[4])
            if k > 1 and k % 2 == 0:
                long = max(0, int(round((h - k) * 0.42)))
                for side in (-1, 1):
                    for q in range(1, long + 1):
                        p.set(int(round(x + side * q)), y - q // 2, ICE_BLUE[3 if q < long else 5])
        p.set(int(round(x0 + lean * h)), 18 - h, ICE_BLUE[5])
    out = Pix(20, 20)
    for y in range(20):
        for x in range(20):
            c = p.get(x, y)
            if c[3]:
                out.p[x, y] = c
            elif any(p.get(x + dx, y + dy)[3] for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                out.p[x, y] = (34, 54, 92, 150)
    return out, 10, 18


def ice_swan():
    """Hoar carved it out of one block, on a very long night. It's looking at the lake."""
    c = Clay(46, 48)
    c.slab([(6, 38), (40, 38), (43, 46), (3, 46)], ICE_BLUE, mid=2.4, across=1.0, bevel=0.7)
    c.ball(24, 30, 15, 9, ICE_BLUE, z=2, mid=3.2, gain=2.6, shine=1.2)
    c.ball(30, 25, 11, 6, ICE_BLUE, z=8, turn=-0.4, mid=3.4, shine=1.0, look=fur(-0.5, 0.8, 4, 5, 2))
    c.limb([(12, 27, 3.6), (7, 19, 2.8), (9, 10, 2.4), (14, 6, 2.6)], ICE_BLUE, z=6, mid=3.4, shine=1.2)
    c.slab([(16, 5), (23, 8), (16, 9)], ICE_BLUE, z=8, mid=2.6)
    p = c.done(outline=rgba("20345c"))
    p.set(15, 5, rgba("20345c"))
    for (x, y) in ((10, 12), (20, 26), (33, 22), (14, 41)):
        p.set(x, y, P.WHITE)
        p.set(x + 1, y, P.WHITE)
        p.set(x, y + 1, P.WHITE)
    return p, 23, 46


def sled():
    p = Pix(40, 24)
    p.rect(4, 11, 30, 3, P.WOOD[3])
    p.hline(4, 33, 11, P.WOOD[4])
    p.hline(4, 33, 13, P.WOOD[1])
    for x in (9, 28):
        p.rect(x, 14, 2, 5, P.WOOD[2])
    p.hline(3, 35, 19, P.RED[3])
    p.hline(3, 35, 20, P.RED[1])
    for i, (x, y) in enumerate(((36, 18), (37, 16), (37, 14), (36, 12))):
        p.set(x, y, P.RED[3])
        p.set(x, y + 1, P.RED[1])
    # a blanket, and a sack of paints
    p.rect(7, 6, 12, 5, P.WATER[2])
    p.hline(7, 18, 6, P.WATER[4])
    p.hline(7, 18, 8, P.BONE[4])
    p.ellipse(25, 8, 5, 4, P.BONE[2])
    p.ellipse(24.4, 7.4, 3.8, 3, P.BONE[3])
    for (x, c) in ((22, P.ICE[4]), (25, P.WATER[4]), (28, P.VIOLET[4])):
        p.vline(x, 1, 4, P.WOOD[3])
        p.set(x, 0, c)
        p.set(x, 1, c)
    p.outline(INK)
    return p, 20, 21


def ice_hole(frame):
    """A round hole, a stool, and a line in it. Something down there is biting, and it glitters."""
    p = Pix(36, 28)
    p.ellipse(16, 19, 11, 5.4, ICE_BLUE[4])
    p.ellipse(16, 19.4, 9, 4, rgba("16264a"))
    p.ellipse(16, 20, 7, 2.6, rgba("223a6a"))
    p.set(13 + frame % 2 * 3, 20, STAR[4])
    p.set(18 - frame % 2, 21, STAR[2])
    for k in range(17):
        p.set(32 - k, 19 - int(k * 0.95), P.WOOD[3])
    for y in range(4, 19):
        p.set(15, y, (220, 235, 250, 190))
    p.ellipse(15, 18 + frame % 2, 1.4, 1.2, P.RED[3])
    p.outline(INK)
    return p, 17, 25


def star_ice(kind, frame):
    """A star, frozen in: the ice over it is cracked in rays, and it hasn't stopped shining."""
    p = Pix(26, 18)
    big = (4.4, 3.4, 2.6)[kind]
    glow = (0, 1, 2, 1)[frame] * 0.12
    for y in range(18):
        for x in range(26):
            d = math.hypot((x - 13) / 2.0, (y - 9) / 1.35)
            a = max(0, 1 - d / (big * 1.45))
            if a > 0:
                p.p[x, y] = (170, 214, 255, int(150 * a * (0.8 + glow)))
    for k in range(10):
        a = k / 10 * math.tau - math.pi / 2
        r = big if k % 2 == 0 else big * 0.45
        n = 10
        for q in range(n):
            t = q / n
            p.set(int(round(13 + math.cos(a) * r * t * 1.35)), int(round(9 + math.sin(a) * r * t * 0.95)), (232, 244, 255, 255) if t < 0.55 else (176, 214, 250, 235))
    p.set(13, 9, P.WHITE)
    p.set(12, 9, P.WHITE)
    for (dx, dy, n) in ((9, -5, 3), (-9, 4, 3), (8, 5, 2)):
        for q in range(n):
            p.set(13 + int(dx * (0.75 + q * 0.13)), 9 + int(dy * (0.75 + q * 0.13)), (214, 234, 250, 120))
    return p, 13, 9


# --- the Choir Cliffs: "All along the ledges, in neat rows, sit birds. Hundreds of them." --------------------

BIRDS = {
    "robin": ramp("3c2a22", "5e4232", "806048", "a88868", "d6b890"), "wren": ramp("38241a", "5a3a26", "7e5636", "a67a4e", "ceA878"),
    "thrush": ramp("3a3030", "584a46", "7a6a60", "a09084", "cabeae"), "tit": ramp("1c3250", "2c4e7a", "4676a4", "72a4cc", "aad0ea"),
    "finch": ramp("4a3a14", "7a5e1c", "b08c2a", "dcb846", "f6e288"), "black": ramp("14121c", "221e2e", "343044", "4a4660", "68647e"),
}
CHEST = {"robin": P.EMBER[3], "wren": rgba("d8bc92"), "thrush": rgba("e8dcc4"), "tit": P.GOLD[3], "finch": rgba("fff0b0"), "black": rgba("4a4660")}


def songbird(p, x, foot, kind, awake, beat=0):
    """Eleven pixels of bird. Asleep it's a ball with its head under its wing; awake it is mostly beak."""
    r = BIRDS[kind]
    if not awake:
        for y in range(7):
            half = (2.0, 3.2, 3.8, 4.0, 4.0, 3.6, 2.4)[y]
            for d in range(int(round(-half)), int(round(half)) + 1):
                p.set(x + d, foot - 6 + y, tone(r, 3.2 - (d + 2) * 0.22 - y * 0.12))
        for d in range(-1, 3):
            p.set(x + d, foot - 3, r[0])
        p.set(x + 3, foot - 2, r[0])
        p.set(x - 1, foot - 5, r[4])
        return
    up = 1 if beat else 0
    for y in range(8):
        half = (1.8, 2.4, 2.4, 2.8, 3.2, 3.2, 2.8, 1.8)[y]
        for d in range(int(round(-half)), int(round(half)) + 1):
            c = tone(r, 3.2 - (d + 1) * 0.25)
            if y > 3 and abs(d) < 2.4:
                c = mix(CHEST[kind], r[1], 0.1 if d < 1 else 0.3)
            p.set(x + d, foot - 8 + y - (up if y < 4 else 0), c)
    p.set(x - 1, foot - 7 - up, INK)
    p.set(x + 1, foot - 7 - up, INK)
    p.set(x, foot - 6 - up, P.GOLD[3])
    if beat:
        p.set(x, foot - 5 - up, P.RED[3])
        p.set(x, foot - 4 - up, P.GOLD[2])
    p.set(x - 1, foot, P.GOLD[1])
    p.set(x + 1, foot, P.GOLD[1])


ROWS = (("robin", "wren", "thrush", "tit", "robin"), ("finch", "tit", "black", "wren", "finch"), ("thrush", "black", "robin", "finch", "thrush"), ("wren", "tit", "finch", "robin", "black"))


def choir_row(kind, awake, frame=0):
    """Five of them on a perch made of a branch and two stones."""
    p = Pix(58, 24)
    for (x, w) in ((5, 5), (50, 5)):
        p.ellipse(x + 1, 20, w * 0.8, 2.6, P.STONE[2])
        p.ellipse(x + 0.4, 19.4, w * 0.6, 1.8, P.STONE[4])
    for x in range(3, 56):
        y = 17 + int(round(math.sin(x * 0.13 + kind) * 0.8))
        p.set(x, y, P.WOOD[4])
        p.set(x, y + 1, P.WOOD[2])
        p.set(x, y + 2, P.WOOD[1])
    for i, name in enumerate(ROWS[kind]):
        x = 10 + i * 9 + (i % 2)
        songbird(p, x, 16 + int(round(math.sin(x * 0.13 + kind) * 0.8)), name, awake, (frame + i) % 2)
    p.outline(INK)
    return p, 29, 21


# --- Daybreak: "This one is tall as a tower, black and silver, and its lock is made of stars." ---------------

def dawn_gate(opened, frame=0):
    w, h = 124, 142
    c = Clay(w, h)
    cx = 61.5
    for side in (-1, 1):
        x = cx + side * 46
        # a tower on each side: fluted black stone with silver bands
        c.slab([(x - 12, 138), (x + 12, 138), (x + 10, 128), (x - 10, 128)], NIGHT_STONE, z=6, mid=2.8, across=1.2, bevel=0.6)
        c.slab([(x - 9, 128), (x + 9, 128), (x + 8, 38), (x - 8, 38)], NIGHT_STONE, z=4, mid=2.6, across=1.6, bevel=0.4)
        for d in (-5, 0, 5):
            c.limb([(x + d, 126, 1.6), (x + d * 0.9, 40, 1.4)], NIGHT_STONE, z=5, mid=2.8)
        for y in (126, 96, 66, 40):
            c.slab([(x - 10, y), (x + 10, y), (x + 10, y - 3), (x - 10, y - 3)], SILVER, z=9, mid=2.8, across=1.4, bevel=0.6)
        c.limb([(x, 38, 9), (x, 30, 6.5), (x, 18, 2.4), (x, 7, 0.7)], NIGHT_STONE, z=6, mid=2.8)
        c.ball(x, 6, 2.6, 2.6, SILVER, z=9, mid=3.2, shine=1)
    # the arch between them, and a moon lying on her back on top of it
    arch = [(cx + math.cos(t) * 41, 62 - math.sin(t) * 34, 4.6) for t in [math.pi * k / 14 for k in range(15)]]
    c.limb(arch, NIGHT_STONE, z=7, mid=2.7)
    c.limb([(x, y, 1.3) for (x, y, _) in arch], SILVER, z=12, mid=3.0)
    p = c.done()
    for y in range(4, 26):
        for x in range(46, 78):
            if math.hypot(x - 61.5, y - 13) <= 10 and math.hypot(x - 61.5, y - 7.5) > 9.2:
                p.set(x, y, tone(SILVER, 3.6 - (x - 61.5) * 0.09))
    inside = lambda x, y: 24 <= x <= 99 and (y >= 62 or math.hypot((x - 61.5) / 37.5, (y - 62) / 30.0) < 1) and y <= 136
    if opened:
        # morning, standing in the door
        for y in range(28, 138):
            for x in range(20, 104):
                if inside(x, y) and not p.get(x, y)[3]:
                    t = (y - 30) / 106.0
                    ray = math.sin((x - 61.5) * 0.16 * (1.2 - t) + frame * 1.57) * 0.10
                    sky = ((0.0, rgba("7a8ad0")), (0.3, rgba("f0a0b0")), (0.6, rgba("ffc878")), (0.85, rgba("fff0b8")), (1.01, rgba("fffbe8")))
                    q = max(0, min(1, t + ray * 0.5))
                    for (a, ca), (b, cb) in zip(sky, sky[1:]):
                        if q <= b:
                            p.set(x, y, mix(ca, cb, round((q - a) / (b - a) * 5) / 5))
                            break
        for side in (-1, 1):            # the leaves, folded back against the towers
            for y in range(48, 137):
                for k in range(9):
                    x = int(61.5 + side * (36 - k))
                    if inside(x, y):
                        p.set(x, y, tone(NIGHT_STONE, 1.4 + (0.9 if k % 3 == 0 else 0)) if k < 8 else SILVER[2 if side > 0 else 3])
    else:
        for y in range(28, 138):
            for x in range(20, 104):
                if inside(x, y) and not p.get(x, y)[3]:
                    leaf = x < 62
                    k = 1.2 + (0.5 if leaf else 0) - abs(x - (42 if leaf else 81)) * 0.03
                    if (x - 24) % 9 == 0:
                        k += 0.9
                    if x in (61, 62):
                        k = 0
                    p.set(x, y, tone(ramp("0e0c1a", "17142a", "231f3e", "322c56", "484072"), k))
        for y in (62, 63, 134, 135):
            for x in range(24, 100):
                if inside(x, y) and x not in (61, 62):
                    p.set(x, y, SILVER[2 if y % 2 == 0 else 0])
        # the sky she keeps shut in it: every star is on, and every one is joined to the next
        spots = ((32, 74), (40, 82), (36, 96), (46, 104), (42, 118), (52, 126), (34, 126), (50, 72), (52, 88),
                 (92, 72), (84, 80), (90, 94), (78, 100), (84, 114), (74, 124), (94, 122), (74, 74), (72, 88), (46, 48), (78, 46), (61, 40))
        lines = ((0, 1), (1, 2), (2, 3), (3, 4), (4, 5), (4, 6), (1, 7), (7, 8), (9, 10), (10, 11), (11, 12), (12, 13), (13, 14), (13, 15), (10, 16), (16, 17), (18, 20), (20, 19))
        for (a, b) in lines:
            (x0, y0), (x1, y1) = spots[a], spots[b]
            n = max(abs(x1 - x0), abs(y1 - y0))
            for k in range(1, n):
                if k % 2:
                    x, y = x0 + (x1 - x0) * k / n, y0 + (y1 - y0) * k / n
                    p.set(int(round(x)), int(round(y)), rgba("6a6aa8"))
        for i, (x, y) in enumerate(spots):
            bright = (i + frame) % 4 == 0
            p.set(x, y, P.WHITE)
            for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                p.set(x + dx, y + dy, STAR[2] if bright else rgba("8a8ac8"))
        # and the lock
        for y in range(86, 113):
            for x in range(48, 76):
                d = math.hypot(x - 61.5, y - 99)
                if d < 11.5:
                    p.set(x, y, tone(SILVER, 3.4 - (x - 61.5 + y - 99) * 0.09) if d > 8.6 else tone(ramp("0e0c1a", "17142a", "2a2650", "443e7a"), 1.4 - d * 0.1))
        for k in range(8):
            a = k / 8 * math.tau + (frame * 0.1)
            x, y = 61.5 + math.cos(a) * 6.2, 99 + math.sin(a) * 6.2
            p.set(int(round(x)), int(round(y)), STAR[4] if (k + frame) % 2 else STAR[5])
        for (dx, dy) in ((0, 0), (0, -1), (0, 1), (-1, 0), (1, 0), (0, 2), (0, -2), (0, 3)):
            p.set(61 + dx, 99 + dy, STAR[4])
            p.set(62 + dx, 99 + dy, STAR[4])
    p.outline(INK)
    return p, 62, 138


def small_gate():
    """The same gate a long way off, for the card of the last chapter."""
    p = Pix(64, 78)
    for side in (0, 1):
        x0 = 3 if side == 0 else 51
        for y in range(18, 75):
            for x in range(x0, x0 + 10):
                p.set(x, y, tone(NIGHT_STONE, 3.4 - (x - x0) * 0.22 - (0.6 if (x - x0) % 3 == 2 else 0)))
        for y in (22, 38, 54, 70):
            p.hline(x0 - 1, x0 + 10, y, SILVER[3])
            p.hline(x0 - 1, x0 + 10, y + 1, SILVER[1])
        for y in range(4, 18):
            half = (y - 3) * 0.36
            for x in range(int(x0 + 4.5 - half), int(x0 + 4.5 + half) + 1):
                p.set(x, y, tone(NIGHT_STONE, 3.2 - (x - x0 - 4) * 0.3))
        p.ellipse(x0 + 4.5, 4, 1.5, 1.5, SILVER[4])
    for y in range(14, 75):
        for x in range(13, 51):
            d = math.hypot((x - 31.5) / 19.0, (y - 32) / 17.0) if y < 32 else 0
            if d < 0.86:
                p.set(x, y, tone(ramp("0e0c1a", "17142a", "231f3e", "322c56"), 1.6 - (0.9 if x in (31, 32) else 0) + (0.6 if (x - 13) % 6 == 0 else 0)))
            elif d < 1.02:
                p.set(x, y, SILVER[3 if x < 32 else 2])
            elif d < 1.2:
                p.set(x, y, tone(NIGHT_STONE, 2.8))
    for y in range(3, 14):
        for x in range(24, 41):
            if math.hypot(x - 32, y - 8) <= 5.4 and math.hypot(x - 32, y - 4.8) > 4.8:
                p.set(x, y, SILVER[4 if x < 34 else 3])
    for (x, y) in ((18, 38), (22, 44), (19, 52), (24, 60), (45, 37), (41, 45), (46, 54), (40, 62), (25, 26), (38, 24), (32, 20), (20, 68), (45, 69)):
        p.set(x, y, P.WHITE)
        p.set(x + 1, y, rgba("8a8ac8"))
        p.set(x, y + 1, rgba("8a8ac8"))
    p.ellipse(31.5, 50, 5.4, 5.4, SILVER[3])
    p.ellipse(31.5, 50, 3.8, 3.8, rgba("17142a"))
    p.set(31, 49, STAR[4])
    p.set(32, 50, STAR[4])
    p.set(31, 51, STAR[4])
    p.outline(INK)
    return p, 32, 74


# --- small grey things in the air ---------------------------------------------------------------------------

MOTH = ramp("3c3a52", "605e7e", "8a88a8", "b6b4cc", "dcdaea")
MOTHS = ((".12.....21.", "1233...3321", "12343.34321", ".123444321.", "..1244421..", ".122.4.221.", ".11..3..11.", ".....3....."),
         ("...........", "..1.....1..", ".123...321.", ".1234.4321.", "..13444 31.".replace(" ", ""), "...1.4.1...", ".....3.....", "....."))


def night_moth(f):
    p = Pix(13, 10)
    for y, row in enumerate(MOTHS[f]):
        for x, q in enumerate(row):
            if q != ".":
                p.set(1 + x, 1 + y, MOTH[int(q)])
    p.outline(INK)
    return p


def rushing_owl(f):
    """Going past too fast to be anybody in particular: a round head, and wings as long as the rest of it."""
    c = Mini(44, 40, 0.8)
    r = ramp("221f30", "3a374c", "57546c", "7c7a92", "a4a2b8", "ccc9da")
    face = ramp("57546c", "8c899e", "bab6c8", "e0dcea")
    cx, cy = 20.0, 20.0 + (1 if f == 0 else -2)
    for (o, z, dim) in ((3.0, -6, 0.9), (0.0, 7, 0.0)):
        sx, sy = cx + 1.0 + o, cy - 1.8
        for k in range(6):
            a = -2.5 + k * 0.25 if f == 0 else 2.72 - k * 0.24
            long = 15.0 - abs(k - 2.4) * 1.2
            c.limb([(sx, sy, 2.2), (sx + math.cos(a) * long * 0.55, sy + math.sin(a) * long * 0.55, 1.8), (sx + math.cos(a) * long, sy + math.sin(a) * long, 0.8)], r, z=z + k * 0.25, mid=3.4 - k * 0.24 - dim, part=20 + k + int(o) * 4)
    c.limb([(cx - 9.5, cy + 1.4, 1.3), (cx - 5, cy + 0.6, 2.8), (cx + 1, cy + 0.2, 4.2), (cx + 5, cy - 0.4, 4.0)], r, z=1, mid=2.9, part=1)
    c.ball(cx + 9.0, cy - 1.4, 4.6, 4.4, r, z=4, mid=3.2, part=2)
    c.ball(cx + 11.0, cy - 0.8, 2.9, 3.4, face, z=8, rz=1, mid=1.8, part=3)
    c.limb([(cx + 7.0, cy - 5.0, 0.9), (cx + 5.6, cy - 7.8, 0.6)], r, z=5, mid=2.6, part=4)
    p = c.done(line=0.42)
    x, y = c.px(cx + 11.4), c.px(cy - 1.6)
    p.set(x, y, STAR[4])
    p.set(x + 1, y, INK)
    p.set(x, y + 1, STAR[3])
    p.set(x + 2, y + 1, P.GOLD[3])
    p.set(x + 2, y + 2, P.GOLD[2])
    return p


def rushing_fox(f):
    """All of it is legs and tail: stretched out over the grass, and gathered under itself."""
    c = Mini(46, 29, 0.86)
    r = ramp("221c2c", "3c3344", "5c5060", "847484", "ac9cac", "d6c8d2")
    pale = ramp("847484", "ac9cac", "d6c8d2", "f4ecf0")
    low = 2.4
    up = low if f == 0 else low - 1.6
    x0 = 3.0
    legs = (((23, 12), (29, 14.4), (35, 14.6)), ((21.5, 12), (27, 16), (32.4, 17.6)), ((13, 12), (8, 15), (2.4, 15.6)), ((14.4, 12.4), (10, 16.6), (5, 18.6))) if f == 0 else \
           (((23, 12), (22, 16.4), (17.6, 18.4)), ((21.6, 12), (24.4, 16.6), (20.8, 19.4)), ((13, 12), (16.4, 16.6), (21, 17.4)), ((14, 12.4), (13.2, 17), (17.4, 19.2)))
    for k, (a, b, e) in enumerate(legs):
        c.limb([(a[0] + x0, a[1] + up, 1.7), (b[0] + x0, b[1] + (up + low) * 0.5, 1.1), (e[0] + x0, e[1] + low, 0.75)], r, z=-3 if k % 2 == 0 else 5, mid=1.6 if k % 2 == 0 else 2.6, part=10 + k)
    # the tail streams out behind
    c.limb([(11 + x0, 9.4 + up, 1.6), (6 + x0, 8.4 + low + (up - low) * 0.4, 2.7), (1.4 + x0, 8.6 + low - (up - low) * 0.3, 2.0)], r, z=1, mid=2.8, part=2)
    c.limb([(1.8 + x0, 8.6 + low - (up - low) * 0.3, 1.9), (-2.0 + x0, 9.2 + low - (up - low) * 0.5, 0.8)], pale, z=1.4, mid=2.4, part=3)
    c.limb([(12 + x0, 10.4 + up, 3.0), (17 + x0, 9.8 + up, 3.3), (23 + x0, 9.4 + up, 3.4)], r, z=2, mid=2.9, look=fur(0.1, 0.5, 4, 5.0, 1.5), part=1)
    c.limb([(23 + x0, 9 + up, 2.8), (27 + x0, 6.6 + up, 2.4)], r, z=2.4, mid=3.0, part=1)
    for (o, z) in ((1.6, 2), (0.0, 7)):
        c.slab([(26.4 + o + x0, 4.8 + up), (25.6 + o + x0, 0.6 + up), (28.8 + o + x0, 3.8 + up)], r, z=z, mid=2.4 + z * 0.12, part=20 + int(o))
    c.ball(28.6 + x0, 6.6 + up, 3.1, 2.7, r, z=5, mid=3.1, part=4)
    c.limb([(30.4 + x0, 7.4 + up, 1.6), (34.6 + x0, 8.6 + up, 0.8)], pale, z=5.4, mid=1.8, part=5)
    p = c.done(line=0.42)
    x, y = c.px(30.0 + x0), c.px(6.4 + up)
    p.set(x, y, STAR[4])
    p.set(x - 1, y - 1, r[0])
    p.set(x, y - 1, r[0])
    p.set(c.px(35.2 + x0), c.px(8.4 + up), INK)
    return p


def made():
    out = {"long_table_dark": table("dark"), "long_table_mess": table("mess", 0), "long_table_mess~1": table("mess", 1), "long_table_mess~2": table("mess", 2),
           "great_book": great_book("wolf"), "great_book_empty": great_book("empty"), "great_book_pup": great_book("puppy"),
           "mill_hall": mill_hall(False), "mill_hall_on": mill_hall(True), "dawn_shed": dawn_shed(), "dawn_oven_cold": cold_oven(), "mill_wheel_still": still_wheel(), "mill_belt": mill_belt(False, 0),
           "clock_tower": clock_tower(False), "worry_sign_a": worry_sign(0), "worry_sign_b": worry_sign(1), "fret_crop": fret_crop(0), "fret_crop~1": fret_crop(1),
           "frost_fern": frost_fern(0), "frost_fern~1": frost_fern(1), "frost_fern~2": frost_fern(2), "ice_swan": ice_swan(), "sled": sled(),
           "dawn_gate": dawn_gate(False)}
    for k in range(4):
        out["choir_row_%s" % "abcd"[k]] = choir_row(k, False)
    return out


def animated():
    out = {"lull_whale": whale, "long_table": lambda f: table("waiting", 0, f), "hunt_tree": hunt_tree,
           "hunter_a": lambda f: hunter(0, f), "hunter_b": lambda f: hunter(1, f), "lantern_string": lantern_string,
           "stall_hours": lambda f: market_stall("hours", f), "stall_masks": lambda f: market_stall("masks", f),
           "stall_yesterdays": lambda f: market_stall("yesterdays", f), "mill_belt_on": lambda f: mill_belt(True, f),
           "clock_tower_on": lambda f: clock_tower(True, f), "ice_hole": ice_hole, "dawn_gate_open": lambda f: dawn_gate(True, f)}
    for k in range(3):
        out["long_table_laid_%s" % "abc"[k]] = lambda f, k=k: table("laid", k, f)
        out["star_ice_%s" % "abc"[k]] = lambda f, k=k: star_ice(k, f)
    for k in range(5):
        out["drift_%s" % "abcde"[k]] = lambda f, k=k: drifting(k, f)
    for k in range(4):
        out["choir_awake_%s" % "abcd"[k]] = lambda f, k=k: choir_row(k, True, f)
    return out


def finishing(sprites):
    """What can only be painted once the great foes are: a hungry Gulp, and the Dawnmaker standing in its shed."""
    import keepers
    from px import trim
    for pose in (0, 1, 2, 3, "wind", "act"):
        pic, ox, oy = keepers.BOSSES["gulp"](pose, False)
        sprites["boss.gulp.hungry%s" % pose] = trim(pic.img, ox, oy)
    for f in range(4):
        sprites["p.dawnmaker_on.%d" % f] = sprites["boss.dawnmaker.idle%d" % f]
    sprites["p.dawnmaker_on"] = sprites["boss.dawnmaker.idle0"]
    img, ox, oy = sprites["boss.dawnmaker.idle0"]
    out = img.copy()
    q = out.load()
    for y in range(out.size[1]):
        for x in range(out.size[0]):
            r, g, b, a = q[x, y]
            if a:
                l = (r * 3 + g * 6 + b) / 10
                cold = mix((int(l * 0.62), int(l * 0.66), int(l * 0.86), a), (r, g, b, a), 0.22)
                q[x, y] = (cold[0], cold[1], cold[2], a)
    sprites["p.dawnmaker_cold"] = (out, ox, oy)
    for (name, paint) in (("nightmoth", night_moth), ("huntowl", rushing_owl), ("huntfox", rushing_fox)):
        for f in (0, 1):
            pic = paint(f)
            for (d, one) in (("r", pic), ("l", pic.flipped())):
                sprites["fx.%s.%s%d" % (name, d, f)] = (one.img, one.w // 2, one.h // 2)
