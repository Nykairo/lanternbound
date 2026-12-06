package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.arena.BossArena;
import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.BossDef.Move;
import dev.softwarevault.lanternbound.game.data.BossDef.Stage;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.data.Enemies;
import dev.softwarevault.lanternbound.game.entity.Boss;
import dev.softwarevault.lanternbound.game.entity.Enemy;
import dev.softwarevault.lanternbound.game.save.SaveGame;

/**
 * Keeps every boss its own: each one has a move nobody else has and opens every stage with
 * it, no two share a set of moves or a bullet, and every move in the game actually gets used.
 * Then it lets each boss fight a stand-in for a while to see the moves run without trouble.
 */
class BossDesignTest {
	private static Set<Move.Kind> kinds(BossDef b) {
		Set<Move.Kind> out = EnumSet.noneOf(Move.Kind.class);
		for (Stage s : b.stages()) {
			for (Move m : s.moves()) {
				out.add(m.kind());
			}
		}
		return out;
	}

	@Test
	void everyBossIsItsOwn() {
		List<String> problems = new ArrayList<>();
		Map<Move.Kind, List<String>> owners = new HashMap<>();
		Map<String, List<String>> bulletOwners = new HashMap<>();
		Map<Set<Move.Kind>, String> sets = new HashMap<>();
		for (BossDef b : Bosses.all()) {
			for (Move.Kind k : kinds(b)) {
				owners.computeIfAbsent(k, x -> new ArrayList<>()).add(b.id());
			}
			Set<String> bullets = new TreeSet<>();
			for (Stage s : b.stages()) {
				for (Move m : s.moves()) {
					if (!m.sprite().isEmpty()) {
						bullets.add(m.sprite());
					}
					if (m.kind() == Move.Kind.REFRACT) {
						bullets.add(m.extra());
					}
				}
				if (!s.moves().get(0).kind().signature()) {
					problems.add(b.id() + " opens a stage with " + s.moves().get(0).kind() + " instead of a move of its own");
				}
			}
			for (String bullet : bullets) {
				bulletOwners.computeIfAbsent(bullet, x -> new ArrayList<>()).add(b.id());
			}
			String twin = sets.put(kinds(b), b.id());
			if (twin != null) {
				problems.add(b.id() + " uses exactly the same moves as " + twin);
			}
		}
		for (BossDef b : Bosses.all()) {
			boolean own = false;
			for (Move.Kind k : kinds(b)) {
				if (k.signature() && owners.get(k).size() == 1) {
					own = true;
				}
			}
			if (!own) {
				problems.add(b.id() + " has no move that only it uses");
			}
		}
		for (Move.Kind k : Move.Kind.values()) {
			if (!owners.containsKey(k)) {
				problems.add("nobody uses " + k);
			} else if (k.signature() && owners.get(k).size() > 1) {
				problems.add(k + " is meant to belong to one boss but " + owners.get(k) + " all use it");
			}
		}
		bulletOwners.forEach((bullet, who) -> {
			if (who.size() > 1) {
				problems.add(bullet + " is shared by " + who);
			}
		});
		for (BossDef b : Bosses.all()) {
			for (Stage s : b.stages()) {
				for (Move m : s.moves()) {
					if ((m.kind() == Move.Kind.SUMMON || m.kind() == Move.Kind.FEAST || m.kind() == Move.Kind.LAMPS) && !Enemies.exists(m.extra())) {
						problems.add(b.id() + " calls for " + m.extra() + ", which isn't a foe");
					}
				}
			}
		}
		if (!problems.isEmpty()) {
			fail(String.join("\n", problems));
		}
	}

	/** Lets every boss go through its whole fight against a stand-in, by stages, and watches for trouble. */
	@Test
	void everyMoveRuns() throws Exception {
		List<String> problems = new ArrayList<>();
		Map<String, String> seen = new LinkedHashMap<>();
		String only = System.getenv("LB_BOSS");
		for (BossDef def : Bosses.all()) {
			if (only != null && !only.equals(def.id())) {
				continue;
			}
			int level = def.level() <= 0 ? 30 : def.level();
			TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-design"), UUID.randomUUID(), "Sim");
			GameBot bot = new GameBot(p);
			bot.renderEvery = 3;
			bot.game.rng.setSeed(def.id().hashCode());
			bot.game.newGame(0, "Sim", new SaveGame.Look(), false, s -> {
				s.hero.level = level;
				BossBalanceTest.gearUp(s, level);
			});
			bot.settle();
			bot.world().startArena(new BossArena(def.id(), ""));
			for (int i = 0; i < 600 && !bot.world().inArena(); i++) {
				bot.tick();
			}
			AutoPilot pilot = new AutoPilot(bot, def.id().hashCode());
			pilot.reflexes = 0.2f;
			Set<Move.Kind> used = EnumSet.noneOf(Move.Kind.class);
			int maxHazards = 0;
			// LB_SHOTS=1 saves a few pictures of each boss's own move in action, to look at by eye
			boolean shots = System.getenv("LB_SHOTS") != null;
			int shotAt = -1;
			int taken = 0;
			Move.Kind lastKind = null;
			for (int stage = 0; stage < def.stages().size(); stage++) {
				Boss boss = boss(bot);
				if (boss == null) {
					break;
				}
				// wind the boss down to this stage, then watch it for a while
				float below = def.stages().get(stage).below();
				boss.hp = Math.max(1, Math.min(boss.hp, Math.round(boss.maxHp * below) - 1));
				bot.save().hero.hp = -1;
				for (int t = 0; t < 60 * 26; t++) {
					if (!bot.world().inArena() || boss(bot) == null) {
						break;
					}
					bot.level().hero.hp = Math.max(bot.level().hero.hp, bot.level().hero.maxHp / 2);
					bot.level().hero.invulnerable = Math.max(bot.level().hero.invulnerable, 0);
					try {
						if (bot.top() == bot.world()) {
							pilot.step();
						} else {
							bot.tick();
						}
					} catch (RuntimeException e) {
						problems.add(def.id() + " stage " + (stage + 1) + ": " + e);
						break;
					}
					Boss b = boss(bot);
					if (b != null) {
						maxHazards = Math.max(maxHazards, b.hazardCount());
						Move.Kind k = b.currentKind();
						if (k != null) {
							used.add(k);
						}
						if (shots && k != null && k != lastKind && k.signature() && shotAt < 0 && taken < 3) {
							shotAt = t + 50;
						}
						lastKind = k;
						if (shots && t == shotAt) {
							shotAt = -1;
							ImageCanvas c = new ImageCanvas(bot.game.atlas(), 480, 270);
							bot.game.frame(0, c);
							c.save(java.nio.file.Path.of("build", "boss-gallery", def.id() + "_" + taken++ + ".png"), 2);
						}
					}
				}
			}
			Set<Move.Kind> missing = EnumSet.noneOf(Move.Kind.class);
			for (Move.Kind k : kinds(def)) {
				if (k.signature() && !used.contains(k)) {
					missing.add(k);
				}
			}
			if (!missing.isEmpty()) {
				problems.add(def.id() + " never got round to " + missing);
			}
			if (maxHazards > 40) {
				problems.add(def.id() + " piled up " + maxHazards + " hazards at once");
			}
			seen.put(def.id(), used.toString());
		}
		seen.forEach((k, v) -> System.out.println("  " + k + ": " + v));
		if (!problems.isEmpty()) {
			fail(String.join("\n", problems));
		}
	}

	private static Boss boss(GameBot bot) {
		if (!bot.world().inArena()) {
			return null;
		}
		for (Enemy e : bot.level().enemies()) {
			if (e instanceof Boss b && !b.dying()) {
				return b;
			}
		}
		return null;
	}
}
