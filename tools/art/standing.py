"""The SkyBlock page: a lantern for every standing, from a candle end in a jar to a star behind glass,
and little pictures for the skills, the slayers and the ways down and up.
"""
import math

from px import Pix, darker, lighter, mix, rgba
import palette as P

INK = P.INK
W = rgba("ffffff")

LW, LH = 34, 46


def ramp(*cols):
    return [rgba(c) for c in cols]


IRON = ramp("2b2738", "46415a", "6d6883", "9c98b0", "cfcddc")
TIN = ramp("3b4150", "5b6475", "8691a1", "b5bfcb", "e6edf3")
BRASS = ramp("5a3710", "8c5a18", "c48a2a", "ecbf4e", "fff0a8")
COPPER = ramp("4a2114", "7d3a20", "b4603a", "de9160", "f8c9a0")
SILVER = ramp("3d4160", "666d92", "98a2c4", "ccd5ea", "ffffff")
STARLIT = ramp("2a2363", "4a3f9c", "7a6fd4", "b0a8f4", "ecebff")


def shade(r, x, lo, hi):
    """A colour from a ramp for something round: lit from the upper left, dark at the right edge."""
    t = (x - lo) / max(1, hi - lo)
    k = 0.35 + 1.0 * math.sin(max(0, min(1, t * 0.9 + 0.12)) * math.pi) - 0.55 * t
    return r[max(0, min(len(r) - 1, int(k * (len(r) - 0.6))))]


def slab(p, cx, y, half, h, r):
    """A round plate seen from the side."""
    for yy in range(y, y + h):
        for x in range(cx - half, cx + half + 1):
            c = shade(r, x, cx - half, cx + half)
            if yy == y and h > 1:
                c = lighter(c, 0.25)
            elif yy == y + h - 1 and h > 1:
                c = darker(c, 0.3)
            p.set(x, yy, c)


def cone(p, cx, y0, y1, h0, h1, r):
    """A roof or a foot: from half width h0 at y0 to h1 at y1."""
    for y in range(y0, y1 + 1):
        t = (y - y0) / max(1, y1 - y0)
        h = h0 + (h1 - h0) * t
        lo, hi = int(round(cx - h)), int(round(cx + h))
        for x in range(lo, hi + 1):
            c = shade(r, x, lo, hi)
            if y == y1:
                c = darker(c, 0.25)
            p.set(x, y, c)


def flame(p, cx, base, tall, wide, core=P.LANTERN, hot=W):
    """A candle flame with its foot at base."""
    for y in range(base - tall, base + 1):
        t = (base - y) / tall
        half = wide * (math.sin(min(1, (1 - t) * 0.86 + 0.02) * math.pi * 0.78) ** 0.8) * (0.55 + 0.45 * (1 - t))
        for x in range(int(cx - half - 1), int(cx + half + 2)):
            d = abs(x + 0.5 - cx - 0.5) / max(0.5, half)
            if d <= 1.02:
                k = d * 0.8 + t * 0.45
                p.set(x, y, hot if k < 0.34 else core[5] if k < 0.55 else core[4] if k < 0.85 else core[3])


def glass(p, x0, x1, y0, y1, deep, bright, lit):
    """What is behind the glass: warm in the middle where the light is, darker toward the edges."""
    cx, cy = (x0 + x1) / 2, y0 + (y1 - y0) * 0.55
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            d = math.hypot((x - cx) / max(1, (x1 - x0) / 2 + 0.6), (y - cy) / max(1, (y1 - y0) / 2 + 0.6))
            k = max(0.0, min(1.0, (1 - d) * lit + 0.12))
            q = round(k * 6) / 6
            p.set(x, y, mix(deep, bright, q))


def ring(p, cx, y, r):
    for a in range(24):
        t = a * math.tau / 24
        x, yy = int(round(cx + math.cos(t) * 3.2)), int(round(y + math.sin(t) * 3.2))
        p.set(x, yy, r[3] if math.sin(t + 0.8) < 0 else r[1])


def spark(p, x, y, c, faint=None):
    p.set(x, y, c)
    if faint:
        for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            p.set(x + dx, y + dy, faint)


def newcomer():
    """A candle end in a jam jar with a bit of string."""
    p = Pix(LW, LH)
    cx = 17
    string = ramp("7a5a34", "a8824e", "cfae78")
    for i in range(11):
        t = i / 10
        y = 18 - math.sin(t * math.pi) * 9
        p.set(int(round(10 + 14 * t)), int(round(y)), string[1 if i % 2 else 2])
    glass(p, 9, 25, 21, 41, rgba("33405e"), rgba("d99a4a"), 0.85)
    # the wax, uneven at the top
    for x in range(13, 22):
        top = 34 + (x in (13, 21)) - (x in (16, 17))
        for y in range(top, 42):
            p.set(x, y, mix(rgba("e8dcc0"), rgba("a89474"), (x - 13) / 9))
    p.vline(17, 31, 33, rgba("3a2a20"))
    flame(p, 17, 31, 6, 2.2)
    # the jar's shoulders, lip and shine
    for y in range(20, 43):
        for x in (8, 26):
            p.set(x, y, rgba("8fb0c8") if x == 8 else rgba("55708c"))
    p.hline(9, 25, 42, rgba("6f8fa8"))
    p.hline(10, 24, 19, rgba("8fb0c8"))
    p.hline(9, 25, 18, rgba("b8d4e4"))
    p.hline(9, 25, 17, rgba("6f8fa8"))
    p.vline(10, 22, 33, rgba("dff0f8", 170))
    p.vline(11, 23, 26, rgba("dff0f8", 110))
    p.vline(24, 28, 39, rgba("dff0f8", 70))
    p.hline(8, 26, 20, string[1])
    p.hline(8, 26, 21, string[0])
    return p


def wayfarer():
    """A dented tin lantern for the road."""
    p = Pix(LW, LH)
    cx = 17
    ring(p, cx, 5, TIN)
    cone(p, cx, 8, 14, 2, 9, TIN)
    slab(p, cx, 15, 10, 2, TIN)
    glass(p, 9, 25, 17, 36, rgba("3a2432"), rgba("f2a83c"), 0.95)
    flame(p, 17, 33, 10, 3)
    p.hline(14, 20, 35, TIN[2])
    p.hline(14, 20, 36, TIN[1])
    for x in (8, 26):
        p.vline(x, 17, 36, TIN[3] if x == 8 else TIN[1])
    # the guard: two wires around the glass
    for y in (22, 30):
        for x in range(8, 27):
            p.set(x, y, shade(TIN, x, 8, 26))
    slab(p, cx, 37, 10, 3, TIN)
    slab(p, cx, 40, 8, 2, TIN)
    # one dent
    p.set(12, 12, TIN[1])
    p.set(13, 12, TIN[4])
    return p


def seasoned():
    """Brass, polished often, with four panes."""
    p = Pix(LW, LH)
    cx = 17
    ring(p, cx, 4, BRASS)
    slab(p, cx, 7, 2, 2, BRASS)
    cone(p, cx, 9, 15, 3, 11, BRASS)
    slab(p, cx, 16, 12, 2, BRASS)
    glass(p, 7, 27, 18, 36, rgba("43202c"), rgba("ffc24a"), 1.0)
    flame(p, 17, 34, 13, 3.6)
    for x in (6, 28):
        p.vline(x, 18, 36, BRASS[3] if x == 6 else BRASS[1])
    for x in (11, 23):
        p.vline(x, 18, 36, BRASS[2] if x == 11 else BRASS[1])
    p.hline(7, 27, 27, BRASS[1])
    p.hline(7, 16, 26, BRASS[3])
    slab(p, cx, 37, 12, 2, BRASS)
    cone(p, cx, 39, 42, 9, 11, BRASS)
    return p


def veteran():
    """Copper and brass with a chimney and a turned foot."""
    p = Pix(LW, LH)
    cx = 17
    ring(p, cx, 3, BRASS)
    slab(p, cx, 6, 3, 3, COPPER)
    slab(p, cx, 9, 5, 1, BRASS)
    cone(p, cx, 10, 15, 5, 12, COPPER)
    slab(p, cx, 16, 13, 2, BRASS)
    # the glass bulges
    for y in range(18, 36):
        t = (y - 18) / 17
        half = 9 + 3 * math.sin(t * math.pi)
        lo, hi = int(round(cx - half)), int(round(cx + half))
        for x in range(lo, hi + 1):
            d = math.hypot((x - cx) / (half + 0.6), (y - 28) / 10.5)
            k = max(0.0, min(1.0, 1.15 - d))
            p.set(x, y, mix(rgba("4a1c30"), rgba("ffcf5a"), round(k * 7) / 7))
        p.set(lo, y, mix(p.get(lo, y), W, 0.35))
        p.set(hi, y, darker(p.get(hi, y), 0.35))
    flame(p, 17, 34, 14, 4.2)
    # ribs that follow the glass
    for y in range(18, 36):
        t = (y - 18) / 17
        half = 9 + 3 * math.sin(t * math.pi)
        p.set(int(round(cx - half * 0.56)), y, BRASS[3])
        p.set(int(round(cx + half * 0.56)), y, BRASS[1])
    p.vline(8, 23, 28, rgba("fff6d2", 150))
    slab(p, cx, 36, 11, 2, BRASS)
    cone(p, cx, 38, 40, 6, 5, COPPER)
    slab(p, cx, 41, 9, 2, COPPER)
    slab(p, cx, 43, 11, 1, BRASS)
    return p


def master():
    """Silver and violet, with little wings on the roof and a flame that burns blue at its heart."""
    p = Pix(LW, LH)
    cx = 17
    ring(p, cx, 3, SILVER)
    slab(p, cx, 6, 2, 2, SILVER)
    cone(p, cx, 8, 11, 3, 6, STARLIT)
    cone(p, cx, 12, 16, 7, 13, STARLIT)
    # little wings, three feathers each
    for (sx, side) in ((2, 1), (32, -1)):
        for (row, x0, long) in ((8, 0, 2), (9, 0, 3), (10, 0, 5), (11, 1, 5), (12, 1, 6), (13, 3, 5), (14, 4, 4), (15, 6, 3)):
            for i in range(long):
                x = sx + side * (x0 + i)
                p.set(x, row, SILVER[4] if i == 0 else SILVER[3] if row % 2 == 0 else SILVER[2])
    slab(p, cx, 17, 13, 2, SILVER)
    glass(p, 6, 28, 19, 35, rgba("241a52"), rgba("9fd0ff"), 1.05)
    blue = ramp("1c2f7a", "2d56b8", "4b8ce6", "7fc0ff", "bfe6ff", "f0fbff")
    flame(p, 17, 34, 14, 4.4, core=blue)
    # pointed arches between the panes
    for x in (5, 29):
        p.vline(x, 19, 35, SILVER[3] if x == 5 else SILVER[1])
    for (a, b) in ((6, 16), (18, 28)):
        m = (a + b) // 2
        for i in range(6):
            p.set(a + i, 24 - i, SILVER[2])
            p.set(b - i, 24 - i, SILVER[2])
    p.vline(17, 19, 22, SILVER[2])
    slab(p, cx, 36, 13, 2, SILVER)
    cone(p, cx, 38, 41, 11, 7, STARLIT)
    slab(p, cx, 42, 10, 2, SILVER)
    for (x, y) in ((8, 14), (26, 14), (17, 10)):
        spark(p, x, y, W)
    return p


def legend():
    """Gold, with a star inside instead of a flame."""
    p = Pix(LW, LH)
    cx = 17
    gold = ramp("7a4a10", "b87c1c", "eab536", "ffe47a", "fffbe0")
    ring(p, cx, 3, gold)
    # a crown for a roof
    cone(p, cx, 9, 12, 8, 11, gold)
    for (x, top) in ((8, 5), (13, 6), (17, 7), (21, 6), (26, 5)):
        for y in range(top, 10):
            half = (y - top) * 0.5
            for xx in range(int(round(x - half)), int(round(x + half)) + 1):
                p.set(xx, y, gold[3] if xx <= x else gold[2])
        p.set(x, top, rgba("ff8aa0") if x in (8, 26) else rgba("8fe8ff") if x != 17 else W)
    slab(p, cx, 13, 13, 2, gold)
    # night behind the glass, and the star that lights it
    for y in range(15, 37):
        t = (y - 15) / 21
        half = 10.5 + 2.2 * math.sin(t * math.pi)
        lo, hi = int(round(cx - half)), int(round(cx + half))
        for x in range(lo, hi + 1):
            d = math.hypot((x - cx) / (half + 0.4), (y - 26) / 11.5)
            k = max(0.0, min(1.0, 1.1 - d))
            p.set(x, y, mix(rgba("1d1650"), rgba("ffd86a"), round(k * k * 7) / 7))
        p.set(lo, y, gold[3])
        p.set(hi, y, gold[1])
    star = []
    for i in range(10):
        a = -math.pi / 2 + i * math.pi / 5
        rr = 8.6 if i % 2 == 0 else 3.6
        star.append((cx + 0.5 + math.cos(a) * rr, 26.5 + math.sin(a) * rr))
    from px import poly
    poly(p, star, rgba("ffe98a"))
    inner = [((x - cx - 0.5) * 0.62 + cx + 0.5, (y - 26.5) * 0.62 + 26.5) for (x, y) in star]
    poly(p, inner, rgba("fffbe0"))
    p.set(17, 25, W)
    p.set(17, 26, W)
    for (x, y) in ((9, 20), (25, 19), (10, 33), (25, 32)):
        spark(p, x, y, rgba("dfe6ff"))
    slab(p, cx, 37, 13, 2, gold)
    cone(p, cx, 39, 41, 10, 7, gold)
    slab(p, cx, 42, 11, 2, gold)
    return p


STANDINGS = (newcomer, wayfarer, seasoned, veteran, master, legend)

# --- little pictures ---------------------------------------------------------------------------------

ICONS = {
    # an ear of wheat
    "farming": ["......yy..", ".....yYYy.", "...yy.yYy.", "..yYYy.y..", "...yYyyy..", ".yy.yYy...", "yYYyyyy...", ".yYyyg....", "..yygy....", "...g......"],
    # a pickaxe
    "mining": ["..sssss...", ".sSSSSSs..", "sSs..ssSs.", "ss....wsSs", ".....wWsSs", "....wW..ss", "...wW...ss", "..wW......", ".wW.......", "wW........"],
    # a sword
    "combat": [".......sSS", "......sSSs", ".....sSSs.", "....sSSs..", "...sSSs...", "g.sSSs....", "ggSSs.....", ".ggs......", ".wgg......", "w...g....."],
    # a sapling
    "foraging": ["..gg..gg..", ".gGGggGGg.", ".gGGgGGGg.", "..ggwgGg..", "....w.g...", ".gg.w.....", ".gGgw.....", "..gww.....", "....w.....", "..nnnnn..."],
    # a fish
    "fishing": ["..........", "...bbbb..b", ".bbBBBbbbb", "bkBBBBBBbB", "bBBBBBBbbB", "bBBBBBBbbB", ".bbBBBbbbb", "...bbbb..b", ".....b....", ".........."],
    # an open book with a light over it
    "enchanting": ["....vv....", "...vVVv...", "....vv....", "..........", "rpp....ppr", "rpPppppPpr", "rpPPppPPpr", "rpPPppPPpr", "rrpPppPprr", "..rrrrrr.."],
    # a flask
    "alchemy": ["...nnnn...", "....ss....", "....ss....", "...s..s...", "..s....s..", "..svvvvs..", ".svVVvvvs.", ".svVvvvvs.", ".svvvvvvs.", "..ssssss.."],
    # a paw
    "taming": ["..pp..pp..", ".pPp.pPp..", ".ppp.ppp..", "p.p...p.pp", "pp.ppp.ppp", "p.pPPPp.p.", ".pPPPPPp..", ".pPPPPPp..", ".ppPpPpp..", "..pp.pp..."],
    # a hammer
    "carpentry": ["..ssssss..", ".sSSSSSSs.", ".sSSSSSSss", "..sssSsss.", "....wW....", "....wW....", "....wW....", "....wW....", "....wW....", "....ww...."],
    # a bow with an arrow on the string
    "hunting": ["..www.....", ".w..ww..kk", ".w....wkSk", ".w.....kk.", "ww....sww.", "w....s..w.", "w...s...ww", "w.ss.....w", "lRs......w", "lllllllll."],
    # a hand out of the ground
    "zombie": ["..g.g.....", "..g.g.g...", ".ggGgGg...", "g.gGGGg...", "ggGGGGg...", ".gGGGg....", "..gGGg....", "..gGGg....", ".nnggnnn..", "nnnnnnnnnn"],
    "spider": ["k..k..k..k", ".k.kkkk.k.", "..kKKKKk..", "kkKrKKrKkk", "..KKKKKK..", ".kKrKKrKk.", "k.kKKKKk.k", "k..kkkk..k", ".k.k..k.k.", ".........."],
    # a howling head
    "wolf": ["........s.", "......sSs.", ".....sSSs.", "s...sSSSs.", "ss.sSkSSs.", ".sSSSSSs..", "..kSSSSs..", ".sssSSSss.", "...sSSSSs.", "..sSSSSSSs"],
    # an eye in the dark
    "enderman": ["..........", "...vvvv...", ".vvVVVVvv.", "vVVVkkVVVv", "vVVkkKkVVv", "vVVkkkkVVv", "vVVVkkVVVv", ".vvVVVVvv.", "...vvvv...", ".........."],
    # a rod on fire
    "blaze": ["....o.....", "...oo.....", "...oOo.o..", "..oOOo.oo.", "..oOYOoOo.", ".oOYYYOOo.", ".oOYWYYOo.", ".oOYWWYOo.", "..oOYYOo..", "...oooo..."],
    # two fangs
    "vampire": ["..........", "rrrrrrrrrr", "rRRRRRRRRr", ".rWWrrWWr.", "..WW..WW..", "..WW..WW..", "...W..W...", "...W..W...", "......d...", "......d..."],
    # a skull
    "catacombs": ["...ssss...", ".ssSSSSss.", ".sSSSSSSs.", "sSSSSSSSSs", "sSkkSSkkSs", "sSkrSSkrSs", ".sSSkkSSs.", "..sSSSSs..", "..sSsSsS..", "...s.s.s.."],
    # a mountain with a heart
    "mountain": ["....WW....", "...WWWWs..", "...WsWss..", "..sssSsss.", ".ssrrsrrss", ".ssRrrrrss", "sssrrrrrss", "ssssrrrsss", "sssssrssss", "ssssssssss"],
    # a leaf with a heart
    "forest": ["......ggg.", "....ggGGg.", "...gGGGGg.", "..gGrGrGg.", ".gGGrrrGg.", ".gGGGrGg..", ".gGGGGGg..", ".wgGGgg...", "w.ggg.....", ".........."],
    # a ring with a stone
    "power": ["...vvvv...", "..vVWVVv..", "..vVVVVv..", "...vvvv...", "..yy..yy..", ".yy....yy.", ".y......y.", ".yy....yy.", "..yYYYyy..", "...yyyy..."],
}
SKILLS = ("farming", "mining", "combat", "foraging", "fishing", "enchanting", "alchemy", "taming", "carpentry", "hunting")
SLAYERS = ("zombie", "spider", "wolf", "enderman", "blaze", "vampire")
WAYS = ("catacombs", "mountain", "forest", "power")


def icon(name):
    pal = {"y": P.GOLD[2], "Y": P.GOLD[4], "g": P.LEAF[3], "G": P.LEAF[5], "s": P.STONE[3], "S": P.STONE[5], "w": P.WOOD[2], "W": P.WOOD[4],
           "n": P.EARTH[2], "b": P.WATER[3], "B": P.WATER[4], "k": INK, "K": rgba("3a3150"), "v": P.VIOLET[3], "V": P.VIOLET[5],
           "r": P.RED[2], "R": P.RED[4], "p": P.EARTH[3], "P": P.EARTH[5], "l": P.SILK[2], "o": P.EMBER[3], "O": P.EMBER[4], "d": P.RED[3]}
    if name == "enchanting":
        pal.update({"p": P.BONE[3], "P": P.BONE[4], "r": P.RED[2]})
    elif name == "combat":
        pal.update({"g": P.GOLD[2]})
    elif name == "blaze":
        pal.update({"Y": P.LANTERN[4], "W": W})
    elif name in ("vampire", "mountain", "power"):
        pal.update({"W": W})
    elif name == "zombie":
        pal.update({"g": P.MOSS[2], "G": P.MOSS[4]})
    elif name == "enderman":
        pal.update({"K": W})
    elif name == "spider":
        pal.update({"k": rgba("5a4a72"), "K": rgba("3a2f52"), "r": P.RED[4]})
    elif name == "catacombs":
        pal.update({"k": rgba("1b1426"), "S": P.BONE[4], "s": P.BONE[3], "r": P.RED[3]})
    if name == "forest":
        pal.update({"r": P.RED[4]})
    elif name == "mountain":
        pal.update({"s": P.STONE[2], "S": P.STONE[3], "r": P.RED[3], "R": P.RED[5]})
    elif name == "hunting":
        pal.update({"k": P.STONE[4], "s": P.WOOD[4], "l": P.SILK[3], "R": P.RED[4], "w": P.WOOD[3]})
    p = Pix(12, 12)
    p.grid(ICONS[name], pal, 1, 1)
    p.outline(INK)
    return p


def build(sprites):
    for i, make in enumerate(STANDINGS):
        p = make()
        p.outline(INK)
        sprites["sky.standing.%d" % i] = (p.img, LW // 2, LH - 1)
    for name in ICONS:
        kind = "skill" if name in SKILLS else "slayer" if name in SLAYERS else "way"
        sprites["sky.%s.%s" % (kind, name)] = (icon(name).img, 0, 0)


def preview(path):
    from PIL import Image
    sheet = Image.new("RGBA", (6 * (LW + 4) + 4, LH + 8 + 2 * 16), (38, 29, 58, 255))
    for i, make in enumerate(STANDINGS):
        p = make()
        p.outline(INK)
        sheet.alpha_composite(p.img, (4 + i * (LW + 4), 4))
    x, y = 4, LH + 8
    for i, name in enumerate(ICONS):
        sheet.alpha_composite(icon(name).img, (x, y))
        x += 15
        if x > sheet.size[0] - 14:
            x, y = 4, y + 15
    sheet.resize((sheet.size[0] * 6, sheet.size[1] * 6), Image.NEAREST).save(path)


if __name__ == "__main__":
    preview("/tmp/standing_preview.png")
