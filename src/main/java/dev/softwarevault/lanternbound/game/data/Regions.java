package dev.softwarevault.lanternbound.game.data;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.skyblock.Island;

/** The Underisles. Story order is the order they're declared in. */
public final class Regions {
	private static final Map<String, RegionDef> ALL = new LinkedHashMap<>();
	/** Rooms inside a region: walked into through a door, and never on a map or a board. */
	private static final Map<String, RegionDef> ROOMS = new LinkedHashMap<>();

	public static RegionDef get(String id) {
		RegionDef r = ALL.containsKey(id) ? ALL.get(id) : ROOMS.get(id);
		if (r == null) {
			throw new IllegalArgumentException("unknown region " + id);
		}
		return r;
	}

	public static boolean exists(String id) {
		return ALL.containsKey(id) || ROOMS.containsKey(id);
	}

	/** Every region proper; the rooms inside them are left out. */
	public static List<RegionDef> all() {
		return new ArrayList<>(ALL.values());
	}

	private static void add(String id, String name, String tagline, EnumSet<Island> islands, int level,
			List<String> foes, String elite, String music, String ambience, int mx, int my,
			char floor, char wall, List<String> obstacles, String set, boolean side) {
		ALL.put(id, new RegionDef(id, name, tagline, islands, level, foes, elite, music, ambience, mx, my,
				floor, wall, obstacles, set, side, 0, id));
	}

	/**
	 * One hour of the Night Road. Its place on the second map is worked out from the hour,
	 * like the numbers on a clock face; hour 0 is a place the map doesn't show.
	 */
	private static void hour(int hour, String id, String name, String tagline, EnumSet<Island> islands, int level,
			List<String> foes, String elite, String music, String ambience,
			char floor, char wall, List<String> obstacles, String set) {
		int mx = 160;
		int my = 94;
		if (hour > 0) {
			double a = Math.toRadians(hour * 30);
			mx = (int) Math.round(160 + 118 * Math.sin(a));
			my = (int) Math.round(94 - 70 * Math.cos(a));
		}
		ALL.put(id, new RegionDef(id, name, tagline, islands, level, foes, elite, music, ambience, mx, my,
				floor, wall, obstacles, set, false, hour > 0 ? 1 : -1, hour > 0 ? id : "gulf"));
	}

	/** Every room, like the inside of Hearth House. */
	public static List<RegionDef> rooms() {
		return new ArrayList<>(ROOMS.values());
	}

	private static void room(String id, String name, String tagline, String within, String music, char floor, String set) {
		RegionDef out = ALL.get(within);
		ROOMS.put(id, new RegionDef(id, name, tagline, EnumSet.noneOf(Island.class), out.level(), List.of(), "", music, "none",
				out.mapX(), out.mapY(), floor, 'W', List.of(), set, false, out.page(), within));
	}

	/** The regions shown on one painting of the world map, in story order. */
	public static List<RegionDef> onPage(int page) {
		List<RegionDef> out = new ArrayList<>();
		for (RegionDef r : ALL.values()) {
			if (r.page() == page) {
				out.add(r);
			}
		}
		return out;
	}

	static {
		add("hearthstead", "Hearthstead", "A meadow at the bottom of the sky", EnumSet.of(Island.PRIVATE_ISLAND),
				1, List.of(), "", "home", "petals", 62, 124, '.', 'H', List.of("tree_oak", "rock_s"), "meadow", false);
		add("lanternvale", "Lanternvale", "The town that hums", EnumSet.of(Island.HUB, Island.DARK_AUCTION),
				3, List.of("dimwisp", "gravelurk"), "bellghoul", "town", "fireflies", 150, 98,
				':', 'H', List.of("gravestone", "tree_dead", "rock_s", "grave_cross"), "town", false);
		add("haybarrow", "Haybarrow", "Fields that forgot the season", EnumSet.of(Island.FARMING_ISLANDS, Island.GARDEN),
				7, List.of("strawling", "crowbat"), "threshound", "fields", "chaff", 94, 64,
				'.', 'H', List.of("haybale", "scarecrow", "rock_s", "pumpkin"), "fields", false);
		add("whisperwood", "Whisperwood", "Where the trees keep the world's memories", EnumSet.of(Island.PARK),
				11, List.of("barkbeetle", "sporecap", "thornfox"), "mossback", "forest", "spores", 56, 38,
				'm', 'H', List.of("tree_mossy", "mushroom_big", "rock_mossy", "stump"), "forest", false);
		add("lunewild", "Lunewild", "Moonlit marsh and the canyon beyond", EnumSet.of(Island.GALATEA, Island.TORRHUS, Island.SAFARI),
				15, List.of("moonmoth", "bogged", "antlerling"), "spirit_stag", "lune", "fireflies", 22, 82,
				'm', 'H', List.of("tree_willow", "mushroom_glow", "rock_mossy"), "lune", true);
		add("silkthorn", "Silkthorn Hollow", "Webs over everything, and someone weaving still", EnumSet.of(Island.SPIDERS_DEN),
				15, List.of("spiderling", "webspitter"), "broodguard", "silk", "threads+motes", 112, 146,
				':', 'W', List.of("bush_thorn", "cocoon", "rock_s"), "silk", false);
		add("anvilheart", "Anvilheart", "The kingdom under the mountain", EnumSet.of(Island.GOLEMFORGE, Island.DEEP_CAVERNS, Island.DWARVEN_MINES, Island.MINESHAFT),
				19, List.of("rockmite", "goblin_sneak", "glimmer_golem"), "forge_sentinel", "mines", "embers", 200, 134,
				'o', 'W', List.of("ore_rock", "support_beam", "mine_cart", "crate"), "mine", false);
		add("prismdeep", "Prismdeep", "Caves that split the light", EnumSet.of(Island.CRYSTAL_HOLLOWS),
				24, List.of("shardcrawler", "prismwisp"), "gem_colossus", "crystal", "prisms", 242, 160,
				'c', 'W', List.of("crystal_s", "crystal_l", "crystal_violet"), "crystal", true);
		add("mirefen", "Mirefen", "Still water and the folk who wait by it", EnumSet.of(Island.BACKWATER_BAYOU, Island.LOTUS_ATOLL),
				23, List.of("bogfrog", "mireleech", "lantern_eel"), "gator_knight", "mire", "fireflies", 206, 58,
				'u', 'H', List.of("mangrove", "tree_willow", "rock_mossy", "frog_statue"), "swamp", false);
		add("cinder", "Cinder Reach", "Two peoples and one last flame", EnumSet.of(Island.CRIMSON_ISLE, Island.KUUDRA),
				27, List.of("ember_imp", "ash_brute", "magma_blob"), "ashen_champion", "cinder", "ash", 270, 100,
				'a', 'W', List.of("lava_rock", "basalt", "brazier"), "cinder", false);
		add("ossuary", "The Ossuary", "Where the old lamplighters rest", EnumSet.of(Island.DUNGEON_HUB, Island.DUNGEON),
				31, List.of("bone_rattler", "crypt_ghoul", "shade"), "ossuary_knight", "ossuary", "wisps+motes", 166, 34,
				'b', 'W', List.of("pillar", "pillar_broken", "sarcophagus", "bone_pile"), "crypt", false);
		add("starfall", "Starfall Rim", "The edge of the world, leaking light", EnumSet.of(Island.END),
				35, List.of("hollowfolk", "void_mote", "wyrmling"), "rimewalker", "starfall", "stardust", 284, 32,
				'e', 'W', List.of("end_pillar", "crystal_violet", "obelisk"), "void", false);
		add("seam", "The Seam", "Where time tore open", EnumSet.of(Island.RIFT),
				39, List.of("mirror_imp", "tick", "echo_knight"), "paradox", "seam", "ticks", 236, 14,
				'r', 'H', List.of("tree_mirror", "rift_tear", "rock_s"), "rift", false);
		add("frostbell", "Frostbell", "A bell-town that only wakes in winter", EnumSet.of(Island.WINTER),
				0, List.of("snowling", "ice_mite"), "rimefang", "frost", "snow", 28, 152,
				'*', 'H', List.of("tree_snow", "ice_spike", "snowman"), "snow", true);
		add("stillcourt", "The Still Court", "One sunset, held for a thousand years", EnumSet.noneOf(Island.class),
				43, List.of("still_sentinel", "stilled_shade"), "still_sentinel", "still", "motes", 156, 8,
				'o', 'W', List.of("still_statue", "pillar", "clock_shard"), "still", false);
		// not on any map until somebody says its name, and nothing in it wants to fight you
		add("wickby", "Wickby", "The sixteenth lantern, and the best wicks in the sky", EnumSet.noneOf(Island.class),
				0, List.of(), "", "wickby", "bees+petals", 22, 118, '.', 'H', List.of("beehive", "stump", "bush", "flower_row", "barrel", "flowers_c", "flowers_a", "bush_berry"), "wickby", true);

		// --- the Night Road: twelve hours under the world, in the order the sun walks them ---
		hour(1, "gloaming", "The Gloaming Stair", "Where evening steps down into night", EnumSet.of(Island.HUB, Island.PRIVATE_ISLAND),
				44, List.of("duskmoth", "wickling", "lampwisp"), "old_lamppost", "gloaming", "dusk",
				'o', 'W', List.of("star_post", "pillar_broken", "rock_s"), "stair");
		hour(2, "longtable", "The Long Table", "Supper for a thousand years, going cold", EnumSet.of(Island.FARMING_ISLANDS, Island.GARDEN, Island.BACKWATER_BAYOU),
				47, List.of("crumbling", "jelly_mold", "spoonbat"), "teapot_tyrant", "supper", "fireflies",
				'p', 'H', List.of("table_chair", "barrel", "crate"), "table");
		hour(3, "storybook", "Storybook Vale", "Every bedtime story, waiting for its ending", EnumSet.of(Island.HUB, Island.PARK),
				50, List.of("inkblot", "paper_crow", "page_soldier"), "grim_quill", "story", "letters+scraps",
				's', 'H', List.of("ink_tree", "giant_book", "rock_s"), "book");
		hour(4, "dreamsea", "The Sea of Sleep", "Shallow water, deep dreams", EnumSet.of(Island.LOTUS_ATOLL, Island.BACKWATER_BAYOU, Island.WINTER),
				53, List.of("sleepwalker", "dream_jelly", "snore_crab"), "insomniac", "dream", "bubbles",
				's', 'H', List.of("dream_coral", "rock_mossy", "lily"), "dream");
		hour(5, "owlwood", "Owlwatch Wood", "The hunters are hungry, and the night is young", EnumSet.of(Island.GALATEA, Island.SAFARI, Island.PARK),
				55, List.of("nightfox", "owlet", "bramble_boar"), "gloomhound", "hunt", "fireflies",
				'm', 'H', List.of("owl_tree", "stump", "mushroom_glow"), "owl");
		hour(6, "midnight", "The Midnight Market", "Everything is for sale, even the hour", EnumSet.of(Island.DARK_AUCTION, Island.HUB),
				58, List.of("pickpocket", "lantern_moth", "masker"), "bouncer", "midnight", "glitter",
				'=', 'W', List.of("crate", "barrel", "night_stall"), "market");
		hour(7, "gulf", "The Gulf", "The darkest hour, and something hungry in it", EnumSet.of(Island.END, Island.DUNGEON),
				60, List.of("gloomling", "nothing", "gulf_eel"), "maw", "gulf", "none",
				'o', 'W', List.of("gulf_tooth", "rock_l", "rock_s"), "gulf");
		hour(0, "belly", "Inside the Gulp", "Warm, dark, and full of lost things", EnumSet.of(Island.END),
				61, List.of("gutworm", "acid_blob"), "maw", "gulf", "bubbles",
				'u', 'W', List.of("rib_arch", "rock_s"), "belly");
		hour(8, "nightmill", "The Night Mill", "Where the morning is made", EnumSet.of(Island.DWARVEN_MINES, Island.MINESHAFT, Island.GOLEMFORGE),
				63, List.of("cogbug", "steam_wisp", "flour_golem"), "overseer", "mill", "flour",
				'p', 'W', List.of("crate", "sack_pile", "support_beam"), "mill");
		hour(9, "wolfhour", "The Fretting Fields", "Every worry walks here at three in the morning", EnumSet.of(Island.SPIDERS_DEN, Island.CRIMSON_ISLE, Island.RIFT),
				65, List.of("worry", "what_if", "dread_crow"), "doubt", "worry", "worries",
				':', 'H', List.of("worry_tree", "rock_s", "fence_post"), "worry");
		hour(10, "rimeglass", "Rimeglass Mere", "The coldest hour, and the stars freezing", EnumSet.of(Island.WINTER, Island.MINESHAFT),
				68, List.of("frostling", "ice_moth", "glass_crab"), "rimeknight", "rime", "frost+flakes",
				'*', 'H', List.of("ice_spike", "frost_fern", "rock_s"), "rime");
		hour(11, "choir", "The Choir Cliffs", "Where the birds rehearse the morning", EnumSet.of(Island.PARK, Island.GALATEA, Island.FARMING_ISLANDS),
				70, List.of("mute_moth", "shrike", "stoneface"), "silencer", "choir", "feathers",
				'o', 'W', List.of("bird_perch", "rock_s", "rock_mossy"), "choir");
		hour(12, "daybreak", "Daybreak Rim", "The edge of the night, and a door to morning", EnumSet.noneOf(Island.class),
				73, List.of("nightmoth", "dusk_knight", "falling_star"), "eclipse_guard", "daybreak", "sunmotes",
				'e', 'W', List.of("sun_obelisk", "rock_s", "pillar"), "dawn");

		// --- indoors ---
		room("home", "Hearth House", "Kettle's on. Mind the step.", "hearthstead", "home", 'p', "home");
	}

	private Regions() {
	}
}
