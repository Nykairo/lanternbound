"""Small foes without hands: hounds and foxes, beetles and spiders, wisps, blobs and a frog. All of them face left."""

import math

from px import Pix, rgba
import palette as P

W, H, GROUND = 48, 38, 37
CX = 24


def ramp(*hexes):
    return dict(zip("12345", [rgba(h) for h in hexes]))


def limb(p, pts, thick, light, dark, line):
    """A leg or a tail along its joints, so many pixels thick, with its line and a light side."""
    cells = set()
    for (a, b) in zip(pts, pts[1:]):
        n = max(1, int(max(abs(b[0] - a[0]), abs(b[1] - a[1])) * 3))
        for i in range(n + 1):
            x, y = a[0] + (b[0] - a[0]) * i / n, a[1] + (b[1] - a[1]) * i / n
            x0 = int(math.floor(x - thick / 2 + 0.5))
            for k in range(thick):
                cells.add((x0 + k, int(round(y))))
    for (x, y) in cells:
        for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + dx, y + dy) not in cells:
                p.set(x + dx, y + dy, line)
    for (x, y) in cells:
        p.set(x, y, light if (x - 1, y) not in cells or thick < 2 else dark)


# --- hounds and foxes ----------------------------------------------------------------------------------------------------

HOUND_BODY = [
    "...55555555555555...",
    ".5511222222222223 5.",
    "511222222222222223 5",
    "5122222222222222233 5"[:20],
    "51222222222222223335",
    "52222222222222233345",
    "5a222222222222333345",
    "5baa222222223333345.",
    ".5bbbaa33333334445..",
    "..5555555555555555..",
]
HEADS = {
    "wolf": [
        "....5....5....", "...515..525...", "...5125.5235..", "..551255223 5.", ".5112222222335", "511222222222 35", "5122222222223 5", "52aa2222222335", "5aaaa2222223345"[:14], ".5abba22233345", "..55555aa3345.", ".......5555...",
    ],
    "hound": [
        "..............", "....55555.....", "..5511222355..", ".511222222355.", ".5122222225445", "51222222225345", "5222222222534 5", "52aa222222534 5", "5aaaa222235345", ".5abba223355 5.", "..55555333 5...", ".......555....",
    ],
    "fox": [
        "...5......5...", "..515....525..", "..5n15..5n235.", ".51n1255 2n335."[:14], ".5112222222235", "51122222222235", "51222222222335", "5a2222222aa335", "aaaa2222aaa345", ".5aaaaaaaaa45.", "..555aaaa345..", ".....55555....",
    ],
}


def tidy(rows, w):
    out = []
    for r in rows:
        r = r.replace(" ", "")
        if len(r) != w:
            # one short or long: stretch or trim the plain middle
            i = len(r) // 2
            while len(r) < w:
                r = r[:i] + r[i] + r[i:]
            while len(r) > w:
                r = r[:i] + r[i + 1:]
        out.append(r)
    return out


HOUND_BODY = tidy(HOUND_BODY, 20)
HEADS = {k: tidy(v, 14) for k, v in HEADS.items()}

# what the nose is on: (x, y, rows) from the corner of the head
SNOUTS = {
    "wolf": (-5, 5, ["....555.", "..55122.", "55122222", "kk22aaaa", "k5aaaabb", ".5555bbb", "....5555"]),
    "fox": (-5, 6, [".....55.", "...5512.", ".5512222", "kk2aaaaa", "k5aaaaab", ".555555b"]),
    "hound": (-3, 6, ["..555.", ".51222", "kk2aaa", "kkaaab", "5aaabb", ".55555"]),
}
BACK = {
    "straw": (2, -3, ["..y...y..y...y..", ".yYy.yYyyYy.yYy.", "yYYYyYYYYYYyYYYy"], dict(y=rgba("f6e08a"), Y=rgba("d0a040"))),
    "thorns": (1, -5, ["...t.....t....t...", "..tT..t.tT...tT.t.", ".gTGg.TgTGg.gTG.T.", "gGGgGgGgGGgGGgGGgG", "..G..GG...GG..G..."], dict(t=rgba("d8c8a0"), T=rgba("8a5a3a"), g=rgba("7cb54f"), G=rgba("357141"))),
    "ice": (1, -5, ["....w......w......", "...wIw...wIw...w..", "..wIIJ..wIIJ..wIJ.", ".wIIJJ.wIIJJ.wIJJ.", "wIIJJKwIIJJKwIIJJK"], dict(w=rgba("ffffff"), I=rgba("dff2fc"), J=rgba("a4d0ea"), K=rgba("5a86b0"))),
    "void": (2, -5, ["...v.....v........", "..vV....vV....v...", ".vVV...vVV...vV...", ".vVVv..vVVv.vVVv..", "vVVVVvvVVVVvVVVVv."], dict(v=rgba("a87fd0"), V=rgba("573585"))),
}
STARS = [(4, 3), (9, 5), (13, 3), (16, 6), (7, 7)]

HOUNDS = {
    "threshound": dict(pal=dict(ramp("f4dca4", "d8b468", "b08a44", "7e5c30", "3e2a1c"), a=rgba("fbeecb"), b=rgba("d8c090")), head="hound", eye="6a3010", back="straw", tail="wheat", nose="3a2420"),
    "thornfox": dict(pal=dict(ramp("f0b07a", "cc7a40", "a0562e", "6e3a26", "381c1a"), a=rgba("fff0dc"), b=rgba("dcc0a0"), n=rgba("6a3a34")), head="fox", eye="c8f06a", back="thorns", tail="brush", tip="f4e4c8", nose="2a1a1a"),
    "rimefang": dict(pal=dict(ramp("ffffff", "e0ecf8", "b4cce4", "84a4c8", "3e5884"), a=rgba("ffffff"), b=rgba("d0e0f0")), head="wolf", eye="4ad8f0", back="ice", tail="brush", tip="ffffff", nose="3a4a6a"),
    "rimewalker": dict(pal=dict(ramp("9a78cc", "6a4a9c", "4c3276", "342154", "170e2a"), a=rgba("8a68bc"), b=rgba("5e4090")), head="wolf", eye="ff7a6a", back="void", tail="smoke", stars=True, nose="120c1f"),
    "nightfox": dict(pal=dict(ramp("8aa8e8", "4e6ab8", "37498e", "263264", "121836"), a=rgba("c8d8fa"), b=rgba("90a4d8"), n=rgba("2c3a74")), head="fox", eye="ffe07a", back=None, tail="brush", tip="fff6d2", stars=True, nose="121836"),
}

# paws of (fore near, fore far, hind near, hind far) from under the body, for every picture
GAIT = {
    0: ((-1, 0), (3, 0), (0, 0), (4, 0)), 1: ((-1, 0), (3, 0), (0, 0), (4, 0)),
    "w0": ((-5, 1), (4, 0), (4, 0), (-3, 1)), "w1": ((-2, 0), (2, 2), (2, 1), (0, 0)), "w2": ((3, 0), (-4, 1), (-4, 1), (5, 0)), "w3": ((2, 2), (-1, 0), (-1, 0), (3, 1)),
    "wind": ((-3, 0), (1, 0), (2, 0), (6, 0)), "act": ((-9, 5), (-5, 6), (7, 4), (9, 6)),
}


def hound(eid, pose):
    k = HOUNDS[eid]
    pal = k["pal"]
    p = Pix(W, H)
    dip = {1: 1, "w0": 0, "w1": -1, "w2": 0, "w3": -1, "wind": 3, "act": -3}.get(pose, 0)
    bx, by = 15, GROUND - 17 + dip
    hx, hy = bx - 9, by - 7 + (2 if pose == "wind" else 0) + (-1 if pose == "act" else 0)
    if pose == 1:
        hy += 0
    gait = GAIT[pose]
    hips = ((bx + 4, by + 7), (bx + 6, by + 7), (bx + 14, by + 7), (bx + 16, by + 7))

    def leg(i, far):
        (dx, up) = gait[i]
        x, y = hips[i]
        fx, fy = x + dx, GROUND - 2 - up
        knee = ((x + fx) / 2 + (1.4 if i < 2 else -1.6), (y + fy) / 2)
        tones = (pal["3"], pal["4"]) if far else (pal["2"], pal["3"])
        limb(p, [(x, y), knee, (fx, fy)], 2, tones[0], tones[1], pal["5"])
        for i_ in range(3):
            p.set(fx - 2 + i_, fy + 1, pal["5"])
        p.set(fx - 1, fy, pal["a"] if not far else pal["b"])

    # tail
    wag = {1: 1, "w0": -1, "w1": 0, "w2": 1, "w3": 0, "wind": 2, "act": -2}.get(pose, 0)
    tx, ty = bx + 18, by + 2
    if k["tail"] == "brush":
        rows = ["....5555.", "..5512235", ".51222235", "512222335", "52222335.", "5222335..", ".5tt35...", "..555...."]
        p.grid([r.replace("t", "2") for r in rows], pal, tx - 1, ty - 5 + wag)
        for (x, y) in ((4, 0), (5, 0), (6, 0), (7, 0), (4, 1), (5, 1), (6, 1), (7, 1), (6, 2), (7, 2)):
            if rows[y][x] not in ".5":
                p.set(tx - 1 + x, ty - 5 + wag + y, rgba(k["tip"]))
    elif k["tail"] == "wheat":
        limb(p, [(tx, ty + 1), (tx + 4, ty - 2 + wag), (tx + 6, ty - 6 + wag)], 1, pal["2"], pal["3"], pal["5"])
        p.grid([".y.y.", "yYyYy", ".YyY.", "yYyYy", ".YyY.", "..Y.."], BACK["straw"][3], tx + 4, ty - 11 + wag)
    else:
        limb(p, [(tx, ty + 2), (tx + 5, ty + wag), (tx + 8, ty - 5 + wag)], 2, pal["2"], pal["3"], pal["5"])
        for (x, y) in ((9, -7), (8, -8), (10, -9)):
            p.set(tx + x, ty + y + wag, pal["1"])
    leg(1, True)
    leg(3, True)
    if k["back"]:
        x, y, rows, tones = BACK[k["back"]]
        p.grid(rows, tones, bx + x, by + y + 1)
    p.grid(HOUND_BODY, pal, bx, by)
    if k.get("stars"):
        for (x, y) in STARS:
            p.set(bx + x, by + y, rgba("fff6d2"))
    leg(0, False)
    leg(2, False)
    p.grid(HEADS[k["head"]], pal, hx, hy)
    sx, sy, snout = SNOUTS[k["head"]]
    p.grid(snout, dict(pal, k=rgba(k["nose"])), hx + sx, hy + sy)
    # the eye, and teeth when it comes to that
    ex, ey = hx + 4, hy + (5 if k["head"] == "wolf" else 6)
    p.set(ex, ey, rgba(k["eye"]))
    p.set(ex + 1, ey, P.INK)
    p.set(ex, ey - 1, P.INK)
    p.set(ex + 1, ey - 1, P.INK)
    if pose in ("wind", "act"):
        mx, my = hx + sx + 2, hy + sy + len(snout) - 1
        for x in range(6):
            p.set(mx + x, my, rgba("7a1c34"))
            p.set(mx + x, my + 1, pal["5"])
        for x in (0, 2, 4):
            p.set(mx + x, my, rgba("ffffff"))
    return p


# --- beetles -----------------------------------------------------------------------------------------------------------------

BEETLES = {
    "barkbeetle": dict(
        pal=dict(ramp("d09a62", "a06a42", "744a34", "4c3028", "24161a"), g=rgba("8cc058"), G=rgba("3f7a3c"), h=rgba("e6d0a0"), H=rgba("a88a60"), y=rgba("fff0a0")),
        shell=[".....55555555.....", "...55112222355...."[:18], "..5g112522225335..", ".5gG12252222523 5.", ".5112225222252335.", "511222522225223345", "512225222252233345", "522252222522333445", ".5555555555555555."],
        head=["h.....", ".h55..", "Hh5235", ".52225", "5o2235", ".5555."], legs=3),
    "rockmite": dict(
        pal=dict(ramp("dcdce8", "a4a4b8", "74748c", "4c4a62", "24202e"), y=rgba("ffe07a"), Y=rgba("e89a2c")),
        shell=["....5555......", "..551122555...", ".51122y222355.", ".5122yYy22335.", "512222y2222345", "52223322233345", ".555555555555."],
        head=[".555.", "51235", "5o235", ".555."], legs=3),
    "ice_mite": dict(
        pal=dict(ramp("ffffff", "d4ecf8", "9cc8e4", "6494bc", "2e4a74"), y=rgba("71f0e0")),
        shell=["...5...5......", "..515.525.5...", "..5125125525..", ".511221222235.", "51122122223335", "52222222233345", ".555555555555."],
        head=[".555.", "51235", "5y235", ".555."], legs=3),
    "shardcrawler": dict(
        pal=dict(ramp("e8f0ff", "9cb8f4", "6480d8", "4050a0", "1c2250"), v=rgba("f0c8ff"), V=rgba("b07ad8"), y=rgba("ffffff")),
        shell=[".....5....5.......", "....515..5v5......", "...51125.5vV5.5...", "...511255vvV5515..", "..5111225vVV51235.", ".51122222V2222235.", "511222222222233345", "522222222222333445", ".5555555555555555."],
        head=["..555.", ".51235", "5y1235", "512235", ".5555."], legs=3),
}


def beetle(eid, pose):
    k = BEETLES[eid]
    pal = k["pal"]
    p = Pix(W, H)
    shell, head = tidy(k["shell"], len(k["shell"][-1])), k["head"]
    sw, sh = len(shell[0]), len(shell)
    beat = {0: 0, 1: 1, "wind": 0, "act": 1, "w0": 0, "w1": 1, "w2": 2, "w3": 1}.get(pose, 0)
    dip = 1 if pose == "wind" else -2 if pose == "act" else 0 if beat != 1 else 1 if pose == 1 else 0
    x0, y0 = CX - sw // 2 + 2 - (3 if pose == "act" else 0), GROUND - 3 - sh + dip
    for i in range(3):
        x = x0 + 3 + i * (sw - 6) // 2
        for far in (True, False):
            swing = ((i + far) % 2 * 2 - 1) * (beat - 1 if str(pose)[0] == "w" and pose != "wind" else 0)
            a = (x + (1 if far else 0), y0 + sh - 1)
            knee = (x + swing + (i - 1) * 1.6, y0 + sh)
            foot = (x + swing * 1.5 + (i - 1) * 2.4, GROUND - 1)
            limb(p, [a, knee, foot], 1, pal["4" if far else "3"], pal["4"], pal["5"])
    hx, hy = x0 - len(head[0]) + 3, y0 + sh - len(head) + (1 if pose == 1 else 0)
    p.grid(head, pal, hx, hy)
    p.grid(shell, pal, x0, y0)
    if pose in ("wind", "act"):
        p.set(hx, hy + len(head) - 1, rgba("ffffff"))
        p.set(hx + 1, hy + len(head), rgba("ffffff"))
    return p


# --- spiders -------------------------------------------------------------------------------------------------------------------

SPIDERS = {
    "spiderling": dict(pal=ramp("8a7cb0", "5c5080", "40385e", "2a2440", "120e1e"), eye="ff6a5a", back=["..5555..", ".512235.", "51222235", "52222335", "52223345", ".533345.", "..5555.."], reach=7, size=1),
    "webspitter": dict(pal=dict(ramp("8c88b4", "605a8a", "443e68", "2e2a48", "141020"), t=rgba("b8fff0"), T=rgba("4ad0b8"), u=rgba("1f7f78")), eye="8af4e4",
                       back=["...555555...", ".5512222355.", ".512tt22235.", "512tTTu22335", "51tTTTTu2335", "52uTTTu23345", "522uuu233345", ".5222233345.", "..53333445..", "...555555..."], reach=10, size=2),
    "broodguard": dict(pal=dict(ramp("c49af0", "8c5cc8", "643a9c", "44266e", "1e1036"), y=rgba("ffe07a"), Y=rgba("e8a030")), eye="ffb04a",
                       back=[".....555555.....", "...5511222355...", "..511122222335..", ".51122y22y22335.", ".5122yYyyYy2335.", "512222yYYy222335", "5122222yy2222345", "52222y2222y22345", "522222y22y223345", ".52222222223345.", ".53222222233345.", "..533333334455..", "....55555555...."], reach=14, size=3),
}


def crawler(eid, pose):
    k = SPIDERS[eid]
    pal = k["pal"]
    p = Pix(W, H)
    back = k["back"]
    bh = len(back)
    reach, size = k["reach"], k["size"]
    beat = {0: 0, 1: 1, "w0": 0, "w1": 1, "w2": 2, "w3": 3}.get(pose, 0)
    dip = {1: 1, "wind": 2, "act": -2}.get(pose, 0)
    cx, cy = CX + 1 - (2 if pose == "act" else 0), GROUND - 5 - size * 2 + dip
    for far in (True, False):
        for i in range(4):
            t = (i - 1.5) / 1.5
            step = (1 if (i + far + beat) % 2 else 0) * (2 if str(pose)[0] == "w" and pose != "wind" else 1)
            hip = (cx + t * 2.4, cy + 1)
            knee = (cx + t * reach * 0.62 + (1 if far else 0), cy - reach * 0.42 - (2 if pose == "wind" and i == 0 else 0) - step * 0.6)
            foot = (cx + t * reach * 1.04 + (1 if far else 0) - (3 if pose == "act" and i == 0 else 0), GROUND - 1 - step - (4 if pose == "act" and i == 0 else 0))
            limb(p, [hip, knee, foot], 1 if size < 3 else 2, pal["3" if far else "2"], pal["4" if far else "3"], pal["5"])
    p.grid(back, pal, cx + 1, cy - bh + 4)
    head = [".55555.", "5122235", "5222235", "5222335", ".55555."] if size > 1 else [".5555.", "512235", "522335", ".5555."]
    if size == 3:
        head = [".5555555.", "511222235", "512222235", "522222335", "522223345", ".5555555."]
    hx, hy = cx - len(head[0]) + 2, cy - len(head) + 4
    p.grid(head, pal, hx, hy)
    e = rgba(k["eye"])
    for (x, y) in ((1, 1), (3, 1), (1, 2), (3, 2)) if size > 1 else ((1, 1), (3, 1)):
        p.set(hx + x, hy + y, e)
    if size == 3:
        for (x, y) in ((2, 3), (4, 3), (5, 1)):
            p.set(hx + x, hy + y, e)
    for x in (1, 3):
        p.set(hx + x, hy + len(head) - 1, rgba("ffffff"))
        if pose in ("wind", "act"):
            p.set(hx + x, hy + len(head), rgba("ffffff"))
    return p


# --- lights that are not friendly, and shadows --------------------------------------------------------------------------------------

WISPS = {
    # a small cold flame that has forgotten what it was for
    "dimwisp": dict(
        pal=dict(ramp("f0faff", "b4dcff", "78acec", "4a74bc", "24386e"), o=P.INK, w=rgba("ffffff")),
        rows=[["......5.......", ".....525......", ".5...5235.....", "525..52235....", "5235.522235...", ".52355222235..", ".523222112235.", "52222211112235", "52222111111235", "52222111111235", "53222211112335", ".532222222335.", ".554333333455.", "...55444455...", ".....5555....."],
              ["........5.....", ".......535....", "......5235....", ".5...52235....", "525.522235..5.", "5235522235.535", ".5232221122235", ".5222111112235", "52222111111235", "52222111111235", "53222211112335", ".532222222335.", ".554333333455.", "...55444455...", ".....5555....."]],
        eyes=(3, 8, ["o...o", "oo.oo", "wo.wo"]), float=5),
    # cut glass with a rainbow in it
    "prismwisp": dict(
        pal=dict(ramp("ffffff", "c4dcff", "8aaaf4", "5a72cc", "26306e"), r=rgba("ff9ab8"), g=rgba("9af0c0"), y=rgba("ffe99a"), v=rgba("d0a0f8"), o=P.INK, w=rgba("ffffff")),
        rows=[["......55......", ".....5125.....", "....511225....", "...51112r35...", "..51111rrg35..", ".51111r2gy335.", "511112r2gyv335", "511122r2gyv345", "51112r22gyv345", ".5122r2g2yv45.", "..52r22gyv45..", "...5r2g2v45...", "....522y45....", ".....5245.....", "......55......"],
              ["......55......", ".....5125.....", "....511225....", "...5111r235...", "..51111rg335..", ".51111rrgy335.", "51111rr2gyv335", "51112r22gyv345", "51122r2gyyv345", ".512r22gyv345.", "..52r2ggyv45..", "...5r2gyv45...", "....52gv45....", ".....5v45.....", "......55......"]],
        eyes=(2, 6, ["oo.oo", "wo.wo", "oo.oo"]), float=5),
    # what is left when somebody goes and their shadow stays
    "shade": dict(
        pal=dict(ramp("8a6cc0", "4e3a80", "33245a", "1f1538", "0c0818"), R=rgba("ff5a4a"), r=rgba("ffc0a0"), w=rgba("ffffff")),
        rows=[[".....555555.....", "...5511223355...", "..511222233335..", ".51222222333335.", ".5122222223333 5."[:16], "512222222233334 5"[:16], "5122222222333345", "5222222223333345", "5222222233333445", ".522222333333445", ".52223233343345.", ".5235.5335.5345.", "..55...55...545.", ".............55."],
              [".....555555.....", "...5511223355...", "..511222233335..", ".51222222333335.", ".5122222223333 5."[:16], "512222222233334 5"[:16], "5122222222333345", "5222222223333345", "52222222333334 45"[:16], "522222233333445.", ".53223333433445.", ".545.5335.53345.", ".55...55...5345.", "............55.."]],
        eyes=(2, 5, ["R....", "RR.RR", ".r..r"]), float=6),
    # a hole with something looking out of it
    "void_mote": dict(
        pal=dict(ramp("d8a8ff", "8a58c8", "56308c", "2c1850", "120a24"), w=rgba("ffffff"), o=rgba("0a0614"), y=rgba("ffe99a"), Y=rgba("e8923c")),
        rows=[["..11......2...", ".1.5555555..2.", "1.514444435..2", ".51444444443 5"[:14], ".544oooooo443 5"[:14], "544owwwwwoo445", "544wwyYYwwo445", "544wyYooYwo445", "544wwYYywwo445", "544oowwwoo4435", ".544oooooo445.", "2.54444444351.", ".2..5555555.1.", "...2......11.."],
              ["....2.....11..", "..2.5555555.1.", ".2.51444443 5.1"[:14], "..5144444443 5."[:14], ".544oooooo4435", "544owwwwwoo445", "544wwyYYwwo445", "544wyYooYwo445", "544wwYYywwo445", "544oowwwoo4435", ".544oooooo445.", "1..5444444435.2"[:14], ".1..555555..2.", "..11.....2...."]],
        eyes=None, float=6),
    # grey, and quite still, with its eyes shut
    "stilled_shade": dict(
        pal=dict(ramp("ffffff", "d8d6e4", "aeacbe", "82809a", "4a4860"), o=rgba("4a4860")),
        rows=[[".....555555.....", "...5511122255...", "..511112222335..", ".51111222222335.", ".51112222222335.", "5111222222223345", "5111222222223345", "5112222222233345", "5122222222233345", ".522222222333345", ".52222322333345.", ".5235.5235.5345.", "..55...55...55..", "................"],
              [".....555555.....", "...5511122255...", "..511112222335..", ".51111222222335.", ".51112222222335.", "5111222222223345", "5111222222223345", "5112222222233345", "5122222222233345", "522222222333345.", ".52223223333445.", ".5345.5235.5335.", "..55...55...55..", "................"]],
        eyes=(2, 6, ["o...o.o...o", ".ooo...ooo."]), float=5),
}
for _w in WISPS.values():
    _w["rows"] = [tidy(r, max(len(x.replace(" ", "")) for x in r[-3:])) for r in _w["rows"]]


def wisp(eid, pose):
    k = WISPS[eid]
    pal = dict(k["pal"])
    p = Pix(W, H)
    f = 1 if pose in (1, "act") else 0
    rows = k["rows"][f]
    w = len(rows[0])
    y = GROUND - len(rows) - k["float"] - (1 if f else 0) + (2 if pose == "wind" else -1 if pose == "act" else 0)
    x = CX - w // 2 + (2 if pose == "wind" else -3 if pose == "act" else 0)
    p.grid(rows, pal, x, y)
    if k["eyes"]:
        ex, ey, eyes = k["eyes"]
        p.grid(eyes, pal, x + ex, y + ey)
    # a mouth when it means it
    if pose in ("wind", "act") and eid in ("dimwisp", "shade", "prismwisp"):
        m = x + (5 if eid != "shade" else 4)
        yy = y + (12 if eid == "dimwisp" else 10)
        for i in range(3 if pose == "wind" else 4):
            p.set(m + i - 1, yy, P.INK)
            if pose == "act":
                p.set(m + i - 1, yy - 1, P.INK)
    return p


# --- things that hop -----------------------------------------------------------------------------------------------------------------

BLOBS = {
    # you can see what it had for lunch
    "acid_blob": dict(
        pal=dict(ramp("f2ffb8", "b8ec58", "7cc43c", "3f8a34", "173a22"), o=P.INK, w=rgba("ffffff"), b=rgba("e8dcb8"), B=rgba("a89a70")),
        rows=["......5555......", "....55112255....", "..551112222255..", ".51111222222235.", ".5111222212222 5."[:16], "5111222222222335", "51122222b2212335", "512222222Bb22335", "5222122222bB3345", "5222222222223345", ".53222222233345.", "..555555555555.."],
        eyes=(3, 5, ["oo..oo", "wo..wo", "oo..oo"])),
    # a crust, and what is under it
    "magma_blob": dict(
        pal=dict(ramp("ffe99a", "ff9a3a", "d8481c", "6a2a24", "2a1416"), o=rgba("fff6d2"), w=rgba("ffffff"), c=rgba("4a3034"), C=rgba("6e4a4c")),
        rows=["......5555......", "....55CCCC55....", "..55CCCcccccc55..", ".5CCccccc2cccc5.", ".5Cccc2cc22ccc5.", "5CCccc22cc2cccc5", "5Ccc2cc2222cc2c5", "5cc22ccc22ccc225", "52222cc2222c2225", "5122222112222235", ".51112222222335.", "..555555555555.."],
        eyes=(3, 4, ["oo..oo", "oo..oo", ".o..o."])),
    "inkblot": dict(
        pal=dict(ramp("8a94d8", "3c4688", "252c60", "171b40", "0a0c1e"), w=rgba("ffffff"), o=rgba("0a0c1e")),
        rows=["..........55....", ".55...55..515...", "5125.51155.55...", ".5551122235.....", "..511222222355..", ".5112222222223 5"[:16], ".5122222222222335", "512222222222 2335", "5122222222222335", "5222222222223345", ".5522222223345 5."[:16], "...5555555555..."],
        eyes=(3, 6, ["ww..ww", "wo..wo", "ww..ww"])),
    "gloomling": dict(
        pal=dict(ramp("8c84b8", "464068", "282340", "17132a", "08060f"), w=rgba("ffffff"), o=rgba("08060f"), y=rgba("ffe99a")),
        rows=["......5..5......", "..5..515525..5..", ".525552222255525", "..55122222235 5."[:16], ".51122222222335.", "5512222222222355", "5122222222222335", "5122222222222345", "5522222222223455", ".52222222223345.", "553222323334455.", ".5.55.555.555.5."],
        eyes=(3, 5, ["yy..yy", "yo..yo", "yy..yy"])),
    "frostling": dict(
        pal=dict(ramp("ffffff", "dcf0fc", "a8d0ec", "709cc8", "2e4c80"), w=rgba("ffffff"), o=rgba("1e2c50"), n=rgba("ffb0c8")),
        rows=["...5...5...5....", "..515.515.525...", "..5125125 5235.."[:16], ".51112112222235.", ".51111222222235.", "5111122222222335", "5111222222222335", "5112222222222345", "5122222222223345", ".52222222223345.", ".55222222233 55."[:16], "..555555555555.."],
        eyes=(3, 5, ["oo..oo", "wo..wo", "oo..oo"])),
}
for _b in BLOBS.values():
    _b["rows"] = tidy(_b["rows"], 16)


def blob(eid, pose):
    k = BLOBS[eid]
    rows = list(k["rows"])
    p = Pix(W, H)
    lift = 0
    if pose in (1, "wind"):
        # down in a heap: a row less in the middle, a bit wider
        cut = 1 if pose == 1 else 3
        rows = rows[:4] + rows[4 + cut:]
        rows = [r[:7] + r[7] * (1 if pose == 1 else 2) + r[7:9] + r[9] * (1 if pose == 1 else 2) + r[9:] for r in rows]
    elif pose == "act":
        rows = rows[:4] + rows[4:6] + rows[4:]
        rows = [r[:5] + r[6:10] + r[11:] if len(r.strip(".")) > 9 else r[1:15] for r in rows]
        lift = 5
    w = max(len(r) for r in rows)
    x, y = CX - w // 2, GROUND - len(rows) - lift
    p.grid(rows, k["pal"], x, y)
    ex, ey, eyes = k["eyes"]
    down = {1: 0, "wind": 0, "act": 1}.get(pose, 0)
    p.grid(eyes, k["pal"], x + ex + (0 if pose != "wind" else 1), y + ey - (1 if pose == "wind" else 0) + down)
    if eid == "acid_blob":
        for (bx, by) in ((x + 12, y - 2), (x + 10, y - 4)) if pose != 1 else ((x + 12, y - 3), (x + 9, y - 2)):
            p.set(bx, by, k["pal"]["2"])
    if eid == "magma_blob" and pose in (0, "act"):
        for (bx, by) in ((x + 3, y - 2), (x + 11, y - 3), (x + 8, y - 5)):
            p.set(bx, by, k["pal"]["2"])
    return p


FROG = [
    "..5555....5555..", ".51GG15..51GG15.", ".5GoG25555GoG25.", "511222222222223 5", "5112222222222233 5"[:17], "52222222222222335", "55555555555555533 5"[:17], "5bbbbbbbbbbbb5335", ".5bbbbbbbbbb53345", "..5555bbbb553345.", ".5225.5555.52235.", "55555.....555555.",
]


def frog(pose):
    pal = dict(ramp("d4ec8a", "8cb848", "5e8a38", "3a602e", "1a2c1c"), G=rgba("ffd45a"), o=P.INK, b=rgba("ece8b8"))
    p = Pix(W, H)
    rows = tidy(FROG, 17)
    if pose in (1, "wind"):
        rows = rows[:4] + rows[5 if pose == 1 else 6:]
    lift = 0
    if pose == "act":
        rows = rows[:-2] + [".522.......2235..", "522.........2235.", "55...........55.."]
        lift = 5
    p.grid(rows, pal, CX - 8, GROUND - len(rows) - lift)
    for (x, y) in ((5, 5), (9, 4), (12, 5)):
        if y < len(rows) - 5:
            p.set(CX - 8 + x, GROUND - len(rows) - lift + y - (1 if pose in (1, "wind") else 0), pal["3"])
    return p


KINDS = {}
for _names, _draw in ((HOUNDS, hound), (BEETLES, beetle), (SPIDERS, crawler), (WISPS, wisp), (BLOBS, blob)):
    for _n in _names:
        KINDS[_n] = (lambda pose, n=_n, d=_draw: d(n, pose))
KINDS["bogfrog"] = frog
POSES = (0, 1, "wind", "act", "w0", "w1", "w2", "w3")
WALKERS = tuple(HOUNDS) + tuple(BEETLES) + tuple(SPIDERS)


def picture(eid, pose):
    return KINDS[eid](pose)
