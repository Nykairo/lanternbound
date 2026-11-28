package dev.softwarevault.lanternbound.game.scene;

import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;

/** A wooden sign or a note, read on a piece of parchment. "|" starts a new line. */
public final class SignScene extends Scene {
	private final String text;
	private List<String> lines;

	public SignScene(Game game, String text) {
		super(game);
		this.text = text.replace(" | ", "\n").replace("|", "\n");
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		Input in = game.input();
		if (age > 0.15f && (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.pressed(Button.BACK) || in.clicked())) {
			game.audio().play("page", 0.35f, 0.9f);
			close();
		}
	}

	@Override
	public void render(Canvas g, float alpha) {
		Font f = game.font();
		if (lines == null) {
			lines = f.wrap(text, 196);
		}
		int w = 216;
		int h = 24 + lines.size() * Font.LINE;
		int x = (g.width() - w) / 2;
		int y = (g.height() - h) / 2 - 10;
		g.rect(0, 0, g.width(), g.height(), 0x66000000);
		game.ui().panel(g, x, y, w, h, Ui.Style.LIGHT);
		int ly = y + 12;
		for (String l : lines) {
			f.rich(g, l, x + (w - f.width(l)) / 2f, ly, 0xFF3A2618, Integer.MAX_VALUE, game.time(), false);
			ly += Font.LINE;
		}
	}
}
