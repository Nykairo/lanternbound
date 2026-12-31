package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.content.Passers;
import dev.softwarevault.lanternbound.game.content.Wildlife;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.entity.Animal;
import dev.softwarevault.lanternbound.game.entity.Entity;
import dev.softwarevault.lanternbound.game.entity.Passer;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.util.Rng;
import dev.softwarevault.lanternbound.game.world.Level;

/** The animals and the passers-by: that they all have somewhere to be, and that nobody walks through a wall. */
class LocalsTest {
	private static GameBot bot() throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-locals"), UUID.randomUUID(), "Locals");
		GameBot bot = new GameBot(p, 480, 270);
		bot.game.newGame(0, "Locals", new SaveGame.Look(), false, s -> s.hero.level = 60);
		bot.settle();
		return bot;
	}

	private static Level region(GameBot bot, String id, String... flags) {
		bot.save().world.flags.removeIf(f -> f.startsWith("lit.") || f.equals("h8.levers") || f.equals("wick.lit"));
		bot.save().world.flags.addAll(List.of(flags));
		bot.save().world.unlocked.add(id);
		bot.world().travel(id, "start");
		bot.ticks(90);
		return bot.level();
	}

	@Test
	void nobodyWalksThroughAWall() throws Exception {
		GameBot bot = bot();
		Set<String> problems = new HashSet<>();
		for (Map.Entry<String, List<Passers.Walk>> street : Passers.all().entrySet()) {
			for (boolean late : new boolean[] {false, true}) {
				Level level = late ? region(bot, street.getKey(), "lit." + street.getKey(), "h8.levers") : region(bot, street.getKey());
				for (Passers.Walk w : street.getValue()) {
					List<Passers.Stop> way = w.way();
					for (int i = 0; i < way.size(); i++) {
						Passers.Stop s = way.get(i);
						float x = Passers.px(s.x());
						float y = Passers.py(s.y());
						if (level.blocked(x, y, 4, false)) {
							problems.add(street.getKey() + ": " + w.look() + " stands in something at " + s.x() + "," + s.y());
						} else if (i > 0) {
							Passers.Stop from = way.get(i - 1);
							if (!level.clearPath(Passers.px(from.x()), Passers.py(from.y()), x, y, 4)) {
								problems.add(street.getKey() + ": " + w.look() + " bumps into something between " + from.x() + "," + from.y() + " and " + s.x() + "," + s.y());
							}
						}
					}
				}
			}
		}
		assertTrue(problems.isEmpty(), problems.size() + " problem(s):\n  " + String.join("\n  ", problems.stream().sorted().toList()));
	}

	@Test
	void everyIsleHasItsAnimals() throws Exception {
		GameBot bot = bot();
		List<String> problems = new ArrayList<>();
		for (String region : Wildlife.regions()) {
			assertTrue(Regions.exists(region), "no such place: " + region);
			Level level = region(bot, region, "lit." + region, "wick.lit");
			for (int i = 0; i < 6; i++) {
				List<Animal> all = Wildlife.settle(level, region, new Wildlife.Peace(), new Rng(i * 77L + 5));
				if (all.size() < 3) {
					problems.add(region + " has only " + all.size() + " animals");
				}
				for (Animal a : all) {
					if (level.blocked(a.x, a.y, 3, false)) {
						problems.add(region + ": a " + a.kind.id() + " is stuck in something at " + a.x + "," + a.y);
					}
				}
			}
		}
		assertTrue(problems.isEmpty(), problems.size() + " problem(s):\n  " + String.join("\n  ", problems));
	}

	/** Nothing stirs on an isle before its lantern burns; that is how anybody knows that something is wrong. */
	@Test
	void hushedIslesAreEmpty() throws Exception {
		GameBot bot = bot();
		for (String region : new String[] {"haybarrow", "mirefen", "cinder", "frostbell", "wickby"}) {
			Level level = region(bot, region);
			assertTrue(level.entities.stream().noneMatch(e -> e instanceof Animal || e instanceof Passer), region + " isn't as quiet as it should be");
		}
	}

	/** Runs at every one of them: each has to get out of the way, and each has to come back. */
	@Test
	void theyRunAndTheyComeBack() throws Exception {
		GameBot bot = bot();
		for (String region : new String[] {"hearthstead", "haybarrow", "mirefen", "owlwood", "wickby", "midnight"}) {
			Level level = region(bot, region, "lit." + region, "wick.lit");
			List<Animal> all = new ArrayList<>();
			for (Entity e : level.entities) {
				if (e instanceof Animal a) {
					all.add(a);
				}
			}
			assertTrue(all.size() >= 3, region + " has only " + all.size());
			for (Animal a : all) {
				a.startle(level, a.x + 5, a.y + 3);
			}
			for (int i = 0; i < 60 * 50; i++) {
				level.tick(1 / 60f);
			}
			for (Animal a : all) {
				assertTrue(!a.gone() || a.watched(level.hero), region + ": the " + a.kind.id() + " never came back");
				assertTrue(a.gone() || a.fleeing() || level.pw > a.x && a.x > 0 && level.ph > a.y && a.y > 0, region + ": the " + a.kind.id() + " left the map");
			}
			for (Entity e : level.entities) {
				assertTrue(!(e instanceof Passer p) || !level.blocked(p.x, p.y, 2, false), region + ": somebody walked into a wall");
			}
		}
	}

	/** A bird, a drop, a mill: every isle can be told by its sound, and where it's still hushed there is only the wind. */
	@Test
	void everyIsleHasASoundOfItsOwn() throws Exception {
		GameBot bot = bot();
		String list;
		try (var in = LocalsTest.class.getResourceAsStream("/assets/lanternbound/sounds.json")) {
			list = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
		}
		List<String> all = new ArrayList<>();
		Regions.all().forEach(r -> all.add(r.id()));
		Regions.rooms().forEach(r -> all.add(r.id()));
		for (String id : all) {
			region(bot, id, "lit." + id, "h8.levers", "wick.lit");
			bot.settle();
			bot.audio.sounds.clear();
			for (int i = 0; i < 60 * 60 && bot.top() == bot.world(); i++) {
				bot.tick();
			}
			int heard = 0;
			for (Map.Entry<String, Integer> e : bot.audio.sounds.entrySet()) {
				assertTrue(list.contains("\"" + e.getKey() + "\""), id + ": no sound called " + e.getKey());
				heard += e.getKey().startsWith("amb_") ? e.getValue() : 0;
			}
			assertTrue(heard >= 4 && heard <= 14, id + " makes " + heard + " sounds a minute: " + bot.audio.sounds);
		}
		// before the lantern burns
		int quiet = 0;
		for (String id : all) {
			region(bot, id);
			bot.settle();
			if (!bot.level().hushed()) {
				continue;
			}
			quiet++;
			bot.audio.sounds.clear();
			for (int i = 0; i < 60 * 60 && bot.top() == bot.world(); i++) {
				bot.tick();
			}
			for (String sound : bot.audio.sounds.keySet()) {
				assertTrue(!sound.startsWith("amb_") || sound.equals("amb_wind"), id + " is hushed, but there is " + sound);
			}
		}
		assertTrue(quiet >= 8, "only " + quiet + " isles are hushed to begin with");
	}
}
