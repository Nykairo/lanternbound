package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.quest.Goal;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.QuestState;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.scene.BoardScene;
import dev.softwarevault.lanternbound.game.scene.ChoiceScene;
import dev.softwarevault.lanternbound.game.scene.ConfirmScene;
import dev.softwarevault.lanternbound.game.scene.MenuScene;
import dev.softwarevault.lanternbound.game.scene.SettingsScene;
import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Slayer;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Stat;
import dev.softwarevault.lanternbound.game.skyblock.Skill;
import dev.softwarevault.lanternbound.game.skyblock.SkyblockTracker.MenuItem;

/** From what SkyBlock shows to what the quests ask for: the whole way through the running game. */
class KnownPlayerTest {
	private static GameBot story() throws Exception {
		return story(Files.createTempDirectory("lb-known"), UUID.randomUUID());
	}

	private static GameBot story(Path dir, UUID who) throws Exception {
		GameBot bot = new GameBot(new TestPlatform(dir, who, "Skyfolk"));
		bot.game.newGame(0, "Wren", new SaveGame.Look(), false, s -> s.quests.active.clear());
		bot.settle();
		bot.save().quests.active.clear();
		bot.save().pending.clear();
		news(bot);
		return bot;
	}

	/** Everything the game had to say since the last time somebody asked. */
	private static List<String> news(GameBot bot) {
		List<String> out = new ArrayList<>();
		for (Core.Notice n = bot.core.pollNotice(); n != null; n = bot.core.pollNotice()) {
			out.add(n.title() + ": " + n.detail());
			assertNotNull(bot.game.atlas().find(n.icon()), "no picture for " + n.icon());
		}
		return out;
	}

	private static void later(GameBot bot, int seconds) {
		for (int i = 0; i < seconds; i++) {
			bot.platform.clock += 1000;
			bot.core.clientTick();
		}
	}

	private static void join(GameBot bot, String profile, String... tab) {
		bot.core.tracker.onScoreboard("\u00a7e\u00a7lSKYBLOCK", List.of("\u00a77  \u00a7bVillage"), bot.platform.clock);
		List<String> lines = new ArrayList<>(List.of("\u00a7b\u00a7lArea: \u00a77Hub", " Profile: " + profile));
		lines.addAll(List.of(tab));
		bot.core.tracker.onTabList(lines);
	}

	/** The skills menu as SkyBlock shows it, with every skill at one level except the ones named as "Enchanting LX!" (at the top) or "Mining XX". */
	private static void openSkills(GameBot bot, String all, String... others) {
		List<MenuItem> items = new ArrayList<>();
		items.add(new MenuItem("\u00a7f ", List.of()));
		for (Skill s : Skill.MAIN) {
			String level = " " + all;
			boolean top = false;
			for (String o : others) {
				if (o.startsWith(s.label)) {
					top = o.endsWith("!");
					level = o.substring(s.label.length()).replace("!", "");
				}
			}
			items.add(new MenuItem("\u00a7a" + s.label + level, top ? List.of("\u00a77Some words about it.", "", "\u00a78\u00a7oMax Skill level reached!")
					: List.of("\u00a77Some words about it.", "", "\u00a77Progress to the next level: \u00a7e12%")));
		}
		bot.core.tracker.onMenu("Your Skills", items);
	}

	private static QuestState take(GameBot bot, String id) {
		return bot.save().quests.accept(bot.core.quests.get(id), bot.core.sky(), bot.platform.clock);
	}

	private static String jobs(GameBot bot, QuestState q) {
		QuestDef def = bot.core.quests.get(q.id);
		StringBuilder sb = new StringBuilder();
		for (Goal g : q.goals(def)) {
			sb.append(sb.isEmpty() ? "" : "; ").append(g.describe(g.amount));
		}
		return sb.toString();
	}

	@Test
	void theVeryThingSomebodyComplainedAbout() throws Exception {
		GameBot bot = story();
		// taken before the game knew anything: one level of enchanting
		QuestState book = take(bot, "sb_longbook");
		assertTrue(jobs(bot, book).startsWith("Gain 1 Enchanting level"));
		join(bot, "Mango", " SB Level: [241] 33/100 XP");
		later(bot, 4);
		assertTrue(news(bot).get(0).startsWith("Your quests know you now: "));
		assertTrue(jobs(bot, book).startsWith("Gain 1 Enchanting level"), "nobody has said yet that it is at the top");
		openSkills(bot, "XL", "Enchanting LX!");
		later(bot, 4);
		assertEquals("Gain 1 Alchemy level", jobs(bot, book), "enchanting is at the top, so the nearest skill takes its place");
		assertEquals(List.of("A quest was rewritten: The Longest Book asked for something you can't do any more"), news(bot));
		// and no board, tale or festival asks for it again
		for (QuestDef d : bot.core.quests.all()) {
			QuestState q = take(bot, d.id);
			assertFalse(jobs(bot, q).contains("Enchanting level"), d.id + ": " + jobs(bot, q));
		}
	}

	@Test
	void aSkillThatReachesItsLimitOnTheWayTakesItsQuestAlong() throws Exception {
		GameBot bot = story();
		join(bot, "Mango", " SB Level: [130] 33/100 XP");
		openSkills(bot, "XX", "Fishing XLIX");
		later(bot, 3);
		news(bot);
		QuestState angler = take(bot, "mf_angler");
		assertNotEquals("Gain 2 Fishing levels", jobs(bot, angler), "one level is all that's left");
		QuestState day = take(bot, "mf_fisher");
		assertEquals("Earn 10% of your next Fishing level", jobs(bot, day));
		bot.core.tracker.onActionBar("\u00a73+200 Fishing (3,900,000/4,000,000)", bot.platform.clock);
		bot.core.tracker.onActionBar("\u00a73+200 Fishing (3,999,900/4,000,000)", bot.platform.clock + 900);
		assertTrue(day.progress[0] > 0);
		bot.core.tracker.onChat("  \u00a7b\u00a7lSKILL LEVEL UP \u00a73Fishing \u00a78XLIX\u279c\u00a73L", bot.platform.clock + 1000);
		assertEquals(50, bot.core.skillLevel(Skill.FISHING));
		assertTrue(bot.core.skyProfile().maxed(Skill.FISHING));
		later(bot, 3);
		if (!day.done) {
			assertFalse(jobs(bot, day).contains("Fishing level"), jobs(bot, day));
			assertTrue(day.progress[0] > 0, "what was done of it still counts");
		}
	}

	@Test
	void whatSomebodyDoesUpThereOpensDoors() throws Exception {
		GameBot bot = story();
		join(bot, "Mango", " SB Level: [60] 33/100 XP", " Catacombs 12: 41.2%");
		openSkills(bot, "XX");
		SkyProfile me = bot.core.skyProfile();
		assertEquals("Mango", me.name());
		assertEquals(60, me.stat(Stat.SKYBLOCK));
		assertEquals(12, me.stat(Stat.CATACOMBS));
		assertEquals(20, me.skill(Skill.HUNTING));
		bot.core.inject(new SbEvent.SlayerKill(Island.HUB, "Revenant Horror", 4));
		assertEquals(4, me.beaten(Slayer.ZOMBIE));
		bot.core.inject(new SbEvent.DungeonClear(Island.DUNGEON, "F5"));
		assertEquals(5, me.stat(Stat.FLOOR));
		bot.core.tracker.onChat("   \u00a7aZombie Slayer LVL 6 - \u00a7dNext LVL in \u00a75410,250 XP\u00a7d!", bot.platform.clock);
		assertEquals(6, me.slayer(Slayer.ZOMBIE));
		bot.core.tracker.onChat("   \u00a7aWolf Slayer LVL 9 - \u00a7a\u00a7lLVL MAXED OUT!", bot.platform.clock);
		assertEquals(9, me.slayer(Slayer.WOLF));
		bot.core.inject(new SbEvent.IslandEnter(Island.CRIMSON_ISLE));
		assertTrue(me.beenTo("CRIMSON_ISLE"));
	}

	@Test
	void everyProfileIsAnotherPlayerAndAllAreKept() throws Exception {
		Path dir = Files.createTempDirectory("lb-known");
		UUID who = UUID.randomUUID();
		GameBot bot = story(dir, who);
		join(bot, "Mango", " SB Level: [300] 1/100 XP");
		openSkills(bot, "L");
		later(bot, 3);
		QuestState drill = take(bot, "lv_slayer");
		String asked = jobs(bot, drill);
		assertTrue(asked.contains("Tier"), asked);
		// a look at the other profile, somebody's first day
		join(bot, "Kiwi", " SB Level: [1] 1/100 XP");
		openSkills(bot, "I");
		later(bot, 3);
		assertEquals("Newcomer", bot.core.skyProfile().standing().label);
		assertEquals(asked, jobs(bot, drill), "a visit to another profile rewrites nothing");
		assertTrue(jobs(bot, take(bot, "lv_revs")).startsWith("Defeat 10 Revenant Horrors"));
		bot.core.setActive(null);
		later(bot, 90);

		GameBot again = new GameBot(new TestPlatform(dir, who, "Skyfolk"));
		assertEquals("Kiwi", again.core.skyProfile().name(), "the profile played last, while nobody is up there");
		join(again, "Mango");
		assertEquals(300, again.core.skyProfile().stat(Stat.SKYBLOCK));
		assertEquals(50, again.core.skillLevel(Skill.ALCHEMY));
	}

	@Test
	void levelsFromOlderVersionsAreTakenOver() throws Exception {
		Path dir = Files.createTempDirectory("lb-known");
		UUID who = UUID.randomUUID();
		GameBot bot = story(dir, who);
		bot.core.setActive(null);
		Path file;
		try (var all = Files.walk(dir)) {
			file = all.filter(f -> f.getFileName().toString().equals("account.json")).findFirst().orElseThrow();
		}
		Files.writeString(file, "{\"activeSlot\":-1,\"skillLevels\":{\"Mango\":{\"FARMING\":41,\"MINING\":33,\"COMBAT\":38,\"FORAGING\":25}},\"songs\":[]}", StandardCharsets.UTF_8);
		GameBot again = new GameBot(new TestPlatform(dir, who, "Skyfolk"));
		assertEquals(41, again.core.skillLevel(Skill.FARMING));
		assertEquals("Mango", again.core.skyProfile().name());
		assertTrue(again.core.skyProfile().known(), "four skills are enough to go by");
	}

	@Test
	void theSkillsMenuIsAskedForOnceAndOnlyWhenItIsMissing() throws Exception {
		GameBot bot = story();
		join(bot, "Mango", " SB Level: [60] 33/100 XP");
		later(bot, 10);
		assertFalse(news(bot).toString().contains("Open your skills once"));
		later(bot, 30);
		assertTrue(news(bot).toString().contains("Open your skills once: Type /skills"));
		later(bot, 120);
		assertFalse(news(bot).toString().contains("Open your skills once"), "once is enough");
		bot = story();
		join(bot, "Mango", " SB Level: [60] 33/100 XP");
		openSkills(bot, "XX");
		later(bot, 120);
		assertFalse(news(bot).toString().contains("Open your skills once"), "it has been open already");
	}

	@Test
	void aJobCanBeTradedInTheQuestLog() throws Exception {
		GameBot bot = story();
		Skies.teach(bot.core, Skies.middle());
		QuestState souls = take(bot, "lv_souls");
		QuestState story = take(bot, "st_flame");
		assertEquals("Find 5 Fairy Souls", jobs(bot, souls));
		MenuScene menu = new MenuScene(bot.game, bot.world(), MenuScene.Tab.QUESTS);
		bot.game.push(menu);
		bot.ticks(3);
		assertEquals("lv_souls", menu.selectedQuest());
		pick(bot, 2);
		assertTrue(bot.top() == menu, "nothing was done on it yet, so there is nothing to ask");
		String second = jobs(bot, souls);
		assertNotEquals("Find 5 Fairy Souls", second);
		souls.progress[0] = Math.max(1, souls.target[0] / 2);
		pick(bot, 2);
		assertTrue(bot.top() instanceof ConfirmScene, "half of it is done, so better ask");
		bot.press(Button.CONFIRM);
		bot.ticks(3);
		assertEquals(second, jobs(bot, souls), "the way out is picked first");
		pick(bot, 2);
		bot.press(Button.LEFT);
		bot.press(Button.CONFIRM);
		bot.ticks(3);
		assertNotEquals(second, jobs(bot, souls));
		assertEquals(0, souls.progress[0], 1e-9);
		// giving up is still there for notices, and never for the story
		pick(bot, 3);
		assertTrue(bot.top() instanceof ConfirmScene);
		bot.press(Button.LEFT);
		bot.press(Button.CONFIRM);
		bot.ticks(3);
		assertEquals(List.of(story), bot.save().quests.active);
		bot.press(Button.CONFIRM);
		bot.ticks(3);
		assertTrue(bot.top() instanceof ChoiceScene);
		bot.press(Button.UP);
		bot.press(Button.CONFIRM);
		bot.ticks(3);
		assertEquals(List.of(story), bot.save().quests.active, "the last of its choices is another job");
	}

	/** Opens the choices for the quest under the cursor and takes one of them. */
	private static void pick(GameBot bot, int choice) {
		bot.press(Button.CONFIRM);
		bot.ticks(3);
		assertTrue(bot.top() instanceof ChoiceScene);
		for (int i = 0; i < choice; i++) {
			bot.press(Button.DOWN);
		}
		bot.press(Button.CONFIRM);
		bot.ticks(3);
	}

	@Test
	void boardsHangWhatSuitsWhoeverReadsThem() throws Exception {
		GameBot bot = story();
		Skies.teach(bot.core, Skies.everything());
		for (long day = 0; day < 25; day++) {
			bot.platform.nextDay();
			BoardScene board = new BoardScene(bot.game, bot.world(), "storybook");
			bot.game.push(board);
			bot.ticks(3);
			for (String id : List.copyOf(bot.save().quests.boards.get("storybook").offers)) {
				QuestState q = take(bot, id);
				assertFalse(jobs(bot, q).matches(".*Gain \\d+ [A-Z].*level.*"), id + ": " + jobs(bot, q));
				bot.save().quests.active.remove(q);
			}
			bot.game.pop(board);
			bot.ticks(2);
		}
	}

	@Test
	void theChallengeCanBeTurnedUpAndDown() throws Exception {
		GameBot bot = story();
		Skies.teach(bot.core, Skies.middle());
		assertEquals(0, bot.game.settings().challenge);
		String usual = jobs(bot, take(bot, "os_f6"));
		SettingsScene settings = new SettingsScene(bot.game);
		bot.game.push(settings);
		bot.ticks(3);
		bot.press(Button.DOWN);
		bot.press(Button.DOWN);
		bot.press(Button.RIGHT);
		assertEquals(1, bot.game.settings().challenge);
		String bold = jobs(bot, take(bot, "os_f6"));
		assertNotEquals(usual, bold);
		bot.press(Button.RIGHT);
		assertEquals(-1, bot.game.settings().challenge);
		String gentle = jobs(bot, take(bot, "os_f6"));
		assertNotEquals(usual, gentle);
		assertTrue(usual.startsWith("Clear 5 dungeon runs") && bold.startsWith("Clear 5 dungeon runs") && gentle.startsWith("Clear 5 dungeon runs"), "as many of them as ever");
		bot.press(Button.BACK);
		bot.ticks(3);
		assertEquals(-1, Settings.load(bot.platform.dataDir()).challenge);
	}
}
