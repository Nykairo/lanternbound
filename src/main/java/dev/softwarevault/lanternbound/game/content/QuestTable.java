package dev.softwarevault.lanternbound.game.content;

import static dev.softwarevault.lanternbound.game.quest.Goal.area;
import static dev.softwarevault.lanternbound.game.quest.Goal.burrows;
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
import static dev.softwarevault.lanternbound.game.quest.Goal.petDrop;
import static dev.softwarevault.lanternbound.game.quest.Goal.rareDrop;
import static dev.softwarevault.lanternbound.game.quest.Goal.seaCreature;
import static dev.softwarevault.lanternbound.game.quest.Goal.slayer;
import static dev.softwarevault.lanternbound.game.quest.Goal.soul;
import static dev.softwarevault.lanternbound.game.quest.Goal.trophy;
import static dev.softwarevault.lanternbound.game.quest.Goal.visit;
import static dev.softwarevault.lanternbound.game.quest.Goal.visitor;
import static dev.softwarevault.lanternbound.game.quest.Goal.wander;
import static dev.softwarevault.lanternbound.game.quest.Goal.xp;
import static dev.softwarevault.lanternbound.game.quest.Goal.xpFixed;
import static dev.softwarevault.lanternbound.game.quest.Rank.BRUTAL;
import static dev.softwarevault.lanternbound.game.quest.Rank.EASY;
import static dev.softwarevault.lanternbound.game.quest.Rank.HARD;
import static dev.softwarevault.lanternbound.game.quest.Rank.IMPOSSIBLE;
import static dev.softwarevault.lanternbound.game.quest.Rank.MEDIUM;
import static dev.softwarevault.lanternbound.game.skyblock.Island.BACKWATER_BAYOU;
import static dev.softwarevault.lanternbound.game.skyblock.Island.CRIMSON_ISLE;
import static dev.softwarevault.lanternbound.game.skyblock.Island.CRYSTAL_HOLLOWS;
import static dev.softwarevault.lanternbound.game.skyblock.Island.DEEP_CAVERNS;
import static dev.softwarevault.lanternbound.game.skyblock.Island.DWARVEN_MINES;
import static dev.softwarevault.lanternbound.game.skyblock.Island.END;
import static dev.softwarevault.lanternbound.game.skyblock.Island.FARMING_ISLANDS;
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
import static dev.softwarevault.lanternbound.game.skyblock.Skill.TAMING;

import java.util.Map;

import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.quest.Goal;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.Quests;
import dev.softwarevault.lanternbound.game.quest.Rank;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent.Rarity;

/**
 * Every quest in the game.
 *
 * <p>How the ranks are pitched (targets that say "scale" follow your SkyBlock skill
 * level, so a quest is about as much work at level 10 as at level 45):
 * <ul>
 * <li>Easy: a short session, 10 to 20 minutes.</li>
 * <li>Medium: most of an evening's sitting, 30 to 60 minutes.</li>
 * <li>Hard: a few hours, or one tough thing done well.</li>
 * <li>Brutal: a full skill level, or a long grind at endgame content.</li>
 * <li>Impossible: weeks. Several levels, top-tier bosses, perfect dungeon scores.</li>
 * </ul>
 * Story quests always offer a plain "any skill" option so nobody gets stuck because
 * they can't reach some island yet.
 */
public final class QuestTable {
	private static Quests q;

	private QuestTable() {
	}

	/** One at a time: the tables fill a shared list while they are read. */
	public static synchronized Quests build() {
		q = new Quests();
		story();
		hearthstead();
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
		stillcourt();
		coop();
		OddJobs.build();
		NightQuests.build();
		SagaQuests.build();
		Festivities.build();
		Quests done = q;
		q = null;
		return done;
	}

	/** Each region's own crafting material, paid out on top for the harder notices. */
	private static final Map<String, String> MATERIAL = Map.ofEntries(
			Map.entry("hearthstead", "honey_bread"), Map.entry("lanternvale", "wisp_dust"), Map.entry("haybarrow", "straw_twine"),
			Map.entry("whisperwood", "bark_chip"), Map.entry("lunewild", "moon_silk"), Map.entry("silkthorn", "spider_silk"),
			Map.entry("anvilheart", "ore_chunk"), Map.entry("prismdeep", "prism_shard"), Map.entry("mirefen", "mire_scale"),
			Map.entry("cinder", "ember_core"), Map.entry("ossuary", "old_bone"), Map.entry("starfall", "star_glass"),
			Map.entry("seam", "seam_thread"), Map.entry("frostbell", "frost_crystal"),
			Map.entry("gloaming", "star_wick"), Map.entry("longtable", "silver_spoon"), Map.entry("storybook", "ink_drop"),
			Map.entry("dreamsea", "dream_pearl"), Map.entry("owlwood", "owl_down"), Map.entry("midnight", "midnight_coin"),
			Map.entry("gulf", "gulp_scale"), Map.entry("belly", "gulp_scale"), Map.entry("nightmill", "mill_gear"),
			Map.entry("wolfhour", "worry_stone"), Map.entry("rimeglass", "rime_lace"), Map.entry("choir", "lark_quill"),
			Map.entry("daybreak", "dawn_dust"));

	/**
	 * Hard notices and up also pay in the region's material, so a long job feeds the smithy
	 * too. Brutal and Impossible ones add echo crates on top.
	 */
	private static QuestDef.Builder spoils(QuestDef.Builder b, String region, Rank rank) {
		int tier = rank.ordinal() - HARD.ordinal();
		if (tier < 0) {
			return b;
		}
		String material = MATERIAL.get(region);
		if (material != null) {
			b.item(material, 2 + tier * 2);
		}
		int crates = material == null ? tier + 1 : tier;
		if (crates > 0) {
			b.item("echo_crate", crates);
		}
		return b;
	}

	/**
	 * Down on the Night Road the work is heavier and the levels longer, so notices there pay
	 * more: ten percent for every level the place sits past forty. Up in the isles, nothing changes.
	 */
	static float pay(String region) {
		int level = Regions.get(region).level();
		return level <= 43 ? 1f : 1f + (level - 40) * 0.1f;
	}

	/** Jobs done entirely down here already pay in loot and fights, so they give half the experience. */
	private static float deedShare(Goal... goals) {
		for (Goal g : goals) {
			if (g.kind != Goal.Kind.DEED) {
				return 1f;
			}
		}
		return 0.5f;
	}

	private static QuestDef finish(QuestDef.Builder b, String region, Rank rank, float more, String id, String giver, String thanks,
			Goal... goals) {
		float m = more * pay(region);
		b.exp(Math.round(rank.exp * m * deedShare(goals))).glimmers(Math.round(rank.glimmers * m));
		b.thanks(thanks != null ? thanks : Thanks.line(giver, id));
		return spoils(b, region, rank).build();
	}

	private static void board(String region, Rank rank, String id, String title, String giver, String text, Goal goal) {
		notice(region, rank, id, title, giver, text, null, goal);
	}

	private static void boardAny(String region, Rank rank, String id, String title, String giver, String text, Goal... goals) {
		noticeAny(region, rank, id, title, giver, text, null, goals);
	}

	private static void boardAll(String region, Rank rank, String id, String title, String giver, String text, Goal... goals) {
		noticeAll(region, rank, id, title, giver, text, null, goals);
	}

	/** One job, and what the one who asked says when the echo of it comes down. */
	/** For quest lists in other files that build their own definitions. */
	static void add(QuestDef def) {
		q.add(def);
	}

	static void notice(String region, Rank rank, String id, String title, String giver, String text, String thanks, Goal goal) {
		q.add(finish(QuestDef.board(id, region, rank, title).giver(giver).text(text).goal(goal), region, rank, 1f, id, giver, thanks, goal));
	}

	/** Any one of several ways to do the job. */
	static void noticeAny(String region, Rank rank, String id, String title, String giver, String text, String thanks, Goal... goals) {
		q.add(finish(QuestDef.board(id, region, rank, title).giver(giver).text(text).either(goals), region, rank, 1f, id, giver, thanks, goals));
	}

	/** An errand with several parts, all of them needed. Pays a little more than a one-part job. */
	static void noticeAll(String region, Rank rank, String id, String title, String giver, String text, String thanks, Goal... goals) {
		QuestDef.Builder b = QuestDef.board(id, region, rank, title).giver(giver).text(text);
		for (Goal g : goals) {
			b.goal(g);
		}
		q.add(finish(b, region, rank, 1 + 0.15f * (goals.length - 1), id, giver, thanks, goals));
	}

	/**
	 * Part of someone's own story. Every part is needed, and what they give you for it comes
	 * from the story itself, so the quest only pays in experience and glimmers.
	 */
	static void tale(String id, String region, Rank rank, String title, String giver, String text, String thanks, Goal... goals) {
		QuestDef.Builder b = QuestDef.tale(id, region, rank, title).giver(giver).text(text);
		for (Goal g : goals) {
			b.goal(g);
		}
		float m = (1.2f + 0.15f * (goals.length - 1)) * pay(region);
		q.add(b.exp(Math.round(rank.exp * m * deedShare(goals))).glimmers(Math.round(rank.glimmers * m)).thanks(thanks).build());
	}

	static void story(String id, String region, Rank rank, String title, String giver, String text, Goal... options) {
		// the Night Road's story quests grow a little with the hours, four percent a level past forty
		int level = Regions.get(region).level();
		float m = level <= 43 ? 1f : 1f + (level - 40) * 0.04f;
		q.add(QuestDef.story(id, region, rank, title).giver(giver).text(text).either(options)
				.exp(Math.round(rank.exp * 1.6f * m)).glimmers(Math.round(rank.glimmers * 2 * m)).build());
	}

	private static void coop(String id, Rank rank, String title, String text, Goal goal) {
		q.add(QuestDef.coop(id, "lanternvale", rank, title).giver("brin").text(text).goal(goal)
				.exp(Math.round(rank.exp * 1.4f)).build());
	}

	private static void coopAll(String id, Rank rank, String title, String text, Goal... goals) {
		QuestDef.Builder b = QuestDef.coop(id, "lanternvale", rank, title).giver("brin").text(text);
		for (Goal g : goals) {
			b.goal(g);
		}
		q.add(b.exp(Math.round(rank.exp * (1.4f + 0.15f * (goals.length - 1)))).build());
	}

	// --- the same job, somewhere tougher -----------------------------------------------

	/** Fighting the restless, from the crypts of the sky-town to the tombs under the fire isle. */
	static Goal[] tombs(int count) {
		return new Goal[] {hitsIn(COMBAT, count, "Crypts"), hitsIn(COMBAT, count, "Void Sepulture"), hitsIn(COMBAT, count, "Smoldering Tomb", "Forgotten Skull")};
	}

	/** Keeping some place quiet, further and further out. */
	static Goal[] wilds(int count) {
		return new Goal[] {hits(COMBAT, count, SPIDERS_DEN), hits(COMBAT, count, END), hits(COMBAT, count, CRIMSON_ISLE)};
	}

	static Goal arachne(int count) {
		return hitsIn(COMBAT, count, "Arachne's Burrow", "Arachne's Sanctuary");
	}

	static Goal[] woods(int count) {
		return new Goal[] {hits(FORAGING, count, PARK), hits(FORAGING, count, GALATEA), hits(FORAGING, count, TORRHUS)};
	}

	static Goal[] stone(int count) {
		return new Goal[] {hits(MINING, count, DEEP_CAVERNS), hits(MINING, count, DWARVEN_MINES), hits(MINING, count, CRYSTAL_HOLLOWS),
				hitsIn(MINING, count, "Glacite Tunnels")};
	}

	// --- the main story ---------------------------------------------------------------

	private static void story() {
		story("st_first_echo", "hearthstead", EASY, "The First Echo", "odile",
				"Your shadow lives up in the sky-world. Whatever it does up there rings down here. Go and do anything at all.",
				xpFixed(null, 150));
		story("st_hum", "lanternvale", EASY, "The Humming", "tamsin",
				"Lanternvale hums at night and nobody will say why. Brin thinks the graveyard. Have your shadow poke around.",
				hits(COMBAT, 30, HUB).or(tombs(30)), xp(null, 0.01, 300));
		story("st_bell", "lanternvale", MEDIUM, "A Bell With No Rope", "brin",
				"Something under the graveyard rings a bell that isn't there. Thin out the restless dead so we can get close.",
				slayer("zombie", 1, 1), hits(COMBAT, 120, HUB).or(tombs(120)), xp(null, 0.02, 600));
		story("st_seasons", "haybarrow", EASY, "Out of Season", "tuck",
				"The fields have been stuck in the same week since spring. Bring me the feeling of a real harvest.",
				xp(FARMING, 0.03, 800, FARMING_ISLANDS, GARDEN), visitor(0, 3), xp(null, 0.015, 800));
		story("st_burlap", "haybarrow", MEDIUM, "A Scarecrow's Wish", "burlap",
				"I'd like to scare something properly, just once. Up there, there are pests. Squash a few for me.",
				pests(8), xp(FARMING, 0.08, 3000), xp(null, 0.025, 1200));
		story("st_roots", "whisperwood", MEDIUM, "Listening to Roots", "sable",
				"The trees are forgetting their own names. Fell some wood up there and the echo of it might jog them.",
				xp(FORAGING, 0.06, 2000, PARK), hits(FORAGING, 200), xp(null, 0.03, 1500));
		story("st_memory", "whisperwood", MEDIUM, "Grandmother's Memory", "grandmother",
				"Something gnaws my roots in the dark. Hunt for me, little one, and I will remember for you.",
				slayer("wolf", 1, 2), hits(COMBAT, 150, PARK).or(hits(COMBAT, 150, END), hits(COMBAT, 150, CRIMSON_ISLE)), xp(null, 0.04, 2000));
		story("st_threads", "silkthorn", MEDIUM, "Loose Threads", "nix",
				"Mother sealed the hollow with silk and won't let anyone out. If the spiders up there calm down, maybe she will too.",
				hits(COMBAT, 150, SPIDERS_DEN).or(arachne(150)), slayer("spider", 1, 2), xp(null, 0.05, 2500));
		story("st_matron", "silkthorn", HARD, "The Matron's Fear", "nix",
				"She's afraid of the grey. Show her we can stand up to things. Big things. Many of them.",
				slayer("spider", 2, 3), hits(COMBAT, 400, SPIDERS_DEN).or(arachne(400)), xp(null, 0.08, 4000));
		story("st_cold", "anvilheart", MEDIUM, "A Cold Hearth", "orrin",
				"The great forge went out and I hid it from my people. Dig for me in the sky-mines. Every echo warms it a little.",
				commission(4), xp(MINING, 0.06, 3000, GOLEMFORGE, DEEP_CAVERNS, DWARVEN_MINES, MINESHAFT), xp(null, 0.06, 3000));
		story("st_ore", "anvilheart", HARD, "Ore for the Heart", "delva",
				"The King means well, but a forge eats ore, not speeches. Bring the echoes of a proper shift.",
				commission(12), xp(MINING, 0.25, 15000), xp(null, 0.12, 6000));
		story("st_sound", "mirefen", MEDIUM, "The Sound Under Water", "marigold",
				"Guests keep wading into the mire to sleep. Something rings down there. Fish up whatever is listening.",
				seaCreature(Rarity.COMMON, 15, BACKWATER_BAYOU, LOTUS_ATOLL), xp(FISHING, 0.08, 4000), xp(null, 0.07, 4000));
		story("st_chime", "mirefen", HARD, "The Drowned Chime", "coil",
				"I ferried that bell here long ago. To fetch it back you'll need a line that has pulled up something rare.",
				seaCreature(Rarity.RARE, 5), xp(FISHING, 0.25, 15000), xp(null, 0.16, 8000));
		story("st_accord", "cinder", HARD, "Two Peoples", "sel",
				"Brakka's clans and my archivists only agree on one thing: the other side is to blame. Earn both of their respect.",
				slayer("blaze", 1, 3), trophy(0, 5), hits(COMBAT, 400, CRIMSON_ISLE), xp(null, 0.2, 10000));
		story("st_flame", "cinder", HARD, "The Last Flame", "brakka",
				"The deep thing wakes. Up in the sky they fight something like it. Show me you can stand against fire.",
				kuudra(1, 1), slayer("blaze", 2, 3), xp(null, 0.28, 14000));
		story("st_rest", "ossuary", HARD, "The Lamplighters' Rest", "ashlo",
				"The old lamplighters sleep below. The door opens only for someone who has walked a catacomb or three.",
				dungeon(3, false, 3), dungeonRank("A", 1, 2), xp(null, 0.32, 16000));
		story("st_sigil", "ossuary", HARD, "The Warden's Sigil", "ashlo",
				"The Warden will test you. Go deeper first, and come back with something to be proud of.",
				dungeon(5, false, 3), dungeonRank("S", 3, 1), xp(null, 0.4, 20000));
		story("st_rim", "starfall", HARD, "Where Light Leaks", "quenna",
				"The rim is cracking and the light drips out into nothing. Echoes from the sky's own edge might seal it.",
				dragon("", 1), slayer("enderman", 1, 2), hits(COMBAT, 300, END), xp(null, 0.44, 22000));
		story("st_seam", "seam", HARD, "A Tear in Time", "young_odile",
				"You know me? Funny. I don't know you yet. Help me find the loose ends of this place before it unravels.",
				slayer("vampire", 1, 2), soul(true, 3), xp(null, 0.5, 25000));
		story("st_stitch", "seam", HARD, "Stitches", "young_odile",
				"One more knot to tie and the needle is ready. The rift up there has more loose ends than we do.",
				soul(true, 5), slayer("vampire", 2, 2), xp(null, 0.6, 30000));
		story("st_sunset", "stillcourt", BRUTAL, "One Sunset Long", "ama",
				"He has held this evening for a thousand years. Bring enough light to let it end. All of it.",
				levelUp(null, 2), xp(null, 1, 50000), dungeon(6, false, 3), kuudra(2, 2));

		// side stories
		story("st_moon", "lunewild", MEDIUM, "The Moonlit Hunt", "ysolde",
				"The Moonhart has stopped running. Something's wrong with it. Hunt and forage under that strange sky for me.",
				xp(HUNTING, 0.06, 500, GALATEA, TORRHUS, SAFARI), xp(FORAGING, 0.06, 3000, GALATEA), xp(null, 0.04, 2000));
		story("st_prism", "prismdeep", HARD, "Light Split Seven Ways", "lumen",
				"I am a little bit of light that got lost down here. The heart of these caves is splitting. Mine its echoes.",
				commission(10, CRYSTAL_HOLLOWS), xp(MINING, 0.2, 10000, CRYSTAL_HOLLOWS), xp(null, 0.24, 12000));
		story("st_frost", "frostbell", MEDIUM, "The Bell That Sleeps", "tinsel",
				"Frostbell only wakes when the sky has a winter. Visit the frozen workshop up there, or bring me cold work.",
				visit(WINTER), seaCreature(Rarity.COMMON, 10, WINTER), xp(null, 0.06, 3000));
	}

	// --- board quests -----------------------------------------------------------------

	private static void hearthstead() {
		String r = "hearthstead";
		board(r, EASY, "hs_garden", "Odile's Window Box", "odile",
				"Grow anything at all {place}. Odile wants to know it still works.",
				xp(FARMING, 0.02, 300, PRIVATE_ISLAND).or(xp(FARMING, 0.02, 300, GARDEN)));
		board(r, EASY, "hs_chop", "Kindling", "odile",
				"Chop a little wood {place}. The echoes keep the cottage warm.", hits(FORAGING, 40, PRIVATE_ISLAND).or(woods(40)));
		board(r, EASY, "hs_dig", "Pip's Pebbles", "pip",
				"Pip likes shiny echoes. Mine a few blocks {place}.", hits(MINING, 60));
		board(r, MEDIUM, "hs_brew", "Sweet Steam", "odile",
				"Brew something up there. Odile swears potions smell different when they echo.", xp(ALCHEMY, 0.08, 1500));
		board(r, MEDIUM, "hs_enchant", "Glow in the Dark", "odile",
				"Enchant things until the echo hums. Lanterns like that kind of light.", xp(ENCHANTING, 0.06, 2000));
		board(r, HARD, "hs_tame", "Friends of Many Shapes", "pip",
				"Pip thinks every pet up there is a cousin. Level your pets to make the cousins proud.", xp(TAMING, 0.2, 8000));
		board(r, HARD, "hs_build", "A Bigger Cottage", "odile",
				"Carpentry echoes make good walls. Odile has plans. Large ones.", xp(CARPENTRY, 0.3, 5000));
		board(r, BRUTAL, "hs_everything", "A Little of Everything", "odile",
				"Gain a skill level, any skill. Odile says the whole meadow will feel it.", levelUp(null, 1));

		boardAll(r, EASY, "hs_chores", "Morning Chores", "odile",
				"Water the crops, split the kindling. Odile does it every morning, and swears it helps.",
				hits(FARMING, 60, PRIVATE_ISLAND).or(hits(FARMING, 60, GARDEN)), hits(FORAGING, 30, PRIVATE_ISLAND).or(woods(30)));
		board(r, EASY, "hs_stroll", "A Stroll Through Town", "pip",
				"Pip wants a list of every place in the big town up in the sky. Six is a good start.", explore(HUB, 6));
		boardAll(r, EASY, "hs_errands", "Odile's Errands", "odile",
				"Does the sky-town have a bank, a library and somewhere that sells flowers? Odile would like to know. Go and look.",
				area("Bank"), area("Library"), area("Flower House"));
		boardAll(r, MEDIUM, "hs_pantry", "Stocking the Pantry", "odile",
				"Bread for the winter and fish for Fridays. Odile has a list and the list has a list.",
				hits(FARMING, 400), hits(FISHING, 20));
		boardAll(r, HARD, "hs_homestead", "The Homestead", "odile",
				"A field, a woodpile and a cellar, each with its own echo. Odile has drawn the plans twice.",
				xp(FARMING, 0.08, 3000), xp(FORAGING, 0.08, 3000), xp(MINING, 0.08, 3000));
	}

	private static void lanternvale() {
		String r = "lanternvale";
		board(r, EASY, "lv_watch", "Night Watch", "brin",
				"The watch is short-handed. Have your shadow clear some trouble {place}.", hits(COMBAT, 40, HUB).or(wilds(40)));
		board(r, EASY, "lv_bread", "Flour for the Bakery", "townsfolk_b",
				"Wheat, carrots, anything. The bakery takes echoes as payment, it's a long story.", hits(FARMING, 120, HUB, FARMING_ISLANDS, GARDEN));
		board(r, EASY, "lv_lines", "Lines in the Fountain", "pell",
				"Pell bets you can't catch ten things before supper. Pell loses a lot of bets.", hits(FISHING, 10));
		board(r, EASY, "lv_coal", "Coal for the Lamps", "townsfolk_a",
				"Lamplighters run on coal and gossip. Mine some of the first.", xp(MINING, 0.02, 600));
		board(r, MEDIUM, "lv_graves", "Quiet in the Graveyard", "rook",
				"Rook used to keep the dead in line himself. His knees disagree now. Lend a hand.", slayer("zombie", 1, 2));
		board(r, MEDIUM, "lv_wolves", "Howls in the Ruins", "brin",
				"Wolves in the old ruins have been testing the walls. Teach them manners.", slayer("wolf", 1, 2));
		board(r, MEDIUM, "lv_library", "Quill's Reading List", "quill",
				"Quill needs enchanted ink. Ink needs enchanting. You see where this goes.", xp(ENCHANTING, 0.08, 3000));
		board(r, MEDIUM, "lv_mayor", "The Mayor's Campaign", "bramble",
				"Bramble wants the whole town to see you working. Any skill, as long as it's a lot.", xp(null, 0.07, 5000));
		board(r, HARD, "lv_burrows", "Treasure Under the Square", "tamsin",
				"Tamsin heard about griffin burrows from a bard. Dig some up during Diana's festival.", burrows(10));
		board(r, HARD, "lv_slayer", "The Captain's Drill", "brin",
				"Brin's drill: three Revenant Horrors, {tierup}, no complaining.", slayer("zombie", 3, 3));
		board(r, HARD, "lv_souls", "Little Lights", "quill",
				"Fairy souls glow like baby lanterns. Quill is writing a book. You find the souls.", soul(false, 5));
		board(r, BRUTAL, "lv_rng", "Garran's Lucky Hammer", "garran",
				"Garran wants a story worth telling at the forge. Bring the echo of {adrop} drop.", rareDrop(3, 1));
		board(r, BRUTAL, "lv_revs", "The Restless Hundred", "rook",
				"Rook remembers a winter when the dead didn't stay down. Ten Revenants, {tierup}, should even the score.", slayer("zombie", 4, 10));
		board(r, IMPOSSIBLE, "lv_atoned", "Rook's Last Watch", "rook",
				"Twenty-five Revenant Horrors, {tierup}. Rook says no one's ever done it. Rook might be right.", slayer("zombie", 5, 25));
		board(r, IMPOSSIBLE, "lv_insane", "The Mayor's Impossible Medal", "bramble",
				"Bramble had a medal made for {adrop} drop. It has been in a drawer for eleven years.", rareDrop(4, 1));

		board(r, EASY, "lv_graveshift", "Graveyard Shift", "rook",
				"Rook can't do the late shift any more. Forty restless ones {place} and you can call it a night.",
				hitsIn(COMBAT, 40, "Graveyard", "Tavern").or(tombs(40)));
		board(r, EASY, "lv_coalmine", "Down the Coal Mine", "townsfolk_a",
				"The lamps want coal and the Coal Mine has it. Bring back the echo of a hundred and fifty blocks.",
				hitsIn(MINING, 150, "Coal Mine"));
		board(r, EASY, "lv_tour", "Lost in Town", "quill",
				"Quill is drawing a map of the sky-town and has run out of legs. Walk eight of its districts for her.",
				explore(HUB, 8));
		board(r, MEDIUM, "lv_ruins", "Wolves at the Ruins", "brin",
				"Something howls in the old ruins every night. Brin would like it to howl somewhere further away.",
				hitsIn(COMBAT, 80, "Ruins"));
		board(r, MEDIUM, "lv_timber", "Timber for the Town", "townsfolk_c",
				"The town needs new beams. There is plenty of wood {place}, and it has plenty of opinions about it.",
				hitsIn(FORAGING, 300, "Forest", "Foraging Camp").or(woods(300)));
		boardAll(r, MEDIUM, "lv_wizard", "The Wizard's Errand", "quill",
				"Quill wants a word with the wizard in the tower. Bring the echo of a visit, and of some enchanting while you're there.",
				area("Wizard Tower"), xp(ENCHANTING, 0.05, 1500));
		board(r, MEDIUM, "lv_harvestday", "Harvest Day", "townsfolk_b",
				"The town farm up there grows wheat like it's paid to. Bring in six hundred stalks.",
				hitsIn(FARMING, 600, "Farm", "Farmhouse"));
		board(r, HARD, "lv_crypt", "The Crypt Keeper", "rook",
				"Rook swears the old graves go deeper than anyone has walked. Thin out whatever stirs {place}.",
				hitsIn(COMBAT, 350, "Graveyard", "Crypts", "Tavern").or(
						hitsIn(COMBAT, 350, "Void Sepulture"), hitsIn(COMBAT, 350, "Smoldering Tomb", "Forgotten Skull")));
		boardAll(r, HARD, "lv_market", "Market Day", "bramble",
				"Bramble promised the whole market fresh goods by Sunday. Bramble promises a lot of things.",
				hitsIn(FARMING, 800, "Farm", "Farmhouse"), hitsIn(MINING, 400, "Coal Mine").or(stone(400)),
				hitsIn(FORAGING, 300, "Forest", "Foraging Camp").or(woods(300)));
		board(r, BRUTAL, "lv_longnight", "The Long Night Watch", "brin",
				"Brin wants the watch to remember one night where nothing got past. Two and a half thousand of the restless, {place}.",
				hits(COMBAT, 2500, HUB).or(wilds(2500)));
	}

	private static void haybarrow() {
		String r = "haybarrow";
		board(r, EASY, "hb_harvest", "A Proper Harvest", "tuck",
				"Bring in some crops. Real ones, with seasons and everything.", xp(FARMING, 0.025, 800, FARMING_ISLANDS, GARDEN));
		board(r, EASY, "hb_visitors", "Company for the Garden", "fenn",
				"Fenn loves hearing about Garden visitors. Accept a couple of their offers.", visitor(0, 2));
		board(r, EASY, "hb_pests", "Pest Patrol", "burlap",
				"Burlap can't scare pests. You can squash them.", pests(5));
		board(r, MEDIUM, "hb_fields", "Field Day", "tuck",
				"Tuck wants the barn full by the weekend.", xp(FARMING, 0.08, 4000));
		board(r, MEDIUM, "hb_rare_guests", "Fancy Visitors", "fenn",
				"Some visitors are a big deal. Accept a few offers from them, {rarityup}.", visitor(1, 5));
		board(r, MEDIUM, "hb_crops", "Ten Thousand Stalks", "tuck",
				"Break a mountain of crops. Tuck has a scale and he will use it.", hits(FARMING, 2500));
		board(r, HARD, "hb_pest_war", "The Pest War", "burlap",
				"Burlap has declared war on pests. You are the army.", pests(40));
		board(r, HARD, "hb_barn", "Bigger Barn", "tuck",
				"A whole season's worth of farming. The new barn won't fill itself.", xp(FARMING, 0.3, 20000));
		board(r, HARD, "hb_legendary", "Very Important Visitors", "fenn",
				"Accept offers from visitors, {rarityup}. Fenn will bake you something.", visitor(2, 8));
		board(r, BRUTAL, "hb_level", "Green Thumbs", "tuck",
				"Gain two Farming levels. Tuck says that's how you know you mean it.", levelUp(FARMING, 2));
		board(r, IMPOSSIBLE, "hb_legend", "The Endless Field", "tuck",
				"Five Farming levels. Tuck's great-grandfather did it, supposedly, with a spoon.", levelUp(FARMING, 5));
		board(r, IMPOSSIBLE, "hb_mythic", "The Mythic Guest", "fenn",
				"Accept the offers of five visitors, {rarityup}. Fenn hasn't slept since hearing about them.", visitor(4, 5));

		board(r, EASY, "hb_barnchores", "Barn Chores", "tuck",
				"The barn up there has the same chores as ours, only bigger. Two hundred crops should do it.",
				hitsIn(FARMING, 200, "The Barn", "Windmill"));
		board(r, EASY, "hb_mushrooms", "Mushroom Pickers", "fenn",
				"Fenn has a soup in mind. It needs mushrooms from the desert up there, and some faith.",
				hitsIn(FARMING, 150, "Mushroom Desert", "Mushroom Gorge", "Overgrown Mushroom Cave", "Glowing Mushroom Cave",
						"Desert Settlement", "Oasis"));
		board(r, MEDIUM, "hb_desert", "Desert Ramble", "fenn",
				"Fenn heard the desert up there has an oasis, an observatory and a man named Jake. Go and see for yourself.",
				explore(FARMING_ISLANDS, 7));
		boardAny(r, MEDIUM, "hb_drill", "Scarecrow Drill", "burlap",
				"Squash a dozen pests or charm four visitors. Burlap doesn't mind which, as long as somebody's impressed.",
				pests(12), visitor(0, 4));
		boardAll(r, MEDIUM, "hb_trapper", "Trapper's Trail", "fenn",
				"Fenn wants to meet the trapper who lives in the desert. Say hello, then help with the hunting.",
				area("Trapper's Den"), hits(COMBAT, 40, FARMING_ISLANDS));
		boardAll(r, HARD, "hb_festival", "Harvest Festival", "tuck",
				"The festival needs crops, guests and no pests whatsoever. Tuck has drawn a chart with arrows on it.",
				xp(FARMING, 0.15, 8000), visitor(0, 4), pests(10));
	}

	private static void whisperwood() {
		String r = "whisperwood";
		board(r, EASY, "ww_logs", "Firewood for Elm", "elm",
				"Chop a little {place}. Elm will thank the trees for you.", hits(FORAGING, 80, PARK).or(hits(FORAGING, 80, GALATEA), hits(FORAGING, 80, TORRHUS)));
		board(r, EASY, "ww_wood", "Sawdust Echoes", "sable",
				"Any foraging, anywhere. The forest likes the sound.", xp(FORAGING, 0.025, 1000));
		board(r, MEDIUM, "ww_howl", "The Howling Cave", "sable",
				"Wolves pace the cave in the Park. Sable wants them pacing somewhere else.", hits(COMBAT, 150, PARK));
		board(r, MEDIUM, "ww_sven", "Packmasters", "elm",
				"Two Sven Packmasters, {tierup}. The wood remembers wolves.", slayer("wolf", 2, 2));
		board(r, MEDIUM, "ww_grove", "Grove Keeper", "elm",
				"A long afternoon of foraging. The grove counts every log.", xp(FORAGING, 0.09, 5000));
		board(r, HARD, "ww_timber", "Timber!", "sable",
				"Sable's bet: you can't fell three thousand logs. Prove her wrong.", hits(FORAGING, 3000));
		board(r, HARD, "ww_pack", "The Whole Pack", "elm",
				"Five Packmasters, {tierup}. The old wolves will understand.", slayer("wolf", 3, 5));
		board(r, BRUTAL, "ww_forester", "Old Forester", "grandmother",
				"Grow two Foraging levels. Grandmother Oak will grow a ring in your honour.", levelUp(FORAGING, 2));
		board(r, BRUTAL, "ww_alpha", "Alpha of the Pack", "sable",
				"Ten Packmasters, {tierup}. Sable will carve your name into a stump.", slayer("wolf", 4, 10));
		board(r, IMPOSSIBLE, "ww_ancient", "As Old as the Wood", "grandmother",
				"Five Foraging levels. Grandmother Oak says this took her four hundred years.", levelUp(FORAGING, 5));

		board(r, EASY, "ww_birch", "Birch Bark", "elm",
				"Elm wants birch bark to write a letter on. The pale woods up in the Park have plenty to spare.",
				hitsIn(FORAGING, 120, "Birch Park"));
		board(r, EASY, "ww_spruce", "Into the Spruce", "sable",
				"Sable says the spruce woods up there smell like home. Bring back the echo of a hundred and twenty logs.",
				hitsIn(FORAGING, 120, "Spruce Woods"));
		board(r, MEDIUM, "ww_thicket", "The Dark Thicket", "sable",
				"The thicket is dark for a reason. Sable won't say what the reason is, only that you should chop quickly.",
				hitsIn(FORAGING, 300, "Dark Thicket"));
		board(r, MEDIUM, "ww_savanna", "Savanna Sunset", "elm",
				"Acacia burns warm and smells like evenings. Elm would like a winter's worth.",
				hitsIn(FORAGING, 300, "Savanna Woodland"));
		board(r, MEDIUM, "ww_parkmap", "Every Corner of the Park", "grandmother",
				"Grandmother Oak has heard of a forest in the sky and wants every corner of it described. Slowly, please.",
				explore(PARK, 8));
		boardAll(r, MEDIUM, "ww_melody", "Melody's Song", "grandmother",
				"Someone plays a harp on a hill in the sky. Grandmother hums along. Go and listen, then chop a little on the way home.",
				area("Melody's Plateau"), hits(FORAGING, 150, PARK));
		board(r, HARD, "ww_jungle", "Jungle Canopy", "elm",
				"The jungle island grows trees taller than the Grandmother. She is not jealous. She is a little jealous.",
				hitsIn(FORAGING, 900, "Jungle Island"));
		board(r, HARD, "ww_howling", "Howling at the Moon", "sable",
				"The Howling Cave is loud tonight. Sable wants it quiet before the moon comes up.",
				hitsIn(COMBAT, 250, "Howling Cave"));
	}

	private static void lunewild() {
		String r = "lunewild";
		board(r, EASY, "lw_visit", "Moon Over the Marsh", "ysolde",
				"Just go to Galatea and look at the sky. Ysolde wants to know if it's the same one.", visit(GALATEA));
		board(r, EASY, "lw_hunt", "Small Game", "ysolde",
				"Hunt a little. The Lunewild is restless when nobody tracks it.", xp(HUNTING, 0.03, 200));
		board(r, MEDIUM, "lw_forage", "Moonwood", "ysolde",
				"Forage on Galatea. The echo of that wood shines faintly.", xp(FORAGING, 0.07, 3000, GALATEA));
		board(r, MEDIUM, "lw_canyon", "Canyon Tracks", "ysolde",
				"Spend some time hunting around the canyon and the wilds beyond.", xp(HUNTING, 0.1, 800, TORRHUS, SAFARI, GALATEA));
		board(r, HARD, "lw_tracker", "Master Tracker", "ysolde",
				"A long hunt. Ysolde has rarely met anyone patient enough.", xp(HUNTING, 0.3, 3000));
		board(r, BRUTAL, "lw_huntsman", "Huntsman", "ysolde",
				"Gain two Hunting levels. The Moonhart will hear about it.", levelUp(HUNTING, 2));
		board(r, IMPOSSIBLE, "lw_legend", "Moonlit Legend", "ysolde",
				"Five Hunting levels. Ysolde has a cloak set aside for whoever does it.", levelUp(HUNTING, 5));

		board(r, EASY, "lw_marshwalk", "Marsh Walk", "ysolde",
				"Ysolde wants to know how the marsh up there is laid out. Five different places will do for a start.",
				explore(GALATEA, 5));
		boardAll(r, MEDIUM, "lw_tangleburg", "Tangleburg Errands", "ysolde",
				"There's a town in the marsh up there. Ysolde wants news from it, and some moonwood on the way back.",
				area("Tangleburg"), hits(FORAGING, 200, GALATEA));
		boardAll(r, MEDIUM, "lw_springs", "Canyon Springs", "ysolde",
				"Warm springs at the bottom of a canyon, Ysolde says, and things to track all around them.",
				area("Torrhus Springs"), xp(HUNTING, 0.04, 300, TORRHUS, SAFARI, GALATEA));
		board(r, HARD, "lw_atlas", "The Moonlit Atlas", "ysolde",
				"Ysolde is making an atlas of the marsh. Fourteen places, each with a name she can pin to the wall.",
				explore(GALATEA, 14));

		board(r, EASY, "lw_kindling", "Moonwood Kindling", "ysolde",
				"Moonwood burns blue and quiet. Ysolde wants a hundred and twenty logs of it from the marsh up there.",
				hits(FORAGING, 120, GALATEA));
		board(r, MEDIUM, "lw_critters", "Critter Count", "ysolde",
				"Ysolde keeps a tally of every creature on the Safari. Help her keep it honest.",
				xp(HUNTING, 0.05, 400, SAFARI));
		boardAll(r, HARD, "lw_wildpath", "The Wild Path", "ysolde",
				"Track the wilds for a long while and walk eight places of the marsh while you're at it.",
				xp(HUNTING, 0.12, 1200), explore(GALATEA, 8));
	}

	private static void silkthorn() {
		String r = "silkthorn";
		board(r, EASY, "sk_spiders", "Cobweb Duty", "nix",
				"Clear a few spiders {place}. Nix says they're cousins, but rude ones.", hits(COMBAT, 50, SPIDERS_DEN).or(arachne(50)));
		board(r, EASY, "sk_string", "String Theory", "nix",
				"Any combat at all. Nix collects the echoes of thread.", xp(COMBAT, 0.025, 800));
		board(r, MEDIUM, "sk_brood", "Broodfathers", "nix",
				"Two Tarantula Broodfathers, {tierup}.", slayer("spider", 2, 2));
		board(r, MEDIUM, "sk_den", "Den Sweep", "vey",
				"Matron Vey wants the den quiet for her little ones.", hits(COMBAT, 250, SPIDERS_DEN).or(arachne(250)));
		board(r, HARD, "sk_nest", "The Deep Nest", "vey",
				"Four Broodfathers, {tierup}. Vey will weave you a scarf.", slayer("spider", 3, 4));
		board(r, HARD, "sk_fighter", "Silk and Steel", "nix",
				"A long day of fighting. Any kind.", xp(COMBAT, 0.3, 20000));
		board(r, BRUTAL, "sk_matron", "The Matron's Approval", "vey",
				"Ten Broodfathers, {tierup}. Vey doesn't approve of many things.", slayer("spider", 4, 10));
		board(r, IMPOSSIBLE, "sk_legend", "Eight Legs, Twenty Five Times", "vey",
				"Twenty-five Broodfathers, {tierup}. Vey will tell the story to her great-grandchildren.", slayer("spider", 5, 25));

		board(r, EASY, "sk_mound", "Mound Duty", "nix",
				"Nix calls the mound up there the nursery. Clear fifty of the rude cousins off it.",
				hitsIn(COMBAT, 50, "Spider Mound"));
		board(r, EASY, "sk_gravel", "Gravel and Silk", "vey",
				"Vey lines her nests with gravel. The mines in the den up there have the good kind.",
				hitsIn(MINING, 120, "Gravel Mines"));
		board(r, MEDIUM, "sk_burrow", "Arachne's Doorstep", "vey",
				"The burrow is where the big one sleeps. Make some noise near the door, then make the noise stop.",
				hitsIn(COMBAT, 150, "Arachne's Burrow", "Arachne's Sanctuary"));
		boardAll(r, MEDIUM, "sk_grandma", "Visiting Grandma", "nix",
				"Somebody's grandmother lives among the spiders up there. Nix thinks that's brave. Visit her, and clear the way.",
				area("Grandma's House"), hits(COMBAT, 80, SPIDERS_DEN));
		board(r, MEDIUM, "sk_denmap", "Den Cartographer", "nix",
				"Nix wants a map of the den's tunnels. For safety, Nix says, and also for snacks.",
				explore(SPIDERS_DEN, 5));
		boardAll(r, HARD, "sk_sweep", "Brood Sweep", "vey",
				"Three Broodfathers, {tierup}, and their brood after them. Vey keeps count with a very long thread.",
				slayer("spider", 2, 3), hits(COMBAT, 300, SPIDERS_DEN));
	}

	private static void anvilheart() {
		String r = "anvilheart";
		board(r, EASY, "ah_gold", "A Bit of Gold", "gizzle",
				"Gizzle needs gold for a gadget he won't explain. Dig {place}. There's bound to be some.",
				hits(MINING, 150, GOLEMFORGE, DEEP_CAVERNS).or(hits(MINING, 150, DWARVEN_MINES), hits(MINING, 150, CRYSTAL_HOLLOWS), hitsIn(MINING, 150, "Glacite Tunnels")));
		board(r, EASY, "ah_commission", "One Shift", "delva",
				"Finish two commissions. Delva keeps a tally board.", commission(2));
		board(r, MEDIUM, "ah_deep", "Down the Caverns", "delva",
				"Mine the deep caverns and the dwarven tunnels for a good while.", xp(MINING, 0.08, 5000, DEEP_CAVERNS, DWARVEN_MINES, MINESHAFT));
		board(r, MEDIUM, "ah_shifts", "Double Shift", "delva",
				"Six commissions. Delva will let you wear the hard hat.", commission(6));
		board(r, MEDIUM, "ah_goblins", "Goblin Trouble", "gizzle",
				"Gizzle's cousins are causing trouble {place}. Rough them up a bit.",
				hits(COMBAT, 120, DWARVEN_MINES).or(hitsIn(COMBAT, 120, "Goblin Holdout", "Goblin Queen's Den")));
		board(r, HARD, "ah_golden", "The Golden Goblin", "gizzle",
				"Gizzle swears his uncle is made of gold. Find a Golden Goblin to prove it.", goldenGoblin(1));
		board(r, HARD, "ah_quota", "The King's Quota", "orrin",
				"Fifteen commissions for the royal ledger.", commission(15));
		board(r, HARD, "ah_shaft", "Into the Glacite", "delva",
				"Mine the cold tunnels and the mineshafts below them.", xp(MINING, 0.25, 15000, DWARVEN_MINES, MINESHAFT));
		board(r, BRUTAL, "ah_master", "Master Miner", "orrin",
				"Gain two Mining levels. Orrin will knight you. He's been practising.", levelUp(MINING, 2));
		board(r, BRUTAL, "ah_hundred", "Hundred Commissions Club", "delva",
				"Fifty commissions. There's a plaque, and a very small party.", commission(50));
		board(r, IMPOSSIBLE, "ah_goldrush", "Gold Rush", "gizzle",
				"Five Golden Goblins. Gizzle's whole family, basically.", goldenGoblin(5));

		board(r, EASY, "ah_powder", "Lapis for the Wall", "delva",
				"The caverns' upper floors still have the good stone. Two hundred blocks and Delva can patch the east wall.",
				hitsIn(MINING, 200, "Lapis Quarry", "Enchanted Cultgrounds"));
		board(r, EASY, "ah_slime", "Slimehill", "gizzle",
				"Gizzle wants slime for a gadget that bounces. Do not ask what bounces.",
				hitsIn(COMBAT, 50, "Slimehill"));
		board(r, MEDIUM, "ah_pigmen", "Redstone Debts", "gizzle",
				"The piglins in the redstone up there owe Gizzle money. Collect, in the only currency they respect.",
				hitsIn(COMBAT, 120, "Redstone Caverns", "Piglin's Den"));
		board(r, MEDIUM, "ah_reserve", "Down the Diamond Stair", "delva",
				"At the very bottom of the caverns the stone turns to diamond. Delva wants a cartload, for the crown polish.",
				hitsIn(MINING, 400, "Diamond Reserve"));
		board(r, MEDIUM, "ah_tour", "The King's Grand Tour", "orrin",
				"Orrin wants to know if the sky-dwarves built their halls better than his. Walk ten of them and report honestly. Gently.",
				explore(DWARVEN_MINES, 10));
		board(r, HARD, "ah_mithril", "Mithril Shift", "delva",
				"The mithril veins up there run green and cold. Delva wants a proper shift out of them.",
				hitsIn(MINING, 2500, "Royal Mines", "Cliffside Veins", "Rampart's Quarry", "Upper Mines", "Lava Springs", "Far Reserve")
						.called("in the mithril veins of the Dwarven Mines"));
		board(r, HARD, "ah_burrows", "Goblin Burrows", "gizzle",
				"Gizzle's very distant cousins have dug too far. Push them back into the burrows they came from.",
				hitsIn(COMBAT, 300, "Goblin Burrows"));
		boardAll(r, HARD, "ah_icewall", "Ice and Iron", "orrin",
				"Beyond the wall of ice there's a cold the forge could learn from. Look at it, then earn your keep with six commissions.",
				area("Great Ice Wall"), commission(6, DWARVEN_MINES));
	}

	private static void prismdeep() {
		String r = "prismdeep";
		board(r, EASY, "pd_gems", "A Few Gemstones", "lumen",
				"Mine anything in the Crystal Hollows. Lumen likes the colours of the echoes.", hits(MINING, 150, CRYSTAL_HOLLOWS));
		board(r, MEDIUM, "pd_comms", "Hollow Errands", "lumen",
				"Five commissions down in the Crystal Hollows.", commission(5, CRYSTAL_HOLLOWS));
		board(r, MEDIUM, "pd_mine", "Seven Colours", "lumen",
				"A long dig through the Hollows.", xp(MINING, 0.1, 8000, CRYSTAL_HOLLOWS));
		board(r, HARD, "pd_rare", "Something Shiny", "lumen",
				"{adrop} drop or better, three times over, from anywhere. Lumen is hoarding.", rareDrop(1, 3));
		board(r, HARD, "pd_heart", "Heart of the Mountain", "lumen",
				"Twelve Crystal Hollows commissions.", commission(12, CRYSTAL_HOLLOWS));
		board(r, BRUTAL, "pd_rng", "Crazy Lucky", "lumen",
				"Two {drop} drops. Lumen promises not to be jealous.", rareDrop(3, 2));
		board(r, IMPOSSIBLE, "pd_insane", "The Brightest Gem", "lumen",
				"Three {drop} drops. Lumen will glow so bright the caves turn white.", rareDrop(4, 3));

		board(r, EASY, "pd_jungle", "Into the Jungle", "lumen",
				"Lumen heard there are vines in the Hollows that glow green. Mine around them for a while.",
				hitsIn(MINING, 150, "Jungle", "Jungle Temple"));
		board(r, MEDIUM, "pd_corners", "The Five Corners", "lumen",
				"The Hollows split into jungle, mithril, goblins, old ruins and fire. Lumen wants to hear about all of them.",
				explore(CRYSTAL_HOLLOWS, 5));
		board(r, MEDIUM, "pd_holdout", "Goblin Holdout", "lumen",
				"The goblins of the Hollows have built themselves a fortress. Lumen finds that rude, and a little impressive.",
				hitsIn(COMBAT, 150, "Goblin Holdout", "Goblin Queen's Den"));
		board(r, HARD, "pd_magma", "Magma Fields", "lumen",
				"The bottom of the Hollows glows like a forge. Mine down there until your boots smoke.",
				hitsIn(MINING, 1500, "Magma Fields"));
		boardAll(r, HARD, "pd_nucleus", "Pilgrimage to the Nucleus", "lumen",
				"At the very heart of the Hollows the crystals sing. Stand in the song, then run five errands for the miners there.",
				area("Crystal Nucleus"), commission(5, CRYSTAL_HOLLOWS));
		boardAll(r, BRUTAL, "pd_everygem", "Every Corner of the Mountain", "lumen",
				"Ten places and fifteen errands. Lumen says this is what a whole light looks like.",
				explore(CRYSTAL_HOLLOWS, 10), commission(15, CRYSTAL_HOLLOWS));
	}

	private static void mirefen() {
		String r = "mirefen";
		board(r, EASY, "mf_catch", "Supper at the Inn", "marigold",
				"Catch a few fish for the Lily Pad's kitchen.", hits(FISHING, 15));
		board(r, EASY, "mf_bayou", "Bayou Evening", "coil",
				"Fish the bayou for a quiet while.", xp(FISHING, 0.025, 800, BACKWATER_BAYOU, LOTUS_ATOLL));
		board(r, MEDIUM, "mf_creatures", "What Lives Below", "marigold",
				"Reel in sea creatures. Marigold wants to know what's down there.", seaCreature(Rarity.COMMON, 15));
		board(r, MEDIUM, "mf_fisher", "The Patient Line", "coil",
				"A long evening of fishing.", xp(FISHING, 0.1, 6000));
		board(r, MEDIUM, "mf_trophy", "A Fish to Hang Up", "marigold",
				"Catch a few trophy fish. Marigold has a wall waiting.", trophy(0, 3));
		board(r, HARD, "mf_rare", "Rare Bites", "coil",
				"Sea creatures, {rarityup}. Coil has seen them come up only twice.", seaCreature(Rarity.RARE, 10));
		board(r, HARD, "mf_silver", "Silver Scales", "marigold",
				"Trophy fish, {rarityup}. The good wall, not the regular wall.", trophy(1, 5));
		board(r, BRUTAL, "mf_legend", "Legends of the Mire", "coil",
				"Three sea creatures, {rarityup}. Coil will row you anywhere, for free, forever.", seaCreature(Rarity.LEGENDARY, 3));
		board(r, BRUTAL, "mf_angler", "Old Angler", "coil",
				"Gain two Fishing levels.", levelUp(FISHING, 2));
		board(r, IMPOSSIBLE, "mf_diamond", "The Diamond Wall", "marigold",
				"Five trophy fish, {rarityup}. The wall is technically still being built.", trophy(3, 5));
		board(r, IMPOSSIBLE, "mf_mythic", "The Mythic Deep", "coil",
				"One sea creature, {rarityup}. Coil has never seen one. He'd like to, before he retires.", seaCreature(Rarity.MYTHIC, 1));

		board(r, EASY, "mf_bayoubites", "Bayou Bites", "marigold",
				"The bayou fish come up muddy and grumpy. Marigold wants twenty-five of them for a stew.",
				hits(FISHING, 25, BACKWATER_BAYOU));
		board(r, EASY, "mf_hut", "The Fisherman's Hut", "coil",
				"Coil has an old friend who fishes off the town pier up there. Catch fifteen beside him and say hello.",
				hitsIn(FISHING, 15, "Fishing Outpost", "Fisherman's Hut"));
		board(r, EASY, "mf_atoll", "Coil's Chart", "coil",
				"Coil is charting the atoll's caves and tunnels for anyone who rows that way. Find three of its places.",
				explore(LOTUS_ATOLL, 3));
		boardAll(r, MEDIUM, "mf_twinwaters", "Twin Waters", "marigold",
				"Marigold says the bayou tastes better than the atoll. Coil disagrees. Settle it with thirty catches from each.",
				hits(FISHING, 30, BACKWATER_BAYOU), hits(FISHING, 30, LOTUS_ATOLL));
		board(r, MEDIUM, "mf_uncommon", "Uncommon Company", "coil",
				"Coil would like to meet something that isn't a squid. Eight sea creatures, {rarityup}.",
				seaCreature(Rarity.UNCOMMON, 8));
		boardAll(r, HARD, "mf_feast", "Marigold's Feast", "marigold",
				"A feast for the whole inn: fifty sea creatures, and two trophy fish for the middle of the table.",
				seaCreature(Rarity.COMMON, 50), trophy(0, 2));
	}

	private static void cinder() {
		String r = "cinder";
		board(r, EASY, "cr_imps", "Ashes, Ashes", "brakka",
				"Fight on the Crimson Isle. Brakka respects anyone who comes back singed.", hits(COMBAT, 60, CRIMSON_ISLE));
		board(r, EASY, "cr_lava", "Fishing in Fire", "sel",
				"Catch a trophy fish. Sel is studying how they survive the heat.", trophy(0, 1));
		board(r, MEDIUM, "cr_blaze", "Demonlords", "brakka",
				"Two Inferno Demonlords, {tierup}. Brakka is generous today.", slayer("blaze", 1, 2));
		board(r, MEDIUM, "cr_isle", "Long Day on the Isle", "sel",
				"Fight on the Crimson Isle for a good while.", xp(COMBAT, 0.09, 6000, CRIMSON_ISLE));
		board(r, HARD, "cr_kuudra", "The Deep Thing Above", "brakka",
				"Defeat Kuudra twice. Brakka says it's practice.", kuudra(1, 2));
		board(r, HARD, "cr_demonlords", "Demonlord Week", "sel",
				"Four Demonlords, {tierup}. Sel will take notes from a safe distance.", slayer("blaze", 3, 4));
		board(r, HARD, "cr_trophies", "The Archive Collection", "sel",
				"Eight trophy fish for the archive, {rarityup}.", trophy(1, 8));
		board(r, BRUTAL, "cr_burning", "Burning Kuudra", "brakka",
				"Five Kuudra runs, {tierup}.", kuudra(3, 5));
		board(r, BRUTAL, "cr_demon", "The Demon's Due", "sel",
				"Eight Demonlords, {tierup}.", slayer("blaze", 4, 8));
		board(r, IMPOSSIBLE, "cr_infernal", "Infernal", "brakka",
				"Ten Kuudra kills, {tierup}. Brakka would give you his chair. He loves that chair.", kuudra(5, 10));

		board(r, EASY, "cr_desert", "Desert Patrol", "brakka",
				"The desert up there is full of things that bite. Brakka wants fifty of them to stop biting.",
				hitsIn(COMBAT, 50, "Burning Desert"));
		boardAll(r, EASY, "cr_towns", "Two Towns", "sel",
				"There's a mage town and a barbarian town up there too. Sel wants to know if they argue as much as we do.",
				area("Scarleton"), area("Dragontail"));
		board(r, MEDIUM, "cr_volcano", "Volcano Watch", "sel",
				"The volcano breathes blazes. Sel would like it to breathe fewer of them.",
				hitsIn(COMBAT, 120, "Blazing Volcano"));
		board(r, MEDIUM, "cr_stronghold", "Knock at the Stronghold", "brakka",
				"Brakka's rivals hold a fortress up there. Knock on the door, loudly, a hundred and fifty times.",
				hitsIn(COMBAT, 150, "Stronghold"));
		board(r, MEDIUM, "cr_cartographer", "Isle Cartographer", "sel",
				"Sel is mapping the isle for the archives. Fourteen places, and no, the volcano does not count twice.",
				explore(CRIMSON_ISLE, 14));
		board(r, HARD, "cr_tomb", "The Smoldering Tomb", "brakka",
				"Under the skull and in the tomb, the old fire still walks. Put it to rest, five hundred times over.",
				hitsIn(COMBAT, 500, "Smoldering Tomb", "Forgotten Skull"));
		boardAll(r, HARD, "cr_both", "Both Sides", "sel",
				"One for Brakka, one for Sel: two Demonlords and four trophy fish. Everyone's happy. Briefly.",
				slayer("blaze", 2, 2), trophy(0, 4));
	}

	private static void ossuary() {
		String r = "ossuary";
		board(r, EASY, "os_run", "A Walk Underground", "ashlo",
				"Clear any dungeon run. Ashlo will light a candle for you.", dungeon(0, false, 1));
		board(r, MEDIUM, "os_floors", "Deeper Floors", "ashlo",
				"Three runs, {floorup}.", dungeon(3, false, 3));
		board(r, MEDIUM, "os_grade", "Good Marks", "ashlo",
				"Two runs with {arank} rank or better, {floorup}.", dungeonRank("A", 1, 2));
		board(r, HARD, "os_s", "S Is for Steady", "ashlo",
				"Three runs with {arank} rank, {floorup}.", dungeonRank("S", 4, 3));
		board(r, HARD, "os_f6", "Further Down", "ashlo",
				"Five runs, {floorup}. Bring a coat, Ashlo says. It gets colder every stair.", dungeon(6, false, 5));
		board(r, BRUTAL, "os_master", "Master's Path", "ashlo",
				"Five runs, {floorup}.", dungeon(1, true, 5));
		board(r, BRUTAL, "os_f7", "The Lowest Candle", "ashlo",
				"Three runs with {arank} rank, {floorup}. Somebody left a candle burning down there.", dungeonRank("S", 7, 3));
		board(r, IMPOSSIBLE, "os_splus", "Perfect Rest", "ashlo",
				"Three runs with {arank} rank, {floorup}. The old lamplighters would stand up and clap, if they could.", dungeonRank("S+", 14, 3));

		board(r, EASY, "os_door", "The Catacomb Door", "ashlo",
				"The sky-town has a door that leads down to the catacombs. Find it and stand in front of it a while. Ashlo did, once.",
				area("Catacombs Entrance"));
		board(r, EASY, "os_two", "Two Quiet Walks", "ashlo",
				"Two runs, {floorup}. Ashlo says those floors are the friendliest. Ashlo is an optimist.",
				dungeon(1, false, 2));
		boardAll(r, MEDIUM, "os_marks", "Practice, Then Polish", "ashlo",
				"Two runs, {1floorup}, and one with {2arank} or better, {2floorup}.",
				dungeon(2, false, 2), dungeonRank("A", 2, 1));
		board(r, HARD, "os_firstmaster", "First Master's Step", "ashlo",
				"One run, {floorup}. The old lamplighters will pretend not to be watching.",
				dungeon(1, true, 1));
		boardAll(r, HARD, "os_descent", "The Long Descent", "ashlo",
				"Three runs, {1floorup}, and one with {2arank} or better, {2floorup}. Ashlo has lit a special candle for it.",
				dungeon(5, false, 3), dungeonRank("S", 5, 1));

		board(r, EASY, "os_candles", "Little Candles", "ashlo",
				"Ashlo believes every fairy soul is a candle someone forgot to put out. Find two.",
				soul(false, 2));
		board(r, MEDIUM, "os_crypts", "The Upper Crypts", "ashlo",
				"Under the sky-town's graveyard there are crypts that aren't quite catacombs. Quiet a hundred and fifty of their sleepers.",
				hitsIn(COMBAT, 150, "Crypts"));
		board(r, MEDIUM, "os_bones", "Restless Bones", "ashlo",
				"Two Revenant Horrors, {tierup}. The Ossuary likes its dead to stay where they're put.",
				slayer("zombie", 2, 2));
	}

	private static void starfall() {
		String r = "starfall";
		board(r, EASY, "sf_end", "Edge of the World", "quenna",
				"Fight a while {place}.", hits(COMBAT, 60, END).or(hitsIn(COMBAT, 60, "Void Sepulture")));
		board(r, MEDIUM, "sf_seraph", "Voidgloom", "quenna",
				"Two Voidgloom Seraphs. Quenna saw them in a dream.", slayer("enderman", 1, 2));
		board(r, MEDIUM, "sf_void", "Void Watch", "quenna",
				"A long fight in the End.", xp(COMBAT, 0.08, 6000, END));
		board(r, HARD, "sf_dragon", "Dragonfall", "quenna",
				"Take part in two dragon fights.", dragon("", 2));
		board(r, HARD, "sf_gloom", "Gloom and Glory", "quenna",
				"Four Voidgloom Seraphs, {tierup}.", slayer("enderman", 3, 4));
		board(r, BRUTAL, "sf_superior", "The Superior One", "quenna",
				"Defeat a Superior Dragon. Quenna has been waiting all her life to see one in the stars.", dragon("superior", 1));
		board(r, BRUTAL, "sf_tier4", "Seraph's Shadow", "quenna",
				"Eight Voidgloom Seraphs, {tierup}.", slayer("enderman", 4, 8));
		board(r, IMPOSSIBLE, "sf_legend", "Rim of Legends", "quenna",
				"Twenty Voidgloom Seraphs, {tierup}, and nothing less. The stars are watching.", slayer("enderman", 4, 20));

		board(r, EASY, "sf_zealots", "Zealot Duty", "quenna",
				"The robed ones in the End pray to the wrong stars. Quenna wants sixty fewer of them.",
				hitsIn(COMBAT, 60, "Zealot Bruiser Hideout", "Dragon's Nest"));
		board(r, EASY, "sf_rimmap", "Map of the Rim", "quenna",
				"The End has five corners, Quenna says, though one of them is shy. Find three.",
				explore(END, 3));
		board(r, MEDIUM, "sf_sepulture", "Into the Sepulture", "quenna",
				"Under the End there's a tomb for things that were never quite alive. Quiet it.",
				hitsIn(COMBAT, 150, "Void Sepulture"));
		board(r, HARD, "sf_nest", "Nest Watch", "quenna",
				"Where the dragons land, the zealots gather. Five hundred of them, and the nest is yours to watch.",
				hitsIn(COMBAT, 500, "Dragon's Nest"));
		boardAll(r, HARD, "sf_skywatch", "Eyes on the Sky", "quenna",
				"Two dragon fights, and the End kept tidy in between.",
				dragon("", 2), hits(COMBAT, 300, END));
	}

	private static void seam() {
		String r = "seam";
		board(r, EASY, "sm_rift", "Step Through", "young_odile",
				"Visit the Rift. That's all. Odile wants to see you come out the other side.", visit(RIFT));
		board(r, MEDIUM, "sm_vampire", "Bloodfiends", "young_odile",
				"Two Riftstalker Bloodfiends.", slayer("vampire", 1, 2));
		board(r, MEDIUM, "sm_enigma", "Loose Ends", "young_odile",
				"Find two Enigma Souls.", soul(true, 2));
		board(r, HARD, "sm_stalker", "Stalker's Stalker", "young_odile",
				"Four Bloodfiends, {tierup}.", slayer("vampire", 3, 4));
		board(r, HARD, "sm_souls", "Every Loose End", "young_odile",
				"Find six Enigma Souls.", soul(true, 6));
		board(r, BRUTAL, "sm_fiend", "The Fiend's Night", "young_odile",
				"Eight Bloodfiends, {tierup}.", slayer("vampire", 4, 8));
		board(r, IMPOSSIBLE, "sm_all", "Time, Stitched", "young_odile",
				"Twenty Enigma Souls. Every loose end of time, tied.", soul(true, 20));

		board(r, EASY, "sm_wander", "Wandering Time", "young_odile",
				"Three places in the Rift. Odile says if you get lost, you're doing it right.",
				explore(RIFT, 3));
		board(r, MEDIUM, "sm_everywhere", "Everywhere at Once", "young_odile",
				"Ten places in the Rift before your time runs out. Odile timed herself. She won't say how long it took.",
				explore(RIFT, 10));
		boardAll(r, MEDIUM, "sm_mirror", "Mirror, Mirror", "young_odile",
				"There's a place in the Rift where everything is backwards. Visit it, and find one loose end while you're there.",
				area("Mirrorverse"), soul(true, 1));
		board(r, HARD, "sm_everycorner", "Every Corner of Time", "young_odile",
				"Twenty-two places, some of them upside down. Odile will knit you a scarf from the loose ends.",
				explore(RIFT, 22));

		board(r, EASY, "sm_lagoon", "The Black Lagoon", "young_odile",
				"Odile dropped a button in a dark lagoon in the Rift, she thinks. Go and look. Don't swim.",
				area("Black Lagoon"));
		boardAll(r, EASY, "sm_errand", "Errands Out of Order", "young_odile",
				"Odile needs something from a farm of dread and something else from a village square. In the Rift, in either order.",
				area("Dreadfarm"), area("Village Plaza"));
		boardAll(r, HARD, "sm_fiends", "Fiends and Loose Ends", "young_odile",
				"Three Bloodfiends, {tierup}, and three Enigma Souls. Time likes things in threes.",
				slayer("vampire", 2, 3), soul(true, 3));
	}

	private static void frostbell() {
		String r = "frostbell";
		boardAny(r, EASY, "fb_cold", "Cold Hands", "tinsel",
				"Do something chilly. Visit the winter workshop, or fish anywhere if it's not winter up there.",
				visit(WINTER), hits(FISHING, 15));
		boardAny(r, MEDIUM, "fb_snow", "Snowball Season", "tinsel",
				"Fight on the winter island, or anywhere at all if winter is far away.",
				hits(COMBAT, 150, WINTER), hits(COMBAT, 300));
		boardAny(r, HARD, "fb_frozen", "Frozen Lines", "tinsel",
				"Winter sea creatures, or ordinary ones if the season isn't on your side.",
				seaCreature(Rarity.COMMON, 25, WINTER), seaCreature(Rarity.UNCOMMON, 25));
		board(r, BRUTAL, "fb_jolly", "A Very Long Winter", "tinsel",
				"Gain a skill level, any skill. Tinsel will ring every bell in town.", levelUp(null, 1));
		board(r, IMPOSSIBLE, "fb_yeti", "The Yeti Bell", "tinsel",
				"A sea creature, {rarityup}. In winter. On purpose.", seaCreature(Rarity.LEGENDARY, 1, WINTER));

		boardAny(r, EASY, "fb_springs", "Hot Springs", "tinsel",
				"The workshop up there has a hot spring, if you can believe it. Go and sit in it, or fish somewhere warm if winter is far away.",
				area("Hot Springs"), hits(FISHING, 20));
		boardAny(r, MEDIUM, "fb_rounds", "Workshop Rounds", "tinsel",
				"Tinsel wants the whole winter workshop checked: six places. Out of season, a good long fight anywhere will do.",
				explore(WINTER, 6), hits(COMBAT, 250));

		boardAny(r, EASY, "fb_gifts", "Gift Baskets", "tinsel",
				"Tinsel fills a basket for every house in town. Clear the snow-things at the workshop, or out of season bring two hundred crops instead.",
				hits(COMBAT, 40, WINTER), hits(FARMING, 200));
		boardAny(r, MEDIUM, "fb_glacial", "The Glacial Cave", "tinsel",
				"There's ice under the workshop that never melts. Mine it, or any stone at all while the workshop is shut.",
				hitsIn(MINING, 200, "Glacial Cave"), hits(MINING, 400));
		boardAny(r, MEDIUM, "fb_ponds", "Frozen Ponds", "tinsel",
				"Fish the frozen ponds of the workshop. When it isn't winter up there, six uncommon sea creatures will warm Tinsel just as well.",
				hitsIn(FISHING, 25, "Jerry Pond", "Sunken Jerry Pond", "Reflective Pond").called("in the workshop's ponds"),
				seaCreature(Rarity.UNCOMMON, 6));
		boardAny(r, HARD, "fb_cold_snap", "Cold Snap", "tinsel",
				"Hold back the cold at the workshop five hundred times over, or put in a long, hard day of fighting anywhere else.",
				hits(COMBAT, 500, WINTER), xp(COMBAT, 0.2, 15000));
	}

	private static void stillcourt() {
		String r = "stillcourt";
		board(r, MEDIUM, "sc_light", "Light for the Court", "ama",
				"Gain a lot of experience, any skill. Every bit of it reaches the sunset.", xp(null, 0.1, 50000));
		board(r, HARD, "sc_pet", "A Small Companion", "ama",
				"Get a PET DROP. Ama says everyone deserves company at the end.", petDrop(1));
		board(r, HARD, "sc_masters", "Many Masters", "ama",
				"Gain a level in three different skills. Any three.", levelUp(null, 3));
		board(r, BRUTAL, "sc_all", "All the Light There Is", "ama",
				"Gain five skill levels, any skills.", levelUp(null, 5));
		board(r, IMPOSSIBLE, "sc_ten", "Ten Sunsets", "ama",
				"Gain ten skill levels. Ama will remember you as long as she remembers anything.", levelUp(null, 10));

		boardAll(r, MEDIUM, "sc_dayspent", "A Day Well Spent", "ama",
				"Ama remembers days with work in the fields, the mines and the wilds all at once. Give her one more.",
				xp(FARMING, 0.03, 3000), xp(MINING, 0.03, 3000), xp(COMBAT, 0.03, 3000));
		board(r, MEDIUM, "sc_tour", "The Grand Tour", "ama",
				"Set foot on six different islands. Ama wants to hear about the whole sky before the sun goes down.",
				wander(6));
		boardAll(r, HARD, "sc_evening", "A Busy Evening", "ama",
				"Two slayer bosses, {1tierup}, two dungeon runs, {2floorup}, and a Kuudra. Ama calls that a busy evening.",
				slayer("", 3, 2), dungeon(5, false, 2), kuudra(1, 1));
		boardAll(r, BRUTAL, "sc_shine", "Everything Shines", "ama",
				"Every kind of light the sky has, gathered for the last sunset. Ama will wait. She's good at waiting.",
				slayer("", 4, 3), dungeon(6, false, 3), kuudra(3, 2), dragon("", 2));

		board(r, EASY, "sc_small", "Small Lights", "ama",
				"Set foot on three different islands. Ama only wants to hear that the sky is still out there.",
				wander(3));
		boardAny(r, MEDIUM, "sc_steady", "A Steady Hand", "ama",
				"One fine piece of work, whichever kind you like: {1arank} run, a slayer boss or a Kuudra.",
				dungeonRank("S", 3, 1), slayer("", 3, 1), kuudra(2, 1));
		boardAll(r, HARD, "sc_lanterns", "Every Lantern Lit", "ama",
				"The sunset is made of the light of every lantern. Four skills, each one a long afternoon.",
				xp(FARMING, 0.1, 10000), xp(FISHING, 0.1, 10000), xp(FORAGING, 0.1, 10000), xp(MINING, 0.1, 10000));
	}

	// --- co-op ------------------------------------------------------------------------

	private static void coop() {
		coop("co_road", MEDIUM, "Two Lanterns, One Road",
				"Between the two of you, gain a great deal of experience in any skill.", xpFixed(null, 40000));
		coop("co_harvest", MEDIUM, "Shared Harvest",
				"Farm together. Your crops and your partner's all go in the same barn.", hits(FARMING, 6000));
		coop("co_lines", MEDIUM, "Twin Lines",
				"Reel in forty sea creatures between you.", seaCreature(Rarity.COMMON, 40));
		coop("co_back", HARD, "Back to Back",
				"Defeat a thousand creatures, counting both of you.", hits(COMBAT, 1000));
		coop("co_deep", HARD, "Deep Together",
				"Twenty commissions, shared.", commission(20));
		coop("co_duo", HARD, "Dungeon Duo",
				"Six dungeon runs, {floorup}, counted together.", dungeon(4, false, 6));
		coop("co_pact", HARD, "The Slayers' Pact",
				"Eight Revenant Horrors, {tierup}, between the two of you.", slayer("zombie", 2, 8));
		coop("co_goblins", BRUTAL, "Goblin Hunters",
				"Three Golden Goblins found by either of you.", goldenGoblin(3));
		coop("co_haul", BRUTAL, "The Long Haul",
				"Two million experience in any skill, together.", xpFixed(null, 2_000_000));
		coop("co_kuudra", BRUTAL, "Twin Flames",
				"Ten Kuudra kills, {tierup}, between you.", kuudra(2, 10));
		coop("co_masters", IMPOSSIBLE, "Masters of the Deep",
				"Ten runs, {floorup}, counted together.", dungeon(5, true, 10));
		coop("co_rng", IMPOSSIBLE, "Luck Shared Is Luck Doubled",
				"Two {drop} drops between the two of you.", rareDrop(4, 2));

		coop("co_warmup", EASY, "First Steps Together",
				"Between the two of you, a little experience in any skill. Just to get the lanterns swinging.", xpFixed(null, 6000));
		coopAll("co_picnic", MEDIUM, "Picnic for Two",
				"One of you farms, one of you fishes, or both do both. Everything goes in the same basket.",
				hits(FARMING, 1500), hits(FISHING, 60));
		coop("co_shifts", MEDIUM, "Twin Shifts",
				"Ten commissions between you. Delva has started a second tally board.", commission(10));
		coop("co_sweep", HARD, "Slayer Sweep",
				"Eight slayer bosses, {tierup}, any family, counted together.", slayer("", 2, 8));
	}
}
