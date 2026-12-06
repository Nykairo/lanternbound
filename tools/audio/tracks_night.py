"""The Night Road's music: one piece for every hour, a battle song for its keepers and one
for the Night itself. Same notation as tracks.py (scale degrees, one bar per |).

Each hour sounds like its place: a waltz down the Gloaming Stair, an accordion going cold
at the Long Table, a music box in Storybook Vale, a tango in the Midnight Market, a
fidgety five-beat bar in the Fretting Fields. The Choir Cliffs get their tune twice: first
as a rehearsal, then (once the Hush is beaten) with every voice in it.
"""
from music import Track

# the birds' morning song, rehearsed first and then sung properly
CHOIR_A = ("3 - - 5 1' - 7 6 | 6 - - 4 1' - - - | 1' - 7 6 3 - 6 - | 5 - - - 2 - - - | "
           "3 - - 5 1' - 2' 3' | 4' - 3' 2' 1' - 6 - | 6 - 4 - 2 - 4 - | 5 - - - . . . .")
CHOIR_B = ("3' - - 2' 1' - 6 - | 7 - - 5 3 - 5 - | 6 - 4 6 1' - 2' - | 3' - - - 1' - - - | "
           "1' - 6 1' 3' - 1' - | 4' - 3' 1' 6 - 4 - | 2' - 1' 7 5 - 2' - | 1' - - - - - - -")
CHOIR_CHORDS_A = ["1", "4", "6", "5", "1", "4", "2", "5"]
CHOIR_CHORDS_B = ["6", "3", "4", "1", "6", "4", "5", "1"]

NIGHT_TRACKS = [
    # I. a waltz that keeps stepping down, like the stair
    Track("gloaming", 88, 50, "major",
          (["1", "5", "6", "1", "4", "1", "2", "5"],
           "1' - 7 6 5 - | 5 - 4 3 2 - | 3 - 2 1 7, - | 1 - - 5, - - | 6 - 5 4 3 - | 3 - 2 1 3 - | 2 - 3 4 6 - | 5 - - - . ."),
          (["4", "1", "6", "5", "4", "1", "5", "1"],
           "4 - 5 6 1' - | 3' - 2' 1' 5 - | 6 - 5 6 1' - | 7 - - 5 - - | 6 - - 4 6 - | 5 - 3 1' - - | 2' - 1' 7 2' - | 1' - - - - -"),
          beats=3, lead="celesta", lead2="strings", pad="warm", arp="0 1 2 1 2 1", arp_voice="harp",
          bass="R - 5 - 5 -", bass_voice="pluckbass", drums={"tick": "x.o.o."}, extras=("shimmer",),
          room=2.6, wet=0.32, final_note="1"),

    # II. supper for a thousand years: an accordion polka that has gone a little cold
    Track("supper", 108, 53, "mixolydian",
          (["1", "7", "1", "5", "4", "1", "7", "1"],
           "1 - 3 5 6 5 3 - | 2 - 4 - 7, - 2 - | 3 - 5 1' 7 5 3 - | 2 - - 7, 5, - - - | "
           "4 - 6 1' 6 4 1 - | 3 - 5 3 1 - 5, - | 7, - 2 4 5 - 4 2 | 1 - - - . . . ."),
          (["4", "1", "4", "5", "6", "4", "7", "1"],
           "6 - 1' - 6 4 6 - | 5 - 3 - 5 - 1' - | 6 - 4 6 1' - 2' - | 2' - 1' 7 5 - - - | "
           "1' - 6 3 1' - 6 - | 4 - 6 1' 2' - 1' 6 | 7 - 2' - 7 - 4 - | 5 - 3 - 1 - - -"),
          lead="reed", lead2="clarinet", pad="warm", swing=0.15, arp=". 0+1+2 . 0+1+2 . 0+1+2 . 0+1+2",
          arp_voice="pizz", bass="R . 5 . R . 5 .", bass_voice="pluckbass",
          drums={"wood": "..x...x.", "brush": "x...x..."}, intro_bars=2, room=1.4, wet=0.2, final_note="1"),

    # III. a bedtime story on a music box, in a slow six
    Track("story", 168, 55, "major",
          (["1", "6", "4", "5", "1", "6", "2", "5"],
           "1 - 2 3 - 5 | 6 - 5 3 - - | 4 - 5 6 - 1' | 7 - 6 5 - - | 3 - 4 5 - 1' | 6 - 5 3 - 1 | 2 - 3 4 - 6 | 5 - - - . ."),
          (["4", "5", "3", "6", "4", "1", "5", "1"],
           "6 - 1' 1' - 6 | 7 - 5 2' - - | 7 - 5 3 - 5 | 1' - - 6 - - | 4 - 6 1' - 6 | 5 - 3 1 - 3 | 2 - 5, 7, - 2 | 1 - - - - ."),
          beats=6, sub=1, lead="musicbox", lead_octave=1, lead2="flute", pad="strings",
          arp="0 2 1 2 0 2", arp_sub=1, arp_voice="harp", bass="R - - 5 - -", bass_sub=1, bass_voice="pluckbass",
          room=2.4, wet=0.3, final_note="1"),

    # IV. the Sea of Sleep: long floating notes over slow ripples
    Track("dream", 60, 52, "lydian",
          (["1", "2", "1", "2", "6", "5", "1", "1"],
           "3 - - - 5 - - 7 | 6 - - - 4 - 2 - | 3 - - - - - 1 - | 2 - - - . . . . | "
           "1' - - 7 6 - 3 - | 2' - - 1' 7 - 5 - | 3 - 4 5 7 - 5 - | 1 - - - - - . ."),
          (["6", "2", "3", "7", "6", "2", "5", "1"],
           "1' - - - 6 - 3 - | 2' - - - 1' - 6 - | 7 - - - 5 - 3 - | 4 - - - 2 - - - | "
           "3 - 6 - 1' - 3' - | 2' - - 1' 6 - 4 - | 5 - - - 7 - 2' - | 1' - - - - - - -"),
          lead="glass", lead2="choir", pad="warm", arp="0 1 2 3 2 1 2 3", arp_voice="kalimba",
          bass="R - - - - - - -", bass_voice="sub", extras=("drips", "shimmer"), room=3.6, wet=0.42,
          final_note="1"),

    # V. Owlwatch Wood: a low flute and pizzicato, creeping, with drums like a heartbeat
    Track("hunt", 96, 50, "dorian",
          (["1", "1", "7", "4", "1", "1", "7", "5"],
           "1 - - 2 3 - 1 - | 5 - 4 3 1 - - - | 4 - 2 - 7, - 2 - | 6 - - - 4 - - - | "
           "1 - - 2 3 - 5 - | 6 - 5 3 1 - - - | 2 - 4 - 7 - 6 4 | 5 - - - . . . ."),
          (["3", "4", "1", "7", "3", "4", "7", "1"],
           "7 - - 5 3 - 5 - | 6 - - 4 1' - 6 - | 5 - 3 - 1 - 3 - | 2 - - - 7, - - - | "
           "3 - 5 7 1' - 7 5 | 6 - 4 6 1' - 2' - | 2' - 1' 7 5 - 4 - | 1 - - - . . . ."),
          lead="flute", lead2="strings", pad="pad", arp="0 . 0 1 . 0 2 .", arp_voice="pizz",
          bass="R . R . R . 5 .", bass_voice="pluckbass",
          drums={"frame": "x..x..x.", "taiko": "x.......", "shaker": ".o.o.o.o"}, extras=("wind",),
          room=2.4, wet=0.3, final_note="1"),

    # VI. the Midnight Market: everything for sale, so it dances a tango
    Track("midnight", 116, 52, "harmonic",
          (["1", "1", "4", "4", "5", "5", "1", "5"],
           "5 - - 6 5 - 3 - | 1 - 2 3 5 - - - | 6 - - 1' 6 - 4 - | 3 - 4 6 1' - - - | "
           "7 - - 1' 7 - 5 - | 2 - 4 3 2 - 7, - | 1 - 3 5 1' - 7 6 | 7 - - - 5 . . ."),
          (["6", "6", "4", "4", "2", "5", "1", "1"],
           "1' - - 3' 1' - 6 - | 3 - 6 1' 3' - - - | 4' - - 3' 1' - 6 - | 6 - 1' 6 4 - - - | "
           "2' - - 1' 6 - 4 - | 7 - 2' 7 5 - - - | 3' - 2' 1' 7 - 5 3 | 1 - - - . . . ."),
          lead="reed", lead2="fiddle", pad="pad", arp="0+1+2 . . 0+1+2 . 0+1+2 . .", arp_voice="piano",
          bass="R . . R . R . .", bass_voice="pluckbass",
          drums={"wood": "x..x..x.", "clap": "....x...", "shaker": "o.o.o.o."}, room=1.6, wet=0.22,
          final_note="1"),

    # VII. the Gulf: almost nothing, and something breathing in it
    Track("gulf", 52, 49, "phrygian",
          (["1", "2/1", "1", "7", "6", "7/1", "2", "1"],
           "1 - - - - - 2 - | 2 - - - 1 - - - | 3 - - - 2 - 1 - | 7, - - - - - . . | "
           "6, - - - 1 - 3 - | 2 - - - 1 - 7, - | 2 - - - 4 - 2 - | 1 - - - - - . ."),
          (["4", "2", "6", "7", "4", "2/4", "7", "1"],
           "4 - - - 6 - - - | 4 - - - 2 - - - | 3 - - - 1 - 6, - | 2 - - - - - . . | "
           "1' - - - 6 - 4 - | 2' - - - 1' - 6 - | 7 - 6 - 4 - 2 - | 1 - - - - - - -"),
          lead="organ", lead2="choir", lead2_octave=-1, pad="pad", bass="R - - - - - - -", bass_voice="sub",
          drums={"timp": "x......."}, extras=("wind",), room=4.2, wet=0.45, loud=0.9, final_note="1"),

    # VIII. the Night Mill: hammers and cogs, all working toward a morning
    Track("mill", 126, 55, "mixolydian",
          (["1", "1", "7", "4", "1", "1", "7", "1"],
           "1 - 1 2 3 - 5 - | 5 - 3 - 1 - - - | 7, - 2 - 4 - 2 - | 1 - 6, - 4, - - - | "
           "3 - 3 4 5 - 1' - | 7 - 5 3 1 - - - | 2 - 4 - 7 - 6 - | 5 - - - 1 - - -"),
          (["4", "4", "1", "1", "6", "7", "4", "5"],
           "4 - 6 - 1' - 6 - | 1' - 2' - 1' 6 4 - | 5 - 3 - 5 - 1' - | 3' - 2' 1' 5 - - - | "
           "6 - 1' - 3' - 1' - | 2' - 7 - 4 - 2 - | 1 - 4 6 1' - 6 4 | 5 - - - 2 - 5, -"),
          lead="brass", lead2="reed", pad="warm", arp="0 1 2 1 0 1 2 1", arp_voice="marimba",
          bass="R R 5 R R R 5 R", bass_voice="pluckbass",
          drums={"anvil": "x...x...", "tick": "oxoxoxox", "kick": "x..x..x."}, intro_bars=2,
          room=1.6, wet=0.2, final_note="1"),

    # IX. the Fretting Fields: five beats to the bar, and it never quite settles
    Track("worry", 104, 51, "minor",
          (["1", "6", "4", "5M", "1", "6", "4", "5M"],
           "5 - 4 3 - 4 5 - 3 - | 1 - 7, 1 - 3 - - 1 - | 6 - 5 4 - 6 1' - 6 - | #7 - - 1' - 2' - - 5 - | "
           "3 - 2 1 - 2 3 - 5 - | 6 - 5 3 - 1 - - 3 - | 4 - 3 1 - 4 6 - 1' - | #7, - - 2 - - . . . ."),
          (["3", "7", "6", "5M", "3", "7", "4", "5M"],
           "5 - - 7 - 1' 7 - 5 - | 4 - - 2 - 4 - - 7, - | 3 - - 1 - 6 - - 1' - | 2' - 1' #7 - 5 - - - - | "
           "3 - 5 7 - 5 3 - 5 - | 4 - 2 7, - 2 4 - 6 - | 1' - 6 4 - 1 - - 6 - | #7, - - - - . . . . ."),
          beats=5, lead="clarinet", lead2="strings", pad="pad", arp="0 1 0 2 0 1 0 2 1 2", arp_voice="pizz",
          bass="R - - R - 5 - - R -", bass_voice="bass", drums={"tick": "x.x.x.x.x.", "wood": "x....x...."},
          extras=("wind",), outro=("4", "5M"), room=2.2, wet=0.28),

    # X. Rimeglass Mere: the coldest hour, slow as frost forming
    Track("rime", 69, 54, "minor",
          (["1", "6", "3", "7", "1", "6", "4", "5M"],
           "1' - - 7 5 - | 6 - - 3 1 - | 5 - - 3 7 - | 4 - - - 2 - | 3 - - 5 1' - | 1' - 7 6 3 - | 4 - 6 1' 6 - | #7 - - - . ."),
          (["4", "1", "6", "7", "4", "1", "5M", "1"],
           "1' - - 6 4 - | 5 - - 3 1 - | 6 - 1' 3' 1' - | 7 - - - 4 - | 6 - - 4 1 - | 3 - 5 1' 5 - | 2' - 1' #7 5 - | 1 - - - - -"),
          beats=3, lead="glass", lead2="celesta", lead2_octave=1, pad="strings", arp="0 1 2 1 2 1",
          arp_voice="harp", bass="R - - - - -", bass_voice="sub", drums={"tick": "x....."},
          extras=("shimmer", "wind"), room=3.4, wet=0.4, final_note="1"),

    # XI. the Choir Cliffs, rehearsing: a flute alone, the choir humming under it
    Track("choir", 88, 53, "major", (CHOIR_CHORDS_A, CHOIR_A), (CHOIR_CHORDS_B, CHOIR_B),
          lead="flute", lead2="glass", lead2_octave=1, pad="choir", arp="0 2 1 2 0 2 1 2", arp_voice="harp",
          bass="R - - - 5 - - -", bass_voice="pluckbass", drums={"shaker": "..x...x."}, extras=("birds",),
          quiet_in=("A",), room=2.4, wet=0.3, final_note="1"),

    # ... and sung properly, every voice in, once there is a morning to sing for
    Track("choir_full", 96, 53, "major", (CHOIR_CHORDS_A, CHOIR_A), (CHOIR_CHORDS_B, CHOIR_B),
          lead="brass", lead2="flute", lead2_octave=1, pad="choir", arp="0 1 2 3 4 3 2 1", arp_voice="harp",
          bass="R - 5 - R - 5 -", bass_voice="bass",
          drums={"kick": "x...x...", "snare": "....x...", "cym": "x.......", "shaker": "oxoxoxox"},
          form=("intro", "A", "B", "A2", "B2", "outro"), extras=("birds",), room=2.2, wet=0.28, loud=1.1,
          final_note="1"),

    # XII. Daybreak Rim: everything rising
    Track("daybreak", 104, 50, "major",
          (["1", "5", "6", "4", "1", "5", "4", "5"],
           "1 - 2 3 5 - - - | 5 - 6 7 2' - - - | 1' - 7 6 3 - 6 - | 6 - - 5 4 - - - | "
           "3 - 4 5 1' - - - | 2' - 3' 2' 7 - 5 - | 6 - 1' - 4' - 3' 2' | 2' - - - 5 - . ."),
          (["6", "4", "1", "5", "6", "4", "5", "1"],
           "3' - - 2' 1' - 6 - | 1' - - 6 4 - 6 - | 5 - 1' - 3' - 1' - | 2' - - - 7 - - - | "
           "1' - 6 - 1' - 3' - | 4' - 3' 2' 1' - 6 - | 7 - 1' 2' 5 - 7 - | 1' - - - - - - -"),
          lead="brass", lead2="strings", pad="strings", arp="0 1 2 3 2 1 2 3", arp_voice="piano",
          bass="R - - - R - 5 -", bass_voice="bass", drums={"timp": "x.......", "shaker": "o.o.o.o."},
          form=("intro", "A", "B", "A2", "B2", "outro"), extras=("shimmer",), room=2.6, wet=0.3,
          final_note="1"),

    # the keepers of the hours, fought: fast, dark and a little bit mad
    Track("boss_night", 156, 52, "harmonic",
          (["1", "6", "4", "5", "1", "6", "2", "5"],
           "1 1 5 - 3 - 5 6 | 1' - 7 6 3 - - - | 4 4 1' - 6 - 4 3 | 2 - 7, - 5, - - - | "
           "1 1 5 - 3 - 1' 2' | 3' - 2' 1' 6 - 1' - | 2' - 1' 7 6 - 4 - | 7 - - - 5 - . ."),
          (["4", "4", "6", "6", "2", "5", "1", "5"],
           "6 - 4 - 1' - 6 - | 1' - 2' - 1' 6 4 - | 3' - 1' - 6 - 1' - | 3' 4' 3' 2' 1' - - - | "
           "2' - 1' - 6 - 4 - | 7 - 2' - 7 - 5 - | 1' - 7 6 5 - 3 - | 7, - - - 5, - - -"),
          lead="sawlead", lead2="brass", lead2_octave=-1, pad="choir",
          bass="R R 8 R R R 8 R R R 8 R R 5 8 R", bass_sub=4, bass_voice="sawbass",
          drums={"kick": "x.....x...x.....", "snare": "....x.......x...", "hat": "x.x.x.x.x.x.x.x.",
                 "taiko": "x.......x.......", "tom": "................",
                 "fill": {"tom": "........x.x.xxxx", "snare": "....x.......x.x."}}, drum_sub=4,
          form=("intro", "A", "B", "A2", "B2", "outro"), intro_bars=2, room=1.6, wet=0.22, loud=1.1,
          final_note="1"),

    # Nocturne: the Night itself, and the morning breaking through it
    Track("boss_dawn", 144, 50, "minor",
          (["1", "7", "6", "5M", "1", "7", "4", "5M"],
           "1 - 2 3 5 - 4 3 | 2 - - 1 7, - - - | 1 - 2 3 6 - 5 3 | 5 - - - #7, - - - | "
           "1 - 2 3 5 - 1' - | 7 - 6 5 4 - 2 - | 6 - 5 4 1 - 4 - | #7, - - - 2 - 5 -"),
          (["6", "3", "7", "3", "6", "3", "4", "5M"],
           "3' - - 1' 6 - 1' - | 7 - 1' 2' 3' - - - | 4' - 3' 2' 7 - 2' - | 3' - - - 5 - - - | "
           "1' - 6 - 3' - 1' - | 7 - 5 - 3' - 2' - | 1' - 6 4 1' - 6 - | #7 - - - 5 - - -"),
          lead="sawlead", lead2="organ", lead2_octave=-1, pad="choir", bass="R R R R 8 R R R", bass_voice="sawbass",
          drums={"kick": "x...x...x...x...", "snare": "....x.......x...", "hat": "x.x.x.x.x.x.x.x.",
                 "timp": "x...............", "taiko": "x.......x.......", "fill": {"snare": "....x...xxxxxxxx"}},
          drum_sub=4, form=("intro", "A", "B", "A2", "B2", "outro"), outro=("4", "1M"), room=2.0, wet=0.24,
          loud=1.1, final_note="1"),
]
