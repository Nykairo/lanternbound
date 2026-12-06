"""The foes of the Night Road, and the helpers bosses bring to their own fights.

Same rules as foes.py: drawn facing right, poses 0 and 1 (idle/walk), "wind" (about to
strike) and "act" (striking). Each hour of the night has its own family of shapes.
"""
import math

from px import Pix, rgba, darker, lighter, smooth_noise
import palette as P
from foes import blob, eye, pal, wisp, humanoid, quadruped, bug, flyer, slime, golem, serpent

INK = P.INK
W = P.WHITE
CLEAR = (0, 0, 0, 0)

BOB = {0: 0, 1: -1, "wind": 1, "act": -2}
STEP = {0: 0, 1: 1, "wind": 0, "act": 2}


# --- shared body plans ---------------------------------------------------------------------------

def moth(ramp, pose, w=20, h=14, spots=None, belly=None):
    """A moth with patterned wings; spots are the eye-marks, belly a glowing abdomen."""
    p = Pix(w + 4, h + 6)
    flap = {0: 0, 1: 3, "wind": -2, "act": 4}[pose]
    cx, cy = w / 2 + 2, h / 2 + 3
    for s in (-1, 1):
        # fore wing and hind wing, the fore one lifting with the beat
        for (rx, ry, oy) in ((w * 0.3, h * 0.32 + flap * 0.25, -2 - flap * 0.4), (w * 0.22, h * 0.24, 3)):
            wx = cx + s * (rx * 0.9 + 1)
            for y in range(int(cy + oy - ry - 1), int(cy + oy + ry + 2)):
                for x in range(int(wx - rx - 1), int(wx + rx + 2)):
                    if ((x + 0.5 - wx) / rx) ** 2 + ((y + 0.5 - cy - oy) / max(1, ry)) ** 2 <= 1:
                        edge = ((x + 0.5 - wx) / rx) ** 2 + ((y + 0.5 - cy - oy) / max(1, ry)) ** 2 > 0.6
                        p.set(x, y, ramp[1] if edge else ramp[2])
            if spots:
                p.set(int(wx), int(cy - 2 - flap * 0.4), spots)
                p.set(int(wx) + s, int(cy - 2 - flap * 0.4), darker(spots, 0.3))
    for y in range(int(cy - 3), int(cy + 5)):
        p.set(int(cx), y, ramp[0])
        p.set(int(cx) + 1, y, ramp[1])
    if belly:
        p.rect(int(cx), int(cy + 2), 2, 3, belly)
        p.set(int(cx), int(cy + 2), W)
    p.line(int(cx), int(cy - 3), int(cx - 2), int(cy - 6), ramp[3] if len(ramp) > 3 else ramp[2])
    p.line(int(cx + 1), int(cy - 3), int(cx + 3), int(cy - 6), ramp[3] if len(ramp) > 3 else ramp[2])
    p.set(int(cx + 1), int(cy - 2), INK)
    p.outline(INK)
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
    p = Pix(w + 4, h + 6)
    bob = {0: 0, 1: 1, "wind": 1, "act": -1}[pose]
    claw = {0: 0, 1: 1, "wind": -2, "act": 3}[pose]
    cx, cy = w / 2 + 2, h / 2 + 3 + bob
    for i in range(3):
        for s in (-1, 1):
            lx = cx + s * (w * 0.18 + i * 2)
            p.line(int(lx), int(cy + 1), int(lx + s * 3), int(cy + h * 0.45 + (i + bob) % 2), ramp[0])
    blob(p, cx, cy, w * 0.34, h * 0.3, ramp)
    if glass:
        p.line(int(cx - w * 0.2), int(cy - 2), int(cx - w * 0.05), int(cy - 3), W)
        p.set(int(cx + w * 0.15), int(cy - 1), lighter(ramp[-1], 0.4))
    # claws reaching forward
    for s, size in ((1, 3.2), (-1, 2.4)):
        bx = cx + s * (w * 0.38 + claw * (1 if s > 0 else 0.3))
        by = cy - h * 0.2
        blob(p, bx, by, size, size * 0.85, ramp)
        p.set(int(bx + s * size * 0.6), int(by), INK)
    # eyes on stalks
    for ex in (cx - 2, cx + 2):
        p.line(int(ex), int(cy - h * 0.25), int(ex), int(cy - h * 0.25 - 3), ramp[0])
        p.set(int(ex), int(cy - h * 0.25 - 4), W if not glass else P.TEAL[5])
    if cap:
        # a nightcap flopping over one side
        for i in range(6):
            p.set(int(cx - 3 + i), int(cy - h * 0.38 - 1), cap if i % 2 else W)
        p.line(int(cx + 3), int(cy - h * 0.38 - 1), int(cx + 6), int(cy - h * 0.38 + 2), cap)
        p.set(int(cx + 6), int(cy - h * 0.38 + 3), W)
    p.outline(INK)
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
    from nightbosses import poly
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
    p = humanoid(paper, pose, skin=paper, weapon="sword", w=16, h=24)
    # lines of text across the chest and a folded paper hat
    for y in (10, 12, 14, 16):
        for x in range(8, 14):
            if p.get(x, y)[3] and (x + y) % 3:
                p.set(x, y, rgba("8a7a6a"))
    for i in range(7):
        p.set(7 + i, 3 - min(i, 6 - i) // 2, paper[3])
    p.set(10, 0, P.RED[4])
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
    gown = pal("6a6a90", "9a9ac0", "d8d8f0", "f4f4ff")
    skin = pal("a88070", "c8a088", "e8c4a8", "f8dcc4")
    p = Pix(22, 28)
    sway = {0: 0, 1: 1, "wind": -1, "act": 2}[pose]
    cx = 10
    # a long nightgown to the ankles
    for y in range(11, 26):
        hw = 3 + (y - 11) // 4
        p.hline(cx - hw + sway // 2, cx + hw + sway // 2, y, gown[2] if y % 5 else gown[1])
    p.set(cx - 1 + STEP[pose] % 2, 26, skin[1])
    p.set(cx + 2 - STEP[pose] % 2, 26, skin[1])
    blob(p, cx + 1 + sway, 7, 4, 4, skin)
    # eyes shut tight, arms out in front
    p.hline(cx + 1 + sway, cx + 2 + sway, 7, INK)
    p.hline(cx + 4 + sway, cx + 5 + sway, 7, INK)
    reach = 2 if pose == "act" else 0
    for y in (12, 14):
        p.hline(cx + 3, cx + 9 + reach, y, gown[2])
        p.set(cx + 10 + reach, y, skin[2])
    # the nightcap, flopping
    for i in range(7):
        p.set(cx - 2 + i + sway, 3 - min(i, 4) // 2, gown[0] if i % 2 else gown[3])
    p.line(cx - 2 + sway, 3, cx - 5 + sway, 6, gown[0])
    p.set(cx - 5 + sway, 7, W)
    p.outline(INK)
    return p


def insomniac(pose):
    p = Pix(24, 34)
    robe = pal("1e1a2e", "2e2844", "443c60", "5e5480")
    skin = pal("8a8494", "a8a2b4", "c8c2d4", "e4e0ee")
    twitch = {0: 0, 1: 1, "wind": -1, "act": 2}[pose]
    cx = 12
    for y in range(12, 32):
        hw = 3 + (y - 12) // 5
        p.hline(cx - hw, cx + hw, y, robe[2] if y % 4 else robe[1])
    blob(p, cx + twitch // 2, 7, 5, 6, skin)
    # huge round eyes, rings under them, never closing
    for ex in (cx - 2, cx + 3):
        p.ellipse(ex + twitch // 2, 6, 2, 2, W)
        p.set(ex + twitch // 2, 6, INK)
        p.hline(ex - 2 + twitch // 2, ex + 1 + twitch // 2, 9, robe[3])
    p.set(cx + twitch // 2, 11, INK)
    # long fingers clutching a cup of something strong
    p.line(cx + 4, 15, cx + 9 + twitch, 18, skin[1])
    p.rect(cx + 9 + twitch, 17, 3, 3, W)
    p.set(cx + 10 + twitch, 16, rgba("8a5a3a"))
    # spiky, slept-on hair
    for k in range(5):
        p.line(cx - 4 + k * 2 + twitch // 2, 2, cx - 5 + k * 2 + twitch // 2, -1 + k % 2, robe[0])
    p.outline(INK)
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
    # a white tip to the tail and two lamp-bright eyes
    p.set(2, 5 + (1 if pose == 1 else 0), W)
    p.set(3, 5 + (1 if pose == 1 else 0), W)
    for x in range(p.w):
        for y in range(p.h):
            if p.get(x, y)[:3] == INK[:3] and 15 < x < 25 and y < 9 and p.get(x - 1, y)[3] and p.get(x + 1, y)[3]:
                p.set(x, y, P.LANTERN[5])
    return p


def bramble_boar(pose):
    p = Pix(30, 22)
    hide = pal("2a1e1a", "4a342a", "6a4a3a", "8a6a52")
    stretch = {0: 0, 1: 0, "wind": -2, "act": 3}[pose]
    bob = 1 if pose == 1 else 0
    cx, cy = 13, 12 + bob
    blob(p, cx, cy, 10 + stretch / 2, 6, hide)
    for i, lx in enumerate((6, 10, 16, 20)):
        swing = (1 if (i + (pose == 1)) % 2 else -1) if pose in (1, "act") else 0
        p.line(lx, cy + 4, lx + swing, 20, hide[0])
        p.set(lx + swing, 21, INK)
    hx = cx + 10 + stretch
    blob(p, hx, cy + 1, 4.5, 4, hide)
    p.rect(hx + 3, cy + 1, 3, 3, hide[3])  # snout
    p.set(hx + 5, cy + 2, INK)
    p.line(hx + 2, cy + 3, hx + 4, cy, W)  # tusk
    p.set(hx + 1, cy - 1, P.RED[4])
    # brambles growing down its back
    for x in range(cx - 8, cx + 7, 2):
        y = cy - 6 - (x % 3 == 0)
        p.line(x, cy - 5, x + 1, y - 2, P.GRASS[2])
        p.set(x + 1, y - 3, P.RED[3] if x % 4 == 0 else P.GRASS[3])
    p.line(cx - 10, cy - 2, cx - 13, cy - 4, hide[1])
    p.outline(INK)
    return p


def gloomhound(pose):
    p = quadruped(pal("0e0c16", "1c1828", "2c263e", "403856"), pose, 34, 24, "dog")
    # ragged edges of shadow and eyes like coals
    for x in range(4, 30, 3):
        for y in range(p.h):
            if p.get(x, y)[3]:
                if y > 0:
                    p.set(x, y - 1, rgba("1c1828", 160))
                break
    for x in range(p.w):
        for y in range(p.h):
            if p.get(x, y)[:3] == INK[:3] and x > p.w * 0.7 and y < p.h * 0.5 and p.get(x - 1, y)[3] and p.get(x + 1, y)[3]:
                p.set(x, y, P.EMBER[5])
    return p


# --- VI. the Midnight Market ----------------------------------------------------------------------

def pickpocket(pose):
    cloak = pal("1e1a2a", "2e2840", "443c5c", "5a5078")
    body = humanoid(cloak, pose, hunched=True, skin=pal("6a5a50", "8a7868", "a89482", "c8b4a0"), weapon="dagger", w=14, h=20)
    p = Pix(body.w + 4, body.h + 2)
    p.paste(body, 4, 2)
    crouch = 1 if pose == "wind" else 0
    ox = 6 + (1 if pose == "act" else 0)
    # a deep hood pulled over the head, only the eyes showing
    for y in range(1 + crouch, 8 + crouch):
        hw = min(5, 2 + (y - crouch))
        p.hline(ox + 6 - hw, ox + 6 + hw, y, cloak[1] if y > 2 + crouch else cloak[2])
    p.set(ox + 7, 6 + crouch, P.LANTERN[4])
    p.set(ox + 9, 6 + crouch, P.LANTERN[4])
    # and a sack of somebody else's things over the shoulder
    for y in range(10, 18):
        hw = 2 if y in (10, 17) else 3
        p.hline(3 - hw + 2, 3 + hw + 2, y, rgba("8a6a3a") if y > 12 else rgba("b08a50"))
    p.set(4, 9, rgba("6a4a2a"))
    p.set(3, 14, P.GOLD[4])
    p.outline(INK)
    return p


def masker(pose):
    coat = pal("3a1428", "5a1e3c", "7a2a54", "a03a6e")
    p = humanoid(coat, pose, skin=pal("c8a088", "e0b896", "f2c9a5", "fde2c8"), w=16, h=24)
    mask_face(p, 9 if pose != "act" else 10, 5 if pose != "wind" else 6, rgba("f4f0e8"))
    # a feather in the hat and a cape behind
    p.hline(6, 13, 1, coat[0])
    p.line(12, 1, 15, -2, P.GOLD[4])
    for y in range(9, 22):
        p.set(4, y, coat[0])
        p.set(3, y + 1 if y < 21 else y, coat[1])
    p.outline(INK)
    return p


def bouncer(pose):
    p = Pix(30, 36)
    suit = pal("141218", "22202a", "34323e", "4a4856")
    skin = pal("8a5a3a", "aa7450", "c88e68", "e0aa84")
    cx = 15
    step = STEP[pose]
    for lx, off in ((cx - 6, step), (cx + 2, -step)):
        p.rect(lx + off // 2, 28, 5, 7, suit[1])
        p.rect(lx + off // 2 - 1, 34, 6, 2, INK)
    # a wall of a man in a good suit
    for y in range(12, 29):
        hw = 11 if y < 20 else 9
        p.hline(cx - hw, cx + hw, y, suit[2] if abs(y % 9 - 4) > 1 else suit[1])
    p.line(cx, 12, cx, 28, suit[0])
    p.set(cx - 1, 14, W)
    p.set(cx + 1, 14, W)
    p.rect(cx - 1, 15, 3, 2, P.RED[3])  # bow tie
    arms = {0: 0, 1: 0, "wind": -4, "act": 3}[pose]
    if pose in (0, 1):
        # arms folded across the chest
        p.hline(cx - 9, cx + 9, 19, suit[3])
        p.hline(cx - 9, cx + 9, 20, suit[3])
        p.rect(cx - 9, 19, 3, 3, skin[2])
        p.rect(cx + 7, 18, 3, 3, skin[2])
    else:
        for s in (-1, 1):
            p.line(cx + s * 11, 14, cx + s * 14, 24 + arms, suit[2])
            blob(p, cx + s * 14, 25 + arms, 2.5, 2.5, skin)
    blob(p, cx, 7, 5, 5.5, skin)
    # bowler hat and dark glasses
    p.hline(cx - 6, cx + 6, 3, suit[1])
    p.rect(cx - 4, 0, 9, 3, suit[2])
    p.hline(cx - 4, cx + 4, 6, INK)
    p.set(cx - 3, 6, suit[3])
    p.hline(cx - 2, cx + 2, 10, skin[0])
    p.outline(INK)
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
    p = Pix(32, 30)
    flesh = pal("3a0e1a", "6a1e2e", "9a3444", "c45a62")
    gape = {0: 4, 1: 5, "wind": 2, "act": 9}[pose]
    step = STEP[pose]
    # all mouth: a great round thing on two short legs
    blob(p, 16, 13, 13, 11, flesh)
    p.ellipse(16, 15, 10, gape, rgba("12040a"))
    for k in range(7):
        tx = 8 + k * 2.6
        p.line(int(tx), int(15 - gape), int(tx + 1), int(15 - gape + 2), W)
        p.line(int(tx + 1), int(15 + gape), int(tx), int(15 + gape - 2), W)
    if gape > 4:
        p.ellipse(18, 15 + gape - 3, 4, 2, P.PINK[3])
    p.set(11, 4, P.LANTERN[5])
    p.set(21, 4, P.LANTERN[5])
    p.rect(10 - step // 2, 24, 4, 5, flesh[1])
    p.rect(19 + step // 2, 24, 4, 5, flesh[1])
    p.outline(INK)
    return p


# --- VIII. the Night Mill -------------------------------------------------------------------------

def cogbug(pose):
    p = bug(pal("3a2a1e", "6a4a2a", "9a6e3a", "c89a50"), pose, 14, 10, 6, False, P.LANTERN[5])
    # its shell is a cogwheel
    cx = 9 + (2 if pose == "act" else 0)
    cy = 7 + {0: 0, 1: 1, "wind": 1, "act": -1}[pose]
    for k in range(8):
        a = k * math.pi / 4 + (0.4 if pose == 1 else 0)
        p.set(int(cx + math.cos(a) * 5), int(cy - 1 + math.sin(a) * 4), rgba("e0b050"))
    p.set(cx, cy - 1, INK)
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
    body = humanoid(coat, pose, skin=pal("a87a60", "c8967a", "e0b090", "f4c8a8"), weapon="staff", w=18, h=28)
    p = Pix(body.w, body.h + 7)
    p.paste(body, 0, 7)
    crouch = 1 if pose == "wind" else 0
    hx = 2 + (1 if pose == "act" else 0) + 8
    top = 8 + crouch
    # a tall stovepipe hat with a brass band
    p.hline(hx - 5, hx + 5, top, coat[0])
    for y in range(top - 7, top):
        p.hline(hx - 3, hx + 3, y, coat[0] if y != top - 2 else P.GOLD[3])
    # a watch chain across the waistcoat, and a whistle on a cord
    for x in range(hx - 2, hx + 3):
        p.set(x, top + 13 + (x % 2), P.GOLD[4])
    p.set(hx + 5, top + 6, rgba("c8c8d8"))
    p.set(hx + 6, top + 6, rgba("e8e8f0"))
    p.outline(INK)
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
    p = Pix(26, 36)
    robe = pal("1e1c26", "34303e", "4a4458", "686078")
    sway = {0: 0, 1: 1, "wind": -1, "act": 2}[pose]
    cx = 13
    for y in range(6, 34):
        hw = 3 + (y - 6) // 3
        p.hline(cx - hw + sway // 2, cx + hw + sway // 2, y, robe[2] if (y // 3) % 2 else robe[1])
    # a deep hood with nothing in it but one small light
    p.ellipse(cx + sway // 2, 7, 5, 5, robe[3])
    p.ellipse(cx + sway // 2, 8, 3, 3.5, rgba("08060e"))
    p.set(cx + sway // 2, 8, P.LANTERN[4])
    # many eyes opening in the robe
    for (x, y) in ((cx - 4, 18), (cx + 3, 22), (cx - 2, 27), (cx + 5, 29), (cx - 6, 31)):
        if pose != 0 or (x + y) % 2:
            p.hline(x + sway // 2, x + 1 + sway // 2, y, W)
            p.set(x + sway // 2, y, INK)
    p.outline(INK)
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
    p = humanoid(plate, pose, skin=plate, helm=rgba("e8f6ff"), glow_eyes=P.TEAL[5], w=20, h=28)
    # a long lance of ice held level
    reach = 4 if pose == "act" else -2 if pose == "wind" else 0
    y = 15
    for x in range(10, 24):
        xx = x + reach
        if 0 <= xx < p.w:
            p.set(xx, y, rgba("c8e8ff") if x % 3 else W)
    p.outline(INK)
    return p


# --- XI. the Choir Cliffs -------------------------------------------------------------------------

def stoneface(pose):
    p = Pix(28, 30)
    stone = pal("3a3834", "5a5650", "7a766e", "9e9a90", "c0bcb0")
    step = STEP[pose]
    # a great carved head on two stubby legs, mouth sealed shut
    for y in range(2, 24):
        for x in range(4, 24):
            n = smooth_noise(x, y, 3, 2)
            if ((x - 14) / 10) ** 2 + ((y - 13) / 11.5) ** 2 <= 1:
                p.set(x, y, stone[2] if n < 0.5 else stone[3])
    p.hline(8, 12, 9, stone[0])
    p.hline(16, 20, 9, stone[0])
    ey = 11
    for ex in (10, 18):
        p.rect(ex - 1, ey, 3, 2, stone[0] if pose not in ("wind", "act") else P.LANTERN[4])
    p.vline(14, 11, 16, stone[1])
    # the mouth: stitched with stone
    p.hline(10, 18, 19, stone[0])
    for x in range(11, 18, 2):
        p.set(x, 18, stone[0])
        p.set(x, 20, stone[0])
    for (x, y) in ((7, 5), (21, 15), (9, 21)):
        p.set(x, y, stone[0])  # cracks
    p.rect(8 + step // 2, 24, 4, 5, stone[1])
    p.rect(16 - step // 2, 24, 4, 5, stone[1])
    p.outline(INK)
    return p


def silencer(pose):
    p = Pix(24, 36)
    veil = pal("8a8498", "aaa4b8", "cac4d8", "eae4f4")
    sway = {0: 0, 1: 1, "wind": -1, "act": 2}[pose]
    cx = 12
    for y in range(4, 34):
        hw = 3 + (y - 4) // 4
        p.hline(cx - hw + sway // 2, cx + hw + sway // 2, y, veil[2] if y % 6 else veil[1])
    blob(p, cx + sway // 2, 6, 4, 5, veil)
    p.hline(cx - 2 + sway // 2, cx - 1 + sway // 2, 6, rgba("2a2438"))
    p.hline(cx + 1 + sway // 2, cx + 2 + sway // 2, 6, rgba("2a2438"))
    # one long finger to where the lips would be
    p.line(cx + 5, 18, cx + 2 + sway // 2, 9, veil[3])
    p.vline(cx + 1 + sway // 2, 8, 10, veil[3])
    if pose == "act":
        for k in range(3):
            p.set(cx + 7 + k * 2, 8 - k, rgba("eae4f4", 200))
    p.outline(INK)
    return p


# --- XII. Daybreak Rim ----------------------------------------------------------------------------

def dusk_knight(pose):
    plate = pal("2a1e3e", "44305e", "62467e", "8a66a8")
    p = humanoid(plate, pose, weapon="sword", helm=rgba("f6b93b"), glow_eyes=P.EMBER[5], w=18, h=26)
    # a plume the colour of the last of the sunset
    for i in range(5):
        p.set(8 + i, 0 - min(i, 4 - i) // 2 + 1, P.EMBER[4] if i % 2 else P.LANTERN[4])
    return p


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
    cx = 16
    for a in range(40):
        ang = a * math.pi / 20
        p.set(int(cx + math.cos(ang) * 6), int(5 + math.sin(ang) * 5), P.LANTERN[5] if a % 3 else P.GOLD[3])
    p.ellipse(cx, 5, 4.5, 4, rgba("08060e"))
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
    "nightmoth": lambda pose: moth(pal("0e0c2a", "1e1a50", "3a3480", "ffe07a"), pose, 22, 15, spots=rgba("ffe07a")),
    "dusk_knight": dusk_knight,
    "falling_star": falling_star,
    "eclipse_guard": eclipse_guard,
    # helpers that only bosses bring
    "mirage": mirage,
    "vigil_lamp": vigil_lamp,
    "morsel": morsel,
}
