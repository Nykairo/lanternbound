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
import dev.softwarevault.lanternbound.game.content.Bestiary;
import dev.softwarevault.lanternbound.game.content.Hats;
import dev.softwarevault.lanternbound.game.content.Songs;
import dev.softwarevault.lanternbound.game.content.Statue;
import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.data.ItemDef;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.data.Shops;
import dev.softwarevault.lanternbound.game.entity.Actor;
import dev.softwarevault.lanternbound.game.entity.Boss;
import dev.softwarevault.lanternbound.game.entity.Entity;
import dev.softwarevault.lanternbound.game.entity.Pet;
import dev.softwarevault.lanternbound.game.gfx.LayoutProbe;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.look.SkinPainter;
import dev.softwarevault.lanternbound.game.quest.QuestLog;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.QuestState;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.scene.BoardScene;
import dev.softwarevault.lanternbound.game.scene.ChoiceScene;
import dev.softwarevault.lanternbound.game.scene.ConfirmScene;
import dev.softwarevault.lanternbound.game.scene.DefeatScene;
import dev.softwarevault.lanternbound.game.scene.DialogScene;
import dev.softwarevault.lanternbound.game.scene.EchoRainScene;
import dev.softwarevault.lanternbound.game.scene.HatScene;
import dev.softwarevault.lanternbound.game.scene.LetterScene;
import dev.softwarevault.lanternbound.game.scene.MapScene;
import dev.softwarevault.lanternbound.game.scene.MelodyScene;
import dev.softwarevault.lanternbound.game.scene.MemorialScene;
import dev.softwarevault.lanternbound.game.scene.MenuScene;
import dev.softwarevault.lanternbound.game.scene.PartnerScene;
import dev.softwarevault.lanternbound.game.scene.PatrolMenuScene;
import dev.softwarevault.lanternbound.game.scene.PauseScene;
import dev.softwarevault.lanternbound.game.scene.RematchScene;
import dev.softwarevault.lanternbound.game.scene.ResultsScene;
import dev.softwarevault.lanternbound.game.scene.RetireScene;
import dev.softwarevault.lanternbound.game.scene.SettingsScene;
import dev.softwarevault.lanternbound.game.scene.ShopScene;
import dev.softwarevault.lanternbound.game.scene.SignScene;
import dev.softwarevault.lanternbound.game.scene.SmithScene;
import dev.softwarevault.lanternbound.game.scene.TitleCardScene;
import dev.softwarevault.lanternbound.game.scene.TitleScene;
import dev.softwarevault.lanternbound.game.scene.TrophyScene;
import dev.softwarevault.lanternbound.game.scene.WorldScene;
import dev.softwarevault.lanternbound.game.scene.VisionScene;
import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent;
import dev.softwarevault.lanternbound.game.skyblock.Skill;
import dev.softwarevault.lanternbound.game.skyblock.SkyCalendar;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * Walks through every screen of the game at the window sizes players really have (from
 * 426x240, which 1280x720 and 1920x1080 windows map to, up to 800x600 for small windows)
 * and fails on any text that sits on other text, runs off the screen or hangs out of its
 * box. Every stop is also saved as a picture in build/ui-tour for a look by eye.
 */
class UiTourTest {
	static final int[][] SIZES = System.getenv("LB_ONE_SIZE") != null ? new int[][] {{Integer.parseInt(System.getenv("LB_ONE_SIZE").split("x")[0]), Integer.parseInt(System.getenv("LB_ONE_SIZE").split("x")[1])}} : new int[][] {{426, 240}, {480, 253}, {480, 270}, {512, 288}, {640, 360}, {800, 600}};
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
			snap(name, true);
		}

		void snap(String name, boolean keep) {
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
			if (keep) {
				c.save(SHOTS.resolve(w + "x" + h).resolve(name + ".png"), 1);
			}
		}

		void go(String region, float tx, float ty, int facing) {
			bot.world().travel(region, "start");
			bot.ticks(5);
			bot.settle();
			if (tx >= 0) {
				bot.place(tx * 16 + 8, ty * 16 + 12, facing);
			}
			bot.ticks(20);
		}

		/** Steps through a list with DOWN, checking every row and keeping a picture of the last. */
		void scroll(String name, int rows) {
			for (int i = 0; i < rows; i++) {
				bot.press(Button.DOWN);
				bot.ticks(2);
				snap(name, i == rows - 1);
			}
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
		/** Both pages of the SkyBlock tab. */
		void sky(String name) {
			MenuScene menu = new MenuScene(bot.game, bot.world(), MenuScene.Tab.SKYBLOCK);
			bot.game.push(menu);
			bot.ticks(20);
			snap(name);
			bot.press(Button.DOWN);
			bot.ticks(4);
			snap(name + "-2");
			bot.game.pop(menu);
			bot.ticks(2);
		}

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
			sky("45-menu-skyblock-nobody");
			for (SkyProfile who : List.of(Skies.beginner(), Skies.early(), Skies.middle(), Skies.everything())) {
				Skies.teach(g.core, who);
				sky("45-menu-skyblock-" + who.standing().label.toLowerCase());
			}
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

		/** Hearth House and its shelf, the hats, the bell, the two books, the party, and large letters. */
		/** Every thing there is, everywhere the game explains one: hero page, lists to choose from, bag, shops, forge. */
		void gear(Game g, SaveGame save) {
			Map<String, Integer> bag = new LinkedHashMap<>(save.hero.bag);
			for (ItemDef d : Items.all()) {
				save.hero.give(d.id(), 1);
			}
			int level = save.hero.level;
			save.hero.level = 40;
			bot.world().level().hero.refresh();
			MenuScene hero = new MenuScene(g, bot.world(), MenuScene.Tab.HERO);
			g.push(hero);
			bot.ticks(12);
			scroll("80-hero-skill", 8);
			bot.press(Button.DOWN);
			// the panels only shrink when the window does, so the big windows need no more than a look
			boolean all = w <= 480;
			ItemDef.Type[] slots = {ItemDef.Type.WEAPON, ItemDef.Type.ARMOR, ItemDef.Type.CHARM, ItemDef.Type.CHARM, ItemDef.Type.CONSUMABLE};
			for (int slot = 0; slot < slots.length; slot++) {
				ItemDef.Type type = slots[slot];
				bot.press(Button.CONFIRM);
				bot.ticks(6);
				scroll("81-choose-" + slot, all && slot != 3 ? (int) Items.all().stream().filter(d -> d.type() == type).count() : 2);
				bot.press(Button.BACK);
				bot.ticks(4);
				bot.press(Button.DOWN);
			}
			g.pop(hero);
			bot.ticks(2);
			MenuScene bags = new MenuScene(g, bot.world(), MenuScene.Tab.BAG);
			g.push(bags);
			bot.ticks(12);
			scroll("82-bag-all", all ? Items.all().size() : 3);
			g.pop(bags);
			for (Shops.Shop shop : Shops.all()) {
				ShopScene s = new ShopScene(g, shop.id());
				g.push(s);
				bot.ticks(8);
				scroll("83-shop-" + shop.id(), all ? shop.stock().size() : 1);
				g.pop(s);
			}
			SmithScene smith = new SmithScene(g);
			g.push(smith);
			bot.ticks(8);
			scroll("84-smith", all ? (int) java.util.stream.StreamSupport.stream(Items.recipes().spliterator(), false).count() : 2);
			g.pop(smith);
			save.hero.level = level;
			save.hero.bag.clear();
			save.hero.bag.putAll(bag);
			bot.world().level().hero.refresh();
			bot.ticks(2);
		}

		void keepsakes(Game g, SaveGame save) {
			TestPlatform p = (TestPlatform) g.core.platform;
			long day = 86_400_000L;
			int up = Actor.UP;
			for (SbEvent e : List.of(new SbEvent.RareDrop(Island.HUB, 4, "INSANE DROP! (Enchanted Book (Ultimate Soul Eater V)) (+300% \u272F Magic Find)"),
					new SbEvent.DragonKill(Island.END, "PROTECTOR"), new SbEvent.KuudraKill(Island.KUUDRA, 5),
					new SbEvent.DungeonScore(Island.DUNGEON, "M7", 317, "S+"), new SbEvent.SlayerKill(Island.HUB, "Voidgloom Seraph", 5),
					new SbEvent.SeaCreature(Island.CRIMSON_ISLE, "Lord Jawbus", SbEvent.Rarity.MYTHIC),
					new SbEvent.TrophyFish(Island.CRIMSON_ISLE, "Obfuscated 3", "DIAMOND"), new SbEvent.SkillLevelUp(Island.GARDEN, Skill.FORAGING, 60),
					new SbEvent.Death(Island.HUB, "were killed by Zombie Villager."), new SbEvent.Death(Island.DUNGEON, "fell into the void."),
					new SbEvent.PetOut(Island.HUB, "Golden Dragon"))) {
				bot.core.inject(e);
				p.advance(day / 4);
			}
			for (int i = 0; i < 20; i++) {
				save.trophies.add(new SaveGame.Trophy("t" + i, "Trophy number " + i, new String[] {"cup_gold", "egg", "gem", "fish"}[i % 4], "Hub", p.clock));
			}
			bot.settle();
			save.world.lucky.clear();
			go("home", -1, -1, up);
			snap("54-home");
			wholeMap("home");
			bot.place(6 * 16 + 8, 7 * 16 + 4, up);
			bot.ticks(30);
			snap("55-home-shelf");
			TrophyScene ledger = new TrophyScene(g, 0);
			g.push(ledger);
			bot.ticks(20);
			snap("56-trophies");
			scroll("56-trophies-end", save.trophies.size() - 1);
			g.pop(ledger);
			go("ossuary", 18, 7, up);
			snap("57-graves");
			bot.core.inject(new SbEvent.Coins(Island.HUB, 1_200_000_000L));
			go("lanternvale", 33, 14, up);
			bot.ticks(20);
			snap("58-statue");
			for (int i = 1; i <= 4; i++) {
				show(new SignScene(g, Statue.plaque(i, save.hero.name)), "58-statue-plaque-" + i, 10);
			}

			// hats, with a festival one on the stall
			save.hero.glimmers = 123_456;
			HatScene stall = new HatScene(g, true);
			g.push(stall);
			bot.ticks(20);
			snap("59-hats");
			scroll("59-hats-end", Hats.onSale(save, g.now(), java.time.ZoneId.systemDefault()).size() - 1);
			bot.press(Button.CONFIRM);
			bot.ticks(20);
			snap("59-hats-bought");
			g.pop(stall);
			show(new HatScene(g, false), "60-hats-mine", 20);

			// everybody beaten at least once, some with a time
			int n = 0;
			for (BossDef b : Bosses.all()) {
				save.world.flags.add("boss." + b.id());
				if (n++ % 2 == 0) {
					save.stats.counters.put("best." + b.id(), 40_000L + n * 9_700);
				}
			}
			save.world.flags.add("bell.known");
			RematchScene bell = new RematchScene(g, bot.world(), "");
			g.push(bell);
			bot.ticks(20);
			snap("61-rematch");
			scroll("61-rematch-end", Bosses.all().size() - 1);
			g.pop(bell);
			g.settings().autoCombat = true;
			bot.world().startArena(BossArena.rematch("drowned_bell"));
			waitFor(() -> bot.world().inArena(), 600);
			bot.ticks(360);
			snap("62-rematch-fight");
			for (Entity e : bot.level().entities) {
				if (e instanceof Boss b) {
					b.hp = Math.min(b.hp, 1); // the clock is what we came to see, not the fight
				}
			}
			waitFor(() -> {
				bot.level().hero.hp = bot.level().hero.maxHp;
				return bot.top() instanceof ResultsScene;
			}, 60 * 60);
			bot.ticks(120);
			snap("63-rematch-result");
			while (bot.top() != bot.world()) {
				bot.press(Button.BACK);
				bot.press(Button.CONFIRM);
				if (bot.top() instanceof RematchScene r) {
					g.pop(r);
				}
				bot.ticks(5);
			}
			g.settings().autoCombat = false;

			// the two books, every page of them
			n = 0;
			for (Bestiary.Page page : Bestiary.pages()) {
				for (String foe : page.foes()) {
					if (n % 3 != 2) {
						save.stats.counters.put("kills." + foe, n % 2 == 0 ? 1L : 123_456L);
					}
				}
				n++;
			}
			MenuScene beasts = new MenuScene(g, bot.world(), MenuScene.Tab.BEASTS);
			g.push(beasts);
			bot.ticks(20);
			snap("64-bestiary");
			scroll("64-bestiary-end", Bestiary.pages().size() - 1);
			g.pop(beasts);
			bot.ticks(20);
			for (Songs.Song song : Songs.all()) {
				g.core.heard(song.track());
			}
			MenuScene songs = new MenuScene(g, bot.world(), MenuScene.Tab.SONGS);
			g.push(songs);
			bot.ticks(5);
			bot.press(Button.CONFIRM);
			bot.ticks(20);
			snap("65-songbook");
			scroll("65-songbook-end", Songs.all().size() - 1);
			g.pop(songs);
			bot.world().playSong(null);

			// a card in the post, the pet asking for a pat, and the birthday
			go("hearthstead", 27, 15, Actor.RIGHT);
			bot.world().cardNote = "Postcard saved to your screenshots folder";
			bot.world().cardTime = 3;
			bot.ticks(20);
			snap("66-postcard-note");
			Pet pet = bot.world().pet();
			if (pet != null) {
				bot.place(pet.x + 14, pet.y, Actor.LEFT);
				bot.ticks(3);
				snap("67-pet");
			}
			long now = p.clock;
			p.clock = java.time.Instant.ofEpochMilli(save.created).atZone(java.time.ZoneId.systemDefault()).plusYears(3).withHour(15).toInstant().toEpochMilli();
			go("hearthstead", 18, 21.6f, up);
			bot.ticks(200);
			snap("68-birthday");
			bot.press(Button.INTERACT);
			bot.ticks(30);
			snap("69-birthday-present");
			bot.settle();
			p.clock = now;

			// large letters, on the busiest places
			g.settings().bigText = true;
			g.settings().calm = true;
			show(new SettingsScene(g), "70-settings-large", 10);
			go("lanternvale", 24, 20, up);
			save.world.flags.remove("met.toque");
			bot.world().runScript("talk_toque");
			bot.ticks(400);
			snap("71-large-talk");
			for (int i = 0; i < 20 && bot.top() instanceof DialogScene d && d.options().isEmpty(); i++) {
				bot.press(Button.CONFIRM);
				bot.ticks(3);
			}
			snap("72-large-choices");
			bot.settle();
			show(new SignScene(g, Statue.plaque(4, save.hero.name)), "73-large-sign", 10);
			show(new VisionScene(g, "journal"), "74-large-vision", 200);
			g.settings().bigText = false;
			g.settings().calm = false;
		}

		/** The long side stories: their page and their books, the letters, the tune, a race, the last ghost and the sixteenth isle. */
		void tales(Game g, SaveGame save) {
			Set<String> flags = new TreeSet<>(save.world.flags);
			List<QuestState> quests = new ArrayList<>(save.quests.active);
			int chapter = save.world.chapter;
			int level = save.hero.level;
			save.quests.active.clear();
			for (String f : List.of("ch2.done", "ch3.done", "ch5.done", "ch7.done", "ending", "done.t_goose_1", "done.t_goose_2", "goose.caught", "goose.burlap",
					"done.t_ama_1", "done.t_wick_1", "done.t_wick_2", "done.t_wick_3")) {
				save.world.flags.add(f);
			}
			save.world.chapter = 24;
			save.quests.accept(g.core.quests.get("t_goose_3"), Skies.of(Skies.middle()), g.now());
			go("lanternvale", 24, 20, Actor.UP);
			MenuScene menu = new MenuScene(g, bot.world(), MenuScene.Tab.TALES);
			g.push(menu);
			bot.ticks(20);
			snap("90-tales");
			scroll("90-tales-end", 14);
			for (int i = 0; i < 14; i++) {
				bot.press(Button.UP);
			}
			bot.press(Button.CONFIRM);
			bot.ticks(20);
			snap("91-tales-book");
			for (int i = 0; i < 6; i++) {
				bot.press(Button.LEFT);
				bot.ticks(20);
				snap("91-tales-book-back");
			}
			bot.press(Button.BACK);
			bot.ticks(2);
			g.pop(menu);
			show(new MapScene(g, bot.world()), "92-map-somebody-waits", 30);
			for (String letter : List.of("ama1", "anvil", "tamsin", "vigil")) {
				show(new LetterScene(g, letter), "93-letter-" + letter, 240);
			}
			MelodyScene tune = new MelodyScene(g, () -> {
			});
			g.push(tune);
			bot.ticks(420);
			snap("94-tune");
			g.pop(tune);
			bot.ticks(2);
			bot.world().race("goose_race");
			bot.ticks(40);
			snap("95-race");
			save.quests.active.clear();
			save.world.flags.add("done.t_goose_3");
			go("hearthstead", -1, -1, Actor.UP);

			// somebody who can be seen through comes along on a patrol
			save.quests.accept(g.core.quests.get("t_brass_2"), Skies.of(Skies.middle()), g.now());
			save.world.flags.add("brass.marigold");
			save.hero.level = 46;
			go("mirefen", -1, -1, Actor.UP);
			g.settings().autoCombat = true;
			bot.world().startArena(new PatrolArena("mirefen", 0));
			waitFor(() -> bot.world().inArena(), 600);
			for (int i = 0; i < 500; i++) {
				bot.level().hero.hp = bot.level().hero.maxHp;
				bot.tick();
			}
			snap("96-last-round");
			waitFor(() -> {
				if (bot.world().inArena()) {
					bot.level().hero.hp = bot.level().hero.maxHp;
				}
				return bot.top() instanceof ResultsScene;
			}, 60 * 240);
			bot.settle();
			save.quests.active.clear();

			// Wickby: asleep, half awake, and with its light on
			save.world.flags.addAll(List.of("done.t_wick_7", "wick.named", "wick.arrived"));
			go("wickby", 22, 21, Actor.UP);
			snap("97-wickby-grey");
			save.world.flags.addAll(List.of("wick.barnaby", "wick.hettie", "wick.ambrose"));
			go("hearthstead", -1, -1, Actor.UP);
			go("wickby", 22, 21, Actor.UP);
			snap("97-wickby-waking");
			save.world.flags.addAll(List.of("wick.lottie", "wick.thimble", "wick.dunstan", "done.t_wick_8", "done.t_wick_9"));
			bot.world().startArena(new BossArena("last_grey", ""));
			waitFor(() -> bot.world().inArena(), 600);
			Set<String> seen = new TreeSet<>();
			for (int i = 0; i < 60 * 45; i++) {
				bot.level().hero.hp = bot.level().hero.maxHp;
				bot.tick();
				if (bot.level() != null && i % 90 == 0) {
					snap("98-last-grey", i == 60 * 9);
				}
				for (Entity e : bot.level().entities) {
					if (e instanceof Boss b && seen.add("stage " + b.hp * 3 / Math.max(1, b.maxHp))) {
						snap("98-last-grey-" + seen.size());
					}
				}
				if (i % 600 == 599) {
					for (Entity e : bot.level().entities) {
						if (e instanceof Boss b) {
							b.hp = Math.max(1, b.hp - b.maxHp / 4);
						}
					}
				}
			}
			g.settings().autoCombat = false;
			for (Entity e : bot.level().entities) {
				if (e instanceof Boss b) {
					b.hp = Math.min(b.hp, 1);
				}
			}
			g.settings().autoCombat = true;
			bot.settle();
			g.settings().autoCombat = false;
			save.world.flags.addAll(List.of("done.t_wick_10", "wick.lit", "wick.home", "wick.over"));
			go("hearthstead", -1, -1, Actor.UP);
			go("wickby", 22, 21, Actor.UP);
			snap("97-wickby-lit");
			wholeMap("wickby-lit");

			save.world.flags.clear();
			save.world.flags.addAll(flags);
			save.quests.active.clear();
			save.quests.active.addAll(quests);
			save.world.chapter = chapter;
			save.hero.level = level;
			go("hearthstead", -1, -1, Actor.UP);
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
				if (!r.foes().isEmpty()) {
					PatrolMenuScene patrols = new PatrolMenuScene(g, bot.world());
					g.push(patrols);
					bot.ticks(10);
					snap("15-patrol-menu-" + r.id());
					scroll("15-patrol-menu-" + r.id() + "-hard", 2);
					g.pop(patrols);
					bot.ticks(2);
				}
			}
			show(new MapScene(g, bot.world()), "41-map-all", 30);
			isles(g, save);
			keepsakes(g, save);
			gear(g, save);
			tales(g, save);

			// notices with several parts, choices and material rewards, then the quest log
			pin("lanternvale", "lv_market", "lv_wizard", "lv_longnight", "lv_graveshift");
			show(new BoardScene(g, bot.world(), "lanternvale"), "42-board-errands", 30);
			pin("stillcourt", "sc_shine", "sc_steady", "sc_lanterns", "sc_small");
			show(new BoardScene(g, bot.world(), "stillcourt"), "43-board-endgame", 30);
			for (String id : List.of("lv_market", "sc_steady", "sc_shine")) {
				save.quests.accept(g.core.quests.get(id), dev.softwarevault.lanternbound.game.quest.Sky.unknown(), g.now());
			}
			MenuScene log = new MenuScene(g, bot.world(), MenuScene.Tab.QUESTS);
			g.push(log);
			bot.ticks(10);
			for (int i = 0; i < 9 && !log.selectedQuest().equals("sc_shine"); i++) {
				bot.press(Button.DOWN);
			}
			bot.ticks(5);
			snap("44-log-several-goals");
			// every quest there is, for somebody at the very top and for somebody on their first day
			for (SkyProfile who : List.of(Skies.everything(), Skies.middle(), Skies.beginner())) {
				if (w == 512 || w == 640) {
					break; // the panel is the same size in every window but the smallest
				}
				List<QuestDef> all = new ArrayList<>(g.core.quests.all());
				List<QuestState> before = new ArrayList<>(save.quests.active);
				for (int from = 0; from < all.size(); from += 12) {
					save.quests.active.clear();
					for (QuestDef d : all.subList(from, Math.min(all.size(), from + 12))) {
						save.quests.accept(d, Skies.of(who), g.now());
					}
					for (int i = 0; i < 12; i++) {
						bot.press(Button.DOWN);
						bot.ticks(1);
						snap("44-log-" + who.standing().label.toLowerCase(), from == 60 && i == 6);
					}
				}
				save.quests.active.clear();
				save.quests.active.addAll(before);
			}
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
			show(new DefeatScene(g, "Brother Sexton", dev.softwarevault.lanternbound.game.content.Lessons.about(dev.softwarevault.lanternbound.game.data.BossDef.Move.Kind.TOLL), () -> {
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
