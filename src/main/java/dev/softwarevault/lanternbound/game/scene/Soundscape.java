package dev.softwarevault.lanternbound.game.scene;

import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.world.Level;

/**
 * What an isle sounds like on its own: a bird somewhere, a drop in a cave, the mill at work. One thing at a time and
 * long pauses in between, so it never turns into a noise. Where nothing has woken up yet there is only the wind.
 */
final class Soundscape {
	/**
	 * @param when "" for always, "day" or "night" for the hours in Minecraft, or flags that have to hold
	 * @param often how likely it is compared to the others
	 */
	private record Voice(String sound, float volume, int often, String when) {
	}

	private static Voice v(String sound, float volume, int often) {
		return new Voice(sound, volume, often, "");
	}

	private static Voice v(String sound, float volume, int often, String when) {
		return new Voice(sound, volume, often, when);
	}

	private static final Map<String, List<Voice>> ALL = Map.ofEntries(
			Map.entry("hearthstead", List.of(v("amb_birds", 0.13f, 4, "day"), v("amb_birds_far", 0.14f, 3, "day"), v("amb_leaves", 0.12f, 3), v("amb_crickets", 0.07f, 4, "night"), v("amb_owl", 0.12f, 2, "night"))),
			Map.entry("home", List.of(v("amb_hearth", 0.3f, 1))),
			Map.entry("lanternvale", List.of(v("amb_crowd", 0.12f, 4), v("amb_bell", 0.12f, 1), v("amb_birds_far", 0.1f, 2), v("amb_crickets", 0.06f, 2))),
			Map.entry("haybarrow", List.of(v("amb_leaves", 0.16f, 4), v("amb_birds", 0.12f, 3), v("amb_birds_far", 0.12f, 2), v("amb_wind", 0.12f, 1))),
			Map.entry("whisperwood", List.of(v("amb_leaves", 0.17f, 4), v("amb_birds_far", 0.14f, 3), v("amb_birds", 0.1f, 2), v("amb_owl", 0.1f, 1))),
			Map.entry("lunewild", List.of(v("amb_frogs", 0.13f, 3), v("amb_crickets", 0.08f, 3), v("amb_owl", 0.13f, 2), v("amb_water", 0.12f, 2))),
			Map.entry("silkthorn", List.of(v("amb_cave", 0.2f, 3), v("amb_wind", 0.14f, 2), v("amb_drip", 0.12f, 1))),
			Map.entry("anvilheart", List.of(v("amb_machine", 0.15f, 4), v("amb_cave", 0.18f, 2), v("amb_drip", 0.14f, 2))),
			Map.entry("prismdeep", List.of(v("amb_glass", 0.12f, 4), v("amb_drip", 0.16f, 3), v("amb_cave", 0.18f, 2))),
			Map.entry("mirefen", List.of(v("amb_frogs", 0.16f, 4), v("amb_water", 0.14f, 3), v("amb_crickets", 0.07f, 2))),
			Map.entry("cinder", List.of(v("amb_lava", 0.24f, 4), v("amb_wind", 0.14f, 2), v("amb_hearth", 0.16f, 2))),
			Map.entry("ossuary", List.of(v("amb_cave", 0.22f, 3), v("amb_drip", 0.16f, 3), v("amb_wind", 0.12f, 1))),
			Map.entry("starfall", List.of(v("amb_glass", 0.13f, 3), v("amb_wind", 0.16f, 3))),
			Map.entry("seam", List.of(v("amb_ticks", 0.14f, 3), v("amb_wind", 0.12f, 2), v("amb_glass", 0.08f, 1))),
			Map.entry("frostbell", List.of(v("amb_wind", 0.18f, 3), v("amb_ice", 0.13f, 2), v("amb_bell", 0.13f, 2))),
			Map.entry("stillcourt", List.of(v("amb_wind", 0.14f, 3), v("amb_bell", 0.1f, 1), v("amb_crickets", 0.06f, 2, "lit.stillcourt"))),
			Map.entry("wickby", List.of(v("bees", 0.1f, 2, "wick.lit"), v("amb_birds", 0.12f, 3, "wick.lit"), v("amb_leaves", 0.13f, 3), v("amb_water", 0.12f, 2), v("amb_crowd", 0.08f, 1, "wick.lit"))),
			Map.entry("gloaming", List.of(v("amb_wind", 0.18f, 3), v("amb_bell", 0.12f, 2), v("amb_crickets", 0.05f, 1))),
			Map.entry("longtable", List.of(v("amb_crowd", 0.14f, 4, "lit.longtable"), v("amb_hearth", 0.18f, 2), v("amb_leaves", 0.1f, 1))),
			Map.entry("storybook", List.of(v("amb_paper", 0.18f, 4), v("amb_wind", 0.12f, 2), v("amb_owl", 0.09f, 1))),
			Map.entry("dreamsea", List.of(v("amb_water", 0.18f, 3), v("amb_sleeper", 0.24f, 3), v("amb_glass", 0.06f, 1))),
			Map.entry("owlwood", List.of(v("amb_owl", 0.17f, 4), v("amb_crickets", 0.08f, 3), v("amb_leaves", 0.14f, 2), v("amb_hearth", 0.12f, 1))),
			Map.entry("midnight", List.of(v("amb_crowd", 0.18f, 5), v("amb_bell", 0.12f, 1), v("coin", 0.05f, 1))),
			Map.entry("gulf", List.of(v("amb_cave", 0.22f, 2), v("amb_sleeper", 0.12f, 1))),
			Map.entry("belly", List.of(v("amb_lava", 0.2f, 3), v("amb_drip", 0.16f, 3), v("amb_sleeper", 0.2f, 2))),
			Map.entry("nightmill", List.of(v("amb_machine", 0.2f, 5, "h8.levers"), v("amb_drip", 0.14f, 2), v("amb_wind", 0.12f, 1))),
			Map.entry("wolfhour", List.of(v("amb_wind", 0.18f, 4), v("amb_leaves", 0.1f, 2), v("whisper", 0.07f, 1), v("amb_owl", 0.07f, 1))),
			Map.entry("rimeglass", List.of(v("amb_ice", 0.17f, 4), v("amb_wind", 0.17f, 3), v("amb_glass", 0.09f, 2))),
			Map.entry("choir", List.of(v("amb_birds", 0.15f, 4, "lit.choir"), v("amb_birds_far", 0.15f, 3, "lit.choir"), v("amb_wind", 0.16f, 3))),
			Map.entry("daybreak", List.of(v("amb_wind", 0.16f, 3), v("amb_glass", 0.09f, 2), v("amb_birds", 0.12f, 3, "morning"))));

	private static final Voice HUSHED = v("amb_wind", 0.09f, 1);

	private final WorldScene world;
	private float next = 3;
	private Voice last;

	Soundscape(WorldScene world) {
		this.world = world;
	}

	/** A new place starts with a moment of quiet. */
	void arrive() {
		next = 2.5f;
		last = null;
	}

	void tick(Level level, boolean quiet, float dt) {
		next -= dt;
		if (next > 0 || quiet) {
			return;
		}
		if (level.hushed()) {
			next = level.rng.range(9f, 16f);
			level.game.audio().play(HUSHED.sound, HUSHED.volume, level.rng.range(0.7f, 0.85f));
			return;
		}
		next = level.rng.range(5f, 11f);
		Voice pick = null;
		int sum = 0;
		for (Voice v : ALL.getOrDefault(level.map.id, List.of())) {
			if (v != last && now(v.when, level)) {
				sum += v.often;
				if (level.rng.nextInt(sum) < v.often) {
					pick = v;
				}
			}
		}
		if (pick == null) {
			// the only one there is may say it again
			pick = last != null && now(last.when, level) ? last : null;
		}
		if (pick != null) {
			level.game.audio().play(pick.sound, pick.volume, level.rng.range(0.92f, 1.09f));
			last = pick;
		}
	}

	private boolean now(String when, Level level) {
		return switch (when) {
			case "" -> true;
			case "day" -> !level.night;
			case "night" -> level.night;
			default -> world.story().allFlags(when);
		};
	}

	/** Which isles have a sound of their own, for the tests. */
	static java.util.Set<String> places() {
		return ALL.keySet();
	}
}
