package dev.softwarevault.lanternbound.game.world;

import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;

/**
 * Drifting particles that give each place its air: fireflies, snow, ash. They're a pure
 * function of time and camera, so there's nothing to simulate or allocate.
 */
final class Ambience {
	private Ambience() {
	}

	/** Confetti colours: lantern gold, berry, sky, leaf, lilac. */
	private static final int[] CONFETTI = {0xFFFFD15A, 0xFFE8506A, 0xFF5AB8F0, 0xFF8ED46A, 0xFFC49AF0};
	private static final int[] FIREWORKS = {0xFFFFE07A, 0xFFFF7A8A, 0xFF8AD8FF, 0xFFB8F08A, 0xFFE0A0FF};

	static void draw(Canvas g, Atlas atlas, String kind, float time, float camX, float camY, float dark) {
		switch (kind) {
			case "bats" -> {
				bats(g, atlas, time);
				return;
			}
			case "fireworks" -> {
				fireworks(g, atlas, time, 2.6f, 3, 255);
				return;
			}
			case "calm_fireworks" -> {
				// one at a time, slow and faint
				fireworks(g, atlas, time, 7f, 1, 130);
				return;
			}
			case "confetti" -> {
				confetti(g, atlas, time, camX, camY);
				return;
			}
			default -> {
			}
		}
		int count;
		String sprite;
		int color;
		float fall;
		float sway;
		switch (kind) {
			case "fireflies" -> {
				count = 14;
				sprite = "fx.mote";
				color = 0xFFFFE07A;
				fall = 0;
				sway = 10;
			}
			case "snow" -> {
				count = 46;
				sprite = "fx.snow";
				color = 0xFFFFFFFF;
				fall = 18;
				sway = 6;
			}
			case "ash" -> {
				count = 36;
				sprite = "fx.ash";
				color = 0xFFFFA060;
				fall = -9;
				sway = 8;
			}
			case "spores" -> {
				count = 20;
				sprite = "fx.mote";
				color = 0xFFB4D86B;
				fall = -4;
				sway = 12;
			}
			case "petals" -> {
				count = 12;
				sprite = "fx.petal";
				color = 0xFFF8BDD3;
				fall = 9;
				sway = 14;
			}
			case "motes" -> {
				count = 16;
				sprite = "fx.mote";
				color = 0xFFD8C0EF;
				fall = -3;
				sway = 9;
			}
			case "leaves" -> {
				count = 18;
				sprite = "fx.leaf";
				color = 0xFFE58A3C;
				fall = 13;
				sway = 18;
			}
			default -> {
				return;
			}
		}
		Sprite s = atlas.get(sprite);
		int w = g.width() + 40;
		int h = g.height() + 40;
		for (int i = 0; i < count; i++) {
			float seed = i * 12.9898f;
			float bx = (float) ((Math.sin(seed) * 43758.5453) % 1 + 1) % 1 * w;
			float by = (float) ((Math.sin(seed * 1.7) * 24634.6345) % 1 + 1) % 1 * h;
			float px = bx + (float) Math.sin(time * 0.6 + i) * sway - camX * 0.6f;
			float py = by + time * fall - camY * 0.6f;
			px = wrap(px, w) - 20;
			py = wrap(py, h) - 20;
			float pulse = kind.equals("fireflies") || kind.equals("motes")
					? 0.35f + 0.65f * (float) Math.max(0, Math.sin(time * 2.1 + i * 1.3)) : 1f;
			int a = (int) (pulse * (kind.equals("fireflies") ? 230 : 190) * (kind.equals("fireflies") ? 0.6f + dark : 1f));
			a = Math.max(0, Math.min(255, a));
			g.sprite(s, px, py, 1, (a << 24) | (color & 0xFFFFFF));
		}
	}

	private static float wrap(float v, float span) {
		float r = v % span;
		return r < 0 ? r + span : r;
	}

	private static float hash(float seed) {
		return (float) (((Math.sin(seed) * 43758.5453) % 1 + 1) % 1);
	}

	/** A few bats crossing the sky, each on its own lazy loop, wings going. */
	private static void bats(Canvas g, Atlas atlas, float time) {
		Sprite[] wings = {atlas.get("fx.bat.0"), atlas.get("fx.bat.1")};
		int w = g.width() + 60;
		for (int i = 0; i < 5; i++) {
			float speed = 22 + hash(i * 3.1f) * 20;
			float x = (hash(i * 7.7f) * w + time * speed * (i % 2 == 0 ? 1 : -1)) % w;
			if (x < 0) {
				x += w;
			}
			float y = 12 + hash(i * 5.3f) * g.height() * 0.45f + (float) Math.sin(time * 1.7 + i * 2) * 8;
			Sprite s = wings[(int) (time * 8 + i) % 2];
			g.sprite(s, x - 30, y, 1, 0xE0FFFFFF);
		}
	}

	/** Paper confetti in the party colours, tumbling down. */
	private static void confetti(Canvas g, Atlas atlas, float time, float camX, float camY) {
		Sprite s = atlas.get("fx.confetti");
		int w = g.width() + 40;
		int h = g.height() + 40;
		for (int i = 0; i < 34; i++) {
			float seed = i * 12.9898f;
			float px = hash(seed) * w + (float) Math.sin(time * 1.3 + i) * 10 - camX * 0.6f;
			float py = hash(seed * 1.7f) * h + time * (12 + i % 5 * 3) - camY * 0.6f;
			px = wrap(px, w) - 20;
			py = wrap(py, h) - 20;
			// the flutter: every bit flips between its face and its edge
			int alpha = (int) (time * 6 + i) % 3 == 0 ? 0x90 : 0xE8;
			g.sprite(s, px, py, 1, (alpha << 24) | (CONFETTI[i % CONFETTI.length] & 0xFFFFFF));
		}
	}

	/** Bursts of light high over the town, one after another, never quite in the same place. */
	private static void fireworks(Canvas g, Atlas atlas, float time, float period, int count, int bright) {
		Sprite dot = atlas.get("fx.mote");
		for (int k = 0; k < count; k++) {
			float t = time + k * period / count;
			int n = (int) Math.floor(t / period);
			float age = (t - n * period) / period;
			float cx = 40 + hash(n * 9.1f + k) * (g.width() - 80);
			float cy = 20 + hash(n * 4.3f + k * 2) * g.height() * 0.35f;
			int color = FIREWORKS[Math.floorMod(n + k, FIREWORKS.length)];
			if (age < 0.18f) {
				// the rocket going up
				float rise = age / 0.18f;
				g.sprite(dot, cx, cy + (1 - rise) * 40, 1, bright * 3 / 4 << 24 | 0xFFF4D0);
				continue;
			}
			float burst = (age - 0.18f) / 0.82f;
			float r = 6 + burst * 30;
			int a = (int) (bright * (1 - burst) * (1 - burst));
			for (int i = 0; i < 14; i++) {
				double ang = i * Math.PI * 2 / 14 + n;
				float x = cx + (float) Math.cos(ang) * r;
				float y = cy + (float) Math.sin(ang) * r + burst * burst * 10;
				g.sprite(dot, x, y, 1, (a << 24) | (color & 0xFFFFFF));
			}
		}
	}
}
