"""The little people: heads, hair, clothes, arms and legs as small drawings that fit each other.

Every part is a grid of characters, 16 wide, in the coordinates of one figure (hair from y = 0, chin at 12,
shoulders at 13, soles at 22). The light comes from the top left, shadows lean toward violet, and every part
carries its own line, in its own colour, instead of one black line round everything:

    1 2 3 4 5   hair: shine, light, middle, deep, line        p q r   trousers       s t u   boots
    a b c d     skin: light, plain, shade, line               e i w   eye, its lower half, the light in it
    A B C D E   the main cloth, light to line                 m n     mouth, blush
    F G H I J   the second cloth (scarf, trim, shirt)         g h z   gold     l k   leather
    6 7 8 9     steel, light to line                          o       ink

hero.py cuts these into layers the game can tint; people.py paints them for everybody else.
"""

from px import Pix, rgba, mix

W, H = 16, 24
# where a figure stands on its picture: room for hats above it and for sticks beside it
PAD_X, PAD_Y = 5, 11
PIC_W, PIC_H = W + 2 * PAD_X, 23 + PAD_Y + 1

INK = rgba("1b1426")


# --- colours -------------------------------------------------------------------------------------------------

def shade(c, k):
    """Darker by k, and a little bluer with it."""
    f = 1 - k
    return tuple(int(round(max(0, min(255, c[i] * f + (34, 20, 62)[i] * k * 0.42)))) for i in range(3)) + (255,)


def light(c, k):
    """Lighter by k, and a little warmer with it. What is nearly black gets a cool gleam instead."""
    dark = max(0.0, 1 - max(c[:3]) / 90.0)
    warm = tuple(255 * (1 - dark) + v * dark for v in (190, 180, 235))
    warm = (warm[0], warm[1] - 9 * (1 - dark), warm[2] - 40 * (1 - dark))
    return tuple(int(round(c[i] + (warm[i] - c[i]) * k)) for i in range(3)) + (255,)


def cloth(c, gleam=0.24):
    """Five tones of one colour: light, plain, shade, deep, line."""
    return [light(c, gleam), c, shade(c, 0.2), shade(c, 0.42), shade(c, 0.72)]


def hues(chars, tones):
    return dict(zip(chars, tones))


STEEL = [rgba("eef0fa"), rgba("b4b8d0"), rgba("7e80a0"), rgba("35334e")]
GOLD = [rgba("fff0a3"), rgba("e8b840"), rgba("9c6a1c")]
LEATHER = [rgba("8a5232"), rgba("54301f")]


def paint(skin, hair, main, second, legs, boots, eye=None):
    """The colour of every character for one person."""
    pal = {"o": INK, "w": rgba("ffffff")}
    pal.update(hues("12345", [light(hair, 0.38), light(hair, 0.06), shade(hair, 0.2), shade(hair, 0.42), shade(hair, 0.7)]))
    pal.update(hues("abcd", [light(skin, 0.4), skin, mix(shade(skin, 0.14), rgba("d87a70"), 0.14), shade(mix(skin, rgba("a04a4a"), 0.3), 0.46)]))
    pal.update(hues("ABCDE", cloth(main)))
    pal.update(hues("FGHIJ", cloth(second)))
    pal.update(hues("pqr", [legs, shade(legs, 0.24), shade(legs, 0.6)]))
    pal.update(hues("stu", [boots, shade(boots, 0.26), shade(boots, 0.6)]))
    pal.update(hues("6789", STEEL))
    pal.update(hues("ghz", GOLD))
    pal.update(hues("lk", LEATHER))
    eye = eye or rgba("2a1e38")
    pal["e"] = eye
    pal["i"] = light(eye, 0.3)
    pal["m"] = shade(mix(skin, rgba("b03a40"), 0.55), 0.24)
    pal["n"] = mix(skin, rgba("f0605e"), 0.42)
    return pal


# --- a sheet of characters ------------------------------------------------------------------------------------

class Board:
    """Characters on a sheet with room round the figure; the last one drawn wins, '_' rubs out."""

    def __init__(self, w=PIC_W, h=PIC_H, x=PAD_X, y=PAD_Y):
        self.w, self.h, self.x, self.y = w, h, x, y
        self.cell = [[None] * w for _ in range(h)]

    def put(self, rows, x=0, y=0, pal=None, only=None):
        for r, row in enumerate(rows):
            for c, ch in enumerate(row):
                if ch in ". ":
                    continue
                cx, cy = self.x + x + c, self.y + y + r
                if 0 <= cx < self.w and 0 <= cy < self.h:
                    if only and (self.cell[cy][cx] is None or self.cell[cy][cx][0] not in only):
                        continue
                    self.cell[cy][cx] = None if ch == "_" else (ch, pal)

    def dot(self, x, y, ch, pal=None):
        self.put([ch], x, y, pal)

    def flipped(self):
        b = Board(self.w, self.h, self.w - self.x - W, self.y)
        b.cell = [row[::-1] for row in self.cell]
        return b

    def pix(self, pal):
        p = Pix(self.w, self.h)
        for y, row in enumerate(self.cell):
            for x, c in enumerate(row):
                if c:
                    col = (c[1] or pal)[c[0]] if c[1] is None or c[0] in c[1] else pal[c[0]]
                    p.set(x, y, col)
        return p


def widened(rows):
    """The same drawing two columns broader, for people who are broader."""
    return [r[:7] + r[6] + r[7:9] + r[9] + r[9:] for r in rows]


# --- heads ------------------------------------------------------------------------------------------------------
# 13 rows from y = 0. The face is left plain; eyes and the rest of it go on top (FACE below).

HEAD = {
    # a mop with a fringe
    "short": {
        "d": [
            ".....555555.....",
            "...5522222355...",
            "..522212222335..",
            ".52211222222345.",
            ".52122222222345.",
            ".52222322232345.",
            ".52232423323345.",
            ".53324b43b43345.",
            ".534bbbbbbbb435.",
            ".554bbbbbbbc455.",
            "..5bbbbbbbbcc5..",
            "...dcbbbbbccd...",
            "....ddccccdd....",
        ],
        "u": [
            ".....555555.....",
            "...5522222355...",
            "..522212222335..",
            ".52211222222345.",
            ".52122222222345.",
            ".52222222222345.",
            ".52222222223345.",
            ".52223222233345.",
            ".52232223223445.",
            ".53232232234435.",
            "..532332334445..",
            "...5434434455...",
            ".....544445.....",
        ],
        "l": [
            "....555555......",
            "..5522222255....",
            ".522212222335...",
            ".5221122222335..",
            "522122222222345.",
            "522222222222345.",
            "523222322223345.",
            "534b43432233345.",
            ".5bbbb44b323445.",
            ".dbbbbbbcb33445.",
            ".dbbbbbbbc4455..",
            "..dbbbbbcc555...",
            "...dcccccd......",
        ],
    },
    # parted on one side and combed
    "neat": {
        "d": [
            ".....555555.....",
            "...5522222355...",
            "..522222212235..",
            ".52222222212345.",
            ".52222222222345.",
            ".53222222223345.",
            ".53332222233445.",
            ".534443333bb435.",
            ".534bbbbbbbb435.",
            ".554bbbbbbbc455.",
            "..5bbbbbbbbcc5..",
            "...dcbbbbbccd...",
            "....ddccccdd....",
        ],
        "u": [
            ".....555555.....",
            "...5522222355...",
            "..522222212235..",
            ".52222222212345.",
            ".52222222222345.",
            ".52222222222345.",
            ".52222222223345.",
            ".52222222233345.",
            ".53222222333445.",
            ".53332333334445.",
            "..533333444445..",
            "...5555555555...",
            ".....dccccd.....",
        ],
        "l": [
            "....555555......",
            "..5522222255....",
            ".522122222335...",
            ".5211222222335..",
            "522222222222345.",
            "532222222222345.",
            "533322222233345.",
            ".5b43333333345..",
            ".5bbbb44c33445..",
            ".dbbbbbbcb3445..",
            ".dbbbbbbbc445...",
            "..dbbbbbcc55....",
            "...dcccccd......",
        ],
    },
    # past the shoulders, parted in the middle; the ends hang in front (LOCKS)
    "long": {
        "d": [
            ".....555555.....",
            "...5522232355...",
            "..522122322235..",
            ".52211223222345.",
            ".52122234222345.",
            ".5222234b422345.",
            ".522234bbb42345.",
            ".52234bbbbb4345.",
            ".5234bbbbbbb435.",
            ".5234bbbbbbc435.",
            ".52345bbbbcc545.",
            ".5234dcbbbcd445.",
            ".523455dccd5445.",
        ],
        "u": [
            ".....555555.....",
            "...5522232355...",
            "..522122322235..",
            ".52211223222345.",
            ".52122223222345.",
            ".52222223222345.",
            ".52222222222345.",
            ".52222222222345.",
            ".52222322223345.",
            ".52232322323445.",
            ".52232222323445.",
            ".52232232323445.",
            ".52232232233445.",
        ],
        "l": [
            "....555555......",
            "..5522222255....",
            ".522212222335...",
            ".5221122222335..",
            "522122222222345.",
            "5222322222222345",
            ".543232222222345",
            ".5b4432222222345",
            ".5bbbb432222345.",
            ".dbbbbb43222345.",
            ".dbbbbbc4322345.",
            "..dbbbbc4322345.",
            "...dccd54322345.",
        ],
    },
    # drawn back from the face; where the knot sits is in KNOTS
    "tied": {
        "d": [
            ".....555555.....",
            "...5522232355...",
            "..522122322335..",
            ".52212223222345.",
            ".52122234222345.",
            ".52222344322345.",
            ".5222344b432345.",
            ".52344bbbb43345.",
            ".534bbbbbbbb435.",
            ".55dbbbbbbbcd55.",
            "..dbbbbbbbbccd..",
            "...dcbbbbbccd...",
            "....ddccccdd....",
        ],
        "u": [
            ".....555555.....",
            "...5522222355...",
            "..522122222335..",
            ".52212222223345.",
            ".52122232222345.",
            ".52222232223345.",
            ".52322232323345.",
            ".53232232233445.",
            ".53323232334445.",
            "..533333334445..",
            "...5544444455...",
            "....dbbbbccd....",
            ".....ddccdd.....",
        ],
        "l": [
            "....555555......",
            "..5522222255....",
            ".522212222335...",
            ".5221122222335..",
            "522122222222345.",
            "522222332222345.",
            "534323222333345.",
            ".5b443233333445.",
            ".5bbbb4b333445..",
            ".dbbbbbcb4445...",
            ".dbbbbbbbc55....",
            "..dbbbbbccd.....",
            "...dcccccd......",
        ],
    },
    # up and in all directions
    "spiky": {
        "d": [
            "...5..555..5....",
            "..5255222552555.",
            "..5222222222235.",
            ".52212222222345.",
            "5521122222222345",
            ".52122222223345.",
            ".52232322323345.",
            ".53243b43b43435.",
            ".545bbbbbbbb455.",
            "..54bbbbbbbc45..",
            "..5bbbbbbbbcc5..",
            "...dcbbbbbccd...",
            "....ddccccdd....",
        ],
        "u": [
            "...5..555..5....",
            "..5255222552555.",
            "..5222222222235.",
            ".52212222222345.",
            "5521122222222345",
            ".52122222223345.",
            ".52222222223345.",
            ".52222232223345.",
            ".53223222323445.",
            ".55232232334455.",
            "..553433434455..",
            "....55454455....",
            ".....dccccd.....",
        ],
        "l": [
            "..5..555.555....",
            ".525522255235...",
            ".522222222222555",
            "5221222222222345",
            "522122222222345.",
            "5222222222223455",
            "522323222323345.",
            "534b4343323345..",
            ".5bbbb44b323455.",
            ".dbbbbbbcb34455.",
            ".dbbbbbbbc455...",
            "..dbbbbbcc55....",
            "...dcccccd......",
        ],
    },
    # a shine on top and a wreath of hair below it
    "bald": {
        "d": [
            "................",
            ".....dddddd.....",
            "...ddbbbbbbdd...",
            "..dbbaabbbbbcd..",
            "..dbabbbbbbbcd..",
            ".5dbbbbbbbbbcd5.",
            ".53bbbbbbbbbc35.",
            ".523bbbbbbbb335.",
            ".534bbbbbbbb435.",
            ".554bbbbbbbc455.",
            "..5bbbbbbbbcc5..",
            "...dcbbbbbccd...",
            "....ddccccdd....",
        ],
        "u": [
            "................",
            ".....dddddd.....",
            "...ddbbbbbbdd...",
            "..dbbaabbbbbcd..",
            "..dbabbbbbbbcd..",
            ".5dbbbbbbbbccd5.",
            ".53bbbbbbbbcc35.",
            ".5233bbbbcc3345.",
            ".52222333333345.",
            ".53222222333445.",
            "..532322334445..",
            "...5555445555...",
            ".....dccccd.....",
        ],
        "l": [
            "................",
            "....ddddddd.....",
            "..ddbbbbbbbdd...",
            ".dbbaabbbbbbcd..",
            ".dbabbbbbbbbccd.",
            "dbbbbbbbbbbbccd.",
            "dbbbbbbbbbb3335.",
            ".dbbbbbbb322345.",
            ".dbbbbbbb223345.",
            ".dbbbbbbcb23445.",
            ".dbbbbbbbc4455..",
            "..dbbbbbcc55....",
            "...dcccccd......",
        ],
    },
    # a cloud of curls
    "curly": {
        "d": [
            "....55555555....",
            "..552212223255..",
            ".52212232232235.",
            "5221223221223345",
            "5212232122232345",
            "5222122322322345",
            "5232232234233345",
            "52234b43b4323345",
            "5232bbbbbbbb3345",
            "5324bbbbbbbc4345",
            ".535bbbbbbcc545.",
            "..5dcbbbbbccd5..",
            "....ddccccdd....",
        ],
        "u": [
            "....55555555....",
            "..552212223255..",
            ".52212232232235.",
            "5221223221223345",
            "5212232122232345",
            "5222122322322345",
            "5232232232233345",
            "5223122322323345",
            "5232232232332345",
            "5323223233233445",
            ".53233233434445.",
            "..554434434455..",
            "....55555555....",
        ],
        "l": [
            "...55555555.....",
            ".5522122232555..",
            "522122322322335.",
            "5212232212232345",
            "5221223221223345",
            "5222122322322345",
            "5432232232233345",
            ".5b4343232323345",
            ".5bbbb4323232345",
            ".dbbbbbc32323345",
            ".dbbbbbbc433455.",
            "..dbbbbbcc555...",
            "...dcccccd......",
        ],
    },
    # shaved at the sides, a crest along the middle
    "crest": {
        "d": [
            "......5555......",
            "....55221355....",
            "...5222122345...",
            "..d5221222345d..",
            ".dc5221222345cd.",
            ".dbb52222345bcd.",
            ".dbbb532345bbcd.",
            ".dbbbb5345bbbcd.",
            ".dbbbbbbbbbbbcd.",
            ".ddbbbbbbbbbcdd.",
            "..dbbbbbbbbbcd..",
            "...dcbbbbbccd...",
            "....ddccccdd....",
        ],
        "u": [
            "......5555......",
            "....55221355....",
            "...5222122345...",
            "..d5221222345d..",
            ".db5221222345cd.",
            ".dbb5222223455d.",
            ".dbb5222223455d.",
            ".dbb5222223455d.",
            ".dbbb52222345cd.",
            ".ddbb52223345dd.",
            "..dbb52233345d..",
            "...dd52333455...",
            "....5223334455..",
        ],
        "l": [
            "...55555555.....",
            ".55222122222355.",
            "5221222122222345",
            ".543222222222345",
            ".dc5543322222345",
            ".dbbbb5543322345",
            "dbbbbbbbb5543345",
            "dbbbbbbbbbbc5345",
            ".dbbbbbbbbbbc545",
            ".dbbbbbbcdbbc545",
            ".dbbbbbbbcccd55.",
            "..dbbbbbbccd55..",
            "...dcccccdd.....",
        ],
    },
    # the hood is up: nothing but cloth round a face in the shade
    "hood": {
        "d": [
            ".....EEEEEE.....",
            "...EEABBBBCEE...",
            "..EAABBBBBBCDE..",
            ".EAABBBBBBBBCDE.",
            ".EABBBCCCCBBCDE.",
            ".EABBDDEEDDCCDE.",
            ".EABDEEEEEEDCDE.",
            ".EABEc4c4c4ECDE.",
            ".EABEccccccECDE.",
            ".EABEbbbbbbECDE.",
            ".EBBEbbbbbcECDE.",
            "..EBDEcbbcEDDE..",
            "...EDDEEEEDDE...",
        ],
        "u": [
            ".....EEEEEE.....",
            "...EEABBBBCEE...",
            "..EAABBBBBBCDE..",
            ".EAABBBBBBBBCDE.",
            ".EABBBBBBBBBCDE.",
            ".EABBBBBBBBCCDE.",
            ".EABBBBCBBBCCDE.",
            ".EABBBBCBBBCCDE.",
            ".EABBBBCBBBCCDE.",
            ".EBBBBBCBBCCDDE.",
            ".EBBBBCCBBCCDDE.",
            "..EBBBCCBCCDDE..",
            "...EEBCCCCDEE...",
        ],
        "l": [
            "....EEEEEE......",
            "..EEABBBBCEE....",
            ".EAABBBBBBBCE...",
            ".EABBBBBBBBBCE..",
            "EABBBBBBBBBBBDE.",
            "EABDDCBBBBBBCDE.",
            "EADEEDCBBBBBCCDE",
            ".EEcc4DBBBBBCCDE",
            ".EccccEBBBBBCDE.",
            ".dbbbbEBBBBCCDE.",
            ".dbbbbEBBBBCDE..",
            "..dbbbEBBCCDE...",
            "...dccEEDDEE....",
        ],
    },
}

# hair that goes on below the chin: drawn over the shoulders, from y = 13 on
LOCKS = {
    "long": {
        "d": [
            ".5235......5345.",
            ".5234......4345.",
            "..534......445..",
            "...55......55...",
        ],
        "u": [
            "..523223223445..",
            "..523323223445..",
            "..532332334445..",
            "...5433433455...",
            "....55555555....",
        ],
        "l": [
            "......55322345..",
            ".......5332345..",
            ".......5323445..",
            "........533445..",
            ".........5555...",
        ],
    },
    # two plaits with a ribbon at the end of each; they start two rows higher, beside the cheeks
    "braids": {
        "d": [
            ".525........525.",
            ".5325......5235.",
            ".5235......5325.",
            ".5325......5235.",
            ".5GF5......5GH5.",
            "..525......525..",
            "...5........5...",
        ],
        "u": [
            "................",
            ".525........525.",
            ".5235......5235.",
            ".5325......5325.",
            ".5235......5235.",
            ".5GF5......5GH5.",
            "..525......525..",
        ],
        "l": [
            "................",
            ".......525......",
            ".......5235.....",
            ".......5325.....",
            ".......5235.....",
            ".......5GF5.....",
            "........525.....",
        ],
    },
    # one tail over the back
    "tail": {
        "d": [
            "............535.",
            "............545.",
            "............55..",
        ],
        "u": [
            "......GGHH......",
            ".....522235.....",
            ".....522345.....",
            ".....532345.....",
            "......5345......",
            ".......55.......",
        ],
        "l": [
            "...........GH...",
            "..........52235.",
            "..........52345.",
            "...........5345.",
            "...........535..",
            "............5...",
        ],
    },
}

# where the hair is tied up: (x, y, rows)
KNOTS = {
    "top": {
        "d": (5, -4, ["..555.", ".52235", ".52345", "553455"]),
        "u": (5, -4, ["..555.", ".52235", ".52345", "553455"]),
        "l": (8, -3, [".555..", "522355", "523445", "553455"]),
    },
    "back": {
        "d": None,
        "u": (5, 7, [".5555.", "522235", "521235", "523345", ".5555."]),
        "l": (12, 5, [".55.", "5225", "5215", "5345", ".55."]),
    },
}


# --- faces -------------------------------------------------------------------------------------------------------
# (x, y, rows) from the front and from the left. Eyes are two wide and three tall.

EYES = {
    "open": {"d": [(4, 8, ["ee", "we", "ie"]), (10, 8, ["ee", "we", "ie"])], "l": [(3, 8, ["ee", "we", "ie"])]},
    # under brows of their own hair
    "brow": {"d": [(3, 7, ["444", ".ee", ".we"]), (10, 7, ["444", "ee.", "we."])], "l": [(2, 7, ["444", ".ee", ".we"])]},
    "old": {"d": [(4, 8, ["22", "ee", "we"]), (10, 8, ["22", "ee", "we"])], "l": [(2, 8, ["222", ".ee", ".we"])]},
    "shut": {"d": [(4, 10, ["dd"]), (10, 10, ["dd"])], "l": [(2, 10, ["ddd"])]},
    "small": {"d": [(5, 9, ["e", "e"]), (10, 9, ["e", "e"])], "l": [(3, 9, ["e", "e"])]},
}


MOUTH = {"d": (7, 11, ["mm"]), "l": (3, 11, ["mm"])}
BLUSH = {"d": [(3, 10, ["n"]), (12, 10, ["n"])], "l": [(5, 10, ["nn"])]}


# --- bodies --------------------------------------------------------------------------------------------------------
# From y = 13. Six rows of a shirt or tunic; coats, robes and skirts go on to the ground and bring their own hem.

BODY = {
    "tunic": {
        "d": [
            "....EAdccdCE....",
            "...EABBddBCDE...",
            "...EBBBBBBCDE...",
            "...EBBBBBCCDE...",
            "...ElllghlkkE...",
            "....EBBBCCDE....",
        ],
        "u": [
            "....EABBBBCE....",
            "...EABBBBBCDE...",
            "...EBBBCBBCDE...",
            "...EBBBCBCCDE...",
            "...ElllllkkkE...",
            "....EBBBCCDE....",
        ],
        "l": [
            "....EABBCE......",
            "....EBBBBCE.....",
            "....EBBBBCDE....",
            "....EBBBCCDE....",
            "....EghllkkE....",
            "....EBBBCCDE....",
        ],
    },
    # shirt and scarf, what everybody has on who carries a lantern
    "scarf": {
        "d": [
            "...JFGGGGGGHJ...",
            "...EJHGGGHIJE...",
            "...EBBBBBBCDE...",
            "...EBBBBBCCDE...",
            "...ElllghlkkE...",
            "....EBBBCCDE....",
        ],
        "u": [
            "...JFGGGGGGHJ...",
            "...EJHHIIHHJE...",
            "...EBBBCBBCDE...",
            "...EBBBCBCCDE...",
            "...ElllllkkkE...",
            "....EBBBCCDE....",
        ],
        "l": [
            "....JFGGGHJ.....",
            "....JHGGHHIJ....",
            "....EBBBBCDE....",
            "....EBBBCCDE....",
            "....EghllkkE....",
            "....EBBBCCDE....",
        ],
    },
    # a waistcoat over a shirt with its sleeves showing
    "vest": {
        "d": [
            "....JFGFFGHJ....",
            "...EAJGGGHJDE...",
            "...EABJGHJCDE...",
            "...EBBCghCCDE...",
            "...EBBCEECCDE...",
            "....EBCghCDE....",
        ],
        "u": [
            "....JFGGGGHJ....",
            "...EABBBBBCDE...",
            "...EBBBCBBCDE...",
            "...EBBBCBCCDE...",
            "...EDDhghDDDE...",
            "....EBBBCCDE....",
        ],
        "l": [
            "....JFGGHJ......",
            "....JGABBCE.....",
            "....JABBBCDE....",
            "....EgBBCCDE....",
            "....EBBBCCDE....",
            "....EgBCCDE.....",
        ],
    },
    # bib and braces, trousers of the same cloth
    "overalls": {
        "d": [
            "....JFdccdHJ....",
            "...JGBGddGBHJ...",
            "...JGBBBBBCHJ...",
            "...JGgABBCgHJ...",
            "...EBBCCCCCDE...",
            "....EBBBCCDE....",
        ],
        "u": [
            "....JFGGGGHJ....",
            "...JGBGGGGBHJ...",
            "...JGGBGGBHHJ...",
            "...JGGgBBgHHJ...",
            "...EBBBBBBCDE...",
            "....EBBBCCDE....",
        ],
        "l": [
            "....JFGGHJ......",
            "....JGGBGHJ.....",
            "....EBBGBHHJ....",
            "....EABgBHHJ....",
            "....EBBBBCDE....",
            "....EBBBCCDE....",
        ],
    },
    # a breastplate over a coat of mail, the main cloth below it
    "armour": {
        "d": [
            "....97777889....",
            "...9767777889...",
            "...9667778889...",
            "...9777788889...",
            "...ElllghlkkE...",
            "....EBBBCCDE....",
        ],
        "u": [
            "....97777889....",
            "...9767777889...",
            "...9677778889...",
            "...9777888889...",
            "...ElllllkkkE...",
            "....EBBBCCDE....",
        ],
        "l": [
            "....977789......",
            "....9677789.....",
            "....96777889....",
            "....97778889....",
            "....EghllkkE....",
            "....EBBBCCDE....",
        ],
    },
    # a thick collar of fur, a leather belt and a kilt
    "furs": {
        "d": [
            "..JFGFGGFGGHIJ..",
            "..JGGHGGHGHIIJ..",
            "...JHIHHIHHIJ...",
            "...EBBBBBCCDE...",
            "...ElllghlkkE...",
            "...EBCBBCBCDE...",
            "....EDEDDEDE....",
        ],
        "u": [
            "..JFGFGGFGGHIJ..",
            "..JGGHGGHGHIIJ..",
            "..JGHGGHGGHIIJ..",
            "...JHIHHIHHIJ...",
            "...ElllllkkkE...",
            "...EBCBBCBCDE...",
            "....EDEDDEDE....",
        ],
        "l": [
            "...JFGFGGHIJ....",
            "...JGGHGGHHIJ...",
            "....JHIHHIHJ....",
            "....EBBBCCDE....",
            "....EghllkkE....",
            "....EBCBCCDE....",
            ".....EDEDDE.....",
        ],
    },
    # a jacket open over a shirt
    "jacket": {
        "d": [
            "....EAFddFCE....",
            "...EAAFGGFBCE...",
            "...EBBEGHEBDE...",
            "...EBBEGHEBDE...",
            "...EBBEghEBDE...",
            "....EBErrEDE....",
        ],
        "u": [
            "....EABBBBCE....",
            "...EABBBBBCDE...",
            "...EBBBCBBCDE...",
            "...EBBBCBBCDE...",
            "...EBBBCBCCDE...",
            "....EBBCBCDE....",
        ],
        "l": [
            "....EFABCE......",
            "....EGABBCE.....",
            "....EGABBCDE....",
            "....EHBBBCDE....",
            "....EgBBCCDE....",
            "....EHBBCCDE....",
        ],
    },
    # a long coat, buttoned to the belt and open below it
    "coat": {
        "d": [
            "....EAFGGHCE....",
            "...EAAEFHEBCE...",
            "...EBBBEEBBDE...",
            "...EBBBgBBCDE...",
            "...ElllghlkkE...",
            "...EBBBECBCDE...",
            "...EBBCrDBCDE...",
            "...EBCDrECCDE...",
            "...EEEErrEEEE...",
        ],
        "u": [
            "....EABBBBCE....",
            "...EABBBBBCDE...",
            "...EBBBCBBCDE...",
            "...EBBBCBCCDE...",
            "...EllghhgkkE...",
            "...EBBBDCBCDE...",
            "...EBBBECBCDE...",
            "...EBBCECCCDE...",
            "...EEEEEEEEEE...",
        ],
        "l": [
            "....EFABCE......",
            "....EABBBCE.....",
            "....EBBBBCDE....",
            "....EgBBCCDE....",
            "....EghllkkE....",
            "....EBBBBCDE....",
            "....EBBBCCDE....",
            "....rEBBCCDDE...",
            "....rrEEEEEEE...",
        ],
    },
    # to the ground, with a sash and a border
    "robe": {
        "d": [
            "....EFGGGGHE....",
            "...EABFGHBCDE...",
            "...EBBBGBBCDE...",
            "...EBBBGBCCDE...",
            "...JGGGghHHIJ...",
            "...EABBGBCCDE...",
            "..EABCBGBBCCDE..",
            "..EABCBGBCBCDE..",
            "..JFGGGGGHHHIJ..",
            "..JJJJJJJJJJJJ..",
        ],
        "u": [
            "....EFGGGGHE....",
            "...EABGHHBCDE...",
            "...EBBBBBBCDE...",
            "...EBBBCBCCDE...",
            "...JGGGGGHHIJ...",
            "...EABBCBBCDE...",
            "..EABCBBCBCCDE..",
            "..EABCBBCBCCDE..",
            "..JFGGGGGHHHIJ..",
            "..JJJJJJJJJJJJ..",
        ],
        "l": [
            "....EFGGHE......",
            "....EGABBCE.....",
            "....EGBBBCDE....",
            "....EGBBCCDE....",
            "....JgGGGHIJ....",
            "....EGBBBCDE....",
            "...EGBBCBCCDE...",
            "...EGBBCBCCDE...",
            "...JFGGGGHHIJ...",
            "...JJJJJJJJJJ...",
        ],
    },
    # a bodice, a ribbon at the waist and a wide skirt
    "dress": {
        "d": [
            "....EAdccdCE....",
            "...EABBddBCDE...",
            "....EBBBBCDE....",
            "....EBBBBCDE....",
            "....JGGGGHHJ....",
            "...EABBBBBCDE...",
            "..EABBCBBCBCDE..",
            "..EABCBBBCBCDE..",
            "..EEEEEEEEEEEE..",
        ],
        "u": [
            "....EABBBBCE....",
            "...EABBBBBCDE...",
            "....EBBCBCDE....",
            "....EBBCBCDE....",
            "....JGGHGGHJ....",
            "...EABBHHBBCDE..",
            "..EABBCHHCBCDE..",
            "..EABCBBBCBCDE..",
            "..EEEEEEEEEEEE..",
        ],
        "l": [
            "....EABBCE......",
            "....EBBBBCE.....",
            ".....EBBBCE.....",
            ".....EBBBCE.....",
            ".....JGGGHJ.....",
            "....EABBBBCE....",
            "...EABCBBCBCE...",
            "...EABCBBCBDE...",
            "...EEEEEEEEEE...",
        ],
    },
    # nothing on but fur, lighter at the belly
    "pelt": {
        "d": [
            "....52222235....",
            "...5212bb2335...",
            "...522bbbb235...",
            "...522bbbb335...",
            "...522bbbc335...",
            "....522cc335....",
        ],
        "u": [
            "....52222235....",
            "...5212222335...",
            "...5222222235...",
            "...5222232335...",
            "...5222222335...",
            "....52222335....",
        ],
        "l": [
            "....52222 5.....".replace(" ", "3"),
            "....5b2222 5....".replace(" ", "3"),
            "....5bb222235...",
            "....5bb222335...",
            "....5bb222335...",
            "....5cb22335....",
        ],
    },
    # one half of each colour, with bells on the points
    "motley": {
        "d": [
            "..gJFGgBCEgHJg..",
            "...JGHHABBCDE...",
            "...JGHHABBCDE...",
            "...EBBCFGGHIJ...",
            "...ElllghlkkJ...",
            "...EgBEFgJGgJ...",
        ],
        "u": [
            "..gEABgGHJgCEg..",
            "...EABBFGGHIJ...",
            "...EABBFGGHIJ...",
            "...JGHHABBCDE...",
            "...JlllllkkkE...",
            "...JgHJBgECgE...",
        ],
        "l": [
            "...gJGgBCgE.....",
            "....JGHBBCE.....",
            "....JGHBBBCE....",
            "....EBBGGHHJ....",
            "....JghllkkJ....",
            "....EgBJgHJg....",
        ],
    },
    # a cloak over both shoulders and what is worn below it showing in the gap
    "cloak": {
        "d": [
            "...EEABghBCEE...",
            "..EAABCEECBCDE..",
            "..EABCEFGECBDE..",
            "..EABCEGHECBDE..",
            "..EABCElkECBDE..",
            "..EABCEGHECBDE..",
            "..EBBCErrECCDE..",
            "..EBCDErrECDDE..",
            "...EEEErrEEEE...",
        ],
        "u": [
            "...EEABBBBCEE...",
            "..EAABBCBBBCDE..",
            "..EABBBCBBBCDE..",
            "..EABBBCBCBCDE..",
            "..EABCBBBCBCDE..",
            "..EABCBBBCBCDE..",
            "..EBBCBBBCCCDE..",
            "..EBCCBBCCCDDE..",
            "...EEEEEEEEEE...",
        ],
        "l": [
            "....EABBCEE.....",
            "...EABBBBBCE....",
            "...EBBCBBCBDE...",
            "...EBBCBBCBDE...",
            "...EBCBBBCBDE...",
            "...EBCBBCBCDE...",
            "...EBCBBCBCDE...",
            "....ECBBCBCDE...",
            ".....EEEEEEE....",
        ],
    },
}
# those that end at the hips and leave the legs to be seen
SHORT = ("tunic", "scarf", "vest", "overalls", "armour", "jacket", "furs", "motley", "pelt")

# --- arms -------------------------------------------------------------------------------------------------------------
# hanging down from y = 14: the one on the left of the picture, the one on the right, and the near one from the side

ARMS = {
    "sleeve": {"dl": ["EB.", "EBC", "EBD", "EDE", "dcd"], "dr": [".CE", "BDE", "CDE", "EDE", "dcd"], "l": ["DABC", "DABE", "DABE", "DBCE", ".bcd"]},
    "shirt": {"dl": ["JG.", "JGH", "JGI", "JIJ", "dcd"], "dr": [".HJ", "GIJ", "HIJ", "JIJ", "dcd"], "l": ["IFGH", "IFGJ", "IFGJ", "IGHJ", ".bcd"]},
    "bare": {"dl": ["EB.", "EDE", "dbc", "dbd", "dcd"], "dr": [".CE", "EDE", "bcd", "dcd", "dcd"], "l": ["DABC", "DEEE", "cbbd", "cbcd", ".bcd"]},
    "plate": {"dl": ["97.", "978", "EBD", "988", "dcd"], "dr": [".89", "789", "CDE", "989", "dcd"], "l": ["8678", "8679", "DABE", "8789", ".bcd"]},
    "fur": {"dl": ["dc.", "dbc", "dbd", "lkl", "dcd"], "dr": [".cd", "bcd", "ccd", "lkl", "dcd"], "l": ["cbbc", "cbbd", "cbbd", "kllk", ".bcd"]},
    "wide": {"dl": ["EB.", "EBC", "EBC", "EBCE", "EEdE"], "dr": [".CE", "BCDE", "BCDE", "ECDE", "EdEE"], "l": ["DABC.", "DABBE", "DABBE", "DGGHJ", ".bcd."]},
}

# the same arm bent, holding something up in front of the chest or a stick at the side
HOLD = {
    "sleeve": {"dr": [".CE.", "BDDE", "ECCE", ".dcd"], "l": ["..DABC", ".DABCE", "bBBCE.", "bcEE.."]},
    "shirt": {"dr": [".HJ.", "GIIJ", "JHHJ", ".dcd"], "l": ["..IFGH", ".IFGHJ", "bGGHJ.", "bcJJ.."]},
    "bare": {"dr": [".CE.", "EDDE", "dbcd", ".dcd"], "l": ["..DABC", ".DEEEE", "bbbbd.", "bcdd.."]},
    "plate": {"dr": [".89.", "7889", "9789", ".dcd"], "l": ["..8678", ".86789", "b7889.", "bc99.."]},
    "fur": {"dr": [".cd.", "bccd", "dbcd", ".dcd"], "l": ["..cbbc", ".cbbcd", "bllkd.", "bcdd.."]},
    "wide": {"dr": [".CE.", "BDDE", "ECCDE", ".dcEE"], "l": ["..DABC", ".DABBE", "bGBBCE", "bcJGHJ"]},
}
SLEEVE = {"vest": "shirt", "overalls": "shirt", "armour": "plate", "furs": "fur", "robe": "wide", "pelt": "pelt"}
for _arms in (ARMS, HOLD):
    _arms["pelt"] = {k: [r.translate(str.maketrans("ABCDEabcd", "123351235")) for r in rows] for k, rows in _arms["sleeve"].items()}


# --- legs ---------------------------------------------------------------------------------------------------------------
# four rows from y = 19. Six steps make a walk: reach, land, pass, and the same with the other leg.

LEGS = {
    "d": {
        "stand": ["....rpprrqqr....", "....rpqrrpqr....", "....usturstu....", "....uttuuttu...."],
        "a0": ["....rpprrqqr....", "....rpqrustu....", "....usturttu....", "....uttuuuu....."],
        "a1": ["....rpprrqqr....", "....rpqrustu....", "....usturttu....", "....uttuuuu....."],
        "b0": ["....rpprrqqr....", "....usturpqr....", "....uttrustu....", ".....uuuuttu...."],
        "b1": ["....rpprrqqr....", "....usturpqr....", "....uttrustu....", ".....uuuuttu...."],
    },
    "l": {
        "stand": ["....rpppqqr.....", "....rppqqr......", "....usstur......", "...usssttu......"],
        "a0": ["....rpppqqr.....", "...rpprrqqr.....", "..usturrsttu....", ".ustu...uttu...."],
        "a1": ["....rpppqqr.....", "...rppprqqr.....", "...ustu.ustu....", "..ussttu.uu....."],
        "pa": ["....rpppqqr.....", "....rppqrqr.....", "....usturttu....", "...usstuuu......"],
        "b0": ["....rqqpppr.....", "...rqqrrppr.....", "..utturrstsu....", ".uttu...usstu..."],
        "b1": ["....rqqpppr.....", "...rqqqrppr.....", "...uttu.ustu....", "..utttuu.uu....."],
        "pb": ["....rqqpppr.....", "....rqqprpr.....", "....utturstu....", "...uttuuuu......"],
    },
}
# just the shoes, under a hem
SHOES = {
    "d": {"stand": "....uttuuttu....", "a": "....uttu.uu.....", "b": ".....uu.uttu...."},
    "l": {"stand": "...usssttu......", "a": "..usttu..uttu...", "b": "...uttu..usttu.."},
}


# --- beards ---------------------------------------------------------------------------------------------------------------
# (y, rows); hair characters, laid over the face

BEARD = {
    "stubble": {
        "d": (9, ["...3........4...", "...33......44...", "...53344445d....", "....55333455...."]),
        "l": (9, [".......33.......", ".....33344......", "..3..33445......", "...533445......."]),
    },
    "full": {
        "d": (9, ["...2........4...", "...222223344....", "...5223mm345....", "....52223345....", ".....522345.....", "......5555......"]),
        "l": (9, [".......23.......", ".52222233.......", ".52mm22334......", ".522222345......", "..5222345.......", "...55555........"]),
    },
    "long": {
        "d": (9, ["...2........4...", "...2222233444...", "...5223mm3345...", "...5222233345...", "....52232345....", "....52232345....",
                  ".....523345.....", ".....523345.....", "......5345......", ".......55......."]),
        "l": (9, [".......23.......", ".52222233.......", ".52mm22334......", ".522222345......", ".522322345......", "..52232345......",
                  "..5232345.......", "...523345.......", "...52345........", "....555........."]),
    },
    "lip": {
        "d": (10, ["......2233......", "....52233445....", "....5......5...."]),
        "l": (10, ["..223...........", ".52335..........", ".5.............."]),
    },
}


# --- hats ------------------------------------------------------------------------------------------------------------------
# name -> (tones, rows by view as (x, y, rows)). In a hat 1 to 5 are its own colour from light to line, 6 to 9 the ribbon's.

def felt(main, ribbon="b8323e", gleam=0.24):
    pal = hues("12345", cloth(rgba(main), gleam))
    pal.update(hues("6789", [light(rgba(ribbon), 0.22), rgba(ribbon), shade(rgba(ribbon), 0.26), shade(rgba(ribbon), 0.66)]))
    pal.update(hues("ghz", GOLD))
    pal.update({"w": rgba("ffffff"), "o": INK, "y": rgba("fff6d2"), "f": rgba("ffd45a"), "F": rgba("f59a30")})
    return pal


def all_round(x, y, rows, side=-1):
    return {"d": (x, y, rows), "u": (x, y, rows), "l": (x + side, y, rows)}


TOPHAT = ["...555555...", "..51222335..", "..51222335..", "..51222335..", "..51222335..", "..56777885..", "..59999995..", "555222233555", "512222233345", ".5555555555."]
HELMET = [".....5555.....", "...55112355...", "..5112222335..", ".511222223345.", ".512222223345.", "51222222223345", "54g44g44g44g45", ".555555555555."]
HARDHAT = [".....5555.....", "...55122355...", "..5112222335..", ".51222wy23345.", ".5122zyfz3345.", "512222zz223345", "53333333333345", ".555555555555."]
STRAW = ["......555555......", ".....51122235.....", "....5112222335....", "....5122222335....", "....6777777788....", ".555121212123355..", "51122121212123345.",
         "512212121212333445", ".5555555555555555."]
CHEF = ["...55555555...", "..5112122235..", ".511221222335.", ".512212223235.", ".532223223345.", "..5323223345..", "...52232335...", "...51222335...", "...51222335...",
        "...55555555..."]
BOBBLE = ["......6666......", ".....677778.....", ".....677888.....", "....55888855....", "...5122212335...", "..512212221235..", "..522122212345..", ".67777777777778.", ".67787787787788.",
          "..888888888888.."]
FEZ = ["...55555.....", "..5122235o...", "..5122235o...", "..5122235o...", ".512222345gg.", ".555555555gz."]
BOWLER = [".....555555.....", "...5511222355...", "...5122222335...", "...5122222335...", "...6777777788...", "5555222222335555", "5122222222223345", ".55555555555555."]
PARTY = ["......ww......", "......55......", ".....5165.....", ".....5615.....", "....512665....", "....566225....", "...51226635...", "...56622365...", "..5122663385..", "..5555555555.."]
CROWN = ["..g..g....g..g..", "..gg.gg..gg.hz..", "..gghghgghghhz..", "..ghhh67h67hhz..", "..ghhh88h88hhz..", "..zzzzzzzzzzzz.."]
TRICORN = ["5.....555555.....5", "55...51222335...55", "515.5122222335.545", "512552222223355345", "512222222222233345", ".ghhhhhhhhhhhhhhz.", "..5555555555555..."]
CAPTAIN = ["....77777777....", "..777777777788..", ".77777777777788.", "..511gghh223345.", "..512zghz233345.", "..5555555555555.", "...54444444445..", "....555555555..."]
CANDLE = [".......F.......", ".......f.......", "......wy.......", "......wy8......", "....55wy855....", "..5112wy82335..", ".511222223345..", ".512222223345..", "51222222223345.",
          "53333333333345.", ".555555555555.."]
PROPELLER = ["TTTT5oo56666", "............", "......o.....", "....5555....", "..55667755..", ".5T66772VV5.", ".5T66772VV5.", "5TT67772VvV5", "5nnnnnnnnnn5", ".5555555555."]
JESTER = [".g................", "g5h....55..55..g..", ".515..5125688.g5h.", ".5125522225677588.", "..51222225677788..", "..5222222567778...", "..5222222567788...", "..gg.hh.gg.hh.gg.."]
BERET = ["......55........", "...555115555....", ".5511122222355..", "511222222223345.", "512222222223345.", ".53333333333455.", "..555555555555.."]
CIRCLET_D = [".......y........", "......gyh.......", "..ghhhhfhhhhhz.."]
STACK = ["......555555......", ".....56777885.....", ".....56777885.....", "....5555555555....", ".....11222335.....", ".....12222335.....", "..555555555555....", "..51222222335.....",
         "....gghhhhhz......", "...ghhhhhhhhz.....", ".gghhhhhhhhhhhzz..", ".zzzzzzzzzzzzzzz.."]

HATS = {
    "tophat": (felt("2e2748", "b8323e", 0.3), all_round(2, -6, TOPHAT)),
    "tophat_blue": (felt("232c56", "e0b040", 0.3), all_round(2, -6, TOPHAT)),
    "tophat_wine": (felt("4a1c34", "e0b040", 0.3), all_round(2, -6, TOPHAT)),
    "helmet": (felt("a4a8c2"), all_round(1, -2, HELMET, 0)),
    "helmet_brass": (felt("d0a040"), all_round(1, -2, HELMET, 0)),
    "helmet_paper": (felt("d8ccac"), all_round(1, -2, HELMET, 0)),
    "hardhat": (felt("e0a828"), all_round(1, -2, HARDHAT, 0)),
    "crown": (felt("d19b2c", "d23a44"), all_round(0, -1, CROWN)),
    "strawhat": (felt("dcae58", "b8434a", 0.4), all_round(-1, -3, STRAW, 0)),
    "strawhat_blue": (felt("dcae58", "3f78b0", 0.4), all_round(-1, -3, STRAW, 0)),
    "chef": (felt("e6e2f0", "e6e2f0", 0.7), all_round(1, -5, CHEF)),
    "winterhat": (felt("c23a44", "f0eef8"), all_round(0, -4, BOBBLE, -1)),
    "winterhat_green": (felt("3f8a5a", "f0eef8"), all_round(0, -4, BOBBLE, -1)),
    "fez": (felt("a83240"), {"d": (3, -3, FEZ), "u": (3, -3, FEZ), "l": (2, -3, FEZ)}),
    "bowler": (felt("2a2436", "6a4a9a", 0.34), all_round(0, -3, BOWLER)),
    "partyhat": (felt("f2a83a", "d8567c"), all_round(1, -6, PARTY)),
    "tricorn": (felt("332a50", "e0b040", 0.3), all_round(-1, -2, TRICORN)),
    "captain": (felt("24365e", "f4f2fa"), {
        "d": (0, -3, CAPTAIN), "u": (0, -3, CAPTAIN[:3] + ["..511222223345..", "..512222233345..", "..555555555555.."]),
        "l": (-2, -3, ["....77777777....", "..777777777788..", ".77777777777788.", "..51gh12223345..", "..51hz22233345..", "5555555555555...", "5444455.........", ".5555..........."])}),
    "candlehelm": (felt("8a8aa3"), all_round(1, -5, CANDLE, 0)),
    "propeller": (dict(felt("d8464a", "f2cb52"), T=rgba("3aa8c8"), t=rgba("2a7a9a"), V=rgba("8a5ac0"), v=rgba("643c92"), G=rgba("5aa84a"), n=rgba("f0eef8")), all_round(2, -5, PROPELLER)),
    "jester": (felt("c23a44", "4f9a4a"), all_round(-1, -3, JESTER)),
    "beret": (felt("b8323e"), {"d": (0, -2, BERET), "u": (0, -2, BERET), "l": (1, -2, BERET)}),
    "circlet": (felt("d19b2c"), {"d": (0, 3, CIRCLET_D), "u": (0, 5, ["..ghhhhhhhhhhz.."]), "l": (0, 3, ["..y.............", ".gyh............", "gfhhhhhhhhhhhz.."])}),
    "hatstack": (dict(felt("2f8a86", "c23a44"), g=rgba("f4e2a8"), h=rgba("d8bc84"), z=rgba("8a6a3c")), all_round(-1, -8, STACK)),
    "horns": (felt("e2d6b8", "8a5232"), {
        "d": (-2, -3, ["..5..............5..", ".515............515.", ".515............535.", ".5125..........5235.", "..5125........5235..", "...5225......5345...", "....555......555...."]),
        "u": (-2, -3, ["..5..............5..", ".515............515.", ".515............535.", ".5125..........5235.", "..5125........5235..", "...5225......5345...", "....555......555...."]),
        "l": (1, -3, ["..5........", ".515.......", ".5125......", "..51255....", "...522355..", "....52335..", ".....555..."])}),
    "leafcrown": (dict(felt("6fae4a", "d23a44"), g=rgba("a6d064"), h=rgba("4f9145"), z=rgba("214a34")), all_round(0, 0, [
        ".....zz..zz.....", "...zghzzghzz....", "..zghhzghhzghz..", ".zghz67zghz67hz.", ".zhz.88.zz.88zz."], 0)),
}
# those the stall in Lanternvale sells as well
WIZARD = ["............555.....", "..........55122355..", ".........5122235555.", "........512y2235....", ".......51222235.....", ".......51222y35.....", "......512222235.....", "......5122222335....", ".....51y222y2235....",
          ".....512222222335...", "....56677777778885..", "..555122222222335555", ".5112222222222223345", ".5555555555555555555"]
PUMPKIN = {"d": (0, -2, [
    ".......qQ.......", "......qQQ.......", "...5555qQ5555...", "..512235122335..", ".51222352223335.", ".51222352223335.", "5122223522233345", "512YY235YY233345", "51YYYY3YYYY33345", "5122223522233345", "512Y22YY22Y33345",
    ".52YYY2222YYY35.", ".522YYYYYYYY335.", "..522YY22YY335..", "...5555555555..."])}
PUMPKIN["u"] = (0, -2, [r.replace("Y", "2") for r in PUMPKIN["d"][2]])
PUMPKIN["l"] = (0, -2, [
    ".......qQ.......", "......qQQ.......", "...5555qQ5555...", "..512235122335..", ".51222352223335.", ".51222352223335.", "5122223522233345", "5YY2223522233345", "YYYY223522233345", "5122223522233345", "Y22YY23522233345",
    "YYYYY2352223335.", ".YYY22352223335.", "..522235222335..", "...5555555555..."])
SNOWCAP = [r for r in BOBBLE] + ["..99........99..", "..15........45..", "..15........45..", "..55........55.."]
DAISIES = {"d": (0, 0, ["....w....w......", "...wyw..wyw..w..", "..gGwgGGgwgGwyw.", ".wGG..gG...gGwG.", "wywg........ggG.", ".wG..........G.."]),
           "l": (0, 0, ["...w...w........", "..wyw.wyw..w....", ".gGwgGgwgGwyw...", "wgG...gG..gwGw..", "yw.........gwyw.", "w...........Gw.."])}
DAISIES["u"] = DAISIES["d"]
FEATHERED = [".............55...", "............5ww5..", "...........5wWw5..", "....5555555wWw5...", "...512222235W5....", "...5122222335.....", "...5677777885.....", ".555122222233555..", "51222222222223345.", ".555555555555555.."]
KEEPER = {"d": (0, -8, [
    "......zggz......", "......gyYz......", ".....zyyYz......", "......gYFz......", ".....55zz55.....", "...5511222255...", "..512222222335..", ".51222222222335.", ".56777777777885.", ".55555555555555.", "...544444445....", "....5555555....."])}
KEEPER["u"] = (0, -8, KEEPER["d"][2][:-2])
KEEPER["l"] = (-1, -8, KEEPER["d"][2][:9] + ["5555555555555 5.".replace(" ", "5"), "544444445.......", ".5555555........"])
BEAR_BAND = {"d": (0, -4, ["..5555....5555..", ".512235..512235.", ".52nN35..52nN35.", ".52NN35..52NN35.", "..567777777785..", ".56778RR8777785.", ".5588RRRR888855.", "....R.SS.R......"]),
             "l": (0, -4, ["......5555......", ".....512235.....", ".....52nN35.....", ".....52NN35.....", "..56777777785...", ".567777RR777785.", ".55888RRRR88855.", ".......SS......."])}
BEAR_BAND["u"] = (0, -4, [r.replace("n", "2").replace("N", "3").replace("R", "7").replace("S", ".") for r in BEAR_BAND["d"][2]])
HATS.update({
    "wizard": (dict(felt("5a3a92", "e0b040"), y=rgba("ffe88a")), all_round(-2, -10, WIZARD, 0)),
    "pumpkin": (dict(felt("ee8a2a"), q=rgba("6fae4a"), Q=rgba("2f6a3b"), Y=rgba("ffe88a")), PUMPKIN),
    "snowcap": (dict(felt("3a86c8", "f0eef8"), **{"9": rgba("5a5680")}), all_round(0, -4, SNOWCAP, -1)),
    "daisies": (dict(felt("6fae4a"), g=rgba("6fae4a"), G=rgba("2f6a3b"), y=rgba("f6b93b"), w=rgba("ffffff")), DAISIES),
    "feather": (dict(felt("7c4f34", "c8a050"), w=rgba("ffffff"), W=rgba("d4cfe2")), all_round(-1, -5, FEATHERED, 0)),
    "lamplighter": (dict(felt("2f8a86", "e0b040"), Y=rgba("ffd45a")), KEEPER),
    "zooears": (dict(felt("8a5a3a", "c23a44"), n=rgba("f4a0b0"), N=rgba("c86a80"), R=rgba("e8505a"), S=rgba("8a2438")), BEAR_BAND),
})
# a hat with a brim takes the knot of hair along with it, and spikes do not fit under one
CAPPED = tuple(HATS)


NIGHTCAP = {
    "d": (0, -4, ["......5555......", "....55122355....", "...5122212235...", "..512221222355..", "..5122122223335.", ".51222122222345.", ".67777777777885.", ".678787878788.55", "..88888888888535", "............5w65",
                  "............5665", ".............55."]),
    "u": (0, -4, ["......5555......", "....55122355....", "...5122212235...", "..512221222355..", "..5122122223335.", ".51222122222345.", ".67777777777885.", ".678787878788.55", "..88888888888535", "............5w65",
                  "............5665", ".............55."]),
    "l": (0, -4, [".....55555......", "...551222355....", "..512221222355..", ".51222122222335.", ".512212222222345", ".51222222222345.", "6777777777788535", "6787878787885535", ".8888888888.5345", ".............5w5",
                  ".............565", "..............5."]),
}
HATS["nightcap"] = (felt("7c6ab0", "f4f0fa"), NIGHTCAP)

# the propeller turns and the candle flickers: the same hats a moment later
SPUN = {
    "propeller": all_round(2, -5, ["....TT66....", "............"] + PROPELLER[2:]),
    "candlehelm": all_round(1, -5, ["...............", "......fF......."] + CANDLE[2:], 0),
}

CAP = {
    "d": (1, -2, ["....555555....", "..5511222355..", ".512212223335.", "51222222223345", "52222222223345", "53333333333445", ".554444444455.", "...55555555..."]),
    "u": (1, -2, ["....555555....", "..5511222355..", ".512212223335.", "51222222223345", "52222222223345", "53333333333445", ".555555555555."]),
    "l": (-1, -2, ["....5555555.....", "..551122223355..", ".51122122222335.", ".51222222222334.", "5222222222233345", "54433333333345..", "5444455555555...", ".5555..........."]),
}


def hat(name, look):
    """The tones and the drawings of a hat; a cap is made of the same cloth as the coat."""
    if name == "cap":
        return felt("%02x%02x%02x" % tuple(shade(look["clothes"], 0.12)[:3])), CAP
    return HATS[name]


# --- on the face and round the neck ------------------------------------------------------------------------------------------

def plain(**named):
    return named


FACE = {
    # two panes with the light in them; whoever wears these has small eyes behind them
    "glasses": (plain(G=rgba("6a4a34"), W=rgba("eaf4ff"), V=rgba("bcd2ec"), e=rgba("2a1e38")), {
        "d": [(2, 8, [".GGGG..GGGG.", "GGWeGGGGWeGG", ".GVeG..GVeG.", "..GG....GG.."])], "l": [(2, 8, ["GGGG...", "GWeGGGG", "GVeG...", ".GG...."])]}),
    "monocle": (plain(G=GOLD[1], Z=GOLD[2]), {
        "d": [(9, 7, [".GG.", "G..G", "G..G", "G..G", ".GGZ", "...Z", "...Z"])], "l": [(2, 7, [".GG.", "G..G", "G..G", "G..G", ".GGZ", "...Z"])]}),
    "freckles": (None, {"d": [(3, 10, ["n.n....n.n"]), (4, 11, ["n......n"])], "l": [(5, 10, ["n.n", ".n."])]}),
    "warpaint": (plain(R=rgba("c03038"), S=rgba("7a1c2c")), {"d": [(3, 10, ["RR......RS", ".R......S."])], "l": [(5, 10, ["RRS", ".R."])]}),
    "blindfold": (plain(V=rgba("b48ae0"), W=rgba("8658b8"), X=rgba("4e2f7a")), {
        "d": [(1, 8, ["XVVVVVVVVVVVWX", "XWWVWWWWVWWWXX", ".XXXXXXXXXXXX."])], "l": [(1, 8, ["XVVVVVVVVVWX", "XWWVWWWVWWXX", ".XXXXXXXXXX."])],
        "u": [(1, 8, ["XVVVVVVVVVVVWX", "XWWVWWXXVWWWXX", ".XXXXXVWXXXXX.", "......VWX.....", ".....VW.WX....", ".....X...X...."])]}),
    "clockface": (plain(W=rgba("fbf4e0"), V=rgba("dccfae"), Z=GOLD[2], G=GOLD[1], o=INK, r=rgba("b8323e")), {
        "d": [(2, 4, ["..GGGGGGGZ..", ".GWWWoWWWVZ.", "GWoWWWWWoWVZ", "GWWWWoWWWWVZ", "GWWWWoWWWWVZ", "GoWWWorrWoVZ", "GWWWWWWWWWVZ", "GWoWWWWWoVVZ", ".GWWWoWWVVZ.", "..ZZZZZZZZ.."])],
        "l": [(1, 4, ["..GGGGGZ..", ".GWWoWWVZ.", "GWoWWWoWVZ", "GWWWoWWWVZ", "GWWWoWWWVZ", "GoWWorrWoZ", "GWWWWWWWVZ", "GWoWWWoVVZ", ".GWWoWWVZ.", "..ZZZZZZ.."])]}),
    # nothing under the hood but the dark and two lights
    "shrouded": (plain(D=rgba("1a1426"), E=rgba("2a2140"), y=rgba("ffe9a0"), Y=rgba("e8a83a")), {
        "d": [(5, 7, ["DDDDDD", "DDDDDD", "yYDDyY", "DDDDDD", "EDDDDE", ".EDDE."])], "l": [(1, 7, [".DDD", "DDDDD", "yYDDD", "DDDDD", "EDDDD", ".EDDD", "..EDE"])]}),
    "feather": (plain(G=rgba("ffe07a"), H=rgba("e8a83a"), I=rgba("a8641c")), {
        "d": [(12, -2, ["...GH", "..GHI", ".GGHI", ".GHI.", "GHI..", "GI..."])], "u": [(-1, -2, ["HG...", "IHG..", "IHGG.", ".IHG.", "..IHG", "...IG"])], "l": [(10, -2, ["...GH", "..GHI", ".GGHI", ".GHI.", "GHI..", "GI..."])]}),
    "ears": ({"R": rgba("d0584a"), "S": rgba("8e3038")}, {
        "d": [(-4, 5, ["dd...", "dbbd.", "dRRbd", ".dSRb", "..ddb", "....d"]), (15, 5, ["...dd", ".dbbd", "dbRRd", "bRSd.", "bdd..", "d...."])],
        "u": [(-4, 5, ["dd...", "dbbd.", "dbbbd", ".dcbb", "..ddb", "....d"]), (15, 5, ["...dd", ".dbbd", "dbbcd", "bbcd.", "bdd..", "d...."])],
        "l": [(8, 5, [".....dd", "...ddbd", "..dbRRd", ".dbRSd.", ".bbdd..", "..dd..."])]}),

    "veil": (plain(V=rgba("8a80b0", 235), W=rgba("665c90", 235), X=rgba("3a3260", 240), G=GOLD[1]), {
        "d": [(2, 5, ["GGGGGGGGGGGG", "VVWVVVWVVWWX", "VVWVVVWVVWWX", "VVWVVVWVVWWX", "VWWVVWWVVWXX", "VWVVVWVVWWXX", ".WVVWWVVWXX.", ".WVVWVVWWXX.", "..XVWVWWXX..", "...XXXXXX..."])],
        "l": [(1, 5, ["GGGGGGGG", "VVWVVWWX", "VVWVVWWX", "VVWVVWWX", "VWVVWWXX", "VWVVWWXX", ".WVWWXX.", ".WVWWXX.", "..XXXX.."])]}),
}


def mask(front, side, **tones):
    """Worn over the face, with a red ribbon at the back of the head."""
    tones.setdefault("o", INK)
    ribbon = [(1, 6, ["RRRRRRRSRRRRRS", "SSSSSSRRSSSSSS", ".....RS.RS....", "....RS...RS..."])]
    tones.update(R=rgba("c8404a"), S=rgba("8a2438"))
    return tones, {"d": front, "l": side, "u": ribbon}


FACE.update({
    "mask_moon": mask([(2, 4, ["...XXXXXX...", ".XXWWWWWVXX.", "XWWWWWWWWVUX", "XCWWWWWWWVUX", "XCWooWWooVUX", "XCCWWWWWWVUX", "XWCCWWWWVVUX", ".XWWoooWVUX.", "..XXWWVVXX..", "....XXXX...."])],
                      [(1, 4, ["..XXXXX..", ".XWWWVVX.", "XWWWWWVUX", "XCWWWWVUX", "XCooWWVUX", "XCCWWWVUX", "XWCWWVVUX", ".XooWVUX.", "..XXXXX.."])],
                      W=rgba("fbf6dc"), V=rgba("e0d8b4"), U=rgba("b8ac88"), X=rgba("5e5470"), C=rgba("7c94d8")),
    "mask_fox": mask([(1, 2, [".X.........X..", "XWX.......XWX.", "XWWX.....XWWX.", "XVWWXXXXXWWUX.", "XWWWWWWWWWVUX.", "XWWWWWWWWWVUX.", "XWWoWWWWoWVUX.", "XLWWWWWWWWLUX.", ".XLLWWWWLLMX..", "..XLLLoLLMX...", "...XXLLLXX....", ".....XXX......"])],
                     [(0, 3, ["..X...X..", ".XWX.XWX.", ".XWWXWWUX", ".XWWWWWUX", "XWWWWWVUX", "XWoWWWVUX", "XLWWWLVUX", "oLLLLLMX.", ".XXLLMX..", "...XXX..."])],
                     W=rgba("ee8c40"), V=rgba("cc6a2c"), U=rgba("9c4420"), X=rgba("4e1e1c"), L=rgba("fff4e4"), M=rgba("d8c4b8")),
    "mask_cat": mask([(1, 2, [".X.........X..", "XWX.......XWX.", "XPWX.....XWPX.", "XWWWXXXXXWWUX.", "XWWWWWWWWWVUX.", "XWGGWWWWGGVUX.", "XWGoWWWWGoVUX.", "XLWWWPPWWWLUX.", "XWLWWLLWWLVUX.", ".XWWLWWLWVUX..", "..XXWWWVXX....", "....XXXX......"])],
                     [(0, 3, ["..X...X..", ".XPX.XWX.", ".XWWXWWUX", ".XWWWWWUX", "XGGWWWVUX", "XGoWWWVUX", "PWWLLWVUX", "XLWWWVVX.", ".XXWVUX..", "...XXX..."])],
                     W=rgba("4a4266"), V=rgba("383050"), U=rgba("282038"), X=rgba("140f1e"), L=rgba("8a80ae"), P=rgba("f090b0"), G=rgba("b8e060")),
    "mask_plain": mask([(2, 5, [".XXXXXXXXXX.", "XWWWWWWWWVUX", "XWooWWWooVUX", "XWWoWWWWoVUX", "XWCWWWWWWVUX", "XWCWWRRWWVUX", ".XWWWWWWVUX.", "..XXWWVUXX..", "....XXXX...."])],
                       [(1, 5, [".XXXXXX..", "XWWWWWVX.", "XooWWWVUX", "XWoWWWVUX", "XCWWWWVUX", "XRRWWVVUX", ".XWWWVUX.", "..XXXXX.."])],
                       W=rgba("ffffff"), V=rgba("dcdae8"), U=rgba("aca8c4"), X=rgba("5a5470"), C=rgba("8ab0f0")),
    "mask_star": mask([(1, 2, ["......XX......", ".....XWWX.....", ".....XWWX.....", ".XXXXWWWWXXXX.", "XWWWWWWWWWWVUX", ".XWooWWWooWUX.", "..XWoWWWWoVX..", "..XWWWWWWWVX..", ".XWWWWWWWWVUX.", ".XWWVXXXXVVUX.", ".XXXX....XXXX."])],
                      [(0, 3, ["....XX...", "...XWWX..", ".XXWWWWXX", "XWWWWWWUX", ".XooWWVX.", ".XWoWWVX.", ".XWWWWVX.", "XWWWVVVUX", "XWVXXXVUX", ".XX...XX."])],
                      W=rgba("ffe07a"), V=rgba("e8b040"), U=rgba("b87c24"), X=rgba("6a3c14")),
    "mask_owl": mask([(1, 2, [".X..........X.", ".XWX......XWX.", ".XVWWXXXXWWVX.", "XVWWWWWWWWWVUX", "XWLLLWWWLLLVUX", "XWLoLLWLLoLVUX", "XWLooLPLLooVUX", "XWWLLWPPLLVVUX", ".XWVWWPWWVVUX.", "..XWVWVWVUXX..", "...XXVWVXX....", ".....XXX......"])],
                     [(0, 3, ["..X...X..", ".XWX.XWX.", ".XWWWWWUX", "XWLLLWVUX", "XLoLLWVUX", "PLooLWVUX", "PPLLWWVUX", ".XWVWVUX.", "..XVWVX..", "...XXX..."])],
                     W=rgba("b89470"), V=rgba("94704e"), U=rgba("6a4c36"), X=rgba("362418"), L=rgba("f8ecd0"), P=rgba("f0a030")),
})


# --- over the clothes -----------------------------------------------------------------------------------------------------------

LINEN = hues("FGHIJ", [rgba("ffffff"), rgba("ece8f4"), rgba("c8c2da"), rgba("9c94b8"), rgba("5e5680")])
HIDE = hues("FGHIJ", [rgba("a86c44"), rgba("855032"), rgba("653a28"), rgba("482820"), rgba("2c1818")])
APRON = {
    "d": (4, 13, [".F....G.", ".JFGGGJ.", ".FGGGGH.", ".FGGGGH.", "JGGGGHHJ", ".FGGGGH.", "FGGHGGHI", "FGGHGGHI", "JIIIIIIJ"]),
    "u": (4, 13, [".F....G.", "..F..G..", "...FG...", "..F..G..", "JGGFGHHJ", "..FJJG..", "..F..H..", "........"]),
    "l": (4, 13, ["..F.....", ".JGF....", ".JGF....", ".JGGF...", ".JGGGHHJ", "JFGGH...", "FGGHI...", "FGGHI...", "JIIIJ..."]),
}
OVER = {
    "apron": (LINEN, APRON),
    "apron_leather": (HIDE, APRON),
    "chain": (plain(g=GOLD[0], h=GOLD[1], z=GOLD[2]), {"d": (4, 13, ["h......z", ".h....z.", "..hggz..", "...gh...", "...zz..."]), "l": (4, 13, [".h......", ".gh.....", ".gh.....", ".zz....."])}),
    "stars": (plain(y=rgba("fff0a8"), Y=rgba("d8b85a")), {
        "d": (3, 14, [".y......Y.", "..........", ".....y....", "..........", "........y.", ".Y........", ".....Y...."]), "u": (3, 14, [".....y....", ".y........", "........Y.", "...Y......", "..........", ".......y..", ".y........"]),
        "l": (4, 14, ["...y....", "......Y.", ".y......", "........", ".....y..", "..Y.....", "......y."])}),
    "patches": (plain(R=rgba("d8464a"), G=rgba("f2cb52"), V=rgba("7c4fab"), T=rgba("34a99a")), {
        "d": (4, 14, ["........", ".GG.....", ".GG..VV.", ".....VV.", "RR......", "....TT.."]), "u": (4, 14, [".VV.....", ".VV.....", ".....GG.", ".....GG."]), "l": (5, 14, ["....GG..", "....GG..", "........", "VV......"])}),
    "tape": (plain(y=rgba("ffe07a"), Y=rgba("d09a2c"), o=rgba("6a4a18")), {
        "d": (4, 13, ["y......y", "Y......Y", "y......y", "o......o", "y......y", "Y......Y"]), "u": (4, 13, ["yYyYyYyY"]), "l": (5, 13, ["y.......", "Y.......", "y.......", "o......."])}),
    "paint": (plain(R=rgba("d8464a"), G=rgba("f2cb52"), T=rgba("34a99a"), V=rgba("7c5ac0")), {
        "d": (4, 14, ["....T...", ".R......", "....G...", "......V.", ".T......", "...R...."]), "l": (5, 14, ["..T.....", "R.......", "...G....", "........", ".V......"])}),
    "satchel": (hues("FGHIJ", [rgba("d8a468"), rgba("b07a44"), rgba("8a5830"), rgba("643c22"), rgba("38201a")]), {
        "d": (2, 13, ["..F.........", "...G........", "....G.......", ".....H......", "......HJFFFJ", ".......JGgHJ", ".......JHHIJ", ".......JJJJJ"]),
        "u": (2, 13, [".........F..", "........G...", ".......G....", "......H.....", "JFFFJH......", "JGGHJ.......", "JHHIJ.......", "JJJJJ......."]),
        "l": (4, 13, ["..F......", "...G.....", "....H....", ".JFFFFJ..", ".JGGgHJ..", ".JHHHIJ..", ".JJJJJJ.."])}),
}


# --- carried ---------------------------------------------------------------------------------------------------------------------
# (x, y, rows) by view, the tones, and which arm it takes: "side" bends the near arm, "both" holds it in front, None hangs on its own

TIMBER = hues("1234", [rgba("c08a52"), rgba("8f5a36"), rgba("633a28"), rgba("33201c")])
IRON = hues("6789", STEEL)
TOOL = dict(TIMBER, **IRON)
TOOL.update(hues("ghz", GOLD))
TOOL.update(y=rgba("fff6d2"), Y=rgba("ffd45a"), F=rgba("f59a30"), o=INK, w=rgba("ffffff"), R=rgba("c23a44"), r=rgba("862436"), s=rgba("e4e2ee"), T=rgba("7a4a96"))


def upright(rows):
    return {"d": (12, rows[0], rows[1]), "u": (12 - 11, rows[0], rows[1]), "l": (1, rows[0], rows[1])}


HELD = {
    "cane": ("side", TOOL, {"d": (13, 12, ["ghz", "44h", ".24", ".24", ".24", ".24", ".24", ".24", ".24", ".24", ".34"]), "u": (0, 12, ["ghz", "h44", "24.", "24.", "24.", "24.", "24.", "24.", "24.", "24.", "34."]),
                            "l": (2, 12, ["ghz", "h44", ".24", ".24", ".24", ".24", ".24", ".24", ".24", ".24", ".34"])}),
    "lantern_staff": ("side", TOOL, {
        "d": (14, -5, [".444..", "42224.", "424.4.", "24.ggz", "24.gYz", "24gywYz", "24gyYYz", "24.gFz.", "24.zzz."] + ["24"] * 18 + ["34"]),
        "u": (-5, -5, ["...444.", "..42224", "..4.424", ".zgg.42", ".zYg.42", "zYwyg42", "zYYyg42", ".zFg.42", ".zzz.42"] + [".....42"] * 18 + [".....43"]),
        "l": (-5, -5, ["...444.", "..42224", "..4.424", ".ggz.42", ".gYz.42", "gywYz42", "gyYYz42", ".gFz.42", ".zzz.42"] + [".....42"] * 18 + [".....43"])}),
    "handbell": ("side", TOOL, {"d": (12, 14, [".24..", ".24..", "gghz.", "ghhz.", "ghhhz", "zzwzz"]), "u": (-1, 14, ["..24.", "..24.", ".gghz", ".ghhz", "ghhhz", "zzwzz"]), "l": (1, 14, [".24..", ".24..", "gghz.", "ghhz.", "ghhhz", "zzwzz"])}),
    "pickaxe": ("side", TOOL, {
        "d": (9, 2, ["..99999...", ".96677899.", "967998789.", "99..24.989", "....24..99", "....24....", "....24....", "....24....", "....24....", "....24....", "....24....", "....24....", "....24....", "....24....", "....34...."]),
        "u": (-3, 2, ["...99999..", ".99776669.", ".987899769", "989.42..99", "99..42....", "....42....", "....42....", "....42....", "....42....", "....42....", "....42....", "....42....", "....42....", "....42....", "....43...."]),
        "l": (7, 3, ["....99999.", "..9667789.", ".967998789", ".99.24.989", "...24...99", "..24......", "..24......", ".24.......", ".24.......", "24........", "24........"])}),
    "pitchfork": ("side", TOOL, {
        "d": (11, -1, ["69.69.69", "69.69.69", "69.69.69", "69.69.69", "67777779", ".999999.", "...24...", "...24...", "...24...", "...24...", "...24...", "...24...", "...24...", "...24...", "...24...", "...24...", "...24...", "...24...",
                       "...24...", "...24...", "...24...", "...24...", "...24...", "...34..."]),
        "u": (-3, -1, ["69.69.69", "69.69.69", "69.69.69", "69.69.69", "67777779", ".999999.", "...42...", "...42...", "...42...", "...42...", "...42...", "...42...", "...42...", "...42...", "...42...", "...42...", "...42...", "...42...",
                       "...42...", "...42...", "...42...", "...42...", "...42...", "...43..."]),
        "l": (-1, -1, [".69.69.", ".69.69.", ".69.69.", ".69.69.", ".677779", "..9999.", "...24..", "...24..", "...24..", "...24..", "...24..", "...24..", "...24..", "...24..", "...24..", "...24..", "...24..", "...24..", "...24..",
                       "...24..", "...24..", "...24..", "...24..", "...34.."])}),
    "rod": ("side", TOOL, {
        "d": (12, -3, [".....24", ".....2s", "....24s", "....24s", "....24s", "....24s", "...24.s", "...24.s", "...24.s", "...24.s", "...24.R", "..24..w", "..24...", "..24...", "..24...", ".996...", ".978...", ".224...", ".24....", ".34...."]),
        "u": (-3, -3, ["42.....", "s2.....", "s42....", "s42....", "s42....", "s42....", "s.42...", "s.42...", "s.42...", "s.42...", "R.42...", "w..42..", "...42..", "...42..", "...42..", "...699.", "...879.", "...422.", "....42.", "....43."]),
        "l": (-4, -2, ["24.......", "s24......", "s.24.....", "s.24.....", "s..24....", "s..24....", "s...24...", "s...24...", "s....24..", "R....24..", "w.....24.", "......24.", ".......24", "......996", "......978", ".......24", ".......34"])}),
    "pencil": ("side", TOOL, {
        "d": (12, 0, ["..o..", ".wow.", ".wss.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "6789.", "RRRr.", "RRRr.", ".rr.."]),
        "u": (0, 0, ["..o..", ".wow.", ".wss.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "6789.", "RRRr.", "RRRr.", ".rr.."]),
        "l": (1, 0, ["..o..", ".wow.", ".wss.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "ghhz.", "6789.", "RRRr.", "RRRr.", ".rr.."])}),
    "bow": (None, TOOL, {
        "d": (-1, 6, ["...44", "..424", ".424.", ".42..", "424..", "424..", "424..", "424..", "424..", ".42..", ".424.", "..424", "...44"]),
        "u": (3, 11, ["44........s", ".424.....s.", "..4224..s..", "...42224...", "...s.4224..", "..s....424.", ".s......424", "s........44"]),
        "l": (9, 9, ["44....", "424...", ".s24..", ".s.24.", ".s..24", ".s..24", ".s..24", ".s.24.", ".s24..", "424...", "44...."])}),
}

BASKET = ["..44444...", ".4.....4..", ".4RwgTR4..", "4RRggTTR4.", "4121212134", "4212121334", ".41212134.", "..444444.."]
LOADS = {
    "basket": ("side", TOOL, {"d": (8, 14, BASKET), "u": (-1, 14, ["..44444...", ".4.....4..", ".4.....4..", "4121212134", "4212121334", ".41212134.", "..444444.."]), "l": (-1, 14, BASKET)}),
    "loaf": ("both", dict(TOOL, a=rgba("f4d08c"), b=rgba("d89a4a"), c=rgba("a8642c"), d=rgba("5a3018")), {
        "d": (2, 14, ["..dddddddd..", ".dabababbcd.", "dabbbbbbbccd", ".dccccccccd.", "..dddddddd.."]), "u": None, "l": (0, 14, [".ddddddd.", "dababbbcd", "dbbbbbccd", ".ddddddd."])}),
    "book": ("both", dict(TOOL, a=rgba("fbf4e0"), b=rgba("dccfae"), c=rgba("a83240"), d=rgba("5a1a2a"), e=rgba("a89a7a")), {
        "d": (3, 13, ["d........d", "caaadaaabc", "caeadaeabc", "caaadaaabc", "caeadeeabc", "dcccdccccd"]), "u": None, "l": (1, 14, [".cc..", "caac.", "caeac", ".caad", "..ccd"])}),
    "ore": ("both", dict(TOOL, a=rgba("b6c8f8"), b=rgba("6a88e0"), c=rgba("4456a8"), d=rgba("8a8aa3"), e=rgba("5a5876")), {
        "d": (2, 11, ["....d..aa...", "..dde.abb.d.", ".ddabbbcdde.", "444444444444", "421222223234", "432222232334", ".4444444444."]), "u": None,
        "l": (-1, 11, ["..d..aa..", ".ddabbc..", "dabbcdde.", "444444444", "421222334", "432223334", ".4444444."])}),
    "sheaf": (None, dict(TOOL, a=rgba("fbe8a0"), b=rgba("e8c050"), c=rgba("b08428"), d=rgba("6a4a18")), {
        "d": (9, 1, ["a.a.b..", "abab.b.", "bababbc", ".babbc.", ".abbbc.", "..bbc..", "..RRr..", "..bbc..", ".abbc..", ".abbcc.", ".abbbcc", "aabbbcc", "aabbbcc", "ddddddd"]),
        "u": (0, 1, ["a.a.b..", "abab.b.", "bababbc", ".babbc.", ".abbbc.", "..bbc..", "..RRr..", "..bbc..", ".abbc..", ".abbcc.", ".abbbcc", "aabbbcc", "aabbbcc", "ddddddd"]),
        "l": (8, 1, ["..a.a.b..", "..abab.b.", "..bababbc", "...babbc.", "...abbbc.", "..abbc...", "..RRr....", ".abbc....", ".abbc....", "aabbc....", "aabbcc...", "ddddd...."])}),
    "sack": (None, dict(TOOL, a=rgba("f0e4c8"), b=rgba("d0bc94"), c=rgba("a08a64"), d=rgba("4e3c2c")), {
        "d": (9, 1, ["..dd....", ".dRrd...", "..dd....", ".dabbd..", "dabbbcd.", "dabbbccd", "dabbbccd", "dabbbccd", "dbbbcccd", ".dbcccd.", "..dddd.."]),
        "u": (1, 5, ["....dd....", "...dRrd...", "....dd....", "..ddabdd..", ".dabbbbcd.", "dabbbbbbcd", "dabbbbbccd", "dabbbbbccd", "dbbbbbcccd", ".dbbbcccd.", "..dddddd.."]),
        "l": (9, 1, ["...dd..", "..dRrd.", "...dd..", "..dabd.", ".dabbcd", "dabbbcd", "dabbccd", "dabbccd", "dbbcccd", ".dbccd.", "..ddd.."])}),
    "pack": (None, dict(TOOL, a=rgba("b88a54"), b=rgba("8f6238"), c=rgba("6a4428"), d=rgba("33201c"), e=rgba("4f7a5a"), f=rgba("35563e")), {
        "d": (3, 13, [".b......c.", ".b......c.", ".b......c.", ".c......d."]),
        "u": (3, 10, [".dddddddd.", "deeeeeeffd", "dfffffffed", "daabbbbbcd", "dabbbbbccd", "dabdghdbcd", "dabbzzbccd", "dabbbbbccd", ".dddddddd."]),
        "l": (9, 10, ["dddddd.", "deeefd.", "dfffed.", "dabbcd.", "dabbccd", "dabgccd", "dabbccd", "dabbcd.", "ddddd.."])}),
}
HELD.update(LOADS)


# --- putting somebody together ----------------------------------------------------------------------------------------------------

STEPS = ("a0", "a1", "pa", "b0", "b1", "pb")
# how far body and head are down at each step
DIP = {"stand": 0, "breath": 1, "a0": 1, "a1": 1, "pa": 0, "b0": 1, "b1": 1, "pb": 0}
# the arm from the side while walking, for a plain sleeve
SWUNG = {
    "fore": (2, 14, ["....DABC", "...DABE.", "..DABE..", ".bBCE...", ".bcE...."]),
    "back": (6, 14, ["DABC....", ".DABE...", "..DABE..", "...DBcd.", "....Ebd."]),
    "fore1": (4, 14, ["..DABC", "..DABE", ".DABE.", ".DBCE.", ".bcd.."]),
    "back1": (6, 14, ["DABC..", "DABE..", ".DABE.", ".DBCE.", "..bcd."]),
}
SLEEVES = {"pelt": str.maketrans("ABCDEabcd", "123351235"), "shirt": str.maketrans("ABCDE", "FGHIJ"), "plate": str.maketrans("ABCDE", "67889"), "fur": str.maketrans("ABCDE", "bbccd")}
FAR = str.maketrans("ABCDEFGHIJbc678123", "CDDDEHIIIJcd788334")
PAW = str.maketrans("abcd", "1235")


def swung(name, sleeve):
    x, y, rows = SWUNG[name]
    if sleeve in SLEEVES:
        rows = [r.translate(SLEEVES[sleeve]) for r in rows]
    elif sleeve == "bare":
        rows = rows[:1] + [r.translate(SLEEVES["fur"]) for r in rows[1:]]
    return x, y, rows


def piece(b, art, view, pal, dy=0, dx=0):
    at = art.get(view)
    if at:
        b.put(at[2], at[0] + dx, at[1] + dy, pal)


def legs_of(look, view, step):
    """Trousers and boots, or the shoes under a hem."""
    v = "d" if view == "u" else view
    wear = look["wear"]
    if wear in SHORT:
        table = LEGS[v]
        rows = table.get(step) or table["stand"]
        if step == "pa" and v == "d" or step == "pb" and v == "d":
            rows = table["stand"]
        return 19, rows
    if wear == "robe":
        return None
    key = "stand" if step in ("stand", "breath", "pa", "pb") else step[0]
    return 22, [SHOES[v][key]]


def compose(look, view, step):
    """One picture of somebody as a Board; view is d, u or l, step one of DIP."""
    b = Board()
    dip = DIP[step]
    wear, cut = look["wear"], look["cut"]
    sleeve = look.get("sleeve") or SLEEVE.get(wear, "sleeve")
    head = HEAD[cut][view]
    more = look.get("more", ())
    walking = step[0] in "ab" or step in ("pa", "pb")
    if look.get("paws"):
        mine = {k: {p: [r.translate(PAW) for r in rows] for p, rows in v.items()} for k, v in (("arms", ARMS[sleeve]), ("hold", HOLD[sleeve]))}
    else:
        mine = {"arms": ARMS[sleeve], "hold": HOLD[sleeve]}
    held = HELD.get(look.get("held"))
    grip = held[0] if held else None
    drop, wide = look.get("drop", 0), look.get("wide", False)   # shorter by so many rows, broader

    # legs
    leg = legs_of(look, view, step)
    if leg and drop:
        y, rows = leg
        cutoff = min(1 if drop < 3 else 2, max(0, len(rows) - 2))
        leg = (y + cutoff, rows[cutoff:])
    trunk = BODY[wear][view]
    if drop:
        # the rows below the arms are the ones a shorter body can do without
        lose = {1: (2,), 2: (2,), 3: (2,), 4: (2, 3)}[drop]
        if wear not in SHORT:
            lose = {1: (6,), 2: (3, 6), 3: (2, 3, 6), 4: (1, 2, 3, 6)}[drop]
        trunk = [r for i, r in enumerate(trunk) if i not in lose]
    body_y = 13 + drop
    if wear not in SHORT:
        body_y = 23 - len(trunk) - (0 if wear == "robe" else 1)
    if wide:
        trunk = widened(trunk)
        if leg:
            leg = (leg[0], widened(leg[1]))
    grown = 1 if wide else 0

    def cut_arm(rows):
        """Arms as long as the body they hang on."""
        lose = {3: (2,), 4: (2,)}.get(drop, ())
        return [r for i, r in enumerate(rows) if i not in lose]
    top = body_y + dip            # the shoulders
    low = top - 13                # how far everything above the hips is down

    def arms_far():
        if view == "l" and walking and wear != "cloak" and grip != "both":
            name = {"a0": "back", "a1": "back1", "b0": "fore", "b1": "fore1"}.get(step)
            if name:
                x, y, rows = swung(name, sleeve)
                if look.get("paws"):
                    rows = [r.translate(PAW) for r in rows]
                b.put([r.translate(FAR) for r in cut_arm(rows)], x + (1 if name.startswith("fore") else -1), y + low)

    def arms():
        if wear == "cloak":
            if grip == "side":
                rows = mine["hold"]["l" if view == "l" else "dr"]
                if view == "l":
                    b.put(rows, 4, 15 + low)
                elif view == "d":
                    b.put(rows, 11, 14 + low)
                else:
                    b.put([r[::-1] for r in rows], 1, 14 + low)
            return
        sw = {"a0": (0, -1), "a1": (0, -1), "b0": (-1, 0), "b1": (-1, 0)}.get(step, (0, 0))
        if view == "l":
            if grip:
                b.put(mine["hold"]["l"], 3, 14 + low)
            else:
                name = {"a0": "fore", "a1": "fore1", "b0": "back", "b1": "back1"}.get(step) if walking else None
                if name:
                    x, y, rows = swung(name, sleeve)
                    if look.get("paws"):
                        rows = [r.translate(PAW) for r in rows]
                    b.put(cut_arm(rows), x, y + low)
                else:
                    b.put(cut_arm(mine["arms"]["l"]), 6, 14 + low)
            return
        left, right = cut_arm(mine["arms"]["dl"]), cut_arm(mine["arms"]["dr"])
        if grip == "both":
            sw = (0, 0)
        bent = grip == "side"
        if not (bent and view == "u"):
            b.put(left, 2 - grown, 14 + low + sw[0])
        if not (bent and view == "d"):
            b.put(right, 14 - len(right[0]) + grown, 14 + low + sw[1])

    def hand():
        """The bent arm goes over what it holds."""
        if grip != "side" or wear == "cloak" or view == "l":
            return
        rows = mine["hold"]["dr"]
        if view == "d":
            b.put(rows, 11 + grown, 14 + low)
        else:
            b.put([r[::-1] for r in rows], 1 - grown, 14 + low)

    def load(front):
        if not held:
            return
        behind = view == "u" and look["held"] not in ("sack", "sheaf", "bow", "pack")
        if look["held"] in ("sack", "sheaf", "bow") and view == "d":
            behind = True
        if front == (not behind):
            nod = low if look["held"] not in ("cane", "lantern_staff", "pitchfork") else 0
            piece(b, held[2], view, held[1], nod)

    def parts(when):
        """Ears, tails, wings: whatever is not in the plan for a person. Each says when its turn is in each view."""
        for part in look.get("parts", ()):
            if part["when"].get(view) == when:
                art = part.get("beat") if part.get("beat") and step in ("breath", "a1", "b0", "pb") else part["art"]
                piece(b, art, view, part.get("pal"), 0 if part.get("still") else low)

    parts("under")
    load(False)
    if look.get("pack") and view != "u":
        if view == "l":
            piece(b, HELD["pack"][2], view, HELD["pack"][1], low)
    arms_far()
    if leg:
        b.put(leg[1], -grown, leg[0])
    # a skirt swings a little with the steps
    sway = {"a0": -1, "a1": 0, "b0": 1, "b1": 0}.get(step, 0) if wear in ("robe", "dress", "coat", "cloak") else 0
    if wear in SHORT:
        b.put(trunk, -grown, top)
    else:
        # the hem stays where it is when somebody breathes or bobs; only what is above it goes down
        cutat = len(trunk) - (4 if wear in ("robe", "dress") else 3)
        upper, lower = trunk[:cutat], trunk[cutat:]
        b.put(lower[1 if dip else 0:], -grown + sway, body_y + cutat + (1 if dip else 0))
        b.put(upper, -grown, top)
        if dip:
            b.put(lower[:1], -grown, top + cutat)
    for name in more:
        if name in OVER:
            pal, art = OVER[name]
            if wide and art.get(view):
                x, y, rows = art[view]
                art = {view: (x, y, rows)}
            piece(b, art, view, pal, low)
    if look.get("pack") and view != "l":
        piece(b, HELD["pack"][2], view, HELD["pack"][1], low)
    if view == "l" and grip == "side":
        load(True)
        arms()
    elif grip == "both":
        load(True)
        arms()
    else:
        arms()
    parts("over")
    # head and hair
    hy = low
    parts("neck")
    for name in look.get("locks", ()):
        b.put(LOCKS[name][view], 0, (11 if name == "braids" else 13) + hy)
    b.put(head, 0, hy)
    capped = look.get("hat")
    if look.get("knot") and capped not in CAPPED:
        k = KNOTS[look["knot"]][view]
        if k:
            b.put(k[2], k[0], k[1] + hy)
    elif look.get("knot") == "back":
        k = KNOTS["back"][view]
        if k:
            b.put(k[2], k[0], k[1] + hy)
    if view != "u":
        for eye in EYES[look.get("eyes", "open")][view]:
            b.put(eye[2], eye[0], eye[1] + hy, eye[3] if len(eye) > 3 else None)
        if look.get("blush", True):
            for (x, y, rows) in BLUSH[view]:
                b.put(rows, x, y + hy)
        if look.get("mouth", True):
            x, y, rows = MOUTH[view]
            b.put(rows, x, y + hy)
        if look.get("beard"):
            y, rows = BEARD[look["beard"]][view]
            b.put(rows, 0, y + hy)
    for name in more:
        if name in FACE:
            pal, art = FACE[name]
            for (x, y, rows) in art.get(view, ()):
                b.put(rows, x, y + hy, pal)
    parts("top")
    if capped:
        pal, art = hat(capped, look)
        turned = SPUN.get(capped) if step in ("breath", "a1", "b0", "pb") else None
        piece(b, turned or art, view, pal, hy)
    if grip != "both" and not (view == "l" and grip == "side"):
        load(True)
    hand()
    return b


def trimmed(pictures):
    """Cuts empty rows and columns off a whole set at once, so that nobody jumps from one picture to the next.
    The feet stay where the anchor expects them: in the middle, two rows above the bottom."""
    boxes = [p.img.getbbox() for p in pictures.values()]
    boxes = [b for b in boxes if b]
    w, h = next(iter(pictures.values())).w, next(iter(pictures.values())).h
    reach = max(max(w // 2 - b[0], b[2] - w // 2) for b in boxes)
    top = min(b[1] for b in boxes)
    out = {}
    for name, p in pictures.items():
        q = Pix(reach * 2, h - top)
        q.img.paste(p.img.crop((w // 2 - reach, top, w // 2 + reach, h)), (0, 0))
        q.p = q.img.load()
        out[name] = q
    return out
