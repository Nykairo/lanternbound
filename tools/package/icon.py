"""Draws the Lanternbound icon as 32x32 pixel art and saves it at 128x128.

    python3 tools/package/icon.py src/main/resources/assets/lanternbound
"""
import math, sys
from PIL import Image

W = 32


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3)) + (255,)


def draw(sky=True):
    """The icon; with sky=False the night is left out so it can sit on other art."""
    img = Image.new("RGBA", (W, W), (0, 0, 0, 0))
    px = img.load()
    top, bottom = (18, 13, 28), (46, 30, 66)
    cx, cy = 15.5, 14.0
    for y in range(W):
        for x in range(W):
            base = mix(top, bottom, y / (W - 1)) if sky else None
            glow = 0.0
            d = math.hypot(x - cx, (y - cy) * 1.1)
            for r, amt in ((13, 0.10), (10, 0.18), (7.5, 0.28)):
                if d < r:
                    glow = 1 - (1 - glow) * (1 - amt)  # stepped rings, like the game's lights
            if sky:
                px[x, y] = mix(base, (255, 196, 92), glow)
            elif glow > 0:
                px[x, y] = (255, 196, 92, int(255 * glow))
    if sky:
        for x, y in ((3, 3), (27, 2), (24, 7), (6, 9), (29, 12), (2, 17), (9, 4), (21, 1)):
            px[x, y] = (255, 241, 210, 255)
    for x, y in ((5, 22), (26, 19), (8, 14)):
        px[x, y] = (255, 211, 107, 255)
    _lantern(px)
    return img


def _lantern(px):
    dark, brass, light = (74, 46, 26, 255), (176, 112, 48, 255), (232, 168, 78, 255)
    glass, glass2, flame, core = (255, 205, 110, 255), (255, 226, 150, 255), (255, 150, 60, 255), (255, 250, 220, 255)

    def put(x, y, c):
        if 0 <= x < W and 0 <= y < W:
            px[x, y] = c

    # ring and hook
    for x, y in ((15, 2), (16, 2), (14, 3), (17, 3), (14, 4), (17, 4), (15, 5), (16, 5)):
        put(x, y, brass)
    # cap
    for x in range(13, 19):
        put(x, 6, dark)
    for x in range(12, 20):
        put(x, 7, brass)
    for x in range(11, 21):
        put(x, 8, light if x in (12, 13) else brass)
    # glass body with frame posts
    for y in range(9, 20):
        put(10, y, dark)
        put(21, y, dark)
        for x in range(11, 21):
            put(x, y, glass2 if (x - 11) + (y - 9) < 5 else glass)
        put(11, y, brass)
        put(20, y, brass)
        put(15 if y % 2 else 16, y, glass)
    # flame
    for x, y in ((15, 12), (16, 13), (15, 13), (14, 14), (15, 14), (16, 14), (17, 15), (14, 15), (15, 15), (16, 15), (14, 16), (15, 16), (16, 16), (17, 16), (15, 17), (16, 17)):
        put(x, y, flame)
    for x, y in ((15, 15), (16, 15), (15, 16), (16, 16), (16, 14)):
        put(x, y, core)
    # base
    for x in range(10, 22):
        put(x, 20, dark)
    for x in range(11, 21):
        put(x, 21, brass)
    for x in range(12, 20):
        put(x, 22, dark)

    # a little island under it
    grass, grass2, dirt, rock, rock2 = (98, 168, 72, 255), (64, 124, 56, 255), (128, 86, 56, 255), (92, 68, 60, 255), (60, 44, 46, 255)
    rows = [(5, 26), (5, 26), (6, 25), (8, 23), (10, 21), (12, 19), (14, 17)]
    for i, (a, b) in enumerate(rows):
        y = 25 + i
        for x in range(a, b + 1):
            if i == 0:
                c = grass if (x + y) % 3 else grass2
            elif i == 1:
                c = grass2 if x in (a, b) or (x * 7) % 5 == 0 else dirt
            else:
                c = rock if (x + i) % 4 else rock2
            put(x, y, c)
    for x, y in ((7, 24), (8, 24), (23, 24), (24, 23), (24, 24)):
        put(x, y, grass)
    put(24, 22, (232, 90, 90, 255))


if __name__ == "__main__":
    img = draw()
    for scale, name in ((4, "icon.png"),):
        img.resize((W * scale, W * scale), Image.NEAREST).save(sys.argv[1] + "/" + name)
    print("ok")
