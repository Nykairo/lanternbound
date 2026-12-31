"""Everything the long stories keep in the maps that were there before them: letterboxes and the way a goose
runs, the places where Ama hid her letters, the edges of a hole, six people with a last round to do, and
seven who came up for a sunset. Wickby itself is built at the bottom.

And what the chapters talk about and nobody could see: the cold lantern by Tuck's barn, people asleep in the
shallows of Mirefen, silk over everything, and light running over the edge of the world. Most of it is only
there until the lantern of the isle burns again (Hush.java has the rest).

Applied after isle_extras, so nothing here nudges anything that was laid out before.
"""
from mapkit import Map

GOOSE_A = [(24, 17), (42, 14), (44, 20), (30, 30), (12, 31), (22, 36), (54, 30)]
GOOSE_B = [(28, 22), (23, 11), (39, 11), (16, 29), (6, 33), (12, 16)]
DOORS = [(12, 16), (39, 11), (16, 29), (23, 11), (6, 33)]
BOXES = [(11, 15), (40, 10), (17, 28), (23, 9), (5, 32)]


def path(m, name, spots):
    for i, (x, y) in enumerate(spots):
        m.place(f"{name}{i + 1}", x, y)


def amend(m, start, *rules):
    """More rules for somebody who already stands in this map."""
    hits = [i for i, t in enumerate(m.things) if t == start or t.startswith(start + " ")]
    assert len(hits) == 1, f"{m.id}: {len(hits)} lines start with {start}"
    m.things[hits[0]] += "".join(" " + r for r in rules)


def apply(m):
    if m.id in PLACES:
        PLACES[m.id](m)


def lanternvale(m):
    # the Goose Post
    for (x, y) in BOXES:
        m.prop("letterbox", x, y)
    m.npc("goose", 24, 17, "left", "if:quest.t_goose_1,!goose.caught", "look:goose_bag")
    m.npc("goose", 28, 22, "left", "if:quest.t_goose_3,!goose.raced", "look:goose_bag")
    m.npc("goose", 28, 22, "left", "if:quest.t_goose_8,!goose.finish", "look:goose_bag")
    m.npc("goose", 24, 22, "right", "if:quest.t_goose_6,!goose.letter", "look:goose_bag")
    m.npc("goose", 24, 20, "down", "if:goose.over", "look:goose_hat", "post:goose.over,!daily.post")
    m.npc("linnet", 27, 22, "left", "if:goose.home")
    path(m, "goose_a", GOOSE_A)
    path(m, "goose_b", GOOSE_B)
    path(m, "goose_door", DOORS)
    # Ama's third letter is behind a slat of the bench on the left of the fountain
    m.use("ama_bench", 22, 15, "ama_3_bench", "Sit down", "quest.t_ama_3,!ama.bench")
    # the seventh of six guards, at the end of the lane behind the library
    m.npc("dobbin", 10, 26, "left")
    # the sergeant comes to inspect her door; and one day the man with the ladder has a name
    m.npc("maud", 44, 19, "right", "if:brass.brin,!brass.relieved")
    amend(m, "npc townsfolk_a 31 24", "if:!brass.wilf")
    m.npc("wilf", 31, 24, "left", "if:brass.wilf")
    # whoever has settled here
    m.npc("pottle", 36, 14, "left", "if:settle.pottle.lanternvale")
    m.npc("tamber", 19, 10, "down", "if:settle.tamber.lanternvale")
    m.npc("halden", 40, 23, "right", "if:settle.halden.lanternvale")


def hearthstead(m):
    m.npc("goose", 33, 15, "left", "if:done.t_goose_6,!goose.named", "look:goose_bag")
    # a garden gate with no garden. Small feet have worn a way to it
    m.path([(13, 10), (12, 7), (11, 4)], "_", 1, on=".,;")
    m.prop("lone_gate", 11, 3)
    m.use("wick_gate", 11, 3, "lone_gate", "Look")
    m.spawn("by_gate", 12, 5)
    m.prop_if("memory_sapling", 14, 4, "wick.planted,!ending")
    m.prop_if("tree_memory", 14, 4, "wick.planted,ending")
    amend(m, "npc odile 19 12", "at:13,5:done.t_wick_6,ending,!wick.named")
    m.use("wick_fire", 27, 8, "wick_fire", "Take a light", "quest.t_wick_9,!wick.fire")
    # whoever has settled here
    m.npc("ruth", 32, 16, "right", "if:settle.family.hearthstead")
    m.npc("corin", 34, 16, "left", "if:settle.family.hearthstead")
    m.npc("posy", 33, 18, "up", "if:settle.family.hearthstead")


def home(m):
    m.use("ama_brick", 11, 5, "ama_11_brick", "Loose brick", "quest.t_ama_11,!ama.home")
    m.npc("odile", 15, 7, "left", "if:quest.t_ama_11")
    m.prop_if("wall_painting", 12, 5, "still.over")
    m.use("painting", 13, 5, "home_painting", "Look closer", "still.over")
    # every letter the goose has brought
    m.prop_if("shoebox", 18, 9, "goose.over")
    m.use("shoebox", 18, 9, "home_letters", "Read letters", "goose.over")


def haybarrow(m):
    # "long cold on its pole by the barn"
    m.prop("lamp", 26, 9)
    # the gate that complains twice
    m.prop("fence_h", 18, 21)
    m.prop("field_gate", 20, 21)
    m.prop("fence_h", 22, 21)
    m.use("field_gate", 20, 21, "field_gate", "Push")
    # and a signpost with one arm too many
    m.prop("white_sign", 24, 23)
    m.use("white_sign", 24, 23, "white_sign", "Read")
    m.npc("hattie", 12, 19, "left", "if:brass.burlap,!brass.coat")
    m.npc("ruth", 26, 24, "left", "if:settle.family.haybarrow")
    m.npc("corin", 28, 9, "down", "if:settle.family.haybarrow")
    m.npc("posy", 22, 26, "right", "if:settle.family.haybarrow")
    m.npc("halden", 38, 24, "down", "if:settle.halden.haybarrow")


def whisperwood(m):
    # their street was here. This was number six
    m.prop("oak_door", 38, 19)
    m.use("oak_door", 38, 19, "oak_door", "Look")
    m.npc("ines", 29, 18, "left", "if:settle.ines.whisperwood")
    m.prop_if("easel_done", 27, 18, "settle.ines.whisperwood")


def anvilheart(m):
    m.prop_if("anvil_plaque", 30, 7, "goose.poem")
    m.use("goose_plaque", 30, 7, "goose_plaque", "Read", "goose.poem")
    # the chair with the cloth on it
    m.prop_if("second_throne", 22, 5, "!brass.swap")
    m.prop_if("dwarf_chair", 22, 5, "brass.swap")
    m.use("second_throne", 22, 5, "second_throne", "Look")
    m.npc("dorrin", 23, 11, "right", "if:brass.orrin,!brass.swap")
    m.npc("pottle", 18, 9, "down", "if:settle.pottle.anvilheart")


def mirefen(m):
    # the old lantern on Coil's dock, and the guests who wandered out at night
    m.prop("lamp", 27, 12)
    for i, (x, y) in enumerate(((17, 9), (21, 10), (30, 9), (32, 7), (16, 5), (13, 23), (24, 25), (30, 25))):
        m.prop_if("sleeper_" + "abc"[i % 3], x, y, "!lit.mirefen")
    m.prop("ferry", 26, 9)
    m.prop("mooring_post", 20, 12)
    m.use("mooring_post", 20, 12, "mooring_post", "Look")
    m.prop_if("friday_crate", 29, 12, "done.t_wick_3")
    m.use("friday_crate", 29, 12, "friday_crate", "Look", "done.t_wick_3")
    m.spawn("from_wickby", 24, 15)
    m.npc("reed", 16, 21, "left", "if:brass.marigold,!brass.stew")
    m.npc("ruth", 37, 13, "down", "if:settle.family.mirefen")
    m.npc("corin", 39, 14, "left", "if:settle.family.mirefen")
    m.npc("posy", 36, 15, "right", "if:settle.family.mirefen")


def cinder(m):
    # what's left of a wall nobody remembers building, halfway between the clans and the books
    m.prop("old_wall", 28, 12)
    m.use("old_wall", 28, 12, "old_wall", "Look")
    # and the clan's own wall, one name to a stone
    m.prop_if("name_wall", 22, 13, "!brass.wall")
    m.prop_if("name_wall_whole", 22, 13, "brass.wall")
    m.use("name_wall", 22, 13, "name_wall", "Read")
    m.npc("skarn", 13, 20, "left", "if:brass.brakka,!brass.wall")


def ossuary(m):
    # one on each side of the great gate
    m.prop("lamp", 19, 6)
    m.prop("lamp", 26, 6)
    m.prop("crypt_window", 28, 3)
    m.use("crypt_window", 28, 3, "crypt_window", "Look out")
    m.npc("halden", 37, 13, "down", "if:settle.halden.ossuary")


def starfall(m):
    # threads of light, running over the edge like water off a table
    edge = [(x, y) for y in range(m.h - 2) for x in range(1, m.w - 1) if m.at(x, y) != " " and m.at(x, y + 1) == " "]
    for i, (x, y) in enumerate(sorted(edge)):
        if i % 3 == 0:
            m.prop_if("light_leak", x, y, "!lit.starfall")
    m.use("ama_rim", 4, 13, "ama_9_rim", "Look behind", "quest.t_ama_9,!ama.rim")
    m.npc("ines", 27, 5, "up", "if:settle.ines.starfall")
    m.prop_if("easel_done", 29, 5, "settle.ines.starfall")


def seam(m):
    m.npc("goose", 21, 25, "down", "if:goose.named,!goose.linnet", "look:goose_bag")
    m.npc("linnet", 27, 22, "left", "if:goose.loop,!goose.linnet")
    path(m, "goose_c", [(21, 25), (23, 14), (16, 9), (10, 16), (17, 25), (32, 22)])
    path(m, "goose_d", [(27, 22), (37, 21), (37, 13), (30, 13), (23, 13), (23, 21)])
    m.use("wick_coat", 27, 10, "wick_5_coat", "Look in", "quest.t_wick_5,!wick.coat")
    m.npc("tamber", 15, 16, "down", "if:settle.tamber.seam")


def frostbell(m):
    m.npc("pottle", 26, 16, "left", "if:settle.pottle.frostbell")
    m.npc("tamber", 23, 10, "left", "if:settle.tamber.frostbell")


def prismdeep(m):
    m.npc("ines", 24, 14, "right", "if:settle.ines.prismdeep")
    m.prop_if("easel_done", 26, 13, "settle.ines.prismdeep")


def stillcourt(m):
    # seven people who came up for the view. They stood like that for a thousand years
    folk = (("halden", 36, 24, "down", "settle.halden"), ("tamber", 26, 24, "right", "settle.tamber"), ("ines", 30, 24, "left", "settle.ines"),
            ("pottle", 27, 28, "up", "settle.pottle"), ("ruth", 22, 29, "right", "settle.family"), ("corin", 27, 30, "left", "settle.family"),
            ("posy", 24, 28, "down", "settle.family"))
    for (nid, x, y, way, gone) in folk:
        m.npc(nid, x, y, way, f"if:!{gone}", "still:!lit.stillcourt")
    m.prop_if("picnic", 24, 31, "ending,!settle.family")
    m.prop_if("easel", 31, 23, "ending,!done.t_still_5")
    m.prop_if("easel_done", 31, 23, "done.t_still_5,!settle.ines")
    # the step at the end of Ama's round
    m.prop_if("court_cups", 22, 9, "ending,!ama.step")
    m.prop_if("court_gifts", 22, 9, "ama.step,!ama.gone")
    m.prop_if("court_clean", 22, 9, "ama.gone")
    m.use("court_step", 22, 9, "court_step", "Look", "ending")


def midnight(m):
    m.prop("letter_office", 20, 8)
    m.use("letter_office", 21, 8, "letter_office", "Look", "!h6.done")
    m.npc("crawley", 19, 9, "down", "if:h6.done")
    for i, (x, y) in enumerate(((3, 13), (27, 9), (10, 24), (45, 13), (22, 20))):
        m.lamp(f"dead{i + 1}", x, y, "letter", "if:goose.loose")


def gulf(m):
    for i, (x, y) in enumerate(((9, 8), (10, 19), (17, 24), (25, 22), (31, 15), (38, 26))):
        m.lamp(f"brass{i + 1}", x, y, "brass", "if:brass.asked")


def longtable(m):
    # a table for nine, and what hangs there afterwards
    m.prop_if("nine_lanterns", 16, 8, "brass.table")
    m.use("brass_table", 36, 12, "brass_table", "Sit down", "brass.ladle,!brass.table")
    seats = (("reed", 26, 10, "down"), ("maud", 29, 10, "down"), ("dorrin", 32, 10, "down"), ("skarn", 35, 10, "down"), ("hattie", 38, 10, "down"),
             ("wilf", 28, 13, "up"), ("rook", 31, 13, "up"), ("hollis", 34, 13, "up"), ("odile", 37, 13, "up"))
    for (nid, x, y, way) in seats:
        m.npc(nid, x, y, way, "if:brass.ladle,!brass.over")


def silkthorn(m):
    # little lanterns down to the loom, and the silk that hangs over everything until somebody stops weaving
    for (x, y) in ((18, 8), (25, 11), (19, 17), (25, 20), (20, 25), (27, 26)):
        m.prop("silk_lantern", x, y)
    for (x, y) in ((8, 7), (15, 9), (28, 5), (34, 13), (10, 17), (29, 17), (15, 21), (33, 23), (9, 26), (37, 18), (24, 23), (21, 14)):
        m.prop_if("silk_veil", x, y, "!lit.silkthorn")
    # what the hero still owes for a scarf
    amend(m, "npc vey 23 27", "mark:ama.over,!ama.paid")


PLACES = {f.__name__: f for f in (silkthorn, lanternvale, hearthstead, home, haybarrow, whisperwood, anvilheart, mirefen, cinder, ossuary, starfall, seam,
                                  frostbell, prismdeep, stillcourt, midnight, gulf, longtable)}


def wickby():
    """The sixteenth isle: beehives you can live in, around a lantern that has everything but a wick."""
    m = Map("wickby", "Wickby", "wickby", 50, 38, ".", 0.0, "day", "wickby_grey", seed=161)
    m.music_if("wick.over", "wickby")
    m.music_if("wick.lit", "wickby")
    m.noise(",", 0.14)
    m.noise(";", 0.05, on=".")
    m.border(" ", 2, 1)
    # the harbour: a beach, a pier, and the sea of cloud-water that the Friday boat comes over
    m.rect(0, 32, 26, 37, "s")
    m.disc(14, 32, 11, 1.4, "s", 0.25)
    m.rect(0, 34, 23, 37, "~")
    m.disc(24, 36, 1.8, 1.6, "~", 0.1)
    m.disc(6, 34, 4, 1.0, "~", 0.2)
    m.disc(18, 34, 3, 0.9, "~", 0.2)
    m.rect(12, 31, 13, 35, "p")
    # the green, with ways to every door
    m.disc(25, 18, 7, 4.6, "_", 0.12)
    m.path([(13, 31), (15, 27), (20, 22), (25, 18)], "_", 2)
    m.path([(25, 18), (25, 11)], "_", 2)
    m.path([(25, 18), (12, 15), (10, 15)], "_", 1)
    m.path([(25, 18), (37, 14), (39, 14)], "_", 1)
    m.path([(25, 19), (35, 25), (38, 27)], "_", 1)
    m.path([(16, 26), (9, 24)], "_", 1)
    m.prop_if("lantern_cold", 25, 17, "!wick.lit")
    m.prop_if("great_lantern", 25, 17, "wick.lit")
    m.reserve_rect(22, 13, 28, 19)
    m.prop("wickery", 25, 9)
    m.reserve_rect(20, 4, 31, 11)
    m.prop("hive_house_a", 10, 14)
    m.reserve_rect(7, 10, 13, 16)
    m.prop("hive_house_b", 39, 13)
    m.reserve_rect(36, 9, 42, 15)
    m.prop("hive_house_c", 39, 26)
    m.reserve_rect(36, 22, 42, 28)
    # the day's work, where it was left
    m.prop("wick_rack", 17, 11)
    m.prop("wax_vat", 33, 11)
    m.prop("wick_rack", 33, 7)
    m.reserve_rect(15, 9, 19, 12)
    m.prop("crate", 34, 16)
    m.use("wick_mug", 34, 16, "wick_mug", "Look")
    m.prop("washing_line", 17, 24)
    m.prop("washing_line", 33, 29)
    m.reserve_rect(14, 21, 20, 25)
    m.reserve_rect(30, 27, 36, 30)
    # bees, and what they'd like for supper
    for (x, y) in ((6, 21), (9, 20), (5, 25)):
        m.prop("hive_row", x + 1, y)
    for (x, y) in ((5, 28), (9, 28), (14, 19)):
        m.prop("flower_row", x, y)
    m.reserve_rect(3, 18, 12, 30)
    # an orchard behind the first house, for the wood and the blossom
    for (x, y) in ((4, 5), (8, 4), (12, 5), (5, 9), (15, 5)):
        m.prop("tree_fruit", x, y)
        m.reserve(x, y, 1)
    m.prop("barrel", 7, 7)
    m.prop("sack_pile", 10, 7)
    # candles to take home
    m.prop("candle_stall", 20, 18)
    m.reserve_rect(17, 15, 22, 19)
    m.use("wick_stall", 20, 18, "wick_stall", "Look")
    m.prop("beehive", 12, 21)
    m.use("wick_hives", 10, 20, "wick_hives", "Read")
    # a wall to climb over, a cart to sleep on, a school with a bell
    m.fence(28, 33, 22, gaps=(31,))
    m.use("wick_wall", 29, 22, "wick_wall", "Look")
    m.prop("cart", 20, 29)
    m.use("wick_lunchbox", 21, 29, "wick_lunchbox", "Look")
    m.prop("notice_board", 43, 16)
    m.use("wick_blackboard", 43, 16, "wick_blackboard", "Read")
    for (x, y) in ((41, 19), (43, 19), (45, 19), (42, 21), (44, 21)):
        m.prop("stump", x, y)
    m.reserve_rect(40, 16, 46, 22)
    m.board(29, 14, "wick.lit")
    m.prop("bench", 21, 14)
    m.prop("garden_bed", 5, 14)
    m.prop("garden_bed", 44, 27)
    m.prop("flower_row", 44, 31)
    m.reserve_rect(41, 29, 47, 32)
    m.prop("flower_row", 40, 5)
    m.prop("flower_row", 44, 5)
    m.prop("haybale", 23, 28)
    m.prop("sack_pile", 30, 11)
    m.prop("crate", 21, 11)
    m.prop("barrel", 29, 9)
    m.prop("well", 31, 18)
    for (x, y) in ((22, 21), (16, 16), (34, 19), (14, 29), (35, 27)):
        m.prop("lamp", x, y)
    m.use("wick_doorpost", 26, 9, "wick_doorpost", "Look")
    m.use("wick_lantern", 25, 17, "wick_lantern", "Look")
    # everybody exactly where they stood
    m.npc("hester", 25, 10, "down", "still:!wick.home")
    m.npc("barnaby", 30, 21, "down", "still:!wick.barnaby")
    m.npc("ambrose", 9, 22, "left", "still:!wick.ambrose")
    m.npc("hettie", 31, 12, "right", "still:!wick.hettie")
    m.npc("lottie", 35, 12, "left", "still:!wick.lottie")
    m.npc("thimble", 41, 16, "down", "still:!wick.thimble")
    m.npc("dunstan", 19, 30, "down", "still:!wick.dunstan")
    m.npc("odile", 25, 13, "up", "if:quest.t_wick_11,!wick.home")
    m.npc("odile", 23, 11, "right", "if:wick.home")
    m.npc("coil", 14, 31, "left", "if:wick.arrived")
    m.prop("ferry", 10, 35)
    m.use("wick_ferry", 13, 34, "wick_ferry", "Get in")
    m.spawn("start", 13, 30)
    m.spawn("from_mirefen", 13, 30)
    m.sign(15, 32, "Wickby | Friday boat: Fridays. No bees on board.")
    m.scatter(["tree_fruit", "tree_birch", "tree_oak"], 20, on=".,;")
    m.scatter(["bush_berry", "bush", "rock_s"], 9, on=".,;")
    m.scatter(["flowers_a", "flowers_b", "flowers_c"], 22, area=(2, 17, 15, 29), on=".,;", margin=0)
    m.scatter(["flowers_a", "flowers_b", "flowers_c", "pebbles", "grass_tuft", "fern"], 70, on=".,;", margin=0)
    return m
