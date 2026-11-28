package dev.softwarevault.lanternbound.game.world;

import java.util.HashMap;
import java.util.Map;

import static dev.softwarevault.lanternbound.game.world.PropDef.decal;
import static dev.softwarevault.lanternbound.game.world.PropDef.plant;
import static dev.softwarevault.lanternbound.game.world.PropDef.solid;
import static dev.softwarevault.lanternbound.game.world.PropDef.standing;

/** Every placeable object, keyed by the sprite name used in the atlas (p.NAME). */
public final class Props {
	private static final Map<String, PropDef> ALL = new HashMap<>();

	private static final int WARM = 0xFFFFC45A;
	private static final int TEAL = 0xFF71D5C2;
	private static final int VIOLET = 0xFFB585D6;
	private static final int EMBER = 0xFFF5862A;
	private static final int PALE = 0xFFCFE6F2;

	private static void add(PropDef def) {
		ALL.put(def.name(), def);
	}

	public static PropDef get(String name) {
		PropDef d = ALL.get(name);
		if (d == null) {
			throw new IllegalArgumentException("unknown prop " + name);
		}
		return d;
	}

	public static boolean exists(String name) {
		return ALL.containsKey(name);
	}

	public static Iterable<PropDef> all() {
		return ALL.values();
	}

	static {
		// greenery
		add(plant("tree_oak", -5, -6, 10, 6));
		add(plant("tree_pine", -4, -6, 8, 6));
		add(plant("tree_birch", -4, -5, 8, 5));
		add(plant("tree_fruit", -5, -6, 10, 6));
		add(plant("tree_big", -9, -9, 18, 9));
		add(plant("tree_mossy", -6, -7, 12, 7));
		add(plant("tree_dead", -4, -5, 8, 5));
		add(plant("tree_willow", -5, -6, 10, 6));
		add(plant("tree_snow", -4, -6, 8, 6));
		add(plant("tree_crystal", -4, -6, 8, 6).lit(26, TEAL));
		add(plant("tree_star", -4, -6, 8, 6).lit(22, VIOLET));
		add(plant("tree_mirror", -5, -6, 10, 6));
		add(plant("tree_still", -5, -6, 10, 6));
		add(plant("tree_grandmother", -22, -18, 44, 18).lit(40, 0xFFB4D86B));
		add(plant("bush", -7, -8, 14, 8));
		add(plant("bush_berry", -7, -8, 14, 8));
		add(plant("bush_thorn", -7, -8, 14, 8));
		add(plant("mushroom_big", -5, -6, 10, 6).lit(20, 0xFFE98A6E));
		add(plant("mushroom_glow", -4, -5, 8, 5).lit(24, TEAL));
		add(plant("cactus", -4, -6, 8, 6));
		add(plant("mangrove", -6, -6, 12, 6));
		add(decal("flowers_a"));
		add(decal("flowers_b"));
		add(decal("flowers_c"));
		add(new PropDef("grass_tuft", 1, 0, 0, 0, 0, 0, 0, 0, true, true));
		add(new PropDef("fern", 1, 0, 0, 0, 0, 0, 0, 0, false, true));
		add(new PropDef("wheat", 1, 0, 0, 0, 0, 0, 0, 0, false, true));
		add(new PropDef("cattail", 1, 0, 0, 0, 0, 0, 0, 0, false, true));
		add(decal("lily"));
		add(decal("mushroom_s"));
		add(decal("pebbles"));
		add(decal("leaves"));

		// rocks
		add(solid("rock_s", -6, -6, 12, 6));
		add(solid("rock_l", -11, -9, 22, 9));
		add(solid("rock_mossy", -11, -9, 22, 9));
		add(solid("ore_rock", -7, -7, 14, 7));
		add(solid("crystal_s", -5, -5, 10, 5).lit(22, TEAL));
		add(solid("crystal_l", -8, -7, 16, 7).lit(34, TEAL));
		add(solid("crystal_violet", -6, -6, 12, 6).lit(28, VIOLET));
		add(solid("lava_rock", -8, -7, 16, 7));
		add(solid("basalt", -6, -6, 12, 6));
		add(solid("ice_spike", -6, -5, 12, 5).lit(18, PALE));
		add(solid("stump", -6, -5, 12, 5));
		add(solid("log", -13, -6, 26, 6));
		add(solid("bone_pile", -8, -5, 16, 5));
		add(solid("end_pillar", -6, -6, 12, 6));

		// town and village bits
		add(solid("fence_h", -8, -4, 16, 4));
		add(solid("fence_v", -2, -16, 4, 16));
		add(solid("fence_post", -2, -3, 4, 3));
		add(solid("lamp", -2, -3, 4, 3).lit(46, WARM).animated(2, 0.45f));
		add(solid("lamp_hang", -2, -3, 4, 3).lit(40, WARM).animated(2, 0.5f));
		add(solid("sign", -5, -4, 10, 4));
		add(solid("well", -12, -11, 24, 11));
		add(solid("crate", -7, -8, 14, 8));
		add(solid("barrel", -6, -7, 12, 7));
		add(solid("haybale", -8, -7, 16, 7));
		add(solid("scarecrow", -3, -3, 6, 3));
		add(solid("stall_fruit", -23, -12, 46, 12));
		add(solid("stall_cloth", -23, -12, 46, 12));
		add(solid("bench", -11, -5, 22, 5));
		add(solid("notice_board", -11, -5, 22, 5));
		add(solid("patrol_post", -14, -9, 28, 9));
		add(solid("great_lantern", -13, -11, 26, 11).lit(96, WARM).animated(4, 0.18f));
		add(solid("fountain", -22, -14, 44, 14).animated(3, 0.22f));
		add(solid("statue", -8, -7, 16, 7));
		add(solid("bell_tower", -14, -12, 28, 12));
		add(solid("gravestone", -5, -4, 10, 4));
		add(solid("grave_cross", -4, -3, 8, 3));
		add(solid("cart", -14, -8, 28, 8));
		add(solid("trough", -12, -6, 24, 6));
		add(solid("beehive", -5, -6, 10, 6));
		add(solid("pumpkin", -6, -6, 12, 6));
		add(solid("windmill", -18, -18, 36, 18).animated(4, 0.2f));
		add(solid("anvil", -7, -5, 14, 5));
		add(solid("forge", -14, -10, 28, 10).lit(52, EMBER).animated(3, 0.15f));
		add(solid("mine_cart", -9, -7, 18, 7));
		add(decal("rail_h"));
		add(decal("rail_v"));
		add(solid("support_beam", -3, -4, 6, 4));
		add(solid("campfire", -7, -5, 14, 5).lit(56, EMBER).animated(4, 0.12f));
		add(solid("brazier", -5, -5, 10, 5).lit(48, EMBER).animated(3, 0.14f));
		add(solid("candles", -5, -3, 10, 3).lit(36, WARM).animated(2, 0.3f));
		add(solid("pillar", -6, -6, 12, 6));
		add(solid("pillar_broken", -6, -6, 12, 6));
		add(solid("sarcophagus", -12, -8, 24, 8));
		add(solid("obelisk", -6, -6, 12, 6).lit(40, VIOLET).animated(3, 0.3f));
		add(solid("rift_tear", -6, -4, 12, 4).lit(44, 0xFFE486AD).animated(4, 0.14f));
		add(solid("still_statue", -7, -6, 14, 6));
		add(solid("clock_shard", -6, -5, 12, 5).lit(30, PALE));
		add(solid("snowman", -6, -6, 12, 6));
		add(solid("gift_pile", -9, -6, 18, 6));
		add(solid("frog_statue", -6, -6, 12, 6));
		add(solid("cocoon", -5, -6, 10, 6));
		add(decal("web"));
		add(solid("tent_red", -16, -10, 32, 10));
		add(solid("banner", -2, -3, 4, 3));
		add(solid("chest", -7, -6, 14, 6));
		add(solid("chest_open", -7, -6, 14, 6));
		add(solid("bed", -8, -14, 16, 14));
		add(solid("garden_bed", -14, -8, 28, 8));
		add(solid("rocking_chair", -5, -5, 10, 5));
		add(standing("lantern_ground").lit(28, WARM));

		// buildings (footprint is the walls, the roof overhangs behind)
		add(solid("house_cottage", -27, -26, 54, 26));
		add(solid("house_town", -31, -30, 62, 30));
		add(solid("house_shop", -31, -30, 62, 30));
		add(solid("house_bank", -31, -30, 62, 30));
		add(solid("house_library", -31, -30, 62, 30));
		add(solid("house_smith", -31, -30, 62, 30).lit(40, EMBER));
		add(solid("house_inn", -39, -32, 78, 32));
		add(solid("town_hall", -47, -38, 94, 38));
		add(solid("barn", -39, -32, 78, 32));
		add(solid("glasshouse", -39, -28, 78, 28).lit(30, 0xFFB4D86B));
		add(solid("dwarf_house", -27, -24, 54, 24).lit(30, EMBER));
		add(solid("stilt_house", -27, -14, 54, 14));
		add(solid("silk_hut", -23, -20, 46, 20));
		add(solid("ash_hall", -39, -32, 78, 32));
		add(solid("crypt_gate", -31, -14, 62, 14));
		add(solid("snow_house", -27, -24, 54, 24).lit(30, WARM));
		add(solid("hearth_house", -27, -26, 54, 26).lit(30, WARM));
		add(solid("mirror_house", -27, -26, 54, 26));
		add(solid("still_gate", -39, -16, 78, 16));
		add(solid("portal", -14, -6, 28, 6).lit(50, VIOLET).animated(4, 0.12f));
	}

	private Props() {
	}
}
