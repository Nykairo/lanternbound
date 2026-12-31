package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.data.ItemDef;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Picture;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.scene.ChoiceScene;
import dev.softwarevault.lanternbound.game.scene.ConfirmScene;
import dev.softwarevault.lanternbound.game.scene.CreateScene;
import dev.softwarevault.lanternbound.game.scene.DefeatScene;
import dev.softwarevault.lanternbound.game.scene.DialogScene;
import dev.softwarevault.lanternbound.game.scene.HatScene;
import dev.softwarevault.lanternbound.game.scene.MenuScene;
import dev.softwarevault.lanternbound.game.scene.PauseScene;
import dev.softwarevault.lanternbound.game.scene.RematchScene;
import dev.softwarevault.lanternbound.game.scene.SettingsScene;
import dev.softwarevault.lanternbound.game.scene.ShopScene;
import dev.softwarevault.lanternbound.game.scene.SmithScene;
import dev.softwarevault.lanternbound.game.scene.TitleScene;
import dev.softwarevault.lanternbound.game.scene.TrophyScene;
import dev.softwarevault.lanternbound.game.scene.WorldScene;

/** Everything in the menus can be done with the mouse, and the row that lights up is the one under it. */
class MouseTest {
	/** Remembers where the golden bar behind the chosen row was drawn. */
	private static final class Bars implements Canvas {
		private final int w;
		private final int h;
		final List<int[]> bars = new ArrayList<>();

		Bars(int w, int h) {
			this.w = w;
			this.h = h;
		}

		@Override
		public int width() {
			return w;
		}

		@Override
		public int height() {
			return h;
		}

		@Override
		public boolean seen() {
			return false;
		}

		@Override
		public void sprite(Sprite s, float x, float y, float scale, int argb) {
		}

		@Override
		public void picture(Picture p, float x, float y, int u, int v, int pw, int ph) {
		}

		@Override
		public void rect(float x, float y, float rw, float rh, int argb) {
			if (argb == Ui.CHOSEN) {
				// the ribbon fades out in strips, and this is the first of them
				bars.add(new int[] {Math.round(x), Math.round(y), Math.round(rw * Ui.STRIPS), Math.round(rh)});
			}
		}
	}

	private static final int W = 480;
	private static final int H = 270;

	private static GameBot rich() throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-mouse"), UUID.randomUUID(), "Mouse");
		GameBot bot = new GameBot(p, W, H);
		bot.game.newGame(0, "Mouse", new SaveGame.Look(), false, s -> {
			s.hero.level = 40;
			for (ItemDef d : Items.all()) {
				s.hero.give(d.id(), 3);
			}
			Bosses.all().forEach(b -> s.world.flags.add("boss." + b.id()));
			for (int i = 0; i < 30; i++) {
				s.trophies.add(new SaveGame.Trophy("t" + i, "dragon", "Trophy " + i, "", 1_700_000_000_000L));
			}
		});
		bot.settle();
		bot.core.quests.boardQuests("lanternvale").stream().limit(3).forEach(q -> bot.save().quests.accept(q, bot.core.sky(), bot.game.now()));
		return bot;
	}

	private static List<int[]> bars(GameBot bot) {
		Bars c = new Bars(W, H);
		bot.game.render(c, 1);
		return c.bars;
	}

	private static boolean in(int[] b, float x, float y) {
		return x >= b[0] && x < b[0] + b[2] && y >= b[1] && y < b[1] + b[3];
	}

	@Test
	void theRowUnderTheMouseIsTheOneThatLightsUp() throws Exception {
		GameBot bot = rich();
		Map<String, Supplier<Scene>> scenes = new LinkedHashMap<>();
		for (MenuScene.Tab t : MenuScene.Tab.values()) {
			if (t != MenuScene.Tab.DIARY && t != MenuScene.Tab.SKYBLOCK) {
				scenes.put("menu " + t, () -> new MenuScene(bot.game, bot.world(), t));
			}
		}
		scenes.put("shop", () -> new ShopScene(bot.game, "marigold"));
		scenes.put("smith", () -> new SmithScene(bot.game));
		scenes.put("trophies", () -> new TrophyScene(bot.game, 0));
		scenes.put("hats", () -> new HatScene(bot.game, true));
		scenes.put("rematch", () -> new RematchScene(bot.game, bot.world(), ""));
		scenes.put("settings", () -> new SettingsScene(bot.game));
		scenes.put("pause", () -> new PauseScene(bot.game, bot.world()));
		scenes.put("choice", () -> new ChoiceScene(bot.game, "Pick", List.of("One", "Two", "Three"), i -> {
		}));
		List<String> problems = new ArrayList<>();
		for (Map.Entry<String, Supplier<Scene>> e : scenes.entrySet()) {
			for (boolean end : new boolean[] {false, true}) {
				Scene s = e.getValue().get();
				bot.game.input().mouse(1, 1);
				bot.game.push(s);
				bot.ticks(12);
				if (end) {
					// round to the last row, so a long list is scrolled all the way down
					bot.press(Button.UP);
				}
				scan(bot, e.getKey() + (end ? " (scrolled)" : ""), problems);
				bot.game.pop(s);
				bot.ticks(2);
			}
		}
		if (!problems.isEmpty()) {
			fail(String.join("\n", problems));
		}
	}

	private static void scan(GameBot bot, String what, List<String> problems) {
		List<int[]> now = bars(bot);
		if (now.size() != 1) {
			problems.add(what + ": " + now.size() + " rows are lit");
			return;
		}
		int x = now.get(0)[0] + now.get(0)[2] / 2;
		Map<Integer, int[]> lit = new LinkedHashMap<>();
		Set<Integer> tops = new LinkedHashSet<>();
		int high = now.get(0)[3];
		for (int y = 1; y < H; y += 2) {
			bot.game.input().mouse(x, y);
			bot.tick();
			int[] b = bars(bot).get(0);
			lit.put(y, b);
			tops.add(b[1]);
			// and it stays put while the mouse rests
			bot.tick();
			if (bars(bot).get(0)[1] != b[1]) {
				problems.add(what + ": the list jumps under a mouse resting at " + y);
				return;
			}
		}
		if (tops.size() < 2) {
			problems.add(what + ": the mouse can't move the cursor");
		}
		for (Map.Entry<Integer, int[]> e : lit.entrySet()) {
			for (int top : tops) {
				if (e.getKey() >= top && e.getKey() < top + high && e.getValue()[1] != top) {
					problems.add(what + ": the mouse is at " + e.getKey() + " on the row at " + top + ", but the one at " + e.getValue()[1] + " is lit");
					return;
				}
			}
		}
	}

	/** Clicks the row with the bar at the given place in the window and says what left the bag. */
	private static String sold(GameBot bot, int row, int x) {
		Map<String, Integer> before = new LinkedHashMap<>(bot.save().hero.bag);
		int[] b = bars(bot).get(0);
		bot.game.input().mouse(x, b[1] + 4 + row * 13);
		bot.tick();
		bot.game.input().click();
		bot.tick();
		for (Map.Entry<String, Integer> e : before.entrySet()) {
			if (bot.save().hero.count(e.getKey()) < e.getValue()) {
				return e.getKey();
			}
		}
		return "";
	}

	@Test
	void shopsCanBeRunWithTheMouseAlone() throws Exception {
		GameBot bot = rich();
		ShopScene shop = new ShopScene(bot.game, "marigold");
		bot.game.push(shop);
		bot.ticks(12);
		long glimmers = bot.save().hero.glimmers;
		// over to selling
		int left = (W - 340) / 2;
		int top = (H - 200) / 2;
		bot.game.input().mouse(left + 100, top + 27);
		bot.tick();
		bot.game.input().click();
		bot.tick();
		bot.press(Button.UP);
		int x = left + 60;
		List<ItemDef> list = new ArrayList<>();
		for (ItemDef d : Items.all()) {
			if (d.type() != ItemDef.Type.KEY && d.sellPrice() > 0) {
				list.add(d);
			}
		}
		list.sort(java.util.Comparator.comparing(ItemDef::name));
		// at the end of the list: the last row is lit, and the one three above it is what gets sold
		assertEquals(list.get(list.size() - 4).id(), sold(bot, -3, x), "the row that was clicked");
		assertEquals(glimmers + list.get(list.size() - 4).sellPrice(), bot.save().hero.glimmers);
		// the wheel goes back up without selling anything
		for (int i = 0; i < list.size(); i++) {
			bot.game.input().scroll(-1);
			bot.tick();
		}
		assertEquals(glimmers + list.get(list.size() - 4).sellPrice(), bot.save().hero.glimmers);
		bot.game.input().mouse(1, 1);
		for (int i = 0; i < list.size() && bars(bot).get(0)[1] > top + 40; i++) {
			bot.press(Button.UP);
		}
		ItemDef first = list.get(0);
		int had = bot.save().hero.count(first.id());
		long purse = bot.save().hero.glimmers;
		bot.press(Button.ITEM);
		assertEquals(0, bot.save().hero.count(first.id()), "the whole pile goes at once");
		assertEquals(purse + had * first.sellPrice(), bot.save().hero.glimmers);
	}

	@Test
	void aClickBesideTheButtonsDoesNothing() throws Exception {
		GameBot bot = rich();
		boolean[] yes = {false};
		ConfirmScene c = new ConfirmScene(bot.game, "Really?", "Yes", "No", () -> yes[0] = true);
		bot.game.push(c);
		bot.ticks(5);
		bot.press(Button.LEFT);
		assertEquals(0, c.choice());
		bot.game.input().mouse(5, 5);
		bot.game.input().click();
		bot.ticks(2);
		assertTrue(bot.game.showing(c), "still asking");
		assertFalse(yes[0]);
		bot.press(Button.BACK);
		bot.ticks(2);
		bot.game.toTitle();
		bot.ticks(5);
		bot.game.input().mouse(3, 3);
		bot.game.input().click();
		bot.ticks(3);
		assertTrue(bot.top() instanceof TitleScene, "a click on the sky opens nothing");
	}

	/** One step back in every menu, but nobody dodges themselves out of the title or a lost fight. */
	@Test
	void theRightButtonStepsBack() throws Exception {
		GameBot bot = rich();
		List<Scene> menus = List.of(new ShopScene(bot.game, "marigold"), new SmithScene(bot.game), new HatScene(bot.game, true),
				new PauseScene(bot.game, bot.world()), new SettingsScene(bot.game), new RematchScene(bot.game, bot.world(), ""),
				new MenuScene(bot.game, bot.world(), MenuScene.Tab.BAG), new TrophyScene(bot.game, 0));
		for (Scene menu : menus) {
			bot.game.push(menu);
			bot.ticks(20);
			assertTrue(bot.game.showing(menu), menu.getClass().getSimpleName() + " is open");
			bot.game.rightClick();
			bot.ticks(20);
			assertFalse(bot.game.showing(menu), "the right button closes " + menu.getClass().getSimpleName());
		}
		boolean[] went = {false};
		DefeatScene lost = new DefeatScene(bot.game, "a mirror", "It does what you do.", () -> went[0] = true, () -> went[0] = true);
		bot.game.push(lost);
		bot.ticks(60);
		bot.game.rightClick();
		bot.ticks(20);
		assertTrue(bot.game.showing(lost), "a dodge that comes too late is no answer");
		assertFalse(went[0]);
		lost.close();
		bot.game.toTitle();
		bot.ticks(5);
		bot.game.rightClick();
		bot.ticks(5);
		assertTrue(bot.top() instanceof TitleScene);
		assertEquals(0, ((TestPlatform) bot.core.platform).closeRequests, "and the title stays open too");
	}

	/** Picks a new hero with nothing but clicks (and the name that is suggested). */
	@Test
	void aHeroCanBeMadeWithTheMouse() throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-mouse"), UUID.randomUUID(), "Mouse");
		GameBot bot = new GameBot(p, W, H);
		CreateScene c = new CreateScene(bot.game, 0, false);
		bot.game.push(c);
		bot.ticks(5);
		int left = (W - 260) / 2;
		int top = (H - 150) / 2;
		int[][] clicks = {{left + 40, top + 128}, {left + 40, top + 128}, {left + 110, top + 34 + 2 * 19}, {left + 110, top + 34 + 3 * 19},
				{left + 68, top + 34 + 3 * 19}, {left + 68, top + 34 + 3 * 19}, {left + 40, top + 34 + 4 * 19}};
		for (int[] k : clicks) {
			bot.game.input().mouse(k[0], k[1]);
			bot.game.input().click();
			bot.ticks(3);
		}
		assertTrue(bot.world() != null, "the story began");
		assertFalse(bot.save().hero.name.isBlank());
		assertFalse(bot.save().hero.look.ownSkin);
		SaveGame.Look plain = new SaveGame.Look();
		assertEquals(Math.floorMod(plain.hair + 1, Hero.HAIR.length), bot.save().hero.look.hair, "one on");
		assertEquals(Math.floorMod(plain.cloak - 1, Hero.CLOAK.length), bot.save().hero.look.cloak, "one on and two back");
	}

	/** Someone who hammers a key to get through the talk doesn't answer a question they haven't seen. */
	@Test
	void hurryingThroughTalkPicksNothing() throws Exception {
		GameBot bot = rich();
		WorldScene w = bot.world();
		w.runScript("odile_retire_offer");
		bot.ticks(3);
		int guard = 0;
		while (bot.top() instanceof DialogScene d && d.options().isEmpty() && guard++ < 400) {
			bot.press(Button.CONFIRM);
		}
		assertTrue(bot.top() instanceof DialogScene, "a question is on the screen");
		DialogScene d = (DialogScene) bot.top();
		List<String> asked = d.options();
		assertFalse(asked.isEmpty());
		bot.game.input().mouse(3, 3);
		for (int i = 0; i < 30; i++) {
			bot.game.input().click();
			bot.tick();
		}
		assertEquals(asked, ((DialogScene) bot.top()).options(), "clicks beside the answers pick none");
	}
}
