package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.data.Npcs;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.world.Level;

/** A person (or tree, or moth) you can talk to. */
public final class Npc extends Entity {
	public final Npcs.NpcDef def;
	public int facing;
	public final float homeX;
	public final float homeY;
	public boolean hidden;
	/** "!" when they have story for you, "?" for an open quest, empty for nothing. */
	public String marker = "";
	public String emote = "";
	public float emoteTime;
	private float clock;
	private float wanderClock;
	private float targetX;
	private float targetY;
	private boolean walking;
	private float scriptTargetX = Float.NaN;
	private float scriptTargetY;
	public float talkLock;
	/** Someone this one walks beside, like the sun on the Night Road; null for staying put. */
	public Entity follow;
	/** Sprite name to draw instead of the usual one, for people who change as the story goes. */
	public String look = "";
	/** A light it carries, drawn in dark places: colour and radius, 0 for none. */
	public int glowColor;
	public int glowRadius;

	public Npc(Npcs.NpcDef def, float x, float y, int facing) {
		super(x, y);
		this.def = def;
		this.facing = facing;
		this.homeX = x;
		this.homeY = y;
		this.targetX = x;
		this.targetY = y;
		this.radius = 5;
		this.solid = true;
		this.clock = (x * 0.13f + y * 0.07f) % 3f;
	}

	/** Scripts can walk people around; returns true while still on the way. */
	public void walkTo(float x, float y) {
		scriptTargetX = x;
		scriptTargetY = y;
	}

	public boolean walking() {
		return !Float.isNaN(scriptTargetX);
	}

	public void face(Entity other) {
		facing = Actor.facingOf(other.x - x, other.y - y, facing);
	}

	@Override
	public void tick(Level level, float dt) {
		clock += dt;
		if (emoteTime > 0) {
			emoteTime -= dt;
		}
		if (talkLock > 0) {
			talkLock -= dt;
			walking = false;
			return;
		}
		if (follow != null && Float.isNaN(scriptTargetX)) {
			tagAlong(level, dt);
			return;
		}
		if (!Float.isNaN(scriptTargetX)) {
			float dx = scriptTargetX - x;
			float dy = scriptTargetY - y;
			float d = (float) Math.sqrt(dx * dx + dy * dy);
			if (d < 1.5f) {
				x = scriptTargetX;
				y = scriptTargetY;
				scriptTargetX = Float.NaN;
				walking = false;
			} else {
				float step = Math.min(d, 52 * dt);
				x += dx / d * step;
				y += dy / d * step;
				facing = Actor.facingOf(dx, dy, facing);
				walking = true;
			}
			return;
		}
		if (def.wander()) {
			wanderClock -= dt;
			if (wanderClock <= 0) {
				wanderClock = level.rng.range(2f, 5f);
				targetX = homeX + level.rng.range(-20f, 20f);
				targetY = homeY + level.rng.range(-14f, 14f);
			}
			float dx = targetX - x;
			float dy = targetY - y;
			float d = (float) Math.sqrt(dx * dx + dy * dy);
			if (d > 2) {
				float ox = x;
				float oy = y;
				level.move(this, dx / d * 24 * dt, dy / d * 24 * dt, false);
				walking = Math.abs(x - ox) + Math.abs(y - oy) > 0.01f;
				if (walking) {
					facing = Actor.facingOf(dx, dy, facing);
				} else {
					targetX = x;
					targetY = y;
				}
			} else {
				walking = false;
			}
		}
	}

	/** Drifts along a little behind whoever it follows, and catches up if left far behind. */
	private void tagAlong(Level level, float dt) {
		int f = follow instanceof Actor a ? a.facing : Actor.DOWN;
		float tx = follow.x - Actor.dirX(f) * 16 + (float) Math.sin(clock * 0.9f) * 6;
		float ty = follow.y - Actor.dirY(f) * 10 + 3;
		float dx = tx - x;
		float dy = ty - y;
		float d = (float) Math.sqrt(dx * dx + dy * dy);
		if (d > 150) {
			// the hero went through a door or round a long corner; meet them on the other side
			x = prevX = tx;
			y = prevY = ty;
			level.fx.poof(x, y - 8, 0xFFFFE07A);
			return;
		}
		walking = d > 6;
		if (d > 1) {
			float speed = Math.min(d, (24 + d * 2.2f) * dt);
			x += dx / d * speed;
			y += dy / d * speed;
			facing = Actor.facingOf(dx, dy, facing);
		}
	}

	@Override
	public void renderGround(Canvas g, Level level, float ix, float iy) {
		if (hidden) {
			return;
		}
		Sprite shadow = level.sprite(def.id().equals("grandmother") ? "fx.shadow_l" : "fx.shadow");
		g.sprite(shadow, Math.round(ix) - shadow.w() / 2f, Math.round(iy) - shadow.h() / 2f, 1, 0x55000000);
	}

	@Override
	public void render(Canvas g, Level level, float ix, float iy) {
		if (hidden) {
			return;
		}
		String d = Actor.DIR[facing];
		int frame = walking ? (int) (clock / 0.16f) % 2 : (int) (clock / 0.7f) % 2;
		String base = look.isEmpty() ? def.sprite() : look;
		String name = base + "." + d + frame;
		Sprite s = level.game.atlas().find(name);
		if (s == null) {
			s = level.game.atlas().get(base + ".d" + frame);
		}
		float bob = def.id().equals("pip") ? (float) Math.sin(clock * 5) * 2 - 6
				: def.id().equals("sun") ? (float) Math.sin(clock * 2.4f) * 2 - 4 : 0;
		g.sprite(s, Math.round(ix) - s.ox(), Math.round(iy + bob) - s.oy(), 1, Canvas.WHITE);
		float top = Math.round(iy + bob) - s.oy() - 4;
		if (emoteTime > 0 && !emote.isEmpty()) {
			Sprite e = level.sprite("ui.emote." + emote);
			g.sprite(e, Math.round(ix - e.w() / 2f), top - e.h() - 2, 1, Canvas.WHITE);
		} else if (!marker.isEmpty()) {
			Sprite m = level.sprite(marker.equals("!") ? "ui.marker_story" : "ui.marker_quest");
			float hover = (float) Math.sin(clock * 3.2) * 1.5f;
			g.sprite(m, Math.round(ix - m.w() / 2f), Math.round(top - m.h() + hover), 1, Canvas.WHITE);
		}
	}

	@Override
	public float sortY() {
		return hidden ? -9999 : y;
	}
}
