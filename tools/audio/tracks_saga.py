"""Music for the long stories. Wickby has one tune in two states: in the first half of it is missing, in the
second somebody remembers how it goes. Ama's letters are built on the last verse of the Long Wedding, the same
notes the anvils play.
"""
from music import Track

WICKBY_CHORDS_A = ["1", "4", "1", "5", "6", "4", "5", "1"]
WICKBY_A = ("5 - 3 1 - 3 | 4 - 6 5 - . | 3 - 5 1' - 7 | 5 - - - - . | "
            "6 - 1' 6 - 5 | 4 - 6 4 - 2 | 3 - 2 7, - 2 | 1 - - - - .")
WICKBY_CHORDS_B = ["4", "1", "2", "5", "4", "3", "5", "1"]
WICKBY_B = ("6 - 5 6 - 1' | 1' - 7 5 - . | 4 - 6 2' - 1' | 7 - - 5 - . | "
            "6 - 1' 3' - 2' | 1' - 7 5 - 3 | 4 - 3 2 - 7, | 1 - - - - .")
# the same, with the holes in it
WICKBY_A_LOST = ("5 - 3 . . . | 4 - . . . . | 3 - 5 . . . | . . . . . . | "
                 "6 - 1' . . . | 4 - 6 . . . | 3 - 2 . . . | . . . . . .")
WICKBY_B_LOST = ("6 - 5 . . . | . . . . . . | 4 - 6 . . . | 7 - . . . . | "
                 "6 - 1' . . . | . . . . . . | 4 - 3 . . . | . . . . . .")

SAGA_TRACKS = [
    # the goose gets away: an oompah that is always about to fall over its own feet
    Track("goose", 168, 55, "major",
          (["1", "1", "5", "1", "4", "1", "5", "1"],
           "1' - 5 5 6 5 3 - | 1 3 5 1' 7 - 5 - | 2' - 7 7 1' 7 5 - | 1' 5 3 5 1' - . . | "
           "6 - 4 4 5 4 6 - | 5 3 1 3 5 - 1' - | 7 2' 7 5 6 5 4 2 | 1 - 5, - 1 - . ."),
          (["6", "3", "4", "1", "2", "5", "1", "5"],
           "3' - 1' - 6 1' 3' - | 2' - 7 - 5 - - - | 1' - 6 - 4 6 1' - | 5 6 5 3 1 - - - | "
           "2 3 4 6 2' - 1' - | 7 - 5 6 7 - 2' - | 1' - . 1' 7 b7 6 b6 | 5 - 5 - 5 - - -"),
          lead="clarinet", lead2="reed", pad="pad", arp=". 0+1+2 . 0+1+2 . 0+1+2 . 0+1+2", arp_voice="pizz",
          bass="R - 5 - R - 5 -", bass_voice="pluckbass",
          drums={"kick": "x...x...", "wood": "..x...x.", "brush": "..x...x.", "fill": {"wood": "x.x.xxxx"}},
          intro_bars=2, room=0.9, wet=0.12, loud=1.0, final_note="1"),

    # what the letters sound like when nobody is reading them aloud
    Track("letters", 66, 57, "minor",
          (["1", "6", "4", "1", "3", "7", "6", "5"],
           "5, 1 3 | 1 5 3 | 1 5, - | 1 - - | 3 5 7 | 5 - 4 | 3 - 1 | 2 - -"),
          (["6", "7", "1", "4", "6", "5M", "1", "1"],
           "6 - 1' | 7 - 5 | 3 5 1' | 6 - - | 3' 1' 6 | #7 - 5 | 5 3 1 | 5, - -"),
          beats=3, sub=1, lead="piano", lead2="fiddle", pad="strings", arp="0 1 2 3 2 1", arp_voice="harp",
          bass="R - -", bass_sub=1, bass_voice="sub", quiet_in=("A",), extras=("wind",), outro=("4", "1"),
          room=2.8, wet=0.36, final_note="1"),

    # Wickby, grey: a music box that has forgotten most of it
    Track("wickby_grey", 116, 55, "major",
          (WICKBY_CHORDS_A, WICKBY_A_LOST), (WICKBY_CHORDS_B, WICKBY_B_LOST),
          beats=6, sub=1, lead="musicbox", lead2="musicbox", lead2_octave=1, pad="warm", bass="R - - - - -", bass_sub=1, bass_voice="sub",
          extras=("wind",), quiet_in=("A",), room=4.0, wet=0.5, loud=0.85, final_note=None),

    # and awake
    Track("wickby", 184, 55, "major",
          (WICKBY_CHORDS_A, WICKBY_A), (WICKBY_CHORDS_B, WICKBY_B),
          beats=6, sub=1, lead="fiddle", lead2="flute", lead2_octave=1, pad="warm",
          arp="0 1 2 3 2 1", arp_sub=1, arp_voice="guitar", bass="R - - 5 - -", bass_sub=1, bass_voice="pluckbass",
          drums={"frame": "x..o..", "shaker": ".xx.xx", "wood": "...x.."}, drum_sub=1,
          extras=("birds",), room=1.5, wet=0.22, final_note="1"),

    # the last of the grey: the tune again, in the wrong key, trying to be forgotten
    Track("last_grey", 148, 52, "minor",
          (["1", "4", "1", "5M", "6", "4", "5M", "1"],
           "5 - 3 1 - 3 | 4 - 6 5 - . | 3 - 5 1' - 7 | 5 - - #7, - . | "
           "6 - 1' 6 - 5 | 4 - 6 4 - 2 | 3 - 2 #7, - 2 | 1 - - 5 - 5"),
          (["4", "1", "6", "5M", "4", "3", "5M", "1"],
           "6 - 5 6 - 1' | 1' - 7 5 - 3 | 4 - 6 2' - 1' | #7 - - 5 - . | "
           "6 - 1' 3' - 2' | 1' - 7 5 - 3 | 4 - 3 2 - #7, | 1 - 1 1' - ."),
          beats=6, sub=1, lead="glass", lead_octave=1, lead2="sawlead", pad="choir",
          bass="R R R 8 R R", bass_sub=1, bass_voice="sawbass",
          drums={"taiko": "x..x..", "tick": "xxxxxx", "tom": "....xx", "timp": "x.....", "fill": {"taiko": "x.xxxx"}}, drum_sub=1,
          form=("intro", "A", "B", "A2", "B2", "outro"), extras=("wind",), room=2.6, wet=0.32, loud=1.05, final_note="1"),
]
