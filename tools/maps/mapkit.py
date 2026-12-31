"""Small toolkit for laying out Lanternbound maps in code and writing the .txt format."""
import math
import random

FLOOR = set(".,;:_=sfpomu*icbeark")
WATER = set("~wL")
WALL = set("#WH")

# solid footprints of props, in pixels relative to the anchor (tile centre x, tile bottom y)
SOLID = {}
# how big a prop looks: width, height and where its anchor is in the picture
LOOKS = {}


def load_solids(props_java):
    import re
    src = open(props_java).read()
    for m in re.finditer(r'(solid|plant)\("([a-z_0-9]+)", (-?\d+), (-?\d+), (\d+), (\d+)\)', src):
        SOLID[m.group(2)] = tuple(int(m.group(i)) for i in range(3, 7))
    for m in re.finditer(r'(decal|standing)\("([a-z_0-9]+)"', src):
        SOLID.setdefault(m.group(2), None)
    for m in re.finditer(r'new PropDef\("([a-z_0-9]+)", \d+, [^,]+, (-?\d+), (-?\d+), (\d+), (\d+)', src):
        box = tuple(int(m.group(i)) for i in range(2, 6))
        SOLID.setdefault(m.group(1), box if box[2] > 0 and box[3] > 0 else None)


def load_looks(atlas_txt):
    """Sizes of the finished pictures, so nothing is planted right behind something else."""
    for line in open(atlas_txt, encoding="utf-8"):
        p = line.split()
        if p and p[0] == "s" and p[1].startswith("p."):
            LOOKS[p[1][2:]] = tuple(int(v) for v in p[5:9])


def hill(x, y, wide, seed):
    """Soft random hills between 0 and 1, one about every wide tiles."""
    def spot(ix, iy):
        h = (ix * 374761393 + iy * 668265263 + seed * 974634777) & 0xFFFFFFFF
        h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
        return ((h ^ (h >> 16)) & 0xFFFFFF) / 0x1000000
    gx, gy = x / wide, y / wide
    ix, iy = math.floor(gx), math.floor(gy)
    fx, fy = gx - ix, gy - iy
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    top = spot(ix, iy) * (1 - fx) + spot(ix + 1, iy) * fx
    low = spot(ix, iy + 1) * (1 - fx) + spot(ix + 1, iy + 1) * fx
    return top * (1 - fy) + low * fy


class Map:
    def __init__(self, mid, name, tileset, w, h, base, dark=0.0, sky="day", music="", seed=1):
        self.id = mid
        self.name = name
        self.set = tileset
        self.w = w
        self.h = h
        self.dark = dark
        self.sky = sky
        self.music = music
        self.g = [[base] * w for _ in range(h)]
        self.props = []
        self.things = []
        self.music_rules = []
        self.spawns = {}
        self.rng = random.Random(seed)
        self.reserved = set()
        self.roads = set()
        self.loose = set()  # props scattered at random, which tidy() may move freely
        self.patches = 0
        self.seed = seed

    # --- ground ---
    def inside(self, x, y):
        return 0 <= x < self.w and 0 <= y < self.h

    def set_t(self, x, y, ch):
        if self.inside(x, y):
            self.g[y][x] = ch

    def at(self, x, y):
        return self.g[y][x] if self.inside(x, y) else " "

    def rect(self, x0, y0, x1, y1, ch):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for x in range(min(x0, x1), max(x0, x1) + 1):
                self.set_t(x, y, ch)

    def disc(self, cx, cy, rx, ry, ch, wobble=0.0):
        for y in range(int(cy - ry - 2), int(cy + ry + 3)):
            for x in range(int(cx - rx - 2), int(cx + rx + 3)):
                dx = (x - cx) / max(rx, 0.1)
                dy = (y - cy) / max(ry, 0.1)
                wob = wobble * (math.sin(x * 1.3 + y * 0.7) + math.cos(y * 1.7 - x * 0.4)) * 0.5
                if dx * dx + dy * dy <= 1 + wob:
                    self.set_t(x, y, ch)

    def noise(self, ch, density, on=None, area=None, wide=3.4):
        """Covers about this share of the ground with something else, in patches rather than single tiles."""
        x0, y0, x1, y1 = area or (0, 0, self.w - 1, self.h - 1)
        self.patches += 1
        seed = self.seed * 31 + self.patches * 7
        spots = []
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                if self.inside(x, y) and (on is None or self.g[y][x] in on):
                    spots.append((hill(x, y, wide, seed) + 0.45 * hill(x, y, wide * 0.5, seed + 1), x, y))
        spots.sort(reverse=True)
        for _, x, y in spots[:round(len(spots) * density)]:
            self.g[y][x] = ch

    def path(self, pts, ch, width=1, on=None):
        for (ax, ay), (bx, by) in zip(pts, pts[1:]):
            steps = max(abs(bx - ax), abs(by - ay)) * 2 + 1
            for i in range(steps + 1):
                t = i / steps
                x = round(ax + (bx - ax) * t)
                y = round(ay + (by - ay) * t)
                for oy in range(-(width // 2), width - width // 2):
                    for ox in range(-(width // 2), width - width // 2):
                        if on is None or self.at(x + ox, y + oy) in on:
                            self.set_t(x + ox, y + oy, ch)
                            # remember what was laid as a way to walk (a river is not one)
                            if ch in FLOOR:
                                self.roads.add((x + ox, y + oy))
                            else:
                                self.roads.discard((x + ox, y + oy))

    def border(self, ch, thick=2, wobble=1):
        for y in range(self.h):
            for x in range(self.w):
                d = min(x, y, self.w - 1 - x, self.h - 1 - y)
                extra = 1 if wobble and math.sin(x * 0.9 + y * 1.3) + math.cos(x * 0.5 - y * 0.8) > 1.1 else 0
                if d < thick + extra:
                    self.g[y][x] = ch

    def opening(self, x0, y0, x1, y1, ch):
        """Carves a gap through the border for an exit."""
        self.rect(x0, y0, x1, y1, ch)

    # --- props and things ---
    def prop(self, name, x, y):
        assert name in SOLID, "unknown prop " + name
        self.props.append((name, x, y))

    def fence(self, x0, x1, y, gaps=()):
        """A run of fence, whole, with gaps where people walk through."""
        for x in range(x0, x1 + 1):
            if x not in gaps:
                self.prop("fence_h", x, y)

    def field(self, x0, y0, x1, y1, crop="wheat"):
        """Ploughed ground with something growing on every tile of it."""
        self.rect(x0, y0, x1, y1, "f")
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                if crop and self.rng.random() < 0.96:
                    self.prop(crop, x, y)
        self.reserve_rect(x0, y0, x1, y1)

    @staticmethod
    def view(name, tx, ty):
        """What a prop covers on the screen, in pixels, or None for something flat or tiny."""
        look = LOOKS.get(name)
        if look is None:
            return None
        w, h, ox, oy = look
        if h < 15 and not SOLID.get(name):
            return None
        return tx * 16 + 8 - ox, ty * 16 + 15 - oy, tx * 16 + 8 - ox + w, ty * 16 + 15 - oy + h

    @staticmethod
    def hides(a, b):
        """Share of the smaller of two pictures that lies in the other one."""
        w = min(a[2], b[2]) - max(a[0], b[0])
        h = min(a[3], b[3]) - max(a[1], b[1])
        if w <= 0 or h <= 0:
            return 0.0
        return w * h / float(min((a[2] - a[0]) * (a[3] - a[1]), (b[2] - b[0]) * (b[3] - b[1])))

    def crowded(self, name, x, y, but=None, much=0.24):
        """Whether this prop would grow out of another one, or stand right in front of somebody."""
        v = self.view(name, x, y)
        if v is None or not SOLID.get(name) and name not in ("frost_fern",):
            return False
        for i, p in enumerate(self.props):
            if p is None or i == but or not SOLID.get(p[0]):
                continue
            if abs(p[1] - x) > 8 or abs(p[2] - y) > 8:
                continue
            o = self.view(*p)
            if o and self.hides(v, o) > much:
                return True
        for (tx, ty) in self.people():
            if y >= ty and self.hides(v, (tx * 16, ty * 16 - 10, tx * 16 + 16, ty * 16 + 16)) > 0.2:
                return True
        return False

    def people(self):
        """Tiles where something has to stay in sight: people, chests, signs, boards, things to use."""
        spots = []
        for t in self.things:
            p = t.split()
            if p[0] in ("npc", "chest", "lamp", "use", "propif", "place"):
                spots.append((int(p[2]), int(p[3])))
            elif p[0] in ("sign", "board", "patrol"):
                spots.append((int(p[1]), int(p[2])))
        return spots

    def free_for_prop(self, x, y, margin=1):
        if not self.inside(x, y) or self.g[y][x] not in FLOOR:
            return False
        for yy in range(y - margin, y + margin + 1):
            for xx in range(x - margin, x + margin + 1):
                if (xx, yy) in self.reserved:
                    return False
        return True

    def scatter(self, names, n, area=None, on=None, margin=1):
        x0, y0, x1, y1 = area or (1, 1, self.w - 2, self.h - 2)
        placed = 0
        for _ in range(n * 30):
            if placed >= n:
                break
            x = self.rng.randint(x0, x1)
            y = self.rng.randint(y0, y1)
            if on is not None and self.g[y][x] not in on:
                continue
            if not self.free_for_prop(x, y, margin):
                continue
            name = self.rng.choice(names)
            if self.crowded(name, x, y):
                continue
            self.prop(name, x, y)
            self.loose.add((name, x, y))
            self.reserve(x, y, 0)
            placed += 1

    def reserve(self, x, y, r=1):
        for yy in range(y - r, y + r + 1):
            for xx in range(x - r, x + r + 1):
                self.reserved.add((xx, yy))

    def reserve_rect(self, x0, y0, x1, y1):
        for yy in range(y0, y1 + 1):
            for xx in range(x0, x1 + 1):
                self.reserved.add((xx, yy))

    def spawn(self, name, x, y):
        self.spawns[name] = (x, y)
        self.things.append(f"spawn {name} {x} {y}")
        self.reserve(x, y, 1)

    def npc(self, nid, x, y, facing="down", *rules):
        self.things.append(" ".join([f"npc {nid} {x} {y} {facing}"] + list(rules)))
        self.reserve(x, y, 1)

    def sign(self, x, y, text):
        self.things.append(f"sign {x} {y} {text}")
        self.reserve(x, y, 1)

    def chest(self, cid, x, y, item, count=1):
        self.things.append(f"chest {cid} {x} {y} {item} {count}")
        self.reserve(x, y, 1)

    def board(self, x, y, cond=None):
        """A notice board; with a condition, nobody can read it until the flags hold."""
        self.things.append(f"board {x} {y}" + (f" if:{cond}" if cond else ""))
        self.reserve(x, y, 1)

    def patrol(self, x, y):
        self.things.append(f"patrol {x} {y}")
        self.reserve(x, y, 1)

    def exit(self, x0, y0, x1, y1, region, spawn):
        self.things.append(f"exit {x0} {y0} {x1} {y1} {region} {spawn}")
        self.reserve_rect(x0 - 1, y0 - 1, x1 + 1, y1 + 1)

    def place(self, name, x, y):
        """A tile the code keeps something on, like the statue or a guest at the party. Whatever
        ends up there can be walked up to, so it is checked like a person would be."""
        self.things.append(f"place {name} {x} {y}")
        self.reserve(x, y, 1)

    def lamp(self, lid, x, y, kind, cond=None):
        """Something to light, pop or pull. cond "if:A,B" hides it until then, "need:A,B" keeps it cold."""
        self.things.append(f"lamp {lid} {x} {y} {kind}" + (f" {cond}" if cond else ""))
        self.reserve(x, y, 1)

    def use(self, uid, x, y, label, verb, cond=None):
        """Something to use, like a well to climb down: runs the story label."""
        self.things.append(f"use {uid} {x} {y} {label} {verb.replace(' ', '_')}" + (f" if:{cond}" if cond else ""))
        self.reserve(x, y, 1)

    def prop_if(self, name, x, y, cond):
        """A prop that only stands there while the flags hold, like a gate before it opens.
        It doesn't count as blocking for the reachability check: the map has to work both ways."""
        self.things.append(f"propif {name} {x} {y} {cond}")
        self.reserve(x, y, 1)

    def music_if(self, cond, track):
        """Another tune for the place once the story has got this far."""
        self.music_rules.append((cond, track))

    def trigger(self, tid, x0, y0, x1, y1, label, cond=None):
        self.things.append(f"trigger {tid} {x0} {y0} {x1} {y1} {label}" + (f" if:{cond}" if cond else ""))
        self.reserve_rect(x0, y0, x1, y1)

    # --- tidying ---
    # Props that are part of a line or a set piece and must stay exactly where they were put.
    STAY = {"fence_h", "fence_v", "fence_post", "mine_cart", "rail_h", "rail_v"}
    # Hand-placed props that still belong beside a road rather than on it.
    ROADSIDE = {"lamp", "lamp_hang", "lantern_ground", "crate", "barrel", "candles", "brazier", "bench", "banner",
                "haybale", "pumpkin", "gravestone", "grave_cross", "pillar", "pillar_broken", "rock_s", "rock_l",
                "stump", "log", "support_beam", "bone_pile", "end_pillar", "still_statue", "statue", "clock_shard"}

    @staticmethod
    def box(name, tx, ty):
        """The solid footprint of a prop in pixels as (x0, y0, x1, y1), or None for flat ones."""
        b = SOLID.get(name)
        if not b:
            return None
        sx, sy, sw, sh = b
        ax = tx * 16 + 8
        ay = ty * 16 + 15
        return ax + sx, ay + sy, ax + sx + sw - 1, ay + sy + sh - 1

    @staticmethod
    def overlap(a, b, pad=0):
        return (min(a[2], b[2]) - max(a[0], b[0]) + 1 > -pad) and (min(a[3], b[3]) - max(a[1], b[1]) + 1 > -pad)

    def road_tiles(self):
        road = {t for t in self.roads if self.inside(*t) and self.g[t[1]][t[0]] in FLOOR}
        for y in range(self.h):
            for x in range(self.w):
                if self.g[y][x] in "k_":
                    road.add((x, y))
        return road

    def _covers(self, box, tiles, need=48):
        """True if the box covers at least need square pixels of any of the tiles."""
        for yy in range(box[1] // 16, box[3] // 16 + 1):
            for xx in range(box[0] // 16, box[2] // 16 + 1):
                if (xx, yy) not in tiles:
                    continue
                cx0, cy0 = max(box[0], xx * 16), max(box[1], yy * 16)
                cx1, cy1 = min(box[2], xx * 16 + 15), min(box[3], yy * 16 + 15)
                if (cx1 - cx0 + 1) * (cy1 - cy0 + 1) >= need:
                    return True
        return False

    def _thing_tiles(self):
        spots = set()
        for t in self.things:
            p = t.split()
            if p[0] in ("npc", "chest"):
                spots.add((int(p[2]), int(p[3])))
            elif p[0] in ("sign", "board", "patrol"):
                spots.add((int(p[1]), int(p[2])))
            elif p[0] == "spawn":
                spots.add((int(p[2]), int(p[3])))
            elif p[0] in ("exit", "trigger"):
                x0, y0, x1, y1 = (int(v) for v in (p[1:5] if p[0] == "exit" else p[2:6]))
                if p[0] == "exit":
                    for yy in range(y0 - 1, y1 + 2):
                        for xx in range(x0 - 1, x1 + 2):
                            spots.add((xx, yy))
        return spots

    def tidy(self):
        """Moves small props off roads and out of each other, to the nearest sensible spot.

        Lamps, crates, signs and the like end up beside the road instead of in the middle of
        it. Returns what was moved, for the build log.
        """
        road = self.road_tiles()
        spots = self._thing_tiles()
        log = []
        placed = []  # boxes of props already settled
        movable = [self._movable(p) for p in self.props]
        order = sorted(range(len(self.props)), key=lambda i: (movable[i], i))
        baseline = len(self.check())
        for i in order:
            name, x, y = self.props[i]
            b = self.box(name, x, y)
            if not movable[i]:
                if b:
                    placed.append(b)
                continue
            if b is None or self._fits(name, x, y, road, spots, placed) and not self.crowded(name, x, y, i):
                if b:
                    placed.append(b)
                continue
            # try the closest spots first, but never one that walls something off
            for spot in self._candidates(name, x, y, road, spots, placed):
                if self.crowded(name, spot[0], spot[1], i):
                    continue
                self.props[i] = (name, spot[0], spot[1])
                if len(self.check()) <= baseline:
                    placed.append(self.box(name, *spot))
                    log.append(f"moved {name} from {x},{y} to {spot[0]},{spot[1]}")
                    break
            else:
                self.props[i] = None
                log.append(f"dropped {name} at {x},{y}: nowhere sensible nearby")
        self.props = [p for p in self.props if p is not None]
        # signs belong beside the road too
        for k, t in enumerate(self.things):
            p = t.split(" ", 3)
            if p[0] != "sign":
                continue
            x, y = int(p[1]), int(p[2])
            if (x, y) not in road:
                continue
            spot = self._sign_spot(x, y, road, spots, placed)
            if spot:
                self.things[k] = f"sign {spot[0]} {spot[1]} {p[3]}"
                spots.discard((x, y))
                spots.add(spot)
                log.append(f"moved sign from {x},{y} to {spot[0]},{spot[1]}")
        return log

    def _movable(self, prop):
        name = prop[0]
        b = SOLID.get(name)
        if not b or name in self.STAY:
            return False
        return prop in self.loose or name in self.ROADSIDE

    def _fits(self, name, x, y, road, spots, placed):
        if not self.inside(x, y) or self.g[y][x] not in FLOOR or (x, y) in road or (x, y) in spots:
            return False
        b = self.box(name, x, y)
        solid_ground = {(xx, yy) for yy in range(b[1] // 16, b[3] // 16 + 1) for xx in range(b[0] // 16, b[2] // 16 + 1)
                        if not self.inside(xx, yy) or self.g[yy][xx] not in FLOOR}
        if self._covers(b, road) or self._covers(b, solid_ground, 24) or self._covers(b, spots, 24):
            return False
        return not any(self.overlap(b, o, 2) for o in placed)

    def _candidates(self, name, x, y, road, spots, placed):
        """Free spots within four tiles, best first: close by, and beside a road if there is one."""
        found = []
        for yy in range(y - 4, y + 5):
            for xx in range(x - 4, x + 5):
                if (xx, yy) == (x, y) or not self._fits(name, xx, yy, road, spots, placed):
                    continue
                beside = any((xx + dx, yy + dy) in road for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                found.append(((xx - x) ** 2 + (yy - y) ** 2 - (3 if beside else 0), (xx, yy)))
        found.sort()
        return [spot for _, spot in found]

    def _sign_spot(self, x, y, road, spots, placed):
        best = None
        for r in range(1, 4):
            for yy in range(y - r, y + r + 1):
                for xx in range(x - r, x + r + 1):
                    if max(abs(xx - x), abs(yy - y)) != r or not self.inside(xx, yy):
                        continue
                    if self.g[yy][xx] not in FLOOR or (xx, yy) in road or (xx, yy) in spots:
                        continue
                    tile = (xx * 16, yy * 16, xx * 16 + 15, yy * 16 + 15)
                    if any(self.overlap(tile, o) for o in placed):
                        continue
                    beside = any((xx + dx, yy + dy) in road for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                    if not beside:
                        continue
                    score = (xx - x) ** 2 + (yy - y) ** 2
                    if best is None or score < best[0]:
                        best = (score, (xx, yy))
            if best is not None:
                return best[1]
        return None

    # --- checks ---
    def overlaps(self):
        """Pairs of props that still hide each other, for whoever lays out the map."""
        out = []
        for i, a in enumerate(self.props):
            for b in self.props[i + 1:]:
                if SOLID.get(a[0]) and SOLID.get(b[0]) and abs(a[1] - b[1]) < 8 and abs(a[2] - b[2]) < 8:
                    va, vb = self.view(*a), self.view(*b)
                    if va and vb and self.hides(va, vb) > 0.3 and "fence" not in a[0] + b[0]:
                        out.append(f"{a[0]} {a[1]},{a[2]} and {b[0]} {b[1]},{b[2]}")
        return out

    def blocked_tiles(self):
        blocked = set()
        for y in range(self.h):
            for x in range(self.w):
                if self.g[y][x] not in FLOOR:
                    blocked.add((x, y))
        for prop in self.props:
            if prop is None:
                continue
            name, tx, ty = prop
            box = SOLID.get(name)
            if not box:
                continue
            sx, sy, sw, sh = box
            ax = tx * 16 + 8
            ay = ty * 16 + 15
            px0, py0 = ax + sx, ay + sy
            px1, py1 = px0 + sw - 1, py0 + sh - 1
            for yy in range(py0 // 16, py1 // 16 + 1):
                for xx in range(px0 // 16, px1 // 16 + 1):
                    # only count a tile if most of it is covered, like the circle collision would
                    cx0, cy0 = max(px0, xx * 16), max(py0, yy * 16)
                    cx1, cy1 = min(px1, xx * 16 + 15), min(py1, yy * 16 + 15)
                    if (cx1 - cx0 + 1) * (cy1 - cy0 + 1) >= 96:
                        blocked.add((xx, yy))
        return blocked

    def check(self):
        """Every person, sign, exit and trigger must be reachable from the start."""
        blocked = self.blocked_tiles()
        start = self.spawns.get("start")
        assert start, self.id + ": no start spawn"
        seen = {start}
        todo = [start]
        while todo:
            x, y = todo.pop()
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                n = (x + dx, y + dy)
                if self.inside(*n) and n not in seen and n not in blocked:
                    seen.add(n)
                    todo.append(n)
        problems = []
        for t in self.things:
            p = t.split()
            kind = p[0]
            if kind in ("npc", "chest", "sign", "board", "patrol", "lamp", "use", "place"):
                if kind in ("npc", "chest", "lamp", "use", "place"):
                    x, y = int(p[2]), int(p[3])
                else:
                    x, y = int(p[1]), int(p[2])
                # the hero talks face to face, so a straight neighbour has to be reachable,
                # and the thing itself can't be standing inside a wall
                if self.g[y][x] not in FLOOR:
                    problems.append(f"{kind} {p[1] if kind in ('npc', 'chest', 'lamp', 'use', 'place') else ''} at {x},{y} stands in a wall")
                near = [(x, y + 1), (x, y - 1), (x - 1, y), (x + 1, y)]
                if not any(n in seen for n in near):
                    problems.append(f"{kind} {p[1] if kind in ('npc', 'chest', 'lamp', 'use', 'place') else ''} at {x},{y} can't be reached face to face")
            elif kind == "spawn":
                x, y = int(p[2]), int(p[3])
                if (x, y) not in seen:
                    problems.append(f"spawn {p[1]} at {x},{y} unreachable")
            elif kind in ("exit", "trigger"):
                x0, y0, x1, y1 = (int(v) for v in p[1:5]) if kind == "exit" else (int(v) for v in p[2:6])
                if not any((x, y) in seen for x in range(x0, x1 + 1) for y in range(y0, y1 + 1)):
                    problems.append(f"{kind} {p[1]} unreachable")
        return problems

    def write(self, path):
        lines = [f"# {self.name} (generated by tools/maps/build_maps.py)",
                 f"name {self.name}", f"set {self.set}", f"size {self.w} {self.h}", f"dark {self.dark}", f"sky {self.sky}",
                 f"music {self.music}"]
        for cond, track in self.music_rules:
            lines.append(f"music_if {cond} {track}")
        lines.append("ground")
        for row in self.g:
            lines.append("".join(row))
        lines.append("things")
        lines.extend(self.things)
        for name, x, y in self.props:
            lines.append(f"prop {name} {x} {y}")
        with open(path, "w") as f:
            f.write("\n".join(lines) + "\n")
