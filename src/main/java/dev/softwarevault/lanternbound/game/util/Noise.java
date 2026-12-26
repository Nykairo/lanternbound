package dev.softwarevault.lanternbound.game.util;

/** Smooth and scattered randomness that depends only on where you look, never on the order. */
public final class Noise {
	private Noise() {
	}

	/** A well mixed number for a point. */
	public static int hash(int x, int y, int seed) {
		int h = x * 0x27D4EB2F ^ y * 0x165667B1 ^ seed * 0x9E3779B1;
		h ^= h >>> 15;
		h *= 0x85EBCA77;
		h ^= h >>> 13;
		h *= 0xC2B2AE3D;
		return h ^ h >>> 16;
	}

	/** 0 up to 1 for a point. */
	public static float unit(int x, int y, int seed) {
		return (hash(x, y, seed) >>> 8) / (float) (1 << 24);
	}

	/** Soft hills between 0 and 1, about one every period pixels. */
	public static float smooth(float x, float y, float period, int seed) {
		float gx = x / period;
		float gy = y / period;
		int ix = floor(gx);
		int iy = floor(gy);
		float fx = gx - ix;
		float fy = gy - iy;
		fx = fx * fx * (3 - 2 * fx);
		fy = fy * fy * (3 - 2 * fy);
		float a = unit(ix, iy, seed);
		float b = unit(ix + 1, iy, seed);
		float c = unit(ix, iy + 1, seed);
		float d = unit(ix + 1, iy + 1, seed);
		float top = a + (b - a) * fx;
		return top + (c + (d - c) * fx - top) * fy;
	}

	/** Like {@link #smooth}, but two hills on different slants, so nothing lines up with the screen. */
	public static float soft(float x, float y, float period, int seed) {
		float a = smooth(x * 0.8f - y * 0.6f, x * 0.6f + y * 0.8f, period, seed);
		float b = smooth(x * 0.6f + y * 0.8f + 311, y * 0.6f - x * 0.8f, period * 0.83f, seed + 7919);
		return 0.5f + (a + b - 1) * 0.72f;
	}

	/**
	 * A {@link #soft} field worked out ahead on a coarse grid. Reading a pixel of it costs a fraction
	 * of the real thing, and hills this wide look the same.
	 */
	public static final class Field {
		private static final int STEP = 4;
		private final int left;
		private final int top;
		private final int across;
		private final float[] v;

		public Field(int left, int top, int w, int h, float period, int seed) {
			this.left = left;
			this.top = top;
			this.across = w / STEP + 2;
			int down = h / STEP + 2;
			v = new float[across * down];
			for (int y = 0; y < down; y++) {
				for (int x = 0; x < across; x++) {
					v[y * across + x] = soft(left + x * STEP, top + y * STEP, period, seed);
				}
			}
		}

		public float at(int x, int y) {
			int gx = x - left;
			int gy = y - top;
			int i = gy / STEP * across + gx / STEP;
			float fx = (gx % STEP) / (float) STEP;
			float fy = (gy % STEP) / (float) STEP;
			float a = v[i] + (v[i + 1] - v[i]) * fx;
			float b = v[i + across] + (v[i + across + 1] - v[i + across]) * fx;
			return a + (b - a) * fy;
		}
	}

	public static int floor(float v) {
		int i = (int) v;
		return v < i ? i - 1 : i;
	}

	/** Points strewn over a loose grid, and which of them is nearest: stones, scales, plates of crust. */
	public static final class Cells {
		private static final int[] NEAR_X = {0, 0, -1, 1, 0, -1, 1, -1, 1};
		private static final int[] NEAR_Y = {0, -1, 0, 0, 1, -1, -1, 1, 1};
		/** Which point is nearest, as a random number of its own. */
		public int id;
		/** How far the nearest and the second nearest point are, in pixels. */
		public float near;
		public float next;
		/** From the nearest point to where we looked. */
		public float dx;
		public float dy;

		/**
		 * @param w      how wide a cell of the grid is
		 * @param h      how tall it is; distances are measured as if cells were square
		 * @param jitter 0 = the points sit on the grid, 1 = anywhere in their cell
		 */
		public void look(float x, float y, float w, float h, float jitter, int seed) {
			int ix = floor(x / w);
			int iy = floor(y / h);
			float ratio = w / h;
			near = Float.MAX_VALUE;
			next = Float.MAX_VALUE;
			for (int k = 0; k < 9; k++) {
				int cx = ix + NEAR_X[k];
				int cy = iy + NEAR_Y[k];
				// a cell whose closest corner is already too far away can't matter any more
				float gapX = NEAR_X[k] == 0 ? 0 : NEAR_X[k] < 0 ? x - ix * w : (ix + 1) * w - x;
				float gapY = NEAR_Y[k] == 0 ? 0 : (NEAR_Y[k] < 0 ? y - iy * h : (iy + 1) * h - y) * ratio;
				if (gapX * gapX + gapY * gapY >= next) {
					continue;
				}
				int hsh = hash(cx, cy, seed);
				float px = (cx + 0.5f + jitter * ((hsh & 1023) / 1023f - 0.5f)) * w;
				float py = (cy + 0.5f + jitter * ((hsh >> 10 & 1023) / 1023f - 0.5f)) * h;
				float ddx = x - px;
				float ddy = (y - py) * ratio;
				float d = ddx * ddx + ddy * ddy;
				if (d < near) {
					next = near;
					near = d;
					id = hsh;
					dx = ddx;
					dy = ddy / ratio;
				} else if (d < next) {
					next = d;
				}
			}
			near = (float) Math.sqrt(near);
			next = (float) Math.sqrt(next);
		}

		/** 0 on the seam between two cells, growing toward the middle. */
		public float seam() {
			return next - near;
		}
	}
}
