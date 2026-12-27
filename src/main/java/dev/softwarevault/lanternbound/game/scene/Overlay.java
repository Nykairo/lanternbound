package dev.softwarevault.lanternbound.game.scene;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import dev.softwarevault.lanternbound.game.Core;
import dev.softwarevault.lanternbound.game.Settings;
import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.QuestState;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.util.Mth;

/**
 * What you see of Lanternbound while you play SkyBlock: a card that slides in when an echo lands,
 * and a small tracker for the quest you are working on right now. Costs nothing while there is
 * nothing to show: the pictures are only read once the first line is drawn.
 */
public final class Overlay {
	/** How long a card stays, and how long it takes to slide in and out. */
	static final long SHOW_MS = 4600;
	private static final long SLIDE_MS = 380;
	/** The part of the slide in which the quest below makes room, before the card itself moves. */
	private static final float STEP_ASIDE = 0.35f;
	/** A quest that has just moved keeps the tracker for this long; after that the one closest to done has it. */
	static final long FRESH_MS = 90_000;
	private static final int LOOK_MS = 500;
	private static final int MIN_W = 118;
	private static final int MAX_W = 152;
	private static final int BACK = 0xB4120D1C;

	private final Core core;
	private Atlas atlas;
	private Font font;
	private Ui ui;

	private Core.Notice card;
	private long cardAt;

	private final Map<Long, double[]> before = new HashMap<>();
	private final Map<Long, long[]> moved = new HashMap<>();
	private long nextLook;
	private QuestState tracked;
	private QuestDef def;
	private int goal;
	private int waiting;
	private float bar;
	private long drawnAt;

	public Overlay(Core core) {
		this.core = core;
	}

	/**
	 * Looks for news. Call once per frame before {@link #render}; returns whether there is anything
	 * to draw. Every notice goes to {@code arrived} once, whether cards are shown or not.
	 */
	public boolean update(long now, Consumer<Core.Notice> arrived) {
		Settings s = core.settings;
		if (card == null || now - cardAt > SHOW_MS || now < cardAt) {
			card = core.pollNotice();
			cardAt = now;
			if (card != null) {
				arrived.accept(card);
				if (!s.toasts) {
					card = null;
				}
			}
		}
		if (now >= nextLook || now < nextLook - 60_000) {
			nextLook = now + LOOK_MS;
			look(now);
		}
		return card != null || tracked != null || waiting > 0;
	}

	/** The quest and the goal the tracker is about, or null. */
	public QuestState tracked() {
		return tracked;
	}

	public int trackedGoal() {
		return goal;
	}

	public Core.Notice card() {
		return card;
	}

	/** Notices which quests moved since the last look and picks the one to show. */
	private void look(long now) {
		tracked = null;
		def = null;
		waiting = 0;
		SaveGame s = core.active();
		if (s == null || s.retired || !core.settings.hud || !core.tracker.onSkyblock()) {
			return;
		}
		waiting = s.pending.size();
		Set<Long> there = new HashSet<>();
		QuestState best = null;
		long bestMoved = 0;
		float bestFrac = -1;
		for (QuestState q : s.quests.active) {
			QuestDef d = core.quests.get(q.id);
			if (d == null || q.done) {
				continue;
			}
			there.add(q.uid);
			double[] was = before.put(q.uid, q.progress.clone());
			for (int i = 0; was != null && i < Math.min(was.length, q.progress.length); i++) {
				if (q.progress[i] > was[i]) {
					moved.put(q.uid, new long[] {now, i});
				}
			}
			long[] m = moved.get(q.uid);
			long at = m == null || now - m[0] > FRESH_MS ? 0 : m[0];
			float f = q.fraction(d);
			// the one that moved last, or else the one closest to done
			if (at > bestMoved || at == bestMoved && f > bestFrac) {
				best = q;
				bestMoved = at;
				bestFrac = f;
			}
		}
		before.keySet().retainAll(there);
		moved.keySet().retainAll(there);
		if (best == null) {
			return;
		}
		if (tracked != best) {
			tracked = best;
			def = core.quests.get(best.id);
		}
		long[] m = moved.get(best.uid);
		goal = m != null && bestMoved > 0 && left(best, (int) m[1]) > 0 ? (int) m[1] : nextGoal(best, def);
	}

	private static double left(QuestState q, int i) {
		return q.target[i] <= 0 ? 1 : q.target[i] - q.total(i);
	}

	/** The goal worth reading: with a choice the one furthest along, else the first one still open. */
	private static int nextGoal(QuestState q, QuestDef d) {
		int pick = 0;
		double far = -1;
		for (int i = 0; i < q.target.length; i++) {
			double f = q.target[i] <= 0 ? 0 : q.total(i) / q.target[i];
			if (!d.anyOf && f < 1) {
				return i;
			}
			if (f > far) {
				far = f;
				pick = i;
			}
		}
		return pick;
	}

	// --- drawing ------------------------------------------------------------------------------

	/** Draws into the corner picked in the settings. {@code key} opens the game and may be empty. */
	public void render(Canvas g, long now, String key) {
		if (atlas == null) {
			atlas = core.atlas();
			font = new Font(atlas);
			ui = new Ui(atlas, font);
		}
		Settings.Corner corner = core.settings.hudCorner;
		boolean right = corner == Settings.Corner.TOP_RIGHT || corner == Settings.Corner.MIDDLE_RIGHT;
		boolean middle = corner == Settings.Corner.MIDDLE_LEFT || corner == Settings.Corner.MIDDLE_RIGHT;
		int y = middle ? g.height() / 2 - 30 : 4;
		if (card != null) {
			y += card(g, now, y, right);
		}
		if (tracked != null && def != null) {
			y += tracker(g, now, y, right) + 2;
		}
		if (waiting > 0 && core.settings.hud) {
			String text = waiting + (waiting == 1 ? " echo waiting" : " echoes waiting");
			int w = 16 + font.width(text) + (key.isEmpty() ? 4 : ui.keycapWidth(key) + 8);
			int x = right ? g.width() - w - 4 : 4;
			g.rect(x, y, w, 13, BACK);
			ui.centered(g, "fx.echo_orb", x + 8, y + 6, Canvas.WHITE);
			font.shadow(g, text, x + 16, y + 3, Colors.GOLD_LIGHT);
			if (!key.isEmpty()) {
				ui.keycap(g, x + w - ui.keycapWidth(key) - 3, y + 2, key);
			}
		}
		drawnAt = now;
	}

	/** A notice on its way in, there, or on its way out. Returns the room it takes. */
	private int card(Canvas g, long now, int y, boolean right) {
		long age = now - cardAt;
		String title = Hud.clip(font, card.title(), 190);
		String detail = Hud.clip(font, card.detail(), 190);
		int w = 32 + Math.max(font.width(title), font.width(detail)) + 8;
		int h = 28;
		boolean calm = core.settings.calm;
		// what stands below steps aside first, then the card slides in; on the way out it is the other way round
		float there = calm ? 1 : Math.min(1, Math.max(0, Math.min(age, SHOW_MS - age)) / (float) SLIDE_MS);
		float room = Math.min(1, there / STEP_ASIDE);
		float in = Mth.easeOutCubic(Math.max(0, there - STEP_ASIDE) / (1 - STEP_ASIDE));
		float gone = (1 - in) * (w + 6);
		float x = g.snap(right ? g.width() - w - 4 + gone : 4 - gone);
		ui.panel(g, x, y, w, h, Ui.Style.DARK);
		int colour = card.color() | 0xFF000000;
		g.rect(x + 5, y + 5, 18, 18, Mth.lerpColor(colour, 0xFF120D1C, 0.75f));
		if (atlas.get(card.icon()).h() < 18) {
			g.frame(x + 5, y + 5, 18, 18, colour);
		}
		ui.centered(g, card.icon(), x + 14, y + 14, Canvas.WHITE);
		font.shadow(g, title, x + 28, y + 5, Colors.GOLD_LIGHT);
		font.shadow(g, detail, x + 28, y + 15, Colors.TEXT);
		return Math.round((h + 4) * room);
	}

	private int tracker(Canvas g, long now, int y, boolean right) {
		boolean full = core.settings.hudGoal;
		float frac = tracked.fraction(def);
		String percent = tracked.percent(def) + "%";
		int most = Math.min(g.width() - 8, MAX_W);
		int side = 17;
		int need = side + font.width(def.title) + 8 + font.width(percent) + 5;
		String numbers = "";
		List<String> what = List.of();
		if (full) {
			double target = tracked.target[goal];
			numbers = target > 0 ? Mth.compact((long) tracked.total(goal)) + "/" + Mth.compact((long) target) : "";
			String text = tracked.goals(def).get(goal).brief(target < 0 ? -1 : target);
			int behind = numbers.isEmpty() ? 0 : font.width(numbers) + 8;
			// one line if it fits with the numbers behind it, else two
			what = 11 + font.width(text) + behind <= most ? List.of(text) : font.wrap(text, most - 11);
			for (int i = 0; i < what.size(); i++) {
				need = Math.max(need, 11 + font.width(what.get(i)) + (i == what.size() - 1 ? behind : 0));
			}
		}
		int w = Mth.clamp(need, Math.min(most, full ? MIN_W : 90), most);
		// numbers that do not fit behind the last words get a line of their own
		boolean own = !what.isEmpty() && 11 + font.width(what.get(what.size() - 1)) + 8 + font.width(numbers) > w && !numbers.isEmpty();
		int rows = what.size() + (own ? 1 : 0);
		int h = 18 + rows * 10 + (rows > 0 ? 1 : 0);
		int x = right ? g.width() - w - 4 : 4;
		int colour = def.rank.color;
		g.rect(x, y, w, h, BACK);
		g.rect(x, y, 2, h, def.type == QuestDef.Type.STORY ? Colors.GOLD : def.type == QuestDef.Type.TALE ? Colors.TEAL : Colors.GOLD_DARK);
		ui.centered(g, "ui.icon.rank" + def.rank.ordinal(), x + 10, y + 7, Canvas.WHITE);
		font.shadow(g, Hud.clip(font, def.title, w - side - 13 - font.width(percent)), x + side, y + 4, Colors.TEXT);
		font.shadow(g, percent, x + w - 5 - font.width(percent), y + 4, Colors.TEXT_DIM);
		for (int i = 0; i < what.size(); i++) {
			font.shadow(g, what.get(i), x + 6, y + 15 + i * 10, Colors.TEXT_DIM);
		}
		if (rows > 0) {
			font.shadow(g, numbers, x + w - 5 - font.width(numbers), y + 5 + rows * 10, Colors.TEXT);
		}
		// the bar runs after the number, and glows for a moment whenever it moves
		float dt = Math.min(0.1f, Math.max(0, now - drawnAt) / 1000f);
		bar = bar > frac || drawnAt == 0 ? frac : Mth.approach(bar, frac, dt * 0.5f);
		long[] m = moved.get(tracked.uid);
		float glow = m == null || core.settings.calm ? 0 : Math.max(0, 1 - (now - m[0]) / 700f);
		g.rect(x + 2, y + h - 3, w - 2, 3, 0xFF1A1426);
		g.rect(x + 2, y + h - 3, Math.round((w - 2) * bar), 3, Mth.lerpColor(colour, 0xFFFFFFFF, glow * 0.7f));
		g.rect(x + 2, y + h - 3, Math.round((w - 2) * bar), 1, Mth.lerpColor(colour, 0xFFFFFFFF, 0.35f + glow * 0.5f));
		return h;
	}
}
