package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.arena.BossArena;
import dev.softwarevault.lanternbound.game.arena.PatrolArena;
import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.save.SaveStore;
import dev.softwarevault.lanternbound.game.scene.ConfirmScene;
import dev.softwarevault.lanternbound.game.util.Rng;

/** Somebody who has never seen the game leans on the keyboard. Nothing they do may break it, and there is always a way back. */
class RandomPlayTest {
	private static final int LONG = Integer.parseInt(System.getenv().getOrDefault("LB_MONKEY", "9000"));

	/** Which screens it got to, and how often. */
	private static final Map<String, Integer> SEEN = new TreeMap<>();

	@Test
	void nothingAnybodyPressesBreaksIt() throws Exception {
		List<String> trouble = new ArrayList<>();
		for (int seed = 0; seed < 8; seed++) {
			ArrayDeque<String> last = new ArrayDeque<>();
			GameBot bot = null;
			try {
				bot = start(seed);
				lean(bot, new Rng(seed * 977L + 5), last);
				goBack(bot, last);
				bot.restart();
				int slot = 0;
				while (slot < SaveStore.SLOTS && bot.core.store().load(slot).save() == null) {
					slot++; // that one has been torn up on the title page, with a yes to "are you sure"
				}
				if (slot < SaveStore.SLOTS) {
					bot.game.continueGame(bot.core.store().load(slot).save());
					bot.ticks(120);
					assertTrue(bot.world() != null && bot.level() != null, "the game doesn't come back");
				} else {
					assertTrue(torn, "the story is gone, and nobody has torn it up");
				}
			} catch (Throwable t) {
				StringBuilder where = new StringBuilder("seed " + seed + ": " + t);
				for (int i = 0; i < Math.min(6, t.getStackTrace().length); i++) {
					where.append("\n    at ").append(t.getStackTrace()[i]);
				}
				trouble.add(where + "\n  after " + String.join(" ", last));
			}
		}
		System.out.println("  was in " + SEEN);
		assertTrue(SEEN.size() >= 12, "only ever saw " + SEEN.keySet());
		if (!trouble.isEmpty()) {
			fail(String.join("\n", trouble));
		}
	}

	/** Whether it has been asked if it is sure about something, in this go. */
	private static boolean torn;

	private static GameBot start(int seed) throws Exception {
		torn = false;
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-monkey"), UUID.randomUUID(), "Monkey");
		int[][] windows = {{480, 270}, {426, 240}, {640, 360}, {512, 288}};
		int[] w = windows[seed % windows.length];
		GameBot bot = new GameBot(p, w[0], w[1]);
		bot.renderEvery = 3;
		bot.game.rng.setSeed(seed);
		bot.game.newGame(0, "Monkey", new SaveGame.Look(), seed % 3 == 2, s -> {
			s.hero.level = 1 + seed * 10;
			s.hero.glimmers = 5000;
			BossBalanceTest.gearUp(s, s.hero.level);
		});
		bot.settle();
		if (seed > 1) {
			// the later ones have been about already
			SaveGame s = bot.save();
			s.world.flags.addAll(List.of("met.pip", "patrols", "home.open", "songs", "bells"));
			for (RegionDef r : Regions.all()) {
				s.world.unlocked.add(r.id());
				if (seed % 2 == 0) {
					s.world.flags.add("lit." + r.id());
				}
			}
			s.world.chapter = 4 + seed * 2;
		}
		bot.game.settings().bigText = seed % 4 == 1;
		return bot;
	}

	private static void lean(GameBot bot, Rng rng, ArrayDeque<String> last) {
		Button[] keys = Button.values();
		List<RegionDef> regions = Regions.all();
		List<BossDef> bosses = List.copyOf(Bosses.all());
		long until = bot.ticks + LONG;
		Button held = null;
		while (bot.ticks < until) {
			int what = rng.nextInt(100);
			String did;
			if (what < 52) {
				Button b = keys[rng.nextInt(keys.length)];
				did = b.name();
				bot.press(b);
			} else if (what < 74) {
				// walking somewhere, or holding on to whatever it is
				if (held != null) {
					bot.game.input().setHeld(held, false);
				}
				held = rng.chance(0.75) ? List.of(Button.UP, Button.DOWN, Button.LEFT, Button.RIGHT).get(rng.nextInt(4)) : keys[rng.nextInt(keys.length)];
				did = held.name() + "~";
				bot.game.input().setHeld(held, true);
			} else if (what < 90) {
				float x = rng.range(0, bot.game.viewWidth());
				float y = rng.range(0, bot.game.viewHeight());
				bot.game.input().mouse(x, y);
				bot.game.input().click();
				did = "click" + (int) x + "," + (int) y;
			} else if (what < 93) {
				bot.game.input().scroll(rng.chance(0.5) ? 1 : -1);
				did = "scroll";
			} else if (what < 95) {
				bot.game.input().type((char) ('a' + rng.nextInt(26)));
				did = "type";
			} else if (what < 97 && bot.top() == bot.world() && !bot.world().inArena()) {
				String to = regions.get(rng.nextInt(regions.size())).id();
				if (bot.save().world.unlocked.contains(to)) {
					bot.world().travel(to, "start");
				}
				did = "to:" + to;
			} else if (what == 97 && bot.top() == bot.world() && !bot.world().inArena()) {
				RegionDef r = regions.get(rng.nextInt(regions.size()));
				if (!r.foes().isEmpty()) {
					bot.world().startArena(new PatrolArena(r.id(), rng.nextInt(3)));
				}
				did = "patrol:" + r.id();
			} else if (what == 98 && bot.top() == bot.world() && !bot.world().inArena()) {
				BossDef b = bosses.get(rng.nextInt(bosses.size()));
				bot.world().startArena(new BossArena(b.id(), ""));
				did = "boss:" + b.id();
			} else {
				did = ".";
			}
			last.add(did);
			if (last.size() > 24) {
				last.poll();
			}
			bot.ticks(1 + rng.nextInt(14));
			if (bot.top() == null) {
				return; // out of the game altogether, which is allowed
			}
			SEEN.merge(bot.top().getClass().getSimpleName(), 1, Integer::sum);
			torn |= bot.top() instanceof ConfirmScene;
			if (bot.world() != null && bot.level() != null && bot.level().hero != null) {
				Hero h = bot.level().hero;
				assertTrue(h.x >= 0 && h.y >= 0 && h.x <= bot.level().pw && h.y <= bot.level().ph, "the hero has left the map: " + h.x + "," + h.y);
				assertTrue(h.hp >= 0 && h.hp <= h.maxHp, "the hero has " + h.hp + " of " + h.maxHp);
				assertTrue(bot.level().entities.size() < 600, bot.level().entities.size() + " things on one map");
			}
		}
		if (held != null) {
			bot.game.input().setHeld(held, false);
		}
	}

	/** Whatever is open, enough of Esc and Enter gets you out of it. */
	private static void goBack(GameBot bot, ArrayDeque<String> last) {
		for (int i = 0; i < 400 && bot.world() != null && (bot.top() != bot.world() || bot.world().inArena()); i++) {
			last.add("<" + bot.top().getClass().getSimpleName());
			if (last.size() > 30) {
				last.poll();
			}
			if (bot.world().inArena() && bot.top() == bot.world()) {
				bot.world().leaveArena();
				bot.ticks(200);
				continue;
			}
			bot.press(i % 3 == 2 ? Button.CONFIRM : Button.BACK);
			bot.ticks(24);
		}
		assertTrue(bot.world() == null || bot.top() == bot.world(), "stuck in " + bot.top().getClass().getSimpleName());
	}
}
