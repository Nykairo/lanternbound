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
	private static final int STAR = 0xFFFFE6A0;
	private static final int DREAM = 0xFFE0B8FF;
	private static final int DAWN = 0xFFFFD27A;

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
		add(plant("tree_grandmother", -22, -18, 44, 18));
		add(plant("tree_grandmother_lit", -22, -18, 44, 18).lit(70, 0xFFDDF08A));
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
		add(solid("obelisk", -12, -7, 24, 7).lit(40, VIOLET).animated(3, 0.3f));
		add(solid("obelisk_lit", -12, -7, 24, 7).lit(80, PALE).animated(3, 0.3f));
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

		// --- the Night Road ---
		// the twelve gates, one at the end of every hour of the night, each with its numeral
		add(solid("hour_gate_1", -24, -7, 48, 7));
		add(standing("hour_gate_1_open").lit(34, STAR));
		add(solid("hour_gate_2", -24, -7, 48, 7));
		add(standing("hour_gate_2_open").lit(34, STAR));
		add(solid("hour_gate_3", -24, -7, 48, 7));
		add(standing("hour_gate_3_open").lit(34, STAR));
		add(solid("hour_gate_4", -24, -7, 48, 7));
		add(standing("hour_gate_4_open").lit(34, STAR));
		add(solid("hour_gate_5", -24, -7, 48, 7));
		add(standing("hour_gate_5_open").lit(34, STAR));
		add(solid("hour_gate_6", -24, -7, 48, 7));
		add(standing("hour_gate_6_open").lit(34, STAR));
		add(solid("hour_gate_7", -24, -7, 48, 7));
		add(standing("hour_gate_7_open").lit(34, STAR));
		add(solid("hour_gate_8", -24, -7, 48, 7));
		add(standing("hour_gate_8_open").lit(34, STAR));
		add(solid("hour_gate_9", -24, -7, 48, 7));
		add(standing("hour_gate_9_open").lit(34, STAR));
		add(solid("hour_gate_10", -24, -7, 48, 7));
		add(standing("hour_gate_10_open").lit(34, STAR));
		add(solid("hour_gate_11", -24, -7, 48, 7));
		add(standing("hour_gate_11_open").lit(34, STAR));
		add(solid("hour_gate_12", -24, -7, 48, 7));
		add(standing("hour_gate_12_open").lit(34, STAR));
		// first hour: the Gloaming Stair
		add(solid("star_post", -2, -3, 4, 3));
		add(solid("star_post_lit", -2, -3, 4, 3).lit(44, STAR).animated(3, 0.3f));
		add(plant("night_tree", -3, -3, 6, 3).lit(18, STAR));
		// second hour: the Long Table
		add(solid("long_table", -24, -8, 48, 8).lit(40, WARM).animated(2, 0.4f));
		add(solid("table_chair", -4, -3, 8, 3));
		add(solid("soup_pot", -8, -5, 16, 5).lit(44, EMBER).animated(3, 0.2f));
		// third hour: Storybook Vale
		add(solid("giant_book", -18, -8, 36, 8));
		add(plant("ink_tree", -3, -3, 6, 3));
		add(standing("lost_page"));
		add(solid("lighthouse_small", -6, -5, 12, 5).lit(40, WARM).animated(2, 0.6f));
		// fourth hour: the Sea of Sleep
		add(standing("dream_bubble").lit(30, DREAM).animated(4, 0.25f));
		add(plant("dream_coral", -3, -3, 6, 3).lit(16, DREAM));
		add(solid("lull_whale", -78, -12, 156, 12).animated(4, 0.8f));
		// fifth hour: Owlwatch Wood
		add(plant("owl_tree", -5, -4, 10, 4).animated(2, 1.4f));
		// sixth hour: the Midnight Market
		add(solid("night_stall", -12, -6, 24, 6).lit(36, WARM).animated(2, 0.5f));
		add(solid("auction_stage", -24, -10, 48, 10).lit(40, WARM));
		add(solid("fortune_tent", -14, -8, 28, 8).lit(30, VIOLET));
		// seventh hour: the Gulf, and inside the Gulp
		add(solid("gulf_tooth", -6, -4, 12, 4));
		add(standing("gulf_fang"));
		add(standing("rib_arch"));
		add(solid("swallowed_ship", -28, -10, 56, 10));
		add(solid("teacup_house", -10, -6, 20, 6).lit(30, WARM));
		add(standing("lantern_lost"));
		// eighth hour: the Night Mill
		add(solid("mill_wheel", -16, -8, 32, 8).animated(8, 0.1f));
		add(solid("dawn_oven", -14, -8, 28, 8).lit(52, EMBER).animated(3, 0.15f));
		add(solid("dew_press", -10, -6, 20, 6));
		add(solid("mist_loom", -12, -6, 24, 6));
		add(solid("mill_lever", -3, -3, 6, 3));
		add(solid("mill_lever_on", -3, -3, 6, 3).lit(24, WARM));
		add(solid("sack_pile", -6, -4, 12, 4));
		add(solid("support_beam", -3, -3, 6, 3));
		// ninth hour: the Fretting Fields
		add(plant("worry_tree", -3, -3, 6, 3));
		add(solid("crooked_house", -22, -12, 44, 12).lit(26, WARM));
		add(solid("broken_clock", -8, -6, 16, 6));
		// tenth hour: Rimeglass Mere
		add(standing("frost_fern"));
		add(solid("ice_window", -8, -4, 16, 4));
		add(solid("brazier_cold", -5, -5, 10, 5));
		add(decal("frozen_star", 2, 0.6f).lit(20, PALE));
		// eleventh hour: the Choir Cliffs
		add(solid("bird_perch", -4, -3, 8, 3));
		add(solid("note_stone", -5, -4, 10, 4));
		add(solid("note_stone_lit", -5, -4, 10, 4).lit(34, STAR).animated(3, 0.25f));
		add(decal("nest"));
		add(solid("podium", -6, -4, 12, 4));
		// twelfth hour: Daybreak Rim
		add(solid("sun_obelisk", -6, -6, 12, 6).lit(40, WARM).animated(3, 0.3f));
		add(solid("dawn_gate", -58, -10, 116, 10));
		add(standing("dawn_gate_open").lit(120, DAWN).animated(4, 0.2f));
		add(decal("cloud_puff"));
		// what the chapters talk about, and what becomes of it once the story has been there
		add(solid("long_table_laid_a", -24, -8, 48, 8).lit(46, WARM).animated(2, 0.4f));
		add(solid("long_table_laid_b", -24, -8, 48, 8).lit(46, WARM).animated(2, 0.4f));
		add(solid("long_table_laid_c", -24, -8, 48, 8).lit(46, WARM).animated(2, 0.4f));
		add(decal("star_ice_a", 4, 0.5f).lit(26, PALE));
		add(decal("star_ice_b", 4, 0.55f).lit(22, PALE));
		add(decal("star_ice_c", 4, 0.6f).lit(18, PALE));
		add(solid("long_table_dark", -24, -8, 48, 8));
		add(solid("long_table_mess", -24, -8, 48, 8));
		add(decal("great_book"));
		add(decal("great_book_empty"));
		add(decal("great_book_pup"));
		add(solid("hunt_tree", -9, -6, 18, 6).animated(2, 2.2f));
		add(solid("hunter_a", -6, -4, 12, 4).animated(2, 0.9f));
		add(solid("hunter_b", -6, -4, 12, 4).animated(2, 1.1f));
		add(standing("lantern_string").lit(58, WARM).animated(4, 0.5f));
		add(solid("stall_hours", -20, -8, 40, 8).lit(38, WARM).animated(2, 0.7f));
		add(solid("stall_masks", -20, -8, 40, 8).lit(38, WARM).animated(2, 0.6f));
		add(solid("stall_yesterdays", -20, -8, 40, 8).lit(38, WARM).animated(2, 0.8f));
		add(standing("drift_a").animated(4, 0.6f));
		add(standing("drift_b").lit(38, WARM).animated(4, 0.7f));
		add(standing("drift_c").animated(4, 0.65f));
		add(standing("drift_d").animated(4, 0.55f));
		add(standing("drift_e").animated(4, 0.75f));
		add(solid("mill_hall", -61, -22, 122, 22));
		add(solid("mill_hall_on", -61, -22, 122, 22).lit(64, WARM));
		add(solid("dawn_shed", -66, -10, 132, 10));
		add(solid("dawnmaker_cold", -30, -10, 60, 10));
		add(solid("dawnmaker_on", -30, -10, 60, 10).lit(72, WARM).animated(4, 0.32f));
		add(solid("mill_wheel_still", -16, -8, 32, 8));
		add(solid("dawn_oven_cold", -14, -8, 28, 8));
		add(solid("mill_belt", -37, -6, 74, 6));
		add(solid("mill_belt_on", -37, -6, 74, 6).animated(4, 0.16f));
		add(solid("clock_tower", -18, -12, 36, 12));
		add(solid("clock_tower_on", -18, -12, 36, 12).lit(62, WARM).animated(2, 0.9f));
		add(solid("worry_sign_a", -2, -3, 4, 3));
		add(solid("worry_sign_b", -2, -3, 4, 3));
		add(standing("fret_crop"));
		add(solid("ice_swan", -18, -8, 36, 8).lit(22, PALE));
		add(solid("sled", -15, -6, 30, 6));
		add(solid("ice_hole", -10, -8, 20, 8).animated(2, 0.8f));
		add(solid("choir_row_a", -26, -4, 52, 4));
		add(solid("choir_row_b", -26, -4, 52, 4));
		add(solid("choir_row_c", -26, -4, 52, 4));
		add(solid("choir_row_d", -26, -4, 52, 4));
		add(solid("choir_awake_a", -26, -4, 52, 4).animated(2, 0.32f));
		add(solid("choir_awake_b", -26, -4, 52, 4).animated(2, 0.28f));
		add(solid("choir_awake_c", -26, -4, 52, 4).animated(2, 0.36f));
		add(solid("choir_awake_d", -26, -4, 52, 4).animated(2, 0.3f));
		// little things to find for tales
		add(solid("candle_cold", -5, -3, 10, 3));
		add(standing("minute_shard").lit(22, PALE).animated(3, 0.3f));
		add(standing("spark_glint").lit(26, WARM).animated(3, 0.2f));
		// festivals: dressed up beside the street lamps, never in anyone's way
		add(standing("pumpkin_lantern").lit(30, EMBER).animated(2, 0.35f));
		add(standing("gift_small"));
		add(standing("snowman_small"));
		add(standing("bunting").animated(2, 0.5f));
		add(solid("cake_stall", -22, -10, 44, 10).lit(30, WARM));
		add(solid("zoo_wagon", -22, -9, 44, 9));
		// the stand by the town hall where the sky's mayor has their say
		add(solid("mayor_board", -15, -6, 30, 6));
		// lucky chests come down next to the hero, so they mustn't box anyone in
		add(standing("lucky_chest").lit(28, 0xFFFFE07A).animated(4, 0.16f));
		add(standing("lucky_chest_open").lit(18, 0xFFFFE07A));
		// inside Hearth House: what hangs on the wall is flat, the rest stands
		add(decal("home_wall"));
		add(decal("window_day"));
		add(decal("window_night"));
		add(decal("wall_postcards"));
		add(decal("rug_home"));
		add(decal("door_mat"));
		add(solid("hearth", -26, -10, 52, 10).lit(74, WARM).animated(3, 0.16f));
		add(solid("trophy_case", -26, -7, 52, 7).lit(20, WARM));
		add(solid("music_box", -8, -5, 16, 5));
		add(solid("hat_stand", -5, -4, 10, 4));
		add(solid("desk_books", -20, -8, 40, 8));
		add(solid("bed_patch", -14, -36, 28, 36));
		add(solid("bed_wool", -14, -36, 28, 36));
		add(solid("tea_table", -24, -7, 48, 7));
		add(solid("pot_plant", -5, -5, 10, 5));
		add(standing("pet_basket"));
		// and what came of it outside
		add(solid("stall_hats", -25, -10, 50, 10).lit(26, WARM));
		add(solid("rematch_bell", -18, -5, 36, 5));
		add(solid("spare_plinth", -15, -8, 30, 8));
		add(solid("hero_statue_1", -14, -8, 28, 8).lit(18, WARM));
		add(solid("hero_statue_2", -15, -9, 30, 9).lit(18, WARM));
		add(solid("hero_statue_3", -17, -9, 34, 9).lit(22, WARM));
		add(solid("hero_statue_4", -19, -10, 38, 10).lit(34, WARM));
		add(solid("little_stone_a", -5, -4, 10, 4));
		add(solid("little_stone_b", -4, -4, 8, 4));
		add(solid("little_stone_c", -5, -4, 10, 4));
		add(solid("birthday_table", -28, -12, 56, 12).lit(34, WARM).animated(2, 0.3f));
		add(standing("balloons").animated(2, 0.7f));

		// --- the long stories ---
		// the Goose Post
		add(solid("letterbox", -4, -3, 8, 3));
		add(solid("letter_office", -30, -22, 60, 22).lit(44, WARM));
		add(standing("loose_letter").lit(20, STAR).animated(4, 0.2f));
		add(solid("anvil_plaque", -20, -5, 40, 5).lit(26, WARM));
		// Ama's last round
		add(solid("field_gate", -20, -5, 40, 5).animated(4, 0.6f));
		add(solid("court_cups", -22, -8, 44, 8).animated(4, 0.35f));
		add(solid("court_gifts", -22, -8, 44, 8).animated(4, 0.35f));
		add(solid("court_clean", -22, -8, 44, 8));
		add(solid("crypt_window", -22, -8, 44, 8).lit(52, DAWN));
		add(solid("old_wall", -21, -5, 42, 5));
		// Wickby, and the things around the hole where it used to be
		add(solid("hive_house_a", -28, -26, 56, 26).lit(30, WARM));
		add(solid("hive_house_b", -28, -26, 56, 26).lit(30, WARM));
		add(solid("hive_house_c", -28, -26, 56, 26).lit(30, WARM));
		add(solid("wickery", -46, -32, 92, 32).lit(40, WARM));
		add(solid("wick_rack", -19, -4, 38, 4).animated(4, 0.4f));
		add(solid("wax_vat", -11, -7, 22, 7).lit(46, EMBER).animated(4, 0.15f));
		add(standing("washing_line").animated(4, 0.24f));
		add(solid("lamp_cold", -2, -3, 4, 3));

		// what an isle looks like until its lantern burns again, and what it gets back (see Hush)
		add(solid("great_lantern_low", -13, -11, 26, 11).lit(40, WARM).animated(6, 0.13f));
		add(new PropDef("wheat_green", 1, 0, 0, 0, 0, 0, 0, 0, false, true));
		add(solid("great_forge", -40, -12, 80, 12).lit(110, EMBER).animated(4, 0.13f));
		add(solid("great_forge_cold", -40, -12, 80, 12));
		add(solid("brazier_low", -5, -5, 10, 5).lit(22, EMBER).animated(3, 0.18f));
		add(solid("brazier_white", -5, -5, 10, 5).lit(62, PALE).animated(3, 0.14f));
		add(standing("rift_stitched"));
		add(solid("snow_house_dark", -27, -24, 54, 24));
		add(solid("silk_lantern", -3, -3, 6, 3).lit(54, WARM).animated(2, 0.6f));
		add(solid("silk_lantern_cold", -3, -3, 6, 3));
		add(standing("silk_veil"));
		add(decal("sleeper_a"));
		add(decal("sleeper_b"));
		add(decal("sleeper_c"));
		add(decal("light_leak", 4, 0.16f));
		add(standing("straw_friend"));
		add(solid("shoebox", -8, -5, 16, 5));
		add(solid("candle_stall", -23, -12, 46, 12).lit(30, WARM).animated(4, 0.18f));
		add(solid("flower_row", -23, -9, 46, 9));
		add(solid("hive_row", -27, -6, 54, 6));
		add(solid("ferry", -28, -10, 56, 10).lit(40, WARM).animated(4, 0.5f));
		add(solid("lantern_cold", -13, -11, 26, 11));
		add(solid("lone_gate", -16, -4, 32, 4));
		add(solid("white_sign", -4, -4, 8, 4));
		add(solid("mooring_post", -14, -4, 28, 4));
		add(solid("friday_crate", -13, -9, 26, 9));
		add(standing("memory_sapling").lit(24, TEAL));
		add(plant("tree_memory", -4, -5, 8, 5).lit(48, TEAL));
		// the ones who stood still
		add(decal("picnic"));
		add(solid("easel", -11, -4, 22, 4));
		add(solid("easel_done", -11, -4, 22, 4).lit(24, DAWN));
		add(plant("oak_door", -17, -12, 34, 12));
		add(standing("wall_painting"));
		// names in the brass
		add(standing("nine_lanterns").lit(84, WARM).animated(4, 0.2f));
		add(solid("second_throne", -12, -8, 24, 8));
		add(solid("dwarf_chair", -12, -8, 24, 8).lit(26, WARM));
		add(solid("name_wall", -28, -5, 56, 5).lit(34, EMBER));
		add(solid("name_wall_whole", -28, -5, 56, 5).lit(42, EMBER));
	}

	private Props() {
	}
}
