package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.arena.Arena;
import dev.softwarevault.lanternbound.game.arena.BossArena;
import dev.softwarevault.lanternbound.game.arena.PatrolArena;
import dev.softwarevault.lanternbound.game.combat.HeroStats;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.entity.Boss;
import dev.softwarevault.lanternbound.game.entity.Enemy;
import dev.softwarevault.lanternbound.game.entity.Entity;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.entity.Pickup;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.scene.DefeatScene;
import dev.softwarevault.lanternbound.game.scene.PauseScene;
import dev.softwarevault.lanternbound.game.scene.ResultsScene;
import dev.softwarevault.lanternbound.game.scene.SettingsScene;

/**
 * Auto combat: the game's own fighter takes over in patrols and boss fights. Nobody
 * touches the keyboard in these runs; the hero has to manage on its own, at the levels a
 * player would really be at, and switching it on and off has to work from every place
 * the game offers it.
 */
class AutoCombatTest {
	record Outcome(boolean won, float seconds, float progress, int lootLeft) {
	}

	static GameBot hero(Path dir, long seed, int level) throws Exception {
		TestPlatform p = new TestPlatform(dir, UUID.randomUUID(), "Sim");
		GameBot bot = new GameBot(p);
		bot.renderEvery = 4;
		bot.game.rng.setSeed(seed);
		bot.game.newGame(0, "Sim", new SaveGame.Look(), false, s -> {
			s.hero.level = level;
			BossBalanceTest.gearUp(s, level);
		});
		bot.settle();
		return bot;
	}

	static void enter(GameBot bot, Arena arena) {
		bot.world().startArena(arena);
		long guard = bot.ticks;
		while (!bot.world().inArena()) {
			bot.tick();
			if (bot.ticks - guard > 600) {
				fail("the arena never opened");
			}
		}
	}

	/** Runs a fight with auto combat on and nobody at the keyboard. */
	static Outcome handsOff(GameBot bot, Arena arena, int maxSeconds) {
		bot.game.settings().autoCombat = true;
		enter(bot, arena);
		long start = bot.ticks;
		float bossLeft = 1;
		while (bot.ticks - start < 60L * maxSeconds) {
			Scene top = bot.top();
			if (top instanceof ResultsScene || top instanceof DefeatScene) {
				boolean won = top instanceof ResultsScene rs && rs.good();
				int loot = 0;
				for (Entity e : bot.level().entities) {
					if (e instanceof Pickup p && !p.removed) {
						loot++;
					}
				}
				return new Outcome(won, (bot.ticks - start) / 60f, won ? 1f : 1f - bossLeft, loot);
			}
			for (Enemy en : bot.level().enemies()) {
				if (en instanceof Boss b) {
					bossLeft = b.hp / (float) b.maxHp;
				}
			}
			bot.tick();
		}
		fail("a hands-off fight never ended");
		return null;
	}

	static final int RUNS = Integer.parseInt(System.getenv().getOrDefault("LB_AUTO_RUNS", "3"));

	@Test
	void autoCombatHoldsItsOwnAgainstEveryBoss() throws Exception {
		List<String> problems = new ArrayList<>();
		StringBuilder table = new StringBuilder();
		for (Map.Entry<String, Integer> e : BossBalanceTest.GATES.entrySet()) {
			String boss = e.getKey();
			int gate = e.getValue();
			float progress = 0;
			int wins = 0;
			for (int run = 0; run < RUNS; run++) {
				GameBot bot = hero(Files.createTempDirectory("lb-auto-boss"), 7000 + run * 101 + boss.hashCode(), gate);
				Outcome o = handsOff(bot, new BossArena(boss, ""), 360);
				progress += o.progress() / RUNS;
				wins += o.won() ? 1 : 0;
			}
			int strong = Math.min(HeroStats.MAX_LEVEL, gate + 6);
			// one fight in two hundred goes wrong for no good reason, so there is a second try, as there is for everybody
			Outcome big = null;
			for (int run = 0; run < 2 && (big == null || !big.won()); run++) {
				GameBot bot = hero(Files.createTempDirectory("lb-auto-boss"), 9100 + run * 37 + boss.hashCode(), strong);
				big = handsOff(bot, new BossArena(boss, ""), 360);
			}
			table.append(String.format("  %-13s lv%2d: %d/%d wins, %3.0f%% taken | lv%2d: %s in %3.0fs%n", boss, gate, wins, RUNS,
					progress * 100, strong, big.won() ? "won" : "lost", big.seconds()));
			if (progress < 0.75f) {
				problems.add("auto combat only takes " + Math.round(progress * 100) + "% of " + boss + " at level " + gate);
			}
			if (!big.won() && Bosses.get(boss).level() > 0) {
				problems.add("auto combat loses to " + boss + " even at level " + strong);
			}
		}
		System.out.print(table);
		if (!problems.isEmpty()) {
			fail(String.join("\n", problems));
		}
	}

	@Test
	void autoCombatClearsPatrolsAndPicksUpTheLoot() throws Exception {
		int wins = 0;
		int runs = 0;
		StringBuilder table = new StringBuilder();
		for (RegionDef r : Regions.all()) {
			if (r.id().equals("stillcourt") || r.foes().isEmpty()) {
				continue;
			}
			int level = Math.max(4, r.level() <= 0 ? 12 : r.level());
			for (int run = 0; run < 2; run++) {
				GameBot bot = hero(Files.createTempDirectory("lb-auto-patrol"), 500 + run * 17 + r.id().hashCode(), level);
				Outcome o = handsOff(bot, new PatrolArena(r.id(), 0), 300);
				runs++;
				if (o.won()) {
					wins++;
					assertEquals(0, o.lootLeft(), r.id() + ": loot was left on the floor after a won patrol");
				}
				table.append(String.format("  %-12s lv%2d run %d: %s in %3.0fs%n", r.id(), level, run, o.won() ? "won" : "lost", o.seconds()));
			}
		}
		System.out.print(table);
		assertTrue(wins * 4 >= runs * 3, "auto combat won only " + wins + " of " + runs + " patrols at the suggested level");
	}

	/** Every place of every isle, once: nobody may get stuck behind a pond, and it has to stay a fair fight. */
	@Test
	void everyPlaceCanBeFoughtIn() throws Exception {
		int wins = 0;
		int runs = 0;
		for (RegionDef r : Regions.all()) {
			if (r.foes().isEmpty()) {
				continue;
			}
			int level = Math.max(4, r.level() <= 0 ? 12 : r.level());
			for (int k = 0; k < PatrolArena.places(r); k++) {
				GameBot bot = hero(Files.createTempDirectory("lb-auto-place"), 4100 + k * 13 + r.id().hashCode(), level);
				Outcome o = handsOff(bot, new PatrolArena(r.id(), 0, k), 240);
				runs++;
				wins += o.won() ? 1 : 0;
			}
		}
		assertTrue(runs >= 60, "only " + runs + " places");
		assertTrue(wins * 5 >= runs * 4, "auto combat won only " + wins + " of " + runs);
	}

	/** Whatever turns up halfway through, the patrol still comes to an end and nothing is left lying about. */
	@Test
	void surprisesFitIntoAPatrol() throws Exception {
		String[] where = {"haybarrow", "anvilheart", "seam", "longtable", "wolfhour"};
		for (String kind : PatrolArena.surprises()) {
			int wins = 0;
			for (int i = 0; i < where.length; i++) {
				int level = Regions.get(where[i]).level() + 2;
				GameBot bot = hero(Files.createTempDirectory("lb-auto-surprise"), 6200 + i * 41 + kind.hashCode(), level);
				Outcome o = handsOff(bot, new PatrolArena(where[i], i % 2).with(kind), 260);
				if (o.won()) {
					wins++;
					assertEquals(0, o.lootLeft(), kind + " in " + where[i] + ": loot was left on the floor");
				}
			}
			assertTrue(wins >= 3, "with " + kind + " auto combat won only " + wins + " of " + where.length);
		}
	}

	@Test
	void theKeyThePauseMenuAndSettingsAllSwitchIt() throws Exception {
		Path dir = Files.createTempDirectory("lb-auto-switch");
		GameBot bot = hero(dir, 42, 10);
		Settings settings = bot.game.settings();
		assertFalse(settings.autoCombat, "fights start out manual");

		// out in the world the key only changes the setting; nobody walks on their own
		bot.press(Button.AUTO);
		assertTrue(settings.autoCombat);
		assertTrue(bot.world().autoNote > 0, "a short note says what changed");
		assertTrue(Settings.load(bot.platform.dataDir()).autoCombat, "the choice is saved");
		Hero h = bot.level().hero;
		float x = h.x;
		float y = h.y;
		bot.ticks(120);
		assertFalse(h.autoFighting(bot.level()), "auto combat only acts in fights");
		assertEquals(x, h.x, 0.01f, "the hero walked by itself outside a fight");
		assertEquals(y, h.y, 0.01f, "the hero walked by itself outside a fight");
		bot.press(Button.AUTO);
		assertFalse(settings.autoCombat);
		assertFalse(Settings.load(bot.platform.dataDir()).autoCombat);

		// in a patrol: hands off and manual means nothing happens
		enter(bot, new PatrolArena("lanternvale", 0));
		h = bot.level().hero;
		bot.ticks(30);
		Map<Enemy, Integer> seen = new IdentityHashMap<>();
		damage(bot, seen);
		int swings = 0;
		for (int i = 0; i < 90; i++) {
			bot.tick();
			swings += h.busy() ? 1 : 0;
		}
		assertEquals(0, swings, "a manual hero swung with nobody at the keys");
		assertFalse(h.autoFighting(bot.level()));

		// the key turns it on, and the hero gets to work
		bot.press(Button.AUTO);
		assertTrue(h.autoFighting(bot.level()));
		int hurt = 0;
		for (int i = 0; i < 60 * 20 && hurt == 0; i++) {
			bot.tick();
			hurt = damage(bot, seen);
		}
		assertTrue(hurt > 0, "auto combat did not hurt anything in 20 seconds");

		// eating by hand still works while it fights
		h.hp = Math.round(h.maxHp * 0.85f);
		SaveGame.Hero data = bot.save().hero;
		int food = data.count(data.quickItem);
		assertTrue(food > 0);
		for (int i = 0; i < 40 && data.count(data.quickItem) == food; i++) {
			bot.press(Button.ITEM);
		}
		assertEquals(food - 1, data.count(data.quickItem), "the quick item key did nothing during auto combat");

		// the pause menu offers the switch too
		bot.press(Button.BACK);
		assertTrue(bot.top() instanceof PauseScene, "Esc should pause the fight");
		List<String> options = ((PauseScene) bot.top()).options();
		int at = options.indexOf("Fight by hand");
		assertTrue(at > 0, "the pause menu has no way to switch: " + options);
		for (int i = 0; i < at; i++) {
			bot.press(Button.DOWN);
		}
		bot.press(Button.CONFIRM);
		assertFalse(settings.autoCombat, "the pause menu did not switch to manual");
		assertTrue(bot.top() == bot.world(), "the pause menu should close after switching");
		assertFalse(h.autoFighting(bot.level()));

		// and the settings screen, which is where most people will look first
		bot.game.push(new SettingsScene(bot.game));
		bot.tick();
		bot.press(Button.DOWN);
		bot.press(Button.RIGHT);
		assertTrue(settings.autoCombat, "the Fights row in the settings did not switch it");
		bot.press(Button.BACK);
		assertTrue(Settings.load(bot.platform.dataDir()).autoCombat, "closing the settings should save the choice");
		assertTrue(h.autoFighting(bot.level()));
	}

	/** Damage dealt to every foe seen so far; foes that join later start counting when they show up. */
	private static int damage(GameBot bot, Map<Enemy, Integer> seen) {
		for (Enemy e : bot.level().enemies()) {
			seen.putIfAbsent(e, e.hp);
		}
		int sum = 0;
		for (Map.Entry<Enemy, Integer> e : seen.entrySet()) {
			sum += e.getValue() - Math.max(0, e.getKey().hp);
		}
		return sum;
	}
}
