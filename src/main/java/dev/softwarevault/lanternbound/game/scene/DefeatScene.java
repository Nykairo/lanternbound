package dev.softwarevault.lanternbound.game.scene;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.util.Mth;

/** After losing a boss fight: go again right away, or walk off and come back stronger. */
public final class DefeatScene extends Scene {
	private final String foe;
	private final Runnable retry;
	private final Runnable leave;
	private int choice;

	public DefeatScene(Game game, String foe, Runnable retry, Runnable leave) {
		super(game);
		this.foe = foe;
		this.retry = retry;
		this.leave = leave;
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		Input in = game.input();
		if (in.repeat(Button.UP) || in.repeat(Button.DOWN)) {
			choice = 1 - choice;
			game.audio().play("tick", 0.3f, 1.1f);
		}
		int x = game.viewWidth() / 2 - 60;
		int y = game.viewHeight() / 2 + 8;
		boolean hit = false;
		for (int i = 0; i < 2; i++) {
			if (in.hover(x, y + i * 20, 120, 16)) {
				choice = i;
				hit = in.clicked();
			}
		}
		if (age < 0.5f) {
			return;
		}
		if (in.pressed(Button.BACK)) {
			close();
			leave.run();
		} else if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || hit) {
			game.audio().play("select", 0.5f, 1f);
			close();
			(choice == 0 ? retry : leave).run();
		}
	}

	/** The right button is the dodge, and nobody means to leave with the last one of a fight. */
	@Override
	public boolean rightClickLeaves() {
		return false;
	}

	@Override
	public void render(Canvas g, float alpha) {
		Font f = game.font();
		Ui ui = game.ui();
		g.rect(0, 0, g.width(), g.height(), Mth.withAlpha(0xFF07050F, Math.min(0.8f, age * 1.5f)));
		int cx = g.width() / 2;
		int cy = g.height() / 2;
		f.centered(g, "The lantern flickers...", cx, cy - 34, Colors.TEXT_DIM);
		f.centered(g, foe + " was too much this time.", cx, cy - 22, Colors.TEXT);
		ui.button(g, cx - 60, cy + 8, 120, 16, "Try again", choice == 0, true);
		ui.button(g, cx - 60, cy + 28, 120, 16, "Leave for now", choice == 1, true);
	}
}
