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
		// the Night Road, one blade for every hour
		weapon("starpole_spear", "Starpole Spear", 47, 118, 10, Effect.REACH, 5, 10200, "Gloam's old lighting pole, given a point. Reaches high stars and far foes.");
		weapon("carving_knife", "Carving Knife", 50, 128, 16, Effect.NONE, 0, 11600, "Mother Ladle's second-best knife. Bring it back clean.");
		weapon("quill_rapier", "Quill Rapier", 53, 138, 12, Effect.SWING, 0.16f, 13100, "Writes its own ending into every fight.");
		weapon("lullaby_blade", "Lullaby Blade", 56, 148, 12, Effect.LIFESTEAL, 0.06f, 14700, "Hums foes to sleep and keeps a little of their warmth.");
		weapon("hunters_talon", "Hunter's Talon", 59, 158, 18, Effect.NONE, 0, 16400, "Given to those who hunt fairly. The whole wood respects it.");
		weapon("coin_edge", "Coin-Edge", 62, 168, 12, Effect.FORTUNE, 0.2f, 18200, "Bought at the Midnight Market for a price nobody will repeat.");
		weapon("gulf_fang", "Gulf Fang", 65, 178, 12, Effect.LIFESTEAL, 0.07f, 20100, "A tooth the Gulp lost. It's still a little hungry.");
		weapon("millstone_maul", "Millstone Maul", 68, 190, 8, Effect.KNOCKBACK, 0.7f, 22100, "Grinds through anything. The moles say it's overkill.");
		weapon("worrybreaker", "Worrybreaker", 71, 200, 12, Effect.DODGE, 0.3f, 24200, "Cuts a what-if clean in half. Rolls come round sooner.");
		weapon("rimeglass_edge", "Rimeglass Edge", 74, 210, 20, Effect.NONE, 0, 26400, "Frost-painted. Old Hoar's best brushwork.");
		weapon("songblade", "Songblade", 77, 222, 14, Effect.COOLDOWN, 0.25f, 28700, "Every swing is a note and every fight is a chorus.");
		weapon("first_light", "First Light", 80, 240, 18, Effect.BURN, 0.45f, 0, "The first ray of the first morning in a thousand years.");

		armor("traveler_coat", "Traveller's Coat", 1, 1, 0, 0, "Patched in four places. Five, now.");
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
		armor("dusk_coat", "Dusk Coat", 47, 78, 280, 9800, "The colour of the sky just after the last lamp is lit.");
		armor("tablecloth_cloak", "Tablecloth Cloak", 50, 85, 305, 11200, "Ten thousand years of suppers and not one stain. Ladle insists.");
		armor("folded_plate", "Folded Plate", 53, 92, 330, 12700, "Paper, folded a thousand times. Stronger than steel, in the story.");
		armor("dreamweave", "Dreamweave", 56, 99, 355, 14200, "Light as sleep. Arrows forget what they were aimed at.");
		armor("owlfeather_mantle", "Owlfeather Mantle", 59, 106, 380, 15900, "Silent. You can't even hear yourself coming.");
		armor("velvet_coat", "Velvet Coat", 62, 113, 405, 17600, "Midnight Market tailoring. Hemming it costs a secret.");
		armor("gulpscale_mail", "Gulpscale Mail", 65, 120, 430, 19500, "Cold to the touch. Nothing gets through. Nothing gets out.");
		armor("mill_overalls", "Ironcloth Overalls", 68, 127, 455, 21400, "Union-made, with a pocket for biscuits.");
		armor("steadfast_coat", "Steadfast Coat", 71, 134, 480, 23500, "Worn by someone who decided not to worry about it.");
		armor("frostlace_mail", "Frostlace Mail", 74, 141, 505, 25600, "Lace of ice, patterned like a window in January.");
		armor("chorister_robe", "Chorister's Robe", 77, 148, 530, 27800, "Sings faintly when you stand still. Nobody minds.");
		armor("dawnplate", "Dawnplate", 80, 160, 580, 0, "The colour of the sky at five in the morning.");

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
		charm("star_compass", "Star Compass", 0, 0, 0, 12, 6, 0, Effect.NONE, 0, 2400, "Points at the brightest thing nearby. Crit +12%, speed +6%.");
		charm("lull_shell", "Lull Shell", 0, 0, 60, 0, 0, 0, Effect.REGEN, 3f, 2600, "You can hear the Sea of Sleep in it. Mends you between blows.");
		charm("hourglass_charm", "Pocket Hourglass", 0, 0, 0, 0, 0, 20, Effect.COOLDOWN, 0.25f, 3000, "Tock's spare. Skills come round a quarter faster.");
		// keepsakes from the people you helped, in the order you're likely to meet them
		charm("lucky_hat", "Pell's Lucky Hat", 0, 0, 0, 8, 0, 0, Effect.FORTUNE, 0.15f, 0, "Never bitten anyone. Crit +8%, patrols pay 15% more.");
		charm("burlap_button", "Burlap's Button", 0, 0, 30, 0, 0, 0, Effect.KNOCKBACK, 0.6f, 0, "It was there when he loomed. Foes get pushed back.");
		charm("nix_scarf", "Nix's Scarf", 0, 0, 0, 0, 10, 0, Effect.DODGE, 0.2f, 0, "Hollow silk, light as a postcard. Speed +10%, quicker rolls.");
		charm("goblin_purse", "Goblin Purse", 0, 0, 0, 0, 0, 0, Effect.FORTUNE, 0.35f, 0, "Always a bit more in it than you put in. Patrols pay 35% more.");
		charm("ash_seal", "Accord Seal", 8, 8, 0, 0, 0, 0, Effect.BURN, 0.12f, 0, "Half Archive, half clan. Attack and Defense +8, hits burn.");
		charm("rook_lantern", "Rook's Lantern", 0, 0, 0, 0, 0, 40, Effect.COOLDOWN, 0.1f, 0, "Brass, with a dent like a thumb. Max Spark +40.");
		charm("candle_ring", "Lamplighters' Ring", 0, 0, 60, 0, 0, 0, Effect.REGEN, 2.5f, 0, "Passed hand to hand. Max HP +60, slowly mends you.");
		charm("mote_star", "Mote's Point", 0, 0, 0, 10, 0, 30, Effect.NONE, 0, 0, "It blinks twice when you look at it. Crit +10%, Spark +30.");
		charm("crumb_shield", "Sir Crumb's Shield", 0, 24, 80, 0, 0, 0, Effect.NONE, 0, 0, "A bottle cap, polished to a shine. Defense +24, Max HP +80.");
		charm("moon_slipper", "Moon Slipper", 0, 0, 0, 0, 12, 0, Effect.NONE, 0, 0, "One silver slipper of the Moon's. Speed +12%.");
		charm("nan_book", "Nan's New Story", 0, 0, 0, 0, 0, 40, Effect.COOLDOWN, 0.25f, 0, "You're in it. Skills come round a quarter faster.");
		charm("dreamcatcher", "Dreamcatcher", 0, 0, 100, 0, 0, 0, Effect.REGEN, 4f, 0, "Nell's own. Keeps the bad ones out. Max HP +100.");
		charm("talon_feather", "Talon's Feather", 0, 0, 0, 8, 14, 0, Effect.NONE, 0, 0, "Grey as ash. Speed +14%, crit +8%.");
		charm("sly_lockpick", "Sly's Lockpick", 0, 0, 0, 6, 0, 0, Effect.FORTUNE, 0.4f, 0, "Opens anything except Sly. Patrols pay 40% more.");
		charm("moth_card", "The Lantern Card", 0, 0, 0, 18, 0, 0, Effect.NONE, 0, 0, "It always comes up the same. Crit +18%.");
		charm("gulpling", "The Gulpling", 0, 0, 0, 0, 0, 0, Effect.MAGNET, 4f, 0, "Asleep in your lantern. Eats the loot you'd miss and spits most of it back.");
		charm("tock_watch", "Tock's Watch", 0, 0, 0, 0, 10, 0, Effect.COOLDOWN, 0.15f, 0, "Runs a little fast. Speed +10%.");
		charm("hard_hat", "Union Hard Hat", 0, 30, 120, 0, 0, 0, Effect.NONE, 0, 0, "Honorary member. Defense +30, Max HP +120.");
		charm("worry_jar", "The Empty Jar", 0, 0, 0, 0, 0, 0, Effect.DODGE, 0.35f, 0, "Nothing in it anymore. Rolls come round much sooner.");
		charm("hoar_brush", "Hoar's Brush", 20, 0, 0, 10, 0, 0, Effect.NONE, 0, 0, "Paints frost on whatever it touches. Attack +20, crit +10%.");
		charm("dawn_whistle", "Dawn Whistle", 0, 0, 0, 0, 0, 30, Effect.COOLDOWN, 0.3f, 0, "Plays the first note of the chorus. Skills come round faster.");
		charm("sun_locket", "Sun Locket", 16, 16, 160, 8, 8, 60, Effect.REGEN, 3f, 0, "A little of every spark you brought home. Sun in your pocket.");
		// lucky chests: only a rare drop up in the sky brings one of these down
		charm("golden_horseshoe", "Golden Horseshoe", 0, 0, 0, 4, 0, 0, Effect.FORTUNE, 0.3f, 0, "Hung the right way up, so the luck can't fall out. Crit +4%, patrols pay 30% more.");
		charm("wishbone", "Wishbone", 0, 0, 0, 10, 5, 0, Effect.NONE, 0, 0, "Still waiting to be pulled. You'd win. Crit +10%, speed +5%.");
		charm("loaded_die", "Loaded Die", 10, 0, 0, 6, 0, 0, Effect.NONE, 0, 0, "Always lands on six. Nobody asks how. Attack +10, crit +6%.");
		charm("rainbow_thread", "Rainbow Thread", 0, 0, 0, 0, 8, 0, Effect.DODGE, 0.25f, 0, "Pulled off the end of a rainbow. Speed +8%, rolls come round sooner.");
		charm("shooting_star", "Shooting Star", 0, 0, 0, 0, 0, 40, Effect.COOLDOWN, 0.15f, 0, "Caught in a jar on its way down. Spark +40, skills a little faster.");
		// festival keepsakes, from the crier's first notice of each festival
		charm("jack_lantern", "Jack's Lantern", 6, 0, 0, 0, 0, 0, Effect.BURN, 0.12f, 0, "Carved with a grin that won't come off. Attack +6, hits make foes smoulder.");
		charm("snow_globe", "Snow Globe", 0, 8, 40, 0, 0, 0, Effect.NONE, 0, 0, "Shake it and somewhere a town gets snow. Defense +8, Max HP +40.");
		charm("zoo_whistle", "Zookeeper's Whistle", 0, 0, 0, 0, 10, 0, Effect.MAGNET, 1.5f, 0, "Everything comes when it's called, loot included. Speed +10%.");
		// for finding secrets
		charm("odd_compass", "Odd Compass", 0, 0, 0, 5, 5, 0, Effect.NONE, 0, 0, "Points at whatever's hidden nearby, so secrets glint from further off. Crit and speed +5%.");
		charm("keepers_key", "Keeper's Key", 8, 8, 50, 0, 0, 0, Effect.NONE, 0, 0, "Opens nothing in particular. Feels as if it could. Attack and Defense +8, Max HP +50.");
		// earned by filling the bestiary, and once by being a year older
		charm("field_journal", "Field Journal", 0, 0, 0, 5, 4, 0, Effect.NONE, 0, 0, "Full of sketches, mostly of things running at you. Crit +5%, speed +4%.");
		charm("beast_whistle", "Beast Whistle", 12, 0, 0, 6, 0, 0, Effect.NONE, 0, 0, "Only beasts can hear it. They all come over at once. Attack +12, crit +6%.");
		charm("naturalist_lens", "Naturalist's Lens", 18, 12, 0, 8, 0, 0, Effect.NONE, 0, 0, "Everything looks smaller through it, except you. Attack +18, Defense +12, crit +8%.");
		charm("story_candle", "Story Candle", 0, 0, 60, 0, 0, 30, Effect.REGEN, 2f, 0, "Off your own birthday cake. Burns a year at a time. Max HP +60, Spark +30, mends you.");
		charm("small_lantern", "Lantern of Small Things", 0, 0, 100, 0, 0, 50, Effect.REGEN, 3f, 0, "Lit by everything you found that nobody asked you to. Max HP +100, Spark +50, mends you.");
		// for hearing one of the long stories out to the end
		charm("post_badge", "Goose Post Badge", 0, 0, 0, 8, 16, 0, Effect.NONE, 0, 0, "Honorary courier, by order of a goose. Speed +16%, crit +8%.");
		charm("blue_ribbon", "The Blue Ribbon", 0, 12, 120, 0, 0, 30, Effect.REGEN, 4f, 0, "It held eleven letters together for a thousand years. Defense +12, Max HP +120, Spark +30, mends you.");
		charm("little_sunset", "The Last Second", 18, 0, 0, 14, 0, 0, Effect.COOLDOWN, 0.15f, 0, "Ines painted it on the lid of a tea tin. Attack +18, crit +14%, skills a little faster.");
		charm("bee_lantern", "The Sixteenth Lantern", 14, 14, 80, 0, 0, 50, Effect.BURN, 0.15f, 0, "Wickby's own, the travelling size. The wick doesn't burn down. Attack and Defense +14, Max HP +80, Spark +50, hits burn.");
		charm("name_plate", "Your Name in Brass", 16, 20, 100, 6, 4, 0, Effect.NONE, 0, 0, "Hollis polished it with his sleeve. Attack +16, Defense +20, Max HP +100, crit +6%, speed +4%.");

		consumable("honey_bread", "Honey Bread", Effect.HEAL, 0.35f, 0, 30, "Restores 35% HP. Still warm from Hearthstead.");
		consumable("hearty_stew", "Hearty Stew", Effect.HEAL, 0.7f, 0, 95, "Restores 70% HP. Mostly potatoes, mostly love.");
		consumable("lantern_oil", "Lantern Oil", Effect.SPARK, 60f, 0, 45, "Restores 60 Spark.");
		consumable("ember_tonic", "Ember Tonic", Effect.ATK_UP, 0.25f, 60, 90, "Attack +25% for 60 seconds.");
		consumable("iron_draught", "Iron Draught", Effect.DEF_UP, 0.4f, 60, 90, "Defense +40% for 60 seconds.");
		consumable("swiftleaf", "Swiftleaf", Effect.SPEED_UP, 0.25f, 45, 70, "Move speed +25% for 45 seconds.");
		consumable("phoenix_feather", "Phoenix Feather", Effect.REVIVE, 0.5f, 0, 450, "If you fall, get back up with half your HP. Used up.");
		consumable("dawn_bread", "Dawn Bread", Effect.HEAL, 1f, 0, 240, "Restores all HP. Kneaded while the light was still pink.");
		consumable("star_tea", "Star Tea", Effect.SPARK, 120f, 0, 130, "Restores 120 Spark. Tastes faintly of evening.");
		consumable("night_draught", "Night Draught", Effect.ATK_UP, 0.35f, 75, 170, "Attack +35% for 75 seconds.");
		consumable("moonmilk", "Moonmilk", Effect.DEF_UP, 0.55f, 75, 170, "Defense +55% for 75 seconds.");
		consumable("ladle_pie", "Ladle's Pie", Effect.HEAL, 1f, 0, 0, "Restores all HP. From the first page of the new book.");
		consumable("dawn_feather", "Dawn Feather", Effect.REVIVE, 1f, 0, 1100, "If you fall, get back up with all your HP. Used up.");
		consumable("year_cake", "New Year Cake", Effect.HEAL, 1f, 0, 0, "Restores all HP. One slice has a coin baked in. Never yours.");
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
		material("star_wick", "Star Wick", 54, "Trimmed from a lamppost star. Still a little lit.");
		material("silver_spoon", "Silver Spoon", 58, "From the Long Table. There are four thousand. Nobody will notice.");
		material("ink_drop", "Ink Drop", 62, "Storybook ink. Write on anything and it believes you.");
		material("dream_pearl", "Dream Pearl", 66, "Somebody's dream, gone hard and round. Don't look too closely.");
		material("owl_down", "Owl Down", 70, "Softer than quiet. The hunters shed it on purpose.");
		material("midnight_coin", "Midnight Coin", 74, "Spends at the Market and nowhere else. Worth it there.");
		material("gulp_scale", "Gulp Scale", 78, "Cold all the way through. Good for armour, bad for pockets.");
		material("mill_gear", "Mill Gear", 82, "A tooth off the Dawnmaker. It still wants to turn.");
		material("worry_stone", "Worry Stone", 86, "Smooth from being turned over and over. Weighs less than it did.");
		material("rime_lace", "Rime Lace", 90, "Frost patterns, lifted off a window whole.");
		material("lark_quill", "Lark Quill", 94, "Hums when it's held. Always in tune.");
		material("dawn_dust", "Dawn Dust", 98, "The pink bit at the edge of morning, swept up.");

		key("memory_seed", "Memory Seed", "Grandmother Oak's gift. It shows you something when you close your eyes.");
		key("matron_thread", "Matron's Thread", "A single red thread from Matron Vey. It points somewhere.");
		key("forge_key", "Forge Key", "Opens the Cold Forge's heart. Heavier than a key should be.");
		key("drowned_chime", "Drowned Chime", "Rings with no sound. Things listen anyway.");
		key("ember_accord", "Ember Accord", "Proof that the Clans and Scholars agreed on one thing.");
		key("warden_sigil", "Warden's Sigil", "Opens the deepest door in the Ossuary.");
		key("vigil_journal", "Vigil's Journal", "Pages of a lamplighter's handwriting, getting smaller.");
		key("rim_shard", "Rim Shard", "A piece of the edge of the world.");
		key("seam_needle", "Seam Needle", "It can stitch a way into the Still Court.");
		key("night_rope", "Long Rope", "From Odile's shed. Long enough to reach the Night Road.");
		key("star_pole", "Star Pole", "Gloam's spare lighting pole. It knows which posts want lighting.");
		key("midnight_key", "Lot Twelve's Key", "Won at auction. It opens something that has been waiting a thousand years.");
		key("music_box", "The Music Box", "Lot Thirteen. Its little tin knight bows whenever you open it.");
		key("tamsin_letter", "A Letter for Tamsin", "Nine years late. \"To be delivered when she can read,\" it says.");
		key("ama_ribbon", "Ama's Letters", "One for every lamp on the round, tied up in blue ribbon.");
		key("ama_scarf", "Ama's Scarf", "The blue of the hour just after the sun goes. Half paid.");
		key("ama_ring", "A Ring With Words In", "Very small, on the inside: EVERY EVENING.");
		key("wick_drawing", "A Crayon Drawing", "A house, a very large bee, and three people. MUM. ME. ODIE.");
		key("odile_coat", "A Small Blue Coat", "There's a label in the collar. You've read it. You're sure you've read it.");
		key("hatpin", "A Good Hatpin", "Toque's best. Nothing has ever blown off anybody it was holding on to.");
		key("knocker", "A Door Knocker", "Brass, and a thousand years of tree. It still knocks.");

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
		// the Night Road
		recipe("starpole_spear", 6400, "star_wick", 8, "seam_thread", 4);
		recipe("dusk_coat", 6100, "star_wick", 9, "frost_crystal", 4);
		recipe("carving_knife", 7300, "silver_spoon", 8, "star_wick", 4);
		recipe("tablecloth_cloak", 7000, "silver_spoon", 9, "star_wick", 4);
		recipe("quill_rapier", 8200, "ink_drop", 8, "silver_spoon", 4);
		recipe("folded_plate", 7900, "ink_drop", 9, "silver_spoon", 4);
		recipe("lullaby_blade", 9200, "dream_pearl", 8, "ink_drop", 4);
		recipe("dreamweave", 8900, "dream_pearl", 9, "ink_drop", 4);
		recipe("hunters_talon", 10300, "owl_down", 8, "dream_pearl", 4);
		recipe("owlfeather_mantle", 10000, "owl_down", 9, "dream_pearl", 4);
		recipe("coin_edge", 11400, "midnight_coin", 8, "owl_down", 4);
		recipe("velvet_coat", 11000, "midnight_coin", 9, "owl_down", 4);
		recipe("gulf_fang", 12600, "gulp_scale", 8, "midnight_coin", 4);
		recipe("gulpscale_mail", 12200, "gulp_scale", 9, "midnight_coin", 4);
		recipe("millstone_maul", 13800, "mill_gear", 8, "gulp_scale", 4);
		recipe("mill_overalls", 13400, "mill_gear", 9, "gulp_scale", 4);
		recipe("worrybreaker", 15100, "worry_stone", 8, "mill_gear", 4);
		recipe("steadfast_coat", 14700, "worry_stone", 9, "mill_gear", 4);
		recipe("rimeglass_edge", 16500, "rime_lace", 8, "worry_stone", 4);
		recipe("frostlace_mail", 16000, "rime_lace", 9, "worry_stone", 4);
		recipe("songblade", 18000, "lark_quill", 8, "rime_lace", 4);
		recipe("chorister_robe", 17500, "lark_quill", 9, "rime_lace", 4);
		recipe("star_compass", 1500, "star_wick", 3, "owl_down", 2);
		recipe("lull_shell", 1800, "dream_pearl", 4, "silver_spoon", 2);
		recipe("hourglass_charm", 2100, "gulp_scale", 3, "mill_gear", 3);
		recipe("dawn_feather", 600, "dawn_dust", 5, "lark_quill", 2);
	}

	private Items() {
	}
}
