package dev.softwarevault.lanternbound.game.world;

import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Picture;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.util.Noise;

/**
 * What you see past the edge of a floating island: a painted sky, other islands a long way off, and
 * clouds passing below and above them. The painting never moves, so it is made once per window size.
 */
public final class Sky {
	private Sky() {
	}

	/** Colours from the top of the sky to the bottom, what the clouds are dyed with, and the far islands. */
	private enum Kind {
		DAY(false, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF5AA2DA, 0xFF84C6EC, 0xFFB4E0F4, 0xFFC4E6F2, 0xFF96CAEC, 0xFF6CAADC, 0xFF4E8AC8),
		DUSK(false, 0xE0F0B8B0, 0xFFC08AA0, 0xFF2C2460, 0xFF5D3E86, 0xFFA85C84, 0xFFE08C74, 0xFFF9C88A),
		NIGHT(true, 0xC0585C9C, 0xFF44427C, 0xFF090820, 0xFF13123A, 0xFF211E56, 0xFF332E74, 0xFF4A4490),
		VOID(true, 0xE0FFFFFF, 0xFF4A3670, 0xFF06040E, 0xFF100A22, 0xFF1D1238, 0xFF2E1B52, 0xFF46286C),
		DEEP(true, 0xB0B0A8D8, 0xFF2C2A54, 0xFF03020A, 0xFF070618, 0xFF0D0B28, 0xFF15123A, 0xFF1F1B4C),
		DAWN(true, 0xE0E8A8B0, 0xFF9A6A94, 0xFF14163A, 0xFF33306A, 0xFF7A4C84, 0xFFCC7E84, 0xFFFBC48C),
		/** The one evening that doesn't end: nothing in it moves, not even the clouds. */
		HELD(false, 0xD8FFC08A, 0xFFB06A62, 0xFF4A2356, 0xFF86365C, 0xFFC4545A, 0xFFEE8048, 0xFFFFB054, 0xFFFFD27C),
		MIST(false, 0xD0D6D4DE, 0xFF9A98AA, 0xFF77768A, 0xFF8F8EA1, 0xFFA8A7B6, 0xFFC0BFCA, 0xFFB2B1BE, 0xFF9C9BAC, 0xFF8A899B),
		TITLE(true, 0, 0, 0xFF090719, 0xFF100C28, 0xFF1C1440, 0xFF371D50, 0xFF6E3658, 0xFFBC6A5C, 0xFF6E3658);

		final boolean stars;
		final int clouds;
		final int isles;
		final int[] stops;

		Kind(boolean stars, int clouds, int isles, int... stops) {
			this.stars = stars;
			this.clouds = clouds;
			this.isles = isles;
			this.stops = stops;
		}
	}

	private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
	private static final int STEPS = 34;

	private static Picture painted;
	private static Kind paintedKind;

	/**
	 * @param lanterns how many isles have their light back: at night they are out there, small and gold
	 * @param sunX     where the sun stands in the world, for the evening that is being held
	 */
	static void draw(Canvas g, Atlas atlas, String sky, float time, float camX, float camY, int lanterns, float sunX) {
		Kind kind = switch (sky) {
			case "day" -> Kind.DAY;
			case "dusk" -> Kind.DUSK;
			case "night" -> Kind.NIGHT;
			case "void" -> Kind.VOID;
			case "deep" -> Kind.DEEP;
			case "dawn" -> Kind.DAWN;
			case "mist" -> Kind.MIST;
			case "held" -> Kind.HELD;
			default -> null;
		};
		if (kind == null || !g.seen()) {
			return;
		}
		int w = g.width();
		int h = g.height();
		g.picture(painting(kind, w, h), 0, 0, 0, 0, w, h);
		if (kind.stars) {
			Sprite star = atlas.get("fx.star");
			for (int i = 0; i < 16; i++) {
				float sx = Noise.unit(i, 1, 77) * w;
				float sy = Noise.unit(i, 2, 77) * h * (kind == Kind.DAWN ? 0.4f : 1);
				int a = (int) (110 + 110 * Math.sin(time * 1.7 + i * 2.1));
				g.sprite(star, sx, sy, 1, Math.max(20, a) << 24 | 0xFFFFFF);
			}
		}
		if (kind == Kind.HELD) {
			time = 0;
			Sprite sun = atlas.get("sky.heldsun");
			g.sprite(sun, g.snap(sunX - camX - sun.w() / 2f), g.snap(36 - camY - sun.h()), 1, Canvas.WHITE);
		}
		if (kind == Kind.NIGHT && lanterns > 0) {
			lit(g, atlas, time, w, h, lanterns);
		}
		if (kind == Kind.NIGHT || kind == Kind.VOID) {
			falling(g, time, w, h);
		}
		// far islands hang almost still, clouds go past them at their own pace
		for (int i = 0; i < 3; i++) {
			Sprite isle = atlas.get("sky.isle" + i);
			float span = w + isle.w() + 80;
			float x = wrap(i * 211 + 60 - camX * 0.09f + time * 0.35f, span) - isle.w() - 20;
			float y = wrap(i * 97 + 24 - camY * 0.07f, h + 60f) - 40 + (float) Math.sin(time * 0.35f + i * 2) * 2;
			g.sprite(isle, x, y, 1, kind.isles);
		}
		boolean dark = kind == Kind.VOID || kind == Kind.DEEP;
		for (int i = 0; i < 8; i++) {
			int size = i % 3 == 0 ? 0 : i % 3 == 1 ? 1 : 2;
			Sprite cloud = atlas.get((dark ? "sky.dark" : "sky.cloud") + size);
			float near = 0.14f + size * 0.09f;
			float span = w + cloud.w() + 40;
			float x = wrap(i * 173 + time * (2 + size * 1.6f) - camX * near, span) - cloud.w() - 10;
			float y = wrap(i * 61 + 13 - camY * near * 0.8f, h + 70f) - 40;
			g.sprite(cloud, x, y, 1, kind.clouds);
		}
	}

	/** Now and then a star lets go. It's over before you can say so. */
	private static void falling(Canvas g, float time, int w, int h) {
		float every = 7.5f;
		int n = (int) (time / every);
		float t = (time - n * every) / 0.8f;
		if (t > 1) {
			return;
		}
		float x = (0.1f + 0.8f * Noise.unit(n, 1, 67)) * w;
		float y = Noise.unit(n, 2, 67) * h * 0.7f;
		int way = Noise.unit(n, 3, 67) < 0.5f ? -1 : 1;
		float bright = (float) Math.sin(t * Math.PI);
		for (int i = 0; i < 22; i++) {
			// the tail thins out behind it
			float back = i / 22f;
			float gone = t * 92 - i * 1.6f;
			if (gone < 0) {
				break;
			}
			int a = Math.round(235 * bright * (1 - back) * (1 - back));
			g.rect(Math.round(x + way * gone), Math.round(y + gone * 0.46f), i < 2 ? 2 : 1, 1, a << 24 | 0xFFF6DE);
		}
	}

	/** Every lantern that burns again, and all the little ones that were lit from it. */
	private static void lit(Canvas g, Atlas atlas, float time, int w, int h, int lanterns) {
		Sprite glow = atlas.get("fx.glow_s");
		int n = Math.min(66, lanterns * 5);
		for (int i = 0; i < n; i++) {
			float x = Noise.unit(i, 6, 53) * w;
			float y = Noise.unit(i, 7, 53) * h;
			float beat = 0.8f + 0.2f * (float) Math.sin(time * (1.1f + i % 4 * 0.3f) + i * 1.9f);
			boolean near = i % 5 == 0;
			if (near) {
				g.sprite(glow, x - glow.w() / 2f, y - glow.h() / 2f, 1, Math.round(70 * beat) << 24 | 0xFFC060);
			}
			int size = near ? 2 : 1;
			g.rect(Math.round(x), Math.round(y), size, size, Math.round((near ? 255 : 190) * beat) << 24 | (near ? 0xFFE9A8 : 0xFFD27A));
		}
	}

	/** Where the islands of the title hang: which one, how high (as a share of the window), how fast, and a head start. */
	private static final float[][] TITLE_ISLES = {{4, 0.36f, 1.6f, 0.62f}, {3, 0.45f, 2.1f, 0.14f}, {1, 0.52f, 3.2f, 0.84f},
			{2, 0.66f, 3.8f, 0.38f}, {0, 0.60f, 4.4f, 0.02f}};

	/**
	 * Behind the title, the memorial and the credits: islands asleep over a sea of cloud, in front of a
	 * sunset that never ends, and lanterns on their way up.
	 *
	 * @param lx where every lantern is across the window, from 0 to 1
	 * @param ly the same from top to bottom; it may run a little past both ends
	 * @param ls how fast each one rises; the quick ones are the near ones
	 */
	public static void title(Canvas g, Atlas atlas, float time, float[] lx, float[] ly, float[] ls) {
		int w = g.width();
		int h = g.height();
		if (g.seen()) {
			g.picture(painting(Kind.TITLE, w, h), 0, 0, 0, 0, w, h);
		}
		Sprite star = atlas.get("fx.star");
		for (int i = 0; i < 14; i++) {
			// each one flares up now and then and is hardly there in between
			float tw = Math.max(0, (float) Math.sin(time * (0.5 + i % 5 * 0.17) + i * 2.1));
			g.sprite(star, Noise.unit(i, 1, 41) * w, Noise.unit(i, 2, 41) * h * 0.5f, 1, Math.round(14 + 170 * tw * tw) << 24 | 0xFFF6DE);
		}
		falling(g, time, w, h / 2);
		lanterns(g, atlas, time, lx, ly, ls, false);
		for (int i = 0; i < TITLE_ISLES.length; i++) {
			float[] q = TITLE_ISLES[i];
			if (i == 2) {
				strip(g, atlas.get("title.bank0"), time * 2.4f, h - 62);
			}
			Sprite isle = atlas.get("title.isle" + (int) q[0]);
			float span = Math.max(w, 420) + isle.w() + 30;
			float x = wrap(q[3] * span - time * q[2], span) - isle.w() - 15;
			// the grass of every island lies a fixed way down its picture
			g.sprite(isle, x, h * q[1] - isle.h() * 0.45f + (float) Math.sin(time * 0.4f + i * 1.9f) * 2, 1, Canvas.WHITE);
		}
		strip(g, atlas.get("title.bank1"), time * 6 + 90, h - 42);
		lanterns(g, atlas, time, lx, ly, ls, true);
	}

	private static void strip(Canvas g, Sprite s, float gone, float y) {
		for (float x = -(gone % s.w()); x < g.width(); x += s.w()) {
			g.sprite(s, x, y, 1, Canvas.WHITE);
		}
	}

	private static void lanterns(Canvas g, Atlas atlas, float time, float[] lx, float[] ly, float[] ls, boolean near) {
		Sprite glow = atlas.get("fx.glow_s");
		for (int i = 0; i < lx.length; i++) {
			if (ls[i] > 1 != near) {
				continue;
			}
			Sprite lantern = atlas.get(near ? "title.lantern_big" : "title.lantern");
			float x = lx[i] * g.width() + (float) Math.sin(time * 0.8f + i) * 6;
			float y = ly[i] * g.height();
			float a = Math.max(0, Math.min(1, Math.min(ly[i] * 3, (1.1f - ly[i]) * 4)));
			g.sprite(glow, x - glow.w() / 2f, y - glow.h() / 2f, 1, Math.round((near ? 90 : 55) * a) << 24 | 0xFFC060);
			g.sprite(lantern, x - lantern.ox(), y - lantern.oy(), 1, Math.round(255 * a) << 24 | 0xFFFFFF);
		}
	}

	private static float wrap(float v, float span) {
		float r = v % span;
		return r < 0 ? r + span : r;
	}

	private static Picture painting(Kind kind, int w, int h) {
		if (painted == null || paintedKind != kind || painted.w != w || painted.h != h) {
			painted = new Picture(w, h, paint(kind, w, h));
			paintedKind = kind;
		}
		return painted;
	}

	/** A colour somewhere on the way down, t from 0 to 1. */
	private static int gradient(int[] stops, float t) {
		float at = Math.max(0, Math.min(0.9999f, t)) * (stops.length - 1);
		int i = (int) at;
		return Ramps.mix(stops[i], stops[i + 1], at - i);
	}

	private static int[] paint(Kind kind, int w, int h) {
		int[] shades = new int[STEPS + 2];
		for (int i = 0; i < shades.length; i++) {
			shades[i] = gradient(kind.stops, i / (float) STEPS);
		}
		int[] px = new int[w * h];
		for (int y = 0; y < h; y++) {
			float t = (y + 0.5f) / h;
			for (int x = 0; x < w; x++) {
				float at = t * STEPS;
				switch (kind) {
					case DAY -> {
						// a bank of cloud low down, far behind everything
						float n = Noise.soft(x, y * 2.4f, 64, 5) * 0.7f + Noise.soft(x, y * 2.4f, 21, 6) * 0.3f;
						at += n > 0.86f - t * 0.5f ? 5 : 0;
					}
					case DUSK, DAWN, HELD -> {
						// long streaks that catch the light from under the edge of the world
						float n = Noise.soft(x * 0.3f, y * 2.6f, 26, 7) * 0.7f + Noise.soft(x * 0.5f, y * 3, 11, 8) * 0.3f;
						at += n > 0.66f ? 4.5f : n > 0.56f ? 2.2f : 0;
					}
					case TITLE -> {
						// a few long streaks over the last light, and the river of stars above them
						float n = Noise.soft(x * 0.3f, y * 2.8f, 26, 7) * 0.7f + Noise.soft(x * 0.5f, y * 3, 11, 8) * 0.3f;
						at += t > 0.78f ? 0 : (n > 0.66f ? 4 : n > 0.57f ? 2 : 0) * Math.max(0, Math.min(1, (t - 0.3f) * 4));
						float off = (x - w * 0.5f) * 0.36f + (y - h * 0.24f);
						float band = Math.max(0, 1 - Math.abs(off + 30 * (Noise.soft(x, y, 60, 9) - 0.5f)) / (h * 0.26f));
						at += band * band * (2 + 5 * Noise.soft(x, y, 23, 10));
					}
					case NIGHT -> {
						// a river of light from one corner to the other
						float off = (x - w * 0.5f) * 0.42f + (y - h * 0.5f);
						float band = Math.max(0, 1 - Math.abs(off + 26 * (Noise.soft(x, y, 60, 9) - 0.5f)) / (h * 0.3f));
						at += band * band * (3 + 5 * Noise.soft(x, y, 23, 10));
					}
					case VOID -> {
						float n = Noise.soft(x, y * 1.4f, 90, 11) * 0.6f + Noise.soft(x + 40, y * 1.4f, 30, 12) * 0.4f;
						at += Math.max(0, n - 0.46f) * 34;
					}
					case DEEP -> {
						// the light of the well, a long way up
						float ray = Noise.smooth((x - w * 0.5f) / (0.5f + t) * 0.5f, 0, 14, 13);
						at += Math.max(0, ray - 0.55f) * 12 * (1 - t);
					}
				}
				int step = (int) at;
				if (at - step > (BAYER[(y & 3) * 4 + (x & 3)] + 0.5f) / 16f) {
					step++;
				}
				px[y * w + x] = shades[Math.max(0, Math.min(shades.length - 1, step))];
			}
		}
		if (kind.stars) {
			int n = w * h / 420;
			for (int i = 0; i < n; i++) {
				int x = (int) (Noise.unit(i, 3, 91) * w);
				int y = (int) (Noise.unit(i, 4, 91) * h);
				float bright = Noise.unit(i, 5, 91) * (kind == Kind.DAWN ? Math.max(0, 1 - 2.4f * y / h)
						: kind == Kind.TITLE ? Math.max(0, 1 - 1.5f * y / h) : 1);
				px[y * w + x] = Ramps.mix(px[y * w + x], i % 7 == 0 ? 0xFFFFE6B8 : 0xFFE8ECFF, bright * bright * 0.85f);
			}
		}
		if (kind == Kind.NIGHT) {
			moon(px, w, h, w * 0.8f, h * 0.2f, 13);
		}
		return px;
	}

	private static void moon(int[] px, int w, int h, float cx, float cy, float r) {
		for (int y = Math.max(0, (int) (cy - r * 4)); y < Math.min(h, cy + r * 4); y++) {
			for (int x = Math.max(0, (int) (cx - r * 4)); x < Math.min(w, cx + r * 4); x++) {
				float d = (float) Math.hypot(x + 0.5f - cx, y + 0.5f - cy);
				int i = y * w + x;
				float bite = (float) Math.hypot(x + 0.5f - cx - r * 0.45f, y + 0.5f - cy + r * 0.2f);
				if (d < r && bite > r * 0.86f) {
					boolean sea = Noise.smooth(x, y, 4, 21) > 0.68f;
					px[i] = sea ? 0xFFD8D4E4 : d > r - 1.4f && x > cx ? 0xFFDCD8E8 : 0xFFFBF6E4;
				} else {
					float halo = Math.max(0, 1 - d / (r * 3.6f));
					px[i] = Ramps.mix(px[i], 0xFF9A98D8, halo * halo * 0.4f);
				}
			}
		}
	}
}
