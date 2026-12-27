package dev.softwarevault.lanternbound.game.quest;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent.Rarity;
import dev.softwarevault.lanternbound.game.skyblock.Skill;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile;

/**
 * What to ask for instead when somebody can't do a job at all: the skill is at its limit, the
 * souls are all found, the way there is closed. The new job stays as close to the old one as
 * it can, so a farming quest stays outdoors and a fight stays a fight.
 */
final class Swaps {
	/** Skills that feel alike, nearest first. */
	private static final Map<Skill, List<Skill>> KIN = new EnumMap<>(Map.of(
			Skill.FARMING, List.of(Skill.FORAGING, Skill.FISHING, Skill.HUNTING, Skill.MINING),
			Skill.MINING, List.of(Skill.FORAGING, Skill.COMBAT, Skill.FISHING, Skill.HUNTING),
			Skill.COMBAT, List.of(Skill.HUNTING, Skill.TAMING, Skill.MINING, Skill.FISHING),
			Skill.FORAGING, List.of(Skill.HUNTING, Skill.FARMING, Skill.MINING, Skill.FISHING),
			Skill.FISHING, List.of(Skill.HUNTING, Skill.FORAGING, Skill.FARMING, Skill.MINING),
			Skill.ENCHANTING, List.of(Skill.ALCHEMY, Skill.CARPENTRY, Skill.TAMING, Skill.FISHING),
			Skill.ALCHEMY, List.of(Skill.ENCHANTING, Skill.CARPENTRY, Skill.FARMING, Skill.TAMING),
			Skill.TAMING, List.of(Skill.HUNTING, Skill.COMBAT, Skill.FISHING, Skill.ALCHEMY),
			Skill.CARPENTRY, List.of(Skill.ALCHEMY, Skill.ENCHANTING, Skill.FORAGING, Skill.MINING),
			Skill.HUNTING, List.of(Skill.FORAGING, Skill.FISHING, Skill.COMBAT, Skill.TAMING)));

	/** For each sort of job, something to do of each rank, from Easy to Impossible. */
	private static final Map<SkyProfile.Trade, List<List<Goal>>> JOBS = new EnumMap<>(SkyProfile.Trade.class);

	static {
		JOBS.put(SkyProfile.Trade.FARM, List.of(
				List.of(Goal.hits(Skill.FARMING, 300), Goal.pests(4)),
				List.of(Goal.pests(10), Goal.visitor(0, 5)),
				List.of(Goal.pests(30), Goal.visitor(1, 8)),
				List.of(Goal.visitor(2, 10), Goal.pests(70)),
				List.of(Goal.visitor(3, 8), Goal.pests(200))));
		JOBS.put(SkyProfile.Trade.FIGHT, List.of(
				List.of(Goal.hits(Skill.COMBAT, 60), Goal.slayer("", 1, 1)),
				List.of(Goal.slayer("", 1, 2), Goal.hits(Skill.COMBAT, 200)),
				List.of(Goal.slayer("", 2, 4), Goal.kuudra(1, 2), Goal.hits(Skill.COMBAT, 500)),
				List.of(Goal.slayer("", 3, 8), Goal.kuudra(2, 5), Goal.hits(Skill.COMBAT, 2000)),
				List.of(Goal.slayer("", 4, 25), Goal.kuudra(3, 10), Goal.hits(Skill.COMBAT, 6000))));
		JOBS.put(SkyProfile.Trade.DIG, List.of(
				List.of(Goal.hits(Skill.MINING, 200), Goal.commission(2)),
				List.of(Goal.commission(5), Goal.hits(Skill.MINING, 500)),
				List.of(Goal.commission(12), Goal.hits(Skill.MINING, 1500)),
				List.of(Goal.commission(40), Goal.hits(Skill.MINING, 6000)),
				List.of(Goal.commission(100), Goal.goldenGoblin(5), Goal.hits(Skill.MINING, 20000))));
		JOBS.put(SkyProfile.Trade.CHOP, List.of(
				List.of(Goal.hits(Skill.FORAGING, 120)),
				List.of(Goal.hits(Skill.FORAGING, 400)),
				List.of(Goal.hits(Skill.FORAGING, 1200)),
				List.of(Goal.hits(Skill.FORAGING, 4000)),
				List.of(Goal.hits(Skill.FORAGING, 12000))));
		JOBS.put(SkyProfile.Trade.FISH, List.of(
				List.of(Goal.hits(Skill.FISHING, 20)),
				List.of(Goal.seaCreature(Rarity.COMMON, 12), Goal.hits(Skill.FISHING, 60)),
				List.of(Goal.seaCreature(Rarity.UNCOMMON, 20), Goal.trophy(0, 6)),
				List.of(Goal.seaCreature(Rarity.RARE, 25), Goal.trophy(1, 10)),
				List.of(Goal.seaCreature(Rarity.LEGENDARY, 6), Goal.trophy(2, 5))));
		JOBS.put(SkyProfile.Trade.HUNT, List.of(
				List.of(Goal.explore(Island.GALATEA, 4), Goal.explore(Island.PARK, 4)),
				List.of(Goal.hits(Skill.FORAGING, 300), Goal.explore(Island.GALATEA, 8)),
				List.of(Goal.hits(Skill.COMBAT, 400), Goal.explore(Island.GALATEA, 14)),
				List.of(Goal.slayer("wolf", 3, 8), Goal.hits(Skill.COMBAT, 1800)),
				List.of(Goal.slayer("wolf", 4, 20), Goal.hits(Skill.COMBAT, 6000))));
		JOBS.put(SkyProfile.Trade.MAGIC, List.of(
				List.of(Goal.area("Wizard Tower"), Goal.area("Library")),
				List.of(Goal.soul(true, 2), Goal.explore(Island.RIFT, 5), Goal.explore(Island.HUB, 10)),
				List.of(Goal.soul(true, 5), Goal.dungeon(2, false, 3), Goal.slayer("", 2, 4)),
				List.of(Goal.dungeonRank("S", 4, 4), Goal.slayer("", 3, 8)),
				List.of(Goal.dungeonRank("S", 7, 8), Goal.slayer("", 4, 25))));
		JOBS.put(SkyProfile.Trade.DEEP, List.of(
				List.of(Goal.dungeon(0, false, 1), Goal.hitsIn(Skill.COMBAT, 60, "Crypts")),
				List.of(Goal.dungeon(1, false, 2), Goal.hitsIn(Skill.COMBAT, 150, "Crypts"), Goal.slayer("zombie", 1, 2)),
				List.of(Goal.dungeon(3, false, 4), Goal.slayer("zombie", 2, 4), Goal.hits(Skill.COMBAT, 500)),
				List.of(Goal.dungeonRank("S", 5, 4), Goal.dungeon(5, false, 6), Goal.slayer("zombie", 3, 8)),
				List.of(Goal.dungeonRank("S", 7, 8), Goal.slayer("zombie", 4, 25))));
		JOBS.put(SkyProfile.Trade.RIFT, List.of(
				List.of(Goal.wander(3), Goal.explore(Island.HUB, 7)),
				List.of(Goal.explore(Island.RIFT, 6), Goal.wander(5), Goal.explore(Island.HUB, 12)),
				List.of(Goal.slayer("", 2, 4), Goal.soul(true, 3), Goal.hits(Skill.COMBAT, 500)),
				List.of(Goal.slayer("", 3, 8), Goal.dungeon(5, false, 6)),
				List.of(Goal.slayer("", 4, 25), Goal.dungeonRank("S", 7, 8))));
		JOBS.put(SkyProfile.Trade.ANY, List.of(
				List.of(Goal.hits(Skill.COMBAT, 60), Goal.hits(Skill.MINING, 200), Goal.hits(Skill.FORAGING, 100), Goal.hits(Skill.FISHING, 15), Goal.hits(Skill.FARMING, 300)),
				List.of(Goal.hits(Skill.COMBAT, 200), Goal.hits(Skill.MINING, 500), Goal.hits(Skill.FORAGING, 300), Goal.hits(Skill.FISHING, 50), Goal.hits(Skill.FARMING, 1500)),
				List.of(Goal.slayer("", 2, 4), Goal.commission(10), Goal.hits(Skill.FORAGING, 1000), Goal.hits(Skill.COMBAT, 500), Goal.hits(Skill.MINING, 1500)),
				List.of(Goal.slayer("", 3, 8), Goal.dungeonRank("S", 4, 4), Goal.commission(40), Goal.kuudra(2, 5), Goal.hits(Skill.COMBAT, 2000), Goal.hits(Skill.MINING, 6000)),
				List.of(Goal.slayer("", 4, 25), Goal.dungeonRank("S", 7, 8), Goal.kuudra(3, 10), Goal.hits(Skill.COMBAT, 6000), Goal.hits(Skill.MINING, 20000))));
	}

	private Swaps() {
	}

	/** What a goal is about. */
	static SkyProfile.Trade trade(Goal g) {
		return switch (g.kind) {
			case SKILL_XP, SKILL_HITS, LEVEL_UP -> g.skill == null ? SkyProfile.Trade.ANY : switch (g.skill) {
				case FARMING -> SkyProfile.Trade.FARM;
				case MINING -> SkyProfile.Trade.DIG;
				case COMBAT, TAMING -> SkyProfile.Trade.FIGHT;
				case FORAGING -> SkyProfile.Trade.CHOP;
				case FISHING -> SkyProfile.Trade.FISH;
				case HUNTING -> SkyProfile.Trade.HUNT;
				case ENCHANTING, ALCHEMY, CARPENTRY, RUNECRAFTING -> SkyProfile.Trade.MAGIC;
				default -> SkyProfile.Trade.ANY;
			};
			case SLAYER -> g.filter.equals("vampire") ? SkyProfile.Trade.RIFT : SkyProfile.Trade.FIGHT;
			case KUUDRA, DRAGON, BURROW -> SkyProfile.Trade.FIGHT;
			case DUNGEON, DUNGEON_RANK -> SkyProfile.Trade.DEEP;
			case COMMISSION, GOLDEN_GOBLIN -> SkyProfile.Trade.DIG;
			case VISITOR, PEST -> SkyProfile.Trade.FARM;
			case SEA_CREATURE, TROPHY_FISH -> SkyProfile.Trade.FISH;
			case SOUL -> g.filter.equals("enigma") ? SkyProfile.Trade.RIFT : SkyProfile.Trade.ANY;
			case VISIT, AREA, EXPLORE -> g.islands.contains(Island.RIFT) ? SkyProfile.Trade.RIFT : SkyProfile.Trade.ANY;
			default -> SkyProfile.Trade.ANY;
		};
	}

	/** Everything that could take the place of a goal, the closest first. */
	static List<Goal> of(Goal g, Rank rank) {
		List<Goal> out = new ArrayList<>();
		boolean levels = g.kind == Goal.Kind.LEVEL_UP;
		if ((levels || g.kind == Goal.Kind.SKILL_XP) && g.skill != null) {
			// as many levels, or as much of one, in a skill that still has some
			for (Skill s : KIN.getOrDefault(g.skill, List.of())) {
				out.add(levels ? Goal.levelUp(s, (int) g.amount) : g.scaled() ? Goal.xp(s, g.scale, g.amount) : Goal.xpFixed(s, g.amount));
			}
			if (levels) {
				out.add(Goal.levelUp(null, (int) g.amount));
			}
		}
		out.addAll(JOBS.get(trade(g)).get(rank.ordinal()));
		out.addAll(JOBS.get(SkyProfile.Trade.ANY).get(rank.ordinal()));
		return out;
	}
}
