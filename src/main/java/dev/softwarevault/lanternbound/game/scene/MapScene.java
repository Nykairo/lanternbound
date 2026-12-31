package dev.softwarevault.lanternbound.game.scene;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.content.Leads;
import dev.softwarevault.lanternbound.game.content.Sagas;
import dev.softwarevault.lanternbound.game.content.Secrets;
import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.QuestState;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.story.StoryHost;
import dev.softwarevault.lanternbound.game.util.Mth;

/**
 * The painted world map. Places you know the way to can be travelled to straight away.
 * There are two paintings: the sky with its isles, and the Night Road under the world,
 * laid out like the face of a clock.
 */
public final class MapScene extends Scene {
	static final String[] PAGE_NAMES = {"The Sky", "The Night Road"};
	private static final String[] PAINTINGS = {"map.world", "map.night"};

	private final WorldScene world;
	private final List<RegionDef> known = new ArrayList<>();
	private int index;
	private int page;

	public MapScene(Game game, WorldScene world) {
		super(game);
		this.world = world;
		for (Leads.Lead l : Leads.all(game.save(), world.story())) {
			leads.add(l.region());
		}
		RegionDef here = world.region();
		page = here.page() < 0 ? 1 : here.page();
		if (!pageKnown(page)) {
			page = 0;
		}
		fill();
	}

	private boolean isKnown(RegionDef r) {
		SaveGame s = game.save();
		return s.world.unlocked.contains(r.id()) || s.world.visited.contains(r.id());
	}

	private boolean pageKnown(int p) {
		for (RegionDef r : Regions.onPage(p)) {
			if (isKnown(r)) {
				return true;
			}
		}
		return false;
	}

	/** True when both paintings have somewhere on them you know, so there is a page to turn to. */
	public boolean canTurn() {
		return pageKnown(0) && pageKnown(1);
	}

	public int page() {
		return page;
	}

	private void fill() {
		known.clear();
		index = 0;
		String here = world.region().shownAs();
		for (RegionDef r : Regions.onPage(page)) {
			if (isKnown(r)) {
				known.add(r);
				if (r.id().equals(here)) {
					index = known.size() - 1;
				}
			}
		}
	}

	/** Turns to the other painting. */
	public void turn() {
		if (!canTurn()) {
			return;
		}
		page = 1 - page;
		fill();
		game.audio().play("page", 0.5f, 1f);
	}

	@Override
	public void enter() {
		game.audio().play("map", 0.5f, 1f);
	}

	/** The card under the painting that tells you about the place under the cursor. */
	private static final int CARD_H = 44;

	/**
	 * Where the painting goes, as {x, y, scale}: as big as whole pixels allow while leaving
	 * room for its frame and the card underneath.
	 */
	static int[] layout(int w, int h) {
		int scale = Math.max(1, Math.min((w - 12) / 320, (h - 60) / 180));
		int mw = 320 * scale;
		int mh = 180 * scale;
		int x = (w - mw) / 2;
		int y = Math.max(5, (h - (mh + 6 + 3 + CARD_H)) / 2 + 3);
		return new int[] {x, y, scale};
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		Input in = game.input();
		if (in.pressed(Button.BACK) || in.pressed(Button.MAP)) {
			game.audio().play("back", 0.4f, 1f);
			close();
			return;
		}
		if (canTurn()) {
			int[] t = turnHint();
			if (in.pressed(Button.MENU) || in.clicked() && in.mouseIn(t[0] - 2, t[1] - 2, t[2] + 4, 14)) {
				turn();
				return;
			}
		}
		if (known.isEmpty()) {
			return;
		}
		int dx = in.repeat(Button.LEFT) ? -1 : in.repeat(Button.RIGHT) ? 1 : 0;
		int dy = in.repeat(Button.UP) ? -1 : in.repeat(Button.DOWN) ? 1 : 0;
		if (dx != 0 || dy != 0) {
			step(dx, dy);
		}
		int[] o = layout(game.viewWidth(), game.viewHeight());
		int ox = o[0];
		int oy = o[1];
		int scale = o[2];
		boolean hit = false;
		for (int i = 0; i < known.size(); i++) {
			RegionDef r = known.get(i);
			if (in.hover(ox + (r.mapX() - 8) * scale, oy + (r.mapY() - 8) * scale, 16 * scale, 16 * scale)) {
				index = i;
				hit = true;
			}
		}
		if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.clicked() && hit) {
			RegionDef target = known.get(index);
			if (target.id().equals(world.region().id())) {
				close();
				return;
			}
			game.audio().play("travel", 0.6f, 1f);
			close();
			world.travel(target.id(), "start");
		}
	}

	/** Where the way to the other painting sits, at the end of the card's second line: {x, y, width}. */
	private int[] turnHint() {
		int[] o = layout(game.viewWidth(), game.viewHeight());
		int w = game.ui().hintWidth(game.input().key(Button.MENU), PAGE_NAMES[1 - page]);
		return new int[] {o[0] + 320 * o[2] + 3 - 9 - w, o[1] + 180 * o[2] + 6 + 17, w};
	}

	/** Moves the cursor to the closest known place in roughly that direction. */
	private void step(int dx, int dy) {
		RegionDef cur = known.get(index);
		int best = -1;
		double bestScore = Double.MAX_VALUE;
		for (int i = 0; i < known.size(); i++) {
			if (i == index) {
				continue;
			}
			RegionDef r = known.get(i);
			double vx = r.mapX() - cur.mapX();
			double vy = r.mapY() - cur.mapY();
			double along = vx * dx + vy * dy;
			if (along <= 0) {
				continue;
			}
			double across = Math.abs(vx * dy - vy * dx);
			double score = along + across * 2;
			if (score < bestScore) {
				bestScore = score;
				best = i;
			}
		}
		if (best >= 0) {
			index = best;
			game.audio().play("tick", 0.3f, 1.1f);
		}
	}

	/** Odile kept this one burning when every other lantern in the sky went out. */
	private static final String NEVER_DARK = "hearthstead";

	private boolean lit(SaveGame s, RegionDef r) {
		if (r.id().equals(NEVER_DARK) || s.world.flags.contains("lit." + r.id())) {
			return true;
		}
		for (BossDef b : Bosses.all()) {
			if (b.region().equals(r.id()) && s.world.flags.contains("boss." + b.id())) {
				return true;
			}
		}
		return false;
	}

	/** Where somebody has a "!" over their head; looked up once, when the map is unrolled. */
	private final Set<String> leads = new HashSet<>();

	private boolean questHere(SaveGame s, RegionDef r) {
		if (leads.contains(r.id())) {
			return true;
		}
		for (QuestState q : s.quests.active) {
			QuestDef d = game.core.quests.get(q.id);
			if (d != null && d.type == QuestDef.Type.STORY && d.region.equals(r.id())) {
				return true;
			}
		}
		return false;
	}

	@Override
	public void render(Canvas g, float alpha) {
		SaveGame s = game.save();
		Font f = game.font();
		Ui ui = game.ui();
		night(g);
		int[] o = layout(g.width(), g.height());
		int scale = o[2];
		int mw = 320 * scale;
		int mh = 180 * scale;
		ui.panel(g, o[0] - 3, o[1] - 3, mw + 6, mh + 6, Ui.Style.DARK);
		Sprite map = game.atlas().get(PAINTINGS[page]);
		g.sprite(map, o[0], o[1], scale, Canvas.WHITE);
		if (page == 1) {
			hand(g, s, o, scale);
		}
		// fog over places you haven't found yet
		for (RegionDef r : Regions.onPage(page)) {
			if (r.id().equals(FORGOTTEN)) {
				forgotten(g, s, r, o, scale);
			} else if (!known.contains(r)) {
				Sprite fog = game.atlas().get("map.fog");
				g.sprite(fog, o[0] + (r.mapX() - fog.w() / 2f) * scale, o[1] + (r.mapY() - fog.h() / 2f) * scale, scale, 0xF0FFFFFF);
			}
		}
		for (int i = 0; i < known.size(); i++) {
			RegionDef r = known.get(i);
			float px = o[0] + r.mapX() * scale;
			float py = o[1] + r.mapY() * scale;
			boolean litHere = lit(s, r);
			Sprite node = game.atlas().get(litHere ? "map.node_lit" : "map.node");
			g.sprite(node, px - node.w() * scale / 2f, py - node.h() * scale / 2f, scale, Canvas.WHITE);
			if (litHere) {
				float glow = 0.5f + 0.5f * (float) Math.sin(game.time() * 2 + i);
				g.rect(px - scale, py - 6 * scale, 2 * scale, scale, Mth.withAlpha(0xFFFFE07A, glow));
			}
			if (questHere(s, r)) {
				float bob = (float) Math.sin(game.time() * 4) * scale;
				g.sprite(game.atlas().get("ui.mark"), px + 3 * scale, py - 12 * scale + bob, scale, Canvas.WHITE);
			}
			if (r.id().equals(world.region().shownAs())) {
				String frame = "idled" + ((int) (game.time() * 2) % 2);
				// keep the little wanderer's head inside the painting, even on the top islands
				float feet = Math.max(py + 2 * scale, o[1] + 25 * scale);
				dev.softwarevault.lanternbound.game.entity.Hero.paint(g, game, s.hero.look, frame, px - 7 * scale, feet, scale, 255, 0);
			}
			if (!Sagas.marks(s, world.story(), r.id()).isEmpty()) {
				// beside the lantern, or beside the little wanderer when that's where they stand
				Sprite word = game.atlas().get("ui.mark_tale");
				float bob = (float) Math.sin(game.time() * 3 + i) * scale * 0.6f;
				float aside = r.id().equals(world.region().shownAs()) ? 13 : 2;
				g.sprite(word, px - (word.w() + aside) * scale, Math.max(py - 13 * scale + bob, o[1] + scale), scale, Canvas.WHITE);
			}
		}
		if (known.isEmpty()) {
			return;
		}
		RegionDef sel = known.get(index);
		float sx = o[0] + sel.mapX() * scale;
		float sy = o[1] + sel.mapY() * scale;
		float pulse = (float) Math.sin(game.time() * 5) * scale;
		g.frame(sx - 9 * scale - pulse, sy - 9 * scale - pulse, 18 * scale + pulse * 2, 18 * scale + pulse * 2, Colors.GOLD_LIGHT);
		tag(g, sel, sx, sy, o, scale);
		card(g, s, sel, o[0] - 3, o[1] + mh + 6, mw + 6);
	}

	/** The isle that isn't on the painting. */
	private static final String FORGOTTEN = "wickby";

	/** Nothing at all, for as long as nobody knows; then a bit of fog with a shape in it, and at last an isle. */
	private void forgotten(Canvas g, SaveGame s, RegionDef r, int[] o, int scale) {
		if (known.contains(r)) {
			Sprite isle = game.atlas().get(lit(s, r) ? "map.forgotten" : "map.forgotten.grey");
			g.sprite(isle, o[0] + (r.mapX() - isle.ox()) * scale, o[1] + (r.mapY() - isle.oy()) * scale, scale, Canvas.WHITE);
		} else if (Sagas.done(s, "t_wick_3")) {
			Sprite fog = game.atlas().get("map.fog");
			float breath = 0.55f + 0.2f * (float) Math.sin(game.time() * 0.8f);
			g.sprite(fog, o[0] + (r.mapX() - fog.w() / 2f) * scale, o[1] + (r.mapY() - fog.h() / 2f) * scale, scale, Mth.withAlpha(0xFFD8D4E4, breath));
		}
	}

	/** Who would like a word with the hero there, as "Tamsin and Quill", or "" for nobody. */
	private String waiting(SaveGame s, RegionDef r) {
		List<String> names = new ArrayList<>();
		for (String who : Sagas.marks(s, world.story(), r.id())) {
			names.add(StoryHost.nameOf(s, who));
		}
		if (names.isEmpty()) {
			return "";
		}
		String last = names.remove(names.size() - 1);
		return names.isEmpty() ? last : String.join(", ", names) + " and " + last;
	}

	/**
	 * The hand of the night clock, pointing at the latest hour you have reached. The clock
	 * only has one hand: under the world, nobody counts minutes.
	 */
	private void hand(Canvas g, SaveGame s, int[] o, int scale) {
		int hour = Math.max(0, Math.min(12, s.world.chapter - dev.softwarevault.lanternbound.game.story.Chapters.NIGHT + 1));
		if (s.world.flags.contains("morning")) {
			hour = 12;
		}
		if (hour <= 0) {
			return;
		}
		Sprite h = game.atlas().get("map.hand." + (hour % 12));
		g.sprite(h, o[0] + (160 - h.ox()) * scale, o[1] + (94 - h.oy()) * scale, scale, Canvas.WHITE);
	}

	/** A dark sky with a few faint stars, so the painting doesn't float in plain black. */
	private void night(Canvas g) {
		g.rect(0, 0, g.width(), g.height(), 0xFF0B0814);
		for (int i = 0; i < 70; i++) {
			int x = (int) (((Math.sin(i * 91.7) * 43758.5453) % 1 + 1) % 1 * g.width());
			int y = (int) (((Math.sin(i * 17.3) * 24634.6345) % 1 + 1) % 1 * g.height());
			float tw = 0.5f + 0.5f * (float) Math.sin(game.time() * (0.7f + i % 4 * 0.3f) + i);
			g.rect(x, y, 1, 1, Mth.withAlpha(0xFFB8A8E0, 0.15f + tw * 0.3f));
		}
	}

	/** The little prompt by the chosen place, like the ones over people in the world. */
	private void tag(Canvas g, RegionDef sel, float sx, float sy, int[] o, int scale) {
		Ui ui = game.ui();
		Font f = game.font();
		boolean here = sel.id().equals(world.region().id());
		String key = game.input().key(Button.CONFIRM);
		int w = here ? f.width("You are here") : ui.hintWidth(key, "Travel");
		float tx = Mth.clamp(Math.round(sx - w / 2f), o[0] + 3, o[0] + 320 * scale - w - 3);
		float ty = sy + 12 * scale;
		if (ty + 12 > o[1] + 180 * scale - 2) {
			ty = sy - 12 * scale - 11; // no room below, so above
		}
		ty = Math.round(ty);
		g.rect(tx - 3, ty - 2, w + 6, 13, 0xC0120D1C);
		if (here) {
			f.shadow(g, "You are here", tx, ty + 1, Colors.GOLD_LIGHT);
		} else {
			ui.hint(g, tx, ty, key, "Travel");
		}
	}

	private void card(Canvas g, SaveGame s, RegionDef sel, int x, int y, int w) {
		Ui ui = game.ui();
		Font f = game.font();
		ui.panel(g, x, y, w, CARD_H, Ui.Style.DARK);
		int left = x + 9;
		int right = x + w - 9;

		String lantern;
		int lanternColor;
		if (lit(s, sel)) {
			lantern = sel.id().equals(NEVER_DARK) ? "Never went out" : "Lantern relit";
			lanternColor = Colors.GOLD;
		} else if (s.coop != null && s.coop.sharedFlags.contains("lit." + sel.id()) && !s.coop.partnerName.isEmpty()) {
			lantern = s.coop.partnerName + " relit theirs";
			lanternColor = Colors.TEAL;
		} else {
			lantern = "Lantern dark";
			lanternColor = Colors.TEXT_FAINT;
		}
		lantern = Hud.clip(f, lantern, w / 2 - 12);
		f.draw(g, lantern, right - f.width(lantern), y + 7, lanternColor);
		f.shadow(g, Hud.clip(f, sel.name(), right - left - f.width(lantern) - 10), left, y + 7, Colors.GOLD_LIGHT);

		int room = right - left;
		if (canTurn()) {
			int[] t = turnHint();
			ui.hint(g, t[0], t[1], game.input().key(Button.MENU), PAGE_NAMES[1 - page]);
			room -= t[2] + 10;
		}
		String waits = waiting(s, sel);
		boolean post = waits.isEmpty() && sel.id().equals("lanternvale") && s.world.flags.contains("goose.over") && !world.story().flag("daily.post");
		f.draw(g, Hud.clip(f, post ? "Duchess has a letter for you." : waits.isEmpty() ? sel.tagline() : "Somebody would like a word: " + waits, room), left, y + 18,
				waits.isEmpty() && !post ? Colors.TEXT_DIM : 0xFFFFF1D0);

		String lvl = sel.level() <= 0 ? "Grows with you" : "Suggested level " + sel.level();
		f.draw(g, lvl, right - f.width(lvl), y + 30, s.hero.level >= sel.level() ? Colors.TEXT : Colors.ORANGE);
		int used = f.width(lvl) + 10;
		// once you've been somewhere, the card owns up to the secret hidden there
		List<Secrets.Secret> secrets = Secrets.in(sel.id());
		if (!secrets.isEmpty() && s.world.visited.contains(sel.id())) {
			int got = 0;
			for (Secrets.Secret sec : secrets) {
				got += s.world.flags.contains(sec.flag()) ? 1 : 0;
			}
			String mark = (got == secrets.size() ? "\u2605" : "\u2606") + " secret" + (secrets.size() > 1 ? " " + got + "/" + secrets.size() : "");
			f.draw(g, mark, right - used - f.width(mark), y + 30, got == secrets.size() ? Colors.GOLD : Colors.TEXT_FAINT);
			used += f.width(mark) + 10;
		}
		StringBuilder isl = new StringBuilder();
		for (Island island : sel.islands()) {
			if (isl.length() > 0) {
				isl.append(", ");
			}
			isl.append(island.label);
		}
		if (isl.length() > 0) {
			f.draw(g, Hud.clip(f, "Echoes of: " + isl, right - left - used), left, y + 30, Colors.TEAL);
		}
	}

	@Override
	public boolean opaque() {
		return true; // it paints the whole screen, so the world below needn't be drawn at all
	}
}
