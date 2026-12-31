package dev.softwarevault.lanternbound.game.content;

import java.util.List;

/**
 * People who won't stand still. Each of these begins by itself as soon as its flags hold and the
 * hero is there, apart from the races, which somebody has to start ("! race goose").
 *
 * <p>Where they run is written in the maps: a path called {@code goose_a} goes through the places
 * goose_a1, goose_a2 and so on.
 */
public final class Chases {
	public enum Kind {
		/** Runs off when the hero comes near, from one place to the next, until it is cornered in the last one. */
		FLEE,
		/** Wants to be followed: runs ahead, waits, looks back. */
		LEAD,
		/** Runs round and round without looking. Get in the way often enough and they stop. */
		LOOP,
		/** From door to door, and so does the hero. Whoever has done all of them first has won. */
		RACE
	}

	/**
	 * @param who   who runs
	 * @param when  flags that have to hold, empty for a race
	 * @param path  the places it runs through, in order
	 * @param doors for a race: the places the hero has to get to, in any order
	 * @param speed how fast, in pixels a second; for a race, how much longer than the hero it takes, to begin with
	 * @param label what happens once it is caught, has arrived or has been beaten
	 * @param lost  what happens when it wins
	 */
	public record Chase(String id, String region, String who, Kind kind, String when, String path, String doors, float speed, String label, String lost) {
	}

	private static final List<Chase> ALL = List.of(
			new Chase("goose_town", "lanternvale", "goose", Kind.FLEE, "quest.t_goose_1,!goose.caught", "goose_a", "", 150, "goose_1_caught", ""),
			new Chase("goose_race", "lanternvale", "goose", Kind.RACE, "", "goose_b", "goose_door", 1.3f, "goose_3_won", "goose_3_lost"),
			new Chase("goose_seam", "seam", "goose", Kind.LEAD, "quest.t_goose_7,!goose.loop", "goose_c", "", 104, "goose_7_seam", ""),
			new Chase("linnet", "seam", "linnet", Kind.LOOP, "goose.loop,!goose.linnet", "goose_d", "", 158, "goose_7_caught", ""),
			new Chase("goose_final", "lanternvale", "goose", Kind.RACE, "", "goose_b", "goose_door", 1.12f, "goose_8_won", "goose_8_lost"),
			new Chase("goose_again", "lanternvale", "goose", Kind.RACE, "", "goose_b", "goose_door", 1.14f, "goose_again_won", "goose_again_lost"));

	private Chases() {
	}

	public static List<Chase> all() {
		return ALL;
	}

	public static Chase get(String id) {
		for (Chase c : ALL) {
			if (c.id().equals(id)) {
				return c;
			}
		}
		throw new IllegalArgumentException("unknown chase " + id);
	}

	public static boolean exists(String id) {
		return ALL.stream().anyMatch(c -> c.id().equals(id));
	}
}
