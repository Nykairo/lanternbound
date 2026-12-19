package dev.softwarevault.lanternbound.game.content;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Small hidden things. One in every place you can walk (poke the right bit of scenery and it
 * pokes back), and a handful that only happen if you do something odd. Each one found is
 * remembered as the flag "secret.ID"; the menu keeps count.
 *
 * @param region where it is, or "" for the odd-behaviour ones that can happen anywhere
 * @param hint   a nudge shown in the menu once you've been to the place
 * @param kept   what the menu remembers about it once it's found
 */
public final class Secrets {
	public record Secret(String id, String region, String name, String hint, String kept) {
		public String flag() {
			return "secret." + id;
		}
	}

	/** Found this many, get this charm. */
	public record Milestone(int count, String item) {
	}

	private static final Map<String, Secret> ALL = new LinkedHashMap<>();
	public static final List<Milestone> MILESTONES = List.of(new Milestone(10, "odd_compass"), new Milestone(20, "keepers_key"),
			new Milestone(-1, "small_lantern"));

	private static void spot(String id, String region, String name, String hint, String kept) {
		ALL.put(id, new Secret(id, region, name, hint, kept));
	}

	static {
		spot("hs_hive", "hearthstead", "The Humming Hive", "Somebody here hums along, a little off-key.",
				"The bees hum the Hearthstead tune. One of them sings lead.");
		spot("lv_fountain", "lanternvale", "A Wish in the Fountain", "Something glints in the square.",
				"A wished-on glimmer, \"for whoever needs it more\". You owe the fountain one.");
		spot("hb_scarecrow", "haybarrow", "The Scarecrow's Pocket", "The crows know who to ask.",
				"The scarecrow is sorry about everything. The crows haven't written back.");
		spot("ww_stump", "whisperwood", "The Door in the Stump", "Knock, and somebody very small might answer.",
				"Somebody very small said \"Not today, thank you.\"");
		spot("lw_camp", "lunewild", "The Moon Map", "A cold campfire is keeping something warm.",
				"A map of the moon. One sea is labelled \"probably cheese\".");
		spot("sk_cocoon", "silkthorn", "The Knitting Cocoon", "One cocoon is busier than the others.",
				"Something in a cocoon is knitting. It's going well.");
		spot("ah_statue", "anvilheart", "The Statue's Nose", "Dwarves build levers into everything.",
				"Somewhere far away, a bell rang once. Nothing else happened, ever.");
		spot("pd_crystal", "prismdeep", "The Singing Crystal", "One crystal hums if you hum first.",
				"Three verses and a chorus, in harmony with a rock.");
		spot("mf_frog", "mirefen", "The Blinking Frog", "Somebody here is made of stone, mostly.",
				"The stone frog blinked. You blinked back. Nobody mentions it.");
		spot("cr_banner", "cinder", "The Stitched Owl", "Look closely at the clan's colours.",
				"An owl in a scholar's hat, hidden in a war banner.");
		spot("os_box", "ossuary", "The Suggestion Box", "The residents have feedback.",
				"Every single suggestion says \"more candles\".");
		spot("sf_obelisk", "starfall", "The Obelisk's Joke", "The dots on the stone mean something.",
				"A very old joke about a chicken and the void. You still don't get it.");
		spot("sm_mirror", "seam", "The Polite Reflection", "A mirror here has manners.",
				"Your reflection waved first. You've both agreed never to mention it.");
		spot("fb_gift", "frostbell", "A Gift From Next Year", "One present has your name on it.",
				"A present from next year, in your own writing: \"you'll know why\".");
		spot("sc_tick", "stillcourt", "The Apologetic Tick", "Something here hasn't quite stopped.",
				"A shard of clock that still ticks, sorry for it. You said that's fine.");
		spot("gl_post", "gloaming", "Hollis Was Here", "Somebody carved their name into old stone, long ago.",
				"HOLLIS WAS HERE. Underneath, much newer: \"still here\".");
		spot("lt_soup", "longtable", "The Thousand-Year Soup", "It has been simmering a very long time.",
				"A thousand years of soup. It tastes of carrots and patience.");
		spot("sb_book", "storybook", "The Book With Your Name", "A spine with a name you know.",
				"The book with your name is blank in the middle. The ending says they went home.");
		spot("ds_whale", "dreamsea", "The Whale's Duet", "Stone carries sound. Listen for the biggest sleeper.",
				"Two whales, snoring in harmony, through the stone.");
		spot("ow_tree", "owlwood", "The Owl's Receipt", "The old tree has a very serious owl in it.",
				"A receipt for one owl pellet. Paid in full.");
		spot("mm_tent", "midnight", "The Card That Knew", "Somebody here reads the future, when they're in.",
				"\"You will find this card.\" It was right, which is annoying.");
		spot("gf_sock", "gulf", "The Gulf's Lost Sock", "Something soft, caught on something sharp.",
				"One striped sock, rescued from the Gulf's teeth. It has seen things.");
		spot("bl_log", "belly", "The Captain's Log", "The ship that was swallowed kept writing.",
				"\"Day three. Have been eaten. Morale surprisingly high.\"");
		spot("nm_press", "nightmill", "Do Not Press", "A sign asks you very nicely not to.",
				"The sign said not to press the dew press. You pressed the dew press.");
		spot("wh_clock", "wolfhour", "Three, Cheerfully", "The clock that stopped can still be nudged.",
				"Still three in the morning, but cheerfully now.");
		spot("rg_frost", "rimeglass", "The Frost Cat", "The frost has been drawing.",
				"The frost drew a cat. The cat looked as surprised as you.");
		spot("ch_baton", "choir", "The Dropped Baton", "The conductor left something behind.",
				"You conducted a bird. It came in a beat late.");
		spot("db_scratch", "daybreak", "Everyone Was Here", "Something small is scratched on the sun stone.",
				"Your name is on the sun stone now, with everybody else's.");
		// the odd ones: no place, just a thing to do
		spot("bench", "", "A Proper Sit Down", "Benches are for sitting. Properly. For a while.",
				"You sat down properly, for once, and nothing needed doing.");
		spot("owl_hours", "", "The Owl Hours", "The isles are different very late at night.",
				"Up very late, while the lanterns burned low. An owl approved.");
		spot("old_code", "", "The Old Code", "The title screen remembers an old trick.",
				"Up, up, down, down... Some tricks you never forget.");
		spot("dizzy", "", "Round and Round", "Great lanterns like to be walked around. A lot.",
				"Round the great lantern until the great lantern went round you.");
		spot("hundred", "", "The Hundredth Echo", "Keep catching echoes.",
				"A hundred echoes from the sky, and not one of them wasted.");
	}

	private Secrets() {
	}

	public static Secret get(String id) {
		return ALL.get(id);
	}

	public static boolean exists(String id) {
		return ALL.containsKey(id);
	}

	public static List<Secret> all() {
		return new ArrayList<>(ALL.values());
	}

	public static int total() {
		return ALL.size();
	}

	public static int found(Set<String> flags) {
		int n = 0;
		for (Secret s : ALL.values()) {
			if (flags.contains(s.flag())) {
				n++;
			}
		}
		return n;
	}

	/** The secrets hidden in one place. */
	public static List<Secret> in(String region) {
		List<Secret> out = new ArrayList<>();
		for (Secret s : ALL.values()) {
			if (s.region.equals(region)) {
				out.add(s);
			}
		}
		return out;
	}

	/** The milestone charm earned by reaching this count, or null. */
	public static String rewardAt(int count) {
		for (Milestone m : MILESTONES) {
			if (m.count == count || m.count < 0 && count == total()) {
				return m.item;
			}
		}
		return null;
	}
}
