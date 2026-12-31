"""Those who fit no pattern: lights with a face, a scarecrow, an oak, spiders of three sizes, a sun and what is left of
one, and a very small piece of the dark. Drawn by hand or by a little geometry, with the same light as everybody
else: from the top left, warm where it falls and violet where it does not.
"""
import math

from px import Pix, rgba
import figure as F
import palette as P

INK = P.INK


def tones(*hexes):
    """Characters 1 to 5 (and on) for a ramp from light to line."""
    return dict(zip("123456789", [rgba(h) for h in hexes]))


FACE = {"o": rgba("2a1420"), "w": rgba("ffffff"), "m": rgba("a8481c"), "n": rgba("ff9a6a")}


def picture(rows, pal, w, h, x=None, y=None):
    """A grid on a sheet of its own, standing on the ground line (two rows above the bottom) unless told otherwise."""
    p = Pix(w, h)
    x = (w - len(rows[0])) // 2 if x is None else x
    y = h - 1 - len(rows) if y is None else y
    p.grid(rows, pal, x, y)
    return p


def face(p, cx, cy, d, pal=FACE, wide=2, glad=False):
    """Two eyes, a blush and a small mouth, turned the way it is going."""
    if d == "u":
        return
    dx = {"d": 0, "l": -2, "r": 2}[d]
    for s in (-1, 1):
        x = cx + dx + (s * wide if s > 0 else -wide - 1)
        if glad:
            p.set(x, cy, pal["o"])
            p.set(x + 1, cy, pal["o"])
            p.set(x - 1, cy + 1, pal["o"])
            p.set(x + 2, cy + 1, pal["o"])
        else:
            for (ax, ay, c) in ((0, 0, "o"), (1, 0, "o"), (0, 1, "w"), (1, 1, "o"), (0, 2, "o"), (1, 2, "o")):
                p.set(x + ax, cy - 1 + ay, pal[c])
        p.set(x + (2 if s > 0 else -1), cy + 2, pal["n"])
    p.set(cx + dx - 1, cy + 3, pal["m"])
    p.set(cx + dx, cy + 3, pal["m"])


# --- lights ------------------------------------------------------------------------------------------------------------

PIP = [
    "......55......",
    ".....5135.....",
    ".....51235....",
    "....511235....",
    "...51112235...",
    "..5111122335..",
    ".511111222335.",
    ".511111222334.",
    ".511112222334.",
    ".521112222334.",
    ".522222223345.",
    "..5332233445..",
    "...55444455...",
    ".....5555.....",
]
PIP_LEAN = [
    ".......55.....",
    "......5135....",
    "....551235....",
    "...5111235....",
    "...51112235...",
] + PIP[5:]


def pip(d, f, pal=None):
    pal = pal or tones("fffbe6", "ffe58a", "f8bd44", "e08a26", "9a4a16")
    p = Pix(20, 26)
    y = 8 - f
    p.grid(PIP_LEAN if f else PIP, pal, 3, y)
    face(p, 10, y + 8, d)
    # a spark that has come off
    for (x, yy) in (((16, 6), (4, 9)) if f else ((15, 5), (5, 8))):
        p.set(x, yy, pal["2"])
    return p


def lumen(d, f):
    pal = tones("ffffff", "cfe6ff", "93bcf6", "5f86dc", "2f3f86")
    p = Pix(20, 26)
    y = 8 - f
    gem = [
        "......55......",
        ".....5125.....",
        "....511225....",
        "...51112235...",
        "..5111122235..",
        ".511111222335.",
        ".511111222334.",
        ".511112222334.",
        ".521112223334.",
        "..5222233345..",
        "...52233345...",
        "....523345....",
        ".....5345.....",
        "......55......",
    ]
    p.grid(gem, pal, 3, y)
    face(p, 10, y + 7, d, dict(FACE, m=rgba("3a4a9a"), n=rgba("a8a0f0")))
    for (x, yy) in (((17, 9), (3, 17)) if f else ((17, 12), (3, 14))):
        p.set(x, yy, pal["1"])
        p.set(x, yy + 1, pal["3"])
    return p


STAR = [
    ".......55.......",
    "......5135......",
    "......5125......",
    ".....511235.....",
    ".....511235.....",
    "555555112355555.",
    "5111111112222335",
    ".51111111222335.",
    "..511111122335..",
    "...5111122235...",
    "...5111122235...",
    "..511112222335..",
    "..511222322335..",
    ".5122335533335..",
    ".523355..553345.",
    ".5555......5555.",
]


def mote(d, f):
    pal = tones("fffbe0", "ffe07a", "f6b93b", "d8842a", "8a4a18")
    p = Pix(20, 24)
    y = 5 - f
    p.grid(STAR, pal, 2, y)
    face(p, 10, y + 7, d, FACE, wide=1)
    return p


# --- the sun ---------------------------------------------------------------------------------------------------------------

SUN = [rgba("8a3c14"), rgba("c8661e"), rgba("ee9a2e"), rgba("f9c24a"), rgba("ffe284"), rgba("fff8dc")]


def ball(p, cx, cy, r, ramp, squash=1.0, lift=0.0):
    """A round thing with its light at the top left: ramp from the line to the brightest."""
    n = len(ramp) - 1
    for y in range(p.h):
        for x in range(p.w):
            dx, dy = (x + 0.5 - cx) / r, (y + 0.5 - cy) / (r * squash)
            q = math.hypot(dx, dy)
            if q <= 1:
                light = 1 - math.hypot(dx + 0.34, dy + 0.4) / 1.5 + lift
                k = 1 + int(max(0, min(0.999, light)) * n)
                p.set(x, y, ramp[min(n, k)] if q <= 1 - 0.95 / r else ramp[0])


def sun_frame(stage, d, f):
    """As it walks along with somebody: rays that turn, a size bigger for every bit of warmth it has back."""
    size = 9 + stage * 2
    w = size * 2 + 6
    p = Pix(w, w + 4)
    cx, cy = w / 2, w / 2
    r = size * 0.64
    long_, short = r + 3.3 + stage * 0.75, r + 2.3 + stage * 0.45
    for k in range(12):
        a = k / 12 * math.tau + (0.13 if f else 0)
        reach = long_ if k % 2 == 0 else short
        for i in range(24):
            t = r - 1 + (reach - r + 1) * i / 23
            half = 1.7 * (1 - i / 23) + 0.2
            for s in range(-3, 4):
                off = s / 3 * half
                x, y = cx + math.cos(a) * t - math.sin(a) * off, cy + math.sin(a) * t + math.cos(a) * off
                p.set(int(x), int(y), SUN[3] if off * math.cos(a) - off * math.sin(a) < 0.2 else SUN[2])
    p.outline(SUN[0])
    ball(p, cx, cy, r + 0.4, SUN)
    small = stage < 1
    face(p, int(cx), int(cy) - 1, d, FACE, wide=2 if stage < 3 else 3, glad=stage >= 4 and f == 1 and not small)
    return p


def sleeping_sun(f):
    """Curled up on the last step like a dog, with its rays tucked in, about as bright as the last coal in a fire."""
    p = Pix(26, 20)
    dim = [rgba("3a1a18"), rgba("6e3018"), rgba("9c521c"), rgba("c07a2c"), rgba("dea04c"), rgba("f0c47c")]
    cx, cy = 13, 12 - f * 0.4
    for k in range(9):
        a = math.pi + k / 8 * math.pi
        p.line(int(cx + math.cos(a) * 7), int(cy + 1 + math.sin(a) * 5.6), int(cx + math.cos(a) * 9.4), int(cy + 1 + math.sin(a) * 7.4), dim[2])
        p.set(int(cx + math.cos(a) * 9.4), int(cy + 1 + math.sin(a) * 7.4), dim[3])
    p.outline(dim[0])
    ball(p, cx, cy + 0.6, 8.8, dim, 0.72 + f * 0.04)
    for x in (cx - 5, cx + 1):
        p.set(x, int(cy) + 1, INK)
        p.set(x + 1, int(cy) + 2, INK)
        p.set(x + 2, int(cy) + 2, INK)
        p.set(x + 3, int(cy) + 1, INK)
    # its tail of light, round its nose
    for k in range(9):
        p.set(cx + 7 - k, int(cy) + 5 - (1 if k < 3 else 0), dim[5])
        p.set(cx + 7 - k, int(cy) + 6 - (1 if k < 3 else 0), dim[3])
    return p


def caged_sun(d, f):
    """In a cage of living branches: the bars are in front of it, and it is still trying to look friendly."""
    p = Pix(26, 30)
    cx, cy = 13, 15
    ball(p, cx, cy, 7.4, SUN)
    face(p, cx, cy - 1, d, FACE)
    bark = [rgba("2c1a1c"), rgba("5a3a2a"), rgba("84573a"), rgba("ab7a50")]
    for i, x in enumerate((3, 7, 12, 17, 21)):
        for y in range(4, 27):
            bend = int(round(math.sin(y / 23 * math.pi) * (x - 12) * 0.16 + math.sin(y * 0.9 + i) * 0.4))
            p.set(x + bend, y, bark[3 if y % 7 == 2 else 2])
            p.set(x + bend + 1, y, bark[1])
    for y in (3, 26):
        for x in range(2, 24):
            p.set(x, y, bark[2 if x % 5 else 3])
            p.set(x, y + 1, bark[1])
    leaf = [rgba("2f6a3b"), rgba("6fae4a"), rgba("a6d064")]
    for (x, y) in ((4, 8), (19, 12), (8, 22), (15, 5), (21, 20), (2, 16)):
        p.set(x, y, leaf[1])
        p.set(x + 1, y, leaf[0])
        p.set(x, y - 1, leaf[2])
    # only the cage has a line round it; the light shines past
    edge = Pix(p.w, p.h)
    edge.img.paste(p.img)
    edge.p = edge.img.load()
    edge.outline(bark[0])
    return edge


# --- a piece of the dark -----------------------------------------------------------------------------------------------------

def gulpling(d, f):
    p = Pix(18, 18)
    body = [
        ".....555555.....",
        "...5522233355...",
        "..522333333335..",
        ".52333333333345.",
        ".52333333333345.",
        "5233333333333445",
        "5333333333333445",
        "5333333333334445",
        ".53333333333445.",
        ".55333333344455.",
        "...5555555555...",
    ]
    if f:
        body = body[:4] + body[5:]
    pal = tones("8a84b8", "4c4676", "1c1830", "120e20", "2e2850")
    y = 17 - len(body)
    p.grid(body, pal, 1, y)
    if d != "u":
        dx = {"d": 0, "l": -2, "r": 2}[d]
        for x in (4, 10):
            for (ax, ay, c) in ((0, 0, "ffffff"), (1, 0, "ffffff"), (2, 0, "d8d4f0"), (0, 1, "ffffff"), (1, 1, "1a1428"), (2, 1, "d8d4f0"), (1, 2, "ffffff")):
                p.set(x + ax + dx, y + 3 + ay, rgba(c))
        for x in range(6, 12):
            p.set(x + dx, y + 7, rgba("5a2440"))
        p.set(7 + dx, y + 7, rgba("ffffff"))
        p.set(10 + dx, y + 7, rgba("ffffff"))
        if f:
            for x in range(7, 11):
                p.set(x + dx, y + 8, rgba("a83c5c"))
    return p


# --- the scarecrow --------------------------------------------------------------------------------------------------------------

BURLAP = {
    "d": [
        "........555555........",
        ".......51122235.......",
        "......5112222335......",
        "......6777777788......",
        "...55512121212335555..",
        "..511221212121233345..",
        "...5555555555555555...",
        ".....jabbbbbbbcj......",
        "....jabbbbbbbbbcj.....",
        "....jbXobbbbXobcj.....",
        "....jboXbbbboXbcj.....",
        "....jbbbbccbbbbcj.....",
        "....jcbososososcj.....",
        ".....jcbbbbbbbcj......",
        "..s.EEEjjccccjjEEE.s..",
        ".sstABBERRRRRSEBBDtss.",
        "ssttEBBEABBBCDEBCDttss",
        ".st.EEEEBBBBCDEEEE.ts.",
        "..s....EBGGBCDE....s..",
        ".......EBGGBCDE.......",
        ".......EBBBBCDE.......",
        ".......EsEsEtsE.......",
        ".........s24t.........",
        "..........24..........",
        "..........24..........",
        "..........34..........",
    ],
}
BURLAP["u"] = BURLAP["d"][:7] + [
    ".....jabbbbbbbcj......",
    "....jabbbbbbbbbcj.....",
    "....jbbbbbbbbbbcj.....",
    "....jbbbbbbbbbbcj.....",
    "....jbbbbcbbbbbcj.....",
    "....jcbbbcbbbbccj.....",
    ".....jcbbbbbbbcj......",
    "..s.EEEjjccccjjEEE.s..",
    ".sstABBEABBBBDEBBDtss.",
    "ssttEBBEABBBCDEBCDttss",
    ".st.EEEEBBBBCDEEEE.ts.",
    "..s....EBBBBCDE....s..",
] + BURLAP["d"][19:]
BURLAP["l"] = [r for r in BURLAP["d"]]


def burlap(d, f):
    """On a pole, arms out, coat a little too big. The straw stirs when nobody is looking."""
    pal = tones("fbe8b0", "ecca7a", "d2a44c", "a47630", "6c4a1e")
    pal.update(F.hues("6789", [rgba("e8685a"), rgba("c23a44"), rgba("8a2438"), rgba("4a1420")]))
    pal.update(F.hues("ABCDE", F.cloth(rgba("b03a44"))))
    pal.update({"a": rgba("f6e4bc"), "b": rgba("e0c894"), "c": rgba("bd9c68"), "j": rgba("6a4a2c"), "X": rgba("4a4470"), "o": rgba("2a2036"), "s": rgba("f0d27a"), "t": rgba("c09a40"),
                "R": rgba("5a8ac0"), "S": rgba("3a5e94"), "G": rgba("e0b040")})
    p = Pix(26, 30)
    rows = list(BURLAP["u" if d == "u" else "d"])
    p.grid(rows, dict(pal, **{"2": pal["2"], "3": pal["3"], "4": pal["4"]}), 2, 3)
    # the pole is wood, not straw
    for y in range(25, 29):
        for x in range(10, 16):
            c = p.get(x, y)
            if c[3]:
                p.set(x, y, {pal["2"]: rgba("8f5a36"), pal["3"]: rgba("633a28"), pal["4"]: rgba("4a2c20")}.get(c, c))
    if d in "lr":
        # the head turns, the coat does not
        dx = -1 if d == "l" else 1
        q = Pix(26, 30)
        q.img.paste(p.img)
        q.p = q.img.load()
        for y in range(10, 17):
            row = [p.get(x, y) for x in range(26)]
            face_ = {pal["X"], pal["o"], pal["s"]}
            for x in range(8, 18):
                if row[x] in face_ and y < 16:
                    q.set(x, y, pal["b"])
            for x in range(8, 18):
                if row[x] in face_ and y < 16:
                    q.set(x + dx * 2, y, row[x])
        p = q
    if f:
        for (x, y) in ((2, 18), (23, 18), (3, 21), (22, 21)):
            p.set(x, y, pal["s"])
    return p


# --- the oak -----------------------------------------------------------------------------------------------------------------------

def grandmother(d, f):
    """A kind face in the bark, seen at the foot of the great oak."""
    p = Pix(30, 32)
    bark = [rgba("2c1a18"), rgba("4a2e22"), rgba("6a4430"), rgba("8a5e3e"), rgba("ab7c52")]
    for y in range(4, 31):
        half = 10 + (0 if y < 22 else (y - 22) * 0.55) + math.sin(y * 0.7) * 0.4
        for x in range(30):
            dx = x + 0.5 - 15
            if abs(dx) <= half:
                groove = math.sin(x * 1.5 + math.sin(y * 0.32) * 1.4)
                k = 2.6 - dx / half * 1.1 + groove * 0.9 - (0.7 if groove < -0.6 else 0)
                p.set(x, y, bark[max(1, min(4, int(round(k))))])
    # roots
    for (x0, s) in ((5, -1), (24, 1)):
        for i in range(4):
            p.set(x0 + s * i, 28 + i // 2, bark[3 if s < 0 else 1])
            p.set(x0 + s * i, 29 + i // 2, bark[2 if s < 0 else 1])
    if d != "u":
        dx = {"d": 0, "l": -1, "r": 1}[d]
        for x in (9, 17):
            for yy in range(11, 16):
                for xx in range(x, x + 5):
                    if (xx - x in (0, 4)) and yy in (11, 15):
                        continue
                    p.set(xx + dx, yy, bark[0])
            for (ax, ay, c) in ((1, 1, "ffe9a0"), (2, 1, "ffd45a"), (1, 2, "ffd45a"), (2, 2, "e89a2c"), (3, 2, "b0641c"), (2, 3, "b0641c")):
                p.set(x + ax + dx, 11 + ay + (1 if f and ay == 1 else 0), rgba(c))
            p.hline(x + dx, x + 4 + dx, 10, bark[4])
        for (x, y) in ((14, 16), (15, 16), (14, 17), (15, 17), (16, 18), (13, 18)):
            p.set(x + dx, y, bark[4 if x < 15 else 1])
        for (x, y) in ((10, 20), (11, 21), (12, 21), (13, 22), (14, 22), (15, 22), (16, 22), (17, 21), (18, 21), (19, 20)):
            p.set(x + dx, y, bark[0])
            p.set(x + dx, y + 1, bark[4])
    moss = [rgba("2f4a26"), rgba("4f7a34"), rgba("7fa844"), rgba("b4d064")]
    for x in range(4, 26):
        deep = 2 + int(1.5 + 1.5 * math.sin(x * 1.3))
        for y in range(3, 3 + deep):
            p.set(x, y, moss[3 if y == 3 and x < 15 else 2 if y < 5 else 1])
    p.outline(bark[0])
    return p


# --- spiders ------------------------------------------------------------------------------------------------------------------------

def leg(p, pts, light, dark, line):
    """One leg along its joints: a line round it, light on top."""
    q = []
    for (a, b) in zip(pts, pts[1:]):
        n = max(1, int(max(abs(b[0] - a[0]), abs(b[1] - a[1])) * 2))
        q += [(a[0] + (b[0] - a[0]) * i / n, a[1] + (b[1] - a[1]) * i / n) for i in range(n + 1)]
    cells = {(int(round(x)), int(round(y))) for (x, y) in q}
    for (x, y) in cells:
        for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + dx, y + dy) not in cells:
                p.set(x + dx, y + dy, line)
    for (x, y) in cells:
        p.set(x, y, light if (x, y - 1) not in cells else dark)


def legs(p, cx, cy, reach, pal, f, count=4, tall=1.0, spread=1.0):
    """All of them, front to back; every other one is up at each beat."""
    for i in range(count):
        for s in (-1, 1):
            t = i / max(1, count - 1)
            up = 1 if (i + (s > 0) + f) % 2 else 0
            hip = (cx + s * reach * 0.34, cy - 2 + t * 4)
            knee = (cx + s * reach * (0.72 + 0.12 * (i % 2)) * spread, cy - reach * (0.62 - t * 0.55) * tall - up)
            foot = (cx + s * reach * (1.02 - 0.1 * abs(t - 0.4)) * spread, cy + reach * (0.1 + t * 0.42) - up)
            leg(p, [hip, knee, foot], pal["2"], pal["3"], pal["5"])


HEAD_SPIDER = [
    "...555555...",
    "..51122235..",
    ".5112222335.",
    ".5122222335.",
    "512222222335",
    "512222222335",
    ".5222222335.",
    ".5322223345.",
    "..53333345..",
    "...555555...",
]


def spider(kind, d, f):
    """Weft on her thread, and old Hoar, who paints; from the front, from behind and from the side."""
    pale = kind == "hoar"
    pal = tones("ffffff", "dfeefa", "b4cfe6", "84a4c4", "46587e") if pale else tones("a294c8", "766a9c", "584c7c", "40365e", "221a38")
    p = Pix(30, 28)
    cx = 15
    y0 = 9 + f
    if not pale:
        # the thread she hangs on
        for y in range(0, y0 + 1):
            p.set(cx if y % 5 else cx - 1 + (y // 5) % 2, y, rgba("e4e2ee") if y % 3 else rgba("b9b6c8"))
    legs(p, cx, 20 + f * 0.5, 12.5, pal, f)
    # the back of her
    back = ["....555555....", "..5511222355..", ".511222222335.", ".512223322335.", "51222344322335", "51223322332235", "52222344322335", ".522222222335.", ".532222233345.", "..5533333455..", "....555555...."]
    if d in "lr":
        s = 5 if d == "l" else -5
        p.grid(back, pal, cx - 7 + s, y0 + 1)
        p.grid(HEAD_SPIDER, pal, cx - 6 - s, y0 + 5)
        hx, hy = cx - 6 - s, y0 + 5
    else:
        if d == "d":
            p.grid(back, pal, cx - 7, y0 - 2)
            p.grid(HEAD_SPIDER, pal, cx - 6, y0 + 5)
        else:
            p.grid(HEAD_SPIDER, pal, cx - 6, y0 + 6)
            p.grid(back, pal, cx - 7, y0)
        hx, hy = cx - 6, y0 + 5
    if d != "u":
        turn = {"d": 0, "l": -1, "r": 1}[d]
        hot, dim = (rgba("2a3a66"), rgba("ffffff")) if pale else (rgba("f0625a"), rgba("ffc0a0"))
        for (x, y) in ((3, 4), (4, 4), (7, 4), (8, 4), (3, 5), (4, 5), (7, 5), (8, 5)):
            p.set(hx + x + turn, hy + y, hot)
        p.set(hx + 3 + turn, hy + 4, dim)
        p.set(hx + 7 + turn, hy + 4, dim)
        for (x, y) in ((2, 2), (5, 2), (6, 2), (9, 2)):
            p.set(hx + x + turn, hy + y, hot)
        # two small fangs
        for x in (4, 7):
            p.set(hx + x + turn, hy + 8, rgba("ffffff"))
            p.set(hx + x + turn, hy + 9, rgba("e0dcf0"))
        if pale:
            glass = rgba("5a6a9a")
            for x0 in (2, 6):
                for (ax, ay) in ((0, 0), (1, -1), (2, -1), (3, 0), (0, 1), (3, 1), (1, 2), (2, 2)):
                    p.set(hx + x0 + ax + turn, hy + 4 + ay, glass)
    if pale:
        # a shawl, and a fistful of brushes
        shawl = F.hues("FGHIJ", F.cloth(rgba("c8a8d8")))
        p.grid(["JFGGGGGGGGHJ", ".JGHGHGHGHJ.", "..JJJJJJJJ.."], shawl, hx, hy + 9)
        bx = hx + (12 if d != "l" else -3)
        for i, c in enumerate(("d8464a", "4a78d0", "58a84a")):
            for k in range(6):
                p.set(bx + i, hy + 5 + k + i % 2, rgba("a86c40") if k > 1 else rgba(c))
    return p


def vey(d, f):
    """Lady Vey, who has eight legs, eight eyes and a lace collar, and dresses for dinner."""
    pal = tones("b48ae8", "8656c4", "643a9c", "482874", "22123e")
    p = Pix(42, 36)
    cx = 21
    legs(p, cx, 25, 18.5, pal, f, tall=1.12)
    y0 = 5 - f
    back = [
        ".......55555555.......",
        "....555112222335555...".replace("5555...", "555...."),
        "...51111222222233335..",
        "..5111122222222233345.",
        ".511112222yy2222233345",
        ".51112222yYYy222233345",
        "511122222yYYy222223345",
        "5111222222yy2222223345",
        "51122222y2222y22223345",
        "5112222yYy22yYy2223345",
        ".512222.y2222y.2233345".replace(".y", "2y").replace("y.", "y2"),
        ".5122222222222222333 5".replace(" ", "4"),
        "..52222222222222333 5.".replace(" ", "4"),
        "...5322222222233345...",
        "....555333334445555...".replace("5555...", "555...."),
        ".......55555555.......",
    ]
    back = [(r + "." * 22)[:22] for r in back]
    pal.update({"y": rgba("e8d0ff"), "Y": rgba("fff6d8")})
    head = [
        "....55555555....",
        "..551122222355..",
        ".51112222222335.",
        ".51122222222335.",
        "5112222222222335",
        "5122222222222335",
        "5122222222222335",
        "5222222222222335",
        ".52222222222335.",
        ".53222222223345.",
        "..553333333455..",
        "....55555555....",
    ]
    lace = ["....wVwwVwwVwwVw....", "..wVwwVwwVwwVwwVwV..", ".VwwVwwVwwVwwVwwVwX.", "..XVwXVwXVwXVwXVwX..", "...X..X..X..X..X...."]
    pal.update({"w": rgba("ffffff"), "V": rgba("dcd4f0"), "X": rgba("9a8cc0")})
    if d in "lr":
        s = 6 if d == "l" else -6
        p.grid(back, pal, cx - 11 + s, y0 + 1)
        p.grid(lace, pal, cx - 10 - s, y0 + 21)
        p.grid(head, pal, cx - 8 - s, y0 + 12)
        hx, hy = cx - 8 - s, y0 + 12
    elif d == "d":
        p.grid(back, pal, cx - 11, y0)
        p.grid(lace, pal, cx - 10, y0 + 22)
        p.grid(head, pal, cx - 8, y0 + 13)
        hx, hy = cx - 8, y0 + 13
    else:
        p.grid(lace, pal, cx - 10, y0 + 22)
        p.grid(back, pal, cx - 11, y0 + 8)
        hx, hy = cx - 8, y0 + 13
    if d != "u":
        turn = {"d": 0, "l": -1, "r": 1}[d]
        hot, warm = rgba("ff7a5a"), rgba("ffe0b0")
        for (x, y, big) in ((4, 5, 1), (9, 5, 1), (2, 3, 0), (13, 3, 0), (5, 2, 0), (10, 2, 0), (2, 7, 0), (13, 7, 0)):
            if big:
                for (ax, ay) in ((0, 0), (1, 0), (2, 0), (0, 1), (1, 1), (2, 1), (0, 2), (1, 2), (2, 2)):
                    if (ax, ay) not in ((0, 2), (2, 2)):
                        p.set(hx + x + ax + turn, hy + y + ay, hot if (ax, ay) != (0, 0) else warm)
                p.set(hx + x + 1 + turn, hy + y + 1, rgba("6a1830"))
            else:
                p.set(hx + x + turn, hy + y, hot)
        for x in (6, 9):
            p.set(hx + x + turn, hy + 10, rgba("ffffff"))
            p.set(hx + x + turn, hy + 11, rgba("ffffff"))
            p.set(hx + x + turn, hy + 12, rgba("c8c0e0"))
    return p


# what Nix has behind her: three pairs that never quite hold still
def nix_legs(f):
    q = Pix(34, 20)
    pal = tones("7a6a9c", "4a3e68", "342a4e", "261e3a", "140e22")
    for i in range(3):
        for s in (-1, 1):
            up = 1 if (i + (s > 0) + f) % 2 else 0
            leg(q, [(17 + s * 3, 9 + i), (17 + s * (10 + i), 3 + i * 4 - up), (17 + s * (13 + (i % 2)), 11 + i * 3 - up)], pal["2"], pal["3"], pal["5"])
    return q


def grid_of(p):
    """A picture back into rows of characters with a palette, so that the figure can wear it."""
    names, rows = {}, []
    letters = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"
    for y in range(p.h):
        row = ""
        for x in range(p.w):
            c = p.p[x, y]
            row += "." if not c[3] else names.setdefault(c, letters[len(names)])
        rows.append(row)
    return rows, {v: k for k, v in names.items()}


BEADS = {
    "d": [(2, 1, ["...R...G....", ".Y...T...R..", "............", "R..........T"])], "u": [(2, 2, ["..G..R..Y...", "............", ".T..Y..G..R."])], "l": [(1, 2, ["..Y..R..G...", "............", ".R..T..Y..R."])]}
F.FACE["beads"] = ({"R": rgba("f0625a"), "G": rgba("6ac05a"), "Y": rgba("ffd45a"), "T": rgba("4ac0c0")}, BEADS)


def special(nid, d, f):
    """One picture of those who only have two: a breath in and a breath out."""
    return {"pip": pip, "lumen": lumen, "mote": mote, "burlap": burlap, "grandmother": grandmother, "vey": vey, "gulpling": gulpling, "caged_sun": caged_sun,
            "weft": lambda d_, f_: spider("weft", d_, f_), "hoar": lambda d_, f_: spider("hoar", d_, f_), "sun": lambda d_, f_: sun_frame(1, d_, f_)}[nid](d, f)


ALL = ("pip", "lumen", "mote", "burlap", "grandmother", "vey", "gulpling", "caged_sun", "weft", "hoar", "sun")


def frames(nid):
    return {d + str(f): special(nid, d, f) for d in "dulr" for f in (0, 1)}
