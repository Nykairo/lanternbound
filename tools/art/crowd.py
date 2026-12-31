"""People who are only passing: shoppers in masks, bakers' boys, dwarves with something heavy, moles with sacks.
Nobody ever talks to them, but a street without them isn't one. Passers.java says who walks where.

They come out of the same recipes as everybody with a name, plus a mask or something to carry.
"""
import math

from px import rgba, mix
import nightfolk
import palette as P
import people

INK = P.INK


def ramp(*hexes):
    return [rgba(h) for h in hexes]


def human(skin, hair, clothes, legs, extra=(), style="short", mask=None, load=None, **more):
    return dict(skin=skin, hair=rgba(hair), clothes=rgba(clothes), legs=rgba(legs), extra=list(extra), hairstyle=style, mask=mask, load=load, **more)


HUMANS = {
    # the Midnight Market: everybody in a mask, and most of them not fooling anybody
    "mask_moon": human("pale", "2a2440", "3a3f86", "1e1a30", ("stars",), "long", mask="moon"),
    "mask_fox": human("tan", "7c4a31", "7a2f3c", "2c0e1a", ("hood",), "hood", mask="fox"),
    "mask_cat": human("fair", "1b1426", "2f7a72", "14323a", ("scarf",), "bun", mask="cat"),
    "mask_plain": human("pale", "3a3444", "4a3560", "1e1830", ("tophat",), "short", mask="plain"),
    "mask_star": human("fair", "f2cb52", "c8586e", "5a2436", (), "spiky", mask="star", small=True),
    "mask_owl": human("brown", "2a1a16", "8a6a2c", "3a2a18", ("cane",), "short", mask="owl"),
    # Lanternvale, once it is evening and there is a reason to go out in it
    "town_lady": human("fair", "8a4f2d", "b8434a", "5a2430", ("apron",), "bun", load="basket"),
    "town_man": human("tan", "4a3424", "4a7a52", "2a3a30", ("cap", "beard_short"), "short"),
    "town_kid": human("fair", "c7683a", "e0b040", "4a3a5a", ("freckles",), "spiky", small=True),
    "town_old": human("pale", "dcdae4", "5c5a7a", "33304a", ("cane", "beard"), "short", age=1),
    "town_blue": human("brown", "1b1426", "3f78b0", "22304a", ("scarf",), "long", load="basket"),
    # Haybarrow, in summer at last
    "farm_man": human("tan", "a2683e", "7a5a34", "3a5a8a", ("strawhat",), "short", load="sheaf"),
    "farm_girl": human("fair", "e0a848", "c8606a", "6a4a34", ("strawhat", "braids"), "long", load="basket"),
    # Anvilheart, with the forge going
    "dwarf_a": human("tan", "7a3a1c", "5a5870", "2c2a3a", ("hardhat", "beard_long"), "short", load="ore", dwarf=True),
    "dwarf_b": human("fair", "cfcdd6", "8a5a2c", "3a2422", ("helmet", "beard"), "short", dwarf=True),
    "dwarf_c": human("brown", "2a1a16", "4a7a6a", "223a34", ("hardhat", "braids"), "long", load="ore", dwarf=True),
    # Cinder Reach: the two halves of it, talking
    "clan_a": human("tan", "1b1426", "8a4a2c", "3a2422", ("horns", "fur"), "spiky"),
    "clan_b": human("brown", "5a2418", "9a3a24", "3a1a1c", ("fur", "warpaint"), "long"),
    "archivist": human("pale", "8a869c", "7c2a24", "3a0f14", ("glasses",), "bun", load="book"),
    # Mirefen, wide awake
    "marsh_a": human("fair", "6a7a4a", "4a6a5a", "2a3a34", ("strawhat",), "short", load="rod"),
    "marsh_b": human("tan", "3a2a24", "6a5a7a", "33304a", ("hood",), "hood", load="basket"),
    # and Frostbell, now that the bell rings
    "snow_a": human("pale", "c78f55", "b8434a", "2a3a5a", ("winterhat", "scarf"), "short"),
    "snow_b": human("fair", "8a4f2d", "3f8a5a", "2a3a5a", ("winterhat", "scarf"), "long", small=True),
}

BEASTS = {
    "mask_moth": dict(kind="moth", fur=ramp("6a4a62", "926a86", "bc92aa", "e4bccc"), clothes=rgba("5a2a5a"), extra=["tophat"]),
    "mask_badger": dict(kind="badger", fur=ramp("2e2a30", "5a565e", "8a868e", "c8c4cc"), clothes=rgba("7a3040"), extra=["bowtie"]),
    "mask_toad": dict(kind="toad", fur=ramp("2e3a2e", "4a5c48", "6e8464", "94aa84"), clothes=rgba("38508a"), extra=["waistcoat"]),
    "mole_a": dict(kind="mole", fur=ramp("1e1a1e", "322a30", "4a4048", "645862"), clothes=rgba("5a7a3a"), extra=["hardhat"], load="sack"),
    "mole_b": dict(kind="mole", fur=ramp("2a2228", "3e343c", "564a54", "706470"), clothes=rgba("9a4a3a"), extra=["hardhat"], load="sack"),
    "mole_c": dict(kind="mole", fur=ramp("241c22", "382e36", "504650", "6a5e6a"), clothes=rgba("c8a03a"), extra=["hardhat"], small=True, load="loaf"),
}


def wear_mask(p, kind, d):
    """Over the face: a pale oval with holes in it, and whatever it is supposed to be."""
    if d == "u":
        # the ribbon it is tied with
        for x in range(4, 12):
            p.set(x, 7, P.RED[3] if x % 3 else P.RED[2])
        p.set(7, 8, P.RED[3])
        p.set(8, 9, P.RED[3])
        return
    shift = {"d": 0, "l": -1, "r": 1}[d]
    base, dark, dot = {"moon": (rgba("f4f0d8"), rgba("c8c0a0"), P.CRYSTAL[1]), "fox": (rgba("e0823c"), rgba("a84e22"), P.WHITE),
                       "cat": (rgba("3a3450"), rgba("241e36"), P.PINK[3]), "plain": (P.WHITE, rgba("c4c2d2"), P.RED[3]),
                       "star": (P.GOLD[3], P.GOLD[1], P.WHITE), "owl": (rgba("a88a68"), rgba("6e5038"), P.GOLD[3])}[kind]
    for y in range(5, 12):
        for x in range(3, 13):
            e = (x - 7.5) ** 2 / 14.0 + (y - 8) ** 2 / 11.0
            if e <= 1:
                p.set(x + shift, y, base if x < 9 or y < 7 else mix(base, dark, 0.4))
    for x in (5, 9):
        p.set(x + shift, 8, INK)
        p.set(x + 1 + shift, 8, INK)
    if kind == "moon":
        for (x, y) in ((4, 6), (4, 7), (5, 5), (4, 9), (5, 10)):
            p.set(x + shift, y, dot)
        p.set(8 + shift, 10, dark)
    elif kind == "fox":
        for (x, y) in ((6, 10), (7, 10), (8, 10), (9, 10), (7, 11), (8, 11), (5, 10), (10, 10)):
            p.set(x + shift, y, dot)
        p.set(7 + shift, 10, INK)
        for (x, y) in ((4, 4), (4, 3), (5, 4), (11, 4), (11, 3), (10, 4)):
            p.set(x + shift, y, base)
    elif kind == "cat":
        for (x, y) in ((4, 4), (4, 3), (5, 4), (11, 4), (11, 3), (10, 4)):
            p.set(x + shift, y, base)
        for x in (5, 9):
            p.set(x + shift, 8, P.LEAF[5])
        p.set(7 + shift, 10, dot)
        p.set(8 + shift, 10, dot)
    elif kind == "plain":
        p.set(7 + shift, 10, dot)
        p.set(8 + shift, 10, dot)
        p.set(5 + shift, 10, P.CRYSTAL[3])
    elif kind == "star":
        for (x, y) in ((7, 4), (8, 4), (7, 3), (3, 8), (12, 8), (5, 11), (10, 11)):
            p.set(x + shift, y, base)
        p.set(5 + shift, 6, dot)
    else:
        for (x, y) in ((4, 4), (11, 4), (4, 3), (11, 3)):
            p.set(x + shift, y, dark)
        for x in (5, 6, 9, 10):
            p.set(x + shift, 7, dot)
            p.set(x + shift, 9, dot)
        p.set(7 + shift, 9, P.EMBER[4])
        p.set(8 + shift, 10, P.EMBER[4])


def carry(p, what, d, step):
    """Something in the arms or over the shoulder; it dips a little with every other step."""
    w = p.w
    cx = w // 2
    dip = 1 if step in (2, 4) else 0
    side = {"d": 1, "u": -1, "l": 1, "r": -1}[d]
    if what == "sack":
        bx = cx + side * (5 if d in "lr" else 4)
        for y in range(9):
            half = (1.2, 1.6, 3.0, 3.8, 4.2, 4.2, 4.0, 3.4, 2.4)[y]
            for x in range(int(-half), int(half) + 1):
                k = 3 - (x > 1) - (y > 6)
                if 0 <= bx + x < w:
                    p.set(bx + x, 3 + y + dip, (P.BONE + [P.WHITE])[max(1, min(4, k))])
        p.set(bx, 4 + dip, P.RED[3])
        p.set(bx + 1, 4 + dip, P.RED[3])
    elif what == "loaf":
        for x in range(-5, 6):
            for y in range(3):
                p.set(cx + x, 13 + y + dip, P.EARTH[4 if y == 0 else 3 if y == 1 else 2] if abs(x) < 5 or y == 1 else P.EARTH[2])
        for x in (-3, 0, 3):
            p.set(cx + x, 13 + dip, P.EARTH[5])
    elif what == "basket" and d != "u":
        bx = cx + (4 if d == "d" else -4 if d == "l" else 4)
        for y in range(5):
            for x in range(-3, 3 + 1):
                if 0 <= bx + x < w:
                    p.set(bx + x, 15 + y + dip, P.WOOD[4 if (x + y) % 2 else 3] if y else P.WOOD[2])
        for (x, c) in ((-2, P.RED[3]), (-1, P.LEAF[4]), (0, P.GOLD[3]), (1, P.RED[4]), (2, P.LEAF[3])):
            if 0 <= bx + x < w:
                p.set(bx + x, 14 + dip, c)
    elif what == "sheaf":
        bx = cx + side * 4
        for i in range(-2, 3):
            for y in range(12):
                x = bx + i * (1.7 if y < 4 else 0.8 if y < 7 else 1.2)
                if 0 <= x < w:
                    p.set(int(round(x)), 2 + y + dip, P.GOLD[4] if y < 4 and (i + y) % 2 else P.GOLD[3] if (i + y) % 3 else P.GOLD[2])
        p.hline(max(0, bx - 2), min(w - 1, bx + 2), 8 + dip, P.RED[3])
    elif what == "ore":
        bx = cx + side * (4 if d in "lr" else 0)
        y0 = 6 if d == "u" or d in "lr" else 13
        for (x, y, c) in ((-3, 1, P.STONE[2]), (-2, 0, P.STONE[3]), (-1, 0, P.CRYSTAL[3]), (0, 0, P.STONE[3]), (1, 0, P.CRYSTAL[4]), (2, 1, P.STONE[2]),
                          (-3, 2, P.WOOD[2]), (-2, 1, P.CRYSTAL[2]), (-1, 1, P.STONE[2]), (0, 1, P.CRYSTAL[3]), (1, 1, P.STONE[2])):
            if 0 <= bx + x < w:
                p.set(bx + x, y0 + y + dip, c)
        for y in range(2, 6):
            for x in range(-3, 4):
                if 0 <= bx + x < w:
                    p.set(bx + x, y0 + y + dip, P.WOOD[3 if y % 2 else 2])
    elif what == "book" and d != "u":
        for x in range(-4, 4):
            for y in range(4):
                p.set(cx + x, 14 + y + dip, P.BONE[4] if y < 3 and x not in (-4, 3) else P.RED[2])
        p.vline(cx, 14 + dip, 16 + dip, P.BONE[1])
    elif what == "rod":
        bx = cx + side * 6
        for y in range(18):
            x = bx + (1 if y < 6 else 0) * side
            if 0 <= x < w:
                p.set(x, 2 + y, P.WOOD[4] if y % 4 else P.WOOD[2])


def rim(p):
    """A dark line round whatever has been added, without a second one round what had one already."""
    todo = []
    for y in range(p.h):
        for x in range(p.w):
            if not p.get(x, y)[3]:
                for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    c = p.get(x + dx, y + dy)
                    if c[3] and c[:3] != INK[:3]:
                        todo.append((x, y))
                        break
    for (x, y) in todo:
        p.set(x, y, INK)


def frames(name):
    if name in HUMANS:
        look = HUMANS[name]

        def more(p, look_, d):
            if look.get("mask"):
                wear_mask(p, look["mask"], d)
        out = people.human_frames(look, more)
    else:
        look = BEASTS[name]
        nightfolk.BEASTS["_crowd"] = look
        out = nightfolk.beast_frames("_crowd")
        del nightfolk.BEASTS["_crowd"]
    if look.get("load"):
        for key, p in out.items():
            carry(p, look["load"], key[0], int(key[1:]) if key[1:].isdigit() else 0)
            rim(p)
    return out


def names():
    return list(HUMANS) + list(BEASTS)


def build(sprites):
    for name in names():
        for key, p in frames(name).items():
            sprites["npc.crowd_%s.%s" % (name, key)] = (p.img, p.w // 2, p.h - 2)
