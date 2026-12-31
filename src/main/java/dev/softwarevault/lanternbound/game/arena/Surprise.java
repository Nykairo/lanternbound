package dev.softwarevault.lanternbound.game.arena;

import java.util.List;

import dev.softwarevault.lanternbound.game.combat.Damage;
import dev.softwarevault.lanternbound.game.data.Npcs;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.entity.Enemy;
import dev.softwarevault.lanternbound.game.entity.FallingStar;
import dev.softwarevault.lanternbound.game.entity.Glimmermoth;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.entity.Npc;
import dev.softwarevault.lanternbound.game.entity.Pickup;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.scene.WorldScene;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.util.Rng;
import dev.softwarevault.lanternbound.game.world.Level;
import dev.softwarevault.lanternbound.game.world.PropInstance;
import dev.softwarevault.lanternbound.game.world.Props;

/** Something nobody planned for, halfway through a patrol. Every other patrol or so has one, never the same twice running. */
abstract class Surprise {
	static final List<String> KINDS = List.of("moth", "stars", "goose", "chest", "champion", "dark");
	private static String last = "";

	final Level level;
	final int foeLevel;
	float age;
	/** Nothing more will come of it. */
	boolean done;

	private Surprise(Level level, int foeLevel) {
		this.level = level;
		this.foeLevel = foeLevel;
	}

	/** Which one this patrol gets, or an empty string for a quiet one. */
	static String pick(Rng rng, int tier, float dark, long patrolsDone) {
		// the first patrol of all is there to learn what a patrol is
		if (patrolsDone < 1 || !rng.chance(0.42 + 0.1 * tier)) {
			return "";
		}
		String kind;
		do {
			kind = KINDS.get(rng.nextInt(KINDS.size()));
			// where it's nearly dark already, nobody would notice
		} while (kind.equals(last) || kind.equals("dark") && dark > 0.5f);
		last = kind;
		return kind;
	}

	static Surprise make(String kind, Level level, int foeLevel) {
		return switch (kind) {
			case "moth" -> new Moth(level, foeLevel);
			case "stars" -> new Stars(level, foeLevel);
			case "goose" -> new Goose(level, foeLevel);
			case "chest" -> new Chest(level, foeLevel);
			case "champion" -> new Champion(level, foeLevel);
			case "dark" -> new Dark(level, foeLevel);
			default -> throw new IllegalArgumentException("no surprise called " + kind);
		};
	}

	abstract void start(WorldScene world);

	abstract void tick(float dt);

	/** The patrol is over, one way or the other. */
	void end(boolean won) {
		done = true;
	}

	void render(Canvas g, float alpha) {
	}

	/** A place to stand that isn't too close to the hero. */
	float[] spot(float least, float r) {
		Hero h = level.hero;
		float[] best = null;
		for (int i = 0; i < 40; i++) {
			float x = level.rng.range(Level.T * 4f, level.pw - Level.T * 4f);
			float y = level.rng.range(Level.T * 4f, level.ph - Level.T * 4f);
			if (!level.blocked(x, y, r, false) && level.walk(h.x, h.y, x, y, 5) < 900) {
				best = new float[] {x, y};
				if (h.distTo(x, y) > least) {
					break;
				}
			}
		}
		return best != null ? best : level.nearestFree(level.pw / 2f, level.ph / 2f, r);
	}

	void coins(float x, float y, int count, int worth) {
		for (int i = 0; i < count; i++) {
			int part = worth / count + (i < worth % count ? 1 : 0);
			if (part > 0) {
				level.add(new Pickup("glimmers", part, x, y, level.rng.range(-70f, 70f), level.rng.range(-50f, 50f)));
			}
		}
	}

	// --- something glitters -------------------------------------------------------------------

	private static final class Moth extends Surprise {
		private Glimmermoth moth;

		Moth(Level level, int foeLevel) {
			super(level, foeLevel);
		}

		@Override
		void start(WorldScene world) {
			float[] p = spot(90, 5);
			moth = new Glimmermoth(foeLevel, p[0], p[1]);
			level.add(moth);
			level.fx.sparks(p[0], p[1] - 12, 14, 0xFFFFE07A);
			world.banner("Something glitters", "A glimmermoth. It won't stay for long");
			level.game.audio().play("wild_flutter", 0.7f, 1f);
		}

		@Override
		void tick(float dt) {
			done = moth.removed;
		}

		@Override
		void end(boolean won) {
			moth.leave();
			done = true;
		}
	}

	// --- the sky is coming down ---------------------------------------------------------------

	private static final class Stars extends Surprise {
		private static final float LONG = 8;
		private float next = 0.9f;
		private int n;

		Stars(Level level, int foeLevel) {
			super(level, foeLevel);
		}

		@Override
		void start(WorldScene world) {
			world.banner("Falling stars", "Don't stand where it shines. They don't look up");
			level.game.audio().play("vision", 0.6f, 1.2f);
		}

		@Override
		void tick(float dt) {
			next -= dt;
			if (age > LONG) {
				done = age > LONG + FallingStar.WAIT;
				return;
			}
			if (next <= 0) {
				next = level.rng.range(0.24f, 0.42f);
				n++;
				// every third one for the foes, every fourth where the hero is just now, and the rest wherever
				List<Enemy> foes = level.enemies();
				float x;
				float y;
				if (n % 3 == 0 && !foes.isEmpty()) {
					Enemy e = foes.get(level.rng.nextInt(foes.size()));
					x = e.x + level.rng.range(-8f, 8f);
					y = e.y + level.rng.range(-6f, 6f);
				} else if (n % 4 == 0) {
					x = level.hero.x;
					y = level.hero.y;
				} else {
					float[] p = spot(0, 4);
					x = p[0];
					y = p[1];
				}
				level.add(new FallingStar(x, y, foeLevel, n));
			}
		}
	}

	// --- the goose --------------------------------------------------------------------------------

	private static final class Goose extends Surprise {
		private static final String[] SAYS = {"HONK!", "Honk.", "HONK HONK!", "...honk?"};
		private Npc goose;
		private Enemy after;
		private int honks;
		private float rest;
		private float ran;
		private float outX;
		private float outY;

		Goose(Level level, int foeLevel) {
			super(level, foeLevel);
		}

		@Override
		void start(WorldScene world) {
			float[] p = spot(110, 4);
			outX = p[0];
			outY = p[1];
			goose = new Npc(Npcs.get("goose"), p[0], p[1], Hero.DOWN);
			goose.solid = false;
			level.add(goose);
			level.fx.poof(p[0], p[1] - 6, 0xFFF4F0E8);
			world.banner("HONK", "Nobody invited the goose");
			level.game.audio().play("honk", 0.8f, 1f);
		}

		@Override
		void tick(float dt) {
			rest -= dt;
			if (rest > 0) {
				goose.drive(0, 0);
				return;
			}
			if (honks >= 6 || age > 22) {
				leave();
				return;
			}
			if (after == null || after.dead() || after.removed) {
				after = null;
				ran = 0;
				float best = Float.MAX_VALUE;
				for (Enemy e : level.enemies()) {
					float d = goose.distTo(e);
					if (!e.guest && d < best) {
						best = d;
						after = e;
					}
				}
				if (after == null) {
					goose.drive(0, 0);
					return;
				}
			}
			ran += dt;
			if (goose.distTo(after) > 24 + after.radius && ran < 5) {
				float[] way = level.wayTo(goose.x, goose.y, after.x, after.y, goose.radius);
				float d = (float) Math.max(0.01, Math.hypot(way[0], way[1]));
				goose.drive(way[0] / d * 128, way[1] / d * 128);
				return;
			}
			// wings out, neck out, and nobody knows what to do for a moment
			goose.drive(0, 0);
			goose.face(after);
			goose.say(SAYS[honks % SAYS.length]);
			level.game.audio().play("honk", 0.8f, level.rng.range(0.9f, 1.1f));
			level.fx.ring(goose.x, goose.y - 6, 52, 0xFFFFF4E0);
			level.fx.dust(goose.x, goose.y);
			for (Enemy e : level.enemies()) {
				if (!e.guest && goose.distTo(e) < 56 + e.radius) {
					e.stun(2.2f);
					float d = Math.max(1, goose.distTo(e));
					Damage.Hit hit = Damage.roll(level.hero.stats.atk, 0.35f, e.defense(), level.hero.level(), 0, level.rng);
					e.hurt(level, hit.amount(), (e.x - goose.x) / d * 160 * e.knockbackTaken(), (e.y - goose.y) / d * 160 * e.knockbackTaken(), false);
				}
			}
			honks++;
			after = null;
			rest = 1.1f;
		}

		private void leave() {
			if (goose.distTo(outX, outY) > 10 && age < 30) {
				float[] way = level.wayTo(goose.x, goose.y, outX, outY, goose.radius);
				float d = (float) Math.max(0.01, Math.hypot(way[0], way[1]));
				goose.drive(way[0] / d * 110, way[1] / d * 110);
				return;
			}
			end(true);
		}

		@Override
		void end(boolean won) {
			if (!goose.removed) {
				goose.removed = true;
				level.fx.poof(goose.x, goose.y - 6, 0xFFF4F0E8);
				// geese pay for the damage
				coins(goose.x, goose.y - 2, 3, 6 + foeLevel);
			}
			done = true;
		}
	}

	// --- an old chest ------------------------------------------------------------------------------

	private static final class Chest extends Surprise {
		private static final float WORK = 3.2f;
		private static final float NEAR = 26;
		private PropInstance box;
		private float work;
		private float tick;

		Chest(Level level, int foeLevel) {
			super(level, foeLevel);
		}

		@Override
		void start(WorldScene world) {
			float[] p = spot(100, 12);
			box = level.addProp(level.game.atlas(), Props.get("chest"), p[0], p[1]);
			level.fx.poof(p[0], p[1] - 6, 0xFFC8A070);
			world.banner("An old chest", "Stand by it for a moment. They'll mind");
			level.game.audio().play("thud", 0.6f, 0.9f);
		}

		@Override
		void tick(float dt) {
			Hero h = level.hero;
			if (!h.down() && h.distTo(box.x, box.y + 4) < NEAR) {
				work += dt;
				tick -= dt;
				if (tick <= 0) {
					tick = 0.45f;
					level.game.audio().play("key_turn", 0.3f, 0.9f + 0.5f * work / WORK);
				}
			} else {
				work = Math.max(0, work - dt * 0.4f);
			}
			if (work >= WORK) {
				open(true);
			}
		}

		private void open(boolean inTime) {
			done = true;
			level.removeProp(box);
			PropInstance empty = level.addProp(level.game.atlas(), Props.get("chest_open"), box.x, box.y);
			level.fx.ring(empty.x, empty.y - 6, 30, 0xFFFFE07A);
			level.fx.sparks(empty.x, empty.y - 10, 16, 0xFFFFE07A);
			level.game.audio().play("chest", 0.8f, 1f);
			coins(empty.x, empty.y + 4, inTime ? 7 : 4, Math.round((8 + foeLevel * 2.4f) * (inTime ? 1 : 0.5f)));
			if (inTime) {
				var region = Regions.get(level.region.id());
				String drop = dev.softwarevault.lanternbound.game.data.Enemies.get(region.foes().get(level.rng.nextInt(region.foes().size()))).drop();
				if (!drop.isEmpty()) {
					level.add(new Pickup(drop, 2, empty.x, empty.y + 4, level.rng.range(-30f, 30f), 40));
				}
			}
		}

		@Override
		void end(boolean won) {
			if (won && !done) {
				open(false);
			}
			done = true;
		}

		@Override
		void render(Canvas g, float alpha) {
			float x = g.snap(level.screenX(box.x, alpha));
			float y = g.snap(level.screenY(box.y, alpha));
			// how close is close enough, and how far it has got
			int dots = 26;
			float on = work / WORK;
			for (int i = 0; i < dots; i++) {
				double a = -Math.PI / 2 + i * Math.PI * 2 / dots;
				boolean full = i < on * dots;
				g.rect(g.snap(x + (float) Math.cos(a) * NEAR), g.snap(y + 2 + (float) Math.sin(a) * NEAR * 0.72f), full ? 2 : 1, full ? 2 : 1,
						full ? Colors.GOLD_LIGHT : Mth.withAlpha(0xFFFFE9A8, 0.45f + 0.2f * (float) Math.sin(level.time * 3 + i)));
			}
		}
	}

	// --- one of them is different -----------------------------------------------------------------

	private static final class Champion extends Surprise {
		private record Kind(String name, String says, int tint, float hp, float atk, float haste, boolean rooted) {
		}

		private static final Kind[] KIND = {
				new Kind("Quick", "It has somewhere to be, and that's where you are", 0xA8E8FF, 1.5f, 1.05f, 1.65f, false),
				new Kind("Stubborn", "It was here first", 0xE0C080, 3.2f, 1.1f, 0.9f, true),
				new Kind("Angry", "Don't ask what about", 0xFF9080, 1.7f, 1.5f, 1.15f, false),
				new Kind("Spoiled", "It has never had to share before", 0xFFE070, 2.2f, 1.0f, 1.0f, false)};

		private Enemy who;
		private Kind kind;

		Champion(Level level, int foeLevel) {
			super(level, foeLevel);
		}

		@Override
		void start(WorldScene world) {
			// the strongest of whoever is out there already
			for (Enemy e : level.enemies()) {
				if (!e.guest && !e.minion && e.bounty.isEmpty() && !e.def.elite() && (who == null || e.hp > who.hp)) {
					who = e;
				}
			}
			if (who == null) {
				done = true;
				return;
			}
			kind = KIND[level.rng.nextInt(KIND.length)];
			who.title = kind.name + " " + who.def.name();
			who.tint = kind.tint;
			who.maxHp = Math.round(who.maxHp * kind.hp);
			who.hp = who.maxHp;
			who.boost(kind.atk);
			who.haste = kind.haste;
			who.rooted = kind.rooted;
			level.fx.ring(who.x, who.y - 6, 36, 0xFF000000 | kind.tint);
			level.fx.sparks(who.x, who.y - 10, 14, 0xFF000000 | kind.tint);
			world.banner(who.title, kind.says);
			level.game.audio().play("boss_roar", 0.45f, 1.35f);
		}

		@Override
		void tick(float dt) {
			if (who.dead() || who.removed) {
				done = true;
				coins(who.x, who.y, 6, Math.round((6 + foeLevel * 1.6f) * (kind.name.equals("Spoiled") ? 2.2f : 1)));
				if (!who.def.drop().isEmpty()) {
					level.add(new Pickup(who.def.drop(), 1, who.x, who.y, level.rng.range(-40f, 40f), level.rng.range(-30f, 30f)));
				}
				level.game.audio().play("lucky", 0.5f, 1.1f);
			}
		}
	}

	// --- the light goes out --------------------------------------------------------------------------

	private static final class Dark extends Surprise {
		private static final float LONG = 8.5f;

		Dark(Level level, int foeLevel) {
			super(level, foeLevel);
		}

		@Override
		void start(WorldScene world) {
			level.blackout = LONG;
			world.banner("Your light goes out", "Hold on. It has never stayed out for long");
			level.game.audio().play("blackout", 0.7f, 1f);
		}

		@Override
		void tick(float dt) {
			if (age >= LONG) {
				light();
			}
		}

		private void light() {
			// it comes back all at once, and they weren't ready for it
			done = true;
			level.blackout = 0;
			Hero h = level.hero;
			level.fx.ring(h.x, h.y - 8, 120, 0xFFFFF0C0);
			level.fx.ring(h.x, h.y - 8, 80, 0xFFFFE07A);
			level.fx.sparks(h.x, h.y - 14, 22, 0xFFFFF0C0);
			level.game.audio().play("flare", 0.9f, 1f);
			for (Enemy e : level.enemies()) {
				if (!e.guest) {
					e.stun(2.6f);
				}
			}
		}

		@Override
		void end(boolean won) {
			level.blackout = 0;
			done = true;
		}
	}
}
