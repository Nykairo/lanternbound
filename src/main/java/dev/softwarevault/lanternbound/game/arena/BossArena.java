package dev.softwarevault.lanternbound.game.arena;

import java.util.LinkedHashMap;
import java.util.Map;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.entity.Boss;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.scene.DefeatScene;
import dev.softwarevault.lanternbound.game.scene.ResultsScene;
import dev.softwarevault.lanternbound.game.scene.WorldScene;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.world.Level;

/** A boss fight. Winning sets "boss.ID" and carries on with the story label it was given. */
public final class BossArena extends Arena {
	private final String bossId;
	private final String after;
	private BossDef def;
	private Boss boss;
	private float endClock = -1;
	private boolean won;
	private float barShown = 1;

	public BossArena(String bossId, String after) {
		this.bossId = bossId;
		this.after = after == null ? "" : after;
	}

	@Override
	public String title() {
		return def == null ? "Boss" : def.name();
	}

	/** Bosses that "match your strength" sit one level above the hero, never below level 5. */
	public static int levelFor(BossDef def, int heroLevel) {
		return def.level() <= 0 ? Math.max(5, heroLevel + 1) : def.level();
	}

	@Override
	public Level build(WorldScene world) {
		Game game = world.level().game;
		SaveGame save = game.save();
		def = Bosses.get(bossId);
		RegionDef region = Regions.get(def.region());
		long seed = game.rng.nextLong();
		char water = switch (def.id()) {
			case "drowned_bell" -> '~';
			case "qorrath" -> 'L';
			default -> 0;
		};
		var map = ArenaMap.build("boss_" + bossId, def.name(), region.set(), def.music(),
				def.id().equals("vigil") ? "dusk" : world.level().map.sky, Math.min(0.6f, world.level().map.dark),
				28, 20, def.floor(), def.wall(), region.arenaProps(), water, seed);
		level = new Level(game, map, region, seed);
		int[] s = map.spawn("start");
		float[] start = level.nearestFree(s[0] * Level.T + Level.T / 2f, s[1] * Level.T + Level.T - 2, 6);
		Hero hero = new Hero(save.hero, start[0], start[1]);
		hero.facing = Hero.UP;
		hero.healFull();
		level.hero = hero;
		level.add(hero);
		int[] b = map.spawn("boss");
		float[] p = level.nearestFree(b[0] * Level.T + Level.T / 2f, b[1] * Level.T + Level.T / 2f, def.radius());
		boss = new Boss(def, levelFor(def, save.hero.level), p[0], p[1], save.coop != null);
		level.add(boss);
		return level;
	}

	@Override
	public void start(WorldScene world) {
		world.banner(def.name(), def.title());
		level.game.audio().play("boss_intro", 0.8f, 1f);
	}

	@Override
	public void tick(WorldScene world, float dt) {
		super.tick(world, dt);
		barShown = Mth.approach(barShown, boss.hp / (float) boss.maxHp, dt * 0.6f);
		if (endClock >= 0) {
			endClock += dt;
			if (endClock > (won ? 2.2f : 1.6f) && !over) {
				over = true;
				finish(world);
			}
			return;
		}
		if (boss.finished) {
			won = true;
			endClock = 0;
			level.game.audio().music(null);
			level.game.audio().play("victory", 0.9f, 1f);
			return;
		}
		if (!boss.dying() && wiped(world)) {
			won = false;
			endClock = 0;
			level.game.audio().play("defeat", 0.8f, 1f);
		}
	}

	private void finish(WorldScene world) {
		Game game = level.game;
		SaveGame save = game.save();
		if (!won) {
			game.push(new DefeatScene(game, def.name(),
					() -> world.startArena(new BossArena(bossId, after)),
					() -> {
						world.leaveArena();
						if (game.script().has(bossId + "_retreat")) {
							world.afterTravel(bossId + "_retreat");
						}
					}));
			return;
		}
		boolean first = !save.world.flags.contains("boss." + bossId);
		save.world.flags.add("boss." + bossId);
		save.stats.add("bosses", 1);
		game.core.deed(1, "boss:" + bossId, "boss");
		// a boss that grows with you pays for the level it was fought at
		long full = def.level() <= 0 ? Bosses.expFor(boss.lvl) : def.exp();
		long purse = def.level() <= 0 ? Math.max(150, boss.lvl * 25L) : def.glimmers();
		long exp = first ? full : Math.max(1, full / 10);
		long glimmers = first ? purse : purse / 5;
		game.giveItem("glimmers", (int) glimmers);
		Map<String, Integer> loot = new LinkedHashMap<>(world.loot());
		loot.merge("glimmers", (int) glimmers, Integer::sum);
		game.push(new ResultsScene(game, def.name() + " defeated", def.title(), exp, loot, true, () -> {
			world.leaveArena();
			if (!after.isEmpty()) {
				world.afterTravel(after);
			}
		}));
	}

	@Override
	public void forfeit(WorldScene world) {
		over = true;
		world.leaveArena();
	}

	@Override
	public void renderHud(WorldScene world, Canvas g, float alpha) {
		Font f = level.game.font();
		int w = Math.min(220, g.width() - 140);
		int x = Math.max((g.width() - w) / 2, 124); // keep clear of the skill and item slots
		w = Math.min(w, g.width() - x - 8);
		int y = g.height() - 22;
		if (boss.awake() && !boss.dying()) {
			String name = def.name();
			f.outline(g, name, x, y - 10, Colors.GOLD_LIGHT, 0xFF120D1C);
			g.rect(x - 2, y - 1, w + 4, 8, 0xFF120D1C);
			g.rect(x, y + 1, w, 4, 0xFF2A1426);
			g.rect(x, y + 1, Math.round(w * barShown), 4, 0xFFFFF1E0);
			float frac = boss.hp / (float) boss.maxHp;
			g.rect(x, y + 1, Math.round(w * frac), 4, Colors.RED);
			g.rect(x, y + 1, Math.round(w * frac), 1, 0xFFFF9A8A);
			for (int i = 1; i < def.stages().size(); i++) {
				int tx = x + Math.round(w * def.stages().get(i).below());
				g.rect(tx, y, 1, 6, 0xFFF6B93B);
			}
			if (boss.shielded()) {
				// Vigil's lamps are burning: the bar wears a gold rim until they're out
				int glow = ((int) (level.time * 4) & 1) == 0 ? 0xFFFFE07A : 0xFFF6B93B;
				g.frame(x - 3, y - 2, w + 6, 10, glow);
				f.outline(g, "shielded", x + w - f.width("shielded"), y - 10, glow, 0xFF120D1C);
			}
		}
		if (endClock >= 0) {
			float a = Math.min(1, endClock / 0.8f);
			String big = won ? "Victory" : "Fallen";
			int bw = f.bigWidth(big, 3);
			f.big(g, big, g.width() / 2f - bw / 2f, g.height() / 2f - 30, 3,
					Mth.withAlpha(won ? Colors.GOLD_LIGHT : Colors.RED_LIGHT, a), Mth.withAlpha(0xFF120D1C, a));
		}
		drawRevive(g, alpha);
	}
}
