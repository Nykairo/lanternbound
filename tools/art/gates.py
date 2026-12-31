"""The twelve hour gates, and a few other built things that deserve a closer look: the great cog of the Night Mill,
the stalls of the Midnight Market, the people asleep in the shallows and the snowmen.
"""
import math

from clay import Clay
from px import Pix, darker, hash2, lighter, mix, rgba
import palette as P

INK = P.INK


def ramp(*cols):
    return [rgba(c) for c in cols]


IRON = ramp("16142a", "2a283f", "45435f", "6b6a88", "9b9ab6", "cfd0e0")
GOLD = ramp("5e3a12", "9c6818", "d19b2c", "f4cf58", "fff2ae")

# what each hour has over its door, and once more on both pillars
SIGNS = {
    1: (".##..", "##...", "##...", "##..#", ".###."),
    2: ("#####", "#####", ".###.", "..#..", ".###."),
    3: ("##.##", "##.##", "##.##", "#####", "..#.."),
    4: (".....", ".#.#.", "#.#.#", ".#.#.", "#.#.#"),
    5: ("#...#", "#####", "#.#.#", "#####", ".#.#."),
    6: (".###.", "##.##", "#.#.#", "##.##", ".###."),
    7: (".....", ".###.", "##.##", ".###.", "....."),
    8: ("#.#.#", ".###.", "##.##", ".###.", "#.#.#"),
    9: (".##..", "...#.", "..#..", ".....", "..#.."),
    10: ("..#..", "#.#.#", ".###.", "#.#.#", "..#.."),
    11: ("..##.", "..#.#", "..#..", "###..", "###.."),
    12: ("..#..", ".###.", "#####", ".###.", "#...#"),
}


def ashlar(p, x0, y0, x1, y1, st, seed, tall=6, long=6):
    """Cut stones in courses, every one with a light upper edge and a dark lower one, no two quite the same."""
    for y in range(y0, y1 + 1):
        row = (y - y0) // tall
        dy = (y - y0) % tall
        for x in range(x0, x1 + 1):
            along = x - x0 + (row % 2) * (long // 2)
            dx = along % long
            who = hash2(along // long, row, seed)
            k = 2 + (1 if who > 0.72 else 0) - (1 if x > x1 - 2 else 0)
            if dy == tall - 1 or dx == long - 1 and x < x1:
                k = 0 if x > x0 else 1
            elif dy == 0:
                k += 1
            elif dx == 0 and x < x1 - 1:
                k += 1 if who > 0.3 else 0
            if x == x0:
                k = max(k, 3 if dy != tall - 1 else 1)
            p.set(x, y, st[max(0, min(4, k))])


def moulding(p, x0, x1, y, st, rows=(4, 3, 1)):
    for i, k in enumerate(rows):
        for x in range(x0, x1 + 1):
            c = st[k]
            p.set(x, y + i, c if x < x0 + (x1 - x0) * 0.72 else st[max(0, k - 1)])


def hour_gate(hour, opened, st, numeral, word):
    """An arch of twelve stones between two pillars, and over it a clock that knows only one hour."""
    p = Pix(60, 66)
    base, cx, spring = 63, 30, 30
    inner, outer = 17.4, 24.6
    # what lies behind: the dark, or the way on
    for y in range(12, base + 1):
        for x in range(cx - 18, cx + 18):
            dx, dy = x + 0.5 - cx, y + 0.5 - spring
            if dy < 0 and dx * dx + dy * dy > inner * inner or abs(dx) > inner:
                continue
            t = (y - 12) / (base - 12.0)
            if opened:
                d = abs(dx) / inner
                ray = 0.5 + 0.5 * math.sin(dx * 0.7 + dy * 0.16)
                a = 60 + 120 * (1 - d) ** 1.2 * (0.55 + 0.45 * t) + 26 * (ray > 0.72) * (1 - d)
                p.set(x, y, mix(rgba("ffb95c"), rgba("fff4cc"), max(0, 1 - d * 1.2))[:3] + (int(min(215, a)),))
            else:
                p.set(x, y, mix(rgba("0c0918"), rgba("1c1734"), t)[:3] + (225,))
    if not opened:
        for i in range(12):
            x, y = cx - 15 + int(hash2(i, hour, 31) * 31), 20 + int(hash2(i, hour, 32) * 38)
            if p.get(x, y)[3]:
                p.set(x, y, rgba("6d62a0") if i % 3 else rgba("d9d2ff"))
    # the wings of the gate
    if opened:
        for side in (-1, 1):
            for i in range(5):
                x = cx + side * (17 - i) - (1 if side > 0 else 0)
                top = spring - int(math.sqrt(max(0, inner ** 2 - (17 - i) ** 2)))
                for y in range(top, base):
                    p.set(x, y, IRON[(3 if side < 0 else 2) if i % 2 == 0 else 0])
                p.set(x, spring + 5, IRON[4 if side < 0 else 3])
                p.set(x, spring + 22, IRON[4 if side < 0 else 3])
    else:
        for i, x in enumerate(range(cx - 15, cx + 16, 5)):
            top = spring - int(math.sqrt(max(0, 13.6 ** 2 - (x - cx) ** 2))) if abs(x - cx) < 13 else spring - 3
            for y in range(top, base):
                p.set(x, y, IRON[3])
                p.set(x + 1, y, IRON[1])
            # a spear on top of each bar
            for (dx, dy, k) in ((0, -1, 4), (0, -2, 5), (-1, 0, 3), (1, 0, 2), (0, 0, 4), (0, -3, 4)):
                p.set(x + dx, top + dy, GOLD[min(4, k)] if hour in (8, 12) else IRON[k])
        for y in (spring + 4, spring + 22):
            for x in range(cx - 17, cx + 17):
                p.set(x, y, IRON[4 if (x - cx) % 5 else 5])
                p.set(x, y + 1, IRON[2])
                p.set(x, y + 2, IRON[0])
        # the lock is a small dial with a keyhole
        for y in range(spring + 6, spring + 21):
            for x in range(cx - 7, cx + 8):
                d = math.hypot(x - cx, y - spring - 13)
                if d < 6.4:
                    k = 3 - (x - cx + y - spring - 13) * 0.16
                    p.set(x, y, INK if d > 5.6 else st[int(max(1, min(4, round(k + 0.6))))] if d > 3.8 else darker(st[1], 0.35))
        for (dx, dy) in ((0, -1), (-1, 0), (0, 0), (1, 0), (0, 1), (0, 2)):
            p.set(cx + dx, spring + 12 + dy, GOLD[3 if dy < 1 else 2])
    # the stones of the arch, wedge by wedge
    for y in range(4, spring + 1):
        for x in range(2, 58):
            dx, dy = x + 0.5 - cx, y + 0.5 - spring
            r = math.hypot(dx, dy)
            if not inner <= r <= outer or dy > 0.6:
                continue
            a = math.degrees(math.atan2(-dy, dx)) / 180.0 * 11
            f = a % 1
            who = hash2(int(a), 3, hour)
            k = 2.2 - dx / outer * 0.9 + (0.6 if who > 0.6 else 0)
            if r > outer - 1.2:
                k += 1.2 if dx < 12 else 0.3
            elif r < inner + 1.2:
                k -= 1.2
            if f < 0.09 or f > 0.93:
                k = 0.4
            p.set(x, y, st[int(max(0, min(4, round(k))))])
    # pillars, their feet and their heads
    for x0 in (4, 47):
        ashlar(p, x0, spring + 1, x0 + 8, base - 5, st, hour * 3 + x0)
        moulding(p, x0 - 2, x0 + 10, base - 5, st, (4, 3, 2, 1, 1, 0))
        moulding(p, x0 - 2, x0 + 10, spring - 3, st, (4, 3, 2, 0))
        # its sign, cut into the stone
        for y, row in enumerate(SIGNS[hour]):
            for x, ch in enumerate(row):
                if ch == "#":
                    at = (x0 + 2 + x, spring + 11 + y)
                    p.set(at[0], at[1], GOLD[3 if y < 3 else 2] if opened else st[0])
                    if not opened:
                        p.set(at[0] + 1, at[1] + 1, st[4]) if p.get(at[0] + 1, at[1] + 1) != st[0] else None
        # a lamp on the shoulder of the arch
        lx = x0 + 4 + (-1 if x0 < cx else 1)
        for (dx, dy, c) in ((-2, 0, IRON[2]), (-1, 0, IRON[3]), (0, 0, IRON[3]), (1, 0, IRON[2]), (2, 0, IRON[1]), (-1, -5, IRON[3]), (0, -5, IRON[4]), (1, -5, IRON[2]), (0, -6, IRON[4])):
            p.set(lx + dx, spring - 5 + dy, c)
        for dy in range(-4, 0):
            for dx in (-1, 0, 1):
                hot = P.LANTERN[5 if dx == 0 and dy > -4 else 4 if dy > -3 else 3]
                p.set(lx + dx, spring - 5 + dy, hot if opened else (IRON[1] if dx else rgba("3c3a5e")))
        p.set(lx - 2, spring - 7, IRON[4])
        p.set(lx + 2, spring - 7, IRON[1])
        p.set(lx - 2, spring - 6, IRON[4])
        p.set(lx + 2, spring - 6, IRON[1])
        p.set(lx - 2, spring - 8, IRON[4])
        p.set(lx + 2, spring - 8, IRON[1])
    # the clock
    for y in range(0, 24):
        for x in range(cx - 13, cx + 13):
            dx, dy = x + 0.5 - cx, y + 0.5 - 11
            d = math.hypot(dx, dy)
            if d < 10.2:
                lit = -(dx + dy) / d if d > 0 else 0
                if d > 9.4:
                    c = st[1]
                elif d > 7.8:
                    c = st[int(max(1, min(4, round(2.8 + lit * 1.3))))]
                elif d > 7.1:
                    c = st[0]
                elif opened:
                    c = mix(P.LANTERN[3], P.LANTERN[1], min(1, d / 8.0 + (dx + dy) * 0.03))
                else:
                    c = mix(darker(st[1], 0.4), rgba("0e0a1c"), min(1, d / 9.0))
                p.set(x, y, c)
    for i in range(12):
        a = i * math.tau / 12 - math.pi / 2
        x, y = int(math.floor(cx + math.cos(a) * 8.7)), int(math.floor(11 + math.sin(a) * 8.7))
        p.set(x, y, GOLD[4] if i == hour % 12 else st[0])
    numeral(p, word, cx, 8, P.LANTERN[5] if opened else st[4])
    p.outline(INK)
    return p, cx, base


def great_cog(frame):
    """The big wheel of the mill: teeth outside, spokes inside, and it runs on an axle as thick as a leg.
    Eight pictures take it on by two teeth and one spoke, and that is where it began."""
    p = Pix(46, 46)
    cx, cy = 23, 21
    brass = ramp("3a2412", "6a4418", "a06c24", "d09a3a", "f2ca6a", "fff0b4")
    turn = frame * math.tau / 64
    for y in range(p.h):
        for x in range(p.w):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d, a = math.hypot(dx, dy), math.atan2(dy, dx) - turn
            tooth = (a * 16 / math.tau) % 1
            edge = 20.4 if 0.22 < tooth < 0.78 else 18.0
            if d > edge:
                continue
            lit = -(dx * 0.6 + dy * 0.8) / max(1, d)
            spoke = abs(((a * 8 / math.tau) + 0.5) % 1 - 0.5) * math.tau / 8 * d
            if d > 13.4:
                k = 2.4 + lit * 1.4
                if d > 17.4:
                    k += 0.5 * lit
                elif d > 16.6 or d < 14.2:
                    k -= 1.1
                elif abs(d - 15.4) < 0.9 and (a * 16 / math.tau) % 1 < 0.2:
                    k += 1.4  # a rivet
                c = brass[int(max(0, min(5, round(k))))]
            elif d < 5.2:
                k = 2.6 + lit * 1.8 - (1.4 if 3.4 < d < 4.2 else 0)
                c = brass[int(max(0, min(5, round(k))))]
            elif spoke < 1.7 and d < 14:
                k = 2.6 + (0.9 if lit > 0 else -0.4) - (0.8 if spoke > 1.0 else 0)
                c = P.WOOD[int(max(0, min(4, round(k))))]
            else:
                continue
            p.set(x, y, c)
    p.outline(INK)
    # the block it turns in
    q = Pix(46, 46)
    for y in range(cy + 2, 45):
        half = 3 + (y - cy) // 7 + (9 if y > 40 else 0)
        for x in range(cx - half, cx + half):
            k = 2.6 - (x - cx) / half * 1.2 + (1 if y == 41 else 0) - (1 if y == 44 else 0)
            q.set(x, y, P.STONE[int(max(0, min(5, round(k))))])
    q.outline(INK)
    p.paste(q, 0, 0)
    for y in range(cy - 2, cy + 3):
        for x in range(cx - 2, cx + 3):
            d = math.hypot(x - cx, y - cy)
            if d < 2.7:
                p.set(x, y, P.STONE[5 if d < 1 else 4 if x + y < cx + cy else 2])
    return p, cx, 44


def night_stall(frame, shape=0):
    """Velvet and gold, a lamp under the roof and things on the counter that should not be for sale."""
    p = Pix(36, 38)
    velvet = ramp("2e0f1e", "541a34", "7e2a4c", "a8446a", "d0708e")
    gold = ramp("8a5418", "c8842a", "f0b844", "ffdc7c", "fff2bc")
    wood = P.WOOD
    # posts, and the dark under the roof
    for y in range(12, 24):
        for x in range(4, 32):
            p.set(x, y, mix(rgba("1a1026"), rgba("3a2238"), (y - 12) / 12.0))
    for x in (4, 30):
        for y in range(10, 35):
            p.set(x, y, wood[3 if x == 4 else 2])
            p.set(x + 1, y, wood[1 if x == 4 else 0])
    # the counter: boards, a cloth over the edge
    for y in range(23, 34):
        for x in range(2, 34):
            seam = (x - 2) % 8 == 7
            k = 2.7 - (x - 2) / 32.0 * 1.0 - (1.2 if seam else 0) + (0.5 if (x - 2) % 8 == 0 else 0) - (0.8 if y > 31 else 0)
            p.set(x, y, wood[int(max(0, min(4, round(k))))])
    for x in range(1, 35):
        p.set(x, 22, wood[4 if x < 26 else 3])
        p.set(x, 23, wood[2])
        drop = 24 + (2 if (x // 3) % 2 else 3) + (x % 3 == 1)
        for y in range(24, drop):
            p.set(x, y, velvet[3 if y == 24 else 2])
        p.set(x, drop, gold[2 if x % 3 == 1 else 1])
    # the goods
    wares = (((6, ("g.", "gg", "GG"), {"g": rgba("8fe0c0"), "G": rgba("3a9c86")}), (10, (".w.", "wow", "www"), {"w": rgba("f0ead8"), "o": INK}), (22, ("r.r", "rRr", ".r."), {"r": P.RED[3], "R": P.RED[5]}),
               (26, ("vv.", "vVv", "vvv"), {"v": P.VIOLET[3], "V": P.VIOLET[5]})),
              ((6, (".b.", "bBb", "bbb"), {"b": rgba("4a78c0"), "B": rgba("bcdcff")}), (10, ("yy", "yY"), {"y": gold[2], "Y": gold[4]}), (22, ("p", "P", "P"), {"p": rgba("ffe8a8"), "P": rgba("e8dcc4")}),
               (25, ("ttt", "tTt"), {"t": P.TEAL[2], "T": P.TEAL[4]})))[shape]
    for (x, rows, look) in wares:
        p.grid(rows, look, x, 22 - len(rows))
    # the lamp
    p.vline(18, 12, 14, IRON[3])
    p.grid(("sss", "yYy", "YWY", "yYy", "sss"), {"s": IRON[3], "y": P.LANTERN[3], "Y": P.LANTERN[4], "W": P.LANTERN[5] if frame else P.WHITE}, 17, 15)
    for (dx, dy) in ((-2, 2), (4, 2), (1, 6)) if frame else ((-2, 3), (4, 1), (1, 6)):
        p.set(17 + dx, 15 + dy, P.LANTERN[2])
    # the roof: stripes that get darker toward the back, scallops along the edge
    for y in range(2, 13):
        lean = (12 - y) // 3
        for x in range(1 + lean, 35 - lean):
            stripe = ((x - 18) * 12 // (12 - (12 - y) // 4) + 60) // 5 % 2
            r = velvet if stripe else gold
            k = 2.2 + (y - 2) / 10.0 * 1.0 - (0.5 if x > 26 else 0)
            p.set(x, y, r[int(max(0, min(4, round(k))))])
    for x in range(1, 35):
        s = (x - 1) % 5
        stripe = ((x - 18) + 60) // 5 % 2
        r = velvet if stripe else gold
        for y in range(13, 13 + (2 if s in (0, 4) else 3)):
            p.set(x, y, r[2 if y == 13 else 1])
    for x in range(5, 31):
        p.set(x, 1, wood[3])
    p.outline(INK)
    return p, 18, 35


def sleeper(kind):
    """Somebody lying in the shallows with the water up to their ears, as comfortable as anything."""
    p = Pix(34, 18)
    skin = (ramp("a8685a", "e0a88c", "ffd2b4"), ramp("6a3c38", "a56a50", "c98c6a"), ramp("b87e78", "f0c0a8", "ffe2cc"))[kind]
    hair = (ramp("3e2020", "6e3a28", "9c5a38"), ramp("17121f", "2c2433", "4a3e54"), ramp("8f8ba0", "c4c0cf", "eeecf4"))[kind]
    coat = (ramp("27416a", "3f679a", "6b9acb"), ramp("5a2036", "93384a", "c85e62"), ramp("2e4e3c", "4d7a50", "80aa68"))[kind]
    sock = (ramp("7a3a3a", "b85a50"), ramp("3a4a7a", "5c78b0"), ramp("7a5a2a", "bc9040"))[kind]
    # the water they lie in, clear at the edge, and rings going out from them
    for y in range(p.h):
        for x in range(p.w):
            d = math.hypot((x + 0.5 - 17) / 16.6, (y + 0.5 - 10.5) / 6.6)
            if d < 1:
                p.set(x, y, rgba("1f4a5c", int(150 - 70 * d)))
            if 0.9 < d < 1.0 and (x + y * 3) % 7 < 5 or 0.68 < d < 0.75 and (x * 2 + y) % 9 < 4:
                p.set(x, y, rgba("a6e0dc", 170))
    rows = ("....hhhh..........................",
            "...hHHHHh...........ccc.......ss..",
            "..hHHffffh........ccCCCc.....sSSs.",
            "..hHfFFFFfh.....ccCCCCCcc.ss.sSSs.",
            ".hHhfkkFkkfh...cCCCCffCCcsSSsSSs..",
            ".hHhfFFFFFfh..cCCCfFFFfCCcSSssss..",
            ".hhHfpFmFpfh.cCCCCCfffCCCccss.....",
            "..hhhffFFffhccccCCCCCCCcccc.......",
            "...hhhffffhh..ccccccccccc.........")
    look = {"h": hair[0], "H": hair[1], "f": skin[1], "F": skin[2], "k": mix(skin[0], INK, 0.55), "p": mix(skin[1], rgba("f07a80"), 0.5), "m": mix(skin[0], rgba("8a2a3a"), 0.5),
            "c": coat[0], "C": coat[1], "s": sock[0], "S": sock[1]}
    p.grid(rows, look, 0, 2)
    # light on the hair, the round of the tummy and the toes
    for (x, y, c) in ((5, 3, hair[2]), (6, 3, hair[2]), (4, 4, hair[2]), (19, 4, coat[2]), (20, 4, coat[2]), (18, 5, coat[2]), (16, 6, coat[2]), (30, 4, lighter(sock[1], 0.4)), (27, 6, lighter(sock[1], 0.4))):
        p.set(x, y, c)
    # the water comes up over the lower half and takes its colour along
    for y in range(9, 12):
        for x in range(p.w):
            c = p.get(x, y)
            if c[3] == 255:
                p.p[x, y] = mix(c, rgba("2f7286"), 0.3 + 0.18 * (y - 9))
    for x in range(1, 32):
        if (x * 5) % 11 < 7:
            p.set(x, 11, rgba("bfeee8", 200))
    return p, 17, 15


def snowman(shape):
    """Coal, a carrot and somebody's second best scarf."""
    c = Clay(24, 30)
    snow = ramp("6f8fc0", "9cbbe0", "cbe0f4", "eef6ff", "ffffff")
    c.ball(12, 22.6, 7.4, 6.2, snow, mid=2.6, gain=2.2)
    if shape == 0:
        c.ball(12, 12.6, 5.4, 5.0, snow, z=6, mid=2.8, gain=2.2)
    else:
        c.ball(12, 14.4, 5.6, 4.8, snow, z=6, mid=2.8, gain=2.2)
    p = c.done(outline=None)
    hy = 12 if shape == 0 else 14
    twig = P.WOOD
    for (x0, y0, x1, y1) in ((5, 21, 1, 17), (2, 18, 0, 19), (18, 21, 22, 16), (21, 17, 23, 18)):
        p.line(x0, y0, x1, y1, twig[1 if x0 > 12 else 2])
    p.set(9, hy, INK)
    p.set(9, hy - 1, INK)
    p.set(14, hy, INK)
    p.set(14, hy - 1, INK)
    for (dx, k) in ((0, 4), (1, 4), (2, 3), (3, 2)):
        p.set(11 + dx, hy + 1, P.EMBER[k + 1 if k < 4 else 5])
    p.set(11, hy + 2, P.EMBER[3])
    for (x, y) in ((9, hy + 3), (10, hy + 4), (12, hy + 4), (13, hy + 3)):
        p.set(x, y, rgba("35304a"))
    scarf = (ramp("731d33", "b8323f", "e8645a"), ramp("16585a", "2b9a8c", "7be0cc"))[shape]
    y = hy + 5
    for x in range(7, 18):
        p.set(x, y, scarf[1 if (x // 2) % 2 else 2])
        p.set(x, y + 1, scarf[0 if (x // 2) % 2 else 1])
    for k in range(5):
        p.set(15, y + 1 + k, scarf[1 if k % 2 else 2])
        p.set(16, y + 1 + k, scarf[0 if k % 2 else 1])
    for yy in (y + 4, y + 7):
        p.set(11, yy, INK)
        p.set(12, yy, rgba("4a4560"))
    if shape == 0:
        hat = ramp("171226", "2b2440", "4a4166")
        for (yy, x0, x1) in ((8, 6, 17), (7, 6, 17), (6, 8, 15), (5, 8, 15), (4, 8, 15), (3, 8, 15), (2, 8, 15)):
            for x in range(x0, x1 + 1):
                k = 2 if x < x0 + 2 else 1 if x < x1 - 2 else 0
                p.set(x, yy, scarf[1 if x < 13 else 0] if yy == 6 else hat[k if yy != 8 else 0])
        p.set(9, 5, P.LEAF[4])
        p.set(10, 5, P.RED[4])
    else:
        pail = ramp("4c5670", "7d8aa6", "b4c0d4", "e6edf6")
        for yy in range(3, 10):
            half = 3.4 + (yy - 3) * 0.32
            for x in range(int(round(12 - half)), int(round(12 + half))):
                d = (x + 0.5 - 12) / half
                p.set(x, yy, pail[3 if d < -0.4 else 2 if d < 0.1 else 1 if d < 0.6 else 0] if yy not in (4, 9) else pail[0 if d > 0 else 1])
        p.line(7, 9, 9, 11, pail[1])
        p.line(17, 9, 16, 11, pail[0])
    p.outline(INK)
    return p, 12, 29


def shapes():
    out = {"snowman": snowman(0), "snowman~1": snowman(1)}
    for i, n in enumerate("abc"):
        out["sleeper_" + n] = sleeper(i)
    return out
