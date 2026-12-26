package dev.softwarevault.lanternbound.game.world;

import java.util.List;

import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Picture;
import dev.softwarevault.lanternbound.game.util.Noise;

/**
 * Water that moves or lava that glows: one square texture in a few frames that fits onto itself on
 * every side. It is laid out under the painted ground, which has holes where the liquid shows.
 */
final class Liquid {
	static final int SIZE = 128;
	private static final int FRAMES = 8;
	private static final int ACROSS = 4;
	private static final float TAU = (float) (Math.PI * 2);

	private final String key;
	private final Picture frames;
	private final float pace;

	private Liquid(String key, Picture frames, float pace) {
		this.key = key;
		this.frames = frames;
		this.pace = pace;
	}

	private static Liquid last;

	/** The liquid of a tile set. The last one made is kept, since most journeys stay in one place. */
	static synchronized Liquid of(boolean lava, String set) {
		String name = lava ? "lava" : "water";
		String key = name + " " + (Ramps.own(name, set) ? set : "-");
		if (last == null || !last.key.equals(key)) {
			int[] ramp = Ramps.of(name, set);
			int[] px = new int[SIZE * ACROSS * SIZE * (FRAMES / ACROSS)];
			for (int f = 0; f < FRAMES; f++) {
				paint(px, f, ramp, lava);
			}
			last = new Liquid(key, new Picture(SIZE * ACROSS, SIZE * (FRAMES / ACROSS), px), lava ? 3.2f : 5f);
		}
		return last;
	}

	private static void paint(int[] px, int frame, int[] ramp, boolean lava) {
		int nx = lava ? 4 : 6;
		int ny = lava ? 5 : 9;
		float cw = SIZE / (float) nx;
		float ch = SIZE / (float) ny;
		float ratio = cw / ch;
		float turn = frame / (float) FRAMES;
		float sway = lava ? 0.07f : 0.26f;
		// where the middle of every cell is in this frame; each one goes round in its own little circle
		float[] mx = new float[nx * ny];
		float[] my = new float[nx * ny];
		for (int y = 0; y < ny; y++) {
			for (int x = 0; x < nx; x++) {
				int h = Noise.hash(x, y, 4711);
				float phase = (h & 255) / 255f + turn;
				mx[y * nx + x] = (x + 0.2f + (h >> 8 & 255) / 425f + sway * (float) Math.sin(phase * TAU)) * cw;
				my[y * nx + x] = (y + 0.2f + (h >> 16 & 255) / 425f + sway * (float) Math.cos(phase * TAU)) * ch;
			}
		}
		int left = frame % ACROSS * SIZE;
		int top = frame / ACROSS * SIZE;
		for (int y = 0; y < SIZE; y++) {
			int cy = (int) (y / ch);
			for (int x = 0; x < SIZE; x++) {
				int cx = (int) (x / cw);
				float a = Float.MAX_VALUE;
				float b = Float.MAX_VALUE;
				float c = Float.MAX_VALUE;
				int id = 0;
				for (int j = cy - 1; j <= cy + 1; j++) {
					int wy = Math.floorMod(j, ny);
					for (int i = cx - 1; i <= cx + 1; i++) {
						int wx = Math.floorMod(i, nx);
						int at = wy * nx + wx;
						float dx = x - mx[at] - (i - wx) * cw;
						float dy = (y - my[at] - (j - wy) * ch) * ratio;
						float d = dx * dx + dy * dy;
						if (d < a) {
							c = b;
							b = a;
							a = d;
							id = at;
						} else if (d < b) {
							c = b;
							b = d;
						} else if (d < c) {
							c = d;
						}
					}
				}
				a = (float) Math.sqrt(a);
				b = (float) Math.sqrt(b);
				c = (float) Math.sqrt(c);
				px[(top + y) * SIZE * ACROSS + left + x] = lava ? lava(ramp, x, y, b - a, id, turn) : water(ramp, x, y, b - a, c - a, turn);
			}
		}
	}

	private static int water(int[] r, int x, int y, float seam, float knot, float turn) {
		// slow, wide swells, and a net of light that only shows here and there
		float swell = (float) (Math.sin((x + 2 * y) * TAU / SIZE + turn * TAU) + Math.sin((2 * x - y) * TAU / SIZE + 1 - turn * TAU));
		int base = swell > 0.9f ? Ramps.mix(r[2], r[3], 0.2f) : swell < -0.9f ? Ramps.mix(r[2], r[1], 0.22f) : r[2];
		float shown = (float) (Math.sin(3 * x * TAU / SIZE + 2 * Math.sin(2 * y * TAU / SIZE)) + Math.sin((4 * y - x) * TAU / SIZE + turn * TAU));
		if (shown < -0.2f) {
			return base;
		}
		if (knot < 2.2f && shown > 0.7f) {
			return r[4];
		}
		return seam < 1.3f ? Ramps.mix(base, r[3], shown > 0.6f ? 0.85f : 0.45f) : base;
	}

	private static int lava(int[] r, int x, int y, float seam, int id, float turn) {
		// plates of crust drift on the glow; where it runs hot they thin out and the light comes through
		float beat = 0.5f + 0.5f * (float) Math.sin((turn + (Noise.hash(id, 3, 99) & 255) / 255f) * TAU);
		float hot = (float) (Math.sin((x + y) * TAU / SIZE + 2 * Math.sin(y * TAU / SIZE)) + Math.sin((2 * x - y) * TAU / SIZE + 1.7 + turn * TAU)) * 0.5f;
		float open = Math.max(0, hot + 0.25f) * 5.5f + beat;
		if (seam < 0.5f + open * 0.7f) {
			return hot > 0.45f ? r[5] : r[4];
		}
		if (seam < 1.5f + open) {
			return r[3];
		}
		if (seam < 2.7f + open * 1.1f) {
			return r[2];
		}
		if (seam < 4.4f + open * 1.2f) {
			return r[1];
		}
		int crust = (id & 1) == 0 ? r[0] : Ramps.mix(r[0], 0xFF2A0A10, 0.45f);
		return (Noise.hash(x, y, 5) & 31) == 0 ? Ramps.mix(crust, r[1], 0.5f) : crust;
	}

	/** Draws the pieces in view. Each is {x, y, w, h} in the world and {u, v} in the texture. */
	void draw(Canvas g, List<int[]> pieces, float camX, float camY, float time) {
		int f = (int) (time * pace) % FRAMES;
		int u = f % ACROSS * SIZE;
		int v = f / ACROSS * SIZE;
		for (int[] p : pieces) {
			float x = p[0] - camX;
			float y = p[1] - camY;
			if (x + p[2] > 0 && y + p[3] > 0 && x < g.width() && y < g.height()) {
				g.picture(frames, x, y, u + p[4], v + p[5], p[2], p[3]);
			}
		}
	}
}
