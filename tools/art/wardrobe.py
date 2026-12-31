"""What everybody has on, out in the world. The portraits in faces.py go by `extra` and `hairstyle` of a look;
the little figures (figure.py) go by the words in here. Colours that are not named come from the look itself.

wear    tunic scarf vest overalls armour jacket furs motley coat robe dress cloak
cut     short neat long tied spiky bald curly crest hood, with locks (long braids tail) and a knot (top back)
second  the other cloth: shirt, scarf, sash, border         boots  leather if nothing else is said
"""

from px import rgba


def on(wear, cut="short", second="e8dcc0", boots="5d3527", **more):
    return dict(more, wear=wear, cut=cut, second=rgba(second), boots=rgba(boots))


LONG = dict(cut="long", locks=("long",))
PLAITS = dict(cut="tied", locks=("braids",))
CHILD = dict(drop=3)
DWARF = dict(drop=3, wide=True)

WEAR = {
    # Lanternvale and the way there
    "odile": on("dress", "tied", "f0ecf8", knot="top", more=("apron",), eyes="old"),
    "young_odile": on("scarf", "tied", "d8503c", knot="top"),
    "tamsin": on("tunic", "spiky", more=("freckles", "satchel")),
    "bramble": on("coat", "neat", "efe4cc", "2a2028", hat="tophat", beard="lip", more=("chain",), eyes="brow"),
    "brin": on("armour", "short", boots="33304a", hat="helmet", beard="lip", eyes="brow"),
    "pell": on("vest", "neat", "f2ecdc", more=("apron",)),
    "garran": on("tunic", "bald", boots="2a2026", sleeve="bare", beard="full", more=("apron_leather",), eyes="brow"),
    "quill": on("robe", second="e8c050", more=("glasses",), **LONG),
    "rook": on("jacket", "bald", "d8c49a", beard="full", held="cane", eyes="old"),
    "sexton": on("cloak", "hood", "6a627e", "1c1826"),
    "ashlo": on("cloak", "hood", "b8b2c4", "2f2a3a"),
    "townsfolk_a": on("vest", "short", "efe4cc", hat="cap", beard="stubble", eyes="old"),
    "townsfolk_b": on("tunic", "short", "f0ecf8", hat="chef", more=("apron",)),
    "townsfolk_c": on("armour", "short", boots="33304a", hat="helmet"),
    "tuck": on("overalls", "short", "f0e6cc", hat="strawhat", beard="stubble"),
    "fenn": on("jacket", "short", "f0e6cc", hat="cap", more=("freckles",), **CHILD),
    "sable": on("cloak", "hood", "c8a050", "3a2a1c"),
    "elm": on("robe", second="b8c860", hat="leafcrown", beard="long", eyes="old", **LONG),
    "ysolde": on("cloak", "hood", "9ab4d8", "1c2440", held="bow"),
    "orrin": on("coat", "short", "f2e4c4", hat="crown", beard="long", eyes="brow", **DWARF),
    "delva": on("overalls", second="efe4cc", hat="hardhat", **PLAITS, **DWARF),
    "sel": on("robe", "tied", "f0c050", knot="top", more=("glasses",)),
    "brakka": on("furs", "spiky", "d8c8a8", hat="horns", more=("warpaint",)),
    "quenna": on("robe", second="b48ae0", more=("stars", "blindfold"), **LONG),
    "tinsel": on("scarf", "short", "3f6ab0", hat="winterhat", beard="full", eyes="old"),
    "vigil": on("robe", second="fff0c8", beard="long", held="lantern_staff", eyes="old", **LONG),
    "ama": on("dress", second="ffffff", **LONG),
    "gizzle": on("vest", "bald", "e8dcc0", more=("ears", "glasses"), **CHILD),
    "coil": on("cloak", "hood", "6a627e", "1c1826", held="lantern_staff", more=("shrouded",), blush=False),
    "nix": on("dress", "tied", "e8dcf4", "1c1826", knot="top", more=("beads",)),
    # the Night Road
    "gloam": on("coat", "short", "c8a850", "1c1826", hat="tophat", beard="long", held="lantern_staff", eyes="old"),
    "hollis": on("scarf", "bald", "b8434a", beard="full", eyes="old"),
    "nan": on("dress", "tied", "f0e8f4", knot="back", hat="nightcap", more=("glasses",)),
    "twelve": on("coat", "neat", "efe4cc", "1c1020", hat="tophat", more=("clockface",)),
    "veiled": on("robe", "hood", "6a5e94", more=("shrouded",), blush=False),
    "moon": on("robe", second="eef2ff", more=("stars",), **LONG),
    "dauntless": on("armour", "short", "f4ecd4", "8c8068", hat="helmet", held="pencil", eyes="brow"),
    "wenna": on("dress", second="fbf6e6", boots="8c8068", held="pencil", **PLAITS, **CHILD),
    "shadow": on("scarf", "short", "2a2440", "1a1628"),
    "nocturne": on("robe", second="6a68b0", more=("stars",), **LONG),
    "fizzle": on("vest", "bald", "efe4cc", hat="fez", more=("ears",), **CHILD),
    # the isles
    "crier": on("coat", "tied", "f4f0e0", "1c1826", locks=("tail",), hat="tricorn", held="handbell", more=("chain",), eyes="old"),
    "vask": on("cloak", "hood", "a8703c", "2a2028", held="bow", beard="stubble", more=("warpaint",), eyes="brow"),
    "hobb": on("overalls", "bald", "a84438", hat="hardhat", beard="long", held="pickaxe", eyes="brow", **DWARF),
    "briar": on("tunic", more=("freckles", "satchel", "feather"), **LONG),
    "ledger": on("coat", "tied", "efe4cc", "1c1826", knot="top", more=("chain", "monocle")),
    "gus": on("overalls", "short", "c8504a", hat="strawhat", beard="full", held="pitchfork"),
    "twirl": on("scarf", "spiky", "7c4fab", "d8567c", hat="partyhat", more=("freckles",)),
    "kelp": on("jacket", "short", "f0eef8", "22243f", hat="captain", beard="full", held="rod", eyes="old"),
    "dunn": on("scarf", "short", "c23a44", hat="candlehelm", beard="lip", eyes="brow"),
    "bumble": on("tunic", "spiky", boots="f0c050", hat="propeller", more=("freckles", "patches")),
    "jem": on("motley", "short", "c23a44", "f0c050", hat="jester", **CHILD),
    "sting": on("coat", "neat", "e4e2ee", "120c1f", hat="bowler", beard="lip", held="cane", eyes="brow"),
    "aurel": on("robe", second="f0c850", hat="circlet", **LONG),
    "toque": on("dress", "tied", "f0e0ec", knot="back", hat="hatstack", more=("tape", "glasses")),
    "newcomer": on("cloak", "hood", "c8504a", pack=True),
    # the Goose Post, Wickby
    "linnet": on("scarf", "tied", "d8503c", knot="top", more=("freckles", "satchel")),
    "hester": on("dress", "tied", "f4f0e4", knot="top", more=("apron",)),
    "barnaby": on("vest", "spiky", "f2ecdc", more=("freckles",), **CHILD),
    "ambrose": on("vest", "short", "a8b8d8", hat="strawhat", beard="full", eyes="old"),
    "hettie": on("dress", second="f4f0e4", more=("apron",), **PLAITS),
    "lottie": on("dress", second="f4f0e4", more=("apron",), **PLAITS),
    "thimble": on("dress", "tied", "e8d8a0", knot="top", held="handbell", more=("glasses",)),
    "dunstan": on("jacket", "short", "e0d0a8", hat="cap", beard="stubble", eyes="brow"),
    "dobbin": on("armour", "short", boots="33304a", hat="helmet"),
    # the Still Court
    "halden": on("armour", "short", boots="33262a", hat="helmet", beard="stubble", eyes="brow"),
    "pottle": on("vest", "neat", "f0ecf8", "22202a", hat="bowler", beard="lip"),
    "posy": on("dress", second="fbe4ec", more=("freckles",), **PLAITS, **CHILD),
    "ruth": on("scarf", second="d8503c", **LONG),
    "corin": on("vest", "short", "efe4cc", beard="stubble"),
    "ines": on("tunic", second="c23a44", hat="beret", more=("paint",), **LONG),
    "tamber": on("robe", "bald", "d8a8d0", beard="long", more=("chain", "glasses")),
    # the six from the Ossuary
    "reed": on("coat", "short", "e4e2ee", hat="captain", beard="stubble", eyes="brow"),
    "maud": on("armour", "tied", boots="33304a", hat="helmet", locks=("tail",)),
    "dorrin": on("overalls", "short", "d8c49a", hat="candlehelm", beard="long", eyes="brow", **DWARF),
    "skarn": on("furs", "spiky", "d8c8a8", hat="horns", beard="full", more=("warpaint",), eyes="brow"),
    "hattie": on("dress", second="f4f0e4", hat="strawhat", **PLAITS),
    "wilf": on("jacket", "short", "efe4cc", hat="cap", beard="stubble", eyes="old"),
    # the Midnight Market
    "mask_moon": on("robe", second="c8d0f4", more=("stars", "mask_moon"), **LONG),
    "mask_fox": on("cloak", "hood", "f0b060", "2a1420", more=("mask_fox",)),
    "mask_cat": on("scarf", "tied", "f090b0", "1c1826", knot="top", more=("mask_cat",)),
    "mask_plain": on("coat", "short", "e4e2ee", "1c1826", hat="tophat", more=("mask_plain",)),
    "mask_star": on("jacket", "spiky", "ffe8b0", more=("mask_star",), **CHILD),
    "mask_owl": on("coat", "short", "efe4cc", held="cane", more=("mask_owl",)),
    # whoever is out for the evening
    "town_lady": on("dress", "tied", "f4f0e4", knot="back", held="basket", more=("apron",)),
    "town_man": on("vest", "short", "efe4cc", hat="cap", beard="stubble"),
    "town_kid": on("scarf", "spiky", "d8464a", more=("freckles",), **CHILD),
    "town_old": on("coat", "short", "d8c49a", held="cane", beard="full", eyes="old"),
    "town_blue": on("dress", second="f0c050", held="basket", **LONG),
    "farm_man": on("overalls", "short", "e0d4b0", hat="strawhat", held="sheaf"),
    "farm_girl": on("dress", second="f4f0e4", hat="strawhat_blue", held="basket", **PLAITS),
    "dwarf_a": on("overalls", "short", "b05a3a", hat="hardhat", beard="long", held="ore", eyes="brow", **DWARF),
    "dwarf_b": on("armour", "short", hat="helmet_brass", beard="full", eyes="old", **DWARF),
    "dwarf_c": on("tunic", hat="hardhat", held="ore", **PLAITS, **DWARF),
    "clan_a": on("furs", "spiky", "d8c8a8", hat="horns", eyes="brow"),
    "clan_b": on("furs", second="b89a78", more=("warpaint",), **LONG),
    "archivist": on("robe", "tied", "f0c050", knot="back", held="book", more=("glasses",)),
    "marsh_a": on("overalls", "short", "d8c49a", hat="strawhat", held="rod"),
    "marsh_b": on("cloak", "hood", "c8b06a", "2f3a2a", held="basket"),
    "snow_a": on("scarf", "short", "f0eef8", "33304a", hat="winterhat"),
    "snow_b": on("scarf", "neat", "f0d060", "33304a", hat="winterhat_green", **CHILD),
}
