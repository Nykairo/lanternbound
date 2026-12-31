"""The last hand over every picture: lines get the colour of what they run round.

Most of the older drawings have one ink for every outline. That is easy to draw and hard on the eye: a green tree and
a red roof get the same black edge. Here the outer line of a sprite takes a deep, violet-leaning tone of the colour
next to it, a little lighter where the light comes from (top left) and darker on the other side. Ink inside a drawing,
like eyes and mouths, stays ink.
"""

import palette as P

# the inks outlines were drawn with
INKS = [P.INK[:3], P.INK2[:3], P.NIGHT[:3], (22, 18, 30), (20, 16, 28)]
COOL = (34, 20, 62)


def _is_ink(c):
    return c[3] > 200 and any(abs(c[0] - k[0]) + abs(c[1] - k[1]) + abs(c[2] - k[2]) <= 8 for k in INKS)


def soften(img):
    """A copy of the picture with its outer ink lines in the colour of their neighbours."""
    w, h = img.size
    src = img.load()
    out = img.copy()
    dst = out.load()
    clear = lambda x, y: not (0 <= x < w and 0 <= y < h) or src[x, y][3] < 40
    ink = [[_is_ink(src[x, y]) for x in range(w)] for y in range(h)]
    for y in range(h):
        for x in range(w):
            if not ink[y][x]:
                continue
            # which sides are open air
            left, right, up, down = clear(x - 1, y), clear(x + 1, y), clear(x, y - 1), clear(x, y + 1)
            if not (left or right or up or down):
                continue
            total, n = [0.0, 0.0, 0.0], 0.0
            for reach in (1, 2):
                for dy in range(-reach, reach + 1):
                    for dx in range(-reach, reach + 1):
                        xx, yy = x + dx, y + dy
                        if (dx or dy) and max(abs(dx), abs(dy)) == reach and 0 <= xx < w and 0 <= yy < h and not ink[yy][xx]:
                            c = src[xx, yy]
                            if c[3] > 128:
                                weight = 2.0 if dx == 0 or dy == 0 else 1.0
                                for i in range(3):
                                    total[i] += c[i] * weight
                                n += weight
                if n:
                    break
            if not n:
                continue
            near = [t / n for t in total]
            lit = (up or left) and not (down or right)
            k = 0.36 if lit else 0.24 if not (down or right) or up or left else 0.2
            dst[x, y] = tuple(int(max(0, min(255, near[i] * k + COOL[i] * (0.4 if lit else 0.5)))) for i in range(3)) + (src[x, y][3],)
    return out
