"""Icons for what the long stories put into your bag, and their bits of interface: envelopes, seals, arrows."""
import math

from PIL import Image

from px import Pix, rgba, mix, darker
import palette as P
from sagaprops import POST_BLUE, PAPER, WAX, RIBBON, BRASS, tone, envelope

INK = P.INK
W = P.WHITE


def done(p):
    p.outline(INK)
    return p


def _badge(p):
    # a brass goose foot on blue enamel
    for y in range(2, 14):
        for x in range(2, 14):
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            if d <= 6.2:
                p.set(x, y, tone(BRASS, 3.8 - (x + y - 8) / 6.0) if d > 4.6 else tone(POST_BLUE, 3.0 - (x + y - 12) / 8.0))
    for (x, y) in ((8, 5), (8, 6), (8, 7), (8, 8), (7, 9), (6, 10), (5, 10), (8, 9), (8, 10), (8, 11), (9, 9), (10, 10), (11, 10)):
        p.set(x, y, P.GOLD[4])


def _ribbon(p):
    for (y, a, b) in ((5, 2, 6), (4, 3, 6), (6, 2, 6), (7, 3, 6), (5, 9, 13), (4, 9, 12), (6, 9, 13), (7, 9, 12)):
        for x in range(a, b + 1):
            p.set(x, y, RIBBON[3 if y < 6 else 2])
    p.set(4, 5, RIBBON[1])
    p.set(11, 5, RIBBON[1])
    p.rect(7, 4, 2, 4, RIBBON[4])
    for i in range(7):
        p.set(6 - i // 2, 8 + i, RIBBON[3])
        p.set(5 - i // 2, 8 + i, RIBBON[1])
        p.set(9 + i // 2, 8 + i, RIBBON[3])
        p.set(10 + i // 2, 8 + i, RIBBON[2])


def _bee_lantern(p):
    p.hline(6, 9, 1, P.STONE[4])
    p.hline(5, 10, 3, tone(BRASS, 3.4))
    p.hline(6, 9, 2, tone(BRASS, 4.0))
    for y in range(4, 13):
        for x in range(4, 12):
            edge = x in (4, 11) or y == 12
            d = math.hypot(x + 0.5 - 8, (y + 0.5 - 9) * 0.8)
            p.set(x, y, tone(BRASS, 3.2 if x == 4 else 1.8) if edge else tone([P.LANTERN[1], P.LANTERN[2], P.LANTERN[3], P.LANTERN[4], P.LANTERN[5]], 4.2 - d * 0.75))
    p.hline(3, 12, 13, tone(BRASS, 2.4))
    p.hline(3, 12, 14, tone(BRASS, 1.2))
    for (x, y) in ((6, 8), (7, 8), (8, 8), (9, 8)):
        p.set(x, y, INK if x % 2 else P.LANTERN[3])
    p.set(7, 7, W)
    p.set(8, 7, W)


def _little_sunset(p):
    for y in range(3, 13):
        for x in range(1, 15):
            edge = x in (1, 14) or y in (3, 12)
            t = (y - 3) / 9.0
            p.set(x, y, tone(P.GOLD, 3.2 - x / 10.0) if edge else mix(rgba("6a3a7a"), rgba("f8a850"), min(1, t * 1.7)) if t < 0.62 else rgba("b8803e"))
    p.rect(8, 6, 3, 3, P.LANTERN[5])
    p.set(4, 9, INK)
    p.set(5, 8, INK)
    p.set(5, 9, RIBBON[3])
    p.set(4, 8, P.SILK[4])


def _name_plate(p):
    for y in range(4, 13):
        for x in range(1, 15):
            if (x in (1, 14)) and y in (4, 12):
                continue
            k = 3.4 - (x - 1) / 13.0 * 1.4 + (0.8 if y == 4 else -0.9 if y == 12 else 0)
            p.set(x, y, tone(BRASS, k))
    for (x, y) in ((2, 5), (13, 5), (2, 11), (13, 11)):
        p.set(x, y, BRASS[0])
    for (a, b, y) in ((4, 6, 7), (8, 11, 7), (4, 9, 9), (11, 12, 9)):
        p.hline(a, b, y, BRASS[0])
    p.set(4, 5, BRASS[5])
    p.set(5, 5, BRASS[5])


def _tamsin_letter(p):
    envelope(p, 2, 4, 12, 9)
    # a spray of thread instead of a stamp, and a thumbprint in ink
    p.set(11, 6, P.TEAL[3])
    p.set(12, 6, P.TEAL[3])
    p.set(11, 7, P.TEAL[2])
    p.set(4, 10, POST_BLUE[2])
    p.set(5, 11, POST_BLUE[2])


def _ama_ribbon(p):
    for i in range(4):
        y = 11 - i * 2
        p.rect(2 + i % 2, y, 11, 2, PAPER[4 if i % 2 else 3])
        p.hline(2 + i % 2, 12 + i % 2, y + 1, PAPER[1])
    p.vline(7, 5, 12, RIBBON[3])
    p.vline(8, 5, 12, RIBBON[2])
    for (x, y) in ((5, 3), (6, 4), (5, 4), (4, 3), (10, 3), (9, 4), (10, 4), (11, 3)):
        p.set(x, y, RIBBON[3])
    p.set(7, 4, RIBBON[4])
    p.set(8, 4, RIBBON[4])


def _ama_scarf(p):
    for y in range(3, 8):
        for x in range(2, 14):
            p.set(x, y, tone(RIBBON, 3.6 - (x - 2) / 7.0 - (0.9 if (x + y) % 4 == 0 else 0)))
    for y in range(8, 15):
        for x in range(9, 13):
            p.set(x, y, tone(RIBBON, 2.8 - (y - 8) * 0.12 - (0.9 if (x + y) % 4 == 0 else 0)))
    for x in (9, 11):
        p.set(x, 15, RIBBON[4])


def _ama_ring(p):
    for y in range(1, 16):
        for x in range(1, 16):
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 9)
            if 3.2 <= d <= 5.6:
                p.set(x, y, tone(P.GOLD, 3.6 - (x + y - 8) / 6.0))
    for (x, y) in ((6, 12), (8, 13), (10, 12)):
        p.set(x, y, P.GOLD[0])
    p.set(5, 5, W)
    p.set(4, 4, (255, 255, 255, 150))


def _wick_drawing(p):
    for y in range(2, 14):
        for x in range(2, 14):
            p.set(x, y, PAPER[4] if (x + y) % 11 else PAPER[3])
    p.rect(3, 8, 4, 4, P.RED[3])
    p.line(3, 7, 5, 5, P.WOOD[3])
    p.line(5, 5, 7, 7, P.WOOD[3])
    for (x, y, c) in ((9, 4, INK), (10, 4, P.LANTERN[3]), (11, 4, INK), (12, 4, P.LANTERN[3]), (10, 3, RIBBON[3]), (11, 3, RIBBON[3]), (10, 5, INK), (11, 5, P.LANTERN[3])):
        p.set(x, y, c)
    for (x, c) in ((8, RIBBON[2]), (10, P.LANTERN[2]), (12, P.TEAL[2])):
        p.vline(x, 9, 11, c)
        p.set(x, 8, P.EARTH[4])
    p.hline(8, 12, 10, P.EARTH[3])
    p.hline(3, 12, 12, P.GRASS[4])


def _odile_coat(p):
    for y in range(3, 14):
        half = 3 + (y - 3) * 0.28
        for x in range(int(8 - half), int(8 + half) + 1):
            p.set(x, y, tone(POST_BLUE, 3.4 - (x - 4) / 5.0))
    for (x, y) in ((4, 5), (3, 6), (3, 7), (2, 8), (2, 9), (4, 6), (11, 5), (12, 6), (12, 7), (13, 8), (13, 9), (11, 6)):
        p.set(x, y, POST_BLUE[3 if x < 8 else 1])
        p.set(x, y + 1, POST_BLUE[2 if x < 8 else 1])
    p.vline(8, 4, 13, POST_BLUE[0])
    for y in (6, 9, 12):
        p.set(7, y, P.GOLD[4])
    p.hline(6, 9, 2, POST_BLUE[4])
    # the label
    p.rect(8, 3, 2, 1, PAPER[4])


def _hatpin(p):
    p.line(3, 13, 12, 4, P.STONE[5])
    p.line(4, 13, 12, 5, P.STONE[3])
    p.ellipse(12, 4, 2.4, 2.4, P.TEAL[3])
    p.set(11, 3, P.TEAL[5])
    p.set(12, 4, P.TEAL[4])


def _knocker(p):
    for (x, y) in ((6, 2), (7, 2), (8, 2), (9, 2), (5, 3), (10, 3), (6, 3), (7, 3), (8, 3), (9, 3), (6, 4), (7, 4), (8, 4), (9, 4)):
        p.set(x, y, P.GOLD[3 if x < 8 else 2])
    for y in range(4, 15):
        for x in range(2, 14):
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 9)
            if 3.4 <= d <= 5.2:
                p.set(x, y, tone(P.GOLD, 3.2 - (x + y - 10) / 6.0))
    p.rect(6, 13, 4, 2, P.GOLD[3])
    p.set(3, 8, P.MOSS[3])
    p.set(3, 9, P.MOSS[2])
    p.set(11, 12, P.MOSS[3])


ICONS = {
    "post_badge": _badge, "blue_ribbon": _ribbon, "bee_lantern": _bee_lantern, "little_sunset": _little_sunset, "name_plate": _name_plate,
    "tamsin_letter": _tamsin_letter, "ama_ribbon": _ama_ribbon, "ama_scarf": _ama_scarf, "ama_ring": _ama_ring,
    "wick_drawing": _wick_drawing, "odile_coat": _odile_coat, "hatpin": _hatpin, "knocker": _knocker,
}


def icon(iid):
    if iid not in ICONS:
        return None
    p = Pix(16, 16)
    ICONS[iid](p)
    return done(p)


# --- bits of interface ---------------------------------------------------------------------------------------

def _arrow(k):
    """White, so the game can give it any colour; 0 points right, and on they go clockwise."""
    p = Pix(17, 17)
    light, dark = rgba("ffffff"), rgba("d4d4e0")
    if k % 2:
        # towards the lower right first, then turned
        for y in range(4, 14):
            for x in range(4, 14):
                if x + y >= 17 or abs(x - y) <= 1 and x + y >= 7:
                    p.set(x, y, light if x >= y else dark)
        for _ in range((k - 1) // 2):
            p.img = p.img.transpose(Image.ROTATE_270)
        p.p = p.img.load()
    else:
        for y in range(17):
            for x in range(17):
                along, side = x - 8, y - 8
                if 0 <= along <= 6 and abs(side) <= 6 - along or -6 <= along < 0 and abs(side) <= 1:
                    p.set(x, y, light if side <= 0 else dark)
        for _ in range(k // 2):
            p.img = p.img.transpose(Image.ROTATE_270)
        p.p = p.img.load()
    p.outline(INK)
    return p


def _seal(kind):
    p = Pix(19, 19)
    wax = (P.RED if kind == "bird" else POST_BLUE)
    for y in range(19):
        for x in range(19):
            dx, dy = x + 0.5 - 9.5, y + 0.5 - 9.5
            r = math.hypot(dx, dy)
            rim = 7.7 + math.sin(math.atan2(dy, dx) * 7 + (1 if kind == "bird" else 2.2)) * 0.45
            if r <= rim:
                k = 2.5 - (dx + dy) / 9.0 + (0.8 if 5.2 < r < 6.0 and dx + dy < 0 else -0.6 if 5.2 < r < 6.0 else 0)
                p.set(x, y, tone(wax, k))
    light = wax[4]
    if kind == "bird":
        for (x, y) in ((6, 9), (7, 8), (8, 8), (9, 9), (10, 8), (11, 7), (12, 6), (13, 5), (9, 10), (8, 10), (7, 11), (10, 9), (11, 8), (8, 9), (6, 12), (5, 8), (10, 10), (11, 11)):
            p.set(x, y, light)
    else:
        for (x, y) in ((6, 6), (7, 5), (8, 6), (8, 7), (8, 8), (8, 9), (9, 10), (10, 10), (11, 10), (12, 9), (13, 9), (9, 11), (10, 11), (11, 11), (12, 11), (10, 12), (5, 6), (7, 6), (12, 10), (9, 9)):
            p.set(x, y, light)
    p.outline(INK)
    return p


TALES = ["bbbbb.bbbb", "bwwwwbwwwb", "bwkkwbwkkb", "bwwwwbwwwb", "bwkkkbwkwb", "bwwwwbwwwb", "bwkkwbwkkb", "bwwwwbwwwb", "bbbbbbbbbb", "....rr...."]


def build(sprites):
    p = Pix(15, 12)
    envelope(p, 1, 1, 13, 9)
    sprites["ui.letter"] = (done(p).img, 0, 0)
    for k in range(8):
        sprites["ui.arrow.%d" % k] = (_arrow(k).img, 0, 0)
    for kind in ("bird", "goose"):
        sprites["ui.seal_" + kind] = (_seal(kind).img, 0, 0)
    p = Pix(12, 12)
    p.grid(TALES, {"b": P.WOOD[2], "w": P.BONE[4], "k": P.BONE[1], "r": P.RED[3]}, 1, 1)
    sprites["ui.tab.tales"] = (done(p).img, 0, 0)
