"""The people of the Night Road: badgers and mice and owls and moths, a few humans, the sun itself.

Animal folk are drawn from one recipe with a few switches (ears, snout, eyes, what they wear), so
a badger cook and a mouse knight stand together like they belong in the same world. Humans use
the same recipe as the people up in the isles, with a few new hats.
"""
import math

from px import Pix, rgba, mix, darker, lighter, hash2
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


def human_extras(p, look, d):
    """New hats and faces, drawn over a finished 16x24 human frame."""
    ex = look.get("extra", [])
    flip = d == "r"

    def put(x, y, c):
        p.set(15 - x if flip else x, y, c)

    if "nightcap" in ex:
        for i, x in enumerate(range(4, 12)):
            put(x, 2, P.VIOLET[4] if i % 2 else P.SILK[4])
        for k in range(4):
            put(11 + k // 2, 1 - k // 3 + k, P.VIOLET[4])
        put(14, 4, P.WHITE)
    if "clockface" in ex and d != "u":
        for y in range(5, 12):
            for x in range(4, 12):
                if (x - 7.5) ** 2 / 16 + (y - 8) ** 2 / 12 <= 1:
                    put(x, y, P.WHITE)
        put(7, 6, INK)
        put(7, 7, INK)
        put(8, 6, INK)
        put(8, 7, INK)
    if "veil" in ex:
        for y in range(3, 16):
            for x in range(3, 13):
                c = p.get(15 - x if flip else x, y)
                if c[3]:
                    put(x, y, mix(c, rgba("1a1628"), 0.65))
        if d != "u":
            put(6, 8, P.LANTERN[5])
            put(9, 8, P.LANTERN[5])
    if "ears" in ex and d != "u":
        green = people.SKIN["green"]
        for (x, y) in ((1, 9), (0, 8), (14, 9), (15, 8)):
            p.set(x, y, green)
    if "fez" in ex:
        red = [rgba("7a1c22"), rgba("b02a2e"), rgba("d8443c")]
        for y in range(0, 4):
            inset = 1 if y == 0 else 0
            for x in range(5 + inset, 11 - inset):
                put(x, y, red[0] if y == 0 else red[2] if x < 7 else red[1])
        put(10, 1, INK)
        put(11, 2, INK)
        put(11, 3, P.GOLD[3])
    if "pencil" in ex and d != "u":
        for y in range(12, 21):
            put(13, y, P.LANTERN[3] if y < 19 else P.STONE[2])
        put(13, 11, P.PINK[3])


def human_portrait_extras(p, look, mood):
    ex = look.get("extra", [])
    cx, cy = 20, 18
    if "nightcap" in ex:
        for y in range(cy - 16, cy - 6):
            for x in range(cx - 11, cx + 12):
                if ((x - cx) / 11) ** 2 + ((y - cy + 6) / 10) ** 2 <= 1:
                    p.set(x, y, P.VIOLET[4] if (x + y) % 6 < 3 else P.SILK[4])
        p.line(cx + 8, cy - 14, cx + 16, cy - 4, P.VIOLET[4])
        p.ellipse(cx + 16, cy - 3, 2.5, 2.5, P.WHITE)
    if "clockface" in ex:
        p.ellipse(cx, cy + 1, 10, 11, P.WHITE)
        p.ellipse(cx, cy + 1, 9, 10, rgba("f4f0e6"))
        for k in range(12):
            a = k / 12 * math.pi * 2
            p.set(int(cx + math.cos(a) * 7.5), int(cy + 1 + math.sin(a) * 8.5), P.STONE[2])
        dark = mood not in ("happy",)
        p.vline(cx, cy - 6, cy + 1, INK)
        p.vline(cx + 1, cy - 5, cy + 1, INK if dark else P.RED[3])
        if mood == "surprised":
            p.ellipse(cx, cy + 5, 1.5, 2, INK)
    if "veil" in ex:
        for y in range(cy - 14, cy + 14):
            for x in range(cx - 13, cx + 14):
                c = p.get(x, y)
                if c[3]:
                    p.set(x, y, mix(c, rgba("1a1628"), 0.7))
        for ex_ in (cx - 5, cx + 4):
            p.rect(ex_, cy, 2, 2, P.LANTERN[5])
    if look.get("paper"):
        for y in range(4, 40, 5):
            for x in range(0, 40):
                c = p.get(x, y)
                if c[3] and c[:3] != INK[:3]:
                    p.set(x, y, darker(c, 0.08))
    if "ears" in ex:
        green = people.SKIN["green"]
        for s in (-1, 1):
            for i in range(6):
                p.set(cx + s * (10 + i), cy - 2 - i, green)
                p.set(cx + s * (10 + i), cy - 1 - i, darker(green, 0.2))
    if "fez" in ex:
        for y in range(cy - 19, cy - 10):
            hw = 6 - (cy - 10 - y) // 4
            for x in range(cx - hw, cx + hw + 1):
                p.set(x, y, rgba("7a1c22") if y == cy - 19 else rgba("d8443c") if x < cx - 2 else rgba("b02a2e"))
        p.line(cx + 2, cy - 19, cx + 8, cy - 13, INK)
        p.ellipse(cx + 8, cy - 12, 1.5, 1.5, P.GOLD[3])
    if "pencil" in ex:
        p.line(cx + 12, 38, cx + 17, 22, P.LANTERN[3])
        p.set(cx + 17, 21, P.STONE[1])


def human_frames(nid):
    look = HUMANS[nid]
    frames = people.human_frames(look)
    for key, p in frames.items():
        human_extras(p, look, key[0])
    return frames


def human_portrait(nid, mood):
    look = HUMANS[nid]
    p = people.portrait_human(look, mood)
    human_portrait_extras(p, look, mood)
    if nid == "nocturne":
        wings(p, 20, 30, 19, 14)
    p.outline(INK)
    return p


def wings(p, cx, cy, rx, ry):
    """Grey and silver wings behind someone, dusted with stars. Only fills empty pixels."""
    wing = ramp("2a2840", "3e3c5a", "565474", "7a7898", "a8a6c4")
    for y in range(int(cy - ry), int(cy + ry)):
        for x in range(int(cx - rx * 2), int(cx + rx * 2)):
            d = ((x - cx) / (rx * 2)) ** 2 + ((y - cy) / ry) ** 2
            if d <= 1 and not p.get(x, y)[3]:
                k = int((1 - d) * 4)
                p.set(x, y, wing[max(0, min(4, k))])
    for i in range(10):
        x = int(cx + (hash2(i, 1, 9) - 0.5) * rx * 3.6)
        y = int(cy + (hash2(i, 2, 9) - 0.5) * ry * 1.6)
        if p.get(x, y)[:3] in [w[:3] for w in wing]:
            p.set(x, y, P.LANTERN[5])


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


def _put_factory(p, flip, w):
    def put(x, y, c):
        p.set(w - 1 - x if flip else x, y, c)
    return put


def beast_frame(look, d, f):
    big = look.get("big")
    small = look.get("small")
    W, H = (20, 26) if big else (16, 24)
    p = Pix(W, H)
    flip = d == "r"
    side = d in ("l", "r")
    put = _put_factory(p, flip, W)
    fur = look["fur"]
    kind = look["kind"]
    cl = look.get("clothes")
    ex = look.get("extra", [])
    cx = W // 2
    ground = H - 2
    shrink = 3 if small else 0
    body_y = ground - 6 + (0 if not small else 1)
    rx_body = (6 if big else 4.6) - (0.8 if small else 0)
    ry_body = (6.5 if big else 5.2) - (1 if small else 0)
    head_y = body_y - (9 if big else 8) + shrink
    rx_head = 5.6 if big else 4.8
    ry_head = 4.8 if big else 4.3
    if kind in ("owl", "bird", "crow"):
        head_y += 1
    step = 1 if f else 0

    def ell(cx_, cy_, rx, ry, c):
        for y in range(int(cy_ - ry - 1), int(cy_ + ry + 2)):
            for x in range(int(cx_ - rx - 1), int(cx_ + rx + 2)):
                if ((x + 0.5 - cx_) / rx) ** 2 + ((y + 0.5 - cy_) / ry) ** 2 <= 1:
                    put(x, y, c)

    # wings behind moths, legs behind spiders
    if kind == "moth":
        wing = mix(fur[2], P.WHITE, 0.2)
        for s in (-1, 1):
            ell(cx + s * (rx_body + 2.5), body_y - 4, 4, 6.5 - step * 0.5, wing)
            ell(cx + s * (rx_body + 2.5), body_y - 4, 2, 3, fur[3])
    if kind == "spider":
        for s in (-1, 1):
            for i in range(4):
                y0 = body_y - 3 + i * 2
                x1 = cx + s * (rx_body + 4)
                y1 = y0 + 3 + ((i + f) % 2)
                for t in range(6):
                    xx = int(round(cx + s * rx_body * 0.8 + (x1 - cx - s * rx_body * 0.8) * t / 5))
                    yy = int(round(y0 - 2 * math.sin(t / 5 * math.pi) + (y1 - y0) * t / 5))
                    put(xx, yy, fur[0])
    # feet
    if kind not in ("spider",):
        for s in (-1, 1):
            fx = cx + s * 2 - (1 if s < 0 else 0)
            lift = 1 if (s > 0) == bool(f) and side else 0
            for x in range(fx - 1, fx + 2):
                put(x, ground - lift, fur[0])
                put(x, ground - 1 - lift, fur[1])
    # body
    body_col = cl if cl is not None else fur[1]
    ell(cx, body_y, rx_body, ry_body, body_col)
    for y in range(int(body_y - ry_body), int(body_y + ry_body + 1)):
        for x in range(cx + 1, int(cx + rx_body + 1)):
            c = p.get(W - 1 - x if flip else x, y)
            if c[:3] == body_col[:3]:
                put(x, y, darker(body_col, 0.12))
    if cl is None and kind not in ("spider",):
        ell(cx, body_y + 1, rx_body * 0.55, ry_body * 0.6, fur[3])
    if kind == "hedgehog" or "spines" in ex:
        for i in range(9):
            a = math.pi * (0.1 + i * 0.1)
            x = int(cx - math.cos(a) * (rx_body + 1.5))
            y = int(body_y - 3 - math.sin(a) * (ry_body + 4))
            put(x, y, fur[0])
            put(x, y + 1, fur[1])
    # arms
    if kind not in ("spider",):
        arm = fur[1] if cl is None or kind in ("owl", "bird", "crow") else body_col
        for s in (-1, 1):
            ax = cx + s * (rx_body + (0.5 if side else 0.2))
            ell(ax, body_y - 1 + (step if s > 0 else 0) * 0.5, 1.5, 2.6, darker(arm, 0.08))
    # clothes details
    if "apron_full" in ex:
        for y in range(int(body_y - 2), int(body_y + ry_body)):
            for x in range(cx - 3, cx + 3):
                put(x, y, P.WHITE if y > body_y - 2 else P.SILK[3])
    if "waistcoat" in ex and d != "u":
        for y in range(int(body_y - 3), int(body_y + 3)):
            put(cx, y, P.GOLD[3] if y % 2 else darker(cl, 0.3))
    if "gown" in ex:
        put(cx - 3, body_y + 1, P.SILK[4])
        for x in range(cx - 3, cx + 4):
            put(x, int(body_y + 1), P.SILK[3])
    if "tailcoat" in ex and d != "u":
        for y in range(int(body_y - 3), int(body_y + 2)):
            put(cx, y, P.WHITE)
        put(cx, int(body_y - 4), P.RED[3])
    if "shawl" in ex:
        for x in range(int(cx - rx_body), int(cx + rx_body + 1)):
            put(x, int(body_y - ry_body + 1), mix(cl, P.WHITE, 0.3))
            put(x, int(body_y - ry_body + 2), cl)
    if "bandana" in ex:
        for x in range(cx - 3, cx + 4):
            put(x, int(head_y + ry_head), P.RED[3])
        put(cx, int(head_y + ry_head + 1), P.RED[2])
    if "bowtie" in ex and d != "u":
        y = int(head_y + ry_head + 1)
        for x in (cx - 2, cx - 1, cx + 1, cx + 2):
            put(x, y, P.RED[3])
        put(cx, y, P.RED[2])
    # head
    face = fur[2]
    ell(cx, head_y, rx_head, ry_head, face)
    for y in range(int(head_y - ry_head), int(head_y + ry_head + 1)):
        for x in range(cx + 2, int(cx + rx_head + 1)):
            c = p.get(W - 1 - x if flip else x, y)
            if c[:3] == face[:3]:
                put(x, y, fur[1])
    ex_side = -1 if d == "l" else 1
    # ears and crests by kind
    top = int(head_y - ry_head)
    if kind in ("mouse",):
        for s in (-1, 1):
            ell(cx + s * 4, top + 0.5, 2.4, 2.4, fur[2])
            ell(cx + s * 4, top + 0.8, 1.2, 1.2, P.PINK[3])
    elif kind in ("badger", "bear", "otter"):
        for s in (-1, 1):
            ell(cx + s * 3.6, top + 0.8, 1.5, 1.4, fur[1])
    elif kind in ("cat", "fox"):
        for s in (-1, 1):
            for k in range(4):
                for x in range(-2 + k // 2, 2 - k // 2):
                    put(cx + s * 3 + x, top + 1 - k, fur[2] if k < 3 else fur[0])
    elif kind == "hare":
        for s in (-1, 1):
            for y in range(top - 6, top + 1):
                put(cx + s * 2, y, fur[2])
                put(cx + s * 2 + (1 if s > 0 else -1), y, fur[1])
            put(cx + s * 2, top - 3, P.PINK[3])
    elif kind == "hedgehog":
        for i in range(7):
            x = cx - 5 + i * 2
            put(x, top - 1, fur[0])
            put(x + 1, top, fur[0])
    elif kind == "moth":
        for s in (-1, 1):
            put(cx + s * 2, top - 1, fur[3])
            put(cx + s * 3, top - 2, fur[3])
            put(cx + s * 4, top - 3, fur[3])
            put(cx + s * 4, top - 2, fur[3])
    if "crest" in ex:
        put(cx, top - 1, fur[1])
        put(cx + 1, top - 2, fur[1])
    if "mask_face" in ex and d != "u":
        ell(cx, head_y + 0.5, rx_head - 1.2, ry_head - 0.8, fur[3])
    if kind == "badger" and d != "u":
        for y in range(top, int(head_y + 2)):
            put(cx, y, P.WHITE)
        for s in (-1, 1):
            for y in range(top + 1, int(head_y + 2)):
                put(cx + s * 2, y, fur[0])
    if kind == "hedgehog" and d != "u":
        ell(cx + (ex_side * 1 if side else 0), head_y + 1, 3, 2.5, rgba("e8d6bc"))
    # face
    if d != "u":
        eye = INK
        if kind in ("owl",):
            ys = int(head_y)
            for s in (-1, 1) if not side else (ex_side,):
                ex0 = cx + s * 2 - (1 if s < 0 else 0) + (ex_side if side else 0)
                ell(ex0 + 0.5, ys + 0.5, 1.7, 1.7, P.WHITE)
                put(ex0, ys, P.LANTERN[3] if "mask_face" in ex else INK)
                if "mask_face" in ex:
                    put(ex0, ys + 1, INK)
            put(cx + (ex_side * 2 if side else 0), ys + 2, P.GOLD[3])
            put(cx + (ex_side * 2 if side else 0), ys + 3, P.GOLD[2])
        elif kind in ("bird", "crow"):
            ys = int(head_y - 0.5)
            if side:
                put(cx + ex_side * 2, ys, eye)
                for k in range(3):
                    put(cx + ex_side * (5 + k), ys + 1, P.GOLD[3] if kind == "bird" else P.STONE[2])
            else:
                put(cx - 2, ys, eye)
                put(cx + 2, ys, eye)
                put(cx, ys + 1, P.GOLD[3] if kind == "bird" else P.STONE[2])
                put(cx, ys + 2, P.GOLD[2] if kind == "bird" else P.STONE[1])
        elif kind == "spider":
            ys = int(head_y - 1)
            for (x, y) in ((-2, 0), (1, 0), (-3, -1), (2, -1), (-1, 1), (0, 1)):
                put(cx + x + (ex_side if side else 0), ys + y, P.RED[4] if look["fur"][0][0] < 80 else INK)
        elif kind == "mole":
            ys = int(head_y)
            if side:
                put(cx + ex_side * 2, ys, eye)
                put(cx + ex_side * 5, ys + 1, P.PINK[3])
            else:
                put(cx - 2, ys, eye)
                put(cx + 2, ys, eye)
                put(cx, ys + 2, P.PINK[3])
                put(cx - 1, ys + 2, P.PINK[4])
        elif kind == "toad":
            ys = top
            for s in (-1, 1) if not side else (ex_side,):
                ell(cx + s * 3, ys, 1.8, 1.8, look["fur"][3])
                put(cx + s * 3, ys, INK)
            for x in range(cx - 3, cx + 4):
                put(x, int(head_y + 2), darker(face, 0.4))
        else:
            ys = int(head_y)
            snout = {"badger": 1, "otter": 1, "fox": 2, "cat": 0, "mouse": 1, "bear": 1, "hare": 0, "hedgehog": 1,
                     "moth": 0}.get(kind, 0)
            if side:
                put(cx + ex_side * 2, ys, eye)
                for k in range(snout):
                    put(cx + ex_side * (5 + k), ys + 1, face)
                put(cx + ex_side * (5 + snout), ys + 1, INK if kind != "mouse" else P.PINK[3])
            else:
                eye_c = P.GREEN_EYE if kind == "cat" and hasattr(P, "GREEN_EYE") else eye
                if kind == "cat":
                    eye_c = P.GRASS[5]
                put(cx - 2, ys, eye_c)
                put(cx + 2, ys, eye_c)
                if kind in ("fox", "otter", "bear"):
                    ell(cx, ys + 2, 1.8, 1.2, fur[3])
                put(cx, ys + 1 + (1 if snout else 0), INK if kind != "mouse" else P.PINK[3])
    # hats and things held
    if "hardhat" in ex:
        for x in range(cx - 4, cx + 5):
            put(x, top, P.GOLD[3])
        for x in range(cx - 5, cx + 6):
            put(x, top + 1, P.GOLD[2])
        put(cx, top - 1, P.LANTERN[5])
    if "chef" in ex:
        for y in range(top - 4, top + 1):
            for x in range(cx - 3, cx + 4):
                put(x, y, P.WHITE if y > top - 4 else P.SILK[3])
    if "thimble" in ex:
        for y in range(top - 2, top + 2):
            for x in range(cx - 3 + (1 if y < top else 0), cx + 4 - (1 if y < top else 0)):
                put(x, y, P.STONE[4] if (x + y) % 3 else P.STONE[3])
    if "tophat" in ex:
        for y in range(top - 5, top):
            for x in range(cx - 2, cx + 3):
                put(x, y, rgba("2a2440"))
        for x in range(cx - 4, cx + 5):
            put(x, top, rgba("2a2440"))
        for x in range(cx - 2, cx + 3):
            put(x, top - 1, P.RED[2])
    if "glasses" in ex and d != "u":
        ys = int(head_y)
        if side:
            put(cx + ex_side * 2, ys - 1, INK)
            put(cx + ex_side * 3, ys - 1, INK)
        else:
            for x in (cx - 3, cx - 2, cx + 2, cx + 3):
                put(x, ys - 1, INK)
    hand = int(body_y)
    hx = cx + (rx_body + 1.5 if not side else ex_side * (rx_body + 1))
    if "ladle" in ex:
        for y in range(hand - 6, hand + 2):
            put(int(hx), y, P.STONE[3])
        put(int(hx) - 1, hand - 7, P.STONE[4])
        put(int(hx), hand - 7, P.STONE[4])
    if "toothpick" in ex:
        for y in range(hand - 5, hand + 1):
            put(int(hx), y, P.SAND[3])
        put(int(hx), hand - 6, P.WHITE)
    if "oar" in ex:
        for y in range(hand - 9, hand + 4):
            put(int(hx), y, P.WOOD[2])
        for y in range(hand + 2, hand + 5):
            put(int(hx) + 1, y, P.WOOD[3])
    if "paddle" in ex:
        for y in range(hand - 2, hand + 3):
            put(int(hx), y, P.WOOD[2])
        for y in range(hand - 6, hand - 2):
            for x in range(int(hx) - 1, int(hx) + 2):
                put(x, y, P.WHITE)
    if "baton" in ex:
        for k in range(4):
            put(int(hx) + k // 2, hand - 3 - k, P.WHITE)
    if "watch" in ex and d != "u":
        put(cx - 1, int(body_y), P.GOLD[3])
        put(cx, int(body_y), P.GOLD[4])
        put(cx, int(body_y) - 1, P.GOLD[2])
    if "cards" in ex and d != "u":
        for k in range(3):
            put(cx - 1 + k, int(body_y) - 1 - (k % 2), P.WHITE)
    if "bow_long" in ex:
        for y in range(hand - 7, hand + 4):
            put(int(hx) + (1 if abs(y - hand + 2) < 4 else 0), y, P.WOOD[2])
    if "quiver" in ex and d == "u":
        for y in range(int(body_y) - 5, int(body_y) + 2):
            put(cx + 2, y, P.WOOD[1])
        put(cx + 2, int(body_y) - 6, P.RED[3])
    if "brushes" in ex:
        for k in range(4):
            put(int(hx) + k - 1, hand - 4 + (k % 2), P.WOOD[3])
            put(int(hx) + k - 1, hand - 5 + (k % 2), P.WHITE)
    if "thread" in ex:
        for y in range(0, int(head_y - ry_head)):
            put(cx, y, P.SILK[3])
    if "napkin" in ex:
        for y in range(hand - 1, hand + 3):
            put(int(hx), y, P.WHITE)
    p.outline(INK)
    return p


def beast_frames(nid):
    look = BEASTS[nid]
    return {d + str(f): beast_frame(look, d, f) for d in "dulr" for f in (0, 1)}


def beast_portrait(nid, mood):
    look = BEASTS[nid]
    kind = look["kind"]
    fur = look["fur"]
    cl = look.get("clothes")
    ex = look.get("extra", [])
    p = Pix(40, 40)
    cx, cy = 20, 19
    face = fur[2]
    # behind: wings, legs
    if kind == "moth":
        wing = mix(fur[2], P.WHITE, 0.2)
        for s in (-1, 1):
            p.ellipse(cx + s * 13, 26, 8, 12, wing)
            p.ellipse(cx + s * 13, 26, 4, 6, fur[3])
    if kind == "spider":
        for s in (-1, 1):
            for i in range(4):
                p.line(cx + s * 8, 28 + i * 3, cx + s * 19, 24 + i * 4, fur[0])
    # shoulders
    sh = cl if cl is not None else fur[1]
    for y in range(30, 40):
        hw = 12 + (y - 30)
        p.hline(cx - hw, cx + hw, y, sh if y > 31 else lighter(sh, 0.1))
    if cl is None:
        p.ellipse(cx, 37, 6, 5, fur[3])
    if "apron_full" in ex:
        p.rect(cx - 7, 32, 14, 8, P.WHITE)
    if "tailcoat" in ex:
        p.rect(cx - 2, 31, 4, 9, P.WHITE)
    if "shawl" in ex:
        for y in range(30, 35):
            p.hline(cx - 14 + (y - 30), cx + 14 - (y - 30), y, mix(cl, P.WHITE, 0.3) if y < 32 else cl)
    if "bandana" in ex:
        p.rect(cx - 9, 29, 18, 3, P.RED[3])
        p.ellipse(cx, 33, 3, 2, P.RED[2])
    if "bowtie" in ex:
        p.ellipse(cx - 3, 30, 2.5, 1.6, P.RED[3])
        p.ellipse(cx + 3, 30, 2.5, 1.6, P.RED[3])
        p.ellipse(cx, 30, 1.3, 1.3, P.RED[2])
    if "gown" in ex:
        p.line(cx - 10, 31, cx, 39, P.SILK[3])
    # head
    rx, ry = (12, 11) if kind not in ("toad",) else (14, 9)
    if kind in ("owl", "bird", "crow"):
        rx, ry = 12, 12
    p.ellipse(cx, cy, rx, ry, face)
    for y in range(cy - ry, cy + ry + 1):
        for x in range(cx + 5, cx + rx + 1):
            if p.get(x, y)[:3] == face[:3]:
                p.set(x, y, fur[1])
    top = cy - ry
    if kind == "mouse":
        for s in (-1, 1):
            p.ellipse(cx + s * 10, top + 2, 6, 6, face)
            p.ellipse(cx + s * 10, top + 2, 3.5, 3.5, P.PINK[3])
    elif kind in ("badger", "bear", "otter"):
        for s in (-1, 1):
            p.ellipse(cx + s * 9, top + 2, 3.2, 3, fur[1])
            p.ellipse(cx + s * 9, top + 2, 1.6, 1.5, fur[0])
    elif kind in ("cat", "fox"):
        for s in (-1, 1):
            for k in range(8):
                p.hline(cx + s * 8 - 4 + k // 2, cx + s * 8 + 4 - k // 2, top + 2 - k, face if k < 6 else fur[0])
    elif kind == "hare":
        for s in (-1, 1):
            p.ellipse(cx + s * 5, top - 9, 3, 10, face)
            p.ellipse(cx + s * 5, top - 9, 1.4, 7, P.PINK[3])
    elif kind == "hedgehog":
        for i in range(13):
            a = math.pi * (0.05 + i * 0.075)
            x0 = int(cx - math.cos(a) * (rx - 1))
            y0 = int(cy - math.sin(a) * (ry - 1))
            p.line(x0, y0, int(cx - math.cos(a) * (rx + 6)), int(cy - math.sin(a) * (ry + 6)), fur[0])
        p.ellipse(cx, cy + 3, 8, 7, rgba("e8d6bc"))
    elif kind == "moth":
        for s in (-1, 1):
            p.line(cx + s * 3, top + 1, cx + s * 9, top - 9, fur[3])
            for k in range(4):
                p.set(cx + s * (5 + k), top - 3 - k * 2, fur[3])
                p.set(cx + s * (6 + k), top - 3 - k * 2, fur[3])
    if "crest" in ex:
        p.line(cx, top, cx + 3, top - 6, fur[1])
        p.line(cx + 1, top, cx + 5, top - 5, fur[1])
    if "mask_face" in ex:
        p.ellipse(cx, cy + 1, 10, 9, fur[3])
    if kind == "badger":
        p.rect(cx - 2, top, 4, 14, P.WHITE)
        for s in (-1, 1):
            p.rect(cx + s * 6 - 2, top + 3, 4, 10, fur[0])
    # face
    if kind == "owl":
        for s in (-1, 1):
            ex0 = cx + s * 5
            open_ = mood not in ("happy",)
            p.ellipse(ex0, cy, 4.2, 4.2, P.WHITE)
            if open_:
                big = 2.6 if mood == "surprised" else 2
                p.ellipse(ex0, cy, big, big, P.LANTERN[3] if "mask_face" in ex else INK)
                p.ellipse(ex0, cy, 1, 1, INK)
            else:
                p.hline(ex0 - 2, ex0 + 2, cy, INK)
            if mood == "angry":
                p.line(ex0 - 4 * s, cy - 6, ex0 + 3 * s, cy - 4, fur[0])
            if mood in ("sad", "worried"):
                p.line(ex0 - 4 * s, cy - 4, ex0 + 3 * s, cy - 6, fur[0])
        p.rect(cx - 1, cy + 4, 3, 2, P.GOLD[3])
        p.set(cx, cy + 6, P.GOLD[2])
    elif kind in ("bird", "crow"):
        beak = P.GOLD[3] if kind == "bird" else P.STONE[2]
        people.face_parts(p, cx, cy - 1, mood, face)
        for k in range(5):
            p.hline(cx - 2 + k // 2, cx + 2 - k // 2, cy + 4 + k, beak)
        if mood in ("happy", "surprised"):
            p.hline(cx - 1, cx + 1, cy + 7, P.RED[2])
    elif kind == "spider":
        open_ = mood != "happy"
        for (x, y) in ((-5, 0), (4, 0), (-8, -3), (7, -3), (-2, -4), (1, -4)):
            col = P.RED[4] if fur[0][0] < 80 else INK
            if open_:
                p.rect(cx + x, cy + y, 2, 2, col)
            else:
                p.hline(cx + x, cx + x + 1, cy + y + 1, col)
        mouth = darker(face, 0.5)
        if mood == "happy":
            p.hline(cx - 2, cx + 2, cy + 6, mouth)
        elif mood in ("sad", "worried"):
            p.hline(cx - 1, cx + 1, cy + 7, mouth)
        else:
            p.hline(cx - 1, cx + 1, cy + 6, mouth)
    elif kind == "toad":
        for s in (-1, 1):
            p.ellipse(cx + s * 7, top + 1, 4, 4, fur[3])
            if mood == "happy":
                p.hline(cx + s * 7 - 2, cx + s * 7 + 2, top + 1, INK)
            else:
                p.ellipse(cx + s * 7, top + 1, 1.8 if mood != "surprised" else 2.6, 2, INK)
        m = darker(face, 0.45)
        if mood == "happy":
            p.line(cx - 8, cy + 3, cx, cy + 5, m)
            p.line(cx, cy + 5, cx + 8, cy + 3, m)
        elif mood in ("angry", "sad", "worried"):
            p.line(cx - 8, cy + 5, cx, cy + 3, m)
            p.line(cx, cy + 3, cx + 8, cy + 5, m)
        else:
            p.hline(cx - 8, cx + 8, cy + 4, m)
    else:
        people.face_parts(p, cx, cy, mood, face, eye=P.GRASS[5] if kind == "cat" else INK)
        if kind in ("fox", "otter", "bear", "badger", "mouse", "mole", "cat", "hare", "hedgehog"):
            p.ellipse(cx, cy + 4, 3.5, 2.2, fur[3] if kind != "badger" else P.WHITE)
            nose = P.PINK[3] if kind in ("mouse", "mole", "hare") else INK
            p.ellipse(cx - 0.5, cy + 3, 1.6, 1.2, nose)
        if kind in ("cat", "mouse", "otter"):
            for s in (-1, 1):
                p.line(cx + s * 4, cy + 4, cx + s * 11, cy + 3, darker(face, 0.3))
                p.line(cx + s * 4, cy + 5, cx + s * 11, cy + 6, darker(face, 0.3))
    # hats and glasses
    if "glasses" in ex:
        for x0 in (cx - 8, cx + 2):
            p.rect(x0, cy - 2, 6, 1, INK)
            p.rect(x0, cy + 2, 6, 1, INK)
            p.rect(x0, cy - 2, 1, 5, INK)
            p.rect(x0 + 5, cy - 2, 1, 5, INK)
        p.hline(cx - 2, cx + 2, cy - 1, INK)
    if "hardhat" in ex:
        p.ellipse(cx, top + 3, 12, 6, P.GOLD[3])
        p.rect(cx - 13, top + 5, 26, 2, P.GOLD[2])
        p.rect(cx - 1, top - 2, 3, 3, P.LANTERN[5])
    if "chef" in ex:
        p.ellipse(cx, top - 6, 10, 7, P.WHITE)
        p.rect(cx - 9, top - 3, 18, 5, P.SILK[3])
    if "thimble" in ex:
        p.ellipse(cx, top + 2, 10, 7, P.STONE[4])
        for x in range(cx - 8, cx + 9, 3):
            for y in range(top - 3, top + 6, 3):
                if p.get(x, y)[:3] == P.STONE[4][:3]:
                    p.set(x, y, P.STONE[3])
        p.rect(cx - 10, top + 6, 20, 2, P.STONE[2])
    if "tophat" in ex:
        p.rect(cx - 7, top - 12, 14, 12, rgba("2a2440"))
        p.rect(cx - 7, top - 3, 14, 2, P.RED[2])
        p.rect(cx - 12, top - 1, 24, 2, rgba("2a2440"))
    if "watch" in ex:
        p.ellipse(cx + 8, 35, 3, 3, P.GOLD[3])
        p.ellipse(cx + 8, 35, 2, 2, P.WHITE)
        p.set(cx + 8, 34, INK)
    if "baton" in ex:
        p.line(cx + 13, 39, cx + 19, 26, P.WHITE)
    if "oar" in ex:
        p.line(cx + 14, 39, cx + 18, 20, P.WOOD[2])
    if "ladle" in ex:
        p.line(cx + 14, 39, cx + 17, 24, P.STONE[3])
        p.ellipse(cx + 17, 23, 3, 2, P.STONE[4])
    if "cards" in ex:
        for k in range(3):
            p.rect(cx - 6 + k * 4, 33 - k, 4, 6, P.WHITE)
            p.set(cx - 5 + k * 4, 35 - k, P.RED[3])
    if "brushes" in ex:
        for k in range(5):
            p.line(cx + 10 + k, 39, cx + 12 + k * 2, 27, P.WOOD[3])
            p.set(cx + 12 + k * 2, 26, P.WHITE)
    if "toothpick" in ex:
        p.line(cx + 14, 39, cx + 15, 22, P.SAND[3])
    p.outline(INK)
    return p


# --- specials: the sun, Mote, the Gulpling, a cage, a shadow ------------------------------------

SUN = [rgba("b25a17"), rgba("e08a22"), rgba("f6b93b"), rgba("ffe07a"), rgba("fff6d2")]


def sun_frame(stage, d, f):
    size = 9 + stage * 2
    W = H = size * 2 + 6
    p = Pix(W, H + 4)
    cx, cy = W // 2, H // 2
    r = size * 0.62 + f * 0.3
    for k in range(10):
        a = k / 10 * math.pi * 2 + f * 0.15
        p.line(int(cx + math.cos(a) * (r + 1)), int(cy + math.sin(a) * (r + 1)),
               int(cx + math.cos(a) * (r + 2 + stage * 0.6)), int(cy + math.sin(a) * (r + 2 + stage * 0.6)), SUN[2])
    p.ellipse(cx, cy, r, r, SUN[1])
    p.ellipse(cx - 0.5, cy - 0.5, r - 1.2, r - 1.2, SUN[2])
    p.ellipse(cx - 1.5, cy - 1.5, r * 0.55, r * 0.55, SUN[3])
    p.set(int(cx - r * 0.4), int(cy - r * 0.4), SUN[4])
    if d != "u":
        ox = 0 if d == "d" else (-2 if d == "l" else 2)
        for s in (-1, 1):
            p.set(cx + s * 2 + ox, cy, INK)
        p.set(cx + ox - 1, cy + 2, darker(SUN[1], 0.3))
        p.set(cx + ox, cy + 3, darker(SUN[1], 0.3))
        p.set(cx + ox + 1, cy + 2, darker(SUN[1], 0.3))
    p.outline(rgba("7a3410"))
    return p


def sun_portrait(mood):
    p = Pix(40, 40)
    cx, cy = 20, 20
    for k in range(12):
        a = k / 12 * math.pi * 2
        p.line(int(cx + math.cos(a) * 13), int(cy + math.sin(a) * 13), int(cx + math.cos(a) * 18), int(cy + math.sin(a) * 18), SUN[2])
    p.ellipse(cx, cy, 13, 13, SUN[1])
    p.ellipse(cx - 1, cy - 1, 11.5, 11.5, SUN[2])
    p.ellipse(cx - 4, cy - 4, 6, 6, SUN[3])
    people.face_parts(p, cx, cy + 1, mood, SUN[2], eye=rgba("5a2a0a"))
    p.outline(rgba("7a3410"))
    return p


def caged_sun_frame(d, f):
    p = Pix(24, 28)
    cx, cy = 12, 14
    p.ellipse(cx, cy, 6.5, 6.5, SUN[1])
    p.ellipse(cx - 0.5, cy - 0.5, 5.5, 5.5, SUN[2])
    p.ellipse(cx - 1.5, cy - 1.5, 3, 3, SUN[3])
    p.set(cx - 2, cy, INK)
    p.set(cx + 2, cy, INK)
    p.set(cx, cy + 2 + f, darker(SUN[1], 0.3))
    # a cage of living branches
    for x in range(3, 22, 3):
        for y in range(4, 26):
            if (x + y) % 5 != 0:
                p.set(x + (1 if y % 7 == 0 else 0), y, P.WOOD[1] if x % 2 else P.WOOD[2])
    for y in (4, 25):
        p.hline(2, 21, y, P.WOOD[2])
    for (x, y) in ((4, 8), (19, 12), (9, 22), (16, 5)):
        p.set(x, y, P.LEAF[4])
    p.outline(INK)
    return p


def mote_frame(d, f):
    p = Pix(16, 22)
    cy = 11 - f
    import nightprops
    nightprops.star_shape(p, 8, cy, 6.6, P.LANTERN[3])
    nightprops.star_shape(p, 7.6, cy - 0.4, 4.2, P.LANTERN[4])
    if d != "u":
        ox = 0 if d == "d" else (-1 if d == "l" else 1)
        p.set(6 + ox, cy, INK)
        p.set(9 + ox, cy, INK)
        p.set(7 + ox, cy + 2, darker(P.LANTERN[2], 0.3))
        p.set(8 + ox, cy + 2, darker(P.LANTERN[2], 0.3))
    p.outline(rgba("7a3410"))
    return p


def mote_portrait(mood):
    p = Pix(40, 40)
    import nightprops
    nightprops.star_shape(p, 20, 21, 17, P.LANTERN[3])
    nightprops.star_shape(p, 19, 20, 11, P.LANTERN[4])
    people.face_parts(p, 20, 20, mood, P.LANTERN[3], eye=rgba("5a2a0a"))
    p.outline(rgba("7a3410"))
    return p


def gulpling_frame(d, f):
    p = Pix(16, 16)
    blob = ramp("06060a", "0e0e16", "1a1a26", "2a2a3a")
    p.ellipse(8, 10 - f * 0.5, 6.5, 5 + f * 0.5, blob[1])
    p.ellipse(7, 8, 3.5, 2.5, blob[2])
    if d != "u":
        ox = 0 if d == "d" else (-2 if d == "l" else 2)
        p.set(6 + ox, 8, P.WHITE)
        p.set(10 + ox, 8, P.WHITE)
        p.ellipse(8 + ox, 12, 2.4, 1.4 + f * 0.4, rgba("3a1a2a"))
    p.outline(rgba("2a2a3a"))
    return p


def shadow_frames():
    """Only a stand-in: the game draws the hero's own shape, darkened, in its place."""
    look = dict(skin="dusk", hair=rgba("1e1a30"), clothes=rgba("2a2440"), legs=rgba("1a1628"), extra=[], hairstyle="short")
    frames = people.human_frames(look)
    for p in frames.values():
        px = p.p
        for y in range(p.h):
            for x in range(p.w):
                c = px[x, y]
                if c[3]:
                    px[x, y] = mix(c, rgba("140e20"), 0.7)
    return frames


def nocturne_frames():
    frames = human_frames("nocturne")
    out = {}
    for key, p in frames.items():
        q = Pix(32, 28)
        wing = ramp("2a2840", "3e3c5a", "565474", "7a7898")
        if key[0] != "u":
            for s in (-1, 1):
                q.ellipse(16 + s * 9, 12, 8, 10 - int(key[1]) * 0.5, wing[1])
                q.ellipse(16 + s * 9, 11, 5, 7, wing[2])
                q.set(16 + s * 10, 9, P.LANTERN[5])
                q.set(16 + s * 7, 14, P.LANTERN[5])
        q.paste(p, 8, 4)
        if key[0] == "u":
            for s in (-1, 1):
                q.ellipse(16 + s * 6, 14, 6, 9, wing[2])
        q.outline(INK)
        out[key] = q
    return out


def specials(nid):
    """Frames for a special, or None if it isn't one of ours."""
    if nid == "sun":
        return {d + str(f): sun_frame(1, d, f) for d in "dulr" for f in (0, 1)}
    if nid == "caged_sun":
        return {d + str(f): caged_sun_frame(d, f) for d in "dulr" for f in (0, 1)}
    if nid == "mote":
        return {d + str(f): mote_frame(d, f) for d in "dulr" for f in (0, 1)}
    if nid == "gulpling":
        return {d + str(f): gulpling_frame(d, f) for d in "dulr" for f in (0, 1)}
    if nid == "shadow":
        return shadow_frames()
    if nid == "nocturne":
        return nocturne_frames()
    if nid in BEASTS:
        return beast_frames(nid)
    if nid in HUMANS:
        return human_frames(nid)
    return None


def portrait(nid, mood):
    if nid == "sun":
        return sun_portrait(mood)
    if nid == "mote":
        return mote_portrait(mood)
    if nid in BEASTS:
        return beast_portrait(nid, mood)
    if nid in HUMANS:
        return human_portrait(nid, mood)
    return None


def sun_stages(sprites):
    """The sun as it walks with you, a size bigger every time it gets some of its warmth back."""
    for stage in range(1, 5):
        for d in "dulr":
            for f in (0, 1):
                p = sun_frame(stage, d, f)
                sprites["npc.sun%d.%s%d" % (stage, d, f)] = (p.img, p.w // 2, p.h - 2)
