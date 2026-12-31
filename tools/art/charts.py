"""The two maps of the world (320x180): the sky with its isles, and the Night Road laid out like the face of a
clock. Every island carries something small you would know it by.
"""
import math

import numpy as np

from px import Pix, rgba, mix, smooth_noise
import palette as P
from houses import ramp, tone
from painter import Easel, halo, soft

INK = P.INK
ROCK = ramp("20142c", "3a2638", "5a3e44", "7e5c54", "a67e68", "ccaa88")
DARK = ramp("0e0a20", "1c1534", "2e2450", "44386e", "62548e", "8878b0")

LETTERS = {
    "k": rgba("1b1426"), "w": rgba("f4e6c4"), "W": rgba("c4a67e"), "y": P.LANTERN[4], "Y": P.LANTERN[5], "d": P.WOOD[1], "t": P.WOOD[2], "T": P.WOOD[4],
    "r": P.RED[2], "R": P.RED[4], "b": rgba("33486e"), "B": rgba("6f96c8"), "g": P.LEAF[1], "G": P.LEAF[3], "l": P.LEAF[5], "s": P.STONE[2], "S": P.STONE[4],
    "x": P.STONE[5], "p": P.VIOLET[2], "P": P.VIOLET[4], "c": P.CRYSTAL[2], "C": P.CRYSTAL[4], "i": P.ICE[2], "I": P.ICE[4], "o": P.EMBER[3], "O": P.EMBER[5],
    "v": P.SAND[4], "V": P.SAND[2], "m": P.MOSS[2], "M": P.MOSS[4], "e": P.TEAL[2], "E": P.TEAL[4], "f": P.PINK[3], "F": P.PINK[4], "a": P.GOLD[2], "A": P.GOLD[4],
    "n": P.WHITE, "h": rgba("a87c3e"), "H": rgba("e6c678"), "q": rgba("3a2c6e"),
}

STAMPS = {
    "house": ["...R...", "..Rrr..", ".Rrrrr.", "Rrrrrrr", ".wwyWk.", ".wdyWk."],
    "blue": ["....k..", "..BBkb.", ".BBbbb.", "BBbbbbb", ".wywWy.", ".wwdWW."],
    "tower": ["..P..", ".Ppp.", "Ppppp", ".SSs.", ".Sys.", ".SSs.", ".Sys.", ".SSs.", ".Sds."],
    "mill": ["T.....T", ".T.v.T.", "..TaT..", "..TWT..", ".T.W.T.", "T.wwW.T", "..wyW..", ".wwwWW.", ".wwdWW."],
    "hay": ["..HH..", ".HHhh.", "HHHhhh"],
    "tree": ["..lGG..", ".lGGGg.", "lGGGggg", "GGGgggg", ".Gggg..", "...t...", "...t..."],
    "pine": ["..l..", "..G..", ".lGg.", "..G..", ".GGg.", "lGGgg", "..t.."],
    "snowpine": ["..n..", "..I..", ".nEe.", "..E..", ".nEe.", "nEEee", "..t.."],
    "moontree": ["..nEE..", ".EEEEe.", "nEEEeee", ".EEeee.", "...s...", "...s..."],
    "moon": [".nnn.", "nnY..", "nn...", "nnY..", ".nnn."],
    "web": ["s..n..s", ".s.n.s.", "..nnn..", "nnnnnnn", "..nnn..", ".s.n.s.", "s..n..s"],
    "cocoon": [".nx.", "nnxs", "nnxs", ".xs."],
    "peak": ["....x....", "...xSs...", "..xSSss..", ".xSSsssk.", ".SSkkssk.", "SSSkkssss"],
    "crystals": ["...C...", "..Cc...", "..Cc.C.", "C.Cc.Cc", "Cc.cCcc", "CcCcCcc"],
    "mangrove": [".MMMm..", "MMMmmm.", ".MmmMMm", "...t.mm", "..tt.t.", ".t.t.t."],
    "lily": ["..F..", "MMMm.", ".Mmm."],
    "volcano": ["...oO....", "...OOo...", "..kOok...", ".kkoOkk..", ".kkkokkk.", "kkkkoOkkk"],
    "tomb": ["....v....", "...vvV...", "..vvvVV..", ".vvvkVVV.", "vvvvkVVVV"],
    "obelisk": [".v.", ".vV", ".vV", ".AV", ".vV", ".vV", "vvV"],
    "rocks": ["..P..", ".PPp.", ".PppP", "PPppp"],
    "star": ["..n..", ".nYn.", "nYYYn", ".nYn.", "..n.."],
    "portal": [".PEP.", "PnEEP", "PEEeP", "PEeep", "PEEeP", ".Pep."],
    "snowman": [".nx.", ".nx.", "nnnx", "nnxx"],
    "court": ["A.......A", "aAAAAAAAa", ".A.A.A.a.", ".A.A.A.a.", ".AkAkAka.", "aaaaaaaaa"],
    "stairs": ["......xS", "....xSSs", "..xSSsss", "xSSsssss"],
    "tablecloth": ["..y...y..", "..n.R.n..", "rRRRRRRRr", "rrRrRrRrr", ".t.....t."],
    "book": ["ww..ww.", "wwwwwww", "wWwwwWw", "wwWwWww", "rrrrrrr"],
    "whale": ["......P.P", ".PPPP..P.", "PPPPPPPp.", "PkPPPpp..", ".FFFpp..."],
    "bubble": [".nF.", "n..F", "F..P", ".FP."],
    "owltree": ["g.....g", "gg...gg", ".gGGGg.", ".GYGYG.", ".gGaGg.", "..ttt..", "..ttt.."],
    "tents": ["...y.....", "..RnR..E.", ".RnRnR.En", "RnRnRnREn", "RnRdRnREn"],
    "fangs": ["..S....", "..Ss..S", ".SSs.Ss", ".Sss.Ss", "SSsssSs"],
    "nightmill": ["k..T..k", ".T.y.T.", "..kTk..", "TT.T.TT", "..krk..", ".rrRrr.", ".rRyrr.", ".rRdrr."],
    "worry": [".s.s.s.", "ss.s.ss", ".ssSs..", "..sSss.", "...Ss..", "..SSs.."],
    "mirror": [".xIx.", "xInIx", "IInII", "InIiI", "xIiix", "x...x"],
    "organ": ["A.....A", "A.A.A.A", "A.A.A.A", "aAaAaAa", "ttttttt", "tnkntnk"],
    "sungate": ["...Y...", ".A.Y.A.", "A.YYY.A", "FYYYYYF", "FF.Y.FF", "FF...FF", "FF...FF"],
    "lamp": ["kkk", "yYy", "kkk", ".k.", ".k."],
    "hive": ["..HH...", ".Hhhh..", "HHhhhh.", "Hhhhhhh", "HHeehhh", "HheEhhh"],
    "hives": [".H..H.", "HhhHhh", "HkhHkh", "tttttt", "t....t"],
}


def stamp(p, name, x, base):
    """Puts a landmark with the middle of its foot at (x, base), with a dark line around it like everything in the game."""
    rows = STAMPS[name]
    w = max(len(r) for r in rows)
    x0, y0 = int(round(x - w / 2.0)), int(round(base)) - len(rows) + 1
    there = {(xx, yy) for yy, row in enumerate(rows) for xx, ch in enumerate(row) if ch != "."}
    for (xx, yy) in there:
        for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (xx + dx, yy + dy) not in there:
                p.set(x0 + xx + dx, y0 + yy + dy, INK)
    for (xx, yy) in there:
        p.set(x0 + xx, y0 + yy, LETTERS[rows[yy][xx]])


def chunk(p, cx, cy, w, top, rock, seed, lit=None):
    """A piece of land in the sky, seen a little from above. lit warms the underside when there is a fire below."""
    rx, ry = w / 2.0, w * 0.2
    for x in range(int(cx - rx), int(cx + rx) + 1):
        t = (x + 0.5 - cx) / rx
        if abs(t) >= 1:
            continue
        side = math.sqrt(1 - t * t)
        ragged = (smooth_noise(x, 3, 3, seed) - 0.5) * 1.6
        back, front = cy - ry * side + ragged * 0.4, cy + ry * side + ragged * 0.5
        long = side ** 1.15 * w * 0.66 * (0.3 + 0.7 * smooth_noise(x, 0, max(2.5, w / 6.0), seed + 1)) + 2 * smooth_noise(x, 7, 2, seed)
        for y in range(int(front), int(front + long) + 1):
            d = (y - front) / max(1.0, long)
            vein = smooth_noise(x + y * 0.4, y * 0.35, 3.2, seed + 2)
            k = 3.3 - d * 1.9 + (vein - 0.5) * 2.4 - t * 0.9
            c = tone(rock, k)
            if lit is not None and d > 0.6:
                c = mix(c, lit, (d - 0.6) * 0.9)
            p.set(x, y, c)
        for y in range(int(back), int(front) + 1):
            k = 2.5 - t * 0.45 - (y - cy) / ry * 0.35 + (smooth_noise(x, y * 1.8, 2.6, seed + 3) - 0.5) * 1.5
            if y >= int(front):
                k -= 1.2
            elif y == int(back):
                k += 0.7
            p.set(x, y, tone(top, k))


def thread(p, ax, ay, bx, by, bow=6.0, colour=None):
    """Lantern light strung from isle to isle."""
    colour = colour or P.LANTERN[3]
    n = int(math.hypot(bx - ax, by - ay))
    for i in range(1, n):
        t = i / n
        x = ax + (bx - ax) * t
        y = ay + (by - ay) * t + math.sin(t * math.pi) * bow
        c = p.get(int(x), int(y))
        if i % 4 == 0:
            p.set(int(x), int(y), mix(c, colour, 0.85))
            for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                q = p.get(int(x) + dx, int(y) + dy)
                p.set(int(x) + dx, int(y) + dy, mix(q, colour, 0.14))
        else:
            p.set(int(x), int(y), mix(c, colour, 0.12))


def drift(e, seed, colour, much, low=0.56):
    """Long banks of cloud, thin at the edges."""
    n = soft(e.x * 0.42, e.y * 1.5, 26, seed) * 0.7 + soft(e.x * 0.8, e.y * 2, 9, seed + 1) * 0.3
    e.wash(colour, np.clip((n - low) * 5, 0, 1) * much)


TOPS = {
    "meadow": P.GRASS, "town": P.GRASS, "fields": ramp("7c5a22", "a87c34", "cca24c", "e6c670", "f6e29c"), "forest": P.LEAF, "lune": P.TEAL,
    "silk": ramp("6a6078", "8c849a", "b4acbe", "d6d0dc", "f0ecf4"), "mine": P.STONE, "crystal": P.CRYSTAL, "swamp": P.MOSS,
    "cinder": ramp("2c1218", "54202a", "8a3024", "c0502a", "ec8a3e"), "crypt": P.BONE, "void": P.VIOLET, "rift": P.TEAL,
    "snow": ramp("6a86ac", "94b0d0", "c0d6ea", "e4f0fa", "ffffff"), "still": ramp("6e4a1a", "a2741e", "d2a032", "f2cc5c", "fff0a8"),
}

# region -> what stands on it: (landmark, across, up) from the middle, drawn from the back to the front
SIGHTS = {
    "hearthstead": (("tree", -9, -1), ("blue", 9, 0), ("lamp", -11, 3)),
    "lanternvale": (("tower", -8, -2), ("house", -14, 1), ("blue", 9, -1), ("house", 14, 2)),
    "haybarrow": (("mill", -9, 0), ("hay", 9, 0), ("hay", 6, 3)),
    "whisperwood": (("tree", -10, -1), ("pine", 6, -2), ("tree", 10, 1)),
    "lunewild": (("moon", 8, -4), ("moontree", -7, 0), ("moontree", 7, 2)),
    "silkthorn": (("web", -9, 1), ("cocoon", 8, 0), ("cocoon", 11, 2)),
    "anvilheart": (("peak", -8, 1), ("peak", 9, 0), ("house", 12, 3)),
    "prismdeep": (("crystals", -7, 1), ("crystals", 8, 2)),
    "mirefen": (("mangrove", -9, 1), ("lily", 8, 1), ("mangrove", 11, 0)),
    "cinder": (("volcano", 9, 1), ("obelisk", -9, 1)),
    "ossuary": (("tomb", -10, 1), ("obelisk", 9, 1), ("obelisk", 13, 2)),
    "starfall": (("rocks", -9, 1), ("star", 9, -3), ("rocks", 10, 3)),
    "seam": (("portal", -9, 1), ("rocks", 10, 1)),
    "frostbell": (("snowpine", -7, 0), ("snowman", 7, 2), ("snowpine", 9, -1)),
    "stillcourt": (("court", -11, 3), ("court", 11, 3)),
    "wickby": (("hive", -9, 0), ("tree", 9, -1), ("hives", 8, 2)),
}
# not painted with the others: the painting is older than anybody's memory of it
FORGOTTEN = "wickby"


def world_map(regions, routes):
    e = Easel(320, 180)
    e.sky(["120c2c", "1c1440", "2a1e54", "3c2a66", "523a78"], 180, 0)
    e.band("6a58a8", 0.5, 0.36, 0.3, 9, 0.46)
    drift(e, 21, "5e4a8c", 0.6)
    drift(e, 33, "7e64a4", 0.35, 0.64)
    e.stars(150, 260, 7, 0.9)
    sc = regions["stillcourt"]
    # the sunset, kept where he put it
    e.glow(sc["x"], sc["y"] + 6, 96, 52, "f08a48", 0.72, 1.5)
    e.glow(sc["x"], sc["y"] + 4, 46, 28, "ffd890", 0.75, 1.6)
    e.rays(sc["x"], sc["y"] + 2, "ffe0a0", 0.22, 4, 100, 10)
    p = e.done()
    for a, b in routes:
        if a in regions and b in regions:
            thread(p, regions[a]["x"], regions[a]["y"] + 2, regions[b]["x"], regions[b]["y"] + 2)
    for rid, r in sorted(regions.items(), key=lambda q: q[1]["y"]):
        if rid == FORGOTTEN:
            continue
        w = 28 if r["side"] else 34
        if rid in ("lanternvale", "stillcourt"):
            w = 42
        warm = {"cinder": P.EMBER[4], "stillcourt": P.LANTERN[3]}.get(rid)
        chunk(p, r["x"], r["y"] + 3, w, TOPS.get(r["set"], P.GRASS), ROCK, len(rid) * 3 + r["x"], warm)
        for (what, dx, up) in SIGHTS.get(rid, ()):
            stamp(p, what, r["x"] + dx, r["y"] + 3 + up)
    compass(p, 299, 158)
    return p


def forgotten(regions, remembered):
    """The sixteenth isle by itself, to be laid over the painting once somebody has found it. With its lantern lit,
    it hangs on the same string of lights as all the others."""
    p = Pix(320, 180)
    r, near = regions[FORGOTTEN], regions["hearthstead"]
    if remembered:
        thread(p, r["x"] + 12, r["y"] + 4, near["x"] - 15, near["y"] + 2, 5)
    chunk(p, r["x"], r["y"] + 3, 30, P.GRASS, ROCK, 61)
    for (what, dx, up) in SIGHTS[FORGOTTEN]:
        stamp(p, what, r["x"] + dx, r["y"] + 3 + up)
    return p


def compass(p, cx, cy):
    """A small brass rose in the corner, because every map needs one."""
    for k in range(4):
        dx, dy = ((0, -1), (1, 0), (0, 1), (-1, 0))[k]
        long = 12 if k % 2 == 0 else 10
        for i in range(long):
            half = 2.4 * (1 - i / long)
            for s in range(-int(half), int(half) + 1):
                c = P.GOLD[4] if s < 0 or (s == 0 and i % 2 == 0) else P.GOLD[2]
                p.set(cx + dx * i + (s if dx == 0 else 0), cy + dy * i + (s if dy == 0 else 0), c)
        for i in range(1, 5):
            p.set(cx + (1 if k in (0, 1) else -1) * i, cy + (1 if k in (1, 2) else -1) * i, P.GOLD[3])
    p.rect(cx - 1, cy - 1, 3, 3, P.LANTERN[4])
    p.set(cx, cy, P.WHITE)
    for (dx, dy) in ((-1, 0), (-1, 1), (-1, 2), (-1, 3), (0, 1), (1, 2), (2, 0), (2, 1), (2, 2), (2, 3)):
        p.set(cx + dx, cy - 18 + dy, P.GOLD[4])


NIGHT_TOPS = {
    "stair": ramp("262038", "3c3654", "5c5678", "7e78a6", "b0aad0"), "table": ramp("4a1420", "7c222c", "b03a3e", "d8645a", "f4a688"),
    "book": ramp("7a6a4e", "a8946c", "d0bc90", "ecdcb4", "fffaf0"), "dream": ramp("4c3c84", "6e5cac", "9a88d0", "c8b4e4", "fcf0f6"),
    "owl": ramp("101e26", "1c323a", "2c4a46", "44665a", "6c8c74"), "market": ramp("2c2440", "463a60", "625488", "8878b0", "b8a8dc"),
    "gulf": ramp("08060c", "120e1a", "1e1828", "30283c", "4a4058"), "mill": ramp("4a1c18", "74342a", "9a5644", "c48c74", "ecd4c0"),
    "worry": ramp("26222e", "3c3646", "585062", "786e84", "a094ac"), "rime": ramp("5a6e90", "8ca4c4", "bcd2e8", "e4f0fa", "ffffff"),
    "choir": ramp("1c2c3c", "2e4858", "4c6c7c", "7c9aa8", "b8d0d8"), "dawn": ramp("8a4e5e", "c47e80", "eab0a0", "f6dc94", "fff6d2"),
}

HOURS = {
    "stair": (("stairs", -8, 2), ("lamp", 9, 1)), "table": (("tablecloth", -9, 2), ("lamp", 9, 0)), "book": (("book", -8, 2), ("book", 9, 1)),
    "dream": (("whale", -8, 0), ("bubble", 9, -2)), "owl": (("owltree", -8, 1), ("pine", 9, 1)), "market": (("tents", -8, 2), ("tents", 9, 0)),
    "gulf": (("fangs", -8, 2), ("fangs", 9, 2)), "mill": (("nightmill", -8, 1), ("hay", 9, 2)), "worry": (("worry", -8, 1), ("worry", 9, 2)),
    "rime": (("mirror", -8, 1), ("snowpine", 9, 1)), "choir": (("organ", -8, 2), ("pine", 9, 0)), "dawn": (("sungate", -9, 2), ("sungate", 9, 2)),
}


def clock_pos(hour):
    a = math.radians(hour * 30)
    return 160 + 118 * math.sin(a), 94 - 70 * math.cos(a)


def night_map(hours):
    """The second painting of the map: the night, drawn as the face of a great clock."""
    e = Easel(320, 180)
    e.sky(["05040f", "0b0920", "130f30", "1c1640", "281e50"], 180, 0)
    e.band("4a3e88", 0.6, -0.4, 0.34, 13, 0.5)
    drift(e, 41, "352a62", 0.55)
    e.stars(230, 300, 21, 1.0)
    # the face: a wide ring of paler night
    d = np.hypot((e.x - 160) / 118, (e.y - 94) / 70)
    e.wash("6a5cb4", np.clip(1 - np.abs(d - 0.94) * 13, 0, 1) * 0.24)
    e.wash("4a3f8c", np.clip(1 - d, 0, 1) ** 0.6 * 0.24)
    # the morning, waiting just past twelve
    e.glow(160, 6, 110, 44, "f09a70", 0.6, 1.6)
    e.glow(160, 4, 50, 22, "ffe0a0", 0.65, 1.6)
    e.rays(160, 0, "ffe8b8", 0.2, 6, 90, 10)
    p = e.done()
    for k in range(1440):
        a = k * math.pi / 720
        for r, much in ((1.0, 0.5), (0.965, 0.24)):
            x, y = int(160 + 118 * r * math.sin(a)), int(94 - 70 * r * math.cos(a))
            p.set(x, y, mix(p.get(x, y), rgba("9a8ae0"), much if k % 2 else 0))
    for h in range(60):
        a = math.radians(h * 6)
        for i in range(12 if h % 5 == 0 else 5):
            r = 0.955 - i * 0.008
            x, y = int(160 + 118 * r * math.sin(a)), int(94 - 70 * r * math.cos(a))
            p.set(x, y, mix(p.get(x, y), rgba("c8b8f4"), 0.75 if h % 5 == 0 else 0.3))
    # the sun's road from hour to hour
    for h in range(1, 12):
        ax, ay = clock_pos(h)
        bx, by = clock_pos(h + 1)
        n = int(math.hypot(bx - ax, by - ay))
        for i in range(1, n):
            t = i / n
            mx, my = ax + (bx - ax) * t, ay + (by - ay) * t
            dx, dy = mx - 160, my - 94
            far = math.hypot(dx, dy) or 1
            bow = math.sin(t * math.pi) * 5
            x, y = int(mx + dx / far * bow), int(my + dy / far * bow * 0.6)
            p.set(x, y, mix(p.get(x, y), P.LANTERN[3], 0.85 if i % 4 == 0 else 0.14))
    for rid, hour, tile in sorted(hours, key=lambda q: clock_pos(q[1])[1]):
        if hour <= 0:
            continue
        x, y = clock_pos(hour)
        chunk(p, int(x), int(y) + 3, 32, NIGHT_TOPS.get(tile, P.STONE), DARK, hour * 7, P.LANTERN[3] if tile == "dawn" else None)
        for (what, dx, up) in HOURS.get(tile, ()):
            stamp(p, what, int(x) + dx, int(y) + 3 + up)
    # in the middle, where the hand turns: a brass boss with a crescent on it
    halo(p, 160, 94, 20, 18, P.LANTERN[3], 0.35)
    for y in range(-6, 7):
        for x in range(-6, 7):
            q = math.hypot(x, y)
            if q <= 6.2:
                p.set(160 + x, 94 + y, tone(P.GOLD, 2.6 - (x + y) * 0.22 - (1.2 if q > 5 else 0)))
    for y in range(-3, 4):
        for x in range(-3, 4):
            if math.hypot(x, y) <= 3.2 and math.hypot(x - 1.4, y + 0.6) > 2.7:
                p.set(160 + x, 94 + y, rgba("fbf6e4"))
    return p


def fog():
    """What lies over a place nobody has told you about yet."""
    p = Pix(46, 34)
    colours = ramp("1a1434", "2a2150", "3c3068", "52447e", "6e5e98")
    puffs = [(13, 17, 9), (24, 13, 10), (34, 18, 8), (19, 22, 9), (30, 23, 8), (8, 21, 6), (39, 22, 5), (24, 27, 6)]
    for y in range(34):
        for x in range(46):
            best = None
            for (cx, cy, r) in puffs:
                dx, dy = (x + 0.5 - cx) / (r * 1.2), (y + 0.5 - cy) / r
                if dx * dx + dy * dy <= 1 and (best is None or cy > best[0]):
                    best = (cy, dx, dy)
            if best is None:
                continue
            _, dx, dy = best
            k = 2.0 - dy * 1.5 - dx * 0.5
            k = math.floor(k * 2 + (((x * 2 + y * 3) % 4) + 0.5) / 4) / 2
            p.set(x, y, tone(colours, k))
    return p


def node(on):
    """The great lantern of a place, small enough for a map."""
    p = Pix(12, 15)
    frame = ramp("2a2238", "443a56", "665a7c", "8e82a6")
    glass = P.LANTERN if on else ramp("1c1830", "2a2444", "3a3258", "4a4270", "5c5286", "6e649c")
    p.hline(5, 6, 0, frame[3])
    p.hline(4, 7, 1, frame[2])
    p.hline(2, 9, 2, frame[3])
    p.hline(1, 10, 3, frame[1])
    for y in range(4, 12):
        for x in range(2, 10):
            if x in (2, 9):
                c = frame[2 if x == 2 else 1]
            else:
                c = glass[max(0, min(5, int(round(5.2 - abs(x - 5.2) * 0.9 - abs(y - 8) * 0.55))))]
            p.set(x, y, c)
    p.hline(1, 10, 12, frame[2])
    p.hline(2, 9, 13, frame[0])
    p.outline(INK)
    return p


def build(sprites, regions, routes, hours):
    sprites["map.world"] = (world_map(regions, routes).img, 0, 0)
    sprites["map.night"] = (night_map(hours).img, 0, 0)
    sprites["map.fog"] = (fog().img, 0, 0)
    from sagafolk import grey
    x, y = regions[FORGOTTEN]["x"], regions[FORGOTTEN]["y"]
    for remembered in (False, True):
        isle = forgotten(regions, remembered).img
        box = isle.getbbox()
        cut = isle.crop(box)
        sprites["map.forgotten" if remembered else "map.forgotten.grey"] = (cut if remembered else grey(cut), x - box[0], y - box[1])
    for on in (False, True):
        sprites["map.node_lit" if on else "map.node"] = (node(on).img, 0, 0)
