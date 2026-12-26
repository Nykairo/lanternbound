package dev.softwarevault.lanternbound.game.gfx;

/**
 * A rectangle on one atlas page. {@code ox, oy} is the sprite's anchor (feet for
 * characters, top-left for UI), so world code can place sprites by their logical point.
 */
public record Sprite(String name, int page, int u, int v, int w, int h, int ox, int oy) {
	/**
	 * What is left of this sprite inside a frame (left, top, right, bottom) when it is drawn with its
	 * anchor at (x, y). Null when nothing is.
	 */
	public Sprite within(int x, int y, int left, int top, int right, int bottom) {
		int x0 = Math.max(0, left - (x - ox));
		int y0 = Math.max(0, top - (y - oy));
		int x1 = Math.min(w, right - (x - ox));
		int y1 = Math.min(h, bottom - (y - oy));
		if (x1 <= x0 || y1 <= y0) {
			return null;
		}
		if (x0 == 0 && y0 == 0 && x1 == w && y1 == h) {
			return this;
		}
		return new Sprite(name + "[" + x0 + "," + y0 + "," + x1 + "," + y1 + "]", page, u + x0, v + y0, x1 - x0, y1 - y0, ox - x0, oy - y0);
	}
}
