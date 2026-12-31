"""What floats in the air of the isles: straw over the fields, letters over the storybook, feathers under the
cliffs. All of it is white or grey where the game dyes it.
"""
import math

from px import Pix, mix, rgba
import palette as P

W = P.WHITE
CHARTS = {
    # a bubble: a thin wall and one spot of light on it
    "bubble": ([".oo.", "oL.o", "o..o", ".oo."], {"o": rgba("ffffff", 150), "L": W}),
    "bubble_s": ([".o.", "o.o", ".o."], {"o": rgba("ffffff", 170)}),
    "feather.0": ([".....ww", "..wwwWs", ".wWWss.", "wss....", "s......"], {"w": W, "W": rgba("e6e2f0"), "s": rgba("b9b2cc")}),
    "feather.1": (["ww.....", "sWwww..", ".ssWWw.", "....ssw", "......s"], {"w": W, "W": rgba("e6e2f0"), "s": rgba("b9b2cc")}),
    "straw.0": (["....s", "..ww.", "sw..."], {"w": W, "s": rgba("d8d0c0")}),
    "straw.1": (["s....", ".www.", "....s"], {"w": W, "s": rgba("d8d0c0")}),
    "straw.2": (["swwws"], {"w": W, "s": rgba("d8d0c0")}),
    # letters that have come loose
    "letter.0": ([".ww.", "...w", ".www", "w..w", ".www"], {"w": W}),
    "letter.1": (["w...", "w...", "www.", "w..w", "www."], {"w": W}),
    "letter.2": ([".ww.", "w..w", "wwww", "w...", ".www"], {"w": W}),
    "letter.3": ([".w..", "www.", ".w..", ".w..", "..w."], {"w": W}),
    "letter.4": ([".www", "w...", ".ww.", "...w", "www."], {"w": W}),
    "letter.5": (["w..w", "w..w", ".www", "...w", ".ww."], {"w": W}),
    "ask": ([".ww.", "w..w", "...w", "..w.", "....", "..w."], {"w": W}),
    "dots": (["w.w.w"], {"w": W}),
    "bee.0": ([".a.a.", ".aaa.", "kyky.", "ykyk."], {"a": rgba("ffffff", 170), "k": rgba("4a2f1c"), "y": rgba("ffc83c")}),
    "bee.1": (["kyky.", "ykyk.", ".aaa."], {"a": rgba("ffffff", 130), "k": rgba("4a2f1c"), "y": rgba("ffc83c")}),
    "thread.0": (["..........www...", "......wwww...ww.", "...www.........w", "www............."], {"w": W}),
    "thread.1": (["www.............", "...wwww.........", ".......www....ww", "..........wwww.."], {"w": W}),
    # what is left of a lamplighter: a flame with nothing under it
    "wisp.0": (["..b..", "..b..", ".bcb.", ".cWc.", "bcWcb", ".ccc.", "..b.."],
               {"b": rgba("8fd4e8", 150), "c": rgba("bdf0f4", 210), "W": W}),
    "wisp.1": ([".b...", ".bb..", "..cb.", ".cWc.", "bcWcb", ".ccc.", "..b.."],
               {"b": rgba("8fd4e8", 150), "c": rgba("bdf0f4", 210), "W": W}),
    "twinkle.0": (["w"], {"w": W}),
    "twinkle.1": ([".s.", "sws", ".s."], {"w": W, "s": rgba("ffffff", 150)}),
    "twinkle.2": (["..s..", "..w..", "swWws", "..w..", "..s.."], {"W": W, "w": rgba("ffffff", 220), "s": rgba("ffffff", 110)}),
    "scrap.0": ([".ppp.", "pllpp", "ppppp", "pplp.", ".pp.."], {"p": rgba("f6ecd2"), "l": rgba("a8967a")}),
    "scrap.1": (["..pp.", ".ppp.", ".plp.", ".ppp.", "..p.."], {"p": rgba("e2d4b4"), "l": rgba("a8967a")}),
}


def chart(rows, colours):
    p = Pix(max(len(r) for r in rows), len(rows))
    for y, r in enumerate(rows):
        for x, c in enumerate(r):
            if c != ".":
                p.set(x, y, colours[c])
    return p


BEAM_W, BEAM_H = 128, 190


def beam(k):
    """Light that falls in from the upper right: brightest where it comes in, gone before it lands."""
    p = Pix(BEAM_W, BEAM_H)
    wide = (40, 22, 56)[k]
    lean = 0.34
    for y in range(BEAM_H):
        t = y / (BEAM_H - 1)
        # the shaft widens on its way down
        half = wide / 2 * (0.62 + 0.38 * t)
        mid = BEAM_W - wide / 2 - 6 - y * lean
        for x in range(BEAM_W):
            d = abs(x + 0.5 - mid) / half
            if d >= 1:
                continue
            edge = min(1, (1 - d) * 2.2)
            a = edge * min(1, t * 9) * (1 - t) ** 0.8
            # threads of dust in it
            a *= 0.78 + 0.22 * math.sin((x + y * lean) * (0.9 + 0.2 * k))
            step = int(a * 6 + (((x * 2 + y * 3) % 4) + 0.5) / 4)
            if step > 0:
                p.set(x, y, (255, 255, 255, min(255, 40 * step)))
    return p


def build(sprites):
    for name, (rows, colours) in CHARTS.items():
        p = chart(rows, colours)
        sprites["air." + name] = (p.img, p.w // 2, p.h // 2)
    for k in range(3):
        sprites["air.beam%d" % k] = (beam(k).img, 0, 0)
