package dev.softwarevault.lanternbound.game.gfx;

import dev.softwarevault.lanternbound.game.util.Mth;

/**
 * Panels, bars and buttons drawn from rectangles plus a few small ornament sprites,
 * so they stay sharp at any size.
 */
public final class Ui {
	public enum Style {
		NORMAL, SELECTED, LIGHT, DARK, GOLD
	}

	private final Atlas atlas;
	private final Font font;

	public Ui(Atlas atlas, Font font) {
		this.atlas = atlas;
		this.font = font;
	}

	public void panel(Canvas g, float x, float y, float w, float h, Style style) {
		LayoutProbe.panel(x, y, w, h);
		int bg;
		int edge;
		int light;
		int dark;
		switch (style) {
			case SELECTED -> {
				bg = 0xF2433463;
				edge = 0xFFF6B93B;
				light = 0xFFFFE07A;
				dark = 0xFF8C4A1A;
			}
			case LIGHT -> {
				bg = 0xF5F0E2C4;
				edge = 0xFF7A5238;
				light = 0xFFFFF6DE;
				dark = 0xFF4A3020;
			}
			case DARK -> {
				bg = 0xE6120D1C;
				edge = 0xFF3D2F57;
				light = 0xFF5A4A7A;
				dark = 0xFF0B0812;
			}
			case GOLD -> {
				bg = 0xF22E2142;
				edge = 0xFFF6B93B;
				light = 0xFFFFF0A3;
				dark = 0xFFA06D1A;
			}
			default -> {
				bg = 0xEE221A34;
				edge = 0xFF6E5A96;
				light = 0xFF9A86C2;
				dark = 0xFF120D1C;
			}
		}
		// a dark line all round, a frame that is lit from the upper left, a groove inside it
		g.rect(x + 1, y, w - 2, h, dark);
		g.rect(x, y + 1, w, h - 2, dark);
		g.rect(x + 1, y + 1, w - 2, h - 2, Mth.lerpColor(edge, dark, 0.3f));
		g.rect(x + 1, y + 1, w - 3, h - 3, edge);
		g.rect(x + 2, y + 1, w - 5, 1, light);
		g.rect(x + 1, y + 2, 1, h - 5, Mth.lerpColor(edge, light, 0.55f));
		g.rect(x + 2, y + 2, w - 4, h - 4, Mth.lerpColor(edge, dark, 0.72f));
		fill(g, x + 3, y + 3, w - 6, h - 6, bg, light, style == Style.LIGHT);
		boolean big = w >= 90 && h >= 50;
		if (w >= 20 && h >= 16) {
			String name = (style == Style.LIGHT ? "ui.corner_light" : "ui.corner") + (big ? "_big" : "");
			int out = big ? 2 : 1;
			Sprite corner = atlas.get(name);
			g.sprite(corner, x - out, y - out, 1, Canvas.WHITE);
			g.sprite(atlas.get(name + ".tr"), x + w - corner.w() + out, y - out, 1, Canvas.WHITE);
			g.sprite(atlas.get(name + ".bl"), x - out, y + h - corner.h() + out, 1, Canvas.WHITE);
			g.sprite(atlas.get(name + ".br"), x + w - corner.w() + out, y + h - corner.h() + out, 1, Canvas.WHITE);
		}
	}

	/** What is inside a frame: a little lighter at the top than at the bottom, and woven when there is room for it. */
	private void fill(Canvas g, float x, float y, float w, float h, int bg, int light, boolean paper) {
		if (h < 14) {
			g.rect(x, y, w, h, bg);
			g.rect(x, y, w, 1, Mth.lerpColor(bg, light, 0.16f));
			return;
		}
		int bands = h < 40 ? 3 : 6;
		float at = y;
		for (int i = 0; i < bands; i++) {
			float to = i == bands - 1 ? y + h : y + Math.round(h * (i + 1) / bands);
			float t = i / (bands - 1f);
			g.rect(x, at, w, to - at, t < 0.5f ? Mth.lerpColor(bg, light, 0.09f * (0.5f - t) * 2) : Mth.lerpColor(bg, 0xFF000000 | (paper ? 0xC8A878 : 0x080510), 0.2f * (t - 0.5f) * 2));
			at = to;
		}
		if (w >= 60 && h >= 30) {
			Sprite cloth = atlas.get(paper ? "ui.paper" : "ui.cloth");
			int right = Math.round(x + w);
			int foot = Math.round(y + h);
			for (int ty = Math.round(y); ty < foot; ty += cloth.h()) {
				for (int tx = Math.round(x); tx < right; tx += cloth.w()) {
					g.sprite(cloth.within(tx, ty, tx, ty, right, foot), tx, ty, 1, Canvas.WHITE);
				}
			}
		}
	}

	/**
	 * A sheet of paper, a board, the cover of a book: its corners stay as they are, its edges and its middle repeat,
	 * so it fits a box of any size. Paper is white and takes the colour it is given.
	 */
	public void sheet(Canvas g, String what, float x, float y, int w, int h, int argb) {
		Sprite s = atlas.get("ui.sheet." + what);
		int rim = switch (what) {
			case "board" -> 22;
			case "cover" -> 20;
			default -> 16;
		};
		int rx = Math.min(rim, w / 2);
		int ry = Math.min(rim, h / 2);
		int[] su = {0, rim, s.w() - rx};
		int[] sw = {rx, s.w() - rim * 2, rx};
		int[] at = {0, rx, w - rx};
		int[] wide = {rx, w - rx * 2, rx};
		int[] sv = {0, rim, s.h() - ry};
		int[] sh = {ry, s.h() - rim * 2, ry};
		int[] down = {0, ry, h - ry};
		int[] high = {ry, h - ry * 2, ry};
		for (int j = 0; j < 3; j++) {
			for (int dy = 0; dy < high[j]; dy += sh[j]) {
				int ph = Math.min(sh[j], high[j] - dy);
				for (int i = 0; i < 3; i++) {
					for (int dx = 0; dx < wide[i]; dx += sw[i]) {
						int pw = Math.min(sw[i], wide[i] - dx);
						Sprite part = s.within(0, 0, su[i], sv[j], su[i] + pw, sv[j] + ph);
						if (part != null) {
							g.sprite(part, x + at[i] + dx, y + down[j] + dy, 1, argb);
						}
					}
				}
			}
		}
	}

	/** The strong end of the ribbon behind a chosen row. */
	public static final int CHOSEN = 0x5AF6B93B;
	/** How many strips the ribbon has; every one is a little weaker than the one before. */
	public static final int STRIPS = 15;

	/** The row somebody has chosen from a list: a gold ribbon that fades out to the right. */
	public void chosen(Canvas g, float x, float y, float w, float h) {
		float step = w / STRIPS;
		for (int i = 0; i < STRIPS; i++) {
			float from = Math.round(x + i * step);
			g.rect(from, y, Math.round(x + (i + 1) * step) - from, h, CHOSEN - i * 0x05000000);
		}
		g.rect(x, y, w * 0.72f, 1, 0x48FFE07A);
		g.rect(x, y + h - 1, w * 0.72f, 1, 0x409A5A1A);
		g.rect(x, y, 2, h, 0xFFF6B93B);
		g.rect(x, y, 1, h, 0xFFFFE9A0);
	}

	/** A picture with its middle at (cx, cy), so small icons sit in line with big ones. */
	public void centered(Canvas g, String name, float cx, float cy, int argb) {
		Sprite s = atlas.get(name);
		g.sprite(s, Math.round(cx - s.w() / 2f), Math.round(cy - s.h() / 2f), 1, argb);
	}

	/** A horizontal bar with a dark frame; frac 0..1. */
	public void bar(Canvas g, float x, float y, float w, float h, float frac, int color, int back) {
		frac = Math.max(0, Math.min(1, frac));
		g.rect(x - 1, y - 1, w + 2, h + 2, 0xFF120D1C);
		g.rect(x, y, w, h, back);
		float fw = Math.round(w * frac);
		if (fw > 0) {
			g.rect(x, y, fw, h, color);
			g.rect(x, y, fw, 1, Mth.lerpColor(color, 0xFFFFFFFF, 0.42f));
			if (h > 2) {
				g.rect(x, y + h - 1, fw, 1, Mth.lerpColor(color, 0xFF1A0E2E, 0.38f));
			}
			if (h > 3) {
				// a gleam near the start, as if it were a tube of glass
				g.rect(x + 1, y + 1, Math.min(fw - 1, 3), 1, Mth.lerpColor(color, 0xFFFFFFFF, 0.6f));
			}
			if (frac < 1 && fw > 2) {
				g.rect(x + fw - 1, y, 1, h, Mth.lerpColor(color, 0xFFFFFFFF, 0.5f));
			}
		}
	}

	public void keycap(Canvas g, float x, float y, String label) {
		int w = Math.max(9, font.width(label) + 5);
		LayoutProbe.panel(x, y, w, 9);
		// a real key: its side shows under it, and its upper edge catches the light
		g.rect(x, y + 1, w, 9, 0xFF120D1C);
		g.rect(x + 1, y, w - 2, 10, 0xFF120D1C);
		g.rect(x, y + 1, w, 8, 0xFF8F84AC);
		g.rect(x + 1, y, w - 2, 9, 0xFF8F84AC);
		g.rect(x, y + 1, w, 6, 0xFFD6CEE0);
		g.rect(x + 1, y, w - 2, 7, 0xFFFFFAEC);
		g.rect(x + 1, y + 1, w - 2, 7, 0xFFF1EAD8);
		font.draw(g, label, x + 3, y + 1, 0xFF2C2140);
	}

	public int keycapWidth(String label) {
		return Math.max(9, font.width(label) + 5);
	}

	/** A key hint like "[E] Talk", returns the width used. */
	public int hint(Canvas g, float x, float y, String key, String action) {
		keycap(g, x, y, key);
		int kw = keycapWidth(key);
		font.shadow(g, action, x + kw + 3, y + 1, Colors.TEXT);
		return kw + 3 + font.width(action);
	}

	public int hintWidth(String key, String action) {
		return keycapWidth(key) + 3 + font.width(action);
	}

	public void button(Canvas g, float x, float y, float w, float h, String text, boolean selected, boolean enabled) {
		panel(g, x, y, w, h, selected ? Style.SELECTED : Style.NORMAL);
		int color = !enabled ? Colors.TEXT_FAINT : selected ? Colors.GOLD_LIGHT : Colors.TEXT;
		font.shadow(g, text, Math.round(x + (w - font.width(text)) / 2f), Math.round(y + (h - Font.CAP) / 2f) - 1, color);
	}

	public void icon(Canvas g, String name, float x, float y) {
		Sprite s = atlas.get("ui.icon." + name);
		g.sprite(s, x, y, 1, Canvas.WHITE);
	}

	/** The little lantern cursor next to the selected menu entry. */
	public void cursor(Canvas g, float x, float y, float time) {
		Sprite s = atlas.get("ui.cursor");
		float bob = (float) Math.sin(time * 6) * 1.2f;
		g.sprite(s, Math.round(x + bob), y - s.oy(), 1, Canvas.WHITE);
	}

	public void fade(Canvas g, float alpha) {
		if (alpha > 0) {
			g.rect(0, 0, g.width(), g.height(), Mth.withAlpha(0xFF07050F, alpha));
		}
	}

	public Font font() {
		return font;
	}

	public Atlas atlas() {
		return atlas;
	}
}
