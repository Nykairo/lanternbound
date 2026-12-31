package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.content.Wildlife;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.world.Level;
import dev.softwarevault.lanternbound.game.world.Terrain;

/**
 * A hen, a frog, a fox kit. It sits about, pecks at things and wanders a few steps, and when somebody comes
 * too close it is off: into the air, into the water, down a hole. After a while it is back. It is in nobody's way.
 */
public final class Animal extends Entity {
	private enum Mood {
		STILL, WANDER, AWAY, GONE
	}

	public final Wildlife.Kind kind;
	/** What keeps a whole flock from crying out at the same moment. */
	private final Wildlife.Peace peace;
	private float homeX;
	private float homeY;
	private Mood mood = Mood.STILL;
	private float clock;
	/** Until the next thing it thinks of. */
	private float next;
	private boolean second;
	private boolean left;
	private float toX;
	private float toY;
	private float vx;
	private float vy;
	private float away;
	private float stuck;
	/** Fades in when it comes back, so nothing ever pops up out of thin air. */
	private float here;
	private float company;

	public Animal(Wildlife.Kind kind, Wildlife.Peace peace, float x, float y, float seed) {
		super(x, y);
		this.kind = kind;
		this.peace = peace;
		homeX = x;
		homeY = y;
		radius = 3;
		clock = seed * 10;
		next = seed * 3;
		left = seed < 0.5f;
	}

	public boolean gone() {
		return mood == Mood.GONE;
	}

	/** On its way out right now. */
	public boolean fleeing() {
		return mood == Mood.AWAY;
	}

	/** Whether somebody stands too close to where it lives for it to come home. */
	public boolean watched(Hero h) {
		return h != null && h.distTo(homeX, homeY) <= Math.max(150, kind.shy() * 3);
	}

	/** Off it goes, away from (fx, fy). */
	public void startle(Level level, float fx, float fy) {
		if (mood == Mood.AWAY || mood == Mood.GONE) {
			return;
		}
		mood = Mood.AWAY;
		away = 0;
		stuck = 0;
		double a = Math.atan2(y - fy, x - fx) + level.rng.range(-0.5f, 0.5f);
		vx = (float) Math.cos(a) * kind.run();
		vy = (float) Math.sin(a) * kind.run() * 0.75f;
		left = vx < 0;
		if (peace.quiet <= 0 && !kind.cry().isEmpty()) {
			peace.quiet = 0.35f;
			level.game.audio().play(kind.cry(), 0.3f, kind.pitch() * level.rng.range(0.92f, 1.1f));
		}
	}

	@Override
	public void tick(Level level, float dt) {
		clock += dt;
		tickEmote(dt);
		here = Math.min(1, here + dt * (mood == Mood.GONE ? 0 : 1.4f));
		Hero h = level.hero;
		if (mood == Mood.GONE) {
			away -= dt;
			// back home, but never under anybody's nose
			if (away <= 0 && !watched(h)) {
				x = prevX = homeX;
				y = prevY = homeY;
				z = 0;
				here = 0;
				mood = Mood.STILL;
			}
			return;
		}
		if (kind.habit() == Wildlife.Habit.FLIT) {
			flit(level, h, dt);
			return;
		}
		if (mood != Mood.AWAY && kind.shy() > 0 && h != null) {
			boolean running = Math.abs(h.x - h.prevX) + Math.abs(h.y - h.prevY) > 0.2f;
			if (h.distTo(this) < kind.shy() * (running ? 1 : 0.55f)) {
				startle(level, h.x, h.y);
			}
		}
		switch (mood) {
			case AWAY -> flee(level, h, dt);
			case WANDER -> wander(level, dt);
			default -> sit(level, h, dt);
		}
	}

	private void sit(Level level, Hero h, float dt) {
		z = 0;
		next -= dt;
		if (kind.shy() <= 0 && h != null) {
			// somebody who isn't afraid of anybody likes company, if it stands still for long enough
			boolean rests = h.x == h.prevX && h.y == h.prevY;
			company = rests && h.distTo(this) < 70 ? company + dt : 0;
			if (company > 3.5f && h.distTo(this) > 20) {
				company = 0;
				aim(level, h.x + (x < h.x ? -14 : 14), h.y + 3);
				return;
			}
			if (company > 6 && h.distTo(this) <= 20) {
				company = -14;
				left = h.x < x;
				emote("heart", 1.6f);
				level.game.audio().play(kind.cry(), 0.35f, kind.pitch());
			}
		}
		if (next > 0) {
			return;
		}
		if (second) {
			second = false;
			next = level.rng.range(0.5f, 2.4f);
		} else if (level.rng.chance(kind.habit() == Wildlife.Habit.PECK ? 0.62 : 0.42)) {
			second = true;
			next = kind.habit() == Wildlife.Habit.PECK ? level.rng.range(0.14f, 0.32f) : level.rng.range(0.4f, 1.6f);
		} else if (level.rng.chance(0.3)) {
			left = !left;
			next = level.rng.range(0.4f, 1.4f);
		} else {
			aim(level, homeX + level.rng.range(-26f, 26f), homeY + level.rng.range(-16f, 16f));
		}
	}

	private void aim(Level level, float tx, float ty) {
		if (level.clearPath(x, y, tx, ty, radius)) {
			toX = tx;
			toY = ty;
			mood = Mood.WANDER;
			away = 0;
		}
		next = level.rng.range(0.6f, 2f);
	}

	private void wander(Level level, float dt) {
		float dx = toX - x;
		float dy = toY - y;
		float d = (float) Math.sqrt(dx * dx + dy * dy);
		away += dt;
		if (d < 1.5f || away > 6) {
			mood = Mood.STILL;
			return;
		}
		if (Math.abs(dx) > 0.6f) {
			left = dx < 0;
		}
		float beat = away * kind.walk() / 11f % 1;
		if (kind.habit() == Wildlife.Habit.HOP) {
			// up, down, and a little rest in between
			z = beat < 0.6f ? (float) Math.sin(beat / 0.6f * Math.PI) * 4 : 0;
			if (beat >= 0.6f) {
				return;
			}
		}
		float step = Math.min(d, kind.walk() * dt * (kind.habit() == Wildlife.Habit.HOP ? 1.6f : 1));
		x += dx / d * step;
		y += dy / d * step;
	}

	private void flee(Level level, Hero h, float dt) {
		away += dt;
		switch (kind.exit()) {
			case FLY -> {
				z += (26 + away * 90) * dt;
				x += vx * dt;
				y += vy * 0.5f * dt;
				if (z > 190) {
					leave(level);
				}
			}
			case DIVE -> {
				z = (float) Math.sin(Math.min(1, away / 0.34f) * Math.PI) * 9;
				x += vx * dt;
				y += vy * dt;
				if (away >= 0.34f) {
					Terrain t = level.terrainAt(x, y);
					if (t.kind == Terrain.Kind.WATER) {
						level.fx.splash(x, y, 0xFFBFE8F4);
					} else {
						level.fx.dust(x - 3, y);
						level.fx.dust(x + 3, y);
						level.fx.dust(x, y - 2);
					}
					leave(level);
				}
			}
			default -> {
				if (!level.move(this, vx * dt, vy * dt, false)) {
					// round the corner, or down the nearest hole if there is no corner
					stuck += dt;
					float t = vx;
					vx = -vy * (level.rng.chance(0.5) ? 1.3f : -1.3f);
					vy = t * 0.7f;
				}
				left = vx < 0;
				boolean safe = h == null || h.distTo(this) > kind.shy() * 2.4f;
				if (stuck > 0.25f || away > 4) {
					level.fx.dust(x, y);
					level.fx.dust(x + 3, y - 1);
					leave(level);
				} else if (safe && away > 0.7f) {
					mood = Mood.STILL;
					next = level.rng.range(0.5f, 1.5f);
					// it stays where it is for a bit and then thinks of home again
					if (Math.hypot(x - homeX, y - homeY) > 120) {
						homeX = x;
						homeY = y;
					}
				}
			}
		}
	}

	private void leave(Level level) {
		mood = Mood.GONE;
		away = level.rng.range(16f, 34f);
	}

	/** A butterfly is never where it was a moment ago, and never very far from it either. */
	private void flit(Level level, Hero h, float dt) {
		if (h != null && h.distTo(this) < kind.shy()) {
			away = Math.min(1, away + dt * 3);
		} else {
			away = Math.max(0, away - dt * 0.8f);
		}
		float t = clock * 0.8f;
		float tx = homeX + (float) (Math.sin(t) * 22 + Math.sin(t * 2.7) * 9);
		float ty = homeY + (float) (Math.cos(t * 0.8) * 13 + Math.sin(t * 3.1) * 5);
		x += (tx - x) * Math.min(1, dt * 3);
		y += (ty - y) * Math.min(1, dt * 3);
		z = 12 + (float) Math.sin(clock * 5) * 3 + away * 26;
	}

	@Override
	public float sortY() {
		return mood == Mood.AWAY && kind.exit() == Wildlife.Exit.FLY ? y + z * 2 : y;
	}

	@Override
	public void renderGround(Canvas g, Level level, float ix, float iy) {
		if (mood == Mood.GONE || z > 60) {
			return;
		}
		Sprite s = level.sprite("fx.shadow_s");
		float a = here * (1 - z / 60) * (kind.habit() == Wildlife.Habit.FLIT ? 0.5f : 1);
		g.sprite(s, g.snap(ix) - s.w() / 2f, g.snap(iy) - s.h() / 2f, 1, Math.round(0x50 * a) << 24);
	}

	@Override
	public void render(Canvas g, Level level, float ix, float iy) {
		if (mood == Mood.GONE) {
			return;
		}
		String name;
		if (kind.habit() == Wildlife.Habit.FLIT) {
			name = "crit." + kind.id() + "." + ((int) (clock * 9) & 3);
		} else {
			String pose = switch (mood) {
				case AWAY -> kind.exit() == Wildlife.Exit.DIVE ? "go0" : "go" + ((int) (away * (kind.exit() == Wildlife.Exit.FLY ? 9 : 11)) & 1);
				case WANDER -> kind.habit() == Wildlife.Habit.HOP ? z > 0.5f ? "go0" : "still0" : "go" + ((int) (away * kind.walk() / 5) & 1);
				default -> kind.habit() == Wildlife.Habit.HANG ? "go" + ((int) (clock * 8) & 1) : second ? "still1" : "still0";
			};
			name = "crit." + kind.id() + (left ? ".l" : ".r") + pose;
		}
		Sprite s = level.sprite(name);
		g.sprite(s, g.snap(ix) - s.ox(), g.snap(iy - z) - s.oy(), 1, Mth.withAlpha(Canvas.WHITE, here));
		drawEmote(g, level, ix, g.snap(iy - z) - s.oy() - 2);
	}
}
