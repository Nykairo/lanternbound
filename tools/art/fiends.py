"""Small foes on two legs: ghouls, goblins, imps, bones, and armour with somebody or something in it.

They stand on the same shoulders as the people (figure.py) and are always seen from the side, facing left here.
Besides the two breaths, the wind-up and the blow, these can really walk: six pictures, w0 to w5.
"""

from px import Pix, rgba, mix, lighter
import figure as F
import palette as P

STEPS = {0: "stand", 1: "breath", "wind": "breath", "act": "a0", "w0": "a0", "w1": "a1", "w2": "pa", "w3": "b0", "w4": "b1", "w5": "pb"}
POSES = tuple(STEPS)


# --- heads, 16 wide, facing left ----------------------------------------------------------------------------------

SKULL = [
    "....dddddd......",
    "..ddabbbbbdd....",
    ".dabbbbbbbbcd...",
    ".dabbbbbbbbbcd..",
    "dabbbbbbbbbbbcd.",
    "dbbbbbbbbbbbbcd.",
    "dbooobbbbbbbbcd.",
    "dboGoobbbbbbccd.",
    "dbooobbbbbbbcd..",
    ".oobbbbcddbccd..",
    ".dbbbbbcd.ddd...",
    ".dwbwbwcd.......",
    "..dddddd........",
]
GOBLIN = [
    "................",
    "....5555555.....",
    "..55bbbbbbb55...",
    ".dbaabbbbbbbcd..",
    ".dabbbbbbbbbbcd.",
    "dbbbbbbbbbbbbcd.",
    "dbbbbbbbbbbbbcd.",
    "dbbbbbbbbbbbbcd.",
    "dbbbbbbbbbbbccd.",
    ".dbbbbbbbbbbcd..",
    ".dbbbbbbbbbccd..",
    "..ddooobbccdd...",
    "...dwdddddd.....",
]
GHOUL = [
    ".....55555......",
    "...552222355....",
    "..5222bb22335...",
    ".5abbbbbb2335...",
    ".dabbbbbbb2335..",
    "dbbbbbbbbbc335..",
    "dbbbbbbbbbbc35..",
    "dbbbbbbbbbbc345.",
    "dbbbbbbbbbbc345.",
    ".dbbbbbbbbcd.35.",
    ".doowowobccd.5..",
    ".dowoooobcd.....",
    "..dddddddd......",
]
IMP = [
    "................",
    "....ddddddd.....",
    "..ddabbbbbbdd...",
    ".dabbbbbbbbbcd..",
    ".dabbbbbbbbbbcd.",
    "dbbbbbbbbbbbbcd.",
    "dbbbbbbbbbbbbcd.",
    "dbbbbbbbbbbbbcd.",
    "dbbbbbbbbbbbccd.",
    ".dbbbbbbbbbbcd..",
    ".dowowowbbbccd..",
    "..dooooobbcdd...",
    "...dddddddd.....",
]
SACK = [
    "....55.555......",
    "..5512522355....",
    ".5122222223355..",
    ".5dddddddddd35..",
    "..dabbbbbbbcd...",
    ".dabbbbbbbbbcd..",
    "dbbbbbbbbbbbbcd.",
    "dbbbbbbbbbbbbcd.",
    "dbbbbbbbbbbbbcd.",
    ".dbbbbbbbbbbccd.",
    ".doboboobbbbcd..",
    "..dbbbbbbbbcd...",
    "...dddddddd.....",
]
HELM = [
    "....999999......",
    "..996677789.....",
    ".96677777889....",
    ".96777777788 9..".replace(" ", "8"),
    "9667777777788 9.".replace(" ", "8"),
    "9677777777788 9.".replace(" ", "8"),
    "99999999777889..",
    "9oyYooo9777889..",
    "9999999977788 9.".replace(" ", "8"),
    ".9797979777889..",
    ".96979797788 9..".replace(" ", "9"),
    "..977777889.....",
    "...9999999......",
]
SHADE = [
    ".....EEEEE......",
    "...EEABBBBEE....",
    "..EABBBBBBBCE...",
    ".EABBBBBBBBBCE..",
    ".EABBBBBBBBBCDE.",
    "EABDDDCBBBBBCDE.",
    "EADEEEEDBBBBCDE.",
    ".EEoooooEBBBCDE.",
    ".EooyYoooEBBCDE.",
    ".EoooooooEBBCDE.",
    ".EoooooooEBCDE..",
    "..EooooooECDE...",
    "...EEEEEEEEE....",
]
HEADS = {"skull": SKULL, "goblin": GOBLIN, "ghoul": GHOUL, "imp": IMP, "sack": SACK, "helm": HELM, "shade": SHADE, "hood": F.HEAD["hood"]["l"],
         # no hair, no nonsense
         "doll": [r.translate(str.maketrans("2345", "bccd")) for r in F.HEAD["bald"]["l"]]}

# what goes on or behind a head: (x, y, rows, own tones or None, in front?)
SNOUTS = {
    "goblin": [(-3, 7, ["..ddd", ".dabb", "dabbb", "dcbbb", ".dddd"]), (9, 4, ["......dd", "....ddbd", "..ddbbRd", ".dbbbRd.", ".dbRRd..", "..ddd..."])],
    "imp": [(-1, 7, [".ddb", "dabb", ".ddd"]), (10, 5, ["....dd", "..ddbd", ".dbbRd", "dbbRd.", ".ddd.."])],
}
HORNS = {
    "imp": [(1, -4, ["..5.....", ".515....", ".525....", ".5225...", "..5235..", "...55..."]), (8, -4, ["...5..", "..515.", "..525.", ".5225.", "5235..", ".55..."])],
    "tall": [(2, -7, [".5....", "515...", "525...", "525...", "5225..", ".5225.", ".52355", "..55.."]), (8, -7, ["..5..", ".515.", ".525.", ".525.", "5225.", "5225.", "5235.", ".55.."])],
}
PLUME = {
    "crest": (3, -5, [".....55555...", "...55122235..", "..5122223335.", ".512222333345", ".512233355345", "..5555.55.535", "...........55"]),
    "spike": (5, -5, ["..5...", ".515..", ".525..", ".525..", "52235.", "555555"]),
    "tall": (4, -8, ["....555..", "...51235.", "..512235.", "..512235.", "..512335.", ".5122335.", ".512335..", ".52235...", "..555...."]),
    "sun": (2, -5, ["...5..5..5..", "..515515515.", ".5125125125.", "512222222235", ".5555555555."]),
}


# --- bodies --------------------------------------------------------------------------------------------------------------

RIBS = [
    "....Ebdbdb......",
    "....dbbbbbd.....",
    "....dbdbdbcd....",
    "....dbbbbbcd....",
    "....EdbdbdDE....",
    "....EBCBCDDE....",
]
RAGS = [
    "....EABBCE......",
    "...EABBBBCE.....",
    "...EBBBBBCDE....",
    "...EBBCBBCDE....",
    "....EBBCBCDE....",
    "....EBCEBDCE....",
    ".....E.EE.E.....",
]
PLATE = [
    "...99777799.....",
    "..9667777889....",
    "..9677777889....",
    "..9777778889....",
    "...llghllkkE....",
    "...EABBBBCDE....",
    "...EBBCBBCDE....",
    "....EEEEEEE.....",
]
GRAND = [
    "..99999.........",
    ".96677899777....",
    ".967778896778 9..".replace(" ", "8"),
    ".967788996777889",
    "..99999E6777889.",
    "...E966777788 89".replace(" ", "8"),
    "...E967777888889",
    "...E977778888889",
    "...EllghlllkkkE.",
    "...EABBBBBCCDDE.",
    "...EBBCBBCBCDDE.",
    "....EEEEEEEEEE..",
]
BONE_LEGS = {
    "stand": ["....dbd.dbd.....", "....dbd.dbd.....", "....dbd.dbd.....", "...ddbd.ddbd...."],
    "a0": ["...dbd..dbd.....", "..dbd....dbd....", ".dbd......dbd...", "ddbd......ddbd.."],
    "a1": ["....dbd.dbd.....", "...dbd...dbd....", "...dbd..dbd.....", "..ddbd.dbd......"],
    "pa": ["....dbddbd......", "....dbdbbd......", "....dbd.dbd.....", "...ddbd.ddd....."],
}
BONE_LEGS.update(b0=BONE_LEGS["a0"], b1=BONE_LEGS["a1"], pb=BONE_LEGS["pa"])

# arms: raised to strike, and striking; 'near' is the arm in front
RAISED = (8, 10, ["....dbc.", "...dbbcd", "..DABEd.", ".DABCE..", "DABCE...", "DBCE...."])
STRUCK = (0, 13, [".......DABC.", "..cbbDAABCE.", "..dccEBBCE..", "....dEEEE..."])


# --- weapons: rows for the hanging hand, raised and striking, with where the grip is ------------------------------------

def metal(main="c4c8dc"):
    c = rgba(main)
    out = F.hues("6789", [lighter(c, 0.6), c, F.shade(c, 0.34), F.shade(c, 0.72)])
    out.update(F.hues("ghz", F.GOLD))
    out.update(F.hues("1234", [rgba("c08a52"), rgba("8f5a36"), rgba("633a28"), rgba("33201c")]))
    out.update(y=rgba("fff6d2"), Y=rgba("ffd45a"), s=rgba("cfc8d4"), w=rgba("ffffff"), o=P.INK)
    return out


WEAPONS = {
    "dagger": {
        "down": (1, 16, ["9.....", "969...", ".9679.", "..9779", "...zhz", "....2."]),
        "up": (12, 5, [".....9", "....969", "...9679", "...9779", "..9779.", ".zhhz..", "..22..."]),
        "hit": (-6, 13, [".99999z..", "966777h22", ".98888z..", "..999...."]),
    },
    "sword": {
        "down": (-3, 12, ["99......", "9699....", ".96799..", "..967799", "...96778z", "....9788h", ".....zhh.", "......z22"]),
        "up": (12, 1, ["......99", ".....969", "....9679", "....9679", "...9679.", "...9679.", "..9679..", "..9789..", ".zhhhz..", "...22...", "...22..."]),
        "hit": (-11, 12, ["..........z..", ".9999999999h..", "96677777777h22", ".9888888888h..", "..99999999z..."]),
    },
    "great": {
        "down": (-5, 9, ["999.......", "96699.....", "967799....", ".9677999..", "..96777799", "...9677788z", "....977888hz", ".....99zhhh.", ".......zh22.", "..........2"]),
        "up": (12, -1, [".......999", "......9669", ".....96679", ".....96779", "....96779.", "....96779.", "...96779..", "...96789..", "..96789...", "..97889...", ".zghhhz...", "...22.....", "...22....."]),
        "hit": (-15, 11, ["..............z..", "..999999999999h..", ".9666666666666h..", "96777777777777h22", ".9888888888888h..", "..999999999999h..", "..............z.."]),
    },
    "bow": {
        "down": (0, 8, ["..444", ".42s.", "42.s.", "42.s.", "42..s", "42..s", "42..s", "42..s", "42.s.", "42.s.", ".42s.", "..444"]),
        "up": (-3, 8, ["...444..", "..42.s..", ".42..s..", ".42...s.", "9999966s", "966777ws", "9999966s", ".42...s.", ".42..s..", "..42.s..", "...444.."]),
        "hit": (-3, 8, ["...444", "..42s.", ".42.s.", ".42.s.", ".42..s", ".42..s", ".42..s", ".42.s.", ".42.s.", "..42s.", "...444"]),
    },
    "club": {
        "down": (0, 15, ["444...", "41244.", "412234", ".42234", "..4434", "....23"]),
        "up": (12, 2, ["...444.", "..41224", "..41224", ".412234", ".412234", ".41234.", ".4234..", "..234..", "..23..."]),
        "hit": (-8, 12, [".44444....", "4112224444", "4122222222", "4222333444", ".44444...."]),
    },
    "bell": {
        "down": (-3, 14, ["...zz...", "..zghz..", ".zgghhz.", ".zghhhz.", "zgghhhhz", "zzzzzzzz", "...ww..."]),
        "up": (11, 3, ["...zz...", "..zghz..", ".zgghhz.", ".zghhhz.", "zgghhhhz", "zzzzzzzz", "...ww...", "...22..."]),
        "hit": (-7, 10, ["....zzz.", "..zzghz.", ".zghhhhz", "wzghhhhz", "wzghhhhz", ".zghhhhz", "..zzhhz.", "....zzz."]),
    },
    "staff": {
        "down": (-2, -3, ["..zhhz.", ".zyYYhz", ".hYwYhz", ".zyYYhz", "..zhhz."] + ["...24.."] * 20),
        "up": (-3, -7, ["..zhhz.", ".zyYYhz", ".hYwYhz", ".zyYYhz", "..zhhz."] + ["...24.."] * 20),
        "hit": (-6, 2, [".zhhz.....", "zyYYhz....", "hYwYhz....", "zyYYhz....", ".zhhz24...", "....24....", ".....24...", ".....24...", "......24..", "......24..", ".......24.", ".......24.", "........24", "........24"]),
    },
    "cane": {
        "down": (0, 12, [".zhz..", "zyYhz.", "hYYhz.", ".zhz..", "..24..", "..24..", "..24..", "..24..", "..24..", "..24..", "..24..", "..24.."]),
        "up": (12, -3, ["..zhz.", ".zyYhz", ".hYYhz", "..zhz.", "..24..", "..24..", ".24...", ".24...", ".24...", "24....", "24...."]),
        "hit": (-12, 11, [".zhz............", "zyYhz44444444444", "hYYhz22222222222", ".zhz............"]),
    },
    "lance": {
        "down": (0, -6, ["..9..", ".969.", ".969.", "96799", "96789", ".979.", ".zhz."] + ["..24."] * 22),
        "up": (6, 2, ["..................", ".......999........", "999999966799......", "966666777778z24242", "999999988899......", ".......999........"]),
        "hit": (-14, 11, ["......999.............", "99999996679...........", "9666667777z24242424242", "99999998889...........", "......999............."]),
    },
}
CAPE = {
    "stand": (8, 13, ["EE....", "ABCE..", "ABBCE.", "ABBCDE", "ABBCDE", "ABCBDE", "BBCBDE", "BCCBDE", "EEEEEE"]),
    "fly": (8, 13, ["EE......", "ABCEE...", "ABBCCEE.", "BBBBCCDE", "BCBBBCDE", ".EBCCBDE", "..EEBCCE", "....EEEE"]),
}
TAIL = (10, 15, ["......5.", ".....525", ".....52 5".replace(" ", ""), "55..525.", "5255225.", ".52225..", "..555..."])


# --- putting one together ----------------------------------------------------------------------------------------------------------

def fiend(look, pose):
    """One picture, facing left; look is a line of LOOKS."""
    step = STEPS[pose]
    b = F.Board(46, 44, 16, 15)
    pal = look["pal"]
    grand = look["body"] is GRAND
    tall = 4 if grand else look.get("tall", 0)          # rows more between hips and shoulders
    hunch = look.get("hunch", 0)        # how far the head is forward and down
    dip = F.DIP[step]
    act, wind = pose == "act", pose == "wind"
    lean = -2 if act else 1 if wind else 0
    low = dip + look.get("sit", 0)

    def put(at, dx=0, dy=0, tones=None):
        b.put(at[2], at[0] + dx, at[1] + dy, tones)

    # behind everything
    for part in look.get("back", ()):
        x, y, rows, tones_ = part
        b.put(rows, x + lean, y + low - tall, tones_)
    if look.get("cape"):
        put(CAPE["fly" if act or str(pose)[0] == "w" and pose != "wind" else "stand"], lean, low - tall, look["cape"])
    if look.get("tail"):
        put(TAIL, lean, low + (1 if pose in (1, "w1", "w4") else 0))
    weapon = WEAPONS.get(look.get("weapon"))
    sleeve = look.get("sleeve", "sleeve")
    walking = isinstance(pose, str) and pose[0] == "w" and pose != "wind"

    def bent(rows):
        if sleeve in F.SLEEVES:
            return [r.translate(F.SLEEVES[sleeve]) for r in rows]
        if sleeve == "bare":
            return [r.translate(F.SLEEVES["fur"]) for r in rows]
        return rows

    # the far arm
    if walking or act:
        name = "back" if act else {"a0": "back", "a1": "back1", "b0": "fore", "b1": "fore1"}.get(step)
        if name:
            x, y, rows = F.swung(name, sleeve)
            b.put([r.translate(F.FAR) for r in rows], x + (1 if name.startswith("fore") else -1) + lean, y + low - tall)
    # legs
    if look.get("legs") == "bone":
        b.put(BONE_LEGS.get(step, BONE_LEGS["stand"]), 0, 19)
    else:
        rows = F.LEGS["l"].get(step) or F.LEGS["l"]["stand"]
        b.put(F.widened(rows) if grand else rows, 0, 19)
    if weapon and look.get("behind") and not act and not wind:
        put(weapon["down"], 0, 0 if look["weapon"] in ("staff", "lance") else low - tall, look.get("steel"))
    # the trunk
    trunk = look["body"]
    if tall and not grand:
        trunk = trunk[:2] + trunk[2:3] * tall + trunk[2:]
    b.put(trunk, lean, 13 + low - tall)
    up = low - tall
    # the near arm and whatever is in it
    over = look.get("weapon") not in ("bow", "staff", "lance")
    if wind:
        if not over:
            put(weapon["up"], lean, up, look.get("steel"))
            b.put(bent(F.HOLD["sleeve"]["l"]), 2 + lean, 14 + up)
    elif act:
        if weapon:
            put(weapon["hit"], lean, up, look.get("steel"))
        x, y, rows = STRUCK
        b.put(bent(rows), x + lean, y + up)
    else:
        name = {"a0": "fore", "a1": "fore1", "b0": "back", "b1": "back1"}.get(step) if walking and not weapon else None
        if name:
            x, y, rows = F.swung(name, sleeve)
            b.put(rows, x, y + up)
        elif weapon:
            if not look.get("behind"):
                put(weapon["down"], 0, 0 if look["weapon"] in ("staff", "lance") else up, look.get("steel"))
            b.put(bent(F.HOLD["sleeve"]["l"]), 3, 14 + up)
        else:
            b.put(F.ARMS[sleeve]["l"], 6, 14 + up)
    # head
    hx, hy = lean - hunch, up + hunch
    if look.get("horns"):
        x, y, rows = HORNS[look["horns"]][1]
        b.put([r.translate(str.maketrans("123", "233")) for r in rows], x + hx, y + hy, look.get("horn"))
    head = HEADS[look["head"]]
    b.put(head, hx, hy)
    for x, y, rows in SNOUTS.get(look["head"], ()):
        b.put(rows, x + hx, y + hy)
    if look.get("horns"):
        x, y, rows = HORNS[look["horns"]][0]
        b.put(rows, x + hx + 3, y + hy, look.get("horn"))
    for x, y, rows in look.get("eyes", ()):
        b.put(rows, x + hx, y + hy)
    if look.get("plume"):
        kind, tones = look["plume"]
        x, y, rows = PLUME[kind]
        b.put(rows, x + hx, y + hy, tones)
    if look.get("hat"):
        tones, art = F.HATS[look["hat"]]
        x, y, rows = art["l"]
        b.put(rows, x + hx, y + hy, tones)
    for part in look.get("on", ()):
        x, y, rows, tones = part
        b.put(rows, x + hx, y + hy, tones)
    if wind and over:
        if weapon:
            put(weapon["up"], lean, up, look.get("steel"))
        x, y, rows = RAISED
        b.put(bent(rows), x + lean, y + up)
    for part in look.get("over", ()):
        x, y, rows, tones = part
        b.put(rows, x + lean, y + up, tones)
    return b.pix(pal)


def tones(skin, hair, main, second="8a7a6a", legs="3a3040", boots="2a2028", glow="ffd45a", steel="a8acc4", **more):
    """The colours of one foe; glow is what looks out of helmets, hoods and sockets."""
    pal = F.paint(rgba(skin), rgba(hair), rgba(main), rgba(second), rgba(legs), rgba(boots))
    g = rgba(glow)
    pal.update(y=mix(g, rgba("ffffff"), 0.6), Y=g, G=g, R=rgba("c8584a"), S=rgba("862c34"))
    pal.update({k: v for k, v in metal(steel).items() if k in "6789"})
    for k, v in more.items():
        pal[k] = rgba(v)
    return pal


GLOW2 = lambda x, y: [(x, y, ["Yy", "YY"])]
SLIT = lambda x, y: [(x, y, ["yY"])]
BLACK_EYE = [(2, 7, ["ooo", "oYo", "ooo"])]

LOOKS = {
    # Hearthstead: gravel and moss that got up
    "gravelurk": dict(head="ghoul", body=RAGS, hunch=1, sleeve="bare", eyes=BLACK_EYE, pal=tones("8aa886", "56784e", "46604a", legs="4e5c50", boots="3a463c", glow="d8f08a"),
                      on=[(3, 0, ["..6..7..", ".67.677."], F.hues("6789", [rgba("b4d86b"), rgba("6fae4a"), rgba("478c41"), rgba("214a34")]))]),
    "bellghoul": dict(head="shade", body=[r for r in F.BODY["cloak"]["l"]], hunch=1, legs="cloak", weapon="bell", sleeve="sleeve", steel=metal("d19b2c"), tall=2,
                      pal=tones("8a82a6", "4a4260", "4c4468", legs="2a2638", boots="1e1a2a", glow="ffd45a")),
    "strawling": dict(head="sack", body=F.BODY["vest"]["l"], sleeve="shirt", eyes=[(3, 6, ["o.o", ".o.", "o.o"])], pal=tones("d8bc84", "e8c860", "8a5a3a", "c09a50", legs="6a5a3a", boots="4a3a2a"),
                      over=[(1, 17, ["Y.y", ".Yy", "y.Y"], dict(y=rgba("f0d27a"), Y=rgba("c09a40")))]),
    "bogged": dict(head="skull", body=RIBS, legs="bone", weapon="bow", steel=metal(), sleeve="bone", pal=tones("c8c890", "4f7a44", "5a6a3a", glow="b4f06a"),
                   on=[(2, -1, ["...66.67....", ".6677777667.", "677.88.78877", ".8........7.", "..........8."], F.hues("6789", [rgba("a6d064"), rgba("6fae4a"), rgba("3f7a3c"), rgba("214a34")]))]),
    "goblin_sneak": dict(head="goblin", body=F.BODY["vest"]["l"], sleeve="bare", weapon="dagger", steel=metal(), sit=1, hunch=1, eyes=[(3, 6, ["ooo", "yYo", "YYo"])],
                         pal=tones("8cc070", "4e7a3a", "7c4a31", "c8a878", legs="5a3428", boots="3a2422", glow="ffd45a")),
    "ember_imp": dict(head="imp", body=F.BODY["pelt"]["l"], sleeve="bare", tail=True, horns="imp", horn=F.felt("4a2a34"), sit=1, eyes=GLOW2(3, 6),
                      pal=tones("e2542a", "c8381e", "a32514", legs="a8301a", boots="5a1a1a", glow="ffe07a"),
                      on=[]),
    "ashen_champion": dict(head="helm", body=GRAND, sleeve="plate", weapon="great", steel=metal("a49eaa"), cape=dict(zip("ABCDE", F.cloth(rgba("a8331e")))), plume=("crest", F.felt("e2542a")),
                           pal=tones("d8a080", "3a2a2a", "6a2418", legs="2e2428", boots="1c1418", glow="ff9a3a", steel="5e545e")),
    "bone_rattler": dict(head="skull", body=RIBS, legs="bone", weapon="bow", steel=metal(), sleeve="bone", pal=tones("e2d6b8", "8a7a62", "7a4a3a", glow="f0625a")),
    "crypt_ghoul": dict(head="ghoul", body=RAGS, hunch=1, sleeve="bare", eyes=BLACK_EYE, pal=tones("aab2c6", "4c5468", "4a4e66", legs="3e4256", boots="2c2e40", glow="a8e0ff")),
    "ossuary_knight": dict(head="skull", body=GRAND, legs="bone", sleeve="plate", weapon="sword", steel=metal("c8c0a8"), cape=dict(zip("ABCDE", F.cloth(rgba("5a4a7a")))), pal=tones("eadfc2", "8a7a62", "5a4a7a", glow="ffd45a", steel="a09c98"),
                           on=[(0, -3, ["....999999....", "..9966778899..", ".966777778889.", "96677777788889", "967h77h77h8889", "99999999999999", "99......99889.", "........97889."], None), (1, -7, ["....55......", "...5125.....", "...5125.....", "..512235...."], F.felt("7c5ac0"))]),
    "hollowfolk": dict(head="shade", body=RAGS, sleeve="sleeve", hunch=1, pal=tones("a88ad8", "4e3170", "5e3f8a", legs="3a2560", boots="251a3f", glow="ffffff")),
    "mirror_imp": dict(head="imp", body=F.BODY["pelt"]["l"], sleeve="bare", tail=True, horns="imp", horn=F.felt("c8d4e8"), sit=1, eyes=[(3, 6, ["VV", "VV"])], pal=tones("c8d6e8", "a8bad4", "8a9ab8", legs="98a8c4", boots="66748e", glow="ffffff", V="b85ad8")),
    "echo_knight": dict(head="helm", body=PLATE, sleeve="plate", weapon="sword", steel=metal("9ad8d0"), tall=1, plume=("crest", F.felt("34a99a")), pal=tones("a88ad8", "583c80", "6c4aa0", legs="3e2a62", boots="2a1c44", glow="8af4e4", steel="8078b8")),
    "paradox": dict(head="shade", body=[r for r in F.BODY["robe"]["l"]], legs="robe", sleeve="wide", weapon="staff", steel=dict(metal(), y=rgba("d8fff4"), Y=rgba("71d5c2"), h=rgba("34a99a"), z=rgba("16585a"), w=rgba("2a1c44")), tall=2,
                    pal=tones("a88ad8", "583c80", "5a3f8a", "4ab8a8", glow="8af4e4")),
    "dusk_knight": dict(head="helm", body=PLATE, sleeve="plate", weapon="sword", steel=metal("f0d8a0"), tall=2, cape=dict(zip("ABCDE", F.cloth(rgba("d8702a")))), plume=("sun", F.felt("f2b03a")), pal=tones("d8a080", "3a2a2a", "4a3470", legs="33264e", boots="221a34", glow="ffd45a", steel="6e5c94")),
    "rimeknight": dict(head="helm", body=PLATE, sleeve="plate", weapon="lance", steel=metal("c4e8f4"), behind=True, tall=2, cape=dict(zip("ABCDE", F.cloth(rgba("5a8ab4")))), plume=("spike", F.felt("dff2fa")), pal=tones("d8e8f4", "8ab0cc", "4a7aa4", legs="3a5e84", boots="2a4260", glow="aef4ff", steel="a8c8dc")),
    "pickpocket": dict(head="hood", body=F.BODY["vest"]["l"], sleeve="shirt", weapon="dagger", steel=metal(), hunch=1, pal=tones("d9a06e", "2a2440", "4a3a6a", "8a7a9a", legs="2e2a44", boots="1c1826"),
                       eyes=[(1, 8, ["oooo", "wyYo", "oooo"])],
                       back=[(10, 10, ["...44....", "..4RR4...", "..4114...", ".411224..", "41122234.", "412222334", "412222334", "412223334", ".4223334.", "..44444.."], dict(F.hues("1234", [rgba("e8d8b0"), rgba("c4a878"), rgba("947a52"), rgba("4a3826")]), R=rgba("c23a44")))]),
    "masker": dict(head="hood", body=F.BODY["coat"]["l"], legs="coat", weapon="dagger", steel=metal("e8c850"), hat="tricorn", pal=tones("f2c9a5", "3a2430", "8a2f4c", "e8c8a0", legs="2c1a28", boots="1c1018"),
                   on=[(x, y, rows, F.FACE["mask_plain"][0]) for (x, y, rows) in F.FACE["mask_plain"][1]["l"]]),
}
PAPER_HAT = (0, -5, [".......55.......", "......5125......", ".....511225.....", "....51112225....", "..551111222355..", ".51111122223335.", "5111111222233335", ".55555555555555."], F.felt("e8dcc0", gleam=0.7))
LOOKS["page_soldier"] = dict(head="doll", body=F.BODY["scarf"]["l"], sleeve="sleeve", weapon="lance", behind=True, steel=dict(metal("3a3448"), **F.hues("1234", [rgba("ffe08a"), rgba("e0b040"), rgba("b8842a"), rgba("6a4a1c")])),
                             eyes=[(3, 7, ["oo", "oo", "oo"])], on=[PAPER_HAT], pal=tones("f8f0dc", "c8bc9c", "e4d8bc", "c8bc9c", legs="d0c4a4", boots="8a7e66"))
# he has watched the mill for so long that his hat has grown into his head
STOVEPIPE = (0, -9, ["..55555555...", ".5122222335..", ".5122222335..", ".5112222335..", ".5122222335..", ".5122222335..", ".5122222335..", ".9677777889..", ".9677777889..",
                      "555555555555.", "5112222222335", ".55555555555."], dict(F.felt("54382a"), **F.hues("6789", [rgba("ffe9a0"), rgba("e0b040"), rgba("a87a28"), rgba("5a3a18")])))
LOOKS["overseer"] = dict(head="doll", body=F.BODY["coat"]["l"], legs="coat", sleeve="sleeve", weapon="cane", tall=2,
                         steel=dict(metal(), y=rgba("d8fff4"), Y=rgba("71d5c2"), h=rgba("d19b2c"), z=rgba("7a5218"), w=rgba("ffffff")),
                         eyes=[(6, 5, ["ooo", ".w.", ".o."]), (1, 5, ["oo..", ".ZGG", "ZyYG", "ZYyG", ".ZGG", "..Z."])],
                         on=[STOVEPIPE, (-1, 9, [".55.555.55..", "511211222355", "5.5555555535", "..........5."], F.felt("c8b8a8"))],
                         pal=tones("e4b494", "6a4a34", "6e4a34", "d8b888", legs="3a2a22", boots="1e1612", Z="7a5218", G="f2ca5c", Y="b8f0e4", y="ffffff"),
                         over=[(4, 18, ["Z....", ".G..Z", "..GZ."], dict(Z=rgba("a87a28"), G=rgba("ffe08a")))])
F.ARMS["bone"] = {"l": ["dbbd", ".dbd", ".dbd", ".dbd", "dbbd"]}
F.SLEEVES["bone"] = str.maketrans("ABCDEabcd", "bbcddbbcd")


def picture(eid, pose):
    """Facing right, on a sheet whose middle is between the feet and whose last rows but two are the soles."""
    p = fiend(LOOKS[eid], pose)
    q = Pix(p.w + 2, 15 + 24)
    # turn it over about the feet (column 16 + 8 of the sheet)
    for y in range(q.h):
        for x in range(p.w):
            c = p.p[x, y]
            if c[3]:
                q.set(2 * 24 - 1 - x, y, c)
    return q
