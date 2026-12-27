"""The ending after the ending (320x180): the road home, a house on the hill through the seasons, the last
evening and the last room. Whatever moves (the wanderer, smoke, snow, lanterns) is added by the game.
"""
import math


from px import Pix, rgba, mix, hash2, smooth_noise
import palette as P
import houses
from houses import ramp, tone, CREAM, THATCH, TIMBER, GLOW
from memories import isle, tuft, NIGHT
from painter import Easel, rolling, crowns, pines, lit, put, halo, flame

INK = P.INK
W, H = 320, 180
GROUND = 130            # where the grass begins, the same in every picture

SPRING, SUMMER, AUTUMN, WINTER = range(4)

SKIES = {
    SPRING: ["5a9cdc", "8cc6ec", "bfe4f2", "f2ecd0"], SUMMER: ["3c8ad4", "70b8ec", "acdcf2", "f0f0d2"],
    AUTUMN: ["6484bc", "9cb2d4", "d8c6b8", "f8cf98"], WINTER: ["8098c0", "a8bcd8", "ccd8e8", "eef0f4"],
}
FAR = {
    SPRING: ("6c9ab0", "8cb8b8", "acd0be", "cce4c8"), SUMMER: ("5a90a8", "78aeb0", "98c6b2", "bcdcbc"),
    AUTUMN: ("7a80a0", "a08e9a", "c4a08e", "e0bc94"), WINTER: ("8ea2c0", "aebfd4", "ccd9e6", "e8eef4"),
}
MID = {
    SPRING: ("3e7a50", "549a56", "74b660", "a0d078"), SUMMER: ("2c6e40", "408a44", "5aa64a", "8cc45c"),
    AUTUMN: ("7a4a30", "a86830", "cc8c36", "e8b850"), WINTER: ("7c90b4", "a4b6d0", "cad8e8", "eef4fa"),
}
NEAR = {
    SPRING: ("2f7a3a", "45963e", "66b048", "90ca58", "c0e27c"), SUMMER: ("246a32", "388638", "529e3c", "78b844", "aed464"),
    AUTUMN: ("6a5228", "8c6e2e", "ac8c36", "ccac48", "ecd070"), WINTER: ("7e94bc", "a6bad6", "cddbeb", "ecf3fa", "ffffff"),
}
CROWN = {
    SPRING: ramp("6a2c50", "9c4a74", "cc7498", "eca4bc", "fcd4dc", "fff2f2"), AUTUMN: ramp("5a2014", "8c3a18", "bc5c20", "e08a2c", "f4b846", "fce08c"),
}
ROOFS = ramp("4a2030", "7a3040", "a84a48", "cc7058"), ramp("2a3a5e", "40587e", "5e7ea6", "8cacce"), ramp("5a4420", "8c6c30", "bc9a48", "e0c678")


def redress(img, colours):
    """The same tree in other leaves."""
    out = img.convert("RGBA").copy()
    q = out.load()
    for y in range(out.size[1]):
        for x in range(out.size[0]):
            r, g, b, a = q[x, y]
            if a and g > r and g >= b:
                k = (r * 0.3 + g * 0.59 + b * 0.11) / 200 * (len(colours) - 1)
                q[x, y] = tone(colours, k + 0.3)[:3] + (a,)
    return out


def snowed(img, deep=3, seed=1, colour=None):
    """Snow on whatever faces up."""
    out = img.convert("RGBA").copy()
    q = out.load()
    w, h = out.size
    for x in range(w):
        for y in range(h):
            if q[x, y][3] and (y == 0 or not q[x, y - 1][3]):
                d = deep * (0.5 + 0.8 * hash2(x // 2, y // 6, seed))
                for k in range(int(d) + 1):
                    if y + k < h and q[x, y + k][3]:
                        q[x, y + k] = P.WHITE if k < d - 1 else rgba("c4d8ee")
    return out


def hamlet(p, x0, base, seed, night, roofs, haze, much, count=7):
    """Hearthstead down in the valley: a row of little roofs, a tower and a few lamps."""
    x = x0
    spots = []
    for i in range(count):
        w = 8 + int(hash2(i, 1, seed) * 5)
        h = 5 + int(hash2(i, 2, seed) * 3)
        y = base + int(hash2(i, 3, seed) * 4) - 2
        roof = roofs[i % len(roofs)]
        wall = ramp("3a2c48", "544060", "72566e") if night else ramp("a88c70", "ccb090", "ecd8b4")
        tower = i == count // 2
        if tower:
            w, h = 6, 15
        for yy in range(h):
            for xx in range(w):
                p.set(x + xx, y - yy, mix(tone(wall, 1.9 - xx / w * 1.4), haze, much))
        for k in range(5 if not tower else 7):
            cut = int(k * (w / 2 + 1) / (5 if not tower else 7))
            for xx in range(-1 + cut, w + 1 - cut):
                p.set(x + xx, y - h - k, mix(tone(roof, 2.6 - (xx + 1) / (w + 2) * 1.6 - (0.6 if k % 2 else 0)), haze, much))
        for wx in ((w // 2,) if tower else (2, w - 3)):
            c = P.LANTERN[4] if night else mix(rgba("4a4a60"), haze, much)
            p.set(x + wx, y - h // 2, c)
            p.set(x + wx, y - h // 2 - 1, c)
            if night:
                spots.append((x + wx, y - h // 2))
        x += w + 2 + int(hash2(i, 4, seed) * 3)
    for (sx, sy) in spots:
        halo(p, sx + 0.5, sy, 6, 5, P.LANTERN[3], 0.5)
        p.set(sx, sy, P.LANTERN[5])
    return x


def meadow(e, season, seed, top):
    """The grass (or the snow) at our feet."""
    grain = 0.4 if season == WINTER else 0.85
    e.land(top, ramp(*NEAR[season]), seed, 2.4, rim=1.0, grain=grain, size=9 if season == WINTER else 5, deep=60, fall=1.0)


def growth(p, season, top, seed=3):
    """Tufts, flowers, fallen leaves or tracks in the snow."""
    dark, light = rgba(NEAR[season][0]), rgba(NEAR[season][3])
    for i in range(150 if season != WINTER else 26):
        x = int(hash2(i, 1, seed) * W)
        y = int(top[min(W - 1, x)] + 3 + hash2(i, 2, seed) ** 0.8 * (H - 132))
        if 150 < x < 258 and y < 137:
            continue
        tuft(p, x, y, 2 + int(hash2(i, 3, seed) * 3), (dark, light))
    if season == SPRING:
        for i in range(70):
            x = int(hash2(i, 5, seed) * W)
            y = int(top[min(W - 1, x)] + 4 + hash2(i, 6, seed) * (H - 136))
            c = (P.PINK[4], P.WHITE, P.LANTERN[4], P.VIOLET[4])[i % 4]
            p.set(x, y, c)
            for (dx, dy) in ((1, 0), (-1, 0), (0, -1), (0, 1)):
                if i % 3:
                    p.set(x + dx, y + dy, c if dy <= 0 else dark)
            if i % 3:
                p.set(x, y, P.LANTERN[3] if i % 4 != 2 else P.EMBER[3])
    if season == SUMMER:
        for i in range(26):
            x = int(hash2(i, 5, seed) * W)
            y = int(top[min(W - 1, x)] + 5 + hash2(i, 6, seed) * (H - 138))
            p.set(x, y, P.WHITE if i % 2 else P.LANTERN[4])
            p.set(x + 1, y, P.WHITE if i % 2 else P.LANTERN[4])
    if season == AUTUMN:
        for i in range(120):
            x = int((hash2(i, 5, seed) ** 1.5) * W * 0.9)
            y = int(top[min(W - 1, x)] + 2 + hash2(i, 6, seed) * (H - 134))
            p.set(x, y, CROWN[AUTUMN][2 + i % 3])
            p.set(x + 1, y + i % 2, CROWN[AUTUMN][1 + i % 3])


def hill(S, season):
    """The hill above Hearthstead by day. The house, the bench and the garden stand on it later."""
    e = Easel(W, H)
    e.sky(SKIES[season], 112, 0.07, 6 + season, 34)
    sun = {SPRING: (262, 30), SUMMER: (276, 22), AUTUMN: (250, 60), WINTER: (258, 44)}[season]
    warm = "fff4d0" if season != WINTER else "ffffff"
    e.glow(sun[0], sun[1], 150, 96, warm, 0.7, 1.5)
    if season != WINTER:
        e.disc(sun[0], sun[1], 11)
        e.rays(sun[0], sun[1], "fffbe4", 0.2, 5 + season, 190, 12)
    air = {SPRING: "cfe6f0", SUMMER: "bfe0f0", AUTUMN: "e4d0bc", WINTER: "d8e2ee"}[season]
    grass = ramp(*MID[season])
    rock = ramp("8a7a90", "a898a4", "c4b8b8", "dcd4cc")
    for (x, y, w, much) in ((118, 26, 44, 0.42), (186, 44, 26, 0.58), (34, 48, 30, 0.55), (300, 66, 22, 0.6)):
        isle(e, x, y, w, grass, rock, x + 3, air, much)
    e.land(rolling(W, 101, (6, 300, 0.8), (3, 110, 2.0), (1, 37, 0)), ramp(*FAR[season]), 4, 1.9, rim=0.5, mist=air, thick=0.5, deep=22)
    wood = crowns if season != WINTER else pines
    line = wood(rolling(W, 114, (4, 260, 2.6), (2, 84, 1)), 7, 3 if season != WINTER else 5, 7 if season != WINTER else 10, 0.55, 120)
    e.land(line, ramp(*MID[season]), 9, 1.7, rim=0.9, mist=air, thick=0.25, deep=26)
    top = rolling(W, GROUND, (1.2, 300, 0.4), (0.6, 71, 1.3))
    meadow(e, season, 12, top)
    p = e.done()
    hamlet(p, 14, 119, 5, False, ROOFS if season != WINTER else (ramp("a8b8d0", "cddaea", "ecf2f8", "ffffff"),), rgba(air), 0.3)
    growth(p, season, top)
    path(p, season, top)
    orchard(p, S, season, top)
    return p


def path(p, season, top):
    """From the round door down to the road."""
    dirt = ramp("86663e", "a8885a", "c8aa78", "e4cc9c") if season != WINTER else ramp("94a8c8", "b4c6dc", "d4e0ec", "eef4fa")
    for y in range(GROUND + 2, H):
        t = (y - GROUND - 2) / (H - GROUND - 2)
        mid = 222 - t * 34 - math.sin(t * 3) * 7
        half = 5 + t * 9
        for x in range(int(mid - half), int(mid + half) + 1):
            edge = abs(x - mid) / half
            if edge > 0.8 and hash2(x, y, 3) > 0.5:
                continue
            k = 1.7 + (smooth_noise(x, y * 2, 4, 6) - 0.5) * 1.8 - edge * 0.6
            p.set(x, y, tone(dirt, k))


def orchard(p, S, season, top):
    """One old tree on the left that tells the time of year, and a fence on the right."""
    big = S["p.tree_big"][0]
    if season in CROWN:
        big = redress(big, CROWN[season])
    elif season == WINTER:
        big = snowed(S["p.tree_dead"][0], 1, 4)
    k = 40
    put(p, big, k, top[k] + 9)
    small = {SPRING: redress(S["p.tree_fruit"][0], CROWN[SPRING]), SUMMER: S["p.tree_fruit"][0],
             AUTUMN: redress(S["p.tree_oak"][0], ramp("6a2418", "a03a20", "cc5a2c", "ec8240", "f8b468", "ffdca0")),
             WINTER: S["p.tree_snow"][0]}[season]
    put(p, small, 296, top[296] + 5)
    for x in range(264, 330, 15):
        f = S["p.fence_h"][0]
        put(p, snowed(f, 1, x) if season == WINTER else f, x, top[min(W - 1, x)] + 15)


def evening(S, late):
    """The same hill when the light goes. late 0 is dusk with the sun just down, 1 the middle of the night."""
    e = Easel(W, H)
    if late:
        e.sky(NIGHT + ["4a3a78"], 120, 0)
        e.band("6a5aa8", 0.8, 0.4, 0.34, 9, 0.34)
        e.stars(260, 150, 5, 1.0)
        far, mid, air = ("1a1638", "28224c", "383062", "4c427c"), ("121630", "1a2240", "283454", "3c4c6c"), "2a2250"
        near = ("0c1424", "142034", "1e3040", "2e4650", "4a6a68")
    else:
        e.sky(["2a2456", "553a74", "a05878", "e88a68", "fcc884"], 112, 0.12, 8, 34)
        e.stars(70, 60, 5, 0.7)
        e.glow(250, 108, 150, 60, "ffe0a0", 0.65, 1.5)
        far, mid, air = ("5a4470", "80567a", "a86c7c", "d08c80"), ("30304e", "463e5a", "644e64", "987068"), "c87878"
        near = ("1c2a36", "2a3e42", "3e564a", "5a7252", "8a985e")
    rock = ramp("241c40", "382c58", "4c3e70", "64548a") if late else ramp("4a3860", "684c70", "886480", "ac8088")
    grass = ramp(*mid)
    for (x, y, w, much) in ((118, 26, 44, 0.3), (186, 44, 26, 0.45), (34, 48, 30, 0.42), (300, 66, 22, 0.5)):
        isle(e, x, y, w, grass, rock, x + 3, air, much, under=None if late else "f0a070")
    e.land(rolling(W, 101, (6, 300, 0.8), (3, 110, 2.0), (1, 37, 0)), ramp(*far), 4, 1.9, rim=0.6, mist=air, thick=0.5, deep=22)
    line = crowns(rolling(W, 114, (4, 260, 2.6), (2, 84, 1)), 7, 3, 7, 0.55, 120)
    e.land(line, grass, 9, 1.7, rim=0.9, mist=air, thick=0.25, deep=26)
    top = rolling(W, GROUND, (1.2, 300, 0.4), (0.6, 71, 1.3))
    e.land(top, ramp(*near), 12, 2.2, rim=0.8, grain=0.8, size=5, deep=60, fall=1.1)
    p = e.done()
    for (x, y) in ((106, 25), (122, 24), (186, 42), (32, 46)):
        flame(p, x, y - 1, 6, 0.6)
    hamlet(p, 14, 119, 5, True, (ramp("0c0a1e", "141030", "221c46", "383064"),) if late else (ramp("1e1430", "2e1e44", "46305a", "6a4866"),), rgba(air), 0.12)
    shade = rgba("14122c") if late else rgba("3a2448")
    dark, light = rgba(near[0]), rgba(near[3])
    for i in range(130):
        x = int(hash2(i, 1, 3) * W)
        y = int(top[min(W - 1, x)] + 3 + hash2(i, 2, 3) ** 0.8 * (H - 132))
        if not (150 < x < 258 and y < 137):
            tuft(p, x, y, 2 + int(hash2(i, 3, 3) * 3), (dark, light))
    much = 0.66 if late else 0.46
    edge = None if late else rgba("ffc078")
    put(p, lit(S["p.tree_big"][0], shade, much, edge, 1, 0.4), 40, top[40] + 9)
    put(p, lit(S["p.tree_fruit"][0], shade, much, edge, -1, 0.35), 296, top[296] + 5)
    for x in range(264, 330, 15):
        put(p, lit(S["p.fence_h"][0], shade, much), x, top[min(W - 1, x)] + 15)
    return p


def patch():
    """The light from the windows on the grass in front of the house."""
    p = Pix(150, 34)
    for y in range(34):
        for x in range(150):
            d = math.hypot((x - 75) / 74, (y - 5) / 28)
            k = max(0.0, 1 - d) ** 1.3 * 0.62
            k = math.floor(k * 12 + (((x * 2 + y * 3) % 4) + 0.5) / 4) / 12
            if k > 0:
                p.set(x, y, rgba("f0b058", int(255 * k)))
    return p


def soil():
    """The garden: four furrows of turned earth."""
    p = Pix(84, 14)
    earth = ramp("2c1a18", "4a2c22", "6a4230", "8a5a40", "a8765a")
    for y in range(14):
        cut = (3, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 2, 4)[y]
        for x in range(cut, 84 - cut):
            k = 2.2 + (1.1 if y % 4 == 1 else -0.9 if y % 4 == 3 else 0) + (hash2(x, y, 6) - 0.5) * 1.2
            if y in (0, 13) and hash2(x, y, 2) > 0.6:
                continue
            p.set(x, y, tone(earth, k))
    return p


def road(S):
    """The long way home at the end of the day, with Hearthstead's windows lit at the end of it."""
    e = Easel(W, H)
    e.sky(["3a3470", "744a80", "bc6a78", "f0986a", "fed08c"], 114, 0.12, 12, 34)
    e.stars(60, 56, 9, 0.7)
    e.glow(70, 106, 170, 70, "ffe6ac", 0.75, 1.5)
    e.disc(70, 104, 15)
    e.rays(70, 104, "fff2c8", 0.24, 7, 190, 13)
    grass, rock = ramp("4a4a5e", "64626a", "8a7c6c", "b89a74"), ramp("4a3860", "684c70", "886480", "ac8088")
    for (x, y, w, much) in ((206, 34, 46, 0.36), (136, 52, 24, 0.5), (24, 40, 26, 0.5), (284, 58, 30, 0.4)):
        isle(e, x, y, w, grass, rock, x, "c87878", much, under="f8b070")
    e.land(rolling(W, 104, (5, 280, 2.2), (2, 90, 0)), ramp("5e4672", "865a7a", "b0727c", "dc9880"), 4, 1.8, rim=0.8, mist="e09478", thick=0.5, deep=22)
    e.land(crowns(rolling(W, 117, (4, 240, 1.2), (2, 77, 1)), 5, 3, 8, 0.6), ramp("3a3854", "54485e", "785c60", "b0826a"), 8, 1.7, rim=1.0, mist="b87470", thick=0.25, deep=26)
    top = rolling(W, GROUND, (1.0, 260, 1.4), (0.5, 60, 0))
    e.land(top, ramp("24382e", "36523a", "527044", "7c9450", "bcb868"), 6, 2.2, rim=1.1, grain=0.8, size=5, deep=60, fall=1.0)
    p = e.done()
    # the road itself
    dirt = ramp("6a4a3a", "92684a", "ba8e60", "dcb884", "f6dcac")
    for x in range(W):
        y0 = 139 + math.sin(x * 0.021) * 1.2
        for y in range(int(y0), int(y0) + 10):
            d = (y - y0) / 9
            if d > 0.86 and hash2(x, y, 5) > 0.55:
                continue
            k = 2.3 + (smooth_noise(x, y * 2.4, 5, 8) - 0.5) * 1.7 + (0.8 if d < 0.1 else 0) - d * 0.7 - (0.8 if abs(d - 0.34) < 0.07 or abs(d - 0.72) < 0.07 else 0)
            p.set(x, y, tone(dirt, k))
    dark, light = rgba("1e3228"), rgba("a8a85c")
    for i in range(150):
        x = int(hash2(i, 1, 9) * W)
        y = 133 + hash2(i, 2, 9) * 46
        if y < 138 or y > 152:
            tuft(p, x, int(y), 2 + int(hash2(i, 3, 9) * 3), (dark, light))
    shade = rgba("4a2c50")
    put(p, lit(S["p.tree_oak"][0], shade, 0.34, rgba("ffd08a"), -1, 0.5), 22, 137)
    put(p, lit(S["p.sign"][0], shade, 0.26, rgba("ffd08a"), -1, 0.5), 178, 138)
    for (name, x, y) in (("p.house_cottage", 246, 135), ("p.hearth_house", 303, 137)):
        put(p, lit(S[name][0], shade, 0.3, rgba("ffd08a"), -1, 0.4, keep=212), x, y)
    for x in (78, 142, 206):
        put(p, lit(S["p.lamp"][0], shade, 0.3, rgba("ffd08a"), -1, 0.4, keep=212), x, 138)
        halo(p, x, 104, 17, 15, P.LANTERN[3], 0.5)
    for x in (18, 33, 48):
        put(p, lit(S["p.fence_h"][0], shade, 0.3, rgba("ffd08a"), -1, 0.4), x, 164)
    return p


# --- the house on the hill ---------------------------------------------------------------------------

def house(snow=False):
    """Thatch, honey coloured plaster, a round door and a lantern by it."""
    p = Pix(72, 66)
    base = 63
    houses.chimney(p, 52, 4, 24, 8, P.STONE)
    houses.plaster(p, 6, 66, 34, base, CREAM, 6)
    houses.frame(p, 6, 66, 34, base, (6, 64), rails=(38,))
    houses.thatch(p, 0, 71, 9, 37, 11)
    # a little window under the ridge, where somebody will one day keep their apples
    for y in range(16, 28):
        half = min(7, (y - 13) * 0.8)
        for x in range(int(24 - half - 2), int(24 + half) + 3):
            inside = abs(x - 24) <= half - 1 and y > 18
            p.set(x, y, tone(CREAM, 2.4 - (x - 24) * 0.06) if inside else tone(THATCH, 3.6 - (x - 24) * 0.1 - (y - 16) * 0.1))
    for y in range(20, 27):
        for x in range(21, 28):
            if (x - 24) ** 2 + (y - 23) ** 2 <= 9.5:
                p.set(x, y, TIMBER[2] if (x - 24) ** 2 + (y - 23) ** 2 > 5 or x == 24 or y == 23 else GLOW[3])
    # the round door in its ring of stone
    cx, cy = 36, 53
    for y in range(40, base + 1):
        for x in range(cx - 13, cx + 14):
            d = math.hypot(x - cx, min(0, y - cy) if y > cy + 6 else y - cy)
            if y > cy + 9:
                d = abs(x - cx) + 1.2
            if d <= 8.6:
                k = 2.6 - (x - cx) * 0.09 - (0.9 if (x - cx + 40) % 4 == 0 else 0) + (0.5 if y < cy - 4 else 0)
                p.set(x, y, tone(P.TEAL, k) if d <= 7.4 else TIMBER[1])
            elif d <= 11.2 and y <= base:
                a = math.atan2(y - cy, x - cx)
                p.set(x, y, tone(P.STONE, 3.4 - (x - cx) * 0.06 - (1.3 if (a * 4.2) % 1 < 0.2 else 0)))
    p.rect(cx - 1, cy - 1, 2, 2, P.GOLD[4])
    p.set(cx, cy, P.GOLD[1])
    p.set(cx - 3, cy - 4, GLOW[4])
    p.rect(cx - 3, cy - 5, 2, 2, GLOW[3])
    houses.plinth(p, 5, 67, base, 3)
    for x in range(cx - 8, cx + 9):
        p.set(x, base, P.STONE[4])
        p.set(x, base - 1, P.STONE[5] if x < cx + 3 else P.STONE[4])
    houses.window(p, 11, 45, 9, 9, flowers=None if snow else (P.RED[3], P.LANTERN[4], P.PINK[4]))
    houses.window(p, 54, 45, 9, 9, flowers=None if snow else (P.LANTERN[4], P.PINK[4], P.RED[3]))
    # its lantern hangs on a proper bracket
    lx = cx + 13
    p.hline(lx - 1, lx + 3, 40, TIMBER[0])
    p.vline(lx + 1, 41, 42, TIMBER[0])
    for y in range(43, 49):
        for x in range(lx - 1, lx + 4):
            rim = x in (lx - 1, lx + 3) or y in (43, 48)
            p.set(x, y, P.STONE[1] if rim else P.LANTERN[5] if x == lx + 1 else P.LANTERN[4])
    if not snow:
        houses.ivy(p, ((8, 38, 14), (10, 38, 8)), 4)
    p.outline(INK)
    if snow:
        q = snowed(p.img, 5, 3)
        p.img = q
        p.p = q.load()
        for (x, y) in ((11, 54), (54, 54)):
            p.hline(x - 1, x + 9, y, P.WHITE)
        for x in range(2, 70):
            if hash2(x, 2, 5) > 0.45:
                for k in range(1 + int(hash2(x, 3, 5) * 4)):
                    if p.get(x, 38 + k)[3]:
                        p.set(x, 38 + k, P.ICE[4] if k < 2 else P.ICE[3])
        p.outline(INK)
    return p


LIGHTS = ((21, 20, 7, 7), (11, 45, 9, 9), (54, 45, 9, 9), (48, 43, 5, 6), (33, 48, 2, 2))


def glowing(p):
    """Only the windows and the lantern, to be laid over the house when the rest of it goes dark."""
    q = Pix(p.w, p.h)
    for (x0, y0, w, h) in LIGHTS:
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                c = p.p[x, y]
                if c[0] > 220 and c[1] > 135 and c[0] - c[2] > 60:
                    q.set(x, y, c)
    return q


def planks():
    """What a house looks like before it is one."""
    p = Pix(50, 20)
    for i in range(5):
        y = 16 - i * 3
        x0, x1 = 2 + i, 32 - i * 2
        for x in range(x0, x1):
            for k in range(3):
                p.set(x, y - k, tone(P.WOOD, 3.6 - k * -0.3 - (1.2 if k == 0 else 0) + (smooth_noise(x, y, 5, i) - 0.5)))
        for k in range(3):
            p.set(x1 - 1, y - k, P.WOOD[4] if k else P.WOOD[2])
    for (x, y, r) in ((38, 14, 4), (44, 15, 3.4), (41, 9, 3.2)):
        for yy in range(-4, 5):
            for xx in range(-5, 6):
                if (xx / (r * 1.15)) ** 2 + (yy / r) ** 2 <= 1:
                    p.set(x + xx, y + yy, tone(P.STONE, 3.6 - xx * 0.25 - yy * 0.35))
    p.outline(INK)
    return p


def crop(stage):
    """A pumpkin plant: a sprout, leaves, a flower, and what came of it."""
    p = Pix(15, 17)
    leaf = P.LEAF
    y = 15
    tall = (3, 7, 9, 8)[stage]
    for i in range(tall):
        p.set(7 + (1 if i > 4 else 0), y - i, leaf[2])
    if stage == 0:
        p.set(6, y - 3, leaf[4])
        p.set(8, y - 3, leaf[4])
        p.set(5, y - 4, leaf[4])
    for i, (dx, dy, r) in enumerate(((-3, -3, 2.4), (4, -5, 2.4), (-2, -8, 2.0), (3, -9, 1.8))):
        if stage >= 1 and i < 1 + stage:
            for yy in range(-3, 4):
                for xx in range(-3, 4):
                    if (xx / (r * 1.2)) ** 2 + (yy / r) ** 2 <= 1:
                        p.set(7 + dx + xx, y + dy + yy, tone(leaf, 3.6 - xx * 0.4 - yy * 0.5))
    if stage == 2:
        for (dx, dy) in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            p.set(5 + dx, y - 10 + dy, P.LANTERN[3])
        p.set(5, y - 10, P.LANTERN[5])
    if stage == 3:
        from isles import PUMPKIN
        for yy in range(-4, 4):
            for xx in range(-5, 6):
                if (xx / 5.2) ** 2 + (yy / 3.8) ** 2 <= 1:
                    k = 2.7 - xx * 0.24 - yy * 0.3 - (0.9 if xx in (-2, 2) else 0)
                    p.set(8 + xx, y - 3 + yy, tone(PUMPKIN, k))
        p.vline(8, y - 8, y - 7, P.MOSS[2])
    p.outline(INK)
    return p


# --- the last room -------------------------------------------------------------------------------------

BED = (98, 95)          # its corner


def room(S):
    """One room with everything that mattered in it."""
    p = Pix(W, H)
    wall = ramp("6a4a3a", "9a7450", "c8a274", "e6c896", "f6e2b8")
    for y in range(0, 112):
        for x in range(W):
            k = 2.5 + (smooth_noise(x, y, 13, 3) - 0.5) * 0.7 - max(0, 26 - y) * 0.04 - abs(x - 120) * 0.0035
            k = math.floor(k * 3 + (((x * 2 + y * 3) % 4) + 0.5) / 4) / 3
            p.set(x, y, tone(wall, k))
    # wainscot and beams
    for y in range(88, 114):
        for x in range(W):
            board = x % 11
            k = 2.5 - (1.1 if board == 0 else 0) + (0.4 if board == 1 else 0) + (hash2(x // 11, 3, 5) - 0.5) * 0.6
            if y in (88, 89):
                k = 3.8 - (y - 88) * 0.8
            elif y == 90:
                k = 1.0
            elif y > 111:
                k = 1.4
            p.set(x, y, tone(P.WOOD, k))
    for y in range(0, 9):
        for x in range(W):
            p.set(x, y, tone(TIMBER, 2.6 - y * 0.2 + (smooth_noise(x, y * 3, 9, 7) - 0.5) * 1.1))
    p.hline(0, W - 1, 9, TIMBER[0])
    for bx in (0, 78, 178, 312):
        for y in range(0, 113):
            for x in range(bx, bx + 8):
                p.set(x, y, tone(TIMBER, 3.0 - (x - bx) * 0.28 + (smooth_noise(x * 3, y, 9, bx) - 0.5) * 0.9))
    # floor boards running toward us
    for y in range(114, H):
        t = (y - 114) / 66
        for x in range(W):
            u = (x - 160) / (1 + t * 0.55) / 15 + 40
            board = int(u)
            seam = (u - board) * 15 * (1 + t * 0.55) < 1
            end = (y + board * 23) % 47 == 0
            k = 2.3 + (hash2(board, (y + board * 23) // 47, 4) - 0.5) * 0.9 + (smooth_noise(x * 0.6, y * 0.4, 5, board) - 0.5) * 0.6 - t * 0.5
            k -= 1.1 if seam or end else 0
            p.set(x, y, tone(P.WOOD, k))
    rug = S["p.rug_home"][0]
    put(p, rug, 196, 176)
    # the window, wide open, and the night in it
    x0, y0, ww, hh = 194, 24, 60, 54
    e = Easel(ww - 8, hh - 8)
    e.sky(NIGHT + ["4e3c7c"], hh - 2, 0)
    e.band("6a5aa8", 0.8, 0.5, 0.5, 4, 0.4)
    e.stars(70, 70, 3, 1.1)
    e.land(crowns(rolling(ww - 8, hh - 16, (2, 60, 1)), 3, 2, 4, 0.7), ramp("0e1024", "161a34", "22284a", "343c60"), 5, 1.6, rim=0.6, deep=12)
    view = e.done()
    for (x, y) in ((8, 41), (15, 43), (22, 42), (41, 43)):
        flame(view, x, y, 4, 0.6)
    p.rect(x0 - 1, y0 - 1, ww + 2, hh + 2, INK)
    for y in range(hh):
        for x in range(ww):
            if x < 4 or y < 4 or x >= ww - 4 or y >= hh - 4:
                p.set(x0 + x, y0 + y, tone(P.WOOD, 3.4 - (1.2 if x >= ww - 4 or y >= hh - 4 else 0) - (0.8 if x == 3 or y == 3 else 0)))
    p.paste(view, x0 + 4, y0 + 4)
    # shutters folded back, a sill with a plant on it, curtains
    p.rect(x0 - 5, y0 + hh, ww + 10, 4, P.WOOD[3])
    p.hline(x0 - 5, x0 + ww + 4, y0 + hh, P.WOOD[5] if len(P.WOOD) > 5 else P.WOOD[4])
    p.hline(x0 - 5, x0 + ww + 4, y0 + hh + 4, P.WOOD[1])
    p.hline(x0 - 9, x0 + ww + 8, y0 - 5, P.GOLD[3])
    p.hline(x0 - 9, x0 + ww + 8, y0 - 4, P.GOLD[1])
    for side in (0, 1):
        for y in range(hh + 5):
            wide = 13 - 5 * math.sin(min(1, y / 40) * math.pi / 2) + (2.5 if y > 42 else 0)
            for i in range(int(wide)):
                x = x0 - 6 + i if side == 0 else x0 + ww + 5 - i
                k = 2.7 + math.sin(i * 1.5 + y * 0.05) * 0.9 - (0.5 if side else 0) - (0.9 if y == hh + 4 else 0)
                p.set(x, y0 - 3 + y, tone(P.RED, k))
        x = x0 - 5 if side == 0 else x0 + ww - 3
        p.hline(x, x + 7, y0 + 36, P.GOLD[3])
    put(p, S["p.pot_plant"][0].crop((0, 0, 14, 20)), x0 + 48, y0 + hh)
    # everything on the wall: pictures, the hat, a shelf
    put(p, S["p.wall_postcards"][0], 52, 44)
    p.rect(98, 38, 66, 3, P.WOOD[4])
    p.hline(98, 163, 41, P.WOOD[1])
    for (name, x) in (("p.candles", 106), ("p.lantern_ground", 122)):
        put(p, S[name][0], x, 37)
    for i, (h, c) in enumerate(((11, P.RED), (13, P.TEAL), (10, P.VIOLET), (12, P.GOLD), (9, P.GRASS))):
        for y in range(h):
            for x in range(4):
                p.set(134 + i * 5 + x, 37 - y, tone(c, 2.8 - x * 0.45 - (0.9 if y in (2, h - 3) else 0)))
    # the fire, nearly down
    fire = S["p.hearth"][0]
    put(p, fire, 288, 120)
    put(p, S["p.rocking_chair"][0], 256, 126)
    put(p, S["p.pet_basket"][0], 262, 146)
    put(p, table().img, 86, 126)
    return p


def table():
    """The bedside table, with a cup on it."""
    p = Pix(24, 36)
    x, y = 3, 7
    for yy in range(28):
        for xx in range(18):
            if yy < 3:
                p.set(x + xx, y + yy, tone(P.WOOD, 4.0 - yy * 0.8 - xx * 0.04))
            elif 1 <= xx < 17 and yy < 13:
                p.set(x + xx, y + yy, tone(P.WOOD, 2.7 - xx * 0.06 - (1 if yy in (3, 12) or xx in (1, 16) else 0)))
            elif xx in (2, 3, 14, 15):
                p.set(x + xx, y + yy, tone(P.WOOD, 2.6 if xx in (2, 14) else 1.6))
    p.rect(x + 8, y + 7, 2, 2, P.GOLD[4])
    p.rect(x + 12, y - 4, 4, 4, P.TEAL[4])
    p.set(x + 16, y - 3, P.TEAL[3])
    p.set(x + 16, y - 2, P.TEAL[3])
    p.hline(x + 12, x + 15, y - 4, P.TEAL[5])
    p.vline(x + 15, y - 3, y - 1, P.TEAL[3])
    p.outline(INK)
    return p


def bed():
    """Seen from the side, the head on the left."""
    p = Pix(76, 40)
    for (x, y0, wide) in ((1, 3, 6), (69, 14, 5)):
        for y in range(y0, 39):
            for xx in range(wide):
                p.set(x + xx, y, tone(P.WOOD, 3.4 - xx * 0.42 - (0.8 if y == 38 else 0) + (0.6 if y < y0 + 2 else 0)))
    p.rect(0, 1, 8, 3, P.WOOD[4])
    p.rect(68, 12, 7, 3, P.WOOD[4])
    for y in range(26, 34):
        for x in range(7, 69):
            p.set(x, y, tone(P.WOOD, 3.0 - (y - 26) * 0.2 + (smooth_noise(x, y * 3, 8, 2) - 0.5) * 0.8))
    for y in range(20, 27):
        for x in range(7, 69):
            p.set(x, y, tone(P.BONE, 4.2 - (y - 20) * 0.35))
    # the pillow
    for y in range(-5, 6):
        for x in range(-10, 11):
            if abs(x / 10.4) ** 3 + abs(y / 5.2) ** 3 <= 1:
                p.set(17 + x, 17 + y, tone(ramp("a89cb4", "cfc6d6", "ece6ee", "ffffff"), 2.6 - y * 0.26 - x * 0.05))
    p.outline(INK)
    return p


def quilt():
    """Goes over whoever is in the bed, up to the chin."""
    p = Pix(50, 26)
    colours = (P.RED, P.TEAL, P.GOLD, P.VIOLET, P.GRASS, P.SKY if hasattr(P, "SKY") else P.CRYSTAL)
    for x in range(50):
        t = x / 49
        # a sleeper under it: high at the shoulders, a dip, the knees, the feet
        up = 5.5 * math.exp(-((t - 0.14) / 0.13) ** 2) + 3.6 * math.exp(-((t - 0.55) / 0.16) ** 2) + 3.4 * math.exp(-((t - 0.93) / 0.07) ** 2)
        top = 8 - up
        for y in range(int(top), 25):
            d = y - top
            if x < 4:
                c = tone(P.BONE, 4.2 - d * 0.12 - (0.8 if x == 3 else 0))
            else:
                px, py = (x - 4) // 7, int(d + 1) // 7
                c = colours[(px * 2 + py * 3) % len(colours)]
                k = 3.3 - d * 0.1 + (0.5 if d < 1.5 else 0) - (0.8 if (x - 4) % 7 == 0 or int(d + 1) % 7 == 0 else 0)
                if (x - 4) % 7 == 3 and int(d + 1) % 7 == 3:
                    k += 1.0
                c = tone(c, k)
            if y == 24 and x % 3 == 0:
                continue
            p.set(x, y, c)
    p.outline(INK)
    return p


def shade():
    """What the room looks like once the lamp is out: laid over everything, with the moon coming in at the window."""
    p = Pix(W, H)
    x0, y0, ww, hh = 194, 24, 60, 54
    for y in range(H):
        for x in range(W):
            a = 0.8
            if x0 + 4 <= x < x0 + ww - 4 and y0 + 4 <= y < y0 + hh - 4:
                a = 0.0
            else:
                near = math.hypot((x - x0 - ww / 2) / 90, (y - y0 - hh / 2) / 70)
                a -= max(0.0, 1 - near) * 0.22
                # a slanted patch of moonlight on the floor and over the foot of the bed
                if y > 104:
                    u = x - (x0 + ww / 2 - (y - 104) * 0.8)
                    if abs(u) < 24 + (y - 104) * 0.12 and abs(u) > 1.2 and abs((y - 104) % 38 - 19) > 0.8:
                        a -= 0.3
                # and what is left of the fire
                a -= max(0.0, 1 - math.hypot((x - 288) / 34, (y - 108) / 26)) * 0.4
            a = math.floor(a * 16 + (((x * 2 + y * 3) % 4) + 0.5) / 4) / 16
            if a > 0:
                p.set(x, y, rgba("0c0a26", int(255 * min(0.86, a))))
    return p


def lamp():
    """The lantern they carried, on the bedside table. The game lights it and turns it down."""
    p = Pix(13, 18)
    frame = ramp("2a2238", "443a56", "665a7c", "8e82a6")
    p.hline(5, 7, 1, frame[2])
    p.set(4, 2, frame[2])
    p.set(8, 2, frame[1])
    p.hline(4, 8, 4, frame[3])
    p.hline(3, 9, 5, frame[2])
    for y in range(6, 14):
        for x in range(3, 10):
            p.set(x, y, frame[2 if x == 3 else 1] if x in (3, 9) else tone(ramp("16122a", "241e3e", "3a3258", "5c5280"), 2.4 - abs(x - 5) * 0.5 - (y - 6) * 0.1))
    p.hline(3, 9, 14, frame[2])
    p.hline(2, 10, 15, frame[1])
    p.hline(2, 10, 16, frame[0])
    p.outline(INK)
    return p


def stone():
    """What stands in the memorial."""
    p = Pix(24, 28)
    for y in range(3, 25):
        for x in range(4, 20):
            if y < 11 and (x - 11.5) ** 2 / 64 + (y - 11) ** 2 / 62 > 1:
                continue
            k = 3.4 - (x - 4) * 0.09 - (y - 3) * 0.04 + (smooth_noise(x, y, 4, 5) - 0.5) * 0.9
            if x in (18, 19):
                k -= 0.8
            p.set(x, y, tone(P.STONE, k))
    # a lantern cut into it, still a little warm
    for (x, y) in ((11, 7), (12, 7), (10, 8), (13, 8), (9, 9), (14, 9), (9, 10), (14, 10), (9, 11), (14, 11), (9, 12), (14, 12), (9, 13), (10, 14), (11, 14), (12, 14), (13, 14), (14, 13)):
        p.set(x, y, P.STONE[1])
    p.rect(11, 10, 2, 3, P.LANTERN[4])
    p.set(11, 10, P.LANTERN[5])
    for y in (18, 20):
        for x in range(7, 17):
            if hash2(x, y, 2) > 0.25:
                p.set(x, y, P.STONE[2])
    for x in range(1, 23):
        for k in range(2 + int(hash2(x, 1, 3) * 3)):
            p.set(x, 26 - k, tone(P.GRASS, 3.2 - k * 0.3 - x * 0.03))
    for (x, y, c) in ((3, 22, P.PINK[4]), (20, 23, P.LANTERN[4]), (6, 24, P.WHITE)):
        p.set(x, y, c)
        p.set(x + 1, y, c)
        p.set(x, y - 1, c)
    p.outline(INK)
    return p


def build(S):
    out = {"road": road(S), "dusk": evening(S, 0), "night": evening(S, 1), "room": room(S), "shade": shade(),
           "patch": patch(), "soil": soil()}
    for season in range(4):
        out["hill%d" % season] = hill(S, season)
    for snow in (False, True):
        h = house(snow)
        out["house_snow" if snow else "house"] = h
        out["glow_snow" if snow else "glow"] = glowing(h)
    out["planks"], out["bed"], out["quilt"], out["lantern"], out["stone"] = planks(), bed(), quilt(), lamp(), stone()
    for stage in range(4):
        out["crop%d" % stage] = crop(stage)
    for name, p in out.items():
        S["retire." + name] = (p.img, 0, 0)
    S["retire.bench"] = (S["p.bench"][0], 0, 0)
