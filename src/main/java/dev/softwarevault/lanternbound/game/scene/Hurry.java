package dev.softwarevault.lanternbound.game.scene;

import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;

/** For whoever has heard it all before: keep the key down and the talk runs on by itself, until it asks something. */
final class Hurry {
	/** Held this long, it isn't just a slow finger any more. */
	private static final float LONG = 0.45f;

	private final float pace;
	private float held;
	private float clock;
	/** After a question the key has to come up first, or the hurry would run into the next thing. */
	private boolean stopped;

	/** @param pace seconds from one page to the next */
	Hurry(float pace) {
		this.pace = pace;
	}

	/** @return whether the next page should come now, as if somebody had pressed the key */
	boolean tick(Input in, float dt) {
		boolean down = in.held(Button.CONFIRM) || in.held(Button.INTERACT);
		if (!down) {
			held = 0;
			stopped = false;
			return false;
		}
		if (stopped) {
			return false;
		}
		held += dt;
		if (held < LONG) {
			return false;
		}
		clock -= dt;
		if (clock > 0) {
			return false;
		}
		clock = pace;
		return true;
	}

	/** Not past this. */
	void stop() {
		held = 0;
		stopped = true;
	}

	boolean on() {
		return held >= LONG;
	}
}
