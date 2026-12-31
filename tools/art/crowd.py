"""People who are only passing: shoppers in masks, bakers' boys, dwarves with something heavy, moles with sacks.
Nobody ever talks to them, but a street without them isn't one. Passers.java says who walks where.

They come out of the same recipes as everybody with a name, plus a mask or something to carry.
"""
from px import rgba
import beasts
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


def frames(name):
    if name in HUMANS:
        return people.human_frames(name, HUMANS[name])
    return beasts.frames(name, BEASTS[name])


def names():
    return list(HUMANS) + list(BEASTS)


def build(sprites):
    for name in names():
        for key, p in frames(name).items():
            sprites["npc.crowd_%s.%s" % (name, key)] = (p.img, p.w // 2, p.h - 2)
