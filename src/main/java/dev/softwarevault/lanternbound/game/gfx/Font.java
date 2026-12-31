package dev.softwarevault.lanternbound.game.gfx;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The hand-drawn pixel font. Text can carry simple markup:
 * <pre>
 *   {gold}Great Lantern{/}   color span (names from {@link Colors#named})
 *   {wave}hello{/}           letters bob up and down
 *   {shake}NO{/}             letters jitter
 *   {p}                      a short pause for the typewriter, draws nothing
 * </pre>
 */
public final class Font {
	public static final int LINE = 11;
	public static final int CAP = 7;

	/** Letters marked {shake} stand still, for people who asked for a calm screen. */
	public boolean steady;

	private final Atlas atlas;
	private final Map<Integer, Sprite> glyphs = new HashMap<>();
	private final Sprite fallback;

	public Font(Atlas atlas) {
		this.atlas = atlas;
		this.fallback = atlas.get("font." + (int) '?');
	}

	private Sprite glyph(int cp) {
		return glyphs.computeIfAbsent(cp, c -> {
			Sprite s = atlas.find("font." + c);
			return s != null ? s : fallback;
		});
	}

	public int advance(int cp) {
		int a = atlas.advance(cp);
		if (a > 0) {
			return a;
		}
		return atlas.advance('?');
	}

	/** Pixel width of text, ignoring markup. */
	public int width(String text) {
		int w = 0;
		int best = 0;
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '{') {
				int end = text.indexOf('}', i);
				if (end > i) {
					i = end;
					continue;
				}
			}
			if (c == '\n') {
				best = Math.max(best, w);
				w = 0;
				continue;
			}
			w += advance(c);
		}
		return Math.max(best, w) - (w > 0 ? 1 : 0);
	}

	public void draw(Canvas g, String text, float x, float y, int argb) {
		LayoutProbe.text(this, text, x, y, 1, argb);
		float cx = x;
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '\n') {
				cx = x;
				y += LINE;
				continue;
			}
			if (c != ' ') {
				g.sprite(glyph(c), cx, y, 1, argb);
			}
			cx += advance(c);
		}
	}

	/** Text with a one pixel drop shadow, the default look for UI text. */
	public void shadow(Canvas g, String text, float x, float y, int argb) {
		int shadow = (argb & 0xFF000000) == 0 ? 0 : ((argb >>> 24) * 3 / 4 << 24) | (Colors.SHADOW & 0xFFFFFF);
		draw(g, text, x + 1, y + 1, shadow);
		draw(g, text, x, y, argb);
	}

	/**
	 * An outline is drawn in eight or nine copies. See-through ones would pile up into a dark smear that is still
	 * there when the words have faded, so each copy gets only its share, and the line goes before the words do.
	 */
	private static int share(int outline) {
		int a = outline >>> 24;
		if (a >= 0xFE) {
			return outline;
		}
		float whole = a / 255f;
		float each = 1 - (float) Math.pow(1 - whole * whole, 0.25);
		return Math.round(each * 255) << 24 | outline & 0xFFFFFF;
	}

	/** Text with a full one pixel outline, used over busy backgrounds. */
	public void outline(Canvas g, String text, float x, float y, int argb, int outline) {
		outline = share(outline);
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				if (dx != 0 || dy != 0) {
					draw(g, text, x + dx, y + dy, outline);
				}
			}
		}
		draw(g, text, x, y, argb);
	}

	/** Big text drawn at a whole-number scale with an outline, for titles. */
	public void big(Canvas g, String text, float x, float y, float scale, int argb, int outline) {
		LayoutProbe.text(this, text, x, y, scale, argb);
		outline = share(outline);
		for (int pass = 0; pass < 2; pass++) {
			float cx = x;
			for (int i = 0; i < text.length(); i++) {
				char c = text.charAt(i);
				if (c != ' ') {
					Sprite s = glyph(c);
					if (pass == 0) {
						for (int dy = -1; dy <= 1; dy++) {
							for (int dx = -1; dx <= 1; dx++) {
								if (dx != 0 || dy != 0) {
									g.sprite(s, cx + dx * scale, cy(y, dy, scale), scale, outline);
								}
							}
						}
						g.sprite(s, cx, y + scale, scale, outline);
					} else {
						g.sprite(s, cx, y, scale, argb);
					}
				}
				cx += advance(c) * scale;
			}
		}
	}

	private static float cy(float y, int dy, float scale) {
		return y + dy * scale;
	}

	public int bigWidth(String text, int scale) {
		return width(text) * scale;
	}

	public void centered(Canvas g, String text, float cx, float y, int argb) {
		shadow(g, text, g.snap(cx - width(text) / 2f), y, argb);
	}

	// --- rich text ---------------------------------------------------------------

	/** Counts the characters the typewriter reveals (markup excluded). */
	public static int visibleLength(String text) {
		int n = 0;
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '{') {
				int end = text.indexOf('}', i);
				if (end > i) {
					i = end;
					continue;
				}
			}
			n++;
		}
		return n;
	}

	/** Returns true if the visible character at this index is followed by a {p} pause. */
	public static boolean pauseAfter(String text, int visibleIndex) {
		int n = 0;
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '{') {
				int end = text.indexOf('}', i);
				if (end > i) {
					if (n == visibleIndex + 1 && text.startsWith("{p}", i)) {
						return true;
					}
					i = end;
					continue;
				}
			}
			n++;
		}
		return false;
	}

	/** The visible character at an index, for picking voice blips. */
	public static char visibleChar(String text, int visibleIndex) {
		int n = 0;
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '{') {
				int end = text.indexOf('}', i);
				if (end > i) {
					i = end;
					continue;
				}
			}
			if (n == visibleIndex) {
				return c;
			}
			n++;
		}
		return ' ';
	}

	/**
	 * Draws markup text, revealing at most {@code reveal} visible characters (use
	 * Integer.MAX_VALUE for all). {@code time} drives wave and shake.
	 */
	public void rich(Canvas g, String text, float x, float y, int baseColor, int reveal, float time, boolean shadow) {
		rich(g, text, x, y, 1, baseColor, reveal, time, shadow);
	}

	/** The same, with every pixel of the letters drawn {@code scale} times as big. */
	public void rich(Canvas g, String text, float x, float y, int scale, int baseColor, int reveal, float time, boolean shadow) {
		if (LayoutProbe.listener != null) {
			LayoutProbe.text(this, text.replaceAll("\\{[^}]*\\}", ""), x, y, scale, baseColor);
		}
		float cx = x;
		int color = baseColor;
		String effect = "";
		int shown = 0;
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if (c == '{') {
				int end = text.indexOf('}', i);
				if (end > i) {
					String tag = text.substring(i + 1, end);
					if (tag.equals("/")) {
						color = baseColor;
						effect = "";
					} else if (tag.equals("wave") || tag.equals("shake")) {
						effect = tag;
					} else if (!tag.equals("p")) {
						Integer named = Colors.named(tag);
						if (named != null) {
							color = (baseColor & 0xFF000000) | (named & 0xFFFFFF);
						}
					}
					i = end;
					continue;
				}
			}
			if (shown >= reveal) {
				break;
			}
			shown++;
			if (c == '\n') {
				cx = x;
				y += LINE * scale;
				continue;
			}
			if (c != ' ') {
				float ox = 0;
				float oy = 0;
				if (effect.equals("wave")) {
					oy = (float) Math.round(Math.sin(time * 6 + shown * 0.7) * 1.5);
				} else if (effect.equals("shake") && !steady) {
					long seed = (long) (time * 30) * 31 + shown * 17L;
					ox = (int) ((seed * 1103515245L >>> 16) % 3) - 1;
					oy = (int) ((seed * 214013L >>> 16) % 3) - 1;
				}
				Sprite s = glyph(c);
				if (shadow) {
					g.sprite(s, cx + (ox + 1) * scale, y + (oy + 1) * scale, scale, ((color >>> 24) * 2 / 3 << 24) | (Colors.SHADOW & 0xFFFFFF));
				}
				g.sprite(s, cx + ox * scale, y + oy * scale, scale, color);
			}
			cx += advance(c) * scale;
		}
	}

	/**
	 * Word-wraps markup text. Color and effect tags stay open across the line break so a
	 * name that wraps keeps its color.
	 */
	public List<String> wrap(String text, int maxWidth) {
		List<String> lines = new ArrayList<>();
		for (String paragraph : text.split("\n", -1)) {
			StringBuilder line = new StringBuilder();
			int lineWidth = 0;
			String openTag = "";
			String[] words = paragraph.split(" ", -1);
			for (int w = 0; w < words.length; w++) {
				String word = words[w];
				int ww = width(word);
				// joining two words costs the space plus the one pixel gap width() leaves off the end
				int space = line.length() == 0 ? 0 : advance(' ') + 1;
				if (lineWidth + space + ww > maxWidth && line.length() > 0) {
					String finished = line.toString();
					if (!openTag.isEmpty()) {
						finished += "{/}";
					}
					lines.add(finished);
					line.setLength(0);
					if (!openTag.isEmpty()) {
						line.append('{').append(openTag).append('}');
					}
					lineWidth = 0;
					space = 0;
				}
				if (space > 0) {
					line.append(' ');
				}
				line.append(word);
				lineWidth += space + ww;
				openTag = trackTag(openTag, word);
			}
			lines.add(line.toString());
		}
		return lines;
	}

	/**
	 * As few lines as {@link #wrap} needs, but all of them about as long, so that no word is left
	 * alone on the last one. For words that stand in the middle of something.
	 */
	public List<String> balance(String text, int maxWidth) {
		List<String> lines = wrap(text, maxWidth);
		if (lines.size() < 2) {
			return lines;
		}
		// the narrowest column that still gets by with that many lines
		int least = maxWidth / lines.size();
		int most = maxWidth;
		while (least < most) {
			int half = (least + most) / 2;
			if (wrap(text, half).size() <= lines.size()) {
				most = half;
			} else {
				least = half + 1;
			}
		}
		return wrap(text, most);
	}

	private static String trackTag(String open, String word) {
		int i = 0;
		while ((i = word.indexOf('{', i)) >= 0) {
			int end = word.indexOf('}', i);
			if (end < 0) {
				break;
			}
			String tag = word.substring(i + 1, end);
			if (tag.equals("/")) {
				open = "";
			} else if (!tag.equals("p")) {
				open = tag;
			}
			i = end + 1;
		}
		return open;
	}
}
