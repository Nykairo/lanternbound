package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.combat.Damage;
import dev.softwarevault.lanternbound.game.data.EnemyDef;
import dev.softwarevault.lanternbound.game.data.EnemyDef.Ai;
import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * A patrol foe. Every kind shares one state machine (roam, close in, wind up, act,
 * recover) and the {@link Ai} type decides what each step means. Wind-ups always show
 * a tell (flash, shake or a warning ring) so fights stay readable.
 */
public class Enemy extends Actor {
	enum Phase {
		SPAWN, ROAM, CLOSE, WINDUP, ACT, RECOVER, DYING
	}

	public final EnemyDef def;
	public final int lvl;
	private int atk;
	private final int def_;
	Phase phase = Phase.SPAWN;
	float phaseTime;
	float vx;
	float vy;
	float homeX;
	float homeY;
	float wanderX;
	float wanderY;
	float thinkClock;
	float orbit;
	float actX;
	float actY;
	float cooldown;
	boolean touchedThisAct;
	int summoned;
	private float animClock;
	/** On its way somewhere, how far it has come and how fast it is: what the legs go by. */
	private boolean going;
	private float walked;
	private float pace;
	private float wasX;
	private float wasY;
	/** Set by patrols so a whole wave can be counted. */
	public int wave;
	/** Boss minions don't drop loot or count toward patrol rewards. */
	public boolean minion;
	/** A wanted foe from a bounty poster: its id, the name over its head and the colour it wears. */
	public String bounty = "";
	public String title = "";
	public int tint = 0xFFFFFF;

	/** Only passing through: it isn't part of a wave, and nobody has to deal with it. */
	public boolean guest;
	/** How much quicker on its feet it is than the rest of its kind. */
	public float haste = 1;
	/** Can't be pushed about. */
	public boolean rooted;

	/** Can't do a thing for this long, because of a hammer, a hook or a fright. */
	private float stunned;
	/** Has found something that is more interesting than the hero, and where. */
	private float distracted;
	private float lureX;
	private float lureY;

	public Enemy(EnemyDef def, int level, float x, float y) {
		super(x, y);
		this.def = def;
		this.lvl = level;
		this.maxHp = Math.max(1, Math.round(Damage.enemyHp(level) * def.hpMul()));
		this.hp = maxHp;
		this.atk = Math.max(1, Math.round(Damage.enemyAtk(level) * def.atkMul()));
		this.def_ = Math.round(Damage.enemyDef(level) * def.defMul());
		this.radius = def.radius();
		this.homeX = x;
		this.homeY = y;
		this.wanderX = x;
		this.wanderY = y;
		this.orbit = (float) ((x * 0.37f + y * 0.71f) % (Math.PI * 2));
	}

	@Override
	public int defense() {
		return def_;
	}

	@Override
	public int level() {
		return lvl;
	}

	@Override
	public boolean friendly() {
		return false;
	}

	/** Makes this one hit harder than the rest of its kind, for wanted foes. */
	public void boost(float mul) {
		atk = Math.max(1, Math.round(atk * mul));
	}

	/** A boss's helpers hit a little softer than the same foe met on a patrol. */
	public int attack() {
		return minion ? Math.max(1, Math.round(atk * 0.8f)) : atk;
	}

	/** Heavy foes barely budge when hit. */
	public float knockbackTaken() {
		if (def.ai() == Ai.TANK || rooted) {
			return 0.25f;
		}
		return def.elite() ? 0.5f : 1f;
	}

	/** Knocks it silly for a moment; whatever it was winding up for is forgotten. */
	public void stun(float seconds) {
		if (phase == Phase.SPAWN || phase == Phase.DYING) {
			return;
		}
		stunned = Math.max(stunned, seconds);
		if (phase == Phase.WINDUP || phase == Phase.ACT) {
			setPhase(Phase.RECOVER);
		}
	}

	/** Gives it something else to stare at. */
	public void distract(float atX, float atY, float seconds) {
		lureX = atX;
		lureY = atY;
		distracted = Math.max(distracted, seconds);
		if (phase == Phase.WINDUP) {
			setPhase(Phase.RECOVER);
		}
	}

	private void setPhase(Phase p) {
		phase = p;
		phaseTime = 0;
		touchedThisAct = false;
	}

	/** True while it is winding up an attack, so allies can get out of the way. */
	public boolean telegraphing() {
		return phase == Phase.WINDUP;
	}

	/** Closest living hero or companion to chase. */
	private Hero target(Level level) {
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

	@Override
	public void tick(Level level, float dt) {
		tickStatus(level, dt);
		phaseTime += dt;
		animClock += dt;
		cooldown -= dt;
		stride(dt);
		if (phase == Phase.DYING) {
			if (phaseTime > 0.3f) {
				removed = true;
			}
			return;
		}
		if (phase == Phase.SPAWN) {
			if (phaseTime > 0.45f) {
				setPhase(Phase.ROAM);
			}
			return;
		}
		boolean flying = def.flying();
		if (stunned > 0) {
			stunned -= dt;
			z = flying ? z : Math.max(0, z - 70 * dt);
			applyKnockback(level, dt, flying);
			return;
		}
		if (distracted > 0 && phase != Phase.ACT) {
			distracted -= dt;
			float lx = lureX - x;
			if (Math.abs(lx) > 2) {
				facing = lx < 0 ? LEFT : RIGHT;
			}
			if (distTo(lureX, lureY) > 16 + radius) {
				steer(level, lureX, lureY, def.speed(), dt, flying);
			}
			applyKnockback(level, dt, flying);
			return;
		}
		Hero t = target(level);
		if (t == null) {
			roam(level, dt, flying);
			applyKnockback(level, dt, flying);
			return;
		}
		float dx = t.x - x;
		float dy = t.y - y;
		float dist = (float) Math.sqrt(dx * dx + dy * dy);
		if (Math.abs(dx) > 2) {
			facing = dx < 0 ? LEFT : RIGHT;
		}

		switch (def.ai()) {
			case WISP -> wisp(level, t, dist, dx, dy, dt);
			case SWARM -> swarm(level, t, dist, dx, dy, dt);
			case FLYER -> flyer(level, t, dist, dx, dy, dt);
			case HOPPER -> hopper(level, t, dist, dx, dy, dt);
			case SHOOTER -> shooter(level, t, dist, dx, dy, dt);
			case CHARGER -> charger(level, t, dist, dx, dy, dt);
			case TANK -> tank(level, t, dist, dx, dy, dt);
			case BLINKER -> blinker(level, t, dist, dx, dy, dt);
			case SUMMONER -> summoner(level, t, dist, dx, dy, dt);
			default -> shambler(level, t, dist, dx, dy, dt);
		}
		applyKnockback(level, dt, flying);
		if (contactActive()) {
			touch(level, t);
		}
	}

	private boolean contactActive() {
		return switch (def.ai()) {
			case WISP, SWARM -> phase != Phase.RECOVER;
			case FLYER, CHARGER -> phase == Phase.ACT;
			case SHAMBLER -> phase == Phase.ACT;
			case BLINKER -> phase == Phase.ACT;
			default -> false;
		};
	}

	private void touch(Level level, Hero t) {
		if (touchedThisAct && phase == Phase.ACT) {
			return;
		}
		float rr = radius + t.radius + 2;
		if (Math.abs(t.x - x) < rr && Math.abs(t.y - y) < rr && distTo(t) < rr && z < 10) {
			// some of them hurt just by being there
			t.grazing = def.ai() == Ai.WISP || def.ai() == Ai.SWARM;
			hit(level, t, 1f, 120);
			touchedThisAct = true;
			if (def.ai() == Ai.WISP || def.ai() == Ai.SWARM) {
				setPhase(Phase.RECOVER);
			}
		}
	}

	void hit(Level level, Hero t, float mult, float knock) {
		Damage.Hit hit = Damage.roll(attack(), mult, t.defense(), lvl, 0, level.rng);
		float dx = t.x - x;
		float dy = t.y - y;
		float d = Math.max(1, (float) Math.sqrt(dx * dx + dy * dy));
		t.hurt(level, hit.amount(), dx / d * knock, dy / d * knock, false);
	}

	private void roam(Level level, float dt, boolean flying) {
		thinkClock -= dt;
		if (thinkClock <= 0) {
			thinkClock = level.rng.range(1.2f, 2.8f);
			wanderX = homeX + level.rng.range(-40f, 40f);
			wanderY = homeY + level.rng.range(-30f, 30f);
		}
		steer(level, wanderX, wanderY, def.speed() * 0.4f, dt, flying);
	}

	private float wayClock;
	/** Where to go first when the way there isn't straight, or null. */
	private float[] via;

	private void steer(Level level, float tx, float ty, float speed, float dt, boolean flying) {
		float dx = tx - x;
		float dy = ty - y;
		float d = (float) Math.sqrt(dx * dx + dy * dy);
		if (d < 2) {
			return;
		}
		speed *= haste;
		if (!flying) {
			// round ponds and tables, not against them; where to is worked out a few times a second
			wayClock -= dt;
			if (wayClock <= 0 || via != null && Math.hypot(via[0] - x, via[1] - y) < 3) {
				wayClock = level.rng.range(0.2f, 0.32f);
				via = null;
				if (!level.clearPath(x, y, tx, ty, radius)) {
					float[] way = level.wayTo(x, y, tx, ty, radius);
					via = new float[] {x + way[0], y + way[1]};
				}
			}
			if (via != null) {
				float vx = via[0] - x;
				float vy = via[1] - y;
				float v = (float) Math.hypot(vx, vy);
				if (v > 0.5f) {
					dx = vx;
					dy = vy;
					d = v;
				}
			}
		}
		if (!level.move(this, dx / d * speed * dt, dy / d * speed * dt, flying)) {
			// stuck on scenery: nudge sideways so it walks around corners
			level.move(this, -dy / d * speed * dt * 0.8f, dx / d * speed * dt * 0.8f, flying);
		}
	}

	// --- behaviours -----------------------------------------------------------------

	private void wisp(Level level, Hero t, float dist, float dx, float dy, float dt) {
		if (phase == Phase.RECOVER) {
			level.move(this, -dx / Math.max(dist, 1) * 40 * dt, -dy / Math.max(dist, 1) * 40 * dt, true);
			if (phaseTime > 0.8f) {
				setPhase(Phase.CLOSE);
			}
			return;
		}
		float wob = (float) Math.sin(animClock * 3 + orbit) * 18;
		steer(level, t.x + wob, t.y - 4, def.speed(), dt, true);
		z = 6 + (float) Math.sin(animClock * 2.5) * 2;
	}

	private void swarm(Level level, Hero t, float dist, float dx, float dy, float dt) {
		if (phase == Phase.RECOVER) {
			if (phaseTime > 0.6f) {
				setPhase(Phase.CLOSE);
			}
			roam(level, dt, false);
			return;
		}
		if (dist > 140) {
			roam(level, dt, false);
			return;
		}
		float jitter = (float) Math.sin(animClock * 9 + orbit) * 14;
		steer(level, t.x - dy / Math.max(dist, 1) * jitter, t.y + dx / Math.max(dist, 1) * jitter, def.speed(), dt, false);
	}

	private void shambler(Level level, Hero t, float dist, float dx, float dy, float dt) {
		switch (phase) {
			case ROAM, CLOSE -> {
				if (dist > 150 && phase == Phase.ROAM) {
					roam(level, dt, false);
					return;
				}
				phase = Phase.CLOSE;
				steer(level, t.x, t.y, def.speed(), dt, false);
				if (dist < 22 && cooldown <= 0) {
					setPhase(Phase.WINDUP);
					actX = dx / Math.max(dist, 1);
					actY = dy / Math.max(dist, 1);
				}
			}
			case WINDUP -> {
				if (phaseTime > 0.42f) {
					setPhase(Phase.ACT);
					level.game.audio().play("lunge", 0.4f, level.rng.range(0.9f, 1.1f));
				}
			}
			case ACT -> {
				level.move(this, actX * 150 * dt, actY * 150 * dt, false);
				if (phaseTime > 0.16f) {
					setPhase(Phase.RECOVER);
				}
			}
			default -> {
				if (phaseTime > 0.6f) {
					cooldown = 0.4f;
					setPhase(Phase.CLOSE);
				}
			}
		}
	}

	private void flyer(Level level, Hero t, float dist, float dx, float dy, float dt) {
		z = 10;
		switch (phase) {
			case ROAM, CLOSE -> {
				phase = Phase.CLOSE;
				orbit += dt * 1.6f;
				float ox = t.x + (float) Math.cos(orbit) * 52;
				float oy = t.y + (float) Math.sin(orbit) * 34;
				steer(level, ox, oy, def.speed(), dt, true);
				if (cooldown <= 0 && dist < 110 && phaseTime > 1.6f) {
					setPhase(Phase.WINDUP);
				}
			}
			case WINDUP -> {
				z = 14;
				if (phaseTime > 0.45f) {
					float d = Math.max(1, dist);
					actX = dx / d;
					actY = dy / d;
					setPhase(Phase.ACT);
					level.game.audio().play("dive", 0.4f, level.rng.range(0.95f, 1.1f));
				}
			}
			case ACT -> {
				z = 4;
				level.move(this, actX * def.speed() * 2.6f * dt, actY * def.speed() * 2.6f * dt, true);
				if (phaseTime > 0.5f) {
					setPhase(Phase.RECOVER);
				}
			}
			default -> {
				if (phaseTime > 0.5f) {
					cooldown = level.rng.range(0.8f, 1.6f);
					setPhase(Phase.CLOSE);
				}
			}
		}
	}

	private void hopper(Level level, Hero t, float dist, float dx, float dy, float dt) {
		switch (phase) {
			case ROAM, CLOSE, RECOVER -> {
				z = 0;
				if (phaseTime > (phase == Phase.RECOVER ? 0.5f : 0.7f) && dist < 170) {
					float d = Math.max(1, dist);
					float hop = Math.min(dist, 56);
					actX = x + dx / d * hop;
					actY = y + dy / d * hop;
					setPhase(Phase.WINDUP);
				} else if (dist >= 170) {
					roam(level, dt, false);
				}
			}
			case WINDUP -> {
				if (phaseTime > HOP_WAIT) {
					setPhase(Phase.ACT);
					level.game.audio().play("hop", 0.35f, level.rng.range(0.9f, 1.2f));
				}
			}
			case ACT -> {
				float k = Math.min(1, phaseTime / HOP_AIR);
				z = (float) Math.sin(k * Math.PI) * 18;
				// straight for the mark, so that it is there when the hop is over; or down where something is in the way
				float part = Math.min(1, dt / Math.max(dt, HOP_AIR - phaseTime + dt));
				if (!level.move(this, (actX - x) * part, (actY - y) * part, false)) {
					actX = x;
					actY = y;
				}
				if (k >= 1) {
					z = 0;
					level.fx.splash(x, y, def.glow() != 0 ? 0xFFF5862A : 0xFFB4D86B);
					if (Hazard.floorDist(t.x - x, t.y - y) < LANDING + t.radius * 0.5f) {
						hit(level, t, 1.1f, 140);
					}
					setPhase(Phase.RECOVER);
				}
			}
			default -> {
			}
		}
	}

	private void shooter(Level level, Hero t, float dist, float dx, float dy, float dt) {
		boolean flying = def.flying();
		if (flying) {
			z = 8 + (float) Math.sin(animClock * 2.2) * 2;
		}
		switch (phase) {
			case ROAM, CLOSE -> {
				phase = Phase.CLOSE;
				float d = Math.max(1, dist);
				if (dist < 62) {
					steer(level, x - dx / d * 30, y - dy / d * 30, def.speed(), dt, flying);
				} else if (dist > 125) {
					steer(level, t.x, t.y, def.speed(), dt, flying);
				} else {
					orbit += dt * 0.8f;
					steer(level, x + (float) Math.cos(orbit) * 20, y + (float) Math.sin(orbit) * 20, def.speed() * 0.5f, dt, flying);
				}
				if (cooldown <= 0 && dist < 170 && level.lineOfSight(x, y - 6, t.x, t.y - 6)) {
					setPhase(Phase.WINDUP);
				}
			}
			case WINDUP -> {
				if (phaseTime > 0.55f) {
					fire(level, t);
					setPhase(Phase.RECOVER);
				}
			}
			default -> {
				if (phaseTime > 0.35f) {
					cooldown = level.rng.range(1.3f, 2.3f);
					setPhase(Phase.CLOSE);
				}
			}
		}
	}

	private void fire(Level level, Hero t) {
		float ox = x;
		float oy = y - 8 - z;
		float dx = t.x - ox;
		float dy = t.y - 6 - oy;
		float d = Math.max(1, (float) Math.sqrt(dx * dx + dy * dy));
		float speed = def.projSpeed() > 0 ? def.projSpeed() : 110;
		int shots = def.elite() ? 3 : 1;
		for (int i = 0; i < shots; i++) {
			double spread = (i - (shots - 1) / 2.0) * 0.28;
			double a = Math.atan2(dy, dx) + spread;
			level.add(Projectile.enemyShot(this, def.projectile().isEmpty() ? "p_orb" : def.projectile(), ox, oy,
					(float) Math.cos(a) * speed, (float) Math.sin(a) * speed, attack()));
		}
		level.game.audio().play("shoot", 0.35f, level.rng.range(0.9f, 1.15f));
	}

	private void charger(Level level, Hero t, float dist, float dx, float dy, float dt) {
		switch (phase) {
			case ROAM, CLOSE -> {
				phase = Phase.CLOSE;
				if (dist > 95) {
					steer(level, t.x, t.y, def.speed(), dt, false);
				} else if (cooldown <= 0 && level.lineOfSight(x, y - 4, t.x, t.y - 4)) {
					float d = Math.max(1, dist);
					actX = dx / d;
					actY = dy / d;
					setPhase(Phase.WINDUP);
				} else {
					orbit += dt;
					steer(level, t.x + (float) Math.cos(orbit) * 70, t.y + (float) Math.sin(orbit) * 50, def.speed() * 0.6f, dt, false);
				}
			}
			case WINDUP -> {
				if (phaseTime > 0.65f) {
					setPhase(Phase.ACT);
					level.game.audio().play("charge", 0.45f, level.rng.range(0.9f, 1.05f));
				}
			}
			case ACT -> {
				boolean free = level.move(this, actX * def.speed() * DASH * dt, actY * def.speed() * DASH * dt, false);
				if (phaseTime % 0.08f < dt) {
					level.fx.dust(x, y);
				}
				if (!free) {
					// slammed into something, dazed for a moment: a chance to punish
					level.camera.shake(2);
					level.game.audio().play("thud", 0.5f, 0.8f);
					setPhase(Phase.RECOVER);
					cooldown = 0.6f;
				} else if (phaseTime > DASH_TIME) {
					setPhase(Phase.RECOVER);
				}
			}
			default -> {
				if (phaseTime > 0.9f) {
					cooldown = level.rng.range(1.0f, 1.8f);
					setPhase(Phase.CLOSE);
				}
			}
		}
	}

	private void tank(Level level, Hero t, float dist, float dx, float dy, float dt) {
		switch (phase) {
			case ROAM, CLOSE -> {
				phase = Phase.CLOSE;
				steer(level, t.x, t.y, def.speed(), dt, false);
				if (dist < 34 && cooldown <= 0) {
					setPhase(Phase.WINDUP);
					actX = x;
					actY = y;
				}
			}
			case WINDUP -> {
				if (phaseTime > SLAM_WAIT) {
					level.camera.shake(3.5f);
					level.game.audio().play("slam", 0.7f, level.rng.range(0.85f, 1f));
					level.fx.ring(x, y, slamRadius(), 0xFFFFB070);
					for (Entity e : level.entities) {
						if (e instanceof Hero h && !h.down() && Hazard.floorDist(h.x - x, h.y - y) < slamRadius() + h.radius * 0.5f) {
							hit(level, h, 1.6f, 200);
						}
					}
					setPhase(Phase.RECOVER);
				}
			}
			default -> {
				if (phaseTime > 1.0f) {
					cooldown = 0.8f;
					setPhase(Phase.CLOSE);
				}
			}
		}
	}

	/** How far round the spot a hopper comes down on it hurts. */
	private static final float LANDING = 20;
	private static final float HOP_WAIT = 0.3f;
	private static final float HOP_AIR = 0.55f;
	private static final float SLAM_WAIT = 0.9f;
	private static final float DASH = 3.4f;
	private static final float DASH_TIME = 0.75f;

	private float slamRadius() {
		return def.elite() ? 38 : 30;
	}

	private void blinker(Level level, Hero t, float dist, float dx, float dy, float dt) {
		switch (phase) {
			case ROAM, CLOSE -> {
				phase = Phase.CLOSE;
				if (dist > 60) {
					steer(level, t.x, t.y, def.speed() * 0.5f, dt, def.flying());
				}
				if (cooldown <= 0 && phaseTime > 1.2f) {
					// pick a spot beside the target and fade over there
					double a = level.rng.nextFloat() * Math.PI * 2;
					float[] spot = level.nearestFree(t.x + (float) Math.cos(a) * 34, t.y + (float) Math.sin(a) * 26, radius);
					actX = spot[0];
					actY = spot[1];
					setPhase(Phase.WINDUP);
					level.fx.puff(x, y - 6, 0xFF6F4B93);
				}
			}
			case WINDUP -> {
				if (phaseTime > 0.25f && (x != actX || y != actY)) {
					x = prevX = actX;
					y = prevY = actY;
					level.fx.puff(x, y - 6, 0xFF6F4B93);
					level.game.audio().play("blink", 0.4f, level.rng.range(0.9f, 1.1f));
				}
				if (phaseTime > 0.65f) {
					float d = Math.max(1, dist);
					actX = dx / d;
					actY = dy / d;
					setPhase(Phase.ACT);
				}
			}
			case ACT -> {
				level.move(this, actX * 170 * dt, actY * 170 * dt, def.flying());
				if (phaseTime > 0.18f) {
					setPhase(Phase.RECOVER);
				}
			}
			default -> {
				if (phaseTime > 0.7f) {
					cooldown = level.rng.range(1.4f, 2.4f);
					setPhase(Phase.CLOSE);
				}
			}
		}
	}

	private void summoner(Level level, Hero t, float dist, float dx, float dy, float dt) {
		switch (phase) {
			case ROAM, CLOSE -> {
				phase = Phase.CLOSE;
				float d = Math.max(1, dist);
				if (dist < 80) {
					steer(level, x - dx / d * 30, y - dy / d * 30, def.speed(), dt, false);
				} else if (dist > 140) {
					steer(level, t.x, t.y, def.speed(), dt, false);
				}
				if (cooldown <= 0) {
					setPhase(Phase.WINDUP);
				}
			}
			case WINDUP -> {
				if (phaseTime > 0.8f) {
					int alive = 0;
					for (Entity e : level.entities) {
						if (e instanceof Enemy en && en.minion && !en.dead()) {
							alive++;
						}
					}
					if (alive < 4 && summoned < 10) {
						for (int i = 0; i < 2; i++) {
							float[] spot = level.nearestFree(x + level.rng.range(-24f, 24f), y + level.rng.range(-18f, 18f), 5);
							Enemy m = new Enemy(minionDef(), Math.max(1, lvl - 1), spot[0], spot[1]);
							m.minion = true;
							m.wave = wave;
							level.add(m);
							level.fx.puff(spot[0], spot[1] - 6, 0xFF8A86A0);
							summoned++;
						}
						level.game.audio().play("summon", 0.5f, 1f);
					} else {
						fire(level, t);
					}
					setPhase(Phase.RECOVER);
				}
			}
			default -> {
				if (phaseTime > 0.8f) {
					cooldown = level.rng.range(2.6f, 3.6f);
					setPhase(Phase.CLOSE);
				}
			}
		}
	}

	private EnemyDef minionDef() {
		return switch (def.id()) {
			case "paradox" -> dev.softwarevault.lanternbound.game.data.Enemies.get("tick");
			default -> dev.softwarevault.lanternbound.game.data.Enemies.get("dimwisp");
		};
	}

	// --- dying ----------------------------------------------------------------------

	@Override
	protected void onHurt(Level level, int amount, boolean crit) {
		// getting hit while winding up doesn't cancel tanks and elites, but it does cancel small fry
		if (!def.elite() && def.ai() != Ai.TANK && phase == Phase.WINDUP && crit) {
			setPhase(Phase.RECOVER);
		}
	}

	@Override
	protected void onDeath(Level level) {
		setPhase(Phase.DYING);
		level.fx.poof(x, y - 6, def.glow() != 0 ? def.glow() : 0xFFCFCDD6);
		level.game.audio().play(def.elite() ? "die_big" : "die", 0.6f, level.rng.range(0.9f, 1.1f));
		level.game.onEnemyKilled(this, level);
	}

	// --- drawing --------------------------------------------------------------------

	/** Looks at how far the last moment brought it; a jump out of nowhere is not a step. */
	private void stride(float dt) {
		float moved = (float) Math.hypot(x - wasX, y - wasY);
		wasX = x;
		wasY = y;
		if (moved > 24 || dt <= 0) {
			return;
		}
		walked += moved;
		pace += (moved / dt - pace) * Math.min(1, dt * 14);
		going = pace > 6;
	}

	private String frame(Atlas atlas) {
		String base = def.sprite() + (facing == LEFT ? ".l." : ".r.");
		return switch (phase) {
			case WINDUP -> base + "wind";
			case ACT -> base + "act";
			default -> {
				// whoever has legs uses them: six pictures for two of them, four for more
				int many = !going ? 0 : atlas.find(base + "w5") != null ? 6 : atlas.find(base + "w3") != null ? 4 : 0;
				yield many > 0 ? base + "w" + (int) (walked / (many == 6 ? 4.5f : 6.5f)) % many
						: base + (int) (animClock / (going ? 0.22f : 0.45f)) % 2;
			}
		};
	}

	@Override
	public void renderGround(Canvas g, Level level, float ix, float iy) {
		if (phase == Phase.DYING) {
			return;
		}
		Sprite shadow = level.sprite(radius > 8 ? "fx.shadow_l" : "fx.shadow");
		g.sprite(shadow, g.snap(ix) - shadow.w() / 2f, g.snap(iy) - shadow.h() / 2f, 1, 0x55000000);
		if (phase == Phase.ACT && def.ai() == Ai.HOPPER) {
			warn(g, actX - (x - ix), actY - (y - iy), LANDING, (HOP_WAIT + phaseTime) / (HOP_WAIT + HOP_AIR));
		}
		if (phase == Phase.WINDUP) {
			float pulse = level.calm() ? 0.6f : 0.5f + 0.5f * (float) Math.sin(phaseTime * 22);
			int a = (int) (90 + 120 * pulse);
			switch (def.ai()) {
				case TANK -> warn(g, actX - (x - ix), actY - (y - iy), slamRadius(), phaseTime / SLAM_WAIT);
				case HOPPER -> warn(g, actX - (x - ix), actY - (y - iy), LANDING, phaseTime / (HOP_WAIT + HOP_AIR));
				case CHARGER -> {
					// as many dots as the dash is long
					Sprite dot = level.sprite("fx.warn_dot");
					int dots = Math.round(def.speed() * DASH * DASH_TIME / 14);
					for (int i = 1; i <= dots; i++) {
						g.sprite(dot, g.snap(ix + actX * i * 14) - 2, g.snap(iy + actY * i * 14) - 2, 1, (a << 24) | 0xFF7060);
					}
				}
				default -> {
				}
			}
		}
	}

	/** Where a blow is about to land, exactly as wide as it hurts; it fills up until it does. */
	private static void warn(Canvas g, float cx, float cy, float r, float progress) {
		float p = Math.min(1, progress);
		Boss.disc(g, cx, cy, r, ((int) (30 + 50 * p) << 24) | 0xFF4030);
		Boss.disc(g, cx, cy, r * p, 0x50FF8060);
		Boss.ellipse(g, cx, cy, r, 0xC0FF7050);
	}

	@Override
	public void render(Canvas g, Level level, float ix, float iy) {
		String name = frame(level.game.atlas());
		Sprite s = level.game.atlas().get(name);
		int alpha = 255;
		float sink = 0;
		if (phase == Phase.SPAWN) {
			alpha = (int) (255 * Math.min(1, phaseTime / 0.45f));
		} else if (phase == Phase.DYING) {
			alpha = (int) (255 * Math.max(0, 1 - phaseTime / 0.3f));
			sink = phaseTime * 10;
		}
		float shakeX = phase == Phase.WINDUP && def.ai() != Ai.FLYER && !level.calm() ? (float) Math.sin(phaseTime * 60) : 0;
		float sx = g.snap(ix + shakeX) - s.ox();
		float sy = g.snap(iy - z + sink) - s.oy();
		g.sprite(s, sx, sy, 1, (alpha << 24) | (tint & 0xFFFFFF));
		boolean tell = phase == Phase.WINDUP && level.blink(phaseTime, 14);
		if (flash > 0 || tell) {
			Sprite f = level.game.atlas().get(name + ".flash");
			g.sprite(f, sx, sy, 1, level.soften(flash > 0 ? 0xE0FFFFFF : 0x90FF5040));
		}
		if (stunned > 0.05f && phase != Phase.DYING) {
			// a few stars, going round
			float top = g.snap(iy - z) - s.oy() - 3;
			for (int i = 0; i < 3; i++) {
				double a = animClock * 6 + i * Math.PI * 2 / 3;
				g.rect(g.snap(ix + (float) Math.cos(a) * 8) - 1, top + Math.round(Math.sin(a) * 2.4), 2, 2, i == 0 ? 0xFFFFF6D0 : 0xFFFFD86A);
			}
		}
		if (!title.isEmpty() && phase != Phase.DYING) {
			// a wanted foe wears its name, so you know you found the right one
			var font = level.game.font();
			float ty = g.snap(iy - z) - s.oy() - 15;
			font.shadow(g, title, g.snap(ix - font.width(title) / 2f), ty, 0xFFFFE07A);
		}
		// small health bar once damaged
		if ((hp < maxHp || !title.isEmpty()) && phase != Phase.DYING) {
			int w = def.elite() || !title.isEmpty() ? 22 : 14;
			float bx = g.snap(ix) - w / 2f;
			float by = g.snap(iy - z) - s.oy() - 4;
			g.rect(bx - 1, by - 1, w + 2, 4, 0xC0140E1E);
			g.rect(bx, by, Math.max(1, w * hp / (float) maxHp), 2, def.elite() ? 0xFFF6B93B : 0xFFE05A4C);
		}
	}
}
