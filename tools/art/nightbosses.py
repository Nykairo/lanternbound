"""The keepers and troubles of the Night Road, one for every hour, plus new looks for the two
side-story bosses that used to be big versions of ordinary foes. Every one is drawn by hand.

Each function takes a pose (0, 1, "wind", "act") and returns (image, anchor x, anchor y),
anchored where the boss touches the ground.
"""
import math

from px import Pix, rgba, darker, lighter, smooth_noise, hash2
import palette as P
from foes import blob, pal

INK = P.INK
W = P.WHITE
CLEAR = (0, 0, 0, 0)


def poly(p, pts, color):
    """Fills a polygon, one row at a time."""
    ys = [y for _, y in pts]
    for y in range(int(min(ys)), int(max(ys)) + 1):
        cy = y + 0.5
        xs = []
        j = len(pts) - 1
        for i in range(len(pts)):
            xi, yi = pts[i]
            xj, yj = pts[j]
            if (yi > cy) != (yj > cy):
                xs.append(xi + (cy - yi) * (xj - xi) / (yj - yi))
            j = i
        xs.sort()
        for k in range(0, len(xs) - 1, 2):
            for x in range(int(math.ceil(xs[k] - 0.5)), int(math.floor(xs[k + 1] - 0.5)) + 1):
                p.set(x, y, color)


def stars(p, x0, y0, x1, y1, n, seed, color, inside=True):
    """Scatters little stars over the already-painted pixels of a region."""
    for i in range(n):
        x = int(x0 + hash2(i, seed, 3) * (x1 - x0))
        y = int(y0 + hash2(i, seed, 7) * (y1 - y0))
        if not inside or p.get(x, y)[3]:
            p.set(x, y, color)


# --- I. the Old Hinge -----------------------------------------------------------------------------

def old_hinge(pose):
    p = Pix(58, 62)
    stone = pal("2a2630", "403a48", "5a5262", "766e7e", "948ca0")
    iron = pal("0e0c12", "1e1a24", "322c3a", "4a4254")
    cx = 29
    # the arch of old stones
    for y in range(6, 60):
        for x in range(4, 54):
            inner = abs(x - cx) < 16 and (y > 24 or (x - cx) ** 2 + (y - 24) ** 2 < 16 ** 2)
            outer = abs(x - cx) < 25 and (y > 24 or (x - cx) ** 2 + (y - 24) ** 2 < 25 ** 2)
            if outer and not inner:
                block = ((x // 6 + (y // 5) % 2) % 2)
                n = smooth_noise(x, y, 4, 3)
                p.set(x, y, stone[2 + block] if n < 0.6 else stone[1])
                if y % 5 == 0 or (x + (y // 5) * 3) % 6 == 0:
                    p.set(x, y, stone[0])
    opened = {0: 0, 1: 0, "wind": 1, "act": 9}[pose]
    # inside the arch: dark, and two eyes waiting in it when the gate stands open
    for y in range(9, 60):
        for x in range(cx - 15, cx + 16):
            if y > 24 or (x - cx) ** 2 + (y - 24) ** 2 < 15 ** 2:
                p.set(x, y, rgba("08060c"))
    if opened > 4:
        for ex in (cx - 5, cx + 5):
            p.ellipse(ex, 30, 2.5, 2, P.LANTERN[5])
            p.set(ex, 30, W)
    # the two leaves of the gate: bars, bands and curls
    for side in (-1, 1):
        width = 15 - opened
        for i in range(width):
            x = cx + side * (opened + i) if side > 0 else cx - opened - i - 1
            if i % 3 == 0:
                for y in range(10, 59):
                    if y > 24 or (x - cx) ** 2 + (y - 24) ** 2 < 15 ** 2:
                        p.set(x, y, iron[2] if i % 6 else iron[3])
        for band in (30, 46, 57):
            for i in range(width):
                x = cx + side * (opened + i) if side > 0 else cx - opened - i - 1
                p.set(x, band, iron[3])
        # scrollwork curl up top
        sx = cx + side * (opened + width // 2)
        for a in range(10):
            ang = a * 0.6
            p.set(int(sx + math.cos(ang) * (3 - a * 0.25) * side), int(18 + math.sin(ang) * (3 - a * 0.25)), iron[3])
    # the lock plate and its keyhole mouth, right where the leaves meet
    if opened < 4:
        p.rect(cx - 4, 34, 9, 12, P.GOLD[2])
        p.rect(cx - 3, 35, 7, 10, P.GOLD[3])
        p.ellipse(cx, 38, 2, 2, INK)
        p.rect(cx - 1, 38, 3, 5 + (1 if pose == "wind" else 0), INK)
    # the great hinges are its eyes
    glow = P.EMBER[5] if pose in ("wind", "act") else P.LANTERN[4] if pose == 1 else P.LANTERN[5]
    for hy in (26, 50):
        for side in (-1, 1):
            hx = cx + side * 16
            p.rect(hx - 2, hy - 3, 5, 7, iron[3])
            p.ellipse(hx, hy, 1.5, 2, glow)
    p.outline(INK)
    return p, cx, 60


# --- II. the Gobbler ------------------------------------------------------------------------------

def gobbler(pose):
    p = Pix(60, 48)
    cloth = [rgba("c8c0b0"), rgba("ece6da"), rgba("fffaf0")]
    check = rgba("c4404a")
    bob = 1 if pose == 1 else 0
    gape = {0: 4, 1: 5, "wind": 1, "act": 10}[pose]
    cx = 30
    # a tablecloth thrown over something big, scalloped at the hem
    for y in range(6 + bob, 44):
        t = (y - 6 - bob) / 38
        hw = int(10 + t * 18)
        for x in range(cx - hw, cx + hw):
            if y > 40 and (x // 4) % 2 == 0 and y > 42:
                continue
            c = cloth[1] if x < cx + hw // 3 else cloth[0]
            if ((x // 4) + (y // 4)) % 2 == 0 and (x // 4) % 2 == 0:
                c = check
            elif (x // 4) % 2 == 0 or (y // 4) % 2 == 0:
                c = mix_check(c, check)
            p.set(x, y, c)
    for x in range(cx - 8, cx + 8):
        p.set(x, 6 + bob, cloth[2])
    # eyes peeking out of two holes in the cloth
    for ex in (cx - 6, cx + 6):
        p.ellipse(ex, 16 + bob, 3, 2.5, INK)
        p.set(ex + (1 if pose != "wind" else 0), 16 + bob, P.LANTERN[5])
    # the mouth, which is most of it
    my = 28 + bob
    p.ellipse(cx, my, 13, gape, rgba("2a0810"))
    for k in range(9):
        tx = cx - 11 + k * 2.8
        p.line(int(tx), int(my - gape), int(tx + 1), int(my - gape + 3), W)
        if gape > 2:
            p.line(int(tx + 1), int(my + gape), int(tx), int(my + gape - 3), W)
    if gape > 6:
        p.ellipse(cx + 3, my + gape - 3, 5, 2.5, rgba("e06a7a"))
    # a fork in one hand, a knife in the other, poking out from under
    arm = {0: 0, 1: 1, "wind": -5, "act": 3}[pose]
    fx = cx + 22
    p.line(fx, 34, fx + 5, 18 + arm, P.STONE[4])
    for k in range(3):
        p.line(fx + 4 + k, 17 + arm, fx + 4 + k, 13 + arm, P.STONE[4])
    kx = cx - 22
    p.line(kx, 34, kx - 5, 20 - arm, P.STONE[4])
    p.line(kx - 5, 20 - arm, kx - 7, 13 - arm, W)
    p.line(kx - 4, 20 - arm, kx - 6, 13 - arm, P.STONE[3])
    p.outline(INK)
    return p, cx, 46


def mix_check(a, b):
    return (int(a[0] * 0.6 + b[0] * 0.4), int(a[1] * 0.6 + b[1] * 0.4), int(a[2] * 0.6 + b[2] * 0.4), 255)


# --- III. the Ink Wolf ----------------------------------------------------------------------------

def ink_wolf(pose):
    p = Pix(60, 44)
    ink = pal("06050e", "100e24", "1c1a3e", "2c2a5a", "44428a")
    stretch = {0: 0, 1: 1, "wind": -3, "act": 5}[pose]
    crouch = {0: 0, 1: 1, "wind": 3, "act": -1}[pose]
    by = 24 + crouch
    # body: a long, lean wolf of wet ink
    blob(p, 26, by, 15 + stretch / 2, 8, ink)
    # legs, with drips coming off them
    for i, lx in enumerate((14, 20, 32, 38)):
        swing = (2 if (i + (pose == 1)) % 2 else -2) if pose in (1, "act") else 0
        p.line(lx, by + 5, lx + swing, 41, ink[2])
        p.line(lx + 1, by + 5, lx + 1 + swing, 41, ink[1])
    for (x, y) in ((17, 42), (35, 43), (24, 34 + crouch)):
        p.set(x, y, ink[2])
    # head and jaws
    hx = 44 + stretch
    hy = by - 7
    blob(p, hx, hy, 8, 6, ink)
    jaw = 4 if pose == "act" else 1
    poly(p, [(hx + 4, hy - 1), (hx + 14, hy + 1), (hx + 4, hy + 3)], ink[2])
    poly(p, [(hx + 4, hy + 3 + jaw), (hx + 12, hy + 4 + jaw), (hx + 3, hy + 6 + jaw)], ink[1])
    if jaw > 1:
        for k in range(4):
            p.set(hx + 5 + k * 2, hy + 3, W)
            p.set(hx + 5 + k * 2, hy + 3 + jaw, W)
    # ears, and blank page-white eyes
    poly(p, [(hx - 4, hy - 4), (hx - 2, hy - 12), (hx + 1, hy - 5)], ink[2])
    poly(p, [(hx + 1, hy - 5), (hx + 4, hy - 12), (hx + 5, hy - 4)], ink[3])
    p.ellipse(hx + 2, hy - 1, 1.8, 1.4, rgba("f0e6cc"))
    # a scrap of red hood caught round its neck
    for k in range(6):
        p.set(hx - 6 + k, hy + 4 + k // 2, rgba("c4303a") if k % 2 else rgba("e0505a"))
    p.line(hx - 6, hy + 6, hx - 10, hy + 11, rgba("c4303a"))
    # a tail like a brush stroke
    p.line(10, by - 2, 2, by - 9 - (1 if pose == 1 else 0), ink[3])
    p.line(10, by - 1, 3, by - 7, ink[2])
    # faint words still showing on its flank
    for row in range(3):
        for k in range(0, 14, 3):
            p.set(18 + k + row, by - 3 + row * 3, ink[4])
            p.set(19 + k + row, by - 3 + row * 3, ink[4])
    p.outline(rgba("8a88c8"))
    return p, 26, 42


# --- IV. the Night-Mare ---------------------------------------------------------------------------

def night_mare(pose):
    p = Pix(64, 56)
    coat = pal("120e28", "201a44", "322a66", "4a3e8a", "6a5cb0")
    rear = pose == "act"
    tilt = 0.0 if not rear else -0.45
    cx, cy = 30, 32
    # the body, tipped back when it rears
    for y in range(cy - 10, cy + 10):
        for x in range(cx - 16, cx + 16):
            dx = x - cx
            dy = y - cy
            rx = dx * math.cos(tilt) + dy * math.sin(tilt)
            ry = -dx * math.sin(tilt) + dy * math.cos(tilt)
            if (rx / 15) ** 2 + (ry / 7.5) ** 2 <= 1:
                p.set(x, y, coat[2] if ry < 0 else coat[1])
    # legs
    if rear:
        legs = ((cx - 10, cy + 4, cx - 12, 54), (cx - 6, cy + 5, cx - 5, 54), (cx + 9, cy - 6, cx + 16, cy - 2), (cx + 12, cy - 8, cx + 19, cy - 6))
    else:
        swing = 2 if pose == 1 else 0
        legs = ((cx - 11, cy + 5, cx - 12 - swing, 54), (cx - 6, cy + 6, cx - 5 + swing, 54), (cx + 7, cy + 6, cx + 8 - swing, 54), (cx + 12, cy + 5, cx + 13 + swing, 54))
    for (x1, y1, x2, y2) in legs:
        p.line(x1, y1, x2, y2, coat[1])
        p.line(x1 + 1, y1, x2 + 1, y2, coat[2])
        p.rect(x2, y2 - 1, 3, 2, rgba("c8d0e8"))  # silver shoes
    # neck and head
    nx, ny = (cx + 12, cy - 6) if not rear else (cx + 8, cy - 14)
    head_down = 6 if pose == "wind" else 0
    hx, hy = (nx + 9, ny - 12 + head_down) if not rear else (nx + 6, ny - 14)
    poly(p, [(nx - 4, ny + 3), (nx + 4, ny + 2), (hx + 2, hy + 3), (hx - 4, hy + 2)], coat[2])
    poly(p, [(hx - 4, hy - 3), (hx + 3, hy - 4), (hx + 10, hy + 2), (hx + 9, hy + 5), (hx - 2, hy + 4)], coat[3])
    p.set(hx + 9, hy + 2, INK)
    p.ellipse(hx + 2, hy - 1, 1.5, 1.2, rgba("ff9ad8"))
    p.set(hx + 2, hy - 1, W)
    poly(p, [(hx - 2, hy - 3), (hx - 1, hy - 9), (hx + 1, hy - 3)], coat[3])
    # a mane and tail made of night sky
    for k in range(14):
        t = k / 13
        mx = hx - 3 - t * (hx - nx + 2)
        my = hy - 2 + t * (ny - hy + 2)
        for r in range(4):
            p.set(int(mx - r + math.sin(k + r + (pose == 1)) * 1.5), int(my + r), coat[4] if r else coat[0])
    tx = cx - 15
    for k in range(16):
        x = tx - k
        y = cy - 4 + int(math.sin(k * 0.5 + (pose == 1) * 1.2) * 3) + k // 3
        p.rect(x, y, 2, 3, coat[4] if k % 3 else coat[0])
    stars(p, 0, 0, 64, 56, 40, 11, rgba("ffe07a"))
    stars(p, 0, 0, 64, 56, 20, 12, W)
    # dream bubbles drifting up off it
    for (bx, by, r) in ((cx - 4, 12, 2), (cx - 12, 8, 1.5), (cx + 2, 5, 1.2)):
        for a in range(12):
            ang = a * math.pi / 6
            p.set(int(bx + math.cos(ang) * r), int(by + math.sin(ang) * r - (pose == 1)), rgba("f8b8e8"))
    p.outline(rgba("8a7ad0"))
    return p, cx, 54


# --- V. Lady Talon --------------------------------------------------------------------------------

def lady_talon(pose):
    p = Pix(64, 58)
    plume = pal("2a1e18", "4a3628", "6e5038", "967050", "c09a70")
    cream = pal("a89070", "d0bc98", "eee0c4", "fff6e4")
    spread = {0: 0, 1: 1, "wind": 10, "act": 4}[pose]
    cx = 32
    # wings: folded like a shawl, or opened wide
    for side in (-1, 1):
        reach = 12 + spread
        pts = [(cx + side * 6, 18), (cx + side * (8 + reach), 14 + (spread // 2)), (cx + side * (10 + reach), 30),
               (cx + side * (6 + reach // 2), 46), (cx + side * 6, 44)]
        poly(p, pts, plume[1])
        for k in range(5):
            y = 20 + k * 5
            p.line(cx + side * 7, y, cx + side * (7 + reach - k), y + 4, plume[3] if k % 2 else plume[2])
    # the body: a gown of barred feathers
    for y in range(18, 52):
        hw = 7 + (y - 18) // 3
        for x in range(cx - hw, cx + hw):
            bar = (y + abs(x - cx) // 2) % 5 == 0
            p.set(x, y, plume[0] if bar else plume[2] if x < cx else plume[3])
    for y in range(24, 50):
        hw = 3 + (y - 24) // 4
        p.hline(cx - hw, cx + hw, y, cream[2] if (y // 3) % 2 else cream[1])
    # head: a heart-shaped face disc and two great golden eyes
    blob(p, cx, 13, 11, 9, plume)
    for side in (-1, 1):
        p.ellipse(cx + side * 4, 13, 5, 5.5, cream[3])
    for side in (-1, 1):
        ex = cx + side * 4
        p.ellipse(ex, 13, 3.2, 3.2, P.LANTERN[4] if pose != "act" else P.EMBER[5])
        p.ellipse(ex, 13, 1.6 if pose != "wind" else 2.4, 1.6 if pose != "wind" else 2.4, INK)
        p.set(ex - 1, 12, W)
    poly(p, [(cx - 1, 15), (cx + 1, 15), (cx, 19)], P.GOLD[2])
    # ear tufts, worn like a crown
    for side in (-1, 1):
        poly(p, [(cx + side * 6, 7), (cx + side * 12, -1 + (pose == 1)), (cx + side * 9, 8)], plume[1])
    # talons
    reach = 4 if pose == "act" else 0
    for side in (-1, 1):
        tx = cx + side * 5
        for k in range(3):
            p.line(tx, 51, tx + (k - 1) * 2 + reach * side // 2, 55 + reach // 2, P.GOLD[2])
            p.set(tx + (k - 1) * 2 + reach * side // 2, 56 + reach // 2, INK)
    p.outline(INK)
    return p, cx, 56


# --- VI. Lot Thirteen -----------------------------------------------------------------------------

def lot_thirteen(pose):
    p = Pix(58, 60)
    wood = pal("1e140e", "3a261a", "5a3c26", "7a5434", "9a6e46")
    ajar = {0: 1, 1: 2, "wind": 0, "act": 9}[pose]
    rattle = 1 if pose == "wind" else 0
    cx = 26
    x0, x1, y0, y1 = 8 + rattle, 44 + rattle, 8, 52
    # a battered wardrobe nobody bid on
    p.rect(x0 - 2, y0 - 3, x1 - x0 + 4, 4, wood[3])
    p.rect(x0 - 1, y0 - 5, x1 - x0 + 2, 2, wood[4])
    for y in range(y0, y1):
        for x in range(x0, x1):
            grain = smooth_noise(x * 3, y, 4, 2)
            p.set(x, y, wood[2] if grain < 0.55 else wood[1])
    # inside, between the doors: eyes, and a grin when they fly open
    gap = ajar
    for y in range(y0 + 3, y1 - 3):
        for x in range(cx - gap, cx + gap + 1):
            p.set(x, y, rgba("08060a"))
    if ajar >= 2:
        p.set(cx - min(2, gap - 1), 22, P.LANTERN[5])
        p.set(cx + min(2, gap - 1), 22, P.LANTERN[5])
    if ajar > 6:
        for k in range(-5, 6, 2):
            p.line(cx + k, 34, cx + k + 1, 37, W)
        for (x, y) in ((cx - 3, 44), (cx + 2, 46), (cx, 42)):
            p.ellipse(x, y, 1.5, 1.2, P.GOLD[3])
    # the doors' panels and knobs
    for side in (-1, 1):
        dx0 = cx + side * (gap + 1) if side > 0 else x0 + 2
        dx1 = x1 - 3 if side > 0 else cx - gap - 2
        if dx1 - dx0 > 3:
            p.rect(dx0 + 1, y0 + 4, dx1 - dx0 - 1, 16, wood[3])
            p.rect(dx0 + 1, y0 + 24, dx1 - dx0 - 1, 18, wood[3])
            p.rect(dx0 + 2, y0 + 5, dx1 - dx0 - 3, 14, wood[2])
            p.rect(dx0 + 2, y0 + 25, dx1 - dx0 - 3, 16, wood[2])
        kx = cx + side * (gap + 3)
        p.ellipse(kx, 30, 1.2, 1.2, P.GOLD[3])
    # claw feet
    for fx in (x0 + 2, x1 - 5):
        p.rect(fx, y1, 4, 3, wood[3])
        for k in range(3):
            p.set(fx + k + (1 if fx > cx else -1) * 0, y1 + 3, wood[1])
    # the lot tag, hanging off the right knob on its string
    sway = {0: 0, 1: 1, "wind": 2, "act": -2}[pose]
    tx, ty = x1 + 1 + sway, 34
    p.line(cx + gap + 3, 30, tx + 2, ty, rgba("c8b890"))
    p.rect(tx, ty, 9, 7, rgba("f0deb0"))
    p.set(tx + 8, ty, INK)
    # "13", in a cramped auctioneer's hand
    red = rgba("8a1c22")
    p.vline(tx + 2, ty + 1, ty + 5, red)
    p.set(tx + 1, ty + 2, red)
    for (x, y) in ((tx + 4, ty + 1), (tx + 5, ty + 1), (tx + 6, ty + 1), (tx + 6, ty + 2), (tx + 5, ty + 3), (tx + 6, ty + 3),
                   (tx + 6, ty + 4), (tx + 4, ty + 5), (tx + 5, ty + 5), (tx + 6, ty + 5)):
        p.set(x, y, red)
    p.outline(INK)
    return p, cx, 56


# --- VII. the Gulp --------------------------------------------------------------------------------

def gulp(pose):
    p = Pix(68, 56)
    hide = pal("1e2a1a", "34442a", "4e6238", "6a804a", "8aa05e")
    gape = {0: 9, 1: 11, "wind": 3, "act": 16}[pose]
    puff = 3 if pose == "wind" else 0
    cx, cy = 34, 30
    blob(p, cx, cy, 28 + puff, 22 + puff, hide)
    for (x, y) in ((14, 20), (50, 18), (20, 40), (46, 42), (30, 12), (56, 32)):
        p.ellipse(x, y, 2, 1.5, hide[1])  # warts and spots
    # little eyes, far too small for the rest of it
    for ex in (cx - 9, cx + 9):
        p.ellipse(ex, 12, 2.2, 2, rgba("f0f0c0"))
        p.set(ex, 12, INK)
    # the mouth: all the way back into the dark
    my = cy + 4
    p.ellipse(cx, my, 20, gape, rgba("1a0408"))
    p.ellipse(cx, my + gape * 0.2, 14, gape * 0.6, rgba("0a0204"))
    if gape > 6:
        p.vline(cx, my - gape + 1, my - gape + 6, rgba("c04a5a"))
        p.ellipse(cx, my - gape + 7, 1.5, 1.5, rgba("c04a5a"))  # the dangly bit
        p.ellipse(cx + 2, my + gape - 3, 9, 3, rgba("b84a5a"))  # tongue
    for k in range(12):
        tx = cx - 18 + k * 3.2
        top = my - gape * math.sqrt(max(0, 1 - ((tx - cx) / 20) ** 2))
        bot = my + gape * math.sqrt(max(0, 1 - ((tx - cx) / 20) ** 2))
        p.line(int(tx), int(top), int(tx), int(top + 2), rgba("e8e8c8"))
        p.line(int(tx + 1), int(bot), int(tx + 1), int(bot - 2), rgba("e8e8c8"))
    # acid drool
    for (x, l) in ((cx - 10, 4), (cx + 7, 6), (cx + 13, 3)):
        p.vline(x, int(my + gape * 0.8), int(my + gape * 0.8) + l + (pose == 1), rgba("a8e050"))
    p.outline(INK)
    return p, cx, 52


# --- VIII. the Dawnmaker --------------------------------------------------------------------------

def dawnmaker(pose):
    p = Pix(62, 64)
    brick = pal("3a1410", "5a2218", "7a3222", "9a4430", "b85a40")
    copper = pal("4a2a12", "7a4a1e", "aa6e2e", "d89a4a", "f0c070")
    spin = {0: 0, 1: 0.4, "wind": 0.8, "act": 1.2}[pose]
    arm = {0: 0, 1: 0, "wind": -8, "act": 7}[pose]
    cx = 31
    # the boiler body, bricked and riveted
    for y in range(18, 56):
        for x in range(cx - 16, cx + 16):
            row = y // 4
            if (x + (row % 2) * 4) % 8 == 0 or y % 4 == 0:
                p.set(x, y, brick[1])
            else:
                p.set(x, y, brick[3] if x < cx else brick[2])
    blob(p, cx, 18, 16, 7, copper)
    for x in range(cx - 14, cx + 15, 4):
        p.set(x, 22, copper[4])
    # the chimney, puffing
    p.rect(cx + 6, 2, 6, 12, brick[2])
    p.rect(cx + 5, 1, 8, 2, brick[4])
    puff = (pose == 1) * 2
    for (x, y, r) in ((cx + 9, -1 - puff, 3), (cx + 13, -4 - puff, 2.5)):
        if y + r > 0:
            p.ellipse(x, max(1, y), r, r, rgba("e8e8f0", 200))
    # a sun for a flywheel, turning on its chest
    sx, sy = cx, 36
    for k in range(12):
        a = spin + k * math.pi / 6
        p.line(sx, sy, int(sx + math.cos(a) * 11), int(sy + math.sin(a) * 11), P.LANTERN[4] if k % 2 else P.LANTERN[3])
    p.ellipse(sx, sy, 7, 7, P.LANTERN[5])
    p.ellipse(sx, sy, 4, 4, W if pose == "act" else P.LANTERN[4])
    # furnace eyes
    for ex in (cx - 6, cx + 6):
        p.rect(ex - 2, 24, 4, 3, INK)
        p.rect(ex - 1, 25, 2, 1, P.EMBER[5])
    # piston arms with hammer heads
    for side in (-1, 1):
        ax = cx + side * 18
        ay = 26 + (arm if side == 1 else -arm // 2)
        p.rect(ax - 2, 22, 4, max(2, ay - 22 + 8), copper[2])
        p.rect(ax - 1, 22, 2, max(2, ay - 22 + 8), copper[3])
        p.rect(ax - 5, ay + 8, 10, 6, P.STONE[2])
        p.hline(ax - 5, ax + 4, ay + 8, P.STONE[4])
    # feet like millstones
    for fx in (cx - 10, cx + 10):
        p.ellipse(fx, 58, 6, 3.5, P.STONE[2])
        p.ellipse(fx, 58, 1.5, 1, P.STONE[0])
    p.outline(INK)
    return p, cx, 61


# --- IX. the Wolf at Three ------------------------------------------------------------------------

def wolf_at_three(pose):
    """Only ever seen wearing the hero's shape (Boss.renderShadow); this is its own, for menus."""
    p = Pix(36, 52)
    shade = pal("08060e", "120e1c", "1e182c", "2c243e")
    sway = {0: 0, 1: 1, "wind": -1, "act": 2}[pose]
    cx = 18
    for y in range(12, 50):
        hw = 4 + (y - 12) // 3
        p.hline(cx - hw + sway // 2, cx + hw + sway // 2, y, shade[2] if (y // 4) % 2 else shade[1])
    blob(p, cx + sway // 2, 9, 7, 7, shade)
    for side in (-1, 1):
        poly(p, [(cx + side * 3 + sway // 2, 4), (cx + side * 7 + sway // 2, -1), (cx + side * 7 + sway // 2, 6)], shade[3])
    p.rect(cx - 4 + sway // 2, 9, 2, 2, rgba("ff4a3a"))
    p.rect(cx + 2 + sway // 2, 9, 2, 2, rgba("ff4a3a"))
    p.outline(rgba("4a4060"))
    return p, cx, 50


# --- X. Hoarwing ----------------------------------------------------------------------------------

def hoarwing(pose):
    p = Pix(72, 56)
    frost = pal("3a5a7a", "6a90b4", "a0c4e0", "d4ecfa", "ffffff")
    beat = {0: 0, 1: 6, "wind": -6, "act": 10}[pose]
    cx = 36
    # wings of long icicle feathers
    for side in (-1, 1):
        for k in range(9):
            root_x = cx + side * (6 + k)
            root_y = 22 + k // 3
            length = 14 + k * 2
            ang = math.radians(-25 - k * 4 + beat * 2) if side > 0 else math.radians(180 + 25 + k * 4 - beat * 2)
            tx = root_x + math.cos(ang) * length
            ty = root_y + math.sin(ang) * length * 0.6 + k * 1.6
            p.line(root_x, root_y, int(tx), int(ty), frost[2] if k % 2 else frost[3])
            p.line(root_x, root_y + 1, int(tx), int(ty) + 1, frost[1])
            p.set(int(tx), int(ty) + 2, frost[4])
            p.set(int(tx), int(ty) + 3, frost[3])
    # the body: a cold white bird, standing tall
    blob(p, cx, 30, 9, 13, frost)
    for y in range(24, 40, 3):
        p.hline(cx - 5, cx + 5, y, frost[2])
    blob(p, cx, 15, 7, 6, frost)
    for side in (-1, 1):
        p.ellipse(cx + side * 3, 14, 1.6, 1.6, rgba("5ad0ff") if pose != "act" else W)
    poly(p, [(cx - 1, 17), (cx + 2, 17), (cx + 0.5, 22)], P.STONE[2])
    # a crest of frost, and a long tail trailing rime
    for k in range(5):
        p.line(int(cx - 3 + k * 1.5), 10, cx - 4 + k * 2, 4 - k % 2, frost[4] if k % 2 else frost[3])
    for k in range(4):
        p.line(cx - 2 + k, 42, cx - 6 + k * 3, 54, frost[2])
    for (x, y) in ((cx - 5, 48), (cx + 6, 50), (cx, 53)):
        p.set(x, y, frost[4])
    p.outline(rgba("1e3450"))
    return p, cx, 50


# --- XI. the Hush ---------------------------------------------------------------------------------

def the_hush(pose):
    p = Pix(48, 64)
    robe = pal("6a6478", "8e88a0", "b4aec6", "d8d2e8", "f4f0ff")
    rise = {0: 0, 1: 1, "wind": -4, "act": 6}[pose]
    cx = 24
    # a halo of notes that make no sound
    for k in range(7):
        a = -math.pi * 0.9 + k * math.pi * 0.8 / 6
        x = int(cx + math.cos(a) * 15)
        y = int(13 + math.sin(a) * 10)
        p.vline(x + 1, y - 3, y, robe[4])
        p.ellipse(x, y, 1.2, 1, robe[4])
        p.set(x - 1, y - 1, robe[1])
        p.set(x + 2, y + 1, robe[1])  # each one crossed out
    # long choir robes, the hem fading into mist
    for y in range(18, 62):
        hw = 6 + (y - 18) // 3
        for x in range(cx - hw, cx + hw):
            if y > 54 and (x + y) % 3 == 0:
                continue
            fold = (x - cx + 40) % 5 == 0
            p.set(x, y, robe[1] if fold else robe[3] if x < cx else robe[2])
    p.hline(cx - 6, cx + 6, 22, robe[4])
    # a face like a smooth stone: eyes closed, and nothing where the mouth should be
    blob(p, cx, 12, 6, 7, robe[1:])
    p.hline(cx - 4, cx - 2, 12, robe[0])
    p.hline(cx + 2, cx + 4, 12, robe[0])
    # one finger raised to where its lips would be; the other arm lifting with the move
    p.line(cx + 6, 30, cx + 2, 18, robe[4])
    p.vline(cx + 1, 15, 18, robe[4])
    p.line(cx - 6, 30, cx - 12, 36 - rise, robe[3])
    p.ellipse(cx - 12, 37 - rise, 1.5, 1.5, robe[4])
    p.outline(rgba("3a3648"))
    return p, cx, 62


# --- XII. Nocturne --------------------------------------------------------------------------------

def nocturne(pose):
    p = Pix(76, 64)
    night = pal("0a0a20", "14143a", "201e56", "302c78", "463e9e")
    spread = {0: 0, 1: 2, "wind": -4, "act": 8}[pose]
    cx = 38
    # wings as wide as the sky, dusted with stars
    for side in (-1, 1):
        span = 30 + spread
        pts = [(cx + side * 4, 16), (cx + side * (span * 0.6), 2 - spread // 2), (cx + side * span, 8 - spread // 3),
               (cx + side * (span + 2), 26), (cx + side * (span * 0.8), 40), (cx + side * (span * 0.45), 34), (cx + side * 6, 40)]
        poly(p, pts, night[2])
        for k in range(4):
            p.line(cx + side * 6, 18 + k * 5, int(cx + side * (span - k * 4)), 10 + k * 7, night[3])
    stars(p, 0, 0, 76, 44, 70, 41, rgba("ffe07a"))
    stars(p, 0, 0, 76, 44, 30, 42, W)
    # her gown is the night sky, all the way down
    for y in range(24, 62):
        hw = 6 + (y - 24) // 2
        for x in range(cx - hw, cx + hw):
            p.set(x, y, night[1] if (x + y) % 9 else night[3])
    stars(p, cx - 24, 24, cx + 24, 62, 40, 43, rgba("ffe07a"))
    # long dark hair, a pale face, and the moon worn as a crown
    for y in range(8, 34):
        hw = 7 + (y - 8) // 6
        p.hline(cx - hw, cx + hw, y, night[0])
    blob(p, cx, 17, 5, 6, pal("8a6a90", "a888ae", "c8a6c4", "e2c8de"))
    if pose == "act":
        p.hline(cx - 3, cx - 1, 16, INK)
        p.hline(cx + 1, cx + 3, 16, INK)
    else:
        p.set(cx - 2, 16, INK)
        p.set(cx + 2, 16, INK)
    p.hline(cx - 1, cx + 1, 20, rgba("6a4a70"))
    for a in range(16):
        ang = math.pi * 0.15 + a * math.pi * 0.7 / 15
        p.set(int(cx + math.cos(ang + math.pi) * 6), int(9 + math.sin(ang + math.pi) * 4), rgba("f4f0d8"))
    p.ellipse(cx, 4, 2.5, 2.5, rgba("f4f0d8"))
    p.ellipse(cx + 1, 3.5, 2, 2, night[0])
    # arms open, a star held in each hand when she strikes
    lift = {0: 0, 1: 1, "wind": 4, "act": -4}[pose]
    for side in (-1, 1):
        hx = cx + side * 14
        hy = 32 - lift
        p.line(cx + side * 6, 26, hx, hy, rgba("c8a6c4"))
        if pose in ("wind", "act"):
            p.ellipse(hx, hy - 2, 2, 2, P.LANTERN[5])
            p.set(hx, hy - 2, W)
    p.outline(rgba("6a62c0"))
    return p, cx, 62


# --- side stories, drawn fresh --------------------------------------------------------------------

def moonhart(pose):
    p = Pix(64, 58)
    coat = pal("8a96b0", "b4c0d6", "d8e2f0", "f2f6fc", "ffffff")
    lower = {0: 0, 1: 0, "wind": 5, "act": 2}[pose]
    stretch = 4 if pose == "act" else 0
    cx, by = 28, 36
    # a tall white stag with a coat that holds the moonlight
    blob(p, cx, by, 15 + stretch / 2, 8, coat)
    for i, lx in enumerate((18, 23, 34, 39)):
        swing = (2 if (i + (pose == 1)) % 2 else -2) if pose in (1, "act") else 0
        p.line(lx, by + 5, lx + swing, 55, coat[1])
        p.line(lx + 1, by + 5, lx + 1 + swing, 55, coat[2])
        p.rect(lx + swing, 55, 2, 2, rgba("6a7898"))
    hx, hy = 44 + stretch, 22 + lower
    poly(p, [(cx + 10, by - 6), (cx + 15, by - 2), (hx + 2, hy + 6), (hx - 3, hy + 2)], coat[2])
    blob(p, hx + 2, hy, 5, 4, coat)
    poly(p, [(hx + 3, hy - 1), (hx + 10, hy + 2), (hx + 4, hy + 4)], coat[3])
    p.set(hx + 9, hy + 2, INK)
    p.ellipse(hx + 2, hy - 1, 1.2, 1, rgba("5ab8ff"))
    p.set(hx - 1, hy - 4, rgba("ffe07a"))  # a star on the brow
    # antlers swept up and out like a pair of new moons, glowing
    glow = rgba("c8e8ff")
    for side in (-1, 1):
        bx, by0 = hx + side * 2, hy - 3
        tx, ty = hx + side * 9, hy - 15
        prev = None
        for k in range(13):
            t = k / 12
            # a curve that leans out first, then hooks back in at the tip
            x = bx + (tx - bx) * t + side * math.sin(t * math.pi) * 3
            y = by0 + (ty - by0) * t
            pt = (int(round(x)), int(round(y)))
            if prev:
                p.line(prev[0], prev[1], pt[0], pt[1], W if k > 9 else glow)
            prev = pt
        for t, length in ((0.45, 4), (0.75, 3)):
            x = bx + (tx - bx) * t + side * math.sin(t * math.pi) * 3
            y = by0 + (ty - by0) * t
            p.line(int(round(x)), int(round(y)), int(round(x - side * 2)), int(round(y - length)), glow)
    # a mane of mist and a short tail
    for k in range(8):
        p.set(cx + 8 + k, by - 7 - k // 2 + (k % 2), coat[4])
    p.line(cx - 15, by - 3, cx - 19, by - 6, coat[3])
    p.outline(rgba("4a5878"))
    return p, cx, 56


def winterjaw(pose):
    p = Pix(64, 48)
    fur = pal("5a7898", "8aa8c8", "b8d0e8", "e0eef8", "ffffff")
    crouch = {0: 0, 1: 1, "wind": 3, "act": -1}[pose]
    stretch = {0: 0, 1: 0, "wind": -2, "act": 5}[pose]
    cx, by = 28, 26 + crouch
    blob(p, cx, by, 16 + stretch / 2, 9, fur)
    # ridge of frost spikes down the back
    for k in range(7):
        x = cx - 10 + k * 3
        p.line(x, by - 8, x + 1, by - 13 - (k % 2) * 2, rgba("e8f8ff"))
    for i, lx in enumerate((16, 21, 33, 38)):
        swing = (2 if (i + (pose == 1)) % 2 else -2) if pose in (1, "act") else 0
        p.line(lx, by + 6, lx + swing, 45, fur[1])
        p.line(lx + 1, by + 6, lx + 1 + swing, 45, fur[2])
    hx, hy = 46 + stretch, by - 6
    blob(p, hx, hy, 8, 6.5, fur)
    jaw = 4 if pose == "act" else 1 if pose == "wind" else 0
    poly(p, [(hx + 4, hy - 1), (hx + 13, hy + 1), (hx + 4, hy + 3)], fur[3])
    if jaw:
        poly(p, [(hx + 4, hy + 3 + jaw), (hx + 11, hy + 4 + jaw), (hx + 3, hy + 6 + jaw)], fur[2])
        for k in range(3):
            p.set(hx + 6 + k * 2, hy + 3, W)
    p.set(hx + 12, hy + 1, INK)
    p.ellipse(hx + 2, hy - 2, 1.5, 1.2, rgba("5ad0ff"))
    for side in (0, 4):
        poly(p, [(hx - 4 + side, hy - 4), (hx - 2 + side, hy - 11), (hx + side, hy - 4)], fur[2])
    # a great bronze bell on its collar
    p.line(hx - 6, hy + 2, hx - 2, hy + 6, rgba("8a2a2a"))
    bx, bly = hx - 4, hy + 9
    for y in range(bly - 3, bly + 3):
        hw = 2 + (y - bly + 3) // 2
        p.hline(bx - hw, bx + hw, y, P.GOLD[2] if y < bly + 1 else P.GOLD[1])
    p.set(bx - 1, bly - 2, P.GOLD[4])
    p.set(bx, bly + 3, INK)
    # frosty breath
    if pose in ("wind", "act"):
        for k in range(4):
            p.set(hx + 14 + k * 2, hy + 1 - k, rgba("e8f8ff", 180))
    p.line(cx - 16, by - 2, cx - 24, by - 8 - (pose == 1), fur[3])
    p.line(cx - 16, by - 1, cx - 23, by - 5, fur[2])
    p.outline(rgba("2a3e58"))
    return p, cx, 46


BOSSES = {
    "old_hinge": old_hinge, "gobbler": gobbler, "ink_wolf": ink_wolf, "night_mare": night_mare,
    "lady_talon": lady_talon, "lot_thirteen": lot_thirteen, "gulp": gulp, "dawnmaker": dawnmaker,
    "wolf_at_three": wolf_at_three, "hoarwing": hoarwing, "the_hush": the_hush, "nocturne": nocturne,
    # these two used to be grown-up copies of ordinary foes; now they look like nobody else
    "moonhart": moonhart, "winterjaw": winterjaw,
}
