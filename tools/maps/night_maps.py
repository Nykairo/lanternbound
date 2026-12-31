"""The Night Road: the twelve hours of night under the world, and the inside of the Gulp.

Same toolkit as build_maps.py. Every hour has a way back to the one before, a gate on the
way to the next (shut until its keeper says otherwise), a board, a patrol post and somebody
who needs a hand.
"""
from mapkit import Map


def gate(m, hour, x, y):
    """The numbered gate at the end of an hour: shut, and then, once the hour is done, open."""
    m.prop_if(f"hour_gate_{hour}", x, y, f"!h{hour}.done")
    m.prop_if(f"hour_gate_{hour}_open", x, y, f"h{hour}.done")


def gated_exit(m, hour, x, edge, wall, floor, region, spawn, depth=5):
    """A way out three tiles wide going north (edge "n") or south ("s"), walled in on both
    sides, with the hour's gate standing right across it."""
    if edge == "n":
        y0, y1, gy, ey = 0, depth - 1, depth - 2, 0
    else:
        y0, y1, gy, ey = m.h - depth, m.h - 1, m.h - depth + 1, m.h - 1
    m.rect(x - 2, y0, x - 2, y1, wall)
    m.rect(x + 2, y0, x + 2, y1, wall)
    m.rect(x - 1, y0, x + 1, y1, floor)
    gate(m, hour, x, gy)
    m.exit(x - 1, ey, x + 1, ey, region, spawn)


def gloaming():
    m = Map("gloaming", "The Gloaming Stair", "stair", 46, 34, " ", 0.44, "deep", "gloaming", seed=101)
    # terraces of old stone stepping down through the dark, top left to bottom right
    m.disc(8, 6, 6, 4, "o", 0.25)
    m.disc(12, 17, 7, 5, "o", 0.25)
    m.disc(25, 11, 6, 4, "o", 0.25)
    m.disc(22, 26, 8, 5, "o", 0.25)
    m.disc(37, 25, 8, 6, "o", 0.2)
    m.disc(38, 8, 6, 4, "o", 0.25)
    m.noise("=", 0.1, on="o")
    m.opening(5, 0, 9, 3, "o")
    # the steps between them, cobbled and narrow
    m.path([(8, 8), (10, 13)], "=", 2)
    m.path([(16, 15), (21, 12)], "=", 2)
    m.path([(13, 21), (18, 24)], "=", 2)
    m.path([(28, 12), (33, 9)], "=", 2)
    m.path([(29, 26), (31, 25)], "=", 2)
    m.path([(37, 11), (37, 20)], "=", 2)
    m.sign(10, 4, "The Gloaming Stair | Mind the first step. And the second. And all of them, really.")
    m.npc("gloam", 14, 15, "down", "mark:h1.arrived,!h1.met", "mark:done.st2_stars,!h1.posts_told",
          "mark:h1.sun_named,!h1.hinge_given", "mark:done.st2_hinge,!boss.old_hinge", "mark:boss.old_hinge,!h1.done",
          "mark:quest.t_fret_2,!fret.gloam")
    m.npc("sun", 34, 26, "down", "if:!sun.with", "still:!h1.awake")
    m.npc("pip", 32, 25, "right", "if:!sun.with,pip.down")
    m.npc("mote", 40, 7, "left", "mark:h1.done,!tale.mote", "mark:done.t_mote_1,!tale.mote2",
          "mark:done.t_mote_2,!tale.mote_done")
    for i, (x, y) in enumerate([(12, 6), (7, 19), (27, 9), (20, 13), (18, 28), (25, 28)]):
        m.lamp(f"post{i + 1}", x, y, "star", "need:done.st2_stars")
    m.prop("pillar_broken", 6, 16)
    m.reserve(6, 16)
    m.board(36, 21)
    m.patrol(38, 9)
    m.reserve_rect(35, 7, 41, 10)
    m.chest("gl_box", 4, 7, "star_wick", 3)
    gated_exit(m, 1, 37, "s", " ", "o", "longtable", "from_gloaming")
    m.spawn("start", 7, 3)
    m.spawn("from_well", 7, 3)
    m.spawn("from_longtable", 37, 26)
    m.spawn("sunstep", 31, 27)
    m.exit(5, 0, 9, 0, "hearthstead", "from_well")
    m.trigger("gl_arrive", 5, 1, 10, 5, "gl_arrive", "!h1.arrived")
    m.trigger("gl_find", 29, 23, 33, 28, "gl_find_sun", "h1.met,!h1.found")
    m.trigger("gl_gate", 35, 27, 39, 28, "gl_gate", "done.st2_hinge,h1.sun_named,!boss.old_hinge")
    m.scatter(["pillar_broken", "rock_s", "night_tree"], 16, on="o=")
    m.scatter(["pebbles"], 14, on="o=", margin=0)
    return m


def longtable():
    m = Map("longtable", "The Long Table", "table", 48, 32, ".", 0.45, "night", "supper", seed=102)
    m.noise(",", 0.12)
    m.border("H", 2, 1)
    m.opening(0, 14, 2, 17, ".")
    m.path([(1, 15), (44, 15), (44, 5)], "_", 2)
    # the table itself, end to end across the valley, with chairs that waited a thousand years
    for i, x in enumerate(range(9, 40, 3)):
        # laid with plates and hope; then with supper; then somebody blows the candles out, and somebody else stands up
        m.prop_if("long_table", x, 12, "!h2.supper")
        m.prop_if("long_table_laid_" + "abc"[i % 3], x, 12, "h2.supper,!h2.dark,!boss.gobbler")
        m.prop_if("long_table_dark", x, 12, "h2.dark,!boss.gobbler")
        m.prop_if("long_table_mess", x, 12, "boss.gobbler,!h2.done")
        m.prop_if("long_table_laid_" + "bca"[i % 3], x, 12, "h2.done")
        m.prop("table_chair", x - 1, 10)
        m.prop("table_chair", x + 1, 13)
    m.reserve_rect(5, 9, 42, 13)
    m.rect(3, 4, 9, 8, "p")
    m.prop("soup_pot", 6, 6)
    m.reserve_rect(3, 4, 9, 8)
    m.npc("ladle", 8, 7, "down", "mark:h2.arrived,!h2.met", "mark:done.st2_supper,!h2.guests_told", "mark:h2.seated,!boss.gobbler",
          "mark:boss.gobbler,!h2.seconds_given", "mark:done.st2_seconds,!h2.done", "mark:quest.t_fret_2,!fret.ladle")
    m.npc("crumb", 14, 21, "up", "at:12,14:h2.sat_crumb", "at:12,14:h2.seated", "mark:h2.inviting,!h2.inv_crumb", "mark:h2.done,!tale.crumb", "mark:done.t_crumb_1,!tale.crumb2",
          "mark:done.t_crumb_2,!tale.crumb3", "mark:done.t_crumb_3,!tale.crumb_done")
    m.npc("grumbleton", 27, 6, "down", "at:26,9:h2.sat_grumbleton", "at:26,9:h2.seated", "mark:h2.inviting,!h2.inv_grumbleton")
    m.npc("hoot", 20, 19, "down", "at:18,14:h2.sat_hoot", "at:18,14:h2.seated", "mark:h2.inviting,!h2.inv_hoot", "mark:h2.done,!tale.recipes",
          "mark:done.t_recipe_1,!tale.recipes2",
          "mark:done.t_recipe_2,!tale.recipes_done", "mark:quest.t_lark_1,!choir.hoot")
    m.npc("veiled", 35, 20, "left", "if:!h2.unveiled", "at:30,14:h2.sat_veiled", "at:30,14:h2.seated", "mark:h2.inviting,!h2.inv_veiled")
    for (x0, y0, x1, y1) in [(11, 14, 15, 21), (25, 6, 28, 9), (17, 14, 21, 19), (29, 14, 36, 20)]:
        m.reserve_rect(x0, y0, x1, y1)
    m.board(12, 25)
    m.patrol(40, 25)
    m.reserve_rect(37, 23, 43, 27)
    m.sign(4, 18, "The Long Table | Supper is served at the Second Hour. It always has been. Nobody came.")
    m.chest("lt_box", 40, 4, "silver_spoon", 3)
    gated_exit(m, 2, 44, "n", "H", ".", "storybook", "from_longtable")
    m.spawn("start", 2, 15)
    m.spawn("from_gloaming", 2, 15)
    m.spawn("from_storybook", 44, 6)
    m.exit(0, 14, 0, 17, "gloaming", "from_longtable")
    m.trigger("lt_arrive", 1, 13, 5, 18, "lt_arrive", "!h2.arrived")
    m.scatter(["night_tree", "bush", "flowers_c"], 20, on=".,")
    m.scatter(["leaves", "pebbles"], 16, on=".,", margin=0)
    return m


def storybook():
    m = Map("storybook", "Storybook Vale", "book", 46, 34, "s", 0.4, "night", "story", seed=103)
    m.noise(",", 0.1, on="s")
    m.border("H", 2, 1)
    m.opening(0, 6, 2, 9, "s")
    # a river of ink, crossed by a bridge of stacked pages
    m.path([(30, 1), (28, 10), (31, 20), (44, 26)], "~", 3)
    m.path([(1, 7), (14, 9), (22, 14), (22, 32)], "_", 2)
    m.path([(22, 14), (34, 14), (37, 9)], "_", 2)
    m.path([(22, 20), (36, 26)], "_", 2)
    m.rect(28, 13, 31, 15, "p")
    m.rect(30, 19, 33, 21, "p")
    m.prop("rocking_chair", 21, 12)
    m.prop("lantern_ground", 19, 12)
    m.reserve_rect(18, 10, 24, 13)
    for (x, y) in [(8, 20), (12, 27), (38, 18), (5, 13)]:
        m.prop("giant_book", x, y)
    m.reserve_rect(3, 11, 14, 29)
    m.prop("lighthouse_small", 40, 28)
    m.reserve_rect(38, 26, 42, 29)
    m.npc("nan", 22, 13, "down", "mark:h3.arrived,!h3.met", "mark:done.st2_ink,!h3.endings_told",
          "mark:h3.endings,!h3.bedtime_given", "mark:done.st2_bedtime,!h3.wolf_told", "mark:boss.ink_wolf,!h3.done",
          "mark:h3.done,!tale.nan", "mark:done.t_nan_1,!tale.nan2", "mark:done.t_nan_2,morning,!nan.asked",
          "mark:done.t_nan_3,!tale.nan_done")
    m.npc("dauntless", 16, 24, "right", "mark:h3.endings_told,!h3.end_knight")
    m.npc("wenna", 38, 26, "left", "mark:h3.endings_told,!h3.end_wenna")
    m.npc("moon", 37, 8, "down", "mark:h3.endings_told,!h3.end_moon", "mark:quest.t_sly_1,!sly.shoe")
    for i, (x, y) in enumerate([(4, 24), (16, 4), (26, 30), (42, 12), (10, 30), (35, 4)]):
        m.lamp(f"page{i + 1}", x, y, "page", "if:tale.nan2")
    # the biggest book of all, open on the ground across the way to the gate
    m.prop_if("great_book", 21, 27, "!h3.wolf_out,!h3.done")
    m.prop_if("great_book_empty", 21, 27, "h3.wolf_out,!h3.done")
    m.prop_if("great_book_pup", 21, 27, "h3.done")
    m.reserve_rect(17, 23, 25, 28)
    m.board(27, 27)
    m.patrol(9, 5)
    m.reserve_rect(6, 3, 12, 6)
    m.sign(3, 5, "Storybook Vale | Once upon a time, this sign said something clever.")
    m.chest("sb_box", 43, 4, "ink_drop", 3)
    gated_exit(m, 3, 22, "s", "H", "s", "dreamsea", "from_storybook")
    m.spawn("start", 2, 7)
    m.spawn("from_longtable", 2, 7)
    m.spawn("from_dreamsea", 22, 27)
    m.exit(0, 6, 0, 9, "longtable", "from_storybook")
    m.trigger("sb_arrive", 1, 5, 5, 10, "sb_arrive", "!h3.arrived")
    m.trigger("sb_wolf", 19, 24, 25, 26, "sb_wolf", "done.st2_bedtime,!boss.ink_wolf")
    m.scatter(["ink_tree", "rock_s", "bush"], 20, on="s,")
    m.scatter(["pebbles", "flowers_a"], 14, on="s,", margin=0)
    return m


def dreamsea():
    m = Map("dreamsea", "The Sea of Sleep", "dream", 48, 34, "~", 0.5, "night", "dream", seed=104)
    m.noise("w", 0.06, on="~")
    # sandbars to walk on, shallow and pale, the water barely up to your ankles
    m.disc(22, 4, 6, 3, "s", 0.2)
    m.opening(19, 0, 24, 3, "s")
    m.path([(22, 6), (14, 14), (12, 22)], "s", 3)
    m.path([(14, 14), (26, 18), (38, 20)], "s", 3)
    m.path([(26, 18), (24, 28), (34, 30)], "s", 3)
    m.path([(38, 20), (40, 10), (40, 5)], "s", 3)
    m.disc(40, 6, 3, 2, "s", 0.1)
    m.disc(12, 23, 5, 4, "s", 0.2)
    m.disc(26, 18, 4, 3, "s", 0.2)
    m.disc(38, 21, 4, 3, "s", 0.2)
    m.disc(30, 30, 6, 3, "s", 0.2)
    m.disc(8, 8, 3, 2, "s", 0.3)
    m.path([(14, 14), (9, 9)], "s", 2)
    m.rect(5, 19, 8, 21, "p")
    m.prop("rock_mossy", 28, 16)
    m.reserve(28, 16)
    m.prop("lull_whale", 30, 13)
    m.reserve_rect(23, 7, 36, 14)
    m.npc("nell", 8, 20, "right", "mark:h4.arrived,!h4.met", "mark:done.st2_dreams,!h4.bubbles_told",
          "mark:h4.dreams_done,!h4.lullaby_given", "mark:done.st2_lullaby,!boss.night_mare", "mark:boss.night_mare,!h4.done",
          "mark:h4.done,!tale.dream", "mark:done.t_dream_1,!tale.dream_done")
    dreams = [(8, 8), (13, 13), (11, 25), (24, 19), (27, 16), (23, 27), (33, 30), (38, 22), (40, 14), (20, 5)]
    for i, (x, y) in enumerate(dreams):
        m.lamp(f"dream{i + 1}", x, y, "dream", "if:done.st2_dreams")
    m.board(16, 23)
    m.patrol(30, 31)
    m.reserve_rect(27, 29, 33, 32)
    m.sign(24, 2, "The Sea of Sleep | Please do not wake the whale. Please. We mean it.")
    m.chest("ds_box", 7, 9, "dream_pearl", 3)
    gated_exit(m, 4, 40, "n", "~", "s", "owlwood", "from_dreamsea")
    m.spawn("start", 21, 1)
    m.spawn("from_storybook", 21, 1)
    m.spawn("from_owlwood", 40, 7)
    m.exit(19, 0, 24, 0, "storybook", "from_dreamsea")
    m.trigger("ds_arrive", 19, 1, 24, 4, "ds_arrive", "!h4.arrived")
    m.trigger("ds_sleep", 36, 19, 40, 22, "ds_sleep", "done.st2_lullaby,!boss.night_mare")
    m.scatter(["dream_coral", "rock_mossy", "lily"], 18, on="s")
    m.scatter(["pebbles"], 10, on="s", margin=0)
    return m


def owlwood():
    m = Map("owlwood", "Owlwatch Wood", "owl", 48, 34, "m", 0.52, "night", "hunt", seed=105)
    m.noise(".", 0.25, on="m")
    m.border("H", 2, 1)
    m.opening(0, 22, 2, 25, "m")
    m.path([(1, 23), (12, 22), (20, 16), (30, 18), (41, 1)], "_", 2)
    m.path([(20, 16), (22, 8)], "_", 2)
    m.path([(30, 18), (34, 27)], "_", 2)
    # the clearing where the hunters camp, and Lady Talon's branch above it
    m.disc(22, 10, 6, 4, ".", 0.2)
    m.prop("campfire", 22, 11)
    m.prop("tent_red", 17, 8)
    m.prop("hunt_tree", 28, 10)
    for i, (x, y) in enumerate([(18, 11), (19, 13), (24, 13), (26, 12), (14, 11), (23, 6)]):
        m.prop("hunter_" + "ab"[i % 2], x, y)
    m.reserve_rect(15, 3, 31, 13)
    m.npc("talon", 25, 9, "down", "lift:17", "mark:done.st2_hunt,!boss.lady_talon", "mark:boss.lady_talon,!h5.due_given",
          "mark:done.st2_due,!h5.done", "mark:h5.done,!tale.talon", "mark:done.t_talon_1,!tale.talon2",
          "mark:done.t_talon_2,!tale.talon3", "mark:done.t_talon_3,!tale.talon_done", "mark:quest.t_lark_1,!choir.talon")
    # the sun, hung up in a hunter's cage by the fire until the trial is won
    m.npc("caged_sun", 21, 9, "down", "if:sun.away,h5.met")
    # crumbs of sunlight, all the way to the fire
    for (x, y) in ((7, 23), (10, 22), (13, 21), (16, 19), (19, 17), (22, 16), (25, 17), (28, 18), (30, 16), (27, 14), (24, 14)):
        m.prop_if("spark_glint", x, y, "h5.arrived,!h5.met")
    m.npc("burrow", 9, 27, "up", "mark:h5.met,!h5.burrow")
    m.npc("rue", 33, 27, "left", "mark:h5.met,!h5.rue")
    m.board(13, 18)
    m.patrol(38, 12)
    m.reserve_rect(35, 10, 41, 14)
    m.sign(5, 21, "Owlwatch Wood | Hunting by permit only. Permits by Lady Talon only. Good luck.")
    m.chest("ow_box", 45, 30, "owl_down", 3)
    gated_exit(m, 5, 41, "n", "H", "m", "midnight", "from_owlwood")
    m.spawn("start", 2, 23)
    m.spawn("from_dreamsea", 2, 23)
    m.spawn("from_midnight", 41, 6)
    m.exit(0, 22, 0, 25, "dreamsea", "from_owlwood")
    m.trigger("ow_arrive", 1, 21, 5, 26, "ow_arrive", "!h5.arrived")
    m.trigger("ow_trail1", 17, 14, 21, 18, "ow_trail1", "h5.arrived,!h5.trail1")
    m.trigger("ow_trail2", 28, 16, 32, 20, "ow_trail2", "h5.trail1,!h5.met")
    m.scatter(["owl_tree", "owl_tree", "tree_pine", "mushroom_glow", "stump"], 34, on="m.")
    m.scatter(["leaves", "flowers_b"], 18, on="m.", margin=0)
    return m


def midnight():
    m = Map("midnight", "The Midnight Market", "market", 50, 30, " ", 0.35, "night", "midnight", seed=106)
    # one long bridge of a street over nothing, wide in the middle where the stage is
    m.rect(0, 11, 47, 20, "=")
    m.disc(25, 9, 10, 6, "=", 0.15)
    m.disc(12, 22, 6, 4, "=", 0.2)
    m.disc(39, 22, 5, 4, "=", 0.2)
    m.path([(2, 15), (47, 15)], "_", 1)
    m.prop("auction_stage", 25, 6)
    m.reserve_rect(19, 2, 31, 7)
    for (kind, x) in (("night_stall", 5), ("stall_hours", 13), ("stall_yesterdays", 33), ("night_stall", 41)):
        m.prop(kind, x, 12)
    for (kind, x) in (("night_stall", 7), ("stall_masks", 17), ("night_stall", 24), ("night_stall", 33)):
        m.prop(kind, x, 19)
    m.reserve_rect(2, 11, 46, 12)
    # paper lanterns over the street
    for (x, y) in ((9, 11), (37, 11), (9, 18), (21, 18), (37, 18)):
        m.prop("lantern_string", x, y)
    m.prop("fortune_tent", 12, 22)
    m.reserve_rect(9, 20, 15, 23)
    m.npc("twelve", 25, 8, "down", "mark:h6.arrived,!h6.met", "mark:done.st2_paddle,!boss.lot_thirteen",
          "mark:boss.lot_thirteen,!h6.after_given", "mark:done.st2_after,!h6.done")
    m.npc("vesper", 30, 9, "left", "if:!h6.key")
    m.npc("fizzle", 20, 11, "down")
    m.npc("sly", 40, 23, "left", "mark:h6.met,!h6.sly", "mark:h6.done,!tale.sly", "mark:done.t_sly_1,!tale.sly2",
          "mark:done.t_sly_2,!tale.sly_done")
    m.npc("madame_moth", 12, 24, "up", "mark:h6.done,!tale.moth", "mark:done.t_moth_1,!tale.moth2",
          "mark:done.t_moth_2,!tale.moth3", "mark:quest.t_moth_3,morning", "mark:done.t_moth_3,!tale.moth_done")
    m.board(30, 17)
    m.patrol(36, 21)
    m.sign(3, 17, "The Midnight Market | Open from midnight to midnight. Closed in between.")
    m.chest("mm_box", 37, 25, "midnight_coin", 3)
    gated_exit(m, 6, 46, "s", " ", "=", "gulf", "from_midnight", depth=11)
    m.spawn("start", 1, 15)
    m.spawn("from_owlwood", 1, 15)
    m.spawn("from_gulf", 46, 17)
    m.exit(0, 12, 0, 18, "owlwood", "from_midnight")
    m.trigger("mm_arrive", 0, 12, 4, 18, "mm_arrive", "!h6.arrived")
    m.scatter(["barrel", "crate", "lantern_ground"], 14, on="=")
    return m


def gulf():
    m = Map("gulf", "The Gulf", "gulf", 46, 36, " ", 0.7, "deep", "gulf", seed=107)
    # stepping stones over nothing, and nothing in every direction
    pts = [(1, 6), (8, 7), (12, 12), (9, 18), (15, 24), (24, 22), (30, 15), (36, 20), (38, 28), (42, 30)]
    m.path(pts, "o", 2)
    for (x, y) in pts[1:-1]:
        m.disc(x, y, 2.5, 2, "o", 0.3)
    m.disc(24, 22, 5, 3, "o", 0.2)
    m.disc(38, 28, 4, 3, "o", 0.2)
    m.rect(0, 5, 2, 8, "o")
    m.rect(40, 29, 44, 31, "o")
    # its teeth come up out of the dark on both sides of the way
    for (x, y) in [(3, 17), (18, 10), (23, 16), (5, 29), (15, 31), (27, 31), (40, 14), (44, 22), (30, 7)]:
        m.prop("gulf_fang", x, y)
    m.prop("gulf_tooth", 27, 24)
    # and whatever anybody ever lost is still falling past
    for i, (x, y) in enumerate([(17, 4), (24, 9), (4, 13), (13, 28), (20, 29), (33, 28), (42, 10), (35, 6), (31, 23), (21, 14), (6, 24), (41, 18)]):
        m.prop("drift_" + "abcde"[i * 2 % 5], x, y)
    m.npc("pip", 6, 7, "right", "if:h7.arrived,!h7.swallowed")
    m.npc("gulpling", 26, 21, "left", "if:boss.gulp", "mark:h7.done,!tale.gulpling", "mark:done.t_gulp_1,!tale.gulpling_done")
    m.npc("tock", 37, 27, "up", "if:boss.gulp", "mark:boss.gulp,!h7.tock", "mark:done.st2_strike,!h7.done",
          "mark:quest.t_fret_2,!fret.tock", "mark:h7.done,!tale.tock", "mark:done.t_tock_1,!tale.tock_done")
    for i, (x, y) in enumerate([(8, 9), (16, 26), (31, 17)]):
        m.lamp(f"minute{i + 1}", x, y, "minute", "if:tale.tock")
    m.board(22, 23)
    m.patrol(12, 13)
    m.sign(4, 5, "The Gulf | (Someone has scratched underneath: DON'T)")
    m.chest("gf_box", 39, 28, "gulp_scale", 3)
    gated_exit(m, 7, 42, "s", " ", "o", "nightmill", "from_gulf")
    m.spawn("start", 1, 6)
    m.spawn("from_midnight", 1, 6)
    m.spawn("from_belly", 24, 22)
    m.spawn("from_nightmill", 41, 29)
    m.exit(0, 5, 0, 8, "midnight", "from_gulf")
    m.trigger("gf_arrive", 0, 5, 3, 8, "gf_arrive", "!h7.arrived")
    m.trigger("gf_maw", 22, 20, 26, 24, "gf_maw", "done.st2_deep,!h7.swallowed")
    m.scatter(["rock_s", "rock_l"], 10, on="o")
    return m


def belly():
    m = Map("belly", "Inside the Gulp", "belly", 40, 30, "u", 0.56, "deep", "gulf", seed=108)
    m.noise(".", 0.15, on="u")
    m.border("W", 2, 1)
    m.disc(10, 22, 5, 3, "~", 0.3)
    m.disc(30, 8, 4, 2, "~", 0.3)
    m.path([(5, 5), (20, 15), (34, 24)], "_", 2)
    for (x, y) in [(10, 8), (18, 12), (26, 18)]:
        m.prop("rib_arch", x, y)
    m.prop("swallowed_ship", 24, 6)
    m.reserve_rect(18, 2, 31, 7)
    m.prop("teacup_house", 9, 15)
    m.reserve_rect(6, 13, 13, 16)
    for (x, y) in [(4, 26), (16, 26), (36, 6), (20, 21)]:
        m.prop("lantern_lost", x, y)
    m.npc("hollis", 14, 16, "left", "mark:h7.in,!h7.hollis")
    m.npc("tock", 9, 17, "down", "if:!boss.gulp", "mark:h7.in,!h7.tock_in")
    m.spawn("start", 5, 4)
    m.trigger("bl_arrive", 3, 3, 7, 6, "bl_arrive", "!h7.in")
    m.trigger("bl_heart", 32, 22, 36, 26, "bl_heart", "h7.tock_in,!boss.gulp")
    m.scatter(["rock_s", "crate", "barrel"], 12, on="u.")
    return m


def nightmill():
    m = Map("nightmill", "The Night Mill", "mill", 48, 34, "o", 0.45, "night", "mill", seed=109)
    m.border("W", 2, 0)
    m.opening(0, 3, 2, 6, "o")
    m.path([(6, 34), (8, 20)], "~", 3)
    m.path([(1, 4), (12, 6), (24, 16), (44, 16), (44, 5)], "_", 2)
    m.path([(18, 12), (17, 23), (24, 28)], "_", 2)
    for (x0, y0, x1, y1) in ((15, 6, 22, 11), (28, 5, 41, 11), (30, 23, 42, 30), (12, 25, 20, 30), (4, 9, 10, 14)):
        m.rect(x0, y0, x1, y1, "p")
    # nothing moves and nothing is warm until the levers are up
    m.prop_if("mill_wheel_still", 8, 21, "!h8.levers")
    m.prop_if("mill_wheel", 8, 21, "h8.levers")
    m.reserve_rect(4, 18, 12, 23)
    m.prop_if("dawn_oven_cold", 18, 10, "!h8.levers")
    m.prop_if("dawn_oven", 18, 10, "h8.levers")
    m.prop("dew_press", 32, 10)
    m.prop("mist_loom", 36, 26)
    m.reserve_rect(14, 6, 40, 11)
    m.reserve_rect(32, 23, 41, 27)
    # the mill itself, with an opinion nailed to its door; and, taller than the mill, the shed at the bottom of the yard
    m.prop_if("mill_hall", 35, 6, "!h8.levers")
    m.prop_if("mill_hall_on", 35, 6, "h8.levers")
    m.prop("dawn_shed", 25, 25)
    m.prop_if("dawnmaker_cold", 25, 26, "!boss.dawnmaker")
    m.prop_if("dawnmaker_on", 25, 26, "boss.dawnmaker")
    m.reserve_rect(20, 17, 30, 30)
    for (x, y) in ((37, 14), (12, 17)):
        m.prop_if("mill_belt", x, y, "!h8.levers")
        m.prop_if("mill_belt_on", x, y, "h8.levers")
    m.reserve_rect(34, 13, 40, 15)
    m.reserve_rect(9, 16, 15, 18)
    m.npc("grist", 13, 6, "down", "mark:h8.arrived,!h8.met", "mark:done.st2_mill,!h8.levers_told",
          "mark:h8.levers,!h8.shift_given", "mark:done.st2_shift,!boss.dawnmaker", "mark:boss.dawnmaker,!h8.done",
          "mark:h8.done,!tale.union", "mark:done.t_union_1,!tale.union2", "mark:done.t_union_2,!tale.union_done")
    m.npc("kettlebell", 21, 12, "down", "mark:quest.t_recipe_2,!recipe.kettlebell")
    m.npc("weft", 39, 25, "left")
    m.npc("pim", 31, 25, "left")
    for i, (x, y) in enumerate([(15, 12), (29, 11), (33, 28)]):
        m.lamp(f"lever{i + 1}", x, y, "lever", "need:done.st2_mill")
    m.board(11, 25)
    m.patrol(16, 29)
    m.reserve_rect(13, 26, 19, 30)
    m.sign(4, 8, "The Night Mill | Where the morning is made. Hard hats. Quiet please, the dew is setting.")
    m.chest("nm_box", 44, 30, "mill_gear", 3)
    gated_exit(m, 8, 44, "n", "W", "o", "wolfhour", "from_nightmill")
    m.spawn("start", 2, 4)
    m.spawn("from_gulf", 2, 4)
    m.spawn("from_wolfhour", 44, 7)
    m.exit(0, 3, 0, 6, "gulf", "from_nightmill")
    m.trigger("nm_arrive", 1, 2, 5, 7, "nm_arrive", "!h8.arrived")
    m.trigger("nm_engine", 22, 26, 26, 30, "nm_engine", "done.st2_shift,!boss.dawnmaker")
    m.scatter(["sack_pile", "crate", "barrel", "support_beam"], 18, on="op")
    m.scatter(["pebbles"], 12, on="op", margin=0)
    return m


def wolfhour():
    m = Map("wolfhour", "The Fretting Fields", "worry", 46, 34, ":", 0.5, "night", "worry", seed=110)
    m.noise(".", 0.25, on=":")
    m.border("H", 2, 1)
    m.opening(0, 16, 2, 19, ":")
    m.path([(1, 17), (14, 15), (22, 18), (21, 32)], "_", 2)
    m.path([(22, 18), (31, 11)], "_", 2)
    m.prop("crooked_house", 13, 9)
    m.prop("broken_clock", 18, 9)
    m.reserve_rect(7, 2, 19, 10)
    m.prop_if("clock_tower", 32, 9, "!boss.wolf_at_three")
    m.prop_if("clock_tower_on", 32, 9, "boss.wolf_at_three")
    m.reserve_rect(29, 2, 35, 9)
    m.fence(26, 39, 24, gaps=(33,))
    # what they grow here is mostly reasons not to
    for (x, y) in ((28, 27), (32, 27), (36, 27), (30, 29), (34, 29), (38, 29), (28, 31), (36, 31)):
        m.prop("fret_crop", x, y)
    m.prop("scarecrow", 33, 28)
    m.reserve_rect(26, 25, 40, 31)
    for (kind, x, y) in (("a", 24, 14), ("b", 10, 20), ("a", 37, 18), ("b", 14, 29), ("b", 41, 27)):
        m.prop("worry_sign_" + kind, x, y)
        m.reserve(x, y)
    m.npc("fret", 16, 12, "down", "mark:h9.arrived,!h9.met", "mark:done.st2_worries,!h9.clock_told",
          "mark:h9.shadow_met,!h9.gift_given", "mark:done.st2_gift,!boss.wolf_at_three", "mark:boss.wolf_at_three,!h9.done",
          "mark:h9.done,!tale.fret", "mark:done.t_fret_1,!tale.fret2", "mark:done.t_fret_2,!tale.fret_done")
    m.npc("shadow", 33, 11, "down", "if:h9.clock_told,!h9.done")
    m.board(26, 20)
    m.patrol(9, 25)
    m.reserve_rect(6, 23, 12, 27)
    m.sign(4, 15, "The Fretting Fields | What if this sign is wrong? (It isn't. Probably.)")
    m.chest("wh_box", 43, 4, "worry_stone", 3)
    gated_exit(m, 9, 21, "s", "H", ":", "rimeglass", "from_wolfhour")
    m.spawn("start", 2, 17)
    m.spawn("from_nightmill", 2, 17)
    m.spawn("from_rimeglass", 21, 27)
    m.exit(0, 16, 0, 19, "nightmill", "from_wolfhour")
    m.trigger("wh_arrive", 1, 15, 5, 20, "wh_arrive", "!h9.arrived")
    m.trigger("wh_clock", 29, 10, 35, 13, "wh_clock", "h9.clock_told,!h9.shadow_met")
    m.trigger("wh_wolf", 18, 24, 24, 27, "wh_wolf", "done.st2_gift,!boss.wolf_at_three")
    m.scatter(["worry_tree", "tree_dead", "rock_s"], 24, on=":.")
    m.scatter(["leaves"], 14, on=":.", margin=0)
    return m


def rimeglass():
    m = Map("rimeglass", "Rimeglass Mere", "rime", 48, 34, "*", 0.65, "night", "rime", seed=111)
    m.border("H", 2, 1)
    m.opening(20, 0, 23, 2, "*")
    # the mere: one great sheet of ice with stars frozen in it
    m.disc(26, 18, 15, 9, "i", 0.15)
    m.path([(21, 1), (14, 9), (22, 16), (34, 22), (44, 27), (44, 30)], "_", 2, on="*")
    m.disc(10, 9, 4, 3, "o", 0.2)
    for i, (x, y) in enumerate([(20, 15), (26, 20), (31, 14), (36, 21), (17, 21), (29, 24), (14, 17), (23, 13), (27, 15), (34, 13), (19, 18), (24, 22),
                                (33, 18), (38, 18), (21, 25), (30, 21), (35, 24), (13, 20), (28, 11), (25, 17)]):
        m.prop("star_ice_" + "abcbcac"[i % 7], x, y)
    m.prop("ice_hole", 30, 23)
    m.reserve(30, 23)
    for (x, y) in [(6, 14), (8, 5), (14, 5)]:
        m.prop("ice_window", x, y)
    m.reserve_rect(4, 3, 16, 15)
    # Hoar's studio: a house, a sled full of paints, and something he did on a very long night
    m.prop("snow_house", 6, 9)
    m.prop("sled", 5, 12)
    m.prop("ice_swan", 11, 13)
    m.npc("hoar", 11, 9, "right", "mark:h10.arrived,!h10.met", "mark:done.st2_warm,!h10.braziers_told",
          "mark:h10.warm,!h10.frost_given", "mark:done.st2_frost,!boss.hoarwing", "mark:boss.hoarwing,!h10.done",
          "mark:h10.done,!tale.hoar", "mark:done.t_hoar_1,!tale.hoar_done")
    m.npc("nocturne", 26, 12, "down", "if:h10.offer,!h10.refused")
    for i, (x, y) in enumerate([(16, 12), (22, 17), (28, 19), (33, 16), (37, 23), (42, 25)]):
        m.lamp(f"brazier{i + 1}", x, y, "brazier", "need:done.st2_warm")
    m.prop("ice_spike", 8, 28)
    m.reserve(8, 28)
    m.board(18, 6)
    m.patrol(38, 7)
    m.reserve_rect(35, 5, 41, 9)
    m.sign(24, 3, "Rimeglass Mere | The ice is thick. The stars under it are thicker. Don't ask.")
    m.chest("rg_box", 4, 30, "rime_lace", 3)
    gated_exit(m, 10, 44, "s", "H", "*", "choir", "from_rimeglass")
    m.spawn("start", 21, 1)
    m.spawn("from_wolfhour", 21, 1)
    m.spawn("from_choir", 44, 27)
    m.exit(20, 0, 23, 0, "wolfhour", "from_rimeglass")
    m.trigger("rg_arrive", 19, 1, 24, 4, "rg_arrive", "!h10.arrived")
    m.trigger("rg_offer", 23, 14, 29, 18, "rg_offer", "h10.warm,!h10.offer")
    m.trigger("rg_moth", 38, 21, 42, 24, "rg_moth", "done.st2_frost,!boss.hoarwing")
    for (x, y) in ((29, 4), (33, 3), (43, 10), (45, 13), (44, 17), (4, 19), (6, 23), (3, 26), (12, 30), (16, 29), (24, 31), (33, 30), (37, 31)):
        m.prop("tree_snow", x, y)
        m.reserve(x, y)
    m.scatter(["tree_snow", "ice_spike", "frost_fern", "rock_s"], 24, on="*")
    m.scatter(["frost_fern"], 10, on="*", margin=0)
    return m


def choir():
    m = Map("choir", "The Choir Cliffs", "choir", 46, 34, " ", 0.4, "dawn", "choir", seed=112)
    m.disc(10, 25, 9, 6, "o", 0.25)
    m.disc(24, 14, 11, 7, ".", 0.25)
    m.disc(36, 6, 8, 5, "o", 0.25)
    m.disc(37, 25, 6, 4, ".", 0.25)
    m.noise(".", 0.2, on="o")
    m.opening(0, 24, 3, 27, "o")
    m.path([(1, 25), (12, 22), (20, 16), (30, 10), (37, 6)], "_", 2)
    m.path([(24, 16), (36, 24)], "_", 2)
    m.prop("podium", 24, 11)
    m.reserve_rect(21, 9, 27, 12)
    m.music_if("h11.song", "choir_full")
    m.npc("lark", 24, 10, "down", "mark:h11.arrived,!h11.met", "mark:done.st2_notes,!h11.notes_told",
          "mark:h11.notes,!h11.rehearse_given", "mark:done.st2_rehearse,!boss.the_hush", "mark:boss.the_hush,!h11.done",
          "mark:h11.done,!tale.lark", "mark:done.t_lark_1,!tale.lark_done", "mark:quest.t_union_1,!union.lark")
    m.npc("pipit", 36, 23, "left")
    m.npc("cawdor", 8, 22, "right")
    notes = [(5, 28), (14, 28), (17, 13), (28, 18), (31, 13), (39, 26), (33, 5), (41, 8)]
    for i, (x, y) in enumerate(notes):
        m.lamp(f"note{i + 1}", x, y, "note", "need:done.st2_notes")
    for (x, y) in [(9, 20), (14, 24), (33, 22), (40, 5)]:
        m.prop("bird_perch", x, y)
    # hundreds of them, in neat rows, fast asleep; and later on very much not
    rows = [(6, 20), (15, 21), (8, 28), (13, 30), (16, 10), (30, 9), (31, 16), (20, 20), (27, 20), (17, 16), (39, 22), (35, 28), (41, 25), (31, 4), (41, 5), (34, 11)]
    for i, (x, y) in enumerate(rows):
        m.prop_if("choir_row_" + "abcd"[i % 4], x, y, "!h11.song")
        m.prop_if("choir_awake_" + "abcd"[i % 4], x, y, "h11.song")
        m.reserve_rect(x - 2, y - 1, x + 2, y)
    m.board(19, 18)
    m.patrol(36, 8)
    m.reserve_rect(33, 6, 39, 9)
    m.sign(3, 23, "The Choir Cliffs | Rehearsals nightly. Performance: once, at dawn. No refunds.")
    m.chest("ch_box", 40, 27, "lark_quill", 3)
    gated_exit(m, 11, 37, "n", " ", "o", "daybreak", "from_choir")
    m.spawn("start", 1, 25)
    m.spawn("from_rimeglass", 1, 25)
    m.spawn("from_daybreak", 37, 6)
    m.exit(0, 24, 0, 27, "rimeglass", "from_choir")
    m.trigger("ch_arrive", 0, 23, 4, 28, "ch_arrive", "!h11.arrived")
    m.trigger("ch_hush", 20, 12, 28, 17, "ch_hush", "done.st2_rehearse,!boss.the_hush")
    m.scatter(["rock_s", "rock_mossy", "flowers_a", "bush"], 18, on="o.")
    m.scatter(["nest", "pebbles"], 12, on="o.", margin=0)
    return m


def daybreak():
    m = Map("daybreak", "Daybreak Rim", "dawn", 46, 30, "e", 0.3, "dawn", "daybreak", seed=113)
    m.noise("o", 0.15, on="e")
    # the east edge of the world: past the gate there is only sky, getting lighter
    m.rect(40, 0, 45, 29, " ")
    m.disc(42, 15, 4, 6, "e", 0.15)
    m.rect(0, 0, 45, 1, " ")
    m.rect(0, 28, 45, 29, " ")
    m.opening(0, 12, 2, 16, "e")
    m.path([(1, 14), (36, 14)], "_", 2)
    m.prop_if("dawn_gate", 39, 15, "!boss.nocturne")
    m.prop_if("dawn_gate_open", 39, 15, "boss.nocturne")
    m.reserve_rect(32, 9, 44, 18)
    for (x, y) in [(8, 10), (8, 19), (18, 10), (18, 19), (28, 10), (28, 19)]:
        m.prop("sun_obelisk", x, y)
    m.npc("nocturne", 34, 14, "left", "if:!morning")
    # once the night is over, everyone who kept an hour comes to see the morning
    hours = [("gloam", 10, 7), ("ladle", 14, 6), ("nan", 18, 6), ("nell", 22, 5), ("talon", 26, 6), ("twelve", 30, 7),
             ("tock", 12, 22), ("grist", 16, 23), ("fret", 20, 23), ("hoar", 24, 23), ("lark", 28, 22)]
    for (nid, x, y) in hours:
        m.npc(nid, x, y, "right" if y < 14 else "right", "if:h12.gathered")
    m.npc("odile", 31, 12, "right", "if:h12.gathered")
    m.npc("pip", 33, 13, "right", "if:h12.gathered,!dawn.pip")
    m.board(6, 24)
    m.patrol(20, 25)
    m.sign(3, 11, "Daybreak Rim | East. As east as it gets.")
    m.chest("db_box", 4, 4, "dawn_dust", 3)
    m.spawn("start", 1, 14)
    m.spawn("from_choir", 1, 14)
    m.spawn("dawn", 30, 14)
    m.exit(0, 12, 0, 16, "choir", "from_daybreak")
    m.trigger("db_arrive", 0, 11, 4, 17, "db_arrive", "!h12.arrived")
    m.trigger("db_gate", 28, 12, 33, 17, "db_gate", "done.st2_last,!boss.nocturne")
    m.scatter(["rock_s", "cloud_puff"], 14, on="eo")
    m.scatter(["pebbles"], 10, on="eo", margin=0)
    return m


NIGHT = [gloaming, longtable, storybook, dreamsea, owlwood, midnight, gulf, belly, nightmill, wolfhour,
         rimeglass, choir, daybreak]
