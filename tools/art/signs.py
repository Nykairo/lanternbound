"""The smallest pictures of the interface, set pixel by pixel: the heart and the spark on the hero's plate, locks,
stars, the lantern that points at a line of a menu, and the four skills.
"""
import math

from px import Pix, mix
import palette as P

INK = P.INK
W = P.WHITE


def grid(rows, colours, w=None, h=None, ox=1, oy=1):
    """Letters to pixels, with a dark line round the outside."""
    p = Pix(w or max(len(r) for r in rows) + 2, h or len(rows) + 2)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in colours:
                p.set(x + ox, y + oy, colours[ch])
    p.outline(INK)
    return p


def heart():
    return grid([".54.44.",
                 "5W44443",
                 "5444433",
                 ".44433.",
                 "..433..",
                 "...3..."], {"5": P.RED[5], "4": P.RED[4], "3": P.RED[3], "W": W})


def spark():
    return grid(["..wtt.",
                 "..wt..",
                 ".wtt..",
                 ".wtttd",
                 "...td.",
                 "..td..",
                 "..d..."], {"w": W, "t": P.TEAL[4], "d": P.TEAL[3]})


def lock():
    return grid(["..ss..",
                 ".s..S.",
                 ".s..S.",
                 "gGGGGd",
                 "gGkkGd",
                 "gGkkGd",
                 "Gddddd"], {"s": P.STONE[4], "S": P.STONE[3], "g": P.GOLD[4], "G": P.GOLD[3], "d": P.GOLD[1], "k": INK})


def mended():
    return grid(["..ggg..",
                 ".gGGGW.",
                 "gGGGWGd",
                 "gWGWGGd",
                 "gGWGGGd",
                 ".GGGGd.",
                 "..ddd.."], {"g": P.GRASS[5], "G": P.GRASS[4], "d": P.GRASS[2], "W": W})


def glimmer():
    return grid(["..gg..",
                 ".gWgG.",
                 "gWgGGd",
                 "ggGGGd",
                 ".GGGd.",
                 "..dd.."], {"g": P.GOLD[4], "G": P.GOLD[3], "d": P.GOLD[1], "W": W})


def cursor():
    """The little lantern in front of whatever is picked."""
    return grid(["..bb..",
                 ".GGGG.",
                 "GwwwwD",
                 "GwWWwD",
                 "GwWWwD",
                 "GowwoD",
                 ".DDDD."], {"b": P.GOLD[2], "G": P.GOLD[3], "D": P.GOLD[1], "w": P.LANTERN[4], "W": W, "o": P.LANTERN[3]})


def pin():
    return grid([".rrr.",
                 "rWrrR",
                 "rrrRR",
                 ".rRR.",
                 "..s..",
                 "..s.."], {"r": P.RED[4], "R": P.RED[2], "W": P.RED[5], "s": P.STONE[4]})


def star(c):
    """One star of the difficulty, lit from the upper left."""
    p = Pix(12, 12)
    pts = [(6 + math.cos(-math.pi / 2 + k * math.pi / 5) * (5 if k % 2 == 0 else 2.2),
            6 + math.sin(-math.pi / 2 + k * math.pi / 5) * (5 if k % 2 == 0 else 2.2)) for k in range(10)]
    for y in range(12):
        for x in range(12):
            inside = False
            j = len(pts) - 1
            for k in range(len(pts)):
                (xi, yi), (xj, yj) = pts[k], pts[j]
                if (yi > y + 0.5) != (yj > y + 0.5) and x + 0.5 < (xj - xi) * (y + 0.5 - yi) / (yj - yi) + xi:
                    inside = not inside
                j = k
            if inside:
                d = x + y * 1.3
                p.set(x, y, mix(c, W, 0.42) if d < 10.4 else c if d < 14.6 else mix(c, INK, 0.28))
    p.outline(INK)
    return p


# --- the four skills ---------------------------------------------------------------------------------------------

def flare():
    """Lantern Flare: light going off in every direction."""
    p = Pix(16, 16)
    far, near = P.LANTERN[3], P.LANTERN[4]
    for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for r in range(3, 7):
            p.set(7 + dx * r, 7 + dy * r, near if r < 6 else far)
            if r < 5:
                p.set(7 + dx * r + dy, 7 + dy * r + dx, far)
                p.set(7 + dx * r - dy, 7 + dy * r - dx, far)
    for (dx, dy) in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        for r in (3, 4):
            p.set(7 + dx * r, 7 + dy * r, near if r == 3 else far)
    for y in range(-3, 4):
        for x in range(-3, 4):
            d = math.hypot(x, y)
            if d < 3.3:
                p.set(7 + x, 7 + y, W if d < 1.6 else P.LANTERN[5] if d < 2.6 else near)
    p.outline(INK)
    return p


def ember():
    """Ember Bolt: a coal with its tail behind it."""
    p = Pix(16, 16)
    e = P.EMBER
    # the tail gets wider and hotter toward the coal
    for y in range(16):
        for x in range(16):
            along = ((x - 0.5) + (14.5 - y)) / 2
            aside = abs((x - 0.5) - (14.5 - y))
            if 0 <= along <= 9.5 and aside <= 0.6 + along * 0.44 + (0.5 if (x * 3 + y) % 5 == 0 else 0):
                p.set(x, y, e[max(1, min(4, int(1 + along * 0.42 - aside * 0.35 + 0.4)))])
    for y in range(-4, 5):
        for x in range(-4, 5):
            d = math.hypot(x, y)
            if d <= 3.7:
                lit = d + (x + y) * 0.22
                p.set(10 + x, 5 + y, W if lit < 0.9 else P.LANTERN[5] if lit < 2.0 else P.LANTERN[4] if lit < 2.9 else e[4] if lit < 3.8 else e[3])
    for (x, y) in ((3, 7), (8, 13), (1, 9)):
        p.set(x, y, e[3])
    p.outline(INK)
    return p


def wind():
    """Second Wind: a heart that gets better."""
    p = grid(["..aa...bb..",
              ".aWab.bbbc.",
              "aWaabbbbbcc",
              "aaabbwbbbcc",
              "aabbwwwbbcc",
              ".abbbwbbcc.",
              "..bbbbbcc..",
              "...bbbcc...",
              "....bcc....",
              ".....c....."], {"a": P.RED[5], "b": P.RED[4], "c": P.RED[2], "W": W, "w": W}, 16, 16, 2, 4)
    g, l = P.GRASS[5], P.GRASS[4]
    for (x, y, c) in ((8, 1, g), (9, 1, g), (10, 1, l), (11, 2, l), (11, 3, l), (13, 3, g), (14, 4, l), (3, 13, g), (2, 12, l), (1, 11, l), (13, 13, g), (12, 14, l)):
        if not p.get(x, y)[3] or p.get(x, y)[:3] == INK[:3]:
            p.set(x, y, c)
    return p


def dawn():
    """Dawn Burst: the sun, all at once."""
    p = Pix(16, 16)
    near, far = P.LANTERN[4], P.LANTERN[3]
    for k in range(16):
        # two pixels wide up, down and to the sides; one across the corners
        if k < 3 or k > 12:
            c = far if k in (0, 15) else near
            for (x, y) in ((7, k), (8, k), (k, 7), (k, 8)):
                p.set(x, y, c)
        if k in (1, 2, 3, 12, 13, 14):
            c = far if k in (1, 14) else near
            p.set(k, k, c)
            p.set(k, 15 - k, c)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            if d <= 4.7:
                lit = d + (x + y - 15) * 0.13
                p.set(x, y, W if lit < 1.9 else P.LANTERN[5] if lit < 3.4 else P.LANTERN[4] if lit < 4.6 else P.LANTERN[2])
    p.outline(INK)
    return p


EMOTES = {
    "excl": (["..RR..",
              "..RR..",
              "..RR..",
              "..Rr..",
              "......",
              "..Rr.."], {"R": P.RED[3], "r": P.RED[2]}),
    "question": ([".BBBb.",
                  "BB..Bb",
                  "....Bb",
                  "..BBb.",
                  "......",
                  "..Bb.."], {"B": P.CRYSTAL[2], "b": P.CRYSTAL[1]}),
    "heart": ([".RR.RR.",
               "RwwRRRr",
               "RwRRRRr",
               ".RRRRr.",
               "..RRr..",
               "...r..."], {"R": P.RED[3], "r": P.RED[2], "w": P.RED[5]}),
    "music": (["..KKKKK",
               "..K...K",
               "..K...K",
               ".VK..VK",
               "VVK.VVK",
               ".V...V."], {"K": INK, "V": P.CRYSTAL[1]}),
    "sweat": (["..B......",
               ".BBb.....",
               ".BBBb..B.",
               "BwBBb.BBb",
               "BwBBb.Bbb",
               ".BBb...b."], {"B": P.CRYSTAL[3], "b": P.CRYSTAL[2], "w": W}),
    "dots": ([".......",
              ".......",
              "KK.KK.KK",
              "KK.KK.KK"], {"K": P.STONE[1]}),
    "anger": ([".R...R.",
               ".R...R.",
               "RR...RR",
               ".......",
               "RR...RR",
               ".R...R."], {"R": P.RED[3]}),
    "spark": (["...Y...",
               "...Y...",
               "..YyY..",
               "YYywyYY",
               "..YyY..",
               "...Y..."], {"Y": P.LANTERN[3], "y": P.LANTERN[4], "w": W}),
}


def emote(name):
    """A round little speech bubble with a feeling in it."""
    p = Pix(15, 15)
    paper, shade = (255, 252, 243, 255), (221, 211, 214, 255)
    for y in range(1, 11):
        inset = 2 if y in (1, 10) else 1 if y in (2, 9) else 0
        for x in range(1 + inset, 14 - inset):
            p.set(x, y, shade if y >= 9 or x >= 13 - inset else paper)
    for x, y in ((6, 11), (7, 11), (8, 11), (6, 12), (7, 12), (6, 13)):
        p.set(x, y, shade if x > 6 else paper)
    rows, colours = EMOTES[name]
    left = (15 - max(len(r) for r in rows)) // 2
    top = 1 + (9 - len(rows)) // 2 + (len(rows) < 6)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in colours:
                p.set(left + x, top + y, colours[ch])
    p.outline(INK)
    return p


def build(sprites):
    for name in EMOTES:
        sprites["ui.emote." + name] = (emote(name).img, 6, 14)
    sprites["ui.cursor"] = (cursor().img, 0, 1)
    sprites["ui.pin"] = (pin().img, 0, 0)
    for name, p in (("heart", heart()), ("spark", spark()), ("lock", lock()), ("mended", mended()), ("glimmer", glimmer())):
        sprites["ui.icon." + name] = (p.img, 0, 0)
    for i, c in enumerate(("7cb54f", "62b6df", "f2cb52", "ef7f62", "c77dff")):
        sprites["ui.icon.rank%d" % i] = (star(tuple(int(c[k:k + 2], 16) for k in (0, 2, 4)) + (255,)).img, 0, 0)
    for i, fn in enumerate((flare, ember, wind, dawn)):
        sprites["skill.%d" % i] = (fn().img, 0, 0)
