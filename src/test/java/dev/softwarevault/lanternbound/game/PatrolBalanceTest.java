package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.arena.PatrolArena;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.scene.DefeatScene;
import dev.softwarevault.lanternbound.game.scene.ResultsScene;

/** The same so-so player runs every region's patrols at the level the map suggests. */
class PatrolBalanceTest {
	record Run(boolean won, float seconds, long exp) {
	}

	static Run patrol(String region, int tier, int level, long seed) throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-patrol"), UUID.randomUUID(), "Sim");
		GameBot bot = new GameBot(p);
		bot.renderEvery = 4;
		bot.game.rng.setSeed(seed);
		bot.game.newGame(0, "Sim", new SaveGame.Look(), false, s -> {
			s.hero.level = level;
			BossBalanceTest.gearUp(s, level);
		});
		bot.settle();
		long exp = bot.totalExp();
		bot.world().startArena(new PatrolArena(region, tier));
		while (!bot.world().inArena()) {
			bot.tick();
		}
		AutoPilot pilot = new AutoPilot(bot, seed + 5);
		long start = bot.ticks;
		while (bot.ticks - start < 60 * 60 * 5) {
			Scene top = bot.top();
			if (top instanceof ResultsScene || top instanceof DefeatScene) {
				AutoPilot.letGo(bot.game.input());
				boolean won = top instanceof ResultsScene rs && rs.good();
				float secs = (bot.ticks - start) / 60f;
				bot.settle();
				return new Run(won, secs, bot.totalExp() - exp);
			}
			if (top == bot.world()) {
				pilot.step();
			} else {
				bot.tick();
			}
		}
		StringBuilder left = new StringBuilder();
		for (var e : bot.level().enemies()) {
			if (!e.dead()) {
				left.append(' ').append(e.def.id()).append('@').append((int) e.x).append(',').append((int) e.y).append(" hp").append(e.hp);
			}
		}
		fail(region + " patrol tier " + tier + " never ended; hero at " + (int) bot.level().hero.x + "," + (int) bot.level().hero.y
				+ " down=" + bot.level().hero.down() + ", foes:" + left);
		return null;
	}

	@Test
	void patrolsAreBeatableAtTheSuggestedLevel() throws Exception {
		List<String> problems = new ArrayList<>();
		StringBuilder table = new StringBuilder();
		int totalWins = 0;
		int totalRuns = 0;
		for (RegionDef r : Regions.all()) {
			if (r.id().equals("stillcourt") || r.id().equals("hearthstead")) {
				continue;
			}
			int level = Math.max(4, r.level() <= 0 ? 12 : r.level());
			int wins = 0;
			float time = 0;
			long exp = 0;
			int runs = Integer.parseInt(System.getenv().getOrDefault("LB_RUNS", "4"));
			for (int run = 0; run < runs; run++) {
				Run x = patrol(r.id(), 0, level, 300 + run * 31 + r.id().hashCode());
				wins += x.won() ? 1 : 0;
				time += x.seconds() / runs;
				exp += x.exp();
			}
			exp /= runs;
			Run night = patrol(r.id(), 2, Math.min(dev.softwarevault.lanternbound.game.combat.HeroStats.MAX_LEVEL, level + 6), 900 + r.id().hashCode());
			table.append(String.format("  %-12s lv%2d: %d/%d patrols, %3.0fs, %4d exp | nightwatch at lv%2d: %s %3.0fs%n", r.id(), level, wins,
					runs, time, exp, Math.min(dev.softwarevault.lanternbound.game.combat.HeroStats.MAX_LEVEL, level + 6), night.won() ? "won" : "lost", night.seconds()));
			totalWins += wins;
			totalRuns += runs;
			if (wins * 3 < runs) {
				problems.add(r.id() + " patrols are too hard at level " + level);
			}
			if (time < 20) {
				problems.add(r.id() + " patrols are over in " + Math.round(time) + "s");
			}
		}
		System.out.print(table);
		if (totalWins * 4 < totalRuns * 3) {
			problems.add("only " + totalWins + " of " + totalRuns + " plain patrols won at the suggested level");
		}
		if (!problems.isEmpty()) {
			fail(String.join("\n", problems));
		}
	}
}
