"""Small toolkit for laying out Lanternbound maps in code and writing the .txt format."""
import math
import random

FLOOR = set(".,;:_=sfpomu*icbeark")
WATER = set("~wL")
WALL = set("#WH")

# solid footprints of props, in pixels relative to the anchor (tile centre x, tile bottom y)
SOLID = {}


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
        self.spawns = {}
        self.rng = random.Random(seed)
        self.reserved = set()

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

    def noise(self, ch, density, on=None, area=None):
        x0, y0, x1, y1 = area or (0, 0, self.w - 1, self.h - 1)
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                if self.inside(x, y) and (on is None or self.g[y][x] in on) and self.rng.random() < density:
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
            self.prop(name, x, y)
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

    def board(self, x, y):
        self.things.append(f"board {x} {y}")
        self.reserve(x, y, 1)

    def patrol(self, x, y):
        self.things.append(f"patrol {x} {y}")
        self.reserve(x, y, 1)

    def exit(self, x0, y0, x1, y1, region, spawn):
        self.things.append(f"exit {x0} {y0} {x1} {y1} {region} {spawn}")
        self.reserve_rect(x0 - 1, y0 - 1, x1 + 1, y1 + 1)

    def trigger(self, tid, x0, y0, x1, y1, label, cond=None):
        self.things.append(f"trigger {tid} {x0} {y0} {x1} {y1} {label}" + (f" if:{cond}" if cond else ""))
        self.reserve_rect(x0, y0, x1, y1)

    # --- checks ---
    def blocked_tiles(self):
        blocked = set()
        for y in range(self.h):
            for x in range(self.w):
                if self.g[y][x] not in FLOOR:
                    blocked.add((x, y))
        for name, tx, ty in self.props:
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
            if kind in ("npc", "chest", "sign", "board", "patrol"):
                if kind in ("npc", "chest"):
                    x, y = int(p[2]), int(p[3])
                else:
                    x, y = int(p[1]), int(p[2])
                # the hero talks face to face, so a straight neighbour has to be reachable,
                # and the thing itself can't be standing inside a wall
                if self.g[y][x] not in FLOOR:
                    problems.append(f"{kind} {p[1] if kind in ('npc', 'chest') else ''} at {x},{y} stands in a wall")
                near = [(x, y + 1), (x, y - 1), (x - 1, y), (x + 1, y)]
                if not any(n in seen for n in near):
                    problems.append(f"{kind} {p[1] if kind in ('npc', 'chest') else ''} at {x},{y} can't be reached face to face")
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
                 f"music {self.music}", "ground"]
        for row in self.g:
            lines.append("".join(row))
        lines.append("things")
        lines.extend(self.things)
        for name, x, y in self.props:
            lines.append(f"prop {name} {x} {y}")
        with open(path, "w") as f:
            f.write("\n".join(lines) + "\n")
