package dev.softwarevault.lanternbound.game.content;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.entity.Animal;
import dev.softwarevault.lanternbound.game.util.Rng;
import dev.softwarevault.lanternbound.game.world.Level;
import dev.softwarevault.lanternbound.game.world.Terrain;

/**
 * Which animals live on which isle. They are only there once the lantern of the isle burns: before that nothing
 * moves, and that is how you know something is wrong. None of it is saved; it is somewhere else every time.
 */
public final class Wildlife {
	/** What it does all day. */
	public enum Habit {
		PECK, HOP, PROWL, HANG, FLIT
	}

	/** How it gets away from people. */
	public enum Exit {
		FLY, RUN, DIVE
	}

	/** @param shy how close somebody may come before it is off, 0 for never minding */
	public record Kind(String id, Habit habit, float walk, float run, float shy, Exit exit, String cry, float pitch) {
	}

	/** @param where "" for anywhere, "shore" for the water's edge, or the name of a prop they keep close to */
	private record Herd(String kind, int count, boolean flock, String where) {
	}

	/** One of these for everybody on an isle. */
	public static final class Peace {
		public float quiet;
	}

	private static final Map<String, Kind> KINDS = new LinkedHashMap<>();
	private static final Map<String, List<Herd>> LIVES = new LinkedHashMap<>();

	private Wildlife() {
	}

	static {
		for (String bird : new String[] {"sparrow", "robin", "bluebird", "songster"}) {
			kind(new Kind(bird, Habit.PECK, 22, 74, 34, Exit.FLY, "wild_flutter", 1.15f));
		}
		kind(new Kind("dove", Habit.PECK, 16, 66, 30, Exit.FLY, "wild_flutter", 0.9f));
		kind(new Kind("gull", Habit.PECK, 20, 82, 40, Exit.FLY, "wild_caw", 1.5f));
		kind(new Kind("crow", Habit.PECK, 20, 78, 38, Exit.FLY, "wild_caw", 1));
		kind(new Kind("crane", Habit.PECK, 14, 60, 32, Exit.FLY, "page", 1.5f));
		kind(new Kind("owlet", Habit.PECK, 0.1f, 62, 30, Exit.FLY, "wild_flutter", 0.75f));
		kind(new Kind("bat", Habit.HANG, 0.1f, 86, 46, Exit.FLY, "wild_squeak", 1.7f));
		kind(new Kind("hen", Habit.PECK, 18, 72, 26, Exit.RUN, "wild_cluck", 1));
		kind(new Kind("cat", Habit.PROWL, 24, 0, 0, Exit.RUN, "pet_purr", 0.95f));
		kind(new Kind("ginger", Habit.PROWL, 24, 0, 0, Exit.RUN, "pet_purr", 1.05f));
		kind(new Kind("foxkit", Habit.PROWL, 26, 104, 44, Exit.RUN, "wild_squeak", 0.8f));
		kind(new Kind("hare", Habit.HOP, 26, 122, 48, Exit.RUN, "", 1));
		kind(new Kind("snowhare", Habit.HOP, 26, 122, 48, Exit.RUN, "", 1));
		kind(new Kind("moonhare", Habit.HOP, 26, 122, 52, Exit.RUN, "", 1));
		kind(new Kind("squirrel", Habit.HOP, 30, 112, 40, Exit.RUN, "wild_squeak", 1.2f));
		kind(new Kind("mouse", Habit.PROWL, 30, 96, 36, Exit.DIVE, "wild_squeak", 1.4f));
		kind(new Kind("hedgehog", Habit.PROWL, 12, 26, 22, Exit.RUN, "", 1));
		kind(new Kind("frog", Habit.HOP, 26, 78, 30, Exit.DIVE, "wild_croak", 1));
		kind(new Kind("crab", Habit.PROWL, 20, 70, 28, Exit.RUN, "", 1));
		kind(new Kind("newt", Habit.PROWL, 26, 96, 34, Exit.DIVE, "", 1));
		kind(new Kind("beetle", Habit.PROWL, 10, 44, 24, Exit.DIVE, "", 1));
		kind(new Kind("sheep", Habit.PECK, 9, 48, 17, Exit.RUN, "wild_baa", 1));
		kind(new Kind("molekit", Habit.PROWL, 20, 84, 30, Exit.DIVE, "wild_squeak", 0.95f));
		for (String wing : new String[] {"meadow", "sky", "rose", "pale"}) {
			kind(new Kind("flutter_" + wing, Habit.FLIT, 0, 0, 24, Exit.FLY, "", 1));
		}

		live("hearthstead", one("ginger", 1, "hearth_house"), flock("hen", 2, "beehive"), flock("sparrow", 3, "well"), one("bluebird", 1, ""), one("flutter_meadow", 2, ""), one("flutter_rose", 1, ""));
		live("lanternvale", flock("dove", 4, "fountain"), flock("sparrow", 3, "stall_fruit"), one("cat", 1, "house_library"), one("mouse", 1, "house_shop"), one("flutter_pale", 2, ""));
		live("haybarrow", flock("hen", 4, "barn"), flock("sheep", 3, "windmill"), flock("crow", 2, "pumpkin"), one("mouse", 2, "haybale"), one("hare", 2, ""), one("flutter_meadow", 3, ""), one("flutter_sky", 1, ""));
		live("whisperwood", one("squirrel", 3, ""), one("robin", 3, ""), one("hare", 2, ""), one("hedgehog", 1, ""), one("foxkit", 1, ""), one("flutter_pale", 2, ""));
		live("silkthorn", one("beetle", 3, ""), one("hedgehog", 1, ""), one("flutter_pale", 4, ""));
		live("anvilheart", one("mouse", 2, "crate"), one("bat", 2, ""), flock("songster", 3, "lamp"));
		live("mirefen", one("frog", 6, "shore"), one("flutter_sky", 3, ""), one("beetle", 1, ""));
		live("cinder", one("newt", 5, ""));
		live("ossuary", one("bat", 3, ""), one("mouse", 2, ""), flock("crow", 2, "tree_dead"));
		live("starfall", one("beetle", 3, ""), one("moonhare", 1, ""));
		live("lunewild", one("moonhare", 4, ""), one("owlet", 1, ""), one("frog", 2, "shore"), one("flutter_pale", 2, ""));
		live("prismdeep", one("beetle", 3, ""), one("bat", 2, ""));
		live("frostbell", one("snowhare", 3, ""), flock("robin", 3, "snowman"));
		live("stillcourt", flock("dove", 5, ""), one("flutter_pale", 2, ""));
		live("wickby", flock("gull", 3, "shore"), one("crab", 3, "shore"), flock("hen", 3, "haybale"), flock("sheep", 2, "well"), one("flutter_rose", 2, ""), one("flutter_meadow", 2, ""));

		live("gloaming", one("bat", 2, ""), one("owlet", 1, ""));
		live("longtable", one("mouse", 4, "table_chair"), one("hedgehog", 2, ""), one("flutter_pale", 2, ""));
		live("storybook", one("crane", 5, ""), one("mouse", 1, "giant_book"));
		live("dreamsea", one("crab", 4, "shore"), flock("gull", 2, ""));
		live("owlwood", one("owlet", 3, ""), one("foxkit", 2, ""), one("hare", 1, ""), one("mouse", 1, ""));
		live("midnight", one("cat", 1, "fortune_tent"), one("ginger", 1, "crate"), one("mouse", 2, "night_stall"));
		live("nightmill", one("molekit", 3, ""), one("mouse", 2, "sack_pile"));
		live("wolfhour", flock("sheep", 4, "fence_h"), flock("crow", 3, "scarecrow"), one("owlet", 1, ""));
		live("rimeglass", one("snowhare", 4, ""));
		live("choir", one("songster", 2, ""), one("bluebird", 2, ""), one("robin", 2, ""));
		live("daybreak", flock("dove", 4, ""), one("bluebird", 2, ""));
	}

	private static void kind(Kind k) {
		KINDS.put(k.id(), k);
	}

	private static Herd one(String kind, int count, String where) {
		return new Herd(kind, count, false, where);
	}

	private static Herd flock(String kind, int count, String where) {
		return new Herd(kind, count, true, where);
	}

	private static void live(String region, Herd... herds) {
		LIVES.put(region, List.of(herds));
	}

	public static Iterable<Kind> kinds() {
		return KINDS.values();
	}

	public static Kind get(String id) {
		Kind k = KINDS.get(id);
		if (k == null) {
			throw new IllegalArgumentException("no such animal: " + id);
		}
		return k;
	}

	public static Iterable<String> regions() {
		return LIVES.keySet();
	}

	/** Everybody who lives here, each somewhere they can stand and not right in front of the hero. */
	public static List<Animal> settle(Level level, String region, Peace peace, Rng rng) {
		List<Animal> out = new ArrayList<>();
		for (Herd h : LIVES.getOrDefault(region, List.of())) {
			Kind k = get(h.kind());
			float[] middle = null;
			for (int i = 0; i < h.count(); i++) {
				if (middle == null || !h.flock()) {
					middle = place(level, h.where(), rng);
					if (middle == null) {
						break;
					}
				}
				float[] at = i == 0 ? middle : beside(level, middle, h.flock() ? 26 : 12, rng);
				if (at != null) {
					out.add(new Animal(k, peace, at[0], at[1], rng.nextFloat()));
				}
			}
		}
		return out;
	}

	private static float[] place(Level level, String where, Rng rng) {
		List<float[]> near = where.isEmpty() || where.equals("shore") ? List.of() : level.where(where);
		for (int i = 0; i < 90; i++) {
			float x;
			float y;
			if (near.isEmpty()) {
				x = rng.range(24f, level.pw - 24f);
				y = rng.range(24f, level.ph - 24f);
			} else {
				float[] p = near.get(rng.nextInt(near.size()));
				x = p[0] + rng.range(-44f, 44f);
				y = p[1] + rng.range(-10f, 34f);
			}
			if (fits(level, x, y) && (!where.equals("shore") || shore(level, x, y))) {
				return new float[] {x, y};
			}
		}
		return null;
	}

	private static float[] beside(Level level, float[] middle, float far, Rng rng) {
		for (int i = 0; i < 24; i++) {
			float x = middle[0] + rng.range(-far, far);
			float y = middle[1] + rng.range(-far * 0.7f, far * 0.7f);
			if (fits(level, x, y) && level.clearPath(middle[0], middle[1], x, y, 3)) {
				return new float[] {x, y};
			}
		}
		return null;
	}

	private static boolean fits(Level level, float x, float y) {
		return level.terrainAt(x, y).walkable() && !level.blocked(x, y, 6, false) && (level.hero == null || level.hero.distTo(x, y) > 56);
	}

	private static boolean shore(Level level, float x, float y) {
		for (int i = 0; i < 8; i++) {
			double a = i * Math.PI / 4;
			if (level.terrainAt(x + (float) Math.cos(a) * 20, y + (float) Math.sin(a) * 20).kind == Terrain.Kind.WATER) {
				return true;
			}
		}
		return false;
	}
}
