package dev.softwarevault.lanternbound.game.content;

import static dev.softwarevault.lanternbound.game.quest.Goal.burrows;
import static dev.softwarevault.lanternbound.game.quest.Goal.commission;
import static dev.softwarevault.lanternbound.game.quest.Goal.dragon;
import static dev.softwarevault.lanternbound.game.quest.Goal.dungeon;
import static dev.softwarevault.lanternbound.game.quest.Goal.dungeonRank;
import static dev.softwarevault.lanternbound.game.quest.Goal.goldenGoblin;
import static dev.softwarevault.lanternbound.game.quest.Goal.hits;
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
import static dev.softwarevault.lanternbound.game.skyblock.Island.GOLD_MINE;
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

	public static Quests build() {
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
		Quests done = q;
		q = null;
		return done;
	}

	private static void board(String region, Rank rank, String id, String title, String giver, String text, Goal goal) {
		q.add(QuestDef.board(id, region, rank, title).giver(giver).text(text).goal(goal).build());
	}

	private static void boardAny(String region, Rank rank, String id, String title, String giver, String text, Goal... goals) {
		q.add(QuestDef.board(id, region, rank, title).giver(giver).text(text).either(goals).build());
	}

	private static void story(String id, String region, Rank rank, String title, String giver, String text, Goal... options) {
		q.add(QuestDef.story(id, region, rank, title).giver(giver).text(text).either(options)
				.exp(Math.round(rank.exp * 1.6f)).glimmers(rank.glimmers * 2).build());
	}

	private static void coop(String id, Rank rank, String title, String text, Goal goal) {
		q.add(QuestDef.coop(id, "lanternvale", rank, title).giver("brin").text(text).goal(goal)
				.exp(Math.round(rank.exp * 1.4f)).build());
	}

	// --- the main story ---------------------------------------------------------------

	private static void story() {
		story("st_first_echo", "hearthstead", EASY, "The First Echo", "odile",
				"Your shadow lives up in the sky-world. Whatever it does up there rings down here. Go and do anything at all.",
				xpFixed(null, 150));
		story("st_hum", "lanternvale", EASY, "The Humming", "tamsin",
				"Lanternvale hums at night and nobody will say why. Brin thinks the graveyard. Have your shadow poke around.",
				hits(COMBAT, 30, HUB), xpFixed(null, 1500));
		story("st_bell", "lanternvale", MEDIUM, "A Bell With No Rope", "brin",
				"Something under the graveyard rings a bell that isn't there. Thin out the restless dead so we can get close.",
				slayer("zombie", 1, 1), hits(COMBAT, 120, HUB), xpFixed(null, 5000));
		story("st_seasons", "haybarrow", EASY, "Out of Season", "tuck",
				"The fields have been stuck in the same week since spring. Bring me the feeling of a real harvest.",
				xp(FARMING, 0.03, 800, FARMING_ISLANDS, GARDEN), visitor(0, 3), xpFixed(null, 3000));
		story("st_burlap", "haybarrow", MEDIUM, "A Scarecrow's Wish", "burlap",
				"I'd like to scare something properly, just once. Up there, there are pests. Squash a few for me.",
				pests(8), xp(FARMING, 0.08, 3000), xpFixed(null, 8000));
		story("st_roots", "whisperwood", MEDIUM, "Listening to Roots", "sable",
				"The trees are forgetting their own names. Fell some wood up there and the echo of it might jog them.",
				xp(FORAGING, 0.06, 2000, PARK), hits(FORAGING, 200), xpFixed(null, 10000));
		story("st_memory", "whisperwood", MEDIUM, "Grandmother's Memory", "grandmother",
				"Something gnaws my roots in the dark. Hunt for me, little one, and I will remember for you.",
				slayer("wolf", 1, 2), hits(COMBAT, 150, PARK), xpFixed(null, 14000));
		story("st_threads", "silkthorn", MEDIUM, "Loose Threads", "nix",
				"Mother sealed the hollow with silk and won't let anyone out. If the spiders up there calm down, maybe she will too.",
				hits(COMBAT, 150, SPIDERS_DEN), slayer("spider", 1, 2), xpFixed(null, 18000));
		story("st_matron", "silkthorn", HARD, "The Matron's Fear", "nix",
				"She's afraid of the grey. Show her we can stand up to things. Big things. Many of them.",
				slayer("spider", 2, 3), hits(COMBAT, 400, SPIDERS_DEN), xpFixed(null, 40000));
		story("st_cold", "anvilheart", MEDIUM, "A Cold Hearth", "orrin",
				"The great forge went out and I hid it from my people. Dig for me in the sky-mines. Every echo warms it a little.",
				commission(4), xp(MINING, 0.06, 3000, GOLD_MINE, DEEP_CAVERNS, DWARVEN_MINES, MINESHAFT), xpFixed(null, 25000));
		story("st_ore", "anvilheart", HARD, "Ore for the Heart", "delva",
				"The King means well, but a forge eats ore, not speeches. Bring the echoes of a proper shift.",
				commission(12), xp(MINING, 0.25, 15000), xpFixed(null, 60000));
		story("st_sound", "mirefen", MEDIUM, "The Sound Under Water", "marigold",
				"Guests keep wading into the mire to sleep. Something rings down there. Fish up whatever is listening.",
				seaCreature(Rarity.COMMON, 15, BACKWATER_BAYOU, LOTUS_ATOLL), xp(FISHING, 0.08, 4000), xpFixed(null, 35000));
		story("st_chime", "mirefen", HARD, "The Drowned Chime", "coil",
				"I ferried that bell here long ago. To fetch it back you'll need a line that has pulled up something rare.",
				seaCreature(Rarity.RARE, 5), xp(FISHING, 0.25, 15000), xpFixed(null, 80000));
		story("st_accord", "cinder", HARD, "Two Peoples", "sel",
				"Brakka's clans and my archivists only agree on one thing: the other side is to blame. Earn both of their respect.",
				slayer("blaze", 1, 3), trophy(0, 5), hits(COMBAT, 400, CRIMSON_ISLE), xpFixed(null, 100000));
		story("st_flame", "cinder", HARD, "The Last Flame", "brakka",
				"The deep thing wakes. Up in the sky they fight something like it. Show me you can stand against fire.",
				kuudra(1, 1), slayer("blaze", 2, 3), xpFixed(null, 140000));
		story("st_rest", "ossuary", HARD, "The Lamplighters' Rest", "ashlo",
				"The old lamplighters sleep below. The door opens only for someone who has walked a catacomb or three.",
				dungeon(3, false, 3), dungeonRank("A", 1, 2), xpFixed(null, 160000));
		story("st_sigil", "ossuary", HARD, "The Warden's Sigil", "ashlo",
				"The Warden will test you. Go deeper first, and come back with something to be proud of.",
				dungeon(5, false, 3), dungeonRank("S", 3, 1), xpFixed(null, 200000));
		story("st_rim", "starfall", HARD, "Where Light Leaks", "quenna",
				"The rim is cracking and the light drips out into nothing. Echoes from the sky's own edge might seal it.",
				dragon("", 1), slayer("enderman", 1, 2), hits(COMBAT, 300, END), xpFixed(null, 220000));
		story("st_seam", "seam", HARD, "A Tear in Time", "young_odile",
				"You know me? Funny. I don't know you yet. Help me find the loose ends of this place before it unravels.",
				slayer("vampire", 1, 2), soul(true, 3), xpFixed(null, 250000));
		story("st_stitch", "seam", HARD, "Stitches", "young_odile",
				"One more knot to tie and the needle is ready. The rift up there has more loose ends than we do.",
				soul(true, 5), slayer("vampire", 2, 2), xpFixed(null, 300000));
		story("st_sunset", "stillcourt", BRUTAL, "One Sunset Long", "ama",
				"He has held this evening for a thousand years. Bring enough light to let it end. All of it.",
				levelUp(null, 2), xpFixed(null, 500000), dungeon(6, false, 3), kuudra(2, 2));

		// side stories
		story("st_moon", "lunewild", MEDIUM, "The Moonlit Hunt", "ysolde",
				"The Moonhart has stopped running. Something's wrong with it. Hunt and forage under that strange sky for me.",
				xp(HUNTING, 0.06, 500, GALATEA, TORRHUS, SAFARI), xp(FORAGING, 0.06, 3000, GALATEA), xpFixed(null, 20000));
		story("st_prism", "prismdeep", HARD, "Light Split Seven Ways", "lumen",
				"I am a little bit of light that got lost down here. The heart of these caves is splitting. Mine its echoes.",
				commission(10, CRYSTAL_HOLLOWS), xp(MINING, 0.2, 10000, CRYSTAL_HOLLOWS), xpFixed(null, 120000));
		story("st_frost", "frostbell", MEDIUM, "The Bell That Sleeps", "tinsel",
				"Frostbell only wakes when the sky has a winter. Visit the frozen workshop up there, or bring me cold work.",
				visit(WINTER), seaCreature(Rarity.COMMON, 10, WINTER), xpFixed(null, 30000));
	}

	// --- board quests -----------------------------------------------------------------

	private static void hearthstead() {
		String r = "hearthstead";
		board(r, EASY, "hs_garden", "Odile's Window Box", "odile",
				"Grow anything up there on your own island. Odile wants to know it still works.", xp(FARMING, 0.02, 300, PRIVATE_ISLAND));
		board(r, EASY, "hs_chop", "Kindling", "odile",
				"Chop a little wood on your island. The echoes keep the cottage warm.", hits(FORAGING, 40, PRIVATE_ISLAND));
		board(r, EASY, "hs_dig", "Pip's Pebbles", "pip",
				"Pip likes shiny echoes. Mine a few blocks anywhere.", hits(MINING, 60));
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
	}

	private static void lanternvale() {
		String r = "lanternvale";
		board(r, EASY, "lv_watch", "Night Watch", "brin",
				"The watch is short-handed. Have your shadow clear some trouble in the Hub.", hits(COMBAT, 40, HUB));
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
				"Brin's drill: three tier III bosses, any family, no complaining. Make it Revenants.", slayer("zombie", 3, 3));
		board(r, HARD, "lv_souls", "Little Lights", "quill",
				"Fairy souls glow like baby lanterns. Quill is writing a book. You find the souls.", soul(false, 5));
		board(r, BRUTAL, "lv_rng", "Garran's Lucky Hammer", "garran",
				"Garran wants a story worth telling at the forge. Bring the echo of a CRAZY RARE drop.", rareDrop(3, 1));
		board(r, BRUTAL, "lv_revs", "The Restless Hundred", "rook",
				"Rook remembers a winter when the dead didn't stay down. Ten tier IV Revenants should even the score.", slayer("zombie", 4, 10));
		board(r, IMPOSSIBLE, "lv_atoned", "Rook's Last Watch", "rook",
				"Twenty-five Revenant Horrors at tier V. Rook says no one's ever done it. Rook might be right.", slayer("zombie", 5, 25));
		board(r, IMPOSSIBLE, "lv_insane", "The Mayor's Impossible Medal", "bramble",
				"Bramble had a medal made for an INSANE drop. It has been in a drawer for eleven years.", rareDrop(4, 1));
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
				"Some visitors are a big deal. Accept offers from uncommon or better ones.", visitor(1, 5));
		board(r, MEDIUM, "hb_crops", "Ten Thousand Stalks", "tuck",
				"Break a mountain of crops. Tuck has a scale and he will use it.", hits(FARMING, 2500));
		board(r, HARD, "hb_pest_war", "The Pest War", "burlap",
				"Burlap has declared war on pests. You are the army.", pests(40));
		board(r, HARD, "hb_barn", "Bigger Barn", "tuck",
				"A whole season's worth of farming. The new barn won't fill itself.", xp(FARMING, 0.3, 20000));
		board(r, HARD, "hb_legendary", "Very Important Visitors", "fenn",
				"Accept offers from rare or better visitors. Fenn will bake you something.", visitor(2, 8));
		board(r, BRUTAL, "hb_level", "Green Thumbs", "tuck",
				"Gain two Farming levels. Tuck says that's how you know you mean it.", levelUp(FARMING, 2));
		board(r, IMPOSSIBLE, "hb_legend", "The Endless Field", "tuck",
				"Five Farming levels. Tuck's great-grandfather did it, supposedly, with a spoon.", levelUp(FARMING, 5));
		board(r, IMPOSSIBLE, "hb_mythic", "The Mythic Guest", "fenn",
				"Accept the offers of five legendary or better visitors. Fenn hasn't slept since hearing about them.", visitor(4, 5));
	}

	private static void whisperwood() {
		String r = "whisperwood";
		board(r, EASY, "ww_logs", "Firewood for Elm", "elm",
				"Chop a little in the Park. Elm will thank the trees for you.", hits(FORAGING, 80, PARK));
		board(r, EASY, "ww_wood", "Sawdust Echoes", "sable",
				"Any foraging, anywhere. The forest likes the sound.", xp(FORAGING, 0.025, 1000));
		board(r, MEDIUM, "ww_howl", "The Howling Cave", "sable",
				"Wolves pace the cave in the Park. Sable wants them pacing somewhere else.", hits(COMBAT, 150, PARK));
		board(r, MEDIUM, "ww_sven", "Packmasters", "elm",
				"Two Sven Packmasters, tier II or higher. The wood remembers wolves.", slayer("wolf", 2, 2));
		board(r, MEDIUM, "ww_grove", "Grove Keeper", "elm",
				"A long afternoon of foraging. The grove counts every log.", xp(FORAGING, 0.09, 5000));
		board(r, HARD, "ww_timber", "Timber!", "sable",
				"Sable's bet: you can't fell three thousand logs. Prove her wrong.", hits(FORAGING, 3000));
		board(r, HARD, "ww_pack", "The Whole Pack", "elm",
				"Five tier III Packmasters. The old wolves will understand.", slayer("wolf", 3, 5));
		board(r, BRUTAL, "ww_forester", "Old Forester", "grandmother",
				"Grow two Foraging levels. Grandmother Oak will grow a ring in your honour.", levelUp(FORAGING, 2));
		board(r, BRUTAL, "ww_alpha", "Alpha of the Pack", "sable",
				"Ten tier IV Packmasters. Sable will carve your name into a stump.", slayer("wolf", 4, 10));
		board(r, IMPOSSIBLE, "ww_ancient", "As Old as the Wood", "grandmother",
				"Five Foraging levels. Grandmother Oak says this took her four hundred years.", levelUp(FORAGING, 5));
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
	}

	private static void silkthorn() {
		String r = "silkthorn";
		board(r, EASY, "sk_spiders", "Cobweb Duty", "nix",
				"Clear a few spiders in the Spider's Den. Nix says they're cousins, but rude ones.", hits(COMBAT, 50, SPIDERS_DEN));
		board(r, EASY, "sk_string", "String Theory", "nix",
				"Any combat at all. Nix collects the echoes of thread.", xp(COMBAT, 0.025, 800));
		board(r, MEDIUM, "sk_brood", "Broodfathers", "nix",
				"Two Tarantula Broodfathers, tier II or higher.", slayer("spider", 2, 2));
		board(r, MEDIUM, "sk_den", "Den Sweep", "vey",
				"Matron Vey wants the den quiet for her little ones.", hits(COMBAT, 250, SPIDERS_DEN));
		board(r, HARD, "sk_nest", "The Deep Nest", "vey",
				"Four tier III Broodfathers. Vey will weave you a scarf.", slayer("spider", 3, 4));
		board(r, HARD, "sk_fighter", "Silk and Steel", "nix",
				"A long day of fighting. Any kind.", xp(COMBAT, 0.3, 20000));
		board(r, BRUTAL, "sk_matron", "The Matron's Approval", "vey",
				"Ten tier IV Broodfathers. Vey doesn't approve of many things.", slayer("spider", 4, 10));
		board(r, IMPOSSIBLE, "sk_legend", "Eight Legs, Twenty Five Times", "vey",
				"Twenty-five tier V Broodfathers. Vey will tell the story to her great-grandchildren.", slayer("spider", 5, 25));
	}

	private static void anvilheart() {
		String r = "anvilheart";
		board(r, EASY, "ah_gold", "A Bit of Gold", "gizzle",
				"Gizzle needs gold for a gadget he won't explain. Mine in the Gold Mine.", hits(MINING, 150, GOLD_MINE, DEEP_CAVERNS));
		board(r, EASY, "ah_commission", "One Shift", "delva",
				"Finish two commissions. Delva keeps a tally board.", commission(2));
		board(r, MEDIUM, "ah_deep", "Down the Caverns", "delva",
				"Mine the deep caverns and the dwarven tunnels for a good while.", xp(MINING, 0.08, 5000, DEEP_CAVERNS, DWARVEN_MINES, MINESHAFT));
		board(r, MEDIUM, "ah_shifts", "Double Shift", "delva",
				"Six commissions. Delva will let you wear the hard hat.", commission(6));
		board(r, MEDIUM, "ah_goblins", "Goblin Trouble", "gizzle",
				"Gizzle's cousins are causing trouble in the mines. Rough them up a bit.", hits(COMBAT, 120, DWARVEN_MINES));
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
				"A RARE drop or better, from anywhere. Lumen is hoarding.", rareDrop(1, 3));
		board(r, HARD, "pd_heart", "Heart of the Mountain", "lumen",
				"Twelve Crystal Hollows commissions.", commission(12, CRYSTAL_HOLLOWS));
		board(r, BRUTAL, "pd_rng", "Crazy Lucky", "lumen",
				"Two CRAZY RARE drops. Lumen promises not to be jealous.", rareDrop(3, 2));
		board(r, IMPOSSIBLE, "pd_insane", "The Brightest Gem", "lumen",
				"Three INSANE drops. Lumen will glow so bright the caves turn white.", rareDrop(4, 3));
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
				"Rare or better sea creatures. Coil has seen them come up only twice.", seaCreature(Rarity.RARE, 10));
		board(r, HARD, "mf_silver", "Silver Scales", "marigold",
				"Silver trophy fish or better. The good wall, not the regular wall.", trophy(1, 5));
		board(r, BRUTAL, "mf_legend", "Legends of the Mire", "coil",
				"Three legendary or better sea creatures. Coil will row you anywhere, for free, forever.", seaCreature(Rarity.LEGENDARY, 3));
		board(r, BRUTAL, "mf_angler", "Old Angler", "coil",
				"Gain two Fishing levels.", levelUp(FISHING, 2));
		board(r, IMPOSSIBLE, "mf_diamond", "The Diamond Wall", "marigold",
				"Five Diamond trophy fish. The wall is technically still being built.", trophy(3, 5));
		board(r, IMPOSSIBLE, "mf_mythic", "The Mythic Deep", "coil",
				"A mythic sea creature. Coil has never seen one. He'd like to, before he retires.", seaCreature(Rarity.MYTHIC, 1));
	}

	private static void cinder() {
		String r = "cinder";
		board(r, EASY, "cr_imps", "Ashes, Ashes", "brakka",
				"Fight on the Crimson Isle. Brakka respects anyone who comes back singed.", hits(COMBAT, 60, CRIMSON_ISLE));
		board(r, EASY, "cr_lava", "Fishing in Fire", "sel",
				"Catch a trophy fish. Sel is studying how they survive the heat.", trophy(0, 1));
		board(r, MEDIUM, "cr_blaze", "Demonlords", "brakka",
				"Two Inferno Demonlords. Any tier. Brakka is generous today.", slayer("blaze", 1, 2));
		board(r, MEDIUM, "cr_isle", "Long Day on the Isle", "sel",
				"Fight on the Crimson Isle for a good while.", xp(COMBAT, 0.09, 6000, CRIMSON_ISLE));
		board(r, HARD, "cr_kuudra", "The Deep Thing Above", "brakka",
				"Defeat Kuudra twice. Brakka says it's practice.", kuudra(1, 2));
		board(r, HARD, "cr_demonlords", "Demonlord Week", "sel",
				"Four tier III Demonlords. Sel will take notes from a safe distance.", slayer("blaze", 3, 4));
		board(r, HARD, "cr_trophies", "The Archive Collection", "sel",
				"Eight trophy fish of silver or better.", trophy(1, 8));
		board(r, BRUTAL, "cr_burning", "Burning Kuudra", "brakka",
				"Five Kuudra runs at tier III or above.", kuudra(3, 5));
		board(r, BRUTAL, "cr_demon", "The Demon's Due", "sel",
				"Eight tier IV Demonlords.", slayer("blaze", 4, 8));
		board(r, IMPOSSIBLE, "cr_infernal", "Infernal", "brakka",
				"Ten Infernal Kuudra kills. Brakka would give you his chair. He loves that chair.", kuudra(5, 10));
	}

	private static void ossuary() {
		String r = "ossuary";
		board(r, EASY, "os_run", "A Walk Underground", "ashlo",
				"Clear any dungeon run. Ashlo will light a candle for you.", dungeon(0, false, 1));
		board(r, MEDIUM, "os_floors", "Deeper Floors", "ashlo",
				"Three runs on floor 3 or higher.", dungeon(3, false, 3));
		board(r, MEDIUM, "os_grade", "Good Marks", "ashlo",
				"Two runs with an A rank or better.", dungeonRank("A", 1, 2));
		board(r, HARD, "os_s", "S Is for Steady", "ashlo",
				"Three S rank runs on floor 4 or higher.", dungeonRank("S", 4, 3));
		board(r, HARD, "os_f6", "The Sixth Floor", "ashlo",
				"Five runs on floor 6 or higher.", dungeon(6, false, 5));
		board(r, BRUTAL, "os_master", "Master's Path", "ashlo",
				"Five Master Mode runs.", dungeon(1, true, 5));
		board(r, BRUTAL, "os_f7", "The Seventh Floor", "ashlo",
				"Three S rank runs on floor 7.", dungeonRank("S", 7, 3));
		board(r, IMPOSSIBLE, "os_splus", "Perfect Rest", "ashlo",
				"Three S+ runs in Master Mode 7. The old lamplighters would stand up and clap, if they could.", dungeonRank("S+", 14, 3));
	}

	private static void starfall() {
		String r = "starfall";
		board(r, EASY, "sf_end", "Edge of the World", "quenna",
				"Fight a while in the End.", hits(COMBAT, 60, END));
		board(r, MEDIUM, "sf_seraph", "Voidgloom", "quenna",
				"Two Voidgloom Seraphs. Quenna saw them in a dream.", slayer("enderman", 1, 2));
		board(r, MEDIUM, "sf_void", "Void Watch", "quenna",
				"A long fight in the End.", xp(COMBAT, 0.08, 6000, END));
		board(r, HARD, "sf_dragon", "Dragonfall", "quenna",
				"Take part in two dragon fights.", dragon("", 2));
		board(r, HARD, "sf_gloom", "Gloom and Glory", "quenna",
				"Four tier III Voidgloom Seraphs.", slayer("enderman", 3, 4));
		board(r, BRUTAL, "sf_superior", "The Superior One", "quenna",
				"Defeat a Superior Dragon. Quenna has been waiting all her life to see one in the stars.", dragon("superior", 1));
		board(r, BRUTAL, "sf_tier4", "Seraph's Shadow", "quenna",
				"Eight tier IV Voidgloom Seraphs.", slayer("enderman", 4, 8));
		board(r, IMPOSSIBLE, "sf_legend", "Rim of Legends", "quenna",
				"Twenty tier IV Voidgloom Seraphs and nothing less. The stars are watching.", slayer("enderman", 4, 20));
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
				"Four tier III Bloodfiends.", slayer("vampire", 3, 4));
		board(r, HARD, "sm_souls", "Every Loose End", "young_odile",
				"Find six Enigma Souls.", soul(true, 6));
		board(r, BRUTAL, "sm_fiend", "The Fiend's Night", "young_odile",
				"Eight tier IV Bloodfiends.", slayer("vampire", 4, 8));
		board(r, IMPOSSIBLE, "sm_all", "Time, Stitched", "young_odile",
				"Twenty Enigma Souls. Every loose end of time, tied.", soul(true, 20));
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
				"A legendary sea creature. In winter. On purpose.", seaCreature(Rarity.LEGENDARY, 1, WINTER));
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
				"Six dungeon runs on floor 4 or higher, counted together.", dungeon(4, false, 6));
		coop("co_pact", HARD, "The Slayers' Pact",
				"Eight tier II Revenant Horrors, between the two of you.", slayer("zombie", 2, 8));
		coop("co_goblins", BRUTAL, "Goblin Hunters",
				"Three Golden Goblins found by either of you.", goldenGoblin(3));
		coop("co_haul", BRUTAL, "The Long Haul",
				"Two million experience in any skill, together.", xpFixed(null, 2_000_000));
		coop("co_kuudra", BRUTAL, "Twin Flames",
				"Ten Kuudra kills at tier II or higher, between you.", kuudra(2, 10));
		coop("co_masters", IMPOSSIBLE, "Masters of the Deep",
				"Ten Master Mode runs on floor 5 or higher, counted together.", dungeon(5, true, 10));
		coop("co_rng", IMPOSSIBLE, "Luck Shared Is Luck Doubled",
				"Two INSANE drops between the two of you.", rareDrop(4, 2));
	}
}
