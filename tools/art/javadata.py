"""Reads ids straight out of the Java data tables, so the art always matches the game."""
import os
import re

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
GAME = os.path.join(ROOT, "src/main/java/dev/softwarevault/lanternbound/game")


def _read(rel):
    with open(os.path.join(GAME, rel), encoding="utf-8") as f:
        return f.read()


def npcs():
    """id -> (name, has_portrait)"""
    out = {}
    for m in re.finditer(r'add\("([a-z_]+)", "([^"]+)", (true|false),', _read("data/Npcs.java")):
        out[m.group(1)] = (m.group(2), m.group(3) == "true")
    return out


def enemies():
    """id -> dict(ai, radius, flying, elite, proj)"""
    src = _read("data/Enemies.java")
    out = {}
    for m in re.finditer(r'add\("([a-z_]+)", "[^"]+", Ai\.([A-Z]+), [^,]+, [^,]+, [^,]+, [^,]+, (\d+), (true|false), "([a-z_]*)", [^,]+, "[a-z_]*", [^,]+, (true|false)', src):
        out[m.group(1)] = dict(ai=m.group(2), radius=int(m.group(3)), flying=m.group(4) == "true", proj=m.group(5), elite=m.group(6) == "true")
    for m in re.finditer(r'foe\("([a-z_]+)", "[^"]+", Ai\.([A-Z]+),', src):
        ai = m.group(2)
        out[m.group(1)] = dict(ai=ai, radius=6, flying=ai in ("FLYER", "WISP"), proj="", elite=False)
    for m in re.finditer(r'shooter\("([a-z_]+)", "[^"]+", [^,]+, [^,]+, [^,]+, "([a-z_]+)"', src):
        out[m.group(1)] = dict(ai="SHOOTER", radius=6, flying=False, proj=m.group(2), elite=False)
    for m in re.finditer(r'elite\("([a-z_]+)", "[^"]+", Ai\.([A-Z]+), [^,]+, [^,]+, [^,]+, (\d+), "([a-z_]*)"', src):
        out[m.group(1)] = dict(ai=m.group(2), radius=int(m.group(3)), flying=m.group(2) == "FLYER", proj=m.group(4), elite=True)
    return out


def items():
    """id -> (type, effect)"""
    src = _read("data/Items.java")
    out = {}
    for m in re.finditer(r'weapon\("([a-z_]+)", "[^"]+", \d+, \d+, \d+, Effect\.([A-Z_]+)', src):
        out[m.group(1)] = ("WEAPON", m.group(2))
    for m in re.finditer(r'armor\("([a-z_]+)"', src):
        out[m.group(1)] = ("ARMOR", "NONE")
    for m in re.finditer(r'charm\("([a-z_]+)", "[^"]+", [^E]*Effect\.([A-Z_]+)', src):
        out[m.group(1)] = ("CHARM", m.group(2))
    for m in re.finditer(r'consumable\("([a-z_]+)", "[^"]+", Effect\.([A-Z_]+)', src):
        out[m.group(1)] = ("CONSUMABLE", m.group(2))
    for m in re.finditer(r'material\("([a-z_]+)"', src):
        out[m.group(1)] = ("MATERIAL", "NONE")
    for m in re.finditer(r'key\("([a-z_]+)"', src):
        out[m.group(1)] = ("KEY", "NONE")
    out["echo_crate"] = ("CRATE", "OPEN")
    return out


def pet_kinds():
    src = _read("content/Pets.java")
    body = src[src.index("public enum Kind {"):src.index("public final boolean floats")]
    return [m.lower() for m in re.findall(r"([A-Z]+)\((?:true|false)\)", body)]


def hats():
    return re.findall(r'^\t\that\("([a-z]+)"', _read("content/Hats.java"), re.M)


def trophy_icons():
    """Every icon name Trophies.java can hand out."""
    src = _read("content/Trophies.java")
    names = {"cup_bronze"}
    names.update(re.findall(r'"(cup_[a-z]+|gem|egg|scale|tooth|medal|skull|shell|fish|star|ribbon)"', src))
    return sorted(names)


def props():
    """name -> frames"""
    src = _read("world/Props.java")
    out = {}
    for m in re.finditer(r'(?:solid|plant|decal|standing)\("([a-z_0-9]+)"(?:, (\d+), [\d.]+f?\))?', src):
        out[m.group(1)] = 1
    for m in re.finditer(r'decal\("([a-z_0-9]+)", (\d+), ', src):
        out[m.group(1)] = int(m.group(2))
    for m in re.finditer(r'new PropDef\("([a-z_0-9]+)", (\d+),', src):
        out[m.group(1)] = int(m.group(2))
    for m in re.finditer(r'\("([a-z_0-9]+)"[^\n]*\.animated\((\d+),', src):
        out[m.group(1)] = int(m.group(2))
    return out


def swaying():
    """Plants the wind gets hold of: the ones with a single picture."""
    src = _read("world/Props.java")
    names = set(re.findall(r'plant\("([a-z_0-9]+)"', src))
    names.update(re.findall(r'new PropDef\("([a-z_0-9]+)"[^\n]*, true\)\)', src))
    return {n for n in names if props().get(n) == 1}


def bosses():
    """id -> (radius, style)"""
    src = _read("data/Bosses.java")
    out = {}
    for m in re.finditer(r'add\("([a-z_]+)", "[^"]+", "[^"]+", "[a-z]+", \d+, [\d.]+f, [\d.]+f, [\d.]+f, (\d+), \d+, Style\.([A-Z]+)', src):
        out[m.group(1)] = (int(m.group(2)), m.group(3))
    return out


def boss_bullets():
    return sorted(set(re.findall(r'"(b_[a-z]+)"', _read("data/Bosses.java") + _read("entity/Boss.java"))))


def terrains():
    """sprite name -> variants, kind"""
    out = {}
    for m in re.finditer(r'[A-Z]+\(\'.\', "([a-z]+)", -?\d+, Kind\.([A-Z]+), (\d+)\)', _read("world/Terrain.java")):
        name, kind, var = m.group(1), m.group(2), int(m.group(3))
        out[name] = (max(var, out.get(name, (0, ""))[0]), kind)
    return out


def tilesets():
    return sorted(set(re.findall(r'"([a-z]+)", (?:true|false)\);', _read("data/Regions.java"))))


if __name__ == "__main__":
    print(len(npcs()), "npcs", len(enemies()), "enemies", len(items()), "items", len(props()), "props", len(bosses()), "bosses")
    print(terrains())
    print(tilesets())
    print(boss_bullets())
