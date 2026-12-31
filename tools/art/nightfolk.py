"""The people of the Night Road: badgers and mice and owls and moths, a few humans, the sun itself.

Animal folk stand on the same shoulders as the humans (beasts.py), so a badger cook and a mouse knight
belong in the same world. The sun and whoever else has no shoulders are in oddfolk.py. Here is who they are.
"""
from px import rgba, mix
import beasts
import figure as F
import oddfolk
import palette as P
import people

INK = P.INK


def ramp(*hexes):
    return [rgba(h) for h in hexes]


people.SKIN.setdefault("paper", rgba("f2e8cc"))
people.SKIN.setdefault("moon", rgba("e2e8f4"))
people.SKIN.setdefault("dusk", rgba("c8a6c4"))

# --- humans, more or less ---------------------------------------------------------------

HUMANS = {
    "gloam": dict(skin="tan", hair=rgba("cfcdd6"), clothes=rgba("3a2c6e"), legs=rgba("1e1a30"),
                  extra=["beard_long", "lantern_staff", "tophat"], hairstyle="short", age=1),
    "hollis": dict(skin="fair", hair=rgba("e8e6ee"), clothes=rgba("5b6a31"), legs=rgba("3a2a24"),
                   extra=["beard", "scarf"], hairstyle="bald", age=1),
    "nan": dict(skin="fair", hair=rgba("e8e6ee"), clothes=rgba("7c5a8e"), legs=rgba("3a2a4a"),
                extra=["glasses", "nightcap"], hairstyle="bun", age=1),
    "twelve": dict(skin="pale", hair=rgba("1b1426"), clothes=rgba("6a2240"), legs=rgba("2c0e1a"),
                   extra=["clockface", "tophat"], hairstyle="short"),
    "veiled": dict(skin="pale", hair=rgba("2a2440"), clothes=rgba("2e2648"), legs=rgba("1a1628"),
                   extra=["veil"], hairstyle="long"),
    "moon": dict(skin="moon", hair=rgba("f0f2fa"), clothes=rgba("9aa8cc"), legs=rgba("6a78a0"),
                 extra=["stars"], hairstyle="long"),
    "dauntless": dict(skin="paper", hair=rgba("8c8478"), clothes=rgba("e2d8bc"), legs=rgba("bcb092"),
                      extra=["helmet", "pencil"], hairstyle="short", paper=True),
    "wenna": dict(skin="paper", hair=rgba("6e665a"), clothes=rgba("e8dcc0"), legs=rgba("c8bca0"),
                  extra=["braids", "pencil"], hairstyle="long", paper=True, small=True),
    "nocturne": dict(skin="dusk", hair=rgba("1e1a34"), clothes=rgba("2a2848"), legs=rgba("1a1830"),
                     extra=["stars"], hairstyle="long"),
    # Gizzle's cousin: same ears, louder waistcoat, and a fez he will not take off
    "fizzle": dict(skin="green", hair=rgba("2a1a16"), clothes=rgba("2f8a7a"), legs=rgba("3a2422"),
                   extra=["fez", "ears"], hairstyle="bald", small=True),
}


def human_frames(nid):
    return people.human_frames(nid, HUMANS[nid])


# --- animal folk ---------------------------------------------------------------------------

BEASTS = {
    "ladle": dict(kind="badger", fur=ramp("2e2a30", "5a565e", "8a868e", "c8c4cc"), clothes=rgba("eae4d6"),
                  extra=["apron_full", "ladle"], big=True),
    "crumb": dict(kind="mouse", fur=ramp("6a5040", "8e6e56", "b49274", "d8bc9c"), clothes=rgba("8a96b0"),
                  extra=["thimble", "toothpick"], small=True),
    "grumbleton": dict(kind="toad", fur=ramp("2e3a1e", "4a5c2c", "6e8440", "94aa5a"), clothes=rgba("6a3a4a"),
                       extra=["waistcoat"]),
    "hoot": dict(kind="owl", fur=ramp("4a3424", "6e5038", "967252", "c4a07a"), clothes=rgba("1e1a24"),
                 extra=["bowtie", "napkin"], small=True),
    "nell": dict(kind="otter", fur=ramp("3a2a1e", "5c4230", "805c42", "a87e5c"), clothes=rgba("e0b83a"),
                 extra=["oar"]),
    "talon": dict(kind="owl", fur=ramp("3a3a40", "5c5c64", "86868e", "b4b4bc"), clothes=None,
                  extra=["mask_face"], big=True),
    "burrow": dict(kind="fox", fur=ramp("7a3418", "a84e22", "d0733a", "eaa060"), clothes=None, extra=[], small=True),
    "rue": dict(kind="hare", fur=ramp("6a5a48", "8e7c66", "b4a288", "d8c8b0"), clothes=rgba("4a5c30"),
                extra=["bow_long", "quiver"]),
    "vesper": dict(kind="moth", fur=ramp("4a4a52", "6e6e78", "9a9aa4", "c8c8d0"), clothes=rgba("2a2a34"),
                   extra=["tophat", "paddle"], big=True),
    "sly": dict(kind="cat", fur=ramp("141018", "201a26", "302838", "463c52"), clothes=None,
                extra=["bandana"]),
    "madame_moth": dict(kind="moth", fur=ramp("6a5a6e", "8e7c92", "b4a2b8", "dccce0"), clothes=rgba("8a8494"),
                        extra=["shawl", "cards"], big=True),
    "tock": dict(kind="mouse", fur=ramp("5a5a62", "7e7e88", "a4a4ae", "cacad2"), clothes=rgba("2f5a9a"),
                 extra=["watch"], small=True),
    "grist": dict(kind="mole", fur=ramp("1e1a1e", "322a30", "4a4048", "645862"), clothes=rgba("3a5a8a"),
                  extra=["hardhat", "glasses"]),
    "kettlebell": dict(kind="bear", fur=ramp("3a2416", "5c3a22", "805230", "a87046"), clothes=rgba("f4efe4"),
                       extra=["chef", "apron_full"], big=True),
    "weft": dict(kind="spider", fur=ramp("2a2238", "3e3456", "564a76", "746898"), clothes=None,
                 extra=["thread"]),
    "pim": dict(kind="mole", fur=ramp("2a2228", "3e343c", "564a54", "706470"), clothes=rgba("c8763a"),
                extra=["hardhat"], small=True),
    "fret": dict(kind="hedgehog", fur=ramp("3a2a20", "5a4230", "7e6044", "a8845e"), clothes=rgba("8a6ab0"),
                 extra=["gown"]),
    "hoar": dict(kind="spider", fur=ramp("6a8aa8", "8eaac4", "b8d0e4", "e4f0fa"), clothes=rgba("dfe8f4"),
                 extra=["shawl", "glasses", "brushes"]),
    "lark": dict(kind="bird", fur=ramp("5a4630", "806448", "a88864", "d0b48e"), clothes=rgba("1e1a24"),
                 extra=["tailcoat", "baton", "crest"]),
    "pipit": dict(kind="bird", fur=ramp("6a5a3a", "8e7c52", "b4a26e", "d8c890"), clothes=None, extra=[], small=True),
    "cawdor": dict(kind="crow", fur=ramp("0e0c14", "1a1824", "2a2838", "403e52"), clothes=rgba("4a1e2a"),
                   extra=["bowtie"]),
}


def beast_frames(nid):
    if nid in oddfolk.ALL:
        return F.trimmed(oddfolk.frames(nid))
    return beasts.frames(nid, BEASTS[nid])


# --- specials: a shadow, and somebody with wings ------------------------------------------------------------


def shadow_frames():
    """Only a stand-in: the game draws the hero's own shape, darkened, in its place."""
    look = dict(skin="dusk", hair=rgba("1e1a30"), clothes=rgba("2a2440"), legs=rgba("1a1628"))
    frames = people.human_frames("shadow", look)
    for p in frames.values():
        px = p.p
        for y in range(p.h):
            for x in range(p.w):
                c = px[x, y]
                if c[3]:
                    px[x, y] = mix(c, rgba("140e20"), 0.7)
    return frames


def nocturne_frames():
    """Under the evening dress: the wings of a night moth, with a star in the eye of each."""
    dusk = F.hues("12345", ramp("8a88b4", "66648e", "4e4c72", "383658", "16142a"))
    dusk.update(F.hues("abcd", ramp("fff2c0", "ffd98a", "2a2848", "16142a")))
    return people.human_frames("nocturne", HUMANS["nocturne"], parts=beasts.wings(dusk))


def specials(nid):
    """Frames for a special, or None if it isn't one of ours."""
    if nid in oddfolk.ALL:
        return beast_frames(nid)
    if nid == "shadow":
        return shadow_frames()
    if nid == "nocturne":
        return nocturne_frames()
    if nid in BEASTS:
        return beast_frames(nid)
    if nid in HUMANS:
        return human_frames(nid)
    return None


def sun_stages(sprites):
    """The sun as it walks with you, a size bigger every time it gets some of its warmth back."""
    for stage in range(1, 5):
        for d in "dulr":
            for f in (0, 1):
                p = oddfolk.sun_frame(stage, d, f)
                sprites["npc.sun%d.%s%d" % (stage, d, f)] = (p.img, p.w // 2, p.h - 2)
    for d in "dulr":
        for f in (0, 1):
            p = oddfolk.sleeping_sun(f)
            sprites["npc.sun_still.%s%d" % (d, f)] = (p.img, p.w // 2, p.h - 2)
