"""Everyone you meet: small world sprites built on the hero's body. Their talking faces are in faces.py."""

from px import rgba, mix
import palette as P
import beasts
import faces
import figure as F
import hero as H
import oddfolk
import wardrobe

INK = P.INK

SKIN = {"pale": rgba("f6d7bf"), "fair": rgba("f2c9a5"), "tan": rgba("d9a06e"), "brown": rgba("a8704a"),
        "dark": rgba("6e4630"), "green": rgba("8cc070"), "frog": rgba("7ab060"), "ghost": rgba("dcecff")}

# id -> look. clothes tints the cloak layer, hair the hair layer, legs recolours trousers
NPC = {
    "odile": dict(skin="fair", hair=rgba("e8e6ee"), clothes=rgba("7c4fab"), legs=rgba("4a3a5a"), extra=["apron", "bun"], hairstyle="bun", age=1),
    "young_odile": dict(skin="fair", hair=rgba("8a4f2d"), clothes=rgba("3b7fbf"), legs=rgba("2e3152"), extra=["scarf"], hairstyle="bun"),
    "tamsin": dict(skin="fair", hair=rgba("d9481a"), clothes=rgba("4f9145"), legs=rgba("5a3428"), extra=["satchel", "freckles"], hairstyle="spiky"),
    "bramble": dict(skin="pale", hair=rgba("6a6a7a"), clothes=rgba("573585"), legs=rgba("2a2440"), extra=["tophat", "chain", "moustache"], hairstyle="short"),
    "brin": dict(skin="tan", hair=rgba("3a2420"), clothes=rgba("2f5a9a"), legs=rgba("22243f"), extra=["helmet", "moustache"], hairstyle="short"),
    "pell": dict(skin="fair", hair=rgba("a2683e"), clothes=rgba("d19b2c"), legs=rgba("4a3424"), extra=["apron"], hairstyle="short"),
    "garran": dict(skin="brown", hair=rgba("2a1a16"), clothes=rgba("5a4a40"), legs=rgba("2a2228"), extra=["beard", "apron_leather"], hairstyle="bald"),
    "quill": dict(skin="pale", hair=rgba("2a2440"), clothes=rgba("1f7f78"), legs=rgba("1c2a30"), extra=["glasses"], hairstyle="long"),
    "rook": dict(skin="tan", hair=rgba("cfcdd6"), clothes=rgba("7c4a31"), legs=rgba("3a2a24"), extra=["beard", "cane"], hairstyle="bald", age=1),
    "sexton": dict(skin="pale", hair=rgba("3a3444"), clothes=rgba("2c2838"), legs=rgba("1c1a24"), extra=["hood"], hairstyle="hood"),
    "ashlo": dict(skin="tan", hair=rgba("5c596b"), clothes=rgba("807d8f"), legs=rgba("3d3a4a"), extra=["hood"], hairstyle="hood"),
    "townsfolk_a": dict(skin="tan", hair=rgba("a8a2a6"), clothes=rgba("b25a17"), legs=rgba("3a2a24"), extra=["cap", "beard_short"], hairstyle="short", age=1),
    "townsfolk_b": dict(skin="fair", hair=rgba("c78f55"), clothes=rgba("e4e2ee"), legs=rgba("6a5a5a"), extra=["chef", "apron"], hairstyle="short"),
    "townsfolk_c": dict(skin="brown", hair=rgba("2a1a16"), clothes=rgba("47445f"), legs=rgba("22243f"), extra=["helmet"], hairstyle="short"),
    "tuck": dict(skin="tan", hair=rgba("a2683e"), clothes=rgba("3389c2"), legs=rgba("3389c2"), extra=["strawhat", "beard_short"], hairstyle="short"),
    "fenn": dict(skin="fair", hair=rgba("f2cb52"), clothes=rgba("d14a46"), legs=rgba("5a3428"), extra=["cap", "freckles"], hairstyle="short", small=True),
    "sable": dict(skin="dark", hair=rgba("1b1426"), clothes=rgba("357141"), legs=rgba("2a3a1e"), extra=["hood"], hairstyle="long"),
    "elm": dict(skin="tan", hair=rgba("eef4e6"), clothes=rgba("5b7231"), legs=rgba("3f5327"), extra=["beard", "leafcrown"], hairstyle="long", age=1),
    "ysolde": dict(skin="pale", hair=rgba("b6b8c9"), clothes=rgba("23649a"), legs=rgba("152a4d"), extra=["hood", "bow"], hairstyle="long"),
    "orrin": dict(skin="tan", hair=rgba("d9481a"), clothes=rgba("a32b3b"), legs=rgba("47142a"), extra=["crown", "beard_long"], hairstyle="short", dwarf=True),
    "delva": dict(skin="fair", hair=rgba("7c4a31"), clothes=rgba("d19b2c"), legs=rgba("3a2422"), extra=["hardhat", "braids"], hairstyle="long", dwarf=True),
    "sel": dict(skin="brown", hair=rgba("e8e6ee"), clothes=rgba("a32514"), legs=rgba("3a0f14"), extra=["glasses"], hairstyle="bun"),
    "brakka": dict(skin="tan", hair=rgba("1b1426"), clothes=rgba("7c4a31"), legs=rgba("3a2422"), extra=["horns", "fur", "warpaint"], hairstyle="spiky"),
    "quenna": dict(skin="dark", hair=rgba("e8e6ee"), clothes=rgba("3a2560"), legs=rgba("251a3f"), extra=["blindfold", "stars"], hairstyle="long", age=1),
    "tinsel": dict(skin="pale", hair=rgba("eef8ff"), clothes=rgba("d14a46"), legs=rgba("2a3a5a"), extra=["winterhat", "beard", "scarf"], hairstyle="short", age=1),
    "vigil": dict(skin="fair", hair=rgba("eef0f6"), clothes=rgba("d19b2c"), legs=rgba("6b4612"), extra=["beard_long", "lantern_staff"], hairstyle="long", age=1),
    "ama": dict(skin="ghost", hair=rgba("dcecff"), clothes=rgba("b9e6f5"), legs=rgba("94bdd9"), extra=["glow"], hairstyle="long", ghost=True),
}

SPECIAL = ("pip", "burlap", "grandmother", "nix", "vey", "gizzle", "marigold", "coil", "lumen")


def tint(img, t):
    out = img.copy()
    px = out.load()
    for y in range(out.size[1]):
        for x in range(out.size[0]):
            c = px[x, y]
            if c[3]:
                px[x, y] = (c[0] * t[0] // 255, c[1] * t[1] // 255, c[2] * t[2] // 255, c[3])
    return out


# --- everybody with two legs and a face ------------------------------------------------------------------------

# picture -> step: two breaths, then the six steps of a walk
POSES = {"0": "stand", "1": "breath", "2": "a0", "3": "a1", "4": "pa", "5": "b0", "6": "b1", "7": "pb"}


def dressed(look, wear, d, pose, **more):
    """A finished villager: look says which colours, wear (from wardrobe.py) what is worn."""
    whole = dict(look, **wear)
    whole.update(more)
    pal = F.paint(SKIN[look["skin"]], look["hair"], look["clothes"], wear["second"], look["legs"], wear["boots"], look.get("eye"))
    if look.get("paper"):
        # drawn, not dyed: paper for steel, pencil for the lines
        pal.update(F.hues("6789", [rgba("fffaf0"), rgba("e8dcc0"), rgba("c4b492"), rgba("5e5444")]))
        for k in "5EJruo":
            pal[k] = rgba("6a5e4c")
        pal["n"] = pal["b"]
    b = F.compose(whole, "l" if d == "r" else d, POSES[pose])
    p = b.pix(pal)
    if d == "r":
        p = p.flipped()
    if look.get("ghost"):
        p = ghostify(p) if look.get("skin") == "ghost" else spirit(p)
    return p


def human_frames(nid, look, **more):
    """All the pictures of one person, cut to what is really drawn on them."""
    out = {d + pose: dressed(look, wardrobe.WEAR[nid], d, pose, **more) for d in "dulr" for pose in POSES}
    return F.trimmed(out)


def ghostify(p):
    """Thin air, thinner towards the feet."""
    px = p.p
    feet = F.PAD_Y + 22
    for y in range(p.h):
        for x in range(p.w):
            c = px[x, y]
            if c[3]:
                a = 178 if y < feet - 5 else max(0, 178 - (y - feet + 5) * 32)
                px[x, y] = (c[0], c[1], c[2], a)
    return p


def spirit(p):
    """Somebody who is only here for the evening: you can see the door through them, and their edges shine a little."""
    px = p.p
    solid = {(x, y) for y in range(p.h) for x in range(p.w) if px[x, y][3]}
    feet = max(y for (_, y) in solid)
    for (x, y) in solid:
        c = px[x, y]
        fade = min(1.0, (feet - y) * 0.3 + 0.1)
        rim = any((x + dx, y + dy) not in solid for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if rim and c[0] + c[1] + c[2] < 330:
            px[x, y] = (150, 200, 240, int(205 * fade))
        else:
            q = mix(c, (206, 230, 255, 255), 0.27)
            px[x, y] = (q[0], q[1], q[2], int(222 * fade))
    return p


# --- special folk -----------------------------------------------------------------------

# three who are people underneath, whatever they have on or behind them
ODD = {
    "gizzle": dict(skin="green", hair=rgba("2a1a16"), clothes=rgba("a2683e"), legs=rgba("3a2422")),
    "coil": dict(skin="pale", hair=rgba("1b1426"), clothes=rgba("46405a"), legs=rgba("1c1826")),
    "nix": dict(skin="pale", hair=rgba("3e3454"), clothes=rgba("6e44a8"), legs=rgba("2c2440")),
}


def special_frames(nid):
    if nid == "marigold":
        return beasts.frames(nid, beasts.MARIGOLD)
    if nid == "nix":
        still, up = (oddfolk.grid_of(oddfolk.nix_legs(f)) for f in (0, 1))
        part = {"when": {"d": "under", "u": "under", "l": "under"}, "pal": dict(still[1], **up[1]),
                "art": {v: (-9, 6, still[0]) for v in "dul"}, "beat": {v: (-9, 6, up[0]) for v in "dul"}}
        return human_frames(nid, ODD[nid], parts=[part])
    if nid in ODD:
        return human_frames(nid, ODD[nid])
    return F.trimmed(oddfolk.frames(nid))


def build(sprites, npcs):
    import nightfolk  # the Night Road folk live in their own file; it imports this one
    import isles  # and so do the crier and the mayor's stand-ins
    import sagafolk  # and the people of the long stories
    for nid, (name, has_portrait) in npcs.items():
        if nid in SPECIAL:
            frames = special_frames(nid)
        elif nid in NPC:
            frames = human_frames(nid, NPC[nid])
        elif nid in isles.LOOKS:
            frames = isles.frames(nid)
        else:
            frames = sagafolk.frames(nid) or nightfolk.specials(nid)
            if frames is None:
                raise KeyError("no look for npc " + nid)
        for key, pix in frames.items():
            ox = pix.w // 2
            oy = pix.h - 2
            sprites["npc.%s.%s" % (nid, key)] = (pix.img, ox, oy)
        if has_portrait:
            for mood in faces.MOODS:
                sprites["portrait.%s.%s" % (nid, mood)] = (faces.portrait(nid, mood).img, 0, 0)
    nightfolk.sun_stages(sprites)
    sagafolk.variants(sprites)
    for layer, pix in faces.hero_layers().items():
        sprites["portrait.hero.%s" % layer] = (pix.img, 0, 0)
    H.endings(sprites)
