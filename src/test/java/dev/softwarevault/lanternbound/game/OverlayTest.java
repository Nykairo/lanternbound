package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.gfx.LayoutProbe;
import dev.softwarevault.lanternbound.game.quest.QuestState;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.scene.Overlay;
import dev.softwarevault.lanternbound.game.scene.SettingsScene;
import dev.softwarevault.lanternbound.game.input.Input.Button;

/** The card and the tracker on Minecraft's own screen, and the settings that belong to them. */
class OverlayTest {
	private final List<Core.Notice> arrived = new ArrayList<>();

	private static GameBot story() throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-overlay"), UUID.randomUUID(), "Skyfolk");
		GameBot bot = new GameBot(p);
		bot.game.newGame(0, "Wren", new SaveGame.Look(), false, s -> s.quests.active.clear());
		bot.settle();
		bot.save().quests.active.clear();
		bot.save().pending.clear();
		while (bot.core.pollNotice() != null) {
			// what the first minutes had to say
		}
		return bot;
	}

	private static void onSkyblock(GameBot bot) {
		bot.core.tracker.onScoreboard("\u00a7e\u00a7lSKYBLOCK", List.of("\u00a77  \u00a7bVillage", "Purse: 1,234"), bot.platform.clock);
		bot.core.tracker.onTabList(List.of("\u00a7b\u00a7lArea: \u00a77Hub", " Profile: Mango"));
	}

	private static QuestState take(GameBot bot, String id) {
		return bot.save().quests.accept(bot.core.quests.get(id), dev.softwarevault.lanternbound.game.quest.Sky.unknown(), bot.platform.clock);
	}

	private boolean look(Overlay o, GameBot bot, long later) {
		bot.platform.clock += later;
		return o.update(bot.platform.clock, arrived::add);
	}

	@Test
	void theTrackerFollowsTheQuestThatMoves() throws Exception {
		GameBot bot = story();
		Overlay o = new Overlay(bot.core);
		QuestState market = take(bot, "lv_market");
		QuestState graves = take(bot, "lv_graveshift");
		assertFalse(look(o, bot, 1000), "nothing to see while not on SkyBlock");
		onSkyblock(bot);
		graves.progress[0] = graves.target[0] / 2;
		assertTrue(look(o, bot, 1000));
		assertEquals(graves, o.tracked(), "before anything moves it is the one closest to done");
		market.progress[1] += 3;
		look(o, bot, 1000);
		assertEquals(market, o.tracked());
		assertEquals(1, o.trackedGoal(), "and the goal that moved");
		market.progress[1] = market.target[1];
		look(o, bot, 1000);
		assertEquals(market, o.tracked());
		assertEquals(0, o.trackedGoal(), "a goal that is done makes room for the next one");
		look(o, bot, 5 * 60_000);
		assertEquals(graves, o.tracked(), "after a while without news the closest one is back");
		bot.core.settings.hud = false;
		assertFalse(look(o, bot, 1000));
		bot.core.settings.hud = true;
		graves.done = true;
		market.done = true;
		assertFalse(look(o, bot, 1000), "finished quests are not tracked");
		bot.save().pending.add(new SaveGame.Reward());
		assertTrue(look(o, bot, 1000), "but a waiting echo is announced");
	}

	@Test
	void everyNoticeArrivesOnce() throws Exception {
		GameBot bot = story();
		Overlay o = new Overlay(bot.core);
		Core.Notice one = new Core.Notice("Echo gathered!", "Market Day", 0xFFF6B93B, "quest_done", "fx.echo_orb");
		Core.Notice two = new Core.Notice("Lucky echo!", "Crazy rare drop: Necron's Handle", 0xFFFFE07A, "lucky_big", "p.lucky_chest");
		bot.core.notice(one);
		bot.core.notice(two);
		assertTrue(look(o, bot, 16));
		assertEquals(one, o.card());
		look(o, bot, 3000);
		assertEquals(List.of(one), arrived, "the second waits its turn");
		look(o, bot, 2000);
		assertEquals(two, o.card());
		look(o, bot, 6000);
		assertNull(o.card());
		assertEquals(List.of(one, two), arrived);
		bot.core.settings.toasts = false;
		bot.core.notice(one);
		assertFalse(look(o, bot, 1000), "no card when they are switched off");
		assertEquals(3, arrived.size(), "but the chat still hears of it");
	}

	@Test
	void everySettingAboutItDoesSomething() throws Exception {
		GameBot bot = story();
		Settings s = bot.core.settings;
		assertEquals(4, s.hudPixel(4));
		s.hudScale = 2;
		assertEquals(6, s.hudPixel(4));
		s.hudScale = 3;
		assertEquals(8, s.hudPixel(4));
		assertEquals(2, s.hudPixel(1));
		s.hudScale = 1;
		bot.game.push(new SettingsScene(bot.game));
		bot.ticks(5);
		// the tracker row goes round through off, name and goal, name only
		for (int i = 0; i < 8; i++) {
			bot.press(Button.DOWN);
			bot.ticks(3);
		}
		List<String> seen = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			seen.add(s.hud + " " + s.hudGoal);
			bot.press(Button.RIGHT);
			bot.ticks(3);
		}
		assertEquals(List.of("true true", "false true", "true false"), seen);
		assertEquals("true true", s.hud + " " + s.hudGoal);
		bot.press(Button.BACK);
		bot.ticks(20);
		Settings again = Settings.load(bot.platform.dataDir());
		assertTrue(again.hud && again.hudGoal);
	}

	@Test
	void aCardNeverTouchesTheQuestBelowWhileItComesAndGoes() throws Exception {
		GameBot bot = story();
		onSkyblock(bot);
		take(bot, "sb_longbook");
		List<String> problems = new ArrayList<>();
		LayoutAudit audit = new LayoutAudit();
		for (Settings.Corner corner : Settings.Corner.values()) {
			bot.core.settings.hudCorner = corner;
			Overlay o = new Overlay(bot.core);
			look(o, bot, 1000);
			bot.core.notice(new Core.Notice("One for the shelf!", "First Superior Dragon", 0xFFFFE07A, "lucky", "trophy.cup_gold"));
			look(o, bot, 1000);
			assertNotNull(o.card());
			for (int at = 0; at < 4700; at += 15) {
				look(o, bot, 15);
				ImageCanvas c = new ImageCanvas(bot.game.atlas(), 427, 240);
				audit.begin();
				LayoutProbe.listener = audit;
				try {
					o.render(c, bot.platform.clock, "J");
				} finally {
					LayoutProbe.listener = null;
				}
				for (String p : audit.problems(427, 240)) {
					// sliding in from the edge is what a card does
					if (!p.contains("runs off the screen")) {
						problems.add(corner + " after " + at + " ms: " + p);
					}
				}
			}
		}
		assertTrue(problems.isEmpty(), problems.size() + " times\n" + String.join("\n", problems.subList(0, Math.min(12, problems.size()))));
	}

	@Test
	void nothingRunsIntoAnythingInAnyCornerAtAnySize() throws Exception {
		GameBot bot = story();
		onSkyblock(bot);
		QuestState q = take(bot, "sc_shine");
		take(bot, "lv_market");
		for (int i = 0; i < 12; i++) {
			bot.save().pending.add(new SaveGame.Reward());
		}
		Path shots = UiTourTest.SHOTS.resolve("overlay");
		LayoutAudit audit = new LayoutAudit();
		List<String> problems = new ArrayList<>();
		int[][] sizes = {{240, 135}, {320, 180}, {480, 270}, {960, 540}};
		for (int[] size : sizes) {
			for (Settings.Corner corner : Settings.Corner.values()) {
				for (int mode = 0; mode < 3; mode++) {
					bot.core.settings.hudCorner = corner;
					bot.core.settings.hudGoal = mode > 0;
					Overlay o = new Overlay(bot.core);
					look(o, bot, 1000);
					q.progress[mode] += 1;
					bot.core.notice(new Core.Notice("Lucky echo!", "Crazy rare drop: Enchanted Book (Ultimate Soul Eater V)", 0xFFFFE07A, "lucky_big", "p.lucky_chest"));
					look(o, bot, 1000);
					assertNotNull(o.card());
					look(o, bot, 400 * mode);
					ImageCanvas c = new ImageCanvas(bot.game.atlas(), size[0], size[1]);
					c.rect(0, 0, size[0], size[1], 0xFF5F8FB8);
					audit.begin();
					LayoutProbe.listener = audit;
					try {
						o.render(c, bot.platform.clock, "J");
					} finally {
						LayoutProbe.listener = null;
					}
					if (mode > 0) {
						for (String p : audit.problems(size[0], size[1])) {
							problems.add(size[0] + "x" + size[1] + " " + corner + " " + mode + ": " + p);
						}
					}
					if (size[0] <= 480) {
						c.save(shots.resolve(size[0] + "_" + corner.name().toLowerCase() + "_" + mode + ".png"), 1);
					}
				}
			}
		}
		assertTrue(problems.isEmpty(), String.join("\n", problems));
	}
}
