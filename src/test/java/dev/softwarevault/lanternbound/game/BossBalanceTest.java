package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.arena.BossArena;
import dev.softwarevault.lanternbound.game.data.ItemDef;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.entity.Boss;
import dev.softwarevault.lanternbound.game.entity.Enemy;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.scene.DefeatScene;
import dev.softwarevault.lanternbound.game.scene.ResultsScene;

/**
 * Puts a so-so player in front of every boss at the level the story asks for, with the
 * gear a player would have by then, and checks the fight is winnable but not a walkover.
 */
class BossBalanceTest {
	/** The level the story gates each boss behind (Winterjaw grows with you; we try it early). */
	static final Map<String, Integer> GATES = new LinkedHashMap<>();

	static {
		GATES.put("sexton", 5);
		GATES.put("thresher", 8);
		GATES.put("hollowbark", 12);
		GATES.put("moonhart", 15);
		GATES.put("vey", 16);
		GATES.put("cold_forge", 20);
		GATES.put("drowned_bell", 24);
		GATES.put("prism_heart", 25);
		GATES.put("qorrath", 28);
		GATES.put("warden", 32);
		GATES.put("seraph", 36);
		GATES.put("unwound", 40);
		GATES.put("vigil", 42);
		GATES.put("last_grey", 44);
		GATES.put("winterjaw", 7);
		// the Night Road
		GATES.put("old_hinge", 45);
		GATES.put("gobbler", 48);
		GATES.put("ink_wolf", 51);
		GATES.put("night_mare", 54);
		GATES.put("lady_talon", 56);
		GATES.put("lot_thirteen", 59);
		GATES.put("gulp", 61);
		GATES.put("dawnmaker", 64);
		GATES.put("wolf_at_three", 66);
		GATES.put("hoarwing", 69);
		GATES.put("the_hush", 71);
		GATES.put("nocturne", 75);
	}

	record Result(String boss, int level, boolean won, float seconds, float hpLeft, int items, int rolls, Map<String, Integer> hurt,
			float progress) {
	}

	/** Best weapon and armour at or below a level, plus the charms a player would have bought by then. */
	static void gearUp(SaveGame s, int level) {
		String weapon = "twig_sword";
		String armor = "traveler_coat";
		for (ItemDef d : Items.all()) {
			if (d.level() > level || d.id().equals("dawnbringer") || d.id().equals("dawnmantle")) {
				continue;
			}
			if (d.type() == ItemDef.Type.WEAPON && d.level() >= Items.get(weapon).level()) {
				weapon = d.id();
			} else if (d.type() == ItemDef.Type.ARMOR && d.level() >= Items.get(armor).level()) {
				armor = d.id();
			}
		}
		s.hero.give(weapon, 1);
		s.hero.give(armor, 1);
		s.hero.weapon = weapon;
		s.hero.armor = armor;
		if (level >= 10) {
			s.hero.give("whetstone", 1);
			s.hero.charm1 = "whetstone";
		}
		if (level >= 18) {
			s.hero.give("heart_locket", 1);
			s.hero.charm2 = "heart_locket";
		}
		s.hero.give("hearty_stew", 4);
		s.hero.quickItem = "hearty_stew";
	}

	static Result fight(String bossId, int level, long seed, float reflexes) throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-boss"), UUID.randomUUID(), "Sim");
		GameBot bot = new GameBot(p);
		bot.renderEvery = 4;
		bot.game.rng.setSeed(seed);
		bot.game.newGame(0, "Sim", new SaveGame.Look(), false, s -> {
			s.hero.level = level;
			gearUp(s, level);
		});
		bot.settle();
		bot.world().startArena(new BossArena(bossId, ""));
		long guard = bot.ticks;
		while (!bot.world().inArena()) {
			bot.tick();
			if (bot.ticks - guard > 600) {
				fail("the arena for " + bossId + " never opened");
			}
		}
		AutoPilot pilot = new AutoPilot(bot, seed * 31 + 7);
		pilot.reflexes = reflexes;
		long start = bot.ticks;
		float bossLeft = 1;
		while (bot.ticks - start < 60 * 60 * 6) {
			Scene top = bot.top();
			if (top instanceof ResultsScene || top instanceof DefeatScene) {
				AutoPilot.letGo(bot.game.input());
				boolean won = top instanceof ResultsScene rs && rs.good();
				var hero = bot.level().hero;
				float progress = won ? 1f : 1f - bossLeft;
				return new Result(bossId, level, won, (bot.ticks - start) / 60f, hero.hp / (float) hero.maxHp, pilot.itemsUsed, pilot.rolls,
						pilot.hurtBy, progress);
			}
			for (Enemy en : bot.level().enemies()) {
				if (en instanceof Boss b) {
					bossLeft = b.hp / (float) b.maxHp;
				}
			}
			if (top == bot.world()) {
				pilot.step();
			} else {
				bot.tick();
			}
		}
		Boss boss = null;
		for (Enemy e : bot.level().enemies()) {
			if (e instanceof Boss b) {
				boss = b;
			}
		}
		fail(bossId + " at level " + level + " never ended (boss hp " + (boss == null ? "?" : boss.hp + "/" + boss.maxHp) + ")");
		return null;
	}

	static final int RUNS = Integer.parseInt(System.getenv().getOrDefault("LB_RUNS", "6"));
	static final int STRONG_RUNS = Math.max(3, RUNS / 2);

	@Test
	void everyBossIsFairAtItsGate() throws Exception {
		List<String> problems = new ArrayList<>();
		StringBuilder table = new StringBuilder();
		String only = System.getenv("LB_BOSS");
		for (Map.Entry<String, Integer> e : GATES.entrySet()) {
			String boss = e.getKey();
			if (only != null && !only.equals(boss)) {
				continue;
			}
			int gate = e.getValue();
			int wins = 0;
			float time = 0;
			Map<String, Integer> hurt = new java.util.TreeMap<>();
			float progress = 0;
			for (int run = 0; run < RUNS; run++) {
				Result r = fight(boss, gate, 1000 + run * 77 + boss.hashCode(), 0.10f);
				progress += r.progress() / RUNS;
				if (r.won()) {
					wins++;
					time += r.seconds();
				}
				r.hurt().forEach((k, v) -> hurt.merge(k, v, Integer::sum));
			}
			int strongWins = 0;
			float strongTime = 0;
			float strongProgress = 0;
			int strongLevel = Math.min(dev.softwarevault.lanternbound.game.combat.HeroStats.MAX_LEVEL, gate + 6);
			for (int run = 0; run < STRONG_RUNS; run++) {
				Result r = fight(boss, strongLevel, 4242 + run * 13 + boss.hashCode(), 0.10f);
				strongProgress += r.progress() / STRONG_RUNS;
				if (r.won()) {
					strongWins++;
					strongTime += r.seconds();
				}
			}
			int total = hurt.values().stream().mapToInt(Integer::intValue).sum();
			StringBuilder mix = new StringBuilder();
			hurt.forEach((k, v) -> mix.append(' ').append(k).append(' ').append(Math.round(100f * v / Math.max(1, total))).append('%'));
			table.append(String.format("  %-13s lv%2d: %2d/%d wins, %3.0f%% of the boss taken, %3.0fs | lv%2d: %d/%d, %3.0fs |%s%n", boss, gate,
					wins, RUNS, progress * 100, wins == 0 ? 0 : time / wins, strongLevel, strongWins, STRONG_RUNS,
					strongWins == 0 ? 0 : strongTime / strongWins, mix));
			// a so-so player at the gate should get most of the way there, and win some
			if (progress < 0.75f || wins == 0 && RUNS >= 10) {
				problems.add(boss + " is too hard at level " + gate + " (" + Math.round(progress * 100) + "% taken)");
			}
			if (wins > 0 && time / wins < 14) {
				problems.add(boss + " falls over in " + Math.round(time / wins) + "s at level " + gate);
			}
			// and "grow a little and try again" has to work (a boss that grows with you is exempt)
			if (strongProgress < 0.9f && dev.softwarevault.lanternbound.game.data.Bosses.get(boss).level() > 0) {
				problems.add(boss + " is still too hard at level " + strongLevel + " (" + Math.round(strongProgress * 100) + "% taken)");
			}
		}
		System.out.print(table);
		if (!problems.isEmpty()) {
			fail(String.join("\n", problems));
		}
	}
}
