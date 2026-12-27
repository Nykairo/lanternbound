"""An easel for whole scenes: skies, light, hills and clouds are mixed in fine colours and then laid down in
few tones with an ordered dither, the same way the game paints the sky past the edge of an island. Houses,
trees and people are the ones from the maps, put on top with the light of the scene on them.
"""
import math

import numpy as np
from PIL import Image

from clay import hashes, noise
from px import Pix, mix, rgba
import palette as P

BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]])


def rgb(c):
    c = rgba(c) if isinstance(c, str) else c
    return np.array(c[:3], dtype=float)


def soft(x, y, scale, seed=0):
    """Two sheets of noise on different slants, so nothing lines up with the picture."""
    a = noise(x * 0.8 - y * 0.6 + 500, x * 0.6 + y * 0.8 + 500, scale, seed)
    b = noise(x * 0.6 + y * 0.8 + 811, y * 0.6 - x * 0.8 + 900, scale * 0.83, seed + 7919)
    return np.clip(0.5 + (a + b - 1) * 0.72, 0, 1)


def across(stops, t):
    """Colours along a row of stops, t from 0 to 1 (any shape)."""
    stops = np.array([rgb(s) for s in stops])
    at = np.clip(t, 0, 0.99999) * (len(stops) - 1)
    i = at.astype(int)
    f = (at - i)[..., None]
    return stops[i] * (1 - f) + stops[i + 1] * f


class Easel:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.y, self.x = (a + 0.5 for a in np.mgrid[0:h, 0:w].astype(float))
        self.c = np.zeros((h, w, 3))

    # --- light and air ------------------------------------------------------------------------

    def sky(self, stops, y1=None, streaks=0.0, seed=7, wide=26):
        """From the top of the picture to y1. Streaks of cloud take their colour from further down."""
        t = self.y / (y1 or self.h)
        if streaks:
            n = soft(self.x * 0.3, self.y * 2.6, wide, seed) * 0.7 + soft(self.x * 0.5, self.y * 3, wide * 0.42, seed + 1) * 0.3
            t = t + streaks * (np.clip((n - 0.54) * 9, 0, 1) * 0.6 + np.clip((n - 0.66) * 9, 0, 1) * 0.6)
        self.c = across(stops, t)

    def band(self, colour, much, slant=0.42, wide=0.3, seed=9, at=0.5):
        """A river of stars from one corner to the other."""
        off = (self.x - self.w * 0.5) * slant + (self.y - self.h * at)
        b = np.clip(1 - np.abs(off + 26 * (soft(self.x, self.y, 60, seed) - 0.5)) / (self.h * wide), 0, 1)
        self.wash(colour, b * b * (0.35 + 0.65 * soft(self.x, self.y, 23, seed + 1)) * much)

    def wash(self, colour, much):
        """Mixes a colour in, by a share for every pixel."""
        self.c = self.c + (rgb(colour) - self.c) * np.clip(much, 0, 1)[..., None]

    def glow(self, cx, cy, rx, ry, colour, much=0.8, power=2.0, where=None):
        d = np.sqrt(((self.x - cx) / rx) ** 2 + ((self.y - cy) / ry) ** 2)
        k = np.clip(1 - d, 0, 1) ** power * much
        self.wash(colour, k if where is None else k * where)

    def rays(self, cx, cy, colour, much, seed=5, long=90, count=14):
        """Fingers of light fanning out from a point."""
        a = np.arctan2(self.y - cy, self.x - cx)
        d = np.hypot(self.x - cx, self.y - cy)
        n = noise(a * count + 40, np.zeros_like(a), 1.0, seed)
        self.wash(colour, np.clip((n - 0.45) * 3, 0, 1) * np.clip(1 - d / long, 0, 1) * much)

    def stars(self, count, y1, seed, much=1.0):
        for i in range(count):
            h = hashes(np.array([i, i, i]), np.array([1, 2, 3]), seed)
            x, y = int(h[0] * self.w), int(h[1] * y1)
            if y >= self.h:
                continue
            fade = max(0.0, 1 - y / y1) ** 0.5
            col = rgb("ffe6b8" if i % 7 == 0 else "e8ecff")
            self.c[y, x] += (col - self.c[y, x]) * min(1, h[2] ** 2 * 1.1 * much * fade + 0.05)
            if h[2] > 0.95 and 0 < x < self.w - 1 and 0 < y < self.h - 1:
                for (dx, dy) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    self.c[y + dy, x + dx] += (col - self.c[y + dy, x + dx]) * 0.35 * much * fade

    def disc(self, cx, cy, r, inner="fff6d2", outer="ffd27a"):
        d = np.hypot(self.x - cx, self.y - cy) / r
        on = d <= 1
        self.c[on] = across([inner, inner, outer], np.clip(d * 1.1 - (cy - self.y) / r * 0.15, 0, 1))[on]

    # --- land ---------------------------------------------------------------------------------

    def land(self, top, ramp, seed=1, mid=2.0, look=None, rim=0.0, mist=None, thick=0.0, deep=40.0, grain=0.5, size=5.0, fall=1.2):
        """Ground below a line. top is a y for every column; the edge catches the light by 'rim'."""
        top = np.asarray(top, dtype=float)
        depth = self.y - top[None, :]
        on = depth >= 0
        slope = np.gradient(top)
        k = mid + rim * np.clip(1.4 - depth * 0.7, 0, 1) + (soft(self.x, self.y * 1.7, size, seed) - 0.5) * 2 * grain
        k = k - np.clip(depth / deep, 0, 1) * fall + np.clip(-slope, -1, 1)[None, :] * np.clip(1 - depth / 8, 0, 1) * 0.4
        if look is not None:
            k = k + look(self.x, depth)
        k = np.round(np.clip(k, 0, len(ramp) - 1.001) * 3) / 3
        c = across(ramp, k / (len(ramp) - 1))
        if mist is not None and thick:
            c = c + (rgb(mist) - c) * np.clip(thick * np.clip(depth / deep, 0, 1), 0, 1)[..., None]
        self.c[on] = c[on]
        return on

    # --- done -----------------------------------------------------------------------------------

    def done(self, levels=30, spread=1.0):
        """Few tones per colour, with the steps between them dithered."""
        step = 255.0 / levels
        t = (np.tile(BAYER, (self.h // 4 + 1, self.w // 4 + 1))[:self.h, :self.w] + 0.5) / 16 - 0.5
        q = np.floor(self.c / step + 0.5 + t[..., None] * spread) * step
        q = np.clip(q, 0, 255).astype(np.uint8)
        p = Pix(self.w, self.h)
        p.img = Image.fromarray(np.dstack([q, np.full((self.h, self.w), 255, np.uint8)]), "RGBA").copy()
        p.p = p.img.load()
        return p


# --- lines for the land --------------------------------------------------------------------------

def rolling(w, base, *waves):
    """A ridge made of sines: (height, length, shift)."""
    x = np.arange(w) + 0.5
    return base - sum(a * np.sin(x / length * math.tau + shift) for (a, length, shift) in waves)


def crowns(top, seed, small, big, dense=0.6, x0=0, x1=None):
    """The same ridge with a wood on it: round heads of trees along the edge, standing so close that they touch."""
    top = np.array(top, dtype=float)
    w = len(top)
    x1 = w if x1 is None else x1
    xs = np.arange(w) + 0.5
    # where the wood is thick, where it thins out, and where there is none
    much = np.clip((soft(xs, xs * 0 + 3, 46, seed) - (0.62 - dense * 0.5)) * 6, 0, 1)
    much = much * np.clip((xs - x0) / 14, 0, 1) * np.clip((x1 - xs) / 14 if x1 < w else np.ones(w), 0, 1)
    out = top.copy()
    for (r0, r1, sink, k) in ((big * 0.7, big, 0.1, 0), (small, big * 0.75, 0.5, 1)):
        x, i = float(x0), 0
        while x < x1:
            h = hashes(np.array([i, i]), np.array([1, 2]), seed + k)
            r = r0 + (r1 - r0) * h[0]
            cx = min(w - 1, max(0, x))
            m = much[int(cx)]
            if m > 0.05:
                d = 1 - ((xs - cx) / r) ** 2
                line = top[int(cx)] - r * (1 - sink) * m - np.sqrt(np.clip(d, 0, None)) * r * 0.85 * m
                out = np.where(d > 0, np.minimum(out, line), out)
            x += r * (0.95 + 0.35 * h[1])
            i += 1
    # nothing drops straight down between two trees
    floor = top - small * 1.1 * much
    return np.minimum(out, floor)


def pines(top, seed, small, big, dense=0.6, x0=0, x1=None):
    """The same with firs: narrow and pointed."""
    top = np.array(top, dtype=float)
    out = top.copy()
    w = len(top)
    xs = np.arange(w)
    x, i = float(x0), 0
    while x < (x1 if x1 is not None else w):
        h = hashes(np.array([i, i, i]), np.array([1, 2, 3]), seed)
        tall = small + (big - small) * h[0]
        if h[1] < dense:
            cx = int(min(w - 1, x))
            peak = top[cx] - tall
            away = np.abs(xs - cx)
            line = peak + away * 2.4 - (away % 2) * 1.2
            out = np.minimum(out, np.where(away < tall * 0.42, line, out))
        x += tall * 0.4 + 1
        i += 1
    return out


# --- putting finished sprites into a scene ---------------------------------------------------------

def lit(img, shade, much, sun=None, side=1, warm=0.7, keep=None):
    """A sprite in the light of the scene: pulled toward the shade colour, with a warm edge on one side.

    side: 1 = the light comes from the right, -1 = from the left, 0 = from right behind (both edges)
    keep: colours brighter than this keep their own light (windows, lanterns)
    """
    src = img.convert("RGBA")
    out = src.copy()
    s, o = src.load(), out.load()
    w, h = src.size

    def solid(x, y):
        return 0 <= x < w and 0 <= y < h and s[x, y][3] > 100

    for y in range(h):
        for x in range(w):
            c = s[x, y]
            if not c[3]:
                continue
            if keep is not None and c[0] > keep and c[0] - c[2] > 60 and c[1] > 120:
                continue
            q = mix(c, shade[:3] + (c[3],), much)
            if sun is not None:
                edge = 0.0
                if side >= 0 and not solid(x + 1, y):
                    edge = warm
                if side <= 0 and not solid(x - 1, y):
                    edge = max(edge, warm)
                if not solid(x, y - 1):
                    edge = max(edge, warm * 0.75)
                if edge:
                    q = mix(q, sun[:3] + (c[3],), edge)
            o[x, y] = q
    return out


def put(p, img, x, y, flip=False, scale=None):
    """Pastes with the middle of the sprite's bottom edge at (x, y)."""
    if flip:
        img = img.transpose(Image.FLIP_LEFT_RIGHT)
    if scale:
        img = img.resize((max(1, round(img.size[0] * scale)), max(1, round(img.size[1] * scale))), Image.NEAREST)
    layer = Image.new("RGBA", p.img.size, (0, 0, 0, 0))
    layer.paste(img, (int(round(x - img.size[0] / 2)), int(round(y - img.size[1] + 1))))
    p.img.alpha_composite(layer)
    p.p = p.img.load()


def halo(p, cx, cy, rx, ry, colour, much=0.6, power=2.0):
    """Light laid over what is there already, dithered like everything else."""
    r, g, b = colour[:3]
    for y in range(max(0, int(cy - ry)), min(p.h, int(cy + ry) + 1)):
        for x in range(max(0, int(cx - rx)), min(p.w, int(cx + rx) + 1)):
            d = math.hypot((x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry)
            if d >= 1:
                continue
            k = (1 - d) ** power * much
            k = math.floor(k * 10 + (BAYER[y & 3][x & 3] + 0.5) / 16) / 10
            if k > 0:
                c = p.p[x, y]
                k = min(1.0, k)
                p.p[x, y] = (int(c[0] + (r - c[0]) * k), int(c[1] + (g - c[1]) * k), int(c[2] + (b - c[2]) * k), c[3])


def flame(p, x, y, glow=9, much=0.65):
    """A lantern a long way off: a few bright pixels and the air around them."""
    halo(p, x + 0.5, y + 0.5, glow, glow * 0.85, P.LANTERN[3], much)
    p.set(x, y, P.LANTERN[5])
    p.set(x, y + 1, P.LANTERN[4])
