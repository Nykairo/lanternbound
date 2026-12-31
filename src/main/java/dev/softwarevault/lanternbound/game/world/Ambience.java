package dev.softwarevault.lanternbound.game.world;

import java.util.Map;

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

	/**
	 * One kind of thing in the air.
	 *
	 * @param looks   its pictures, one after the other when it turns, or one each when it doesn't
	 * @param colours what they are dyed with, taken in turns
	 * @param fall    pixels a second downwards; below zero it rises
	 * @param drift   pixels a second sideways
	 * @param sway    how far it swings from side to side
	 * @param turn    pictures a second; 0 keeps the one it has
	 * @param pulse   how often it glows up and goes out again; 0 for always there
	 * @param alpha   how solid it is at its brightest
	 */
	private record Drift(int count, String[] looks, int[] colours, float fall, float drift, float sway, float turn, float pulse, int alpha) {
	}

	private static String[] looks(String... names) {
		return names;
	}

	private static int[] dyed(int... colours) {
		return colours;
	}

	private static final Map<String, Drift> KINDS = Map.ofEntries(
			Map.entry("fireflies", new Drift(14, looks("fx.mote"), dyed(0xFFE07A), 0, 0, 10, 0, 2.1f, 230)),
			Map.entry("snow", new Drift(46, looks("fx.snow"), dyed(0xFFFFFF), 18, 0, 6, 0, 0, 190)),
			Map.entry("ash", new Drift(36, looks("fx.ash"), dyed(0xFFA060), -9, 0, 8, 0, 0, 190)),
			Map.entry("spores", new Drift(20, looks("fx.mote"), dyed(0xB4D86B), -4, 0, 12, 0, 0, 190)),
			Map.entry("petals", new Drift(12, looks("fx.petal"), dyed(0xF8BDD3), 9, 0, 14, 0, 0, 190)),
			Map.entry("motes", new Drift(16, looks("fx.mote"), dyed(0xD8C0EF), -3, 0, 9, 0, 2.1f, 190)),
			Map.entry("leaves", new Drift(18, looks("fx.leaf"), dyed(0xE58A3C), 13, 0, 18, 0, 0, 190)),
			// what the wind takes off the fields
			Map.entry("chaff", new Drift(15, looks("air.straw.0", "air.straw.2", "air.straw.1", "air.straw.2"), dyed(0xF4D683, 0xE6BC62), 5, 9, 14, 3, 0, 200)),
			// evening coming down the stairs
			Map.entry("dusk", new Drift(18, looks("fx.mote"), dyed(0xF0A878, 0xC890D8, 0x9088E0), 7, -2, 10, 0, 1.3f, 190)),
			Map.entry("threads", new Drift(9, looks("air.thread.0", "air.thread.1"), dyed(0xE6E2F4), 2, 7, 9, 0.5f, 0, 74)),
			Map.entry("embers", new Drift(16, looks("fx.mote", "air.twinkle.0"), dyed(0xFF9A4A, 0xFFC86A), -24, 3, 5, 0, 2.8f, 230)),
			Map.entry("prisms", new Drift(20, looks("air.twinkle.0", "air.twinkle.1", "air.twinkle.2", "air.twinkle.1"), dyed(0x8AE6FF, 0xF4A2FF, 0xFFE08A, 0xA6FFC0), 0, 0, 0, 5, 1.5f, 255)),
			Map.entry("wisps", new Drift(6, looks("air.wisp.0", "air.wisp.1"), dyed(0xFFFFFF), -7, 0, 9, 5, 0.8f, 225)),
			Map.entry("stardust", new Drift(20, looks("air.twinkle.0", "air.twinkle.1", "air.twinkle.2", "air.twinkle.1"), dyed(0xE2C8FF, 0xFFFFFF, 0xFFC8EC), 11, -8, 0, 4, 1.7f, 220)),
			Map.entry("letters", new Drift(18, looks("air.letter.0", "air.letter.1", "air.letter.2", "air.letter.3", "air.letter.4", "air.letter.5"), dyed(0x241E54, 0xFFF0CC, 0x3A2C74), -5, 1, 9, 0, 0.9f, 215)),
			Map.entry("scraps", new Drift(5, looks("air.scrap.0", "air.scrap.1"), dyed(0xFFFFFF), 7, 5, 20, 1.6f, 0, 210)),
			Map.entry("bubbles", new Drift(16, looks("air.bubble", "air.bubble_s", "air.bubble_s"), dyed(0xCFF0FF), -11, 0, 5, 0, 0, 200)),
			Map.entry("glitter", new Drift(16, looks("air.twinkle.0", "air.twinkle.1", "air.twinkle.0"), dyed(0xFFD878, 0xFFF2C0), 2, 0, 6, 4, 1.4f, 210)),
			Map.entry("flour", new Drift(30, looks("fx.snow", "air.twinkle.0"), dyed(0xFFF2DC), 5, 3, 9, 0, 0, 130)),
			Map.entry("worries", new Drift(11, looks("air.ask", "air.dots", "air.ask"), dyed(0xB9B2D8, 0x9CA6CE), -5, 0, 7, 0, 0.7f, 185)),
			Map.entry("frost", new Drift(24, looks("air.twinkle.0", "air.twinkle.1", "air.twinkle.2", "air.twinkle.1"), dyed(0xD8F4FF, 0xFFFFFF, 0xB8D8FF), 4, -3, 3, 4, 1.2f, 230)),
			Map.entry("flakes", new Drift(20, looks("fx.snow"), dyed(0xFFFFFF), 12, -5, 6, 0, 0, 170)),
			Map.entry("feathers", new Drift(10, looks("air.feather.0", "air.feather.1"), dyed(0xFFFFFF, 0xE8DCF4, 0xFFE8D0), 7, 2, 22, 0.8f, 0, 210)),
			Map.entry("sunmotes", new Drift(20, looks("fx.mote", "air.twinkle.0"), dyed(0xFFD070, 0xFFF0B8), -8, 0, 8, 0, 1.6f, 210)));

	/** @param kind one of the kinds above, or several joined with a plus */
	static void draw(Canvas g, Atlas atlas, String kind, float time, float camX, float camY, float dark) {
		int plus = kind.indexOf('+');
		if (plus > 0) {
			draw(g, atlas, kind.substring(0, plus), time, camX, camY, dark);
			draw(g, atlas, kind.substring(plus + 1), time, camX, camY, dark);
			return;
		}
		switch (kind) {
			case "bats" -> bats(g, atlas, time);
			case "bees" -> bees(g, atlas, time, camX, camY);
			case "fireworks" -> fireworks(g, atlas, time, 2.6f, 3, 255);
			// one at a time, slow and faint
			case "calm_fireworks" -> fireworks(g, atlas, time, 7f, 1, 130);
			case "confetti" -> confetti(g, atlas, time, camX, camY);
			// time is torn here: it runs on, stops, and takes a few steps back
			case "ticks" -> drift(g, atlas, KINDS.get("motes"), torn(time), camX, camY, 1);
			// and here it hasn't moved for a thousand years
			case "held" -> drift(g, atlas, KINDS.get("sunmotes"), 4, camX, camY, 1);
			default -> {
				Drift d = KINDS.get(kind);
				if (d != null) {
					drift(g, atlas, d, time, camX, camY, kind.equals("fireflies") ? 0.6f + dark : 1);
				}
			}
		}
	}

	private static float torn(float time) {
		float t = time % 6;
		return (time - t) / 6 * 2.4f + (t < 2.6f ? t : t < 3.6f ? 2.6f : t < 4.4f ? 2.6f - (t - 3.6f) * 2.5f : 0.6f + (t - 4.4f) * 1.125f);
	}

	private static void drift(Canvas g, Atlas atlas, Drift d, float time, float camX, float camY, float bright) {
		int w = g.width() + 40;
		int h = g.height() + 40;
		// a wide window shows as many of them as it has room for, not the same few spread thin
		int count = Math.min(d.count * 3, Math.round(d.count * Math.max(1, w * h / (520f * 310))));
		for (int i = 0; i < count; i++) {
			float seed = i * 12.9898f;
			float bx = (float) ((Math.sin(seed) * 43758.5453) % 1 + 1) % 1 * w;
			float by = (float) ((Math.sin(seed * 1.7) * 24634.6345) % 1 + 1) % 1 * h;
			float px = bx + time * d.drift + (float) Math.sin(time * 0.6 + i) * d.sway - camX * 0.6f;
			float py = by + time * d.fall - camY * 0.6f;
			px = wrap(px, w) - 20;
			py = wrap(py, h) - 20;
			float pulse = d.pulse > 0 ? 0.35f + 0.65f * (float) Math.max(0, Math.sin(time * d.pulse + i * 1.3)) : 1f;
			int a = Math.max(0, Math.min(255, (int) (pulse * d.alpha * bright)));
			int look = d.turn > 0 ? (int) (time * d.turn + i * 1.7f) : i;
			Sprite s = atlas.get(d.looks[Math.floorMod(look, d.looks.length)]);
			g.sprite(s, px, py, 1, a << 24 | d.colours[i % d.colours.length]);
		}
	}

	/** Bees on their rounds: here for a moment, over there the next. */
	private static void bees(Canvas g, Atlas atlas, float time, float camX, float camY) {
		Sprite[] wings = {atlas.get("air.bee.0"), atlas.get("air.bee.1")};
		int w = g.width() + 60;
		int h = g.height() + 60;
		for (int i = 0; i < 9; i++) {
			float t = time * (0.7f + hash(i * 2.3f) * 0.5f) + i * 9;
			float x = hash(i * 5.1f) * w + (float) (Math.sin(t) * 34 + Math.sin(t * 2.7 + i) * 9);
			float y = hash(i * 8.9f) * h + (float) (Math.cos(t * 0.8) * 20 + Math.sin(t * 3.9 + i) * 4);
			g.sprite(wings[(int) (time * 16 + i) % 2], wrap(x - camX, w) - 30, wrap(y - camY, h) - 30, 1, 0xF0FFFFFF);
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
