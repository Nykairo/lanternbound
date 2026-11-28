package dev.softwarevault.lanternbound.game.scene;

import java.util.List;
import java.util.function.IntConsumer;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input.Button;

/** A small pop-up list of options. Escape closes it without picking anything. */
public final class ChoiceScene extends Scene {
	private final String title;
	private final MenuList menu;

	public ChoiceScene(Game game, String title, List<String> options, IntConsumer onPick) {
		super(game);
		this.title = title;
		this.menu = new MenuList(game);
		for (int i = 0; i < options.size(); i++) {
			int pick = i;
			menu.add(options.get(i), () -> {
				close();
				onPick.accept(pick);
			});
		}
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		if (game.input().pressed(Button.BACK)) {
			game.audio().play("back", 0.4f, 1f);
			close();
			return;
		}
		menu.tick();
	}

	@Override
	public void render(Canvas g, float alpha) {
		int w = 40;
		for (MenuList.Entry e : menu.entries) {
			w = Math.max(w, game.font().width(e.label()) + 34);
		}
		w = Math.max(w, game.font().width(title) + 24);
		int h = menu.height() + 26;
		int x = (g.width() - w) / 2;
		int y = (g.height() - h) / 2;
		g.rect(0, 0, g.width(), g.height(), 0x66000000);
		game.ui().panel(g, x, y, w, h, Ui.Style.NORMAL);
		game.font().shadow(g, title, x + 10, y + 7, Colors.GOLD_LIGHT);
		menu.x = x + 6;
		menu.y = y + 21;
		menu.w = w - 12;
		menu.render(g);
	}
}
