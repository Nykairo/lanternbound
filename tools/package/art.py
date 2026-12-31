"""Makes the installer's pictures with the painters of the game: the side panel, the header strip, a Windows .ico and
the picture of the launcher profile.

    python3 tools/package/art.py
"""
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import icon as icon_art  # noqa: E402  (it also puts tools/art on the path)
import aloft  # noqa: E402
import title  # noqa: E402
from aloft import step  # noqa: E402
from px import Pix, hash2, rgba  # noqa: E402

OUT = os.path.join(HERE, "branding")
BAYER = ((0, 8, 2, 10), (12, 4, 14, 6), (3, 11, 1, 9), (15, 7, 13, 5))


def evening(w, h, seed, low):
    """The sky of the title page, from the night down to the last light, with the sea of cloud at its foot."""
    p = Pix(w, h)
    for y in range(h):
        for x in range(w):
            k = (y / (h - 1.0)) ** 1.35 * 6.3 + (hash2(x // 9, y // 2, seed) - 0.5) * (0.4 if y > h * 0.5 else 0)
            p.set(x, y, step(icon_art.SKY, k + (BAYER[y & 3][x & 3] / 16.0 - 0.5) * 0.5, 2))
    for n in range(w * h // 420):
        x, y = int(hash2(n, 1, seed) * w), int(hash2(n, 2, seed) ** 1.4 * h * 0.62)
        p.set(x, y, rgba(("fff1d2", "c8bee6", "ffd36b")[n % 3], 110 + int(145 * hash2(n, 3, seed))))
    p.paste(aloft.sea(w, low, ((3, 3, 8, 3.6), (int(low * 0.28), 5, 12, 2.8), (int(low * 0.52), 8, 16, 1.9)), title.CLOUD, seed, rgba("d08a90")), 0, h - low)
    return p


def main():
    os.makedirs(OUT, exist_ok=True)
    big = icon_art.draw()
    small = icon_art.draw(w=32)
    bare = icon_art.draw(sky=False)      # lantern, light and island without the evening behind

    side = evening(164, 314, 3, 58)
    for isle, x, y in ((title.light(), 112, 6), (title.firs(), 4, 152), (title.oak(), 92, 158)):
        side.paste(isle, x, y)
    img = side.img
    town = title.town().img
    img.alpha_composite(town, (12, 206))
    img.alpha_composite(bare.resize((128, 128), 0), (18, 26))
    img.convert("RGB").save(os.path.join(OUT, "welcome.bmp"))

    head = evening(150, 57, 9, 15)
    head.paste(title.firs(), 6, 6)
    img = head.img
    img.alpha_composite(bare, (86, 0), (0, 5, 64, 62))
    img.convert("RGB").save(os.path.join(OUT, "header.bmp"))

    # drawn once for the small sizes and once for the big ones, never squeezed down from one to the other
    frames = [small.resize((s, s), 0) if s % 32 == 0 else small.resize((s, s), Image.LANCZOS) for s in (16, 24, 32, 48)]
    frames += [big.resize((s, s), 0) for s in (64, 128, 256)]
    frames[-1].save(os.path.join(OUT, "lanternbound.ico"), sizes=[f.size for f in frames], append_images=frames[:-1])
    big.resize((128, 128), 0).save(os.path.join(OUT, "profile-icon.png"))
    print("branding written to", OUT)


if __name__ == "__main__":
    main()
