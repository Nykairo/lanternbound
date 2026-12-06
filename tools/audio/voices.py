"""Who speaks with which ElevenLabs voice, and the lines of each take.

Every take holds a person's barks in order with a long pause between them: first the
one for an ordinary hello, then a happy one, then an upset one (some people only have
the first two). Takes were made with the eleven_v4 model; the words in square brackets
are its delivery tags, not spoken. barks.py uses this table to recognise downloaded
takes and to know how many pieces each one should split into.

pitch nudges a voice after cutting (above 1 is higher and quicker), so the smallest
folk of the Night Road sound their size.
"""

# person: (voice, voice id, line, pitch)
VOICES = {
    # the first act
    "odile": ("Lily", "pFZP5JQG7iQjIQuC4Bku",
              "[warmly] Mm, hello, dear. ... ... [laughs softly] Oh, how wonderful! ... ... [sighs] Oh dear, oh dear.", 1.0),
    "tamsin": ("Laura", "FGY2WhTYpPnrIDTdsKH5",
               "[cheerful] Oh, hi! ... ... [excited] Yes! Ha ha! ... ... [gasps] Oh no!", 1.0),
    "bramble": ("George", "JBFqnCBsd6RMkjVDRZzb",
                "[pompous] Ahem. Welcome! ... ... [hearty laugh] Splendid! ... ... [nervously] Oh. Oh, my.", 1.0),
    "brin": ("Harry", "SOYHLrjzK2X1ezoPC6cr",
             "[firm] Lamplighter. ... ... [laughs] Ha! Good. ... ... [worried] Hm. Not good.", 1.0),
    "pell": ("Chris", "iP95p4xoKVk53GoZ742B",
             "[friendly] Welcome in! ... ... [chuckles] Lovely! ... ... [sighs] Oh, bother.", 1.0),
    "garran": ("Roger", "CwhRBWXzGAHq8TQ4Fs17",
               "[gruff, low] Mm. ... ... [gruff chuckle] Hah. Good.", 1.0),
    "quill": ("Alice", "Xb7hH8MSUJpSbSDYk0k2",
              "[whispering] Shh. Hello. ... ... [delighted whisper] Oh, marvellous!", 1.0),
    "rook": ("Bill", "pqHfZKP75CvOlQylNhV4",
             "[grumbling] Hrm. You again. ... ... [warm laugh] Heh heh. ... ... [sad sigh] Ah... those days.", 1.0),
    "tuck": ("Will", "bIHbv24MWmeRgasZH58o",
             "[easygoing] Mornin'. ... ... [laughs] Well, I'll be! ... ... [worried] Oh, not again.", 1.0),
    "burlap": ("Callum", "N2lVS1w4EtoT3dr4eOWO",
               "[raspy, creaky] Hello there... ... ... [raspy giggle] Hee hee hee!", 1.0),
    "sable": ("Sarah", "EXAVITQu4vr4xnSDxMaL",
              "[curt] What. ... ... [small laugh] Hm. Not bad. ... ... [surprised] Wait. What?", 1.0),
    "nix": ("Jessica", "cgSgspJ2msm6clMCkdW9",
            "[excited, childlike] Hi hi hi! ... ... [giggles] Yay! ... ... [gasps] Uh oh!", 1.0),
    "vey": ("Bella", "hpp4J3VqNfWAUOO0d1Us",
            "[cold, hissing] Little light. ... ... [softly, relieved] ...Thank you.", 1.0),
    "orrin": ("Brian", "nPczCjzI2devNBz1zQrb",
              "[deep, regal] Well met. ... ... [booming laugh] Ha ha ha! ... ... [heavy sigh] Ahh...", 1.0),
    "gizzle": ("Charlie", "IKne3meq5aSn9XLyUdCD",
               "[excited, quick] Customer! ... ... [cackles] Heh heh heh! ... ... [yelps] Whoa!", 1.0),
    "marigold": ("Matilda", "XrExE9yKIg1WjnnlVkGX",
                 "[warm, motherly] Hello, sweetheart! ... ... [laughs] Oh, bless you! ... ... [worried] Oh, goodness.", 1.0),
    "brakka": ("Adam", "pNInz6obpgDQGcFmaJgB",
               "[gruff] Hah! Small one! ... ... [roaring laugh] HAH HAH!", 1.0),
    "sel": ("Daniel", "onwK4e9ZLuTAKqWW03F9",
            "[dry] Hm. Yes? ... ... [pleased] Oh. Splendid.", 1.0),
    "quenna": ("River", "SAz9YHcvj6GT2YYXdXww",
               "[serene] Ah. There you are. ... ... [soft laugh] Mm hm hm.", 1.0),
    "vigil": ("Eric", "cjVigY5qzO86Huf0OWal",
              "[tired] Go home, child. ... ... [gentle] ...Thank you. ... ... [pained] Ama...", 1.0),

    # the Night Road
    "sun": ("Georgia K", "h5EerLZbdVHFXe9rEGjM",
            "[warm] Oh, it's you! ... ... [giggles] I'm glowing! ... ... [scared] Don't let go.", 1.06),
    "twelve": ("Andrew, fifties announcer", "p0Gik0TBCfzjohLCb7Mr",
               "[showman] At your service! ... ... [delighted] Sold! Ha! ... ... [aghast] Oh, dear me.", 1.0),
    "nan": ("Nan, vintage storyteller", "jVMsZEw3hfmEAe9OUUtS",
            "[hushed] Come in, dearie. ... ... [chuckles] Oh, that's a good one. ... ... [worried] Oh, my stars.", 1.0),
    "gloam": ("Arthur", "HUhzc6T3O7ac6SwrrqL2",
              "[startled, kindly] Oh! Hello. ... ... [delighted] Ha! Lit! ... ... [fretful] Oh, bother.", 1.0),
    "talon": ("Andrea", "wXZKk4EhEzHawTjXbicB",
              "[cool, sharp] Lamplighter. ... ... [approving] Good hunting. ... ... [hard] Hm. Careless.", 0.97),
    "grist": ("Phil, Yorkshire", "m1JdxoylOYG8QBo8giNn",
              "[gruff] Ey up. ... ... [hearty laugh] Hah! Grand! ... ... [grumbling] Oh, flamin' cogs.", 0.96),
    "nocturne": ("Seraphina", "mJiaxdei54CMciYXeCtS",
                 "[low, regal] Lamplighter. ... ... [soft, rueful] Hm. Well done. ... ... [sorrowful] ...Not yet.", 0.97),
    "fret": ("Sheldon", "ujcXHLWtGPYXnqBoMBgg",
             "[nervous] Oh! Hi. Hello. ... ... [relieved laugh] It's fine! ... ... [panicked] What if it isn't?", 1.12),
    "nell": ("Chloe", "IJJySUEVLg9C7TLap4r6",
             "[drowsy] Evenin'. ... ... [warm laugh] Ha! Nice. ... ... [yawns, worried] Oh, that's not good.", 1.0),
    "ladle": ("Dolly", "nyQ6Ftl3gFwx4EgtQvN1",
              "[hearty] Come in, sugar! ... ... [laughs] Bless you! ... ... [flustered] Oh, my whiskers.", 0.98),
    "lark": ("Lucius P", "PbdeBaBBJTgZkIRcTU1J",
             "[grandly] Ah! An audience! ... ... [ecstatic] Bravo! Bravissimo! ... ... [wounded] Oh. Flat.", 1.05),
    "hoar": ("Melanie", "D0obDczYiGCSgZpNN4XU",
             "[gentle] Mind the paint. ... ... [soft laugh] Oh, how pretty. ... ... [concerned] Oh, that won't do.", 1.0),
    "tock": ("Lip", "DGqQmo441r9TwJq0migX",
             "[hurried] Hello! I'm late! ... ... [happy] Tick tock! ... ... [panicked] Oh no, oh no.", 1.22),
    "sly": ("Elowen", "3bMMFnv44fDwVPsFtKwZ",
            "[purring] Well, well. ... ... [smug laugh] Heh. Told you. ... ... [annoyed] Tch. Rats.", 1.04),
    "crumb": ("Lord Alistair", "erjfZbWOeOlXoejyglLN",
              "[pompous] Halt! Who goes there? ... ... [triumphant] Huzzah! ... ... [startled] Gadzooks!", 1.18),
    "hollis": ("Jim, Cockney", "sQGQZsvZ9uPuxtTy1uNh",
               "[cheery] Oh! A visitor! ... ... [chuckles] Well, I never! ... ... [sighs] Ah, me.", 1.0),
}


def barks_in(person):
    """How many barks the person's take holds."""
    return VOICES[person][2].count("... ...") + 1


def pitch(person):
    return VOICES[person][3] if person in VOICES else 1.0
