package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.content.News;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.scene.BookScene;
import dev.softwarevault.lanternbound.game.scene.DialogScene;
import dev.softwarevault.lanternbound.game.scene.LetterScene;
import dev.softwarevault.lanternbound.game.scene.SettingsScene;
import dev.softwarevault.lanternbound.game.scene.TitleScene;
import dev.softwarevault.lanternbound.game.scene.VisionScene;

/** The small things that make it nice to play: how loud it is, and how fast it talks. */
class ComfortTest {
	private static GameBot bot() throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-comfort"), UUID.randomUUID(), "Comfort");
		GameBot bot = new GameBot(p, 480, 270);
		bot.game.newGame(0, "Comfort", new SaveGame.Look(), false, s -> s.hero.level = 20);
		bot.settle();
		return bot;
	}

	/** Keeps the key down until something else than the talk is on top, or the talk stands still. */
	private static int holdUntilItStops(GameBot bot, int most) {
		bot.game.input().press(Button.INTERACT);
		int n = 0;
		Object last = null;
		int still = 0;
		while (n < most && bot.top() instanceof DialogScene d && still < 150) {
			bot.tick();
			n++;
			still = d.line() == last ? still + 1 : 0;
			last = d.line();
		}
		bot.game.input().setHeld(Button.INTERACT, false);
		bot.ticks(3);
		return n - still;
	}

	@Test
	void aKeyHeldDownRunsThroughTheTalkAsFarAsTheNextQuestion() throws Exception {
		GameBot bot = bot();
		bot.world().runScript("goose_letter");
		int took = holdUntilItStops(bot, 3000);
		assertTrue(bot.top() instanceof LetterScene, "a letter is for reading, so the hurry ends there");
		assertTrue(took < 60 * 4, "five lines and a wait took " + took + " ticks");
		while (bot.top() instanceof LetterScene) {
			bot.press(Button.CONFIRM);
			bot.ticks(20);
		}
		took = holdUntilItStops(bot, 3000);
		DialogScene talk = (DialogScene) bot.top();
		assertFalse(talk.line().options().isEmpty(), "it stops where something is asked, not at " + talk.line().text());
		assertTrue(took < 60 * 5, "seven lines took " + took + " ticks");
		assertFalse(bot.save().world.flags.contains("deed.goose.letter"), "and nothing has been answered");
		// answering starts a new stretch, and only once the key has come up
		var asked = talk.line();
		bot.ticks(60);
		assertTrue(asked == talk.line());
		bot.press(Button.CONFIRM);
		assertTrue(talk.line() != asked, "a press answers it");
	}

	@Test
	void aShortPressIsStillJustOnePage() throws Exception {
		GameBot bot = bot();
		bot.world().runScript("goose_letter");
		bot.ticks(8);
		DialogScene talk = (DialogScene) bot.top();
		var first = talk.line();
		bot.game.input().press(Button.INTERACT);
		bot.hold(Button.INTERACT, 12);
		assertTrue(first == talk.line(), "the first press only shows the rest of the page");
		bot.game.input().press(Button.INTERACT);
		bot.hold(Button.INTERACT, 12);
		var second = talk.line();
		assertTrue(second != first, "the second one turns it");
		bot.ticks(100);
		assertTrue(second == talk.line(), "and then it waits");
	}

	@Test
	void picturesCanBeHurriedToo() throws Exception {
		GameBot bot = bot();
		bot.game.push(new VisionScene(bot.game, "long_ago"));
		bot.ticks(5);
		bot.game.input().press(Button.INTERACT);
		int n = 0;
		while (bot.top() instanceof VisionScene && n < 60 * 60) {
			bot.tick();
			n++;
		}
		bot.game.input().setHeld(Button.INTERACT, false);
		assertFalse(bot.top() instanceof VisionScene, "it comes to an end by itself");
		assertTrue(n > 60 && n < 60 * 25, "in " + n + " ticks");
	}

	@Test
	void theVolumeCountsForEverything() throws Exception {
		GameBot bot = bot();
		Settings s = bot.game.settings();
		assertEquals(3, s.musicLevel);
		assertEquals(3, s.soundLevel);
		bot.audio.sounds.clear();
		bot.game.audio().play("tick", 0.8f, 1f);
		assertEquals(0.8f, bot.audio.loudness, 0.001f);
		s.soundLevel = 1;
		bot.game.audio().play("tick", 0.8f, 1f);
		assertTrue(bot.audio.loudness < 0.3f, "quiet is " + bot.audio.loudness);
		s.soundLevel = 0;
		bot.game.audio().play("select", 0.8f, 1f);
		assertFalse(bot.audio.sounds.containsKey("select"), "off is off");

		// the page that changes it
		String playing = bot.audio.playing;
		assertEquals(3, bot.audio.level);
		bot.game.push(new SettingsScene(bot.game));
		bot.tick();
		for (int i = 0; i < 3; i++) {
			bot.press(Button.DOWN);
		}
		bot.press(Button.LEFT);
		assertEquals(2, s.musicLevel);
		assertEquals(playing, bot.audio.playing, "the same song");
		assertEquals(2, bot.audio.level, "but quieter, at once");
		bot.press(Button.LEFT);
		bot.press(Button.LEFT);
		assertNull(bot.audio.playing);
		bot.press(Button.DOWN);
		bot.press(Button.RIGHT);
		assertEquals(1, s.soundLevel);
		bot.press(Button.BACK);
		Settings back = Settings.load(bot.platform.dataDir());
		assertEquals(0, back.musicLevel);
		assertEquals(1, back.soundLevel);
	}

	@Test
	void oldSettingsStillCount() throws Exception {
		var dir = Files.createTempDirectory("lb-comfort-old");
		Files.write(dir.resolve("settings.json"), "{\"music\": false, \"textSpeed\": 1}".getBytes(StandardCharsets.UTF_8));
		Settings s = Settings.load(dir);
		assertEquals(0, s.musicLevel, "who had the music off keeps it off");
		assertEquals(3, s.soundLevel);
		assertEquals(1, s.textSpeed);
		Files.write(dir.resolve("settings.json"), "{\"music\": true, \"musicLevel\": 77}".getBytes(StandardCharsets.UTF_8));
		assertEquals(3, Settings.load(dir).musicLevel);
	}

	@Test
	void everySongHasItsQuieterSelves() throws Exception {
		String list;
		try (var in = ComfortTest.class.getResourceAsStream("/assets/lanternbound/sounds.json")) {
			list = new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
		for (var song : dev.softwarevault.lanternbound.game.content.Songs.all()) {
			for (String level : new String[] {"", ".1", ".2"}) {
				assertTrue(list.contains("\"music." + song.track() + level + "\""), song.track() + level + " is missing in sounds.json");
			}
		}
	}

	/** The news wait on the title until somebody with a story has read them. Whoever is new here has no old times to compare. */
	@Test
	void theNewsAreReadOnce() throws Exception {
		GameBot bot = bot();
		bot.core.saveActive(true);
		bot.restart();
		bot.ticks(20);
		assertTrue(bot.top() instanceof TitleScene, "on the title: " + bot.top());
		assertEquals("", bot.game.settings().newsRead);
		bot.press(Button.QUESTS);
		bot.ticks(20);
		assertTrue(bot.top() instanceof BookScene, "the news are a book");
		assertEquals(TitleScene.VERSION, Settings.load(bot.platform.dataDir()).newsRead);
		for (int i = 0; i < 12; i++) {
			bot.press(Button.RIGHT);
			bot.ticks(20);
		}
		bot.press(Button.BACK);
		bot.ticks(20);
		assertTrue(bot.top() instanceof TitleScene);
		for (var item : News.ITEMS) {
			assertFalse(item.text().contains("\u2014") || item.text().contains("\u2013"), item.heading());
			assertTrue(item.face().isEmpty() || bot.game.atlas().find("portrait." + item.face() + ".happy") != null, "no face called " + item.face());
		}
	}

	/** Coming to an isle or into a fight: what fades in is what one sees when it is over, not a spot beside it. */
	@Test
	void theCameraIsRightFromTheFirstMoment() throws Exception {
		GameBot bot = new GameBot(new TestPlatform(java.nio.file.Files.createTempDirectory("lb-camera"), java.util.UUID.randomUUID(), "Skyfolk"), 480, 270);
		bot.newStory(0, "Wren", false, null);
		bot.settle();
		PlaythroughTest.afterTheMorning(bot);
		for (var r : dev.softwarevault.lanternbound.game.data.Regions.all()) {
			bot.world().travel(r.id(), "start");
			steady(bot, "arriving in " + r.id());
			bot.settle();
			if (!r.foes().isEmpty()) {
				bot.world().startArena(new dev.softwarevault.lanternbound.game.arena.PatrolArena(r.id(), 0));
				steady(bot, "a patrol in " + r.id());
				bot.world().leaveArena();
				bot.settle();
			}
		}
		for (var boss : dev.softwarevault.lanternbound.game.data.Bosses.all()) {
			bot.world().startArena(dev.softwarevault.lanternbound.game.arena.BossArena.rematch(boss.id()));
			steady(bot, "the fight with " + boss.name());
			bot.world().leaveArena();
			bot.settle();
		}
	}

	private static void steady(GameBot bot, String what) {
		var before = bot.level();
		for (int i = 0; i < 120 && bot.level() == before; i++) {
			bot.tick();
		}
		assertTrue(bot.level() != before, "nothing happens: " + what);
		float x = bot.level().camera.x;
		float y = bot.level().camera.y;
		for (int i = 0; i < 120 && bot.top() instanceof dev.softwarevault.lanternbound.game.scene.FadeScene; i++) {
			bot.tick();
		}
		for (int i = 0; i < 3; i++) {
			bot.tick();
			double jump = Math.hypot(bot.level().camera.x - x, bot.level().camera.y - y);
			assertTrue(jump < 5, "the picture jumps by " + Math.round(jump) + " when the fade is over: " + what);
			x = bot.level().camera.x;
			y = bot.level().camera.y;
		}
	}
}
