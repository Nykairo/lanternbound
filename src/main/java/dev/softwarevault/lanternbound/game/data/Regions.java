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

	public static RegionDef get(String id) {
		RegionDef r = ALL.get(id);
		if (r == null) {
			throw new IllegalArgumentException("unknown region " + id);
		}
		return r;
	}

	public static boolean exists(String id) {
		return ALL.containsKey(id);
	}

	public static List<RegionDef> all() {
		return new ArrayList<>(ALL.values());
	}

	/** The region whose board covers this SkyBlock island, if any. */
	public static RegionDef forIsland(Island island) {
		for (RegionDef r : ALL.values()) {
			if (r.islands().contains(island)) {
				return r;
			}
		}
		return null;
	}

	private static void add(String id, String name, String tagline, EnumSet<Island> islands, int level,
			List<String> foes, String elite, String music, String ambience, int mx, int my,
			char floor, char wall, List<String> obstacles, String set, boolean side) {
		ALL.put(id, new RegionDef(id, name, tagline, islands, level, foes, elite, music, ambience, mx, my,
				floor, wall, obstacles, set, side));
	}

	static {
		add("hearthstead", "Hearthstead", "A meadow at the bottom of the sky", EnumSet.of(Island.PRIVATE_ISLAND),
				1, List.of(), "", "home", "petals", 62, 124, '.', 'H', List.of("tree_oak", "rock_s"), "meadow", false);
		add("lanternvale", "Lanternvale", "The town that hums", EnumSet.of(Island.HUB, Island.DARK_AUCTION),
				3, List.of("dimwisp", "gravelurk"), "bellghoul", "town", "fireflies", 150, 98,
				':', 'H', List.of("gravestone", "tree_dead", "rock_s", "grave_cross"), "town", false);
		add("haybarrow", "Haybarrow", "Fields that forgot the season", EnumSet.of(Island.FARMING_ISLANDS, Island.GARDEN),
				7, List.of("strawling", "crowbat"), "threshound", "fields", "petals", 94, 64,
				'.', 'H', List.of("haybale", "scarecrow", "rock_s", "pumpkin"), "fields", false);
		add("whisperwood", "Whisperwood", "Where the trees keep the world's memories", EnumSet.of(Island.PARK),
				11, List.of("barkbeetle", "sporecap", "thornfox"), "mossback", "forest", "spores", 56, 38,
				'm', 'H', List.of("tree_mossy", "mushroom_big", "rock_mossy", "stump"), "forest", false);
		add("lunewild", "Lunewild", "Moonlit marsh and the canyon beyond", EnumSet.of(Island.GALATEA, Island.TORRHUS, Island.SAFARI),
				15, List.of("moonmoth", "bogged", "antlerling"), "spirit_stag", "lune", "fireflies", 22, 82,
				'm', 'H', List.of("tree_willow", "mushroom_glow", "rock_mossy"), "lune", true);
		add("silkthorn", "Silkthorn Hollow", "Webs over everything, and someone weaving still", EnumSet.of(Island.SPIDERS_DEN),
				15, List.of("spiderling", "webspitter"), "broodguard", "silk", "motes", 112, 146,
				':', 'W', List.of("bush_thorn", "cocoon", "rock_s"), "silk", false);
		add("anvilheart", "Anvilheart", "The kingdom under the mountain", EnumSet.of(Island.GOLD_MINE, Island.DEEP_CAVERNS, Island.DWARVEN_MINES, Island.MINESHAFT),
				19, List.of("rockmite", "goblin_sneak", "glimmer_golem"), "forge_sentinel", "mines", "motes", 200, 134,
				'o', 'W', List.of("ore_rock", "support_beam", "mine_cart", "crate"), "mine", false);
		add("prismdeep", "Prismdeep", "Caves that split the light", EnumSet.of(Island.CRYSTAL_HOLLOWS),
				24, List.of("shardcrawler", "prismwisp"), "gem_colossus", "crystal", "motes", 242, 160,
				'c', 'W', List.of("crystal_s", "crystal_l", "crystal_violet"), "crystal", true);
		add("mirefen", "Mirefen", "Still water and the folk who wait by it", EnumSet.of(Island.BACKWATER_BAYOU, Island.LOTUS_ATOLL),
				23, List.of("bogfrog", "mireleech", "lantern_eel"), "gator_knight", "mire", "fireflies", 206, 58,
				'u', 'H', List.of("mangrove", "tree_willow", "rock_mossy", "frog_statue"), "swamp", false);
		add("cinder", "Cinder Reach", "Two peoples and one last flame", EnumSet.of(Island.CRIMSON_ISLE, Island.KUUDRA),
				27, List.of("ember_imp", "ash_brute", "magma_blob"), "ashen_champion", "cinder", "ash", 270, 100,
				'a', 'W', List.of("lava_rock", "basalt", "brazier"), "cinder", false);
		add("ossuary", "The Ossuary", "Where the old lamplighters rest", EnumSet.of(Island.DUNGEON_HUB, Island.DUNGEON),
				31, List.of("bone_rattler", "crypt_ghoul", "shade"), "ossuary_knight", "ossuary", "motes", 166, 34,
				'b', 'W', List.of("pillar", "pillar_broken", "sarcophagus", "bone_pile"), "crypt", false);
		add("starfall", "Starfall Rim", "The edge of the world, leaking light", EnumSet.of(Island.END),
				35, List.of("hollowfolk", "void_mote", "wyrmling"), "rimewalker", "starfall", "motes", 284, 32,
				'e', 'W', List.of("end_pillar", "crystal_violet", "obelisk"), "void", false);
		add("seam", "The Seam", "Where time tore open", EnumSet.of(Island.RIFT),
				39, List.of("mirror_imp", "tick", "echo_knight"), "paradox", "seam", "motes", 236, 14,
				'r', 'H', List.of("tree_mirror", "rift_tear", "rock_s"), "rift", false);
		add("frostbell", "Frostbell", "A bell-town that only wakes in winter", EnumSet.of(Island.WINTER),
				0, List.of("snowling", "ice_mite"), "rimefang", "frost", "snow", 28, 152,
				'*', 'H', List.of("tree_snow", "ice_spike", "snowman"), "snow", true);
		add("stillcourt", "The Still Court", "One sunset, held for a thousand years", EnumSet.noneOf(Island.class),
				43, List.of("still_sentinel", "stilled_shade"), "still_sentinel", "still", "motes", 156, 8,
				'o', 'W', List.of("still_statue", "pillar", "clock_shard"), "still", false);
	}

	private Regions() {
	}
}
