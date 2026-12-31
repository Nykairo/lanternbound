package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.combat.HeroStats;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * The second character of a co-op save. It walks with the hero, fights what the hero
 * fights, dodges wind-ups it can see coming and helps the hero up when they fall.
 */
public final class Companion extends Hero {
	private final Hero leader;
	private float swingClock;
	private float boltClock;

	public Companion(SaveGame.Hero data, Hero leader, float x, float y) {
		super(data, x, y);
		this.leader = leader;
	}

	public Hero leader() {
		return leader;
	}

	@Override
	public void tick(Level level, float dt) {
		swingClock -= dt;
		boltClock -= dt;
		if (!down() && !leader.removed && distTo(leader) > 170) {
			// the hero ran off (or went through a door); catch up the friendly way
			float[] p = level.beside(leader, leader.x - dirX(leader.facing) * 14, leader.y - dirY(leader.facing) * 10, radius);
			x = prevX = p[0];
			y = prevY = p[1];
			level.fx.poof(x, y - 6, 0xFFE8E0FF);
		}
		super.tick(level, dt);
	}

	@Override
	protected void think(Level level) {
		here = level;
		pathClock -= Game.TICK;
		moveX = 0;
		moveY = 0;
		wantAttack = false;
		wantRoll = false;
		wantItem = false;
		wantSkill = -1;

		if (leader.down()) {
			approach(leader.x + 9, leader.y + 2, 3);
			return;
		}
		Enemy foe = null;
		float foeD = Float.MAX_VALUE;
		Enemy threat = null;
		float threatD = Float.MAX_VALUE;
		Entity bullet = null;
		for (Entity e : level.entities) {
			if (e instanceof Enemy en && !en.removed && !en.dead() && !en.guest) {
				float d = distTo(en);
				if (d < foeD && en.distTo(leader) < 160) {
					foeD = d;
					foe = en;
				}
				if (en.telegraphing() && d < 34 + en.radius && d < threatD) {
					threatD = d;
					threat = en;
				}
			} else if (e instanceof Projectile p && p.hostile() && distTo(p) < 22) {
				bullet = p;
			}
		}

		// the boss's own trick first: it may want us somewhere, quiet, or hitting something else
		Boss.Advice advice = null;
		for (Entity e : level.entities) {
			if (e instanceof Boss b && !b.dead()) {
				advice = b.advice(this);
				if (advice != null && advice.focus() != Boss.Advice.Focus.ANY) {
					Enemy pick = AutoFighter.focus(this, level, advice.focus(), b);
					if (pick != null) {
						foe = pick;
						foeD = distTo(pick);
					}
				}
			}
		}
		if (advice != null && advice.moves()) {
			moveX = advice.moveX();
			moveY = advice.moveY();
			wantRoll = advice.roll() && !advice.quiet() && rollCooldown <= 0 && level.rng.chance(0.25);
			return;
		}
		boolean quiet = advice != null && advice.quiet();

		// red on the floor: walk out of it, or roll if it's about to land
		for (Entity e : level.entities) {
			if (e instanceof Boss b && !b.dead() && b.sweeping() && distTo(b) < 100) {
				moveX = x - b.x;
				moveY = y - b.y;
				return;
			}
			if (e instanceof Boss b && !b.dead()) {
				float[] off = b.chargeDodge(x, y, radius + 6);
				if (off != null) {
					moveX = off[0];
					moveY = off[1];
					wantRoll = rollCooldown <= 0 && distTo(b) < 50 && level.rng.chance(0.3);
					return;
				}
			}
			if (e instanceof Boss b && !b.dead()) {
				float[] way = b.escape(level, x, y, radius);
				if (way != null) {
					moveX = way[0];
					moveY = way[1];
					wantRoll = !quiet && rollCooldown <= 0 && level.rng.chance(0.08);
					return;
				}
			}
		}
		if (quiet) {
			// it's listening: keep close to the hero and keep still
			if (distTo(leader) > 26) {
				approach(leader.x, leader.y, 18);
			}
			return;
		}
		// get out of the way first
		Entity danger = threat != null ? threat : bullet;
		if (danger != null && rollCooldown <= 0 && level.rng.chance(0.18)) {
			float ax = x - danger.x;
			float ay = y - danger.y;
			// roll sideways to a bullet, straight away from a lunge
			if (danger == bullet) {
				float t = ax;
				ax = -ay;
				ay = t;
			}
			moveX = ax;
			moveY = ay;
			wantRoll = true;
			return;
		}
		if (hp < maxHp * 0.35f && HeroStats.hasSkill(level(), 2) && skillReady(2)) {
			wantSkill = 2;
			return;
		}
		if (foe != null) {
			float dx = foe.x - x;
			float dy = foe.y - y;
			float reach = 15 + foe.radius;
			boolean lined = Math.abs(dx) < 7 || Math.abs(dy) < 7;
			if (foeD > 44 && foeD < 140 && lined && boltClock <= 0 && skillReady(1) && spark > stats.maxSpark * 0.5f) {
				facing = facingOf(dx, dy, facing);
				wantSkill = 1;
				boltClock = 1.6f;
				return;
			}
			if (foeD > reach) {
				approach(foe.x - Math.signum(dx) * (reach - 3), foe.y - Math.signum(dy) * 2, 2);
			} else if (swingClock <= 0) {
				facing = facingOf(dx, dy, facing);
				wantAttack = true;
				swingClock = 0.42f + level.rng.range(0f, 0.2f);
			}
			return;
		}
		// nothing to fight: tag along a step behind
		float bx = leader.x - dirX(leader.facing) * 16 + (dirY(leader.facing) != 0 ? 10 : 0);
		float by = leader.y - dirY(leader.facing) * 12 + 2;
		if (Math.hypot(bx - x, by - y) > 20) {
			approach(bx, by, 6);
		}
	}

	private Level here;
	private float pathClock;
	private float[] pathDir;

	private void approach(float tx, float ty, float near) {
		float dx = tx - x;
		float dy = ty - y;
		if (dx * dx + dy * dy <= near * near) {
			return;
		}
		// look for a way around things now and then; it's cheap, but not free
		if (here != null && (pathDir == null || pathClock <= 0)) {
			pathDir = here.wayTo(x, y, tx, ty, radius);
			pathClock = 0.25f;
		}
		if (pathDir != null) {
			moveX = pathDir[0];
			moveY = pathDir[1];
		} else {
			moveX = dx;
			moveY = dy;
		}
	}
}
