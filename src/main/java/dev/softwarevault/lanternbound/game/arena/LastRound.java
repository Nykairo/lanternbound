package dev.softwarevault.lanternbound.game.arena;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.combat.Damage;
import dev.softwarevault.lanternbound.game.content.Ghosts.Ghost;
import dev.softwarevault.lanternbound.game.data.Npcs;
import dev.softwarevault.lanternbound.game.entity.Enemy;
import dev.softwarevault.lanternbound.game.entity.Entity;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.entity.Npc;
import dev.softwarevault.lanternbound.game.entity.Projectile;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.world.Level;
import dev.softwarevault.lanternbound.game.world.PropInstance;
import dev.softwarevault.lanternbound.game.world.Props;

/**
 * A lamplighter walking the last bit of an old round beside the hero. Everyone of them fights the way
 * they did everything else: Reed fishes, the Sergeant stands guard, Dorrin hits the ground very hard,
 * Skarn hands out fire, Hattie has brought straw and a scarecrow, and Wilf would rather be somewhere
 * else and stays. When a wave is over they go and light a lamp, and nothing starts until it burns.
 */
final class LastRound {
	private static final int POSTS = 3;

	final Ghost ghost;
	private final Level level;
	private final Npc who;
	/** Only Hattie brings somebody. */
	private final Npc burlap;
	private final float[][] posts = new float[POSTS][];
	/** Where to stand to light each of them. */
	private final float[][] stands = new float[POSTS][];
	private final PropInstance[] lamps = new PropInstance[POSTS];
	private int lit;
	private int asked;
	private float work;
	/** How long they have been on their way to the next lamp. */
	private float walked;
	/** How long they still want to say what they are saying before anything else happens. */
	private float hold;
	private float trick = 2.5f;
	private float quiet = 4;
	private int quips;

	// Reed: somebody on the hook
	private Enemy caught;
	private float reel;
	// Hattie: straw friends that foes would rather look at, and how long until Burlap does his thing
	private final List<PropInstance> straw = new ArrayList<>();
	private final List<Float> strawTime = new ArrayList<>();
	private float loom;
	// Wilf: small lights to stand in
	private final List<PropInstance> lights = new ArrayList<>();
	private final List<Float> lightTime = new ArrayList<>();
	private float warm;
	private boolean steady;
	// Skarn: a bit of fire for whoever is cold
	private float share;

	LastRound(Ghost ghost, Level level) {
		this.ghost = ghost;
		this.level = level;
		Hero h = level.hero;
		float[] p = level.nearestFree(h.x + 18, h.y - 4, 5);
		who = new Npc(Npcs.get(ghost.id()), p[0], p[1], Hero.UP);
		who.solid = false;
		who.glowColor = who.def.ghost() ? 0xFF9FD8FF : 0xFFFFC870;
		who.glowRadius = 34;
		level.add(who);
		if (ghost.id().equals("hattie")) {
			float[] b = level.nearestFree(h.x - 18, h.y - 2, 5);
			burlap = new Npc(Npcs.get("burlap"), b[0], b[1], Hero.UP);
			burlap.solid = false;
			level.add(burlap);
		} else {
			burlap = null;
		}
		for (int i = 0; i < POSTS; i++) {
			// west, east and north, a good way out, so the round is a round
			double a = Math.toRadians(new int[] {200, 340, 270}[i]);
			posts[i] = level.nearestFree(level.pw / 2f + (float) Math.cos(a) * level.pw * 0.27f, level.ph / 2f + (float) Math.sin(a) * level.ph * 0.27f, 9);
			lamps[i] = level.addProp(level.game.atlas(), Props.get(ghost.cold()), posts[i][0], posts[i][1]);
			stands[i] = level.nearestFree(posts[i][0], posts[i][1] + 9, who.radius);
		}
	}

	void start() {
		say(ghost.joins());
	}

	private void say(String line) {
		who.say(line);
		quiet = 5;
	}

	private void quip() {
		if (quiet <= 0 && level.rng.chance(0.6)) {
			say(ghost.quips().get(quips++ % ghost.quips().size()));
		}
	}

	/** Foes have just come out. */
	void wave() {
		if (burlap != null) {
			loom = 1.1f;
		}
		steady = false;
	}

	/** Off to the next lamp, now that it's quiet. */
	void light() {
		asked = Math.min(POSTS, asked + 1);
		work = 0;
		walked = 0;
	}

	/** Whether everybody should wait for a moment. */
	boolean busy() {
		return asked > lit || hold > 0;
	}

	int lit() {
		return lit;
	}

	void tick(float dt) {
		trick -= dt;
		quiet -= dt;
		hold -= dt;
		share -= dt;
		fade(straw, strawTime, dt);
		fade(lights, lightTime, dt);
		if (asked > lit) {
			lamp(dt);
			follow(burlap, -1);
			return;
		}
		if (hold > 0) {
			who.drive(0, 0);
			follow(burlap, -1);
			return;
		}
		switch (ghost.id()) {
			case "reed" -> reed(dt);
			case "maud" -> maud();
			case "dorrin" -> dorrin();
			case "skarn" -> skarn();
			case "hattie" -> hattie(dt);
			case "wilf" -> wilf(dt);
			default -> follow(who, 1);
		}
	}

	// --- the round ------------------------------------------------------------------------------

	private void lamp(float dt) {
		float[] p = posts[lit];
		float[] to = stands[lit];
		if (Math.hypot(who.x - to[0], who.y - to[1]) > 8 && work <= 0) {
			walked += dt;
			if (walked < 7) {
				go(who, to[0], to[1], 92);
				return;
			}
			// something is in the way, and two hundred years ago it wasn't: then straight through it
			level.fx.sparks(who.x, who.y - 10, 10, who.glowColor);
			who.x = who.prevX = to[0];
			who.y = who.prevY = to[1];
			level.fx.sparks(who.x, who.y - 10, 10, who.glowColor);
		}
		who.drive(0, 0);
		who.facing = Hero.UP;
		work += dt;
		if (work < 0.7f) {
			return;
		}
		level.removeProp(lamps[lit]);
		lamps[lit] = level.addProp(level.game.atlas(), Props.get(ghost.lit()), p[0], p[1]);
		level.fx.sparks(p[0], p[1] - 24, 14, 0xFFFFE07A);
		level.fx.ring(p[0], p[1] - 4, 40, 0xFFFFE07A);
		level.game.audio().play("relight", 0.8f, 1f + lit * 0.08f);
		String line = ghost.lamps().get(lit);
		say(line);
		who.facing = Hero.DOWN;
		lit++;
		work = 0;
		// the last one is worth standing still for
		hold = lit == POSTS ? 2.6f + line.length() * 0.035f : 1.1f;
	}

	// --- getting about ----------------------------------------------------------------------------

	private void go(Npc n, float x, float y, float speed) {
		float[] way = level.wayTo(n.x, n.y, x, y, n.radius);
		float d = (float) Math.max(0.01, Math.hypot(way[0], way[1]));
		n.drive(way[0] / d * speed, way[1] / d * speed);
	}

	/** Keeps to one side of the hero. */
	private void follow(Npc n, int side) {
		if (n == null) {
			return;
		}
		Hero h = level.hero;
		float tx = h.x + side * 22;
		float ty = h.y - 6;
		float d = (float) Math.hypot(tx - n.x, ty - n.y);
		if (d > 14) {
			go(n, tx, ty, Math.min(130, 40 + d * 1.4f));
		} else {
			n.drive(0, 0);
		}
	}

	private Enemy nearest(float x, float y, float within) {
		Enemy best = null;
		float bestD = within;
		for (Enemy e : level.enemies()) {
			float d = e.distTo(x, y);
			if (!e.dead() && d < bestD) {
				bestD = d;
				best = e;
			}
		}
		return best;
	}

	private void hit(Enemy e, float mult, float knock, float fromX, float fromY) {
		Hero h = level.hero;
		float d = Math.max(1, e.distTo(fromX, fromY));
		Damage.Hit hit = Damage.roll(h.stats.atk, mult, e.defense(), h.level(), 0, level.rng);
		float k = knock * e.knockbackTaken() / d;
		e.hurt(level, hit.amount(), (e.x - fromX) * k, (e.y - fromY) * k, false);
	}

	// --- how each of them fights -------------------------------------------------------------------

	private void reed(float dt) {
		Hero h = level.hero;
		if (caught != null) {
			reel -= dt;
			who.drive(0, 0);
			who.face(caught);
			float d = caught.distTo(h.x, h.y);
			if (reel <= 0 || caught.dead() || caught.removed || d < 24) {
				caught = null;
				return;
			}
			caught.stun(0.7f);
			level.move(caught, (h.x - caught.x) / d * 150 * dt, (h.y - caught.y) / d * 150 * dt, true);
			return;
		}
		follow(who, 1);
		if (trick > 0) {
			return;
		}
		// the one furthest out that he can still reach: those are the ones that throw things
		Enemy far = null;
		for (Enemy e : level.enemies()) {
			float d = e.distTo(h.x, h.y);
			if (!e.dead() && d > 52 && d < 170 && !e.def.elite() && (far == null || d > far.distTo(h.x, h.y)) && level.lineOfSight(who.x, who.y - 6, e.x, e.y - 6)) {
				far = e;
			}
		}
		if (far != null) {
			caught = far;
			reel = 0.9f;
			trick = 2.6f;
			level.game.audio().play("swing", 0.5f, 0.7f);
			level.fx.sparks(far.x, far.y - 8, 5, 0xFFB4E4F0);
			quip();
		}
	}

	private void maud() {
		Hero h = level.hero;
		follow(who, h.facing == Hero.LEFT ? -1 : 1);
		// nothing that is thrown at the hero gets past her
		for (int i = 0; i < level.entities.size(); i++) {
			Entity e = level.entities.get(i);
			if (e instanceof Projectile p && p.hostile() && !p.removed && p.distTo(h) < 24 && who.distTo(h) < 60) {
				p.removed = true;
				who.face(p);
				level.fx.sparks(p.x, p.y - 8, 7, 0xFFE8F4FF);
				level.game.audio().play("clang", 0.45f, 1.3f);
				quip();
				break;
			}
		}
		if (trick > 0) {
			return;
		}
		for (Enemy e : level.enemies()) {
			if (!e.dead() && e.telegraphing() && e.distTo(h) < 42 && who.distTo(e) < 90) {
				trick = 2.2f;
				who.x = who.prevX = e.x + (h.x - e.x) * 0.55f;
				who.y = who.prevY = e.y + (h.y - e.y) * 0.55f;
				who.face(e);
				hit(e, 0.5f, 300, h.x, h.y);
				e.stun(1.1f);
				level.fx.ring(e.x, e.y - 4, 20, 0xFFE8F4FF);
				level.game.audio().play("clang", 0.7f, 0.9f);
				quip();
				return;
			}
		}
	}

	private void dorrin() {
		Hero h = level.hero;
		Enemy e = nearest(h.x, h.y, 120);
		if (e == null || trick > 0) {
			follow(who, 1);
			return;
		}
		if (who.distTo(e) > 24) {
			go(who, e.x, e.y, 104);
			return;
		}
		trick = 3.2f;
		who.drive(0, 0);
		level.camera.shake(3);
		level.fx.ring(who.x, who.y, 46, 0xFFFFB070);
		level.fx.ring(who.x, who.y, 30, 0xFFFFE0B0);
		level.game.audio().play("slam", 0.7f, 0.85f);
		for (Enemy o : level.enemies()) {
			if (!o.dead() && who.distTo(o) < 48) {
				hit(o, 0.7f, 150, who.x, who.y);
				o.stun(1.4f);
			}
		}
		quip();
	}

	private void skarn() {
		Hero h = level.hero;
		follow(who, 1);
		if (share <= 0 && !h.down() && h.hp < h.maxHp * 0.45f && who.distTo(h) < 60) {
			// clan fire is for anybody who is cold
			share = 8;
			int heal = Math.max(1, Math.round(h.maxHp * 0.14f));
			h.hp = Math.min(h.maxHp, h.hp + heal);
			level.fx.healBurst(h.x, h.y - 10, heal);
			level.game.audio().play("heal", 0.6f, 0.8f);
			say("You're COLD! Here, have mine!");
			return;
		}
		Enemy e = trick > 0 ? null : nearest(who.x, who.y, 120);
		if (e == null) {
			return;
		}
		trick = 1.7f;
		who.face(e);
		int n = Math.round(who.distTo(e) / 7);
		for (int i = 0; i <= n; i++) {
			float t = i / (float) Math.max(1, n);
			level.fx.ember(who.x + (e.x - who.x) * t, who.y - 10 + (e.y - who.y) * t - (float) Math.sin(t * Math.PI) * 12);
		}
		level.fx.splash(e.x, e.y, 0xFFF5862A);
		level.game.audio().play("magma", 0.4f, 1.3f);
		hit(e, 0.25f, 40, who.x, who.y);
		int burn = Math.max(1, Math.round(h.stats.atk * 0.14f));
		for (Enemy o : level.enemies()) {
			if (!o.dead() && o.distTo(e) < 26) {
				o.ignite(burn, 3f);
			}
		}
		quip();
	}

	private void hattie(float dt) {
		Hero h = level.hero;
		follow(who, 1);
		if (loom > 0) {
			// he gets between the hero and whatever it is, and stands up very tall
			Enemy e = nearest(h.x, h.y, 220);
			if (e != null && burlap.distTo(h) < 60) {
				go(burlap, h.x + (e.x - h.x) * 0.4f, h.y + (e.y - h.y) * 0.4f, 120);
			}
			loom -= dt;
			if (loom <= 0) {
				burlap.drive(0, 0);
				burlap.say(BOO[quips++ % BOO.length]);
				burlap.emote("excl", 1f);
				level.camera.shake(2);
				level.fx.ring(burlap.x, burlap.y - 6, 60, 0xFFFFE07A);
				level.game.audio().play("boo", 0.8f, 1f);
				for (Enemy o : level.enemies()) {
					if (!o.dead() && o.distTo(burlap) < 170) {
						o.stun(1.9f);
					}
				}
			}
		} else {
			follow(burlap, -1);
		}
		for (PropInstance s : straw) {
			for (Enemy o : level.enemies()) {
				if (!o.dead() && !o.def.elite() && o.distTo(s.x, s.y) < 84) {
					o.distract(s.x, s.y, 0.3f);
				}
			}
		}
		Enemy e = trick > 0 || !straw.isEmpty() ? null : nearest(h.x, h.y, 130);
		if (e != null) {
			trick = 6.5f;
			float[] p = level.nearestFree(h.x + (e.x - h.x) * 0.6f, h.y + (e.y - h.y) * 0.6f, 6);
			straw.add(level.addProp(level.game.atlas(), Props.get("straw_friend"), p[0], p[1]));
			strawTime.add(3.6f);
			level.fx.poof(p[0], p[1] - 8, 0xFFE8C878);
			level.game.audio().play("pop", 0.5f, 0.8f);
			quip();
		}
	}

	private static final String[] BOO = {"Boo.", "I'm LOOMING!", "Was that good? Was I tall?", "BOO! Sorry. BOO!"};

	private void wilf(float dt) {
		Hero h = level.hero;
		Enemy near = nearest(who.x, who.y, 34);
		if (near != null) {
			// he doesn't run. He only takes a step back, and then another
			float d = Math.max(1, who.distTo(near));
			who.drive((who.x - near.x) / d * 70, (who.y - near.y) / d * 70);
		} else {
			follow(who, h.facing == Hero.LEFT ? 1 : -1);
		}
		warm -= dt;
		if (warm <= 0) {
			warm = 0.5f;
			for (PropInstance l : lights) {
				if (!h.down() && h.hp < h.maxHp && h.distTo(l.x, l.y) < 30) {
					int heal = Math.max(1, Math.round(h.maxHp * 0.012f));
					h.hp = Math.min(h.maxHp, h.hp + heal);
					level.fx.text(h.x, h.y - 26, "+" + heal, Colors.GREEN_LIGHT, 0.5f);
				}
			}
		}
		if (!steady && (h.hp < h.maxHp * 0.5f || trick < -4) && nearest(h.x, h.y, 150) != null) {
			// once a wave he holds it up, with both hands
			steady = true;
			say("S-steady, Wilf.");
			level.camera.shake(2);
			level.fx.ring(who.x, who.y - 10, 90, 0xFFFFF0C0);
			level.fx.sparks(who.x, who.y - 16, 18, 0xFFFFF0C0);
			level.game.audio().play("flare", 0.8f, 1.1f);
			for (Enemy o : level.enemies()) {
				if (!o.dead() && o.distTo(who) < 150) {
					o.stun(2.3f);
				}
			}
			return;
		}
		if (trick <= 0 && nearest(h.x, h.y, 160) != null && lights.size() < 2) {
			trick = 4.5f;
			float[] p = level.nearestFree(h.x + level.rng.range(-20f, 20f), h.y + level.rng.range(-8f, 14f), 5);
			lights.add(level.addProp(level.game.atlas(), Props.get("lantern_ground"), p[0], p[1]));
			lightTime.add(7f);
			level.fx.sparks(p[0], p[1] - 6, 6, 0xFFFFE07A);
			level.game.audio().play("relight", 0.35f, 1.4f);
			quip();
		}
	}

	private void fade(List<PropInstance> things, List<Float> left, float dt) {
		for (int i = things.size() - 1; i >= 0; i--) {
			float t = left.get(i) - dt;
			left.set(i, t);
			if (t <= 0) {
				PropInstance p = things.remove(i);
				left.remove(i);
				level.removeProp(p);
				level.fx.poof(p.x, p.y - 6, p.def.name().equals("straw_friend") ? 0xFFE8C878 : 0xFFFFE07A);
			}
		}
	}

	// --- on top of the picture ------------------------------------------------------------------------

	/** The fishing line, and under the count of foes how far the round has got. */
	void render(Canvas g, float alpha, int right, int y) {
		if (caught != null) {
			float x0 = level.screenX(who.lerpX(alpha), alpha);
			float y0 = level.screenY(who.lerpY(alpha) - 20, alpha);
			float x1 = level.screenX(caught.lerpX(alpha), alpha);
			float y1 = level.screenY(caught.lerpY(alpha) - 8, alpha);
			int n = Math.max(2, Math.round((float) Math.hypot(x1 - x0, y1 - y0) / 2));
			for (int i = 0; i <= n; i++) {
				float t = i / (float) n;
				float sag = (float) Math.sin(t * Math.PI) * 5 * reel;
				g.rect(g.snap(x0 + (x1 - x0) * t), g.snap(y0 + (y1 - y0) * t + sag), 1, 1, 0xE0E8F4FF);
			}
		}
		Font f = level.game.font();
		String name = who.def.name();
		int w = Math.max(f.width(name), 40) + 16;
		int x = right - w;
		g.rect(x, y, w, 24, 0x99120D1C);
		level.cover(x, y, w, 24);
		f.shadow(g, name, x + 8, y + 3, 0xFFB4E4F0);
		for (int i = 0; i < POSTS; i++) {
			boolean on = i < lit;
			int px = x + 8 + i * 12;
			g.rect(px, y + 14, 7, 7, 0xFF120D1C);
			g.rect(px + 1, y + 15, 5, 5, on ? Colors.GOLD : 0xFF3C3650);
			if (on) {
				g.rect(px + 2, y + 16, 2, 2, Mth.withAlpha(0xFFFFF6D0, 0.7f + 0.3f * (float) Math.sin(level.time * 5 + i)));
			}
		}
	}
}
