package dev.softwarevault.lanternbound.game.content;

import static dev.softwarevault.lanternbound.game.content.Deeds.anyPatrols;
import static dev.softwarevault.lanternbound.game.content.Deeds.elites;
import static dev.softwarevault.lanternbound.game.content.Deeds.errand;
import static dev.softwarevault.lanternbound.game.content.Deeds.gather;
import static dev.softwarevault.lanternbound.game.content.Deeds.hardPatrols;
import static dev.softwarevault.lanternbound.game.content.Deeds.hunt;
import static dev.softwarevault.lanternbound.game.content.Deeds.nightwatches;
import static dev.softwarevault.lanternbound.game.content.Deeds.patrols;
import static dev.softwarevault.lanternbound.game.content.Deeds.wanted;
import static dev.softwarevault.lanternbound.game.content.QuestTable.notice;
import static dev.softwarevault.lanternbound.game.content.QuestTable.noticeAll;
import static dev.softwarevault.lanternbound.game.content.QuestTable.noticeAny;
import static dev.softwarevault.lanternbound.game.content.QuestTable.story;
import static dev.softwarevault.lanternbound.game.content.QuestTable.tale;
import static dev.softwarevault.lanternbound.game.quest.Goal.area;
import static dev.softwarevault.lanternbound.game.quest.Goal.commission;
import static dev.softwarevault.lanternbound.game.quest.Goal.dragon;
import static dev.softwarevault.lanternbound.game.quest.Goal.dungeon;
import static dev.softwarevault.lanternbound.game.quest.Goal.dungeonRank;
import static dev.softwarevault.lanternbound.game.quest.Goal.explore;
import static dev.softwarevault.lanternbound.game.quest.Goal.goldenGoblin;
import static dev.softwarevault.lanternbound.game.quest.Goal.hits;
import static dev.softwarevault.lanternbound.game.quest.Goal.hitsIn;
import static dev.softwarevault.lanternbound.game.quest.Goal.kuudra;
import static dev.softwarevault.lanternbound.game.quest.Goal.levelUp;
import static dev.softwarevault.lanternbound.game.quest.Goal.pests;
import static dev.softwarevault.lanternbound.game.quest.Goal.rareDrop;
import static dev.softwarevault.lanternbound.game.quest.Goal.seaCreature;
import static dev.softwarevault.lanternbound.game.quest.Goal.slayer;
import static dev.softwarevault.lanternbound.game.quest.Goal.soul;
import static dev.softwarevault.lanternbound.game.quest.Goal.trophy;
import static dev.softwarevault.lanternbound.game.quest.Goal.visit;
import static dev.softwarevault.lanternbound.game.quest.Goal.visitor;
import static dev.softwarevault.lanternbound.game.quest.Goal.xp;
import static dev.softwarevault.lanternbound.game.quest.Rank.BRUTAL;
import static dev.softwarevault.lanternbound.game.quest.Rank.EASY;
import static dev.softwarevault.lanternbound.game.quest.Rank.HARD;
import static dev.softwarevault.lanternbound.game.quest.Rank.IMPOSSIBLE;
import static dev.softwarevault.lanternbound.game.quest.Rank.MEDIUM;
import static dev.softwarevault.lanternbound.game.skyblock.Island.BACKWATER_BAYOU;
import static dev.softwarevault.lanternbound.game.skyblock.Island.CRIMSON_ISLE;
import static dev.softwarevault.lanternbound.game.skyblock.Island.CRYSTAL_HOLLOWS;
import static dev.softwarevault.lanternbound.game.skyblock.Island.DARK_AUCTION;
import static dev.softwarevault.lanternbound.game.skyblock.Island.DWARVEN_MINES;
import static dev.softwarevault.lanternbound.game.skyblock.Island.END;
import static dev.softwarevault.lanternbound.game.skyblock.Island.GALATEA;
import static dev.softwarevault.lanternbound.game.skyblock.Island.GARDEN;
import static dev.softwarevault.lanternbound.game.skyblock.Island.GOLEMFORGE;
import static dev.softwarevault.lanternbound.game.skyblock.Island.HUB;
import static dev.softwarevault.lanternbound.game.skyblock.Island.LOTUS_ATOLL;
import static dev.softwarevault.lanternbound.game.skyblock.Island.MINESHAFT;
import static dev.softwarevault.lanternbound.game.skyblock.Island.PARK;
import static dev.softwarevault.lanternbound.game.skyblock.Island.PRIVATE_ISLAND;
import static dev.softwarevault.lanternbound.game.skyblock.Island.RIFT;
import static dev.softwarevault.lanternbound.game.skyblock.Island.SAFARI;
import static dev.softwarevault.lanternbound.game.skyblock.Island.SPIDERS_DEN;
import static dev.softwarevault.lanternbound.game.skyblock.Island.TORRHUS;
import static dev.softwarevault.lanternbound.game.skyblock.Island.WINTER;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.ALCHEMY;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.CARPENTRY;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.COMBAT;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.ENCHANTING;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.FARMING;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.FISHING;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.FORAGING;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.HUNTING;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.MINING;

import dev.softwarevault.lanternbound.game.skyblock.SbEvent.Rarity;

/**
 * Act II: the Night Road, twelve hours under the world. The story quests walk the sun from
 * the Gloaming Stair to Daybreak Rim; the tales belong to the people you meet on the way;
 * the boards mix echo jobs with patrols, wanted posters and errands, so no two nights feel
 * like the same list of chores.
 */
final class NightQuests {
	private NightQuests() {
	}

	static void build() {
		mainStory();
		tales();
		gloaming();
		longtable();
		storybook();
		dreamsea();
		owlwood();
		midnight();
		gulf();
		nightmill();
		wolfhour();
		rimeglass();
		choir();
		daybreak();
	}

	// --- the story --------------------------------------------------------------------

	private static void mainStory() {
		story("st2_stars", "gloaming", MEDIUM, "Stars to See By", "gloam",
				"The sun can't walk the Night Road in the dark. Bring Gloam an echo, and he'll show you which end of the pole goes up.",
				xp(ENCHANTING, 0.08, 6000), hits(MINING, 500), xp(null, 0.24, 6000));
		story("st2_hinge", "gloaming", HARD, "A Rusty Hinge", "gloam",
				"The Old Hinge has rusted solid. Rust wants warmth and hard work: picks, anvils, the deep mines.",
				commission(8), xp(MINING, 0.15, 12000), xp(null, 0.4, 10000));
		story("st2_supper", "longtable", MEDIUM, "Supper of the Century", "ladle",
				"Mother Ladle hasn't a carrot to cook. Bring her something grown, caught or picked, and she'll make the supper of the century.",
				hits(FARMING, 2000), seaCreature(Rarity.COMMON, 20), hits(FORAGING, 600), xp(null, 0.3, 7500));
		story("st2_seconds", "longtable", HARD, "Seconds", "ladle",
				"If the first supper's ruined, you make seconds. Something good this time, with a bit of fight in it.",
				slayer("", 2, 2), seaCreature(Rarity.RARE, 3), xp(null, 0.44, 11000));
		story("st2_ink", "storybook", MEDIUM, "Ink for the Endings", "nan",
				"Nan Hush could write new endings, if she had ink. Real ink, the kind you get from doing, learning and making things.",
				xp(ENCHANTING, 0.1, 8000), xp(ALCHEMY, 0.12, 6000), xp(CARPENTRY, 0.15, 5000), xp(null, 0.32, 8000));
		story("st2_bedtime", "storybook", HARD, "Before the Big Bad", "nan",
				"When the stories end, the Big Bad comes. Get strong, and bring Nan one more echo for the ink. A big one.",
				levelUp(null, 1), dungeon(5, false, 2), xp(null, 0.52, 13000));
		story("st2_dreams", "dreamsea", MEDIUM, "What the Whale Dreams", "nell",
				"Lull the whale is having a bad dream. To see dreams, you fish for them. Cast a line up there and bring Nell what bites.",
				seaCreature(Rarity.UNCOMMON, 15), xp(FISHING, 0.1, 8000), trophy(0, 3), xp(null, 0.36, 9000));
		story("st2_lullaby", "dreamsea", HARD, "Bone-Deep Tired", "nell",
				"You can't lie down by the whale until you're properly tired. Do a long day's work up there first.",
				levelUp(null, 1), xp(null, 0.6, 15000));
		story("st2_hunt", "owlwood", HARD, "Hunters Give to Hunters", "talon",
				"Lady Talon wants proof you're a hunter before you face her. Hunt up in your world, properly.",
				xp(HUNTING, 0.12, 2000), slayer("wolf", 3, 2), hits(COMBAT, 800), xp(null, 0.56, 14000));
		story("st2_due", "owlwood", HARD, "The Hunter's Due", "talon",
				"A hunter always shares the catch. Hunt something worth the name, and the hollow tree will open.",
				slayer("", 3, 2), dragon("", 1), kuudra(1, 1), xp(null, 0.64, 16000));
		story("st2_paddle", "midnight", MEDIUM, "A Bidding Paddle", "twelve",
				"Paddles go to people who've found something worth having, up there in your world.",
				visitor(2, 3), rareDrop(1, 2), xp(null, 0.4, 10000));
		story("st2_after", "midnight", HARD, "Closing Time", "twelve",
				"Closing a market that's been open a thousand years takes a proper day's work, the feet-up kind.",
				levelUp(null, 1), xp(null, 0.68, 17000));
		story("st2_deep", "gulf", HARD, "Somewhere Dark", "sun",
				"The sun is frightened of the Gulf. Bring it a big echo, a deep one, from somewhere dark up there.",
				commission(10, DWARVEN_MINES, CRYSTAL_HOLLOWS, MINESHAFT), dungeon(5, false, 2), xp(null, 0.6, 15000));
		story("st2_strike", "gulf", HARD, "Striking One", "tock",
				"A thousand years of winding is a lot of winding. Do something long and patient up there, for Tock's watch.",
				seaCreature(Rarity.COMMON, 40), hits(FARMING, 8000), xp(null, 0.68, 17000));
		story("st2_mill", "nightmill", HARD, "Parts and Fuel", "grist",
				"The mill's seized solid. Grist needs ore and coal from up there: commissions if they've got them, hard digging if not.",
				commission(12), xp(MINING, 0.2, 20000), xp(null, 0.72, 18000));
		story("st2_shift", "nightmill", HARD, "Ingredients for a Morning", "grist",
				"Grain for the oven, timber for the loom. Farm and chop up there, then the big one starts.",
				xp(FARMING, 0.15, 15000), xp(FORAGING, 0.15, 15000), xp(null, 0.76, 19000));
		story("st2_worries", "wolfhour", HARD, "Wear the Worries Out", "fret",
				"You can't reason with a worry, but you can wear one out. Fight something up there, and win.",
				slayer("", 3, 2), dungeonRank("S", 4, 1), hits(COMBAT, 1200), xp(null, 0.8, 20000));
		story("st2_gift", "wolfhour", BRUTAL, "Everything I've Got", "shadow",
				"Your shadow can't come down. It'll send you everything it has instead: a whole new level of something, all at once.",
				levelUp(null, 1), xp(null, 1.2, 30000));
		story("st2_warm", "rimeglass", HARD, "Fuel for the Braziers", "hoar",
				"The sun is freezing. Old Hoar needs fuel from up there: a forge, a furnace, a hard day in the deep tunnels.",
				commission(10), kuudra(1, 1), xp(MINING, 0.2, 25000), xp(null, 0.84, 21000));
		story("st2_frost", "rimeglass", HARD, "The Right White", "hoar",
				"For a coat of frost-gold, Hoar needs the right white: snow and ice and the cold places up in your world.",
				seaCreature(Rarity.COMMON, 15, WINTER), hitsIn(MINING, 300, "Glacial Cave"), hits(MINING, 2500, MINESHAFT), xp(null, 0.88, 22000));
		story("st2_notes", "choir", MEDIUM, "Something to Sing About", "lark",
				"The frozen notes will only sing for something lovely. Something growing. Something green.",
				xp(FARMING, 0.1, 12000), xp(FORAGING, 0.1, 12000), visitor(0, 5), xp(null, 0.6, 15000));
		story("st2_rehearse", "choir", BRUTAL, "From the Top", "lark",
				"A thousand-year rehearsal takes everything the Maestro has and everything you have. Your very best day's work.",
				levelUp(null, 2), xp(null, 1.6, 40000));
		story("st2_last", "daybreak", BRUTAL, "Everything Warm", "sun",
				"One more echo, the biggest you've ever brought. Every bit of warm you can find, so the sun can climb.",
				levelUp(null, 2), dungeon(6, false, 3), kuudra(3, 2), xp(null, 2, 50000));
	}

	// --- tales on the Night Road ---------------------------------------------------------

	private static void tales() {
		tale("t_mote_1", "gloaming", MEDIUM, "Mote's Way Home", "mote",
				"Mote fell off the sky and got too sad to float. Something clever and sparkly from up there might light it up.",
				"I'm glowing! A bit! Come and look, come and look!",
				xp(ENCHANTING, 0.06, 5000));
		tale("t_mote_2", "gloaming", MEDIUM, "Up and Up", "mote",
				"Keep the dusk moths off the stair a while, and send Mote one more good echo. Then up it goes.",
				"I'm so light! Come quick, before I float off without saying goodbye!",
				hunt("duskmoth", 15), xp(null, 0.04, 20000));
		tale("t_crumb_1", "longtable", HARD, "A Knight Needs a Dragon", "crumb",
				"You can't be knighted until you've slain a dragon. Sir Crumb has looked under everything. Slay one up there and tell him.",
				"A DRAGON! You actually slew a dragon! Come and tell me EVERYTHING, giant!",
				dragon("", 1));
		tale("t_crumb_2", "longtable", MEDIUM, "Scaldwing the Teapot Dragon", "crumb",
				"A dragon of a more sensible size: a brass teapot that breathes steam, out in the valley on patrol nights.",
				"Slain! Well. You slew it. I shouted! Come back, we must discuss the feast!",
				wanted("teapot_dragon"));
		tale("t_crumb_3", "longtable", MEDIUM, "A Feast for a Knight", "crumb",
				"Every knighting needs a feast, and Mother Ladle needs something to cook. Bring her a harvest from up there.",
				"Ladle's cooking! There are pies! Come back and kneel, giant, it's time!",
				hits(FARMING, 1500), gather("silver_spoon", 6));
		tale("t_recipe_1", "longtable", MEDIUM, "Ladle's Lost Recipes", "hoot",
				"Hoot is secretly writing Mother Ladle a new recipe book. He needs things grown and things caught, from up there.",
				"Hoo! That's a whole chapter! Come back, quietly, quietly!",
				hits(FARMING, 1000), hits(FISHING, 30));
		tale("t_recipe_2", "longtable", EASY, "Secret Ingredients", "hoot",
				"Every good book needs secret ingredients: Kettlebell's dawn bread at the Night Mill, and Odile's honey bread at home.",
				"Both recipes! Hoo! Bring them back, the book's waiting!",
				errand("recipe:kettlebell", "Ask Kettlebell at the Night Mill for the dawn bread recipe"),
				errand("recipe:odile", "Ask Odile in Hearthstead for her honey bread recipe"));
		tale("t_nan_1", "storybook", HARD, "The Lamplighter's Story", "nan",
				"Nan Hush wants to write your story. A very long book takes a very long day's work, and a lot of ink.",
				"That's plenty of ink, dearie. Come and sit. Chapter one is waiting.",
				xp(null, 0.5, 12500));
		tale("t_nan_2", "storybook", EASY, "Six Lost Pages", "nan",
				"A gust took the first chapters all over the vale. Fetch back the six pages with you in them.",
				"All six! Bring them in before the wind changes its mind.",
				errand("lamp:page@storybook", 6, "Find the six pages blown about Storybook Vale"));
		tale("t_nan_3", "storybook", EASY, "How It Ends", "nan",
				"The sun is up. Now Nan needs to hear how it ends. Every bit.",
				"",
				errand("nan:ending", "Tell Nan Hush how the night ended"));
		tale("t_dream_1", "dreamsea", MEDIUM, "The Dreamcatcher", "nell",
				"Peek into every dream on the Sea of Sleep, all ten, then tell Nell. And bring a fish or two for the frame.",
				"There's my fish! Now, all ten dreams, mind. Come and tell me when you've peeked.",
				errand("dreamcatcher", "Peek into all ten dreams, then tell Nell"), hits(FISHING, 20));
		tale("t_talon_1", "owlwood", HARD, "Talon's Board: Silvermane", "talon",
				"A grey wolf who has bitten six hunters and Lady Talon herself. She runs with the patrol packs. Hunt up there too.",
				"Silvermane. I will miss her a little. Come back. There are more names on my board.",
				wanted("silvermane"), xp(HUNTING, 0.06, 800));
		tale("t_talon_2", "owlwood", HARD, "Talon's Board: Further Afield", "talon",
				"The Wick Witch on the Gloaming Stair, and Old Sleepless on the Sea of Sleep. Both on patrol nights.",
				"Two more names crossed off. You are becoming a problem for the beasts of the night.",
				wanted("wickwitch"), wanted("sleepless"));
		tale("t_talon_3", "owlwood", BRUTAL, "Talon's Board: The Worst Two", "talon",
				"The Biggest Bad in Storybook Vale, and the Last Bite down in the Gulf. Nobody has ever cleared the whole board.",
				"The whole board. Clear. Come back to the wood, hunter. I have something for you.",
				wanted("big_bad"), wanted("the_last_bite"));
		tale("t_sly_1", "midnight", MEDIUM, "Sly's Big Score", "sly",
				"Sly wants one of the Moon's silver shoes. Talk to the Moon in Storybook Vale, and get lucky up there while you're at it.",
				"You've got news. I can see it on your honest face. Come here.",
				errand("sly:moon", "Find out about the Moon's shoe, in Storybook Vale"), rareDrop(1, 1));
		tale("t_sly_2", "midnight", HARD, "The Second-Best Thief", "sly",
				"Velvet Paw is after the shoe, and after you. Catch her on patrol before she catches you, and keep your luck going.",
				"Velvet Paw's out of the game! Come back. We need to talk about the shoe. Business talk.",
				wanted("velvet_paw"), rareDrop(1, 2));
		tale("t_moth_1", "midnight", MEDIUM, "The First Fortune", "madame_moth",
				"I see a small man, made all of gold. You will meet him, and he will run. Up in your world.",
				"The cards knew. Come back, dear. The second card is warm.",
				goldenGoblin(1));
		tale("t_moth_2", "midnight", HARD, "The Second Fortune", "madame_moth",
				"I see something in your hands that should not be there. Something rare. Go and get lucky, dear.",
				"Lucky, lucky. Come and turn the last card. I'm a little afraid of it.",
				rareDrop(2, 1));
		tale("t_moth_3", "midnight", EASY, "The Third Fortune", "madame_moth",
				"The last card is the sun, rising. You have to walk to this one. Come back and tell me when it comes true.",
				"",
				errand("fortune:sunrise", "Walk the sun to morning, then tell Madame Moth"));
		tale("t_gulp_1", "gulf", MEDIUM, "Something for the Gulpling", "sun",
				"The Gulpling is very small with a very big tummy. Bits of foes from the Gulf patrols, and a fish or two from up there.",
				"It ate everything! It's purring. Come and see it purr.",
				gather("gulp_scale", 10), hits(FISHING, 25));
		tale("t_tock_1", "gulf", MEDIUM, "Tock's Lost Minutes", "tock",
				"Three of Tock's minutes fell out when the Gulp spat him out. Find them, and go fishing up there, which is all minutes.",
				"Tick, tick, tick! I can hear them coming! Bring them here!",
				errand("lamp:minute@gulf", 3, "Find Tock's three lost minutes in the Gulf"), hits(FISHING, 30));
		tale("t_union_1", "nightmill", MEDIUM, "Union Demands", "grist",
				"Biscuits for the tea break, farmed up there, and a word with Maestro Lark on the Choir Cliffs about a work song.",
				"Biscuits AND a song! The lads are beside themselves. Come and see.",
				hits(FARMING, 2000), errand("union:lark", "Ask Maestro Lark on the Choir Cliffs to sing for the mill"));
		tale("t_union_2", "nightmill", HARD, "A Day Off", "grist",
				"Bank some overtime: dig the cold deep tunnels up there, and hold the yard on two patrols so the lads go home early.",
				"Overtime banked! Day off approved! By me! Come and watch me be management.",
				hitsIn(MINING, 600, "Glacite Tunnels"), patrols("nightmill", 2));
		tale("t_fret_1", "wolfhour", MEDIUM, "The Worry Jar", "fret",
				"Fret wants to keep his worries in a jar. Catch some on patrol, and do something brave up there. Worries hate brave.",
				"They're in the jar! They're so small in there! Come and look at them!",
				hunt("worry", 15), slayer("", 2, 1));
		tale("t_fret_2", "wolfhour", EASY, "What If It's Fine?", "fret",
				"Fret is too frightened to ask the other Hours a question. Ask Gloam, Mother Ladle and Tock for him: what if it's fine?",
				"You asked them all? What did they say? No, wait. Yes. Tell me. Come and tell me.",
				errand("fret:gloam", "Ask Gloam on the Gloaming Stair"),
				errand("fret:ladle", "Ask Mother Ladle at the Long Table"),
				errand("fret:tock", "Ask Tock in the Gulf"));
		tale("t_hoar_1", "rimeglass", HARD, "Old Hoar's Portrait", "hoar",
				"Hoar wants to paint you, but you never sit still and Glasswing keeps smashing her windows. Fish quietly up there, and chase it off.",
				"Glasswing's gone and you've sat still! A miracle. Come to the big window, dear.",
				wanted("glasswing"), hits(FISHING, 40));
		tale("t_lark_1", "choir", MEDIUM, "Voices for the Choir", "lark",
				"Two owls who can sing: Hoot at the Long Table, and Lady Talon. Ask them, and bring something green to hum about.",
				"Two new voices! Bravo! Back to the cliffs, lamplighter, we must place them!",
				errand("choir:hoot", "Ask Hoot at the Long Table to sing"),
				errand("choir:talon", "Ask Lady Talon in Owlwatch Wood to sing"),
				hits(FARMING, 1500));
		// the sun's own tale: the sparks it lost at the top of the sky, scattered over the isles
		tale("t_sparks_1", "gloaming", HARD, "The Sun's Lost Sparks", "sun",
				"There's a spark deep under the ground, in a cave full of colours. Take the sun to it, and dig up there in the hollows.",
				"I can feel it! I'm a little more me. Talk to me, I know where the next one is.",
				errand("spark:lumen", "Bring the sun to Lumen in Prismdeep"), hits(MINING, 800, CRYSTAL_HOLLOWS));
		tale("t_sparks_2", "gloaming", EASY, "A Spark in a Kettle", "sun",
				"The next spark is close to home, in a kettle that has been very busy for a very long time.",
				"Odile's kettle! I knew it. Talk to me, there's another.",
				errand("spark:kettle", "Ask Odile in Hearthstead for the spark in her kettle"));
		tale("t_sparks_3", "gloaming", HARD, "A Coal Under the Ash", "sun",
				"Under ash, in a hall full of fire, somebody has been carrying a spark in their hands. Fight in the fire isle up there too.",
				"The coal! It waited for me all this time. Talk to me, there's one more.",
				errand("spark:brakka", "Ask Brakka in Cinder Reach for the coal she carries"), hits(COMBAT, 300, CRIMSON_ISLE));
		tale("t_sparks_4", "gloaming", EASY, "Hollis's Little Flame", "sun",
				"The last spark the sun can feel kept an old lamplighter alive for forty years. Hollis has gone home, to Odile's.",
				"That's all of them. All the ones that fell. Talk to me, {hero}. Please.",
				errand("spark:hollis", "Ask Hollis in Hearthstead for his little flame"));
	}

	// --- I. the Gloaming Stair --------------------------------------------------------------

	private static void gloaming() {
		String r = "gloaming";
		notice(r, EASY, "gl_moths", "Moths at the Posts", "gloam",
				"Dusk moths nibble the light off my posts as fast as I light them. Shoo them on patrol, would you?",
				"Not a nibble on the whole stair tonight. The posts look smug about it.",
				hunt("duskmoth", 15));
		notice(r, EASY, "gl_wicklings", "Underfoot", "gloam",
				"Wicklings. Little candle-things, always underfoot, always on fire. Clear a few off the steps.",
				"I walked the whole stair without treading on a single one. First time in a thousand years.",
				hunt("wickling", 20));
		notice(r, EASY, "gl_kindling", "Kindling", "gloam",
				"A star lights better with a bit of kindling under it. Chop some {place}.",
				"Lovely dry stuff. Smell that? That's a star waiting to happen.",
				hits(FORAGING, 300, PRIVATE_ISLAND).or(QuestTable.woods(300)));
		notice(r, MEDIUM, "gl_wicks", "Spare Wicks", "gloam",
				"Every post needs a wick, and wicks wear out. Gather star wicks on patrol; the lampwisps shed them.",
				"That's a year of wicks. Two, if nobody sneezes near the posts.",
				gather("star_wick", 12));
		noticeAll(r, MEDIUM, "gl_round", "The Lamplighter's Round", "gloam",
				"Walk the stair with me on patrol, twice, and bring back coal from the sky-town's mine. That's the whole job, really.",
				"Two rounds and a bag of coal. You'd make a fine star-lighter, if you ever get tired of the sun.",
				patrols(r, 2), hitsIn(MINING, 300, "Coal Mine"));
		notice(r, MEDIUM, "gl_stargaze", "Stargazing", "gloam",
				"Up in the sky-town you can see a lot of sky. Look at it from eight different places and tell me how my stars look.",
				"Eight places, and every one of them could see my stars? I might cry. I won't. I might.",
				explore(HUB, 8));
		noticeAll(r, MEDIUM, "gl_ceiling", "The Wizard's Ceiling", "gloam",
				"There's a tower up there with stars painted on the ceiling. Visit it, enchant something, and tell me if he got them right.",
				"He put the Little Lamp in the wrong corner? Typical wizard. Thank you for checking.",
				area("Wizard Tower"), xp(ENCHANTING, 0.06, 6000));
		noticeAll(r, MEDIUM, "gl_fair", "Lights on Strings", "gloam",
				"I've heard there's a fair up in the sky-town with lights on strings. Go and look, then help me hold the stair a night.",
				"Lights on STRINGS. Whatever will they think of next. Thank you for telling me.",
				area("Carnival"), patrols(r, 1));
		noticeAll(r, MEDIUM, "gl_borrowed", "Borrowed Light", "gloam",
				"The lampwisps are pinching light from the posts. Get it back on patrol, and send me a sparkly echo to top them up.",
				"Every post burning, and brighter than before. The wisps are sulking. Good.",
				hunt("lampwisp", 12), xp(ENCHANTING, 0.04, 4000));
		noticeAny(r, MEDIUM, "gl_rungs", "New Rungs", "gloam",
				"My ladder's lost three rungs and my pole's gone wobbly. Dig some stone or chop some timber up there, whichever you like.",
				"Look at that. Steady as a star. Well, steadier than most stars.",
				hits(MINING, 600), hits(FORAGING, 400));
		notice(r, HARD, "gl_posts", "Posts That Bite", "gloam",
				"Some of the old lampposts have forgotten what they're for and learned to bite. Put two of them out, gently.",
				"They're just lampposts again. Grumpy ones. That's all I ask of a lamppost.",
				elites(r, 2));
		notice(r, HARD, "gl_wanted", "Wanted: The Wick Witch", "gloam",
				"An old lamppost that learned to bite and then learned to like it. She comes out on patrol nights, cackling.",
				"No more cackling on my stair. I'll light a star for every hunter she bit.",
				wanted("wickwitch"));
		notice(r, HARD, "gl_long", "The Long Stair", "gloam",
				"On hard nights the whole stair needs walking, top to bottom. Two hard patrols. I'll keep the posts bright for you.",
				"Top to bottom, twice. My knees hurt just watching.",
				hardPatrols(r, 2));
		notice(r, BRUTAL, "gl_lastlamp", "Until the Last Lamp", "gloam",
				"Stand a Nightwatch on the stair. Nobody has, not since the sunset stuck. I'd like to see somebody try.",
				"You stood it. The whole night. I've lit a new star for you. That one, there. It's yours.",
				nightwatches(r, 1));
		notice(r, BRUTAL, "gl_newstar", "A New Star", "gloam",
				"Gain a whole skill level up there, any skill. I'll light a brand new star for it. I haven't lit a new one in ages.",
				"There she goes. A new star, right over the stair. I've named it after you. Don't tell anyone.",
				levelUp(null, 1));
	}

	// --- II. the Long Table -------------------------------------------------------------------

	private static void longtable() {
		String r = "longtable";
		notice(r, EASY, "lt_carrots", "Carrots, Please", "ladle",
				"Four thousand chairs and not a carrot in the pantry. Grow me some up there, dear. Anything orange.",
				"Carrots! And parsnips! And something purple I don't recognise! In the pot they go.",
				hits(FARMING, 800));
		notice(r, EASY, "lt_crumbs", "Sweeping Up", "hoot",
				"The crumblings get everywhere after supper. Sweep some up on patrol? With your sword. It's quicker.",
				"Hoo! Not a crumb on the cloth. Mother Ladle will think she did it herself.",
				hunt("crumbling", 20));
		notice(r, EASY, "lt_grumble", "Grumbleton's Complaint", "grumbleton",
				"The soup is terrible. I've had four bowls to make sure. Grow something in that Garden of yours I can complain about properly.",
				"Hmph. Acceptable. Barely. I'll have to have five bowls to be certain.",
				hits(FARMING, 600, GARDEN));
		notice(r, MEDIUM, "lt_jelly", "The Jelly Problem", "grumbleton",
				"The jelly moulds have got loose and they wobble at me. I don't like being wobbled at. Deal with them.",
				"Nothing has wobbled at me all evening. I almost miss it. I don't.",
				hunt("jelly_mold", 15));
		notice(r, MEDIUM, "lt_spoons", "Polishing the Silver", "hoot",
				"Silver spoons go missing faster than Hoot can lay them. Gather some on patrol. The spoonbats nick them.",
				"Every place laid! Hoo! Four thousand and two spoons. I've no idea where the two came from.",
				gather("silver_spoon", 12));
		notice(r, MEDIUM, "lt_bayou", "Fish on Friday", "ladle",
				"It's always Friday at the Long Table, dear. Fish the bayou up there for me.",
				"Lovely fresh fish. Well. Fresh-ish. It came a long way down.",
				hits(FISHING, 40, BACKWATER_BAYOU));
		notice(r, MEDIUM, "lt_guests", "Guests for Supper", "ladle",
				"Your Garden up there gets visitors, doesn't it? Treat them well. Six of them. Guests are guests, wherever they turn up.",
				"Six happy guests! You've a host's heart, dear. I could tell from the start.",
				visitor(0, 6));
		notice(r, MEDIUM, "lt_pests", "Garden Pests", "hoot",
				"Hoot hears your Garden up there has pests. Squash ten. Pests at a supper table are very bad manners.",
				"Ten! Hoo! Mannerless things. Good riddance.",
				pests(10));
		noticeAll(r, MEDIUM, "lt_washup", "The Washing Up", "grumbleton",
				"Somebody has to do the washing up. It isn't going to be me. Clear the valley on patrol so the owl can get to the sink.",
				"The owl's washing up. I'm supervising. It's a very important job, supervising.",
				patrols(r, 2), hits(FISHING, 20));
		noticeAll(r, HARD, "lt_feast", "The Big Feast", "ladle",
				"The biggest supper since the sunset stuck. I'll need a harvest, a catch, and a quiet valley to serve it in.",
				"Look at them all, eating. Look at them! Oh, I'm going to cry into the gravy.",
				hits(FARMING, 3000), hits(FISHING, 60), patrols(r, 1));
		notice(r, HARD, "lt_teapots", "Teapots With Tempers", "ladle",
				"The big teapots out in the valley have gone sour. Two of them, on patrol. Put them back on the hob where they belong.",
				"Two teapots, cooled off and behaving. Shall I be mother? I'll be mother.",
				elites(r, 2));
		notice(r, HARD, "lt_wanted", "Wanted: The Cutlery King", "crumb",
				"A spoonbat who wears a crown of forks and rules the valley's cutlery drawer. A tyrant! Tyrants must be toppled, giant!",
				"The Cutlery King is no more! The forks are free! I shouted the whole time, did you hear me?",
				wanted("cutlery_king"));
		notice(r, HARD, "lt_late", "The Late Sitting", "ladle",
				"Some guests come very late and very hungry. Hold the valley on two hard patrols while I keep the pot on.",
				"Everybody fed and nobody gobbled. That's a good sitting, that is.",
				hardPatrols(r, 2));
		notice(r, BRUTAL, "lt_festival", "Harvest Festival", "ladle",
				"A whole farming level, all at once. I'll make a harvest festival of it. We haven't had a festival in ten thousand years.",
				"A festival! Bunting! Hoot, get the bunting! What do you mean we haven't got bunting?",
				levelUp(FARMING, 1));
		notice(r, BRUTAL, "lt_midnight", "Midnight Feast", "hoot",
				"Stand a Nightwatch in the valley, and Hoot will bring you a midnight feast. It's the best kind of feast. Hoo.",
				"Midnight feast! Toast and jam and a very small cake. Shh. Don't tell Ladle about the cake.",
				nightwatches(r, 1));
	}

	// --- III. Storybook Vale -----------------------------------------------------------------

	private static void storybook() {
		String r = "storybook";
		notice(r, EASY, "sb_blots", "Blots on the Page", "nan",
				"Inkblots everywhere, dearie, spilling into the margins. Mop a few up on patrol before they ruin a good chapter.",
				"Clean pages! You could read them in the dark. Well, nearly.",
				hunt("inkblot", 15));
		noticeAll(r, EASY, "sb_library", "Library Hours", "nan",
				"There's a library in your sky-town, isn't there? Visit it for me, and learn a little something while you're there.",
				"Did they have any books about me? No? Well. They will, one day.",
				area("Library"), xp(ENCHANTING, 0.03, 3000));
		notice(r, EASY, "sb_moon", "Moonlight Errand", "moon",
				"Walk the vale at night and tell me if I'm still shining on it. I can never tell from up here.",
				"I was shining? On all of it? Oh, good. I worry I've gone dim.",
				patrols(r, 1));
		notice(r, MEDIUM, "sb_ink", "Ink for the Endings", "nan",
				"Endings take ink, and ink drops come off the inkblots when you catch them just right. Gather some on patrol.",
				"Look at all this ink. I could write a hundred endings. I might.",
				gather("ink_drop", 12));
		notice(r, MEDIUM, "sb_crows", "Paper Crows", "wenna",
				"The crows keep folding themselves out of my letters to Father. Unfold a few on patrol, please. I need my letters.",
				"My letters are letters again! One of them still caws a bit. I'm keeping that one.",
				hunt("paper_crow", 15));
		notice(r, MEDIUM, "sb_soldiers", "The Page Guard", "dauntless",
				"Page soldiers, from a war story nobody finished. They're still fighting. Somebody should tell them it's over.",
				"They've laid down their pencils. The war is over. Somebody finally told them.",
				hunt("page_soldier", 12));
		notice(r, MEDIUM, "sb_forest", "Into the Forest", "dauntless",
				"Every story has a dark forest in it. Yours is up in the sky, in the park. Walk in, chop your way out. Bravely!",
				"You came out the other side! That's how forests work, you know. I've only just learned that.",
				hits(FORAGING, 500, PARK));
		notice(r, MEDIUM, "sb_lamp", "Lighthouse Oil", "wenna",
				"The lighthouse lamp needs oil, and in my story oil comes from fish. Fishing's the same everywhere, isn't it?",
				"The lamp's lit! If Father's out there, he'll see it. Somebody's father will.",
				hits(FISHING, 30));
		noticeAll(r, MEDIUM, "sb_picnic", "Picnic in the Park", "wenna",
				"I've never had a picnic. Go and have one for me in the birch park up there, and bring back some wood for a fire.",
				"Was it nice? Was there jam? I've decided there was jam.",
				area("Birch Park"), hits(FORAGING, 300, PARK));
		noticeAll(r, MEDIUM, "sb_museum", "The Museum of Stories", "moon",
				"Your sky-town keeps a museum full of old things. Visit it, and find a little glowing soul somewhere. They glow like me.",
				"A little glowing soul. Oh, it's like looking in a very small mirror.",
				area("Museum"), soul(false, 1));
		notice(r, HARD, "sb_quills", "Grim Quills", "dauntless",
				"Grim quills write terrible things in the margins. Two of them stalk the hard nights. Let us face them together! You first.",
				"They write no more! I stood right behind you the whole time. Very bravely.",
				elites(r, 2));
		noticeAny(r, HARD, "sb_scary", "A Scary Story", "nan",
				"The big children want a really scary story. Go and have one up there, dearie: a tough slayer boss or a deep dungeon.",
				"Ooh, that gave me a shiver. The big children will love it. The little ones aren't allowed.",
				slayer("", 3, 1), dungeon(4, false, 1));
		notice(r, HARD, "sb_unfinished", "The Unfinished Ones", "nan",
				"On hard nights the half-written villains come out of their books. Walk the vale twice on a hard patrol and see them back in.",
				"All tucked back in. The villains too. Everybody gets tucked in, dearie, that's the rule.",
				hardPatrols(r, 2));
		notice(r, BRUTAL, "sb_longbook", "The Longest Book", "nan",
				"A whole level of enchanting, all at once. I'm writing the longest book in the vale and I need the magic to bind it.",
				"Bound and finished! Seven thousand pages. It's mostly about a goose.",
				levelUp(ENCHANTING, 1));
		notice(r, BRUTAL, "sb_lastpage", "The Last Page", "nan",
				"Stand a Nightwatch in the vale. Read every story to sleep, one after another, until the last page turns.",
				"Every story asleep. Do you hear that? A thousand books, snoring very softly.",
				nightwatches(r, 1));
	}

	// --- IV. the Sea of Sleep ------------------------------------------------------------------

	private static void dreamsea() {
		String r = "dreamsea";
		notice(r, EASY, "ds_lines", "Lines in the Water", "nell",
				"Cast a line up there, any water. I like to know the fish are still biting somewhere.",
				"Still biting! Good. A world where the fish still bite can't be too bad.",
				hits(FISHING, 40));
		notice(r, EASY, "ds_crabs", "Snore Crabs", "nell",
				"Snore crabs. They snore so loud they wake the dreams up. Settle a few on patrol, would you?",
				"Listen to that. Quiet as a held breath. The dreams are sleeping again.",
				hunt("snore_crab", 15));
		notice(r, EASY, "ds_bayou", "The Bayou Again", "nell",
				"The bayou up there reminds me of home. Fish it for me and tell me if the frogs still sing.",
				"Singing frogs. I knew it. Some things never change, thank goodness.",
				hits(FISHING, 25, BACKWATER_BAYOU));
		notice(r, MEDIUM, "ds_atoll", "The Lotus Atoll", "nell",
				"There's an atoll up there all over lotus flowers. Fish its water for something uncommon, and tell me what you dreamed.",
				"You dreamed of a teapot? Everybody dreams of teapots down here. It's a whole thing.",
				seaCreature(Rarity.UNCOMMON, 8, LOTUS_ATOLL));
		notice(r, MEDIUM, "ds_pearls", "Dream Pearls", "nell",
				"Dreams that sink go hard and round. Gather the pearls on patrol before the crabs eat them.",
				"Look at that one. Somebody dreamed about their gran. Lovely.",
				gather("dream_pearl", 12));
		notice(r, MEDIUM, "ds_walkers", "Sleepwalkers", "nell",
				"Sleepwalkers keep wandering off the jetty straight into the whale. Wake them on patrol. Gently, if you can.",
				"Twelve, woken and sent home. Lull's very grateful. He doesn't like being walked into.",
				hunt("sleepwalker", 12));
		notice(r, MEDIUM, "ds_jellies", "Jelly Season", "nell",
				"Dream jellies, floating up from the bottom. Pretty, but they sting the sleepers. Clear some on patrol.",
				"The water's clear. You can see all the way down to the dreams. Have a look. Don't fall in.",
				hunt("dream_jelly", 15));
		noticeAll(r, MEDIUM, "ds_lull", "A Song for Lull", "nell",
				"Lull the whale sleeps better with company. Sit up with him two nights on patrol, and fish while you wait.",
				"He's smiling. Whales don't smile, you say? This one does. Look.",
				patrols(r, 2), hits(FISHING, 20));
		noticeAny(r, MEDIUM, "ds_cold", "Cold Dreams", "nell",
				"When the workshop's open up there, fish the frozen ponds. When it's shut, fish anywhere. Cold dreams are the clearest.",
				"Crisp as a winter morning. I'll hang that one on the line.",
				seaCreature(Rarity.COMMON, 10, WINTER), hits(FISHING, 60));
		notice(r, HARD, "ds_trophy", "The One That Got Away", "nell",
				"Every fisher has a story about the one that got away. Bring me three trophy fish, {rarityup}, so you don't need one.",
				"Silver! And all three stayed caught. You'll never have to tell a sad fish story again.",
				trophy(1, 3));
		notice(r, HARD, "ds_deep", "Something From the Deep", "nell",
				"Down at the bottom of every sea is something rare. Reel up four sea creatures, {rarityup}, and I'll believe you've seen it.",
				"You've been to the bottom and come back. Most folk don't. Have a cup of tea.",
				seaCreature(Rarity.RARE, 4));
		notice(r, HARD, "ds_insomniacs", "Can't Sleep, Won't Sleep", "nell",
				"Insomniacs. They hate everyone who sleeps. Two of them prowl the hard nights. Send them off to bed.",
				"Off to bed and staying there. I've tucked them in myself. Tightly.",
				elites(r, 2));
		notice(r, HARD, "ds_rough", "Rough Water", "nell",
				"On hard nights the sea gets choppy with nightmares. Two hard patrols on the water and it'll settle.",
				"Flat calm. You could row to the edge of the world on that. Don't, mind.",
				hardPatrols(r, 2));
		notice(r, BRUTAL, "ds_master", "Master of Lines", "nell",
				"A whole fishing level, all at once. Then you can call yourself a fisher, and I'll call you one too.",
				"A fisher! Here, have my second-best hat. It's mostly holes, but they're good holes.",
				levelUp(FISHING, 1));
		notice(r, BRUTAL, "ds_watch", "The Sleepless Watch", "nell",
				"Stand a Nightwatch on the Sea of Sleep. Somebody has to stay awake so everybody else can sleep.",
				"You stayed awake the whole night through. Go on, have a lie down. You've earned the best dream on the sea.",
				nightwatches(r, 1));
	}

	// --- V. Owlwatch Wood ----------------------------------------------------------------------

	private static void owlwood() {
		String r = "owlwood";
		notice(r, EASY, "ow_tracks", "Tracks in the Moss", "rue",
				"Track something up in your world, properly, the hunter's way. Rue wants to know if you've got the knack.",
				"You've got the knack. Hare-brained, but the knack. Ha!",
				xp(HUNTING, 0.03, 300));
		notice(r, EASY, "ow_foxes", "Too Many Foxes", "burrow",
				"The nightfoxes are my cousins. They're very annoying cousins. Chase a few off on patrol? Not too hard.",
				"They've gone home sulking. Mum says thank you. Mum says it was about time.",
				hunt("nightfox", 15));
		notice(r, EASY, "ow_owlets", "Fledglings", "talon",
				"The owlets have taken to mobbing the patrols. They mean well. They mean it very loudly. Send them back to the nest.",
				"Back in the nest, all of them, and only a little cross about it.",
				hunt("owlet", 15));
		notice(r, MEDIUM, "ow_down", "Owl Down", "talon",
				"The hunters shed their down on purpose, for those who know where to look. Gather some on patrol.",
				"Good down. Soft. My hunters will sleep warm, which means they'll hunt warm.",
				gather("owl_down", 12));
		notice(r, MEDIUM, "ow_boars", "Bramble Boars", "rue",
				"Bramble boars charging through the camp again. Turn a dozen of them round on patrol before they flatten the tents.",
				"The tents are still standing! Mostly standing. Leaning, a bit. Standing enough.",
				hunt("bramble_boar", 12));
		noticeAll(r, MEDIUM, "ow_marsh", "The Moonglade", "talon",
				"Up in your world there's a marsh that glows like this wood. Walk in it, and bring back wood that grew there.",
				"Their trees smell like ours. Good. Somewhere up there is a wood worth hunting.",
				area("Moonglade Marsh"), xp(FORAGING, 0.04, 4000, GALATEA));
		notice(r, MEDIUM, "ow_game", "Big Game", "rue",
				"The safari up there has beasts the size of houses, I've heard. Hunt there. Tell me everything.",
				"The size of a HOUSE? I knew it. Burrow said I was making it up.",
				xp(HUNTING, 0.06, 600, SAFARI));
		notice(r, MEDIUM, "ow_perches", "Timber for Perches", "talon",
				"My hunters need new perches. Fell some timber {place}. Straight, mind. Owls are fussy.",
				"Straight as a dive. The hunters approve. They'll never say so.",
				hits(FORAGING, 600, PARK).or(hits(FORAGING, 600, GALATEA), hits(FORAGING, 600, TORRHUS)));
		notice(r, MEDIUM, "ow_share", "The Hunter's Share", "talon",
				"A hunter walks the wood every night, not just when it suits her. Three patrols. Bring the wood its share.",
				"Three nights. You walk like one of us now. Quieter, at least.",
				patrols(r, 3));
		notice(r, HARD, "ow_hounds", "Gloom on the Path", "talon",
				"Gloomhounds. Not hunters. Hunters share. Two of them run the hard nights. Run them out.",
				"Gone. The wood breathes easier. So do I.",
				elites(r, 2));
		noticeAll(r, HARD, "ow_moon", "The Hunter's Moon", "talon",
				"On the Hunter's Moon we hunt both worlds. A hard patrol here, and a proper hunt up there.",
				"Both worlds, one night. There aren't many who could. Fewer who would.",
				hardPatrols(r, 1), xp(HUNTING, 0.05, 600));
		notice(r, HARD, "ow_wolves", "Wolves of Your World", "talon",
				"Your world has wolves who lead packs. Bring down two of the big ones up there, and the wood will hear of it.",
				"The wood has heard. The wood is impressed. The wood is very hard to impress.",
				slayer("wolf", 3, 2));
		notice(r, BRUTAL, "ow_great", "The Great Hunt", "talon",
				"A whole hunting level, all at once. Then you may call yourself a hunter in my wood.",
				"Hunter. There. I said it. Don't make me say it twice.",
				levelUp(HUNTING, 1));
		notice(r, BRUTAL, "ow_night", "The Long Hunt", "talon",
				"Stand a Nightwatch in Owlwatch Wood. My hunters will watch. They'll pretend they aren't watching.",
				"They watched the whole night through. They're talking about you on every branch.",
				nightwatches(r, 1));
	}

	// --- VI. the Midnight Market -----------------------------------------------------------

	private static void midnight() {
		String r = "midnight";
		notice(r, EASY, "mm_hands", "Hands Off", "twelve",
				"Pickpockets in the crowd, lifting watches. At a market of hours, that's practically murder. Catch a dozen on patrol.",
				"Every watch back on its wrist. The market thanks you. The market is very formal about thanks.",
				hunt("pickpocket", 12));
		notice(r, EASY, "mm_lanterns", "Moths at the Lanterns", "madame_moth",
				"Lantern moths. My cousins. Distant cousins. Very distant. They crowd the stalls and eat the light. Shoo them.",
				"Thank you, dear. I'll send them a card. A very distant card.",
				hunt("lantern_moth", 15));
		noticeAll(r, EASY, "mm_errands", "An Account at Your Bank", "vesper",
				"Lord Vesper wishes to be introduced to your world's bank, and its community. He'd like to open an account. For an hour.",
				"Most obliging. I shall deposit the hour at once. One must think of the future.",
				area("Bank"), area("Community Center"));
		notice(r, MEDIUM, "mm_coins", "Small Change", "fizzle",
				"Midnight coins! They fall off everybody on patrol nights. Gather some for Fizzle's float. Fizzle always needs float.",
				"Float! Lovely float! Fizzle could hug you. Fizzle won't. Fizzle's sticky.",
				gather("midnight_coin", 15));
		notice(r, MEDIUM, "mm_masks", "Unmasked", "sly",
				"Amateurs in masks, robbing my marks before I get to them. Unprofessional. Teach a dozen of them some manners.",
				"Good. A market needs one thief, and one is plenty. I'm the one.",
				hunt("masker", 12));
		notice(r, MEDIUM, "mm_auction", "Going, Going", "twelve",
				"Attend a dark auction up in your world. I'd like to know how they do it up there. Professional curiosity.",
				"No clocks on their faces at all? How do they know when to stop bidding? Fascinating.",
				visit(DARK_AUCTION));
		noticeAll(r, MEDIUM, "mm_research", "Market Research", "fizzle",
				"Fizzle wants to know what the big markets up in your world look like. The alley with the bazaar, and the auction house.",
				"They sell EVERYTHING? Even hours? No? Ha! Fizzle's got them beat there.",
				area("Bazaar Alley"), area("Auction House"));
		notice(r, MEDIUM, "mm_closing", "Clearing the Riff-Raff", "vesper",
				"His Lordship would like the market cleared of riff-raff before the Night's agents arrive. Two patrols. Politely, if possible.",
				"Splendidly done. Hardly any riff-raff left. The rest I shall simply ignore.",
				patrols(r, 2));
		notice(r, HARD, "mm_doormen", "Doormen", "twelve",
				"Bouncers who've forgotten whose door they're guarding. Two of them, on the hard nights. Show them out.",
				"Shown out. Ever so politely. The door is very relieved.",
				elites(r, 2));
		notice(r, HARD, "mm_lucky", "Feeling Lucky", "madame_moth",
				"The cards say you're lucky this week. Prove the cards right. Two {drop} drops, up in your world.",
				"The cards were right. Of course they were. They're insufferable when they're right.",
				rareDrop(1, 2));
		notice(r, HARD, "mm_gold", "Gold, Running", "fizzle",
				"Fizzle's cousins up in your world run about made of gold. Catch two. Fizzle wants a cut. Family business.",
				"Gold! Running gold! Gizzle will be so jealous. Don't tell Gizzle. Tell Gizzle.",
				goldenGoblin(2));
		notice(r, HARD, "mm_afterhours", "After Hours", "twelve",
				"On hard nights the market stays open for customers you don't want. Two hard patrols, and I'll lock up.",
				"Locked up tight. Not a customer in sight. I could get used to closing.",
				hardPatrols(r, 2));
		notice(r, BRUTAL, "mm_bid", "The Highest Bid", "twelve",
				"{adrop} drop, from up there. The rarest lot I've ever seen. I'd auction it, but I'd never part with it.",
				"SOLD! To nobody. I'm keeping the memory of it. That's the only thing I don't sell.",
				rareDrop(3, 1));
		notice(r, BRUTAL, "mm_watch", "The Late, Late Market", "vesper",
				"Stand a Nightwatch in the market. His Lordship has never seen anyone stay up later than he does.",
				"Remarkable. You stayed up later than a moth. I am genuinely impressed. Don't let it go to your head.",
				nightwatches(r, 1));
	}

	// --- VII. the Gulf ----------------------------------------------------------------------

	private static void gulf() {
		String r = "gulf";
		notice(r, EASY, "gf_gloom", "Gloomlings", "tock",
				"Gloomlings everywhere, tick tock, little bits of dark that broke off the big dark. Sweep twenty off the path.",
				"Twenty! I counted. I count everything. It's my job.",
				hunt("gloomling", 20));
		notice(r, MEDIUM, "gf_nothing", "Nothing at All", "sun",
				"There's nothing out there, {hero}. I mean lots of Nothings. They're nibbling at my light. Can you shoo them?",
				"I feel all of me again! The Nothings have gone back to being nothing. That's their favourite thing.",
				hunt("nothing", 12));
		notice(r, MEDIUM, "gf_scales", "Cold Scales", "tock",
				"Gulp scales make the best watch-cases. Cold, hard, never tarnish. Gather a dozen on patrol for my spares.",
				"Twelve watch-cases' worth. I'll be on time for a thousand years. More, if I'm careful.",
				gather("gulp_scale", 12));
		notice(r, MEDIUM, "gf_eels", "Eels in the Dark", "tock",
				"Gulf eels, spitting at anybody who walks the path. Very rude. Very wet. Clear a dozen on patrol.",
				"Dry path, all the way across. I walked it twice just because I could.",
				hunt("gulf_eel", 12));
		notice(r, MEDIUM, "gf_edge", "The Edge of Everything", "sun",
				"Up in your world there's an island at the very edge of everything. Is it dark there too? Fight a while and tell me.",
				"Dark AND purple? Oh, I'd like to see that one day. From very far away.",
				hits(COMBAT, 300, END));
		notice(r, MEDIUM, "gf_hideout", "The Bruiser's Hideout", "tock",
				"I've heard of a hideout up at the edge of things, full of big brutes in robes. Thin them out. They sound untidy.",
				"Tidier! I like tidier. Tidier is almost as good as punctual.",
				hitsIn(COMBAT, 200, "Zealot Bruiser Hideout"));
		notice(r, MEDIUM, "gf_path", "Lighting the Path", "sun",
				"Walk the Gulf with me, twice, on patrol. I'll glow as hard as I can. You hit things.",
				"We did it! I glowed and you hit things. We make a good pair, don't we?",
				patrols(r, 2));
		notice(r, HARD, "gf_mouths", "Mouths", "sun",
				"The maws. Big mouths with nothing behind them. Two of them on the hard nights. They want to swallow me.",
				"They can't swallow anything now. I'm still a bit wobbly, but I'm all here.",
				elites(r, 2));
		notice(r, HARD, "gf_dragon", "Something Bigger", "tock",
				"There are dragons at the edge of your world, I'm told. Slay one. A clock likes to hear about big things.",
				"A whole dragon! I'll strike thirteen for that. Don't tell anyone. Thirteen's not allowed.",
				dragon("", 1));
		notice(r, HARD, "gf_down", "Down and Down", "tock",
				"Your world has catacombs that go down and down. Clear two runs for me, {floorup}.",
				"Deeper than the Gulf? I don't believe it. I do believe it. I don't want to.",
				dungeon(4, false, 2));
		notice(r, HARD, "gf_endermen", "Endermen", "sun",
				"The tall ones that don't like being looked at. Two of their big bosses, up there. I won't look. I promise.",
				"Did you look at them? I didn't look. I peeked. Just a little peek.",
				slayer("enderman", 2, 2));
		notice(r, HARD, "gf_darkest", "The Darkest Path", "tock",
				"On hard nights the Gulf gets darker than dark. Two hard patrols. I'll stand here and tick encouragingly.",
				"Tick! That was me ticking encouragingly. Did it help? It helped.",
				hardPatrols(r, 2));
		notice(r, BRUTAL, "gf_perfect", "A Perfect Run", "tock",
				"Two perfect runs in the deep catacombs: {rank} rank or better, {floorup}. Precision. I admire precision.",
				"Perfect. Both of them. I've adjusted my watch by you.",
				dungeonRank("S", 5, 2));
		notice(r, BRUTAL, "gf_watch", "One O'Clock, All Night", "tock",
				"Stand a Nightwatch in the Gulf. The darkest hour, all night long. I'll strike one every hour, for company.",
				"One! One! One! That's every hour of a night, struck. You were there for all of them.",
				nightwatches(r, 1));
	}

	// --- VIII. the Night Mill ---------------------------------------------------------------

	private static void nightmill() {
		String r = "nightmill";
		notice(r, EASY, "nm_coal", "Coal for the Furnace", "grist",
				"The furnace eats coal like the moles eat biscuits. Dig some up in your world's mines.",
				"That'll keep her roaring till Thursday. Union rules say I have to thank you. Thank you.",
				hits(MINING, 800, GOLEMFORGE, DWARVEN_MINES).or(hits(MINING, 800, CRYSTAL_HOLLOWS), hitsIn(MINING, 800, "Glacite Tunnels")));
		notice(r, EASY, "nm_bugs", "Bugs in the Works", "pim",
				"Cogbugs! In the gears! Again! Pim's not allowed to squash them, Pim's too little. You can squash them.",
				"All gone! Pim's going to tell everyone you're Pim's friend. Pim is telling everyone now.",
				hunt("cogbug", 20));
		notice(r, MEDIUM, "nm_gears", "Spare Gears", "grist",
				"A mill this old drops gears like leaves. Gather a dozen on patrol, before a mole tries to eat one.",
				"Twelve good gears. Pim tried to eat one anyway. Pim's fine.",
				gather("mill_gear", 12));
		notice(r, MEDIUM, "nm_steam", "Letting Off Steam", "weft",
				"Steam wisps keep blowing through the loom and tangling the fog. Clear a dozen, would you? My cousin would.",
				"The fog is weaving straight again. Vey would be proud. Don't tell her I said so.",
				hunt("steam_wisp", 12));
		notice(r, MEDIUM, "nm_flour", "Flour Everywhere", "kettlebell",
				"The flour got up and walked off again, love. It does that when the oven's too hot. Round up ten flour golems.",
				"Back in the sack, all of them. Mind, one of them's become quite a nice loaf.",
				hunt("flour_golem", 10));
		notice(r, MEDIUM, "nm_wheat", "Wheat for the Dawn Bread", "kettlebell",
				"Dawn bread wants wheat, and lots of it. Farm me a good harvest up there, love.",
				"Smell that? That's tomorrow morning, that is. In bread form.",
				hits(FARMING, 2000));
		notice(r, MEDIUM, "nm_timber", "Timber for the Loom", "weft",
				"The mist loom needs a new frame. Chop me some timber up in your world, nice and long.",
				"A lovely frame. The fog will come out ever so even now.",
				hits(FORAGING, 800));
		notice(r, MEDIUM, "nm_hours", "Union Hours", "grist",
				"Six commissions up in your world. Proper work, proper hours. The union's keeping a tally.",
				"Six, on the tally board. You'll be made a member if you're not careful.",
				commission(6));
		notice(r, MEDIUM, "nm_shift", "The Night Shift", "grist",
				"Two patrols round the yard while the lads work. Nobody works well with things trying to eat them.",
				"Not one mole eaten all shift. That's a record. I'm writing it on the wall.",
				patrols(r, 2));
		notice(r, HARD, "nm_shaft", "Down the Shaft", "weft",
				"Glacite makes the best loom weights. There's a cold shaft up in your world full of it. Dig deep.",
				"Heavy, cold and perfect. The loom's never hung so straight.",
				hits(MINING, 1500, MINESHAFT));
		notice(r, HARD, "nm_burrows", "Goblins in the Seams", "pim",
				"There are burrows up in your world full of goblins with pickaxes. Pim thinks they'd make good moles. Go and see.",
				"Pim was right! Pim is always right. Pim is right about this one, anyway.",
				hitsIn(MINING, 600, "Goblin Burrows"));
		notice(r, HARD, "nm_management", "Management", "pim",
				"The overseers keep telling everybody to work faster. Nobody hired them. They hired themselves! Fire two.",
				"Fired! Pim did a dance. Grist did a smaller dance. Grist doesn't dance.",
				elites(r, 2));
		notice(r, HARD, "nm_wanted", "Wanted: The Boss Cog", "grist",
				"The biggest overseer of the lot. He's got a top hat and a stopwatch and he times the tea breaks. Unforgivable.",
				"The Boss Cog's been made redundant. Union rules, page one. I've always wanted to use page one.",
				wanted("boss_cog"));
		notice(r, HARD, "nm_double", "Double Shift", "grist",
				"On hard nights the yard's crawling. Two hard patrols, and I'll put you down for overtime.",
				"Two hard shifts. You're owed a lot of tea. We'll pay you in tea.",
				hardPatrols(r, 2));
		notice(r, BRUTAL, "nm_level", "A Whole Level of Digging", "grist",
				"A whole mining level, up in your world, all at once. Then you can call yourself a miner. The moles will call you sir.",
				"Sir! They're calling you sir! I've never been called sir. I'm not jealous. I'm a bit jealous.",
				levelUp(MINING, 1));
		notice(r, BRUTAL, "nm_watch", "Making the Morning", "grist",
				"Stand a Nightwatch at the mill. The whole night through, while we make the morning. It takes all night. It always has.",
				"Morning's made and boxed. All night, and you never once complained. You'd make a terrible union rep.",
				nightwatches(r, 1));
	}

	// --- IX. the Fretting Fields -----------------------------------------------------------

	private static void wolfhour() {
		String r = "wolfhour";
		notice(r, EASY, "wh_catch", "Catch a Worry", "fret",
				"Little worries, loose in the fields. What if they get in the house? Catch fifteen on patrol. What if you can't? You can.",
				"Fifteen fewer worries! I only have about four thousand left. That's practically none.",
				hunt("worry", 15));
		notice(r, EASY, "wh_sleep", "A Good Night's Sleep", "fret",
				"Win three patrols, anywhere you like, and then rest knowing you did. That's how I'd do it. If I ever slept.",
				"Three! Now you can sleep. I'll stay up and worry for both of us. I don't mind. It's what I'm good at.",
				anyPatrols(3));
		notice(r, MEDIUM, "wh_whatifs", "What If Not?", "fret",
				"The what-ifs come at you from all sides. What if they never stop? Stop a dozen and we'll see.",
				"They stopped. What if they come back? They might. And you'll stop them again. Oh. That helps.",
				hunt("what_if", 12));
		notice(r, MEDIUM, "wh_crows", "Crows on the Fence", "fret",
				"Dread crows, sitting on every fence, staring at the house. Shoo a dozen. Please. They're making the fence nervous.",
				"The fence looks much more relaxed. So do I. A little. A pinch.",
				hunt("dread_crow", 12));
		notice(r, MEDIUM, "wh_stones", "Worry Stones", "fret",
				"If you turn a stone over enough times, it stops worrying. That's my theory. Gather a dozen on patrol and let's test it.",
				"I've turned this one over three thousand times. It's completely calm. The theory holds!",
				gather("worry_stone", 12));
		notice(r, MEDIUM, "wh_rift", "Somewhere Strange", "fret",
				"There's a place up in your world called the Rift. That's where the strangest worries go to live, I think. Fight a while there.",
				"It's strange there? Stranger than here? I knew it. I knew it and I worried about it.",
				hits(COMBAT, 150, RIFT));
		notice(r, MEDIUM, "wh_spiders", "Spiders Under the Bed", "fret",
				"Every worrier knows about spiders under the bed. Your world has a whole den of them. Fight them so I don't have to.",
				"No spiders under my bed tonight. I checked eleven times.",
				hits(COMBAT, 300, SPIDERS_DEN).or(QuestTable.arachne(300)));
		notice(r, MEDIUM, "wh_calm", "A Calm Night", "fret",
				"Two quiet patrols in the fields. Just two. Just to see what a calm night feels like. What if I don't like it?",
				"I liked it. I really did. I'm almost worried about how much.",
				patrols(r, 2));
		notice(r, HARD, "wh_doubts", "Second Thoughts", "fret",
				"Doubts. Big ones, the kind that call little worries to them. Two of them walk the hard nights. Send them packing.",
				"No doubt about it. You did it. I said that without worrying. Did you hear?",
				elites(r, 2));
		notice(r, HARD, "wh_wanted", "Wanted: What If Not", "fret",
				"The biggest what-if of all. It asks the one question you can't answer. Find it on patrol. Don't listen to it.",
				"You didn't listen! That's the secret, isn't it? You just don't listen. I'll practise.",
				wanted("what_if_not"));
		noticeAny(r, HARD, "wh_fire", "Brave in the Fire", "fret",
				"Something properly brave in the fire isle up there: a Kuudra, or one of the big blazes. I couldn't. You could.",
				"In the FIRE? On PURPOSE? You're the bravest person I know. You're the only person I know.",
				kuudra(1, 1), slayer("blaze", 2, 1));
		notice(r, HARD, "wh_tarantulas", "Tarantulas", "fret",
				"Two of the big spider bosses up there. The ones that make other spiders look small. I'll be under the table.",
				"Both of them? I came out from under the table to say well done. I'm going back under now.",
				slayer("spider", 3, 2));
		notice(r, HARD, "wh_three", "Three in the Morning", "fret",
				"Three in the morning is the worst time. Two hard patrols then, and the worst time gets a bit better.",
				"It's still three in the morning. But it's a better three in the morning. Thank you.",
				hardPatrols(r, 2));
		notice(r, BRUTAL, "wh_unworried", "Not Worried at All", "fret",
				"One big brave thing up there: a slayer boss, {tierup}. What if it goes wrong? It won't. What if it does? Go anyway.",
				"It didn't go wrong! It went RIGHT! Things can go right! Nobody told me!",
				slayer("", 4, 1));
		notice(r, BRUTAL, "wh_watch", "Till the Clock Moves", "fret",
				"Stand a Nightwatch in the fields. All of three o'clock, all night. I'll make tea. I'll make a lot of tea.",
				"The clock moved! It's quarter past! You held three in the morning off all night long.",
				nightwatches(r, 1));
	}

	// --- X. Rimeglass Mere ------------------------------------------------------------------

	private static void rimeglass() {
		String r = "rimeglass";
		notice(r, EASY, "rg_frostlings", "Frostlings", "hoar",
				"Frostlings hopping about on the ice, breaking my best frost. Fifteen of them, dear, on patrol.",
				"My frost is safe. Look at the patterns now. Like lace on a window.",
				hunt("frostling", 15));
		notice(r, EASY, "rg_warm", "Warm Hands", "hoar",
				"My brushes freeze to my fingers. Send me something warm from up there, from the mines. Anything with a bit of heat.",
				"Ahh. I can feel my fingers. All eight of them. That's all of them, dear.",
				hits(MINING, 500));
		notice(r, MEDIUM, "rg_moths", "Moths at the Window", "hoar",
				"Ice moths flutter at the windows and smudge my paintings. Fifteen of them, on patrol.",
				"Not a smudge. I'll paint you a moth on the window instead. A tidy one.",
				hunt("ice_moth", 15));
		notice(r, MEDIUM, "rg_crabs", "Glass Crabs", "hoar",
				"Glass crabs, scuttling across the mere, cutting tracks in my ice. A dozen, please, before they cut the whole lake in two.",
				"The ice is smooth as a mirror again. Look. There's you. There's me. There's the sun.",
				hunt("glass_crab", 12));
		notice(r, MEDIUM, "rg_lace", "Lace for the Windows", "hoar",
				"Rime lace, lifted off the ice whole. Gather a dozen on patrol and I'll hang it in every window.",
				"There. Every window dressed. The mere looks like a wedding.",
				gather("rime_lace", 12));
		notice(r, MEDIUM, "rg_glacite", "Glacite", "hoar",
				"I grind my whites from glacite. There's a cold shaft up in your world full of the stuff. Dig some, dear.",
				"The whitest white I've ever ground. I'll save it for the sun's coat.",
				hits(MINING, 1200, MINESHAFT));
		noticeAll(r, MEDIUM, "rg_palette", "A Painter's Palette", "hoar",
				"I'm tired of white. Send me colours from up there: something green from a field, and something brown from a tree.",
				"Green! Brown! I'd forgotten. I'm going to paint a tree. A green and brown tree. In the middle of winter.",
				hits(FARMING, 800), hits(FORAGING, 300));
		notice(r, MEDIUM, "rg_crossing", "Crossing the Mere", "hoar",
				"Walk the mere with me twice on patrol. The ice is safest when somebody's walking on it. Ice likes company.",
				"Not a crack. I told you, dear. Ice likes company.",
				patrols(r, 2));
		notice(r, HARD, "rg_knights", "Knights of the Mere", "hoar",
				"Rimeknights. They guard the ice from everyone, including me, and I MADE the ice. Two of them, on the hard nights.",
				"There. Now they guard it from no one, which is exactly who I'd like it guarded from.",
				elites(r, 2));
		noticeAny(r, HARD, "rg_ice", "Through the Ice", "hoar",
				"Fish through the ice at the workshop up there when it's open. When it's not, bring up three rare things from any water.",
				"What a catch. Cold, clear and rare. Like a good January.",
				seaCreature(Rarity.UNCOMMON, 10, WINTER), seaCreature(Rarity.RARE, 3));
		notice(r, HARD, "rg_tunnels", "The Glacite Tunnels", "hoar",
				"The tunnels up in your world, all ice and glacite. Dig through them, deep. I'd go myself, but I'd never come back up.",
				"Deep and cold and back again. You've got frost in your eyebrows. It suits you.",
				hitsIn(MINING, 800, "Glacite Tunnels"));
		notice(r, HARD, "rg_coldest", "The Coldest Night", "hoar",
				"On the hardest nights the whole mere wants to freeze solid. Two hard patrols to keep it moving.",
				"Still moving. Just. You've kept the coldest hour from freezing over.",
				hardPatrols(r, 2));
		noticeAll(r, BRUTAL, "rg_winter", "A Winter's Work", "hoar",
				"Twenty commissions up in your world, and one hard patrol on the mere. That's a winter's work, dear.",
				"A whole winter's work. Sit down. Have some soup. It's frozen, but it's soup.",
				commission(20), hardPatrols(r, 1));
		notice(r, BRUTAL, "rg_watch", "The Longest Frost", "hoar",
				"Stand a Nightwatch on the mere. All night, in the cold. I'll paint you while you do it. Hold still.",
				"Done! The whole night, and the whole portrait. You moved twice. I painted you twice.",
				nightwatches(r, 1));
	}

	// --- XI. the Choir Cliffs --------------------------------------------------------------

	private static void choir() {
		String r = "choir";
		notice(r, EASY, "ch_mute", "Mute Moths", "lark",
				"Mute moths settle on the singers and steal their voices. Fifteen of them, on patrol. Quietly! No. Loudly!",
				"Every voice back where it belongs! Listen to that warm-up. Glorious.",
				hunt("mute_moth", 15));
		notice(r, EASY, "ch_seed", "Birdseed", "pipit",
				"The sopranos need seed. Lots of seed. Farm some up there? Pipit will sing you something. Pipit sings everything.",
				"Seed! Pipit is singing about seed now. Pipit will be singing about seed for a week.",
				hits(FARMING, 1000));
		notice(r, MEDIUM, "ch_shrikes", "Shrikes", "cawdor",
				"Shrikes. They dive at the altos. A dozen of them, on patrol. Cawdor would do it himself. Cawdor is a baritone.",
				"Hrm. The altos are safe. The baritones were never in danger. Nobody dives at a baritone.",
				hunt("shrike", 12));
		notice(r, MEDIUM, "ch_stonefaces", "Stonefaces", "lark",
				"Stonefaces. Statues that refuse to sing and stare at anyone who does. Ten of them, please. Fortissimo!",
				"Ten stonefaces, gone. The cliffs feel much less judgemental.",
				hunt("stoneface", 10));
		notice(r, MEDIUM, "ch_quills", "Quills for the Score", "lark",
				"The score for the dawn chorus is nine thousand pages. I need quills. A dozen, gathered on patrol.",
				"Quills! I can finish the third movement! The third movement is mostly tweeting.",
				gather("lark_quill", 12));
		noticeAll(r, MEDIUM, "ch_plateau", "Melody's Plateau", "lark",
				"There's a plateau up in your world named after a melody. Visit it, and bring back some wood for new music stands.",
				"A plateau named after a melody! I'm going to have a plateau named after me. Just you wait.",
				area("Melody's Plateau"), hits(FORAGING, 400, PARK));
		notice(r, MEDIUM, "ch_perches", "New Perches", "cawdor",
				"The perches are splintering under the basses. Fell some timber up there. Sturdy timber. Bass timber.",
				"Hrm. Sturdy. Good. The basses are pleased. You can tell because they're humming lower.",
				hits(FORAGING, 800));
		notice(r, MEDIUM, "ch_marsh", "Marsh Songs", "pipit",
				"There's a glowing marsh up in your world. Pipit wants to know what the frogs sing there. Gather some wood and listen.",
				"Ribbit? They sing RIBBIT? Pipit is writing that down.",
				xp(FORAGING, 0.05, 6000, GALATEA));
		notice(r, MEDIUM, "ch_security", "Rehearsal Security", "lark",
				"Two patrols round the cliffs during rehearsal. I can't have anything interrupting the sopranos. They're very delicate.",
				"Not one interruption! We made it all the way to the key change!",
				patrols(r, 2));
		notice(r, HARD, "ch_silencers", "Silencers", "lark",
				"Silencers. The Hush's own pupils. Two of them stalk the hard nights. Get them off my cliff!",
				"Gone! And the sopranos hit the top note! I may faint. Catch me if I faint.",
				elites(r, 2));
		notice(r, HARD, "ch_wanted", "Wanted: The Stone Quiet", "cawdor",
				"A stoneface so old it's forgotten there was ever sound. It stands on the cliff edge on patrol nights. Move it.",
				"Hrm. Moved. The cliff edge sounds different now. Better.",
				wanted("stone_quiet"));
		notice(r, HARD, "ch_dress", "The Dress Rehearsal", "lark",
				"The dress rehearsal is on the hard nights. Two hard patrols, and we'll be ready for the morning.",
				"Ready! Utterly, gloriously ready! Bring on the sun!",
				hardPatrols(r, 2));
		notice(r, BRUTAL, "ch_chorus", "The Full Chorus", "lark",
				"A whole foraging level, all at once. Every bird on the cliff will sing a note for it. Every single one.",
				"Did you hear it? Every bird, one note each, all at once. That was for you.",
				levelUp(FORAGING, 1));
		notice(r, BRUTAL, "ch_watch", "Waiting for the Dawn", "lark",
				"Stand a Nightwatch on the cliffs. Somebody has to listen to the whole rehearsal, start to finish. It's very long.",
				"You heard the whole thing! Nobody's ever heard the whole thing. Not even me. I nod off at the oboes.",
				nightwatches(r, 1));
	}

	// --- XII. Daybreak Rim -----------------------------------------------------------------

	private static void daybreak() {
		String r = "daybreak";
		notice(r, EASY, "db_moths", "Nightmoths", "sun",
				"The nightmoths are trying to keep me from rising. Fifteen of them, {hero}. I'm nearly there.",
				"I can see the edge of the morning from here. Thank you. Nearly, nearly.",
				hunt("nightmoth", 15));
		notice(r, MEDIUM, "db_knights", "Dusk Knights", "sun",
				"Dusk knights guard the rim for her. They're not wicked, just loyal. A dozen of them, gently if you can.",
				"They've stood down. I think they're tired too. Everyone's been up all night.",
				hunt("dusk_knight", 12));
		notice(r, MEDIUM, "db_stars", "Falling Stars", "sun",
				"The last stars are falling off the sky. Catch a dozen before they land. They want to go back up. So do I.",
				"Back up where they belong. Gloam will be pleased. Tell Gloam.",
				hunt("falling_star", 12));
		notice(r, MEDIUM, "db_dust", "Dawn Dust", "sun",
				"There's pink dust on the rim, from the edge of the morning. Gather a dozen. I want to remember what it's like.",
				"It's warm. Feel it. That's me, a little bit, waiting.",
				gather("dawn_dust", 12));
		notice(r, MEDIUM, "db_warm", "Warm Up", "sun",
				"A little warmth from up there, {hero}. Any kind. Every bit helps, now.",
				"I felt that all the way through. I'm the warmest I've been in a thousand years.",
				xp(null, 0.05, 50000));
		notice(r, MEDIUM, "db_rim", "Holding the Rim", "sun",
				"Two patrols on the rim, so I can practise rising without anything grabbing me. Just a little bit of rising.",
				"I rose! A foot! A whole foot! Did you see?",
				patrols(r, 2));
		notice(r, HARD, "db_eclipse", "Eclipse Guards", "sun",
				"Two eclipse guards walk the hard nights. They stand in front of me so nobody can see me. Move them, please.",
				"I can see everyone again, and everyone can see me. That's the whole point of me, really.",
				elites(r, 2));
		notice(r, HARD, "db_wanted", "Wanted: The Last Eclipse", "sun",
				"The last eclipse there will ever be, if you catch it. It hides on the rim on patrol nights.",
				"The last one! There'll never be another! Oh, I feel much less nervous about tomorrow.",
				wanted("last_eclipse"));
		notice(r, HARD, "db_before", "Before the Dawn", "sun",
				"The hardest nights are right before the dawn. Two hard patrols on the rim. I'll be right here. Glowing.",
				"We held it. Right up to the edge. Now there's only the gate left.",
				hardPatrols(r, 2));
		noticeAll(r, BRUTAL, "db_light", "Every Kind of Light", "sun",
				"Every kind of light your world has: a slayer boss, {1tierup}, a catacomb, {2floorup}, and a Kuudra, {3tierup}.",
				"All of it! All the light there is! I think I could rise right now. Nearly.",
				slayer("", 4, 1), dungeon(6, false, 1), kuudra(2, 1));
		notice(r, BRUTAL, "db_watch", "The Last Watch", "sun",
				"Stand one last Nightwatch on the rim, {hero}. The last night there'll be for a while. Let's watch it together.",
				"That's the last of it. Every hour, kept. Now let's go and be morning.",
				nightwatches(r, 1));
		notice(r, IMPOSSIBLE, "db_brightest", "The Brightest Morning", "sun",
				"Eight skill levels up in your world, any skills. If you did that, I think I'd be the brightest morning there ever was.",
				"Look at me. LOOK at me. I'm the brightest morning there ever was. Because of you.",
				levelUp(null, 8));
	}
}
