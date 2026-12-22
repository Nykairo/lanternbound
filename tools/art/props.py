"""Every prop in the world: trees, rocks, furniture, buildings. Drawn in code, top-down 3/4 view."""
import math

from px import Pix, rgba, mix, darker, lighter, hash2, smooth_noise
import palette as P

INK = P.INK


def finish(p, outline=True):
    if outline:
        p.outline(INK)
    return p


def shaded_blob(p, cx, cy, rx, ry, ramp, seed=0, rough=0.0):
    """An ellipse lit from the top-left, using a dark-to-light ramp."""
    n = len(ramp)
    for y in range(int(cy - ry - 2), int(cy + ry + 3)):
        for x in range(int(cx - rx - 2), int(cx + rx + 3)):
            dx = (x + 0.5 - cx) / max(rx, 0.1)
            dy = (y + 0.5 - cy) / max(ry, 0.1)
            d = dx * dx + dy * dy
            edge = 1 + (smooth_noise(x, y, 3, seed) - 0.5) * rough
            if d <= edge:
                light = 0.55 - dx * 0.35 - dy * 0.45 + (hash2(x, y, seed) - 0.5) * 0.12
                if d > 0.75 * edge:
                    light -= 0.18
                k = int(max(0, min(n - 1, light * n)))
                p.set(x, y, ramp[k])


def trunk(p, x, y0, y1, w, ramp=P.WOOD):
    for y in range(y0, y1 + 1):
        for i in range(w):
            c = ramp[1] if i == 0 else ramp[3] if i == w - 1 else ramp[2]
            p.set(x + i, y, c)
    p.set(x - 1, y1, ramp[1])
    p.set(x + w, y1, ramp[1])


def sprinkle(p, cx, cy, rx, ry, colour, count, seed):
    for i in range(count):
        a = hash2(i, seed, 1) * math.pi * 2
        r = math.sqrt(hash2(i, seed, 2))
        x = int(cx + math.cos(a) * rx * r)
        y = int(cy + math.sin(a) * ry * r)
        if p.get(x, y)[3]:
            p.set(x, y, colour)


# --- plants -------------------------------------------------------------------------

def tree(kind):
    p = Pix(32, 44)
    ax = 16
    leaf = {"oak": P.LEAF, "fruit": P.LEAF, "big": P.LEAF, "mossy": P.MOSS, "still": P.STILL,
            "birch": [rgba("2a5a34"), rgba("3c7a3c"), rgba("5a9a48"), rgba("82ba5a"), rgba("b2d87a")],
            "willow": [rgba("2a4a34"), rgba("3a6440"), rgba("52804a"), rgba("74a05a"), rgba("9cc070")],
            "crystal": P.TEAL, "star": P.VIOLET, "mirror": [rgba("5a6a80"), rgba("8a9ab0"), rgba("b8c6d8"), rgba("dce6f0"), rgba("ffffff")],
            "snow": P.LEAF, "pine": P.LEAF, "dead": P.STILL}[kind]
    bark = [rgba("e8e4d8"), rgba("f6f4ee"), rgba("ffffff"), rgba("d0ccc0")] if kind == "birch" else P.WOOD
    if kind in ("pine", "snow"):
        trunk(p, ax - 1, 34, 43, 3)
        for i, (w, y) in enumerate([(13, 30), (10, 22), (7, 14), (4, 7)]):
            for yy in range(y - 8 + i, y + 1):
                half = int(w * (yy - (y - 9 + i)) / 9) + 1
                for x in range(ax - half, ax + half + 1):
                    light = 0.6 - (x - ax) / (w * 2.2) - (yy - y) / 30
                    p.set(x, yy, leaf[max(0, min(len(leaf) - 1, int(light * len(leaf))))])
            if kind == "snow":
                for x in range(ax - w + 2, ax + w - 1):
                    if hash2(x, i, 3) > 0.35:
                        p.set(x, y - 2 + (1 if hash2(x, i, 4) > 0.7 else 0), P.WHITE)
        return finish(p), ax, 43
    if kind == "dead":
        trunk(p, ax - 1, 22, 43, 3, P.STILL)
        for (x0, y0, x1, y1) in [(ax, 24, ax - 9, 12), (ax, 22, ax + 8, 10), (ax - 5, 17, ax - 11, 15), (ax + 4, 15, ax + 11, 14), (ax, 26, ax + 3, 6)]:
            p.line(x0, y0, x1, y1, P.STILL[1])
            p.line(x0 + 1, y0, x1 + 1, y1, P.STILL[2])
        return finish(p), ax, 43
    trunk(p, ax - 2, 26, 43, 4, bark)
    if kind == "birch":
        for y in (30, 34, 39):
            p.set(ax - 1, y, INK)
            p.set(ax, y + 1, INK)
    big = kind == "big"
    rx, ry = (15, 13) if big else (12, 11)
    shaded_blob(p, ax, 16, rx, ry, leaf, seed=sum(map(ord, kind)) % 50, rough=0.35)
    shaded_blob(p, ax - 6, 20, 7, 6, leaf, seed=3, rough=0.3)
    shaded_blob(p, ax + 6, 19, 7, 6, leaf, seed=5, rough=0.3)
    if kind == "fruit":
        sprinkle(p, ax, 16, 10, 9, P.RED[3], 9, 11)
        sprinkle(p, ax, 16, 10, 9, P.LANTERN[3], 4, 12)
    if kind == "mossy":
        for i in range(7):
            x = ax - 10 + i * 3 + int(hash2(i, 1, 1) * 2)
            for y in range(24, 28 + int(hash2(i, 2, 2) * 6)):
                p.set(x, y, P.MOSS[2])
    if kind == "willow":
        for i in range(12):
            x = ax - 12 + i * 2
            top = 18 + int(abs(x - ax) * 0.3)
            for y in range(top, top + 10 + int(hash2(i, 5, 5) * 6)):
                p.set(x, y, leaf[2] if y % 3 else leaf[3])
    if kind == "crystal":
        for i in range(5):
            x = ax - 8 + i * 4
            p.line(x, 12 + i % 2 * 3, x + 2, 8 + i % 3 * 2, P.TEAL[5])
    if kind == "star":
        sprinkle(p, ax, 15, 10, 9, P.LANTERN[5], 6, 21)
    if kind == "mirror":
        for i in range(4):
            p.line(ax - 9 + i * 5, 22, ax - 4 + i * 5, 10, P.WHITE)
    return finish(p), ax, 43


def tree_grandmother():
    p = Pix(96, 112)
    ax = 48
    for y in range(52, 112):
        spread = 9 + max(0, (y - 92)) * 1.3
        for x in range(int(ax - spread), int(ax + spread) + 1):
            k = (x - (ax - spread)) / (2 * spread)
            c = P.WOOD[1] if k < 0.2 else P.WOOD[3] if k > 0.75 else P.WOOD[2]
            if smooth_noise(x, y * 3, 3, 9) > 0.72:
                c = P.WOOD[0]
            p.set(x, y, c)
    for (x0, x1) in [(ax - 9, ax - 26), (ax + 9, ax + 28), (ax - 4, ax - 14), (ax + 5, ax + 16)]:
        p.line(x0, 108, x1, 111, P.WOOD[1])
        p.line(x0, 107, x1, 110, P.WOOD[2])
    for (cx, cy, rx, ry, s) in [(ax, 34, 44, 30, 1), (ax - 26, 46, 20, 15, 2), (ax + 26, 44, 20, 15, 3), (ax, 18, 26, 16, 4)]:
        shaded_blob(p, cx, cy, rx, ry, P.LEAF, seed=s, rough=0.4)
    sprinkle(p, ax, 34, 38, 24, P.LANTERN[4], 14, 31)
    return finish(p), ax, 108


def bush(kind):
    p = Pix(20, 18)
    ramp = {"bush": P.LEAF, "bush_berry": P.LEAF, "bush_thorn": [rgba("1e2420"), rgba("2c3628"), rgba("3e4a32"), rgba("566040"), rgba("707a50")]}[kind]
    shaded_blob(p, 10, 10, 9, 7, ramp, seed=7, rough=0.4)
    if kind == "bush_berry":
        sprinkle(p, 10, 10, 7, 5, P.RED[3], 7, 4)
        sprinkle(p, 10, 10, 7, 5, P.PINK[4], 3, 5)
    if kind == "bush_thorn":
        for i in range(8):
            a = i * math.pi / 4
            x = int(10 + math.cos(a) * 9)
            y = int(10 + math.sin(a) * 7)
            p.line(x, y, int(10 + math.cos(a) * 11), int(10 + math.sin(a) * 9), P.STILL[3])
    return finish(p), 10, 17


def mushroom(kind):
    if kind == "mushroom_big":
        p = Pix(22, 24)
        trunk(p, 9, 12, 23, 4, [P.BONE[2], P.BONE[3], P.BONE[4], P.BONE[3]])
        shaded_blob(p, 11, 9, 10, 7, P.MUSHROOM, seed=5)
        sprinkle(p, 11, 7, 7, 4, P.MUSHROOM[4], 6, 8)
        return finish(p), 11, 23
    p = Pix(18, 20)
    trunk(p, 7, 10, 19, 3, [P.TEAL[2], P.TEAL[4], P.TEAL[5], P.TEAL[4]])
    shaded_blob(p, 8, 8, 8, 6, P.TEAL, seed=6)
    sprinkle(p, 8, 7, 6, 3, P.TEAL[5], 5, 9)
    return finish(p), 8, 19


def cactus():
    p = Pix(16, 24)
    g = P.GRASS
    for y in range(4, 24):
        for x in range(6, 11):
            p.set(x, y, g[2] if x == 6 else g[4] if x == 9 else g[3])
    for y in range(9, 15):
        p.set(3, y, g[3])
        p.set(4, y, g[3])
    p.hline(3, 6, 14, g[3])
    for y in range(7, 12):
        p.set(12, y, g[3])
    p.hline(10, 12, 12, g[3])
    p.set(8, 3, P.PINK[3])
    return finish(p), 8, 23


def mangrove():
    p = Pix(28, 34)
    for i in range(5):
        x0 = 6 + i * 4
        p.line(14, 20, x0, 33, P.WOOD[2])
        p.line(14, 21, x0 + 1, 33, P.WOOD[1])
    trunk(p, 12, 14, 22, 4)
    shaded_blob(p, 14, 10, 12, 9, P.MOSS, seed=12, rough=0.4)
    return finish(p), 14, 33


def decal_flowers(variant):
    p = Pix(16, 16)
    cols = [[P.PINK[3], P.PINK[4]], [P.LANTERN[4], P.LANTERN[5]], [P.VIOLET[4], P.VIOLET[5]]][variant]
    for i in range(5):
        x = int(hash2(i, variant, 1) * 12) + 2
        y = int(hash2(i, variant, 2) * 11) + 3
        p.set(x, y + 1, P.GRASS[2])
        p.set(x - 1, y, cols[0])
        p.set(x + 1, y, cols[0])
        p.set(x, y - 1, cols[1])
        p.set(x, y, P.LANTERN[3])
    return p, 8, 15


def simple(name):
    """Small flat decals."""
    p = Pix(16, 16)
    if name == "lily":
        p.ellipse(8, 9, 6, 4, P.GRASS[3])
        p.ellipse(8, 9, 4, 2, P.GRASS[4])
        p.line(8, 9, 12, 6, P.GRASS[1])
        p.set(6, 7, P.PINK[4])
        p.set(7, 7, P.PINK[3])
        return p, 8, 15
    if name == "mushroom_s":
        for (x, y) in ((5, 10), (10, 8), (8, 12)):
            p.set(x, y + 1, P.BONE[3])
            p.hline(x - 1, x + 1, y, P.MUSHROOM[3])
            p.set(x, y - 1, P.MUSHROOM[4])
        return p, 8, 15
    if name == "pebbles":
        for i in range(5):
            x = int(hash2(i, 3, 1) * 12) + 2
            y = int(hash2(i, 3, 2) * 12) + 2
            p.set(x, y, P.STONE[3])
            p.set(x + 1, y, P.STONE[4])
            p.set(x, y + 1, P.STONE[1])
        return p, 8, 15
    if name == "leaves":
        for i in range(6):
            x = int(hash2(i, 4, 1) * 13) + 1
            y = int(hash2(i, 4, 2) * 13) + 1
            c = [P.LANTERN[2], P.RED[3], P.LANTERN[3]][i % 3]
            p.set(x, y, c)
            p.set(x + 1, y, darker(c, 0.2))
        return p, 8, 15
    if name == "web":
        p = Pix(24, 24)
        c = rgba("e4e2ee", 150)
        for a in range(8):
            ang = a * math.pi / 4
            p.line(12, 12, int(12 + math.cos(ang) * 11), int(12 + math.sin(ang) * 11), c)
        for r in (4, 7, 10):
            for a in range(32):
                ang = a * math.pi / 16
                p.set(int(12 + math.cos(ang) * r), int(12 + math.sin(ang) * r), c)
        return p, 12, 16
    if name in ("rail_h", "rail_v"):
        for i in range(16):
            for j in (4, 11):
                x, y = (i, j) if name == "rail_h" else (j, i)
                p.set(x, y, P.STONE[3])
            if i % 4 == 1:
                for j in range(3, 13):
                    x, y = (i, j) if name == "rail_h" else (j, i)
                    p.set(x, y, P.WOOD[2])
        return p, 8, 15
    raise KeyError(name)


def sway_plant(name):
    p = Pix(12, 16)
    if name == "grass_tuft":
        for i in range(5):
            x = 2 + i * 2
            for y in range(16 - 5 - i % 3, 16):
                p.set(x + (1 if y < 12 and i % 2 else 0), y, P.GRASS[4] if y < 13 else P.GRASS[3])
        return p, 6, 15
    if name == "fern":
        for side in (-1, 1):
            for i in range(5):
                x0 = 6
                y0 = 14 - i * 2
                p.line(x0, y0, x0 + side * (5 - i // 2), y0 - 2, P.GRASS[3 + (i % 2)])
        p.vline(6, 4, 15, P.GRASS[2])
        return finish(p), 6, 15
    if name == "wheat":
        for i in range(4):
            x = 2 + i * 3
            p.vline(x, 6, 15, P.SAND[1])
            for y in range(2, 7):
                p.set(x, y, P.SAND[3] if y % 2 else P.SAND[2])
                p.set(x + 1, y + 1, P.SAND[2])
        return p, 6, 15
    if name == "cattail":
        for i, x in enumerate((3, 7, 9)):
            p.vline(x, 4 + i, 15, P.GRASS[2])
            p.rect(x, 3 + i, 1, 4, P.WOOD[1])
        return p, 6, 15
    raise KeyError(name)


# --- rocks, crystals, odd stones --------------------------------------------------

def rock(kind):
    sizes = {"rock_s": (18, 14), "rock_l": (30, 22), "rock_mossy": (30, 22), "ore_rock": (20, 16),
             "lava_rock": (22, 16), "basalt": (16, 20)}
    w, h = sizes[kind]
    p = Pix(w, h)
    ramp = P.STONE if kind not in ("lava_rock", "basalt") else [rgba("140e10"), rgba("221a1c"), rgba("322628"), rgba("463438"), rgba("5a464a")]
    if kind == "basalt":
        for i, x in enumerate((3, 7, 11)):
            top = 4 + (i * 5) % 7
            for y in range(top, h):
                for xx in range(x - 2, x + 2):
                    p.set(xx, y, ramp[3] if y < top + 2 else ramp[1 + (xx - x + 2) // 2])
        return finish(p), w // 2, h - 1
    shaded_blob(p, w / 2, h / 2 + 1, w / 2 - 1.5, h / 2 - 2, ramp, seed=w, rough=0.25)
    if kind == "rock_mossy":
        for x in range(w):
            for y in range(h // 2 - 3):
                if p.get(x, y)[3] and smooth_noise(x, y, 3, 7) > 0.45:
                    p.set(x, y, P.MOSS[3] if y % 2 else P.MOSS[2])
    if kind == "ore_rock":
        sprinkle(p, w / 2, h / 2, w / 3, h / 4, P.GOLD[3], 5, 3)
        sprinkle(p, w / 2, h / 2, w / 3, h / 4, P.CRYSTAL[3], 3, 4)
    if kind == "lava_rock":
        p.line(5, 6, 10, 11, P.EMBER[4])
        p.line(10, 11, 15, 8, P.EMBER[3])
    return finish(p), w // 2, h - 2


def crystal(kind):
    big = kind == "crystal_l"
    ramp = P.VIOLET if kind == "crystal_violet" else P.CRYSTAL
    w, h = (24, 30) if big else (16, 22)
    p = Pix(w, h)
    shards = [(w // 2, h - 2, 4 if big else 3, h - 4), (w // 2 - 5, h - 2, 3, h // 2 + 2), (w // 2 + 5, h - 2, 3, h // 2)]
    for (cx, base, half, height) in shards:
        for y in range(base - height, base + 1):
            t = (y - (base - height)) / height
            hw = max(1, int(half * min(1, t * 1.6)))
            for x in range(cx - hw, cx + hw + 1):
                c = ramp[4] if x < cx else ramp[2] if x > cx else ramp[3]
                if y < base - height + 2:
                    c = ramp[-1]
                p.set(x, y, c)
    return finish(p), w // 2, h - 2


def ice_spike():
    p = Pix(18, 22)
    for (cx, hh) in ((9, 20), (5, 12), (13, 14)):
        for y in range(21 - hh, 22):
            t = (y - (21 - hh)) / hh
            hw = max(0, int(2.6 * t))
            for x in range(cx - hw, cx + hw + 1):
                p.set(x, y, P.ICE[4] if x <= cx else P.ICE[2])
    return finish(p), 9, 21


def stump():
    p = Pix(18, 14)
    p.rect(3, 5, 12, 8, P.WOOD[2])
    p.rect(3, 5, 2, 8, P.WOOD[1])
    p.rect(12, 5, 3, 8, P.WOOD[3])
    p.ellipse(9, 5, 6, 3, P.WOOD[4])
    p.ellipse(9, 5, 4, 2, P.EARTH[4])
    p.set(9, 5, P.WOOD[2])
    return finish(p), 9, 13


def log():
    p = Pix(30, 12)
    p.rect(3, 3, 24, 7, P.WOOD[2])
    p.hline(3, 26, 3, P.WOOD[3])
    p.hline(3, 26, 9, P.WOOD[1])
    p.ellipse(26, 6, 3, 3.5, P.EARTH[4])
    p.set(26, 6, P.WOOD[2])
    return finish(p), 15, 11


def bone_pile():
    p = Pix(20, 12)
    for (x0, y0, x1, y1) in [(3, 9, 15, 6), (5, 5, 16, 10), (8, 3, 12, 10)]:
        p.line(x0, y0, x1, y1, P.BONE[3])
        p.set(x0, y0 - 1, P.BONE[4])
        p.set(x1, y1 - 1, P.BONE[4])
    p.ellipse(14, 4, 3, 2.5, P.BONE[4])
    p.set(13, 4, INK)
    p.set(15, 4, INK)
    return finish(p), 10, 11


def pillar(kind):
    p = Pix(16, 34)
    ramp = {"pillar": P.STONE, "pillar_broken": P.STONE, "end_pillar": [rgba("120c1f"), rgba("1f1535"), rgba("33214f"), rgba("4e3170"), rgba("6f4b93"), rgba("a87fd0")]}[kind]
    top = 12 if kind == "pillar_broken" else 2
    for y in range(top, 32):
        for x in range(3, 13):
            k = 1 if x < 5 else 4 if x > 10 else 3
            p.set(x, y, ramp[k])
    p.rect(1, 30, 14, 3, ramp[2])
    p.hline(1, 14, 30, ramp[4])
    if kind == "pillar":
        p.rect(1, 1, 14, 3, ramp[3])
        p.hline(1, 14, 1, ramp[5] if len(ramp) > 5 else ramp[4])
    elif kind == "pillar_broken":
        for x in range(3, 13):
            p.set(x, top - (1 if hash2(x, 1, 1) > 0.5 else 0), ramp[4])
    else:
        p.set(8, 8, P.VIOLET[5])
    return finish(p), 8, 32


def obelisk(frame):
    p = Pix(16, 38)
    for y in range(4, 36):
        hw = 3 + int((y - 4) / 32 * 3)
        for x in range(8 - hw, 8 + hw):
            p.set(x, y, P.VOID[2] if x < 8 else P.VOID[1])
    p.line(5, 4, 8, 0, P.VOID[3])
    p.line(8, 0, 10, 4, P.VOID[2])
    glow = [P.VIOLET[3], P.VIOLET[4], P.VIOLET[5]][frame]
    for y in (10, 16, 22, 28):
        p.set(7, y, glow)
        p.set(8, y + 1, glow)
    p.rect(2, 35, 12, 3, P.VOID[3])
    return finish(p), 8, 37


def clock_shard():
    p = Pix(18, 18)
    p.ellipse(9, 9, 7, 7, P.STILL[4])
    p.ellipse(9, 9, 5, 5, P.BONE[4])
    p.line(9, 9, 9, 5, INK)
    p.line(9, 9, 12, 10, INK)
    for i in range(12):
        a = i * math.pi / 6
        p.set(int(9 + math.cos(a) * 6), int(9 + math.sin(a) * 6), P.STILL[1])
    p.line(2, 3, 6, 7, P.TEAL[4])
    return finish(p), 9, 17


def statue(kind):
    p = Pix(20, 32)
    ramp = P.STONE if kind == "statue" else [rgba("4a4858"), rgba("6a6878"), rgba("8a889a"), rgba("aaa8b8"), rgba("cac8d6"), rgba("e8e6f0")]
    p.rect(3, 26, 14, 6, ramp[2])
    p.hline(3, 16, 26, ramp[4])
    # a figure standing (or, for the still court, frozen mid-step)
    p.ellipse(10, 7, 3.5, 3.5, ramp[4])
    p.rect(7, 10, 6, 10, ramp[3])
    p.rect(7, 10, 2, 10, ramp[2])
    p.line(13, 11, 16, 6 if kind == "still_statue" else 16, ramp[3])
    p.line(7, 11, 4, 17, ramp[2])
    p.rect(8, 20, 2, 6, ramp[2])
    p.rect(11, 20, 2, 6, ramp[3])
    if kind == "still_statue":
        sprinkle(p, 10, 14, 6, 10, P.STILL[4], 6, 9)
    return finish(p), 10, 31


def frog_statue():
    p = Pix(18, 18)
    p.rect(3, 13, 12, 5, P.STONE[2])
    shaded_blob(p, 9, 9, 6, 5, P.MOSS, seed=3)
    p.set(6, 5, P.WHITE)
    p.set(12, 5, P.WHITE)
    p.set(6, 6, INK)
    p.set(12, 6, INK)
    p.hline(7, 11, 10, P.MOSS[0])
    return finish(p), 9, 17


# --- furniture and small structures ---------------------------------------------------

def fence(kind):
    if kind == "fence_post":
        p = Pix(8, 16)
        p.rect(3, 2, 3, 13, P.WOOD[3])
        p.vline(3, 2, 14, P.WOOD[2])
        return finish(p), 4, 15
    if kind == "fence_h":
        p = Pix(18, 16)
        for x in (1, 15):
            p.rect(x, 3, 2, 12, P.WOOD[3])
        p.rect(0, 6, 18, 2, P.WOOD[4])
        p.rect(0, 10, 18, 2, P.WOOD[3])
        return finish(p), 9, 15
    p = Pix(8, 26)
    p.rect(3, 2, 3, 23, P.WOOD[3])
    p.vline(3, 2, 24, P.WOOD[2])
    for y in (6, 14):
        p.rect(2, y, 5, 2, P.WOOD[4])
    return finish(p), 4, 25


def lamp(frame, hang=False):
    p = Pix(14, 34)
    p.rect(6, 8, 2, 25, P.STONE[1])
    p.vline(7, 8, 32, P.STONE[2])
    p.rect(4, 31, 6, 3, P.STONE[2])
    glow = P.LANTERN[5] if frame == 0 else P.LANTERN[4]
    if hang:
        p.hline(7, 11, 8, P.STONE[1])
        p.rect(9, 9, 5, 6, P.LANTERN[1])
        p.rect(10, 10, 3, 4, glow)
    else:
        p.rect(4, 2, 6, 7, P.LANTERN[1])
        p.rect(5, 3, 4, 5, glow)
        p.hline(3, 10, 1, P.STONE[1])
    return finish(p), 7, 33


def sign():
    p = Pix(20, 20)
    p.rect(9, 9, 2, 11, P.WOOD[2])
    p.rect(2, 3, 16, 9, P.WOOD[3])
    p.hline(2, 17, 3, P.WOOD[4])
    p.hline(2, 17, 11, P.WOOD[1])
    for y in (6, 8):
        p.hline(5, 14, y, P.WOOD[1])
    return finish(p), 10, 19


def well():
    p = Pix(30, 32)
    p.ellipse(15, 22, 12, 7, P.STONE[2])
    p.ellipse(15, 21, 9, 5, P.WATER[1])
    for x in range(3, 28):
        p.set(x, 22 + int(math.sin(x) * 0.5), P.STONE[3])
    p.rect(4, 6, 2, 16, P.WOOD[2])
    p.rect(24, 6, 2, 16, P.WOOD[2])
    for y in range(2, 8):
        hw = 14 - (7 - y)
        p.hline(15 - hw, 15 + hw, y, P.RED[2] if y % 2 else P.RED[3])
    p.hline(6, 23, 9, P.WOOD[1])
    p.rect(14, 10, 2, 5, P.STONE[1])
    return finish(p), 15, 29


def crate():
    p = Pix(16, 16)
    p.rect(1, 3, 14, 12, P.WOOD[3])
    p.rect(1, 3, 14, 3, P.WOOD[4])
    p.line(2, 6, 13, 14, P.WOOD[1])
    p.line(13, 6, 2, 14, P.WOOD[1])
    p.rect(1, 3, 14, 12, None)
    return finish(p), 8, 15


def barrel():
    p = Pix(14, 16)
    p.rect(2, 2, 10, 13, P.WOOD[3])
    p.rect(2, 2, 2, 13, P.WOOD[2])
    p.rect(10, 2, 2, 13, P.WOOD[4])
    for y in (4, 11):
        p.hline(2, 11, y, P.STONE[2])
    p.ellipse(7, 2, 5, 1.5, P.WOOD[4])
    return finish(p), 7, 15


def haybale():
    p = Pix(18, 14)
    shaded_blob(p, 9, 8, 8, 5.5, P.SAND, seed=4)
    for x in range(2, 16, 3):
        p.vline(x, 4, 12, P.SAND[1])
    p.hline(2, 15, 8, P.WOOD[1])
    return finish(p), 9, 13


def scarecrow():
    p = Pix(18, 28)
    p.rect(8, 8, 2, 19, P.WOOD[2])
    p.hline(2, 15, 11, P.WOOD[2])
    p.rect(5, 10, 8, 8, P.RED[2])
    p.ellipse(9, 6, 3.5, 3, P.SAND[3])
    p.rect(4, 2, 10, 2, P.WOOD[1])
    p.rect(6, 0, 6, 3, P.WOOD[1])
    p.set(8, 6, INK)
    p.set(10, 6, INK)
    return finish(p), 9, 27


def stall(kind):
    p = Pix(48, 36)
    awning = [P.RED[3], P.WHITE] if kind == "stall_fruit" else [P.VIOLET[3], P.LANTERN[4]]
    for x in (3, 44):
        p.rect(x, 8, 2, 27, P.WOOD[2])
    for y in range(2, 10):
        for x in range(1, 47):
            p.set(x, y, awning[(x // 4) % 2] if y < 8 else darker(awning[(x // 4) % 2], 0.25))
    p.rect(2, 22, 44, 12, P.WOOD[3])
    p.hline(2, 45, 22, P.WOOD[4])
    goods = [P.RED[3], P.LANTERN[3], P.GRASS[4], P.PINK[3]] if kind == "stall_fruit" else [P.TEAL[3], P.VIOLET[4], P.LANTERN[4], P.PINK[3]]
    for i in range(10):
        x = 5 + i * 4
        p.ellipse(x, 20, 2, 1.6, goods[i % 4])
    return finish(p), 24, 35


def bench():
    p = Pix(24, 16)
    p.rect(1, 3, 22, 3, P.WOOD[3])
    p.rect(1, 8, 22, 3, P.WOOD[4])
    p.hline(1, 22, 8, lighter(P.WOOD[4], 0.1))
    for x in (3, 19):
        p.rect(x, 10, 2, 6, P.WOOD[1])
    return finish(p), 12, 15


def notice_board():
    p = Pix(26, 30)
    for x in (3, 21):
        p.rect(x, 6, 2, 24, P.WOOD[2])
    p.rect(1, 4, 24, 16, P.WOOD[3])
    p.rect(2, 5, 22, 14, P.EARTH[3])
    for (x, y, c) in [(4, 7, P.BONE[4]), (11, 6, P.SAND[4]), (17, 8, P.BONE[4]), (6, 12, P.SAND[4]), (14, 12, P.BONE[3])]:
        p.rect(x, y, 5, 6, c)
        p.set(x + 2, y, P.RED[3])
    p.rect(0, 2, 26, 3, P.WOOD[1])
    return finish(p), 13, 29


def patrol_post():
    p = Pix(30, 34)
    p.rect(2, 20, 26, 13, P.WOOD[3])
    p.hline(2, 27, 20, P.WOOD[4])
    p.rect(14, 2, 2, 19, P.WOOD[2])
    for y in range(3, 12):
        p.hline(16, 16 + (12 - y), y, P.RED[3] if y % 3 else P.RED[2])
    for x in (5, 9, 21, 25):
        p.line(x, 20, x - 2, 8, P.STONE[3])
        p.set(x - 2, 7, P.STONE[4])
    p.ellipse(15, 26, 4, 3, P.LANTERN[3])
    return finish(p), 15, 33


def great_lantern(frame):
    p = Pix(40, 60)
    p.rect(8, 48, 24, 11, P.STONE[2])
    p.hline(8, 31, 48, P.STONE[4])
    p.rect(15, 26, 10, 22, P.STONE[1])
    p.vline(16, 26, 47, P.STONE[3])
    p.rect(9, 6, 22, 22, P.LANTERN[0])
    p.rect(11, 8, 18, 18, [P.LANTERN[4], P.LANTERN[5], P.LANTERN[4], P.LANTERN[3]][frame])
    p.rect(15, 11, 10, 12, P.LANTERN[5])
    for x in (9, 30):
        p.vline(x, 4, 28, P.GOLD[1])
    p.hline(7, 32, 4, P.GOLD[2])
    p.hline(10, 29, 2, P.GOLD[2])
    p.rect(18, 0, 4, 2, P.GOLD[3])
    p.hline(7, 32, 28, P.GOLD[1])
    return finish(p), 20, 58


def fountain(frame):
    p = Pix(48, 40)
    p.ellipse(24, 28, 22, 10, P.STONE[2])
    p.ellipse(24, 27, 19, 8, P.WATER[2])
    p.ellipse(24, 27, 15, 6, P.WATER[3])
    for i in range(6):
        a = i * math.pi / 3 + frame * 0.6
        p.set(int(24 + math.cos(a) * 12), int(27 + math.sin(a) * 4), P.WATER[5])
    p.rect(21, 8, 6, 20, P.STONE[3])
    p.ellipse(24, 9, 7, 3, P.STONE[4])
    for k in range(3):
        y = 3 + k * 2 + frame % 2
        p.set(20 - k, y + 4, P.WATER[5])
        p.set(28 + k, y + 4, P.WATER[5])
    p.rect(23, 1 + frame, 2, 7, P.WATER[4])
    return finish(p), 24, 37


def bell_tower():
    p = Pix(36, 72)
    p.rect(4, 30, 28, 41, P.STONE[2])
    p.rect(4, 30, 3, 41, P.STONE[1])
    p.rect(29, 30, 3, 41, P.STONE[3])
    for y in range(32, 70, 6):
        p.hline(4, 31, y, P.STONE[1])
    p.rect(13, 54, 10, 16, P.WOOD[1])
    p.ellipse(18, 54, 5, 3, P.WOOD[1])
    p.rect(8, 14, 20, 17, P.STONE[1])
    p.ellipse(18, 22, 5, 5, P.GOLD[2])
    p.rect(13, 22, 10, 6, P.GOLD[2])
    p.hline(12, 23, 27, P.GOLD[3])
    for y in range(2, 15):
        hw = int((y - 2) * 1.3) + 1
        p.hline(18 - hw, 18 + hw, y, P.VIOLET[2] if (y % 3) else P.VIOLET[1])
    return finish(p), 18, 70


def grave(kind):
    p = Pix(14, 18)
    if kind == "gravestone":
        p.rect(2, 4, 10, 13, P.STONE[3])
        p.ellipse(7, 5, 5, 3, P.STONE[3])
        p.rect(2, 4, 2, 13, P.STONE[2])
        p.hline(4, 9, 8, P.STONE[1])
        p.hline(5, 8, 11, P.STONE[1])
    else:
        p.rect(6, 2, 3, 15, P.STONE[3])
        p.rect(2, 6, 11, 3, P.STONE[3])
        p.vline(6, 2, 16, P.STONE[2])
    return finish(p), 7, 17


def cart():
    p = Pix(32, 22)
    p.rect(3, 6, 24, 9, P.WOOD[3])
    p.hline(3, 26, 6, P.WOOD[4])
    for x in (9, 21):
        p.ellipse(x, 16, 4.5, 4.5, P.WOOD[1])
        p.ellipse(x, 16, 2, 2, P.WOOD[3])
    p.line(27, 10, 31, 8, P.WOOD[2])
    sprinkle(p, 15, 5, 10, 2, P.SAND[3], 8, 4)
    return finish(p), 16, 21


def trough():
    p = Pix(26, 12)
    p.rect(1, 3, 24, 8, P.WOOD[2])
    p.rect(3, 4, 20, 3, P.WATER[3])
    return finish(p), 13, 11


def beehive():
    p = Pix(12, 16)
    for i, y in enumerate(range(3, 14, 3)):
        hw = 3 + min(i, 2)
        p.rect(6 - hw, y, hw * 2, 3, P.GOLD[3] if i % 2 else P.GOLD[2])
    p.set(6, 11, INK)
    return finish(p), 6, 15


def pumpkin():
    p = Pix(16, 14)
    shaded_blob(p, 8, 8, 6.5, 5, [P.EMBER[2], P.EMBER[3], P.EMBER[4], P.EMBER[5]], seed=2)
    p.vline(8, 4, 12, P.EMBER[2])
    p.vline(5, 5, 12, P.EMBER[3])
    p.rect(7, 1, 2, 3, P.GRASS[2])
    return finish(p), 8, 13


def windmill(frame):
    p = Pix(48, 64)
    for y in range(26, 63):
        hw = 7 + (y - 26) // 4
        p.hline(24 - hw, 24 + hw, y, P.BONE[3] if y % 5 else P.BONE[2])
    p.rect(20, 52, 8, 11, P.WOOD[1])
    p.rect(18, 20, 12, 8, P.RED[2])
    hub = (24, 24)
    for b in range(4):
        a = b * math.pi / 2 + frame * math.pi / 8
        x1 = int(hub[0] + math.cos(a) * 22)
        y1 = int(hub[1] + math.sin(a) * 22)
        p.line(hub[0], hub[1], x1, y1, P.WOOD[2])
        p.line(hub[0] + 1, hub[1], x1 + 1, y1, P.BONE[4])
    p.rect(23, 23, 3, 3, P.WOOD[1])
    return finish(p), 24, 62


def anvil():
    p = Pix(16, 12)
    p.rect(2, 2, 12, 3, P.STONE[2])
    p.hline(0, 3, 2, P.STONE[2])
    p.rect(5, 5, 6, 3, P.STONE[1])
    p.rect(3, 8, 10, 3, P.STONE[2])
    p.hline(2, 13, 2, P.STONE[4])
    return finish(p), 8, 11


def forge(frame):
    p = Pix(32, 34)
    p.rect(2, 10, 28, 23, P.STONE[1])
    p.rect(2, 10, 28, 3, P.STONE[2])
    p.rect(9, 16, 14, 11, INK)
    fire = [P.EMBER[3], P.EMBER[4], P.EMBER[5]]
    for x in range(10, 22):
        h = 3 + int((math.sin(x * 1.3 + frame * 2) + 1) * 2.5)
        for y in range(26 - h, 26):
            p.set(x, y, fire[min(2, (26 - y) // 2)])
    p.rect(12, 0, 8, 10, P.STONE[2])
    return finish(p), 16, 33


def mine_cart():
    p = Pix(20, 16)
    p.rect(2, 3, 16, 8, P.STONE[2])
    p.hline(2, 17, 3, P.STONE[4])
    sprinkle(p, 10, 3, 6, 1, P.GOLD[3], 4, 2)
    for x in (5, 15):
        p.ellipse(x, 12, 2.5, 2.5, P.STONE[1])
    return finish(p), 10, 15


def support_beam():
    p = Pix(28, 40)
    for x in (2, 23):
        p.rect(x, 4, 3, 36, P.WOOD[2])
    p.rect(0, 2, 28, 4, P.WOOD[3])
    p.hline(0, 27, 2, P.WOOD[4])
    return finish(p), 14, 39


def fire_frames(frame, kind):
    if kind == "campfire":
        p = Pix(18, 20)
        for (x0, x1) in ((3, 14), (4, 13)):
            p.line(x0, 17, x1, 13, P.WOOD[2])
            p.line(x1, 17, x0, 13, P.WOOD[1])
        cx, base = 9, 14
    else:
        p = Pix(14, 22)
        p.rect(3, 12, 8, 4, P.STONE[2])
        p.rect(6, 15, 2, 6, P.STONE[1])
        p.rect(4, 20, 6, 2, P.STONE[2])
        cx, base = 7, 12
    fire = [P.EMBER[3], P.EMBER[4], P.EMBER[5], P.LANTERN[5]]
    for i in range(7):
        x = cx - 3 + i
        h = 3 + int((math.sin(i * 1.7 + frame * 1.9) + 1) * 2.5) - abs(i - 3)
        for y in range(base - h, base):
            p.set(x, y, fire[min(3, (base - y) * 4 // max(1, h + 1))])
    return finish(p), cx, p.h - 1


def candles(frame):
    p = Pix(14, 12)
    for i, (x, h) in enumerate(((3, 6), (7, 8), (10, 5))):
        p.rect(x, 11 - h, 2, h, P.BONE[4])
        p.set(x, 10 - h, P.LANTERN[5] if (frame + i) % 2 else P.LANTERN[4])
        p.set(x, 9 - h, P.LANTERN[3] if (frame + i) % 2 else None)
    return finish(p), 7, 11


def sarcophagus():
    p = Pix(28, 18)
    p.rect(2, 5, 24, 12, P.STONE[2])
    p.rect(1, 3, 26, 4, P.STONE[3])
    p.hline(1, 26, 3, P.STONE[4])
    p.rect(10, 8, 8, 6, P.STONE[1])
    p.set(14, 10, P.LANTERN[3])
    return finish(p), 14, 17


def rift_tear(frame):
    p = Pix(20, 28)
    for y in range(2, 26):
        hw = int(math.sin((y - 2) / 24 * math.pi) * (5 + frame % 2))
        for x in range(10 - hw, 10 + hw + 1):
            p.set(x, y, P.VOID[0] if abs(x - 10) < hw - 1 else P.TEAL[4])
    for i in range(4):
        y = 4 + (i * 6 + frame * 2) % 20
        p.set(10 + (i % 3) - 1, y, P.VIOLET[5])
    return finish(p, False), 10, 27


def snowman():
    p = Pix(16, 22)
    shaded_blob(p, 8, 16, 6, 5, [P.ICE[2], P.ICE[3], P.ICE[4], P.WHITE], seed=1)
    shaded_blob(p, 8, 8, 4.5, 4, [P.ICE[2], P.ICE[3], P.ICE[4], P.WHITE], seed=2)
    p.set(7, 7, INK)
    p.set(9, 7, INK)
    p.set(8, 9, P.EMBER[4])
    p.rect(5, 2, 6, 2, INK)
    p.rect(6, 0, 4, 2, INK)
    p.hline(5, 11, 11, P.RED[3])
    return finish(p), 8, 21


def gift_pile():
    p = Pix(20, 14)
    for (x, y, w, h, c) in [(1, 6, 8, 7, P.RED[3]), (9, 4, 9, 9, P.TEAL[3]), (5, 1, 6, 6, P.GOLD[3])]:
        p.rect(x, y, w, h, c)
        p.vline(x + w // 2, y, y + h - 1, P.WHITE)
        p.hline(x, x + w - 1, y + h // 2, P.WHITE)
    return finish(p), 10, 13


def cocoon():
    p = Pix(12, 18)
    shaded_blob(p, 6, 10, 4.5, 7, P.SILK, seed=3)
    for y in range(4, 17, 3):
        p.hline(2, 9, y, P.SILK[1])
    p.vline(6, 0, 3, P.SILK[3])
    return finish(p), 6, 17


def tent():
    p = Pix(36, 30)
    for y in range(2, 28):
        hw = int((y - 2) * 0.68) + 1
        for x in range(18 - hw, 18 + hw + 1):
            p.set(x, y, P.RED[2] if x < 18 else P.RED[3])
    for y in range(14, 28):
        hw = int((y - 14) * 0.35)
        for x in range(18 - hw, 18 + hw + 1):
            p.set(x, y, INK)
    p.vline(18, 0, 3, P.WOOD[2])
    return finish(p), 18, 28


def banner():
    p = Pix(10, 30)
    p.vline(2, 0, 29, P.WOOD[2])
    for y in range(2, 16):
        p.hline(3, 8, y, P.RED[3] if y < 14 else P.RED[2])
    p.set(5, 7, P.LANTERN[4])
    p.set(6, 8, P.LANTERN[4])
    return finish(p), 2, 29


def chest(opened):
    p = Pix(16, 14)
    p.rect(1, 5, 14, 8, P.WOOD[3])
    p.rect(1, 9, 14, 1, P.GOLD[2])
    if opened:
        p.rect(1, 1, 14, 4, P.WOOD[2])
        p.rect(3, 4, 10, 2, INK)
    else:
        p.rect(1, 2, 14, 4, P.WOOD[4])
        p.hline(1, 14, 5, P.GOLD[2])
        p.rect(7, 5, 2, 3, P.GOLD[3])
    return finish(p), 8, 13


def bed():
    p = Pix(18, 26)
    p.rect(1, 2, 16, 23, P.WOOD[2])
    p.rect(2, 3, 14, 6, P.BONE[4])
    p.rect(2, 9, 14, 14, P.TEAL[3])
    p.hline(2, 15, 9, P.TEAL[4])
    return finish(p), 9, 25


def garden_bed():
    p = Pix(30, 14)
    p.rect(1, 3, 28, 10, P.WOOD[2])
    p.rect(2, 4, 26, 8, P.EARTH[1])
    for i in range(6):
        x = 4 + i * 4
        p.set(x, 6, P.GRASS[4])
        p.set(x - 1, 7, P.GRASS[3])
        p.set(x + 1, 7, P.GRASS[3])
        p.set(x, 5, [P.RED[3], P.LANTERN[3], P.PINK[3]][i % 3])
    return finish(p), 15, 13


def rocking_chair():
    p = Pix(12, 16)
    p.rect(3, 1, 2, 10, P.WOOD[2])
    p.rect(3, 8, 7, 2, P.WOOD[3])
    p.rect(8, 10, 2, 4, P.WOOD[2])
    p.line(1, 15, 10, 14, P.WOOD[1])
    return finish(p), 6, 15


def lantern_ground():
    p = Pix(10, 12)
    p.rect(2, 3, 6, 8, P.LANTERN[1])
    p.rect(3, 4, 4, 6, P.LANTERN[5])
    p.hline(1, 8, 2, INK)
    p.set(4, 1, INK)
    return finish(p), 5, 11


def portal(frame):
    p = Pix(32, 40)
    p.ellipse(16, 20, 13, 17, P.VOID[2])
    p.ellipse(16, 20, 10, 14, P.VIOLET[3])
    for i in range(10):
        a = i * math.pi / 5 + frame * 0.4
        r = 4 + (i % 3) * 3
        p.set(int(16 + math.cos(a) * r), int(20 + math.sin(a) * r * 1.3), P.VIOLET[5])
    p.rect(3, 36, 26, 4, P.STONE[2])
    return finish(p), 16, 39


# --- buildings -------------------------------------------------------------------------

def building(w, wall_h, roof_h, wall, roof, door=True, windows=2, chimney=False, extra=None, roof_style="gable", door_col=None):
    """A house seen from the front, roof tilted toward the camera."""
    h = wall_h + roof_h + 4
    p = Pix(w, h)
    top = 3
    eave = top + roof_h
    # roof
    for y in range(top, eave + 1):
        t = (y - top) / max(1, roof_h)
        inset = int((1 - t) * (w * 0.18)) if roof_style == "hip" else 0
        for x in range(1 + inset, w - 1 - inset):
            shingle = (x + (y // 3) * 2) % 6 == 0 or y % 3 == 0
            c = roof[2] if not shingle else roof[1]
            if y < top + 2:
                c = roof[3]
            if x < w // 2 and roof_style == "gable":
                c = lighter(c, 0.06)
            p.set(x, y, c)
    for x in range(0, w):
        p.set(x, eave, roof[0])
        p.set(x, eave + 1, darker(roof[0], 0.2))
    # walls
    for y in range(eave + 2, h - 1):
        for x in range(2, w - 2):
            c = wall[2]
            if x < 4:
                c = wall[1]
            elif x > w - 5:
                c = wall[3]
            if (y - eave) % 5 == 0 and wall is P.WOOD:
                c = wall[1]
            p.set(x, y, c)
    base_y = h - 2
    p.hline(2, w - 3, base_y, wall[0])
    if door:
        dw = 8 if w < 70 else 10
        dx = w // 2 - dw // 2
        for y in range(base_y - 12, base_y):
            for x in range(dx, dx + dw):
                p.set(x, y, door_col or P.WOOD[1])
        p.hline(dx, dx + dw - 1, base_y - 12, P.WOOD[0])
        p.set(dx + dw - 3, base_y - 6, P.GOLD[3])
    win_y = eave + 5
    if windows:
        slots = [w // 4 - 4, w - w // 4 - 4] if windows == 2 else [w // 6 - 3, w // 2 - 4 if not door else -100, w - w // 6 - 5, w // 3 - 2, w - w // 3 - 6]
        for wx in slots[:max(2, windows)]:
            if wx < 3 or wx > w - 10:
                continue
            p.rect(wx, win_y, 8, 7, P.WOOD[1])
            p.rect(wx + 1, win_y + 1, 6, 5, P.LANTERN[4])
            p.vline(wx + 4, win_y + 1, win_y + 5, P.WOOD[1])
            p.hline(wx + 1, wx + 6, win_y + 3, P.WOOD[1])
    if chimney:
        cx = int(w * 0.72)
        p.rect(cx, 0, 6, top + roof_h // 2, P.STONE[2])
        p.hline(cx - 1, cx + 6, 0, P.STONE[3])
    if extra:
        extra(p, w, h, eave, base_y)
    return finish(p), w // 2, h - 2


def _sign_board(colour, icon):
    def draw(p, w, h, eave, base):
        p.rect(w // 2 - 9, eave + 2, 18, 6, P.WOOD[3])
        p.rect(w // 2 - 2, eave + 3, 4, 4, colour)
        if icon:
            p.set(w // 2, eave + 4, icon)
    return draw


def houses():
    out = {}
    out["house_cottage"] = building(58, 20, 26, P.WOOD, P.RED, chimney=True)
    out["hearth_house"] = building(58, 20, 28, [rgba("6a4a3a"), rgba("8a6448"), rgba("b08a62"), rgba("caa478"), rgba("e0c494")],
                                   [rgba("2a3a5a"), rgba("3a5078"), rgba("4c6896"), rgba("6a88b4")], chimney=True)
    out["mirror_house"] = building(58, 20, 28, P.SILK, P.VIOLET, chimney=True)
    out["house_town"] = building(66, 24, 30, P.STONE, P.VIOLET, windows=2, chimney=True)
    out["house_shop"] = building(66, 24, 30, P.SAND, P.RED, extra=_sign_board(P.LANTERN[3], P.RED[3]))
    out["house_bank"] = building(66, 24, 30, P.STONE, P.GOLD, extra=_sign_board(P.GOLD[3], None))
    out["house_library"] = building(66, 24, 32, [rgba("4a3a5a"), rgba("5e4a72"), rgba("74608a"), rgba("8c78a2"), rgba("a490ba")], P.TEAL,
                                    extra=_sign_board(P.BONE[4], P.TEAL[2]))
    out["house_smith"] = building(66, 24, 28, P.STONE, [rgba("2a2a30"), rgba("3a3a44"), rgba("4c4c58"), rgba("62626e")], chimney=True,
                                  extra=_sign_board(P.STONE[4], INK))
    out["house_inn"] = building(82, 26, 32, P.WOOD, P.MOSS, windows=4, chimney=True, extra=_sign_board(P.LANTERN[4], P.WOOD[1]))
    out["town_hall"] = building(98, 30, 40, P.STONE, P.VIOLET, windows=4, roof_style="hip",
                                extra=lambda p, w, h, e, b: [p.rect(w // 2 - 6, 6, 12, 10, P.GOLD[2]), p.ellipse(w // 2, 11, 3, 3, P.BONE[4])])
    out["barn"] = building(82, 28, 32, P.RED, P.WOOD, windows=0,
                           extra=lambda p, w, h, e, b: [p.line(w // 2 - 6, b - 12, w // 2 + 6, b, P.WOOD[4]), p.line(w // 2 + 6, b - 12, w // 2 - 6, b, P.WOOD[4])])
    out["glasshouse"] = building(82, 22, 22, [rgba("4a7a6a"), rgba("7ab8a0"), rgba("a8e0c8"), rgba("c8f0e0"), rgba("e8fff4")],
                                 [rgba("5a8a7a"), rgba("8ac8b0"), rgba("b8f0d8"), rgba("e0fff0")], windows=4)
    out["dwarf_house"] = building(58, 18, 22, P.STONE, P.EARTH, chimney=True, door_col=P.GOLD[1])
    out["stilt_house"] = _stilt_house()
    out["silk_hut"] = _silk_hut()
    out["ash_hall"] = building(82, 28, 32, [rgba("1c1618"), rgba("2a2226"), rgba("3a3034"), rgba("4c4044"), rgba("625458")], P.EMBER,
                               windows=4, roof_style="hip", extra=_sign_board(P.EMBER[4], P.LANTERN[5]))
    out["snow_house"] = building(58, 18, 24, P.WOOD, [rgba("c8dcec"), rgba("dceaf6"), rgba("eef6ff"), rgba("ffffff")], chimney=True)
    out["crypt_gate"] = _gate(66, 18, P.STONE, INK)
    out["still_gate"] = _gate(82, 22, [rgba("6a5636"), rgba("86704a"), rgba("a48c5e"), rgba("c2aa78"), rgba("dcc894")], P.LANTERN[4])
    return out


def _stilt_house():
    p = Pix(58, 56)
    for x in (8, 22, 36, 50):
        p.rect(x, 34, 3, 21, P.WOOD[1])
    body, ax, ay = building(58, 16, 20, P.WOOD, P.MOSS, windows=2, chimney=False)
    p.paste(body, 0, 0)
    return p, 29, 54


def _silk_hut():
    p = Pix(50, 44)
    for y in range(2, 42):
        hw = int(math.sin(min(1, (y - 2) / 30) * math.pi / 2) * 22) + 1
        for x in range(25 - hw, 25 + hw + 1):
            k = (x - (25 - hw)) / (2 * hw)
            p.set(x, y, P.SILK[1] if k < 0.25 else P.SILK[3] if k > 0.7 else P.SILK[2])
    for y in range(6, 42, 5):
        p.hline(5, 44, y, P.SILK[1])
    p.ellipse(25, 38, 6, 7, INK)
    return finish(p), 25, 42


def _gate(w, h, ramp, glow):
    p = Pix(w, h + 30)
    for x in range(2, w - 2):
        for y in range(10, h + 28):
            p.set(x, y, ramp[2] if (x // 6 + y // 4) % 2 else ramp[3])
    p.rect(w // 2 - 12, 14, 24, h + 14, INK)
    p.ellipse(w // 2, 14, 12, 6, INK)
    p.rect(0, 6, w, 6, ramp[1])
    p.hline(0, w - 1, 6, ramp[4])
    p.set(w // 2, 20, glow)
    p.set(w // 2 - 1, 21, glow)
    p.set(w // 2 + 1, 21, glow)
    return finish(p), w // 2, h + 28


# --- the table ------------------------------------------------------------------------

def build(sprites, wanted):
    import home
    import isles
    import nightprops
    made = {}
    trees = {"tree_oak": "oak", "tree_pine": "pine", "tree_birch": "birch", "tree_fruit": "fruit", "tree_big": "big",
             "tree_mossy": "mossy", "tree_dead": "dead", "tree_willow": "willow", "tree_snow": "snow", "tree_crystal": "crystal",
             "tree_star": "star", "tree_mirror": "mirror", "tree_still": "still"}
    for name, kind in trees.items():
        made[name] = tree(kind)
    made["tree_grandmother"] = tree_grandmother()
    for b in ("bush", "bush_berry", "bush_thorn"):
        made[b] = bush(b)
    made["mushroom_big"] = mushroom("mushroom_big")
    made["mushroom_glow"] = mushroom("mushroom_glow")
    made["cactus"] = cactus()
    made["mangrove"] = mangrove()
    for i, n in enumerate(("flowers_a", "flowers_b", "flowers_c")):
        made[n] = decal_flowers(i)
    for n in ("lily", "mushroom_s", "pebbles", "leaves", "web", "rail_h", "rail_v"):
        made[n] = simple(n)
    for n in ("grass_tuft", "fern", "wheat", "cattail"):
        made[n] = sway_plant(n)
    for n in ("rock_s", "rock_l", "rock_mossy", "ore_rock", "lava_rock", "basalt"):
        made[n] = rock(n)
    for n in ("crystal_s", "crystal_l", "crystal_violet"):
        made[n] = crystal(n)
    made["ice_spike"] = ice_spike()
    made["stump"] = stump()
    made["log"] = log()
    made["bone_pile"] = bone_pile()
    for n in ("pillar", "pillar_broken", "end_pillar"):
        made[n] = pillar(n)
    made["clock_shard"] = clock_shard()
    made["statue"] = statue("statue")
    made["still_statue"] = statue("still_statue")
    made["frog_statue"] = frog_statue()
    for n in ("fence_h", "fence_v", "fence_post"):
        made[n] = fence(n)
    made["sign"] = sign()
    made["well"] = well()
    made["crate"] = crate()
    made["barrel"] = barrel()
    made["haybale"] = haybale()
    made["scarecrow"] = scarecrow()
    made["stall_fruit"] = stall("stall_fruit")
    made["stall_cloth"] = stall("stall_cloth")
    made["bench"] = bench()
    made["notice_board"] = notice_board()
    made["patrol_post"] = patrol_post()
    made["bell_tower"] = bell_tower()
    made["gravestone"] = grave("gravestone")
    made["grave_cross"] = grave("grave_cross")
    made["cart"] = cart()
    made["trough"] = trough()
    made["beehive"] = beehive()
    made["pumpkin"] = pumpkin()
    made["anvil"] = anvil()
    made["mine_cart"] = mine_cart()
    made["support_beam"] = support_beam()
    made["sarcophagus"] = sarcophagus()
    made["snowman"] = snowman()
    made["gift_pile"] = gift_pile()
    made["cocoon"] = cocoon()
    made["tent_red"] = tent()
    made["banner"] = banner()
    made["chest"] = chest(False)
    made["chest_open"] = chest(True)
    made["bed"] = bed()
    made["garden_bed"] = garden_bed()
    made["rocking_chair"] = rocking_chair()
    made["lantern_ground"] = lantern_ground()
    made["statue"] = statue("statue")
    made.update(houses())
    made.update(nightprops.made())
    made.update(isles.props_made())
    made.update(home.props_made())
    animated = {
        "lamp": lambda f: lamp(f), "lamp_hang": lambda f: lamp(f, True), "great_lantern": great_lantern, "fountain": fountain,
        "windmill": windmill, "forge": forge, "campfire": lambda f: fire_frames(f, "campfire"),
        "brazier": lambda f: fire_frames(f, "brazier"), "candles": candles, "obelisk": obelisk, "rift_tear": rift_tear, "portal": portal,
    }
    animated.update(nightprops.animated())
    animated.update(isles.props_animated())
    animated.update(home.props_animated())
    for name, frames in wanted.items():
        if name in animated:
            for f in range(frames):
                img, ox, oy = animated[name](f)
                sprites["p.%s.%d" % (name, f)] = (img.img, ox, oy)
            img, ox, oy = animated[name](0)
            sprites["p." + name] = (img.img, ox, oy)
            continue
        if name not in made:
            raise KeyError("no art for prop " + name)
        img, ox, oy = made[name]
        sprites["p." + name] = (img.img, ox, oy)
