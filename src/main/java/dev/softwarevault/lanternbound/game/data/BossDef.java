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
			RING, SPIRAL, FAN, SLAM, RAIN, CHARGE, LEAP, SUMMON, TELEPORT, SWEEP, NOVA, WAVE, CURTAIN, DARK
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
	}
}
