package dev.softwarevault.lanternbound.game.quest;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.skyblock.Doors;
import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.Skill;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Slayer;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Stat;
import dev.softwarevault.lanternbound.game.skyblock.Zones;

/**
 * Makes a quest suit the player who takes it. The amounts stay as they are written; what
 * changes is how hard the job is: which tier of a boss, which floor, which rarity, which
 * place. It goes by the player's levels and equipment, and by the quest's rank, so an Easy
 * quest is easy for somebody who has everything and for somebody who has just begun. A job
 * that can't be done at all, like another level in a skill at its limit, is traded for one
 * that can.
 */
public final class Fit {
	private static final Map<Skill, List<Goal>> ANYWHERE = new EnumMap<>(Map.of(
			Skill.COMBAT, List.of(Goal.hits(Skill.COMBAT, 1, Island.SPIDERS_DEN), Goal.hits(Skill.COMBAT, 1, Island.END), Goal.hits(Skill.COMBAT, 1, Island.CRIMSON_ISLE)),
			Skill.MINING, List.of(Goal.hits(Skill.MINING, 1, Island.DEEP_CAVERNS), Goal.hits(Skill.MINING, 1, Island.DWARVEN_MINES),
					Goal.hits(Skill.MINING, 1, Island.CRYSTAL_HOLLOWS), Goal.hitsIn(Skill.MINING, 1, "Glacite Tunnels")),
			Skill.FORAGING, List.of(Goal.hits(Skill.FORAGING, 1, Island.PARK), Goal.hits(Skill.FORAGING, 1, Island.GALATEA), Goal.hits(Skill.FORAGING, 1, Island.TORRHUS)),
			Skill.FISHING, List.of(Goal.hits(Skill.FISHING, 1, Island.BACKWATER_BAYOU), Goal.hits(Skill.FISHING, 1, Island.LOTUS_ATOLL),
					Goal.hits(Skill.FISHING, 1, Island.CRIMSON_ISLE))));
	private static final List<Goal> COMMISSIONS = List.of(Goal.commission(1, Island.CRYSTAL_HOLLOWS), Goal.commissionIn(1, "Glacite Tunnels"));

	private Fit() {
	}

	// --- can it be done -----------------------------------------------------------------

	private static boolean place(Goal g, SkyProfile me) {
		if (!g.areas.isEmpty()) {
			for (String a : g.areas) {
				if (Doors.zone(me, a)) {
					return true;
				}
			}
			return false;
		}
		if (g.islands.isEmpty()) {
			return true;
		}
		for (Island i : g.islands) {
			if (Doors.island(me, i)) {
				return true;
			}
		}
		return false;
	}

	/** Places of the winter island, which is closed most of the year. */
	private static boolean winter(Goal g) {
		if (!g.areas.isEmpty()) {
			for (String a : g.areas) {
				if (Zones.islandOf(a) != Island.WINTER) {
					return false;
				}
			}
			return true;
		}
		return g.islands.size() == 1 && g.islands.contains(Island.WINTER);
	}

	private static int reachable(Island island, SkyProfile me) {
		int n = 0;
		for (String z : Zones.of(island)) {
			if (Doors.zone(me, z)) {
				n++;
			}
		}
		return n;
	}

	private static int islands(SkyProfile me) {
		int n = 0;
		for (Island i : Island.values()) {
			if (i != Island.UNKNOWN && i != Island.WINTER && i != Island.DARK_AUCTION && Doors.island(me, i)) {
				n++;
			}
		}
		return n;
	}

	/** Levels left to gain among the main skills, counting only levels from {@code from} up. */
	private static int room(SkyProfile me, int from) {
		int sum = 0;
		for (Skill s : Skill.MAIN) {
			int level = me.skill(s);
			if (level < 0) {
				sum += me.maxed(s) ? 0 : 5;
			} else {
				int top = level + me.room(s);
				sum += Math.max(0, top - Math.max(level, from - 1));
			}
		}
		return sum;
	}

	/** Whether a goal can be done as it stands, setting aside what the season allows. */
	public static boolean doable(Goal g, Sky sky) {
		return doable(g, sky, g.amount);
	}

	/** Whether what is left of a goal can still be done. */
	static boolean doable(Goal g, Sky sky, double left) {
		SkyProfile me = sky.me();
		return switch (g.kind) {
			case DEED -> true;
			case LEVEL_UP -> {
				if (g.skill == null) {
					yield room(me, g.min) >= left;
				}
				int room = me.room(g.skill);
				yield (room < 0 || room >= left) && (g.skill != Skill.HUNTING || Doors.island(me, Island.GALATEA));
			}
			case SKILL_XP -> (g.skill == null || !g.scaled() || !me.maxed(g.skill)) && place(g, me)
					&& (g.skill != Skill.HUNTING || Doors.island(me, Island.GALATEA));
			case SKILL_HITS -> place(g, me);
			case SLAYER -> {
				Slayer s = Slayer.of(g.filter);
				if (s != null) {
					yield Doors.slayer(me, s, g.min);
				}
				for (Slayer any : Slayer.values()) {
					if (Doors.slayer(me, any, g.min)) {
						yield true;
					}
				}
				yield false;
			}
			case DUNGEON, DUNGEON_RANK -> Doors.floor(me, g.filter.equals("M") ? g.min + 7 : g.min);
			case KUUDRA -> Doors.kuudra(me, g.min);
			case COMMISSION -> place(g, me) && Doors.island(me, Island.DWARVEN_MINES);
			case GOLDEN_GOBLIN -> Doors.island(me, Island.DWARVEN_MINES);
			case VISITOR, PEST -> Doors.island(me, Island.GARDEN);
			case SEA_CREATURE -> place(g, me) && Doors.bites(me, g.min);
			case TROPHY_FISH -> Doors.island(me, Island.CRIMSON_ISLE);
			case DRAGON -> Doors.island(me, Island.END);
			case RARE_DROP -> true;
			case BURROW -> sky.diana() != 0;
			case SOUL -> {
				if (g.filter.equals("enigma")) {
					int all = me.stat(Stat.ENIGMA_ALL);
					yield Doors.island(me, Island.RIFT) && (all > 0 ? all - me.stat(Stat.ENIGMA) >= g.amount : me.might() < 75);
				}
				// SkyBlock keeps no count in sight, but whoever has come this far has them all
				yield me.might() < 62;
			}
			case VISIT, AREA -> place(g, me);
			case EXPLORE -> g.islands.isEmpty() ? islands(me) >= g.amount
					: place(g, me) && reachable(g.islands.iterator().next(), me) >= g.amount;
		};
	}

	// --- the right version ---------------------------------------------------------------

	/** The same amount of the same job, from the gentlest to the toughest way of doing it. */
	private static List<Goal> versions(Goal g) {
		List<Goal> out = new ArrayList<>();
		switch (g.kind) {
			case SLAYER -> {
				Slayer s = Slayer.of(g.filter);
				for (int t = 1; t <= (s == null ? 5 : s.tiers); t++) {
					out.add(g.from(t));
				}
			}
			case DUNGEON -> {
				boolean master = g.filter.equals("M");
				for (int f = master ? 1 : 0; f <= (master ? 7 : 14); f++) {
					out.add(g.from(f));
				}
			}
			case DUNGEON_RANK -> {
				String lower = switch (g.filter) {
					case "S+" -> "S";
					case "S" -> "A";
					default -> "B";
				};
				for (int f = 1; f <= 3; f++) {
					out.add(g.by(lower).from(f));
				}
				for (int f = 1; f <= 14; f++) {
					out.add(g.from(f));
				}
			}
			case KUUDRA -> {
				for (int t = 1; t <= 5; t++) {
					out.add(g.from(t));
				}
			}
			case RARE_DROP -> {
				if (g.filter.equals("PET")) {
					out.add(g);
				} else {
					for (int t = Math.max(1, g.min - 2); t <= g.min; t++) {
						out.add(g.from(t));
					}
				}
			}
			case VISITOR -> {
				for (int r = Math.max(0, g.min - 2); r <= Math.max(1, g.min); r++) {
					out.add(g.from(r));
				}
			}
			case TROPHY_FISH -> {
				for (int t = Math.max(0, g.min - 2); t <= Math.min(3, g.min + 1); t++) {
					out.add(g.from(t));
				}
			}
			case SEA_CREATURE -> {
				List<Goal> places = places(g);
				// rarer ones take a lot longer, which would be more work rather than harder work, so only a step
				int top = g.amount <= 20 && g.min <= 1 ? g.min + 1 : g.min;
				for (int r = Math.max(0, g.min - 2); r <= top; r++) {
					for (Goal p : places) {
						out.add(p.from(r));
					}
				}
			}
			case COMMISSION, SKILL_HITS -> out.addAll(places(g));
			case SKILL_XP -> {
				if (!g.elsewhere.isEmpty()) {
					out.addAll(places(g));
				} else {
					out.add(g);
				}
			}
			default -> out.add(g);
		}
		return out;
	}

	private static List<Goal> places(Goal g) {
		List<Goal> out = new ArrayList<>();
		out.add(g.in(g));
		List<Goal> more = g.elsewhere;
		if (more.isEmpty() && g.islands.isEmpty() && g.areas.isEmpty()) {
			more = g.kind == Goal.Kind.COMMISSION ? COMMISSIONS
					: ANYWHERE.getOrDefault(g.kind == Goal.Kind.SEA_CREATURE ? Skill.FISHING : g.skill == null ? Skill.COMBAT : g.skill, List.of());
		}
		for (Goal o : more) {
			out.add(g.in(o));
		}
		return out;
	}

	/** Levels gained count from about where the player is, so they are neither out of reach nor thrown in. */
	private static Goal levels(Goal g, Sky sky) {
		SkyProfile me = sky.me();
		if (g.skill != null) {
			return doable(g, sky) ? me.skill(g.skill) >= 0 ? g.from(0) : g : null;
		}
		int usual = me.averageSkill();
		if (usual < 0) {
			return g;
		}
		for (int from = Math.max(5, (usual - 4) / 5 * 5); from > 0; from -= 5) {
			Goal at = g.from(from);
			if (doable(at, sky)) {
				return at;
			}
		}
		return null;
	}

	/** The version of a goal that suits this player and a quest of this rank, or null if none of them can be done. */
	static Goal goal(Goal g, Rank rank, Sky sky) {
		if (g.kind == Goal.Kind.DEED) {
			return g;
		}
		if (g.kind == Goal.Kind.LEVEL_UP) {
			return levels(g, sky);
		}
		int want = sky.want(Swaps.trade(g), rank);
		if (want < 0 && doable(g, sky)) {
			return g;
		}
		Goal best = null;
		int bestHard = 0;
		for (Goal v : versions(g)) {
			if (!doable(v, sky)) {
				continue;
			}
			int hard = Hardness.of(v);
			// the toughest that isn't too tough, or else the gentlest there is
			boolean better = best == null || (hard <= want ? hard > bestHard || bestHard > want : hard < bestHard);
			if (better) {
				best = v;
				bestHard = hard;
			}
		}
		if (best == null) {
			return null;
		}
		if (best.kind == Goal.Kind.SKILL_XP && best.scaled()) {
			int level = best.levelFor(sky.me()::skill);
			// early levels are so small that the least amount asked for is more than the share says
			if (level >= 0 && best.scale * (best.skill == null ? Skill.FARMING : best.skill).needFrom(level) < best.amount) {
				return best.flat();
			}
		}
		return best;
	}

	/** How far off a job is from what this player should get, for choosing among several. */
	private static int off(Goal g, Rank rank, Sky sky) {
		int want = sky.want(Swaps.trade(g), rank);
		if (want < 0 || g.kind == Goal.Kind.LEVEL_UP || g.kind == Goal.Kind.SKILL_XP) {
			return 0;
		}
		// a walk or a bit of luck is no harder for anyone, so it is only right for those near the start
		return strength(g) ? Math.max(0, want - Hardness.of(g) - 10) : Math.max(0, want - 30);
	}

	/** Something of the same sort for a goal nobody could ask of this player. {@code turn} picks among them. */
	static Goal instead(Goal g, QuestDef def, Sky sky, List<Goal> others, int turn) {
		List<Goal> can = new ArrayList<>();
		for (Goal c : Swaps.of(g, def.rank)) {
			Goal fitted = goal(c, def.rank, sky);
			if (fitted == null || winter(fitted) && !sky.workshop()) {
				continue;
			}
			boolean twice = fitted.kind == g.kind && fitted.skill == g.skill && fitted.filter.equals(g.filter);
			for (Goal o : others) {
				twice |= o != null && o.kind == fitted.kind && o.skill == fitted.skill;
			}
			for (Goal o : can) {
				twice |= o.same(fitted);
			}
			if (!twice) {
				can.add(fitted);
			}
		}
		// the nearest in spirit come first, unless they are far too easy
		can.sort(java.util.Comparator.comparingInt(c -> off(c, def.rank, sky) / 12));
		// fighting something somewhere is always possible
		return can.isEmpty() ? Goal.hits(Skill.COMBAT, 100 * (1 + def.rank.ordinal() * def.rank.ordinal())) : can.get(Math.floorMod(turn, can.size()));
	}

	/** All goals of a quest, each the way this player should get it. */
	public static List<Goal> goals(QuestDef def, Sky sky) {
		List<Goal> out = new ArrayList<>(def.goals.size());
		for (Goal g : def.goals) {
			out.add(goal(g, def.rank, sky));
		}
		for (int i = 0; i < out.size(); i++) {
			if (out.get(i) == null) {
				// partners count their progress together, so theirs has to stay the same sort of job
				out.set(i, def.type == QuestDef.Type.COOP ? gentlest(def.goals.get(i)) : instead(def.goals.get(i), def, sky, out, 0));
			}
		}
		return out;
	}

	private static Goal gentlest(Goal g) {
		return g.kind == Goal.Kind.LEVEL_UP ? g : versions(g).get(0);
	}

	/** Whether a goal has become a different job altogether, rather than the same one done some other way. */
	public static boolean swapped(Goal was, Goal is) {
		return was.kind != is.kind || was.skill != is.skill
				// another boss, or floors in place of Master Mode, or fairy souls in place of enigma souls
				|| (was.kind == Goal.Kind.SLAYER || was.kind == Goal.Kind.DUNGEON || was.kind == Goal.Kind.SOUL || was.kind == Goal.Kind.RARE_DROP) && !was.filter.equals(is.filter);
	}

	// --- the board ------------------------------------------------------------------------

	private static boolean strength(Goal g) {
		return switch (g.kind) {
			case SKILL_HITS, SLAYER, DUNGEON, DUNGEON_RANK, KUUDRA, SEA_CREATURE, COMMISSION, TROPHY_FISH -> true;
			default -> false;
		};
	}

	/**
	 * How well a notice suits a board this player reads, from 0 for one that asks for something
	 * impossible to 1 for one that is just right. One that is far too easy or too hard whatever
	 * way it is done is still there now and then.
	 */
	public static float suits(QuestDef def, Sky sky) {
		if (def.type == QuestDef.Type.COOP) {
			return 1;
		}
		int can = 0;
		float gap = 0;
		int measured = 0;
		for (Goal g : def.goals) {
			Goal fitted = goal(g, def.rank, sky);
			if (fitted == null || winter(fitted) && !sky.workshop()) {
				if (!def.anyOf) {
					return 0;
				}
				continue;
			}
			can++;
			int want = sky.want(Swaps.trade(g), def.rank);
			if (want >= 0 && strength(fitted)) {
				gap += want - Hardness.of(fitted);
				measured++;
			}
		}
		if (can == 0) {
			return 0;
		}
		float suits = 1;
		if (measured > 0) {
			float d = gap / measured;
			suits = d > 45 ? 0.15f : d > 30 ? 0.4f : d > 16 ? 0.75f : d < -30 ? 0.15f : d < -14 ? 0.5f : 1;
		}
		return can < def.goals.size() ? suits * 0.6f : suits;
	}
}
