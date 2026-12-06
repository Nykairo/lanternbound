"""Patrol foes and bosses. Small foes come from a handful of body plans; bosses are drawn one by one."""
import math

from px import Pix, rgba, mix, darker, lighter, hash2, smooth_noise, silhouette
import palette as P

INK = P.INK


def pal(*h):
    return [rgba(x) for x in h]


def blob(p, cx, cy, rx, ry, ramp, seed=0):
    n = len(ramp)
    for y in range(int(cy - ry - 1), int(cy + ry + 2)):
        for x in range(int(cx - rx - 1), int(cx + rx + 2)):
            dx = (x + 0.5 - cx) / max(rx, 0.1)
            dy = (y + 0.5 - cy) / max(ry, 0.1)
            d = dx * dx + dy * dy
            if d <= 1:
                light = 0.6 - dx * 0.3 - dy * 0.45 - (0.2 if d > 0.7 else 0)
                p.set(x, y, ramp[int(max(0, min(n - 1, light * n)))])


def eye(p, x, y, c=None, big=False):
    c = c or P.WHITE
    p.set(x, y, c)
    if big:
        p.set(x, y + 1, c)
        p.set(x + 1, y, INK)


# --- body plans (drawn facing right; pose is 0, 1, "wind" or "act") --------------------------

def wisp(ramp, pose, size=16, eyes=P.WHITE):
    p = Pix(size, size + 4)
    bob = {0: 0, 1: -1, "wind": 1, "act": -2}[pose]
    cx, cy = size / 2, size / 2 + 2 + bob
    blob(p, cx, cy, size * 0.32, size * 0.32, ramp)
    for i in range(3):
        x = int(cx - 3 + i * 3)
        for y in range(int(cy - size * 0.32) - 2 - (i % 2) * 2, int(cy - size * 0.3)):
            p.set(x, y, ramp[-2])
    if pose == "wind":
        blob(p, cx, cy, size * 0.18, size * 0.18, [ramp[-1], P.WHITE])
    eye(p, int(cx), int(cy), eyes)
    eye(p, int(cx + 3), int(cy), eyes)
    return p


def humanoid(ramp, pose, hunched=False, skin=None, weapon=None, helm=None, horns=False, glow_eyes=None, w=16, h=22):
    p = Pix(w + 4, h + 2)
    skin = skin or ramp
    lean = 1 if hunched else 0
    step = {0: 0, 1: 1, "wind": 0, "act": 2}[pose]
    crouch = 1 if pose == "wind" else 0
    ox = 2 + (1 if pose == "act" else 0)
    top = 1 + crouch
    # legs
    for i, lx in enumerate((ox + 5, ox + 9)):
        off = step if i == 0 else -step
        for y in range(h - 6, h):
            p.set(lx + off // 2, y, darker(ramp[1], 0.2))
            p.set(lx + 1 + off // 2, y, ramp[1])
    # torso
    for y in range(top + 7, h - 5):
        for x in range(ox + 4 + lean, ox + 12 + lean):
            p.set(x, y, ramp[2] if x < ox + 8 + lean else ramp[3])
    # head
    blob(p, ox + 8 + lean * 2, top + 4, 4, 4, skin)
    ex = ox + 9 + lean * 2
    gl = glow_eyes or INK
    p.set(ex, top + 4, gl)
    p.set(ex + 2, top + 4, gl)
    if helm:
        for x in range(ox + 4 + lean * 2, ox + 13 + lean * 2):
            p.set(x, top + 1, helm)
            p.set(x, top + 2, darker(helm, 0.2))
    if horns:
        p.line(ox + 6, top + 1, ox + 4, top - 1, P.BONE[4])
        p.line(ox + 10, top + 1, ox + 12, top - 1, P.BONE[4])
    # arms and weapon
    reach = 3 if pose == "act" else -1 if pose == "wind" else 0
    ay = top + 9
    p.line(ox + 11 + lean, ay, ox + 14 + lean + reach, ay + 3, skin[2] if len(skin) > 2 else skin[0])
    if weapon == "sword":
        p.line(ox + 14 + reach, ay + 3, ox + 18 + reach, ay - 2 - (2 if pose == "wind" else 0), P.STONE[4])
    elif weapon == "bow":
        for y in range(ay - 4, ay + 5):
            p.set(ox + 15 + reach // 2, y, P.WOOD[2])
    elif weapon == "dagger":
        p.line(ox + 14 + reach, ay + 3, ox + 16 + reach, ay + 1, P.STONE[4])
    elif weapon == "bell":
        blob(p, ox + 15 + reach, ay + 5, 2.5, 2.5, P.GOLD)
    elif weapon == "staff":
        p.line(ox + 14 + reach, ay - 6, ox + 14 + reach, ay + 9, P.WOOD[2])
        p.set(ox + 14 + reach, ay - 7, P.TEAL[4])
    p.outline(INK)
    return p


def quadruped(ramp, pose, w=22, h=16, kind="fox"):
    p = Pix(w + 4, h + 4)
    stretch = {0: 0, 1: 0, "wind": -2, "act": 3}[pose]
    bob = 1 if pose == 1 else 0
    body_y = h / 2 + 2 + bob + (1 if pose == "wind" else 0)
    blob(p, w / 2, body_y, w * 0.32 + stretch / 2, h * 0.22, ramp)
    # legs
    for i, lx in enumerate((w * 0.25, w * 0.4, w * 0.62, w * 0.78)):
        swing = (1 if (i + (pose == 1)) % 2 else -1) if pose in (1, "act") else 0
        for y in range(int(body_y + 2), h + 2):
            p.set(int(lx + swing * (y - body_y) / 4), y, ramp[1])
    # head
    hx = w * 0.82 + stretch
    hy = body_y - h * 0.25
    blob(p, hx, hy, w * 0.14, h * 0.17, ramp)
    p.set(int(hx + 1), int(hy - 1), INK if kind not in ("stag", "wolf_ice") else P.ICE[0])
    p.set(int(hx + w * 0.14), int(hy + 1), INK)
    if kind in ("fox", "dog", "wolf", "wolf_ice"):
        p.set(int(hx - 1), int(hy - h * 0.2), ramp[2])
        p.set(int(hx + 1), int(hy - h * 0.22), ramp[2])
        # tail
        p.line(int(w * 0.18), int(body_y - 1), int(w * 0.02), int(body_y - 4 - (1 if pose == 1 else 0)), ramp[-1])
    if kind in ("deer", "stag"):
        p.line(int(hx), int(hy - 2), int(hx - 3), int(hy - 7), P.BONE[4] if kind == "deer" else P.WHITE)
        p.line(int(hx + 1), int(hy - 2), int(hx + 3), int(hy - 7), P.BONE[4] if kind == "deer" else P.WHITE)
        p.set(int(hx - 4), int(hy - 6), P.BONE[4] if kind == "deer" else P.WHITE)
    if kind == "gator":
        p.line(int(hx), int(hy + 1), int(hx + w * 0.22), int(hy + 2), ramp[2])
        for x in range(int(w * 0.25), int(w * 0.75), 3):
            p.set(x, int(body_y - h * 0.22), ramp[-1])
    if kind == "thorn":
        for x in range(int(w * 0.25), int(w * 0.8), 3):
            p.set(x, int(body_y - h * 0.24), P.GRASS[4])
    p.outline(INK)
    return p


def bug(ramp, pose, w=16, h=12, legs=6, shell=True, eyes=P.RED[4]):
    p = Pix(w + 4, h + 4)
    bob = {0: 0, 1: 1, "wind": 1, "act": -1}[pose]
    cx = w / 2 + 2 + (2 if pose == "act" else 0)
    cy = h / 2 + 2 + bob
    for i in range(legs // 2):
        lx = cx - w * 0.3 + i * (w * 0.6 / max(1, legs // 2 - 1))
        wig = (1 if (i + (pose == 1)) % 2 else 0)
        p.line(int(lx), int(cy), int(lx - 2), int(cy + h * 0.45 + wig), INK)
        p.line(int(lx), int(cy), int(lx + 1), int(cy - h * 0.45 - wig), INK) if legs > 6 else None
    blob(p, cx, cy, w * 0.36, h * 0.34, ramp)
    if shell:
        p.line(int(cx - w * 0.3), int(cy), int(cx + w * 0.2), int(cy), darker(ramp[1], 0.2))
    blob(p, cx + w * 0.36, cy, w * 0.14, h * 0.2, [darker(c, 0.15) for c in ramp])
    p.set(int(cx + w * 0.42), int(cy - 1), eyes)
    p.set(int(cx + w * 0.46), int(cy + 1), eyes)
    p.outline(INK)
    return p


def flyer(ramp, pose, w=18, h=14, kind="bat"):
    p = Pix(w + 4, h + 6)
    flap = {0: -1, 1: 2, "wind": 0, "act": -2}[pose]
    cx, cy = w / 2 + 2, h / 2 + 3 + (1 if pose == 1 else 0)
    wing = ramp[1] if kind != "moth" else ramp[-2]
    for s in (-1, 1):
        for i in range(int(w * 0.45)):
            y0 = int(cy - 1 + flap * i / (w * 0.45) * (-1))
            for y in range(y0, y0 + max(1, 4 - i // 3)):
                p.set(int(cx + s * (2 + i)), y, wing if kind != "moth" or (i + y) % 3 else ramp[-1])
    blob(p, cx, cy, 3, 3.5, ramp)
    if kind == "dragon":
        p.line(int(cx + 2), int(cy - 1), int(cx + 6), int(cy - 3), ramp[2])
        p.set(int(cx + 6), int(cy - 4), P.LANTERN[5])
        p.line(int(cx - 2), int(cy + 2), int(cx - 7), int(cy + 4), ramp[2])
    p.set(int(cx + 1), int(cy - 1), P.RED[4] if kind == "bat" else INK)
    p.set(int(cx + 3), int(cy - 1), P.RED[4] if kind == "bat" else INK)
    if kind == "moth":
        p.line(int(cx), int(cy - 3), int(cx - 1), int(cy - 6), ramp[-1])
        p.line(int(cx + 1), int(cy - 3), int(cx + 2), int(cy - 6), ramp[-1])
    p.outline(INK)
    return p


def slime(ramp, pose, w=16, h=13, kind="blob"):
    p = Pix(w + 4, h + 6)
    sq = {0: 0, 1: 1, "wind": 3, "act": -3}[pose]
    cx = w / 2 + 2
    cy = h / 2 + 4 + sq / 2
    blob(p, cx, cy, w * 0.4 + sq * 0.4, h * 0.42 - sq * 0.4, ramp)
    if kind == "frog":
        for s in (-1, 1):
            blob(p, cx + s * 3, cy - h * 0.38, 2.2, 2.2, ramp)
            p.set(int(cx + s * 3), int(cy - h * 0.38), P.WHITE)
            p.set(int(cx + s * 3) + 1, int(cy - h * 0.38), INK)
        p.hline(int(cx - 3), int(cx + 3), int(cy + 1), darker(ramp[0], 0.3))
    elif kind == "snow":
        p.set(int(cx + 1), int(cy - 1), INK)
        p.set(int(cx + 4), int(cy - 1), INK)
        p.set(int(cx + 2), int(cy + 1), P.EMBER[4])
        p.line(int(cx - 6), int(cy), int(cx - 9), int(cy - 3), P.WOOD[2])
    else:
        p.set(int(cx + 1), int(cy - 1), INK)
        p.set(int(cx + 4), int(cy - 1), INK)
        p.ellipse(cx - 2, cy - 2, 2, 1.5, ramp[-1])
    p.outline(INK)
    return p


def golem(ramp, pose, w=20, h=22, core=P.LANTERN[5], crystal=False):
    p = Pix(w + 6, h + 2)
    raise_arm = {0: 0, 1: 0, "wind": -4, "act": 3}[pose]
    bob = 1 if pose == 1 else 0
    cx = w / 2 + 3
    # legs
    for lx in (cx - 4, cx + 2):
        p.rect(int(lx), h - 5, 3, 5, ramp[1])
    # body
    for y in range(5 + bob, h - 4):
        for x in range(int(cx - w * 0.32), int(cx + w * 0.32)):
            n = smooth_noise(x, y, 3, 4)
            p.set(x, y, ramp[2] if n < 0.55 else ramp[3])
    blob(p, cx, 4 + bob, w * 0.18, 3.5, ramp)
    p.set(int(cx - 1), 4 + bob, core)
    p.set(int(cx + 2), 4 + bob, core)
    blob(p, cx, h / 2 + bob, 2.5, 2.5, [core, P.WHITE])
    for s in (-1, 1):
        ax = int(cx + s * w * 0.4)
        p.rect(ax - 1, 7 + bob + (raise_arm if s == 1 else 0), 3, 9, ramp[1])
    if crystal:
        for i in range(3):
            x = int(cx - 5 + i * 5)
            p.line(x, 6 + bob, x + 1, 1 + bob - i % 2, P.CRYSTAL[4])
    p.outline(INK)
    return p


def serpent(ramp, pose, w=22, h=12, lure=None):
    p = Pix(w + 4, h + 6)
    ph = {0: 0, 1: 1.5, "wind": 0.7, "act": 3}[pose]
    for i in range(w):
        x = 2 + i
        y = h / 2 + 3 + math.sin(i * 0.45 + ph) * 2.5
        r = 2.6 if i > w * 0.7 else 2 + i / w
        for yy in range(int(y - r), int(y + r) + 1):
            p.set(x, yy, ramp[2] if yy < y else ramp[1])
    hy = int(h / 2 + 3 + math.sin(w * 0.45 + ph) * 2.5)
    p.set(w, hy - 1, INK)
    if lure:
        p.line(w - 1, hy - 3, w + 2, hy - 7, ramp[0])
        p.set(w + 2, hy - 8, lure)
        p.set(w + 3, hy - 8, lure)
    p.outline(INK)
    return p


def mushroom_foe(ramp, pose):
    p = Pix(18, 20)
    sq = {0: 0, 1: 1, "wind": 2, "act": -1}[pose]
    for y in range(10 + sq, 19):
        for x in range(6, 12):
            p.set(x, y, P.BONE[3] if x < 9 else P.BONE[2])
    blob(p, 9, 7 + sq, 8 - sq * 0.3, 5, ramp)
    for (x, y) in ((6, 6), (11, 5), (9, 8)):
        p.set(x, y + sq, ramp[-1])
    p.set(8, 13 + sq, INK)
    p.set(11, 13 + sq, INK)
    p.outline(INK)
    return p


def clock_foe(ramp, pose):
    p = Pix(18, 18)
    t = {0: 0, 1: 1, "wind": 2, "act": 3}[pose]
    blob(p, 9, 9, 7, 7, ramp)
    p.ellipse(9, 9, 5, 5, P.BONE[4])
    a = t * math.pi / 2
    p.line(9, 9, int(9 + math.cos(a) * 4), int(9 + math.sin(a) * 4), INK)
    p.line(9, 9, 9, 5, INK)
    for s in (-1, 1):
        p.line(9 + s * 6, 14, 9 + s * 8, 17, INK)
    p.outline(INK)
    return p


# --- the patrol bestiary ----------------------------------------------------------------------

FOES = {
    "dimwisp": lambda pose: wisp(pal("3a5a8a", "5a86c0", "8ab4e8", "c6e0ff"), pose),
    "gravelurk": lambda pose: humanoid(pal("2a3a2e", "3e5a44", "56785a", "7a9a72"), pose, hunched=True, skin=pal("4e6a52", "6a8a6a", "8aaa86", "a8c8a0")),
    "bellghoul": lambda pose: humanoid(pal("2c2838", "403a52", "5a5070", "766a8a"), pose, hunched=True, weapon="bell", glow_eyes=P.LANTERN[4], w=20, h=26),
    "strawling": lambda pose: humanoid(pal("7a5a2a", "9a7a3e", "bd9c58", "d8bc78"), pose, skin=pal("9a7a3e", "bd9c58", "d8bc78", "eedaa8")),
    "crowbat": lambda pose: flyer(pal("1b1426", "2c2140", "3a2e56", "4e4070"), pose),
    "threshound": lambda pose: quadruped(pal("6a4a20", "8a6a30", "ad8a44", "c8a860"), pose, 26, 18, "dog"),
    "barkbeetle": lambda pose: bug(pal("3b2320", "5d3527", "824c31", "a96a40"), pose),
    "sporecap": lambda pose: mushroom_foe(P.MUSHROOM, pose),
    "thornfox": lambda pose: quadruped(pal("5a3428", "7c4a31", "a2683e", "c78f55"), pose, 22, 16, "thorn"),
    "mossback": lambda pose: golem(P.MOSS, pose, 24, 22, core=P.GRASS[5]),
    "moonmoth": lambda pose: flyer(pal("4a6c94", "6b93ba", "94bdd9", "c4e0f0", "eef8ff"), pose, 20, 14, "moth"),
    "bogged": lambda pose: humanoid(P.BONE, pose, weapon="bow", skin=P.BONE, glow_eyes=P.GRASS[5]),
    "antlerling": lambda pose: quadruped(pal("5a3428", "7c4a31", "a2683e", "c78f55"), pose, 20, 16, "deer"),
    "spirit_stag": lambda pose: quadruped(pal("8a9ab0", "b8c6d8", "dce6f0", "ffffff"), pose, 28, 22, "stag"),
    "spiderling": lambda pose: bug(pal("1e1830", "2c2440", "3e3456", "52486c"), pose, 12, 9, 8, False),
    "webspitter": lambda pose: bug(pal("2c2440", "3e3456", "52486c", "6c608a"), pose, 18, 13, 8, False, P.TEAL[4]),
    "broodguard": lambda pose: bug(pal("251a3f", "3a2560", "573585", "7c4fab"), pose, 28, 20, 8, True),
    "rockmite": lambda pose: bug(P.STONE[1:], pose, 12, 9, 6, True, P.LANTERN[4]),
    "goblin_sneak": lambda pose: humanoid(pal("3a2422", "5a3428", "7c4a31", "a2683e"), pose, hunched=True, skin=pal("4e7a3a", "6a9a4a", "8cc070", "aee090"), weapon="dagger"),
    "glimmer_golem": lambda pose: golem(P.GOLD, pose, 18, 20),
    "forge_sentinel": lambda pose: golem(pal("2a2a30", "3a3a44", "4c4c58", "62626e", "7a7a88"), pose, 26, 26, core=P.EMBER[4]),
    "shardcrawler": lambda pose: bug(P.CRYSTAL, pose, 14, 10, 6, True, P.WHITE),
    "prismwisp": lambda pose: wisp(P.CRYSTAL, pose, 16, P.VIOLET[5]),
    "gem_colossus": lambda pose: golem(P.CRYSTAL, pose, 28, 28, core=P.VIOLET[5], crystal=True),
    "bogfrog": lambda pose: slime(P.MOSS, pose, 16, 12, "frog"),
    "mireleech": lambda pose: serpent(pal("2a1e2a", "3e2c3e", "5a4058", "7a5a76"), pose, 20, 10),
    "lantern_eel": lambda pose: serpent(pal("1c4471", "23649a", "3389c2", "62b6df"), pose, 22, 12, P.LANTERN[5]),
    "gator_knight": lambda pose: quadruped(pal("2a3a1e", "3f5327", "5b7231", "7f9440"), pose, 30, 18, "gator"),
    "ember_imp": lambda pose: humanoid(P.EMBER, pose, skin=P.EMBER, horns=True, glow_eyes=P.LANTERN[5], w=14, h=18),
    "ash_brute": lambda pose: humanoid(pal("2e282e", "423a40", "5a5056", "766a6e"), pose, hunched=True, w=20, h=26, glow_eyes=P.EMBER[4]),
    "magma_blob": lambda pose: slime(P.EMBER[1:], pose, 16, 13),
    "ashen_champion": lambda pose: humanoid(pal("1c1618", "2a2226", "3a3034", "4c4044"), pose, weapon="sword", helm=P.EMBER[3], glow_eyes=P.EMBER[5], w=22, h=28),
    "bone_rattler": lambda pose: humanoid(P.BONE, pose, weapon="bow", skin=P.BONE),
    "crypt_ghoul": lambda pose: humanoid(pal("262838", "34384a", "464c5e", "5c6274"), pose, hunched=True, skin=pal("5c6274", "7a8090", "9aa0ae", "bcc0ca"), glow_eyes=P.TEAL[4]),
    "shade": lambda pose: wisp(pal("120c1f", "1f1535", "33214f", "4e3170"), pose, 18, P.RED[4]),
    "ossuary_knight": lambda pose: humanoid(P.BONE, pose, weapon="sword", helm=P.STONE[3], skin=P.BONE, glow_eyes=P.LANTERN[4], w=22, h=28),
    "hollowfolk": lambda pose: humanoid(P.VOID, pose, skin=pal("33214f", "4e3170", "6f4b93", "a87fd0"), glow_eyes=P.WHITE),
    "void_mote": lambda pose: wisp(P.VOID[1:] + [P.VIOLET[4]], pose, 14, P.VIOLET[5]),
    "wyrmling": lambda pose: flyer(pal("251a3f", "3a2560", "573585", "7c4fab"), pose, 22, 16, "dragon"),
    "rimewalker": lambda pose: quadruped(pal("1f1535", "33214f", "4e3170", "6f4b93"), pose, 30, 22, "wolf"),
    "mirror_imp": lambda pose: humanoid(pal("5a6a80", "8a9ab0", "b8c6d8", "dce6f0"), pose, skin=pal("8a9ab0", "b8c6d8", "dce6f0", "ffffff"), horns=True, w=14, h=18),
    "tick": lambda pose: clock_foe(P.STILL, pose),
    "echo_knight": lambda pose: humanoid(pal("3e2a62", "583c80", "6c5ca0", "8a86c4"), pose, weapon="sword", helm=P.TEAL[3], glow_eyes=P.TEAL[5]),
    "paradox": lambda pose: humanoid(pal("2a1c44", "3e2a62", "583c80", "6c5ca0"), pose, weapon="staff", glow_eyes=P.TEAL[5], w=20, h=26),
    "snowling": lambda pose: slime(pal("9fb4d0", "c2d4e8", "dce8f4", "f0f6fc", "ffffff"), pose, 16, 14, "snow"),
    "ice_mite": lambda pose: bug(P.ICE, pose, 12, 9, 6, True, P.TEAL[5]),
    "rimefang": lambda pose: quadruped(pal("6b93ba", "94bdd9", "c4e0f0", "eef8ff"), pose, 30, 20, "wolf_ice"),
    "still_sentinel": lambda pose: golem(P.STILL, pose, 22, 24, core=P.STILL[4]),
    "stilled_shade": lambda pose: wisp(P.STILL, pose, 16, P.WHITE),
}


# --- bosses ------------------------------------------------------------------------------------

def boss_sexton(pose):
    p = Pix(40, 48)
    sway = {0: 0, 1: 1, "wind": -1, "act": 2}[pose]
    robe = pal("1c1a24", "2c2838", "403a52", "5a5070")
    for y in range(12, 46):
        hw = 6 + (y - 12) // 3
        for x in range(20 - hw + sway, 20 + hw + sway):
            p.set(x, y, robe[1] if x < 20 + sway - hw // 3 else robe[2] if x < 20 + sway + hw // 3 else robe[3])
    blob(p, 20 + sway, 10, 7, 7, robe)
    p.ellipse(20 + sway, 11, 4, 4, INK)
    p.set(18 + sway, 11, rgba("b6ffd0"))
    p.set(22 + sway, 11, rgba("b6ffd0"))
    by = 30 if pose != "wind" else 24
    bx = 32 + sway + (3 if pose == "act" else 0)
    p.line(24 + sway, 22, bx, by - 3, robe[3])
    blob(p, bx, by, 5, 5, P.GOLD)
    p.rect(bx - 5, by + 2, 11, 2, P.GOLD[1])
    for i in range(4):
        a = i * math.pi / 2 + (pose == 1) * 0.6
        p.set(int(20 + math.cos(a) * 15), int(28 + math.sin(a) * 15), rgba("b6ffd0", 160))
    p.outline(INK)
    return p, 20, 46


def boss_thresher(pose):
    p = Pix(48, 44)
    spin = {0: 0, 1: 0.6, "wind": 1.2, "act": 1.8}[pose]
    metal = pal("3a3444", "52485a", "6e6474", "8e8694", "b0aab4")
    for y in range(14, 38):
        for x in range(10, 38):
            p.set(x, y, metal[2] if (x + y) % 7 else metal[1])
    p.rect(10, 14, 28, 3, metal[3])
    sprinkle_straw(p, 24, 26)
    for s in (-1, 1):
        for k in range(3):
            a = spin + k * 2.1
            cx = 24 + s * 18
            p.line(cx, 24, int(cx + math.cos(a) * 9), int(24 + math.sin(a) * 9), P.STONE[4])
    p.rect(17, 6, 14, 9, metal[1])
    p.set(21, 10, P.LANTERN[5])
    p.set(27, 10, P.LANTERN[5])
    for x in (14, 22, 30):
        p.rect(x, 38, 5, 5, INK)
    p.outline(INK)
    return p, 24, 42


def sprinkle_straw(p, cx, cy):
    for i in range(18):
        x = int(cx - 12 + hash2(i, 1, 1) * 24)
        y = int(cy - 10 + hash2(i, 2, 2) * 20)
        p.line(x, y, x + 2, y - 1, P.SAND[3])


def boss_hollowbark(pose):
    p = Pix(56, 60)
    lean = {0: 0, 1: 1, "wind": -2, "act": 3}[pose]
    for y in range(16, 58):
        hw = 9 + max(0, (y - 44)) // 2
        for x in range(28 - hw + lean * (58 - y) // 40, 28 + hw + lean * (58 - y) // 40):
            n = smooth_noise(x, y * 3, 3, 4)
            p.set(x, y, P.STILL[1] if n < 0.4 else P.STILL[2])
    for (dx, dy) in ((-18, -14), (18, -12), (-12, -22), (14, -22)):
        p.line(28, 24, 28 + dx + lean, 24 + dy, P.STILL[2])
        p.line(29, 24, 29 + dx + lean, 24 + dy, P.STILL[1])
    p.ellipse(24 + lean, 30, 3, 4, INK)
    p.ellipse(33 + lean, 30, 3, 4, INK)
    p.set(24 + lean, 30, P.GRASS[5])
    p.set(33 + lean, 30, P.GRASS[5])
    p.ellipse(28 + lean, 41, 6 if pose == "act" else 4, 5 if pose == "act" else 3, INK)
    for i in range(6):
        p.set(18 + i * 4, 56, P.MOSS[3])
    p.outline(INK)
    return p, 28, 58


def boss_vey(pose):
    p = Pix(60, 44)
    lift = {0: 0, 1: 1, "wind": 3, "act": -2}[pose]
    blob(p, 30, 28 - lift, 15, 10, P.VIOLET[:5])
    blob(p, 30, 15 - lift, 9, 8, P.VIOLET[1:])
    for (x, y) in ((26, 13), (34, 13), (27, 16), (33, 16), (24, 10), (36, 10), (29, 11), (31, 11)):
        p.set(x, y - lift, P.RED[4])
    for i in range(4):
        y = 22 + i * 4 - lift
        reach = 3 if pose == "act" else 0
        p.line(18, y, 3 - reach, y + 10 - i, INK)
        p.line(42, y, 57 + reach, y + 10 - i, INK)
        p.line(18, y + 1, 3 - reach, y + 11 - i, P.VIOLET[1])
        p.line(42, y + 1, 57 + reach, y + 11 - i, P.VIOLET[1])
    for s in (-1, 1):
        p.line(30 + s * 3, 21 - lift, 30 + s * 5, 26 - lift, P.BONE[4])
    p.outline(INK)
    return p, 30, 42


def boss_forge(pose):
    p = Pix(52, 56)
    arm = {0: 0, 1: 0, "wind": -8, "act": 6}[pose]
    iron = pal("1e1e24", "2a2a30", "3a3a44", "4c4c58", "62626e", "7a7a88")
    for y in range(14, 46):
        for x in range(12, 40):
            p.set(x, y, iron[2] if (x // 4 + y // 4) % 2 else iron[3])
    p.rect(19, 24, 14, 12, INK)
    fire = [rgba("5ad0ff"), rgba("9ae6ff"), P.WHITE] if pose in (0, 1) else [P.EMBER[4], P.EMBER[5], P.LANTERN[5]]
    for x in range(20, 32):
        h = 3 + int((math.sin(x * 1.3 + (pose == 1) * 2) + 1) * 3)
        for y in range(35 - h, 35):
            p.set(x, y, fire[min(2, (35 - y) // 3)])
    p.rect(18, 4, 16, 11, iron[3])
    p.set(22, 9, fire[1])
    p.set(29, 9, fire[1])
    for s in (-1, 1):
        ax = 26 + s * 18
        y0 = 16 + (arm if s == 1 else 0)
        p.rect(ax - 3, y0, 6, 18, iron[1])
        if s == 1:
            p.rect(ax - 5, y0 + 16, 10, 7, iron[4])
    for x in (16, 30):
        p.rect(x, 46, 7, 8, iron[1])
    p.outline(INK)
    return p, 26, 54


def boss_bell(pose):
    p = Pix(48, 52)
    swing = {0: 0, 1: 2, "wind": -3, "act": 4}[pose]
    bronze = pal("1e3a2a", "2e5a40", "4a7a56", "6a9a6c", "9ac090")
    for y in range(8, 44):
        hw = 6 + int((y - 8) ** 1.25 / 3.2)
        for x in range(24 - hw + swing, 24 + hw + swing):
            p.set(x, y, bronze[1] if x < 24 + swing - hw // 3 else bronze[3] if x > 24 + swing + hw // 3 else bronze[2])
    p.rect(8 + swing, 42, 33, 3, bronze[0])
    p.ellipse(24 + swing, 24, 5, 4, P.WHITE)
    p.ellipse(24 + swing, 24, 2.5, 3, INK)
    for i in range(6):
        x = 10 + i * 6 + swing
        for y in range(36, 50 - i % 3 * 3):
            p.set(x + (y % 4 == 0), y, P.GRASS[2])
    p.rect(21 + swing, 2, 6, 7, bronze[2])
    p.outline(INK)
    return p, 24, 50


def boss_qorrath(pose):
    p = Pix(60, 56)
    rear = {0: 0, 1: 2, "wind": -3, "act": 5}[pose]
    scale = pal("3a0f14", "6a1717", "a32514", "d9481a", "f5862a")
    for i in range(30):
        y = 54 - i
        x = 30 + int(math.sin(i * 0.25) * 6)
        r = 9 - i // 8
        for xx in range(x - r, x + r):
            p.set(xx, y, scale[2] if xx < x else scale[3])
    hy = 18 - rear
    blob(p, 32, hy, 14, 10, scale)
    for x in range(20, 46, 4):
        p.line(x, hy - 9, x - 1, hy - 15 - (x % 8 == 0) * 3, P.LANTERN[4])
    p.ellipse(26, hy - 2, 3, 2, P.LANTERN[5])
    p.ellipse(38, hy - 2, 3, 2, P.LANTERN[5])
    p.rect(24, hy + 5, 16, 3 if pose != "act" else 5, INK)
    for x in range(25, 40, 3):
        p.set(x, hy + 5, P.BONE[4])
    p.outline(INK)
    return p, 30, 54


def boss_warden(pose):
    p = Pix(48, 52)
    swing = {0: 0, 1: 0, "wind": -1, "act": 1}[pose]
    bob = 1 if pose == 1 else 0
    plate = pal("2f2b45", "47445f", "64627d", "8a8aa3", "b6b8c9")
    bone = P.BONE
    # legs and greaves
    for x in (17, 26):
        p.rect(x, 38, 6, 12, plate[1])
        p.rect(x, 46, 7, 4, plate[2])
    # body: a ribcage behind a broken breastplate, with the candle where a heart would be
    for y in range(18 + bob, 39):
        for x in range(14, 35):
            p.set(x, y, plate[2] if x < 24 else plate[3])
    for y in range(22 + bob, 34, 3):
        p.hline(17, 31, y, bone[3])
    p.rect(22, 25 + bob, 5, 7, INK)
    p.rect(23, 27 + bob, 3, 4, bone[4])
    p.set(24, 26 + bob, P.LANTERN[5])
    p.set(24, 25 + bob, P.LANTERN[4])
    # shoulders
    for s in (-1, 1):
        blob(p, 24 + s * 12, 19 + bob, 6, 4, plate)
    # helm with a slit and two lights
    blob(p, 24, 10 + bob, 7, 8, plate)
    p.rect(19, 10 + bob, 11, 2, INK)
    p.set(21, 10 + bob, P.LANTERN[4])
    p.set(27, 10 + bob, P.LANTERN[4])
    p.line(24, 2 + bob, 24, -2 + bob, P.RED[3])
    # the great sword
    if pose == "wind":
        p.line(36, 20, 44, 2, plate[4])
        p.line(37, 20, 45, 2, plate[3])
        p.rect(34, 19, 5, 3, P.GOLD[2])
    elif pose == "act":
        p.line(36, 30, 47, 44, plate[4])
        p.line(36, 31, 46, 46, plate[3])
        p.rect(33, 28, 5, 3, P.GOLD[2])
    else:
        p.line(38, 22, 38, 48, plate[4])
        p.line(39, 22, 39, 48, plate[3])
        p.rect(35, 21, 7, 2, P.GOLD[2])
    p.outline(INK)
    return p, 24, 50


def boss_seraph(pose):
    p = Pix(64, 48)
    flap = {0: 0, 1: 4, "wind": -4, "act": 6}[pose]
    glass = pal("120c1f", "1f1535", "33214f", "4e3170", "6f4b93")
    for s in (-1, 1):
        for i in range(24):
            x = 32 + s * (4 + i)
            top = 14 - int(i * 0.5) + flap * i // 24
            for y in range(top, top + 10 - i // 4):
                p.set(x, y, P.WHITE if (i + y) % 5 == 0 else P.SILK[3] if y < top + 3 else P.SILK[2])
    for y in range(12, 42):
        hw = 4 + (y - 12) // 6
        for x in range(32 - hw, 32 + hw):
            p.set(x, y, glass[2] if x < 32 else glass[3])
    blob(p, 32, 10, 5, 5, glass)
    for (x, y) in ((30, 8), (34, 8), (29, 10), (35, 10), (31, 12), (33, 12)):
        p.set(x, y, P.LANTERN[5])
    p.outline(INK)
    return p, 32, 44


def boss_unwound(pose):
    p = Pix(52, 52)
    t = {0: 0, 1: 0.8, "wind": 1.6, "act": 2.4}[pose]
    for r, c in ((22, P.VIOLET[1]), (18, P.STILL[2]), (14, P.BONE[4])):
        p.ellipse(26, 24, r, r, c)
    for i in range(12):
        a = i * math.pi / 6
        p.set(int(26 + math.cos(a) * 16), int(24 + math.sin(a) * 16), INK)
    for k, ln in enumerate((12, 9, 6)):
        a = t * (k + 1) + k
        p.line(26, 24, int(26 + math.cos(a) * ln), int(24 + math.sin(a) * ln), INK if k else P.RED[3])
    for s in (-1, 1):
        for i in range(3):
            p.line(26 + s * 20, 30 + i * 4, 26 + s * (26 + i), 40 + i * 4, P.STILL[3])
    p.set(22, 20, P.TEAL[5])
    p.set(30, 20, P.TEAL[5])
    p.outline(INK)
    return p, 26, 50


def boss_vigil(pose):
    p = Pix(48, 56)
    raise_ = {0: 0, 1: 1, "wind": -6, "act": 4}[pose]
    for r in (20, 16):
        for a in range(40):
            ang = a * math.pi / 20
            p.set(int(24 + math.cos(ang) * r), int(18 + math.sin(ang) * r), rgba("ffe07a", 120 if r == 20 else 200))
    robe = P.GOLD
    for y in range(18, 54):
        hw = 5 + (y - 18) // 4
        for x in range(24 - hw, 24 + hw):
            p.set(x, y, robe[1] if x < 24 - hw // 3 else robe[3] if x > 24 + hw // 3 else robe[2])
    blob(p, 24, 13, 5, 5.5, pal("c8a080", "e0b896", "f2c9a5", "fde2c8"))
    for y in range(15, 30):
        hw = 4 - (y - 15) // 5
        p.hline(24 - hw, 24 + hw, y, P.SILK[4])
    p.set(22, 12, INK)
    p.set(26, 12, INK)
    sx = 36
    p.line(sx, 10 + raise_, sx, 54, P.WOOD[1])
    blob(p, sx, 8 + raise_, 4, 4, [P.LANTERN[3], P.LANTERN[4], P.LANTERN[5], P.WHITE])
    p.outline(INK)
    return p, 24, 54


def boss_moonhart(pose):
    p = quadruped(pal("8a9ab0", "b8c6d8", "dce6f0", "ffffff"), pose, 40, 30, "stag")
    return p, p.w // 2, p.h - 2


def boss_prism(pose):
    p = Pix(48, 52)
    pulse = {0: 0, 1: 1, "wind": 2, "act": 3}[pose]
    colours = [P.RED[4], P.EMBER[5], P.LANTERN[5], P.GRASS[5], P.TEAL[5], P.CRYSTAL[4], P.VIOLET[5]]
    for i, c in enumerate(colours):
        a = i * 2 * math.pi / 7 - math.pi / 2
        x = int(24 + math.cos(a) * (14 + pulse))
        y = int(24 + math.sin(a) * (14 + pulse))
        p.line(24, 24, x, y, c)
        p.ellipse(x, y, 2, 2, c)
    for y in range(6, 44):
        hw = int(min(y - 6, 44 - y) * 0.55)
        for x in range(24 - hw, 24 + hw + 1):
            p.set(x, y, P.CRYSTAL[3] if x < 24 else P.CRYSTAL[2])
    p.line(24, 6, 24, 44, P.CRYSTAL[4])
    p.ellipse(24, 25, 3, 3, P.WHITE)
    p.outline(INK)
    return p, 24, 46


def boss_winterjaw(pose):
    p = quadruped(pal("6b93ba", "94bdd9", "c4e0f0", "eef8ff"), pose, 40, 28, "wolf_ice")
    return p, p.w // 2, p.h - 2


BOSSES = {
    "sexton": boss_sexton, "thresher": boss_thresher, "hollowbark": boss_hollowbark, "vey": boss_vey,
    "cold_forge": boss_forge, "drowned_bell": boss_bell, "qorrath": boss_qorrath, "warden": boss_warden,
    "seraph": boss_seraph, "unwound": boss_unwound, "vigil": boss_vigil, "moonhart": boss_moonhart,
    "prism_heart": boss_prism, "winterjaw": boss_winterjaw,
}


def build(sprites, enemies, bosses):
    import nightfoes  # the Night Road's foes live in their own file; it borrows the body plans here
    import nightbosses
    FOES.update(nightfoes.FOES)
    BOSSES.update(nightbosses.BOSSES)
    for eid in enemies:
        if eid not in FOES:
            raise KeyError("no art for foe " + eid)
        for pose in (0, 1, "wind", "act"):
            right = FOES[eid](pose)
            left = right.flipped()
            for side, img in (("r", right), ("l", left)):
                name = "e.%s.%s.%s" % (eid, side, pose)
                ox, oy = img.w // 2, img.h - 2
                sprites[name] = (img.img, ox, oy)
                sprites[name + ".flash"] = (silhouette(img.img), ox, oy)
    for bid in bosses:
        for pose in (0, 1, "wind", "act"):
            img, ox, oy = BOSSES[bid](pose)
            frame = {0: "idle0", 1: "idle1"}.get(pose, pose)
            sprites["boss.%s.%s" % (bid, frame)] = (img.img, ox, oy)
            sprites["boss.%s.%s.flash" % (bid, frame)] = (silhouette(img.img), ox, oy)
