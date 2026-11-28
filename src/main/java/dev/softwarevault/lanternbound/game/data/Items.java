package dev.softwarevault.lanternbound.game.data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.data.ItemDef.Effect;
import dev.softwarevault.lanternbound.game.data.ItemDef.Type;

/** All items. Order matters for menus: gear is listed weakest first. */
public final class Items {
	private static final Map<String, ItemDef> ALL = new LinkedHashMap<>();
	private static final Map<String, Recipe> RECIPES = new LinkedHashMap<>();

	public record Recipe(String result, int glimmers, Map<String, Integer> materials) {
	}

	public static ItemDef get(String id) {
		return ALL.get(id);
	}

	public static boolean exists(String id) {
		return ALL.containsKey(id);
	}

	public static List<ItemDef> all() {
		return new ArrayList<>(ALL.values());
	}

	public static Recipe recipe(String id) {
		return RECIPES.get(id);
	}

	public static List<Recipe> recipes() {
		return new ArrayList<>(RECIPES.values());
	}

	private static void weapon(String id, String name, int level, int atk, int crit, Effect fx, float power, int price, String desc) {
		ALL.put(id, new ItemDef(id, name, Type.WEAPON, level, atk, 0, 0, crit, 0, 0, fx, power, 0, price, desc));
	}

	private static void armor(String id, String name, int level, int def, int hp, int price, String desc) {
		ALL.put(id, new ItemDef(id, name, Type.ARMOR, level, 0, def, hp, 0, 0, 0, Effect.NONE, 0, 0, price, desc));
	}

	private static void charm(String id, String name, int atk, int def, int hp, int crit, int speed, int spark, Effect fx, float power, int price, String desc) {
		ALL.put(id, new ItemDef(id, name, Type.CHARM, 1, atk, def, hp, crit, speed, spark, fx, power, 0, price, desc));
	}

	private static void consumable(String id, String name, Effect fx, float power, float seconds, int price, String desc) {
		ALL.put(id, new ItemDef(id, name, Type.CONSUMABLE, 1, 0, 0, 0, 0, 0, 0, fx, power, seconds, price, desc));
	}

	private static void material(String id, String name, int price, String desc) {
		ALL.put(id, new ItemDef(id, name, Type.MATERIAL, 1, 0, 0, 0, 0, 0, 0, Effect.NONE, 0, 0, price, desc));
	}

	private static void key(String id, String name, String desc) {
		ALL.put(id, new ItemDef(id, name, Type.KEY, 1, 0, 0, 0, 0, 0, 0, Effect.NONE, 0, 0, 0, desc));
	}

	private static void recipe(String result, int glimmers, Object... mats) {
		Map<String, Integer> m = new LinkedHashMap<>();
		for (int i = 0; i < mats.length; i += 2) {
			m.put((String) mats[i], (Integer) mats[i + 1]);
		}
		RECIPES.put(result, new Recipe(result, glimmers, m));
	}

	static {
		weapon("twig_sword", "Twig Sword", 1, 2, 0, Effect.NONE, 0, 0, "A stick with ambition. Odile swears it has a good heart.");
		weapon("copper_blade", "Copper Blade", 4, 6, 0, Effect.NONE, 0, 90, "Honest work from the Lanternvale smithy.");
		weapon("lamplighter_blade", "Lamplighter's Blade", 8, 11, 5, Effect.NONE, 0, 0, "Odile's old blade. The hilt is still warm.");
		weapon("thornedge", "Thornedge", 12, 17, 6, Effect.NONE, 0, 520, "Grown, not forged. It hums when trees are near.");
		weapon("silkfang", "Silkfang", 16, 24, 6, Effect.SWING, 0.12f, 900, "Light as a whisper, quick as a rumour.");
		weapon("anvil_cleaver", "Anvil Cleaver", 20, 32, 4, Effect.KNOCKBACK, 0.5f, 1500, "Dwarves call it subtle. Nobody else does.");
		weapon("tidecutter", "Tidecutter", 24, 41, 7, Effect.REACH, 4, 2300, "Keeps a little water in its edge, always.");
		weapon("ember_brand", "Ember Brand", 28, 51, 8, Effect.BURN, 0.25f, 3300, "Struck foes keep smouldering for a while.");
		weapon("bonewarden", "Bonewarden", 32, 62, 8, Effect.LIFESTEAL, 0.05f, 4600, "Taken from the Ossuary. It forgives you, mostly.");
		weapon("starsplitter", "Starsplitter", 36, 74, 12, Effect.NONE, 0, 6200, "Cuts so cleanly the light needs a moment to catch up.");
		weapon("seamblade", "Seamblade", 40, 87, 10, Effect.DODGE, 0.25f, 8200, "Exists slightly ahead of itself. Rolls come back sooner.");
		weapon("dawnbringer", "Dawnbringer", 43, 104, 14, Effect.BURN, 0.35f, 0, "Every echo you ever sent down, given an edge.");

		armor("traveler_coat", "Traveler's Coat", 1, 1, 0, 0, "Patched in four places. Five, now.");
		armor("padded_vest", "Padded Vest", 4, 4, 12, 80, "Stuffed with Haybarrow straw. Smells like summer.");
		armor("glimmerweave", "Glimmerweave", 8, 8, 26, 0, "Mayor Bramble's thank-you. A little too fancy.");
		armor("bark_mail", "Bark Mail", 12, 12, 40, 480, "Living bark, pressed thin. Water it occasionally.");
		armor("silk_guard", "Silk Guard", 16, 17, 56, 860, "Weaver silk turns a blade like it's being polite.");
		armor("dwarven_plate", "Dwarven Plate", 20, 23, 76, 1400, "Built to survive a cave-in, so you'll be fine.");
		armor("mire_scales", "Mire Scales", 24, 29, 96, 2150, "Shed by a gator knight, with permission.");
		armor("ash_plate", "Ash Plate", 28, 36, 120, 3100, "Forged in Cinder Reach and still a bit warm.");
		armor("bone_mail", "Bone Mail", 32, 43, 146, 4300, "Rattles faintly when danger is near.");
		armor("starcloak", "Starcloak", 36, 51, 176, 5900, "Woven from the dark between stars.");
		armor("seam_mantle", "Seam Mantle", 40, 60, 210, 7800, "Hemmed with a thread that doesn't quite exist.");
		armor("dawnmantle", "Dawnmantle", 43, 70, 250, 0, "Warm the way mornings are.");

		charm("lantern_charm", "Lantern Charm", 0, 0, 0, 0, 0, 20, Effect.NONE, 0, 150, "Odile's spare lantern, small enough to wear. Max Spark +20.");
		charm("clover_charm", "Four-Leaf Clover", 0, 0, 0, 6, 0, 0, Effect.NONE, 0, 260, "Critical chance +6%.");
		charm("swift_feather", "Swift Feather", 0, 0, 0, 0, 8, 0, Effect.NONE, 0, 300, "Move speed +8%.");
		charm("heart_locket", "Heart Locket", 0, 0, 40, 0, 0, 0, Effect.NONE, 0, 320, "Max HP +40. There's a tiny painting inside.");
		charm("whetstone", "Pocket Whetstone", 6, 0, 0, 0, 0, 0, Effect.NONE, 0, 340, "Attack +6.");
		charm("turtle_shell", "Turtle Shell", 0, 7, 0, 0, 0, 0, Effect.NONE, 0, 340, "Defense +7.");
		charm("ember_stone", "Ember Stone", 0, 0, 0, 0, 0, 0, Effect.BURN, 0.15f, 900, "Hits make foes burn.");
		charm("moss_amulet", "Moss Amulet", 0, 0, 0, 0, 0, 0, Effect.REGEN, 1.5f, 700, "Slowly mends you when nothing is hitting you.");
		charm("magnet_ring", "Magnet Ring", 0, 0, 0, 0, 0, 0, Effect.MAGNET, 2f, 250, "Loot drifts to you from much further away.");
		charm("fortune_coin", "Fortune Coin", 0, 0, 0, 0, 0, 0, Effect.FORTUNE, 0.25f, 1200, "Patrols pay 25% more glimmers.");
		charm("echo_bell", "Echo Bell", 0, 0, 0, 0, 0, 10, Effect.COOLDOWN, 0.2f, 1600, "Skills recover 20% faster.");
		charm("vigil_ember", "Vigil's Ember", 8, 8, 60, 8, 5, 30, Effect.NONE, 0, 0, "What he left behind. It doesn't feel cold anymore.");

		consumable("honey_bread", "Honey Bread", Effect.HEAL, 0.35f, 0, 30, "Restores 35% HP. Still warm from Hearthstead.");
		consumable("hearty_stew", "Hearty Stew", Effect.HEAL, 0.7f, 0, 95, "Restores 70% HP. Mostly potatoes, mostly love.");
		consumable("lantern_oil", "Lantern Oil", Effect.SPARK, 60f, 0, 45, "Restores 60 Spark.");
		consumable("ember_tonic", "Ember Tonic", Effect.ATK_UP, 0.25f, 60, 90, "Attack +25% for 60 seconds.");
		consumable("iron_draught", "Iron Draught", Effect.DEF_UP, 0.4f, 60, 90, "Defense +40% for 60 seconds.");
		consumable("swiftleaf", "Swiftleaf", Effect.SPEED_UP, 0.25f, 45, 70, "Move speed +25% for 45 seconds.");
		consumable("phoenix_feather", "Phoenix Feather", Effect.REVIVE, 0.5f, 0, 450, "If you fall, get back up with half your HP. Used up.");
		ALL.put("echo_crate", new ItemDef("echo_crate", "Echo Crate", Type.CRATE, 1, 0, 0, 0, 0, 0, 0, Effect.OPEN, 0, 0, 0, "A box of condensed echoes. Open it from your bag."));

		material("wisp_dust", "Wisp Dust", 6, "Glitters, then forgets to. Found on Hush Hill.");
		material("straw_twine", "Straw Twine", 8, "Unravelled from Haybarrow strawlings.");
		material("bark_chip", "Bark Chip", 10, "Whisperwood bark. It remembers being a tree.");
		material("moon_silk", "Moon Silk", 14, "Spun by Lunewild moths at midnight.");
		material("spider_silk", "Weaver Silk", 14, "Stronger than it has any right to be.");
		material("ore_chunk", "Ore Chunk", 18, "Anvilheart ore, warm and heavy.");
		material("prism_shard", "Prism Shard", 26, "Splits lantern light into colours you can't name.");
		material("mire_scale", "Mire Scale", 22, "Slick, green, surprisingly tough.");
		material("ember_core", "Ember Core", 30, "A heart of fire that never quite goes out.");
		material("old_bone", "Old Bone", 34, "From the Ossuary. Be polite to it.");
		material("star_glass", "Star Glass", 40, "Fallen starlight, gone solid.");
		material("seam_thread", "Seam Thread", 48, "Pulled from a place that isn't there.");
		material("frost_crystal", "Frost Crystal", 20, "Never melts, even in your pocket.");

		key("memory_seed", "Memory Seed", "Grandmother Oak's gift. It shows you something when you close your eyes.");
		key("matron_thread", "Matron's Thread", "A single red thread from Matron Vey. It points somewhere.");
		key("forge_key", "Forge Key", "Opens the Cold Forge's heart. Heavier than a key should be.");
		key("drowned_chime", "Drowned Chime", "Rings with no sound. Things listen anyway.");
		key("ember_accord", "Ember Accord", "Proof that the Clans and Scholars agreed on one thing.");
		key("warden_sigil", "Warden's Sigil", "Opens the deepest door in the Ossuary.");
		key("vigil_journal", "Vigil's Journal", "Pages of a lamplighter's handwriting, getting smaller.");
		key("rim_shard", "Rim Shard", "A piece of the edge of the world.");
		key("seam_needle", "Seam Needle", "It can stitch a way into the Still Court.");

		recipe("copper_blade", 60, "wisp_dust", 3);
		recipe("padded_vest", 50, "wisp_dust", 2, "straw_twine", 2);
		recipe("thornedge", 320, "bark_chip", 5, "straw_twine", 3);
		recipe("bark_mail", 300, "bark_chip", 6, "wisp_dust", 4);
		recipe("silkfang", 560, "spider_silk", 6, "bark_chip", 3);
		recipe("silk_guard", 540, "spider_silk", 7, "moon_silk", 2);
		recipe("anvil_cleaver", 900, "ore_chunk", 7, "spider_silk", 2);
		recipe("dwarven_plate", 860, "ore_chunk", 8, "prism_shard", 2);
		recipe("tidecutter", 1400, "mire_scale", 7, "ore_chunk", 3);
		recipe("mire_scales", 1300, "mire_scale", 8, "prism_shard", 2);
		recipe("ember_brand", 2000, "ember_core", 7, "mire_scale", 3);
		recipe("ash_plate", 1900, "ember_core", 8, "ore_chunk", 4);
		recipe("bonewarden", 2800, "old_bone", 8, "ember_core", 3);
		recipe("bone_mail", 2600, "old_bone", 9, "prism_shard", 3);
		recipe("starsplitter", 3800, "star_glass", 8, "old_bone", 3);
		recipe("starcloak", 3600, "star_glass", 9, "moon_silk", 4);
		recipe("seamblade", 5000, "seam_thread", 8, "star_glass", 4);
		recipe("seam_mantle", 4800, "seam_thread", 9, "frost_crystal", 4);
		recipe("ember_stone", 400, "ember_core", 3);
		recipe("moss_amulet", 300, "bark_chip", 4, "mire_scale", 1);
		recipe("echo_bell", 800, "seam_thread", 2, "star_glass", 2);
	}

	private Items() {
	}
}
