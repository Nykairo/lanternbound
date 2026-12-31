"""What drifts past the edge of the islands: clouds in three sizes and other islands, far away."""
import math

from px import Pix, rgba, mix, smooth_noise
import aloft
import palette as P
from aloft import step
from houses import tone, ramp

DAY = ramp("9cc0de", "bcd8ec", "dcebf6", "f2f8fc", "ffffff")
DARK = ramp("1a1434", "241c46", "32285c", "423674", "57498e")


# the heads of the three clouds, from the back of the heap to the front: across, down, how big
HEADS = (
    (46, 18, (((15, 9.5, 5.2), (25, 8.4, 6), (34, 10.5, 4.8)), ((8, 13, 4), (19, 14, 4.5), (30, 13.5, 5), (39, 14, 3.4)))),
    (74, 27, (((18, 15, 7), (32, 12.5, 8.8), (47, 13.5, 8.4), (60, 17.5, 6)), ((10, 20.5, 6), (26, 21, 7), (42, 20.5, 8), (57, 22, 6), (66, 22, 4)))),
    (112, 38, (((24, 21, 10), (43, 17, 12.2), (66, 16, 12), (87, 21, 10)), ((14, 28, 8), (33, 27.5, 10), (55, 26, 12), (77, 27.5, 10), (97, 28, 8)),
               ((24, 34, 6.5), (46, 34, 7.5), (69, 35, 6.5), (87, 34, 6.5)))),
)


def far_isle(w, seed, what):
    """Another island a long way off: turf that laps over blocks of rock, something standing on it, and the air in between."""
    up = 22
    deep = int(w * 0.62)
    p = Pix(w, up + deep + 6)
    grass, rock = ramp("2c5c3a", "3f7f44", "5da54a", "86c45a", "b4dc7c"), ramp("33263a", "4c3a4a", "6a5258", "8a6e66", "ac907c")
    top = []
    for x in range(w):
        side = math.sin((x + 0.5) / w * math.pi)
        top.append(up + int(round((1 - side ** 0.6) * 4 - (smooth_noise(x, 1, w / 3.0, seed) - 0.5) * 2 * side)))
    ground = lambda x: top[max(0, min(w - 1, int(x)))]
    aloft.ribs(p, 1, w - 2, lambda x: ground(x) + 2, deep, rock, seed, 5.0 + w / 18.0, None, 0, 2.0)
    for x in range(w):
        for d in range(3):
            p.set(x, top[x] + d, step(grass, 3.6 - d * 0.7 - x / w * 0.6))
    aloft.drape(p, 0, w - 1, lambda x: ground(x) + 3, grass, seed + 3, 3.6, rock[0])

    def small_tree(x, r):
        y = ground(x)
        p.vline(x, y - 4, y, P.WOOD[1])
        p.vline(x + 1, y - 2, y, P.WOOD[0])
        for (hx, hy, hr) in ((-r * 0.5, 0.6, r * 0.7), (r * 0.6, 0.8, r * 0.62), (0, -r * 0.4, r * 0.86)):
            for yy in range(-r - 2, r + 2):
                for xx in range(-r - 2, r + 3):
                    u, v = (xx - hx) / (hr + 0.3), (yy - hy) / (hr * 0.9 + 0.3)
                    if u * u + v * v <= 1:
                        p.set(x + xx, y - 4 - r + yy, step(P.LEAF, 3.4 - u * 0.8 - v * 1.2, 1))

    if what == "trees":
        for (t, r) in ((0.24, 4), (0.8, 3), (0.6, 5), (0.42, 3)):
            small_tree(int(w * t), r)
    elif what == "house":
        x = int(w * 0.34)
        y = ground(x + 6)
        p.rect(x, y - 6, 15, 7, P.SAND[4])
        p.rect(x + 9, y - 6, 6, 7, P.SAND[3])
        for xx in (0, 7, 14):
            p.vline(x + xx, y - 6, y, P.WOOD[2])
        for k in range(8):
            inset = k // 2
            for xx in range(-1 + inset, 16 - inset):
                p.set(x + xx, y - 6 - k, step(P.RED, 3.4 - xx / 16.0 * 1.2 + (0.8 if k == 7 else 0) - (0.6 if k % 2 else 0) - (0.8 if k == 0 else 0)))
        p.rect(x + 9, y - 3, 3, 4, P.WOOD[1])
        p.rect(x + 3, y - 4, 2, 2, P.LANTERN[4])
        p.rect(x + 11, y - 17, 3, 5, P.STONE[3])
        p.hline(x + 11, x + 13, y - 17, P.STONE[5])
        small_tree(int(w * 0.8), 4)
        small_tree(int(w * 0.16), 3)
    elif what == "tower":
        x = int(w * 0.52)
        y = ground(x + 3)
        for yy in range(13):
            for xx in range(7):
                p.set(x + xx, y - yy, step(P.STONE, 4.4 - xx * 0.36 - (0.6 if (yy % 3 == 0) else 0)))
        for k in range(8):
            half = 4.6 * (1 - k / 8.0)
            for xx in range(-int(half), int(half) + 1):
                p.set(x + 3 + xx, y - 13 - k, step(P.VIOLET, 3.6 - (xx + half) / max(1.0, half) * 0.9))
        p.rect(x + 3, y - 9, 2, 3, P.LANTERN[4])
        p.rect(x + 2, y - 3, 3, 4, P.WOOD[1])
        small_tree(int(w * 0.24), 4)
    haze = rgba("a8cfe8")
    for y in range(p.h):
        for x in range(w):
            c = p.p[x, y]
            if c[3]:
                p.p[x, y] = mix(c, haze, 0.4)[:3] + (255,)
    return p


def held_sun():
    """One sunset, held for a thousand years: a sun as wide as a village, standing on the edge of the world."""
    w, h, r = 300, 176, 82
    p = Pix(w, h)
    cx, cy = w / 2.0, h - 26.0
    disc = ramp("ffb24a", "ffc864", "ffdc84", "ffeeb0", "fffbe4", "ffffff")
    for y in range(h):
        for x in range(w):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            # bars of cloud that stopped halfway across it
            bar = smooth_noise(x * 0.10 + 40, y * 1.0, 4.2, 9) + smooth_noise(x * 0.24, y * 1.7, 4, 5) * 0.35
            low = max(0.0, min(1.0, (dy + r * 0.5) / (r * 0.9)))
            if d < r:
                k = 4.9 - (d / r) ** 2 * 1.9 - low * 1.7
                if bar > 0.98 - low * 0.16:
                    k -= 1.8
                p.set(x, y, tone(disc, k))
                if d > r - 1.6:
                    p.set(x, y, rgba("fff0b8"))
            else:
                a = math.atan2(dy, dx)
                ray = 0.72 + 0.28 * math.sin(a * 17 + 0.6) * math.sin(a * 7 + 1.4)
                k = max(0.0, 1 - (d - r) / 62.0) ** 1.6 * ray
                k = math.floor(k * 9 + ((x + y * 2) % 4) / 4.0) / 9
                if k > 0:
                    p.set(x, y, mix(rgba("ff9a4a"), rgba("ffe9a8"), k)[:3] + (int(210 * k),))
    return p


def build(sprites):
    sprites["sky.heldsun"] = (held_sun().img, 0, 0)
    for i, (w, h, heads) in enumerate(HEADS):
        sprites["sky.cloud%d" % i] = (aloft.cumulus(w, h, heads, DAY, 11 + i * 7).img, 0, 0)
        sprites["sky.dark%d" % i] = (aloft.cumulus(w, h, heads, DARK, 13 + i * 5).img, 0, 0)
    for i, (w, what) in enumerate(((38, "trees"), (54, "house"), (30, "tower"))):
        sprites["sky.isle%d" % i] = (far_isle(w, 3 + i * 4, what).img, 0, 0)
