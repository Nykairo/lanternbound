package dev.softwarevault.lanternbound.game.entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * Everything the bosses leave lying about. Each kind here belongs to exactly one boss's
 * signature move, which is a large part of what makes that boss play unlike the others.
 */
final class Hazards {
	private Hazards() {
	}

	/** A dotted line, the way the game draws threads and warnings. */
	static void dots(Canvas g, float x1, float y1, float x2, float y2, float step, int color) {
		float len = (float) Math.hypot(x2 - x1, y2 - y1);
		int n = Math.max(1, Math.round(len / step));
		float bx = g.snap(x1);
		float by = g.snap(y1);
		for (int i = 0; i <= n; i++) {
			float f = i / (float) n;
			g.rect(bx + Math.round((x2 - x1) * f), by + Math.round((y2 - y1) * f), 1, 1, color);
		}
	}

	static int alpha(int rgb, float a) {
		return (Math.max(0, Math.min(255, Math.round(a * 255))) << 24) | (rgb & 0xFFFFFF);
	}

	/** Distance from a point to a segment, in plain (unsquashed) pixels. */
	static float segDist(float px, float py, float x1, float y1, float x2, float y2) {
		float lx = x2 - x1;
		float ly = y2 - y1;
		float len2 = lx * lx + ly * ly;
		float f = len2 <= 0 ? 0 : Math.max(0, Math.min(1, ((px - x1) * lx + (py - y1) * ly) / len2));
		return (float) Math.hypot(px - (x1 + lx * f), py - (y1 + ly * f));
	}

	// --- Brother Sexton ----------------------------------------------------------------

	/** One stroke of the bell, rolling outward as a ring. It passes over anyone rolling through it. */
	static final class Toll extends Hazard {
		private static final float BAND = 8;
		private final float x;
		private final float y;
		private final float speed;
		private final float reach;
		private final float mult;
		private float r;
		private final List<Hero> passed = new ArrayList<>(2);

		Toll(float x, float y, float speed, float reach, float mult) {
			this.x = x;
			this.y = y;
			this.speed = speed;
			this.reach = reach;
			this.mult = mult;
		}

		@Override
		void tick(Boss boss, Level level, float dt) {
			t += dt;
			r += speed * dt;
			if (r > reach) {
				done = true;
				return;
			}
			for (Entity e : level.entities) {
				if (e instanceof Hero h && !h.down() && !passed.contains(h)) {
					float d = floorDist(h.x - x, h.y - y);
					if (Math.abs(d - r) < BAND / 2 + h.radius * 0.6f) {
						passed.add(h);
						boss.hurtAt(level, h, x, y, mult, 170);
					}
				}
			}
		}

		@Override
		void floor(Canvas g, Level level, float cx, float cy, float alpha) {
			float fade = 1 - r / reach;
			float sx = x - cx;
			float sy = y - cy;
			// a band of sound three pixels thick, with a faint wake behind it
			Boss.ellipse(g, sx, sy, r + 1, alpha(0xFFFAE0, 0.5f + 0.5f * fade));
			Boss.ellipse(g, sx, sy, r, alpha(0xFFE6A0, 0.55f + 0.45f * fade));
			Boss.ellipse(g, sx, sy, Math.max(1, r - 1), alpha(0xF6C860, 0.45f + 0.4f * fade));
			Boss.ellipse(g, sx, sy, Math.max(1, r - 4), alpha(0xB07A30, 0.15f + 0.25f * fade));
		}

		@Override
		Boss.Advice advice(Boss boss, Hero h) {
			if (passed.contains(h)) {
				return null;
			}
			float gap = floorDist(h.x - x, h.y - y) - r;
			if (gap > 0 && gap < speed * 0.14f + 5) {
				// it's about to arrive: roll in through it, toward the bell
				return new Boss.Advice(x - h.x, y - h.y, true, false, Boss.Advice.Focus.ANY);
			}
			return null;
		}
	}

	// --- Hollowbark --------------------------------------------------------------------

	/** Roots tunnelling after a hero, breaking the floor every step. */
	static final class RootLine extends Hazard {
		private float hx;
		private float hy;
		private double heading;
		private int left;
		private float clock;
		private final Hero target;
		private final float size;
		private final float delay;
		private final float mult;

		RootLine(float x, float y, Hero target, float bend, int length, float size, float delay, float mult) {
			this.hx = x;
			this.hy = y;
			this.target = target;
			this.left = length;
			this.size = size;
			this.delay = delay;
			this.mult = mult;
			this.heading = target == null ? Math.PI / 2 : Math.atan2((target.y - y) / 0.75f, target.x - x) + bend;
		}

		@Override
		void tick(Boss boss, Level level, float dt) {
			t += dt;
			clock += dt;
			while (clock >= 0.085f && !done) {
				clock -= 0.085f;
				step(boss, level);
			}
		}

		private void step(Boss boss, Level level) {
			if (target != null && !target.down()) {
				// they steer, but not on a sixpence
				double want = Math.atan2((target.y - hy) / 0.75f, target.x - hx);
				double turn = Math.atan2(Math.sin(want - heading), Math.cos(want - heading));
				heading += Math.max(-0.3, Math.min(0.3, turn));
			}
			float nx = hx + (float) Math.cos(heading) * 13;
			float ny = hy + (float) Math.sin(heading) * 13 * 0.75f;
			if (level.blocked(nx, ny, 2, true) || --left < 0) {
				done = true;
				return;
			}
			hx = nx;
			hy = ny;
			boss.circle(hx, hy, size, delay, mult, 0, "").hold = 0.9f;
			if ((left & 1) == 0) {
				level.fx.dust(hx, hy);
			}
		}
	}

	// --- Matron Vey ---------------------------------------------------------------------

	/** A thread strung across the arena. Walking through it is like walking through honey. */
	static final class Web extends Hazard {
		private final float x1;
		private final float y1;
		private final float x2;
		private final float y2;
		private final float life;

		Web(float x1, float y1, float x2, float y2, float life) {
			this.x1 = x1;
			this.y1 = y1;
			this.x2 = x2;
			this.y2 = y2;
			this.life = life;
		}

		@Override
		void tick(Boss boss, Level level, float dt) {
			t += dt;
			if (t > life) {
				done = true;
				return;
			}
			if (t < 0.25f) {
				return;
			}
			for (Entity e : level.entities) {
				if (e instanceof Hero h && !h.down() && segDist(h.x, h.y - 2, x1, y1, x2, y2) < 3 + h.radius * 0.6f) {
					h.slowed = Math.max(h.slowed, 0.2f);
				}
			}
		}

		@Override
		void floor(Canvas g, Level level, float cx, float cy, float alpha) {
			float grow = Math.min(1, t / 0.25f);
			float a = Math.min(1, (life - t) / 1.2f);
			float mx = (x1 + x2) / 2;
			float my = (y1 + y2) / 2;
			// spun out from the middle, both ways at once
			float ax = mx + (x1 - mx) * grow - cx;
			float ay = my + (y1 - my) * grow - cy;
			float bx = mx + (x2 - mx) * grow - cx;
			float by = my + (y2 - my) * grow - cy;
			dots(g, ax, ay + 1, bx, by + 1, 1.5f, alpha(0x1A1428, 0.35f * a));
			dots(g, ax, ay, bx, by, 1.2f, alpha(0xE8E6F4, 0.85f * a));
			float len = (float) Math.hypot(bx - ax, by - ay);
			for (int k = 1; k * 22 < len; k++) {
				// little knots of silk along it
				float f = k * 22 / len;
				float kx = g.snap(ax) + Math.round((bx - ax) * f);
				float ky = g.snap(ay) + Math.round((by - ay) * f);
				g.rect(kx - 1, ky, 3, 1, alpha(0xFFFFFF, 0.7f * a));
				g.rect(kx, ky - 1, 1, 3, alpha(0xFFFFFF, 0.5f * a));
			}
		}
	}

	// --- Qorrath ------------------------------------------------------------------------

	/** Fire that lands and stays: a warning, a burst, then a pool that burns whoever wades in. */
	static final class Pool extends Hazard {
		private static final float WARN = 0.8f;
		private final float x;
		private final float y;
		private final float r;
		private final float life;
		private final float mult;
		private float burn;
		private boolean lit;

		Pool(float x, float y, float r, float life, float mult) {
			this.x = x;
			this.y = y;
			this.r = r;
			this.life = life;
			this.mult = mult;
		}

		@Override
		void tick(Boss boss, Level level, float dt) {
			t += dt;
			if (t > WARN + life) {
				done = true;
				return;
			}
			if (!lit && t >= WARN) {
				lit = true;
				level.fx.ring(x, y - 2, r, 0xFFFF9040);
				level.fx.sparks(x, y - 4, 8, 0xFFFFC060);
				level.game.audio().play("magma", 0.6f, level.rng.range(0.9f, 1.1f));
				scorch(boss, level, mult * 2f);
				burn = 0.6f;
			} else if (lit) {
				burn -= dt;
				if (burn <= 0) {
					burn = 0.6f;
					scorch(boss, level, mult);
				}
			}
		}

		private void scorch(Boss boss, Level level, float m) {
			for (Entity e : level.entities) {
				if (e instanceof Hero h && !h.down() && floorDist(h.x - x, h.y - y) < r + h.radius * 0.5f) {
					h.grazing = m < mult * 1.5f;
					if (boss.hurtAt(level, h, x, y, m, 60)) {
						h.ignite(Math.max(1, Math.round(boss.attack() * 0.08f)), 2f);
					}
				}
			}
		}

		@Override
		float[] danger(float px, float py, float pad) {
			return floorDist(px - x, py - y) < r + pad ? new float[] {x, y, r} : null;
		}

		@Override
		void floor(Canvas g, Level level, float cx, float cy, float alpha) {
			float sx = x - cx;
			float sy = y - cy;
			if (!lit) {
				float p = t / WARN;
				Boss.disc(g, sx, sy, r, alpha(0xFF4030, 0.16f + 0.24f * p));
				Boss.disc(g, sx, sy, r * p, 0x60FF8060);
				Boss.ellipse(g, sx, sy, r, 0xD0FF7050);
				return;
			}
			float fade = Math.min(1, (WARN + life - t) / 0.8f);
			Boss.disc(g, sx, sy, r, alpha(0x5A1208, 0.9f * fade));
			Boss.disc(g, sx, sy, r - 2, alpha(0xC2361A, 0.9f * fade));
			Boss.disc(g, sx, sy, r * 0.62f, alpha(0xF07A24, 0.85f * fade));
			// bubbles that come up and pop
			for (int i = 0; i < 5; i++) {
				float ph = (level.time * 1.3f + i * 0.37f) % 1;
				double a = i * 2.4 + Math.floor(level.time * 1.3f + i * 0.37f) * 1.7;
				float bx = sx + (float) Math.cos(a) * r * 0.55f;
				float by = sy + (float) Math.sin(a) * r * 0.4f;
				int size = ph < 0.7f ? 1 : 2;
				g.rect(g.snap(bx), g.snap(by - ph * 2), size, size, alpha(0xFFD860, (1 - ph) * fade));
			}
		}

		@Override
		void lit(Canvas g, Level level, float cx, float cy, float alpha) {
			if (lit) {
				Sprite glow = level.sprite(r > 26 ? "fx.glow_l" : "fx.glow_m");
				float fade = Math.min(1, (WARN + life - t) / 0.8f);
				g.sprite(glow, g.snap(x - cx - glow.w() / 2f), g.snap(y - cy - glow.h() / 2f), 1, alpha(0xFF7A2A, 0.35f * fade));
			}
		}
	}

	// --- Winterjaw ----------------------------------------------------------------------

	/** An ice crystal left standing. It nips if you walk into it, and the howl shatters it. */
	static final class Crystal extends Hazard {
		private final float x;
		private final float y;
		private final float mult;
		private final String sprite;
		private float bite;
		private float shatterIn = -1;
		private float blast;
		private float blastMult;
		private int shards;
		private float shardSpeed;

		Crystal(float x, float y, float mult, String sprite) {
			this.x = x;
			this.y = y;
			this.mult = mult;
			this.sprite = sprite;
		}

		boolean shattering() {
			return shatterIn >= 0;
		}

		void shatter(float in, float radius, float m, int count, float speed) {
			shatterIn = in;
			blast = radius;
			blastMult = m;
			shards = count;
			shardSpeed = speed;
		}

		@Override
		void tick(Boss boss, Level level, float dt) {
			t += dt;
			bite -= dt;
			for (Entity e : level.entities) {
				if (e instanceof Hero h && !h.down() && bite <= 0 && floorDist(h.x - x, h.y - y) < 6 + h.radius) {
					bite = 0.7f;
					h.grazing = true;
					boss.hurtAt(level, h, x, y, mult, 140);
				}
			}
			if (shatterIn >= 0) {
				shatterIn -= dt;
				if (shatterIn < 0) {
					done = true;
					level.fx.sparks(x, y - 8, 10, 0xFFE8F4FF);
					level.fx.ring(x, y - 2, blast, 0xFFB8E0FF);
					level.game.audio().play("shatter", 0.5f, level.rng.range(0.9f, 1.15f));
					for (Entity e : level.entities) {
						if (e instanceof Hero h && !h.down() && floorDist(h.x - x, h.y - y) < blast + h.radius * 0.6f) {
							boss.hurtAt(level, h, x, y, blastMult, 180);
						}
					}
					boss.ringFrom(level, x, y, shards, 0, shardSpeed, sprite);
				}
			} else if (t > 26) {
				// left alone long enough, it melts
				done = true;
				level.fx.puff(x, y - 6, 0xFFE8F4FF);
			}
		}

		@Override
		float[] danger(float px, float py, float pad) {
			float d = floorDist(px - x, py - y);
			if (shatterIn >= 0 && d < blast + pad) {
				return new float[] {x, y, blast};
			}
			return d < 8 + pad ? new float[] {x, y, 8} : null;
		}

		@Override
		void floor(Canvas g, Level level, float cx, float cy, float alpha) {
			float sx = x - cx;
			float sy = y - cy;
			if (shatterIn >= 0) {
				float p = 1 - shatterIn / 0.8f;
				Boss.disc(g, sx, sy, blast, alpha(0xFF4030, 0.15f + 0.25f * p));
				Boss.disc(g, sx, sy, blast * Math.max(0, p), 0x60FF8060);
				Boss.ellipse(g, sx, sy, blast, 0xD0FF7050);
			}
			Boss.disc(g, sx, sy, 6, 0x50000000);
			Sprite s = level.sprite("fx.ice_crystal." + ((int) (level.time * 3 + x) & 1));
			float grow = Math.min(1, t / 0.3f);
			int shake = shatterIn >= 0 ? (int) (Math.sin(level.time * 60) * 1.2f) : 0;
			g.sprite(s, g.snap(sx - s.w() / 2f) + shake, g.snap(sy - s.h() * grow) + 1, 1, alpha(0xFFFFFF, grow));
		}
	}

	// --- the Old Hinge ------------------------------------------------------------------

	/** A key stuck in the floor. When it turns, the lock blasts along its row and column. */
	static final class Key extends Hazard {
		private final float x;
		private final float y;
		private final float reach;
		private final float delay;
		private final float mult;
		private final String sprite;
		private boolean turned;

		Key(float x, float y, float reach, float delay, float mult, String sprite) {
			this.x = x;
			this.y = y;
			this.reach = reach;
			this.delay = delay;
			this.mult = mult;
			this.sprite = sprite;
		}

		@Override
		void tick(Boss boss, Level level, float dt) {
			t += dt;
			if (!turned && t >= delay) {
				turned = true;
				int power = Math.max(1, Math.round(boss.attack() * mult * 0.8f));
				for (int k = -Math.round(reach / 10); k <= Math.round(reach / 10); k++) {
					level.add(Projectile.beam(sprite, x + k * 10, y, power, boss.lvl, 0.2f));
				}
				for (int k = -Math.round(reach * 0.75f / 8); k <= Math.round(reach * 0.75f / 8); k++) {
					if (k != 0) {
						level.add(Projectile.beam(sprite, x, y + k * 8, power, boss.lvl, 0.2f));
					}
				}
				level.fx.sparks(x, y - 6, 6, 0xFFFFE07A);
				level.game.audio().play("key_turn", 0.5f, level.rng.range(0.9f, 1.1f));
			}
			if (turned && t > delay + 0.3f) {
				done = true;
			}
		}

		@Override
		float[] danger(float px, float py, float pad) {
			if (turned) {
				return null;
			}
			boolean row = Math.abs(py - y) < 6 + pad && Math.abs(px - x) < reach + pad;
			boolean col = Math.abs(px - x) < 6 + pad && Math.abs(py - y) < reach * 0.75f + pad;
			return row || col ? new float[] {x, y, 6} : null;
		}

		@Override
		void floor(Canvas g, Level level, float cx, float cy, float alpha) {
			float sx = x - cx;
			float sy = y - cy;
			if (!turned) {
				float p = Math.min(1, t / delay);
				int c = alpha(0xFF6050, 0.35f + 0.55f * p);
				dots(g, sx - reach, sy, sx + reach, sy, 3, c);
				dots(g, sx, sy - reach * 0.75f, sx, sy + reach * 0.75f, 3, c);
				g.rect(g.snap(sx) - Math.round(reach * p), g.snap(sy), 2 * Math.round(reach * p), 1, alpha(0xFF6050, 0.25f));
			}
			// the key itself, turning in the last moment before it goes off
			boolean turning = !turned && t > delay - 0.25f;
			Sprite s = level.sprite("fx.floor_key." + (turning || turned ? 1 : 0));
			g.sprite(s, g.snap(sx - s.w() / 2f), g.snap(sy - s.h() + 2), 1, Canvas.WHITE);
		}
	}

	// --- the Ink Wolf -------------------------------------------------------------------

	/** A stroke of ink across the floor that dries into a wall, then fades. */
	static final class Ink extends Hazard {
		private static final float WET = 0.6f;
		private final int[] tiles;
		private final boolean[] stood;
		private final float hold;
		private boolean dry;

		Ink(int[] tiles, float hold) {
			this.tiles = tiles;
			this.stood = new boolean[tiles.length / 2];
			this.hold = hold;
		}

		@Override
		void tick(Boss boss, Level level, float dt) {
			t += dt;
			if (!dry && t >= WET) {
				dry = true;
				for (int i = 0; i < stood.length; i++) {
					int tx = tiles[i * 2];
					int ty = tiles[i * 2 + 1];
					// never wall anyone in where they stand
					if (!occupied(level, tx, ty)) {
						level.ink(tx, ty, hold);
						stood[i] = true;
					}
				}
			}
			if (t > WET + hold + 0.2f) {
				done = true;
			}
		}

		private static boolean occupied(Level level, int tx, int ty) {
			float cx = tx * Level.T + Level.T / 2f;
			float cy = ty * Level.T + Level.T / 2f;
			for (Entity e : level.entities) {
				if (e instanceof Actor a && !a.removed && Math.abs(a.x - cx) < 8 + a.radius && Math.abs(a.y - cy) < 8 + a.radius) {
					return true;
				}
			}
			return false;
		}

		@Override
		void floor(Canvas g, Level level, float cx, float cy, float alpha) {
			for (int i = 0; i < stood.length; i++) {
				float sx = tiles[i * 2] * Level.T - cx;
				float sy = tiles[i * 2 + 1] * Level.T - cy;
				if (!dry) {
					// wet ink spreading out from the line
					float p = t / WET;
					int inset = Math.round(6 * (1 - p));
					g.rect(sx + inset, sy + inset, Level.T - inset * 2, Level.T - inset * 2, alpha(0x14102A, 0.55f + 0.3f * p));
					g.rect(sx + inset + 2, sy + inset + 1, 3, 1, alpha(0x6A6AB0, 0.6f));
					continue;
				}
				if (!stood[i]) {
					continue;
				}
				float a = Math.min(1, (WET + hold - t) / 0.5f);
				if (a <= 0) {
					continue;
				}
				// a block of dried ink: a dark face and a glossy top
				g.rect(sx, sy - 6, Level.T, Level.T + 6, alpha(0x0E0A1E, a));
				g.rect(sx, sy - 6, Level.T, 5, alpha(0x2C2656, a));
				g.rect(sx + 2, sy - 5, 5, 1, alpha(0x8A86D0, 0.8f * a));
				int drip = (tiles[i * 2] * 7 + tiles[i * 2 + 1] * 3) % 9;
				g.rect(sx + 3 + drip, sy + Level.T, 2, 2 + drip % 3, alpha(0x0E0A1E, a));
			}
		}
	}

	// --- the Night-Mare ----------------------------------------------------------------

	/** A herd of dream horses crossing the arena in lanes. Only the empty lanes are safe. */
	static final class Stampede extends Hazard {
		static final int LANE = 32;
		private final boolean[] trample;
		private final int dir;
		private final float speed;
		private final float delay;
		private final float mult;
		private float front = Float.NaN;
		private final List<Hero> struck = new ArrayList<>(2);

		Stampede(boolean[] trample, int dir, float speed, float delay, float mult) {
			this.trample = trample;
			this.dir = dir;
			this.speed = speed;
			this.delay = delay;
			this.mult = mult;
		}

		private boolean wild(float py) {
			int lane = (int) (py / LANE);
			return lane >= 0 && lane < trample.length && trample[lane];
		}

		/** True while the herd still has to pass px. */
		private boolean coming(float px) {
			return Float.isNaN(front) || (dir > 0 ? px > front - 60 : px < front + 60);
		}

		@Override
		void tick(Boss boss, Level level, float dt) {
			t += dt;
			if (t < delay) {
				return;
			}
			if (Float.isNaN(front)) {
				front = dir > 0 ? -20 : level.pw + 20;
				level.game.audio().play("stampede", 0.9f, 1f);
				level.camera.shake(3);
			}
			front += dir * speed * dt;
			for (Entity e : level.entities) {
				if (e instanceof Hero h && !h.down() && !struck.contains(h) && wild(h.y)) {
					boolean under = dir > 0 ? h.x <= front && h.x >= front - 60 : h.x >= front && h.x <= front + 60;
					if (under) {
						struck.add(h);
						boss.hurtAt(level, h, h.x - dir * 12, h.y, mult, 260);
					}
				}
			}
			if ((int) (t * 20) % 2 == 0) {
				for (int lane = 0; lane < trample.length; lane++) {
					if (trample[lane]) {
						level.fx.dust(front - dir * 6, lane * LANE + LANE * 0.7f);
					}
				}
			}
			if (dir > 0 ? front > level.pw + 90 : front < -90) {
				done = true;
			}
		}

		@Override
		float[] danger(float px, float py, float pad) {
			if (!coming(px)) {
				return null;
			}
			for (float y = py - pad; y <= py + pad; y += Math.max(1, pad)) {
				if (wild(y)) {
					int lane = (int) (y / LANE);
					return new float[] {px, lane * LANE + LANE / 2f, LANE / 2f};
				}
			}
			return null;
		}

		@Override
		void floor(Canvas g, Level level, float cx, float cy, float alpha) {
			float warn = Math.min(1, t / delay);
			float pulse = level.calm() ? 0.6f : 0.5f + 0.5f * (float) Math.sin(t * 14);
			for (int lane = 0; lane < trample.length; lane++) {
				if (!trample[lane]) {
					continue;
				}
				float ly = lane * LANE - cy;
				if (Float.isNaN(front)) {
					g.rect(-cx, ly + 2, level.pw, LANE - 4, alpha(0xFF4030, 0.16f + 0.2f * warn * (0.6f + 0.4f * pulse)));
					g.rect(-cx, ly + 1, level.pw, 1, alpha(0xFF7060, 0.5f + 0.4f * warn));
					g.rect(-cx, ly + LANE - 2, level.pw, 1, alpha(0xFF7060, 0.5f + 0.4f * warn));
					// arrows showing which way they'll come
					for (int k = 0; k < level.pw / 48; k++) {
						float ax = k * 48 + 20 - cx + (t * 30 * dir) % 48;
						dots(g, ax, ly + LANE / 2f - 3, ax + 4 * dir, ly + LANE / 2f, 1, alpha(0xFF7060, 0.6f * warn));
						dots(g, ax, ly + LANE / 2f + 3, ax + 4 * dir, ly + LANE / 2f, 1, alpha(0xFF7060, 0.6f * warn));
					}
				}
			}
		}

		@Override
		void lit(Canvas g, Level level, float cx, float cy, float alpha) {
			if (Float.isNaN(front)) {
				return;
			}
			for (int lane = 0; lane < trample.length; lane++) {
				if (!trample[lane]) {
					continue;
				}
				for (int k = 0; k < 3; k++) {
					float hx = front - dir * (k * 20 + (lane * 7) % 11) - cx;
					float hy = lane * LANE + LANE - 6 - cy - (k == 1 ? 6 : 0);
					String name = dir > 0 ? "fx.dream_horse." : "fx.dream_horse_l.";
					Sprite s = level.sprite(name + ((int) (t * 11 + k * 1.7f + lane) & 3));
					g.sprite(s, g.snap(hx - s.w() / 2f), g.snap(hy - s.h()), 1, alpha(0xFFFFFF, 0.85f));
				}
			}
		}
	}

	// --- Lady Talon ---------------------------------------------------------------------

	/** Her eyes, sweeping the dark like a lantern beam. Be found and she comes for you. */
	static final class Gaze extends Hazard {
		private final Boss owl;
		private final float center;
		private final float turn;
		private final float life;
		private final float dive;
		private final float reach;
		private final float mult;
		private static final float HALF = 0.3f;
		private float angle;

		Gaze(Boss owl, float center, float turn, float life, float dive, float reach, float mult) {
			this.owl = owl;
			this.center = center;
			this.turn = turn;
			this.life = life;
			this.dive = dive;
			this.reach = reach;
			this.mult = mult;
			this.angle = center - 1.1f;
		}

		@Override
		void tick(Boss boss, Level level, float dt) {
			t += dt;
			if (t > life || owl.dying()) {
				done = true;
				return;
			}
			level.blackout = Math.max(level.blackout, 0.3f);
			angle = center + (float) Math.sin(t * turn - Math.PI / 2) * 1.1f;
			if (t < 0.6f) {
				return;
			}
			for (Entity e : level.entities) {
				if (e instanceof Hero h && !h.down() && !h.rolling() && inside(h.x, h.y, 0)) {
					done = true;
					owl.pounce(level, h, dive, mult);
					return;
				}
			}
		}

		private boolean inside(float px, float py, float pad) {
			float dx = px - owl.x;
			float dy = py - owl.y;
			float d = floorDist(dx, dy);
			if (d > reach + pad || d < 4) {
				return d < 4;
			}
			double a = Math.atan2(dy / 0.72f, dx);
			double diff = Math.abs(Math.atan2(Math.sin(a - angle), Math.cos(a - angle)));
			return diff < HALF + pad / Math.max(d, 1);
		}

		@Override
		float[] danger(float px, float py, float pad) {
			return t >= 0.3f && inside(px, py, pad) ? new float[] {owl.x, owl.y, reach} : null;
		}

		@Override
		void lit(Canvas g, Level level, float cx, float cy, float alpha) {
			float wake = Math.min(1, t / 0.6f) * Math.min(1, (life - t) / 0.3f);
			float ox = owl.lerpX(alpha) - cx;
			float oy = owl.lerpY(alpha) - cy;
			Boss.wedge(g, ox, oy, reach, angle, HALF, alpha(0xFFF2B0, 0.16f * wake));
			Boss.wedge(g, ox, oy, reach * 0.6f, angle, HALF * 0.6f, alpha(0xFFF6D0, 0.14f * wake));
			// two lamp-bright eyes on the owl
			for (int side = -1; side <= 1; side += 2) {
				float ex = g.snap(ox) + side * 6;
				float ey = g.snap(oy) - 64;
				g.rect(ex - 3, ey - 2, 6, 5, alpha(0xFFE07A, wake));
				g.rect(ex - 2, ey - 3, 4, 7, alpha(0xFFE07A, wake));
				g.rect(ex - 1, ey - 1, 2, 3, alpha(0x1B1426, wake));
			}
		}
	}

	// --- Lot Thirteen -------------------------------------------------------------------

	/** The price tag on whoever was sold. Hit the lot enough times to hand it back, or pay. */
	static final class Sold extends Hazard {
		private final Hero mark;
		private final int need;
		private int hits;
		private final float life;
		private final float mult;
		private final float blast;
		private final String sprite;

		Sold(Hero mark, int hits, float life, float mult, float blast, String sprite) {
			this.mark = mark;
			this.need = hits;
			this.hits = hits;
			this.life = life;
			this.mult = mult;
			this.blast = blast;
			this.sprite = sprite;
		}

		@Override
		void tick(Boss boss, Level level, float dt) {
			t += dt;
			if (mark.down() || mark.removed) {
				done = true;
				return;
			}
			if (t >= life) {
				done = true;
				boss.circle(mark.x, mark.y, blast, 0.45f, mult, 10, sprite);
				level.fx.text(mark.x, mark.y - 36, "Paid in full!", 0xFFFF9A8A, 1.6f);
				level.game.audio().play("gavel", 0.8f, 0.8f);
			}
		}

		@Override
		void bossHit(Boss boss, Level level) {
			if (done || --hits > 0) {
				return;
			}
			done = true;
			level.fx.text(mark.x, mark.y - 36, "No sale!", 0xFFFFE07A, 1.6f);
			level.game.audio().play("coin", 0.8f, 0.8f);
			boss.stagger(level, 1f);
		}

		@Override
		Boss.Advice advice(Boss boss, Hero h) {
			return h == mark ? new Boss.Advice(0, 0, false, false, Boss.Advice.Focus.BOSS) : null;
		}

		@Override
		void lit(Canvas g, Level level, float cx, float cy, float alpha) {
			Font f = level.game.font();
			float hx = g.snap(mark.lerpX(alpha) - cx);
			float hy = g.snap(mark.lerpY(alpha) - cy - 44);
			String n = Integer.toString(hits);
			int w = Math.max(14, f.width(n) + 9);
			float sway = (float) Math.sin(t * 4) * 1.2f;
			float left = g.snap(hx - w / 2f + sway);
			// a parchment tag on a string
			g.rect(hx, hy + 9, 1, 6, 0xFF6A5A48);
			g.rect(left - 1, hy - 1, w + 2, 11, 0xFF3A2A1C);
			g.rect(left, hy, w, 9, 0xFFF0DEB0);
			g.rect(left + 1, hy + 3, 1, 2, 0xFF3A2A1C);
			f.draw(g, n, left + 5, hy + 1, 0xFF8A1C22);
			float frac = Math.max(0, 1 - t / life);
			g.rect(left, hy + 11, Math.round(w * frac), 1, frac < 0.3f && ((int) (t * 8) & 1) == 0 ? 0xFFFF6050 : 0xFFFFE07A);
			if (t < 2f && need == hits) {
				String hint = "Hit it " + need + " times!";
				float a = Math.min(1, (2f - t) * 2);
				f.outline(g, hint, g.snap(hx - f.width(hint) / 2f), hy + 52, alpha(0xFFE6B0, a), alpha(0x1B1426, a));
			}
		}
	}

	// --- the Rim Seraph -----------------------------------------------------------------

	/** A wind across the whole arena that carries everyone along with it. */
	static final class Gale extends Hazard {
		private final float dx;
		private final float dy;
		private final float strength;
		private final float life;

		Gale(float dx, float dy, float strength, float life) {
			float len = Math.max(0.001f, (float) Math.hypot(dx, dy));
			this.dx = dx / len;
			this.dy = dy / len;
			this.strength = strength;
			this.life = life;
		}

		private float power() {
			return Math.min(1, t / 0.4f) * Math.min(1, (life - t) / 0.4f);
		}

		@Override
		void tick(Boss boss, Level level, float dt) {
			t += dt;
			if (t > life) {
				done = true;
				return;
			}
			float k = strength * power() * dt;
			for (Entity e : level.entities) {
				if (e instanceof Hero h && !h.down()) {
					level.move(h, dx * k, dy * k * 0.8f, false);
				}
			}
		}

		@Override
		void lit(Canvas g, Level level, float cx, float cy, float alpha) {
			float p = power();
			int w = g.width();
			int h = g.height();
			for (int i = 0; i < 40; i++) {
				// streaks of wind scattered over the whole screen, all blowing the same way
				float bx = (i * 7919 % 997) / 997f * (w + 40);
				float by = (i * 104729 % 991) / 991f * (h + 40);
				float run = t * 230 + i * 53;
				float px = ((bx + dx * run) % (w + 40) + w + 40) % (w + 40) - 20;
				float py = ((by + dy * run * 0.8f) % (h + 40) + h + 40) % (h + 40) - 20;
				float a = 0.75f * p * (0.6f + 0.4f * (float) Math.sin(i * 1.7f + t * 3));
				// a dark line under a light one, so the wind shows on pale sand and on dark stone alike
				dots(g, px, py + 1, px - dx * 16, py - dy * 16 * 0.8f + 1, 1, alpha(0x2A2050, a * 0.5f));
				dots(g, px, py, px - dx * 16, py - dy * 16 * 0.8f, 1, alpha(0xFFFFFF, a));
			}
		}
	}

	// --- the Wolf at Three --------------------------------------------------------------

	/** Every few steps, the place you just stood remembers you, and bites. */
	static final class Footsteps extends Hazard {
		private final float life;
		private final float mult;
		private final float r;
		private float clock = 0.3f;

		Footsteps(float life, float mult, float r) {
			this.life = life;
			this.mult = mult;
			this.r = r;
		}

		@Override
		void tick(Boss boss, Level level, float dt) {
			t += dt;
			if (t > life || boss.dying()) {
				done = true;
				return;
			}
			clock -= dt;
			if (clock <= 0) {
				clock = 0.3f;
				for (Entity e : level.entities) {
					if (e instanceof Hero h && !h.down()) {
						boss.circle(h.x, h.y, r, 0.85f, mult, 0, "").quiet = true;
					}
				}
			}
		}
	}

	// --- Hoarwing -----------------------------------------------------------------------

	/** A patch of rime. On it you slide, and stopping takes a while. */
	static final class Rime extends Hazard {
		private final float x;
		private final float y;
		private final float r;
		private final float life;

		Rime(float x, float y, float r, float life) {
			this.x = x;
			this.y = y;
			this.r = r;
			this.life = life;
		}

		@Override
		void tick(Boss boss, Level level, float dt) {
			t += dt;
			if (t > life) {
				done = true;
				return;
			}
			if (t < 0.5f) {
				return;
			}
			for (Entity e : level.entities) {
				if (e instanceof Hero h && !h.down() && floorDist(h.x - x, h.y - y) < r) {
					h.slip = Math.max(h.slip, 0.25f);
				}
			}
		}

		@Override
		void floor(Canvas g, Level level, float cx, float cy, float alpha) {
			float grow = Math.min(1, t / 0.5f);
			float fade = Math.min(1, (life - t) / 1f);
			float sx = x - cx;
			float sy = y - cy;
			Boss.disc(g, sx, sy, r * grow, alpha(0xBEE6FF, 0.32f * fade));
			Boss.disc(g, sx, sy, r * grow * 0.7f, alpha(0xE6F6FF, 0.2f * fade));
			Boss.ellipse(g, sx, sy, r * grow, alpha(0xF4FBFF, 0.7f * fade));
			for (int i = 0; i < 7; i++) {
				// glints that come and go
				float tw = (float) Math.sin(level.time * 3 + i * 1.9f);
				if (tw < 0.5f) {
					continue;
				}
				double a = i * 2.3;
				float d = r * grow * (0.25f + 0.1f * i % 0.7f);
				float gx = g.snap(sx) + Math.round(Math.cos(a) * d);
				float gy = g.snap(sy) + Math.round(Math.sin(a) * d * 0.72f);
				g.rect(gx, gy - 1, 1, 3, alpha(0xFFFFFF, fade));
				g.rect(gx - 1, gy, 3, 1, alpha(0xFFFFFF, fade));
			}
		}
	}

	// --- the Hush -----------------------------------------------------------------------

	/** Silence. Every swing, roll or cast while it lasts is heard, and answered. */
	static final class Silence extends Hazard {
		static final float WARN = 0.9f;
		private final Boss hush;
		private final float life;
		private final float mult;
		private final float r;
		private final Map<Hero, Integer> heard = new HashMap<>();

		Silence(Boss hush, float life, float mult, float r) {
			this.hush = hush;
			this.life = life;
			this.mult = mult;
			this.r = r;
		}

		boolean quiet() {
			return t >= WARN - 0.25f && !done;
		}

		private boolean hushed;

		@Override
		void tick(Boss boss, Level level, float dt) {
			t += dt;
			if (t > WARN + life || boss.dying()) {
				done = true;
				if (hushed && !boss.dying()) {
					// the music comes back in when the silence ends
					level.game.music(boss.bd.music());
				}
				return;
			}
			if (!hushed && t >= WARN) {
				hushed = true;
				level.game.music(null);
			}
			for (Entity e : level.entities) {
				if (e instanceof Hero h && !h.down()) {
					Integer was = heard.put(h, h.noise);
					if (t >= WARN && was != null && h.noise > was) {
						boss.circle(h.x, h.y, r, 0.38f, mult, 0, "");
						level.fx.text(h.x, h.y - 32, "!", 0xFFD8D0F0, 0.8f);
					}
				}
			}
		}

		@Override
		Boss.Advice advice(Boss boss, Hero h) {
			return quiet() ? new Boss.Advice(0, 0, false, true, Boss.Advice.Focus.ANY) : null;
		}

		@Override
		void lit(Canvas g, Level level, float cx, float cy, float alpha) {
			Font f = level.game.font();
			float hx = hush.lerpX(alpha) - cx;
			float hy = hush.lerpY(alpha) - cy;
			if (t < WARN) {
				float rise = t / WARN;
				// rings closing in on the Hush, like a breath being drawn
				for (int k = 0; k < 3; k++) {
					float r = 60 * (1 - (rise + k / 3f) % 1) + 6;
					Boss.ellipse(g, hx, hy, r, alpha(0xE8E4F8, 0.25f + 0.45f * (1 - r / 66)));
				}
				f.outline(g, "Shhh...", g.snap(hx - f.width("Shhh...") / 2f), g.snap(hy - 50 - rise * 6),
						alpha(0xF4F0FF, Math.min(1, t * 5)), alpha(0x2A2438, Math.min(1, t * 5)));
				return;
			}
			float fade = Math.min(1, (t - WARN) / 0.3f) * Math.min(1, (WARN + life - t) / 0.3f);
			g.rect(0, 0, g.width(), g.height(), alpha(0xC8C4DC, 0.2f * fade));
			// a darker edge all round, as if the world were holding its breath
			for (int k = 0; k < 6; k++) {
				int a = Math.round(26 * fade * (6 - k) / 6f);
				g.rect(0, k * 3, g.width(), 3, a << 24 | 0x1A1628);
				g.rect(0, g.height() - (k + 1) * 3, g.width(), 3, a << 24 | 0x1A1628);
			}
			String left = "( silence )";
			// below the clock and the best time of a rematch
			f.outline(g, left, Math.round(g.width() / 2f - f.width(left) / 2f), 37, alpha(0xF4F0FF, fade), alpha(0x2A2438, fade));
		}
	}

	// --- the last of the grey -----------------------------------------------------------

	/**
	 * Your name comes apart, and its letters come down all over the grass. Until every one of them has
	 * been picked up again, skills are only something you used to know. Then a whole village shouts it.
	 */
	static final class Forget extends Hazard {
		static final float WARN = 0.8f;
		private final Hero who;
		private final String name;
		private final float life;
		private final float mult;
		private final float blast;
		/** Where in the name each lost letter belongs, what it is and where it came down. */
		private final int[] place;
		private final String[] letter;
		private final float[] lx;
		private final float[] ly;
		private final boolean[] got;
		private int left;

		Forget(Level level, Hero who, int count, float life, float mult, float blast) {
			this.who = who;
			this.life = life;
			this.mult = mult;
			this.blast = blast;
			this.name = who.data.name == null || who.data.name.isBlank() ? "Lamplighter" : who.data.name;
			int[] cps = name.codePoints().toArray();
			int n = 0;
			for (int c : cps) {
				n += Character.isWhitespace(c) ? 0 : 1;
			}
			left = Math.min(count, n);
			place = new int[left];
			letter = new String[left];
			lx = new float[left];
			ly = new float[left];
			got = new boolean[left];
			double turn = level.rng.range(0f, (float) Math.PI * 2);
			int k = 0;
			for (int i = 0; i < cps.length && k < left; i++) {
				if (Character.isWhitespace(cps[i])) {
					continue;
				}
				place[k] = i;
				letter[k] = Character.toString(cps[i]);
				double a = turn + k * 2.4;
				float d = 46 + k * 23 % 50;
				float[] p = level.nearestFree(who.x + (float) Math.cos(a) * d * 1.2f, who.y + (float) Math.sin(a) * d * 0.8f, 6);
				lx[k] = p[0];
				ly[k] = p[1];
				k++;
			}
		}

		/** What is left of the name, with a gap for every letter that is still lying about. */
		private String remains() {
			int[] cps = name.codePoints().toArray();
			for (int i = 0; i < place.length; i++) {
				if (!got[i]) {
					cps[place[i]] = '_';
				}
			}
			return new String(cps, 0, cps.length);
		}

		@Override
		void tick(Boss boss, Level level, float dt) {
			t += dt;
			if (boss.dying() || who.down() || who.removed) {
				done = true;
				return;
			}
			who.forget(remains());
			if (t < WARN) {
				return;
			}
			for (Entity e : level.entities) {
				if (!(e instanceof Hero h) || h.down()) {
					continue;
				}
				for (int i = 0; i < letter.length; i++) {
					if (!got[i] && Math.hypot(h.x - lx[i], (h.y - ly[i]) * 1.2) < 14) {
						got[i] = true;
						left--;
						level.fx.sparks(lx[i], ly[i] - 6, 8, 0xFFFFE07A);
						level.game.audio().play("pickup", 0.7f, 0.85f + 0.09f * (letter.length - left));
					}
				}
			}
			if (left <= 0) {
				done = true;
				who.forget(null);
				who.spark = Math.min(who.stats.maxSpark, who.spark + 25);
				level.fx.text(who.x, who.y - 40, name.toUpperCase(java.util.Locale.ROOT) + "!", 0xFFFFE07A, 1.8f);
				level.fx.ring(who.x, who.y - 6, 58, 0xFFFFE07A);
				level.camera.shake(3);
				level.game.audio().play("name_called", 0.9f, 1f);
				if (level.wash != null) {
					level.wash.wake("called" + Math.round(level.time * 10), who.x, who.y, 58, false);
				}
				boss.stagger(level, 2.4f);
			} else if (t >= WARN + life) {
				done = true;
				who.forget(null);
				boss.circle(who.x, who.y, blast, 0.6f, mult, 12, "b_grey");
				level.fx.text(who.x, who.y - 36, "...who?", 0xFFD6D4DE, 1.6f);
			}
		}

		@Override
		Boss.Advice advice(Boss boss, Hero h) {
			int near = -1;
			double best = Double.MAX_VALUE;
			for (int i = 0; i < letter.length; i++) {
				double d = Math.hypot(h.x - lx[i], h.y - ly[i]);
				if (!got[i] && d < best) {
					best = d;
					near = i;
				}
			}
			return near < 0 ? null : new Boss.Advice(lx[near] - h.x, ly[near] - h.y, false, false, Boss.Advice.Focus.ANY);
		}

		@Override
		void lit(Canvas g, Level level, float cx, float cy, float alpha) {
			Font f = level.game.font();
			float hx = who.lerpX(alpha) - cx;
			float hy = who.lerpY(alpha) - cy;
			float fly = Math.min(1, t / WARN);
			float ease = 1 - (1 - fly) * (1 - fly);
			boolean late = t > WARN + life - 2.6f;
			for (int i = 0; i < letter.length; i++) {
				if (got[i]) {
					continue;
				}
				float tx = lx[i] - cx;
				float ty = ly[i] - cy;
				float px = g.snap(hx + (tx - hx) * ease);
				float py = g.snap(hy - 30 + (ty - 8 - hy + 30) * ease - (float) Math.sin(fly * Math.PI) * 24 + (float) Math.sin(t * 3 + i) * 1.5f);
				if (fly >= 1) {
					Boss.ellipse(g, tx, ty, 10 + (float) Math.sin(t * 5 + i), alpha(0xFFE07A, 0.75f));
				}
				if (late && ((int) (t * 8) & 1) == 0) {
					continue;
				}
				int w = Math.max(6, f.width(letter[i])) + 6;
				g.rect(px - w / 2f - 1, py - 7, w + 2, 15, 0xFF1B1426);
				g.rect(px - w / 2f, py - 6, w, 13, 0xFFFFE9B0);
				g.rect(px - w / 2f, py + 6, w, 1, 0xFFD8A860);
				f.draw(g, letter[i], px - f.width(letter[i]) / 2f, py - 4, 0xFF5A2E10);
			}
			String mask = remains();
			f.outline(g, mask, g.snap(hx - f.width(mask) / 2f), g.snap(hy - 44), 0xFFECEBF2, 0xFF3C3A4C);
			float frac = Math.max(0, 1 - Math.max(0, t - WARN) / life);
			g.rect(g.snap(hx - 16), g.snap(hy - 33), 32, 1, 0xFF3C3A4C);
			g.rect(g.snap(hx - 16), g.snap(hy - 33), Math.round(32 * frac), 1, late ? 0xFFFF6050 : 0xFFFFE07A);
			if (t < 2.6f) {
				String hint = "Pick up your name!";
				float a = Math.min(1, (2.6f - t) * 2);
				f.outline(g, hint, g.snap(hx - f.width(hint) / 2f), g.snap(hy - 58), alpha(0xFFE6B0, a), alpha(0x1B1426, a));
			}
		}
	}

	// --- Nocturne -----------------------------------------------------------------------

	/** The last circle of sunlight, wandering about. Outside it the night bites. */
	static final class Sunspot extends Hazard {
		private float x;
		private float y;
		private float px;
		private float py;
		private float wx;
		private float wy;
		private final float r;
		private final float drift;
		private final float life;
		private final float mult;
		private float bite = 1.2f;

		Sunspot(float x, float y, float r, float drift, float life, float mult) {
			this.x = this.px = this.wx = x;
			this.y = this.py = this.wy = y;
			this.r = r;
			this.drift = drift;
			this.life = life;
			this.mult = mult;
		}

		private boolean outside(float hx, float hy, float pad) {
			return floorDist(hx - x, hy - y) > r - pad;
		}

		@Override
		void tick(Boss boss, Level level, float dt) {
			t += dt;
			px = x;
			py = y;
			if (t > life || boss.dying()) {
				done = true;
				return;
			}
			level.blackout = Math.max(level.blackout, 0.3f);
			float dx = wx - x;
			float dy = wy - y;
			float d = (float) Math.hypot(dx, dy);
			if (d < 4) {
				float[] p = level.nearestFree(level.rng.range(64f, level.pw - 64f), level.rng.range(56f, level.ph - 56f), 6);
				wx = p[0];
				wy = p[1];
			} else if (t > 0.8f) {
				x += dx / d * drift * dt;
				y += dy / d * drift * dt;
			}
			bite -= dt;
			if (bite <= 0) {
				bite = 0.8f;
				for (Entity e : level.entities) {
					if (e instanceof Hero h && !h.down() && outside(h.x, h.y, 0)) {
						h.grazing = true;
						boss.hurtAt(level, h, h.x, h.y - 1, mult, 0);
						level.fx.puff(h.x, h.y - 10, 0xFF2A2848);
					}
				}
			}
		}

		@Override
		float[] danger(float hx, float hy, float pad) {
			return outside(hx, hy, pad) ? new float[] {x, y, r} : null;
		}

		@Override
		Boss.Advice advice(Boss boss, Hero h) {
			if (!outside(h.x, h.y, 5)) {
				return null;
			}
			return new Boss.Advice(x - h.x, y - h.y, false, false, Boss.Advice.Focus.ANY);
		}

		@Override
		void lit(Canvas g, Level level, float cx, float cy, float alpha) {
			float fade = Math.min(1, t / 0.6f) * Math.min(1, (life - t) / 0.5f);
			float sx = px + (x - px) * alpha - cx;
			float sy = py + (y - py) * alpha - cy;
			Sprite glow = level.sprite("fx.glow_l");
			g.sprite(glow, g.snap(sx - glow.w() / 2f), g.snap(sy - glow.h() / 2f), 1, alpha(0xFFD27A, 0.45f * fade));
			Boss.disc(g, sx, sy, r, alpha(0xFFE6A0, 0.16f * fade));
			Boss.ellipse(g, sx, sy, r, alpha(0xFFF2C0, 0.85f * fade));
			Boss.ellipse(g, sx, sy, r + 1, alpha(0xF6B93B, 0.5f * fade));
			Sprite sun = level.sprite("npc.sun4.d" + ((int) (t * 2.5f) & 1));
			float bob = (float) Math.sin(t * 2.2f) * 2;
			g.sprite(sun, g.snap(sx - sun.ox()), g.snap(sy - r * 0.72f - 4 + bob - sun.oy()), 1, alpha(0xFFFFFF, fade));
			if (t < 2.2f) {
				level.game.font().centered(g, "Stay in my light!", sx, g.snap(sy - r * 0.72f - 30 + bob),
						alpha(0xFFF2C0, fade * Math.min(1, (2.2f - t) * 2)));
			}
		}
	}

	// --- the Dawnmaker ------------------------------------------------------------------

	/** A cogwheel let loose: it rolls in a straight line and bounces off the walls. */
	static final class Cog extends Hazard {
		private float x;
		private float y;
		private float px;
		private float py;
		private float vx;
		private float vy;
		private final float life;
		private final float mult;
		private final float r;
		private final Map<Hero, Float> bit = new HashMap<>();

		Cog(float x, float y, float vx, float vy, float life, float mult, float r) {
			this.x = this.px = x;
			this.y = this.py = y;
			this.vx = vx;
			this.vy = vy;
			this.life = life;
			this.mult = mult;
			this.r = r;
		}

		@Override
		void tick(Boss boss, Level level, float dt) {
			t += dt;
			px = x;
			py = y;
			if (t > life || boss.dying()) {
				done = true;
				level.fx.poof(x, y - r, 0xFFB0A090);
				return;
			}
			float nx = x + vx * dt;
			if (level.blocked(nx, y, r * 0.8f, true)) {
				vx = -vx;
				level.game.audio().play("cog", 0.3f, level.rng.range(0.9f, 1.1f));
				level.fx.sparks(x + Math.signum(-vx) * r, y - r, 3, 0xFFFFD27A);
			} else {
				x = nx;
			}
			float ny = y + vy * dt;
			if (level.blocked(x, ny, r * 0.8f, true)) {
				vy = -vy;
				level.game.audio().play("cog", 0.3f, level.rng.range(0.9f, 1.1f));
			} else {
				y = ny;
			}
			if (t < 0.3f) {
				return;
			}
			for (Entity e : level.entities) {
				if (e instanceof Hero h && !h.down() && floorDist(h.x - x, h.y - y) < r + h.radius) {
					Float wait = bit.get(h);
					if (wait == null || wait < t) {
						bit.put(h, t + 0.7f);
						boss.hurtAt(level, h, x, y, mult, 220);
					}
				}
			}
		}

		@Override
		float[] danger(float hx, float hy, float pad) {
			for (float ahead = 0; ahead <= 0.3f; ahead += 0.15f) {
				float ax = x + vx * ahead;
				float ay = y + vy * ahead;
				if (floorDist(hx - ax, hy - ay) < r + pad + 2) {
					return new float[] {ax, ay, r};
				}
			}
			return null;
		}

		@Override
		void floor(Canvas g, Level level, float cx, float cy, float alpha) {
			float sx = px + (x - px) * alpha - cx;
			float sy = py + (y - py) * alpha - cy;
			float a = Math.min(1, t / 0.3f) * Math.min(1, (life - t) / 0.4f);
			Boss.disc(g, sx, sy, r, alpha(0x000000, 0.3f * a));
			Sprite s = level.sprite("fx.cog." + ((int) (t * 14) & 1));
			g.sprite(s, g.snap(sx - s.w() / 2f), g.snap(sy - s.h() + 3), 1, alpha(0xFFFFFF, a));
		}
	}
}
