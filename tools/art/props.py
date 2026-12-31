"""Every prop in the world: trees, rocks, furniture, buildings. Drawn in code, top-down 3/4 view."""
import math

from px import Pix, hash2, rgba, smooth_noise
import palette as P

INK = P.INK


def finish(p, outline=True):
    if outline:
        p.outline(INK)
    return p


def shaded_blob(p, cx, cy, rx, ry, ramp, seed=0, rough=0.0):
    """An ellipse lit from the top-left, using a dark-to-light ramp."""
    n = len(ramp)
    for y in range(int(cy - ry - 2), int(cy + ry + 3)):
        for x in range(int(cx - rx - 2), int(cx + rx + 3)):
            dx = (x + 0.5 - cx) / max(rx, 0.1)
            dy = (y + 0.5 - cy) / max(ry, 0.1)
            d = dx * dx + dy * dy
            edge = 1 + (smooth_noise(x, y, 3, seed) - 0.5) * rough
            if d <= edge:
                light = 0.55 - dx * 0.35 - dy * 0.45 + (hash2(x, y, seed) - 0.5) * 0.12
                if d > 0.75 * edge:
                    light -= 0.18
                k = int(max(0, min(n - 1, light * n)))
                p.set(x, y, ramp[k])


def rail(name):
    """Two rails on sleepers, from edge to edge."""
    p = Pix(16, 16)
    for i in range(16):
        for j in range(16):
            rail = {4: P.STONE[5], 5: P.STONE[2], 11: P.STONE[5], 12: P.STONE[2]}.get(j)
            c = rail
            if rail is None and 2 <= j <= 14 and i % 8 in (2, 3, 4):
                c = P.WOOD[3 if i % 8 == 2 else 2 if i % 8 == 3 else 1]
            if c is not None:
                p.set(*((i, j) if name == "rail_h" else (j, i)), c)
    return p, 8, 15


# --- rocks, crystals, odd stones --------------------------------------------------

def bone_pile():
    p = Pix(20, 12)
    for (x0, y0, x1, y1) in [(3, 9, 15, 6), (5, 5, 16, 10), (8, 3, 12, 10)]:
        p.line(x0, y0, x1, y1, P.BONE[3])
        p.set(x0, y0 - 1, P.BONE[4])
        p.set(x1, y1 - 1, P.BONE[4])
    p.ellipse(14, 4, 3, 2.5, P.BONE[4])
    p.set(13, 4, INK)
    p.set(15, 4, INK)
    return finish(p), 10, 11


def clock_shard():
    p = Pix(18, 18)
    p.ellipse(9, 9, 7, 7, P.STILL[4])
    p.ellipse(9, 9, 5, 5, P.BONE[4])
    p.line(9, 9, 9, 5, INK)
    p.line(9, 9, 12, 10, INK)
    for i in range(12):
        a = i * math.pi / 6
        p.set(int(9 + math.cos(a) * 6), int(9 + math.sin(a) * 6), P.STILL[1])
    p.line(2, 3, 6, 7, P.TEAL[4])
    return finish(p), 9, 17


def candles(frame):
    p = Pix(14, 12)
    for i, (x, h) in enumerate(((3, 6), (7, 8), (10, 5))):
        p.rect(x, 11 - h, 2, h, P.BONE[4])
        p.set(x, 10 - h, P.LANTERN[5] if (frame + i) % 2 else P.LANTERN[4])
        p.set(x, 9 - h, P.LANTERN[3] if (frame + i) % 2 else None)
    return finish(p), 7, 11


def rift_tear(frame):
    p = Pix(20, 28)
    for y in range(2, 26):
        hw = int(math.sin((y - 2) / 24 * math.pi) * (5 + frame % 2))
        for x in range(10 - hw, 10 + hw + 1):
            p.set(x, y, P.VOID[0] if abs(x - 10) < hw - 1 else P.TEAL[4])
    for i in range(4):
        y = 4 + (i * 6 + frame * 2) % 20
        p.set(10 + (i % 3) - 1, y, P.VIOLET[5])
    return finish(p, False), 10, 27


def gift_pile():
    p = Pix(20, 14)
    for (x, y, w, h, c) in [(1, 6, 8, 7, P.RED[3]), (9, 4, 9, 9, P.TEAL[3]), (5, 1, 6, 6, P.GOLD[3])]:
        p.rect(x, y, w, h, c)
        p.vline(x + w // 2, y, y + h - 1, P.WHITE)
        p.hline(x, x + w - 1, y + h // 2, P.WHITE)
    return finish(p), 10, 13


def cocoon():
    p = Pix(12, 18)
    shaded_blob(p, 6, 10, 4.5, 7, P.SILK, seed=3)
    for y in range(4, 17, 3):
        p.hline(2, 9, y, P.SILK[1])
    p.vline(6, 0, 3, P.SILK[3])
    return finish(p), 6, 17


# --- the table ------------------------------------------------------------------------

def leaning(p, push):
    """The same plant with the wind in it: everything from the crown up moved over by a pixel."""
    rows = [sum(1 for x in range(p.w) if p.p[x, y][3]) for y in range(p.h)]
    wide = max(rows)
    # the crown ends where the picture gets thin; grass has no trunk, so there the upper half bends
    foot = max(y for y in range(p.h) if rows[y] > wide * 0.5)
    if p.h < 30 or foot > p.h * 0.8:
        foot = p.h * 9 // 20
    out = Pix(p.w + 2, p.h)
    for y in range(p.h):
        for x in range(p.w):
            if p.p[x, y][3]:
                out.p[x + 1 + (push if y <= foot else 0), y] = p.p[x, y]
    return out


# what stands on snow gets some on top, and there are pictures of these with it
SNOWED = ("rock_s", "rock_l", "patrol_post", "sign", "notice_board", "bell_tower", "gift_pile", "hour_gate_10", "hour_gate_10_open", "ice_window", "sled", "crate", "barrel", "stump", "log",
          "fence_h", "gravestone", "grave_cross", "pillar", "pillar_broken", "bench", "well", "cart")


def snowed(p):
    """The same thing after a night of snow: a white cap on whatever faces up."""
    snow = (rgba("8fa9d0"), rgba("ffffff"), rgba("e2edf9"), rgba("bcd0ea"))
    out = p.copy()
    top = [next((y for y in range(p.h) if p.p[x, y][3] > 200), None) for x in range(p.w)]
    for x in range(p.w):
        y = top[x]
        if y is None:
            continue
        near = [top[i] for i in (x - 1, x + 1) if 0 <= i < p.w]
        # on a steep side nothing stays, and at the edge of a roof it hangs over a bit
        if all(n is None or n < y - 1 for n in near) or any(n is not None and n < y - 3 for n in near):
            continue
        deep = 2 + (hash2(x // 2, 5, 3) > 0.45) + (hash2(x, 6, 3) > 0.75)
        out.p[x, y] = snow[0]
        for k in range(1, deep + 1):
            if y + k < p.h and p.p[x, y + k][3] > 200:
                out.p[x, y + k] = snow[1 if k == 1 else 2 if k < deep else 3]
    return out


def footed(things, sagaprops, made):
    """Things with grass round their feet once more without it, for stone floors, and with snow instead, for snow."""
    out = {}
    for foot in ("bare", "snow"):
        things.FOOT = foot
        for name, (p, ox, oy) in list(things.made().items()) + list(sagaprops.made().items()):
            if p.img.tobytes() != made[name][0].img.tobytes():
                out[name + "." + foot] = (p, ox, oy)
    things.FOOT = "grass"
    for name in [n for n in made if n.split("~")[0] in SNOWED]:
        p, ox, oy = out.get(name + ".snow", made[name])
        out[name + ".snow"] = (snowed(p), ox, oy)
    return out


def build(sprites, wanted, swaying=()):
    import home
    import houses
    import hushed
    import isles
    import meadow
    import nightprops
    import nighttold
    import sagaprops
    import things
    import trees
    made = {}
    made.update(trees.shapes())
    for n in ("rail_h", "rail_v"):
        made[n] = rail(n)
    made["bone_pile"] = bone_pile()
    made["clock_shard"] = clock_shard()
    made["gift_pile"] = gift_pile()
    made["cocoon"] = cocoon()
    animated = {"candles": candles, "rift_tear": rift_tear, "windmill": houses.windmill}
    for part in (things.made(), houses.made(), nightprops.made(), isles.props_made(), home.props_made(), sagaprops.made(), hushed.made(), nighttold.made()):
        made.update(part)
    made.update(meadow.shapes())
    for part in (things.animated(), nightprops.animated(), isles.props_animated(), home.props_animated(), sagaprops.animated(), hushed.animated(), nighttold.animated()):
        animated.update(part)
    for name, frames in wanted.items():
        if name in animated:
            for shape in [name] + sorted(a for a in animated if a.startswith(name + "~")):
                for f in range(frames):
                    img, ox, oy = animated[shape](f)
                    sprites["p.%s.%d" % (shape, f)] = (img.img, ox, oy)
                sprites["p." + shape] = sprites["p.%s.0" % shape]
            continue
        if name == "wheat_green" or name.startswith("dawnmaker_"):
            continue  # comes out of the ripe one, see below, or out of the great foe once that is painted
        if name not in made:
            raise KeyError("no art for prop " + name)
        for shape in [name] + sorted(m for m in made if m.startswith(name + "~")):
            img, ox, oy = made[shape]
            sprites["p." + shape] = (img.img, ox, oy)
            if name in swaying:
                for f, push in enumerate((0, 1, -1)):
                    sprites["p.%s.%d" % (shape, f)] = (leaning(img, push).img, ox + 1, oy)
    hushed.finishing(sprites)
    sagaprops.greyed(sprites)
    for name, (p, ox, oy) in footed(things, sagaprops, made).items():
        if name.split("~")[0].split(".")[0] in wanted:
            sprites["p." + name] = (p.img, ox, oy)
