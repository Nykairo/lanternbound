"""What you hold in your hands and what hangs on walls, close up: paper, a wooden board, the covers of a book.

Every sheet is laid out in nine parts (Ui.sheet): its corners stay as they are, its edges and its middle repeat, so the
patterns on them join on to themselves. Paper is painted white and takes the colour of whatever it is.
"""
import math

from px import Pix, rgba, hash2
import palette as P
from aloft import step
from houses import ramp

INK = P.INK


def loop(x, y, scale, wide, high, seed):
    """Smooth noise that starts again after wide by high pixels."""
    nx, ny = max(1, int(round(wide / scale))), max(1, int(round(high / scale)))
    fx, fy = (x % wide) / wide * nx, (y % high) / high * ny
    x0, y0 = int(fx), int(fy)
    tx, ty = fx - x0, fy - y0
    tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
    v = lambda a, b: hash2(a % nx, b % ny, seed)
    a = v(x0, y0) + (v(x0 + 1, y0) - v(x0, y0)) * tx
    b = v(x0, y0 + 1) + (v(x0 + 1, y0 + 1) - v(x0, y0 + 1)) * tx
    return a + (b - a) * ty


def paper(w=128, h=112, rim=16, torn=True):
    """A sheet torn off along a ruler by somebody in no hurry: the edge wanders by a pixel, thicker below and to the right.
    The page of a book is the same paper, cut clean."""
    p = Pix(w, h)
    iw, ih = w - 2 * rim, h - 2 * rim
    top = [1 if loop(x, 3, 5, iw, 8, 2) > 0.62 else 0 for x in range(w)]
    low = [1 if loop(x, 5, 6, iw, 8, 3) > 0.6 else 0 for x in range(w)]
    left = [1 if loop(3, y, 5, 8, ih, 4) > 0.62 else 0 for y in range(h)]
    right = [1 if loop(5, y, 6, 8, ih, 5) > 0.6 else 0 for y in range(h)]
    if not torn:
        top = low = [0] * w
        left = right = [0] * h
    for y in range(h):
        for x in range(w):
            a, b, c, d = x - left[y], w - 1 - right[y] - x, y - top[x], h - 1 - low[x] - y
            if min(a, b, c, d) < 0 or (min(a, b) + min(c, d) < 1):
                continue
            v = 250
            # fibres: short strokes along the sheet
            f = loop(x, y * 3.0, 3.4, iw, ih * 3, 7)
            if hash2(((x - rim) % iw) // 3, (y - rim) % ih, 9) > 0.93:
                v -= 9
            elif hash2(((x - rim) % iw) // 4, (y - rim) % ih, 11) > 0.95:
                v += 5
            if f > 0.8:
                v -= 4
            e = min(a, b, c, d)
            if e == 0:
                v = (150 if (b == 0 or d == 0) else 178) if torn else (196 if (b == 0 or d == 0) else 226)
            elif e == 1:
                v = (206 if torn else 232) if (b == 1 or d == 1) else 255
            elif e < 4:
                v -= 16 if (b < 4 or d < 4) else 7
            elif e < 8 and loop(x, y, 5, iw, ih, 12) > 0.62:
                v -= 6
            v = max(0, min(255, v))
            # shade goes a little warm, so that white paper does not turn grey in it
            p.set(x, y, (v, int(v - (255 - v) * 0.12), int(v - (255 - v) * 0.36), 255))
    return p


def burlap(w=96, h=96, rim=16):
    """A piece of a sack, cut with a knife: threads over and under, and some of them loose at the edge."""
    p = Pix(w, h)
    for y in range(h):
        for x in range(w):
            e = min(x, w - 1 - x, y, h - 1 - y)
            if e == 0 and hash2(x if y in (0, h - 1) else y, 3, 5) > 0.55:
                continue
            over = (x // 2 + y // 2) % 2
            v = 246 if over else 218
            if (x if over else y) % 2:
                v -= 16
            v -= int(26 * max(0.0, loop(x - rim, y - rim, 7, w - 2 * rim, h - 2 * rim, 8) - 0.55))
            if e < 2:
                v -= 46
            p.set(x, y, (v, int(v * 0.97), int(v * 0.9), 255))
    return p


def stone(w=96, h=96, rim=16):
    """A slab with its edges worn round and a few chips out of its face."""
    p = Pix(w, h)
    iw, ih = w - 2 * rim, h - 2 * rim
    for y in range(h):
        for x in range(w):
            a, b, c, d = x, w - 1 - x, y, h - 1 - y
            e = min(a, b, c, d)
            if min(a, b) + min(c, d) < 4:
                continue
            n = loop(x - rim, y - rim, 6, iw, ih, 41) * 0.6 + loop(x - rim, y - rim, 2.5, iw, ih, 42) * 0.4
            v = 236 + (8 if n > 0.66 else -9 if n < 0.34 else 0)
            r = hash2((x - rim) % iw, (y - rim) % ih, 47)
            if r > 0.985:
                v -= 26
            elif r < 0.012:
                v += 16
            if e == 0:
                v = 96
            elif e == 1:
                v = 255 if (a == 1 or c == 1) and not (b == 1 or d == 1) else 150
            elif e == 2:
                v += 14 if (a == 2 or c == 2) else -34
            v = max(0, min(255, v))
            p.set(x, y, (v, v, min(255, int(v * 1.03)), 255))
    return p


WOOD = ramp("2c1a14", "4e2f1f", "74482c", "98633a", "bb834c", "daa86a")
CORK = ramp("7c5236", "93643f", "a87749", "bb8b58", "cda06c")


def board(w=140, h=124, rim=22):
    """A board of cork in a frame of planks. The planks meet in the corners under brass plates."""
    p = Pix(w, h)
    iw, ih = w - 2 * rim, h - 2 * rim
    wide = 14
    for y in range(h):
        for x in range(w):
            a, b, c, d = x, w - 1 - x, y, h - 1 - y
            e = min(a, b, c, d)
            if e == 0 and min(a, b) + min(c, d) < 1:
                continue
            if e == 0:
                p.set(x, y, INK)
                continue
            if e < wide:
                flat = min(c, d) < min(a, b) or (min(c, d) == min(a, b))
                along, across = (x, min(c, d)) if flat else (y, min(a, b))
                period = iw if flat else ih
                k = 3.0
                g = loop(along, across * 7.0, 9, period, 98, 3 if flat else 4)
                k += 0.6 if g > 0.66 else -0.7 if g < 0.3 else 0
                if across == 1:
                    k += 1.2 if (c < d if flat else a < b) else -0.6
                elif across == 2:
                    k += 0.5 if (c < d if flat else a < b) else 0
                elif across == wide - 1:
                    k = 0.8
                elif across == wide - 2:
                    k -= 1.0 if (c < d if flat else a < b) else -0.6
                elif across == 7:
                    k -= 1.3                      # two planks lie side by side
                elif across == 8:
                    k += 0.6
                if not flat:
                    k -= 0.4 if a < b else 0.8
                p.set(x, y, step(WOOD, k))
            else:
                n = loop(x - rim, y - rim, 3.2, iw, ih, 21) * 0.6 + loop(x - rim, y - rim, 7.5, iw, ih, 22) * 0.4
                k = 2.0 + (0.8 if n > 0.66 else -0.8 if n < 0.34 else 0)
                r = hash2((x - rim) % iw, (y - rim) % ih, 23)
                if r > 0.955:
                    k -= 1.6
                elif r < 0.03:
                    k += 1.4
                if c - wide < 3 or a - wide < 2:      # the frame throws its shadow on it
                    k -= 1.6 if (c - wide < 2 or a - wide < 1) else 0.9
                p.set(x, y, step(CORK, k))
    # brass plates over the corners, each held by three nails
    brass = ramp("5a3410", "9a641c", "d19a34", "f2ca5c", "fff0b0")
    for (fx, fy) in ((0, 0), (1, 0), (0, 1), (1, 1)):
        for y in range(13):
            for x in range(13):
                if x + y > 15 or (x == 0 and y == 0):
                    continue
                xx, yy = (w - 1 - x if fx else x), (h - 1 - y if fy else y)
                edge = x == 0 or y == 0 or x + y == 15 or x == 12 or y == 12
                k = 2.4 - (x + y) * 0.06 + (0.4 if not fx and not fy else -0.4 if fx and fy else 0)
                if x == 1 or y == 1:
                    k += 1.2 if not (fx and x == 1) and not (fy and y == 1) else -0.8
                p.set(xx, yy, INK if edge else step(brass, k))
        for (x, y) in ((3, 3), (9, 3), (3, 9)):
            xx, yy = (w - 1 - x if fx else x), (h - 1 - y if fy else y)
            p.set(xx, yy, brass[4])
            p.set(xx + 1, yy + 1, brass[0])
    return p


def cover(w=112, h=112, rim=20):
    """A book bound in plum leather: a stitched line all round, brass on its corners."""
    leather = ramp("1e0c1a", "38182a", "52243a", "6e344c", "8e4c62", "b0707e")
    brass = ramp("5a3410", "9a641c", "d19a34", "f2ca5c", "fff0b0")
    p = Pix(w, h)
    iw, ih = w - 2 * rim, h - 2 * rim
    for y in range(h):
        for x in range(w):
            a, b, c, d = x, w - 1 - x, y, h - 1 - y
            e = min(a, b, c, d)
            if min(a, b) + min(c, d) < 2 and e == 0:
                continue
            if e == 0:
                p.set(x, y, leather[0])
                continue
            n = loop(x - rim, y - rim, 2.6, iw, ih, 31)
            k = 2.0 + (0.5 if n > 0.68 else -0.5 if n < 0.3 else 0)
            if e == 1:
                k = 4.2 if (c == 1 or a == 1) and not (b == 1 or d == 1) else 1.0
            elif e == 2:
                k += 0.6 if (c == 2 or a == 2) else -0.4
            if e == 4:
                along = x if min(c, d) == 4 and min(a, b) >= 4 else y
                k = 4.4 if along % 4 < 2 else 1.0
            p.set(x, y, step(leather, k))
    for (fx, fy) in ((0, 0), (1, 0), (0, 1), (1, 1)):
        for y in range(16):
            for x in range(16):
                if x + y > 17 or x + y < 1:
                    continue
                # the inner edge is cut in a curve, like the brass on old books
                if math.hypot(x - 17, y - 17) < 13.2:
                    continue
                xx, yy = (w - 1 - x if fx else x), (h - 1 - y if fy else y)
                edge = x == 0 or y == 0 or math.hypot(x - 17, y - 17) < 14.4 or x == 15 or y == 15
                k = 2.6 - (x + y) * 0.07 - (0.5 if fx else 0) - (0.4 if fy else 0)
                if (x == 1 and not fx) or (y == 1 and not fy):
                    k += 1.1
                p.set(xx, yy, INK if edge else step(brass, k))
        xx, yy = (w - 1 - 4 if fx else 4), (h - 1 - 4 if fy else 4)
        p.set(xx, yy, brass[4])
        p.set(xx + 1, yy + 1, brass[0])
    return p


def flourish():
    """The line under a heading: two strokes of a pen that curl round a small lantern flame."""
    gold, dark = rgba("c89a50"), rgba("a06a28")
    p = Pix(75, 7)
    for x in range(75):
        far = abs(x - 37)
        if far < 5:
            continue
        if far < 34:
            y = 3 + (1 if far > 24 else 0) - (1 if 12 < far < 18 else 0)
            p.set(x, y, gold if far > 8 else dark)
            if far < 22 and far > 6:
                p.set(x, y + 1, rgba("c89a50", 120))
    for s in (-1, 1):
        for (dx, dy) in ((34, 3), (35, 2), (34, 1), (33, 2), (7, 2), (6, 1), (5, 1), (5, 2)):
            p.set(37 + s * dx, dy, gold)
    p.grid(["..a..", ".aba.", ".aba.", "abcba", ".aba.", "..a.."], {"a": dark, "b": rgba("f0b040"), "c": rgba("ffe9a0")}, 35, 0)
    return p


def ribbon_end():
    """The tail of a bookmark that hangs out of the pages, cut to a swallow's tail."""
    red = ramp("5a1424", "8c2234", "bc3a46", "dc6260")
    p = Pix(9, 26)
    for y in range(25):
        for x in range(1, 8):
            if y > 20 and abs(x - 4) < (y - 20) * 0.8:
                continue
            k = 2.2 - (x - 1) * 0.22 + (0.8 if (y + x) % 9 == 0 else 0) - (1.0 if y < 2 else 0)
            p.set(x, y, step(red, k))
    p.outline(rgba("2c0a18"))
    return p


def bow():
    """A bow to tie a letter with. White, because it takes the colour of the ribbon."""
    rows = [
        "..kkk.....kkk..",
        ".kabbk...kabbk.",
        "kabcbbkkkabcbbk",
        "kabddbbabbddbbk",
        "kbbdcbbabbdcbbk",
        "kbbccbbkbbccbbk",
        ".kbbbkkakkbbbk.",
        "..kkk.kbk.kkk..",
    ]
    pal = {"k": rgba("50505c"), "a": rgba("ffffff"), "b": rgba("dcdce0"), "c": rgba("a8a8b4"), "d": rgba("7c7c8a")}
    p = Pix(15, 8)
    p.grid(rows, pal)
    return p


def build(sprites):
    sprites["ui.sheet.paper"] = (paper().img, 0, 0)
    sprites["ui.sheet.page"] = (paper(torn=False).img, 0, 0)
    sprites["ui.sheet.board"] = (board().img, 0, 0)
    sprites["ui.sheet.cover"] = (cover().img, 0, 0)
    sprites["ui.sheet.burlap"] = (burlap().img, 0, 0)
    sprites["ui.sheet.stone"] = (stone().img, 0, 0)
    sprites["ui.flourish"] = (flourish().img, 0, 0)
    sprites["ui.bookmark"] = (ribbon_end().img, 0, 0)
    sprites["ui.bow"] = (bow().img, 7, 4)
