package dev.softwarevault.lanternbound.game.gfx;

/**
 * Lets the layout tests see where text and panels land on screen. The game never sets a
 * listener, so in play this costs one null check per piece of text.
 */
public final class LayoutProbe {
	public interface Listener {
		/** Text, measured to its ink: capitals and digits are 7 pixels tall, tails reach 9. */
		void text(String text, float x, float y, float w, float h, int argb, boolean world, int layer);

		/** A framed box, the kind text is meant to sit inside. */
		void panel(float x, float y, float w, float h, int layer);

		/** Anything solid drawn on top, which hides what is under it. */
		void cover(float x, float y, float w, float h, int layer);
	}

	/** Letters with tails below the line. */
	private static final String TAILS = "gjpqy,;_";

	public static volatile Listener listener;
	/** True while the level itself is drawing (names, damage numbers), not the HUD or menus. */
	public static boolean world;
	/** True while something is on its way off the screen on purpose: nobody has to be able to read that. */
	public static boolean passing;
	/** Which scene in the stack is drawing, counted from the bottom. */
	public static int layer;

	private LayoutProbe() {
	}

	static void text(Font f, String text, float x, float y, float scale, int argb) {
		Listener l = listener;
		if (l == null || passing || text.isEmpty()) {
			return;
		}
		int lines = 1;
		int last = 0;
		for (int i = 0; i < text.length(); i++) {
			if (text.charAt(i) == '\n') {
				lines++;
				last = i + 1;
			}
		}
		boolean tails = false;
		for (int i = last; i < text.length() && !tails; i++) {
			tails = TAILS.indexOf(text.charAt(i)) >= 0;
		}
		float h = (lines - 1) * Font.LINE + (tails ? 9 : Font.CAP);
		l.text(text, x, y, f.width(text) * scale, h * scale, argb, world, layer);
	}

	static void panel(float x, float y, float w, float h) {
		Listener l = listener;
		if (l != null && !passing) {
			l.panel(x, y, w, h, layer);
		}
	}

	/** Called by test canvases for solid rectangles and sprites. */
	public static void cover(float x, float y, float w, float h) {
		Listener l = listener;
		if (l != null && !passing) {
			l.cover(x, y, w, h, layer);
		}
	}
}
