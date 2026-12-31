package dev.softwarevault.lanternbound.game.data;

import java.util.List;

/**
 * A boss: who it is, how tough, and the moves it uses in each stage of the fight.
 * Stages start when the boss drops below {@link Stage#below()} of its health.
 */
public record BossDef(
		String id, String name, String title, String region, int level,
		float hpMul, float atkMul, float defMul, float radius, float speed, Style style,
		List<Stage> stages, String drop, int exp, int glimmers, String music, char floor, char wall) {

	public enum Style {
		/** walks after the nearest hero */
		CHASE,
		/** drifts around the middle of the arena */
		HOVER,
		/** stays rooted and lets the moves do the work */
		ROOTED,
		/** circles the heroes at a distance */
		ORBIT
	}

	public record Stage(float below, float rest, float speedMul, String shout, List<Move> moves) {
	}

	/** One attack. Fields mean slightly different things per kind; see the factories. */
	public record Move(Kind kind, int count, float speed, float spread, float radius, float time, float mult, String sprite, String extra) {
		public enum Kind {
			// the common stock every boss draws from
			RING, SPIRAL, FAN, SLAM, RAIN, CHARGE, LEAP, SUMMON, TELEPORT, SWEEP, NOVA, WAVE, CURTAIN, DARK,
			// signature moves: each one belongs to a single boss
			TOLL, REAP, ROOTS, WEB, PLATES, DIVE, MAGMA, GUARD, GALE, REWIND, LAMPS, MIRAGE, REFRACT, SHARDS, HOWL,
			KEYS, FEAST, SCRIBBLE, STAMPEDE, GAZE, SOLD, SWALLOW, COGS, FOOTSTEPS, RIME, SILENCE, SUNSPOT, MIDNIGHT, FORGET;

			/** True for the moves that make one boss different from all the others. */
			public boolean signature() {
				return ordinal() >= TOLL.ordinal();
			}
		}

		/** count bullets in a circle */
		public static Move ring(int count, float speed, String sprite) {
			return new Move(Kind.RING, count, speed, 0, 0, 0, 1f, sprite, "");
		}

		/** a ring with a gap of "gap" missing bullets that the hero has to find */
		public static Move wave(int count, int gap, float speed, String sprite) {
			return new Move(Kind.WAVE, count, speed, gap, 0, 0, 1f, sprite, "");
		}

		/** arms of bullets turning for a few seconds */
		public static Move spiral(int arms, float seconds, float turn, float speed, String sprite) {
			return new Move(Kind.SPIRAL, arms, speed, turn, 0, seconds, 0.8f, sprite, "");
		}

		/** volleys of an aimed fan */
		public static Move fan(int count, float spreadDeg, float speed, int volleys, String sprite) {
			return new Move(Kind.FAN, count, speed, spreadDeg, volleys, 0, 1f, sprite, "");
		}

		/** circles that land where the heroes stand, one after another */
		public static Move slam(int count, float radius, float delay) {
			return new Move(Kind.SLAM, count, 0, 0, radius, delay, 1.5f, "", "");
		}

		/** circles scattered around the heroes */
		public static Move rain(int count, float radius, float delay) {
			return new Move(Kind.RAIN, count, 0, 0, radius, delay, 1.2f, "", "");
		}

		/** a straight dash after a line telegraph */
		public static Move charge(float speed, int dashes) {
			return new Move(Kind.CHARGE, dashes, speed, 0, 0, 0, 1.6f, "", "");
		}

		/** jumps onto a hero and sends out a ring when it lands */
		public static Move leap(float radius, int ring, String sprite) {
			return new Move(Kind.LEAP, ring, 150, 0, radius, 0.9f, 1.7f, sprite, "");
		}

		public static Move summon(String enemy, int count) {
			return new Move(Kind.SUMMON, count, 0, 0, 0, 0, 1f, "", enemy);
		}

		public static Move teleport() {
			return new Move(Kind.TELEPORT, 0, 0, 0, 0, 0, 0, "", "");
		}

		/** rotating lines of bullets, like the hands of a clock */
		public static Move sweep(int arms, float seconds, float turn, String sprite) {
			return new Move(Kind.SWEEP, arms, 120, turn, 0, seconds, 0.7f, sprite, "");
		}

		/** a big circle around the boss itself: get out */
		public static Move nova(float radius) {
			return new Move(Kind.NOVA, 0, 0, 0, radius, 1.1f, 2.2f, "", "");
		}

		/** a wall of bullets flying at the heroes side by side, with a gap somewhere to slip through */
		public static Move curtain(int count, int gap, float speed, String sprite) {
			return new Move(Kind.CURTAIN, count, speed, gap, 0, 0, 1f, sprite, "");
		}

		/** the lights go out for a few seconds; only the hero's lantern and glowing things show */
		public static Move dark(float seconds) {
			return new Move(Kind.DARK, 0, 0, 0, 0, seconds, 0, "", "");
		}

		// --- signature moves --------------------------------------------------------

		/** Sexton: the bell rings, and each stroke rolls outward as a ring of sound. Roll through it, or be out of reach. */
		public static Move toll(int strokes, float speed, float reach, float gap) {
			return new Move(Kind.TOLL, strokes, speed, 0, reach, gap, 1.3f, "", "");
		}

		/** Thresher: the blades come round in a wide arc in front of it. Behind it is the safe side. */
		public static Move reap(int swings, float reach, float arcDeg) {
			return new Move(Kind.REAP, swings, 0, arcDeg, reach, 0.75f, 1.6f, "", "");
		}

		/** Hollowbark: roots tunnel after you and burst up in a line. Whoever they catch is held fast. */
		public static Move roots(int lines, int length) {
			return new Move(Kind.ROOTS, lines, 0, length, 10, 0.55f, 1.2f, "", "");
		}

		/** Vey: threads strung across the arena. They don't hurt, but they hold your feet. */
		public static Move web(int strands, float seconds) {
			return new Move(Kind.WEB, strands, 0, 0, 0, seconds, 0, "", "");
		}

		/** Cold Forge: every other floor plate glows white, then the rest. Stand on a cold one. */
		public static Move plates(int waves, float delay) {
			return new Move(Kind.PLATES, waves, 0, 0, 0, delay, 1.4f, "", "");
		}

		/** Drowned Bell: sinks into the mire, follows you under the water and comes up beneath you. */
		public static Move dive(int surfacings, float speed, float radius, String sprite) {
			return new Move(Kind.DIVE, surfacings, speed, 0, radius, 1.6f, 1.6f, sprite, "");
		}

		/** Qorrath: pools of fire that keep burning after they land. */
		public static Move magma(int pools, float radius, float seconds) {
			return new Move(Kind.MAGMA, pools, 0, 0, radius, seconds, 0.5f, "", "");
		}

		/** Warden: shield up. Blows from the front are turned and answered; blows from behind break it. */
		public static Move guard(float seconds, String sprite) {
			return new Move(Kind.GUARD, 3, 110, 30, 0, seconds, 1f, sprite, "");
		}

		/** Seraph: a wind across the whole arena that carries you, and its stars, with it. */
		public static Move gale(float seconds, float strength, int stars, String sprite) {
			return new Move(Kind.GALE, stars, strength, 0, 0, seconds, 1f, sprite, "");
		}

		/** Unwound: a ring of shots with a gap, then time runs backwards and every shot comes home. */
		public static Move rewind(int count, int gap, float speed, float after, String sprite) {
			return new Move(Kind.REWIND, count, speed, gap, 0, after, 1f, sprite, "");
		}

		/** Vigil: lamps lit around the arena. While one still burns, he can hardly be hurt. */
		public static Move lamps(int count, String sprite) {
			return new Move(Kind.LAMPS, count, 56, 0, 0, 4f, 1f, sprite, "vigil_lamp");
		}

		/** Moonhart: false stags in the moonlight, and all of them charge. Only the real one has a shadow. */
		public static Move mirage(int fakes, float speed) {
			return new Move(Kind.MIRAGE, fakes, speed, 0, 0, 0, 1.6f, "", "");
		}

		/** Prism Heart: big shards that break into three, and (generations 2) those into three again. */
		public static Move refract(int count, float spreadDeg, float speed, float splitAfter, int generations, String sprite, String pieces) {
			return new Move(Kind.REFRACT, count, speed, spreadDeg, generations, splitAfter, 1f, sprite, pieces);
		}

		/** Winterjaw: ice crystals left standing about the arena. They bite if you walk into them. */
		public static Move shards(int count, String sprite) {
			return new Move(Kind.SHARDS, count, 0, 0, 0, 0, 0.8f, sprite, "");
		}

		/** Winterjaw: the howl that shatters every crystal still standing. */
		public static Move howl(float radius, String sprite) {
			return new Move(Kind.HOWL, 6, 80, 0, radius, 0.8f, 1.4f, sprite, "");
		}

		/** Old Hinge: keys stuck in the floor turn in their locks and blast along the row and the column. */
		public static Move keys(int count, float reach, float delay, String sprite) {
			return new Move(Kind.KEYS, count, 0, 0, reach, delay, 1.3f, sprite, "");
		}

		/** Gobbler: rings the dinner bell. Whatever reaches it gets eaten and makes it stronger. */
		public static Move feast(int count, String morsel) {
			return new Move(Kind.FEAST, count, 0, 0, 0, 0, 0, "", morsel);
		}

		/** Ink Wolf: draws walls of ink across the arena that stand for a while. */
		public static Move scribble(int strokes, float seconds) {
			return new Move(Kind.SCRIBBLE, strokes, 0, 0, 0, seconds, 0, "", "");
		}

		/** Night-Mare: the herd crosses the arena in lanes. Find an empty lane before it arrives. */
		public static Move stampede(int gaps, float speed, float delay) {
			return new Move(Kind.STAMPEDE, 0, speed, gaps, 0, delay, 1.7f, "", "");
		}

		/** Lady Talon: the lights go and her eyes sweep the dark. Whoever they find, she dives at. */
		public static Move gaze(float seconds, float turn, float diveSpeed) {
			return new Move(Kind.GAZE, 1, diveSpeed, turn, 200, seconds, 1.8f, "", "");
		}

		/** Lot Thirteen: sells itself to you. Hit it enough times before the tag runs out, or pay for it. */
		public static Move sold(int hits, float seconds, String sprite) {
			return new Move(Kind.SOLD, hits, 0, 0, 24, seconds, 2.2f, sprite, "");
		}

		/** The Gulp: breathes in. Whatever is pulled into the mouth gets chewed and spat out. */
		public static Move swallow(float seconds, float pull) {
			return new Move(Kind.SWALLOW, 0, pull, 0, 0, seconds, 1.7f, "", "");
		}

		/** Dawnmaker: cogwheels that roll across the floor and bounce off the walls. */
		public static Move cogs(int count, float speed, float seconds) {
			return new Move(Kind.COGS, count, speed, 0, 9, seconds, 1.3f, "", "");
		}

		/** Wolf at Three: wherever you have just been comes back to bite. Keep going, and don't turn back. */
		public static Move footsteps(float seconds) {
			return new Move(Kind.FOOTSTEPS, 0, 0, 0, 12, seconds, 1.1f, "", "");
		}

		/** Hoarwing: patches of rime. On them you slide, and stopping takes a while. */
		public static Move rime(int count, float radius, float seconds) {
			return new Move(Kind.RIME, count, 0, 0, radius, seconds, 0, "", "");
		}

		/** The Hush: silence. Swing, roll or cast while it lasts and it hears you. */
		public static Move silence(float seconds) {
			return new Move(Kind.SILENCE, 0, 0, 0, 16, seconds, 1.5f, "", "");
		}

		/** Nocturne: the dark eats everything but one wandering circle of sunlight. */
		public static Move sunspot(float seconds, float radius, float drift) {
			return new Move(Kind.SUNSPOT, 0, drift, 0, radius, seconds, 0.45f, "", "");
		}

		/** The last of the grey: your own name falls apart. Pick up this many of its letters before they fade. */
		public static Move forget(int letters, float seconds) {
			return new Move(Kind.FORGET, letters, 0, 0, 34, seconds, 1.5f, "b_grey", "");
		}

		/** Nocturne: twelve strokes round a clock face, one after another, then the middle. */
		public static Move midnight(float radius) {
			return new Move(Kind.MIDNIGHT, 12, 0, 0, radius, 0.7f, 1.4f, "", "");
		}
	}
}
