"""Props for the Night Road: hour gates, star posts, the long table, the mill, the frost and the dawn.

Same rules as props.py: top-down 3/4 view, lit from the top left, outlined in ink, anchored at the
feet. Things down here are darker and lit from inside: a lot of them glow.
"""
import math

from clay import Clay, both, plates, rough
from px import Pix, rgba, mix, darker, lighter, hash2
import palette as P
from houses import tone
from props import finish, shaded_blob, sprinkle, foliage, bole, shade_under

INK = P.INK


def ramp(*hexes):
    return [rgba(h) for h in hexes]


# one tint per hour, for its gate and a few of its things
HOUR_STONE = {
    1: ramp("1c1830", "2c2648", "403862", "5a5080", "7c72a2"),      # the Gloaming: dusk violet
    2: ramp("2e1c16", "4a2e22", "6a4430", "8c5e40", "b07c54"),      # the Long Table: old oak
    3: ramp("4a4234", "6e6450", "968a70", "bcb092", "e2d8bc"),      # Storybook: paper
    4: ramp("261c3a", "3a2c56", "54427a", "72609c", "9a88c0"),      # Sea of Sleep: lilac
    5: ramp("16241c", "22362a", "32503a", "48684c", "68866a"),      # Owlwatch: moss
    6: ramp("2c0e1a", "48162a", "6a2240", "8e3458", "b25074"),      # the Market: velvet
    7: ramp("0a1418", "122228", "1c343a", "284a50", "3a6468"),      # the Gulf: deep teal
    8: ramp("2a1e10", "4a3418", "6e4e22", "947030", "bc9444"),      # the Mill: brass
    9: ramp("1e1e24", "303038", "46464e", "606068", "828288"),      # the Fields: worry grey
    10: ramp("2a3c54", "3e587a", "5c7ea0", "86a8c8", "bcd8ee"),     # Rimeglass: ice
    11: ramp("3a3a40", "56565e", "76767e", "9a9aa2", "c4c4ca"),     # the Cliffs: pale stone
    12: ramp("5a3a14", "8a5c1c", "b8842a", "deae44", "f6d67a"),     # Daybreak: gold
}
STAR = P.LANTERN
NIGHT_LEAF = ramp("0e1430", "172246", "22325e", "2e4478", "3e5a90")
DREAM = ramp("3a2a5c", "5a4482", "8466ae", "b296d6", "e0ccf6")
GULF = ramp("06080c", "0e1418", "182228", "26343a", "3a4c52")

# 3x5 roman numerals for the gate plaques
GLYPHS = {
    "I": ["#", "#", "#", "#", "#"],
    "V": ["#.#", "#.#", "#.#", "#.#", ".#."],
    "X": ["#.#", "#.#", ".#.", "#.#", "#.#"],
}
ROMAN = {1: "I", 2: "II", 3: "III", 4: "IV", 5: "V", 6: "VI", 7: "VII", 8: "VIII", 9: "IX", 10: "X", 11: "XI", 12: "XII"}


def numeral(p, text, cx, y, colour):
    width = sum(len(GLYPHS[c][0]) for c in text) + len(text) - 1
    x = cx - width // 2
    for c in text:
        rows = GLYPHS[c]
        for dy, row in enumerate(rows):
            for dx, ch in enumerate(row):
                if ch == "#":
                    p.set(x + dx, y + dy, colour)
        x += len(rows[0]) + 1


def star_shape(p, cx, cy, r, colour, inner=None):
    """A small five-pointed star, filled."""
    pts = []
    for i in range(10):
        a = -math.pi / 2 + i * math.pi / 5
        rr = r if i % 2 == 0 else r * 0.45
        pts.append((cx + math.cos(a) * rr, cy + math.sin(a) * rr))
    for y in range(int(cy - r - 1), int(cy + r + 2)):
        for x in range(int(cx - r - 1), int(cx + r + 2)):
            if _inside(pts, x + 0.5, y + 0.5):
                p.set(x, y, colour)
    if inner:
        p.set(int(cx), int(cy), inner)


def _inside(pts, x, y):
    hit = False
    j = len(pts) - 1
    for i in range(len(pts)):
        xi, yi = pts[i]
        xj, yj = pts[j]
        if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / (yj - yi + 1e-9) + xi:
            hit = not hit
        j = i
    return hit


def stone_block(p, x0, y0, x1, y1, st, seed=0):
    """Rough cut stone, lit from the left."""
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            k = 2
            if x == x0:
                k = 3
            elif x == x1:
                k = 1
            if (y - y0) % 6 == 5 or ((x - x0) + (y - y0) // 6 * 3) % 8 == 7:
                k = max(0, k - 1)
            if hash2(x, y, seed) > 0.92:
                k = min(4, k + 1)
            p.set(x, y, st[k])


# --- the hour gates -------------------------------------------------------------------

def hour_gate(hour, opened):
    st = HOUR_STONE[hour]
    p = Pix(56, 66)
    base = 63
    # pillars
    for x0 in (2, 45):
        stone_block(p, x0, 16, x0 + 8, base, st, seed=hour + x0)
        p.rect(x0 - 1, 11, 11, 5, st[3])
        p.hline(x0 - 1, x0 + 9, 11, st[4])
        p.hline(x0 - 1, x0 + 9, 15, st[1])
    # lamps on the pillar caps: cold while shut, burning once the gate is open
    for cx in (6, 49):
        glow = STAR[3] if opened else st[2]
        p.rect(cx - 1, 7, 3, 4, P.STONE[1])
        p.set(cx, 8, glow)
        p.set(cx, 9, STAR[4] if opened else st[3])
    # lintel and the plaque with the hour's number
    p.rect(9, 12, 38, 5, st[1])
    p.hline(9, 46, 12, st[3])
    p.ellipse(28, 9, 9, 7, st[2])
    p.ellipse(28, 9, 7, 5, STAR[1] if opened else darker(st[1], 0.3))
    numeral(p, ROMAN[hour], 28, 7, STAR[4] if opened else st[4])
    if not opened:
        # iron bars, banded, with spikes along the top
        for x in range(13, 44, 4):
            p.vline(x, 18, base - 1, P.STONE[1])
            p.vline(x + 1, 18, base - 1, P.STONE[0])
            p.set(x, 17, P.STONE[3])
        for y in (26, 46):
            p.hline(11, 45, y, P.STONE[2])
            p.hline(11, 45, y + 1, P.STONE[0])
        p.rect(25, 34, 7, 8, st[2])
        p.rect(27, 36, 3, 4, INK)
    else:
        # the two halves swung back against the pillars, and light through the middle
        for x0 in (11, 41):
            for x in range(x0, x0 + 4):
                p.vline(x, 18, base - 1, P.STONE[1] if (x - x0) % 2 else P.STONE[0])
        for y in range(18, base):
            t = (y - 18) / (base - 18)
            c = mix(rgba("ffe07a", 70), rgba("fff6d2", 140), t)
            p.hline(16, 39, y, c)
    return finish(p), 28, base


# --- the Gloaming Stair -------------------------------------------------------------

def star_post(lit, frame=0):
    """An iron post with a star in a hoop. Lit, the star is too bright to look at for long."""
    c = Clay(20, 38)
    iron = ramp("1a1828", "2e2c42", "4a4864", "6e6c8c", "9a98b8", "c8c8de")
    stone = P.STONE
    c.slab([(4, 33), (15, 33), (15, 37), (4, 37)], stone, mid=1.7, across=0.8, bevel=0.6)
    c.slab([(6, 31), (13, 31), (13, 34), (6, 34)], stone, z=1, mid=2.6, across=0.8, bevel=0.6)
    c.limb([(9.5, 32, 1.4), (9.5, 14, 1.1)], iron, z=2, mid=2.4)
    for y in (29, 21, 15):
        c.ball(9.5, y, 2.4, 1.3, iron, z=3, mid=3.0)
    # little scrolls that carry the hoop
    for side in (-1, 1):
        c.limb([(9.5 + side, 17, 0.6), (9.5 + side * 4, 15.5, 0.6), (9.5 + side * 5, 13, 0.6)], iron, z=2, mid=2.6)
    hoop = [(9.5 + 7.6 * math.cos(k * math.tau / 20), 8.6 + 7.4 * math.sin(k * math.tau / 20), 0.8) for k in range(21)]
    c.limb(hoop, iron, z=4, mid=3.0, gain=1.6)
    p = c.done()
    if lit:
        r = 5.4 + (0.7 if frame == 1 else 0)
        star_shape(p, 9.5, 8.2, r + 0.9, STAR[3])
        star_shape(p, 9.5, 8.2, r, STAR[4], STAR[5])
        for i, (dx, dy) in enumerate(((0, -1), (1, 0), (0, 1), (-1, 0))):
            if (i + frame) % 3 != 2:
                p.set(9 + dx * 9, 8 + dy * (8 if dy < 0 else 9), STAR[4])
    else:
        star_shape(p, 9.5, 8.2, 5.2, stone[2], stone[3])
        p.set(8, 6, stone[4])
    return p, 9, 36


def night_tree():
    p = Pix(36, 50)
    bole(p, 16, 28, 48, 4, ramp("1a1424", "2a2034", "3a2e46", "4c3c5a"))
    shade_under(p, 28, 36)
    foliage(p, [(18, 18, 13.5, 12), (11, 23, 7, 6), (25, 22, 7, 6), (16, 14, 9, 7.5), (19, 25, 6, 4.6)], NIGHT_LEAF + [rgba("7a92d8")], 31)
    for (x, y, big) in ((10, 14, 1), (18, 8, 0), (25, 13, 1), (14, 22, 0), (22, 21, 1), (8, 23, 0), (28, 24, 0), (18, 28, 1), (13, 9, 0)):
        p.set(x, y, STAR[5])
        if big:
            for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                p.set(x + dx, y + dy, STAR[3])
    return finish(p), 18, 49


# --- the Long Table -------------------------------------------------------------------

def long_table(frame):
    p = Pix(58, 26)
    # cloth over the table, falling over the front edge
    p.rect(2, 6, 54, 12, rgba("efe6d2"))
    p.hline(2, 55, 6, P.WHITE)
    p.rect(2, 16, 54, 4, rgba("d8ccb4"))
    for x in range(3, 55, 6):
        p.vline(x, 17, 19, P.RED[3])
    for x in (5, 52):
        p.rect(x, 20, 3, 5, P.WOOD[1])
    # plates, cutlery and candles down the middle
    for i, x in enumerate(range(8, 52, 11)):
        p.ellipse(x, 11, 3, 2, P.WHITE)
        p.ellipse(x, 11, 1.5, 1, rgba("d8ccb4"))
        p.vline(x + 4, 9, 13, P.SILK[2])
        cx = x + 6
        p.rect(cx, 6, 2, 5, P.BONE[4])
        flame = STAR[5] if (i + frame) % 2 else STAR[4]
        p.set(cx, 5, flame)
        p.set(cx + 1 if (i + frame) % 2 else cx, 4, STAR[3])
    return finish(p), 29, 24


def table_chair():
    p = Pix(12, 18)
    p.rect(2, 1, 8, 9, P.WOOD[2])
    p.rect(3, 2, 6, 7, P.WOOD[3])
    p.hline(3, 8, 5, P.WOOD[1])
    p.rect(1, 10, 10, 3, P.WOOD[3])
    p.hline(1, 10, 12, P.WOOD[1])
    for x in (2, 9):
        p.vline(x, 13, 17, P.WOOD[1])
    return finish(p), 6, 17


def soup_pot(frame):
    p = Pix(24, 26)
    for i, x in enumerate((6, 10, 14, 18)):
        h = 3 + (i + frame) % 3
        for y in range(25 - h, 25):
            p.set(x, y, [P.EMBER[4], P.EMBER[5], STAR[4]][(y + i) % 3])
    p.ellipse(12, 16, 10, 7, P.STONE[0])
    p.ellipse(11, 15, 9, 6, P.STONE[1])
    p.ellipse(12, 11, 9, 3, P.STONE[2])
    p.ellipse(12, 11, 7, 2, rgba("c8873a"))
    p.set(10, 11, rgba("e8b060"))
    for (dx, dy) in ((0, 0), (4, -2), (-3, -3)):
        y = 7 - frame * 2 + dy
        p.set(12 + dx, y, P.SILK[3])
        p.set(13 + dx, y - 1, P.SILK[4])
    return finish(p), 12, 24


# --- Storybook Vale --------------------------------------------------------------------

def giant_book():
    p = Pix(46, 28)
    p.rect(1, 6, 44, 20, P.RED[1])
    for x0, x1 in ((3, 22), (24, 43)):
        p.rect(x0, 4, x1 - x0, 20, rgba("f2e8cc"))
        for y in range(8, 22, 3):
            p.hline(x0 + 2, x1 - 3 - int(hash2(x0, y, 3) * 6), y, rgba("a89a7a"))
    p.vline(23, 4, 24, rgba("c8b890"))
    p.hline(3, 43, 4, P.WHITE)
    p.rect(30, 9, 6, 5, rgba("d8c8a0"))
    return finish(p), 23, 26


def ink_tree():
    """Drawn once, in a hurry, and still wet."""
    p = Pix(34, 50)
    bole(p, 15, 28, 48, 4, ramp("0e0a14", "1a1420", "2a2032", "3a2e44"))
    ink = ramp("0a0810", "141020", "201a32", "2e2646", "40365c", "5a4e7c")
    foliage(p, [(17, 18, 12.5, 12), (10, 23, 6.6, 6), (24, 22, 6.6, 6), (15, 14, 8.6, 7.5)], ink, 41, rough=0.5)
    for i in range(8):
        x = 5 + i * 3 + int(hash2(i, 9, 2) * 2)
        n = 3 + int(hash2(i, 8, 3) * 8)
        for k in range(n):
            if p.get(x, 24 + k - 3)[3] or k:
                p.set(x, 26 + k, ink[2 if k < n - 1 else 4])
        p.set(x, 26 + n, ink[3])
    sprinkle(p, 17, 17, 11, 10, rgba("f2e8cc"), 9, 44)
    # a splash where the drops land
    for (x, y) in ((6, 47), (7, 47), (25, 48), (26, 48), (28, 46)):
        p.set(x, y, ink[1])
    return finish(p), 17, 49


def lost_page():
    """A page that got away from its book, one corner curled up as if it wanted to go on."""
    p = Pix(15, 14)
    paper = ramp("9c8a64", "c8b890", "e6dabb", "f6eed8", "fffaf0")
    for y in range(2, 12):
        off = 1 if y > 7 else 0
        for x in range(2 + off, 12 + off):
            p.set(x, y, paper[3] if (x + y) % 7 else paper[2])
    p.hline(2, 11, 2, paper[4])
    for y, x1 in ((4, 9), (6, 10), (8, 9), (10, 7)):
        for x in range(4, x1):
            if hash2(x, y, 4) > 0.2:
                p.set(x + (1 if y > 7 else 0), y, rgba("7c6c4e"))
    # the curl
    for i in range(4):
        for x in range(12 - i, 13):
            p.set(x, 2 + 3 - i, paper[1] if x > 12 - i else paper[4])
    p.set(12, 2, (0, 0, 0, 0))
    p.set(11, 2, (0, 0, 0, 0))
    p.set(12, 3, (0, 0, 0, 0))
    p.set(4, 4, P.RED[3])
    p.set(5, 4, P.RED[2])
    return finish(p), 7, 12


def lighthouse_small(frame):
    """Small enough for a book, bright enough to read by."""
    c = Clay(26, 54)
    white = ramp("6e6a86", "9c9ab2", "c6c6d6", "e6e8f0", "ffffff")
    red = P.RED[:5]
    rock = P.STONE
    for x, y, rx, ry in ((6, 50, 5, 3.4), (20, 50.5, 5, 3), (13, 51, 7, 3)):
        c.ball(x, y, rx, ry, rock, z=4, mid=2.3, look=rough(0.5, 2.5, 4))
    # the tower, a striped cone
    for i in range(6):
        y0, y1 = 17 + i * 5.6, 17 + (i + 1) * 5.6
        w0, w1 = 4.4 + i * 0.75, 4.4 + (i + 1) * 0.75
        c.cloth([(y0, 13 - w0, 13 + w0), (y1, 13 - w1, 13 + w1)], white if i % 2 == 0 else red, z=0, mid=3.0 if i % 2 == 0 else 2.7, gain=2.6, part=1)
    c.cloth([(15, 6.4, 19.6), (17.4, 7, 19)], rock, z=2, mid=2.7)
    c.cloth([(7.6, 9, 17), (15, 9, 17)], ramp("2a2440", "3a3456"), z=1, mid=0.6, gain=0.4)
    c.cloth([(3, 11.6, 14.4), (5.4, 9, 17), (7.8, 7.4, 18.6)], red, z=3, mid=2.8)
    c.ball(13, 2.4, 1.2, 1.2, P.GOLD, z=4)
    p = c.done()
    for y in range(9, 15):
        for x in range(10, 16):
            p.set(x, y, STAR[5] if frame else STAR[4])
    for x in (10, 15):
        p.vline(x, 9, 14, INK)
    p.vline(12 + frame, 9, 14, P.WHITE if frame else STAR[5])
    # rail, door and two windows
    for x in range(7, 20, 2):
        p.set(x, 14, rock[1])
    p.rect(11, 44, 4, 6, P.WOOD[1])
    p.rect(12, 44, 2, 6, P.WOOD[3])
    p.hline(11, 14, 43, INK)
    p.set(13, 47, P.GOLD[3])
    for y in (24, 35):
        p.rect(12, y, 2, 3, STAR[4])
        p.hline(12, 13, y - 1, INK)
        p.hline(12, 13, y + 3, INK)
    return p, 13, 52


# --- the Sea of Sleep ------------------------------------------------------------------

def dream_bubble(frame):
    p = Pix(16, 22)
    cy = 9 - [0, 1, 2, 1][frame]
    p.ellipse(8, cy, 6.5, 6.5, rgba("b296d6", 110))
    p.ellipse(8, cy, 5, 5, rgba("e0ccf6", 70))
    # something somebody is dreaming, very small
    kind = frame % 2
    if kind:
        star_shape(p, 8, cy, 2.6, STAR[4])
    else:
        p.ellipse(8, cy, 2.2, 2.2, rgba("fff6d2"))
        p.ellipse(9, cy - 1, 1.6, 1.6, rgba("b296d6", 110))
    p.set(5, cy - 3, P.WHITE)
    p.set(6, cy - 4, P.WHITE)
    for y in range(cy + 7, 21):
        if (y + frame) % 3 == 0:
            p.set(8, y, rgba("e0ccf6", 120))
    return p, 8, 21


def dream_coral():
    """Grows an inch for every good dream."""
    c = Clay(24, 26)
    pink = ramp("4a2a5c", "743e86", "a65cae", "d488ce", "f4bce4", "ffe6f8")
    c.ball(12, 23, 7, 2.6, ramp("2e2450", "453670", "62508e", "8674ae"), z=6, mid=2.2)
    arms = (((12, 23, 2.0), (11, 15, 1.7), (12, 8, 1.4), (11, 3.5, 1.2), 3.0),
            ((11, 20, 1.6), (6, 15, 1.4), (4, 9, 1.2), (4, 6, 1.0), 2.6),
            ((13, 19, 1.6), (18, 15, 1.4), (19, 9, 1.2), (20.5, 6, 1.0), 2.5),
            ((12, 13, 1.2), (15, 10, 1.1), (15.5, 5, 0.9), (16, 3.6, 0.9), 2.8),
            ((6, 15, 1.1), (8, 11, 1.0), (7.6, 7.5, 0.9), (8, 6, 0.9), 2.7),
            ((18, 15, 1.0), (21, 13, 1.0), (22, 11, 0.8), (22, 10, 0.8), 2.3))
    for *pts, mid in arms:
        c.limb(pts, DREAM + [P.WHITE] if pts[0][0] != 12 else pink, z=pts[0][0] * 0.1, mid=mid)
    p = c.done()
    for (x, y) in ((11, 2), (4, 5), (20, 5), (16, 2), (8, 5), (22, 9)):
        p.set(x, y, P.WHITE)
    return p, 12, 24


def lull_whale(frame):
    p = Pix(98, 42)
    body = ramp("10183a", "1a2654", "263870", "344c8a", "4a66a6")
    lift = 1 if frame else 0
    shaded_blob(p, 48, 24 - lift, 44, 14 + lift, body, seed=51, rough=0.05)
    p.ellipse(52, 31 - lift, 34, 6, rgba("8aa4cc"))
    for x in range(26, 80, 4):
        p.vline(x, 28 - lift, 34 - lift, rgba("6e88b4"))
    # the sleepy eye and the tail fluke at the back
    p.hline(20, 25, 20 - lift, INK)
    p.set(19, 19 - lift, INK)
    for (x, y) in ((88, 14), (92, 10), (94, 8), (90, 18)):
        p.ellipse(x, y - lift, 4, 3, body[3])
    p.ellipse(12, 26, 4, 2, rgba("8aa4cc"))
    # z
    zx, zy = 16, 6 - lift * 2
    p.hline(zx, zx + 3, zy, rgba("e0ccf6"))
    p.line(zx + 3, zy, zx, zy + 3, rgba("e0ccf6"))
    p.hline(zx, zx + 3, zy + 3, rgba("e0ccf6"))
    return finish(p), 48, 40


# --- Owlwatch Wood --------------------------------------------------------------------

def owl_tree(frame):
    p = Pix(40, 54)
    bole(p, 17, 30, 52, 6, ramp("1c1612", "2c2218", "3e3020", "52402a"))
    shade_under(p, 30, 38)
    leaf = ramp("0c1a14", "142a1e", "1e3a28", "2c4e34", "3e6444", "54805a")
    foliage(p, [(20, 19, 16, 14), (11, 26, 8, 6.5), (29, 25, 8, 6.5), (18, 14, 11, 8.5), (21, 28, 7, 5)], leaf, 61)
    # a hollow, and somebody in it, watching
    p.ellipse(20.5, 19.5, 8, 5.6, ramp("060c0a")[0])
    for ex in (16, 24):
        if frame == 0:
            p.ellipse(ex + 0.5, 19.5, 2.8, 2.8, STAR[3])
            p.ellipse(ex + 0.3, 19.2, 1.8, 1.8, STAR[5])
            p.set(ex, 19, INK)
            p.set(ex, 20, INK)
        else:
            p.hline(ex - 2, ex + 2, 20, STAR[2])
            p.set(ex - 2, 19, STAR[1])
            p.set(ex + 2, 19, STAR[1])
    p.set(20, 21, P.LANTERN[2])
    p.set(20, 22, P.LANTERN[1])
    return finish(p), 20, 53


# --- the Midnight Market --------------------------------------------------------------

def night_stall(frame):
    p = Pix(32, 32)
    st = HOUR_STONE[6]
    p.rect(3, 16, 26, 12, P.WOOD[2])
    p.hline(3, 28, 16, P.WOOD[3])
    p.rect(4, 13, 24, 3, P.WOOD[1])
    for x in range(2, 30):
        stripe = (x // 4) % 2
        for y in range(4, 12):
            p.set(x, y, st[3] if stripe else STAR[3])
        p.set(x, 12 + (x % 4 == 0), st[2] if stripe else STAR[2])
    for x in (4, 27):
        p.vline(x, 12, 30, P.WOOD[1])
    for i, x in enumerate((8, 13, 19, 24)):
        p.rect(x, 14 - (i % 2), 3, 2, [P.RED[3], STAR[3], P.TEAL[3], P.VIOLET[4]][i])
    lx = 16
    p.vline(lx, 12, 15, P.STONE[1])
    p.rect(lx - 1, 15, 3, 3, STAR[5] if frame else STAR[4])
    return finish(p), 16, 30


def auction_stage():
    """Curtains, footlights and a hammer. Everything has a price, and it is always a strange one."""
    p = Pix(66, 46)
    wood = P.WOOD
    velvet = ramp("2c0e1a", "48162a", "6a2240", "8e3458", "b25074")
    gold = P.GOLD
    # the back cloth, dark, with a few painted stars
    p.rect(4, 6, 58, 22, rgba("1a1230"))
    for i in range(26):
        x, y = 16 + int(hash2(i, 1, 3) * 34), 9 + int(hash2(i, 2, 5) * 16)
        p.set(x, y, rgba("6c5ea0") if i % 3 else STAR[4])
    # curtains hang in folds and are tied back with cord
    for side in (0, 1):
        for y in range(6, 30):
            t = (y - 6) / 24
            wide = 15 - 6.5 * math.sin(min(1, t * 1.25) * math.pi) ** 1.5 * (1 if t < 0.8 else 0.8)
            for k in range(int(wide)):
                x = 3 + k if side == 0 else 62 - k
                fold = math.sin(k * 1.55 / max(0.55, wide / 13) + side + t * 1.4)
                p.set(x, y, tone(velvet, 2.4 + fold * 1.2 - (k / 14) * 0.5 - (0.5 if side else 0)))
        x0 = 3 if side == 0 else 53
        p.hline(x0, x0 + 9, 21, gold[3])
        p.hline(x0, x0 + 9, 22, gold[1])
    # the pelmet in swags
    for x in range(2, 64):
        drop = 4 + abs(math.sin((x - 2) / 62 * math.pi * 5)) * 3.5
        for y in range(3, 3 + int(drop) + 2):
            p.set(x, y, tone(velvet, 3.1 - (y - 3) * 0.28 + (0.4 if (x // 2) % 2 else 0)))
        p.set(x, 5 + int(drop), gold[3])
    p.rect(1, 1, 64, 3, gold[2])
    p.hline(1, 64, 1, gold[4])
    p.hline(1, 64, 3, gold[0])
    # the boards: a deep edge you could sit on
    p.rect(1, 29, 64, 5, wood[3])
    p.hline(1, 64, 29, wood[4])
    for x in range(6, 64, 9):
        p.vline(x, 30, 33, wood[2])
    p.rect(2, 34, 62, 10, wood[1])
    for x in range(2, 64, 8):
        p.rect(x + 1, 35, 6, 8, wood[2])
        p.hline(x + 1, x + 6, 35, wood[3])
        p.vline(x + 1, 35, 42, wood[3])
    p.hline(2, 63, 34, wood[0])
    # footlights
    for x in range(8, 62, 12):
        p.rect(x, 31, 3, 2, gold[2])
        p.set(x + 1, 30, STAR[5])
        p.set(x + 1, 29, STAR[4])
    # the lot of the night: a clock under a cloth of light
    p.rect(28, 20, 10, 10, wood[2])
    p.hline(27, 38, 20, wood[4])
    p.rect(30, 23, 6, 4, wood[1])
    p.ellipse(33, 14, 5.4, 5.4, gold[2])
    p.ellipse(33, 14, 4.2, 4.2, P.WHITE)
    p.vline(33, 11, 14, INK)
    p.hline(33, 35, 14, INK)
    for (x, y) in ((33, 10), (37, 14), (33, 18), (29, 14)):
        p.set(x, y, gold[1])
    p.set(30, 11, STAR[5])
    return finish(p), 33, 44


# --- the Gulf -----------------------------------------------------------------------

def gulf_tooth():
    """Something down there never closed its mouth."""
    c = Clay(20, 34)
    bone = ramp("3c3440", "5e5458", "8e8274", "bcae92", "e4d8b8", "fbf4dc")
    c.ball(10, 30, 8, 3.2, ramp("10101c", "1e1c30", "322e4a", "4c4668"), z=6, mid=1.9, look=rough(0.6, 2.4, 3))
    c.limb([(9.5, 30, 5.2), (9, 21, 4.4), (10, 12, 2.9), (12.5, 3.4, 0.9)], bone, mid=2.9, gain=2.6, look=plates(0.35, 5, 1), shine=0.5)
    p = c.done()
    # old cracks
    for (x, y) in ((8, 22), (8, 23), (9, 24), (9, 25), (11, 15), (11, 16), (10, 17)):
        if p.get(x, y)[3]:
            p.set(x, y, bone[1])
    return p, 10, 32


def gulf_fang():
    """The big ones, that come up out of the dark beside the path: no telling where they start."""
    c = Clay(30, 74)
    bone = ramp("2c2638", "4a4250", "766a68", "a89a82", "d6c8a6", "f6ecd0")
    c.limb([(11, 80, 11), (10, 56, 9), (12, 34, 6.4), (18, 16, 3.4), (25, 4, 0.9)], bone, mid=2.7, gain=2.7, look=both(plates(0.35, 9, 2), rough(0.35, 3, 6)), shine=0.4)
    p = c.done()
    for (x, y) in ((12, 38), (12, 39), (13, 40), (13, 41), (13, 42), (14, 43), (8, 52), (8, 53), (9, 54), (17, 22), (17, 23), (16, 24)):
        if p.get(x, y)[3]:
            p.set(x, y, bone[1])
    # the lower end goes back into the dark
    dither = (0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
    for y in range(p.h):
        t = (y - 34) / 36
        for x in range(p.w):
            px = p.p[x, y]
            if px[3] and t > 0:
                if t * 17 > dither[(y % 4) * 4 + x % 4] + 1.5:
                    p.p[x, y] = (0, 0, 0, 0)
                else:
                    p.p[x, y] = mix(px, rgba("0c0a1c"), min(0.75, t * 0.9))
    return p, 13, 60


def rib_arch():
    c = Clay(58, 50)
    bone = ramp("4a3640", "6e545a", "a08680", "ccb89c", "ecdfc0", "fdf6e0")
    flesh = ramp("3a1420", "5a2030", "7e3040", "a04a52")
    for side in (-1, 1):
        pts = []
        for k in range(9):
            a = 0.10 + k / 8 * 1.22
            pts.append((29 + side * 21 * math.cos(a), 46 - 40 * math.sin(a), 3.3 - k * 0.27))
        c.limb(pts, bone, z=0 if side < 0 else -1, mid=3.0 if side < 0 else 2.4, gain=2.6, look=plates(0.4, 7, 3), shine=0.4)
        c.ball(29 + side * 21, 45, 6.4, 3.4, flesh, z=6, mid=2.0, look=rough(0.5, 2.6, 8))
    p = c.done()
    return p, 29, 46


def swallowed_ship():
    """It went down whole, which is more than most can say."""
    p = Pix(76, 60)
    wood = P.WOOD
    # the mast, the yard and what's left of the sail
    for y in range(3, 36):
        p.set(38, y, wood[3])
        p.set(39, y, wood[2])
        p.set(40, y, wood[1])
    p.line(22, 12, 56, 7, wood[3])
    p.line(22, 13, 56, 8, wood[1])
    cloth = ramp("5a5248", "7e7464", "a2967e", "c4b898", "dccfae")
    for x in range(24, 55):
        top = 13 - int((x - 22) * 5 / 34.0)
        low = 26 + int(math.sin(x * 0.7) * 2.4) - (5 if 42 < x < 47 else 0) - int(hash2(x, 4, 4) * 2)
        for y in range(top + 1, low):
            if not (28 < x < 32 and 17 < y < 21) and not (48 < x < 51 and 12 < y < 18):
                p.set(x, y, tone(cloth, 3.2 - math.sin((x - 24) / 30.0 * math.pi * 3) * 0.6 - (y - top) * 0.05))
    p.line(39, 3, 8, 34, wood[1])
    p.line(39, 3, 69, 32, wood[1])
    # the hull, heeled over, planks sprung
    for x in range(3, 73):
        t = (x - 3) / 69.0
        deck = 36 - math.sin(t * math.pi) * -3 - (6 * max(0, t - 0.72) / 0.28 if t > 0.72 else 0) - (4 * max(0, 0.16 - t) / 0.16)
        keel = 56 - (abs(t - 0.5) * 2) ** 3 * 13
        for y in range(int(deck), int(keel) + 1):
            row = int((y - deck) // 4)
            k = 2.8 - (y - deck) / 24.0 * 1.2 - (1.1 if int(y - deck) % 4 == 3 else 0) - (0.8 if (x + row * 9) % 21 == 0 else 0)
            p.set(x, y, tone(wood, k))
        p.set(x, int(deck), wood[4])
        p.set(x, int(deck) + 1, wood[3])
    for (x, y) in ((18, 45), (30, 47), (56, 45)):
        p.ellipse(x + 0.5, y + 0.5, 2.6, 2.6, P.GOLD[1])
        p.ellipse(x + 0.5, y + 0.5, 1.7, 1.7, INK)
    # a hole you could climb through
    for y in range(43, 56):
        for x in range(39, 50):
            if ((x - 44.5) / 5.2) ** 2 + ((y - 49.5) / 5.4) ** 2 < 1 + 0.35 * math.sin(math.atan2(y - 49.5, x - 44.5) * 5):
                p.set(x, y, INK)
    for (x, y) in ((8, 41), (9, 41), (60, 50), (61, 50), (62, 49), (22, 53), (23, 53), (50, 54)):
        p.set(x, y, P.TEAL[2])
        p.set(x, y + 1, P.TEAL[1])
    return finish(p), 37, 58


def lantern_lost():
    p = Pix(14, 14)
    p.rect(2, 5, 10, 6, P.GOLD[1])
    p.rect(3, 6, 8, 4, rgba("5a4a2e"))
    p.set(5, 7, STAR[2])
    p.vline(1, 5, 10, P.GOLD[2])
    p.vline(12, 5, 10, P.GOLD[2])
    p.hline(1, 12, 11, P.GOLD[0])
    p.set(4, 4, P.GOLD[2])
    p.set(10, 12, P.GOLD[1])
    p.set(8, 5, P.GOLD[0])
    return finish(p), 7, 12


# --- the Night Mill ---------------------------------------------------------------------

def mill_wheel(frame):
    p = Pix(42, 42)
    cx, cy = 21, 20
    for a in range(0, 360, 4):
        r = math.radians(a)
        for rr in (17, 18):
            p.set(int(cx + math.cos(r) * rr), int(cy + math.sin(r) * rr), P.WOOD[2] if rr == 17 else P.WOOD[1])
    for k in range(8):
        a = math.radians(k * 45 + frame * 11.25)
        p.line(cx, cy, int(cx + math.cos(a) * 16), int(cy + math.sin(a) * 16), P.WOOD[3])
        px, py = int(cx + math.cos(a) * 18), int(cy + math.sin(a) * 18)
        p.rect(px - 1, py - 1, 3, 3, P.WOOD[2])
    p.ellipse(cx, cy, 3, 3, P.STONE[2])
    p.rect(cx - 2, cy, 4, 21, P.STONE[1])
    p.rect(6, 38, 30, 3, P.STONE[2])
    return finish(p), 21, 40


def dawn_oven(frame):
    p = Pix(34, 32)
    brick = ramp("4a1a14", "6e2a1e", "8e3c28", "b05436", "c87048")
    for y in range(8, 30):
        hw = 14 if y > 14 else 8 + (y - 8)
        for x in range(17 - hw, 17 + hw):
            c = brick[2] if ((x + (y // 3) % 2 * 2) // 4 + y // 3) % 2 else brick[3]
            if y % 3 == 0:
                c = brick[1]
            p.set(x, y, c)
    dawn = [rgba("ff9a8a"), rgba("ffc27a"), rgba("ffe8a0")]
    p.ellipse(17, 22, 7, 5, INK)
    p.ellipse(17, 23, 6, 4, dawn[frame % 3])
    p.ellipse(17, 24, 3, 2, dawn[(frame + 1) % 3])
    p.rect(14, 2, 6, 7, brick[1])
    p.set(16, 1 - 0, P.SILK[3])
    return finish(p), 17, 30


def dew_press():
    """Turns once a night, very slowly, and never spills."""
    c = Clay(30, 34)
    wood = P.WOOD + [rgba("e8b074")]
    iron = ramp("23202f", "3b3850", "5e5c78", "8a8aa6", "bcbcd2")
    c.slab([(3, 28), (27, 28), (27, 33), (3, 33)], wood, mid=1.8, across=0.6, bevel=0.6)
    for x in (4, 22):
        c.slab([(x, 7), (x + 4, 7), (x + 4, 29), (x, 29)], wood, z=1, mid=2.3 if x < 10 else 1.8, across=0.8, bevel=0.4)
    c.slab([(1, 4), (29, 4), (29, 9), (1, 9)], wood, z=2, mid=2.9, across=0.7, bevel=0.6)
    c.limb([(15, 2, 1.6), (15, 16, 1.6)], iron, z=3, mid=2.6, look=plates(0.9, 2))
    c.limb([(9.5, 2.4, 0.9), (20.5, 2.4, 0.9)], iron, z=4, mid=3.0)
    c.slab([(9, 15), (21, 15), (21, 18), (9, 18)], iron, z=4, mid=2.6, across=0.9, bevel=0.6)
    p = c.done()
    # the glass under it, half full of morning
    p.rect(9, 19, 12, 10, rgba("dff4fb", 120))
    p.rect(10, 23, 10, 5, P.WATER[4])
    p.hline(10, 19, 23, P.WATER[5])
    p.vline(9, 19, 28, rgba("eefaff"))
    p.vline(20, 19, 28, rgba("8cb8cc"))
    p.hline(9, 20, 28, rgba("6c9cb4"))
    p.vline(11, 20, 26, P.WHITE)
    for (x, y) in ((14, 19), (17, 21), (13, 25), (16, 26)):
        p.set(x, y, P.WHITE)
    return p, 15, 31


def mist_loom():
    """Weaves the thin white cloth that lies over the fields before anybody is up."""
    c = Clay(36, 38)
    wood = P.WOOD + [rgba("e8b074")]
    for x in (3, 28):
        c.slab([(x, 5), (x + 5, 5), (x + 5, 36), (x, 36)], wood, z=1, mid=2.5 if x < 10 else 2.0, across=0.8, bevel=0.5)
        c.ball(x + 2.5, 4, 3, 2.6, wood, z=2, mid=3.0)
    c.limb([(5, 9, 2), (31, 9, 2)], wood, z=3, mid=3.0, look=plates(0.0, 5))
    c.limb([(5, 27, 2.6), (31, 27, 2.6)], wood, z=4, mid=2.6)
    c.slab([(7, 32), (29, 32), (29, 35), (7, 35)], wood, z=0, mid=1.4, bevel=0.4)
    p = c.done()
    for x in range(9, 28):
        for y in range(11, 25):
            if x % 2:
                p.set(x, y, P.SILK[2] if x % 4 == 1 else P.SILK[3])
    # the finished cloth at the bottom, and a wisp that won't stay on it
    for y in range(17, 25):
        for x in range(8, 28):
            k = noise_at(x, y)
            p.set(x, y, P.SILK[4] if k > 0.62 else P.SILK[3] if k > 0.3 else rgba("cfd4ea"))
    p.hline(7, 28, 16, P.WOOD[1])
    p.hline(7, 28, 15, P.WOOD[3])
    p.rect(22, 13, 5, 2, P.WOOD[4])
    for (x, y) in ((6, 30), (5, 31), (7, 31), (30, 30), (31, 31), (29, 31), (12, 30), (13, 31), (22, 30), (23, 31)):
        p.set(x, y, rgba("eef0ff", 170))
    return p, 18, 35


def noise_at(x, y):
    return (hash2(x // 3, y // 2, 11) + hash2((x + 1) // 4, y, 12)) / 2


def mill_lever(on):
    c = Clay(20, 24)
    iron = ramp("1c1a28", "343248", "56546e", "8482a0", "b8b8d0", "e4e6f2")
    brass = P.GOLD
    c.slab([(4, 15), (16, 15), (17, 22), (3, 22)], iron, mid=2.1, across=0.8, down=0.6, bevel=0.6)
    c.ball(10, 15.4, 5, 2.4, brass, z=1, mid=2.5)
    end = (16.5, 7) if on else (4.5, 4.5)
    c.limb([(10, 15, 1.2), (end[0], end[1], 0.9)], iron, z=3, mid=3.3)
    c.ball(end[0], end[1], 2.6, 2.6, P.RED[:5], z=5, mid=2.7, shine=0.9)
    p = c.done()
    lamp = STAR if on else P.STONE
    p.rect(6, 18, 3, 2, lamp[4] if on else lamp[1])
    p.set(6, 18, lamp[5] if on else lamp[2])
    for x in (4, 15):
        p.set(x, 20, iron[4])
    p.hline(11, 14, 18, iron[0])
    p.hline(11, 14, 20, iron[0])
    return p, 10, 21


def sack_pile():
    """Flour, by the look of the floor."""
    c = Clay(26, 24)
    cloth = ramp("6e5a44", "94805f", "bca684", "dccaa8", "f2e6cc", "fffaf0")
    rope = P.WOOD[1:]
    for i, (x, y, rx, ry) in enumerate(((7, 17.5, 6, 5), (18.5, 17.5, 6, 5), (13, 10, 6, 5))):
        z = i * 3
        c.ball(x, y, rx, ry, cloth, z=z, mid=3.0, gain=2.4, look=rough(0.35, 2.4, 5 + i), part=10 + i)
        c.cloth([(y - ry - 2.4, x - 2.6, x + 2.8), (y - ry + 0.6, x - 1.4, x + 1.4)], cloth, z=z + 7, mid=3.4, folds=3, deep=0.7, part=10 + i)
        c.limb([(x - 1.8, y - ry + 0.8, 0.7), (x + 1.8, y - ry + 0.8, 0.7)], rope, z=z + 9, mid=1.6)
    p = c.done()
    # a wheat ear stamped on the top one
    for (x, y) in ((13, 8), (12, 9), (14, 9), (13, 10), (12, 11), (14, 11), (13, 12)):
        p.set(x, y, rgba("b08a4a"))
    return p, 13, 22


# --- the Fretting Fields -------------------------------------------------------------

def worry_tree():
    """All twigs and eyes. It bites its nails."""
    p = Pix(38, 50)
    grey = ramp("1c1c22", "2e2e36", "44444e", "5e5e68", "7a7a84")
    bole(p, 17, 26, 48, 5, grey)
    for i in range(9):
        a = -math.pi / 2 + (i - 4) * 0.33
        length = 13 + int(hash2(i, 2, 7) * 7)
        x1, y1 = 19 + math.cos(a) * length, 26 + math.sin(a) * length
        for w in range(2 if i % 2 == 0 else 1):
            p.line(18 + w, 27, x1 + w, y1, grey[3 if w == 0 else 1])
        for (f, turn) in ((0.55, -0.7), (0.75, 0.6), (1, -0.5), (1, 0.5)):
            bx, by = 19 + math.cos(a) * length * f, 26 + math.sin(a) * length * f
            p.line(bx, by, bx + math.cos(a + turn) * 4, by + math.sin(a + turn) * 4, grey[2 if turn > 0 else 3])
    for (x, y, r) in ((19, 31, 2.4), (18, 38, 2), (21, 43, 1.6), (9, 17, 1.8), (28, 14, 1.8)):
        p.ellipse(x + 0.5, y + 0.5, r + 0.9, r + 0.9, grey[0])
        p.ellipse(x + 0.5, y + 0.5, r, r, P.WHITE)
        p.set(x, y, INK)
        p.set(x, y + (1 if r > 1.7 else 0), INK)
    return finish(p), 19, 49


def broken_clock():
    p = Pix(20, 28)
    wood = ramp("2a1810", "40261a", "583626", "704834", "8a5c42")
    p.rect(4, 8, 12, 18, wood[2])
    p.rect(3, 2, 14, 8, wood[3])
    p.ellipse(10, 6, 5, 4, P.SILK[4])
    p.vline(10, 3, 6, INK)
    p.hline(10, 13, 6, INK)
    p.line(7, 3, 12, 9, P.STONE[1])
    p.rect(7, 12, 6, 10, wood[1])
    p.vline(10, 13, 19, P.GOLD[2])
    p.ellipse(10, 20, 2, 2, P.GOLD[3])
    p.rect(3, 25, 14, 2, wood[1])
    return finish(p), 10, 26


# --- Rimeglass Mere ------------------------------------------------------------------

def frost_fern():
    p = Pix(12, 14)
    for i, a in enumerate((-0.9, -0.4, 0.0, 0.4, 0.9)):
        x1 = int(6 + math.sin(a) * 6)
        y1 = int(13 - math.cos(a) * 11)
        p.line(6, 13, x1, y1, P.ICE[3] if i % 2 else P.ICE[4])
        p.set(x1, y1, P.WHITE)
    return finish(p), 6, 13


def ice_window():
    p = Pix(20, 24)
    p.rect(2, 2, 16, 18, P.ICE[2])
    p.rect(3, 3, 14, 16, rgba("c4e0f0", 200))
    for i in range(5):
        x, y = 4 + int(hash2(i, 1, 81) * 11), 4 + int(hash2(i, 2, 81) * 13)
        for k in range(3):
            a = k * math.pi / 3
            p.line(int(x - math.cos(a) * 2), int(y - math.sin(a) * 2), int(x + math.cos(a) * 2), int(y + math.sin(a) * 2), P.WHITE)
    p.vline(10, 3, 18, P.ICE[1])
    p.hline(3, 16, 10, P.ICE[1])
    p.rect(1, 20, 18, 3, P.WOOD[1])
    return finish(p), 10, 22


def brazier_cold():
    p = Pix(14, 22)
    p.rect(3, 12, 8, 4, P.STONE[2])
    p.rect(6, 15, 2, 6, P.STONE[1])
    p.rect(4, 20, 6, 2, P.STONE[2])
    p.hline(4, 9, 11, rgba("6a6a72"))
    p.set(5, 10, rgba("8a8a92"))
    p.set(8, 10, rgba("8a8a92"))
    for x in (3, 10):
        p.set(x, 12, P.WHITE)
    p.hline(4, 9, 12, P.ICE[4])
    return finish(p), 7, 21


def frozen_star(frame):
    p = Pix(14, 10)
    p.ellipse(7, 5, 6, 3.5, rgba("c4e0f0", 150))
    star_shape(p, 7, 5, 3.2, P.ICE[4] if frame else P.WHITE)
    return p, 7, 9


# --- the Choir Cliffs -----------------------------------------------------------------

def bird_perch():
    p = Pix(14, 24)
    p.vline(7, 4, 22, P.WOOD[1])
    p.vline(6, 4, 22, P.WOOD[2])
    p.hline(1, 12, 6, P.WOOD[2])
    p.hline(1, 12, 7, P.WOOD[1])
    p.rect(4, 21, 6, 2, P.STONE[2])
    return finish(p), 7, 22


def note_stone(lit, frame=0):
    p = Pix(14, 22)
    shaded_blob(p, 7, 15, 6, 5, HOUR_STONE[11], seed=91, rough=0.2)
    note = STAR[4] if lit else HOUR_STONE[11][1]
    p.vline(8, 12, 16, note)
    p.ellipse(6.5, 16.5, 1.6, 1.2, note)
    p.set(9, 12, note)
    p.set(10, 13, note)
    if lit:
        y = 8 - frame * 2
        p.vline(10, y - 3, y, STAR[5])
        p.ellipse(9, y + 0.5, 1.3, 1, STAR[5])
    return finish(p), 7, 20


def nest():
    p = Pix(20, 13)
    twig = ramp("3a2418", "5a3a24", "82583a", "ac7e52", "d2a874")
    for y in range(13):
        for x in range(20):
            dx, dy = (x + 0.5 - 10) / 9, (y + 0.5 - 7.4) / 4.8
            d = dx * dx + dy * dy
            if d <= 1:
                k = 2.4 - dx * 0.9 - dy * 1.0 + (hash2(x // 2 + y, y, 7) - 0.5) * 2.2
                p.set(x, y, tone(twig, k))
            ix, iy = (x + 0.5 - 10) / 6.2, (y + 0.5 - 5.6) / 2.5
            if ix * ix + iy * iy <= 1:
                p.set(x, y, twig[0] if iy < 0.2 else twig[1])
    for x in (6, 10, 13):
        for dx, dy, col in ((0, 0, "8fb6c8"), (1, 0, "7aa0b6"), (-1, 1, "cfe8f0"), (0, 1, "e6f6fa"), (1, 1, "a9ccdc"), (0, 2, "a9ccdc"), (-1, 2, "8fb6c8"), (0, -1, "b8d8e4")):
            p.set(x + dx, 4 + dy, rgba(col))
    out = finish(p)
    for (x, y, dx) in ((1, 5, -1), (18, 6, 1), (4, 11, -1), (16, 10, 1)):
        out.set(x, y, twig[3])
        out.set(x + dx, y - 1, twig[2])
    return out, 10, 11


def podium():
    """A box to stand on and a desk for the notes. The desk has been hit with a baton a lot."""
    c = Clay(24, 32)
    wood = P.WOOD + [rgba("e8b074")]
    c.slab([(3, 22), (21, 22), (22, 30), (2, 30)], wood, mid=2.1, across=0.9, down=0.4, bevel=0.5)
    c.slab([(4, 19), (20, 19), (21, 23), (3, 23)], wood, z=1, mid=3.2, across=0.6, bevel=0.6)
    c.limb([(12, 20, 1.2), (12, 10, 1.0)], P.GOLD, z=2, mid=2.3)
    c.ball(12, 18.6, 2.6, 1.3, P.GOLD, z=3, mid=2.6)
    c.slab([(3, 5), (21, 5), (19, 12), (5, 12)], wood, z=4, mid=2.7, across=0.8, bevel=0.6)
    p = c.done()
    # the score, open
    for y in range(3, 10):
        for x in range(6, 18):
            p.set(x, y, rgba("fbf6e6") if x != 11 and x != 12 else rgba("cfc4a4"))
    for y in (5, 7):
        p.hline(7, 10, y, rgba("9a8f74"))
        p.hline(13, 16, y, rgba("9a8f74"))
    for (x, y) in ((8, 4), (10, 6), (14, 4), (15, 6), (13, 8)):
        p.set(x, y, INK)
    p.hline(6, 17, 2, INK)
    p.hline(6, 17, 10, INK)
    p.vline(5, 3, 9, INK)
    p.vline(18, 3, 9, INK)
    p.hline(5, 18, 13, P.GOLD[3])
    for x in (5, 18):
        p.set(x, 26, P.GOLD[3])
    return p, 12, 29


# --- Daybreak Rim ------------------------------------------------------------------------

def sun_obelisk(frame):
    """Somebody down here believed in the morning enough to carve it."""
    c = Clay(28, 58)
    gold = ramp("5a3a14", "8a5c1c", "b8842a", "deae44", "f6d67a", "fff4c8")
    stone = ramp("4a3420", "6e5030", "967044", "bc9460", "dcba88")
    c.slab([(4, 51), (24, 51), (25, 56), (3, 56)], stone, mid=1.9, across=0.8, bevel=0.6)
    c.slab([(7, 47), (21, 47), (21, 52), (7, 52)], stone, z=1, mid=2.7, across=0.8, bevel=0.6)
    # the needle: a lit face, a shaded face, a small pyramid on top
    c.slab([(10.5, 19), (14.4, 19), (15, 48), (8.4, 48)], gold, z=2, mid=3.3, down=0.8, part=5)
    c.slab([(14.4, 19), (17.5, 19), (19.6, 48), (15, 48)], gold, z=2, mid=1.8, down=0.6, part=6)
    c.slab([(14, 15.4), (14.4, 19.4), (10.5, 19.4)], gold, z=3, mid=4.2, part=7)
    c.slab([(14, 15.4), (17.5, 19.4), (14.4, 19.4)], gold, z=3, mid=2.6, part=8)
    p = c.done()
    # rays cut into the lit side
    for i, y in enumerate(range(24, 46, 5)):
        x = 11 - i // 2
        for k in range(3):
            p.set(x + k, y + (k + 1) % 2, gold[1])
        p.set(x + 1, y + 2, gold[1])
        p.set(x + 1, y - 1, gold[5])
    # the disc, turning its rays a little
    r = 5.4
    cx, cy = 14, 9
    for k in range(12):
        a = (k + 0.5 * (frame % 2)) * math.tau / 12
        for d in (7.2, 8.2) if (k + frame) % 2 else (7.2,):
            p.set(int(round(cx - 0.5 + d * math.cos(a))), int(round(cy - 0.5 + d * math.sin(a))), gold[4] if d < 8 else gold[3])
    for y in range(2, 17):
        for x in range(6, 23):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            if d <= r + 0.9:
                p.set(x, y, INK if d > r else gold[2] if d > r - 1 else tone(gold, 4.3 - (dx + dy) * 0.16 - (0.4 if d > r - 2 else 0)))
    p.set(12, 7, P.WHITE)
    p.set(11, 8, gold[5])
    for (x, y) in ((12, 9), (15, 9)):
        p.set(x, y, gold[1])
    for (x, y) in ((12, 11), (13, 12), (14, 12), (15, 11)):
        p.set(x, y, gold[1])
    return p, 14, 54


def dawn_gate(opened, frame=0):
    p = Pix(74, 74)
    st = HOUR_STONE[12]
    base = 71
    for x0 in (2, 61):
        stone_block(p, x0, 12, x0 + 10, base, st, seed=120 + x0)
    for t in range(0, 61):
        a = t / 60 * math.pi
        x = int(37 - math.cos(a) * 30)
        y = int(16 - math.sin(a) * 12)
        p.rect(x - 1, y, 3, 4, st[3])
        p.set(x, y, st[4])
    if not opened:
        # two great doors like folded wings, grey and silver and full of stars
        wing = ramp("1a1828", "2a2840", "3e3c5a", "565474", "7a7898")
        for x in range(13, 61):
            for y in range(14, base):
                k = 2 + (1 if (x - 13) % 8 < 3 else 0) - (1 if y > base - 6 else 0)
                p.set(x, y, wing[k])
        p.vline(37, 14, base - 1, INK)
        sprinkle(p, 37, 40, 22, 26, STAR[5], 18, 121)
    else:
        for y in range(14, base):
            t = (y - 14) / (base - 14)
            shimmer = 0.08 * math.sin(y * 0.4 + frame * 1.6)
            c = mix(rgba("fff6d2"), rgba("ffb87a"), max(0, min(1, t + shimmer)))
            p.hline(14, 59, y, c)
        for x0 in (13, 57):
            p.rect(x0, 14, 4, base - 14, P.STONE[1])
    return finish(p), 37, base


def cloud_puff():
    p = Pix(26, 12)
    for (cx, cy, rx, ry) in ((8, 7, 6, 4), (15, 5, 7, 4.5), (20, 7, 5, 3.5)):
        p.ellipse(cx, cy, rx, ry, rgba("ffd8d0", 200))
    for (cx, cy, rx, ry) in ((8, 6, 4, 2.5), (15, 4, 5, 3)):
        p.ellipse(cx, cy, rx, ry, rgba("fff2ec", 220))
    return p, 13, 11


# --- small lamps -----------------------------------------------------------------------

def candle_cold():
    p = Pix(14, 12)
    for (x, h) in ((3, 6), (7, 8), (10, 5)):
        p.rect(x, 11 - h, 2, h, P.BONE[3])
        p.set(x, 10 - h, P.STONE[1])
    return finish(p), 7, 11


def minute_shard(frame):
    p = Pix(10, 10)
    p.ellipse(5, 5, 3.6, 3.6, P.GOLD[2])
    p.ellipse(5, 5, 2.6, 2.6, P.GOLD[4])
    a = math.radians(frame * 120 - 90)
    p.line(5, 5, int(round(5 + math.cos(a) * 2.4)), int(round(5 + math.sin(a) * 2.4)), INK)
    return finish(p), 5, 9


def spark_glint(frame):
    p = Pix(11, 11)
    r = [3, 4, 2][frame]
    p.line(5, 5 - r, 5, 5 + r, STAR[4])
    p.line(5 - r, 5, 5 + r, 5, STAR[4])
    p.ellipse(5, 5, 1.6, 1.6, STAR[5])
    return p, 5, 9


# --- what props.build asks for ------------------------------------------------------------

def made():
    out = {}
    for hour in range(1, 13):
        out["hour_gate_%d" % hour] = hour_gate(hour, False)
        out["hour_gate_%d_open" % hour] = hour_gate(hour, True)
    out["star_post"] = star_post(False)
    out["night_tree"] = night_tree()
    out["table_chair"] = table_chair()
    out["giant_book"] = giant_book()
    out["ink_tree"] = ink_tree()
    out["lost_page"] = lost_page()
    out["dream_coral"] = dream_coral()
    out["auction_stage"] = auction_stage()
    out["gulf_tooth"] = gulf_tooth()
    fang, ox, oy = gulf_fang()
    out["gulf_fang"] = fang, ox, oy
    out["gulf_fang~1"] = fang.flipped(), fang.w - 1 - ox, oy
    out["rib_arch"] = rib_arch()
    out["swallowed_ship"] = swallowed_ship()
    out["lantern_lost"] = lantern_lost()
    out["dew_press"] = dew_press()
    out["mist_loom"] = mist_loom()
    out["mill_lever"] = mill_lever(False)
    out["mill_lever_on"] = mill_lever(True)
    out["sack_pile"] = sack_pile()
    out["worry_tree"] = worry_tree()
    out["broken_clock"] = broken_clock()
    out["frost_fern"] = frost_fern()
    out["ice_window"] = ice_window()
    out["brazier_cold"] = brazier_cold()
    out["bird_perch"] = bird_perch()
    out["note_stone"] = note_stone(False)
    out["nest"] = nest()
    out["podium"] = podium()
    out["dawn_gate"] = dawn_gate(False)
    out["cloud_puff"] = cloud_puff()
    out["candle_cold"] = candle_cold()
    return out


def animated():
    return {
        "star_post_lit": lambda f: star_post(True, f),
        "long_table": long_table,
        "soup_pot": soup_pot,
        "lighthouse_small": lighthouse_small,
        "dream_bubble": dream_bubble,
        "lull_whale": lull_whale,
        "owl_tree": owl_tree,
        "night_stall": night_stall,
        "mill_wheel": mill_wheel,
        "dawn_oven": dawn_oven,
        "note_stone_lit": lambda f: note_stone(True, f),
        "sun_obelisk": sun_obelisk,
        "dawn_gate_open": lambda f: dawn_gate(True, f),
        "minute_shard": minute_shard,
        "spark_glint": spark_glint,
        "frozen_star": frozen_star,
    }
