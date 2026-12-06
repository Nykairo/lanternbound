package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * Something a boss leaves in its arena, or keeps going while it does other things: a ring
 * of sound, a burning pool, a web, the dark itself. Lives in the boss's list, ticks with it
 * and is drawn wherever it is, whether the boss is on screen or not.
 */
abstract class Hazard {
	/** Seconds since it appeared. */
	float t;
	boolean done;

	abstract void tick(Boss boss, Level level, float dt);

	/** Drawn on the floor, under everything that stands. cx, cy is the camera. */
	void floor(Canvas g, Level level, float cx, float cy, float alpha) {
	}

	/** Drawn over the darkness. */
	void lit(Canvas g, Level level, float cx, float cy, float alpha) {
	}

	/** {x, y, r} of what makes (px, py) unsafe right now, or null. */
	float[] danger(float px, float py, float pad) {
		return null;
	}

	/** What a sensible player would do about it right now, or null for nothing special. */
	Boss.Advice advice(Boss boss, Hero h) {
		return null;
	}

	/** The boss was just hit by someone. */
	void bossHit(Boss boss, Level level) {
	}

	/** Distance on the floor, which is seen at a slant: circles there are wider than tall. */
	static float floorDist(float dx, float dy) {
		float fy = dy / 0.72f;
		return (float) Math.sqrt(dx * dx + fy * fy);
	}
}
