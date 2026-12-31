"""Draws every sprite in the game and packs them into atlas pages.

Run from anywhere:  python3 tools/art/build.py
Output goes straight into src/main/resources, so a normal Gradle build picks it up.
"""
import os
import sys
import time

sys.path.insert(0, os.path.dirname(__file__))

import air
import doll
import finish
import font
import foes
import ground
import hats
import hero
import home
import javadata
import memories
import nighttold
import chapters
import crowd
import pack
import people
import pets
import props
import sagafolk
import sagaitems
import sagaprops
import scenes
import skies
import standing
import storypictures
import ui
import wares
import wildlife

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
RES = os.path.join(ROOT, "src/main/resources/assets/lanternbound")
PAGES = os.path.join(RES, "textures/atlas")
INDEX = os.path.join(RES, "content/atlas.txt")
GROUND = os.path.join(RES, "content/ground.txt")


def main():
    start = time.time()
    sprites = {}
    meta = {}
    font.build(sprites, meta)
    hero.build(sprites, meta)
    doll.build(sprites)
    props.build(sprites, javadata.props(), javadata.swaying())
    people.build(sprites, javadata.npcs())
    pets.build(sprites)
    hats.build(sprites)
    foes.build(sprites, javadata.enemies(), javadata.bosses())
    nighttold.finishing(sprites)
    wildlife.build(sprites)
    crowd.build(sprites)
    ui.build(sprites, javadata.items(), javadata.boss_bullets())
    scenes.build(sprites)
    skies.build(sprites)
    standing.build(sprites)
    sagaitems.build(sprites)
    wares.build(sprites)
    chapters.build(sprites)
    air.build(sprites)
    finished(sprites)
    missing = check(sprites)
    if missing:
        sys.exit("missing sprites:\n  " + "\n  ".join(missing))
    os.makedirs(PAGES, exist_ok=True)
    for old in os.listdir(PAGES):
        if old.startswith("atlas") and old.endswith(".png"):
            os.remove(os.path.join(PAGES, old))
    count, heights = pack.pack(sprites, PAGES, INDEX, meta)
    ground.write(GROUND)
    print("%d sprites on %d page(s) %s in %.1fs" % (len(sprites), count, heights, time.time() - start))


# where lines take the colour of what they run round: everything that stands in the world or lies in a bag
OUTDOORS = ("npc.", "e.", "boss.", "p.", "crit.", "i.", "trophy.", "portrait.")


def finished(sprites):
    done = {}
    for name, entry in sprites.items():
        # the hero's own face is dyed while the game runs, so nobody knows yet what colour its lines would have
        if name.startswith(OUTDOORS) and not name.endswith(".flash") and not name.startswith("portrait.hero."):
            img = entry[0]
            if id(img) not in done:
                # small animals are drawn flat and get some light and shade as well; the original is kept with it,
                # or its number could go to somebody else
                done[id(img)] = (img, finish.soften(finish.model(img) if name.startswith("crit.") else img))
            sprites[name] = (done[id(img)][1],) + tuple(entry[1:])


def check(sprites):
    """Names the game asks for by pattern; a typo here would show the magenta 'missing' square."""
    need = []
    for nid in javadata.npcs():
        need += ["npc.%s.%s%d" % (nid, d, f) for d in "dlur" for f in (0, 1)]
    for eid in javadata.enemies():
        need += ["e.%s.%s.%s" % (eid, s, f) for s in "lr" for f in ("0", "1", "wind", "act")]
    for bid in javadata.bosses():
        need += ["boss.%s.%s" % (bid, f) for f in ("idle0", "idle1", "idle2", "idle3", "wind", "act")]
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
    need += ["hero.%s.doll%s" % (layer, pose) for layer in doll.LAYERS for pose in doll.POSES]
    need += ["pet.%s.%s.%s%s" % (k, d, pose, o) for k in javadata.pet_kinds() for d in "lr"
             for pose in pets.POSES + ("rest",) for o in ("", ".o")]
    need += ["hat.%s.%s%d" % (h, d, f) for h in javadata.hats() for d in "dulr" for f in (0, 1)]
    need += ["hat.%s.%s" % (h, v) for h in javadata.hats() for v in ("icon", "big")]
    need += ["trophy." + t + big for t in javadata.trophy_icons() for big in ("", ".big")] + ["ui.niche", "ui.niche.hero", "ui.mirror", "ui.song_corner", "ui.gramophone", "ui.card", "ui.card_dim"]
    need += ["sky.standing.%d" % i for i in range(6)] + ["sky.skill." + n for n in standing.SKILLS]
    need += ["sky.slayer." + n for n in standing.SLAYERS] + ["sky.way." + n for n in standing.WAYS]
    need += ["ui.tab." + t for t in home.TABS] + ["ui.medal.%d" % t for t in range(4)]
    need += ["fx.zed.0", "fx.zed.1", "fx.zed.2", "fx.firefly.0", "fx.firefly.1", "fx.heart.0", "fx.heart.1", "fx.note.0", "fx.note.1"]
    need += ["ui.lucky.%d%s" % (t, o) for t in range(1, 5) for o in ("", ".open")]
    need += ["portrait.hero.%s" % l for l in ("skin", "hair", "cloak", "line", "scarf", "eyes", "beard")]
    need += ["skill.%d" % i for i in range(4)]
    need += ["ui.icon." + n for n in ("heart", "spark", "lock", "empty", "glimmer", "mended", "rank0", "rank1", "rank2", "rank3", "rank4",
                                      "secret", "secret_dim")]
    need += ["fx.bat.0", "fx.bat.1", "fx.confetti", "fx.leaf", "fx.lucky_orb"]
    need += ["ui.emote." + n for n in ("excl", "question", "heart", "music", "sweat", "dots", "anger", "spark")]
    need += ["ui.cursor", "ui.next", "ui.pin", "ui.mark", "ui.mark_tale", "ui.marker_post", "map.forgotten", "map.forgotten.grey", "ui.missing", "ui.marker_story", "ui.marker_quest",
             "ui.cloth", "ui.paper", "ui.slot.off", "ui.slot.on", "ui.slot.ready", "ui.slot.bag", "ui.flourish", "ui.bookmark", "ui.bow"] + ["ui.sheet." + n for n in ("paper", "page", "board", "cover", "burlap", "stone")] + ["ui.corner%s%s" % (a, b) for a in ("", "_big", "_light", "_light_big") for b in ("", ".tr", ".bl", ".br")]
    need += ["fx.shadow", "fx.shadow_s", "fx.shadow_l", "fx.dark_hole", "fx.glow_s", "fx.glow_m", "fx.glow_l", "fx.echo_orb",
             "fx.warn_dot", "fx.star", "fx.plus", "fx.petal", "fx.snow", "fx.ash",
             "fx.mote", "sky.cloud0", "sky.dark0", "sky.isle0", "fx.p_bolt.0", "fx.glimmer.0", "fx.puff.0", "fx.echo.0", "fx.swoosh.da.3", "fx.steel.23", "fx.hilt.23", "fx.hammer.2"]
    need += ["map.world", "map.fog", "map.node", "map.node_lit", "title.logo", "title.lantern", "title.lantern_big", "title.bank0", "title.bank1"]
    need += ["title.isle%d" % i for i in range(5)]
    need += ["retire." + n for n in ("house", "house_snow", "glow", "glow_snow", "planks", "bench", "bed", "quilt", "lantern", "stone",
                                     "crop0", "crop1", "crop2", "crop3", "road", "hill0", "hill1", "hill2", "hill3", "dusk", "night",
                                     "room", "shade", "patch", "soil")]
    need += ["ui.letter", "ui.seal_bird", "ui.seal_goose", "ui.tab.tales"] + ["ui.arrow.%d" % i for i in range(8)]
    need += ["npc.%s_still.%s%d" % (n, d, f) for n in sagafolk.STILL for d in "dulr" for f in (0, 1)]
    need += ["npc.%s.%s%d" % (n, d, f) for n in ("goose_bag", "goose_hat") for d in "dulr" for f in range(6)]
    need += ["p.%s.grey" % n for n in sagaprops.GREYED]
    need += ["crit.%s.%s%s" % (n, d, f) for n in wildlife.CHARTS for d in "lr" for f in wildlife.POSES] + ["crit.flutter_%s.%d" % (n, f) for n in wildlife.WINGS for f in range(4)]
    need += ["boss.gulp.hungry%s" % f for f in (0, 1, 2, 3, "wind", "act")]
    need += ["fx.%s.%s%d" % (n, d, f) for n in ("nightmoth", "huntowl", "huntfox") for d in "lr" for f in (0, 1)]
    for v in memories.VISIONS:
        need.append("vision." + v)
    need += ["vision." + v for v in storypictures.LAYERS]
    need += ["card." + c for c in chapters.CARDS]
    need += ["air." + n for n in air.CHARTS] + ["air.beam%d" % i for i in range(3)]
    return [n for n in need if n not in sprites]


if __name__ == "__main__":
    main()
