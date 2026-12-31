"""The foes of the Night Road, and the helpers bosses bring to their own fights.

Same rules as foes.py: drawn facing right, poses 0 and 1 (idle/walk), "wind" (about to
strike) and "act" (striking). Each hour of the night has its own family of shapes.
"""
import math

import numpy as np

from px import Pix, rgba, darker, lighter
import palette as P
from foes import blob, pal, humanoid, quadruped, bug, flyer, slime, golem, serpent
from clay import Clay, rough, both
from plans import grow, edge

INK = P.INK
W = P.WHITE
CLEAR = (0, 0, 0, 0)

BOB = {0: 0, 1: -1, "wind": 1, "act": -2}
STEP = {0: 0, 1: 1, "wind": 0, "act": 2}


# --- shared body plans ---------------------------------------------------------------------------

def moth(ramp, pose, w=20, h=14, spots=None, belly=None):
    """A moth with patterned wings; spots are the eye-marks, belly a glowing abdomen."""
    p = flyer(ramp, pose, w, h, "moth")
    s = w / 18.0
    lift = {0: 0.65, 1: -0.55, "wind": 0.9, "act": -0.8}[pose]
    cx, cy = (w + 12) / 2.0, h / 2.0 + 5 + (0.8 if pose == 1 else 0) + (1.5 if pose == "act" else 0)
    if spots:
        for side in (-1, 1):
            x, y = int(round(cx - 0.5 + side * 5.6 * s)), int(round(cy - 0.5 + (-2.4 - lift * 2.6) * s))
            p.set(x, y, spots)
            p.set(x + 1, y, darker(spots, 0.25))
            p.set(x, y + 1, darker(spots, 0.25))
            p.set(int(round(cx - 0.5 + side * 4.4 * s)), int(round(cy - 0.5 + (3.0 - lift) * s)), darker(spots, 0.15))
    if belly:
        for k in range(4):
            p.rect(int(cx) - 1, int(cy + 0.5 + k), 2, 1, W if k == 1 else belly)
    return p


def bird(ramp, pose, w=20, h=16, kind="crow", eye_c=None):
    """Side-on birds: crows, shrikes, paper birds."""
    p = Pix(w + 4, h + 4)
    flap = {0: 0, 1: -4, "wind": 2, "act": -1}[pose]
    lunge = 3 if pose == "act" else 0
    cx, cy = w * 0.45 + 2 + lunge, h * 0.55 + 2
    blob(p, cx, cy, w * 0.28, h * 0.22, ramp)
    # head and beak
    hx, hy = cx + w * 0.25, cy - h * 0.2
    blob(p, hx, hy, w * 0.13, h * 0.15, ramp)
    beak = P.STONE[2] if kind != "shrike" else INK
    p.line(int(hx + w * 0.12), int(hy), int(hx + w * 0.24), int(hy + 1), beak)
    if kind == "shrike":
        p.set(int(hx + w * 0.23), int(hy + 2), beak)
        p.hline(int(hx - 2), int(hx + 2), int(hy - 1), INK)  # the bandit mask
    p.set(int(hx + 1), int(hy - 1), eye_c or (P.RED[4] if kind == "crow" else INK))
    # tail
    p.line(int(cx - w * 0.28), int(cy), int(cx - w * 0.46), int(cy - 2), ramp[0])
    p.line(int(cx - w * 0.28), int(cy + 1), int(cx - w * 0.46), int(cy + 1), ramp[1])
    # wing, folded or raised
    for i in range(int(w * 0.35)):
        y = int(cy - 2 + flap * (1 - i / (w * 0.35)))
        p.set(int(cx - 2 + i * 0.6), y, ramp[0])
        p.set(int(cx - 2 + i * 0.6), y + 1, ramp[2])
    if kind == "crow":
        for k in range(3):
            p.set(int(cx - w * 0.1 + k * 2), int(cy + h * 0.2), ramp[0])
    p.line(int(cx), int(cy + h * 0.2), int(cx - 1), int(cy + h * 0.38), P.STONE[1])
    p.line(int(cx + 2), int(cy + h * 0.2), int(cx + 3), int(cy + h * 0.38), P.STONE[1])
    p.outline(INK)
    return p


def crab(ramp, pose, w=20, h=13, glass=False, cap=None):
    s = w / 20.0
    c = Clay(w + 14, h + 14)
    r = grow(ramp, 6)
    act, wind, walk = pose == "act", pose == "wind", pose == 1
    g = h + 11.0
    cx, cy = (w + 14) / 2.0, g - 5.6 * s + (0.7 if walk else 0) + (1 if wind else 0)
    for side in (-1, 1):
        for k in range(3):
            lift = 1.3 if walk and (k + (side > 0)) % 2 else 0
            root, foot = (cx + side * (3.6 + k * 0.9) * s, cy + 1.4 * s), (cx + side * (6.2 + k * 2.4) * s, g - 0.8 - lift - k * 0.5)
            c.limb([root + (1.0,), (cx + side * (6.0 + k * 1.7) * s, cy - (0.4 - k * 0.5) * s, 0.9), foot + (0.6,)], r, z=-3 - k, mid=2.0 - k * 0.3, part=10 + k + (side > 0) * 5)
        # the right claw is the big one
        big = 1.35 if side > 0 else 1.0
        if act:
            x, y = cx + side * 8.6 * s, cy - 0.6 * s
        elif wind:
            x, y = cx + side * 9.0 * s, cy - 7.0 * s
        else:
            x, y = cx + side * 9.4 * s, cy - (3.8 + (0.8 if walk else 0)) * s
        c.limb([(cx + side * 5.0 * s, cy - 0.4 * s, 1.2 * s), ((cx + side * 5 * s + x) / 2 + side * 1.2 * s, (cy + y) / 2 + 1.0 * s, 1.1 * s), (x, y + 0.6 * s, 1.2 * s)], r, z=2, mid=2.4, part=20 + side)
        c.ball(x, y, 2.7 * s * big, 2.2 * s * big, r, z=4, mid=3.0, part=22 + side)
        gap = 0.4 if act else 1.1
        c.limb([(x - side * 0.4 * s, y - 1.0 * s, 1.2 * s * big), (x - side * (1.2 - gap * 0.4) * s, y - (3.0 + gap * 0.3) * s * big, 0.6)], r, z=5, mid=3.4, part=22 + side)
        c.limb([(x + side * 0.8 * s, y - 0.8 * s, 1.1 * s * big), (x + side * (1.0 + gap) * s, y - 2.8 * s * big, 0.6)], r, z=5, mid=2.8, part=22 + side)
        c.limb([(cx + side * 1.8 * s, cy - 2.6 * s, 0.8), (cx + side * 2.2 * s, cy - 5.6 * s, 0.7)], r, z=1, mid=2.6, part=26 + side)
    c.ball(cx, cy, 6.6 * s, 4.2 * s, r, z=3, mid=2.9, look=rough(0.4, 3, 21), shine=1.2 if glass else 0.3, part=30)
    c.ball(cx, cy + 2.0 * s, 5.0 * s, 1.9 * s, r, z=6, rz=1, mid=3.8, part=31)
    if cap:
        cc = [darker(cap, 0.4), cap, lighter(cap, 0.3), W]
        c.limb([(cx - 3.0 * s, cy - 4.0 * s, 1.1), (cx + 3.0 * s, cy - 4.0 * s, 1.1)], [cc[2], W], z=10, mid=0.8, part=40)
        c.limb([(cx, cy - 5.6 * s, 2.4 * s), (cx + 3.4 * s, cy - 8.2 * s, 1.5 * s), (cx + 6.2 * s, cy - 5.4 * s, 0.8)], cc, z=9, mid=1.4, look=lambda x, y: np.where(np.floor(x) % 3 == 0, 0.9, 0), part=41)
        c.ball(cx + 6.4 * s, cy - 4.4 * s, 1.3, 1.3, [cc[2], W], z=11, mid=0.8, part=42)
    p = c.done(line=0.45)
    for side in (-1, 1):
        x, y = int(round(cx + side * 2.2 * s - 0.5)), int(round(cy - 6.0 * s))
        p.set(x, y, W if not glass else P.TEAL[5])
        p.set(x, y + 1, INK)
        p.set(x + 1, y, INK if cap else W)
        if cap:
            p.hline(x, x + 1, y, r[1])  # fast asleep, more or less
    p.hline(int(cx - 1.6 * s), int(cx + 1.0 * s), int(round(cy + 1.4 * s)), r[0])
    if glass:
        for (dx, dy) in ((-3.6, -1.8), (-2.6, -2.4), (3.0, 0.6)):
            p.set(int(cx + dx * s), int(cy + dy * s), W)
    return p


def jellyfish(ramp, pose, size=16):
    p = Pix(size + 4, size + 8)
    pulse = {0: 0, 1: 1, "wind": -1, "act": 2}[pose]
    cx, cy = size / 2 + 2, size * 0.42 + 2
    rx = size * 0.38 - pulse * 0.6
    ry = size * 0.28 + pulse * 0.4
    for y in range(int(cy - ry - 1), int(cy + 1)):
        for x in range(int(cx - rx - 1), int(cx + rx + 2)):
            if ((x + 0.5 - cx) / rx) ** 2 + ((y + 0.5 - cy) / ry) ** 2 <= 1:
                p.set(x, y, ramp[2] if y < cy - ry * 0.4 else ramp[1])
    p.hline(int(cx - rx), int(cx + rx), int(cy), ramp[0])
    for k in range(4):
        tx = int(cx - rx * 0.7 + k * rx * 0.48)
        for t in range(int(size * 0.45)):
            p.set(tx + int(math.sin(t * 0.7 + k + pulse) * 1.2), int(cy + 1 + t), ramp[2] if t % 3 else ramp[-1])
    p.set(int(cx - 2), int(cy - ry * 0.3), INK)
    p.set(int(cx + 2), int(cy - ry * 0.3), INK)
    p.set(int(cx - 3), int(cy - ry * 0.75), W)
    p.outline(darker(ramp[0], 0.4))
    return p


def candle_body(p, cx, base, height, wax, flame=True, pose=0):
    for y in range(base - height, base):
        p.hline(int(cx - 2), int(cx + 2), y, wax[1] if y > base - height + 1 else wax[2])
        p.set(int(cx - 2), y, wax[0])
    p.set(int(cx + 1), base - height, wax[2])
    p.set(int(cx + 2), base - height + 1, wax[2])  # a drip
    if flame:
        fy = base - height - 1
        tall = {0: 3, 1: 4, "wind": 2, "act": 5}[pose]
        for i in range(tall):
            w = 1 if i > tall - 2 else 2 if i > 0 else 2
            p.hline(int(cx - w // 2), int(cx + (w - 1) // 2 + 1) - 1, fy - i, P.LANTERN[5] if i < 2 else P.LANTERN[4])
        p.set(int(cx), fy - 1, W)


def mask_face(p, x, y, c=W):
    """A masquerade mask across the eyes."""
    p.hline(x - 1, x + 5, y, c)
    p.hline(x, x + 4, y + 1, c)
    p.set(x + 1, y, INK)
    p.set(x + 3, y, INK)
    p.set(x + 6, y - 1, c)


# --- I. the Gloaming Stair ------------------------------------------------------------------------

def wickling(pose):
    p = Pix(14, 18)
    wax = pal("b89a6a", "e8d8b0", "fff4dc")
    hop = {0: 0, 1: -1, "wind": 1, "act": -2}[pose]
    candle_body(p, 7, 15 + hop, 7, wax, pose=pose)
    p.set(6, 11 + hop, INK)
    p.set(8, 11 + hop, INK)
    step = STEP[pose]
    p.set(5 + step % 2, 16 + hop, INK)
    p.set(9 - step % 2, 16 + hop, INK)
    p.outline(INK)
    return p


def lampwisp(pose):
    p = Pix(16, 22)
    bob = BOB[pose]
    iron = pal("1e1a24", "3a3444", "5a5268")
    # a little hanging lantern with a face in the glass
    p.rect(5, 3 + bob, 6, 2, iron[1])
    p.set(7, 1 + bob, iron[2])
    p.set(8, 1 + bob, iron[2])
    for y in range(5 + bob, 14 + bob):
        p.hline(4, 11, y, P.LANTERN[3] if pose != "wind" else P.LANTERN[5])
    p.vline(4, 5 + bob, 13 + bob, iron[1])
    p.vline(11, 5 + bob, 13 + bob, iron[1])
    p.rect(5, 14 + bob, 6, 2, iron[1])
    p.set(6, 8 + bob, INK)
    p.set(9, 8 + bob, INK)
    p.hline(6, 9, 11 + bob, P.EMBER[2] if pose == "act" else P.LANTERN[1])
    # wisps of light trailing below
    for i in range(3):
        p.set(6 + i * 2, 17 + bob + i % 2, P.LANTERN[4])
    p.outline(INK)
    return p


def lamppost(pose, h=34):
    p = Pix(24, h + 2)
    iron = pal("1a1820", "2c2a36", "44404e", "5e5a6a")
    sway = {0: 0, 1: 1, "wind": -2, "act": 3}[pose]
    step = STEP[pose]
    # stumpy cast-iron feet
    p.rect(7 - step, h - 3, 4, 4, iron[1])
    p.rect(13 + step, h - 3, 4, 4, iron[1])
    p.rect(8, h - 7, 8, 5, iron[2])
    for y in range(9, h - 6):
        x = 11 + sway * (h - 6 - y) // (h - 15)
        p.hline(x, x + 2, y, iron[2])
        p.set(x, y, iron[1])
    top = 9
    tx = 11 + sway
    # the lamp head, with a stern face in the glass
    p.rect(tx - 5, top - 9, 12, 2, iron[3])
    for y in range(top - 7, top):
        p.hline(tx - 4, tx + 5, y, P.LANTERN[4] if pose == "act" else P.LANTERN[3])
    p.vline(tx - 4, top - 7, top - 1, iron[1])
    p.vline(tx + 5, top - 7, top - 1, iron[1])
    p.hline(tx - 2, tx - 1, top - 5, INK)
    p.hline(tx + 2, tx + 3, top - 5, INK)
    p.hline(tx - 1, tx + 2, top - 3, iron[0])
    p.set(tx, top - 11, iron[3])
    p.set(tx + 1, top - 11, iron[3])
    # arms: one swinging a lamp hook
    arm = {0: 0, 1: 0, "wind": -5, "act": 4}[pose]
    p.line(tx - 1, top + 6, tx - 7, top + 10 + arm // 2, iron[2])
    p.line(tx + 3, top + 6, tx + 9, top + 9 + arm, iron[2])
    p.set(tx + 10, top + 10 + arm, iron[3])
    p.outline(INK)
    return p


# --- II. the Long Table ---------------------------------------------------------------------------

def crumbling(pose):
    p = Pix(16, 15)
    dough = pal("7a4a1e", "b07a3a", "d8a868", "f0d098")
    hop = {0: 0, 1: -1, "wind": 1, "act": -2}[pose]
    blob(p, 8, 7 + hop, 5.5, 4.5, dough)
    for (x, y) in ((5, 5), (9, 4), (11, 8), (6, 9)):
        p.set(x, y + hop, dough[0])  # chocolate chips
    p.set(12, 3 + hop, CLEAR)
    p.set(13, 4 + hop, CLEAR)  # a bite out of it
    p.set(8, 7 + hop, INK)
    p.set(10, 7 + hop, INK)
    for i, x in enumerate((5, 10)):
        p.set(x + (STEP[pose] if i else -STEP[pose]) % 2, 12 + hop, INK)
    for (x, y) in ((3, 13), (13, 12)):
        p.set(x, y, dough[2])  # crumbs where it's been
    p.outline(INK)
    return p


def jelly_mold(pose):
    p = Pix(20, 20)
    jelly = pal("7a1428", "b82a44", "e85a6a", "ff9aa0")
    sq = {0: 0, 1: 1, "wind": 3, "act": -3}[pose]
    base = 17
    hgt = 11 - sq
    for y in range(base - hgt, base):
        t = (y - (base - hgt)) / hgt
        hw = int(4 + t * 4 + sq * 0.5)
        for x in range(10 - hw, 10 + hw):
            ridge = (x - 10 + hw) % 4 == 0
            p.set(x, y, jelly[1] if ridge else jelly[2] if x < 10 else jelly[1])
    p.hline(10 - (8 + sq // 2), 10 + (8 + sq // 2) - 1, base - 1, jelly[0])
    for (x, y) in ((7, base - hgt + 2), (8, base - hgt + 3)):
        p.set(x, y, jelly[3])
    # a cherry on top
    p.ellipse(10, base - hgt - 2, 1.6, 1.6, P.RED[4])
    p.set(10, base - hgt - 4, P.GRASS[2])
    p.set(8, base - 5, INK)
    p.set(12, base - 5, INK)
    p.outline(INK)
    return p


def spoonbat(pose):
    p = Pix(24, 18)
    flap = {0: -1, 1: 3, "wind": 0, "act": -3}[pose]
    silver = pal("4a4a5a", "8a8a9e", "c8c8d8", "f4f4ff")
    cx, cy = 12, 9 + (1 if pose == 1 else 0)
    for s in (-1, 1):
        # each wing is a spoon: a bowl on a handle
        bx = cx + s * 7
        by = cy - flap
        p.line(cx + s * 2, cy, bx - s * 2, by, silver[1])
        p.ellipse(bx, by, 3.2, 2.2, silver[2])
        p.set(bx - s, by - 1, silver[3])
    blob(p, cx, cy, 3, 3.4, pal("1b1426", "2c2140", "3a2e56", "4e4070"))
    p.set(cx - 1, cy - 4, pal("2c2140")[0])
    p.set(cx + 2, cy - 4, pal("2c2140")[0])
    p.set(cx + 1, cy - 1, P.RED[4])
    p.set(cx + 3, cy - 1, P.RED[4])
    p.outline(INK)
    return p


def teapot(pose):
    p = Pix(30, 28)
    china = pal("3a4a8a", "5a7ac0", "dce4f4", "ffffff")
    tilt = {0: 0, 1: 0, "wind": -1, "act": 2}[pose]
    bob = 1 if pose == 1 else 0
    cx, cy = 14, 16 + bob
    blob(p, cx, cy, 9, 7.5, [china[1], china[2], china[2], china[3]])
    for x in range(cx - 7, cx + 8, 3):
        p.set(x, cy, china[0])  # the blue willow band
        p.set(x + 1, cy + 1, china[1])
    # spout and handle
    sx = cx + 8
    p.line(sx, cy, sx + 5, cy - 5 - tilt * 2, china[2])
    p.line(sx, cy + 1, sx + 5, cy - 4 - tilt * 2, china[1])
    if pose == "act":
        for i in range(3):
            p.set(sx + 6 + i, cy - 6 - i, rgba("c87a3a"))
    for a in range(12):
        ang = a * math.pi / 11 + math.pi / 2
        p.set(int(cx - 9 + math.cos(ang) * 3.5), int(cy + math.sin(ang) * 4), china[1])
    # lid with a little crown on it, because of course
    p.hline(cx - 5, cx + 5, cy - 7, china[2])
    p.hline(cx - 4, cx + 4, cy - 8, china[3])
    for k in range(3):
        p.set(cx - 2 + k * 2, cy - 11, P.GOLD[3])
    p.hline(cx - 2, cx + 2, cy - 10, P.GOLD[2])
    # an angry face
    p.line(cx - 4, cy - 3, cx - 2, cy - 2, INK)
    p.line(cx + 4, cy - 3, cx + 2, cy - 2, INK)
    p.set(cx - 3, cy - 1, P.RED[4] if pose in ("wind", "act") else INK)
    p.set(cx + 3, cy - 1, P.RED[4] if pose in ("wind", "act") else INK)
    p.hline(cx - 2, cx + 2, cy + 3, INK)
    # stubby feet
    p.rect(cx - 6 + STEP[pose] % 2, cy + 7, 3, 2, china[1])
    p.rect(cx + 4 - STEP[pose] % 2, cy + 7, 3, 2, china[1])
    p.outline(INK)
    return p


# --- III. Storybook Vale --------------------------------------------------------------------------

def inkblot(pose):
    p = slime(pal("0c0a1e", "1e1a44", "2e2a60", "4a4a90"), pose, 16, 12, "blob")
    sq = {0: 0, 1: 1, "wind": 3, "act": -3}[pose]
    # splatters flung off the edge
    for (x, y) in ((1, 14), (18, 13), (3, 16 - sq), (17, 16)):
        p.set(x, min(p.h - 1, y), rgba("1e1a44"))
    return p


def paper_crow(pose):
    """An origami crow: flat folds, sharp corners, a line of writing still on it."""
    from px import poly
    p = Pix(24, 20)
    paper = pal("8a7e6a", "c8bca0", "f0e6cc", "fffaf0")
    lunge = 2 if pose == "act" else 0
    flap = {0: 0, 1: 1, "wind": -1, "act": 0}[pose]
    cx = 10 + lunge
    # body, a folded diamond
    poly(p, [(cx - 7, 12), (cx + 1, 8), (cx + 6, 11), (cx + 1, 15)], paper[2])
    poly(p, [(cx - 7, 12), (cx + 1, 15), (cx + 6, 11)], paper[1])
    # head and beak
    poly(p, [(cx + 4, 10), (cx + 8, 6), (cx + 10, 9), (cx + 6, 11)], paper[2])
    poly(p, [(cx + 10, 8), (cx + 14, 9), (cx + 10, 10)], paper[0])
    p.set(cx + 8, 8, INK)
    # the wing: a big triangle, up, level or down with the beat
    tip_y = {0: 2, 1: 14, -1: 6}[flap] if pose != "act" else 4
    poly(p, [(cx - 2, 11), (cx + 3, 10), (cx - 5, tip_y)], paper[3])
    p.line(cx - 2, 11, cx - 5, tip_y, paper[1])
    # tail, folded twice
    poly(p, [(cx - 7, 12), (cx - 12, 9), (cx - 11, 13)], paper[1])
    # writing along the body
    p.hline(cx - 4, cx + 1, 12, paper[0])
    p.outline(rgba("3a3228"))
    return p


def page_soldier(pose):
    paper = pal("8a7e6a", "c8bca0", "f0e6cc", "fffaf0")
    p = humanoid(paper, pose, skin=paper, weapon="sword", w=16, h=24, room=4)
    # lines of text down its front and a folded paper hat
    (cx, cy), (hx, hy) = p.at["chest"], p.at["head"]
    for row in range(5):
        for k in range(-3, 4):
            x, y = int(cx - 0.5 + k), int(cy - 2 + row * 2)
            if p.get(x, y)[:3] != INK[:3] and p.get(x, y)[0] > 130 and (k + row) % 3:
                p.set(x, y, rgba("8a7a6a"))
    for k in range(6):
        for x in range(int(hx) - 5 + k, int(hx) + 6 - k):
            p.set(x, int(hy) - 3 - k, paper[3] if x < hx else paper[2])
    p.hline(int(hx) - 5, int(hx) + 5, int(hy) - 3, paper[1])
    p.set(int(hx), int(hy) - 6, P.RED[4])
    edge(p)
    return p


def grim_quill(pose):
    p = Pix(24, 34)
    lean = {0: 0, 1: 1, "wind": -3, "act": 4}[pose]
    glass = pal("1a1830", "2a2848", "3e3a66", "6a64a0")
    # the inkwell it rides in
    for y in range(24, 33):
        hw = 7 if y > 25 else 5
        p.hline(12 - hw, 12 + hw, y, glass[1] if y < 30 else glass[0])
    p.hline(7, 17, 24, glass[3])
    p.set(8, 27, glass[3])
    p.hline(9, 15, 25, rgba("0c0a1e"))
    # the feather, long and black, with a nib that drips
    for i in range(22):
        x = 12 + int(lean * i / 22)
        y = 24 - i
        hw = 0 if i < 3 else min(3, (i - 2) // 3 + 1) if i < 17 else max(0, (22 - i) // 2)
        p.hline(x - hw, x + hw, y, rgba("2a2438") if (i + x) % 4 else rgba("4a405e"))
        p.set(x, y, rgba("e8e0f0"))
    p.set(12 + lean, 2, rgba("e8e0f0"))
    # two eyes high on the vane
    ex = 12 + int(lean * 14 / 22)
    p.set(ex - 2, 10, P.RED[4])
    p.set(ex + 2, 10, P.RED[4])
    if pose == "act":
        for k in range(3):
            p.set(13 + lean + k, 26 + k, rgba("0c0a1e"))
    p.outline(INK)
    return p


# --- IV. the Sea of Sleep -------------------------------------------------------------------------

def sleepwalker(pose):
    gown = grow(pal("6a6a90", "9a9ac0", "d8d8f0", "f4f4ff"))
    skin = grow(pal("a88070", "c8a088", "e8c4a8", "f8dcc4"))
    c = Clay(32, 34)
    act, wind, walk = pose == "act", pose == "wind", pose == 1
    cx, g = 14.0, 31.0
    lean = 2.0 if act else -1.2 if wind else 0.6 if walk else 0
    for side in (-1, 1):
        fx = cx + side * (2.6 if walk else 1.6) + (1 if act else 0)
        c.limb([(cx + side * 1.4, g - 5, 1.2), (fx, g - 1.2 - (1 if walk and side < 0 else 0), 1.1), (fx + 1.6, g - 1.0 - (1 if walk and side < 0 else 0), 1.0)], skin, z=side, mid=1.8, part=10 + side)
    c.cloth([(g - 17 , cx - 3.4 + lean * 0.6, cx + 3.6 + lean * 0.6), (g - 11, cx - 4.4 + lean * 0.4, cx + 4.4 + lean * 0.4), (g - 3.4, cx - 6.4, cx + 6.4 + lean * 0.4)], gown, z=2, mid=2.7, folds=4, deep=0.7,
            hem=lambda x: 0.8 * np.sin(x * 1.3), part=20)
    reach = 9.0 + (2 if act else -2 if wind else 0)
    for k, z in ((0, 0), (1.6, 8)):
        y = g - 15.4 + k + (-1.6 if wind else 0)
        c.limb([(cx + 1.4 + lean * 0.6, y, 1.6), (cx + reach * 0.62 + lean * 0.5, y + 0.4, 1.7), (cx + reach + lean * 0.5, y + 0.2, 1.3)], gown, z=z, mid=2.6 if z else 1.8, part=21 + z)
        c.limb([(cx + reach + lean * 0.5, y + 0.2, 1.1), (cx + reach + 1.4 + lean * 0.5, y + 1.0, 0.8)], skin, z=z + 1, mid=2.2, part=30 + z)
    hx, hy = cx + 0.8 + lean, g - 21.0
    c.ball(hx, hy, 4.2, 4.0, skin, z=6, mid=2.6, part=40)
    cap = [rgba("3a4a9a"), rgba("5a6ac8"), rgba("8a9af0"), W]
    c.limb([(hx - 0.4, hy - 3.2, 3.2), (hx - 4.0, hy - 5.6, 1.9), (hx - 7.0, hy - 2.0, 0.9)], cap, z=8, mid=1.4, look=lambda x, y: np.where(np.floor(x + y) % 4 < 1, 1.2, 0), part=41)
    c.ball(hx - 7.4, hy - 0.8, 1.5, 1.5, [cap[2], W], z=11, mid=0.9, part=42)
    c.limb([(hx - 3.4, hy - 1.8, 0.9), (hx + 3.6, hy - 2.4, 0.9)], [cap[2], W], z=12, mid=0.8, part=43)
    p = c.done(line=0.4)
    # eyes shut tight, and a bubble at the nose
    for dx in (0, 3):
        p.hline(int(hx + dx), int(hx + dx) + 1, int(hy + 0.6), INK)
    p.set(int(hx + 2), int(hy + 2.6), skin[1])
    if pose in (1, "wind"):
        p.ellipse(hx + 6.2, hy + 1.6, 1.9, 1.9, rgba("d8f0ff", 210))
        p.set(int(hx + 5.6), int(hy + 1), W)
    return p


def insomniac(pose):
    robe = grow(pal("1e1a2e", "2e2844", "443c60", "5e5480"))
    skin = grow(pal("8a8494", "a8a2b4", "c8c2d4", "e4e0ee"))
    c = Clay(34, 42)
    act, wind, walk = pose == "act", pose == "wind", pose == 1
    cx, g = 15.0, 39.0
    twitch = 1.8 if act else -1.4 if wind else 0.5 if walk else 0
    for side in (-1, 1):
        c.limb([(cx + side * 2.0, g - 3, 1.4), (cx + side * 2.6 + 1.2, g - 1.0 - (1 if walk and side < 0 else 0), 1.4)], [rgba("8a4a5a"), rgba("c07a8a"), rgba("e8a8b4")], z=side, mid=1.2, part=10 + side)
    c.cloth([(g - 22, cx - 3.6 + twitch * 0.5, cx + 3.8 + twitch * 0.5), (g - 13, cx - 4.8, cx + 5.0), (g - 2.6, cx - 6.6, cx + 6.6)], robe, z=2, mid=2.6, folds=4, deep=0.9, part=20)
    c.limb([(cx - 4.6, g - 12.4, 0.8), (cx + 4.8, g - 12.4, 0.8)], robe, z=9, mid=0.6, part=21)
    hx, hy = cx + twitch * 0.7, g - 27.0
    c.ball(hx, hy, 5.2, 5.8, skin, z=6, mid=2.7, part=30)
    for k in range(6):
        t = k / 5.0 * 2 - 1
        c.limb([(hx + t * 4.2, hy - 3.8 + abs(t) * 1.4, 1.3), (hx + t * 6.6 + math.sin(k * 2.1 + twitch) * 1.0, hy - 8.6 + abs(t) * 3.2, 0.55)], robe, z=7, mid=1.6 + (k % 2) * 0.9, part=31 + k)
    cup = (cx + 9.4 + twitch * 1.6, g - 17.4 - (3 if wind else 0) + (2 if act else 0))
    c.limb([(cx + 3.2, g - 19.6, 1.7), (cx + 6.6, g - 15.4, 1.5), (cup[0] - 1.6, cup[1] + 1.0, 1.1)], robe, z=8, mid=2.8, part=40)
    c.limb([(cx - 3.2, g - 19.6, 1.7), (cx - 5.4, g - 14.8, 1.4), (cx - 2.6, g - 11.8, 1.1)], robe, z=8, mid=2.4, part=41)
    c.slab([(cup[0] - 1.6, cup[1] - 1.6), (cup[0] + 2.4, cup[1] - 1.6), (cup[0] + 1.9, cup[1] + 2.4), (cup[0] - 1.1, cup[1] + 2.4)], [rgba("a8b0c8"), rgba("e0e4f0"), W], z=12, mid=1.4, across=1.2, part=42)
    p = c.done(line=0.45)
    # huge round eyes, rings under them, never closing
    for side in (-1, 1):
        x, y = hx + side * 2.5, hy - 0.4
        p.ellipse(x, y + 0.9, 2.6, 2.4, rgba("6a5a80"))
        p.ellipse(x, y, 2.3, 2.3, W)
        p.set(int(x - 0.5 + (1 if act else 0)), int(y - 0.2), INK)
        p.hline(int(x - 1.6), int(x + 1), int(y + 3), rgba("5a4a70"))
    p.hline(int(hx - 1), int(hx + 1), int(hy + 4), INK if act else skin[1])
    p.hline(int(cup[0] - 1), int(cup[0] + 1), int(cup[1] - 1.6), rgba("6a3f28"))
    for k in range(3):
        p.set(int(cup[0] + math.sin(k * 1.6 + (pose == 1)) * 1.2), int(cup[1] - 4 - k * 1.6), rgba("e8e8f0", 170 - k * 40))
    return p


# --- V. Owlwatch Wood -----------------------------------------------------------------------------

def owlet(pose):
    p = Pix(18, 18)
    down = pal("4a3428", "7a5a40", "a8885e", "d8c09a")
    flap = {0: 0, 1: -3, "wind": 1, "act": -2}[pose]
    bob = 1 if pose == 1 else 0
    cx, cy = 9, 9 + bob
    for s in (-1, 1):
        for i in range(5):
            p.line(cx + s * 3, cy - 1 + i // 2, cx + s * (5 + i // 2), cy + 2 + flap - i // 2, down[1])
    blob(p, cx, cy, 5, 5.5, down)
    # the face disc and great eyes
    for ex in (cx - 2, cx + 2):
        p.ellipse(ex, cy - 1, 2, 2, down[3])
        p.set(ex, cy - 1, P.LANTERN[5] if pose in ("wind", "act") else INK)
    p.set(cx, cy + 1, P.GOLD[2])
    for ex in (cx - 4, cx + 4):
        p.set(ex, cy - 5, down[0])  # ear tufts
    p.hline(cx - 1, cx + 1, cy + 5, P.GOLD[2])
    p.outline(INK)
    return p


def nightfox(pose):
    p = quadruped(pal("1a2a48", "2a4070", "3e5a94", "5a7ab8"), pose, 24, 16, "fox")
    # a white tip to the tail and a lamp-bright eye
    tx, ty = p.at["tail"]
    for (dx, dy) in ((0, 0), (1, 0), (0, 1), (1, 1), (-1, 0), (0, -1), (1, 2)):
        if p.get(int(tx) + dx, int(ty) + dy)[3]:
            p.set(int(tx) + dx, int(ty) + dy, W)
    ex, ey = p.at["eye"]
    p.set(ex, ey, P.LANTERN[5])
    p.set(ex + 1, ey, P.LANTERN[3])
    edge(p)
    return p


def bramble_boar(pose):
    p = quadruped(pal("2a1e1a", "4a342a", "6a4a3a", "8a6a52"), pose, 30, 18, "boar")
    # brambles growing down its back, with berries on
    bx, by = p.at["back"]
    for k in range(9):
        x = int(bx - 10 + k * 2.4)
        y = int(by - 1 - (k % 3) * 1.4)
        p.set(x, y, P.RED[3] if k % 3 == 1 else P.GRASS[4])
        if k % 3 == 1:
            p.set(x + 1, y, P.RED[2])
            p.set(x, y - 1, P.RED[4])
    ex, ey = p.at["eye"]
    p.set(ex, ey, P.RED[4])
    edge(p)
    return p


def gloomhound(pose):
    p = quadruped(pal("0e0c16", "1c1828", "2c263e", "403856"), pose, 34, 24, "dog")
    # it smoulders: shadow comes off its back like smoke, and it has eyes like coals
    for x in range(2, p.w - 4, 3):
        for y in range(1, p.h):
            if p.get(x, y)[3]:
                for k in range(1, 3 + (x * 7 + (pose == 1) * 3) % 3):
                    if y - k >= 0:
                        p.set(x + (k % 2), y - k, rgba("2c2440", 190 - k * 45))
                break
    ex, ey = p.at["eye"]
    p.set(ex, ey, P.EMBER[5])
    p.set(ex + 1, ey, P.EMBER[4])
    p.set(ex - 1, ey, P.EMBER[3])
    return p


# --- VI. the Midnight Market ----------------------------------------------------------------------

def pickpocket(pose):
    cloak = pal("1e1a2a", "2e2840", "443c5c", "5a5078")
    p = humanoid(cloak, pose, hunched=True, skin=pal("6a5a50", "8a7868", "a89482", "c8b4a0"), weapon="dagger", w=16, h=21, glow_eyes=P.LANTERN[4],
                 hood=pal("2a2440", "3e3658", "584e7a", "746a98"), sack=pal("5a3e22", "8a6a3a", "b08a50", "d0b070"), room=2)
    # somebody else's things
    cx, cy = p.at["chest"]
    p.set(int(cx - 6), int(cy - 1), P.GOLD[4])
    p.set(int(cx - 5), int(cy + 2), P.GOLD[3])
    return p


def masker(pose):
    coat = pal("3a1428", "5a1e3c", "7a2a54", "a03a6e")
    p = humanoid(coat, pose, skin=pal("c8a088", "e0b896", "f2c9a5", "fde2c8"), w=16, h=24, cape=pal("16101e", "2a1a34", "44284e", "603a6a"), room=5, weapon="dagger")
    hx, hy = p.at["head"]
    # a wide hat with a feather, and a mask across the eyes
    for (y, half, c) in ((-3, 6, coat[1]), (-4, 4, coat[2]), (-5, 4, coat[3]), (-6, 3, coat[2])):
        p.hline(int(hx) - half, int(hx) + half, int(hy) + y, c)
    p.hline(int(hx) - 4, int(hx) + 4, int(hy) - 4, P.GOLD[2])
    for k in range(6):
        p.set(int(hx) - 3 - k, int(hy) - 6 - int(2.4 * math.sin(k * 0.55)), P.GOLD[4] if k % 2 else P.LANTERN[5])
    ex, ey = p.at["eye"]
    p.hline(ex - 3, ex + 3, ey, rgba("f4f0e8"))
    p.hline(ex - 2, ex + 3, ey + 1, rgba("d8d2c4"))
    p.set(ex, ey, INK)
    p.set(ex + 2, ey, INK)
    p.set(ex + 4, ey - 1, rgba("f4f0e8"))
    edge(p)
    return p


def bouncer(pose):
    suit = grow(pal("141218", "22202a", "34323e", "4a4856"))
    skin = grow(pal("8a5a3a", "aa7450", "c88e68", "e0aa84"))
    c = Clay(48, 46)
    act, wind, walk = pose == "act", pose == "wind", pose == 1
    cx, g = 24.0, 43.0
    for side in (-1, 1):
        fx = cx + side * (5.6 + (1 if walk else 0))
        c.limb([(cx + side * 4.0, g - 11, 3.6), (fx, g - 2.4 - (1.4 if walk and side < 0 else 0), 2.8)], suit, z=side, mid=1.8, part=10 + side)
        c.limb([(fx - side * 0.4, g - 1.4 - (1.4 if walk and side < 0 else 0), 1.8), (fx + side * 1.8, g - 1.2 - (1.4 if walk and side < 0 else 0), 1.7)], [INK, rgba("3a3448"), rgba("6a6480")], z=3 + side, mid=0.9, part=12 + side)
    bob = 0.7 if walk else 0
    # a wall of a man in a good suit
    c.limb([(cx, g - 13 + bob, 7.4), (cx, g - 22 + bob, 10.4)], suit, z=2, mid=2.3, part=20)
    c.slab([(cx - 2.6, g - 30 + bob), (cx + 2.6, g - 30 + bob), (cx + 0.6, g - 19 + bob), (cx - 0.6, g - 19 + bob)], [rgba("b8b8c8"), rgba("e8e8f2"), W], z=14, mid=1.6, across=1.0, part=21)
    for side in (-1, 1):
        sh = (cx + side * 10.0, g - 25 + bob)
        if act:
            el, ha = (cx + side * 14, g - 19), (cx + side * 9, g - 13)
        elif wind:
            el, ha = (cx + side * 16, g - 28), (cx + side * 13, g - 36)
        else:
            el, ha = (cx + side * 12.6, g - 17.6 + bob), (cx - side * 3.0, g - 18.4 + bob - (side > 0) * 1.6)
        c.ball(sh[0], sh[1], 4.2, 3.9, suit, z=9, mid=2.7, part=30 + side)
        c.limb([sh + (3.6,), el + (3.0,), ha + (2.4,)], suit, z=12 + (side > 0), mid=2.6, part=30 + side)
        c.ball(ha[0], ha[1], 2.6, 2.4, skin, z=15 + (side > 0), mid=2.4, part=32 + side)
    hx, hy = cx, g - 34.4 + bob
    c.ball(hx, hy, 4.9, 5.2, skin, z=10, mid=2.6, part=40)
    c.limb([(hx - 2.8, hy + 3.4, 1.8), (hx + 2.8, hy + 3.4, 1.8)], skin, z=11, mid=2.2, part=40)
    c.limb([(hx - 6, hy - 3.2, 1.0), (hx + 6, hy - 3.2, 1.0)], suit, z=16, mid=2.8, part=41)
    c.ball(hx, hy - 4.6, 4.6, 3.4, suit, z=13, mid=2.9, part=42)
    p = c.done(line=0.5)
    y = int(hy)
    p.rect(int(hx - 4), y - 1, 9, 2, INK)
    p.set(int(hx - 3), y - 1, suit[4])
    p.set(int(hx + 1), y - 1, suit[4])
    p.hline(int(hx - 2), int(hx + 2), y + 3, skin[0])
    p.rect(int(cx - 2), int(g - 28 + bob), 2, 2, P.RED[3])
    p.rect(int(cx + 1), int(g - 28 + bob), 2, 2, P.RED[3])
    p.set(int(cx), int(g - 28 + bob), P.RED[2])
    return p


# --- VII. the Gulf and the inside of the Gulp -----------------------------------------------------

def gloomling(pose):
    p = Pix(14, 13)
    hop = {0: 0, 1: -1, "wind": 1, "act": -2}[pose]
    blob(p, 7, 7 + hop, 5, 4.5, pal("08060e", "120e1e", "1e1830", "2c2444"))
    p.ellipse(5, 6 + hop, 1.5, 1.8, W)
    p.ellipse(9, 6 + hop, 1.5, 1.8, W)
    p.set(5, 7 + hop, INK)
    p.set(9, 7 + hop, INK)
    p.outline(rgba("4a4070"))
    return p


def nothing(pose):
    p = Pix(18, 22)
    bob = BOB[pose]
    # a hole in the world in the rough shape of a ghost, and only its outline is there
    for y in range(3 + bob, 18 + bob):
        hw = 5 if y > 6 + bob else 3 + (y - 3 - bob)
        for x in range(9 - hw, 9 + hw):
            p.set(x, y, rgba("000000", 230))
    for k in range(4):
        p.set(5 + k * 3, 18 + bob + k % 2, rgba("000000", 230))
    p.outline(rgba("b8b0d8"))
    p.set(7, 9 + bob, rgba("b8b0d8"))
    p.set(11, 9 + bob, rgba("b8b0d8"))
    return p


def gulf_eel(pose):
    p = serpent(pal("0a2a30", "14444c", "1e6066", "2a7e80"), pose, 24, 12)
    # glowing stripes down its length
    for x in range(4, 24, 4):
        for y in range(p.h):
            if p.get(x, y)[3] and p.get(x, y)[:3] != INK[:3]:
                p.set(x, y, rgba("71d5c2"))
                break
    return p


def gutworm(pose):
    p = Pix(18, 26)
    flesh = pal("6a2a3a", "a8465a", "d8707e", "f4a0a4")
    rear = {0: 0, 1: 1, "wind": -2, "act": 3}[pose]
    segs = 7
    for i in range(segs):
        t = i / (segs - 1)
        x = 9 + math.sin(t * 2.4 + rear * 0.3) * 3 + rear * t
        y = 23 - i * 3 - (rear if i > 3 else 0)
        r = 3.4 - t * 0.6
        blob(p, x, y, r, r * 0.8, flesh)
        p.set(int(x - r + 1), int(y), flesh[0])
    hx = 9 + math.sin(2.4 + rear * 0.3) * 3 + rear
    hy = 23 - (segs - 1) * 3 - rear
    # a round mouth ringed with little teeth
    p.ellipse(hx + 1, hy - 1, 1.6, 1.4, INK)
    for a in range(6):
        ang = a * math.pi / 3
        p.set(int(hx + 1 + math.cos(ang) * 2.4), int(hy - 1 + math.sin(ang) * 2), W)
    p.outline(INK)
    return p


def acid_blob(pose):
    p = slime(pal("2a5a12", "4a8a1e", "7ac03a", "b8f070"), pose, 16, 13, "blob")
    sq = {0: 0, 1: 1, "wind": 3, "act": -3}[pose]
    # bubbles rising through it
    for (x, y) in ((6, 9), (11, 7), (8, 12)):
        y2 = min(p.h - 2, y + sq // 2)
        if p.get(x, y2)[3]:
            p.set(x, y2, rgba("e8ffb0"))
    p.set(15, p.h - 1, rgba("7ac03a"))
    return p


def maw(pose):
    flesh = grow(pal("3a0e1a", "6a1e2e", "9a3444", "c45a62"), 6)
    c = Clay(42, 42)
    act, wind, walk = pose == "act", pose == "wind", pose == 1
    gape = 10.0 if act else 2.6 if wind else 6.4 if walk else 5.4
    cx, g = 21.0, 39.0
    cy = g - 18 + (1.6 if wind else -1 if act else 0.6 if walk else 0)
    # all mouth: a great round thing on two short legs
    for side in (-1, 1):
        up = 1.6 if walk and side < 0 else 0
        c.limb([(cx + side * 5.6, g - 8, 3.2), (cx + side * 6.4, g - 2.6 - up, 2.6)], flesh, z=-2, mid=2.0, part=10 + side)
        for k in (-1, 0, 1):
            c.limb([(cx + side * 6.4 + k * 1.8, g - 2.0 - up, 1.3), (cx + side * 6.4 + k * 2.6, g - 0.8 - up, 0.8)], flesh, z=1, mid=2.6, part=12 + side)
    c.ball(cx, cy, 14.6, 13.6, flesh, z=0, rz=9, mid=2.8, gain=2.6, look=rough(0.6, 3.4, 23), part=20)
    c.ball(cx, cy + 2.4, 11.6, gape + 1.4, flesh, z=11, rz=1.5, mid=1.6, part=21)
    c.ball(cx, cy + 2.4, 10.6, gape, [rgba("12040a"), rgba("2c0a16"), rgba("4a1222")], z=13, rz=1, mid=0.8, gain=0.5, part=22)
    if gape > 4:
        c.ball(cx + 0.6, cy + 2.4 + gape * 0.66, 5.6, gape * 0.36, P.PINK, z=15, rz=1, mid=2.2, part=23)
    p = c.done(line=0.45)
    for row in (-1, 1):
        for k in range(9):
            t = (k + 0.5) / 9 * 2 - 1
            x, y = cx + t * 9.6, cy + 2.4 + row * gape * math.sqrt(1 - t * t)
            for q in range(3 + (k % 2)):
                if abs(y - row * q - cy - 2.4) < gape + 1:
                    p.set(int(x), int(round(y - row * q - 0.5)), P.BONE[4])
                    if q < 1 + (k % 2):
                        p.set(int(x) + 1, int(round(y - row * q - 0.5)), P.BONE[3])
    for dx in (-5, 4):
        x, y = int(cx + dx), int(cy - 9.6)
        p.rect(x, y, 2, 2, P.LANTERN[4])
        p.set(x, y, P.LANTERN[5])
        p.set(x + 1, y + 1, INK)
    return p


# --- VIII. the Night Mill -------------------------------------------------------------------------

def cogbug(pose):
    p = bug(pal("3a2a1e", "6a4a2a", "9a6e3a", "c89a50"), pose, 14, 10, 6, True, P.LANTERN[5])
    # its shell is a cogwheel, and it turns
    cx = p.w / 2.0 - 0.8 + (1.4 if pose == "act" else -0.5 if pose == "wind" else 0)
    cy = p.h - 6.8 - (0.5 if pose == 1 else 0)
    turn = {0: 0.0, 1: 0.35, "wind": 0.7, "act": 1.05}[pose]
    for y in range(int(cy - 6), int(cy + 6)):
        for x in range(int(cx - 6), int(cx + 6)):
            dx, dy = x + 0.5 - cx, (y + 0.5 - cy) * 1.15
            d = math.hypot(dx, dy)
            r = 5.2 if math.sin(math.atan2(dy, dx) * 8 + turn * 8) > -0.1 else 4.1
            if d < r:
                t = -(dx + dy) / 8.0
                p.set(x, y, INK if d < 1.0 else P.GOLD[int(max(0, min(4, round(2.2 + t * 1.8 - (0.8 if 2.4 < d < 3.2 else 0)))))])
    edge(p)
    return p


def steam_wisp(pose):
    p = Pix(20, 20)
    bob = BOB[pose]
    puffs = ((8, 10, 4.5), (12, 8, 4), (11, 12, 3.6), (6, 13, 3)) if pose != "act" else ((8, 10, 5), (13, 8, 4.5), (12, 13, 4), (5, 13, 3.4))
    for (x, y, r) in puffs:
        blob(p, x, y + bob, r, r * 0.9, pal("9a9aaa", "c8c8d4", "e8e8f0", "ffffff"))
    p.set(9, 10 + bob, INK)
    p.set(12, 10 + bob, INK)
    p.hline(10, 11, 13 + bob, INK if pose != "wind" else rgba("8a8a9a"))
    p.outline(rgba("6a6a7a"))
    return p


def flour_golem(pose):
    p = golem(pal("6a5e4a", "a89a7a", "d8ccb0", "f4ecd8", "ffffff"), pose, 22, 24, core=P.LANTERN[4])
    # stitched like a flour sack, dust coming off it
    for y in range(8, 18, 3):
        for x in range(8, 20, 2):
            if p.get(x, y)[3] and p.get(x, y)[:3] != INK[:3]:
                p.set(x, y, rgba("8a7a5a"))
    for (x, y) in ((2, 6), (26, 9), (1, 14)):
        if x < p.w:
            p.set(x, y, rgba("ffffff", 160))
    return p


def overseer(pose):
    coat = pal("2a1a14", "4a2e22", "6a4430", "8a5e44")
    p = humanoid(coat, pose, skin=pal("a87a60", "c8967a", "e0b090", "f4c8a8"), weapon="staff", w=18, h=28, room=10)
    (hx, hy), (cx, cy) = p.at["head"], p.at["chest"]
    hx, hy, cx, cy = int(hx), int(hy), int(cx), int(cy)
    # a tall stovepipe hat with a brass band, and a moustache to match
    for y in range(hy - 13, hy - 3):
        for x in range(hx - 3, hx + 4):
            p.set(x, y, P.GOLD[3 if x < hx else 2] if y == hy - 5 else coat[1] if x < hx - 1 else coat[0])
    p.hline(hx - 6, hx + 6, hy - 3, coat[1])
    p.hline(hx - 5, hx + 6, hy - 2, coat[0])
    ex, ey = p.at["eye"]
    p.hline(ex - 1, ex + 3, ey + 3, coat[0])
    p.set(ex - 2, ey + 2, coat[0])
    # a watch chain across the waistcoat
    for k in range(6):
        p.set(cx - 2 + k, cy + 4 + int(1.6 * math.sin(k * 0.63)), P.GOLD[4] if k % 2 else P.GOLD[2])
    edge(p)
    return p


# --- IX. the Fretting Fields ----------------------------------------------------------------------

def worry(pose):
    p = Pix(18, 20)
    bob = BOB[pose]
    cx, cy = 9, 9 + bob
    grey = pal("1e1a28", "3a3448", "5a5070", "8a80a0")
    blob(p, cx, cy, 5.5, 5.5, grey)
    # scribbled over and over, like a thought you can't stop having
    for k in range(9):
        a1 = k * 1.7 + (0.5 if pose == 1 else 0)
        a2 = a1 + 2.4
        p.line(int(cx + math.cos(a1) * 5), int(cy + math.sin(a1) * 5), int(cx + math.cos(a2) * 4), int(cy + math.sin(a2) * 4), grey[3] if k % 2 else grey[0])
    p.ellipse(cx - 2, cy - 1, 1.5, 1.5, W)
    p.ellipse(cx + 2, cy - 1, 1.5, 1.5, W)
    p.set(cx - 2, cy, INK)
    p.set(cx + 2, cy, INK)
    p.line(cx - 3, cy - 4, cx - 1, cy - 3, INK)
    p.line(cx + 3, cy - 4, cx + 1, cy - 3, INK)
    p.set(cx + 6, cy - 4, rgba("8ac8ff"))  # a bead of sweat
    for i in range(3):
        p.set(cx - 3 + i * 3, cy + 6 + i % 2, grey[1])
    p.outline(INK)
    return p


def what_if(pose):
    p = Pix(16, 26)
    lean = {0: 0, 1: 1, "wind": -1, "act": 2}[pose]
    dark = rgba("2a2438")
    # a question mark that walks
    for a in range(18):
        ang = -math.pi + a * math.pi * 1.25 / 17
        x = 8 + math.cos(ang) * 5 + lean
        y = 8 + math.sin(ang) * 5
        p.ellipse(x, y, 1.6, 1.6, dark)
    for y in range(12, 18):
        p.rect(int(8 + lean * 0.5), y, 3, 1, dark)
    p.ellipse(9 + lean * 0.3, 22, 2, 2, dark)
    p.set(6 + lean, 6, P.RED[4])
    p.set(10 + lean, 6, P.RED[4])
    p.outline(rgba("8a80a8"))
    return p


def doubt(pose):
    robe = grow(pal("1e1c26", "34303e", "4a4458", "686078"))
    c = Clay(40, 48)
    act, wind = pose == "act", pose == "wind"
    sway = {0: 0.0, 1: 0.8, "wind": -1.6, "act": 2.6}[pose]
    cx, g = 20.0, 45.0
    c.cloth([(g - 31, cx - 5 + sway, cx + 5 + sway), (g - 18, cx - 7.4 + sway * 0.5, cx + 7.4 + sway * 0.5), (g + 0.4, cx - 13, cx + 13)], robe, z=0, mid=2.5, folds=6, deep=1.0, sway=0.4 + sway * 0.1,
            hem=lambda x: 1.2 * np.sin(x * 0.9), part=10)
    # a deep hood with nothing in it but one small light
    c.ball(cx + sway, g - 34, 7.4, 7.8, robe, z=5, mid=2.8, part=20)
    c.limb([(cx + sway + 1, g - 39.6, 3.0), (cx + sway + 4.4, g - 42.8, 0.8)], robe, z=5, mid=2.6, part=20)
    c.ball(cx + sway, g - 33, 4.7, 5.4, [rgba("08060e")], z=11, mid=0, part=21)
    if act or wind:
        for side in (-1, 1):
            y = g - 24 - (9 if wind else -4)
            c.limb([(cx + side * 6 + sway * 0.6, g - 25, 2.6), (cx + side * 12, (g - 25 + y) / 2 + 3, 2.8), (cx + side * 13.5, y, 2.0)], robe, z=6, mid=2.6, part=30 + side)
    p = c.done(line=0.5)
    x, y = int(cx + sway - 0.5), int(g - 33)
    p.set(x, y, P.LANTERN[5])
    for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        p.set(x + dx, y + dy, P.LANTERN[3] if not act else P.LANTERN[4])
    # many eyes opening in the robe
    for i, (dx, dy) in enumerate(((-4, -20), (3, -16), (-2, -10), (6, -7), (-8, -5))):
        shut = pose == 0 and i % 2 or pose == 1 and i % 3 == 0
        x, y = int(cx + dx + sway * 0.4), int(g + dy)
        if shut:
            p.hline(x - 1, x + 1, y, robe[0])
        else:
            p.hline(x - 1, x + 1, y, W)
            p.set(x, y, INK)
            p.set(x, y - 1, robe[0])
    return p


# --- X. Rimeglass Mere ----------------------------------------------------------------------------

def frostling(pose):
    p = slime(pal("6a9ac8", "9ac4e8", "c8e4f8", "f0faff", "ffffff"), pose, 16, 13, "blob")
    # frost spikes on its back
    for x in (6, 9, 12):
        for y in range(p.h):
            if p.get(x, y)[3]:
                p.line(x, y, x, max(0, y - 3), rgba("f0faff"))
                break
    return p


def rimeknight(pose):
    plate = pal("4a6a8a", "7a9ab8", "a8c8e0", "d8ecf8")
    p = humanoid(plate, pose, skin=plate, helm=rgba("c8e4f4"), glow_eyes=P.TEAL[5], w=24, h=28, cape=pal("22405e", "3a6084", "5a88ac", "84b0d0"))
    # a long lance of ice held level
    x, y = p.at["hand"]
    a = {0: -0.12, 1: -0.08, "wind": -0.55, "act": 0.02}[pose]
    for k in range(-7, 15):
        for q in (0, 1):
            t = 1 if k < 11 else 0
            if q <= t:
                p.set(int(round(x + math.cos(a) * k)), int(round(y + math.sin(a) * k + q)), W if q == 0 and k > 0 else rgba("a8d8f4") if k > 0 else rgba("5a88ac"))
    for q in (-2, -1, 2, 3):
        p.set(int(round(x + 1)), int(round(y + q)), rgba("e8f6ff"))
    edge(p)
    return p


# --- XI. the Choir Cliffs -------------------------------------------------------------------------

def stoneface(pose):
    stone = grow(pal("3a3834", "5a5650", "7a766e", "9e9a90", "c0bcb0"), 6)
    c = Clay(40, 42)
    act, wind, walk = pose == "act", pose == "wind", pose == 1
    cx, g = 20.0, 39.0
    cy = g - 18 + (0.8 if walk else 0) + (1.4 if wind else 0)
    look = both(rough(0.8, 3.4, 25), rough(0.3, 1.6, 26))
    # a great carved head on two stubby legs, mouth sealed shut
    for side in (-1, 1):
        up = 1.4 if walk and side < 0 else 0
        c.limb([(cx + side * 5, g - 7, 3.2), (cx + side * 5.4, g - 2.4 - up, 3.0)], stone, z=-2, mid=2.0, look=look, part=10 + side)
    c.ball(cx, cy, 13.2, 14.4, stone, z=0, rz=8, mid=2.7, gain=2.5, look=look, part=20)
    for side in (-1, 1):
        c.ball(cx + side * 13.0, cy + 1, 2.4, 4.4, stone, z=2, mid=2.4, look=look, part=22 + side)
    c.limb([(cx - 9.0, cy - 5.2 + (1 if act else 0), 1.9), (cx, cy - 4.0 + (1.4 if act else 0), 2.2), (cx + 9.0, cy - 5.2 + (1 if act else 0), 1.9)], stone, z=9, mid=3.6, look=look, part=24)
    c.limb([(cx, cy - 3.4, 1.6), (cx, cy + 3.0, 2.4)], stone, z=10, mid=3.4, look=look, part=25)
    p = c.done(line=0.5)
    for side in (-1, 1):
        x, y = int(cx + side * 5.6 - 1.5), int(cy - 1.4)
        p.rect(x, y, 4, 2, P.LANTERN[4] if act or wind else stone[0])
        if act or wind:
            p.hline(x + 1, x + 2, y, P.LANTERN[5])
    # the mouth: stitched with iron
    y = int(cy + 7.4)
    p.hline(int(cx - 6), int(cx + 5), y, stone[0])
    p.hline(int(cx - 5), int(cx + 4), y + 1, stone[1])
    for k in range(5):
        x = int(cx - 5 + k * 2.4)
        p.vline(x, y - 2, y + 2, P.STONE[1])
        p.set(x, y - 2, P.STONE[4])
    for (dx, dy) in ((-8, -10), (-7, -9), (-7, -8), (-6, -7), (8, 4), (9, 5), (8, 6)):
        p.set(int(cx + dx), int(cy + dy), stone[0])
    for (dx, dy) in ((-10, 6), (-9, 7), (-10, 8), (7, -11), (8, -11)):
        p.set(int(cx + dx), int(cy + dy), P.MOSS[3])
    return p


def silencer(pose):
    veil = grow(pal("8a8498", "aaa4b8", "cac4d8", "eae4f4"))
    c = Clay(38, 48)
    act, wind = pose == "act", pose == "wind"
    sway = {0: 0.0, 1: 0.7, "wind": -1.4, "act": 2.4}[pose]
    cx, g = 19.0, 45.0
    c.cloth([(g - 30, cx - 4 + sway, cx + 4 + sway), (g - 16, cx - 6.6 + sway * 0.5, cx + 6.6 + sway * 0.5), (g + 0.4, cx - 11, cx + 11)], veil, z=0, mid=2.6, folds=6, deep=0.9, sway=0.4 + sway * 0.1,
            hem=lambda x: -2.6 * np.abs(np.sin(x * 0.8)), part=10)
    c.cloth([(g - 40, cx - 3.4 + sway, cx + 3.4 + sway), (g - 35, cx - 5.4 + sway, cx + 5.4 + sway), (g - 25, cx - 7.6 + sway * 0.8, cx + 7.6 + sway * 0.8)], veil, z=3, mid=3.0, folds=4, deep=0.5, part=11)
    c.ball(cx + sway, g - 34, 4.2, 5.4, veil, z=7, mid=3.5, gain=1.6, part=12)
    c.limb([(cx + 6 + sway * 0.6, g - 23, 2.8), (cx + 8.4 + sway * 0.4, g - 17.6, 2.8), (cx + 3.4 + sway, g - 25, 1.8)], veil, z=12, mid=2.9, part=13)
    c.limb([(cx + 2.6 + sway, g - 26, 1.0), (cx + 0.8 + sway, g - 31.4, 0.65)], veil, z=16, mid=4.0, part=14)
    if act:
        c.limb([(cx - 6, g - 23, 2.8), (cx - 11, g - 25, 2.4), (cx - 13, g - 31, 1.4)], veil, z=12, mid=3.0, part=15)
    p = c.done(line=0.45)
    x, y = int(cx + sway), int(g - 34.6)
    for dx in (-3, 1):
        p.hline(x + dx, x + dx + 1, y, rgba("2a2438"))
        if act:
            p.hline(x + dx, x + dx + 1, y + 1, INK)
    if act:
        for k in range(4):
            p.set(int(cx + 11 + k * 2), int(g - 36 - k), rgba("eae4f4", 210 - k * 30))
    return p


# --- XII. Daybreak Rim ----------------------------------------------------------------------------

def dusk_knight(pose):
    plate = pal("2a1e3e", "44305e", "62467e", "8a66a8")
    return humanoid(plate, pose, weapon="sword", helm=rgba("f6b93b"), glow_eyes=P.EMBER[5], w=18, h=26, room=2, cape=pal("6a1c28", "a83a34", "e0703a", "f6b93b"))


def falling_star(pose):
    p = Pix(22, 22)
    bob = BOB[pose]
    cx, cy = 13, 9 + bob
    # a tail of sparks behind it
    for i in range(7):
        p.set(cx - 4 - i, cy + 3 + i // 2, P.LANTERN[5] if i % 2 else rgba("fff0a0", 160))
    pts = []
    for k in range(10):
        a = -math.pi / 2 + k * math.pi / 5
        r = 6 if k % 2 == 0 else 2.6
        pts.append((cx + math.cos(a) * r, cy + math.sin(a) * r))
    for y in range(int(cy - 7), int(cy + 7)):
        for x in range(int(cx - 7), int(cx + 7)):
            inside = False
            j = len(pts) - 1
            for i in range(len(pts)):
                xi, yi = pts[i]
                xj, yj = pts[j]
                if (yi > y + 0.5) != (yj > y + 0.5) and x + 0.5 < (xj - xi) * (y + 0.5 - yi) / (yj - yi + 1e-9) + xi:
                    inside = not inside
                j = i
            if inside:
                p.set(x, y, P.LANTERN[4] if y > cy else P.LANTERN[5])
    p.set(cx - 1, cy, INK)
    p.set(cx + 2, cy, INK)
    p.hline(cx, cx + 1, cy + 2, INK if pose != "act" else P.EMBER[3])
    p.outline(rgba("8a5a12"))
    return p


def eclipse_guard(pose):
    p = golem(pal("1a1424", "2a2238", "3e3450", "564a6a", "6e6086"), pose, 26, 30, core=P.LANTERN[5])
    # its head is the moon across the sun: black, with a ring of gold round it
    cx, cy = p.at["head"]
    for y in range(int(cy - 9), int(cy + 9)):
        for x in range(int(cx - 9), int(cx + 9)):
            d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if d < 5.4:
                p.set(x, y, rgba("08060e"))
            elif d < 6.8:
                p.set(x, y, P.LANTERN[5] if (x + y) % 3 else P.LANTERN[4])
            elif d < 7.8 and math.sin(math.atan2(y + 0.5 - cy, x + 0.5 - cx) * 7 + (pose == 1)) > 0.3:
                p.set(x, y, P.GOLD[3])
    for dx in (-2, 1):
        p.set(int(cx) + dx, int(cy), P.LANTERN[4] if pose in ("wind", "act") else rgba("3a3050"))
    return p


# --- what bosses bring along ----------------------------------------------------------------------

def mirage(pose):
    p = quadruped(pal("b8c6d8", "dce6f0", "eef4fa", "ffffff"), pose, 36, 26, "stag")
    for x in range(p.w):
        for y in range(p.h):
            c = p.get(x, y)
            if c[3]:
                p.set(x, y, (c[0], c[1], c[2], 150))
    return p


def vigil_lamp(pose):
    p = Pix(16, 32)
    iron = pal("1e1a14", "3a3022", "5a4a32", "7a6646")
    glow = {0: P.LANTERN[4], 1: P.LANTERN[5], "wind": W, "act": W}[pose]
    p.rect(4, 28, 8, 3, iron[1])
    p.rect(6, 26, 4, 2, iron[2])
    p.rect(7, 10, 2, 16, iron[2])
    p.set(7, 12, iron[3])
    # the lantern box, burning gold
    p.rect(3, 2, 10, 2, iron[3])
    for y in range(4, 10):
        p.hline(4, 11, y, P.LANTERN[3])
    p.ellipse(7.5, 6.5, 2, 2.6, glow)
    p.vline(4, 4, 9, iron[1])
    p.vline(11, 4, 9, iron[1])
    p.hline(4, 11, 10, iron[1])
    p.set(7, 0, iron[3])
    p.set(8, 0, iron[3])
    p.outline(INK)
    return p


def morsel(pose):
    p = Pix(16, 15)
    crust = pal("7a4a1e", "b8742e", "dca050", "f4d090")
    hop = {0: 0, 1: -1, "wind": 0, "act": -1}[pose]
    # a bread roll on little legs, scored across the top
    blob(p, 8, 7 + hop, 6, 4.5, crust)
    for x in (5, 8, 11):
        p.line(x - 1, 4 + hop, x + 1, 6 + hop, crust[0])
    p.set(10, 8 + hop, INK)
    p.set(12, 8 + hop, INK)
    p.set(11, 10 + hop, P.RED[3])
    step = STEP[pose] % 2
    p.set(5 + step, 12 + hop, INK)
    p.set(6 + step, 13 + hop, INK)
    p.set(10 - step, 12 + hop, INK)
    p.set(11 - step, 13 + hop, INK)
    p.outline(INK)
    return p


FOES = {
    # I. the Gloaming Stair
    "duskmoth": lambda pose: moth(pal("2a1a3a", "5a3a6a", "c87a4a", "f6b93b"), pose, 20, 14, spots=P.LANTERN[5]),
    "wickling": wickling,
    "lampwisp": lampwisp,
    "old_lamppost": lambda pose: lamppost(pose),
    # II. the Long Table
    "crumbling": crumbling,
    "jelly_mold": jelly_mold,
    "spoonbat": spoonbat,
    "teapot_tyrant": teapot,
    # III. Storybook Vale
    "inkblot": inkblot,
    "paper_crow": paper_crow,
    "page_soldier": page_soldier,
    "grim_quill": grim_quill,
    # IV. the Sea of Sleep
    "sleepwalker": sleepwalker,
    "dream_jelly": lambda pose: jellyfish(pal("7a5aa8", "b88ae0", "e0c0ff", "fff0ff"), pose),
    "snore_crab": lambda pose: crab(pal("6a3a5a", "9a5a80", "c880a8", "e8a8c8"), pose, cap=rgba("6a78c8")),
    "insomniac": insomniac,
    # V. Owlwatch Wood
    "nightfox": nightfox,
    "owlet": owlet,
    "bramble_boar": bramble_boar,
    "gloomhound": gloomhound,
    # VI. the Midnight Market
    "pickpocket": pickpocket,
    "lantern_moth": lambda pose: moth(pal("3a2a1a", "6a5030", "a88a5a", "d8c08a"), pose, 20, 14, belly=P.LANTERN[5]),
    "masker": masker,
    "bouncer": bouncer,
    # no foe at all: it turns up on patrols, all gold, and wants to be left alone
    "glimmermoth": lambda pose: moth(pal("8a5a10", "d89a28", "ffd45a", "fff4b8"), pose, 18, 13, spots=rgba("ffffff"), belly=rgba("fffbe0")),
    # VII. the Gulf
    "gloomling": gloomling,
    "nothing": nothing,
    "gulf_eel": gulf_eel,
    "gutworm": gutworm,
    "acid_blob": acid_blob,
    "maw": maw,
    # VIII. the Night Mill
    "cogbug": cogbug,
    "steam_wisp": steam_wisp,
    "flour_golem": flour_golem,
    "overseer": overseer,
    # IX. the Fretting Fields
    "worry": worry,
    "what_if": what_if,
    "dread_crow": lambda pose: bird(pal("08060e", "16121e", "26202e", "3a3244"), pose, 20, 16, "crow"),
    "doubt": doubt,
    # X. Rimeglass Mere
    "frostling": frostling,
    "ice_moth": lambda pose: moth(pal("4a7aa8", "8ab8e0", "c8e8ff", "ffffff"), pose, 20, 14, spots=rgba("ffffff")),
    "glass_crab": lambda pose: crab(pal("6a9ab8", "a8d0e8", "d8f0ff", "ffffff"), pose, glass=True),
    "rimeknight": rimeknight,
    # XI. the Choir Cliffs
    "mute_moth": lambda pose: moth(pal("4a4650", "7a7682", "aaa6b2", "d8d4de"), pose, 20, 14, spots=rgba("2a2632")),
    "shrike": lambda pose: bird(pal("4a4a56", "8a8a98", "c8c8d4", "f0f0f8"), pose, 20, 15, "shrike"),
    "stoneface": stoneface,
    "silencer": silencer,
    # XII. Daybreak Rim
    "nightmoth": lambda pose: moth(pal("0e0c2a", "1e1a50", "2c2870", "3a3480", "5c56b8"), pose, 22, 15, spots=rgba("ffe07a")),
    "dusk_knight": dusk_knight,
    "falling_star": falling_star,
    "eclipse_guard": eclipse_guard,
    # helpers that only bosses bring
    "mirage": mirage,
    "vigil_lamp": vigil_lamp,
    "morsel": morsel,
}
