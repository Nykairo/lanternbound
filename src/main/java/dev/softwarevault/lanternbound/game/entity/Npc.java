package dev.softwarevault.lanternbound.game.entity;

import java.util.List;

import dev.softwarevault.lanternbound.game.data.Npcs;
import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.util.Mth;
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
	/** The '!' is for the main story or a tale of their own, which come before anything else they have to say. */
	public boolean main;
	private String emote = "";
	private float emoteTime;
	/** How long the bubble has been up; it hops into view. */
	private float emoteAge;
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
	/** Something said in passing, floating over the head for a moment. */
	private String said = "";
	private List<String> saidLines;
	private int saidScale = 1;
	private boolean saidBelow;
	private float saidTime;
	private float saidAge;
	private static final int BUBBLE_W = 118;
	/** Somebody a chase is steering: it goes this way this tick, in pixels a second, and thinks of nothing else. */
	private boolean driven;
	private float driveX;
	private float driveY;
	/** What the last thing they said did to them, for a little acting; and since when. */
	private String mood = "";
	private float moodAge;
	/** Above zero while their words are running into the box. */
	private float speaking;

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

	/** Runs this way for one tick, for somebody in a chase or a race; zero for standing still and looking round. */
	public void drive(float vx, float vy) {
		driven = true;
		driveX = vx;
		driveY = vy;
	}

	public void face(Entity other) {
		facing = Actor.facingOf(other.x - x, other.y - y, facing);
	}

	/** How they take what is being said: a hop, a shiver, a sag of the shoulders. */
	public void feel(String how) {
		mood = how;
		moodAge = 0;
	}

	/** Their mouth is going; to be said again every tick. */
	public void speak() {
		speaking = 0.1f;
	}

	/** Whether a feeling is showing over the head. */
	public boolean emoting() {
		return emoteTime > 0;
	}

	/** People made of people move; a tree with a face doesn't hop. */
	private boolean nimble(Sprite s) {
		return s.h() <= 34 && !def.id().equals("grandmother");
	}

	private float actX(Level level) {
		if (level.game.settings().calm) {
			return 0;
		}
		return switch (mood) {
			case "angry" -> moodAge < 0.42f ? (int) (moodAge * 26) % 2 == 0 ? 1 : -1 : 0;
			case "worried" -> moodAge < 0.9f ? (float) Math.sin(moodAge * 14) * 1.2f * (1 - moodAge / 0.9f) : 0;
			default -> 0;
		};
	}

	private float actY() {
		float y = switch (mood) {
			case "surprised" -> moodAge < 0.3f ? (float) -Math.sin(moodAge / 0.3f * Math.PI) * 5 : 0;
			case "happy" -> moodAge < 0.44f ? (float) -Math.abs(Math.sin(moodAge / 0.22f * Math.PI)) * 3 : 0;
			case "sad" -> Math.min(1, moodAge * 2.5f);
			default -> 0;
		};
		return speaking > 0 && moodAge > 0.44f && (int) (clock * 5.5f) % 2 == 0 ? y - 1 : y;
	}

	/** Says something out loud without stopping anyone: a bubble over the head, gone again in a moment. */
	public void say(String text) {
		said = text;
		saidLines = null;
		saidAge = 0;
		// long enough to read it walking past
		saidTime = 2.2f + text.length() * 0.055f;
	}

	public void hush() {
		saidTime = 0;
	}

	/** Whether a bubble is up right now. */
	public boolean saying() {
		return saidTime > 0 && !hidden;
	}

	/** What the bubble says, or "" without one. */
	public String said() {
		return saying() ? said : "";
	}

	@Override
	public void tick(Level level, float dt) {
		clock += dt;
		moodAge += dt;
		speaking -= dt;
		if (emoteTime > 0) {
			emoteTime -= dt;
			emoteAge += dt;
		}
		if (saidTime > 0) {
			saidTime -= dt;
			saidAge += dt;
		}
		if (talkLock > 0) {
			talkLock -= dt;
			walking = false;
			return;
		}
		if (driven) {
			driven = false;
			walking = Math.abs(driveX) + Math.abs(driveY) > 0.5f;
			if (walking) {
				facing = Actor.facingOf(driveX, driveY, facing);
				level.move(this, driveX * dt, driveY * dt, false);
			}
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
		g.sprite(shadow, g.snap(ix) - shadow.w() / 2f, g.snap(iy) - shadow.h() / 2f, 1, def.ghost() ? 0x309FD8FF : 0x55000000);
	}

	/** The picture for this moment: two breaths while standing around, four steps on the way somewhere. */
	private Sprite pose(Atlas atlas) {
		String base = (look.isEmpty() ? def.sprite() : look) + ".";
		String d = Actor.DIR[facing];
		if (walking) {
			// whoever has no legs to speak of just beats faster
			Sprite step = atlas.find(base + d + (2 + (int) (clock / (walking() ? 0.11f : 0.17f)) % 4));
			if (step != null) {
				return step;
			}
		}
		int frame = (int) (clock / (walking ? 0.16f : 0.7f)) % 2;
		Sprite s = atlas.find(base + d + frame);
		return s == null ? atlas.get(base + "d" + frame) : s;
	}

	/** Puts a little speech bubble with a feeling over the head for a while. */
	public void emote(String feeling, float seconds) {
		emote = feeling;
		emoteTime = seconds;
		emoteAge = 0;
	}

	@Override
	public void render(Canvas g, Level level, float ix, float iy) {
		if (hidden) {
			return;
		}
		Sprite s = pose(level.game.atlas());
		float bob = def.id().equals("pip") ? (float) Math.sin(clock * 5) * 2 - 6
				: def.id().equals("sun") ? (float) Math.sin(clock * 2.4f) * 2 - 4 : 0;
		if (!walking && nimble(s)) {
			ix += actX(level);
			bob += actY();
		}
		int tint = Canvas.WHITE;
		if (def.ghost()) {
			// they come and go a little, like somebody breathing
			tint = Math.round(228 + 26 * (float) Math.sin(clock * 1.7f)) << 24 | 0xFFFFFF;
		}
		g.sprite(s, g.snap(ix) - s.ox(), g.snap(iy + bob) - s.oy(), 1, tint);
		if (level.posing) {
			return;
		}
		float top = g.snap(iy + bob) - s.oy() - 4;
		if (emoteTime > 0 && !emote.isEmpty()) {
			Sprite e = level.sprite("ui.emote." + emote);
			float hop = emoteAge < 0.22f ? (float) Math.sin(emoteAge / 0.22 * Math.PI) * 4 : 0;
			int alpha = Math.round(255 * Mth.clamp(Math.min(emoteAge / 0.06f, emoteTime / 0.15f), 0, 1));
			g.sprite(e, g.snap(ix - e.w() / 2f), g.snap(top - e.h() + 2 - hop), 1, alpha << 24 | 0xFFFFFF);
		} else if (!marker.isEmpty()) {
			Sprite m = level.sprite(marker.equals("post") ? "ui.marker_post" : marker.equals("!") ? "ui.marker_story" : "ui.marker_quest");
			float hover = (float) Math.sin(clock * 3.2) * 1.5f;
			g.sprite(m, g.snap(ix - m.w() / 2f), g.snap(top - m.h() + hover), 1, Canvas.WHITE);
		}
	}

	@Override
	public void renderLit(Canvas g, Level level, float camX, float camY, float alpha) {
		if (!saying() || level.posing) {
			return;
		}
		Font f = level.game.font();
		boolean fresh = saidLines == null;
		if (fresh) {
			saidLines = f.wrap(said, BUBBLE_W);
			saidScale = level.game.settings().bigText ? 2 : 1;
		}
		int k = saidScale;
		int w = 0;
		for (String l : saidLines) {
			w = Math.max(w, f.width(l) * k);
		}
		w += 10;
		int h = saidLines.size() * 10 * k + 6;
		float a = Mth.clamp(Math.min(saidAge * 7, saidTime * 4), 0, 1);
		float tip = g.snap(lerpX(alpha) - camX);
		// the bubble keeps inside the window, its tail stays over the speaker
		float x = Math.max(3, Math.min(g.width() - w - 3, tip - w / 2));
		float feet = g.snap(lerpY(alpha) - camY);
		if (fresh) {
			// with the hero right behind the speaker it would hide them, so then it hangs under the feet;
			// settled once per bubble, or it would jump about as the hero walks past
			Hero h2 = level.hero;
			float hx = h2 == null ? -999 : h2.lerpX(alpha) - camX;
			float hy = h2 == null ? -999 : h2.lerpY(alpha) - camY;
			boolean room = feet + 10 + h < g.height() - 30;
			saidBelow = room && (feet - 34 - h < 3 || hx + 9 > x && hx - 9 < x + w && hy > feet - 34 - h && hy - 26 < feet - 31);
		}
		float slide = g.snap((1 - a) * 4);
		float y = saidBelow ? feet + 9 - slide : feet - 34 - h + slide;
		int ink = Mth.withAlpha(0xFF1B1426, a * 0.92f);
		int paper = Mth.withAlpha(0xFFF7F0DE, a * 0.96f);
		g.rect(x + 1, y, w - 2, h, ink);
		g.rect(x, y + 1, w, h - 2, ink);
		g.rect(x + 1, y + 1, w - 2, h - 2, paper);
		tip = Math.max(x + 5, Math.min(x + w - 6, tip));
		// the tail grows out of the edge that is nearer to the speaker
		float edge = saidBelow ? y : y + h - 1;
		int out = saidBelow ? -1 : 1;
		g.rect(tip - 2, edge, 5, 1, paper);
		g.rect(tip - 1, edge + out, 3, 1, paper);
		g.rect(tip, edge + out * 2, 1, 1, paper);
		g.rect(tip - 3, edge, 1, 1, ink);
		g.rect(tip + 3, edge, 1, 1, ink);
		g.rect(tip - 2, edge + out, 1, 1, ink);
		g.rect(tip + 2, edge + out, 1, 1, ink);
		g.rect(tip - 1, edge + out * 2, 1, 1, ink);
		g.rect(tip + 1, edge + out * 2, 1, 1, ink);
		g.rect(tip, edge + out * 3, 1, 1, ink);
		float ly = y + 4;
		for (String l : saidLines) {
			f.rich(g, l, x + 5, ly, k, Mth.withAlpha(0xFF3A2618, a), Integer.MAX_VALUE, 0, false);
			ly += 10 * k;
		}
	}

	@Override
	public float sortY() {
		return hidden ? -9999 : y;
	}
}
