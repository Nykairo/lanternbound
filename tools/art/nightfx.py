"""Bullets with a look of their own, and the bits bosses leave on the floor.

Every boss throws something that is plainly its own (keys, crumbs, ink, coins, snowflakes),
so a glance at a bullet tells you who fired it. Frames: 0 and 1, swapped twelve times a second.
"""
import math

import sagafoes

from clay import Clay, joint
from px import Pix, rgba, darker, mix
import palette as P

INK = P.INK
W = P.WHITE


def _c(h, a=255):
    return rgba(h, a)


# --- bullets (drawn on 10x10 unless noted, anchored at the middle) -------------------------------

def b_key(p, f):
    gold = [_c("6a4a12"), _c("b88a2a"), _c("f6c84a"), _c("fff0b0")]
    p.ellipse(2.5, 4.5, 2.2, 2.2, gold[2])
    p.set(2, 4, INK)
    p.hline(4, 8, 4, gold[2])
    p.hline(4, 8, 5, gold[1])
    p.set(7, 6, gold[1])
    p.set(8, 6, gold[1])
    p.set(6, 6, gold[1] if f else (0, 0, 0, 0))
    p.set(1 + f, 3, gold[3])
    p.outline(darker(gold[0], 0.4))


def b_crumb(p, f):
    cols = [_c("8a5a2a"), _c("c08a4a"), _c("e8c088")]
    bits = ((3, 3), (6, 5), (4, 7)) if f == 0 else ((4, 3), (6, 6), (2, 6))
    for i, (x, y) in enumerate(bits):
        p.rect(x, y, 2, 2, cols[1])
        p.set(x, y, cols[2])
        p.set(x + 1, y + 1, cols[0])
    p.outline(darker(cols[0], 0.4))


def b_plate(p, f):
    # 12x12, spinning: seen face on, then nearly edge on
    rx = 5 if f == 0 else 3
    p.ellipse(6, 6, rx, 3.2, _c("f4f2ec"))
    p.ellipse(6, 6, max(1, rx - 1.6), 2, _c("d8dce8"))
    if f == 0:
        for a in range(8):
            ang = a * math.pi / 4
            p.set(int(6 + math.cos(ang) * 3.6), int(6 + math.sin(ang) * 2.2), _c("4a6ab0"))
    p.outline(_c("5a5a6a"))


def b_ink(p, f):
    ink = [_c("0c0a1e"), _c("1e1a44"), _c("3a3a7a")]
    for y in range(1, 9):
        hw = 0 if y < 3 else 1 if y < 4 else 2 if y < 5 else 3 if y < 8 else 2
        p.hline(5 - hw, 5 + hw, y, ink[1] if y < 6 else ink[0])
    p.set(3 + f, 5, ink[2])
    p.set(4, 6, _c("8a8ad0"))
    # a pale rim, or it vanishes against a dark floor
    p.outline(_c("a8a8e8"))


def b_page(p, f):
    paper = _c("f0e6cc")
    if f == 0:
        p.rect(2, 2, 7, 6, paper)
        for y in (3, 5):
            p.hline(3, 7, y, _c("8a7a6a"))
        p.set(8, 2, _c("d0c4a8"))
    else:
        for y in range(2, 8):
            x0 = 2 + (y - 2) // 3
            p.hline(x0, x0 + 6, y, paper)
        p.hline(3, 7, 4, _c("8a7a6a"))
        p.hline(4, 7, 6, _c("8a7a6a"))
    p.outline(_c("5a4a3a"))


def b_dream(p, f):
    r = 3.6 + f * 0.5
    p.ellipse(5, 5, r, r, _c("e8c8ff", 120))
    for a in range(28):
        ang = a * math.pi / 14
        p.set(int(5 + math.cos(ang) * r), int(5 + math.sin(ang) * r), _c("f8b8e8"))
    p.set(3, 3, W)
    p.set(4, 3, _c("ffffff", 180))
    p.set(3, 4, _c("ffffff", 180))


def b_feather(p, f):
    vane = [_c("5a4030"), _c("a07a50"), _c("e8d8c0")]
    for i in range(7):
        x = 2 + i
        y = 7 - i
        p.set(x, y, vane[0])
        if i > 0:
            p.set(x - 1, y - 1 + f, vane[2] if i % 2 else vane[1])
            p.set(x + 1, y + 1 - f, vane[1] if i % 2 else vane[2])
    p.set(1, 8, vane[0])
    p.outline(_c("2a1a10"))


def b_note(p, f):
    c = _c("7a3a9e") if f == 0 else _c("9a5ac0")
    p.ellipse(3.5, 7, 2, 1.5, c)
    p.vline(5, 1, 7, c)
    p.line(5, 1, 8, 3, c)
    p.line(5, 2, 8, 4, c)
    p.set(3, 6, _c("ffe07a"))
    p.outline(_c("2a1238"))


def b_coin(p, f):
    gold = [_c("8a5a12"), _c("d89a2a"), _c("ffd060"), _c("fff4c0")]
    if f == 0:
        p.ellipse(5, 5, 3.6, 3.6, gold[2])
        p.ellipse(5, 5, 2.2, 2.2, gold[1])
        p.set(4, 3, gold[3])
        p.set(5, 5, gold[2])
    else:
        p.rect(4, 1, 3, 8, gold[1])
        p.vline(5, 1, 8, gold[3])
    p.outline(darker(gold[0], 0.3))


def b_acid(p, f):
    acid = [_c("2a5a12"), _c("5aa02a"), _c("a8e050"), _c("e8ffb0")]
    for y in range(2, 9):
        hw = 1 if y < 4 else 2 if y < 5 else 3 if y < 8 else 2
        p.hline(5 - hw, 5 + hw, y, acid[1] if y < 6 else acid[0])
    p.set(4, 4, acid[3])
    p.ellipse(7 - f, 2, 1, 1, acid[2])
    p.outline(_c("122a08"))


def b_gear(p, f):
    brass = [_c("5a3a12"), _c("a8742a"), _c("e0b050")]
    for k in range(8):
        a = k * math.pi / 4 + f * math.pi / 8
        p.set(int(round(5 + math.cos(a) * 4)), int(round(5 + math.sin(a) * 4)), brass[1])
    p.ellipse(5, 5, 3, 3, brass[2])
    p.ellipse(5, 5, 1, 1, brass[0])
    p.outline(darker(brass[0], 0.4))


def b_steam(p, f):
    for (x, y, r) in ((4, 5, 2.6), (6.5, 4, 2.2), (5.5, 6.5, 2)) if f == 0 else ((5, 4, 2.4), (3.5, 6, 2.2), (6.5, 6, 2.4)):
        p.ellipse(x, y, r, r, _c("f4f4f8", 220))
    p.set(4, 3, W)
    p.outline(_c("9a9aa8", 200))


def b_worry(p, f):
    c = [_c("2a2438"), _c("5a5070"), _c("a898c0")]
    p.ellipse(5, 5, 3.6, 3.6, c[0])
    for k in range(6):
        a1 = k * 1.3 + f * 0.7
        a2 = a1 + 2.1
        p.line(int(5 + math.cos(a1) * 3), int(5 + math.sin(a1) * 3), int(5 + math.cos(a2) * 3), int(5 + math.sin(a2) * 3), c[1 + k % 2])
    p.set(4, 4, P.RED[4])
    p.set(6, 4, P.RED[4])
    p.outline(_c("c8b8e8"))


def b_flake(p, f):
    c = _c("e8f6ff")
    for k in range(6):
        a = k * math.pi / 3 + f * math.pi / 6
        x2 = 5 + math.cos(a) * 4
        y2 = 5 + math.sin(a) * 4
        p.line(5, 5, int(round(x2)), int(round(y2)), c)
        p.set(int(round(5 + math.cos(a) * 2.5 + math.cos(a + 1.2))), int(round(5 + math.sin(a) * 2.5 + math.sin(a + 1.2))), _c("a8d8ff"))
    p.set(5, 5, W)


def b_hush(p, f):
    r = 3.4 if f == 0 else 3
    p.ellipse(5, 5, r, r, _c("d8d0f0", 140))
    for a in range(24):
        ang = a * math.pi / 12
        if a % 4 != 3:
            p.set(int(5 + math.cos(ang) * (r + 0.6)), int(5 + math.sin(ang) * (r + 0.6)), _c("f4f0ff"))
    p.hline(3, 7, 5, _c("8a80a8"))


def b_night(p, f):
    deep = _c("1a1640")
    p.line(5, 0, 5, 9, deep)
    p.line(0, 5, 9, 5, deep)
    p.line(2, 2, 8, 8, deep) if f else p.line(2, 8, 8, 2, deep)
    p.ellipse(5, 5, 2.4, 2.4, _c("2c2870"))
    p.ellipse(5, 5, 1.2, 1.2, _c("ffe07a"))
    p.set(5, 5, W)
    p.outline(_c("ffe07a", 140))


def b_prism(p, f):
    # 12x12: a big shard with rainbow edges that is about to break
    rainbow = [P.RED[4], P.EMBER[5], P.LANTERN[5], P.GRASS[5], P.TEAL[5], P.VIOLET[5]]
    for y in range(1, 11):
        hw = min(y - 1, 11 - y) // 2 + 1
        for x in range(6 - hw, 6 + hw + 1):
            p.set(x, y, P.CRYSTAL[3] if x < 6 else P.CRYSTAL[2])
    for i, c in enumerate(rainbow):
        y = 2 + i + (f if i % 2 else 0)
        hw = min(y - 1, 11 - y) // 2 + 1
        p.set(6 + hw, min(10, y), c)
    p.vline(6, 1, 10, P.CRYSTAL[4])
    p.set(5, 3, W)
    p.outline(darker(P.CRYSTAL[0], 0.3))


def p_tea(p, f):
    tea = [_c("4a2410"), _c("8a4a1e"), _c("c87a3a")]
    p.ellipse(5, 6, 2.8, 2.6, tea[1])
    p.set(4, 5, tea[2])
    p.line(4 + f, 3, 5 + f, 1, _c("f4f4f8", 180))
    p.outline(_c("2a1208"))


def p_ink(p, f):
    p.ellipse(5, 5, 2.6, 2.6, _c("1e1a44"))
    p.set(4, 4, _c("8a8ad0"))
    p.set(7, 3 + f, _c("1e1a44"))
    p.outline(_c("a8a8e8"))


def p_coin(p, f):
    copper = [_c("5a2a12"), _c("b0602a"), _c("e8a060")]
    if f == 0:
        p.ellipse(5, 5, 3, 3, copper[1])
        p.set(4, 4, copper[2])
    else:
        p.rect(4, 2, 2, 6, copper[1])
        p.vline(4, 2, 7, copper[2])
    p.outline(darker(copper[0], 0.3))


def p_steam(p, f):
    for (x, y, r) in ((4.5, 5, 2.2), (6, 4 + f, 2)):
        p.ellipse(x, y, r, r, _c("eef0f8", 210))
    p.outline(_c("9a9aa8", 180))


BULLETS = {
    "b_key": (b_key, 10), "b_crumb": (b_crumb, 10), "b_plate": (b_plate, 12), "b_ink": (b_ink, 10),
    "b_page": (b_page, 10), "b_dream": (b_dream, 10), "b_feather": (b_feather, 10), "b_note": (b_note, 10),
    "b_coin": (b_coin, 10), "b_acid": (b_acid, 10), "b_gear": (b_gear, 10), "b_steam": (b_steam, 10),
    "b_worry": (b_worry, 10), "b_flake": (b_flake, 10), "b_hush": (b_hush, 10), "b_night": (b_night, 10),
    "b_prism": (b_prism, 12), "b_grey": (sagafoes.b_grey, 10),
    "p_tea": (p_tea, 10), "p_ink": (p_ink, 10), "p_coin": (p_coin, 10), "p_steam": (p_steam, 10),
}


def bullet(name, f):
    painter, size = BULLETS[name]
    p = Pix(size, size)
    painter(p, f)
    return p


# --- things on the floor -------------------------------------------------------------------------

def ice_crystal(f):
    """Winterjaw's crystals: a cluster of three points, catching the light in turn."""
    p = Pix(19, 23)
    ice = [_c("24527e"), _c("3f7cb0"), _c("6caade"), _c("a4d4f6"), _c("dcf2ff"), _c("ffffff")]
    # (foot, lean, half width, height), the ones at the back first; every shard has a lit side, a face and a dark side
    for (fx, lean, half, tall) in ((4, -3, 1.9, 11), (14.5, 3, 2.1, 13), (9.4, 0.4, 3.1, 19), (6.6, -1.6, 1.6, 7), (12.4, 1.2, 1.5, 6)):
        for y in range(20 - tall, 21):
            t = (20 - y) / float(tall)
            hw = half * (min(1.0, (1 - t) * 3.2) if t > 0.68 else 1.0 - 0.1 * t)
            mx = fx + lean * t
            for x in range(int(round(mx - hw)), int(round(mx + hw)) + 1):
                d = (x - mx) / max(0.7, half)
                k = 4 if d < -0.3 else 3 if d < 0.28 else 1
                if t > 0.68:
                    k += 1 if d < 0.2 else 0
                p.set(x, y, ice[max(0, min(5, k - (1 if t < 0.2 else 0)))])
            if t < 0.68:
                p.set(int(round(mx + half * 0.28)), y, ice[2])
    for x in range(3, 17):
        p.set(x, 20, ice[4] if x < 11 else ice[3])
        if 4 < x < 15:
            p.set(x, 21, ice[3] if x < 9 else ice[2])
    (gx, gy) = (8, 5) if f == 0 else (16, 10)
    for (dx, dy) in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
        p.set(gx + dx, gy + dy, ice[5])
    p.outline(_c("173352"))
    return p


def floor_key(f):
    """A key stuck in the floor like a sword in a stone; frame 1 has turned a quarter."""
    p = Pix(11, 17)
    iron = [_c("2a2a34"), _c("5a5a6a"), _c("9a9aaa")]
    gold = [_c("8a6a1a"), _c("d8a83a"), _c("ffe07a")]
    if f == 0:
        # the bow, face on, with its hole
        p.ellipse(5, 3.5, 3.4, 3.4, gold[1])
        p.ellipse(5, 3.5, 1.3, 1.3, (0, 0, 0, 0))
        p.set(3, 1, gold[2])
        p.set(2, 3, gold[2])
    else:
        # turned: the bow edge on
        p.rect(4, 0, 3, 7, gold[1])
        p.vline(5, 0, 6, gold[2])
    p.vline(5, 7, 14, gold[1])
    p.vline(6, 7, 14, gold[0])
    # the bit, just showing above the floor
    p.rect(7, 11, 2, 1, gold[1])
    p.rect(7, 13, 2, 1, gold[1])
    p.rect(3, 14, 6, 2, iron[0])
    p.hline(3, 8, 14, iron[1])
    p.outline(INK)
    return p


def dream_horse(f):
    """One of the Night-Mare's herd: a pale horse of mist in full gallop, stars in its mane and nothing solid under the knees."""
    c = Clay(41, 28, steps=3)
    c.x -= 5  # room for the tail
    pale = [_c(h) for h in ("3a2c62", "65539c", "9684cc", "c6b8f0", "efe8ff")]
    far = [mix(q, _c("2a1e4c"), 0.45) for q in pale]
    up = (-1.2, 0.2, 0.6, -0.6)[f]
    # where the hooves are: far fore, near fore, far hind, near hind
    hooves = (((32, 18.6), (29, 21), (2.4, 19), (5, 21.4)), ((27, 23.4), (23.6, 22), (6, 20.4), (9.4, 18.4)),
              ((19.4, 18.6), (22, 17), (15, 20.6), (12.4, 23)), ((28.6, 17), (26, 19.6), (7, 24), (10.4, 24)))[f]
    for k, (x, y) in enumerate(hooves):
        fore = k < 2
        hx, hy = (23.4, 14.6 + up) if fore else (9.6, 14.6 + up)
        kx, ky = joint(hx, hy, x, y, 5.2, 5.6, 1 if fore else -1)
        r = far if k % 2 == 0 else pale
        c.limb([(hx, hy, 2.0), (kx, ky, 1.2), (x, y, 0.8)], r, z=-4 if k % 2 == 0 else 3, mid=2.6)
    c.ball(16, 12 + up, 9.0, 4.4, pale, z=0, mid=2.8)
    c.ball(9.8, 12 + up, 4.6, 4.9, pale, z=0.6, mid=2.9)
    c.ball(23, 12 + up, 4.4, 4.7, pale, z=0.8, mid=2.9)
    c.limb([(23.6, 10.4 + up, 3.4), (27.2, 5.4 + up, 2.2)], pale, z=1.4, mid=3.0)
    c.limb([(27.2, 4.4 + up, 2.3), (32.4, 7.2 + up, 1.4)], pale, z=3, mid=3.2)
    c.limb([(26.6, 3.2 + up, 1.0), (26.0, 0.8 + up, 0.5)], pale, z=4, mid=3.4)
    wave = (0, 1.2, 0.4, -0.8)[f]
    c.limb([(6, 10 + up, 1.6), (2.6, 9.4 + wave, 1.7), (-1, 11.6 - wave, 0.6)], pale, z=-1, mid=2.4)
    for i in range(4):
        x, y = 26.4 - i * 1.7, 4.0 + i * 1.9 + up
        c.limb([(x, y, 1.4), (x - 2.6, y - 0.4 + wave * 0.4, 1.0), (x - 5, y + 0.6 - wave * 0.4, 0.4)], pale, z=5 - i * 0.2, mid=3.5)
    p = c.done(outline=_c("22163e"), line=0.45)
    ey = int(round(4.6 + up))
    p.set(34, ey, _c("22163e"))
    p.set(33, ey, _c("ffe9a0"))
    # stars caught in the mane and the tail
    for i, (x, y) in enumerate(((29, 5), (26, 7), (24, 9), (27, 3), (7, 10), (4, 10), (22, 7))):
        if (i + f) % 3:
            p.set(x, int(round(y + up)), _c("ffe07a") if (i + f) % 2 else W)
    # below the knees it is only mist
    for y in range(16, p.h):
        for x in range(p.w):
            q = p.p[x, y]
            if q[3]:
                p.p[x, y] = q[:3] + (int(max(40, 255 - (y - 15) * 26)),)
    return p


def cog(f):
    """A runaway cogwheel from the Dawnmaker, big enough to knock you flat."""
    p = Pix(20, 20)
    iron = [_c("3a2a1e"), _c("7a5a32"), _c("b8884a"), _c("e8c070")]
    teeth = 10
    for k in range(teeth):
        a = k * 2 * math.pi / teeth + f * math.pi / teeth
        for r in (8, 9):
            for da in (-0.12, 0, 0.12):
                p.set(int(round(10 + math.cos(a + da) * r)), int(round(10 + math.sin(a + da) * r)), iron[1])
    p.ellipse(10, 10, 7.5, 7.5, iron[2])
    p.ellipse(10, 10, 6, 6, iron[1])
    for k in range(4):
        a = k * math.pi / 2 + f * math.pi / 4
        p.line(10, 10, int(10 + math.cos(a) * 6), int(10 + math.sin(a) * 6), iron[2])
    p.ellipse(10, 10, 2, 2, iron[3])
    p.set(9, 9, W)
    p.outline(darker(iron[0], 0.4))
    return p


def effects(sprites):
    for f in range(4):
        img = dream_horse(f)
        sprites["fx.dream_horse.%d" % f] = (img.img, 0, 0)
        sprites["fx.dream_horse_l.%d" % f] = (img.flipped().img, 0, 0)
    for f in (0, 1):
        img = ice_crystal(f)
        sprites["fx.ice_crystal.%d" % f] = (img.img, 0, 0)
        img = floor_key(f)
        sprites["fx.floor_key.%d" % f] = (img.img, 0, 0)
        img = cog(f)
        sprites["fx.cog.%d" % f] = (img.img, 0, 0)
