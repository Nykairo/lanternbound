"""Body plans for the patrol foes, sculpted small. Everybody faces right; the pose is 0 or 1 (standing and
mid-step), "wind" (about to strike) or "act" (striking). Each returns a picture whose anchor is the middle of
its width, two rows up from the bottom.
"""
import math

import numpy as np

from px import Pix, rgba, mix, darker, lighter
from clay import Clay, joint, fur, rough, scales, plates, both, noise
import palette as P

INK = P.INK
W = P.WHITE


def grow(ramp, n=5):
    """A ramp stretched to n steps with a darker foot and a lighter tip, so small shapes still get shaded."""
    r = [darker(ramp[0], 0.25)] + list(ramp) + [lighter(ramp[-1], 0.25)]
    out = []
    for i in range(n):
        t = i / (n - 1.0) * (len(r) - 1)
        k = min(int(t), len(r) - 2)
        out.append(mix(r[k], r[k + 1], t - k))
    return out


def dot(p, x, y, c):
    p.set(int(round(x)), int(round(y)), c)


# --- on two feet ------------------------------------------------------------------------------------

def humanoid(ramp, pose, hunched=False, skin=None, weapon=None, helm=None, horns=False, glow_eyes=None, w=16, h=22, bony=None, bare=False,
             room=0, hood=None, cape=None, sack=None):
    """Somebody with arms and legs. "bony" ones are all joints; by default whoever is made of bone is.
    The picture knows where things ended up: p.at["head"], ["hand"], ["chest"] and the size ["s"]."""
    skin = skin or ramp
    if bony is None:
        bony = skin is P.BONE or skin == P.BONE
    s = h / 22.0
    c = Clay(w + 12 + 2 * int(9 * s), h + 6 + room)
    cloth, flesh = grow(ramp), grow(skin)
    act, wind, walk = pose == "act", pose == "wind", pose == 1
    g = h + 3.2 + room
    cx = c.w / 2.0
    lean = (2.0 if hunched else 0.4) * s + (2.4 * s if act else -1.2 * s if wind else 0)
    dip = (0.8 * s if walk else 0) + (1.2 * s if wind else 0) + (0.8 * s if act else 0)
    hip = (cx - 0.8 * s, g - 7.6 * s + dip * 0.6)
    neck = (cx + lean, g - (13.4 if hunched else 14.6) * s + dip)
    thin = 0.72 if bony else 1.0
    stride = 2.7 if walk else 3.4 if act else 1.3
    legs = flesh if bare or bony else cloth
    for k, z in ((-1, -6), (1, 1)):
        # the far leg goes back, the near one forward
        fx = hip[0] + k * stride * s + (0.8 * s if act else 0)
        fy = g - 1.0 * s - (0.9 * s if walk and k < 0 else 0)
        kx, ky = joint(hip[0] + k * 0.9 * s, hip[1], fx, fy, 3.9 * s, 3.7 * s, -1)
        mid = 2.0 if k > 0 else 1.3
        c.limb([(hip[0] + k * 0.9 * s, hip[1], 1.75 * s * thin), (kx, ky, 1.35 * s * thin)], legs, z=z, mid=mid, part=10 + k)
        c.limb([(kx, ky, 1.25 * s * thin), (fx, fy, 1.05 * s * thin)], legs, z=z, mid=mid, part=10 + k)
        c.limb([(fx - 0.3 * s, fy + 0.3 * s, 1.1 * s), (fx + 1.6 * s, fy + 0.5 * s, 1.0 * s)], cloth if not bare else flesh, z=z + 1, mid=mid - 0.5, part=20 + k)
    if cape:
        r, blow = grow(cape), (2.6 if act else 1.2 if walk else 0) * s
        c.cloth([(neck[1] + 0.6 * s, neck[0] - 3.8 * s, neck[0] + 1.0 * s), (hip[1], hip[0] - 5.2 * s - blow, hip[0] + 1.5 * s), (g - 2.4 * s, hip[0] - 5.6 * s - blow * 1.8, hip[0] + 0.5 * s)], r,
                z=-3, mid=1.8, folds=3, deep=0.8, part=5)
    # which way the arms go
    sh = (neck[0] - 0.4 * s, neck[1] + 1.6 * s)
    if act:
        hand, elbow = (sh[0] + 7.6 * s, sh[1] + 1.8 * s), (sh[0] + 4.0 * s, sh[1] + 3.0 * s)
        far = (sh[0] + 2.5 * s, sh[1] + 5.2 * s)
    elif wind and weapon == "bow":
        hand, elbow = (sh[0] + 5.6 * s, sh[1] + 1.0 * s), (sh[0] + 2.4 * s, sh[1] + 2.6 * s)
        far = (sh[0] + 2.0 * s, sh[1] + 1.4 * s)
    elif wind:
        hand, elbow = (sh[0] - 1.6 * s, sh[1] - 5.0 * s), (sh[0] - 3.4 * s, sh[1] - 1.0 * s)
        far = (sh[0] + 5.0 * s, sh[1] + 2.4 * s)
    else:
        swing = 1.0 if walk else 0
        hand, elbow = (sh[0] + (3.6 - swing) * s, sh[1] + 5.6 * s), (sh[0] + (0.4 - swing * 0.6) * s, sh[1] + 3.5 * s)
        far = (sh[0] + (2.6 + swing * 1.4) * s, sh[1] + 5.8 * s)
    fe = ((sh[0] + far[0]) / 2 + 0.6 * s, (sh[1] + far[1]) / 2 + 1.0 * s)
    c.limb([(sh[0] + 1.6 * s, sh[1], 1.5 * s * thin), fe + (1.25 * s * thin,), far + (1.1 * s * thin,)], cloth if not bony else flesh, z=-5, mid=1.5, part=30)
    c.ball(far[0], far[1], 1.25 * s, 1.2 * s, flesh, z=-4, mid=1.8, part=31)
    # trunk
    if bony:
        c.limb([(hip[0], hip[1], 1.9 * s), (neck[0], neck[1] + 5.5 * s, 1.0 * s), (neck[0], neck[1], 1.0 * s)], flesh, z=0, mid=1.6, part=40)
        for k in range(3):
            y = neck[1] + (1.4 + k * 1.9) * s
            x = neck[0] - 0.3 * s - k * 0.35 * s
            c.ball(x, y, (3.1 - k * 0.35) * s, 0.95 * s, flesh, z=2, rz=2, mid=2.3, part=41 + k)
        if ramp is not P.BONE and ramp != P.BONE:
            c.cloth([(hip[1] - 1.5 * s, hip[0] - 2.4 * s, hip[0] + 2.6 * s), (hip[1] + 3 * s, hip[0] - 3 * s, hip[0] + 3.2 * s)], cloth, z=3, mid=2.0)
    else:
        c.limb([(hip[0], hip[1] + 0.4 * s, 2.7 * s), ((hip[0] + neck[0]) / 2 + (0.5 * s if hunched else 0), (hip[1] + neck[1]) / 2, 3.1 * s), (neck[0] - 0.4 * s, neck[1] + 2.0 * s, 3.5 * s)], cloth, z=0,
               mid=2.1, part=40)
        c.cloth([(hip[1] - 0.6 * s, hip[0] - 3.0 * s, hip[0] + 3.0 * s), (hip[1] + 3.0 * s, hip[0] - 3.5 * s, hip[0] + 3.5 * s)], cloth, z=3, mid=1.7, part=42)
        c.limb([(hip[0] - 2.6 * s, hip[1] - 0.7 * s, 0.6 * s), (hip[0] + 2.6 * s, hip[1] - 0.7 * s, 0.6 * s)], cloth, z=6, mid=0.4, part=43)
    # head
    hx, hy = neck[0] + (1.0 if hunched else 0.4) * s, neck[1] - 2.6 * s
    c.limb([(neck[0], neck[1] + 1 * s, 1.5 * s), (hx, hy + 1 * s, 1.5 * s)], flesh, z=1, mid=1.6, part=50)
    c.ball(hx, hy, 3.5 * s, 3.4 * s, flesh, z=5, mid=2.4, part=51)
    c.ball(hx + 1.3 * s, hy + 1.6 * s, 2.2 * s, 1.8 * s, flesh, z=5.5, mid=2.3, part=51)
    if helm:
        r = [darker(helm, 0.5), darker(helm, 0.25), helm, lighter(helm, 0.3), lighter(helm, 0.6)]
        c.ball(hx - 0.2 * s, hy - 0.9 * s, 3.9 * s, 3.4 * s, r, z=5.6, mid=2.2, part=52)
        c.limb([(hx - 3.6 * s, hy + 0.3 * s, 0.75 * s), (hx + 3.7 * s, hy + 0.3 * s, 0.75 * s)], r, z=9, mid=3.0, part=53)
        c.limb([(hx - 0.6 * s, hy - 4.0 * s, 0.8 * s), (hx - 4.0 * s, hy - 5.4 * s, 0.55)], r, z=8, mid=1.6, part=54)
    if hood:
        r = grow(hood)
        c.ball(hx - 0.5 * s, hy - 0.2 * s, 4.3 * s, 4.2 * s, r, z=6, mid=2.5, part=56)
        c.limb([(hx - 1.6 * s, hy - 3.4 * s, 1.7 * s), (hx - 4.0 * s, hy - 4.6 * s, 0.7)], r, z=6, mid=2.3, part=56)
        c.ball(hx + 1.4 * s, hy + 0.6 * s, 2.5 * s, 2.5 * s, [INK], z=9, mid=0, part=57)
    if sack:
        r = grow(sack)
        c.ball(neck[0] - 5.4 * s, neck[1] + 3.2 * s, 3.8 * s, 4.3 * s, r, z=10, mid=2.4, look=rough(0.4, 2.5, 17), part=58)
        c.limb([(neck[0] - 4.6 * s, neck[1] - 1.6 * s, 1.0 * s), (neck[0] - 1.6 * s, neck[1] + 0.4 * s, 0.8)], r, z=11, mid=2.0, part=59)
    if horns:
        for (dx, z) in ((-1.4, 9), (1.8, 3)):
            c.limb([(hx + dx * s, hy - 2.6 * s, 0.95 * s), (hx + (dx * 1.8) * s, hy - 4.6 * s, 0.75 * s), (hx + (dx * 1.4 + 0.6) * s, hy - 6.4 * s, 0.55)], P.BONE, z=z, mid=2.8, part=55 + z)
    # near arm
    c.limb([(sh[0] - 1.4 * s, sh[1] + 0.2 * s, 1.75 * s * thin), elbow + (1.4 * s * thin,), hand + (1.15 * s * thin,)], cloth if not bony else flesh, z=8, mid=2.4, part=60)
    c.ball(hand[0], hand[1], 1.35 * s, 1.3 * s, flesh, z=9, mid=2.5, part=61)
    p = c.done(line=0.45)
    # eyes: two sparks, or two dark dots
    y = int(round(hy + 0.2 * s + (0.9 * s if helm else 0)))
    x = int(round(hx + 0.9 * s))
    gap = 3 if s > 1.05 else 2
    if bony:
        for q in (0, gap):
            p.set(x + q, y, INK)
            p.set(x + q, y + 1, INK)
            if glow_eyes:
                p.set(x + q, y, glow_eyes)
        p.hline(x - 1, x + gap, y + 3, P.BONE[1])
    else:
        for q in (0, gap):
            p.set(x + q, y, glow_eyes or INK)
        if glow_eyes and not hood:
            p.hline(x - 1, x + gap, y - 1, darker(flesh[1], 0.35))
    hold(p, weapon, hand, s, pose)
    p.at = {"head": (hx, hy), "hand": hand, "chest": (neck[0], neck[1] + 3 * s), "eye": (x, y), "s": s}
    return p


def hold(p, weapon, hand, s, pose):
    """Puts a weapon into a hand."""
    x, y = hand
    if weapon in ("sword", "dagger"):
        n = (9.5 if weapon == "sword" else 5) * s
        a = {0: -1.05, 1: -1.0, "wind": -2.3, "act": -0.12}[pose]
        ca, sa = math.cos(a), math.sin(a)
        for k in range(int(n * 1.3)):
            t = k / 1.3
            q = P.STONE[5] if t > n - 1.5 else P.STONE[4]
            dot(p, x + ca * (t + 1.2), y + sa * (t + 1.2), q)
            if weapon == "sword" and t < n - 1.2:
                dot(p, x + ca * (t + 1.2) - sa * 0.9, y + sa * (t + 1.2) + ca * 0.9, P.STONE[3])
        for k in (-1.6, -0.8, 0, 0.8, 1.6):
            dot(p, x + ca * 1.1 - sa * k * s, y + sa * 1.1 + ca * k * s, P.GOLD[2])
        dot(p, x - ca * 1.4, y - sa * 1.4, P.WOOD[2])
        edge(p)
    elif weapon == "bow":
        bend = 2.6 if pose == "wind" else 1.6
        for k in range(-6, 7):
            t = k / 6.0
            dot(p, x + 1.2 + bend * (1 - t * t), y + k * s * 0.95, P.WOOD[3] if abs(k) < 5 else P.WOOD[4])
        pull = -2.5 * s if pose == "wind" else 0
        for k in range(-5, 6):
            dot(p, x + 1.0 + pull * (1 - abs(k) / 5.5), y + k * s * 0.95, rgba("e6dcc8"))
        if pose == "wind":
            for k in range(7):
                dot(p, x + 1 + pull + k, y, P.WOOD[4] if k < 6 else P.STONE[5])
        edge(p)
    elif weapon == "bell":
        by = y + 2
        for k in range(5):
            half = (1, 1, 2, 2, 3)[k]
            for xx in range(-half, half + 1):
                dot(p, x + xx, by + k, P.GOLD[3] if xx < 0 else P.GOLD[2] if xx < half else P.GOLD[1])
        dot(p, x - 1, by + 1, P.GOLD[4])
        dot(p, x, by + 5, P.GOLD[0])
        edge(p)
    elif weapon == "staff":
        lean = {0: 0.04, 1: 0.08, "wind": -0.3, "act": 0.55}[pose]
        for k in range(int(-10 * s), int(7 * s)):
            dot(p, x - k * lean, y + k, P.WOOD[3] if k % 5 else P.WOOD[2])
        tx, ty = x + 10 * s * lean, y - 10 * s
        for (dx, dy, q) in ((0, -1, P.TEAL[5]), (0, 0, P.TEAL[4]), (-1, 0, P.TEAL[3]), (1, 0, P.TEAL[3]), (0, 1, P.TEAL[2])):
            dot(p, tx + dx, ty + dy, q)
        edge(p)


def edge(p):
    """Draws the outline again after something was added outside of it."""
    src = {(x, y) for y in range(p.h) for x in range(p.w) if p.p[x, y][3] and p.p[x, y] != INK}
    for (x, y) in src:
        for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if 0 <= x + dx < p.w and 0 <= y + dy < p.h and p.p[x + dx, y + dy][3] == 0:
                p.p[x + dx, y + dy] = INK


# --- on four ----------------------------------------------------------------------------------------

def quadruped(ramp, pose, w=22, h=16, kind="fox"):
    """Foxes, hounds, deer, boars and a crocodile."""
    s = w / 26.0
    room = int(7 * s) if kind in ("deer", "stag") else 0
    c = Clay(w + 14 + 2 * int(6 * s), h + 12 + room)
    coat = grow(ramp)
    act, wind, walk = pose == "act", pose == "wind", pose == 1
    g = h + 9.2 + room
    cx = c.w / 2.0 - 1.5 * s
    deer, gator, boar = kind in ("deer", "stag"), kind == "gator", kind == "boar"
    tip = (0, 0)
    legs = (9.5 if deer else 4.2 if gator else 5.6 if boar else 7.2) * s
    girth = (3.3 if deer else 3.6 if gator else 5.0 if boar else 3.6) * s
    long = (7.2 if not gator else 8.5) * s
    crouch = 1.6 * s if wind else 0
    top = g - legs - girth * 0.8 + crouch - (0.6 * s if walk else 0)
    hipx, chx = cx - long, cx + long * 0.86 + (1.5 * s if act else 0)
    look = fur(0.2, 0.55, 3, long=4, wide=1.4) if kind in ("fox", "wolf", "dog", "wolf_ice", "thorn", "boar") else scales(0.8, 4, 3) if gator else None
    for i, (x0, near) in enumerate(((hipx, 0), (hipx + 1.4 * s, 1), (chx - 0.8 * s, 0), (chx + 0.6 * s, 1))):
        hind = i < 2
        far = i % 2 == 1
        sw = 0
        if walk:
            sw = (2.6 if (i in (0, 3)) else -2.4) * s
        elif act:
            sw = (-3.6 if hind else 4.2) * s
        up = 1.4 * s if walk and i in (1, 2) else 1.2 * s if act and not hind else 0
        fx, fy = x0 + sw, g - 0.7 * s - up - (0.7 * s if far else 0)
        kx, ky = joint(x0, top + girth * 0.4, fx, fy, legs * 0.62, legs * 0.62, -1 if hind else 1)
        mid = 1.5 if far else 2.3
        z = -4 if far else 4
        r = (0.95 if deer else 1.5 if gator or boar else 1.2) * s
        c.limb([(x0, top + girth * 0.3, r * 1.9), (kx, ky, r * 1.05)], coat, z=z, mid=mid, part=10 + i)
        c.limb([(kx, ky, r), (fx, fy, r * 0.8)], coat, z=z, mid=mid, part=10 + i)
        c.limb([(fx, fy, max(0.75, r * 0.9)), (fx + 1.0 * s, fy + 0.2, max(0.7, r * 0.8))], coat if not deer else [INK, darker(ramp[0], 0.4)], z=z + 1, mid=mid + 0.4 if not deer else 1, part=20 + i)
    c.limb([(hipx, top + 0.6 * s, girth * 0.95), (cx, top + 0.8 * s, girth * 0.9), (chx, top, girth * 1.08)], coat, z=0, mid=2.2, look=look, part=30)
    # tail
    if gator:
        c.limb([(hipx - 1 * s, top + 0.6 * s, girth * 0.8), (hipx - 7 * s, top + 2.4 * s, 1.6 * s), (hipx - 11 * s, top + (0.5 if walk else 2.5) * s, 0.6)], coat, z=-1, mid=2.0, look=look, part=31)
    elif deer:
        c.limb([(hipx - 2.6 * s, top - 1.2 * s, 1.0 * s), (hipx - 4.0 * s, top - 0.4 * s, 0.7)], coat, z=1, mid=4.0, part=31)
    elif boar:
        c.limb([(hipx - 4 * s, top - 1 * s, 0.6), (hipx - 5.6 * s, top - 2.4 * s, 0.6), (hipx - 6 * s, top - 0.8 * s, 0.6)], coat, z=1, mid=1.6, part=31)
    else:
        bush = 1.9 if kind in ("fox", "thorn") else 1.3
        wag = -1.6 if walk else -3 if act else 1.5 if wind else 0
        c.limb([(hipx - 2 * s, top - 0.4 * s, 1.1 * s), (hipx - 5.4 * s, top - 1.6 * s + wag * 0.4 * s, bush * s), (hipx - 8.6 * s, top - 4.6 * s + wag * s, 0.65)], coat, z=-1, mid=2.7, look=look, part=31)
        tip = (hipx - 8.2 * s, top - 4.2 * s + wag * s)
    # neck and head
    low = 4.5 * s if wind else 2.5 * s if act else 0
    if deer:
        hx, hy = chx + (5.0 + (2.5 if act or wind else 0)) * s, top - 7.4 * s + low * 1.4
    elif gator:
        hx, hy = chx + 5.2 * s, top - 0.4 * s
    elif boar:
        hx, hy = chx + 4.6 * s, top + 0.6 * s + low * 0.3
    else:
        hx, hy = chx + (4.6 + (1.2 if act else 0)) * s, top - 3.8 * s + low * 0.8
    c.limb([(chx - 0.6 * s, top - 0.6 * s, girth * (0.8 if deer else 0.95)), (hx - 0.8 * s, hy + 0.6 * s, (1.7 if deer else 2.5) * s)], coat, z=1.5, mid=2.3, look=look, part=32)
    hr = (2.1 if deer else 2.9 if boar else 2.6) * s
    c.ball(hx, hy, hr, hr * 0.92, coat, z=5, mid=2.5, part=40)
    jaw = 1.6 * s if act else 0
    snout = (4.0 if deer else 8.0 if gator else 3.8 if boar else 4.6) * s
    drop = (1.6 if deer else 0.9) * s
    if act or gator:
        c.limb([(hx + 0.6 * s, hy + 1.6 * s, 1.2 * s), (hx + snout * 0.9, hy + drop + 1.0 * s + jaw, 0.75 * s)], coat, z=4, mid=1.6, part=42)
    c.limb([(hx + 1 * s, hy + 0.5 * s, (1.4 if deer else 2.2 if boar else 1.75) * s), (hx + snout, hy + drop - (jaw * 0.5), (0.9 if deer else 1.7 if boar else 1.15) * s)], coat, z=5.2, mid=2.7, part=40)
    if not gator:
        for (dx, z) in ((-1.4, 9), (0.2, 3)):
            tall = (3.0 if deer else 2.4 if boar else 4.2) * s * (0.6 if act or wind else 1)
            c.slab([(hx + (dx - 1.1) * s, hy - 1.2 * s), (hx + (dx + 1.1) * s, hy - 1.6 * s), (hx + (dx - 0.9 - (1.2 if deer else 0)) * s, hy - 1.4 * s - tall)], coat, z=z, mid=2.7 if z > 5 else 1.6, across=0.8, part=43 + z)
    if deer:
        bone = P.BONE if kind == "deer" else [rgba("8aa8c8"), rgba("b8d4ec"), rgba("e0f2ff"), W, W]
        for (side, z) in ((-1, 10), (1, 2)):
            c.limb([(hx + side * 0.6 * s, hy - 1.6 * s, 0.75), (hx + (side * 2.6 - 1.4) * s, hy - 5.0 * s, 0.75), (hx + (side * 3.4 - 0.6) * s, hy - 9.0 * s, 0.6)], bone, z=z, mid=2.8 if z > 5 else 1.8, part=60 + z)
            for t in (0.45, 0.8):
                x, y = hx + (side * 3.0 - 1.2) * s * t + side * 0.6 * s, hy - 1.6 * s - 7 * s * t
                c.limb([(x, y, 0.6), (x + (side * 1.9 + 0.6) * s, y - 2.0 * s, 0.55)], bone, z=z, mid=2.8 if z > 5 else 1.8, part=60 + z)
    ridge = {"thorn": [P.GRASS[2], P.GRASS[4], P.GRASS[5]], "wolf": [coat[1], coat[3], coat[4]], "wolf_ice": [P.ICE[1], P.ICE[3], P.ICE[4]], "gator": [coat[0], coat[3], coat[4]],
             "boar": [rgba("1f3a22"), P.GRASS[3], P.GRASS[4]]}.get(kind)
    if ridge:
        n = 6
        for k in range(n):
            t = k / (n - 1.0)
            x = hipx - 0.5 * s + (chx + 1.5 * s - hipx) * t
            y = top - girth * 0.72 - (0.4 * s if 0 < k < n - 1 else 0)
            tall = (2.0 if gator else 3.6 if kind == "boar" else 3.0) * s
            c.slab([(x - 1.2 * s, y + 1), (x + 1.0 * s, y + 1), (x - 1.0 * s, y - tall + (k % 2) * 0.8)], ridge, z=7, mid=1.6 - (k % 2) * 0.7, part=70 + k)
    p = c.done(line=0.45)
    ex, ey = int(round(hx + 0.9 * s)), int(round(hy - 0.5 * s))
    lit = {"stag": rgba("5ab8ff"), "wolf_ice": rgba("2a78c8"), "wolf": P.RED[4], "gator": P.LANTERN[4]}.get(kind)
    p.set(ex, ey, lit or INK)
    if lit:
        p.set(ex + 1, ey, INK)
    nx, ny = int(round(hx + snout + 0.3 * s)), int(round(hy + drop - jaw * 0.5 - 0.6))
    p.set(nx, ny, INK if not deer or kind == "deer" else rgba("5c6a92"))
    if act and not deer:
        for k in range(2):
            p.set(int(round(hx + snout * (0.45 + k * 0.3))), int(round(hy + drop + 1.0 * s)), W)
    if gator:
        for k in range(5):
            p.set(int(round(hx + 2.4 * s + k * 1.6)), int(round(hy + drop + 0.8 * s)), W if k % 2 == 0 else coat[0])
    if boar:
        for k in range(3):
            p.set(int(round(hx + 2.6 * s)), int(round(hy + 1.4 * s - k)), P.BONE[4])
    p.at = {"eye": (ex, ey), "tail": tip, "back": (cx, top - girth), "s": s}
    return p


# --- on six or eight ----------------------------------------------------------------------------------

def bug(ramp, pose, w=16, h=12, legs=6, shell=True, eyes=P.RED[4]):
    """Beetles with six legs and a seam, spiders with eight and none."""
    s = w / 16.0
    spider = legs > 6 or not shell
    c = Clay(w + (18 if spider else 10), h + (10 if spider else 8))
    r = grow(ramp)
    dark = [darker(q, 0.3) for q in r]
    act, wind, walk = pose == "act", pose == "wind", pose == 1
    g = c.h - 2.8
    cx = c.w / 2.0 + (1.6 * s if act else -0.6 * s if wind else 0)
    by = g - (4.6 if spider else 3.6) * s - (0.5 if walk else 0) + (0.8 * s if wind else 0)
    n = legs // 2
    for side, z in ((1, -4), (-1, 6)):
        for k in range(n):
            t = k / (n - 1.0) * 2 - 1
            step = (0.9 if (k + (side > 0) + walk) % 2 else -0.7) if pose in (0, 1) else 0.4
            root = (cx + t * 3.0 * s, by + 0.8 * s)
            foot = (cx + t * (9.4 if spider else 5.8) * s + step * s, g - (0.4 if side < 0 else 1.9 * s))
            if spider:
                knee = (cx + t * 7.0 * s + step * 0.4 * s, by - (4.6 - abs(t) * 1.2) * s + (1.2 * s if side < 0 else -0.6 * s))
            else:
                knee = ((root[0] + foot[0]) / 2 + t * 1.4 * s, by - 0.7 * s + (0.6 if side < 0 else 0))
            if act and k == n - 1:
                foot, knee = (foot[0] + 1.5 * s, by - 2.5 * s), (knee[0] + 1 * s, by - 5 * s)
            tone = r if spider else dark
            c.limb([root + (0.8 * s,), knee + (0.75 * s,)], tone, z=z, mid=2.6 if side < 0 else 1.3, part=10 + k + (side > 0) * 10)
            c.limb([knee + (0.7 * s,), foot + (0.55,)], tone, z=z, mid=2.2 if side < 0 else 1.0, part=10 + k + (side > 0) * 10)
    hx, hy = cx + 4.6 * s, by - 0.2 * s
    if shell and not spider:
        c.ball(cx - 0.8 * s, by - 0.8 * s, 5.4 * s, 4.0 * s, r, z=3, mid=2.5, shine=0.9, part=40)
    else:
        c.ball(cx - 2.6 * s, by - 2.2 * s, 4.2 * s, 3.7 * s, r, z=2, mid=2.4, look=fur(1.2, 0.7, 5, long=3), shine=0.5, part=40)
        c.ball(cx + 1.8 * s, by - 0.4 * s, 2.5 * s, 2.1 * s, r, z=3.4, mid=2.3, part=41)
        hx = cx + 3.8 * s
    c.ball(hx, hy, 2.3 * s, 2.1 * s, dark if shell else r, z=4.5, mid=2.4, part=42)
    p = c.done(line=0.45)
    if shell and spider:
        # plates over the abdomen of the big ones
        for k in range(3):
            for q in range(int(-3 * s), int(3.4 * s)):
                dot(p, cx - 2.6 * s + q, by - 4.6 * s + k * 1.9 * s + abs(q) * 0.25, r[3] if k == 0 else dark[1])
    elif shell:
        # the seam between the wing cases and a gleam on them
        for k in range(int(9.5 * s)):
            x = cx - 5.6 * s + k
            y = by - 0.8 * s - 0.6 * s * math.sin(k / (9.5 * s) * math.pi)
            dot(p, x, y, dark[1])
        for t in (-2.5, 0.6):
            for k in range(3):
                dot(p, cx + t * s, by - 3.6 * s + k + abs(t) * 0.3, dark[2])
    x, y = int(round(hx + 0.8 * s)), int(round(hy - 0.4))
    p.set(x, y, eyes)
    p.set(x + max(1, int(round(1.2 * s))), y, eyes)
    if not shell:
        p.set(x, y - 1, darker(eyes, 0.3))
        p.set(x + max(1, int(round(1.2 * s))), y + 1, darker(eyes, 0.3))
    for k in (0, 2):
        # jaws
        q = 1 if act else 0
        p.set(int(round(hx + 1.6 * s + k * 0.4)) + q, int(round(hy + 1.8 * s)), P.BONE[4] if not shell else INK)
    if shell:
        for k in range(int(2 + s)):
            p.set(int(round(hx + 1.4 * s + k)), int(round(hy - 2.2 * s - k)), INK)
    return p


# --- in the air ---------------------------------------------------------------------------------------

def flyer(ramp, pose, w=18, h=14, kind="bat"):
    """Bats, moths and small dragons, seen from the front."""
    s = w / 18.0
    c = Clay(w + 12, h + 14)
    r = grow(ramp)
    lift = {0: 0.65, 1: -0.55, "wind": 0.9, "act": -0.8}[pose]
    cx, cy = (w + 12) / 2.0, h / 2.0 + 5 + (0.8 if pose == 1 else 0) + (1.5 if pose == "act" else 0)
    if kind == "moth":
        light = grow(ramp[1:] if len(ramp) > 4 else ramp)
        for side in (-1, 1):
            def wing(dx, dy, rx, ry, a, z, mid, part):
                x, y = cx + side * dx * s, cy + dy * s
                c.ball(x, y, rx * s, ry * s, light, z=z, rz=1.2, turn=side * a, mid=mid, gain=1.4,
                       look=lambda xx, yy: np.where(np.hypot(xx - x, yy - y) < 1.4 * s, -1.9, np.where(np.hypot(xx - x, yy - y) < 2.4 * s, 0.7, 0)) + np.where(np.sin((np.hypot(xx - cx, yy - cy)) * 1.5 / s) > 0.6, -0.4, 0), part=part)
            wing(5.6, -2.4 - lift * 2.6, 5.0, 3.6, -0.45 - lift * 0.6, 0, 3.0, 10 + side)
            wing(4.4, 3.0 - lift * 1.0, 3.4, 2.8, 0.6 - lift * 0.4, -1, 2.5, 20 + side)
        c.limb([(cx, cy - 2.0 * s, 1.5 * s), (cx, cy + 4.4 * s, 0.9 * s)], r, z=4, mid=1.6, look=plates(0.6, 2), part=30)
        c.ball(cx, cy - 3.0 * s, 1.9 * s, 1.8 * s, r, z=6, mid=2.4, part=31)
        p = c.done(line=0.4)
        for side in (-1, 1):
            for k in range(int(4 * s)):
                dot(p, cx - 0.5 + side * (1 + k * 0.7), cy - 4.8 * s - k, r[-1])
            dot(p, cx - 0.5 + side * 1.1, cy - 3.4 * s, INK)
        return p
    # membranes: an arm, long fingers and skin between them
    for side in (-1, 1):
        shoulder = (cx + side * 1.6 * s, cy - 0.8 * s)
        elbow = (cx + side * 5.0 * s, cy - (1.0 + lift * 4.4) * s)
        tip = (cx + side * 10.4 * s, cy + (0.6 - lift * 5.0) * s)
        ends = [tip, (cx + side * 7.6 * s, cy + (3.6 - lift * 2.6) * s), (cx + side * 4.6 * s, cy + (4.2 - lift * 1.0) * s), (cx + side * 1.8 * s, cy + 3.0 * s)]
        hollow = [((a[0] + b[0]) / 2, (a[1] + b[1]) / 2 - 1.3 * s) for a, b in zip(ends, ends[1:])]
        outline = [shoulder, elbow, ends[0], hollow[0], ends[1], hollow[1], ends[2], hollow[2], ends[3]]
        c.slab(outline, r, z=-2, mid=1.6 if side < 0 else 1.2, down=0.6, part=10 + side)
        for e in ends[:3]:
            c.limb([elbow + (0.6,), e + (0.55,)], r, z=0, mid=2.7, part=20 + side)
        c.limb([shoulder + (1.0 * s,), elbow + (0.75 * s,)], r, z=1, mid=3.0, part=20 + side)
    c.ball(cx, cy + 0.8 * s, 2.7 * s, 3.2 * s, r, z=2, mid=2.2, look=fur(1.5, 0.6, 7, long=3), part=30)
    if kind == "dragon":
        c.limb([(cx - 0.6 * s, cy + 2.6 * s, 1.5 * s), (cx - 4.4 * s, cy + 5.0 * s, 1.1 * s), (cx - 7.4 * s, cy + 3.6 * s, 0.6)], r, z=1, mid=2.3, part=31)
        c.limb([(cx + 0.8 * s, cy - 1.2 * s, 1.6 * s), (cx + 3.4 * s, cy - 3.6 * s, 1.5 * s)], r, z=4, mid=2.6, part=32)
        c.ball(cx + 4.2 * s, cy - 4.0 * s, 2.0 * s, 1.7 * s, r, z=6, mid=2.8, part=33)
        c.limb([(cx + 4.6 * s, cy - 3.6 * s, 1.2 * s), (cx + 7.2 * s, cy - 2.8 * s, 0.8 * s)], r, z=6, mid=2.9, part=33)
        c.limb([(cx + 3.2 * s, cy - 5.2 * s, 0.7), (cx + 1.4 * s, cy - 7.6 * s, 0.55)], P.BONE, z=8, mid=3.0, part=34)
        p = c.done(line=0.4)
        dot(p, cx + 4.6 * s, cy - 4.4 * s, P.LANTERN[5])
        return p
    c.ball(cx, cy - 2.4 * s, 2.5 * s, 2.2 * s, r, z=5, mid=2.6, part=32)
    for side in (-1, 1):
        c.slab([(cx + side * 0.4 * s, cy - 3.6 * s), (cx + side * 2.4 * s, cy - 3.2 * s), (cx + side * 2.4 * s, cy - 7.0 * s)], r, z=6, mid=2.6, part=33 + side)
    p = c.done(line=0.4)
    for side in (-1, 1):
        dot(p, cx - 0.5 + side * 1.0 * s, cy - 2.8 * s, P.RED[4])
        dot(p, cx - 0.5 + side * 0.6 * s, cy - 0.9 * s, W)
    return p


# --- soft things ----------------------------------------------------------------------------------------

def slime(ramp, pose, w=16, h=13, kind="blob"):
    s = w / 16.0
    c = Clay(w + 8, h + 10)
    r = grow(ramp, 6)
    q = {0: 0.0, 1: 0.35, "wind": 1.0, "act": -0.9}[pose]
    g = h + 7.0
    cx = (w + 8) / 2.0
    rx, ry = (6.4 + q * 1.3) * s, (5.4 - q * 1.4) * s
    cy = g - ry + 0.6
    if kind == "frog":
        for side in (-1, 1):
            c.limb([(cx + side * 4.4 * s, g - 3 * s, 2.0 * s), (cx + side * 6.4 * s, g - 1.0 * s, 1.0 * s)], r, z=3, mid=2.4, part=10 + side)
            c.limb([(cx + side * 2.4 * s, g - 1.6 * s, 0.9 * s), (cx + side * 3.4 * s, g - 0.4 * s, 0.8 * s)], r, z=6, mid=2.8, part=12 + side)
        c.ball(cx, cy + 0.6, rx * 0.92, ry * 0.9, r, z=0, mid=2.8, look=rough(0.6, 2.6, 9), part=20)
        c.ball(cx, cy + 2.0 * s, rx * 0.7, ry * 0.5, r, z=2, mid=4.2, part=21)
        for side in (-1, 1):
            c.ball(cx + side * 3.0 * s, cy - ry * 0.72, 2.1 * s, 2.0 * s, r, z=5, mid=3.2, part=22 + side)
        p = c.done(line=0.4)
        for side in (-1, 1):
            x, y = int(round(cx + side * 3.0 * s - 0.5)), int(round(cy - ry * 0.78))
            p.set(x, y, P.LANTERN[4])
            p.set(x + 1, y, INK)
            p.set(x, y + 1, P.LANTERN[3])
            p.set(x + 1, y + 1, INK)
        for k in range(int(-3.6 * s), int(4.4 * s)):
            dot(p, cx - 0.5 + k, cy + 0.6 + 0.12 * abs(k), r[0])
        if pose == "act":
            for k in range(3):
                p.hline(int(cx - 2 * s), int(cx + 1.6 * s), int(cy + 1.6 + k), rgba("7a2040") if k else r[0])
        return p
    if kind == "snow":
        c.ball(cx - 0.4, g - 4.0 * s, (5.6 + q) * s, (4.4 - q * 0.6) * s, r, z=0, mid=3.4, look=rough(0.4, 3, 11), part=20)
        c.ball(cx + 0.8 * s, g - (9.6 - q * 1.6) * s, 3.7 * s, 3.5 * s, r, z=3, mid=3.8, part=21)
        p = c.done(line=0.35)
        hy = g - (9.6 - q * 1.6) * s
        for dx in (0.6, 3.0):
            dot(p, cx + dx * s, hy - 0.8 * s, INK)
        for k in range(3):
            dot(p, cx + 2.2 * s + k, hy + 0.6 * s, P.EMBER[4])
        for (side, n) in ((-1, 5), (1, 5)):
            up = -1.0 if pose == "act" else 0.55 if pose != "wind" else 1.2
            for k in range(int(n * s)):
                dot(p, cx + side * (5.4 * s + k), g - 5.0 * s - k * up, P.WOOD[2])
        for k in range(2):
            dot(p, cx + 1.6 * s, g - (5.6 - k * 2.4) * s, INK)
        edge(p)
        return p
    c.ball(cx, cy, rx, ry, r, z=0, mid=2.8, gain=2.8, part=20)
    c.ball(cx, g - 0.6, rx * 1.06, 1.5 * s, r, z=-1, rz=1, mid=1.9, part=21)
    p = c.done(line=0.3)
    # it is clear enough to look into: a light rim, a dark heart, two bubbles
    for (dx, dy, k) in ((-2.6, -2.2, 5), (-1.6, -2.7, 5), (-3.2, -1.2, 5), (3.6, 1.6, 4), (2.8, 2.6, 4)):
        dot(p, cx + dx * s * (1 + q * 0.15), cy + dy * s * (1 - q * 0.15), r[k])
    for (dx, dy) in ((-1.0, 1.8), (0.4, 2.4)):
        dot(p, cx + dx * s, cy + dy * s, r[1])
    for dx in (0.8, 3.4):
        x, y = int(round(cx + dx * s)), int(round(cy - 0.8 * s))
        p.set(x, y, INK)
        p.set(x, y + 1, INK)
        p.set(x, y - 1, W)
    if pose == "act":
        p.hline(int(cx + 1.4 * s), int(cx + 3.0 * s), int(cy + 1.6 * s), INK)
    return p


# --- stone, straw and clockwork -------------------------------------------------------------------------

def golem(ramp, pose, w=20, h=22, core=P.LANTERN[5], crystal=False):
    """Big shoulders, small head, a light in the chest."""
    s = h / 22.0
    c = Clay(w + 16, h + 11)
    r = grow(ramp, 6)
    act, wind, walk = pose == "act", pose == "wind", pose == 1
    g = h + 8.0
    cx = (w + 16) / 2.0
    bob = 0.8 * s if walk else 0
    look = rough(0.7, 3.2, 13)
    for side in (-1, 1):
        up = 1.4 * s if walk and side < 0 else 0
        c.limb([(cx + side * 3.0 * s, g - 7 * s, 2.7 * s), (cx + side * 3.6 * s, g - 2.0 * s - up, 2.5 * s)], r, z=-2 + side, mid=2.0, look=look, part=10 + side)
        c.limb([(cx + side * 3.4 * s, g - 1.1 * s - up, 2.0 * s), (cx + side * 4.6 * s, g - 1.0 * s - up, 1.8 * s)], r, z=1 + side, mid=2.5, part=12 + side)
    body = (cx + (1.0 * s if act else 0), g - 12.4 * s + bob + (0.8 * s if wind or act else 0))
    c.limb([(body[0], body[1] + 4.0 * s, 4.4 * s), (body[0], body[1] - 0.4 * s, 6.0 * s)], r, z=0, mid=2.6, look=look, part=20)
    c.ball(body[0], body[1] - 7.0 * s, 3.1 * s, 2.9 * s, r, z=4, mid=3.2, look=rough(0.4, 2.4, 14), part=21)
    c.limb([(body[0] - 2.4 * s, body[1] - 7.6 * s, 0.9 * s), (body[0] + 2.6 * s, body[1] - 7.6 * s, 0.9 * s)], r, z=6, mid=3.9, part=22)
    c.ball(body[0], body[1], 2.5 * s, 2.5 * s, [darker(core, 0.7), darker(core, 0.35), core, mix(core, W, 0.6), W], z=7, rz=1.5, mid=2.4, gain=1.6, part=23)
    for side in (-1, 1):
        sh = (body[0] + side * 6.2 * s, body[1] - 3.2 * s)
        if act:
            el, ha = (sh[0] + side * 2.6 * s, sh[1] + 5.0 * s), (sh[0] + side * 0.2 * s + 1.2 * s, sh[1] + 10.2 * s)
        elif wind:
            el, ha = (sh[0] + side * 3.0 * s, sh[1] - 2.6 * s), (sh[0] + side * 1.8 * s, sh[1] - 8.0 * s)
        else:
            sw = side * (1.0 if walk else 0) * s
            el, ha = (sh[0] + side * 2.0 * s, sh[1] + 4.4 * s), (sh[0] + side * 1.8 * s + sw, sh[1] + 9.0 * s)
        c.limb([sh + (2.2 * s,), el + (2.0 * s,), ha + (2.4 * s,)], r, z=5, mid=2.4 if side < 0 else 2.0, look=look, part=30 + side)
        c.ball(sh[0], sh[1] - 0.6 * s, 3.2 * s, 2.8 * s, r, z=6, mid=3.1 if side < 0 else 2.6, look=look, part=32 + side)
        c.ball(ha[0], ha[1], 2.8 * s, 2.6 * s, r, z=8, mid=2.9 if side < 0 else 2.5, look=look, part=34 + side)
    if crystal:
        for (dx, tall, z) in ((-5.6, 6.5, 12), (-2.6, 4.5, 11), (5.4, 6.0, 12), (2.8, 4.0, 11)):
            x, y = body[0] + dx * s, body[1] - 5.0 * s
            c.slab([(x - 1.4 * s, y + 1 * s), (x + 0.2 * s, y + 1.4 * s), (x + dx * 0.18 * s, y - tall * s)], P.CRYSTAL, z=z, mid=3.6, part=40 + int(dx))
            c.slab([(x + 0.2 * s, y + 1.4 * s), (x + 1.6 * s, y + 0.8 * s), (x + dx * 0.18 * s, y - tall * s)], P.CRYSTAL, z=z, mid=2.0, part=50 + int(dx))
    p = c.done(line=0.45)
    y = int(round(body[1] - 6.6 * s))
    for dx in (-1.3, 1.5):
        x = int(round(body[0] + dx * s - 0.5))
        p.set(x, y, core)
        p.set(x, y - 1, INK)
    p.at = {"head": (body[0], body[1] - 7.0 * s), "chest": body, "s": s}
    return p


def serpent(ramp, pose, w=22, h=12, lure=None):
    """Eels and leeches: a wave with a face."""
    s = w / 22.0
    c = Clay(w + 10, h + 12)
    r = grow(ramp)
    ph = {0: 0.0, 1: 1.6, "wind": 0.6, "act": 3.0}[pose]
    g = h / 2.0 + 7
    pts = []
    n = 15
    for k in range(n):
        t = k / (n - 1.0)
        x = 3 + t * (w - 1) * (0.88 if pose == "wind" else 1.0)
        y = g + math.sin(t * 5.6 + ph) * 2.8 * s * (1 - 0.3 * t) - (3.0 * s * max(0, t - 0.6) / 0.4 if pose == "wind" else 0)
        pts.append((x, y, (0.7 + 2.0 * min(1, t * 1.6)) * s))
    c.limb(pts, r, z=0, mid=2.3, look=lambda x, y: np.where(np.floor(x) % 3 == 0, -0.55, 0.1), part=10)
    hx, hy = pts[-1][0], pts[-1][1]
    c.ball(hx, hy, 3.1 * s, 2.7 * s, r, z=2, mid=2.7, part=11)
    for k in (4, 7, 10):
        x, y, q = pts[k]
        c.slab([(x - 1.6 * s, y - q + 1), (x + 1.4 * s, y - q + 1), (x - 1.0 * s, y - q - 2.2 * s)], r, z=1, mid=3.4, part=20 + k)
    if lure:
        c.limb([(hx - 0.5 * s, hy - 2.2 * s, 0.6), (hx + 1.6 * s, hy - 5.4 * s, 0.55), (hx + 3.8 * s, hy - 5.8 * s, 0.55)], r, z=5, mid=1.8, part=30)
    p = c.done(line=0.4)
    x, y = int(round(hx + 0.8 * s)), int(round(hy - 0.8 * s))
    p.set(x, y, W)
    p.set(x + 1, y, INK)
    if pose == "act":
        for k in range(3):
            p.set(x + k, y + 2 + (k == 2), rgba("7a2040"))
        p.set(x + 1, y + 3, W)
    else:
        p.hline(x, x + 2, y + 2, r[0])
    if lure:
        lx, ly = int(round(hx + 4.2 * s)), int(round(hy - 5.2 * s))
        for (dx, dy, q) in ((0, 0, W), (1, 0, lure), (0, 1, lure), (1, 1, darker(lure, 0.25)), (-1, 0, lure), (0, -1, lure)):
            p.set(lx + dx, ly + dy, q)
        edge(p)
    return p


def mushroom_foe(ramp, pose):
    c = Clay(26, 27)
    r, stem = grow(ramp, 6), grow(P.BONE)
    q = {0: 0.0, 1: 0.6, "wind": 1.8, "act": -1.4}[pose]
    cx, g = 13.0, 24.2
    for side in (-1, 1):
        up = 1.0 if pose == 1 and side < 0 else 0
        c.limb([(cx + side * 1.8, g - 2.4, 1.3), (cx + side * 2.8, g - 0.6 - up, 1.2)], stem, z=1 + side, mid=1.8, part=10 + side)
        a = (-2.2 if pose == "act" else 1.6 if pose == "wind" else 0.2)
        c.limb([(cx + side * 2.8, g - 6.6 + q * 0.4, 1.0), (cx + side * 5.4, g - 5.0 + a + q * 0.4, 0.9)], stem, z=5, mid=2.2, part=12 + side)
    c.limb([(cx, g - 3.6, 3.2), (cx, g - 9 + q, 2.7)], stem, z=2, mid=2.4, look=rough(0.3, 2.5, 15), part=20)
    top = g - 12.2 + q
    c.ball(cx, top + 2.0, 7.6 + q * 0.4, 2.2, [darker(k, 0.35) for k in stem], z=4, rz=1, mid=1.8, part=21)
    spots = ((-4.2, -0.4, 1.5), (0.6, -3.0, 1.8), (4.4, 0.2, 1.3), (-0.8, 0.9, 1.0))
    def spotted(x, y):
        k = 0 * x
        for (dx, dy, rr) in spots:
            k = np.where(np.hypot(x - cx - dx, y - top - dy) < rr, 5.0, k)
        return k
    c.slab([(cx - 9, top + 2.6), (cx + 9, top + 2.6), (cx + 9, top + 1.2), (cx - 9, top + 1.2)], r, z=-9, mid=0)
    c.part[c.z < -5] = -1
    c.mat[c.z < -5] = -1
    c.ball(cx, top + 0.6, 8.6 + q * 0.5, 5.8 - q * 0.6, r, z=6, rz=5, mid=2.9, look=spotted, part=22)
    p = c.done(line=0.4)
    y = int(g - 7.2 + q * 0.7)
    for x in (12, 15):
        p.set(x, y, INK)
        p.set(x, y + 1, INK)
    if pose == "act":
        p.hline(13, 14, y + 2, rgba("7a2040"))
        for (dx, dy) in ((-9, -3), (9, -4), (-6, -8), (7, -8), (0, -9)):
            p.set(int(cx + dx), int(top + dy), rgba("e8f0a0", 210))
    else:
        p.hline(13, 14, y + 2, stem[1])
    return p


def clock_foe(ramp, pose):
    c = Clay(24, 27)
    r = grow(ramp, 6)
    t = {0: 0, 1: 1, "wind": 2, "act": 3}[pose]
    cx, cy, g = 12.0, 12.6 + (0.8 if pose == 1 else 0) + (1 if pose == "wind" else 0), 24.2
    for side in (-1, 1):
        up = 1.2 if pose == 1 and side < 0 else 0
        c.limb([(cx + side * 3.6, cy + 5.6, 0.9), (cx + side * 5.6, g - 3.4 - up, 0.85), (cx + side * 4.4, g - 1.2 - up, 0.8)], r, z=-1, mid=2.0, part=10 + side)
        c.limb([(cx + side * 4.4, g - 0.9 - up, 1.1), (cx + side * 5.8, g - 0.7 - up, 1.0)], r, z=1, mid=2.6, part=12 + side)
        a = -3.4 if pose == "act" else -4.4 if pose == "wind" else 1.4
        c.limb([(cx + side * 6.4, cy + 1.4, 0.85), (cx + side * 9.2, cy + 1.4 + a, 0.8)], r, z=-1, mid=2.4, part=14 + side)
        c.ball(cx + side * 3.6, cy - 7.2, 2.5, 2.1, P.GOLD, z=-2, mid=2.6, part=16 + side)
    c.limb([(cx, cy - 8.4, 0.8), (cx, cy - 10.2, 0.8)], P.GOLD, z=0, mid=2.6, part=18)
    c.ball(cx, cy, 7.2, 7.2, r, z=0, mid=2.8, gain=2.6, part=20)
    c.ball(cx, cy, 5.4, 5.4, grow(P.BONE), z=6, rz=1, mid=3.4, gain=1.0, part=21)
    p = c.done(line=0.45)
    for k in range(4):
        a = k * math.pi / 2
        dot(p, cx - 0.5 + math.cos(a) * 4.2, cy - 0.5 + math.sin(a) * 4.2, INK)
    p.line(cx - 0.5, cy - 0.5, cx - 0.5 + math.cos(t * 1.4 - 1) * 3.4, cy - 0.5 + math.sin(t * 1.4 - 1) * 3.4, INK)
    p.line(cx - 0.5, cy - 0.5, cx - 0.5 + math.cos(t * 0.5 + 2.6) * 2.4, cy - 0.5 + math.sin(t * 0.5 + 2.6) * 2.4, P.RED[3])
    for dx in (-2.4, 1.6):
        dot(p, cx + dx, cy - 2.2, P.RED[3] if pose in ("wind", "act") else INK)
    return p


def wisp(ramp, pose, size=16, eyes=P.WHITE):
    """A light with a mind of its own: a round glow, a tail of flame going up, two eyes."""
    s = size / 16.0
    c = Clay(size + 8, size + 14, steps=2)
    r = grow(ramp, 6)
    t = {0: 0.0, 1: 1.0, "wind": 0.4, "act": 1.6}[pose]
    cx, cy = (size + 8) / 2.0, size * 0.5 + 9
    q = {0: 0, 1: 0.3, "wind": -0.8, "act": 1.0}[pose]
    for (dx, tall, z) in ((-2.6, 6.4, -2), (0.4, 9.6, -1), (2.8, 5.6, -2)):
        sw = math.sin(t * 2.2 + dx) * 1.4
        c.limb([(cx + dx * s, cy - 1.0 * s, 2.7 * s), (cx + (dx + sw * 0.6) * s, cy - (tall * 0.62) * s, 1.6 * s), (cx + (dx * 0.8 + sw) * s, cy - (tall + 1.0 + q) * s, 0.55)], r, z=z, mid=2.4, part=10)
    c.ball(cx, cy, (5.0 + q * 0.5) * s, (4.8 + q * 0.5) * s, r, z=0, mid=3.0, gain=2.4, part=10)
    c.ball(cx - 0.3 * s, cy + 0.6 * s, 3.1 * s, 2.9 * s, r, z=3, rz=2, mid=4.2, gain=1.0, part=10)
    p = c.done(line=0.2)
    for dx in (-0.9, 1.9):
        x, y = int(round(cx + dx * s)), int(round(cy - 0.2 * s))
        p.set(x, y, INK)
        p.set(x, y + 1, INK)
        p.set(x, y - 1, eyes)
    if pose == "act":
        p.hline(int(cx), int(cx + 1.4 * s), int(cy + 2.4 * s), INK)
    # sparks that fall off it
    for k, (dx, dy) in enumerate(((-6, -5), (6, -3), (-4, 6), (5, 6))):
        if (k + (pose == 1)) % 2:
            p.set(int(round(cx + dx * s)), int(round(cy + dy * s)), r[4])
    return p
