"""What came after the story: the podium by Lanternvale's town hall, the town crier and the
festival stalls, one secret hidden in every map, and the keepsakes: the way into Hearth House, the
birthday party, the statue, the hat stall, the rematch bell and the little graves.

Applied after tidy(), so nothing here nudges a single existing prop, and each secret finds its
prop wherever tidy left it. The checks that follow still make sure every new spot can be
reached face to face."""

# map id: (secret id, the prop it hides in, roughly where that prop is, what the prompt says)
SECRETS = {
    "hearthstead": ("hs_hive", "beehive", (5, 10), "Listen"),
    "lanternvale": ("lv_fountain", "fountain", (28, 18), "Look in"),
    "haybarrow": ("hb_scarecrow", "scarecrow", (10, 18), "Pockets"),
    "whisperwood": ("ww_stump", "stump", (21, 24), "Knock"),
    "lunewild": ("lw_camp", "campfire", (20, 17), "Rake ashes"),
    "silkthorn": ("sk_cocoon", "cocoon", (17, 18), "Listen"),
    "anvilheart": ("ah_statue", "statue", (31, 5), "Nose"),
    "prismdeep": ("pd_crystal", "crystal_violet", (19, 12), "Hum"),
    "mirefen": ("mf_frog", "frog_statue", (27, 14), "Stare"),
    "cinder": ("cr_banner", "banner", (16, 15), "Look closer"),
    "ossuary": ("os_box", "sarcophagus", (34, 21), "Read"),
    "starfall": ("sf_obelisk", "obelisk", (33, 7), "Read"),
    "seam": ("sm_mirror", "mirror_house", (28, 10), "Look"),
    "frostbell": ("fb_gift", "gift_pile", (22, 14), "Look"),
    "stillcourt": ("sc_tick", "clock_shard", (36, 14), "Listen"),
    "gloaming": ("gl_post", "pillar_broken", (6, 16), "Look closer"),
    "longtable": ("lt_soup", "soup_pot", (6, 6), "Taste"),
    "storybook": ("sb_book", "giant_book", (38, 18), "Read"),
    "dreamsea": ("ds_whale", "rock_mossy", (27, 16), "Listen"),
    "owlwood": ("ow_tree", "hunt_tree", (28, 10), "Look up"),
    "midnight": ("mm_tent", "fortune_tent", (12, 22), "Peek in"),
    "gulf": ("gf_sock", "gulf_tooth", (27, 24), "Look"),
    "belly": ("bl_log", "swallowed_ship", (24, 6), "Read log"),
    "nightmill": ("nm_press", "dew_press", (32, 10), "Press"),
    "wolfhour": ("wh_clock", "broken_clock", (18, 9), "Nudge"),
    "rimeglass": ("rg_frost", "ice_spike", (8, 28), "Look"),
    "choir": ("ch_baton", "podium", (24, 11), "Pick up"),
    "daybreak": ("db_scratch", "sun_obelisk", (8, 19), "Look closer"),
}

# Whoever SkyBlock elects, their stand-in takes the podium. Twirl and Sting hand out a little
# something every day, so they wave until it has been collected.
STAND_INS = ["vask", "hobb", "briar", "ledger", "gus", "twirl", "kelp", "dunn", "bumble", "jem", "sting", "aurel",
             "newcomer"]
OFFICE = {"vask": "aatrox", "hobb": "cole", "briar": "diana", "ledger": "diaz", "gus": "finnegan", "twirl": "foxy",
          "kelp": "marina", "dunn": "paul", "bumble": "derpy", "jem": "jerry", "sting": "scorpius", "aurel": "aura",
          "newcomer": "stranger"}
GIFTS = {"twirl", "sting"}


def apply(m):
    if m.id in SECRETS:
        sid, prop, near, verb = SECRETS[m.id]
        x, y = nearest(m, prop, near)
        m.use("secret_" + sid, x, y, "secret_" + sid, verb, "!secret." + sid)
    if m.id == "lanternvale":
        lanternvale(m)
    if m.id == "hearthstead":
        hearthstead(m)
    if m.id == "ossuary":
        ossuary(m)


def nearest(m, name, near):
    best = None
    for p, x, y in m.props:
        if p == name:
            d = (x - near[0]) ** 2 + (y - near[1]) ** 2
            if best is None or d < best[0]:
                best = (d, x, y)
    assert best is not None and best[0] <= 9, f"{m.id}: no {name} near {near} for its secret"
    return best[1], best[2]


def lanternvale(m):
    # the podium beside the town hall, and the board that waits on it until the sky has spoken
    m.prop("mayor_board", 25, 9)
    m.use("mayor_podium", 25, 10, "mayor_none", "Read", "!mayor.known")
    for nid in STAND_INS:
        rules = ["if:mayor." + OFFICE[nid], "mark:mayor.new"]
        if nid in GIFTS:
            rules.append("mark:!daily." + nid)
        m.npc(nid, 25, 10, "down", *rules)
    # the crier comes out for festivals and waves while there's a notice to hand over
    m.npc("crier", 31, 14, "down", "if:fest.any", "mark:fest.open")
    # stalls that only stand while their festival is on
    m.prop_if("zoo_wagon", 49, 24, "fest.zoo")
    m.prop_if("cake_stall", 46, 23, "fest.new_year")
    # an empty plinth beside the lantern, until the purse up in the sky fills one
    m.place("statue", 33, 12)
    # hats, west of the fruit stall
    m.prop("stall_hats", 17, 22)
    m.use("hat_stall", 17, 22, "hat_stall", "Hats")
    m.npc("toque", 19, 23, "down", "mark:!met.toque")
    # and a bell that calls old enemies back, next to the patrol post
    m.prop("rematch_bell", 51, 17)
    m.use("rematch_bell", 51, 17, "rematch_bell", "Ring")


def hearthstead(m):
    m.use("home_door", 16, 10, "home_door", "Go in")
    m.spawn("from_home", 16, 11)
    # where everything goes on the story's birthday
    m.place("party", 18, 20)
    for i, (x, y) in enumerate([(16, 22), (20, 22), (16, 18), (20, 18), (23, 21), (18, 16), (23, 19), (12, 20)]):
        m.place(f"guest{i + 1}", x, y)
    m.place("balloons1", 16, 20)
    m.place("balloons2", 21, 20)


def ossuary(m):
    # a dozen little plots in the quiet corner by the old gate
    m.place("graves", 18, 6)
    for i in range(12):
        m.place(f"grave{i + 1}", 7 + i % 6 * 2, 5 + i // 6 * 2)
