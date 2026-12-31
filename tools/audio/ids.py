"""Lists every sound and music id the game can ask for, read straight from the sources.

python3 tools/audio/ids.py  prints them; build.py uses the same lists.
"""
import os
import re

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
JAVA = os.path.join(ROOT, "src/main/java/dev/softwarevault/lanternbound/game")
CONTENT = os.path.join(ROOT, "src/main/resources/assets/lanternbound/content")


def _java_files():
    for d, _, files in os.walk(JAVA):
        for f in files:
            if f.endswith(".java"):
                yield os.path.join(d, f)


def sounds():
    ids = set()
    for path in _java_files():
        src = open(path, encoding="utf-8").read()
        # every string literal inside a play(...) call, so "a" : "b" choices count too
        for m in re.finditer(r'\.play\(', src):
            depth, i = 1, m.end()
            while i < len(src) and depth:
                depth += {"(": 1, ")": -1}.get(src[i], 0)
                i += 1
            ids.update(re.findall(r'"([a-z0-9_]+)"', src[m.end():i]))
        # handed over by name: notices, voices, footsteps and what a pet says
        ids.update(re.findall(r'"(quest_done_big|quest_done|trophy|blip_[a-z]+|step_[a-z]+|wild_[a-z]+|amb_[a-z_]+|pet_(?:chirp|purr|boop))"', src))
    ids.discard("bark_")
    ids.discard("_")  # the joiner in "bark_" + id + "_" + n
    # footsteps per terrain
    terrain = open(os.path.join(JAVA, "world/Terrain.java"), encoding="utf-8").read()
    ids.update(re.findall(r'"(step_[a-z]+)"', terrain))
    # what lamps, levers, bubbles and note stones sound like
    lamps = open(os.path.join(JAVA, "world/Lamps.java"), encoding="utf-8").read()
    ids.update(re.findall(r'new Kind\("[^"]*", "[^"]*", "[^"]*", "([a-z0-9_]+)"', lamps))
    # voice blips and barks from the people table
    npcs = open(os.path.join(JAVA, "data/Npcs.java"), encoding="utf-8").read()
    ids.update(re.findall(r'"(blip_[a-z]+)"', npcs))
    for d, _, files in os.walk(os.path.join(CONTENT, "story")):
        for f in files:
            for line in open(os.path.join(d, f), encoding="utf-8"):
                m = re.match(r"! sound ([a-z0-9_]+)", line)
                if m:
                    ids.add(m.group(1))
    return sorted(ids)


def barks():
    """(npc id, number of barks) from the people table."""
    npcs = open(os.path.join(JAVA, "data/Npcs.java"), encoding="utf-8").read()
    out = []
    for m in re.finditer(r'add\("([a-z_]+)", "[^"]*", (?:true|false), "blip_[a-z]+", [0-9.]+f, (\d+), (?:true|false)\)', npcs):
        if int(m.group(2)) > 0:
            out.append((m.group(1), int(m.group(2))))
    return out


def music():
    tracks = set()
    for d, _, files in os.walk(os.path.join(CONTENT, "maps")):
        for f in files:
            for line in open(os.path.join(d, f), encoding="utf-8"):
                if line.startswith("music "):
                    tracks.add(line.split()[1])
    for d, _, files in os.walk(os.path.join(CONTENT, "story")):
        for f in files:
            for line in open(os.path.join(d, f), encoding="utf-8"):
                m = re.match(r"! music ([a-z0-9_]+)", line)
                if m and m.group(1) != "none":
                    tracks.add(m.group(1))
    for path in _java_files():
        src = open(path, encoding="utf-8").read()
        tracks.update(re.findall(r'game\.music\("([a-z_]+)"\)', src))
    regions = open(os.path.join(JAVA, "data/Regions.java"), encoding="utf-8").read()
    bosses = open(os.path.join(JAVA, "data/Bosses.java"), encoding="utf-8").read()
    tracks.update(re.findall(r'"(boss(?:_[a-z]+)?)"', bosses))
    for m in re.finditer(r'add\("[a-z]+", "[^"]+", "[^"]+", EnumSet[^)]*\),\s*\n?\s*\d+, List\.of\([^)]*\), "[a-z_]*", "([a-z_]+)"', regions):
        tracks.add(m.group(1))
    return sorted(t for t in tracks if t)


if __name__ == "__main__":
    s = sounds()
    print(len(s), "sounds:", " ".join(s))
    b = barks()
    print(len(b), "people with barks:", b)
    print("music:", music())
