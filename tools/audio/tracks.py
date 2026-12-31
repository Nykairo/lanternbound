"""The pieces of Lanternbound's soundtrack: nineteen for the first act here, and the Night
Road's fifteen in tracks_night.py, appended at the bottom.

Keys are given as the MIDI number of the root in the third octave (C3 = 48), so tune
degree 1 sits an octave above it. Every tune is written one bar per | for reading; the
arranger checks that each bar has the right number of steps.
"""
from music import Track

TITLE_A = ("1 - 3 - 5 - - 6 | 5 - - - 4 3 2 - | 3 - 1 - 6, - - 7, | 1 - - - - - . . | "
           "1 - 3 - 5 - - 1' | 7 - - 6 5 - 4 - | 3 - 4 5 6 - 5 4 | 2 - - - 5, - . .")
TITLE_B = ("6 - - 5 6 - 1' - | 1' - 7 6 5 - - - | 3 - 5 - 1' - 2' - | 2' - - - 7 - - - | "
           "6 - - 5 6 - 1' - | 2' - 1' 7 6 - 4 - | 5 - 4 - 3 - 2 - | 2 - 3 - 5 - - .")

TRACKS = [
    Track("title", 84, 50, "major",
          (["1", "5", "6", "4", "1", "5", "4", "5"], TITLE_A),
          (["6", "4", "1", "5", "6", "4", "2", "5"], TITLE_B),
          lead="flute", lead_octave=1, lead2="celesta", lead2_octave=1, pad="strings",
          arp="0 1 2 3 4 3 2 1", arp_voice="harp", bass="R - - - 5 - - -", bass_voice="bass",
          drums={"shaker": ".x.x.x.x"}, quiet_in=("A",), room=2.4, wet=0.3, final_note="1"),

    Track("home", 198, 55, "major",
          (["1", "4", "1", "5", "1", "4", "5", "1"],
           "3 - 2 1 - 2 | 3 - 5 6 - 5 | 3 - 2 1 - 7, | 2 - - - - . | 3 - 2 1 - 2 | 3 - 5 6 - 1' | 7 - 5 2 - 3 | 1 - - - - ."),
          (["6", "4", "1", "5", "2", "5", "1", "1"],
           "6 - 5 6 - 1' | 1' - 7 6 - 5 | 5 - 3 5 - 6 | 7 - - 5 - . | 6 - 5 4 - 3 | 2 - 3 4 - 7, | 1 - - 3 - 5 | 1' - - - - ."),
          beats=6, sub=1, lead="flute", lead2="musicbox", lead2_octave=1, pad="warm",
          arp="0 2 1 2 3 2", arp_sub=1, arp_voice="guitar", bass="R - - 5 - -", bass_sub=1,
          bass_voice="pluckbass", drums={"frame": "x..o..", "shaker": "..x..x"}, drum_sub=1,
          extras=("birds",), room=1.6, wet=0.24, final_note="1"),

    Track("town", 112, 53, "major",
          (["1", "6", "2", "5", "1", "6", "4", "5"],
           "5 - 3 4 5 - 1' - | 6 - 5 4 3 - - - | 4 - 2 3 4 - 6 - | 5 - 4 3 2 - - - | "
           "5 - 3 4 5 - 1' - | 6 - 1' - 6 5 4 - | 4 - 6 - 1' - 6 4 | 5 - - - . . . ."),
          (["4", "5", "3", "6", "2", "5", "1", "1"],
           "1' - 7 1' 2' - 1' - | 7 - 6 7 1' - 5 - | 7 - 6 5 4 - 3 - | 6 - - - 1' - - - | "
           "2' - 1' 7 6 - 4 - | 5 - 6 - 7 - 2' - | 1' - - - 5 - 3 - | 1 - - - . . . ."),
          lead="reed", lead2="choir", pad="pad", swing=0.35,
          arp=". 0+1+2 . 1+2+3 . 0+1+2 . 1+2+3", arp_voice="marimba",
          bass="R - 5 - R - 5 -", bass_voice="pluckbass",
          drums={"kick": "x...x...", "wood": "..x...x.", "shaker": "oxoxoxox"},
          intro_bars=2, room=1.4, wet=0.2, final_note="1"),

    Track("fields", 120, 57, "major",
          (["1", "1", "4", "1", "1", "b7", "5", "1"],
           "1 - 3 5 6 5 3 - | 2 - 1 2 3 - - - | 4 - 6 1' 6 4 2 - | 3 - - - 5 - - - | "
           "1' - 6 5 6 - 5 3 | b7 - - 6 5 4 5 - | 2 - 3 4 5 - 7, - | 1 - - - . . . ."),
          (["4", "1", "4", "5", "4", "1", "5", "1"],
           "6 - 4 6 1' - 6 - | 5 - 3 5 1' - - - | 6 - 1' 2' 1' 6 4 - | 5 - - - 7 - 2' - | "
           "1' - 6 4 6 - 1' - | 3' - 2' 1' 5 - 3 - | 2 - 4 - 7, - 2 - | 1 - - - . . . ."),
          lead="fiddle", lead2="reed", pad="warm", swing=0.2,
          arp="0 1 2 0' 1 2 0' 2", arp_voice="banjo", bass="R - 5 - R - 5 -", bass_voice="pluckbass",
          drums={"kick": "x...x...", "brush": "..x...x.", "shaker": "o.o.o.o."},
          intro_bars=2, extras=("birds",), room=1.5, wet=0.2, final_note="1"),

    Track("forest", 76, 52, "dorian",
          (["1", "4", "1", "4", "7", "4", "1", "1"],
           "1' - - 7 5 - - - | 6 - - 5 4 - 3 - | 4 - 5 - 7 - 6 5 | 6 - - - . . . . | "
           "3 - 4 5 7 - 6 5 | 6 - - 4 6 - 1' - | 7 - - 5 4 - 5 - | 1 - - - - - . ."),
          (["3", "7", "4", "1", "3", "7", "5", "1"],
           "5 - - 3 5 - 7 - | 6 - - 5 4 - 2 - | 1 - - 2 3 - 4 - | 5 - - - 4 - 3 - | "
           "5 - - 3 5 - 1' - | 2' - 1' 7 6 - 5 - | 4 - 5 - 6 - 2 - | 1 - - - - - - -"),
          lead="flute", lead2="glass", lead2_octave=1, pad="warm",
          arp="0 2 1 2 3 2 1 2", arp_voice="kalimba", bass="R - - - - - - -", bass_voice="sub",
          drums={"frame": "x...o..."}, extras=("wind",), room=3.0, wet=0.35, final_note="1"),

    Track("lune", 70, 50, "lydian",
          (["1", "2", "1", "2", "6", "2", "1", "1"],
           "3 - - 4 5 - - - | 4 - - 3 2 - - - | 3 - 5 - 1' - 7 - | 6 - - - 4 - - - | "
           "6 - - 5 3 - - 1 | 2 - 4 - 6 - 5 - | 3 - - - 2 - 1 - | 1 - - - - - . ."),
          (["5", "2", "6", "2", "5", "2", "1", "1"],
           "5 - - 6 7 - - - | 6 - - 4 2 - - - | 1' - - 7 6 - 5 - | 4 - - - 2 - - - | "
           "5 - - 6 7 - 2' - | 1' - 7 - 6 - 4 - | 5 - - - 3 - 2 - | 1 - - - - - - -"),
          lead="glass", lead_octave=1, lead2="choir", pad="warm",
          arp="0 1 2 3 2 1", arp_sub=3, arp_voice="harp", bass="R - - - - - - -", bass_voice="sub",
          extras=("drips",), room=3.2, wet=0.38, final_note="1"),

    Track("silk", 96, 57, "harmonic",
          (["1", "4", "5", "1", "6", "4", "5", "5"],
           "1' - 7 1' 5 - | 6 - 5 4 3 - | 2 - 3 4 7, - | 1 - - - . . | 3 - 2 3 1' - | 6 - 5 4 6 - | 7 - 6 5 4 - | 3 - - - 2 -"),
          (["1", "6", "4", "5", "1", "4", "5", "1"],
           "5 - 4 3 1 - | 3 - 2 1 6, - | 1 - 7, 1 3 - | 2 - - - 7, - | 5 - 4 3 1' - | 6 - 5 4 2 - | 3 - 2 7, 2 - | 1 - - - - -"),
          beats=3, lead="musicbox", lead_octave=1, lead2="strings", pad="warm",
          arp=". . 0+1+2 . 0+1+2 .", arp_voice="pizz", bass="R - . . . .", bass_voice="pluckbass",
          drums={"tick": "x.x.x."}, room=2.2, wet=0.3, final_note="1"),

    Track("mines", 100, 48, "minor",
          (["1", "6", "7", "1", "4", "6", "7", "5M"],
           "1 - - 1 5 - - 4 | 3 - - 2 1 - - - | 7, - 1 2 3 - 2 1 | 7, - - - 5, - - - | "
           "4 - - 4 6 - - 5 | 3 - - 4 1' - - - | 7 - 6 5 4 - 3 2 | #7, - - - 2 - - -"),
          (["6", "7", "1", "1", "6", "7", "5M", "5M"],
           "3 - - 4 5 - 6 - | 5 - - 4 2 - - - | 3 - 4 - 5 - 1' - | 5 - - - - - . . | "
           "3 - - 4 5 - 6 - | 7 - 1' - 2' - - - | #7 - - 1' 2' - 1' #7 | 2' - - - 5 - - -"),
          lead="brass", lead2="choir", pad="pad", bass="R . R . 5 . R .", bass_voice="pluckbass",
          drums={"taiko": "x...x...", "anvil": "..x...x.", "tom": "......x.",
                 "fill": {"tom": "x.x.xxxx"}},
          room=2.6, wet=0.32, final_note="1"),

    Track("crystal", 90, 52, "major",
          (["1a9", "47", "6", "5s4", "1a9", "47", "27", "1"],
           "5 - - - 3 - 2 - | 1 - - - 7, - - - | 1 - - 2 3 - 5 - | 2 - - - - - - - | "
           "5 - - - 6 - 7 - | 1' - - - 7 - 5 - | 6 - - 5 3 - 2 - | 1 - - - - - - -"),
          (["6", "4", "1", "5", "6", "4", "5", "1"],
           "3 - - - 2 - 1 - | 6, - - - 1 - 3 - | 5 - - - 3 - 5 - | 7 - - - - - - - | "
           "1' - - - 7 - 6 - | 4 - - - 6 - 1' - | 7 - - 6 5 - 7 - | 1' - - - - - - -"),
          lead="glass", lead_octave=1, lead2="celesta", lead2_octave=1, pad="warm",
          arp="0 1 2 3 4 3 2 1", arp_sub=4, arp_voice="celesta", bass="R - - - - - - -",
          bass_voice="sub", extras=("drips", "shimmer"), room=3.5, wet=0.4, final_note="1"),

    Track("mire", 66, 53, "minor",
          (["1", "5", "6", "7", "1", "5", "4", "1"],
           "5 - - - 4 3 - - | 2 - - - 5, - - - | 1 - 3 - 6 - 5 - | 4 - - - - - . . | "
           "5 - - - 4 3 - 1 | 2 - - 3 7, - - - | 1 - - 7, 6, - 7, - | 1 - - - - - . ."),
          (["6", "7", "1", "1", "6", "7", "4", "5"],
           "3 - - 4 5 - 6 - | 5 - - 4 2 - - - | 1 - - 3 5 - 1' - | 7 - - 5 - - - - | "
           "3 - - 4 5 - 1' - | 2' - - 1' 7 - 5 - | 6 - - 5 4 - 1 - | 2 - - - - - . ."),
          lead="clarinet", lead2="strings", pad="warm", arp="0 . 1 . 2 . 1 .", arp_voice="guitar",
          bass="R - - - - - - -", bass_voice="sub", extras=("drips", "wind"), room=2.8, wet=0.34,
          intro_bars=2, final_note="1"),

    Track("cinder", 132, 52, "phrygian",
          (["1", "2", "1", "2", "6", "7", "2", "1"],
           "1 - 1 2 1 - 7, - | 2 - - 3 2 - - - | 1 - 1 2 3 - 5 - | 4 - 3 - 2 - - - | "
           "6 - - 5 4 - 3 - | 4 - - 5 7 - 6 - | 5 - - 4 3 - 2 - | 1 - - - - - . ."),
          (["4", "4", "1", "1", "6", "7", "2", "1"],
           "4 - - 3 4 - 6 - | 5 - 4 - 3 - 4 - | 1 - - 7, 1 - 3 - | 2 - - - 1 - - - | "
           "3 - - 4 6 - 1' - | 7 - - 6 5 - 4 - | 3 - 2 - 4 - 3 - | 2 - - - 1 - - -"),
          lead="brass", lead2="sawlead", pad="choir", bass="R R 8 R R R 8 R", bass_voice="sawbass",
          drums={"taiko": "x..x..x.", "snare": "....x...", "shaker": "oooooooo", "tom": "......xx",
                 "fill": {"taiko": "x.x.xxxx"}},
          form=("intro", "A", "B", "A2", "B2", "outro"), intro_bars=2, extras=("crackle",),
          room=1.8, wet=0.24, loud=1.05, final_note="1"),

    Track("ossuary", 60, 50, "minor",
          (["1", "6", "3", "7", "1", "4", "5M", "1"],
           "5 - - - 4 - 3 - | 3 - - - 2 - 1 - | 3 - - - 2 - 3 - | 4 - - - - - - - | "
           "5 - - - 6 - 5 - | 4 - - - 3 - 1 - | 2 - - - #7, - 2 - | 1 - - - - - - -"),
          (["6", "7", "1", "1", "6", "7", "5M", "5M"],
           "1' - - - 7 - 6 - | 7 - - - 6 - 5 - | 6 - - - 5 - 3 - | 5 - - - - - - - | "
           "1' - - - 2' - 1' - | 7 - - - 6 - 4 - | 5 - - - #7, - 2 - | 5 - - - - - - -"),
          lead="organ", lead2="strings", pad="choir", bass="R - - - - - - -", bass_voice="sub",
          drums={"timp": "x......."}, intro_bars=2, room=4.0, wet=0.42, loud=0.9, final_note="1"),

    Track("starfall", 80, 59, "major",
          (["1", "3", "4", "4m", "1", "3", "4", "1"],
           "3 - - - 5 - - - | 7 - - - 6 - 5 - | 6 - - - 1' - 4 - | b6 - - - 5 - - - | "
           "3 - - - 5 - 1' - | 7 - - - 5 - 3 - | 4 - - 3 2 - - 6, | 1 - - - - - - -"),
          (["6", "4", "1", "5", "6", "4", "4m", "1"],
           "1' - - - 7 - 6 - | 6 - - - 4 - 6 - | 5 - - - 3 - 5 - | 2' - - - 7 - - - | "
           "1' - - - 7 - 6 - | 6 - - - 1' - 2' - | b6 - - - 5 - 4 - | 3 - - - - - - -"),
          lead="glass", lead2="strings", pad="strings", arp="0 1 2 3 4 5 4 3", arp_sub=4,
          arp_voice="celesta", bass="R - - - R - - -", bass_voice="sub",
          drums={"tick": "o.o.o.o.o.o.o.o."}, drum_sub=4, extras=("shimmer",), room=3.5, wet=0.42,
          final_note="1"),

    Track("seam", 300, 49, "minor",
          (["1", "1", "b2", "b2", "4", "4", "5M", "1"],
           "1 - 3 - 5 - 4 | 3 - 2 - 1 - - | b2 - 3 - 4 - 3 | b2 - - - . . . | 5 - 6 - 5 - 4 | "
           "3 - 4 - 2 - - | #7, - 2 - 1 - #7, | 1 - - - - . ."),
          (["6", "6", "4", "b2", "1", "4", "5M", "1"],
           "5 - 5 - 5 - 6 | 5 - 4 - 3 - - | 3 - 3 - 3 - 4 | 4 - 3 - b2 - - | 1 - 2 - 3 - 5 | "
           "4 - 3 - 2 - - | b2 - 2 - 3 - #7, | 1 - - - - - -"),
          beats=7, sub=1, lead="celesta", lead_octave=1, lead2="glass", pad="pad",
          arp="0 2 0 2 0 1 2", arp_sub=1, arp_voice="pizz", bass="R . R . R . 5", bass_sub=1,
          bass_voice="pluckbass", drums={"tick": "x.x.x.x", "kick": "x.x.x..", "clap": "......x"},
          drum_sub=1, room=2.4, wet=0.3, final_note="1"),

    Track("frost", 104, 55, "minor",
          (["1", "4", "7", "3", "6", "4", "5M", "1"],
           "5 - - 4 3 - | 4 - - 3 2 - | 1 - - 2 3 - | 5 - - - - - | 6 - - 5 4 - | 3 - - 2 1 - | 2 - #7, - 2 - | 1 - - - - -"),
          (["3", "7", "4", "5M", "3", "7", "6", "5M"],
           "5 - 6 5 3 - | 4 - 5 4 2 - | 3 - 4 3 1 - | 2 - - - #7, - | 5 - 6 5 1' - | 2' - 1' 7 6 - | 5 - 4 3 1 - | 2 - - - - -"),
          beats=3, lead="celesta", lead_octave=1, lead2="strings", pad="warm",
          arp=". . 0+1+2 . 0+1+2 .", arp_voice="pizz", bass="R - . . . .", bass_voice="pluckbass",
          drums={"sleigh": "x.x.x."}, room=2.6, wet=0.3, final_note="1"),

    Track("still", 54, 49, "major",
          (["17", "47", "17", "47", "67", "47", "27", "1"],
           "5 - - - - - 3 - | 6 - - - - - 5 - | 7 - - - - - 5 - | 3 - - - - - - - | "
           "3 - - - 2 - 1 - | 6, - - - 1 - 3 - | 2 - - - - - 5, - | 1 - - - - - - -"),
          (["6", "4", "2", "5", "1", "6", "4", "1"],
           "1' - - - 7 - - - | 6 - - - 5 - - - | 4 - - - 3 - - - | 2 - - - - - - - | "
           "3 - - - 5 - - - | 1' - - - 7 - 6 - | 5 - - - 4 - 2 - | 1 - - - - - - -"),
          lead="glass", lead_octave=1, lead2="strings", pad="warm", arp="0 1 2 3 . . . .",
          arp_voice="harp", bass="R - - - - - - -", bass_voice="sub", intro_bars=2,
          extras=("wind",), room=4.0, wet=0.45, loud=0.9, final_note="1"),

    Track("boss", 150, 57, "minor",
          (["1", "6", "7", "1", "1", "6", "4", "5M"],
           "1' - 7 1' 5 - 3 - | 4 - 3 4 6 - 5 - | 7, - 1 2 4 - 3 2 | 1 - - - 5, - - - | "
           "1' - 7 1' 5 - 1' - | 2' - 1' 7 6 - 5 - | 6 - 5 4 3 - 4 - | #7, - 2 - 3 - #7 -"),
          (["4", "5", "6", "7", "4", "6", "5M", "5M"],
           "4 - 6 - 1' - 6 - | 5 - 7 - 2' - 7 - | 6 - 1' - 3' - 1' - | 7 - 2' - 4' - 2' - | "
           "4' - 3' 2' 1' - 6 - | 3' - 2' 1' 6 - 4 - | 3 - 4 - #7 - 1' - | #7 - - - - - - -"),
          lead="sawlead", lead2="brass", lead2_octave=-1, pad="choir",
          bass="R R 8 R R R 8 R R R 8 R R 5 8 R", bass_sub=4, bass_voice="sawbass",
          drums={"kick": "x.......x.x.....", "snare": "....x.......x...", "hat": "x.x.x.x.x.x.x.x.",
                 "fill": {"snare": "....x...x.xxxxxx"}}, drum_sub=4,
          form=("intro", "A", "B", "A2", "B2", "outro"), intro_bars=2, room=1.6, wet=0.22,
          loud=1.1, final_note="1"),

    Track("boss_final", 160, 50, "minor",
          (["1", "5M", "6", "4", "1", "5M", "4", "5M"],
           "1 - 3 - 5 - - 6 | 5 - - - 4 3 2 - | 3 - 1 - 6, - - 7, | 1 - - - - - . . | "
           "1 - 3 - 5 - - 1' | #7 - - 6 5 - 4 - | 3 - 4 5 6 - 5 4 | 2 - - - 5, - . ."),
          (["1", "7", "6", "5M", "6", "7", "4", "5M"],
           "5 - 5 6 5 - 3 - | 4 - 4 5 4 - 2 - | 3 - 3 4 3 - 1 - | #7, - 1 - 2 - - - | "
           "1' - 1' 2' 1' - 6 - | 7 - 7 1' 7 - 5 - | 6 - 5 4 3 - 2 - | #7, - - - 5, - - -"),
          lead="sawlead", lead2="brass", lead2_octave=-1, pad="choir",
          bass="R R R R 8 R R R", bass_voice="sawbass",
          drums={"kick": "x...x...x...x...", "snare": "....x.......x...", "hat": "x.x.x.x.x.x.x.x.",
                 "taiko": "x.......x.......", "fill": {"snare": "....x...xxxxxxxx"}}, drum_sub=4,
          form=("intro", "A", "B", "A2", "B2", "outro"), room=2.0, wet=0.24, loud=1.1, final_note="1"),

    Track("ending", 66, 50, "major",
          (["1", "5", "6", "4", "1", "5", "4", "5"], TITLE_A),
          (["6", "4", "1", "5", "6", "4m", "2", "5"],
           "6 - - 5 6 - 1' - | 1' - 7 6 5 - - - | 3 - 5 - 1' - 2' - | 2' - - - 7 - - - | "
           "6 - - 5 6 - 1' - | 2' - 1' - b6 - 4 - | 5 - 4 - 3 - 2 - | 2 - 3 - 5 - - ."),
          lead="piano", lead2="flute", lead2_octave=1, pad="strings", arp="0 1 2 3 4 3 2 1",
          arp_voice="harp", bass="R - - - - - - -", bass_voice="sub", intro_bars=2,
          outro=("4m", "1"), room=2.8, wet=0.35, loud=0.95, final_note="1"),
]

from tracks_night import NIGHT_TRACKS  # noqa: E402

TRACKS += NIGHT_TRACKS

from tracks_saga import SAGA_TRACKS  # noqa: E402

TRACKS += SAGA_TRACKS
