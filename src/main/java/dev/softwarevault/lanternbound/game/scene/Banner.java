package dev.softwarevault.lanternbound.game.scene;

import dev.softwarevault.lanternbound.game.entity.Entity;
import dev.softwarevault.lanternbound.game.util.Mth;

/**
 * Big letters across the picture for a moment: where this is, which wave is coming, what has just
 * begun. They stand at the top unless they would hide the hero there. The name of a great foe
 * would lie right across its face, so it goes into the open ground between the foe and the hero.
 */
final class Banner {
	private static final float LONG = 3.2f;
	private static final float IN = 0.45f;
	private static final int TOP = 30;

	String title = "";
	String sub = "";
	/** Whose name it is, or null for everything that stands at the top. */
	Entity whose;
	private float left;
	private float total = LONG;
	private float y = -1;

	void show(String title, String sub) {
		this.title = title;
		this.sub = sub == null ? "" : sub;
		whose = null;
		left = total = LONG;
		y = -1;
	}

	/** @param seconds how long the name is up; the fight goes on right where it stands */
	void name(Entity whose, String title, String sub, float seconds) {
		show(title, sub);
		this.whose = whose;
		left = total = seconds;
	}

	void clear() {
		left = 0;
	}

	void tick(float dt) {
		left -= dt;
	}

	/** Seconds until it is gone. */
	float left() {
		return left;
	}

	float shown() {
		return total - left;
	}

	boolean up() {
		return left > 0 && !title.isEmpty();
	}

	float alpha() {
		return Mth.clamp(Math.min(shown() / IN, left / (whose == null ? 0.8f : 0.6f)), 0, 1);
	}

	/** Whether nobody has looked for a place yet; that happens once, or it would slide about with the camera. */
	boolean unplaced() {
		return y < 0;
	}

	/**
	 * @param feet  how far down the picture the foe stands, and {@code head} where the hero's head is
	 * @param high  how much room the letters need
	 */
	void between(float feet, float head, int high, int window) {
		float middle = (feet + 6 + head) / 2 - high / 2f;
		y = Mth.clamp(Math.max(middle, feet + 6), window * 0.42f, window - 34 - high);
	}

	/**
	 * @param from  the top of the hero on the screen, and {@code to} the ground they stand on
	 * @param clear whether the letters are too short to reach them, wherever they stand
	 */
	void clearOf(float from, float to, boolean clear, int high, int window) {
		y = clear || to < TOP - 4 || from > TOP + high + 2 ? TOP : window * 0.58f;
	}

	/** Whether they stand at the top, where the plates in the corners are. */
	boolean onTop() {
		return whose == null && y <= TOP;
	}

	/** The top edge of the letters, which come down the last few pixels as they fade in. */
	int y() {
		return Math.round(y < 0 ? TOP : y) - Math.round((1 - Mth.easeOutCubic(Math.min(1, shown() / IN))) * 6);
	}
}
