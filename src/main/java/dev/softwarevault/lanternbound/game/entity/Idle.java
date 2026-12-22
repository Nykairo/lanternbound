package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * What the hero gets up to when nobody is pressing anything: a yawn, a firefly to chase, then
 * sitting down and nodding off. It is all for show. The hero never really leaves the spot, so
 * nothing on the map is walked into, and the first key wakes them at once.
 */
public final class Idle {
	private static final float YAWN = 9;
	private static final float CHASE = 15;
	private static final float SIT = 25;
	private static final float DOZE = 38;
	/** How far to either side the firefly gets the hero to run. */
	private static final float REACH = 13;

	private float still;
	private Firefly fly;
	private float hop = -1;
	private float zed;

	/** @param free whether the hero could be walking about right now: no talking, menus or fights */
	public void tick(Level level, Hero h, boolean free, float dt) {
		boolean resting = free && !h.busy() && !h.down() && h.walkToX < 0 && h.x == h.prevX && h.y == h.prevY;
		if (!resting) {
			wake(h);
			return;
		}
		float before = still;
		still += dt;
		if (still < YAWN) {
			return;
		}
		if (before < YAWN) {
			level.game.audio().play("yawn", 0.45f, level.rng.range(0.95f, 1.08f));
		}
		if (still < YAWN + 2.6f) {
			float t = still - YAWN;
			h.pose = t < 0.5f || t > 2.1f ? "yawnd0" : "yawnd1";
		} else if (still < CHASE) {
			h.pose = "idled" + (int) (still / 0.55f) % 2;
		} else if (still < SIT) {
			chase(level, h, still - CHASE, dt);
		} else {
			h.poseX = 0;
			h.z = 0;
			if (still < DOZE) {
				h.pose = "sitd" + (int) (still / 0.9f) % 2;
			} else {
				h.pose = "dozed" + (int) (still / 1.3f) % 2;
				zed -= dt;
				if (zed <= 0) {
					zed = 1.5f;
					level.fx.zed(h.x + 6, h.y - 20);
				}
			}
		}
	}

	/** A firefly comes past, and it would be rude not to. */
	private void chase(Level level, Hero h, float t, float dt) {
		float left = SIT - CHASE - t;
		if (fly == null) {
			fly = new Firefly(h.x + 60, h.y - 40);
			level.add(fly);
		}
		boolean room = !level.blocked(h.x - REACH, h.y, 5, false) && !level.blocked(h.x + REACH, h.y, 5, false);
		boolean going = left < 1.8f;
		fly.aim(h.x + (float) Math.sin(t * 1.35f) * 26, h.y - 26 - (float) Math.sin(t * 2.9f) * 5, going);
		float want = going || !room ? 0 : Math.max(-REACH, Math.min(REACH, (fly.x - h.x) * 0.7f));
		float gap = want - h.poseX;
		if (Math.abs(gap) > 1) {
			h.poseX += Math.signum(gap) * Math.min(Math.abs(gap), 34 * dt);
			h.pose = (gap < 0 ? "walkl" : "walkr") + (int) (t / 0.12f) % 4;
		} else {
			// close enough to look at it, or to jump for it
			h.pose = Math.abs(fly.x - h.x - h.poseX) < 7 ? "idleu0" : fly.x < h.x + h.poseX ? "idlel0" : "idler0";
			if (hop < 0 && room && !going && level.rng.chance(dt * 1.5)) {
				hop = 0;
			}
		}
		if (hop >= 0) {
			hop += dt * 2.6f;
			h.z = (float) Math.sin(Math.min(1, hop) * Math.PI) * 9;
			if (hop >= 1) {
				hop = -1;
				h.z = 0;
			}
		}
	}

	private void wake(Hero h) {
		if (still > 0) {
			still = 0;
			hop = -1;
			h.z = 0;
			h.pose = null;
			h.poseX = 0;
		}
		if (fly != null) {
			fly.leave();
			fly = null;
		}
	}

	/** How long the hero has been standing about, in seconds. */
	public float still() {
		return still;
	}

	/** One firefly. It drifts to where it is wanted, and blinks. */
	private static final class Firefly extends Entity {
		private float toX;
		private float toY;
		private float clock;
		private boolean leaving;

		Firefly(float x, float y) {
			super(x, y);
			toX = x;
			toY = y;
		}

		void aim(float ax, float ay, boolean off) {
			toX = ax;
			toY = ay;
			if (off) {
				leave();
			}
		}

		void leave() {
			leaving = true;
		}

		@Override
		public void tick(Level level, float dt) {
			clock += dt;
			if (leaving) {
				x += (40 + clock) * dt;
				y -= 46 * dt;
				if (y < level.camera.y - 20 || x > level.camera.x + level.viewW + 20) {
					removed = true;
				}
				return;
			}
			float k = Math.min(1, dt * 2.2f);
			x += (toX - x) * k + (float) Math.sin(clock * 9) * 6 * dt;
			y += (toY - y) * k + (float) Math.cos(clock * 7) * 6 * dt;
		}

		@Override
		public void render(Canvas g, Level level, float ix, float iy) {
			// drawn with the lights instead, so it glows in the dark
		}

		@Override
		public void renderLit(Canvas g, Level level, float camX, float camY, float alpha) {
			Sprite s = level.sprite("fx.firefly." + (int) (clock * 5) % 2);
			g.draw(s, Math.round(lerpX(alpha) - camX), Math.round(lerpY(alpha) - camY));
		}
	}
}
