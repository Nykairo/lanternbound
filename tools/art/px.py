"""Small pixel-art toolkit used by the sprite generators."""

import math
from PIL import Image


def rgba(hexstr, a=255):
    hexstr = hexstr.lstrip("#")
    return (int(hexstr[0:2], 16), int(hexstr[2:4], 16), int(hexstr[4:6], 16), a)


def mix(c1, c2, t):
    return tuple(int(round(c1[i] + (c2[i] - c1[i]) * t)) for i in range(4))


def darker(c, t):
    return mix(c, (20, 14, 30, c[3]), t)


def lighter(c, t):
    return mix(c, (255, 248, 230, c[3]), t)


def hash2(x, y, seed=0):
    """Deterministic value noise in [0, 1)."""
    h = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    h = (h ^ (h >> 13)) * 1274126177 & 0xFFFFFFFF
    h ^= h >> 16
    return (h & 0xFFFFFF) / float(0x1000000)


def smooth_noise(x, y, scale, seed=0):
    """Bilinear value noise, tileable over 16 px tiles when scale divides 16."""
    fx, fy = x / scale, y / scale
    x0, y0 = int(math.floor(fx)), int(math.floor(fy))
    tx, ty = fx - x0, fy - y0
    tx = tx * tx * (3 - 2 * tx)
    ty = ty * ty * (3 - 2 * ty)
    n00 = hash2(x0, y0, seed)
    n10 = hash2(x0 + 1, y0, seed)
    n01 = hash2(x0, y0 + 1, seed)
    n11 = hash2(x0 + 1, y0 + 1, seed)
    a = n00 + (n10 - n00) * tx
    b = n01 + (n11 - n01) * tx
    return a + (b - a) * ty


class Pix:
    """A thin wrapper around a PIL image with drawing helpers."""

    def __init__(self, w, h):
        self.w, self.h = w, h
        self.img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        self.p = self.img.load()

    def set(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h and c is not None:
            if c[3] == 255 or self.p[x, y][3] == 0:
                self.p[x, y] = c
            else:
                self.p[x, y] = blend(self.p[x, y], c)

    def get(self, x, y):
        if 0 <= x < self.w and 0 <= y < self.h:
            return self.p[x, y]
        return (0, 0, 0, 0)

    def rect(self, x, y, w, h, c):
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                self.set(xx, yy, c)

    def hline(self, x0, x1, y, c):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            self.set(x, y, c)

    def vline(self, x, y0, y1, c):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            self.set(x, y, c)

    def line(self, x0, y0, x1, y1, c):
        # whole pixels only: a fractional end point would never be reached
        x0, y0, x1, y1 = int(round(x0)), int(round(y0)), int(round(x1)), int(round(y1))
        dx, dy = abs(x1 - x0), -abs(y1 - y0)
        sx = 1 if x0 < x1 else -1
        sy = 1 if y0 < y1 else -1
        err = dx + dy
        while True:
            self.set(x0, y0, c)
            if x0 == x1 and y0 == y1:
                break
            e2 = 2 * err
            if e2 >= dy:
                err += dy
                x0 += sx
            if e2 <= dx:
                err += dx
                y0 += sy

    def ellipse(self, cx, cy, rx, ry, c):
        for y in range(int(cy - ry - 1), int(cy + ry + 2)):
            for x in range(int(cx - rx - 1), int(cx + rx + 2)):
                dx = (x + 0.5 - cx) / max(rx, 0.01)
                dy = (y + 0.5 - cy) / max(ry, 0.01)
                if dx * dx + dy * dy <= 1.0:
                    self.set(x, y, c)

    def grid(self, rows, pal, ox=0, oy=0):
        """Draws a character grid. pal maps char -> color, '.' is empty."""
        for y, line in enumerate(rows):
            for x, ch in enumerate(line):
                if ch in pal and pal[ch] is not None:
                    self.set(ox + x, oy + y, pal[ch])

    def paste(self, other, x, y):
        src = other.img if isinstance(other, Pix) else other
        sp = src.load()
        for yy in range(src.size[1]):
            for xx in range(src.size[0]):
                c = sp[xx, yy]
                if c[3]:
                    self.set(x + xx, y + yy, c)

    def outline(self, c, diagonal=False):
        """Adds an outline around opaque pixels, outside the shape."""
        src = [[self.p[x, y][3] > 0 for y in range(self.h)] for x in range(self.w)]
        nbr = [(1, 0), (-1, 0), (0, 1), (0, -1)]
        if diagonal:
            nbr += [(1, 1), (-1, 1), (1, -1), (-1, -1)]
        for x in range(self.w):
            for y in range(self.h):
                if src[x][y]:
                    continue
                for dx, dy in nbr:
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < self.w and 0 <= ny < self.h and src[nx][ny]:
                        self.p[x, y] = c
                        break

    def recolor(self, mapping):
        for y in range(self.h):
            for x in range(self.w):
                c = self.p[x, y]
                if c[3] and c in mapping:
                    self.p[x, y] = mapping[c]

    def flipped(self):
        out = Pix(self.w, self.h)
        out.img = self.img.transpose(Image.FLIP_LEFT_RIGHT)
        out.p = out.img.load()
        return out

    def copy(self):
        out = Pix(self.w, self.h)
        out.img = self.img.copy()
        out.p = out.img.load()
        return out

    def shifted(self, dx, dy):
        out = Pix(self.w, self.h)
        out.paste(self, dx, dy)
        return out


def blend(dst, src):
    a = src[3] / 255.0
    inv = 1 - a
    out_a = src[3] + dst[3] * inv
    if out_a <= 0:
        return (0, 0, 0, 0)
    r = (src[0] * a + dst[0] * dst[3] / 255.0 * inv) / (out_a / 255.0)
    g = (src[1] * a + dst[1] * dst[3] / 255.0 * inv) / (out_a / 255.0)
    b = (src[2] * a + dst[2] * dst[3] / 255.0 * inv) / (out_a / 255.0)
    return (int(min(255, r)), int(min(255, g)), int(min(255, b)), int(min(255, out_a)))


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


def trim(img, ox, oy):
    """Cuts the empty rows and columns off a sprite and moves its anchor to match."""
    box = img.getbbox()
    if box is None:
        return img.crop((0, 0, 1, 1)), ox, oy
    return img.crop(box), ox - box[0], oy - box[1]


def silhouette(img, color=(255, 255, 255, 255)):
    """White version of a sprite, used for the hit flash."""
    out = Image.new("RGBA", img.size, (0, 0, 0, 0))
    sp, op = img.load(), out.load()
    for y in range(img.size[1]):
        for x in range(img.size[0]):
            if sp[x, y][3] > 0:
                op[x, y] = (color[0], color[1], color[2], sp[x, y][3])
    return out


def scaled(img, f):
    return img.resize((img.size[0] * f, img.size[1] * f), Image.NEAREST)
