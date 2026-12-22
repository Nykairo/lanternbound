package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.data.EnemyDef;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * A moonlit copy of a boss. It winds up and charges like the real one, and it hurts like
 * the real one, but one hit pops it and it casts no shadow. That is the tell.
 */
final class Decoy extends Enemy {
	private enum Step {
		AIM, DASH, LINGER, FADE
	}

	private final Boss real;
	private final float speed;
	private Step step = Step.AIM;
	private float t;
	private float dx;
	private float dy = 1;
	private float left = 190;
	private boolean bit;

	Decoy(EnemyDef def, Boss real, float x, float y, float speed) {
		super(def, real.lvl, x, y);
		this.real = real;
		this.speed = speed;
		this.minion = true;
		this.maxHp = 1;
		this.hp = 1;
		this.radius = real.radius;
	}

	@Override
	public boolean telegraphing() {
		return step == Step.AIM;
	}

	@Override
	public float knockbackTaken() {
		return 0;
	}

	private void go(Step s) {
		step = s;
		t = 0;
	}

	@Override
	public void tick(Level level, float dt) {
		tickStatus(level, dt);
		t += dt;
		if (dead()) {
			removed = true;
			return;
		}
		if (real.removed || real.dying()) {
			hurt(level, 1, 0, 0, false);
			return;
		}
		switch (step) {
			case AIM -> {
				Hero h = nearest(level);
				if (h != null && t < 0.45f) {
					float ax = h.x - x;
					float ay = h.y - y;
					float d = Math.max(1, (float) Math.hypot(ax, ay));
					dx = ax / d;
					dy = ay / d;
				}
				if (t > 0.8f) {
					go(Step.DASH);
				}
			}
			case DASH -> {
				float ox = x;
				float oy = y;
				boolean free = level.move(this, dx * speed * dt, dy * speed * dt, false);
				left -= (float) Math.hypot(x - ox, y - oy);
				for (Entity e : level.entities) {
					if (!bit && e instanceof Hero h && !h.down() && distTo(h) < radius + h.radius) {
						bit = true;
						hit(level, h, 1.15f, 200);
					}
				}
				if (!free || left <= 0) {
					go(Step.LINGER);
				}
			}
			case LINGER -> {
				if (t > 2.2f) {
					go(Step.FADE);
				}
			}
			default -> {
				if (t > 0.4f) {
					removed = true;
				}
			}
		}
	}

	private Hero nearest(Level level) {
		Hero best = null;
		float bestD = Float.MAX_VALUE;
		for (Entity e : level.entities) {
			if (e instanceof Hero h && !h.down() && distTo(h) < bestD) {
				bestD = distTo(h);
				best = h;
			}
		}
		return best;
	}

	@Override
	protected void onDeath(Level level) {
		super.onDeath(level);
		level.fx.sparks(x, y - 14, 8, 0xFFDCE6F0);
	}

	@Override
	public void renderGround(Canvas g, Level level, float ix, float iy) {
		// no shadow: moonlight casts none
		if (step == Step.AIM) {
			Sprite dot = level.sprite("fx.warn_dot");
			for (int i = 1; i <= 10; i++) {
				g.sprite(dot, Math.round(ix + dx * i * 17) - 2, Math.round(iy + dy * i * 17) - 2, 1, 0xD0FF6050);
			}
		}
	}

	@Override
	public void render(Canvas g, Level level, float ix, float iy) {
		String frame = switch (step) {
			case AIM -> "wind";
			case DASH -> "act";
			default -> (int) (t * 2.6f) % 2 == 0 ? "idle0" : "idle1";
		};
		String name = "boss." + real.bd.id() + "." + frame;
		Sprite s = level.sprite(name);
		float shimmer = 0.78f + 0.12f * (float) Math.sin(level.time * 9 + x);
		float a = step == Step.FADE ? Math.max(0, 1 - t / 0.4f) : Math.min(1, t / 0.3f + (step == Step.AIM ? 0 : 1));
		int alpha = Math.round(255 * shimmer * a);
		float jitter = step == Step.AIM && !level.calm() ? (float) Math.sin(t * 50) * 0.8f : 0;
		float sx = Math.round(ix + jitter) - s.ox();
		float sy = Math.round(iy) - s.oy();
		g.sprite(s, sx, sy, 1, (alpha << 24) | 0xD8E6FF);
		if (flash > 0 || step == Step.AIM && level.blink(t, 14)) {
			g.sprite(level.sprite(name + ".flash"), sx, sy, 1, level.soften(flash > 0 ? 0xD0FFFFFF : 0x80FF5040));
		}
	}
}
