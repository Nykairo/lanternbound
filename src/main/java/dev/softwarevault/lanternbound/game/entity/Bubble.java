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
		// the bubble keeps inside the window, its tail stays over the speaker
		float x = Math.max(3, Math.min(g.width() - w - 3, tip - w / 2));
		if (fresh) {
			// with the hero right behind the speaker it would hide them, so then it hangs under the feet;
			// settled once per bubble, or it would jump about as the hero walks past
			boolean room = feet + 10 + h < g.height() - 30;
			below = room && (feet - 34 - h < 3 || hx + 9 > x && hx - 9 < x + w && hy > feet - 34 - h && hy - 26 < feet - 31);
		}
		float slide = g.snap((1 - a) * 4);
		float y = below ? feet + 9 - slide : feet - 34 - h + slide;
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
}
