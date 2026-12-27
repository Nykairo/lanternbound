package dev.softwarevault.lanternbound.game.scene;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.combat.HeroStats;
import dev.softwarevault.lanternbound.game.data.ItemDef;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.util.Mth;

/** What a fight was worth: loot ticking in one line at a time, then the experience bar. */
public final class ResultsScene extends Scene {
	private final String title;
	private final String sub;
	private final long exp;
	private final List<Map.Entry<String, Integer>> loot;
	private final boolean good;
	private final Runnable onClose;
	private final int startLevel;
	private final float startFrac;
	private final int endLevel;
	private final float endFrac;
	private float shownLevel;
	private boolean closing;

	public ResultsScene(Game game, String title, String sub, long exp, Map<String, Integer> loot, boolean good, Runnable onClose) {
		super(game);
		this.title = title;
		this.sub = sub;
		this.exp = exp;
		this.loot = new ArrayList<>(loot.entrySet());
		this.good = good;
		this.onClose = onClose;
		var hero = game.save().hero;
		startLevel = hero.level;
		startFrac = frac(hero.level, hero.exp);
		game.giveExp(exp);
		endLevel = hero.level;
		endFrac = frac(hero.level, hero.exp);
		shownLevel = startLevel + startFrac;
	}

	/** True for a win, false for "knocked out". */
	public boolean good() {
		return good;
	}

	private static float frac(int level, long exp) {
		return level >= HeroStats.MAX_LEVEL ? 1f : exp / (float) HeroStats.expToNext(level);
	}

	private float lootDone() {
		return 0.5f + loot.size() * 0.14f;
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		float target = endLevel + endFrac;
		if (age > lootDone() && shownLevel < target) {
			int before = (int) shownLevel;
			shownLevel = Math.min(target, shownLevel + dt * 1.2f);
			if ((int) shownLevel > before) {
				game.audio().play("level_up", 0.7f, 1f);
			}
		}
		Input in = game.input();
		if (age > 0.6f && !closing && (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.pressed(Button.BACK) || in.clicked())) {
			if (age < lootDone() || shownLevel < target) {
				age = lootDone() + 10;
				shownLevel = target;
				return;
			}
			closing = true;
			close();
			onClose.run();
		}
	}

	/** From one find to the next. */
	private static final int ROW = 14;

	/** The right button is the dodge, and nobody means to leave with the last one of a fight. */
	@Override
	public boolean rightClickLeaves() {
		return false;
	}

	@Override
	public void render(Canvas g, float alpha) {
		Font f = game.font();
		Ui ui = game.ui();
		g.rect(0, 0, g.width(), g.height(), Mth.withAlpha(0xFF07050F, Math.min(0.75f, age * 2)));
		int w = 210;
		int rows = Math.max(1, loot.size());
		int h = 72 + Math.min(rows, 8) * ROW + (loot.size() > 8 ? 10 : 0);
		int x = (g.width() - w) / 2;
		int y = (g.height() - h) / 2 + Math.round((1 - Mth.easeOutCubic(Math.min(1, age * 3))) * 16);
		ui.panel(g, x, y, w, h, good ? Ui.Style.GOLD : Ui.Style.NORMAL);
		f.centered(g, title, x + w / 2f, y + 8, good ? Colors.GOLD_LIGHT : Colors.RED_LIGHT);
		f.centered(g, sub, x + w / 2f, y + 19, Colors.TEXT_DIM);

		int ly = y + 36;
		if (loot.isEmpty()) {
			f.centered(g, "Nothing picked up", x + w / 2f, ly, Colors.TEXT_FAINT);
		}
		for (int i = 0; i < Math.min(loot.size(), 8); i++) {
			float appear = (age - 0.5f - i * 0.14f) / 0.14f;
			if (appear <= 0) {
				break;
			}
			var e = loot.get(i);
			int a = Math.round(255 * Math.min(1, appear));
			String id = e.getKey();
			String name = id.equals("glimmers") ? "Glimmers" : Items.exists(id) ? Items.get(id).name() : id;
			String icon = id.equals("glimmers") ? "ui.icon.glimmer" : Items.exists(id) ? Items.get(id).icon() : "ui.missing";
			ui.centered(g, icon, x + 23, ly + 4, (a << 24) | 0xFFFFFF);
			f.shadow(g, name, x + 34, ly, (a << 24) | (Colors.TEXT & 0xFFFFFF));
			String n = "x" + e.getValue();
			f.shadow(g, n, x + w - 16 - f.width(n), ly, (a << 24) | (Colors.GOLD_LIGHT & 0xFFFFFF));
			ly += ROW;
		}
		if (loot.size() > 8) {
			f.draw(g, "and " + (loot.size() - 8) + " more", x + 34, ly, Colors.TEXT_FAINT);
		}
		int by = y + h - 24;
		int lvl = (int) shownLevel;
		float frac = shownLevel - lvl;
		if (lvl >= HeroStats.MAX_LEVEL) {
			frac = 1;
		}
		f.shadow(g, "Lv " + Math.min(lvl, HeroStats.MAX_LEVEL), x + 12, by, Colors.GOLD_LIGHT);
		String gain = "+" + Mth.group(exp) + " exp";
		// the bar takes what the number leaves
		ui.bar(g, x + 44, by + 2, Math.min(w - 100, w - 44 - 12 - f.width(gain) - 8), 4, frac, Colors.GOLD, 0xFF241A12);
		f.draw(g, gain, x + w - 12 - f.width(gain), by, exp > 0 ? Colors.GOLD : Colors.TEXT_FAINT);
		if (endLevel > startLevel && shownLevel >= endLevel) {
			float p = 0.5f + 0.5f * (float) Math.sin(game.time() * 6);
			f.centered(g, "Level up!", x + w / 2f, by - 12, Mth.lerpColor(Colors.GOLD, Colors.GOLD_LIGHT, p));
		}
		if (age > lootDone()) {
			String key = game.input().key(Button.CONFIRM);
			ui.hint(g, x + w - ui.hintWidth(key, "Continue") - 8, y + h + 4, key, "Continue");
		}
	}
}
