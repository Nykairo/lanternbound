package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.arena.PatrolArena;
import dev.softwarevault.lanternbound.game.content.Lessons;
import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.BossDef.Move.Kind;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.data.Enemies;
import dev.softwarevault.lanternbound.game.entity.Enemy;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;

/** What the hero can do in a fight, one thing at a time. */
class FightingTest {
	private static GameBot fight() throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-fighting"), UUID.randomUUID(), "Fighter");
		GameBot bot = new GameBot(p, 480, 270);
		bot.game.newGame(0, "Fighter", new SaveGame.Look(), false, s -> s.hero.level = 20);
		bot.settle();
		bot.world().startArena(new PatrolArena("anvilheart", 0, 0).with(""));
		for (int i = 0; i < 600 && !bot.world().inArena(); i++) {
			bot.tick();
		}
		bot.ticks(30); // until the curtain is up
		return bot;
	}

	/** Lets time pass without anybody else joining in. */
	private static void quiet(GameBot bot, int ticks, Enemy keep) {
		for (int i = 0; i < ticks; i++) {
			bot.level().enemies().forEach(e -> e.removed |= e != keep);
			if (keep != null) {
				keep.stun(5);
			}
			bot.tick();
		}
	}

	private static Enemy dummy(GameBot bot, float dx) {
		Hero h = bot.level().hero;
		Enemy e = new Enemy(Enemies.get("rockmite"), 20, h.x + dx, h.y);
		e.maxHp = e.hp = 100000;
		e.rooted = true;
		bot.level().add(e);
		return e;
	}

	@Test
	void aRollAtTheLastMomentPaysOff() throws Exception {
		GameBot bot = fight();
		Hero h = bot.level().hero;
		int before = h.hp;
		float spark = h.spark = 20;
		assertFalse(h.ready());
		bot.press(Button.DODGE);
		assertTrue(h.rolling(), "the key rolls");
		assertFalse(h.hurt(bot.level(), 50, 0, 0, false), "nothing hits somebody who rolls");
		assertEquals(before, h.hp);
		assertTrue(h.ready(), "a dodge at the last moment");
		assertTrue(h.spark >= spark + 9, "and a bit of spark for it");
		assertEquals(1L, bot.save().stats.get("dodges"));
		assertFalse(h.hurt(bot.level(), 50, 0, 0, false));
		assertEquals(1L, bot.save().stats.get("dodges"), "once for every roll");
		// the next swing is a good one, the one after that is not
		quiet(bot, 30, null);
		Enemy e = dummy(bot, 16);
		quiet(bot, 40, e);
		h.facing = Hero.RIGHT;
		int full = e.hp;
		assertTrue(h.ready(), "there is time to use it");
		bot.press(Button.ATTACK);
		assertFalse(h.ready(), "a swing uses it up");
		quiet(bot, 16, e);
		int first = full - e.hp;
		assertTrue(first > 0, "the swing hits");
		quiet(bot, 60, e);
		int left = e.hp;
		int plain = 0;
		for (int i = 0; i < 12; i++) {
			// the first swing of a row, twelve times; without luck none of them comes close
			h.facing = Hero.RIGHT;
			bot.press(Button.ATTACK);
			quiet(bot, 70, e);
			plain += left - e.hp;
			left = e.hp;
		}
		assertTrue(first > 1.3f * plain / 12, "a clean dodge hits for " + first + ", a plain swing for " + plain / 12);
	}

	@Test
	void rollingWithoutAnybodyThereIsJustRolling() throws Exception {
		GameBot bot = fight();
		Hero h = bot.level().hero;
		bot.press(Button.DODGE);
		bot.ticks(40);
		assertFalse(h.ready());
		assertEquals(0L, bot.save().stats.get("dodges"));
	}

	@Test
	void timeIsOnlySlowForAMoment() throws Exception {
		GameBot bot = fight();
		bot.press(Button.DODGE);
		bot.level().hero.hurt(bot.level(), 50, 0, 0, false);
		assertTrue(bot.level().slow > 0);
		bot.ticks(30);
		assertTrue(bot.level().slow <= 0);
	}

	@Test
	void everyMoveTeachesSomething() throws Exception {
		GameBot bot = fight();
		Font f = bot.game.font();
		Set<String> said = new HashSet<>();
		for (Kind k : Kind.values()) {
			if (k == Kind.TELEPORT) {
				continue; // it doesn't hurt anybody
			}
			String line = Lessons.about(k);
			assertTrue(line != null, "nothing to learn from " + k);
			assertTrue(said.add(line), "said twice: " + line);
			assertTrue(f.wrap(line, 250).size() <= 3, "too long: " + line);
			assertFalse(line.contains("\u2014") || line.contains("\u2013"), line);
		}
		for (BossDef b : Bosses.all()) {
			// the first thing anybody hears is about what only this one does
			String first = Lessons.after(b, Map.of(), 1);
			boolean own = false;
			for (BossDef.Stage s : b.stages()) {
				for (BossDef.Move m : s.moves()) {
					own |= m.kind().signature() && first.equals(Lessons.about(m.kind()));
				}
			}
			assertTrue(own, b.name() + " first teaches: " + first);
			assertFalse(first.equals(Lessons.after(b, Map.of(), 2)), b.name() + " says the same thing twice");
			String worst = Lessons.after(b, Map.of(b.stages().get(0).moves().get(1).kind(), 500), 3);
			assertFalse(worst.isEmpty());
		}
	}
}
