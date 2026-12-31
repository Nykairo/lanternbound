"""Hats from the stall in Lanternvale, drawn to sit on the hero's head.

  hat.<id>.<d|u|l|r><0|1>   worn; two frames so a propeller can spin and a candle can flicker
  hat.<id>.icon             24x24, for the stall and the hat stand
  hat.<id>.big              worn on the 40x40 talking portrait; that one is sculpted in faces.py

The drawings are the same ones everybody else wears, in figure.py.
"""

import faces
import figure as F
import hero
from px import Pix, rgba, trim

ORDER = ["crown", "strawhat", "daisies", "feather", "propeller", "captain", "tricorn", "candlehelm", "bowler", "jester",
         "wizard", "lamplighter", "pumpkin", "snowcap", "partyhat", "zooears"]
CARD = 44


def worn(hid, d, frame=0):
    """One hat where it sits on the hero, on a sheet as big as the hero's."""
    tones, art = F.HATS[hid]
    if frame and hid in F.SPUN:
        art = F.SPUN[hid]
    x, y, rows = art["l" if d == "r" else d]
    b = F.Board()
    b.put(rows, x, y, tones)
    p = b.pix(tones)
    return hero.mirrored(p) if d == "r" else p


def icon(hid):
    """The hat on its own, centred in 24x24."""
    img = worn(hid, "d").img
    cut = img.crop(img.getbbox())
    out = Pix(24, 24)
    out.paste(cut, (24 - cut.size[0]) // 2, (24 - cut.size[1]) // 2)
    return out


def build(sprites):
    for hid in ORDER:
        for d in ("d", "u", "l", "r"):
            for f in (0, 1):
                sprites["hat.%s.%s%d" % (hid, d, f)] = trim(worn(hid, d, f).img, *hero.FEET)
        sprites["hat.%s.icon" % hid] = (icon(hid).img, 0, 0)
        sprites["hat.%s.big" % hid] = (faces.stall_hat(hid).img, 0, 0)


def preview(path):
    from PIL import Image
    fr = hero.frames()
    wide, high = F.PIC_W + 2, F.PIC_H + 2
    sheet = Image.new("RGBA", (4 * 4 * wide, 4 * high), (96, 150, 84, 255))
    for i, hid in enumerate(ORDER):
        for j, d in enumerate("dlru"):
            cell = hero.tinted(fr["idle%s0" % d])
            cell.alpha_composite(worn(hid, d).img)
            sheet.alpha_composite(cell, (((i % 4) * 4 + j) * wide, (i // 4) * high))
    sheet = sheet.resize((sheet.size[0] * 4, sheet.size[1] * 4), Image.NEAREST)
    sheet.convert("RGB").save(path)


def preview_big(path):
    from PIL import Image
    lay = faces.hero_layers()
    tint = dict(hero.LOOK)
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
