"""The bosses, sculpted. Every function takes a pose and returns (picture, anchor x, anchor y), anchored
where the boss touches the ground. Poses: 0 to 3 are one slow breath, "walk0" to "walk3" one stride for
those who walk, "wind" is the moment before a blow and "act" the blow itself.
"""
import math
import random

import numpy as np

from px import rgba, mix, hash2
import clay
from clay import joint, fur, rough, scales, plates, both, noise, hashes
import palette as P

INK = P.INK
W = P.WHITE


class Clay(clay.Clay):
    """Wings, tails and hammers go further than one thinks when the canvas is cut to size."""
    ROOM = 10


STRIDE = ("walk0", "walk1", "walk2", "walk3")


def ramp(*hexes):
    return [rgba(h) for h in hexes]


def breath(pose):
    """How far a breath has gone: 0, 1, 1 and back; 0 for anyone too busy to breathe."""
    return {0: 0.0, 1: 0.55, 2: 1.0, 3: 0.55}.get(pose, 0.0)


def step(pose, shift=0.0):
    """Where one foot is in the stride: (forward -1..1, lifted 0..1). Standing still gives (0, 0)."""
    if pose not in STRIDE:
        return 0.0, 0.0
    a = (STRIDE.index(pose) / 4.0 + shift) * 2 * math.pi
    return math.cos(a), max(0.0, math.sin(a))


# --- on four legs ---------------------------------------------------------------------------------

def beast(p, coat, pose, cx, ground, s=1.0, legs=20.0, slim=1.0, reach=0.0, crouch=0.0, look=None, hoof=None, swing=5.0,
          paws=True, long=1.0, back=0.0, rear=0.0, belly=1.0):
    """Body and legs of something on four feet, facing right. Returns where the neck and the tail begin."""
    b = breath(pose) * 0.6
    hipx, chx = cx - 13 * s * long, cx + 13 * s * long + reach
    top = ground - legs - 8 * s + crouch - b * 0.5
    bounce = 0.8 * s if pose in ("walk1", "walk3") else 0
    top -= bounce
    hy, cy = top + 1.5 * s + back + rear * 2 * s, top - rear * 11 * s
    chx -= rear * 4 * s
    far, near = -9, 7
    gait = (0.0, 0.5, 0.75, 0.25)        # near hind, far hind, near front, far front
    for i, (x0, side, shift) in enumerate(((hipx, near, gait[0]), (hipx + 2, far, gait[1]), (chx, near, gait[2]), (chx + 2, far, gait[3]))):
        fwd, up = step(pose, shift)
        hind = i < 2
        y0 = (hy if hind else cy) + 3 * s
        stretch = 0
        if pose == "act":
            stretch = (-8 if hind else 9) * s
        elif pose == "wind":
            stretch = (2 if hind else -2) * s
        fx = x0 + (1 if hind else 0) * s + fwd * swing * s + stretch + (2.5 if side == far else 0)
        fy = ground - 1.2 * s - up * 4.5 * s - (3 * s if pose == "act" and not hind else 0) - (1.5 if side == far else 0)
        if rear and not hind:
            fx, fy = x0 + (11 if side == near else 7) * s, cy + (15 if side == near else 9) * s
        mid = 2.9 if side == near else 1.9
        rr = slim * s
        if hind:
            hx, hh = fx - 3.4 * s, fy - (ground - y0) * 0.33
            kx, ky = joint(x0, y0, hx, hh, (hh - y0) * 0.62 + 1, (hh - y0) * 0.62 + 1, -1)
            p.limb([(x0, y0 - 1 * s, 5.8 * s), (kx, ky, 3.0 * rr)], coat, z=side - 1, mid=mid, look=look, part=100 + i)
            p.limb([(kx, ky, 2.7 * rr), (hx, hh, 1.7 * rr), (fx, fy, 1.4 * rr)], coat, z=side - 1.5, mid=mid, part=100 + i)
        else:
            wx, wy = fx - 0.4 * s, fy - (ground - y0) * 0.24
            kx, ky = joint(x0, y0, wx, wy, (wy - y0) * 0.54 + 0.6, (wy - y0) * 0.54 + 0.6, 1)
            p.limb([(x0, y0 - 1 * s, 4.6 * s), (kx, ky, 2.5 * rr)], coat, z=side - 1, mid=mid, look=look, part=100 + i)
            p.limb([(kx, ky, 2.2 * rr), (wx, wy, 1.6 * rr), (fx, fy, 1.4 * rr)], coat, z=side - 1.5, mid=mid, part=100 + i)
        if hoof is not None:
            p.limb([(fx + 0.2 * s, fy - 0.6 * s, 1.7 * rr), (fx + 1.3 * s, fy + 0.4 * s, 2.0 * rr)], hoof, z=side + 0.5, mid=mid, part=110 + i)
        elif paws:
            p.limb([(fx, fy, 1.8 * rr), (fx + 2.4 * s, fy + 0.4 * s, 1.7 * rr)], coat, z=side + 0.5, mid=mid + 0.5, part=110 + i)
    # the trunk lies between the far legs and the near ones
    p.limb([(hipx, hy, (7.4 + b * 0.3) * s), ((hipx + chx) / 2, (hy + cy) / 2 + 0.6 * s, (6.6 * belly + b * 0.6) * s), (chx, cy, (8.6 + b * 0.5) * s)], coat, look=look,
           part=120)
    return (chx, cy), (hipx - 5 * s, hy - 3 * s)


def spike(p, x, y, dx, dy, wide, ramp_, z=4.0, mid=3.4, part=None):
    n = math.hypot(dx, dy) or 1
    ox, oy = -dy / n * wide, dx / n * wide
    p.slab([(x - ox, y - oy), (x + ox, y + oy), (x + dx, y + dy)], ramp_, z=z, mid=mid, across=0.8, part=part)


def wolf_head(c, hx, hy, coat, jaw, back=0.0, seed=9, slim=1.0):
    """A wolf's head from the side: a broad skull with a brow, a ruff on the cheek, and a muzzle that gets narrow only at the end.
    jaw is how far it stands open, back how far the ears are laid down."""
    hair = fur(0.45, 0.7, seed)
    # the ruff, tufts that point back and down
    for k in range(5):
        a = 2.25 + k * 0.32
        x, y = hx - 1.6 + math.cos(a) * 4.4, hy + 1.8 + math.sin(a) * 4.0
        spike(c, x, y, math.cos(a) * 5.6 - 1.2, math.sin(a) * 4.8 + 1.0, 2.3, coat, z=6.5 + (k % 2) * 0.6, mid=2.9 - (k % 2) * 0.8)
    c.ball(hx, hy, 6.4, 5.5, coat, z=9, mid=3.0, look=hair, part=200)
    c.ball(hx - 1.4, hy + 2.6, 5.0, 4.0, coat, z=9.4, mid=2.9, look=hair, part=200)
    # the lower jaw first, it hangs behind the upper lip
    c.limb([(hx + 1.0, hy + 4.4, 2.5), (hx + 6.0, hy + 5.2 + jaw * 0.6, 1.9 * slim), (hx + 11.4, hy + 5.0 + jaw, 1.1)], coat, z=6.5, mid=2.0, part=202)
    c.limb([(hx + 2.4, hy + 0.9, 4.1), (hx + 8, hy + 2.2, 3.0 * slim), (hx + 13.0, hy + 3.0, 2.1 * slim)], coat, z=9.8, mid=3.2, part=201)
    # the bridge of the nose catches the light, the brow throws its shadow on the eye
    c.limb([(hx + 4.4, hy - 1.8, 1.0), (hx + 11.6, hy + 1.2, 0.8)], coat, z=14.2, mid=3.7, part=201)
    c.limb([(hx - 2.6, hy - 3.2, 1.6), (hx + 1.4, hy - 2.8, 1.7), (hx + 4.6, hy - 1.4, 1.0)], coat, z=13.4, mid=3.6, part=203)
    c.ball(hx + 14.4, hy + 1.9, 1.7, 1.4, NOSE, z=16, mid=2.4, shine=1.4)
    for (dx, z) in ((-4.8, 12.6), (-0.2, 7.5)):
        tip = (-3.0 - back * 3.4, -9.2 + back * 4.2)
        spike(c, hx + dx, hy - 3.0, tip[0], tip[1], 2.8, coat, z=z, mid=3.1 if z > 9 else 2.0)
        if z > 9:
            spike(c, hx + dx + 0.7, hy - 3.0, tip[0] * 0.8, tip[1] * 0.74, 1.4, coat, z=z + 0.6, mid=0.9)


NOSE = ramp("07060f", "17142a", "3a365c", "8f8ccc")


def wolf_face(p, hx, hy, jaw, gum, eye, glint):
    """Teeth and an eye, by hand."""
    if jaw > 1.6:
        for k in range(9):
            top, low = int(hy + 4.6 + k * 0.12), int(hy + 4.2 + jaw * (0.34 + k * 0.075))
            for yy in range(top, low):
                p.set(int(hx + 3 + k), yy, gum if yy > top else mix(gum, INK, 0.5))
        for k in (0, 2, 4, 6):
            p.set(int(hx + 5 + k), int(hy + 5.2), W)
            p.set(int(hx + 4 + k), int(hy + 3.4 + jaw * (0.42 + k * 0.075)), W)
        for q in (0, 1):
            p.set(int(hx + 12), int(hy + 5.4 + q), W)
            p.set(int(hx + 10), int(hy + 3.6 + jaw - q), W)
    else:
        for k in range(3, 13):
            p.set(int(hx + k), int(hy + 4.9 + (0.4 if k > 9 else 0)), mix(p.get(int(hx + k), int(hy + 4.9)), INK, 0.7))
        for (k, q) in ((5, 0), (8, 0), (11, 0), (11, 1)):
            p.set(int(hx + k), int(hy + 5.4 + q), W)
    ex, ey = int(hx + 2), int(hy - 0.6)
    for (dx, dy, col) in ((-1, 0, INK), (0, 0, eye), (1, 0, eye), (2, 0, glint), (3, 1, INK), (0, 1, mix(eye, INK, 0.45)), (1, 1, mix(eye, INK, 0.3)), (2, 1, INK), (-1, -1, INK), (0, -1, INK), (1, -1, INK), (2, -1, INK)):
        p.set(ex + dx, ey + dy, col)


ICE = ramp("2c4a70", "4a7199", "7ca3c4", "aacbe2", "d6eaf6", "ffffff")
FROST = ramp("5a90bc", "8cc0e0", "c4e6f6", "f0fbff", "ffffff")


def winterjaw(pose):
    """The wolf that ate a winter. It wears the bell of the village it came from."""
    c = Clay(92, 62)
    g = 57
    act, wind = pose == "act", pose == "wind"
    crouch = 5 if wind else 1 if act else 0
    (nx, ny), (tx, ty) = beast(c, ICE, pose, 38 - (2 if wind else 0), g, 1.0, legs=20, reach=3 if act else 0, crouch=crouch,
                               look=fur(0.3, 0.7, 4), slim=1.0)
    b = breath(pose)
    # a tail like a snowdrift
    wag = {0: 0, 1: 1, 2: 2, 3: 1}.get(pose, -3 if act else 3 if wind else step(pose)[0] * 1.5)
    c.limb([(tx + 2, ty + 2, 3), (tx - 6, ty - 2 - wag * 0.5, 4.6), (tx - 12, ty - 7 - wag, 3.6), (tx - 15, ty - 13 - wag, 1)], ICE, z=-3,
           mid=3.2, look=fur(0.9, 0.9, 6))
    # head low before the leap, thrown forward in it
    hx, hy = nx + (15 if act else 11 if wind else 12), ny - (3 if act else 2 if wind else 12) - b * 0.7
    if pose in STRIDE:
        hy += step(pose, 0.1)[0] * 0.8
    c.limb([(nx - 3, ny - 2, 9), (nx + 4, ny - 5, 8), (hx - 2, hy + 1, 6.4)], ICE, z=3, mid=3.1, look=fur(0.9, 1.1, 8))
    # a ruff of icicles along the back, longest between the shoulders
    for k in range(7):
        t = k / 6.0
        x = tx + 6 + (nx + 4 - tx - 6) * t
        y = ty + 1 + (ny - 9.5 - ty) * t * t
        ln = 7 + 5 * math.sin(t * math.pi * 0.85 + 0.35) + (k % 2) * 2 + (2 if wind else 0)
        spike(c, x, y + 2.5, -3.6 - (1.5 if act else 0), -ln, 2.7, FROST, z=8 + (k % 2) * 0.5, mid=3.3 - (k % 2) * 0.7)
    jaw = 6.0 if act else 2.2 if wind else 0.4 + b * 0.4
    wolf_head(c, hx, hy, ICE, jaw, 0.6 if act or wind else 0.0, 9)
    # frost on its chin
    for k in range(3):
        spike(c, hx + 5 + k * 2.2, hy + 6 + jaw * (0.4 + k * 0.2), -0.6, 3.4 + (k % 2) * 1.4, 1.0, FROST, z=12, mid=3.4)
    p = c.done(rgba("16233c"), ink=ICE[0])
    wolf_face(p, hx, hy, jaw, rgba("5c2348"), rgba("58d8ff"), W)
    # the collar and the bell it never got off
    bx, by = int(nx + 7), int(ny + 6 + (1 if pose in (1, 2) else 0))
    for k in range(9):
        p.set(int(nx + 1 + k), int(ny - 1 + k * 0.7), rgba("a32b3b"))
        p.set(int(nx + 1 + k), int(ny + k * 0.7), rgba("5c1830"))
    bell(p, bx + (2 if act else -1 if wind else 0), by, 4)
    if wind or act:
        for k in range(5):
            p.set(int(hx + 16 + k * 2), int(hy + 3 - k * (0.6 if act else 1.1)), rgba("d8f2ff", 200 - k * 30))
            p.set(int(hx + 16 + k * 2), int(hy + 4 + (k % 2)), rgba("ffffff", 150 - k * 25))
    return p, 40, g


def bell(p, x, y, half):
    """A small bronze bell hanging at (x, y)."""
    for yy in range(half * 2 + 1):
        w = 1 + int(half * min(1, 0.45 + yy * 0.12)) if yy < half * 2 - 1 else half + 1
        for xx in range(-w, w + 1):
            t = (xx + w) / (2.0 * w)
            p.set(x + xx, y + yy, P.GOLD[3] if t < 0.4 else P.GOLD[2] if t < 0.75 else P.GOLD[1])
    p.set(x - half // 2, y + 2, P.GOLD[4])
    p.set(x - half // 2, y + 3, P.GOLD[4])
    p.hline(x - half, x + half, y + half * 2, P.GOLD[1])
    p.rect(x, y + half * 2 + 1, 2, 2, INK)
    for (dx, dy) in ((-half - 1, half * 2 - 1), (half + 1, half * 2 - 1)):
        p.set(x + dx, y + dy, P.GOLD[0])


INKY = ramp("07060f", "141128", "242048", "3a3670", "5c589e", "8f8ccc")
HOOD = ramp("5c1022", "96202e", "c4303a", "e8606a")


def ink_wolf(pose):
    """Every wolf in every story, still wet. It got away with a scrap of the red hood."""
    c = Clay(98, 60)
    g = 55
    act, wind = pose == "act", pose == "wind"
    (nx, ny), (tx, ty) = beast(c, INKY, pose, 42 - (2 if wind else 0), g, 0.98, legs=21, reach=4 if act else 0, crouch=6 if wind else 0,
                               look=fur(0.15, 0.6, 14, long=9), slim=0.86, belly=0.8)
    b = breath(pose)
    # the tail is one stroke of a wide brush
    wag = {0: 0, 1: 1, 2: 2, 3: 1}.get(pose, -4 if act else 2 if wind else step(pose)[0] * 2)
    c.limb([(tx + 2, ty + 2, 2.4), (tx - 7, ty + 1 - wag * 0.4, 3.4), (tx - 15, ty - 5 - wag, 4.0), (tx - 19, ty - 14 - wag, 0.7)], INKY, z=-3, mid=2.6,
           look=fur(0.9, 1.2, 15, long=10))
    hx, hy = nx + (17 if act else 13 if wind else 13), ny - (2 if act else -1 if wind else 9) - b * 0.6
    if pose in STRIDE:
        hy += step(pose, 0.1)[0]
    c.limb([(nx - 2, ny - 2, 7.6), (nx + 5, ny - 4, 6.4), (hx - 2, hy + 1, 5)], INKY, z=3, look=fur(0.8, 0.9, 16))
    # hackles
    for k in range(6):
        t = k / 5.0
        spike(c, nx - 9 + 14 * t, ny - 7 - 3 * t + (hy - ny + 6) * t * 0.4, -4, -5 - (k % 2) * 2 - (2 if wind else 0), 2.2, INKY, z=7, mid=3.4 - (k % 2) * 0.7)
    jaw = 6.5 if act else 2.5 if wind else 0.4
    wolf_head(c, hx, hy, INKY, jaw, 0.7 if act or wind else 0.0, 17, 0.9)
    # the hood, knotted under the jaw
    weave = lambda x, y: np.where(np.floor(x + y) % 4 == 0, -0.5, 0.15)
    c.limb([(nx - 1, ny - 9, 1.8), (nx + 5, ny - 4, 2.6), (nx + 8, ny + 2, 2.2)], HOOD, z=12, mid=1.7, look=weave, part=210)
    flap = {0: 0, 1: 1, 2: 2, 3: 1}.get(pose, 0)
    c.ball(nx + 6.4, ny + 0.6, 2.4, 2.2, HOOD, z=15, mid=1.9, part=212)
    c.limb([(nx + 5, ny + 2, 1.8), (nx + (0 if not act else -5), ny + 8 - (5 if act else 0), 2.4), (nx - 4 - (6 if act else flap), ny + 12 - (10 if act else 0), 1.0)],
           HOOD, z=12.5, mid=1.6, look=weave, part=211)
    c.limb([(nx + 7, ny + 2, 1.5), (nx + (6 if not act else 1), ny + 8 - (5 if act else 0), 1.8), (nx + (4 - flap * 0.6 if not act else -4), ny + 11 - (8 if act else 0), 0.7)],
           HOOD, z=11.5, mid=1.2, look=weave, part=213)
    p = c.done(rgba("7672b4"))
    wolf_face(p, hx, hy, jaw, rgba("4a163e"), rgba("f8dc8c"), rgba("fffbe8"))
    # words that still show on its flank
    for row in range(3):
        for k in range(3 + row % 2):
            x0 = int(tx + 11 + k * 5 + row * 2)
            for q in range(3):
                if p.get(x0 + q, int(ty + 3 + row * 3))[3] == 255:
                    p.set(x0 + q, int(ty + 3 + row * 3), INKY[4])
    # and it drips
    fall = {0: 0, 1: 1, 2: 2, 3: 3}.get(pose, 2)
    for k, (x, y) in enumerate(((tx + 12, ny + 9), (nx - 8, ny + 10), (hx + 7, hy + 7 + jaw))):
        if p.get(int(x), int(y) - 2)[3] or k == 2:
            p.vline(int(x), int(y), int(y) + 1 + (fall + k) % 3, INKY[3])
            p.set(int(x), int(y) + 3 + (fall + k) % 4, INKY[4])
    return p, 44, g


DREAM = ramp("06050e", "0d0b1a", "17142c", "242044", "3a3468", "5e5896")
SILVER = ramp("4a4e70", "7a80a4", "a8b0d0", "d6dcf0", "ffffff")
SKY = ramp("05040e", "0e0b22", "1b173c", "302a60", "544c92")


def starry(p, x0, y0, x1, y1, n, seed, colour, only):
    """Little stars, but only on pixels of the given colours."""
    dice = random.Random(seed)
    for _ in range(n):
        x, y = int(dice.uniform(x0, x1)), int(dice.uniform(y0, y1))
        if p.get(x, y) in only:
            p.set(x, y, colour)


def night_mare(pose):
    """A tall black horse with no face at all, only a mane of moving shadow. Where it treads there is a hole in the light."""
    c = Clay(104, 90)
    g = 85
    act, wind = pose == "act", pose == "wind"
    s = 1.1
    (nx, ny), (tx, ty) = beast(c, DREAM, pose, 42 - (3 if wind else 0), g, s, legs=27, reach=3 if act else 0, crouch=1 if act else 0,
                               slim=0.86, hoof=SILVER, swing=6.5, rear=1.0 if wind else 0.0, back=-1.0, belly=0.95)
    b = breath(pose)
    hx, hy = nx + (19 if act else 12 if wind else 14), ny - (11 if act else 19 if wind else 21) - b
    if pose in STRIDE:
        hy += step(pose, 0.1)[0] * 1.6
        hx += step(pose, 0.1)[0]
    # an arched neck, then the long head
    c.limb([(nx - 1, ny - 2, 8.6), (nx + 7, ny - 9 + (3 if act else 0), 6.6), (hx - 3, hy + 2, 4.6)], DREAM, z=3, mid=2.9)
    c.limb([(hx - 2, hy + 1, 5.0), (hx + 4, hy + 4, 3.8), (hx + 10, hy + 9 - (3 if act else 0), 2.9)], DREAM, z=9, mid=3.1, part=200)
    for (dx, z) in ((-3, 12), (0.5, 8)):
        spike(c, hx + dx, hy - 2.5, 0.4 - (3 if act else 0), -6.5, 1.7, DREAM, z=z, mid=3.2 if z > 9 else 2.0)
    # the mane streams back; every lock is a tongue of night
    blow = {0: 0, 1: 1, 2: 2, 3: 1}.get(pose, 5 if act else -1 if wind else 2 + step(pose)[0])
    for k in range(8):
        t = k / 7.0
        x = hx - 3 + (nx - 3 - hx + 3) * t
        y = hy - 3 + (ny - 8 - hy + 3) * t + (3 if act else 0) * math.sin(t * math.pi)
        ln = 10 + 4 * math.sin(t * math.pi) + (k % 2) * 2
        c.limb([(x + 1, y + 1, 2.7), (x - ln * 0.5, y + 1 + (k % 3) - blow * 0.4, 2.7), (x - ln, y + 6 - blow + (k % 2) * 2, 0.6)], SKY, z=10 - k * 0.3 + (k % 2),
               mid=2.5 + (k % 2) * 0.6, part=220 + k)
    for k in range(5):
        c.limb([(tx + 3, ty, 2.6), (tx - 5, ty - 2 + k * 2 - blow, 3.0), (tx - 12, ty + 5 + k * 3 - blow * 1.6, 2.6), (tx - 17 - k % 2 * 3, ty + 13 + k * 3 - blow * 2.4, 0.6)],
               SKY, z=-6 + k * 0.6, mid=2.3 + (k % 2) * 0.6, part=230 + k)
    p = c.done(rgba("7a6cc4"))
    # where a face would be there is only a sheen, like on wet slate
    for k in range(4):
        q = p.get(int(hx + 1 + k * 2), int(hy + k))
        if q[3]:
            p.set(int(hx + 1 + k * 2), int(hy + k), mix(q, rgba("8a84c0"), 0.4))
    if act or wind:
        for k in range(6):
            p.set(int(hx + 13 + k * 2), int(hy + 9 - (3 if act else 0) - k % 2), rgba("1a1636", 230 - k * 34))
    sky = set()
    for r in (SKY,):
        for i in range(len(r) - 1):
            for q in range(3):
                sky.add(mix(r[i], r[i + 1], q / 2.0))
    starry(p, 0, 0, *c.inner, 60, 11, rgba("8c86d0"), sky)
    starry(p, 0, 0, *c.inner, 40, 31, rgba("c8c4f0"), sky)
    # dreams that come loose and drift off
    up = {0: 0, 1: 1, 2: 2, 3: 3}.get(pose, 2)
    for (bx, by, r) in ((nx - 20, ny - 21 - up, 3.0), (nx - 32, ny - 27 - up * 0.6, 2.2), (nx - 11, ny - 31 - up * 0.8, 1.7)):
        for a in range(16):
            ang = a * math.pi / 8
            p.set(int(round(bx + math.cos(ang) * r)), int(round(by + math.sin(ang) * r)), rgba("f8b8e8", 190))
        p.set(int(round(bx - r * 0.4)), int(round(by - r * 0.4)), W)
    return p, 44, g


MOON = ramp("5c6c94", "8c9cc4", "b8c8e4", "dce8f6", "f4faff", "ffffff")
HORN = ramp("5a86c0", "8cc0ec", "c4e8ff", "ffffff")


def moonhart(pose):
    """A white stag with a coat that keeps the moonlight, and two new moons for antlers."""
    c = Clay(92, 102)
    g = 97
    act, wind = pose == "act", pose == "wind"
    (nx, ny), (tx, ty) = beast(c, MOON, pose, 36 - (2 if wind else 0), g, 1.02, legs=29, reach=3 if act else 0, crouch=3 if wind else 0,
                               slim=0.72, hoof=ramp("3c4668", "5c6a92", "8494bc"), swing=6.0, back=-0.5, belly=0.85, look=rough(0.35, 5, 23))
    b = breath(pose)
    hx, hy = nx + (18 if act else 16 if wind else 11), ny - (6 if act else 3 if wind else 21) - b
    if pose in STRIDE:
        hy += step(pose, 0.1)[0] * 1.2
    c.limb([(nx - 1, ny - 2, 7.6), (nx + 5, ny - 9 + (4 if act or wind else 0), 5.4), (hx - 2, hy + 1, 3.9)], MOON, z=3, mid=3.1)
    # a beard of mist down the throat and a short tail
    for k in range(5):
        t = k / 4.0
        x, y = hx - 1 + (nx + 6 - hx) * t, hy + 5 + (ny + 3 - hy - 5) * t
        c.limb([(x, y, 2.4), (x + 1.5 - (4 if act else 0), y + 5 + (k % 2) * 2, 0.6)], MOON, z=7 - k * 0.2, mid=3.8 - (k % 2) * 0.5, part=220 + k)
    c.limb([(tx + 3, ty, 2.4), (tx - 3, ty - 3 - (3 if act else 0), 2.0), (tx - 5, ty + 2 - (6 if act else 0), 0.7)], MOON, z=5, mid=3.6)
    c.ball(hx, hy, 4.8, 4.2, MOON, z=9, mid=3.3, part=200)
    c.limb([(hx + 2, hy + 0.8, 3.2), (hx + 9.5, hy + 3.6 + (1 if wind else 0), 1.9)], MOON, z=9.2, mid=3.5, part=200)
    spike(c, hx - 3, hy - 1, -6.5, -2.5 if not (act or wind) else -4.5, 1.6, MOON, z=12, mid=3.0)
    # antlers: each a crescent with the horns turned in, and light along the inner edge
    tilt = 0.75 if act else 0.6 if wind else 0.0
    for side in (-1, 1):
        bx, by = hx - 0.5 + side * 1.4, hy - 3.4
        near = side < 0
        pts, tines = [], []
        for k in range(12):
            t = k / 11.0
            a = -1.15 + t * 2.15
            ox = side * (4 + 11 * math.cos(a) * 1.05) - side * 6
            oy = -(6.5 + 11 * math.sin(a)) - 5.0
            ox, oy = ox * 0.95 * math.cos(tilt) - oy * math.sin(tilt), ox * math.sin(tilt) + oy * math.cos(tilt)
            pts.append((bx + ox, by + oy, 1.5 - t * 0.85))
            if k in (4, 7, 9):
                tines.append((bx + ox, by + oy, t))
        c.limb([(bx, by + 1, 1.4), pts[0]], HORN, z=13 if near else 7, mid=2.0, part=240 + side)
        c.limb(pts, HORN, z=13 if near else 7, mid=2.2 if near else 1.4, part=240 + side)
        for (x, y, t) in tines:
            dx, dy = -side * 5 * math.cos(tilt) + 3.4 * math.sin(tilt), -3.6 * math.cos(tilt) - side * 4 * math.sin(tilt)
            c.limb([(x, y, 1.0), (x + dx, y + dy, 0.55)], HORN, z=13 if near else 7, mid=2.6 if near else 1.7, part=240 + side)
    p = c.done(rgba("3a4870"), line=0.62, gap=1.5, ink=rgba("7486b4"))
    # a dark, wet eye with the moon in it, and a nostril
    ex, ey = int(hx + 1), int(hy - 1)
    for (dx, dy, col) in ((0, 0, "1c2c5c"), (1, 0, "1c2c5c"), (2, 0, "3a78d8"), (0, 1, "1c2c5c"), (1, 1, "3a78d8"), (2, 1, "8cd0ff"), (-1, -1, "8c9cc4"), (0, -1, "5c6c94"), (1, -1, "5c6c94"), (2, -1, "5c6c94"),
                          (3, 0, "8c9cc4"), (-1, 0, "5c6c94")):
        p.set(ex + dx, ey + dy, rgba(col))
    p.set(ex, ey, W)
    p.rect(int(hx + 10), int(hy + 3 + (1 if wind else 0)), 2, 2, rgba("3a4870"))
    p.set(int(hx + 8), int(hy + 4 + (1 if wind else 0)), MOON[0])
    p.set(int(hx + 7), int(hy + 5 + (1 if wind else 0)), MOON[1])
    # the star on its brow
    sx, sy = int(hx), int(hy - 3)
    p.set(sx, sy, rgba("ffe07a"))
    p.set(sx - 1, sy, rgba("fff6d2"))
    if pose in (2, "wind", "act"):
        for (dx, dy) in ((0, -1), (0, 1), (1, 0), (-2, 0)):
            p.set(sx + dx, sy + dy, rgba("ffe07a"))
    # moon dust rising off its back
    lift = {0: 0, 1: 1, 2: 2, 3: 3}.get(pose, 1)
    for k in range(6):
        x, y = tx + 6 + k * 5, ty - 5 - (k * 7 + lift * 2) % 9
        p.set(int(x), int(y), rgba("e8f6ff", 210))
    return p, 38, g


# --- on two feet, or none ----------------------------------------------------------------------------

def ragged(seed, much=3.0, wide=3.0):
    """A torn hem."""
    return lambda x: -much * hashes(x / wide, 0 * x, seed) - 0.6 * np.sin(x * 1.7)


def turned(pts, cx, cy, a):
    ca, sa = math.cos(a), math.sin(a)
    return [(cx + x * ca - y * sa, cy + x * sa + y * ca) for (x, y) in pts]


def big_bell(c, x, y, size, a=0.0, z=20.0, metal=P.GOLD, part=None):
    """A bell hanging from (x, y), swung by the angle a."""
    n = size
    prof = [(0.16, 0.0), (0.34, 0.06), (0.46, 0.22), (0.52, 0.5), (0.62, 0.76), (0.86, 0.95), (0.86, 1.06)]
    pts = [(-px * n, py * n) for (px, py) in prof] + [(px * n, py * n) for (px, py) in reversed(prof)]
    ca, sa = math.cos(a), math.sin(a)

    def look(xx, yy):
        u = ((xx - x) * ca + (yy - y) * sa) / (0.8 * n)
        v = (-(xx - x) * sa + (yy - y) * ca) / n
        band = np.where((v > 0.62) & (v < 0.70) | (v > 0.94), -0.9, 0.0) + np.where((v > 0.70) & (v < 0.78), 0.5, 0.0)
        return -u * 1.9 - 0.9 * u * u + 0.6 * np.exp(-((u + 0.38) / 0.16) ** 2) + band
    c.limb([turned([(0, 1.06 * n)], x, y, a)[0] + (0.13 * n,), turned([(0, 1.2 * n)], x, y, a)[0] + (0.15 * n,)], metal, z=z - 1, mid=1.2)
    return c.slab(turned(pts, x, y, a), metal, z=z, mid=2.6, look=look, part=part)


COWL = ramp("16131f", "272235", "3b3450", "544b6e", "72678f", "978db4")
CORD = ramp("5e4630", "96784c", "cbad78")
PALE = rgba("b6ffd0")


HOLY = ramp("3a2c22", "6a4e2e", "9c7840", "c8a45c", "e8d090")
PATCH = ramp("1e2a30", "304650", "4c6a70", "72949a")


def sexton(pose):
    """Keeper of the Hush: a hood, a rope and the parish bell. Nobody has seen what is inside the hood."""
    c = Clay(84, 84)
    cx, g = 36, 78
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    lean = 4 if act else -3 if wind else 0
    hy = 25 - b + (2 if act else 0)
    c.cloth([(hy + 9, cx - 9 + lean * 0.7, cx + 9 + lean * 0.7), (hy + 24, cx - 9 + lean * 0.3, cx + 9 + lean * 0.3), (62, cx - 14 - b * 0.5, cx + 13 + b * 0.5),
             (g + 1, cx - 20 - b, cx + 18 + b)], COWL, folds=6, deep=1.0, phase=0.6, sway=0.5 + b * 0.3, hem=ragged(3, 4))
    # a woven border a hand above the hem, and what somebody has mended with whatever there was
    c.cloth([(g - 7, cx - 17.8 - b, cx + 16.4 + b), (g - 4, cx - 18.9 - b, cx + 17.2 + b)], HOLY, z=1.2, mid=2.2, folds=6, deep=1.0, phase=1.8, sway=0.5 + b * 0.3,
            look=lambda x, y: np.where((np.floor(x) + np.floor(y)) % 4 == 0, 1.2, np.where((np.floor(x) - np.floor(y)) % 4 == 0, -0.9, 0)))
    c.slab([(cx + 5, g - 21), (cx + 11, g - 22), (cx + 12, g - 14), (cx + 6, g - 13)], PATCH, z=9, mid=2.6, across=0.8, down=0.6)
    c.slab([(cx - 13, g - 16), (cx - 8.6, g - 16.6), (cx - 8, g - 10), (cx - 12.8, g - 9.6)], COWL, z=9, mid=4.0, across=0.8, down=0.6)
    c.cloth([(hy + 23, cx - 9.6 + lean * 0.3, cx + 9.6 + lean * 0.3), (hy + 26, cx - 9.8 + lean * 0.3, cx + 9.8 + lean * 0.3)], CORD, z=2, mid=1.4)
    c.limb([(cx - 4, hy + 26, 1.3), (cx - 5 - b, hy + 35, 1.1), (cx - 4 - b, hy + 41, 1.7)], CORD, z=9, mid=1.6)
    c.cloth([(hy + 4, cx - 7 + lean, cx + 7 + lean), (hy + 10, cx - 14 + lean, cx + 14 + lean), (hy + 20 + b * 0.5, cx - 17 + lean * 0.7, cx + 17 + lean * 0.7)], COWL, z=7,
            mid=3.2, folds=5, deep=0.7, hem=ragged(8, 3.5))
    hood = c.ball(cx + lean, hy, 10.5, 11, COWL, z=12, mid=3.2)
    c.limb([(cx + lean + 1, hy - 8, 5), (cx + lean + 6, hy - 12.5, 1.4)], COWL, z=12, mid=3.0, part=hood)
    c.ball(cx + lean - 0.8, hy + 2, 6.8, 7.4, [INK], z=18)
    # sleeves: one hand on the rope of the bell, the other tolling the time
    if wind:
        hand, ang = (cx + 15, hy - 13), 0.35
    elif act:
        hand, ang = (cx + 20, hy + 12), -0.75
    else:
        hand, ang = (cx + 15, hy + 12 + b), 0.10 * (b - 0.5)
    c.limb([(cx - 11 + lean, hy + 14, 4.6), (cx - 14 + lean * 0.5, hy + 25, 5.4), (cx - 7, hy + 31, 4.2)], COWL, z=12, mid=2.9)
    c.ball(cx - 4.5, hy + 31.5, 2.2, 2.0, P.BONE, z=18, mid=3.0)
    c.limb([(cx + 11 + lean, hy + 13, 4.6), ((cx + 11 + lean + hand[0]) / 2 + 3, (hy + 13 + hand[1]) / 2 + 2, 5.2), (hand[0], hand[1], 4.4)], COWL, z=12, mid=2.7)
    big_bell(c, hand[0] + 0.5, hand[1] + 1, 17, ang, z=22)
    c.ball(hand[0], hand[1], 2.6, 2.2, P.BONE, z=26, mid=3.2)
    p = c.done()
    # stitches round the patches
    for (x0, y0, x1, y1) in ((4, -22, 12, -13), (-14, -17, -8, -9)):
        for (x, y) in ((x0, y0 + 2), (x0, y0 + 5), (x1, y0 + 2), (x1, y0 + 5), (x0 + 2, y0), (x0 + 5, y0), (x0 + 2, y1), (x0 + 5, y1)):
            xx, yy = int(cx + x), int(g + y)
            if p.get(xx, yy)[3]:
                p.set(xx, yy, CORD[-1])
    # what looks out of the hood throws a little light on the edge of it
    forge_light(p, cx + lean - 0.8, hy + 2, 11.5, PALE, 0.2 if not act else 0.32, 7.0)
    for (dx, wide) in ((-3.5, 2), (1.5, 2)):
        ex, ey = int(cx + lean + dx - 0.5), int(hy + 1.5)
        p.rect(ex, ey, wide, 1 if pose != "act" else 2, PALE)
        p.set(ex, ey, W)
    for i in range(5):
        a = i * 2 * math.pi / 5 + (pose if isinstance(pose, int) else 1.5) * 0.31
        x, y = cx + math.cos(a) * 27, hy + 20 + math.sin(a) * 22
        p.set(int(x), int(y), PALE)
        p.set(int(x), int(y) - 1, rgba("b6ffd0", 130))
        p.set(int(x) + 1, int(y), rgba("5ac08a", 150))
    if act:
        bx, by = hand[0] + 12, hand[1] + 12
        for r in (11, 15):
            for k in range(-4, 5):
                a = 0.55 + k * 0.13
                p.set(int(bx + math.cos(a) * r), int(by + math.sin(a) * r), rgba("ffe9a0", 230 if r == 11 else 140))
    return p, cx, g


BARN = ramp("33191a", "552725", "7c3a2f", "a3533c", "c4764f", "e0a070")
IRONS = ramp("191824", "2b2a3c", "43425a", "62627c", "8b8ca6", "c0c3d6")
STRAW = ramp("7a5a26", "a87f34", "d2aa50", "eccd7c", "fbecb4")


def straw(p, spots, seed, up=-1):
    """Stalks sticking out of the gaps."""
    for i, (x, y) in enumerate(spots):
        n = 3 + int(hash2(i, seed, 1) * 4)
        lean = (hash2(i, seed, 2) - 0.5) * 1.6
        for k in range(n):
            p.set(int(round(x + lean * k)), int(round(y + up * k)), STRAW[3 if k < n - 1 else 4] if i % 2 else STRAW[2 if k < n - 1 else 3])


def scythe(c, x, y, a, side, z, length=25):
    """A pole with a long curved blade, turned by the angle a."""
    end = (x + math.cos(a) * length * side, y + math.sin(a) * length)
    c.limb([(x, y, 1.5), end + (1.2,)], P.WOOD, z=z, mid=2.6)
    pts = []
    for k in range(9):
        t = k / 8.0
        aa = a + 1.35 + t * 1.25
        pts.append((end[0] + side * (math.cos(aa) * 15 * t), end[1] + math.sin(aa) * 15 * t, 2.3 * (1 - t) + 0.55))
    c.limb(pts, IRONS, z=z + 2, mid=3.9, shine=1.0)


def thresher(pose):
    """The harvest engine of Haybarrow. Nobody built the teeth."""
    c = Clay(104, 84)
    cx, g = 52, 78
    act, wind = pose == "act", pose == "wind"
    turn = STRIDE.index(pose) * 0.42 if pose in STRIDE else 0.0
    b = breath(pose)
    shake = (0, 1, 0, 1)[STRIDE.index(pose)] if pose in STRIDE else 0
    up = b * 0.8 + shake + (1.5 if wind else 0)
    # wheels with iron tyres
    for side in (-1, 1):
        wx, wy = cx + side * 21, g - 10
        c.ball(wx, wy, 9.6, 10, IRONS, z=-2, rz=3, mid=2.2)
        c.ball(wx, wy, 7.6, 8, BARN, z=-1, rz=3, mid=2.4)
        for k in range(4):
            a = turn + k * math.pi / 4
            c.limb([(wx - math.cos(a) * 7, wy - math.sin(a) * 7.4, 0.8), (wx + math.cos(a) * 7, wy + math.sin(a) * 7.4, 0.8)], P.WOOD, z=2.4, mid=3.2, part=300 + side)
        c.ball(wx, wy, 2.2, 2.2, IRONS, z=4, mid=3.4)
    top = g - 47 - up
    # the scythes: folded, flung wide, crossed in front
    a = {True: -1.15}.get(wind, 0.75 if act else -0.35 + b * 0.08 + math.sin(turn * 3.7) * 0.05)
    for side in (-1, 1):
        scythe(c, cx + side * 17, top + 18, a, side, -4 if not act else 16)
        c.ball(cx + side * 18, top + 18, 4.4, 4.4, IRONS, z=6 if not act else 18, mid=3.0)
    # a wooden body between iron bands, narrower at the foot
    def boards(x, y):
        d = np.floor(x - cx + 100) % 6
        return np.where(d == 0, -1.3, np.where(d == 1, 0.35, 0)) + (noise(x * 1.8, y * 0.35, 2.4, 5) - 0.5) * 0.8
    c.slab([(cx - 19, top + 6), (cx + 19, top + 6), (cx + 15, g - 9), (cx - 15, g - 9)], BARN, z=4, mid=2.9, across=1.5, down=0.9, look=boards)
    for y in (top + 8, top + 30):
        half = 19.6 - (y - top - 6) / 33.0 * 4
        c.slab([(cx - half, y), (cx + half, y), (cx + half, y + 3), (cx - half, y + 3)], IRONS, z=7, mid=3.0, across=1.4, bevel=0.6)
    # the hopper on top, full to the brim, and a chimney
    c.limb([(cx + 11, top - 9, 2.6), (cx + 11, top + 6, 2.8)], IRONS, z=1, mid=2.8)
    c.limb([(cx + 8.6, top - 10, 1.1), (cx + 13.4, top - 10, 1.1)], IRONS, z=4, mid=3.4)
    c.ball(cx - 4, top - 1, 12, 5, STRAW, z=2, mid=2.6, look=fur(1.2, 1.1, 21, long=4))
    c.slab([(cx - 22, top), (cx + 22, top), (cx + 18, top + 8), (cx - 18, top + 8)], BARN, z=6, mid=3.1, across=1.4, bevel=0.6)
    # the drum: a mouth full of iron teeth that never stops turning
    gape = 9.5 if act else 5.5 if wind else 7 + b * 0.5
    my = top + 24
    c.ball(cx, my, 13.6, gape + 2, IRONS, z=10, rz=3, mid=3.0)
    c.ball(cx, my, 11.8, gape, [INK, rgba("2a1020"), rgba("521a24")], z=12.5, rz=2, mid=0.6)
    p = c.done()
    spin = {0: 0, 1: 1, 2: 2, 3: 3}.get(pose, STRIDE.index(pose) if pose in STRIDE else 2)
    for k in range(9):
        x = cx - 10 + k * 2.5
        h = gape * math.sqrt(max(0, 1 - ((x - cx) / 11.8) ** 2))
        n = 3 if (k + spin) % 2 else 2
        for q in range(n):
            for (yy, s) in ((my - h + q, 1), (my + h - q - 1, -1)):
                p.set(int(x), int(yy), IRONS[5] if q < n - 1 else IRONS[4])
                if q == 0:
                    p.set(int(x) + 1, int(yy), IRONS[4])
    if gape > 6:
        for k in range(4):
            x = cx - 6 + ((k * 4 + spin * 2) % 13)
            p.line(x, int(my - 1 + k % 3), x + 2, int(my - 2 + k % 3), STRAW[3])
    # two lamps for eyes, and what sticks out of the seams
    for side in (-1, 1):
        x, y = int(cx + side * 10 - 1), int(top + 13)
        p.rect(x - 1, y - 1, 5, 4, INK)
        hot = act or wind
        p.rect(x, y, 3, 2, P.RED[4] if hot else P.LANTERN[4])
        p.set(x, y, P.LANTERN[5])
    straw(p, [(cx - 14 + k * 2.4, top - 2 - (k % 3)) for k in range(8)], 5)
    straw(p, [(cx - 17, g - 14), (cx - 12, g - 11), (cx + 13, g - 13), (cx + 9, g - 10)], 9, up=1)
    for k in range(3):
        y = int(top - 14 - k * 4 - b * 2)
        for (dx, dy) in ((0, 0), (1, 0), (0, 1), (1, 1), (2, 1), (-1, 1)):
            p.set(int(cx + 10 + k * 2 + dx), y + dy, rgba("8a869c", 170 - k * 45))
    return p, cx, g


SILKY = ramp("6a6680", "9a96b2", "cac6dc", "eceaf6", "ffffff")
CHITIN = ramp("170f28", "2b1a4a", "452a74", "6a44a4", "9468cc", "c8a4ee")


def vey(pose):
    """Weaver of the Hollow: eight legs, eight eyes, and a shawl she made herself."""
    c = Clay(120, 80)
    cx, g = 60, 75
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    rise = 5 if wind else -3 if act else b * 0.8
    ty = g - 25 - rise
    # the abdomen behind her, painted like a mourning brooch
    def brooch(x, y):
        u, v = (x - cx) / 6.0, (y - (ty - 14)) / 6.5
        d = np.abs(u) + np.abs(v)
        return np.where((d > 0.75) & (d < 1.05), 1.5, 0) + np.where(np.abs(np.abs(x - cx) - 11 - (y - ty + 14) * 0.2) < 0.8, 0.8, 0)
    c.ball(cx, ty - 13, 20, 16.5, CHITIN, z=-12, mid=2.5, look=brooch, shine=1.0)
    # legs: high knees, feet planted wide; the front pair holds her needles
    for side in (-1, 1):
        for k in range(4):
            fwd, up = step(pose, k * 0.25 + (0.5 if side > 0 else 0))
            root = (cx + side * (7 - k * 0.8), ty + 1 - k * 1.6)
            if k == 0:
                if wind:
                    knee, foot = (cx + side * 22, ty - 18), (cx + side * 15, ty - 34)
                elif act:
                    knee, foot = (cx + side * 21, ty - 5), (cx + side * 9, ty + 21)
                else:
                    knee, foot = (cx + side * 19, ty - 5 - b), (cx + side * 10, ty + 15 + b)
            else:
                spread = 21 + k * 8 + fwd * 3
                foot = (cx + side * spread, g - 1.5 - up * 5 - k * 2.6)
                knee = (cx + side * (spread * 0.72 + 2), ty - 9 - k * 4.5 - up * 2 - (3 if wind else 0) + (4 if act else 0))
            z = 6 - k * 5 if k else 14
            mid = 3.2 - k * 0.35
            c.limb([root + (2.5,), knee + (2.0,)], CHITIN, z=z, mid=mid, part=400 + k * 2 + (side > 0))
            c.limb([knee + (1.9,), foot + (0.8,)], CHITIN, z=z + 0.5, mid=mid - 0.4, part=400 + k * 2 + (side > 0))
            c.ball(knee[0], knee[1], 2.3, 2.1, CHITIN, z=z + 1, mid=mid + 0.8, part=400 + k * 2 + (side > 0))
            if k == 0:
                n = (foot[0] - side * (3 if not wind else -4), foot[1] + (11 if not wind else -12))
                c.limb([(foot[0] + side * 1.5, foot[1] - (3 if not wind else -3), 0.7), n + (0.55,)], IRONS, z=z + 3, mid=4.4)
    # head and chest in one, wrapped in lace
    c.ball(cx, ty, 11, 9.5, CHITIN, z=4, mid=2.8, look=rough(0.4, 3, 31))
    def lace(x, y):
        return np.where((np.floor(x) + np.floor(y)) % 3 == 0, -1.2, 0) + np.where((y - ty) % 5 < 1, -0.6, 0)
    c.cloth([(ty + 1, cx - 9, cx + 9), (ty + 6, cx - 12.5, cx + 12.5), (ty + 11 + b * 0.5, cx - 11, cx + 11)], SILKY, z=9, mid=2.7, look=lace, hem=lambda x: 1.5 * np.abs(np.sin(x * 0.9)))
    c.ball(cx, ty - 5, 8.6, 7.6, CHITIN, z=12, mid=3.1, shine=0.8)
    for side in (-1, 1):
        # fangs folded under, or out
        n = 4 if act else 1.5 if wind else 0
        c.limb([(cx + side * 3.4, ty + 0.5, 2.4), (cx + side * (4 + n * 0.5), ty + 4.5 + n, 1.7)], CHITIN, z=17, mid=3.6)
        c.limb([(cx + side * (4 + n * 0.4), ty + 5 + n, 1.2), (cx + side * 2.2, ty + 9.5 + n, 0.55)], P.BONE, z=17, mid=3.8)
    p = c.done(rgba("0e0a18"))
    glow = P.RED[4] if not act else rgba("ffb89a")
    for (dx, dy, big) in ((-4, -5, 1), (2, -5, 1), (-6, -8, 0), (6, -8, 0), (-2, -9, 0), (2, -9, 0), (-7, -4, 0), (7, -4, 0)):
        x, y = int(cx + dx), int(ty + dy)
        if big:
            p.rect(x, y, 3, 3, P.RED[2])
            p.rect(x, y, 2, 2, glow)
            p.set(x, y, W)
        else:
            p.set(x, y, glow)
            p.set(x + 1, y, P.RED[2])
    # a cameo at the throat
    p.rect(int(cx - 1), int(ty + 10), 3, 3, P.GOLD[2])
    p.set(int(cx), int(ty + 11), P.RED[3])
    # thread between the needles
    if not act:
        x0, y0 = (cx - 13, ty + 12) if not wind else (cx - 12, ty - 30)
        for k in range(27 if not wind else 25):
            t = k / 26.0
            p.set(int(x0 + k), int(y0 + 3 * math.sin(t * math.pi)), rgba("ffffff", 190))
    return p, cx, g


COLD = ramp("12121e", "222434", "373a50", "525870", "7a829c", "b4bed2")
FLAME = ramp("1a4a9a", "2f86e0", "5ad0ff", "b0f0ff", "ffffff")


def cold_forge(pose):
    """The heart of Anvilheart went out and got up. The fire in it burns, but it does not warm anything."""
    c = Clay(100, 92)
    cx, g = 48, 86
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    top = g - 58 - b * 0.8 + (3 if act else 0) - (2 if wind else 0)
    def riveted(x, y):
        yy = np.floor(y - top)
        seam = (yy % 13 == 0) | (np.floor(x - cx) == -9) & (yy % 26 < 13) | (np.floor(x - cx) == 8) & (yy % 26 >= 13)
        rivet = (yy % 13 == 3) & (np.floor(x - cx) % 6 == 0)
        return np.where(seam, -1.1, 0) + np.where(rivet, 1.1, 0) + (noise(x, y, 5, 41) - 0.5) * 0.7
    # stubby legs like anvils' feet
    for side in (-1, 1):
        c.limb([(cx + side * 10, g - 18, 6.5), (cx + side * 11, g - 6, 6)], COLD, z=0, mid=2.4, look=rough(0.4, 4, 42))
        c.slab([(cx + side * 11 - 8, g - 6), (cx + side * 11 + 8, g - 6), (cx + side * 11 + 10, g), (cx + side * 11 - 10, g)], COLD, z=8, mid=2.7, across=1.2, bevel=0.7)
    # pipes on the shoulders, burning cold
    for side in (-1, 1):
        c.limb([(cx + side * 15, top - 5, 3.4), (cx + side * 15, top + 8, 3.6)], COLD, z=-3, mid=2.6)
        c.limb([(cx + side * 15 - 3.4, top - 6, 1.2), (cx + side * 15 + 3.4, top - 6, 1.2)], COLD, z=2, mid=3.4)
    # the barrel of the furnace
    c.limb([(cx, top + 14, 20.5), (cx, top + 27, 18.5)], COLD, z=2, mid=2.7, gain=2.6, look=riveted)
    c.limb([(cx - 13, top + 4.5, 3), (cx + 13, top + 4.5, 3)], COLD, z=20, mid=3.2, shine=0.6)
    # the hatch
    my = top + 24
    c.ball(cx, my, 13, 11.5, COLD, z=20, rz=3, mid=3.3)
    c.ball(cx, my + 0.5, 10.6, 9, [rgba("0a0a18"), rgba("10204a"), rgba("1a4a9a")], z=23, rz=2, mid=0.8, gain=0.4)
    # an anvil for a head
    hy = top - 7 + (2 if act else 0)
    hx = cx + (2 if act else -1 if wind else 0)
    c.slab([(hx - 11, hy - 5), (hx + 9, hy - 5), (hx + 17, hy - 2.5), (hx + 9, hy + 2), (hx - 11, hy + 2)], COLD, z=26, mid=3.6, across=1.0, bevel=0.8)
    c.slab([(hx - 7, hy + 2), (hx + 7, hy + 2), (hx + 5, hy + 6), (hx - 5, hy + 6)], COLD, z=25, mid=2.6, across=1.0)
    c.slab([(hx - 9, hy + 6), (hx + 9, hy + 6), (hx + 10, hy + 11), (hx - 10, hy + 11)], COLD, z=26, mid=3.1, across=1.1, bevel=0.6)
    # the left hand is a pair of tongs, the right one a hammer
    if wind:
        el, ha, turn = (cx + 30, top + 2), (cx + 29, top - 15), -0.15
    elif act:
        el, ha, turn = (cx + 29, top + 18), (cx + 27, top + 38), 0.1
    else:
        el, ha, turn = (cx + 28, top + 20 + b), (cx + 29, top + 33 + b), 0.0
    c.ball(cx + 20, top + 9, 7.4, 6.6, COLD, z=16, mid=3.3, shine=0.6)
    c.limb([(cx + 21, top + 11, 4.6), el + (4.2,), ha + (3.8,)], COLD, z=18, mid=2.9, look=plates(0.8, 5))
    c.slab(turned([(-10, -6), (10, -6), (10, 7), (-10, 7)], ha[0], ha[1] + (4 if not wind else -5), turn), COLD, z=27, mid=3.4, across=1.5, down=0.8, bevel=0.9,
           look=rough(0.5, 3, 44))
    lx = cx - 28
    ly = top + 20 + b + (6 if act else -4 if wind else 0)
    c.ball(cx - 20, top + 9, 7.4, 6.6, COLD, z=16, mid=3.5, shine=0.6)
    c.limb([(cx - 21, top + 11, 4.6), (lx, ly, 4.2), (lx - 1, ly + 9, 3.6)], COLD, z=18, mid=3.0, look=plates(0.8, 5))
    open_ = 5 if wind else 1.5 if act else 3
    for s in (-1, 1):
        c.limb([(lx - 1, ly + 10, 1.9), (lx - 1 + s * (open_ + 2), ly + 16, 1.7), (lx - 1 + s * open_ * 0.5, ly + 22, 1.1)], COLD, z=20 + s, mid=3.6)
    p = c.done()
    hot = wind or act
    seq = pose if isinstance(pose, int) else 1
    for x in range(-9, 10):
        room = 8.6 * math.sqrt(max(0, 1 - (x / 10.2) ** 2))
        n = min(2 * room - 1, (6 if hot else 3.5) + 3.2 * math.sin(x * 0.9 + seq * 1.6) + 2.2 * math.sin(x * 2.1 - seq * 1.1) + (4 if act else 0))
        for y in range(int(max(1, n))):
            t = y / max(1.0, n)
            c_ = FLAME[4] if t < 0.22 else FLAME[3] if t < 0.45 else FLAME[2] if t < 0.75 else FLAME[1]
            p.set(int(cx + x), int(my + 0.5 + room - y), c_)
    for x in range(-9, 10, 4):
        room = int(8.8 * math.sqrt(max(0, 1 - (x / 10.4) ** 2)))
        p.vline(int(cx + x), int(my + 0.5 - room), int(my + 0.5 + room), COLD[1])
        p.vline(int(cx + x) + 1, int(my + 0.5 - room), int(my + 0.5 + room), rgba("0c0c16"))
    for side in (-1, 1):
        x0 = int(cx + side * 15)
        for k in range(3):
            n = 3 + int(2.4 * math.sin(k * 2.1 + seq * 1.7 + side)) + (3 if hot else 0)
            for y in range(max(1, n)):
                p.set(x0 - 2 + k * 2, int(top - 8 - y), FLAME[3] if y < n * 0.4 else FLAME[2] if y < n * 0.75 else FLAME[1])
                p.set(x0 - 1 + k * 2, int(top - 8 - y * 0.7), FLAME[2] if y < n * 0.5 else FLAME[1])
    for dx in (-5, 3):
        p.rect(int(hx + dx), int(hy + 7), 3, 2, FLAME[3])
        p.set(int(hx + dx), int(hy + 7), W)
        p.hline(int(hx + dx), int(hx + dx) + 2, int(hy + 9), FLAME[1])
    # the light of the fire on everything round the hatch, and in the cracks it has worked its way out through
    forge_light(p, cx, my, 23 if hot else 19, FLAME[2], 0.34 if hot else 0.24, 11.0)
    for (x, y, way) in ((-17, -9, ((1, 1), (0, 1), (1, 1), (1, 0), (0, 1), (1, 1))), (16, 2, ((-1, 1), (0, 1), (-1, 1), (0, 1), (-1, 0), (0, 1), (-1, 1))),
                        (-14, 11, ((1, 0), (1, 1), (0, 1), (1, 1)))):
        xx, yy = int(cx + x), int(my + y)
        for (n, (dx, dy)) in enumerate(way):
            if p.get(xx, yy)[3]:
                p.set(xx, yy, FLAME[3] if n in (1, 2, 3) else FLAME[2])
                p.set(xx, yy + 1, mix(p.get(xx, yy + 1), FLAME[1], 0.5))
            xx, yy = xx + dx, yy + dy
    # rivets round the shoulders and on the hammer, each with a light and a shadow of its own
    for side in (-1, 1):
        for a in (-2.6, -1.9, -1.2, -0.5):
            x, y = int(cx + side * 20 + math.cos(a) * 4.6), int(top + 9 + math.sin(a) * 4.2)
            p.set(x, y, COLD[-1])
            p.set(x + 1, y + 1, COLD[0])
    hammer = (ha[0], ha[1] + (4 if not wind else -5))
    for (dx, dy) in ((-8, -4), (7, -4), (-8, 5), (7, 5)):
        x, y = int(hammer[0] + dx), int(hammer[1] + dy)
        if p.get(x, y)[3]:
            p.set(x, y, COLD[-1])
            p.set(x + 1, y + 1, COLD[1])
    # frost on whatever is highest and farthest from the fire
    for (x0, x1, y0) in ((cx - 25, cx - 16, top + 2), (cx + 16, cx + 25, top + 2), (hx - 11, hx + 9, hy - 5)):
        for x in range(int(x0), int(x1)):
            for y in range(int(y0) - 3, int(y0) + 6):
                if p.get(x, y)[3] and not p.get(x, y - 1)[3] and hash2(x, 3, 9) > 0.35:
                    p.set(x, y + 1, rgba("cfe8f4") if hash2(x, 4, 9) > 0.4 else rgba("9cc4dc"))
                    if hash2(x, 5, 9) > 0.6:
                        p.set(x, y + 2, rgba("9cc4dc"))
                    break
    return p, cx, g


def forge_light(p, cx, cy, r, colour, much, inner=0.0):
    """Lays the colour of a fire on what is near it, in two steps."""
    for y in range(int(cy - r), int(cy + r) + 1):
        for x in range(int(cx - r), int(cx + r) + 1):
            d = math.hypot(x + 0.5 - cx, (y + 0.5 - cy) * 1.06)
            if inner < d < r:
                c = p.get(x, y)
                if c[3] == 255 and c[:3] != INK[:3]:
                    p.set(x, y, mix(c, colour, much if d < inner + (r - inner) * 0.45 else much * 0.45))


VERDIGRIS = ramp("14291f", "21463a", "32685a", "4e907a", "7dba9a", "b8e2c0")
OLDBRASS = ramp("3a2a18", "5e4726", "8a6c34", "b8964a")
WEED = ramp("0f2a20", "1b4430", "2c6440", "4a8a4a", "7ab054")


def drowned_bell(pose):
    """It rings under the mire. Somebody is still inside."""
    c = Clay(92, 90)
    cx, g = 46, 84
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    sway = {0: -0.8, 1: 0.0, 2: 0.8, 3: 0.0}.get(pose, 4 if act else -3 if wind else 0)
    top = 14 - b + (4 if act else -2 if wind else 0)
    foot = top + 56
    # weeds hanging behind and a tongue of them below
    for k in range(9):
        x = cx - 26 + k * 6.5 + sway * 0.4
        ln = 13 + (k * 5) % 9 + b
        c.limb([(x, foot - 6, 1.9), (x + math.sin(k + b) * 2 - sway * 0.6, foot + ln * 0.5, 1.7), (x + math.sin(k * 1.7) * 3 - sway * 1.3, foot + ln, 0.6)], WEED, z=-6, mid=2.0 + (k % 3) * 0.5)
    prof = [(0, 7), (4, 11.5), (12, 14.5), (24, 16.5), (36, 19.5), (46, 24.5), (52, 28.5), (56, 29.5)]
    rows = [(top + y, cx - w + sway * (0.2 + y / 70.0), cx + w + sway * (0.2 + y / 70.0)) for (y, w) in prof]
    def eaten(x, y):
        v = y - top
        band = np.where((np.floor(v) == 9) | (np.floor(v) == 42) | (np.floor(v) == 47), -1.2, 0) + np.where((np.floor(v) == 10) | (np.floor(v) == 43), 0.8, 0)
        rot = noise(x, y, 6, 51)
        return band + np.where(rot > 0.66, 0.9, np.where(rot < 0.3, -0.8, 0)) + (noise(x * 2.2, y * 0.5, 3, 52) - 0.5) * 0.8
    c.cloth(rows, VERDIGRIS, z=0, mid=2.9, gain=2.5, look=eaten)
    # the crown it hung from, and a stub of chain
    c.limb([(cx - 6 + sway * 0.2, top + 1, 2.2), (cx - 5 + sway * 0.1, top - 6, 2.0), (cx + 5 + sway * 0.1, top - 6, 2.0), (cx + 6 + sway * 0.2, top + 1, 2.2)], VERDIGRIS, z=9, mid=3.3)
    for k in range(3):
        c.ball(cx + sway * 0.1 + (k % 2) * 1.2, top - 9 - k * 4, 2.1 if k % 2 else 1.4, 2.4, OLDBRASS, z=8 + k % 2, mid=2.4)
    # barnacles
    for (x, y, r) in ((-15, 40, 2.6), (-19, 45, 2.0), (-12, 45, 1.7), (17, 34, 2.3), (13, 30, 1.6), (21, 50, 2.2), (-7, 17, 1.5)):
        c.ball(cx + x + sway * 0.6, top + y, r, r * 0.9, P.BONE, z=22, mid=2.7)
    # the crack, and who looks out of it
    ey = top + 27
    ex = cx + sway * 0.6
    wide = 10.5 if act else 7.5 if wind else 9 + b * 0.4
    c.slab([(ex - 3, top + 11), (ex + 1.5, top + 13), (ex + 3, ey - 8), (ex + wide + 2, ey), (ex + 4, ey + 9), (ex + 6.5, foot - 9), (ex + 1, foot - 13), (ex - 4, ey + 9), (ex - wide - 2, ey), (ex - 3, ey - 8)],
           [rgba("07120f"), rgba("0d1f1a")], z=24, mid=0.4)
    c.ball(ex, ey, wide - 1.6, 6.4 if not wind else 3.6, ramp("6a8a7a", "a8c4b0", "dcecd8", "ffffff"), z=26, rz=3, mid=2.2)
    p = c.done(rgba("0c1614"))
    look = (0, 1, 1, 0)[pose] if isinstance(pose, int) else 0
    ix, iy = int(ex + look), int(ey)
    r = 4 if act else 3
    for yy in range(-r, r + 1):
        for xx in range(-r, r + 1):
            d = math.hypot(xx, yy)
            if d <= r and p.get(ix + xx, iy + yy)[:3] != (7, 18, 15):
                p.set(ix + xx, iy + yy, rgba("0a1a14") if abs(xx) < 1.2 and d < r else rgba("e8b83a") if d < r - 0.6 else rgba("8a5a14"))
    p.set(ix - 1, iy - 2, W)
    for k in range(5):
        # veins, and drops running off the rim
        p.set(int(ex - wide + 3 + k), int(ey + 2 + k % 2), rgba("c86a6a", 170))
    drop = {0: 0, 1: 2, 2: 4, 3: 6}.get(pose, 3)
    for k, x in enumerate((-22, -9, 8, 20)):
        y = foot + 2 + (drop + k * 5) % 12
        p.set(int(cx + x + sway), int(y), rgba("a8e0d8", 220))
        p.set(int(cx + x + sway), int(y) - 1, rgba("a8e0d8", 120))
    if act:
        for r in (33, 38):
            for s_ in (-1, 1):
                for k in range(-4, 5):
                    a = k * 0.1
                    p.set(int(cx + s_ * math.cos(a) * r + sway), int(top + 38 + math.sin(a) * r), rgba("c8f0d0", 210 if r == 33 else 120))
    return p, cx, g


MAGMA = ramp("240a12", "4e1218", "8a2016", "cc3f14", "f5862a", "ffd36a")
CRUST = ramp("1a0d12", "33181c", "54282a", "7c3f36", "a35c46", "c88464")


def qorrath(pose):
    """The Deep Flame: older than the mountain, and it never liked being built on."""
    c = Clay(108, 104)
    cx, g = 54, 97
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    seq = pose if isinstance(pose, int) else 2
    # the pool it rises from
    c.ball(cx, g - 5, 33, 7.5, MAGMA, z=-30, rz=2, mid=4.0, gain=0.6, look=lambda x, y: np.where(noise(x + seq * 2, y * 2, 7, 61) > 0.55, -1.8, 0.3))
    c.ball(cx, g - 6, 27, 5, MAGMA, z=-29, rz=2, mid=4.6, gain=0.4, look=lambda x, y: np.where(noise(x - seq * 2, y * 2, 5, 62) > 0.62, -1.4, 0.2))
    lift = b * 1.2 + (6 if wind else -10 if act else 0)
    hx, hy = cx + (13 if act else -4 if wind else 2), 38 - lift
    # the body comes up in a great curve, belly toward you
    spine = [(cx + 6, g - 6, 12.5), (cx + 17, g - 22, 12.6), (cx + 13, g - 38, 11.8), (cx - 2 + (6 if act else 0), hy + 22, 10.8), (hx - 3, hy + 8, 9.4)]
    fine = []
    for k in range(25):
        t = k / 24.0 * (len(spine) - 1)
        i = min(int(t), len(spine) - 2)
        f = t - i
        q = [spine[max(0, i - 1)], spine[i], spine[i + 1], spine[min(len(spine) - 1, i + 2)]]
        fine.append(tuple(0.5 * (2 * q[1][n] + (q[2][n] - q[0][n]) * f + (2 * q[0][n] - 5 * q[1][n] + 4 * q[2][n] - q[3][n]) * f * f
                                 + (3 * q[1][n] - q[0][n] - 3 * q[2][n] + q[3][n]) * f ** 3) for n in range(3)))
    c.limb(fine, CRUST, z=0, mid=2.7, gain=2.6, look=scales(1.0, 5, 4, 63))
    # glowing belly plates down the front
    for k in range(1, len(fine) - 2, 2):
        x, y, r = fine[k]
        dx, dy = fine[k + 1][0] - fine[k - 1][0], fine[k + 1][1] - fine[k - 1][1]
        a = math.atan2(dy, dx) + math.pi / 2
        c.ball(x - 2.8, y, r * 0.62, 2.7, MAGMA, z=12.5 + k * 0.03, rz=2, turn=a, mid=3.3, gain=1.8)
    # a coil in front, half sunk
    c.limb([(cx - 27, g - 5, 5), (cx - 21, g - 15, 7.8), (cx - 9, g - 17, 8.4), (cx + 1, g - 8, 7.5), (cx + 5, g - 2, 5)], CRUST, z=14, mid=2.8, gain=2.6, look=scales(1.0, 5, 4, 64))
    for k in range(4):
        spike(c, cx - 22 + k * 6.5, g - 21 - (1.5 if k in (1, 2) else 0), -1.5, -5.5, 2.3, MAGMA, z=17, mid=3.6)
    # crest and horns
    for k in range(6):
        x, y, r = fine[12 + k * 2]
        spike(c, x + r * 0.7, y - 1, 8, -5 - k * 0.5, 2.6, MAGMA, z=-3, mid=3.0 + (k % 2) * 0.7)
    jaw = 9 if act else 3 if wind else 1 + b * 0.8
    for side in (-1, 1):
        c.limb([(hx + side * 8, hy - 5, 3.4), (hx + side * 15, hy - 11, 2.8), (hx + side * 17, hy - 20, 1.7), (hx + side * 13, hy - 26 - (2 if wind else 0), 0.6)], P.BONE, z=18, mid=2.7,
               look=plates(0.7, 3))
        c.limb([(hx + side * 11, hy + 3, 2.6), (hx + side * 18, hy + 2, 1.8), (hx + side * 21, hy - 3, 0.6)], CRUST, z=16, mid=3.0)
    # lower jaw, then the skull over it
    c.ball(hx, hy + 9 + jaw, 9.5, 5.2, CRUST, z=18, mid=2.5, look=rough(0.5, 3, 65))
    if jaw > 1.6:
        c.ball(hx, hy + 6 + jaw * 0.6, 8.4, 3.2 + jaw * 0.55, [rgba("3a0c10"), rgba("a02812"), rgba("ff9a3a"), rgba("ffe08a")], z=22, rz=1, mid=1.6 if not act else 2.4, gain=0.8)
    c.ball(hx, hy, 13, 9.6, CRUST, z=22, mid=3.0, gain=2.5, look=scales(0.8, 4, 3, 66))
    c.ball(hx, hy + 5, 9.2, 5.4, CRUST, z=26, mid=3.4, look=rough(0.5, 3, 67))
    for side in (-1, 1):
        c.limb([(hx + side * 11, hy - 4, 2.4), (hx + side * 3, hy - 1.5, 2.0)], CRUST, z=33, mid=3.9)
    p = c.done(rgba("140810"))
    for side in (-1, 1):
        x, y = int(hx + side * 6.5 - 1.5), int(hy)
        # like two setting suns
        p.hline(x - 1, x + 3, y, rgba("ff8a2c"))
        p.hline(x - 1, x + 3, y + 1, rgba("ffffff") if act else rgba("ffe07a"))
        p.hline(x, x + 2, y - 1, rgba("ffc050"))
        p.hline(x, x + 2, y + 2, rgba("ff6a20"))
        p.set(int(hx + side * 3), int(hy + 5), MAGMA[0])
        p.set(int(hx + side * 3), int(hy + 4), MAGMA[1])
    for k in range(-3, 4):
        # fangs from the upper lip
        x, y = int(hx + k * 2.5), int(hy + 9.5 - abs(k) * 0.4)
        n = 3 if abs(k) == 2 else 2
        for q in range(n):
            p.set(x, y + q, P.BONE[4] if q < n - 1 else P.BONE[3])
    # a crown, and nobody has ever dared to ask who gave it to him
    for k in range(-5, 6):
        n = [15, 9, 13, 8, 11, 6][abs(k)] + (seq + k) % 3 + (5 if act else 3 if wind else 0)
        x = hx + k * 1.9
        for r in range(int(n)):
            t = r / n
            w = (1 - t) * 1.7
            sway2 = math.sin(r * 0.5 + k + seq * 1.6) * t * 1.6
            for z in range(int(-w), int(w) + 1):
                col = MAGMA[5] if t < 0.35 else MAGMA[4] if t < 0.65 else MAGMA[3]
                yy = int(hy - 6.5 + abs(k) * 0.45 - r)
                if p.get(int(x + z + sway2), yy)[3] == 0 or t < 0.3:
                    p.set(int(x + z + sway2), yy, col)
    # cracks where the heat shows through, and sparks
    for i in range(42):
        x, y = int(cx - 30 + hash2(i, 5, 61) * 60), int(hy + 14 + hash2(i, 9, 61) * (g - hy - 20))
        if p.get(x, y)[:3] in [q[:3] for q in CRUST[1:4]]:
            p.set(x, y, MAGMA[4])
            p.set(x + 1, y + (i % 2), MAGMA[3])
    for k in range(7):
        x = cx - 28 + (k * 23) % 57
        y = g - 14 - (k * 13 + seq * 6) % 52
        p.set(int(x), int(y), MAGMA[5] if k % 2 else MAGMA[4])
    return p, cx, g - 2


STEEL = ramp("20202f", "383a50", "585b76", "8386a2", "b4b8cc", "e8ecf6")
BONES = ramp("4b4038", "7d6e5a", "ab9b7e", "d2c4a4", "f0e8d0")
TABARD = ramp("33131f", "571c2a", "7e2a34", "a84142")


def warden(pose):
    """The last of the Lamplighters' guard. The candle where its heart was has not gone out."""
    c = Clay(114, 98)
    cx, g = 48, 92
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    bob = (0, 1.4, 0, 1.4)[STRIDE.index(pose)] if pose in STRIDE else 0
    lean = 4 if act else -3 if wind else 0
    sh = g - 45 - b * 0.8 - bob + (3 if act else 1 if wind else 0)
    hip = g - 25 + (2 if act else 0) - bob * 0.5
    # legs: bone at the knee, plate at the shin
    for side, shift in ((-1, 0.0), (1, 0.5)):
        fwd, up = step(pose, shift)
        x0 = cx + side * 5.5
        fx = cx + side * (8.5 if not act else 13) + fwd * 3 + (3 if act and side > 0 else 0)
        fy = g - 3 - up * 5 + fwd * 1.2
        kx, ky = joint(x0, hip, fx, fy - 5, 11, 11, -side * 0.35)
        z = 1 + side + fwd
        c.limb([(x0, hip, 4.4), (kx, ky, 3.4)], STEEL, z=z, mid=2.4, look=plates(0.7, 5))
        c.limb([(kx, ky, 3.2), (fx, fy - 3, 3.4)], STEEL, z=z + 1, mid=3.0, shine=0.6)
        c.ball(kx, ky, 3.5, 3.2, BONES, z=z + 3, mid=3.2)
        c.limb([(fx - 1.5, fy, 2.9), (fx + 2.5 * (1 if side > 0 else -0.6), fy + 0.8, 2.7)], STEEL, z=z + 3, mid=2.8)
    # a torn tabard in the old order's red
    c.cloth([(hip - 6, cx - 8 + lean * 0.4, cx + 8 + lean * 0.4), (hip + 4, cx - 8.5, cx + 8.5), (hip + 15 - bob, cx - 7, cx + 7)], TABARD, z=6, mid=2.0, folds=5, deep=0.9, hem=ragged(5, 6, 2.5))
    # a cage of ribs behind a breastplate that did not hold
    c.limb([(cx + lean, sh + 3, 10.5), (cx + lean * 0.6, hip - 6, 8)], ramp("141320", "1e1c2c", "2a2838"), z=2, mid=1.0)
    p_ribs = []
    for k in range(4):
        y = sh + 3.5 + k * 3.7
        for side in (-1, 1):
            c.limb([(cx + lean * 0.8 + side * 1.4, y - 1, 1.0), (cx + lean * 0.8 + side * 6, y - 0.4, 1.35), (cx + lean * 0.8 + side * 9 - k * side * 0.5, y + 2.4, 1.0)], BONES, z=11, mid=3.0, part=500 + k)
    c.limb([(cx + lean * 0.8, sh, 1.3), (cx + lean * 0.7, sh + 17, 1.0)], BONES, z=11.5, mid=3.2)
    for side in (-1, 1):
        c.slab([(cx + lean + side * 12, sh - 3), (cx + lean + side * 4.5, sh - 3), (cx + lean + side * 6.5, sh + 7), (cx + lean + side * 5, sh + 13), (cx + lean + side * 10.5, sh + 15)], STEEL, z=14,
               mid=3.1 if side < 0 else 2.5, across=0.9 * side, bevel=0.7)
    c.limb([(cx - 8 + lean * 0.5, hip - 5, 2.2), (cx + 8 + lean * 0.5, hip - 5, 2.2)], STEEL, z=14, mid=3.0, shine=0.5)
    # helm with a red comb
    hx, hy = cx + lean * 1.4, sh - 12
    c.limb([(cx + lean, sh - 3, 4.5), (hx, hy + 5, 4.2)], STEEL, z=8, mid=1.8)
    for k in range(6):
        t = k / 5.0
        c.limb([(hx - 3 + t * 5, hy - 8.4 + t * 0.4, 2.0), (hx - 9 + t * 5 - (2 if act else 0), hy - 14 + t * 1.6 - b * 0.5, 0.8)], TABARD, z=12, mid=2.6 + (k % 2) * 0.6, part=510 + k)
    c.ball(hx, hy, 8.2, 9.2, STEEL, z=16, mid=3.1, gain=2.6, shine=0.8)
    c.slab([(hx - 7.6, hy + 2), (hx + 7.6, hy + 2), (hx + 5.4, hy + 9.6), (hx, hy + 11.4), (hx - 5.4, hy + 9.6)], STEEL, z=26, mid=2.9, across=1.6, bevel=0.5)
    # pauldrons
    for side in (-1, 1):
        px, py = cx + lean + side * 14.5, sh - 1 + (1.5 if act and side > 0 else 0)
        c.ball(px, py + 3, 7.6, 5.4, STEEL, z=16, mid=2.5)
        c.ball(px - side * 0.5, py - 0.5, 7.4, 5.4, STEEL, z=19, mid=3.2, shine=0.8)
    # the great sword, both hands on it
    if wind:
        hand, a = (cx + 11, sh - 13), -2.05
    elif act:
        hand, a = (cx + 24, sh + 17), 0.42
    else:
        hand, a = (cx + 18, sh + 19 + b * 0.5), 1.5
    ca, sa = math.cos(a), math.sin(a)
    off = (hand[0] - ca * 5, hand[1] - sa * 5)
    for side, h in ((1, hand), (-1, off)):
        s0 = (cx + lean + side * 14.5, sh + 2)
        el = joint(s0[0], s0[1], h[0], h[1], 11, 11.5, -side if not wind else side * 0.6)
        c.limb([s0 + (3.6,), el + (3.1,)], STEEL, z=15 + side, mid=2.4, look=plates(0.6, 4))
        c.limb([el + (3.1,), h + (2.7,)], STEEL, z=17 + side, mid=3.0)
    blade = 38
    n = (-sa, ca)
    tip = (hand[0] + ca * blade, hand[1] + sa * blade)
    root = (hand[0] + ca * 4, hand[1] + sa * 4)
    c.slab([(root[0] - n[0] * 3, root[1] - n[1] * 3), (tip[0] - n[0] * 2 - ca * 5, tip[1] - n[1] * 2 - sa * 5), tip, (tip[0] - ca * 5, tip[1] - sa * 5), root], STEEL, z=30, mid=4.6)
    c.slab([(root[0] + n[0] * 3, root[1] + n[1] * 3), (tip[0] + n[0] * 2 - ca * 5, tip[1] + n[1] * 2 - sa * 5), tip, (tip[0] - ca * 5, tip[1] - sa * 5), root], STEEL, z=30, mid=3.2)
    c.limb([(root[0] - n[0] * 7, root[1] - n[1] * 7, 1.6), (root[0] + n[0] * 7, root[1] + n[1] * 7, 1.6)], P.GOLD, z=33, mid=2.6)
    c.limb([(hand[0] - ca * 9, hand[1] - sa * 9, 2.1), (hand[0] - ca * 8, hand[1] - sa * 8, 2.1)], P.GOLD, z=33, mid=2.6)
    for h in (hand, off):
        c.ball(h[0], h[1], 3.1, 2.8, STEEL, z=34, mid=3.4)
    p = c.done()
    # the slit, and what still keeps watch behind it
    x0, y0 = int(hx - 6), int(hy + 1)
    p.rect(x0, y0, 13, 3, rgba("0c0a14"))
    p.vline(int(hx), y0 + 3, int(hy + 9), rgba("0c0a14"))
    for dx in (2, 8):
        p.rect(x0 + dx, y0 + 1, 3, 1, P.LANTERN[4])
        p.set(x0 + dx + 1, y0 + 1, W)
    # the candle
    mx, my = int(cx + lean * 0.8), int(sh + 9)
    p.rect(mx - 1, my, 3, 6, rgba("f4ead0"))
    p.vline(mx + 1, my, my + 5, rgba("cbbc9e"))
    fl = {0: 0, 1: 1, 2: 0, 3: -1}.get(pose, 0)
    p.set(mx, my - 1, P.LANTERN[5])
    p.set(mx, my - 2, P.LANTERN[4])
    p.set(mx + fl, my - 3, P.LANTERN[3])
    p.set(mx - 1, my - 1, P.LANTERN[3])
    for (dx, dy) in ((-3, -1), (3, -1), (-2, -4), (2, -4), (0, -6)):
        if p.get(mx + dx, my + dy)[3] == 255:
            p.put(mx + dx, my + dy, mix(p.get(mx + dx, my + dy), P.LANTERN[3], 0.35))
    if act:
        for k in range(9):
            a2 = a - 0.5 - k * 0.13
            p.set(int(hand[0] + math.cos(a2) * 37), int(hand[1] + math.sin(a2) * 37), rgba("ffffff", 210 - k * 20))
            p.set(int(hand[0] + math.cos(a2) * 34), int(hand[1] + math.sin(a2) * 34), rgba("c8d0e8", 170 - k * 17))
    return p, cx, g


PLUME = ramp("3f3560", "6b5f92", "a098c0", "d0cae6", "f2effc", "ffffff")
GLASSY = ramp("150e26", "271a48", "40296e", "5f4096", "8a68c0", "c0a4ea")


def wing(c, root, angle, span, side, feathers, r, z, droop=1.1, mid=3.2, part=None):
    """A wing: an arm of bone and long feathers fanned along it, the outermost the longest."""
    x0, y0 = root
    elbow = (x0 + side * math.cos(angle) * span * 0.42, y0 + math.sin(angle) * span * 0.42)
    a2 = angle + 0.35
    hand = (elbow[0] + side * math.cos(a2) * span * 0.36, elbow[1] + math.sin(a2) * span * 0.36)
    for k in range(feathers):
        t = k / (feathers - 1.0)
        if t < 0.55:
            q = t / 0.55
            x, y = x0 + (elbow[0] - x0) * q, y0 + (elbow[1] - y0) * q
        else:
            q = (t - 0.55) / 0.45
            x, y = elbow[0] + (hand[0] - elbow[0]) * q, elbow[1] + (hand[1] - elbow[1]) * q
        a = angle + droop * (1 - t) + 0.28 * t
        n = span * (0.30 + 0.42 * t)
        ex, ey = x + side * math.cos(a) * n, y + math.sin(a) * n
        c.limb([(x, y, 2.4), ((x + ex) / 2, (y + ey) / 2 + 0.8, 2.6), (ex, ey, 0.7)], r, z=z - 2 + t * 2.4, mid=mid - 0.7 + (k % 2) * 0.55, part=part + k if part else None)
    for k in range(feathers - 2):
        # a second, shorter row lies over the first
        t = (k + 0.5) / (feathers - 2.0)
        q = min(1, t / 0.6)
        x, y = x0 + (elbow[0] - x0) * q, y0 + (elbow[1] - y0) * q
        if t > 0.6:
            q = (t - 0.6) / 0.4
            x, y = elbow[0] + (hand[0] - elbow[0]) * q, elbow[1] + (hand[1] - elbow[1]) * q
        a = angle + droop * 0.9 * (1 - t) + 0.45 * t
        n = span * (0.15 + 0.16 * t)
        c.limb([(x, y, 2.2), (x + side * math.cos(a) * n, y + math.sin(a) * n, 1.0)], r, z=z + 1.5 + t, mid=mid + 0.2 + (k % 2) * 0.4, part=part + 40 + k if part else None)
    c.limb([(x0, y0, 3.2), elbow + (2.5,), hand + (1.6,)], r, z=z + 4, mid=mid + 0.7, part=part + 80 if part else None)


def seraph(pose):
    """Six wings over the void and too many eyes. It was an angel until it looked down."""
    c = Clay(132, 104)
    cx, g = 66, 96
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    beat = {0: 0.0, 1: 0.12, 2: 0.26, 3: 0.14}.get(pose, 0.5 if act else -0.45)
    hy = 34 - b * 1.5 + (4 if act else -2 if wind else 0)
    for side in (-1, 1):
        wing(c, (cx + side * 4, hy + 13), 0.62 + beat * 0.7, 27, side, 7, PLUME, -14, mid=2.2, part=700 + (side > 0) * 100)
        wing(c, (cx + side * 5, hy + 10), -0.30 + beat, 39, side, 9, PLUME, -8, mid=3.0, part=900 + (side > 0) * 100)
        wing(c, (cx + side * 3, hy + 6), -1.05 + beat * 0.8, 28, side, 7, PLUME, -11, mid=2.6, part=1100 + (side > 0) * 100)
    # a gown of dark glass that ends in nothing
    c.cloth([(hy + 8, cx - 5, cx + 5), (hy + 14, cx - 8, cx + 8), (hy + 26, cx - 6.5, cx + 6.5), (hy + 42, cx - 10 - b * 0.5, cx + 10 + b * 0.5), (g, cx - 13 - b, cx + 13 + b)],
            GLASSY, z=2, mid=2.6, folds=5, deep=1.0, sway=b * 0.4 + beat, hem=ragged(12, 9, 2.6))
    c.slab([(cx - 2.2, hy + 14), (cx + 2.2, hy + 14), (cx + 3.4, hy + 58), (cx - 3.4, hy + 58)], GLASSY, z=13, mid=3.5, across=1.4, down=1.6)
    # hands folded, or flung open
    for side in (-1, 1):
        if act:
            el, ha = (cx + side * 15, hy + 20), (cx + side * 22, hy + 12)
        elif wind:
            el, ha = (cx + side * 13, hy + 22), (cx + side * 8, hy + 8)
        else:
            el, ha = (cx + side * 11, hy + 21 + b * 0.5), (cx + side * 2, hy + 20 + b * 0.5)
        c.limb([(cx + side * 7.5, hy + 11, 3.0), el + (2.7,), ha + (1.9,)], GLASSY, z=14, mid=3.2)
        c.ball(ha[0], ha[1], 2.0, 1.8, PLUME, z=18, mid=3.6)
    # the face is a mask of porcelain
    c.ball(cx, hy, 7.6, 8.8, GLASSY, z=12, mid=2.4)
    c.ball(cx, hy + 0.6, 5.6, 7.0, PLUME, z=17, rz=4, mid=3.8)
    p = c.done(rgba("191030"))
    for (dx, dy, big) in ((-3, -1, 1), (2, -1, 1), (-1, -4, 0), (-3, 2, 0), (3, 2, 0)):
        x, y = int(cx + dx), int(hy + dy)
        p.set(x, y, rgba("2a1448"))
        p.set(x + (1 if big else 0), y, P.LANTERN[4] if big else rgba("2a1448"))
        if big and (act or wind):
            p.set(x, y, P.LANTERN[5])
            p.set(x, y + 1, P.LANTERN[3])
    p.vline(int(cx), int(hy + 1), int(hy + 3), PLUME[2])
    p.hline(int(cx - 1), int(cx + 1), int(hy + 5), rgba("6b2a5a"))
    # eyes among the feathers, and a halo with a piece missing
    for i, (dx, dy) in enumerate(((-19, -4), (20, -5), (-31, 1), (32, 0), (-14, 24), (15, 23), (-12, -12), (13, -13))):
        x, y = int(cx + dx), int(hy + dy + beat * abs(dx) * 0.8)
        if p.get(x, y)[3] == 255 and (pose != i % 4):
            p.hline(x - 1, x + 1, y, rgba("2a1448"))
            p.set(x, y, P.LANTERN[4])
            p.set(x, y - 1, rgba("2a1448"))
    for k in range(52):
        a = k * 2 * math.pi / 52
        if -2.0 < a - 2 * math.pi < -1.45 or 0.4 < a < 0.75:
            continue
        x, y = cx + math.cos(a) * 14.5, hy - 5 + math.sin(a) * 12
        if p.get(int(x), int(y))[3] == 0 or k % 2:
            p.set(int(x), int(y), P.LANTERN[4] if k % 3 else P.LANTERN[5])
    return p, cx, g


PRISM = ramp("22306e", "3b55a8", "6288dc", "95bcf4", "cfe6ff", "ffffff")
SEVEN = [ramp("7a1c34", "d14a46", "ff9a84", "ffe0d4"), ramp("8a3a10", "ef7f2a", "ffc25a", "fff0c0"), ramp("8a6a10", "e8c030", "fff08a", "ffffff"),
         ramp("1f5a30", "4fae4a", "a6e070", "efffd0"), ramp("10585a", "24a0a0", "71e0d2", "e0fff8"), ramp("23307a", "4a6ae0", "94b4ff", "e6f0ff"),
         ramp("40207a", "8a4ad0", "c89aff", "f4e6ff")]


def gem(c, x, y, half, up, down, r, z, a=0.0, mid=2.6):
    """A cut stone: eight flat faces, each with its own light."""
    waist = 0.18 * (up + down)
    f = [((-half, -waist * 0.5), (-half * 0.32, -waist), (0, -up), 0.9), ((-half * 0.32, -waist), (half * 0.38, -waist * 0.8), (0, -up), 1.5),
         ((half * 0.38, -waist * 0.8), (half, -waist * 0.35), (0, -up), -0.3),
         ((-half, -waist * 0.5), (-half * 0.32, -waist), (-half * 0.26, waist), (-half, waist * 0.4), 0.3),
         ((-half * 0.32, -waist), (half * 0.38, -waist * 0.8), (half * 0.34, waist * 1.1), (-half * 0.26, waist), 1.0),
         ((half * 0.38, -waist * 0.8), (half, -waist * 0.35), (half, waist * 0.5), (half * 0.34, waist * 1.1), -0.8),
         ((-half, waist * 0.4), (-half * 0.26, waist), (0, down), -0.5), ((-half * 0.26, waist), (half * 0.34, waist * 1.1), (0, down), 0.2),
         ((half * 0.34, waist * 1.1), (half, waist * 0.5), (0, down), -1.4)]
    for i, q in enumerate(f):
        c.slab(turned(q[:-1], x, y, a), r, z=z, mid=mid + q[-1], down=0.5, across=0.3, part=None)


def prism_heart(pose):
    """Light that was split seven ways and wants itself back."""
    c = Clay(104, 98, steps=3)
    cx, g = 52, 90
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    cy = 46 - b * 1.4
    t = (pose if isinstance(pose, int) else 1.5) * 0.12
    reach = 40 if act else 25 if wind else 32 + b
    for i, r in enumerate(SEVEN):
        a = i * 2 * math.pi / 7 - math.pi / 2 + t
        x, y = cx + math.cos(a) * reach, cy + math.sin(a) * reach * 0.92
        z = 30 if math.sin(a) > 0.1 else -10
        gem(c, x, y, 4.2, 7.5, 7.5, r, z, a + math.pi / 2 if act else a * 0.25, mid=1.7)
    # a crown of smaller stones grown out of the floor under it
    for (dx, h, tilt) in ((-17, 13, -0.35), (-9, 18, -0.14), (10, 17, 0.16), (18, 12, 0.38), (1, 12, 0.0)):
        gem(c, cx + dx, g - 5, 5.2, h, 5, PRISM, 6, tilt, mid=1.9)
    gem(c, cx, cy, 19 + b * 0.4, 33 + b, 36 + b, PRISM, 16, 0.0, mid=2.7)
    p = c.done(rgba("141a44"))
    # threads of colour from the shards into the heart
    for i, r in enumerate(SEVEN):
        a = i * 2 * math.pi / 7 - math.pi / 2 + t
        for k in range(7, int(reach) - 6, 2 if not wind else 1):
            x, y = int(cx + math.cos(a) * k), int(cy + math.sin(a) * k * 0.92)
            if (k // 2 + (pose if isinstance(pose, int) else 0)) % 3:
                q = p.get(x, y)
                p.put(x, y, r[2] if q[3] == 0 else mix(q, r[2], 0.75))
    # the heart in the heart
    size = 7 if act else 4 if wind else 5 + round(b)
    for yy in range(-size, size + 1):
        for xx in range(-size, size + 1):
            d = abs(xx) * 0.9 + abs(yy) * 0.8
            if d <= size:
                x, y = int(cx) + xx, int(cy) + yy
                p.put(x, y, W if d < size * 0.45 else mix(p.get(x, y), W, 0.75 if d < size * 0.75 else 0.4))
    for (dx, dy) in ((-9, -14), (6, -20), (11, 5), (-6, 15)):
        x, y = int(cx + dx), int(cy + dy)
        p.set(x, y, W)
        if pose in (1, 2, "wind"):
            for (qx, qy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                p.set(x + qx, y + qy, rgba("ffffff", 170))
    return p, cx, g


RIME = ramp("2c4c70", "4f7fa8", "86b6d8", "bcdef2", "e6f6ff", "ffffff")


def flake(p, x, y, r, colour, core):
    """A snow crystal with six arms."""
    for k in range(6):
        a = k * math.pi / 3 + math.pi / 6
        for q in range(1, int(r) + 1):
            xx, yy = x + math.cos(a) * q, y + math.sin(a) * q
            p.set(int(round(xx)), int(round(yy)), colour)
            if q == int(r * 0.6):
                for d in (-0.9, 0.9):
                    p.set(int(round(xx + math.cos(a + d) * 1.6)), int(round(yy + math.sin(a + d) * 1.6)), colour)
    p.set(int(round(x)), int(round(y)), core)


def hoarwing(pose):
    """A moth as big as a barn, white as frost. You can see the stars through its wings, all in the wrong places."""
    c = Clay(154, 104)
    cx, g = 77, 96
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    beat = {0: 0.0, 1: 0.12, 2: 0.24, 3: 0.12}.get(pose, 0.42 if act else -0.24)
    seq = pose if isinstance(pose, int) else 2
    hy = 30 - b * 1.6 + (5 if act else 5 if wind else 0)
    root = hy + 16

    def pane(x, y):
        # leaded like a window: ribs from the shoulder outwards, and a bar across them now and then
        r = np.hypot(x - cx, y - root)
        a = np.arctan2(y - root, np.abs(x - cx))
        ribs = np.abs(((a * 5.2 + 40) % 1) - 0.5) * r / 5.2 < 0.55
        bars = np.abs((r + 4 * np.sin(a * 9)) % 15 - 7) < 0.7
        return np.where(ribs, -1.5, np.where(bars & (r > 18), -0.9, 0)) + np.where(np.sin((x + y) * 0.22 + a * 2) > 0.72, 0.8, 0) + rough(0.35, 7, 71)(x, y)

    spots = []
    for side in (-1, 1):
        def lobe(a, n, wide, z, mid, part, at):
            x1, y1 = cx + side * math.cos(a) * n, root + math.sin(a) * n
            c.ball((cx + side * 5 + x1) / 2, (root + y1) / 2, n * 0.55, wide, RIME, z=z, rz=3, turn=math.atan2(y1 - root, x1 - cx - side * 5), mid=mid, gain=1.7, look=pane, part=part)
            spots.append((cx + side * math.cos(a) * n * at, root + math.sin(a) * n * at))
        lobe(0.66 + beat * 0.7, 52, 15, -14, 2.5, 780 + side, 0.66)
        lobe(-0.30 + beat, 71, 19, -10, 3.1, 790 + side, 0.66)
        lobe(-0.86 + beat * 0.8, 50, 12, -12, 2.8, 800 + side, 0.7)
        # ice hanging off the edge of the lower wing
        low = 0.66 + beat * 0.7
        ex, ey = cx + side * (5 + math.cos(low) * 52) / 2, root + math.sin(low) * 26
        for k in range(6):
            t = -0.15 + k * 0.3
            u, v = 28.6 * math.cos(t), 15 * math.sin(t)
            x, y = ex + side * (u * math.cos(low) - v * math.sin(low)), ey + u * math.sin(low) + v * math.cos(low)
            c.limb([(x - side * 1.4, y - 3, 1.9), (x - side * 0.6, y + 4 + (k % 2) * 4, 0.5)], FROST, z=-9, mid=2.8 + (k % 2) * 0.7)
        # legs tucked up, or let down to land on somebody
        for k in range(3):
            x, y = cx + side * (4 + k), hy + 20 + k * 6
            d = 7 if act else 3
            c.limb([(x, y, 1.3), (x + side * (6 + k), y + 3, 1.0), (x + side * (5 + k * 1.5), y + 5 + d, 0.6)], ramp("27304a", "46557a", "7a8cb4"), z=3, mid=1.9)
        # feathers for feelers
        fx, fy = cx + side * 4, hy - 7
        tip = (cx + side * (19 + b), hy - 21 - (3 if wind else 0) + (5 if act else 0))
        c.limb([(fx, fy, 1.1), ((fx + tip[0]) / 2 + side * 1.5, (fy + tip[1]) / 2 - 4, 1.0), tip + (0.6,)], RIME, z=22, mid=2.2)
        for k in range(8):
            t = 0.22 + k * 0.1
            x = fx + (tip[0] - fx) * t + side * 1.5 * math.sin(t * math.pi)
            y = fy + (tip[1] - fy) * t - 4 * math.sin(t * math.pi)
            n = 6.4 * math.sin(min(1, t + 0.12) * math.pi) + 1
            c.limb([(x, y, 0.8), (x + side * n * 0.3, y - n, 0.5)], RIME, z=21, mid=4.0)
            c.limb([(x, y, 0.8), (x + side * n * 0.8, y + n * 0.7, 0.5)], RIME, z=21, mid=3.4)
    # a long soft body with rings on it
    c.limb([(cx, hy + 16, 8.4), (cx, hy + 32, 7.6), (cx, hy + 52 - b, 3.0)], RIME, z=2, mid=3.0, look=both(plates(0.8, 5), fur(1.57, 0.5, 73, long=4)))
    c.ball(cx, hy + 15, 11.5, 10, RIME, z=6, mid=3.4, look=fur(1.57, 1.1, 74, long=6))
    # the ruff, thick as a snowdrift
    for k in range(9):
        a = math.pi * (0.06 + 0.11 * k)
        c.ball(cx + math.cos(a) * 9.6, hy + 7 + math.sin(a) * 4.4, 4.2, 4.6, RIME, z=12, mid=3.9, look=fur(a, 0.9, 75 + k, long=4))
    c.ball(cx, hy, 8.0, 7.2, RIME, z=17, mid=3.5, look=fur(1.57, 0.5, 76, long=3))
    for side in (-1, 1):
        c.ball(cx + side * 5.2, hy + 0.6, 3.5, 4.0, ramp("060c1c", "101e3c", "1e3a68", "3c74ac"), z=24, mid=1.5, gain=2.6, shine=1.2)
    p = c.done(rgba("1a2c48"))
    for i, (x, y) in enumerate(spots):
        if p.get(int(x), int(y))[3]:
            flake(p, x, y, 8 if i % 3 == 1 else 5, W, rgba("5ad0ff"))
    for side in (-1, 1):
        x, y = int(cx + side * 5.2), int(hy)
        p.rect(x - 1, y - 1, 2, 2, W if not act else rgba("5ad0ff"))
        p.set(x + 1, y + 2, rgba("7ad8ff"))
    if act:
        p.ellipse(cx, hy + 6, 2, 1.6, rgba("0e2038"))
    # every scale on it is a snowflake, and it never quite stops losing them
    for i in range(18):
        x = cx - 62 + (i * 47) % 125
        y = hy + 14 + (i * 29 + seq * 7) % 52
        if p.get(int(x), int(y))[3] == 0:
            p.set(int(x), int(y), rgba("e6f6ff", 220))
            if i % 3 == 0:
                for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    p.set(int(x) + dx, int(y) + dy, rgba("bcdef2", 140))
    return p, cx, g


VEIL = ramp("4e485e", "7a7390", "a59fbc", "cdc8e0", "ebe7f8", "ffffff")


def the_hush(pose):
    """A white owl with no beak at all, only a smooth face like a mask. The notes round its head are the ones it took."""
    c = Clay(150, 116)
    cx, g = 75, 108
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    beat = {0: 0.0, 1: 0.14, 2: 0.3, 3: 0.16}.get(pose, 0.55 if act else -0.42)
    hy = 41 - b * 1.6 + (5 if act else 1 if wind else 0)
    mask = ramp("a8a2be", "cfcadf", "e8e5f2", "f8f7fd", "ffffff")
    # a fan of a tail, feathered into nothing
    for k in range(9):
        a = 1.57 + (k - 4) * 0.15
        n = 27 - abs(k - 4) * 1.6
        x = cx - (k - 4) * 1.5
        c.limb([(x, hy + 34, 2.8), (x + math.cos(a) * n * 0.55, hy + 34 + n * 0.55, 3.2), (x + math.cos(a) * n, hy + 34 + n, 1.2)], VEIL, z=-6 - abs(k - 4) * 0.4,
               mid=2.0 + (k % 2) * 0.8, part=600 + k)
    # broad round wings, like a hand held up for quiet
    for side in (-1, 1):
        up = -0.42 + beat * 1.25
        x0, y0 = cx + side * 9, hy + 15
        ex, ey = x0 + side * math.cos(up) * 21, y0 + math.sin(up) * 21
        a2 = up + 0.42
        wx, wy = ex + side * math.cos(a2) * 15, ey + math.sin(a2) * 15
        for row, (long, wide, mid, z) in enumerate(((1.0, 3.2, 2.0, -9), (0.62, 3.0, 2.7, -5), (0.34, 2.8, 3.3, -2))):
            for k in range(11):
                t = k / 10.0
                if t < 0.55:
                    x, y = x0 + (ex - x0) * t / 0.55, y0 + (ey - y0) * t / 0.55
                else:
                    x, y = ex + (wx - ex) * (t - 0.55) / 0.45, ey + (wy - ey) * (t - 0.55) / 0.45
                a = up * (0.35 + 0.65 * t) + 1.5 * (1 - t) ** 0.8 + 0.22 * t
                n = (21 + 11 * math.sin(t * 2.3)) * long
                c.limb([(x, y, wide * 0.8), (x + side * math.cos(a) * n * 0.6, y + math.sin(a) * n * 0.6, wide), (x + side * math.cos(a) * n, y + math.sin(a) * n, wide * 0.45)], VEIL,
                       z=z + t * 1.6, mid=mid + (k % 2) * 0.55, part=700 + (side > 0) * 100 + row * 20 + k)
        c.limb([(x0, y0, 4.8), (ex, ey, 3.2), (wx, wy, 1.8)], VEIL, z=0, mid=3.2, part=690 + side, look=fur(1.2, 0.8, 75, long=5))
    # soft all the way down: nothing on it could rustle
    down = VEIL[1:] + [rgba("ffffff")]
    c.ball(cx, hy + 25, 14.5, 18, down, z=2, mid=2.4, look=both(scales(0.5, 5, 5, 71), rough(0.3, 5, 72)))
    c.ball(cx, hy + 12, 14.5, 10, down, z=5, mid=2.6, look=fur(1.57, 0.6, 73, long=6))
    c.ball(cx, hy - 1, 15.5, 13, down, z=8, rz=9, mid=2.6, look=rough(0.25, 4, 74))
    # the mask: two halves that meet in the middle, like a heart, and nothing under them
    for side in (-1, 1):
        c.ball(cx + side * 5.4, hy - 1.6, 7.6, 8.4, VEIL, z=16, rz=4, turn=side * 0.25, mid=1.3, gain=0.8, part=639)
        c.ball(cx + side * 5.2, hy - 1.4, 6.4, 7.2, mask, z=20, rz=3, turn=side * 0.25, mid=3.0, gain=0.9, part=640)
    c.ball(cx, hy + 4.4, 7.4, 7.0, VEIL, z=16, rz=4, mid=1.3, gain=0.8, part=639)
    c.ball(cx, hy + 3.8, 6.2, 6.0, mask, z=20, rz=3, mid=2.9, gain=0.9, part=640)
    for side in (-1, 1):
        x, y = cx + side * 5, hy + 40
        c.limb([(x, y - 4, 3.4), (x + side * 1.2, y + 3, 1.8)], VEIL, z=8, mid=2.4)
        for k in (-1, 0, 1):
            c.limb([(x + side * 1.2, y + 3, 1.0), (x + side * 1.2 + k * 2.4, y + 3 + (6 if act else 3), 0.5)], mask, z=10, mid=1.2)
    p = c.done(rgba("2e2a3e"))
    for side in (-1, 1):
        x, y = int(cx + side * 5 - 0.5), int(hy - 1)
        if act:
            p.ellipse(x + 0.5, y + 0.5, 2.6, 2.8, rgba("2a2438"))
            p.set(x, y, rgba("ffffff"))
        elif pose == 3:
            p.hline(x - 1, x + 2, y + 1, VEIL[1])
        else:
            p.rect(x - 1, y - 1, 3, 3, rgba("2a2438"))
            p.set(x - 1, y - 1, VEIL[2])
            p.set(x + 1, y + 1, VEIL[2])
            p.set(x - 1, y + 1, VEIL[2])
    p.vline(int(cx), int(hy - 5), int(hy + 4), mask[1])
    p.set(int(cx), int(hy + 5), mask[1])
    # notes in a ring, each struck through
    turn = (pose if isinstance(pose, int) else 1.5) * 0.06
    for k in range(9):
        a = -math.pi * 0.98 + k * math.pi * 0.96 / 8 + turn
        x, y = int(round(cx + math.cos(a) * 30)), int(round(hy + 2 + math.sin(a) * 25))
        p.vline(x + 1, y - 5, y, VEIL[4])
        p.rect(x - 1, y - 1, 3, 2, VEIL[4])
        if k % 2:
            p.set(x + 2, y - 5, VEIL[4])
            p.set(x + 3, y - 4, VEIL[4])
        for q in range(-2, 3):
            p.set(x + q, y - 2 - q, P.RED[3])
    return p, cx, g


DREAD = ramp("07050d", "110d1c", "1f182e", "332847", "4d3e68", "75639a")


def wolf_at_three(pose):
    """Every worry at once. In the fight it wears your shape; this is what it looks like when nobody looks."""
    c = Clay(88, 100)
    cx, g = 44, 93
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    hy = 26 - b + (6 if act else 3 if wind else 0)
    hx = cx + (5 if act else 0)
    c.cloth([(hy + 12, cx - 13, cx + 13), (hy + 30, cx - 13, cx + 13), (hy + 48, cx - 17, cx + 17), (g, cx - 25 - b, cx + 25 + b)], DREAD, folds=7, deep=1.0, sway=0.6 + b * 0.5, mid=2.0,
            hem=ragged(27, 16, 3))
    c.ball(cx, hy + 18, 17, 12, DREAD, z=3, mid=2.4, look=fur(1.3, 1.1, 81))
    for side in (-1, 1):
        # arms too long for it
        if act:
            el, ha = (cx + side * 27, hy + 20), (cx + side * 21 + 6, hy + 45)
        elif wind:
            el, ha = (cx + side * 27, hy + 14), (cx + side * 30, hy - 5)
        else:
            el, ha = (cx + side * 22, hy + 33 + b), (cx + side * 17, hy + 52 + b)
        c.limb([(cx + side * 14, hy + 15, 5.4), el + (3.8,), ha + (3.4,)], DREAD, z=10, mid=2.5, look=fur(1.3, 0.9, 82))
        for k in range(4):
            a = math.atan2(ha[1] - el[1], ha[0] - el[0]) + (k - 1.5) * 0.3
            c.limb([(ha[0] + math.cos(a) * 1.5, ha[1] + math.sin(a) * 1.5, 1.2), (ha[0] + math.cos(a) * 9, ha[1] + math.sin(a) * 9, 0.5)], DREAD, z=14, mid=4.2)
    # a ruff, and the long head hung low between the shoulders
    for k in range(9):
        t = k / 8.0 - 0.5
        spike(c, cx + t * 30, hy + 12 + abs(t) * 6, t * 15, -9 - (k % 2) * 4, 3.2, DREAD, z=9, mid=2.2 + (k % 2) * 0.7)
    for side in (-1, 1):
        spike(c, hx + side * 6.5, hy - 4, side * 4 - (2 if act else 0), -14 + (3 if act else 0), 3.4, DREAD, z=14, mid=2.9)
        spike(c, hx + side * 6.5, hy - 4, side * 3 - (2 if act else 0), -9 + (3 if act else 0), 1.6, DREAD, z=17, mid=1.0)
    c.ball(hx, hy, 10, 9, DREAD, z=16, mid=2.7, look=fur(1.4, 0.7, 83))
    jaw = 7 if act else 3 if wind else 0.5
    c.limb([(hx, hy + 7, 4.4), (hx, hy + 11 + jaw, 3.0)], DREAD, z=17, mid=1.9)
    c.limb([(hx, hy + 2, 5.8), (hx, hy + 9, 4.0)], DREAD, z=22, mid=3.0)
    p = c.done(rgba("5a4a80"))
    if jaw > 2:
        for yy in range(int(hy + 12), int(hy + 12 + jaw)):
            p.hline(int(hx - 3), int(hx + 2), yy, rgba("3a0c1c"))
        for dx in (-3, -1, 1):
            p.vline(int(hx + dx), int(hy + 12), int(hy + 13), W)
            p.set(int(hx + dx), int(hy + 11 + jaw), rgba("d8d0ea"))
    else:
        for dx in (-3, 2):
            p.vline(int(hx + dx), int(hy + 12), int(hy + 14), rgba("e8e2f4"))
    p.rect(int(hx - 1), int(hy + 8), 3, 2, DREAD[0])
    for side in (-1, 1):
        x = int(hx + side * 5 - 1)
        p.hline(x - (side < 0), x + 1 + (side > 0), int(hy - 1), rgba("ff4a3a"))
        p.hline(x, x + 1, int(hy), rgba("ffb0a0"))
        p.set(x - side * 2, int(hy + 1), rgba("7a1c2a"))
    # it smokes at the edges, and there are more eyes in the dark of it
    seq = pose if isinstance(pose, int) else 2
    for i in range(18):
        x = cx - 27 + (i * 31) % 55
        y = g - 2 - (i * 17 + seq * 5) % 30
        if p.get(int(x), int(y))[3] == 0:
            p.set(int(x), int(y), rgba("4d3e68", 200))
            p.set(int(x), int(y) - 1, rgba("332847", 150))
    for i, (dx, dy) in enumerate(((-9, 40), (7, 47), (-3, 55), (12, 60), (-15, 58))):
        if i % 4 != seq:
            p.set(int(cx + dx), int(hy + dy), rgba("ff4a3a", 210))
            p.set(int(cx + dx + 2), int(hy + dy), rgba("ff4a3a", 210))
    return p, cx, g


OLDGOLD = ramp("4a2f12", "7a5218", "b07c24", "dca93a", "f6d572", "fff2be")
SKIN = ramp("8a5a44", "b8866a", "e0b494", "f6d6b8", "ffeedd")
BEARD = ramp("8d8aa0", "b9b6ca", "dedcea", "f6f5fc", "ffffff")


def vigil(pose):
    """The last Lamplighter. He has kept his light for so long that he forgot what it was for."""
    c = Clay(96, 108)
    cx, g = 44, 101
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    hy = 38 - b + (2 if act else 0)
    lean = 3 if act else -1 if wind else 0
    c.cloth([(hy + 9, cx - 8 + lean, cx + 8 + lean), (hy + 26, cx - 11 + lean * 0.4, cx + 11 + lean * 0.4), (hy + 44, cx - 15, cx + 15), (g, cx - 21 - b * 0.5, cx + 21 + b * 0.5)], OLDGOLD, folds=7,
            deep=0.9, sway=0.3 + b * 0.3, mid=2.5, hem=ragged(33, 2.5, 4), look=lambda x, y: np.where(np.floor(y) == g - 6, 1.6, 0) + np.where(np.floor(y) == g - 5, -1.2, 0))
    # a wide collar with suns on it
    c.cloth([(hy + 6, cx - 6 + lean, cx + 6 + lean), (hy + 12, cx - 14 + lean, cx + 14 + lean), (hy + 21, cx - 17 + lean * 0.7, cx + 17 + lean * 0.7)], OLDGOLD, z=7, mid=3.2, folds=3, deep=0.4,
            hem=lambda x: 1.6 * np.abs(np.sin(x * 0.55)))
    # the staff and its lamp
    if wind:
        top, foot = (cx + 21, hy - 25), (cx + 20, g - 14)
    elif act:
        top, foot = (cx + 31, hy + 2), (cx + 7, g - 1)
    else:
        top, foot = (cx + 23, hy - 17 - b * 0.5), (cx + 21, g)
    c.limb([top + (1.5,), foot + (1.3,)], P.WOOD, z=14, mid=2.6)
    lx, ly = top
    c.limb([(lx - 5, ly - 1, 1.2), (lx, ly - 6, 1.4), (lx + 5, ly - 1, 1.2)], OLDGOLD, z=17, mid=3.4)
    c.limb([(lx - 5, ly + 10, 1.4), (lx + 5, ly + 10, 1.4)], OLDGOLD, z=17, mid=2.6)
    c.ball(lx, ly + 4, 5.8, 6.4, ramp("d07a1a", "f6b93b", "ffe07a", "fff6d2", "ffffff"), z=16, mid=2.8, gain=1.2)
    for dx in (-5.4, 5.4):
        c.limb([(lx + dx, ly - 1, 0.8), (lx + dx, ly + 10, 0.8)], OLDGOLD, z=22, mid=3.2)
    mid = ((top[0] + foot[0]) / 2, (top[1] + foot[1]) / 2)
    t = 0.42 if not act else 0.5
    ha = (top[0] + (foot[0] - top[0]) * t, top[1] + (foot[1] - top[1]) * t)
    el = joint(cx + 12 + lean, hy + 15, ha[0], ha[1], 12, 12, 0.6)
    c.limb([(cx + 12 + lean, hy + 14, 4.8), el + (5.2,), (ha[0] - 2, ha[1], 4.4)], OLDGOLD, z=18, mid=2.8)
    c.ball(ha[0], ha[1], 2.7, 2.6, SKIN, z=26, mid=2.8)
    # the other hand: blessing, or barring the way
    h2 = (cx - 22, hy + 4) if act else (cx - 19, hy - 1) if wind else (cx - 12, hy + 31 + b * 0.5)
    e2 = joint(cx - 12 + lean, hy + 15, h2[0], h2[1], 12, 11, 0.8 if (act or wind) else -0.8)
    c.limb([(cx - 12 + lean, hy + 14, 4.8), e2 + (5.4,), (h2[0], h2[1] + 1, 4.4)], OLDGOLD, z=18, mid=3.0)
    c.ball(h2[0], h2[1] - 0.5, 2.7, 2.6, SKIN, z=26, mid=3.0)
    # head, brows, and a beard down to the belt
    hx = cx + lean * 1.2
    c.ball(hx, hy, 7.4, 8.4, SKIN, z=14, mid=2.9)
    c.limb([(hx, hy + 5, 6.2), (hx - 0.5, hy + 15, 6.0), (hx - 1 - b * 0.4, hy + 26, 3.4), (hx - 1.5 - b * 0.6, hy + 33, 0.8)], BEARD, z=19, mid=2.9, look=fur(1.5, 1.3, 91, long=9))
    for side in (-1, 1):
        c.limb([(hx + side * 1, hy + 4.2, 1.8), (hx + side * 5.4, hy + 7.4, 1.0)], BEARD, z=27, mid=3.6)
        c.limb([(hx + side * 6.6, hy - 2, 2.2), (hx + side * 8, hy + 6, 2.0)], BEARD, z=17, mid=2.6)
        c.limb([(hx + side * 1.6, hy - 2.6, 1.0), (hx + side * 5.4, hy - 3.2, 0.9)], BEARD, z=24, mid=3.6)
    c.ball(hx, hy + 1.8, 1.7, 2.2, SKIN, z=26, mid=3.2)
    # the hat of his guild
    c.limb([(hx - 9, hy - 5.5, 1.5), (hx + 9, hy - 5.5, 1.5)], OLDGOLD, z=24, mid=2.6)
    c.cloth([(hy - 17 - b * 0.2, hx - 3.4, hx + 3.4), (hy - 11, hx - 5, hx + 5), (hy - 6, hx - 7, hx + 7)], OLDGOLD, z=20, mid=2.9)
    p = c.done()
    for side in (-1, 1):
        x = int(hx + side * 3.2 - 0.5)
        if act or wind:
            p.hline(x - 1, x + 1, int(hy), P.LANTERN[4])
            p.set(x, int(hy), W)
        else:
            p.hline(x - 1, x + 1, int(hy), SKIN[0])
            p.set(x, int(hy), INK)
    # a flame in the glass, small lights going round him
    fl = (pose if isinstance(pose, int) else 1) % 2
    p.set(int(lx), int(ly + 7), P.LANTERN[2])
    p.set(int(lx), int(ly + 6), P.LANTERN[3])
    p.set(int(lx) + fl, int(ly + 2), W)
    for i in range(9):
        a = i * 2 * math.pi / 9 + (pose if isinstance(pose, int) else 1.5) * 0.17
        x, y = int(cx + math.cos(a) * 33), int(hy + 14 + math.sin(a) * 31)
        if p.get(x, y)[3] and i % 2:
            continue
        p.set(x, y, P.LANTERN[5])
        for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            p.set(x + dx, y + dy, rgba("ffd36a", 150))
    return p, cx, g


DEADWOOD = ramp("1c161c", "32282c", "4d3f3e", "6d5b54", "91806f", "b8a990")
FUNGUS = ramp("3a5a2a", "6a9a3a", "a8d850", "e0ff9a")


def hollowbark(pose):
    """The rot in the roots. It was the oldest tree in the wood, and it was hollow long before anybody asked."""
    c = Clay(124, 112)
    cx, g = 62, 105
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    sway = {0: -0.6, 1: 0.2, 2: 1.0, 3: 0.2}.get(pose, 5 if act else -4 if wind else 0)
    bark = both(fur(1.45, 1.2, 101, long=11, wide=2.2), rough(0.5, 5, 102))
    top = g - 66
    # roots reaching over the ground
    for (x1, y1, r, z) in ((-38, -3, 3.4, 6), (-27, 1, 3.6, 12), (-13, 3, 3.4, 16), (14, 3, 3.6, 16), (29, 1, 3.4, 11), (40, -4, 3.2, 5)):
        c.limb([(cx + x1 * 0.28, g - 16, 6), (cx + x1 * 0.66, g - 7 + y1 * 0.3, r + 1), (cx + x1 * 0.9, g + y1 * 0.6, r - 0.6), (cx + x1 * 1.12, g + y1, 0.8)], DEADWOOD, z=z, mid=2.7, look=bark)
    # the crown: bare branches, the lower two are arms
    lift = -9 if wind else 10 if act else -b
    for side in (-1, 1):
        ex, ey = cx + side * 30 + sway * 0.6, top + 14 + lift * 0.6
        hx, hy = cx + side * (43 if not act else 36) + sway, top + (2 if not act else 34) + lift
        c.limb([(cx + side * 9 + sway * 0.4, top + 22, 6.4), (ex, ey, 4.0), (hx, hy, 2.4)], DEADWOOD, z=4, mid=2.9, look=bark)
        for k in range(4):
            a = (-1.57 if not act else 1.3) + (k - 1.5) * 0.45 + side * 0.25
            c.limb([(hx, hy, 1.9), (hx + math.cos(a) * 7, hy + math.sin(a) * 7, 1.2), (hx + math.cos(a + 0.35 * side) * 12, hy + math.sin(a + 0.35 * side) * 12, 0.55)], DEADWOOD, z=5, mid=3.2)
    for (dx, dy, x2, y2, r) in ((-7, 4, -17, -17, 4.6), (6, 2, 14, -21, 4.4), (0, 0, -2, -25, 3.8)):
        x, y = cx + x2 + sway, top + y2
        c.limb([(cx + dx + sway * 0.5, top + dy + 8, r + 1.4), ((cx + dx + x) / 2 + sway * 0.2, (top + dy + y) / 2, r * 0.72), (x, y, 1.7)], DEADWOOD, z=1, mid=2.8, look=bark)
        for (a, n) in ((-2.3, 11), (-1.0, 12), (-1.7, 9)):
            c.limb([(x, y, 1.5), (x + math.cos(a) * n * 0.6, y + math.sin(a) * n * 0.6, 1.0), (x + math.cos(a + 0.4) * n, y + math.sin(a + 0.4) * n, 0.55)], DEADWOOD, z=1, mid=3.0)
    # the trunk
    c.limb([(cx + sway * 0.6, top + 6, 13), (cx + sway * 0.3, top + 26, 15), (cx, g - 22, 17), (cx, g - 15, 18)], DEADWOOD, z=2, mid=2.8, gain=2.6, look=bark)
    # a brow of torn bark, and the hollow under it
    fx, fy = cx + sway * 0.45, top + 24
    for side in (-1, 1):
        c.limb([(fx + side * 12, fy - 7, 2.3), (fx + side * 3, fy - 2.5, 2.8)], DEADWOOD, z=20, mid=3.7, look=bark)
    p_dark = [rgba("0a0c0a"), rgba("16240f"), rgba("2c4a18")]
    gape = 12 if act else 5 if wind else 7.5 + b
    c.ball(fx, fy + 17, 7.5 + (2 if act else 0), gape, p_dark, z=19, rz=2, mid=0.7, gain=0.5)
    for side in (-1, 1):
        c.ball(fx + side * 7.2, fy + 1.5, 3.7, 4.4, p_dark, z=19, rz=2, mid=0.5, gain=0.4)
    # shelves of fungus and moss at the foot
    for (dx, dy, w) in ((15, 20, 5.5), (16.5, 27, 4.4), (-16, 31, 5), (-14, 12, 3.6), (13, 34, 3.8)):
        c.ball(cx + dx + sway * 0.2, top + dy + 8, w, 1.9, FUNGUS, z=17, rz=2, mid=1.8)
    p = c.done()
    hot = act or wind
    for side in (-1, 1):
        x, y = int(fx + side * 7.2 - 1), int(fy + 1)
        p.rect(x, y, 3 if hot else 2, 3 if hot else 2, FUNGUS[2])
        p.set(x, y, FUNGUS[3])
        p.set(x + 1, y + 1, W if hot else FUNGUS[3])
    for k in range(-2, 3):
        # splinters for teeth
        x = int(fx + k * 3)
        y0, y1 = int(fy + 17 - gape * math.sqrt(1 - (k / 3.2) ** 2)), int(fy + 17 + gape * math.sqrt(1 - (k / 3.2) ** 2))
        for q in range(3 if k % 2 else 2):
            p.set(x, y0 + q, DEADWOOD[5 - q])
            if k % 2:
                p.set(x + 1, y1 - q, DEADWOOD[4])
    for i in range(10):
        p.set(int(fx - 5 + (i * 7) % 11), int(fy + 14 + (i * 5) % 8), FUNGUS[1] if i % 2 else FUNGUS[0])
    # the last leaves, and spores
    seq = pose if isinstance(pose, int) else 2
    for i, (dx, dy) in enumerate(((-24, -24), (-12, -33), (4, -36), (22, -30), (-41, -10), (40, -8), (11, -24))):
        x, y = int(cx + dx + sway), int(top + dy)
        p.rect(x, y, 2, 2, rgba("a8683a"))
        p.set(x, y, rgba("d89a4c"))
    for i in range(9):
        x, y = cx - 34 + (i * 29) % 69, top + 12 + (i * 23 - seq * 4) % 46
        if p.get(int(x), int(y))[3] == 0:
            p.set(int(x), int(y), FUNGUS[2])
    return p, cx, g


ENAMEL = ramp("241640", "3a2562", "583a8c", "7d5cb6", "ac90dc")
FACE = ramp("a08c68", "c9b48a", "e6d6b0", "f8efd6", "fffdf2")


def unwound(pose):
    """What time forgot. Its hands still go round, but not together, and not always forward."""
    c = Clay(108, 104)
    cx, cy, g = 54, 46, 97
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    cy -= b * 1.2
    seq = pose if isinstance(pose, int) else 5 if act else 4
    # springs that came out and stayed out: two are legs, two are arms
    def spring(x0, y0, x1, y1, turns, wide, z, r=1.2):
        pts = []
        n = turns * 8
        nx, ny = -(y1 - y0), x1 - x0
        d = math.hypot(nx, ny)
        nx, ny = nx / d, ny / d
        for k in range(n + 1):
            t = k / n
            a = t * turns * 2 * math.pi
            w = wide * (1 - 0.35 * t)
            pts.append((x0 + (x1 - x0) * t + nx * math.sin(a) * w, y0 + (y1 - y0) * t + ny * math.sin(a) * w, r, math.cos(a) * 2.5))
        c.limb(pts, STEEL, z=z, mid=3.2, gain=2.6)
    for side in (-1, 1):
        spring(cx + side * 13, cy + 25, cx + side * (18 + (4 if act else 0)), g - 3, 4, 5.2, -4)
        c.ball(cx + side * (18 + (4 if act else 0)), g - 2, 5.4, 2.8, P.GOLD, z=2, mid=2.6)
        if act:
            hx, hy = cx + side * 45, cy + 8
        elif wind:
            hx, hy = cx + side * 38, cy - 24
        else:
            hx, hy = cx + side * 41, cy + 22 + b * 1.5
        spring(cx + side * 25, cy + 4, hx, hy, 3, 4.4, -3, 1.1)
        # each arm ends in a watch key
        a = math.atan2(hy - cy - 4, hx - cx - side * 25)
        c.limb([(hx, hy, 1.6), (hx + math.cos(a) * 5, hy + math.sin(a) * 5, 1.5)], P.GOLD, z=2, mid=2.8)
        for q in (-1, 1):
            c.ball(hx + math.cos(a) * 7 - math.sin(a) * q * 3, hy + math.sin(a) * 7 + math.cos(a) * q * 3, 2.6, 2.6, P.GOLD, z=2, mid=2.9)
    # the crown and its ring
    for k in range(12):
        a = k * math.pi / 6
        c.ball(cx + math.cos(a) * 6.5, cy - 38 + math.sin(a) * 6, 1.7, 1.7, P.GOLD, z=-3, mid=2.8, part=610)
    c.slab([(cx - 5, cy - 33), (cx + 5, cy - 33), (cx + 4, cy - 26), (cx - 4, cy - 26)], P.GOLD, z=4, mid=2.8, across=1.6, bevel=0.5, look=lambda x, y: np.where(np.floor(x) % 2 == 0, -0.5, 0.2))
    # the case, the rim and the dial
    c.ball(cx, cy, 30, 29.5, ENAMEL, z=0, rz=9, mid=2.5, gain=2.4)
    c.ball(cx, cy, 25.6, 25.2, P.GOLD, z=8, rz=3, mid=2.7, gain=2.6)
    c.ball(cx, cy, 22.6, 22.2, FACE, z=11, rz=2, mid=2.9, gain=1.2, look=rough(0.25, 6, 111))
    # where the enamel broke off you can see the works
    c.slab([(cx + 3, cy + 5), (cx + 15, cy + 3), (cx + 17, cy + 10), (cx + 8, cy + 19), (cx - 2, cy + 20), (cx - 4, cy + 11)], ramp("120a1e", "24163a"), z=14, mid=0.6)
    for (dx, dy, r, k) in ((9, 9, 4.6, 0), (2, 14.5, 3.8, 1)):
        c.ball(cx + dx, cy + dy, r, r, P.GOLD, z=16 + k, rz=1.5, mid=2.2 + k * 0.4, look=lambda x, y, dx=dx, dy=dy, r=r: np.where((np.hypot(x - cx - dx, y - cy - dy) > r - 1.2) & (np.sin((np.arctan2(y - cy - dy, x - cx - dx) + seq * 0.35) * 8) > 0), -1.6, 0) + np.where(np.hypot(x - cx - dx, y - cy - dy) < 1.2, -1.8, 0))
    p = c.done()
    for i in range(12):
        a = i * math.pi / 6 - math.pi / 2
        for r in ((17, 18, 19) if i % 3 == 0 else (18, 19)):
            x, y = int(round(cx - 0.5 + math.cos(a) * r)), int(round(cy - 0.5 + math.sin(a) * r))
            if p.get(x, y)[0] > 120:
                p.set(x, y, INK)
    # a face in the face
    for side in (-1, 1):
        x, y = int(cx + side * 8 - 1), int(cy - 6)
        p.rect(x - 1, y - 1, 4, 4, rgba("123a40"))
        p.rect(x, y, 2, 2, P.TEAL[4] if not act else P.TEAL[5])
        p.set(x, y, W)
    for (dx, dy) in ((-8, 6), (-7, 7), (-6, 7), (-5, 6), (-4, 6)):
        p.set(int(cx + dx), int(cy + dy), INK)
    for (rate, n, col, wide) in ((0.9, 12, INK, 1), (-0.55, 17, INK, 0), (1.7, 19, P.RED[3], 0)):
        a = seq * rate + n
        x1, y1 = cx - 0.5 + math.cos(a) * n, cy - 0.5 + math.sin(a) * n
        p.line(cx - 0.5, cy - 0.5, x1, y1, col)
        if wide:
            p.line(cx + 0.5, cy - 0.5, x1, y1, col)
        p.line(cx - 0.5, cy - 0.5, cx - 0.5 - math.cos(a) * 4, cy - 0.5 - math.sin(a) * 4, col)
    p.ellipse(cx, cy, 2, 2, P.GOLD[2])
    p.set(int(cx) - 1, int(cy) - 1, P.GOLD[4])
    # a crack across the glass, and numbers that got away
    for (x, y) in ((-16, -13), (-15, -12), (-14, -12), (-13, -11), (-12, -11), (-12, -10), (-11, -9), (-13, -14), (-12, -15), (-11, -16)):
        p.set(int(cx + x), int(cy + y), rgba("ffffff", 230))
    for i in range(6):
        a = i * 1.05 + seq * 0.13
        x, y = int(cx + math.cos(a) * 41), int(cy + math.sin(a) * 37)
        if p.get(x, y)[3] == 0:
            p.vline(x, y - 2, y + 1, ENAMEL[4])
            if i % 2:
                p.vline(x + 2, y - 2, y + 1, ENAMEL[4])
    return p, cx, g


GATESTONE = ramp("26222e", "3d3746", "5a5262", "7c7484", "a39aaa", "ccc5d0")
GATEIRON = ramp("0e0c14", "1f1b28", "353040", "504a5e", "77708a")


def old_hinge(pose):
    """The gate of the first hour. It has been shut for so long that it has opinions about it."""
    c = Clay(104, 100)
    cx, g = 52, 94
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    seq = pose if isinstance(pose, int) else 2
    spring_y = g - 48
    def inside(x, y, r):
        return np.where(y > spring_y, np.abs(x - cx) <= r, np.hypot(x - cx, y - spring_y) <= r)
    # the dark behind it
    c._lay(inside(c.x, c.y, 27.5) & (c.y > spring_y - 27) & (c.y <= g - 1), np.full_like(c.x, -20.0), np.full_like(c.x, 0.3), [rgba("07050c"), rgba("0f0b18")], None, None)
    # an arch of great wedge stones, courses down the sides
    def stones(x, y):
        up = y <= spring_y
        a = np.arctan2(y - spring_y, x - cx)
        wedge = np.floor(a / 0.31)
        d_arch = np.abs(a / 0.31 - np.round(a / 0.31)) * 0.31 * 32 < 0.8
        row = np.floor((y - spring_y) / 9)
        d_row = (np.floor(y - spring_y) % 9 == 0)
        ring = np.abs(np.hypot(x - cx, y - spring_y) - 33) < 0.7
        ident = np.where(up, wedge * 3, row * 5 + (x > cx) * 2)
        k = (hashes(ident, ident * 0 + 1, 121) - 0.5) * 0.9 + (noise(x, y, 3.5, 122) - 0.5) * 0.8
        k = k + np.where(up, np.where(d_arch | ring, -1.7, 0), np.where(d_row, -1.7, 0))
        k = k + np.where(~up & (np.floor(y - spring_y) % 9 == 1), 0.6, 0)
        return k + np.where(x < cx, 0.35, -0.45)
    yy, xx = c.y, c.x
    hull = np.where(yy > spring_y, np.abs(xx - cx) <= 38, np.hypot(xx - cx, yy - spring_y) <= 38) & ~inside(xx, yy, 27) & (yy <= g)
    c._lay(hull, np.full_like(xx, 4.0), np.full_like(xx, 2.7), GATESTONE, stones, None)
    c.slab([(cx - 7, spring_y - 41), (cx + 7, spring_y - 41), (cx + 5, spring_y - 25), (cx - 5, spring_y - 25)], GATESTONE, z=8, mid=3.4, across=1.1, bevel=0.8)
    for side in (-1, 1):
        c.slab([(cx + side * 32.5 - 8, g - 7), (cx + side * 32.5 + 8, g - 7), (cx + side * 32.5 + 9, g + 1), (cx + side * 32.5 - 9, g + 1)], GATESTONE, z=8, mid=3.0 - side * 0.3, across=0.8, bevel=0.8)
    # the two leaves: bars, bands and curls. They shake, and then they fly open
    gap = 15 if act else 2.5 if wind else 0.4 + b * 0.8
    for side in (-1, 1):
        width = 26.5 - gap
        for k in range(6):
            x = cx + side * (gap + 1.6 + k * width / 5.6)
            r = abs(x - cx)
            y0 = spring_y - math.sqrt(max(0, 25.5 ** 2 - r * r)) + 1
            c.limb([(x, y0, 1.25), (x, g - 2, 1.25)], GATEIRON, z=6, mid=2.8 - side * 0.3, part=620 + k + (side > 0) * 10)
        for y in (spring_y + 2, spring_y + 24, g - 5):
            c.limb([(cx + side * (gap + 0.8), y, 1.7), (cx + side * 26, y, 1.7)], GATEIRON, z=9, mid=3.0, part=640 + side)
        for k in range(2):
            # scrolls
            x, y = cx + side * (gap + width * (0.3 + 0.42 * k)), spring_y + 13
            c.limb([(x + math.cos(t * 0.8) * (5.2 - t * 0.55), y + math.sin(t * 0.8) * (6.4 - t * 0.7), 0.95) for t in range(9)], GATEIRON, z=8, mid=3.5, part=650 + k + side * 4)
        # hinges as big as a head
        for y in (spring_y + 2, g - 14):
            c.limb([(cx + side * 28, y, 3.2), (cx + side * 17, y, 1.4)], GATEIRON, z=16, mid=3.4, shine=0.6)
            c.ball(cx + side * 28, y, 4.4, 4.4, GATEIRON, z=17, mid=3.2, shine=0.6)
    if not act:
        # the lock, which is its face
        c.slab([(cx - 7.5, spring_y + 14), (cx + 7.5, spring_y + 14), (cx + 7.5, spring_y + 28), (cx, spring_y + 33), (cx - 7.5, spring_y + 28)], P.GOLD, z=22, mid=2.7, across=1.7, bevel=0.7)
    p = c.done()
    lx, ly = int(cx), int(spring_y + 20)
    if not act:
        p.ellipse(cx, ly, 2.6, 2.6, INK)
        p.rect(lx - 1, ly + 1, 3, 6, INK)
        p.rect(lx - 2, ly + 5, 5, 2, INK)
        if wind:
            p.set(lx, ly, P.LANTERN[5])
            p.set(lx - 1, ly, P.LANTERN[4])
        p.set(lx - 6, ly - 4, P.GOLD[4])
        p.set(lx + 5, ly - 4, P.GOLD[1])
    # who looks out between the bars
    eyes = [(-6, 9)] if act else [(-15, -3), (13, 4)]
    for i, (dx, dy) in enumerate(eyes):
        if act:
            for side in (-1, 1):
                x, y = int(cx + side * 6.5 - 2), int(spring_y + 6)
                p.ellipse(x + 2, y + 2, 4.4, 3.4, P.LANTERN[3])
                p.ellipse(x + 2, y + 2, 3.4, 2.4, P.LANTERN[5])
                p.rect(x + 1, y, 2, 4, INK)
            for k in range(15):
                yy2 = int(spring_y + 20 + (3 if k % 2 else 0) + abs(k - 7) * -0.6)
                p.set(int(cx - 7 + k), yy2, P.LANTERN[4])
                p.set(int(cx - 7 + k), yy2 + 1, P.LANTERN[2])
        elif i != seq % 3:
            x, y = int(cx + dx), int(spring_y + dy)
            for q in (0, 5):
                if p.get(x + q, y)[:3] in ((7, 5, 12), (15, 11, 24), (11, 8, 18)):
                    p.set(x + q, y, P.LANTERN[4])
                    p.set(x + q + 1, y, P.LANTERN[3])
    # moss and ivy: nobody came through for a while
    for i in range(26):
        x = int(cx - 38 + (i * 37) % 77)
        y = int(g - 2 - (i * 13) % 9)
        if p.get(x, y)[3] and p.get(x, y)[2] > 60:
            p.set(x, y, WEED[3] if i % 2 else WEED[2])
    for k in range(17):
        x, y = int(cx + 34 - math.sin(k * 0.7) * 2), int(g - 8 - k * 2)
        p.set(x, y, WEED[2])
        p.set(x + (1 if k % 2 else -1), y, WEED[4] if k % 3 else WEED[3])
    # it is numbered: the first
    p.vline(lx - 1, int(spring_y - 37), int(spring_y - 30), P.GOLD[3])
    p.vline(lx, int(spring_y - 37), int(spring_y - 30), P.GOLD[1])
    p.hline(lx - 3, lx + 2, int(spring_y - 38), P.GOLD[3])
    p.hline(lx - 3, lx + 2, int(spring_y - 29), P.GOLD[2])
    return p, cx, g


GINGHAM = ramp("6a4a58", "a8848c", "d8bcbc", "f4e6e0", "ffffff")
CHERRY = ramp("4a1020", "7c1c2c", "b03038", "d8545a", "f08a86")


def gobbler(pose):
    """It lives under the table. It came with the cloth on."""
    c = Clay(112, 94)
    cx, g = 56, 88
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    tilt = step(pose)[0] * 2 if pose in STRIDE else 0
    hop = (0, 2, 0, 2)[STRIDE.index(pose)] if pose in STRIDE else 0
    top = g - 62 - b * 1.4 - hop + (7 if wind else -3 if act else 0)
    foot = g - hop * 0.4
    squash = 3 if wind else -2 if act else b
    # what little you see of its feet
    for side in (-1, 1):
        up = step(pose, 0.0 if side < 0 else 0.5)[1] * 4
        for k in (-1, 0, 1):
            c.limb([(cx + side * 13 + k * 3.4, g - 3 - up, 2.6), (cx + side * 14 + k * 4.4, g - up, 1.8)], ramp("3a2a4a", "5c4470", "8a6a9c", "b898c4"), z=-2, mid=2.0)
    # the cloth: squares that bend with it
    def check(x, y):
        t = (y - top) / (foot - top)
        u = (x - cx) / (12 + 21 * t)
        a = np.floor(u * 4.6 + 100) % 2
        v = np.floor((y - top) / 7.0 + np.abs(u) * 0.8) % 2
        return a, v
    rows = [(top, cx - 11 - squash * 0.5 + tilt, cx + 11 + squash * 0.5 + tilt), (top + 7, cx - 19 - squash + tilt, cx + 19 + squash + tilt),
            (top + 26, cx - 24 - squash + tilt * 0.5, cx + 24 + squash + tilt * 0.5), (foot - 5, cx - 34 - squash, cx + 34 + squash)]
    c.cloth(rows, GINGHAM, mid=2.9, gain=2.2, folds=9, deep=0.7, sway=0.3, hem=lambda x: 3.5 * np.abs(np.sin((x - cx) * 0.16 + b * 0.3)))
    body = c.parts
    k0 = c.k.copy()
    on = c.part == body
    a, v = check(c.x, c.y)
    c.ramps.append(CHERRY)
    red = len(c.ramps) - 1
    both_ = on & (a == 1) & (v == 1)
    one = on & (a != v)
    c.mat[both_] = red
    c.k[both_] = k0[both_] - 0.7
    c.ramps.append(ramp("7a3040", "b06068", "dc9a9a", "f4c4c0", "ffe0da"))
    c.mat[one] = len(c.ramps) - 1
    # something round is on its head: a plate, and a candle stuck to it
    c.ball(cx + tilt, top - 0.5, 12.5, 3.4, ramp("6a7aa0", "a8b8d8", "dce6f6", "ffffff"), z=9, rz=2, mid=2.2)
    c.limb([(cx - 2 + tilt, top - 9, 2.2), (cx - 2 + tilt, top - 1, 2.4)], ramp("b8a070", "e6d6a8", "fff6da"), z=12, mid=1.4)
    # hands made of shadow with the good silver
    for side in (-1, 1):
        if wind:
            hx, hy, a2 = cx + side * 34, top + 6, -1.57 + side * 0.35
        elif act:
            hx, hy, a2 = cx + side * 25, top + 38, 1.57 - side * 0.7
        else:
            hx, hy, a2 = cx + side * 34, top + 30 - b * 1.5 + tilt * side, -1.57 + side * 0.18
        c.limb([(cx + side * 20, top + 22, 3.6), (cx + side * 30, top + 27 if not wind else top + 17, 3.0), (hx, hy, 2.8)], ramp("3a2a4a", "5c4470", "8a6a9c", "b898c4"), z=14, mid=1.7)
        ca, sa = math.cos(a2), math.sin(a2)
        x1, y1 = hx + ca * 15, hy + sa * 15
        c.limb([(hx - ca * 6, hy - sa * 6, 1.6), (x1, y1, 1.0)], SILVER, z=20, mid=2.8)
        if side < 0:
            for k in (-1.5, -0.5, 0.5, 1.5):
                c.limb([(x1 - sa * k * 1.0, y1 + ca * k * 1.0, 0.7), (x1 + ca * 3 - sa * k * 1.9, y1 + sa * 3 + ca * k * 1.9, 0.65), (x1 + ca * 9 - sa * k * 1.9, y1 + sa * 9 + ca * k * 1.9, 0.6)], SILVER, z=20, mid=3.2, part=660)
        else:
            c.limb([(x1, y1, 1.4), (x1 + ca * 5, y1 + sa * 5, 2.5), (x1 + ca * 11, y1 + sa * 11, 0.7)], SILVER, z=20, mid=3.3)
        c.ball(hx, hy, 3.8, 3.4, ramp("3a2a4a", "5c4470", "8a6a9c", "b898c4"), z=24, mid=2.2)
    # a tear in the cloth, full of teeth
    my = top + 34 + (3 if act else 0)
    half, gape = (21, 14) if act else (17, 5) if wind else (18.5, 8 + b)
    mx = cx + tilt * 0.6
    c.ball(mx, my, half + 1.6, gape + 1.6, CHERRY, z=26, rz=2, mid=1.2)
    c.ball(mx, my, half, gape, [rgba("14060e"), rgba("3a0c1c"), rgba("6a1a2c")], z=28, rz=1, mid=0.7, gain=0.5)
    c.ball(mx - 1, my + gape * 0.72, half * 0.5, gape * 0.36, ramp("8a2440", "c84a62", "ee8a94"), z=30, rz=1, mid=1.4)
    p = c.done()
    n = 11
    for row in (-1, 1):
        for k in range(n):
            t = (k + 0.5) / n * 2 - 1
            x = mx + t * (half - 1)
            y = my + row * gape * math.sqrt(max(0, 1 - t * t))
            ln = (4 if k % 2 else 3) + (1 if act else 0)
            for q in range(ln):
                w = 1 if q > ln - 3 else 2
                for z in range(w):
                    yy = int(round(y - row * (q + (row > 0))))
                    if abs(yy - my) < gape + 1:
                        p.set(int(x) + z, yy, P.BONE[4] if q < ln - 1 else P.BONE[3])
    # eyes where it cut holes for them
    for side in (-1, 1):
        x, y = int(cx + side * 9 - 3 + tilt), int(top + 13 + (2 if act else 0))
        p.ellipse(x + 3, y + 2, 5, 4.2, INK)
        r = 1.5 if not act else 2.2
        p.ellipse(x + 3 + side * 0.5, y + 2, r, r, P.LANTERN[4])
        p.set(int(x + 2 + side * 0.5), y + 1, W)
        p.line(x + 3 - side * -5, y - 4, x + 3 - side * 3, y - 2, CHERRY[0])
    fx, fy = int(cx - 2 + tilt), int(top - 12)
    fl = (pose if isinstance(pose, int) else 1) % 2
    p.vline(fx, fy, fy + 1, P.LANTERN[4])
    p.set(fx, fy - 1, P.LANTERN[5])
    p.set(fx + fl, fy - 2, P.LANTERN[3])
    p.set(fx - 1, fy + 1, P.LANTERN[3])
    p.set(fx + 1, fy, P.LANTERN[3])
    # crumbs
    for i in range(7):
        p.set(int(cx - 24 + (i * 19) % 49), int(g + 1 - i % 2), P.SAND[3])
    return p, cx, g


OWL = ramp("231720", "412a2c", "684636", "926a48", "c0986a", "e8cfa0")
DOWNY = ramp("8a6e54", "c4a67e", "e8d2ac", "f8ecd2", "fffaf0")


def lady_talon(pose):
    """The fifth hour, in a gown of her own feathers. She heard you before you came in."""
    c = Clay(136, 104)
    cx, g = 68, 97
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    hy = 32 - b * 1.3 + (5 if act else -2 if wind else 0)
    # wings: folded like a cloak, half lifted, or spread for the dive
    for side in (-1, 1):
        if act:
            wing(c, (cx + side * 9, hy + 18), -0.15, 40, side, 10, OWL, -8, droop=1.2, mid=2.7, part=700 + (side > 0) * 200)
        elif wind:
            wing(c, (cx + side * 9, hy + 18), -0.95, 36, side, 9, OWL, -8, droop=1.0, mid=2.7, part=700 + (side > 0) * 200)
        else:
            for k in range(8):
                t = k / 7.0
                x0, y0 = cx + side * (11 + 6 * math.sin(t * 2.2)), hy + 16 + t * 14
                c.limb([(x0, y0, 4.2), (cx + side * (22 + b * 0.8 - t * 3), hy + 34 + t * 10, 3.6), (cx + side * (21 - t * 7), hy + 56 + (1 - t) * 6 - k % 2 * 2, 0.9)], OWL, z=8 - k * 0.7,
                       mid=2.3 + (k % 2) * 0.6, look=fur(1.5, 0.6, 131), part=700 + k + (side > 0) * 20)
    # the gown: rows of feathers down to a train
    c.cloth([(hy + 12, cx - 11, cx + 11), (hy + 28, cx - 15, cx + 15), (hy + 46, cx - 14, cx + 14), (g - 1, cx - 21 - b * 0.5, cx + 21 + b * 0.5)], OWL, z=2, mid=2.7, look=scales(1.0, 6, 5, 132),
            hem=lambda x: 2.5 * np.abs(np.sin(x * 0.52)))
    c.cloth([(hy + 13, cx - 7, cx + 7), (hy + 30, cx - 9.5, cx + 9.5), (g - 5, cx - 8, cx + 8)], DOWNY, z=12, mid=2.5, look=both(scales(0.9, 5, 4, 133), lambda x, y: np.where((np.floor(y - hy) % 8 < 2) & (np.floor(x - cx) % 5 < 2), -1.0, 0)),
            hem=lambda x: 2 * np.abs(np.sin(x * 0.7)))
    for side in (-1, 1):
        # talons under the hem
        x, y = cx + side * 6, g - 2
        n = 7 if act else 4
        for k in (-1, 0, 1):
            c.limb([(x + k * 1.6, y - 3, 1.7), (x + k * 3.2, y - 3 + n * 0.8, 1.2), (x + k * 3.6, y - 3 + n, 0.6)], ramp("7a5218", "c08a2c", "ecc25a", "fff0b0"), z=14, mid=1.9)
    # a collar of dark feathers with a brooch
    for k in range(11):
        t = k / 10.0 * 2 - 1
        c.limb([(cx + t * 9, hy + 11, 2.6), (cx + t * 14, hy + 19 - abs(t) * 3, 0.9)], OWL, z=17 - abs(t) * 3, mid=1.6 + (k % 2) * 0.6, part=740 + k)
    c.ball(cx, hy + 16, 2.6, 3.0, ramp("7a1c34", "d14a46", "ff9a84", "ffe0d4"), z=24, mid=1.6, shine=0.6)
    # head: tufts like the horns of a headdress, and a face like two plates
    for side in (-1, 1):
        c.limb([(cx + side * 9, hy - 6, 3.4), (cx + side * 14, hy - 13, 2.4), (cx + side * 17 - (2 if act else 0), hy - 21 + (4 if act else 0), 0.7)], OWL, z=14, mid=2.5, look=fur(1.2, 0.8, 134))
    c.ball(cx, hy, 14, 12.6, OWL, z=14, mid=2.8, look=fur(1.5, 0.8, 135, long=5))
    for side in (-1, 1):
        c.ball(cx + side * 6, hy + 1.5, 7.2, 7.8, DOWNY, z=22, rz=2, mid=2.9, gain=1.3,
               look=lambda x, y, s=side: np.where(np.hypot(x - cx - s * 6, (y - hy - 1.5) * 0.95) > 5.9, -1.5, 0) + np.where(np.sin(np.arctan2(y - hy - 1.5, x - cx - s * 6) * 9) > 0.5, -0.5, 0))
        c.limb([(cx + side * 12.5, hy - 8, 2.2), (cx + side * 1.6, hy - 2.6, 1.8)], OWL, z=27, mid=2.0)
    c.slab([(cx - 2.4, hy + 1), (cx + 2.4, hy + 1), (cx + 1, hy + 9.5), (cx - 0.6, hy + 9.5)], ramp("4a3420", "96703a", "dcb45c"), z=30, mid=1.4, across=1.6)
    p = c.done()
    for side in (-1, 1):
        x, y = cx + side * 6, hy + 1.5
        blink = pose == 3
        if blink:
            p.hline(int(x - 4), int(x + 3), int(y), OWL[1])
            p.hline(int(x - 3), int(x + 2), int(y + 1), OWL[0])
            continue
        p.ellipse(x, y, 4.6, 4.6, INK)
        p.ellipse(x, y, 3.9, 3.9, P.LANTERN[3])
        p.ellipse(x - 0.5, y - 0.5, 3.0, 3.0, P.LANTERN[4])
        r = 1.5 if act else 2.4 if not wind else 2.9
        p.ellipse(x, y, r, r, INK)
        p.rect(int(x - 2), int(y - 2), 2, 1, W)
        p.set(int(x - 2), int(y - 1), W)
    # stars caught in the feathers
    for (dx, dy) in ((-13, 42), (12, 37), (-9, 56), (15, 58), (-17, 60)):
        if p.get(int(cx + dx), int(hy + dy))[3]:
            p.set(int(cx + dx), int(hy + dy), rgba("ffe9a0"))
    return p, cx, g


WARDROBE = ramp("2a1614", "482620", "6e3c2a", "96573a", "c07c52", "e2a878")
VELVET = ramp("2a0c1e", "4e1630", "7c2444", "a83c5c")


TIN = ramp("2c3446", "4a566e", "74829c", "a6b2c6", "d6deea", "ffffff")


def lot_thirteen(pose):
    """A music box as tall as a wardrobe, with a little tin knight on top. Nobody ever bid on it. It has decided to take that personally."""
    c = Clay(112, 122)
    cx, g = 52, 116
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    seq = pose if isinstance(pose, int) else 2
    lean = {0: -0.4, 1: 0.2, 2: 0.6, 3: 0.2}.get(pose, 0)
    top = g - 74

    def grain(x, y):
        return (noise(x * 1.9, y * 0.28, 2.6, 141) - 0.5) * 1.5 + (noise(x, y, 7, 142) - 0.5) * 0.5
    # claw feet
    for side in (-1, 1):
        c.limb([(cx + side * 24, g - 8, 4), (cx + side * 26, g - 3, 3.6)], WARDROBE, z=2, mid=2.6)
        for k in (-1, 0, 1):
            c.ball(cx + side * 26 + k * 2.6, g - 1.6, 1.9, 1.7, P.GOLD, z=6, mid=2.4)
    # the case, broad at the bottom, with a brass edge to every side of it
    c.slab([(cx - 27, top + 8), (cx + 27, top + 8), (cx + 29, g - 6), (cx - 29, g - 6)], WARDROBE, z=6, mid=2.7, across=1.4, bevel=0.7, look=grain)
    for side in (-1, 1):
        c.limb([(cx + side * 27, top + 8, 1.6), (cx + side * 29, g - 6, 1.6)], OLDGOLD, z=9, mid=2.6 if side < 0 else 1.9)
        for y in (top + 9, g - 9):
            c.ball(cx + side * (27 if y < g - 20 else 28.6), y, 3.2, 3.2, OLDGOLD, z=11, mid=2.9)
    # a round window with the works behind it
    wy = top + 31
    c.ball(cx, wy, 20.5, 20.5, OLDGOLD, z=8, rz=3, mid=2.9, gain=2.4)
    c.ball(cx, wy, 17.5, 17.5, [rgba("140812"), rgba("2a1020"), rgba("42182c")], z=13, rz=1, mid=0.9, gain=0.5)
    turn = seq * 0.7
    c.limb([(cx - 14, wy - 3, 6.4), (cx + 14, wy - 3, 6.4)], OLDGOLD, z=12, mid=2.7, gain=2.8, look=lambda x, y: np.where((np.floor(x * 0.8) * 7 + np.floor(y * 0.7 + turn * 4) * 5) % 11 == 0, 1.8, 0) + np.where(np.floor(x) % 9 == 0, -0.5, 0))
    # the comb, one tooth to a note; when it sings the teeth go up like a row of teeth
    for k in range(13):
        x = cx - 13.2 + k * 2.2
        n = 6 + (3 if act and k % 2 else 0) - abs(k - 6) * 0.35 + (1.6 if (k + seq) % 4 == 0 else 0)
        c.slab([(x - 0.8, wy + 14 - n), (x + 0.8, wy + 14 - n), (x + 0.8, wy + 14.5), (x - 0.8, wy + 14.5)], TIN, z=20, mid=3.4 - (k % 2) * 0.9)
    # a drawer at the bottom, with the number on it
    c.slab([(cx - 19, g - 20), (cx + 19, g - 20), (cx + 19, g - 10), (cx - 19, g - 10)], WARDROBE, z=8, mid=3.1, across=0.8, bevel=0.8, look=grain)
    c.ball(cx - 11, g - 15, 1.8, 1.8, P.GOLD, z=14, mid=2.9)
    c.ball(cx + 11, g - 15, 1.8, 1.8, P.GOLD, z=14, mid=2.9)
    c.slab([(cx - 6, g - 18.5), (cx + 6, g - 18.5), (cx + 6, g - 11.5), (cx - 6, g - 11.5)], ramp("8a6e48", "d2b886", "f2e2b8", "fff8e0"), z=12, mid=2.4)
    # the key in its side turns by itself
    kx, ky = cx + 34, top + 32
    c.limb([(cx + 27, ky, 1.7), (kx, ky, 1.7)], OLDGOLD, z=4, mid=2.6)
    wide = abs(math.cos(seq * 0.8 + (0.5 if act else 0))) * 7 + 1.4
    for s2 in (-1, 1):
        c.ball(kx + 4.5, ky + s2 * wide * 0.78, 4.4, wide * 0.62 + 1.2, OLDGOLD, z=6, rz=2, mid=3.2 if s2 < 0 else 2.4)
    # the lid, and a stage for one
    c.slab([(cx - 31, top + 3), (cx + 31, top + 3), (cx + 28, top + 10), (cx - 28, top + 10)], WARDROBE, z=12, mid=3.2, across=1.3, bevel=0.8, look=grain)
    c.slab([(cx - 32, top - 1), (cx + 32, top - 1), (cx + 32, top + 3), (cx - 32, top + 3)], WARDROBE, z=13, mid=3.8, across=1.3, bevel=0.6, look=grain)
    c.ball(cx, top - 1, 13, 3.6, OLDGOLD, z=14, rz=2, mid=3.2)
    # the little tin knight
    kn = top - 3 - (2 if act else 0) + (1 if wind else 0)
    sway = lean * 1.4
    for side in (-1, 1):
        c.limb([(cx + side * 2.4, kn - 7, 2.0), (cx + side * 2.8, kn, 1.8)], TIN, z=16, mid=2.2)
        c.ball(cx + side * 3.2, kn + 0.4, 2.2, 1.4, TIN, z=18, mid=2.0)
    c.limb([(cx, kn - 9, 4.4), (cx + sway * 0.4, kn - 16, 5.0)], TIN, z=18, mid=2.9, shine=0.8)
    c.ball(cx + sway * 0.6, kn - 24, 4.8, 5.0, TIN, z=20, mid=3.2, shine=0.8)
    c.limb([(cx + sway * 0.6, kn - 29, 1.5), (cx + sway * 0.6 - 4, kn - 33, 1.4), (cx + sway * 0.6 - 7, kn - 31, 0.7)], ramp("5a1220", "9c2434", "d84a4c", "f88a78"), z=19, mid=2.6)
    # his shield, and his sword: at his side, or up
    c.ball(cx - 7 + sway * 0.4, kn - 12, 4.0, 4.8, ramp("5a1220", "9c2434", "d84a4c", "f88a78"), z=24, rz=2, mid=2.6)
    sx, sy = cx + 6 + sway * 0.4, kn - 13
    a = -1.9 if wind else -0.5 if act else -1.15
    c.limb([(cx + 4.4, kn - 16, 2.0), (sx, sy, 1.7)], TIN, z=23, mid=2.8)
    c.limb([(sx, sy, 1.0), (sx + math.cos(a) * 15, sy + math.sin(a) * 15, 0.8)], TIN, z=25, mid=4.4)
    c.limb([(sx + math.cos(a) * 2 - 2.4 * math.sin(a), sy + math.sin(a) * 2 + 2.4 * math.cos(a), 0.9), (sx + math.cos(a) * 2 + 2.4 * math.sin(a), sy + math.sin(a) * 2 - 2.4 * math.cos(a), 0.9)], P.GOLD, z=26, mid=2.8)
    p = c.done()
    # the visor, with something alight behind it
    x, y = int(cx + sway * 0.6), int(kn - 24)
    p.hline(x - 3, x + 3, y, rgba("141a28"))
    p.hline(x - 3, x + 3, y + 2, TIN[1])
    p.set(x - 2, y, P.LANTERN[4] if not act else P.RED[4])
    p.set(x + 2, y, P.LANTERN[4] if not act else P.RED[4])
    # 13, on the ticket in the drawer
    X, Y = int(cx - 4), int(g - 18)
    for (dx, dy) in ((1, 1), (2, 0), (2, 1), (2, 2), (2, 3), (2, 4), (1, 5), (2, 5), (3, 5)):
        p.set(X + dx, Y + dy, P.RED[2])
    for (dx, dy) in ((5, 0), (6, 0), (7, 1), (6, 2), (7, 3), (7, 4), (5, 5), (6, 5)):
        p.set(X + dx, Y + dy, P.RED[2])
    # the glass over the works, and the light in there when it plays
    if act or wind:
        for yy in range(-17, 18):
            for xx in range(-17, 18):
                d = math.hypot(xx, yy)
                if d < 17 and (xx + yy) % 2 == 0:
                    q = p.get(int(cx + xx), int(wy + yy))
                    p.set(int(cx + xx), int(wy + yy), mix(q, P.LANTERN[4] if not act else P.RED[4], 0.34))
    for k in range(9):
        p.set(int(cx - 12 + k), int(wy - 5 - k), rgba("ffffff", 120))
        p.set(int(cx - 11 + k), int(wy - 3 - k), rgba("ffffff", 60))
    # a tune, coming out in bits
    for k in range(3 if not act else 6):
        t = (k * 0.37 + seq * 0.19) % 1
        nx, ny = int(cx - 30 - t * 14 + (k % 3) * 34), int(top + 6 - t * 26 - k * 2)
        c2 = (P.LANTERN[4], P.LANTERN[5], P.PINK[3])[k % 3]
        if p.get(nx, ny)[3] == 0:
            p.vline(nx + 1, ny - 4, ny, c2)
            p.rect(nx - 1, ny, 2, 2, c2)
            p.set(nx + 2, ny - 4, c2)
    # dust, on its dust
    for i in range(9):
        x, y = cx - 36 + (i * 41) % 73, top - 8 + (i * 27 + seq * 3) % 60
        if p.get(int(x), int(y))[3] == 0:
            p.set(int(x), int(y), rgba("e6d6a8", 130))
    return p, cx, g


GULLET = ramp("07060f", "0e0c1c", "17142c", "242042", "38325e", "5a5488")
GUMS = ramp("1c0a18", "381426", "5c2438", "844050", "b0707a")


def gulp(pose, fed=True):
    """Nothing but dark, with a mouth in it as wide as a table and teeth like grey stones. What it has just swallowed won't go out."""
    c = Clay(124, 108)
    cx, g = 62, 100
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    seq = pose if isinstance(pose, int) else 2
    half = 45 + b * 0.8 - (3 if act else 0) + (2 if wind else 0)
    tall = 34 - b * 0.6 + (6 if act else -4 if wind else 0)
    cy = g - tall + 6
    warts = both(rough(0.5, 11, 151), rough(0.35, 5, 152))
    # it spreads over the floor
    c.ball(cx, g - 4, half + 5, 7, GULLET, z=-8, rz=4, mid=1.8, look=rough(0.6, 5, 153))
    for k in range(5):
        x = cx - half + 6 + k * (half * 2 - 12) / 4.0
        c.ball(x, g - 2 + (k % 2), 8, 4, GULLET, z=2, rz=3, mid=2.3, look=rough(0.5, 4, 154))
    c.ball(cx, cy, half, tall, GULLET, z=0, rz=26, mid=2.4, gain=2.4, look=warts)
    # its edges won't stay where they are: it billows, and it comes off in wisps
    for k in range(13):
        a = math.pi * 0.98 + k * math.pi * 1.04 / 12
        n = 8.5 + 3.5 * hash2(k, 3, 157) + 0.9 * math.sin(seq * 1.6 + k * 1.9)
        c.ball(cx + math.cos(a) * half * 0.9, cy + math.sin(a) * tall * 0.9, n * 1.15, n, GULLET, z=-4 + (k % 3) * 1.5, rz=n * 0.7, mid=1.7 + (k % 2) * 0.5, gain=2.0, look=rough(0.4, 5, 158), part=800 + k)
    for k in range(6):
        a = math.pi * 1.1 + k * math.pi * 0.8 / 5
        x, y = cx + math.cos(a) * (half + 4), cy + math.sin(a) * (tall + 5)
        bend = math.sin(seq * 1.57 + k * 2.1)
        c.limb([(x, y + 3, 3.4), (x + math.cos(a) * 3 + bend * 1.5, y - 4, 2.6), (x + math.cos(a) * 5 - bend * 2.4, y - 10, 1.6), (x + math.cos(a) * 5 + bend * 2, y - 15, 0.5)], GULLET, z=-7, mid=2.1, part=830 + k)
    # folds of chin
    for k in range(2):
        c.limb([(cx - half * 0.72, g - 12 + k * 5, 2.6), (cx, g - 5 + k * 3, 4.2), (cx + half * 0.72, g - 12 + k * 5, 2.6)], GULLET, z=22 + k * 2, mid=2.5, look=rough(0.4, 4, 155))
    # the mouth
    mw = 33 + (4 if act else 0)
    mh = 21 if act else 8 if wind else 15 + b
    my = cy + 5 + (1 if act else 0)
    c.ball(cx, my, mw + 3, mh + 3, GUMS, z=26, rz=3, mid=2.4, gain=2.2)
    c.ball(cx, my, mw, mh, [rgba("12040c"), rgba("2a0a18"), rgba("4c1226")], z=30, rz=1, mid=0.9, gain=0.6)
    if mh > 10:
        c.ball(cx, my + 2, mw * 0.5, mh * 0.55, [rgba("08020a"), rgba("12040c")], z=31, rz=1, mid=0.5, gain=0.4)
        c.ball(cx - 1, my + mh * 0.68, mw * 0.55, mh * 0.42, GUMS, z=33, rz=3, mid=2.5, look=lambda x, y: np.where(np.abs(x - cx + 1) < 0.8, -1.0, 0) + rough(0.5, 2.5, 156)(x, y))
        c.limb([(cx, my - mh + 1, 2.0), (cx, my - mh + 5 + (3 if act else 0), 2.6)], GUMS, z=33, mid=2.4)
    p = c.done(rgba("3a3468"))
    n = 11
    for row in (-1, 1):
        for k in range(n):
            t = (k + 0.5) / n * 2 - 1
            x = cx + t * (mw - 1)
            y = my + row * mh * math.sqrt(max(0, 1 - t * t))
            wide = [6, 5, 7, 5, 6, 4][(k * 5 + (row > 0) * 2) % 6]
            tall2 = [7, 5, 8, 6, 5][(k * 3 + (row > 0)) % 5] * (1.2 if act else 0.75 if wind else 1)
            for u in range(int(tall2)):
                for v in range(wide):
                    # rounded at the end, like pebbles
                    f = u / max(1.0, tall2 - 1)
                    if f > 0.6 and (v == 0 or v == wide - 1):
                        continue
                    xx, yy = int(round(x - wide / 2.0 + v)), int(round(y - row * (u - 1)))
                    if abs(yy - my) < mh + 2:
                        lit = 4 if v < wide * 0.4 else 3 if v < wide * 0.75 else 2
                        if u == 0 or (row < 0 and f > 0.8):
                            lit -= 1
                        if hash2(xx, yy, 158) > 0.86:
                            lit -= 1
                        p.set(xx, yy, P.STONE[max(1, lit)])
    # a long way down, small and gold: the sun, and a spark holding on to it
    if mh > 6 and fed:
        sx, sy = int(cx), int(my + 1)
        r = 5.4 if mh > 10 else 3.4
        for yy in range(-9, 10):
            for xx in range(-13, 14):
                d = math.hypot(xx, yy * 1.1)
                if abs(yy) < mh - 2 and d < 13 and (d < r or (xx + yy + seq) % 2 == 0):
                    q = p.get(sx + xx, sy + yy)
                    if d < r:
                        p.set(sx + xx, sy + yy, P.LANTERN[5] if d < r * 0.5 else P.LANTERN[4] if d < r * 0.8 else P.LANTERN[3])
                    else:
                        p.set(sx + xx, sy + yy, mix(q, P.EMBER[4], 0.5 * (1 - (d - r) / (13 - r))))
        p.set(sx - 2, sy - 1, INK)
        p.set(sx + 1, sy - 1, INK)
        p.rect(sx + int(r) + 1, sy - 3 + seq % 2, 2, 2, W)
        p.set(sx + int(r) + 3, sy - 3 + seq % 2, P.LANTERN[4])
    return p, cx, g


OVEN = ramp("421a1c", "6a2b28", "944238", "bc6248", "dc8e68", "f4bc94")
CRUSTY = ramp("7a4216", "aa6420", "d48c34", "f0b458", "ffdc94", "fff2c8")


def dawnmaker(pose):
    """The engine of the morning. It bakes one sunrise a day, and it has not been cleaned since the first."""
    c = Clay(124, 116)
    cx, g = 60, 108
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    seq = pose if isinstance(pose, int) else 2
    up = b * 1.0 + (2 if wind else -2 if act else 0)
    top = g - 74 - up
    # wheels
    for side in (-1, 1):
        for (dx, r) in ((23, 9), (8, 7)):
            wx, wy = cx + side * dx, g - r
            c.ball(wx, wy, r, r, IRONS, z=-4 if dx == 8 else 4, rz=3, mid=2.6)
            c.ball(wx, wy, r - 2.6, r - 2.6, OLDGOLD, z=0 if dx == 8 else 8, rz=2, mid=2.4)
            c.ball(wx, wy, 1.8, 1.8, IRONS, z=12, mid=3.6)
    # chimney with a hat
    c.limb([(cx + 19, top - 17, 4.4), (cx + 19, top + 6, 4.8)], OVEN, z=-6, mid=2.7, look=lambda x, y: np.where(np.floor(y - top + 40) % 4 == 0, -1.2, 0) + np.where((np.floor(x) + (np.floor((y - top + 40) / 4) % 2) * 2) % 5 == 0, -0.8, 0))
    c.limb([(cx + 13.5, top - 18, 1.8), (cx + 24.5, top - 18, 1.8)], IRONS, z=2, mid=3.2)
    # the oven: courses of brick, banded with brass
    def brick(x, y):
        row = np.floor((y - top) / 5)
        xx = x + (row % 2) * 5
        return np.where(np.floor(y - top) % 5 == 0, -1.3, 0) + np.where(np.floor(xx) % 10 == 0, -1.1, 0) + (hashes(np.floor(xx / 10), row, 161) - 0.5) * 1.0 + np.where(np.floor(y - top) % 5 == 1, 0.4, 0)
    c.limb([(cx, top + 24, 29), (cx, g - 38, 29)], OVEN, z=0, mid=2.7, gain=2.6, look=brick)
    c.slab([(cx - 29, g - 40), (cx + 29, g - 40), (cx + 31, g - 9), (cx - 31, g - 9)], OVEN, z=24, mid=2.6, across=2.0, down=0.6, look=brick)
    for (y, half) in ((g - 41, 30), (g - 12, 32)):
        c.limb([(cx - half, y, 2.2), (cx + half, y, 2.2)], OLDGOLD, z=30, mid=3.0, shine=0.6)
    for k in range(7):
        c.ball(cx - 27 + k * 9, g - 12, 1.2, 1.2, OLDGOLD, z=34, mid=4.2)
    # bread risen over the top like a head of hair
    for (dx, dy, rx, ry) in ((-15, 3, 13, 8), (15, 3, 13, 8), (0, -1, 16, 10)):
        c.ball(cx + dx, top + dy - b * 0.6, rx, ry, CRUSTY, z=8, mid=2.9, gain=2.4, look=rough(0.4, 4, 162))
    for dx in (-8, 0, 8):
        c.limb([(cx + dx - 3, top - 6 - b * 0.6, 1.1), (cx + dx + 3, top - 2 - b * 0.6, 1.1)], CRUSTY, z=18, mid=4.4)
    # the door, with a sun for a face
    sy = g - 36
    c.ball(cx, sy, 20, 19.5, IRONS, z=30, rz=3, mid=2.6)
    for k in range(12):
        a = k * math.pi / 6 + seq * 0.13
        n = 18.5 if k % 2 else 21.5 + (3 if act else 0)
        c.slab(turned([(9, -3.6), (n, 0), (9, 3.6)], cx, sy, a), P.LANTERN, z=36, mid=2.6 + (k % 2) * 0.8, part=770 + k)
    c.ball(cx, sy, 13, 13, P.LANTERN, z=38, rz=5, mid=3.7, gain=1.9)
    # brass pipes round the back, and a row of glass tubes that ought to be full of gold
    for side in (-1, 1):
        c.limb([(cx + side * 26, g - 16, 2.6), (cx + side * 35, g - 24, 2.6), (cx + side * 35, top + 34, 2.6), (cx + side * 27, top + 14, 2.6)], OLDGOLD, z=-2, mid=2.6, shine=0.6, look=plates(0.5, 9))
        c.ball(cx + side * 35, g - 32, 3.6, 2.4, OLDGOLD, z=2, mid=3.0)
        for k in range(2):
            x = cx + side * (18.5 + k * 6)
            c.limb([(x, top + 16, 2.5), (x, top + 34, 2.5)], P.LANTERN, z=31, mid=2.6 + (0.9 if act else 0.5 if wind else b * 0.35), gain=1.8, shine=0.9)
            for y in (top + 15, top + 35):
                c.limb([(x - 2.4, y, 1.2), (x + 2.4, y, 1.2)], OLDGOLD, z=34, mid=2.8)
    # iron arms: a peel in one hand and a rolling pin in the other
    for side in (-1, 1):
        if wind:
            el, ha = (cx + side * 42, top + 22), (cx + side * 41, top + 2)
        elif act:
            el, ha = (cx + side * 43, g - 34), (cx + side * 33, g - 17)
        else:
            el, ha = (cx + side * 41, top + 40 + b), (cx + side * 44, top + 24 + b * 1.4)
        c.ball(cx + side * 30, top + 28, 5.4, 5.4, IRONS, z=32, mid=3.0, shine=0.5)
        c.limb([(cx + side * 30, top + 28, 3.4), el + (3.2,), ha + (2.9,)], IRONS, z=34, mid=2.9, look=plates(0.8, 4))
        a = -1.57 + side * 0.25 if not act else 1.57 - side * 0.9
        ca, sa = math.cos(a), math.sin(a)
        if side < 0:
            c.limb([(ha[0] - ca * 14, ha[1] - sa * 14, 1.4), (ha[0] + ca * 13, ha[1] + sa * 13, 1.4)], P.WOOD, z=38, mid=3.0)
            c.slab(turned([(12, -5), (24, -6), (28, 0), (24, 6), (12, 5)], ha[0], ha[1], a), P.WOOD, z=39, mid=3.4, across=1.2, bevel=0.6)
        else:
            c.limb([(ha[0] - ca * 7, ha[1] - sa * 7, 1.5), (ha[0] + ca * 22, ha[1] + sa * 22, 1.5)], P.WOOD, z=38, mid=2.4)
            c.limb([(ha[0] + ca * 3, ha[1] + sa * 3, 3.6), (ha[0] + ca * 17, ha[1] + sa * 17, 3.6)], CRUSTY, z=39, mid=3.0)
        c.ball(ha[0], ha[1], 3.4, 3.2, IRONS, z=44, mid=3.4)
    p = c.done()
    # the sun's face: sleepy, cross, furious
    for side in (-1, 1):
        x, y = int(cx + side * 5 - 1), int(sy - 3)
        if act or wind:
            p.rect(x, y, 3, 3, rgba("7a2408"))
            p.set(x + 1, y + 1, W)
            for k in range(4):
                p.set(x + (k if side < 0 else 2 - k), y - 3 + k // 2 + (0 if side < 0 else 0), rgba("7a2408"))
        else:
            p.hline(x - 1, x + 2, y + 1, rgba("7a2408"))
            if pose in (0, 1):
                p.set(x, y + 2, rgba("7a2408"))
                p.set(x + 1, y + 2, rgba("7a2408"))
        p.hline(x - 1 - side, x + 1 - side, y + 6, rgba("f0803a"))
    if act:
        p.ellipse(cx, sy + 6, 5, 4, rgba("7a2408"))
        p.ellipse(cx, sy + 7, 3.4, 2.2, P.RED[3])
    else:
        for k in range(-3, 4):
            p.set(int(cx + k), int(sy + 6 + (1 if abs(k) < 2 else 0) - (1 if wind and abs(k) < 2 else 0) * 2), rgba("7a2408"))
    # smoke with a bit of sunrise in it
    for k in range(5):
        x, y = cx + 19 + math.sin(k * 1.3 + seq) * 2 + k * 1.2, top - 23 - k * 4 - seq * 0.7
        r = 1.6 + k * 0.45
        p.ellipse(x, y, r, r * 0.8, rgba(("fff0c8", "ffd8a0", "f8b890", "e0a0a8", "c8a0c0")[k], 210 - k * 34))
    # flour
    for i in range(12):
        x, y = cx - 46 + (i * 37) % 93, g - 60 + (i * 23 + seq * 4) % 58
        if p.get(int(x), int(y))[3] == 0:
            p.set(int(x), int(y), rgba("fff6e0", 170))
    return p, cx, g


NIGHTFALL = ramp("08081c", "121236", "1e1e58", "30308a", "4c4cb6", "8080e0")
MOONLIT = ramp("7a6490", "ab8fb8", "d6bcd6", "f0dfee", "ffffff")


def nocturne(pose):
    """The Night itself. She is not cruel. She is only very tired of ending."""
    c = Clay(150, 118)
    cx, g = 75, 110
    act, wind = pose == "act", pose == "wind"
    b = breath(pose)
    seq = pose if isinstance(pose, int) else 2
    beat = {0: 0.0, 1: 0.1, 2: 0.2, 3: 0.1}.get(pose, 0.42 if act else -0.35)
    hy = 38 - b * 1.4 + (3 if act else -3 if wind else 0)
    # wings of sky: great soft moth wings, upper and lower
    for side in (-1, 1):
        def lobe(a, n, wide, z, mid, part):
            x1, y1 = cx + side * math.cos(a) * n, hy + 14 + math.sin(a) * n
            c.ball((cx + side * 6 + x1) / 2, (hy + 14 + y1) / 2, n * 0.56, wide, NIGHTFALL, z=z, rz=4, turn=math.atan2(y1 - hy - 14, x1 - cx - side * 6), mid=mid, gain=2.0,
                   look=lambda x, y: np.where(np.sin(np.hypot(x - cx, y - hy - 14) * 0.42 - np.arctan2(y - hy - 14, np.abs(x - cx)) * 1.5) > 0.82, 0.9, 0), part=part)
        lobe(0.62 + beat * 0.7, 45, 15, -14, 2.0, 780 + side)
        lobe(-0.42 + beat, 60, 19, -10, 2.5, 790 + side)
        lobe(-1.02 + beat * 0.8, 42, 11, -12, 2.2, 800 + side)
    # hair that falls to her knees and goes on
    c.cloth([(hy - 9, cx - 7, cx + 7), (hy + 2, cx - 11, cx + 11), (hy + 22, cx - 14, cx + 14), (hy + 48, cx - 17 - b, cx + 17 + b)], ramp("05050f", "0c0c24", "17173c", "262660"), z=-4, mid=1.6, folds=9,
            deep=0.8, sway=0.5 + beat, hem=ragged(37, 12, 2.5))
    # the gown
    c.cloth([(hy + 11, cx - 7, cx + 7), (hy + 18, cx - 8.5, cx + 8.5), (hy + 29, cx - 6.5, cx + 6.5), (hy + 48, cx - 15, cx + 15), (g, cx - 31 - b, cx + 31 + b)], NIGHTFALL, z=4, mid=2.5, folds=9, deep=0.9,
            sway=0.4 + b * 0.3, hem=lambda x: 2.5 * np.sin(x * 0.33 + b))
    c.limb([(cx - 6, hy + 29, 1.5), (cx, hy + 31, 1.7), (cx + 6, hy + 29, 1.5)], P.GOLD, z=14, mid=2.6)
    # arms
    for side in (-1, 1):
        if act:
            el, ha = (cx + side * 17, hy + 13), (cx + side * 27, hy + 3)
        elif wind:
            el, ha = (cx + side * 14, hy + 10), (cx + side * 11, hy - 9)
        else:
            el, ha = (cx + side * 14, hy + 25), (cx + side * 21, hy + 31 - b * 2)
        c.limb([(cx + side * 8, hy + 13, 3.0), el + (2.4,)], NIGHTFALL, z=12, mid=2.9)
        c.limb([el + (2.3,), ha + (1.7,)], MOONLIT, z=13, mid=2.5)
        c.ball(ha[0], ha[1], 2.1, 1.9, MOONLIT, z=16, mid=3.0)
    c.limb([(cx, hy + 6, 2.7), (cx, hy + 12, 3.2)], MOONLIT, z=6, mid=1.8)
    c.ball(cx, hy, 7.0, 8.4, MOONLIT, z=10, mid=2.9, gain=2.0)
    # locks over the brow, and the moon for a crown
    for side in (-1, 1):
        c.limb([(cx + side * 1, hy - 8, 3.0), (cx + side * 7, hy - 4, 2.7), (cx + side * 8.4, hy + 5, 2.0), (cx + side * 9, hy + 17, 1.0)], ramp("05050f", "0c0c24", "17173c", "262660"), z=17, mid=1.9)
    p = c.done(rgba("6a66cc"))
    # stars: more in the folds than on them
    dark = set()
    for i in range(len(NIGHTFALL) - 2):
        for q in range(3):
            dark.add(mix(NIGHTFALL[i], NIGHTFALL[i + 1], q / 2.0))
    starry(p, cx - 66, 2, cx + 66, g, 300, 171, rgba("ffe9a0"), dark)
    starry(p, cx - 66, 2, cx + 66, g, 170, 181 + seq, W, dark)
    starry(p, cx - 66, 2, cx + 66, g, 160, 191, rgba("9ab0ff"), dark)
    for (dx, dy) in ((-40, -8), (38, -12), (-27, 30), (30, 26), (-9, 56), (12, 62), (20, 48)):
        x, y = int(cx + dx), int(hy + 14 + dy + beat * abs(dx) * 0.6)
        if p.get(x, y)[3] and (dx + seq) % 3:
            p.set(x, y, W)
            for (qx, qy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                p.set(x + qx, y + qy, rgba("ffe9a0", 200))
    # the crescent, horns up
    mx, my = cx, hy - 15
    for yy in range(-9, 10):
        for xx in range(-10, 11):
            if math.hypot(xx + 0.5, yy + 0.5) < 9 and math.hypot(xx + 0.5, yy + 5.2) > 8.6:
                p.set(int(mx + xx), int(my + yy), rgba("fff8e0") if xx < 3 else rgba("e4dcc4"))
    # her face
    for side in (-1, 1):
        x = int(cx + side * 3 - 0.5)
        if act:
            p.hline(x - 1, x + 1, int(hy), W)
            p.set(x, int(hy), rgba("8080ff"))
            p.hline(x - 1, x + 1, int(hy - 1), INK)
        else:
            p.hline(x - 1, x + 1, int(hy + 1), rgba("3a2448"))
            p.set(x + side, int(hy), rgba("3a2448"))
            p.set(x, int(hy + 3), rgba("c0d8ff", 200 if seq in (1, 2) else 0))
    p.hline(int(cx - 1), int(cx + 1), int(hy + 5), rgba("8a4a6a"))
    if act or wind:
        for side in (-1, 1):
            x, y = (cx + side * 27, hy - 2) if act else (cx + side * 11, hy - 14)
            for r, col in ((4, rgba("ffe07a", 90)), (2.6, P.LANTERN[4]), (1.5, W)):
                p.ellipse(x, y, r, r, col)
            for k in (5, 6):
                for (dx, dy) in ((k, 0), (-k, 0), (0, k), (0, -k)):
                    p.set(int(x + dx), int(y + dy), rgba("ffe9a0", 190))
    return p, cx, g


def placed(paint):
    """The painters count from the corner they were given; the picture has room outside of that."""
    def picture(pose, *more):
        p, ox, oy = paint(pose, *more)
        room = getattr(p, "room", 0)
        return p, ox + room, oy + room
    return picture


BOSSES = {f.__name__: placed(f) for f in (sexton, thresher, vey, cold_forge, drowned_bell, qorrath, warden, seraph, vigil, moonhart, prism_heart,
                                          winterjaw, ink_wolf, night_mare, hoarwing, the_hush, wolf_at_three, hollowbark, unwound, old_hinge, gobbler,
                                          lady_talon, lot_thirteen, gulp, dawnmaker, nocturne)}
import sagafoes  # noqa: E402
BOSSES["last_grey"] = placed(sagafoes.last_grey)
# who has a stride of their own, and who is only ever seen from the side
WALKERS = {"winterjaw", "ink_wolf", "night_mare", "moonhart", "thresher", "vey", "warden", "gobbler"}
SIDEWAYS = {"winterjaw", "ink_wolf", "night_mare", "moonhart"}
