package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.util.Mth;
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

	/**
	 * Things on the floor that belong to this entity but lie anywhere in the level (a boss's
	 * webs and warnings). Drawn whether or not the entity itself is on screen.
	 */
	public void renderFloor(Canvas g, Level level, float camX, float camY, float alpha) {
	}

	/** Drawn after the darkness, so it stays bright in a black room. */
	public void renderLit(Canvas g, Level level, float camX, float camY, float alpha) {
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

	private String emote = "";
	private float emoteTime;
	/** How long the bubble has been up; it hops once when it is new. */
	private float emoteAge;

	/** Puts a little speech bubble with a feeling over the head for a while. */
	public void emote(String feeling, float seconds) {
		emote = feeling;
		emoteTime = seconds;
		emoteAge = 0;
	}

	public boolean emoting() {
		return emoteTime > 0;
	}

	protected void tickEmote(float dt) {
		if (emoteTime > 0) {
			emoteTime -= dt;
			emoteAge += dt;
		}
	}

	/** Draws the bubble with its foot just over (ix, top), if there is one. */
	protected boolean drawEmote(Canvas g, Level level, float ix, float top) {
		if (emoteTime <= 0 || emote.isEmpty()) {
			return false;
		}
		Sprite e = level.sprite("ui.emote." + emote);
		float hop = emoteAge < 0.22f ? (float) Math.sin(emoteAge / 0.22 * Math.PI) * 4 : 0;
		int alpha = Math.round(255 * Mth.clamp(Math.min(emoteAge / 0.06f, emoteTime / 0.15f), 0, 1));
		g.sprite(e, g.snap(ix - e.w() / 2f), g.snap(top - e.h() + 2 - hop), 1, alpha << 24 | 0xFFFFFF);
		return true;
	}
}
