package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.data.EnemyDef;
import dev.softwarevault.lanternbound.game.data.EnemyDef.Ai;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * A moth that has eaten glimmers all its life. It wants to be left alone, it loses some of them every
 * time it is hit, and after a while it has had enough and goes.
 */
public final class Glimmermoth extends Enemy {
	private static final EnemyDef DEF = new EnemyDef("glimmermoth", "Glimmermoth", Ai.FLYER, 1, 0, 0, 74, 6, true, "", 0, "", 0, false, 0xFFFFD86A);
	private static final int HITS = 5;
	private static final float STAY = 16;

	/** What one hit is worth. */
	private final int purse;
	private float age;
	private float wing;
	private float vx;
	private float vy;
	private boolean caught;

	public Glimmermoth(int level, float x, float y) {
		super(DEF, level, x, y);
		this.purse = Math.max(3, Math.round(3 + level * 1.1f));
		this.hp = this.maxHp = HITS;
		this.guest = true;
		this.z = 10;
	}

	public boolean caught() {
		return caught;
	}

	/** Every hit counts the same, whoever strikes it and with what. */
	@Override
	public boolean hurt(Level level, int amount, float knockX, float knockY, boolean crit) {
		if (dead() || invulnerable > 0 || age < 0.4f || leaving()) {
			return false;
		}
		hp--;
		flash = 0.12f;
		invulnerable = 0.3f;
		kbX += knockX;
		kbY += knockY;
		level.fx.sparks(x, y - z - 6, 9, 0xFFFFE07A);
		level.game.audio().play("coin", 0.5f, 1f + 0.12f * (HITS - hp));
		spill(level, 2, purse);
		if (hp <= 0) {
			caught = true;
			spill(level, 6, purse * 3);
			level.fx.poof(x, y - z, 0xFFFFE07A);
			level.fx.ring(x, y - 6, 34, 0xFFFFE07A);
			level.game.audio().play("lucky", 0.6f, 1f);
			removed = true;
		}
		return true;
	}

	private void spill(Level level, int coins, int worth) {
		for (int i = 0; i < coins; i++) {
			int part = worth / coins + (i < worth % coins ? 1 : 0);
			if (part > 0) {
				level.add(new Pickup("glimmers", part, x, y, level.rng.range(-60f, 60f), level.rng.range(-45f, 45f)));
			}
		}
	}

	private boolean leaving() {
		return age > STAY;
	}

	/** Has seen enough of this place. */
	public void leave() {
		age = Math.max(age, STAY + 0.01f);
	}

	@Override
	public boolean telegraphing() {
		return false;
	}

	@Override
	public void stun(float seconds) {
		// nobody has ever managed to startle one
	}

	@Override
	public void distract(float atX, float atY, float seconds) {
	}

	@Override
	public void tick(Level level, float dt) {
		age += dt;
		wing += dt;
		flash -= dt;
		invulnerable -= dt;
		if (leaving()) {
			z += (20 + (age - STAY) * 60) * dt;
			if (age > STAY + 1.6f) {
				removed = true;
			}
			return;
		}
		Hero h = level.hero;
		// away from whoever comes close, not into a corner, and never quite straight
		float ax = (float) Math.sin(wing * 1.9f + orbit) * 0.8f;
		float ay = (float) Math.cos(wing * 2.7f + orbit) * 0.7f;
		float d = Math.max(1, distTo(h));
		if (d < 84) {
			float push = (84 - d) / 84 * 2.6f;
			ax += (x - h.x) / d * push;
			ay += (y - h.y) / d * push;
		}
		float cx = level.pw / 2f - x;
		float cy = level.ph / 2f - y;
		float out = (float) Math.hypot(cx / (level.pw * 0.32f), cy / (level.ph * 0.3f));
		if (out > 0.7f) {
			float home = (out - 0.7f) * 4;
			float c = Math.max(1, (float) Math.hypot(cx, cy));
			ax += cx / c * home;
			ay += cy / c * home;
		}
		float a = Math.max(1, (float) Math.hypot(ax, ay));
		float ease = Math.min(1, dt * 5);
		vx += (ax / a * def.speed() - vx) * ease;
		vy += (ay / a * def.speed() - vy) * ease;
		if (!level.move(this, vx * dt, vy * dt, true)) {
			vx = -vx * 0.4f;
			vy = -vy * 0.4f;
		}
		applyKnockback(level, dt, true);
		facing = vx < 0 ? LEFT : RIGHT;
		z = 10 + (float) Math.sin(wing * 5) * 3;
		if (level.rng.nextFloat() < dt * 9) {
			level.fx.sparks(x + level.rng.range(-4f, 4f), y - z, 1, 0xFFFFF0B0);
		}
	}

	@Override
	public void render(Canvas g, Level level, float ix, float iy) {
		var s = level.sprite("e.glimmermoth." + (facing == LEFT ? "l" : "r") + "." + (int) (wing * 9) % 2);
		float fade = leaving() ? Math.max(0, 1 - (age - STAY) / 1.5f) : Math.min(1, age * 3);
		float sx = g.snap(ix) - s.ox();
		float sy = g.snap(iy - z) - s.oy();
		g.sprite(s, sx, sy, 1, Math.round(255 * fade) << 24 | 0xFFFFFF);
		if (flash > 0) {
			g.sprite(level.sprite("e.glimmermoth." + (facing == LEFT ? "l" : "r") + "." + (int) (wing * 9) % 2 + ".flash"), sx, sy, 1, level.soften(0xE0FFFFFF));
		}
	}
}
