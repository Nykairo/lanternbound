"""Item icons, interface bits, effects and projectiles."""
import math

from PIL import Image

from px import Pix, rgba, darker, hash2
import palette as P
import sheets
import signs
import sparks

INK = P.INK
W = rgba("ffffff")


def done(p, outline=True):
    if outline:
        p.outline(INK)
    return p


def blob(p, cx, cy, rx, ry, ramp):
    n = len(ramp)
    for y in range(int(cy - ry - 1), int(cy + ry + 2)):
        for x in range(int(cx - rx - 1), int(cx + rx + 2)):
            dx = (x + 0.5 - cx) / max(rx, 0.1)
            dy = (y + 0.5 - cy) / max(ry, 0.1)
            d = dx * dx + dy * dy
            if d <= 1:
                light = 0.62 - dx * 0.3 - dy * 0.4 - (0.2 if d > 0.7 else 0)
                p.set(x, y, ramp[int(max(0, min(n - 1, light * n)))])


# --- items ------------------------------------------------------------------------------

WEAPONS = {
    "twig_sword": (P.WOOD, P.WOOD[1], None, 9), "copper_blade": ([rgba("6a3a20"), rgba("a05a30"), rgba("d0884a"), rgba("f0b070")], P.WOOD[1], None, 10),
    "lamplighter_blade": (P.STONE, P.GOLD[2], P.LANTERN[5], 11), "thornedge": (P.LEAF, P.WOOD[1], P.RED[4], 11),
    "silkfang": (P.SILK, P.VIOLET[2], P.VIOLET[5], 11), "anvil_cleaver": (P.STONE, P.WOOD[1], None, 10),
    "tidecutter": (P.WATER, P.STONE[2], P.WATER[5], 12), "ember_brand": (P.EMBER, P.STONE[1], P.LANTERN[5], 12),
    "bonewarden": (P.BONE, P.STONE[1], P.TEAL[5], 12), "starsplitter": (P.VIOLET, P.GOLD[2], W, 13),
    "seamblade": (P.TEAL, P.VIOLET[1], P.TEAL[5], 13), "dawnbringer": (P.GOLD, P.LANTERN[1], W, 13),
}
ARMORS = {
    "traveler_coat": P.WOOD, "padded_vest": P.SAND, "glimmerweave": P.VIOLET, "bark_mail": P.MOSS, "silk_guard": P.SILK,
    "dwarven_plate": P.STONE, "mire_scales": P.LEAF, "ash_plate": [rgba("1c1618"), rgba("2a2226"), rgba("3a3034"), rgba("4c4044"), rgba("625458")],
    "bone_mail": P.BONE, "starcloak": P.VOID, "seam_mantle": P.TEAL, "dawnmantle": P.GOLD,
}


def sword(spec):
    ramp, hilt, gem, length = spec
    p = Pix(16, 16)
    for i in range(length):
        x = 3 + i
        y = 12 - i
        p.set(x, y, ramp[-1] if len(ramp) > 3 else ramp[2])
        p.set(x + 1, y, ramp[2])
        p.set(x, y - 1 + 1, ramp[-1])
    p.line(1, 11, 5, 15, hilt)
    p.line(2, 14, 4, 12, P.GOLD[3])
    p.set(1, 15, hilt)
    if gem:
        p.set(3, 13, gem)
    return done(p)


def armour(ramp):
    p = Pix(16, 16)
    for y in range(3, 15):
        hw = 5 if y > 5 else 6
        for x in range(8 - hw, 8 + hw):
            p.set(x, y, ramp[1] if x < 6 else ramp[3] if x > 10 else ramp[2])
    p.rect(1, 3, 3, 5, ramp[2])
    p.rect(12, 3, 3, 5, ramp[3])
    p.line(6, 3, 8, 6, INK)
    p.line(10, 3, 8, 6, INK)
    p.vline(8, 7, 14, darker(ramp[1], 0.2))
    return done(p)


def charm(cid):
    p = Pix(16, 16)
    if cid == "lantern_charm":
        p.rect(5, 4, 6, 9, P.LANTERN[1])
        p.rect(6, 5, 4, 7, P.LANTERN[5])
        p.hline(4, 11, 3, INK)
        p.set(7, 1, INK)
        p.set(8, 2, INK)
    elif cid == "clover_charm":
        for (x, y) in ((5, 5), (10, 5), (5, 10), (10, 10)):
            blob(p, x, y, 3, 3, P.GRASS[2:])
        p.line(8, 9, 12, 15, P.GRASS[1])
    elif cid in ("swift_feather", "phoenix_feather"):
        ramp = P.ICE if cid == "swift_feather" else P.EMBER
        for i in range(11):
            p.hline(3 + i - 2, 3 + i + 1, 13 - i, ramp[2 + (i % 2)])
        p.line(2, 14, 13, 2, ramp[-1])
    elif cid == "heart_locket":
        blob(p, 6, 8, 3, 3, P.RED)
        blob(p, 10, 8, 3, 3, P.RED)
        for y in range(8, 14):
            p.hline(3 + (y - 8), 13 - (y - 8), y, P.RED[3])
        p.line(4, 1, 8, 5, P.GOLD[3])
        p.line(12, 1, 8, 5, P.GOLD[3])
    elif cid == "whetstone":
        p.rect(2, 6, 12, 5, P.STONE[3])
        p.hline(2, 13, 6, P.STONE[4])
        p.hline(2, 13, 10, P.STONE[1])
    elif cid == "turtle_shell":
        blob(p, 8, 9, 6, 5, P.GRASS[1:])
        for (x, y) in ((6, 8), (10, 8), (8, 11)):
            p.set(x, y, P.GRASS[1])
    elif cid == "ember_stone":
        blob(p, 8, 8, 5, 5, P.EMBER)
        p.set(6, 6, P.LANTERN[5])
    elif cid == "moss_amulet":
        p.line(3, 2, 8, 7, P.WOOD[2])
        p.line(13, 2, 8, 7, P.WOOD[2])
        blob(p, 8, 10, 4, 4, P.MOSS)
    elif cid == "magnet_ring":
        for a in range(24):
            ang = a * math.pi / 12
            if math.sin(ang) < 0.7:
                p.set(int(8 + math.cos(ang) * 5), int(8 + math.sin(ang) * 5), P.RED[3] if math.cos(ang) < 0 else P.STONE[4])
    elif cid == "fortune_coin":
        blob(p, 8, 8, 6, 6, P.GOLD)
        p.vline(8, 5, 11, P.GOLD[1])
    elif cid == "echo_bell":
        for y in range(3, 12):
            hw = 2 + (y - 3) // 2
            p.hline(8 - hw, 8 + hw, y, P.GOLD[2] if y % 3 else P.GOLD[3])
        p.rect(7, 12, 2, 2, P.GOLD[1])
    elif cid == "vigil_ember":
        for r, c in ((6, rgba("ffe07a", 90)), (4, P.LANTERN[4]), (2, W)):
            p.ellipse(8, 8, r, r, c)
        return p
    else:
        raise KeyError(cid)
    return done(p)


def consumable(cid):
    p = Pix(16, 16)
    if cid == "honey_bread":
        blob(p, 8, 9, 6, 4, P.SAND)
        p.hline(4, 11, 7, P.GOLD[3])
        p.set(6, 8, P.EARTH[3])
        p.set(10, 8, P.EARTH[3])
    elif cid == "hearty_stew":
        p.ellipse(8, 9, 6, 3, P.EMBER[3])
        for y in range(9, 14):
            hw = 6 - (y - 9)
            p.hline(8 - hw, 8 + hw, y, P.WOOD[2])
        p.set(6, 6, W)
        p.set(9, 5, W)
    elif cid == "phoenix_feather":
        return charm("phoenix_feather")
    elif cid == "swiftleaf":
        blob(p, 8, 8, 3, 6, P.GRASS[1:])
        p.line(8, 3, 8, 15, P.GRASS[1])
    else:
        liquid = {"lantern_oil": P.LANTERN, "ember_tonic": P.RED, "iron_draught": P.STONE}[cid]
        blob(p, 8, 10, 5, 4.5, liquid)
        p.rect(6, 2, 4, 5, P.SILK[3])
        p.rect(6, 1, 4, 2, P.WOOD[2])
        p.set(6, 8, W)
    return done(p)


def material(mid):
    p = Pix(16, 16)
    if mid in ("moon_silk", "spider_silk", "seam_thread", "matron_thread"):
        col = {"moon_silk": P.ICE, "spider_silk": P.SILK, "seam_thread": P.VIOLET, "matron_thread": P.GOLD}[mid]
        p.rect(4, 3, 8, 10, P.WOOD[2])
        for y in range(4, 12):
            p.hline(4, 11, y, col[2] if y % 2 else col[3])
        p.rect(3, 2, 10, 2, P.WOOD[3])
        p.rect(3, 12, 10, 2, P.WOOD[3])
    elif mid == "wisp_dust":
        for i in range(9):
            x = 4 + int(hash2(i, 1, 1) * 8)
            y = 7 + int(hash2(i, 2, 2) * 6)
            p.set(x, y, P.CRYSTAL[3 + i % 2])
        p.set(8, 5, W)
    elif mid == "straw_twine":
        for i in range(4):
            p.ellipse(8, 9, 6 - i, 4 - i * 0.7, P.SAND[1 + i])
    elif mid == "bark_chip":
        blob(p, 8, 8, 5, 4, P.WOOD)
        p.line(5, 7, 11, 9, P.WOOD[0])
    elif mid == "ore_chunk":
        blob(p, 8, 9, 5, 4, P.STONE)
        p.set(7, 8, P.GOLD[3])
        p.set(10, 9, P.GOLD[4])
    elif mid in ("prism_shard", "star_glass", "frost_crystal", "rim_shard"):
        ramp = {"prism_shard": P.CRYSTAL, "star_glass": P.VIOLET, "frost_crystal": P.ICE, "rim_shard": P.SILK}[mid]
        for y in range(2, 15):
            hw = min(y - 2, 14 - y) // 2
            p.hline(8 - hw, 8 + hw, y, ramp[2] if y > 8 else ramp[3])
        p.vline(8, 3, 13, ramp[-1])
    elif mid == "mire_scale":
        blob(p, 8, 8, 5, 5, P.LEAF)
        p.line(5, 9, 8, 5, P.LEAF[-1])
    elif mid == "ember_core":
        for r, c in ((5, P.EMBER[2]), (3.5, P.EMBER[4]), (1.5, P.LANTERN[5])):
            p.ellipse(8, 8, r, r, c)
    elif mid == "old_bone":
        p.line(3, 12, 12, 3, P.BONE[4])
        p.line(4, 12, 13, 3, P.BONE[3])
        for (x, y) in ((2, 11), (3, 13), (12, 2), (14, 4)):
            p.set(x, y, P.BONE[4])
    elif mid == "memory_seed":
        blob(p, 8, 9, 4, 5, P.WOOD)
        p.line(8, 4, 11, 1, P.GRASS[4])
        p.set(7, 8, P.LANTERN[5])
    elif mid == "forge_key":
        p.ellipse(5, 6, 3, 3, P.GOLD[3])
        p.ellipse(5, 6, 1.4, 1.4, (0, 0, 0, 0))
        p.line(7, 8, 13, 14, P.GOLD[3])
        p.line(11, 12, 13, 10, P.GOLD[3])
    elif mid == "drowned_chime":
        for y in range(4, 12):
            hw = 1 + (y - 4) // 2
            p.hline(8 - hw, 8 + hw, y, P.GRASS[2] if y % 2 else P.GRASS[3])
        p.line(7, 12, 9, 14, P.GRASS[1])
    elif mid == "ember_accord":
        p.rect(3, 4, 10, 9, P.BONE[4])
        p.vline(3, 4, 12, P.BONE[2])
        p.vline(12, 4, 12, P.BONE[2])
        p.set(8, 7, P.EMBER[4])
        p.set(8, 8, P.LANTERN[5])
        p.set(7, 9, P.EMBER[3])
    elif mid == "warden_sigil":
        blob(p, 8, 8, 6, 6, P.STONE)
        p.set(8, 6, P.LANTERN[5])
        p.vline(8, 7, 11, P.BONE[4])
    elif mid == "vigil_journal":
        p.rect(3, 3, 10, 11, P.RED[2])
        p.rect(4, 4, 8, 9, P.RED[3])
        p.vline(12, 3, 13, P.BONE[4])
        p.set(8, 7, P.GOLD[4])
    elif mid == "seam_needle":
        p.line(3, 13, 13, 3, P.STILL[4])
        p.set(12, 4, INK)
        p.line(12, 2, 15, 6, P.TEAL[4])
    elif mid == "echo_crate":
        p.rect(2, 4, 12, 10, P.WOOD[3])
        p.rect(2, 4, 12, 3, P.WOOD[4])
        p.rect(6, 7, 4, 4, P.LANTERN[4])
        p.set(7, 8, W)
    else:
        raise KeyError(mid)
    return done(p)


def items(sprites, table):
    import home
    import isles
    import nightitems
    import sagaitems
    for iid, (kind, effect) in table.items():
        night = home.icon(iid) or isles.icon(iid, kind) or sagaitems.icon(iid)
        if night is None:
            night = nightitems.icon(iid, kind)
        if night is not None:
            img = night
        elif kind == "WEAPON":
            img = sword(WEAPONS[iid])
        elif kind == "ARMOR":
            img = armour(ARMORS[iid])
        elif kind == "CHARM":
            img = charm(iid)
        elif kind == "CONSUMABLE":
            img = consumable(iid)
        else:
            img = material(iid)
        sprites["i." + iid] = (img.img, 8, 8)


# --- interface ------------------------------------------------------------------------------

def corners(sprites):
    for light in (False, True):
        base = "ui.corner_light" if light else "ui.corner"
        p = Pix(6, 6)
        c1 = P.WOOD[4] if light else P.GOLD[3]
        c2 = P.WOOD[2] if light else P.GOLD[1]
        p.hline(0, 4, 0, c1)
        p.vline(0, 0, 4, c1)
        p.set(1, 1, c2)
        p.set(2, 1, c1)
        p.set(1, 2, c1)
        sprites[base] = (p.img, 0, 0)
        sprites[base + ".tr"] = (p.img.transpose(Image.FLIP_LEFT_RIGHT), 0, 0)
        sprites[base + ".bl"] = (p.img.transpose(Image.FLIP_TOP_BOTTOM), 0, 0)
        sprites[base + ".br"] = (p.img.transpose(Image.ROTATE_180), 0, 0)
        # a bracket with a curl and a stud for the big frames; every corner is lit from the same side
        rows = ("..ooooooooo..",
                ".oGGGGGGGGho.",
                "oGHHHHHHHhgo.",
                "oGHgggggggo..",
                "oGHgooooo....",
                "oGHgooHgo....",
                "oGHgoHGho....",
                "oGHgoghgo....",
                "oGHgo.oo.....",
                "oGHgo........",
                "ohhgo........",
                ".ogo.........",
                "..o..........")
        r = P.WOOD if light else P.GOLD
        for (end, turn) in (("", None), (".tr", Image.FLIP_LEFT_RIGHT), (".bl", Image.FLIP_TOP_BOTTOM), (".br", Image.ROTATE_180)):
            # the light doesn't turn with the bracket
            look = {"o": rgba("2a1a14") if light else INK, "G": r[4], "H": r[3], "h": r[2], "g": r[1]}
            if end in (".tr", ".br"):
                look.update(G=r[3], H=r[3], h=r[2])
            if end == ".br":
                look.update(G=r[2], H=r[2], h=r[1], g=r[1])
            big = Pix(13, 13)
            big.grid(rows, look)
            sprites[base + "_big" + end] = (big.img if turn is None else big.img.transpose(turn), 0, 0)


SLOTS = {
    # frame: dark, middle, light; then what the inside goes through from top to bottom
    "off": (("1a1430", "2c2444", "3c3258"), ("16111f", "191323", "1c1628")),
    "on": (("2e2350", "5a4a86", "9482c0"), ("241a3c", "2e2347", "3a2c5a")),
    "ready": (("8c4a1a", "e09a30", "ffe07a"), ("2a1d40", "382a50", "4c3a66")),
    "bag": (("4a2c1c", "8a5a34", "c08a54"), ("231a2c", "2c2136", "382a42")),
}


def slots(sprites):
    """The little trays that skills and food lie in: a frame lit from the upper left, a groove, and a floor that gets lighter
    towards the bottom, as if something shone up from under it."""
    for name, (frame, floor) in SLOTS.items():
        dark, mid, light = (rgba(c) for c in frame)
        p = Pix(20, 20)
        p.rect(1, 0, 18, 20, INK)
        p.rect(0, 1, 20, 18, INK)
        p.rect(1, 1, 18, 18, mid)
        p.hline(2, 17, 1, light)
        p.vline(1, 2, 17, light)
        p.hline(2, 17, 18, dark)
        p.vline(18, 2, 17, dark)
        for (x, y, c) in ((1, 1, light), (18, 1, mid), (1, 18, mid), (18, 18, dark)):
            p.set(x, y, c)
        p.rect(2, 2, 16, 16, rgba("120d1c"))
        for y in range(3, 18):
            for x in range(3, 18):
                k = (y - 3) / 14.0 * 2.2 - (0.4 if x < 5 else 0)
                p.set(x, y, rgba(floor[max(0, min(2, int(k + 0.35)))]))
        # rivets in the corners of the better ones
        if name != "off":
            for (x, y) in ((2, 2), (17, 2), (2, 17), (17, 17)):
                p.set(x, y, light if x == 2 and y == 2 else mid)
        sprites["ui.slot." + name] = (p.img, 0, 0)


def cloths(sprites):
    """What frames are lined with: cloth with small stars worked into it, and paper with its fibres."""
    p = Pix(32, 32)
    for (x, y, a) in ((8, 8, 20), (24, 24, 20)):
        p.set(x, y, rgba("b8a4e4", a + 8))
        for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            p.set(x + dx, y + dy, rgba("b8a4e4", a - 6))
    for (x, y) in ((24, 8), (8, 24)):
        p.set(x, y, rgba("b8a4e4", 13))
    for i in range(32):
        for (x, y) in ((i, i), (i, 31 - i)):
            if i % 4 == 2:
                p.set(x, y, rgba("b8a4e4", 9))
    sprites["ui.cloth"] = (p.img, 0, 0)
    p = Pix(32, 32)
    for i in range(26):
        x, y = int(hash2(i, 1, 61) * 32), int(hash2(i, 2, 61) * 32)
        for k in range(1 + int(hash2(i, 3, 61) * 3)):
            p.set((x + k) % 32, y, rgba("8a6a40", 22) if i % 3 else rgba("ffffff", 40))
    sprites["ui.paper"] = (p.img, 0, 0)


def interface(sprites):
    slots(sprites)
    corners(sprites)
    cloths(sprites)
    p = Pix(7, 5)
    for y in range(4):
        p.hline(y, 6 - y, y, P.GOLD[4] if y < 2 else P.GOLD[3])
    sprites["ui.next"] = (done(p).img, 0, 0)
    for name, glyph, col in (("ui.marker_story", "!", P.GOLD), ("ui.marker_quest", "?", P.CRYSTAL), ("ui.mark", "!", P.GOLD)):
        p = Pix(9, 13)
        blob(p, 4.5, 5, 4, 5, col)
        p.vline(4, 2, 6, INK)
        p.set(4, 8, INK)
        if glyph == "?":
            p.vline(4, 2, 6, (0, 0, 0, 0))
            p.hline(3, 5, 2, INK)
            p.set(5, 3, INK)
            p.set(4, 4, INK)
            p.set(4, 5, INK)
        p.set(4, 11, col[2])
        p.set(4, 12, col[1])
        sprites[name] = (done(p).img, 4, 12)
    # somebody would like a word: a bubble with three dots in it
    p = Pix(13, 12)
    for y in range(1, 9):
        a = 1 if y in (1, 8) else 0
        p.hline(1 + a, 11 - a, y, P.PAPER[4] if hasattr(P, "PAPER") else rgba("fffaec"))
    for y in (8, 9, 10):
        p.hline(4, 12 - y + 2 - (y == 10), y, rgba("fffaec"))
    p.hline(2, 10, 8, rgba("d8ccb0"))
    for x in (3, 6, 9):
        p.set(x, 4, INK)
        p.set(x, 5, INK)
    sprites["ui.mark_tale"] = (done(p).img, 5, 11)
    # there is a letter: an envelope with its flap down and a drop of red wax on it
    p = Pix(15, 13)
    p.rect(1, 1, 13, 9, rgba("fffaec"))
    for i in range(6):
        p.set(2 + i, 1 + i, rgba("cbb88e"))
        p.set(12 - i, 1 + i, rgba("cbb88e"))
    p.hline(1, 13, 9, rgba("e2d4b0"))
    p.rect(6, 5, 3, 3, rgba("d23a4a"))
    p.set(6, 5, rgba("ff8a92"))
    for y in (10, 11):
        p.hline(4, 14 - y + 1, y, rgba("fffaec"))
    sprites["ui.marker_post"] = (done(p).img, 7, 12)
    p = Pix(8, 8)
    p.rect(0, 0, 8, 8, rgba("ff00ff"))
    p.rect(0, 0, 4, 4, INK)
    p.rect(4, 4, 4, 4, INK)
    sprites["ui.missing"] = (p.img, 0, 0)
    icons = {}
    p = Pix(12, 12)
    p.rect(2, 2, 8, 8, rgba("ffffff", 30))
    icons["empty"] = p
    import isles
    isles.ui_icons(icons)
    for name, pix in icons.items():
        sprites["ui.icon." + name] = (pix.img, 0, 0)
    signs.build(sprites)
    sheets.build(sprites)


def radial(size, inner_alpha, outer_alpha, power=1.6):
    p = Pix(size, size)
    c = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            d = min(1, math.hypot(x - c, y - c) / c)
            a = inner_alpha + (outer_alpha - inner_alpha) * (d ** power)
            p.p[x, y] = (255, 255, 255, int(max(0, min(255, a))))
    return p


def effects(sprites, bullets):
    def ell(w, h):
        p = Pix(w, h)
        p.ellipse(w / 2, h / 2, w / 2, h / 2, W)
        return p
    sprites["fx.shadow"] = (ell(12, 5).img, 6, 2)
    sprites["fx.shadow_s"] = (ell(8, 3).img, 4, 1)
    sprites["fx.shadow_l"] = (ell(20, 7).img, 10, 3)
    # clear in the middle, dark outside, and no line anywhere in between
    hole = Pix(160, 160)
    for y in range(160):
        for x in range(160):
            d = min(1.0, math.hypot(x - 79.5, y - 79.5) / 79)
            hole.p[x, y] = (255, 255, 255, int(round(255 * d * d * d * (d * (d * 6 - 15) + 10))))
    sprites["fx.dark_hole"] = (hole.img, 0, 0)
    sprites["fx.glow_s"] = (radial(40, 255, 0, 1.2).img, 0, 0)
    sprites["fx.glow_m"] = (radial(80, 255, 0, 1.2).img, 0, 0)
    sprites["fx.glow_l"] = (radial(140, 255, 0, 1.2).img, 0, 0)
    p = Pix(12, 12)
    for r, c in ((6, rgba("ffe07a", 110)), (4.2, P.LANTERN[4]), (2.5, P.LANTERN[5]), (1, W)):
        p.ellipse(6, 6, r, r, c)
    sprites["fx.echo_orb"] = (p.img, 6, 6)
    for f in range(4):
        p = Pix(6, 6)
        w = [3, 2, 1, 2][f]
        p.ellipse(3, 3, w, 2.6, P.GOLD[3])
        if w > 1:
            p.set(3 - w // 2, 2, P.GOLD[4])
        p.outline(P.GOLD[1])
        sprites["fx.glimmer.%d" % f] = (p.img, 3, 5)
    p = Pix(5, 5)
    p.hline(0, 4, 2, W)
    p.vline(2, 0, 4, W)
    sprites["fx.plus"] = (p.img, 2, 2)
    sprites["fx.star"] = (p.img, 2, 2)
    p = Pix(4, 4)
    p.rect(0, 0, 4, 4, W)
    p.set(0, 0, (0, 0, 0, 0))
    p.set(3, 3, (0, 0, 0, 0))
    p.set(0, 3, (0, 0, 0, 0))
    p.set(3, 0, (0, 0, 0, 0))
    sprites["fx.warn_dot"] = (p.img, 2, 2)
    sparks.build(sprites)
    # ambient particles
    p = Pix(2, 2)
    p.rect(0, 0, 2, 2, W)
    sprites["fx.snow"] = (p.img, 1, 1)
    sprites["fx.ash"] = (p.img, 1, 1)
    p = Pix(3, 3)
    p.set(1, 0, W)
    p.set(0, 1, W)
    p.set(1, 1, W)
    p.set(2, 1, W)
    p.set(1, 2, W)
    sprites["fx.mote"] = (p.img, 1, 1)
    projectiles(sprites, bullets)
    import home
    import isles
    import nightfx
    nightfx.effects(sprites)
    isles.effects(sprites)
    home.build_ui(sprites)


PROJ = {
    "p_bolt": (P.EMBER, "orb"), "p_wisp": (P.CRYSTAL, "orb"), "p_spore": (P.MUSHROOM, "orb"), "p_web": (P.SILK, "web"),
    "p_arrow": (P.WOOD, "arrow"), "p_bubble": (P.WATER, "ring"), "p_fire": (P.EMBER, "orb"), "p_prism": (P.CRYSTAL, "shard"),
    "p_star": (P.VIOLET, "star"), "p_time": (P.TEAL, "ring"),
    "b_bell": (pal_bell := [rgba("1e3a2a"), rgba("4a7a56"), rgba("9ac090"), rgba("d8f0c8"), rgba("ffffff")], "ring"),
    "b_bone": (P.BONE, "shard"), "b_clock": (P.STILL, "ring"), "b_ember": (P.EMBER, "orb"), "b_fire": (P.EMBER, "orb"),
    "b_gem": (P.CRYSTAL, "shard"), "b_hay": (P.SAND, "shard"), "b_ice": (P.ICE, "shard"), "b_moon": (P.SILK, "orb"),
    "b_ripple": (P.WATER, "ring"), "b_shard": (P.STONE, "shard"), "b_spore": (P.MUSHROOM, "orb"), "b_star": (P.VIOLET, "star"),
    "b_sun": (P.LANTERN, "orb"), "b_web": (P.SILK, "web"),
}


def projectiles(sprites, bullets):
    import nightfx
    names = set(PROJ) | set(bullets) | set(nightfx.BULLETS)
    for name in names:
        if name in nightfx.BULLETS:
            for f in range(2):
                p = nightfx.bullet(name, f)
                sprites["fx.%s.%d" % (name, f)] = (p.img, p.w // 2, p.h // 2)
            continue
        if name not in PROJ:
            raise KeyError("no look for bullet " + name)
        ramp, shape = PROJ[name]
        for f in range(2):
            sprites["fx.%s.%d" % (name, f)] = (sparks.SHOTS[shape](ramp, f).img, 6, 6)


def build(sprites, item_table, bullets):
    items(sprites, item_table)
    interface(sprites)
    effects(sprites, bullets)
