"""The people of the long stories: a goose with a mailbag, a snail behind a counter, the couriers, the folk of
Wickby and of the Still Court, and the lamplighters who come back for one last round. People are described the
same way as in people.py; the goose and the snail are drawn by hand.
"""
import math

from px import Pix, rgba, mix, darker
import palette as P
from clay import Clay, fur, rough
from houses import ramp, tone

INK = P.INK

HUMANS = {
    # the Goose Post
    "linnet": dict(skin="fair", hair=rgba("b8421c"), clothes=rgba("2f6a9a"), legs=rgba("3a2a24"), extra=["satchel", "freckles", "scarf"], hairstyle="bun"),
    # Wickby, where everybody smells faintly of honey
    "hester": dict(skin="fair", hair=rgba("8a4f2d"), clothes=rgba("5a8ac0"), legs=rgba("3a3a5a"), extra=["apron"], hairstyle="bun"),
    "barnaby": dict(skin="fair", hair=rgba("a8642e"), clothes=rgba("d8a02e"), legs=rgba("4a4a6a"), extra=["freckles"], hairstyle="spiky", small=True),
    "ambrose": dict(skin="tan", hair=rgba("d8d4de"), clothes=rgba("ece4cc"), legs=rgba("6a5a44"), extra=["strawhat", "beard"], hairstyle="short", age=1),
    "hettie": dict(skin="fair", hair=rgba("c46a34"), clothes=rgba("c8862a"), legs=rgba("4a3424"), extra=["braids", "apron"], hairstyle="long"),
    "lottie": dict(skin="fair", hair=rgba("c46a34"), clothes=rgba("3a8a7a"), legs=rgba("24403a"), extra=["braids", "apron"], hairstyle="long"),
    "thimble": dict(skin="brown", hair=rgba("4a4454"), clothes=rgba("6a5a8a"), legs=rgba("2e2844"), extra=["glasses", "handbell"], hairstyle="bun"),
    "dunstan": dict(skin="tan", hair=rgba("6a4a34"), clothes=rgba("7a6a4a"), legs=rgba("3a2a24"), extra=["cap", "beard_short"], hairstyle="short"),
    "dobbin": dict(skin="fair", hair=rgba("c89a5a"), clothes=rgba("47445f"), legs=rgba("22243f"), extra=["helmet"], hairstyle="short"),
    # the Still Court, a thousand years late for tea
    "halden": dict(skin="tan", hair=rgba("8a6a4a"), clothes=rgba("8a2f3c"), legs=rgba("3a2a2c"), extra=["helmet", "beard_short"], hairstyle="short"),
    "pottle": dict(skin="pale", hair=rgba("8c8a96"), clothes=rgba("56684e"), legs=rgba("2e3630"), extra=["bowler", "moustache"], hairstyle="short"),
    "posy": dict(skin="fair", hair=rgba("d8a24a"), clothes=rgba("d86a8a"), legs=rgba("8a3a56"), extra=["braids", "freckles"], hairstyle="long", small=True),
    "ruth": dict(skin="brown", hair=rgba("2e1e26"), clothes=rgba("2f8a86"), legs=rgba("1e3a40"), extra=["scarf"], hairstyle="long"),
    "corin": dict(skin="fair", hair=rgba("c08a3e"), clothes=rgba("a8702e"), legs=rgba("4a3424"), extra=["beard_short"], hairstyle="short"),
    "ines": dict(skin="tan", hair=rgba("1e1a26"), clothes=rgba("d8d0c0"), legs=rgba("3a3a56"), extra=["beret", "paint"], hairstyle="long"),
    "tamber": dict(skin="pale", hair=rgba("e4e2ea"), clothes=rgba("5a2e56"), legs=rgba("2a1a2e"), extra=["beard_long", "glasses", "chain"], hairstyle="bald", age=1),
    # the six from the Ossuary; five of them you can see through
    "reed": dict(skin="tan", hair=rgba("8a8a96"), clothes=rgba("4f7a5a"), legs=rgba("2e4a3a"), extra=["beard_short", "captain"], hairstyle="short", ghost=True),
    "maud": dict(skin="tan", hair=rgba("6a5a52"), clothes=rgba("2f5a9a"), legs=rgba("22243f"), extra=["helmet"], hairstyle="long", ghost=True),
    "dorrin": dict(skin="tan", hair=rgba("d9681a"), clothes=rgba("8a3a3b"), legs=rgba("47142a"), extra=["candlehelm", "beard_long"], hairstyle="short", dwarf=True, ghost=True),
    "skarn": dict(skin="tan", hair=rgba("3a2a2a"), clothes=rgba("8a5231"), legs=rgba("3a2422"), extra=["horns", "fur", "warpaint", "beard"], hairstyle="spiky", ghost=True),
    "hattie": dict(skin="fair", hair=rgba("c89a4a"), clothes=rgba("a8702e"), legs=rgba("4a3a2a"), extra=["strawhat", "braids"], hairstyle="long", ghost=True),
    "wilf": dict(skin="tan", hair=rgba("a8a2a6"), clothes=rgba("b25a17"), legs=rgba("3a2a24"), extra=["cap", "beard_short"], hairstyle="short", age=1),
}

# who also stands about in stone grey, before somebody wakes them
STILL = ("hester", "barnaby", "ambrose", "hettie", "lottie", "thimble", "dunstan", "halden", "pottle", "posy", "ruth", "corin", "ines", "tamber")

WHITE = [rgba("ffffff"), rgba("e8e4f0"), rgba("bdb6d0"), rgba("8f86ac")]
BEAK = [rgba("f8a03a"), rgba("d8701e"), rgba("a84a16")]
BAG = [rgba("b07a44"), rgba("8a5830"), rgba("5e3820")]
CAP = [rgba("4a6cac"), rgba("2c4680"), rgba("f0c850")]


# --- extra things to wear, on the little figures -------------------------------------------------------------

def extras(p, look, d):
    import isles
    isles.extras(p, look, d)
    ex = look.get("extra", [])
    flip = d == "r"

    def put(x, y, c):
        p.set(15 - x if flip else x, y, c)
    if "beret" in ex:
        for (x0, x1, y, c) in ((3, 10, 1, P.RED[3]), (3, 12, 2, P.RED[2]), (4, 12, 3, P.RED[1])):
            for x in range(x0, x1 + 1):
                put(x, y, c)
        put(6, 0, P.RED[2])
    if "paint" in ex and d != "u":
        put(5 if d == "d" else 3, 11, P.TEAL[3])
        put(9 if d == "d" else 6, 17, P.LANTERN[3])
        put(6 if d == "d" else 5, 19, P.RED[3])
        put(8 if d == "d" else 7, 15, P.TEAL[3])


# --- the goose ---------------------------------------------------------------------------------------------------

STAND = [
    "....WWW...............",
    "...WWWWW..............",
    "..OWKWWw..............",
    "OOOWWWWw..............",
    ".ooWWWw...............",
    "....WWw...............",
    "....WWw...............",
    "....WWw...............",
    "....WWw..........W....",
    "....WWWw....WWWWWWw...",
    "....WWWWWWWWWWWWWWw...",
    "...WWWWWWWWgWWWWWw....",
    "...WWWWWWgWWWWWWWw....",
    "...WWWWWgWWWWgWWw.....",
    "...wWWWWWggggWWw......",
    "....wwWWWWWWWww.......",
    "......wwwwwww.........",
]
RUN = [
    "......................",
    "......................",
    "......................",
    "..WWW.................",
    ".OWKWWw...............",
    "OOOWWWWw..............",
    ".ooWWWWWw.........W...",
    "....wWWWWWw.WWWWWWWw..",
    "......wWWWWWWWWWWWWw..",
    ".......WWWWgWWWWWWw...",
    "......WWWWgWWWWWWWw...",
    "......WWWgWWWWgWWw....",
    "......wWWWggggWWw.....",
    ".......wwWWWWWww......",
    ".........wwwww........",
]
FRONT = [
    "......WWW.......",
    ".....WWWWW......",
    ".....KWWWK......",
    ".....WOOOw......",
    ".....woOow......",
    "......WWw.......",
    "......WWw.......",
    "......WWw.......",
    "......WWw.......",
    ".....WWWWw......",
    "...WWWWWWWWw....",
    "..WWWWWWWWWWw...",
    "..WgWWWWWWWgw...",
    "..WgWWWWWWWgw...",
    "..wWgWWWWWgWw...",
    "...wWWWWWWWw....",
    "....wwwwwww.....",
]
BACK = [
    "......WWW.......",
    ".....WWWWW......",
    ".....WWWWw......",
    ".....WWWWw......",
    ".....wWWww......",
    "......WWw.......",
    "......WWw.......",
    "......WWw.......",
    "......WWw.......",
    ".....WWWWw......",
    "...WWWWWWWWw....",
    "..WWgWWWWWgWw...",
    "..WWgWWWWWgWw...",
    "..WWWgWWWgWWw...",
    "..wWWWgWgWWWw...",
    "...wWWWWWWWw....",
    "....wwWWWww.....",
    "......wWw.......",
]


def goose_frame(d, f, bag=False, hat=False):
    side = d in ("l", "r")
    p = Pix(26 if side else 18, 25)
    pal = {"W": WHITE[0], "w": WHITE[1], "g": WHITE[2], "O": BEAK[0], "o": BEAK[1], "K": INK}
    step = f in (2, 3, 4, 5)
    bob = 1 if f in (1, 3, 5) else 0
    if side:
        rows = RUN if step else STAND
        x0, y0 = 2, 23 - 3 - len(rows) + (0 if step else bob // 2)
        # legs first, the body sits on them
        hips = (10, 14) if step else (9, 13)
        swing = {0: (0, 0), 1: (0, 0), 2: (-3, 3), 3: (-1, 1), 4: (3, -3), 5: (1, -1)}[f]
        for (h, s) in zip(hips, swing):
            lift = 1 if step and s > 0 else 0
            p.line(x0 + h, 18, x0 + h + s, 21 - lift, BEAK[2])
            for i in range(3):
                p.set(x0 + h + s - i, 22 - lift, BEAK[0] if i else BEAK[1])
        p.grid(rows, pal, x0, y0)
        hx, hy = (x0 + (3 if step else 4), y0 + (3 if step else 0))
        if bag:
            bx, by = x0 + (9 if step else 7), y0 + (8 if step else 10)
            for y in range(5):
                for x in range(7):
                    p.set(bx + x, by + y, BAG[0] if y == 0 else BAG[2] if y == 4 or x == 6 else BAG[1])
            p.hline(bx + 1, bx + 5, by - 1, WHITE[0])
            p.set(bx + 3, by - 2, WHITE[1])
            p.set(bx + 3, by + 2, P.GOLD[4])
            p.line(bx, by, bx - 3, by + 4, BAG[2])
        if hat:
            p.hline(hx, hx + 3, hy - 1, CAP[0])
            p.hline(hx - 1, hx + 4, hy, CAP[1])
            p.set(hx + 1, hy, CAP[2])
            p.hline(hx - 2, hx, hy + 1, INK)
        if d == "r":
            p = p.flipped()
    else:
        rows = FRONT if d == "d" else BACK
        x0, y0 = 1, 23 - 2 - len(FRONT) - (bob if step else 0)
        for (h, s) in ((5, -1), (9, 1)):
            up = 1 if step and (f in (2, 3)) == (s < 0) else 0
            p.vline(x0 + h, 17, 21 - up, BEAK[2])
            p.hline(x0 + h - 1, x0 + h + 1, 22 - up, BEAK[0])
        p.grid(rows, pal, x0, y0)
        if bag:
            for i in range(9):
                p.set(x0 + 3 + i, y0 + 10 + i * 5 // 9, BAG[2])
            bx = x0 + (9 if d == "d" else 2)
            for y in range(4):
                for x in range(4):
                    p.set(bx + x, y0 + 13 + y, BAG[0] if y == 0 else BAG[1] if x < 3 else BAG[2])
        if hat:
            p.hline(x0 + 5, x0 + 8, y0 - 1, CAP[0])
            p.hline(x0 + 4, x0 + 9, y0, CAP[1])
            p.set(x0 + 6, y0, CAP[2])
            p.set(x0 + 7, y0, CAP[2])
            if d == "d":
                p.hline(x0 + 4, x0 + 9, y0 + 1, INK)
    p.outline(INK)
    return p


# --- the snail ---------------------------------------------------------------------------------------------------

SNAIL = [
    "K...K...............",
    "T...T...............",
    "T...T....CCCCC......",
    "TT.TT...CcccccC.....",
    ".TTTTT.CccCCCccC....",
    ".TTTTTTCcCcccCcC....",
    ".TtTTTTCcCcCcCcC....",
    ".TTTTTTCcCcCCCcC....",
    "..VVVTTCccCccccC....",
    "..VgVVTCCccCCCCC....",
    "..VVVVVTCCCCCCC.....",
    "..VgVVVTTCCCCTT.....",
    ".TVVVVTTTTTTTTTTT...",
    "TTTTTTTTTTTTTTTTTTt.",
    ".ttttttttttttttttttt",
]
SNAIL_FRONT = [
    "..K.....K...",
    "..T.....T...",
    "..T.CCC.T...",
    "..TTcccTT...",
    ".CcTTTTTcC..",
    ".CTTTTTTTC..",
    "CcTtTTTtTcC.",
    "CcTTTTTTTcC.",
    "CcVVTTTVVcC.",
    "CCVVVgVVVCC.",
    ".CVVVVVVVC..",
    "..VVVgVVV...",
    "..VVVVVVV...",
    ".TTTTTTTTT..",
    "ttttttttttt.",
]


def snail_frame(d, f):
    side = d in ("l", "r")
    p = Pix(24 if side else 16, 24)
    pal = {"T": rgba("c8b07a"), "t": rgba("96804e"), "C": rgba("8a4e2e"), "c": rgba("d08c4e"), "V": rgba("7a2f42"), "g": P.GOLD[3], "K": INK}
    rows = SNAIL if side else SNAIL_FRONT
    y0 = 23 - len(rows)
    if side:
        p.grid(rows, pal, 2, y0)
        if f == 1:
            # one eye goes for a wander
            p.set(2, y0, (0, 0, 0, 0))
            p.p[2, y0] = (0, 0, 0, 0)
            p.set(3, y0 + 1, INK)
        if d == "r":
            p = p.flipped()
    else:
        p.grid(rows, pal, 2, y0)
        if d == "u":
            for y in range(4, 13):
                for x in range(3, 12):
                    r = math.hypot(x - 7, y - 8)
                    if r < 5:
                        p.set(x, y0 + y - 1, pal["c"] if int(r + math.atan2(y - 8, x - 7) / 6.28 * 2) % 2 else pal["C"])
        elif f == 1:
            p.p[4, y0] = (0, 0, 0, 0)
            p.set(4, y0 + 1, INK)
    p.outline(INK)
    return p


def frames(nid):
    """All the poses of one of these people, or None for somebody from another file."""
    if nid == "goose":
        return {d + str(f): goose_frame(d, f) for d in "dulr" for f in range(6)}
    if nid == "crawley":
        return {d + str(f): snail_frame(d, f) for d in "dulr" for f in (0, 1)}
    if nid in HUMANS:
        import people
        return people.human_frames(HUMANS[nid], extras)
    return None


def grey(img):
    """The same picture with all the colour gone out of it."""
    out = img.copy()
    q = out.load()
    for y in range(out.size[1]):
        for x in range(out.size[0]):
            c = q[x, y]
            if c[3]:
                k = (c[0] * 0.3 + c[1] * 0.55 + c[2] * 0.15) / 255
                k = 0.16 + k * 0.72
                q[x, y] = (int(238 * k), int(236 * k), int(255 * k), c[3])
    return out


def variants(sprites):
    """The goose with its bag and in its hat, and whoever is still waiting in Wickby."""
    for (name, bag, hat) in (("goose_bag", True, False), ("goose_hat", True, True)):
        for d in "dulr":
            for f in range(6):
                p = goose_frame(d, f, bag, hat)
                sprites["npc.%s.%s%d" % (name, d, f)] = (p.img, p.w // 2, p.h - 2)
    for nid in STILL:
        for d in "dulr":
            img, ox, oy = sprites["npc.%s.%s0" % (nid, d)]
            for f in (0, 1):
                sprites["npc.%s_still.%s%d" % (nid, d, f)] = (grey(img), ox, oy)
    import faces
    for mood in faces.MOODS:
        sprites["portrait.goose_hat.%s" % mood] = (goose_face(mood, True).img, 0, 0)


# --- their faces ---------------------------------------------------------------------------------------------------

DOWN = ramp("5e5480", "9a92b4", "d4cede", "f2f0f8", "ffffff")
ORANGE = ramp("6a2a10", "a84a16", "e07a22", "f8a840", "ffd88a")
LEATHER = ramp("3a2014", "5e3820", "8a5830", "b07a44", "d8a468")
FELT = ramp("101c3a", "1e3260", "34548e", "4c70b0", "86a2d4")
SHELL = ramp("3a1c10", "6a3820", "a8683a", "d8985a", "f4c88e")
SLUG = ramp("5a4a2a", "8a7648", "c0a870", "dcc892", "f4e8c0")
WAIST = ramp("2e0e1a", "561c2e", "862f46", "b04c60", "da8490")


def goose_face(mood, hat=False):
    c = Clay(40, 40, steps=3)
    feathers = fur(1.5, 0.7, 5, 5.0, 2.0)
    c.cloth([(31, 12, 28), (34, 7, 33), (40, 4, 36)], DOWN, z=1, mid=3.1, look=feathers)
    stretch = {"surprised": -2.0, "angry": 1.5, "sad": 2.0, "worried": 0.8}.get(mood, 0.0)
    hy = 13.5 + stretch + (4.0 if hat else 0)
    c.limb([(20, 38, 8.4), (20.4, 30, 6.6), (20, 22 + stretch, 6.2)], DOWN, z=4, mid=3.3, gain=1.8, look=feathers)
    c.ball(20, hy, 9.4, 8.8, DOWN, z=9, rz=7, mid=3.3, gain=1.7, look=feathers)
    c.ball(13.6, hy + 4, 4.2, 3.8, DOWN, z=11, mid=3.2)
    c.ball(26.4, hy + 4, 4.2, 3.8, DOWN, z=11, mid=2.9)
    # a strap over the shoulder, and the bill in the middle of it all
    c.limb([(8.6, 34, 1.5), (17, 37.4, 1.6), (25, 40.6, 1.6)], LEATHER, z=14, mid=2.8)
    open_ = mood in ("angry", "surprised")
    if open_:
        c.ball(20, hy + 9.4, 4.4, 2.8, ORANGE, z=13, rz=3, mid=2.0)
    c.ball(20, hy + 5.4, 6.2, 3.9, ORANGE, z=15, rz=5, mid=2.9, shine=0.5)
    c.ball(20, hy + 3.2, 4.0, 3.4, ORANGE, z=15.6, rz=4, mid=3.1)
    if hat:
        c.slab([(12, hy - 7), (28, hy - 7), (27, hy - 13.4), (13, hy - 13.4)], FELT, z=19, mid=2.8, across=0.9)
        c.ball(20, hy - 13, 7.4, 2.2, FELT, z=18, mid=3.4)
        c.limb([(11.4, hy - 6.4, 1.1), (20, hy - 5.4, 1.3), (28.6, hy - 6.4, 1.1)], ramp("06080e", "10162a", "1a2444", "2c3c68", "4a5e94"), z=21, mid=2.6)
    p = c.done(line=0.5)
    y = int(round(hy))
    if open_:
        p.hline(17, 22, y + 9, P.RED[2])
        p.hline(18, 21, y + 10, P.RED[3])
    p.set(18, y + 3, ORANGE[0])
    p.set(21, y + 3, ORANGE[0])
    for i in range(-5, 6):
        # the line of the bill: geese always look a little as if they knew something
        up = {"happy": -abs(i) * 0.45 + 1.4, "sad": abs(i) * 0.35 - 0.2}.get(mood, 0.4 - abs(i) * 0.12)
        if not open_:
            p.set(20 + i - (1 if i > 0 else 0), int(round(y + 6.4 + up)), ORANGE[1])
    line = rgba("2a2036")
    for (x0, s) in ((13, 1), (25, -1)):
        if mood == "happy":
            for (dx, dy) in ((-1, 1), (0, 0), (1, 0), (2, 1)):
                p.set(x0 + dx, y - 1 + dy, line)
            continue
        tall = 4 if mood == "surprised" else 3
        for dy in range(tall):
            for dx in range(2 if mood != "surprised" else 3):
                p.set(x0 + dx, y - 2 + dy, line)
        p.set(x0 + (0 if s > 0 else 0), y - 2, P.WHITE)
        lid = {"neutral": (0, 0, 0, 0), "angry": (-1, 0, 1, 1), "sad": (1, 0, -1, -1), "worried": (0, -1, -1, -2)}.get(mood)
        if lid:
            for i, dy in enumerate(lid):
                x = x0 - 1 + i if s > 0 else x0 + 2 - i
                p.set(x, y - 3 + dy, DOWN[0])
                if mood == "angry":
                    p.set(x, y - 2 + dy, line)
    if hat:
        for (x, dy, col) in ((19, -10, 4), (20, -10, 3), (18, -9, 3), (21, -9, 2), (19, -9, 4), (20, -9, 4), (19, -8, 3), (20, -8, 2)):
            p.set(x, y + dy, P.GOLD[col])
        p.hline(13, 26, y - 7, P.GOLD[2])
    return p


def snail_face(mood):
    c = Clay(40, 40, steps=3)

    def coil(x, y):
        import numpy as np
        a = np.arctan2(y - 19, x - 25) / 6.2832
        r = np.hypot(x - 25, y - 19)
        return np.where(((r / 3.3 + a) % 1) < 0.24, -1.3, 0.2)
    c.ball(25, 19, 14.4, 14.6, SHELL, z=-4, rz=8, mid=2.9, gain=1.9, look=coil)
    c.cloth([(28, 11, 28), (32, 7, 32), (40, 4, 35)], WAIST, z=2, mid=2.7, folds=3, deep=0.4)
    c.limb([(18, 36, 7.0), (18, 28, 7.6), (18, 22, 8.0)], SLUG, z=4, mid=2.9, gain=1.7, look=rough(0.4, 3, 4))
    c.ball(18, 20, 9.6, 8.2, SLUG, z=7, rz=7, mid=3.0, gain=1.7, look=rough(0.35, 3, 6))
    lean = {"sad": 3.4, "worried": 1.2, "surprised": -3.0, "angry": 0.6}.get(mood, 0.0)
    for (s, x0) in ((-1, 13.4), (1, 22.6)):
        c.limb([(x0, 15, 2.2), (x0 + s * 1.6, 9 + lean * 0.6, 1.8), (x0 + s * 2.6, 5.4 + lean, 1.8)], SLUG, z=9, mid=2.9)
        c.ball(x0 + s * 2.8, 5.0 + lean, 3.7, 3.7, DOWN, z=13, mid=3.4, gain=1.4)
    c.slab([(12, 31), (17.4, 33), (15, 40), (10, 40)], LINENS, z=14, mid=3.4)
    c.slab([(24, 31), (18.6, 33), (21, 40), (26, 40)], LINENS, z=14, mid=3.0)
    p = c.done(line=0.5)
    line = rgba("2a2036")
    for (s, x0) in ((-1, 10), (1, 24)):
        y = int(round(4.6 + lean))
        if mood == "happy":
            for (dx, dy) in ((0, 1), (1, 0), (2, 0), (3, 1)):
                p.set(x0 + dx - (0 if s < 0 else 0), y + dy, line)
        else:
            px = x0 + (1 if s < 0 else 1)
            for dy in range(2 if mood != "surprised" else 3):
                p.set(px, y + dy, line)
                p.set(px + 1, y + dy, line)
            # his lids are never quite up
            for dx in range(-1, 4):
                p.set(px - 0 + dx, y - (2 if mood == "surprised" else 1), SLUG[1])
    dark = SLUG[0]
    if mood == "happy":
        for (x, dy) in ((13, 0), (14, 1), (15, 2), (16, 2), (17, 2), (18, 2), (19, 2), (20, 2), (21, 1), (22, 0)):
            p.set(x, 23 + dy, dark)
    elif mood in ("sad", "worried"):
        for (x, dy) in ((14, 1), (15, 0), (16, 0), (17, 0), (18, 0), (19, 0), (20, 0), (21, 1)):
            p.set(x, 24 + dy, dark)
    elif mood == "surprised":
        for (y, x0, x1) in ((23, 17, 19), (24, 16, 20), (25, 17, 19)):
            p.hline(x0, x1, y, dark)
    else:
        p.hline(14, 21, 24, dark)
        p.set(22, 23, dark)
    for y in (34, 37):
        p.set(17, y, P.GOLD[4])
        p.set(18, y, P.GOLD[2])
    return p


def coil_face(mood):
    """Nobody has ever seen all of him. There are two lights in there, and they're kinder than you'd think."""
    c = Clay(40, 40, steps=3)
    cloak = ramp("16121e", "2a2434", "423a50", "5e5470", "867a9a")
    pole = ramp("2e1c14", "4a2e20", "74492f", "a26c46", "cc965e")
    c.limb([(35.4, 40, 1.2), (34.6, 8, 1.1)], pole, z=-2, mid=2.8)
    c.cloth([(28, 12, 28), (32, 6, 34), (40, 2, 38)], cloak, z=1, mid=2.4, folds=6, deep=0.6)
    droop = {"sad": 1.5, "worried": 0.7, "surprised": -1.2, "happy": -0.4}.get(mood, 0)
    c.ball(20, 18 + droop, 13.2, 14.2, cloak, z=6, rz=9, mid=2.8, gain=1.8, look=rough(0.35, 4, 3))
    c.limb([(20, 3.6 + droop, 3.0), (24, 1.6 + droop, 1.6)], cloak, z=7, mid=2.8)
    c.ball(20, 20.4 + droop, 9.0, 10.2, ramp("06040a", "0a0812", "0e0c18", "14101f", "1c1628"), z=17, rz=3, mid=1.6, gain=0.8)
    p = c.done(line=0.5)
    y = int(round(20 + droop))
    glow = (P.LANTERN[3], P.LANTERN[4], P.LANTERN[5])
    for (x0, s) in ((14, 1), (23, -1)):
        if mood == "happy":
            for (dx, dy) in ((0, 1), (1, 0), (2, 0), (3, 1)):
                p.set(x0 + dx, y + dy, glow[1])
        else:
            tall = 3 if mood == "surprised" else 2
            for dy in range(tall):
                for dx in range(3):
                    if mood in ("sad", "worried") and dy == 0 and dx == (0 if s > 0 else 2):
                        continue
                    if mood == "angry" and dy == 0 and dx == (2 if s > 0 else 0):
                        continue
                    p.set(x0 + dx, y + dy, glow[1 if dy else 0])
            p.set(x0 + 1, y + 1, glow[2])
        for dx in range(-1, 4):
            p.set(x0 + dx, y + 4, (90, 54, 30, 90)) if mood != "surprised" else None
    # the lamp on his pole, a bit in front of everything
    for yy in range(4, 13):
        for xx in range(32, 38):
            edge = xx in (32, 37) or yy in (4, 12)
            p.set(xx, yy, P.GOLD[1 if xx == 37 or yy == 12 else 2] if edge else P.LANTERN[5 if 6 < yy < 10 and xx in (34, 35) else 4 if yy > 5 else 3])
    p.hline(33, 36, 3, P.GOLD[3])
    p.set(34, 2, P.GOLD[1])
    p.outline(INK)
    return p


LINENS = ramp("8c7c70", "bcae9e", "e2d8c8", "f6f0e4", "ffffff")


def portrait(nid, mood):
    """A face drawn here, or None for somebody whose face comes out of the same clay as everybody else's."""
    if nid == "goose":
        return goose_face(mood)
    if nid == "crawley":
        return snail_face(mood)
    if nid == "coil":
        return coil_face(mood)
    return None
