"""A small sculptor for the big creatures. Balls, limbs, cloth and plates are put together in depth, lit
from the upper left like everything else, cut into a few flat tones, and get a dark line wherever one part
lies in front of another. What comes out is ordinary pixel art; eyes and sparks are drawn on top by hand.
"""
import math

import numpy as np

from px import Pix, mix
import palette as P

LIGHT = (-0.50, -0.66, 0.56)
INK = P.INK


def hashes(x, y, seed=0):
    """hash2 for whole arrays."""
    x = np.asarray(np.floor(x), dtype=np.int64)
    y = np.asarray(np.floor(y), dtype=np.int64)
    h = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    h ^= h >> 16
    return (h & 0xFFFFFF) / float(0x1000000)


def noise(x, y, scale, seed=0):
    fx, fy = x / scale, y / scale
    x0, y0 = np.floor(fx), np.floor(fy)
    tx, ty = fx - x0, fy - y0
    tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
    a = hashes(x0, y0, seed) * (1 - tx) + hashes(x0 + 1, y0, seed) * tx
    b = hashes(x0, y0 + 1, seed) * (1 - tx) + hashes(x0 + 1, y0 + 1, seed) * tx
    return a * (1 - ty) + b * ty


# --- surfaces: each takes the x and y of every pixel and says how much lighter or darker it gets ---------

def fur(angle=0.0, much=0.9, seed=1, long=6.0, wide=1.7):
    ca, sa = math.cos(angle), math.sin(angle)

    def look(x, y):
        return (noise((x * ca + y * sa) / long * wide, -x * sa + y * ca, wide, seed) - 0.5) * 2 * much
    return look


def rough(much=0.7, scale=3.0, seed=2):
    return lambda x, y: (noise(x, y, scale, seed) - 0.5) * 2 * much


def scales(much=0.9, wide=4, tall=3, seed=3):
    def look(x, y):
        row = np.floor(y / tall)
        xx = x + (row % 2) * wide / 2.0
        dx = (xx % wide) - wide / 2.0
        dy = y % tall
        rim = dy + np.abs(dx) * 0.7 > tall * 0.9
        return np.where(rim, -much, 0.25) + (hashes(np.floor(xx / wide), row, seed) - 0.5) * 0.5
    return look


def plates(much=0.9, tall=6, shift=0):
    """Bands of armour or segments of a body, dark in the joints and lit just below them."""
    def look(x, y):
        dy = np.floor(y + shift) % tall
        return np.where(dy == 0, -much * 1.4, np.where(dy == 1, much * 0.6, 0))
    return look


def both(*looks):
    return lambda x, y: sum(f(x, y) for f in looks)


class Roomy(Pix):
    """A picture with some space on every side: (0, 0) lies that far inside it."""

    def __init__(self, w, h, room):
        super().__init__(w, h)
        self.room = room

    def set(self, x, y, c):
        super().set(x + self.room, y + self.room, c)

    def get(self, x, y):
        return super().get(x + self.room, y + self.room)

    def put(self, x, y, c):
        """Straight onto the paper, without asking how clear the colour is."""
        x, y = x + self.room, y + self.room
        if 0 <= x < self.w and 0 <= y < self.h:
            self.p[x, y] = c


class Clay:
    # how much more there is on every side than was asked for, for whoever spreads their wings
    ROOM = 0

    def __init__(self, w, h, steps=2):
        room = self.ROOM
        self.inner = w, h
        w, h = w + room * 2, h + room * 2
        self.w, self.h, self.steps = w, h, steps
        self.y, self.x = (a + 0.5 - room for a in np.mgrid[0:h, 0:w].astype(float))
        self.z = np.full((h, w), -1e6)
        self.k = np.zeros((h, w))
        self.mat = np.full((h, w), -1, dtype=int)
        self.part = np.full((h, w), -1, dtype=int)
        self.ramps = []
        self.parts = 0

    # --- putting it down ---------------------------------------------------------------------

    def _lay(self, mask, z, k, ramp, look, part):
        if part is None:
            self.parts += 1
            part = self.parts
        if ramp not in self.ramps:
            self.ramps.append(ramp)
        if look is not None:
            k = k + look(self.x, self.y)
        on = mask & (z > self.z)
        self.z[on] = z[on]
        self.k[on] = np.broadcast_to(k, on.shape)[on]
        self.mat[on] = self.ramps.index(ramp)
        self.part[on] = part
        return part

    @staticmethod
    def _light(nx, ny, nz):
        return nx * LIGHT[0] + ny * LIGHT[1] + nz * LIGHT[2] - LIGHT[2]

    def ball(self, cx, cy, rx, ry, ramp, z=0.0, rz=None, turn=0.0, mid=2.8, gain=2.3, look=None, part=None, shine=0.0):
        rz = min(rx, ry) if rz is None else rz
        ca, sa = math.cos(turn), math.sin(turn)
        dx, dy = self.x - cx, self.y - cy
        u, v = (dx * ca + dy * sa) / rx, (-dx * sa + dy * ca) / ry
        d = u * u + v * v
        mask = d <= 1
        h = np.sqrt(np.clip(1 - d, 0, 1))
        nx, ny, nz = u / rx, v / ry, h / rz
        n = np.sqrt(nx * nx + ny * ny + nz * nz) + 1e-9
        nx, ny, nz = nx / n, ny / n, nz / n
        light = self._light(nx * ca - ny * sa, nx * sa + ny * ca, nz)
        k = mid + gain * light + shine * np.clip((light - 0.3) * 8, 0, 1)
        return self._lay(mask, z + rz * h, k, ramp, look, part)

    def limb(self, pts, ramp, z=0.0, mid=2.8, gain=2.3, look=None, part=None, shine=0.0):
        """A tube through points (x, y, radius) or (x, y, radius, depth)."""
        best = np.full((self.h, self.w), -1e6)
        light = np.zeros((self.h, self.w))
        mask = np.zeros((self.h, self.w), dtype=bool)
        pts = [tuple(q) + ((0.0,) if len(q) == 3 else ()) for q in pts]
        for (x0, y0, r0, z0), (x1, y1, r1, z1) in zip(pts, pts[1:] or pts):
            dx, dy = x1 - x0, y1 - y0
            n = dx * dx + dy * dy
            t = np.clip(((self.x - x0) * dx + (self.y - y0) * dy) / n, 0, 1) if n > 0 else np.zeros_like(self.x)
            r = np.maximum(0.55, r0 + (r1 - r0) * t)
            ox, oy = (self.x - x0 - dx * t) / r, (self.y - y0 - dy * t) / r
            d = ox * ox + oy * oy
            h = np.sqrt(np.clip(1 - d, 0, 1))
            zz = z + z0 + (z1 - z0) * t + r * h
            on = (d <= 1) & (zz > best)
            best[on] = zz[on]
            light[on] = self._light(ox, oy, h)[on]
            mask |= on
        k = mid + gain * light + shine * np.clip((light - 0.3) * 8, 0, 1)
        return self._lay(mask, best, k, ramp, look, part)

    def cloth(self, rows, ramp, z=0.0, mid=2.8, gain=2.0, folds=0, deep=0.8, phase=0.0, sway=0.0, look=None, part=None,
              hem=None, deepen=1.0):
        """Cloth hanging from the top row to the bottom one; rows are (y, left, right). Folds run down it."""
        ys = [q[0] for q in rows]
        left = np.interp(self.y, ys, [q[1] for q in rows])
        right = np.interp(self.y, ys, [q[2] for q in rows])
        half = np.maximum(0.6, (right - left) / 2)
        u = (self.x - (left + right) / 2) / half
        t = np.clip((self.y - ys[0]) / max(1.0, ys[-1] - ys[0]), 0, 1)
        bottom = ys[-1]
        if hem is not None:
            bottom = bottom + hem(self.x)
        mask = (np.abs(u) <= 1) & (self.y >= ys[0]) & (self.y <= bottom)
        h = np.sqrt(np.clip(1 - u * u, 0, 1))
        k = mid + gain * self._light(u, np.full_like(u, -0.12), h)
        if folds:
            turn = np.arcsin(np.clip(u, -1, 1)) * folds + phase + sway * t * 3
            k = k + deep * np.sin(turn) * np.clip(0.25 + t * deepen, 0, 1)
        return self._lay(mask, z + half * 0.6 * h, k, ramp, look, part)

    def slab(self, pts, ramp, z=0.0, mid=2.9, across=0.0, down=0.0, bevel=0.0, look=None, part=None):
        """A flat piece with corners. It gets darker by 'across' to the right and by 'down' to the bottom."""
        inside = np.zeros((self.h, self.w), dtype=bool)
        j = len(pts) - 1
        for i in range(len(pts)):
            (xi, yi), (xj, yj) = pts[i], pts[j]
            if yi != yj:
                cross = (yi > self.y) != (yj > self.y)
                inside ^= cross & (self.x < (xj - xi) * (self.y - yi) / (yj - yi) + xi)
            j = i
        xs, ys = [q[0] for q in pts], [q[1] for q in pts]
        u = (self.x - min(xs)) / max(1.0, max(xs) - min(xs))
        v = (self.y - min(ys)) / max(1.0, max(ys) - min(ys))
        k = mid - across * (u - 0.5) - down * (v - 0.5)
        if bevel:
            up = inside & ~np.pad(inside, ((1, 0), (0, 0)))[:-1]
            lf = inside & ~np.pad(inside, ((0, 0), (1, 0)))[:, :-1]
            dn = inside & ~np.pad(inside, ((0, 1), (0, 0)))[1:]
            rt = inside & ~np.pad(inside, ((0, 0), (0, 1)))[:, 1:]
            k = k + bevel * (up | lf) - bevel * ((dn | rt) & ~(up | lf))
        return self._lay(inside, np.full_like(self.x, z), k, ramp, look, part)

    # --- turning it into a picture --------------------------------------------------------------

    def shade(self, x0, y0, x1, y1, much):
        """Darkens (or lightens) what is there already."""
        on = (self.x > x0) & (self.x < x1) & (self.y > y0) & (self.y < y1)
        self.k[on] -= much

    def done(self, outline=INK, line=0.55, gap=0.9, ink=INK):
        """The line is dark on the side away from the light and only a hint on the lit side. ink is what it is dark with:
        something pale looks scribbled on if that is black."""
        p = Roomy(self.w, self.h, self.ROOM) if self.ROOM else Pix(self.w, self.h)
        edge = np.zeros((self.h, self.w))
        there = self.mat >= 0
        for (dy, dx, much) in ((0, -1, line * 0.35), (-1, 0, line * 0.35), (0, 1, line), (1, 0, line)):
            z = np.roll(self.z, (dy, dx), (0, 1))
            q = np.roll(self.part, (dy, dx), (0, 1))
            t = np.roll(there, (dy, dx), (0, 1))
            edge = np.where(there & t & (q != self.part) & (z > self.z + gap), np.maximum(edge, much), edge)
        for y in range(self.h):
            for x in range(self.w):
                if not there[y, x]:
                    continue
                r = self.ramps[self.mat[y, x]]
                k = max(0.0, min(len(r) - 1.0, round(float(self.k[y, x]) * self.steps) / self.steps))
                i = int(k)
                c = r[i] if i >= len(r) - 1 else mix(r[i], r[i + 1], k - i)
                p.p[x, y] = mix(c, ink, float(edge[y, x])) if edge[y, x] else c
        if outline is not None:
            p.outline(outline)
        return p


class Mini(Clay):
    """The same table with everything on it a little smaller (or larger): shapes are given at their full size."""

    def __init__(self, w, h, scale):
        super().__init__(int(math.ceil(w * scale)), int(math.ceil(h * scale)))
        self.s = scale

    def px(self, v):
        """Which pixel a place at full size falls on."""
        return int(math.floor(v * self.s))

    def _less(self, kw):
        return {k: v * self.s if k in ("z", "rz") and v is not None else v for k, v in kw.items()}

    def ball(self, cx, cy, rx, ry, ramp, **kw):
        s = self.s
        return super().ball(cx * s, cy * s, rx * s, ry * s, ramp, **self._less(kw))

    def limb(self, pts, ramp, **kw):
        return super().limb([tuple(v * self.s for v in q) for q in pts], ramp, **self._less(kw))

    def slab(self, pts, ramp, **kw):
        return super().slab([tuple(v * self.s for v in q) for q in pts], ramp, **self._less(kw))

    def cloth(self, rows, ramp, hem=None, **kw):
        s = self.s
        return super().cloth([tuple(v * s for v in q) for q in rows], ramp, hem=None if hem is None else lambda x: hem(x / s) * s, **self._less(kw))


def joint(x0, y0, x1, y1, a, b, side):
    """The knee between a hip and a foot, for bones of length a and b, bent to one side (-1 or 1)."""
    dx, dy = x1 - x0, y1 - y0
    d = max(0.01, min(math.hypot(dx, dy), a + b - 0.01))
    along = (a * a - b * b + d * d) / (2 * d)
    off = math.sqrt(max(0.0, a * a - along * along)) * side
    ux, uy = dx / math.hypot(dx, dy), dy / math.hypot(dx, dy)
    return x0 + ux * along - uy * off, y0 + uy * along + ux * off
