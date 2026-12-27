package dev.softwarevault.lanternbound.game.skyblock;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Slayer;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Stat;

/**
 * What SkyBlock asks of a player before it lets them somewhere: levels for islands and
 * zones, catacombs levels for floors, earlier bosses for later ones. Numbers follow the
 * SkyBlock wiki as of December 2026. Quests never ask for something behind a closed door.
 */
public final class Doors {
	/**
	 * One condition: a number the player needs. {@code might} is how far along people usually
	 * are when they have it, for when that number isn't known.
	 */
	private record Need(String what, ToIntFunction<SkyProfile> has, int atLeast, int might) {
		boolean met(SkyProfile p) {
			int v = has.applyAsInt(p);
			if (v >= 0) {
				return v >= atLeast;
			}
			int m = p.might();
			// nothing is known about them at all: leave the doors open, as the quests always did
			return m < 0 || m >= might;
		}

		String text() {
			return what + " " + atLeast;
		}
	}

	private static final Map<Island, List<Need>> ISLANDS = new EnumMap<>(Island.class);
	private static final Map<String, List<Need>> ZONES = new HashMap<>();

	private Doors() {
	}

	private static Need skill(Skill s, int level, int might) {
		return new Need(s.label, p -> p.skill(s), level, might);
	}

	private static Need stat(Stat s, int value, int might) {
		return new Need(s.label, p -> p.stat(s), value, might);
	}

	private static void zones(Need need, String... names) {
		for (String n : names) {
			ZONES.computeIfAbsent(Zones.key(n), k -> new ArrayList<>()).add(need);
		}
	}

	static {
		ISLANDS.put(Island.FARMING_ISLANDS, List.of(skill(Skill.FARMING, 1, 1)));
		ISLANDS.put(Island.GARDEN, List.of(stat(Stat.SKYBLOCK, 5, 4)));
		ISLANDS.put(Island.PARK, List.of(skill(Skill.FORAGING, 1, 1)));
		ISLANDS.put(Island.GALATEA, List.of(skill(Skill.FORAGING, 12, 16)));
		ISLANDS.put(Island.TORRHUS, List.of(skill(Skill.FORAGING, 12, 16), stat(Stat.FOREST, 4, 40)));
		ISLANDS.put(Island.SAFARI, List.of(skill(Skill.FORAGING, 12, 16), stat(Stat.FOREST, 4, 40)));
		ISLANDS.put(Island.SPIDERS_DEN, List.of(skill(Skill.COMBAT, 1, 1)));
		ISLANDS.put(Island.END, List.of(skill(Skill.COMBAT, 12, 13)));
		ISLANDS.put(Island.CRIMSON_ISLE, List.of(skill(Skill.COMBAT, 22, 26)));
		ISLANDS.put(Island.KUUDRA, List.of(skill(Skill.COMBAT, 22, 40)));
		ISLANDS.put(Island.GOLEMFORGE, List.of());
		ISLANDS.put(Island.DEEP_CAVERNS, List.of(skill(Skill.MINING, 5, 5)));
		ISLANDS.put(Island.DWARVEN_MINES, List.of(skill(Skill.MINING, 12, 13)));
		ISLANDS.put(Island.CRYSTAL_HOLLOWS, List.of(skill(Skill.MINING, 12, 13), stat(Stat.MOUNTAIN, 4, 30)));
		ISLANDS.put(Island.MINESHAFT, List.of(skill(Skill.MINING, 12, 13), stat(Stat.MOUNTAIN, 7, 48)));
		ISLANDS.put(Island.BACKWATER_BAYOU, List.of(skill(Skill.FISHING, 5, 7)));
		ISLANDS.put(Island.LOTUS_ATOLL, List.of(skill(Skill.FISHING, 10, 14)));
		ISLANDS.put(Island.DUNGEON_HUB, List.of(skill(Skill.COMBAT, 15, 16)));
		ISLANDS.put(Island.DUNGEON, List.of(skill(Skill.COMBAT, 15, 16)));
		ISLANDS.put(Island.RIFT, List.of(stat(Stat.SKYBLOCK, 12, 8)));

		zones(skill(Skill.FORAGING, 2, 2), "Spruce Woods", "Viking Longhouse");
		zones(skill(Skill.FORAGING, 3, 3), "Dark Thicket", "Howling Cave", "Trials of Fire");
		zones(skill(Skill.FORAGING, 4, 4), "Savanna Woodland", "Soul Cave", "Melody's Plateau");
		zones(skill(Skill.FORAGING, 5, 5), "Jungle Island", "Spirit Cave");
		zones(skill(Skill.FARMING, 5, 5), "Mushroom Desert", "Mushroom Gorge", "Overgrown Mushroom Cave", "Glowing Mushroom Cave",
				"Desert Settlement", "Oasis", "Trapper's Den", "Shepherd's Keep", "Jake's House", "The Observatory", "Archaeological Site",
				"Desert Mountain");
		zones(skill(Skill.COMBAT, 20, 24), "Zealot Bruiser Hideout");
		zones(skill(Skill.COMBAT, 25, 30), "Void Sepulture");
		zones(stat(Stat.MOUNTAIN, 7, 48), "Glacite Tunnels", "Dwarven Base Camp", "Great Glacite Lake", "Fossil Research Center", "Grandpa Wolf's Cave");
		zones(skill(Skill.MINING, 16, 24), "Crystal Nucleus");
		// the Rift opens up a bit at a time, and the souls found there tell how far someone is
		zones(stat(Stat.ENIGMA, 3, 14), "West Village", "Dolphin Trainer", "Cake House", "Infested House");
		zones(stat(Stat.ENIGMA, 8, 24), "Mirrorverse", "Dreadfarm", "Great Beanstalk");
		zones(stat(Stat.ENIGMA, 13, 32), "Village Plaza", "Empty Bank", "Déjà Vu Alley", "Murder House", "Half-Eaten Cave", "Lonely Terrace",
				"Barry Center", "Book in a Book");
		zones(stat(Stat.ENIGMA, 20, 42), "Living Cave", "Living Stillness", "Barrier Street", "Photon Pathway");
		zones(stat(Stat.ENIGMA, 26, 50), "Stillgore Château", "Oubliette", "Fairylosophy Tower", "The Mountaintop", "Continuum", "Time Chamber",
				"Trial Grounds", "Time-Torn Isles", "Rose's End", "Cerebral Citadel", "Walk of Fame", "Wizardman Bureau");
	}

	/** Catacombs level for each floor, counted 0 for the Entrance, 1 to 7, then 8 to 14 for Master Mode. */
	private static final int[] FLOOR_LEVEL = {0, 1, 3, 5, 9, 14, 19, 24, 24, 26, 28, 30, 32, 34, 36};
	/** Where people usually are when they clear it. */
	private static final int[] FLOOR_MIGHT = {16, 18, 21, 25, 32, 40, 47, 56, 60, 62, 65, 69, 74, 80, 86};
	private static final int[] KUUDRA_REPUTATION = {0, 0, 1_000, 3_000, 7_000, 12_000};
	private static final int[] KUUDRA_MIGHT = {0, 42, 50, 58, 68, 80};
	/** Combat level for each slayer tier, and where people usually are when they take one on. */
	private static final int[] TIER_COMBAT = {0, 0, 5, 10, 15, 25};
	private static final int[] TIER_MIGHT = {0, 0, 9, 18, 28, 60};
	/** The levels at which sea creatures of a rarity start to bite. */
	private static final int[] RARITY_FISHING = {0, 5, 10, 16, 22, 40};

	private static boolean open(SkyProfile p, List<Need> needs) {
		for (Need n : needs) {
			if (!n.met(p)) {
				return false;
			}
		}
		return true;
	}

	public static boolean island(SkyProfile p, Island island) {
		return p.beenTo(island.name()) || open(p, ISLANDS.getOrDefault(island, List.of()));
	}

	/** A zone, and the island it lies on. */
	public static boolean zone(SkyProfile p, String zone) {
		String key = Zones.key(zone);
		if (p.beenTo(key)) {
			return true;
		}
		Island on = Zones.islandOf(key);
		return (on == Island.UNKNOWN || island(p, on)) && open(p, ZONES.getOrDefault(key, List.of()));
	}

	/** A dungeon floor: 0 the Entrance, 1 to 7, 8 to 14 for Master Mode. */
	public static boolean floor(SkyProfile p, int floor) {
		int f = Math.max(0, Math.min(14, floor));
		if (p.stat(Stat.FLOOR) >= f) {
			return true;
		}
		if (!island(p, Island.DUNGEON)) {
			return false;
		}
		int cata = p.stat(Stat.CATACOMBS);
		if (cata >= 0) {
			return cata >= FLOOR_LEVEL[f];
		}
		return p.might() < 0 || p.might() >= FLOOR_MIGHT[f];
	}

	public static boolean kuudra(SkyProfile p, int tier) {
		int t = Math.max(1, Math.min(5, tier));
		if (p.stat(Stat.KUUDRA) >= t) {
			return true;
		}
		if (!island(p, Island.CRIMSON_ISLE)) {
			return false;
		}
		int rep = p.stat(Stat.REPUTATION);
		if (rep >= 0 && rep < KUUDRA_REPUTATION[t]) {
			return false;
		}
		// the way there also takes the isle's own quests and every tier before, which only shows in how far someone is
		return p.might() < 0 || p.might() >= KUUDRA_MIGHT[t] - (rep >= 0 ? 12 : 0);
	}

	/** A slayer boss of one family, or of any family for null. */
	public static boolean slayer(SkyProfile p, Slayer family, int tier) {
		Slayer s = family == null ? Slayer.ZOMBIE : family;
		int t = Math.max(1, tier);
		if (t > s.tiers) {
			return false;
		}
		if (p.beaten(s) >= t) {
			return true;
		}
		int level = p.slayer(s);
		if (s == Slayer.VAMPIRE) {
			// fought in the Rift with what the Rift gives you, so only its own level says anything
			return island(p, Island.RIFT) && (level >= 0 ? level >= t - 1 && (level > 0 || started(p, s)) : p.might() < 0 || p.might() >= 30 + t * 8);
		}
		int combat = p.skill(Skill.COMBAT);
		if (combat >= 0 && combat < TIER_COMBAT[t]) {
			return false;
		}
		if (t == 5 && level >= 0 && level < 7) {
			return false;
		}
		if (!started(p, s)) {
			return false;
		}
		// each tier opens once the one before it is beaten, and the level tells roughly how far that went
		if (level >= 0) {
			return level >= (t <= 1 ? 0 : t == 5 ? 7 : t - 1);
		}
		return p.might() < 0 || p.might() >= TIER_MIGHT[t] + (s == Slayer.ENDERMAN ? 14 : s == Slayer.BLAZE ? 22 : 0);
	}

	/** Every slayer but the first opens with a boss of the one before. */
	private static boolean started(SkyProfile p, Slayer s) {
		if (s == Slayer.ZOMBIE || p.slayer(s) > 0 || p.beaten(s) > 0) {
			return true;
		}
		return switch (s) {
			case SPIDER -> past(p, Slayer.ZOMBIE, 2, 6);
			case WOLF -> past(p, Slayer.SPIDER, 2, 10);
			case ENDERMAN -> past(p, Slayer.WOLF, 4, 36) && zone(p, "The End");
			case BLAZE -> past(p, Slayer.ENDERMAN, 3, 48) && island(p, Island.CRIMSON_ISLE);
			case VAMPIRE -> past(p, Slayer.WOLF, 2, 30);
			default -> true;
		};
	}

	/** Has this tier of a boss fallen before? Its slayer level answers that well enough. */
	private static boolean past(SkyProfile p, Slayer s, int tier, int might) {
		if (p.beaten(s) >= tier) {
			return true;
		}
		int level = p.slayer(s);
		// tier II is worth 25 XP and tier IV 500: nobody has that level without having done them
		if (level >= 0) {
			return level >= tier;
		}
		return p.might() < 0 || p.might() >= might;
	}

	/** Sea creatures of a rarity: 0 common to 5 mythic. */
	public static boolean bites(SkyProfile p, int rarity) {
		int fishing = p.skill(Skill.FISHING);
		return fishing < 0 || fishing >= RARITY_FISHING[Math.max(0, Math.min(5, rarity))];
	}

	/** "Combat 22 and Heart of the Mountain 7": what is missing for an island or a zone, or nothing. */
	public static String missing(SkyProfile p, Island island, String zone) {
		List<Need> all = new ArrayList<>(ISLANDS.getOrDefault(island, List.of()));
		if (zone != null) {
			all.addAll(ZONES.getOrDefault(Zones.key(zone), List.of()));
		}
		List<String> out = new ArrayList<>();
		for (Need n : all) {
			if (!n.met(p)) {
				out.add(n.text());
			}
		}
		return String.join(" and ", out);
	}
}
