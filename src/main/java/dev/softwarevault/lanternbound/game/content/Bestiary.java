package dev.softwarevault.lanternbound.game.content;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.softwarevault.lanternbound.game.data.Enemies;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.save.SaveGame;

/**
 * The bestiary: a page for every place with foes, each foe with how many you have beaten
 * and one honest line about it. A page is full once everything on it has been beaten at
 * least once. Every full page has a charm pressed into it that works without being worn: foes
 * from that place take more from you. Five, fifteen and all of them earn one to wear as well.
 */
public final class Bestiary {
	/** @param region the page's place; foes in the order they turn up, the elite last */
	public record Page(RegionDef region, List<String> foes) {
	}

	/** Full pages needed for each charm; -1 means every page. */
	public static final int[][] MILESTONES = {{5, 0}, {15, 1}, {-1, 2}};
	public static final String[] CHARMS = {"field_journal", "beast_whistle", "naturalist_lens"};
	public static final int PAGE_GLIMMERS = 120;
	/** What the charm on a full page does: this much more damage to the foes on it. */
	public static final float EDGE = 0.10f;
	private static List<Page> pages;

	private static final Map<String, String> LINES = new HashMap<>();

	private static void line(String id, String text) {
		LINES.put(id, text);
	}

	static {
		line("dimwisp", "Glows just enough to see itself by. Not much else.");
		line("gravelurk", "Lives under graves. Pays no rent.");
		line("bellghoul", "Rings for attention. Never for anything good.");
		line("strawling", "A scarecrow's nephew. Scares about as well.");
		line("crowbat", "Half crow, half bat, all opinions.");
		line("threshound", "Chases carts, crows and, now and then, its tail.");
		line("barkbeetle", "Eats bark. Has never once eaten a dog.");
		line("sporecap", "Sneezes when nervous. Is always nervous.");
		line("thornfox", "Pretty, sharp, and does not want a cuddle.");
		line("mossback", "Old enough that its moss has moss.");
		line("moonmoth", "Flies at the moon every night. Has missed so far.");
		line("bogged", "Good aim, wet socks, bad mood.");
		line("antlerling", "Grew antlers before it grew sense.");
		line("spirit_stag", "Too proud to run, too quick to catch.");
		line("spiderling", "Small, eight-legged and somehow everywhere.");
		line("webspitter", "Spits webs. Has been asked politely to stop.");
		line("broodguard", "Guards the brood. The brood never says thanks.");
		line("rockmite", "A rock that bites. Pick it up at your peril.");
		line("goblin_sneak", "Shiny pockets. Not your shiny things, surely.");
		line("glimmer_golem", "Made of glimmers. Spends none of them.");
		line("forge_sentinel", "Has stood guard so long it forgot what for.");
		line("shardcrawler", "Walks on broken crystal and feels nothing. Envied.");
		line("prismwisp", "Every colour at once, and loud about it.");
		line("gem_colossus", "Big, shiny, and very much not for sale.");
		line("bogfrog", "Croaks once for yes and twice for go away.");
		line("mireleech", "Clingy, in every sense.");
		line("lantern_eel", "Brings its own light. Shines it in your eyes.");
		line("gator_knight", "Armour over armour. Overdressed for a swamp.");
		line("ember_imp", "Small, hot, and laughing at something.");
		line("ash_brute", "Hits hard. Leaves smudges.");
		line("magma_blob", "Would like a hug. Please don't.");
		line("ashen_champion", "Champion of Cinder Reach, by its own count.");
		line("bone_rattler", "Rattles. That is most of the plan.");
		line("crypt_ghoul", "Up late every night, for a few centuries now.");
		line("shade", "Stands exactly where the light isn't.");
		line("ossuary_knight", "Still on duty. Nobody told it the war ended.");
		line("hollowfolk", "Hollow, but not empty. Mostly echo.");
		line("void_mote", "A speck of nothing, buzzing about.");
		line("wyrmling", "A young star wyrm. Thinks it's very grown up.");
		line("rimewalker", "Leaves frost footprints. Has cold feet, literally.");
		line("mirror_imp", "Copies everything you do. Badly, on purpose.");
		line("tick", "Tick. Tock is somewhere else, sulking.");
		line("echo_knight", "Fights you twice: now, and a moment ago.");
		line("paradox", "Lost before you got here. Fights anyway.");
		line("snowling", "A snowball with ambitions.");
		line("ice_mite", "Tiny, frozen, and furious about both.");
		line("rimefang", "Big teeth, cold breath, no dentist.");
		line("still_sentinel", "Hadn't moved in an age. Then you walked in.");
		line("stilled_shade", "A shade that stopped. Starting again, slowly.");
		line("duskmoth", "Out at dusk, home by dawn, trouble in between.");
		line("wickling", "A candle wick that walked off on its own.");
		line("lampwisp", "Lights the stair, then stands in the way.");
		line("old_lamppost", "Tired of standing. Took it out on you.");
		line("crumbling", "Falls apart under pressure. Relatable.");
		line("jelly_mold", "Wobbles, with menace.");
		line("spoonbat", "A bat made of spoons. Clatters when it lands.");
		line("teapot_tyrant", "Short, stout, and in charge.");
		line("inkblot", "Looks like a butterfly. Bites like a dog.");
		line("paper_crow", "Folded with care. Pecks without any.");
		line("page_soldier", "Fights to the very last page.");
		line("grim_quill", "Writes dramatic endings. Mostly yours.");
		line("sleepwalker", "Not awake. Still a problem.");
		line("dream_jelly", "Floats like a dream, stings like a pillow fight.");
		line("snore_crab", "Snores sideways.");
		line("insomniac", "Hasn't slept in years. Wants company.");
		line("nightfox", "Sly, silent, and very pleased with itself.");
		line("owlet", "Who? Who indeed.");
		line("bramble_boar", "Charges first. Thinks never.");
		line("gloomhound", "Howls at the gloom. The gloom howls back.");
		line("pickpocket", "Has your glimmers. Will return them after a fight.");
		line("lantern_moth", "Wants your lantern. Can't have it.");
		line("masker", "Wears a mask over another mask.");
		line("bouncer", "Your name is not on the list.");
		line("gloomling", "A little sadness with legs.");
		line("nothing", "There is nothing there. It bites.");
		line("gulf_eel", "Long, wet, and in no hurry to leave.");
		line("gutworm", "Lives in a belly. Would like yours.");
		line("acid_blob", "Ruins boots, swords and friendships.");
		line("maw", "Big mouth. Bigger appetite.");
		line("cogbug", "A beetle full of gears. Squeaks when it runs.");
		line("steam_wisp", "Mostly hot air.");
		line("flour_golem", "Made of flour. Sneezes are a weapon here.");
		line("overseer", "Watches the mill. Watches you more.");
		line("worry", "Small at first. Grows if you keep looking at it.");
		line("what_if", "What if it wins? It won't.");
		line("dread_crow", "Caws bad news, most of it made up.");
		line("doubt", "Are you sure you can beat it? You can.");
		line("frostling", "Frosty, in both meanings.");
		line("ice_moth", "Leaves frost where it lands. Lands on you.");
		line("glass_crab", "See-through, sharp, and touchy about both.");
		line("rimeknight", "Armour of ice. Melts a little when embarrassed.");
		line("mute_moth", "Says nothing. Means it.");
		line("shrike", "Small bird, large grudge.");
		line("stoneface", "Never laughs at your jokes.");
		line("silencer", "Shh.");
		line("nightmoth", "The last moth of the night, and the boldest.");
		line("dusk_knight", "Guards the edge of morning. Badly, now.");
		line("falling_star", "Make a wish, then duck.");
		line("eclipse_guard", "Stands between you and the sun. Moves, eventually.");
	}

	private Bestiary() {
	}

	/** The flag that says a page's charm has been pressed into it. */
	public static String flag(String region) {
		return "page." + region;
	}

	/** How much harder this hero hits a foe, for having filled the page it is on. */
	public static float edge(SaveGame save, String foe) {
		for (Page p : pages()) {
			if (p.foes().contains(foe) && save.world.flags.contains(flag(p.region().id()))) {
				return 1 + EDGE;
			}
		}
		return 1;
	}

	/** Every page, in the order the road goes; places without foes have none. */
	public static synchronized List<Page> pages() {
		if (pages != null) {
			return pages;
		}
		List<Page> out = new ArrayList<>();
		for (RegionDef r : Regions.all()) {
			Set<String> foes = new LinkedHashSet<>(r.foes());
			if (!r.elite().isEmpty() && Enemies.exists(r.elite())) {
				foes.add(r.elite());
			}
			foes.removeIf(id -> !Enemies.exists(id) || Enemies.bossOnly(id));
			if (!foes.isEmpty()) {
				out.add(new Page(r, List.copyOf(foes)));
			}
		}
		pages = List.copyOf(out);
		return pages;
	}

	public static String line(String foe) {
		return LINES.getOrDefault(foe, "Not much is known. It would like to keep it that way.");
	}

	public static boolean hasLine(String foe) {
		return LINES.containsKey(foe);
	}

	public static long kills(SaveGame save, String foe) {
		return save.stats.get("kills." + foe);
	}

	public static boolean full(SaveGame save, Page p) {
		for (String foe : p.foes()) {
			if (kills(save, foe) <= 0) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Pages with their charm in, not just pages that could have one: a save from before the
	 * bestiary fills a dozen at once, and must still pass five and fifteen on the way.
	 */
	public static int fullPages(SaveGame save) {
		int n = 0;
		for (Page p : pages()) {
			if (save.world.flags.contains(flag(p.region().id()))) {
				n++;
			}
		}
		return n;
	}

	/** The charm earned at exactly this many full pages, or null. */
	public static String charmAt(int full, int total) {
		for (int[] m : MILESTONES) {
			int need = m[0] < 0 ? total : m[0];
			if (full == need) {
				return CHARMS[m[1]];
			}
		}
		return null;
	}
}
