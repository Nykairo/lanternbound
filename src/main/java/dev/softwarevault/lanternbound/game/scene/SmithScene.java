package dev.softwarevault.lanternbound.game.scene;

import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.data.ItemDef;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.util.Mth;

/** Garran's forge: patrol materials and glimmers become gear. */
public final class SmithScene extends Scene {
	private final List<Items.Recipe> recipes = Items.recipes();
	private final ListCursor cursor = new ListCursor();
	private String message = "";
	private float messageTime;
	private float hammer;

	public SmithScene(Game game) {
		super(game);
	}

	@Override
	public void enter() {
		game.audio().play("forge", 0.5f, 1f);
	}

	private boolean canMake(Items.Recipe r) {
		SaveGame.Hero h = game.save().hero;
		if (h.glimmers < r.glimmers()) {
			return false;
		}
		for (Map.Entry<String, Integer> e : r.materials().entrySet()) {
			if (h.count(e.getKey()) < e.getValue()) {
				return false;
			}
		}
		return true;
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		messageTime -= dt;
		hammer = Math.max(0, hammer - dt * 3);
		Input in = game.input();
		if (in.pressed(Button.BACK)) {
			game.audio().play("back", 0.4f, 1f);
			close();
			return;
		}
		int[] r = rect();
		boolean hit = cursor.tick(game, recipes.size(), rows(), r[0] + 8, r[1] + 26, 172, 13);
		if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || hit) {
			Items.Recipe rec = recipes.get(cursor.index);
			if (!canMake(rec)) {
				say("You're missing something.");
				game.audio().play("deny", 0.4f, 1f);
				return;
			}
			SaveGame.Hero h = game.save().hero;
			h.glimmers -= rec.glimmers();
			for (Map.Entry<String, Integer> e : rec.materials().entrySet()) {
				h.give(e.getKey(), -e.getValue());
			}
			h.give(rec.result(), 1);
			game.save().stats.add("crafted", 1);
			game.core.markDirty();
			hammer = 1;
			game.audio().play("anvil", 0.7f, 1f);
			say("Garran hands you a new " + Items.get(rec.result()).name() + ".");
		}
	}

	private void say(String text) {
		message = text;
		messageTime = 2.5f;
	}

	private int rows() {
		return Math.max(4, (rect()[3] - 44) / 13);
	}

	private int[] rect() {
		int w = Math.min(340, game.viewWidth() - 12);
		int h = Math.min(210, game.viewHeight() - 12);
		return new int[] {(game.viewWidth() - w) / 2, (game.viewHeight() - h) / 2, w, h};
	}

	@Override
	public void render(Canvas g, float alpha) {
		Ui ui = game.ui();
		Font f = game.font();
		int[] r = rect();
		SaveGame.Hero h = game.save().hero;
		g.rect(0, 0, g.width(), g.height(), 0x88080612);
		ui.panel(g, r[0], r[1], r[2], r[3], Ui.Style.NORMAL);
		f.shadow(g, "Garran's Forge", r[0] + 10, r[1] + 8, Colors.GOLD_LIGHT);
		String money = h.glimmers + " glimmers";
		f.draw(g, money, r[0] + r[2] - 10 - f.width(money), r[1] + 8, Colors.GOLD);
		int first = cursor.scroll;
		for (int i = 0; i < rows() && first + i < recipes.size(); i++) {
			Items.Recipe rec = recipes.get(first + i);
			ItemDef d = Items.get(rec.result());
			int y = r[1] + 26 + i * 13;
			boolean sel = first + i == cursor.index;
			if (sel) {
				game.ui().chosen(g, r[0] + 8, y, 172, 12);
			}
			g.sprite(game.atlas().get(d.icon()), r[0] + 10, y - 2, 1, Canvas.WHITE);
			boolean ok = canMake(rec);
			f.shadow(g, Hud.clip(f, d.name(), 108), r[0] + 28, y + 2, sel ? Colors.GOLD_LIGHT : ok ? Colors.TEXT : Colors.TEXT_FAINT);
			String lv = d.level() > 1 ? "Lv " + d.level() : "";
			f.draw(g, lv, r[0] + 176 - f.width(lv), y + 2, d.level() > h.level ? Colors.ORANGE : Colors.TEXT_DIM);
			Gear.mark(g, h, d, r[0] + 176 - f.width(lv), y + 2);
		}
		Items.Recipe rec = recipes.get(cursor.index);
		ItemDef d = Items.get(rec.result());
		int dx = r[0] + 192;
		int dy = r[1] + 28;
		int dw = r[0] + r[2] - dx - 10;
		int shake = hammer > 0 ? Math.round((float) Math.sin(hammer * 40) * 2) : 0;
		g.sprite(game.atlas().get(d.icon()), dx + shake, dy, 2, Canvas.WHITE);
		f.shadow(g, Hud.clip(f, d.name(), dw - 38), dx + 38, dy + 2, Colors.GOLD_LIGHT);
		f.draw(g, "You have " + h.count(d.id()), dx + 38, dy + 13, Colors.TEXT_FAINT);
		int ly = dy + 38;
		ly += Gear.draw(g, f, h, d, dx, ly, dw);
		f.draw(g, "Needs:", dx, ly, Colors.GOLD);
		ly += 11;
		f.draw(g, rec.glimmers() + " glimmers", dx + 6, ly, h.glimmers >= rec.glimmers() ? Colors.TEXT : Colors.RED_LIGHT);
		ly += 10;
		for (Map.Entry<String, Integer> e : rec.materials().entrySet()) {
			int have = h.count(e.getKey());
			String t = Items.get(e.getKey()).name() + " " + have + "/" + e.getValue();
			f.draw(g, t, dx + 6, ly, have >= e.getValue() ? Colors.TEXT : Colors.RED_LIGHT);
			ly += 10;
		}
		ly += 3;
		for (String l : f.wrap(d.desc(), dw)) {
			if (ly > r[1] + r[3] - 24) {
				break;
			}
			f.draw(g, l, dx, ly, Colors.TEXT_DIM);
			ly += 10;
		}
		String note = "Patrols drop the materials.";
		int shade = Colors.TEXT_FAINT;
		for (Map.Entry<String, Integer> e : rec.materials().entrySet()) {
			if (h.count(e.getKey()) < e.getValue()) {
				note = Items.get(e.getKey()).name() + ": " + Gear.source(game.save(), e.getKey());
				shade = Colors.TEXT_DIM;
				break;
			}
		}
		f.draw(g, note, r[0] + 10, r[1] + r[3] - 13, shade);
		if (messageTime > 0) {
			f.centered(g, message, g.width() / 2f, r[1] + r[3] + 4, Mth.withAlpha(Colors.GOLD_LIGHT, Math.min(1, messageTime)));
		}
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
