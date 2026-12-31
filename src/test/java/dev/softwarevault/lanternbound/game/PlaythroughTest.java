package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.look.SkinPainter;
import dev.softwarevault.lanternbound.game.look.SkinTones;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.save.SaveStore;
import dev.softwarevault.lanternbound.game.scene.MemorialScene;
import dev.softwarevault.lanternbound.game.scene.TitleScene;
import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent;
import dev.softwarevault.lanternbound.game.skyblock.Skill;

/** Plays the whole game, start to finish, through the same code paths a player uses. */
class PlaythroughTest {
	private static final UUID ME = UUID.fromString("5f3b2c1a-0d4e-4b7a-9c21-6a8e0f1d2b3c");
	private static final SkinPainter.Outfit MY_OUTFIT = new SkinPainter.Outfit(0xFF3B2A1E, 0xFFC8946A, 0xFF4A3A80, 0xFF8C2A3A, 0xFF2E3A4E, 0xFF6A6A6A);
	private static final SkinPainter.Outfit FRIEND_OUTFIT = new SkinPainter.Outfit(0xFFE8D27A, 0xFFF2D2B8, 0xFF2F7A4A, 0xFF5A3A8C, 0xFF9A8A6A, 0xFF3A2A20);

	@Test
	void prologueAndFirstChapter() throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-first"), ME, "Skyfolk");
		GameBot bot = new GameBot(p);
		assertTrue(bot.top() instanceof TitleScene, "starts on the title screen");
		bot.newStory(0, "Wren", false, null);
		bot.settle();
		SaveGame s = bot.save();
		assertEquals("Wren", s.hero.name);
		assertEquals(ME, s.owner);
		assertTrue(bot.flag("pro.started"), "the prologue ran");
		assertTrue(s.quests.isActive("st_first_echo"), "the first echo quest was given");

		// the very first echo: a few minutes of anything in SkyBlock (150 XP), a single crop isn't enough
		bot.core.inject(new SbEvent.SkillXp(Island.HUB, Skill.FARMING, 4, 1, 3));
		bot.settle();
		assertTrue(!bot.flag("done.st_first_echo") && bot.save().pending.isEmpty(), "one crop is not an echo yet");
		for (int i = 0; i < 40; i++) {
			bot.core.inject(new SbEvent.SkillXp(Island.HUB, Skill.FARMING, 4, 1, 3));
		}
		bot.settle();
		assertTrue(bot.flag("done.st_first_echo"), "the echo arrived");
		bot.playUntil("ch1.done");
		report(bot);
	}

	@Test
	void soloStoryFromTitleToRetirement() throws Exception {
		Path dir = Files.createTempDirectory("lb-solo");
		TestPlatform p = new TestPlatform(dir, ME, "Skyfolk");
		p.skin = SkinPainter.person(MY_OUTFIT, false, false, 1).image();
		int[] myColours = SkinTones.of(p.skin);
		java.util.Set<String> played = java.util.concurrent.ConcurrentHashMap.newKeySet();
		dev.softwarevault.lanternbound.game.story.ScriptRunner.watcher = played::add;
		GameBot bot = new GameBot(p);
		bot.careful = true;
		bot.newStory(0, "Wren", false, null);
		bot.settle();
		assertTrue(bot.save().hero.look.ownSkin, "a new hero wears the player's skin");
		assertArrayEquals(myColours, bot.core.skinTones(), "the skin was read");
		assertEquals(1, p.skinReads, "once");
		bot.playUntil("ch2.done");

		// close Minecraft, open it again, continue from the title screen
		bot.game.storePosition();
		String before = bot.progressKey();
		int level = bot.save().hero.level;
		long glimmers = bot.save().hero.glimmers;
		bot.restart();
		assertTrue(bot.top() instanceof TitleScene);
		assertTrue(bot.core.active() != null && bot.core.active().slot == 0, "the active slot comes back after a restart");
		assertArrayEquals(myColours, bot.core.skinTones(), "the skin's colours are there from the first frame");
		p.skin = null;
		bot.ticks(10);
		assertEquals(2, p.skinReads, "asked again in case the skin changed, without a second reading when it did not");
		assertArrayEquals(myColours, bot.core.skinTones());
		bot.continueStory(0);
		assertEquals(before, bot.progressKey(), "the story is exactly where we left it");
		assertEquals(level, bot.save().hero.level);
		assertEquals(glimmers, bot.save().hero.glimmers);

		bot.playUntil("ending");
		bot.playUntil("side stories", () -> bot.save().world.flags.containsAll(
				java.util.List.of("side.moon_done", "side.prism_done", "side.frost_done")));
		bot.playUntil("epi.home");

		// the sunset ends in a night: down the well, twelve hours, and out the other side into morning
		bot.playUntil("night");
		bot.playUntil("morning");
		assertTrue(bot.region().equals("hearthstead") || bot.unlocked("hearthstead"), "the morning ends at home");

		// put the lantern down
		bot.allowRetire = true;
		bot.goTo("hearthstead");
		for (int i = 0; i < 6 && !(bot.top() instanceof TitleScene); i++) {
			bot.talkTo("odile");
		}
		if (!(bot.top() instanceof TitleScene)) {
			throw bot.stuck("retiring should end on the title screen");
		}
		SaveStore.Loaded l = bot.core.store().load(0);
		assertEquals(SaveStore.Status.OK, l.status());
		assertTrue(l.save().retired, "the save is a memorial now");
		assertTrue(!l.save().hero.look.ownSkin, "a retired hero keeps the colours they had");
		assertArrayEquals(myColours, l.save().hero.look.tones);
		assertTrue(l.save().epitaph.contains("Lamplighter"), l.save().epitaph);

		// SkyBlock goes on, but a retired hero gets nothing more
		bot.core.inject(new SbEvent.SkillXp(Island.HUB, Skill.MINING, 5000, 10, 30));
		assertTrue(l.save().pending.isEmpty() && (bot.core.active() == null || bot.core.active().pending.isEmpty()));

		// the slot now opens the memorial
		bot.press(Button.CONFIRM);
		bot.tick();
		assertTrue(bot.top() instanceof MemorialScene, "a retired slot opens the memorial");
		bot.press(Button.BACK);
		bot.tick();
		assertTrue(bot.top() instanceof TitleScene);
		dev.softwarevault.lanternbound.game.story.ScriptRunner.watcher = null;
		java.util.Set<String> never = new TreeSet<>(bot.game.script().all().keySet());
		never.removeAll(played);
		System.out.println("    story labels played: " + played.size() + " of " + bot.game.script().all().size());
		System.out.println("    never played: " + never);
		report(bot);
	}

	/**
	 * Somebody who keeps closing the game in the middle of a talk, or on the results of a fight: every time the
	 * story has to go on right there, and nothing may be lost or given twice.
	 */
	@Test
	void theStoryForSomebodyWhoKeepsLeaving() throws Exception {
		GameBot bot = new GameBot(new TestPlatform(Files.createTempDirectory("lb-restless"), ME, "Skyfolk"));
		bot.newStory(0, "Wren", false, null);
		bot.restless = 17;
		bot.settle();
		bot.playUntil("ending");
		bot.playUntil("epi.home");
		bot.playUntil("night");
		bot.playUntil("morning");
		System.out.println("    left in the middle of something " + bot.timesLeft + " times");
		assertTrue(bot.timesLeft > 60, "left only " + bot.timesLeft + " times");
	}

	/**
	 * Fights that begin by themselves where somebody walks in: whoever leaves one stands outside again, nothing begins
	 * while they stand there, and it begins once more when they walk back in, with a shorter scene than before.
	 */
	@Test
	void aFightThatWasLeftBeginsAgainWhenYouWalkBackIn() throws Exception {
		int fights = 0;
		for (var region : dev.softwarevault.lanternbound.game.data.Regions.all()) {
			for (var t : dev.softwarevault.lanternbound.game.scene.WorldScene.map(region.id()).things) {
				if (!t.type().equals("trigger") || !t.extra().contains("!boss.")) {
					continue;
				}
				GameBot bot = new GameBot(new TestPlatform(Files.createTempDirectory("lb-back-in"), ME, "Skyfolk"));
				bot.newStory(0, "Wren", false, null);
				bot.settle();
				afterTheMorning(bot);
				SaveGame s = bot.save();
				s.hero.level = 90;
				for (String f : t.extra().split(",")) {
					if (f.startsWith("!")) {
						s.world.flags.remove(f.substring(1));
					} else {
						s.world.flags.add(f);
					}
				}
				s.world.flags.removeIf(f -> f.startsWith("seen."));
				s.world.flags.remove("trig." + t.id());
				bot.goTo(region.id());
				int[] pages = new int[2];
				for (int time = 0; time < 2; time++) {
					bot.place((t.x() + t.x2() + 1) * 8f, (t.y() + t.y2() + 1) * 8f, dev.softwarevault.lanternbound.game.entity.Actor.UP);
					for (int i = 0; i < 9000 && !bot.world().inArena(); i++) {
						if (bot.top() instanceof dev.softwarevault.lanternbound.game.scene.DialogScene) {
							bot.press(Button.CONFIRM);
							pages[time]++;
						}
						bot.tick();
					}
					String where = t.id() + " in " + region.id() + ", time " + (time + 1);
					assertTrue(bot.world().inArena(), "the fight begins: " + where);
					fights++;
					bot.world().arena().forfeit(bot.world());
					bot.settle();
					var h = bot.level().hero;
					int tx = (int) (h.x / 16), ty = (int) (h.y / 16);
					assertTrue(tx < t.x() || tx > t.x2() || ty < t.y() || ty > t.y2(), "outside again: " + where);
					bot.ticks(200);
					assertTrue(!bot.world().inArena() && bot.top() == bot.world(), "nothing begins while standing there: " + where);
				}
				assertTrue(pages[1] <= pages[0], t.id() + ": the second time takes longer, " + pages[1] + " pages after " + pages[0]);
			}
		}
		assertTrue(fights >= 32, "only " + fights + " fights");
	}

	/** What an older version cut off is taken back, and what has come to its end stays as it is. */
	@Test
	void onlyWhatWasCutOffIsTakenBack() throws Exception {
		GameBot bot = new GameBot(new TestPlatform(Files.createTempDirectory("lb-back"), ME, "Skyfolk"));
		bot.newStory(0, "Wren", false, null);
		bot.settle();
		SaveGame s = bot.save();
		var quests = bot.core.quests;
		var script = bot.game.script();
		assertEquals(Set.of(), dev.softwarevault.lanternbound.game.content.LooseEnds.takeBack(s, script, quests), "nothing has been cut off");
		// begun, but the talk never got to its quest
		s.world.flags.addAll(java.util.List.of("h8.shift_given", "tale.tock", "h8.met"));
		s.world.flags.add("done.st2_mill");
		assertEquals(Set.of("h8.shift_given", "tale.tock"), dev.softwarevault.lanternbound.game.content.LooseEnds.takeBack(s, script, quests));
		assertTrue(!bot.flag("h8.shift_given") && bot.flag("h8.met"), "only what was cut off is gone");
		// with the quest in the log, or done, it all happened the way it should
		s.world.flags.addAll(java.util.List.of("h8.shift_given", "tale.tock"));
		s.quests.accept(quests.get("st2_shift"), bot.core.sky(), bot.game.now());
		s.world.flags.add("done.t_tock_1");
		assertEquals(Set.of(), dev.softwarevault.lanternbound.game.content.LooseEnds.takeBack(s, script, quests));
	}

	/** In the middle of a talk that an update has taken out of the story: what it began goes back to its beginning. */
	@Test
	void aTalkThatIsGoneBeginsAgainSomewhereElse() throws Exception {
		GameBot bot = new GameBot(new TestPlatform(Files.createTempDirectory("lb-gone"), ME, "Skyfolk"));
		bot.newStory(0, "Wren", false, null);
		bot.settle();
		SaveGame s = bot.save();
		s.world.flags.add("tale.tock");
		s.world.telling = "a_label_nobody_wrote 3 12345";
		bot.core.store().saveNow(s);
		bot.boot();
		bot.game.continueGame(bot.core.store().load(0).save());
		bot.settle();
		assertEquals("", bot.save().world.telling);
		assertTrue(!bot.flag("tale.tock"), "the talk can be had again");
	}

	/** The long side stories for somebody who closes the game in the middle of talks, chases, races and last rounds. */
	@Test
	void theLongStoriesForSomebodyWhoKeepsLeaving() throws Exception {
		for (boolean forgetful : new boolean[] {false, true}) {
			int left = 0;
			for (dev.softwarevault.lanternbound.game.content.Sagas.Saga saga : dev.softwarevault.lanternbound.game.content.Sagas.big()) {
				GameBot bot = new GameBot(new TestPlatform(Files.createTempDirectory("lb-restless-saga"), ME, "Skyfolk"));
				bot.newStory(0, "Wren", false, null);
				bot.settle();
				afterTheMorning(bot);
				bot.save().quests.active.clear();
				bot.restless = 11;
				bot.forgetful = forgetful;
				bot.play(saga);
				left += bot.timesLeft;
			}
			System.out.println("    " + (forgetful ? "an older version " : "") + "left in the middle of the long stories " + left + " times");
			assertTrue(left > 40, "left only " + left + " times");
		}
	}

	/**
	 * The same with saves like those from before 1.6, which don't know what they are in the middle of: whatever was
	 * cut off has to be there again from its beginning.
	 */
	@Test
	void theStoryForSomebodyWhoKeptLeavingAnOlderVersion() throws Exception {
		GameBot bot = new GameBot(new TestPlatform(Files.createTempDirectory("lb-forgetful"), ME, "Skyfolk"));
		bot.newStory(0, "Wren", false, null);
		bot.restless = 23;
		bot.forgetful = true;
		bot.settle();
		bot.playUntil("ending");
		bot.playUntil("epi.home");
		bot.playUntil("night");
		bot.playUntil("morning");
		System.out.println("    left an older version in the middle of something " + bot.timesLeft + " times");
		assertTrue(bot.timesLeft > 60, "left only " + bot.timesLeft + " times");
	}

	/** Somebody who answers whatever comes to mind: no answer may lead into a dead end, in the story or in the long ones beside it. */
	@Test
	void theStoryForSomebodyWhoAnswersAnything() throws Exception {
		GameBot bot = new GameBot(new TestPlatform(Files.createTempDirectory("lb-whim"), ME, "Skyfolk"));
		bot.newStory(0, "Wren", false, null);
		bot.whim = new java.util.Random(21);
		bot.settle();
		for (String goal : java.util.List.of("ending", "epi.home", "night", "morning")) {
			bot.playUntil(goal);
		}
		for (var saga : dev.softwarevault.lanternbound.game.content.Sagas.big()) {
			bot.play(saga);
		}
		System.out.println("    chose " + bot.save().world.choices);
	}

	/** Somebody who loses every great fight the first time and leaves, or walks out of it: there has to be a second time. */
	@Test
	void theStoryForSomebodyWhoRunsFromEveryFight() throws Exception {
		GameBot bot = new GameBot(new TestPlatform(Files.createTempDirectory("lb-timid"), ME, "Skyfolk"));
		bot.newStory(0, "Wren", false, null);
		bot.timid = true;
		bot.settle();
		bot.playUntil("ending");
		bot.playUntil("side stories", () -> bot.save().world.flags.containsAll(
				java.util.List.of("side.moon_done", "side.prism_done", "side.frost_done")));
		bot.playUntil("epi.home");
		bot.playUntil("night");
		bot.playUntil("morning");
		System.out.println("    ran from " + bot.fled);
		bot.notes.forEach(n -> System.out.println("    note " + n));
		assertTrue(bot.fled.size() >= 26, "ran from only " + bot.fled.size());
	}

	/** Saves from before 1.6 in which a great foe was beaten and its ending never heard. */
	@Test
	void anEndingNobodyHeardIsToldAfterAll() throws Exception {
		for (String[] lost : new String[][] {{"sexton", "lit.lanternvale"}, {"vey", "ch4.done"}, {"vigil", "epi.home"}, {"gulp", "hollis.home"}, {"nocturne", "morning"}}) {
			GameBot bot = new GameBot(new TestPlatform(Files.createTempDirectory("lb-lost"), ME, "Skyfolk"));
			bot.newStory(0, "Wren", false, null);
			bot.settle();
			SaveGame s = bot.save();
			s.world.flags.add("boss." + lost[0]);
			s.world.unlocked.add(dev.softwarevault.lanternbound.game.data.Bosses.get(lost[0]).region());
			s.world.telling = "";
			bot.core.store().saveNow(s);
			bot.boot();
			bot.game.continueGame(bot.core.store().load(0).save());
			bot.settle();
			assertTrue(bot.flag(lost[1]) || lost[0].equals("vigil") && bot.flag("ending"), "the end of " + lost[0] + " was told");
		}
	}

	/**
	 * The five long stories, one after the other, for somebody who has done everything else: every part is
	 * started by whoever should start it, everybody it sends you to is there, and it comes to its end.
	 */
	@Test
	void theLongStoriesFromStartToEnd() throws Exception {
		java.util.Set<String> played = java.util.concurrent.ConcurrentHashMap.newKeySet();
		dev.softwarevault.lanternbound.game.story.ScriptRunner.watcher = played::add;
		try {
			for (dev.softwarevault.lanternbound.game.content.Sagas.Saga saga : dev.softwarevault.lanternbound.game.content.Sagas.big()) {
				TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-saga"), ME, "Skyfolk");
				GameBot bot = new GameBot(p);
				bot.careful = true;
				bot.newStory(0, "Wren", false, null);
				bot.settle();
				afterTheMorning(bot);
				bot.save().quests.active.clear();
				bot.play(saga);
				report(bot);
			}
			// and all five at the same time, with a word for everybody on the way and once it's all over
			GameBot bot = new GameBot(new TestPlatform(Files.createTempDirectory("lb-sagas"), ME, "Skyfolk"));
			bot.newStory(0, "Wren", false, null);
			bot.settle();
			afterTheMorning(bot);
			bot.save().quests.active.clear();
			bot.play(dev.softwarevault.lanternbound.game.content.Sagas.big().toArray(new dev.softwarevault.lanternbound.game.content.Sagas.Saga[0]));
			bot.chatWithEveryone();
			for (String r : bot.openRegions()) {
				bot.visit(r, false);
			}
			report(bot);
			java.util.Set<String> never = new TreeSet<>();
			var script = dev.softwarevault.lanternbound.game.story.Script.loadAll();
			for (String label : script.all().keySet()) {
				String file = script.origin(label);
				if (!played.contains(label) && file.matches("(goosepost|amasround|wickby|brass|stillfolk):.*")) {
					never.add(label);
				}
			}
			System.out.println("    never played in the long stories: " + never);
		} finally {
			dev.softwarevault.lanternbound.game.story.ScriptRunner.watcher = null;
		}
	}

	/** A story in which everything has happened that the long ones could be waiting for. */
	static void afterTheMorning(GameBot bot) {
		SaveGame s = bot.save();
		s.hero.level = 78;
		s.world.chapter = 25;
		// everything the main story ever writes down, apart from what doesn't last and the other two dawns
		java.util.Set<String> passing = java.util.Set.of("pip_gone", "away.odile", "sun.away", "dawn.pip", "dawn.ember", "pip.down");
		var script = bot.game.script();
		script.all().forEach((label, lines) -> {
			if (script.origin(label).matches("(goosepost|amasround|wickby|brass|stillfolk):.*")) {
				return;
			}
			for (var l : lines) {
				if (l instanceof dev.softwarevault.lanternbound.game.story.Script.Cmd c) {
					if (c.name().equals("flag") && !passing.contains(c.args()[0])) {
						s.world.flags.add(c.args()[0]);
					} else if (c.name().equals("quest")) {
						s.world.flags.add("done." + c.args()[0]);
					} else if (c.name().equals("unlock")) {
						s.world.flags.add("unlock." + c.args()[0]);
					}
				}
			}
		});
		for (var b : dev.softwarevault.lanternbound.game.data.Bosses.all()) {
			if (!b.id().equals("last_grey")) {
				s.world.flags.add("boss." + b.id());
			}
		}
		for (var r : dev.softwarevault.lanternbound.game.data.Regions.all()) {
			if (!r.id().equals("wickby")) {
				s.world.unlocked.add(r.id());
			}
		}
		for (var saga : dev.softwarevault.lanternbound.game.content.Sagas.small()) {
			s.world.flags.add(saga.over);
			saga.parts.forEach(p -> s.world.flags.add("done." + p.quest()));
		}
		s.world.choices.put("sun", "Sol");
		s.world.choices.put("dawn", "sparks");
		bot.world().travel("hearthstead", "start");
		bot.settle();
	}

	/**
	 * The three ways the night can end. Each starts at the rim with Nocturne beaten, as if the
	 * whole Night Road had been walked, and lets the bot pick that ending when it's offered.
	 */
	@Test
	void everyDawn() throws Exception {
		for (String ending : java.util.List.of("dawn_pip", "dawn_ember", "dawn_sparks")) {
			TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-dawn"), ME, "Skyfolk");
			GameBot bot = new GameBot(p);
			bot.newStory(0, "Wren", false, null);
			bot.settle();
			SaveGame s = bot.save();
			s.hero.level = 76;
			s.world.chapter = 24;
			for (String f : java.util.List.of("ending", "epi.home", "night", "pip.down", "sun.with", "sun.words", "sun.s2", "sun.s3",
					"sun.s4", "h12.arrived", "h12.gathered", "away.odile", "boss.nocturne", "hollis.home")) {
				s.world.flags.add(f);
			}
			s.world.flags.remove("pip_gone"); // the night begins with Pip leaving the lantern (night_begins)
			s.world.unlocked.add("daybreak");
			s.world.choices.put("sun", "Sol");
			if (ending.equals("dawn_ember")) {
				s.hero.give("vigil_ember", 1);
			}
			if (ending.equals("dawn_sparks")) {
				s.world.flags.add("sparks.whole");
			}
			bot.goTo("daybreak");
			bot.prefer = ending;
			bot.world().runScript("dawn_choice");
			bot.settle();
			String choice = ending.substring(5);
			assertEquals(choice, s.world.choices.get("dawn"), "the dawn went the " + choice + " way");
			assertTrue(bot.flag("morning") && !bot.flag("away.odile"), "morning, and Odile is home");
			assertEquals("hearthstead", bot.region(), "the morning starts at home");
			boolean pipHome = bot.person("pip") != null;
			assertEquals(!choice.equals("pip"), pipHome, "Pip is home unless it became the sun's last spark");
			assertTrue(bot.world().sun() == null, "the sun is up in the sky now, not walking beside you");
			if (choice.equals("ember")) {
				assertTrue(s.hero.count("vigil_ember") == 0, "Vigil's ember went into the sunrise");
			}
			bot.talkTo("odile");
			assertTrue(bot.flag("morning.talked"), "Odile has something to say about the morning");
			report(bot);
		}
	}

	@Test
	void explorerTalksToEveryoneAndTriesEveryDoor() throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-explore"), ME, "Skyfolk");
		java.util.Set<String> played = java.util.concurrent.ConcurrentHashMap.newKeySet();
		dev.softwarevault.lanternbound.game.story.ScriptRunner.watcher = played::add;
		try {
			GameBot bot = new GameBot(p);
			bot.explorer = true;
			bot.newStory(0, "Juniper", false, null);
			bot.settle();
			// a patrol post before the hero is ready for patrols
			bot.core.inject(new SbEvent.SkillXp(Island.HUB, Skill.COMBAT, 200, 5, 10));
			bot.settle();
			bot.playUntil("ch1.arrived");
			bot.use("patrol");
			bot.settle();
			bot.playUntil("ending");
			bot.chatWithEveryone();
			bot.bumpIntoExits();
			java.util.Set<String> never = new TreeSet<>(bot.game.script().all().keySet());
			never.removeAll(played);
			System.out.println("    explorer played " + played.size() + " of " + bot.game.script().all().size() + " labels");
			System.out.println("    never played: " + never);
			report(bot);
		} finally {
			dev.softwarevault.lanternbound.game.story.ScriptRunner.watcher = null;
		}
	}

	private static final UUID FRIEND = UUID.fromString("a1b2c3d4-e5f6-4711-8899-aabbccddeeff");

	/** Pause menu, Partner card, Copy my card, Done, back to the game. */
	static String copyCard(GameBot bot) {
		bot.settle();
		bot.press(Button.BACK);
		bot.tick();
		for (int i = 0; i < 4; i++) {
			bot.press(Button.DOWN);
		}
		bot.press(Button.CONFIRM);
		bot.tick();
		bot.press(Button.CONFIRM);
		bot.press(Button.DOWN);
		bot.press(Button.DOWN);
		bot.press(Button.CONFIRM);
		bot.tick();
		bot.press(Button.BACK);
		bot.settle();
		return bot.platform.clipboard;
	}

	/** Pause menu, Partner card, Use my friend's card, Done. */
	static void useCard(GameBot bot, String card) {
		bot.platform.clipboard = card;
		bot.settle();
		bot.press(Button.BACK);
		bot.tick();
		for (int i = 0; i < 4; i++) {
			bot.press(Button.DOWN);
		}
		bot.press(Button.CONFIRM);
		bot.tick();
		bot.press(Button.DOWN);
		bot.press(Button.CONFIRM);
		bot.press(Button.DOWN);
		bot.press(Button.CONFIRM);
		bot.tick();
		bot.press(Button.BACK);
		bot.settle();
	}

	@Test
	void coopWithAFriendsCard() throws Exception {
		// the friend starts first, with a companion of their own making
		TestPlatform pb = new TestPlatform(Files.createTempDirectory("lb-friend"), FRIEND, "Pal");
		pb.skin = SkinPainter.person(FRIEND_OUTFIT, false, true, 1).image();
		GameBot b = new GameBot(pb);
		b.newStory(0, "Ash", true, "Bea");
		b.settle();
		assertTrue(b.save().coop != null && b.save().coop.partnerName.equals("Bea"), "local partner made");
		assertTrue(!b.save().coop.partner.look.ownSkin && b.save().coop.partner.look.tones == null, "a companion wears picked colours");
		assertTrue(b.world().partner() != null, "the companion walks with you");
		String card = copyCard(b);
		assertTrue(card.startsWith("LBP1:"), "partner card copied: " + card);

		// we start a co-op story straight from their card
		TestPlatform pa = new TestPlatform(Files.createTempDirectory("lb-coop"), ME, "Skyfolk");
		pa.clipboard = card;
		GameBot a = new GameBot(pa);
		a.newStory(1, "Wren", true, null);
		a.settle();
		assertEquals("Ash", a.save().coop.partnerName);
		assertTrue(!a.save().coop.partner.look.ownSkin, "the friend's hero does not wear my skin");
		assertArrayEquals(SkinTones.of(pb.skin), a.save().coop.partner.look.tones, "it wears my friend's");
		assertEquals(b.save().coop.coopId, a.save().coop.coopId, "both saves share one co-op id");
		assertTrue(a.world().partner() != null);

		// both reach the patrol roster, then take notices for two from Brin
		a.playUntil("patrols");
		b.playUntil("patrols");
		a.goTo("lanternvale");
		a.takingNotices = true;
		a.highestRank = dev.softwarevault.lanternbound.game.quest.Rank.IMPOSSIBLE;
		a.talkTo("brin");
		a.takingNotices = false;
		java.util.List<String> mine = new java.util.ArrayList<>();
		for (var q : a.save().quests.active) {
			if (a.core.quests.get(q.id).type == dev.softwarevault.lanternbound.game.quest.QuestDef.Type.COOP) {
				mine.add(q.id);
			}
		}
		assertTrue(!mine.isEmpty() && mine.size() <= 3, "notices for two taken: " + mine);
		String shared = mine.get(0);
		java.util.List<String> theirs = b.save().quests.offers(dev.softwarevault.lanternbound.game.quest.QuestLog.COOP_BOARD,
				b.game.day(), b.save().coop.coopId.hashCode(), b.core.quests, b.save().world.flags, b.core.sky());
		assertTrue(theirs.contains(shared) || b.save().quests.isActive(shared), "the friend sees the same notice: " + theirs);
		var def = b.core.quests.get(shared);
		b.save().quests.accept(def, b.core.sky(), pb.now());

		// each does a bit more than half
		var qa = a.save().quests.byId(shared);
		var qb = b.save().quests.byId(shared);
		for (int i = 0; i < def.goals.size(); i++) {
			var g = qa.goals(def).get(i);
			var h = qb.goals(def).get(i);
			if (qa.target[i] < 0) {
				for (SbEvent e : GameBot.events(g, 1)) {
					a.core.inject(e);
					b.core.inject(e);
				}
			}
			// a bit more than half; for a goal of two (two INSANE drops) that would already be all of it, so one each
			double half = Math.min(Math.ceil(qa.target[i] * 0.55), qa.target[i] - 1);
			while (qa.progress[i] < half) {
				for (SbEvent e : GameBot.events(g, half - qa.progress[i])) {
					a.core.inject(e);
				}
			}
			while (qb.progress[i] < half) {
				for (SbEvent e : GameBot.events(h, half - qb.progress[i])) {
					b.core.inject(e);
				}
			}
		}
		assertTrue(!qa.done && !qb.done, "half each isn't done on its own");

		// trading cards adds it up, and the echo arrives without another SkyBlock event
		long expBefore = a.totalExp();
		useCard(a, copyCard(b));
		a.settle();
		assertTrue(a.save().quests.hasCompleted(shared), "the shared notice completed from the card");
		assertTrue(a.totalExp() > expBefore, "and paid out");

		// the friend being further along never skips our own story
		b.playUntil("ch1.done");
		useCard(a, copyCard(b));
		assertTrue(a.save().coop.sharedFlags.contains("boss.sexton"));
		assertTrue(!a.flag("boss.sexton"), "their boss is not our boss");
		a.playUntil("ch1.done");
		assertTrue(a.flag("boss.sexton") && a.flag("lit.lanternvale"), "we fought the Sexton ourselves");
		report(a);
	}

	static void report(GameBot bot) {
		System.out.println("  --- " + bot.ticks / 60 / 60 + " game minutes, " + bot.boardQuestsDone + " notices "
				+ bot.ranksDone + ", " + bot.storyQuestsDone + " story quests, " + bot.patrolsDone + " patrols ("
				+ bot.expFromPatrols + " exp), " + bot.days + " days, " + bot.defeats + " defeats");
		for (String t : bot.timeline) {
			System.out.println("    " + t);
		}
		for (String n : new TreeSet<>(bot.notes)) {
			System.out.println("    note: " + n);
		}
		System.out.println("    sounds: " + bot.audio.sounds.keySet());
		System.out.println("    music: " + bot.audio.songs.keySet());
		checkSoundsExist(bot);
	}

	/** Every sound and song a run asked for must be in sounds.json; voice barks are optional. */
	static void checkSoundsExist(GameBot bot) {
		Set<String> known = new HashSet<>();
		try (InputStream in = PlaythroughTest.class.getResourceAsStream("/assets/lanternbound/sounds.json")) {
			assertTrue(in != null, "sounds.json is missing");
			String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
			Matcher m = Pattern.compile("\"([a-z0-9_.]+)\"\\s*:\\s*\\{").matcher(text);
			while (m.find()) {
				known.add(m.group(1));
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		Set<String> missing = new TreeSet<>();
		for (String id : bot.audio.sounds.keySet()) {
			if (!known.contains(id) && !id.startsWith("bark_")) {
				missing.add(id);
			}
		}
		for (String song : bot.audio.songs.keySet()) {
			if (!known.contains("music." + song)) {
				missing.add("music." + song);
			}
		}
		assertTrue(missing.isEmpty(), "no sound file for " + missing);
	}
}
