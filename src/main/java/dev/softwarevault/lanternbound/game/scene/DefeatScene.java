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
import dev.softwarevault.lanternbound.game.util.Mth;

/** After losing a boss fight: go again right away, or walk off and come back stronger. */
public final class DefeatScene extends Scene {
	private final String foe;
	/** Something to do differently, now that one has seen it. */
	private final String lesson;
	private final Runnable retry;
	private final Runnable leave;
	private int choice;
	/** How far below the middle the first button is. */
	private static final int BUTTONS = 28;

	public DefeatScene(Game game, String foe, String lesson, Runnable retry, Runnable leave) {
		super(game);
		this.foe = foe;
		this.lesson = lesson;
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
		int y = game.viewHeight() / 2 + BUTTONS;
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
		f.centered(g, "The lantern flickers...", cx, cy - 58, Colors.TEXT_DIM);
		f.centered(g, foe + " was too much this time.", cx, cy - 46, Colors.TEXT);
		// it lets you see it one more time, and now you know what to look for
		float in = Mth.clamp((age - 0.5f) * 2.5f, 0, 1);
		List<String> lines = f.wrap(lesson, 250);
		int top = cy - 26;
		int h = 21 + lines.size() * Font.LINE;
		ui.panel(g, cx - 137, top, 274, h, Ui.Style.DARK);
		f.draw(g, "But now you know:", cx - 126, top + 6, Mth.withAlpha(Colors.GOLD, in));
		for (int i = 0; i < lines.size(); i++) {
			f.draw(g, lines.get(i), cx - 126, top + 17 + i * Font.LINE, Mth.withAlpha(Colors.GOLD_LIGHT, in));
		}
		ui.button(g, cx - 60, cy + BUTTONS, 120, 16, "Try again", choice == 0, true);
		ui.button(g, cx - 60, cy + BUTTONS + 20, 120, 16, "Leave for now", choice == 1, true);
	}
}
