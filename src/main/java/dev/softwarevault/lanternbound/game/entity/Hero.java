package dev.softwarevault.lanternbound.game.entity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.combat.Damage;
import dev.softwarevault.lanternbound.game.combat.HeroStats;
import dev.softwarevault.lanternbound.game.content.Bestiary;
import dev.softwarevault.lanternbound.game.content.Hats;
import dev.softwarevault.lanternbound.game.data.Blades;
import dev.softwarevault.lanternbound.game.data.ItemDef;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.look.HeroLook;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.world.Level;
import dev.softwarevault.lanternbound.game.world.Terrain;

/**
 * The player's wanderer. Also used (with AI instead of keys) for the co-op partner.
 */
public class Hero extends Actor {
	public static final int[] SKIN = {0xFFF8D9C0, 0xFFF2C9A5, 0xFFDDAA80, 0xFFB57D58, 0xFF835739, 0xFF5C3B29};
	public static final int[] HAIR = {0xFF2E2742, 0xFF5A3826, 0xFF8A4F2D, 0xFFDDA845, 0xFFEAE6DC, 0xFFC4505A, 0xFF4F7A9E, 0xFF7A5AA6, 0xFF5E8F4A};
	public static final int[] CLOAK = {0xFF3B7FBF, 0xFFC4505A, 0xFF4F8F4A, 0xFF7A5AA6, 0xFFD98A3A, 0xFF3A9E96, 0xFF5A5E78, 0xFFD9779E, 0xFF7A5238};
	public static final String[] HAIR_NAMES = {"Ink", "Chestnut", "Auburn", "Wheat", "Snow", "Rose", "Tide", "Dusk", "Moss"};
	public static final String[] CLOAK_NAMES = {"Sky", "Ember", "Fern", "Plum", "Amber", "Lagoon", "Slate", "Blossom", "Bark"};

	private static final float SPEED = 74;
	private static final float SWING_TIME = 0.30f;
	private static final float ROLL_TIME = 0.26f;
	/** Pictures in a walk (two steps of three each), and how far the hero gets on each of them. */
	public static final int WALK = 6;
	private static final float STRIDE = 6;
	private static final float ROLL_SPEED = 182;

	enum State {
		MOVE, ATTACK, ROLL, HURT, CAST, DOWN
	}

	public final SaveGame.Hero data;
	public HeroStats stats;
	public float spark;
	public boolean locked;
	/** Target of a scripted walk, or -1. */
	public float walkToX = -1;
	public float walkToY = -1;
	/** Old age tints the hair and slows the walk, used by the retirement film. */
	public float age;

	State state = State.MOVE;
	float stateTime;
	int combo;
	boolean buffered;
	private final Set<Actor> hitThisSwing = new HashSet<>();
	float rollDX;
	float rollDY;
	float rollCooldown;
	public final float[] skillCooldown = new float[4];
	float itemCooldown;
	float atkBuff;
	float atkBuffTime;
	float defBuff;
	float defBuffTime;
	float speedBuff;
	float speedBuffTime;
	float sinceHurt = 99;
	/** Held in place by roots or ice: no walking or rolling, swinging still works. */
	public float rooted;
	/** Caught in web: walking is slow while this runs. */
	public float slowed;
	/** Standing on rime: speed changes slowly, like on ice. */
	public float slip;
	/** Counts every swing, roll and cast; a boss that listens for noise watches it change. */
	public int noise;
	private float slideX;
	private float slideY;
	private float stepDist;
	private float walkClock;
	private float idleClock;
	private float regenClock;
	public float downTime;
	/** A frame to stand in while nothing is going on (a yawn, sitting down), or null; see {@link Idle}. */
	public String pose;
	/** How far to the side the figure is drawn from where it stands, while it plays about in {@link Idle}. */
	public float poseX;

	// what the controller wants this tick
	protected float moveX;
	protected float moveY;
	protected boolean wantAttack;
	protected boolean wantRoll;
	protected int wantSkill = -1;
	protected boolean wantItem;
	/** What the automatic fighter reaches for when it isn't the thing on the quick key. */
	String wantFood = "";

	public Hero(SaveGame.Hero data, float x, float y) {
		super(x, y);
		this.data = data;
		this.radius = 5;
		refresh();
		this.hp = data.hp > 0 ? Math.min(data.hp, maxHp) : maxHp;
		this.spark = data.spark >= 0 ? Math.min(data.spark, stats.maxSpark) : stats.maxSpark;
	}

	/** Recalculates stats after a level up or gear change, keeping health proportional. */
	public void refresh() {
		int oldMax = maxHp;
		stats = HeroStats.of(data);
		maxHp = stats.maxHp;
		if (oldMax > 0 && hp > 0) {
			hp = Math.max(1, Math.min(maxHp, Math.round(hp * (maxHp / (float) oldMax))));
		}
		spark = Math.min(spark, stats.maxSpark);
	}

	public void healFull() {
		hp = maxHp;
		spark = stats.maxSpark;
		burnTime = 0;
		rooted = slowed = slip = 0;
		state = State.MOVE;
		downTime = 0;
	}

	@Override
	public int defense() {
		return Math.round(stats.def * (1 + (defBuffTime > 0 ? defBuff : 0)));
	}

	@Override
	public int level() {
		return stats.level;
	}

	@Override
	public boolean friendly() {
		return true;
	}

	public float lanternRadius() {
		return 78 + (data.charm1.equals("lantern_charm") || data.charm2.equals("lantern_charm") ? 14 : 0);
	}

	/** How fast these legs are, in pixels a second. */
	public float pace() {
		return SPEED * (1 + stats.speed / 100f + (speedBuffTime > 0 ? speedBuff : 0));
	}

	public boolean busy() {
		return state == State.ATTACK || state == State.ROLL || state == State.CAST;
	}

	/** Seconds left in which the next swing gets something extra, for a dodge at the very last moment. */
	private float counter;
	/** The swing that is going on right now has it. */
	private boolean countering;
	/** This roll has had its praise already. */
	private boolean praised;
	/** Set by whatever hurts all the time, like fire on the ground: rolling through that is nothing to be proud of. */
	boolean grazing;
	private static final int CLEAN = 0xFFBEEBFF;
	private static final String[] PRAISE = {"Close one!", "Too slow!", "Missed!", "Clean!"};

	/** Whether a dodge has just gone well and the next swing will show it. */
	public boolean ready() {
		return counter > 0;
	}

	private void dodged(Level level) {
		boolean nothing = grazing || praised;
		grazing = false;
		if (nothing) {
			return;
		}
		praised = true;
		counter = 1.8f;
		spark = Math.min(stats.maxSpark, spark + 10);
		SaveGame s = level.hero == this ? level.game.save() : null;
		// the first few times it says what it is good for
		boolean fresh = s != null && s.stats.get("dodges") < 4;
		level.fx.text(x, y - 34, fresh ? "Close one! Hit back!" : PRAISE[level.rng.nextInt(PRAISE.length)], CLEAN, fresh ? 1.4f : 0.9f);
		level.fx.ring(x, y - 6, 24, CLEAN);
		level.fx.sparks(x, y - 10, 8, CLEAN);
		level.game.audio().play("chime", 0.45f, 1.5f);
		if (level.hero == this) {
			level.slow = Math.max(level.slow, 0.24f);
			if (s != null) {
				s.stats.add("dodges", 1);
			}
		}
	}

	public boolean rolling() {
		return state == State.ROLL;
	}

	// --- control ------------------------------------------------------------------

	private AutoFighter auto;

	/** Whether auto combat is driving this hero right now: switched on, and in a fight. */
	public boolean autoFighting(Level level) {
		var world = level.game.world();
		return level.game.settings().autoCombat && world != null && world.inArena() && world.level() == level;
	}

	/** Reads the keyboard, or lets auto combat fight. The co-op partner overrides this with its own head. */
	protected void think(Level level) {
		Input in = level.game.input();
		if (autoFighting(level)) {
			if (auto == null) {
				auto = new AutoFighter(31L * data.name.hashCode() + level.map.id.hashCode());
			}
			auto.think(this, level);
			// eating and casting by hand still work on top of it
			if (in.pressed(Button.ITEM)) {
				wantItem = true;
				wantFood = "";
			}
			int skill = in.pressed(Button.SKILL1) ? 0 : in.pressed(Button.SKILL2) ? 1 : in.pressed(Button.SKILL3) ? 2 : in.pressed(Button.SKILL4) ? 3 : -1;
			if (skill >= 0) {
				wantSkill = skill;
			}
			return;
		}
		wantFood = "";
		moveX = in.axisX();
		moveY = in.axisY();
		wantAttack = in.pressed(Button.ATTACK);
		wantRoll = in.pressed(Button.DODGE);
		wantItem = in.pressed(Button.ITEM);
		wantSkill = in.pressed(Button.SKILL1) ? 0 : in.pressed(Button.SKILL2) ? 1 : in.pressed(Button.SKILL3) ? 2 : in.pressed(Button.SKILL4) ? 3 : -1;
	}

	@Override
	public void tick(Level level, float dt) {
		tickStatus(level, dt);
		tickEmote(dt);
		sinceHurt += dt;
		stateTime += dt;
		if (counter > 0) {
			counter -= dt;
			if (level.rng.nextFloat() < dt * 16) {
				level.fx.sparks(x + level.rng.range(-7f, 7f), y - level.rng.range(2f, 16f), 1, CLEAN);
			}
		}
		rollCooldown -= dt;
		itemCooldown -= dt;
		namelessTime -= dt;
		if (namelessTime <= 0) {
			nameless = null;
		}
		for (int i = 0; i < 4; i++) {
			skillCooldown[i] -= dt;
		}
		atkBuffTime -= dt;
		defBuffTime -= dt;
		speedBuffTime -= dt;
		rooted -= dt;
		slowed -= dt;
		slip -= dt;

		if (state == State.DOWN) {
			downTime += dt;
			applyKnockback(level, dt, false);
			return;
		}
		if (dead()) {
			enterDown(level);
			return;
		}

		// slow passive recovery
		spark = Math.min(stats.maxSpark, spark + dt * 3.5f);
		if (stats.regen > 0 && sinceHurt > 3) {
			regenClock += dt;
			if (regenClock >= 1) {
				regenClock -= 1;
				hp = Math.min(maxHp, hp + Math.max(1, Math.round(stats.regen * maxHp / 100f)));
			}
		}

		if (walkToX >= 0) {
			// a cutscene is steering us
			float dx = walkToX - x;
			float dy = walkToY - y;
			if (dx * dx + dy * dy < 2.5f) {
				walkToX = walkToY = -1;
				moveX = moveY = 0;
			} else {
				moveX = dx;
				moveY = dy;
			}
			wantAttack = wantRoll = wantItem = false;
			wantSkill = -1;
		} else if (locked) {
			moveX = moveY = 0;
			wantAttack = wantRoll = wantItem = false;
			wantSkill = -1;
		} else {
			think(level);
		}

		switch (state) {
			case MOVE -> tickMove(level, dt);
			case ATTACK -> tickAttack(level, dt);
			case ROLL -> tickRoll(level, dt);
			case HURT -> {
				if (stateTime > 0.16f) {
					state = State.MOVE;
				}
			}
			case CAST -> {
				if (stateTime > 0.25f) {
					state = State.MOVE;
				}
			}
			default -> {
			}
		}
		applyKnockback(level, dt, false);
	}

	private void tickMove(Level level, float dt) {
		float len = rooted > 0 ? 0 : (float) Math.sqrt(moveX * moveX + moveY * moveY);
		float vx = 0;
		float vy = 0;
		if (len > 0.01f) {
			float speed = SPEED * (1 + stats.speed / 100f + (speedBuffTime > 0 ? speedBuff : 0)) * (age > 0 ? 0.55f : 1f);
			if (slowed > 0) {
				speed *= 0.42f;
			}
			vx = moveX / len * speed;
			vy = moveY / len * speed;
		}
		if (slip > 0 && rooted <= 0) {
			// on rime the feet only slowly catch up with what you want, and keep going after
			float grip = Math.min(1, dt * 2.6f);
			slideX += (vx - slideX) * grip;
			slideY += (vy - slideY) * grip;
			vx = slideX;
			vy = slideY;
		} else {
			slideX = vx;
			slideY = vy;
		}
		if (Math.abs(vx) + Math.abs(vy) > 0.5f) {
			float ox = x;
			float oy = y;
			if (!level.move(this, vx * dt, vy * dt, false) && slip > 0) {
				// slid into a wall: the slide stops there
				slideX *= 0.3f;
				slideY *= 0.3f;
			}
			if (len > 0.01f) {
				facing = facingOf(moveX, moveY, facing);
			}
			float moved = (float) Math.hypot(x - ox, y - oy);
			walkClock += moved;
			stepDist += moved;
			if (stepDist > 22) {
				stepDist = 0;
				Terrain t = level.terrainAt(x, y);
				if (this.getClass() == Hero.class) {
					level.game.audio().play(t.footstep(), 0.22f, level.rng.range(0.9f, 1.1f));
				}
				if (t == Terrain.SAND || t == Terrain.SNOW || t == Terrain.ASH || t == Terrain.DIRT) {
					level.fx.dust(x, y);
				}
			}
			idleClock = 0;
		} else {
			idleClock += dt;
			walkClock = 0;
		}
		if (wantAttack) {
			startSwing(level, 0);
		} else if (wantRoll && rollCooldown <= 0 && rooted <= 0) {
			startRoll(level);
		} else if (wantSkill >= 0) {
			useSkill(level, wantSkill);
		} else if (wantItem) {
			useQuickItem(level, wantFood.isEmpty() ? data.quickItem : wantFood);
		}
	}

	// --- attacking ----------------------------------------------------------------

	private void startSwing(Level level, int step) {
		state = State.ATTACK;
		stateTime = 0;
		combo = step;
		buffered = false;
		hitThisSwing.clear();
		countering = counter > 0;
		counter = 0;
		if (Math.abs(moveX) + Math.abs(moveY) > 0) {
			facing = facingOf(moveX, moveY, facing);
		}
		// the finisher steps forward a little
		if (step == 2) {
			kbX += dirX(facing) * 90;
			kbY += dirY(facing) * 90;
		}
		noise++;
		level.game.audio().play(step == 2 ? "swing_heavy" : "swing", 0.6f, 0.95f + step * 0.06f + level.rng.range(-0.04f, 0.04f));
		level.fx.swoosh(this, facing, step, countering ? CLEAN : Mth.lerpColor(0xFF000000 | Blades.color(data.weapon), 0xFFFFFFFF, 0.45f));
	}

	/** Half the angle of a plain and of a heavy swing, and the time the blade takes for it; matches tools/art/sparks.py. */
	private static final float[] SWEEP = {1.28f, 1.75f};
	private static final float[] SWEEP_TIME = {0.16f, 0.2f};
	private static final int TURNS = 24;

	/** The blade in the hand, turning just ahead of the arc it leaves. Up there it is behind the hero, else in front. */
	private void blade(Canvas g, Level level, float ix, float iy, int alpha, boolean behind) {
		if (state != State.ATTACK || stateTime > swingTime() * 0.85f) {
			return;
		}
		int heavy = combo == 2 ? 1 : 0;
		float go = Mth.clamp(stateTime / SWEEP_TIME[heavy] * 1.12f, 0, 1);
		float way = combo == 1 ? -1 : 1;
		if (facing == LEFT) {
			way = -way;
		}
		double a = Math.atan2(dirY(facing), dirX(facing)) + way * SWEEP[heavy] * (2 * go - 1);
		if (Math.sin(a) < -0.3 != behind) {
			return;
		}
		paintBlade(g, level.game, a, ix + dirX(facing) * 3, iy - 8 + dirY(facing) * 2, 1,
				alpha << 24 | Blades.color(data.weapon), alpha << 24 | 0xFFFFFF);
	}

	/** A sword held at (hx, hy), pointing along the angle {@code a}, with a colour for its steel and one for its hilt. */
	public static void paintBlade(Canvas g, Game game, double a, float hx, float hy, int scale, int steel, int hilt) {
		int k = Math.floorMod((int) Math.round(a / (Math.PI * 2) * TURNS), TURNS);
		Sprite grip = game.atlas().get("fx.hilt." + k);
		g.sprite(grip, hx - grip.ox() * scale, hy - grip.oy() * scale, scale, hilt);
		Sprite blade = game.atlas().get("fx.steel." + k);
		g.sprite(blade, hx - blade.ox() * scale, hy - blade.oy() * scale, scale, steel);
	}

	private float swingTime() {
		return SWING_TIME * (1 - stats.swing) * (combo == 2 ? 1.25f : 1f);
	}

	private void tickAttack(Level level, float dt) {
		float t = stateTime / swingTime();
		if (t > 0.12f && t < 0.55f) {
			hitArc(level);
		}
		if (wantAttack && t > 0.35f) {
			buffered = true;
		}
		if (wantRoll && t > 0.4f && rollCooldown <= 0 && rooted <= 0) {
			startRoll(level);
			return;
		}
		if (t >= 1f) {
			if (buffered && combo < 2) {
				startSwing(level, combo + 1);
			} else {
				state = State.MOVE;
				stateTime = 0;
			}
		}
	}

	private void hitArc(Level level) {
		float reach = REACH + stats.reach + (combo == 2 ? 4 : 0);
		float cx = x + dirX(facing) * 6;
		float cy = y - 6 + dirY(facing) * 5;
		for (Enemy e : level.enemies()) {
			if (hitThisSwing.contains(e)) {
				continue;
			}
			float dx = e.x - cx;
			float dy = (e.y - e.z) - cy;
			float dist = (float) Math.sqrt(dx * dx + dy * dy);
			if (dist > reach + e.radius) {
				continue;
			}
			// inside a wide cone in front of us (close things always count)
			float dot = dist < 8 ? 1 : (dx * dirX(facing) + dy * dirY(facing)) / dist;
			if (dot < 0.15f) {
				continue;
			}
			hitThisSwing.add(e);
			strike(level, e, (combo == 2 ? 1.5f : 1f) * (countering ? 1.35f : 1), combo == 2 ? 170 : 110, countering ? 100 : stats.crit);
		}
	}

	/** One blow against a foe: damage, knockback, effects and on-hit perks. */
	public void strike(Level level, Enemy e, float mult, float knock) {
		strike(level, e, mult, knock, stats.crit);
	}

	private void strike(Level level, Enemy e, float mult, float knock, int crit) {
		float atk = stats.atk * (1 + (atkBuffTime > 0 ? atkBuff : 0));
		SaveGame save = level.game.save();
		if (save != null && !(e instanceof Boss)) {
			mult *= Bestiary.edge(save, e.def.id());
		}
		Damage.Hit hit = Damage.roll(atk, mult, e.defense(), level(), crit, level.rng);
		float dx = e.x - x;
		float dy = e.y - y;
		float d = Math.max(1, (float) Math.sqrt(dx * dx + dy * dy));
		float kb = knock * (1 + stats.knockback) * e.knockbackTaken();
		if (e.hurt(level, hit.amount(), dx / d * kb, dy / d * kb, hit.crit())) {
			level.hitstop = Math.max(level.hitstop, hit.crit() ? 4 : 2);
			level.game.audio().play(hit.crit() ? "hit_crit" : "hit", 0.7f, level.rng.range(0.92f, 1.08f));
			level.fx.sparks(e.x, e.y - 8 - e.z, hit.crit() ? 9 : 5, hit.crit() ? 0xFFFFE07A : 0xFFFFFFFF);
			if (hit.crit()) {
				level.camera.shake(2f);
			}
			spark = Math.min(stats.maxSpark, spark + 4);
			if (stats.lifesteal > 0) {
				hp = Math.min(maxHp, hp + Math.max(1, Math.round(hit.amount() * stats.lifesteal)));
			}
			if (stats.burn > 0) {
				e.ignite(Math.max(1, Math.round(stats.atk * stats.burn * BURN_SHARE)), BURN_TICKS * 0.5f);
			}
		}
	}

	private void startRoll(Level level) {
		float dx = moveX;
		float dy = moveY;
		if (Math.abs(dx) + Math.abs(dy) < 0.01f) {
			dx = dirX(facing);
			dy = dirY(facing);
		}
		float len = (float) Math.sqrt(dx * dx + dy * dy);
		rollDX = dx / len;
		rollDY = dy / len;
		facing = facingOf(dx, dy, facing);
		state = State.ROLL;
		stateTime = 0;
		praised = false;
		noise++;
		invulnerable = Math.max(invulnerable, 0.2f);
		rollCooldown = 0.45f * (1 - stats.dodge) + ROLL_TIME;
		level.game.audio().play("roll", 0.5f, level.rng.range(0.95f, 1.05f));
		level.fx.dust(x, y);
	}

	private void tickRoll(Level level, float dt) {
		float k = 1 - stateTime / ROLL_TIME;
		level.move(this, rollDX * ROLL_SPEED * (0.4f + 0.6f * k) * dt, rollDY * ROLL_SPEED * (0.4f + 0.6f * k) * dt, false);
		if (stateTime >= ROLL_TIME) {
			state = State.MOVE;
			stateTime = 0;
		}
	}

	// --- skills -------------------------------------------------------------------

	/** How far a plain swing reaches without anything that makes it longer. */
	public static final float REACH = 21;
	/** A burning weapon sets foes alight for five ticks, half a second apart, each of this share of what it adds. */
	public static final int BURN_TICKS = 5;
	public static final float BURN_SHARE = 0.4f;

	public static final String[] SKILL_NAMES = {"Lantern Flare", "Ember Bolt", "Second Wind", "Dawn Burst"};
	/** What each of them does, for the hero page. */
	public static final String[] SKILL_TEXTS = {
			"A ring of light around you that hurts everything close by and throws it back.",
			"Throws an ember straight ahead. Cheap, quick, and it flies a long way.",
			"Take a breath and get back 30% of your health.",
			"All your Spark at once: morning breaks around you, hits very hard and mends you a little."};
	public static final int[] SKILL_COST = {30, 14, 40, 100};
	public static final float[] SKILL_COOLDOWN = {4f, 0.7f, 18f, 30f};

	/** What is left of the hero's name while something is making them forget it, or null. */
	private String nameless;
	private float namelessTime;

	/** Holds for a moment only, so whoever takes a name away has to keep at it. */
	void forget(String remains) {
		nameless = remains;
		namelessTime = 0.2f;
	}

	/** The name to put on the plate: all of it, or as much as they can remember. */
	public String knownName(String name) {
		return nameless == null ? name : nameless;
	}

	/** Whether they can't think of a single thing they know how to do. */
	public boolean blank() {
		return nameless != null;
	}

	public boolean skillReady(int i) {
		return nameless == null && HeroStats.hasSkill(level(), i) && skillCooldown[i] <= 0 && spark >= SKILL_COST[i];
	}

	void useSkill(Level level, int i) {
		if (!HeroStats.hasSkill(level(), i)) {
			return;
		}
		if (nameless != null) {
			if (this.getClass() == Hero.class) {
				level.fx.text(x, y - 30, "What was it called?", 0xFFECEBF2, 1f);
				level.game.audio().play("deny", 0.5f, 0.8f);
			}
			return;
		}
		if (skillCooldown[i] > 0 || spark < SKILL_COST[i]) {
			if (this.getClass() == Hero.class) {
				level.game.audio().play("deny", 0.5f, 1f);
			}
			return;
		}
		spark -= SKILL_COST[i];
		noise++;
		skillCooldown[i] = SKILL_COOLDOWN[i] * (1 - stats.cooldown);
		state = State.CAST;
		stateTime = 0;
		switch (i) {
			case 0 -> {
				level.game.audio().play("flare", 0.7f, 1f);
				level.fx.ring(x, y - 6, 44, 0xFFFFE07A);
				level.camera.shake(1.5f);
				for (Enemy e : level.enemies()) {
					if (e.distTo(this) < 46 + e.radius) {
						strike(level, e, 1.4f, 220);
					}
				}
			}
			case 1 -> {
				level.game.audio().play("bolt", 0.6f, level.rng.range(0.95f, 1.05f));
				float vx = dirX(facing) * 230;
				float vy = dirY(facing) * 230;
				level.add(Projectile.heroBolt(this, x + dirX(facing) * 8, y - 8 + dirY(facing) * 4, vx, vy));
			}
			case 2 -> {
				level.game.audio().play("heal", 0.6f, 1f);
				int amount = Math.round(maxHp * 0.3f);
				hp = Math.min(maxHp, hp + amount);
				level.fx.healBurst(x, y - 8, amount);
			}
			default -> {
				level.game.audio().play("dawn", 0.8f, 1f);
				level.fx.ring(x, y - 6, 74, 0xFFFFF6D2);
				level.fx.ring(x, y - 6, 54, 0xFFFFE07A);
				level.camera.shake(4f);
				level.hitstop = 6;
				hp = Math.min(maxHp, hp + Math.round(maxHp * 0.15f));
				for (Enemy e : level.enemies()) {
					if (e.distTo(this) < 76 + e.radius) {
						strike(level, e, 3f, 260);
					}
				}
			}
		}
	}

	private void useQuickItem(Level level, String id) {
		boolean mine = this.getClass() == Hero.class;
		if (itemCooldown > 0 || id.isEmpty() || data.count(id) <= 0) {
			if (mine) {
				level.game.audio().play("deny", 0.5f, 1f);
			}
			return;
		}
		ItemDef item = Items.get(id);
		if (useItem(level, item)) {
			data.give(id, -1);
			itemCooldown = 1f;
		} else if (mine && item != null) {
			// say why nothing happens
			level.game.audio().play("deny", 0.5f, 1f);
			level.fx.text(x, y - 26, item.effect() == ItemDef.Effect.HEAL ? "Not hungry" : item.effect() == ItemDef.Effect.SPARK ? "Full of Spark" : "Still working",
					0xFFE9E1F4, 0.9f);
			itemCooldown = 0.5f;
		}
	}

	private static boolean heals(ItemDef d) {
		return d != null && d.type() == ItemDef.Type.CONSUMABLE && d.effect() == ItemDef.Effect.HEAL;
	}

	/**
	 * What to eat when nobody is at the keys: the quick item if it is food, else the plainest food in the bag.
	 * Presents, which no shop sells, are left for the player.
	 */
	String food() {
		if (heals(Items.get(data.quickItem)) && data.count(data.quickItem) > 0) {
			return data.quickItem;
		}
		ItemDef best = null;
		for (Map.Entry<String, Integer> e : data.bag.entrySet()) {
			ItemDef d = Items.get(e.getKey());
			if (e.getValue() > 0 && heals(d) && d.price() > 0 && (best == null || d.price() < best.price())) {
				best = d;
			}
		}
		return best == null ? "" : best.id();
	}

	/** Whether the quick item is a drink that would do some good right now. */
	boolean thirsty() {
		ItemDef d = Items.get(data.quickItem);
		if (d == null || data.count(d.id()) <= 0) {
			return false;
		}
		return switch (d.effect()) {
			case SPARK -> spark < stats.maxSpark * 0.2f;
			case ATK_UP, DEF_UP, SPEED_UP -> boost(boostOf(d)) == null;
			default -> false;
		};
	}

	/** Which of the three boosts a drink gives: attack, defense or speed. */
	private static int boostOf(ItemDef d) {
		return d.effect() == ItemDef.Effect.ATK_UP ? 0 : d.effect() == ItemDef.Effect.DEF_UP ? 1 : 2;
	}

	/** A drink is wasted while a stronger one still works, or the same one has more than half of its time left. */
	private boolean wasted(ItemDef d) {
		int which = boostOf(d);
		ItemDef now = boost(which);
		return now != null && (now.power() > d.power() || now.power() == d.power() && boostLeft(which) > d.seconds() / 2);
	}

	/** Uses a consumable on this hero; returns true if it did anything. */
	public boolean useItem(Level level, ItemDef item) {
		if (item == null || item.type() != ItemDef.Type.CONSUMABLE) {
			return false;
		}
		switch (item.effect()) {
			case HEAL -> {
				if (hp >= maxHp) {
					return false;
				}
				int amount = Math.round(maxHp * item.power());
				hp = Math.min(maxHp, hp + amount);
				if (level != null) {
					level.fx.healBurst(x, y - 8, amount);
				}
			}
			case SPARK -> {
				if (spark >= stats.maxSpark) {
					return false;
				}
				spark = Math.min(stats.maxSpark, spark + item.power());
			}
			case ATK_UP, DEF_UP, SPEED_UP -> {
				if (wasted(item)) {
					return false;
				}
				drink(level, item);
			}
			default -> {
				return false;
			}
		}
		if (level != null) {
			level.game.audio().play("drink", 0.6f, 1f);
		}
		return true;
	}

	private void drink(Level level, ItemDef item) {
		switch (item.effect()) {
			case ATK_UP -> {
				atkBuff = item.power();
				atkBuffTime = item.seconds();
				drank(level, 0, item, "Attack");
			}
			case DEF_UP -> {
				defBuff = item.power();
				defBuffTime = item.seconds();
				drank(level, 1, item, "Defense");
			}
			default -> {
				speedBuff = item.power();
				speedBuffTime = item.seconds();
				drank(level, 2, item, "Speed");
			}
		}
	}

	/** What the running attack, defense and speed boost were drunk as. */
	private final ItemDef[] drunk = new ItemDef[3];

	private void drank(Level level, int which, ItemDef item, String what) {
		drunk[which] = item;
		if (level != null) {
			level.fx.text(x, y - 26, what + " +" + Math.round(item.power() * 100) + "%", 0xFFFFE07A, 1.2f);
		}
	}

	/** The drink behind the attack (0), defense (1) or speed (2) boost, or null when none is running. */
	public ItemDef boost(int which) {
		return boostLeft(which) > 0 ? drunk[which] : null;
	}

	/** Seconds until a boost wears off. */
	public float boostLeft(int which) {
		return Math.max(0, which == 0 ? atkBuffTime : which == 1 ? defBuffTime : speedBuffTime);
	}

	// --- getting hurt -------------------------------------------------------------

	@Override
	public boolean hurt(Level level, int amount, float knockX, float knockY, boolean crit) {
		if (state == State.DOWN) {
			return false;
		}
		if (state == State.ROLL && stateTime < 0.2f) {
			dodged(level);
			return false;
		}
		grazing = false;
		boolean hit = super.hurt(level, amount, knockX, knockY, crit);
		if (hit) {
			invulnerable = 0.7f;
			sinceHurt = 0;
			if (state != State.DOWN) {
				state = State.HURT;
				stateTime = 0;
			}
			level.camera.shake(2.2f);
			level.game.audio().play("hurt", 0.7f, level.rng.range(0.95f, 1.05f));
		}
		return hit;
	}

	private ItemDef feather() {
		ItemDef best = null;
		for (ItemDef d : Items.all()) {
			if (d.effect() == ItemDef.Effect.REVIVE && data.count(d.id()) > 0 && (best == null || d.power() < best.power())) {
				best = d;
			}
		}
		return best;
	}

	private void enterDown(Level level) {
		if (state == State.DOWN) {
			return;
		}
		// a feather from the bag catches you once, the plainest one first
		ItemDef feather = this.getClass() == Hero.class ? feather() : null;
		if (feather != null) {
			data.give(feather.id(), -1);
			hp = Math.max(1, Math.round(maxHp * feather.power()));
			invulnerable = 2f;
			level.fx.ring(x, y - 8, 40, 0xFFFFA060);
			level.fx.text(x, y - 28, feather.name() + "!", 0xFFFFC080, 1.6f);
			level.game.audio().play("revive", 0.8f, 1f);
			return;
		}
		state = State.DOWN;
		stateTime = 0;
		downTime = 0;
		level.game.audio().play("down", 0.8f, 1f);
	}

	public boolean down() {
		return state == State.DOWN;
	}

	public void revive(float fraction) {
		hp = Math.max(1, Math.round(maxHp * fraction));
		state = State.MOVE;
		invulnerable = 1.5f;
		downTime = 0;
	}

	// --- drawing ------------------------------------------------------------------

	String frameName() {
		String d = DIR[facing];
		return switch (state) {
			case ATTACK -> "atk" + d + Math.min(2, (int) (stateTime / swingTime() * 3));
			case ROLL -> "roll" + d + Math.min(3, (int) (stateTime / ROLL_TIME * 4));
			case HURT, DOWN -> "hurt" + d + "0";
			case CAST -> "atk" + d + "2";
			default -> pose != null && walkClock <= 0 ? pose : walkClock > 0
					? "walk" + d + ((int) (walkClock / STRIDE) % WALK)
					: "idle" + d + ((int) (idleClock / 0.55f) % 2);
		};
	}

	@Override
	public void renderGround(Canvas g, Level level, float ix, float iy) {
		Sprite shadow = level.sprite("fx.shadow");
		g.sprite(shadow, g.snap(ix + poseX) - shadow.w() / 2f, g.snap(iy) - shadow.h() / 2f, 1, 0x60000000);
	}

	@Override
	public void render(Canvas g, Level level, float ix, float iy) {
		// after a hit the figure flickers, but never goes away: nobody should have to look for themselves in a fight
		boolean shaken = invulnerable > 0 && state != State.ROLL && sinceHurt < 1;
		boolean faint = shaken && (level.calm() || !level.blink(invulnerable, 20));
		int alpha = state == State.DOWN ? 170 : !faint ? 255 : level.calm() ? 150 : 95;
		blade(g, level, g.snap(ix), g.snap(iy - z), alpha, true);
		draw(g, level.game, frameName(), g.snap(ix + poseX), g.snap(iy - z), alpha, flash > 0);
		blade(g, level, g.snap(ix), g.snap(iy - z), alpha, false);
		if (rooted > 0 && state != State.DOWN) {
			drawHeld(g, g.snap(ix), g.snap(iy), rooted);
		}
		if (!level.posing) {
			drawEmote(g, level, ix, g.snap(iy - z) - 27);
		}
	}

	/** Roots (or ice) wrapped round the ankles while something holds the hero in place. */
	private static void drawHeld(Canvas g, float fx, float fy, float left) {
		int a = Math.min(255, Math.round(left * 600)) << 24;
		int dark = a | 0x3E2A1E;
		int light = a | 0x6E8A3A;
		for (int i = 0; i < 5; i++) {
			float bx = fx - 6 + i * 3;
			int h = 3 + (i * 7 % 4);
			g.rect(bx, fy - h, 1, h, dark);
			g.rect(bx + (i % 2 == 0 ? 1 : -1), fy - h - 1, 1, 2, light);
		}
		g.rect(fx - 7, fy - 1, 14, 1, dark);
	}

	/** Draws the layered hero with its colours; also used by menus and the retirement film. */
	public void draw(Canvas g, Game game, String frame, float sx, float sy, int alpha, boolean flashing) {
		paint(g, game, data.look, frame, sx, sy, 1, alpha, age);
		if (flashing) {
			Sprite f = frame(game, frame).layers[FLASH];
			g.sprite(f, sx - f.ox(), sy - f.oy(), 1, game.settings().calm ? 0x50FFFFFF : 0xD0FFFFFF);
		}
	}

	/** Draws any look at any size, for menus and cutscenes. (sx, sy) is the feet position. */
	public static void paint(Canvas g, Game game, SaveGame.Look look, String frame, float sx, float sy, float scale, int alpha, float age) {
		Frame fr = frame(game, frame);
		Sprite[] layers = fr.layers;
		int[] mine = game.skinTones();
		int a = alpha << 24;
		for (int part : HeroLook.DRAW_ORDER) {
			int tint = HeroLook.tone(look, part, mine);
			if (tint >>> 24 == 0) {
				// a part this look does not have, like a beard
				continue;
			}
			if ((part == HeroLook.HAIR || part == HeroLook.BEARD) && age > 0) {
				tint = Mth.lerpColor(tint, 0xFFE8E6E2, Math.min(1, age));
			}
			Sprite s = layers[part];
			g.sprite(s, sx - s.ox() * scale, sy - s.oy() * scale, scale, a | (tint & 0xFFFFFF));
		}
		Sprite body = layers[BODY];
		g.sprite(body, sx - body.ox() * scale, sy - body.oy() * scale, scale, a | 0xFFFFFF);
		paintHat(g, game, look, fr, sx, sy, scale, a | 0xFFFFFF);
	}

	/** The hat from the stall, wherever this frame has the head. */
	private static void paintHat(Canvas g, Game game, SaveGame.Look look, Frame fr, float sx, float sy, float scale, int argb) {
		if (look.hat.isEmpty() || fr.view == 0 || !Hats.exists(look.hat)) {
			return;
		}
		// two pictures of each, for the propeller and the candle; the others are the same twice
		Sprite s = game.atlas().get("hat." + look.hat + "." + fr.view + ((int) (game.time() * 7) & 1));
		g.sprite(s, sx + (fr.headX - s.ox()) * scale, sy + (fr.headY - s.oy()) * scale, scale, argb);
	}

	/** The same figure, darkened almost to nothing: the Wolf at Three borrows it. */
	public static void paintShadow(Canvas g, Game game, SaveGame.Look look, String frame, float sx, float sy, int scale, int alpha) {
		Frame fr = frame(game, frame);
		Sprite[] layers = fr.layers;
		int[] mine = game.skinTones();
		int a = alpha << 24;
		for (int part : HeroLook.DRAW_ORDER) {
			int tint = HeroLook.tone(look, part, mine);
			if (tint >>> 24 == 0) {
				continue;
			}
			tint = Mth.lerpColor(tint, 0xFF140E20, 0.78f);
			Sprite s = layers[part];
			g.sprite(s, sx - s.ox() * scale, sy - s.oy() * scale, scale, a | (tint & 0xFFFFFF));
		}
		Sprite body = layers[BODY];
		g.sprite(body, sx - body.ox() * scale, sy - body.oy() * scale, scale, a | 0x2A2236);
		paintHat(g, game, look, fr, sx, sy, scale, a | 0x4A3E5E);
	}

	/** In the tall pictures: between the boots, and the flame of the lantern. */
	private static final int TALL_X = 22;
	private static final int TALL_Y = 67;
	private static final int FLAME_X = 34;
	private static final int FLAME_Y = 55;

	/**
	 * The hero from head to toe at the size of the talking portraits, breathing and blinking or
	 * waving a hand. (x, feet) is the spot between the boots. As a shadow it is dark all over.
	 */
	public static void paintTall(Canvas g, Game game, SaveGame.Look look, float x, float feet, boolean wave, boolean shadow) {
		float t = game.time();
		float blink = t % 5.4f;
		String pose = wave ? t * 4 % 2 < 1 ? "dollv" : "dollw" : blink > 0.3f && blink < 0.44f ? "dollb" : t % 1.8f < 0.9f ? "doll0" : "doll1";
		Frame fr = frame(game, pose);
		int[] mine = game.skinTones();
		float left = x - TALL_X;
		float top = feet - TALL_Y;
		if (!shadow) {
			Sprite glow = game.atlas().get("fx.glow_s");
			int light = 58 + Math.round(10 * (float) Math.sin(t * 5.3f) + 6 * (float) Math.sin(t * 11.9f));
			g.sprite(glow, left + FLAME_X - glow.w() / 2f, top + FLAME_Y + fr.headY - glow.h() / 2f, 1, light << 24 | 0xFFC860);
		}
		int a = (shadow ? 215 : 255) << 24;
		for (int part : HeroLook.DRAW_ORDER) {
			int tint = HeroLook.tone(look, part, mine);
			if (tint >>> 24 != 0) {
				g.draw(fr.layers[part], x, feet, a | (shadow ? Mth.lerpColor(tint, 0xFF140E20, 0.78f) : tint) & 0xFFFFFF);
			}
		}
		g.draw(fr.layers[BODY], x, feet, a | (shadow ? 0x3A3048 : 0xFFFFFF));
		if (Hats.exists(look.hat)) {
			g.sprite(game.atlas().get("hat." + look.hat + ".big"), left, top + fr.headY, 1, a | (shadow ? 0x4A3E5E : 0xFFFFFF));
		}
	}

	/** The white (or red) flash over a hurt figure, at any size. */
	public static void paintFlash(Canvas g, Game game, String frame, float sx, float sy, int scale, int argb) {
		Sprite f = frame(game, frame).layers[FLASH];
		g.sprite(f, sx - f.ox() * scale, sy - f.oy() * scale, scale, argb);
	}

	private static final int BODY = HeroLook.PARTS;
	private static final int FLASH = HeroLook.PARTS + 1;
	/** Every frame drawn so far, looked up once rather than on every draw. Render thread only. */
	private static final Map<String, Frame> FRAMES = new HashMap<>();
	private static Atlas framesFrom;

	/** How many pixels lower the head is in a pose than when the hero stands still. */
	static int headY(Game game, String frame) {
		return frame(game, frame).headY;
	}

	/** One frame: its layers, which way it looks (0 when a hat would not sit on it) and where its head went. */
	private record Frame(Sprite[] layers, char view, int headX, int headY) {
	}

	private static Frame frame(Game game, String name) {
		Atlas atlas = game.atlas();
		if (atlas != framesFrom) {
			FRAMES.clear();
			framesFrom = atlas;
		}
		Frame f = FRAMES.get(name);
		if (f == null) {
			Sprite[] layers = new Sprite[HeroLook.PARTS + 2];
			for (int i = 0; i < HeroLook.PARTS; i++) {
				layers[i] = atlas.get("hero." + HeroLook.LAYER[i] + "." + name);
			}
			layers[BODY] = atlas.get("hero.body." + name);
			layers[FLASH] = atlas.find("hero.flash." + name);
			f = headOf(name, layers);
			FRAMES.put(name, f);
		}
		return f;
	}

	/** How far each pose moves the head from where it is standing still; matches tools/art/hero.py. */
	private static Frame headOf(String name, Sprite[] layers) {
		if (name.equals("sit")) {
			return new Frame(layers, 'd', 0, 3);
		}
		if (name.equals("sleep")) {
			return new Frame(layers, (char) 0, 0, 0);
		}
		if (name.startsWith("doll")) {
			// the tall one, which breathes a pixel down and up
			return new Frame(layers, (char) 0, 0, name.endsWith("1") ? 1 : 0);
		}
		char view = name.charAt(name.length() - 2);
		int n = name.charAt(name.length() - 1) - '0';
		if (name.startsWith("roll") && (n == 1 || n == 2)) {
			// heels over head, and the hat held on to with both hands
			return new Frame(layers, (char) 0, 0, 0);
		}
		int dy = switch (name.substring(0, name.length() - 2)) {
			case "idle" -> n;
			case "walk" -> n % 3 == 2 ? 0 : 1;
			case "atk" -> n < 2 ? 1 : 0;
			case "hurt" -> 1;
			case "roll" -> n == 0 ? 4 : 3;
			case "yawn" -> -n;
			case "sit" -> 4 + n;
			case "doze" -> 5 + n;
			default -> 0;
		};
		int dx = name.startsWith("hurt") ? 1 : view != 'l' && view != 'r' ? 0 : name.startsWith("roll") ? n == 0 ? 2 : 1 : name.startsWith("atk") && n == 1 ? 1 : 0;
		dx = view == 'l' ? -dx : dx;
		return new Frame(layers, view, dx, dy);
	}
}
