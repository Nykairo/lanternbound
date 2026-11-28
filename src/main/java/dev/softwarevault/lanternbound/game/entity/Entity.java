package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * Anything that lives on a level and gets depth-sorted with the props. Positions are the
 * point where the thing touches the ground, in pixels.
 */
public abstract class Entity {
	public float x;
	public float y;
	public float prevX;
	public float prevY;
	/** Collision radius around the feet. */
	public float radius = 5;
	public boolean solid;
	public boolean removed;
	/** Height above the ground, for hops and arcs (drawn higher, shadow stays put). */
	public float z;

	protected Entity(float x, float y) {
		this.x = this.prevX = x;
		this.y = this.prevY = y;
	}

	/** Called once per fixed tick (1/60 s). */
	public abstract void tick(Level level, float dt);

	/** Draws at an interpolated position; ix, iy already include the camera offset. */
	public abstract void render(Canvas g, Level level, float ix, float iy);

	/** Optional ground layer (shadows, telegraph rings) drawn before anything stands on it. */
	public void renderGround(Canvas g, Level level, float ix, float iy) {
	}

	/** Y used for sorting against props and other entities. */
	public float sortY() {
		return y;
	}

	public void savePrevious() {
		prevX = x;
		prevY = y;
	}

	public float lerpX(float alpha) {
		return prevX + (x - prevX) * alpha;
	}

	public float lerpY(float alpha) {
		return prevY + (y - prevY) * alpha;
	}

	public float distTo(Entity o) {
		float dx = o.x - x;
		float dy = o.y - y;
		return (float) Math.sqrt(dx * dx + dy * dy);
	}

	public float distTo(float px, float py) {
		float dx = px - x;
		float dy = py - y;
		return (float) Math.sqrt(dx * dx + dy * dy);
	}
}
