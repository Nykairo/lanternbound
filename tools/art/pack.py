"""Packs sprites into atlas pages and writes the index the game reads."""

from PIL import Image

PAGE = 1024
PAD = 1


class _Page:
    """Keeps the skyline of what is placed so far and puts every sprite where that rises least."""

    def __init__(self):
        self.line = [(0, 0, PAGE)]      # x, y, width, from left to right
        self.placed = {}

    def _spot(self, w, h):
        best = None
        for i, (x, _, _) in enumerate(self.line):
            if x + w > PAGE:
                break
            top, room, k = 0, w, i
            while room > 0:
                top = max(top, self.line[k][1])
                room -= self.line[k][2]
                k += 1
            if top + h <= PAGE and (best is None or top < best[0]):
                best = (top, x)
        return best

    def place(self, name, w, h):
        spot = self._spot(w, h)
        if spot is None:
            return False
        y, x = spot
        self.placed[name] = (x, y)
        out = []
        for (sx, sy, sw) in self.line:
            if sx + sw <= x or sx >= x + w:
                out.append((sx, sy, sw))
                continue
            if sx < x:
                out.append((sx, sy, x - sx))
            if sx + sw > x + w:
                out.append((x + w, sy, sx + sw - x - w))
        out.append((x, y + h, w))
        out.sort()
        line = [out[0]]
        for (sx, sy, sw) in out[1:]:
            if line[-1][1] == sy:
                line[-1] = (line[-1][0], sy, line[-1][2] + sw)
            else:
                line.append((sx, sy, sw))
        self.line = line
        return True


# What is on screen together lies on the same page, so the graphics card has to switch less often. The game only keeps
# the pages in memory that it has drawn from lately, so what is rarely seen lies together, too, and not in between.
SHELVES = [
    # there all the time
    ("font", "ui", "fx", "hero", "hat", "pet", "i", "npc", "sky", "air", "crit", "skill", "trophy", "wisps"),
    ("p",),
    # in a fight
    ("e",),
    # when somebody talks
    ("portrait",),
    # one at a time
    ("boss",),
    # once in a while
    ("map", "title", "card", "vision", "retire"),
]


def _shelf(name):
    kind = name.split(".", 1)[0]
    for i, kinds in enumerate(SHELVES):
        if kind in kinds:
            return i
    return len(SHELVES)


def _unit(name):
    """A boss is never spread over two pages: all of it, or none of it."""
    part = name.split(".")
    return part[1] if part[0] == "boss" else ""


def _pack_pages(items):
    """items: list of (name, img), shelf by shelf and biggest first. A sprite goes on the first page of its shelf that has
    room for it; a shelf may begin on what the one before has left over."""
    pages = [_Page()]
    shelf, first = -1, 0
    k = 0
    while k < len(items):
        name = items[k][0]
        n = k + 1
        if _unit(name):
            while n < len(items) and _unit(items[n][0]) == _unit(name):
                n += 1
        if _shelf(name) != shelf:
            shelf, first = _shelf(name), len(pages) - 1
        group = items[k:n]
        for i in range(first, len(pages) + 1):
            if i == len(pages):
                pages.append(_Page())
            before = list(pages[i].line)
            done = []
            for part, img in group:
                w, h = img.size[0] + PAD, img.size[1] + PAD
                if w > PAGE or h > PAGE:
                    raise ValueError("sprite %s is too big for a page" % part)
                if not pages[i].place(part, w, h):
                    break
                done.append(part)
            if len(done) == len(group):
                break
            pages[i].line = before
            for part in done:
                del pages[i].placed[part]
            if not pages[i].placed:
                raise ValueError("%s doesn't fit on one page" % _unit(name))
        k = n
    return [page.placed for page in pages]


def _drawn_as(sprites):
    """Pictures that are the same to the last pixel (a step that looks like a breath) share one place
    on the page. Returns name -> the name of the one that is really there."""
    first = {}
    return {name: first.setdefault((sprites[name][0].size, sprites[name][0].tobytes()), name) for name in sorted(sprites)}


def pack(sprites, out_dir, index_path, meta):
    """sprites: name -> (img, ox, oy). Writes atlasN.png pages and the index."""
    drawn_as = _drawn_as(sprites)
    items = [(name, sprites[name]) for name in sorted(set(drawn_as.values()))]
    # bosses in the order of how much room they need, the big ones first, so the small ones fill what is left
    room = {}
    for name, (img, _, _) in items:
        room[_unit(name)] = room.get(_unit(name), 0) + img.size[0] * img.size[1]
    items.sort(key=lambda kv: (_shelf(kv[0]), -room[_unit(kv[0])], _unit(kv[0]), -kv[1][0].size[1], -kv[1][0].size[0], kv[0]))
    pages = _pack_pages([(name, data[0]) for name, data in items])

    lines = ["# lanternbound atlas, generated by tools/art/build.py"]
    used_height = []
    for p, placed in enumerate(pages):
        h = 0
        for name, (x, y) in placed.items():
            h = max(h, y + sprites[name][0].size[1])
        # keep pages square-ish powers of two so drivers stay happy
        page_h = 64
        while page_h < h:
            page_h *= 2
        used_height.append(page_h)
        img = Image.new("RGBA", (PAGE, page_h), (0, 0, 0, 0))
        for name, (x, y) in placed.items():
            img.paste(sprites[name][0], (x, y))
        img.save("%s/atlas%d.png" % (out_dir, p), optimize=True)
        lines.append("page %d atlas%d.png %d %d" % (p, p, PAGE, page_h))

    where = {name: (p, x, y) for p, placed in enumerate(pages) for name, (x, y) in placed.items()}
    for name in sorted(sprites, key=lambda n: (where[drawn_as[n]][0], n)):
        p, x, y = where[drawn_as[name]]
        img, ox, oy = sprites[name]
        lines.append("s %s %d %d %d %d %d %d %d" % (name, p, x, y, img.size[0], img.size[1], ox, oy))

    for code, adv in sorted(meta.get("font", {}).items()):
        lines.append("f %d %d" % (code, adv))

    with open(index_path, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines) + "\n")
    return len(pages), used_height
