"""Item icons, interface bits, effects and projectiles."""
import math

from PIL import Image

from px import Pix, rgba, mix, darker, lighter, hash2, smooth_noise
import palette as P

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
    for iid, (kind, effect) in table.items():
        night = home.icon(iid) or isles.icon(iid, kind)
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


def interface(sprites):
    corners(sprites)
    p = Pix(8, 9)
    p.rect(2, 2, 4, 6, P.LANTERN[1])
    p.rect(3, 3, 2, 4, P.LANTERN[5])
    p.hline(1, 6, 1, INK)
    p.set(3, 0, INK)
    sprites["ui.cursor"] = (done(p).img, 0, 0)
    p = Pix(7, 5)
    for y in range(4):
        p.hline(y, 6 - y, y, P.GOLD[4] if y < 2 else P.GOLD[3])
    sprites["ui.next"] = (done(p).img, 0, 0)
    p = Pix(6, 7)
    p.ellipse(3, 2.5, 2.5, 2.5, P.RED[3])
    p.vline(3, 4, 6, P.STONE[3])
    p.set(2, 1, P.RED[5])
    sprites["ui.pin"] = (done(p).img, 0, 0)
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
    p = Pix(8, 8)
    p.rect(0, 0, 8, 8, rgba("ff00ff"))
    p.rect(0, 0, 4, 4, INK)
    p.rect(4, 4, 4, 4, INK)
    sprites["ui.missing"] = (p.img, 0, 0)
    icons = {}
    p = Pix(9, 8)
    blob(p, 2.5, 2.5, 2.2, 2.2, P.RED)
    blob(p, 6.5, 2.5, 2.2, 2.2, P.RED)
    for y in range(3, 8):
        p.hline(y - 3 + 1, 8 - (y - 3) - 1, y, P.RED[3])
    icons["heart"] = done(p)
    p = Pix(8, 8)
    p.line(4, 0, 2, 4, P.TEAL[4])
    p.line(2, 4, 5, 4, P.TEAL[4])
    p.line(5, 4, 3, 7, P.TEAL[4])
    icons["spark"] = done(p)
    p = Pix(8, 9)
    p.rect(1, 4, 6, 5, P.GOLD[2])
    for a in range(10):
        ang = math.pi + a * math.pi / 9
        p.set(int(4 + math.cos(ang) * 2.5), int(4 + math.sin(ang) * 3), P.STONE[3])
    icons["lock"] = done(p)
    p = Pix(12, 12)
    p.rect(2, 2, 8, 8, rgba("ffffff", 30))
    icons["empty"] = p
    p = Pix(8, 8)
    blob(p, 4, 4, 3.5, 3.5, P.GOLD)
    p.set(3, 3, W)
    icons["glimmer"] = done(p)
    p = Pix(9, 9)
    blob(p, 4.5, 4.5, 4, 4, P.GRASS[2:])
    p.line(2, 4, 4, 6, W)
    p.line(4, 6, 7, 2, W)
    icons["mended"] = done(p)
    rank_cols = [rgba("7cb54f"), rgba("62b6df"), rgba("f2cb52"), rgba("ef7f62"), rgba("c77dff")]
    for i, c in enumerate(rank_cols):
        p = Pix(12, 12)
        pts = [(6 + math.cos(-math.pi / 2 + k * math.pi / 5) * (5 if k % 2 == 0 else 2.2),
                6 + math.sin(-math.pi / 2 + k * math.pi / 5) * (5 if k % 2 == 0 else 2.2)) for k in range(10)]
        for y in range(12):
            for x in range(12):
                inside = False
                j = len(pts) - 1
                for k in range(len(pts)):
                    xi, yi = pts[k]
                    xj, yj = pts[j]
                    if (yi > y + 0.5) != (yj > y + 0.5) and x + 0.5 < (xj - xi) * (y + 0.5 - yi) / (yj - yi) + xi:
                        inside = not inside
                    j = k
                if inside:
                    p.set(x, y, c)
        icons["rank%d" % i] = done(p)
    import isles
    isles.ui_icons(icons)
    for name, pix in icons.items():
        sprites["ui.icon." + name] = (pix.img, 0, 0)
    emotes(sprites)
    skills(sprites)


def emotes(sprites):
    def bubble():
        p = Pix(11, 12)
        p.rect(1, 1, 9, 8, W)
        p.set(4, 9, W)
        p.set(4, 10, W)
        p.set(5, 9, W)
        return p
    defs = {}
    p = bubble()
    p.vline(5, 2, 5, P.RED[3])
    p.set(5, 7, P.RED[3])
    defs["excl"] = p
    p = bubble()
    p.hline(4, 6, 2, P.CRYSTAL[2])
    p.set(6, 3, P.CRYSTAL[2])
    p.set(5, 4, P.CRYSTAL[2])
    p.set(5, 5, P.CRYSTAL[2])
    p.set(5, 7, P.CRYSTAL[2])
    defs["question"] = p
    p = bubble()
    p.set(3, 3, P.RED[3])
    p.set(4, 3, P.RED[3])
    p.set(6, 3, P.RED[3])
    p.set(7, 3, P.RED[3])
    p.hline(3, 7, 4, P.RED[3])
    p.hline(4, 6, 5, P.RED[3])
    p.set(5, 6, P.RED[3])
    defs["heart"] = p
    p = bubble()
    p.vline(6, 2, 6, INK)
    p.rect(4, 6, 2, 2, INK)
    p.set(7, 2, INK)
    p.set(8, 3, INK)
    defs["music"] = p
    p = bubble()
    p.vline(7, 2, 4, P.CRYSTAL[3])
    p.set(6, 5, P.CRYSTAL[3])
    p.set(7, 5, P.CRYSTAL[3])
    defs["sweat"] = p
    p = bubble()
    for x in (3, 5, 7):
        p.set(x, 5, INK)
    defs["dots"] = p
    p = bubble()
    for (x, y) in ((3, 3), (4, 4), (7, 3), (6, 4), (3, 7), (4, 6), (7, 7), (6, 6)):
        p.set(x, y, P.RED[3])
    defs["anger"] = p
    p = bubble()
    p.vline(5, 2, 7, P.LANTERN[3])
    p.hline(3, 7, 4, P.LANTERN[3])
    p.set(5, 4, P.LANTERN[5])
    defs["spark"] = p
    for name, pix in defs.items():
        pix.outline(INK)
        sprites["ui.emote." + name] = (pix.img, 5, 11)


def skills(sprites):
    for i in range(4):
        p = Pix(16, 16)
        if i == 0:
            for a in range(8):
                ang = a * math.pi / 4
                p.line(8, 8, int(8 + math.cos(ang) * 7), int(8 + math.sin(ang) * 7), P.LANTERN[4])
            blob(p, 8, 8, 3.5, 3.5, [P.LANTERN[4], P.LANTERN[5], W])
        elif i == 1:
            for k in range(6):
                p.line(2 + k, 12 - k // 2, 9 + k, 6 - k // 2, P.EMBER[2 + k % 3])
            blob(p, 11, 5, 3, 3, [P.EMBER[4], P.LANTERN[5], W])
        elif i == 2:
            blob(p, 6, 7, 3, 3, P.RED)
            blob(p, 10, 7, 3, 3, P.RED)
            for y in range(7, 13):
                p.hline(3 + (y - 7), 13 - (y - 7), y, P.RED[3])
            for a in range(12):
                ang = a * math.pi / 6
                p.set(int(8 + math.cos(ang) * 7), int(8 + math.sin(ang) * 7), P.GRASS[5])
        else:
            for r, c in ((7.5, P.LANTERN[2]), (6, P.LANTERN[4]), (4, P.LANTERN[5]), (2, W)):
                p.ellipse(8, 8, r, r, c)
        sprites["skill.%d" % i] = (done(p).img, 0, 0)


# --- effects ------------------------------------------------------------------------------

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
    hole = radial(64, 0, 255, 2.2)
    hp = hole.p
    for y in range(64):
        for x in range(64):
            if math.hypot(x - 31.5, y - 31.5) > 31.5:
                hp[x, y] = (255, 255, 255, 255)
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
    for r in (16, 32, 48):
        p = Pix(r, r * 3 // 4)
        for a in range(r * 4):
            ang = a * 2 * math.pi / (r * 4)
            p.set(int(r / 2 + math.cos(ang) * (r / 2 - 1)), int(r * 3 / 8 + math.sin(ang) * (r * 3 / 8 - 1)), W)
        sprites["fx.warn_%d" % r] = (p.img, r // 2, r * 3 // 8)
    for f in range(4):
        p = Pix(12, 12)
        r = 2 + f * 1.4
        p.ellipse(6, 6, r, r * 0.9, rgba("ffffff", 230 - f * 50))
        sprites["fx.puff.%d" % f] = (p.img, 6, 6)
    for f in range(3):
        p = Pix(14, 14)
        r = 3 + f * 2.5
        for a in range(48):
            ang = a * math.pi / 24
            p.set(int(7 + math.cos(ang) * r), int(7 + math.sin(ang) * r), rgba("ffe07a", 230 - f * 60))
        sprites["fx.echo.%d" % f] = (p.img, 7, 7)
    # sword swooshes, three frames per direction and swing
    for d in "dulr":
        for kind in "abh":
            for f in range(3):
                p = Pix(24, 24)
                span = 1.6 if kind == "h" else 1.2
                start = {"a": -0.9, "b": 0.9, "h": -1.2}[kind]
                base = {"d": math.pi / 2, "u": -math.pi / 2, "l": math.pi, "r": 0}[d]
                for k in range(14):
                    t = k / 13
                    if t > (f + 1) / 3 + 0.1:
                        break
                    ang = base + start * (1 - 2 * t) * (1 if kind != "b" else -1) * span / 1.2
                    for rr in range(7, 11):
                        p.set(int(12 + math.cos(ang) * rr), int(12 + math.sin(ang) * rr), W if rr in (9, 10) else rgba("ffffff", 160))
                sprites["fx.swoosh.%s%s.%d" % (d, kind, f)] = (p.img, 12, 12)
    # ambient particles
    p = Pix(3, 2)
    p.rect(0, 0, 3, 2, W)
    sprites["fx.petal"] = (p.img, 1, 1)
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
    for name, col in (("fx.cloud", W), ("fx.void_cloud", rgba("b9a0e8"))):
        p = Pix(48, 16)
        for (cx, cy, rx, ry) in ((14, 9, 10, 5), (26, 7, 12, 6), (37, 10, 9, 4)):
            p.ellipse(cx, cy, rx, ry, col)
        sprites[name] = (p.img, 24, 8)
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
            p = Pix(10, 10)
            if shape == "orb":
                for r, c in ((4.5, ramp[1]), (3.2, ramp[3] if len(ramp) > 3 else ramp[2]), (1.6 + f * 0.6, ramp[-1])):
                    p.ellipse(5, 5, r, r, c)
            elif shape == "ring":
                for a in range(24):
                    ang = a * math.pi / 12
                    rr = 3.5 + f * 0.5
                    p.set(int(5 + math.cos(ang) * rr), int(5 + math.sin(ang) * rr), ramp[-1])
                p.ellipse(5, 5, 1.5, 1.5, ramp[2])
            elif shape == "shard":
                for y in range(1, 9):
                    hw = min(y - 1, 9 - y) // 2
                    p.hline(5 - hw, 5 + hw, y, ramp[2] if y > 4 + f else ramp[-1])
            elif shape == "arrow":
                p.hline(1, 8, 5, ramp[2])
                p.set(9, 5, P.STONE[4])
                p.set(8, 4, P.STONE[4])
                p.set(8, 6, P.STONE[4])
                p.set(1, 4, P.RED[3])
                p.set(1, 6, P.RED[3])
            elif shape == "web":
                for a in range(6):
                    ang = a * math.pi / 3 + f * 0.3
                    p.line(5, 5, int(5 + math.cos(ang) * 4), int(5 + math.sin(ang) * 4), ramp[-1])
            elif shape == "star":
                p.line(5, 1, 5, 9, ramp[-1])
                p.line(1, 5, 9, 5, ramp[-1])
                p.ellipse(5, 5, 2, 2, ramp[3] if f else ramp[4])
            if shape not in ("ring", "web", "arrow"):
                p.outline(darker(ramp[0], 0.3))
            sprites["fx.%s.%d" % (name, f)] = (p.img, 5, 5)


def build(sprites, item_table, bullets):
    items(sprites, item_table)
    interface(sprites)
    effects(sprites, bullets)
