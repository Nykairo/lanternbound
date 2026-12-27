"""The inside of Hearth House and the other keepsakes: trophies, the statue in Lanternvale, little
stones in the Ossuary, the hat stall, the rematch bell, the birthday party and a few icons.

Props are anchored at their feet like everywhere else. Things that hang on the back wall of the
house are flat (they are drawn with the ground), everything else stands and is sorted by depth.
"""
import math

import numpy as np

from px import Pix, rgba, mix, darker, lighter, smooth_noise, hash2
import palette as P
from clay import Clay
import chests
import hats
import trophies

INK = P.INK
W = P.WHITE


def ramp(*hexes):
    return [rgba(h) for h in hexes]


def done(p):
    p.outline(INK)
    return p


HONEY = ramp("5a3420", "7c4a2c", "9c6238", "bb7e48", "d69c60", "ecbd84")
TIMBER = ramp("2a1a1c", "3b2422", "4e302a", "643f34", "7c5040")
PLASTER = ramp("a88a6c", "c8a884", "dcc09a", "ead2ae", "f4e2c4")
BRICK = ramp("3a2430", "543442", "704a54", "8e6266", "ac7e7c")
BRASS = ramp("6b4612", "a06d1a", "d19b2c", "f2cb52", "fff0a3")

# --- the house, from the inside ------------------------------------------------------------------


def home_wall():
    """The whole back wall, twenty-five tiles wide: beam, plaster, panelling and the shadow under it."""
    w, h = 400, 54
    p = Pix(w, h)
    for x in range(w):
        for y in range(6, 36):
            n = smooth_noise(x, y, 14, 3) * 0.7 + smooth_noise(x, y, 5, 8) * 0.3
            c = mix(PLASTER[2], PLASTER[3], 0.55 if n < 0.44 else 0.8)
            if hash2(x, y, 6) > 0.985:
                c = PLASTER[2]
            if y < 10:
                c = PLASTER[1]
            p.set(x, y, c)
        for y in range(6):
            c = TIMBER[3] if y in (1, 2) else TIMBER[2] if y in (3, 4) else TIMBER[1]
            if hash2(x // 9, y, 4) > 0.82:
                c = darker(c, 0.18)
            p.set(x, y, c)
        for y in range(36, 48):
            board = x % 12
            c = HONEY[2] if board else HONEY[0]
            if board == 1:
                c = HONEY[3]
            if y == 36:
                c = HONEY[4]
            elif y == 37:
                c = HONEY[1]
            elif y >= 45:
                c = HONEY[1] if y > 45 else HONEY[3]
            p.set(x, y, c)
        for y in range(48, h):
            p.set(x, y, (20, 12, 24, 78 - (y - 48) * 12))
    # upright beams, and the corners
    for bx in (72, 133, 267, 328):
        for y in range(6, 47):
            for i in range(5):
                p.p[bx + i - 2, y] = (TIMBER[1], TIMBER[3], TIMBER[3], TIMBER[2], TIMBER[1])[i]
    for y in range(h):
        for x in list(range(0, 14)) + list(range(386, 400)):
            p.p[x, y] = TIMBER[1] if (x + y // 5) % 7 else TIMBER[0]
        for x in (13, 386):
            p.p[x, y] = TIMBER[3]
    return p, 8, 47


def window(night):
    p = Pix(34, 28)
    frame = HONEY
    p.rect(5, 3, 24, 21, frame[1])
    sky = ramp("16143a", "2a2660", "4a3f86") if night else ramp("5aa8d8", "8cc8e8", "cfe8f0")
    for y in range(5, 22):
        for x in range(7, 27):
            p.p[x, y] = sky[min(2, (y - 5) // 6)]
    if night:
        for (x, y) in ((10, 7), (15, 10), (23, 8), (12, 14), (20, 6)):
            p.p[x, y] = P.LANTERN[5]
        p.ellipse(22, 12, 2.6, 2.6, P.LANTERN[5])
        p.ellipse(23, 11.2, 2.2, 2.2, sky[1])
    else:
        p.ellipse(13, 10, 3.4, 1.6, W)
        p.ellipse(21, 13, 3.8, 1.6, W)
        for x in range(7, 27):
            top = 19 + int(math.sin(x * 0.6) > 0.2)
            for y in range(top, 22):
                p.p[x, y] = P.GRASS[4] if y == top else P.GRASS[3]
    p.vline(16, 5, 21, frame[2])
    p.vline(17, 5, 21, frame[1])
    p.hline(7, 26, 13, frame[2])
    p.rect(4, 23, 26, 3, frame[3])
    p.hline(4, 29, 25, frame[1])
    # curtains
    cloth = P.RED
    for y in range(2, 22):
        reach = 6 if y < 6 else 5 - (y - 6) // 5
        for x in range(4, 4 + reach):
            p.p[x, y] = cloth[3] if (x + y // 7) % 3 else cloth[2]
        for x in range(30 - reach, 30):
            p.p[x, y] = cloth[3] if (x + y // 7) % 3 else cloth[2]
    p.hline(3, 30, 2, BRASS[2])
    p.hline(3, 30, 1, BRASS[3])
    p.set(2, 2, BRASS[3])
    p.set(31, 2, BRASS[3])
    return done(p), 17, 45


def wall_postcards():
    p = Pix(36, 24)
    cards = [(2, 3, 12, 8, P.WATER), (16, 2, 11, 8, P.EMBER), (6, 13, 11, 8, P.GRASS), (20, 12, 13, 9, P.VIOLET)]
    for (x0, y0, w, h, r) in cards:
        p.rect(x0, y0, w, h, P.BONE[4])
        for y in range(y0 + 1, y0 + h - 1):
            for x in range(x0 + 1, x0 + w - 1):
                p.p[x, y] = r[3] if y < y0 + h // 2 else r[2]
        p.set(x0 + w // 2, y0, P.RED[3])
        p.set(x0 + w - 3, y0 + 2, P.LANTERN[5])
    return done(p), 18, 38


def hearth(frame):
    """The fireplace: brick, a mantel with a clock and a candle on it, and a fire that never sulks."""
    p = Pix(58, 58)
    for y in range(18, 56):
        for x in range(5, 53):
            row = (y - 18) // 5
            brick = (x + (row % 2) * 4) % 8
            c = BRICK[2 + int(hash2(x // 8, row, 5) > 0.55)]
            if (y - 18) % 5 == 4 or brick == 7:
                c = BRICK[1]
            p.p[x, y] = c
    # the chimney breast narrows above the mantel
    for y in range(0, 14):
        for x in range(13, 45):
            row = y // 5
            brick = (x + (row % 2) * 4) % 8
            c = BRICK[2 + int(hash2(x // 8, row, 9) > 0.55)]
            if y % 5 == 4 or brick == 7:
                c = BRICK[1]
            p.p[x, y] = c
    # mantel
    p.rect(2, 14, 54, 2, HONEY[4])
    p.rect(2, 16, 54, 2, HONEY[2])
    p.hline(2, 55, 18, HONEY[0])
    # the mouth of it
    for y in range(27, 54):
        for x in range(15, 43):
            arch = y < 31 and abs(x + 0.5 - 29) > 11 + (y - 27)
            if not arch:
                p.p[x, y] = rgba("1a1018") if y > 29 else rgba("120a12")
    for x in range(13, 45):
        p.set(x, 25, BRICK[4])
        p.set(x, 26, BRICK[3])
    p.rect(12, 54, 34, 2, P.STONE[3])
    # logs
    p.rect(19, 49, 20, 3, P.WOOD[1])
    p.hline(19, 38, 49, P.WOOD[2])
    p.rect(21, 46, 16, 3, P.WOOD[2])
    p.set(20, 50, P.WOOD[4])
    p.set(37, 50, P.WOOD[4])
    # flames
    tall = ((9, 15, 11), (12, 11, 14), (10, 14, 9))[frame]
    for i, (cx, h) in enumerate(zip((23, 29, 35), tall)):
        for k in range(h):
            half = 3.4 * (1 - k / h) ** 0.8
            sway = math.sin(k * 0.6 + frame * 2.1 + i) * 0.9
            for x in range(int(cx + sway - half), int(cx + sway + half) + 1):
                t = k / h
                c = P.LANTERN[5] if t < 0.22 and abs(x - cx) < 2 else P.LANTERN[4] if t < 0.45 else P.EMBER[4] if t < 0.72 else P.EMBER[3]
                p.set(x, 47 - k, c)
    # clock and candle on the mantel
    p.rect(25, 5, 9, 9, HONEY[1])
    p.ellipse(29.5, 9.5, 3.3, 3.3, P.BONE[4])
    p.vline(29, 7, 9, INK)
    p.hline(29, 31, 9, INK)
    p.rect(43, 9, 2, 5, P.BONE[4])
    p.set(43, 7 + frame % 2, P.LANTERN[5])
    p.set(44, 8, P.LANTERN[3])
    p.rect(9, 8, 5, 6, P.TEAL[3])
    p.set(11, 7, P.GRASS[4])
    p.set(10, 6, P.PINK[3])
    p.set(12, 5, P.PINK[4])
    return done(p), 29, 56


CASE_SLOTS = [(4 + i * 12, 20) for i in range(4)] + [(4 + i * 12, 35) for i in range(4)]


def trophy_case():
    """Two shelves of four, with a cupboard under them. The game stands the trophies on it."""
    p = Pix(54, 52)
    p.rect(1, 3, 52, 47, HONEY[1])
    p.rect(3, 6, 48, 31, rgba("2e1d24"))
    # a little depth inside: the back boards, lighter to the right
    for x in range(3, 51):
        for y in range(6, 37):
            if x % 12 == 2:
                p.p[x, y] = rgba("3a262a")
            elif x > 27:
                p.p[x, y] = rgba("35222a")
    for y in (21, 36):
        p.rect(2, y, 50, 1, HONEY[4])
        p.rect(2, y + 1, 50, 1, HONEY[2])
    # crown and cupboard doors
    p.rect(0, 2, 54, 2, HONEY[4])
    p.rect(0, 4, 54, 1, HONEY[2])
    p.rect(20, 0, 14, 2, HONEY[3])
    p.set(27, 1, P.LANTERN[4])
    p.set(26, 1, P.LANTERN[4])
    for x0 in (4, 28):
        p.rect(x0, 39, 22, 9, HONEY[2])
        p.rect(x0 + 2, 41, 18, 5, HONEY[3])
        p.hline(x0 + 2, x0 + 19, 41, HONEY[4])
    p.set(24, 43, BRASS[3])
    p.set(29, 43, BRASS[3])
    return done(p), 27, 50


def _horn(p, cx, cy, rx, ry, turn, petals):
    """The mouth of the horn, looking at you: ribbed like a flower, bright at the rim and dark down the throat."""
    ca, sa = math.cos(turn), math.sin(turn)
    for y in range(p.h):
        for x in range(p.w):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            u, v = (dx * ca + dy * sa) / rx, (-dx * sa + dy * ca) / ry
            a = math.atan2(v, u)
            edge = 1.0 - 0.06 * (1 - abs(math.cos(a * petals / 2)))
            d = math.hypot(u, v) / edge
            if d > 1:
                continue
            # the inside of a funnel is lit on the side away from the lamp
            k = 1.0 + 2.2 * d + 0.9 * (u * 0.6 + v * 0.75) * d + 0.45 * math.cos(a * petals) * d
            if d > 1 - 1.5 / min(rx, ry):
                k = 4.4 - 1.5 * max(0, u * 0.5 + v * 0.7)
            c2 = mix(tone(BRASS, k), rgba("2a1410"), max(0.0, min(0.9, 1.25 - d * 2.6)))
            p.p[x, y] = c2


def gramophone(w, h, s, ox, oy):
    """The music box from home. s is its size, ox and oy where the middle of the record lies."""
    c = Clay(w, h, steps=3)
    at = lambda x, y, r: (ox + x * s, oy + y * s, r * s)
    wood = lambda x, y: (np.sin(y / s * 1.9 + np.sin(x / s * 0.16) * 2) * 0.35)
    # the case: a lid, a body and a foot
    c.slab([at(-22, 3, 0)[:2], at(22, 3, 0)[:2], at(20.6, 17, 0)[:2], at(-20.6, 17, 0)[:2]], HONEY, z=2, mid=2.5, across=0.9, down=0.7, look=wood)
    c.slab([at(-24, -2.4, 0)[:2], at(24, -2.4, 0)[:2], at(24, 3.4, 0)[:2], at(-24, 3.4, 0)[:2]], HONEY, z=4, mid=3.3, across=0.8, bevel=0.4)
    c.slab([at(-24, 16, 0)[:2], at(24, 16, 0)[:2], at(24, 19.6, 0)[:2], at(-24, 19.6, 0)[:2]], HONEY, z=4, mid=2.9, across=0.8, bevel=0.4)
    # the record: grooves round the middle and two wedges of lamp light on them
    mx, my = at(-1, -2.2, 0)[:2]
    ring = lambda x, y: np.hypot((x - mx) / 19.5, (y - my) / 5.2) / s
    wedge = lambda x, y: np.where(np.abs(np.sin(np.arctan2((y - my) / 5.2, (x - mx) / 19.5) - 0.7)) < 0.2, 1.0, 0) + np.where(np.sin(ring(x, y) * 34) > 0.3, 0.35, 0)
    c.ball(mx, my, 19.5 * s, 5.2 * s, [rgba("0c0a12"), rgba("1a1626"), rgba("302a40"), rgba("5e5674")], z=6, rz=2 * s, mid=0.9, gain=0.8,
           look=wedge if s > 0.8 else None)
    c.ball(*at(-1, -2.6, 0)[:2], 5.4 * s, 1.7 * s, [P.RED[1], P.RED[2], P.RED[3], P.RED[4]], z=9, mid=2)
    # the crank and the pipe up to the horn
    c.limb([at(21, 9, 1.1), at(28, 9, 1.1), at(28, 14, 1.1)], BRASS, z=8)
    c.ball(*at(28, 15.6, 0)[:2], 2.0 * s, 2.4 * s, HONEY, z=9)
    c.limb([at(17, 0, 2.1), at(20.6, -8, 1.9), at(20, -17, 2.3), at(14, -25, 3.6)], BRASS, z=8, mid=2.5)
    c.limb([at(18.4, -4.6, 1.2), at(8, -6.4, 1.0), at(2, -3.6, 1.2)], BRASS, z=10, mid=3)
    p = c.done(outline=None, line=0.5)
    _horn(p, ox + 0.5 * s, oy - 32 * s, 25 * s, 20.5 * s, -0.24, 9)
    if s > 0.8:
        # a brass plate with a note on the front
        x0, y0 = int(ox - 4 * s), int(oy + 6.6 * s)
        p.rect(x0, y0, int(8 * s), int(6 * s), BRASS[2])
        p.hline(x0, x0 + int(8 * s) - 1, y0, BRASS[4])
        p.hline(x0, x0 + int(8 * s) - 1, y0 + int(6 * s) - 1, BRASS[1])
        p.rect(x0 + 2, y0 + 3, 2, 1, INK)
        p.vline(x0 + 3, y0 + 1, y0 + 3, INK)
        p.rect(x0 + 5, y0 + 3, 2, 1, INK)
        p.vline(x0 + 6, y0 + 1, y0 + 3, INK)
        p.hline(x0 + 3, x0 + 6, y0 + 1, INK)
    return p


def music_box():
    """The gramophone on its little stand; the songbook opens from it."""
    p = Pix(34, 46)
    for x in (9, 21):
        p.rect(x, 34, 2, 10, HONEY[1])
        p.vline(x, 34, 43, HONEY[2])
    p.rect(9, 39, 14, 1, HONEY[1])
    p.rect(6, 32, 20, 2, HONEY[4])
    p.rect(7, 34, 18, 1, HONEY[2])
    p.paste(gramophone(34, 46, 0.46, 15.5, 23.4), 0, 0)
    return done(p), 16, 43


def hat_stand():
    p = Pix(26, 44)
    p.rect(12, 8, 2, 32, HONEY[2])
    p.vline(12, 8, 39, HONEY[4])
    p.ellipse(13, 7, 2, 2, HONEY[4])
    for (x0, x1, y) in ((5, 12, 12), (14, 21, 12), (7, 12, 20), (14, 19, 20)):
        p.hline(x0, x1, y, HONEY[2])
        p.set(x0 if x0 < 12 else x1, y - 1, HONEY[4])
    p.line(12, 39, 6, 41, HONEY[1])
    p.line(13, 39, 19, 41, HONEY[1])
    p.hline(11, 14, 40, HONEY[1])
    # a straw hat, a cap and a scarf already hanging there
    p.rect(1, 9, 10, 2, P.SAND[3])
    p.rect(3, 6, 6, 3, P.SAND[2])
    p.hline(3, 8, 8, P.RED[3])
    p.rect(17, 8, 7, 3, P.TEAL[3])
    p.hline(16, 25, 11, P.TEAL[1])
    for y in range(20, 31):
        p.set(6, y, P.LANTERN[3] if y % 4 else P.LANTERN[1])
        p.set(7, y, P.LANTERN[3] if y % 4 else P.LANTERN[1])
    return done(p), 13, 41


def desk_books():
    p = Pix(44, 32)
    p.rect(2, 13, 40, 3, HONEY[4])
    p.rect(3, 16, 38, 4, HONEY[2])
    p.rect(4, 20, 3, 10, HONEY[1])
    p.rect(37, 20, 3, 10, HONEY[1])
    p.rect(27, 17, 9, 2, HONEY[3])
    p.set(31, 18, BRASS[3])
    # an open book, a stack and a quill
    for i, x0 in enumerate((8, 16)):
        p.rect(x0, 9, 8, 5, P.BONE[4] if i == 0 else P.BONE[3])
        for y in (10, 12):
            p.hline(x0 + 1, x0 + 6, y, P.BONE[1])
    p.vline(15, 9, 13, P.BONE[1])
    for i, c in enumerate((P.RED[2], P.TEAL[2], P.VIOLET[3])):
        p.rect(28 - i, 11 - i * 3, 10, 3, c)
        p.hline(28 - i, 37 - i, 11 - i * 3, lighter(c, 0.2))
    p.rect(3, 9, 3, 4, rgba("2a2440"))
    p.line(5, 9, 8, 1, W)
    p.line(6, 8, 9, 2, P.SILK[2])
    return done(p), 22, 29


def home_bed(quilt):
    """A bed seen from its foot: headboard, pillow, and a quilt somebody made for you."""
    p = Pix(30, 42)
    p.rect(2, 1, 26, 12, HONEY[1])
    p.rect(3, 2, 24, 10, HONEY[2])
    p.hline(3, 26, 2, HONEY[4])
    for x in (7, 13, 19, 25):
        p.vline(x, 4, 11, HONEY[1])
    for x in (1, 26):
        p.rect(x, 0, 3, 13, HONEY[3])
        p.vline(x, 0, 12, HONEY[4])
    p.rect(3, 12, 24, 25, P.BONE[4])
    # pillow, plumped, with a dent in it
    p.rect(6, 10, 18, 7, W)
    p.hline(7, 22, 9, W)
    p.hline(6, 23, 16, P.STONE[4])
    p.ellipse(15, 13, 4, 1.8, P.BONE[4])
    # the sheet folded back over the quilt
    p.rect(3, 18, 24, 3, W)
    p.hline(3, 26, 20, P.STONE[4])
    if quilt == "patch":
        cloth = [P.TEAL, P.RED, P.LANTERN, P.VIOLET, P.GRASS]
        for y in range(21, 37):
            for x in range(3, 27):
                k = cloth[((x - 3) // 6 + (y - 21) // 5 * 2) % 5]
                c = k[3]
                if (x - 3) % 6 == 0 or (y - 21) % 5 == 0:
                    c = k[2]
                elif (x - 3) % 6 == 3 and (y - 21) % 5 == 2:
                    c = k[4]
                p.set(x, y, c)
    else:
        for y in range(21, 37):
            for x in range(3, 27):
                band = (y - 21) % 7
                c = P.WATER[3] if band < 4 else P.BONE[4] if band < 5 else P.WATER[2]
                if (x + y) % 2 and band < 4:
                    c = P.WATER[4]
                p.set(x, y, c)
    p.vline(26, 21, 36, P.BONE[2])
    # the footboard, low enough to see over
    p.rect(1, 35, 28, 5, HONEY[2])
    p.hline(1, 28, 35, HONEY[4])
    p.hline(1, 28, 39, HONEY[1])
    p.rect(1, 33, 3, 8, HONEY[3])
    p.rect(26, 33, 3, 8, HONEY[3])
    p.set(2, 33, HONEY[5])
    p.set(27, 33, HONEY[5])
    return done(p), 15, 40


def tea_table():
    p = Pix(52, 32)
    # two stools behind the ends of a round table
    for x0 in (2, 40):
        p.ellipse(x0 + 5, 19, 5, 2.2, P.RED[3])
        p.ellipse(x0 + 5, 18.3, 4, 1.4, P.RED[4])
        p.rect(x0 + 2, 21, 2, 8, HONEY[1])
        p.rect(x0 + 7, 21, 2, 8, HONEY[1])
    p.ellipse(26, 14, 14, 5.5, HONEY[2])
    p.ellipse(26, 13, 14, 5, HONEY[4])
    p.ellipse(26, 13, 10, 3.4, P.BONE[4])
    p.ellipse(26, 13, 8, 2.6, P.TEAL[4])
    p.rect(25, 19, 3, 9, HONEY[1])
    p.rect(21, 28, 11, 2, HONEY[1])
    # the kettle, and two cups
    p.ellipse(27, 8.5, 5, 4, P.STONE[3])
    p.ellipse(26, 7.5, 3, 2.2, P.STONE[5])
    p.hline(24, 30, 5, P.STONE[2])
    p.set(27, 4, P.STONE[5])
    p.line(31, 9, 34, 6, P.STONE[3])
    p.hline(25, 29, 1, HONEY[1])
    p.vline(24, 2, 4, P.STONE[2])
    p.vline(30, 2, 4, P.STONE[2])
    for x in (17, 35):
        p.rect(x, 11, 4, 3, W)
        p.hline(x, x + 3, 11, P.EARTH[3])
    return done(p), 26, 29


def rug_home():
    """A braided oval rug, ring after ring in whatever cloth was left over."""
    w, h = 118, 62
    p = Pix(w, h)
    rings = [P.RED[2], P.LANTERN[3], P.TEAL[2], P.BONE[4], P.VIOLET[3], P.RED[3], P.LANTERN[2], P.TEAL[3], P.BONE[3], P.RED[2]]
    cx, cy = w / 2, h / 2
    for y in range(h):
        for x in range(w):
            dx = (x + 0.5 - cx) / (w / 2 - 1)
            dy = (y + 0.5 - cy) / (h / 2 - 1)
            d = math.sqrt(dx * dx + dy * dy)
            if d > 1:
                continue
            k = int((1 - d) * len(rings) * 0.999)
            c = rings[min(len(rings) - 1, k)]
            a = math.atan2(dy, dx)
            braid = int((a + math.pi) * (10 + (len(rings) - k) * 4) / math.pi) + k
            if braid % 2:
                c = darker(c, 0.16)
            c = mix(c, HONEY[1], 0.22)
            if d > 0.975:
                c = P.RED[0]
            p.p[x, y] = c
    return p, w // 2, h // 2


def pet_basket():
    p = Pix(28, 16)
    p.ellipse(14, 9, 12, 5.5, P.WOOD[2])
    p.ellipse(14, 8, 9.5, 3.8, P.WOOD[0])
    p.ellipse(14, 8.6, 9, 3.2, P.RED[2])
    p.ellipse(13, 8, 6.5, 2, P.RED[3])
    for x in range(3, 26):
        y = 11 + int(round(math.sqrt(max(0, 1 - ((x + 0.5 - 14) / 12) ** 2)) * 3))
        for yy in range(10, y + 1):
            if p.get(x, yy)[3] and (x + yy) % 3 == 0:
                p.p[x, yy] = P.WOOD[3]
    return done(p), 14, 14


def pot_plant():
    p = Pix(24, 34)
    for i, (ang, ln) in enumerate(((-2.5, 13), (-2.0, 17), (-1.57, 19), (-1.1, 17), (-0.6, 13), (-2.9, 9), (-0.2, 9))):
        for k in range(ln):
            x = 12 + math.cos(ang) * k * 0.72
            y = 22 + math.sin(ang) * k
            c = P.LEAF[4] if (k + i) % 4 == 0 else P.LEAF[3] if i % 2 else P.LEAF[2]
            p.set(int(x), int(y), c)
            if 2 < k < ln - 2:
                p.set(int(x) + 1, int(y), P.LEAF[3])
    p.rect(6, 22, 12, 3, P.EARTH[4])
    p.rect(7, 25, 10, 6, P.EARTH[3])
    p.hline(6, 17, 22, P.EARTH[5])
    p.vline(8, 25, 30, P.EARTH[4])
    return done(p), 12, 31


def door_mat():
    p = Pix(34, 13)
    p.rect(1, 1, 32, 11, P.MOSS[1])
    p.rect(3, 3, 28, 7, P.MOSS[2])
    for x in range(1, 33, 2):
        p.set(x, 0, P.MOSS[3])
        p.set(x, 12, P.MOSS[3])
    p.ellipse(17, 6.5, 3, 2.4, P.LANTERN[3])
    p.ellipse(17, 6.5, 1.6, 1.2, P.LANTERN[5])
    return p, 17, 9


# --- trophies: 11x12 on the shelf ----------------------------------------------------------------

def _cup(r):
    p = Pix(13, 14)
    rows = [
        "..4444444....",
        ".143444431...",
        ".1.34444.1...",
        ".1.33443.1...",
        "..1334431....",
        "....3331.....",
        ".....31......",
        ".....31......",
        "....3331.....",
        "...333331....",
    ]
    p.grid([" " + r_ for r_ in rows], {"1": r[1], "3": r[2], "4": r[3]}, 0, 2)
    return p


def trophy(kind):
    p = Pix(13, 14)
    if kind.startswith("cup_"):
        r = {"cup_bronze": ramp("4a2a16", "7a4522", "b06a34", "dc9656"),
             "cup_silver": ramp("47445f", "7a7a92", "b0b2c4", "e8eaf2"),
             "cup_gold": ramp("6b4612", "a06d1a", "e0ac34", "fff0a3")}[kind]
        p = _cup(r)
    elif kind == "gem":
        for y, (x0, x1) in enumerate(((4, 8), (3, 9), (2, 10), (3, 9), (4, 8), (5, 7), (6, 6))):
            for x in range(x0, x1 + 1):
                p.set(x, 2 + y, P.CRYSTAL[4] if x < 6 and y < 3 else P.CRYSTAL[3] if x < 7 else P.CRYSTAL[2])
        p.rect(3, 10, 7, 2, HONEY[2])
        p.hline(3, 9, 10, HONEY[4])
    elif kind == "egg":
        p.ellipse(6.5, 6, 3.4, 4.4, P.TEAL[4])
        p.ellipse(5.6, 5, 1.6, 2, W)
        for (x, y) in ((8, 4), (7, 8), (4, 8), (9, 7)):
            p.set(x, y, P.PINK[3])
        p.rect(3, 10, 7, 2, HONEY[2])
        p.hline(3, 9, 10, HONEY[4])
    elif kind == "scale":
        for y in range(9):
            half = 4 - max(0, y - 4) if y > 1 else 2 + y
            for x in range(6 - half, 7 + half):
                p.set(x, 1 + y, P.VIOLET[4] if x < 6 else P.VIOLET[3] if (x + y) % 3 else P.VIOLET[2])
        p.rect(3, 10, 7, 2, HONEY[2])
        p.hline(3, 9, 10, HONEY[4])
    elif kind == "tooth":
        for y in range(8):
            half = 3.4 * (1 - y / 9)
            for x in range(int(6.5 - half), int(6.5 + half) + 1):
                p.set(x, 9 - y, P.BONE[4] if x < 7 else P.BONE[3])
        p.rect(3, 10, 7, 2, P.EMBER[2])
        p.hline(3, 9, 10, P.EMBER[4])
    elif kind == "medal":
        p.line(4, 1, 6, 5, P.RED[3])
        p.line(9, 1, 7, 5, P.RED[2])
        p.line(5, 1, 6, 4, P.RED[4])
        p.ellipse(6.5, 8.5, 3.4, 3.4, BRASS[3])
        p.ellipse(6.2, 8.1, 1.9, 1.9, BRASS[4])
        p.set(6, 8, BRASS[1])
    elif kind == "skull":
        p.ellipse(6.5, 5.5, 4, 3.6, P.BONE[4])
        p.rect(4, 8, 5, 2, P.BONE[3])
        for x in (4, 8):
            p.set(x, 6, INK)
            p.set(x, 5, INK)
        p.set(6, 7, P.BONE[1])
        for x in (5, 7):
            p.set(x, 9, INK)
        p.rect(3, 10, 7, 2, HONEY[2])
        p.hline(3, 9, 10, HONEY[4])
    elif kind == "shell":
        for y in range(8):
            half = 1.5 + math.sin(min(1, y / 6) * 1.5) * 3.2
            for x in range(int(6.5 - half), int(6.5 + half) + 1):
                p.set(x, 9 - y if False else 2 + y, P.PINK[4] if (x - 6) % 2 == 0 else P.PINK[3])
        p.rect(3, 10, 7, 2, P.WATER[2])
        p.hline(3, 9, 10, P.WATER[4])
    elif kind == "fish":
        p.ellipse(6, 5.5, 3.8, 2.4, P.CRYSTAL[4])
        p.ellipse(6, 6.3, 3, 1.4, P.CRYSTAL[3])
        p.line(10, 3, 9, 5, P.CRYSTAL[3])
        p.line(10, 8, 9, 6, P.CRYSTAL[3])
        p.vline(10, 3, 8, P.CRYSTAL[2])
        p.set(4, 5, INK)
        p.rect(6, 8, 1, 2, P.STONE[3])
        p.rect(3, 10, 7, 2, HONEY[2])
        p.hline(3, 9, 10, HONEY[4])
    elif kind == "ribbon":
        p.ellipse(6.5, 5, 4, 4, P.WATER[3])
        p.ellipse(6.5, 5, 2.4, 2.4, P.WATER[5])
        p.set(6, 4, P.WATER[2])
        p.line(5, 9, 4, 12, P.WATER[3])
        p.line(8, 9, 9, 12, P.WATER[2])
        p.line(6, 9, 5, 12, P.WATER[4])
    else:  # star
        pts = ["......4......", ".....444.....", ".....444.....", ".4444444444..", "..44443444...", "...444344....", "...443334....",
               "..4433.334...", "..43.....34.."]
        p.grid(pts, {"4": BRASS[3], "3": BRASS[2]}, 0, 1)
        p.set(5, 4, BRASS[4])
        p.set(6, 3, BRASS[4])
        p.rect(3, 10, 7, 2, HONEY[2])
        p.hline(3, 9, 10, HONEY[4])
    return done(p)


TROPHIES = ["cup_bronze", "cup_silver", "cup_gold", "gem", "egg", "scale", "tooth", "medal", "skull", "shell", "fish", "ribbon", "star"]

# --- the statue ------------------------------------------------------------------------------------

FIGURE = [
    "..................33....",
    ".................3553...",
    "......44444......5665...",
    ".....4555554.....5665...",
    "....455555554....3553...",
    "....455555444.....33....",
    "....455544443.....3.....",
    "....445544433....43.....",
    "....4a566a543....43.....",
    "....4a566a543...443.....",
    "....455566543..443......",
    ".....45556543.4443......",
    "......44433..4443.......",
    ".....56666644443........",
    "....5555555443..........",
    "...445555544432.........",
    "..444455554432..........",
    "..443.555544332.........",
    "..443.555443332.........",
    "..444.225222332.........",
    "...44.5554433322........",
    "......55544333222.......",
    ".....555544333222.......",
    ".....5554443332222......",
    ".....55444333.2222......",
    "......443.332..222......",
    "......443.332...........",
    "......443.332...........",
    ".....5543.4432..........",
    ".....4443.4432..........",
]

STATUES = {
    1: ramp("3b2320", "5d3527", "7c4a31", "a0683f", "c08a55", "dcae7a"),
    2: ramp("3a3850", "55536c", "77758e", "9c9bb0", "c0c1d0", "e2e4ee"),
    3: ramp("3a1c12", "5e3418", "8a5226", "b87a38", "dca458", "f4d08c"),
    4: ramp("6b4612", "9a6a18", "cc9426", "f0c244", "ffe07a", "fff6cc"),
}


def hero_statue(tier):
    r = STATUES[tier]
    p = Pix(48, 74)
    base = 70
    if tier == 1:
        # a stump with the bark still on
        p.ellipse(22, 62, 15, 4, P.WOOD[4])
        p.ellipse(22, 62, 10, 2.6, P.WOOD[3])
        for x in range(8, 37):
            for y in range(62, base):
                if abs(x + 0.5 - 22) < 14.5 and not p.get(x, y)[3]:
                    p.set(x, y, P.WOOD[1] if (x * 7 + y) % 5 else P.WOOD[2])
        for (x, y) in ((9, 69), (35, 69), (13, 70), (31, 70)):
            p.set(x, y, P.GRASS[4])
        top = 61
    elif tier == 2:
        p.rect(8, 60, 28, 10, P.STONE[3])
        p.rect(8, 60, 28, 2, P.STONE[5])
        p.rect(6, 67, 32, 3, P.STONE[2])
        for (x, y) in ((9, 64), (10, 65), (33, 63), (34, 64), (32, 65), (7, 68), (36, 68)):
            p.set(x, y, P.MOSS[3])
        p.rect(15, 63, 14, 3, P.STONE[1])
        top = 60
    elif tier == 3:
        p.rect(10, 56, 24, 9, P.STONE[4])
        p.rect(10, 56, 24, 2, P.STONE[5])
        p.rect(7, 64, 30, 3, P.STONE[3])
        p.rect(4, 67, 36, 3, P.STONE[2])
        p.rect(14, 59, 16, 4, r[2])
        p.hline(14, 29, 59, r[4])
        for x in (17, 20, 23, 26):
            p.set(x, 61, r[5])
        top = 56
    else:
        marble = ramp("8a8296", "b4aec0", "d8d4e2", "f4f2fa")
        p.rect(9, 54, 26, 10, marble[2])
        p.rect(9, 54, 26, 2, marble[3])
        p.rect(6, 63, 32, 4, marble[1])
        p.rect(3, 66, 38, 4, marble[0])
        p.hline(3, 40, 66, marble[2])
        p.rect(13, 57, 18, 5, r[2])
        p.hline(13, 30, 57, r[4])
        for x in range(15, 30, 3):
            p.set(x, 59, r[5])
        for x in (5, 38):
            p.rect(x - 1, 60, 3, 3, P.GOLD[2])
            p.set(x, 58, P.LANTERN[5])
            p.set(x, 59, P.LANTERN[4])
        top = 54
    pal = {"2": r[1], "3": r[2], "4": r[3], "5": r[4], "6": r[5], "a": r[0]}
    fig = Pix(24, 30)
    fig.grid(FIGURE, pal)
    p.paste(fig, 11, top - 29)
    # the lantern really is lit, whatever the rest is made of
    lx, ly = 11 + 17, top - 29 + 2
    for (x, y) in ((lx + 1, ly), (lx + 2, ly), (lx + 1, ly + 1), (lx + 2, ly + 1)):
        p.p[x, y] = P.LANTERN[5]
    if tier == 2:
        # one very small pigeon that was not asked
        p.rect(17, top - 31, 5, 3, P.SILK[2])
        p.rect(20, top - 33, 3, 3, P.SILK[3])
        p.hline(15, 17, top - 30, P.SILK[1])
        p.set(23, top - 32, P.LANTERN[2])
    done(p)
    if tier == 1:
        for (x, y) in ((18, top - 12), (24, top - 9), (20, top - 5)):
            p.set(x, y, r[1])
    if tier == 2:
        p.set(21, top - 32, INK)
    if tier == 4:
        for (x, y, k) in ((14, top - 20, 2), (31, top - 14, 1), (20, top - 3, 1)):
            for i in range(-k, k + 1):
                p.set(x + i, y, W)
                p.set(x, y + i, W)
    return p, 22, base


def spare_plinth():
    """What stands there before there is anything to put on it."""
    p = Pix(40, 20)
    p.rect(6, 8, 28, 9, P.STONE[2])
    p.rect(6, 8, 28, 2, P.STONE[4])
    p.rect(4, 15, 32, 3, P.STONE[1])
    for (x, y) in ((8, 12), (30, 11), (33, 16), (5, 16)):
        p.set(x, y, P.MOSS[3])
    p.rect(14, 3, 12, 5, P.BONE[4])
    p.hline(16, 23, 5, P.BONE[1])
    return done(p), 20, 17


# --- little stones ---------------------------------------------------------------------------------

def little_stone(kind):
    p = Pix(18, 18)
    s = P.STONE
    if kind == "a":
        for y in range(3, 15):
            for x in range(4, 14):
                if y < 6 and abs(x + 0.5 - 9) > 2.4 + (y - 3):
                    continue
                p.set(x, y, s[4] if x < 6 else s[3])
        p.hline(6, 11, 7, s[1])
        p.hline(7, 10, 9, s[1])
    elif kind == "b":
        p.rect(7, 2, 3, 13, s[3])
        p.rect(4, 5, 9, 3, s[3])
        p.vline(7, 2, 14, s[4])
        p.hline(4, 12, 5, s[4])
    else:
        p.ellipse(9, 11, 6, 4, s[3])
        p.ellipse(8, 10, 4, 2.6, s[4])
        p.hline(6, 11, 11, s[1])
        p.hline(7, 10, 13, s[1])
    p.hline(3, 14, 15, P.MOSS[1])
    for x in (3, 5, 13):
        p.set(x, 14, P.MOSS[3])
    # someone leaves a flower, every time
    p.vline(14, 11, 14, P.LEAF[3])
    p.set(14, 10, {"a": P.PINK[3], "b": P.LANTERN[4], "c": P.VIOLET[4]}[kind])
    p.set(15, 11, {"a": P.PINK[4], "b": P.LANTERN[5], "c": P.VIOLET[5]}[kind])
    return done(p), 9, 15


# --- out and about ---------------------------------------------------------------------------------

def stall_hats():
    p = Pix(54, 44)
    for x in (4, 48):
        p.rect(x, 12, 2, 30, P.WOOD[2])
    for y in range(5, 14):
        for x in range(1, 53):
            band = (x // 5) % 2
            c = P.TEAL[3] if band else P.BONE[4]
            p.set(x, y, c if y < 12 else darker(c, 0.2))
    for x in range(1, 53):
        if (x // 5) % 2 and x % 5 in (1, 2, 3):
            p.set(x, 14, P.TEAL[2])
    p.rect(3, 29, 48, 12, P.WOOD[3])
    p.hline(3, 50, 29, P.WOOD[4])
    for x in range(8, 50, 8):
        p.vline(x, 31, 40, P.WOOD[2])
    done(p)
    # three hats out on their blocks
    for i, hid in enumerate(("wizard", "bowler", "crown")):
        icon = hats.icon(hid)
        box = icon.img.getbbox()
        cut = icon.img.crop(box)
        x = 11 + i * 16 - cut.size[0] // 2
        p.paste(cut, x, 29 - cut.size[1])
    return p, 27, 41


def rematch_bell():
    p = Pix(40, 48)
    for x in (4, 33):
        p.rect(x, 8, 3, 37, P.WOOD[2])
        p.vline(x, 8, 44, P.WOOD[3])
    p.rect(2, 5, 36, 4, P.WOOD[3])
    p.hline(2, 37, 5, P.WOOD[4])
    p.line(7, 16, 13, 9, P.WOOD[1])
    p.line(32, 16, 26, 9, P.WOOD[1])
    # the bell
    p.rect(18, 9, 4, 2, P.STONE[2])
    for y in range(11, 29):
        t = (y - 11) / 17
        half = 4 + t ** 2.2 * 6 + (1.5 if y > 26 else 0)
        for x in range(int(20 - half), int(20 + half) + 1):
            c = BRASS[3] if x < 18 else BRASS[2] if x < 24 else BRASS[1]
            p.set(x, y, c)
    p.hline(9, 31, 27, BRASS[1])
    p.vline(15, 14, 22, BRASS[4])
    p.ellipse(20, 30, 2, 2, P.STONE[2])
    p.vline(20, 32, 38, P.SILK[2])
    p.rect(18, 38, 5, 3, P.RED[3])
    # two ribbons, one for you and one for them
    p.rect(3, 12, 5, 2, P.RED[3])
    p.line(4, 14, 3, 19, P.RED[3])
    p.rect(32, 12, 5, 2, P.WATER[3])
    p.line(35, 14, 36, 19, P.WATER[3])
    p.rect(2, 44, 8, 2, P.STONE[2])
    p.rect(30, 44, 8, 2, P.STONE[2])
    return done(p), 20, 45


def birthday_table(frame):
    p = Pix(64, 48)
    cloth = P.PINK
    for y in range(29, 45):
        for x in range(4, 60):
            c = W if (x // 4 + y // 4) % 2 else cloth[4]
            p.set(x, y, c if y < 42 else darker(c, 0.12))
    for x in range(4, 60):
        if x % 8 < 5:
            p.set(x, 45, cloth[3])
    p.hline(4, 59, 29, W)
    cream = ramp("cbb08a", "ecd9b6", "faf0d8", "ffffff")
    for (x0, y0, w, h) in ((16, 20, 32, 10), (21, 12, 22, 9), (26, 6, 12, 7)):
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                p.p[x, y] = cream[2] if x < x0 + w * 0.6 else cream[1]
        for x in range(x0, x0 + w):
            p.p[x, y0] = cloth[4]
            p.p[x, y0 + 1] = cloth[3]
            if x % 4 < 2:
                p.p[x, y0 + 2] = cloth[3]
        for x in range(x0 + 2, x0 + w - 1, 5):
            p.p[x, y0 + h - 2] = P.RED[3]
    for i, x in enumerate((28, 32, 36)):
        p.vline(x, 3, 5, (P.TEAL[3], P.LANTERN[3], P.VIOLET[4])[i])
        p.set(x, 2, P.LANTERN[5])
        p.set(x, 1, P.LANTERN[4] if (frame + i) % 2 else P.EMBER[4])
    # presents to either side
    for (x, y, w, h, c, r) in ((6, 21, 9, 8, P.WATER[3], P.LANTERN[4]), (50, 22, 8, 7, P.GRASS[4], P.RED[3])):
        p.rect(x, y, w, h, c)
        p.vline(x + w // 2, y, y + h - 1, r)
        p.hline(x, x + w - 1, y + h // 2, r)
        p.set(x + w // 2 - 1, y - 1, r)
        p.set(x + w // 2 + 1, y - 1, r)
    return done(p), 32, 44


def balloons(frame):
    p = Pix(30, 48)
    sway = (0, 1)[frame]
    for (x, y, r) in ((9 + sway, 11, P.RED), (20 - sway, 9 + sway, P.TEAL), (15, 18 - sway, P.LANTERN)):
        p.line(15, 42, x, y + 6, P.SILK[1])
        p.ellipse(x + 0.5, y, 5.4, 6.2, r[3])
        p.ellipse(x - 1, y - 1.6, 2.2, 2.6, r[4])
        p.set(x, y + 6, r[2])
    p.rect(12, 41, 7, 4, P.STONE[2])
    p.hline(12, 18, 41, P.STONE[4])
    return done(p), 15, 44


def props_made():
    out = {
        "home_wall": home_wall(), "window_day": window(False), "window_night": window(True), "wall_postcards": wall_postcards(),
        "trophy_case": trophy_case(), "music_box": music_box(), "hat_stand": hat_stand(), "desk_books": desk_books(),
        "bed_patch": home_bed("patch"), "bed_wool": home_bed("wool"), "tea_table": tea_table(), "rug_home": rug_home(), "pet_basket": pet_basket(),
        "pot_plant": pot_plant(), "door_mat": door_mat(), "spare_plinth": spare_plinth(), "stall_hats": stall_hats(),
        "rematch_bell": rematch_bell(),
    }
    for t in STATUES:
        out["hero_statue_%d" % t] = hero_statue(t)
    for k in "abc":
        out["little_stone_" + k] = little_stone(k)
    return out


def props_animated():
    return {"hearth": hearth, "birthday_table": birthday_table, "balloons": balloons}


# --- icons and small effects -------------------------------------------------------------------------

TABS = {
    # a head with a hood of hair
    "hero": ["...ssss...", "..shhhhs..", ".shhhhhhs.", ".shffffhs.", ".sfeffefs.", ".sffffffs.", "..sffffs..", "..cccccc..", ".cccccccc.", ".cccccccc."],
    # a satchel
    "bag": ["...nnnn...", "..n....n..", ".nnnnnnnn.", "nwwwwwwwwn", "nwwwwwwwwn", "nnnnyynnnn", "nwwwyywwwn", "nwwwwwwwwn", "nwwwwwwwwn", ".nnnnnnnn."],
    # a rolled notice
    "quests": [".bbbbbbbb.", "bBbbbbbbbB", "bbkkkkkkbb", ".bbbbbbbb.", ".bkkkkkbb.", ".bbbbbbbb.", ".bkkkkbbb.", ".bbbbbbbb.", "bBbbbbbbbB", ".bbbbbbbb."],
    # a diary with a clasp
    "diary": [".rrrrrrrr.", "rRrrrrrrrb", "rRrrrrrrrb", "rRryyyyrrb", "rRryrryrrb", "rRryyyyrrb", "rRrrrrrryy", "rRrrrrrrrb", "rRrrrrrrrb", ".bbbbbbbb."],
    # a star that might be hiding something
    "secrets": ["....yy....", "....yy....", "...yYYy...", "yyyYYYYyyy", ".yYYYYYYy.", "..yYYYYy..", "..yYYYYy..", ".yYYyyYYy.", ".yYy..yYy.", ".yy....yy."],
    # a paw print
    "beasts": ["..pp..pp..", ".pppp.ppp.", ".pppp.ppp.", "p.pp..pp.p", "pp......pp", "pp.pppp.pp", "..pppppp..", ".pppppppp.", ".pppppppp.", "..pp..pp.."],
    # two notes
    "songs": ["...tttttt.", "...tTTTTt.", "...t....t.", "...t....t.", "...t....t.", "...t....t.", ".ttt..ttt.", "tttt.tttt.", "tttt.tttt.", ".tt...tt.."],
    # a cloud with an island's worth of sky under it
    "skyblock": ["....www...", "..wwwwww..", ".wwwwwwww.", "wwwwwwwwww", "WWWWWWWWWW", "..........", "..gggggg..", "..neeeen..", "...neen...", "....nn...."],
}


def tab(name):
    pal = {"s": P.WOOD[1], "h": P.WOOD[3], "f": rgba("f2c9a5"), "e": rgba("7c4a31") if name == "skyblock" else rgba("231a33"),
           "c": P.WATER[3], "n": P.WOOD[1], "w": P.WHITE if name == "skyblock" else P.WOOD[3], "W": P.STONE[4], "y": P.GOLD[2],
           "Y": P.GOLD[3], "b": P.BONE[4], "B": P.BONE[2], "k": P.BONE[1], "r": P.RED[3], "R": P.RED[1], "p": P.EARTH[4],
           "t": P.TEAL[4], "T": P.TEAL[3], "g": P.GRASS[4]}
    p = Pix(12, 12)
    p.grid(TABS[name], pal, 1, 1)
    return done(p)


def medal(tier):
    """What a rematch time earns: 0 the empty ring, then bronze, silver, gold."""
    r = [ramp("2c2140", "3a2f52", "4a3f66", "5c517a"), ramp("4a2a16", "7a4522", "b06a34", "dc9656"),
         ramp("47445f", "7a7a92", "b0b2c4", "e8eaf2"), ramp("6b4612", "a06d1a", "e0ac34", "fff0a3")][tier]
    p = Pix(13, 15)
    p.line(3, 1, 5, 5, P.RED[3] if tier else r[2])
    p.line(9, 1, 7, 5, P.RED[2] if tier else r[1])
    p.line(4, 1, 6, 5, P.RED[4] if tier else r[2])
    p.line(8, 1, 6, 5, P.RED[3] if tier else r[1])
    p.ellipse(6.5, 9, 4, 4, r[2])
    p.ellipse(6.2, 8.6, 2.6, 2.6, r[3] if tier else r[1])
    p.set(5, 7, W if tier else r[2])
    return done(p)


# --- postcards ---------------------------------------------------------------------------------------


def stamp(kind):
    """A stamp with a bitten edge: 0 the great lantern, 1 the moon over the road, 2 the house."""
    w, h = 24, 30
    p = Pix(w, h)
    p.rect(1, 1, w - 2, h - 2, W)
    for x in range(1, w, 3):
        p.p[x, 0] = p.p[x, h - 1] = (0, 0, 0, 0)
        p.p[x, 1] = p.p[x, h - 2] = (0, 0, 0, 0)
    for y in range(1, h, 3):
        p.p[0, y] = p.p[w - 1, y] = (0, 0, 0, 0)
        p.p[1, y] = p.p[w - 2, y] = (0, 0, 0, 0)
    sky = [ramp("3a7fb8", "5aa8d8", "9ad0ea"), ramp("1a1740", "2c2766", "4a3f86"), ramp("c0603a", "e08a4a", "f6c27a")][kind]
    for y in range(4, h - 4):
        for x in range(4, w - 4):
            p.p[x, y] = sky[min(2, (y - 4) * 3 // (h - 8))]
    if kind == 0:
        # the lantern on its post, over a green hill
        for x in range(4, 20):
            top = 22 - int(3 * math.sin((x - 4) / 15 * math.pi))
            for y in range(top, h - 4):
                p.p[x, y] = P.GRASS[4] if y == top else P.GRASS[3]
        p.rect(11, 14, 2, 9, P.STONE[1])
        p.rect(8, 7, 8, 8, P.GOLD[1])
        p.rect(9, 8, 6, 6, P.LANTERN[4])
        p.rect(10, 9, 4, 4, P.LANTERN[5])
        p.hline(7, 16, 6, P.GOLD[2])
        p.hline(10, 13, 5, P.GOLD[3])
    elif kind == 1:
        p.ellipse(13, 11, 4.4, 4.4, P.LANTERN[5])
        p.ellipse(15, 9.6, 3.8, 3.8, sky[0])
        for (x, y) in ((6, 7), (17, 14), (7, 15), (18, 6)):
            p.p[x, y] = W
        for y in range(19, h - 4):
            half = 2 + (y - 19)
            for x in range(4, 20):
                p.p[x, y] = rgba("7a6aa8") if abs(x - 11.5) < half else rgba("241c46")
        p.vline(12, 19, 25, rgba("b8a8e0"))
    else:
        for x in range(4, 20):
            for y in range(21, h - 4):
                p.p[x, y] = P.GRASS[3] if y > 21 else P.GRASS[4]
        p.rect(7, 14, 10, 8, rgba("dcc09a"))
        for i in range(6):
            p.hline(6 + i, 17 - i, 13 - i, P.WATER[2] if i % 2 else P.WATER[3])
        p.rect(15, 7, 2, 4, P.STONE[2])
        p.rect(11, 17, 3, 5, HONEY[0])
        p.rect(8, 16, 2, 2, P.LANTERN[5])
        p.p[16, 5] = p.p[17, 4] = (255, 255, 255, 190)
    p.outline(rgba("b9a888"))
    return p


def postmark():
    """Two rings and three waves, the way a post office signs for things."""
    p = Pix(46, 26)
    c = W
    for a in range(0, 360, 3):
        for r in (11.4, 7.4):
            p.set(int(round(33 + math.cos(math.radians(a)) * r)), int(round(12.5 + math.sin(math.radians(a)) * r)), c)
    for i in range(3):
        for x in range(0, 21):
            y = 7 + i * 5 + int(round(math.sin(x * 0.55) * 1.4))
            p.set(x, y, c)
    # a tiny lantern in the middle of the rings
    p.rect(31, 10, 5, 5, c)
    p.rect(32, 11, 3, 3, (0, 0, 0, 0))
    for x in range(32, 35):
        for y in range(11, 14):
            p.p[x, y] = (0, 0, 0, 0)
    p.hline(31, 35, 8, c)
    p.set(33, 7, c)
    for i in range(0, 46):
        # ink never takes everywhere
        for y in range(26):
            if p.p[i, y][3] and hash2(i, y, 12) > 0.86:
                p.p[i, y] = (0, 0, 0, 0)
    return p


def postcard():
    p = Pix(30, 22)
    p.rect(1, 1, 28, 20, W)
    p.rect(3, 3, 24, 12, P.WATER[4])
    p.ellipse(21, 7, 2.6, 2.6, P.LANTERN[5])
    for x in range(3, 27):
        top = 11 - int(2.4 * math.sin(x * 0.32))
        for y in range(top, 15):
            p.p[x, y] = P.GRASS[4] if y == top else P.GRASS[3]
    p.rect(9, 7, 2, 6, P.STONE[1])
    p.rect(8, 4, 4, 4, P.LANTERN[4])
    p.hline(4, 16, 17, P.STONE[3])
    p.hline(4, 12, 19, P.STONE[4])
    p.rect(23, 16, 4, 4, P.RED[3])
    return done(p)


def zed(size):
    rows = {0: ["zzzz", "..z.", ".z..", "zzzz"], 1: ["zzzzz", "...z.", "..z..", ".z...", "zzzzz"], 2: ["zzzzzz", "zzzzzz", "...zz.", "..zz..", ".zz...", "zzzzzz", "zzzzzz"]}[size]
    p = Pix(len(rows[0]) + 2, len(rows) + 2)
    p.grid(rows, {"z": P.WHITE}, 1, 1)
    return done(p)


def firefly(frame):
    p = Pix(9, 9)
    glow = 90 if frame else 150
    p.ellipse(4.5, 4.5, 3.6, 3.6, (255, 224, 122, glow // 2))
    p.ellipse(4.5, 4.5, 2.2, 2.2, (255, 232, 150, glow))
    p.p[4, 4] = P.WHITE
    p.p[4, 5] = P.LANTERN[4]
    p.p[3 + frame * 2, 3] = P.SILK[3]
    return p


def heart(size):
    rows = {0: [".r.r.", "rprrr", "rrrrr", ".rrr.", "..r.."], 1: [".rr.rr.", "rpprrrr", "rprrrrr", "rrrrrrr", ".rrrrr.", "..rrr..", "...r..."]}[size]
    p = Pix(len(rows[0]) + 2, len(rows) + 2)
    p.grid(rows, {"r": P.RED[3], "p": P.RED[5]}, 1, 1)
    return done(p)


def icon(iid):
    """The charms the bestiary and the birthday hand out; None for anything else."""
    p = Pix(16, 16)
    if iid == "field_journal":
        p.rect(2, 3, 11, 11, P.MOSS[1])
        p.rect(4, 3, 9, 10, P.MOSS[3])
        p.rect(4, 13, 9, 1, P.BONE[4])
        # a paw pressed into the cover
        p.ellipse(8.5, 9, 2.2, 1.8, P.LANTERN[4])
        for (x, y) in ((6, 6), (8, 5), (10, 6)):
            p.set(x, y, P.LANTERN[4])
        p.vline(3, 3, 13, P.MOSS[0])
        p.line(13, 2, 13, 11, P.WOOD[4])
        p.set(13, 1, P.PINK[3])
        p.set(13, 12, P.BONE[1])
    elif iid == "beast_whistle":
        for i in range(9):
            p.set(3 + i, 11 - i, P.BONE[4])
            p.set(4 + i, 11 - i, P.BONE[3])
            p.set(4 + i, 12 - i, P.BONE[2])
        for (x, y) in ((6, 9), (8, 7), (10, 5)):
            p.set(x, y, INK)
        p.rect(11, 1, 3, 3, BRASS[3])
        p.line(3, 12, 6, 14, P.RED[3])
        p.line(6, 14, 10, 13, P.RED[3])
        p.line(10, 13, 13, 10, P.RED[2])
    elif iid == "naturalist_lens":
        for y in range(16):
            for x in range(16):
                d = math.hypot(x + 0.5 - 6.5, y + 0.5 - 6.5)
                if d <= 5.4:
                    p.set(x, y, BRASS[3] if d > 4 and x + y < 13 else BRASS[2] if d > 4 else P.WATER[5] if x + y < 10 else P.WATER[4])
        p.line(10, 10, 13, 13, P.WOOD[2])
        p.line(11, 10, 14, 13, P.WOOD[3])
        p.line(10, 11, 13, 14, P.WOOD[1])
        # somebody small looks back
        p.rect(5, 6, 1, 2, INK)
        p.rect(8, 6, 1, 2, INK)
        p.hline(6, 7, 9, INK)
    elif iid == "story_candle":
        p.rect(5, 6, 6, 8, P.PINK[4])
        p.vline(5, 6, 13, W)
        for i in range(6):
            p.set(5 + i, 12 - i, P.TEAL[3])
            if i < 3:
                p.set(8 + i, 13 - i, P.TEAL[3])
        p.vline(8, 4, 5, INK)
        p.ellipse(8.5, 2.5, 1.8, 2.4, P.LANTERN[4])
        p.set(8, 3, P.LANTERN[5])
        p.rect(3, 14, 10, 1, P.GOLD[3])
    else:
        return None
    return done(p)


def _dither(k, x, y, steps=3):
    return math.floor(k * steps + (((x * 2 + y * 3) % 4) + 0.5) / 4) / steps


def _velvet(p, w, h, cx, wide=0.42):
    """A curtain with a light from above on it."""
    velvet = ramp("150f22", "221834", "32234a", "463262", "5e4680")
    for y in range(h):
        for x in range(w):
            fold = math.sin(x * 0.52 + math.sin(y * 0.05) * 0.8) * 0.45
            cone = abs(x - cx) / (6 + y * wide)
            light = max(0.0, 1 - cone) ** 0.8 * max(0.25, 1 - y / (h * 1.7))
            k = 1.0 + fold * (0.5 + light * 0.5) + light * 1.7 - min(0.6, abs(x - cx) / 80)
            p.set(x, y, mix(tone(velvet, _dither(k, x, y)), rgba("ffd98a"), min(0.42, _dither(light, x, y, 8) * 0.34)))


def _framed(p):
    w, h = p.w, p.h
    for y in (0, h - 1):
        p.hline(0, w - 1, y, HONEY[1])
    for x in (0, w - 1):
        p.vline(x, 0, h - 1, HONEY[1])
    for y in (1, h - 2):
        p.hline(1, w - 2, y, HONEY[3 if y == 1 else 0])
    p.vline(1, 1, h - 2, HONEY[2])
    p.vline(w - 2, 1, h - 2, HONEY[0])
    return p


def niche(w=68, h=70, half=23, plate=True):
    """Where a trophy, or a hero, is shown off: a velvet corner, a light from above and a wooden plinth."""
    p = Pix(w, h)
    mid = w // 2
    _velvet(p, w, h, mid - 0.5)
    # the plinth: a top seen a little from above, a front with a brass plate
    top = h - 12
    for y in range(top, h):
        side = half if y < top + 5 else half - 2
        for x in range(mid - side, mid + side):
            if y < top + 4:
                k = 4.1 - abs(x - mid + 4) * 0.05 - (y - top) * 0.25
            elif y == top + 4:
                k = 2.4
            else:
                k = 2.9 - (x - mid + 21) * 0.03 - (y - top - 5) * 0.16
            p.set(x, y, tone(HONEY, k + (smooth_noise(x, y * 3, 6, 4) - 0.5) * 0.8))
    if plate:
        for x in range(mid - 8, mid + 9):
            for y in range(h - 5, h - 2):
                p.set(x, y, BRASS[3 if y == h - 5 else 2 if x < mid + 4 else 1])
    return _framed(p)


def song_corner():
    """Velvet and a shelf, wide enough for any screen; the gramophone stands in the middle of it."""
    w, h = 260, 84
    p = Pix(w, h)
    _velvet(p, w, h, w / 2 - 0.5, 0.9)
    for y in range(h - 11, h):
        for x in range(w):
            k = 4.0 - (y - h + 11) * 0.2 if y < h - 6 else 2.2 if y == h - 6 else 2.6 - (y - h + 5) * 0.2
            k -= min(1.6, abs(x - w / 2) / 60)
            p.set(x, y, tone(HONEY, k + (smooth_noise(x, y * 3, 9, 4) - 0.5) * 0.8))
    return p


def mirror():
    """The tall mirror at the hat stand: a carved golden frame, and the room behind you in the glass."""
    w, h = 82, 96
    p = Pix(w, h)
    wall = ramp("232a4a", "303a60", "3f4b76", "54628e", "7482aa")
    for y in range(4, h - 4):
        for x in range(4, w - 4):
            far = math.hypot((x - 26) / 60.0, (y - 14) / 80.0)
            if y < h - 20:
                k = 2.9 - far * 2.1 + (0.35 if (x // 6) % 2 else 0)
                # little lanterns on the wallpaper
                if (x - 6) % 12 == 3 and (y + (x // 12) * 5) % 13 in (4, 5):
                    k += 0.7
                c = tone(wall, _dither(k, x, y))
            elif y < h - 17:
                c = tone(HONEY, 2.2 - far * 0.6 if y > h - 20 else 3.2)
            else:
                line = (x - 41) / (1 + (y - h + 20) * 0.075)
                k = 2.0 - far * 0.7 + (-0.9 if abs(line / 9 - round(line / 9)) < 0.05 else 0)
                c = tone(HONEY, _dither(k, x, y))
            p.set(x, y, c)
    # a round rug to stand on
    for y in range(h - 17, h - 4):
        for x in range(8, w - 8):
            d = math.hypot((x - 40.5) / 28.0, (y - h + 10.5) / 5.6)
            if d <= 1:
                p.set(x, y, P.RED[1] if d > 0.93 else P.LANTERN[2] if d > 0.82 else P.RED[3] if d < 0.5 else P.RED[2])
    # the glass catches the light in two slanted bands
    for y in range(4, h - 4):
        for x in range(4, w - 4):
            s = x + y * 0.62
            if 34 < s < 42 or 45 < s < 48 or 92 < s < 102:
                p.p[x, y] = mix(p.p[x, y], (222, 232, 255, 255), 0.13)
    # the frame, rounded like a rail
    for y in range(h):
        for x in range(w):
            e = min(x, y, w - 1 - x, h - 1 - y)
            if e < 4:
                lit = (x < y and x < w - 1 - y + h - w) if min(x, w - 1 - x) == e else y < h / 2
                k = (1.6, 3.6, 2.7, 1.2)[e] if lit else (0.6, 2.2, 2.6, 3.0)[e]
                k += 0.5 * math.sin((x + y) * 0.9) if e in (1, 2) else 0
                p.set(x, y, tone(BRASS, k) if e else INK)
    for x in range(4, w - 4):
        p.p[x, 4] = mix(p.p[x, 4], INK, 0.55)
    for y in range(4, h - 4):
        p.p[4, y] = mix(p.p[4, y], INK, 0.55)
    # knobs in the corners and a crest with a small flame
    for (x, y) in ((3, 3), (w - 4, 3), (3, h - 4), (w - 4, h - 4)):
        for dy in range(-3, 4):
            for dx in range(-3, 4):
                d = math.hypot(dx, dy)
                if d <= 3.3:
                    p.set(x + dx, y + dy, INK if d > 2.5 else tone(BRASS, 2.8 - (dx + dy) * 0.55))
    for dy in range(-3, 6):
        for dx in range(-9, 10):
            d = math.hypot(dx / 9.0, dy / 4.6)
            if d <= 1 and 0 <= 3 + dy:
                p.set(41 + dx, 3 + dy, INK if d > 0.84 else tone(BRASS, 2.9 - dx * 0.12 - dy * 0.4))
    for (dx, dy, c) in ((0, -1, P.LANTERN[4]), (0, 0, P.WHITE), (-1, 0, P.LANTERN[4]), (1, 0, P.LANTERN[3]), (0, 1, P.LANTERN[4]), (-1, 1, P.LANTERN[3]), (1, 1, P.LANTERN[2]),
                        (0, 2, P.LANTERN[2])):
        p.set(41 + dx, 3 + dy, c)
    return p


def tone(r, k):
    k = max(0.0, min(len(r) - 1.0, round(k * 3) / 3.0))
    i = int(k)
    return r[i] if i >= len(r) - 1 else mix(r[i], r[i + 1], k - i)


def card(dim=False):
    """The frame a talking face sits in: a brass edge and a wall behind it with some lamp light on it."""
    p = Pix(48, 48)
    wall = ramp("120d20", "1a142c", "241c3c", "30264e") if dim else ramp("1e1734", "2c2249", "3d3062", "52437e", "6b5a9c")
    for y in range(48):
        for x in range(48):
            edge = min(x, y, 47 - x, 47 - y)
            if edge == 0:
                c = INK
            elif edge == 1:
                c = BRASS[3 if x + y < 47 else 1] if not dim else HONEY[1 if x + y < 47 else 0]
            elif edge == 2:
                c = INK
            else:
                light = max(0.0, 1 - math.hypot((x - 13) / 34, (y - 9) / 36))
                k = (0.7 + light * (2.2 if dim else 3.0)) - max(0, y - 34) * 0.06
                k = math.floor(k * 3 + (((x * 2 + y * 3) % 4) + 0.5) / 4) / 3
                c = tone(wall, k)
            p.set(x, y, c)
    for (x, y) in ((1, 1), (46, 1), (1, 46), (46, 46)):
        p.set(x, y, BRASS[4] if not dim else HONEY[2])
    return p


def note(pair):
    """A note on its way out of the horn, white so that the game can dye it."""
    p = Pix(12, 12)
    if pair:
        p.rect(3, 1, 7, 2, W)
        p.vline(3, 1, 8, W)
        p.vline(9, 1, 7, W)
        p.rect(1, 8, 3, 2, W)
        p.rect(7, 7, 3, 2, W)
    else:
        p.vline(5, 1, 9, W)
        p.set(6, 2, W)
        p.set(7, 3, W)
        p.set(8, 4, W)
        p.set(8, 5, W)
        p.rect(3, 8, 3, 2, W)
        p.set(2, 9, W)
    return done(p)


def build_ui(sprites):
    chests.build_ui(sprites)
    for i in range(2):
        sprites["fx.note.%d" % i] = (note(i).img, 6, 6)
    sprites["ui.card"] = (card().img, 0, 0)
    sprites["ui.card_dim"] = (card(True).img, 0, 0)
    sprites["ui.niche"] = (niche().img, 0, 0)
    sprites["ui.niche.hero"] = (niche(60, 88, 25, False).img, 0, 0)
    sprites["ui.mirror"] = (mirror().img, 0, 0)
    sprites["ui.song_corner"] = (song_corner().img, 130, 0)
    big = gramophone(84, 84, 1.0, 40, 58)
    big.outline(INK)
    sprites["ui.gramophone"] = (big.img, 42, 79)
    for name in TABS:
        sprites["ui.tab." + name] = (tab(name).img, 0, 0)
    for t in range(4):
        sprites["ui.medal.%d" % t] = (medal(t).img, 0, 0)
    for i in range(3):
        sprites["ui.stamp.%d" % i] = (stamp(i).img, 0, 0)
    sprites["ui.postmark"] = (postmark().img, 0, 0)
    sprites["ui.postcard"] = (postcard().img, 0, 0)
    for k in TROPHIES:
        sprites["trophy." + k] = (trophy(k).img, 6, 13)
        sprites["trophy.%s.big" % k] = (trophies.big(k).img, trophies.W // 2, trophies.H)
    for i in range(3):
        img = zed(i).img
        sprites["fx.zed.%d" % i] = (img, img.size[0] // 2, img.size[1] // 2)
    for i in range(2):
        sprites["fx.firefly.%d" % i] = (firefly(i).img, 4, 4)
        img = heart(i).img
        sprites["fx.heart.%d" % i] = (img, img.size[0] // 2, img.size[1] // 2)


def preview(path):
    from PIL import Image
    items = []
    made = props_made()
    for name, (p, ox, oy) in made.items():
        if name != "home_wall":
            items.append((name, p.img))
    for name, fn in props_animated().items():
        for f in range(3 if name == "hearth" else 2):
            items.append((name + str(f), fn(f)[0].img))
    sheet = Image.new("RGBA", (460, 420), (86, 120, 84, 255))
    x = y = 2
    row = 0
    for name, img in items:
        if x + img.size[0] + 2 > sheet.size[0]:
            x = 2
            y += row + 3
            row = 0
        sheet.alpha_composite(img, (x, y))
        x += img.size[0] + 3
        row = max(row, img.size[1])
    print("used height", y + row)
    sheet = sheet.crop((0, 0, sheet.size[0], min(sheet.size[1], y + row + 2)))
    sheet.resize((sheet.size[0] * 3, sheet.size[1] * 3), Image.NEAREST).save(path)
    small = Image.new("RGBA", (330, 110), (58, 46, 86, 255))
    x = 2
    for k in TROPHIES:
        small.alpha_composite(trophy(k).img, (x, 2))
        x += 16
    x = 2
    for k in TABS:
        small.alpha_composite(tab(k).img, (x, 20))
        x += 16
    for t in range(4):
        small.alpha_composite(medal(t).img, (x, 20))
        x += 16
    for i in range(3):
        small.alpha_composite(zed(i).img, (x, 20))
        x += 12
    for i in range(2):
        small.alpha_composite(firefly(i).img, (x, 20))
        x += 12
        small.alpha_composite(heart(i).img, (x, 20))
        x += 12
    x = 2
    for img in (stamp(0).img, stamp(1).img, stamp(2).img, postmark().img, postcard().img, home_bed("patch")[0].img, home_bed("wool")[0].img):
        small.alpha_composite(img, (x, 44))
        x += img.size[0] + 4
    small.resize((small.size[0] * 4, small.size[1] * 4), Image.NEAREST).save(path.replace(".png", "_small.png"))


if __name__ == "__main__":
    preview("/tmp/home_preview.png")
