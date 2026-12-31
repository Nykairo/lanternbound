package dev.softwarevault.lanternbound.game.scene;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.data.Npcs;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.quest.Fit;
import dev.softwarevault.lanternbound.game.quest.Goal;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.QuestLog;
import dev.softwarevault.lanternbound.game.quest.Sky;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile;
import dev.softwarevault.lanternbound.game.util.Mth;

/** A town's notice board: four requests a day, from easy to "who would even try that". */
public final class BoardScene extends Scene {
	private final WorldScene world;
	private final String region;
	private List<String> offers;
	/** What the player can do up there, and each notice the way they would get it. */
	private Sky sky;
	private final Map<String, List<Goal>> fitted = new HashMap<>();
	private int index;
	private String message = "";
	private float messageTime;
	/** The notice in hand, and how long it has been there: one with a lot to say unfolds after a moment. */
	private int held = -1;
	private float heldTime;

	public BoardScene(Game game, WorldScene world, String region) {
		super(game);
		this.world = world;
		this.region = region;
	}

	@Override
	public void enter() {
		SaveGame s = game.save();
		long seed = s.seed;
		if (partners() && !s.coop.coopId.isEmpty()) {
			// the shared id, so both friends find the same three notices today
			seed = s.coop.coopId.hashCode();
		}
		sky = game.core.sky();
		offers = s.quests.offers(region, game.day(), seed, game.core.quests, s.world.flags, sky);
		for (String id : offers) {
			goals(game.core.quests.get(id));
		}
		if (!sky.me().known() && !region.equals(QuestLog.COOP_BOARD)) {
			say("Open /skills on SkyBlock once, and these will suit you.");
			messageTime = 5;
		}
		game.audio().play("board", 0.5f, 1f);
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		messageTime -= dt;
		Input in = game.input();
		if (in.pressed(Button.BACK)) {
			game.audio().play("back", 0.4f, 1f);
			close();
			return;
		}
		if (offers.isEmpty()) {
			if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.clicked()) {
				close();
			}
			return;
		}
		int n = offers.size();
		if (in.repeat(Button.LEFT) || in.repeat(Button.UP)) {
			index = (index + n - 1) % n;
			game.audio().play("tick", 0.3f, 1.1f);
		} else if (in.repeat(Button.RIGHT) || in.repeat(Button.DOWN)) {
			index = (index + 1) % n;
			game.audio().play("tick", 0.3f, 1.1f);
		}
		boolean hit = false;
		for (int i = 0; i < n; i++) {
			int[] c = card(i);
			if (in.hover(c[0], c[1], c[2], c[3])) {
				index = i;
				hit = true;
			}
		}
		index = Math.min(index, n - 1);
		if (held != index) {
			held = index;
			heldTime = 0;
		}
		heldTime += dt;
		if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.clicked() && hit) {
			accept(offers.get(index));
		}
	}

	private boolean partners() {
		return region.equals(QuestLog.COOP_BOARD) && game.save().coop != null;
	}

	/** Today's notices still on the board. */
	public List<String> offers() {
		return offers == null ? List.of() : List.copyOf(offers);
	}

	public int index() {
		return index;
	}

	private void accept(String id) {
		SaveGame s = game.save();
		QuestDef def = game.core.quests.get(id);
		if (def == null) {
			return;
		}
		if (!s.quests.hasFreeSlot(game.core.quests)) {
			say("Your quest log is full (" + s.quests.slots + "). Finish or give up one first.");
			game.audio().play("deny", 0.4f, 1f);
			return;
		}
		s.quests.accept(def, sky, game.now());
		game.core.locateNow();
		offers.remove(id);
		held = -1;
		game.core.markDirty();
		game.audio().play("quest_new", 0.6f, 1f);
		say("Taken: " + def.title);
		index = Math.max(0, Math.min(index, offers.size() - 1));
	}

	private List<Goal> goals(QuestDef def) {
		return def == null ? List.of() : fitted.computeIfAbsent(def.id, k -> Fit.goals(def, sky));
	}

	private double target(Goal goal) {
		return goal.target(goal.levelFor(sky.me()::skill));
	}

	private void say(String text) {
		message = text;
		messageTime = 2.5f;
	}

	private int[] card(int i) {
		int w = 140;
		int h = CARD_H;
		int gap = 8;
		int cols = 2;
		int totalW = cols * w + gap;
		int x0 = (game.viewWidth() - totalW) / 2;
		int y0 = Math.max(32, (game.viewHeight() - (2 * h + gap)) / 2 + 6);
		return new int[] {x0 + i % cols * (w + gap), y0 + i / cols * (h + gap), w, h};
	}

	@Override
	public void render(Canvas g, float alpha) {
		Ui ui = game.ui();
		Font f = game.font();
		g.rect(0, 0, g.width(), g.height(), 0x99080612);
		int bw = 310;
		int bh = 2 * CARD_H + 8 + 44;
		int bx = (g.width() - bw) / 2;
		int by = card(0)[1] - 26;
		// cork in a wooden frame; what is written about the board itself is written on the wood
		g.rect(bx - 3, by + 2, bw + 12, bh + 6, 0x60000000);
		ui.sheet(g, "board", bx - 6, by - 2, bw + 12, bh + 4, Canvas.WHITE);
		String title = region.equals(QuestLog.COOP_BOARD) ? "Notices for two" : Regions.get(region).name() + " notice board";
		f.outline(g, title, bx + 10, by + 2, Colors.GOLD_LIGHT, WOOD);
		String reset = "New notices in " + untilTomorrow();
		f.outline(g, reset, bx + bw - 10 - f.width(reset), by + 2, 0xFFF0E2C4, WOOD);

		if (offers.isEmpty()) {
			f.centered(g, "Nothing left today. Come back tomorrow!", g.width() / 2f, by + bh / 2f, 0xFFF0E2C4);
		}
		// the one in hand goes on last, over whatever hangs in its way
		int[] open = index < offers.size() ? unfolded(index) : null;
		for (int i = 0; i < offers.size(); i++) {
			QuestDef def = game.core.quests.get(offers.get(i));
			if (def != null && i != index) {
				boolean under = open != null && i % 2 == index % 2;
				drawCard(g, def, card(i), false, under ? open[1] : 0, under ? open[1] + open[3] : 0);
			}
		}
		if (open != null && game.core.quests.get(offers.get(index)) != null) {
			drawCard(g, game.core.quests.get(offers.get(index)), open, true, 0, 0);
		}
		SaveGame s = game.save();
		if (region.equals(QuestLog.COOP_BOARD) && s.coop != null && offers.size() < 4) {
			// the empty fourth spot explains how partner notices work
			String tip = s.coop.code.equals("card") ? "Swap partner cards now and then. Whatever either of you does adds up."
					: "Best with a friend. Once you use their partner card, both of you count towards these.";
			int[] c = card(3);
			List<String> lines = f.wrap(tip, c[2] - 14);
			int ty = c[1] + c[3] / 2 - lines.size() * 5;
			for (String l : lines) {
				f.centered(g, l, c[0] + c[2] / 2f, ty, 0xFFF0E2C4);
				ty += 10;
			}
		}
		if (messageTime > 0) {
			// a reply to what you just did takes over the bottom row for a moment, inside the
			// frame, so it is never cut off by a short window
			float a = Math.min(1, messageTime);
			String m = Hud.clip(f, message, bw - 16);
			int mw = f.width(m) + 12;
			g.rect(bx + bw / 2f - mw / 2f, by + bh - 12, mw, 13, Mth.withAlpha(0xFF2A1A10, a * 0.95f));
			f.centered(g, m, bx + bw / 2f, by + bh - 9, Mth.withAlpha(Colors.GOLD_LIGHT, a));
		} else {
			String slots = "Quest log " + s.quests.sideQuestCount(game.core.quests) + "/" + s.quests.slots;
			f.outline(g, slots, bx + 10, by + bh - 9, 0xFFF0E2C4, WOOD);
			String key = game.input().key(Button.CONFIRM);
			int take = ui.hintWidth(key, "Take request");
			SkyProfile.Standing standing = sky.me().standing();
			if (standing != null && !region.equals(QuestLog.COOP_BOARD)) {
				// between the two: whom these were picked for
				String who = "for a " + standing.label;
				float from = bx + 10 + f.width(slots);
				float to = bx + bw - 10 - take;
				f.outline(g, who, Math.round((from + to - f.width(who)) / 2), by + bh - 9, 0xFFD8BE94, WOOD);
			}
			ui.hint(g, bx + bw - take - 10, by + bh - 10, key, "Take request");
		}
	}

	private static final int WOOD = 0xFF3A2416;
	private static final int CARD_H = 84;
	private static final int LINE = 9;

	/** The place of a notice, larger while it is in hand and its goals do not fit the folded card. */
	private int[] unfolded(int i) {
		int[] c = card(i);
		QuestDef def = game.core.quests.get(offers.get(i));
		if (def == null || held != i) {
			return c;
		}
		int more = (goalLines(def, c[2] - 10, Integer.MAX_VALUE).size() - room(def)) * LINE;
		float open = game.settings().calm ? 1 : Mth.ease(Mth.clamp((heldTime - 0.25f) / 0.15f, 0, 1));
		if (more <= 0 || heldTime < 0.25f) {
			return c;
		}
		more = Math.round(more * open / LINE) * LINE;
		// the upper row unfolds downward, the lower one upward
		return new int[] {c[0], i < 2 ? c[1] : c[1] - more, c[2], c[3] + more};
	}

	/** Lines of goals on a folded notice: one less with a material reward under them. */
	private static int room(QuestDef def) {
		return spoils(def).isEmpty() ? 4 : 3;
	}

	/**
	 * What a notice asks for, as lines that fit the card: one goal plainly, several as a short
	 * list, choices joined with "or". Cut with "..." if it runs long; the notice in hand has it all.
	 */
	private List<String> goalLines(QuestDef def, int width, int maxLines) {
		Font f = game.font();
		List<String> out = new java.util.ArrayList<>();
		List<Goal> goals = goals(def);
		boolean list = goals.size() > 1 && !def.anyOf;
		for (int i = 0; i < goals.size(); i++) {
			Goal goal = goals.get(i);
			String text = goal.describe(target(goal));
			if (def.anyOf && i > 0) {
				text = "or: " + text;
			}
			List<String> lines = f.wrap(text, width - (list ? 7 : 0));
			for (int k = 0; k < lines.size(); k++) {
				out.add((list ? (k == 0 ? "\u2022 " : "  ") : "") + lines.get(k));
			}
		}
		if (out.size() <= maxLines) {
			return out;
		}
		// too long to wrap: one clipped line per goal, so every part of the job is on the card
		List<String> brief = new java.util.ArrayList<>();
		int shown = goals.size() <= maxLines ? goals.size() : maxLines - 1;
		for (int i = 0; i < shown; i++) {
			Goal goal = goals.get(i);
			String text = goal.brief(target(goal));
			String lead = def.anyOf ? (i > 0 ? "or: " : "") : list ? "\u2022 " : "";
			brief.add(Hud.clip(f, lead + text, width));
		}
		if (shown < goals.size()) {
			brief.add((list ? "\u2022 " : "") + "and " + (goals.size() - shown) + " more");
		}
		return brief;
	}

	/** One notice. Rows between {@code hideFrom} and {@code hideTo} lie under another one and are left out. */
	private void drawCard(Canvas g, QuestDef def, int[] c, boolean selected, int hideFrom, int hideTo) {
		Font f = game.font();
		int lift = selected ? 2 : 0;
		int x = c[0];
		int y = c[1] - lift;
		g.rect(x + 2, y + 3 + lift * 2, c[2], c[3] - 1, 0x55201008);
		if (selected) {
			g.rect(x, y - 1, c[2], c[3] + 2, Colors.GOLD);
			g.rect(x - 1, y, c[2] + 2, c[3], Colors.GOLD);
		}
		game.ui().sheet(g, "paper", x, y, c[2], c[3], selected ? 0xFFFFF6DE : 0xFFF0E2C4);
		// a stripe of ink along the top says how hard it is
		g.rect(x + 2, y + 1, c[2] - 4, 2, def.rank.color);
		g.rect(x + 2, y + 1, c[2] - 4, 1, Mth.lerpColor(def.rank.color, 0xFFFFFFFF, 0.35f));
		g.sprite(game.atlas().get("ui.pin"), x + c[2] / 2f - 3, y - 3, 1, Canvas.WHITE);
		// rows: stars and rank, title, giver, up to four lines of goals (three with a material
		// reward under them), then exp and glimmers along the bottom
		java.util.function.IntPredicate free = ry -> ry + 9 <= hideFrom || ry >= hideTo;
		if (free.test(y + 4)) {
			f.draw(g, def.rank.starString(), x + 5, y + 4, Mth.lerpColor(def.rank.color, 0xFF000000, 0.25f));
			String rank = def.rank.label;
			f.draw(g, rank, x + c[2] - 5 - f.width(rank), y + 4, Mth.lerpColor(def.rank.color, 0xFF000000, 0.3f));
		}
		if (free.test(y + 14)) {
			f.draw(g, Hud.clip(f, def.title, c[2] - 10), x + 5, y + 14, 0xFF3A2618);
		}
		String giver = def.giver.isEmpty() ? "" : "from " + (Npcs.exists(def.giver) ? Npcs.get(def.giver).name() : def.giver);
		if (free.test(y + 24)) {
			f.draw(g, giver, x + 5, y + 24, 0xFF8A6A50);
		}
		int ly = y + 35;
		for (String line : goalLines(def, c[2] - 10, room(def) + (c[3] - CARD_H) / LINE)) {
			if (free.test(ly)) {
				f.draw(g, line, x + 5, ly, 0xFF4A3424);
			}
			ly += LINE;
		}
		int foot = y + c[3];
		String spoils = spoils(def);
		if (!spoils.isEmpty() && free.test(foot - 22)) {
			f.draw(g, Hud.clip(f, spoils, c[2] - 10), x + 5, foot - 22, 0xFF2E7A5A);
		}
		if (free.test(foot - 11)) {
			f.draw(g, "+" + def.exp + " exp  +" + def.glimmers + " glimmers", x + 5, foot - 11, 0xFF8C5A10);
		}
	}

	/** "+2 Ore Chunk, +1 Echo Crate", or nothing for notices that pay only exp and glimmers. */
	static String spoils(QuestDef def) {
		StringBuilder sb = new StringBuilder();
		for (var e : def.items.entrySet()) {
			if (sb.length() > 0) {
				sb.append(", ");
			}
			String name = Items.exists(e.getKey()) ? Items.get(e.getKey()).name() : e.getKey();
			sb.append(e.getValue() == 1 ? "+" + name : "+" + e.getValue() + " " + name);
		}
		return sb.toString();
	}

	private String untilTomorrow() {
		ZoneId zone = ZoneId.systemDefault();
		Instant now = Instant.ofEpochMilli(game.now());
		LocalDate tomorrow = now.atZone(zone).toLocalDate().plusDays(1);
		long secs = Math.max(0, tomorrow.atStartOfDay(zone).toEpochSecond() - now.getEpochSecond());
		return secs / 3600 + "h " + secs / 60 % 60 + "m";
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
