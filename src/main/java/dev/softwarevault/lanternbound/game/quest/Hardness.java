package dev.softwarevault.lanternbound.game.quest;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.Skill;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Slayer;
import dev.softwarevault.lanternbound.game.skyblock.Zones;

/**
 * How hard a job in SkyBlock is, whatever the amount: 0 for something anyone can do on their
 * first day, 100 for the hardest there is. It is the same scale as {@link SkyProfile#might},
 * so a job of 50 suits somebody at 50. Places go by the levels of what lives there and by the
 * tools it takes, following the bestiary and the wiki.
 */
final class Hardness {
	private static final Map<Skill, Map<Island, Integer>> ISLANDS = new EnumMap<>(Skill.class);
	private static final Map<Skill, Map<String, Integer>> ZONES = new EnumMap<>(Skill.class);

	static final int[] SLAYER_ZOMBIE = {0, 8, 18, 32, 45, 72};
	private static final Map<Slayer, int[]> SLAYERS = new EnumMap<>(Map.of(
			Slayer.ZOMBIE, SLAYER_ZOMBIE, Slayer.SPIDER, new int[] {0, 10, 22, 38, 50, 78}, Slayer.WOLF, new int[] {0, 14, 28, 42, 54, 82},
			Slayer.ENDERMAN, new int[] {0, 38, 54, 67, 82}, Slayer.BLAZE, new int[] {0, 50, 62, 75, 88}, Slayer.VAMPIRE, new int[] {0, 20, 38, 54, 68, 80}));
	/** The Entrance, floors 1 to 7, then Master Mode 1 to 7. */
	private static final int[] FLOORS = {12, 18, 22, 27, 36, 44, 52, 61, 63, 66, 70, 77, 82, 88, 95};
	private static final int[] KUUDRA = {0, 55, 65, 74, 84, 94};
	private static final int[] RARITY = {0, 9, 24, 38, 60, 86};
	private static final int[] TROPHY = {56, 63, 76, 92};
	private static final int[] DROPS = {8, 8, 24, 45, 70};
	private static final int[] VISITORS = {4, 10, 24, 42, 62, 70};

	private Hardness() {
	}

	private static void on(Skill s, Object... pairs) {
		Map<Island, Integer> m = ISLANDS.computeIfAbsent(s, k -> new EnumMap<>(Island.class));
		for (int i = 0; i < pairs.length; i += 2) {
			m.put((Island) pairs[i], (Integer) pairs[i + 1]);
		}
	}

	private static void in(Skill s, Object... pairs) {
		Map<String, Integer> m = ZONES.computeIfAbsent(s, k -> new HashMap<>());
		for (int i = 0; i < pairs.length; i += 2) {
			m.put(Zones.key((String) pairs[i]), (Integer) pairs[i + 1]);
		}
	}

	static {
		on(Skill.COMBAT, Island.PRIVATE_ISLAND, 1, Island.HUB, 4, Island.FARMING_ISLANDS, 2, Island.GOLEMFORGE, 5, Island.DEEP_CAVERNS, 9,
				Island.WINTER, 10, Island.BACKWATER_BAYOU, 12, Island.SPIDERS_DEN, 15, Island.PARK, 20, Island.DWARVEN_MINES, 24, Island.RIFT, 26,
				Island.END, 30, Island.GALATEA, 30, Island.CRYSTAL_HOLLOWS, 38, Island.TORRHUS, 44, Island.MINESHAFT, 52, Island.CRIMSON_ISLE, 56);
		in(Skill.COMBAT, "Ruins", 9, "Crypts", 16, "Spider Mound", 18, "Arachne's Burrow", 38, "Arachne's Sanctuary", 44, "Howling Cave", 22,
				"Slimehill", 8, "Redstone Caverns", 8, "Diamond Reserve", 13, "Great Ice Wall", 28, "The Mist", 62, "Glacite Tunnels", 50,
				"Goblin Holdout", 40, "Dragon's Nest", 33, "Zealot Bruiser Hideout", 42, "Void Sepulture", 48, "Burning Desert", 57,
				"Blazing Volcano", 61, "Stronghold", 60, "Smoldering Tomb", 64, "Forgotten Skull", 62);
		on(Skill.MINING, Island.PRIVATE_ISLAND, 1, Island.HUB, 2, Island.GOLEMFORGE, 5, Island.SPIDERS_DEN, 6, Island.DEEP_CAVERNS, 10, Island.END, 12,
				Island.WINTER, 14, Island.CRIMSON_ISLE, 20, Island.DWARVEN_MINES, 28, Island.CRYSTAL_HOLLOWS, 46, Island.MINESHAFT, 72);
		in(Skill.MINING, "Copper Mine", 4, "Iron Mine", 6, "Gold Mine", 8, "Lapis Quarry", 9, "Redstone Caverns", 11, "Slimehill", 12,
				"Diamond Reserve", 15, "Gravel Mines", 5, "Goblin Burrows", 30, "Magma Fields", 50, "Glacite Tunnels", 62);
		on(Skill.FORAGING, Island.PRIVATE_ISLAND, 1, Island.HUB, 2, Island.PARK, 6, Island.GALATEA, 40, Island.TORRHUS, 62);
		in(Skill.FORAGING, "Birch Park", 4, "Spruce Woods", 6, "Dark Thicket", 9, "Savanna Woodland", 11, "Jungle Island", 15);
		on(Skill.FARMING, Island.PRIVATE_ISLAND, 1, Island.HUB, 2, Island.FARMING_ISLANDS, 4, Island.GARDEN, 9);
		in(Skill.FARMING, "The Barn", 3, "Mushroom Desert", 6);
		on(Skill.FISHING, Island.HUB, 2, Island.PARK, 5, Island.BACKWATER_BAYOU, 14, Island.WINTER, 16, Island.DWARVEN_MINES, 20, Island.LOTUS_ATOLL, 26,
				Island.GALATEA, 30, Island.CRYSTAL_HOLLOWS, 48, Island.CRIMSON_ISLE, 62);
		on(Skill.HUNTING, Island.GALATEA, 20, Island.TORRHUS, 45, Island.SAFARI, 52);
	}

	/** What the easiest of the allowed places asks of someone with this skill. */
	private static int place(Skill skill, Set<Island> islands, Set<String> areas) {
		Skill s = skill == null ? Skill.COMBAT : skill;
		Map<Island, Integer> on = ISLANDS.getOrDefault(s, Map.of());
		int best = Integer.MAX_VALUE;
		if (!areas.isEmpty()) {
			Map<String, Integer> in = ZONES.getOrDefault(s, Map.of());
			for (String a : areas) {
				String parent = Zones.parent(a);
				Integer v = in.get(a);
				if (v == null && parent != null) {
					v = in.get(parent);
				}
				best = Math.min(best, v != null ? v : on.getOrDefault(Zones.islandOf(a), 1));
			}
			return best;
		}
		for (Island i : islands) {
			best = Math.min(best, on.getOrDefault(i, 1));
		}
		return best == Integer.MAX_VALUE ? 1 : best;
	}

	private static int at(int[] table, int i) {
		return table[Math.max(0, Math.min(table.length - 1, i))];
	}

	static int rank(String rank) {
		return switch (rank) {
			case "S+" -> 17;
			case "S" -> 9;
			case "A" -> 4;
			case "B" -> 2;
			default -> 0;
		};
	}

	static int of(Goal g) {
		return switch (g.kind) {
			case SKILL_XP, SKILL_HITS -> place(g.skill, g.islands, g.areas);
			case SLAYER -> {
				Slayer s = Slayer.of(g.filter);
				yield s == null ? at(SLAYER_ZOMBIE, g.min) + 3 : at(SLAYERS.get(s), Math.max(1, g.min));
			}
			case DUNGEON -> at(FLOORS, g.filter.equals("M") ? g.min + 7 : g.min);
			case DUNGEON_RANK -> at(FLOORS, g.min) + rank(g.filter);
			case KUUDRA -> at(KUUDRA, Math.max(1, g.min));
			case SEA_CREATURE -> Math.max(at(RARITY, g.min), place(Skill.FISHING, g.islands, g.areas) + at(RARITY, g.min) / 3);
			case TROPHY_FISH -> at(TROPHY, g.min);
			case RARE_DROP -> g.filter.equals("PET") ? 20 : at(DROPS, g.min);
			case VISITOR -> at(VISITORS, g.min);
			case COMMISSION -> g.areas.isEmpty() && g.islands.isEmpty() ? 26 : g.areas.contains(Zones.key("Glacite Tunnels")) ? 60
					: g.islands.contains(Island.DWARVEN_MINES) ? 26 : g.islands.contains(Island.CRYSTAL_HOLLOWS) ? 44 : 60;
			case DRAGON -> g.filter.isEmpty() ? 34 : 44;
			case GOLDEN_GOBLIN -> 30;
			case PEST -> 14;
			case BURROW -> 24;
			default -> 3;
		};
	}
}
