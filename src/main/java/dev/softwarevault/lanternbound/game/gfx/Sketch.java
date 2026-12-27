package dev.softwarevault.lanternbound.game.gfx;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.util.Png;

/**
 * A canvas that only writes down what is drawn on it. Drawing on it costs next to nothing, so a
 * whole scene can be noted during one frame and then turned into real pixels somewhere else, on
 * another thread, with {@link #paint}. Only the sprites that were used are cut out of the atlas.
 */
public final class Sketch implements Canvas {
	/** Numbers per note: x, y, w or scale, h, colour. */
	private static final int N = 5;

	private int viewW;
	private int viewH;
	private int ox;
	private int oy;
	private int count;
	private int[] notes = new int[4096 * N];
	private Sprite[] sprites = new Sprite[4096];
	/** Where each note may draw: left, top, right, bottom. */
	private final List<int[]> clips = new ArrayList<>();
	private int[] clipOf = new int[4096];
	/** The notes that are parts of a picture made at run time. */
	private final Map<Integer, Cut> pictures = new HashMap<>();

	private record Cut(Picture picture, int u, int v) {
	}

	/** Draws from now on as if on a canvas of this size whose top left corner is at (x, y). */
	public void frameAt(int x, int y, int w, int h) {
		ox = x;
		oy = y;
		viewW = w;
		viewH = h;
		clips.add(new int[] {x, y, x + w, y + h});
	}

	@Override
	public int width() {
		return viewW;
	}

	@Override
	public int height() {
		return viewH;
	}

	private void note(Sprite s, int x, int y, int w, int h, int argb) {
		if (count == sprites.length) {
			sprites = Arrays.copyOf(sprites, count * 2);
			clipOf = Arrays.copyOf(clipOf, count * 2);
			notes = Arrays.copyOf(notes, count * 2 * N);
		}
		sprites[count] = s;
		clipOf[count] = clips.size() - 1;
		int i = count++ * N;
		notes[i] = x + ox;
		notes[i + 1] = y + oy;
		notes[i + 2] = w;
		notes[i + 3] = h;
		notes[i + 4] = argb;
	}

	@Override
	public void sprite(Sprite s, float x, float y, float size, int argb) {
		if (s == null || argb >>> 24 == 0) {
			return;
		}
		int scale = Math.max(1, Math.round(size));
		int px = Math.round(x);
		int py = Math.round(y);
		if (px + s.w() * scale <= 0 || py + s.h() * scale <= 0 || px >= viewW || py >= viewH) {
			return;
		}
		note(s, px, py, scale, 0, argb);
	}

	@Override
	public void rect(float x, float y, float w, float h, int argb) {
		int x0 = Math.round(x);
		int y0 = Math.round(y);
		int x1 = Math.round(x + w);
		int y1 = Math.round(y + h);
		if (argb >>> 24 == 0 || x1 <= x0 || y1 <= y0) {
			return;
		}
		note(null, x0, y0, x1 - x0, y1 - y0, argb);
	}

	@Override
	public void picture(Picture p, float x, float y, int u, int v, int w, int h) {
		int px = Math.round(x);
		int py = Math.round(y);
		if (px + w <= 0 || py + h <= 0 || px >= viewW || py >= viewH) {
			return;
		}
		note(null, px, py, w, h, 0);
		pictures.put(count - 1, new Cut(p, u, v));
	}

	/** Turns the notes into pixels, w by h of them, all opaque. Reads the atlas pages it needs from the game's files. */
	public int[] paint(Atlas atlas, int w, int h) throws IOException {
		Map<Sprite, int[]> cut = cutOut(atlas);
		int[] out = new int[w * h];
		Arrays.fill(out, 0xFF0B0814);
		for (int k = 0; k < count; k++) {
			int i = k * N;
			int[] c = clips.get(clipOf[k]);
			int left = Math.max(0, c[0]);
			int top = Math.max(0, c[1]);
			int right = Math.min(w, c[2]);
			int bottom = Math.min(h, c[3]);
			Cut cutout = pictures.get(k);
			if (cutout != null) {
				copy(out, w, cutout, notes[i], notes[i + 1], notes[i + 2], notes[i + 3], left, top, right, bottom);
			} else if (sprites[k] == null) {
				fill(out, w, Math.max(left, notes[i]), Math.max(top, notes[i + 1]), Math.min(right, notes[i] + notes[i + 2]),
						Math.min(bottom, notes[i + 1] + notes[i + 3]), notes[i + 4]);
			} else {
				stamp(out, w, sprites[k], cut.get(sprites[k]), notes[i], notes[i + 1], notes[i + 2], notes[i + 4], left, top, right, bottom);
			}
		}
		return out;
	}

	private static void copy(int[] out, int w, Cut c, int x, int y, int cw, int ch, int left, int top, int right, int bottom) {
		int x0 = Math.max(left, x);
		int x1 = Math.min(right, x + Math.min(cw, c.picture.w - c.u));
		int y1 = Math.min(bottom, y + Math.min(ch, c.picture.h - c.v));
		for (int yy = Math.max(top, y); yy < y1; yy++) {
			int from = (yy - y + c.v) * c.picture.w + c.u - x;
			for (int xx = x0; xx < x1; xx++) {
				int p = c.picture.argb[from + xx];
				if (p >>> 24 != 0) {
					out[yy * w + xx] = p >>> 24 == 255 ? p : over(out[yy * w + xx], p >>> 24, p >> 16 & 255, p >> 8 & 255, p & 255);
				}
			}
		}
	}

	private Map<Sprite, int[]> cutOut(Atlas atlas) throws IOException {
		Map<Sprite, int[]> cut = new IdentityHashMap<>();
		Map<Integer, List<Sprite>> byPage = new HashMap<>();
		for (int k = 0; k < count; k++) {
			Sprite s = sprites[k];
			if (s != null && cut.putIfAbsent(s, new int[s.w() * s.h()]) == null) {
				byPage.computeIfAbsent(s.page(), p -> new ArrayList<>()).add(s);
			}
		}
		for (Map.Entry<Integer, List<Sprite>> e : byPage.entrySet()) {
			String file = "/assets/lanternbound/textures/atlas/" + atlas.pageFile(e.getKey());
			try (InputStream in = Sketch.class.getResourceAsStream(file)) {
				if (in == null) {
					throw new IOException("missing " + file);
				}
				List<Sprite> wanted = e.getValue();
				Png.read(new BufferedInputStream(in, 1 << 16), (y, row) -> {
					for (Sprite s : wanted) {
						if (y < s.v() || y >= s.v() + s.h()) {
							continue;
						}
						int[] px = cut.get(s);
						int at = (y - s.v()) * s.w();
						int b = s.u() * 4;
						for (int x = 0; x < s.w(); x++, b += 4) {
							px[at + x] = (row[b + 3] & 255) << 24 | (row[b] & 255) << 16 | (row[b + 1] & 255) << 8 | row[b + 2] & 255;
						}
					}
				});
			}
		}
		return cut;
	}

	private static void fill(int[] out, int w, int x0, int y0, int x1, int y1, int argb) {
		for (int y = y0; y < y1; y++) {
			for (int x = x0; x < x1; x++) {
				out[y * w + x] = over(out[y * w + x], argb >>> 24, argb >> 16 & 255, argb >> 8 & 255, argb & 255);
			}
		}
	}

	private static void stamp(int[] out, int w, Sprite s, int[] px, int sx, int sy, int scale, int tint, int left, int top, int right, int bottom) {
		int ta = tint >>> 24;
		int tr = tint >> 16 & 255;
		int tg = tint >> 8 & 255;
		int tb = tint & 255;
		int y1 = Math.min(bottom, sy + s.h() * scale);
		int x1 = Math.min(right, sx + s.w() * scale);
		for (int y = Math.max(top, sy); y < y1; y++) {
			int row = (y - sy) / scale * s.w();
			for (int x = Math.max(left, sx); x < x1; x++) {
				int p = px[row + (x - sx) / scale];
				if (p >>> 24 != 0) {
					out[y * w + x] = over(out[y * w + x], (p >>> 24) * ta / 255, (p >> 16 & 255) * tr / 255, (p >> 8 & 255) * tg / 255,
							(p & 255) * tb / 255);
				}
			}
		}
	}

	private static int over(int under, int a, int r, int g, int b) {
		if (a >= 255) {
			return 0xFF000000 | r << 16 | g << 8 | b;
		}
		int ia = 255 - a;
		return 0xFF000000 | ((under >> 16 & 255) * ia + r * a) / 255 << 16 | ((under >> 8 & 255) * ia + g * a) / 255 << 8
				| ((under & 255) * ia + b * a) / 255;
	}
}
