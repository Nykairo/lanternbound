"""Six more paintings (192x108) for the long stories: a small memory, a window, the last second of the world
(once as Ines painted it and once from close by), a village on a Friday, and a supper for nine.
"""
import math

import numpy as np

from px import rgba, mix, hash2
import palette as P
from clay import Clay, fur, rough
from houses import ramp, tone
from painter import Easel, rolling, crowns, lit, put, halo, flame
import memories as M

VW, VH = M.VW, M.VH
INK = P.INK


def bee(p, x, y, trail=0):
    p.set(x, y, INK)
    p.set(x + 1, y, P.LANTERN[3])
    p.set(x + 1, y - 1, rgba("ffffff", 210))
    for k in range(1, trail):
        p.set(int(x + 1 + k * 2), int(y + math.sin(k + x) * 1.6), rgba("ffffff", max(20, 120 - k * 20)))


def autumn(img):
    """A summer tree a few months later."""
    out = img.copy()
    q = out.load()
    for y in range(out.size[1]):
        for x in range(out.size[0]):
            r, g, b, a = q[x, y]
            if a and g > r and g > b:
                k = (r * 0.3 + g * 0.6 + b * 0.1) / 255
                c = tone(ramp("3a1a18", "7a3018", "b8541e", "e08a30", "f8c45c"), min(4, k * 6.4))
                q[x, y] = (c[0], c[1], c[2], a)
    return out


def ama_1(S):
    """Autumn, nearly dark. She's come up the hill on her own."""
    e = Easel(VW, VH)
    e.sky(["1c1640", "40285e", "7c4468", "c47a64", "f2b682"], 76, 0.14, 5)
    e.stars(34, 34, 6, 0.8)
    e.glow(22, 70, 90, 44, "ffd9a0", 0.6)
    far = crowns(rolling(VW, 70, (4, 160, 1.4), (1.5, 50, 1)), 6, 2, 5, 0.9)
    e.land(far, ramp("4a2a4c", "6c3a52", "98504e", "cc7850"), 3, 1.7, rim=1.0, mist="d88a68", thick=0.6, deep=18)
    hill = [92 - 14 * math.sin(max(0, min(1, (x - 10) / 170.0)) * math.pi * 0.62) for x in range(VW)]
    e.land(hill, ramp("22162e", "38223a", "583040", "84503e", "b47c48"), 8, 2.1, rim=1.2, grain=0.8, size=4, deep=30, fall=0.8)
    p = e.done()
    oak = autumn(S["p.tree_grandmother"][0])
    put(p, lit(oak, rgba("2a1636"), 0.34, rgba("ffc88a"), -1, 0.5), 136, hill[136] + 9)
    # she's holding on to the bark with one hand, and in the other there's something blue
    her = M.ama("stand")
    put(p, lit(her.img, rgba("2a1636"), 0.26, rgba("ffd09a"), -1, 0.6), 96, hill[96] + 7, flip=True)
    y = int(hill[96] + 7)
    for i in range(3):
        p.hline(103, 108, y - 21 - i, P.BONE[4] if i % 2 else P.SAND[3])
    p.vline(105, y - 23, y - 21, rgba("4a8ad0"))
    # her lantern is standing in the grass
    M.cage(p, 82, y - 4)
    halo(p, 82, y - 4, 26, 18, P.LANTERN[3], 0.5)
    for i in range(46):
        x = int(hash2(i, 1, 4) * VW)
        yy = int(18 + hash2(i, 2, 4) * 84)
        c = (P.LANTERN[2], P.EMBER[4], P.RED[3], P.LANTERN[3])[i % 4]
        p.set(x, yy, c)
        if i % 3:
            p.set(x + 1, yy + (i % 2), c)
    for x in range(0, VW, 4):
        M.tuft(p, x + int(hash2(x, 1, 9) * 3), VH - int(hash2(x, 2, 9) * 4), 2 + int(hash2(x, 3, 9) * 4), (rgba("1a1024"), rgba("382236")))
    return p


def window_1(S):
    """Every isle there is, and every lamp, out of the only window the old ones have."""
    e = Easel(VW, VH)
    e.sky(["0e0c28", "1e1c4a", "3a3270", "6a4c84", "a86c80", "dc9c84"], VH, 0.12, 8)
    e.stars(70, 50, 4)
    grass = [ramp("1a3a40", "28544a", "407050"), ramp("3a3430", "5c4c3a", "806a48"), ramp("28304e", "3c4a6c", "5a6c90"), ramp("342a50", "4c3c70", "6a5490"), ramp("44242c", "64343a", "8c5048")]
    rock = ramp("1c1634", "2e2448", "463660")
    spots = [(60, 36, 24, 2, 0), (128, 30, 28, 1, 3), (92, 52, 34, 3, 1), (48, 62, 30, 3, 0), (142, 58, 32, 3, 4), (114, 74, 26, 2, 2), (70, 80, 24, 2, 0)]
    tops = [M.isle(e, x, y, w, grass[g], rock, x, "5a4878", 0.34, under="b87888") for (x, y, w, n, g) in spots]
    e.glow(94, 100, 34, 14, "ffd890", 0.55)
    p = e.done()
    for (x, y, w, n, g), top in zip(spots, tops):
        for i in range(n):
            lx = int(x + (i - (n - 1) / 2.0) * w / (n + 0.6))
            ly = int(top(lx))
            p.vline(lx, ly - 5, ly, rgba("1a1430"))
            flame(p, lx, ly - 6, 7, 0.6)
    # the meadow at the very bottom, and a kettle on in it
    for i in range(18):
        p.hline(85 + abs(9 - i) // 3, 103 - abs(9 - i) // 3, 95 + i // 6, rgba("2a4a44")) if i < 8 else None
    p.rect(90, 90, 6, 5, rgba("2c3a5c"))
    p.set(92, 92, P.LANTERN[5])
    p.set(93, 92, P.LANTERN[4])
    p.vline(99, 89, 95, rgba("1a1430"))
    flame(p, 99, 88, 10, 0.75)
    # the stone round it, and the ledge
    stone = ramp("14121e", "24222f", "383645", "545264", "78768a")
    for y in range(VH):
        for x in range(VW):
            dx = abs(x + 0.5 - 96)
            top = 40
            inside = dx < 62 and y >= top or (dx / 62.0) ** 2 + ((top - y) / 34.0) ** 2 < 1 and y < top
            rim = dx < 69 and y >= top or (dx / 69.0) ** 2 + ((top - y) / 40.0) ** 2 < 1 and y < top
            if inside and y < 98:
                continue
            row = (y + (x // 40) * 3) // 13
            k = 1.5 + (hash2(x // 26 + row % 2, row, 5) - 0.5) * 0.7
            if (y + (x // 40) * 3) % 13 == 0 or (x + (row % 2) * 13) % 26 == 0:
                k -= 0.8
            if rim and y < 98:
                k = 3.2 if x < 96 else 2.0
                if (int(math.degrees(math.atan2(y - top, x - 96))) // 14) % 2 and y < top or y >= top and (y // 11) % 2:
                    k -= 0.5
            if y >= 98:
                k = 3.9 if y < 100 else 2.6 - (0.7 if y == 100 else 0)
            p.set(x, y, tone(stone, k))
    for y in range(6, 98):
        for x in (95, 96):
            if p.get(x, y)[3]:
                p.set(x, y, tone(stone, 2.4 if x == 95 else 1.0))
    p.hline(34, 157, 50, tone(stone, 2.2))
    # something with a blue ribbon on the sill
    p.rect(118, 95, 12, 3, P.BONE[3])
    p.hline(118, 129, 95, P.BONE[4])
    p.vline(123, 95, 97, rgba("4a8ad0"))
    # candles, leaning in to have a look
    for (x, tall) in ((10, 12), (16, 8), (176, 10), (183, 14)):
        p.rect(x - 1, VH - tall, 3, tall, P.BONE[4])
        p.vline(x + 1, VH - tall, VH - 1, P.BONE[2])
        flame(p, x + (1 if x < 96 else -1), VH - tall - 3, 13, 0.6)
    return p


def bowler(p, x, y):
    p.rect(x - 2, y - 3, 5, 3, INK)
    p.hline(x - 1, x + 1, y - 4, INK)
    p.hline(x - 2, x + 2, y - 1, P.VIOLET[3])
    p.hline(x - 4, x + 4, y, INK)


def minute_1(S):
    """What Ines painted: the path, the light, seven people and a hat. And two more."""
    e = Easel(VW, VH)
    M.court(e, 60)
    p = e.done()
    M.path(p, 60, 66, 5)
    # the step, a long way off, and who is on it
    for (y, a, b) in ((65, 50, 70), (66, 48, 72)):
        p.hline(a, b, y, P.GOLD[4] if y == 65 else P.GOLD[2])
    p.vline(56, 60, 64, P.GOLD[2])
    p.vline(57, 59, 64, P.GOLD[1])
    p.rect(56, 57, 2, 2, P.SILK[4])
    p.hline(55, 58, 56, P.GOLD[1])
    p.vline(54, 56, 64, P.WOOD[1])
    p.set(54, 55, P.LANTERN[5])
    p.rect(62, 60, 3, 5, rgba("6b93ba"))
    p.rect(62, 57, 3, 3, rgba("a83e22"))
    p.set(62, 59, rgba("f2c9a5"))
    bowler(p, 63, 57)
    shade, sun = rgba("2e1430"), rgba("ffd9a0")
    for (who, x, y, flip) in (("halden", 82, 84, False), ("pottle", 104, 91, False), ("tamber", 56, 95, False), ("ruth", 76, 99, False), ("corin", 94, 102, False), ("ines", 128, 104, False),
                              ("posy", 110, 106, False)):
        img = S["npc.%s.l0" % who][0]
        put(p, lit(img, shade, 0.3, sun, -1, 0.7), x, y)
        for i in range(14):
            for k in range(3):
                sx = x + 5 + i
                c = p.get(sx, y - 1 + k)
                if c[3] and y - 1 + k < VH and hash2(sx, k, 3) > i / 15.0:
                    p.set(sx, y - 1 + k, mix(c, rgba("2a1028"), 0.4))
    # Halden's arm
    for i in range(5):
        p.set(75 - i, 72 - i, rgba("a8485a"))
        p.set(75 - i, 73 - i, rgba("5a1f2c"))
    # which way the hat went
    for i in range(16):
        t = i / 15.0
        x = 102 - 36 * t
        y = 66 - math.sin(t * math.pi) * 26 - 8 * t
        if i % 2:
            p.set(int(x), int(y), rgba("fff2d0", 120))
    # the wind
    for (x, y, n) in ((30, 30, 26), (100, 40, 34), (130, 22, 30), (86, 56, 22)):
        for i in range(n):
            p.set(x + i, int(y + math.sin(i * 0.22) * 2), rgba("fff2d0", int(100 * math.sin(math.pi * i / n))))
    return p


def _couple():
    """The two of them on the step, from close by. He's turned to look at her."""
    c = Clay(120, 84, steps=3)
    b = 83
    gold, white, skin, rust = M.GOLD, M.WHITE, M.SKIN, M.RUST
    wool = ramp("2a2048", "46366c", "6a5494", "9078b8", "bca8dc")
    # Vigil, on the left, sitting
    x = 40
    c.cloth([(b - 50, x - 9, x + 9), (b - 34, x - 12, x + 12), (b - 18, x - 15, x + 20), (b, x - 18, x + 24)], gold, z=2, folds=6, deep=0.8, phase=0.4)
    c.limb([(x + 7, b - 44, 4.4), (x + 14, b - 34, 4.0), (x + 21, b - 31, 3.4)], gold, z=9)
    c.limb([(x + 21, b - 31, 2.4), (x + 26, b - 30, 2.2)], skin, z=11)
    c.ball(x + 3, b - 59, 8.2, 8.8, skin, z=8)
    c.ball(x - 1.4, b - 60, 8.6, 9.2, white, z=6)
    c.cloth([(b - 60, x - 10, x - 1), (b - 44, x - 12, x - 1), (b - 38, x - 9, x - 3)], white, z=5, folds=4)
    c.limb([(x + 6, b - 53, 5.0), (x + 7, b - 46, 4.2), (x + 6, b - 38, 2.4), (x + 5, b - 33, 1.0)], white, z=12)
    c.limb([(x + 10.4, b - 57, 1.7), (x + 11.6, b - 56.4, 1.4)], skin, z=13)
    c.ball(x + 1, b - 66, 14, 3, gold, z=15, rz=3, mid=2.4)
    c.limb([(x + 1, b - 68, 6.6), (x, b - 78, 4.4)], gold, z=14)
    # Ama, on the right, in a blanket, with something on her head that wasn't meant for it
    x = 80
    c.cloth([(b - 40, x - 9, x + 10), (b - 28, x - 14, x + 15), (b - 12, x - 17, x + 18), (b, x - 19, x + 22)], wool, z=6, folds=7, deep=0.7, phase=1.2, look=rough(0.35, 3, 4))
    c.limb([(x - 8, b - 36, 4.0), (x - 13, b - 29, 3.6), (x - 9, b - 25, 3.2)], wool, z=10)
    c.ball(x - 1, b - 49, 8.0, 8.6, skin, z=9)
    c.ball(x + 2.4, b - 50, 8.8, 9.4, rust, z=7)
    c.cloth([(b - 50, x + 1, x + 12), (b - 34, x + 2, x + 15), (b - 20, x + 5, x + 13)], rust, z=8, folds=5, deep=0.8)
    c.limb([(x - 7, b - 52, 1.8), (x - 9, b - 44, 1.6), (x - 8, b - 36, 1.2)], rust, z=11)
    felt = ramp("0c0a14", "1a1624", "2c263a", "46405a", "6a6284")
    c.ball(x - 1.4, b - 53.4, 13.4, 3.4, felt, z=16, rz=3, mid=2.4, turn=0.12)
    c.ball(x - 0.4, b - 58.6, 8.8, 7.0, felt, z=17, rz=6, mid=2.8, turn=0.12)
    c.limb([(x - 9.4, b - 56.2, 1.4), (x - 1, b - 55.0, 1.6), (x + 8, b - 54.2, 1.4)], ramp("24143e", "40266c", "64429c", "8e6cc4", "c0a4e4"), z=24)
    p = c.done(line=0.5)
    # his eye, and what happens to a face like that when somebody laughs
    ex, ey = 47, b - 60
    p.hline(ex, ex + 1, ey, INK)
    p.set(ex, ey + 1, INK)
    p.hline(ex - 1, ex + 2, ey - 3, white[4])
    p.set(ex + 2, ey + 3, P.PINK[3])
    # she can't see a thing. It hasn't stopped her
    mx, my = 74, b - 46
    for (dy, a, w) in ((0, 0, 7), (1, 0, 7), (2, 1, 6), (3, 2, 4)):
        p.hline(mx + a, mx + a + w - 1, my + dy, P.RED[1] if dy else P.WHITE)
    p.hline(mx + 2, mx + 4, my + 3, P.PINK[3])
    p.set(mx - 1, my - 1, INK)
    p.set(mx + 7, my - 1, INK)
    p.hline(mx + 7, mx + 9, my - 3, P.PINK[3])
    p.set(mx - 2, my - 3, P.PINK[3])
    return p


def minute_2(S):
    """The last second. He's looking at her, and not at the sun."""
    e = Easel(VW, VH)
    e.sky(M.EMBER, 84, 0.1, 6)
    e.glow(96, 50, 130, 80, "ffe6a8", 0.85, 1.5)
    e.disc(98, 46, 27)
    e.rays(98, 46, "fff2c8", 0.26, 12, 130, 14)
    p = e.done()
    M.sea(p, 78, ramp("2e1434", "562440", "92403e", "d47c44", "f8c070", "ffecb8"), 9, sun=98)
    gold = ramp("3a1a24", "6a3428", "a8642c", "e0a040", "fcd880", "fff6cc")
    for y in range(92, VH):
        for x in range(8, VW - 8):
            k = (4.4 if y < 94 else 2.6) - abs(x - 98) / 70.0 - (0.8 if y in (94, 101) else 0)
            k = math.floor(k * 2 + (((x * 2 + y * 3) % 4) + 0.5) / 4) / 2
            p.set(x, y, tone(gold, k))
    who = _couple()
    put(p, lit(who.img, rgba("2a1024"), 0.24, rgba("ffe2a4"), 0, 0.85, keep=225), 96, 97)
    # his staff is leaning on the step, forgotten
    for i in range(46):
        p.set(int(26 + i * 0.12), 94 - i, M.POLE[1])
        p.set(int(27 + i * 0.12), 94 - i, M.POLE[2])
    M.cage(p, 32, 45)
    halo(p, 32, 45, 20, 16, P.LANTERN[3], 0.5)
    # and the wind, going on without it
    for (x, y, n) in ((60, 14, 40), (118, 22, 46), (20, 24, 30)):
        for i in range(n):
            p.set(x + i, int(y + math.sin(i * 0.2) * 2.4), rgba("fff2d0", int(130 * math.sin(math.pi * i / n))))
    return p


def wickby_1(S):
    """A Friday, a thousand years ago."""
    e = Easel(VW, VH)
    e.sky(["5a9cd4", "8cc0e4", "bcdcea", "f0ecd0", "ffe2a8"], 74, 0.1, 7, 30)
    e.glow(30, 24, 120, 80, "fff4c8", 0.8, 1.4)
    e.disc(30, 22, 11)
    M.isle(e, 160, 22, 26, ramp("6a9a78", "8cba86", "b4d89c"), ramp("7a7898", "9c9ab0", "c0bcc4"), 5, "c8e4f0", 0.5)
    far = rolling(VW, 58, (5, 150, 0.6), (2, 60, 0))
    e.land(far, ramp("5c9458", "84b45c", "b0d070", "d8e88c"), 5, 1.9, rim=0.9, mist="f0ecc8", thick=0.4, deep=30)
    near = rolling(VW, 80, (3, 170, 2.2), (1, 60, 1))
    e.land(near, ramp("3c6a30", "5c9040", "86b44c", "b6d464", "dcec90"), 8, 2.3, rim=0.9, grain=0.9, size=4, deep=34, fall=0.8)
    p = e.done()
    put(p, S["p.washing_line.1"][0], 146, far[146] + 13)
    put(p, S["p.hive_house_c"][0], 27, far[27] + 13)
    put(p, S["p.wickery"][0], 88, far[88] + 24)
    put(p, S["p.great_lantern"][0], 170, near[170] + 17)
    # the way down to the boat
    for y in range(int(near[96]), VH):
        t = (y - near[96]) / (VH - near[96])
        mid = 88 + t * 44
        for x in range(int(mid - 4 - t * 9), int(mid + 5 + t * 9)):
            p.set(x, y, tone(ramp("a8843c", "ccaa5c", "e8cc84", "faeab8"), 1.7 + (hash2(x // 2, y, 4) - 0.5) * 1.4))
    put(p, S["npc.hester.r0"][0], 74, near[74] + 5)
    put(p, S["npc.barnaby.r2"][0], 92, near[92] + 9)
    who, lx, ly = M.girl("turned")
    put(p, who.img, 126, 105)
    halo(p, 126 + lx, 104 - ly, 15, 12, P.LANTERN[3], 0.4)
    for i in range(22):
        x = int(hash2(i, 1, 8) * VW)
        y = near[min(VW - 1, x)] + 8 + hash2(i, 2, 8) * 20
        if not 80 < x < 150:
            put(p, S[("p.flowers_a", "p.flowers_b", "p.flowers_c")[i % 3]][0], x, y)
    for i in range(17):
        bee(p, int(14 + hash2(i, 3, 3) * 160), int(20 + hash2(i, 4, 3) * 66), 5)
    return p


def nine_1(S):
    """A supper that was forty years late."""
    e = Easel(VW, VH)
    e.sky(["07081a", "0f1230", "1c1e48", "2c2c5c"], VH, 0.1, 6)
    e.stars(80, 46, 6)
    hedge = crowns(rolling(VW, 46, (2, 90, 1), (1, 40, 0)), 4, 3, 6, 0.9)
    e.land(hedge, ramp("0a1622", "12222c", "1c3236", "2a4644"), 5, 1.6, rim=0.8, deep=30)
    e.glow(96, 74, 120, 44, "ffc070", 0.6, 1.3)
    p = e.done()
    names = ("reed", "maud", "dorrin", "hattie", "wilf", "hollis", "odile", "rook", "skarn")
    for i, who in enumerate(names):
        x = 16 + i * 20
        img = S["npc.%s.d0" % who][0]
        ghost = who in ("reed", "maud", "dorrin", "skarn", "hattie")
        put(p, S["p.table_chair"][0], x, 76)
        put(p, lit(img, rgba("141428"), 0.1 if ghost else 0.16, rgba("ffd090"), 0, 0.7), x, 76 - (3 if who == "dorrin" else 0))
    # the cloth, and everything on it
    for y in range(72, 98):
        for x in range(2, VW - 2):
            top = y < 80
            k = (4.0 if top else 2.6) - abs(x - 96) / 90.0
            if not top:
                k += math.sin(x * 0.45) * 0.45 - (y - 80) * 0.05
            c = tone(ramp("4a4260", "7c7090", "b4a4b4", "e4d6cc", "fff6e4"), k)
            p.set(x, y, c)
    for x in range(2, VW - 2):
        p.set(x, 98, INK)
        if x % 9 == 4:
            p.vline(x, 96, 98, P.RED[2])
    for x in (12, 180):
        p.rect(x, 98, 4, 10, P.WOOD[1])
    for i in range(9):
        x = 16 + i * 20
        p.hline(x - 4, x + 4, 76, P.SILK[2])
        p.hline(x - 3, x + 3, 75, P.SILK[4])
        p.set(x + (i % 3) - 1, 74, P.EMBER[4])
    for x in (26, 66, 106, 146, 174):
        p.rect(x, 68, 2, 7, P.BONE[4])
        flame(p, x, 65, 16, 0.6)
    # the pie
    p.ellipse(87, 75, 9, 3, P.WOOD[2])
    p.ellipse(87, 73.6, 8, 2.8, P.LANTERN[2])
    p.ellipse(86.6, 73, 6.4, 2.0, P.LANTERN[3])
    for x in (83, 87, 91):
        p.set(x, 73, P.LANTERN[1])
    for i in range(6):
        p.set(int(87 + math.sin(i) * 1.4), 69 - i * 2, rgba("ffffff", 130 - i * 18))
    # somebody has told the one about the lamplighter
    for (x, y) in ((76, 36), (96, 31), (116, 37), (56, 39), (136, 35)):
        p.set(x, y, P.LANTERN[4])
        p.set(x + 1, y - 1, P.LANTERN[5])
    return p


PICTURES = {"ama_1": ama_1, "window_1": window_1, "minute_1": minute_1, "minute_2": minute_2, "wickby_1": wickby_1, "nine_1": nine_1}
