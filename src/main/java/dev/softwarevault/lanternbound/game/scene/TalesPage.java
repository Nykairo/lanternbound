package dev.softwarevault.lanternbound.game.scene;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.content.Leads;
import dev.softwarevault.lanternbound.game.content.Recaps;
import dev.softwarevault.lanternbound.game.content.Sagas;
import dev.softwarevault.lanternbound.game.content.Sagas.Part;
import dev.softwarevault.lanternbound.game.content.Sagas.Saga;
import dev.softwarevault.lanternbound.game.content.Sagas.State;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.story.Chapters;
import dev.softwarevault.lanternbound.game.story.StoryHost;

/**
 * The stories, all of them in one place: the big one as far as it has been told, the five long ones,
 * and the short tales. For each it says what happened, what comes next and who is waiting, and any
 * of them opens as a book.
 */
final class TalesPage {
	/** @param saga null for the story itself */
	private record Row(Saga saga, State state) {
	}

	private final Game game;
	private final WorldScene world;
	private final List<Row> rows = new ArrayList<>();
	private List<Leads.Lead> leads = List.of();

	TalesPage(Game game, WorldScene world) {
		this.game = game;
		this.world = world;
	}

	/** Looks at how every story stands, once whenever the page is turned to. */
	void open() {
		SaveGame s = game.save();
		rows.clear();
		rows.add(new Row(null, State.RUNNING));
		for (Saga saga : Sagas.big()) {
			rows.add(new Row(saga, Sagas.state(s, world.story(), saga)));
		}
		for (Saga saga : Sagas.small()) {
			State state = Sagas.state(s, world.story(), saga);
			if (state != State.HIDDEN) {
				rows.add(new Row(saga, state));
			}
		}
		leads = Leads.all(s, world.story());
	}

	int rows() {
		return rows.size();
	}

	/** The story a row stands for: "" for the big one, for the tests. */
	String id(int row) {
		return rows.get(row).saga == null ? "" : rows.get(row).saga.id;
	}

	/** Puts a story on the table as a book. False when there is nothing in it yet. */
	boolean read(int row) {
		SaveGame s = game.save();
		Row r = rows.get(row);
		List<BookScene.Page> pages = r.saga == null ? story(s) : saga(s, r.saga, r.state);
		if (pages.isEmpty()) {
			return false;
		}
		game.push(new BookScene(game, r.saga == null ? "The story so far" : r.saga.title, pages));
		return true;
	}

	/** The big story, a page to a chapter. */
	static List<BookScene.Page> story(SaveGame s) {
		List<BookScene.Page> pages = new ArrayList<>();
		for (int i = 0; i <= Math.min(s.world.chapter, Chapters.count() - 1); i++) {
			pages.add(new BookScene.Page(Chapters.name(i), Recaps.text(s, i), !Recaps.over(s, i), "portrait." + Recaps.face(i) + ".neutral"));
		}
		return pages;
	}

	private List<BookScene.Page> saga(SaveGame s, Saga saga, State state) {
		List<BookScene.Page> pages = new ArrayList<>();
		int told = Sagas.told(s, saga);
		for (int i = 0; i < told; i++) {
			Part p = saga.parts.get(i);
			pages.add(new BookScene.Page((i + 1) + ". " + title(p), p.recap(), false, picture(saga, p, "happy")));
		}
		if (state == State.RUNNING) {
			Part p = saga.parts.get(told);
			QuestDef d = game.core.quests.get(p.quest());
			if (d != null) {
				pages.add(new BookScene.Page((told + 1) + ". " + d.title, d.text.replace("{hero}", s.hero.name), true, picture(saga, p, "neutral")));
			}
		} else if (state == State.OVER) {
			pages.add(new BookScene.Page("And after that", saga.ending, false, saga.endWho.isEmpty() ? "" : "portrait." + saga.endWho + ".happy"));
		}
		return pages;
	}

	private static String picture(Saga saga, Part p, String mood) {
		String who = Sagas.face(saga, p);
		return who.isEmpty() ? "" : "portrait." + who + "." + mood;
	}

	/** The face of whoever has the next word, in the corner. */
	private void face(Canvas g, String who, int x, int bottom) {
		Sprite p = who.isEmpty() ? null : game.atlas().find("portrait." + who + ".neutral");
		if (p != null) {
			g.sprite(game.atlas().get("ui.card"), x - 46, bottom - 42, 1, Canvas.WHITE);
			g.sprite(p, x - 42, bottom - 38, 1, Canvas.WHITE);
		}
	}

	private String title(Part p) {
		QuestDef d = game.core.quests.get(p.quest());
		return d == null ? "" : d.title;
	}

	// --- drawing ------------------------------------------------------------------------------

	void render(Canvas g, int[] r, ListCursor cursor, int visible, int top, int w) {
		Font f = game.font();
		SaveGame s = game.save();
		int lx = r[0] + 10;
		for (int i = 0; i < visible && cursor.scroll + i < rows.size(); i++) {
			Row row = rows.get(cursor.scroll + i);
			boolean sel = cursor.scroll + i == cursor.index;
			int y = top + i * 13;
			if (sel) {
				game.ui().chosen(g, lx, y, w, 12);
			}
			String right = right(s, row);
			String name = row.saga == null ? "The story so far" : row.state == State.HIDDEN ? "A story yet to come" : row.saga.title;
			int color = row.saga == null ? Colors.GOLD : row.state == State.HIDDEN ? Colors.TEXT_FAINT : row.state == State.OVER ? Colors.TEXT_DIM
					: row.saga.big ? Colors.TEXT : Colors.TEAL;
			boolean waits = row.state == State.READY || row.state == State.TALK;
			f.shadow(g, Hud.clip(f, name, w - 12 - f.width(right)), lx + 4, y + 2, sel ? Colors.GOLD_LIGHT : color);
			f.draw(g, right, lx + w - 3 - f.width(right), y + 2, waits ? 0xFFFFF1D0 : row.state == State.OVER ? Colors.GREEN_LIGHT : Colors.TEXT_DIM);
		}
		if (rows.isEmpty()) {
			return;
		}
		int dx = lx + w + 14;
		detail(g, s, rows.get(Math.min(cursor.index, rows.size() - 1)), dx, top, r[0] + r[2] - dx - 10, r[1] + r[3] - 17);
	}

	private static String right(SaveGame s, Row row) {
		if (row.saga == null) {
			return Math.min(s.world.chapter + 1, Chapters.count()) + "/" + Chapters.count();
		}
		return switch (row.state) {
			case HIDDEN -> "?";
			case READY -> "new!";
			case OVER -> "told";
			default -> Sagas.told(s, row.saga) + "/" + row.saga.parts.size();
		};
	}

	private void detail(Canvas g, SaveGame s, Row row, int x, int y, int w, int bottom) {
		Font f = game.font();
		if (row.saga == null) {
			int ch = Math.min(s.world.chapter, Chapters.count() - 1);
			f.shadow(g, Hud.clip(f, Chapters.name(ch), w), x, y, Colors.GOLD_LIGHT);
			f.draw(g, "Chapter " + (ch + 1) + " of " + Chapters.count(), x, y + 11, Colors.TEXT_FAINT);
			int ly = words(g, Recaps.text(s, ch), x, y + 26, w, 9, Colors.TEXT_DIM) + 5;
			words(g, whereTo(), x, ly, w, 5, Colors.GOLD);
			hint(g, "Read it all", x, bottom);
			face(g, leads.isEmpty() ? "" : leads.get(0).who(), x + w, bottom - 6);
			return;
		}
		Saga saga = row.saga;
		if (row.state == State.HIDDEN) {
			f.shadow(g, "A story yet to come", x, y, Colors.TEXT_DIM);
			words(g, "Somebody out there has something on their mind. They'll tell you when the time has come. Follow the lanterns for now.", x, y + 26, w, 6, Colors.TEXT_FAINT);
			return;
		}
		int told = Sagas.told(s, saga);
		int n = saga.parts.size();
		f.shadow(g, Hud.clip(f, saga.title, w), x, y, Colors.GOLD_LIGHT);
		String how = switch (row.state) {
			case READY -> "Not begun";
			case OVER -> "Told to the end";
			case RUNNING -> n > 1 ? "Part " + (told + 1) + " of " + n : "Being told";
			default -> told + " of " + n + " parts told";
		};
		f.draw(g, how, x, y + 11, row.state == State.OVER ? Colors.GREEN_LIGHT : Colors.TEXT_FAINT);
		// a page for every part, the ones that have been written on filled in
		int pw = Math.min(9, (w - 90) / Math.max(1, n) - 2);
		for (int i = 0; i < n; i++) {
			int px = x + w - (n - i) * (pw + 2);
			boolean now = i == told && row.state == State.RUNNING;
			g.rect(px, y + 12, pw, 6, 0xFF120D1C);
			g.rect(px + 1, y + 13, pw - 2, 4, i < told ? Colors.GOLD : now ? Colors.GOLD_DARK : 0xFF3C3650);
		}
		String was = row.state == State.OVER ? saga.ending : told > 0 ? saga.parts.get(told - 1).recap() : saga.teaser;
		int ly = words(g, was, x, y + 26, w, 7, Colors.TEXT_DIM) + 5;
		if (row.state == State.RUNNING) {
			String title = title(saga.parts.get(told));
			f.draw(g, Hud.clip(f, "Now: " + title, w), x, ly, Colors.GOLD);
			ly += 11;
			String where = Sagas.nextRegion(s, world.story(), saga);
			ly = words(g, where.isEmpty() ? "It's in your quest log." : "Somebody in " + Regions.get(where).name() + " can help with that.", x, ly, w, 2, Colors.TEXT);
		} else {
			String next = Sagas.next(s, world.story(), saga);
			boolean waits = row.state == State.WAITING;
			ly = words(g, next, x, ly, w, 5, waits ? Colors.TEXT_FAINT : Colors.GOLD);
		}
		if (told > 0 || row.state == State.RUNNING) {
			hint(g, "Read it", x, bottom);
		}
		if (ly < bottom - 48) {
			face(g, row.state == State.OVER ? saga.endWho : Sagas.nextWho(s, world.story(), saga), x + w, bottom - 6);
		}
	}

	/** Who has the next word in the big story. */
	private String whereTo() {
		if (leads.isEmpty()) {
			return "";
		}
		Leads.Lead l = leads.get(0);
		String more = leads.size() > 1 ? " There are others, too; your map knows where." : "";
		return StoryHost.nameOf(game.save(), l.who()) + " in " + Regions.get(l.region()).name() + " has something to say." + more;
	}

	private void hint(Canvas g, String what, int x, int bottom) {
		game.ui().hint(g, x, bottom, game.input().key(Button.CONFIRM), what);
	}

	private int words(Canvas g, String text, int x, int y, int w, int most, int color) {
		Font f = game.font();
		List<String> lines = f.wrap(text, w);
		int n = Math.min(most, lines.size());
		for (int i = 0; i < n; i++) {
			String l = lines.get(i);
			f.draw(g, i == most - 1 && lines.size() > most ? Hud.clip(f, l + " ...", w) : l, x, y, color);
			y += 10;
		}
		return y;
	}
}
