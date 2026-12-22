"""Ground tiles: textures, ragged edges between terrains, cliffs, water and shore foam."""
import math

from px import Pix, rgba, mix, darker, lighter, hash2, smooth_noise
import palette as P

T = 16


def ramp(*hexes):
    return [rgba(h) for h in hexes]


# base ramps per terrain (dark to light)
RAMPS = {
    "grass": P.GRASS[1:],
    "dirt": P.EARTH[1:],
    "path": ramp("8a6a48", "a8835a", "c49f70", "dcbd8c", "efd9ac"),
    "cobble": P.STONE[1:],
    "sand": P.SAND,
    "farmland": ramp("3a2420", "52322a", "6c4434", "865840"),
    "planks": P.WOOD,
    "stone": P.STONE[1:],
    "moss": P.MOSS,
    "mud": ramp("2e2420", "45352c", "5c4838", "786048"),
    "snow": ramp("9fb4d0", "c2d4e8", "dce8f4", "f0f6fc", "ffffff"),
    "ice": P.ICE,
    "crystal": P.CRYSTAL,
    "bone": P.BONE,
    "endstone": ramp("9c9264", "bdb27c", "d8cd94", "ece2aa", "f8f2cc"),
    "ash": ramp("1e1a20", "2e282e", "423a40", "5a5056", "766a6e"),
    "rift": ramp("2a1c44", "3e2a62", "583c80", "6c5ca0", "8a86c4"),
    "carpet": P.RED,
    "water": P.WATER,
    "deep": ramp("0c1630", "122042", "18305a", "1e4472", "2c6090"),
    "lava": ramp("6a1410", "a32514", "d9481a", "f5862a", "ffc25a", "fff0a0"),
}

# tile set flavours: (terrain, set) -> ramp override
SET_RAMPS = {
    ("grass", "town"): ramp("1f4636", "2d5c3e", "3e7546", "568c4c", "79a85a"),
    ("grass", "forest"): ramp("16352c", "1f4a34", "2b603b", "3e7a42", "5c9a4c"),
    ("grass", "lune"): ramp("14283c", "1c3a4c", "26505c", "34686a", "4c8a7c"),
    ("moss", "lune"): ramp("18263a", "22364a", "2e4a58", "3e6268", "568278"),
    ("grass", "swamp"): ramp("26331e", "354526", "48592e", "5e6e38", "7a8646"),
    ("grass", "rift"): ramp("1c2c44", "24405a", "305a70", "467a86", "6aa09c"),
    ("dirt", "silk"): ramp("3a3444", "4e4858", "665e70", "807888", "a098a6"),
    ("stone", "mine"): ramp("3a2c2a", "523e38", "6c5448", "886a58", "a8886c"),
    ("stone", "cinder"): ramp("1c1618", "2a2226", "3a3034", "4c4044", "625458"),
    ("stone", "crypt"): ramp("262838", "34384a", "464c5e", "5c6274", "7a8090"),
    ("stone", "still"): ramp("8a7650", "a89060", "c8ae78", "e2cc94", "f6e8bc"),
    ("cobble", "still"): ramp("8a6a38", "a8844a", "c8a25c", "e2c070", "f6dc94"),
    ("carpet", "still"): ramp("6b4612", "a06d1a", "d19b2c", "f2cb52", "fff0a3"),
    ("stone", "void"): ramp("2a2040", "3a2c54", "4c3c6a", "62507e", "7c6a96"),
    ("stone", "crystal"): ramp("1e2450", "2a3466", "38467e", "4c5c96", "6676b0"),
    # --- the Night Road: every hour its own ground ---
    ("stone", "stair"): ramp("2a2440", "3a3456", "4c4670", "625c8a", "7e78a6"),
    ("cobble", "stair"): ramp("3a2a3a", "523a4e", "6c4e64", "88647a", "a87e94"),
    ("grass", "table"): ramp("1e2e2a", "283e34", "34503c", "466646", "5e8050"),
    ("path", "table"): ramp("8a7a6a", "a8967e", "c4b296", "dccaa8", "f0e2c4"),
    ("planks", "table"): ramp("3a2418", "52321e", "6c4426", "88582e", "a6703a"),
    ("sand", "book"): ramp("a89a7a", "c4b48e", "dccca4", "ece0bc", "f8f0d8"),
    ("path", "book"): ramp("5a5248", "746a5e", "8e8476", "aaa090", "c4bcaa"),
    ("planks", "book"): ramp("4a3a2e", "64503e", "7e6650", "9a7e64", "b8987a"),
    ("sand", "dream"): ramp("a88aa0", "c4a4b8", "dcc0d0", "eed8e4", "fcf0f6"),
    ("moss", "owl"): ramp("14222a", "1c3036", "26403e", "34544a", "4a6c58"),
    ("grass", "owl"): ramp("16282c", "1e3836", "2a4a3e", "3a5e48", "527a56"),
    ("path", "owl"): ramp("3a3430", "4e4640", "665c52", "807464", "9c8e78"),
    ("cobble", "market"): ramp("2a2238", "3a3050", "4c4068", "625488", "7c6ca6"),
    ("stone", "gulf"): ramp("0c0a12", "16121e", "221c2c", "30283c", "40364e"),
    ("mud", "belly"): ramp("3a1a22", "52242e", "6c303a", "883e48", "a8505a"),
    ("grass", "belly"): ramp("3a2a1e", "4e3a26", "665030", "80683c", "9c824c"),
    ("path", "belly"): ramp("5a2a30", "74363e", "8e4650", "a85a62", "c47478"),
    ("stone", "mill"): ramp("5a5450", "746c66", "8e8680", "aaa29a", "c8c0b8"),
    ("planks", "mill"): ramp("4a2e1a", "664024", "80542e", "9c6a3a", "b88448"),
    ("path", "mill"): ramp("6a625a", "847a70", "a09488", "bcb0a2", "d8ccbe"),
    ("dirt", "worry"): ramp("2a2630", "3a3442", "4c4656", "625a6c", "7c7486"),
    ("grass", "worry"): ramp("2a2e2a", "363c34", "464e42", "586252", "6e7a66"),
    ("path", "worry"): ramp("3e3a44", "524c58", "686070", "807888", "9a92a2"),
    ("snow", "rime"): ramp("4a5a7a", "6a7e9e", "94a8c4", "c4d4e8", "eef4fc"),
    ("ice", "rime"): ramp("3a6a98", "5a8ab8", "8ab4dc", "bcdcf4", "eaf6ff"),
    ("path", "rime"): ramp("5a6a80", "74869e", "92a4ba", "b2c2d4", "d4e0ec"),
    ("stone", "rime"): ramp("4a5868", "627284", "7e8ea0", "9eaebe", "c2ced8"),
    ("grass", "choir"): ramp("1c2c3a", "24384a", "30485a", "40606e", "58808a"),
    ("stone", "choir"): ramp("5a5a6a", "74748a", "8e8ea6", "aaaac0", "c8c8da"),
    ("path", "choir"): ramp("6a6474", "847e8e", "a09aa8", "bcb6c4", "d8d2de"),
    ("endstone", "dawn"): ramp("6a3a4a", "8a4e5e", "aa6a76", "c88a90", "e8b0b0"),
    ("stone", "dawn"): ramp("5a4a5a", "76607a", "947a96", "b298b2", "d0b8ce"),
    ("path", "dawn"): ramp("8a6a38", "a8844a", "c8a25c", "e2c070", "f6dc94"),
    # indoors, at Hearth House
    ("planks", "home"): ramp("54321e", "7a4a2a", "94603a", "ab744a", "c28c5c"),
}

# water with a colour of its own in some of the night's places (three frames each)
SET_WATER = {
    ("water", "book"): ramp("0c0a1e", "16143a", "22205a", "34327c", "4e4ca0", "8a88d0"),
    ("water", "dream"): ramp("2a1e4a", "3a2c66", "4c3c84", "6a58a8", "9a88d0", "d8c8f8"),
    ("deep", "dream"): ramp("1a1236", "241a4a", "30245e", "403274", "58489a", "9a88d0"),
    ("water", "belly"): ramp("1e3a12", "2a5418", "3a701e", "4e8c26", "70b03a", "b8f070"),
    ("water", "mill"): ramp("1a2a3a", "22384e", "2c4a64", "3a5e7c", "52789a", "9ab8d0"),
}

WALLS = {
    "cliff": (P.EARTH, P.GRASS),
    "rockwall": (P.STONE, P.STONE),
    "hedge": (P.LEAF, P.LEAF),
}

SET_WALLS = {
    ("rockwall", "mine"): (ramp("2a201e", "3e302a", "564236", "705844", "8c7056"), None),
    ("rockwall", "cinder"): (ramp("140e10", "221a1c", "322628", "463438", "5a464a"), None),
    ("rockwall", "crystal"): (ramp("161a3c", "20285a", "2c3874", "3c4c90", "5466ac"), None),
    ("rockwall", "crypt"): (ramp("1a1c28", "262a3a", "343a4c", "464e62", "5e667a"), None),
    ("rockwall", "silk"): (ramp("2a2632", "3a3444", "4c4658", "625a6e", "7c7488"), None),
    ("rockwall", "still"): (ramp("6a5636", "86704a", "a48c5e", "c2aa78", "dcc894"), None),
    ("hedge", "snow"): (ramp("2c4a5a", "3c6070", "52788a", "c8dcec", "f2f8ff"), None),
    ("hedge", "lune"): (ramp("102030", "182e40", "223e50", "2e5262", "426a76"), None),
    ("hedge", "rift"): (ramp("1c1838", "2a2650", "3a366a", "4e4c86", "6a68a4"), None),
    # the Night Road
    ("rockwall", "stair"): (ramp("1a1628", "26203a", "342c4e", "463c66", "5c5080"), None),
    ("hedge", "table"): (ramp("1a2a24", "22382e", "2c4838", "3a5a44", "4e7052"), None),
    ("hedge", "book"): (ramp("2a3a2a", "3a4e38", "4e6648", "668058", "82a06c"), None),
    ("hedge", "dream"): (ramp("2a2048", "3a2e60", "4c3e7a", "62549a", "7e70b8"), None),
    ("hedge", "owl"): (ramp("0e1a1c", "162628", "20343a", "2c464a", "3e5e5e"), None),
    ("rockwall", "market"): (ramp("1e1828", "2a2238", "382e4a", "4a3e60", "5e5078"), None),
    ("rockwall", "gulf"): (ramp("06050a", "0e0b14", "18141e", "221c2a", "2e2638"), None),
    ("rockwall", "belly"): (ramp("2a0e14", "3e1620", "561e2a", "702836", "8e3644"), None),
    ("rockwall", "mill"): (ramp("3a1410", "5a2218", "7a3222", "9a4430", "b85a40"), None),
    ("hedge", "worry"): (ramp("1a1620", "26202e", "342c3e", "443a50", "584c66"), None),
    ("hedge", "rime"): (ramp("2c4a5a", "3c6070", "52788a", "c8dcec", "f2f8ff"), None),
    ("rockwall", "choir"): (ramp("2e2e3a", "40404e", "545466", "6c6c80", "88889c"), None),
    ("rockwall", "dawn"): (ramp("3a2232", "502e44", "683c58", "824c6e", "a06488"), None),
    ("rockwall", "home"): (ramp("1e1218", "2a1a1c", "3b2422", "4e302a", "643f34"), None),
}


def pnoise(x, y, cells, seed):
    """Value noise on a lattice that wraps every tile, so neighbouring tiles join without seams."""
    size = T / cells
    gx, gy = x / size, y / size
    ix, iy = int(math.floor(gx)), int(math.floor(gy))
    fx, fy = gx - ix, gy - iy
    fx = fx * fx * (3 - 2 * fx)
    fy = fy * fy * (3 - 2 * fy)
    x0, y0 = ix % cells, iy % cells
    x1, y1 = (ix + 1) % cells, (iy + 1) % cells
    v00 = hash2(x0, y0, seed)
    v10 = hash2(x1, y0, seed)
    v01 = hash2(x0, y1, seed)
    v11 = hash2(x1, y1, seed)
    top = v00 + (v10 - v00) * fx
    bot = v01 + (v11 - v01) * fx
    return top + (bot - top) * fy


def fbm(x, y, seed):
    return pnoise(x, y, 2, seed) * 0.55 + pnoise(x, y, 4, seed + 1) * 0.3 + pnoise(x, y, 8, seed + 2) * 0.15


def _ramp(name, tileset):
    return SET_RAMPS.get((name, tileset)) or SET_WATER.get((name, tileset)) or RAMPS[name]


def _shade(r, v):
    """v in 0..1 picks a colour along the ramp."""
    v = max(0.0, min(0.999, v))
    return r[int(v * len(r))]


def texture(name, variant, tileset=None, frame=0):
    r = _ramp(name, tileset)
    p = Pix(T, T)
    seed = variant * 97 + (sum(map(ord, tileset)) % 7 if tileset else 0)
    for y in range(T):
        for x in range(T):
            n = fbm(x, y, seed + 3) * 0.85 + hash2(x, y, seed) * 0.15
            p.set(x, y, _shade(r, 0.22 + n * 0.5))
    fn = DETAIL.get(name)
    if fn:
        fn(p, r, variant, frame)
    return p


def _blades(p, r, v, f):
    for i in range(3 + v):
        x = int(hash2(i, v, 3) * 15)
        y = int(hash2(i, v, 4) * 14) + 1
        p.set(x, y, r[-2])
        p.set(x, y + 1, r[-3])
        if hash2(i, v, 5) > 0.6:
            p.set(x + 1, y, r[-1])
    for i in range(2):
        x = int(hash2(i, v, 8) * 15)
        y = int(hash2(i, v, 9) * 15)
        p.set(x, y, r[0])


def _pebbles(p, r, v, f, n=4):
    for i in range(n + v % 3):
        x = int(hash2(i, v, 11) * 14) + 1
        y = int(hash2(i, v, 12) * 14) + 1
        p.set(x, y, r[-1])
        p.set(x + 1, y, r[-2])
        p.set(x, y + 1, r[0])


def _path(p, r, v, f):
    _pebbles(p, r, v, f, 3)
    for i in range(3):
        y = int(hash2(i, v, 21) * 15)
        x0 = int(hash2(i, v, 22) * 10)
        for x in range(x0, x0 + 4):
            p.set(x, y, r[1])


def _cobble(p, r, v, f):
    # rounded stones in a staggered grid with dark mortar
    for row in range(3):
        oy = row * 6 - 1
        off = (row % 2) * 4 + v
        for col in range(-1, 3):
            ox = col * 8 + off
            shade = 0.35 + hash2(col, row, v) * 0.4
            for y in range(1, 5):
                for x in range(1, 7):
                    if (x in (1, 6)) and (y in (1, 4)):
                        continue
                    xx, yy = ox + x, oy + y
                    if 0 <= xx < T and 0 <= yy < T:
                        c = _shade(r, shade + (0.15 if y == 1 else -0.1 if y == 4 else 0))
                        p.p[xx, yy] = c
            for x in range(0, 8):
                xx = ox + x
                if 0 <= xx < T:
                    for yy in (oy, oy + 5):
                        if 0 <= yy < T:
                            p.p[xx, yy] = r[0]


def _sand(p, r, v, f):
    for y in range(2, T, 5):
        for x in range(T):
            if math.sin(x * 0.7 + y + v) > 0.4:
                p.set(x, y + (1 if math.sin(x * 0.4 + v) > 0 else 0), r[-1])
    _pebbles(p, r, v, f, 2)


def _farmland(p, r, v, f):
    for y in range(T):
        if y % 4 == 1:
            for x in range(T):
                p.p[x, y] = r[0]
        elif y % 4 == 2:
            for x in range(T):
                p.p[x, y] = r[-1] if hash2(x, y, v) > 0.3 else r[-2]


def _planks(p, r, v, f):
    for y in range(T):
        band = y // 4
        for x in range(T):
            c = _shade(r, 0.45 + hash2(band, v, 1) * 0.3 + (smooth_noise(x, y * 5, 4, band) - 0.5) * 0.15)
            if y % 4 == 3:
                c = r[0]
            elif y % 4 == 0:
                c = lighter(c, 0.12)
            p.p[x, y] = c
        seam = (band * 7 + v * 5) % T
        if y % 4 != 3:
            p.p[seam, y] = r[0]
    for band in range(4):
        x = (band * 7 + v * 5 + 2) % T
        p.set(x, band * 4 + 1, r[-1])


def _stone(p, r, v, f):
    # flagstones with cracks
    for y in range(T):
        for x in range(T):
            if x == 0 or y == 0 or (x == 8 and y < 8) or (y == 8) or (x == 4 + v % 4 and y > 8):
                p.p[x, y] = r[0]
            elif x == 1 or y == 1 or y == 9:
                p.p[x, y] = lighter(p.p[x, y], 0.08)
    if v % 2 == 0:
        p.line(10, 3, 13, 6, r[0])
    else:
        p.line(2, 11, 5, 13, r[0])


def _moss(p, r, v, f):
    for i in range(5):
        x = int(hash2(i, v, 31) * 13)
        y = int(hash2(i, v, 32) * 13)
        p.ellipse(x + 2, y + 2, 2, 1.5, r[-1])
        p.set(x + 1, y + 1, r[-1])


def _mud(p, r, v, f):
    for i in range(2):
        x = int(hash2(i, v, 41) * 10) + 3
        y = int(hash2(i, v, 42) * 10) + 3
        p.ellipse(x, y, 3, 1.5, r[0])
        p.set(x - 1, y - 1, rgba("8a9aa0"))


def _snow(p, r, v, f):
    for i in range(4):
        x = int(hash2(i, v, 51) * 15)
        y = int(hash2(i, v, 52) * 15)
        p.set(x, y, P.WHITE)
    for i in range(3):
        x = int(hash2(i, v, 53) * 12)
        y = int(hash2(i, v, 54) * 15)
        p.hline(x, x + 3, y, r[1])


def _ice(p, r, v, f):
    p.line(1, 12 - v * 3, 9, 4, r[0])
    p.line(9, 4, 14, 6 + v, r[0])
    p.line(3, 2, 5, 4, r[-1])
    p.set(11, 11, P.WHITE)


def _crystal(p, r, v, f):
    for i in range(3):
        x = int(hash2(i, v, 61) * 12) + 2
        y = int(hash2(i, v, 62) * 12) + 2
        p.line(x - 2, y + 1, x, y - 2, r[-1])
        p.line(x, y - 2, x + 2, y + 1, r[0])


def _bone(p, r, v, f):
    _stone(p, r, v, f)
    x = 3 + v * 4
    p.hline(x, x + 4, 12, r[-1])
    p.set(x - 1, 11, r[-1])
    p.set(x - 1, 13, r[-1])
    p.set(x + 5, 11, r[-1])
    p.set(x + 5, 13, r[-1])


def _endstone(p, r, v, f):
    for i in range(6):
        x = int(hash2(i, v, 71) * 15)
        y = int(hash2(i, v, 72) * 15)
        p.set(x, y, r[0])
        p.set(x + 1, y, r[1])


def _ash(p, r, v, f):
    for i in range(3):
        x = int(hash2(i, v, 81) * 15)
        y = int(hash2(i, v, 82) * 15)
        p.set(x, y, P.EMBER[4] if i == 0 else P.EMBER[2])
    _pebbles(p, r, v, f, 2)


def _rift(p, r, v, f):
    for y in range(T):
        for x in range(T):
            s = math.sin((x + y * 0.5) * 0.6 + v * 2)
            if s > 0.85:
                p.p[x, y] = r[-1]
    p.set(4 + v, 5, P.TEAL[4])


def _carpet(p, r, v, f):
    for y in range(T):
        for x in range(T):
            p.p[x, y] = r[2] if (x + y) % 6 else r[1]
    for y in range(T):
        p.p[1, y] = r[-1]
        p.p[14, y] = r[-1]
        p.p[2, y] = r[0]
        p.p[13, y] = r[0]


def _water(p, r, v, f):
    ph = f * 2 * math.pi / 3
    for y in range(T):
        for x in range(T):
            n = 0.5 + 0.22 * math.sin(2 * math.pi * x / T + ph) * math.cos(2 * math.pi * y / T) \
                + 0.14 * math.sin(2 * math.pi * (x + 2 * y) / T - ph)
            p.p[x, y] = _shade(r, 0.3 + n * 0.25)
    for i in range(2):
        x = (int(hash2(i, v, 91) * 12) + f * 2) % T
        y = int(hash2(i, v, 92) * 12) + 2
        p.set(x, y, r[-2])
        p.set((x + 1) % T, y, r[-2])
        p.set((x + 2) % T, y, r[-3])


def _lava(p, r, v, f):
    ph = f * 2 * math.pi / 3
    for y in range(T):
        for x in range(T):
            n = 0.5 + 0.3 * math.sin(2 * math.pi * (x + y) / T + ph) * math.cos(2 * math.pi * (x - y) / T) \
                + 0.15 * fbm(x, y, 9)
            p.p[x, y] = _shade(r, 0.25 + n * 0.6)
    for i in range(3):
        x = int(hash2(i, v, 95) * 12) + 2
        y = int(hash2(i, v, 96) * 12) + 2
        p.ellipse(x, y, 2, 1.4, r[0])


DETAIL = {
    "grass": _blades, "dirt": _pebbles, "path": _path, "cobble": _cobble, "sand": _sand, "farmland": _farmland,
    "planks": _planks, "stone": _stone, "moss": _moss, "mud": _mud, "snow": _snow, "ice": _ice, "crystal": _crystal,
    "bone": _bone, "endstone": _endstone, "ash": _ash, "rift": _rift, "carpet": _carpet,
    "water": _water, "deep": _water, "lava": _lava,
}


def wall(name, kind, variant, tileset=None):
    rock, top = SET_WALLS.get((name, tileset), (None, None))
    base_rock, base_top = WALLS[name]
    rock = rock or base_rock
    top = top or (rock if name != "cliff" else base_top)
    p = Pix(T, T)
    if tileset == "home":
        # indoors a wall is just dark timber, seen from above
        for y in range(T):
            for x in range(T):
                grain = (x * 3 + y // 5 + variant * 5) % 9 == 0
                c = rock[1] if kind == "top" else rock[2]
                p.set(x, y, darker(c, 0.2) if grain else c)
        if kind == "face":
            for x in range(T):
                p.set(x, 0, rock[4])
                p.set(x, 1, rock[3])
                p.set(x, T - 1, rock[0])
        return p
    if kind == "top":
        for y in range(T):
            for x in range(T):
                n = smooth_noise(x + variant * 9, y, 5, 13) * 0.6 + hash2(x, y, variant) * 0.4
                p.set(x, y, _shade(top[1:] if len(top) > 4 else top, 0.3 + n * 0.5))
        if name == "hedge":
            for i in range(6):
                x = int(hash2(i, variant, 1) * 13) + 1
                y = int(hash2(i, variant, 2) * 13) + 1
                p.ellipse(x, y, 2, 2, top[-1])
                p.set(x, y + 2, top[1])
        return p
    for y in range(T):
        for x in range(T):
            n = smooth_noise(x + variant * 9, y * 2, 4, 17)
            band = 0.2 + n * 0.35 + (1 - y / T) * 0.25
            p.set(x, y, _shade(rock, band))
    if name == "hedge":
        for x in range(T):
            h = 2 + int(hash2(x, variant, 5) * 3)
            for y in range(h):
                p.set(x, y, top[3])
        for i in range(5):
            x = int(hash2(i, variant, 6) * 14) + 1
            y = int(hash2(i, variant, 7) * 10) + 4
            p.set(x, y, top[0])
    else:
        # strata lines and a lip where the ground hangs over
        for yy in (5, 11):
            for x in range(T):
                if hash2(x, yy, variant) > 0.25:
                    p.set(x, yy + int(math.sin(x * 0.8 + variant) > 0.5), rock[0])
        lip = top if name == "cliff" else rock
        for x in range(T):
            p.set(x, 0, lip[-1] if name == "cliff" else rock[-1])
            p.set(x, 1, lip[3] if name == "cliff" else rock[-2])
            if name == "cliff" and hash2(x, variant, 9) > 0.6:
                p.set(x, 2, lip[2])
    for x in range(T):
        p.set(x, T - 1, darker(p.get(x, T - 1), 0.35))
    return p


def underside(variant):
    """The rocky bottom of a floating island, seen over the void."""
    p = Pix(T, T)
    for x in range(T):
        depth = 6 + int(smooth_noise(x + variant * 16, 0, 4, 21) * 8)
        for y in range(depth):
            c = P.EARTH[2] if y < 2 else P.EARTH[1] if y < depth - 3 else P.EARTH[0]
            p.set(x, y, c)
        if hash2(x, variant, 4) > 0.8:
            p.set(x, depth, P.EARTH[0])
            p.set(x, depth + 1, P.EARTH[0])
    for x in range(T):
        p.set(x, 0, P.GRASS[2])
    return p


def _edge_mask(mask, variant):
    """Which pixels of a tile a neighbour spills over: bit 1 up, 2 right, 4 down, 8 left."""
    m = [[False] * T for _ in range(T)]
    for i in range(T):
        d = [3 + int(smooth_noise(i, k * 7 + variant, 3, 31 + k) * 3) for k in range(4)]
        for j in range(T):
            if mask & 1 and j < d[0]:
                m[j][i] = True
            if mask & 4 and j >= T - d[2]:
                m[j][i] = True
            if mask & 8 and j < d[3]:
                m[i][j] = True
            if mask & 2 and j >= T - d[1]:
                m[i][j] = True
    return m


def edge(name, mask, tileset=None):
    tex = texture(name, 0, tileset)
    m = _edge_mask(mask, 1)
    p = Pix(T, T)
    for y in range(T):
        for x in range(T):
            if m[y][x]:
                p.p[x, y] = tex.p[x, y]
    # a thin dark rim where it meets the lower ground
    for y in range(T):
        for x in range(T):
            if not m[y][x]:
                for dx, dy in ((0, -1), (1, 0), (0, 1), (-1, 0)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < T and 0 <= ny < T and m[ny][nx]:
                        p.p[x, y] = (0, 0, 0, 60)
                        break
    return p


def corner(name, which, tileset=None):
    tex = texture(name, 0, tileset)
    p = Pix(T, T)
    cx = 0 if "w" in which else T - 1
    cy = 0 if "n" in which else T - 1
    for y in range(T):
        for x in range(T):
            d = math.hypot(x - cx, y - cy)
            r = 4.5 + smooth_noise(x, y, 2, 41) * 1.5
            if d < r:
                p.p[x, y] = tex.p[x, y]
            elif d < r + 1:
                p.p[x, y] = (0, 0, 0, 60)
    return p


def foam(mask, frame=0):
    p = Pix(T, T)
    white = rgba("e8f6ff", 200)
    soft = rgba("b9e6f5", 110)
    for i in range(T):
        w = 1 + int(pnoise(i, frame, 4, 51) * 2.5)
        if hash2(i, frame, 52) > 0.85:
            continue
        for j in range(w):
            c = white if j == 0 else soft
            if mask & 1:
                p.set(i, j, c)
            if mask & 4:
                p.set(i, T - 1 - j, c)
            if mask & 8:
                p.set(j, i, c)
            if mask & 2:
                p.set(T - 1 - j, i, c)
    return p


def flowers(variant):
    p = Pix(T, T)
    colours = [P.PINK[3], P.LANTERN[4], P.VIOLET[4], P.WHITE, P.RED[4]]
    for i in range(3 + variant % 2):
        x = int(hash2(i, variant, 61) * 12) + 2
        y = int(hash2(i, variant, 62) * 12) + 2
        c = colours[(i + variant) % len(colours)]
        p.set(x, y - 1, c)
        p.set(x - 1, y, c)
        p.set(x + 1, y, c)
        p.set(x, y + 1, c)
        p.set(x, y, P.LANTERN[3])
        p.set(x, y + 2, P.GRASS[2])
    return p


def tallgrass(variant):
    p = Pix(T, T)
    for i in range(9):
        x = int(hash2(i, variant, 71) * 15)
        y = int(hash2(i, variant, 72) * 8) + 7
        h = 3 + int(hash2(i, variant, 73) * 3)
        for k in range(h):
            p.set(x + (1 if k > h - 2 and i % 2 else 0), y - k, P.GRASS[4] if k > 1 else P.GRASS[3])
    return p


def build(sprites, terrains, tilesets):
    floors = [n for n, (v, kind) in terrains.items() if kind == "FLOOR"]
    for name, (variants, kind) in terrains.items():
        if kind == "FLOOR":
            for v in range(variants):
                sprites["t.%s.%d" % (name, v)] = (texture(name, v).img, 0, 0)
        elif kind == "WATER":
            for f in range(3):
                sprites["t.%s.%d" % (name, f)] = (texture(name, 0, None, f).img, 0, 0)
        elif kind == "WALL":
            for v in range(variants):
                sprites["t.%s_face.%d" % (name, v)] = (wall(name, "face", v).img, 0, 0)
                sprites["t.%s_top.%d" % (name, v)] = (wall(name, "top", v).img, 0, 0)
    for (name, ts) in SET_RAMPS:
        variants = terrains[name][0]
        for v in range(variants):
            sprites["t.%s.%s.%d" % (ts, name, v)] = (texture(name, v, ts).img, 0, 0)
        for mask in range(1, 16):
            sprites["te.%s.%s.%d" % (ts, name, mask)] = (edge(name, mask, ts).img, 0, 0)
        for c in ("ne", "se", "sw", "nw"):
            sprites["tc.%s.%s.%s" % (ts, name, c)] = (corner(name, c, ts).img, 0, 0)
    for (name, ts) in SET_WALLS:
        for v in range(terrains[name][0]):
            sprites["t.%s.%s_face.%d" % (ts, name, v)] = (wall(name, "face", v, ts).img, 0, 0)
            sprites["t.%s.%s_top.%d" % (ts, name, v)] = (wall(name, "top", v, ts).img, 0, 0)
    for (name, ts) in SET_WATER:
        for f in range(3):
            sprites["t.%s.%s.%d" % (ts, name, f)] = (texture(name, 0, ts, f).img, 0, 0)
    for v in range(3):
        sprites["t.underside.%d" % v] = (underside(v).img, 0, 0)
    for name in floors:
        for mask in range(1, 16):
            sprites["te.%s.%d" % (name, mask)] = (edge(name, mask).img, 0, 0)
        for c in ("ne", "se", "sw", "nw"):
            sprites["tc.%s.%s" % (name, c)] = (corner(name, c).img, 0, 0)
    for mask in range(1, 16):
        sprites["te.foam.%d" % mask] = (foam(mask).img, 0, 0)
    for v in range(4):
        sprites["t.flowers.%d" % v] = (flowers(v).img, 0, 0)
    for v in range(3):
        sprites["t.tallgrass.%d" % v] = (tallgrass(v).img, 0, 0)
