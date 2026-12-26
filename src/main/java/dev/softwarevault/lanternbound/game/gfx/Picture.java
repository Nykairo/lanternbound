package dev.softwarevault.lanternbound.game.gfx;

/**
 * A picture made while the game runs, like the painted ground of a map. A canvas may keep a copy
 * of it in video memory, so once drawn the pixels must not change.
 */
public final class Picture {
	public final int w;
	public final int h;
	/** Row by row, ARGB, not premultiplied. */
	public final int[] argb;

	public Picture(int w, int h, int[] argb) {
		if (argb.length != w * h) {
			throw new IllegalArgumentException(w + "x" + h + " needs " + w * h + " pixels, not " + argb.length);
		}
		this.w = w;
		this.h = h;
		this.argb = argb;
	}
}
