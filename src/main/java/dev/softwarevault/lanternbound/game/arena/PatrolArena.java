package dev.softwarevault.lanternbound.game.arena;

import java.util.LinkedHashMap;
import java.util.Map;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.combat.HeroStats;
import dev.softwarevault.lanternbound.game.content.Ghosts;
import dev.softwarevault.lanternbound.game.content.Mayors;
import dev.softwarevault.lanternbound.game.data.Bounties;
import dev.softwarevault.lanternbound.game.data.Enemies;
import dev.softwarevault.lanternbound.game.data.EnemyDef;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.entity.Enemy;
import dev.softwarevault.lanternbound.game.entity.Entity;
import dev.softwarevault.lanternbound.game.entity.FallingStar;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.entity.Pickup;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.scene.ResultsScene;
import dev.softwarevault.lanternbound.game.scene.WorldScene;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * A patrol: waves of the region's foes in a clearing. Loot is the point; the experience
 * is small on purpose and shrinks after the first few patrols of a day.
 */
public final class PatrolArena extends Arena {
	public static final String[] TIER_NAMES = {"Patrol", "Hard patrol", "Nightwatch"};
	/** Patrols per day that pay full experience. */
	public static final int FULL_PATROLS = 4;

	private static final Map<String, Integer> lastPlace = new java.util.HashMap<>();

	private final String regionId;
	private final int tier;
	private final int place;
	private RegionDef region;
	private int foeLevel;
	private int wave;
	private int waves;
	private float waveClock;
	private boolean waveLive;
	private float endClock = -1;
	private boolean won;
	/** Somebody with a round to finish, or null on an ordinary patrol. */
	private LastRound round;
	/** What turns up halfway through that nobody planned for, or an empty string; and once it has, the thing itself. */
	private String planned = "";
	private Surprise surprise;
	private boolean setUp;

	public PatrolArena(String regionId, int tier) {
		this(regionId, tier, -1);
	}

	/** @param place which of the isle's places it is fought in, or -1 for any but the last one */
	public PatrolArena(String regionId, int tier, int place) {
		this.regionId = regionId;
		this.tier = tier;
		this.place = place;
	}

	/** Decides what will turn up halfway through, instead of leaving it to luck: one of {@link #surprises()}, or an empty string. */
	public PatrolArena with(String surprise) {
		planned = surprise;
		setUp = true;
		return this;
	}

	public static java.util.List<String> surprises() {
		return Surprise.KINDS;
	}

	/** How many places this isle has for its patrols. */
	public static int places(RegionDef region) {
		return Grounds.all(region).size();
	}

	@Override
	public String title() {
		return TIER_NAMES[tier];
	}

	/** The level foes have on this tier for a hero of the given level. */
	public static int foeLevel(RegionDef region, int tier, int heroLevel) {
		// a plain patrol sits just under the suggested level; the harder ones climb from there
		int base = region.level() <= 0 ? Math.max(3, heroLevel) : region.level();
		return Math.max(1, Math.min(HeroStats.MAX_LEVEL + 5, base - 1 + tier * 3));
	}

	/** Experience for finishing a patrol, before the daily falloff. */
	public static long baseExp(int heroLevel, int tier) {
		long need = HeroStats.expToNext(Math.min(heroLevel, HeroStats.MAX_LEVEL - 1));
		return Math.max(3, Math.round(need * 0.025 * (1 + tier * 0.5)));
	}

	@Override
	public Level build(WorldScene world) {
		Game game = world.level().game;
		SaveGame save = game.save();
		region = Regions.get(regionId);
		foeLevel = foeLevel(region, tier, save.hero.level);
		Ghosts.Ghost ghost = Ghosts.joins(world.story(), regionId);
		if (ghost != null) {
			// an old round brings out more than the usual lot, however quiet the place has become
			foeLevel = Math.max(foeLevel, Math.min(HeroStats.MAX_LEVEL, save.hero.level - 2 + tier));
		}
		waves = tier == 2 ? 4 : 3;
		long seed = game.rng.nextLong();
		// never the same place twice in a row
		int pick = place >= 0 ? place : lastPlace.merge(regionId, 1 + game.rng.nextInt(Math.max(1, places(region) - 1)), Integer::sum);
		var map = ArenaMap.patrol(region, region.name() + " patrol",
				tier == 2 ? "night" : world.level().map.sky, tier == 2 ? Math.max(0.55f, world.level().map.dark) : world.level().map.dark,
				Grounds.of(region, pick), game.rng.chance(0.5), seed);
		level = new Level(game, map, region, seed);
		int[] s = map.spawn("start");
		float[] start = level.nearestFree(s[0] * Level.T + Level.T / 2f, s[1] * Level.T + Level.T - 2, 6);
		Hero hero = new Hero(save.hero, start[0], start[1]);
		hero.facing = Hero.UP;
		Hero old = world.level().hero;
		hero.hp = old.hp;
		hero.spark = old.spark;
		level.hero = hero;
		level.add(hero);
		if (ghost != null) {
			round = new LastRound(ghost, level);
		} else if (!setUp) {
			planned = Surprise.pick(game.rng, tier, map.dark, save.stats.get("patrols"));
		}
		return level;
	}

	@Override
	public void start(WorldScene world) {
		wave = 0;
		waveClock = 1.4f;
		world.banner(round == null ? title() : "The Last Round", region.name() + "  Lv " + foeLevel);
		if (round != null) {
			round.start();
			waveClock = 3.2f;
		}
		level.game.audio().play("patrol_start", 0.7f, 1f);
	}

	@Override
	public void tick(WorldScene world, float dt) {
		super.tick(world, dt);
		if (surprise != null && !surprise.done) {
			surprise.age += dt;
			surprise.tick(dt);
		}
		if (endClock >= 0) {
			endClock += dt;
			if (won) {
				gather();
			}
			if (endClock > 1.6f && !over) {
				over = true;
				finish(world);
			}
			return;
		}
		if (wiped(world)) {
			won = false;
			endClock = 0;
			wrapUp();
			level.game.audio().play("defeat", 0.8f, 1f);
			return;
		}
		if (round != null) {
			round.tick(dt);
		}
		// the second half of a wave comes in once the first is thinned out, or after a while
		if (waveLive && backup > 0) {
			backupClock -= dt;
			if (backupClock <= 0 || level.livingEnemies() <= 1) {
				for (int i = 0; i < backup; i++) {
					String id = region.foes().get(level.rng.nextInt(region.foes().size()));
					spawn(Enemies.get(id), foeLevel + level.rng.nextInt(2));
				}
				backup = 0;
				level.game.audio().play("summon", 0.4f, 1.1f);
			}
		}
		if (waveLive) {
			waveTime += dt;
			if (!planned.isEmpty() && surprise == null && wave == 2 && waveTime > 2.5f && level.livingEnemies() > 0) {
				surprise = Surprise.make(planned, level, foeLevel);
				surprise.start(world);
			}
			if (waveTime > 75 && waveTime - dt <= 75) {
				callStragglers();
			}
		}
		if (waveLive && backup == 0 && level.livingEnemies() == 0) {
			waveLive = false;
			if (round != null && round.lit() < Math.min(3, wave)) {
				round.light();
			}
			finished = wave >= waves;
			waveClock = 1.6f;
		}
		if (!waveLive && (round == null || !round.busy())) {
			if (finished) {
				won = true;
				endClock = 0;
				wrapUp();
				level.game.audio().play("victory", 0.8f, 1f);
				return;
			}
			waveClock -= dt;
			if (waveClock <= 0) {
				spawnWave(world);
			}
		}
	}

	private void wrapUp() {
		if (surprise != null && !surprise.done) {
			surprise.end(won);
		}
		for (Entity e : level.entities) {
			if (e instanceof FallingStar) {
				e.removed = true;
			}
		}
	}

	/** Whatever is still lying around comes to the winner instead of vanishing. */
	private void gather() {
		for (Entity e : level.entities) {
			if (e instanceof Pickup p) {
				p.home();
			}
		}
	}

	/** The last wave is down; all that is left is whatever still has to be lit. */
	private boolean finished;
	private int backup;
	private float backupClock;
	private float waveTime;

	/** Anything that got knocked somewhere the hero can't follow comes back out. */
	private void callStragglers() {
		for (Enemy e : level.enemies()) {
			if (!e.dead() && !e.def.flying() && !canReach(e.x, e.y)) {
				float[] p = level.nearestFree(level.pw / 2f, level.ph / 2f, e.radius);
				level.fx.poof(e.x, e.y - 4, 0xFFB8A8D8);
				e.x = e.prevX = p[0];
				e.y = e.prevY = p[1];
				level.fx.poof(e.x, e.y - 4, 0xFFB8A8D8);
			}
		}
	}

	private void spawnWave(WorldScene world) {
		wave++;
		waveLive = true;
		waveTime = 0;
		int count = 2 + wave + tier;
		if (world.partner() != null) {
			count += 2;
		}
		// half now, half a little later, so a wave is a fight and not a pile-on
		backup = count / 2;
		backupClock = 6f;
		for (int i = 0; i < count - backup; i++) {
			String id = region.foes().get(level.rng.nextInt(region.foes().size()));
			spawn(Enemies.get(id), foeLevel + level.rng.nextInt(2));
		}
		// Beast Season, while that perk is in office: elites and wanted beasts come out halfway too
		boolean beasts = level.game.core.perk() == Mayors.Perk.BEASTS && wave == (waves + 1) / 2;
		if ((wave == waves || beasts) && !region.elite().isEmpty()) {
			spawn(Enemies.get(region.elite()), foeLevel + 1);
			if (tier == 2 && !beasts) {
				spawn(Enemies.get(region.elite()), foeLevel + 1);
			}
		}
		if (wave == waves || beasts) {
			wanted(world);
		}
		if (round != null) {
			round.wave();
		}
		world.banner("Wave " + wave + " of " + waves, wave == waves ? "Something bigger is coming" : "");
		level.game.audio().play("wave", 0.6f, 1f);
	}

	/** Tiles the hero can walk to, so nothing ever spawns in a pocket behind the scenery. */
	private boolean[] reachable;

	private boolean[] reachable() {
		if (reachable == null) {
			reachable = new boolean[level.tw * level.th];
			java.util.ArrayDeque<Integer> todo = new java.util.ArrayDeque<>();
			int start = (int) (level.hero.y / Level.T) * level.tw + (int) (level.hero.x / Level.T);
			reachable[start] = true;
			todo.add(start);
			while (!todo.isEmpty()) {
				int c = todo.poll();
				int cx = c % level.tw;
				int cy = c / level.tw;
				int[][] next = {{cx + 1, cy}, {cx - 1, cy}, {cx, cy + 1}, {cx, cy - 1}};
				for (int[] n : next) {
					if (n[0] < 0 || n[1] < 0 || n[0] >= level.tw || n[1] >= level.th) {
						continue;
					}
					int i = n[1] * level.tw + n[0];
					if (!reachable[i] && !level.blocked(n[0] * Level.T + Level.T / 2f, n[1] * Level.T + Level.T / 2f, 6, false)) {
						reachable[i] = true;
						todo.add(i);
					}
				}
			}
		}
		return reachable;
	}

	private boolean canReach(float x, float y) {
		int tx = (int) (x / Level.T);
		int ty = (int) (y / Level.T);
		return tx >= 0 && ty >= 0 && tx < level.tw && ty < level.th && reachable()[ty * level.tw + tx];
	}

	/** Somebody wants a bounty of this region found: it turns up with the last wave. */
	private void wanted(WorldScene world) {
		var game = level.game;
		for (Bounties.BountyDef b : Bounties.in(regionId)) {
			if (!game.save().quests.wants(game.core.quests, "bounty:" + b.id())) {
				continue;
			}
			Enemy e = spawn(Enemies.get(b.foe()), foeLevel + 2);
			if (e != null) {
				e.bounty = b.id();
				e.title = b.name();
				e.tint = b.tint();
				e.maxHp = Math.round(e.maxHp * b.hpMul());
				e.hp = e.maxHp;
				e.boost(b.atkMul());
				world.banner("Wanted: " + b.name(), "It came for you, or you came for it");
				game.audio().play("boss_roar", 0.5f, 1.1f);
			}
			return;
		}
	}

	private Enemy spawn(EnemyDef def, int lvl) {
		Hero hero = level.hero;
		for (int tries = 0; tries < 40; tries++) {
			float x = level.rng.range(Level.T * 3f, level.pw - Level.T * 3f);
			float y = level.rng.range(Level.T * 3f, level.ph - Level.T * 3f);
			if (Math.hypot(x - hero.x, y - hero.y) < 80 || level.blocked(x, y, def.radius(), def.flying()) || !canReach(x, y)) {
				continue;
			}
			Enemy e = new Enemy(def, lvl, x, y);
			e.wave = wave;
			level.add(e);
			level.fx.poof(x, y - 4, 0xFFB8A8D8);
			return e;
		}
		return null;
	}

	@Override
	public void onKill(WorldScene world, Enemy e) {
		// nothing special; the wave check sees the count drop
	}

	private void finish(WorldScene world) {
		Game game = level.game;
		SaveGame save = game.save();
		long exp = 0;
		if (won) {
			long day = game.day();
			if (save.world.patrolDay != day) {
				save.world.patrolDay = day;
				save.world.patrolsToday = 0;
			}
			save.world.patrolsToday++;
			exp = baseExp(save.hero.level, tier);
			if (save.world.patrolsToday > FULL_PATROLS) {
				exp = Math.max(1, exp / 4);
			}
			save.stats.add("patrols", 1);
			save.stats.add("patrols." + regionId, 1);
			if (round != null) {
				world.story().setFlag(round.ghost.flag());
				game.core.deed(1, "ghost:" + round.ghost.id());
			}
			game.core.deed(1, "patrol@" + regionId, tier >= 1 ? "patrol+1@" + regionId : "", tier >= 2 ? "patrol+2@" + regionId : "", "patrol");
			if (tier > 0 && level.rng.chance(tier == 2 ? 0.6 : 0.3)) {
				game.giveItem("echo_crate", 1);
				world.tallyLoot("echo_crate", 1);
			}
		}
		Map<String, Integer> loot = new LinkedHashMap<>(world.loot());
		String title = !won ? "Knocked out" : round != null ? "The round is done" : title() + " cleared";
		String sub = !won ? "You keep what you picked up." : round != null ? "Every lamp is lit" : region.name();
		long gain = exp;
		game.push(new ResultsScene(game, title, sub, gain, loot, won, () -> world.leaveArena()));
	}

	@Override
	public void forfeit(WorldScene world) {
		over = true;
		world.leaveArena();
	}

	@Override
	public void renderHud(WorldScene world, Canvas g, float alpha) {
		Font f = level.game.font();
		String text = "Wave " + Math.max(1, wave) + "/" + waves;
		int left = 0;
		for (Entity e : level.entities) {
			if (e instanceof Enemy en && !en.dead() && !en.removed && !en.guest) {
				left++;
			}
		}
		String foes = left + (left == 1 ? " foe left" : " foes left");
		int w = Math.max(f.width(text), f.width(foes)) + 16;
		int x = g.width() - w - 4;
		g.rect(x, 4, w, 26, 0x99120D1C);
		level.cover(x, 4, w, 26);
		f.shadow(g, text, x + 8, 7, Colors.GOLD_LIGHT);
		f.draw(g, foes, x + 8, 17, Colors.TEXT_DIM);
		if (round != null) {
			round.render(g, alpha, g.width() - 4, 33);
		}
		if (surprise != null && !surprise.done) {
			surprise.render(g, alpha);
		}
		if (endClock >= 0 && !over) {
			float a = Math.min(1, endClock / 0.6f);
			String big = won ? "Cleared!" : "Knocked out";
			int bw = f.bigWidth(big, 2);
			f.big(g, big, g.width() / 2f - bw / 2f, g.height() / 2f - 20, 2,
					Mth.withAlpha(won ? Colors.GOLD_LIGHT : Colors.RED_LIGHT, a), Mth.withAlpha(0xFF120D1C, a));
		}
		drawRevive(g, alpha);
	}
}
