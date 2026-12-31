"""A little isle for the card at the start of every chapter: the place it is about, cut out of the world like
a slice of cake, with the houses, trees and lamps from the maps standing on it.
"""
import math

from px import Pix, rgba, mix, hash2, smooth_noise
import aloft
import nighttold
import palette as P
from houses import ramp, tone
from painter import lit, put, halo

W, H = 176, 184
INK = P.INK

ROCK = ramp("1c142c", "2e2244", "46355e", "64507c", "8a749c")
WARM = ramp("241420", "3e2430", "5e3a40", "845a54", "ac8468")
DARK = ramp("0e0b1c", "1a152e", "2a2344", "3e345c", "564a78")
COLD = ramp("1e2a48", "324468", "50688e", "7c98b8", "b0cce0")
BURNT = ramp("180c14", "2e1418", "4a1e1c", "702c20", "a04426")
PALE = ramp("2a2838", "444256", "64627a", "8c8aa2", "b8b6c8")

GRASS = ramp("1e4434", "2c5c3a", "3f7c42", "5fa04a", "8cc458", "bce070")
WHEAT = ramp("6a4a24", "93692e", "bd8f3c", "dcb554", "f2d880", "fff0b0")
WOODS = ramp("16302a", "204434", "2f5e3a", "457c40", "659c4a", "94c05c")
SILK = ramp("2c2440", "403658", "5c5076", "807298", "aea2c0", "dcd4e6")
SLATE = ramp("2a2638", "3e384e", "585066", "787082", "a0969e", "c8c0c0")
MARSH = ramp("14302e", "1e443a", "2e5e44", "467c50", "6a9c5e", "9cc078")
ASH = ramp("22161e", "382228", "543434", "7a4c44", "a06c58", "c89478")
TOMB = ramp("24222e", "383644", "54525e", "787680", "a09e9e", "c8c6bc")
STARS = ramp("1c1840", "2c2660", "443a86", "6456ae", "9080d0", "c4b8f0")
VOID = ramp("1a1030", "2c1c4a", "46306c", "6a4a94", "9874bc", "c8a8e0")
STILL = ramp("6a4038", "94604a", "bc845c", "dcac74", "f2d094", "fff0c4")
NIGHT = ramp("0e1230", "181e46", "262e60", "3a4480", "5864a4", "8c98cc")
PLUM = ramp("241636", "382250", "543470", "785094", "a478b8", "d0a8d8")
PAPER = ramp("8a7458", "ac946e", "ccb48c", "e4d0a8", "f4e6c6", "fffaea")
SAND = ramp("4a4a78", "6a6a94", "9290ac", "bcb4bc", "e0d4c8", "fbf0dc")
SNOW = ramp("6a84b0", "90a8cc", "b8cce4", "dce8f4", "f2f8ff", "ffffff")
CLIFF = ramp("5a4a64", "7c6880", "a48c98", "c8b0a8", "e6d0b8", "fbeccc")


def slab(p, cx, cy, w, top, rock, seed, deep=0.36, lit_below=None):
    """The land itself: flat on top, seen a little from above, with ribs of rock hanging down under a lip of turf."""
    rx, ry = w / 2.0, w * 0.15
    x0, x1 = int(cx - rx), int(cx + rx)

    def edges(x):
        t = max(-0.9999, min(0.9999, (x + 0.5 - cx) / rx))
        side = math.sqrt(1 - t * t)
        ragged = (smooth_noise(x, 3, 5, seed) - 0.5) * 3.4 + (smooth_noise(x, 9, 2, seed) - 0.5) * 1.6
        return cy - ry * side + ragged * 0.3, cy + ry * side + ragged * 0.55, t

    aloft.ribs(p, x0 + 1, x1 - 1, lambda x: int(edges(x)[1]), w * deep, rock, seed, wide=10.5, rim=lit_below, much=0.62, lobes=3.0)
    for x in range(x0, x1 + 1):
        back, front, t = edges(x)
        for y in range(int(back), int(front) + 1):
            down = (y - cy) / ry
            # the ground in a few clear patches, lighter to the left and at the back
            k = 3.15 - t * 0.45 - down * 0.4
            n = smooth_noise(x, y * 2.0, 7.5, seed + 3) * 0.7 + smooth_noise(x, y * 2.0, 3.0, seed + 11) * 0.3
            k += 0.55 if n > 0.6 else -0.5 if n < 0.38 else 0
            if hash2(x, y, seed) > 0.93:
                k += 0.5 if hash2(y, x, seed) > 0.5 else -0.5
            if y == int(back):
                k += 0.8
            elif y >= int(front) - 1:
                k += 0.35
            p.set(x, y, aloft.step(top, k))
    aloft.drape(p, x0 + 1, x1 - 1, lambda x: int(edges(x)[1]) + 1, top, seed, long=5, shade=rock[0])
    p.outline(mix(rock[0], INK, 0.5))


def tufts(p, cx, cy, w, colours, seed, n=26):
    for i in range(n):
        a = hash2(i, 1, seed) * math.tau
        r = math.sqrt(hash2(i, 2, seed)) * 0.92
        x, y = int(cx + math.cos(a) * r * w / 2), int(cy + math.sin(a) * r * w * 0.15)
        if p.get(x, y)[3]:
            p.set(x, y, colours[1])
            p.set(x, y - 1, colours[2])
            p.set(x + 1, y, colours[0])


def road(p, cx, cy, w, colours, bend=0.0, wide=7):
    """A path from the front of the isle to the middle of it."""
    ry = w * 0.15
    for i in range(int(ry) + 3):
        y = int(cy + ry + 1 - i)
        t = i / ry
        x0 = cx + math.sin(t * 2.2) * bend * 10
        half = wide * (1 - t * 0.45)
        for x in range(int(x0 - half), int(x0 + half) + 1):
            if p.get(x, y)[3]:
                p.set(x, y, tone(colours, 2.1 + (hash2(x // 2, y, 3) - 0.5) * 1.8))


def pool(p, x0, y0, rx, ry, colours, edge):
    for y in range(int(y0 - ry) - 1, int(y0 + ry) + 2):
        for x in range(int(x0 - rx) - 1, int(x0 + rx) + 2):
            d = ((x + 0.5 - x0) / rx) ** 2 + ((y + 0.5 - y0) / ry) ** 2
            if d < 1:
                k = 2.4 - (y - y0) / ry * 0.7 + (0.9 if hash2(x // 4, y, 6) > 0.8 else 0)
                p.set(x, y, tone(colours, k) if d < 0.82 or y > y0 else edge)


def small(img, k):
    from PIL import Image
    return img.resize((max(1, round(img.size[0] * k)), max(1, round(img.size[1] * k))), Image.NEAREST)


# --- the places ------------------------------------------------------------------------------------------
# (ground, rock, what stands on it: name, x from the middle, y from the middle; a < in front puts it behind the isle)

CARDS = {
    "prologue": (GRASS, ROCK, [("p.hearth_house", 4, -7), ("p.tree_oak", -44, -5), ("p.well", 42, 2), ("p.lamp", -20, 8), ("p.beehive", 58, 3), ("p.flowers_a", -36, 10), ("p.flowers_b", 26, 14)]),
    "chapter_i": (GRASS, ROCK, [("p.house_town", -36, -7), ("p.great_lantern", 12, 0), ("p.house_shop", 46, -5), ("p.lamp", -4, 13), ("p.notice_board", 34, 12), ("p.tree_birch", -62, 2)]),
    "chapter_ii": (WHEAT, WARM, [("p.windmill", -26, -8), ("p.barn", 36, -6), ("p.scarecrow", 2, 9)] + [("p.wheat", x, y) for (x, y) in ((-58, 0), (-50, 5), (-42, 10), (-32, 13), (-20, 15), (18, 16), (28, 13), (38, 12), (48, 9), (57, 5), (-10, 17))]),
    "chapter_iii": (WOODS, ROCK, [("p.tree_grandmother", 0, 2), ("p.tree_pine", -56, 1), ("p.tree_mossy", 56, 0), ("p.mushroom_big", -34, 13), ("p.mushroom_s", 34, 14), ("p.stump", 46, 11), ("p.fern", -46, 10)]),
    "chapter_iv": (SILK, ROCK, [("p.silk_hut", 0, -4), ("p.tree_dead", -44, -2), ("p.tree_dead", 48, 1), ("p.cocoon", -26, 9), ("p.cocoon", 28, 11), ("p.web", -56, 9), ("p.web", 58, 9), ("p.bush_thorn", 8, 16)]),
    "chapter_v": (SLATE, WARM, [("p.dwarf_house", -40, -5), ("p.forge", 6, -4), ("p.support_beam", 48, -3), ("p.anvil", 10, 12), ("p.mine_cart", 40, 13), ("p.ore_rock", -30, 14), ("p.lamp", -10, 9)]),
    "chapter_vi": (MARSH, ROCK, [("p.stilt_house", -30, -4), ("p.tree_willow", 34, -6), ("p.mangrove", 58, 2), ("p.frog_statue", 36, 13), ("p.cattail", -58, 7), ("p.cattail", 6, 16), ("p.mooring_post", -2, 9)]),
    "chapter_vii": (ASH, BURNT, [("p.ash_hall", -32, -6), ("p.brazier", 14, 2), ("p.tent_red", 46, 0), ("p.basalt", 62, 5), ("p.lava_rock", 32, 14), ("p.banner", 28, -8), ("p.brazier", -8, 13)]),
    "chapter_viii": (TOMB, PALE, [("p.crypt_gate", 0, -6), ("p.pillar", -42, -2), ("p.pillar_broken", 42, -1), ("p.gravestone", -56, 6), ("p.sarcophagus", 30, 12), ("p.candles", -22, 12), ("p.candles", 10, 15), ("p.tree_dead", 60, 1)]),
    "chapter_ix": (STARS, DARK, [("p.end_pillar", -40, -4), ("p.tree_star", 40, -4), ("p.obelisk", 6, -2), ("p.crystal_violet", -22, 9), ("p.end_pillar", 60, 3), ("p.crystal_violet", 26, 14), ("p.tent_red", -8, 14)]),
    "chapter_x": (VOID, DARK, [("p.mirror_house", 0, -5), ("p.rift_tear", -40, -2), ("p.tree_mirror", 48, -1), ("p.rift_tear", 34, 14), ("p.clock_shard", -26, 13), ("p.tree_mirror", -58, 4), ("p.minute_shard", 8, 17)]),
    "chapter_xi": (STILL, WARM, [("p.still_gate", 0, -5), ("p.pillar", -52, 1), ("p.pillar_broken", 52, 1), ("p.still_statue", -26, 10), ("p.tree_still", 38, 9), ("p.clock_shard", 8, 16)]),
    "epilogue": (GRASS, ROCK, [("p.hearth_house", -10, -7), ("p.tree_fruit", 42, -4), ("p.tea_table", 18, 12), ("p.lamp", -46, 3), ("p.beehive", 60, 4), ("p.flowers_a", -30, 13), ("p.flowers_c", 50, 12)]),
    "chapter_xii": (NIGHT, DARK, [("p.hour_gate_1", 0, -5), ("p.star_post", -38, 0), ("p.star_post_lit", 38, 0), ("p.night_tree", -58, -1), ("p.star_post_lit", 60, 4), ("p.pillar_broken", -20, 12)]),
    "chapter_xiii": (PLUM, DARK, [("p.long_table", 0, 6), ("p.night_tree", -46, -5), ("p.night_tree", 44, -7), ("p.soup_pot", 30, 13), ("p.table_chair", -22, 15), ("p.table_chair", -2, 17), ("p.lamp_hang", 14, -6), ("p.lamp_hang", -20, -8), ("p.flowers_c", 58, 6)]),
    "chapter_xiv": (PAPER, WARM, [("p.giant_book", -4, 4), ("p.ink_tree", 40, -4), ("p.ink_tree", -46, -4), ("p.rocking_chair", 28, 13), ("p.lighthouse_small", 60, 3), ("p.lost_page", -30, 13), ("p.lantern_ground", 12, 16)]),
    "chapter_xv": (SAND, DARK, [("mini.whale", 4, 8), ("p.dream_coral", -56, 5), ("p.dream_coral", 62, 7), ("p.dream_bubble", -46, -14), ("p.dream_bubble", 22, -30), ("p.lily", -34, 14), ("p.rock_s", 40, 17)]),
    "chapter_xvi": (WOODS, DARK, [("p.owl_tree", -22, -3), ("p.tree_pine", 20, -8), ("p.tree_pine", 40, -4), ("p.tree_pine", -52, 1), ("p.campfire", 12, 11), ("p.tent_red", 50, 9), ("p.mushroom_glow", -40, 14), ("p.hunter_a", -8, 14), ("p.hunter_b", 30, 15)]),
    "chapter_xvii": (PLUM, DARK, [("p.auction_stage", 0, -5), ("p.stall_masks", -47, 2), ("p.stall_hours", 49, 2), ("p.lantern_ground", -22, 12), ("p.lantern_ground", 24, 13), ("p.crate", 60, 9), ("p.balloons", -62, 3)]),
    "chapter_xviii": (NIGHT, DARK, [("<p.gulf_fang", -46, 5), ("<p.gulf_fang", 50, 5), ("p.lantern_lost", 0, 10), ("p.gulf_tooth", -18, -6), ("p.rock_l", 26, 10), ("p.gulf_tooth", 22, -8)]),
    "chapter_xix": (SLATE, WARM, [("p.mill_wheel", -8, -3), ("p.dawn_oven", 32, 2), ("p.mist_loom", -46, 3), ("p.dew_press", 58, 4), ("p.sack_pile", 8, 14), ("p.crate", -24, 13)]),
    "chapter_xx": (MARSH, DARK, [("p.crooked_house", 0, -5), ("p.worry_tree", -46, -1), ("p.worry_tree", 48, 0), ("p.fence_h", -28, 13), ("p.fence_h", -12, 13), ("p.broken_clock", 26, 13), ("p.tree_dead", 62, 4)]),
    "chapter_xxi": (SNOW, COLD, [("p.snow_house", -8, -5), ("p.tree_snow", 42, -5), ("p.ice_spike", -48, 1), ("p.ice_window", 24, 11), ("p.tree_snow", 60, 2), ("p.frost_fern", -24, 13), ("p.frozen_star", 6, 16)]),
    "chapter_xxii": (CLIFF, PALE, [("p.podium", 0, 6), ("p.choir_row_a", -35, 0), ("p.choir_row_b", 35, 0), ("p.note_stone_lit", -20, 13), ("p.note_stone", 22, 14), ("p.nest", 48, 9), ("p.tree_birch", -56, 1), ("p.tree_birch", 60, 0), ("p.bird_perch", -4, -11)]),
    "chapter_xxiii": (CLIFF, PALE, [("mini.gate", 0, -3), ("p.sun_obelisk", -50, 2), ("p.sun_obelisk", 50, 2), ("p.cloud_puff", -26, 13), ("p.cloud_puff", 28, 14), ("p.rock_s", 8, 16)]),
    "the_sixteenth_isle": (GRASS, ROCK, [("p.hive_house_a.grey", -30, -6), ("p.hive_house_b.grey", 32, -5), ("p.lantern_cold", 2, 4), ("p.washing_line.grey", -34, 13), ("p.hive_row.grey", 40, 14)]),
}
GLOWS = {"p.great_lantern": (0, -52, 34), "p.lamp": (0, -31, 13), "p.lamp_hang": (0, -30, 13), "p.star_post_lit": (0, -30, 14), "p.brazier": (0, -20, 14), "p.campfire": (0, -8, 18),
         "p.lantern_ground": (0, -6, 12), "p.lantern_lost": (0, -6, 26), "p.forge": (0, -12, 20), "p.dawn_oven": (0, -10, 18), "p.hearth_house": (0, -14, 20), "p.candles": (0, -6, 9),
         "p.mushroom_glow": (0, -8, 13), "p.note_stone_lit": (0, -10, 13), "p.dream_bubble": (0, -12, 12)}
AT_NIGHT = ("chapter_xii", "chapter_xiii", "chapter_xv", "chapter_xvi", "chapter_xvii", "chapter_xviii", "chapter_xx", "chapter_ix", "chapter_x")


def grey(img):
    out = img.copy()
    q = out.load()
    for y in range(out.size[1]):
        for x in range(out.size[0]):
            r, g, b, a = q[x, y]
            if a:
                k = int(r * 0.3 + g * 0.59 + b * 0.11)
                q[x, y] = (k, k, min(255, k + 6), a)
    return out


def card(name, S):
    ground, rock, things = CARDS[name]
    p = Pix(W, H)
    cx, cy, w = W / 2.0, 108, 152
    seed = sum(map(ord, name)) % 97
    minis = {"mini.whale": nighttold.small_whale(), "mini.gate": nighttold.small_gate()} if any(t[0].startswith("mini.") for t in things) else {}
    S = {**S, **{k: (v[0].img, v[1], v[2]) for k, v in minis.items()}}
    for (what, dx, dy) in things:
        if what[0] == "<":
            put(p, lit(S[what[1:]][0], rgba("16122e"), 0.24, keep=205) if name in AT_NIGHT else S[what[1:]][0], cx + dx, cy + dy)
    things = [t for t in things if t[0][0] != "<"]
    slab(p, cx, cy, w, ground, rock, seed, lit_below=P.EMBER[4] if name == "chapter_vii" else None)
    if name in ("chapter_vi",):
        pool(p, cx + 6, cy + 9, 36, 8, P.WATER, ground[5])
    if name in ("prologue", "chapter_i", "epilogue", "chapter_iv", "chapter_x"):
        road(p, cx, cy, w, ramp("7a5a40", "9c7850", "c09a66", "dcbc84") if name != "chapter_iv" and name != "chapter_x" else ground[2:6], 0.5 if name != "chapter_i" else 0)
    if ground in (GRASS, WOODS, MARSH):
        tufts(p, cx, cy, w, ground[1:4], seed)
    if name == "chapter_xv":
        pool(p, cx + 4, cy + 5, 60, 13, ramp("1c1a4c", "2a2a6a", "3a4088", "5460a8", "8a90cc"), ground[4])
    dim = name in AT_NIGHT
    for (what, dx, dy) in sorted(things, key=lambda t: t[2]):
        if what not in S:
            print("  no such prop for a card:", name, what)
            continue
        img = S[what][0]
        if what == "p.tree_grandmother":
            img = small(img, 0.74)
        if dim:
            img = lit(img, rgba("16122e"), 0.24, keep=205)
        x, y = cx + dx, cy + dy
        # its shadow, longer on the right
        half = min(img.size[0] * 0.44, 34)
        if what != "mini.whale":
            for xx in range(int(x - half), int(x + half * 1.25) + 2):
                for yy in range(int(y) - 3, int(y) + 3):
                    e = ((xx + 0.5 - x - half * 0.12) / (half * 1.12)) ** 2 + ((yy + 0.5 - y + 0.4) / 2.6) ** 2
                    c = p.get(xx, yy)
                    if e < 1 and c[3]:
                        p.set(xx, yy, mix(c, INK, 0.34 if e < 0.55 else 0.2))
        put(p, img, x, y)
    for (what, dx, dy) in things:
        if what in GLOWS:
            gx, gy, r = GLOWS[what]
            halo(p, cx + dx + gx, cy + dy + gy, r, r * 0.85, {"p.dream_bubble": P.VIOLET[4], "p.mushroom_glow": P.TEAL[4]}.get(what, P.LANTERN[3]), 0.4 if dim else 0.24)
    if name == "the_sixteenth_isle":
        p.img = grey(p.img)
        p.p = p.img.load()
    return p


def build(sprites):
    for name in CARDS:
        img = card(name, sprites).img
        box = img.getbbox()
        img = img.crop(box)
        sprites["card." + name] = (img, 0, 0)
