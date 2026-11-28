package dev.softwarevault.lanternbound.game.data;

/** A kind of foe. Real numbers come from the level it spawns at times these multipliers. */
public record EnemyDef(
		String id, String name, Ai ai,
		float hpMul, float atkMul, float defMul,
		float speed, float radius, boolean flying,
		String projectile, float projSpeed,
		String drop, float dropChance,
		boolean elite, int glow) {

	public enum Ai {
		/** floats toward you, hurts on touch */
		WISP,
		/** walks up, winds up, lunges */
		SHAMBLER,
		/** small, fast, comes in packs */
		SWARM,
		/** circles, then dives */
		FLYER,
		/** hops in arcs, splashes on landing */
		HOPPER,
		/** keeps its distance and fires */
		SHOOTER,
		/** stares you down, then charges in a line */
		CHARGER,
		/** slow, big telegraphed slam */
		TANK,
		/** vanishes and reappears beside you */
		BLINKER,
		/** stays back and calls helpers */
		SUMMONER
	}

	public String sprite() {
		return "e." + id;
	}
}
