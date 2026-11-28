package dev.softwarevault.lanternbound.game.gfx;

/**
 * Everything the game draws goes through this. Coordinates are in game pixels (the
 * virtual low-res screen); implementations scale them up to real pixels and keep every
 * edge on a whole real pixel so the art stays crisp.
 */
public interface Canvas {
	int WHITE = 0xFFFFFFFF;

	/** Width of the virtual screen in game pixels. */
	int width();

	int height();

	/**
	 * Draws a sprite with its top-left corner at (x, y), scaled by a whole number and
	 * multiplied by an ARGB tint (white = untouched, alpha fades it).
	 */
	void sprite(Sprite s, float x, float y, int scale, int argb);

	void rect(float x, float y, float w, float h, int argb);

	/** Draws the sprite placed by its anchor point. */
	default void draw(Sprite s, float x, float y) {
		sprite(s, x - s.ox(), y - s.oy(), 1, WHITE);
	}

	default void draw(Sprite s, float x, float y, int argb) {
		sprite(s, x - s.ox(), y - s.oy(), 1, argb);
	}

	default void frame(float x, float y, float w, float h, int argb) {
		rect(x, y, w, 1, argb);
		rect(x, y + h - 1, w, 1, argb);
		rect(x, y + 1, 1, h - 2, argb);
		rect(x + w - 1, y + 1, 1, h - 2, argb);
	}
}
