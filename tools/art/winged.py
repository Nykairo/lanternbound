"""Small foes with wings: modelled like the hounds and beetles in vermin.py.

Everybody looks to the right. Poses: 0 and 1 are the two beats of a wing (or of a sway), "wind" is the breath before an
attack, "act" the attack itself.
"""
import math

import numpy as np

from clay import Clay, Mini, fur
from px import darker, mix, rgba
import palette as P

INK = P.INK
W = P.WHITE


def pal(*h):
    return [rgba(x) for x in h]


BONE = pal("6a5a4c", "a08e74", "d2c29c", "f2e8c8", "fffaea")


def _wing(c, ramp, bone, shoulder, wrist, tips, foot, z, part):
    """A leather wing: one long bone up to the wrist, fingers out from there, and skin between them with a scalloped edge."""
    pts = [shoulder, wrist, tips[0]]
    for a, b in zip(tips, tips[1:]):
        # between two fingers the skin is drawn in towards the wrist
        mx, my = (a[0] + b[0]) / 2.0, (a[1] + b[1]) / 2.0
        pts += [(mx + (wrist[0] - mx) * 0.24, my + (wrist[1] - my) * 0.24), b]
    pts += [((tips[-1][0] + foot[0]) / 2.0 + (shoulder[0] - tips[-1][0]) * 0.12, (tips[-1][1] + foot[1]) / 2.0 + (shoulder[1] - tips[-1][1]) * 0.2), foot]
    look = lambda x, y: -np.clip(np.hypot(x - wrist[0], y - wrist[1]) / 16.0, 0, 1) * 1.3 + 0.5
    c.slab(pts, ramp, z=z, mid=len(ramp) - 2.0, look=look, part=part)
    for t in tips[1:]:
        c.limb([wrist + (0.8,), t + (0.5,)], bone, z=z + 0.6, mid=2.2, part=part)
    c.limb([shoulder + (1.3,), wrist + (1.0,), tips[0] + (0.55,)], bone, z=z + 1.0, mid=3.0, part=part + 1)
    # the claw at the wrist
    c.limb([wrist + (0.7,), (wrist[0] + 0.9, wrist[1] - 2.0, 0.5)], BONE, z=z + 1.5, mid=3.0, part=part + 2)


def wyrmling(pose):
    c = Clay(60, 46)
    r = pal("1c1034", "33205a", "513486", "7650b0", "a07ed2", "cbb0ee")
    skin = pal("2a1540", "4a2464", "743c8c", "a45cae", "cf8acc")
    belly = pal("5c4a6e", "8c7898", "bfaabc", "e8d8d8")
    up, act, wind = pose in (0, "wind"), pose == "act", pose == "wind"
    dx, dy = (3 if act else -2 if wind else 0), (0 if up else -2)
    cx, cy = 30 + dx, 22 + dy
    far, near = darkest(skin), skin
    for (z, ramp, o) in ((-8, far, 3.0), (7, near, 0.0)):
        s = (cx + 1.5 + o, cy - 3.5)
        if up:
            _wing(c, ramp, r, s, (cx - 1.0 + o * 1.2, cy - 15), [(cx - 15 + o * 2, cy - 17), (cx - 14.5 + o * 2, cy - 7), (cx - 9 + o * 1.4, cy - 2.5)], (cx - 3 + o, cy), z, 40 + int(z))
        else:
            _wing(c, ramp, r, s, (cx - 7.0 + o * 1.2, cy - 6.5), [(cx - 17 + o * 1.6, cy + 6), (cx - 11.5 + o * 1.4, cy + 10.5), (cx - 5.5 + o, cy + 9)], (cx - 0.5 + o, cy + 3), z, 40 + int(z))
    # tail with a spade on it
    c.limb([(cx - 5, cy + 1, 2.8), (cx - 11, cy + 4, 1.9), (cx - 15.5, cy + 2.5, 1.2), (cx - 17.5, cy - 1.5, 0.8)], r, z=0, mid=2.6, part=1)
    c.slab([(cx - 17.4, cy - 7), (cx - 14.6, cy - 2.4), (cx - 17.4, cy - 0.8), (cx - 20.2, cy - 2.4)], skin, z=1, mid=3.2, across=1.4, part=2)
    # legs drawn up under it
    for (o, z) in ((3.0, -3), (0.0, 4)):
        c.limb([(cx - 3 + o, cy + 2.5, 2.4), (cx - 1.5 + o, cy + 6.5, 1.5), (cx - 4 + o, cy + 8.6, 1.0)], r, z=z, mid=2.6, part=6 + int(o))
        c.limb([(cx + 4.4 + o * 0.7, cy + 2.6, 1.5), (cx + 7.0 + o * 0.7, cy + 5.4, 1.0), (cx + 9.2 + o * 0.7, cy + 4.6 + (1 if act else 0), 0.7)], r, z=z, mid=2.8, part=8 + int(o))
    c.ball(cx, cy, 7.2, 4.9, r, z=2, turn=-0.12, mid=3.0, part=3)
    c.ball(cx + 1.2, cy + 2.3, 5.4, 2.6, belly, z=4.2, rz=1.4, turn=-0.12, mid=2.0, look=lambda x, y: np.where(np.floor(x) % 3 == 0, -0.8, 0), part=4)
    # neck and head
    hx, hy = cx + (13.5 if act else 9.0 if wind else 11.0), cy - (4.5 if act else 11.0 if wind else 8.5)
    c.limb([(cx + 4.5, cy - 2, 3.0), ((cx + 5 + hx) / 2 + (0 if act else 1.0), (cy - 2 + hy) / 2 + 1.0, 2.3), (hx - 1, hy + 0.5, 2.2)], r, z=3, mid=3.0, part=5)
    for k in range(3):
        t = k / 2.0
        c.slab([(cx - 2 + k * 3.2 - 1.2, cy - 4.2 - k * 0.6), (cx - 2.6 + k * 3.2, cy - 6.6 - k * 0.8), (cx - 2 + k * 3.2 + 1.2, cy - 4.4 - k * 0.6)], skin, z=3 + t, mid=3.4, part=10 + k)
    for (o, z) in ((1.4, 2), (0.0, 9)):
        c.limb([(hx - 1.6 + o, hy - 1.8, 1.1), (hx - 4.2 + o, hy - 4.2, 0.9), (hx - 7.4 + o, hy - 4.8, 0.55)], BONE, z=z, mid=3.0, part=14 + int(o * 2))
    c.limb([(hx + 1.4, hy + 2.2, 1.2), (hx + (4.8 if not act else 4.4), hy + (2.9 if not act else 4.6), 0.8)], r, z=5, mid=2.2, part=17)     # the jaw
    c.ball(hx, hy, 3.4, 2.9, r, z=7, mid=3.2, part=18)
    c.limb([(hx + 1.2, hy + 0.6, 2.1), (hx + 5.6, hy + 1.1, 1.4)], r, z=7.5, mid=3.3, part=18)
    p = c.done(line=0.5)
    ix, iy = int(hx), int(hy)
    p.set(ix + 1, iy - 1, P.LANTERN[5])
    p.set(ix + 2, iy - 1, P.LANTERN[3] if not wind else W)
    p.set(ix + 1, iy - 2, r[0])
    p.set(ix + 2, iy - 2, r[0])
    p.set(int(hx + 5.6), iy, r[0])
    if act:
        for (ddx, ddy, col) in ((6, 3, "fff0ff"), (7, 3, "e6a8ff"), (8, 3, "c070f0"), (7, 4, "c070f0"), (8, 2, "e6a8ff"), (9, 4, "8a44c8"), (10, 3, "8a44c8"), (6, 2, "e6a8ff"), (9, 2, "c070f0")):
            p.set(ix + ddx, iy + ddy, rgba(col))
        p.set(ix + 4, iy + 2, W)
    elif wind:
        p.set(ix + 5, iy + 2, rgba("e6a8ff"))
        p.set(ix + 4, iy + 2, rgba("fff0ff"))
    else:
        p.set(ix + 4, iy + 2, W)
    return p


def darkest(ramp):
    return [darker(c, 0.42) for c in ramp]


def crowbat(pose):
    c = Mini(44, 42, 0.8)
    r = pal("120d1e", "231b38", "3a2f5a", "564a80", "7a70a8")
    skin = pal("241528", "42243e", "663a56", "8c5672", "b07c8e")
    up, act, wind = pose in (0, "wind"), pose == "act", pose == "wind"
    cx, cy = 22 + (1 if act else 0), 19 + (2 if act else -1 if wind else 1 if up else -1)
    for s in (-1, 1):
        if up:
            _wing(c, skin, r, (cx + s * 2.5, cy - 1.5), (cx + s * 8.5, cy - 9.5), [(cx + s * 17.5, cy - 8), (cx + s * 15.5, cy + 0.5), (cx + s * 10, cy + 3)], (cx + s * 3.5, cy + 3), -4, 30 + s * 5)
        else:
            _wing(c, skin, r, (cx + s * 2.5, cy - 1.0), (cx + s * 9.5, cy - 3.5), [(cx + s * 17.5, cy + 5.5), (cx + s * 12.5, cy + 9), (cx + s * 7, cy + 8)], (cx + s * 2.6, cy + 4), -4, 30 + s * 5)
        c.slab([(cx + s * 0.8, cy - 3.6), (cx + s * 3.0, cy - 9.2), (cx + s * 4.4, cy - 2.6)], r, z=3, mid=2.8, across=-0.9 * s, part=10 + s)
        c.slab([(cx + s * 1.9, cy - 3.8), (cx + s * 3.0, cy - 7.0), (cx + s * 3.6, cy - 3.4)], skin, z=3.4, mid=3.4, part=12 + s)
        c.limb([(cx + s * 1.6, cy + 4.4, 0.7), (cx + s * 1.9, cy + 6.2, 0.5)], BONE, z=1, mid=2.0, part=14 + s)
    c.ball(cx, cy + 0.6, 4.6, 5.0, r, z=4, mid=2.7, look=fur(1.3, 0.8, 4, 4.0, 1.5), part=1)
    c.ball(cx, cy + 2.6, 2.7, 2.6, r, z=7, rz=1, mid=3.6, look=fur(1.5, 0.9, 6, 3.0, 1.2), part=2)
    p = c.done(line=0.5)
    ix, iy = c.px(cx), c.px(cy)
    for s in (-3, 1):
        p.set(ix + s, iy - 1, P.EMBER[4])
        p.set(ix + s + 1, iy - 1, P.LANTERN[5] if wind or act else P.LANTERN[4])
        p.set(ix + s, iy - 2, r[0])
        p.set(ix + s + 1, iy - 2, r[0])
    # a mouth that is mostly two teeth
    for x in range(-2, 2):
        p.set(ix + x, iy + 1, rgba("6a1c2c") if act else r[0])
        if act:
            p.set(ix + x, iy + 2, rgba("8c2a3a"))
    p.set(ix - 2, iy + 2, W)
    p.set(ix + 1, iy + 2, W)
    return p


BIRDS = {
    # body, wing, tail, beak, eye
    "dread_crow": (pal("0a0914", "181629", "2a2945", "434a72", "6a7aa6"), pal("0a0914", "141225", "23223c", "383d62", "5a688e"), P.STONE[2:], P.RED[4]),
    "shrike": (pal("6a6c80", "9a9cb0", "c8cad8", "eceef6", "ffffff"), pal("12101c", "221f30", "363248", "514c66", "76708c"), pal("16141e", "2a2734", "4a4658"), W),
}


def bird(kind, pose):
    """A crow or a shrike on the ground: a hop, wings half open, and a beak that means it."""
    c = Clay(36, 30)
    body, wing, beak, eye = BIRDS[kind]
    act, wind, hop = pose == "act", pose == "wind", pose == 1
    dy = -2.5 if hop else 1.0 if wind else 0
    lean = 3.0 if act else -1.0 if wind else 0
    cx, cy, g = 17.0 + lean * 0.6, 17.4 + dy, 27.4
    hx, hy = cx + 6.6 + lean, cy - 6.0 + (4.0 if act else -0.6 if wind else 0)
    # legs
    for (o, z) in ((2.6, -3), (0.0, 3)):
        foot = g - (2.0 if hop else 0)
        c.limb([(cx - 0.5 + o, cy + 3.6, 1.0), (cx - 1.4 + o, cy + 6.4, 0.6), (cx - 0.2 + o, foot, 0.6)], beak, z=z, mid=1.4, part=30 + int(z))
        c.limb([(cx - 1.6 + o, foot + 0.2, 0.55), (cx + 2.4 + o, foot + 0.2, 0.55)], beak, z=z + 0.4, mid=1.6, part=30 + int(z))
    # tail: long feathers, one over the other
    for k in range(3):
        c.slab([(cx - 5, cy - 1.0 + k * 1.1), (cx - 13.5 - (k == 1), cy + 2.4 + k * 1.7), (cx - 13.0 - (k == 1), cy + 4.0 + k * 1.7), (cx - 4, cy + 1.6 + k * 1.1)], wing, z=-1 + k * 0.4, mid=2.6 - k * 0.5, part=10 + k)
    c.ball(cx, cy, 6.6, 4.5, body, z=2, turn=0.28 - (0.5 if act else 0), mid=2.9, look=fur(0.3, 0.45, 3, 5.0, 1.6), part=1)
    c.limb([(cx + 3.4, cy - 1.6, 3.4), (hx - 0.4, hy + 0.8, 2.6)], body, z=2.4, mid=3.0, part=1)
    c.ball(hx, hy, 3.2, 3.0, body, z=4, mid=3.1, part=2)
    if kind == "shrike":
        c.limb([(hx - 2.6, hy + 0.2, 1.1), (hx + 2.6, hy + 0.2, 1.1)], wing, z=6.4, mid=2.0, part=3)
    c.limb([(hx + 2.2, hy + 0.6, 1.4), (hx + 5.4, hy + 1.2, 0.9), (hx + 6.8, hy + (2.4 if kind == "shrike" else 1.8), 0.5)], beak, z=5, mid=2.2, part=4)
    # the wing: folded along the side, or up
    if hop:
        for k in range(5):
            a = -2.25 + k * 0.27
            c.limb([(cx + 0.5, cy - 1.4, 1.7), (cx + 0.5 + math.cos(a) * 11.5, cy - 1.4 + math.sin(a) * (12.5 - k * 0.8), 0.9)], wing, z=6 + k * 0.3, mid=3.2 - k * 0.24, part=20 + k)
        c.ball(cx + 0.6, cy - 1.6, 2.8, 2.2, wing, z=8, mid=3.2, part=26)
    else:
        drop = 1.6 if act else 0
        for k in range(3):
            c.limb([(cx + 2.6 - k * 0.6, cy - 1.8 + k * 1.5, 2.3 - k * 0.3), (cx - 4.5, cy + 0.4 + k * 1.5 - drop, 1.5), (cx - 10.5 + k * 1.8, cy + 2.6 + k * 1.2 - drop, 0.7)], wing, z=6 - k * 0.8, mid=3.0 - k * 0.4, part=20 + k)
        if kind == "shrike":
            c.limb([(cx - 2.6, cy - 0.6, 1.0), (cx + 1.2, cy - 1.0, 1.0)], body, z=9, mid=3.6, part=25)
    p = c.done(line=0.45)
    ix, iy = int(round(hx)), int(round(hy - 0.5))
    p.set(ix, iy, eye)
    p.set(ix + 1, iy, INK if kind == "shrike" else P.LANTERN[5] if wind or act else P.RED[2])
    if act:
        p.set(int(hx + 4.6), int(hy + 2.8), P.RED[3])
        p.set(int(hx + 3.6), int(hy + 2.8), P.RED[2])
    return p


def crow(pose):
    """The one that is only ever overhead. Its wings are as long as it is."""
    c = Mini(48, 46, 0.9)
    body, wing, beak, eye = BIRDS["dread_crow"]
    act, wind, up = pose == "act", pose == "wind", pose in (0, "wind")
    cx, cy = 22 + (3 if act else 0), 22 + (2 if act else 1 if up else -1.5)
    # each wing is a fan of long feathers; the far one is darker and a little further on
    for (o, z, dim) in ((3.4, -6, 0.9), (0.0, 7, 0.0)):
        sx, sy = cx + 1.0 + o, cy - 1.6
        for k in range(6):
            if up:
                a, long = -2.62 + k * 0.24, 17.0 - abs(k - 2.6) * 1.3
            elif act:
                a, long = 2.95 - k * 0.12, 17.0 - k * 1.5
            else:
                a, long = 2.62 - k * 0.22, 16.0 - abs(k - 2.2) * 1.3
            c.limb([(sx, sy, 2.0), (sx + math.cos(a) * long * 0.55, sy + math.sin(a) * long * 0.55, 1.6), (sx + math.cos(a) * long, sy + math.sin(a) * long, 0.7)], wing, z=z + k * 0.25, mid=3.3 - k * 0.22 - dim, part=20 + k + int(o) * 4)
        c.limb([(sx + 1.4, sy + 0.4, 2.2), (sx - 1.6, sy + (-2.4 if up else 2.0), 1.9)], wing, z=z + 2.2, mid=3.4 - dim, part=40 + int(o))
    for k in range(3):
        c.slab([(cx - 5, cy - 1.2 + k), (cx - 14.5, cy - 1.4 + k * 2.2), (cx - 14.0, cy + 0.6 + k * 2.2), (cx - 4, cy + 1.4 + k)], wing, z=-1 + k * 0.4, mid=2.6 - k * 0.5, part=10 + k)
    c.limb([(cx - 5.4, cy + 0.4, 2.4), (cx, cy + 0.4, 4.0), (cx + 5.4, cy - 0.8, 3.4)], body, z=2, mid=2.9, look=fur(0.2, 0.45, 3, 5.0, 1.6), part=1)
    hx, hy = cx + 9.6, cy - (0.2 if act else 3.4 if wind else 2.4)
    c.ball(hx, hy, 3.3, 3.0, body, z=4, mid=3.1, part=2)
    c.limb([(hx + 2.2, hy + 0.4, 1.4), (hx + 5.6, hy + 1.0, 0.9), (hx + 7.2, hy + 1.9, 0.5)], beak, z=5, mid=2.4, part=4)
    if act:
        c.limb([(hx + 2.0, hy + 1.8, 1.0), (hx + 5.4, hy + 3.8, 0.6)], beak, z=4.6, mid=1.8, part=5)
    for o in (0.0, 1.8):
        c.limb([(cx - 2.4 + o, cy + 3.6, 0.8), (cx - 5.0 + o, cy + 5.2, 0.6), (cx - 6.6 + o, cy + 4.8, 0.55)], beak, z=1 - o, mid=1.4, part=30)
    p = c.done(line=0.45)
    ix, iy = c.px(hx + 0.6), c.px(hy - 0.4)
    p.set(ix, iy, eye)
    p.set(ix + 1, iy, P.LANTERN[5] if wind or act else P.RED[2])
    return p


def paper_crow(pose):
    """A crow somebody folded out of a page: every side of it is one flat facet, and the page still has writing on it."""
    pap = pal("8c7a58", "b6a480", "d8c8a4", "f0e4c6", "fffaec")
    c = Clay(40, 40)
    act, wind, up = pose == "act", pose == "wind", pose in (0, "wind")
    x, y = 19 + (3 if act else -1 if wind else 0), 20 + (2 if act else 0 if up else -1)
    facet = lambda pts, z, mid, part: c.slab(pts, pap, z=z, mid=mid, part=part)
    # the far wing
    if up:
        facet([(x + 1, y - 1), (x + 5, y - 13), (x - 3, y - 6)], 0, 1.4, 1)
    else:
        facet([(x + 1, y), (x + 7, y + 7), (x - 3, y + 3)], 0, 1.0, 1)
    facet([(x - 5, y + 1), (x - 14, y - 5), (x - 11.5, y + 1.6)], 1, 3.6, 2)            # tail, upper side
    facet([(x - 5, y + 1), (x - 11.5, y + 1.6), (x - 13, y + 5)], 1, 1.8, 3)            # and lower side
    facet([(x - 6, y), (x + 7, y - 2.6), (x + 3, y + 5), (x - 3, y + 4.6)], 2, 2.2, 4)  # belly
    facet([(x - 6, y), (x + 7, y - 2.6), (x + 1, y + 1.6)], 3, 3.4, 5)                  # flank
    nx, ny = x + (12 if act else 9), y - (3 if act else 8 if wind else 7)
    facet([(x + 3, y - 1.6), (x + 7, y - 0.4), (nx + 0.4, ny + 1.4), (nx - 2.4, ny - 0.4)], 4, 3.8, 6)
    facet([(nx - 2.8, ny - 1.4), (nx + 1.8, ny - 2.2), (nx + 6.4, ny + 1.6), (nx + 0.4, ny + 1.6)], 5, 4.0, 7)
    facet([(nx + 0.4, ny + 1.2), (nx + 6.4, ny + 1.6), (nx + 1.0, ny + 3.0)], 5, 1.4, 8)
    # the near wing, creased down the middle
    if up:
        t = (x - 9, y - 15 if not wind else y - 13)
        facet([(x + 4, y - 1.6), t, (x - 4, y)], 6, 4.0, 9)
        facet([(x - 4, y), t, (x - 11, y - 6)], 6, 2.6, 10)
    else:
        t = (x - 8, y + 11)
        facet([(x + 4, y - 1.4), t, (x - 4, y - 0.4)], 6, 3.0, 9)
        facet([(x - 4, y - 0.4), t, (x - 11, y + 5)], 6, 1.8, 10)
    q = c.done(line=0.42, ink=rgba("3a2c1c"))
    q.set(int(nx), int(ny - 0.4), INK)
    q.set(int(nx) + 1, int(ny - 0.4), P.RED[3] if wind or act else INK)
    # a few words of whatever it was
    for (dx, dy, n) in ((-3, 1, 3), (1, 0, 2), (-2, 3, 3)):
        for k in range(n):
            if q.get(int(x + dx + k), int(y + dy))[3] and k % 3 != 2:
                q.set(int(x + dx + k), int(y + dy), mix(q.get(int(x + dx + k), int(y + dy)), rgba("5a4a6a"), 0.5))
    return q


def owlet(pose):
    c = Mini(36, 38, 0.9)
    r = pal("2e1e1a", "4c3428", "74543c", "9e7a54", "c6a478")
    face = pal("8a6a4c", "b89870", "dcc49c", "f6e8cc")
    act, wind, down = pose == "act", pose == "wind", pose == 1
    cx, cy = 18.0, 16.0 + (-1.5 if down else 1.5 if act else 0)
    # wings: up, down, or thrown forward
    for s in (-1, 1):
        for k in range(4):
            if down:
                a, long = 0.95 - k * 0.24, 9.5 - k * 0.7
            elif act:
                a, long = 0.35 - k * 0.24, 10 - k * 0.6
            else:
                a, long = -0.95 + k * 0.28 - (0.3 if wind else 0), 11 - k * 0.9
            c.limb([(cx + s * 4.0, cy - 0.6 + k * 0.7, 1.7), (cx + s * (4.0 + math.cos(a) * long), cy - 0.6 + math.sin(a) * long, 0.9)], r, z=-3 + k * 0.3, mid=3.0 - k * 0.3, part=20 + k + (s > 0) * 5)
        c.limb([(cx + s * 3.4, cy - 4.6, 1.3), (cx + s * 5.0, cy - 8.4, 0.6)], r, z=4, mid=2.8, part=12 + s)
        c.limb([(cx + s * 1.8, cy + 5.6, 0.8), (cx + s * 2.2, cy + 7.8, 0.6)], P.GOLD, z=0, mid=2.6, part=14 + s)
    c.ball(cx, cy, 6.2, 6.4, r, z=2, mid=2.8, look=fur(1.4, 0.5, 5, 4.0, 1.5), part=1)
    c.ball(cx, cy + 3.2, 4.2, 3.2, face, z=6, rz=1, mid=2.0, look=lambda x, y: np.where((np.floor(x + np.floor(y) * 2) % 4) == 0, -1.0, 0), part=2)
    for s in (-1, 1):
        c.ball(cx + s * 2.6, cy - 1.8, 2.9, 2.9, face, z=7, rz=1.4, mid=2.8, part=3 + (s > 0))
    p = c.done(line=0.4)
    ix, iy = c.px(cx), c.px(cy - 2)
    for ex in (ix - 4, ix + 1):
        for (dx, dy) in ((0, 0), (1, 0), (2, 0), (0, 1), (1, 1), (2, 1), (0, 2), (1, 2), (2, 2)):
            edge = dx in (0, 2) and dy in (0, 2)
            if not edge:
                p.set(ex + dx, iy + dy - 1, P.LANTERN[4] if (wind or act) else P.LANTERN[3])
        p.set(ex + 1, iy, INK)
        p.set(ex + 1, iy + 1, INK)
        if wind or act:
            p.set(ex + 1, iy - 1, P.LANTERN[5])
        p.set(ex + 2, iy - 1, W)
    p.set(ix, iy + 2, P.GOLD[2])
    p.set(ix - 1, iy + 2, P.GOLD[3])
    p.set(ix, iy + 3, P.GOLD[1])
    return p


def spoonbat(pose):
    """Somebody left the cutlery out at night. The wings are soup spoons, two on each side, and they clatter."""
    c = Mini(48, 42, 0.86)
    r = pal("120d1e", "231b38", "3a2f5a", "564a80", "7a70a8")
    silver = pal("2e2c3c", "5c5c72", "9494aa", "c8c8d8", "ececf4", "ffffff")
    up, act, wind = pose in (0, "wind"), pose == "act", pose == "wind"
    cx, cy = 24 + (1 if act else 0), 21 + (2 if act else -1 if wind else 1 if up else -1)
    for s in (-1, 1):
        for k, (a, long, size) in enumerate(((-0.62, 14.5, 1.0), (-0.12, 11.5, 0.82)) if up else ((0.22, 14.5, 1.0), (0.72, 11.0, 0.82))):
            a -= 0.2 if wind else -0.12 if act else 0
            x, y = cx + s * math.cos(a) * long, cy + math.sin(a) * long
            c.limb([(cx + s * 2.6, cy + k * 1.4, 0.8), (x - s * math.cos(a) * 3.4, y - math.sin(a) * 3.4, 0.7)], silver, z=-3 - k, mid=2.6, part=20 + k + (s > 0) * 4)
            c.ball(x, y, 4.4 * size, 2.9 * size, silver, z=-2 - k, turn=a * s, mid=3.4, shine=0.5, part=30 + k + (s > 0) * 4)
            c.ball(x + 0.3, y + 0.5, 3.2 * size, 1.9 * size, silver, z=0.6 - k, rz=0.6, turn=a * s, mid=2.0, gain=-2.2, part=30 + k + (s > 0) * 4)
        c.slab([(cx + s * 0.8, cy - 3.4), (cx + s * 2.8, cy - 8.4), (cx + s * 4.2, cy - 2.4)], r, z=3, mid=2.8, across=-0.9 * s, part=10 + s)
        c.limb([(cx + s * 1.5, cy + 4.2, 0.7), (cx + s * 1.8, cy + 6.0, 0.5)], silver, z=1, mid=2.0, part=14 + s)
    c.ball(cx, cy + 0.6, 4.4, 4.7, r, z=4, mid=2.7, look=fur(1.3, 0.8, 4, 4.0, 1.5), part=1)
    p = c.done(line=0.5)
    ix, iy = c.px(cx), c.px(cy)
    for s in (-3, 1):
        p.set(ix + s, iy - 1, P.RED[4])
        p.set(ix + s + 1, iy - 1, W if wind or act else P.RED[5] if len(P.RED) > 5 else rgba("ffb0a0"))
        p.set(ix + s, iy - 2, r[0])
        p.set(ix + s + 1, iy - 2, r[0])
    for x in range(-2, 2):
        p.set(ix + x, iy + 2, rgba("6a1c2c") if act else r[0])
    p.set(ix - 2, iy + 3, W)
    p.set(ix + 1, iy + 3, W)
    return p


FOES = {
    "wyrmling": wyrmling, "crowbat": crowbat, "dread_crow": crow, "shrike": lambda pose: bird("shrike", pose),
    "paper_crow": paper_crow, "owlet": owlet, "spoonbat": spoonbat,
}
