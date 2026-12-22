"""The hero (and co-op partner) sprite sheet.

The hero is split into layers so the game can recolor every part that a Minecraft
skin has a colour for, by multiplying a grey ramp with a tint at runtime:
  hero.<layer>.<dir>.<anim><frame>
  layer in body|skin|hair|cloak|legs|boots|scarf|eyes
"body" keeps the fixed parts: outline, eye shine, blush, mouth, belt, lantern, sword.
Directions: d (down), u (up), l (left), r (right, mirrored from left).
"""

from px import Pix, rgba
import palette as P

W, H = 16, 24
ANCHOR = (8, 22)

# grey levels for tinted layers
G_HI, G_MID, G_LO = rgba("ffffff"), rgba("cfcfcf"), rgba("9a9a9a")

LAYERS = ("body", "skin", "hair", "cloak", "legs", "boots", "scarf", "eyes", "beard")
# these used to be one untinted layer; a pixel belongs to exactly one of them
BODY_GROUP = ("body", "legs", "boots", "scarf", "eyes")

LAYER_OF = {
    "h": "hair", "H": "hair", "k": "hair",
    "s": "skin", "S": "skin", "z": "skin",
    "c": "cloak", "C": "cloak", "q": "cloak",
    "p": "legs", "P": "legs",
    "b": "boots", "B": "boots",
    "f": "scarf", "F": "scarf",
    "e": "eyes",
    "d": "beard", "D": "beard",
}

# what the newer tinted parts are multiplied with when the look has no colour of its own for them
DEFAULT_TINT = {"legs": rgba("2e3152"), "boots": P.WOOD[1], "scarf": P.LANTERN[3], "eyes": rgba("231a33")}

# the exact colours those parts were painted with; the townsfolk are cut from the hero and keep these
PAINTED = {
    "p": rgba("2e3152"), "P": rgba("22243f"),
    "b": P.WOOD[1], "B": P.WOOD[0],
    "f": P.LANTERN[3], "F": P.LANTERN[2],
    "e": rgba("231a33"),
}

COLORS = {
    "o": P.INK, "w": rgba("ffffff"), "m": rgba("8b4a48"),
    "r": rgba("f08f86"), "l": P.EARTH[1],
    "g": P.GOLD[3],
    "L": P.LANTERN[4], "G": P.GOLD[1], "y": P.LANTERN[3],
    "h": G_HI, "H": G_MID, "k": G_LO,
    "s": G_HI, "S": G_MID, "z": rgba("8c8c8c"),  # z: the line of a closed eye
    "M": rgba("5a2430"),                         # the inside of a yawn
    "c": G_HI, "C": G_MID, "q": G_LO,
    # shade steps close to the painted ones: 22243f is about 0.74 of 2e3152, 3b2320 about 0.66 of 5d3527
    "p": G_HI, "P": rgba("bdbdbd"),
    "b": G_HI, "B": rgba("a8a8a8"),
    "f": G_HI, "F": rgba("d6d6d6"),
    "e": G_HI,
    "d": G_HI, "D": G_MID,
    "x": rgba("c7cbe0"), "X": rgba("8a8fae"),   # sword steel
    "j": P.WOOD[2],                              # sword hilt / cane
}

HEAD_DOWN = [
    "................",
    "......oooo......",
    "....oohhhhoo....",
    "...ohhhhhhhHo...",
    "..ohhhhhhhhHHo..",
    "..ohhhhhhhHHHo..",
    ".ohhhhHhhhHHHHo.",
    ".oHHHkHHHHkHHHo.",
    ".oHksssssssskHo.",
    ".okssweSSwessko.",
    ".oksseeSSeessko.",
    "..okrsssssrsko..",
    "...oossmmssoo...",
]

HEAD_UP = [
    "................",
    "......oooo......",
    "....oohhhhoo....",
    "...ohhhhhhhho...",
    "..ohhhhhhhhhho..",
    "..ohhhhhhhhhho..",
    ".ohhHhhhhhhHhho.",
    ".oHhHHhhhhHHhHo.",
    ".oHHHHHhhHHHHHo.",
    ".okHHHHHHHHHHko.",
    ".okkHHHHHHHHkko.",
    "..okkkHHHHkkko..",
    "...ookkkkkkoo...",
]

HEAD_LEFT = [
    "................",
    ".....ooooo......",
    "...oohhhhhoo....",
    "..ohhhhhhhhho...",
    ".ohhhhhhhhhhHo..",
    ".ohhhhhhhhhHHo..",
    "ohhhhhhHHhHHHHo.",
    "oHHHkkHHHHHHHHo.",
    "oHksssssskHHHko.",
    ".osweSsssskHHko.",
    ".oseeSsssskHko..",
    ".osrsssssskko...",
    "..oommssssoo....",
]

# A beard for skins that have one: it lies over the skin of the jaw and chin and leaves the
# mouth showing. Only the faces that look at you get one.
BEARD_DOWN = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    ".....DdddD......",
    ".....dd..dd.....",
]

BEARD_LEFT = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "....dddddD......",
    "......dddD......",
]

BODY_DOWN = [
    ".....oooooo.....",
    "...ooffffffoo...",
    "..ocfFffffFfco..",
    "..ocCcFccccCco..",
    "..osCllggllCso..",
    "..oSqcccccqqyGo.",
    "...oqqqqqqqqLo..",
]

BODY_UP = [
    ".....oooooo.....",
    "...ooffffffoo...",
    "..ocFffffffFco..",
    "..ocCccFFccCco..",
    "..osCccFFccCso..",
    "..oSqCCCCCCqSo..",
    "...oqqqqqqqqo...",
]

BODY_LEFT = [
    ".....ooooo......",
    "....offffffo....",
    "...ocffFFfffo...",
    "...ocCccFFFFo...",
    "...osllglcqo....",
    "..yGcccccqqo....",
    "..oLoqqqqqo.....",
]

# legs: rows 19..22, a few walk phases per facing
LEGS_DOWN = {
    "stand": ["....oppooppo....", "....oppooppo....", "....obboobbo....", "....oBBooBBo...."],
    "stepA": ["....oppooppo....", "....obbooppo....", "....oBBoobbo....", "........oBBo...."],
    "stepB": ["....oppooppo....", "....oppoobbo....", "....obbooBBo....", "....oBBo........"],
}
LEGS_UP = LEGS_DOWN
LEGS_LEFT = {
    "stand": [".....opppo......", ".....opppo......", ".....obbbo......", "....oBBBBo......"],
    "stepA": ["....oppppo......", "...oppoopo......", "..obbo.obbo.....", "..oBBo.oBBo....."],
    "stepB": [".....opppo......", ".....oppPo......", ".....obbbo......", ".....oBBBo......"],
}
LEGS_UP = LEGS_DOWN
LEGS_LEFT = {
    "stand": ["....oppppo......", "....opppPo......", "....obbbbo......", "...oBBBBBo......"],
    "stepA": ["....oppppo......", "...opp.opPo.....", "..obbo..obbo....", "..oBBo..oBBo...."],
    "stepB": ["....oppppo......", ".....oppPo......", ".....obbbo......", "....oBBBBo......"],
}

WALK_CYCLE = ["stepA", "stand", "stepB", "stand"]

# --- idle moments: only ever seen from the front ---

# eyes shut, for blinking off to sleep
HEAD_SHUT = HEAD_DOWN[:9] + [
    ".okssssSSssssko.",
    ".okszzsSSszzsko.",
    "..okrsssssrsko..",
    "...oossmmssoo...",
]

HEAD_YAWN = HEAD_DOWN[:9] + [
    ".okssssSSssssko.",
    ".okszzsSSszzsko.",
    "..okrssMMsrsko..",
    "...oosMMMMsoo...",
]

# both arms up in a stretch, in front of everything
ARMS_UP = [
    ".oo..........oo.",
    "osso........osso",
    "osSo........oSso",
    "occo........occo",
    "oCco........ocCo",
    ".oCco......ocCo.",
    ".oCCo......oCCo.",
    "..oCCo....oCCo..",
]

BODY_STRETCH = [
    ".....oooooo.....",
    "...ooffffffoo...",
    "..ocfFffffFfco..",
    "..ocCcFccccCco..",
    "...oCllggllCo...",
    "...oqcccccqqyGo.",
    "...oqqqqqqqqLo..",
]

# sitting on the ground with the legs folded in front
LEGS_SAT = [
    "...oppppppppo...",
    "..obbpPPPPpbbo..",
    "..oBBooooooBBo..",
]


def _draw(rows, oy=0, ox=0):
    """Splits one grid into the layers."""
    layers = {name: Pix(W, H) for name in LAYERS}
    for y, line in enumerate(rows):
        for x, ch in enumerate(line):
            if ch == "." or ch == " ":
                continue
            layer = LAYER_OF.get(ch, "body")
            layers[layer].set(ox + x, oy + y, COLORS[ch])
    return layers


def _merge(into, other):
    # inside the body group a later pixel replaces an earlier one, whichever part it is
    for k in BODY_GROUP:
        src = other[k].p
        for y in range(H):
            for x in range(W):
                if src[x, y][3]:
                    for j in BODY_GROUP:
                        if j != k:
                            into[j].p[x, y] = (0, 0, 0, 0)
    for k in into:
        into[k].paste(other[k], 0, 0)


def flat_body(layers):
    """The body group back in its painted colours, as one image (what "body" used to be)."""
    from PIL import Image
    out = layers["body"].img.copy()
    px_ = out.load()
    for k in BODY_GROUP[1:]:
        back = {COLORS[ch][:3]: PAINTED[ch] for ch, layer in LAYER_OF.items() if layer == k}
        src = layers[k].p
        for y in range(H):
            for x in range(W):
                c = src[x, y]
                if c[3]:
                    px_[x, y] = back[c[:3]]
    return out


def compose(head, body, legs, bob=0, head_dx=0, extra=None, beard=None, front=None):
    out = {name: Pix(W, H) for name in LAYERS}
    # legs first, body over the hips, head on top
    _merge(out, _draw(legs, oy=19))
    _merge(out, _draw(body, oy=12 + bob))
    _merge(out, _draw(head, oy=bob, ox=head_dx))
    if beard:
        out["beard"].paste(_draw(beard, oy=bob, ox=head_dx)["beard"], 0, 0)
    if extra:
        for rows, ox, oy in extra:
            _merge(out, _draw(rows, oy=oy, ox=ox))
    if front:
        lay_over(out, *front)
    return out


def lay_over(out, rows, oy):
    """Puts something in front of everything else, whichever layers either of them uses."""
    top = _draw(rows, oy=oy)
    for y in range(H):
        for x in range(W):
            if any(top[k].p[x, y][3] for k in top):
                for k in out:
                    out[k].p[x, y] = top[k].p[x, y]


def seated(head, body, drop):
    """Down on the ground: the body four pixels lower, the head as far as it has drooped, legs in front."""
    out = {name: Pix(W, H) for name in LAYERS}
    _merge(out, _draw(body, oy=16))
    lay_over(out, head, drop)
    out["beard"].paste(_draw(BEARD_DOWN, oy=drop)["beard"], 0, 0)
    lay_over(out, LEGS_SAT, 20)
    return out


# small arm/sword overlays for the attack poses
SWORD_DOWN = [
    "..x.",
    ".xX.",
    ".xX.",
    "ojjo",
]
SWORD_SIDE = [
    "xxxxxjo",
    "XXXXXjo",
]
SWORD_UP = [
    "ojjo",
    ".Xx.",
    ".Xx.",
    "..x.",
]


def frames():
    """Returns {name: (layers dict, ox, oy)} for every hero frame."""
    out = {}
    dirs = {
        "d": (HEAD_DOWN, BODY_DOWN, LEGS_DOWN, BEARD_DOWN),
        "u": (HEAD_UP, BODY_UP, LEGS_UP, None),
        "l": (HEAD_LEFT, BODY_LEFT, LEGS_LEFT, BEARD_LEFT),
    }
    for d, (head, body, legs, beard) in dirs.items():
        # idle: a gentle two-frame breath
        out["idle%s0" % d] = compose(head, body, legs["stand"], bob=0, beard=beard)
        out["idle%s1" % d] = compose(head, body, legs["stand"], bob=1, beard=beard)
        for i, phase in enumerate(WALK_CYCLE):
            bob = 1 if phase == "stand" else 0
            out["walk%s%d" % (d, i)] = compose(head, body, legs[phase], bob=bob, beard=beard)
        # attack: wind-up, strike, follow-through
        if d == "d":
            extra = [([(SWORD_DOWN)], 0, 0)]
            out["atk%s0" % d] = compose(head, body, legs["stand"], bob=1, beard=beard)
            out["atk%s1" % d] = compose(head, body, legs["stepA"], bob=0, extra=[(SWORD_DOWN, 11, 17)], beard=beard)
            out["atk%s2" % d] = compose(head, body, legs["stand"], bob=0, extra=[(SWORD_DOWN, 10, 18)], beard=beard)
        elif d == "u":
            out["atk%s0" % d] = compose(head, body, legs["stand"], bob=1, beard=beard)
            out["atk%s1" % d] = compose(head, body, legs["stepA"], bob=0, extra=[(SWORD_UP, 2, 9)], beard=beard)
            out["atk%s2" % d] = compose(head, body, legs["stand"], bob=0, extra=[(SWORD_UP, 3, 10)], beard=beard)
        else:
            out["atk%s0" % d] = compose(head, body, legs["stand"], bob=1, beard=beard)
            out["atk%s1" % d] = compose(head, body, legs["stepA"], bob=0, extra=[(SWORD_SIDE, -3, 16)], beard=beard)
            out["atk%s2" % d] = compose(head, body, legs["stand"], bob=0, extra=[(SWORD_SIDE, -2, 17)], beard=beard)
        # hurt: knocked back a pixel with squinted eyes handled by the flash
        out["hurt%s0" % d] = compose(head, body, legs["stand"], bob=1, head_dx=1 if d != "l" else -1, beard=beard)
        # roll: squashed, legs tucked
        out["roll%s0" % d] = compose(head, body, legs["stepA"], bob=2, beard=beard)
        out["roll%s1" % d] = compose(head, body, legs["stepB"], bob=3, beard=beard)
    down = dirs["d"]
    # a long stretch and a yawn
    out["yawnd0"] = compose(HEAD_SHUT, down[1], down[2]["stand"], bob=0, beard=BEARD_DOWN)
    out["yawnd1"] = compose(HEAD_YAWN, BODY_STRETCH, down[2]["stand"], bob=-1, beard=BEARD_DOWN, front=(ARMS_UP, 5))
    # sat on the ground: awake, then nodding off
    for name, head, drop in (("sitd0", down[0], 4), ("sitd1", down[0], 5), ("dozed0", HEAD_SHUT, 5), ("dozed1", HEAD_SHUT, 6)):
        out[name] = seated(head, down[1], drop)
    # mirror left into right
    for name in list(out):
        if name[-2] == "l":
            mirrored = {k: v.flipped() for k, v in out[name].items()}
            out[name[:-2] + "r" + name[-1]] = mirrored
    return out


def build(sprites, meta):
    for name, layers in frames().items():
        for layer, pix in layers.items():
            sprites["hero.%s.%s" % (layer, name)] = (pix.img, ANCHOR[0], ANCHOR[1])
        # silhouette for the hit flash uses the union of all layers
        union = Pix(W, H)
        for pix in layers.values():
            union.paste(pix, 0, 0)
        from px import silhouette
        sprites["hero.flash.%s" % name] = (silhouette(union.img), ANCHOR[0], ANCHOR[1])


def preview(path, tints=None):
    """Renders a tinted preview sheet for checking the art by eye."""
    from PIL import Image
    tints = tints or dict(DEFAULT_TINT, skin=rgba("f2c9a5"), hair=rgba("8a4f2d"), cloak=rgba("3b7fbf"), body=None)
    fr = frames()
    names = sorted(fr)
    cols = 12
    rows = (len(names) + cols - 1) // cols
    sheet = Image.new("RGBA", (cols * (W + 2), rows * (H + 2)), (60, 90, 70, 255))
    for i, name in enumerate(names):
        layers = fr[name]
        cell = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        for layer in ("skin", "cloak", "hair") + BODY_GROUP:
            img = layers[layer].img.copy()
            t = tints.get(layer)
            if t:
                px_ = img.load()
                for y in range(H):
                    for x in range(W):
                        c = px_[x, y]
                        if c[3]:
                            px_[x, y] = (c[0] * t[0] // 255, c[1] * t[1] // 255, c[2] * t[2] // 255, c[3])
            cell.alpha_composite(img)
        sheet.alpha_composite(cell, ((i % cols) * (W + 2) + 1, (i // cols) * (H + 2) + 1))
    sheet = sheet.resize((sheet.size[0] * 6, sheet.size[1] * 6), Image.NEAREST)
    sheet.save(path)
    return names


if __name__ == "__main__":
    print(preview("/tmp/hero_preview.png"))
