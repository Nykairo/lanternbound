package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.arena.BossArena;
import dev.softwarevault.lanternbound.game.arena.PatrolArena;
import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.gfx.Picture;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.world.Terrain;

/** The ground is painted once per place, the first time a real screen looks at it. Every place and arena has to survive that. */
class PaintTest {
	/** A small window and a very wide one, which sees past the edges of most maps. */
	private static final int[][] WINDOWS = {{427, 240}, {860, 360}};

	/** Has eyes, so that everything is painted, and says so when there is nothing on a painting. */
	private static final class Eyes extends NullCanvas {
		int pictures;

		Eyes(int w, int h) {
			super(w, h);
		}

		@Override
		public boolean seen() {
			return true;
		}

		@Override
		public void picture(Picture p, float x, float y, int u, int v, int pw, int ph) {
			super.picture(p, x, y, u, v, pw, ph);
			pictures++;
			if (problem != null) {
				return;
			}
			for (int at : p.argb) {
				if (at >>> 24 != 0) {
					return;
				}
			}
			problem = "an empty picture of " + p.w + "x" + p.h;
		}
	}

	private static GameBot story() throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-paint"), UUID.randomUUID(), "Skyfolk");
		GameBot bot = new GameBot(p);
		bot.game.newGame(0, "Wren", new SaveGame.Look(), false, s -> s.hero.level = 40);
		bot.settle();
		return bot;
	}

	private static void look(GameBot bot, String place) {
		boolean water = false;
		boolean lava = false;
		for (Terrain t : bot.level().map.ground) {
			lava |= t == Terrain.LAVA;
			water |= t.kind == Terrain.Kind.WATER && t != Terrain.LAVA;
		}
		assertTrue(!water || !lava, place + " has water and lava, and there is only one liquid to a map");
		for (int[] window : WINDOWS) {
			Eyes eyes = new Eyes(window[0], window[1]);
			for (int i = 0; i < 3; i++) {
				bot.game.frame(Game.TICK, eyes);
			}
			assertNull(eyes.problem, place + " at " + window[0] + "x" + window[1]);
			assertTrue(eyes.pictures >= 3, place + " has its ground painted");
		}
	}

	@Test
	void everyPlaceCanBePainted() throws Exception {
		GameBot bot = story();
		List<String> ids = new ArrayList<>();
		for (RegionDef r : Regions.all()) {
			ids.add(r.id());
		}
		ids.add("home");
		for (String id : ids) {
			bot.world().load(id, "start", -1, -1, 0);
			bot.ticks(5);
			look(bot, id);
		}
	}

	@Test
	void everyArenaCanBePainted() throws Exception {
		for (BossDef b : Bosses.all()) {
			GameBot bot = story();
			bot.save().world.flags.add("boss." + b.id());
			bot.world().startArena(BossArena.rematch(b.id()));
			while (!bot.world().inArena()) {
				bot.tick();
			}
			look(bot, b.id());
		}
		for (RegionDef r : Regions.all()) {
			if (r.id().equals("hearthstead") || r.id().equals("stillcourt")) {
				continue;
			}
			GameBot bot = story();
			bot.world().startArena(new PatrolArena(r.id(), 1));
			while (!bot.world().inArena()) {
				bot.tick();
			}
			look(bot, "a patrol in " + r.id());
		}
	}
}
