"""Hats from the stall in Lanternvale, drawn to sit on the hero's head.

  hat.<id>.<d|u|l|r><0|1>   worn; two frames so a propeller can spin and a candle can flicker
  hat.<id>.icon             24x24, for the stall and the hat stand
  hat.<id>.big              worn on the 40x40 talking portrait; that one is sculpted in faces.py

Rows are 20 wide. Column 2 is the left edge of the hero's 16x24 frame, and each view says which
row of that frame its first line belongs to, so a tall hat can start well above the head.
"""

import faces
from px import Pix, rgba, trim
import palette as P

INK = P.INK
# the worn sprites: the hero's own frame with room above it and to the sides
W, H = 26, 36
OX, OY = 5, 12
ANCHOR = (OX + 8, OY + 22)
CARD = 44

C = {
    "w": P.WHITE, "W": P.STONE[4], "y": P.GOLD[2], "Y": P.GOLD[3], "f": P.LANTERN[5], "L": P.LANTERN[4], "l": P.LANTERN[3],
    "r": P.RED[3], "R": P.RED[2], "b": P.WATER[3], "B": P.WATER[2], "g": P.GRASS[4], "G": P.GRASS[2], "n": P.WOOD[2],
    "N": P.WOOD[1], "k": rgba("2a2440"), "K": rgba("463c66"), "s": P.STONE[3], "S": P.STONE[5], "h": P.BONE[4], "H": P.BONE[3],
    "v": P.VIOLET[2], "V": P.VIOLET[3], "u": P.VIOLET[1], "t": P.TEAL[3], "T": P.TEAL[1], "p": P.PINK[3], "q": P.PINK[4],
    "o": rgba("e2701e"), "O": rgba("f5902f"), "d": rgba("a84a12"), "c": P.SAND[3], "C": P.SAND[2], "m": P.SAND[1],
    "x": P.INK, "a": P.LANTERN[2], "D": P.LEAF[2], "e": P.LEAF[3],
}

HATS = {
    "crown": dict(
        d=(0, ["....Y....YY....Y....",
               "....YY..YYYY..YY....",
               "....YYYYYYYYYYYY....",
               "....YrYYYbbYYYrY....",
               "....yyyyyyyyyyyy...."]),
        u=(0, ["....Y....YY....Y....",
               "....YY..YYYY..YY....",
               "....YYYYYYYYYYYY....",
               "....YYYYYYYYYYYY....",
               "....yyyyyyyyyyyy...."]),
        l=(0, ["...Y....Y....Y......",
               "...YY..YYY..YY......",
               "...YYYYYYYYYYY......",
               "...YbYYYYrYYYY......",
               "...yyyyyyyyyyy......"])),
    "strawhat": dict(
        d=(-1, ["......cccccccc......",
                ".....cwcccccccC.....",
                ".....ccccccccCC.....",
                ".....rrrrrrrrrr.....",
                "..ccccccccccccccCC..",
                ".cCcCcCcCcCcCcCcCCm.",
                "..mmmm........mmmm.."]),
        l=(-1, [".....cccccccc.......",
                "....cwcccccccC......",
                "....ccccccccCC......",
                "....rrrrrrrrrr......",
                ".cccccccccccccccC...",
                "cCcCcCcCcCcCcCcCCm..",
                ".mmmm........mmm...."])),
    "daisies": dict(
        d=(2, ["....ww...ww...ww....",
               "...wYYwgwYYwgwYYw...",
               "...DwwDeDwwDeDwwD...",
               "....e..D....D..e...."]),
        l=(2, ["...ww...ww...ww.....",
               "..wYYwgwYYwgwYYw....",
               "..DwwDeDwwDeDwwD....",
               "...e..D....D..e....."])),
    "feather": dict(
        d=(-5, ["...............h....",
                "..............hcH...",
                ".............hcHC...",
                ".............hcHC...",
                "............hcHC....",
                "............hcC.....",
                "............cN......",
                "............N.......",
                "...nnnnnnnnnnnnnn...",
                "...NNNNNNNNNNNNNN..."]),
        u=(-5, ["....h...............",
                "...Hch..............",
                "...CHch.............",
                "...CHch.............",
                "....CHch............",
                ".....Cch............",
                "......Nc............",
                ".......N............",
                "...nnnnnnnnnnnnnn...",
                "...NNNNNNNNNNNNNN..."]),
        l=(-5, ["...............h....",
                "..............hcH...",
                ".............hcHC...",
                "............hcHC....",
                "...........hcHC.....",
                "...........hcC......",
                "...........cN.......",
                "...........N........",
                "..nnnnnnnnnnnnnnn...",
                "..NNNNNNNNNNNNNNN..."])),
    "propeller": dict(
        d=(-2, [".....rrrr..bbbb.....",
                ".........xx.........",
                ".......rrYYbb.......",
                "......rrrYYbbb......",
                ".....rrrrYYbbbb.....",
                "....rrrrrYYbbbbb....",
                "....gggggggggggg...."]),
        l=(-2, ["....rrrr..bbbb......",
                "........xx..........",
                "......YYbbbg........",
                ".....rYYbbbgg.......",
                "....rrYYbbbbgg......",
                "...rrrYYbbbbggg.....",
                "...gggggggggggg....."]),
        spin=((0, "d", "........rrbb........"), (0, "l", ".......rrbb........."))),
    "captain": dict(
        d=(-1, [".....wwwwwwwwww.....",
                "....wwwwwwwwwwww....",
                "....wwwwwYYwwwwW....",
                "....BBBBBYYBBBBB....",
                "....kkkkkkkkkkkk....",
                ".....KKKKKKKKKK....."]),
        u=(-1, [".....wwwwwwwwww.....",
                "....wwwwwwwwwwww....",
                "....WwwwwwwwwwwW....",
                "....BBBBBBBBBBBB....",
                "....kkkkkkkkkkkk...."]),
        l=(-1, [".....wwwwwwwww......",
                "....wwwwwwwwwww.....",
                "...wYwwwwwwwwwW.....",
                "...BYBBBBBBBBBB.....",
                ".KKkkkkkkkkkkkk.....",
                ".KKKKK.............."])),
    "tricorn": dict(
        d=(-2, [".......kkkkkk.......",
                "..kk..kKkkkkkk..kk..",
                "..kkkkkKkkkkkkkkkk..",
                "...YkkkkkkkkkkkkY...",
                "....YYkkkkkkkkYY....",
                "......YYYYYYYY......"]),
        l=(-2, [".......kkkkk........",
                "......kKkkkkk....kk.",
                ".kkk.kKkkkkkkkkkkkk.",
                "..YkkkkkkkkkkkkkkY..",
                "...YYkkkkkkkkkYYY...",
                ".....YYYYYYYYY......"])),
    "candlehelm": dict(
        d=(-6, [".........L..........",
                ".........f..........",
                ".........hh.........",
                ".........hh.........",
                ".........hH.........",
                "......ssssssss......",
                ".....sSSsssssss.....",
                "....sSSsssssssss....",
                "....sSssssssssss....",
                "...KKKKKKKKKKKKKK...",
                "...kkkkkkkkkkkkkk..."]),
        l=(-6, ["........L...........",
                "........f...........",
                "........hh..........",
                "........hh..........",
                "........hH..........",
                ".....ssssssss.......",
                "....sSSsssssss......",
                "...sSSsssssssss.....",
                "...sSssssssssss.....",
                "..KKKKKKKKKKKKKK....",
                "..kkkkkkkkkkkkkk...."]),
        spin=((0, "d", "..........L........."), (0, "l", ".........L.........."))),
    "bowler": dict(
        d=(-3, [".......kkkkkk.......",
                "......kKKkkkkk......",
                ".....kKKkkkkkkk.....",
                ".....kKkkkkkkkk.....",
                ".....VVVVVVVVVV.....",
                "..k.kkkkkkkkkkkk.k..",
                "..kkkkkkkkkkkkkkkk.."]),
        l=(-3, ["......kkkkkk........",
                ".....kKKkkkkk.......",
                "....kKKkkkkkkk......",
                "....kKkkkkkkkk......",
                "....VVVVVVVVVV......",
                ".k.kkkkkkkkkkkk.k...",
                ".kkkkkkkkkkkkkkkk..."])),
    "jester": dict(
        d=(-5, [".YY..............YY.",
                ".YY..............YY.",
                "..rr............gg..",
                "..rrrr........gggg..",
                "...rrrrr....ggggg...",
                "....rrrrrrgggggg....",
                "....rrrrrrgggggg....",
                "....rrrrrrgggggg....",
                "....YgYgYgrYrYrY...."]),
        l=(-5, [".YY............YY...",
                ".YY............YY...",
                "..gg..........rr....",
                "..gggg......rrrr....",
                "...ggggg..rrrrr.....",
                "...gggggrrrrrrr.....",
                "...gggggrrrrrrr.....",
                "...gggggrrrrrrr.....",
                "...YrYrYgYgYgYg....."])),
    "wizard": dict(
        d=(-10, ["..............vv....",
                 "............vvvu....",
                 "...........vvvu.....",
                 "..........vvvu......",
                 ".........vVvvu......",
                 ".........vVvvu......",
                 "........vVvvLvu.....",
                 "........vVvvvvu.....",
                 ".......vVLvvvvvu....",
                 ".......vVvvvvvvu....",
                 "......vVvvvvLvvvu...",
                 "......YYYYYYYYYY....",
                 "...vvvvvvvvvvvvvv...",
                 ".vVVVVVVVVVVVVVVVVu.",
                 "..uuuu........uuuu.."]),
        l=(-10, ["..............vv....",
                 "............vvvu....",
                 "...........vvvu.....",
                 "..........vvvu......",
                 "........vVvvu.......",
                 "........vVvvu.......",
                 ".......vVvvLvu......",
                 ".......vVvvvvu......",
                 "......vVLvvvvvu.....",
                 "......vVvvvvvvu.....",
                 ".....vVvvvvLvvvu....",
                 ".....YYYYYYYYYY.....",
                 "..vvvvvvvvvvvvvv....",
                 "vVVVVVVVVVVVVVVVVu..",
                 ".uuuu........uuuu..."])),
    "lamplighter": dict(
        d=(-7, [".........NN.........",
                "........nLLn........",
                "........LffL........",
                "........LffL........",
                "........nLLn........",
                ".........NN.........",
                "......tttttttt......",
                "....ttttttttttttt...",
                "...tttttttttttttt...",
                "....TTTTTTTTTTTT....",
                ".....KKKKKKKKKK....."]),
        u=(-7, [".........NN.........",
                "........nLLn........",
                "........LffL........",
                "........LffL........",
                "........nLLn........",
                ".........NN.........",
                "......tttttttt......",
                "....ttttttttttttt...",
                "...tttttttttttttt...",
                "....TTTTTTTTTTTT...."]),
        l=(-7, ["........NN..........",
                ".......nLLn.........",
                ".......LffL.........",
                ".......LffL.........",
                ".......nLLn.........",
                "........NN..........",
                ".....tttttttt.......",
                "...ttttttttttttt....",
                "..tttttttttttttt....",
                "...TTTTTTTTTTTT.....",
                ".KKKKK.............."]),
        spin=((2, "d", "........lLLl........"), (2, "u", "........lLLl........"), (2, "l", ".......lLLl........."))),
    "pumpkin": dict(
        d=(-2, [".........GG.........",
                "........GG..........",
                "......oOOooOOo......",
                "....ooOOOooOOOoo....",
                "...ooOOoOOOOoOOoo...",
                "...oOOOoOOOOoOOOd...",
                "..ooOOOoOOOOoOOOod..",
                "..oOOLOoOOOOoOLOOd..",
                "..oOLLLoOOOOoLLLOd..",
                "..oOOOOoOLLOoOOOOd..",
                "..oOLOOoOOOOoOOLOd..",
                "..ooLLLOLOOLOLLLod..",
                "...oOLLLLLLLLLLOd...",
                "...doOOLLOLLOOOod...",
                "....ddooooooooddd..."]),
        u=(-2, [".........GG.........",
                "..........GG........",
                "......oOOooOOo......",
                "....ooOOOooOOOoo....",
                "...ooOOoOOOOoOOoo...",
                "...oOOOoOOOOoOOOd...",
                "..ooOOOoOOOOoOOOod..",
                "..oOOOOoOOOOoOOOOd..",
                "..oOOOOoOOOOoOOOOd..",
                "..oOOOOoOOOOoOOOOd..",
                "..oOOOOoOOOOoOOOOd..",
                "..ooOOOoOOOOoOOOod..",
                "...oOOOoOOOOoOOOd...",
                "...doOOoOOOOoOOod...",
                "....ddooooooooddd..."]),
        l=(-2, ["........GG..........",
                ".......GG...........",
                ".....oOOooOOo.......",
                "...ooOOOooOOOoo.....",
                "..ooOOoOOOOoOOoo....",
                "..oOOOoOOOOoOOOd....",
                ".ooOOOoOOOOoOOOod...",
                ".oLOOOLOOOOoOOOOd...",
                ".LLOOLLLOOOoOOOOd...",
                ".oOOLOoOOOOoOOOOd...",
                ".LOOOOoLOOOoOOOOd...",
                ".oLLOLLLOOOoOOOod...",
                "..oLLLLOOOOoOOOd....",
                "..doOOoOOOOoOOod....",
                "...ddoooooooddd....."])),
    "snowcap": dict(
        d=(-5, ["........wwww........",
                ".......wwwwww.......",
                ".......wwwwwW.......",
                "........wwWW........",
                "......bbbbbbbb......",
                ".....bbbbbbbbbb.....",
                "....bbwbbbbbwbbb....",
                "....bwwwbbbwwwbB....",
                "....bbwbbbbbwbbB....",
                "...wwwwwwwwwwwwww...",
                "...wWwWwWwWwWwWwW...",
                "...bb..........bb...",
                "...bb..........bb...",
                "...b............b...",
                "...w............w..."]),
        u=(-5, ["........wwww........",
                ".......wwwwww.......",
                ".......wwwwwW.......",
                "........wwWW........",
                "......bbbbbbbb......",
                ".....bbbbbbbbbb.....",
                "....bbwbbbbbwbbb....",
                "....bwwwbbbwwwbB....",
                "....bbwbbbbbwbbB....",
                "...wwwwwwwwwwwwww...",
                "...wWwWwWwWwWwWwW..."]),
        l=(-5, [".......wwww.........",
                "......wwwwww........",
                "......wwwwwW........",
                ".......wwWW.........",
                ".....bbbbbbbb.......",
                "....bbbbbbbbbb......",
                "...bbwbbbbbwbbb.....",
                "...bwwwbbbwwwbB.....",
                "...bbwbbbbbwbbB.....",
                "..wwwwwwwwwwwwww....",
                "..wWwWwWwWwWwWwW....",
                "........bbbb........",
                "........bbbb........",
                ".........bb.........",
                ".........ww........."])),
    "partyhat": dict(
        d=(-8, [".........LL.........",
                "........LffL........",
                ".........LL.........",
                ".........pp.........",
                "........ptpp........",
                "........pppt........",
                ".......pppppp.......",
                ".......tppYpp.......",
                "......pppppptp......",
                "......pYpptppp......",
                ".....pppppppppY.....",
                ".....qqqqqqqqqq....."]),
        l=(-8, ["..........LL........",
                ".........LffL.......",
                "..........LL........",
                ".........pp.........",
                "........ptpp........",
                "........pppt........",
                ".......pppppp.......",
                "......tppYppp.......",
                "......ppppptp.......",
                ".....pYpptppp.......",
                "....pppppppppY......",
                "....qqqqqqqqqq......"])),
    "zooears": dict(
        d=(-4, ["....nnn......nnn....",
                "...nnnnn....nnnnn...",
                "...nnqqn....nqqnn...",
                "...nnqqn....nqqnn...",
                "....nnn......nnn....",
                "....rrr......rrr....",
                "....rrrrrrrrrrrr....",
                "...rrr........rrr..."]),
        u=(-4, ["....nnn......nnn....",
                "...nnnnn....nnnnn...",
                "...nnnnn....nnnnn...",
                "...nnnnn....nnnnn...",
                "....nnn......nnn....",
                "....rrr......rrr....",
                "....rrrrrrrrrrrr....",
                "...rrr........rrr..."]),
        l=(-4, ["......nnn..nn.......",
                ".....nnnnnnnnn......",
                ".....nqqnnNnnn......",
                ".....nqqnnNnnn......",
                "......nnn..nn.......",
                "......rrr..rr.......",
                "......rrrrrrr.......",
                "........rrr.........",
                "........rrr.........",
                "........rr.........."])),
}

ORDER = ["crown", "strawhat", "daisies", "feather", "propeller", "captain", "tricorn", "candlehelm", "bowler", "jester",
         "wizard", "lamplighter", "pumpkin", "snowcap", "partyhat", "zooears"]


def worn(hid, d, frame=0):
    """One hat on a 26x36 canvas laid over the hero's frame."""
    hat = HATS[hid]
    if d == "r":
        # mirrored round the middle of the hero's frame, the way the hero itself is
        left = worn(hid, "l", frame)
        out = Pix(W, H)
        for y in range(H):
            for x in range(W):
                c = left.p[x, y]
                if c[3]:
                    out.set(2 * OX + 15 - x, y, c)
        return out
    start, rows = hat.get(d) or hat["d"]
    rows = list(rows)
    if frame == 1:
        for i, view, row in hat.get("spin", ()):
            if view == d or view == "d" and d == "u" and "u" not in hat:
                rows[i] = row
    p = Pix(W, H)
    for y, row in enumerate(rows):
        assert len(row) == 20, (hid, d, y, len(row))
        for x, ch in enumerate(row):
            if ch != ".":
                p.set(OX - 2 + x, OY + start + y, C[ch])
    p.outline(INK)
    return p


def icon(hid):
    """The hat on its own, centred in 24x24."""
    p = worn(hid, "d")
    box = p.img.getbbox()
    out = Pix(24, 24)
    cut = p.img.crop(box)
    out.paste(cut, (24 - cut.size[0]) // 2, (24 - cut.size[1]) // 2)
    return out


def build(sprites):
    for hid in ORDER:
        for d in ("d", "u", "l", "r"):
            for f in (0, 1):
                sprites["hat.%s.%s%d" % (hid, d, f)] = trim(worn(hid, d, f).img, ANCHOR[0], ANCHOR[1])
        sprites["hat.%s.icon" % hid] = (icon(hid).img, 0, 0)
        sprites["hat.%s.big" % hid] = (faces.stall_hat(hid).img, 0, 0)


def preview(path):
    from PIL import Image
    import hero
    tints = dict(hero.DEFAULT_TINT, skin=rgba("f2c9a5"), hair=rgba("8a4f2d"), cloak=rgba("3b7fbf"))
    fr = hero.frames()

    def dressed(name, hid, d, bob):
        cell = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        for layer in ("skin", "cloak", "hair") + hero.BODY_GROUP:
            img = fr[name][layer].img.copy()
            t = tints.get(layer)
            if t:
                px_ = img.load()
                for y in range(24):
                    for x in range(16):
                        c = px_[x, y]
                        if c[3]:
                            px_[x, y] = (c[0] * t[0] // 255, c[1] * t[1] // 255, c[2] * t[2] // 255, c[3])
            cell.alpha_composite(img, (OX, OY))
        hat = worn(hid, d).img
        cell.alpha_composite(hat, (0, bob) if bob >= 0 else (0, 0))
        return cell

    cols = 8
    sheet = Image.new("RGBA", (cols * 4 * 20, 2 * 40), (86, 130, 84, 255))
    sheet = Image.new("RGBA", (4 * 4 * 27, 4 * 38), (86, 130, 84, 255))
    for i, hid in enumerate(ORDER):
        for j, (d, name) in enumerate((("d", "idled0"), ("l", "idlel0"), ("r", "idler0"), ("u", "idleu0"))):
            x = ((i % 4) * 4 + j) * 27
            y = (i // 4) * 38
            sheet.alpha_composite(dressed(name, hid, d, 0), (x, y + 1))
    sheet = sheet.resize((sheet.size[0] * 3, sheet.size[1] * 3), Image.NEAREST)
    sheet.save(path)


def preview_big(path):
    from PIL import Image
    lay = faces.hero_layers()
    tint = dict(skin=rgba("f2c9a5"), hair=rgba("8a4f2d"), cloak=rgba("3b7fbf"), scarf=P.LANTERN[3], eyes=rgba("231a33"))
    face = Image.new("RGBA", (CARD, CARD), rgba("3a2e56"))
    for k in ("cloak", "skin", "hair", "scarf", "eyes", "line"):
        img = lay[k].img.copy()
        t = tint.get(k)
        if t:
            px_ = img.load()
            for y in range(40):
                for x in range(40):
                    c = px_[x, y]
                    if c[3]:
                        px_[x, y] = (c[0] * t[0] // 255, c[1] * t[1] // 255, c[2] * t[2] // 255, c[3])
        face.alpha_composite(img, (2, 2))
    sheet = Image.new("RGBA", (8 * 48, 2 * 48), (40, 30, 60, 255))
    for i, hid in enumerate(ORDER):
        card = face.copy()
        card.alpha_composite(faces.stall_hat(hid).img)
        sheet.alpha_composite(card, ((i % 8) * 48 + 2, (i // 8) * 48 + 2))
    sheet = sheet.resize((sheet.size[0] * 3, sheet.size[1] * 3), Image.NEAREST)
    sheet.save(path)


if __name__ == "__main__":
    preview("/tmp/hats_preview.png")
    preview_big("/tmp/hats_big.png")
