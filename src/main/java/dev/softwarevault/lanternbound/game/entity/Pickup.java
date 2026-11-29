package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.world.Level;

/** Loot on the ground. Pops out, settles, then drifts to the hero when they're close. */
public final class Pickup extends Entity {
	public final String item;
	public final int amount;
	private float vx;
	private float vy;
	private float vz;
	private float age;
	private boolean homing;

	public Pickup(String item, int amount, float x, float y, float vx, float vy) {
		super(x, y);
		this.item = item;
		this.amount = amount;
		this.vx = vx;
		this.vy = vy;
		this.vz = 70;
		this.z = 2;
		this.radius = 3;
	}

	/** Comes to the hero from wherever it is, for the end of a fight. */
	public void home() {
		homing = true;
	}

	@Override
	public void tick(Level level, float dt) {
		age += dt;
		if (z > 0 || vz > 0) {
			vz -= 260 * dt;
			z = Math.max(0, z + vz * dt);
			if (z == 0 && vz < 0) {
				vz = -vz * 0.35f;
				if (vz < 18) {
					vz = 0;
				}
			}
		}
		level.move(this, vx * dt, vy * dt, false);
		vx *= (float) Math.exp(-dt * 4);
		vy *= (float) Math.exp(-dt * 4);
		Hero h = level.hero;
		if (h == null || h.down() || age < 0.35f) {
			return;
		}
		float range = homing ? Float.MAX_VALUE : 26 * (1 + h.stats.magnet);
		float d = distTo(h);
		if (homing) {
			x += (h.x - x) / Math.max(1, d) * Math.min(d / dt, 420) * dt;
			y += (h.y - y) / Math.max(1, d) * Math.min(d / dt, 420) * dt;
		} else if (d < range) {
			float pull = 220 * (1 - d / range) + 60;
			x += (h.x - x) / Math.max(1, d) * pull * dt;
			y += (h.y - y) / Math.max(1, d) * pull * dt;
		}
		if (d < 7) {
			removed = true;
			level.game.collect(this, level);
		}
		if (age > 60) {
			removed = true;
		}
	}

	@Override
	public void renderGround(Canvas g, Level level, float ix, float iy) {
		Sprite shadow = level.sprite("fx.shadow_s");
		g.sprite(shadow, Math.round(ix) - shadow.w() / 2f, Math.round(iy) - shadow.h() / 2f, 1, 0x40000000);
	}

	@Override
	public void render(Canvas g, Level level, float ix, float iy) {
		boolean glimmer = item.equals("glimmers");
		Sprite s = glimmer ? level.sprite("fx.glimmer." + ((int) (age * 8) % 4)) : level.sprite("i." + item);
		float bob = z > 0 ? 0 : (float) Math.sin(age * 4) * 1.2f;
		g.sprite(s, Math.round(ix - s.w() / 2f), Math.round(iy - z - s.h() - 1 + bob), 1, Canvas.WHITE);
	}
}
