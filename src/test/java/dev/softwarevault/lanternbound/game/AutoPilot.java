package dev.softwarevault.lanternbound.game;

import dev.softwarevault.lanternbound.game.combat.HeroStats;
import dev.softwarevault.lanternbound.game.entity.Boss;
import dev.softwarevault.lanternbound.game.entity.Enemy;
import dev.softwarevault.lanternbound.game.entity.Entity;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.entity.Projectile;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.util.Rng;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * Fights with the keyboard like a so-so player: walks up, mashes attack, sometimes rolls
 * away from a wind-up (late, often), eats when low and uses skills when they happen to be
 * ready. Good enough to tell an unfair fight from a fair one.
 */
final class AutoPilot {
	private final GameBot bot;
	private final Rng rng;
	/** Chance per tick of noticing a wind-up and rolling: lower is a sloppier player. */
	float reflexes = 0.10f;
	/** Chance per tick of side-stepping a bullet that's about to hit. */
	float dodging = 0.45f;
	private float swing;
	private float roll;
	private float item;
	private float cast;
	int itemsUsed;
	int rolls;
	private float pathClock;
	private float[] way;
	private float lastX;
	private float lastY;
	private int stuckTicks;
	private int unstick;
	private float unstickX;
	private float unstickY;
	String decision = "";
	final java.util.Map<String, Integer> hurtBy = new java.util.TreeMap<>();

	AutoPilot(GameBot bot, long seed) {
		this.bot = bot;
		this.rng = new Rng(seed);
	}

	void step() {
		Level l = bot.level();
		Hero h = l.hero;
		Input in = bot.game.input();
		float dt = Game.TICK;
		swing -= dt;
		pathClock -= dt;
		roll -= dt;
		item -= dt;
		cast -= dt;
		float mx = 0;
		float my = 0;
		Button press = null;
		boolean quiet = false;
		if (!h.down()) {
			Enemy foe = null;
			float foeD = Float.MAX_VALUE;
			Enemy threat = null;
			Entity bullet = null;
			float[] mark = null;
			for (Entity e : l.entities) {
				if (e instanceof Enemy en && !en.removed && !en.dead() && !(en.guest && h.distTo(en) > 34)) {
					float d = h.distTo(en);
					if (d < foeD) {
						foeD = d;
						foe = en;
					}
					if (en.telegraphing() && d < 34 + en.radius) {
						threat = en;
					}
					if (en instanceof Boss b && mark == null) {
						mark = b.dangerAt(h.x, h.y, h.radius + 2);
					}
				} else if (e instanceof Projectile p && p.hostile() && h.distTo(p) < 24) {
					bullet = p;
				}
			}
			// a bullet on course for us: step to the side it will miss on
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
			Boss sweeper = null;
			for (Entity e : l.entities) {
				if (e instanceof Boss b && !b.dead() && b.sweeping() && h.distTo(b) < 104) {
					sweeper = b;
				}
			}
			float[] charge = null;
			Boss boss = null;
			for (Entity e : l.entities) {
				if (e instanceof Boss b && !b.dead()) {
					boss = b;
					charge = b.chargeDodge(h.x, h.y, h.radius + 6);
				}
			}
			Boss.Advice advice = boss != null ? boss.advice(h) : null;
			quiet = advice != null && advice.quiet();
			if (advice != null && advice.focus() != Boss.Advice.Focus.ANY) {
				Enemy pick = focus(l, h, advice.focus(), boss);
				if (pick != null) {
					foe = pick;
					foeD = h.distTo(pick);
				}
			}
			if (advice != null && advice.moves()) {
				mx = advice.moveX();
				my = advice.moveY();
				if (advice.roll() && roll <= 0 && rng.chance(reflexes * 3)) {
					press = Button.DODGE;
					roll = 0.75f;
					rolls++;
				}
			} else if (sweeper != null) {
				mx = h.x - sweeper.x;
				my = h.y - sweeper.y;
			} else if (charge != null) {
				mx = charge[0];
				my = charge[1];
				if (roll <= 0 && h.distTo(boss) < 60 && rng.chance(reflexes * 2)) {
					press = Button.DODGE;
					roll = 0.75f;
					rolls++;
				}
			} else if (mark != null) {
				// look for the nearest spot that isn't about to be hit
				float[] way = boss.escape(l, h.x, h.y, h.radius);
				mx = way == null ? h.x - mark[0] : way[0];
				my = way == null ? h.y - mark[1] : way[1];
				// stuck in a swing: roll out, that's what the roll is for
				if (roll <= 0 && rng.chance(h.busy() ? reflexes * 1.5 : reflexes * 0.5)) {
					press = Button.DODGE;
					roll = 0.75f;
					rolls++;
				}
			} else if (soonest < 8 && roll <= 0 && rng.chance(reflexes * 3)) {
				// about to be hit: roll through it
				mx = sideX;
				my = sideY;
				press = Button.DODGE;
				roll = 0.75f;
				rolls++;
			} else if (threat != null && roll <= 0 && rng.chance(reflexes)) {
				mx = h.x - threat.x;
				my = h.y - threat.y;
				press = Button.DODGE;
				roll = 0.75f;
				rolls++;
			} else if (soonest < 14 && rng.chance(dodging)) {
				mx = sideX;
				my = sideY;
			} else if (h.hp < h.maxHp * 0.4f && item <= 0 && bot.save().hero.count(bot.save().hero.quickItem) > 0) {
				press = Button.ITEM;
				item = 1.2f;
			} else if (h.hp < h.maxHp * 0.35f && cast <= 0 && h.skillReady(2)) {
				press = Button.SKILL3;
				cast = 1f;
			} else if (foe != null) {
				float dx = foe.x - h.x;
				float dy = foe.y - h.y;
				float reach = 15 + foe.radius;
				boolean lined = Math.abs(dx) < 7 || Math.abs(dy) < 7;
				if (foeD > 44 && foeD < 140 && lined && cast <= 0 && h.skillReady(1)) {
					mx = dx;
					my = dy;
					press = Button.SKILL2;
					cast = 1.4f;
				} else if (foeD > reach) {
					// walk around lava, water and rocks instead of into them
					if (pathClock <= 0 || way == null) {
						way = l.wayTo(h.x, h.y, foe.x, foe.y, h.radius);
						pathClock = 0.2f;
					}
					mx = way[0];
					my = way[1];
				} else if (cast <= 0 && h.skillReady(3)) {
					press = Button.SKILL4;
					cast = 1f;
				} else if (cast <= 0 && h.skillReady(0) && rng.chance(0.3)) {
					press = Button.SKILL1;
					cast = 1f;
				} else if (swing <= 0) {
					mx = dx;
					my = dy;
					press = Button.ATTACK;
					swing = 0.36f + rng.range(0f, 0.2f);
				}
			}
		}
		if (quiet && press != Button.ITEM) {
			// it's listening: walk, but don't swing, roll or cast
			press = null;
		}
		// a player pushing into a corner notices after a moment and tries another way
		boolean wantsToMove = Math.abs(mx) + Math.abs(my) > 0.01f;
		if (wantsToMove && Math.hypot(h.x - lastX, h.y - lastY) < 0.05f) {
			stuckTicks++;
		} else {
			stuckTicks = 0;
		}
		lastX = h.x;
		lastY = h.y;
		if (stuckTicks > 15) {
			// pick any way that's actually open and walk it for a moment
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
		hold(in, mx, my);
		decision = String.format("move %.1f,%.1f press %s stuck %d unstick %d", mx, my, press, stuckTicks, unstick);
		if (press != null) {
			in.press(press);
		}
		int food = bot.save().hero.count(bot.save().hero.quickItem);
		int hpBefore = h.hp;
		String likely = cause(l, h);
		bot.tick();
		if (bot.save().hero.count(bot.save().hero.quickItem) < food) {
			itemsUsed++;
		}
		if (bot.level() == l && h.hp < hpBefore) {
			hurtBy.merge(likely, hpBefore - h.hp, Integer::sum);
		}
		if (press != null) {
			in.setHeld(press, false);
		}
	}

	/** Best guess, from just before the tick, at what is about to hit us. For the balance report. */
	private static String cause(Level l, Hero h) {
		for (Entity e : l.entities) {
			if (e instanceof Boss b && h.distTo(b) < b.radius + h.radius + 6) {
				return "touch";
			}
		}
		for (Entity e : l.entities) {
			if (e instanceof Projectile p && p.hostile() && h.distTo(p) < 22) {
				return "shot";
			}
		}
		for (Entity e : l.entities) {
			if (e instanceof Boss b && b.dangerAt(h.x, h.y, h.radius) != null) {
				return "floor";
			}
		}
		for (Entity e : l.entities) {
			if (e instanceof Enemy en && en.minion && !en.dead() && h.distTo(en) < 30) {
				return "minion";
			}
		}
		return "other";
	}

	private static Enemy focus(Level l, Hero h, Boss.Advice.Focus focus, Boss boss) {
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

	private static void hold(Input in, float mx, float my) {
		float ax = Math.abs(mx);
		float ay = Math.abs(my);
		in.setHeld(Button.RIGHT, mx > 0 && ax > ay * 0.25f);
		in.setHeld(Button.LEFT, mx < 0 && ax > ay * 0.25f);
		in.setHeld(Button.DOWN, my > 0 && ay > ax * 0.25f);
		in.setHeld(Button.UP, my < 0 && ay > ax * 0.25f);
	}

	static void letGo(Input in) {
		hold(in, 0, 0);
	}

	static boolean canHeal(int level) {
		return HeroStats.hasSkill(level, 2);
	}
}
