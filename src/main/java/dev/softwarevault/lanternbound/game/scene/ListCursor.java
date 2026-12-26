package dev.softwarevault.lanternbound.game.scene;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.util.Mth;

/**
 * The cursor of a list that may be longer than its window. Keys, mouse and wheel all move the same
 * cursor, and the list only scrolls when the cursor would leave it, so nothing ever jumps away from
 * under the mouse.
 */
final class ListCursor {
	int index;
	/** The first row in the window. */
	int scroll;

	void reset() {
		index = 0;
		scroll = 0;
	}

	/** Puts the cursor on a row and brings it into the window. */
	void pick(int row, int count, int rows) {
		index = Math.max(0, Math.min(count - 1, row));
		scroll = Math.max(Math.min(scroll, index), index - rows + 1);
		scroll = Math.max(0, Math.min(scroll, count - rows));
	}

	/**
	 * Follows this tick's keys and mouse over a list of {@code count} rows, {@code rows} of them in a
	 * window at (x, y). Returns true when a row was clicked; the cursor is on it then.
	 */
	boolean tick(Game game, int count, int rows, float x, float y, float w, float rowH) {
		if (count <= 0) {
			reset();
			return false;
		}
		Input in = game.input();
		int before = index;
		if (in.repeat(Button.UP)) {
			pick((index + count - 1) % count, count, rows);
		} else if (in.repeat(Button.DOWN)) {
			pick((index + 1) % count, count, rows);
		} else {
			pick(index, count, rows);
		}
		int wheel = in.scrolled();
		if (wheel != 0 && count > rows) {
			scroll = Mth.clamp(scroll + wheel, 0, count - rows);
			index = Mth.clamp(index, scroll, scroll + rows - 1);
		}
		boolean clicked = false;
		if (in.mouseIn(x, y, w, rows * rowH) && (in.hover(x, y, w, rows * rowH) || wheel != 0)) {
			int at = scroll + (int) ((in.mouseY() - y) / rowH);
			if (at < count) {
				index = at;
				clicked = in.clicked();
			}
		}
		if (index != before) {
			game.audio().play("tick", 0.3f, 1.1f);
		}
		return clicked;
	}
}
