"""The one boss of the long stories: the last of the grey. It has nothing of its own, not even a shape. What
there is of it is fog, with a gap in the middle the size of a person, and a few things it has been
holding on to, half rubbed out.
"""
import math

from px import Pix, rgba, hash2, smooth_noise
import palette as P

INK = P.INK


def ramp(*hexes):
    return [rgba(h) for h in hexes]


FOG = ramp("4a485c", "6a687c", "8c8a9c", "adabbb", "cecdd8", "ecebf2")
PENCIL = rgba("ffffff")
LINE = rgba("4e4a66")
SOFT = rgba("7c7890")
# the only colours it has: everybody's, and it keeps them where a person would keep a heart
KEPT = ramp("241e50", "4a3a86", "8a5096", "d0708a", "f4a86c", "ffe2a0")
BAYER = ((0, 8, 2, 10), (12, 4, 14, 6), (3, 11, 1, 9), (15, 7, 13, 5))

# things somebody used to know the name of, each drawn with one line and then rubbed at
DOODLES = {
    "chair": [((0, 0), (0, 12)), ((0, 7), (6, 7)), ((6, 7), (6, 12)), ((0, 3), (3, 3))],
    "door": [((0, 14), (0, 3)), ((0, 3), (3, 0)), ((3, 0), (6, 0)), ((6, 0), (9, 3)), ((9, 3), (9, 14)), ((0, 14), (9, 14)), ((7, 8), (7, 9))],
    "kettle": [((2, 3), (9, 3)), ((2, 3), (1, 9)), ((9, 3), (10, 9)), ((1, 9), (10, 9)), ((10, 5), (13, 3)), ((3, 1), (8, 1)), ((3, 1), (2, 3)), ((8, 1), (9, 3))],
    "key": [((0, 1), (2, 0)), ((2, 0), (4, 1)), ((4, 1), (4, 3)), ((4, 3), (2, 4)), ((2, 4), (0, 3)), ((0, 3), (0, 1)), ((4, 2), (12, 2)), ((10, 2), (10, 5)), ((12, 2), (12, 4))],
    "bee": [((1, 4), (7, 4)), ((1, 4), (2, 6)), ((2, 6), (6, 6)), ((6, 6), (8, 5)), ((8, 5), (7, 4)), ((3, 3), (2, 0)), ((2, 0), (5, 3)), ((4, 4), (4, 6))],
    "cup": [((0, 0), (7, 0)), ((0, 0), (1, 6)), ((7, 0), (6, 6)), ((1, 6), (6, 6)), ((7, 1), (9, 2)), ((9, 2), (7, 4))],
}


def doodle(p, name, x, y, seed):
    for (a, b) in DOODLES[name]:
        n = int(max(abs(a[0] - b[0]), abs(a[1] - b[1]), 1))
        for i in range(n + 1):
            px = int(round(x + a[0] + (b[0] - a[0]) * i / n))
            py = int(round(y + a[1] + (b[1] - a[1]) * i / n))
            h = hash2(px - int(x), py - int(y), seed)
            if h > 0.12:
                p.set(px, py, LINE if h > 0.4 else SOFT)


def last_grey(pose):
    b = {0: 0.0, 1: 0.55, 2: 1.0, 3: 0.55}.get(pose, 0.0)
    act, wind = pose == "act", pose == "wind"
    turn = {0: 0.0, 1: 1.0, 2: 2.0, 3: 3.0}.get(pose, 1.5) * math.pi / 2
    w, h = 116, 106
    p = Pix(w, h)
    cx, g = 58, 100
    lift = 2 if act else -2 if wind else b * 1.2
    wide = 1.16 if act else 0.86 if wind else 1 + b * 0.03
    # a bank of fog: where it is thick, and strands of it that go off and come to nothing
    blobs = [(0, 74, 34, 20), (-18, 82, 24, 13), (19, 82, 24, 13), (0, 52, 25, 22), (-4, 32, 18, 17), (6, 28, 16, 16), (0, 18, 12, 10)]
    strands = []
    for side in (-1, 1):
        for k in range(4):
            if act:
                pts = [(side * 16, 34 + k * 11), (side * 34, 24 + k * 13), (side * 56, 30 + k * 12)]
            elif wind:
                pts = [(side * 14, 34 + k * 9), (side * 28, 20 + k * 9), (side * 24, 4 + k * 8)]
            else:
                pts = [(side * 16, 36 + k * 11), (side * 31, 42 + k * 11 + b * 2), (side * (40 + k * 2), 58 + k * 9 + b * 3)]
            strands.append((pts, 7.5 - k * 1.1))

    def thick(x, y):
        d = 0.0
        for i, (bx, by, rx, ry) in enumerate(blobs):
            q = ((x - cx - bx * wide - math.sin(turn + i * 1.3) * 1.5) / (rx * wide)) ** 2 + ((y - by - lift * (1 - by / 110.0)) / ry) ** 2
            if q < 1:
                d = max(d, (1 - q) ** 0.7)
        for i, (pts, r) in enumerate(strands):
            for t in range(13):
                t = t / 12.0
                sx = cx + (1 - t) ** 2 * pts[0][0] + 2 * t * (1 - t) * pts[1][0] + t * t * pts[2][0]
                sy = (1 - t) ** 2 * pts[0][1] + 2 * t * (1 - t) * pts[1][1] + t * t * pts[2][1] + math.sin(turn + t * 5 + i) * 1.6
                rr = r * (1 - t * 0.72)
                q = ((x - sx) ** 2 + ((y - sy) * 1.25) ** 2) / (rr * rr)
                if q < 1:
                    d = max(d, (1 - q) * 0.75 * (1 - t * 0.45))
        n = smooth_noise(x + turn * 2.2, y * 1.7, 7, 5) * 0.65 + smooth_noise(x * 1.9 - turn * 1.4, y * 3.0, 6, 9) * 0.35
        return d * (0.55 + n * 0.9) if d > 0 else 0.0
    field = [[thick(x, y) for x in range(w)] for y in range(h)]
    hy = 36 + lift * 0.7

    def gap(x, y):
        dx = x + 0.5 - cx
        t = (y - (hy + 9)) / 36.0
        return (dx / 6.6) ** 2 + ((y - hy) / 7.8) ** 2 < 1 or abs(dx) < 3 and hy + 5 < y < hy + 11 or \
            0 < t < 1 and abs(dx) < (4.4 + min(1, t * 6) * 5.8 + t * 2.0) * (1 if t < 0.8 else 1 - (t - 0.8) * 0.4)
    for y in range(h):
        for x in range(w):
            d = field[y][x]
            if d <= 0.05 or gap(x, y):
                continue
            edge = BAYER[y % 4][x % 4] / 16.0
            if d < 0.1 + edge * 0.24:
                continue
            up = field[max(0, y - 2)][max(0, x - 2)]
            k = 1.5 + d * 2.6 + (d - up) * 5.0 + 0.6 * math.sin(y * 0.55 + smooth_noise(x, y, 9, 2) * 7)
            k = max(0.0, min(5.0, k))
            i = int(k + edge * 0.9)
            p.set(x, y, FOG[max(0, min(5, i))][:3] + (int(max(120, min(255, 90 + d * 420))),))
    # the gap has a bright edge, as if there were a lamp on somewhere behind it
    for y in range(h):
        for x in range(w):
            if gap(x, y):
                t = (y - hy) / 46.0
                q = max(0.0, min(4.99, (t + 0.16) * 4.6))
                i = int(q + (BAYER[y % 4][x % 4] / 16.0 - 0.5) * 0.9)
                p.p[x, y] = KEPT[max(0, min(5, i))]
                if hash2(x, y, 7) > 0.975 and t < 0.5:
                    p.p[x, y] = PENCIL
                for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if not gap(x + dx, y + dy) and 0 <= x + dx < w and 0 <= y + dy < h and field[y + dy][x + dx] > 0.05:
                        p.set(x + dx, y + dy, PENCIL if dx < 0 or dy < 0 else FOG[4])
    # what it has been holding on to all this time
    for i, (name, x, y) in enumerate((("kettle", 26, 60), ("chair", 80, 48), ("door", 78, 70), ("key", 28, 82), ("bee", 52, 12), ("cup", 34, 40))):
        push = (9 if x > cx else -9) if act else (-4 if x > cx else 4) if wind else 0
        if name == "bee":
            push = 0
        doodle(p, name, x + push + math.sin(turn + i * 2.1) * 2, y + lift + math.cos(turn * 0.9 + i) * 1.5, i)
    return p, cx, g


def b_grey(p, f):
    """A letter that used to belong to somebody."""
    r = 3.8 if f == 0 else 3.3
    p.ellipse(5, 5, r, r, rgba("8a889c"))
    p.ellipse(4.6, 4.6, r - 1.2, r - 1.2, rgba("c2c0ce"))
    for (x, y) in (((4, 3), (4, 4), (4, 5), (4, 6), (5, 6), (6, 6)) if f == 0 else ((4, 3), (5, 3), (6, 3), (5, 4), (5, 5), (5, 6))):
        p.set(x, y, rgba("ffffff"))
    p.outline(rgba("3c3a4c"))
