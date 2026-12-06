package dev.softwarevault.lanternbound.game.entity;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.combat.Damage;
import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.BossDef.Move;
import dev.softwarevault.lanternbound.game.data.BossDef.Stage;
import dev.softwarevault.lanternbound.game.data.Enemies;
import dev.softwarevault.lanternbound.game.data.EnemyDef;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * A boss fight's star. Bosses don't use the small-foe behaviours: they pick moves from
 * the current stage, telegraph them on the ground, then carry them out.
 */
public final class Boss extends Enemy {
	enum State {
		INTRO, MOVE, WINDUP, ACT, RECOVER, SHOUT, DYING
	}

	/** A warning drawn on the floor that turns into damage when its time runs out. */
	static final class Mark {
		boolean line;
		float x;
		float y;
		float x2;
		float y2;
		float r;
		float t;
		float max;
		float mult;
		int ring;
		String sprite;

		float progress() {
			return Math.min(1, t / max);
		}
	}

	public final BossDef bd;
	private final float homeX;
	private final float homeY;
	private State state = State.INTRO;
	private float stateTime;
	private int stage;
	private Move move;
	private int lastMove = -1;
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
	public boolean finished;

	public Boss(BossDef bd, int level, float x, float y, boolean coop) {
		super(defFor(bd), level, x, y);
		this.bd = bd;
		this.homeX = x;
		this.homeY = y;
		this.maxHp = Math.max(1, Math.round(Damage.enemyHp(level) * bd.hpMul() * (coop ? 1.45f : 1f)));
		this.hp = maxHp;
		this.radius = bd.radius();
		this.solid = false;
	}

	private static EnemyDef defFor(BossDef bd) {
		return new EnemyDef("boss_" + bd.id(), bd.name(), EnemyDef.Ai.TANK, bd.hpMul(), bd.atkMul(), bd.defMul(),
				bd.speed(), bd.radius(), false, "", 0, "", 0, true, 0);
	}

	public int stageIndex() {
		return stage;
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
		stateTime += dt;
		contactClock -= dt;
		flash = Math.max(0, flash - dt);
		tickMarks(level, dt);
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
		switch (state) {
			case INTRO -> {
				invulnerable = 0.2f;
				if (stateTime > 1.8f) {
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
				if (stateTime > 0.45f) {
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
		int i = level.rng.nextInt(moves.size());
		if (moves.size() > 1 && i == lastMove) {
			i = (i + 1 + level.rng.nextInt(moves.size() - 1)) % moves.size();
		}
		// don't pile up minions
		if (moves.get(i).kind() == Move.Kind.SUMMON && minions(level) >= 4 && moves.size() > 1) {
			i = (i + 1) % moves.size();
		}
		lastMove = i;
		move = moves.get(i);
		step = 0;
		clock = 0;
		set(State.WINDUP);
		if (move.kind() == Move.Kind.CHARGE) {
			aimDash(target);
		}
		if (move.kind() == Move.Kind.SWEEP) {
			for (int a = 0; a < move.count(); a++) {
				double ang = spin + a * Math.PI * 2 / move.count();
				Mark m = new Mark();
				m.line = true;
				m.x = x;
				m.y = y;
				// the same squashed circle the beams use, so the warning points where they'll be
				m.x2 = x + (float) Math.cos(ang) * 92;
				m.y2 = y + (float) Math.sin(ang) * 92 * 0.75f;
				m.max = windup();
				m.mult = 0;
				marks.add(m);
			}
		}
		level.game.audio().play("boss_wind", 0.5f, level.rng.range(0.95f, 1.05f));
	}

	private float windup() {
		return switch (move.kind()) {
			case CHARGE, SWEEP -> 0.8f;
			case TELEPORT, SUMMON -> 0.4f;
			case NOVA -> 0.3f;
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
						shootRing(level, 8, 0, 70, "b_shard");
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
			default -> finish();
		}
	}

	private void finish() {
		set(State.RECOVER);
		fade = 1;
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

	private void shoot(Level level, double ang, float speed, String sprite) {
		float vx = (float) Math.cos(ang) * speed;
		float vy = (float) Math.sin(ang) * speed * 0.8f;
		int power = Math.max(1, Math.round(attack() * shotScale()));
		level.add(Projectile.bossShot(sprite, x + vx * 0.08f, y + vy * 0.08f, 10, vx, vy, power, lvl, 5f));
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
			level.add(Projectile.bossShot(move.sprite(), bx, by, 10, vx, vy, power, lvl, 5f));
		}
		level.game.audio().play("boss_shot", 0.6f, 0.85f);
	}

	private void shootRing(Level level, int count, int gap, float speed, String sprite) {
		int skipFrom = gap > 0 ? level.rng.nextInt(count) : -1;
		for (int i = 0; i < count; i++) {
			if (gap > 0 && Math.floorMod(i - skipFrom, count) < gap) {
				continue;
			}
			shoot(level, spin + i * Math.PI * 2 / count, speed, sprite);
		}
		spin += 0.31f;
		level.game.audio().play("boss_shot", 0.5f, level.rng.range(0.95f, 1.05f));
	}

	private void circle(float cx, float cy, float r, float delay, float mult, int ring, String sprite) {
		Mark m = new Mark();
		m.x = cx;
		m.y = cy;
		m.r = r;
		m.max = delay;
		m.mult = mult;
		m.ring = ring;
		m.sprite = sprite;
		marks.add(m);
	}

	/**
	 * The centre and radius {x, y, r} of a floor warning about to land on (px, py), or null.
	 * The partner's head uses it to step out of the red before it goes off.
	 */
	public float[] dangerAt(float px, float py, float pad) {
		for (Mark m : marks) {
			if (m.line) {
				// a sweep about to start: the closest point on the beam's line
				float lx = m.x2 - m.x;
				float ly = m.y2 - m.y;
				float len2 = lx * lx + ly * ly;
				float t = len2 <= 0 ? 0 : Math.max(0, Math.min(1, ((px - m.x) * lx + (py - m.y) * ly) / len2));
				float cx = m.x + lx * t;
				float cy = m.y + ly * t;
				if (Math.hypot(px - cx, py - cy) < 7 + pad) {
					return new float[] {cx, cy, 7};
				}
				continue;
			}
			if (m.mult <= 0) {
				continue;
			}
			float dx = px - m.x;
			float dy = (py - m.y) / 0.72f;
			float r = m.r + pad;
			if (dx * dx + dy * dy < r * r) {
				return new float[] {m.x, m.y, m.r};
			}
		}
		return null;
	}

	/** How many floor warnings are out right now (for tests and the debug overlay). */
	public int warnings() {
		return marks.size();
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

	private void tickMarks(Level level, float dt) {
		for (int i = marks.size() - 1; i >= 0; i--) {
			Mark m = marks.get(i);
			m.t += dt;
			if (m.t < m.max) {
				continue;
			}
			marks.remove(i);
			if (m.line || m.mult <= 0) {
				continue;
			}
			level.fx.ring(m.x, m.y - 2, m.r, 0xFFFFB070);
			level.fx.dust(m.x, m.y);
			level.camera.shake(Math.min(4, m.r / 9));
			level.game.audio().play("slam", 0.55f, level.rng.range(0.9f, 1.1f));
			for (Entity e : level.entities) {
				if (e instanceof Hero h && !h.down()) {
					float dx = h.x - m.x;
					float dy = (h.y - m.y) / 0.72f;
					if (dx * dx + dy * dy < (m.r + h.radius) * (m.r + h.radius)) {
						Damage.Hit hit = Damage.roll(attack(), m.mult, h.defense(), lvl, 0, level.rng);
						float d = Math.max(1, (float) Math.sqrt(dx * dx + dy * dy));
						h.hurt(level, hit.amount(), dx / d * 150, dy / d * 110, false);
					}
				}
			}
			if (m.ring > 0) {
				float ox = x;
				float oy = y;
				x = m.x;
				y = m.y;
				shootRing(level, m.ring, 0, 80, m.sprite.isEmpty() ? "b_shard" : m.sprite);
				x = ox;
				y = oy;
			}
		}
	}

	/** Bumping into a boss hurts; a charging one hurts more. */
	private void touch(Level level) {
		if (contactClock > 0 || z > 8 || state == State.INTRO || fade < 0.5f) {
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
		marks.removeIf(m -> m.line);
		fade = 1;
		z = 0;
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

	// --- drawing --------------------------------------------------------------------

	@Override
	public void renderGround(Canvas g, Level level, float ix, float iy) {
		float ox = ix - x;
		float oy = iy - y;
		for (Mark m : marks) {
			float p = m.progress();
			if (m.line) {
				Sprite dot = level.sprite("fx.warn_dot");
				float dx = m.x2 - m.x;
				float dy = m.y2 - m.y;
				for (int i = 1; i <= 9; i++) {
					float f = i / 9f;
					g.sprite(dot, Math.round(m.x + ox + dx * f) - 2, Math.round(m.y + oy + dy * f) - 2, 1, 0xC0FF6050);
				}
				continue;
			}
			int fill = ((int) (40 + 60 * p) << 24) | 0xFF4030;
			disc(g, m.x + ox, m.y + oy, m.r, fill);
			disc(g, m.x + ox, m.y + oy, m.r * p, 0x60FF8060);
			ellipse(g, m.x + ox, m.y + oy, m.r, 0xD0FF7050);
		}
		if (state == State.WINDUP && move != null && move.kind() == Move.Kind.CHARGE) {
			Sprite dot = level.sprite("fx.warn_dot");
			for (int i = 1; i <= 10; i++) {
				g.sprite(dot, Math.round(ix + dashX * i * 17) - 2, Math.round(iy + dashY * i * 17) - 2, 1, 0xD0FF6050);
			}
		}
		if (state == State.DYING && stateTime > 2f) {
			return;
		}
		float shrink = 1 - Math.min(0.5f, z / 90f);
		disc(g, ix, iy, radius * 1.15f * shrink, 0x50000000);
	}

	@Override
	public void render(Canvas g, Level level, float ix, float iy) {
		if (bd.id().equals("wolf_at_three")) {
			renderShadow(g, level, ix, iy);
			return;
		}
		String frame = switch (state) {
			case WINDUP, SHOUT -> "wind";
			case ACT -> "act";
			default -> (int) (stateTime * 2.6f) % 2 == 0 ? "idle0" : "idle1";
		};
		String name = "boss." + bd.id() + "." + frame;
		Sprite s = level.game.atlas().get(name);
		float jitter = state == State.DYING ? level.rng.range(-1.5f, 1.5f) : state == State.WINDUP ? (float) Math.sin(stateTime * 50) * 0.8f : 0;
		float hover = bd.style() == BossDef.Style.HOVER ? (float) Math.sin(level.time * 2.2f) * 2 + 4 : 0;
		float sx = Math.round(ix + jitter) - s.ox();
		float sy = Math.round(iy - z - hover) - s.oy();
		int alpha = Math.round(255 * fade);
		if (state == State.DYING) {
			alpha = Math.round(255 * Math.max(0, 1 - Math.max(0, stateTime - 1.6f) / 0.8f));
		} else if (state == State.INTRO) {
			alpha = Math.round(255 * Math.min(1, stateTime / 0.8f));
		}
		g.sprite(s, sx, sy, 1, (alpha << 24) | 0xFFFFFF);
		boolean blink = state == State.DYING && (int) (stateTime * 16) % 2 == 0;
		boolean tell = state == State.WINDUP && (int) (stateTime * 14) % 2 == 0;
		if (flash > 0 || blink || tell) {
			int c = flash > 0 || blink ? 0xD0FFFFFF : 0x80FF5040;
			g.sprite(level.game.atlas().get(name + ".flash"), sx, sy, 1, (Math.min(alpha, c >>> 24) << 24) | (c & 0xFFFFFF));
		}
		if (burnTime > 0 && ((int) (level.time * 10) & 1) == 0) {
			level.fx.ember(x + level.rng.range(-radius, radius), y - 10 - z);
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
		float jitter = state == State.DYING ? level.rng.range(-1.5f, 1.5f) : state == State.WINDUP ? (float) Math.sin(stateTime * 50) * 0.8f : 0;
		float sx = Math.round(ix + jitter);
		float sy = Math.round(iy - z);
		Hero.paintShadow(g, level.game, level.game.save().hero.look, frame, sx, sy, 2, alpha);
		if (face != UP) {
			// two red eyes, a little apart, where the face would be
			int ex = face == LEFT ? -5 : face == RIGHT ? 1 : -4;
			int ew = face == DOWN ? 6 : 4;
			int eye = (Math.min(alpha, 255) << 24) | 0xFF4A3A;
			g.rect(sx + ex, sy - 36, 2, 2, eye);
			g.rect(sx + ex + ew, sy - 36, 2, 2, eye);
		}
		boolean blink = state == State.DYING && (int) (stateTime * 16) % 2 == 0;
		boolean tell = state == State.WINDUP && (int) (stateTime * 14) % 2 == 0;
		if (flash > 0 || blink || tell) {
			Hero.paintFlash(g, level.game, frame, sx, sy, 2, flash > 0 || blink ? 0xB0FFFFFF : 0x80FF5040);
		}
	}

	/** A filled, squashed circle on the floor, drawn as one strip per pixel row. */
	static void disc(Canvas g, float cx, float cy, float r, int color) {
		if (r < 1) {
			return;
		}
		float ry = r * 0.72f;
		int rows = (int) Math.ceil(ry);
		for (int i = -rows; i <= rows; i++) {
			float f = i / ry;
			if (f * f > 1) {
				continue;
			}
			float half = r * (float) Math.sqrt(1 - f * f);
			g.rect(Math.round(cx - half), Math.round(cy + i), Math.round(half * 2), 1, color);
		}
	}

	static void ellipse(Canvas g, float cx, float cy, float r, int color) {
		float ry = r * 0.72f;
		int steps = Math.max(16, Math.round(r * 1.6f));
		for (int i = 0; i < steps; i++) {
			double a = i * Math.PI * 2 / steps;
			g.rect(Math.round(cx + Math.cos(a) * r), Math.round(cy + Math.sin(a) * ry), 1, 1, color);
		}
	}
}
