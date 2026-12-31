package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.arena.BossArena;
import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.entity.Boss;
import dev.softwarevault.lanternbound.game.entity.Entity;
import dev.softwarevault.lanternbound.game.entity.Npc;
import dev.softwarevault.lanternbound.game.gfx.LayoutProbe;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.world.Level;

/** What is written over the picture never lies on top of something you want to see, or on top of other words. */
class WordsInTheWayTest {
	private static final int[][] WINDOWS = {{426, 240}, {480, 270}, {640, 360}};

	private static final String LINE = "Shoulders back. Lantern up. Walk as if you own the place.";

	private record Words(String text, float x0, float y0, float x1, float y1, boolean world) {
		boolean touches(float ax, float ay, float bx, float by) {
			return Math.min(x1, bx) - Math.max(x0, ax) > 0.5f && Math.min(y1, by) - Math.max(y0, ay) > 0.5f;
		}
	}

	private static GameBot bot(int w, int h) throws Exception {
		GameBot bot = new GameBot(new TestPlatform(Files.createTempDirectory("lb-words"), UUID.randomUUID(), "Reader"), w, h);
		bot.renderEvery = 1;
		bot.game.newGame(0, "Reader", new SaveGame.Look(), false, s -> s.hero.level = 40);
		bot.settle();
		return bot;
	}

	/** Everything written in one picture, outlines and shadows counted as the words they belong to. */
	private static List<Words> read(GameBot bot) {
		List<Words> out = new ArrayList<>();
		LayoutProbe.listener = new LayoutProbe.Listener() {
			@Override
			public void text(String text, float x, float y, float w, float h, int argb, boolean world, int layer) {
				if ((argb >>> 24) < 0x60 || text.isBlank()) {
					return;
				}
				for (Words o : out) {
					if (o.text.equals(text) && Math.abs(o.x0 - x) <= 2.5f && Math.abs(o.y0 - y) <= 2.5f) {
						return;
					}
				}
				out.add(new Words(text, x, y, x + w, y + h, world));
			}

			@Override
			public void panel(float x, float y, float w, float h, int layer) {
			}

			@Override
			public void cover(float x, float y, float w, float h, int layer) {
			}
		};
		try {
			bot.game.render(bot.canvas, 1);
		} finally {
			LayoutProbe.listener = null;
		}
		return out;
	}

	@Test
	void whatGoesIntoTheBagTogetherLinesUp() throws Exception {
		GameBot bot = bot(480, 270);
		Level level = bot.level();
		float x = level.hero.x;
		float y = level.hero.y;
		// the sword and the cloak at the end of the story are handed over in one go
		level.fx.gain(x, y - 26, "Dawnbringer", 1, 0xFFFFE07A, 1.6f);
		level.fx.gain(x, y - 26, "Dawnmantle", 1, 0xFFFFE07A, 1.6f);
		for (int i = 0; i < 3; i++) {
			level.fx.gain(x + i * 4 - 4, y - 14, "Mire Scale", 1, 0xFFB4D86B, 1);
			bot.tick();
		}
		level.fx.gain(x, y - 14, "glimmers", 1, 0xFFB4D86B, 1);
		level.fx.text(x, y - 30, "Close one! Hit back!", 0xFFB4D86B, 1.4f);
		bot.ticks(14);
		List<Words> over = read(bot).stream().filter(w -> w.world && (w.text.startsWith("+") || w.text.startsWith("Close"))).toList();
		assertEquals(List.of("+1 glimmer", "+3 Mire Scale", "+Dawnbringer", "+Dawnmantle", "Close one! Hit back!"), over.stream().map(Words::text).sorted().toList());
		for (Words a : over) {
			for (Words b : over) {
				assertTrue(a == b || !a.touches(b.x0, b.y0, b.x1, b.y1), a + " lies on " + b);
			}
		}
	}

	/** A quick row of blows, all on one spot, and somebody has something to say about it. */
	@Test
	void everyNumberOfAQuickRowCanBeRead() throws Exception {
		GameBot bot = bot(480, 270);
		Level level = bot.level();
		float x = level.hero.x;
		float y = level.hero.y;
		for (int round = 0; round < 40; round++) {
			for (int i = 0; i < 5; i++) {
				level.fx.damageNumber(x, y - 20, 100 + round * 20 + i, (round + i) % 4 == 0, i == 3);
				bot.ticks(5);
			}
			level.fx.text(x, y - 24, "Shhh...", 0xFFFFFFFF, 1.2f);
			bot.ticks(8);
			List<Words> over = read(bot).stream().filter(w -> w.world && (w.text.startsWith("Shhh") || w.text.matches("[0-9]+!?"))).toList();
			assertTrue(over.size() >= 5, "they are all there: " + over);
			for (Words a : over) {
				for (Words b : over) {
					assertTrue(a == b || !a.touches(b.x0 + 1, b.y0 + 1, b.x1 - 1, b.y1 - 1), a + " lies on " + b);
				}
			}
			bot.ticks(90);
		}
	}

	@Test
	void theNameOfAGreatFoeHidesNeitherOfYou() throws Exception {
		for (int[] size : WINDOWS) {
			GameBot bot = bot(size[0], size[1]);
			for (BossDef d : Bosses.all()) {
				bot.world().startArena(new BossArena(d.id(), ""));
				for (int i = 0; i < 300 && !(bot.world().arena() instanceof BossArena); i++) {
					bot.tick();
				}
				bot.ticks(75);
				Level level = bot.level();
				Boss boss = (Boss) level.entities.stream().filter(e -> e instanceof Boss).findFirst().orElseThrow();
				assertFalse(boss.awake(), d.id() + " gives you a moment to look");
				List<Words> all = read(bot);
				Words name = all.stream().filter(w -> !w.world && w.text.equals(d.name())).findFirst().orElse(null);
				Words title = all.stream().filter(w -> !w.world && w.text.equals(d.title())).findFirst().orElse(null);
				assertNotNull(name, d.id() + " has a name in " + size[0]);
				assertNotNull(title, d.id() + " has a title in " + size[0]);
				Sprite s = bot.game.atlas().find("boss." + d.id() + ".idle0");
				float bx = level.screenX(boss.x, 1);
				float by = level.screenY(boss.y, 1);
				float[] foe = s == null ? new float[] {bx - 12, by - 40, bx + 12, by} : new float[] {bx - s.ox(), by - s.oy(), bx - s.ox() + s.w(), by - s.oy() + s.h()};
				float hx = level.screenX(level.hero.x, 1);
				float hy = level.screenY(level.hero.y, 1);
				for (Words w : List.of(name, title)) {
					assertFalse(w.touches(foe[0], foe[1], foe[2], foe[3]), w + " lies on " + d.name() + " in " + size[0]);
					assertFalse(w.touches(hx - 7, hy - 24, hx + 7, hy), w + " lies on the hero before " + d.name() + " in " + size[0]);
					assertTrue(w.x0 >= 2 && w.x1 <= size[0] - 2, w + " runs out of the picture");
				}
				bot.world().leaveArena();
				bot.settle();
			}
		}
	}

	@Test
	void nobodyTalksUnderThePlatesInTheCorners() throws Exception {
		for (int[] size : WINDOWS) {
			GameBot bot = bot(size[0], size[1]);
			bot.save().quests.active.clear();
			bot.core.quests.boardQuests("lanternvale").stream().limit(3).forEach(q -> bot.save().quests.accept(q, bot.core.sky(), bot.game.now()));
			bot.ticks(200);
			Level level = bot.level();
			Npc who = level.entities.stream().filter(e -> e instanceof Npc n && !n.hidden).map(e -> (Npc) e).findFirst().orElseThrow();
			bot.game.render(bot.canvas, 1);
			assertNotNull(level.plate(1), "the hero's plate and the list of quests");
			for (int x = 12; x < size[0]; x += 24) {
				for (int y = 34; y < size[1] - 30; y += 16) {
					who.say(LINE);
					for (int i = 0; i < 16; i++) {
						who.x = who.prevX = level.camera.x + x;
						who.y = who.prevY = level.camera.y + y;
						bot.game.render(bot.canvas, 1);
						who.tick(level, Game.TICK);
					}
					who.x = who.prevX = level.camera.x + x;
					who.y = who.prevY = level.camera.y + y;
					List<Words> said = read(bot).stream().filter(w -> w.world && w.text.length() > 5 && LINE.contains(w.text.strip())).toList();
					assertTrue(said.size() >= 2, "the bubble is up at " + x + ", " + y);
					for (Words w : said) {
						assertTrue(w.x0 >= 0 && w.y0 >= 0 && w.x1 <= size[0] && w.y1 <= size[1], w + " leaves the picture");
						for (int i = 0; level.plate(i) != null; i++) {
							float[] p = level.plate(i);
							assertFalse(w.touches(p[0], p[1], p[0] + p[2], p[1] + p[3]), w + " is under plate " + i + " in " + size[0] + ", said at " + x + ", " + y);
						}
					}
				}
			}
		}
	}

	/** Some paths begin at the top edge of an isle, right where its name comes up. */
	@Test
	void theNameOfAPlaceDoesntHideWhoeverHasJustArrived() throws Exception {
		for (int[] size : WINDOWS) {
			GameBot bot = bot(size[0], size[1]);
			PlaythroughTest.afterTheMorning(bot);
			for (var region : dev.softwarevault.lanternbound.game.data.Regions.all()) {
				bot.world().travel(region.id(), "start");
				bot.ticks(3);
				bot.settle();
				bot.ticks(60);
				Level level = bot.level();
				bot.world().banner(level.map.name, "Where somebody has just arrived");
				bot.ticks(40);
				float x = level.screenX(level.hero.x, 1);
				float y = level.screenY(level.hero.y, 1);
				List<Words> all = read(bot).stream().filter(w -> !w.world && (w.text.equals(level.map.name) || w.text.startsWith("Where somebody"))).toList();
				assertEquals(2, all.size(), "the name of " + region.id() + " and what is under it");
				for (Words w : all) {
					assertFalse(w.touches(x - 7, y - 24, x + 7, y), w + " hides the hero in " + region.id() + ", " + size[0]);
					assertTrue(w.y0 > 0 && w.y1 < size[1] - 26, w + " is where it can be read");
				}
			}
		}
	}

	@Test
	void aRaceTakesTheNameOfThePlaceAway() throws Exception {
		GameBot bot = bot(426, 240);
		bot.save().world.flags.add("goose.over");
		bot.world().travel("lanternvale", "start");
		bot.ticks(30);
		bot.settle();
		bot.world().banner("Lanternvale", "The town that hums");
		bot.ticks(30);
		assertTrue(read(bot).stream().anyMatch(w -> !w.world && w.text.equals("Lanternvale")), "you are told where you are");
		bot.world().race("goose_race");
		bot.ticks(5);
		List<Words> all = read(bot);
		assertTrue(all.stream().anyMatch(w -> w.text.startsWith("Ready")), "the race is on: " + all);
		assertTrue(all.stream().noneMatch(w -> w.text.equals("Lanternvale")), "and nothing else is written there");
	}
}
