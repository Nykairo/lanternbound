"""Patrol foes. They come from the body plans in plans.py; the bosses are sculpted one by one in keepers.py."""

from px import rgba, silhouette, trim
import palette as P
from plans import humanoid, quadruped, bug, flyer, slime, golem, serpent, mushroom_foe, clock_foe, wisp

INK = P.INK


def pal(*h):
    return [rgba(x) for x in h]


def blob(p, cx, cy, rx, ry, ramp, seed=0):
    n = len(ramp)
    for y in range(int(cy - ry - 1), int(cy + ry + 2)):
        for x in range(int(cx - rx - 1), int(cx + rx + 2)):
            dx = (x + 0.5 - cx) / max(rx, 0.1)
            dy = (y + 0.5 - cy) / max(ry, 0.1)
            d = dx * dx + dy * dy
            if d <= 1:
                light = 0.6 - dx * 0.3 - dy * 0.45 - (0.2 if d > 0.7 else 0)
                p.set(x, y, ramp[int(max(0, min(n - 1, light * n)))])


def eye(p, x, y, c=None, big=False):
    c = c or P.WHITE
    p.set(x, y, c)
    if big:
        p.set(x, y + 1, c)
        p.set(x + 1, y, INK)


# --- the patrol bestiary ----------------------------------------------------------------------

FOES = {
    "dimwisp": lambda pose: wisp(pal("3a5a8a", "5a86c0", "8ab4e8", "c6e0ff"), pose),
    "gravelurk": lambda pose: humanoid(pal("2a3a2e", "3e5a44", "56785a", "7a9a72"), pose, hunched=True, skin=pal("4e6a52", "6a8a6a", "8aaa86", "a8c8a0")),
    "bellghoul": lambda pose: humanoid(pal("2c2838", "403a52", "5a5070", "766a8a"), pose, hunched=True, weapon="bell", glow_eyes=P.LANTERN[4], w=20, h=26),
    "strawling": lambda pose: humanoid(pal("7a5a2a", "9a7a3e", "bd9c58", "d8bc78"), pose, skin=pal("9a7a3e", "bd9c58", "d8bc78", "eedaa8")),
    "crowbat": lambda pose: flyer(pal("1b1426", "2c2140", "3a2e56", "4e4070"), pose),
    "threshound": lambda pose: quadruped(pal("6a4a20", "8a6a30", "ad8a44", "c8a860"), pose, 26, 18, "dog"),
    "barkbeetle": lambda pose: bug(pal("3b2320", "5d3527", "824c31", "a96a40"), pose),
    "sporecap": lambda pose: mushroom_foe(P.MUSHROOM, pose),
    "thornfox": lambda pose: quadruped(pal("5a3428", "7c4a31", "a2683e", "c78f55"), pose, 22, 16, "thorn"),
    "mossback": lambda pose: golem(P.MOSS, pose, 24, 22, core=P.GRASS[5]),
    "moonmoth": lambda pose: flyer(pal("4a6c94", "6b93ba", "94bdd9", "c4e0f0", "eef8ff"), pose, 20, 14, "moth"),
    "bogged": lambda pose: humanoid(P.BONE, pose, weapon="bow", skin=P.BONE, glow_eyes=P.GRASS[5]),
    "antlerling": lambda pose: quadruped(pal("5a3428", "7c4a31", "a2683e", "c78f55"), pose, 20, 16, "deer"),
    "spirit_stag": lambda pose: quadruped(pal("8a9ab0", "b8c6d8", "dce6f0", "ffffff"), pose, 28, 22, "stag"),
    "spiderling": lambda pose: bug(pal("1e1830", "2c2440", "3e3456", "52486c"), pose, 12, 9, 8, False),
    "webspitter": lambda pose: bug(pal("2c2440", "3e3456", "52486c", "6c608a"), pose, 18, 13, 8, False, P.TEAL[4]),
    "broodguard": lambda pose: bug(pal("251a3f", "3a2560", "573585", "7c4fab"), pose, 28, 20, 8, True),
    "rockmite": lambda pose: bug(P.STONE[1:], pose, 12, 9, 6, True, P.LANTERN[4]),
    "goblin_sneak": lambda pose: humanoid(pal("3a2422", "5a3428", "7c4a31", "a2683e"), pose, hunched=True, skin=pal("4e7a3a", "6a9a4a", "8cc070", "aee090"), weapon="dagger"),
    "glimmer_golem": lambda pose: golem(P.GOLD, pose, 18, 20),
    "forge_sentinel": lambda pose: golem(pal("2a2a30", "3a3a44", "4c4c58", "62626e", "7a7a88"), pose, 26, 26, core=P.EMBER[4]),
    "shardcrawler": lambda pose: bug(P.CRYSTAL, pose, 14, 10, 6, True, P.WHITE),
    "prismwisp": lambda pose: wisp(P.CRYSTAL, pose, 16, P.VIOLET[5]),
    "gem_colossus": lambda pose: golem(P.CRYSTAL, pose, 28, 28, core=P.VIOLET[5], crystal=True),
    "bogfrog": lambda pose: slime(P.MOSS, pose, 16, 12, "frog"),
    "mireleech": lambda pose: serpent(pal("2a1e2a", "3e2c3e", "5a4058", "7a5a76"), pose, 20, 10),
    "lantern_eel": lambda pose: serpent(pal("1c4471", "23649a", "3389c2", "62b6df"), pose, 22, 12, P.LANTERN[5]),
    "gator_knight": lambda pose: quadruped(pal("2a3a1e", "3f5327", "5b7231", "7f9440"), pose, 30, 18, "gator"),
    "ember_imp": lambda pose: humanoid(P.EMBER, pose, skin=P.EMBER, horns=True, glow_eyes=P.LANTERN[5], w=14, h=18),
    "ash_brute": lambda pose: humanoid(pal("2e282e", "423a40", "5a5056", "766a6e"), pose, hunched=True, w=20, h=26, glow_eyes=P.EMBER[4]),
    "magma_blob": lambda pose: slime(P.EMBER[1:], pose, 16, 13),
    "ashen_champion": lambda pose: humanoid(pal("1c1618", "2a2226", "3a3034", "4c4044"), pose, weapon="sword", helm=P.EMBER[3], glow_eyes=P.EMBER[5], w=22, h=28),
    "bone_rattler": lambda pose: humanoid(P.BONE, pose, weapon="bow", skin=P.BONE),
    "crypt_ghoul": lambda pose: humanoid(pal("262838", "34384a", "464c5e", "5c6274"), pose, hunched=True, skin=pal("5c6274", "7a8090", "9aa0ae", "bcc0ca"), glow_eyes=P.TEAL[4]),
    "shade": lambda pose: wisp(pal("120c1f", "1f1535", "33214f", "4e3170"), pose, 18, P.RED[4]),
    "ossuary_knight": lambda pose: humanoid(P.BONE, pose, weapon="sword", helm=P.STONE[3], skin=P.BONE, glow_eyes=P.LANTERN[4], w=22, h=28),
    "hollowfolk": lambda pose: humanoid(P.VOID, pose, skin=pal("33214f", "4e3170", "6f4b93", "a87fd0"), glow_eyes=P.WHITE),
    "void_mote": lambda pose: wisp(P.VOID[1:] + [P.VIOLET[4]], pose, 14, P.VIOLET[5]),
    "wyrmling": lambda pose: flyer(pal("251a3f", "3a2560", "573585", "7c4fab"), pose, 22, 16, "dragon"),
    "rimewalker": lambda pose: quadruped(pal("1f1535", "33214f", "4e3170", "6f4b93"), pose, 30, 22, "wolf"),
    "mirror_imp": lambda pose: humanoid(pal("5a6a80", "8a9ab0", "b8c6d8", "dce6f0"), pose, skin=pal("8a9ab0", "b8c6d8", "dce6f0", "ffffff"), horns=True, w=14, h=18),
    "tick": lambda pose: clock_foe(P.STILL, pose),
    "echo_knight": lambda pose: humanoid(pal("3e2a62", "583c80", "6c5ca0", "8a86c4"), pose, weapon="sword", helm=P.TEAL[3], glow_eyes=P.TEAL[5]),
    "paradox": lambda pose: humanoid(pal("2a1c44", "3e2a62", "583c80", "6c5ca0"), pose, weapon="staff", glow_eyes=P.TEAL[5], w=20, h=26),
    "snowling": lambda pose: slime(pal("9fb4d0", "c2d4e8", "dce8f4", "f0f6fc", "ffffff"), pose, 16, 14, "snow"),
    "ice_mite": lambda pose: bug(P.ICE, pose, 12, 9, 6, True, P.TEAL[5]),
    "rimefang": lambda pose: quadruped(pal("6b93ba", "94bdd9", "c4e0f0", "eef8ff"), pose, 30, 20, "wolf_ice"),
    "still_sentinel": lambda pose: golem(P.STILL, pose, 22, 24, core=P.STILL[4]),
    "stilled_shade": lambda pose: wisp(P.STILL, pose, 16, P.WHITE),
}


# --- into the atlas ---------------------------------------------------------------------------

def build(sprites, enemies, bosses):
    import nightfoes  # the Night Road's foes live in their own file; it borrows the body plans here
    import keepers    # and the bosses are sculpted in theirs
    import fiends     # whoever has two legs and hands
    import golems     # whoever is made of something heavy
    import vermin     # hounds, beetles, wisps and blobs
    import winged     # dragons, bats and birds
    import oddments   # lamps on legs, candle ends, worms and jellyfish
    FOES.update(nightfoes.FOES)
    FOES.update(winged.FOES)
    FOES.update(oddments.FOES)
    # these can walk: pictures w0 and on, between one stand and the next
    steps = {}
    for eid in fiends.LOOKS:
        FOES[eid] = lambda pose, n=eid: fiends.picture(n, pose)
        steps[eid] = [p for p in fiends.POSES if str(p)[1:].isdigit()]
    for made, walkers in ((golems, golems.KINDS), (vermin, vermin.WALKERS)):
        for eid in made.KINDS:
            FOES[eid] = lambda pose, n=eid, m=made: m.picture(n, pose).flipped()
            if eid in walkers:
                steps[eid] = [p for p in made.POSES if str(p)[1:].isdigit()]
    for eid in list(enemies) + ["glimmermoth"]:
        if eid not in FOES:
            raise KeyError("no art for foe " + eid)
        for pose in [0, 1, "wind", "act"] + steps.get(eid, []):
            right = FOES[eid](pose)
            left = right.flipped()
            for side, img in (("r", right), ("l", left)):
                name = "e.%s.%s.%s" % (eid, side, pose)
                cut, ox, oy = trim(img.img, img.w // 2, img.h - 2)
                sprites[name] = (cut, ox, oy)
                sprites[name + ".flash"] = (silhouette(cut), ox, oy)
    for bid in bosses:
        poses = (0, 1, 2, 3, "wind", "act") + (keepers.STRIDE if bid in keepers.WALKERS else ())
        for pose in poses:
            pic, ox, oy = keepers.BOSSES[bid](pose)
            frame = "idle%d" % pose if isinstance(pose, int) else pose
            views = [("", pic, ox)]
            if bid in keepers.SIDEWAYS:
                views.append(("l.", pic.flipped(), pic.w - ox))
            for side, img, x in views:
                name = "boss.%s.%s%s" % (bid, side, frame)
                cut, cx, cy = trim(img.img, x, oy)
                sprites[name] = (cut, cx, cy)
                sprites[name + ".flash"] = (silhouette(cut), cx, cy)
