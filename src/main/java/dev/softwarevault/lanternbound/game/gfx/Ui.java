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
		// outer dark line, coloured edge, inner highlight, then the fill
		g.rect(x + 1, y, w - 2, h, dark);
		g.rect(x, y + 1, w, h - 2, dark);
		g.rect(x + 1, y + 1, w - 2, h - 2, edge);
		g.rect(x + 2, y + 2, w - 4, h - 4, bg);
		g.rect(x + 2, y + 2, w - 4, 1, light);
		g.rect(x + 2, y + 3, 1, h - 6, Mth.withAlpha(light, 0.5f));
		Sprite corner = atlas.find(style == Style.LIGHT ? "ui.corner_light" : "ui.corner");
		if (corner != null && w >= 20 && h >= 16) {
			g.sprite(corner, x - 1, y - 1, 1, Canvas.WHITE);
			g.sprite(atlas.get(style == Style.LIGHT ? "ui.corner_light.tr" : "ui.corner.tr"), x + w - corner.w() + 1, y - 1, 1, Canvas.WHITE);
			g.sprite(atlas.get(style == Style.LIGHT ? "ui.corner_light.bl" : "ui.corner.bl"), x - 1, y + h - corner.h() + 1, 1, Canvas.WHITE);
			g.sprite(atlas.get(style == Style.LIGHT ? "ui.corner_light.br" : "ui.corner.br"), x + w - corner.w() + 1, y + h - corner.h() + 1, 1, Canvas.WHITE);
		}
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
			g.rect(x, y, fw, 1, Mth.lerpColor(color, 0xFFFFFFFF, 0.35f));
			if (h > 2) {
				g.rect(x, y + h - 1, fw, 1, Mth.lerpColor(color, 0xFF000000, 0.3f));
			}
		}
	}

	public void keycap(Canvas g, float x, float y, String label) {
		int w = Math.max(9, font.width(label) + 5);
		LayoutProbe.panel(x, y, w, 9);
		g.rect(x, y + 1, w, 9, 0xFF120D1C);
		g.rect(x, y, w, 9, 0xFFCFC8DC);
		g.rect(x + 1, y + 1, w - 2, 7, 0xFFF4EEDC);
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
