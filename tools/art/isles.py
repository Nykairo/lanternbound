"""Art for the things that follow the sky: the town crier and the mayor's stand-ins, the festival
dressing, lucky chests, the new keepsakes and charms, and a few small effects.

Same rules as everything else here: the 16x24 people and 40x40 portraits come from people.py
with a few new hats and props of their own, props are seen from the top-left in 3/4 view and
anchored at their feet, item icons are 16x16, and everything is outlined in ink.
"""
import math

from px import Pix, rgba, mix, darker, lighter
import palette as P
import people
from people import INK

W = P.WHITE


def ramp(*hexes):
    return [rgba(h) for h in hexes]


def done(p):
    p.outline(INK)
    return p


def blob(p, cx, cy, rx, ry, colours):
    """An ellipse lit from the top left."""
    n = len(colours)
    for y in range(int(cy - ry - 1), int(cy + ry + 2)):
        for x in range(int(cx - rx - 1), int(cx + rx + 2)):
            dx = (x + 0.5 - cx) / max(rx, 0.1)
            dy = (y + 0.5 - cy) / max(ry, 0.1)
            d = dx * dx + dy * dy
            if d <= 1:
                light = 0.62 - dx * 0.3 - dy * 0.4 - (0.2 if d > 0.7 else 0)
                p.set(x, y, colours[int(max(0, min(n - 1, light * n)))])


def sparkle(p, x, y, r, c, core=W):
    for k in range(1, r + 1):
        for (dx, dy) in ((k, 0), (-k, 0), (0, k), (0, -k)):
            p.set(x + dx, y + dy, c)
    p.set(x, y, core)


PUMPKIN = ramp("6a1f10", "a3410f", "d9661a", "f5862a", "ffb04a")
GOLDEN = ramp("6b4612", "a06d1a", "d19b2c", "f2cb52", "fff0a3")
NAVY = rgba("1c2a4a")
PARTY = [P.RED[3], P.LANTERN[4], P.TEAL[3], P.VIOLET[4], P.GRASS[4]]

# --- people -------------------------------------------------------------------------------------

LOOKS = {
    # the town crier: crimson coat, a gold chain of office, three corners to the hat and a bell to ring
    "crier": dict(skin="fair", hair=rgba("e8e6ee"), clothes=rgba("a32b3b"), legs=rgba("2a2440"),
                  extra=["tricorn", "handbell", "chain"], hairstyle="short", age=1),
    # for Aatrox: a hunter in old leathers, a hood up and a bow on the back
    "vask": dict(skin="tan", hair=rgba("2a1a16"), clothes=rgba("5d3527"), legs=rgba("2a2228"),
                 extra=["hood", "warpaint", "bow", "beard_short"], hairstyle="hood"),
    # for Cole: a dwarf from Anvilheart with a lamp on his hat and a pick on his shoulder
    "hobb": dict(skin="brown", hair=rgba("c78f55"), clothes=rgba("5a4a40"), legs=rgba("3a2a24"),
                 extra=["hardhat", "beard_long", "pickaxe"], hairstyle="bald", dwarf=True),
    # for Diana: a beast keeper in green and gold with a griffin feather in her hair
    "briar": dict(skin="fair", hair=rgba("d9481a"), clothes=rgba("357141"), legs=rgba("3a2a24"),
                  extra=["feather", "satchel", "freckles"], hairstyle="long"),
    # for Diaz: violet silk, a monocle and a very good chain
    "ledger": dict(skin="pale", hair=rgba("1b1426"), clothes=rgba("3a2560"), legs=rgba("1c1a24"),
                   extra=["monocle", "chain"], hairstyle="bun"),
    # for Finnegan: straw hat, overalls and a pitchfork
    "gus": dict(skin="tan", hair=rgba("a2683e"), clothes=rgba("4f6a9a"), legs=rgba("5a3428"),
                extra=["strawhat", "beard", "pitchfork"], hairstyle="short"),
    # for Foxy: party hat, orange stripes, never still
    "twirl": dict(skin="fair", hair=rgba("e486ad"), clothes=rgba("e08a22"), legs=rgba("573585"),
                  extra=["partyhat", "scarf", "freckles"], hairstyle="spiky"),
    # for Marina: a captain's cap, a navy coat and a rod over the shoulder
    "kelp": dict(skin="tan", hair=rgba("e8e6ee"), clothes=rgba("1c4471"), legs=rgba("22243f"),
                 extra=["captain", "beard", "rod"], hairstyle="short", age=1),
    # for Paul: a delver's helmet with a candle stuck on it
    "dunn": dict(skin="brown", hair=rgba("2a1a16"), clothes=rgba("47445f"), legs=rgba("2a2228"),
                 extra=["candlehelm", "scarf", "moustache"], hairstyle="short"),
    # for Derpy: a propeller beanie and clothes that have never once matched
    "bumble": dict(skin="fair", hair=rgba("f6b93b"), clothes=rgba("34a99a"), legs=rgba("d14a46"),
                   extra=["propeller", "freckles", "patches"], hairstyle="spiky"),
    # for Jerry: a very small jester, who gets to be everybody
    "jem": dict(skin="fair", hair=rgba("7c4a31"), clothes=rgba("478c41"), legs=rgba("a32b3b"),
                extra=["jester", "patches"], hairstyle="short", small=True),
    # for Scorpius: a bowler hat, a dark coat and a cane with a golden top
    "sting": dict(skin="pale", hair=rgba("1b1426"), clothes=rgba("251a3f"), legs=rgba("120c1f"),
                  extra=["bowler", "moustache", "cane"], hairstyle="short"),
    # for Aura: white and gold, a circlet with a light in it
    "aurel": dict(skin="brown", hair=rgba("f2e8cc"), clothes=rgba("e4e2ee"), legs=rgba("b9b6c8"),
                  extra=["circlet", "stars"], hairstyle="long"),
    # the milliner: three hats at once, because she could not choose, and a tape round her neck
    "toque": dict(skin="brown", hair=rgba("cfcdd6"), clothes=rgba("8a3462"), legs=rgba("2a2440"),
                  extra=["glasses", "hatstack", "tape"], hairstyle="bun", age=1),
    # for whoever nobody has heard of: travel-worn, hood up, pack on
    "newcomer": dict(skin="tan", hair=rgba("5a3428"), clothes=rgba("64627d"), legs=rgba("3a3444"),
                     extra=["hood", "scarf", "pack"], hairstyle="hood"),
}


def extras(p, look, d):
    """The new hats and things, drawn on a 16x24 frame facing d before it is outlined."""
    ex = look.get("extra", [])
    side = d in ("l", "r")
    flip = d == "r"

    def put(x, y, c):
        p.set(15 - x if flip else x, y, c)

    def hline(x0, x1, y, c):
        for x in range(x0, x1 + 1):
            put(x, y, c)

    if "tricorn" in ex:
        dark = rgba("2a2440")
        hline(6, 9, 1, dark)
        hline(4, 11, 2, dark)
        put(3, 1, dark)
        put(12, 1, dark)
        hline(3, 12, 3, P.GOLD[3])
    if "hatstack" in ex:
        for y, (x0, x1, c) in enumerate(((6, 9, P.RED[3]), (5, 10, P.RED[1]), (5, 10, P.SAND[3]), (3, 12, P.SAND[1]),
                                         (4, 11, P.TEAL[3]), (2, 13, P.TEAL[1]))):
            hline(x0, x1, y, c)
    if "tape" in ex and d != "u":
        for y in range(13, 19):
            c = P.LANTERN[4] if y % 2 else P.LANTERN[2]
            put(5, y, c)
            if not side:
                put(10, y, c)
    if "partyhat" in ex:
        for y, (x0, x1) in enumerate(((8, 8), (7, 8), (6, 9), (5, 10))):
            for x in range(x0, x1 + 1):
                put(x, y, PARTY[(x + y) % len(PARTY)])
        put(8, 0, W)
    if "captain" in ex:
        hline(5, 10, 1, W)
        hline(4, 11, 2, NAVY)
        hline(3, 12, 3, darker(NAVY, 0.3))
        put(8 if not side else 10, 2, P.GOLD[4])
    if "candlehelm" in ex:
        hline(4, 11, 2, P.STONE[3])
        hline(3, 12, 3, P.STONE[2])
        put(7, 1, P.BONE[4])
        put(7, 0, P.LANTERN[5])
    if "propeller" in ex:
        for x in range(4, 12):
            put(x, 2, PARTY[(x // 2) % 3])
            put(x, 3, darker(PARTY[(x // 2) % 3], 0.2))
        put(8, 1, INK)
        hline(5, 7, 0, P.RED[3])
        hline(9, 11, 0, P.TEAL[3])
    if "jester" in ex:
        hline(4, 7, 3, P.RED[3])
        hline(8, 11, 3, P.GRASS[4])
        hline(3, 5, 2, P.RED[3])
        hline(10, 12, 2, P.GRASS[4])
        put(2, 1, P.RED[3])
        put(13, 1, P.GRASS[4])
        put(1, 0, P.GOLD[4])
        put(14, 0, P.GOLD[4])
    if "bowler" in ex:
        dark = rgba("16121e")
        hline(6, 9, 1, dark)
        hline(5, 10, 2, P.VIOLET[2])
        hline(3, 12, 3, dark)
    if "feather" in ex:
        for i, (x, y) in enumerate(((11, 4), (12, 3), (12, 2), (13, 1), (13, 0))):
            put(x, y, P.GOLD[3] if i % 2 else P.LANTERN[4])
        put(14, 1, P.GOLD[2])
    if "circlet" in ex and d != "u":
        hline(4, 11, 5, P.GOLD[3])
        put(8 if not side else 3, 5, P.LANTERN[5])
    if d == "u":
        if "pack" in ex:
            for y in range(13, 19):
                hline(5, 10, y, P.WOOD[2] if y > 13 else P.WOOD[3])
        if "pickaxe" in ex:
            for y in range(6, 19):
                put(3, y, P.WOOD[2])
            hline(1, 5, 5, P.STONE[3])
        return
    if "monocle" in ex and not side:
        for (x, y) in ((10, 8), (11, 9), (10, 10), (9, 9)):
            put(x, y, P.GOLD[3])
        put(11, 11, P.GOLD[2])
        put(11, 12, P.GOLD[2])
    if "handbell" in ex:
        put(13, 15, P.WOOD[3])
        hline(12, 14, 16, P.GOLD[3])
        hline(12, 14, 17, P.GOLD[2])
        put(13, 18, INK)
    if "pickaxe" in ex:
        for y in range(6, 19):
            put(13, y, P.WOOD[2])
        hline(11, 15, 5, P.STONE[3])
        put(11, 6, P.STONE[2])
        put(15, 6, P.STONE[2])
    if "pitchfork" in ex:
        for y in range(6, 23):
            put(14, y, P.WOOD[2])
        hline(13, 15, 5, P.STONE[3])
        for x in (13, 15):
            put(x, 3, P.STONE[4])
            put(x, 4, P.STONE[4])
        put(14, 4, P.STONE[4])
    if "rod" in ex:
        for i in range(12):
            put(13 + i // 6, 17 - i, P.WOOD[2] if i < 8 else P.WOOD[3])
        for y in range(6, 11):
            put(15, y, P.SILK[3])
    if "patches" in ex and not side:
        put(6, 15, P.LANTERN[3])
        put(9, 17, P.VIOLET[3])
        put(5, 18, P.RED[3])
    if "pack" in ex:
        if side:
            for y in range(13, 19):
                put(2, y, P.WOOD[2])
                put(3, y, P.WOOD[3])
        else:
            for y in range(13, 17):
                put(5, y, P.WOOD[1])
                put(10, y, P.WOOD[1])


def frames(nid):
    look = LOOKS[nid]
    fr = people.H.frames()
    out = {}
    for d in ("d", "u", "l", "r"):
        for f in (0, 1):
            p = people.flatten(fr["idle%s%d" % (d, f)], look)
            people.accessories(p, look, d, 0)
            extras(p, look, d)
            p.outline(INK)
            if look.get("dwarf"):
                p = people.dwarfify(p)
            if look.get("small"):
                p = people.shrink_child(p)
            out[d + str(f)] = p
    return out


def portrait_extras(p, look, mood):
    """The same hats and things at portrait size, on their own layer so they get one outline."""
    ex = look.get("extra", [])
    cx, cy = 20, 18
    if "tricorn" in ex:
        dark = rgba("2a2440")
        p.ellipse(cx, cy - 12, 9, 4, dark)
        for y in range(cy - 11, cy - 7):
            p.hline(cx - 12 + (cy - 7 - y), cx + 12 - (cy - 7 - y), y, dark)
        p.line(cx - 13, cy - 14, cx - 9, cy - 8, dark)
        p.line(cx + 13, cy - 14, cx + 9, cy - 8, dark)
        p.hline(cx - 11, cx + 11, cy - 7, P.GOLD[3])
        p.ellipse(cx - 4, cy - 14, 3, 1, lighter(dark, 0.15))
    if "hatstack" in ex:
        for (dy, brim, half, tall, c) in ((-6, 14, 9, 4, P.TEAL), (-11, 11, 7, 3, P.SAND), (-15, 8, 5, 3, P.RED)):
            p.rect(cx - half, cy + dy - tall, half * 2, tall, c[3])
            p.rect(cx - half, cy + dy - tall, 3, tall, lighter(c[3], 0.25))
            p.hline(cx - half, cx + half - 1, cy + dy - 1, P.LANTERN[3] if c is not P.RED else P.BONE[4])
            p.ellipse(cx, cy + dy, brim, 1.6, c[1])
    if "tape" in ex:
        for y in range(29, 40):
            c = P.LANTERN[4] if y % 3 else P.LANTERN[1]
            p.rect(cx - 9, y, 2, 1, c)
            p.rect(cx + 7, y, 2, 1, c)
    if "partyhat" in ex:
        for y in range(cy - 22, cy - 7):
            t = (y - (cy - 22)) / 15
            hw = int(1 + t * 8)
            for x in range(cx + 2 - hw - int(t * 2), cx + 2 + hw - int(t * 2) + 1):
                p.set(x, max(0, y), PARTY[((x + y) // 3) % len(PARTY)])
        p.ellipse(cx + 2, 1, 2.2, 2, W)
    if "captain" in ex:
        p.ellipse(cx, cy - 12, 10, 4.5, W)
        p.rect(cx - 10, cy - 10, 20, 4, NAVY)
        p.rect(cx - 11, cy - 6, 16, 2, darker(NAVY, 0.35))
        p.rect(cx - 1, cy - 10, 3, 3, P.GOLD[4])
        p.set(cx, cy - 9, P.GOLD[2])
    if "candlehelm" in ex:
        p.ellipse(cx, cy - 7, 11, 7, P.STONE[3])
        p.rect(cx - 11, cy - 5, 22, 2, P.STONE[2])
        p.ellipse(cx - 3, cy - 10, 4, 2, P.STONE[4])
        p.rect(cx - 2, 1, 3, 4, P.BONE[4])
        p.ellipse(cx - 0.5, 0.5, 1.3, 1.5, P.LANTERN[5])
    if "propeller" in ex:
        for y in range(cy - 13, cy - 5):
            for x in range(cx - 10, cx + 11):
                if ((x - cx) / 10) ** 2 + ((y - cy + 5) / 8) ** 2 <= 1:
                    p.set(x, y, PARTY[((x + 30) // 4) % 3])
        p.vline(cx, cy - 16, cy - 13, INK)
        p.rect(cx - 7, cy - 17, 7, 2, P.RED[3])
        p.rect(cx + 1, cy - 17, 7, 2, P.TEAL[3])
    if "jester" in ex:
        p.rect(cx - 10, cy - 10, 10, 3, P.RED[3])
        p.rect(cx, cy - 10, 10, 3, P.GRASS[4])
        for i in range(7):
            p.ellipse(cx - 10 - i, cy - 11 - i, 2.5 - i * 0.2, 2, P.RED[3])
            p.ellipse(cx + 10 + i, cy - 11 - i, 2.5 - i * 0.2, 2, P.GRASS[4])
        p.ellipse(cx - 17, cy - 18, 1.8, 1.8, P.GOLD[4])
        p.ellipse(cx + 17, cy - 18, 1.8, 1.8, P.GOLD[4])
    if "bowler" in ex:
        dark = rgba("16121e")
        p.ellipse(cx, cy - 11, 8, 5.5, dark)
        p.rect(cx - 8, cy - 9, 16, 2, P.VIOLET[2])
        p.ellipse(cx, cy - 7, 13, 2, dark)
        p.ellipse(cx - 3, cy - 14, 3, 1.2, lighter(dark, 0.2))
    if "feather" in ex:
        for i in range(12):
            x = cx + 6 + i // 2
            y = cy - 8 - i
            p.set(x, y, INK if i == 0 else P.WOOD[2])
            for k in range(1, 3):
                p.set(x + k, y + 1, P.LANTERN[4] if i % 3 else P.GOLD[3])
                p.set(x - k, y + 1, P.GOLD[3] if i % 3 else P.LANTERN[3])
    if "circlet" in ex:
        p.hline(cx - 9, cx + 9, cy - 5, P.GOLD[3])
        p.hline(cx - 8, cx + 8, cy - 4, P.GOLD[2])
        p.ellipse(cx, cy - 5, 1.6, 1.6, P.LANTERN[5])
    if "monocle" in ex:
        for k in range(16):
            a = k / 16 * math.pi * 2
            p.set(int(round(cx + 5 + math.cos(a) * 3.2)), int(round(cy + 1 + math.sin(a) * 3.2)), P.GOLD[3])
        p.line(cx + 8, cy + 3, cx + 10, cy + 15, P.GOLD[2])
    if "handbell" in ex:
        p.rect(cx + 14, 25, 2, 5, P.WOOD[3])
        p.ellipse(cx + 15, 33, 4, 4.5, P.GOLD[3])
        p.rect(cx + 11, 34, 9, 4, P.GOLD[2])
        p.ellipse(cx + 14, 31, 1.5, 1.5, P.GOLD[4])
    if "pickaxe" in ex:
        p.line(cx + 16, 22, cx + 9, 39, P.WOOD[2])
        p.line(cx + 17, 22, cx + 10, 39, P.WOOD[3])
        p.line(cx + 10, 20, cx + 20, 24, P.STONE[3])
        p.line(cx + 10, 21, cx + 20, 25, P.STONE[2])
    if "pitchfork" in ex:
        p.rect(cx + 15, 16, 2, 24, P.WOOD[2])
        p.rect(cx + 12, 14, 8, 2, P.STONE[3])
        for x in (cx + 12, cx + 15, cx + 18):
            p.rect(x, 6, 2, 8, P.STONE[4])
    if "rod" in ex:
        p.line(cx + 12, 39, cx + 19, 3, P.WOOD[2])
        p.vline(cx + 19, 4, 17, P.SILK[3])
    if "patches" in ex:
        p.rect(cx - 10, 34, 4, 4, P.LANTERN[3])
        p.rect(cx + 6, 35, 4, 3, P.VIOLET[3])
    if "pack" in ex:
        p.line(cx - 9, 31, cx - 7, 39, P.WOOD[1])
        p.line(cx + 8, 31, cx + 6, 39, P.WOOD[1])


def portrait(nid, mood):
    look = LOOKS[nid]
    p = people.portrait_human(look, mood)
    layer = Pix(p.w, p.h)
    portrait_extras(layer, look, mood)
    layer.outline(INK)
    p.paste(layer, 0, 0)
    return p


# --- props --------------------------------------------------------------------------------------

def pumpkin_lantern(frame):
    p = Pix(14, 14)
    blob(p, 7, 9, 6, 4.5, PUMPKIN)
    for x in (4, 7, 10):
        for y in range(6, 13):
            c = p.get(x, y)
            if c[3]:
                p.set(x, y, darker(c, 0.25))
    p.set(7, 4, P.MOSS[2])
    p.set(7, 3, P.MOSS[3])
    p.set(8, 3, P.LEAF[4])
    glow = P.LANTERN[5] if frame == 0 else P.LANTERN[4]
    for (x, y) in ((4, 8), (5, 8), (5, 7), (9, 8), (10, 8), (9, 7)):
        p.set(x, y, glow)
    for x in range(4, 11):
        p.set(x, 10 + (x % 2), glow)
    p.set(7, 10, P.LANTERN[5])
    return done(p), 7, 13


def gift_small():
    p = Pix(11, 12)
    red = ramp("731d33", "a32b3b", "d14a46", "ef7f62")
    for y in range(4, 11):
        for x in range(1, 10):
            p.set(x, y, red[2] if x < 6 else red[1])
    for x in range(0, 11):
        p.set(x, 3, red[3] if x < 6 else red[2])
    for y in range(3, 11):
        p.set(5, y, P.GOLD[3])
    for x in range(1, 10):
        p.set(x, 7, P.GOLD[3])
    p.set(3, 1, P.GOLD[4])
    p.set(4, 2, P.GOLD[3])
    p.set(7, 1, P.GOLD[4])
    p.set(6, 2, P.GOLD[3])
    p.set(5, 2, P.GOLD[2])
    return done(p), 5, 11


def snowman_small():
    p = Pix(14, 18)
    snow = ramp("94bdd9", "c4e0f0", "eef8ff", "ffffff")
    blob(p, 7, 13, 5, 4, snow)
    blob(p, 7, 7, 3.5, 3.5, snow)
    p.set(6, 6, INK)
    p.set(8, 6, INK)
    p.set(8, 7, P.LANTERN[2])
    p.set(9, 7, P.LANTERN[2])
    for x in range(4, 11):
        p.set(x, 10, P.RED[3])
    p.set(9, 11, P.RED[2])
    p.set(7, 12, INK)
    p.set(7, 14, INK)
    p.line(1, 9, 3, 11, P.WOOD[2])
    p.line(13, 9, 11, 11, P.WOOD[2])
    p.set(5, 3, NAVY)
    p.hline(5, 9, 3, rgba("2a2440"))
    p.hline(6, 8, 2, rgba("2a2440"))
    return done(p), 7, 17


def bunting(frame):
    p = Pix(24, 22)
    for y in range(2, 22):
        p.set(2, y, P.WOOD[2])
        p.set(3, y, P.WOOD[3] if y % 5 else P.WOOD[2])
    p.set(2, 1, P.GOLD[3])
    p.set(3, 1, P.GOLD[3])
    # the string sags between the pole and nowhere in particular
    pts = []
    for x in range(4, 23):
        t = (x - 4) / 18
        y = 3 + int(round(math.sin(t * math.pi) * 3 + t * 2))
        p.set(x, y, P.SILK[2])
        pts.append((x, y))
    for i, x in enumerate(range(6, 22, 4)):
        y = [py for (px_, py) in pts if px_ == x][0]
        sway = 1 if (frame + i) % 2 else 0
        c = PARTY[i % len(PARTY)]
        for k in range(4):
            for dx in range(-1 + k // 2, 2 - k // 2):
                p.set(x + dx + (sway if k > 1 else 0), y + 1 + k, c)
    return done(p), 3, 21


def cake_stall():
    p = Pix(48, 36)
    wood = P.WOOD
    for y in range(22, 34):
        for x in range(3, 45):
            p.set(x, y, wood[2] if y > 23 else wood[3])
    for x in range(3, 45, 6):
        p.vline(x, 24, 33, wood[1])
    for x in (4, 43):
        p.vline(x, 7, 22, wood[1])
        p.vline(x + 1, 7, 22, wood[2])
    for y in range(2, 9):
        for x in range(2, 46):
            p.set(x, y, P.PINK[3] if (x // 4) % 2 else W)
    for x in range(2, 46):
        if (x // 2) % 2 == 0:
            p.set(x, 9, P.PINK[3] if (x // 4) % 2 else W)
    cream = ramp("cbbc9e", "ece2c8", "faf0cf", "ffffff")
    for (x0, y0, w, h) in ((14, 15, 20, 7), (17, 10, 14, 6), (20, 6, 8, 5)):
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                p.set(x, y, cream[2] if x < x0 + w // 2 else cream[1])
        for x in range(x0, x0 + w):
            p.set(x, y0, P.PINK[4])
            p.set(x, y0 + 1 + (x % 3 == 0), P.PINK[3])
    for x in (21, 24, 27):
        p.vline(x, 3, 5, P.TEAL[4])
        p.set(x, 2, P.LANTERN[5])
    for x in (8, 39):
        p.ellipse(x, 20, 3, 1.3, P.SILK[4])
        p.rect(x - 2, 18, 4, 2, P.PINK[4])
    return done(p), 24, 34


def zoo_wagon():
    p = Pix(50, 38)
    body = ramp("47142a", "731d33", "a32b3b", "d14a46")
    for y in range(9, 29):
        for x in range(4, 46):
            p.set(x, y, body[2] if y > 10 else body[3])
    for y in range(12, 26):
        for x in range(7, 43):
            p.set(x, y, rgba("1a1426"))
    # eyes in the dark, and somebody's ears
    for (x, y, c) in ((12, 18, P.LANTERN[5]), (14, 18, P.LANTERN[5]), (26, 20, P.GRASS[5]), (29, 20, P.GRASS[5]),
                      (37, 16, P.CRYSTAL[4]), (39, 16, P.CRYSTAL[4])):
        p.set(x, y, c)
    p.ellipse(27, 23, 5, 3, P.SAND[2])
    p.set(23, 19, P.SAND[2])
    p.set(31, 19, P.SAND[2])
    for x in range(8, 43, 4):
        p.vline(x, 12, 25, P.GOLD[3])
    p.hline(7, 42, 12, P.GOLD[2])
    p.hline(7, 42, 25, P.GOLD[2])
    for y in range(4, 9):
        for x in range(2, 48):
            p.set(x, y, P.GOLD[3] if y < 6 else P.GOLD[2])
    for x in range(3, 48, 3):
        p.set(x, 9, P.GOLD[2])
    # "ZOO" in three-by-five letters on the roof
    letters = {"Z": ["###", "..#", ".#.", "#..", "###"], "O": ["###", "#.#", "#.#", "#.#", "###"]}
    x = 19
    for ch in "ZOO":
        for dy, row in enumerate(letters[ch]):
            for dx, c in enumerate(row):
                if c == "#":
                    p.set(x + dx, 0 + dy, P.LANTERN[4])
        x += 4
    for wx in (12, 38):
        p.ellipse(wx, 31, 5.5, 5.5, P.WOOD[1])
        p.ellipse(wx, 31, 4, 4, P.WOOD[3])
        for a in range(4):
            ang = a * math.pi / 4
            p.line(int(wx - math.cos(ang) * 4), int(31 - math.sin(ang) * 4), int(wx + math.cos(ang) * 4), int(31 + math.sin(ang) * 4), P.WOOD[1])
        p.set(wx, 31, P.GOLD[3])
    return done(p), 25, 36


def mayor_board():
    p = Pix(34, 32)
    wood = P.WOOD
    for y in range(24, 31):
        for x in range(1, 33):
            p.set(x, y, wood[3] if y == 24 else wood[2])
    for x in range(1, 33, 5):
        p.vline(x, 25, 30, wood[1])
    for x in (4, 28):
        p.vline(x, 5, 24, wood[1])
        p.vline(x + 1, 5, 24, wood[2])
    for y in range(8, 21):
        for x in range(6, 28):
            p.set(x, y, P.SAND[3] if y > 8 else P.SAND[4])
    # the sky on the board: a cloud and a golden star above it
    p.ellipse(14, 16, 4, 2.2, W)
    p.ellipse(18, 15, 4, 3, W)
    p.ellipse(21, 16.5, 3, 1.8, P.SILK[3])
    sparkle(p, 17, 11, 2, P.GOLD[3], P.GOLD[4])
    for x in range(6, 28, 4):
        p.set(x + 1, 19, P.SAND[1])
    # bunting across the top
    for i, x in enumerate(range(5, 30, 4)):
        c = PARTY[i % len(PARTY)]
        for k in range(3):
            for dx in range(-1 + k // 2, 2 - k // 2):
                p.set(x + dx, 5 + k, c)
    p.hline(4, 29, 4, P.SILK[2])
    return done(p), 17, 31


def lucky_chest(frame):
    p = Pix(20, 17)
    for y in range(8, 15):
        for x in range(3, 17):
            p.set(x, y, GOLDEN[2] if x < 10 else GOLDEN[1])
    for y in range(4, 8):
        w = [5, 6, 7, 7][y - 4]
        for x in range(10 - w, 10 + w):
            p.set(x, y, GOLDEN[4] if y == 4 else GOLDEN[3])
    for x in range(3, 17):
        p.set(x, 8, P.WOOD[1])
    for y in range(4, 15):
        p.set(6, y, P.WOOD[2])
        p.set(13, y, P.WOOD[2])
    p.rect(9, 8, 2, 3, P.RED[3])
    p.set(9, 8, P.RED[5])
    spots = [((2, 3), (17, 9)), ((16, 2), (4, 11)), ((18, 6), (1, 5)), ((5, 1), (15, 13))][frame]
    for i, (x, y) in enumerate(spots):
        sparkle(p, x, y, 1 if i else 2, P.LANTERN[5], W)
    return done(p), 10, 16


def lucky_chest_open():
    p = Pix(20, 22)
    for y in range(4, 8):
        for x in range(3, 17):
            p.set(x, y, GOLDEN[3] if y == 4 else GOLDEN[2])
    p.hline(3, 16, 7, P.WOOD[1])
    for y in range(13, 20):
        for x in range(3, 17):
            p.set(x, y, GOLDEN[2] if x < 10 else GOLDEN[1])
    for y in range(9, 13):
        for x in range(4, 16):
            p.set(x, y, P.LANTERN[5] if y > 9 else W)
    for x in range(3, 17):
        p.set(x, 13, P.WOOD[1])
    for y in range(13, 20):
        p.set(6, y, P.WOOD[2])
        p.set(13, y, P.WOOD[2])
    done(p)
    # the light pouring up out of it goes on after the outline, so it stays soft
    for x, top in ((6, 1), (9, 0), (12, 2)):
        for y in range(top, 9):
            if not p.get(x, y)[3]:
                p.set(x, y, rgba("ffd860", 60 + (y - top) * 20))
    sparkle(p, 16, 9, 1, P.LANTERN[5], W)
    sparkle(p, 3, 10, 1, P.LANTERN[5], W)
    return p, 10, 21


def props_made():
    return {
        "gift_small": gift_small(),
        "snowman_small": snowman_small(),
        "cake_stall": cake_stall(),
        "zoo_wagon": zoo_wagon(),
        "mayor_board": mayor_board(),
        "lucky_chest_open": lucky_chest_open(),
    }


def props_animated():
    return {
        "pumpkin_lantern": pumpkin_lantern,
        "bunting": bunting,
        "lucky_chest": lucky_chest,
    }


# --- icons --------------------------------------------------------------------------------------

def icon(iid, kind):
    p = Pix(16, 16)
    if iid == "golden_horseshoe":
        # a U, the right way up, so the luck stays in
        for y in range(2, 15):
            for x in range(1, 16):
                cy_ = 8.5
                if y < cy_:
                    d = min(abs(x - 3.5), abs(x - 12.5))
                    inside = d <= 1.5
                else:
                    r = math.hypot(x - 8, (y - cy_) * 1.15)
                    inside = 3.4 <= r <= 6.4
                if inside:
                    p.set(x, y, GOLDEN[3] if x < 8 else GOLDEN[2])
        for x in (2, 3, 4, 11, 12, 13):
            p.set(x, 2, GOLDEN[4])
        for (x, y) in ((3, 5), (12, 5), (4, 10), (11, 10), (8, 14)):
            p.set(x, y, INK)
        p.set(5, 12, GOLDEN[4])
    elif iid == "wishbone":
        bone = ramp("a39278", "cbbc9e", "ece2c8")
        p.line(8, 13, 8, 9, bone[1])
        p.line(8, 9, 3, 3, bone[1])
        p.line(8, 9, 13, 3, bone[1])
        p.line(7, 9, 3, 4, bone[2])
        p.line(9, 9, 12, 4, bone[0])
        p.ellipse(8, 14, 2, 1.5, bone[2])
        p.set(3, 2, bone[2])
        p.set(13, 2, bone[1])
    elif iid == "loaded_die":
        for y in range(4, 14):
            for x in range(2, 12):
                p.set(x, y, P.SILK[4] if x < 11 else P.SILK[3])
        for i in range(3):
            p.hline(3 + i, 13, 3 - i, P.SILK[3])
            p.vline(12 + i, 3 - i + 1, 12 - i, P.SILK[2])
        for (x, y) in ((4, 6), (4, 9), (4, 12), (9, 6), (9, 9), (9, 12)):
            p.set(x, y, INK)
        p.set(8, 1, P.RED[3])
        p.set(13, 6, P.RED[3])
    elif iid == "rainbow_thread":
        p.rect(4, 2, 7, 2, P.WOOD[3])
        p.rect(4, 12, 7, 2, P.WOOD[3])
        rainbow = [P.RED[3], P.LANTERN[3], P.GOLD[3], P.GRASS[4], P.WATER[4], P.VIOLET[4]]
        for i, y in enumerate(range(4, 12)):
            p.hline(5, 9, y, rainbow[i % len(rainbow)])
        for i in range(5):
            p.set(10 + i // 2, 8 + i, rainbow[i])
    elif iid == "shooting_star":
        # a jar with a little piece of night in it, and the star that fell into it
        glass = P.ICE[3]
        p.rect(5, 2, 6, 2, P.WOOD[3])
        p.hline(5, 10, 2, P.WOOD[4])
        for y in range(4, 15):
            for x in range(3, 13):
                edge = x in (3, 12) or y == 14
                p.set(x, y, glass if edge else rgba("1e2a52"))
        p.vline(4, 5, 12, rgba("6b93ba"))
        sparkle(p, 9, 9, 2, P.LANTERN[4], W)
        for i in range(3):
            p.set(7 - i, 7 - i // 2, P.LANTERN[3] if i else P.LANTERN[4])
        p.set(6, 12, P.LANTERN[5])
        p.set(10, 5, W)
    elif iid == "jack_lantern":
        blob(p, 8, 9, 6, 5, PUMPKIN)
        for x in (5, 8, 11):
            for y in range(5, 14):
                c = p.get(x, y)
                if c[3]:
                    p.set(x, y, darker(c, 0.2))
        p.set(8, 3, P.MOSS[2])
        p.set(9, 3, P.LEAF[4])
        for (x, y) in ((5, 8), (6, 8), (6, 7), (10, 8), (11, 8), (10, 7)):
            p.set(x, y, P.LANTERN[5])
        for x in range(5, 12):
            p.set(x, 11 + (x % 2), P.LANTERN[5])
    elif iid == "snow_globe":
        p.rect(3, 12, 10, 3, P.WOOD[2])
        p.hline(3, 12, 12, P.WOOD[3])
        blob(p, 8, 7, 5.5, 5.5, [rgba("4a6c94"), rgba("6b93ba"), rgba("94bdd9"), rgba("c4e0f0")])
        p.rect(6, 8, 4, 3, P.WOOD[3])
        p.set(7, 7, P.RED[3])
        p.set(8, 6, P.RED[3])
        p.set(9, 7, P.RED[3])
        for (x, y) in ((5, 4), (10, 5), (6, 10), (11, 9), (8, 3)):
            p.set(x, y, W)
    elif iid == "zoo_whistle":
        # a brass whistle on a green cord
        p.ellipse(6, 9, 4, 4, P.GOLD[2])
        p.ellipse(5.5, 8.5, 3, 3, P.GOLD[3])
        p.rect(8, 6, 7, 4, P.GOLD[3])
        p.hline(8, 14, 6, P.GOLD[4])
        p.hline(8, 14, 9, P.GOLD[2])
        p.rect(9, 7, 2, 1, INK)
        p.set(5, 8, P.GOLD[4])
        for (x, y) in ((3, 6), (2, 5), (2, 4), (3, 3), (4, 2), (6, 2), (7, 3)):
            p.set(x, y, P.GRASS[4])
    elif iid == "odd_compass":
        p.ellipse(8, 8, 6.5, 6.5, P.WOOD[2])
        p.ellipse(8, 8, 5, 5, rgba("f4ecd8"))
        for k in range(8):
            a = k / 8 * math.pi * 2
            p.set(int(round(8 + math.cos(a) * 4)), int(round(8 + math.sin(a) * 4)), P.STONE[2])
        p.line(8, 8, 11, 4, P.RED[3])
        p.line(8, 8, 5, 11, P.STONE[3])
        p.set(8, 8, P.GOLD[3])
        p.set(8, 0, P.GOLD[3])
        sparkle(p, 13, 3, 1, P.LANTERN[4], W)
    elif iid == "keepers_key":
        bronze = ramp("6b4612", "a06d1a", "d19b2c", "f2cb52")
        p.ellipse(5, 5, 3.5, 3.5, bronze[2])
        p.ellipse(5, 5, 1.5, 1.5, (0, 0, 0, 0))
        p.line(7, 7, 13, 13, bronze[2])
        p.line(8, 7, 13, 12, bronze[3])
        p.line(11, 13, 13, 11, bronze[1])
        p.line(10, 12, 9, 13, bronze[1])
        p.set(4, 3, bronze[3])
    elif iid == "small_lantern":
        p.rect(5, 2, 6, 2, P.GOLD[2])
        p.set(7, 1, P.GOLD[3])
        p.set(8, 1, P.GOLD[3])
        blob(p, 8, 9, 4.5, 5, [P.LANTERN[3], P.LANTERN[4], P.LANTERN[5], W])
        p.rect(5, 14, 6, 1, P.GOLD[2])
        for (x, y, c) in ((2, 5, P.TEAL[4]), (13, 7, P.PINK[3]), (3, 12, P.VIOLET[4]), (12, 2, P.GRASS[5])):
            p.set(x, y, c)
    elif iid == "year_cake":
        # a wedge of the New Year cake: sponge, cream, pink icing and one candle
        sponge = rgba("e6bf86")
        for y in range(6, 15):
            for x in range(2, 15):
                if x - 2 <= (y - 6) * 1.5 + 2:
                    band = (y - 6) % 4
                    p.set(x, y, P.PINK[3] if y == 6 else W if band == 2 else sponge if x < 13 else darker(sponge, 0.2))
        for y in range(6, 15):
            p.set(min(14, 2 + int((y - 6) * 1.5 + 2)), y, P.PINK[4])
        p.hline(2, 4, 6, P.PINK[4])
        p.vline(4, 2, 5, P.TEAL[4])
        p.set(4, 1, P.LANTERN[5])
        p.set(9, 13, P.GOLD[3])
    else:
        return None
    return done(p)


# --- small effects ------------------------------------------------------------------------------

def effects(sprites):
    for f in (0, 1):
        p = Pix(13, 7)
        body = rgba("161020")
        wing = rgba("4a3e66")
        p.ellipse(6, 4, 1.6, 2, body)
        p.set(5, 2, body)
        p.set(7, 2, body)
        p.set(5, 3, P.RED[4])
        p.set(7, 3, P.RED[4])
        if f == 0:
            for i in range(5):
                p.set(5 - i, 3 - i // 2, wing)
                p.set(7 + i, 3 - i // 2, wing)
                p.set(5 - i, 4 - i // 3, wing)
                p.set(7 + i, 4 - i // 3, wing)
        else:
            for i in range(5):
                p.set(5 - i, 4 + i // 2, wing)
                p.set(7 + i, 4 + i // 2, wing)
        sprites["fx.bat.%d" % f] = (p.img, 6, 4)
    p = Pix(2, 2)
    p.rect(0, 0, 2, 2, W)
    sprites["fx.confetti"] = (p.img, 1, 1)
    p = Pix(4, 3)
    p.set(1, 0, W)
    p.hline(0, 2, 1, W)
    p.set(3, 1, W)
    p.set(2, 2, W)
    sprites["fx.leaf"] = (p.img, 2, 1)
    p = Pix(14, 14)
    for r, c in ((7, rgba("ffe07a", 120)), (5, P.GOLD[3]), (3.4, P.LANTERN[5]), (1.6, W)):
        p.ellipse(7, 7, r, r, c)
    sparkle(p, 11, 3, 1, W, W)
    sprites["fx.lucky_orb"] = (p.img, 7, 7)


def ui_icons(icons):
    for name, cols in (("secret", (P.GOLD[3], P.LANTERN[5], W)), ("secret_dim", (P.STONE[2], P.STONE[3], P.STONE[4]))):
        p = Pix(11, 11)
        for k in range(1, 5):
            for (dx, dy) in ((k, 0), (-k, 0), (0, k), (0, -k)):
                p.set(5 + dx, 5 + dy, cols[0] if k > 2 else cols[1])
        for (dx, dy) in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
            p.set(5 + dx, 5 + dy, cols[0])
        p.set(5, 5, cols[2])
        icons[name] = done(p)
