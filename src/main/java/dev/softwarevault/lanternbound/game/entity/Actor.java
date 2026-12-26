package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.world.Level;

/** Something with health that can be hit and knocked around. */
public abstract class Actor extends Entity {
	public static final int DOWN = 0;
	public static final int LEFT = 1;
	public static final int RIGHT = 2;
	public static final int UP = 3;
	static final String[] DIR = {"d", "l", "r", "u"};

	public int hp;
	public int maxHp;
	public int facing = DOWN;
	public float flash;
	public float invulnerable;
	protected float kbX;
	protected float kbY;
	public float burnTime;
	protected float burnTick;
	public int burnDamage;

	protected Actor(float x, float y) {
		super(x, y);
	}

	public boolean dead() {
		return hp <= 0;
	}

	public abstract int defense();

	public abstract int level();

	/** Which side it's on; projectiles and hitboxes only hurt the other side. */
	public abstract boolean friendly();

	/**
	 * Applies damage. Returns false if the hit was ignored (invulnerable or already down).
	 */
	public boolean hurt(Level level, int amount, float knockX, float knockY, boolean crit) {
		if (dead() || invulnerable > 0) {
			return false;
		}
		hp = Math.max(0, hp - amount);
		flash = 0.12f;
		kbX += knockX;
		kbY += knockY;
		level.fx.damageNumber(x, y - chest() - z, amount, crit, friendly());
		onHurt(level, amount, crit);
		if (hp <= 0) {
			onDeath(level);
		}
		return true;
	}

	protected void onHurt(Level level, int amount, boolean crit) {
	}

	protected void onDeath(Level level) {
	}

	/** Knockback decays quickly; walls stop it dead. */
	protected void applyKnockback(Level level, float dt, boolean flying) {
		if (Math.abs(kbX) > 0.5f || Math.abs(kbY) > 0.5f) {
			level.move(this, kbX * dt, kbY * dt, flying);
			float decay = (float) Math.exp(-dt * 12);
			kbX *= decay;
			kbY *= decay;
		} else {
			kbX = kbY = 0;
		}
	}

	/** How high over its feet it gets hit, where the numbers come out. */
	protected float chest() {
		return 18;
	}

	protected void tickStatus(Level level, float dt) {
		if (flash > 0) {
			flash -= dt;
		}
		if (invulnerable > 0) {
			invulnerable -= dt;
		}
		if (burnTime > 0 && !dead()) {
			burnTime -= dt;
			if (level.rng.nextFloat() < 0.4f) {
				level.fx.ember(x + level.rng.range(-radius, radius), y - 4 - radius * 0.5f - z);
			}
			burnTick -= dt;
			if (burnTick <= 0) {
				burnTick = 0.5f;
				hp = Math.max(dead() ? 0 : 1, hp - burnDamage);
				level.fx.damageNumber(x, y - chest(), burnDamage, false, friendly());
				level.fx.ember(x, y - 8);
			}
		}
	}

	public void ignite(int damagePerTick, float seconds) {
		// a hotter fire takes over a cooler one, but only while it burns
		burnDamage = burnTime > 0 ? Math.max(burnDamage, damagePerTick) : damagePerTick;
		burnTime = Math.max(burnTime, seconds);
	}

	/** Facing from a direction vector, preferring the longer axis. */
	public static int facingOf(float dx, float dy, int fallback) {
		if (Math.abs(dx) < 0.01f && Math.abs(dy) < 0.01f) {
			return fallback;
		}
		if (Math.abs(dx) > Math.abs(dy)) {
			return dx < 0 ? LEFT : RIGHT;
		}
		return dy < 0 ? UP : DOWN;
	}

	public static float dirX(int facing) {
		return facing == LEFT ? -1 : facing == RIGHT ? 1 : 0;
	}

	public static float dirY(int facing) {
		return facing == UP ? -1 : facing == DOWN ? 1 : 0;
	}
}
