"""Big pictures: the maps of the world, the title screen, the memories and the ending."""
import os
import re

from PIL import Image

from px import Pix, rgba, mix
import palette as P
import charts
import ending
import font as F
import memories
import nightscenes
import title

INK = P.INK
W = rgba("ffffff")
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))


def regions():
    src = open(os.path.join(ROOT, "src/main/java/dev/softwarevault/lanternbound/game/data/Regions.java"), encoding="utf-8").read()
    out = {}
    pat = (r'add\("([a-z]+)",\s*"([^"]+)",\s*"[^"]+",\s*EnumSet\.[^;]*?\),\s*(-?\d+),\s*List\.of\([^)]*\),\s*"[a-z_]*",\s*"[a-z_]*",'
           r'\s*"[a-z_+]*",\s*(\d+),\s*(\d+),\s*\'.\',\s*\'.\',\s*List\.of\([^)]*\),\s*"([a-z]+)",\s*(true|false)\)')
    for m in re.finditer(pat, src, re.S):
        out[m.group(1)] = dict(name=m.group(2), level=int(m.group(3)), x=int(m.group(4)), y=int(m.group(5)), set=m.group(6), side=m.group(7) == "true")
    listed = len(re.findall(r'\tadd\("', src))
    assert len(out) == listed, "read %d of the %d isles in Regions.java" % (len(out), listed)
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
    title.build(sprites)


def build(sprites):
    charts.build(sprites, regions(), routes(), nightscenes.night_regions())
    nightscenes.build(sprites)
    title_bits(sprites)
    ending.build(sprites)
    memories.build(sprites)
