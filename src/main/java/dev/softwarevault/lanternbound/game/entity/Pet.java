package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.content.Pets;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * The critter that tags along while a SkyBlock pet is out. It walks in the hero's own
 * footsteps, so it never cuts through a wall, plays about when the hero stops, and curls up
 * when they stay put for a while.
 */
public final class Pet extends Entity {
	/** Footsteps remembered, a pair of numbers each, a new one every few pixels. */
	private static final int STEPS = 24;
	private static final float STRIDE = 4;
	/** How many footsteps behind the hero it keeps. */
	private static final int BEHIND = 6;

	public final Pets.Look look;
	private final Hero owner;
	private final float[] trail = new float[STEPS * 2];
	private int written;
	private float lastX;
	private float lastY;
	private float clock;
	private float still;
	private float hop = -1;
	private float nextHop = 3;
	private boolean left;
	private boolean moving;
	/** Seconds left of being pleased about a pat. */
	private float happy;
	/** A basket to go to when nothing is happening, or NaN without one. */
	private float bedX = Float.NaN;
	private float bedY;
	private static final float SLEEPY = 22;
	private static final float SLEEPY_AT_HOME = 7;

	public Pet(Pets.Look look, Hero owner, float x, float y) {
		super(x, y);
		this.look = look;
		this.owner = owner;
		this.radius = 4;
		this.lastX = owner.x;
		this.lastY = owner.y;
	}

	/** Gives it a basket on this map, for when the hero stays put. */
	public void bed(float x, float y) {
		bedX = x;
		bedY = y;
	}

	private boolean asleep() {
		if (Float.isNaN(bedX)) {
			return still > SLEEPY;
		}
		return still > SLEEPY_AT_HOME && distTo(bedX, bedY) < 3;
	}

	/** Whether it is still busy being pleased about the last pat. */
	public boolean pleased() {
		return happy > 0;
	}

	/** Somebody patted it. */
	public void pat(Level level) {
		happy = 1.4f;
		hop = 0;
		still = 0;
		left = owner.x < x;
		for (int i = 0; i < 3; i++) {
			level.fx.heart(x + level.rng.range(-5f, 5f), y - 12 - i * 2);
		}
	}

	@Override
	public void tick(Level level, float dt) {
		clock += dt;
		happy -= dt;
		float d = distTo(owner);
		if (d > 130) {
			// the hero went through a door; it was only a step behind
			float[] p = level.nearestFree(owner.x - 10, owner.y + 4, radius);
			x = prevX = p[0];
			y = prevY = p[1];
			written = 0;
			lastX = owner.x;
			lastY = owner.y;
			level.fx.puff(x, y - 4, 0xFFE8E0FF);
			return;
		}
		if (Math.hypot(owner.x - lastX, owner.y - lastY) >= STRIDE) {
			lastX = owner.x;
			lastY = owner.y;
			int i = written % STEPS * 2;
			trail[i] = lastX;
			trail[i + 1] = lastY;
			written++;
		}
		moving = false;
		if (written >= BEHIND && d > 15) {
			int i = (written - BEHIND) % STEPS * 2;
			float dx = trail[i] - x;
			float dy = trail[i + 1] - y;
			float far = (float) Math.sqrt(dx * dx + dy * dy);
			if (far > 1.5f) {
				float step = Math.min(far, (34 + far * 3.4f) * dt);
				x += dx / far * step;
				y += dy / far * step;
				if (Math.abs(dx) > 0.8f) {
					left = dx < 0;
				}
				moving = true;
			}
		}
		if (moving) {
			still = 0;
			hop = -1;
		} else {
			still += dt;
			if (!Float.isNaN(bedX) && still > SLEEPY_AT_HOME && !asleep() && happy <= 0) {
				toBed(level, dt);
			} else {
				play(level, dt);
			}
		}
		if (hop >= 0) {
			hop += dt * 3.2f;
			z = (float) Math.sin(Math.min(1, hop) * Math.PI) * 6;
			if (hop >= 1) {
				hop = happy > 0 ? 0 : -1;
			}
		} else {
			z = 0;
		}
	}

	/** Off to the basket, round the furniture. The hero's trail is waiting for it afterwards. */
	private void toBed(Level level, float dt) {
		float[] way = distTo(bedX, bedY) < 20 ? new float[] {bedX - x, bedY - y} : level.wayTo(x, y, bedX, bedY, radius);
		float far = (float) Math.sqrt(way[0] * way[0] + way[1] * way[1]);
		if (far > 0.01f) {
			float step = Math.min(far, 46 * dt);
			x += way[0] / far * step;
			y += way[1] / far * step;
			left = way[0] < 0;
		}
		moving = true;
	}

	/** Little things to do while waiting: a hop, a look round, and in the end a nap. */
	private void play(Level level, float dt) {
		if (asleep()) {
			if (level.rng.chance(dt * 0.45)) {
				level.fx.zed(x + (left ? -5 : 5), y - 10);
			}
			return;
		}
		nextHop -= dt;
		if (nextHop <= 0) {
			nextHop = level.rng.range(2.4f, 6f);
			if (level.rng.chance(0.5)) {
				hop = 0;
			} else {
				left = !left;
			}
		}
	}

	private String pose() {
		if (asleep()) {
			return "rest";
		}
		float beat = moving ? 0.13f : look.kind().floats ? 0.22f : 0.55f;
		return (moving ? "go" : "stand") + (int) (clock / beat) % 2;
	}

	@Override
	public void renderGround(Canvas g, Level level, float ix, float iy) {
		Sprite shadow = level.sprite("fx.shadow_s");
		g.sprite(shadow, Math.round(ix) - shadow.w() / 2f, Math.round(iy) - shadow.h() / 2f, 1, 0x50000000);
	}

	@Override
	public void render(Canvas g, Level level, float ix, float iy) {
		paint(g, level.game.atlas(), look, left, pose(), Math.round(ix), Math.round(iy - z - drift()));
	}

	/** Those with wings keep off the ground, except to sleep. */
	private float drift() {
		return look.kind().floats && !asleep() ? 5 + (float) Math.sin(clock * 3.1f) * 1.6f : 0;
	}

	/** Draws a pet anywhere, feet at (sx, sy). */
	public static void paint(Canvas g, dev.softwarevault.lanternbound.game.gfx.Atlas atlas, Pets.Look look, boolean left, String pose, float sx, float sy) {
		String name = look.kind().sprite() + (left ? ".l." : ".r.") + pose;
		g.draw(atlas.get(name), sx, sy, look.tint());
		g.draw(atlas.get(name + ".o"), sx, sy);
	}

	@Override
	public float sortY() {
		// a hair behind the hero when they stand on the same line
		return y - 0.1f;
	}
}
