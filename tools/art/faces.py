"""The talking portraits (40x40): everyone's face up close, sculpted like the great foes and lit from the same side.

A portrait is a bust of clay (head, hair, clothes, hats), then eyes, brows and a mouth drawn on it by hand for each
mood, then whatever is worn in front of the eyes. Who wears what stands in the tables the little figures are made
from, so nobody has one coat in the world and another in the talking box.
"""
import math

import numpy as np

from px import Pix, rgba, mix, hash2, smooth_noise
import attire
import palette as P
from clay import Clay, fur, rough, scales, both, noise
from houses import ramp, tone

INK = P.INK
PW = 40
MOODS = ("neutral", "happy", "sad", "angry", "surprised", "worried")
CX, CY = 20, 19

SKINS = {
    "pale": ramp("845458", "c08c7e", "eec4a8", "fbe0ca", "fff4e8"), "fair": ramp("84483e", "c28464", "ecb690", "f9d6b4", "fff0da"),
    "tan": ramp("643626", "9c5e3e", "cc8e5a", "e4b27e", "f6d4a8"), "brown": ramp("44221e", "704430", "9c6848", "bc8860", "d8ae86"),
    "dark": ramp("2a1618", "472c26", "684432", "886048", "aa8466"), "green": ramp("2e5428", "508042", "80b462", "a4d482", "cdf0ac"),
    "frog": ramp("28501f", "467a34", "76aa54", "9ccc74", "c8ec9c"), "ghost": ramp("6a90b2", "98bcd8", "c4e0f2", "e4f4fe", "ffffff"),
    "paper": ramp("86765a", "b4a480", "e0d4b2", "f4ecd2", "fffaec"), "moon": ramp("64749c", "9caccc", "d2dcee", "eef2fc", "ffffff"),
    "dusk": ramp("56365e", "88608c", "ba94b8", "d6b8d4", "f0dcee"),
}
CLOTH_DARK, CLOTH_LIGHT = (26, 16, 44, 255), (255, 244, 220, 255)
WHITE = ramp("6c6880", "a4a0b4", "d6d2e0", "f2eff6", "ffffff")
LINEN = ramp("8c7c70", "bcae9e", "e2d8c8", "f6f0e4", "ffffff")
STEEL = ramp("33324a", "565470", "82809a", "b0aec4", "dcdae8", "ffffff")
BRASS = ramp("5c3a10", "96661c", "cc972c", "f0c850", "fff0a8")
STRAW = ramp("6c4a1e", "a47630", "d2a44c", "ecca7a", "fbe8b0")
WOOD = ramp("3a2018", "5e3624", "885236", "b0744c", "d49c6c")
RED = ramp("4a1020", "7e2030", "b83a40", "de6654", "f8a07c")
BLACK = ramp("0c0a14", "1a1624", "2c263a", "46405a", "6a6284")
VIOLET = ramp("24143e", "40266c", "64429c", "8e6cc4", "c0a4e4")
NAVY = ramp("0e1a36", "1a2c56", "2c4680", "4c6cac", "86a2d4")
PINK = ramp("6c2c4c", "a84c74", "e07ea4", "f4acc4", "ffdce6")
LEAF = ramp("16361e", "28582a", "468a3a", "72b250", "acd87c")
GLOWING = ramp("b25a17", "e08a22", "f6b93b", "ffe07a", "fff6d2")
BONE = ramp("5e5048", "94846e", "c4b496", "e6dcc0", "fffbec")

IRIS = {
    "odile": "4a78b8", "young_odile": "4a78b8", "tamsin": "3f9a4a", "bramble": "6a5a9a", "brin": "3a6aa8", "pell": "8a5a2a", "garran": "a8642a",
    "quill": "2f9a90", "rook": "6a8a9a", "sexton": "c89a3a", "ashlo": "8a8a9a", "tuck": "3a8ac8", "fenn": "4a9ad8", "sable": "d09a30",
    "elm": "6a9a3a", "ysolde": "4a9ae8", "orrin": "a85a1a", "delva": "7a9a3a", "sel": "a84a2a", "brakka": "d87a20", "tinsel": "4a9ae8",
    "vigil": "c8902a", "ama": "4a8ad0", "gloam": "8a6ad8", "hollis": "6a8a4a", "nan": "8a6aa8", "moon": "7a9ae0", "dauntless": "6a6a5a",
    "wenna": "7a6a4a", "nocturne": "e8c84a", "fizzle": "d8a030", "gizzle": "d8a030", "crier": "3a6aa8", "vask": "a87a30", "hobb": "7a5a2a", "briar": "4a9a5a",
    "ledger": "7a4ab8", "gus": "5a8a4a", "twirl": "c85a8a", "kelp": "3a8ac8", "dunn": "a8702a", "bumble": "3aa8a0", "jem": "4a9a4a",
    "linnet": "3f9a4a", "hester": "4a78b8", "barnaby": "4a78b8", "ambrose": "6a8a4a", "hettie": "5a8a5a", "lottie": "5a8a5a", "thimble": "7a5a3a",
    "dunstan": "6a6a4a", "dobbin": "4a9ad8", "halden": "4a6a8a", "pottle": "5a6a5a", "posy": "4a9ad8", "ruth": "8a5a2a", "corin": "4a8a7a", "ines": "8a6a2a", "tamber": "6a7a9a",
    "reed": "6a8a9a", "maud": "3a6aa8", "dorrin": "a85a1a", "skarn": "d87a20", "hattie": "3a8ac8", "wilf": "7a6a4a", "townsfolk_a": "7a6a4a", "townsfolk_b": "4a8a5a", "townsfolk_c": "6a4a2a", "sting": "a83a3a", "aurel": "e0b040", "toque": "8a4a2a", "newcomer": "6a7a9a", "nix": "b84a6a",
}


def hues(c):
    """Five steps from one colour: deeper toward violet, brighter toward candle light."""
    return [mix(c, CLOTH_DARK, 0.62), mix(c, CLOTH_DARK, 0.32), c, mix(c, CLOTH_LIGHT, 0.24), mix(c, CLOTH_LIGHT, 0.52)]


def cap(c, cx, cy, rx, ry, colours, z, keep, **kw):
    """A ball of which only a piece is there: hair down to the hairline, a helmet down to its rim."""
    d = getattr(c, "D", 0)
    was = [a.copy() for a in (c.z, c.k, c.mat, c.part)]
    part = c.ball(cx, cy, rx, ry, colours, z=z, **kw)
    gone = (c.part == part) & ~keep(c.x - d, c.y - d)
    for now, old in zip((c.z, c.k, c.mat, c.part), was):
        now[gone] = old[gone]
    return part


def both_sides(c, pts, colours, **kw):
    """The same limb on the left and on the right."""
    c.limb(pts, colours, **kw)
    c.limb([(40 - q[0],) + tuple(q[1:]) for q in pts], colours, **kw)


def lock(angle=1.45, much=0.75, seed=1):
    return fur(angle, much, seed, 8.0, 1.8)


# --- the bust ------------------------------------------------------------------------------------------

def shoulders(c, colours, folds=5, deep=0.5, wide=0):
    """They bulge toward us, so they start far back: whatever somebody has on lies in front of them."""
    c.cloth([(28.5, 15, 25), (30.5, 9 - wide, 31 + wide), (33.5, 4 - wide, 36 + wide), (40, 1 - wide, 39 + wide)], colours, z=-5, folds=folds, deep=deep,
            mid=2.5, gain=1.8, look=rough(0.25, 4, 5))


def neck(c, skin):
    c.limb([(20, 25, 4.0), (20, 32, 4.4)], skin, z=3, mid=1.3, gain=1.2)


def head(c, skin, wide=0.0):
    part = c.ball(20, 18.4, 9.5 + wide, 9.6, skin, z=10, rz=7, mid=2.45, gain=1.6)
    c.ball(20, 22.4, 7.9 + wide, 7.4, skin, z=10.3, rz=6.6, mid=2.45, gain=1.6, part=part)
    for s in (-1, 1):
        c.ball(20 + s * (9.7 + wide), 20.4, 1.9, 2.8, skin, z=7, mid=2.3 if s < 0 else 1.7)
    return part


def locks_of(c):
    """Five steps for hair. White and very fair hair needs the room below it, or it has no shadows at all."""
    r = hues(c)
    light = (c[0] * 3 + c[1] * 6 + c[2]) / 10.0
    if light > 170:
        cool = mix(c, rgba("8c86b4"), 0.5) if max(c[:3]) - min(c[:3]) < 40 else mix(c, rgba("a86a3c"), 0.42)
        r = [mix(cool, CLOTH_DARK, 0.4), cool, mix(c, cool, 0.45), c, mix(c, P.WHITE, 0.6)]
    return r


def strands(c, p, look, locks):
    """The way the hair falls, drawn over the clay in thin lines."""
    style = look.get("hairstyle", "short")
    if style == "bald" or locks not in c.ramps:
        return
    on = c.mat == c.ramps.index(locks)
    flow = []
    if style == "bun":
        flow += [[(20, 7), (20 + d * 0.62, 10), (20 + d, 15.6)] for d in (-9.6, -7.4, -5.2, -3, -1, 1.2, 3.2, 5.4, 7.6, 9.6)]
        flow += [[(16.4, 5.2), (19, 3.4), (23, 4)], [(17, 7), (20, 5.6), (23.6, 6)]]
    elif style == "short":
        flow += [[(19 + d * 0.4, 6), (19.4 + d * 0.86, 9.6), (18.6 + d * 1.1, 15.4)] for d in (-9, -7, -5, -3, -1, 1.4, 3.4, 5.4, 7.4, 9)]
    elif style == "spiky":
        flow += [[(x1, y1), ((x0 + x1) / 2.0, 7), (x0, 13)] for (x0, x1, y1) in ((12, 9, 4), (15, 14, 2), (17.6, 17, 6), (20, 20, 1), (22.6, 23, 6), (25, 26.5, 2), (28.4, 31.2, 4.4))]
    elif style == "long":
        flow += [[(20, 6), (20 + d * 0.7, 9.4), (20 + d, 15.4)] for d in (-9, -6.6, -4.4, -2.2, 2.2, 4.4, 6.6, 9)]
        flow += [[(20 + s * (9.4 + i * 1.3), 12 + i), (20 + s * (10 + i * 1.3), 21), (20 + s * (9.6 + i * 1.1), 32)] for s in (-1, 1) for i in range(3)]
    if "beard_long" in look.get("extra", []) or "beard" in look.get("extra", []):
        low = 39 if "beard_long" in look["extra"] else 32
        flow += [[(20 + d, 25.6), (20 + d * 0.8, (25 + low) / 2.0), (20 + d * 0.3, low)] for d in (-7, -5, -3, -1, 1, 3, 5, 7)]
    attire.lines(p, on, flow, locks[0], locks[4], len(flow))


def hairline(low=13.6, dip=0.16, wave=0.9, seed=0.0):
    return lambda x, y: y < low + np.abs(x - 20) * dip + np.sin(x * 1.25 + seed) * wave


def hair(c, look, colours):
    style = look.get("hairstyle", "short")
    ex = look.get("extra", [])
    if style == "bald":
        return
    if style == "hood":
        # a fringe is all that looks out
        cap(c, 20, 14.4, 9.9, 8.6, colours, 11.2, hairline(12.8, 0.24, 1.1, look["hair"][0] * 0.1), rz=6, mid=2.3, gain=1.7, look=lock(1.2, 0.8, 4))
        return
    if style == "long":
        c.cloth([(8, 11, 29), (15, 7.4, 32.6), (28, 7, 33), (33, 9, 31)], colours, z=-13, folds=6, deep=0.9, mid=2.0, look=lock())
    else:
        c.ball(20, 17, 10.6, 10.6, colours, z=1, rz=5, mid=1.6)
    cap(c, 20, 14.2, 10.9, 9.0, colours, 11.5, hairline(), rz=6.5, mid=2.5, gain=1.9, look=lock(1.2, 0.7, 4), shine=0.5)
    if style == "short":
        for (x0, x1, r) in ((14, 12.4, 2.5), (18, 16.6, 2.6), (23, 22.4, 2.6), (27, 27.4, 2.4)):
            c.limb([(x0, 9.5, r), ((x0 + x1) / 2 - 0.6, 12.4, r * 0.86), (x1, 15.2, 0.7)], colours, z=12.5, look=lock(1.3, 0.5, 7))
    elif style == "bun":
        c.ball(20, 5.0, 4.6, 3.8, colours, z=12, look=lock(0.4, 0.8, 5), shine=0.5)
        c.limb([(16.6, 8.0, 0.9), (20, 8.8, 1.0), (23.4, 8.0, 0.9)], RED if "scarf" in ex else VIOLET, z=14)
        for (x0, x1) in ((20, 12), (20, 28)):
            c.limb([(x0, 7.6, 3.0), ((x0 + x1) / 2, 11.5, 2.4), (x1, 15.6, 1.0)], colours, z=12.2, look=lock(1.0, 0.6, 9))
    elif style == "spiky":
        for (x0, x1, y1) in ((12.5, 9, 3.5), (16, 14, 0.8), (20, 20, -0.6), (24, 26.5, 0.8), (27.5, 31.4, 3.8)):
            c.limb([(x0, 11.5, 3.4), ((x0 + x1) / 2, 7, 2.5), (x1, y1, 0.6)], colours, z=11.8, look=lock(1.5, 0.5, 3))
        for (x0, x1) in ((15, 12.6), (19, 17.4), (23, 23.4), (26, 27.6)):
            c.limb([(x0, 10.5, 2.3), (x1, 15.4, 0.6)], colours, z=12.8)
    elif style == "long":
        for (x0, x1) in ((19, 12.4), (21, 27.6)):
            c.limb([(x0, 6.8, 3.0), ((x0 + x1) / 2, 10.6, 2.6), (x1, 15.8, 1.2)], colours, z=12.3, look=lock(1.1, 0.6, 2))
        if "braids" not in ex:
            both_sides(c, [(10.6, 13, 2.4), (9.6, 20, 2.3), (9.8, 27, 2.0), (10.8, 32, 0.9)], colours, z=12, look=lock(1.55, 0.6, 6))


def beard(c, look, colours):
    ex = look.get("extra", [])
    if "beard_long" in ex:
        c.cloth([(22.5, 11.4, 28.6), (28, 11.6, 28.4), (34, 14, 26), (39.5, 18.6, 21.6)], colours, z=11.6, folds=6, deep=0.85, mid=2.6, look=lock(1.5, 0.6, 3))
    elif "beard" in ex:
        c.cloth([(22.5, 11.6, 28.4), (28, 12, 28), (33.5, 17, 23)], colours, z=11.6, folds=5, deep=0.7, mid=2.6, look=lock(1.5, 0.6, 3))
    elif "beard_short" in ex:
        cap(c, 20, 23, 8.6, 7.6, colours, 11.4, lambda x, y: y > 24.2 - np.abs(x - 20) * 0.34, rz=6.4, mid=2.3, look=rough(0.9, 1.4, 6))
    if "moustache" in ex or "beard" in ex or "beard_long" in ex:
        both_sides(c, [(19.6, 24.0, 1.4), (16.6, 24.6, 1.6), (13, 26.6, 0.7)], colours, z=14.5, mid=2.9)


def hood(c, colours):
    c.ball(20, 18.5, 13.4, 14.4, colours, z=-11, rz=6, mid=1.5)
    rim = [(10.2, 30, 2.6), (8.6, 24, 3.2), (8.4, 17, 3.4), (10.6, 10.8, 3.4), (15, 7.0, 3.4), (20, 5.8, 3.4), (25, 7.0, 3.4), (29.4, 10.8, 3.4), (31.6, 17, 3.4),
           (31.4, 24, 3.2), (29.8, 30, 2.6)]
    c.limb(rim, colours, z=12, mid=2.7, look=rough(0.35, 3, 4))


# --- what they wear: sculpted -----------------------------------------------------------------------------

def _apron(c, look, col):
    leather = "apron_leather" in look["extra"]
    r = WOOD if leather else LINEN
    c.cloth([(33.6, 14.6, 25.4), (40, 13, 27)], r, z=11, folds=4, deep=0.9, mid=2.3 if not leather else 2.6)
    if leather:
        c.limb([(14.6, 34.2, 1.0), (20, 34.8, 1.0), (25.4, 34.2, 1.0)], r, z=15, mid=3.3)
    else:
        # a frill along the top, one little gather next to the other
        for i in range(6):
            c.ball(14.9 + i * 2.04, 34.0 + (0.3 if i in (0, 5) else 0), 1.3, 1.2, r, z=15 - abs(i - 2.5) * 0.6, mid=3.3 - i * 0.1)
    both_sides(c, [(14.8, 34.4, 1.2), (12.6, 30.4, 1.1)], r, z=13, mid=2.6)


def _scarf(c, look, col):
    r = RED if look["clothes"][:3] != (209, 74, 70) else NAVY
    c.limb([(11.4, 29.6, 2.0), (15.6, 31.8, 2.5), (20, 32.6, 2.7), (24.4, 31.8, 2.5), (28.6, 29.6, 2.0)], r, z=12.4, look=lock(0.2, 0.6, 2))
    c.limb([(24.6, 32.4, 2.0), (26.6, 36, 2.3), (27.2, 40, 2.4)], r, z=12.8, look=lock(1.4, 0.7, 2))


def _satchel(c, look, col):
    c.limb([(9.4, 31.0, 1.2), (18, 35.6, 1.3), (30, 41, 1.3)], WOOD, z=13)


def _tophat(c, look, col):
    r = BLACK
    c.cloth([(-3, 13.6, 26.4), (4, 13.2, 26.8), (10, 12.8, 27.2)], r, z=15, mid=2.2, gain=1.9)
    c.cloth([(6.2, 12.6, 27.4), (9.4, 12.6, 27.4)], RED, z=16.4, mid=2.6)
    c.ball(20, 10.2, 13.6, 2.3, r, z=17, rz=2.4, mid=2.5)


def _helmet(c, look, col):
    cap(c, 20, 13, 11.4, 9.6, STEEL, 13, lambda x, y: y < 14.6, rz=7, mid=2.7, gain=2.2, shine=0.9)
    c.limb([(20, 3.4, 1.4), (20, 13.6, 1.3)], STEEL, z=19, mid=3.2)
    c.limb([(9, 14.0, 1.5), (14, 15.0, 1.7), (20, 15.3, 1.7), (26, 15.0, 1.7), (31, 14.0, 1.5)], STEEL, z=18, mid=2.4)


def _hardhat(c, look, col):
    cap(c, 20, 13, 11.6, 9.4, BRASS, 13, lambda x, y: y < 13.8, rz=7, mid=2.6, gain=2.1, shine=0.7)
    c.limb([(20, 4.0, 1.6), (20, 9, 1.6)], BRASS, z=19, mid=3.2)
    c.ball(20, 14.2, 13.4, 2.1, BRASS, z=18, rz=2.4, mid=2.2)
    c.ball(20, 9.2, 3.0, 3.0, STEEL, z=20)
    c.ball(20, 9.2, 2.0, 2.0, GLOWING, z=22, mid=3.4)


def _crown(c, look, col):
    c.cloth([(6.4, 10.6, 29.4), (11.4, 10.2, 29.8)], BRASS, z=15, mid=2.7)
    for (x, y) in ((11.6, 1.6), (15.8, 2.6), (20, 0.8), (24.2, 2.6), (28.4, 1.6)):
        c.slab([(x - 2.2, 7.4), (x, y), (x + 2.2, 7.4)], BRASS, z=15.4, mid=3.1, across=1.4)
        c.ball(x, y + 0.6, 1.1, 1.1, GLOWING, z=17, mid=3.6)
    for (x, r) in ((14.4, NAVY), (20, RED), (25.6, NAVY)):
        c.ball(x, 9, 1.5, 1.4, r, z=22, mid=3.0, shine=1.0)


def _strawhat(c, look, col):
    weave = lambda x, y: np.where((np.floor(x / 2) + np.floor(y)) % 2 == 0, 0.25, -0.25)
    cap(c, 20, 8.6, 9.2, 7.6, STRAW, 13, lambda x, y: y < 11, rz=6, mid=2.7, look=weave)
    c.cloth([(7.6, 10.8, 29.2), (10.6, 10.6, 29.4)], RED, z=17, mid=2.6)
    c.ball(20, 12.0, 17.4, 3.2, STRAW, z=17.5, rz=3, mid=2.6, look=weave)


def _cap(c, look, col):
    cap(c, 20, 13, 11.2, 8.8, col, 13, lambda x, y: y < 14.6, rz=7, mid=2.6, look=rough(0.4, 3, 3))
    c.ball(20, 4.6, 1.5, 1.2, col, z=20, mid=3)
    c.ball(23, 14.6, 9.4, 2.0, col, z=18, rz=2.4, mid=1.8)


def _chef(c, look, col):
    for (x, y, rx, ry) in ((13, 4.4, 5.4, 5.0), (27, 4.4, 5.4, 5.0), (20, 1.8, 6.8, 5.4), (20, 6, 7, 4)):
        c.ball(x, y, rx, ry, WHITE, z=14, mid=2.9)
    c.cloth([(6.6, 11, 29), (12.6, 10.4, 29.6)], WHITE, z=17, folds=9, deep=0.5, mid=2.7, deepen=3)


def _winterhat(c, look, col):
    cap(c, 20, 12.4, 10.8, 9.2, RED, 13, lambda x, y: y < 12.6, rz=7, mid=2.5, look=lock(1.55, 0.6, 3))
    c.limb([(9.4, 12.6, 2.4), (15, 13.4, 2.6), (20, 13.6, 2.7), (25, 13.4, 2.6), (30.6, 12.6, 2.4)], WHITE, z=17, look=rough(1.0, 1.7, 5), mid=2.9)
    c.ball(20.6, 2.6, 3.4, 3.2, WHITE, z=18, look=rough(1.0, 1.7, 2), mid=2.9)


def _horns(c, look, col):
    both_sides(c, [(12.6, 9.6, 2.5), (8.4, 7.6, 2.2), (5.6, 3.6, 1.7), (6.4, -0.4, 0.7)], BONE, z=14, look=lambda x, y: np.where((np.floor(y * 0.9)) % 3 == 0, -0.6, 0.1))


def _leafcrown(c, look, col):
    for i in range(9):
        a = math.pi * (0.06 + 0.11 * i)
        x, y = 20 - math.cos(a) * 11.2, 14.4 - math.sin(a) * 4.4
        c.ball(x, y, 2.6, 1.5, LEAF, z=17 + i % 2, turn=(-0.8 if i % 2 else 0.8) + (i - 4) * 0.16, mid=2.9)
    for x in (14, 20, 26):
        c.ball(x, 11.2 + abs(x - 20) * 0.16, 1.2, 1.2, RED, z=20, mid=3)


def _braids(c, look, col):
    r = hues(look["hair"])
    for s in (-1, 1):
        for i in range(5):
            c.ball(20 + s * (10.4 + 0.3 * i), 20 + i * 3.6, 2.6 - i * 0.12, 2.3, r, z=13 - i * 0.2, turn=s * (0.5 if i % 2 else -0.5), look=lock(1.0, 0.5, i))
        c.ball(20 + s * 11.8, 37, 1.6, 1.0, BRASS, z=14)


def _fur(c, look, col):
    c.limb([(4, 34, 3.4), (11, 32.4, 3.6), (20, 34.4, 3.8), (29, 32.4, 3.6), (36, 34, 3.4)], BONE, z=9, look=both(fur(1.2, 1.4, 5, 5, 2), rough(0.7, 1.5, 3)))


def _staff(c, look, col):
    c.limb([(35, 41, 1.2), (35, 17, 1.2)], WOOD, z=13)


def _cane(c, look, col):
    c.limb([(34.6, 41, 1.1), (34.6, 29, 1.1)], WOOD, z=13)
    c.ball(34.6, 27, 2.3, 2.2, BRASS, z=15, shine=1.0)


def _bow(c, look, col):
    c.limb([(33.4, 14, 0.9), (37.4, 21, 1.3), (37.6, 29, 1.4), (34, 38, 1.0)], WOOD, z=0.8, mid=3.0)


def _nightcap(c, look, col):
    stripes = lambda x, y: np.where(np.floor((x + y * 0.7) / 3) % 2 == 0, 1.3, -0.4)
    cap(c, 20, 12.4, 10.6, 9.0, VIOLET, 13, lambda x, y: y < 12.4, rz=7, mid=2.3, look=stripes)
    c.limb([(23, 5, 4.6), (30, 5.6, 3.6), (34.6, 10.4, 2.2)], VIOLET, z=14, mid=2.3, look=stripes)
    c.limb([(9.6, 12.4, 2.0), (20, 13.4, 2.2), (30.4, 12.4, 2.0)], WHITE, z=18, mid=2.8)
    c.ball(35.4, 13, 2.7, 2.6, WHITE, z=19, look=rough(0.9, 1.6, 2))


def _pencil(c, look, col):
    c.limb([(32.4, 41, 1.6), (35.4, 25, 1.6)], STRAW, z=13, mid=2.9)
    c.limb([(35.6, 24, 1.4), (36.2, 20.8, 0.5)], BONE, z=13.2)
    c.ball(36.3, 20.4, 0.8, 0.8, BLACK, z=14)


def _fez(c, look, col):
    c.cloth([(-1, 14.4, 25.6), (10, 12.6, 27.4)], RED, z=15, mid=2.6, gain=2.1)
    c.ball(20, -0.6, 5.8, 1.5, RED, z=17, mid=3.2)
    c.limb([(20, -0.4, 0.7), (27.4, 2, 0.7), (28.6, 7, 0.7)], BLACK, z=18)
    c.ball(28.8, 8.6, 1.5, 2.0, BRASS, z=19)


def _goblin_ears(c, look, col):
    r = SKINS["green"]
    both_sides(c, [(10.4, 20.4, 3.0), (5.4, 17, 2.2), (0.6, 12.4, 0.5)], r, z=6, mid=2.5)
    both_sides(c, [(8.6, 20, 1.3), (5, 17.2, 0.9)], RED, z=9, mid=2.2)


def _tricorn(c, look, col):
    r = BLACK
    cap(c, 20, 9.6, 9.6, 6.6, r, 13, lambda x, y: y < 11, rz=6, mid=2.4)
    c.limb([(4.6, 5.8, 1.6), (12, 10.4, 2.8), (20, 12.2, 3.0), (28, 10.4, 2.8), (35.4, 5.8, 1.6)], r, z=16, mid=2.6)
    c.limb([(4.6, 4.6, 0.7), (12, 8.0, 0.8), (20, 9.6, 0.8), (28, 8.0, 0.8), (35.4, 4.6, 0.7)], BRASS, z=20, mid=3.2)


def _handbell(c, look, col):
    c.limb([(34.4, 25, 1.4), (34.4, 30, 1.2)], WOOD, z=13)
    c.ball(34.4, 33.4, 3.8, 4.4, BRASS, z=14, shine=1.0)
    c.limb([(30, 37, 1.3), (38.8, 37, 1.3)], BRASS, z=17, mid=2.8)


def _pickaxe(c, look, col):
    c.limb([(29.6, 41, 1.3), (35.4, 23, 1.3)], WOOD, z=13)
    c.limb([(28.4, 21.6, 0.7), (33, 20.6, 1.8), (36.4, 22, 1.8), (40.6, 27, 0.7)], STEEL, z=15)


def _feather(c, look, col):
    c.limb([(26.4, 11.4, 1.0), (30, 6, 2.0), (33.4, 1, 2.2), (36.4, -4, 0.8)], BRASS, z=16, look=lock(-0.9, 1.1, 5), mid=2.9)


def _pitchfork(c, look, col):
    c.limb([(35, 41, 1.2), (35, 17, 1.2)], WOOD, z=0.8, mid=3.0)
    c.limb([(31, 15.4, 0.9), (35, 17, 1.1), (39, 15.4, 0.9)], STEEL, z=1.4)
    for x in (31, 35, 39):
        c.limb([(x, 15.4, 0.8), (x, 6.4, 0.55)], STEEL, z=1.4, mid=3.2)


def _partyhat(c, look, col):
    c.cloth([(1.4, 20.6, 22.8), (11, 14.2, 28.4)], RED, z=17, mid=2.8)
    c.limb([(14, 11, 1.1), (21.2, 12.2, 1.2), (28.6, 11, 1.1)], BRASS, z=20)
    c.ball(21.7, 1.6, 2.1, 1.9, WHITE, z=22, look=rough(0.9, 1.4, 2))


def _captain(c, look, col):
    c.ball(20, 7.6, 12.4, 5.4, WHITE, z=13, mid=2.8)
    c.cloth([(8.4, 10.2, 29.8), (12.8, 10, 30)], NAVY, z=17, mid=2.6)
    c.ball(20, 14.0, 10.4, 2.1, BLACK, z=18, rz=2.4, mid=2.2, shine=0.8)
    c.ball(20, 9.4, 2.1, 2.1, BRASS, z=22, shine=1.0)


def _rod(c, look, col):
    c.limb([(31.4, 41, 1.2), (36, 18, 0.9), (38.6, 0, 0.6)], WOOD, z=0.8, mid=3.0)


def _candlehelm(c, look, col):
    _helmet(c, look, col)
    c.cloth([(3, 17.8, 22.2), (7.4, 17.6, 22.4)], LINEN, z=24)
    c.limb([(16.6, 7.8, 1.1), (23.4, 7.8, 1.1)], LINEN, z=25)


def _propeller(c, look, col):
    cap(c, 20, 13.6, 11.2, 9.0, WHITE, 14, lambda x, y: y < 13.6, rz=7, mid=2.8)
    c.limb([(9.2, 13.6, 1.4), (20, 14.8, 1.5), (30.8, 13.6, 1.4)], NAVY, z=18)
    c.limb([(20, 2.4, 0.8), (20, 5, 0.8)], BLACK, z=18)
    c.ball(14.6, 2.2, 5.0, 1.5, RED, z=22, mid=3)
    c.ball(25.4, 2.2, 5.0, 1.5, hues(P.TEAL[3]), z=22, mid=2.6)
    c.ball(20, 2.2, 1.4, 1.4, BRASS, z=25)


def _jester(c, look, col):
    for (s, r) in ((-1, RED), (1, LEAF)):
        c.limb([(20 + s * 4, 9, 5.0), (20 + s * 10, 5, 3.8), (20 + s * 16, 3, 2.4), (20 + s * 17.4, 8, 1.2)], r, z=14, mid=2.7)
        c.ball(20 + s * 17.6, 10, 1.9, 1.9, BRASS, z=18, shine=1.0)
        cap(c, 20, 13, 11, 8.8, r, 13, (lambda x, y: (y < 13.4) & (x < 20)) if s < 0 else (lambda x, y: (y < 13.4) & (x >= 20)), rz=7, mid=2.6)
    c.limb([(9.4, 13.2, 1.5), (20, 14.4, 1.6), (30.6, 13.2, 1.5)], BRASS, z=18)


def _bowler(c, look, col):
    cap(c, 20, 8.8, 9.4, 8.6, BLACK, 13, lambda x, y: y < 11, rz=6, mid=2.5, shine=0.8)
    c.cloth([(7.6, 11, 29), (10.8, 10.8, 29.2)], VIOLET, z=17, mid=2.3)
    c.ball(20, 11.6, 13.6, 2.5, BLACK, z=18, rz=2.6, mid=2.7)


def _circlet(c, look, col):
    c.limb([(10.2, 14.6, 0.9), (15, 12.6, 0.9), (20, 12.4, 1.1), (25, 12.6, 0.9), (29.8, 14.6, 0.9)], BRASS, z=20, mid=3.0)
    c.ball(20, 12.4, 2.1, 2.3, GLOWING, z=22, mid=3.6)


def _beret(c, look, col):
    c.ball(17.4, 8.4, 11.6, 5.0, RED, z=15, rz=6, turn=-0.12, mid=2.8, look=rough(0.3, 3, 2))
    c.limb([(9.6, 12.2, 1.4), (20, 10.4, 1.7), (30, 12.0, 1.4)], RED, z=17, mid=2.0)
    c.limb([(16, 3.6, 1.0), (15.4, 2.0, 0.8)], RED, z=17)


def _hatstack(c, look, col):
    for (y, w, h, r) in ((11.6, 14, 5, hues(P.TEAL[3])), (6.0, 11, 4.6, STRAW), (0.8, 8, 5, RED)):
        c.cloth([(y - h, 20 - w * 0.56, 20 + w * 0.56), (y, 20 - w * 0.62, 20 + w * 0.62)], r, z=15, mid=2.8)
        c.ball(20, y, w, 1.8, r, z=17, rz=2.2, mid=2.6)


def _tape(c, look, col):
    ticks = lambda x, y: np.where(np.floor(y) % 3 == 0, -1.6, 0.3)
    both_sides(c, [(12, 29.6, 1.5), (11.6, 34, 1.5), (12, 41, 1.5)], STRAW, z=13, mid=3.2, look=ticks)


def _pack(c, look, col):
    both_sides(c, [(10.4, 30.6, 1.5), (12, 35, 1.5), (12, 41, 1.5)], WOOD, z=13)


def _chain(c, look, col):
    for i in range(13):
        t = i / 12
        c.ball(9 + t * 22, 32.4 + math.sin(t * math.pi) * 5.2, 1.2, 1.1, BRASS, z=13 + i % 2, mid=3)
    c.ball(20, 38.6, 2.4, 2.4, BRASS, z=15, shine=1.0)


SCULPTED = {
    "apron": _apron, "apron_leather": _apron, "scarf": _scarf, "satchel": _satchel, "tophat": _tophat, "helmet": _helmet, "hardhat": _hardhat,
    "crown": _crown, "strawhat": _strawhat, "cap": _cap, "chef": _chef, "winterhat": _winterhat, "horns": _horns, "leafcrown": _leafcrown,
    "braids": _braids, "fur": _fur, "lantern_staff": _staff, "cane": _cane, "bow": _bow, "nightcap": _nightcap, "pencil": _pencil, "fez": _fez,
    "ears": _goblin_ears, "tricorn": _tricorn, "handbell": _handbell, "pickaxe": _pickaxe, "feather": _feather, "pitchfork": _pitchfork,
    "partyhat": _partyhat, "captain": _captain, "rod": _rod, "candlehelm": _candlehelm, "propeller": _propeller, "jester": _jester,
    "bowler": _bowler, "circlet": _circlet, "hatstack": _hatstack, "tape": _tape, "beret": _beret, "pack": _pack, "chain": _chain,
}


# --- the face ------------------------------------------------------------------------------------------------

def features(p, mood, skin, iris, brow, lash=False, old=False, y=18, thick=False):
    """Eyes, brows, nose and mouth. Pixel x on the left mirrors to 39 - x on the right."""
    white = mix(P.WHITE, skin[3], 0.12)
    line = mix(INK, skin[0], 0.15)

    def two(x, yy, c):
        p.set(x, yy, c)
        p.set(39 - x, yy, c)

    def eye(x, up):
        """Two by three: a glint, the dark of the eye, the colour under it."""
        for (xx, side) in ((x, 1), (39 - x - 1, 0)):
            p.set(xx, up, P.WHITE)
            p.set(xx + 1, up, INK)
            p.set(xx, up + 1, INK)
            p.set(xx + 1, up + 1, INK)
            p.set(xx, up + 2, mix(iris, INK, 0.25))
            p.set(xx + 1, up + 2, iris)

    if mood == "happy":
        for (x, yy) in ((12, y + 2), (13, y + 1), (14, y), (15, y), (16, y + 1), (17, y + 2)):
            two(x, yy, line)
        two(14, y + 1, mix(skin[1], skin[2], 0.5))
        two(15, y + 1, mix(skin[1], skin[2], 0.5))
    elif mood == "surprised":
        for yy in range(y - 2, y + 4):
            for x in range(13, 17):
                if (yy in (y - 2, y + 3)) and x in (13, 16):
                    continue
                two(x, yy, white)
        for x in (13, 14, 15, 16):
            two(x, y - 3 if x in (14, 15) else y - 2, line)
        for (xx) in (14, 24):
            p.set(xx, y, INK)
            p.set(xx + 1, y, INK)
            p.set(xx, y + 1, iris)
            p.set(xx + 1, y + 1, INK)
            p.set(xx, y, P.WHITE)
    else:
        two(13, y, white)
        two(13, y + 1, white)
        eye(14, y)
        lid = {"neutral": ((12, y), (13, y - 1), (14, y - 1), (15, y - 1)), "sad": ((12, y + 1), (12, y), (13, y), (14, y - 1), (15, y - 1)),
               "worried": ((12, y + 1), (13, y), (14, y - 1), (15, y - 1)), "angry": ((12, y - 1), (13, y - 1), (14, y), (15, y), (16, y + 1))}[mood]
        for (x, yy) in lid:
            two(x, yy, line)
        two(14, y + 3, skin[1])
        two(13, y + 2, skin[1])
    if lash:
        two(11, y - 1 if mood != "happy" else y + 1, line)
        two(12, y - 1 if mood not in ("happy", "sad", "worried") else y, line)
    if old:
        two(12, y + 4, skin[1])
        two(13, y + 5, skin[1])
        two(11, y + 2, skin[1])
    # brows
    b = {"neutral": ((12, y - 3), (13, y - 4), (14, y - 4), (15, y - 4), (16, y - 3)), "happy": ((12, y - 3), (13, y - 4), (14, y - 5), (15, y - 5), (16, y - 4)),
         "sad": ((12, y - 2), (13, y - 3), (14, y - 4), (15, y - 5), (16, y - 5)), "worried": ((12, y - 3), (13, y - 4), (14, y - 4), (15, y - 5), (16, y - 5)),
         "angry": ((12, y - 5), (13, y - 4), (14, y - 3), (15, y - 2), (16, y - 2)), "surprised": ((12, y - 6), (13, y - 7), (14, y - 7), (15, y - 7), (16, y - 6))}[mood]
    for (x, yy) in b:
        two(x, yy, brow)
        if thick or mood == "angry":
            two(x, yy + 1, mix(brow, INK, 0.2))
    # nose: a lit bridge and the shadow under its tip
    p.set(19, y + 3, skin[4])
    p.set(19, y + 4, skin[3])
    p.set(20, y + 5, skin[1])
    p.set(19, y + 5, skin[1])
    p.set(21, y + 4, skin[1])
    if mood == "happy":
        for (x, yy) in ((11, y + 5), (12, y + 5), (12, y + 6)):
            c = p.get(x, yy)
            two(x, yy, mix(c, P.PINK[3], 0.55))


def mouth(p, mood, skin, y=26):
    dark = mix(skin[0], INK, 0.5)
    lip = mix(skin[1], P.RED[3], 0.35)
    if mood == "happy":
        p.hline(16, 23, y, dark)
        p.set(15, y - 1, dark)
        p.set(24, y - 1, dark)
        p.hline(17, 22, y + 1, P.WHITE)
        p.set(16, y + 1, dark)
        p.set(23, y + 1, dark)
        p.hline(17, 22, y + 2, P.RED[2])
        p.hline(18, 21, y + 2, P.PINK[3])
        p.hline(18, 21, y + 3, dark)
        p.set(17, y + 2, dark)
        p.set(22, y + 2, dark)
    elif mood == "sad":
        p.hline(18, 21, y, dark)
        p.set(17, y + 1, dark)
        p.set(22, y + 1, dark)
        p.hline(18, 21, y + 2, skin[1])
    elif mood == "angry":
        p.hline(16, 23, y - 1, dark)
        p.hline(16, 23, y + 2, dark)
        for yy in (y, y + 1):
            p.set(15, yy, dark)
            p.set(24, yy, dark)
            for x in range(16, 24):
                p.set(x, yy, P.WHITE if x % 2 else mix(P.WHITE, skin[1], 0.3))
    elif mood == "surprised":
        for (yy, x0, x1) in ((y - 1, 18, 21), (y, 17, 22), (y + 1, 17, 22), (y + 2, 17, 22), (y + 3, 18, 21)):
            p.hline(x0, x1, yy, dark)
        p.hline(18, 21, y + 1, P.RED[2])
        p.hline(18, 21, y + 2, P.RED[3])
    elif mood == "worried":
        for (x, yy) in ((16, y + 1), (17, y), (18, y), (19, y + 1), (20, y + 1), (21, y), (22, y), (23, y + 1)):
            p.set(x, yy, dark)
    else:
        p.hline(17, 21, y, dark)
        p.set(22, y - 1, dark)
        p.hline(18, 20, y + 1, lip)


# --- worn in front of the face, and small things drawn by hand --------------------------------------------------

def glasses(p, y=18, colour=None):
    c = colour or INK
    for x0 in (11, 21):
        for (dx, dy) in ((1, -2), (2, -2), (3, -2), (4, -2), (5, -2), (0, -1), (0, 0), (0, 1), (0, 2), (6, -1), (6, 0), (6, 1), (6, 2), (1, 3), (2, 3), (3, 3), (4, 3), (5, 3)):
            p.set(x0 + dx, y + dy, c)
        for (dx, dy) in ((1, -1), (2, -1), (1, 0)):
            q = p.get(x0 + dx, y + dy)
            p.set(x0 + dx, y + dy, mix(q, P.WHITE, 0.55))
    p.hline(18, 20, y - 1, c)
    p.set(10, y - 1, c)
    p.set(28, y - 1, c)


def by_hand(p, look, skin, y=18):
    ex = look.get("extra", [])
    if "freckles" in ex:
        for (x, yy) in ((12, 23), (14, 24), (13, 22), (15, 23), (24, 23), (26, 24), (25, 22), (27, 23)):
            c = p.get(x, yy)
            p.set(x, yy, mix(c, skin[0], 0.42))
    if "warpaint" in ex:
        for s in (0, 1):
            for (x, yy) in ((11, 22), (12, 22), (13, 22), (14, 23), (11, 24), (12, 24), (13, 25)):
                xx = 39 - x if s else x
                p.set(xx, yy, mix(p.get(xx, yy), P.RED[3], 0.85))
    if "blindfold" in ex:
        for yy in range(16, 22):
            for x in range(10, 30):
                if p.get(x, yy)[3]:
                    k = 3.0 - abs(x - 17) * 0.07 - (0.9 if yy in (16, 21) else 0) + (0.6 if yy == 17 else 0)
                    p.set(x, yy, tone(VIOLET, k))
        for (x, yy) in ((20, 17), (20, 18), (20, 19), (20, 20), (19, 18), (21, 18), (18, 19), (22, 19), (19, 19), (21, 19)):
            p.set(x, yy, P.LANTERN[5] if x == 20 or yy == 19 else P.LANTERN[4])
    if "glasses" in ex:
        glasses(p, y, rgba("2a2036") if look["hair"][0] > 90 else rgba("4a3a5a"))
    if "stars" in ex:
        for (x, yy) in ((7, 36), (13, 38), (30, 35), (34, 38), (26, 38), (9, 33)):
            if p.get(x, yy)[3]:
                p.set(x, yy, P.LANTERN[5])
                for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    q = p.get(x + dx, yy + dy)
                    if q[3] and yy % 2:
                        p.set(x + dx, yy + dy, mix(q, P.LANTERN[4], 0.45))
    if "satchel" in ex:
        for (x, yy) in ((17, 34), (17, 35), (18, 34), (18, 35)):
            p.set(x, yy, P.GOLD[4] if x == 17 else P.GOLD[2])
    if "lantern_staff" in ex:
        cage(p, 35, 13)
    if "bow" in ex:
        p.line(33, 14, 33, 37, P.BONE[4])
    if "monocle" in ex:
        for k in range(24):
            a = k / 24 * math.tau
            p.set(int(round(24.5 + math.cos(a) * 3.9)), int(round(y + 0.8 + math.sin(a) * 3.9)), P.GOLD[4] if a > math.pi * 0.9 else P.GOLD[2])
        for i in range(13):
            p.set(int(28 + math.sin(i * 0.4) * 1.6), y + 4 + i, P.GOLD[3] if i % 2 else P.GOLD[1])
        p.set(23, y - 1, P.WHITE)
    if "patches" in ex:
        for (x0, yy0, r) in ((6, 34, STRAW), (30, 35, VIOLET)):
            for yy in range(5):
                for x in range(5):
                    p.set(x0 + x, yy0 + yy, tone(r, 3.0 - x * 0.2 - yy * 0.15))
                    if (x in (0, 4) or yy in (0, 4)) and (x + yy) % 2 == 0:
                        p.set(x0 + x, yy0 + yy, INK)
    if "paint" in ex:
        for (x, yy, col) in ((11, 24, P.TEAL[3]), (12, 24, P.TEAL[3]), (12, 25, P.TEAL[2]), (28, 22, P.LANTERN[3]), (9, 35, P.RED[3]), (10, 35, P.RED[3]), (10, 36, P.RED[2]),
                             (29, 34, P.TEAL[3]), (30, 35, P.TEAL[2]), (26, 37, P.LANTERN[4]), (25, 37, P.LANTERN[3])):
            p.set(x, yy, col)
    if "partyhat" in ex:
        streamers(p)
    if "candlehelm" in ex:
        wick(p)
    if "propeller" in ex:
        panels(p)


def streamers(p, d=0):
    """The stripes on a party hat. d is how far the card lies from the bust."""
    stripes = (P.RED[3], P.LANTERN[4], P.TEAL[4], P.VIOLET[4])
    for yy in range(4, 11):
        half = 1 + (yy - 1.4) * 0.62
        for x in range(int(21.4 - half) + 1, int(21.4 + half)):
            c = p.get(x + d, yy + d)
            if c[3] and c[:3] != INK[:3]:
                q = stripes[((x + yy) // 3) % 4]
                p.set(x + d, yy + d, mix(q, INK if x > 23 else P.WHITE, 0.22 if x > 23 else 0.12 if x < 19 else 0))


def wick(p, d=0):
    for (x, yy, c) in ((19, 0, 3), (20, 0, 4), (19, 1, 5), (20, 1, 4), (19, 2, 5), (20, 2, 3)):
        p.set(x + d, yy + d, P.LANTERN[c])


def panels(p, d=0):
    """The four colours of a propeller cap."""
    for yy in range(5, 13):
        for x in range(9, 31):
            c = p.get(x + d, yy + d)
            on = ((x + 0.5 - 20) / 11.2) ** 2 + ((yy + 0.5 - 13.6) / 9.0) ** 2 <= 0.98
            if on and c[3] and c[:3] != INK[:3] and max(c[:3]) - min(c[:3]) < 60:
                q = (P.RED[3], P.LANTERN[4], P.TEAL[4], P.VIOLET[4])[((x - 9) // 6) % 4]
                k = (c[0] + c[1] + c[2]) / 765
                p.set(x + d, yy + d, mix(mix(INK, q, min(1, k * 1.05)), P.WHITE, max(0, k - 0.93) * 3))


def cage(p, x, y, glow=True):
    """The lantern on a staff."""
    for yy in range(-4, 5):
        for xx in range(-3, 4):
            if abs(xx) == 3 and yy in (-4, 4):
                continue
            rim = abs(xx) == 3 or yy in (-4, 4)
            c = STEEL[1] if rim else P.LANTERN[5] if abs(xx) < 1 and abs(yy) < 3 else P.LANTERN[4] if abs(xx) < 2 else P.LANTERN[3]
            p.set(x + xx, y + yy, c)
    p.hline(x - 1, x + 1, y - 5, STEEL[2])
    p.set(x, y - 6, STEEL[3])


_BUSTS = {}


def bust(key, look):
    """The clay of somebody, the same for all six moods."""
    if key in _BUSTS:
        return _BUSTS[key].copy()
    ex = look.get("extra", [])
    c = Clay(PW, PW, steps=3)
    skin = SKINS[look["skin"]]
    locks = locks_of(look["hair"])
    clothes = hues(look["clothes"])
    wear = attire.gather(key)
    shoulders(c, clothes)
    if wear is not None:
        second = hues(wear["second"])
        attire.put_on(c, wear["wear"], clothes, second, ex)
    elif "scarf" not in ex and "fur" not in ex:
        c.limb([(13.6, 29.4, 1.5), (17, 32.0, 1.7), (20, 33.0, 1.8), (23, 32.0, 1.7), (26.4, 29.4, 1.5)], clothes, z=8, mid=3.1)
    neck(c, skin)
    if "clockface" in ex:
        c.ball(20, 19, 10.4, 10.8, BRASS, z=9, rz=3, mid=2.6)
        c.ball(20, 19, 8.8, 9.2, LINEN, z=16, rz=3, mid=3.2)
    else:
        head(c, skin, 0.4 if look.get("dwarf") else 0.0)
        hair(c, look, locks)
        beard(c, look, locks)
    if "hood" in ex or "veil" in ex:
        hood(c, clothes)
    for name in ex:
        if name in SCULPTED:
            SCULPTED[name](c, look, clothes)
    p = c.done(line=0.5)
    strands(c, p, look, locks)
    if wear is not None:
        attire.stitches(p, wear["wear"], clothes, second, ex)
    _BUSTS[key] = p
    return p.copy()


def human(key, look, mood):
    p = bust(key, look)
    ex = look.get("extra", [])
    skin = SKINS[look["skin"]]
    if "clockface" in ex:
        clock(p, mood)
    elif "veil" in ex:
        veil(p, mood)
    else:
        if look.get("hairstyle") == "bald":
            for (x, y, c) in ((15, 11, 4), (16, 10, 4), (17, 10, 4), (14, 12, 3), (18, 10, 3)):
                if "hardhat" not in ex:
                    p.set(x, y, skin[c])
        woman = look.get("skin") in ("fair", "pale", "brown", "moon", "ghost", "paper") and look.get("hairstyle") in ("bun", "long") and not {"beard", "beard_long", "moustache"} & set(ex)
        brow = mix(look["hair"], INK, 0.45) if sum(look["hair"][:3]) > 150 else mix(look["hair"], skin[1], 0.25)
        features(p, mood, skin, rgba(IRIS.get(key, "6a4a34")), brow, lash=woman, old=bool(look.get("age")), thick=bool({"beard", "beard_long", "moustache", "helmet", "fur"} & set(ex)))
        mouth(p, mood, skin)
    by_hand(p, look, skin)
    if look.get("paper"):
        ruled(p)
    if look.get("ghost"):
        ghost(p)
    return p


def clock(p, mood):
    """Mister Twelve has hands where others have a nose."""
    for k in range(12):
        a = k / 12 * math.tau
        x, y = 19.5 + math.sin(a) * 6.9, 18.5 - math.cos(a) * 7.2
        p.set(int(round(x)), int(round(y)), INK if k % 3 else P.RED[2])
        if k % 3 == 0:
            p.set(int(round(19.5 + math.sin(a) * 5.9)), int(round(18.5 - math.cos(a) * 6.2)), INK)
    hour, minute = {"neutral": (0, 0), "happy": (10, 2), "sad": (8, 4), "angry": (1.4, 10.6), "surprised": (9, 3), "worried": (7, 5)}[mood]
    for (h, long, wide) in ((hour, 4, 2), (minute, 6, 1)):
        a = h / 12 * math.tau
        for i in range(long * 2):
            x, y = 19.5 + math.sin(a) * i / 2, 18.5 - math.cos(a) * i / 2
            p.set(int(round(x)), int(round(y)), INK)
            if wide > 1:
                p.set(int(round(x)) + 1, int(round(y)), INK)
    p.rect(19, 18, 2, 2, P.RED[3])


def veil(p, mood):
    """Nobody has seen more of her than two small lights."""
    for y in range(9, 32):
        for x in range(9, 31):
            d = ((x + 0.5 - 20) / 9.6) ** 2 + ((y + 0.5 - 20) / 11.4) ** 2
            c = p.get(x, y)
            if d <= 1 and c[3]:
                q = mix(c, rgba("171226"), 0.74)
                if (x + y) % 4 == 0 and (x - y) % 4 == 0:
                    q = mix(q, rgba("6a5c94"), 0.5)
                p.set(x, y, q)
    glow = P.LANTERN[5] if mood != "sad" else P.LANTERN[3]
    for x in (14, 24):
        if mood == "happy":
            for (dx, dy) in ((-1, 1), (0, 0), (1, 0), (2, 1)):
                p.set(x + dx, 18 + dy, glow)
            continue
        tall = 4 if mood == "surprised" else 1 if mood == "angry" else 2
        for yy in range(tall):
            p.set(x, 18 + yy, glow)
            p.set(x + 1, 18 + yy, glow)
        for (dx, dy) in ((-1, 0), (2, 0), (0, -1), (1, -1), (0, tall), (1, tall)):
            p.set(x + dx, 18 + dy, mix(p.get(x + dx, 18 + dy), P.LANTERN[2], 0.4))
        if mood in ("sad", "worried"):
            p.set(x + (-1 if x < 20 else 2), 19, glow)


def ruled(p):
    """Somebody out of a book: lines across, and a corner that has been folded."""
    for y in range(3, PW, 4):
        for x in range(PW):
            c = p.get(x, y)
            if c[3] and c[:3] != INK[:3] and c[0] > 150:
                p.set(x, y, mix(c, rgba("8ca4c8"), 0.28))


def ghost(p):
    q = p.p
    for y in range(PW):
        for x in range(PW):
            c = q[x, y]
            if c[3]:
                a = 205 if y < 30 else max(50, 205 - (y - 30) * 17)
                q[x, y] = mix(c, (214, 238, 255, 255), 0.25)[:3] + (a,)


# --- animal folk -------------------------------------------------------------------------------------------------

def five(r):
    """The little figures have four steps of fur; a face can use one more on each end."""
    return [mix(r[0], INK, 0.35), r[0], r[1], r[2], r[3], mix(r[3], P.WHITE, 0.4)]


def beast_bust(key, look):
    if key in _BUSTS:
        return _BUSTS[key].copy()
    kind = look["kind"]
    coat = five(look["fur"])
    pale = [mix(q, P.WHITE, 0.55) for q in coat] if kind not in ("cat", "crow", "mole", "spider") else [mix(q, coat[4], 0.6) for q in coat]
    ex = look.get("extra", [])
    cl = look.get("clothes")
    clothes = hues(cl) if cl is not None else coat
    c = Clay(PW, PW, steps=3)
    hide = fur(1.4, 0.8, 3, 4.5, 1.7)
    if kind == "moth":
        for s in (-1, 1):
            # a wide wing folded back from the shoulder, banded along its edge, with one pale eye on it
            def bands(x, y, s=s):
                out = (x - 20) * s * 0.9 + (30 - y) * 0.34
                eye = np.hypot(x - 20 - s * 14.6, (y - 21.6) * 1.1)
                k = np.where(np.floor(out / 2.6) % 3 == 0, -0.9, 0.2) + (noise(x, y, 2.0, 5) - 0.5) * 0.8
                return np.where(eye < 1.5, 1.4, np.where(eye < 2.9, -1.9, k))
            c.slab([(20 + s * 4, 31), (20 + s * 9, 15), (20 + s * 16, 7.6), (20 + s * 21, 5.4), (20 + s * 21.6, 13), (20 + s * 19.4, 24), (20 + s * 15, 33)],
                   coat, z=-6, mid=3.3, across=-0.5 * s, look=bands)
            c.slab([(20 + s * 6, 28), (20 + s * 18.4, 26), (20 + s * 19.4, 34), (20 + s * 16, 40), (20 + s * 6, 40)], coat, z=-7, mid=2.5, look=rough(0.7, 2, 6))
    if kind == "spider":
        for s in (-1, 1):
            for i in range(4):
                c.limb([(20 + s * 8, 30 + i * 2.6, 1.3), (20 + s * 15, 22 + i * 4.4, 1.1), (20 + s * 20.4, 27 + i * 4.6, 0.7)], coat, z=-3, mid=2.6)
    shoulders(c, clothes, folds=5 if cl is not None else 0, deep=0.5)
    wear = attire.gather(key)
    dressed = wear is not None and cl is not None and not {"tailcoat", "gown", "shawl"} & set(ex)
    if dressed:
        second = hues(wear["second"])
        attire.put_on(c, wear["wear"], clothes, second, ex)
    if cl is None:
        c.ball(20, 39, 8.6, 8, pale, z=9, mid=3.0, look=hide)
    c.limb([(20, 26, 6.4), (20, 32, 7.6)], coat, z=2.5, mid=2.2, look=hide)
    bare = [mix(q, P.PINK[3], 0.65) for q in coat]
    if kind == "hedgehog":
        for i in range(25):
            a = math.pi * (-0.12 + i * 0.0517)
            far = 17.5 if i % 2 else 15.4
            c.limb([(20 - math.cos(a) * 8, 18 - math.sin(a) * 8, 2.4), (20 - math.cos(a) * far, 18.6 - math.sin(a) * far, 0.5)], coat[:4] + coat[:1], z=-1 + (i % 2) * 0.8, mid=2.2 + (i % 2) * 0.8)
    if kind in ("mouse",):
        for s in (-1, 1):
            c.ball(20 + s * 11.4, 9.4, 7.4, 7.4, coat, z=1, rz=3, mid=2.9)
            c.ball(20 + s * 11.6, 9.8, 5.0, 5.0, bare, z=5, rz=1.5, mid=2.9)
    elif kind in ("badger", "bear", "otter", "mole"):
        r = 2.4 if kind == "mole" else 3.6 if kind == "otter" else 4.4
        for s in (-1, 1):
            c.ball(20 + s * 10.4, 10.6, r, r, coat, z=3, mid=2.6)
            c.ball(20 + s * 10.4, 11, r * 0.55, r * 0.55, coat, z=7, mid=1.0)
    elif kind in ("cat", "fox"):
        for s in (-1, 1):
            c.slab([(20 + s * 3, 11), (20 + s * 11, -1.4), (20 + s * 13, 15)], coat, z=6, mid=2.9, across=0.8 * s, down=0.4)
            c.slab([(20 + s * 5.6, 10.6), (20 + s * 10.4, 2.6), (20 + s * 11, 13)], bare, z=7, mid=2.2)
    elif kind == "hare":
        for s in (-1, 1):
            c.limb([(20 + s * 5, 12, 3.4), (20 + s * 6.4, 4, 3.6), (20 + s * 7.4, -5, 2.6)], coat, z=4, mid=2.9)
            c.limb([(20 + s * 5.2, 10, 1.6), (20 + s * 6.5, 3, 1.9), (20 + s * 7.3, -4, 1.2)], bare, z=8, mid=2.6)
    elif kind == "owl":
        for s in (-1, 1):
            c.slab([(20 + s * 4, 9), (20 + s * 12.4, 1.6), (20 + s * 12, 13)], coat, z=6, mid=2.4, across=0.8 * s)
    elif kind == "moth":
        for s in (-1, 1):
            stalk = c.limb([(20 + s * 4, 9, 0.9), (20 + s * 8, 3.4, 0.9), (20 + s * 13, 0.6, 0.7)], pale, z=6)
            for i in range(4):
                x, y = 20 + s * (6.4 + i * 1.9), 5.4 - i * 1.4
                c.limb([(x, y, 0.7), (x + s * 1.8, y + 2.8, 0.55)], pale, z=5.8, mid=3.0, part=stalk)
    # the head itself
    if kind == "toad":
        c.ball(20, 20, 13.6, 10, coat, z=9, rz=8, mid=3.0, gain=1.9, look=rough(1.1, 2.6, 4))
        for s in (-1, 1):
            c.ball(20 + s * 7.6, 11, 5.0, 5.0, coat, z=13, mid=3.4)
            c.ball(20 + s * 7.6, 11.4, 3.4, 3.4, GLOWING, z=19, rz=2, mid=2.6)
        c.ball(20, 27, 11, 4.6, pale, z=12, rz=5, mid=2.8)
    elif kind == "owl":
        c.ball(20, 18, 12.6, 12.4, coat, z=8, rz=8, mid=2.8, look=scales(0.7, 3, 3, 2))
        for s in (-1, 1):
            c.ball(20 + s * 5.4, 18, 6.4, 7.0, pale, z=14, rz=3, mid=3.4, look=fur(0.7 * s, 0.6, 2, 4, 1.6))
    elif kind in ("bird", "crow"):
        c.ball(20, 18, 11.4, 11.6, coat, z=8, rz=8, mid=2.9, look=both(fur(1.5, 0.9, 8, 3.4, 2.0), rough(0.5, 2.2, 5)))
        c.ball(20, 24, 7.6, 6.4, pale if kind == "bird" else coat, z=11, rz=5, mid=3.0)
    elif kind == "spider":
        c.ball(20, 18, 11.6, 11, coat, z=8, rz=8, mid=3.0, look=both(hide, rough(0.6, 1.6, 2)))
    elif kind == "moth":
        c.ball(20, 18, 10.8, 11, coat, z=8, rz=8, mid=3.4, look=hide)
        c.limb([(9, 29, 3.2), (15, 31.6, 4.0), (20, 32.4, 4.2), (25, 31.6, 4.0), (31, 29, 3.2)], pale, z=9, mid=3.2, look=both(hide, rough(0.9, 1.6, 7)))
    else:
        c.ball(20, 18, 11.4, 11, coat, z=8, rz=8, mid=2.9, look=hide)
        for s in (-1, 1):
            c.ball(20 + s * 7.6, 22.4, 4.6, 4.6, coat, z=8.6, rz=6, mid=3.0, look=hide)
    if kind == "hedgehog":
        c.ball(20, 20.4, 8.6, 8.8, ramp("7a5a44", "a8866a", "d2b494", "ecd6bc", "fff2e0"), z=14, rz=4, mid=2.5, look=hide)
        c.limb([(11, 12.6, 1.6), (15, 10.4, 2.0), (20, 9.6, 2.2), (25, 10.4, 2.0), (29, 12.6, 1.6)], coat, z=16, look=fur(1.5, 1.4, 4, 4, 1.6), mid=2.4)
    if kind == "badger":
        both_sides(c, [(14.6, 6.4, 2.0), (14, 14, 3.4), (13.4, 21, 3.0), (12.4, 26, 1.0)], BLACK, z=13.5, mid=2.2, look=hide)
        c.limb([(20, 6.6, 2.0), (20, 16, 2.7), (20, 24, 3.4)], WHITE, z=14, mid=2.9, look=hide)
    # the muzzle
    snout = {"badger": WHITE, "fox": WHITE, "bear": pale, "otter": pale, "mouse": pale, "mole": pale, "cat": pale, "hare": pale, "hedgehog": None}.get(kind)
    if snout is not None:
        for s in (-1, 1):
            c.ball(20 + s * 2.7, 24.6, 3.9, 3.3, snout, z=16, rz=4, mid=2.9)
        c.ball(20, 27.4, 2.8, 1.9, snout, z=14.5, mid=2.4)
    if kind in ("bear", "badger", "fox", "cat", "otter", "mouse", "mole", "hare", "hedgehog"):
        nose = PINK if kind in ("mouse", "mole", "hare", "cat") else BLACK
        y = 22.2 if kind != "mole" else 22.6
        c.ball(20, y, 2.5 if kind != "mole" else 3.4, 1.8 if kind != "mole" else 2.4, nose, z=22, mid=2.6, shine=1.2)
    beak = BRASS if kind in ("owl", "bird") else STEEL
    if kind == "owl":
        c.slab([(17.6, 20.4), (22.4, 20.4), (20, 26.6)], beak, z=22, mid=2.8, across=1.6, down=0.8)
    elif kind in ("bird", "crow"):
        c.slab([(15.6, 21.6), (24.4, 21.6), (20, 29.4)], beak, z=22, mid=2.7, across=1.8, down=0.6)
        c.slab([(16.4, 21), (23.6, 21), (20, 23)], beak, z=23, mid=3.4)
    # clothes and hats
    if "crest" in ex:
        for (x, y) in ((18, -2), (21.4, -3.6), (25, -1.6)):
            c.limb([(20, 8, 1.7), ((20 + x) / 2, 4, 1.4), (x, y, 0.5)], coat, z=12, mid=3)
    if "apron_full" in ex:
        c.cloth([(33, 12, 28), (40, 9.5, 30.5)], WHITE, z=9, folds=4, deep=0.6, mid=2.8)
        both_sides(c, [(13, 34, 1.4), (11, 30, 1.3)], WHITE, z=9.4)
    if "tailcoat" in ex:
        c.slab([(16.4, 31), (23.6, 31), (22.4, 41), (17.6, 41)], WHITE, z=8, mid=3.0)
        both_sides(c, [(14, 30.6, 1.6), (17.4, 36, 1.8), (18.8, 41, 1.4)], clothes, z=10, mid=2.6)
        both_sides(c, [(18.8, 32.6, 1.2), (16.8, 32, 1.7)], WHITE, z=12)
        c.ball(20, 32.6, 1.0, 1.0, BLACK, z=14)
    if "shawl" in ex:
        c.limb([(5, 34, 3.2), (12, 32.4, 3.8), (20, 35.6, 4.0), (28, 32.4, 3.8), (35, 34, 3.2)], [mix(q, P.WHITE, 0.35) for q in clothes], z=9, look=lock(0.3, 0.9, 3))
    if "bandana" in ex:
        c.limb([(11, 29.6, 2.0), (20, 32.2, 2.6), (29, 29.6, 2.0)], RED, z=10)
        c.slab([(14, 32), (26, 32), (20, 39)], RED, z=10.5, mid=2.4, across=0.8, down=0.6)
    if "bowtie" in ex:
        both_sides(c, [(18.8, 33.4, 1.0), (15.4, 33.4, 2.4)], RED, z=17)
        c.ball(20, 33.4, 1.5, 1.6, RED, z=20, mid=2.0)
    if "gown" in ex:
        c.limb([(8, 31.4, 1.4), (15, 34, 1.5), (20, 40, 1.4)], [mix(q, P.WHITE, 0.4) for q in clothes], z=9)
        c.limb([(32, 31.4, 1.4), (25, 34, 1.5), (20, 40, 1.4)], [mix(q, P.WHITE, 0.4) for q in clothes], z=9)
    if "thimble" in ex:
        dents = lambda x, y: np.where((np.floor(x) % 3 == 1) & (np.floor(y) % 3 == 1), -1.4, 0.1)
        c.cloth([(0, 12.4, 27.6), (10, 10.4, 29.6)], STEEL, z=15, mid=2.9, gain=2.1, look=dents)
        c.ball(20, 0.6, 7.8, 2.6, STEEL, z=17, mid=3.4, look=dents)
        c.limb([(10, 10.6, 1.4), (20, 11.8, 1.5), (30, 10.6, 1.4)], STEEL, z=18, mid=3.0)
    if "hardhat" in ex:
        _hardhat(c, look, clothes)
    if "chef" in ex:
        _chef(c, look, clothes)
    if "tophat" in ex:
        _tophat(c, look, clothes)
    if "baton" in ex:
        c.limb([(32.4, 41, 0.9), (37.4, 24, 0.7)], WHITE, z=13)
    if "oar" in ex:
        c.limb([(33.4, 41, 1.2), (35.4, 24, 1.2)], WOOD, z=0.8, mid=3)
        c.ball(36.2, 17, 2.6, 7.4, WOOD, z=1.6, mid=3)
    if "ladle" in ex:
        c.limb([(34, 41, 1.0), (35.4, 26, 1.0)], STEEL, z=13)
        c.ball(35.6, 22, 3.6, 3.2, STEEL, z=14, shine=1.0)
        c.ball(35.6, 21, 2.6, 1.4, ramp("5a1c10", "9c3a18", "d06a28", "f0a04a"), z=19)
    if "cards" in ex:
        for i in range(3):
            c.slab([(13 + i * 4, 34 - i), (18 + i * 4, 33.4 - i), (19.4 + i * 4, 41), (14 + i * 4, 41)], WHITE, z=11 + i, mid=3.4, bevel=0.6)
    if "brushes" in ex:
        for i in range(4):
            c.limb([(30 + i * 0.6, 41, 0.9), (31 + i * 2.4, 27 + abs(i - 1.5), 0.8)], WOOD, z=12 + i * 0.3)
            c.ball(31 + i * 2.4, 25 + abs(i - 1.5), 1.2, 1.9, (RED, WHITE, NAVY, LEAF)[i], z=14)
    if "toothpick" in ex:
        c.limb([(34, 41, 0.9), (35.4, 18, 0.5)], STRAW, z=13, mid=3.4)
    if "bow_long" in ex:
        _bow(c, look, clothes)
    if "watch" in ex:
        c.ball(28, 36.4, 3.6, 3.6, BRASS, z=11)
        c.ball(28, 36.4, 2.5, 2.5, LINEN, z=15, mid=3.4)
    p = c.done(line=0.5)
    if dressed:
        attire.stitches(p, wear["wear"], clothes, second, ex)
    _BUSTS[key] = p
    return p.copy()


def beast(key, look, mood):
    p = beast_bust(key, look)
    kind = look["kind"]
    coat = five(look["fur"])
    ex = look.get("extra", [])
    line = mix(INK, coat[0], 0.2)
    brow = coat[1] if sum(coat[3][:3]) > 330 else coat[4]

    def two(x, y, c):
        p.set(x, y, c)
        p.set(39 - x, y, c)

    def orb(cx, cy, r, iris, slit=False, white=None):
        """A round animal eye with a glint in it."""
        for (x0, flip) in ((cx, False), (39 - cx, True)):
            for y in range(-5, 6):
                for x in range(-5, 6):
                    d = math.hypot(x, y)
                    if d > r + 0.35:
                        continue
                    q = 1.0 if mood != "surprised" else 0.62
                    if slit:
                        dark = abs(x) < 1 and abs(y) <= r * (0.9 if mood != "surprised" else 1)
                    else:
                        dark = d <= r * 0.72 * q
                    c = INK if dark else iris if white is None or d <= r * 0.86 * q else white
                    if (mood == "angry" and y < -r * 0.2 + (x if not flip else -x) * 0.45) or (mood in ("sad", "worried") and y < -r * 0.35 - (x if not flip else -x) * 0.4):
                        c = line if y > -r * 0.2 - 1.4 + 0 * x else None
                    if c is not None:
                        p.set(x0 + x, cy + y, c)
            p.set(x0 - 1, cy - 1, P.WHITE)
            if r > 2.6:
                p.set(x0 - 1, cy - 2, P.WHITE)
                p.set(x0 + 1, cy + 1, mix(INK, P.WHITE, 0.45))

    def shut(cx, cy, wide=3):
        # dark fur needs a pale line
        c = line if sum(p.get(cx, cy)[:3]) > 300 else mix(coat[5], P.WHITE, 0.35)
        for x in range(-wide + 1, wide + 1):
            two(cx + x, cy + (0 if abs(x - 0.5) < wide * 0.6 else 1), c)

    def brows(cx, cy):
        for i in range(-2, 3):
            tilt = {"angry": i * 0.6, "sad": -i * 0.6, "worried": -i * 0.5, "surprised": -1.6, "happy": abs(i) * 0.4 - 0.6}.get(mood, abs(i) * 0.3)
            two(cx + i, int(round(cy + tilt)), brow)

    if kind == "toad":
        # the eyes sit on top; the mouth goes from one end to the other
        for x0 in (12, 27):
            for y in range(-1, 3):
                for x in range(-3, 4):
                    if mood == "happy":
                        if y == 1 and abs(x) < 3:
                            p.set(x0 + x, 11 + y, INK)
                    elif abs(x) <= (2 if mood != "surprised" else 1) and 0 <= y <= 1:
                        p.set(x0 + x, 11 + y, INK)
            if mood in ("sad", "worried", "angry"):
                for x in range(-3, 4):
                    k = x if x0 < 20 else -x
                    p.set(x0 + x, 9 + int(round((k if mood == "angry" else -k) * 0.4)), coat[1])
        m = mix(coat[0], INK, 0.4)
        curve = {"happy": 2.6, "neutral": -0.8, "surprised": 0, "angry": -2.4, "sad": -2.4, "worried": -1.4}[mood]
        for x in range(9, 31):
            t = (x - 19.5) / 10.5
            p.set(x, int(round(23.4 - curve * t * t + curve * 0.5)), m)
        if mood == "surprised":
            for y in range(24, 28):
                for x in range(16, 24):
                    if ((x - 19.5) / 4) ** 2 + ((y - 25.5) / 2.2) ** 2 <= 1:
                        p.set(x, y, P.RED[1])
        two(17, 20, coat[1])
        for (x, y) in ((9, 18), (30, 17), (13, 27), (27, 26)):
            p.set(x, y, coat[4])
    elif kind == "owl":
        iris = P.LANTERN[3] if "mask_face" in ex else rgba("b8702a")
        if mood == "happy":
            shut(14, 18, 4)
        else:
            orb(14, 18, 4.2 if mood == "surprised" else 3.6, iris)
        for i in range(-4, 5):
            tilt = {"angry": i * 0.55, "sad": -i * 0.5, "worried": -i * 0.4}.get(mood, -abs(i) * 0.2 + 0.4)
            two(14 + i, int(round(12.6 + tilt - (1 if mood == "surprised" else 0))), coat[1])
        if mood in ("happy", "surprised"):
            p.hline(18, 21, 27, P.RED[2])
            p.hline(19, 20, 28, P.RED[1])
    elif kind in ("bird", "crow"):
        if mood == "happy":
            shut(14, 17, 3)
        else:
            orb(14, 17, 2.7 if mood != "surprised" else 3.2, rgba("7a4a20") if kind == "bird" else rgba("d8a83a"))
        brows(14, 12)
        if mood in ("happy", "surprised"):
            for (y, x0, x1) in ((29, 18, 21), (30, 18, 21), (31, 19, 20)):
                p.hline(x0, x1, y, P.RED[2] if y < 31 else P.RED[1])
            p.hline(17, 22, 32, BRASS[1] if kind == "bird" else STEEL[1])
    elif kind == "spider":
        col = P.RED[4] if look["fur"][0][0] < 80 else rgba("3a5a8a")
        for (x, y, r) in ((14, 20, 2), (9, 16, 1), (17, 13, 1), (11, 11, 1)):
            if mood == "happy":
                for (dx, dy) in ((-r, 1), (-r + 1, 0), (r - 1, 0), (r, 1)):
                    two(x + dx, y + dy, col)
            else:
                rr = r + (1 if mood == "surprised" and r > 1 else 0)
                for yy in range(-rr + 1, rr + 1):
                    for xx in range(-rr + 1, rr + 1):
                        if rr < 2 or (xx, yy) not in ((-rr + 1, -rr + 1), (rr, -rr + 1), (-rr + 1, rr), (rr, rr)):
                            two(x + xx, y + yy, mix(col, INK, 0.35 if yy == rr else 0))
                two(x, y - rr + 1, P.WHITE if r > 1 else mix(col, P.WHITE, 0.5))
        if mood in ("angry", "sad", "worried"):
            for i in range(-2, 4):
                two(14 + i, int(round(17 + (i * 0.6 if mood == "angry" else -i * 0.5))), brow)
        two(18, 26, P.BONE[4])
        two(18, 27, P.BONE[4])
        two(18, 28, P.BONE[2])
        two(17, 25, line)
        if mood == "happy":
            p.hline(16, 23, 25, line)
            two(15, 24, line)
        elif mood in ("sad", "worried"):
            p.hline(17, 22, 24, line)
            two(16, 25, line)
        else:
            p.hline(17, 22, 25, line)
    else:
        small = kind == "mole"
        ey = 17
        iris = {"cat": rgba("8ad04a"), "fox": rgba("c8802a"), "hare": rgba("8a5a34"), "bear": rgba("7a4a24"), "badger": rgba("a8784a"), "otter": rgba("7a5a2a"),
                "mouse": rgba("5a3a4a"), "hedgehog": rgba("7a4a30"), "moth": rgba("e0b0e8")}.get(kind, rgba("6a4a3a"))
        if kind == "moth":
            if mood == "happy":
                shut(14, 18, 4)
            else:
                orb(14, 18, 3.6, rgba("3a2a4e"))
                for x0 in (13, 26):
                    p.set(x0 + 2, 20, iris)
        elif mood == "happy":
            shut(14, ey, 3)
        elif small and "glasses" not in ex:
            orb(14, ey, 1.4, INK)
        else:
            orb(14, ey, 2.3 if mood != "surprised" else 3.0, iris, slit=kind == "cat", white=P.WHITE if mood == "surprised" and kind != "cat" else None)
        brows(14, ey - 4 if kind != "moth" else 13)
        # the mouth under the muzzle
        m = mix(coat[0], INK, 0.55)
        y = 27 if kind != "moth" else 25
        if mood == "happy":
            p.set(19, y - 1, m)
            p.set(20, y - 1, m)
            for (x, yy) in ((15, y - 1), (16, y), (17, y), (18, y)):
                two(x, yy, m)
            for (yy, x0, x1) in ((y + 1, 17, 22), (y + 2, 18, 21)):
                p.hline(x0, x1, yy, P.RED[2] if yy == y + 1 else P.PINK[3])
            p.hline(18, 21, y + 3, m)
            two(16, y + 1, m)
            two(17, y + 2, m)
        elif mood in ("sad", "worried"):
            p.hline(18, 21, y, m)
            two(17, y + 1, m)
        elif mood == "angry":
            p.hline(16, 23, y, m)
            for x in range(17, 23):
                p.set(x, y + 1, P.WHITE if x % 2 else mix(P.WHITE, coat[2], 0.4))
            p.hline(16, 23, y + 2, m)
        elif mood == "surprised":
            for (yy, x0, x1) in ((y, 18, 21), (y + 1, 17, 22), (y + 2, 18, 21)):
                p.hline(x0, x1, yy, m)
            p.hline(18, 21, y + 1, P.RED[2])
        else:
            for (x, yy) in ((19, y - 1), (18, y), (17, y), (16, y - 1)):
                two(x, yy, m)
        if kind in ("mouse", "hare"):
            two(19, y + 1, P.WHITE)
            two(19, y + 2, WHITE[2]) if mood not in ("happy", "surprised") else None
        if kind in ("cat", "mouse", "otter", "hare", "fox"):
            w = mix(coat[5], P.WHITE, 0.3) if kind == "cat" else mix(coat[1], INK, 0.1)
            for i in range(7):
                two(11 - i, 24 - i // 3, w if i % 2 == 0 or i < 5 else None)
                two(11 - i, 26 + i // 4, w if i < 6 else None)
    if "glasses" in ex:
        glasses(p, 17 if kind != "spider" else 19, rgba("2a2036") if sum(coat[3][:3]) > 300 else rgba("c8b890"))
    if "watch" in ex:
        p.vline(28, 34, 36, INK)
        p.hline(28, 29, 36, INK)
    if "cards" in ex:
        for (x, y, c) in ((16, 36, P.RED[3]), (20, 35, INK), (25, 35, P.RED[3]), (17, 37, P.RED[3]), (15, 37, P.RED[3]), (16, 38, P.RED[3]), (24, 36, P.RED[3]), (26, 36, P.RED[3]), (25, 37, P.RED[3])):
            p.set(x, y, c)
    if "crest" in ex and mood == "surprised":
        p.set(20, 1, coat[5])
    return p


# --- the ones there is only one of -----------------------------------------------------------------------------------

def spark(colours, rim, mood, rays=0, star=False, eye="5a2a0a"):
    """Pip, Lumen, Mote and the Sun: a light with a face in it."""
    p = Pix(PW, PW)
    cx, cy = 19.5, 20.0 if not star else 20.5
    for y in range(PW):
        for x in range(PW):
            dx, dy = x - cx, y - cy
            d = math.hypot(dx, dy)
            a = math.atan2(dy, dx)
            if star:
                # five soft points
                k = (a + math.pi / 2) / math.tau * 5
                f = abs((k % 1) - 0.5) * 2
                r = 8.2 + 10.0 * f ** 1.6
            elif rays:
                k = (a / math.tau * rays) % 1
                f = abs(k - 0.5) * 2
                long = 19.0 if int(a / math.tau * rays + rays) % 2 == 0 else 16.6
                r = 12.4 + (long - 12.4) * max(0.0, f - 0.42) / 0.58
            else:
                r = 12.8
            if d <= r:
                body = min(1.0, d / (12.8 if not star else r))
                k = 4.5 - body ** 1.7 * 3.0 - (dx * 0.05 + dy * 0.07)
                if rays and d > 12.6:
                    k = 2.6 - (d - 12.6) * 0.25
                k = math.floor(k * 3 + (((x * 2 + y * 3) % 4) + 0.5) / 4) / 3
                p.set(x, y, tone(colours, k))
            elif not rays and not star:
                h = max(0.0, 1 - (d - r) / 6.5)
                h = math.floor(h * 6 + (((x * 2 + y * 3) % 4) + 0.5) / 4) / 6
                if h > 0:
                    p.set(x, y, colours[2][:3] + (int(170 * h),))
    if rays:
        for k in range(64):
            a = k / 64 * math.tau
            x, y = int(round(cx + math.cos(a) * 12.6)), int(round(cy + math.sin(a) * 12.6))
            c = p.get(x, y)
            if c[3]:
                p.set(x, y, mix(c, colours[0], 0.45))
    face(p, mood, colours[:5], rgba(eye), 18)
    if rim is not None and (rays or star):
        p.outline(rim)
    return p


def face(p, mood, skin, iris, y):
    """A plain, friendly face on something round."""
    features(p, mood, skin, iris, mix(skin[0], INK, 0.2), y=y)
    for (x, yy) in ((19, y + 3), (19, y + 4), (20, y + 5), (19, y + 5), (21, y + 4)):
        p.set(x, yy, skin[3])
    mouth(p, mood, skin, y + 7)


def burlap(mood):
    """A sack of straw with stitches where it matters."""
    key = "burlap"
    if key not in _BUSTS:
        c = Clay(PW, PW, steps=3)
        sack = ramp("6e4e28", "a07a42", "cca464", "e6c88c", "f8e6b8")
        weave = both(lambda x, y: np.where((np.floor(x) + np.floor(y)) % 2 == 0, 0.22, -0.22), rough(0.6, 4, 3))
        shoulders(c, RED, folds=4)
        for i in range(9):
            a = -0.5 + i * 0.52
            c.limb([(20, 31, 1.6), (20 + math.cos(a) * 11 - 2, 32 + abs(math.sin(a * 1.4)) * 5, 0.5)], STRAW, z=5 + i % 2, mid=3)
        c.ball(20, 19.6, 11, 11.4, sack, z=9, rz=8, mid=2.6, look=weave)
        c.limb([(12, 30, 1.2), (20, 31.4, 1.4), (28, 30, 1.2)], WOOD, z=13)
        _strawhat(c, {}, None)
        _BUSTS[key] = c.done(line=0.5)
    p = _BUSTS[key].copy()
    # button eyes, one of them hanging by a thread
    for (x, y) in ((14, 19), (25, 20 if mood != "surprised" else 19)):
        if mood == "happy":
            for (dx, dy) in ((-2, 1), (-1, 0), (0, 0), (1, 1)):
                p.set(x + dx, y + dy, INK)
            continue
        r = 2.6 if mood != "surprised" else 3.2
        for yy in range(-3, 4):
            for xx in range(-3, 4):
                if math.hypot(xx, yy) <= r:
                    p.set(x + xx, y + yy, tone(BLACK, 2.6 - (xx + yy) * 0.35))
        for (dx, dy) in ((-1, -1), (1, 1), (1, -1), (-1, 1)):
            p.set(x + dx, y + dy, BONE[3])
    for i in range(-2, 3):
        tilt = {"angry": i * 0.6, "sad": -i * 0.6, "worried": -i * 0.5, "surprised": -1.5}.get(mood, abs(i) * 0.3)
        for (x, s) in ((14, 1), (25, -1)):
            p.set(x + i * s, int(round(14.6 + tilt)), WOOD[1])
    curve = {"happy": 2.4, "neutral": 0.4, "surprised": 0, "angry": -1.6, "sad": -2.0, "worried": -0.8}[mood]
    for x in range(14, 26):
        t = (x - 19.5) / 6
        y = int(round(26 - curve * t * t + curve * 0.4 + (math.sin(x * 1.6) * 0.8 if mood == "worried" else 0)))
        p.set(x, y, WOOD[0])
        if x % 3 == 0:
            p.set(x, y - 1, WOOD[0])
            p.set(x, y + 1, WOOD[0])
    for y in range(8 + 14, 30, 3):
        p.set(29, y, WOOD[1])
    return p


def grandmother(mood):
    """The oak: a round trunk in plates of bark, a sawn branch for a nose, moss for a beard, leaves for hair, and two
    knotholes with something kind in them."""
    p = Pix(PW, PW)
    bark = ramp("24130e", "3f2417", "5e3a24", "825634", "a87a4e", "caa272", "e6c698")

    def seam(i, y):
        return -2 + i * 5.4 + math.sin(y * 0.17 + i * 1.9) * 1.3 + (smooth_noise(y, i * 9, 5, 4) - 0.5) * 2.4

    for y in range(PW):
        for x in range(PW):
            u = (x - 19.5) / 20.0
            k = 3.5 - u * 1.0 - max(0.0, abs(u) - 0.62) * 4.2
            for i in range(9):
                d = x - seam(i, y)
                if -0.6 <= d < 0.7:
                    k -= 1.7
                elif 0.7 <= d < 1.7:
                    k += 0.7
                elif -1.6 <= d < -0.6:
                    k -= 0.6
            plate = sum(1 for i in range(9) if x >= seam(i, y))
            if (y + int(hash2(plate, 3, 6) * 9)) % 9 == 0 and hash2(plate, y // 9, 5) > 0.35:
                k -= 1.2
            p.set(x, y, tone(bark, k))

    def lump(cx, cy, rx, ry, k0, cut=None):
        for y in range(PW):
            for x in range(PW):
                d = ((x + 0.5 - cx) / rx) ** 2 + ((y + 0.5 - cy) / ry) ** 2
                if d <= 1 and not (cut and cut(x, y)):
                    k = k0 - (y + 0.5 - cy) / ry * 1.25 - (x + 0.5 - cx) / rx * 0.7
                    p.set(x, y, tone(bark, k))
                elif 1 < d <= 1.45 and y > cy and p.get(x, y)[3]:
                    p.set(x, y, mix(p.get(x, y), bark[0], 0.4))

    # cheeks, and brows as thick as an arm
    if mood == "happy":
        lump(8.5, 25.5, 4.6, 2.6, 3.7)
        lump(31.5, 25.5, 4.6, 2.6, 3.3)
    tilt = {"angry": 1.7, "sad": -1.6, "worried": -1.3}.get(mood, 0.0)
    high = {"surprised": -2.2, "happy": -0.8}.get(mood, 0.0)
    for s in (-1, 1):
        ex = 20 + s * 8
        tall = {"happy": 2.0, "surprised": 5.0}.get(mood, 4.0)
        # a knothole: rings around the outside, dark inside
        for y in range(PW):
            for x in range(PW):
                d = math.hypot((x + 0.5 - ex) / 5.2, (y + 0.5 - 18.5) / (tall + 1.3))
                if d <= 1.24:
                    if d > 1.0:
                        p.set(x, y, tone(bark, 4.6 if y > 18 else 1.4))
                    else:
                        p.set(x, y, bark[0] if d > 0.78 else INK)
        if mood == "happy":
            for x in range(-3, 4):
                yy = 19 - (2 if abs(x) < 2 else 1 if abs(x) == 2 else 0)
                p.set(int(ex) + x, yy, P.LANTERN[4])
                p.set(int(ex) + x, yy + 1, P.LANTERN[2])
        else:
            r = 1.75 if mood != "surprised" else 2.3
            for y in range(-3, 4):
                for x in range(-3, 4):
                    d = math.hypot(x, y)
                    if d <= r + 1.1:
                        q = p.get(int(ex) + x, 18 + y)
                        p.set(int(ex) + x, 18 + y, P.LANTERN[4 if y < 1 else 3] if d <= r else mix(q, P.LANTERN[2], 0.35))
            p.set(int(ex) - 1, 17, P.WHITE)
        for i in range(-6, 7):
            y0 = 12.6 + high + tilt * (-s * i / 6.0) + (i / 6.0) ** 2 * 1.2
            for k in range(4):
                p.set(int(ex) + i, int(round(y0)) + k, tone(bark, (4.9, 3.9, 2.7, 1.2)[k] - (0.5 if s > 0 else 0) - (0.8 if (i + 20) % 5 == 0 and k else 0)))
    # a branch that somebody sawed off long ago
    lump(19.5, 21.5, 2.8, 4.4, 3.8)
    p.ellipse(20, 25, 4.2, 3.7, bark[1])
    p.ellipse(19.8, 24.8, 3.5, 3.0, bark[5])
    p.ellipse(19.9, 24.9, 2.4, 2.0, bark[4])
    p.ellipse(19.8, 24.8, 1.6, 1.3, bark[5])
    p.set(19, 24, bark[3])
    p.set(17, 23, bark[6])
    p.set(18, 22, bark[6])
    curve = {"happy": 3.6, "neutral": 1.6, "surprised": 0, "angry": -1.8, "sad": -2.4, "worried": -1.2}[mood]
    wide = 6.5 if mood == "surprised" else 10.5
    for x in range(int(19.5 - wide), int(20.5 + wide) + 1):
        t = (x - 19.5) / wide
        y = int(round(31.6 - curve * t * t + curve * 0.35))
        deep = 4 if mood == "surprised" and abs(t) < 0.6 else 3 if mood == "happy" and abs(t) < 0.7 else 2 if abs(t) < 0.85 else 1
        p.set(x, y - 1, bark[4] if abs(t) < 0.8 else bark[2])
        for k in range(deep):
            p.set(x, y + k, INK if k < deep - 1 or deep == 1 else bark[0])
        p.set(x, y + deep, tone(bark, 4.7 - t * 0.6))
    if curve > 0:
        for (x, y) in ((8, 27), (8, 28), (9, 29), (31, 27), (31, 28), (30, 29)):
            p.set(x, y, bark[1])
    # moss for a beard: cushions, light on top
    moss_ = ramp("2a3a1e", "3f5327", "5b7231", "7f9440", "a9b85a", "cfdc86")
    for i, (cx, cy, r) in enumerate(((4, 39, 4.6), (36, 39.5, 4.4), (11, 40.5, 4.8), (29, 40.6, 4.8), (20, 41.5, 5.0), (1, 33, 2.6), (38.5, 34, 2.4))):
        for y in range(PW):
            for x in range(PW):
                d = math.hypot((x + 0.5 - cx) / 1.15, y + 0.5 - cy) / r + (hash2(x, y, 9) - 0.5) * 0.16
                if d <= 1:
                    p.set(x, y, tone(moss_, 3.0 - (y + 0.5 - cy) / r * 1.6 - (x + 0.5 - cx) / r * 0.5 + (hash2(x, y, i) > 0.84) * 0.8))
                elif d < 1.22 and y > cy - r * 0.5:
                    p.set(x, y, mix(p.get(x, y), bark[0], 0.35))
    # leaves for hair, one clump over the other, and a few that never listen
    for i, (cx, cy, r) in enumerate(((2, 3, 5.4), (38, 3, 5.4), (9, 1, 5.6), (31, 1.4, 5.6), (17, 0, 5.4), (24, 0.4, 5.2), (5, 7.6, 3.6), (35.4, 8, 3.6), (13.5, 4.2, 3.4), (27, 4.8, 3.2), (20.4, 3.4, 3.0))):
        for y in range(0, 16):
            for x in range(PW):
                d = math.hypot((x + 0.5 - cx) / 1.1, y + 0.5 - cy) / r + (hash2(x // 2, y // 2, 11 + i) - 0.5) * 0.22
                if d <= 1:
                    k = 2.5 - (y + 0.5 - cy) / r * 1.5 - (x + 0.5 - cx) / r * 0.6
                    if (x * 2 + y * 3 + i) % 7 == 0:
                        k += 0.9
                    p.set(x, y, tone(LEAF, k))
                elif d < 1.24 and y > cy:
                    p.set(x, y, mix(p.get(x, y), bark[0], 0.5))
    for (x, y, k) in ((9, 11, 3), (10, 11, 4), (10, 12, 3), (11, 12, 2), (22, 8, 4), (23, 8, 3), (23, 9, 3), (24, 9, 2), (30, 10, 4), (31, 10, 3), (31, 11, 2)):
        p.set(x, y, LEAF[k])
    # lodgers: a snail, and two toadstools that pay no rent
    for (x, y, c) in ((34, 27, BRASS[2]), (35, 27, BRASS[3]), (36, 27, BRASS[3]), (34, 28, BRASS[3]), (35, 28, BRASS[1]), (36, 28, BRASS[4] if len(BRASS) > 4 else BRASS[3]), (37, 28, BRASS[2]),
                      (34, 29, BRASS[2]), (35, 29, BRASS[2]), (36, 29, BRASS[1]), (32, 30, LINEN[3]), (33, 30, LINEN[3]), (34, 30, LINEN[2]), (35, 30, LINEN[2]), (36, 30, LINEN[2]), (37, 30, LINEN[1]),
                      (32, 29, LINEN[3]), (31, 28, LINEN[2])):
        p.set(x, y, c)
    for (x0, y0) in ((2, 25), (5, 28)):
        for (dx, dy, c) in ((1, 0, P.RED[4]), (2, 0, P.RED[3]), (0, 1, P.RED[3]), (1, 1, P.WHITE), (2, 1, P.RED[3]), (3, 1, P.RED[2]), (1, 2, LINEN[3]), (2, 2, LINEN[1])):
            p.set(x0 + dx, y0 + dy, c)
    return p


def marigold(mood):
    """A frog in her best apron, with a flower behind where an ear would be."""
    key = "marigold"
    skin = SKINS["frog"]
    if key not in _BUSTS:
        c = Clay(PW, PW, steps=3)
        c.cloth([(28, 11, 29), (33, 5, 35), (40, 3, 37)], skin, z=1, mid=2.4)
        c.cloth([(31, 12.4, 27.6), (40, 9, 31)], PINK, z=6, folds=5, deep=0.7, mid=2.8)
        both_sides(c, [(13, 32, 1.2), (11, 28.6, 1.1)], PINK, z=7)
        c.ball(20, 20.6, 13.4, 9.6, skin, z=8, rz=8, mid=2.7, gain=1.9, look=rough(0.5, 3, 2))
        c.ball(20, 26, 10.4, 5.0, ramp("9c9a5a", "c8c884", "eaeab8", "fafadc", "ffffff"), z=11, rz=5, mid=2.4)
        for s in (-1, 1):
            c.ball(20 + s * 7.4, 11, 5.4, 5.4, skin, z=12, mid=2.9)
            c.ball(20 + s * 7.4, 11, 4.0, 4.0, WHITE, z=18, rz=2, mid=3.6)
        for i in range(6):
            a = i / 6 * math.tau
            c.ball(32 + math.cos(a) * 2.7, 6.4 + math.sin(a) * 2.7, 1.9, 1.9, PINK, z=20, mid=3)
        c.ball(32, 6.4, 1.8, 1.8, GLOWING, z=24, mid=3)
        _BUSTS[key] = c.done(line=0.5)
    p = _BUSTS[key].copy()
    for x0 in (12, 27):
        if mood == "happy":
            for y in range(7, 16):
                for x in range(-4, 5):
                    if math.hypot(x, y - 11) <= 4.2:
                        p.set(x0 + x, y, skin[2] if y < 12 else skin[1])
            for (dx, dy) in ((-3, 1), (-2, 0), (-1, -0), (0, 0), (1, 0), (2, 0), (3, 1)):
                p.set(x0 + dx, 11 + dy, INK)
            continue
        r = 2.4 if mood != "surprised" else 1.6
        for y in range(-3, 4):
            for x in range(-3, 4):
                if math.hypot(x, y) <= r:
                    p.set(x0 + x, 11 + y + (1 if mood in ("sad", "worried") else 0), INK)
        p.set(x0 - 1, 10 + (1 if mood in ("sad", "worried") else 0), P.WHITE)
        if mood in ("angry", "sad", "worried"):
            for i in range(-4, 5):
                k = i if x0 < 20 else -i
                y = 8 + (k if mood == "angry" else -k) * 0.45
                for yy in range(6, int(round(y)) + 1):
                    if math.hypot(i, yy - 11) <= 5:
                        p.set(x0 + i, yy, skin[2])
                p.set(x0 + i, int(round(y)), skin[0])
    m = mix(skin[0], INK, 0.4)
    curve = {"happy": 3.2, "neutral": 1.2, "surprised": 0.4, "angry": -2.2, "sad": -2.2, "worried": -1.0}[mood]
    for x in range(8, 32):
        t = (x - 19.5) / 11.5
        p.set(x, int(round(22 - curve * t * t + curve * 0.5)), m)
    if mood in ("happy", "surprised"):
        wide = 6 if mood == "happy" else 3.4
        for y in range(23, 28):
            for x in range(10, 30):
                if ((x - 19.5) / wide) ** 2 + ((y - 23.6) / 3.2) ** 2 <= 1:
                    p.set(x, y, P.RED[2] if y < 25 else P.PINK[3])
    p.set(18, 18, skin[1])
    p.set(21, 18, skin[1])
    for (x, y) in ((9, 22), (10, 22), (29, 22), (30, 22)):
        p.set(x, y, mix(p.get(x, y), P.PINK[3], 0.6 if mood == "happy" else 0.35))
    return p


def vey(mood):
    """The Matron: eight eyes, and all of them on you."""
    key = "vey"
    r = ramp("140a28", "261444", "40266c", "62449a", "8c70c0", "bca8e0")
    if key not in _BUSTS:
        c = Clay(PW, PW, steps=3)
        for s in (-1, 1):
            for i in range(3):
                c.limb([(20 + s * 11, 28 + i * 3, 1.6), (20 + s * 18, 18 + i * 6, 1.3), (20 + s * 21, 28 + i * 6, 0.8)], r, z=-2, mid=2.6)
        c.ball(20, 24, 16, 14.6, r, z=2, rz=8, mid=2.2, look=both(fur(1.3, 0.8, 4, 5, 2), rough(0.5, 2, 3)))
        c.ball(20, 19, 13, 12.6, r, z=8, rz=8, mid=2.8, look=fur(1.4, 0.8, 7, 5, 2))
        # a lace collar and a pearl: she is a lady
        for i in range(9):
            a = math.pi * (0.1 + i * 0.1)
            c.ball(20 - math.cos(a) * 13, 31 + math.sin(a) * 4.6, 2.3, 2.0, WHITE, z=12 + i % 2, mid=2.8)
        c.ball(20, 37, 2.0, 2.0, WHITE, z=16, mid=3.4, shine=1.0)
        c.limb([(20, 6.6, 1.2), (20, 14, 0.8)], r, z=17, mid=3.6)
        _BUSTS[key] = c.done(line=0.5)
    p = _BUSTS[key].copy()
    col = P.RED[4] if mood != "sad" else P.VIOLET[5]
    for (x, y, big) in ((14, 20, 2), (9, 16, 1), (12, 12, 1), (17, 14, 1)):
        for xx in (x, 39 - x):
            if mood == "happy":
                for (dx, dy) in ((-big, 1), (0, 0), (big, 1), (-1, 0) if big > 1 else (0, 0), (1, 0) if big > 1 else (0, 0)):
                    p.set(xx + dx, y + dy, col)
                continue
            rr = big + (0.8 if mood == "surprised" else 0.3)
            for yy in range(-3, 4):
                for dx in range(-3, 4):
                    if math.hypot(dx, yy) <= rr:
                        p.set(xx + dx, y + yy, mix(col, r[0], 0.4 if yy > 0 else 0))
            p.set(xx - (1 if big > 1 else 0), y - 1 if big > 1 else y, P.WHITE if big > 1 else mix(col, P.WHITE, 0.6))
    if mood in ("angry", "worried", "sad"):
        for i in range(-3, 4):
            for (x, s) in ((14, 1), (25, -1)):
                p.set(x + i * s, int(round(16.8 + (i * 0.6 if mood == "angry" else -i * 0.5))), r[5])
    m = r[0]
    curve = {"happy": 2.0, "angry": -1.4, "sad": -1.6, "worried": -1.0}.get(mood, 0.6)
    for x in range(14, 26):
        t = (x - 19.5) / 6
        p.set(x, int(round(26 - curve * t * t + curve * 0.4)), m)
    for x in (17, 22):
        for (yy, c) in ((27, BONE[4]), (28, BONE[4]), (29, BONE[2])):
            p.set(x, yy, c)
    return p


def nix(mood):
    """A weaver's girl with buttons in her hair and four thin legs more than you."""
    key = "nix"
    look = dict(skin="pale", hair=rgba("3a2560"), clothes=P.VIOLET[2], extra=[], hairstyle="bun")
    if key not in _BUSTS:
        c = Clay(PW, PW, steps=3)
        for s in (-1, 1):
            for i in range(2):
                c.limb([(20 + s * 12, 34 + i * 3, 1.3), (20 + s * 17.4, 22 + i * 7, 1.1), (20 + s * 20.6, 30 + i * 6, 0.7)], BLACK, z=-1, mid=2.6)
        cloth, locks = hues(look["clothes"]), hues(look["hair"])
        shoulders(c, cloth)
        attire.put_on(c, "dress", cloth, WHITE)
        neck(c, SKINS["pale"])
        head(c, SKINS["pale"])
        hair(c, look, locks)
        for (x, y, r) in ((13, 11, RED), (17, 9, BRASS), (23, 9, hues(P.TEAL[3])), (27, 11, RED)):
            c.ball(x, y, 1.7, 1.7, r, z=20, mid=3)
        p = c.done(line=0.5)
        strands(c, p, look, locks)
        attire.stitches(p, "dress", cloth, WHITE)
        _BUSTS[key] = p
    p = _BUSTS[key].copy()
    features(p, mood, SKINS["pale"], rgba(IRIS["nix"]), mix(look["hair"], SKINS["pale"][1], 0.2), lash=True)
    mouth(p, mood, SKINS["pale"])
    # two more, small ones, up on the brow
    if mood != "happy":
        for x in (16, 23):
            p.set(x, 13, rgba("7a2a48"))
    return p


def gizzle(mood):
    look = dict(skin="green", hair=rgba("2a1a16"), clothes=rgba("a2683e"), extra=["glasses", "ears"], hairstyle="bald")
    return human("gizzle", look, mood)


def nocturne(look, mood):
    """Behind her: the night, with everything in it."""
    p = human("nocturne", look, mood)
    q = Pix(PW, PW)
    wing = ramp("16142a", "262444", "3c3a62", "5a5884", "8684ac")
    for y in range(PW):
        for x in range(PW):
            dx, dy = (x + 0.5 - 20) / 20.5, (y + 0.5 - 26) / 19
            d = dx * dx + dy * dy
            if d <= 1 and abs(x - 19.5) > 3:
                rib = math.sin(math.atan2(dy + 0.5, abs(dx)) * 14)
                k = 2.2 + rib * 0.5 - d * 1.1 + (smooth_noise(x, y, 3, 5) - 0.5) * 0.8 - (0.4 if x > 20 else 0)
                q.set(x, y, tone(wing, k))
    for i in range(16):
        x, y = int(hash2(i, 1, 9) * 40), int(12 + hash2(i, 2, 9) * 27)
        if q.get(x, y)[3]:
            q.set(x, y, P.LANTERN[5] if i % 3 else P.WHITE)
    q.outline(INK)
    q.paste(p, 0, 0)
    return q


SPECIAL = {
    "pip": lambda m: spark(GLOWING, None, m), "lumen": lambda m: spark(ramp("2c4a9c", "5a84d8", "94bcf4", "cce4ff", "ffffff"), None, m, eye="1e3470"),
    "sun": lambda m: spark(GLOWING, rgba("7a3410"), m, rays=12), "mote": lambda m: spark(GLOWING, rgba("7a3410"), m, star=True),
    "burlap": burlap, "grandmother": grandmother, "marigold": marigold, "vey": vey, "nix": nix, "gizzle": gizzle,
}


# --- the wanderer -------------------------------------------------------------------------------------------------------

def _grey(shift):
    """A colourless ramp the game can dye. Shadows lean to violet; the shift keeps two ramps from being the same."""
    return [(92 + shift, 80, 112, 255), (158 + shift, 146, 170, 255), (212 + shift, 208, 214, 255), (238 + shift, 237, 238, 255), (255 - shift, 255, 255, 255)]


def hero_layers():
    """The hero's own face, one grey layer for every part that has a colour of its own, and one for the lines."""
    locks, cloak, wrap, chin = (_grey(i) for i in range(4))
    # the same cloth where less light gets to it
    inner = [mix(q, rgba("6a5a86"), 0.42) for q in cloak]
    skin = [(128, 80, 80, 255), (194, 152, 140, 255), (236, 220, 212, 255), (252, 248, 244, 255), (255, 255, 255, 255)]
    look = dict(hairstyle="short", extra=[])

    def sculpt(scarf=False, bearded=False):
        c = Clay(PW, PW, steps=3)
        shoulders(c, cloak)
        attire.travelling(c, cloak, inner)
        neck(c, skin)
        head(c, skin)
        hair(c, look, locks)
        if scarf:
            c.limb([(11.4, 29.6, 2.0), (15.6, 31.8, 2.5), (20, 32.6, 2.7), (24.4, 31.8, 2.5), (28.6, 29.6, 2.0)], wrap, z=16, look=lock(0.2, 0.6, 2))
            c.limb([(24.6, 32.4, 2.0), (26.6, 36, 2.3), (27.2, 40, 2.4)], wrap, z=16.4, look=lock(1.4, 0.7, 2))
        if bearded:
            cap(c, 20, 23, 8.8, 7.8, chin, 11.4, lambda x, y: y > 24.2 - np.abs(x - 20) * 0.36, rz=6.4, mid=2.3, look=rough(0.9, 1.4, 6))
            both_sides(c, [(19.6, 24.0, 1.3), (16.6, 24.6, 1.5), (13.4, 26.4, 0.7)], chin, z=14.5, mid=2.9)
        p = c.done(line=0.5)
        strands(c, p, look, locks)
        return c, p

    out = {n: Pix(PW, PW) for n in ("skin", "hair", "cloak", "line", "scarf", "eyes", "beard")}

    def split(c, p, names):
        for y in range(PW):
            for x in range(PW):
                m = c.mat[y, x]
                name = names.get(id(c.ramps[m])) if m >= 0 else None
                if name:
                    out[name].set(x, y, p.p[x, y])
                elif m < 0 and p.p[x, y][3] and "line" in names.values():
                    out["line"].set(x, y, p.p[x, y])

    c, p = sculpt()
    split(c, p, {id(skin): "skin", id(locks): "hair", id(cloak): "cloak", id(inner): "cloak", 0: "line"})
    bare = c.mat >= 0
    # what is made of brass keeps its colour whatever the cloth is dyed
    for (x, y, k) in attire.BUCKLE:
        out["line"].set(x, y, P.GOLD[k])
    c, p = sculpt(scarf=True)
    c.mat[~bare] = -1
    split(c, p, {id(wrap): "scarf"})
    c, p = sculpt(bearded=True)
    split(c, p, {id(chin): "beard"})

    # the face: drawn once in marker colours, then every mark goes to the layer that dyes it
    mark = Pix(PW, PW)
    iris, brow = (255, 0, 254, 255), (0, 255, 1, 255)
    tones = [(150, 104, 104, 255), (206, 170, 158, 255), (238, 224, 218, 255), (252, 250, 247, 255), (255, 254, 255, 255)]
    features(mark, "neutral", tones, iris, brow)
    for y in range(PW):
        for x in range(PW):
            q = mark.p[x, y]
            if not q[3]:
                continue
            if q == iris:
                out["eyes"].set(x, y, P.WHITE)
            elif q == mix(iris, INK, 0.25):
                out["eyes"].set(x, y, (188, 184, 196, 255))
            elif q == brow:
                out["hair"].p[x, y] = (112, 100, 128, 255)
            elif q in tones[1:]:
                if out["skin"].p[x, y][3]:
                    out["skin"].p[x, y] = q
            else:
                out["line"].p[x, y] = q
    lips = Pix(PW, PW)
    mouth(lips, "neutral", SKINS["tan"])
    for y in range(PW):
        for x in range(PW):
            if lips.p[x, y][3]:
                out["line"].p[x, y] = (74, 34, 44, 255) if y < 27 else (140, 70, 74, 150)
    return out


# --- hats from the stall, on the hero's portrait (44x44, two pixels out on every side) -----------------------------------

class Moved(Clay):
    """Clay whose middle lies two pixels further in, so the same hats fit the bigger card."""
    D = 2

    def ball(self, cx, cy, *a, **kw):
        return super().ball(cx + self.D, cy + self.D, *a, **kw)

    def limb(self, pts, *a, **kw):
        return super().limb([(q[0] + self.D, q[1] + self.D) + tuple(q[2:]) for q in pts], *a, **kw)

    def cloth(self, rows, *a, **kw):
        return super().cloth([(y + self.D, x0 + self.D, x1 + self.D) for (y, x0, x1) in rows], *a, **kw)

    def slab(self, pts, *a, **kw):
        return super().slab([(x + self.D, y + self.D) for (x, y) in pts], *a, **kw)


def _daisies(c):
    for i in range(11):
        x = 9 + i * 2.2
        c.ball(x, 13.4 - (1 - ((x - 20) / 11) ** 2) * 2.6 + (i % 2) * 1.2, 2.4, 1.4, LEAF, z=16, turn=0.7 if i % 2 else -0.7, mid=2.8)
    for (x, y) in ((11, 11.4), (17, 9.6), (23.4, 9.6), (29, 11.4)):
        for k in range(6):
            a = k / 6 * math.tau + x
            c.ball(x + math.cos(a) * 2.1, y + math.sin(a) * 2.1, 1.5, 1.5, WHITE, z=19, mid=3.2)
        c.ball(x, y, 1.4, 1.4, GLOWING, z=23, mid=3)


def _huntcap(c):
    cap_ = hues(rgba("7a5236"))
    cap(c, 22, 10, 10.4, 7.2, cap_, 13, lambda x, y: y < 14, rz=6, mid=2.6, look=rough(0.5, 2.4, 3))
    c.limb([(6.4, 12.4, 1.4), (13, 13.4, 2.0), (20, 13.6, 2.2), (27, 13.0, 2.0), (33, 10.8, 1.2)], cap_, z=18, mid=2.8)
    c.cloth([(9.4, 10.6, 29.4), (11.8, 10.4, 29.6)], LEAF, z=20, mid=2.4)
    c.limb([(26.6, 11, 0.9), (29.6, 5.6, 2.1), (32.6, 0.4, 2.1), (35, -2.6, 0.7)], WHITE, z=21, look=lock(-0.9, 1.0, 5), mid=2.9)


def _wizard(c):
    r = VIOLET
    c.cloth([(3, 14, 26.6), (7, 12.4, 28), (12, 10.8, 29.2)], r, z=13, mid=2.7, look=rough(0.4, 3, 4))
    c.limb([(20.4, 3.4, 6.0), (22.4, 0.4, 4.4), (26.4, -1.4, 2.8), (30.6, 0.4, 1.0)], r, z=13.4, mid=2.7, look=rough(0.4, 3, 4))
    c.cloth([(8.4, 11, 29), (11.4, 10.6, 29.4)], BRASS, z=23, mid=2.8)
    c.ball(20, 12.8, 17, 2.9, r, z=24, rz=3, mid=2.7)


def _lampcap(c):
    r = hues(P.TEAL[3])
    c.ball(20, 10.2, 12.4, 4.8, r, z=13, rz=6, mid=2.8, look=rough(0.4, 3, 4))
    c.limb([(9.6, 13.0, 1.6), (20, 14.4, 1.8), (30.4, 13.0, 1.6)], NAVY, z=18, mid=2.4)
    c.limb([(20, 6.6, 1.5), (20, 4.6, 1.8)], BRASS, z=19)
    c.ball(20, 1.8, 3.4, 3.4, GLOWING, z=20, mid=3.4)


def _pumpkin(c):
    from isles import PUMPKIN
    r = list(PUMPKIN) + [mix(PUMPKIN[-1], P.WHITE, 0.45)]
    for (x, rx, z) in ((10.6, 5.6, 14), (29.4, 5.6, 14), (15, 6.0, 16), (25, 6.0, 16), (20, 5.6, 18)):
        c.ball(x, 19, rx, 12.4, r, z=z, rz=5, mid=3.0, gain=2.0)
    c.limb([(20, 7, 2.0), (21, 3.4, 1.6), (24, 1.6, 1.2)], hues(P.MOSS[3]), z=26, look=lock(1.4, 0.8, 2))
    c.ball(26.4, 6, 3.4, 1.8, LEAF, z=25, turn=0.4)


def _snowcap(c):
    r = hues(P.WATER[3])
    flakes = lambda x, y: np.where(((np.floor(x) % 7 == 2) & (np.abs(np.floor(y) - 9.5) < 2)) | ((np.abs(np.floor(x) % 7 - 2) < 2) & (np.floor(y) == 9)), 2.2, 0)
    cap(c, 20, 13, 11.4, 9.8, r, 13, lambda x, y: y < 14, rz=7, mid=2.5, look=both(lock(1.55, 0.5, 3), flakes))
    both_sides(c, [(9.6, 14, 2.6), (9.0, 19, 2.5), (9.4, 23, 1.6)], r, z=16, mid=2.5)
    both_sides(c, [(9.4, 24.6, 1.1), (9.2, 29, 1.0)], WHITE, z=17)
    c.limb([(9.6, 12.8, 2.2), (15, 13.6, 2.4), (20, 13.8, 2.4), (25, 13.6, 2.4), (30.4, 12.8, 2.2)], WHITE, z=20, look=rough(1.0, 1.7, 5), mid=2.9)
    c.ball(20, 1.6, 3.6, 3.4, WHITE, z=21, look=rough(1.0, 1.7, 2), mid=2.9)


def _confetti(c):
    c.cloth([(0.6, 20, 22), (12, 12.6, 29.4)], PINK, z=17, mid=2.7)
    c.limb([(12.6, 12.4, 1.4), (21, 13.6, 1.5), (29.4, 12.4, 1.4)], WHITE, z=20, look=rough(0.9, 1.4, 2))
    c.ball(21, 0.4, 2.2, 2.2, GLOWING, z=22, mid=3.2)


def _zooears(c):
    bear = hues(rgba("8a5836"))
    both_sides(c, [(11.4, 6.0, 4.6), (11.4, 6.2, 4.4)], bear, z=14, mid=2.7, look=fur(1.2, 0.7, 3, 4, 1.6))
    both_sides(c, [(11.6, 6.8, 2.4), (11.6, 7, 2.2)], PINK, z=20, mid=2.6)
    c.limb([(9.2, 14, 1.5), (12, 10.6, 1.7), (20, 8.8, 1.8), (28, 10.6, 1.7), (30.8, 14, 1.5)], RED, z=16, mid=2.8)


STALL = {
    "crown": lambda c: _crown(c, {}, None), "strawhat": lambda c: _strawhat(c, {}, None), "daisies": _daisies, "feather": _huntcap,
    "propeller": lambda c: _propeller(c, {}, None), "captain": lambda c: _captain(c, {}, None), "tricorn": lambda c: _tricorn(c, {}, None),
    "candlehelm": lambda c: _candlehelm(c, {}, None), "bowler": lambda c: _bowler(c, {}, None), "jester": lambda c: _jester(c, {}, None),
    "wizard": _wizard, "lamplighter": _lampcap, "pumpkin": _pumpkin, "snowcap": _snowcap, "partyhat": _confetti, "zooears": _zooears,
}


def stall_hat(hid):
    """A hat from the stall at portrait size."""
    c = Moved(44, 44, steps=3)
    STALL[hid](c)
    p = c.done(line=0.5)
    if hid == "propeller":
        panels(p, 2)
    if hid == "candlehelm":
        wick(p, 2)
    if hid == "wizard":
        for (x, y) in ((17, 9), (24, 7), (20, 5), (14, 12), (27, 11)):
            p.set(x + 2, y, P.LANTERN[4])
            if (x + y) % 2 == 0:
                for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    q = p.get(x + 2 + dx, y + dy)
                    if q[3] and q[:3] != INK[:3]:
                        p.set(x + 2 + dx, y + dy, mix(q, P.LANTERN[3], 0.6))
        p.rect(20, 11, 4, 3, P.GOLD[1])
        p.rect(21, 12, 2, 1, VIOLET[1])
    if hid == "partyhat":
        for i in range(16):
            x, y = 16 + int(hash2(i, 1, 3) * 14), 5 + int(hash2(i, 2, 3) * 8)
            q = p.get(x, y)
            if q[3] and q[:3] != INK[:3]:
                p.set(x, y, (P.TEAL[4], P.LANTERN[4], P.VIOLET[3], P.WHITE)[i % 4])
    if hid == "pumpkin":
        for (x, y0, y1) in ((14, 17, 19), (15, 16, 19), (16, 15, 19), (17, 17, 19)):
            for y in range(y0, y1 + 1):
                for xx in (x, 43 - x):
                    p.set(xx, y, P.LANTERN[5] if y > 17 else P.LANTERN[4])
        for x in range(13, 31):
            for y in range(23, 29):
                t = (x - 21.5) / 8.6
                if 23.4 + abs(t) * -1.4 <= y <= 27.6 - t * t * 4 and not ((x in (16, 17, 26, 27)) and y < 24) and not (x in (21, 22) and y > 26):
                    p.set(x, y, P.LANTERN[5] if y < 26 else P.LANTERN[4])
        p.rect(21, 20, 2, 2, P.LANTERN[4])
    return p


def portrait(nid, mood):
    import isles
    import nightfolk
    import people
    import sagafolk
    if nid in SPECIAL:
        return SPECIAL[nid](mood)
    by_hand_ = sagafolk.portrait(nid, mood)
    if by_hand_ is not None:
        return by_hand_
    if nid in nightfolk.BEASTS:
        return beast(nid, nightfolk.BEASTS[nid], mood)
    look = people.NPC.get(nid) or isles.LOOKS.get(nid) or nightfolk.HUMANS.get(nid) or sagafolk.HUMANS.get(nid)
    if look is None:
        raise KeyError("no portrait for npc " + nid)
    if nid == "nocturne":
        return nocturne(look, mood)
    return human(nid, look, mood)
