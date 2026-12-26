"""Everyone you meet: small world sprites built on the hero's body, and 40x40 talking portraits."""
import math

from PIL import Image

from px import Pix, rgba, mix, darker, lighter, hash2, smooth_noise, silhouette
import palette as P
import hero as H

INK = P.INK
MOODS = ("neutral", "happy", "sad", "angry", "surprised", "worried")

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
    "townsfolk_a": dict(skin="tan", hair=rgba("4a3424"), clothes=rgba("b25a17"), legs=rgba("3a2a24"), extra=["cap"], hairstyle="short"),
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


# --- the body of anyone who isn't the hero: a plain coat, no scarf, no lantern in the hand ---

FOLK_DOWN = [
    ".....oooooo.....",
    "...ooccccccoo...",
    "..occccccccCCo..",
    "..ocCccccccCco..",
    "..osCllggllCso..",
    "..oSqccccCCqSo..",
    "...oqqqqqqqqo...",
]
FOLK_UP = [
    ".....oooooo.....",
    "...ooccccccoo...",
    "..occccccccCCo..",
    "..ocCccccccCco..",
    "..osCllllllCso..",
    "..oSqCCCCCCqSo..",
    "...oqqqqqqqqo...",
]
FOLK_LEFT = [
    ".....ooooo......",
    "....occcccco....",
    "...occccccCCo...",
    "...ocCccccCqo...",
    "...osllglcqqo...",
    "...oScccccqqo...",
    "....oqqqqqqo....",
]

# a head without hair is smaller, has a shine on top and ears you can see
BALD_DOWN = [
    "................",
    "................",
    ".....oooooo.....",
    "...oossssssoo...",
    "..osswwssssSSo..",
    "..oswsssssssSo..",
    "..osssssssssSo..",
    "..osssssssssSo..",
    ".ooSssssssssSoo.",
    ".oSsswessweSsSo.",
    ".oSsseesseeSsSo.",
    "..oorsssssrsoo..",
    "...oossmmssoo...",
]
BALD_UP = [
    "................",
    "................",
    ".....oooooo.....",
    "...oossssssoo...",
    "..osssssssssSo..",
    "..osssssssssSo..",
    "..osssssssssSo..",
    "..ossssssssSSo..",
    ".oosssssssSSSoo.",
    ".oSSssssssSSSSo.",
    ".oSSSsssSSSSSSo.",
    "..ooSSSSSSSSoo..",
    "...ooSSSSSSoo...",
]
BALD_LEFT = [
    "................",
    "................",
    "....oooooo......",
    "..oosssssSoo....",
    "..oswwsssssSo...",
    ".osswssssssSSo..",
    ".osssssssssSSo..",
    ".osssssssssSSo..",
    ".osssssssSsSSo..",
    ".osweSsssSSsSo..",
    ".oseeSssssSSSo..",
    ".osrsssssssSo...",
    "..oommssssoo....",
]

# frame -> (how the legs stand, how far the body has sunk): two breaths, then four steps
POSES = {"0": ("stand", 0), "1": ("stand", 1), "2": ("stepA", 0), "3": ("stand", 1), "4": ("stepB", 0), "5": ("stand", 1)}


class Folk(Pix):
    """A villager being dressed. Hats and beards are drawn in the coordinates of the 16x24 hero body,
    but there is room above and beside it, and everything follows the body when it breathes."""

    LEFT, TOP = 2, 5

    def __init__(self, body, bob):
        Pix.__init__(self, 16 + 2 * self.LEFT, 24 + self.TOP)
        self.img.paste(body, (self.LEFT, self.TOP))
        self.p = self.img.load()
        self.bob = bob

    def set(self, x, y, c):
        Pix.set(self, x + self.LEFT, y + self.TOP + self.bob, c)

    def get(self, x, y):
        return Pix.get(self, x + self.LEFT, y + self.TOP + self.bob)

    def edge(self, c):
        """The body brings its own outline; this one only goes around what was put on afterwards."""
        near = ((1, 0), (-1, 0), (0, 1), (0, -1))
        solid = {(x, y) for x in range(self.w) for y in range(self.h) if self.p[x, y][3]}
        worn = {q for q in solid if self.p[q][:3] != c[:3]}
        for x in range(self.w):
            for y in range(self.h):
                if (x, y) not in solid and any((x + dx, y + dy) in worn for dx, dy in near):
                    self.p[x, y] = c

    def without_rows(self, rows):
        """Shorter by a few rows of the body, the feet still on the ground."""
        out = Folk(Image.new("RGBA", (16, 24), (0, 0, 0, 0)), self.bob)
        gone = {self.TOP + y + (self.bob if y < 19 else 0) for y in rows}
        keep = [y for y in range(self.h) if y not in gone]
        for ny, y in enumerate(keep):
            for x in range(self.w):
                out.p[x, ny + len(gone)] = self.p[x, y]
        return out


def folk(look, d, pose):
    """One villager in one pose, dressed except for hats and the like."""
    head, body, legs = {"d": (H.HEAD_DOWN, FOLK_DOWN, H.LEGS_DOWN), "u": (H.HEAD_UP, FOLK_UP, H.LEGS_UP)}.get(
        d, (H.HEAD_LEFT, FOLK_LEFT, H.LEGS_LEFT))
    if look.get("hairstyle") == "bald":
        head = {"d": BALD_DOWN, "u": BALD_UP}.get(d, BALD_LEFT)
    stance, bob = POSES[pose]
    layers = H.compose(head, body, legs[stance], bob=bob)
    if d == "r":
        layers = {k: v.flipped() for k, v in layers.items()}
    return Folk(flatten(layers, look), bob)


def flatten(layers, look):
    """Turns hero layers into one coloured image for this NPC."""
    skin = SKIN[look["skin"]]
    out = Image.new("RGBA", (H.W, H.H), (0, 0, 0, 0))
    out.alpha_composite(tint(layers["skin"].img, skin))
    out.alpha_composite(tint(layers["cloak"].img, look["clothes"]))
    # a hood hides whatever hair is under it
    cover = mix(look["clothes"], (20, 14, 30, 255), 0.12) if "hood" in look.get("extra", []) else look["hair"]
    out.alpha_composite(tint(layers["hair"].img, cover))
    body = H.flat_body(layers)
    bp = body.load()
    legs = look.get("legs", P.WOOD[1])
    for y in range(H.H):
        for x in range(H.W):
            c = bp[x, y]
            if c[3] and c[:3] == H.PAINTED["p"][:3]:
                bp[x, y] = legs
            elif c[3] and c[:3] == H.PAINTED["P"][:3]:
                bp[x, y] = darker(legs, 0.25)
    out.alpha_composite(body)
    return out


def _pix(img):
    p = Pix(img.size[0], img.size[1])
    p.img = img
    p.p = img.load()
    return p


def accessories(p, look, d):
    """Hats, beards and the rest, drawn over someone facing d."""
    ex = look.get("extra", [])
    side = d in ("l", "r")
    flip = d == "r"

    def put(x, y, c):
        p.set(15 - x if flip else x, y, c)

    def hline(x0, x1, y, c):
        for x in range(x0, x1 + 1):
            put(x, y, c)

    hair = look["hair"]
    style = look.get("hairstyle")
    if style == "long":
        low = darker(hair, 0.22)
        if d == "u":
            for y in range(11, 17):
                hline(4 if y < 15 else 5, 11 if y < 15 else 10, y, hair if y < 14 else low)
        elif side:
            for y in range(10, 16):
                hline(9, 12 if y < 14 else 11, y, hair if y < 13 else low)
        else:
            for y in range(10, 15):
                put(2, y, hair if y < 13 else low)
                put(3, y, low)
                put(12, y, low)
                put(13, y, hair if y < 13 else low)
    elif style == "bun" and "nightcap" not in ex:
        x = 9 if side else 7
        for (dx, dy) in ((0, 0), (1, 0), (-1, 1), (0, 1), (1, 1), (2, 1)):
            put(x + dx, dy - 1, hair if dy == 0 or dx < 1 else darker(hair, 0.2))
    elif style == "spiky" and not any(h in ex for h in ("cap", "helmet", "tophat")):
        for (x, y) in ((4, 1), (4, 2), (7, 0), (8, 0), (7, 1), (8, 1), (11, 1), (11, 2), (12, 2)):
            put(x, y, hair if x < 9 else darker(hair, 0.15))
    if "tophat" in ex:
        for y in range(-3, 2):
            hline(5, 10, y + 1, INK if y in (-3,) else rgba("2a2440"))
        hline(3, 12, 2, INK)
        hline(5, 10, 1, P.RED[2])
    if "helmet" in ex:
        hline(4, 11, 1, P.STONE[4])
        hline(3, 12, 2, P.STONE[3])
        hline(3, 12, 3, P.STONE[2])
        put(7, 0, P.STONE[4])
        put(8, 0, P.STONE[4])
    if "hardhat" in ex:
        hline(4, 11, 1, P.GOLD[3])
        hline(3, 12, 2, P.GOLD[2])
        put(8, 1, P.LANTERN[5])
    if "crown" in ex:
        hline(4, 11, 2, P.GOLD[3])
        for x in (4, 7, 11):
            put(x, 1, P.GOLD[4])
        put(7, 1, P.RED[3])
    if "strawhat" in ex:
        hline(2, 13, 3, P.SAND[2])
        hline(4, 11, 2, P.SAND[3])
        hline(5, 10, 1, P.SAND[3])
        hline(4, 11, 3, P.RED[3])
    if "cap" in ex:
        hline(4, 11, 2, look["clothes"])
        hline(4, 11, 3, darker(look["clothes"], 0.2))
        if not side or not flip:
            hline(9 if side else 5, 13 if side else 10, 4, darker(look["clothes"], 0.35))
    if "chef" in ex:
        for y in range(0, 4):
            hline(4, 11, y, P.WHITE if y else P.SILK[3])
    if "winterhat" in ex:
        hline(4, 11, 2, P.RED[3])
        hline(4, 11, 3, P.WHITE)
        put(8, 0, P.WHITE)
        put(8, 1, P.RED[3])
    if "hood" in ex and d != "u":
        brim = lighter(look["clothes"], 0.12)
        shade = darker(look["clothes"], 0.45)
        if side:
            for y in range(3, 11):
                put(4 if y < 5 else 2 if y < 7 else 1, y, brim) if y < 8 else None
            hline(2, 7, 7, shade)
        else:
            hline(4, 11, 6, brim)
            hline(4, 11, 7, shade)
            for y in range(8, 11):
                put(3, y, brim)
                put(12, y, brim)
    if "horns" in ex:
        put(3, 1, P.BONE[4])
        put(2, 0, P.BONE[4])
        put(12, 1, P.BONE[4])
        put(13, 0, P.BONE[4])
    if "leafcrown" in ex:
        for x in range(4, 12, 2):
            put(x, 2, P.LEAF[4])
    if "ears" in ex:
        green = SKIN["green"]
        if side:
            for (x, y) in ((8, 8), (9, 8), (9, 7), (10, 7), (11, 6), (10, 8)):
                put(x, y, darker(green, 0.15) if y == 8 else lighter(green, 0.1))
        else:
            for (x, y) in ((0, 8), (-1, 7), (0, 7), (1, 9), (15, 8), (16, 7), (15, 7), (14, 9)):
                put(x, y, green if y < 9 else darker(green, 0.15))
    if d == "u":
        return
    if "beard" in ex or "beard_long" in ex or "beard_short" in ex:
        n = 5 if "beard_long" in ex else 3 if "beard" in ex else 2
        for y in range(10, 10 + n):
            x0 = 5 if not side else 2
            x1 = 10 if not side else 6
            hline(x0 + (y - 10) // 2, x1 - (y - 10) // 2, y, hair)
    if "moustache" in ex:
        hline(5 if not side else 2, 10 if not side else 5, 10, hair)
    if "glasses" in ex:
        if side:
            put(2, 9, INK)
            put(3, 9, INK)
        else:
            hline(4, 6, 9, INK)
            hline(9, 11, 9, INK)
    if "blindfold" in ex:
        hline(2, 13, 9, P.VIOLET[4])
    if "warpaint" in ex and not side:
        put(5, 10, P.RED[3])
        put(10, 10, P.RED[3])
    if "freckles" in ex and not side:
        put(5, 10, darker(SKIN[look["skin"]], 0.2))
        put(10, 10, darker(SKIN[look["skin"]], 0.2))
    if "apron" in ex:
        for y in range(15, 20):
            hline(5, 10, y, P.SILK[4] if y > 15 else P.SILK[3])
    if "apron_leather" in ex:
        for y in range(14, 21):
            hline(5, 10, y, P.WOOD[2])
    if "chain" in ex and not side:
        for x in range(5, 11):
            put(x, 14 + abs(x - 7.5) // 2, P.GOLD[3])
    if "satchel" in ex:
        put(12, 16, P.WOOD[2])
        put(12, 17, P.WOOD[2])
        put(11, 16, P.WOOD[3])
        put(4, 14, P.WOOD[1])
    if "fur" in ex:
        hline(3, 12, 12, P.BONE[3])
        hline(3, 12, 13, P.BONE[2])
    if "scarf" in ex:
        hline(4, 11, 12, P.RED[3])
        put(10, 13, P.RED[2])
    if "cane" in ex:
        for y in range(13, 23):
            put(13, y, P.WOOD[2])
        put(12, 13, P.WOOD[2])
    if "lantern_staff" in ex:
        for y in range(4, 23):
            put(14, y, P.WOOD[1])
        put(13, 4, P.GOLD[2])
        put(14, 3, P.LANTERN[5])
        put(15, 4, P.GOLD[2])
    if "bow" in ex:
        for y in range(10, 20):
            put(1, y, P.WOOD[2])
        put(2, 10, P.WOOD[2])
        put(2, 19, P.WOOD[2])
    if "stars" in ex:
        put(5, 15, P.LANTERN[5])
        put(10, 18, P.LANTERN[5])
    if "braids" in ex:
        put(3, 9, hair)
        put(3, 10, hair)
        put(12, 9, hair)
        put(12, 10, hair)


def dressed(look, d, pose, more=None):
    """A finished villager. more(p, look, d) puts on what only a few people wear."""
    p = folk(look, d, pose)
    accessories(p, look, d)
    if more:
        more(p, look, d)
    p.edge(INK)
    if look.get("dwarf"):
        # broad and short
        p = p.without_rows((13, 15, 17, 19))
    if look.get("small"):
        p = p.without_rows((14, 16, 18))
    if look.get("ghost"):
        p = ghostify(p, pose)
    return p


def ghostify(p, frame):
    px = p.p
    for y in range(p.h):
        for x in range(p.w):
            c = px[x, y]
            if c[3]:
                a = 170 if y < 23 else max(0, 170 - (y - 23) * 40)
                px[x, y] = (c[0], c[1], c[2], a)
    return p


def human_frames(look, more=None):
    return {d + pose: dressed(look, d, pose, more) for d in "dulr" for pose in POSES}


# --- special folk -----------------------------------------------------------------------

def special_frames(nid):
    if nid == "gizzle":
        return {d + pose: special(nid, d, pose) for d in "dulr" for pose in POSES}
    return {d + str(f): special(nid, d, f) for d in "dulr" for f in (0, 1)}


def special(nid, d, f):
    p = Pix(16, 24)
    if nid == "pip":
        cy = 14 - f
        p.ellipse(8, cy, 5, 5, P.LANTERN[3])
        p.ellipse(8, cy, 3.5, 3.5, P.LANTERN[4])
        p.ellipse(7, cy - 1, 2, 2, P.LANTERN[5])
        if d != "u":
            ex = 0 if d == "d" else (-2 if d == "l" else 2)
            p.set(6 + ex, cy, INK)
            p.set(10 + ex, cy, INK)
        p.set(8, cy - 6, P.LANTERN[5])
        p.outline(rgba("7a3410"))
        return p
    if nid == "burlap":
        p.vline(8, 12, 23, P.WOOD[2])
        p.hline(1, 14, 13, P.WOOD[2])
        p.rect(4, 11, 8, 8, P.RED[2])
        p.hline(4, 11, 14, P.RED[1])
        p.ellipse(8, 7, 4.5, 4, P.SAND[3])
        if d != "u":
            p.set(6, 6, INK)
            p.set(10, 6, INK)
            p.hline(6, 10, 9, P.WOOD[1])
        p.hline(2, 13, 3 - 0, P.SAND[2])
        p.hline(4, 11, 2, P.SAND[3])
        p.hline(5, 10, 1, P.SAND[3])
        for i in range(3):
            p.set(1 + i * 6, 14 + f, P.SAND[3])
        p.outline(INK)
        return p
    if nid == "grandmother":
        # a kind face in the bark, seen at the foot of the great oak
        p.rect(2, 4, 12, 18, P.WOOD[2])
        for y in range(4, 22, 3):
            p.hline(2, 13, y, P.WOOD[1])
        p.ellipse(5, 10, 2, 2, INK)
        p.ellipse(11, 10, 2, 2, INK)
        p.set(5, 9 + f, P.LANTERN[4])
        p.set(11, 9 + f, P.LANTERN[4])
        p.hline(6, 10, 16, INK)
        p.hline(5, 11, 3, P.MOSS[3])
        p.outline(INK)
        return p
    if nid == "nix":
        # a small spider-girl: dark hair, little extra eyes, six skinny legs
        p.ellipse(8, 7, 4.5, 4.5, rgba("d8c0ef"))
        p.ellipse(8, 5, 5, 3.5, P.VIOLET[1])
        if d != "u":
            p.set(6, 8, INK)
            p.set(10, 8, INK)
            p.set(7, 6, P.RED[3])
            p.set(9, 6, P.RED[3])
        p.ellipse(8, 15, 4, 4, P.VIOLET[2])
        for i in range(3):
            y = 13 + i * 2
            p.line(5, y, 1, y + 3 + (f if i == 1 else 0), INK)
            p.line(11, y, 15, y + 3 + (f if i == 1 else 0), INK)
        p.rect(6, 18, 4, 5, P.VIOLET[1])
        p.outline(INK)
        return p
    if nid == "vey":
        p = Pix(32, 28)
        p.ellipse(16, 18, 10, 7, P.VIOLET[1])
        p.ellipse(16, 10, 6, 5, P.VIOLET[2])
        if d != "u":
            for (x, y) in ((13, 9), (19, 9), (14, 11), (18, 11), (12, 7), (20, 7)):
                p.set(x, y, P.RED[4])
        for i in range(4):
            y = 14 + i * 3
            p.line(8, y, 1, y + 5 - f, INK)
            p.line(24, y, 31, y + 5 - f, INK)
        p.set(16, 24, P.SILK[4])
        p.outline(INK)
        return p
    if nid == "gizzle":
        look = dict(skin="green", hair=rgba("2a1a16"), clothes=rgba("a2683e"), legs=rgba("3a2422"), extra=["glasses", "ears"],
                    hairstyle="bald", small=True)
        return dressed(look, d, str(f))
    if nid == "marigold":
        p.ellipse(8, 15, 7, 7, P.GRASS[3])
        p.ellipse(8, 17, 5, 4, P.SAND[4])
        p.ellipse(8, 8, 6, 4.5, P.GRASS[4])
        if d != "u":
            p.ellipse(5, 5, 2, 2, P.WHITE)
            p.ellipse(11, 5, 2, 2, P.WHITE)
            p.set(5, 5, INK)
            p.set(11, 5, INK)
            p.hline(5, 11, 10, P.GRASS[1])
        p.rect(4, 13, 8, 6, P.PINK[4])
        p.rect(4, 21, 3, 2, P.GRASS[2])
        p.rect(9, 21, 3, 2, P.GRASS[2])
        p.outline(INK)
        return p.shifted(0, -f) if f else p
    if nid == "coil":
        cl = rgba("3a3444")
        for y in range(3, 23):
            hw = 3 + y // 5
            p.hline(8 - hw, 8 + hw, y, cl if y > 4 else darker(cl, 0.2))
        p.ellipse(8, 7, 3, 3, INK)
        p.set(7, 7, P.LANTERN[4])
        p.set(9, 7, P.LANTERN[4])
        for y in range(1, 23):
            p.set(14, y, P.WOOD[1])
        p.set(14, 0, P.LANTERN[5])
        p.set(13, 1, P.GOLD[2])
        p.set(15, 1, P.GOLD[2])
        p.outline(INK)
        return p
    if nid == "lumen":
        cy = 12 - f
        for r, c in ((6, rgba("8db5f0", 90)), (4, P.CRYSTAL[3]), (2.5, P.CRYSTAL[4])):
            p.ellipse(8, cy, r, r * 1.2, c)
        p.set(8, cy - 1, P.WHITE)
        if d != "u":
            p.set(6, cy, INK)
            p.set(10, cy, INK)
        return p
    raise KeyError(nid)


# --- portraits -------------------------------------------------------------------------

PW = 40


def face_parts(p, cx, cy, mood, skin, eye=INK, wide=1.0, lashes=False):
    """Eyes, brows and mouth for a mood. Faces are drawn simple and readable at 1x."""
    lx, rx = cx - 5, cx + 4
    ey = cy
    brow = darker(skin, 0.45)
    if mood == "happy":
        for x in (lx, rx):
            p.set(x - 1, ey, eye)
            p.set(x, ey - 1, eye)
            p.set(x + 1, ey - 1, eye)
            p.set(x + 2, ey, eye)
    elif mood == "surprised":
        for x in (lx, rx):
            p.rect(x - 1, ey - 2, 3, 4, P.WHITE)
            p.rect(x, ey - 1, 2, 2, eye)
    else:
        for x in (lx, rx):
            p.rect(x, ey - 1, 2, 3 if mood != "angry" else 2, eye)
            p.set(x, ey - 1, P.WHITE)
    # brows
    if mood == "angry":
        p.line(lx - 2, ey - 4, lx + 2, ey - 2, brow)
        p.line(rx + 3, ey - 4, rx - 1, ey - 2, brow)
    elif mood in ("sad", "worried"):
        p.line(lx - 2, ey - 2, lx + 2, ey - 4, brow)
        p.line(rx + 3, ey - 2, rx - 1, ey - 4, brow)
    elif mood == "surprised":
        p.hline(lx - 1, lx + 2, ey - 5, brow)
        p.hline(rx - 1, rx + 2, ey - 5, brow)
    else:
        p.hline(lx - 1, lx + 2, ey - 3, brow)
        p.hline(rx - 1, rx + 2, ey - 3, brow)
    if lashes:
        p.set(lx - 2, ey - 1, eye)
        p.set(rx + 3, ey - 1, eye)
    # cheeks
    if mood == "happy":
        p.set(lx - 2, ey + 3, P.PINK[3])
        p.set(rx + 3, ey + 3, P.PINK[3])
    # mouth
    my = cy + 7
    mc = darker(skin, 0.55)
    if mood == "happy":
        p.hline(cx - 3, cx + 2, my, mc)
        p.set(cx - 4, my - 1, mc)
        p.set(cx + 3, my - 1, mc)
        p.hline(cx - 2, cx + 1, my + 1, P.RED[2])
    elif mood == "sad":
        p.hline(cx - 2, cx + 1, my, mc)
        p.set(cx - 3, my + 1, mc)
        p.set(cx + 2, my + 1, mc)
    elif mood == "angry":
        p.rect(cx - 3, my, 6, 2, mc)
        p.hline(cx - 2, cx + 1, my, P.WHITE)
    elif mood == "surprised":
        p.ellipse(cx - 0.5, my + 1, 2, 2.2, mc)
    elif mood == "worried":
        p.set(cx - 3, my + 1, mc)
        p.set(cx - 2, my, mc)
        p.set(cx - 1, my + 1, mc)
        p.set(cx, my, mc)
        p.set(cx + 1, my + 1, mc)
    else:
        p.hline(cx - 2, cx + 1, my, mc)


def portrait_human(look, mood):
    p = Pix(PW, PW)
    skin = SKIN[look["skin"]]
    hair = look["hair"]
    clothes = look["clothes"]
    ex = look.get("extra", [])
    cx, cy = 20, 18
    old = look.get("age", 0)
    # shoulders
    for y in range(31, 40):
        hw = 13 + (y - 31)
        p.hline(cx - hw, cx + hw, y, clothes if y > 32 else lighter(clothes, 0.1))
    p.rect(cx - 3, 27, 6, 5, darker(skin, 0.12))
    hs = look.get("hairstyle")
    if hs in ("long",) or "hood" in ex:
        back = darker(clothes, 0.2) if "hood" in ex else darker(hair, 0.1)
        p.ellipse(cx, cy + 3, 12, 14, back)
    # head
    p.ellipse(cx, cy + 1, 9.5, 11, skin)
    for y in range(cy - 9, cy + 12):
        for x in range(cx + 4, cx + 10):
            if p.get(x, y)[:3] == skin[:3]:
                p.set(x, y, darker(skin, 0.1))
    p.set(cx - 10, cy + 2, skin)
    p.set(cx + 10, cy + 2, darker(skin, 0.1))
    # hair
    if hs == "bald":
        p.ellipse(cx - 3, cy - 7, 3, 1.5, lighter(skin, 0.15))
    elif hs != "hood":
        p.ellipse(cx, cy - 6, 10.5, 6, hair)
        p.ellipse(cx - 2, cy - 8, 6, 3, lighter(hair, 0.15))
        for x in range(cx - 9, cx + 10, 3):
            p.set(x, cy - 1, hair)
            p.set(x + 1, cy - 2, hair)
        if hs == "bun":
            p.ellipse(cx, cy - 13, 4, 3, hair)
        if hs == "spiky":
            for x in range(cx - 8, cx + 9, 4):
                p.line(x, cy - 9, x + 2, cy - 14, hair)
        if hs == "long":
            p.rect(cx - 11, cy - 4, 3, 16, hair)
            p.rect(cx + 9, cy - 4, 3, 16, darker(hair, 0.1))
    if "hood" in ex:
        hood = darker(clothes, 0.1)
        for y in range(cy - 14, cy + 2):
            for x in range(cx - 13, cx + 14):
                d = ((x - cx) / 13) ** 2 + ((y - cy + 2) / 13) ** 2
                inner = ((x - cx) / 9.5) ** 2 + ((y - cy - 1) / 10.5) ** 2
                if d <= 1 and inner > 1:
                    p.set(x, y, hood)
    face_parts(p, cx, cy + 1, mood, skin, lashes=look.get("skin") in ("fair", "pale") and hs in ("bun", "long"))
    if old:
        p.line(cx - 8, cy + 4, cx - 6, cy + 6, darker(skin, 0.2))
        p.line(cx + 7, cy + 4, cx + 5, cy + 6, darker(skin, 0.2))
    # extras on top
    if "beard" in ex or "beard_long" in ex or "beard_short" in ex:
        n = 9 if "beard_long" in ex else 5 if "beard" in ex else 3
        for y in range(cy + 5, cy + 6 + n):
            hw = 8 - max(0, y - (cy + 6 + n - 4)) * 2
            for x in range(cx - hw, cx + hw):
                if not (y in (cy + 8, cy + 9) and abs(x - cx) < 3 and mood in ("happy", "surprised", "angry")):
                    p.set(x, y, hair if (x + y) % 5 else darker(hair, 0.15))
    if "moustache" in ex:
        p.hline(cx - 5, cx + 4, cy + 6, hair)
        p.set(cx - 6, cy + 7, hair)
        p.set(cx + 5, cy + 7, hair)
    if "glasses" in ex:
        for x0 in (cx - 7, cx + 2):
            p.rect(x0, cy - 1, 6, 1, INK)
            p.rect(x0, cy + 3, 6, 1, INK)
            p.rect(x0, cy - 1, 1, 5, INK)
            p.rect(x0 + 5, cy - 1, 1, 5, INK)
        p.hline(cx - 1, cx + 1, cy, INK)
    if "blindfold" in ex:
        p.rect(cx - 10, cy - 1, 21, 4, P.VIOLET[3])
        p.hline(cx - 10, cx + 10, cy - 1, P.VIOLET[4])
        p.set(cx + 2, cy, P.LANTERN[5])
    if "warpaint" in ex:
        p.rect(cx - 8, cy + 2, 3, 1, P.RED[3])
        p.rect(cx + 6, cy + 2, 3, 1, P.RED[3])
    if "freckles" in ex:
        for (x, y) in ((cx - 7, cy + 3), (cx - 5, cy + 4), (cx + 5, cy + 3), (cx + 7, cy + 4)):
            p.set(x, y, darker(skin, 0.25))
    if "tophat" in ex:
        p.rect(cx - 7, cy - 22, 14, 12, rgba("2a2440"))
        p.rect(cx - 7, cy - 13, 14, 2, P.RED[2])
        p.rect(cx - 12, cy - 11, 24, 2, rgba("2a2440"))
    if "helmet" in ex:
        p.ellipse(cx, cy - 7, 11, 7, P.STONE[3])
        p.rect(cx - 11, cy - 5, 22, 2, P.STONE[2])
        p.ellipse(cx - 3, cy - 10, 4, 2, P.STONE[4])
    if "hardhat" in ex:
        p.ellipse(cx, cy - 7, 11, 6, P.GOLD[3])
        p.rect(cx - 12, cy - 4, 24, 2, P.GOLD[2])
        p.rect(cx - 1, cy - 12, 3, 3, P.LANTERN[5])
    if "crown" in ex:
        p.rect(cx - 8, cy - 12, 16, 4, P.GOLD[3])
        for x in (cx - 8, cx - 1, cx + 6):
            p.rect(x, cy - 15, 2, 3, P.GOLD[4])
        p.set(cx, cy - 10, P.RED[3])
    if "strawhat" in ex:
        p.ellipse(cx, cy - 8, 15, 4, P.SAND[2])
        p.ellipse(cx, cy - 11, 8, 4, P.SAND[3])
        p.rect(cx - 8, cy - 10, 16, 2, P.RED[3])
    if "cap" in ex:
        p.ellipse(cx, cy - 8, 10, 5, clothes)
        p.rect(cx - 2, cy - 6, 12, 2, darker(clothes, 0.3))
    if "chef" in ex:
        p.ellipse(cx, cy - 14, 9, 6, P.WHITE)
        p.rect(cx - 8, cy - 11, 16, 4, P.SILK[3])
    if "winterhat" in ex:
        p.ellipse(cx, cy - 9, 10, 6, P.RED[3])
        p.rect(cx - 10, cy - 6, 20, 3, P.WHITE)
        p.ellipse(cx + 1, cy - 16, 3, 3, P.WHITE)
    if "horns" in ex:
        for s in (-1, 1):
            p.line(cx + s * 8, cy - 8, cx + s * 13, cy - 16, P.BONE[4])
            p.line(cx + s * 9, cy - 8, cx + s * 14, cy - 15, P.BONE[3])
    if "leafcrown" in ex:
        for x in range(cx - 9, cx + 10, 3):
            p.ellipse(x, cy - 9, 1.5, 1.2, P.LEAF[4])
    if "fur" in ex:
        for x in range(cx - 16, cx + 17):
            p.set(x, 31 + (x % 3), P.BONE[3])
            p.set(x, 32 + (x % 2), P.BONE[2])
    if "scarf" in ex:
        p.rect(cx - 10, 29, 20, 3, P.RED[3])
    if "chain" in ex:
        for x in range(cx - 8, cx + 9):
            p.set(x, 34 + abs(x - cx) // 3, P.GOLD[3])
    if "apron" in ex or "apron_leather" in ex:
        c = P.WOOD[2] if "apron_leather" in ex else P.SILK[4]
        p.rect(cx - 6, 34, 12, 6, c)
    if "stars" in ex:
        for (x, y) in ((cx - 11, 36), (cx + 9, 35), (cx + 4, 38)):
            p.set(x, y, P.LANTERN[5])
    if "satchel" in ex:
        p.line(cx - 12, 31, cx + 8, 39, P.WOOD[2])
    if "lantern_staff" in ex:
        p.ellipse(cx + 14, 24, 3, 3, P.LANTERN[5])
        p.rect(cx + 13, 27, 2, 13, P.WOOD[1])
    if "braids" in ex:
        p.rect(cx - 12, cy + 2, 3, 12, hair)
        p.rect(cx + 10, cy + 2, 3, 12, hair)
    if "bow" in ex:
        p.line(cx + 15, 22, cx + 17, 38, P.WOOD[2])
    p.outline(INK)
    if look.get("ghost"):
        px = p.p
        for y in range(PW):
            for x in range(PW):
                c = px[x, y]
                if c[3]:
                    px[x, y] = (min(255, c[0] + 20), min(255, c[1] + 25), min(255, c[2] + 35), 190 if y < 32 else max(40, 190 - (y - 32) * 20))
    return p


def portrait_special(nid, mood):
    p = Pix(PW, PW)
    cx, cy = 20, 20
    if nid == "pip":
        for r, c in ((14, rgba("ffe07a", 70)), (11, P.LANTERN[3]), (9, P.LANTERN[4]), (5, P.LANTERN[5])):
            p.ellipse(cx, cy + 2, r, r, c)
        face_parts(p, cx, cy, mood, P.LANTERN[3])
        p.outline(rgba("7a3410"))
        return p
    if nid == "burlap":
        p.ellipse(cx, cy + 4, 12, 13, P.SAND[3])
        for y in range(cy - 6, cy + 16, 4):
            p.hline(cx - 9, cx + 9, y, P.SAND[2])
        p.ellipse(cx, cy - 8, 17, 4, P.SAND[2])
        p.ellipse(cx, cy - 12, 9, 5, P.SAND[3])
        p.rect(cx - 9, cy - 10, 18, 2, P.RED[3])
        face_parts(p, cx, cy + 3, mood, P.SAND[2])
        for x in range(cx - 4, cx + 4, 2):
            p.set(x, cy + 12, P.WOOD[1])
        p.rect(cx - 12, 34, 24, 6, P.RED[2])
        p.outline(INK)
        return p
    if nid == "grandmother":
        for y in range(PW):
            for x in range(PW):
                n = smooth_noise(x, y * 3, 4, 5)
                p.set(x, y, P.WOOD[1] if n < 0.3 else P.WOOD[2] if n < 0.7 else P.WOOD[3])
        for x in range(PW):
            for y in range(0, 6 + int(hash2(x, 1, 2) * 4)):
                p.set(x, y, P.MOSS[3] if y % 2 else P.MOSS[2])
        for ex in (cx - 7, cx + 7):
            p.ellipse(ex, cy, 4, 3.5 if mood != "happy" else 1.5, INK)
            if mood != "happy":
                p.set(ex - 1, cy - 1, P.LANTERN[4])
        mood_mouth = {"happy": (cx - 6, cx + 6, cy + 10), "sad": (cx - 4, cx + 4, cy + 12)}.get(mood, (cx - 5, cx + 5, cy + 11))
        p.hline(mood_mouth[0], mood_mouth[1], mood_mouth[2], INK)
        if mood == "happy":
            p.set(mood_mouth[0] - 1, mood_mouth[2] - 1, INK)
            p.set(mood_mouth[1] + 1, mood_mouth[2] - 1, INK)
        return p
    if nid == "nix":
        look = dict(skin="pale", hair=rgba("3a2560"), clothes=P.VIOLET[2], extra=[], hairstyle="bun")
        p = portrait_human(look, mood)
        for (x, y) in ((16, 13), (23, 13), (18, 11), (21, 11)):
            p.set(x, y, P.RED[3])
        for s in (-1, 1):
            for i in range(3):
                p.line(cx + s * 14, 30 + i * 3, cx + s * 19, 26 + i * 4, INK)
        return p
    if nid == "vey":
        p.ellipse(cx, cy + 4, 16, 14, P.VIOLET[1])
        p.ellipse(cx, cy + 2, 13, 11, P.VIOLET[2])
        eyes = [(cx - 6, cy - 2), (cx + 5, cy - 2), (cx - 3, cy - 5), (cx + 2, cy - 5), (cx - 9, cy + 1), (cx + 8, cy + 1), (cx - 2, cy + 1), (cx + 1, cy + 1)]
        col = P.RED[4] if mood != "sad" else P.VIOLET[5]
        for (x, y) in eyes:
            if mood == "happy":
                p.hline(x - 1, x + 1, y, col)
            else:
                p.rect(x - 1, y - 1, 2 if mood != "surprised" else 3, 2 if mood != "surprised" else 3, col)
        for s in (-1, 1):
            p.line(cx + s * 3, cy + 8, cx + s * 4, cy + 13, P.BONE[3])
        p.outline(INK)
        return p
    if nid == "gizzle":
        look = dict(skin="green", hair=rgba("2a1a16"), clothes=rgba("a2683e"), extra=["glasses"], hairstyle="bald")
        p = portrait_human(look, mood)
        for s in (-1, 1):
            for i in range(6):
                p.set(cx + s * (10 + i), cy - 2 - i, SKIN["green"])
                p.set(cx + s * (10 + i), cy - 1 - i, darker(SKIN["green"], 0.2))
        return p
    if nid == "marigold":
        p.ellipse(cx, cy + 8, 15, 11, P.GRASS[3])
        p.ellipse(cx, cy + 12, 10, 6, P.SAND[4])
        p.ellipse(cx, cy, 13, 9, P.GRASS[4])
        for s in (-1, 1):
            p.ellipse(cx + s * 7, cy - 8, 4.5, 4.5, P.GRASS[4])
            p.ellipse(cx + s * 7, cy - 8, 3, 3, P.WHITE)
        face_parts(p, cx, cy - 7, mood, P.GRASS[4], wide=1.4)
        p.rect(cx - 10, 33, 20, 7, P.PINK[4])
        p.ellipse(cx + 9, cy - 13, 3, 2, P.PINK[3])
        p.outline(INK)
        return p
    if nid == "lumen":
        for r, c in ((16, rgba("8db5f0", 50)), (12, rgba("8db5f0", 120)), (9, P.CRYSTAL[3]), (6, P.CRYSTAL[4]), (3, P.WHITE)):
            p.ellipse(cx, cy, r, r * 1.1, c)
        face_parts(p, cx, cy, mood, P.CRYSTAL[3])
        return p
    raise KeyError(nid)


def hero_portrait_layers():
    """Grey layers the game tints with the player's chosen colours."""
    look = dict(skin="pale", hair=rgba("ffffff"), clothes=rgba("ffffff"), extra=[], hairstyle="short")
    full = portrait_human(dict(look, skin="ghost"), "neutral")
    skin_l = Pix(PW, PW)
    hair_l = Pix(PW, PW)
    cloak_l = Pix(PW, PW)
    line_l = Pix(PW, PW)
    cx, cy = 20, 18
    for y in range(31, 40):
        hw = 13 + (y - 31)
        for x in range(cx - hw, cx + hw + 1):
            cloak_l.set(x, y, rgba("d8d8d8") if y > 32 else rgba("ffffff"))
    for y in range(27, 32):
        for x in range(cx - 3, cx + 3):
            skin_l.set(x, y, rgba("c8c8c8"))
    for y in range(PW):
        for x in range(PW):
            dx = (x + 0.5 - cx) / 9.5
            dy = (y + 0.5 - cy - 1) / 11
            if dx * dx + dy * dy <= 1:
                skin_l.set(x, y, rgba("e8e8e8") if x < cx + 4 else rgba("c8c8c8"))
    hair_l.ellipse(cx, cy - 6, 10.5, 6, rgba("d0d0d0"))
    hair_l.ellipse(cx - 2, cy - 8, 6, 3, rgba("ffffff"))
    for x in range(cx - 9, cx + 10, 3):
        hair_l.set(x, cy - 1, rgba("d0d0d0"))
        hair_l.set(x + 1, cy - 2, rgba("d0d0d0"))
    hair_l.rect(cx - 10, cy - 4, 2, 8, rgba("c0c0c0"))
    hair_l.rect(cx + 9, cy - 4, 2, 8, rgba("b0b0b0"))
    face_parts(line_l, cx, cy + 1, "neutral", rgba("e0b090"))
    # the pupils get their own layer so they can take the colour of the player's eyes
    eyes_l = Pix(PW, PW)
    probe = Pix(PW, PW)
    mark = rgba("ff00ff")
    face_parts(probe, cx, cy + 1, "neutral", rgba("e0b090"), eye=mark)
    for y in range(PW):
        for x in range(PW):
            if probe.p[x, y][:3] == mark[:3] and probe.p[x, y][3]:
                line_l.p[x, y] = (0, 0, 0, 0)
                eyes_l.set(x, y, rgba("ffffff"))
    # a beard for skins that have one: the jaw below the mouth line, up the cheeks a little,
    # leaving the mouth (on the line layer) showing
    beard_l = Pix(PW, PW)
    for y in range(23, 31):
        for x in range(PW):
            dx = (x + 0.5 - cx) / 9.5
            dy = (y + 0.5 - cy - 1) / 11
            if dx * dx + dy * dy > 1:
                continue
            side = abs(x + 0.5 - cx)
            if y >= 26 or side >= 7 - (y - 23):
                shade = "ffffff" if y < 29 else "cfcfcf"
                beard_l.set(x, y, rgba(shade))
    # the scarf, like the sprite's, tinted at runtime
    scarf_l = Pix(PW, PW)
    for x in range(cx - 10, cx + 10):
        scarf_l.set(x, 29, rgba("ffffff"))
        scarf_l.set(x, 30, rgba("cfcfcf"))
    union = Pix(PW, PW)
    for l in (cloak_l, skin_l, hair_l):
        union.paste(l, 0, 0)
    union.outline(INK)
    # outline-only pixels go on the line layer
    up = union.p
    for y in range(PW):
        for x in range(PW):
            if up[x, y][:3] == INK[:3] and up[x, y][3]:
                line_l.set(x, y, INK)
    return {"skin": skin_l, "hair": hair_l, "cloak": cloak_l, "line": line_l, "scarf": scarf_l, "eyes": eyes_l,
            "beard": beard_l}


def hero_extra_frames(sprites):
    """Poses only the ending needs: sitting on the bench and asleep in bed."""
    fr = H.frames()
    base = fr["idled0"]
    for layer, pix in base.items():
        sit = Pix(H.W, H.H)
        img = pix.img
        # body down three pixels, legs folded out of sight under the bench
        crop = img.crop((0, 0, H.W, 19))
        sit.img.paste(crop, (0, 3))
        sit.p = sit.img.load()
        sprites["hero.%s.sit" % layer] = (sit.img, H.ANCHOR[0], H.ANCHOR[1])
        sprites["hero.%s.sleep" % layer] = (img.rotate(90, expand=True), 12, 10)
    # asleep the eyes are shut: the open eyes and their shine become a darker line of skin,
    # so the line suits whatever skin tone the hero has
    body_img = sprites["hero.body.sleep"][0].copy()
    eyes_img = sprites["hero.eyes.sleep"][0]
    skin_img = sprites["hero.skin.sleep"][0].copy()
    bp, ep, sp = body_img.load(), eyes_img.load(), skin_img.load()
    w, h = body_img.size
    for y in range(h):
        for x in range(w):
            c = bp[x, y]
            if ep[x, y][3] or c[3] and c[:3] == (255, 255, 255):
                bp[x, y] = (0, 0, 0, 0)
                sp[x, y] = (0xa4, 0xa4, 0xa4, 255)
    sprites["hero.body.sleep"] = (body_img, 12, 10)
    sprites["hero.skin.sleep"] = (skin_img, 12, 10)
    sprites["hero.eyes.sleep"] = (Image.new("RGBA", eyes_img.size, (0, 0, 0, 0)), 12, 10)


def build(sprites, npcs):
    import nightfolk  # the Night Road folk live in their own file; it imports this one
    import isles  # and so do the crier and the mayor's stand-ins
    for nid, (name, has_portrait) in npcs.items():
        night = None
        if nid in SPECIAL:
            frames = special_frames(nid)
        elif nid in NPC:
            frames = human_frames(NPC[nid])
        elif nid in isles.LOOKS:
            frames = isles.frames(nid)
        else:
            night = frames = nightfolk.specials(nid)
            if frames is None:
                raise KeyError("no look for npc " + nid)
        for key, pix in frames.items():
            ox = pix.w // 2
            oy = pix.h - 2
            sprites["npc.%s.%s" % (nid, key)] = (pix.img, ox, oy)
        if has_portrait:
            for mood in MOODS:
                if nid in isles.LOOKS:
                    pt = isles.portrait(nid, mood)
                elif night is not None:
                    pt = nightfolk.portrait(nid, mood)
                    if pt is None:
                        raise KeyError("no portrait for npc " + nid)
                elif nid in SPECIAL:
                    pt = portrait_special(nid, mood)
                else:
                    pt = portrait_human(NPC[nid], mood)
                sprites["portrait.%s.%s" % (nid, mood)] = (pt.img, 0, 0)
    nightfolk.sun_stages(sprites)
    for layer, pix in hero_portrait_layers().items():
        sprites["portrait.hero.%s" % layer] = (pix.img, 0, 0)
    hero_extra_frames(sprites)
