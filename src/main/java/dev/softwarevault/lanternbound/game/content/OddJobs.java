package dev.softwarevault.lanternbound.game.content;

import static dev.softwarevault.lanternbound.game.content.Deeds.elites;
import static dev.softwarevault.lanternbound.game.content.Deeds.errand;
import static dev.softwarevault.lanternbound.game.content.Deeds.gather;
import static dev.softwarevault.lanternbound.game.content.Deeds.hardPatrols;
import static dev.softwarevault.lanternbound.game.content.Deeds.hunt;
import static dev.softwarevault.lanternbound.game.content.Deeds.patrols;
import static dev.softwarevault.lanternbound.game.content.Deeds.wanted;
import static dev.softwarevault.lanternbound.game.content.QuestTable.notice;
import static dev.softwarevault.lanternbound.game.content.QuestTable.noticeAll;
import static dev.softwarevault.lanternbound.game.content.QuestTable.noticeAny;
import static dev.softwarevault.lanternbound.game.content.QuestTable.tale;
import static dev.softwarevault.lanternbound.game.quest.Goal.commission;
import static dev.softwarevault.lanternbound.game.quest.Goal.dungeon;
import static dev.softwarevault.lanternbound.game.quest.Goal.goldenGoblin;
import static dev.softwarevault.lanternbound.game.quest.Goal.hits;
import static dev.softwarevault.lanternbound.game.quest.Goal.hitsIn;
import static dev.softwarevault.lanternbound.game.quest.Goal.seaCreature;
import static dev.softwarevault.lanternbound.game.quest.Goal.slayer;
import static dev.softwarevault.lanternbound.game.quest.Goal.trophy;
import static dev.softwarevault.lanternbound.game.quest.Goal.xp;
import static dev.softwarevault.lanternbound.game.quest.Rank.BRUTAL;
import static dev.softwarevault.lanternbound.game.quest.Rank.EASY;
import static dev.softwarevault.lanternbound.game.quest.Rank.HARD;
import static dev.softwarevault.lanternbound.game.quest.Rank.MEDIUM;
import static dev.softwarevault.lanternbound.game.skyblock.Island.CRIMSON_ISLE;
import static dev.softwarevault.lanternbound.game.skyblock.Island.CRYSTAL_HOLLOWS;
import static dev.softwarevault.lanternbound.game.skyblock.Island.END;
import static dev.softwarevault.lanternbound.game.skyblock.Island.SPIDERS_DEN;
import static dev.softwarevault.lanternbound.game.skyblock.Island.WINTER;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.COMBAT;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.FARMING;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.FORAGING;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.HUNTING;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.MINING;

import dev.softwarevault.lanternbound.game.skyblock.SbEvent.Rarity;

/**
 * Up in the isles: the people's own tales, and the jobs that aren't SkyBlock at all, like
 * wanted posters, patrol duty and pest control. Mixing those in with the echo jobs keeps a
 * board from turning into the same list of chores every day.
 */
final class OddJobs {
	private OddJobs() {
	}

	static void build() {
		tales();
		lanternvale();
		haybarrow();
		whisperwood();
		lunewild();
		silkthorn();
		anvilheart();
		prismdeep();
		mirefen();
		cinder();
		ossuary();
		starfall();
		seam();
		frostbell();
	}

	private static void tales() {
		tale("t_pell_1", "lanternvale", EASY, "Pell's Big Bet", "pell",
				"A hundred glimmers says you can't do a proper day's work up there before the lamps go out. Pell's words.",
				"Wait. You did it? You actually did it? Come here and tell me how!",
				hits(FARMING, 300), hits(MINING, 300));
		tale("t_pell_2", "lanternvale", MEDIUM, "Double or Nothing", "pell",
				"Hold the town on patrol, twice, and win a good fight up in your world. Pell is sweating already.",
				"I've lost again! That's two! Get back here, I've got a confession to make.",
				patrols("lanternvale", 2), hits(COMBAT, 150));
		tale("t_pell_3", "lanternvale", MEDIUM, "The Mayor's Hat", "pell",
				"Pell bet the Mayor's hat. The hat got up and walked off. It rides a bellghoul on patrol nights now.",
				"The hat! You've got the hat! Bring it here before she sees!",
				wanted("the_hat"));
		tale("t_rook_1", "lanternvale", HARD, "Rook's Old Lantern", "rook",
				"Forty years ago Rook dropped his lantern on the Ossuary stairs, running from the grey. Bring it back to him.",
				"Is that... is that my lantern? Bring it here. Bring it here, lamplighter.",
				errand("rook:lantern", "Find Rook's lantern on the Ossuary stairs"), dungeon(3, false, 1));
		tale("t_rook_2", "lanternvale", MEDIUM, "A Pie Owed", "rook",
				"Take Rook's lantern up the hill to Odile, and something growing from up there for the pie he's owed.",
				"She's coming? With the pie? Oh, I'll need to tidy. I've never tidied.",
				errand("rook:odile", "Bring the lantern to Odile in Hearthstead"), hits(FARMING, 600));
		tale("t_burlap_1", "haybarrow", MEDIUM, "How to Loom", "burlap",
				"Burlap wants to study something truly frightening. Fight the things that come out at night in the sky-town graveyard.",
				"I felt that one! I've worked it out, I think. Come back and I'll show you!",
				hitsIn(COMBAT, 80, "Graveyard"));
		tale("t_burlap_2", "haybarrow", MEDIUM, "The King of the Crows", "burlap",
				"King Caw has sat on Burlap's hat every morning for eleven years. He flies with the crowbats on patrol nights.",
				"He's GONE! Did you see? I loomed! Come and see my looming face!",
				wanted("king_caw"));
		tale("t_nix_1", "silkthorn", HARD, "Postcards for Nix", "nix",
				"Nix wants to see the outside before she's brave enough to go. Ask for postcards, and visit your sky's spider den for her.",
				"Postcards! Real ones! Bring them, bring them, bring them!",
				errand("postcard:marigold", "A postcard from Marigold, in the Mire"),
				errand("postcard:tamsin", "A postcard from Tamsin, in Lanternvale"),
				errand("postcard:delva", "A postcard from Delva, in Anvilheart"),
				hits(COMBAT, 150, SPIDERS_DEN));
		tale("t_gizzle_1", "anvilheart", HARD, "Gizzle's Golden Plan", "gizzle",
				"Gizzle's uncle has golden cousins up in the mines. Catch one, and do some honest digging besides.",
				"GOLD! Real echoes of real gold! Come back, come back, the plan's working!",
				goldenGoblin(1), hits(MINING, 800));
		tale("t_gizzle_2", "anvilheart", HARD, "Nearly Enough Gold", "gizzle",
				"One more push: commissions in the sky-mines, and two patrols round the forge so nobody comes snooping.",
				"That's ENOUGH! It's enough gold! Quick, before I count it again!",
				commission(6), patrols("anvilheart", 2));
		tale("t_letters_1", "cinder", MEDIUM, "Letters Across the Ash", "sel",
				"Carry Sel's very procedural letter to Brakka by hand, and take the long way through your sky's fire isle.",
				"Did she read it? What did her face do? Come and tell me. Discreetly.",
				errand("letter:brakka", "Hand Sel's letter to Brakka"), hits(COMBAT, 150, CRIMSON_ISLE));
		tale("t_letters_2", "cinder", MEDIUM, "Through the Crack in the Wall", "sel",
				"Sel's reply, sealed twice, for Brakka. And a trophy fish from the fire isle, for the Accord, apparently.",
				"She said yes? She SAID YES? Come here and say it again slowly.",
				errand("letter:sel", "Hand Sel's reply to Brakka"), trophy(0, 2));
		tale("t_ashlo_1", "ossuary", HARD, "Six Candles", "ashlo",
				"Six candles by six tombs, for the lamplighters who fell. Light them, and go down into the crypts up there in their honour.",
				"I can smell the wax from here. Come back, lamplighter. Come and see them burn.",
				errand("lamp:candle@ossuary", 6, "Light the six candles by the old tombs"), dungeon(2, false, 2));
	}

	// --- the isles -------------------------------------------------------------------

	private static void lanternvale() {
		String r = "lanternvale";
		notice(r, MEDIUM, "lv_wanted_gravelguts", "Wanted: Old Gravelguts", "brin",
				"A gravelurk the size of a cart, with a temper to match. Brin wants it off the hill before it eats another fence.",
				"Gravelguts, down for good. I'll have the fence men stand down. They'll be devastated.",
				wanted("old_gravelguts"));
		noticeAll(r, EASY, "lv_beat", "Walking the Beat", "brin",
				"The watch is three short. Walk a patrol for them, and bring down a few things in the sky-town while you're at it.",
				"Good. The watch owes you a shift. They'll never pay it back, but they owe it.",
				patrols(r, 1), hits(COMBAT, 40));
		notice(r, EASY, "lv_wisps", "Dim the Dimwisps", "quill",
				"Dimwisps keep drifting into the library and reading over people's shoulders. Thin them out on patrol.",
				"Lovely. Nobody's whispered the end of my book to me all afternoon.",
				hunt("dimwisp", 12));
		notice(r, MEDIUM, "lv_dust", "Wisp Dust for the Lamps", "townsfolk_a",
				"The street lamps want wisp dust to glitter properly. Gather some on patrol; it shakes off the wisps.",
				"That'll make them glitter for a month. Then forget to. Then glitter again.",
				gather("wisp_dust", 15));
		noticeAll(r, MEDIUM, "lv_ghouls", "Bells in the Dark", "rook",
				"Rook says bell ghouls ring for each other on patrol nights. Silence two, and calm the graveyard up in the sky-town too.",
				"Quiet. Hm. I'd forgotten what quiet sounded like. Thank you.",
				elites(r, 2), hitsIn(COMBAT, 60, "Graveyard"));
	}

	private static void haybarrow() {
		String r = "haybarrow";
		notice(r, MEDIUM, "hb_wanted_bertha", "Wanted: Big Bale Bertha", "tuck",
				"A threshound gone feral in the far field. She rolls herself up in a hay bale and comes at you like a boulder.",
				"Bertha's caught! Well, beaten. She's having a lie-down in the barn. She's earned it, and so have you.",
				wanted("big_bale"));
		notice(r, EASY, "hb_strawlings", "Loose Straw", "fenn",
				"The strawlings keep coming apart in the wind and putting themselves back together wrong. Help them along on patrol.",
				"Hah! One of them came back together as a chair. It's quite a good chair.",
				hunt("strawling", 15));
		noticeAll(r, MEDIUM, "hb_scarecrows", "The Night Shift", "burlap",
				"Burlap can't watch the field all night. Hold it on patrol twice, and he'll practise his scary face on the crowbats.",
				"Two nights and not one crow on my hat! I'm a natural, apparently.",
				patrols(r, 2), hunt("crowbat", 10));
		noticeAll(r, MEDIUM, "hb_twine", "Twine for the Bales", "tuck",
				"Every bale needs binding. Gather straw twine on patrol, and bring in a harvest up in the sky while you're out.",
				"That's the barley bound and the barn full. You could hear it sigh, the barn.",
				gather("straw_twine", 12), hits(FARMING, 500));
	}

	private static void whisperwood() {
		String r = "whisperwood";
		notice(r, MEDIUM, "ww_wanted_mosswife", "Wanted: The Mosswife", "sable",
				"An old mossback that grew a garden on its own back and won't let anyone near it. It's been eating the path.",
				"The Mosswife's moved on. She left her garden behind. I'm keeping the tomatoes.",
				wanted("mosswife"));
		notice(r, EASY, "ww_beetles", "Bark Beetles", "elm",
				"Barkbeetles are chewing the old names off the trees. Pick a few off on patrol, gently if you can. You can't.",
				"The names are staying put. The trees say thank you. Well. They rustle.",
				hunt("barkbeetle", 14));
		noticeAll(r, MEDIUM, "ww_rangers", "Ranger's Round", "sable",
				"Walk the ranger's round with me: two patrols in the wood, and a good armful of logs from the park up there.",
				"Two rounds and a woodpile. You'd make a good ranger. Terrible at whistling, though.",
				patrols(r, 2), hits(FORAGING, 300));
		notice(r, HARD, "ww_elites", "Old Growth", "grandmother",
				"Something old wanders in the roots on hard nights. Meet it on a hard patrol, little one, and show it the way out.",
				"It has gone back to sleep, deep down. Thank you. I have not slept so lightly in years.",
				hardPatrols(r, 2));
	}

	private static void lunewild() {
		String r = "lunewild";
		notice(r, MEDIUM, "lw_wanted_hart", "Wanted: The Pale Hart", "ysolde",
				"A spirit stag that never learned it was dead. It charges the patrols every full moon. Every moon is full here.",
				"The Pale Hart has run on. Not away. On. There's a difference, and it's a kind one.",
				wanted("pale_hart"));
		noticeAll(r, MEDIUM, "lw_marsh", "Night on the Marsh", "ysolde",
				"Hunt the marsh on patrol, and hunt properly up there too, where the wild things are.",
				"A fair hunt, both sides of the sky. You track well for someone so loud.",
				patrols(r, 2), xp(HUNTING, 0.04, 400));
		notice(r, EASY, "lw_moths", "Moths at the Lamps", "ysolde",
				"Moonmoths crowd the lamps and blot out the moon. Shoo a few on patrol.",
				"I can see the moon again. It looks relieved.",
				hunt("moonmoth", 12));
		notice(r, MEDIUM, "lw_silk", "Moon Silk", "ysolde",
				"Moon silk only spins at night. Gather some on patrol for the bowyers.",
				"Bowstrings for a year. Quiet ones, too. The deer will never hear us. Sorry, deer.",
				gather("moon_silk", 14));
	}

	private static void silkthorn() {
		String r = "silkthorn";
		notice(r, HARD, "sk_wanted_esme", "Wanted: Eight-Eyes Esme", "vey",
				"A broodguard who decided she was a queen. She isn't. Somebody needs to tell her, firmly.",
				"Esme has been told. She has taken it well, considering. Thank you, lamplighter.",
				wanted("eight_eyes"));
		notice(r, EASY, "sk_spiderlings", "Too Many Legs", "nix",
				"The spiderlings got out of the nursery again. Round them up on patrol. Gently! Well, mostly gently.",
				"All back in the nursery! I counted the legs. Twice. They're all there.",
				hunt("spiderling", 20));
		noticeAll(r, MEDIUM, "sk_threads", "Fresh Threads", "vey",
				"Weaver silk for the loom, gathered on patrol, and the echo of a fight in your sky's spider den.",
				"Good silk. Strong. The loom is happy. I can tell, it clicks differently.",
				gather("spider_silk", 12), hits(COMBAT, 120, SPIDERS_DEN));
		notice(r, MEDIUM, "sk_guards", "The Hollow Watch", "nix",
				"Mother says the hollow needs watching on hard nights. Will you do it? I'd do it, but I'm busy. I'm knitting.",
				"The hollow's safe and I finished a sock! Today is a good day.",
				hardPatrols(r, 1));
	}

	private static void anvilheart() {
		String r = "anvilheart";
		notice(r, HARD, "ah_wanted_rustjaw", "Wanted: Rustjaw", "delva",
				"A forge sentinel with a cracked core and a grudge. It's been chasing my shift off the lower rails.",
				"Rustjaw's scrap. I'll have the lads melt it down for nails. Good nails, too.",
				wanted("rustjaw"));
		noticeAll(r, MEDIUM, "ah_rails", "Clear the Rails", "delva",
				"Rockmites are nesting in the rails again. Clear them on patrol, and put in a shift up in the sky-mines.",
				"Carts are running again. You can hear them from the village. Lovely noise.",
				hunt("rockmite", 15), hits(MINING, 500));
		notice(r, MEDIUM, "ah_ore", "Ore for the Forge", "orrin",
				"The great forge eats ore by the cartload. Gather ore chunks on patrol and bring them to the hearth.",
				"Ha! Hear it roar! That's a forge that's been fed properly.",
				gather("ore_chunk", 15));
		noticeAny(r, MEDIUM, "ah_sneaks", "Light-Fingered", "gizzle",
				"Goblin sneaks keep nicking my stock and pretending they're me. Catch a few on patrol, or a golden cousin up in the mines.",
				"Stock's back! Mostly. One of them kept the hat. I'll allow it, it suits him.",
				hunt("goblin_sneak", 12), goldenGoblin(1));
	}

	private static void prismdeep() {
		String r = "prismdeep";
		notice(r, HARD, "pd_wanted_gus", "Wanted: Glitter Gus", "lumen",
				"a gem colossus who thinks he's the brightest thing in the caves. he isn't. i am. please tell him.",
				"gus is quiet now. the caves feel less shouty. thank you.",
				wanted("glitter_gus"));
		noticeAll(r, MEDIUM, "pd_shards", "Sharp Little Things", "lumen",
				"shardcrawlers keep nibbling the light. clear some on patrol, and mine the hollows up there.",
				"the light is staying put. it tickles. in a good way.",
				hunt("shardcrawler", 15), hits(MINING, 600, CRYSTAL_HOLLOWS));
		notice(r, MEDIUM, "pd_prisms", "Pieces of Light", "lumen",
				"prism shards, gathered on patrol. i want to make a window. i've never had a window.",
				"look! colours! i made a window and now the dark has colours in it.",
				gather("prism_shard", 12));
		notice(r, HARD, "pd_deep", "The Deep Shift", "lumen",
				"the hard nights down here are very hard. hold the caves twice on a hard patrol. i'll glow for you.",
				"you came back! both times! i glowed the whole time. i'm a bit tired now.",
				hardPatrols(r, 2));
	}

	private static void mirefen() {
		String r = "mirefen";
		notice(r, HARD, "mf_wanted_baron", "Wanted: The Toad Baron", "marigold",
				"A bog frog who has declared himself Baron of the Mire. He taxes the lily pads. He croaks at guests.",
				"The Baron's abdicated! He's sitting on a lily pad looking very small. Supper's on me, love.",
				wanted("toad_baron"));
		noticeAll(r, MEDIUM, "mf_ferry", "Clear Water", "coil",
				"Leeches on the ferry lane. Clear them on patrol, and reel something up from the deep places up there.",
				"...The ferry runs smooth. Good.",
				hunt("mireleech", 12), seaCreature(Rarity.COMMON, 10));
		notice(r, MEDIUM, "mf_scales", "Scales for the Roof", "marigold",
				"The inn roof leaks. Mire scales make lovely shingles. Gather some on patrol? I'll do you a stew.",
				"Not a drip! The guests are delighted. The bucket's out of a job.",
				gather("mire_scale", 14));
		notice(r, EASY, "mf_eels", "Lantern Eels", "coil",
				"The eels lure guests into the deep water with their lights. Douse a few on patrol.",
				"Fewer lights in the water. Fewer wet guests.",
				hunt("lantern_eel", 10));
	}

	private static void cinder() {
		String r = "cinder";
		notice(r, HARD, "cr_wanted_cinderclaw", "Wanted: Cinderclaw", "brakka",
				"An ashen champion who wouldn't sign the Accord. He's been picking fights at the flame. Pick one back.",
				"CINDERCLAW IS BEATEN! I'm throwing a feast! I throw a feast for everything, but this one's bigger!",
				wanted("cinderclaw"));
		noticeAll(r, MEDIUM, "cr_cores", "Cores for the Archive", "sel",
				"Ember cores for the Archive lamps, gathered on patrol, and some trophy fishing in the fire isle's lava.",
				"Splendid. I've lit the reading room. Brakka's in it. Reading. With her whole body.",
				gather("ember_core", 12), trophy(0, 1));
		notice(r, MEDIUM, "cr_stacks", "Imps in the Stacks", "sel",
				"Ember imps have got into the Archive and are setting fire to the footnotes. Clear them on patrol.",
				"Footnotes intact. You have the Archive's eternal gratitude, in triplicate.",
				hunt("ember_imp", 14));
		notice(r, HARD, "cr_trial", "Trial by Fire", "brakka",
				"The clans test their best on the hardest nights. Win three hard patrols and you're one of us.",
				"Three! You're clan now. You get a hat. It's on fire. That's normal.",
				hardPatrols(r, 3));
	}

	private static void ossuary() {
		String r = "ossuary";
		notice(r, HARD, "os_wanted_rattles", "Wanted: Sir Rattles", "ashlo",
				"An ossuary knight who rattles the tombs at night and won't say why. He needs to rest. Help him rest.",
				"Sir Rattles has lain down at last. I'll read his name aloud tomorrow morning.",
				wanted("sir_rattles"));
		noticeAll(r, MEDIUM, "os_vigil", "The Long Vigil", "ashlo",
				"Keep watch over the Rest for two nights on patrol, and walk the catacombs up there in the old ones' honour.",
				"Two nights kept, and a catacomb walked. The old ones sleep easier for it.",
				patrols(r, 2), dungeon(1, false, 1));
		notice(r, MEDIUM, "os_shades", "Restless Shades", "ashlo",
				"Shades slip out between the candles and frighten the living. Send them back on patrol.",
				"Quiet halls tonight. Even the shadows are lying down.",
				hunt("shade", 12));
		notice(r, MEDIUM, "os_mending", "Mending the Ossuary", "ashlo",
				"Old bone, gathered respectfully on patrol, to mend what the grey broke.",
				"Every tomb mended. Every name where it should be. Thank you.",
				gather("old_bone", 12));
	}

	private static void starfall() {
		String r = "starfall";
		notice(r, HARD, "sf_wanted_queen", "Wanted: The Hollow Queen", "quenna",
				"The hollowfolk crowned one of their own and she wants the whole rim. I've seen how it ends. You win.",
				"As I foresaw. Still, it was nice to watch.",
				wanted("hollow_queen"));
		noticeAll(r, HARD, "sf_edge", "The Edge Watch", "quenna",
				"Hold the rim on hard patrols, twice, and fight something at the sky's own edge up there.",
				"The rim holds. I've stopped seeing it fall in my dreams. Mostly.",
				hardPatrols(r, 2), hits(COMBAT, 200, END));
		notice(r, MEDIUM, "sf_glass", "Star Glass", "quenna",
				"Star glass for my lenses. Gather it on patrol; it falls off the wyrmlings when they sneeze.",
				"Clear lenses. I can see the future much better now. It's mostly weather.",
				gather("star_glass", 12));
		notice(r, EASY, "sf_motes", "Void Motes", "quenna",
				"Void motes drift in from the nothing. Swat a few on patrol, please. They make the tent smell of nothing.",
				"The tent smells of tea again. Much better.",
				hunt("void_mote", 14));
	}

	private static void seam() {
		String r = "seam";
		notice(r, HARD, "se_wanted_twice", "Wanted: Twice", "young_odile",
				"A paradox who happens twice every time it happens. Catch it once. Or twice. Probably twice.",
				"You got it! Both of it! Is that what you lamplighters do all day? It's brilliant.",
				wanted("twice"));
		noticeAll(r, HARD, "se_threads", "Loose Ends", "young_odile",
				"Seam thread, gathered on patrol, and a slayer boss up there to pull the knot tight.",
				"That's a knot even time can't pick at. Thanks, stranger.",
				gather("seam_thread", 10), slayer("", 2, 1));
		notice(r, MEDIUM, "se_ticks", "Ticks", "young_odile",
				"Ticks keep winding the seam the wrong way. Stop a few on patrol before it's yesterday again.",
				"It's today! Still today! Good. I liked today.",
				hunt("tick", 12));
	}

	private static void frostbell() {
		String r = "frostbell";
		notice(r, MEDIUM, "fb_wanted_snowgrump", "Wanted: The Snowgrump", "tinsel",
				"A rimefang who hates bells, and Frostbell is mostly bells. Find it on patrol and teach it a carol.",
				"The Snowgrump hummed! I heard it! Just a bar or two, but I heard it!",
				wanted("snowgrump"));
		noticeAll(r, MEDIUM, "fb_crystals", "Crystals for the Tree", "tinsel",
				"Frost crystals for the big tree in the square, gathered on patrol, and some ice from the workshop up there.",
				"The tree's lit! Every crystal catching the light. Come and see it after dark.",
				gather("frost_crystal", 12), hitsIn(MINING, 120, "Glacial Cave"));
		noticeAny(r, BRUTAL, "fb_nightwatch", "The Longest Night", "tinsel",
				"Stand a Nightwatch in Frostbell, or, if the workshop's open up there, fish the frozen ponds till your fingers sing.",
				"Ho! The longest night, kept! That's a story for the fire, that is.",
				Deeds.nightwatches(r, 1), seaCreature(Rarity.RARE, 3, WINTER));
		notice(r, EASY, "fb_mites", "Ice Mites", "tinsel",
				"Ice mites in the bell ropes. Every time anyone rings, a mite falls on their head. Clear them on patrol.",
				"Ring-a-ding! Not a mite in sight. Somebody rang the big bell just to be sure.",
				hunt("ice_mite", 16));
	}
}
