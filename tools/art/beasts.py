"""Badgers, mice, owls, moths and the rest of those who walk on two legs without being people.

They wear what everybody wears (figure.py): a beast is a head, a pair of ears, sometimes a tail or wings, on the
same shoulders. In these drawings 1 to 5 are the fur from light to line and a to d the paler fur round the mouth;
faces seen from the front are drawn as their left half and turned over, with the light left where it was.
"""

from px import rgba, mix, lighter
import figure as F
import palette as P


def whole(half):
    """Both halves of a face or a back out of the left one: the right side is a step further from the light."""
    out = []
    for r, row in enumerate(half):
        row = row.ljust(8, ".")
        right = ""
        for i, ch in enumerate(reversed(row)):
            x = 8 + i
            if ch == "1":
                ch = "2"
            elif ch == "2" and (x >= 12 or x == 11 and r > 4):
                ch = "3"
            elif ch == "3" and x >= 12:
                ch = "4"
            elif ch == "a":
                ch = "b"
            elif ch == "b" and x >= 11:
                ch = "c"
            right += ch
        out.append(row + right)
    return out


def turned(rows):
    """A piece for the other side: turned over, and a little darker."""
    return [r[::-1].translate(str.maketrans("123ab", "233bc")) for r in rows]


# --- heads ---------------------------------------------------------------------------------------------------------

ROUND_D = [".....555", "...55222", "..521122", ".5211222", ".5212222", ".5222222", ".5222222", ".5222222", ".5222222", ".5322222", "..532222", "...53222", "....5555"]
ROUND_U = [".....555", "...55222", "..521122", ".5211222", ".5212222", ".5222222", ".5222222", ".5222322", ".5223222", ".5322232", "..532322", "...53333", "....5555"]
ROUND_L = ["....555555......", "..5522222255....", ".522112222335...", ".5211222222335..", "522122222222335.", "522222222222335.", "522222222222335.", "522222222222335.", "522222222222335.", "522222222223345.",
           ".5222222223345..", ".553222233345...", "...55555555....."]


def with_marks(half, marks):
    """The same half with some rows replaced; a dot in a mark leaves what was there."""
    out = [r.ljust(8, ".") for r in half]
    for r, row in marks.items():
        out[r] = "".join(m if m != "." else o for m, o in zip(row.ljust(8, "."), out[r]))
    return out


def onto(rows, pieces):
    """Side views: patches laid over a head that is there already."""
    grid = [list(r) for r in rows]
    for (x, y, patch) in pieces:
        for r, row in enumerate(patch):
            for c, ch in enumerate(row):
                if ch != "." and 0 <= y + r < len(grid) and 0 <= x + c < len(grid[0]):
                    grid[y + r][x + c] = ch
    return ["".join(r) for r in grid]


HEADS = {
    "mouse": {
        "d": whole(with_marks(ROUND_D, {10: "......bb", 11: "....bbbb", 12: "....55bb"})), "u": whole(ROUND_U), "l": ROUND_L},
    "otter": {
        "d": whole(with_marks(ROUND_D, {9: "......bb", 10: "....bbbb", 11: "....bbbb", 12: "....5ccc"})), "u": whole(ROUND_U),
        "l": onto(ROUND_L, [(1, 9, ["bbbb", "bbbbb", ".bbbb", "..555"])])},
    "bear": {
        "d": whole(with_marks(ROUND_D, {9: "......bb", 10: ".....bbb", 11: ".....bbb", 12: "....55cc"})), "u": whole(ROUND_U),
        "l": onto(ROUND_L, [(1, 9, ["bbb", "bbbb", ".bbb"])])},
    "cat": {"d": whole(with_marks(ROUND_D, {10: "......11", 11: ".....111"})), "u": whole(ROUND_U), "l": ROUND_L},
    "hare": {
        "d": whole(with_marks(ROUND_D, {10: "......bb", 11: ".....bbb", 12: "....55bb"})), "u": whole(ROUND_U), "l": onto(ROUND_L, [(1, 10, ["bbb", ".bbb"])])},
    "mole": {
        "d": whole(with_marks(ROUND_D, {9: "......11", 10: ".....111", 11: "......11"})), "u": whole(ROUND_U), "l": ROUND_L},
    "fox": {
        "d": whole(with_marks(ROUND_D, {7: "..b.....", 8: "..bb....", 9: "..bbbb.b", 10: "..5bbbbb", 11: "...5bbbb", 12: "....55bb"})), "u": whole(ROUND_U),
        "l": onto(ROUND_L, [(1, 9, ["bbbbbb", "bbbbbbb", ".bbbbb", "..555"])])},
    "badger": {
        "d": whole([".....555", "...5544a", "..5b44aa", ".5bb44aa", ".5bb44ab", ".5bb44ab", ".5b444ab", ".5b444ab", ".5b444ab", ".5b44bbb", "..5bbbbb", "...5bbbb", "....55bb"]),
        "u": whole([".....555", "...5533b", "..52333b", ".522333b", ".522333b", ".522333b", ".522333b", ".523333b", ".523333c", ".533333c", "..533333", "...53334", "....5555"]),
        "l": ["....555555......", "..55bbbbb255....", ".5bbbbbbb2235...", ".5bbb44444335...", "5bb44444444335..", "5b444444443335..", "5444444444bb35..", "544444444bbb35..", "bbbbb444bbbb35..", "bbbbbbbbbbb335..",
              ".5bbbbbbbb335...", ".55cbbbbc355....", "...5555555......"]},
    "hedgehog": {
        "d": whole(["..5..5.5", ".5455454", "54344343", ".5434343", "54343434", ".54343bb", "5434bbbb", ".543bbbb", "5434bbbb", ".545bbbb", "..55bbbb", "...55bbb", "....55cc"]),
        "u": whole(["..5..5.5", ".5455454", "54344343", ".5432343", "54343434", ".5434324", "54343434", ".5432434", "54343434", ".5434343", "..543434", "...55454", "....5555"]),
        "l": [".5..5..5..5.....", "545.545.545.5...", ".5445443445.45..", "..54343434454 5.".replace(" ", "4"), ".5434343434345..", ".5b3434343434454", "5bbb343434343455", "5bbbb343434344..", "5bbbbb343434345.", "5bbbbbb4343445..",
              ".5bbbbbc43455...", "..5bbbcc5455....", "...55555555....."]},
    "owl": {
        "d": whole(["...55555", "..522222", ".5221222", ".5212223", ".52bbb33", ".5bbbbb3", ".5bbbbbb", ".5bbbbbb", ".52bbbbb", ".522bbb3", "..522222", "...53232", "....5555"]),
        "u": whole(["...55555", "..522222", ".5221222", ".5212223", ".5222322", ".5223222", ".5222232", ".5232222", ".5222322", ".5223222", "..522232", "...53323", "....5555"]),
        "l": ["....5555555.....", "..5522222225....", ".522122222235...", ".52bb12223235...", "5bbbbb222223 35.".replace(" ", "2"), "5bbbbbb22322335.", "5bbbbbb22222335.", "5bbbbbb23222335.", "5bbbbb222232345.", ".5bbb2232223345.",
              ".552222322335...", "...532323355....", "....5555555....."]},
    "bird": {
        "d": whole(with_marks(ROUND_D, {9: "...bbb..", 10: "...bbbbb", 11: "....bbbb", 12: "....5bbb"})), "u": whole(ROUND_U), "l": onto(ROUND_L, [(2, 9, ["bbb", "bbbbb", ".bbbbb"])])},
    "crow": {"d": whole(ROUND_D), "u": whole(ROUND_U), "l": ROUND_L},
    "moth": {
        "d": whole([".....555", "...55222", "..521122", ".5211222", ".5212222", ".5222222", ".5222222", ".5222222", ".5222222", ".5322222", "..532222", "...53222", "....5555"]),
        "u": whole(ROUND_U), "l": ROUND_L},
    "toad": {
        "d": whole(["..52222.", ".5222225", ".5222222", "52122222", "51222222", "52222222", "52222222", "55522222", "5bb55555", "5bbbbbbb", ".5bbbbbb", "..5cbbbb", "...55555"]),
        "u": whole(["..52222.", ".5222225", ".5222222", "52122222", "51222222", "52222232", "52232222", "52222222", "52223222", "53222222", ".5322223", "..533333", "...55555"]),
        "l": ["....52222.......", "...5222225555...", "..522222222225..", ".52222222222335.", "5221222222222335", "5222222222223335", "5222222222233335", "5555222222333345", "5bbb555555533345", "5bbbbbbbbbc33345", ".5bbbbbbbbcc345.",
              "..5cbbbbbcc55...", "...55555555....."]},
}
F.HEAD.update(HEADS)


# --- eyes, noses, mouths ------------------------------------------------------------------------------------------------

def looks(front, side, iris=None):
    """Eyes from the front and from the left; those with a colour of their own bring it along."""
    if iris:
        tones = {"G": rgba(iris), "e": rgba("1a1428"), "w": rgba("ffffff"), "o": P.INK, "5": F.shade(rgba(iris), 0.7)}
        front, side = [p + (tones,) for p in front], [p + (tones,) for p in side]
    return {"d": front, "l": side}


PAIR = ["ee", "we", "ie"]
F.EYES.update({
    "beast": looks([(4, 7, PAIR), (10, 7, PAIR)], [(5, 6, PAIR)]),
    "tiny": looks([(4, 8, ["w", "e"]), (11, 8, ["w", "e"])], [(5, 7, ["w", "e"])]),
    "badger": looks([(4, 7, ["oo", "wo", "GG"]), (10, 7, ["oo", "wo", "GG"])], [(6, 5, ["oo", "wo", "GG"])], "e0a050"),
    # three rows of green with a slit
    "cat": looks([(3, 6, [".GGG", "GGeG", "GGeG", ".GeG"]), (9, 6, ["GGG.", "GeGG", "GeGG", "GeG."])], [(2, 6, [".GG.", "GeGG", "GeGG", ".eG."])], "8fe05a"),
    # rings of gold round a well of ink
    "owl": looks([(3, 4, [".GGG", "GweG", "GeeG", "GGG."]), (9, 4, ["GGG.", "GweG", "GeeG", ".GGG"])], [(1, 4, [".GG.", "GweG", "GeeG", ".GG."])], "ffb42e"),
    "crow": looks([(4, 6, ["GGG", "GeG", "GGG"]), (9, 6, ["GGG", "GeG", "GGG"])], [(3, 6, ["GGG", "GeG", "GGG"])], "ffc83a"),
    "moth": looks([(2, 5, [".eee", "ewee", "ewee", "eeee", "eiie", ".ii."]), (10, 5, ["eee.", "ewee", "ewee", "eeee", "eiie", ".ii."])], [(1, 5, [".eee", "ewee", "ewee", "eeee", "eiie", ".ii."])]),
    "toad": looks([(2, -2, ["5GG5", "GwGG", "GeeG", "5GG5"]), (10, -2, ["5GG5", "GwGG", "GeeG", "5GG5"])], [(4, -2, ["5GG5", "GwGG", "GeeG", "5GG5"])], "ffb42e"),
    "frog": looks([(1, -3, [".5555.", "5GGGG5", "5GwoG5", "5GooG5", "5GGGG5"]), (9, -3, [".5555.", "5GGGG5", "5GwoG5", "5GooG5", "5GGGG5"])], [(3, -3, [".5555.", "5GGGG5", "5GwoG5", "5GooG5", "5GGGG5"])], "ffffff"),
})


def at(x, y, rows):
    return (x, y, rows)


def both(x, y, rows, back=None):
    """The same piece left and right, seen from the front; from behind the inside of an ear does not show."""
    w = len(rows[0])
    rows2 = turned(rows)
    wide = 16 - 2 * x
    front = [a + "." * (wide - 2 * w) + b for a, b in zip(rows, rows2)]
    rear = [r.replace("n", "2").replace("N", "3") for r in front]
    return front, rear


def ears(x, y, rows, side, far=None):
    """Ears as a part: behind the head from the front, on top of it from the side."""
    front, rear = both(x, y, rows)
    parts = [{"when": {"d": "neck", "u": "neck"}, "art": {"d": (x, y, front), "u": (x, y, rear)}}]
    parts.append({"when": {"l": "top"}, "art": {"l": side}})
    if far:
        parts.append({"when": {"l": "neck"}, "art": {"l": far}})
    return parts


def snout(front, side, pal=None):
    return [{"when": {"d": "top", "l": "top"}, "art": {"d": front, "l": side}, "pal": pal}]


def tail(back, side, beat=None, pal=None):
    """Behind the legs from the side, over the coat from behind."""
    part = {"when": {"u": "over", "l": "under"}, "art": {"u": back, "l": side}, "pal": pal, "still": True}
    if beat:
        part["beat"] = {"u": beat[0], "l": beat[1]}
    return [part]


NOSE = dict(k=P.INK, K=rgba("4a4058"), n=rgba("f0889c"), N=rgba("c4607c"), w=rgba("ffffff"))
BEAK = dict(F.hues("ghz", [rgba("ffd45a"), rgba("e89a2c"), rgba("a8601c")]))
HORN = dict(F.hues("6789", [rgba("a8a8bc"), rgba("7e7e96"), rgba("565670"), rgba("2a2840")]))

FEATHERS = {"d": None}

KINDS = {
    "mouse": dict(
        eyes="beast", parts=ears(-3, -4, ["..5555..", ".512225.", "512nnn35", "52nnnN35", "52nnnN35", "523nN335", ".533335.", "..5555.."],
                                 (6, -4, [".55555.", "5122225", "52nnn35", "52nnN35", "523N335", ".53335.", "..555.."]), (2, -4, [".5555.", "533345", "533345", ".5555."]))
        + snout((7, 10, ["nn", "kk", "ww"]), (-2, 8, ["..555.", ".52222", "nn2bbb", "n5bbbb", ".555bb"]), NOSE)
        + tail((7, 17, ["n....", "nn...", ".Nn..", "..Nn.", "...Nn", "...N."]), (10, 18, ["......n", ".....nN", "nn..nN.", ".Nnnn..", "..NN..."]), None, NOSE)),
    "otter": dict(
        eyes="beast", parts=ears(-1, 0, [".555.", "51225", "52435", "53335", ".555."], (8, 0, [".555.", "51225", "52435", "53335", ".555."]))
        + snout((6, 9, [".kk.", "kKkk", ".kk."]), (-1, 8, [".55..", "kkbbb", "kkbbb", "5bbbb", ".5555"]), NOSE)
        + tail((6, 17, ["5225", "5225", "5235", "5235", ".55."]), (10, 18, ["52....", "5225..", ".52225", "..5335", "...55."]))),
    "bear": dict(
        eyes="beast", parts=ears(-1, -2, [".5555.", "512225", "523435", "524435", ".5335."], (8, -2, [".5555.", "512225", "523435", "524435", ".5555."]))
        + snout((6, 9, ["kkkk", ".kk.", ".KK."]), (-1, 8, [".55..", "kkbbb", "kkbbb", "5bbbb", ".5555"]), NOSE)),
    "badger": dict(
        eyes="badger", parts=ears(-1, -1, [".5555.", "5bbb45", "5b4445", "544445", ".5555."], (8, -1, [".5555.", "5bbb45", "5b4445", "544445", ".5555."]))
        + snout((6, 10, [".kk.", "kKkk", ".kk."]), (-3, 7, ["...555", ".55bbb", "kkbbbb", "kkbbbb", ".55bbb", "...555"]), NOSE)
        + tail((6, 17, [".55.", "5bb5", "5bb5", ".55."]), (11, 17, ["55..", "5bb5", "5bb5", ".55."]))),
    "cat": dict(
        eyes="cat", parts=ears(0, -4, [".5.....", "525....", "5225...", "52n25..", "52nn25.", "52nnn25"], (6, -4, ["...5...", "..525..", ".5n225.", ".5nn25.", "5nnn225", "5222222"]), (1, -3, ["..5...", ".535..", ".5335.", "533335"]))
        + snout((7, 9, ["nn", ".k"]), (-1, 8, [".5..", "n111", ".511", "..55"]), NOSE)
        + tail((9, 11, ["...55.", "..5225", "..5235", ".5225.", "5225..", "5235..", ".5225.", "..55.."]), (11, 9, ["..555", ".5225", ".5235", "..525", ".5225", "5225.", "5235.", ".55.."]),
               ((9, 11, [".55...", "5225..", "5235..", ".5225.", ".5225.", "5235..", "5225..", ".55..."]), (11, 9, [".555.", "5225.", "5235.", ".525.", ".5225", "5225.", "5235.", ".55.."])))),
    "fox": dict(
        eyes="beast", parts=ears(-1, -5, [".5......", "545.....", "5445....", "52b45...", "52bb25..", "52bbb25.", "522bb225"], (6, -5, ["...5...", "..545..", ".54445.", ".5bb25.", "5bbb225", "5bb2222", "5222222"]), (1, -4, ["..5...", ".545..", "54435.", "533335"]))
        + snout((7, 10, ["kk", "kk"]), (-4, 8, ["....555", "..55222", "kk22bbb", "kk5bbbb", "..55bbb", "....555"]), NOSE)
        + tail((8, 11, ["...555.", "..52225", ".522235", ".522235", "5222235", "522233 5".replace(" 5", "5"), "5bbb335", "5bbbc5.", ".5bb5..", "..55..."]),
               (10, 9, ["...5555.", "..522225", ".5212235", ".5222235", ".522235.", "522335..", "52335...", "5bb5....", ".55....."]),
               ((8, 11, ["..555..", ".52225.", "522235.", "522235.", "5222235", "5222335", "5bbb335", ".5bbbc5", "..5bb5.", "...55.."]), (10, 10, ["...5555.", "..522225", ".5212235", ".5222235", "5222235.", "522335..", "5bbb5...", ".555...."])))),
    "hare": dict(
        eyes="beast", parts=ears(1, -9, [".55...", "5225..", "52n35.", "52n35.", "52nn35", "52nn35", "52nn35", "52nn35", ".52n35", ".52235"], (6, -9, ["..55..", ".5225.", ".52n35", "52nn35", "52nn35", "52nn35", "52nn35", "52n35.", "52235.", ".5335."]),
                                 (10, -8, ["..555.", ".52235", ".53335", "53335.", "53335.", "5335..", "5335..", ".55..."]))
        + snout((7, 9, ["nn", "NN", "kk", "ww"]), (-1, 8, [".55.", "n2bb", "N5bb", ".5bb"]), NOSE)
        + tail((6, 17, [".55.", "5ab5", "5bb5", ".55."]), (11, 17, [".55.", "5ab5", "5bb5", ".55."]))),
    "mole": dict(
        eyes="tiny", parts=snout((6, 9, [".nn.", "nnnN", ".NN."]), (-3, 8, ["..5555", "nn1222", "nn1222", "N52222", ".55555"]), NOSE)),
    "hedgehog": dict(eyes="beast", parts=snout((7, 10, ["kk", "kk"]), (-2, 8, ["..55..", ".5bbbb", "kkbbbb", "k5bbbb", "..55bb"]), NOSE)),
    "owl": dict(
        eyes="owl", parts=ears(1, -3, ["55....", "5255..", "52225.", "522225", "522222"], (6, -3, ["...55", "..525", ".5225", "52225", "52225"]), (2, -2, ["55...", "535..", "5335.", "53335"]))
        + snout((7, 7, ["gh", "gh", "hz"]), (-1, 7, ["ggb", "hhb", ".z."]), BEAK)),
    "bird": dict(eyes="beast", parts=snout((6, 9, [".gh.", "gghh", "hhzz", ".zz."]), (-3, 8, ["..zz.", ".ggh.", "gghhh", ".zzzz"]), BEAK)
                 + tail((6, 17, ["5225", "5235", "5235", "5335", ".55."]), (10, 17, ["522...", "52225.", ".53335", "..5555"]))),
    "crow": dict(eyes="crow", parts=snout((6, 8, [".67.", "6678", "6778", "7788", ".88."]), (-4, 7, ["...999", ".96667", "967777", "988888", "..9999"]), HORN)
                 + tail((6, 17, ["5225", "5235", "5235", "5335", ".55."]), (10, 17, ["522...", "52225.", ".53335", "..5555"]))),
    "moth": dict(
        eyes="moth", parts=[
            {"when": {"d": "neck", "u": "neck", "l": "neck"}, "art": {
                "d": (0, -6, [".11..........22.", "1221........2332", "1122........2233", ".1221......2332.", "..122......233..", "...122....233...", "....52....25...."]),
                "u": (0, -6, [".11..........22.", "1221........2332", "1122........2233", ".1221......2332.", "..122......233..", "...122....233...", "....52....25...."]),
                "l": (0, -6, [".11.....11......", "1221...1221.....", "1122...1122.....", ".1221...1221....", "..122....122....", "...122...122....", "....52...52....."])}},
            # the ruff
            {"when": {"d": "neck", "u": "neck", "l": "neck"}, "art": {
                "d": (1, 11, [".aababbabbbc..", "abbabbabbabbc.", "babbabbabbcbcc", ".cbcbbcbbcbcd.", "..dcddcddcdd.."]),
                "u": (1, 11, [".aababbabbbc..", "abbabbabbabbc.", "babbabbabbcbcc", ".cbcbbcbbcbcd.", "..dcddcddcdd.."]),
                "l": (2, 11, [".aababbabbc.", "abbabbabbabc", "babbabbabbcc", ".cbcbbcbbcd.", "..dcddcddd.."])}}]),
    "toad": dict(eyes="toad", parts=[]),
    "frog": dict(eyes="frog", parts=[]),
}
F.HEAD["frog"] = F.HEAD["toad"]

# --- wings -------------------------------------------------------------------------------------------------------------------

WING = ["...5555...", "..521125..", ".52112225.", ".51122235.", "5212222235", "52122bb235", "5222bccb35", "5222bccb35", ".5222bb235", ".552222235", "...5532235", "..52223335", ".522b22335", ".52bcb2335", ".5322b3335", "..5333335.", "...55555.."]
WING_BEAT = ["....5555..", "...521125.", "..5211225.", "..5112235.", ".52122235.", ".5212b235.", ".522bcb35.", ".522bcb35.", "..522b235.", "..5522235.", "....55235.", "...522335.", "..52b2335.", "..5bcb335.", "..532b335.", "...53335..", "....555..."]


def wings(pal):
    """A moth's: behind her from the front, over her coat from the back."""
    def pair(rows, x):
        r = turned(rows)
        gap = 16 - 2 * (x + len(rows[0]))
        if gap >= 0:
            return [a + "." * gap + b for a, b in zip(rows, r)]
        # from behind they meet in the middle
        cut = -gap // 2
        return [a[:len(a) - cut] + b[cut:] for a, b in zip(rows, r)]
    return [{"when": {"d": "under", "u": "over", "l": "over"}, "pal": pal,
             "art": {"d": (-5, 4, pair(WING, -5)), "u": (-3, 6, pair(WING, -3)), "l": (9, 6, [r[::-1] for r in WING])},
             "beat": {"d": (-5, 4, pair(WING_BEAT, -5)), "u": (-3, 6, pair(WING_BEAT, -3)), "l": (8, 6, [r[::-1] for r in WING_BEAT])}}]


# birds have those instead of arms
F.ARMS["wing"] = {"dl": [".52.", "5223", "5223", "5233", ".533", "..55"], "dr": [".35.", "3235", "3335", "3335", "335.", "55.."], "l": ["52223", "521235", "522335", "523335", ".53335", "..555."]}
F.HOLD["wing"] = {"dr": [".35.", "3235", "3335", ".555"], "l": ["..5222", ".52233", "52333.", ".555.."]}
F.SLEEVES["wing"] = str.maketrans("ABCDEabcd", "122351235")
# a coat's sleeve with feathers at the end of it
F.ARMS["cuff"] = {"dl": ["EB.", "EBC", "EBD", "523", ".55"], "dr": [".CE", "BDE", "CDE", "235", "55."], "l": ["DABC", "DABE", "DABE", "5223", ".55."]}
F.HOLD["cuff"] = {k: [r.translate(F.PAW) for r in v] for k, v in F.HOLD["sleeve"].items()}


# --- things only they wear or carry ----------------------------------------------------------------------------------------------

F.HATS["thimble"] = (dict(F.felt("a4a8c2"), g=rgba("e8eaf6"), h=rgba("8688a6")), F.all_round(3, -5, [
    "..555555..", ".51122335.", ".51g2h3h5.", ".512g3h45.", "51g2h3h345", "5122223345", "5333333445", ".55555555."], 0))
F.OVER["bandana"] = (dict(R=rgba("d8464a"), S=rgba("a02c3c"), T=rgba("6a1a2c")), {
    "d": (3, 12, ["TRRRRRRRST", ".TRRRRRST.", "..TSRRST..", "...TSST...", "....TT...."]), "u": (3, 12, ["TRRRRRRRST", ".TTTRRTTT.", "...RT.RT..", "...T...T.."]), "l": (3, 12, ["TRRRRRRRST", ".TRRRSTTST", ".TSRT...TT", "..TT......"])})
F.OVER["bowtie"] = (dict(R=rgba("e0484c"), S=rgba("a02c3c"), T=rgba("5a1424")), {
    "d": (5, 13, ["RT..TR", "RRSSRR", "ST..TS"]), "l": (4, 13, ["RT.", "RRS", "ST."])})
F.OVER["watch"] = (dict(g=F.GOLD[0], h=F.GOLD[1], z=F.GOLD[2], w=rgba("fffaf0"), o=P.INK), {"d": (4, 14, ["h.......", ".h......", "..h.zzz.", "...zwwwz", "...zwoz.".replace("z.", "zz"), "....zzz."][:6]), "l": (4, 15, ["h...", ".zz.", "zwoz", ".zz."])})
F.OVER["tails"] = (dict(w=rgba("ffffff"), W=rgba("d4d0e0"), R=rgba("d8464a")), {"d": (6, 13, ["wwwW", "wRRW", ".wW.", ".wW."]), "l": (4, 13, ["ww", "RW", "w."])})
F.OVER["napkin"] = (F.LINEN, {"d": (1, 16, ["FGGJ", "FGHJ", "FGHJ", "GGHJ", "JJJJ"]), "u": (11, 16, ["FGGJ", "FGHJ", "FGHJ", "GGHJ", "JJJJ"]), "l": (4, 16, ["FGGJ", "FGHJ", "GGHJ", "JJJJ"])})
F.OVER["cards"] = (dict(w=rgba("ffffff"), W=rgba("dcd8ea"), R=rgba("d8464a"), o=rgba("3a3048")), {"d": (5, 15, ["owwow.", "owRwwo", "owwwRo", ".owwwo", "..ooo."]), "l": (2, 15, ["oww.", "oRwo", "owwo", ".oo."])})
TOOL = F.TOOL
F.HELD["ladle"] = ("side", TOOL, {
    "d": (13, 2, [".999.", "96779", "97789", ".979.", ".969.", ".969.", ".969.", ".969.", ".969.", ".969.", ".969.", ".969.", ".969.", ".969.", ".969."]),
    "u": (-2, 2, [".999.", "96779", "97789", ".979.", ".969.", ".969.", ".969.", ".969.", ".969.", ".969.", ".969.", ".969.", ".969.", ".969.", ".969."]),
    "l": (0, 2, [".999.", "96779", "97789", ".979.", ".969.", ".969.", ".969.", ".969.", ".969.", ".969.", ".969.", ".969.", ".969.", ".969.", ".969."])})
F.HELD["toothpick"] = ("side", dict(TOOL, a=rgba("fbe8b8"), b=rgba("d8b070"), c=rgba("8a6434")), {
    "d": (13, -3, [".c.", "cac", "cac"] + ["abc"] * 18), "u": (0, -3, [".c.", "cac", "cac"] + ["abc"] * 18), "l": (1, -3, [".c.", "cac", "cac"] + ["abc"] * 18)})
OAR = [".4444.", "412234", "412234", "412334", "412334", ".4234.", "..24..", "..24..", "..24..", "..24..", "..24..", "..24..", "..24..", "..24..", "..24..", "..24..", "..24..", "..24..", "..24..", "..24..", "..24..", "..24..", "..24..", "..34.."]
F.HELD["oar"] = ("side", TOOL, {"d": (12, -1, OAR), "u": (-2, -1, OAR), "l": (-1, -1, OAR)})
SIGN = ["9999999", "9wwwww9", "9wRRRw9", "9wRwRw9", "9wRRRw9", "9wRwww9", "9wwwww9", "9999999", "...24..", "...24..", "...24..", "...24..", "...24..", "...24.."]
F.HELD["paddle"] = ("side", TOOL, {"d": (11, 4, SIGN), "u": (-2, 4, SIGN), "l": (-1, 4, SIGN)})
F.HELD["baton"] = ("side", TOOL, {"d": (13, 8, ["....w", "...ws", "...w.", "..ws.", "..w..", ".ws..", ".w...", "42..."]), "u": (-2, 8, ["w....", "sw...", ".w...", ".sw..", "..w..", "..sw.", "...w.", "...24"]), "l": (-1, 8, ["w....", "sw...", ".w...", ".sw..", "..w..", "..sw.", "...w.", "...24"])})
F.HELD["brushes"] = ("side", dict(TOOL, B=rgba("4a78d0"), G=rgba("58a84a")), {"d": (12, 9, [".R.B.", "RR.BG", "s6.6G", ".24s6", ".2424", ".2424"]), "u": (-1, 9, [".R.B.", "RR.BG", "s6.6G", ".24s6", ".2424", ".2424"]), "l": (1, 9, [".R.B.", "RR.BG", "s6.6G", ".24s6", ".2424", ".2424"])})
TOOL = dict(TOOL, s=rgba("cfc8d4"))
BOW = {"d": (12, 3, ["42...", "s24..", "s.24.", "s..24", "s..24", "s..24", "s..24", "s..24", "s..24", "s..24", "s..24", "s..24", "s..24", "s.24.", "s24..", "42..."]),
       "u": (-1, 3, ["...24", "..42s", ".42.s", "42..s", "42..s", "42..s", "42..s", "42..s", "42..s", "42..s", "42..s", "42..s", "42..s", ".42.s", "..42s", "...24"]),
       "l": (0, 3, ["...24", "..42s", ".42.s", "42..s", "42..s", "42..s", "42..s", "42..s", "42..s", "42..s", "42..s", "42..s", "42..s", ".42.s", "..42s", "...24"])}
F.HELD["longbow"] = ("side", TOOL, BOW)
F.OVER["quiver"] = (dict(TOOL, F=rgba("f0ecf8"), G=rgba("d8464a")), {
    "u": (6, 8, ["F.G.F.", "FFGGF.", ".4444.", "412234", "412334", ".412234"[:6], ".41233", "..4122", "..4444"]), "l": (10, 9, ["F.G.", "FGGF", "4444", "4124", "4124", "4134", ".444"])})
F.FACE["bloom"] = (dict(P=rgba("ffb8d0"), Q=rgba("e8749c"), R=rgba("9c3c64"), y=rgba("ffe07a")), {
    "d": [(11, -4, [".PP.P.", "PPQPPQ", ".PyyQ.", "PQyyPQ", "QQPPQR", ".R.QR."])], "u": [(-1, -4, [".PP.P.", "PPQPPQ", ".PyyQ.", "PQyyPQ", "QQPPQR", ".R.QR."])], "l": [(8, -3, [".PP.P.", "PPQPPQ", ".PyyQ.", "PQyyPQ", "QQPPQR", ".R.QR."])]})


F.FACE["spectacles"] = (dict(G=rgba("d8b85a"), W=rgba("eaf4ff"), e=rgba("1a1428")), {
    "d": [(3, 5, [".GG....GG.", "GWWGGGGWWG", "GWeG..GWeG", ".GG....GG."])], "l": [(3, 5, [".GG....", "GWWGGGG", "GWeG...", ".GG...."])]})


# --- who they are ------------------------------------------------------------------------------------------------------------------

def beast(kind, wear, second="e8dcc0", boots=None, **more):
    look = dict(kind=kind, wear=wear, second=rgba(second), **more)
    if boots:
        look["boots"] = rgba(boots)
    return look


CREAM = "e8d6bc"
DRESS = {
    "ladle": beast("badger", "tunic", "f4f0fa", more=("apron",), held="ladle", wide=True),
    "crumb": beast("mouse", "armour", "f0e6cc", hat="thimble", held="toothpick", drop=3),
    "grumbleton": beast("toad", "vest", "efe4cc"),
    "hoot": beast("owl", "coat", "f4f0fa", more=("bowtie", "napkin"), drop=2, sleeve="cuff"),
    "nell": beast("otter", "jacket", "f0e6cc", held="oar"),
    "talon": beast("owl", "pelt", wide=True, sleeve="wing"),
    "burrow": beast("fox", "pelt", drop=3),
    "rue": beast("hare", "tunic", "e8dcc0", held="longbow", more=("quiver",)),
    "vesper": beast("moth", "coat", "f4f0fa", hat="tophat", held="paddle", winged=True),
    "sly": beast("cat", "pelt", more=("bandana",)),
    "madame_moth": beast("moth", "robe", "f0e4f4", more=("cards",), winged=True),
    "tock": beast("mouse", "vest", "f4f0fa", more=("watch",), drop=3),
    "grist": beast("mole", "overalls", "e0d4b0", hat="hardhat", more=("spectacles",)),
    "kettlebell": beast("bear", "tunic", "f4f0fa", hat="chef", more=("apron",), wide=True),
    "pim": beast("mole", "overalls", "e0d4b0", hat="hardhat", drop=3),
    "fret": beast("hedgehog", "dress", "f0e8fa"),
    "lark": beast("bird", "coat", "f4f0fa", "e0a030", more=("tails",), held="baton", sleeve="cuff", crest=True),
    "pipit": beast("bird", "pelt", boots="e0a030", drop=3, sleeve="wing"),
    "cawdor": beast("crow", "vest", "e4e2ee", "4a4a5e", more=("bowtie",), sleeve="cuff"),
    "marigold": beast("frog", "dress", "fff0f6", more=("bloom",)),
    "mask_moth": beast("moth", "coat", "f4f0fa", hat="tophat", winged=True),
    "mask_badger": beast("badger", "coat", "f4f0fa", more=("bowtie",), wide=True),
    "mask_toad": beast("toad", "vest", "efe4cc"),
    "mole_a": beast("mole", "overalls", "e0d4b0", hat="hardhat", held="sack"),
    "mole_b": beast("mole", "tunic", "e0d4b0", hat="hardhat", held="sack"),
    "mole_c": beast("mole", "overalls", "e0d4b0", hat="hardhat", held="loaf", drop=3),
}

# the paler fur; what is not here is cream
PALE = {"badger": "f6f2fa", "bear": "d8b088", "otter": "d8b890", "crow": "56546c", "moth": "f6f0fa", "toad": "c8d490", "frog": "f0ecc0", "mole": "8a7c86", "fox": "fff2e0", "cat": "5a4e68", "owl": "f0e4cc"}


MARIGOLD = dict(fur=[rgba("2a6a34"), rgba("3f8a3e"), rgba("62ae4c"), rgba("a0d870")], clothes=rgba("f4a8c8"))


def frames(nid, look):
    """All the pictures of one beast; look is its line in nightfolk.py or crowd.py: the fur and the cloth."""
    wear = DRESS[nid]
    kind = wear["kind"]
    fur = look["fur"]
    cloth = look.get("clothes") or fur[1]
    pale = rgba(PALE.get(kind, CREAM))
    if nid == "talon":
        pale = rgba("dcdce4")
    plan = KINDS[kind]
    pal = F.paint(pale, fur[2], cloth, wear["second"], look.get("legs") or fur[1], wear.get("boots") or fur[0])
    pal.update(F.hues("12345", [lighter(fur[3], 0.12), fur[2], mix(fur[2], fur[1], 0.6), mix(fur[1], fur[0], 0.4), F.shade(fur[0], 0.46)]))
    pal.update(n=NOSE["n"], N=NOSE["N"])
    parts = list(plan["parts"])
    if wear.get("winged"):
        tones = F.hues("12345", [mix(fur[3], rgba("ffffff"), 0.45), fur[3], mix(fur[3], fur[2], 0.5), fur[2], fur[0]])
        tones.update(F.hues("abcd", [rgba("fff2c0"), rgba("ffd98a"), rgba("7c4a6a"), fur[0]]))
        parts = wings(tones) + parts
    if wear.get("crest"):
        parts.append({"when": {"d": "neck", "u": "neck", "l": "neck"}, "art": {"d": (6, -4, ["..5...", ".525..", ".5225.", "52235.", "522235"]), "u": (6, -4, ["..5...", ".525..", ".5225.", "52235.", "522235"]), "l": (6, -4, ["....55", "..5525", ".52235", "52235.", "5225.."])}})
    whole_look = dict(wear, cut=kind, eyes=plan["eyes"], parts=parts, blush=False, mouth=False, paws=wear.get("sleeve") not in ("wing", "cuff"))
    out = {}
    import people
    for d in "dulr":
        for pose, step in people.POSES.items():
            p = F.compose(whole_look, "l" if d == "r" else d, step).pix(pal)
            out[d + pose] = p.flipped() if d == "r" else p
    return F.trimmed(out)
