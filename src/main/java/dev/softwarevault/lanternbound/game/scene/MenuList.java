package dev.softwarevault.lanternbound.game.scene;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;

/** A vertical list of choices with keyboard and mouse handling, shared by the menus. */
final class MenuList {
	record Entry(String label, String detail, boolean enabled, Runnable action) {
	}

	private final Game game;
	final List<Entry> entries = new ArrayList<>();
	int index;
	int x;
	int y;
	int w;
	int rowH = 14;

	MenuList(Game game) {
		this.game = game;
	}

	MenuList add(String label, Runnable action) {
		entries.add(new Entry(label, "", true, action));
		return this;
	}

	MenuList add(String label, String detail, boolean enabled, Runnable action) {
		entries.add(new Entry(label, detail, enabled, action));
		return this;
	}

	/** Handles input; returns true if an entry was activated. */
	boolean tick() {
		if (entries.isEmpty()) {
			return false;
		}
		Input in = game.input();
		if (in.repeat(Button.UP)) {
			index = (index + entries.size() - 1) % entries.size();
			game.audio().play("tick", 0.3f, 1.1f);
		} else if (in.repeat(Button.DOWN)) {
			index = (index + 1) % entries.size();
			game.audio().play("tick", 0.3f, 1.1f);
		}
		for (int i = 0; i < entries.size(); i++) {
			if (in.mouseIn(x, y + i * rowH, w, rowH) && index != i) {
				index = i;
				game.audio().play("tick", 0.25f, 1.1f);
			}
		}
		boolean click = in.clicked() && in.mouseIn(x, y, w, entries.size() * rowH);
		if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || click) {
			Entry e = entries.get(index);
			if (e.enabled()) {
				game.audio().play("select", 0.5f, 1f);
				e.action().run();
				return true;
			}
			game.audio().play("deny", 0.4f, 1f);
		}
		return false;
	}

	void render(Canvas g) {
		Font f = game.font();
		for (int i = 0; i < entries.size(); i++) {
			Entry e = entries.get(i);
			int ry = y + i * rowH;
			boolean sel = i == index;
			if (sel) {
				g.rect(x, ry, w, rowH - 2, 0x40F6B93B);
				game.ui().cursor(g, x + 3, ry + 2, game.time());
			}
			int color = !e.enabled() ? Colors.TEXT_FAINT : sel ? Colors.GOLD_LIGHT : Colors.TEXT;
			f.shadow(g, e.label(), x + 15, ry + 2, color);
			if (!e.detail().isEmpty()) {
				f.draw(g, e.detail(), x + w - 6 - f.width(e.detail()), ry + 2, sel ? Colors.TEXT : Colors.TEXT_DIM);
			}
		}
	}

	int height() {
		return entries.size() * rowH;
	}
}
