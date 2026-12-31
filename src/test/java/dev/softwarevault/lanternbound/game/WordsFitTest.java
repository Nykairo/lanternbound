package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.content.Sagas;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.gfx.LayoutProbe;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.QuestState;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.scene.BookScene;
import dev.softwarevault.lanternbound.game.scene.DialogScene;
import dev.softwarevault.lanternbound.game.scene.LetterScene;
import dev.softwarevault.lanternbound.game.scene.MenuScene;
import dev.softwarevault.lanternbound.game.scene.SignScene;
import dev.softwarevault.lanternbound.game.scene.VisionScene;
import dev.softwarevault.lanternbound.game.story.Script;
import dev.softwarevault.lanternbound.game.story.ScriptRunner;
import dev.softwarevault.lanternbound.game.world.MapData;

/**
 * Puts every line anybody says, every choice, every sign and every vision on the smallest
 * windows, in normal and in large letters, and fails on any word that leaves its box, sits on
 * another word or runs off the screen.
 */
class WordsFitTest {
	private static final int[][] SIZES = {{426, 240}, {480, 253}, {800, 600}};

	private final Map<String, Set<String>> found = new TreeMap<>();
	private final LayoutAudit audit = new LayoutAudit();
	private GameBot bot;
	private String where;
	private int looked;

	private void eachWindow(Runnable look) throws Exception {
		for (int[] size : SIZES) {
			TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-words"), UUID.randomUUID(), "Wanderwide");
			bot = new GameBot(p, size[0], size[1]);
			// as wide a name as anyone can pick
			bot.game.newGame(0, "Wwwwwwwwwwww", new SaveGame.Look(), false, s -> {
			});
			bot.settle();
			for (boolean big : new boolean[] {false, true}) {
				bot.game.settings().bigText = big;
				where = size[0] + "x" + size[1] + (big ? " large" : "");
				look.run();
			}
		}
		if (!found.isEmpty()) {
			StringBuilder b = new StringBuilder(found.size() + " places where words don't fit:\n");
			found.forEach((p, sizes) -> b.append("  ").append(p).append("  at ").append(sizes).append('\n'));
			fail(b.toString());
		}
	}

	private void check(String what, Scene s) {
		int w = bot.game.viewWidth();
		int h = bot.game.viewHeight();
		audit.begin();
		LayoutProbe.listener = audit;
		try {
			s.render(new NullCanvas(w, h), 1);
		} finally {
			LayoutProbe.listener = null;
		}
		looked++;
		for (String p : audit.problems(w, h)) {
			found.computeIfAbsent(what + ": " + p, k -> new TreeSet<>()).add(where);
		}
	}

	private void confirm(Scene s) {
		bot.game.input().consumeAll();
		bot.game.input().press(Button.CONFIRM);
		bot.game.input().beginTick(0.02f);
		s.tick(0.02f);
		bot.game.input().setHeld(Button.CONFIRM, false);
		bot.game.input().consumeAll();
	}

	/** Every quest there is, three at a time, in the corner of the screen where you keep an eye on them. */
	@Test
	void everyQuestFitsTheTracker() throws Exception {
		eachWindow(() -> {
			List<QuestDef> all = List.copyOf(bot.core.quests.all());
			List<QuestState> active = bot.save().quests.active;
			List<QuestState> before = List.copyOf(active);
			for (int i = 0; i < all.size(); i += 3) {
				active.clear();
				for (QuestDef def : all.subList(i, Math.min(all.size(), i + 3))) {
					QuestState q = new QuestState();
					q.id = def.id;
					q.target = new double[def.goals.size()];
					q.progress = new double[def.goals.size()];
					java.util.Arrays.fill(q.target, 100);
					active.add(q);
				}
				check("tracker", bot.world());
			}
			active.clear();
			active.addAll(before);
		});
		assertTrue(looked > 300, "looked at " + looked + " trackers");
	}

	@Test
	void everyLineFitsTheTalkingBox() throws Exception {
		eachWindow(() -> {
			var story = bot.world().story();
			ScriptRunner.Host host = new ScriptRunner.Host() {
				@Override
				public boolean test(String test, String[] args) {
					return false;
				}

				@Override
				public boolean command(ScriptRunner runner, Script.Cmd cmd) {
					return false;
				}

				@Override
				public String expand(String text) {
					return story.expand(text);
				}
			};
			for (Map.Entry<String, List<Script.Line>> e : bot.game.script().all().entrySet()) {
				if (e.getKey().startsWith("vision_")) {
					continue;
				}
				for (Script.Line l : e.getValue()) {
					if (!(l instanceof Script.Say say)) {
						continue;
					}
					Script one = new Script();
					one.parse("one", List.of("=== one"));
					one.all().get("one").add(say);
					DialogScene d = new DialogScene(bot.game, bot.world(), new ScriptRunner(one, host, "one"));
					d.enter();
					for (int i = 0; i < 4; i++) {
						bot.game.input().beginTick(1);
						d.tick(1); // the box slides all the way in
					}
					// page by page, each once it is fully written; the last one with its choices
					int guard = 0;
					while (d.line() != null && guard++ < 30) {
						List<String> page = d.shownLines();
						for (int i = 0; i < 40; i++) {
							bot.game.input().beginTick(4);
							d.tick(4);
						}
						check(e.getKey(), d);
						if (!d.options().isEmpty()) {
							break;
						}
						confirm(d);
						if (d.line() != null && d.shownLines().equals(page)) {
							fail(e.getKey() + " never turns the page: " + page);
						}
					}
					assertTrue(guard < 30, e.getKey() + " goes on for ever");
				}
			}
		});
		assertTrue(looked > 10_000, "looked at " + looked + " pages");
	}

	@Test
	void everySignAndVisionFits() throws Exception {
		eachWindow(() -> {
			Set<String> maps = new TreeSet<>();
			Regions.all().forEach(r -> maps.add(r.id()));
			Regions.rooms().forEach(r -> maps.add(r.id()));
			for (String id : maps) {
				for (MapData.Thing t : dev.softwarevault.lanternbound.game.scene.WorldScene.map(id).things) {
					if (t.type().equals("sign")) {
						check("sign in " + id, new SignScene(bot.game, t.extra()));
					}
				}
			}
			for (String label : bot.game.script().all().keySet()) {
				if (!label.startsWith("vision_")) {
					continue;
				}
				VisionScene v = new VisionScene(bot.game, label.substring(7));
				v.enter();
				for (int i = 0; i < 60; i++) {
					for (int k = 0; k < 40; k++) {
						bot.game.input().beginTick(0.25f);
						v.tick(0.25f);
					}
					check(label, v);
					confirm(v);
				}
			}
		});
		assertTrue(looked > 1000, "looked at " + looked + " pages");
	}

	private void wait(Scene s, int ticks) {
		for (int i = 0; i < ticks; i++) {
			bot.game.input().beginTick(0.25f);
			s.tick(0.25f);
		}
	}

	@Test
	void everyLetterFitsItsPaper() throws Exception {
		eachWindow(() -> {
			for (String label : bot.game.script().all().keySet()) {
				if (!label.startsWith("letter_") || label.equals("letter_office")) {
					continue;
				}
				LetterScene l = new LetterScene(bot.game, label.substring(7));
				l.enter();
				int sheets = 0;
				while (true) {
					wait(l, 120);
					check(label, l);
					if (l.read()) {
						break;
					}
					assertTrue(++sheets < 12, label + " never comes to an end");
					confirm(l);
				}
			}
		});
		assertTrue(looked > 60, "looked at " + looked + " sheets");
	}

	/** The stories page at every stage of every long story, and every page of every book on it. */
	@Test
	void everyStoryFitsItsBook() throws Exception {
		eachWindow(() -> {
			SaveGame save = bot.save();
			Set<String> flags = new TreeSet<>(save.world.flags);
			boolean big = bot.game.settings().bigText;
			PlaythroughTest.afterTheMorning(bot);
			bot.game.settings().bigText = big;
			save.quests.active.clear();
			for (int told = 0; told <= 12; told++) {
				for (boolean running : new boolean[] {false, true}) {
					save.quests.active.clear();
					for (Sagas.Saga saga : Sagas.big()) {
						for (int i = 0; i < saga.parts.size(); i++) {
							String quest = saga.parts.get(i).quest();
							if (i < told) {
								save.world.flags.add("done." + quest);
							} else if (i == told && running) {
								QuestState q = new QuestState();
								q.id = quest;
								int n = bot.core.quests.get(quest).goals.size();
								q.target = new double[n];
								q.progress = new double[n];
								java.util.Arrays.fill(q.target, 1);
								save.quests.active.add(q);
							}
						}
						if (told > saga.parts.size()) {
							save.world.flags.add(saga.over);
						}
					}
					MenuScene menu = new MenuScene(bot.game, bot.world(), MenuScene.Tab.TALES);
					bot.game.push(menu);
					bot.ticks(4);
					for (int row = 0; row < 6; row++) {
						check("stories page, " + told + " parts told", menu);
						// the books grow a page at a time, so the last one holds all the others
						if (told == 12 && !running) {
							bot.press(Button.CONFIRM);
							bot.ticks(8);
							Scene book = bot.top();
							assertTrue(book instanceof BookScene, "no book behind row " + row);
							for (int k = 0; k < 40; k++) {
								check("book " + row, book);
								bot.press(Button.LEFT);
								bot.ticks(12);
							}
							bot.press(Button.BACK);
							bot.ticks(2);
						}
						bot.press(Button.DOWN);
						bot.ticks(2);
					}
					bot.game.pop(menu);
					bot.ticks(2);
				}
			}
			save.quests.active.clear();
			save.world.flags.clear();
			save.world.flags.addAll(flags);
		});
		assertTrue(looked > 1500, "looked at " + looked + " pages");
	}
}
