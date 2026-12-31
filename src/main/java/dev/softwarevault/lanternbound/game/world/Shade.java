package dev.softwarevault.lanternbound.game.world;

import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Picture;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.util.Noise;

/**
 * Big slow things that pass over the land: the shadows of clouds on a fine day, banks of mist over
 * wet ground, and light that falls through leaves. None of it ever covers the open sky past the edge.
 */
final class Shade {
	/** What there is of it on one map. */
	enum Kind {
		NONE, CLOUDS, MIST, SUNBEAMS, MOONBEAMS, PRISM;

		static Kind of(MapData map) {
			return switch (map.set) {
				case "meadow", "fields", "wickby" -> map.dark < 0.1f ? CLOUDS : NONE;
				case "swamp", "lune", "worry", "dream" -> MIST;
				case "forest" -> SUNBEAMS;
				case "owl" -> MOONBEAMS;
				case "crystal" -> PRISM;
				default -> NONE;
			};
		}
	}

	private static final int T = Level.T;
	private static final int W = 256;
	/** Where each of the shapes starts in the picture, and how tall it is. */
	private static final int[][] CLOUDS = {{0, 128}, {128, 96}, {224, 112}};
	private static final int[][] BANKS = {{0, 48}, {48, 32}, {80, 48}};

	private static Picture clouds;
	private static Picture banks;

	private final Kind kind;
	private final MapData map;
	/** 0 for sky, 1 for land right at the edge of it, 2 for the middle of the land. */
	private final byte[] land;

	Shade(MapData map) {
		this.map = map;
		this.kind = Kind.of(map);
		this.land = new byte[map.width * map.height];
		for (int y = 0; y < map.height; y++) {
			for (int x = 0; x < map.width; x++) {
				if (!open(x, y)) {
					boolean edge = false;
					for (int d = 0; d < 9; d++) {
						edge |= open(x + d % 3 - 1, y + d / 3 - 1);
					}
					land[y * map.width + x] = (byte) (edge ? 1 : 2);
				}
			}
		}
	}

	private boolean open(int x, int y) {
		int cx = Math.max(0, Math.min(map.width - 1, x));
		int cy = Math.max(0, Math.min(map.height - 1, y));
		return map.ground[cy * map.width + cx].kind == Terrain.Kind.VOID;
	}

	private int land(int x, int y) {
		int cx = Math.max(0, Math.min(map.width - 1, x));
		int cy = Math.max(0, Math.min(map.height - 1, y));
		return land[cy * map.width + cx];
	}

	/** What lies on the ground: mist round everybody's ankles. */
	void under(Canvas g, float time, float camX, float camY) {
		if (kind == Kind.MIST && g.seen()) {
			if (banks == null) {
				banks = paint(BANKS, 0xDCE8F8, 38, 20, 3.6f, 61);
			}
			pass(g, banks, BANKS, 7, time, 4.5f, camX, camY);
		}
	}

	/** What falls on everything there is: the shadow of a cloud. */
	void over(Canvas g, float time, float camX, float camY) {
		if (kind == Kind.CLOUDS && g.seen()) {
			if (clouds == null) {
				clouds = paint(CLOUDS, 0x120E38, 66, 34, 1.15f, 23);
			}
			pass(g, clouds, CLOUDS, 4, time, 9, camX, camY);
		}
	}

	private static final int[] PRISM = {0x8AE6FF, 0xF4A2FF, 0xFFE08A, 0xA6FFC0};

	/** Light that comes in from above, over the dark. */
	void beams(Canvas g, Atlas atlas, float time, float camX, float camY) {
		if (kind != Kind.SUNBEAMS && kind != Kind.MOONBEAMS && kind != Kind.PRISM) {
			return;
		}
		int mw = map.width * T;
		int mh = map.height * T;
		int n = mw * mh / 28000;
		for (int i = 0; i < n; i++) {
			Sprite s = atlas.get("air.beam" + i % 3);
			// spread over the map like a badly shuffled pack of cards, so they never all stand in one corner
			float x = ((i * 0.618034f + 0.21f) % 1) * mw - s.w() / 2f - camX;
			float y = (i + 0.5f) / n * mh - s.h() * 0.7f + (Noise.unit(i, 3, 19) - 0.5f) * 60 - camY;
			if (x > g.width() || y > g.height() || x + s.w() < 0 || y + s.h() < 0) {
				continue;
			}
			// clouds pass up there, and one after the other they come and go
			float on = 0.5f + 0.5f * (float) Math.sin(time * (0.21f + 0.07f * (i % 3)) + i * 2.4f);
			int colour = kind == Kind.SUNBEAMS ? 0xFFF0B0 : kind == Kind.MOONBEAMS ? 0xA8BCF4 : PRISM[i % PRISM.length];
			int a = Math.round((kind == Kind.SUNBEAMS ? 104 : 78) * on * on);
			if (a > 2) {
				g.sprite(s, g.snap(x), g.snap(y), 1, a << 24 | colour);
			}
		}
	}

	/** Lets the shapes of a picture go by from left to right, and only draws what falls on land. */
	private void pass(Canvas g, Picture p, int[][] shapes, int count, float time, float speed, float camX, float camY) {
		int mw = map.width * T;
		int mh = map.height * T;
		int vw = g.width();
		int vh = g.height();
		for (int i = 0; i < count; i++) {
			int[] shape = shapes[i % shapes.length];
			float span = Math.max(mw, vw) + W + 60;
			float gone = (Noise.unit(i, 1, 37) * span + time * speed * (0.8f + 0.4f * Noise.unit(i, 2, 37))) % span;
			int x = Math.round(gone) - W - 30;
			int y = Math.round((i + 0.5f) / count * mh - shape[1] / 2f + (Noise.unit(i, 3, 37) - 0.5f) * 40);
			if (x + W < camX || x > camX + vw || y + shape[1] < camY || y > camY + vh) {
				continue;
			}
			// tile by tile, neighbours in a row put together
			for (int ty = Math.floorDiv(y, T); ty * T < y + shape[1]; ty++) {
				int top = Math.max(y, ty * T);
				int bottom = Math.min(y + shape[1], ty * T + T);
				if (bottom <= camY || top >= camY + vh) {
					continue;
				}
				int from = x;
				int now = land(Math.floorDiv(x, T), ty);
				for (int tx = Math.floorDiv(x, T) + 1; from < x + W; tx++) {
					int to = Math.min(x + W, tx * T);
					int next = to >= x + W ? -1 : land(tx, ty);
					if (next == now) {
						continue;
					}
					if (now > 0 && to > camX && from < camX + vw) {
						// the paler half of the picture is for the edge
						g.picture(p, from - camX, top - camY, from - x + (now == 1 ? W : 0), shape[0] + top - y, to - from, bottom - top);
					}
					from = to;
					now = next;
				}
			}
		}
	}

	/**
	 * A few heaps of round lumps under each other, once as they are and once more at half strength beside it.
	 *
	 * @param flat how much wider than tall the lumps are
	 */
	private static Picture paint(int[][] shapes, int colour, int strong, int faint, float flat, int seed) {
		int h = shapes[shapes.length - 1][0] + shapes[shapes.length - 1][1];
		int[] px = new int[W * 2 * h];
		for (int k = 0; k < shapes.length; k++) {
			int sh = shapes[k][1];
			int lumps = 9;
			float[] cx = new float[lumps];
			float[] cy = new float[lumps];
			float[] cr = new float[lumps];
			for (int i = 0; i < lumps; i++) {
				// the big ones in the middle, the small ones trailing off to both sides
				float side = (i + 0.5f) / lumps * 2 - 1;
				cr[i] = sh * (0.17f + 0.23f * (1 - side * side) + 0.09f * Noise.unit(i, k, seed));
				cx[i] = W / 2f + side * (W / 2f - cr[i] * flat - 5);
				cy[i] = Math.max(cr[i] + 5, Math.min(sh - cr[i] - 5, sh * (0.5f + 0.42f * (Noise.unit(i, k, seed + 1) - 0.5f))));
			}
			for (int y = 0; y < sh; y++) {
				for (int x = 0; x < W; x++) {
					float in = -99;
					for (int i = 0; i < lumps; i++) {
						in = Math.max(in, cr[i] - (float) Math.hypot((x + 0.5f - cx[i]) / flat, y + 0.5f - cy[i]));
					}
					int a = in > 4 ? strong : in > 0 ? faint : 0;
					if (a > 0) {
						int at = (shapes[k][0] + y) * W * 2 + x;
						px[at] = a << 24 | colour;
						px[at + W] = a / 2 << 24 | colour;
					}
				}
			}
		}
		return new Picture(W * 2, h, px);
	}
}
