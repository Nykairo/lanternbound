"""The colours of the ground. The game paints the ground itself while it loads a map (see
GroundPainter.java); this only hands it the same colours the sprites are drawn with.
"""
import palette as P
from px import rgba


def ramp(*hexes):
    return [rgba(h) for h in hexes]


# base ramps per terrain (dark to light)
RAMPS = {
    "grass": P.GRASS[1:],
    "dirt": P.EARTH[1:],
    "path": ramp("8a6a48", "a8835a", "c49f70", "dcbd8c", "efd9ac"),
    "cobble": P.STONE[1:],
    "sand": P.SAND,
    "farmland": ramp("3a2420", "52322a", "6c4434", "865840"),
    "planks": P.WOOD,
    "stone": P.STONE[1:],
    "moss": P.MOSS,
    "mud": ramp("2e2420", "45352c", "5c4838", "786048"),
    "snow": ramp("9fb4d0", "c2d4e8", "dce8f4", "f0f6fc", "ffffff"),
    "ice": P.ICE,
    "crystal": P.CRYSTAL,
    "bone": P.BONE,
    "endstone": ramp("9c9264", "bdb27c", "d8cd94", "ece2aa", "f8f2cc"),
    "ash": ramp("1e1a20", "2e282e", "423a40", "5a5056", "766a6e"),
    "rift": ramp("2a1c44", "3e2a62", "583c80", "6c5ca0", "8a86c4"),
    "carpet": P.RED,
    "water": P.WATER,
    "deep": ramp("0c1630", "122042", "18305a", "1e4472", "2c6090"),
    "lava": ramp("6a1410", "a32514", "d9481a", "f5862a", "ffc25a", "fff0a0"),
}

# tile set flavours: (terrain, set) -> ramp override
SET_RAMPS = {
    # water that nobody has looked at for a thousand years
    ("water", "grey"): ramp("5c5a68", "6e6c7a", "82808e", "9896a4", "b4b2be", "d6d4de"),
    ("deep", "grey"): ramp("504e5c", "605e6c", "72707e", "868492", "9e9caa"),
    ("grass", "wickby"): ramp("33502a", "476c30", "64903c", "8eb24c", "bcd06a"),
    ("path", "wickby"): ramp("8c6a32", "ae8842", "ceac5e", "e8cc84", "faeab8"),
    ("sand", "wickby"): ramp("a88650", "c8a868", "e2c888", "f4e2ac", "fdf4d4"),
    ("grass", "town"): ramp("1f4636", "2d5c3e", "3e7546", "568c4c", "79a85a"),
    ("grass", "forest"): ramp("16352c", "1f4a34", "2b603b", "3e7a42", "5c9a4c"),
    ("grass", "lune"): ramp("14283c", "1c3a4c", "26505c", "34686a", "4c8a7c"),
    ("moss", "lune"): ramp("18263a", "22364a", "2e4a58", "3e6268", "568278"),
    ("grass", "swamp"): ramp("26331e", "354526", "48592e", "5e6e38", "7a8646"),
    ("grass", "rift"): ramp("1c2c44", "24405a", "305a70", "467a86", "6aa09c"),
    ("dirt", "silk"): ramp("3a3444", "4e4858", "665e70", "807888", "a098a6"),
    ("stone", "mine"): ramp("3a2c2a", "523e38", "6c5448", "886a58", "a8886c"),
    ("stone", "cinder"): ramp("1c1618", "2a2226", "3a3034", "4c4044", "625458"),
    ("stone", "crypt"): ramp("262838", "34384a", "464c5e", "5c6274", "7a8090"),
    ("stone", "still"): ramp("8a7650", "a89060", "c8ae78", "e2cc94", "f6e8bc"),
    ("cobble", "still"): ramp("8a6a38", "a8844a", "c8a25c", "e2c070", "f6dc94"),
    ("carpet", "still"): ramp("6b4612", "a06d1a", "d19b2c", "f2cb52", "fff0a3"),
    ("stone", "void"): ramp("2a2040", "3a2c54", "4c3c6a", "62507e", "7c6a96"),
    ("stone", "crystal"): ramp("1e2450", "2a3466", "38467e", "4c5c96", "6676b0"),
    # --- the Night Road: every hour its own ground ---
    ("stone", "stair"): ramp("2a2440", "3a3456", "4c4670", "625c8a", "7e78a6"),
    ("cobble", "stair"): ramp("3a2a3a", "523a4e", "6c4e64", "88647a", "a87e94"),
    ("grass", "table"): ramp("1e2e2a", "283e34", "34503c", "466646", "5e8050"),
    ("path", "table"): ramp("8a7a6a", "a8967e", "c4b296", "dccaa8", "f0e2c4"),
    ("planks", "table"): ramp("3a2418", "52321e", "6c4426", "88582e", "a6703a"),
    ("sand", "book"): ramp("a89a7a", "c4b48e", "dccca4", "ece0bc", "f8f0d8"),
    ("path", "book"): ramp("5a5248", "746a5e", "8e8476", "aaa090", "c4bcaa"),
    ("planks", "book"): ramp("4a3a2e", "64503e", "7e6650", "9a7e64", "b8987a"),
    ("sand", "dream"): ramp("a88aa0", "c4a4b8", "dcc0d0", "eed8e4", "fcf0f6"),
    ("moss", "owl"): ramp("14222a", "1c3036", "26403e", "34544a", "4a6c58"),
    ("grass", "owl"): ramp("16282c", "1e3836", "2a4a3e", "3a5e48", "527a56"),
    ("path", "owl"): ramp("3a3430", "4e4640", "665c52", "807464", "9c8e78"),
    ("cobble", "market"): ramp("2a2238", "3a3050", "4c4068", "625488", "7c6ca6"),
    ("stone", "gulf"): ramp("1c1734", "302850", "443a70", "5e5290", "8074b4"),
    ("mud", "belly"): ramp("3a1a22", "52242e", "6c303a", "883e48", "a8505a"),
    ("grass", "belly"): ramp("3a2a1e", "4e3a26", "665030", "80683c", "9c824c"),
    ("path", "belly"): ramp("5a2a30", "74363e", "8e4650", "a85a62", "c47478"),
    ("stone", "mill"): ramp("5a5450", "746c66", "8e8680", "aaa29a", "c8c0b8"),
    ("planks", "mill"): ramp("4a2e1a", "664024", "80542e", "9c6a3a", "b88448"),
    ("path", "mill"): ramp("6a625a", "847a70", "a09488", "bcb0a2", "d8ccbe"),
    ("dirt", "worry"): ramp("2a2630", "3a3442", "4c4656", "625a6c", "7c7486"),
    ("grass", "worry"): ramp("2a2e2a", "363c34", "464e42", "586252", "6e7a66"),
    ("path", "worry"): ramp("3e3a44", "524c58", "686070", "807888", "9a92a2"),
    ("snow", "rime"): ramp("4a5a7a", "6a7e9e", "94a8c4", "c4d4e8", "eef4fc"),
    ("ice", "rime"): ramp("3a6a98", "5a8ab8", "8ab4dc", "bcdcf4", "eaf6ff"),
    ("path", "rime"): ramp("5a6a80", "74869e", "92a4ba", "b2c2d4", "d4e0ec"),
    ("stone", "rime"): ramp("4a5868", "627284", "7e8ea0", "9eaebe", "c2ced8"),
    ("grass", "choir"): ramp("1c2c3a", "24384a", "30485a", "40606e", "58808a"),
    ("stone", "choir"): ramp("5a5a6a", "74748a", "8e8ea6", "aaaac0", "c8c8da"),
    ("path", "choir"): ramp("6a6474", "847e8e", "a09aa8", "bcb6c4", "d8d2de"),
    ("endstone", "dawn"): ramp("6a3a4a", "8a4e5e", "aa6a76", "c88a90", "e8b0b0"),
    ("stone", "dawn"): ramp("5a4a5a", "76607a", "947a96", "b298b2", "d0b8ce"),
    ("path", "dawn"): ramp("8a6a38", "a8844a", "c8a25c", "e2c070", "f6dc94"),
    # --- places whose loose earth and trodden paths take on the colour around them ---
    ("dirt", "mine"): ramp("3a2a24", "54402f", "6e543e", "886a50", "a4866a"),
    ("path", "mine"): ramp("6a5644", "846c56", "9e846a", "b69c80", "ceb698"),
    ("dirt", "lune"): ramp("1c1e30", "2a2c42", "3a3c54", "4e5068", "666880"),
    ("mud", "lune"): ramp("161c2a", "202a38", "2c3a48", "3e4e5c"),
    ("path", "lune"): ramp("5a6478", "727e92", "8c98aa", "a6b2c0", "c4ced8"),
    ("dirt", "choir"): ramp("2e2e3a", "444452", "5c5c6c", "767688", "9292a4"),
    ("dirt", "rift"): ramp("241838", "35244e", "4a3668", "624c82", "7c689c"),
    ("path", "rift"): ramp("5a4a6c", "74628a", "8e7ca4", "a898bc", "c4b6d2"),
    ("dirt", "owl"): ramp("1c1a1a", "2c2826", "3e3832", "524a42", "6a6054"),
    ("dirt", "swamp"): ramp("241c18", "36291f", "4a3a2a", "5e4c38", "766248"),
    ("path", "swamp"): ramp("6a5c44", "84745a", "9e8c6e", "b4a384", "cabb9c"),
    ("dirt", "belly"): ramp("2a1016", "421a22", "5a2630", "743640", "8e4a52"),
    ("path", "crystal"): ramp("6a7298", "828cb0", "9aa6c6", "b4c0da", "d0dae8"),
    ("path", "snow"): ramp("7e7468", "988c7e", "b2a696", "c8beb0", "ded6ca"),
    ("path", "silk"): ramp("6a6070", "847a88", "9e94a0", "b6aeb8", "cec8d0"),
    ("grass", "silk"): ramp("2e3a3a", "3e4e4c", "52645e", "6a7c72", "86988a"),
    ("moss", "silk"): ramp("30302e", "44443e", "5a5a50", "727262", "8e8e78"),
    ("path", "cinder"): ramp("544846", "6c5e5a", "867672", "a0908a", "bcaca4"),
    # indoors, at Hearth House
    ("planks", "home"): ramp("54321e", "7a4a2a", "94603a", "ab744a", "c28c5c"),
}

# water with a colour of its own
SET_WATER = {
    ("water", "swamp"): ramp("16262a", "1e3a3c", "285050", "387068", "58988a", "a4d4c0"),
    ("deep", "swamp"): ramp("0c181c", "122428", "1a3436", "264846", "365e5a"),
    ("water", "lune"): ramp("101c3a", "182c54", "224270", "326092", "5a90ba", "b4e0f0"),
    ("water", "book"): ramp("0c0a1e", "16143a", "22205a", "34327c", "4e4ca0", "8a88d0"),
    ("water", "dream"): ramp("2a1e4a", "3a2c66", "4c3c84", "6a58a8", "9a88d0", "d8c8f8"),
    ("deep", "dream"): ramp("1a1236", "241a4a", "30245e", "403274", "58489a", "9a88d0"),
    ("water", "belly"): ramp("1e3a12", "2a5418", "3a701e", "4e8c26", "70b03a", "b8f070"),
    ("water", "mill"): ramp("1a2a3a", "22384e", "2c4a64", "3a5e7c", "52789a", "9ab8d0"),
}

WALLS = {
    "cliff": P.EARTH,
    "rockwall": P.STONE,
    "hedge": P.LEAF,
}

SET_WALLS = {
    ("rockwall", "mine"): ramp("2a201e", "3e302a", "564236", "705844", "8c7056"),
    ("rockwall", "cinder"): ramp("140e10", "221a1c", "322628", "463438", "5a464a"),
    ("rockwall", "crystal"): ramp("161a3c", "20285a", "2c3874", "3c4c90", "5466ac"),
    ("rockwall", "crypt"): ramp("1a1c28", "262a3a", "343a4c", "464e62", "5e667a"),
    ("rockwall", "silk"): ramp("2a2632", "3a3444", "4c4658", "625a6e", "7c7488"),
    ("rockwall", "still"): ramp("6a5636", "86704a", "a48c5e", "c2aa78", "dcc894"),
    ("hedge", "snow"): ramp("2c4a5a", "3c6070", "52788a", "c8dcec", "f2f8ff"),
    ("hedge", "lune"): ramp("102030", "182e40", "223e50", "2e5262", "426a76"),
    ("hedge", "rift"): ramp("1c1838", "2a2650", "3a366a", "4e4c86", "6a68a4"),
    # the Night Road
    ("rockwall", "stair"): ramp("1a1628", "26203a", "342c4e", "463c66", "5c5080"),
    ("hedge", "table"): ramp("1a2a24", "22382e", "2c4838", "3a5a44", "4e7052"),
    ("hedge", "book"): ramp("2a3a2a", "3a4e38", "4e6648", "668058", "82a06c"),
    ("hedge", "dream"): ramp("2a2048", "3a2e60", "4c3e7a", "62549a", "7e70b8"),
    ("hedge", "owl"): ramp("0e1a1c", "162628", "20343a", "2c464a", "3e5e5e"),
    ("rockwall", "market"): ramp("1e1828", "2a2238", "382e4a", "4a3e60", "5e5078"),
    ("rockwall", "gulf"): ramp("0e0c18", "1a162a", "28223e", "3a3256", "504672"),
    ("rockwall", "belly"): ramp("2a0e14", "3e1620", "561e2a", "702836", "8e3644"),
    ("rockwall", "mill"): ramp("3a1410", "5a2218", "7a3222", "9a4430", "b85a40"),
    ("hedge", "worry"): ramp("1a1620", "26202e", "342c3e", "443a50", "584c66"),
    ("hedge", "rime"): ramp("2c4a5a", "3c6070", "52788a", "c8dcec", "f2f8ff"),
    ("rockwall", "choir"): ramp("2e2e3a", "40404e", "545466", "6c6c80", "88889c"),
    ("rockwall", "dawn"): ramp("3a2232", "502e44", "683c58", "824c6e", "a06488"),
    ("rockwall", "home"): ramp("1e1218", "2a1a1c", "3b2422", "4e302a", "643f34"),
}


def write(path):
    """One line for every ramp: what it is for, the tile set it belongs to (- for all), the colours."""
    lines = ["# Ground colours, dark to light. Written by tools/art/build.py from tools/art/ground.py."]
    for table in (RAMPS, WALLS):
        for name, colours in table.items():
            lines.append("ramp %s - %s" % (name, _hexes(colours)))
    for table in (SET_RAMPS, SET_WATER, SET_WALLS):
        for (name, tileset), colours in table.items():
            lines.append("ramp %s %s %s" % (name, tileset, _hexes(colours)))
    with open(path, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


def _hexes(colours):
    return " ".join("%02x%02x%02x" % tuple(c[:3]) for c in colours)
