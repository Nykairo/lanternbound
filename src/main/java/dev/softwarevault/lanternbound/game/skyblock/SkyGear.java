package dev.softwarevault.lanternbound.game.skyblock;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * How good a player's SkyBlock equipment is, from 0 (bare hands) to 100 (the best there is).
 * Well known sets and weapons have a number of their own; everything else goes by its rarity,
 * so new items are judged sensibly without anyone listing them first.
 */
public final class SkyGear {
	/** What a piece of equipment is good for. */
	public enum Kind {
		FIGHT("Fighting"), DIG("Mining"), CHOP("Foraging"), FISH("Fishing"), FARM("Farming");

		public final String label;

		Kind(String label) {
			this.label = label;
		}
	}

	/**
	 * One SkyBlock item as its description tells it: the item id, the name on it, the rarity
	 * and kind from its last line ("LEGENDARY DUNGEON SWORD") and its stars.
	 */
	public record Item(String id, String name, String rarity, String type, int stars) {
		public Item {
			id = id == null ? "" : id.toUpperCase(Locale.ROOT);
			name = name == null ? "" : name;
			rarity = rarity == null ? "" : rarity.toUpperCase(Locale.ROOT).replace(' ', '_');
			type = type == null ? "" : type.toUpperCase(Locale.ROOT).replace('_', ' ');
			stars = Math.max(0, Math.min(10, stars));
		}
	}

	/** The best of one kind: how good it is and what it is called. */
	public record Best(int score, String name) {
		public static final Best NONE = new Best(-1, "");
	}

	private record Known(String part, int score) {
	}

	/** Armour made for fighting. The first match counts, so longer names come first. */
	private static final List<Known> SETS = List.of(
			new Known("INFERNAL_", 97), new Known("FIERY_", 88), new Known("BURNING_", 78), new Known("HOT_CRIMSON", 69), new Known("HOT_AURORA", 69),
			new Known("HOT_TERROR", 69), new Known("HOT_FERVOR", 67), new Known("HOT_HOLLOW", 67), new Known("CRIMSON_", 60), new Known("AURORA_", 60),
			new Known("TERROR_", 60), new Known("FERVOR_", 58), new Known("HOLLOW_", 58),
			new Known("POWER_WITHER_", 80), new Known("WISE_WITHER_", 80), new Known("TANK_WITHER_", 78), new Known("SPEED_WITHER_", 74),
			new Known("FINAL_DESTINATION_", 63), new Known("SHADOW_ASSASSIN_", 61), new Known("NECROMANCER_LORD_", 58), new Known("REAPER_", 54),
			new Known("SUPERIOR_DRAGON_", 52), new Known("STRONG_DRAGON_", 44), new Known("WISE_DRAGON_", 41), new Known("YOUNG_DRAGON_", 41),
			new Known("UNSTABLE_DRAGON_", 38), new Known("OLD_DRAGON_", 37), new Known("PROTECTOR_DRAGON_", 36), new Known("HOLY_DRAGON_", 36),
			new Known("FROZEN_BLAZE_", 45), new Known("MASTIFF_", 42), new Known("TARANTULA_", 38), new Known("ADAPTIVE_", 40), new Known("REVENANT_", 34),
			new Known("BLAZE_", 32), new Known("CRYSTAL_", 30), new Known("END_", 27), new Known("HARDENED_DIAMOND_", 18), new Known("LAPIS_ARMOR_", 11));

	private static final List<Known> WEAPONS = List.of(
			new Known("TERMINATOR", 95), new Known("HYPERION", 94), new Known("SCYLLA", 92), new Known("ASTRAEA", 92), new Known("VALKYRIE", 90),
			new Known("DARK_CLAYMORE", 92), new Known("NECRON_BLADE", 82), new Known("ATOMSPLIT_KATANA", 80), new Known("GIANTS_SWORD", 76),
			new Known("STARRED_MIDAS", 72), new Known("MIDAS_S", 64), new Known("VORPAL_KATANA", 66), new Known("JUJU_SHORTBOW", 62),
			new Known("SHADOW_FURY", 62), new Known("AXE_OF_THE_SHREDDED", 62), new Known("LIVID_DAGGER", 58), new Known("FLOWER_OF_TRUTH", 58),
			new Known("LAST_BREATH", 58), new Known("SPIRIT_SWORD", 50), new Known("VOIDEDGE_KATANA", 50), new Known("REAPER_SWORD", 46),
			new Known("POOCH_SWORD", 44), new Known("ASPECT_OF_THE_DRAGON", 42), new Known("PIGMAN_SWORD", 42), new Known("VOIDWALKER_KATANA", 38),
			new Known("RAIDER_AXE", 30), new Known("ASPECT_OF_THE_END", 26), new Known("UNDEAD_SWORD", 14), new Known("ASPECT_OF_THE_JERRY", 6));

	private static final List<Known> TOOLS = List.of(
			new Known("DIVAN_DRILL", 97), new Known("TITANIUM_DRILL_4", 88), new Known("TITANIUM_DRILL_3", 78), new Known("TITANIUM_DRILL_2", 70),
			new Known("TITANIUM_DRILL_1", 62), new Known("GEMSTONE_DRILL_4", 74), new Known("GEMSTONE_GAUNTLET", 74), new Known("GEMSTONE_DRILL_3", 66),
			new Known("GEMSTONE_DRILL_2", 58), new Known("GEMSTONE_DRILL_1", 50), new Known("MITHRIL_DRILL_2", 52), new Known("MITHRIL_DRILL_1", 45),
			new Known("STONK", 40), new Known("TITANIUM_PICKAXE", 38), new Known("REFINED_MITHRIL_PICKAXE", 34), new Known("MITHRIL_PICKAXE", 28));

	/** Armour worn for a trade rather than for a fight. */
	private static final List<String> TRADE_SETS = List.of("FARM_SUIT", "FARM_ARMOR", "RANCHER", "MELON_", "CROPIE_", "SQUASH_", "FERMENTO_", "HELIANTHUS_",
			"MINER_", "MINERAL_", "GLOSSY_MINERAL_", "GOBLIN_", "SORROW_", "DIVAN_", "YOG_", "JADERALD_", "HEAT_", "ANGLER_", "SHARK_SCALE_", "DIVER_",
			"SPONGE_", "THUNDER_", "MAGMA_LORD_", "NUTCRACKER_", "BRONZE_HUNTER_", "SILVER_HUNTER_", "GOLD_HUNTER_", "DIAMOND_HUNTER_", "FIG_",
			"CANOPY_", "SPEEDSTER_", "SPONGE_");

	private SkyGear() {
	}

	private static int byRarity(String rarity) {
		return switch (rarity) {
			case "COMMON" -> 6;
			case "UNCOMMON" -> 14;
			case "RARE" -> 25;
			case "EPIC" -> 39;
			case "LEGENDARY" -> 55;
			case "MYTHIC" -> 71;
			case "DIVINE" -> 84;
			case "SPECIAL", "VERY_SPECIAL" -> 40;
			default -> 0;
		};
	}

	private static int score(Item i, List<Known> table) {
		int base = -1;
		for (Known k : table) {
			if (i.id.contains(k.part)) {
				base = k.score;
				break;
			}
		}
		if (base < 0) {
			base = byRarity(i.rarity);
		}
		return Math.min(100, Math.round(base + i.stars * 0.8f));
	}

	private static boolean armour(Item i) {
		return i.type.endsWith("HELMET") || i.type.endsWith("CHESTPLATE") || i.type.endsWith("LEGGINGS") || i.type.endsWith("BOOTS");
	}

	private static String slot(Item i) {
		return i.type.substring(i.type.lastIndexOf(' ') + 1);
	}

	private static boolean trade(Item i) {
		for (String t : TRADE_SETS) {
			if (i.id.startsWith(t)) {
				return true;
			}
		}
		return false;
	}

	private static Kind tool(Item i) {
		String t = i.type;
		if (t.endsWith("DRILL") || t.endsWith("PICKAXE") || t.endsWith("GAUNTLET") || t.endsWith("CHISEL")) {
			return Kind.DIG;
		}
		if (t.endsWith("FISHING ROD") || t.endsWith("FISHING WEAPON")) {
			return Kind.FISH;
		}
		if (t.endsWith("HOE") || t.endsWith("FARMING TOOL")) {
			return Kind.FARM;
		}
		return t.endsWith("AXE") ? Kind.CHOP : null;
	}

	private static boolean weapon(Item i) {
		String t = i.type;
		return t.endsWith("SWORD") || t.endsWith("LONGSWORD") || t.endsWith("BOW") || t.endsWith("DAGGER") || t.endsWith("STAFF") || t.endsWith("WAND");
	}

	/**
	 * How ready someone with these things is for a fight: the best piece for each of the four
	 * armour slots, and the best weapon. Three fifths of it is the armour. NONE when there is
	 * nothing that says anything about fighting, like in farming clothes with a hoe in hand.
	 */
	public static Best fight(List<Item> items) {
		int[] piece = new int[4];
		String look = "";
		int top = -1;
		int weapon = -1;
		String blade = "";
		boolean any = false;
		for (Item i : items) {
			if (armour(i) && !trade(i)) {
				int slot = switch (slot(i)) {
					case "HELMET" -> 0;
					case "CHESTPLATE" -> 1;
					case "LEGGINGS" -> 2;
					default -> 3;
				};
				int s = score(i, SETS);
				piece[slot] = Math.max(piece[slot], s);
				any = true;
				if (s > top || s == top && slot(i).equals("CHESTPLATE")) {
					top = s;
					look = i.name;
				}
			} else if (weapon(i)) {
				int s = score(i, WEAPONS);
				any = true;
				if (s > weapon) {
					weapon = s;
					blade = i.name;
				}
			}
		}
		if (!any) {
			return Best.NONE;
		}
		float armour = (piece[0] + piece[1] + piece[2] + piece[3]) / 4f;
		String name = weapon >= top ? blade : look;
		return new Best(Math.round(armour * 0.6f + Math.max(0, weapon) * 0.4f), clean(name));
	}

	/** The best tool for a trade among these things, or NONE. */
	public static Best tool(Kind kind, List<Item> items) {
		Best best = Best.NONE;
		for (Item i : items) {
			if (tool(i) == kind) {
				int s = score(i, TOOLS);
				if (s > best.score) {
					best = new Best(s, clean(i.name));
				}
			}
		}
		return best;
	}

	/** What someone's health and defense are worth: a beginner's is close to 0, and 100 takes the best there is. */
	public static int tough(long health, long defense) {
		if (health <= 0) {
			return -1;
		}
		double effective = health * (1 + Math.max(0, defense) / 100.0);
		return (int) Math.max(0, Math.min(100, Math.round(35 * Math.log10(effective) - 98)));
	}

	/** The name without stars and other marks around it. */
	static String clean(String name) {
		return name.replaceAll("[^\\p{L}\\p{N}' .-]", "").replaceAll("\\s+", " ").trim();
	}

	/** The kinds of equipment in the order they are shown. */
	public static List<Kind> kinds() {
		return new ArrayList<>(List.of(Kind.values()));
	}
}
