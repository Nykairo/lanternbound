"""The hero from head to toe at portrait size: the figure in the mirror, on the hero's page and in the diary.

The head is the one from the talking portrait (faces.py), so the hats from the stall fit it as they are. Below it
stands a whole little lamplighter with a coat, a belt, a scabbard and the lantern in one hand. Every part that has a
colour of its own is a grey layer of its own, like the small figure in hero.py:

  hero.<layer>.doll<pose>     pose 0 and 1 breathe, b blinks, v and w wave
"""
import numpy as np

from px import Pix, mix, trim
import palette as P
from clay import rough
import faces
from faces import BRASS, GLOWING, STEEL, WOOD, cap, hues, lock

INK = P.INK
# two pixels of air above and beside the portrait's square, the same as the big hats have
D = 2
W, H = 44, 70
# between the feet
ANCHOR = (22, 67)
POSES = "01bvw"
LAYERS = ("skin", "hair", "cloak", "legs", "boots", "scarf", "eyes", "beard", "body")
# the lantern's flame, for the light around it
FLAME = (32 + D, 53 + D)


class Tall(faces.Moved):
    D = D


def _sides(c, pts, ramp, **kw):
    c.limb(pts, ramp, **kw)
    c.limb([(40 - q[0],) + tuple(q[1:]) for q in pts], ramp, **kw)


def _lower(legs, boots):
    c = Tall(W, H, steps=3)
    _sides(c, [(16.0, 45, 3.5), (15.7, 52, 3.2), (15.6, 57, 2.9)], legs, z=0, mid=2.6, look=rough(0.3, 3, 4))
    _sides(c, [(15.4, 55.8, 3.5), (15.2, 61.4, 3.5)], boots, z=3, mid=2.6)
    _sides(c, [(12.0, 55.2, 1.2), (18.6, 55.2, 1.2)], boots, z=6, mid=3.2)
    c.ball(14.2, 62.7, 4.6, 2.5, boots, z=5, mid=2.7)
    c.ball(25.8, 62.7, 4.6, 2.5, boots, z=5, mid=2.7)
    return c


def _upper(cloak, skin, locks, wrap, chin, wave, scarf=False, bearded=False):
    """Everything from the hem of the coat up. The free hand is on the left of the picture."""
    c = Tall(W, H, steps=3)
    # the scabbard, slung low behind the free hand
    c.limb([(12.6, 42.4, 1.6), (6.2, 55.4, 1.3)], hues(P.WOOD[1]), z=-6, mid=2.8)
    c.limb([(6.5, 54.4, 1.7), (5.9, 56.4, 1.0)], BRASS, z=-5)
    # the coat
    hem = lambda x: np.where(np.abs(x - 22) < 2.2, -3.4 + np.abs(x - 22) * 1.3, 0) + np.sin(x * 1.1) * 0.5
    c.cloth([(28.6, 14.6, 25.4), (30.4, 11.6, 28.4), (35, 11.0, 29.0), (41, 10.6, 29.4), (48.6, 8.0, 32.0)], cloak, z=1, folds=4, deep=0.55, mid=2.5, gain=1.8,
            look=rough(0.25, 4, 5), hem=hem)
    c.cloth([(39.8, 10.0, 30.0), (42.6, 9.8, 30.2)], WOOD, z=6, mid=2.3)
    c.slab([(18, 39.4), (22.2, 39.4), (22.2, 43.0), (18, 43.0)], BRASS, z=14, mid=3.0, bevel=0.8)
    # the hilt over the hip
    c.limb([(13.6, 40.4, 1.1), (14.9, 36.6, 1.0)], WOOD, z=13, mid=2.9)
    c.limb([(11.6, 40.2, 0.9), (16.4, 41.6, 0.9)], STEEL, z=14, mid=3.4)
    c.ball(15.2, 35.6, 1.4, 1.3, BRASS, z=14, mid=3.2)
    # the arm with the lantern
    c.limb([(28.0, 32.2, 3.3), (31.0, 37.6, 3.0), (31.8, 42.4, 2.8)], cloak, z=8, mid=2.3, look=rough(0.25, 4, 6))
    c.ball(32.0, 45.0, 2.5, 2.4, skin, z=9, mid=2.5)
    # the free arm
    if wave is None:
        c.limb([(12.0, 32.2, 3.3), (9.2, 37.6, 3.0), (8.4, 42.4, 2.8)], cloak, z=15, mid=2.7, look=rough(0.25, 4, 6))
        c.ball(8.2, 45.0, 2.5, 2.4, skin, z=16, mid=2.7)
    else:
        ex, ey, hx, hy = wave
        c.limb([(12.0, 32.2, 3.3), (ex, ey, 3.0), (hx, hy, 2.6)], cloak, z=15, mid=2.7, look=rough(0.25, 4, 6))
        c.ball(hx - 0.3, hy - 2.7, 2.5, 2.6, skin, z=16, mid=2.8)
    # the head, exactly as in the portrait
    c.limb([(13.6, 29.4, 1.5), (17, 32.0, 1.7), (20, 33.0, 1.8), (23, 32.0, 1.7), (26.4, 29.4, 1.5)], cloak, z=8, mid=3.1)
    faces.neck(c, skin)
    faces.head(c, skin)
    faces.hair(c, dict(hairstyle="short", extra=[]), locks)
    if scarf:
        c.limb([(12.4, 29.4, 1.9), (15.8, 31.6, 2.4), (20, 32.4, 2.6), (24.2, 31.6, 2.4), (27.6, 29.4, 1.9)], wrap, z=9, look=lock(0.2, 0.6, 2))
        c.limb([(24.0, 32.2, 2.0), (25.4, 36, 2.2), (25.8, 40.6, 2.1)], wrap, z=9.4, look=lock(1.4, 0.7, 2))
    if bearded:
        cap(c, 20, 23, 8.8, 7.8, chin, 11.4, lambda x, y: y > 24.2 - np.abs(x - 20) * 0.36, rz=6.4, mid=2.3, look=rough(0.9, 1.4, 6))
        _sides(c, [(19.6, 24.0, 1.3), (16.6, 24.6, 1.5), (13.4, 26.4, 0.7)], chin, z=14.5, mid=2.9)
    return c


def _lantern(p, dy):
    """The lantern under the right hand, drawn by hand so that it stays crisp."""
    x0, y0 = 28 + D, 48 + D + dy
    gold, dark, light = P.GOLD[3], P.GOLD[1], P.GOLD[4]
    for (x, y, c) in ((3, -1, INK), (4, -1, INK), (5, -1, INK), (2, 0, INK), (6, 0, INK), (3, 0, dark), (4, 0, light), (5, 0, dark)):
        p.set(x0 + x, y0 + y, c)
    p.rect(x0, y0 + 1, 9, 10, INK)
    p.rect(x0 + 1, y0 + 1, 7, 2, gold)
    p.hline(x0 + 1, x0 + 7, y0 + 2, dark)
    p.hline(x0 + 2, x0 + 4, y0 + 1, light)
    p.rect(x0 + 1, y0 + 9, 7, 1, dark)
    p.hline(x0 + 1, x0 + 3, y0 + 9, gold)
    for y in range(y0 + 3, y0 + 9):
        for x in range(x0 + 1, x0 + 8):
            d = ((x - x0 - 4) / 3.2) ** 2 + ((y - y0 - 6.2) / 3.0) ** 2
            c = P.WHITE if d < 0.13 else GLOWING[4] if d < 0.42 else GLOWING[3] if d < 0.9 else GLOWING[2]
            p.set(x, y, c)
    p.vline(x0 + 1, y0 + 3, y0 + 8, dark)
    p.vline(x0 + 7, y0 + 3, y0 + 8, P.GOLD[0])


def _into(out, c, p, names, dy=0):
    """Hands every pixel to the layer of the ramp it was made of; what is no part at all is the line."""
    for y in range(H):
        for x in range(W):
            q = p.p[x, y]
            if not q[3] or not 0 <= y + dy < H:
                continue
            m = c.mat[y, x]
            name = names.get(id(c.ramps[m]), "body") if m >= 0 else "body"
            for k in out:
                out[k].p[x, y + dy] = (0, 0, 0, 0)
            out[name].p[x, y + dy] = q


def _face(out, dy, shut):
    skin = [(150, 104, 104, 255), (206, 170, 158, 255), (238, 224, 218, 255), (252, 250, 247, 255), (255, 254, 255, 255)]
    iris, brow = (255, 0, 254, 255), (0, 255, 1, 255)
    mark = Pix(40, 40)
    faces.features(mark, "neutral", skin, iris, brow)
    if shut:
        # the lids come down: skin where the eyes were, and one soft line at the bottom
        for y in range(17, 22):
            for x in list(range(12, 17)) + list(range(23, 28)):
                mark.p[x, y] = (0, 0, 0, 0)
        for (x, y) in ((12, 19), (13, 20), (14, 20), (15, 20), (16, 19)):
            for xx in (x, 39 - x):
                mark.p[xx, y] = mix(INK, skin[0], 0.2)
    for y in range(40):
        for x in range(40):
            q = mark.p[x, y]
            if not q[3]:
                continue
            at = (x + D, y + D + dy)
            if q == iris:
                out["eyes"].p[at] = P.WHITE
            elif q == mix(iris, INK, 0.25):
                out["eyes"].p[at] = (188, 184, 196, 255)
            elif q == brow:
                out["hair"].p[at] = (112, 100, 128, 255)
            elif q in skin[1:]:
                if out["skin"].p[at][3]:
                    out["skin"].p[at] = q
            else:
                out["body"].p[at] = q
    lips = Pix(40, 40)
    faces.mouth(lips, "neutral", faces.SKINS["tan"])
    for y in range(40):
        for x in range(40):
            if lips.p[x, y][3]:
                out["body"].p[x + D, y + D + dy] = (74, 34, 44, 255) if y < 27 else (140, 70, 74, 150)


def layers(pose):
    """One pose, cut into its layers."""
    greys = [faces._grey(i) for i in range(6)]
    locks, cloak, wrap, chin, legs, boots = greys
    skin = [(128, 80, 80, 255), (194, 152, 140, 255), (236, 220, 212, 255), (252, 248, 244, 255), (255, 255, 255, 255)]
    dy = 1 if pose == "1" else 0
    wave = {"v": (5.6, 32.6, 5.0, 25.6), "w": (5.0, 33.6, 2.6, 27.4)}.get(pose)
    out = {n: Pix(W, H) for n in LAYERS}
    names = {id(skin): "skin", id(locks): "hair", id(cloak): "cloak", id(legs): "legs", id(boots): "boots"}
    low = _lower(legs, boots)
    _into(out, low, low.done(line=0.5), names)
    c = _upper(cloak, skin, locks, wrap, chin, wave)
    _into(out, c, c.done(line=0.5), names, dy)
    bare = c.mat >= 0
    # the scarf and the beard lie over the finished figure, only where there is a figure to lie on
    for (ramp, name, kw) in ((wrap, "scarf", dict(scarf=True)), (chin, "beard", dict(bearded=True))):
        c = _upper(cloak, skin, locks, wrap, chin, wave, **kw)
        p = c.done(line=0.5)
        for y in range(H - dy):
            for x in range(W):
                m = c.mat[y, x]
                if m >= 0 and bare[y, x] and c.ramps[m] is ramp:
                    out[name].p[x, y + dy] = p.p[x, y]
    _face(out, dy, pose == "b")
    _lantern(out["body"], dy)
    for y in range(H):
        for x in range(W):
            if out["body"].p[x, y][3] == 255 and y > 40:
                # nothing shines through the lantern
                for k in LAYERS[:-1]:
                    out[k].p[x, y] = (0, 0, 0, 0)
    return out


def build(sprites):
    for pose in POSES:
        for name, p in layers(pose).items():
            sprites["hero.%s.doll%s" % (name, pose)] = trim(p.img, ANCHOR[0], ANCHOR[1])
