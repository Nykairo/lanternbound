"""The hero (and co-op partner) sprite sheet, put together from the parts in figure.py.

The hero is split into layers so the game can recolor every part that a Minecraft
skin has a colour for, by multiplying a ramp of soft greys with a tint at runtime:
  hero.<layer>.<anim><dir><frame>
  layer in body|skin|hair|cloak|legs|boots|scarf|eyes|beard
"body" keeps what has its own colour: the belt, the lantern on it, the light in the eyes. It is drawn last, so
it also carries the gleam on hair and cloth: a breath of white over the tinted pixel below.
Directions: d (down), u (up), l (left), r (right, mirrored from left).
"""

from PIL import Image

from px import Pix, rgba, trim, silhouette
import figure as F
import palette as P

# where the feet are on the whole picture; every layer is cut to what is on it and keeps its own anchor
FEET = (F.PAD_X + 8, F.PAD_Y + 22)

LAYERS = ("body", "skin", "hair", "cloak", "legs", "boots", "scarf", "eyes", "beard")

# the shades each tint is multiplied with: shadows lean toward violet, so they cool any colour a little
LINE = rgba("52406a")
SHADES = {
    "hair": {"1": rgba("ffffff"), "2": rgba("fffaf6"), "3": rgba("d2c6d6"), "4": rgba("a08eae"), "5": LINE},
    "skin": {"a": rgba("ffffff"), "b": rgba("ffffff"), "c": rgba("e2c0be"), "d": rgba("8a5c66"), "m": rgba("a05a5e"), "n": rgba("ffaeb0")},
    "cloak": {"A": rgba("ffffff"), "B": rgba("ffffff"), "C": rgba("d0c6d6"), "D": rgba("a08eae"), "E": LINE},
    "scarf": {"F": rgba("ffffff"), "G": rgba("ffffff"), "H": rgba("d8ccda"), "I": rgba("a896b4"), "J": rgba("6a5478")},
    "legs": {"p": rgba("ffffff"), "q": rgba("c6bcd0"), "r": rgba("6c5c80")},
    "boots": {"s": rgba("ffffff"), "t": rgba("c4b8ca"), "u": rgba("665674")},
    "eyes": {"e": rgba("ffffff"), "i": rgba("ffffff")},
}
LAYER_OF = {ch: layer for layer, tones in SHADES.items() for ch in tones}
GLEAM = {"1": (255, 250, 235, 92), "a": (255, 246, 226, 84), "A": (255, 250, 235, 54), "F": (255, 252, 235, 70), "i": (255, 255, 255, 60)}
OWN = {"o": P.INK, "w": rgba("ffffff")}
OWN.update(F.hues("ghz", F.GOLD))
OWN.update(F.hues("lk", F.LEATHER))
OWN.update(y=rgba("fff6d2"), Y=rgba("ffd45a"), M=rgba("5a2430"))

# what the tinted parts are multiplied with when the look has no colour of its own for them
DEFAULT_TINT = {"legs": rgba("2e3152"), "boots": P.WOOD[1], "scarf": P.LANTERN[3], "eyes": rgba("231a33")}

# the lantern on the belt: always on the same hip
LANTERN = {"d": (9, 17, [".gz.", "zyYz", "zYYz", ".zz."]), "u": (3, 17, [".gz.", "zyYz", "zYYz", ".zz."]), "l": (8, 17, [".gz.", "zyYz", "zYYz", ".zz."])}

# --- arms that do something, 16 wide from y = 14 unless said otherwise ---

GRIP = {
    # both hands on the hilt, in front of the belt
    "d": (0, 14, ["..EAB......CCE..", "..EBBC....BCDE..", "...EBBCddBCDE...", "....EEbccbEE....", "......dccd......"]),
    # seen from behind only the elbows
    "u": (0, 14, ["..EB........CE..", "..EBE......EDE..", "...E........E..."]),
    "l": (0, 13, [".......DABC.....", "...dbbEABBCE....", "...dbcEBBCE.....", ".....EEEEE......"]),
}
FLUNG = {
    "d": (-1, 12, ["dcd............dcd", ".EBE..........EBE.", ".EBBC........BCDE.", "..EBE........EDE..", "...E..........E..."]),
    "u": (-1, 12, ["dcd............dcd", ".EBE..........EBE.", ".EBBC........BCDE.", "..EBE........EDE..", "...E..........E..."]),
    "l": (0, 13, [".......DABC.....", ".......DABBE....", "........EBBCdc..", ".........EEEdd.."]),
}
# both arms up in a stretch, in front of everything
ARMS_UP = (-2, 1, [
    ".dd..............dd.",
    "dbcd............dbcd",
    "dbcd............dccd",
    ".EBE............ECE.",
    ".EBE............ECE.",
    ".EBCE..........EBDE.",
    ".EBCE..........EBDE.",
    "..EBE..........ECE..",
    "..EBCE........EBDE..",
    "..EBCE........EBDE..",
    "...EBCE......EBDE...",
    "...EBBCE....EBCDE...",
    "....EBBE....EBDE....",
])

SQUINT = {"d": [(3, 8, ["e..", ".ee", "e.."]), (10, 8, ["..e", "ee.", "..e"])], "l": [(2, 8, ["e..", ".ee", "e.."])]}
SHUT = {"d": [(3, 10, ["ddd"]), (10, 10, ["ddd"])], "l": [(2, 10, ["ddd"])]}
YAWN = {"d": (6, 10, [".mm.", "mMMm", ".mm."]), "l": (2, 10, ["mm.", "MMm", "mm."])}
OUCH = {"d": (7, 11, ["mm", "mm"]), "l": (3, 11, ["mm", "mm"])}

# --- rolled up ---

BALL_L = [
    ".....EEEEE......",
    "...EEBBBBBEE....",
    "..EBBAABBBBCE...",
    ".5EBAABBBBBCDE..",
    "5225BBBBBBBCCDE.",
    "52125llghBBCCDE.",
    "521225EEllkBCDr.",
    "5222345ddEBBCpr.",
    "52223345bdEEpqr.",
    ".5233445dcrppqr.",
    ".553344s5tsqrru.",
    "...5555stuuuuu..",
    ".......uuu......",
]
BALL_D = [
    ".....EEEEEE.....",
    "...EEABBBBCEE...",
    "..EABB5555BCDE..",
    "..EB55222355DE..",
    ".EB5221222235DE.",
    ".E522122222345E.",
    ".E522222222345E.",
    ".E532222223345E.",
    "..55332233455E..",
    "..rp5555555qr...",
    "..usturrrustu...",
    "...uuuuuuuuu....",
]
BALL_U = [
    "....uuu..uuu....",
    "...usstuusttu...",
    "...uttuuuttuu...",
    "..rppqrrpqqqr...",
    "..rpqqqqqqqrr...",
    ".EEllllghllkEE..",
    ".EABBBBBBBBCDE..",
    ".EABBBCCBBCCDE..",
    ".EBBBBCCBBCCDE..",
    "..EBBBBBBCCDE...",
    "...EEBBCCDEE....",
    ".....EEEEEE.....",
]

# sitting on the ground with the legs folded in front
LEGS_SAT = ["...rppprrppqr...", "..usstpqqpttsu..", "..uttuurruuttu..", "...uuuurruuuu..."]


def board(view, step="stand", head=(0, 0), arms=None, eyes=None, mouth=None, legs=None, down=0, sat=False):
    """One picture of the hero, and the same with nothing but the beard on it."""
    b = F.Board()
    dip = F.DIP[step] + down
    side = view == "l"
    v = "d" if view == "u" else view
    walking = step not in ("stand", "breath")
    if side and walking and not arms:
        name = {"a0": "back", "a1": "back1", "b0": "fore", "b1": "fore1"}.get(step)
        if name:
            x, y, rows = F.swung(name, "sleeve")
            b.put([r.translate(F.FAR) for r in rows], x + (1 if name.startswith("fore") else -1), y + dip)
    table = F.LEGS[v]
    if not sat:
        b.put(table.get(legs or step) or table["stand"], 0, 19)
    trunk = F.BODY["scarf"][view]
    if dip < 0:
        # up on tiptoe: the shirt gets longer, not the gap
        b.put(trunk[-1:], 0, 18)
    b.put(trunk[:-2] if sat else trunk, 0, 13 + dip)
    x, y, rows = LANTERN[view]
    if down < 3:
        b.put(rows, x, y + dip)
    if arms:
        x, y, rows = arms[view]
        b.put(rows, x, y + dip)
    elif side:
        name = {"a0": "fore", "a1": "fore1", "b0": "back", "b1": "back1"}.get(step)
        x, y, rows = F.swung(name, "sleeve") if name else (6, 14, F.ARMS["sleeve"]["l"])
        b.put(rows, x, y + dip)
    else:
        sw = {"a0": (0, -1), "a1": (0, -1), "b0": (-1, 0), "b1": (-1, 0)}.get(step, (0, 0))
        b.put(F.ARMS["sleeve"]["dl"], 2, 14 + dip + sw[0])
        b.put(F.ARMS["sleeve"]["dr"], 11, 14 + dip + sw[1])
    hx, hy = head[0], head[1] + dip
    b.put(F.HEAD["short"][view], hx, hy)
    beard = F.Board()
    if view != "u":
        for (x, y, rows) in (eyes or F.EYES["open"])[view]:
            b.put(rows, x + hx, y + hy)
        for (x, y, rows) in F.BLUSH[view]:
            b.put(rows, x + hx, y + hy)
        x, y, rows = (mouth or F.MOUTH)[view]
        b.put(rows, x + hx, y + hy)
        y, rows = F.BEARD["full"][view]
        if mouth is YAWN:
            rows = rows[:1] + rows[3:]
            y += 1
        beard.put(rows, hx, y + hy)
    if sat:
        b.put(LEGS_SAT, 0, 19)
    return b, beard


def ball(rows, turns=0):
    """Rolled up, resting on the ground, turned by quarters."""
    size = max(len(rows), 16)
    grid = [r.ljust(size, ".") for r in rows] + ["." * size] * (size - len(rows))
    for _ in range(turns):
        grid = ["".join(grid[y][size - 1 - x] for y in range(size)) for x in range(size)]
    while not grid[-1].strip("."):
        grid = grid[:-1]
    while not grid[0].strip("."):
        grid = grid[1:]
    b = F.Board()
    b.put(grid, 0, 23 - len(grid))
    return b, F.Board()


def layers_of(pair):
    """Cuts a picture into the layers; every pixel belongs to exactly one of them, apart from the gleam on top."""
    b, beard = pair
    out = {name: Pix(b.w, b.h) for name in LAYERS}
    for y in range(b.h):
        for x in range(b.w):
            cell = b.cell[y][x]
            if cell:
                ch = cell[0]
                layer = LAYER_OF.get(ch, "body")
                if layer == "body":
                    out["body"].p[x, y] = OWN[ch]
                else:
                    out[layer].p[x, y] = SHADES[layer][ch]
                    if ch in GLEAM:
                        out["body"].p[x, y] = GLEAM[ch]
            hairy = beard.cell[y][x]
            if hairy and hairy[0] in SHADES["hair"]:
                out["beard"].p[x, y] = SHADES["hair"][hairy[0]]
    return out


def frames():
    """{name: layers} for every picture of the hero; everything on the whole sheet, feet at FEET."""
    out = {}
    for d in "dul":
        lean = -1 if d == "l" else 0
        out["idle%s0" % d] = board(d)
        out["idle%s1" % d] = board(d, "breath")
        for i, step in enumerate(F.STEPS):
            out["walk%s%d" % (d, i)] = board(d, step)
        # attack: wind-up, strike, follow-through; the blade is a picture of its own (sparks.py)
        out["atk%s0" % d] = board(d, "breath", arms=GRIP)
        out["atk%s1" % d] = board(d, "a0", arms=GRIP, head=(lean, 0))
        out["atk%s2" % d] = board(d, "stand", arms=GRIP)
        out["hurt%s0" % d] = board(d, "breath", head=(1 if d != "l" else -1, 0), arms=FLUNG, eyes=SQUINT, mouth=OUCH)
        # a somersault: down, over, over, up
        out["roll%s0" % d] = board(d, "stand", down=4, head=(2 * lean, 0), legs="a0", arms=GRIP)
        out["roll%s1" % d] = ball({"d": BALL_D, "u": BALL_U, "l": BALL_L}[d])
        out["roll%s2" % d] = ball({"d": BALL_U, "u": BALL_D, "l": BALL_L}[d], 2 if d == "l" else 0)
        out["roll%s3" % d] = board(d, "stand", down=3, head=(lean, 0), legs="b1")
    # a long stretch and a yawn
    out["yawnd0"] = board("d", eyes=SHUT)
    out["yawnd1"] = board("d", down=-1, eyes=SHUT, mouth=YAWN, arms={"d": ARMS_UP})
    # sat on the ground: awake, then nodding off
    for name, eyes, drop, nod in (("sitd0", None, 4, 0), ("sitd1", None, 4, 1), ("dozed0", SHUT, 4, 1), ("dozed1", SHUT, 4, 2)):
        out[name] = board("d", down=drop, head=(0, nod), eyes=eyes, sat=True)
    out = {name: layers_of(pair) for name, pair in out.items()}
    # mirror left into right
    for name in list(out):
        if name[-2] == "l":
            out[name[:-2] + "r" + name[-1]] = {k: mirrored(v) for k, v in out[name].items()}
    return out


def mirrored(p):
    """Left into right, turned about the feet and not about the middle of the sheet."""
    q = Pix(p.w, p.h)
    for y in range(p.h):
        for x in range(p.w):
            to = 2 * FEET[0] - 1 - x
            if p.p[x, y][3] and 0 <= to < p.w:
                q.p[to, y] = p.p[x, y]
    return q


def put(sprites, name, layers):
    for layer, pix in layers.items():
        sprites["hero.%s.%s" % (layer, name)] = trim(pix.img, *FEET)


def build(sprites, meta):
    for name, layers in frames().items():
        put(sprites, name, layers)
        # the silhouette for the hit flash is all layers at once
        union = Pix(F.PIC_W, F.PIC_H)
        for layer, pix in layers.items():
            if layer != "beard":
                union.paste(pix, 0, 0)
        sprites["hero.flash.%s" % name] = trim(silhouette(union.img), *FEET)


def endings(sprites):
    """Poses only the ending needs: sitting on the bench and asleep in bed."""
    sit = layers_of(board("d", down=3))
    for pix in sit.values():
        # the legs are folded out of sight under the bench
        for y in range(F.PAD_Y + 22, pix.h):
            for x in range(pix.w):
                pix.p[x, y] = (0, 0, 0, 0)
        for y in range(F.PAD_Y + 19, F.PAD_Y + 22):
            for x in range(pix.w):
                if pix is sit["legs"] or pix is sit["boots"]:
                    pix.p[x, y] = (0, 0, 0, 0)
    put(sprites, "sit", sit)
    for layer, pix in layers_of(board("d", eyes=SHUT)).items():
        img = pix.img.crop((F.PAD_X, F.PAD_Y - 1, F.PAD_X + 16, F.PAD_Y + 23)).rotate(90, expand=True)
        sprites["hero.%s.sleep" % layer] = trim(img, 12, 10)


# --- to look at ---

LOOK = dict(DEFAULT_TINT, skin=rgba("f2c9a5"), hair=rgba("8a4f2d"), cloak=rgba("3b7fbf"))


def tinted(layers, tints=None, beard=False):
    """The layers with their colours on, the way the game draws them."""
    tints = tints or LOOK
    first = next(iter(layers.values()))
    cell = Image.new("RGBA", (first.w, first.h), (0, 0, 0, 0))
    for layer in ("skin", "cloak", "legs", "boots", "scarf", "eyes", "hair", "beard", "body"):
        if layer == "beard" and not beard:
            continue
        img = layers[layer].img.copy()
        t = tints.get("hair" if layer == "beard" else layer)
        if t:
            px_ = img.load()
            for y in range(img.size[1]):
                for x in range(img.size[0]):
                    c = px_[x, y]
                    if c[3]:
                        px_[x, y] = (c[0] * t[0] // 255, c[1] * t[1] // 255, c[2] * t[2] // 255, c[3])
        cell.alpha_composite(img)
    return cell


if __name__ == "__main__":
    import sys
    fr = frames()
    names = sorted(fr)
    cols = 12
    sheet = Image.new("RGBA", (cols * (F.PIC_W + 1), ((len(names) + cols - 1) // cols) * (F.PIC_H - 6)), (96, 150, 84, 255))
    for i, name in enumerate(names):
        sheet.alpha_composite(tinted(fr[name]), ((i % cols) * (F.PIC_W + 1), (i // cols) * (F.PIC_H - 6) - 6) if i >= cols else ((i % cols) * (F.PIC_W + 1), 0))
    sheet = sheet.resize((sheet.size[0] * 5, sheet.size[1] * 5), Image.NEAREST)
    sheet.convert("RGB").save(sys.argv[1] if len(sys.argv) > 1 else "/tmp/hero_preview.png")
    print(names)
