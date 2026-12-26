package dev.softwarevault.lanternbound.game.world;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * The colours of every kind of ground, dark to light, for each tile set. They come from the same
 * tables the sprites are drawn with (tools/art writes them out), so ground and props match.
 */
final class Ramps {
	private static final String FILE = "/assets/lanternbound/content/ground.txt";
	private static Map<String, int[]> all;

	private Ramps() {
	}

	private static synchronized Map<String, int[]> all() {
		if (all == null) {
			Map<String, int[]> m = new HashMap<>();
			try (InputStream raw = Ramps.class.getResourceAsStream(FILE)) {
				if (raw == null) {
					throw new IllegalStateException("missing " + FILE);
				}
				BufferedReader in = new BufferedReader(new InputStreamReader(raw, StandardCharsets.UTF_8));
				String line;
				while ((line = in.readLine()) != null) {
					String[] p = line.split(" ");
					if (!p[0].equals("ramp")) {
						continue;
					}
					int[] c = new int[p.length - 3];
					for (int i = 0; i < c.length; i++) {
						c[i] = 0xFF000000 | Integer.parseInt(p[i + 3], 16);
					}
					m.put(p[1] + " " + p[2], c);
				}
			} catch (IOException e) {
				throw new IllegalStateException("could not read " + FILE, e);
			}
			all = m;
		}
		return all;
	}

	/** The colours of a ground in this tile set, or its usual ones when the set has none of its own. */
	static int[] of(String name, String set) {
		int[] r = all().get(name + " " + set);
		if (r == null) {
			r = all().get(name + " -");
		}
		if (r == null) {
			throw new IllegalStateException("no colours for " + name);
		}
		return r;
	}

	/** Whether the set has its own colours for it. */
	static boolean own(String name, String set) {
		return all().containsKey(name + " " + set);
	}

	/** Steps between two colours of a ramp. */
	static final int FINE = 4;

	/** The ramp with finer steps put in between its colours, always seventeen of them or more. */
	static int[] tones(int[] r) {
		int n = Math.max(5, r.length);
		int[] full = new int[n];
		for (int i = 0; i < n; i++) {
			full[i] = i < r.length ? r[i] : mix(r[r.length - 1], 0xFFFFFFFF, 0.18f * (i - r.length + 1));
		}
		int[] out = new int[(n - 1) * FINE + 1];
		for (int i = 0; i < out.length; i++) {
			int k = i / FINE;
			out[i] = i % FINE == 0 ? full[k] : mix(full[k], full[k + 1], (i % FINE) / (float) FINE);
		}
		return out;
	}

	static int mix(int a, int b, float t) {
		int r = Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
		int g = Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
		int l = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
		return 0xFF000000 | r << 16 | g << 8 | l;
	}
}
