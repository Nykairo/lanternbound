"""Props for the Night Road: hour gates, star posts, the long table, the mill, the frost and the dawn.

Same rules as props.py: top-down 3/4 view, lit from the top left, outlined in ink, anchored at the
feet. Things down here are darker and lit from inside: a lot of them glow.
"""
import math

from px import Pix, rgba, mix, darker, lighter, hash2
import palette as P
from props import finish, shaded_blob, trunk, sprinkle, building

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
    p = Pix(15, 34)
    p.rect(5, 30, 5, 3, P.STONE[1])
    p.vline(7, 11, 30, P.STONE[0])
    p.vline(6, 12, 30, P.STONE[2])
    p.hline(4, 10, 11, P.STONE[2])
    if lit:
        r = 5.2 + (0.6 if frame == 1 else 0)
        star_shape(p, 7.5, 6, r, STAR[4], STAR[5])
        for i, (dx, dy) in enumerate(((0, -1), (1, 0), (0, 1), (-1, 0))):
            if (i + frame) % 3 != 2:
                p.set(7 + dx * 7, 6 + dy * 7, STAR[3])
    else:
        star_shape(p, 7.5, 6, 5.0, P.STONE[3], P.STONE[4])
    return finish(p), 7, 32


def night_tree():
    p = Pix(32, 44)
    trunk(p, 14, 26, 43, 4, ramp("1a1424", "2a2034", "3a2e46", "4c3c5a"))
    shaded_blob(p, 16, 16, 12, 11, NIGHT_LEAF, seed=31, rough=0.35)
    shaded_blob(p, 10, 20, 7, 6, NIGHT_LEAF, seed=32, rough=0.3)
    shaded_blob(p, 22, 19, 7, 6, NIGHT_LEAF, seed=33, rough=0.3)
    sprinkle(p, 16, 16, 11, 9, STAR[5], 8, 34)
    sprinkle(p, 16, 16, 11, 9, STAR[3], 5, 35)
    return finish(p), 16, 43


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
    p = Pix(28, 42)
    trunk(p, 12, 26, 41, 4, ramp("0e0a14", "1a1420", "2a2032", "3a2e44"))
    ink = ramp("0a0810", "141020", "201a32", "2e2646", "40365c")
    shaded_blob(p, 14, 16, 11, 11, ink, seed=41, rough=0.45)
    shaded_blob(p, 8, 21, 6, 5, ink, seed=42, rough=0.4)
    shaded_blob(p, 20, 20, 6, 5, ink, seed=43, rough=0.4)
    for i in range(6):
        x = 5 + i * 3 + int(hash2(i, 9, 2) * 2)
        for y in range(24, 27 + int(hash2(i, 8, 3) * 6)):
            p.set(x, y, ink[1])
    sprinkle(p, 14, 16, 10, 9, rgba("f2e8cc"), 7, 44)
    return finish(p), 14, 41


def lost_page():
    p = Pix(12, 12)
    p.rect(2, 2, 8, 9, rgba("f2e8cc"))
    p.set(9, 2, rgba("c8b890"))
    p.set(9, 3, rgba("c8b890"))
    for y in (4, 6, 8):
        p.hline(3, 7, y, rgba("8c7c5c"))
    p.set(5, 9, STAR[3])
    return finish(p), 6, 11


def lighthouse_small(frame):
    p = Pix(22, 46)
    for y in range(14, 44):
        hw = 4 + (y - 14) // 7
        for x in range(11 - hw, 11 + hw):
            c = P.WHITE if ((y - 14) // 5) % 2 == 0 else P.RED[3]
            if x == 11 - hw:
                c = darker(c, 0.25)
            p.set(x, y, c)
    p.rect(6, 43, 10, 2, P.STONE[2])
    p.rect(7, 6, 8, 8, P.STONE[0])
    p.rect(8, 7, 6, 6, STAR[4] if frame else STAR[5])
    p.hline(6, 15, 5, P.RED[2])
    p.hline(8, 13, 4, P.RED[2])
    p.set(10, 3, P.RED[2])
    return finish(p), 11, 44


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
    p = Pix(16, 18)
    for (x0, x1, top) in ((8, 3, 4), (8, 13, 3), (8, 7, 1), (5, 2, 9), (11, 14, 8)):
        p.line(8, 17, x0, 12, DREAM[2])
        p.line(x0, 12, x1, top, DREAM[3])
        p.set(x1, top, DREAM[4])
        p.set(x1, top - 1, P.WHITE)
    return finish(p), 8, 17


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
    p = Pix(34, 46)
    trunk(p, 15, 26, 45, 5, ramp("1c1612", "2c2218", "3e3020", "52402a"))
    leaf = ramp("0c1a14", "142a1e", "1e3a28", "2c4e34", "3e6444")
    shaded_blob(p, 17, 15, 14, 12, leaf, seed=61, rough=0.4)
    shaded_blob(p, 9, 21, 7, 6, leaf, seed=62, rough=0.35)
    shaded_blob(p, 25, 20, 7, 6, leaf, seed=63, rough=0.35)
    # somebody up there is watching
    for ex in (13, 20):
        if frame == 0:
            p.ellipse(ex, 15, 2.2, 2.2, STAR[4])
            p.set(ex, 15, INK)
        else:
            p.hline(ex - 1, ex + 1, 15, STAR[2])
    return finish(p), 17, 45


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
    p = Pix(58, 38)
    p.rect(2, 22, 54, 14, P.WOOD[2])
    p.hline(2, 55, 22, P.WOOD[4])
    for x in range(4, 55, 6):
        p.vline(x, 23, 35, P.WOOD[1])
    curtain = HOUR_STONE[6]
    for x0 in (2, 44):
        for x in range(x0, x0 + 12):
            for y in range(2, 22):
                p.set(x, y, curtain[3] if (x // 2) % 2 else curtain[2])
    p.hline(2, 55, 2, STAR[2])
    p.rect(26, 12, 8, 10, P.WOOD[3])
    p.ellipse(30, 9, 4, 4, P.WHITE)
    p.vline(30, 6, 9, INK)
    p.set(31, 6, INK)
    return finish(p), 29, 36


def fortune_tent():
    p = Pix(34, 36)
    cloth = ramp("1e1238", "2e1c52", "42286e", "5a3a8e", "7854b0")
    for y in range(4, 34):
        hw = 2 + (y - 4) * 15 // 30
        for x in range(17 - hw, 17 + hw + 1):
            c = cloth[3] if x < 17 else cloth[2]
            p.set(x, y, c)
    for y in range(20, 34):
        hw = (y - 20) // 3
        for x in range(17 - hw, 17 + hw + 1):
            p.set(x, y, mix(STAR[2], STAR[4], (34 - y) / 14))
    sprinkle(p, 17, 20, 12, 12, STAR[5], 7, 71)
    p.set(17, 2, STAR[4])
    p.vline(17, 3, 5, P.GOLD[2])
    return finish(p), 17, 34


# --- the Gulf -----------------------------------------------------------------------

def gulf_tooth():
    p = Pix(14, 26)
    for y in range(2, 25):
        hw = max(1, (y - 2) // 4)
        for x in range(7 - hw, 7 + hw + 1):
            p.set(x, y, P.BONE[4] if x < 7 else P.BONE[3])
    p.rect(3, 22, 8, 3, GULF[2])
    return finish(p), 7, 24


def rib_arch():
    p = Pix(42, 42)
    for side in (-1, 1):
        for k in range(0, 60):
            t = k / 60 * 1.32
            x = int(round(21 + side * 18 * math.cos(t)))
            y = int(round(40 - 34 * math.sin(t)))
            p.rect(x - 1, y, 3, 2, P.BONE[3] if side < 0 else P.BONE[2])
            if k % 12 == 0:
                p.set(x, y - 1, P.BONE[4])
    return finish(p), 21, 40


def swallowed_ship():
    p = Pix(66, 42)
    for y in range(18, 38):
        tilt = (y - 18) // 3
        for x in range(4 + tilt, 62 - tilt):
            c = P.WOOD[2] if (y // 3) % 2 else P.WOOD[1]
            p.set(x, y + (x // 12), c)
    p.vline(34, 2, 24, P.WOOD[1])
    p.vline(35, 2, 24, P.WOOD[2])
    for y in range(4, 16):
        w = 2 + (y - 4) // 2
        p.hline(36, 36 + w, y, rgba("8a8070") if y % 4 else rgba("6a6052"))
    p.rect(14, 22, 4, 3, INK)
    p.rect(44, 25, 4, 3, INK)
    return finish(p), 33, 40


def teacup_house():
    p = Pix(30, 28)
    cup = ramp("6a7a9a", "8a9ab8", "b0bed6", "d8e2f0", "ffffff")
    for y in range(6, 24):
        hw = 7 + (y - 6) * 5 // 18
        for x in range(15 - hw, 15 + hw + 1):
            c = cup[3] if x < 15 else cup[2]
            if x == 15 - hw or x == 15 + hw:
                c = cup[1]
            p.set(x, y, c)
    p.hline(5, 25, 24, cup[1])
    for x in range(8, 23, 3):
        p.set(x, 10, P.RED[3])
        p.set(x + 1, 11, P.RED[3])
    p.rect(12, 16, 6, 8, P.WOOD[1])
    p.set(16, 20, P.GOLD[3])
    p.rect(20, 13, 4, 3, STAR[4])
    for k in range(20):
        a = k / 20 * math.pi * 2
        if math.cos(a) > -0.3:
            p.set(int(round(25 + math.cos(a) * 3)), int(round(14 + math.sin(a) * 4)), cup[2])
    p.rect(13, 3, 4, 3, cup[3])
    return finish(p), 15, 25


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
    p = Pix(24, 26)
    p.rect(3, 4, 3, 20, P.WOOD[1])
    p.rect(18, 4, 3, 20, P.WOOD[1])
    p.rect(2, 3, 20, 3, P.WOOD[2])
    p.vline(12, 6, 12, P.STONE[2])
    p.rect(8, 12, 8, 2, P.STONE[3])
    p.rect(7, 16, 10, 8, rgba("b9e6f5", 160))
    p.hline(7, 16, 16, P.WHITE)
    for (x, y) in ((9, 19), (12, 21), (14, 18)):
        p.set(x, y, P.WATER[4])
    return finish(p), 12, 24


def mist_loom():
    p = Pix(30, 30)
    for x in (3, 25):
        p.rect(x, 4, 3, 24, P.WOOD[2])
    p.rect(2, 3, 26, 3, P.WOOD[3])
    p.rect(2, 22, 26, 3, P.WOOD[1])
    for x in range(7, 24, 2):
        p.vline(x, 6, 21, P.SILK[2] if x % 4 else P.SILK[3])
    for y in range(9, 20, 3):
        p.hline(7, 23, y, rgba("e4e2ee", 150))
    return finish(p), 15, 28


def mill_lever(on):
    p = Pix(12, 18)
    p.rect(2, 12, 8, 5, P.STONE[1])
    p.hline(2, 9, 12, P.STONE[3])
    if on:
        p.line(6, 12, 10, 8, P.STONE[3])
        p.ellipse(10, 7, 1.6, 1.6, P.RED[3])
        p.set(4, 14, STAR[4])
        p.set(5, 14, STAR[5])
    else:
        p.line(6, 12, 3, 3, P.STONE[3])
        p.ellipse(3, 3, 1.6, 1.6, P.RED[3])
        p.set(4, 14, P.STONE[2])
    return finish(p), 6, 16


def sack_pile():
    p = Pix(18, 16)
    for (cx, cy) in ((5, 11), (12, 11), (8, 6)):
        p.ellipse(cx, cy, 4.5, 4, rgba("e8dcc0"))
        p.ellipse(cx - 1, cy - 1, 3, 2.5, rgba("f6eedc"))
        p.set(cx, cy - 4, P.WOOD[2])
    return finish(p), 9, 15


# --- the Fretting Fields -------------------------------------------------------------

def worry_tree():
    p = Pix(30, 42)
    grey = ramp("1c1c22", "2e2e36", "44444e", "5e5e68", "7a7a84")
    trunk(p, 13, 22, 41, 4, grey)
    for i in range(9):
        a = -math.pi / 2 + (i - 4) * 0.32
        length = 10 + int(hash2(i, 2, 7) * 7)
        x1 = int(15 + math.cos(a) * length)
        y1 = int(22 + math.sin(a) * length)
        p.line(15, 23, x1, y1, grey[2])
        p.line(x1, y1, x1 + (-2 if i % 2 else 2), y1 - 3, grey[3])
    for (x, y) in ((14, 30), (16, 35)):
        p.ellipse(x, y, 1.5, 1, P.WHITE)
        p.set(x, y, INK)
    return finish(p), 15, 41


def crooked_house():
    img, ox, oy = building(46, 22, 18, ramp("2a2a32", "3e3e48", "56565f", "6e6e78", "8a8a94"),
                           ramp("1e1e26", "2e2e38", "40404c", "545460"), chimney=True)
    p = Pix(56, img.h + 2)
    # lean every row a little more the higher it is
    src = img.img.load()
    for y in range(img.h):
        shift = int((img.h - y) * 0.16)
        for x in range(img.w):
            c = src[x, y]
            if c[3]:
                p.set(x + shift + 1, y, c)
    return p, 28, oy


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
    p = Pix(14, 9)
    p.ellipse(7, 5, 6, 3, P.WOOD[2])
    p.ellipse(7, 4, 4, 2, P.WOOD[0])
    for x in (5, 8):
        p.ellipse(x, 4, 1.4, 1.2, rgba("cfe8f0"))
    for i in range(6):
        x = 1 + i * 2
        p.set(x, 6 + i % 2, P.WOOD[3])
    return p, 7, 8


def podium():
    p = Pix(14, 20)
    p.rect(2, 12, 10, 7, P.WOOD[2])
    p.hline(2, 11, 12, P.WOOD[4])
    p.vline(7, 4, 12, P.STONE[1])
    p.rect(3, 1, 9, 4, P.WOOD[3])
    p.hline(4, 10, 2, rgba("f2e8cc"))
    return finish(p), 7, 18


# --- Daybreak Rim ------------------------------------------------------------------------

def sun_obelisk(frame):
    p = Pix(18, 40)
    st = HOUR_STONE[12]
    for y in range(12, 38):
        hw = 3 + (y - 12) // 9
        for x in range(9 - hw, 9 + hw + 1):
            p.set(x, y, st[3] if x <= 9 else st[2])
    p.rect(4, 37, 10, 2, st[1])
    r = 4.5 + (frame % 2) * 0.5
    p.ellipse(9, 7, r + 1.5, r + 1.5, rgba("ffe07a", 90))
    p.ellipse(9, 7, r, r, STAR[4])
    p.ellipse(8, 6, 2, 2, STAR[5])
    return finish(p), 9, 38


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
    out["fortune_tent"] = fortune_tent()
    out["gulf_tooth"] = gulf_tooth()
    out["rib_arch"] = rib_arch()
    out["swallowed_ship"] = swallowed_ship()
    out["teacup_house"] = teacup_house()
    out["lantern_lost"] = lantern_lost()
    out["dew_press"] = dew_press()
    out["mist_loom"] = mist_loom()
    out["mill_lever"] = mill_lever(False)
    out["mill_lever_on"] = mill_lever(True)
    out["sack_pile"] = sack_pile()
    out["worry_tree"] = worry_tree()
    out["crooked_house"] = crooked_house()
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
