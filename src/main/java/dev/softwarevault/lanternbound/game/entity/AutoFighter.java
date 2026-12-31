package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.util.Rng;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * Fights for the hero while auto combat is on. It plays like a steady, unhurried player:
 * walks up and swings, steps off red floor and away from wind-ups (not always in time),
 * side-steps shots, eats when low, casts what is ready and sweeps up what drops. It only
 * reacts to things the player can see on screen too.
 */
final class AutoFighter {
	/** Chance per tick of noticing a wind-up and rolling away from it. */
	static final float REFLEXES = 0.12f;
	/** Chance per tick of side-stepping a shot that is about to hit. */
	static final float DODGING = 0.5f;

	private enum Act { NONE, ATTACK, ROLL, ITEM, SKILL1, SKILL2, SKILL3, SKILL4 }

	private final Rng rng;
	private float swing;
	private float roll;
	private float item;
	private float cast;
	private float pathClock;
	private float[] way;
	private float wayX;
	private float wayY;
	private float lastX;
	private float lastY;
	private int stuckTicks;
	private int unstick;
	private float unstickX;
	private float unstickY;

	AutoFighter(long seed) {
		this.rng = new Rng(seed);
	}

	void think(Hero h, Level l) {
		float dt = Game.TICK;
		swing -= dt;
		roll -= dt;
		item -= dt;
		cast -= dt;
		pathClock -= dt;
		h.moveX = 0;
		h.moveY = 0;
		h.wantAttack = false;
		h.wantRoll = false;
		h.wantItem = false;
		h.wantFood = "";
		h.wantSkill = -1;
		if (h.down()) {
			return;
		}

		Enemy foe = null;
		float foeD = Float.MAX_VALUE;
		Enemy threat = null;
		Boss boss = null;
		Boss sweeper = null;
		float[] mark = null;
		float[] charge = null;
		Pickup loot = null;
		float lootD = Float.MAX_VALUE;
		for (Entity e : l.entities) {
			if (e instanceof Enemy en && !en.removed && !en.dead()) {
				float d = h.distTo(en);
				if (en.guest && d > 34) {
					continue; // no use running after it
				}
				if (d < foeD) {
					foeD = d;
					foe = en;
				}
				if (en.telegraphing() && d < 34 + en.radius) {
					threat = en;
				}
				if (en instanceof Boss b) {
					boss = b;
					if (mark == null) {
						mark = b.dangerAt(h.x, h.y, h.radius + 2);
					}
					if (b.sweeping() && d < 104) {
						sweeper = b;
					}
					charge = b.chargeDodge(h.x, h.y, h.radius + 6);
				}
			} else if (e instanceof Pickup p && !p.removed) {
				float d = h.distTo(p);
				if (d < lootD) {
					lootD = d;
					loot = p;
				}
			}
		}

		// the boss's own trick may want something particular: stand somewhere, keep still, hit something else
		Boss.Advice advice = boss != null ? boss.advice(h) : null;
		boolean quiet = advice != null && advice.quiet();
		if (advice != null && advice.focus() != Boss.Advice.Focus.ANY) {
			Enemy pick = focus(h, l, advice.focus(), boss);
			if (pick != null) {
				foe = pick;
				foeD = h.distTo(pick);
			}
		}

		// a shot on course for us: which side does it miss on, and how soon would it hit
		float sideX = 0;
		float sideY = 0;
		float soonest = Float.MAX_VALUE;
		for (Entity e : l.entities) {
			if (e instanceof Projectile p && p.hostile()) {
				float vx = p.x - p.prevX;
				float vy = p.y - p.prevY;
				float v2 = vx * vx + vy * vy;
				if (v2 < 0.01f) {
					continue;
				}
				float rx = h.x - p.x;
				float ry = h.y - 6 - p.y;
				float t = (rx * vx + ry * vy) / v2;
				if (t < 0 || t > 28 || t > soonest) {
					continue;
				}
				float cx = p.x + vx * t - h.x;
				float cy = p.y + vy * t - (h.y - 6);
				if (Math.hypot(cx, cy) < h.radius + 5) {
					soonest = t;
					sideX = -vy;
					sideY = vx;
					if (sideX * -cx + sideY * -cy < 0) {
						sideX = -sideX;
						sideY = -sideY;
					}
				}
			}
		}

		float mx = 0;
		float my = 0;
		Act act = Act.NONE;
		if (advice != null && advice.moves()) {
			mx = advice.moveX();
			my = advice.moveY();
			if (advice.roll() && roll <= 0 && rng.chance(REFLEXES * 3)) {
				act = Act.ROLL;
			}
		} else if (sweeper != null) {
			mx = h.x - sweeper.x;
			my = h.y - sweeper.y;
		} else if (charge != null) {
			mx = charge[0];
			my = charge[1];
			if (roll <= 0 && h.distTo(boss) < 60 && rng.chance(REFLEXES * 2)) {
				act = Act.ROLL;
			}
		} else if (mark != null) {
			// the nearest spot that is not about to be hit
			float[] way = boss.escape(l, h.x, h.y, h.radius);
			mx = way == null ? h.x - mark[0] : way[0];
			my = way == null ? h.y - mark[1] : way[1];
			// caught in a swing: roll out, that is what the roll is for
			if (roll <= 0 && rng.chance(h.busy() ? REFLEXES * 1.5 : REFLEXES * 0.5)) {
				act = Act.ROLL;
			}
		} else if (soonest < 8 && roll <= 0 && rng.chance(REFLEXES * 3)) {
			mx = sideX;
			my = sideY;
			act = Act.ROLL;
		} else if (threat != null && roll <= 0 && rng.chance(REFLEXES)) {
			mx = h.x - threat.x;
			my = h.y - threat.y;
			act = Act.ROLL;
		} else if (soonest < 14 && rng.chance(DODGING)) {
			mx = sideX;
			my = sideY;
		} else if (h.hp < h.maxHp * 0.4f && item <= 0 && !(h.wantFood = h.food()).isEmpty()) {
			act = Act.ITEM;
		} else if (boss != null && foeD < 130 && item <= 0 && h.thirsty()) {
			// a drink on the quick key is meant for the big fights
			act = Act.ITEM;
		} else if (h.hp < h.maxHp * 0.35f && cast <= 0 && h.skillReady(2)) {
			act = Act.SKILL3;
		} else if (loot != null && foe == null) {
			// a quiet moment between waves: go and pick up what dropped
			float[] w = route(h, l, loot.x, loot.y);
			mx = w[0];
			my = w[1];
		} else if (foe != null) {
			float dx = foe.x - h.x;
			float dy = foe.y - h.y;
			float reach = 15 + foe.radius;
			boolean lined = Math.abs(dx) < 7 || Math.abs(dy) < 7;
			if (foeD > 44 && foeD < 140 && lined && cast <= 0 && h.skillReady(1)) {
				mx = dx;
				my = dy;
				act = Act.SKILL2;
			} else if (foeD > reach) {
				float[] w = route(h, l, foe.x, foe.y);
				mx = w[0];
				my = w[1];
			} else if (cast <= 0 && h.skillReady(3)) {
				act = Act.SKILL4;
			} else if (cast <= 0 && h.skillReady(0) && rng.chance(0.3)) {
				act = Act.SKILL1;
			} else if (swing <= 0) {
				mx = dx;
				my = dy;
				act = Act.ATTACK;
			}
		}

		if (quiet && act != Act.ITEM) {
			// it's listening: walking is all right, anything louder is not
			act = Act.NONE;
		}

		// pushing into a corner: notice after a moment and try another way
		boolean wantsToMove = Math.abs(mx) + Math.abs(my) > 0.01f;
		if (wantsToMove && Math.hypot(h.x - lastX, h.y - lastY) < 0.05f) {
			stuckTicks++;
		} else {
			stuckTicks = 0;
		}
		lastX = h.x;
		lastY = h.y;
		if (stuckTicks > 15) {
			float[][] dirs = {{-my, mx}, {my, -mx}, {-mx, -my}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};
			int start = rng.nextInt(dirs.length);
			for (int k = 0; k < dirs.length; k++) {
				float[] d = dirs[(start + k) % dirs.length];
				float len = (float) Math.max(0.001, Math.hypot(d[0], d[1]));
				if (!l.blocked(h.x + d[0] / len * 3, h.y + d[1] / len * 3, h.radius, false)) {
					unstickX = d[0];
					unstickY = d[1];
					break;
				}
			}
			unstick = 20;
			stuckTicks = 0;
		}
		if (unstick > 0 && wantsToMove) {
			unstick--;
			mx = unstickX;
			my = unstickY;
		}

		h.moveX = mx;
		h.moveY = my;
		switch (act) {
			case ATTACK -> {
				h.wantAttack = true;
				swing = 0.34f + rng.range(0f, 0.18f);
			}
			case ROLL -> {
				h.wantRoll = true;
				roll = 0.75f;
			}
			case ITEM -> {
				h.wantItem = true;
				item = 1.2f;
			}
			case SKILL1, SKILL2, SKILL3, SKILL4 -> {
				h.wantSkill = act.ordinal() - Act.SKILL1.ordinal();
				cast = act == Act.SKILL2 ? 1.4f : 1f;
			}
			default -> {
			}
		}
	}

	/** The nearest helper (or the boss itself) when the boss's trick says that is what to hit. */
	static Enemy focus(Hero h, Level l, Boss.Advice.Focus focus, Boss boss) {
		if (focus == Boss.Advice.Focus.BOSS) {
			return boss;
		}
		Enemy best = null;
		float bestD = Float.MAX_VALUE;
		for (Entity e : l.entities) {
			if (e instanceof Enemy en && !(en instanceof Boss) && !en.removed && !en.dead() && h.distTo(en) < bestD) {
				bestD = h.distTo(en);
				best = en;
			}
		}
		return best;
	}

	/** Which way to walk to get somewhere, around water, lava and rocks. */
	private float[] route(Hero h, Level l, float tx, float ty) {
		boolean moved = Math.abs(tx - wayX) + Math.abs(ty - wayY) > 16;
		if (pathClock <= 0 || way == null || moved) {
			way = l.wayTo(h.x, h.y, tx, ty, h.radius);
			wayX = tx;
			wayY = ty;
			pathClock = 0.2f;
		}
		return way;
	}
}
