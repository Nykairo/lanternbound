package dev.softwarevault.lanternbound.game.world;

import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.util.Mth;

/**
 * Darkness for caves and night places. Only plain alpha blending is available, so the
 * hero's lantern is a pre-drawn soft hole in the darkness and every other light is a
 * warm glow painted on top. Cheap, and it reads as light.
 */
final class Lighting {
	private final Sprite hole;
	private final Sprite glowS;
	private final Sprite glowM;
	private final Sprite glowL;
	private float dark;
	private int color;
	private float hx;
	private float hy;
	private float hr;

	Lighting(Atlas atlas) {
		hole = atlas.get("fx.dark_hole");
		glowS = atlas.get("fx.glow_s");
		glowM = atlas.get("fx.glow_m");
		glowL = atlas.get("fx.glow_l");
	}

	void begin(float dark, int color) {
		this.dark = dark;
		this.color = color;
		this.hr = 0;
	}

	void heroLight(float x, float y, float radius) {
		hx = x;
		hy = y;
		hr = radius;
	}

	void draw(Canvas g) {
		int argb = Mth.withAlpha(color, dark);
		int w = g.width();
		int h = g.height();
		if (hr <= 0) {
			g.rect(0, 0, w, h, argb);
			return;
		}
		// the hole sprite is drawn at a whole-number scale; choose the one nearest the radius
		int scale = Math.max(1, Math.round(hr * 2 / hole.w()));
		float size = hole.w() * scale;
		float left = Math.round(hx - size / 2);
		float top = Math.round(hy - size / 2);
		g.sprite(hole, left, top, scale, argb);
		g.rect(0, 0, w, Math.max(0, top), argb);
		g.rect(0, top + size, w, Math.max(0, h - (top + size)), argb);
		g.rect(0, top, Math.max(0, left), size, argb);
		g.rect(left + size, top, Math.max(0, w - (left + size)), size, argb);
	}

	void glow(Canvas g, float x, float y, int radius, int color, float time, float phase) {
		Sprite s = radius < 30 ? glowS : radius < 60 ? glowM : glowL;
		float flicker = 0.82f + 0.1f * (float) Math.sin(time * 7.3 + phase * 3) + 0.05f * (float) Math.sin(time * 13.1 + phase);
		int a = (int) (Mth.clamp(dark * 1.1f, 0.25f, 0.85f) * flicker * 160);
		int tint = (Mth.clamp(a, 0, 255) << 24) | (color & 0xFFFFFF);
		g.sprite(s, Math.round(x - s.w() / 2f), Math.round(y - s.h() / 2f), 1, tint);
	}
}
