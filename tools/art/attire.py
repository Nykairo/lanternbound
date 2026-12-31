"""What the portraits have on, from the collar down to the edge of the card. It goes by the same words as the little
figures out in the world (wardrobe.py): whoever wears a vest there wears one here, in the same two colours.

Everything is put on the clay of a bust that faces.py is making; the head lies in front of it, the shoulders behind.
"""
import math

import numpy as np

from clay import rough
from px import mix, rgba
import palette as P

INK = P.INK
STEEL = [rgba(c) for c in ("2c2b44", "4e4d6a", "7c7a96", "aeacc4", "dddbe9", "ffffff")]
BRASS = [rgba(c) for c in ("5c3a10", "96661c", "cc972c", "f0c850", "fff0a8")]
BONES = [rgba(c) for c in ("5e5048", "94846e", "c4b496", "e6dcc0", "fffbec")]
HIDE = [rgba(c) for c in ("2e1a16", "523024", "7a4a32", "a46c46", "cc9666")]


def _pair(draw):
    """The same on both sides; s is -1 for the left one."""
    for s in (-1, 1):
        draw(s)


def _x(s, off):
    return 20 + s * off


def _shirt(c, cloth, low=41):
    """What shows in the opening at the neck."""
    c.slab([(14.6, 29.6), (25.4, 29.6), (21.8, low), (18.2, low)], cloth, z=7, mid=2.9, across=0.9, down=0.5)


def _points(c, cloth, z=12.1):
    """The two points of a shirt collar."""
    _pair(lambda s: c.slab([(_x(s, 6.4), 28.6), (_x(s, 1.0), 32.4), (_x(s, 3.6), 35.4), (_x(s, 7.6), 31.6)], cloth, z=z, mid=3.5 if s < 0 else 2.9, bevel=0.5))


def _seams(c, cloth):
    """Where the sleeves are sewn on: the arm lies in front of the body by a little."""
    _pair(lambda s: c.limb([(_x(s, 13.2), 33.6, 3.6), (_x(s, 15.4), 37.2, 4.2), (_x(s, 16.2), 42, 4.6)], cloth, z=3.2, mid=2.6 if s < 0 else 2.2, gain=1.7, look=rough(0.3, 3, 8)))


def tunic(c, main, second):
    _seams(c, main)
    c.slab([(16.6, 30), (23.4, 30), (20, 38)], [mix(q, INK, 0.25) for q in second], z=8.6, mid=2.2)
    _pair(lambda s: c.limb([(_x(s, 6.6), 29.2, 1.5), (_x(s, 3.6), 32.4, 1.4), (_x(s, 0.6), 38, 1.1)], second, z=10.6, mid=2.9 if s < 0 else 2.4))


def scarf(c, main, second):
    _seams(c, main)


def vest(c, main, second):
    _seams(c, second)
    _shirt(c, second)
    _pair(lambda s: c.slab([(_x(s, 10.8), 30.6), (_x(s, 5.4), 29.8), (_x(s, 0.4), 38), (_x(s, 0.4), 41), (_x(s, 12.6), 41), (_x(s, 11.4), 35)], main, z=9.6, mid=2.9 if s < 0 else 2.4, across=0.5, bevel=0.5,
                           look=rough(0.3, 3, 4)))
    _points(c, second)


def overalls(c, main, second):
    _seams(c, second)
    _points(c, second)
    c.slab([(12.6, 35.4), (27.4, 35.4), (28.2, 41), (11.8, 41)], main, z=10.6, mid=2.7, across=0.8, bevel=0.7, look=rough(0.35, 2.4, 6))
    _pair(lambda s: c.limb([(_x(s, 5.8), 36.4, 1.5), (_x(s, 8.4), 30.4, 1.4)], main, z=11.2, mid=3.0 if s < 0 else 2.4))


def armour(c, main, second):
    """A breastplate over blue cloth, round caps on the shoulders, and a ring of steel about the neck."""
    c.ball(20, 43, 12.6, 11.6, STEEL, z=4.6, rz=5, mid=2.7, gain=2.1, shine=0.8)
    c.slab([(16.8, 32.4), (23.2, 32.4), (23.8, 41), (16.2, 41)], main, z=11.6, mid=2.8, across=1.0, bevel=0.6)
    _pair(lambda s: c.ball(_x(s, 13.4), 35.6, 6.4, 5.6, STEEL, z=5, rz=5, mid=2.8 if s < 0 else 2.3, gain=2.2, shine=0.9))
    _pair(lambda s: c.limb([(_x(s, 7.6), 35.4, 0.9), (_x(s, 11.2), 39.0, 1.0), (_x(s, 16.4), 39.4, 1.0), (_x(s, 19.6), 36.6, 0.9)], STEEL, z=13.6, mid=3.6 if s < 0 else 2.8))
    c.limb([(12.8, 29.8, 1.7), (16.4, 31.8, 2.0), (20, 32.6, 2.1), (23.6, 31.8, 2.0), (27.2, 29.8, 1.7)], STEEL, z=12.6, mid=3.1)


def furs(c, main, second):
    """The fur itself is laid on by faces.py. Below it hangs what its owner has won: three teeth on a cord."""
    c.limb([(9, 37.4, 0.8), (14, 39.0, 0.8), (20, 39.6, 0.8), (26, 39.0, 0.8), (31, 37.4, 0.8)], HIDE, z=14, mid=2.0)
    for (x, y, long) in ((14.4, 38.6, 3.0), (20, 39, 3.4), (25.6, 38.6, 3.0)):
        c.limb([(x, y, 1.3), (x, y + long, 0.5)], BONES, z=15, mid=3.2)


def jacket(c, main, second):
    _seams(c, main)
    _shirt(c, second)
    _pair(lambda s: c.slab([(_x(s, 8.6), 29.6), (_x(s, 4.6), 30.2), (_x(s, 0.8), 38.6), (_x(s, 0.8), 41), (_x(s, 9.4), 41), (_x(s, 9.8), 34)], main, z=9, mid=2.7 if s < 0 else 2.3, across=0.4))
    _pair(lambda s: c.slab([(_x(s, 7.4), 28.6), (_x(s, 3.8), 30.6), (_x(s, 2.6), 36.4), (_x(s, 6.0), 35.6), (_x(s, 5.6), 33.4), (_x(s, 9.6), 32.4)], main, z=11.6, mid=3.5 if s < 0 else 2.9, bevel=0.6))


def coat(c, main, second):
    """High collar, wide lapels, and something white and ruffled in between."""
    _seams(c, main)
    c.slab([(14.6, 30), (25.4, 30), (22.4, 41), (17.6, 41)], second, z=7, mid=2.6, across=0.8)
    folds = lambda x, y: np.where(np.floor(y * 0.9 + np.abs(x - 20) * 0.35) % 3 == 0, -0.9, 0.35)
    c.cloth([(31, 17, 23), (35, 16.4, 23.6), (40, 17.8, 22.2)], second, z=9, mid=3.3, gain=1.6, look=folds)
    _pair(lambda s: c.slab([(_x(s, 9.0), 29.8), (_x(s, 5.2), 29.8), (_x(s, 2.4), 39.4), (_x(s, 2.4), 41), (_x(s, 9.6), 41)], main, z=10, mid=2.6 if s < 0 else 2.2, across=0.4))
    _pair(lambda s: c.slab([(_x(s, 9.4), 30.6), (_x(s, 5.4), 30.4), (_x(s, 2.6), 37.6), (_x(s, 6.6), 38.2), (_x(s, 6.2), 35.2), (_x(s, 11.2), 34.2)], main, z=12.2, mid=3.5 if s < 0 else 2.8, bevel=0.7))
    _pair(lambda s: c.limb([(_x(s, 4.6), 32.2, 1.5), (_x(s, 7.8), 30.4, 1.9), (_x(s, 9.2), 27.4, 1.3)], main, z=12.4, mid=3.4 if s < 0 else 2.7))


def robe(c, main, second):
    """Wide and quiet, with a border in the other colour that crosses under the chin."""
    _seams(c, main)
    c.slab([(16.4, 30), (23.6, 30), (20.4, 37)], [mix(q, INK, 0.45) for q in main], z=5, mid=2.0)
    c.limb([(27.4, 28.6, 1.3), (24.4, 31.8, 1.4), (20.8, 35.8, 1.3)], second, z=10.6, mid=2.1)
    c.limb([(12.6, 28.6, 1.3), (16.2, 32.4, 1.4), (22.6, 38, 1.5), (26.8, 42, 1.5)], second, z=12.2, mid=2.6)
    # a fold that runs down from the border
    c.limb([(17.4, 36.4, 1.6), (15.4, 42, 2.0)], main, z=9, mid=3.0)


def dress(c, main, second):
    """Puffed shoulders and a round white collar."""
    _pair(lambda s: c.ball(_x(s, 13.6), 36.8, 6.2, 6.0, main, z=3.4, rz=5, mid=2.9 if s < 0 else 2.4, gain=1.9, look=rough(0.35, 2.4, 9)))
    _pair(lambda s: c.ball(_x(s, 4.8), 32.6, 5.2, 2.7, second, z=12, rz=2.6, turn=0.42 * s * -1, mid=3.2 if s < 0 else 2.7))


def cloak(c, main, second):
    """Heavy folds from both shoulders, lined with the other colour, and a clasp."""
    dark = [mix(q, INK, 0.5) for q in main]
    c.slab([(16.4, 31), (23.6, 31), (26, 41), (14, 41)], dark, z=6.6, mid=2.0)
    _pair(lambda s: c.limb([(_x(s, 1.6), 33.0, 1.3), (_x(s, 4.6), 37.4, 1.4), (_x(s, 6.2), 42, 1.5)], second, z=9.6, mid=2.7 if s < 0 else 2.3))
    _pair(lambda s: c.limb([(_x(s, 3.6), 32.0, 2.4), (_x(s, 8.4), 37, 3.0), (_x(s, 10.4), 42, 3.4)], main, z=10.6, mid=2.9 if s < 0 else 2.4, look=rough(0.3, 3, 3)))
    _pair(lambda s: c.limb([(_x(s, 8.6), 32.4, 3.0), (_x(s, 14.4), 37.2, 3.6), (_x(s, 16.6), 42, 3.8)], main, z=5.4, mid=2.6 if s < 0 else 2.1, look=rough(0.3, 3, 5)))


def clasp(c):
    c.ball(20, 32.8, 2.3, 2.3, BRASS, z=16.6, mid=2.9, shine=1.0)


def motley(c, main, second):
    """One half of each, and a collar with a bell on every point."""
    on = (c.x > 20) & (c.part >= 0) & (c.z < 9)
    if second not in c.ramps:
        c.ramps.append(second)
    c.mat[on] = c.ramps.index(second)
    for i, x in enumerate((7, 13.4, 20, 26.6, 33)):
        r = second if i % 2 == 0 else main
        c.slab([(x - 4.4, 30.4), (x + 4.4, 30.4), (x, 37.4)], r, z=11.6 + (i % 2) * 0.6, mid=3.0, across=0.8, bevel=0.5)
        c.ball(x, 37.8, 1.5, 1.5, BRASS, z=15.6, shine=1.0)


def travelling(c, main, inner):
    """What the wanderer has on: a coat laid across the chest, with a wide collar that keeps the wind out."""
    _seams(c, main)
    c.slab([(15, 30), (25, 30), (21.4, 41), (18.6, 41)], inner, z=7, mid=2.6, across=0.8)
    _pair(lambda s: c.slab([(_x(s, 9.4), 29.6), (_x(s, 5.0), 30.0), (_x(s, 1.4), 38.6), (_x(s, 1.4), 41), (_x(s, 9.6), 41), (_x(s, 10), 34)], main, z=9, mid=2.7 if s < 0 else 2.3, across=0.4))
    _pair(lambda s: c.limb([(_x(s, 4.2), 33.8, 1.5), (_x(s, 7.4), 31.2, 2.1), (_x(s, 9.4), 28.4, 1.5)], main, z=12.4, mid=3.3 if s < 0 else 2.7))
    c.limb([(26.6, 35.6, 1.1), (20, 37.6, 1.1), (14.6, 37.2, 1.1)], inner, z=12, mid=2.2)


# the buckle on the strap across it
BUCKLE = ((18, 36, 4), (19, 36, 4), (20, 36, 3), (18, 37, 4), (20, 37, 2), (18, 38, 3), (19, 38, 2), (20, 38, 2))

WORN = dict(tunic=tunic, scarf=scarf, vest=vest, overalls=overalls, armour=armour, furs=furs, jacket=jacket, coat=coat, robe=robe, dress=dress, cloak=cloak, motley=motley)


def put_on(c, wear, main, second, extra=()):
    """Lays the clothes on the clay. main and second are ramps, dark to light."""
    if wear in WORN:
        WORN[wear](c, main, second)
        if wear == "cloak" and "scarf" not in extra:
            clasp(c)


# --- and what is too small for clay ----------------------------------------------------------------------------------

def _button(p, x, y, c, dark):
    if p.get(x, y)[3]:
        p.set(x, y, c)
        if p.get(x + 1, y + 1)[3]:
            p.set(x + 1, y + 1, mix(p.get(x + 1, y + 1), dark, 0.55))


def stitches(p, wear, main, second, extra=()):
    """Buttons, laces and rivets, set by hand once the clay is a picture."""
    gold, dark = P.GOLD, main[0]
    covered = {"apron", "apron_leather", "apron_full", "scarf", "fur", "beard_long", "shawl", "tailcoat", "waistcoat", "gown", "cards", "bandana"} & set(extra)
    if wear == "tunic" and not covered:
        for (x, y) in ((18, 32), (19, 33), (20, 34), (21, 33), (22, 32), (19, 35), (20, 35), (18, 34), (21, 35)):
            if (x + y) % 2 == 0 and p.get(x, y)[3]:
                p.set(x, y, HIDE[4])
    elif wear == "vest" and not covered:
        for y in (38,):
            _button(p, 20, y, gold[4], dark)
        p.vline(20, 39, 39, mix(main[1], INK, 0.3))
        for (x, y) in ((13, 37), (14, 37), (15, 37)):
            p.set(x, y, mix(main[1], INK, 0.2))
    elif wear == "overalls":
        for x in (14, 25):
            _button(p, x, 36, gold[4], dark)
            _button(p, x + (1 if x < 20 else -1), 36, gold[2], dark)
        if not covered:
            for x in range(17, 23):
                p.set(x, 38, mix(main[4], main[2], 0.4))
    elif wear == "armour":
        for (x, y) in ((8, 34), (31, 34), (5, 37), (34, 37), (12, 38), (27, 38)):
            _button(p, x, y, STEEL[5], STEEL[0])
        for (x, y) in ((19, 35), (20, 35), (18, 36), (21, 36), (19, 36), (20, 36), (19, 37), (20, 37)):
            p.set(x, y, gold[4 if x + y < 56 else 3])
        for y in (34, 38):
            p.set(19, y, gold[3])
            p.set(20, y, gold[2])
    elif wear == "jacket" and not covered:
        for y in (36, 39):
            _button(p, 23, y, gold[3] if main[2][0] < 150 else HIDE[1], dark)
    elif wear == "coat":
        for y in (37, 40):
            for x in (12, 27):
                _button(p, x, y, gold[4 if x < 20 else 3], dark)
    elif wear == "robe" and not covered:
        # a line of thread along the border
        for i in range(5):
            x, y = 17 + i * 2, 34 + int(i * 1.7)
            if p.get(x, y)[3]:
                p.set(x, y, mix(p.get(x, y), second[4], 0.75))
    elif wear == "dress" and not covered:
        for y in (36, 38):
            _button(p, 20, y, second[4], dark)
        for (x, y, k) in ((18, 33, 4), (19, 34, 2), (20, 34, 2), (21, 33, 3), (18, 34, 3), (21, 34, 2)):
            p.set(x, y, main[min(4, k)])


def gather(name):
    """What somebody wears by name, or None for those who aren't in the wardrobe."""
    import wardrobe
    if name in wardrobe.WEAR:
        return wardrobe.WEAR[name]
    import beasts
    return beasts.DRESS.get(name)


def lines(p, on, flow, dark, light, seed, often=0.5):
    """Strands of hair: thin darker lines that follow it down, and lighter ones where it catches the light.
    on says which pixels are hair; flow gives the paths, each a list of points from the root to the tip."""
    from px import hash2
    for i, path in enumerate(flow):
        n = len(path) - 1
        steps = int(sum(math.hypot(b[0] - a[0], b[1] - a[1]) for a, b in zip(path, path[1:])) * 1.5) + 2
        bright = hash2(i, seed, 3) > often
        for k in range(steps + 1):
            t = k / steps * n
            j = min(n - 1, int(t))
            f = t - j
            x, y = path[j][0] + (path[j + 1][0] - path[j][0]) * f, path[j][1] + (path[j + 1][1] - path[j][1]) * f
            xx, yy = int(round(x)), int(round(y))
            if 0 <= xx < p.w and 0 <= yy < p.h and on[yy, xx]:
                q = p.get(xx, yy)
                far = abs(k / steps - 0.36)
                if bright:
                    if far < 0.2:
                        p.set(xx, yy, mix(q, light, 0.55 - far))
                else:
                    p.set(xx, yy, mix(q, dark, 0.3 + 0.14 * min(1, k / steps)))
