"""The big moments of the road, painted (192x108): how it all began, and one for every chapter that
has something worth standing still for. Houses, people and great foes are the ones from the game.
"""
import math

import numpy as np

from px import Pix, rgba, mix, darker, lighter, hash2, smooth_noise
import palette as P
from houses import ramp, tone
from painter import Easel, rolling, crowns, pines, lit, put, halo, flame, soft, across
import memories as M

VW, VH = M.VW, M.VH
INK = P.INK
GOLDEN = "ffd890"
DUSK = rgba("22163a")


def person(S, who, facing="d", frame=0):
    return S["npc.%s.%s%d" % (who, facing, frame)][0]


def black(img, colour=None):
    """Only the shape of something, against the light."""
    c = colour or rgba("120c20")
    out = img.copy()
    q = out.load()
    for y in range(out.size[1]):
        for x in range(out.size[0]):
            if q[x, y][3] > 90:
                q[x, y] = c[:3] + (255,)
    return out


def ashen(p, where):
    """Takes the colour out of a finished picture, by a share for every pixel."""
    for y in range(p.h):
        for x in range(p.w):
            k = where(x, y)
            if k > 0:
                r, g, b, a = p.p[x, y]
                m = r * 0.3 + g * 0.55 + b * 0.15
                m = 26 + m * 0.72
                k = min(1, k)
                p.p[x, y] = (int(r + (m - r) * k), int(g + (m * 0.98 - g) * k), int(b + (m * 1.08 - b) * k), a)


def wing(p, x, y, size, up, colour):
    """A bird a long way off."""
    for k in range(1, size + 1):
        d = int(round(k * (0.5 if up else -0.3)))
        p.set(x - k, y - d, colour)
        p.set(x + k, y - d, colour)
    p.set(x, y, colour)


def streak(p, pts, colours, wide=1.0):
    """A line of light through a few points, brightest at its end."""
    n = 90
    for i in range(n + 1):
        t = i / n
        k = t * (len(pts) - 1)
        j = min(len(pts) - 2, int(k))
        u = k - j
        a = pts[max(0, j - 1)]
        b, c = pts[j], pts[j + 1]
        d = pts[min(len(pts) - 1, j + 2)]
        q = []
        for m in (0, 1):
            q.append(0.5 * (2 * b[m] + (c[m] - a[m]) * u + (2 * a[m] - 5 * b[m] + 4 * c[m] - d[m]) * u * u + (3 * b[m] - a[m] - 3 * c[m] + d[m]) * u ** 3))
        x, y = int(q[0]), int(q[1])
        old = p.get(x, y)
        p.set(x, y, mix(old, colours[min(len(colours) - 1, int(t * len(colours)))], 0.35 + 0.65 * t))
        if wide > 1 and t > 0.4:
            for (dx, dy) in ((0, 1), (1, 0)):
                p.set(x + dx, y + dy, mix(p.get(x + dx, y + dy), colours[0], 0.5 * t))
        if i % 9 == 0:
            p.set(x + int((hash2(i, 1, 3) - 0.5) * 7), y + int((hash2(i, 2, 3) - 0.5) * 7), colours[-1])


# --- long ago ---------------------------------------------------------------------------------------------

def long_ago_1(S):
    """Isles like steps up into the night, and a light on every one of them."""
    e = Easel(VW, VH)
    e.sky(["0a0820", "161440", "2c2464", "4c3a80", "8a5a88"], VH, 0.05, 4)
    e.band("8878d0", 0.75, -0.55, 0.34, 6, 0.4)
    e.stars(180, 130, 21)
    e.glow(150, 104, 120, 34, "f0a070", 0.5, 1.5)
    grass = [ramp("1c3a40", "2c564c", "4a7c58", "7aa868"), ramp("3a3040", "5c4a4a", "846a54", "b0906a")]
    rock = ramp("181230", "2a2048", "443264", "62487e")
    spots = [(34, 92, 62, 0), (92, 84, 40, 0), (138, 92, 52, 1), (178, 74, 34, 0), (62, 58, 30, 1), (116, 56, 36, 0), (156, 48, 24, 1), (88, 34, 22, 0), (36, 34, 18, 0), (130, 24, 16, 1), (62, 16, 11, 0), (168, 18, 12, 0), (100, 10, 8, 0)]
    tops = [M.isle(e, x, y, w, grass[g], rock, x + 3, "4c3a80", 0.06 + max(0, 34 - w) * 0.016, 0.62, under="c07a80") for (x, y, w, g) in spots]
    p = e.done()
    for (a, b) in ((0, 1), (1, 2), (2, 3), (0, 4), (4, 5), (5, 3), (5, 6), (4, 7), (8, 7), (7, 9), (6, 9), (8, 10), (9, 11), (10, 12), (12, 9)):
        (ax, ay, _, _), (bx, by, _, _) = spots[a], spots[b]
        n = int(math.hypot(bx - ax, by - ay) / 2.5)
        for i in range(1, n):
            t = i / n
            x, y = int(ax + (bx - ax) * t), int(ay - 5 + (by - ay) * t + math.sin(t * math.pi) * 6)
            p.set(x, y, mix(p.get(x, y), P.LANTERN[4], 0.85 if i % 3 == 0 else 0.25))
    for (x, y, w, g), top in zip(spots, tops):
        n = max(1, w // 13)
        for i in range(n):
            px = int(x + (i - (n - 1) / 2) * w / (n + 0.5))
            py = int(top(px))
            if w > 28 and i % 2 == (0 if n > 2 else 1):
                M.hut(p, px + 3, py + 1, 6 + w // 14)
            tall = 3 + w // 9
            p.vline(px, py - tall, py, M.POLE[2])
            flame(p, px, py - tall - 2, 6 + w * 0.2, 0.8)
    return p


def _ridge(S, dead):
    """The hill with the great lantern on it, once with everybody on the way home and once without a sound."""
    e = Easel(VW, VH)
    e.sky(["161238", "30225a", "643c70", "b0626c", "f0a470", "ffd898"], 84, 0.13, 6)
    e.stars(60, 44, 9)
    e.glow(40, 82, 120, 40, "ffe0a8", 0.6, 1.5)
    for (x, y, w) in ((164, 30, 26), (30, 24, 18), (104, 18, 12)):
        M.isle(e, x, y, w, ramp("3a3a50", "54585c", "7c7a64"), ramp("34203e", "54304e", "7c4a58"), x, "b86a70", 0.36, 0.5, under="f0a878")
    far = crowns(rolling(VW, 78, (4, 170, 0.8), (1.4, 50, 1)), 4, 2, 5, 0.8)
    e.land(far, ramp("442a54", "643a62", "945468", "c87c70"), 3, 1.7, rim=1.0, mist="e08e70", thick=0.6, deep=16)
    hill = [94 - 15 * math.exp(-((x - 136) / 46.0) ** 2) + 2 * math.sin(x * 0.05) for x in range(VW)]
    e.land(hill, ramp("1a1430", "2c2442", "443a50", "6c5a58", "a08460"), 7, 2.0, rim=1.3, grain=0.7, size=4, deep=26)
    p = e.done()
    great = S["p.lantern_cold" if dead else "p.great_lantern"][0]
    if not dead:
        halo(p, 136, 24, 70, 56, P.LANTERN[3], 0.5, 1.6)
    put(p, lit(great, rgba("241a3c"), 0.36 if dead else 0.12, rgba("ffcf90"), -1, 0.5, keep=205), 136, hill[136] + 3)
    if not dead:
        halo(p, 136, 27, 22, 19, P.LANTERN[5], 0.7)
    # a line of lamplighters, one behind the other along the ridge
    for i, (who, x) in enumerate((("townsfolk_a", 26), ("rook", 47), ("townsfolk_a", 68), ("ashlo", 89), ("townsfolk_a", 110))):
        base = hill[x] + 3
        img = person(S, who, "r", i % 2)
        put(p, lit(img, rgba("20163a"), 0.58, rgba("ffcf90"), -1, 0.7), x, base)
        # the pole over the shoulder, and the light on the end of it
        for k in range(17):
            p.set(int(x - 4 + k * 0.72), int(base - 11 - k * 0.8), M.POLE[2])
        lx, ly = int(x + 9), int(base - 25)
        p.vline(lx, ly, ly + 2, M.POLE[1])
        if dead:
            p.rect(lx - 1, ly + 3, 3, 3, M.POLE[2])
        else:
            p.rect(lx - 1, ly + 3, 3, 3, P.LANTERN[4])
            p.set(lx, ly + 4, P.LANTERN[5])
            halo(p, lx + 0.5, ly + 4.5, 13, 11, P.LANTERN[3], 0.65)
    # birds, on their way or stopped in the middle of it
    for (x, y, s, up) in ((60, 34, 4, True), (72, 28, 3, False), (50, 26, 3, True), (84, 38, 3, True), (44, 40, 3, False)):
        wing(p, x, y, s, up, rgba("2a1a3a"))
    for x in range(0, VW, 3):
        M.tuft(p, x + int(hash2(x, 1, 4) * 3), VH - int(hash2(x, 2, 4) * 5), 2 + int(hash2(x, 3, 4) * 4), (rgba("140e26"), rgba("2c2240")))
    return p


def long_ago_2(S):
    """Somebody has to do the round."""
    return _ridge(S, False)


def long_ago_3(S):
    """And then nobody did. The grey comes over the hill from the right, and whatever it touches stops."""
    p = _ridge(S, True)

    def much(x, y):
        edge = 62 + 13 * math.sin(y * 0.09) + 8 * math.sin(y * 0.23 + 1)
        k = (x - edge) / 20.0
        return math.floor(max(0, min(1, k)) * 8 + ((x * 2 + y * 3) % 4) / 4.0) / 8.0
    ashen(p, much)
    # long flat rags of it, hanging in the air
    for i in range(24):
        x0, y0 = int(66 + hash2(i, 1, 7) * 120), int(20 + hash2(i, 2, 7) * 74)
        n = 6 + int(hash2(i, 3, 7) * 22)
        for x in range(x0, min(VW, x0 + n)):
            t = (x - x0) / n
            if (x + y0) % 2 or 0.2 < t < 0.8:
                p.set(x, y0, mix(p.get(x, y0), rgba("d6d4de"), 0.42 * math.sin(t * math.pi)))
    return p


def long_ago_4(S):
    """The very bottom of the sky, and the only light left in it."""
    e = Easel(VW, VH)
    e.sky(["04030a", "08070f", "100d1e", "1c1732", "2c2348"], VH, 0.03, 5)
    e.stars(26, 60, 5, 0.6)
    grey = ramp("16141f", "24212f", "343142", "464356")
    for (x, y, w) in ((26, 26, 34), (74, 14, 20), (120, 30, 40), (168, 18, 28), (52, 48, 24), (156, 54, 30), (96, 50, 16)):
        M.isle(e, x, y, w, grey, ramp("0c0a14", "15121f", "201c2e", "2e293e"), x, "120f20", 0.25, 0.6)
    e.glow(96, 92, 90, 34, "8a5a50", 0.5, 1.5)
    top = M.isle(e, 96, 88, 112, ramp("1c4436", "2c603c", "458648", "74b256"), ramp("1a1432", "302450", "4c3a6a", "6a5288"), 11, "2c2348", 0.0, 0.42)
    p = e.done()
    # posts that nobody has lit for a long time
    for (x, y) in ((20, 24), (120, 28), (166, 16), (156, 52), (50, 46), (72, 13)):
        p.vline(x, y - 6, y, rgba("2e2a3a"))
        p.rect(x - 1, y - 9, 3, 3, rgba("3c384a"))
    house = S["p.hearth_house"][0]
    put(p, lit(house, rgba("1a1438"), 0.42, keep=205), 82, top(82) + 5)
    put(p, lit(S["p.tree_oak"][0], rgba("141030"), 0.55), 52, top(52) + 4)
    put(p, lit(S["p.lamp"][0], rgba("1a1438"), 0.2, rgba("ffdc98"), 0, 0.3, keep=190), 122, top(122) + 5)
    halo(p, 122, top(122) - 26, 40, 34, P.LANTERN[3], 0.75, 1.7)
    halo(p, 122, top(122) - 26, 12, 11, P.LANTERN[5], 0.8)
    halo(p, 106, top(106) + 3, 40, 9, P.LANTERN[3], 0.45, 1.4)
    put(p, lit(person(S, "odile", "r"), rgba("1a1438"), 0.12, rgba("ffdc98"), 1, 0.55), 111, top(111) + 6)
    # by the door: a small lantern, and a pair of boots that are nobody's but yours
    x, y = 94, int(top(94) + 5)
    for dx in (0, 4):
        p.vline(x + dx, y - 3, y, P.WOOD[2])
        p.hline(x + dx, x + dx + 1, y, P.WOOD[3])
        p.set(x + dx, y - 3, P.WOOD[4])
    p.rect(x + 7, y - 3, 2, 3, P.LANTERN[4])
    p.hline(x + 7, x + 8, y - 4, INK)
    return p


# --- up into the sky: one for every lantern ---------------------------------------------------------------------

def town_1(S):
    """Over the roofs: the great lantern of Lanternvale, going like it was never out."""
    e = Easel(VW, VH)
    e.sky(["1a1444", "3a2866", "7a4478", "c86c70", "f4a86c"], 82, 0.12, 9)
    e.stars(60, 44, 3)
    e.glow(96, 40, 120, 74, "ffd890", 0.85, 1.5)
    e.rays(96, 38, "fff0c0", 0.5, 7, 130, 13)
    far = crowns(rolling(VW, 74, (4, 150, 1.8), (1.5, 44, 0)), 8, 2, 6, 0.9)
    e.land(far, ramp("3a2450", "583460", "8a4c62", "c8786a"), 5, 1.6, rim=1.0, mist="e89a70", thick=0.5, deep=20)
    e.land(rolling(VW, 88, (1, 90, 0)), ramp("1c1634", "2e2648", "4a3e58", "74605e", "b08c66"), 3, 1.8, rim=1.0, grain=0.5, size=4, deep=22)
    p = e.done()
    halo(p, 96, 36, 58, 48, P.LANTERN[4], 0.55, 1.5)
    put(p, S["p.great_lantern"][0], 96, 94)
    halo(p, 96, 39, 20, 18, P.LANTERN[5], 0.85)
    for (name, x, y, side) in (("p.house_town", 28, 96, 1), ("p.house_shop", 168, 97, -1), ("p.house_smith", 128, 91, -1), ("p.house_cottage", 62, 91, 1)):
        put(p, lit(S[name][0], rgba("1e1640"), 0.5, rgba("ffd890"), side, 0.8, keep=205), x, y)
    # Pip, on the way up from somebody's belt
    streak(p, [(150, 104), (132, 78), (138, 50), (112, 40), (99, 36)], [P.LANTERN[3], P.LANTERN[4], P.LANTERN[5]], 2)
    # everybody has come out to look
    for i, (who, x, y) in enumerate((("tamsin", 78, 104), ("bramble", 112, 105), ("brin", 94, 106), ("townsfolk_b", 58, 107), ("pell", 142, 107), ("townsfolk_c", 40, 107), ("townsfolk_a", 160, 108))):
        put(p, lit(person(S, who, "u"), rgba("1e1640"), 0.6, rgba("ffdc98"), 1 if x < 96 else -1, 0.8), x, y)
    for i in range(40):
        x, y = int(hash2(i, 1, 5) * VW), int(hash2(i, 2, 5) * 90)
        if math.hypot(x - 96, y - 38) < 80:
            p.set(x, y, P.LANTERN[5 if i % 3 else 4])
    return p


def harvest_1(S):
    """Summer, all at once."""
    e = Easel(VW, VH)
    e.sky(["4a5ca8", "8c84b8", "e0a894", "ffcc80", "ffe8a8"], 66, 0.12, 5, 30)
    e.glow(142, 58, 120, 66, "fff2c0", 0.8, 1.5)
    e.disc(142, 56, 16)
    e.rays(142, 56, "fff6cc", 0.4, 6, 130, 12)
    far = crowns(rolling(VW, 62, (4, 160, 2.2), (1.5, 48, 1)), 6, 2, 5, 0.6)
    e.land(far, ramp("6a6a4c", "8e8850", "bca45c", "ecc878"), 5, 1.8, rim=0.9, mist="ffdc9c", thick=0.55, deep=18)
    near = rolling(VW, 70, (2.4, 200, 0.6), (0.8, 40, 1))
    e.land(near, ramp("7a5220", "a4742a", "d09c38", "f0c454", "ffe690"), 8, 2.3, rim=1.2, grain=0.9, size=5, deep=40, fall=0.7)
    p = e.done()
    put(p, lit(S["p.windmill"][0], rgba("7a5a68"), 0.25, rgba("fff0c0"), 1, 0.7), 36, near[36] + 7)
    put(p, lit(S["p.barn"][0], rgba("7a4a50"), 0.22, rgba("fff0c0"), 1, 0.7), 88, near[88] + 7)
    rows = []
    for r in range(5):
        y = near[96] + 8 + r * 5
        for i in range(24):
            x = -6 + i * 9 + (r % 2) * 4.5 + (hash2(i, r, 3) - 0.5) * 3
            rows.append((y + (hash2(i, r, 4) - 0.5) * 2, x, (i + r) % 4))
    for (y, x, f) in sorted(rows):
        name = "p.wheat" + ("~%d" % f if f else "")
        put(p, lit(S[name][0], rgba("c88830"), 0.18, rgba("fff4c4"), 1, 0.55), x, y)
    # the first row is down already, and somebody is telling the whole barrow about it
    for y in range(int(near[96]) + 29, VH):
        for x in range(VW):
            d = y - near[96] - 29
            k = 2.2 - d * 0.06 + (hash2(x // 3, y // 2, 12) - 0.5) * 1.6 + (1 if d < 1 else 0)
            p.set(x, y, tone(ramp("6a4620", "8e6228", "b88636", "dcae50", "f4d884"), k))
    for i in range(60):
        x, y = int(hash2(i, 5, 2) * VW), int(near[96] + 31 + hash2(i, 6, 2) * 12)
        p.vline(x, y - 2, y, P.SAND[3])
    put(p, lit(S["p.haybale"][0], rgba("8a5a40"), 0.1, rgba("fff0c0"), 1, 0.6), 66, 104)
    tuck = person(S, "tuck", "d")
    put(p, lit(tuck, rgba("8a5a40"), 0.06, rgba("fff0c0"), 1, 0.75), 104, 105)
    for (x0, s2) in ((97, -1), (110, 1)):
        for k in range(7):
            x, y = x0 + s2 * (k // 3), 95 - k
            c = P.WATER[3 if s2 > 0 else 2] if k < 4 else rgba("e8b48c")
            p.set(x, y, c)
            p.set(x + s2, y, c)
            p.set(x + s2 * 2, y, INK)
            if k == 6:
                p.hline(min(x, x + s2), max(x, x + s2), y - 1, INK)
    put(p, lit(person(S, "burlap", "l"), rgba("8a5a40"), 0.06, rgba("fff0c0"), 1, 0.75), 138, 106)
    for (x, y, s, up) in ((112, 22, 5, True), (126, 16, 4, False), (100, 14, 3, True)):
        wing(p, x, y, s, up, rgba("2a1a30"))
    for i in range(34):
        p.set(int(hash2(i, 1, 9) * VW), int(44 + hash2(i, 2, 9) * 58), rgba("fff6cc", 220))
    return p


def seeds_1(S):
    """Every memory it ever stole, going home between the trees."""
    e = Easel(VW, VH)
    e.sky(["08141c", "0c2428", "164036", "2c6a48"], VH, 0.05, 6)
    e.glow(96, 40, 92, 60, "a0e884", 0.42, 1.6)
    back = pines(rolling(VW, 74, (3, 120, 1)), 5, 24, 46, 0.8)
    e.land(back, ramp("0e2a28", "163c32", "22563e", "38784e"), 3, 1.3, rim=0.8, mist="2c6a50", thick=0.6, deep=46)
    e.land(rolling(VW, 92, (3, 170, 2)), ramp("0a1a1a", "122a24", "1e4030", "33603e", "5a8c50"), 6, 1.8, rim=1.0, grain=0.7, size=4, deep=20)
    p = e.done()
    oak = S["p.tree_grandmother"][0]
    put(p, lit(oak, rgba("0c2422"), 0.5, rgba("c8f098"), 0, 0.35), 98, 105)
    halo(p, 98, 20, 34, 24, rgba("d8ff9c"), 0.75, 1.6)
    p.rect(96, 17, 4, 5, rgba("f4ffcc"))
    p.hline(96, 99, 16, INK)
    p.hline(96, 99, 22, INK)
    for (name, x, y) in (("p.tree_mossy", 22, 100), ("p.tree_mossy", 170, 102), ("p.tree_big", 46, 96), ("p.tree_big", 150, 97), ("p.mushroom_big", 66, 106), ("p.stump", 132, 107)):
        put(p, lit(S[name][0], rgba("0a1e1e"), 0.6, rgba("b8e890"), 1 if x < 98 else -1, 0.5), x, y)
    for i in range(64):
        a, r = hash2(i, 1, 4) * math.tau, 10 + hash2(i, 2, 4) * 92
        x, y = int(98 + math.cos(a) * r), int(58 + math.sin(a) * r * 0.62)
        if not (0 <= x < VW and 0 <= y < 104):
            continue
        c = (rgba("fff6c4"), rgba("c8f4a0"), rgba("ffe08a"), rgba("b8f0d8"))[i % 4]
        halo(p, x + 0.5, y + 0.5, 4.5, 4.5, c, 0.4)
        p.set(x, y, c)
        for k in range(1, 5):
            q = p.get(int(x - math.cos(a) * k * 1.6), int(y - math.sin(a) * k * 1.6 + math.sin(k + i) * 0.8))
            p.set(int(x - math.cos(a) * k * 1.6), int(y - math.sin(a) * k * 1.6 + math.sin(k + i) * 0.8), mix(q, c, 0.5 - k * 0.09))
    return p


def silk_1(S):
    """Eight legs, and not one of them moving."""
    e = Easel(VW, VH)
    e.sky(["1a1430", "2a2046", "40325e", "5a4878"], VH, 0.05, 8)
    e.glow(100, 8, 92, 104, "ffe6a8", 0.62, 1.5)
    e.land(rolling(VW, 86, (2, 160, 1)), ramp("2a2140", "443658", "685a7e", "988aae", "ccc2d8"), 6, 2.0, rim=0.8, grain=0.5, size=7, deep=24)
    p = e.done()
    # walls of silk on both sides, and threads right across
    for s in (-1, 1):
        for k in range(9):
            x0 = 96 + s * (96 - k * 6)
            for y in range(0, 94):
                x = int(x0 - s * (10 * math.sin(y / 94 * math.pi) + k * 1.5))
                p.set(x, y, mix(p.get(x, y), P.SILK[3 if k % 2 else 4], 0.65 - k * 0.055))
    for i in range(9):
        ax, bx = (0, int(40 + i * 17)) if i % 2 else (VW - 1, int(150 - i * 15))
        ay = 10 + i * 9
        n = abs(bx - ax)
        for k in range(n):
            t = k / max(1, n)
            x, y = int(ax + (bx - ax) * t), int(ay + (4 - ay) * t + math.sin(t * math.pi) * 7)
            p.set(x, y, mix(p.get(x, y), P.SILK[4], 0.42))
    # the old lantern over the loom
    p.vline(100, 0, 14, P.SILK[2])
    p.rect(97, 14, 7, 9, P.LANTERN[4])
    p.rect(99, 16, 3, 5, P.LANTERN[5])
    p.hline(96, 104, 13, INK)
    p.hline(96, 104, 23, INK)
    halo(p, 100, 18, 44, 38, P.LANTERN[4], 0.7, 1.6)
    put(p, lit(S["p.cocoon"][0], rgba("2a2046"), 0.3, rgba("ffe6a8"), 1, 0.4), 22, 101)
    put(p, lit(S["p.cocoon"][0], rgba("2a2046"), 0.3, rgba("ffe6a8"), -1, 0.4), 174, 104)
    vey = S["boss.vey.idle0"][0]
    put(p, lit(vey, rgba("2a2046"), 0.16, rgba("ffe6a8"), 0, 0.5), 92, 100)
    put(p, lit(person(S, "nix", "l"), rgba("2a2046"), 0.08, rgba("ffe6a8"), -1, 0.5), 150, 101)
    # half a sock, still on the needles
    p.rect(139, 92, 4, 5, P.RED[3])
    p.rect(136, 95, 4, 3, P.RED[3])
    p.hline(139, 142, 93, P.WHITE)
    p.line(138, 90, 144, 93, P.BONE[4])
    for i in range(40):
        x, y = int(56 + hash2(i, 1, 3) * 92), int(hash2(i, 2, 3) * 92)
        p.set(x, y, mix(p.get(x, y), P.LANTERN[5], 0.7))
    return p


def forge_1(S):
    """FWOOM."""
    e = Easel(VW, VH)
    e.sky(["120c16", "1e1218", "3a1c1c", "682c20"], VH, 0)
    e.glow(96, 66, 104, 72, "ff9a3c", 0.8, 1.6)
    e.glow(96, 68, 46, 40, "ffe6a0", 0.9, 1.6)
    p = e.done()
    # the hall: great pillars, and an arch round the fire
    stone = ramp("120e18", "221a26", "3a2c36", "5c4248", "8c5c50", "d08a5c")
    for y in range(VH):
        for x in range(VW):
            d = math.hypot((x - 96) / 44.0, (min(y, 72) - 72) / 50.0)
            inside = d < 1 and y < 92
            if inside:
                continue
            row = y // 9
            k = 1.6 + (hash2((x + row % 2 * 8) // 16, row, 4) - 0.5) * 0.9 - max(0, d - 1) * 0.9
            if y % 9 == 0 or (x + row % 2 * 8) % 16 == 0:
                k -= 0.8
            if d < 1.13 and y < 92:
                k = 4.6 if (int(math.degrees(math.atan2(min(y, 72) - 72, x - 96))) // 13) % 2 else 3.7
            if y >= 92:
                k = 3.4 - (y - 92) * 0.13 - abs(x - 96) * 0.017 + (hash2(x // 3, y // 2, 8) - 0.5) * 0.8
            p.set(x, y, tone(stone, k))
    fire = [rgba("fffbe0"), P.LANTERN[5], P.LANTERN[4], P.EMBER[5], P.EMBER[4], P.EMBER[3], P.EMBER[2]]
    for x in range(56, 137):
        t = (x - 96) / 40.0
        tall = (1 - t * t) * 58 * (0.72 + 0.5 * smooth_noise(x, 1, 5, 3)) + 6 * smooth_noise(x, 4, 2, 4)
        for y in range(int(91 - tall), 92):
            if math.hypot((x - 96) / 44.0, (min(y, 72) - 72) / 50.0) >= 1:
                continue
            u = (91 - y) / max(1.0, tall)
            k = u * 5.6 + abs(t) * 1.6 + (smooth_noise(x, y * 0.6, 4, 6) - 0.5) * 2.4 - 0.8
            p.set(x, y, fire[max(0, min(6, int(k)))])
    halo(p, 96, 90, 88, 18, P.EMBER[5], 0.5, 1.4)
    for (who, x, y, f) in (("orrin", 60, 101, "r"), ("delva", 132, 101, "l"), ("orrin", 0, 0, None), ("gizzle", 160, 104, "l")):
        if f:
            put(p, lit(person(S, who, f), rgba("1a0e16"), 0.5, rgba("ffc870"), 1 if x < 96 else -1, 0.95), x, y)
    for (x, y) in ((34, 104), (182, 106), (14, 107)):
        put(p, lit(person(S, "gizzle" if x == 14 else "delva", "r" if x < 96 else "l"), rgba("1a0e16"), 0.72, rgba("ffc870"), 1 if x < 96 else -1, 0.9), x, y)
    # hammers, all of them up
    for (x, y, s) in ((66, 82, 1), (126, 82, -1), (40, 86, 1), (176, 88, -1)):
        p.line(x, y + 8, x + s * 4, y, P.WOOD[3])
        p.rect(x + s * 4 - 2, y - 3, 6, 4, P.STONE[4])
        p.hline(x + s * 4 - 2, x + s * 4 + 3, y - 3, P.LANTERN[5])
    for i in range(70):
        a = -math.pi * hash2(i, 1, 2)
        r = 14 + hash2(i, 2, 2) * 84
        x, y = int(96 + math.cos(a) * r), int(80 + math.sin(a) * r * 0.9)
        p.set(x, y, fire[1 + i % 4])
        if i % 3 == 0:
            p.set(x, y + 1, fire[4])
    return p


def lake_1(S):
    """Everybody who lay down in the water sits up, and asks what day it is."""
    e = Easel(VW, VH)
    e.sky(["0a1026", "14203e", "24385a", "3c5a70", "6a8c84"], 60, 0.12, 7)
    e.stars(70, 44, 8)
    e.glow(134, 52, 90, 44, "ffd890", 0.72, 1.5)
    far = crowns(rolling(VW, 54, (3, 140, 1), (1, 40, 2)), 5, 3, 8, 0.9)
    e.land(far, ramp("10202a", "1a3236", "2a4a44", "446a56"), 3, 1.5, rim=0.8, mist="6a8a80", thick=0.5, deep=10)
    p = e.done()
    water = ramp("0c1a30", "142a46", "1e4260", "346a80", "6aa49c", "ffe2a0")
    for y in range(60, VH):
        for x in range(VW):
            near = max(0, 1 - abs(x - 134 - (hash2(y, 1, 2) - 0.5) * 16) / (10 + (y - 60) * 0.9))
            k = 1.2 + (smooth_noise(x * 0.35, y * 1.6, 3, 4) - 0.5) * 2.2 + near * 3.2 + (60 - y) * 0.006
            p.set(x, y, tone(water, math.floor(k * 2 + ((x * 2 + y * 3) % 4) / 4.0) / 2))
    put(p, lit(S["p.stilt_house"][0], rgba("101c34"), 0.6, rgba("ffd890"), 1, 0.5, keep=200), 26, 69)
    put(p, lit(S["p.tree_willow"][0], rgba("0c1a2c"), 0.6, rgba("ffd890"), -1, 0.4), 176, 66)
    # the lantern on the end of the dock
    for x in range(112, 158):
        p.set(x, 66, P.WOOD[3])
        p.set(x, 67, P.WOOD[1])
        if x % 11 == 0:
            p.vline(x, 67, 72, P.WOOD[1])
    put(p, lit(S["p.lamp"][0], rgba("101c34"), 0.2, keep=190), 134, 67)
    halo(p, 134, 36, 46, 36, P.LANTERN[4], 0.8, 1.7)
    halo(p, 134, 36, 11, 10, P.LANTERN[5], 0.8)
    put(p, lit(person(S, "coil", "d"), rgba("101c34"), 0.2, rgba("ffdc98"), -1, 0.7), 148, 67)
    # and all across the shallows, people up to their middles in it
    row = [("marigold", 88, 82), ("townsfolk_b", 60, 78), ("townsfolk_a", 30, 86), ("townsfolk_c", 112, 90), ("tuck", 152, 86), ("townsfolk_b", 76, 98), ("townsfolk_a", 170, 96), ("linnet", 44, 102), ("townsfolk_c", 128, 104)]
    for i, (who, x, y) in enumerate(row):
        img = person(S, who, "d")
        img = img.crop((0, 0, img.size[0], int(img.size[1] * 0.8)))
        put(p, lit(img, rgba("14243c"), 0.34, rgba("ffdc98"), 1 if x < 134 else -1, 0.7), x, y)
        for k in range(-9, 10):
            t = 1 - abs(k) / 10.0
            p.set(x + k, y + 1, mix(p.get(x + k, y + 1), rgba("c8f0e4"), 0.75 * t))
            if abs(k) > 4:
                p.set(x + k, y + 3, mix(p.get(x + k, y + 3), rgba("c8f0e4"), 0.4 * t))
    for i in range(16):
        x, y = int(hash2(i, 1, 8) * VW), int(58 + hash2(i, 2, 8) * 40)
        flame(p, x, y, 3, 0.4)
    return p


def flame_1(S):
    """Two peoples and one fire, and it's white."""
    e = Easel(VW, VH)
    e.sky(["180a14", "38121c", "74261f", "c0502a", "f09a4a"], 84, 0.12, 6)
    e.glow(96, 52, 96, 66, "fff4dc", 0.75, 1.5)
    peaks = [66 - 26 * abs(((x + 24) % 64) / 32.0 - 1) ** 1.4 - 8 * smooth_noise(x, 2, 7, 3) for x in range(VW)]
    e.land(peaks, ramp("2a1018", "44181c", "6e2820", "a8482c"), 4, 1.3, rim=1.1, mist="d86a3a", thick=0.6, deep=30)
    e.land(rolling(VW, 86, (2, 130, 1)), ramp("1c1014", "341c1e", "583030", "8a4e40", "d08a5c"), 6, 1.9, rim=1.1, grain=0.7, size=4, deep=24)
    p = e.done()
    put(p, lit(S["p.tent_red"][0], rgba("2a1018"), 0.4, rgba("fff0d8"), 1, 0.7), 20, 90)
    put(p, lit(S["p.ash_hall"][0], rgba("2a1018"), 0.42, rgba("fff0d8"), -1, 0.7, keep=205), 176, 92)
    bowl = S["p.brazier_cold"][0]
    white = [rgba("ffffff"), rgba("fffbe8"), rgba("e8f4ff"), rgba("b8d8f8"), rgba("88a8e0")]
    for x in range(83, 110):
        t = (x - 96) / 13.5
        tall = (1 - t * t) * 50 * (0.7 + 0.55 * smooth_noise(x, 1, 4, 5)) + 4 * smooth_noise(x, 4, 2, 4)
        for y in range(int(84 - tall), 85):
            if abs(t) > 0.5 + (84 - y) / 14.0:
                continue
            u = (84 - y) / max(1.0, tall)
            k = u * 3.0 + abs(t) * 2.0 + (smooth_noise(x, y * 0.6, 4, 6) - 0.5) * 1.6 - 0.3
            p.set(x, y, white[max(0, min(4, int(k)))])
    halo(p, 96, 62, 54, 48, rgba("fffbe8"), 0.6, 1.8)
    put(p, lit(bowl, rgba("2a1018"), 0.1, rgba("fffbe8"), 0, 0.6), 96, 105, scale=1.8)
    for (who, x, y, f) in (("brakka", 70, 100, "r"), ("sel", 122, 100, "l"), ("brakka", 48, 103, "r"), ("brakka", 30, 106, "r"), ("sel", 142, 103, "l"), ("sel", 160, 106, "l"), ("brakka", 12, 108, "r"), ("sel", 180, 108, "l")):
        near = abs(x - 96) < 30
        put(p, lit(person(S, who, f), rgba("2a1018"), 0.24 if near else 0.52, rgba("fffbe8"), 1 if x < 96 else -1, 0.95), x, y)
    for i in range(46):
        a = -math.pi * (0.15 + 0.7 * hash2(i, 1, 6))
        r = 20 + hash2(i, 2, 6) * 66
        p.set(int(96 + math.cos(a) * r), int(74 + math.sin(a) * r), white[i % 4])
    return p


def rim_1(S):
    """The edge of the world, and something with wings that has remembered what it's for."""
    e = Easel(VW, VH)
    e.sky(["060618", "0c0c2c", "1a1850", "2e2c74", "5450a4"], VH, 0.04, 8)
    e.band("a8a0f0", 0.8, 0.5, 0.36, 3, 0.34)
    e.stars(230, 160, 14)
    e.glow(112, 46, 110, 60, "f4f0ff", 0.5, 1.6)
    p = e.done()
    # the last of the land, seen from the side
    for x in range(0, 92):
        y0 = 88 + math.sin(x * 0.07) * 1.6 + max(0, x - 74) * 0.4
        for y in range(int(y0), VH):
            gone = 91 - x - (y - y0) * 0.8 - hash2(x // 3, y // 3, 4) * 3
            if gone < 0:
                continue
            d = y - y0
            k = (3.2 - d * 0.5 if d < 5 else 1.7 - d * 0.05) + (hash2(x, y, 5) - 0.5) * 0.8 + (1.5 if gone < 2 else 0)
            p.set(x, y, tone(ramp("0e0c24", "1c1840", "322a64", "5a4c98", "a498e0", "e8e4ff"), k))
    # it spreads itself along the whole of the edge
    ser = S["boss.seraph.idle0"][0]
    big = ser.resize((int(ser.size[0] * 1.0), int(ser.size[1] * 1.0)))
    halo(p, 122, 48, 74, 58, rgba("fffdf4"), 0.5, 1.5)
    put(p, lit(big, rgba("4a48a0"), 0.06, rgba("ffffff"), 0, 0.5), 122, 92)
    for s in (-1, 1):
        for f in range(26):
            a = math.radians(4 + f * 2.7)
            n = 74 - f * 1.5
            for k in range(26, int(n)):
                x = int(122 + s * k * math.cos(a) * 1.35)
                y = int(56 - k * math.sin(a) * 0.86 + (k / n) ** 2 * 26)
                t = (k - 26) / max(1.0, n - 26)
                if (x + y * 2 + f) % 3 == 0 or t < 0.45:
                    p.set(x, y, mix(p.get(x, y), rgba("ffffff" if f % 3 else "ffe8b0"), 0.75 * (1 - t * 0.8)))
    # the light that was running out turns round and comes home
    for i in range(12):
        streak(p, [(96 + i * 2, 107), (90 - i * 2, 92 - i), (70 - i * 5, 80 - (i % 3) * 3), (52 - i * 4, 87)], [P.LANTERN[3], P.LANTERN[4], P.LANTERN[5]])
    put(p, lit(S["p.obelisk"][0], rgba("0e0c24"), 0.4, rgba("fff6d8"), 1, 0.5), 24, 92)
    halo(p, 24, 54, 20, 18, rgba("e8f4ff"), 0.8, 1.7)
    p.rect(23, 52, 3, 4, P.WHITE)
    put(p, lit(person(S, "quenna", "r"), rgba("0e0c24"), 0.4, rgba("fff6d8"), 1, 0.7), 44, 92)
    return p


def sunset_1(S):
    """He looks away from it, and opens his hands."""
    e = Easel(VW, VH)
    e.sky(["181448", "3c2468", "8a3e6c", "d8644e", "f8a454", "ffe09c"], 80, 0.12, 4)
    e.stars(80, 46, 12, 0.9)
    e.glow(118, 78, 120, 52, "ffeab0", 0.8, 1.5)
    e.disc(118, 80, 20)
    e.rays(118, 80, "fff2c4", 0.3, 5, 120, 13)
    p = e.done()
    M.sea(p, 79, ramp("2a1840", "5a2650", "a04454", "e08254", "fcc47c", "fff0c0"), 5, sun=118)
    path = ramp("5a3420", "8c5828", "c08438", "e8b456", "ffe094")
    for y in range(92, VH):
        for x in range(0, 150 - (y - 92) // 2):
            d = y - 92
            k = 3.4 - d * 0.12 + (hash2(x // 9 + (y // 4) % 2, y // 4, 6) - 0.5) * 0.7 - (0.9 if y % 4 == 0 else 0) + (0.8 if d == 0 else 0)
            p.set(x, y, tone(path, k))
    him = M.vigil("stand").img
    her = M.ama("stand").img
    put(p, lit(him, rgba("3a1a3c"), 0.26, rgba("ffdc98"), 1, 0.85, keep=230), 70, 97)
    put(p, lit(her, rgba("3a1a3c"), 0.2, rgba("ffdc98"), 1, 0.85), 100, 97)
    # what he held on to, all in pieces, on its way back to where it belongs
    for i in range(44):
        t = hash2(i, 1, 7)
        x = 84 + t * 34 + (hash2(i, 2, 7) - 0.5) * 16
        y = 74 - math.sin(t * math.pi) * 26 + (hash2(i, 3, 7) - 0.5) * 10
        c = P.LANTERN[5 if i % 3 else 4]
        halo(p, x + 0.5, y + 0.5, 3.4, 3.4, P.LANTERN[4], 0.35)
        p.set(int(x), int(y), c)
    return p


# --- down the well: one for every hour ----------------------------------------------------------------------------

def sunlight(p, x, y, r, much=0.7):
    """What the little sun does to everything round it."""
    halo(p, x, y, r, r * 0.86, rgba("ffb84a"), much, 1.7)
    halo(p, x, y, r * 0.45, r * 0.4, rgba("ffe9a0"), much, 1.5)


def stars_1(S):
    """Six stars on six posts, and at the foot of the stair somebody opens its eyes."""
    e = Easel(VW, VH)
    e.sky(["04030e", "0a0920", "151238", "221c54", "342a70"], VH, 0.03, 4)
    e.band("4c44a0", 0.8, 0.62, 0.3, 11, 0.36)
    e.stars(120, 120, 17, 0.8)
    p = e.done()
    stone = ramp("0c0a1e", "1a1636", "2c2654", "463c7a", "6e62a8", "a498dc")
    steps = []
    for k in range(9):
        # the stair, coming down from the top right to the front left
        x0, y0 = 176 - k * 17, 22 + k * 8.6
        steps.append((x0, y0))
        for x in range(int(x0 - 25), int(x0 + 26)):
            for y in range(int(y0), int(y0 + 10)):
                t = (x - x0) / 25.0
                if abs(t) > 1 - (y - y0) * 0.012:
                    continue
                q = 3.6 - (0.2 if y - y0 < 3 else 1.9) - abs(t) * 0.6 + (hash2(x // 4, y, 4) - 0.5) * 0.7 + (0.9 if y == int(y0) else 0)
                p.set(x, y, tone(stone, q))
    for (k, side) in ((0, 1), (1, -1), (2, 1), (4, -1), (5, 1), (7, -1)):
        x0, y0 = steps[k]
        x, y = x0 + side * 19, y0 + 3
        size = 0.75 + k * 0.05
        img = S["p.star_post_lit"][0]
        put(p, lit(img, rgba("120e2c"), 0.12, keep=190), x, y, scale=size)
        halo(p, x, y - 28 * size, 17 + k, 15 + k, P.LANTERN[4], 0.6, 1.8)
    # Gloam, halfway down already, pole first
    put(p, lit(person(S, "gloam", "l"), rgba("120e2c"), 0.12, rgba("ffe6a0"), 1, 0.5), 106, 60)
    x, y = 46, 103
    sunlight(p, x, y - 12, 64, 0.75)
    put(p, S["npc.sun1.d0"][0] if "npc.sun1.d0" in S else person(S, "sun"), x, y)
    for i in range(26):
        a = hash2(i, 1, 3) * math.tau
        r = 18 + hash2(i, 2, 3) * 40
        p.set(int(x + math.cos(a) * r), int(y - 12 + math.sin(a) * r * 0.8), P.LANTERN[5 if i % 2 else 4])
    return p


def supper_1(S):
    """The second supper, which was better than the first."""
    e = Easel(VW, VH)
    e.sky(["060514", "0e0b26", "1c1540", "30205a", "4a2f6c"], 70, 0.04, 6)
    e.stars(90, 60, 5)
    e.glow(96, 58, 110, 60, "ffb060", 0.6, 1.5)
    ground = rolling(VW, 72, (2, 180, 1))
    e.land(ground, ramp("1a1030", "2c1c48", "432c62", "644684", "8c68a8"), 5, 1.7, rim=0.8, grain=0.6, size=5, deep=34)
    p = e.done()
    for (x, y, flip) in ((14, 74, False), (178, 74, True), (44, 70, True), (150, 70, False)):
        put(p, lit(S["p.night_tree"][0], rgba("140c2c"), 0.42, rgba("ffcf88"), 1 if x < 96 else -1, 0.4), x, y, flip)
    # the table, running away into the dark
    cloth = ramp("6a5a88", "9a8ab0", "ccbcd0", "f0e4e4", "fffaf0")
    for y in range(48, 98):
        t = (y - 48) / 50.0
        half = 5 + t * 62
        for x in range(int(96 - half), int(96 + half) + 1):
            u = abs(x - 96) / half
            k = 3.3 - u * 0.9 - (1 - t) * 0.8 + (0.5 if u > 0.94 else 0)
            p.set(x, y, tone(cloth, k))
    for x in range(28, 165):
        for y in range(98, 105):
            k = 2.2 - (y - 98) * 0.22 + 0.6 * math.sin(x * 0.55)
            p.set(x, y, tone(cloth, k))
    # lanterns on strings above it
    for (x, y, k) in ((60, 14, 1.0), (132, 14, 1.0), (74, 26, 0.8), (118, 26, 0.8), (85, 34, 0.6), (107, 34, 0.6)):
        p.vline(x, 0, y - 3, rgba("2a2044"))
        r = max(1, int(2 * k))
        p.rect(x - r, y - 2, r * 2 + 1, int(5 * k) + 1, P.LANTERN[4])
        p.set(x, y, P.LANTERN[5])
        p.hline(x - r, x + r, y - 3, INK)
        halo(p, x + 0.5, y + 0.5, 22 * k, 18 * k, P.LANTERN[3], 0.55, 1.8)
    # who sits where: nearest last
    seats = [("veiled", 78, 63, "r"), ("pip", 114, 66, "l"), ("hoot", 66, 76, "r"), ("crumb", 126, 76, "l"), ("grumbleton", 48, 92, "r"), ("mote", 144, 90, "l")]
    for (who, x, y, f) in seats:
        put(p, lit(person(S, who, f), rgba("1a1030"), 0.18, rgba("ffd890"), 1 if x < 96 else -1, 0.75), x, y)
    put(p, lit(person(S, "ladle", "d"), rgba("1a1030"), 0.06, rgba("ffd890"), 0, 0.5), 96, 53)
    # plates, bread, soup
    for (x, y, w) in ((84, 62, 4), (108, 62, 4), (79, 74, 6), (113, 74, 6), (68, 88, 8), (124, 88, 8)):
        for dx in range(-w, w + 1):
            for dy in range(-w // 3, w // 3 + 1):
                if (dx / w) ** 2 + (dy / max(1, w / 3.0)) ** 2 <= 1:
                    p.set(x + dx, y + dy, P.WHITE if dy < 0 else rgba("cbbcd8"))
        p.hline(x - w // 2, x + w // 2, y, P.EMBER[4] if x < 96 else P.LANTERN[3])
    # and the guest of honour, as round as a pumpkin
    sunlight(p, 96, 76, 58, 0.8)
    img = S.get("npc.sun3.d0", S["npc.sun.d0"])[0]
    put(p, img, 96, 95)
    for (x, y) in ((106, 94), (85, 95)):
        p.rect(x, y, 5, 3, P.SAND[2])
        p.hline(x, x + 4, y, P.SAND[4])
    return p


def bedtime_1(S):
    """Storybook Vale with its lamp out. Who else is in it depends on the endings that were chosen: see LAYERS."""
    e = Easel(VW, VH)
    e.sky(["0a0818", "14102a", "241c44", "3c2e62", "5c4678"], 74, 0.05, 8)
    e.stars(110, 70, 23)
    page = ramp("7a6450", "a88c68", "d4b888", "f0dcb0", "fff6da")
    e.land(rolling(VW, 78, (3, 150, 0.4), (1, 44, 1)), page, 5, 2.1, rim=0.9, grain=0.4, size=7, deep=40, fall=1.0)
    p = e.done()
    # the land is written on
    for r in range(4):
        y = 88 + r * 5
        x = 6 + (r % 2) * 5
        while x < 186:
            n = 3 + int(hash2(x, r, 4) * 8)
            p.hline(x, x + n, int(y + math.sin(x * 0.04) * 2), rgba("8a7058", 120))
            x += n + 3
    # the hill the Moon sits on
    for x in range(118, 186):
        y0 = 80 - 26 * math.sqrt(max(0, 1 - ((x - 152) / 34.0) ** 2))
        for y in range(int(y0), 82):
            p.set(x, y, tone(page, 2.9 - (y - y0) * 0.05 - (x - 152) * 0.012 + (hash2(x // 3, y // 2, 2) - 0.5) * 0.6 + (0.8 if y == int(y0) else 0)))
    halo(p, 152, 40, 40, 34, rgba("dfe6ff"), 0.6, 1.6)
    # the lighthouse at the end of the story
    for x in range(0, 60):
        for y in range(80, 94):
            k = 1.9 - (y - 80) * 0.06 + (smooth_noise(x * 0.4, y * 1.6, 3, 4) - 0.5) * 2 + (1.6 if abs(x - 20) < 3 + (y - 80) * 0.5 else 0)
            if x < 54 - (y - 80) * 0.6 + 2 * math.sin(y):
                p.set(x, y, tone(ramp("16243e", "24405e", "3a6c86", "72a8b0", "ffe6a8"), k))
    put(p, lit(S["p.lighthouse_small"][0], rgba("140f2a"), 0.22, keep=200), 18, 84)
    halo(p, 18, 38, 36, 28, P.LANTERN[4], 0.65, 1.6)
    put(p, lit(S["p.rocking_chair"][0], rgba("2a1c30"), 0.1), 112, 104)
    nan = person(S, "nan", "d")
    put(p, lit(nan.crop((0, 0, nan.size[0], nan.size[1] - 6)), rgba("2a1c30"), 0.05, rgba("ffd890"), 0, 0.5), 111, 97)
    # the book on her knees
    p.rect(105, 91, 13, 5, P.WHITE)
    p.hline(105, 117, 96, P.RED[2])
    p.vline(111, 91, 95, P.SAND[1])
    for k in range(3):
        p.hline(106, 109, 92 + k, P.SAND[1])
        p.hline(113, 116, 92 + k, P.SAND[1])
    sunlight(p, 134, 92, 32, 0.55)
    put(p, S.get("npc.sun3.l0", S["npc.sun.d0"])[0], 134, 104)
    for i in range(3):
        x, y = 140 + i * 5, 82 - i * 6
        n = 2 + i
        p.hline(x, x + n, y, P.WHITE)
        p.line(x + n, y, x, y + n, P.WHITE)
        p.hline(x, x + n, y + n, P.WHITE)
    return p


# --- what the player chose, laid over a picture -------------------------------------------------------

PAPER = ramp("7a6450", "a88c68", "d4b888", "f0dcb0", "fff6da")


def shine(p, cx, cy, rx, ry, colour, much=0.6):
    """A glow on a sheet of nothing: it only colours what's empty, and thins out."""
    r, g, b, _ = colour
    for y in range(max(0, int(cy - ry)), min(p.h, int(cy + ry) + 1)):
        for x in range(max(0, int(cx - rx)), min(p.w, int(cx + rx) + 1)):
            d = math.hypot((x - cx) / rx, (y - cy) / ry)
            k = (1 - d) ** 1.4 * much if d < 1 else 0
            k = math.floor(k * 7 + ((x + y * 2) % 4) / 4.0) / 7
            if k > 0 and p.get(x, y)[3] == 0:
                p.set(x, y, (r, g, b, int(255 * k)))


def drawn(p, x, y, rows, paint):
    for yy, row in enumerate(rows):
        for xx, ch in enumerate(row):
            if ch in paint:
                p.set(x + xx, y + yy, paint[ch])


def the_knight(S, p, facing="r", x=74, y=101, cut=0):
    img = lit(person(S, "dauntless", facing), rgba("2a1c30"), 0.1, rgba(GOLDEN), 1, 0.6)
    if cut:
        img = img.crop((0, 0, img.size[0], img.size[1] - cut))
    put(p, img, x, y)


def end_knight_lantern(S):
    """He was allowed a lantern all along."""
    p = Pix(VW, VH)
    the_knight(S, p)
    p.line(80, 92, 88, 84, P.WOOD[2])
    p.vline(88, 85, 87, INK)
    drawn(p, 85, 88, [".kkk..", "kwYwk.", "kYWYk.", "kYWYk.", "kwYwk.", ".kkk.."], {"k": INK, "w": P.LANTERN[3], "Y": P.LANTERN[4], "W": P.LANTERN[5]})
    shine(p, 87, 90, 22, 18, P.LANTERN[4], 0.62)
    return p


def end_knight_friend(S):
    """The dark came out and sat down beside him."""
    p = Pix(VW, VH)
    dark = ramp("0a0814", "141024", "221a3a", "362a56", "54447c")
    for yy in range(80, 104):
        for xx in range(74, 102):
            u = ((xx - 88) / 12.0) ** 2 + ((yy - 94) / 10.5) ** 2
            v = ((xx - 84) / 8.0) ** 2 + ((yy - 88) / 7.0) ** 2
            if min(u, v) < 1 or (abs(abs(xx - 84) - 5.5) < 2.2 and 78 < yy < 86):
                m = min(u, v)
                p.set(xx, yy, tone(dark, 1.4 + (1.2 if m > 0.72 else 0) - (yy - 90) * 0.05 + (smooth_noise(xx, yy, 5, 3) - 0.5) * 1.2))
    for x in (81, 86):
        p.hline(x, x + 1, 88, rgba("c8c4f0"))
    p.hline(83, 85, 92, dark[4])
    # its tail, which is wagging
    for k in range(6):
        p.set(99 + k // 3, 99 - k, dark[3])
        p.set(98 + k // 3, 99 - k, dark[2])
    the_knight(S, p, "d", 66, 100, 4)
    return p


def end_knight_dragon(S):
    """Two who are afraid of the dark, and one of them is asleep across the other's boots."""
    p = Pix(VW, VH)
    the_knight(S, p)
    red = ramp("4a1428", "7c2434", "b03c40", "dc6a54", "f8a878")
    drawn(p, 81, 95, ["......kk.........",
                      ".....kRk...kk....",
                      "...kkrRkk.kwwk...",
                      "..krrRRrrkwwWk...",
                      ".krrRRRrrrkwwkkk.",
                      "krkRRrrrrrrkkrrrk",
                      "krrrrryyrrrrrrkrk",
                      ".kkkyyyyyyrrrkkrk",
                      "....kkkkkkkkkk.k."],
          {"k": INK, "r": red[2], "R": red[3], "w": red[1], "W": red[4], "y": P.SAND[3]})
    return p


def paper_boat(p, x, y, sail=True, torn=False):
    """A little folded ship, its middle at x, its waterline at y."""
    for k in range(5):
        p.hline(x - 10 + k, x + 10 - k, y - 4 + k, PAPER[3 - k // 2])
        p.set(x - 11 + k, y - 4 + k, INK)
        p.set(x + 11 - k, y - 4 + k, INK)
    p.hline(x - 10, x + 10, y - 5, INK)
    p.hline(x - 6, x + 6, y + 1, INK)
    if sail:
        p.vline(x, y - 22, y - 6, P.WOOD[2])
        for k in range(12):
            n = k * 3 // 4
            for q in range(n + 1):
                if torn and (q + k * 2) % 7 == 0 and k > 5:
                    continue
                p.set(x + 2 + q, y - 20 + k, P.WHITE if (q + k) % 5 else P.SILK[2])
        for k in range(8):
            p.hline(x - 2 - k // 2, x - 2, y - 17 + k, P.SILK[2 if k % 3 else 3])


def end_wenna_home(S):
    """He's late. He's so late."""
    p = Pix(VW, VH)
    paper_boat(p, 47, 91, torn=True)
    man = person(S, "townsfolk_a", "l")
    put(p, lit(man.crop((0, 0, man.size[0], man.size[1] - 9)), rgba("140f2a"), 0.1, rgba(GOLDEN), -1, 0.6), 43, 87)
    p.rect(36, 82, 2, 3, P.LANTERN[5])
    shine(p, 37, 83, 12, 10, P.LANTERN[4], 0.6)
    put(p, person(S, "wenna", "r"), 27, 87)
    return p


def end_wenna_lamp(S):
    """Somebody's always coming home somewhere."""
    p = Pix(VW, VH)
    put(p, person(S, "wenna", "d"), 33, 90)
    for side in (-1, 1):
        for x in range(0, 96):
            xx = 18 + side * (x + 4)
            if not 0 <= xx < VW:
                continue
            half = 1.5 + x * 0.13
            for y in range(int(37 - half), int(37 + half) + 1):
                k = (1 - x / 96.0) * (1 - abs(y - 37) / (half + 1)) * 0.75
                k = math.floor(k * 7 + ((xx + y * 2) % 4) / 4.0) / 7
                if k > 0 and p.get(xx, y)[3] == 0:
                    p.set(xx, y, (255, 232, 168, int(210 * k)))
    # and out there, somebody's ship
    paper_boat(p, 50, 88, torn=False)
    return p


def end_wenna_sail(S):
    """She's done waiting."""
    p = Pix(VW, VH)
    who = person(S, "wenna", "r")
    paper_boat(p, 44, 91)
    put(p, who.crop((0, 0, who.size[0], who.size[1] - 8)), 40, 87)
    p.rect(54, 82, 2, 3, P.LANTERN[5])
    p.vline(54, 85, 87, P.WOOD[2])
    shine(p, 55, 83, 14, 12, P.LANTERN[4], 0.65)
    return p


def silver_shoe(p, x, y, facing=1):
    pale = ramp("6a7090", "a8b0d0", "e4e8f8", "ffffff")
    for k in range(5):
        p.set(x + k * facing, y, pale[2 if k < 4 else 1])
    p.set(x, y - 1, pale[3])
    p.set(x + facing, y - 1, pale[2])
    p.set(x, y - 2, pale[1])
    p.hline(min(x, x + 4 * facing), max(x, x + 4 * facing), y + 1, INK)


def end_moon_foot(S):
    """It was on her other foot the whole time."""
    p = Pix(VW, VH)
    put(p, person(S, "moon", "d"), 152, 55)
    silver_shoe(p, 149, 56, -1)
    silver_shoe(p, 154, 56, 1)
    return p


def end_moon_cow(S):
    """A cow in one small silver shoe, looking very pleased with itself."""
    p = Pix(VW, VH)
    put(p, person(S, "moon", "l"), 156, 55)
    white, dark, pink = rgba("f4eee8"), rgba("4a3c4e"), rgba("f0b4b8")
    drawn(p, 127, 46, [".h.h..............",
                       "kkkkk.............",
                       "kwwwkkkkkkkkkkk...",
                       "wewwwwddwwwwddwk.k",
                       "wwwwwdddwwwdddwwkk",
                       "ppwwwwddwwwwdwwwk.",
                       "ppkwwwwwwwwwwwwwk.",
                       ".kkwwwwwdddwwwwwk.",
                       "..kwwwwwwdwwwwwwk.",
                       "..kwkkwkkppkwkkwk.",
                       "..kwk.wk...kw.kwk.",
                       "..kwk.wk...kw.kwk.",
                       "..kdk.kk...kk.kdk."],
          {"k": INK, "w": white, "d": dark, "p": pink, "h": P.BONE[3], "e": INK})
    silver_shoe(p, 133, 58, -1)
    return p


def end_moon_barefoot(S):
    """She mostly floats."""
    p = Pix(VW, VH)
    put(p, person(S, "moon", "d"), 152, 50)
    for k in range(9):
        p.set(147 + k, 55, rgba("8a7058", 150))
    silver_shoe(p, 141, 56, -1)
    silver_shoe(p, 166, 57, 1)
    return p


LAYERS = {f.__name__: f for f in (end_knight_lantern, end_knight_friend, end_knight_dragon, end_wenna_home, end_wenna_lamp, end_wenna_sail,
                                  end_moon_foot, end_moon_cow, end_moon_barefoot)}


def layers(sprites):
    """Cut to what's on them; where they were cut from is their anchor, so they still fall into place."""
    for name, fn in LAYERS.items():
        img = fn(sprites).img
        x0, y0, x1, y1 = img.getbbox()
        sprites["vision." + name] = (img.crop((x0, y0, x1, y1)), -x0, -y0)


def lull_1(S):
    """He's awake, and he sings one note, and every dream on the sea lights up."""
    e = Easel(VW, VH)
    e.sky(["070a22", "101440", "20246a", "3c3c90", "7060ac", "c08cb0"], 66, 0.09, 6)
    e.stars(130, 60, 19)
    e.glow(150, 66, 90, 34, "ffc8a0", 0.55, 1.5)
    p = e.done()
    sea = ramp("0a1230", "14204c", "223a74", "3a62a0", "6c9cc8", "c4e4f0")
    for y in range(66, VH):
        for x in range(VW):
            k = 1.7 + (smooth_noise(x * 0.3, y * 1.7, 3, 4) - 0.5) * 2.2 - (y - 66) * 0.012 + max(0, 1 - abs(x - 150) / 40.0) * 1.2
            p.set(x, y, tone(sea, math.floor(k * 2 + ((x * 2 + y * 3) % 4) / 4.0) / 2))
    # a back like an island, a great kind head, and one eye the size of a door
    hide = ramp("101838", "1c2c5c", "2c4684", "4a6eae", "7ca0d0", "b8d4ec")
    for x in range(20, 150):
        t = (x - 20) / 130.0
        top = 66 - 40 * math.sin(min(1, t * 1.25) * math.pi * 0.5) ** 1.3 * (1 - max(0, t - 0.7) / 0.3) ** 0.55
        for y in range(int(top), 76):
            d = y - top
            k = 4.0 - d * 0.095 - abs(t - 0.6) * 0.8 + (smooth_noise(x, y, 6, 3) - 0.5) * 0.9 + (0.8 if d < 1 else 0)
            if t > 0.62 and d > 26 - (t - 0.62) * 20:
                k = 4.4 - ((x + y) % 5 == 0) * 1.4
            p.set(x, y, tone(hide, k))
    for (x, y) in ((118, 47), (119, 47)):
        pass
    for y in range(-4, 5):
        for x in range(-5, 6):
            d = (x / 5.4) ** 2 + (y / 4.4) ** 2
            if d <= 1:
                p.set(120 + x, 46 + y, P.WHITE if d > 0.5 else INK if d > 0.05 or True else P.WHITE)
    p.rect(121, 43, 2, 2, P.WHITE)
    p.hline(114, 126, 40, hide[1])
    # the tail, a good way off
    for s in (-1, 1):
        for k in range(13):
            for w in range(4 - k // 4):
                p.set(16 + s * k, int(50 - k * 0.5 + w + k * k * 0.03), hide[2 if w else 4])
    for y in range(51, 68):
        p.hline(14, 18, y, hide[2])
    # the song: rings going out over the water
    for r in range(3):
        for i in range(200):
            a = -1.15 + i / 200.0 * 2.0
            x, y = int(140 + math.cos(a) * (16 + r * 15)), int(54 + math.sin(a) * (14 + r * 13))
            if 0 <= x < VW and 0 <= y < 90 and (i + r) % 3:
                p.set(x, y, mix(p.get(x, y), rgba("ffe6c4"), 0.75 - r * 0.2))
    # Nell, with her oar up
    boat = P.WOOD
    for k in range(5):
        p.hline(54 + k, 86 - k, 92 + k, boat[3 if k == 0 else 2 if k < 3 else 1])
    put(p, lit(person(S, "nell", "r"), rgba("141a40"), 0.16, rgba("ffd8b0"), 1, 0.6), 66, 93)
    p.line(77, 78, 86, 98, boat[3])
    p.vline(82, 82, 91, INK)
    p.rect(80, 78, 4, 5, P.LANTERN[4])
    halo(p, 82, 80, 18, 15, P.LANTERN[4], 0.6)
    # and all the dreams there are
    for i in range(22):
        x, y = int(6 + hash2(i, 1, 5) * 180), int(74 + hash2(i, 2, 5) * 32)
        if 48 < x < 94 and y > 76:
            y -= 66
            y = max(8, y)
        r = 2 + int(hash2(i, 3, 5) * 3)
        c = (rgba("ffd0e4"), rgba("c8f0ff"), rgba("fff0b0"), rgba("d8c8ff"))[i % 4]
        halo(p, x, y, r * 3.2, r * 2.8, c, 0.4)
        for k in range(24):
            a = k / 24.0 * math.tau
            p.set(int(round(x + math.cos(a) * r)), int(round(y + math.sin(a) * r)), c)
        p.set(x - 1, y - 1, P.WHITE)
    return p


def hunt_1(S):
    """She let go of it. A thousand years, and the first one to win was a lamplighter."""
    e = Easel(VW, VH)
    e.sky(["060a18", "0c1428", "16243c", "24384e"], VH, 0.03, 6)
    e.stars(90, 60, 31)
    e.glow(134, 30, 46, 40, "dfe8ff", 0.55, 1.5)
    e.disc(134, 30, 19, "fbfdff", "c4d0ec")
    far = pines(rolling(VW, 70, (3, 150, 1)), 3, 22, 40, 0.9)
    e.land(far, ramp("060c18", "0c1626", "142436"), 3, 1.0, rim=0.6, mist="1c3044", thick=0.4, deep=40)
    e.land(rolling(VW, 88, (2, 170, 0)), ramp("0a1418", "142420", "22382c", "3c5a3c", "7c8850"), 6, 1.7, rim=0.9, grain=0.6, size=4, deep=22)
    e.glow(96, 92, 74, 26, "ff9a40", 0.55, 1.5, e.y > 60)
    p = e.done()
    for (x, y) in ((128, 26), (139, 35), (131, 38)):
        for dy in range(-2, 3):
            for dx in range(-3, 4):
                if dx * dx / 9.0 + dy * dy / 4.0 <= 1:
                    p.set(x + dx, y + dy, rgba("b4c0e0"))
    for (name, x, y, flip) in (("p.owl_tree", 24, 92, False), ("p.owl_tree", 172, 92, True), ("p.tree_pine", 48, 88, False), ("p.tree_pine", 150, 88, True)):
        put(p, lit(S[name][0], rgba("060c18"), 0.6, rgba("ffb060"), 1 if x < 96 else -1, 0.5, keep=215), x, y, flip)
    # riders going over the moon
    for (x, y, s, up) in ((130, 20, 6, True), (146, 28, 5, False), (118, 34, 5, True), (156, 18, 4, True)):
        wing(p, x, y, s, up, INK)
        wing(p, x, y + 1, s - 1, up, INK)
        p.rect(x - 1, y - 1, 3, 3, INK)
    put(p, lit(S["p.campfire"][0], rgba("1a0e10"), 0.0), 96, 100, scale=1.3)
    # round the fire: everybody who hunts
    row = [("rue", 58, 101, "r"), ("burrow", 72, 105, "r"), ("sable", 40, 104, "r"), ("burrow", 124, 106, "l"), ("rue", 152, 104, "l"), ("talon", 26, 106, "r")]
    for (who, x, y, f) in row:
        put(p, lit(person(S, who, f), rgba("0a0e1c"), 0.42, rgba("ffb868"), 1 if x < 96 else -1, 0.95), x, y)
    # the Lady, with the last of the branches still in her beak
    lady = S["boss.lady_talon.idle0"][0]
    put(p, lit(lady, rgba("0a0e1c"), 0.24, rgba("ffb868"), -1, 0.8), 138, 100, True, 0.9)
    # out it comes
    x, y = 96, 46
    sunlight(p, x, y, 56, 0.85)
    for k in range(11):
        a = k / 11.0 * math.tau + 0.3
        for r in range(15, 24):
            if (k * 7 + r) % 5:
                p.set(int(x + math.cos(a + (r - 15) * 0.09) * r), int(y + math.sin(a + (r - 15) * 0.09) * r), P.WOOD[1 if r % 3 else 2])
    put(p, S.get("npc.sun3.d0", S["npc.sun.d0"])[0], x, y + 13)
    return p


def market_1(S):
    """One small bell, and the whole market yawns."""
    e = Easel(VW, VH)
    e.sky(["08061a", "140c30", "2a164e", "4a2468", "743a78"], 76, 0.05, 9)
    e.stars(80, 60, 27)
    e.glow(96, 58, 100, 56, "ffc070", 0.55, 1.5)
    e.land(rolling(VW, 84, (1, 100, 0)), ramp("180e2c", "2a1a44", "442c60", "6a4880", "a07898"), 5, 1.9, rim=0.8, grain=0.5, size=5, deep=26)
    p = e.done()
    put(p, lit(S["p.fortune_tent"][0], rgba("140c2a"), 0.36, rgba("ffcf88"), 1, 0.6), 24, 88)
    put(p, lit(S["p.fortune_tent"][0], rgba("140c2a"), 0.36, rgba("ffcf88"), -1, 0.6), 170, 88)
    stage = S["p.auction_stage"][0]
    put(p, lit(stage, rgba("140c2a"), 0.1, rgba("ffcf88"), 0, 0.3), 96, 90, scale=1.35)
    put(p, person(S, "twelve", "d"), 96, 74)
    # the bell, and the one note it makes
    p.rect(108, 58, 4, 4, P.GOLD[3])
    p.hline(107, 112, 62, P.GOLD[2])
    p.set(109, 63, INK)
    p.vline(110, 54, 57, P.WOOD[2])
    for r in (6, 10, 14):
        for i in range(40):
            a = i / 40.0 * math.tau
            if i % 3:
                x, y = int(110 + math.cos(a) * r), int(60 + math.sin(a) * r * 0.9)
                p.set(x, y, mix(p.get(x, y), P.LANTERN[5], 0.75 - r * 0.035))
    for (x, y) in ((52, 92), (142, 93), (8, 96), (184, 96)):
        put(p, lit(S["p.night_stall"][0], rgba("140c2a"), 0.3, rgba("ffcf88"), 1 if x < 96 else -1, 0.6), x, y)
    # strings of lights over everything
    for (x0, y0, x1, y1, bow) in ((0, 18, 96, 14, 16), (96, 14, 191, 18, 16), (0, 40, 70, 30, 10), (122, 30, 191, 40, 10)):
        n = abs(x1 - x0)
        for i in range(n + 1):
            t = i / n
            x, y = int(x0 + (x1 - x0) * t), int(y0 + (y1 - y0) * t + math.sin(t * math.pi) * bow)
            p.set(x, y, rgba("2a1a40"))
            if i % 12 == 6:
                c = (P.LANTERN[4], P.RED[4], P.TEAL[4], P.PINK[3])[(i // 12) % 4]
                p.rect(x - 1, y + 1, 3, 3, c)
                p.set(x, y + 2, P.WHITE)
                halo(p, x + 0.5, y + 2.5, 8, 7, c, 0.5)
    # everybody on the way home, with whatever it was they'd been haggling over
    row = [("sly", 62, 104, "l"), ("madame_moth", 32, 105, "l"), ("fizzle", 82, 106, "l"), ("vesper", 158, 105, "r"), ("grumbleton", 118, 105, "r"), ("crumb", 138, 107, "r"), ("townsfolk_a", 14, 107, "l"), ("veiled", 178, 107, "r")]
    for i, (who, x, y, f) in enumerate(row):
        if "npc.%s.%s0" % (who, f) in S:
            put(p, lit(person(S, who, f), rgba("140c2a"), 0.36, rgba("ffcf88"), 0, 0.6), x, y)
        if i % 3 == 0:
            p.rect(x + (7 if f == "r" else -9), y - 9, 3, 3, P.LANTERN[4])
            halo(p, x + (8 if f == "r" else -8), y - 8, 9, 8, P.LANTERN[3], 0.5)
    p.line(144, 88, 144, 94, P.STONE[5])
    return p


def belly_1(S):
    """Inside. It isn't much of a fire. It's enough."""
    e = Easel(VW, VH)
    e.sky(["0c0408", "1c080e", "341018", "501c24", "702c30"], VH, 0.03, 5)
    e.glow(110, 84, 84, 52, "ff9a50", 0.62, 1.6)
    p = e.done()
    flesh = ramp("14060c", "2a0c14", "461820", "6c2a30", "9c4a44", "d08064")
    # the walls, breathing, and ribs right round
    for k in range(6):
        cx = 96 + (k - 2.5) * 4
        rx, ry = 100 - k * 15, 92 - k * 13
        for i in range(260):
            a = math.pi + i / 260.0 * math.pi
            for w in range(5 - k // 2):
                x, y = int(cx + math.cos(a) * (rx - w)), int(98 + math.sin(a) * (ry - w))
                if 0 <= x < VW and 0 <= y < VH:
                    warm = max(0, 1 - math.hypot(x - 110, y - 84) / 90.0)
                    p.set(x, y, tone(ramp("2a1620", "4a2c30", "7a5448", "b08c6c", "e8cc9c"), 0.8 + warm * 2.6 - w * 0.55))
    for y in range(90, VH):
        for x in range(VW):
            y0 = 92 + 2 * math.sin(x * 0.08) + 1.2 * math.sin(x * 0.21)
            if y >= y0:
                k = 2.0 - (y - y0) * 0.06 + (hash2(x // 3, y // 2, 6) - 0.5) + max(0, 1 - abs(x - 110) / 60.0) * 1.7
                p.set(x, y, tone(flesh, k))
    put(p, lit(S["p.swallowed_ship"][0], rgba("1a080e"), 0.5, rgba("ffb060"), 1, 0.6), 36, 98)
    put(p, lit(S["p.teacup_house"][0], rgba("1a080e"), 0.4, rgba("ffb060"), -1, 0.6), 168, 98)
    for (x, y) in ((70, 101), (134, 100), (150, 105), (60, 106), (18, 105)):
        put(p, lit(S["p.lantern_ground"][0], rgba("2a1420"), 0.66), x, y)
    # an umbrella, somebody's
    for k in range(7):
        p.hline(142 - k, 142 + k, 84 + k // 2, P.TEAL[2 if k % 2 else 3])
    p.vline(142, 82, 96, INK)
    # the old man on his crate, and the book about the duck
    put(p, lit(S["p.crate"][0], rgba("1a080e"), 0.3, rgba("ffb060"), 1, 0.7), 92, 101)
    img = person(S, "hollis", "r")
    img = img.crop((0, 0, img.size[0], img.size[1] - 4))
    put(p, lit(img, rgba("1a080e"), 0.12, rgba("ffc070"), 1, 0.8), 92, 93)
    p.rect(98, 82, 6, 4, P.PAPER[4] if hasattr(P, "PAPER") else P.BONE[4])
    p.vline(101, 82, 85, P.BONE[1])
    # the flame, no bigger than a thumb
    halo(p, 111, 92, 30, 24, P.LANTERN[4], 0.8, 1.7)
    put(p, S["p.lantern_ground"][0], 111, 102)
    halo(p, 111, 95, 8, 7, P.LANTERN[5], 0.8)
    for i in range(26):
        x, y = int(hash2(i, 1, 4) * VW), int(14 + hash2(i, 2, 4) * 76)
        p.set(x, y, rgba("e8a070", 120))
    return p


def gulf_1(S):
    """It was only cold."""
    e = Easel(VW, VH)
    e.sky(["020208", "05050f", "0a0a1c", "121228"], VH, 0.02, 4)
    e.stars(12, 40, 5, 0.6)
    e.land(rolling(VW, 84, (1.5, 130, 0)), ramp("08081a", "10102a", "1c1c40", "303060", "585890"), 5, 1.6, rim=0.6, grain=0.5, size=4, deep=28)
    e.glow(92, 82, 100, 56, "ff9a3c", 0.6, 1.6)
    p = e.done()
    for (name, x, y) in (("p.gulf_fang", 20, 92), ("p.gulf_fang", 170, 94), ("p.gulf_tooth", 44, 88), ("p.gulf_tooth", 150, 89)):
        put(p, lit(S[name][0], rgba("04040c"), 0.66, rgba("ffb060"), 1 if x < 92 else -1, 0.5), x, y)
    sunlight(p, 90, 80, 66, 0.75)
    put(p, S.get("npc.sun3.r0", S["npc.sun.d0"])[0], 88, 98)
    # the smallest that a very big thing has ever been
    for y in range(-8, 9):
        for x in range(-10, 11):
            d = (x / 10.0) ** 2 + (y / 8.4) ** 2
            if d <= 1 + (hash2(int(math.atan2(y, x) * 5), 1, 3) - 0.5) * 0.24:
                edge = x < -6 and d > 0.5
                p.set(113 + x, 91 + y, rgba("4a3040") if edge else rgba("0c0a16") if d > 0.75 else rgba("141020"))
    for dx in (-3, 3):
        p.hline(112 + dx - 1, 112 + dx + 1, 90, rgba("ffe6b0"))
    p.hline(110, 114, 95, rgba("7a3a48"))
    # who else fell out
    put(p, lit(person(S, "hollis", "l"), rgba("060610"), 0.3, rgba("ffb868"), -1, 0.9), 140, 100)
    put(p, lit(person(S, "tock", "l"), rgba("060610"), 0.34, rgba("ffb868"), -1, 0.9), 158, 103)
    pip = person(S, "pip")
    put(p, pip, 62, 88)
    halo(p, 62, 78, 16, 14, P.LANTERN[4], 0.5)
    for (x, y) in ((54, 102), (70, 105), (126, 105), (36, 100)):
        put(p, lit(S["p.lantern_ground"][0], rgba("0c0a18"), 0.6, rgba("ffb060"), 0, 0.3), x, y)
    return p


def mill_1(S):
    """The engine that makes the morning, with a clean warm hum to it at last."""
    e = Easel(VW, VH)
    e.sky(["120c18", "20141f", "382028", "5a3434", "845044"], VH, 0.02, 5)
    e.glow(100, 52, 110, 66, "ffcf80", 0.6, 1.5)
    p = e.done()
    wood = ramp("1a1016", "2e1c20", "4a2e2a", "704838", "a0704c", "d8a870")
    for y in range(VH):
        for x in range(VW):
            if y < 6 or x % 48 < 3 or y >= 90:
                k = 1.4 + (hash2(x, y // 3, 4) - 0.5) * 0.6 + (1.0 if y == 90 or x % 48 == 0 else 0) + max(0, 1 - abs(x - 96) / 90.0) * (1.6 if y >= 90 else 0.5) - max(0, y - 92) * 0.05
                if y >= 90 and x % 17 == 0:
                    k -= 0.8
                p.set(x, y, tone(wood, k))
    engine = S["boss.dawnmaker.idle0"][0]
    put(p, lit(engine, rgba("1a1016"), 0.04, rgba("ffe6a8"), 0, 0.3, keep=200), 78, 98, scale=0.9)
    halo(p, 78, 52, 44, 40, P.LANTERN[4], 0.45, 1.6)
    # wheels and belts
    put(p, lit(S["p.mill_wheel"][0], rgba("1a1016"), 0.35, rgba("ffcf88"), -1, 0.5), 156, 58, scale=1.2)
    p.line(118, 30, 142, 36, wood[1])
    p.line(118, 36, 142, 52, wood[1])
    # the way out, and on it, the first loaf
    for x in range(120, 176):
        y = int(82 + (x - 120) * 0.07)
        p.vline(x, y, y + 3, P.WOOD[2 if x % 6 else 1])
        p.set(x, y, P.WOOD[4])
    for y in range(-5, 5):
        for x in range(-8, 9):
            if (x / 8.4) ** 2 + (y / 5.0) ** 2 <= 1:
                p.set(140 + x, 78 + y, tone(ramp("7a4420", "b06a28", "e09c40", "f8cc70", "fff0b0"), 3.0 - y * 0.32 + (0.9 if (x + 20) % 5 == 0 and y < 1 else 0)))
    halo(p, 140, 76, 24, 18, rgba("ffb8b0"), 0.6, 1.6)
    for i in range(3):
        M.smoke(p, 135 + i * 5, 70 - i)
    # pink, out of every pipe
    for i in range(30):
        x, y = int(110 + hash2(i, 1, 6) * 76), int(12 + hash2(i, 2, 6) * 62)
        halo(p, x, y, 5, 4, rgba("ffb4bc"), 0.4)
        p.set(x, y, rgba("ffe0dc"))
    for (who, x, y, f) in (("grist", 124, 104, "l"), ("kettlebell", 160, 102, "l"), ("pim", 144, 106, "u"), ("weft", 20, 104, "r"), ("pim", 40, 106, "r")):
        put(p, lit(person(S, who, f), rgba("1a1016"), 0.16, rgba("ffdca0"), -1 if x > 78 else 1, 0.8), x, y)
    sunlight(p, 100, 100, 24, 0.4)
    # the moths, leaving, looking embarrassed
    for (x, y, s, up) in ((20, 22, 4, True), (30, 34, 3, False), (14, 40, 3, True), (40, 16, 3, True), (24, 52, 2, True)):
        wing(p, x, y, s, up, rgba("a89aa8"))
        p.set(x, y + 1, rgba("6a5c70"))
    return p


def worry_1(S):
    """Ten past three. It had been three for a thousand years."""
    e = Easel(VW, VH)
    e.sky(["0a1020", "141e34", "24344e", "3c5068", "6c8088"], 80, 0.12, 8)
    e.stars(70, 50, 11)
    e.glow(54, 40, 80, 60, "e8e4c0", 0.4, 1.6)
    far = rolling(VW, 78, (5, 170, 1.2), (1.4, 44, 0))
    e.land(far, ramp("121c26", "1c2c30", "2c423c", "466052", "7c9070"), 4, 1.6, rim=1.0, mist="566c70", thick=0.5, deep=22)
    hill = [90 - 24 * math.exp(-((x - 52) / 36.0) ** 2) for x in range(VW)]
    e.land(hill, ramp("0e161c", "182424", "283a30", "44583e", "808c58"), 6, 1.8, rim=1.0, grain=0.7, size=4, deep=30)
    p = e.done()
    # the tower
    brick = ramp("16141e", "282632", "424050", "6a6876", "a4a0a4")
    for y in range(18, int(hill[52]) + 3):
        for x in range(41, 64):
            row = y // 4
            k = 2.7 - (x - 41) * 0.07 + (hash2((x + row % 2 * 3) // 6, row, 3) - 0.5) * 0.8 - (0.8 if y % 4 == 0 else 0)
            p.set(x, y, tone(brick, k))
    for k in range(14):
        p.hline(39 + k, 65 - k, 18 - k, tone(ramp("1c1424", "3a2438", "5c3c4c", "8a6064"), 2.6 - k * 0.05))
    for a in range(-9, 10):
        for b in range(-9, 10):
            d = math.hypot(a, b)
            if d <= 9:
                p.set(52 + a, 32 + b, rgba("fff4cc") if d < 7.4 else INK if d > 8.2 else P.GOLD[2])
    for i in range(12):
        a = i / 12.0 * math.tau
        p.set(int(round(52 + math.cos(a) * 6)), int(round(32 + math.sin(a) * 6)), P.WOOD[1])
    p.line(52, 32, 56, 33, INK)
    p.line(52, 32, 56, 27, INK)
    halo(p, 52, 32, 30, 28, P.LANTERN[5], 0.6, 1.8)
    p.line(47, 42, 50, 54, brick[0])
    p.line(50, 54, 48, 60, brick[0])
    # what's left of the wolf
    for i in range(46):
        t = hash2(i, 1, 7)
        x0, y0 = 92 + t * 96, 40 + hash2(i, 2, 7) * 40 - t * 14
        n = int(6 + hash2(i, 3, 7) * 16)
        for k in range(n):
            x, y = int(x0 + k), int(y0 + math.sin(k * 0.3 + i) * 1.4)
            p.set(x, y, mix(p.get(x, y), rgba("c8ccd8"), 0.42 * math.sin(k / n * math.pi) * (1 - t * 0.5)))
    for (dx, dy) in ((0, 0), (15, -2)):
        p.rect(118 + dx, 54 + dy, 4, 2, rgba("fff8e0"))
        p.hline(118 + dx, 121 + dx, 53 + dy, rgba("c8ccd8"))
    for k in range(11):
        p.set(120 + k, int(63 - math.sin(k / 10.0 * math.pi) * -3), rgba("fff8e0", 200))
    for (name, x, y) in (("p.worry_tree", 176, 96), ("p.worry_tree", 10, 98)):
        put(p, lit(S[name][0], rgba("0c141c"), 0.5, rgba("f0ecc8"), 1 if x < 60 else -1, 0.4), x, y)
    for x in (78, 94, 110, 126, 142):
        put(p, lit(S["p.fence_h"][0], rgba("0c141c"), 0.42, rgba("f0ecc8"), -1, 0.5), x, hill[x] + 9)
    # Fret, up on the fence for once, with the blanket off one ear
    put(p, lit(person(S, "fret", "l"), rgba("0c141c"), 0.12, rgba("fff0c0"), -1, 0.7), 102, hill[102] - 1)
    sunlight(p, 128, 98, 30, 0.6)
    put(p, S.get("npc.sun3.l0", S["npc.sun.d0"])[0], 128, 106)
    return p


def frost_1(S):
    """A big white moth and a small gold sun, and nobody's cold."""
    e = Easel(VW, VH)
    e.sky(["060c24", "0e1c44", "1c3868", "386494", "78a8c4"], 74, 0.08, 7)
    e.stars(140, 70, 29)
    e.band("88d8d0", 0.55, 0.2, 0.26, 7, 0.24)
    ridge = pines(rolling(VW, 70, (5, 140, 0.6), (2, 50, 1)), 9, 8, 16, 0.6)
    e.land(ridge, ramp("16284a", "28446c", "48709a", "8cb4cc"), 4, 1.5, rim=1.2, mist="78a8c4", thick=0.5, deep=16)
    p = e.done()
    ice = ramp("1c3a64", "34608c", "5c90b4", "94c4d8", "d0ecf4", "ffffff")
    for y in range(74, VH):
        for x in range(VW):
            near = max(0, 1 - math.hypot((x - 66) / 60.0, (y - 92) / 22.0))
            k = 2.0 + (smooth_noise(x * 0.3 + y, y * 1.4, 6, 4) - 0.5) * 1.6 + near * 1.6 + (0.9 if (x * 3 + y * 7) % 41 == 0 else 0)
            c = tone(ice, math.floor(k * 2 + ((x * 2 + y * 3) % 4) / 4.0) / 2)
            p.set(x, y, mix(c, rgba("ffd890"), near * 0.5))
    # cracks, where it came down
    for i in range(7):
        a = i / 7.0 * math.tau
        x, y = 138.0, 90.0
        for k in range(16):
            x += math.cos(a) * 2.2 + (hash2(k, i, 3) - 0.5) * 2
            y += math.sin(a) * 0.9 + (hash2(k, i, 4) - 0.5)
            if y > 75:
                p.set(int(x), int(y), rgba("f4fcff"))
    moth = S["boss.hoarwing.idle0"][0]
    moth = moth.crop(moth.getbbox())
    put(p, lit(moth, rgba("1c3a64"), 0.1, rgba("ffe6b0"), -1, 0.6), 136, 100, scale=0.72)
    sunlight(p, 62, 78, 60, 0.75)
    img = S.get("npc.sun4.r0", S["npc.sun.d0"])[0]
    put(p, img, 60, 98)
    # its coat: a rim of frost with gold in it
    for i in range(30):
        a = i / 30.0 * math.tau
        r = 17 + (i % 3)
        x, y = int(60 + math.cos(a) * r), int(82 + math.sin(a) * r)
        p.set(x, y, P.WHITE if i % 2 else P.LANTERN[4])
        if i % 5 == 0:
            p.set(int(60 + math.cos(a) * (r + 2)), int(82 + math.sin(a) * (r + 2)), P.WHITE)
    put(p, lit(person(S, "hoar", "r"), rgba("16284a"), 0.12, rgba("ffe6b0"), 1, 0.7), 18, 100)
    put(p, lit(S["p.ice_spike"][0], rgba("16284a"), 0.14, rgba("ffe6b0"), -1, 0.4), 182, 102)
    for i in range(60):
        p.set(int(hash2(i, 1, 6) * VW), int(hash2(i, 2, 6) * VH), rgba("ffffff", 200 if i % 2 else 120))
    return p


def chorus_1(S):
    """A thousand years of birdsong, all at once."""
    e = Easel(VW, VH)
    e.sky(["141a44", "2c2c68", "5c4488", "a8688c", "f0a07c", "ffd89c"], 86, 0.12, 5)
    e.stars(60, 36, 13, 0.8)
    e.glow(96, 88, 130, 40, "ffe8b4", 0.6, 1.4)
    p = e.done()
    M.sea(p, 80, ramp("3a2c5c", "6c4474", "b06c80", "ec9c7c", "ffd098", "fff0c8"), 9, sun=96)
    cliff = ramp("2a2038", "46344e", "705468", "a48484", "d8b8a0", "f8e4c4")

    def ledge(x0, x1, y, seed, left):
        for x in range(x0, x1):
            y0 = y + math.sin(x * 0.3 + seed) * 0.8
            out = (x - x0) if not left else (x1 - 1 - x)
            deep = 8 + min(12, out * 0.6) + 5 * smooth_noise(x, 2, 4, seed)
            for yy in range(int(y0), int(y0 + deep)):
                d = yy - y0
                k = 4.6 if d < 1 else 3.3 - d * 0.14 + (hash2(x // 3, yy // 2, seed) - 0.5)
                p.set(x, yy, tone(cliff, k))
    shelves = [(0, 58, 34, 1, True), (0, 44, 60, 2, True), (0, 66, 88, 3, True), (136, VW, 30, 4, False), (150, VW, 57, 5, False), (128, VW, 86, 6, False)]
    for q in shelves:
        ledge(*q)
    birds = [("pipit", "cawdor", "pipit", "pipit", "cawdor"), ("hoot", "pipit", "cawdor", "pipit"), ("pipit", "talon", "pipit", "cawdor", "pipit", "hoot")]
    n = 0
    for (x0, x1, y, seed, left) in shelves:
        row = birds[seed % 3]
        room = (x1 - x0 - 8) / len(row)
        for i, who in enumerate(row):
            x = x0 + 6 + room * (i + 0.5)
            put(p, lit(person(S, who, "r" if left else "l"), rgba("3a2848"), 0.16, rgba("ffe0b0"), 1 if left else -1, 0.8), x, y + 2)
            n += 1
    # Maestro Lark, in tears, baton up
    for x in range(78, 115):
        for y in range(96, VH):
            d = abs(x - 96) / 19.0
            if d < 1 - (0.12 if y == 96 else 0):
                p.set(x, y, tone(cliff, 3.7 - d - (y - 96) * 0.18 + (0.8 if y == 96 else 0)))
    put(p, lit(S["p.podium"][0], rgba("3a2848"), 0.1, rgba("ffe0b0"), 0, 0.5), 96, 100)
    put(p, lit(person(S, "lark", "u"), rgba("3a2848"), 0.06, rgba("ffe0b0"), 0, 0.7), 96, 89, scale=1)
    p.line(104, 74, 110, 66, P.WHITE)
    # and it all comes pouring back
    note = ["..kkk", "..kWk", "..kk.", "..k..", "kkk..", "kWk..", "kkk.."]
    for i in range(34):
        a, r = hash2(i, 1, 9) * math.tau, 12 + hash2(i, 2, 9) * 78
        x, y = int(96 + math.cos(a) * r * 1.1), int(46 + math.sin(a) * r * 0.6)
        if not 4 < y < 78:
            continue
        c = (P.LANTERN[5], P.LANTERN[4], P.PINK[4], P.TEAL[5], P.WHITE)[i % 5]
        if i % 2:
            p.vline(x + 2, y - 4, y, c)
            p.rect(x, y, 3, 2, c)
            p.set(x + 3, y - 4, c)
            p.set(x + 4, y - 3, c)
        else:
            p.set(x, y, c)
            p.set(x + 1, y, c)
        halo(p, x + 1, y - 1, 6, 6, c, 0.3)
    return p


def gate_1(S):
    """The part she has always hated. She does it anyway."""
    e = Easel(VW, VH)
    e.sky(["05040f", "0c0a22", "181440", "2a2260", "463478"], VH, 0.05, 5)
    e.stars(170, 110, 33)
    e.glow(96, 74, 70, 60, "ffc890", 0.7, 1.5)
    e.land(rolling(VW, 92, (1, 120, 0)), ramp("100c22", "1e183a", "322858", "56447c", "9c7c98"), 5, 1.7, rim=1.0, grain=0.4, size=6, deep=18)
    p = e.done()
    # two leaves of the great gate, with a hand's breadth of morning between them
    iron = ramp("0a0818", "16122c", "261f48", "3e3268", "66549a", "a896d0")
    gold = ramp("4a2f12", "8a5a1c", "c8922c", "f0c454", "fff0a8")
    for s in (-1, 1):
        for k in range(38):
            x = 96 + s * (7 + k)
            shear = k * 0.16
            for y in range(int(4 + shear), int(94 - shear * 0.4)):
                q = 2.2 - k * 0.03 + (hash2(x // 6, y, 4) - 0.5) * 0.3 + (1.0 if k % 9 == 0 else 0) - (0.9 if k % 9 == 1 else 0)
                near = max(0, 1 - k / 12.0)
                c = tone(iron, q + near * 1.8)
                p.set(x, y, mix(c, rgba("ffd89c"), near * 0.55))
            if k % 9 == 4:
                for (y0, sx) in ((22, 0), (46, 1), (70, 0)):
                    p.set(x, y0 + sx * 3, P.WHITE)
                    for d in (1, 2):
                        for (dx, dy) in ((d, 0), (-d, 0), (0, d), (0, -d)):
                            p.set(x + dx, y0 + sx * 3 + dy, mix(p.get(x + dx, y0 + sx * 3 + dy), P.WHITE, 0.6 / d))
        for y in range(2, 96):
            for k in range(5):
                p.set(96 + s * (46 + k), y, tone(gold, 2.8 - k * 0.5 + (hash2(k, y // 5, 3) - 0.5) * 0.8 - (0.9 if y % 5 == 0 else 0)))
    for x in range(-52, 53):
        y = int(6 - 5 * math.cos(x / 52.0 * math.pi / 2))
        for k in range(4):
            p.set(96 + x, max(0, y + k), tone(gold, 3.4 - k * 0.8))
    # the line of light, all the way from the top of the sky to her feet
    for y in range(4, VH):
        w = 6 if y < 94 else 6 + (y - 94) * 2.4
        for x in range(int(96 - w), int(96 + w) + 1):
            t = abs(x - 96) / max(1.0, w)
            c = across(["fffdf0", "fff0b8", "ffd080", "f8a070"], np.array([min(0.999, t * 0.9 + (0.12 if y > 94 else 0))]))[0]
            old = p.get(x, y)
            k = 1.0 if y < 94 else max(0, 0.9 - t * 0.6)
            p.set(x, y, mix(old, (int(c[0]), int(c[1]), int(c[2]), 255), k))
    halo(p, 96, 60, 40, 56, rgba("ffe6b0"), 0.4, 1.6)
    # Nocturne, one long pale hand on the lock
    her = S["boss.nocturne.idle0"][0]
    put(p, lit(her, rgba("0c0a22"), 0.2, rgba("ffd89c"), 1, 0.8), 56, 104, scale=0.8)
    p.line(74, 58, 90, 52, rgba("c8bce8"))
    p.line(74, 59, 90, 53, rgba("8c80b8"))
    p.rect(89, 50, 3, 3, rgba("e8e0f8"))
    # and next to her, somebody small, who has a lot of stairs to climb tonight
    sunlight(p, 128, 90, 34, 0.7)
    put(p, S.get("npc.sun4.l0", S["npc.sun.d0"])[0], 128, 106)
    return p


PICTURES = {
    "long_ago_1": long_ago_1, "long_ago_2": long_ago_2, "long_ago_3": long_ago_3, "long_ago_4": long_ago_4,
    "town_1": town_1, "harvest_1": harvest_1, "seeds_1": seeds_1, "silk_1": silk_1, "forge_1": forge_1,
    "lake_1": lake_1, "flame_1": flame_1, "rim_1": rim_1, "sunset_1": sunset_1,
    "stars_1": stars_1, "supper_1": supper_1, "bedtime_1": bedtime_1, "lull_1": lull_1, "hunt_1": hunt_1, "market_1": market_1,
    "belly_1": belly_1, "gulf_1": gulf_1, "mill_1": mill_1, "worry_1": worry_1, "frost_1": frost_1, "chorus_1": chorus_1, "gate_1": gate_1,
}
