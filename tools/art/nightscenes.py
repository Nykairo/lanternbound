"""The hand of the night clock, which marks on the map how far you've come."""
import math
import re

import javadata
from px import Pix, rgba
import palette as P

W = P.WHITE


def night_regions():
    """(id, hour, set) for the twelve hours, read from the Java table like everything else."""
    src = javadata._read("data/Regions.java")
    out = []
    for m in re.finditer(r'hour\((\d+), "([a-z]+)",.*?, "([a-z]+)"\);', src, re.S):
        out.append((m.group(2), int(m.group(1)), m.group(3)))
    return out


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


def build(sprites):
    for hour in range(12):
        img, ox, oy = hand(hour)
        sprites["map.hand.%d" % hour] = (img.img, ox, oy)
