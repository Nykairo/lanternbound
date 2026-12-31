"""Lays out every Lanternbound region and writes the map files the game loads.

Run from the repository root:  python3 tools/maps/build_maps.py
It refuses to write anything if a person, sign, exit or trigger can't be reached.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
import mapkit
import isle_extras
import night_maps
import story_extras
from mapkit import Map

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
OUT = os.path.join(ROOT, "src/main/resources/assets/lanternbound/content/maps")
PROPS = os.path.join(ROOT, "src/main/java/dev/softwarevault/lanternbound/game/world/Props.java")
ATLAS = os.path.join(ROOT, "src/main/resources/assets/lanternbound/content/atlas.txt")


def hearthstead():
    m = Map("hearthstead", "Hearthstead", "meadow", 44, 30, ".", 0.0, "day", "home", seed=11)
    m.noise(",", 0.07)
    m.noise(";", 0.05, on=".")
    m.border(" ", 2, 1)
    m.opening(41, 13, 43, 16, ".")
    m.opening(3, 27, 6, 29, ".")
    m.path([(16, 11), (22, 13), (30, 14), (43, 14)], "_", 2)
    m.path([(16, 11), (12, 17), (8, 23), (5, 29)], "_", 1)
    m.disc(30, 21, 4, 2.6, "~", 0.2)
    m.disc(30, 21, 5.4, 3.6, "s", 0.15)
    m.disc(30, 21, 4, 2.6, "~", 0.2)
    m.reserve_rect(25, 17, 36, 25)
    m.prop("hearth_house", 16, 9)
    m.reserve_rect(12, 6, 20, 10)
    m.prop("great_lantern", 27, 8)
    m.reserve_rect(25, 6, 29, 9)
    m.prop("garden_bed", 9, 12)
    m.prop("garden_bed", 9, 15)
    m.reserve_rect(7, 11, 11, 16)
    m.prop("beehive", 5, 10)
    m.prop("beehive", 6, 12)
    m.prop("well", 21, 17)
    m.reserve_rect(19, 16, 23, 18)
    m.prop("bench", 13, 13)
    m.prop("rocking_chair", 19, 10)
    m.fence(24, 34, 11, gaps=(29,))
    for (x, y) in ((22, 11), (29, 15), (39, 12)):
        m.prop("lamp", x, y)
    m.sign(37, 16, "Hearthstead | Population: two, and a spark.")
    m.chest("hs_honey", 4, 21, "honey_bread", 3)
    m.board(24, 16)
    m.npc("odile", 19, 12, "left", "mark:!pro.started", "mark:done.st_first_echo,!pro.echo_back", "mark:ch10.done,!ch10.odile",
          "mark:ending,!night", "mark:morning,!morning.talked", "mark:quest.t_rook_2,!rook.odile",
          "mark:quest.t_recipe_2,!recipe.odile", "mark:quest.t_sparks_2,!spark.kettle", "if:!away.odile")
    m.npc("pip", 24, 13, "down", "if:!pip_gone,!pip.down")
    # Hollis comes home with you from the Gulp and never quite leaves again
    m.npc("hollis", 15, 13, "right", "if:hollis.home", "mark:!hollis.home_talked", "mark:quest.t_sparks_4,!spark.hollis")
    m.spawn("start", 19, 14)
    m.spawn("from_lanternvale", 40, 15)
    m.spawn("from_frostbell", 5, 26)
    m.spawn("from_well", 21, 19)
    m.use("well", 21, 17, "hs_well", "Look down")
    m.exit(43, 13, 43, 16, "lanternvale", "from_hearthstead")
    m.exit(3, 29, 6, 29, "frostbell", "from_hearthstead")
    m.scatter(["tree_oak", "tree_fruit", "tree_birch"], 26, on=".,;")
    m.scatter(["bush", "bush_berry", "rock_s"], 10, on=".,;")
    m.scatter(["flowers_a", "flowers_b", "flowers_c", "pebbles"], 30, on=".,;", margin=0)
    return m


def lanternvale():
    m = Map("lanternvale", "Lanternvale", "town", 58, 42, ".", 0.25, "dusk", "town", seed=12)
    m.noise(",", 0.05)
    m.border("H", 2, 1)
    m.disc(28, 18, 11, 7, "=", 0.1)
    m.path([(1, 19), (17, 19), (28, 19), (40, 19), (56, 21)], "=", 3)
    m.path([(28, 12), (28, 25), (25, 40)], "=", 3)
    m.path([(17, 19), (8, 17), (7, 9), (9, 0)], "_", 2)
    m.path([(28, 12), (28, 1)], "_", 2)
    m.path([(40, 19), (48, 12), (56, 9)], "_", 2)
    m.rect(40, 29, 55, 39, ":")
    m.noise(".", 0.2, on=":", area=(40, 29, 55, 39))
    m.opening(0, 18, 2, 21, "=")
    m.opening(8, 0, 10, 2, "_")
    m.opening(27, 0, 29, 2, "_")
    m.opening(55, 8, 57, 10, "_")
    m.opening(55, 20, 57, 22, "=")
    m.opening(24, 39, 26, 41, "=")
    m.prop("great_lantern", 28, 13)
    m.prop("fountain", 28, 18)
    m.reserve_rect(24, 11, 32, 20)
    m.prop("town_hall", 21, 8)
    m.reserve_rect(17, 4, 25, 9)
    m.prop("house_shop", 13, 14)
    m.reserve_rect(10, 11, 16, 15)
    m.prop("house_smith", 38, 9)
    m.reserve_rect(34, 6, 42, 10)
    m.prop("forge", 43, 10)
    m.prop("anvil", 43, 12)
    m.prop("house_library", 14, 27)
    m.reserve_rect(10, 24, 18, 28)
    m.prop("house_town", 37, 26)
    m.reserve_rect(33, 23, 41, 27)
    m.prop("house_cottage", 6, 31)
    m.reserve_rect(3, 28, 9, 32)
    m.prop("bell_tower", 48, 31)
    m.reserve_rect(45, 28, 51, 32)
    m.fence(41, 55, 28, gaps=(44,))
    for (x, y) in [(42, 33), (44, 35), (47, 36), (50, 34), (52, 37), (44, 38), (53, 31), (41, 36)]:
        m.prop("gravestone" if (x + y) % 3 else "grave_cross", x, y)
    m.prop("stall_fruit", 21, 22)
    m.prop("stall_cloth", 35, 22)
    m.reserve_rect(18, 21, 38, 23)
    for (x, y) in [(18, 17), (38, 17), (24, 26), (32, 26), (10, 20), (46, 19), (52, 22), (28, 6), (9, 10), (50, 11)]:
        m.prop("lamp", x, y)
    m.prop("bench", 22, 15)
    m.prop("bench", 34, 15)
    m.prop("barrel", 16, 16)
    m.prop("crate", 17, 16)
    m.prop("cart", 44, 24)
    m.board(31, 21)
    m.patrol(47, 17)
    m.reserve_rect(44, 15, 50, 18)
    m.sign(5, 17, "Lanternvale | Mind the humming.")
    m.sign(39, 29, "Hush Hill Graveyard | Visitors welcome. Residents, please stay put.")
    m.chest("lv_crate", 54, 37, "lantern_oil", 2)
    m.npc("tamsin", 7, 20, "right", "if:!ch1.square", "mark:!met.tamsin")
    m.npc("tamsin", 26, 21, "down", "if:ch1.square", "mark:done.st_hum,!ch1.hum_done", "mark:boss.sexton,!ch1.tamsin_after",
          "mark:quest.t_nix_1,!nix.pc.tamsin")
    m.npc("bramble", 21, 11, "down", "mark:met.tamsin,!met.bramble", "mark:boss.sexton,!ch1.done", "mark:ending,!epi.bramble")
    m.npc("brin", 45, 18, "left", "mark:ch1.hum_done,!ch1.bell_given", "mark:met.tamsin,!patrols")
    m.npc("pell", 13, 17, "down", "mark:boss.sexton,!tale.pell", "mark:done.t_pell_1,!tale.pell2",
          "mark:done.t_pell_2,!tale.pell3", "mark:done.t_pell_3,!tale.pell_done")
    m.npc("garran", 41, 12, "down", "mark:ending,!epi.garran", "mark:morning,!epi.garran2")
    m.npc("quill", 14, 30, "down", "mark:boss.sexton,!ch1.quill")
    m.npc("rook", 8, 33, "right", "mark:ch1.done,!unlock.frostbell", "mark:ending,!epi.rook", "mark:ch8.done,!tale.rook",
          "mark:done.t_rook_1,!tale.rook2", "mark:done.t_rook_2,!tale.rook_done")
    m.npc("sexton", 46, 34, "down", "if:!boss.sexton", "mark:done.st_bell,!boss.sexton")
    m.npc("sexton", 44, 33, "down", "if:boss.sexton")
    m.npc("townsfolk_a", 31, 24, "left")
    m.npc("townsfolk_b", 19, 18, "down")
    m.npc("townsfolk_c", 26, 31, "down")
    m.spawn("start", 4, 19)
    m.spawn("from_hearthstead", 4, 19)
    m.spawn("from_haybarrow", 9, 4)
    m.spawn("from_ossuary", 28, 4)
    m.spawn("from_mirefen", 53, 10)
    m.spawn("from_anvilheart", 53, 21)
    m.spawn("from_silkthorn", 25, 37)
    m.exit(0, 18, 0, 21, "hearthstead", "from_lanternvale")
    m.exit(8, 0, 10, 0, "haybarrow", "from_lanternvale")
    m.exit(27, 0, 29, 0, "ossuary", "from_lanternvale")
    m.exit(57, 8, 57, 10, "mirefen", "from_lanternvale")
    m.exit(57, 20, 57, 22, "anvilheart", "from_lanternvale")
    m.exit(24, 41, 26, 41, "silkthorn", "from_lanternvale")
    m.trigger("lv_arrive", 2, 17, 6, 22, "lv_arrive", "!ch1.arrived")
    # kept free for the podium, the hat stall, the rematch bell, the statue and the festival stalls
    for (x0, y0, x1, y1) in ((24, 8, 26, 10), (15, 20, 20, 24), (48, 14, 53, 18), (32, 11, 34, 13), (44, 21, 51, 25)):
        m.reserve_rect(x0, y0, x1, y1)
    m.scatter(["tree_oak", "tree_birch", "tree_dead"], 22, on=".,")
    m.scatter(["flowers_a", "flowers_b", "pebbles", "leaves"], 26, on=".,:", margin=0)
    return m


def haybarrow():
    m = Map("haybarrow", "Haybarrow", "fields", 48, 34, ".", 0.0, "day", "fields", seed=13)
    m.noise(";", 0.06)
    m.noise(",", 0.05)
    m.border("H", 2, 1)
    m.opening(45, 27, 47, 30, ".")
    m.opening(2, 0, 4, 2, ".")
    m.path([(46, 28), (30, 25), (22, 17), (14, 12), (3, 2)], ":", 2)
    m.path([(22, 17), (35, 21)], ":", 1)
    for (x0, y0, x1, y1, crop) in [(5, 15, 15, 21, "wheat"), (27, 4, 36, 7, "grass_tuft"), (5, 25, 16, 30, "wheat"),
                                   (24, 27, 33, 31, "")]:
        m.field(x0, y0, x1, y1, crop)
    m.disc(40, 11, 3, 2, "~", 0.2)
    m.reserve_rect(36, 8, 44, 14)
    m.prop("barn", 22, 9)
    m.reserve_rect(17, 5, 27, 10)
    m.prop("windmill", 41, 6)
    m.reserve_rect(38, 3, 44, 7)
    m.prop("house_cottage", 12, 8)
    m.reserve_rect(9, 5, 15, 9)
    m.prop("glasshouse", 36, 18)
    m.reserve_rect(31, 15, 41, 19)
    for (x, y) in [(18, 12), (20, 13), (26, 12), (28, 13), (16, 22), (19, 24)]:
        m.prop("haybale", x, y)
    m.prop("scarecrow", 10, 18)
    m.prop("trough", 29, 12)
    m.prop("beehive", 6, 8)
    m.prop("cart", 30, 21)
    for (x, y) in [(25, 28), (28, 28), (31, 28), (26, 30), (29, 30), (32, 30)]:
        m.prop("pumpkin", x, y)
    m.board(24, 13)
    m.patrol(40, 25)
    m.reserve_rect(37, 23, 43, 26)
    m.sign(43, 26, "Haybarrow | It has been the second week of spring for a very long time.")
    m.chest("hb_barrel", 4, 12, "straw_twine", 3)
    m.npc("tuck", 14, 11, "down", "mark:!ch2.seasons_given", "mark:done.st_seasons,!ch2.burlap_given",
          "mark:done.st_burlap,!boss.thresher", "mark:boss.thresher,!ch2.done")
    m.npc("burlap", 12, 18, "down", "mark:done.st_seasons,!ch2.burlap_given", "mark:boss.thresher,!ch2.burlap_thanked",
          "mark:ch2.burlap_thanked,!tale.burlap",
          "mark:done.t_burlap_1,!tale.burlap2", "mark:done.t_burlap_2,!tale.burlap_done")
    m.npc("fenn", 33, 21, "left", "mark:ch2.done,!unlock.whisperwood")
    m.npc("townsfolk_b", 25, 15, "down")
    m.spawn("start", 44, 28)
    m.spawn("from_lanternvale", 44, 28)
    m.spawn("from_whisperwood", 3, 4)
    m.exit(47, 27, 47, 30, "lanternvale", "from_haybarrow")
    m.exit(2, 0, 4, 0, "whisperwood", "from_haybarrow")
    m.trigger("hb_arrive", 41, 26, 45, 30, "hb_arrive", "!ch2.arrived")
    m.scatter(["tree_fruit", "tree_oak", "bush"], 14, on=".,;")
    m.scatter(["flowers_a", "flowers_c", "grass_tuft"], 30, on=".,;", margin=0)
    return m


def whisperwood():
    m = Map("whisperwood", "Whisperwood", "forest", 46, 34, "m", 0.3, "day", "forest", seed=14)
    m.noise(".", 0.25)
    m.noise(";", 0.08)
    m.border("H", 3, 1)
    m.opening(43, 25, 45, 28, "m")
    m.opening(0, 28, 2, 31, "m")
    m.path([(44, 26), (32, 24), (23, 15), (14, 21), (2, 29)], "_", 2)
    m.path([(32, 24), (39, 8)], ":", 1)
    m.path([(8, 4), (12, 12), (18, 28), (24, 33)], "~", 1)
    m.disc(8, 4, 1.6, 1.2, "~", 0.1)
    m.rect(13, 20, 17, 21, "p")
    m.reserve_rect(12, 19, 18, 22)
    m.disc(23, 11, 7, 5, ".", 0.1)
    m.prop("tree_grandmother", 23, 9)
    m.prop("stump", 21, 24)
    m.reserve(21, 24)
    m.reserve_rect(17, 5, 29, 12)
    m.prop("house_cottage", 9, 20)
    m.reserve_rect(6, 17, 12, 21)
    m.prop("tent_red", 35, 20)
    m.prop("campfire", 31, 21)
    m.reserve_rect(29, 18, 38, 22)
    m.disc(40, 6, 4, 3, ":", 0.3)
    for (x, y) in [(37, 4), (43, 5), (39, 9), (42, 8)]:
        m.prop("tree_dead", x, y)
    m.reserve_rect(36, 3, 44, 10)
    m.board(14, 24)
    m.patrol(26, 28)
    m.reserve_rect(23, 26, 29, 29)
    m.sign(40, 27, "Whisperwood | Speak softly. The trees are trying to remember.")
    m.chest("ww_stump", 6, 8, "bark_chip", 4)
    m.npc("grandmother", 23, 12, "down", "mark:done.st_roots,!ch3.memory_given", "mark:boss.hollowbark,!ch3.done")
    m.npc("elm", 11, 22, "down")
    m.npc("sable", 33, 23, "left", "mark:!ch3.roots_given")
    m.spawn("start", 42, 26)
    m.spawn("from_haybarrow", 42, 26)
    m.spawn("from_lunewild", 3, 29)
    m.exit(45, 25, 45, 28, "haybarrow", "from_whisperwood")
    m.exit(0, 28, 0, 31, "lunewild", "from_whisperwood")
    m.trigger("ww_arrive", 39, 24, 43, 28, "ww_arrive", "!ch3.arrived")
    m.trigger("ww_hollow", 38, 6, 42, 9, "ww_hollow", "done.st_memory,!boss.hollowbark")
    m.scatter(["tree_mossy", "tree_big", "tree_pine", "tree_oak"], 40, on="m.;")
    m.scatter(["mushroom_big", "mushroom_glow", "stump", "log", "fern", "rock_mossy"], 16, on="m.;")
    m.scatter(["leaves", "mushroom_s", "flowers_b"], 30, on="m.;", margin=0)
    return m


def lunewild():
    m = Map("lunewild", "Lunewild", "lune", 44, 32, "m", 0.45, "night", "lune", seed=15)
    m.noise("u", 0.12)
    m.noise(".", 0.15)
    m.border("H", 2, 1)
    m.opening(41, 1, 43, 4, "m")
    m.path([(42, 3), (30, 10), (21, 17), (20, 8)], "_", 1)
    for (cx, cy, rx, ry) in [(10, 22, 4, 3), (33, 24, 3, 2), (8, 8, 3, 2)]:
        m.disc(cx, cy, rx, ry, "~", 0.25)
        m.reserve_rect(cx - rx - 1, cy - ry - 1, cx + rx + 1, cy + ry + 1)
    m.prop("campfire", 20, 17)
    m.prop("tent_red", 25, 16)
    m.reserve_rect(17, 14, 29, 19)
    m.disc(20, 6, 5, 3, ".", 0.2)
    m.reserve_rect(14, 3, 26, 9)
    for (x, y) in [(36, 20), (39, 24), (37, 28)]:
        m.prop("rock_l", x, y)
    m.patrol(30, 22)
    m.reserve_rect(27, 20, 33, 23)
    m.sign(38, 6, "Lunewild | The moon here is louder than it looks.")
    m.chest("lw_log", 5, 28, "moon_silk", 3)
    m.npc("ysolde", 22, 18, "left", "mark:!side.moon_given", "mark:boss.moonhart,!side.moon_done")
    m.spawn("start", 40, 4)
    m.spawn("from_whisperwood", 40, 4)
    m.exit(43, 1, 43, 4, "whisperwood", "from_lunewild")
    m.trigger("lw_glade", 18, 5, 22, 7, "lw_glade", "done.st_moon,!boss.moonhart")
    m.scatter(["tree_willow", "tree_mossy", "mushroom_glow"], 30, on="m.u")
    m.scatter(["cattail", "lily", "mushroom_s", "fern"], 26, on="m.u", margin=0)
    return m


def silkthorn():
    m = Map("silkthorn", "Silkthorn Hollow", "silk", 44, 32, ":", 0.5, "dusk", "silk", seed=16)
    m.noise(".", 0.1)
    m.noise("m", 0.08)
    m.border("W", 2, 1)
    m.opening(20, 0, 22, 2, ":")
    m.path([(21, 1), (21, 12), (13, 15), (21, 12), (23, 25)], "_", 2)
    m.prop("silk_hut", 12, 11)
    m.reserve_rect(9, 8, 15, 12)
    m.prop("silk_hut", 31, 9)
    m.reserve_rect(28, 6, 34, 10)
    m.prop("silk_hut", 23, 26)
    m.reserve_rect(19, 23, 27, 27)
    for (x, y) in [(18, 28), (28, 28), (16, 24), (30, 24)]:
        m.prop("cocoon", x, y)
    m.prop("cocoon", 17, 18)
    m.reserve(17, 18)
    m.board(26, 15)
    m.patrol(34, 18)
    m.reserve_rect(31, 16, 37, 19)
    m.sign(24, 4, "Silkthorn Hollow | Please do not touch the threads. They are listening.")
    m.chest("sk_cocoon", 38, 27, "spider_silk", 3)
    m.npc("nix", 15, 14, "down", "mark:!ch4.threads_given", "mark:done.st_threads,!ch4.matron_given", "mark:ch4.done,!tale.nix",
          "mark:done.t_nix_1,!tale.nix_done")
    m.npc("vey", 23, 28, "up", "if:!boss.vey", "mark:done.st_matron,!boss.vey")
    m.npc("vey", 23, 27, "down", "if:boss.vey", "mark:boss.vey,!ch4.done")
    m.spawn("start", 21, 4)
    m.spawn("from_lanternvale", 21, 4)
    m.exit(20, 0, 22, 0, "lanternvale", "from_silkthorn")
    m.trigger("sk_arrive", 19, 2, 23, 6, "sk_arrive", "!ch4.arrived")
    m.scatter(["bush_thorn", "tree_dead", "rock_s", "cocoon"], 26, on=":.m")
    m.scatter(["web", "web", "pebbles", "mushroom_s"], 34, on=":.m", margin=0)
    return m


def anvilheart():
    m = Map("anvilheart", "Anvilheart", "mine", 50, 36, "o", 0.55, "none", "mines", seed=17)
    m.noise(":", 0.12)
    m.border("W", 3, 1)
    m.opening(0, 16, 3, 19, "o")
    m.opening(46, 15, 49, 18, "o")
    m.opening(43, 32, 46, 35, "o")
    m.path([(1, 17), (14, 18), (25, 15), (25, 7)], "_", 2)
    m.path([(25, 15), (36, 18), (48, 16)], "_", 2)
    m.path([(36, 18), (40, 27), (44, 34)], "_", 1)
    m.rect(19, 4, 31, 10, "=")
    m.prop("great_forge", 26, 6)
    m.prop("anvil", 22, 8)
    m.prop("anvil", 28, 8)
    m.reserve_rect(20, 4, 30, 9)
    m.prop("statue", 19, 5)
    m.prop("statue", 31, 5)
    for (x, y) in [(10, 10), (37, 10), (9, 27), (30, 28)]:
        m.prop("dwarf_house", x, y)
        m.reserve_rect(x - 3, y - 3, x + 3, y + 1)
    m.prop("stall_cloth", 36, 22)
    m.reserve_rect(33, 21, 39, 23)
    for x in range(5, 19):
        m.prop("rail_h", x, 21)
    m.prop("mine_cart", 12, 21)
    m.board(17, 15)
    m.patrol(31, 13)
    m.reserve_rect(28, 11, 34, 14)
    m.sign(5, 15, "Anvilheart | Mind your head. Mind your feet. Mind the King.")
    m.chest("ah_cart", 45, 25, "ore_chunk", 4)
    m.npc("orrin", 25, 11, "down", "mark:!ch5.cold_given", "mark:done.st_ore,!boss.cold_forge", "mark:boss.cold_forge,!ch5.done")
    m.npc("delva", 13, 19, "right", "mark:done.st_cold,!ch5.ore_given", "mark:quest.t_nix_1,!nix.pc.delva")
    m.npc("gizzle", 36, 24, "down", "mark:ch5.done,!tale.gizzle", "mark:done.t_gizzle_1,!tale.gizzle2",
          "mark:done.t_gizzle_2,!tale.gizzle_done")
    m.spawn("start", 3, 18)
    m.spawn("from_lanternvale", 3, 18)
    m.spawn("from_cinder", 46, 17)
    m.spawn("from_prismdeep", 43, 32)
    m.exit(0, 16, 0, 19, "lanternvale", "from_anvilheart")
    m.exit(49, 15, 49, 18, "cinder", "from_anvilheart")
    m.exit(43, 35, 46, 35, "prismdeep", "from_anvilheart")
    m.trigger("ah_arrive", 2, 15, 6, 20, "ah_arrive", "!ch5.arrived")
    # lamps along the roads, and one by every door
    for (x, y) in [(8, 15), (20, 14), (22, 19), (33, 15), (42, 14), (36, 25), (39, 31), (13, 27), (26, 28), (14, 10), (33, 10)]:
        m.prop("lamp", x, y)
        m.reserve(x, y, 1)
    m.scatter(["ore_rock", "support_beam", "crate", "barrel", "rock_s"], 30, on="o:")
    m.scatter(["pebbles"], 24, on="o:", margin=0)
    return m


def prismdeep():
    m = Map("prismdeep", "Prismdeep", "crystal", 40, 30, "c", 0.6, "none", "crystal", seed=18)
    m.noise("o", 0.2)
    m.border("W", 3, 1)
    m.opening(1, 0, 4, 3, "c")
    m.path([(3, 1), (12, 10), (20, 15), (20, 6)], "_", 1)
    m.disc(20, 5, 5, 2.5, "c", 0.1)
    m.prop("crystal_violet", 18, 12)
    m.reserve(18, 12)
    m.reserve_rect(14, 2, 26, 8)
    m.patrol(30, 20)
    m.reserve_rect(27, 18, 33, 21)
    m.sign(7, 4, "Prismdeep | Light comes in here. Not all of it finds the way out.")
    m.chest("pd_geode", 34, 26, "prism_shard", 3)
    m.npc("lumen", 21, 15, "left", "mark:!side.prism_given", "mark:boss.prism_heart,!side.prism_done",
          "mark:quest.t_sparks_1,!spark.lumen")
    m.spawn("start", 3, 4)
    m.spawn("from_anvilheart", 3, 4)
    m.exit(1, 0, 4, 0, "anvilheart", "from_prismdeep")
    m.trigger("pd_heart", 18, 5, 22, 7, "pd_heart", "done.st_prism,!boss.prism_heart")
    m.scatter(["crystal_l", "crystal_s", "crystal_violet", "tree_crystal"], 34, on="co")
    m.scatter(["pebbles"], 20, on="co", margin=0)
    return m


def mirefen():
    m = Map("mirefen", "Mirefen", "swamp", 48, 34, "u", 0.35, "dusk", "mire", seed=19)
    m.noise("m", 0.25)
    m.noise(".", 0.08)
    m.border("H", 2, 1)
    m.opening(0, 25, 2, 28, "u")
    m.opening(45, 21, 47, 24, "u")
    m.disc(24, 6, 9, 4, "w", 0.2)
    m.disc(24, 6, 10.5, 5, "~", 0.15)
    m.disc(24, 6, 9, 4, "w", 0.2)
    m.path([(9, 13), (10, 18), (13, 23), (22, 25), (31, 25), (36, 28), (38, 33)], "~", 2)
    m.path([(1, 27), (14, 26), (24, 20), (24, 12)], "p", 2, on="~w")
    m.path([(1, 27), (14, 26), (24, 20), (24, 12)], "_", 2, on="umm.")
    m.path([(24, 20), (36, 22), (46, 22)], "p", 2, on="~w")
    m.path([(24, 20), (36, 22), (46, 22)], "_", 2, on="um.")
    m.rect(23, 18, 27, 20, "_")
    m.reserve_rect(14, 1, 34, 12)
    m.prop("house_inn", 13, 19)
    # a little deck over the channel, so the inn door opens onto planks and not the mire
    m.rect(11, 20, 16, 21, "p")
    m.reserve_rect(8, 15, 18, 21)
    for (x, y) in [(33, 27), (40, 12), (6, 9)]:
        m.prop("stilt_house", x, y)
        m.reserve_rect(x - 3, y - 2, x + 3, y + 1)
    m.prop("frog_statue", 21, 14)
    m.prop("frog_statue", 27, 14)
    m.board(20, 20)
    m.patrol(36, 18)
    m.reserve_rect(33, 17, 39, 20)
    m.sign(5, 24, "Mirefen | Don't fall asleep near the water. We mean it.")
    m.chest("mf_net", 42, 30, "mire_scale", 3)
    m.npc("marigold", 14, 21, "down", "mark:!ch6.sound_given", "mark:quest.t_nix_1,!nix.pc.marigold")
    m.npc("coil", 24, 13, "up", "mark:done.st_sound,!ch6.chime_given", "mark:done.st_chime,!boss.drowned_bell")
    m.npc("townsfolk_a", 29, 22, "left")
    m.spawn("start", 3, 27)
    m.spawn("from_lanternvale", 3, 27)
    m.spawn("from_cinder", 44, 22)
    m.exit(0, 25, 0, 28, "lanternvale", "from_mirefen")
    m.exit(47, 21, 47, 24, "cinder", "from_mirefen")
    m.trigger("mf_arrive", 2, 24, 6, 29, "mf_arrive", "!ch6.arrived")
    m.scatter(["mangrove", "tree_willow", "rock_mossy"], 26, on="um.")
    m.scatter(["lily"], 22, on="~", margin=0)
    m.scatter(["cattail", "fern", "mushroom_s"], 26, on="um.", margin=0)
    return m


def cinder():
    m = Map("cinder", "Cinder Reach", "cinder", 50, 34, "a", 0.4, "dusk", "cinder", seed=20)
    m.noise("o", 0.12)
    m.border("W", 2, 1)
    m.opening(0, 23, 2, 26, "a")
    m.opening(2, 0, 5, 2, "a")
    m.disc(25, 5, 7, 3, "L", 0.2)
    m.path([(32, 3), (36, 14), (30, 22), (22, 30)], "L", 2)
    m.path([(1, 24), (12, 18), (25, 16), (38, 15)], "_", 2, on="ao")
    m.path([(25, 16), (25, 10)], "_", 2, on="ao")
    m.rect(33, 14, 38, 15, "p")
    m.rect(28, 21, 32, 22, "p")
    m.path([(12, 18), (4, 1)], "_", 1, on="ao")
    m.reserve_rect(17, 1, 33, 10)
    for (x, y) in [(8, 13), (14, 12)]:
        m.prop("tent_red", x, y)
        m.reserve_rect(x - 2, y - 1, x + 2, y + 1)
    m.prop("campfire", 11, 16)
    m.prop("banner", 6, 16)
    m.prop("banner", 16, 16)
    m.prop("ash_hall", 39, 11)
    m.reserve_rect(34, 7, 44, 12)
    for (x, y) in [(33, 14), (45, 14), (20, 12), (30, 12)]:
        m.prop("brazier", x, y)
    m.board(25, 19)
    m.patrol(12, 26)
    m.reserve_rect(9, 24, 15, 27)
    m.sign(6, 22, "Cinder Reach | Clans to the left, books to the right, lava everywhere.")
    m.chest("cr_urn", 46, 29, "ember_core", 2)
    m.npc("brakka", 11, 18, "right", "mark:done.st_accord,!ch7.choice", "mark:done.st_flame,!boss.qorrath",
          "mark:boss.qorrath,!ch7.done", "mark:quest.t_letters_1,!letters.brakka", "mark:quest.t_letters_2,!letters.brakka2",
          "mark:quest.t_sparks_3,!spark.brakka")
    m.npc("sel", 39, 14, "down", "mark:!ch7.accord_given", "mark:ch7.done,!tale.letters", "mark:done.t_letters_1,!tale.letters2",
          "mark:done.t_letters_2,!tale.letters_done")
    m.spawn("start", 3, 24)
    m.spawn("from_anvilheart", 3, 24)
    m.spawn("from_mirefen", 4, 3)
    m.exit(0, 23, 0, 26, "anvilheart", "from_cinder")
    m.exit(2, 0, 5, 0, "mirefen", "from_cinder")
    m.trigger("cr_arrive", 2, 22, 6, 27, "cr_arrive", "!ch7.arrived")
    m.trigger("cr_pit", 23, 9, 27, 11, "cr_pit", "done.st_flame,!boss.qorrath")
    m.scatter(["lava_rock", "basalt", "rock_s"], 30, on="ao")
    m.scatter(["pebbles"], 20, on="ao", margin=0)
    return m


def ossuary():
    m = Map("ossuary", "The Ossuary", "crypt", 44, 32, "b", 0.5, "none", "ossuary", seed=21)
    m.noise("o", 0.25)
    m.border("W", 2, 0)
    m.opening(20, 29, 23, 31, "b")
    m.opening(41, 13, 43, 16, "b")
    m.rect(19, 7, 25, 28, "k")
    m.path([(22, 28), (22, 8)], "k", 3)
    m.path([(27, 15), (42, 15)], "=", 2)
    m.prop("crypt_gate", 22, 5)
    m.reserve_rect(17, 2, 27, 7)
    for y in range(10, 27, 4):
        m.prop("pillar", 18, y)
        m.prop("pillar", 26, y)
        m.prop("candles", 19, y + 1)
        m.prop("candles", 25, y + 1)
    for (x, y) in [(8, 9), (8, 14), (8, 19), (34, 21), (36, 25), (10, 25)]:
        m.prop("sarcophagus", x, y)
        m.reserve_rect(x - 2, y - 1, x + 2, y)
    m.board(14, 16)
    m.patrol(33, 9)
    m.reserve_rect(30, 7, 36, 10)
    m.sign(24, 27, "The Ossuary | Here rest the lamplighters of old. Walk quietly. Some still listen.")
    m.chest("os_urn", 4, 29, "old_bone", 3)
    m.npc("ashlo", 22, 14, "down", "mark:!ch8.rest_given", "mark:done.st_rest,!ch8.sigil_given",
          "mark:done.st_sigil,!boss.warden", "mark:boss.warden,!ch8.done", "mark:ch8.done,!tale.ashlo",
          "mark:done.t_ashlo_1,!tale.ashlo_done")
    for i, (x, y) in enumerate([(8, 9), (8, 14), (8, 19), (34, 21), (36, 25), (10, 25)]):
        m.lamp(f"tomb{i + 1}", x + 2, y + 1, "candle", "if:tale.ashlo")
    m.prop_if("lantern_lost", 24, 24, "!rook.found")
    m.use("rook_lantern", 24, 24, "rook_ossuary_lantern", "Look", "!rook.found")
    m.spawn("start", 22, 28)
    m.spawn("from_lanternvale", 22, 28)
    m.spawn("from_starfall", 40, 15)
    m.exit(20, 31, 23, 31, "lanternvale", "from_ossuary")
    m.exit(43, 13, 43, 16, "starfall", "from_ossuary")
    m.trigger("os_arrive", 19, 25, 25, 29, "os_arrive", "!ch8.arrived")
    m.scatter(["bone_pile", "pillar_broken", "gravestone", "rock_s"], 22, on="bo")
    m.scatter(["pebbles", "leaves"], 18, on="bo", margin=0)
    return m


def starfall():
    m = Map("starfall", "Starfall Rim", "void", 46, 32, "e", 0.2, "void", "starfall", seed=22)
    m.noise("o", 0.08)
    m.border(" ", 3, 1)
    m.disc(40, 4, 5, 3, " ", 0.3)
    m.disc(6, 28, 4, 3, " ", 0.3)
    m.opening(0, 14, 3, 17, "e")
    m.opening(20, 0, 23, 3, "e")
    m.path([(1, 15), (18, 15), (21, 1)], "_", 1)
    m.path([(18, 15), (36, 8)], "_", 1)
    m.prop("tent_red", 15, 12)
    m.reserve_rect(12, 10, 20, 13)
    for (x, y) in [(10, 8), (30, 20), (34, 12), (8, 22), (26, 26)]:
        m.prop("end_pillar", x, y)
    m.prop("obelisk", 33, 7)
    m.patrol(28, 16)
    m.reserve_rect(25, 14, 31, 17)
    m.sign(5, 13, "Starfall Rim | Do not lean on the edge of the world.")
    m.chest("sf_shard", 40, 26, "star_glass", 3)
    m.npc("quenna", 18, 14, "down", "mark:!ch9.rim_given", "mark:boss.seraph,!ch9.done")
    m.spawn("start", 3, 15)
    m.spawn("from_ossuary", 3, 15)
    m.spawn("from_seam", 21, 3)
    m.exit(0, 14, 0, 17, "ossuary", "from_starfall")
    m.exit(20, 0, 23, 0, "seam", "from_starfall")
    m.trigger("sf_arrive", 2, 13, 6, 18, "sf_arrive", "!ch9.arrived")
    m.trigger("sf_rim", 34, 7, 37, 9, "sf_rim", "done.st_rim,!boss.seraph")
    m.scatter(["crystal_violet", "end_pillar", "tree_star"], 22, on="eo")
    m.scatter(["pebbles"], 18, on="eo", margin=0)
    return m


def seam():
    m = Map("seam", "The Seam", "rift", 44, 32, "r", 0.3, "dusk", "seam", seed=23)
    m.noise(".", 0.18)
    m.border("H", 2, 1)
    m.opening(20, 29, 23, 31, "r")
    m.opening(0, 5, 2, 8, "r")
    m.path([(21, 30), (24, 16), (12, 7), (1, 6)], "_", 2)
    m.prop("mirror_house", 28, 10)
    m.reserve_rect(24, 7, 32, 11)
    m.disc(10, 5, 3, 2, ":", 0.2)
    m.reserve_rect(6, 2, 14, 8)
    m.prop("rift_tear", 10, 4)
    for (x, y) in [(18, 22), (30, 24), (36, 16), (14, 14)]:
        m.prop("clock_shard", x, y)
    m.patrol(32, 20)
    m.reserve_rect(29, 18, 35, 21)
    m.sign(25, 28, "The Seam | Yesterday, this sign said something else.")
    m.chest("sm_box", 40, 28, "seam_thread", 3)
    m.npc("young_odile", 25, 13, "down", "mark:!ch10.seam_given", "mark:done.st_seam,!ch10.stitch_given",
          "mark:boss.unwound,!ch10.done")
    m.spawn("start", 21, 28)
    m.spawn("from_starfall", 21, 28)
    m.spawn("from_stillcourt", 3, 6)
    m.exit(20, 31, 23, 31, "starfall", "from_seam")
    m.exit(0, 5, 0, 8, "stillcourt", "from_seam")
    m.trigger("sm_arrive", 19, 26, 24, 30, "sm_arrive", "!ch10.arrived")
    m.trigger("sm_tear", 9, 5, 12, 7, "sm_tear", "done.st_stitch,!boss.unwound")
    m.scatter(["tree_mirror", "rift_tear", "rock_s"], 24, on="r.")
    m.scatter(["pebbles", "flowers_c"], 18, on="r.", margin=0)
    return m


def frostbell():
    m = Map("frostbell", "Frostbell", "snow", 42, 30, "*", 0.35, "night", "frost", seed=24)
    m.noise("i", 0.06)
    m.border("H", 2, 1)
    m.opening(39, 1, 41, 4, "*")
    m.path([(40, 3), (30, 8), (21, 12), (10, 6)], "_", 2)
    m.prop("bell_tower", 21, 8)
    m.reserve_rect(18, 5, 24, 9)
    for (x, y) in [(12, 14), (30, 15), (14, 22), (28, 23)]:
        m.prop("snow_house", x, y)
        m.reserve_rect(x - 3, y - 3, x + 3, y + 1)
    for (x, y) in [(18, 16), (25, 18), (35, 10)]:
        m.prop("snowman", x, y)
    m.prop("gift_pile", 22, 14)
    m.disc(8, 5, 3, 2, "i", 0.2)
    m.reserve_rect(4, 2, 12, 8)
    m.patrol(33, 21)
    m.reserve_rect(30, 19, 36, 22)
    m.sign(36, 5, "Frostbell | Only awake in winter. Please knock loudly.")
    m.chest("fb_gift", 5, 26, "frost_crystal", 3)
    m.npc("tinsel", 21, 12, "down", "mark:!side.frost_given", "mark:done.st_frost,!boss.winterjaw", "mark:boss.winterjaw,!side.frost_done")
    m.spawn("start", 38, 4)
    m.spawn("from_hearthstead", 38, 4)
    m.exit(41, 1, 41, 4, "hearthstead", "from_frostbell")
    m.trigger("fb_hill", 7, 4, 10, 6, "fb_hill", "done.st_frost,!boss.winterjaw")
    m.scatter(["tree_snow", "ice_spike", "rock_s"], 22, on="*i")
    m.scatter(["pebbles"], 14, on="*", margin=0)
    return m


def stillcourt():
    m = Map("stillcourt", "The Still Court", "still", 44, 34, "o", 0.15, "dusk", "still", seed=25)
    m.noise("=", 0.15)
    m.border("W", 2, 0)
    # open to the north, where it has been the same evening for a thousand years
    m.rect(2, 0, 41, 1, " ")
    m.opening(41, 25, 43, 28, "o")
    m.path([(42, 26), (24, 26), (22, 20), (22, 9)], "k", 3)
    m.prop("still_gate", 22, 21)
    m.reserve_rect(17, 18, 27, 21)
    m.rect(14, 3, 30, 12, "=")
    m.prop("great_lantern", 22, 5)
    m.reserve_rect(19, 3, 25, 6)
    for x in (16, 28):
        for y in (5, 9):
            m.prop("pillar", x, y)
    for (x, y) in [(32, 24), (35, 28), (29, 29), (12, 26), (15, 29), (9, 22), (34, 20)]:
        m.prop("still_statue", x, y)
    for (x, y) in [(10, 14), (36, 14)]:
        m.prop("clock_shard", x, y)
    m.sign(38, 24, "The Still Court | It is always just about to be evening here.")
    m.npc("ama", 16, 23, "right", "if:!ending", "mark:!ch11.sunset_given")
    m.npc("vigil", 22, 8, "down", "if:!ending", "mark:done.st_sunset,!boss.vigil")
    m.spawn("start", 40, 26)
    m.spawn("from_seam", 40, 26)
    m.exit(43, 25, 43, 28, "seam", "from_stillcourt")
    m.trigger("sc_arrive", 37, 24, 41, 29, "sc_arrive", "!ch11.arrived")
    m.scatter(["tree_still", "pillar_broken", "rock_s"], 14, on="o=")
    m.scatter(["leaves"], 12, on="o=", margin=0)
    return m


def home():
    """Hearth House from the inside: one warm room, everything in it looked at from the front."""
    # two dark rows above the wall, so the hero's plate and the quest list hang over those and
    # not over the shelves
    t = 2
    m = Map("home", "Hearth House", "home", 25, 14 + t, "p", 0.18, "none", "home", seed=31)
    m.rect(0, 0, 24, 2 + t, "W")
    m.rect(0, 0, 0, 13 + t, "W")
    m.rect(24, 0, 24, 13 + t, "W")
    m.rect(0, 12 + t, 24, 13 + t, "W")
    m.rect(11, 12 + t, 13, 12 + t, "p")
    m.prop("home_wall", 0, 2 + t)
    for x in (9, 15):
        m.prop_if("window_day", x, 2 + t, "!night")
        m.prop_if("window_night", x, 2 + t, "night,!morning")
        m.prop_if("window_day", x, 2 + t, "morning")
    m.prop("wall_postcards", 22, 2 + t)
    m.prop("rug_home", 12, 7 + t)
    m.prop("door_mat", 12, 11 + t)
    m.prop("hearth", 12, 3 + t)
    # the first trophies go beside the hearth, the corner fills up last
    for i, x in enumerate((6, 18, 2)):
        m.prop("trophy_case", x, 3 + t)
        m.place(f"shelf{i + 1}", x, 3 + t)
    m.prop("desk_books", 22, 3 + t)
    m.use("desk", 22, 3 + t, "home_desk", "Read")
    m.prop("music_box", 21, 7 + t)
    m.use("music_box", 21, 7 + t, "home_music", "Wind up")
    m.prop("hat_stand", 16, 10 + t)
    m.use("hat_stand", 16, 10 + t, "home_hats", "Hats")
    m.prop("tea_table", 12, 7 + t)
    m.use("tea", 12, 7 + t, "home_tea", "Have tea")
    m.prop("bed_patch", 2, 9 + t)
    m.use("bed", 2, 9 + t, "home_bed", "Rest")
    m.prop("bed_wool", 5, 9 + t)
    m.prop("pet_basket", 9, 5 + t)
    m.place("basket", 9, 5 + t)
    m.prop("pot_plant", 1, 11 + t)
    m.prop("pot_plant", 23, 11 + t)
    m.prop("pot_plant", 20, 3 + t)
    m.spawn("start", 12, 10 + t)
    m.exit(11, 12 + t, 13, 12 + t, "hearthstead", "from_home")
    return m


def main():
    mapkit.load_solids(PROPS)
    mapkit.load_looks(ATLAS)
    os.makedirs(OUT, exist_ok=True)
    builders = [hearthstead, lanternvale, haybarrow, whisperwood, lunewild, silkthorn, anvilheart, prismdeep,
                mirefen, cinder, ossuary, starfall, seam, frostbell, stillcourt] + night_maps.NIGHT + [home, story_extras.wickby]
    bad = False
    maps = []
    for b in builders:
        m = b()
        for line in m.tidy():
            print(f"{m.id}: {line}")
        isle_extras.apply(m)
        story_extras.apply(m)
        for pair in m.overlaps():
            print(f"{m.id}: overlap: {pair}")
        problems = m.check()
        for p in problems:
            print(f"{m.id}: {p}")
        bad |= bool(problems)
        maps.append(m)
    if bad:
        sys.exit("map problems found, nothing written")
    for m in maps:
        m.write(os.path.join(OUT, m.id + ".map"))
    print(f"wrote {len(maps)} maps to {OUT}")


if __name__ == "__main__":
    main()
