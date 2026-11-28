package dev.softwarevault.lanternbound.game.util;

/** Small seedable xorshift generator. Deterministic across platforms, unlike Math.random. */
public final class Rng {
	private long state;

	public Rng(long seed) {
		setSeed(seed);
	}

	public void setSeed(long seed) {
		// splitmix the seed so neighbouring seeds don't produce neighbouring streams
		long z = seed + 0x9E3779B97F4A7C15L;
		z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
		state = z ^ (z >>> 31);
		if (state == 0) {
			state = 0x2545F4914F6CDD1DL;
		}
	}

	public long nextLong() {
		long x = state;
		x ^= x << 13;
		x ^= x >>> 7;
		x ^= x << 17;
		state = x;
		return x;
	}

	/** Uniform int in [0, bound). */
	public int nextInt(int bound) {
		if (bound <= 0) {
			return 0;
		}
		return (int) Math.floorMod(nextLong() >>> 1, (long) bound);
	}

	/** Uniform int in [min, max]. */
	public int range(int min, int max) {
		return min + nextInt(max - min + 1);
	}

	public float nextFloat() {
		return (nextLong() >>> 40) / (float) (1L << 24);
	}

	public float range(float min, float max) {
		return min + nextFloat() * (max - min);
	}

	public boolean chance(double p) {
		return nextFloat() < p;
	}

	public <T> T pick(T[] items) {
		return items[nextInt(items.length)];
	}

	public <T> T pick(java.util.List<T> items) {
		return items.get(nextInt(items.size()));
	}

	/** Stable hash for building seeds out of strings and numbers. */
	public static long hash(Object... parts) {
		long h = 1125899906842597L;
		for (Object p : parts) {
			String s = String.valueOf(p);
			for (int i = 0; i < s.length(); i++) {
				h = 31 * h + s.charAt(i);
			}
			h = h * 0x100000001B3L ^ 0x7F;
		}
		return h;
	}
}
