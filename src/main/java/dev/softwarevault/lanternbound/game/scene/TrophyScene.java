package dev.softwarevault.lanternbound.game.scene;

import java.time.ZoneId;
import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.content.Trophies;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.util.Mth;

/**
 * The ledger beside the shelves at home: every trophy ever earned, the oldest first, each with
 * the day it happened and where. The one picked is held up to the light on the right.
 */
public final class TrophyScene extends Scene {
	private static final int INK = 0xFF3A2618;
	private static final int FAINT = 0xFF8A6A50;

	private int index;
	private int scroll;

	/** @param start which one to open the ledger at, counted from the oldest */
	public TrophyScene(Game game, int start) {
		super(game);
		this.index = Math.max(0, Math.min(start, list().size() - 1));
	}

	private List<SaveGame.Trophy> list() {
		return game.save().trophies;
	}

	@Override
	public void enter() {
		game.audio().play("page", 0.5f, 1f);
	}

	private int[] rect() {
		int w = Math.min(346, game.viewWidth() - 12);
		int h = Math.min(196, game.viewHeight() - 12);
		return new int[] {(game.viewWidth() - w) / 2, (game.viewHeight() - h) / 2, w, h};
	}

	private int rows() {
		return Math.max(4, (rect()[3] - 44) / 13);
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		Input in = game.input();
		if (age > 0.12f && (in.pressed(Button.BACK) || in.pressed(Button.INTERACT) || in.pressed(Button.CONFIRM))) {
			game.audio().play("page", 0.35f, 0.9f);
			close();
			return;
		}
		int n = list().size();
		if (n == 0) {
			return;
		}
		int before = index;
		if (in.repeat(Button.UP)) {
			index = (index + n - 1) % n;
		} else if (in.repeat(Button.DOWN)) {
			index = (index + 1) % n;
		}
		int[] r = rect();
		for (int i = 0; i < rows() && scroll + i < n; i++) {
			if (in.hover(r[0] + 10, r[1] + 26 + i * 13, 178, 13)) {
				index = scroll + i;
			}
		}
		if (index != before) {
			game.audio().play("tick", 0.3f, 1.1f);
		}
		scroll = Mth.clamp(scroll, Math.max(0, index - rows() + 1), index);
	}

	@Override
	public void render(Canvas g, float alpha) {
		Font f = game.font();
		int[] r = rect();
		List<SaveGame.Trophy> all = list();
		g.rect(0, 0, g.width(), g.height(), 0x88080612);
		game.ui().panel(g, r[0], r[1], r[2], r[3], Ui.Style.LIGHT);
		f.draw(g, "The Trophy Ledger", r[0] + 12, r[1] + 10, 0xFF8C5A10);
		String count = all.size() == 1 ? "1 trophy" : all.size() + " trophies";
		f.draw(g, count, r[0] + r[2] - 12 - f.width(count), r[1] + 10, FAINT);
		g.rect(r[0] + 10, r[1] + 21, r[2] - 20, 1, 0x60A08060);
		if (all.isEmpty()) {
			int y = r[1] + 34;
			for (String l : f.wrap("Nothing here yet. Rare drops, a first dragon, a first Kuudra, an S+ run, the biggest slayers "
					+ "and skills that reach 50 or 60 up in SkyBlock all get a place on the shelf.", r[2] - 28)) {
				f.draw(g, l, r[0] + 14, y, INK);
				y += Font.LINE;
			}
			return;
		}
		ZoneId zone = ZoneId.systemDefault();
		for (int i = 0; i < rows() && scroll + i < all.size(); i++) {
			SaveGame.Trophy t = all.get(scroll + i);
			int y = r[1] + 26 + i * 13;
			boolean sel = scroll + i == index;
			if (sel) {
				g.rect(r[0] + 10, y, 178, 12, 0x50D19B2C);
			}
			Sprite s = game.atlas().get("trophy." + t.icon());
			g.draw(s, r[0] + 19, y + 12);
			f.draw(g, Hud.clip(f, t.title(), 148), r[0] + 32, y + 2, sel ? 0xFF6A3A08 : INK);
		}
		if (all.size() > rows()) {
			// a thin rule down the side shows how far through the book this is
			int len = rows() * 13;
			int bar = Math.max(8, len * rows() / all.size());
			int at = (len - bar) * scroll / Math.max(1, all.size() - rows());
			g.rect(r[0] + 192, r[1] + 26, 1, len, 0x40A08060);
			g.rect(r[0] + 191, r[1] + 26 + at, 3, bar, 0x90A08060);
		}
		SaveGame.Trophy t = all.get(Math.min(index, all.size() - 1));
		int cx = r[0] + 200 + (r[2] - 200 - 12) / 2;
		int cw = r[2] - 200 - 14;
		int base = r[1] + 92;
		// a little plinth with the light on it
		g.rect(cx - 34, r[1] + 30, 68, 70, 0xFF2C2140);
		g.frame(cx - 34, r[1] + 30, 68, 70, 0xFF6A4A30);
		for (int i = 0; i < 4; i++) {
			g.rect(cx - 7 - i * 6, r[1] + 31 + i * 14, 14 + i * 12, base - r[1] - 33 - i * 14, 0x10FFE9A8);
		}
		g.rect(cx - 22, base - 2, 44, 3, 0xFFB4824A);
		g.rect(cx - 22, base + 1, 44, 6, 0xFF7C4A2C);
		Sprite big = game.atlas().get("trophy." + t.icon());
		g.sprite(big, cx - big.ox() * 3, base - 3 - big.oy() * 3, 3, Canvas.WHITE);
		float shine = game.time() % 2.4f;
		if (shine < 0.5f) {
			int px = cx + 10;
			int py = r[1] + 48;
			int len = shine < 0.25f ? 2 : 1;
			g.rect(px - len, py, len * 2 + 1, 1, Colors.WHITE);
			g.rect(px, py - len, 1, len * 2 + 1, Colors.WHITE);
		}
		int y = r[1] + 108;
		for (String l : f.wrap(t.title(), cw)) {
			f.draw(g, l, cx - f.width(l) / 2f, y, 0xFF6A3A08);
			y += Font.LINE;
		}
		y += 2;
		String when = Trophies.date(t.when(), zone);
		f.draw(g, when, cx - f.width(when) / 2f, y, INK);
		y += Font.LINE;
		if (!t.where().isEmpty()) {
			for (String l : f.wrap(t.where(), cw)) {
				f.draw(g, l, cx - f.width(l) / 2f, y, FAINT);
				y += 10;
			}
		}
		String hint = game.input().key(Button.BACK) + " to close";
		f.draw(g, hint, r[0] + r[2] - 12 - f.width(hint), r[1] + r[3] - 14, FAINT);
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
