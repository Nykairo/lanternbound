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

	/** How many real pixels one game pixel is wide. Things that move may stop anywhere on that finer grid. */
	default int grain() {
		return 1;
	}

	/** The nearest place that lies on a whole real pixel. Parts of one thing start from the same snapped place. */
	default float snap(float v) {
		int k = grain();
		return Math.round(v * k) / (float) k;
	}

	/** The biggest size up to the one wanted at which every pixel of a picture still covers a whole number of real ones. */
	default float fit(float wanted) {
		int k = grain();
		return Math.max(1, (float) Math.floor(wanted * k + 0.001f) / k);
	}

	/** False when nobody looks at this canvas, so there is no need to paint pictures for it. */
	default boolean seen() {
		return true;
	}

	/**
	 * Draws a sprite with its top-left corner at (x, y), scaled by a whole number (or by one that
	 * {@link #fit} gave) and multiplied by an ARGB tint (white = untouched, alpha fades it).
	 */
	void sprite(Sprite s, float x, float y, float scale, int argb);

	void rect(float x, float y, float w, float h, int argb);

	/** Draws the part of a picture that starts at (u, v) and is w by h pixels, with its corner at (x, y). */
	void picture(Picture p, float x, float y, int u, int v, int w, int h);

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
