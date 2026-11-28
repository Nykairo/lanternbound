package dev.softwarevault.lanternbound.game.scene;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.gfx.Canvas;

/** Fades to black, runs something while nobody can see, fades back in. */
public final class FadeScene extends Scene {
	private static final float OUT = 0.32f;
	private static final float HOLD = 0.12f;
	private static final float IN = 0.38f;

	private final Runnable action;
	private boolean done;

	public FadeScene(Game game, Runnable action) {
		super(game);
		this.action = action;
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		if (!done && age >= OUT) {
			done = true;
			action.run();
		}
		if (age >= OUT + HOLD + IN) {
			close();
		}
	}

	@Override
	public void render(Canvas g, float alpha) {
		float a;
		if (age < OUT) {
			a = age / OUT;
		} else if (age < OUT + HOLD) {
			a = 1;
		} else {
			a = 1 - (age - OUT - HOLD) / IN;
		}
		game.ui().fade(g, Math.max(0, Math.min(1, a)));
	}
}
