package dev.softwarevault.lanternbound.game.scene;

import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;

/** A small yes/no question. "No" is picked by default so nothing happens by accident. */
public final class ConfirmScene extends Scene {
	private final String question;
	private final String yes;
	private final String no;
	private final Runnable onYes;
	private int choice = 1;
	private List<String> lines;

	public ConfirmScene(Game game, String question, String yes, String no, Runnable onYes) {
		super(game);
		this.question = question;
		this.yes = yes;
		this.no = no;
		this.onYes = onYes;
	}

	/** 0 is yes, 1 is no; it starts on no so a stray key press never deletes anything. */
	public int choice() {
		return choice;
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		Input in = game.input();
		if (in.repeat(Button.LEFT) || in.repeat(Button.RIGHT) || in.repeat(Button.UP) || in.repeat(Button.DOWN)) {
			choice = 1 - choice;
			game.audio().play("tick", 0.3f, 1.1f);
		}
		int[] r = rect();
		boolean hit = false;
		for (int i = 0; i < 2; i++) {
			if (in.hover(buttonX(r, i), r[1] + r[3] - 22, 80, 15)) {
				choice = i;
				hit = in.clicked();
			}
		}
		if (in.pressed(Button.BACK)) {
			game.audio().play("back", 0.4f, 1f);
			close();
		} else if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || hit) {
			close();
			if (choice == 0) {
				game.audio().play("select", 0.5f, 1f);
				onYes.run();
			} else {
				game.audio().play("back", 0.4f, 1f);
			}
		}
	}

	private int[] rect() {
		int w = 230;
		if (lines == null) {
			lines = game.font().balance(question, w - 24);
		}
		int h = 44 + lines.size() * Font.LINE;
		return new int[] {(game.viewWidth() - w) / 2, (game.viewHeight() - h) / 2, w, h};
	}

	private static int buttonX(int[] r, int i) {
		return r[0] + r[2] / 2 + (i == 0 ? -86 : 6);
	}

	@Override
	public void render(Canvas g, float alpha) {
		Font f = game.font();
		Ui ui = game.ui();
		int[] r = rect();
		g.rect(0, 0, g.width(), g.height(), 0x88000000);
		ui.panel(g, r[0], r[1], r[2], r[3], Ui.Style.NORMAL);
		int y = r[1] + 10;
		for (String l : lines) {
			f.rich(g, l, r[0] + (r[2] - f.width(l)) / 2f, y, Colors.TEXT, Integer.MAX_VALUE, game.time(), true);
			y += Font.LINE;
		}
		ui.button(g, buttonX(r, 0), r[1] + r[3] - 22, 80, 15, yes, choice == 0, true);
		ui.button(g, buttonX(r, 1), r[1] + r[3] - 22, 80, 15, no, choice == 1, true);
	}
}
