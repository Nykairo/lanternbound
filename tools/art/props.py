"""Every prop in the world: trees, rocks, furniture, buildings. Drawn in code, top-down 3/4 view."""
import math

from px import Pix, rgba, darker, lighter, hash2, smooth_noise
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

def foliage(p, blobs, ramp, seed=0, size=3.6, rough=0.3):
    """A crown made of round clumps, back to front, each one covered in small bunches of leaves.
    blobs: (cx, cy, rx, ry). The light comes from the upper left."""
    n = len(ramp) - 1
    cy0 = min(b[1] - b[3] for b in blobs)
    cy1 = max(b[1] + b[3] for b in blobs)
    for bi, (cx, cy, rx, ry) in enumerate(blobs):
        for y in range(int(cy - ry - 2), int(cy + ry + 3)):
            for x in range(int(cx - rx - 2), int(cx + rx + 3)):
                dx, dy = (x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry
                d = dx * dx + dy * dy
                if d > 1 + (smooth_noise(x, y, 2.6, seed + bi) - 0.5) * rough:
                    continue
                # which bunch of leaves this is, and where on it
                gx, gy = x / size, y / (size * 0.85)
                best = None
                for iy in range(int(math.floor(gy)) - 1, int(math.floor(gy)) + 2):
                    for ix in range(int(math.floor(gx)) - 1, int(math.floor(gx)) + 2):
                        px_ = ix + 0.2 + 0.6 * hash2(ix, iy, seed + 40 + bi)
                        py_ = iy + 0.2 + 0.6 * hash2(ix, iy, seed + 50 + bi)
                        q = (gx - px_) ** 2 + (gy - py_) ** 2
                        if best is None or q < best[0]:
                            best = (q, gx - px_, gy - py_, hash2(ix, iy, seed + 60))
                light = 0.56 - dx * 0.26 - dy * 0.36 + (cy1 - y) / (cy1 - cy0) * 0.12 - 0.06
                light += (best[3] - 0.5) * 0.16 - (best[1] + best[2]) * 0.2
                if d > 0.74:
                    light -= 0.12 if dx + dy > 0 else 0.02
                p.set(x, y, ramp[int(max(0, min(n, round(light * n))))])


def bole(p, x, y0, y1, w, r=P.WOOD, roots=True):
    """A trunk with bark on it, spreading where it meets the ground."""
    for y in range(y0, y1 + 1):
        spread = 1 if roots and y >= y1 - 1 else 0
        for xx in range(x - spread, x + w + spread):
            t = (xx - x + 0.5) / w
            k = 3 if t < 0.3 else 2 if t < 0.75 else 1
            if smooth_noise(xx * 2, y * 0.6, 2, 5) > 0.72:
                k = max(0, k - 1)
            p.set(xx, y, r[min(k, len(r) - 1)])
    if roots:
        p.set(x - 2, y1, r[2])
        p.set(x + w + 1, y1, r[0])


def shade_under(p, y0, y1, much=0.45):
    """The crown throws its shadow on the top of the trunk."""
    for y in range(y0, y1 + 1):
        for x in range(p.w):
            c = p.get(x, y)
            if c[3]:
                p.set(x, y, darker(c, much * (1 - (y - y0) / (y1 - y0 + 1.0))))


def conifer(snowy):
    p = Pix(34, 52)
    ax = 17
    bole(p, ax - 2, 40, 50, 4)
    shade_under(p, 40, 46, 0.6)
    r = P.LEAF if not snowy else [rgba("16302c"), rgba("20483c"), rgba("2f6650"), rgba("478464"), rgba("6aa680"), rgba("94c4a0")]
    white = [rgba("a8c0dc"), rgba("cfe0f0"), rgba("eef6ff"), P.WHITE]
    # skirts of needles, the lowest first
    for i, (top, low, half) in enumerate(((25, 43, 14.5), (17, 34, 11.5), (9, 25, 8.6), (2, 16, 5.6))):
        for y in range(top, low + 2):
            t = (y - top) / (low - top)
            w = half * min(1, t) ** 0.85
            for x in range(int(ax - w - 1), int(ax + w + 2)):
                d = (x - ax) / max(1.0, half)
                # the hem hangs in points
                hem = low + 1 - (abs((x - ax + i * 2) % 5 - 2)) * 0.9 - abs(d) * 1.5
                if abs(x - ax) > w or y > hem:
                    continue
                k = 3.3 - d * 1.9 - t * 1.2 + (hash2(x // 2, y // 2, 7 + i) - 0.5) * 1.1
                if y > hem - 1.5:
                    k -= 0.8
                c = r[int(max(0, min(5, round(k))))]
                if snowy and (t < 0.34 + 0.2 * smooth_noise(x, i, 3, 9) or t < 0.66 and d < -0.1 and hash2(x // 3, y // 2, 11) > 0.62):
                    c = white[int(max(0, min(3, round(2.8 - d * 1.6 - t))))]
                p.set(x, y, c)
    if snowy:
        for x in range(ax - 4, ax + 6):
            p.set(x, 50, white[2])
    return finish(p), ax, 51


def tree(kind):
    if kind in ("pine", "snow"):
        return conifer(kind == "snow")
    p = Pix(36, 50)
    ax, foot = 18, 48
    leaf = {"oak": P.LEAF, "fruit": P.LEAF, "big": P.LEAF, "still": P.STILL,
            "mossy": [rgba("222f1c"), rgba("34461f"), rgba("4d632a"), rgba("6b8236"), rgba("8fa548"), rgba("b8c566")],
            "birch": [rgba("23492e"), rgba("326a38"), rgba("4a8a42"), rgba("6cab50"), rgba("97ca66"), rgba("c6e48c")],
            "willow": [rgba("23402e"), rgba("315738"), rgba("447342"), rgba("5f914e"), rgba("82b060"), rgba("aacb7e")],
            "crystal": P.TEAL, "star": P.VIOLET,
            "mirror": [rgba("5a6a80"), rgba("7f8fa6"), rgba("a4b4c8"), rgba("c8d5e4"), rgba("e4edf6"), rgba("ffffff")],
            "dead": P.STILL}[kind]
    bark = [rgba("8a8680"), rgba("b8b4aa"), rgba("e4e0d6"), rgba("fbf9f2")] if kind == "birch" else P.STILL if kind in ("still", "dead") else P.WOOD
    if kind == "dead":
        bole(p, ax - 2, 26, foot, 4, bark)
        for (x0, y0, x1, y1, w) in ((ax - 1, 28, ax - 10, 14, 2), (ax + 1, 27, ax + 9, 11, 2), (ax - 6, 20, ax - 13, 18, 1), (ax + 5, 18, ax + 13, 16, 1),
                                    (ax, 28, ax + 1, 8, 2), (ax - 8, 16, ax - 8, 9, 1), (ax + 1, 16, ax - 3, 9, 1), (ax + 8, 13, ax + 12, 8, 1)):
            for i in range(w):
                p.line(x0 + i, y0, x1 + i, y1, bark[3 if i == 0 and w > 1 else 2])
        p.set(ax - 1, 36, INK)
        p.set(ax, 36, INK)
        p.set(ax - 1, 37, INK)
        return finish(p), ax, foot + 1
    big = kind == "big"
    bole(p, ax - (3 if big else 2), 28, foot, 6 if big else 4, bark)
    if kind == "birch":
        for (x, y) in ((ax - 2, 33), (ax - 1, 33), (ax, 37), (ax + 1, 37), (ax - 2, 41), (ax - 1, 41), (ax, 44)):
            p.set(x, y, rgba("3a3440"))
    shade_under(p, 28, 36)
    p.line(ax - 1, 34, ax - 6, 28, bark[1])
    p.line(ax + 1, 33, ax + 6, 27, bark[0])
    seed = sum(map(ord, kind)) % 50
    if big:
        blobs = [(ax, 17, 16, 14.5), (ax - 9, 24, 7.5, 6.5), (ax + 9, 23, 7.5, 6.5), (ax - 2, 13, 10.5, 9), (ax + 1, 25, 7, 5.5)]
    elif kind == "birch":
        blobs = [(ax, 17, 11.5, 14), (ax - 6, 22, 6.5, 6), (ax + 6, 21, 6.5, 6), (ax - 1, 12, 7.5, 7.5)]
    else:
        blobs = [(ax, 18, 13.5, 12), (ax - 7, 23, 7, 6), (ax + 7, 22, 7, 6), (ax - 2, 14, 9, 7.5), (ax + 1, 25, 6, 4.6)]
    foliage(p, blobs, leaf, seed)
    if kind == "fruit":
        for i, (x, y) in enumerate(((10, 15), (17, 10), (24, 16), (13, 23), (21, 22), (27, 23), (17, 28), (8, 24))):
            c = P.RED if i % 3 else P.LANTERN
            p.rect(x, y, 2, 2, c[3])
            p.set(x, y, c[4])
            p.set(x + 1, y + 1, c[2])
            p.set(x + 1, y - 1, P.LEAF[1])
    if kind == "mossy":
        for i in range(9):
            x = ax - 12 + i * 3
            n = 3 + int(hash2(i, 2, 2) * 7)
            for k in range(n):
                y = 27 - abs(x - ax) // 4 + k
                p.set(x, y, leaf[3 if k % 3 else 4])
                p.set(x + 1, y, leaf[2]) if k < n - 2 else None
    if kind == "willow":
        for i in range(14):
            x = ax - 14 + i * 2 + (i > 6)
            top = 16 + int(abs(x - ax) * 0.45)
            n = 14 + int(hash2(i, 5, 5) * 8)
            for k in range(n):
                xx = x + (1 if k > n * 0.6 and i % 2 else 0)
                p.set(xx, top + k, leaf[4 if k % 4 == 0 else 3 if x < ax + 3 else 2])
                if k % 3 == 1:
                    p.set(xx + 1, top + k, leaf[2])
    if kind == "crystal":
        for (x, y) in ((9, 14), (15, 8), (22, 12), (12, 21), (24, 20), (18, 16)):
            p.line(x, y, x + 2, y - 3, P.TEAL[5])
            p.set(x + 2, y - 4, P.WHITE)
    if kind == "star":
        for (x, y) in ((10, 13), (17, 8), (25, 14), (13, 22), (22, 21), (18, 27)):
            p.set(x, y, P.LANTERN[5])
            for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                p.set(x + dx, y + dy, P.LANTERN[4])
    if kind == "mirror":
        for i in range(4):
            p.line(ax - 10 + i * 5, 24, ax - 5 + i * 5, 11, P.WHITE)
    return finish(p), ax, foot + 1


def tree_grandmother():
    p = Pix(104, 124)
    ax, foot = 52, 121
    # thick roots, the outer ones first, then the trunk they run up into
    for (side, reach, low, thick) in ((-1, 32, 0, 7), (1, 34, 0, 7), (-1, 22, 1, 8), (1, 23, 1, 8), (-1, 11, 2, 8), (1, 11, 2, 8)):
        for i in range(60):
            t = i / 59.0
            x = ax + side * (8 + (reach - 8) * t ** 1.5)
            y = foot - 26 + 25 * math.sqrt(t) + low
            w = thick * (1 - t * 0.7) / 2 + 0.6
            for dy in range(int(-w), int(w) + 2):
                for dx in range(int(-w), int(w) + 1):
                    k = 2.7 - (dx + dy) / (w + 1) * 0.8 - (0.5 if side > 0 else 0)
                    if y + dy <= foot:
                        p.set(int(x + dx), int(y + dy), P.WOOD[int(max(0, min(4, round(k))))])
    for y in range(56, foot - 6):
        half = 11 + max(0, y - 92) * 0.35 + (1.2 if y < 66 else 0)
        for x in range(int(ax - half), int(ax + half) + 1):
            d = (x - ax) / half
            groove = smooth_noise(x * 1.5, y * 0.22, 2.6, 9)
            k = 2.6 - d * 1.2 - (1.0 if groove > 0.68 else -0.4 if groove < 0.3 else 0)
            p.set(x, y, P.WOOD[int(max(0, min(4, round(k))))])
    for (x, y) in ((ax - 9, 104), (ax - 8, 103), (ax - 10, 106), (ax + 6, 112), (ax + 7, 111), (ax - 22, 117), (ax - 21, 116), (ax + 20, 117)):
        for (dx, dy) in ((0, 0), (1, 0), (0, 1), (-1, 0)):
            p.set(x + dx, y + dy, P.MOSS[3 if dy == 0 else 2])
    shade_under(p, 60, 84, 0.5)
    foliage(p, [(ax, 36, 48, 32), (ax - 31, 48, 19, 14), (ax + 31, 46, 19, 14), (ax - 16, 24, 21, 16), (ax + 15, 26, 21, 15),
                (ax - 11, 52, 19, 12), (ax + 14, 54, 18, 11), (ax, 15, 19, 11.5)], P.LEAF, 9, 4.6, 0.25)
    sprinkle(p, ax, 36, 40, 26, P.LANTERN[4], 16, 31)
    return finish(p), ax, foot


def bush(kind):
    p = Pix(20, 18)
    ramp = {"bush": P.LEAF, "bush_berry": P.LEAF, "bush_thorn": [rgba("1e2420"), rgba("2c3628"), rgba("3e4a32"), rgba("566040"), rgba("707a50")]}[kind]
    foliage(p, [(10, 11, 8.6, 6.4), (6.5, 12, 5, 4.4), (13.5, 12, 5, 4.4), (9.5, 7.5, 5.5, 4)], ramp + [lighter(ramp[-1], 0.2)] if len(ramp) < 6 else ramp, 7, 3.2)
    if kind == "bush_berry":
        for (x, y) in ((5, 10), (10, 6), (14, 10), (8, 13), (12, 14), (16, 13)):
            p.set(x, y, P.RED[4])
            p.set(x + 1, y, P.RED[3])
            p.set(x, y + 1, P.RED[2])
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


def mangrove():
    p = Pix(32, 40)
    for i in range(6):
        x0 = 5 + i * 4.4
        bend = 1 if x0 < 16 else -1
        p.line(15, 22, x0 + bend, 31, P.WOOD[3 if i < 3 else 2])
        p.line(x0 + bend, 31, x0, 38, P.WOOD[2 if i < 3 else 1])
        p.line(16, 23, x0 + bend + 1, 32, P.WOOD[1])
    bole(p, 14, 16, 26, 4, roots=False)
    shade_under(p, 16, 24)
    foliage(p, [(16, 12, 13, 9.5), (9, 15, 7, 5.5), (23, 14, 7, 5.5), (15, 8, 8.5, 6)],
            [rgba("222f1c"), rgba("34461f"), rgba("4d632a"), rgba("6b8236"), rgba("8fa548"), rgba("b8c566")], 12)
    return finish(p), 16, 39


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
        # spokes that don't quite match, threads that sag between them
        p = Pix(30, 30)
        spokes = [(k * math.pi / 5 + (hash2(k, 1, 6) - 0.5) * 0.35, 11 + hash2(k, 2, 6) * 3.4) for k in range(10)]
        for (a, r) in spokes:
            p.line(15, 15, 15 + math.cos(a) * r, 15 + math.sin(a) * r * 0.86, rgba("e4e2ee", 150))
        for step in (0.26, 0.45, 0.64, 0.84):
            for k in range(10):
                (a0, r0), (a1, r1) = spokes[k], spokes[(k + 1) % 10]
                if hash2(k, int(step * 100), 3) < 0.12:
                    continue
                x0, y0 = 15 + math.cos(a0) * r0 * step, 15 + math.sin(a0) * r0 * step * 0.86
                x1, y1 = 15 + math.cos(a1) * r1 * step, 15 + math.sin(a1) * r1 * step * 0.86
                # each thread hangs in toward the middle
                mx, my = (x0 + x1) / 2 * 0.9 + 1.5, (y0 + y1) / 2 * 0.9 + 1.5
                p.line(x0, y0, mx, my, rgba("dcdae8", 120))
                p.line(mx, my, x1, y1, rgba("dcdae8", 120))
        for (x, y) in ((9, 11), (20, 18), (17, 8)):
            p.set(x, y, rgba("ffffff", 230))
        return p, 15, 20
    if name in ("rail_h", "rail_v"):
        # two rails on sleepers, from edge to edge
        for i in range(16):
            for j in range(16):
                rail = {4: P.STONE[5], 5: P.STONE[2], 11: P.STONE[5], 12: P.STONE[2]}.get(j)
                c = rail
                if rail is None and 2 <= j <= 14 and i % 8 in (2, 3, 4):
                    c = P.WOOD[3 if i % 8 == 2 else 2 if i % 8 == 3 else 1]
                if c is not None:
                    p.set(*((i, j) if name == "rail_h" else (j, i)), c)
        return p, 8, 15
    raise KeyError(name)


# --- rocks, crystals, odd stones --------------------------------------------------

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


def candles(frame):
    p = Pix(14, 12)
    for i, (x, h) in enumerate(((3, 6), (7, 8), (10, 5))):
        p.rect(x, 11 - h, 2, h, P.BONE[4])
        p.set(x, 10 - h, P.LANTERN[5] if (frame + i) % 2 else P.LANTERN[4])
        p.set(x, 9 - h, P.LANTERN[3] if (frame + i) % 2 else None)
    return finish(p), 7, 11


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


# --- the table ------------------------------------------------------------------------

def leaning(p, push):
    """The same plant with the wind in it: everything from the crown up moved over by a pixel."""
    rows = [sum(1 for x in range(p.w) if p.p[x, y][3]) for y in range(p.h)]
    wide = max(rows)
    # the crown ends where the picture gets thin; grass has no trunk, so there the upper half bends
    foot = max(y for y in range(p.h) if rows[y] > wide * 0.5)
    if p.h < 30 or foot > p.h * 0.8:
        foot = p.h * 9 // 20
    out = Pix(p.w + 2, p.h)
    for y in range(p.h):
        for x in range(p.w):
            if p.p[x, y][3]:
                out.p[x + 1 + (push if y <= foot else 0), y] = p.p[x, y]
    return out


def build(sprites, wanted, swaying=()):
    import home
    import houses
    import isles
    import nightprops
    import sagaprops
    import things
    made = {}
    trees = {"tree_oak": "oak", "tree_pine": "pine", "tree_birch": "birch", "tree_fruit": "fruit", "tree_big": "big",
             "tree_mossy": "mossy", "tree_dead": "dead", "tree_willow": "willow", "tree_snow": "snow", "tree_crystal": "crystal",
             "tree_star": "star", "tree_mirror": "mirror", "tree_still": "still"}
    for name, kind in trees.items():
        made[name] = tree(kind)
    made["tree_grandmother"] = tree_grandmother()
    for b in ("bush", "bush_berry", "bush_thorn"):
        made[b] = bush(b)
    for n in ("mushroom_big", "mushroom_glow"):
        made[n] = mushroom(n)
    made["mangrove"] = mangrove()
    for n in ("lily", "mushroom_s", "pebbles", "leaves", "web", "rail_h", "rail_v"):
        made[n] = simple(n)
    made["bone_pile"] = bone_pile()
    made["clock_shard"] = clock_shard()
    made["snowman"] = snowman()
    made["gift_pile"] = gift_pile()
    made["cocoon"] = cocoon()
    animated = {"candles": candles, "obelisk": obelisk, "rift_tear": rift_tear, "windmill": houses.windmill}
    for part in (things.made(), houses.made(), nightprops.made(), isles.props_made(), home.props_made(), sagaprops.made()):
        made.update(part)
    for part in (things.animated(), nightprops.animated(), isles.props_animated(), home.props_animated(), sagaprops.animated()):
        animated.update(part)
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
        for shape in [name] + sorted(m for m in made if m.startswith(name + "~")):
            img, ox, oy = made[shape]
            sprites["p." + shape] = (img.img, ox, oy)
            if name in swaying:
                for f, push in enumerate((0, 1, -1)):
                    sprites["p.%s.%d" % (shape, f)] = (leaning(img, push).img, ox + 1, oy)
    sagaprops.greyed(sprites)
