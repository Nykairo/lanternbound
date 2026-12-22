"""Draws every sprite in the game and packs them into atlas pages.

Run from anywhere:  python3 tools/art/build.py
Output goes straight into src/main/resources, so a normal Gradle build picks it up.
"""
import os
import sys
import time

sys.path.insert(0, os.path.dirname(__file__))

import font
import foes
import hats
import hero
import home
import javadata
import pack
import people
import pets
import props
import scenes
import tiles
import ui

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
RES = os.path.join(ROOT, "src/main/resources/assets/lanternbound")
PAGES = os.path.join(RES, "textures/atlas")
INDEX = os.path.join(RES, "content/atlas.txt")


def main():
    start = time.time()
    sprites = {}
    meta = {}
    font.build(sprites, meta)
    hero.build(sprites, meta)
    tiles.build(sprites, javadata.terrains(), javadata.tilesets())
    props.build(sprites, javadata.props())
    people.build(sprites, javadata.npcs())
    pets.build(sprites)
    hats.build(sprites)
    foes.build(sprites, javadata.enemies(), javadata.bosses())
    ui.build(sprites, javadata.items(), javadata.boss_bullets())
    scenes.build(sprites)
    missing = check(sprites)
    if missing:
        sys.exit("missing sprites:\n  " + "\n  ".join(missing))
    os.makedirs(PAGES, exist_ok=True)
    for old in os.listdir(PAGES):
        if old.startswith("atlas") and old.endswith(".png"):
            os.remove(os.path.join(PAGES, old))
    count, heights = pack.pack(sprites, PAGES, INDEX, meta)
    print("%d sprites on %d page(s) %s in %.1fs" % (len(sprites), count, heights, time.time() - start))


def check(sprites):
    """Names the game asks for by pattern; a typo here would show the magenta 'missing' square."""
    need = []
    for nid in javadata.npcs():
        need += ["npc.%s.%s%d" % (nid, d, f) for d in "dlur" for f in (0, 1)]
    for eid in javadata.enemies():
        need += ["e.%s.%s.%s" % (eid, s, f) for s in "lr" for f in ("0", "1", "wind", "act")]
    for bid in javadata.bosses():
        need += ["boss.%s.%s" % (bid, f) for f in ("idle0", "idle1", "wind", "act")]
    for iid in javadata.items():
        need.append("i." + iid)
    for name, frames in javadata.props().items():
        need.append("p." + name)
    for b in javadata.boss_bullets():
        need += ["fx.%s.0" % b, "fx.%s.1" % b]
    for proj in {e["proj"] for e in javadata.enemies().values() if e["proj"]}:
        need += ["fx.%s.0" % proj, "fx.%s.1" % proj]
    for layer in hero.LAYERS:
        need += ["hero.%s.sit" % layer, "hero.%s.sleep" % layer]
        need += ["hero.%s.%s" % (layer, f) for f in ("yawnd0", "yawnd1", "sitd0", "sitd1", "dozed0", "dozed1")]
    need += ["pet.%s.%s.%s%s" % (k, d, pose, o) for k in javadata.pet_kinds() for d in "lr"
             for pose in pets.POSES + ("rest",) for o in ("", ".o")]
    need += ["hat.%s.%s%d" % (h, d, f) for h in javadata.hats() for d in "dulr" for f in (0, 1)]
    need += ["hat.%s.%s" % (h, v) for h in javadata.hats() for v in ("icon", "big")]
    need += ["trophy." + t for t in javadata.trophy_icons()]
    need += ["ui.tab." + t for t in home.TABS] + ["ui.medal.%d" % t for t in range(4)]
    need += ["fx.zed.0", "fx.zed.1", "fx.zed.2", "fx.firefly.0", "fx.firefly.1", "fx.heart.0", "fx.heart.1"]
    need += ["portrait.hero.%s" % l for l in ("skin", "hair", "cloak", "line", "scarf", "eyes", "beard")]
    need += ["skill.%d" % i for i in range(4)]
    need += ["ui.icon." + n for n in ("heart", "spark", "lock", "empty", "glimmer", "mended", "rank0", "rank1", "rank2", "rank3", "rank4",
                                      "secret", "secret_dim")]
    need += ["fx.bat.0", "fx.bat.1", "fx.confetti", "fx.leaf", "fx.lucky_orb"]
    need += ["ui.emote." + n for n in ("excl", "question", "heart", "music", "sweat", "dots", "anger", "spark")]
    need += ["ui.cursor", "ui.next", "ui.pin", "ui.mark", "ui.missing", "ui.marker_story", "ui.marker_quest",
             "ui.corner", "ui.corner.tr", "ui.corner.bl", "ui.corner.br", "ui.corner_light"]
    need += ["fx.shadow", "fx.shadow_s", "fx.shadow_l", "fx.dark_hole", "fx.glow_s", "fx.glow_m", "fx.glow_l", "fx.echo_orb",
             "fx.warn_dot", "fx.warn_16", "fx.warn_32", "fx.warn_48", "fx.star", "fx.plus", "fx.petal", "fx.snow", "fx.ash",
             "fx.mote", "fx.cloud", "fx.void_cloud", "fx.p_bolt.0", "fx.glimmer.0", "fx.puff.0", "fx.echo.0", "fx.swoosh.da.0"]
    need += ["map.world", "map.fog", "map.node", "map.node_lit", "title.logo", "title.isles", "title.lantern"]
    need += ["retire." + n for n in ("house", "planks", "bench", "bed", "window", "lantern", "stone", "crop0", "crop1", "crop2", "crop3")]
    for v in scenes.VISIONS:
        need.append("vision." + v)
    for t, (variants, kind) in javadata.terrains().items():
        if kind == "FLOOR":
            need.append("t.%s.0" % t)
            need += ["te.%s.%d" % (t, m) for m in range(1, 16)]
        elif kind == "WATER":
            need += ["t.%s.%d" % (t, f) for f in range(3)]
        elif kind == "WALL":
            need += ["t.%s_face.0" % t, "t.%s_top.0" % t]
    return [n for n in need if n not in sprites]


if __name__ == "__main__":
    main()
