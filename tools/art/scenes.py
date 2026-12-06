"""Big pictures: the world map, the title screen, the ending's little stage and the memories."""
import math
import os
import re

from PIL import Image

from px import Pix, rgba, mix, darker, lighter, hash2, smooth_noise
import palette as P
import font as F

INK = P.INK
W = rgba("ffffff")
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))


def regions():
    src = open(os.path.join(ROOT, "src/main/java/dev/softwarevault/lanternbound/game/data/Regions.java"), encoding="utf-8").read()
    out = {}
    pat = (r'add\("([a-z]+)",\s*"([^"]+)",\s*"[^"]+",\s*EnumSet\.[^;]*?\),\s*(-?\d+),\s*List\.of\([^)]*\),\s*"[a-z_]*",\s*"[a-z_]*",'
           r'\s*"[a-z_]*",\s*(\d+),\s*(\d+),\s*\'.\',\s*\'.\',\s*List\.of\([^)]*\),\s*"([a-z]+)",\s*(true|false)\)')
    for m in re.finditer(pat, src, re.S):
        out[m.group(1)] = dict(name=m.group(2), level=int(m.group(3)), x=int(m.group(4)), y=int(m.group(5)), set=m.group(6), side=m.group(7) == "true")
    return out


def routes():
    seen = set()
    folder = os.path.join(ROOT, "src/main/resources/assets/lanternbound/content/maps")
    for f in os.listdir(folder):
        if not f.endswith(".map"):
            continue
        src = f[:-4]
        for line in open(os.path.join(folder, f)):
            if line.startswith("exit "):
                dst = line.split()[5]
                seen.add(tuple(sorted((src, dst))))
    return sorted(seen)


def gradient(p, top, bottom, y0=0, y1=None):
    y1 = p.h if y1 is None else y1
    for y in range(y0, y1):
        t = (y - y0) / max(1, y1 - y0 - 1)
        c = mix(top, bottom, t)
        for x in range(p.w):
            # ordered dither so the bands don't look like stripes
            if (x + y) % 2 and t < 0.98:
                c2 = mix(top, bottom, min(1, t + 0.03))
                p.p[x, y] = c2
            else:
                p.p[x, y] = c


def stars(p, count, y_max, seed, bright=1.0):
    for i in range(count):
        x = int(hash2(i, seed, 1) * p.w)
        y = int(hash2(i, seed, 2) * y_max)
        a = int(120 + hash2(i, seed, 3) * 135 * bright)
        p.set(x, y, (255, 246, 222, min(255, a)))
        if hash2(i, seed, 4) > 0.93:
            p.set(x + 1, y, (255, 246, 222, a // 2))
            p.set(x - 1, y, (255, 246, 222, a // 2))
            p.set(x, y + 1, (255, 246, 222, a // 2))
            p.set(x, y - 1, (255, 246, 222, a // 2))


def cloud(p, cx, cy, w, col):
    for i in range(5):
        p.ellipse(cx - w / 2 + i * w / 4, cy + (i % 2), w / 5 + 1, w / 9 + 1, col)


ISLE_TOP = {
    "meadow": P.GRASS, "town": P.GRASS, "fields": P.SAND, "forest": P.LEAF, "lune": P.TEAL, "silk": P.SILK,
    "mine": P.STONE, "crystal": P.CRYSTAL, "swamp": P.MOSS, "cinder": P.EMBER, "crypt": P.BONE,
    "void": P.VIOLET, "rift": P.TEAL, "snow": P.ICE, "still": P.GOLD,
}


def floating_isle(p, cx, cy, w, top, seed):
    """A little island: grassy top, rocky body tapering into a point."""
    h = int(w * 0.75)
    for y in range(h):
        t = y / h
        half = w / 2 * (1 - t ** 1.6) + (smooth_noise(y, seed, 3, seed) - 0.5) * 2
        for x in range(int(cx - half), int(cx + half) + 1):
            c = P.EARTH[2] if t < 0.3 else P.EARTH[1] if t < 0.65 else P.EARTH[0]
            if (x * 3 + y * 5 + seed) % 11 == 0:
                c = darker(c, 0.2)
            p.set(x, cy + y, c)
    p.ellipse(cx, cy, w / 2 + 1, w / 6 + 1, top[1])
    p.ellipse(cx, cy - 1, w / 2, w / 6, top[2])
    p.ellipse(cx - w / 8, cy - 2, w / 4, w / 12, top[3])


def world_map():
    p = Pix(320, 180)
    gradient(p, rgba("1a1236"), rgba("3a2a5a"))
    stars(p, 90, 180, 7, 0.7)
    for i in range(10):
        cloud(p, int(hash2(i, 3, 1) * 320), int(30 + hash2(i, 3, 2) * 140), 30 + int(hash2(i, 3, 3) * 30), rgba("4a3a6a", 150))
    reg = regions()
    # the sunset glow behind the Still Court
    sc = reg.get("stillcourt")
    if sc:
        for r in range(40, 0, -2):
            p.ellipse(sc["x"], sc["y"] + 4, r * 1.4, r * 0.6, rgba("f5862a", int(10 + (40 - r) * 3)))
    # lantern routes, dotted
    for a, b in routes():
        if a not in reg or b not in reg:
            continue
        ax, ay, bx, by = reg[a]["x"], reg[a]["y"], reg[b]["x"], reg[b]["y"]
        n = int(math.hypot(bx - ax, by - ay) / 4)
        for i in range(1, n):
            t = i / n
            x = ax + (bx - ax) * t
            y = ay + (by - ay) * t + math.sin(t * math.pi) * 6
            p.set(int(x), int(y), rgba("f6b93b", 170))
    for rid, r in reg.items():
        w = 26 if not r["side"] else 20
        if rid in ("lanternvale", "stillcourt"):
            w = 32
        floating_isle(p, r["x"], r["y"] + 3, w, ISLE_TOP.get(r["set"], P.GRASS), len(rid))
    # a compass rose in the corner, because every map needs one
    cx, cy = 300, 160
    p.line(cx, cy - 9, cx, cy + 9, P.GOLD[3])
    p.line(cx - 9, cy, cx + 9, cy, P.GOLD[2])
    p.set(cx, cy - 10, W)
    return p


def map_bits(sprites):
    sprites["map.world"] = (world_map().img, 0, 0)
    p = Pix(30, 22)
    for (cx, cy, rx, ry) in ((10, 12, 9, 7), (19, 10, 10, 8), (15, 15, 11, 6)):
        p.ellipse(cx, cy, rx, ry, rgba("2a2046"))
    for (cx, cy, rx, ry) in ((9, 10, 6, 4), (19, 8, 7, 5)):
        p.ellipse(cx, cy, rx, ry, rgba("3a2e5a"))
    sprites["map.fog"] = (p.img, 0, 0)
    for lit in (False, True):
        p = Pix(10, 12)
        p.rect(2, 3, 6, 8, P.LANTERN[1] if lit else P.STONE[1])
        p.rect(3, 4, 4, 6, P.LANTERN[5] if lit else P.STONE[3])
        p.hline(1, 8, 2, INK)
        p.set(4, 1, INK)
        p.set(5, 1, INK)
        p.outline(INK)
        sprites["map.node_lit" if lit else "map.node"] = (p.img, 0, 0)


# --- title screen -------------------------------------------------------------------------

def logo():
    glyphs = {}
    F.build(glyphs, {})
    text = "LANTERNBOUND"
    scale = 3
    widths = [glyphs["font.%d" % ord(c)][0].size[0] for c in text]
    total = sum(widths) * scale + (len(text) - 1) * scale + 8
    h = 9 * scale + 10
    img = Image.new("RGBA", (total, h), (0, 0, 0, 0))
    x = 4
    top_col, bot_col = P.LANTERN[5], P.GOLD[2]
    for i, c in enumerate(text):
        g = glyphs["font.%d" % ord(c)][0]
        gp = g.load()
        for gy in range(g.size[1]):
            for gx in range(g.size[0]):
                if gp[gx, gy][3]:
                    col = mix(top_col, bot_col, gy / 8)
                    for sy in range(scale):
                        for sx in range(scale):
                            img.putpixel((x + gx * scale + sx, 3 + gy * scale + sy), col)
        x += (g.size[0] + 1) * scale
    p = Pix(total, h)
    p.img = img
    p.p = img.load()
    # thick dark outline, then a soft drop shadow
    p.outline(INK)
    p.outline(rgba("3a2410"))
    shadow = Image.new("RGBA", (total, h), (0, 0, 0, 0))
    sp = shadow.load()
    for y in range(h - 2):
        for x in range(total - 2):
            if p.p[x, y][3]:
                sp[x + 2, y + 2] = (10, 6, 18, 140)
    shadow.alpha_composite(img)
    return shadow


def title_bits(sprites):
    sprites["title.logo"] = (logo(), 0, 0)
    p = Pix(320, 64)
    for i in range(7):
        cx = 20 + i * 46 + int(hash2(i, 1, 1) * 10)
        w = 26 + int(hash2(i, 1, 2) * 22)
        cy = 30 + int(hash2(i, 1, 3) * 18)
        h = int(w * 0.8)
        for y in range(h):
            t = y / h
            half = w / 2 * (1 - t ** 1.5)
            for x in range(int(cx - half), int(cx + half) + 1):
                p.set(x % 320, cy + y, rgba("1e1538"))
        p.ellipse(cx, cy, w / 2 + 1, 3, rgba("2a1f4a"))
        for k in range(3):
            lx = int(cx - w / 3 + hash2(i, k, 9) * w * 0.6)
            p.set(lx % 320, cy - 1, P.LANTERN[4])
    for x in range(320):
        for y in range(56, 64):
            p.set(x, y, rgba("150f28"))
    sprites["title.isles"] = (p.img, 0, 0)
    p = Pix(6, 9)
    p.rect(1, 1, 4, 6, P.LANTERN[2])
    p.rect(2, 2, 2, 4, P.LANTERN[5])
    p.hline(1, 4, 7, P.WOOD[1])
    p.set(2, 8, P.LANTERN[4])
    sprites["title.lantern"] = (p.img, 3, 4)


# --- the ending's props -------------------------------------------------------------------

def retire_bits(sprites):
    # the little house on the hill: thatch, round door, a lantern by it
    p = Pix(64, 56)
    for y in range(26, 54):
        for x in range(6, 58):
            p.set(x, y, P.BONE[3] if (x // 5 + y // 4) % 2 else P.BONE[2])
    for x in range(6, 58):
        p.set(x, 53, P.STONE[2])
    for y in range(4, 30):
        hw = int((y - 4) * 1.25) + 4
        for x in range(32 - hw, 32 + hw):
            c = P.SAND[2] if (x + y * 2) % 5 else P.SAND[1]
            if y > 26:
                c = P.SAND[1]
            p.set(x, y, c)
    p.rect(44, 2, 6, 12, P.STONE[2])
    p.hline(43, 50, 2, P.STONE[3])
    p.ellipse(32, 44, 6, 7, P.WOOD[1])
    p.rect(26, 44, 13, 10, P.WOOD[1])
    p.ellipse(32, 44, 4.5, 5.5, P.WOOD[2])
    p.rect(28, 44, 9, 9, P.WOOD[2])
    p.set(35, 47, P.GOLD[3])
    for wx in (12, 44):
        p.rect(wx, 34, 9, 8, P.WOOD[1])
        p.rect(wx + 1, 35, 7, 6, P.LANTERN[4])
        p.vline(wx + 4, 35, 40, P.WOOD[1])
    p.rect(20, 40, 2, 13, P.WOOD[1])
    p.rect(18, 36, 6, 5, P.LANTERN[1])
    p.rect(19, 37, 4, 3, P.LANTERN[5])
    p.outline(INK)
    sprites["retire.house"] = (p.img, 0, 0)
    p = Pix(40, 16)
    for i in range(4):
        p.rect(2 + i * 2, 10 - i * 2, 22, 2, P.WOOD[3] if i % 2 else P.WOOD[2])
    for (x, y) in ((28, 11), (32, 12), (34, 9)):
        p.ellipse(x, y, 3, 2.5, P.STONE[3])
    p.outline(INK)
    sprites["retire.planks"] = (p.img, 0, 0)
    p = Pix(28, 14)
    p.rect(1, 2, 26, 3, P.WOOD[3])
    p.rect(1, 6, 26, 2, P.WOOD[4])
    for x in (3, 23):
        p.rect(x, 7, 2, 7, P.WOOD[1])
    p.outline(INK)
    sprites["retire.bench"] = (p.img, 0, 0)
    p = Pix(48, 26)
    p.rect(1, 2, 4, 23, P.WOOD[2])
    p.rect(43, 10, 4, 15, P.WOOD[2])
    p.rect(4, 14, 40, 6, P.WOOD[3])
    p.rect(4, 9, 40, 6, P.TEAL[3])
    p.hline(4, 43, 9, P.TEAL[4])
    for x in range(8, 44, 6):
        p.vline(x, 9, 14, P.TEAL[2])
    p.rect(5, 8, 9, 4, P.BONE[4])
    p.outline(INK)
    sprites["retire.bed"] = (p.img, 0, 0)
    p = Pix(40, 46)
    p.rect(0, 0, 40, 46, P.WOOD[1])
    gradient_rect(p, 3, 3, 34, 34, rgba("0b0820"), rgba("2a1740"))
    for i in range(12):
        p.set(5 + int(hash2(i, 5, 1) * 30), 5 + int(hash2(i, 5, 2) * 28), (255, 246, 222, 230))
    p.vline(20, 3, 36, P.WOOD[1])
    p.hline(3, 36, 19, P.WOOD[1])
    for y in range(0, 44):
        p.set(1 + (y % 3 == 0), y, P.RED[2])
        p.set(38 - (y % 3 == 0), y, P.RED[2])
    p.rect(0, 38, 40, 4, P.WOOD[3])
    p.outline(INK)
    sprites["retire.window"] = (p.img, 0, 0)
    p = Pix(12, 16)
    p.rect(1, 13, 10, 3, P.WOOD[2])
    p.rect(3, 4, 6, 9, P.STONE[1])
    p.rect(4, 5, 4, 7, rgba("2a2030"))
    p.hline(2, 9, 3, INK)
    p.set(5, 1, INK)
    p.set(6, 2, INK)
    p.outline(INK)
    sprites["retire.lantern"] = (p.img, 0, 0)
    for stage in range(4):
        p = Pix(12, 18)
        h = [2, 6, 10, 14][stage]
        for x in (5, 6):
            p.vline(x, 17 - h, 17, P.GRASS[2])
        if stage >= 1:
            p.line(6, 17 - h // 2, 10, 15 - h // 2, P.GRASS[3])
            p.line(5, 16 - h // 2, 1, 14 - h // 2, P.GRASS[3])
        if stage >= 2:
            p.ellipse(6, 17 - h, 2.5, 2, P.GRASS[4])
        if stage == 3:
            p.ellipse(6, 4, 3, 3, P.EMBER[4])
            p.ellipse(3, 9, 2, 2, P.RED[3])
        p.outline(INK)
        sprites["retire.crop%d" % stage] = (p.img, 0, 0)
    p = Pix(14, 16)
    p.rect(2, 4, 10, 11, P.STONE[3])
    p.ellipse(7, 5, 5, 3.5, P.STONE[3])
    p.rect(2, 4, 2, 11, P.STONE[2])
    p.rect(5, 6, 4, 5, P.STONE[1])
    p.set(6, 8, P.LANTERN[4])
    p.set(7, 8, P.LANTERN[4])
    p.hline(1, 12, 15, P.GRASS[3])
    p.outline(INK)
    sprites["retire.stone"] = (p.img, 0, 0)


def gradient_rect(p, x0, y0, w, h, top, bottom):
    for y in range(y0, y0 + h):
        c = mix(top, bottom, (y - y0) / max(1, h - 1))
        for x in range(x0, x0 + w):
            p.set(x, y, c)


# --- memories (192x108 paintings) -------------------------------------------------------------

VW, VH = 192, 108


def sky(p, top, bottom, horizon=None):
    gradient(p, top, bottom, 0, horizon or VH)


def sun(p, cx, cy, r, glow=True):
    if glow:
        for k in range(6, 0, -1):
            p.ellipse(cx, cy, r + k * 5, r + k * 4, rgba("ffb85a", 18 + (6 - k) * 6))
    p.ellipse(cx, cy, r, r, rgba("ffcf6a"))
    p.ellipse(cx - r * 0.2, cy - r * 0.2, r * 0.7, r * 0.7, rgba("fff0b0"))


def hills(p, base, amp, col, seed, freq=0.04):
    for x in range(VW):
        top = int(base - amp * (smooth_noise(x * freq * 10, seed, 10, seed) - 0.5) * 2)
        for y in range(top, VH):
            p.set(x, y, col)


def figure(p, x, base, height, col, lantern=False, hair=False, sitting=False, holding_sun=False, facing=1, child=False):
    """A painted silhouette person standing on base."""
    h = height
    head = max(2, h // 6)
    body_top = base - h + head * 2
    if sitting:
        body_top = base - h * 2 // 3 + head * 2
    hy = body_top - head
    p.ellipse(x, hy, head, head + 0.5, col)
    for y in range(body_top, base - (h // 3 if not sitting else 0)):
        hw = max(1, int(h / 9 + (y - body_top) / max(1, h) * h / 6))
        for xx in range(x - hw, x + hw + 1):
            p.set(xx, y, col)
    if not sitting:
        for y in range(base - h // 3, base + 1):
            p.set(x - 1 - (y - base + h // 3) // 4, y, col)
            p.set(x + 1 + (y - base + h // 3) // 4, y, col)
    else:
        p.line(x, base - 2, x + facing * h // 3, base - 2, col)
        p.line(x + facing * h // 3, base - 2, x + facing * h // 3, base + 2, col)
    if hair:
        for k in range(h // 3):
            p.set(x - facing * (head + 1), hy + k, col)
            p.set(x - facing * (head + 2), hy + k + 1, col)
    if lantern:
        lx = x + facing * (h // 4 + 2)
        ly = body_top + h // 4
        p.line(x + facing * 2, body_top + 3, lx, ly - 2, col)
        for k in range(4, 0, -1):
            p.ellipse(lx, ly, k * 2.2, k * 2, rgba("ffd27a", 25 + (4 - k) * 20))
        p.rect(lx - 1, ly - 1, 3, 4, rgba("ffe07a"))
    if holding_sun:
        sx, sy = x + facing * (h // 3), body_top - head * 2
        p.line(x, body_top + 2, sx, sy + 4, col)
        sun(p, sx, sy - 2, max(4, h // 4))


def lantern_dot(p, x, y, size=1):
    for k in range(3, 0, -1):
        p.ellipse(x, y, k * size * 1.3, k * size * 1.1, rgba("ffd27a", 30 + (3 - k) * 30))
    p.set(x, y, rgba("fff0b0"))


def vision_lamplighters_1():
    p = Pix(VW, VH)
    sky(p, rgba("2a2050"), rgba("e88a5a"), 78)
    stars(p, 30, 40, 3, 0.6)
    hills(p, 80, 8, rgba("4a2e48"), 3)
    hills(p, 92, 6, rgba("2c1a30"), 7)
    path_y = lambda x: 92 - x * 0.08
    for i, x in enumerate(range(12, 120, 18)):
        lantern_dot(p, x, int(path_y(x)) - 10, 1)
        p.vline(x, int(path_y(x)) - 9, int(path_y(x)), rgba("1a1020"))
    figure(p, 136, 82, 22, rgba("140c1c"), lantern=True, facing=1)
    figure(p, 150, 81, 19, rgba("140c1c"), hair=True, facing=1)
    return p


def vision_lamplighters_2():
    p = Pix(VW, VH)
    sky(p, rgba("3a2058"), rgba("f6a05a"), 70)
    sun(p, 120, 70, 12)
    for x in range(VW):
        for y in range(70, VH):
            p.set(x, y, mix(rgba("3a2040"), rgba("140c1c"), (y - 70) / 38))
    for x in range(40, 120):
        y = 70 + int(math.sin(x * 0.07) * 1)
        p.set(x, y, rgba("ffcf6a", 140))
    figure(p, 70, 74, 15, rgba("0e0814"), hair=True, sitting=True, facing=1)
    figure(p, 54, 74, 21, rgba("0e0814"), lantern=True, facing=1)
    return p


def vision_lamplighters_3():
    p = Pix(VW, VH)
    sky(p, rgba("2a1838"), rgba("c86a4a"), VH)
    for x in range(VW):
        for y in range(84, VH):
            p.set(x, y, rgba("1c1220"))
    # the grey creeping in from the edges
    for y in range(VH):
        for x in range(VW):
            edge = min(x, VW - 1 - x) / 40
            if edge < 1 and hash2(x, y, 2) > edge:
                c = p.get(x, y)
                g = (c[0] + c[1] + c[2]) // 3
                p.set(x, y, (g, g, g, 255))
    figure(p, 96, 84, 26, rgba("0e0814"), holding_sun=True, facing=1)
    p.line(70, 86, 86, 86, rgba("2a2030"))
    p.ellipse(74, 85, 3, 2, rgba("2a2030"))
    return p


def vision_journal_1():
    p = Pix(VW, VH)
    gradient(p, rgba("120c18"), rgba("2a1c24"))
    for k in range(8, 0, -1):
        p.ellipse(140, 40, k * 10, k * 8, rgba("ffb85a", 10 + (8 - k) * 4))
    p.rect(138, 40, 4, 16, P.BONE[4])
    p.set(139, 38, P.LANTERN[5])
    p.set(140, 37, P.LANTERN[4])
    p.rect(40, 60, 110, 8, rgba("3a2a2a"))
    p.rect(52, 30, 86, 32, rgba("e8d8b0"))
    p.vline(95, 30, 61, rgba("b8a880"))
    for y in range(36, 58, 4):
        p.hline(58, 58 + int(20 + hash2(y, 1, 1) * 12), y, rgba("5a4a3a"))
        p.hline(100, 100 + int(18 + hash2(y, 2, 1) * 14), y, rgba("5a4a3a"))
    return p


def vision_journal_2():
    p = Pix(VW, VH)
    sky(p, rgba("4a3050"), rgba("e8905a"), 76)
    sun(p, 96, 64, 14)
    for x in range(VW):
        for y in range(76, VH):
            p.set(x, y, rgba("8a6a3a") if abs(x - 96) < (y - 70) * 0.9 else rgba("2a1c24"))
    for (x, h) in ((30, 16), (52, 14), (140, 15), (164, 17)):
        figure(p, x, 86, h, rgba("6a6070"), facing=1 if x < 96 else -1)
    figure(p, 96, 84, 22, rgba("0e0814"), holding_sun=False, lantern=True, facing=1)
    return p


def vision_odile_1():
    p = Pix(VW, VH)
    sky(p, rgba("4a2a50"), rgba("f0a060"), 74)
    sun(p, 150, 60, 13)
    for x in range(VW):
        for y in range(74, VH):
            p.set(x, y, rgba("9a7a40") if abs(x - 110) < (y - 60) * 0.8 else rgba("2a1c24"))
    figure(p, 142, 80, 22, rgba("0e0814"), lantern=False, facing=1)
    figure(p, 84, 90, 14, rgba("140c1c"), lantern=True, hair=True, facing=1, child=True)
    return p


def vision_odile_2():
    p = Pix(VW, VH)
    sky(p, rgba("3a2448"), rgba("d0805a"), 74)
    sun(p, 160, 58, 11)
    for x in range(VW):
        for y in range(74, VH):
            p.set(x, y, rgba("8a6a3a") if abs(x - 100) < (y - 62) * 0.8 else rgba("22161e"))
    figure(p, 168, 76, 14, rgba("0e0814"), facing=1)
    figure(p, 62, 98, 16, rgba("140c1c"), lantern=True, hair=True, facing=1)
    return p


def vision_dawn_1():
    p = Pix(VW, VH)
    sky(p, rgba("0b0820"), rgba("2a1a48"))
    stars(p, 60, VH, 11, 0.8)
    for i in range(9):
        cx = 14 + i * 21
        cy = 40 + int(hash2(i, 4, 1) * 50)
        w = 12 + int(hash2(i, 4, 2) * 10)
        floating_isle(p, cx, cy, w, P.GRASS, i)
        lantern_dot(p, cx, cy - 4, 1)
    return p


def vision_dawn_2():
    p = Pix(VW, VH)
    sky(p, rgba("0b0820"), rgba("2a1a48"), 80)
    stars(p, 40, 60, 5, 0.7)
    for i in range(30):
        lantern_dot(p, int(hash2(i, 8, 1) * VW), int(hash2(i, 8, 2) * 60), 1)
    for x in range(VW):
        for y in range(80, VH):
            p.set(x, y, rgba("1a2a1e"))
    p.rect(110, 58, 40, 24, rgba("2a1c20"))
    for y in range(40, 60):
        hw = int((y - 40) * 1.3)
        p.hline(130 - hw, 130 + hw, y, rgba("3a2a1e"))
    p.rect(122, 64, 8, 8, rgba("ffd27a"))
    figure(p, 96, 84, 17, rgba("0e0814"), hair=True, facing=1)
    p.rect(99, 72, 4, 3, rgba("0e0814"))
    return p


def vision_dawn_3():
    p = Pix(VW, VH)
    sky(p, rgba("060414"), rgba("1c1238"))
    stars(p, 120, VH, 13, 0.9)
    for (x, y) in ((92, 30), (98, 28)):
        for k in range(4, 0, -1):
            p.ellipse(x, y, k * 2, k * 2, rgba("ffe6b0", 30 + (4 - k) * 30))
        p.rect(x - 1, y - 1, 2, 2, W)
    for x in range(VW):
        top = int(96 - 6 * math.sin(x * 0.03))
        for y in range(top, VH):
            p.set(x, y, rgba("0e0a18"))
    for x in (70, 96, 122):
        p.rect(x - 2, 82, 4, 14, rgba("0e0a18"))
    return p


VISIONS = {
    "lamplighters_1": vision_lamplighters_1, "lamplighters_2": vision_lamplighters_2, "lamplighters_3": vision_lamplighters_3,
    "journal_1": vision_journal_1, "journal_2": vision_journal_2, "odile_1": vision_odile_1, "odile_2": vision_odile_2,
    "dawn_1": vision_dawn_1, "dawn_2": vision_dawn_2, "dawn_3": vision_dawn_3,
}


def build(sprites):
    import nightscenes  # the second act's paintings; that file borrows the brushes from this one
    VISIONS.update(nightscenes.VISIONS)
    map_bits(sprites)
    nightscenes.build(sprites)
    title_bits(sprites)
    retire_bits(sprites)
    for name, fn in VISIONS.items():
        sprites["vision." + name] = (fn().img, 0, 0)
