"""Icons for everything the Night Road gives you: a blade and a coat for every hour, the
keepsakes people press into your hands, and the odd things the night is made of.

All 16x16, anchored in the middle, outlined like the rest of the inventory.
"""
import math

from px import Pix, rgba, darker, lighter, hash2
import palette as P

INK = P.INK
W = P.WHITE
CLEAR = (0, 0, 0, 0)


def _c(h, a=255):
    return rgba(h, a)


def done(p):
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


def blade(p, ramp, length, x0=3, y0=12, width=1):
    """A diagonal blade from the hilt (bottom left) toward the top right."""
    for i in range(length):
        x = x0 + i
        y = y0 - i
        p.set(x, y, ramp[-1])
        for k in range(1, width + 1):
            p.set(x + k, y, ramp[2])
    p.set(x0 + length, y0 - length, ramp[-1])


def hilt(p, grip, guard=P.GOLD[3], pommel=None):
    p.line(1, 11, 5, 15, guard)
    p.line(1, 14, 3, 12, grip)
    p.set(0, 15, pommel or grip)


# --- weapons --------------------------------------------------------------------------------------

def starpole_spear():
    p = Pix(16, 16)
    p.line(1, 15, 11, 5, P.WOOD[2])
    p.line(2, 15, 12, 5, P.WOOD[3])
    # a little five-point star for a spearhead
    for (x, y) in ((13, 1), (12, 3), (14, 3), (11, 3), (15, 3), (13, 2), (13, 3), (13, 4), (12, 5), (14, 5)):
        p.set(x, y, P.LANTERN[4])
    p.set(13, 3, W)
    p.line(3, 13, 4, 12, P.GOLD[3])
    return done(p)


def carving_knife():
    p = Pix(16, 16)
    steel = P.STONE
    for i in range(8):
        x = 5 + i
        y = 11 - i
        p.hline(x, x + 2, y, steel[4] if i % 3 else steel[5])
        p.set(x, y + 1, steel[3])
    p.rect(1, 12, 5, 3, P.WOOD[2])
    p.set(2, 13, P.STONE[5])
    p.set(4, 13, P.STONE[5])
    return done(p)


def quill_rapier():
    p = Pix(16, 16)
    blade(p, [P.STONE[2], P.STONE[3], P.STONE[4], P.STONE[5]], 11)
    # a feather for a guard
    for i in range(5):
        p.set(1 + i, 9 + i // 2, _c("2a2438"))
        p.set(2 + i, 8 + i // 2, _c("e8e0f0"))
    p.line(1, 14, 3, 12, P.WOOD[1])
    p.set(14, 1, _c("1e1a44"))  # a drop of ink at the tip
    return done(p)


def lullaby_blade():
    p = Pix(16, 16)
    blade(p, [_c("4a3a7a"), _c("7a6ab8"), _c("b8a8f0"), _c("e8e0ff")], 10, width=2)
    hilt(p, _c("3a2a5a"), P.SILK[3], _c("e0c0ff"))
    p.set(11, 2, _c("ffe07a"))
    p.set(13, 4, W)  # stars asleep on the steel
    return done(p)


def hunters_talon():
    p = Pix(16, 16)
    # a hooked blade like a claw
    for i in range(10):
        x = 4 + i
        y = 12 - i + (1 if i > 7 else 0)
        p.set(x, y, P.BONE[4])
        p.set(x + 1, y, P.BONE[3])
    p.set(14, 4, P.BONE[4])
    p.set(14, 5, P.BONE[3])
    p.set(13, 6, P.BONE[2])
    hilt(p, _c("4a3628"), _c("a07a50"))
    for i in range(3):
        p.set(2 + i, 10 - i, _c("e8d8c0"))  # a feather tied at the hilt
    return done(p)


def coin_edge():
    p = Pix(16, 16)
    blade(p, P.GOLD, 10, width=2)
    hilt(p, P.WOOD[1], P.GOLD[3])
    for (x, y) in ((7, 9), (10, 6)):
        p.ellipse(x, y, 1.2, 1.2, P.GOLD[4])  # coins set into it
        p.set(x, y, P.GOLD[1])
    return done(p)


def gulf_fang():
    p = Pix(16, 16)
    # one huge tooth on a short bone grip
    for y in range(1, 13):
        hw = max(0, 3 - abs(y - 7) // 2) if y > 2 else 1
        x = 10 - (y - 1) // 3
        p.hline(x - hw, x + hw, y, _c("e8e8c8") if y < 9 else _c("c8c8a0"))
    p.set(11, 1, W)
    p.rect(4, 12, 6, 3, _c("71d5c2"))
    p.set(5, 13, _c("34a99a"))
    return done(p)


def millstone_maul():
    p = Pix(16, 16)
    p.line(1, 15, 9, 7, P.WOOD[2])
    p.line(2, 15, 10, 7, P.WOOD[3])
    blob(p, 11, 5, 4.5, 4, P.STONE)
    p.ellipse(11, 5, 1.2, 1.2, P.STONE[0])
    for a in range(6):
        ang = a * math.pi / 3
        p.set(int(11 + math.cos(ang) * 3), int(5 + math.sin(ang) * 2.6), P.STONE[1])
    return done(p)


def worrybreaker():
    p = Pix(16, 16)
    blade(p, [_c("2a2a3a"), _c("5a5a7a"), _c("9a9ab8"), _c("e0e0f0")], 10, width=1)
    hilt(p, _c("3a3448"), _c("8ac8ff"))
    # a little what-if, cut in two by the edge
    p.set(9, 3, _c("2a2438"))
    p.set(10, 3, _c("2a2438"))
    p.set(10, 4, _c("2a2438"))
    p.set(12, 7, _c("2a2438"))
    return done(p)


def rimeglass_edge():
    p = Pix(16, 16)
    blade(p, P.ICE, 11, width=2)
    hilt(p, P.ICE[0], P.SILK[4], P.ICE[4])
    for (x, y) in ((7, 7), (10, 4), (12, 2)):
        p.set(x, y, W)
        p.set(x + 1, y + 1, P.ICE[4])
    return done(p)


def songblade():
    p = Pix(16, 16)
    blade(p, [P.SILK[1], P.SILK[2], P.SILK[3], P.SILK[4]], 10, width=1)
    hilt(p, P.VIOLET[2], P.GOLD[3])
    # notes coming off the edge
    for (x, y) in ((11, 7), (13, 9)):
        p.set(x, y, P.VIOLET[4])
        p.set(x + 1, y - 1, P.VIOLET[4])
        p.set(x + 1, y - 2, P.VIOLET[4])
    return done(p)


def first_light():
    p = Pix(16, 16)
    blade(p, P.LANTERN, 11, width=2)
    hilt(p, P.EMBER[2], P.GOLD[4], W)
    # rays from the tip
    for (dx, dy) in ((1, -1), (1, 1), (-1, -1)):
        p.set(14 + dx, 1 + dy if 1 + dy >= 0 else 0, P.LANTERN[5])
    p.set(14, 1, W)
    return done(p)


# --- armour ---------------------------------------------------------------------------------------

def coat(ramp, collar=None, trim=None):
    p = Pix(16, 16)
    for y in range(3, 15):
        hw = 5 if y > 5 else 6
        for x in range(8 - hw, 8 + hw):
            p.set(x, y, ramp[1] if x < 6 else ramp[3] if x > 10 else ramp[2])
    p.rect(1, 3, 3, 6, ramp[2])
    p.rect(12, 3, 3, 6, ramp[3])
    p.line(6, 3, 8, 6, collar or INK)
    p.line(10, 3, 8, 6, collar or INK)
    p.vline(8, 7, 14, darker(ramp[1], 0.2))
    if trim:
        p.hline(3, 12, 14, trim)
    return p


def armour_icon(iid):
    if iid == "dusk_coat":
        p = coat([_c("2a1e3e"), _c("44305e"), _c("62467e"), _c("8a66a8")], P.LANTERN[3], P.EMBER[4])
        p.set(5, 9, P.LANTERN[5])
    elif iid == "tablecloth_cloak":
        p = coat([_c("c8c0b0"), _c("ece6da"), _c("fffaf0"), _c("ffffff")])
        for y in range(3, 15):
            for x in range(1, 15):
                if p.get(x, y)[3] and (x // 2 + y // 2) % 2 == 0:
                    p.set(x, y, _c("c4404a"))
    elif iid == "folded_plate":
        p = coat([_c("8a7e6a"), _c("c8bca0"), _c("f0e6cc"), _c("fffaf0")], _c("8a7e6a"))
        for y in range(5, 14, 2):
            p.line(4, y, 11, y + 1, _c("c8bca0"))  # folds
    elif iid == "dreamweave":
        p = coat([_c("7a5aa8"), _c("b88ae0"), _c("e0c0ff"), _c("fff0ff")], _c("f8b8e8"))
        for (x, y) in ((5, 7), (10, 10), (7, 12)):
            p.set(x, y, W)
    elif iid == "owlfeather_mantle":
        p = coat([_c("4a3628"), _c("6e5038"), _c("967050"), _c("c09a70")])
        for y in range(5, 15, 2):
            for x in range(3, 13, 3):
                p.set(x + (y // 2) % 2, y, _c("eee0c4"))  # barred feathers
    elif iid == "velvet_coat":
        p = coat([_c("3a1428"), _c("5a1e3c"), _c("7a2a54"), _c("a03a6e")], P.GOLD[3], P.GOLD[3])
        p.set(9, 8, P.GOLD[4])
        p.set(9, 11, P.GOLD[4])
    elif iid == "gulpscale_mail":
        p = coat([_c("1e2a1a"), _c("34442a"), _c("4e6238"), _c("6a804a")])
        for y in range(4, 15, 2):
            for x in range(2 + (y // 2) % 2, 14, 2):
                if p.get(x, y)[3]:
                    p.set(x, y, _c("8aa05e"))
    elif iid == "mill_overalls":
        p = coat([_c("2a3a5a"), _c("3a5078"), _c("4a6898"), _c("6a88b8")], _c("e0b050"))
        p.rect(5, 8, 6, 4, _c("5a78a8"))  # the pocket, for biscuits
        p.set(6, 9, _c("c89a50"))
    elif iid == "steadfast_coat":
        p = coat([_c("3a3448"), _c("5a5070"), _c("7a7090"), _c("9a90b0")], W)
        p.ellipse(8, 10, 1.5, 1.5, _c("8ac8ff"))
    elif iid == "frostlace_mail":
        p = coat(P.ICE[:4] + [P.ICE[4]])
        for (x, y) in ((4, 6), (8, 9), (11, 6), (6, 12), (10, 12)):
            p.set(x, y, W)
            p.set(x - 1, y, P.ICE[4])
            p.set(x + 1, y, P.ICE[4])
            p.set(x, y - 1, P.ICE[4])
    elif iid == "chorister_robe":
        p = coat([_c("8e88a0"), _c("b4aec6"), _c("d8d2e8"), _c("f4f0ff")], _c("6a6478"))
        p.hline(5, 10, 5, W)
        p.set(11, 11, _c("6a6478"))
        p.set(12, 10, _c("6a6478"))
    elif iid == "dawnplate":
        p = coat([_c("b85a40"), _c("e08a5a"), _c("f6b98a"), _c("ffe0c0")], P.GOLD[4], P.GOLD[3])
        p.ellipse(8, 9, 2, 2, P.LANTERN[5])
        p.set(8, 9, W)
    else:
        return None
    return done(p)


# --- charms and keepsakes -------------------------------------------------------------------------

def charm_icon(cid):
    p = Pix(16, 16)
    if cid == "star_compass":
        p.ellipse(8, 8, 6, 6, P.GOLD[2])
        p.ellipse(8, 8, 4.6, 4.6, _c("1e1a44"))
        p.line(8, 4, 8, 12, P.STILL[3])
        p.line(5, 8, 11, 8, P.STILL[3])
        p.line(8, 8, 11, 5, P.LANTERN[4])
        p.set(11, 5, W)
        p.set(8, 1, P.GOLD[3])
    elif cid == "lull_shell":
        for k in range(6):
            p.line(8, 13, 2 + k * 2, 4 + abs(k - 2.5) * 1, _c("f0d8e8") if k % 2 else _c("d8a8c8"))
        p.hline(5, 11, 13, _c("b88aa8"))
    elif cid == "hourglass_charm":
        p.hline(4, 11, 2, P.WOOD[3])
        p.hline(4, 11, 13, P.WOOD[3])
        for y in range(3, 13):
            hw = abs(y - 7.5) * 0.6 + 0.5
            p.hline(int(8 - hw), int(7 + hw), y, P.ICE[3])
        for y in range(9, 13):
            p.hline(int(8 - (y - 8) * 0.6), int(7 + (y - 8) * 0.6), y, P.SAND[3])
        p.set(7, 7, P.SAND[3])
    elif cid == "lucky_hat":
        p.ellipse(8, 11, 7, 2.5, _c("6a8a3a"))
        blob(p, 8, 8, 4.5, 4, [_c("4a6a2a"), _c("6a8a3a"), _c("8aaa4a"), _c("aac86a")])
        p.hline(4, 11, 10, P.RED[3])
        p.set(11, 5, P.GRASS[5])  # a sprig of clover
    elif cid == "burlap_button":
        p.ellipse(8, 8, 6, 6, _c("8a6a3a"))
        p.ellipse(8, 8, 4.5, 4.5, _c("a8844a"))
        for (x, y) in ((6, 6), (10, 6), (6, 10), (10, 10)):
            p.set(x, y, INK)
        p.line(6, 6, 10, 10, _c("e8d8b0"))
    elif cid == "nix_scarf":
        for i in range(12):
            x = 2 + i
            y = 4 + int(math.sin(i * 0.7) * 2)
            p.vline(x, y, y + 3, P.TEAL[3] if (i // 2) % 2 else P.TEAL[4])
        p.vline(13, 7, 13, P.TEAL[3])
        p.vline(12, 8, 13, P.TEAL[4])
    elif cid == "goblin_purse":
        blob(p, 8, 10, 5, 4.5, [_c("3a4a1e"), _c("5a6e2a"), _c("7a923a"), _c("9ab05a")])
        p.line(5, 5, 11, 5, P.GOLD[3])
        p.set(8, 4, P.GOLD[4])
        p.set(10, 9, P.GOLD[4])
    elif cid == "ash_seal":
        p.ellipse(8, 8, 6, 6, P.EMBER[2])
        p.ellipse(8, 8, 4, 4, P.EMBER[3])
        p.line(6, 6, 10, 10, P.BONE[4])
        p.line(10, 6, 6, 10, P.LANTERN[4])
    elif cid == "rook_lantern":
        p.rect(5, 4, 6, 9, P.GOLD[1])
        p.rect(6, 5, 4, 7, P.LANTERN[4])
        p.hline(4, 11, 3, P.GOLD[3])
        p.set(10, 8, P.GOLD[0])  # the dent like a thumb
        p.set(7, 1, P.GOLD[3])
        p.set(8, 2, P.GOLD[3])
    elif cid == "candle_ring":
        for a in range(24):
            ang = a * math.pi / 12
            if math.sin(ang) > -0.6:
                p.set(int(8 + math.cos(ang) * 5), int(10 + math.sin(ang) * 3.5), P.GOLD[3])
        p.rect(7, 3, 2, 5, P.BONE[4])
        p.set(7, 2, P.LANTERN[5])
        p.set(8, 1, P.LANTERN[4])
    elif cid == "mote_star":
        for k in range(10):
            a = -math.pi / 2 + k * math.pi / 5
            r = 6 if k % 2 == 0 else 2.5
            p.line(8, 8, int(round(8 + math.cos(a) * r)), int(round(8 + math.sin(a) * r)), P.LANTERN[4])
        p.set(7, 8, INK)
        p.set(9, 8, INK)
    elif cid == "crumb_shield":
        p.ellipse(8, 8, 6, 6, _c("c8c8d8"))
        for k in range(16):
            a = k * math.pi / 8
            p.set(int(8 + math.cos(a) * 6), int(8 + math.sin(a) * 6), _c("8a8a9a"))  # bottle-cap ridges
        p.ellipse(8, 8, 3.5, 3.5, P.RED[3])
        p.set(6, 6, W)
    elif cid == "moon_slipper":
        poly_fill(p, [(2, 12), (6, 8), (12, 8), (14, 11), (14, 13), (2, 13)], _c("c8d0e0"))
        p.hline(3, 13, 13, _c("8a96b0"))
        p.set(12, 7, _c("f4f0d8"))
        p.set(13, 6, _c("f4f0d8"))
    elif cid == "nan_book":
        p.rect(3, 3, 10, 11, P.VIOLET[2])
        p.rect(4, 4, 8, 9, P.VIOLET[3])
        p.vline(12, 3, 13, P.SILK[4])
        p.ellipse(8, 8, 1.5, 1.5, P.LANTERN[4])  # a little you, on the cover
    elif cid == "dreamcatcher":
        for a in range(28):
            ang = a * math.pi / 14
            p.set(int(8 + math.cos(ang) * 5), int(7 + math.sin(ang) * 5), P.WOOD[3])
        for k in range(6):
            ang = k * math.pi / 3
            p.line(8, 7, int(8 + math.cos(ang) * 4), int(7 + math.sin(ang) * 4), P.SILK[3])
        p.vline(5, 12, 15, P.SILK[4])
        p.vline(11, 12, 14, P.SILK[4])
        p.set(8, 7, P.CRYSTAL[3])
    elif cid == "talon_feather":
        for i in range(11):
            p.hline(1 + i, 2 + i + 1, 13 - i, P.STILL[2 + (i % 2)])
        p.line(1, 15, 13, 2, P.STILL[4])
    elif cid == "sly_lockpick":
        p.line(2, 13, 11, 4, P.STONE[4])
        p.line(11, 4, 13, 4, P.STONE[4])
        p.line(13, 4, 13, 2, P.STONE[4])
        p.ellipse(3, 12, 2, 2, _c("c87a3a"))  # a bit of fox-coloured string
    elif cid == "moth_card":
        p.rect(3, 2, 10, 13, _c("f0deb0"))
        frame(p, 3, 2, 10, 13, P.GOLD[2])
        p.ellipse(6.5, 8, 2, 2.5, _c("a88a5a"))
        p.ellipse(9.5, 8, 2, 2.5, _c("a88a5a"))
        p.vline(8, 6, 10, _c("3a2a1a"))
        p.set(8, 9, P.LANTERN[5])
    elif cid == "gulpling":
        blob(p, 8, 9, 5, 4.5, [_c("08060e"), _c("120e1e"), _c("1e1830"), _c("2c2444")])
        p.ellipse(6, 8, 1.5, 1.5, W)
        p.ellipse(10, 8, 1.5, 1.5, W)
        p.set(6, 9, INK)
        p.set(10, 9, INK)
        p.hline(7, 9, 11, _c("4a4070"))
    elif cid == "tock_watch":
        p.ellipse(8, 9, 5.5, 5.5, P.GOLD[2])
        p.ellipse(8, 9, 4, 4, _c("f4f0e6"))
        p.line(8, 9, 8, 6, INK)
        p.line(8, 9, 10, 10, P.RED[3])
        p.rect(7, 2, 2, 2, P.GOLD[3])
    elif cid == "hard_hat":
        blob(p, 8, 9, 6, 4.5, [_c("8a6a12"), _c("c89a2a"), _c("f2cb52"), _c("fff0a3")])
        p.hline(1, 14, 11, _c("c89a2a"))
        p.vline(8, 5, 10, _c("8a6a12"))
        p.set(5, 8, _c("3a5078"))  # the union badge
    elif cid == "worry_jar":
        p.rect(4, 4, 8, 10, _c("c8e8f0", 140))
        frame(p, 4, 4, 8, 10, _c("8ab8c8"))
        p.rect(5, 2, 6, 2, P.WOOD[3])
        p.set(6, 6, W)
    elif cid == "hoar_brush":
        p.line(2, 14, 10, 6, P.WOOD[3])
        for k in range(4):
            p.line(10 + k // 2, 6 - k // 2, 13 + k // 2, 1 + k // 2, P.ICE[4] if k % 2 else W)
        p.set(11, 5, P.GOLD[3])
    elif cid == "dawn_whistle":
        p.rect(3, 7, 9, 4, P.GOLD[3])
        p.rect(11, 6, 3, 5, P.GOLD[2])
        p.set(6, 8, INK)
        p.line(3, 7, 1, 3, _c("e08a5a"))  # a pink cord
    elif cid == "sun_locket":
        p.line(4, 1, 8, 5, P.GOLD[3])
        p.line(12, 1, 8, 5, P.GOLD[3])
        p.ellipse(8, 10, 4.5, 4.5, P.GOLD[2])
        p.ellipse(8, 10, 2.5, 2.5, P.LANTERN[5])
        p.set(8, 10, W)
    else:
        return None
    return done(p)


def frame(p, x, y, w, h, c):
    p.hline(x, x + w - 1, y, c)
    p.hline(x, x + w - 1, y + h - 1, c)
    p.vline(x, y, y + h - 1, c)
    p.vline(x + w - 1, y, y + h - 1, c)


def poly_fill(p, pts, color):
    from nightbosses import poly
    poly(p, pts, color)


# --- food and drink -------------------------------------------------------------------------------

def bottle(liquid, cork=P.WOOD[2]):
    p = Pix(16, 16)
    blob(p, 8, 10, 5, 4.5, liquid)
    p.rect(6, 2, 4, 5, P.SILK[3])
    p.rect(6, 1, 4, 2, cork)
    p.set(6, 8, W)
    return p


def consumable_icon(cid):
    if cid == "dawn_bread":
        p = Pix(16, 16)
        blob(p, 8, 9, 6, 4, [_c("b85a40"), _c("e08a5a"), _c("f6b98a"), _c("ffe0c0")])
        for x in (5, 8, 11):
            p.line(x - 1, 7, x + 1, 9, _c("b85a40"))
    elif cid == "star_tea":
        p = Pix(16, 16)
        p.rect(3, 7, 9, 7, P.SILK[4])
        p.hline(3, 11, 7, _c("6a4a8a"))
        p.ellipse(12, 10, 2, 2, P.SILK[3])
        p.set(6, 4, P.LANTERN[5])
        p.set(9, 3, P.LANTERN[4])
        p.set(8, 5, W)
    elif cid == "night_draught":
        p = bottle([_c("0e0c2a"), _c("1e1a50"), _c("3a3480"), _c("5a54a8")])
        p.set(9, 11, P.LANTERN[5])
    elif cid == "moonmilk":
        p = bottle([_c("b8c0d0"), _c("d8e0ec"), _c("eef2f8"), _c("ffffff")], P.SILK[2])
        p.set(9, 9, _c("f4f0d8"))
    elif cid == "ladle_pie":
        p = Pix(16, 16)
        p.ellipse(8, 10, 7, 3.5, P.SAND[2])
        p.ellipse(8, 9, 6, 2.6, P.SAND[3])
        for x in range(4, 13, 2):
            p.set(x, 9, P.WOOD[3])
        p.set(8, 6, W)
        p.set(10, 5, W)
    elif cid == "dawn_feather":
        p = Pix(16, 16)
        for i in range(11):
            p.hline(1 + i, 2 + i + 1, 13 - i, _c("f6b98a") if i % 2 else _c("ffe0c0"))
        p.line(1, 15, 13, 2, P.LANTERN[5])
    else:
        return None
    return done(p)


# --- what the night is made of --------------------------------------------------------------------

def material_icon(mid):
    p = Pix(16, 16)
    if mid == "star_wick":
        p.line(4, 13, 10, 5, P.SILK[2])
        for k in range(10):
            a = -math.pi / 2 + k * math.pi / 5
            r = 3 if k % 2 == 0 else 1.3
            p.line(11, 4, int(round(11 + math.cos(a) * r)), int(round(4 + math.sin(a) * r)), P.LANTERN[4])
        p.set(11, 4, W)
    elif mid == "silver_spoon":
        p.ellipse(11, 4, 3, 2.2, P.SILK[3])
        p.set(10, 3, W)
        p.line(9, 6, 3, 13, P.SILK[2])
        p.line(10, 6, 4, 13, P.SILK[3])
    elif mid == "ink_drop":
        for y in range(2, 14):
            hw = 0 if y < 4 else 1 if y < 6 else 2 if y < 8 else 3 if y < 12 else 2
            p.hline(8 - hw, 8 + hw, y, _c("1e1a44") if y < 10 else _c("0c0a1e"))
        p.set(7, 9, _c("8a8ad0"))
    elif mid == "dream_pearl":
        p.ellipse(8, 8, 5, 5, _c("e8d0f0"))
        p.ellipse(7, 7, 3, 3, _c("f8ecff"))
        p.set(6, 6, W)
        p.ellipse(9.5, 9.5, 1.4, 1.4, _c("c8a0e0"))
    elif mid == "owl_down":
        for k in range(7):
            ang = -math.pi / 2 + (k - 3) * 0.35
            p.line(8, 13, int(8 + math.cos(ang) * 8), int(13 + math.sin(ang) * 9), _c("e8dcc8") if k % 2 else _c("c8b89a"))
        p.vline(8, 6, 14, _c("a89070"))
    elif mid == "midnight_coin":
        p.ellipse(8, 8, 6, 6, _c("2a2858"))
        p.ellipse(8, 8, 4.6, 4.6, _c("3e3a80"))
        p.ellipse(8, 8, 2, 2, P.LANTERN[4])
        p.ellipse(9, 7.5, 1.6, 1.6, _c("3e3a80"))  # a crescent stamped in it
    elif mid == "gulp_scale":
        poly_fill(p, [(8, 2), (14, 6), (13, 12), (8, 14), (3, 12), (2, 6)], _c("4e6238"))
        p.line(8, 3, 8, 13, _c("8aa05e"))
        p.set(6, 6, _c("b8d08a"))
    elif mid == "mill_gear":
        for k in range(10):
            a = k * math.pi / 5
            p.set(int(round(8 + math.cos(a) * 6)), int(round(8 + math.sin(a) * 6)), _c("a8742a"))
        p.ellipse(8, 8, 5, 5, _c("e0b050"))
        p.ellipse(8, 8, 2, 2, _c("5a3a12"))
    elif mid == "worry_stone":
        blob(p, 8, 9, 5.5, 4, P.STILL)
        p.ellipse(8, 9, 2, 1.2, P.STILL[1])  # the thumb-worn hollow
    elif mid == "rime_lace":
        for k in range(6):
            a = k * math.pi / 3
            p.line(8, 8, int(round(8 + math.cos(a) * 6)), int(round(8 + math.sin(a) * 6)), P.ICE[3])
            p.set(int(round(8 + math.cos(a) * 3 + math.cos(a + 1) * 1.5)), int(round(8 + math.sin(a) * 3 + math.sin(a + 1) * 1.5)), W)
        p.set(8, 8, W)
    elif mid == "lark_quill":
        for i in range(10):
            p.hline(2 + i, 3 + i + 1, 13 - i, P.GOLD[3] if i % 2 else P.SAND[3])
        p.line(1, 15, 12, 3, P.SAND[1])
        p.set(13, 5, P.VIOLET[4])
        p.set(14, 4, P.VIOLET[4])
    elif mid == "dawn_dust":
        for i in range(14):
            x = 3 + int(hash2(i, 5, 1) * 10)
            y = 5 + int(hash2(i, 6, 2) * 9)
            p.set(x, y, _c("f6b98a") if i % 3 else _c("ffe0c0"))
        p.set(8, 4, W)
    elif mid == "night_rope":
        for a in range(40):
            ang = a * math.pi / 10
            r = 5 - a * 0.08
            p.set(int(8 + math.cos(ang) * r), int(8 + math.sin(ang) * r * 0.8), P.SAND[2] if a % 3 else P.SAND[1])
        p.line(12, 9, 15, 14, P.SAND[2])
    elif mid == "star_pole":
        p.line(2, 15, 12, 5, P.WOOD[2])
        p.line(3, 15, 13, 5, P.WOOD[3])
        p.line(12, 5, 13, 1, P.STONE[4])
        p.line(13, 1, 15, 2, P.STONE[4])
        p.set(15, 3, P.LANTERN[5])
    elif mid == "midnight_key":
        p.ellipse(5, 5, 3.5, 3.5, _c("3e3a80"))
        p.ellipse(5, 5, 1.4, 1.4, CLEAR)
        p.line(7, 7, 13, 13, P.SILK[3])
        p.line(11, 11, 13, 9, P.SILK[3])
        p.line(12, 12, 14, 10, P.SILK[3])
        p.set(4, 3, P.LANTERN[4])
    elif mid == "music_box":
        p.rect(2, 7, 12, 7, P.WOOD[3])
        p.rect(2, 5, 12, 3, P.WOOD[4])
        p.hline(2, 13, 7, P.GOLD[3])
        p.vline(8, 2, 5, P.STONE[4])  # the little tin knight
        p.set(8, 1, P.STONE[5])
        p.line(13, 9, 15, 8, P.GOLD[2])
    else:
        return None
    return done(p)


WEAPONS = {
    "starpole_spear": starpole_spear, "carving_knife": carving_knife, "quill_rapier": quill_rapier,
    "lullaby_blade": lullaby_blade, "hunters_talon": hunters_talon, "coin_edge": coin_edge, "gulf_fang": gulf_fang,
    "millstone_maul": millstone_maul, "worrybreaker": worrybreaker, "rimeglass_edge": rimeglass_edge,
    "songblade": songblade, "first_light": first_light,
}


def icon(iid, kind):
    """The icon for one of the Night Road's items, or None if it isn't one."""
    if kind == "WEAPON":
        return WEAPONS[iid]() if iid in WEAPONS else None
    if kind == "ARMOR":
        return armour_icon(iid)
    if kind == "CHARM":
        return charm_icon(iid)
    if kind == "CONSUMABLE":
        return consumable_icon(iid)
    return material_icon(iid)
