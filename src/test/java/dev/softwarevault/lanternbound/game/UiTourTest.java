package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.arena.BossArena;
import dev.softwarevault.lanternbound.game.arena.PatrolArena;
import dev.softwarevault.lanternbound.game.data.ItemDef;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.gfx.LayoutProbe;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.look.SkinPainter;
import dev.softwarevault.lanternbound.game.quest.QuestLog;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.scene.BoardScene;
import dev.softwarevault.lanternbound.game.scene.ChoiceScene;
import dev.softwarevault.lanternbound.game.scene.ConfirmScene;
import dev.softwarevault.lanternbound.game.scene.DefeatScene;
import dev.softwarevault.lanternbound.game.scene.EchoRainScene;
import dev.softwarevault.lanternbound.game.scene.MapScene;
import dev.softwarevault.lanternbound.game.scene.MemorialScene;
import dev.softwarevault.lanternbound.game.scene.MenuScene;
import dev.softwarevault.lanternbound.game.scene.PartnerScene;
import dev.softwarevault.lanternbound.game.scene.PatrolMenuScene;
import dev.softwarevault.lanternbound.game.scene.PauseScene;
import dev.softwarevault.lanternbound.game.scene.ResultsScene;
import dev.softwarevault.lanternbound.game.scene.RetireScene;
import dev.softwarevault.lanternbound.game.scene.SettingsScene;
import dev.softwarevault.lanternbound.game.scene.ShopScene;
import dev.softwarevault.lanternbound.game.scene.SignScene;
import dev.softwarevault.lanternbound.game.scene.SmithScene;
import dev.softwarevault.lanternbound.game.scene.TitleCardScene;
import dev.softwarevault.lanternbound.game.scene.TitleScene;
import dev.softwarevault.lanternbound.game.scene.WorldScene;
import dev.softwarevault.lanternbound.game.scene.VisionScene;
import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent;
import dev.softwarevault.lanternbound.game.skyblock.Skill;
import dev.softwarevault.lanternbound.game.skyblock.SkyCalendar;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * Walks through every screen of the game at the window sizes players really have (from
 * 426x240, which 1280x720 and 1920x1080 windows map to, up to 800x600 for small windows)
 * and fails on any text that sits on other text, runs off the screen or hangs out of its
 * box. Every stop is also saved as a picture in build/ui-tour for a look by eye.
 */
class UiTourTest {
	static final int[][] SIZES = {{426, 240}, {480, 253}, {480, 270}, {512, 288}, {640, 360}, {800, 600}};
	static final Path SHOTS = Path.of(System.getenv().getOrDefault("LB_UI_SHOTS", "build/ui-tour"));

	@Test
	void everyScreenFitsEveryWindowSize() throws Exception {
		Map<String, Set<String>> found = new LinkedHashMap<>();
		for (int[] size : SIZES) {
			for (String p : new Tour(size[0], size[1]).run()) {
				found.computeIfAbsent(p, k -> new TreeSet<>()).add(size[0] + "x" + size[1]);
			}
		}
		if (!found.isEmpty()) {
			StringBuilder b = new StringBuilder(found.size() + " layout problems:\n");
			found.forEach((p, sizes) -> b.append("  ").append(p).append("  at ").append(sizes).append('\n'));
			fail(b.toString());
		}
	}

	static final class Tour {
		final int w;
		final int h;
		final GameBot bot;
		final LayoutAudit audit = new LayoutAudit();
		final List<String> problems = new ArrayList<>();

		Tour(int w, int h) throws Exception {
			this.w = w;
			this.h = h;
			TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-tour"), UUID.randomUUID(), "Wanderwide");
			// a red-haired player in a teal hoodie, so every screen shows the hero in skin colours
			p.skin = SkinPainter.person(new SkinPainter.Outfit(0xFFB5482A, 0xFFF0C8A0, 0xFF2F6B3A, 0xFF2A8C8C, 0xFF3B3F5C, 0xFF2B2B2B),
					false, true, 1).image();
			bot = new GameBot(p, w, h);
			bot.renderEvery = 1;
		}

		void snap(String name) {
			audit.begin();
			ImageCanvas c = new ImageCanvas(bot.game.atlas(), w, h);
			LayoutProbe.listener = audit;
			try {
				bot.game.frame(0, c);
			} finally {
				LayoutProbe.listener = null;
			}
			String scene = bot.top().getClass().getSimpleName();
			for (String p : audit.problems(w, h)) {
				problems.add(name + " (" + scene + "): " + p);
			}
			c.save(SHOTS.resolve(w + "x" + h).resolve(name + ".png"), 1);
		}

		/** The whole region in one picture, to check by eye that nothing stands somewhere silly. */
		void wholeMap(String id) {
			if (w != 480) {
				return; // once is enough
			}
			Level lv = bot.world().level();
			int mw = lv.map.width * 16;
			int mh = lv.map.height * 16;
			ImageCanvas full = new ImageCanvas(bot.game.atlas(), mw, mh);
			lv.viewW = mw;
			lv.viewH = mh;
			lv.snapCamera();
			lv.render(full, 1);
			full.save(SHOTS.resolve("maps").resolve(id + ".png"), 1);
			lv.viewW = w;
			lv.viewH = h;
			lv.snapCamera();
		}

		/** Pins exactly these notices on a region's board for today. */
		void pin(String region, String... ids) {
			QuestLog.Board b = new QuestLog.Board();
			b.day = bot.game.day();
			b.offers.addAll(List.of(ids));
			b.rolled.addAll(List.of(ids));
			bot.save().quests.boards.put(region, b);
		}

		void waitFor(BooleanSupplier done, int maxTicks) {
			for (int i = 0; i < maxTicks && !done.getAsBoolean(); i++) {
				bot.tick();
			}
		}

		void show(Scene s, String name, int settle) {
			bot.game.push(s);
			bot.ticks(settle);
			snap(name);
			if (bot.game.showing(s)) {
				bot.game.pop(s);
			}
			bot.ticks(2);
		}

		/**
		 * The things that follow the sky: the mayor's stand-in, each festival's dressing, the
		 * diary with a day written in it, golden echoes and their chests, and the secrets tab.
		 */
		/** Hands the game an election whose winner is in office at the platform's current time. */
		void elect(Game g, String name, String key) {
			SkyCalendar.Date d = SkyCalendar.at(((TestPlatform) g.core.platform).clock);
			int elected = d.dayOfYear() >= SkyCalendar.LATE_SPRING * SkyCalendar.MONTH_DAYS + 26 ? d.year() - 1 : d.year() - 2;
			g.core.electionReply("""
					{"success":true,"mayor":{"key":"%s","name":"%s","perks":[{"name":"Extra Event"}],
					 "minister":{"key":"fishing","name":"Marina","perk":{"name":"Fishing Festival"}},"election":{"year":%d}},
					 "current":{"year":%d,"candidates":[{"name":"Paul","votes":9},{"name":"Diana","votes":7},{"name":"Cole","votes":3}]}}
					""".formatted(key, name, elected, elected + 1));
		}

		/**
		 * The things that follow the sky: the mayor's stand-in, each festival's dressing, the
		 * diary with a day written in it, golden echoes and their chests, and the secrets tab.
		 */
		void isles(Game g, SaveGame save) {
			TestPlatform p = (TestPlatform) g.core.platform;
			long start = p.clock;
			elect(g, "Foxy", "events");
			show(new MenuScene(g, bot.world(), MenuScene.Tab.SKYBLOCK), "45-menu-skyblock-mayor", 20);
			for (String[] when : new String[][] {{"autumn", "46-spooky", "Foxy", "events"}, {"zoo", "47-zoo", "Marina", "fishing"},
					{"newyear", "48-new-year", "Jerry", "jerry"}}) {
				int y = SkyCalendar.at(p.clock).year() + 1;
				p.clock = switch (when[0]) {
					case "autumn" -> SkyCalendar.start(y, SkyCalendar.AUTUMN, 20);
					case "zoo" -> SkyCalendar.start(y, SkyCalendar.EARLY_SUMMER, 2);
					default -> SkyCalendar.start(y, SkyCalendar.LATE_WINTER, 30);
				};
				elect(g, when[2], when[3]);
				for (String region : List.of("lanternvale", "hearthstead")) {
					bot.world().travel(region, "start");
					bot.ticks(5);
					bot.settle();
					if (region.equals("lanternvale")) {
						// stand by the podium so the stand-in, the crier and the stalls are all in shot
						bot.place(26 * 16, 13 * 16, dev.softwarevault.lanternbound.game.entity.Actor.UP);
					}
					bot.ticks(40);
					snap(when[1] + "-" + region);
					if (region.equals("lanternvale")) {
						wholeMap("lanternvale-" + when[1]);
					}
				}
			}
			p.clock = start;
			elect(g, "Foxy", "events");
			bot.world().travel("hearthstead", "start");
			bot.ticks(5);
			bot.settle();
			// a day up in the sky, written down by the shadow
			for (int i = 0; i < 40; i++) {
				bot.core.inject(new SbEvent.SkillXp(Island.HUB, Skill.FISHING, 25, 8, 10));
			}
			bot.core.inject(new SbEvent.GoldenGoblin(Island.DWARVEN_MINES));
			bot.core.inject(new SbEvent.SkillLevelUp(Island.HUB, Skill.FISHING, 31));
			bot.core.inject(new SbEvent.SlayerKill(Island.HUB, "Revenant Horror", 3));
			bot.core.inject(new SbEvent.RareDrop(Island.DUNGEON, 3, "CRAZY RARE DROP! (Necron's Handle) (+300% \u272F Magic Find)"));
			waitFor(() -> bot.top() instanceof EchoRainScene, 900);
			bot.ticks(170);
			snap("49-lucky-rain");
			bot.settle();
			bot.ticks(20);
			snap("50-lucky-chests");
			List<WorldScene.Spot> chests = bot.world().luckyChests();
			if (!chests.isEmpty()) {
				WorldScene.Spot c = chests.get(0);
				bot.place(c.x(), c.y() + 12, dev.softwarevault.lanternbound.game.entity.Actor.UP);
				bot.tick();
				bot.press(Button.INTERACT);
				bot.ticks(200);
				snap("51-lucky-open");
				bot.settle();
			}
			show(new MenuScene(g, bot.world(), MenuScene.Tab.DIARY), "52-menu-diary", 20);
			for (int i = 0; i < 7; i++) {
				g.findSecret(dev.softwarevault.lanternbound.game.content.Secrets.all().get(i * 3).id());
			}
			bot.settle();
			show(new MenuScene(g, bot.world(), MenuScene.Tab.SECRETS), "53-menu-secrets", 20);
		}

		List<String> run() {
			Game g = bot.game;
			bot.ticks(30);
			snap("01-title");
			bot.press(Button.CONFIRM);
			bot.tick();
			snap("02-alone-or-coop");
			bot.press(Button.CONFIRM);
			bot.ticks(20);
			snap("03-name");
			bot.type("Wwwwwwwwwwww");
			snap("04-name-long");
			bot.press(Button.CONFIRM);
			bot.ticks(10);
			snap("05-look");
			bot.press(Button.DOWN);
			bot.press(Button.RIGHT);
			bot.ticks(4);
			snap("05-look-chosen");
			bot.press(Button.UP);
			bot.press(Button.RIGHT);
			bot.press(Button.DOWN);
			bot.press(Button.DOWN);
			bot.press(Button.DOWN);
			bot.press(Button.DOWN);
			bot.press(Button.CONFIRM);
			bot.ticks(240);
			snap("06-prologue");
			bot.settle();
			bot.ticks(40);
			snap("07-world");

			SaveGame save = bot.save();
			int n = 0;
			for (ItemDef item : Items.all()) {
				if (n++ % 5 == 0) {
					save.hero.give(item.id(), 3);
				}
			}
			for (MenuScene.Tab tab : MenuScene.Tab.values()) {
				show(new MenuScene(g, bot.world(), tab), "08-menu-" + tab.name().toLowerCase(), 20);
			}
			show(new MapScene(g, bot.world()), "09-map", 30);
			show(new BoardScene(g, bot.world(), "hearthstead"), "10-board", 30);
			show(new ShopScene(g, "gizzle"), "11-shop", 20);
			show(new SmithScene(g), "12-smith", 20);
			show(new SettingsScene(g), "13-settings", 10);
			show(new PauseScene(g, bot.world()), "14-pause", 10);
			show(new ConfirmScene(g, "Leave this fight? Anything you picked up stays with you, the rest is gone.", "Leave", "Stay", () -> {
			}), "16-confirm", 10);
			show(new SignScene(g, "Here rest the lamplighters of the old road. Speak softly; they are listening for the last lantern to come home."),
					"17-sign", 20);
			show(new ChoiceScene(g, "Where to?", List.of("Lanternvale, the town that hums", "Whisperwood", "Stay a while longer"), i -> {
			}), "18-choice", 10);
			show(new TitleCardScene(g, "Chapter Seven", "Two peoples and one last flame"), "19-chapter-card", 60);
			show(new VisionScene(g, "journal"), "20-vision", 90);
			show(new PartnerScene(g, save), "21-partner", 10);

			bot.core.inject(new SbEvent.SkillXp(Island.PRIVATE_ISLAND, Skill.FARMING, 400, 40, 12));
			waitFor(() -> bot.top() instanceof EchoRainScene, 900);
			bot.ticks(150);
			snap("22-echo-rain");
			bot.settle();

			// every region as you arrive, with all of them on the map afterwards
			for (RegionDef r : Regions.all()) {
				save.world.unlocked.add(r.id());
				bot.world().travel(r.id(), "start");
				bot.ticks(5);
				bot.settle();
				bot.ticks(30);
				snap("40-" + r.id());
				wholeMap(r.id());
				if (r.id().equals("lanternvale")) {
					show(new PatrolMenuScene(g, bot.world()), "15-patrol-menu", 10);
				}
			}
			show(new MapScene(g, bot.world()), "41-map-all", 30);
			isles(g, save);

			// notices with several parts, choices and material rewards, then the quest log
			pin("lanternvale", "lv_market", "lv_wizard", "lv_longnight", "lv_graveshift");
			show(new BoardScene(g, bot.world(), "lanternvale"), "42-board-errands", 30);
			pin("stillcourt", "sc_shine", "sc_steady", "sc_lanterns", "sc_small");
			show(new BoardScene(g, bot.world(), "stillcourt"), "43-board-endgame", 30);
			for (String id : List.of("lv_market", "sc_steady", "sc_shine")) {
				save.quests.accept(g.core.quests.get(id), sk -> -1, g.now());
			}
			MenuScene log = new MenuScene(g, bot.world(), MenuScene.Tab.QUESTS);
			g.push(log);
			bot.ticks(10);
			for (int i = 0; i < 9 && !log.selectedQuest().equals("sc_shine"); i++) {
				bot.press(Button.DOWN);
			}
			bot.ticks(5);
			snap("44-log-several-goals");
			g.pop(log);
			bot.ticks(2);

			g.settings().autoCombat = true;
			bot.world().startArena(new PatrolArena("lanternvale", 0));
			waitFor(() -> bot.world().inArena(), 600);
			bot.ticks(150);
			snap("23-patrol");
			waitFor(() -> bot.top() instanceof ResultsScene || bot.top() instanceof DefeatScene, 60 * 240);
			bot.ticks(60);
			snap("24-results");
			while (bot.top() != bot.world() && bot.ticks < 1_000_000) {
				bot.press(Button.CONFIRM);
				bot.ticks(10);
			}
			waitFor(() -> !bot.world().inArena(), 600);
			bot.world().startArena(new BossArena("sexton", ""));
			waitFor(() -> bot.world().inArena(), 600);
			bot.ticks(240);
			snap("25-boss");
			show(new DefeatScene(g, "Brother Sexton", () -> {
			}, () -> {
			}), "26-defeat", 40);
			show(new ResultsScene(g, "Brother Sexton is at rest", "A good fight", 1234, Map.of("honey_bread", 3, "twig_sword", 1), true, () -> {
			}), "27-boss-results", 60);

			RetireScene retire = new RetireScene(g, save, true);
			g.push(retire);
			bot.ticks(240);
			snap("28-retire-early");
			bot.ticks(900);
			snap("29-retire-late");
			g.pop(retire);
			show(new MemorialScene(g, save, () -> {
			}), "30-memorial", 30);

			bot.core.saveActive(true);
			show(new TitleScene(g), "31-title-with-story", 30);
			return problems;
		}
	}
}
