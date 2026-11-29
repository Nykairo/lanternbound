"""Makes the installer's pictures from the 32x32 icon: the side panel, the header strip
and a Windows .ico. Run icon.py first (it writes icon512.png next to the mod icon).

    python3 tools/package/art.py
"""
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import icon as icon_art  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "branding")
ICON = os.path.join(HERE, "..", "..", "src/main/resources/assets/lanternbound/icon.png")


def sky(w, h, seed):
    img = Image.new("RGB", (w, h))
    px = img.load()
    top, bottom = (18, 13, 28), (52, 33, 72)
    for y in range(h):
        t = y / max(1, h - 1)
        c = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3))
        for x in range(w):
            px[x, y] = c
    r = random.Random(seed)
    for _ in range(w * h // 260):
        x, y = r.randrange(w), r.randrange(int(h * 0.8))
        px[x, y] = r.choice([(255, 241, 210), (200, 190, 230), (255, 211, 107)])
    return img


def island(img, cx, cy, half, seed):
    px = img.load()
    r = random.Random(seed)
    grass, grass2, rock, rock2 = (98, 168, 72), (64, 124, 56), (92, 68, 60), (60, 44, 46)
    width = half
    y = cy
    while width > 1:
        for x in range(cx - width, cx + width + 1):
            if 0 <= x < img.width and 0 <= y < img.height:
                if y == cy:
                    px[x, y] = grass if r.random() > 0.3 else grass2
                else:
                    px[x, y] = rock if r.random() > 0.25 else rock2
        y += 1
        width -= 1 + (r.random() > 0.5)


def main():
    os.makedirs(OUT, exist_ok=True)
    icon = Image.open(ICON).convert("RGBA")
    small = icon.resize((32, 32), Image.NEAREST)
    bare = icon_art.draw(sky=False)  # lantern, glow and island without the night behind

    side = sky(164, 314, 3)
    for cx, cy, half, seed in ((30, 250, 9, 1), (128, 205, 7, 2), (70, 292, 12, 3), (140, 286, 6, 4)):
        island(side, cx, cy, half, seed)
    lantern = bare.resize((128, 128), Image.NEAREST)
    side = side.convert("RGBA")
    side.alpha_composite(lantern, (18, 60))
    side = side.convert("RGB")
    side.save(os.path.join(OUT, "welcome.bmp"))

    head = sky(150, 57, 9)
    island(head, 22, 50, 6, 5)
    mini = bare.resize((48, 48), Image.NEAREST)
    head = head.convert("RGBA")
    head.alpha_composite(mini, (96, 4))
    head = head.convert("RGB")
    head.save(os.path.join(OUT, "header.bmp"))

    sizes = [(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)]
    big = small.resize((256, 256), Image.NEAREST)
    big.save(os.path.join(OUT, "lanternbound.ico"), sizes=sizes)
    icon.save(os.path.join(OUT, "profile-icon.png"))
    print("branding written to", OUT)


if __name__ == "__main__":
    main()
