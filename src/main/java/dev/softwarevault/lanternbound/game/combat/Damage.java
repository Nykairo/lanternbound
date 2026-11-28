package dev.softwarevault.lanternbound.game.combat;

import dev.softwarevault.lanternbound.game.util.Rng;

/** The one damage formula everything uses, so balance lives in one place. */
public final class Damage {
	private Damage() {
	}

	public record Hit(int amount, boolean crit) {
	}

	/**
	 * Defense softens hits on a curve that keeps it meaningful at every level: the same
	 * defense matters less against a stronger attacker.
	 */
	public static Hit roll(float atk, float mult, float def, int attackerLevel, int critPercent, Rng rng) {
		float k = 50 + 5 * attackerLevel;
		float raw = atk * mult * k / (k + Math.max(0, def));
		raw *= rng.range(0.92f, 1.08f);
		boolean crit = rng.nextInt(100) < critPercent;
		if (crit) {
			raw *= 1.6f;
		}
		return new Hit(Math.max(1, Math.round(raw)), crit);
	}

	// enemy numbers by level, before the per-foe multipliers
	public static int enemyHp(int level) {
		return Math.round(30 + 11 * level + 0.12f * level * level);
	}

	public static int enemyAtk(int level) {
		return Math.round(7 + 2.3f * level);
	}

	public static int enemyDef(int level) {
		return Math.round(1 + 0.8f * level);
	}
}
