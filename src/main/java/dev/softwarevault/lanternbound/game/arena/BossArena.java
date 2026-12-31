package dev.softwarevault.lanternbound.game.arena;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.content.Rematch;
import dev.softwarevault.lanternbound.game.content.Lessons;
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
import dev.softwarevault.lanternbound.game.scene.RematchScene;
import dev.softwarevault.lanternbound.game.scene.ResultsScene;
import dev.softwarevault.lanternbound.game.scene.WorldScene;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.world.Level;
import dev.softwarevault.lanternbound.game.world.MapData;
import dev.softwarevault.lanternbound.game.world.Wash;

/**
 * A boss fight. Winning sets "boss.ID" and carries on with the story label it was given. A
 * rematch from the bell in Lanternvale does neither: it runs a stopwatch instead.
 */
public final class BossArena extends Arena {
	private final String bossId;
	private final String after;
	private final boolean rematch;
	/** Seconds since the boss woke up, for a rematch. */
	private float watch;
	private boolean stopped;
	private BossDef def;
	private Boss boss;
	private float endClock = -1;
	private boolean won;
	private float barShown = 1;

	public BossArena(String bossId, String after) {
		this(bossId, after, false);
	}

	private BossArena(String bossId, String after, boolean rematch) {
		this.bossId = bossId;
		this.after = after == null ? "" : after;
		this.rematch = rematch;
	}

	/** Calls a beaten boss back for another go against the clock. */
	public static BossArena rematch(String bossId) {
		return new BossArena(bossId, "", true);
	}

	public boolean isRematch() {
		return rematch;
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
		// a rematch rings from Lanternvale, but the fight still looks like the place it belongs to
		MapData place = rematch ? WorldScene.map(def.region()) : world.level().map;
		var map = ArenaMap.build("boss_" + bossId, def.name(), region.set(), def.music(),
				def.id().equals("vigil") ? "dusk" : place.sky, Math.min(0.6f, place.dark),
				28, 20, def.floor(), def.wall(), region.arenaProps(), water, pieces(def.id()), seed);
		level = new Level(game, map, region, seed);
		if (def.id().equals("last_grey")) {
			// nothing here has a colour but the hero, and wherever somebody has called them by name
			level.wash = new Wash();
		}
		int[] s = map.spawn("start");
		float[] start = level.nearestFree(s[0] * Level.T + Level.T / 2f, s[1] * Level.T + Level.T - 2, 6);
		Hero hero = new Hero(save.hero, start[0], start[1]);
		hero.facing = Hero.UP;
		hero.healFull();
		level.hero = hero;
		level.add(hero);
		int[] b = map.spawn("boss");
		float[] p = level.nearestFree(b[0] * Level.T + Level.T / 2f, b[1] * Level.T + Level.T / 2f, def.radius());
		int lvl = rematch ? Rematch.level(def, save.hero.level) : levelFor(def, save.hero.level);
		boss = new Boss(def, lvl, p[0], p[1], save.coop != null);
		level.add(boss);
		level.roomAbove(48);
		watchBoss();
		return level;
	}

	/** What always stands in this one's arena, whatever else grows there. */
	private static List<String> pieces(String boss) {
		return switch (boss) {
			case "last_grey" -> List.of("lantern_cold 14 5", "hive_row 7 6", "hive_row 20 6");
			default -> List.of();
		};
	}

	/** The camera takes the boss in when it wakes and when it falls, and leans toward it in between. */
	private void watchBoss() {
		boolean show = !boss.awake() || boss.dying();
		level.lookAt(boss.x, boss.y - 38, boss.finished ? 0 : show ? 0.7f : 0.24f);
	}

	@Override
	public void start(WorldScene world) {
		// the first time there is a moment to look at each other; whoever comes back wants to get on with it
		float entrance = rematch || LOST.containsKey(bossId) ? 1.4f : 2.1f;
		boss.entrance(entrance);
		world.name(boss, def.name(), rematch ? "Back for another go, at level " + boss.lvl : def.title(), entrance + 0.7f);
		level.game.audio().play("boss_intro", 0.8f, 1f);
	}

	@Override
	public void tick(WorldScene world, float dt) {
		super.tick(world, dt);
		watchBoss();
		barShown = Mth.approach(barShown, boss.hp / (float) boss.maxHp, dt * 0.6f);
		stopped |= boss.dying() || boss.finished;
		if (boss.dying() && level.wash != null && !level.wash.flooding()) {
			level.wash.flood(boss.x, boss.y - 10, (float) Math.hypot(level.pw, level.ph));
			level.game.audio().play("colour", 0.7f, 1f);
		}
		if (boss.awake() && !stopped && endClock < 0) {
			watch += dt;
		}
		if (level.hero.hp < healthy && boss.doing() != null) {
			pain.merge(boss.doing(), healthy - level.hero.hp, Integer::sum);
		}
		healthy = level.hero.hp;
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
			level.game.music(null);
			level.game.audio().play("victory", 0.9f, 1f);
			return;
		}
		if (!boss.dying() && wiped(world)) {
			won = false;
			endClock = 0;
			level.game.audio().play("defeat", 0.8f, 1f);
		}
	}

	/** How often each boss has won in a row since the game was started, so nobody is told the same thing twice. */
	private static final Map<String, Integer> LOST = new java.util.HashMap<>();
	/** What the hero has lost so far, by what the boss was doing at the time. */
	private final Map<BossDef.Move.Kind, Integer> pain = new java.util.EnumMap<>(
			BossDef.Move.Kind.class);
	private int healthy;

	private void finish(WorldScene world) {
		Game game = level.game;
		SaveGame save = game.save();
		if (!won) {
			int lost = LOST.merge(bossId, 1, Integer::sum);
			game.push(new DefeatScene(game, def.name(), Lessons.after(def, pain, lost),
					() -> world.startArena(new BossArena(bossId, after, rematch)),
					() -> retreat(world)));
			return;
		}
		LOST.remove(bossId);
		if (rematch) {
			finishRematch(world, game, save);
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
		world.owe(after);
		game.push(new ResultsScene(game, def.name() + " defeated", def.title(), exp, loot, true, () -> {
			world.leaveArena();
			if (!after.isEmpty()) {
				world.afterTravel(after);
			}
		}));
	}

	/** The time, the medal, and a bit of pocket money; the story never hears about it. */
	private void finishRematch(WorldScene world, Game game, SaveGame save) {
		long millis = Math.round(watch * 1000.0);
		long day = game.day();
		long exp = Rematch.exp(save, day);
		int glimmers = Rematch.glimmers(boss.lvl, save, day);
		Rematch.count(save, day);
		boolean best = Rematch.record(save, bossId, millis);
		int medal = Rematch.medal(def, millis);
		save.stats.add("bosses", 1);
		game.core.deed(1, "boss:" + bossId, "boss");
		game.giveItem("glimmers", glimmers);
		Map<String, Integer> loot = new LinkedHashMap<>(world.loot());
		loot.merge("glimmers", glimmers, Integer::sum);
		String sub = Rematch.time(millis) + (medal > 0 ? ", " + Rematch.medalName(medal).toLowerCase(java.util.Locale.ROOT) + " medal" : "")
				+ (best ? ". Best yet!" : ". Best: " + Rematch.time(Rematch.best(save, bossId)));
		game.push(new ResultsScene(game, def.name() + ", again", sub, exp, loot, true, () -> {
			world.leaveArena();
			game.push(new RematchScene(game, world, bossId));
		}));
	}

	@Override
	public void forfeit(WorldScene world) {
		over = true;
		retreat(world);
	}

	/** Out of the fight without having won it, with a word about how that went. */
	private void retreat(WorldScene world) {
		world.leaveArena();
		if (!rematch && level.game.script().has(bossId + "_retreat")) {
			world.afterTravel(bossId + "_retreat");
		}
	}

	@Override
	public void renderHud(WorldScene world, Canvas g, float alpha) {
		Font f = level.game.font();
		int w = Math.min(220, g.width() - 140);
		int x = Math.max((g.width() - w) / 2, 131); // keep clear of the skill and item slots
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
		if (rematch && boss.awake()) {
			stopwatch(g, f);
		}
		if (endClock >= 0 && !over) {
			float a = Math.min(1, endClock / 0.8f);
			String big = won ? "Victory" : "Fallen";
			int bw = f.bigWidth(big, 3);
			f.big(g, big, g.width() / 2f - bw / 2f, g.height() / 2f - 30, 3,
					Mth.withAlpha(won ? Colors.GOLD_LIGHT : Colors.RED_LIGHT, a), Mth.withAlpha(0xFF120D1C, a));
		}
		drawRevive(g, alpha);
	}

	/** The clock over a rematch: the time so far, and which medal it is still good for. */
	private void stopwatch(Canvas g, Font f) {
		long now = Math.round(watch * 1000.0);
		String t = Rematch.time(now);
		int medal = Rematch.medal(def, Math.max(1, now));
		int w = f.width("0:00.0") + 30;
		int x = (g.width() - w) / 2;
		int y = 6;
		g.rect(x, y, w, 15, 0xC0120D1C);
		g.frame(x, y, w, 15, stopped ? Colors.GOLD : 0xFF6E5A96);
		g.sprite(level.sprite("ui.medal." + medal), x + 3, y, 1, Canvas.WHITE);
		f.draw(g, t, x + 20, y + 4, stopped ? Colors.GOLD_LIGHT : Colors.TEXT);
		long best = Rematch.best(level.game.save(), bossId);
		if (best > 0) {
			String b = "best " + Rematch.time(best);
			f.outline(g, b, (g.width() - f.width(b)) / 2f, y + 18, Colors.TEXT_DIM, 0xFF120D1C);
		}
	}
}
