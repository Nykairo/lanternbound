package dev.softwarevault.lanternbound.game.arena;

import java.util.LinkedHashMap;
import java.util.Map;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.combat.HeroStats;
import dev.softwarevault.lanternbound.game.data.Enemies;
import dev.softwarevault.lanternbound.game.data.EnemyDef;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.entity.Enemy;
import dev.softwarevault.lanternbound.game.entity.Entity;
import dev.softwarevault.lanternbound.game.entity.Hero;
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

	private final String regionId;
	private final int tier;
	private RegionDef region;
	private int foeLevel;
	private int wave;
	private int waves;
	private float waveClock;
	private boolean waveLive;
	private float endClock = -1;
	private boolean won;

	public PatrolArena(String regionId, int tier) {
		this.regionId = regionId;
		this.tier = tier;
	}

	@Override
	public String title() {
		return TIER_NAMES[tier];
	}

	/** The level foes have on this tier for a hero of the given level. */
	public static int foeLevel(RegionDef region, int tier, int heroLevel) {
		int base = region.level() <= 0 ? Math.max(3, heroLevel) : region.level();
		return Math.min(HeroStats.MAX_LEVEL + 5, base + tier * 3);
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
		waves = tier == 2 ? 4 : 3;
		long seed = game.rng.nextLong();
		var map = ArenaMap.build("patrol_" + regionId, region.name() + " patrol", region.set(), region.music(),
				tier == 2 ? "night" : world.level().map.sky, tier == 2 ? Math.max(0.55f, world.level().map.dark) : world.level().map.dark,
				30, 20, region.arenaFloor(), region.arenaWall(), region.arenaProps(), (char) 0, seed);
		level = new Level(game, map, region, seed);
		int[] s = map.spawn("start");
		Hero hero = new Hero(save.hero, s[0] * Level.T + Level.T / 2f, s[1] * Level.T + Level.T - 2);
		hero.facing = Hero.UP;
		Hero old = world.level().hero;
		hero.hp = old.hp;
		hero.spark = old.spark;
		level.hero = hero;
		level.add(hero);
		return level;
	}

	@Override
	public void start(WorldScene world) {
		wave = 0;
		waveClock = 1.4f;
		world.banner(title(), region.name() + "  Lv " + foeLevel);
		level.game.audio().play("patrol_start", 0.7f, 1f);
	}

	@Override
	public void tick(WorldScene world, float dt) {
		super.tick(world, dt);
		if (endClock >= 0) {
			endClock += dt;
			if (endClock > 1.6f && !over) {
				over = true;
				finish(world);
			}
			return;
		}
		if (wiped(world)) {
			won = false;
			endClock = 0;
			level.game.audio().play("defeat", 0.8f, 1f);
			return;
		}
		if (waveLive && level.livingEnemies() == 0) {
			waveLive = false;
			if (wave >= waves) {
				won = true;
				endClock = 0;
				level.game.audio().play("victory", 0.8f, 1f);
				return;
			}
			waveClock = 1.6f;
		}
		if (!waveLive) {
			waveClock -= dt;
			if (waveClock <= 0) {
				spawnWave(world);
			}
		}
	}

	private void spawnWave(WorldScene world) {
		wave++;
		waveLive = true;
		int count = 3 + wave * 2 + tier;
		if (world.partner() != null) {
			count += 2;
		}
		for (int i = 0; i < count; i++) {
			String id = region.foes().get(level.rng.nextInt(region.foes().size()));
			spawn(Enemies.get(id), foeLevel + level.rng.nextInt(2));
		}
		if (wave == waves && !region.elite().isEmpty()) {
			spawn(Enemies.get(region.elite()), foeLevel + 1);
			if (tier == 2) {
				spawn(Enemies.get(region.elite()), foeLevel + 1);
			}
		}
		world.banner("Wave " + wave + " of " + waves, wave == waves ? "Something bigger is coming" : "");
		level.game.audio().play("wave", 0.6f, 1f);
	}

	private void spawn(EnemyDef def, int lvl) {
		Hero hero = level.hero;
		for (int tries = 0; tries < 30; tries++) {
			float x = level.rng.range(Level.T * 3f, level.pw - Level.T * 3f);
			float y = level.rng.range(Level.T * 3f, level.ph - Level.T * 3f);
			if (Math.hypot(x - hero.x, y - hero.y) < 80 || level.blocked(x, y, def.radius(), def.flying())) {
				continue;
			}
			Enemy e = new Enemy(def, lvl, x, y);
			e.wave = wave;
			level.add(e);
			level.fx.poof(x, y - 4, 0xFFB8A8D8);
			return;
		}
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
			if (tier > 0 && level.rng.chance(tier == 2 ? 0.6 : 0.3)) {
				game.giveItem("echo_crate", 1);
				world.tallyLoot("echo_crate", 1);
			}
		}
		Map<String, Integer> loot = new LinkedHashMap<>(world.loot());
		String title = won ? title() + " cleared" : "Knocked out";
		String sub = won ? region.name() : "You keep what you picked up.";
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
			if (e instanceof Enemy en && !en.dead() && !en.removed) {
				left++;
			}
		}
		String foes = left + (left == 1 ? " foe left" : " foes left");
		int w = Math.max(f.width(text), f.width(foes)) + 16;
		int x = g.width() - w - 4;
		g.rect(x, 4, w, 26, 0x99120D1C);
		f.shadow(g, text, x + 8, 7, Colors.GOLD_LIGHT);
		f.draw(g, foes, x + 8, 17, Colors.TEXT_DIM);
		if (endClock >= 0) {
			float a = Math.min(1, endClock / 0.6f);
			String big = won ? "Cleared!" : "Knocked out";
			int bw = f.bigWidth(big, 2);
			f.big(g, big, g.width() / 2f - bw / 2f, g.height() / 2f - 20, 2,
					Mth.withAlpha(won ? Colors.GOLD_LIGHT : Colors.RED_LIGHT, a), Mth.withAlpha(0xFF120D1C, a));
		}
		drawRevive(g, alpha);
	}
}
