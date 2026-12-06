"""Paintings for the second act: the Night Road's own map (a clock face, one hour to an isle),
the clock hand that marks how far you've come, and the three pictures of the first morning.
"""
import math

from px import Pix, rgba, mix, darker, lighter, hash2, smooth_noise
import palette as P
import scenes
from scenes import gradient, stars, cloud, floating_isle, sky, sun, hills, figure, lantern_dot, VW, VH

W = P.WHITE

# what the top of each hour's island looks like on the map
NIGHT_TOP = {
    "stair": [rgba("2a2440"), rgba("4c4670"), rgba("7e78a6"), rgba("b0aad0")],
    "table": [rgba("6a1e24"), rgba("ece6da"), rgba("c4404a"), rgba("fffaf0")],
    "book": [rgba("8a7e6a"), rgba("dccca4"), rgba("f0e6cc"), rgba("fffaf0")],
    "dream": [rgba("4c3c84"), rgba("9a88d0"), rgba("dcc0d0"), rgba("fcf0f6")],
    "owl": [rgba("14222a"), rgba("26403e"), rgba("34544a"), rgba("4a6c58")],
    "market": [rgba("3a3050"), rgba("625488"), rgba("ffd27a"), rgba("fff0b0")],
    "gulf": [rgba("08060c"), rgba("16121e"), rgba("221c2c"), rgba("30283c")],
    "mill": [rgba("5a2218"), rgba("9a4430"), rgba("c8c0b8"), rgba("f0ece8")],
    "worry": [rgba("2a2630"), rgba("4c4656"), rgba("625a6c"), rgba("7c7486")],
    "rime": [rgba("6a7e9e"), rgba("c4d4e8"), rgba("eef4fc"), rgba("ffffff")],
    "choir": [rgba("24384a"), rgba("40606e"), rgba("aaaac0"), rgba("e8e8f4")],
    "dawn": [rgba("8a4e5e"), rgba("e8b0b0"), rgba("f6dc94"), rgba("fff6d2")],
}


def night_regions():
    """(id, hour, set) for the twelve hours, read from the Java table like everything else."""
    import javadata
    src = javadata._read("data/Regions.java")
    import re
    out = []
    for m in re.finditer(r'hour\((\d+), "([a-z]+)",.*?, "([a-z]+)"\);', src, re.S):
        out.append((m.group(2), int(m.group(1)), m.group(3)))
    return out


def clock_pos(hour):
    a = math.radians(hour * 30)
    return 160 + 118 * math.sin(a), 94 - 70 * math.cos(a)


def night_map():
    """The second painting of the map: the night, drawn as the face of a great clock."""
    p = Pix(320, 180)
    gradient(p, rgba("070514"), rgba("1c1238"))
    stars(p, 160, 180, 21, 0.9)
    for i in range(8):
        cloud(p, int(hash2(i, 9, 1) * 320), int(20 + hash2(i, 9, 2) * 150), 30 + int(hash2(i, 9, 3) * 30), rgba("2a1e4a", 120))
    # the clock face, very faint, as if the night were painted on it
    for k in range(720):
        a = k * math.pi / 360
        for r, alpha in ((1.0, 110), (0.96, 50)):
            x = 160 + 118 * r * math.sin(a)
            y = 94 - 70 * r * math.cos(a)
            p.set(int(x), int(y), rgba("8a7ad0", alpha))
    for h in range(60):
        a = math.radians(h * 6)
        r0 = 0.88 if h % 5 == 0 else 0.92
        for r in (r0, 0.95):
            p.set(int(160 + 118 * r * math.sin(a)), int(94 - 70 * r * math.cos(a)), rgba("b8a8e8", 120 if h % 5 == 0 else 60))
    # the sun's road from hour to hour, dotted in gold
    for h in range(1, 12):
        ax, ay = clock_pos(h)
        bx, by = clock_pos(h + 1)
        n = int(math.hypot(bx - ax, by - ay) / 4)
        for i in range(1, n):
            t = i / n
            # bow the road outward a little, along the rim of the face
            mx = ax + (bx - ax) * t
            my = ay + (by - ay) * t
            dx, dy = mx - 160, my - 94
            d = math.hypot(dx, dy) or 1
            bow = math.sin(t * math.pi) * 5
            p.set(int(mx + dx / d * bow), int(my + dy / d * bow * 0.6), rgba("f6b93b", 170))
    # the morning, waiting just past twelve
    for r in range(26, 0, -2):
        p.ellipse(160, 14, r * 1.6, r * 0.5, rgba("ffb87a", int(6 + (26 - r) * 2.2)))
    # an island for every hour
    for rid, hour, tile in night_regions():
        if hour <= 0:
            continue
        x, y = clock_pos(hour)
        floating_isle(p, int(x), int(y) + 3, 24, NIGHT_TOP.get(tile, P.STONE[1:5]), hour * 7)
    # in the middle, where the hand turns: a little brass boss with a crescent
    p.ellipse(160, 94, 6, 5, P.GOLD[2])
    p.ellipse(160, 94, 4, 3.2, P.GOLD[3])
    p.ellipse(160, 94, 2.2, 2.2, rgba("f4f0d8"))
    p.ellipse(161, 93.5, 1.8, 1.8, P.GOLD[3])
    return p


def hand(hour):
    """The single hand of the night clock, pointing at an hour. Anchored at its pivot."""
    a = math.radians(hour * 30)
    dx = math.sin(a) * 82
    dy = -math.cos(a) * 48
    pad = 5
    w = int(abs(dx)) + pad * 2 + 1
    h = int(abs(dy)) + pad * 2 + 1
    p = Pix(w, h)
    px = pad + (int(abs(dx)) if dx < 0 else 0)
    py = pad + (int(abs(dy)) if dy < 0 else 0)
    ex, ey = px + dx, py + dy
    gold = P.GOLD
    p.line(px, py, ex, ey, gold[3])
    # a second line beside the first so the hand has some body
    nx, ny = -dy, dx
    nl = math.hypot(nx, ny) or 1
    ox, oy = round(nx / nl), round(ny / nl)
    p.line(px + ox, py + oy, ex - dx * 0.25 + ox, ey - dy * 0.25 + oy, gold[2])
    # the tip: a little star
    for k in range(4):
        b = k * math.pi / 2
        p.line(ex, ey, ex + math.cos(b) * 3, ey + math.sin(b) * 3, gold[4])
    p.set(int(round(ex)), int(round(ey)), W)
    # and a counterweight behind the pivot
    p.ellipse(px - dx * 0.12, py - dy * 0.12, 1.6, 1.6, gold[2])
    p.outline(rgba("1b1426"))
    return p, px, py


# --- the first morning (192x108) ------------------------------------------------------------------

def vision_morning_1():
    """The sun coming up over the rim of the world, and the Hours squinting at it."""
    p = Pix(VW, VH)
    sky(p, rgba("1a1640"), rgba("f6a87a"), 82)
    stars(p, 24, 34, 31, 0.6)
    for y in range(82, VH):
        for x in range(VW):
            p.set(x, y, rgba("2a1a2e"))
    sun(p, 96, 82, 16)
    # the rim of the world, curving away at both ends
    for x in range(VW):
        top = int(80 + ((x - 96) / 96) ** 2 * 10)
        for y in range(top, VH):
            p.set(x, y, mix(rgba("24162a"), rgba("120a18"), (y - top) / 30))
    # light running along the rim
    for x in range(30, 162):
        top = int(80 + ((x - 96) / 96) ** 2 * 10)
        p.set(x, top, rgba("ffd27a", int(200 - abs(x - 96) * 2.5)))
    # the twelve Hours in a long row, every one of them shading its eyes
    for i in range(12):
        x = 10 + i * 15 + (6 if i >= 6 else 0)
        if 80 < x < 112:
            continue
        top = int(80 + ((x - 96) / 96) ** 2 * 10)
        hgt = 15 + int(hash2(i, 2, 1) * 6)
        col = rgba("0e0814")
        figure(p, x, top, hgt, col, facing=1 if x < 96 else -1, hair=i % 3 == 0)
        # an arm up across the brow
        hy = top - hgt + max(2, hgt // 6) + 1
        p.line(x, hy + 3, x + (3 if x < 96 else -3), hy - 1, col)
    return p


def vision_morning_2():
    """The light going from isle to isle, and a lantern blown out on every one."""
    p = Pix(VW, VH)
    sky(p, rgba("5a7ab8"), rgba("ffd8a8"))
    for i in range(6):
        cloud(p, int(hash2(i, 5, 1) * VW), int(14 + hash2(i, 5, 2) * 40), 24 + int(hash2(i, 5, 3) * 20), rgba("fff4e8", 150))
    sun(p, 18, 20, 10)
    isles = ((40, 46, 18, P.GRASS), (70, 34, 16, P.SAND), (98, 52, 20, P.LEAF), (126, 30, 14, P.SILK),
             (150, 58, 18, P.STONE), (176, 40, 14, P.MOSS))
    for k, (x, y, w, top) in enumerate(isles):
        floating_isle(p, x, y, w, top, k * 5 + 3)
        # somebody on every isle, and a little curl of smoke from a lantern just put out
        figure(p, x + 3, y - 1, 9, rgba("2a1a2e"), facing=-1)
        for s in range(4):
            p.set(x + 6 + s // 2, y - 8 - s, rgba("e8e8f0", 180 - s * 35))
        p.rect(x + 5, y - 5, 2, 2, rgba("6a5a4a"))
    # a ray of the new light sweeping across them all
    for x in range(VW):
        for y in range(VH):
            if abs((y - 20) - (x - 18) * 0.22) < 6 and x > 24:
                c = p.get(x, y)
                if c[3]:
                    p.set(x, y, mix(c, rgba("fff0c0"), 0.25))
    return p


def vision_morning_3():
    """Hearthstead in the first morning, and the bees out to see what all the fuss is about."""
    p = Pix(VW, VH)
    sky(p, rgba("8ac0e8"), rgba("fff0d0"), 70)
    sun(p, 160, 22, 11)
    hills(p, 66, 8, rgba("7ab05a"), 3)
    hills(p, 76, 5, rgba("5a9a4a"), 8)
    for y in range(84, VH):
        for x in range(VW):
            p.set(x, y, rgba("4e8a3e") if (x + y) % 7 else rgba("5e9a4a"))
    # the cottage
    p.rect(58, 52, 44, 32, rgba("e8d8b8"))
    for y in range(34, 52):
        hw = int((y - 34) * 1.4) + 4
        p.hline(80 - hw, 80 + hw, y, rgba("a85a3a") if y % 3 else rgba("8a4a30"))
    p.rect(74, 66, 10, 18, rgba("6a4a2a"))
    p.rect(62, 58, 8, 7, rgba("ffe6a0"))
    p.rect(90, 58, 8, 7, rgba("ffe6a0"))
    p.rect(92, 30, 5, 10, rgba("8a7a6a"))
    # and nobody needs the lantern by the door any more
    p.rect(86, 64, 3, 4, rgba("4a3a2a"))
    for s in range(3):
        p.set(87 + s % 2, 62 - s, rgba("e8e8f0", 150 - s * 40))
    # beehives and bees
    for hx in (124, 138):
        for k in range(4):
            p.rect(hx - 5 + k, 74 + k * 3, 10 - k * 2, 3, rgba("f2cb52") if k % 2 else rgba("d19b2c"))
        p.rect(hx - 1, 84, 2, 2, rgba("3a2a1a"))
    for i in range(22):
        x = int(110 + hash2(i, 13, 1) * 60)
        y = int(56 + hash2(i, 13, 2) * 24)
        p.set(x, y, rgba("2a1a0a"))
        p.set(x + 1, y, rgba("f6c840"))
    # flowers along the front
    for i in range(30):
        x = int(hash2(i, 17, 1) * VW)
        y = int(86 + hash2(i, 17, 2) * 18)
        p.set(x, y, [rgba("ffb8c8"), rgba("fff0a0"), rgba("ffffff"), rgba("c8a0ff")][i % 4])
    return p


VISIONS = {"morning_1": vision_morning_1, "morning_2": vision_morning_2, "morning_3": vision_morning_3}


def build(sprites):
    sprites["map.night"] = (night_map().img, 0, 0)
    for hour in range(12):
        img, ox, oy = hand(hour)
        sprites["map.hand.%d" % hour] = (img.img, ox, oy)
