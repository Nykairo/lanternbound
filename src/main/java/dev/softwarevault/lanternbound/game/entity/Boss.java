package dev.softwarevault.lanternbound.game.entity;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.combat.Damage;
import dev.softwarevault.lanternbound.game.data.Blades;
import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.BossDef.Move;
import dev.softwarevault.lanternbound.game.data.BossDef.Stage;
import dev.softwarevault.lanternbound.game.data.Enemies;
import dev.softwarevault.lanternbound.game.data.EnemyDef;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * A boss fight's star. Bosses don't use the small-foe behaviours: they pick moves from
 * the current stage, telegraph them on the ground, then carry them out. Besides the
 * common stock every boss has at least one move of its own (see {@link Move.Kind#signature()}),
 * and it opens every stage of the fight with it.
 */
public final class Boss extends Enemy {
	enum State {
		INTRO, MOVE, WINDUP, ACT, RECOVER, SHOUT, DYING
	}

	/**
	 * What a sensible player would do about the boss's own trick right now: which way to walk
	 * (0, 0 for no change), whether to roll, whether to keep quiet, and what to hit. The auto
	 * fighter and the co-op partner both ask for it, so they learn a new boss the same way.
	 */
	public record Advice(float moveX, float moveY, boolean roll, boolean quiet, Focus focus) {
		public enum Focus {
			ANY, ADDS, BOSS
		}

		public boolean moves() {
			return Math.abs(moveX) + Math.abs(moveY) > 0.01f;
		}
	}

	enum Shape {
		CIRCLE, LINE, WEDGE, RECT
	}

	/** A warning drawn on the floor that turns into damage when its time runs out. */
	static final class Mark {
		Shape shape = Shape.CIRCLE;
		float x;
		float y;
		float x2;
		float y2;
		float r;
		/** wedge: which way it faces and half its width, as angles on the unsquashed floor */
		float aim;
		float half;
		/** rect: half its width and height */
		float hw;
		float hh;
		float t;
		float max;
		float mult;
		/** seconds a hit holds the hero in place (roots) */
		float hold;
		boolean quiet;
		int ring;
		String sprite = "";
		String label = "";

		float progress() {
			return Math.min(1, t / max);
		}

		boolean covers(float px, float py, float pad) {
			return switch (shape) {
				case CIRCLE -> Hazard.floorDist(px - x, py - y) < r + pad;
				case LINE -> Hazards.segDist(px, py, x, y, x2, y2) < 7 + pad;
				case RECT -> Math.abs(px - x) < hw + pad && Math.abs(py - y) < hh + pad;
				case WEDGE -> {
					float d = Hazard.floorDist(px - x, py - y);
					if (d > r + pad) {
						yield false;
					}
					if (d < 8 + pad) {
						yield true;
					}
					double a = Math.atan2((py - y) / 0.72f, px - x);
					yield Math.abs(Math.atan2(Math.sin(a - aim), Math.cos(a - aim))) < half + pad / d;
				}
			};
		}
	}

	public final BossDef bd;
	private final float homeX;
	private final float homeY;
	/** Its own bullet, for the shards it throws off when it hits a wall. */
	private final String bullet;
	private State state = State.INTRO;
	private float stateTime;
	/** How long it stands there and lets itself be looked at before it begins. */
	private float entrance = 1.8f;
	private float recoverFor = 0.45f;
	private int stage;
	private Move move;

	/** What it is doing, or was doing last; shots go on flying after the move that sent them. */
	public Move.Kind doing() {
		return move == null ? null : move.kind();
	}

	private int lastMove = -1;
	/** The first move of every stage is the boss's own. */
	private boolean opener = true;
	private int step;
	private float clock;
	private float spin;
	private float dashX;
	private float dashY;
	private float dashLeft;
	private boolean dashHit;
	private float leapFromX;
	private float leapFromY;
	private float leapToX;
	private float leapToY;
	private float fade = 1;
	private float contactClock;
	private float drift;
	private final List<Mark> marks = new ArrayList<>();
	final List<Hazard> hazards = new ArrayList<>();
	private float boomClock;
	// signature state
	private float reapAim;
	private float guardX;
	private float guardY;
	private float riposte;
	private boolean under;
	private int dive;
	private final List<Enemy> lamps = new ArrayList<>();
	private final List<Enemy> supper = new ArrayList<>();
	private int fed;
	private float nextFeast;
	public boolean finished;
	// how it looks right now
	private float breath;
	/** How far it has walked, and how long ago it last moved. */
	private float stridden;
	private float still = 1;
	private boolean turned;
	/** How far it has faded because the hero stands right behind it, from 0 to 1. */
	private float veil;

	public Boss(BossDef bd, int level, float x, float y, boolean coop) {
		super(defFor(bd), level, x, y);
		this.bd = bd;
		this.homeX = x;
		this.homeY = y;
		this.lastX = x;
		this.lastY = y;
		this.maxHp = Math.max(1, Math.round(Damage.enemyHp(level) * bd.hpMul() * (coop ? 1.45f : 1f)));
		this.hp = maxHp;
		this.radius = bd.radius();
		this.solid = false;
		String own = "b_shard";
		for (Stage s : bd.stages()) {
			for (Move m : s.moves()) {
				if (own.equals("b_shard") && !m.sprite().isEmpty()) {
					own = m.sprite();
				}
			}
		}
		this.bullet = own;
	}

	private static EnemyDef defFor(BossDef bd) {
		return new EnemyDef("boss_" + bd.id(), bd.name(), EnemyDef.Ai.TANK, bd.hpMul(), bd.atkMul(), bd.defMul(),
				bd.speed(), bd.radius(), false, "", 0, "", 0, true, 0);
	}

	public void entrance(float seconds) {
		entrance = seconds;
	}

	public boolean awake() {
		return state != State.INTRO;
	}

	public boolean dying() {
		return state == State.DYING;
	}

	@Override
	public float knockbackTaken() {
		return 0.04f;
	}

	@Override
	protected float chest() {
		return 38;
	}

	/** Every morsel the Gobbler gets to eat makes it hit a little harder. */
	@Override
	public int attack() {
		int base = super.attack();
		return fed == 0 ? base : Math.round(base * (1 + 0.05f * fed));
	}

	private Stage current() {
		return bd.stages().get(stage);
	}

	private void set(State s) {
		state = s;
		stateTime = 0;
	}

	// --- thinking -------------------------------------------------------------------

	@Override
	public void tick(Level level, float dt) {
		tickStatus(level, dt);
		breath += dt;
		float walked = (float) Math.hypot(x - lastX, y - lastY);
		lastX = x;
		lastY = y;
		stridden += walked;
		still = walked > 0.12f ? 0 : still + dt;
		stateTime += dt;
		contactClock -= dt;
		riposte -= dt;
		boomClock -= dt;
		flash = Math.max(0, flash - dt);
		tickMarks(level, dt);
		tickHazards(level, dt);
		if (state == State.DYING) {
			invulnerable = 1;
			if ((int) (stateTime * 12) % 2 == 0) {
				level.fx.sparks(x + level.rng.range(-radius, radius), y - 10 - level.rng.range(0, radius * 2), 3, 0xFFFFF0C0);
			}
			if (stateTime > 2.4f && !finished) {
				finished = true;
				removed = true;
				level.fx.poof(x, y - 12, 0xFFFFF0C0);
				level.fx.ring(x, y - 8, 60, 0xFFFFE07A);
				level.camera.shake(6);
				level.game.audio().play("boss_die", 0.9f, 1f);
				level.game.onEnemyKilled(this, level);
			}
			return;
		}
		Hero target = nearestHero(level);
		turn(target);
		Sprite now = level.game.atlas().get("boss." + bd.id() + ".idle0");
		veil = level.veil(veil, y, x - now.ox(), y - z - now.oy(), now.w(), now.h(), dt);
		switch (state) {
			case INTRO -> {
				invulnerable = 0.2f;
				if (stateTime > entrance) {
					set(State.MOVE);
				}
			}
			case SHOUT -> {
				invulnerable = 0.2f;
				if (stateTime > 1.4f) {
					set(State.MOVE);
				}
			}
			case MOVE -> {
				wander(level, target, dt);
				if (stateTime > current().rest() && target != null) {
					pick(level, target);
				}
			}
			case WINDUP -> {
				if (move.kind() == Move.Kind.CHARGE && target != null && stateTime < 0.45f) {
					aimDash(target);
				}
				if (stateTime > windup()) {
					begin(level, target);
				}
			}
			case ACT -> act(level, target, dt);
			case RECOVER -> {
				if (stateTime > recoverFor) {
					recoverFor = 0.45f;
					set(State.MOVE);
				}
			}
			default -> {
			}
		}
		touch(level);
		applyKnockback(level, dt, false);
		checkStage(level);
	}

	private float lastX;
	private float lastY;

	/** Whoever is drawn from the side looks where they charge, and otherwise at the nearest hero. */
	private void turn(Hero target) {
		boolean charging = (state == State.WINDUP || state == State.ACT) && move != null && move.kind() == Move.Kind.CHARGE;
		float to = charging ? dashX * 100 : target == null ? 0 : target.x - x;
		if (Math.abs(to) > 9) {
			turned = to < 0;
		}
	}

	/** The picture for a pose: the one that looks left if there is one and it should, and one that exists at all. */
	static String picture(dev.softwarevault.lanternbound.game.gfx.Atlas atlas, String id, String pose, boolean left) {
		String name = "boss." + id + (left ? ".l." : ".") + pose;
		return !left || atlas.find(name) != null ? name : "boss." + id + "." + pose;
	}

	/** One slow breath in four pictures. */
	public static String breathing(float time) {
		return "idle" + ((int) (time * 4.6f) & 3);
	}

	private Hero nearestHero(Level level) {
		Hero best = null;
		float bestD = Float.MAX_VALUE;
		for (Entity e : level.entities) {
			if (e instanceof Hero h && !h.down() && !h.removed) {
				float d = distTo(h);
				if (d < bestD) {
					bestD = d;
					best = h;
				}
			}
		}
		return best;
	}

	private void wander(Level level, Hero target, float dt) {
		float speed = bd.speed() * current().speedMul();
		if (speed <= 0 || target == null) {
			return;
		}
		float tx;
		float ty;
		switch (bd.style()) {
			case CHASE -> {
				tx = target.x;
				ty = target.y;
				if (distTo(target) < radius + 14) {
					return;
				}
			}
			case ORBIT -> {
				drift += dt * 0.9f;
				tx = target.x + (float) Math.cos(drift) * 70;
				ty = target.y + (float) Math.sin(drift) * 46;
			}
			default -> {
				drift += dt * 0.6f;
				tx = homeX + (float) Math.cos(drift) * 48;
				ty = homeY + (float) Math.sin(drift * 1.3f) * 22;
			}
		}
		float dx = tx - x;
		float dy = ty - y;
		float d = (float) Math.sqrt(dx * dx + dy * dy);
		if (d > 2) {
			level.move(this, dx / d * speed * dt, dy / d * speed * dt, false);
		}
	}

	private void pick(Level level, Hero target) {
		List<Move> moves = current().moves();
		int i = -1;
		if (opener && usable(level, moves.get(0))) {
			i = 0;
		}
		for (int tries = 0; i < 0 && tries < 10; tries++) {
			int k = level.rng.nextInt(moves.size());
			if ((k != lastMove || moves.size() == 1) && usable(level, moves.get(k))) {
				i = k;
			}
		}
		if (i < 0) {
			// nothing else will do right now: take the first thing that will
			for (int k = 0; k < moves.size() && i < 0; k++) {
				if (usable(level, moves.get(k))) {
					i = k;
				}
			}
			if (i < 0) {
				set(State.MOVE);
				return;
			}
		}
		opener = false;
		lastMove = i;
		start(level, target, moves.get(i));
	}

	/** Some moves only make sense once: no second set of lamps while the first still burns. */
	private boolean usable(Level level, Move m) {
		return switch (m.kind()) {
			case SUMMON -> minions(level) < 4;
			// he lights his lamps as a stage begins, and only then: snuffing them buys the rest of it
			case LAMPS -> !shielded() && opener;
			case HOWL -> has(Hazards.Crystal.class);
			case FEAST -> !morselsOut(level) && level.time > nextFeast;
			case SOLD -> !has(Hazards.Sold.class);
			case GALE -> !has(Hazards.Gale.class);
			case GAZE -> !has(Hazards.Gaze.class);
			case FOOTSTEPS -> !has(Hazards.Footsteps.class);
			case SILENCE -> !has(Hazards.Silence.class);
			case SUNSPOT -> !has(Hazards.Sunspot.class);
			case FORGET -> !has(Hazards.Forget.class);
			default -> true;
		};
	}

	private boolean has(Class<? extends Hazard> kind) {
		for (Hazard h : hazards) {
			if (kind.isInstance(h) && !h.done) {
				return true;
			}
		}
		return false;
	}

	private void start(Level level, Hero target, Move m) {
		move = m;
		step = 0;
		clock = 0;
		set(State.WINDUP);
		if (m.kind() == Move.Kind.CHARGE) {
			aimDash(target);
		}
		if (m.kind() == Move.Kind.SWEEP) {
			for (int a = 0; a < m.count(); a++) {
				double ang = spin + a * Math.PI * 2 / m.count();
				Mark w = new Mark();
				w.shape = Shape.LINE;
				w.x = x;
				w.y = y;
				// the same squashed circle the beams use, so the warning points where they'll be
				w.x2 = x + (float) Math.cos(ang) * 92;
				w.y2 = y + (float) Math.sin(ang) * 92 * 0.75f;
				w.max = windup();
				w.mult = 0;
				marks.add(w);
			}
		}
		level.game.audio().play("boss_wind", 0.5f, level.rng.range(0.95f, 1.05f));
	}

	private float windup() {
		return switch (move.kind()) {
			case CHARGE, SWEEP -> 0.8f;
			case TELEPORT, SUMMON, LAMPS, FEAST, SHARDS, WEB, FOOTSTEPS -> 0.4f;
			case NOVA -> 0.3f;
			case TOLL, GUARD, HOWL, SILENCE, SUNSPOT, MIDNIGHT, SWALLOW, FORGET -> 0.7f;
			default -> 0.55f;
		};
	}

	private void aimDash(Hero target) {
		float dx = target.x - x;
		float dy = target.y - y;
		float d = Math.max(1, (float) Math.sqrt(dx * dx + dy * dy));
		dashX = dx / d;
		dashY = dy / d;
	}

	private int minions(Level level) {
		int n = 0;
		for (Entity e : level.entities) {
			if (e instanceof Enemy en && en.minion && !en.dead() && !en.removed) {
				n++;
			}
		}
		return n;
	}

	private boolean morselsOut(Level level) {
		for (Entity e : level.entities) {
			if (e instanceof Morsel m && !m.dead() && !m.removed) {
				return true;
			}
		}
		return false;
	}

	// --- moves ----------------------------------------------------------------------

	private void begin(Level level, Hero target) {
		set(State.ACT);
		float tx = target != null ? target.x : x;
		float ty = target != null ? target.y : y + 30;
		switch (move.kind()) {
			case RING -> {
				shootRing(level, move.count(), 0, move.speed(), move.sprite());
				finish();
			}
			case WAVE -> {
				shootRing(level, move.count(), (int) move.spread(), move.speed(), move.sprite());
				finish();
			}
			case RAIN -> {
				for (int i = 0; i < move.count(); i++) {
					float rx = tx + level.rng.range(-70f, 70f);
					float ry = ty + level.rng.range(-50f, 50f);
					float[] p = level.nearestFree(rx, ry, 2);
					circle(p[0], p[1], move.radius(), move.time() + level.rng.range(0f, 0.5f), move.mult(), 0, "");
				}
				finish();
			}
			case NOVA -> {
				circle(x, y, move.radius(), move.time(), move.mult(), 0, "");
				finish();
			}
			case CURTAIN -> {
				curtain(level, tx, ty);
				finish();
			}
			case DARK -> {
				level.blackout = Math.max(level.blackout, move.time());
				level.game.audio().play("blackout", 0.7f, 1f);
				finish();
			}
			case SUMMON -> {
				EnemyDef def = Enemies.get(move.extra());
				for (int i = 0; i < move.count(); i++) {
					double ang = level.rng.range(0f, (float) Math.PI * 2);
					float[] p = level.nearestFree(x + (float) Math.cos(ang) * 30, y + (float) Math.sin(ang) * 20, def.radius());
					Enemy e = new Enemy(def, Math.max(1, lvl - 2), p[0], p[1]);
					e.minion = true;
					level.add(e);
					level.fx.poof(p[0], p[1] - 4, 0xFFB8A8D8);
				}
				level.game.audio().play("summon", 0.6f, 1f);
				finish();
			}
			case TELEPORT -> {
				clock = 0;
				level.game.audio().play("blink", 0.6f, 1f);
			}
			case CHARGE -> {
				dashLeft = 190;
				dashHit = false;
				level.game.audio().play("charge", 0.7f, 1f);
			}
			case LEAP -> {
				leapFromX = x;
				leapFromY = y;
				float[] p = level.nearestFree(tx, ty, radius);
				leapToX = p[0];
				leapToY = p[1];
				circle(leapToX, leapToY, move.radius(), move.time(), move.mult(), move.count(), move.sprite());
				level.game.audio().play("leap", 0.6f, 1f);
			}
			case TOLL -> clock = move.time();
			case REAP -> reapMark(target);
			case ROOTS -> {
				for (int i = 0; i < move.count(); i++) {
					float bend = (i - (move.count() - 1) / 2f) * 0.55f;
					hazards.add(new Hazards.RootLine(x, y, target, bend, (int) move.spread(), move.radius(), move.time(), move.mult()));
				}
				level.camera.shake(2);
				level.game.audio().play("roots", 0.8f, 1f);
				finish();
			}
			case WEB -> {
				spinWebs(level, tx, ty);
				finish();
			}
			case PLATES -> {
				plates(level);
				finish();
			}
			case DIVE -> dive = 0;
			case MAGMA -> {
				for (int i = 0; i < move.count(); i++) {
					float px = tx;
					float py = ty;
					if (i > 0) {
						double a = level.rng.range(0f, (float) Math.PI * 2);
						float d = level.rng.range(34f, 86f);
						px += (float) Math.cos(a) * d;
						py += (float) Math.sin(a) * d * 0.72f;
					}
					float[] p = level.nearestFree(px, py, 4);
					hazards.add(new Hazards.Pool(p[0], p[1], move.radius(), move.time(), move.mult()));
				}
				level.game.audio().play("qorrath_roar", 0.6f, 1.15f);
				finish();
			}
			case GUARD -> {
				float dx = tx - x;
				float dy = ty - y;
				float d = Math.max(1, (float) Math.hypot(dx, dy));
				guardX = dx / d;
				guardY = dy / d;
				level.game.audio().play("clang", 0.8f, 0.8f);
				level.fx.text(x, y - 46, "Guard!", 0xFFE6E8F4, 1.2f);
			}
			case GALE -> {
				float dx = tx - x;
				float dy = ty - y;
				hazards.add(new Hazards.Gale(dx, dy, move.speed(), move.time()));
				float d = Math.max(1, (float) Math.hypot(dx, dy));
				for (int i = 0; i < move.count(); i++) {
					double a = Math.atan2(dy / d, dx / d) + level.rng.range(-0.6f, 0.6f);
					float sp = 38 + level.rng.range(0f, 30f);
					Projectile p = Projectile.bossShot(move.sprite(), x, y, 12, (float) Math.cos(a) * sp, (float) Math.sin(a) * sp * 0.8f,
							Math.max(1, Math.round(attack() * 0.9f)), lvl, move.time() + 1.5f);
					p.source = this;
					level.add(p);
				}
				level.game.audio().play("gale", 0.9f, 1f);
				finish();
			}
			case REWIND -> shootRing(level, move.count(), (int) move.spread(), move.speed(), move.sprite());
			case LAMPS -> {
				lightLamps(level);
				finish();
			}
			case MIRAGE -> mirage(level, target);
			case REFRACT -> {
				double base = Math.atan2(ty - y, tx - x);
				double spread = Math.toRadians(move.spread());
				for (int i = 0; i < move.count(); i++) {
					double f = move.count() == 1 ? 0 : i / (double) (move.count() - 1) - 0.5;
					double a = base + f * spread;
					Projectile p = Projectile.bossShot(move.sprite(), x, y, 12, (float) Math.cos(a) * move.speed(),
							(float) Math.sin(a) * move.speed() * 0.8f, Math.max(1, Math.round(attack() * 0.95f)), lvl, 5f);
					p.source = this;
					p.splitting(move.time(), Math.max(1, (int) move.radius()), 26, move.extra());
					level.add(p);
				}
				level.game.audio().play("prism_hum", 0.6f, 1.2f);
				finish();
			}
			case SHARDS -> {
				plantCrystals(level, tx, ty);
				finish();
			}
			case HOWL -> {
				int k = 0;
				for (Hazard h : hazards) {
					if (h instanceof Hazards.Crystal c && !c.shattering()) {
						c.shatter(move.time() + k++ * 0.07f, move.radius(), move.mult(), move.count(), move.speed());
					}
				}
				level.fx.ring(x, y - 16, 56, 0xFFE8F4FF);
				level.camera.shake(3);
				level.game.audio().play("wolf_howl", 0.9f, 1f);
			}
			case KEYS -> {
				plantKeys(level, tx, ty);
				finish();
			}
			case FEAST -> {
				feast(level);
				nextFeast = level.time + 18;
				finish();
			}
			case SCRIBBLE -> {
				scribble(level);
				finish();
			}
			case STAMPEDE -> {
				stampede(level, ty);
				finish();
			}
			case GAZE -> {
				float center = (float) Math.atan2((ty - y) / 0.72f, tx - x);
				hazards.add(new Hazards.Gaze(this, center, move.spread(), move.time(), move.speed(), move.radius(), move.mult()));
				level.blackout = Math.max(level.blackout, 0.6f);
				level.fx.text(x, y - 46, "Who's there?", 0xFFFFE6B0, 1.6f);
				level.game.audio().play("blackout", 0.7f, 1f);
				finish();
			}
			case SOLD -> {
				if (target != null) {
					hazards.add(new Hazards.Sold(target, move.count(), move.time(), move.mult(), move.radius(), move.sprite()));
					level.fx.text(x, y - 56, "SOLD! To you!", 0xFFFFE07A, 1.8f);
				}
				level.game.audio().play("gavel", 0.9f, 1f);
				finish();
			}
			case SWALLOW -> level.game.audio().play("slurp", 0.9f, 1f);
			case COGS -> {
				double base = Math.atan2(ty - y, tx - x);
				for (int i = 0; i < move.count(); i++) {
					double a = base + (i - (move.count() - 1) / 2.0) * 0.75 + level.rng.range(-0.15f, 0.15f);
					float sx = x + (float) Math.cos(a) * (radius + 6);
					float sy = y + (float) Math.sin(a) * (radius + 6) * 0.72f;
					float[] p = level.nearestFree(sx, sy, move.radius());
					hazards.add(new Hazards.Cog(p[0], p[1], (float) Math.cos(a) * move.speed(), (float) Math.sin(a) * move.speed() * 0.8f,
							move.time(), move.mult(), move.radius()));
				}
				level.game.audio().play("cog", 0.8f, 0.8f);
				finish();
			}
			case FOOTSTEPS -> {
				hazards.add(new Hazards.Footsteps(move.time(), move.mult(), move.radius()));
				level.fx.text(x, y - 50, "What if...", 0xFFD8B8FF, 1.8f);
				level.game.audio().play("whisper", 0.8f, 1f);
				finish();
			}
			case RIME -> {
				for (int i = 0; i < move.count(); i++) {
					float px = tx;
					float py = ty;
					if (i > 0) {
						double a = level.rng.range(0f, (float) Math.PI * 2);
						float d = level.rng.range(move.radius() * 1.2f, move.radius() * 2.6f);
						px += (float) Math.cos(a) * d;
						py += (float) Math.sin(a) * d * 0.72f;
					}
					float[] p = level.nearestFree(px, py, 4);
					hazards.add(new Hazards.Rime(p[0], p[1], move.radius(), move.time()));
				}
				level.game.audio().play("rime", 0.8f, 1f);
				finish();
			}
			case SILENCE -> {
				hazards.add(new Hazards.Silence(this, move.time(), move.mult(), move.radius()));
				level.game.audio().play("shh", 0.9f, 1f);
				finish();
			}
			case SUNSPOT -> {
				double a = level.rng.range(0f, (float) Math.PI * 2);
				float[] p = level.nearestFree(tx + (float) Math.cos(a) * 56, ty + (float) Math.sin(a) * 40, 6);
				hazards.add(new Hazards.Sunspot(p[0], p[1], move.radius(), move.speed(), move.time(), move.mult()));
				level.blackout = Math.max(level.blackout, 0.6f);
				level.game.audio().play("dawn", 0.7f, 0.8f);
				finish();
			}
			case MIDNIGHT -> midnight(level, tx, ty);
			case FORGET -> {
				if (target != null) {
					hazards.add(new Hazards.Forget(level, target, move.count(), move.time(), move.mult(), move.radius()));
				}
				level.game.audio().play("forget", 0.9f, 1f);
				finish();
			}
			default -> clock = 0;
		}
	}

	private void act(Level level, Hero target, float dt) {
		clock += dt;
		switch (move.kind()) {
			case SPIRAL -> {
				spin += move.spread() * dt;
				if (clock >= 0.13f) {
					clock -= 0.13f;
					for (int a = 0; a < move.count(); a++) {
						double ang = spin + a * Math.PI * 2 / move.count();
						shoot(level, ang, move.speed(), move.sprite());
					}
				}
				if (stateTime > move.time()) {
					finish();
				}
			}
			case FAN -> {
				int volleys = Math.max(1, (int) move.radius());
				if (clock >= 0.32f || step == 0) {
					clock = 0;
					if (target != null) {
						double base = Math.atan2(target.y - y, target.x - x);
						double spread = Math.toRadians(move.spread());
						for (int i = 0; i < move.count(); i++) {
							double f = move.count() == 1 ? 0 : i / (double) (move.count() - 1) - 0.5;
							shoot(level, base + f * spread, move.speed(), move.sprite());
						}
					}
					step++;
				}
				if (step >= volleys) {
					finish();
				}
			}
			case SLAM -> {
				if (clock >= 0.38f || step == 0) {
					clock = 0;
					if (target != null) {
						circle(target.x, target.y, move.radius(), move.time(), move.mult(), 0, "");
					}
					step++;
				}
				if (step >= move.count()) {
					finish();
				}
			}
			case SWEEP -> {
				spin += move.spread() * dt;
				if (clock >= 0.08f) {
					clock -= 0.08f;
					for (int a = 0; a < move.count(); a++) {
						double ang = spin + a * Math.PI * 2 / move.count();
						for (int k = 1; k <= 7; k++) {
							float bx = x + (float) Math.cos(ang) * (8 + k * 12);
							float by = y + (float) Math.sin(ang) * (8 + k * 12) * 0.75f;
							level.add(Projectile.beam(move.sprite(), bx, by, Math.max(1, Math.round(attack() * shotScale())), lvl, 0.11f));
						}
					}
				}
				if (stateTime > move.time()) {
					finish();
				}
			}
			case CHARGE -> {
				float speed = move.speed() * dt;
				float ox = x;
				float oy = y;
				boolean moved = level.move(this, dashX * speed, dashY * speed, false);
				dashLeft -= (float) Math.hypot(x - ox, y - oy);
				if ((int) (stateTime * 30) % 2 == 0) {
					level.fx.dust(x, y);
				}
				if (!moved || dashLeft <= 0) {
					level.camera.shake(moved ? 1.5f : 3.5f);
					if (!moved) {
						level.game.audio().play("slam", 0.6f, 1.1f);
						shootRing(level, 8, 0, 70, bullet);
					}
					step++;
					if (step >= move.count()) {
						finish();
					} else {
						Hero t = nearestHero(level);
						if (t != null) {
							aimDash(t);
						}
						dashLeft = 190;
						dashHit = false;
						set(State.WINDUP);
						stateTime = 0.2f;
					}
				}
			}
			case LEAP -> {
				float t = Math.min(1, stateTime / move.time());
				x = leapFromX + (leapToX - leapFromX) * t;
				y = leapFromY + (leapToY - leapFromY) * t;
				z = (float) Math.sin(t * Math.PI) * 46;
				invulnerable = 0.2f;
				if (t >= 1) {
					z = 0;
					finish();
				}
			}
			case TELEPORT -> {
				invulnerable = 0.2f;
				if (clock < 0.35f) {
					fade = 1 - clock / 0.35f;
				} else if (step == 0) {
					step = 1;
					float ang = level.rng.range(0f, (float) Math.PI * 2);
					float d = level.rng.range(30f, 70f);
					float[] p = level.nearestFree(homeX + (float) Math.cos(ang) * d * 1.3f, homeY + (float) Math.sin(ang) * d * 0.8f, radius);
					x = prevX = p[0];
					y = prevY = p[1];
					level.fx.poof(x, y - 10, 0xFFE8E0FF);
				} else {
					fade = Math.min(1, (clock - 0.35f) / 0.3f);
					if (fade >= 1) {
						finish();
					}
				}
			}
			case TOLL -> {
				if (clock >= move.time() && step < move.count()) {
					clock = 0;
					step++;
					hazards.add(new Hazards.Toll(x, y, move.speed(), move.radius(), move.mult()));
					level.fx.ring(x, y - 20, 14, 0xFFFFE6A0);
					level.camera.shake(2);
					level.game.audio().play("bell_toll", 0.75f, 1.08f - step * 0.05f);
				}
				if (step >= move.count() && clock > 0.45f) {
					finish();
				}
			}
			case REAP -> {
				if (clock >= move.time()) {
					// the blades come round, and the whole engine lurches after them
					kbX += (float) Math.cos(reapAim) * 150;
					kbY += (float) Math.sin(reapAim) * 150 * 0.72f;
					step++;
					clock = 0;
					if (step >= move.count()) {
						finish();
					} else {
						reapMark(nearestHero(level));
					}
				}
			}
			case DIVE -> tickDive(level, target, dt);
			case GUARD -> {
				if (target != null) {
					// the shield follows you round, slowly
					float want = (float) Math.atan2(target.y - y, target.x - x);
					float have = (float) Math.atan2(guardY, guardX);
					float turn = (float) Math.atan2(Math.sin(want - have), Math.cos(want - have));
					have += Math.max(-0.9f * dt, Math.min(0.9f * dt, turn));
					guardX = (float) Math.cos(have);
					guardY = (float) Math.sin(have);
				}
				if (stateTime > move.time()) {
					finish();
				}
			}
			case REWIND -> {
				if (stateTime >= move.time()) {
					for (Entity e : level.entities) {
						if (e instanceof Projectile p && p.source == this) {
							p.rewind();
						}
					}
					level.fx.ring(x, y - 16, 46, 0xFFA8F0E8);
					level.game.audio().play("rewind", 0.9f, 1f);
					finish();
				}
			}
			case HOWL -> {
				if (stateTime > move.time() + 0.3f) {
					finish();
				}
			}
			case SWALLOW -> swallow(level, dt);
			case MIDNIGHT -> {
				if (stateTime > move.time() + 12 * 0.16f + 0.5f) {
					finish();
				}
			}
			default -> finish();
		}
	}

	private void finish() {
		set(State.RECOVER);
		recoverFor = 0.45f;
		fade = 1;
	}

	/** Knocked off balance: no moves for a while. */
	void stagger(Level level, float seconds) {
		if (state == State.DYING || state == State.SHOUT || state == State.INTRO) {
			return;
		}
		marks.removeIf(m -> m.shape == Shape.LINE);
		under = false;
		fade = 1;
		z = 0;
		set(State.RECOVER);
		recoverFor = seconds;
		level.fx.text(x, y - 46, "Staggered!", 0xFFFFE07A, 1.2f);
	}

	/**
	 * How hard one bullet hits next to a slam or a charge. The thick patterns (spirals,
	 * sweeps) put out far more of them, so each one stings less.
	 */
	private float shotScale() {
		if (move == null) {
			return 0.9f;
		}
		return switch (move.kind()) {
			case SPIRAL, SWEEP -> 0.72f;
			default -> 0.9f;
		};
	}

	private void shoot(Level level, float ox, float oy, double ang, float speed, String sprite) {
		float vx = (float) Math.cos(ang) * speed;
		float vy = (float) Math.sin(ang) * speed * 0.8f;
		int power = Math.max(1, Math.round(attack() * shotScale()));
		Projectile p = Projectile.bossShot(sprite, ox + vx * 0.08f, oy + vy * 0.08f, 10, vx, vy, power, lvl, 5f);
		p.source = this;
		level.add(p);
	}

	private void shoot(Level level, double ang, float speed, String sprite) {
		shoot(level, x, y, ang, speed, sprite);
	}

	/**
	 * A row of bullets across the way to the target, all flying the same way. Somewhere in
	 * the row a few are missing, and that is where you want to be standing.
	 */
	private void curtain(Level level, float tx, float ty) {
		double aim = Math.atan2(ty - y, tx - x);
		float ax = (float) Math.cos(aim);
		float ay = (float) Math.sin(aim);
		int count = move.count();
		int gap = Math.max(1, (int) move.spread());
		int skipFrom = 1 + level.rng.nextInt(Math.max(1, count - gap - 1));
		float spacing = 11;
		float vx = ax * move.speed();
		float vy = ay * move.speed() * 0.8f;
		int power = Math.max(1, Math.round(attack() * shotScale()));
		for (int i = 0; i < count; i++) {
			if (i >= skipFrom && i < skipFrom + gap) {
				continue;
			}
			float off = (i - (count - 1) / 2f) * spacing;
			// the row stands sideways to the aim, a step in front of the boss
			float bx = x + ax * 14 - ay * off;
			float by = y + ay * 10 + ax * off * 0.8f;
			Projectile p = Projectile.bossShot(move.sprite(), bx, by, 10, vx, vy, power, lvl, 5f);
			p.source = this;
			level.add(p);
		}
		level.game.audio().play("boss_shot", 0.6f, 0.85f);
	}

	private void shootRing(Level level, int count, int gap, float speed, String sprite) {
		ringFrom(level, x, y, count, gap, speed, sprite);
	}

	/** A ring of shots from anywhere, with a gap of "gap" missing ones somewhere in it. */
	void ringFrom(Level level, float ox, float oy, int count, int gap, float speed, String sprite) {
		int skipFrom = gap > 0 ? level.rng.nextInt(count) : -1;
		for (int i = 0; i < count; i++) {
			if (gap > 0 && Math.floorMod(i - skipFrom, count) < gap) {
				continue;
			}
			shoot(level, ox, oy, spin + i * Math.PI * 2 / count, speed, sprite);
		}
		spin += 0.31f;
		level.game.audio().play("boss_shot", 0.5f, level.rng.range(0.95f, 1.05f));
	}

	Mark circle(float cx, float cy, float r, float delay, float mult, int ring, String sprite) {
		Mark m = new Mark();
		m.x = cx;
		m.y = cy;
		m.r = r;
		m.max = delay;
		m.mult = mult;
		m.ring = ring;
		m.sprite = sprite;
		marks.add(m);
		return m;
	}

	/** Hurts a hero from somewhere that isn't the boss itself (a pool, a key, a stroke of the bell). */
	boolean hurtAt(Level level, Hero h, float fromX, float fromY, float mult, float knock) {
		Damage.Hit hit = Damage.roll(attack(), mult, h.defense(), lvl, 0, level.rng);
		float dx = h.x - fromX;
		float dy = h.y - fromY;
		float d = Math.max(1, (float) Math.hypot(dx, dy));
		return h.hurt(level, hit.amount(), dx / d * knock, dy / d * knock * 0.75f, false);
	}

	// --- the signature moves --------------------------------------------------------

	private void reapMark(Hero target) {
		reapAim = target == null ? (float) (Math.PI / 2) : (float) Math.atan2((target.y - y) / 0.72f, target.x - x);
		Mark m = new Mark();
		m.shape = Shape.WEDGE;
		m.x = x;
		m.y = y;
		m.r = move.radius();
		m.aim = reapAim;
		m.half = (float) Math.toRadians(move.spread() / 2);
		m.max = move.time();
		m.mult = move.mult();
		marks.add(m);
	}

	private void spinWebs(Level level, float tx, float ty) {
		for (int i = 0; i < move.count(); i++) {
			double a = level.rng.range(0f, (float) Math.PI);
			float ox = tx + level.rng.range(-18f, 18f);
			float oy = ty + level.rng.range(-14f, 14f);
			float[] one = reach(level, ox, oy, (float) Math.cos(a), (float) Math.sin(a) * 0.75f);
			float[] two = reach(level, ox, oy, (float) -Math.cos(a), (float) -Math.sin(a) * 0.75f);
			hazards.add(new Hazards.Web(one[0], one[1], two[0], two[1], move.time()));
		}
		// never more than a tangle's worth at once; the oldest give way first
		int webs = 0;
		for (int i = hazards.size() - 1; i >= 0; i--) {
			if (hazards.get(i) instanceof Hazards.Web w && ++webs > 9) {
				w.done = true;
			}
		}
		level.game.audio().play("vey_hiss", 0.6f, 1.2f);
	}

	/** How far from (x, y) a thread can run in a direction before it meets a wall. */
	private static float[] reach(Level level, float x, float y, float dx, float dy) {
		float px = x;
		float py = y;
		for (int i = 0; i < 40; i++) {
			float nx = px + dx * 4;
			float ny = py + dy * 4;
			if (level.blocked(nx, ny, 1, true)) {
				break;
			}
			px = nx;
			py = ny;
		}
		return new float[] {px, py};
	}

	/** Every other square of floor goes white hot, then the others. */
	private void plates(Level level) {
		int parity = level.rng.nextInt(2);
		for (int w = 0; w < move.count(); w++) {
			int p = (parity + w) % 2;
			float delay = move.time() + w * (move.time() + 0.35f);
			for (int ty = 0; ty + 1 < level.th; ty += 2) {
				for (int tx = 0; tx + 1 < level.tw; tx += 2) {
					if (((tx / 2 + ty / 2) & 1) != p) {
						continue;
					}
					float cx = tx * Level.T + Level.T;
					float cy = ty * Level.T + Level.T;
					if (level.blocked(cx, cy, 5, false)) {
						continue;
					}
					Mark m = new Mark();
					m.shape = Shape.RECT;
					m.x = cx;
					m.y = cy;
					m.hw = 15;
					m.hh = 15;
					m.max = delay;
					m.mult = move.mult();
					m.quiet = true;
					marks.add(m);
				}
			}
		}
		level.game.audio().play("forge_wake", 0.7f, 1.1f);
	}

	private void tickDive(Level level, Hero target, float dt) {
		switch (dive) {
			case 0 -> {
				// sinking
				fade = Math.max(0, 1 - clock / 0.4f);
				if (clock >= 0.4f) {
					under = true;
					dive = 1;
					clock = 0;
					level.fx.splash(x, y, 0xFF9AC090);
					level.game.audio().play("dive", 0.8f, 0.8f);
				}
			}
			case 1 -> {
				// following under the water, the bubbles giving it away
				if (target != null) {
					float dx = target.x - x;
					float dy = target.y - y;
					float d = (float) Math.hypot(dx, dy);
					if (d > 3) {
						level.move(this, dx / d * move.speed() * dt, dy / d * move.speed() * dt, true);
					}
				}
				if ((int) (clock * 10) != (int) ((clock - dt) * 10)) {
					level.fx.puff(x + level.rng.range(-6f, 6f), y - 1, 0xFFB8E0C8);
				}
				if (clock >= move.time()) {
					circle(x, y, move.radius(), 0.7f, move.mult(), 10, move.sprite());
					dive = 2;
					clock = 0;
				}
			}
			case 2 -> {
				if (clock >= 0.7f) {
					under = false;
					dive = 3;
					clock = 0;
					level.fx.splash(x, y, 0xFF9AC090);
					level.camera.shake(4);
				}
			}
			default -> {
				fade = Math.min(1, clock / 0.25f);
				if (clock >= 0.5f) {
					step++;
					if (step >= move.count()) {
						finish();
					} else {
						dive = 0;
						clock = 0;
					}
				}
			}
		}
	}

	private void lightLamps(Level level) {
		lamps.clear();
		EnemyDef def = Enemies.get(move.extra());
		double a0 = level.rng.range(0f, (float) Math.PI * 2);
		for (int i = 0; i < move.count(); i++) {
			// round about where he keeps to, a short run from one to the next
			double a = a0 + i * Math.PI * 2 / move.count();
			float[] p = level.nearestFree(homeX + (float) Math.cos(a) * 84, homeY + 16 + (float) Math.sin(a) * 58, def.radius() + 2);
			BossLamp lamp = new BossLamp(def, Math.max(1, lvl - 2), p[0], p[1], this, move.sprite(), move.time(), move.speed());
			lamps.add(lamp);
			level.add(lamp);
			level.fx.poof(p[0], p[1] - 12, 0xFFFFE07A);
		}
		level.fx.text(x, y - 48, "Every lamp, lit.", 0xFFFFE07A, 1.8f);
		level.game.audio().play("relight", 0.9f, 1f);
	}

	/** True while any of Vigil's lamps still burns. */
	public boolean shielded() {
		for (Enemy l : lamps) {
			if (!l.dead() && !l.removed) {
				return true;
			}
		}
		return false;
	}

	void lampOut(Level level) {
		if (!shielded()) {
			level.fx.text(x, y - 56, "The light gutters!", 0xFFFFE6B0, 1.8f);
			level.game.audio().play("boss_roar", 0.7f, 1.2f);
			stagger(level, 1.6f);
		}
	}

	private void mirage(Level level, Hero target) {
		if (target == null) {
			finish();
			return;
		}
		int n = move.count() + 1;
		int real = level.rng.nextInt(n);
		double a0 = level.rng.range(0f, (float) Math.PI * 2);
		EnemyDef def = Enemies.get("mirage");
		for (int i = 0; i < n; i++) {
			double a = a0 + i * Math.PI * 2 / n;
			float[] p = level.nearestFree(target.x + (float) Math.cos(a) * 76, target.y + (float) Math.sin(a) * 54, radius);
			level.fx.poof(p[0], p[1] - 12, 0xFFDCE6F0);
			if (i == real) {
				x = prevX = p[0];
				y = prevY = p[1];
			} else {
				level.add(new Decoy(def, this, p[0], p[1], move.speed()));
			}
		}
		level.game.audio().play("stag_call", 0.8f, 1.15f);
		// and now every one of them charges
		move = new Move(Move.Kind.CHARGE, 1, move.speed(), 0, 0, 0, move.mult(), "", "");
		step = 0;
		set(State.WINDUP);
		aimDash(target);
	}

	/** Lady Talon's eyes found someone: she drops everything and dives. */
	void pounce(Level level, Hero h, float speed, float mult) {
		if (state == State.DYING || state == State.SHOUT || state == State.INTRO) {
			return;
		}
		marks.removeIf(m -> m.shape == Shape.LINE);
		fade = 1;
		z = 0;
		move = new Move(Move.Kind.CHARGE, 1, speed, 0, 0, 0, mult, "", "");
		step = 0;
		clock = 0;
		set(State.WINDUP);
		stateTime = 0.4f;
		aimDash(h);
		level.fx.text(h.x, h.y - 36, "!", 0xFFFF6050, 1f);
		level.game.audio().play("screech", 0.9f, 1f);
	}

	private void plantCrystals(Level level, float tx, float ty) {
		int have = 0;
		for (Hazard h : hazards) {
			if (h instanceof Hazards.Crystal) {
				have++;
			}
		}
		for (int i = 0; i < move.count() && have < 12; i++) {
			double a = level.rng.range(0f, (float) Math.PI * 2);
			float d = level.rng.range(34f, 104f);
			float[] p = level.nearestFree(tx + (float) Math.cos(a) * d, ty + (float) Math.sin(a) * d * 0.72f, 5);
			if (heroNear(level, p[0], p[1], 20)) {
				continue;
			}
			hazards.add(new Hazards.Crystal(p[0], p[1], move.mult(), move.sprite()));
			have++;
		}
		level.game.audio().play("crystal", 0.7f, 1f);
	}

	private static boolean heroNear(Level level, float px, float py, float r) {
		for (Entity e : level.entities) {
			if (e instanceof Hero h && !h.down() && Math.hypot(h.x - px, h.y - py) < r) {
				return true;
			}
		}
		return false;
	}

	private void plantKeys(Level level, float tx, float ty) {
		for (int i = 0; i < move.count(); i++) {
			float kx = tx;
			float ky = ty;
			if (i == 0) {
				kx += level.rng.range(-10f, 10f);
				ky += level.rng.range(-8f, 8f);
			} else {
				double a = level.rng.range(0f, (float) Math.PI * 2);
				float d = level.rng.range(30f, 110f);
				kx += (float) Math.cos(a) * d;
				ky += (float) Math.sin(a) * d * 0.72f;
			}
			float[] p = level.nearestFree(kx, ky, 4);
			// keys sit in the middle of a floor tile, so the blasts run along the rows
			float cx = (float) Math.floor(p[0] / Level.T) * Level.T + Level.T / 2f;
			float cy = (float) Math.floor(p[1] / Level.T) * Level.T + Level.T / 2f;
			hazards.add(new Hazards.Key(cx, cy, move.radius(), move.time() + i * 0.22f, move.mult(), move.sprite()));
		}
		level.game.audio().play("keys", 0.8f, 1f);
	}

	private void feast(Level level) {
		EnemyDef def = Enemies.get(move.extra());
		for (int i = 0; i < move.count(); i++) {
			// they come in from the edges of the room, so there's time to catch them
			int side = level.rng.nextInt(4);
			float ex = switch (side) {
				case 0 -> 40;
				case 1 -> level.pw - 40;
				default -> level.rng.range(48f, level.pw - 48f);
			};
			float ey = switch (side) {
				case 2 -> 44;
				case 3 -> level.ph - 40;
				default -> level.rng.range(44f, level.ph - 44f);
			};
			float[] p = level.nearestFree(ex, ey, def.radius());
			Morsel m = new Morsel(def, Math.max(1, lvl - 4), p[0], p[1], this);
			supper.add(m);
			level.add(m);
			level.fx.poof(p[0], p[1] - 6, 0xFFF0D8A0);
		}
		level.fx.text(x, y - 48, "DINNER!", 0xFFFFE07A, 1.6f);
		level.game.audio().play("feast_bell", 0.9f, 1f);
	}

	/** A morsel made it to the table. */
	void eat(Level level, Enemy morsel) {
		fed = Math.min(4, fed + 1);
		int gain = Math.max(1, Math.round(maxHp * 0.03f));
		hp = Math.min(maxHp, hp + gain);
		level.fx.healBurst(x, y - 22, gain);
		level.fx.text(x, y - 50, "CHOMP", 0xFFFFC080, 1f);
		level.game.audio().play("chomp", 0.9f, level.rng.range(0.9f, 1.05f));
	}

	private void scribble(Level level) {
		int[][] dirs = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};
		for (int s = 0; s < move.count(); s++) {
			int tx0 = 3 + level.rng.nextInt(Math.max(1, level.tw - 6));
			int ty0 = 3 + level.rng.nextInt(Math.max(1, level.th - 6));
			int[] d = dirs[level.rng.nextInt(dirs.length)];
			int len = 4 + level.rng.nextInt(3);
			List<Integer> tiles = new ArrayList<>();
			for (int k = 0; k < len; k++) {
				int tx = tx0 + d[0] * k;
				int ty = ty0 + d[1] * k;
				if (tx < 1 || ty < 2 || tx >= level.tw - 1 || ty >= level.th - 1) {
					break;
				}
				float cx = tx * Level.T + Level.T / 2f;
				float cy = ty * Level.T + Level.T / 2f;
				if (level.blocked(cx, cy, 2, false) || heroNear(level, cx, cy, 26) || Math.hypot(cx - x, cy - y) < radius + 18) {
					continue;
				}
				tiles.add(tx);
				tiles.add(ty);
			}
			if (!tiles.isEmpty()) {
				int[] arr = new int[tiles.size()];
				for (int i = 0; i < arr.length; i++) {
					arr[i] = tiles.get(i);
				}
				hazards.add(new Hazards.Ink(arr, move.time()));
			}
		}
		level.game.audio().play("scribble", 0.9f, 1f);
	}

	private void stampede(Level level, float ty) {
		int lanes = Math.max(3, level.ph / Hazards.Stampede.LANE);
		boolean[] trample = new boolean[lanes];
		java.util.Arrays.fill(trample, true);
		int mine = Math.max(1, Math.min(lanes - 2, (int) (ty / Hazards.Stampede.LANE)));
		// one empty lane close enough to reach, the rest of the gaps anywhere
		trample[Math.max(1, Math.min(lanes - 2, mine + level.rng.nextInt(5) - 2))] = false;
		for (int k = 1; k < Math.max(1, (int) move.spread()); k++) {
			trample[1 + level.rng.nextInt(lanes - 2)] = false;
		}
		int dir = level.rng.chance(0.5) ? 1 : -1;
		hazards.add(new Hazards.Stampede(trample, dir, move.speed(), move.time(), move.mult()));
		level.fx.text(x, y - 48, "Hear them coming?", 0xFFD8C8FF, 1.6f);
		level.game.audio().play("boss_roar", 0.6f, 1.3f);
	}

	private void swallow(Level level, float dt) {
		for (Entity e : level.entities) {
			if (e instanceof Hero h && !h.down()) {
				float dx = x - h.x;
				float dy = y - h.y;
				float d = Math.max(1, (float) Math.hypot(dx, dy));
				if (d < radius + h.radius + 4) {
					if (h.invulnerable <= 0 && hurtAt(level, h, x, y, move.mult(), 330)) {
						// chewed, and spat back out
						h.rooted = Math.max(h.rooted, 0.3f);
						level.fx.splash(h.x, h.y - 6, 0xFF9AD05A);
						level.game.audio().play("chomp", 0.9f, 0.8f);
					}
				} else {
					float pull = move.speed() * (0.35f + 0.65f * Math.max(0, 1 - d / 240f));
					level.move(h, dx / d * pull * dt, dy / d * pull * dt, false);
				}
			}
		}
		if (stateTime > move.time()) {
			finish();
		}
	}

	private void midnight(Level level, float cx, float cy) {
		float ring = 64;
		for (int i = 0; i < 12; i++) {
			// twelve o'clock first, then round the face the way the hands go
			double a = -Math.PI / 2 + i * Math.PI / 6;
			float mx = cx + (float) Math.cos(a) * ring;
			float my = cy + (float) Math.sin(a) * ring * 0.72f;
			Mark m = circle(mx, my, move.radius(), move.time() + i * 0.16f, move.mult(), 0, "");
			m.label = Integer.toString(i == 0 ? 12 : i);
			m.quiet = true;
		}
		circle(cx, cy, move.radius() * 1.6f, move.time() + 12 * 0.16f + 0.25f, move.mult() * 1.2f, 12, bullet);
		level.fx.text(x, y - 50, "Midnight.", 0xFFD8D0FF, 1.8f);
		level.game.audio().play("bell_toll", 0.8f, 0.7f);
	}

	// --- being hit ------------------------------------------------------------------

	private boolean guarding() {
		return state == State.ACT && move != null && move.kind() == Move.Kind.GUARD;
	}

	@Override
	public boolean hurt(Level level, int amount, float knockX, float knockY, boolean crit) {
		if (under) {
			return false;
		}
		if (guarding()) {
			float k = (float) Math.hypot(knockX, knockY);
			if (k > 0.001f) {
				float facing = (knockX * guardX + knockY * guardY) / k;
				if (facing < -0.35f) {
					// straight into the shield: it rings, and he answers
					block(level, -knockX / k, -knockY / k);
					return false;
				}
				amount = Math.round(amount * 1.5f);
				level.game.audio().play("clang", 0.9f, 0.6f);
				level.fx.text(x, y - 46, "Guard broken!", 0xFFFFE07A, 1.2f);
				set(State.RECOVER);
				recoverFor = 1.2f;
			}
		}
		if (shielded()) {
			amount = Math.max(1, Math.round(amount * 0.25f));
			level.fx.sparks(x, y - 16, 3, 0xFFFFE07A);
		}
		boolean hit = super.hurt(level, amount, knockX, knockY, crit);
		if (hit) {
			for (int i = 0; i < hazards.size(); i++) {
				hazards.get(i).bossHit(this, level);
			}
		}
		return hit;
	}

	private void block(Level level, float towardX, float towardY) {
		level.fx.sparks(x + guardX * radius, y - 12 + guardY * radius, 6, 0xFFFFFFFF);
		level.game.audio().play("clang", 0.8f, level.rng.range(1f, 1.2f));
		flash = 0.06f;
		if (riposte <= 0) {
			riposte = 0.4f;
			double base = Math.atan2(towardY, towardX);
			double spread = Math.toRadians(move.spread());
			for (int i = 0; i < move.count(); i++) {
				double f = move.count() == 1 ? 0 : i / (double) (move.count() - 1) - 0.5;
				shoot(level, base + f * spread, move.speed(), move.sprite());
			}
		}
	}

	/** Bumping into a boss hurts; a charging one hurts more. */
	private void touch(Level level) {
		if (contactClock > 0 || z > 8 || state == State.INTRO || fade < 0.5f || under) {
			return;
		}
		boolean charging = state == State.ACT && move != null && move.kind() == Move.Kind.CHARGE;
		for (Entity e : level.entities) {
			if (e instanceof Hero h && !h.down() && distTo(h) < radius + h.radius) {
				if (charging && dashHit) {
					continue;
				}
				// brushing past a boss stings; being run over by a charge hurts
				hit(level, h, charging ? move.mult() : 0.5f, charging ? 220 : 140);
				contactClock = 0.5f;
				dashHit |= charging;
			}
		}
	}

	private void checkStage(Level level) {
		if (stage + 1 >= bd.stages().size() || state == State.SHOUT) {
			return;
		}
		Stage next = bd.stages().get(stage + 1);
		if (hp > maxHp * next.below()) {
			return;
		}
		stage++;
		opener = true;
		lastMove = -1;
		marks.removeIf(m -> m.shape == Shape.LINE);
		fade = 1;
		z = 0;
		under = false;
		set(State.SHOUT);
		level.fx.ring(x, y - 10, 70, 0xFFFFE07A);
		level.camera.shake(5);
		level.hitstop = 8;
		level.game.audio().play("boss_roar", 0.8f, 1f);
		if (!next.shout().isEmpty()) {
			level.fx.text(x, y - 40, next.shout(), 0xFFFFE6B0, 2.6f);
		}
	}

	@Override
	protected void onHurt(Level level, int amount, boolean crit) {
		// bosses don't flinch
	}

	@Override
	protected void onDeath(Level level) {
		set(State.DYING);
		marks.clear();
		hazards.clear();
		under = false;
		z = 0;
		fade = 1;
		level.hitstop = 14;
		level.camera.shake(6);
		level.game.audio().play("boss_hit_final", 0.9f, 1f);
		// knock every minion out with it
		for (Entity e : level.entities) {
			if (e instanceof Enemy en && en != this && !en.dead()) {
				en.hurt(level, en.hp + 1, 0, 0, false);
			}
		}
	}

	// --- marks and hazards ----------------------------------------------------------

	private void tickHazards(Level level, float dt) {
		// hazards may add marks or more hazards while they tick, so walk by index
		for (int i = 0; i < hazards.size(); i++) {
			Hazard h = hazards.get(i);
			if (!h.done) {
				h.tick(this, level, dt);
			}
		}
		hazards.removeIf(h -> h.done);
	}

	private void tickMarks(Level level, float dt) {
		for (int i = marks.size() - 1; i >= 0; i--) {
			Mark m = marks.get(i);
			m.t += dt;
			if (m.t < m.max) {
				continue;
			}
			marks.remove(i);
			if (m.shape == Shape.LINE || m.mult <= 0) {
				continue;
			}
			land(level, m);
		}
	}

	private void land(Level level, Mark m) {
		switch (m.shape) {
			case RECT -> level.fx.sparks(m.x, m.y - 2, 2, 0xFFFFE6B0);
			case WEDGE -> {
				for (int k = -2; k <= 2; k++) {
					double a = m.aim + k * m.half / 2.5f;
					level.fx.dust(m.x + (float) Math.cos(a) * m.r * 0.7f, m.y + (float) Math.sin(a) * m.r * 0.5f);
				}
			}
			default -> {
				if (!m.quiet || !m.label.isEmpty()) {
					level.fx.ring(m.x, m.y - 2, m.r, 0xFFFFB070);
				}
				level.fx.dust(m.x, m.y);
			}
		}
		if (boomClock <= 0) {
			boomClock = 0.1f;
			level.camera.shake(m.quiet ? 1.5f : Math.min(4, Math.max(m.r, m.hw) / 9));
			level.game.audio().play(m.shape == Shape.WEDGE ? "reap" : !m.label.isEmpty() ? "chime" : "slam", m.quiet ? 0.4f : 0.55f,
					level.rng.range(0.9f, 1.1f));
		}
		for (Entity e : level.entities) {
			if (e instanceof Hero h && !h.down() && m.covers(h.x, h.y, h.radius * 0.6f)) {
				float fromX = m.shape == Shape.RECT ? h.x : m.x;
				float fromY = m.shape == Shape.RECT ? h.y - 1 : m.y;
				if (hurtAt(level, h, fromX, fromY, m.mult, m.shape == Shape.WEDGE ? 220 : 150) && m.hold > 0) {
					h.rooted = Math.max(h.rooted, m.hold);
				}
			}
		}
		if (m.ring > 0) {
			ringFrom(level, m.x, m.y, m.ring, 0, 80, m.sprite.isEmpty() ? bullet : m.sprite);
		}
	}

	/**
	 * The centre and radius {x, y, r} of a danger about to land on (px, py), or null.
	 * The partner's head and the auto fighter use it to step out of the red in time.
	 */
	public float[] dangerAt(float px, float py, float pad) {
		for (Mark m : marks) {
			if (m.shape != Shape.LINE && m.mult <= 0 || !m.covers(px, py, pad)) {
				continue;
			}
			return switch (m.shape) {
				case LINE -> {
					float lx = m.x2 - m.x;
					float ly = m.y2 - m.y;
					float len2 = lx * lx + ly * ly;
					float t = len2 <= 0 ? 0 : Math.max(0, Math.min(1, ((px - m.x) * lx + (py - m.y) * ly) / len2));
					yield new float[] {m.x + lx * t, m.y + ly * t, 7};
				}
				case RECT -> new float[] {m.x, m.y, m.hw};
				case WEDGE -> new float[] {m.x + (float) Math.cos(m.aim) * m.r * 0.5f, m.y + (float) Math.sin(m.aim) * m.r * 0.36f, m.r * 0.5f};
				default -> new float[] {m.x, m.y, m.r};
			};
		}
		for (Hazard h : hazards) {
			float[] d = h.danger(px, py, pad);
			if (d != null) {
				return d;
			}
		}
		return null;
	}

	/**
	 * Which way to walk from (px, py) to get clear of everything about to land, as {dx, dy};
	 * null when it's already safe there. Looks for the nearest safe spot within a few steps.
	 */
	public float[] escape(Level level, float px, float py, float r) {
		float[] here = dangerAt(px, py, r + 2);
		if (here == null) {
			return null;
		}
		float bestD = Float.MAX_VALUE;
		float bx = px - here[0];
		float by = py - here[1];
		for (int k = 0; k < 16; k++) {
			double a = Math.PI * 2 * k / 16;
			for (float dist = 16; dist <= 80; dist += 16) {
				float tx = px + (float) Math.cos(a) * dist;
				float ty = py + (float) Math.sin(a) * dist;
				if (level.blocked(tx, ty, r, false)) {
					break;
				}
				if (dangerAt(tx, ty, r + 2) != null) {
					continue;
				}
				if (dist < bestD) {
					bestD = dist;
					bx = tx - px;
					by = ty - py;
				}
				break;
			}
		}
		if (Math.abs(bx) + Math.abs(by) < 0.5f) {
			bx = 1;
		}
		return new float[] {bx, by};
	}

	/** What a sensible player would do right now about this boss's own tricks, or null. */
	public Advice advice(Hero h) {
		if (state == State.DYING) {
			return null;
		}
		if (under && distTo(h) < 64) {
			return new Advice(h.x - x, h.y - y, false, false, Advice.Focus.ANY);
		}
		if (state == State.ACT && move != null && move.kind() == Move.Kind.SWALLOW) {
			return new Advice(h.x - x, h.y - y, distTo(h) < radius + 26, false, Advice.Focus.ANY);
		}
		if (guarding()) {
			// round the side, then strike from behind
			float rx = h.x - x;
			float ry = h.y - y;
			boolean front = rx * guardX + ry * guardY > 0;
			float side = rx * -guardY + ry * guardX >= 0 ? 1 : -1;
			float wx = front ? x - guardY * side * (radius + 20) : x - guardX * (radius + 10);
			float wy = front ? y + guardX * side * (radius + 16) : y - guardY * (radius + 8);
			if (Math.hypot(wx - h.x, wy - h.y) > 7) {
				return new Advice(wx - h.x, wy - h.y, false, false, Advice.Focus.BOSS);
			}
			return new Advice(0, 0, false, false, Advice.Focus.BOSS);
		}
		for (Hazard hz : hazards) {
			Advice a = hz.advice(this, h);
			if (a != null) {
				return a;
			}
		}
		supper.removeIf(m -> m.dead() || m.removed);
		if (shielded() || !supper.isEmpty()) {
			// the lamps first, or the supper before it reaches the table
			return new Advice(0, 0, false, false, Advice.Focus.ADDS);
		}
		return null;
	}

	/** Winding up any move. Lunges, slams and charges all start with this tell. */
	@Override
	public boolean telegraphing() {
		return state == State.WINDUP;
	}

	/**
	 * While a charge is being aimed or is under way: which way to step to get off its line
	 * from (px, py), as {dx, dy}. Null when no charge is coming that way.
	 */
	public float[] chargeDodge(float px, float py, float pad) {
		boolean aiming = state == State.WINDUP && move != null && move.kind() == Move.Kind.CHARGE;
		boolean going = state == State.ACT && move != null && move.kind() == Move.Kind.CHARGE && dashLeft > 0;
		if (!aiming && !going) {
			return null;
		}
		float rx = px - x;
		float ry = py - y;
		float along = rx * dashX + ry * dashY;
		if (along < -radius || along > 240) {
			return null;
		}
		float side = rx * -dashY + ry * dashX;
		if (Math.abs(side) > radius + pad) {
			return null;
		}
		float sign = side >= 0 ? 1 : -1;
		return new float[] {-dashY * sign, dashX * sign};
	}

	/** True while beams are turning around the boss; standing well back is the safe answer. */
	public boolean sweeping() {
		return state == State.ACT && move != null && move.kind() == Move.Kind.SWEEP;
	}

	/** How many floor warnings are out right now (for tests and the debug overlay). */
	public int warnings() {
		return marks.size();
	}

	/** The move being wound up or carried out right now, or null between moves (for tests). */
	public Move.Kind currentKind() {
		return (state == State.WINDUP || state == State.ACT) && move != null ? move.kind() : null;
	}

	/** How many hazards of its own the boss has out (for tests). */
	public int hazardCount() {
		return hazards.size();
	}

	// --- drawing --------------------------------------------------------------------

	@Override
	public void renderFloor(Canvas g, Level level, float cx, float cy, float alpha) {
		for (Hazard h : hazards) {
			h.floor(g, level, cx, cy, alpha);
		}
		Font font = null;
		for (Mark m : marks) {
			float p = m.progress();
			float sx = m.x - cx;
			float sy = m.y - cy;
			switch (m.shape) {
				case LINE -> Hazards.dots(g, sx, sy, m.x2 - cx, m.y2 - cy, (float) Math.hypot(m.x2 - m.x, m.y2 - m.y) / 9, 0xC0FF6050);
				case RECT -> {
					int heat = ((int) (30 + 90 * p) << 24) | (p > 0.75f ? 0xFFF0C0 : 0xFF5030);
					g.rect(g.snap(sx - m.hw), g.snap(sy - m.hh), Math.round(m.hw * 2), Math.round(m.hh * 2), heat);
					g.frame(g.snap(sx - m.hw), g.snap(sy - m.hh), Math.round(m.hw * 2), Math.round(m.hh * 2), 0xA0FF7050);
				}
				case WEDGE -> {
					wedge(g, sx, sy, m.r, m.aim, m.half, ((int) (40 + 70 * p) << 24) | 0xFF4030);
					wedge(g, sx, sy, m.r * p, m.aim, m.half, 0x50FF8060);
				}
				default -> {
					int fill = ((int) (40 + 60 * p) << 24) | 0xFF4030;
					disc(g, sx, sy, m.r, fill);
					disc(g, sx, sy, m.r * p, 0x60FF8060);
					ellipse(g, sx, sy, m.r, 0xD0FF7050);
					if (!m.label.isEmpty()) {
						if (font == null) {
							font = level.game.font();
						}
						font.centered(g, m.label, sx, g.snap(sy - m.r * 0.72f - 9), 0xE0FFE6C0);
					}
				}
			}
		}
		if (state == State.ACT && move != null && move.kind() == Move.Kind.SWALLOW) {
			drawInhale(g, lerpX(alpha) - cx, lerpY(alpha) - cy, stateTime);
		}
	}

	/** Air rushing into the Gulp's mouth: streaks sliding inward from all round. */
	private static void drawInhale(Canvas g, float sx, float sy, float t) {
		for (int i = 0; i < 22; i++) {
			double a = i * Math.PI * 2 / 22 + i * 0.4;
			float d = 150 - ((t * 170 + i * 41) % 132);
			float x1 = sx + (float) Math.cos(a) * d;
			float y1 = sy - 20 + (float) Math.sin(a) * d * 0.72f;
			float x2 = sx + (float) Math.cos(a) * (d - 9);
			float y2 = sy - 20 + (float) Math.sin(a) * (d - 9) * 0.72f;
			Hazards.dots(g, x1, y1, x2, y2, 1.5f, Hazards.alpha(0xD8F0B0, 0.25f + 0.5f * (1 - d / 150)));
		}
	}

	@Override
	public void renderLit(Canvas g, Level level, float cx, float cy, float alpha) {
		for (Hazard h : hazards) {
			h.lit(g, level, cx, cy, alpha);
		}
		if (shielded() && state != State.DYING) {
			// a thread of light from every lamp still burning to the keeper
			float bx = lerpX(alpha) - cx;
			float by = lerpY(alpha) - cy - 34;
			for (Enemy l : lamps) {
				if (!l.dead() && !l.removed) {
					float lx = l.x - cx;
					float ly = l.y - cy - 20;
					float shimmer = 0.6f + 0.3f * (float) Math.sin(level.time * 6 + l.x);
					Hazards.dots(g, lx, ly, bx, by, 2, Hazards.alpha(0xFFF6D2, shimmer));
					Hazards.dots(g, lx, ly + 1, bx, by + 1, 2, Hazards.alpha(0xF6B93B, shimmer * 0.8f));
				}
			}
		}
	}

	@Override
	public void renderGround(Canvas g, Level level, float ix, float iy) {
		if (state == State.WINDUP && move != null && move.kind() == Move.Kind.CHARGE) {
			Sprite dot = level.sprite("fx.warn_dot");
			for (int i = 1; i <= 10; i++) {
				g.sprite(dot, g.snap(ix + dashX * i * 17) - 2, g.snap(iy + dashY * i * 17) - 2, 1, 0xD0FF6050);
			}
		}
		if (state == State.DYING && stateTime > 2f) {
			return;
		}
		if (under) {
			// only the water moving gives it away
			float wob = (float) Math.sin(level.time * 7) * 2;
			ellipse(g, ix, iy, radius * 0.9f + wob, 0x90C8F0D0);
			ellipse(g, ix, iy, radius * 0.5f - wob / 2, 0x60C8F0D0);
			return;
		}
		float shrink = 1 - Math.min(0.5f, z / 90f);
		float wide = disguised() ? 11 : Math.min(44, level.game.atlas().get("boss." + bd.id() + ".idle0").w() * 0.36f);
		int soft = (int) (0x26 * fade) << 24;
		shadow(g, ix + 2, iy - 1, wide * shrink, soft);
		shadow(g, ix + 2, iy - 1, wide * shrink * 0.74f, soft);
	}

	/** A flat dark oval under something that stands or floats there. */
	static void shadow(Canvas g, float cx, float cy, float rx, int color) {
		float ry = Math.max(3, rx * 0.34f);
		int rows = (int) Math.ceil(ry);
		for (int i = -rows; i <= rows; i++) {
			float f = i / ry;
			if (f * f < 1) {
				int half = Math.round(rx * (float) Math.sqrt(1 - f * f));
				g.rect(cx - half, cy + i, half * 2, 1, color);
			}
		}
	}

	/** The Wolf at Three wears the hero's shape until there is no point in pretending any more. */
	private boolean disguised() {
		return bd.id().equals("wolf_at_three") && stage < bd.stages().size() - 1;
	}

	/** The boss once more on top of the darkness, faintly, so its shape can be made out anywhere. */
	public void renderAglow(Canvas g, Level level, float ix, float iy, float much) {
		if (under || much <= 0.02f || disguised()) {
			return;
		}
		glowing = Math.min(0.62f, much);
		render(g, level, ix, iy);
		glowing = 1;
	}

	private float glowing = 1;

	@Override
	public void render(Canvas g, Level level, float ix, float iy) {
		if (under) {
			return;
		}
		if (disguised()) {
			renderShadow(g, level, ix, iy);
			return;
		}
		String frame = switch (state) {
			case WINDUP, SHOUT -> "wind";
			case ACT -> move != null && move.kind() == Move.Kind.GUARD ? "wind" : "act";
			default -> still < 0.1f && level.game.atlas().find("boss." + bd.id() + ".walk0") != null
					? "walk" + ((int) (stridden / 7) & 3) : breathing(breath);
		};
		String name = picture(level.game.atlas(), bd.id(), frame, turned);
		Sprite s = level.game.atlas().get(name);
		float jitter = level.calm() ? 0 : state == State.DYING ? (float) Math.sin(stateTime * 97) * 1.4f : state == State.WINDUP ? (float) Math.sin(stateTime * 50) * 0.8f : 0;
		float hover = bd.style() == BossDef.Style.HOVER ? (float) Math.sin(level.time * 2.2f) * 2 + 4 : 0;
		float sx = g.snap(ix + jitter) - s.ox();
		float sy = g.snap(iy - z - hover) - s.oy();
		int alpha = Math.round(255 * fade * (1 - 0.45f * veil));
		if (state == State.DYING) {
			alpha = Math.round(255 * Math.max(0, 1 - Math.max(0, stateTime - 1.6f) / 0.8f));
		} else if (state == State.INTRO) {
			alpha = Math.round(255 * Math.min(1, stateTime / 0.8f));
		}
		alpha = Math.round(alpha * glowing);
		g.sprite(s, sx, sy, 1, (alpha << 24) | 0xFFFFFF);
		boolean blink = state == State.DYING && !level.calm() && (int) (stateTime * 16) % 2 == 0;
		boolean tell = state == State.WINDUP && level.blink(stateTime, 14);
		if ((flash > 0 || blink || tell) && glowing == 1) {
			int c = level.soften(flash > 0 || blink ? 0x90FFFFFF : 0x68FF5040);
			g.sprite(level.game.atlas().get(name + ".flash"), sx, sy, 1, (Math.min(alpha, c >>> 24) << 24) | (c & 0xFFFFFF));
		}
		if (guarding()) {
			drawShield(g, ix, iy - 22 - hover);
		}
	}

	/** The raised guard: an arc of steel in front of him, turning as he turns. */
	private void drawShield(Canvas g, float cx, float cy) {
		double face = Math.atan2(guardY / 0.72f, guardX);
		float r = radius + 14;
		for (int i = -11; i <= 11; i++) {
			double a = face + i * 0.09;
			float px = cx + (float) Math.cos(a) * r;
			float py = cy + (float) Math.sin(a) * r * 0.72f;
			int c = Math.abs(i) > 9 ? 0xA0B6B8C9 : 0xE0E6E8F4;
			g.rect(g.snap(px), g.snap(py), 1, 3, c);
		}
	}

	/**
	 * The Wolf at Three wears the hero's own shape, twice as tall and the colour of a bad
	 * night, with your outfit only just showing through. Its eyes are the only bright thing.
	 */
	private void renderShadow(Canvas g, Level level, float ix, float iy) {
		Hero t = nearestHero(level);
		int face = t == null ? DOWN : Actor.facingOf(t.x - x, t.y - y, DOWN);
		String d = Actor.DIR[face];
		String frame = switch (state) {
			case WINDUP, SHOUT -> "atk" + d + "0";
			case ACT -> "atk" + d + "1";
			default -> "idle" + d + ((int) (stateTime * 2.6f) % 2);
		};
		int alpha = Math.round(255 * fade);
		if (state == State.DYING) {
			alpha = Math.round(255 * Math.max(0, 1 - Math.max(0, stateTime - 1.6f) / 0.8f));
		} else if (state == State.INTRO) {
			alpha = Math.round(255 * Math.min(1, stateTime / 0.8f));
		}
		float jitter = level.calm() ? 0 : state == State.DYING ? (float) Math.sin(stateTime * 97) * 1.4f : state == State.WINDUP ? (float) Math.sin(stateTime * 50) * 0.8f : 0;
		float sx = g.snap(ix + jitter);
		float sy = g.snap(iy - z);
		// your own sword, in a hand that isn't yours: up while it makes up its mind, and round when it has
		float go = state == State.WINDUP || state == State.SHOUT ? 0 : state == State.ACT && stateTime < 0.45f ? Math.min(1, stateTime / 0.18f) : -1;
		double turn = Math.atan2(Actor.dirY(face), Actor.dirX(face)) + (face == LEFT ? -1 : 1) * (2.7 * Math.max(0, go) - 1.45);
		int steel = alpha << 24 | Mth.lerpColor(0xFF000000 | Blades.color(level.game.save().hero.weapon), 0xFF1E1430, 0.6f) & 0xFFFFFF;
		boolean back = Math.sin(turn) < -0.3;
		if (go >= 0 && back) {
			Hero.paintBlade(g, level.game, turn, sx + Actor.dirX(face) * 6, sy - 16 + Actor.dirY(face) * 4, 2, steel, alpha << 24 | 0x4C4260);
		}
		Hero.paintShadow(g, level.game, level.game.save().hero.look, frame, sx, sy, 2, alpha);
		if (go >= 0 && !back) {
			Hero.paintBlade(g, level.game, turn, sx + Actor.dirX(face) * 6, sy - 16 + Actor.dirY(face) * 4, 2, steel, alpha << 24 | 0x4C4260);
		}
		if (face != UP) {
			// two red eyes where the hero's own would be, or one from the side; they glow through the dark
			float ey = sy - 25 + Hero.headY(level.game, frame) * 2;
			int eye = Math.min(alpha, 255) << 24;
			Sprite glow = level.sprite("fx.glow_s");
			for (int ex : face == DOWN ? new int[] {-5, 3} : new int[] {face == LEFT ? -9 : 7}) {
				g.sprite(glow, sx + ex + 1 - glow.w() / 2, ey + 1 - glow.h() / 2, 1, eye >>> 2 & 0xFF000000 | 0xFF3A2A);
				g.rect(sx + ex, ey, 3, 3, eye | 0xE83A2C);
				g.rect(sx + ex + 1, ey, 1, 2, eye | 0xFFC09A);
			}
		}
		boolean blink = state == State.DYING && !level.calm() && (int) (stateTime * 16) % 2 == 0;
		boolean tell = state == State.WINDUP && level.blink(stateTime, 14);
		if (flash > 0 || blink || tell) {
			Hero.paintFlash(g, level.game, frame, sx, sy, 2, level.soften(flash > 0 || blink ? 0xB0FFFFFF : 0x80FF5040));
		}
	}

	/** A filled, squashed circle on the floor, drawn as one strip per pixel row. */
	public static void disc(Canvas g, float cx, float cy, float r, int color) {
		if (r < 1) {
			return;
		}
		float ry = r * 0.72f;
		int rows = (int) Math.ceil(ry);
		// counted from the middle in whole game pixels, so it keeps its shape wherever it lies
		cx = g.snap(cx);
		cy = g.snap(cy);
		for (int i = -rows; i <= rows; i++) {
			float f = i / ry;
			if (f * f > 1) {
				continue;
			}
			int half = Math.round(r * (float) Math.sqrt(1 - f * f));
			g.rect(cx - half, cy + i, half * 2, 1, color);
		}
	}

	static void ellipse(Canvas g, float cx, float cy, float r, int color) {
		float ry = r * 0.72f;
		int steps = Math.max(16, Math.round(r * 1.6f));
		cx = g.snap(cx);
		cy = g.snap(cy);
		for (int i = 0; i < steps; i++) {
			double a = i * Math.PI * 2 / steps;
			g.rect(cx + Math.round(Math.cos(a) * r), cy + Math.round(Math.sin(a) * ry), 1, 1, color);
		}
	}

	/** Narrows a row's span {lo, hi} to the side of an edge (normal nx, ny) where the slice is. */
	private static void clip(float[] lohi, float nx, float ny, float fy) {
		if (Math.abs(nx) < 1e-5f) {
			if (ny * fy < 0) {
				lohi[0] = 1;
				lohi[1] = 0;
			}
		} else if (nx > 0) {
			lohi[0] = Math.max(lohi[0], -ny * fy / nx);
		} else {
			lohi[1] = Math.min(lohi[1], -ny * fy / nx);
		}
	}

	/**
	 * A filled slice of a floor circle facing "aim" (an angle on the unsquashed floor), as
	 * wide as twice "half". Each pixel row is one strip: the slice is the circle cut by two
	 * half-planes, so every row is a single span.
	 */
	static void wedge(Canvas g, float cx, float cy, float r, float aim, float half, int color) {
		if (r < 1) {
			return;
		}
		double a1 = aim - half;
		double a2 = aim + half;
		// inward normals of the two edges
		float n1x = (float) -Math.sin(a1);
		float n1y = (float) Math.cos(a1);
		float n2x = (float) Math.sin(a2);
		float n2y = (float) -Math.cos(a2);
		int rows = (int) Math.ceil(r * 0.72f);
		cx = g.snap(cx);
		cy = g.snap(cy);
		for (int i = -rows; i <= rows; i++) {
			float fy = i / 0.72f;
			if (fy * fy > r * r) {
				continue;
			}
			float span = (float) Math.sqrt(r * r - fy * fy);
			float[] lohi = {-span, span};
			clip(lohi, n1x, n1y, fy);
			clip(lohi, n2x, n2y, fy);
			float lo = lohi[0];
			float hi = lohi[1];
			if (lo <= hi) {
				g.rect(cx + Math.round(lo), cy + i, Math.max(1, Math.round(hi - lo)), 1, color);
			}
		}
	}
}
