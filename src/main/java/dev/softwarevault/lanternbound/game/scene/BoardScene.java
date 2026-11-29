package dev.softwarevault.lanternbound.game.scene;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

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
import dev.softwarevault.lanternbound.game.quest.Goal;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.QuestLog;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.util.Mth;

/** A town's notice board: four requests a day, from easy to "who would even try that". */
public final class BoardScene extends Scene {
	private final WorldScene world;
	private final String region;
	private List<String> offers;
	private int index;
	private String message = "";
	private float messageTime;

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
		offers = s.quests.offers(region, game.day(), seed, game.core.quests, s.world.flags);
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
		s.quests.accept(def, game.core::skillLevel, game.now());
		game.core.locateNow();
		offers.remove(id);
		game.core.markDirty();
		game.audio().play("quest_new", 0.6f, 1f);
		say("Taken: " + def.title);
		index = Math.max(0, Math.min(index, offers.size() - 1));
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
		// cork board in a wooden frame
		g.rect(bx - 3, by - 3, bw + 6, bh + 6, 0xFF3A2416);
		g.rect(bx - 1, by - 1, bw + 2, bh + 2, 0xFF6B4527);
		g.rect(bx, by, bw, bh, 0xFF9A6B45);
		for (int i = 0; i < 70; i++) {
			int sx = bx + (int) (Math.abs(Math.sin(i * 12.9898) * 43758.5453) % bw);
			int sy = by + (int) (Math.abs(Math.sin(i * 78.233) * 12543.123) % bh);
			g.rect(sx, sy, 1, 1, 0xFF8A5C3A);
		}
		String title = region.equals(QuestLog.COOP_BOARD) ? "Notices for two" : Regions.get(region).name() + " notice board";
		f.outline(g, title, bx + 8, by + 6, Colors.GOLD_LIGHT, 0xFF3A2416);
		String reset = "New notices in " + untilTomorrow();
		f.draw(g, reset, bx + bw - 8 - f.width(reset), by + 7, 0xFFF0E2C4);

		if (offers.isEmpty()) {
			f.centered(g, "Nothing left today. Come back tomorrow!", g.width() / 2f, by + bh / 2f, 0xFFF0E2C4);
		}
		for (int i = 0; i < offers.size(); i++) {
			QuestDef def = game.core.quests.get(offers.get(i));
			if (def != null) {
				drawCard(g, def, card(i), i == index);
			}
		}
		SaveGame s = game.save();
		if (region.equals(QuestLog.COOP_BOARD) && s.coop != null && offers.size() < 4) {
			// the empty fourth spot explains how partner notices work
			String tip = s.coop.code.equals("card") ? "Swap partner cards now and then. Whatever either of you does adds up."
					: "Best with a friend. Once you use their partner card, both of you count toward these.";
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
			g.rect(bx + bw / 2f - mw / 2f, by + bh - 16, mw, 13, Mth.withAlpha(0xFF2A1A10, a * 0.95f));
			f.centered(g, m, bx + bw / 2f, by + bh - 13, Mth.withAlpha(Colors.GOLD_LIGHT, a));
		} else {
			String slots = "Quest log " + s.quests.sideQuestCount(game.core.quests) + "/" + s.quests.slots;
			f.outline(g, slots, bx + 8, by + bh - 13, 0xFFF0E2C4, 0xFF3A2416);
			String key = game.input().key(Button.CONFIRM);
			ui.hint(g, bx + bw - ui.hintWidth(key, "Take request") - 8, by + bh - 14, key, "Take request");
		}
	}

	private static final int CARD_H = 84;

	/**
	 * What a notice asks for, as lines that fit the card: one goal plainly, several as a short
	 * list, choices joined with "or". Cut with "..." if it runs long; the quest log has it all.
	 */
	private List<String> goalLines(QuestDef def, int width, int maxLines) {
		Font f = game.font();
		List<String> out = new java.util.ArrayList<>();
		boolean list = def.goals.size() > 1 && !def.anyOf;
		for (int i = 0; i < def.goals.size(); i++) {
			Goal goal = def.goals.get(i);
			double target = goal.target(goal.levelFor(game.core::skillLevel));
			String text = goal.describe(target);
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
		int shown = def.goals.size() <= maxLines ? def.goals.size() : maxLines - 1;
		for (int i = 0; i < shown; i++) {
			Goal goal = def.goals.get(i);
			String text = goal.brief(goal.target(goal.levelFor(game.core::skillLevel)));
			String lead = def.anyOf ? (i > 0 ? "or: " : "") : list ? "\u2022 " : "";
			brief.add(Hud.clip(f, lead + text, width));
		}
		if (shown < def.goals.size()) {
			brief.add((list ? "\u2022 " : "") + "and " + (def.goals.size() - shown) + " more");
		}
		return brief;
	}

	private void drawCard(Canvas g, QuestDef def, int[] c, boolean selected) {
		Font f = game.font();
		int lift = selected ? 2 : 0;
		int x = c[0];
		int y = c[1] - lift;
		g.rect(x + 2, y + 2 + lift, c[2], c[3], 0x55000000);
		g.rect(x, y, c[2], c[3], selected ? 0xFFFFF6DE : 0xFFF0E2C4);
		g.rect(x, y, c[2], 2, def.rank.color);
		g.sprite(game.atlas().get("ui.pin"), x + c[2] / 2f - 3, y - 3, 1, Canvas.WHITE);
		if (selected) {
			g.frame(x - 1, y - 1, c[2] + 2, c[3] + 2, Colors.GOLD);
		}
		// rows: stars and rank, title, giver, up to four lines of goals (three with a material
		// reward under them), then exp and glimmers along the bottom
		f.draw(g, def.rank.starString(), x + 5, y + 4, Mth.lerpColor(def.rank.color, 0xFF000000, 0.25f));
		String rank = def.rank.label;
		f.draw(g, rank, x + c[2] - 5 - f.width(rank), y + 4, Mth.lerpColor(def.rank.color, 0xFF000000, 0.3f));
		f.draw(g, Hud.clip(f, def.title, c[2] - 10), x + 5, y + 14, 0xFF3A2618);
		String giver = def.giver.isEmpty() ? "" : "from " + (Npcs.exists(def.giver) ? Npcs.get(def.giver).name() : def.giver);
		f.draw(g, giver, x + 5, y + 24, 0xFF8A6A50);
		int ly = y + 35;
		String spoils = spoils(def);
		for (String line : goalLines(def, c[2] - 10, spoils.isEmpty() ? 4 : 3)) {
			f.draw(g, line, x + 5, ly, 0xFF4A3424);
			ly += 9;
		}
		if (!spoils.isEmpty()) {
			f.draw(g, Hud.clip(f, spoils, c[2] - 10), x + 5, y + 63, 0xFF2E7A5A);
		}
		String reward = "+" + def.exp + " exp  +" + def.glimmers + " glimmers";
		f.draw(g, reward, x + 5, y + 74, 0xFF8C5A10);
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
