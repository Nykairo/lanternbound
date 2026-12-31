package dev.softwarevault.lanternbound.game.entity;

import java.util.List;

import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.world.Level;

/** Something said in passing, on a bit of paper floating over whoever said it, for just long enough to read it. */
final class Bubble {
	private static final int WIDE = 118;

	private String said = "";
	private List<String> lines;
	private int scale = 1;
	private boolean below;
	/** How far it has moved over, and down, so the plates in the corners don't cover it. */
	private float over;
	private float down;
	private float left;
	private float age;

	void say(String text) {
		said = text;
		lines = null;
		age = 0;
		// long enough to read it walking past
		left = 2.2f + text.length() * 0.055f;
	}

	void hush() {
		left = 0;
	}

	boolean up() {
		return left > 0;
	}

	String text() {
		return up() ? said : "";
	}

	void tick(float dt) {
		if (left > 0) {
			left -= dt;
			age += dt;
		}
	}

	/** @param tip  where the speaker is on the screen; feet is how far down they stand */
	void draw(Canvas g, Level level, float tip, float feet, float hx, float hy) {
		if (!up() || level.posing) {
			return;
		}
		Font f = level.game.font();
		boolean fresh = lines == null;
		if (fresh) {
			lines = f.balance(said, WIDE);
			scale = level.game.settings().bigText ? 2 : 1;
		}
		int k = scale;
		int w = 0;
		for (String l : lines) {
			w = Math.max(w, f.width(l) * k);
		}
		w += 10;
		int h = lines.size() * 10 * k + 6;
		float a = Mth.clamp(Math.min(age * 7, left * 4), 0, 1);
		if (fresh) {
			// settled once per bubble, or it would jump about as the hero walks past
			place(g, level, tip, feet, w, h, hx, hy);
		}
		// the bubble keeps inside the window, its tail stays over the speaker
		float x = inside(g, tip - w / 2 + over, w);
		float slide = g.snap((1 - a) * 4);
		float y = below ? feet + 9 + down - slide : feet - 34 - h + slide;
		x = aside(g, level, x, y, w, h);
		int ink = Mth.withAlpha(0xFF1B1426, a * 0.92f);
		int paper = Mth.withAlpha(0xFFF7F0DE, a * 0.96f);
		g.rect(x + 1, y, w - 2, h, ink);
		g.rect(x, y + 1, w, h - 2, ink);
		g.rect(x + 1, y + 1, w - 2, h - 2, paper);
		tip = Math.max(x + 5, Math.min(x + w - 6, tip));
		// the tail grows out of the edge that is nearer to the speaker
		float edge = below ? y : y + h - 1;
		int out = below ? -1 : 1;
		g.rect(tip - 2, edge, 5, 1, paper);
		g.rect(tip - 1, edge + out, 3, 1, paper);
		g.rect(tip, edge + out * 2, 1, 1, paper);
		g.rect(tip - 3, edge, 1, 1, ink);
		g.rect(tip + 3, edge, 1, 1, ink);
		g.rect(tip - 2, edge + out, 1, 1, ink);
		g.rect(tip + 2, edge + out, 1, 1, ink);
		g.rect(tip - 1, edge + out * 2, 1, 1, ink);
		g.rect(tip + 1, edge + out * 2, 1, 1, ink);
		g.rect(tip, edge + out * 3, 1, 1, ink);
		float ly = y + 4;
		for (String l : lines) {
			f.rich(g, l, x + 5, ly, k, Mth.withAlpha(0xFF3A2618, a), Integer.MAX_VALUE, 0, false);
			ly += 10 * k;
		}
	}

	private static float inside(Canvas g, float x, int w) {
		return Math.max(3, Math.min(g.width() - w - 3, x));
	}

	/**
	 * Looks for the best spot: over the speaker's head if it can be, under the feet when it would
	 * hide the hero or run off the top, and a bit to the side or further down when one of the
	 * plates in the corners lies there.
	 */
	private void place(Canvas g, Level level, float tip, float feet, int w, int h, float hx, float hy) {
		float middle = inside(g, tip - w / 2, w);
		float best = Float.MAX_VALUE;
		for (int j = -2; j < 0 || level.plate(j) != null; j++) {
			boolean under = j > -2;
			float lower = j < 0 ? 0 : level.plate(j)[1] + level.plate(j)[3] + 4 - (feet + 9);
			if (lower < 0) {
				continue;
			}
			float y = under ? feet + 9 + lower : feet - 34 - h;
			float cost = under ? 10 + lower * 3 : 0;
			cost += under ? Math.max(0, y + h - (g.height() - 31)) * 40 : Math.max(0, 3 - y) * 40;
			for (int i = -1; i < 0 || level.plate(i / 2) != null; i++) {
				float x = middle;
				if (i >= 0) {
					float[] p = level.plate(i / 2);
					x = inside(g, i % 2 == 0 ? p[0] + p[2] + 3 : p[0] - w - 3, w);
				}
				float c = cost + Math.abs(x - middle);
				// the tail has to reach whoever is talking
				c += Math.max(0, Math.max(x + 5 - tip, tip - (x + w - 6))) * 12;
				if (hx + 9 > x && hx - 9 < x + w && hy > y && hy - 26 < y + h + 3) {
					c += 250;
				}
				float hidden = under(level, x, y, w, h);
				c += hidden > 0 ? 300 + hidden / 4 : 0;
				if (c < best) {
					best = c;
					below = under;
					over = x - middle;
					down = lower;
				}
			}
		}
	}

	/** Whoever is talking walks about, so the bubble leans against the edge of a plate instead of sliding under it. */
	private static float aside(Canvas g, Level level, float x, float y, int w, int h) {
		float best = x;
		float least = under(level, x, y, w, h);
		for (int k = 0; least > 0 && level.plate(k) != null; k++) {
			float[] p = level.plate(k);
			for (float to : new float[] {p[0] + p[2] + 3, p[0] - w - 3}) {
				float there = inside(g, to, w);
				float hidden = Math.abs(there - x) <= 26 ? under(level, there, y, w, h) : least;
				if (hidden < least) {
					least = hidden;
					best = there;
				}
			}
		}
		return best;
	}

	/** How much of a bubble there would lie under the plates. */
	private static float under(Level level, float x, float y, int w, int h) {
		float sum = 0;
		for (int k = 0; level.plate(k) != null; k++) {
			float[] p = level.plate(k);
			float wide = Math.min(x + w, p[0] + p[2]) - Math.max(x, p[0]);
			float high = Math.min(y + h, p[1] + p[3]) - Math.max(y, p[1]);
			if (wide > 0 && high > 0) {
				sum += wide * high;
			}
		}
		return sum;
	}
}
