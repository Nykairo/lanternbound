package dev.softwarevault.lanternbound.game.entity;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.world.Level;

/** Short-lived visuals: sparks, dust, damage numbers, sword swooshes, shock rings. */
public final class Fx {
	private enum Kind {
		PIXEL, SPRITE, TEXT, RING, SWOOSH, FLIGHT
	}

	private static final class P {
		Kind kind;
		float x;
		float y;
		float vx;
		float vy;
		float gravity;
		float life;
		float max;
		int color;
		int size;
		String text;
		Sprite sprite;
		Sprite[] frames;
		float radius;
		boolean lit;
		Entity follow;
		float ox;
		float oy;
		float tx;
		float ty;
		/** How far they still have to move up to make room for newer ones. */
		float push;
		/** What went into the bag, and how many of it so far. */
		String name;
		int count;
	}

	private final Game game;
	private final List<P> live = new ArrayList<>();
	private final List<P> spare = new ArrayList<>();

	public Fx(Game game) {
		this.game = game;
	}

	private P make(Kind kind, float x, float y, float life) {
		P p = spare.isEmpty() ? new P() : spare.remove(spare.size() - 1);
		p.kind = kind;
		p.x = x;
		p.y = y;
		p.vx = p.vy = p.gravity = 0;
		p.life = p.max = life;
		p.color = Canvas.WHITE;
		p.size = 1;
		p.text = null;
		p.sprite = null;
		p.frames = null;
		p.radius = 0;
		// words and numbers are for reading, so the dark never covers them
		p.lit = kind == Kind.TEXT;
		p.follow = null;
		p.push = 0;
		p.name = null;
		p.count = 0;
		live.add(p);
		return p;
	}

	private float rand(float a, float b) {
		return a + (float) Math.random() * (b - a);
	}

	// --- spawners -------------------------------------------------------------------

	public void sparks(float x, float y, int count, int color) {
		for (int i = 0; i < count; i++) {
			P p = make(Kind.PIXEL, x, y, rand(0.18f, 0.35f));
			double a = Math.random() * Math.PI * 2;
			float s = rand(50, 120);
			p.vx = (float) Math.cos(a) * s;
			p.vy = (float) Math.sin(a) * s - 20;
			p.gravity = 160;
			p.color = color;
			p.size = i % 3 == 0 ? 2 : 1;
		}
	}

	public void dust(float x, float y) {
		for (int i = 0; i < 3; i++) {
			P p = make(Kind.PIXEL, x + rand(-3, 3), y - 1, rand(0.25f, 0.45f));
			p.vx = rand(-18, 18);
			p.vy = rand(-16, -4);
			p.color = 0xB0C8B490;
			p.size = 2;
		}
	}

	public void puff(float x, float y, int color) {
		P p = make(Kind.SPRITE, x, y, 0.36f);
		p.frames = frames("fx.puff", 4);
		p.color = color | 0xFF000000;
	}

	public void poof(float x, float y, int color) {
		puff(x, y, color);
		for (int i = 0; i < 8; i++) {
			P p = make(Kind.PIXEL, x, y, rand(0.3f, 0.6f));
			double a = Math.PI * 2 * i / 8;
			p.vx = (float) Math.cos(a) * 60;
			p.vy = (float) Math.sin(a) * 40 - 20;
			p.color = color | 0xFF000000;
			p.size = 2;
		}
	}

	public void ember(float x, float y) {
		P p = make(Kind.PIXEL, x, y, rand(0.4f, 0.8f));
		p.vx = rand(-8, 8);
		p.vy = rand(-30, -14);
		p.color = Math.random() < 0.5 ? 0xFFFFB050 : 0xFFF5862A;
		p.lit = true;
	}

	public void splash(float x, float y, int color) {
		for (int i = 0; i < 10; i++) {
			P p = make(Kind.PIXEL, x, y - 1, rand(0.25f, 0.45f));
			double a = Math.PI + Math.random() * Math.PI;
			float s = rand(30, 80);
			p.vx = (float) Math.cos(a) * s;
			p.vy = (float) Math.sin(a) * s * 0.7f;
			p.gravity = 180;
			p.color = color;
			p.size = 2;
		}
	}

	public void ring(float x, float y, float radius, int color) {
		P p = make(Kind.RING, x, y, 0.32f);
		p.radius = radius;
		p.color = color;
	}

	public void healBurst(float x, float y, int amount) {
		for (int i = 0; i < 6; i++) {
			P p = make(Kind.SPRITE, x + rand(-8, 8), y + rand(-4, 6), rand(0.5f, 0.8f));
			p.sprite = game.atlas().get("fx.plus");
			p.vy = rand(-28, -16);
			p.color = 0xFFB4D86B;
		}
		words(x, y - 12, "+" + amount, Colors.GREEN_LIGHT, 0.9f);
	}

	/** Where a number may stand, in its own widths and heights from the blow, the nearest places first. */
	private static final int[][] ROUND = {{0, 0}, {1, 0}, {-1, 0}, {0, -1}, {1, -1}, {-1, -1}, {2, 0}, {-2, 0}, {0, -2}, {1, -2}, {-1, -2}};
	private int hand = 1;

	public void damageNumber(float x, float y, int amount, boolean crit, boolean onFriend) {
		String text = crit ? amount + "!" : Integer.toString(amount);
		int size = crit ? 2 : 1;
		float w = game.font().width(text) * size + 6;
		float h = 8 * size + 3;
		x += rand(-2, 2);
		// a quick row of hits can still be read: each one looks for a place next to the ones before
		hand = -hand;
		int[] at = ROUND[0];
		float least = Float.MAX_VALUE;
		for (int[] spot : ROUND) {
			float over = crowd(x + spot[0] * hand * w, y + spot[1] * h, w, h);
			if (over < least) {
				least = over;
				at = spot;
			}
			if (over <= 0) {
				break;
			}
		}
		P p = make(Kind.TEXT, x + at[0] * hand * w, y + at[1] * h, crit ? 0.85f : 0.65f);
		p.text = text;
		p.color = onFriend ? 0xFFFF8070 : crit ? Colors.GOLD_LIGHT : Colors.WHITE;
		p.vy = -36;
		p.vx = at[0] * hand * 5;
		p.gravity = 70;
		p.size = size;
	}

	/** How much of a spot is taken by what is written there already. */
	private float crowd(float x, float y, float w, float h) {
		float sum = 0;
		for (P p : live) {
			if (p.kind != Kind.TEXT) {
				continue;
			}
			float half = game.font().width(p.text) * p.size / 2f;
			float wide = Math.min(x + w / 2, p.x + half) - Math.max(x - w / 2, p.x - half);
			float high = Math.min(y + h, p.y + 8 * p.size) - Math.max(y, p.y);
			if (wide > 0 && high > 0) {
				sum += wide * high * Math.min(1, p.life / p.max * 2);
			}
		}
		return sum;
	}

	public void text(float x, float y, String text, int color, float life) {
		words(x, y, text, color, life);
	}

	private P words(float x, float y, String text, int color, float life) {
		P p = make(Kind.TEXT, x, y, life);
		p.text = text;
		p.color = color;
		p.vy = -14;
		lineUp(p);
		return p;
	}

	/** Something that has just gone into the bag. More of the same a moment later only counts up. */
	public void gain(float x, float y, String name, int n, int color, float life) {
		for (P p : live) {
			if (name.equals(p.name) && p.color == color && p.life > p.max * 0.3f && Math.abs(p.x - x) < 48 && Math.abs(p.y - y) < 48) {
				p.count += n;
				p.text = gained(name, p.count);
				p.life = p.max = life;
				return;
			}
		}
		P p = words(x, y, gained(name, n), color, life);
		p.name = name;
		p.count = n;
	}

	private static String gained(String name, int n) {
		if (name.equals("glimmers")) {
			return "+" + n + (n == 1 ? " glimmer" : " glimmers");
		}
		return n > 1 ? "+" + n + " " + name : "+" + name;
	}

	/** Whatever was there first moves up a line, and so does everything above it that would be in the way. */
	private void lineUp(P fresh) {
		float half = game.font().width(fresh.text) / 2f + 2;
		float line = fresh.y;
		List<P> pile = new ArrayList<>();
		for (P p : live) {
			if (p != fresh && p.kind == Kind.TEXT && Math.abs(p.x - fresh.x) < half + game.font().width(p.text) * p.size / 2f && p.y - p.push < line + LINE) {
				pile.add(p);
			}
		}
		pile.sort((a, b) -> Float.compare(b.y - b.push, a.y - a.push));
		for (P p : pile) {
			float at = p.y - p.push;
			float room = line - LINE * p.size;
			if (at > room) {
				at = room;
				p.push = p.y - at;
			}
			line = at;
		}
	}

	private static final int LINE = 10;

	/** The arc of a blade round whoever swings it, dyed by what the blade does. */
	public void swoosh(Hero hero, int facing, int step, int color) {
		P p = make(Kind.SWOOSH, hero.x, hero.y, step == 2 ? 0.2f : 0.16f);
		p.frames = frames("fx.swoosh." + Actor.DIR[facing] + (step == 2 ? "h" : step % 2 == 0 ? "a" : "b"), 4);
		p.follow = hero;
		p.ox = Actor.dirX(facing) * 2;
		p.oy = -7 + Actor.dirY(facing) * 3;
		p.color = 0xFF000000 | color;
	}

	/** A small heart that drifts up, for a pat well given. */
	public void heart(float x, float y) {
		P p = make(Kind.SPRITE, x, y, rand(0.8f, 1.2f));
		p.sprite = game.atlas().get("fx.heart." + (Math.random() < 0.4 ? 1 : 0));
		p.vx = rand(-6, 6);
		p.vy = rand(-20, -13);
	}

	/** A sleeper's Z, wandering off upward. */
	public void zed(float x, float y) {
		P p = make(Kind.SPRITE, x, y, rand(1.5f, 2.1f));
		p.sprite = game.atlas().get("fx.zed." + (int) (Math.random() * 3));
		p.vx = rand(3, 8);
		p.vy = rand(-11, -7);
		p.color = 0xFFE8E0FF;
	}

	/** Gold motes that rain onto the hero when echoes are collected. */
	public void echo(float x, float y) {
		P p = make(Kind.SPRITE, x + rand(-60, 60), y - rand(60, 110), rand(0.7f, 1.1f));
		p.frames = frames("fx.echo", 3);
		p.vx = (x - p.x) * 1.2f;
		p.vy = (y - p.y) * 1.1f;
		p.color = 0xFFFFE07A;
		p.lit = true;
	}

	/** What can be sent across the screen: its sprites, the colour of its light and of its trail. */
	private record Flyer(String left, String right, int glow, int trail) {
	}

	private static final java.util.Map<String, Flyer> FLYERS = flyers(
			"pip", new Flyer("npc.pip.l0", "npc.pip.r0", 0xFFFFD070, 0xFFFFE07A),
			"star", new Flyer("fx.star", "fx.star", 0xFFFFF0B8, 0xFFFFF6D0),
			"light", new Flyer("fx.p_bolt.0", "fx.p_bolt.0", 0xFFFFE8B0, 0xFFFFE8B0),
			"sun", new Flyer("npc.sun.l0", "npc.sun.r0", 0xFFFFD070, 0xFFFFE9A8),
			"moth", new Flyer("fx.nightmoth.l0", "fx.nightmoth.r0", 0xFF8C86B0, 0xFFB8B6C4),
			"owl", new Flyer("fx.huntowl.l0", "fx.huntowl.r0", 0, 0xFF6A6880),
			"fox", new Flyer("fx.huntfox.l0", "fx.huntfox.r0", 0, 0xFF6A5C6A),
			"note", new Flyer("fx.note.0", "fx.note.0", 0xFFC8E8FF, 0xFFE8F4FF),
			"letter", new Flyer("ui.letter", "ui.letter", 0xFFFFE8C0, 0xFFF4EEDC),
			"leaf", new Flyer("fx.leaf", "fx.leaf", 0xFF7CA84A, 0xFFB4D86B));

	private static java.util.Map<String, Flyer> flyers(Object... pairs) {
		java.util.Map<String, Flyer> out = new java.util.HashMap<>();
		for (int i = 0; i < pairs.length; i += 2) {
			out.put((String) pairs[i], (Flyer) pairs[i + 1]);
		}
		return out;
	}

	public static boolean flies(String what) {
		return FLYERS.containsKey(what);
	}

	/** Something small sets out from one spot and lands on another, in a bow, leaving a trail behind it. */
	public void fly(String what, float x0, float y0, float x1, float y1, float seconds) {
		Flyer f = FLYERS.get(what);
		fly(f, x0, y0, x1, y1, seconds, true);
	}

	/** A whole cloud of them, out of one spot and off into the sky in every direction. */
	public void swarm(String what, float x, float y, int count) {
		Flyer f = FLYERS.get(what);
		for (int i = 0; i < count; i++) {
			float side = (i + 0.5f) / count * 2 - 1;
			fly(f, x + rand(-14, 14), y + rand(-10, 6), x + side * 230 + rand(-30, 30), y - rand(150, 260), rand(1.3f, 2.6f), false);
		}
	}

	/** A whole wood going past at once, from one side to the other: owls overhead, foxes underfoot. */
	public void rush(float x, float y) {
		for (int i = 0; i < 16; i++) {
			boolean owl = i % 2 == 0;
			float at = owl ? y - rand(14, 74) : y + rand(-6, 30);
			float late = i * 26 + rand(0, 30);
			P p = fly(FLYERS.get(owl ? "owl" : "fox"), x - 250 - late, at + rand(-20, 20), x + 420, at + rand(-24, 24), 1.5f + late / 560, false);
			p.radius = owl ? rand(-14, 14) : 0;
		}
	}

	private P fly(Flyer f, float x0, float y0, float x1, float y1, float seconds, boolean lands) {
		P p = make(Kind.FLIGHT, x0, y0, seconds);
		p.text = lands ? "" : null;
		p.ox = x0;
		p.oy = y0;
		p.tx = x1;
		p.ty = y1;
		// a long way needs a high bow; something that falls out of the sky comes straight down
		p.radius = y1 - y0 > 120 ? 0 : 12 + Math.min(46, Math.abs(x1 - x0) * 0.22f);
		String name = x1 < x0 ? f.left() : f.right();
		p.sprite = game.atlas().get(name);
		// whatever has wings or legs moves them: the second picture has the same name with a 1 at the end
		Sprite other = name.startsWith("fx.") && (name.endsWith("l0") || name.endsWith("r0")) ? game.atlas().find(name.substring(0, name.length() - 1) + "1") : null;
		p.frames = other == null ? null : new Sprite[] {p.sprite, other};
		p.color = f.glow();
		p.size = f.trail();
		p.lit = true;
		return p;
	}

	private Sprite[] frames(String base, int n) {
		Sprite[] out = new Sprite[n];
		for (int i = 0; i < n; i++) {
			out[i] = game.atlas().get(base + "." + i);
		}
		return out;
	}

	// --- update and draw ------------------------------------------------------------

	public void tick(Level level, float dt) {
		for (int i = live.size() - 1; i >= 0; i--) {
			P p = live.get(i);
			p.life -= dt;
			if (p.kind == Kind.FLIGHT) {
				float t = Math.min(1, 1 - p.life / p.max);
				float e = t * t * (3 - 2 * t);
				float bow = p.radius * 4 * e * (1 - e);
				float nx = p.ox + (p.tx - p.ox) * e;
				float ny = p.oy + (p.ty - p.oy) * e - bow;
				p.vx = (nx - p.x) / dt;
				p.vy = (ny - p.y) / dt;
				P spark = make(Kind.PIXEL, nx + rand(-2, 2), ny + rand(-2, 2), rand(0.25f, 0.6f));
				spark.vy = rand(4, 16);
				spark.color = p.size;
				spark.size = Math.random() < 0.3 ? 2 : 1;
				spark.lit = true;
				if (p.life <= 0 && p.text != null) {
					sparks(p.tx, p.ty, 14, p.size);
					ring(p.tx, p.ty, 34, p.size);
				}
			}
			if (p.life <= 0) {
				live.remove(i);
				spare.add(p);
				continue;
			}
			if (p.push > 0) {
				float step = Math.min(p.push, 200 * dt);
				p.y -= step;
				p.push -= step;
			}
			p.vy += p.gravity * dt;
			p.x += p.vx * dt;
			p.y += p.vy * dt;
		}
	}

	public void clear() {
		spare.addAll(live);
		live.clear();
	}

	public void render(Canvas g, Level level, float camX, float camY, float alpha) {
		for (P p : live) {
			if (!p.lit) {
				draw(g, p, camX, camY, alpha);
			}
		}
	}

	/** Glowing particles drawn above the darkness. */
	public void renderLit(Canvas g, Level level, float camX, float camY, float alpha) {
		for (P p : live) {
			if (p.lit) {
				draw(g, p, camX, camY, alpha);
			}
		}
	}

	private void draw(Canvas g, P p, float camX, float camY, float alpha) {
		float t = 1 - p.life / p.max;
		// where it is between the last tick and this one
		float back = (1 - alpha) * Game.TICK;
		float sx = p.x - p.vx * back - camX;
		float sy = p.y - p.vy * back - camY;
		switch (p.kind) {
			case PIXEL -> {
				int a = (int) (((p.color >>> 24) & 255) * Math.min(1, p.life / p.max * 2));
				g.rect(g.snap(sx), g.snap(sy), p.size, p.size, (a << 24) | (p.color & 0xFFFFFF));
			}
			case SPRITE -> {
				Sprite s = p.frames != null ? p.frames[Math.min(p.frames.length - 1, (int) (t * p.frames.length))] : p.sprite;
				int a = (int) (((p.color >>> 24) & 255) * Math.min(1, p.life / p.max * 2.5f));
				g.sprite(s, g.snap(sx - s.w() / 2f), g.snap(sy - s.h() / 2f), 1, (a << 24) | (p.color & 0xFFFFFF));
			}
			case TEXT -> {
				int a = (int) (255 * Math.min(1, p.life / p.max * 3));
				int w = game.font().width(p.text) * p.size;
				int color = (a << 24) | (p.color & 0xFFFFFF);
				int outline = (a << 24) | (Colors.INK & 0xFFFFFF);
				if (p.size > 1) {
					game.font().big(g, p.text, g.snap(sx - w / 2f), g.snap(sy), p.size, color, outline);
				} else {
					game.font().outline(g, p.text, g.snap(sx - w / 2f), g.snap(sy), color, outline);
				}
			}
			case RING -> {
				float r = p.radius * Mth.easeOutCubic(t);
				int a = (int) (230 * (1 - t));
				int dots = Math.max(12, (int) (r * 0.9f));
				sx = g.snap(sx);
				sy = g.snap(sy);
				for (int i = 0; i < dots; i++) {
					double ang = Math.PI * 2 * i / dots;
					g.rect(sx + Math.round(Math.cos(ang) * r), sy + Math.round(Math.sin(ang) * r * 0.7f), 2, 2, (a << 24) | (p.color & 0xFFFFFF));
				}
			}
			case FLIGHT -> {
				if (p.color != 0) {
					Sprite glow = game.atlas().get("fx.glow_s");
					float beat = 0.75f + 0.25f * (float) Math.sin(p.life * 24);
					g.sprite(glow, g.snap(sx - glow.w() / 2f), g.snap(sy - glow.h() / 2f), 1, Mth.withAlpha(p.color, 0.8f * beat));
				}
				Sprite s = p.frames != null ? p.frames[(int) (p.life * 11) & 1] : p.sprite;
				g.sprite(s, g.snap(sx - s.w() / 2f), g.snap(sy - s.h() / 2f), 1, Canvas.WHITE);
			}
			case SWOOSH -> {
				float fx = p.follow != null ? p.follow.lerpX(alpha) : p.x;
				float fy = p.follow != null ? p.follow.lerpY(alpha) : p.y;
				Sprite s = p.frames[Math.min(p.frames.length - 1, (int) (t * p.frames.length))];
				g.sprite(s, g.snap(fx - camX + p.ox) - s.ox(), g.snap(fy - camY + p.oy) - s.oy(), 1, p.color);
			}
		}
	}
}
