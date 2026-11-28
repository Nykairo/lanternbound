package dev.softwarevault.lanternbound.game.util;

public final class Mth {
	private Mth() {
	}

	public static float clamp(float v, float lo, float hi) {
		return v < lo ? lo : (v > hi ? hi : v);
	}

	public static int clamp(int v, int lo, int hi) {
		return v < lo ? lo : (v > hi ? hi : v);
	}

	public static long clamp(long v, long lo, long hi) {
		return v < lo ? lo : (v > hi ? hi : v);
	}

	public static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}

	/** Moves value toward target by at most step. */
	public static float approach(float value, float target, float step) {
		if (value < target) {
			return Math.min(value + step, target);
		}
		return Math.max(value - step, target);
	}

	public static float dist(float x1, float y1, float x2, float y2) {
		float dx = x2 - x1;
		float dy = y2 - y1;
		return (float) Math.sqrt(dx * dx + dy * dy);
	}

	public static float dist2(float x1, float y1, float x2, float y2) {
		float dx = x2 - x1;
		float dy = y2 - y1;
		return dx * dx + dy * dy;
	}

	/** Smoothstep easing, 0..1 in and out. */
	public static float ease(float t) {
		t = clamp(t, 0, 1);
		return t * t * (3 - 2 * t);
	}

	public static float easeOutBack(float t) {
		t = clamp(t, 0, 1) - 1;
		return 1 + t * t * (2.70158f * t + 1.70158f);
	}

	public static float easeOutCubic(float t) {
		t = 1 - clamp(t, 0, 1);
		return 1 - t * t * t;
	}

	/** Linear interpolation between two ARGB colors. */
	public static int lerpColor(int a, int b, float t) {
		t = clamp(t, 0, 1);
		int aa = a >>> 24, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
		int ba = b >>> 24, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
		return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16)
				| ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
	}

	public static int withAlpha(int argb, float alpha) {
		int a = (int) (clamp(alpha, 0, 1) * ((argb >>> 24) & 255));
		return (a << 24) | (argb & 0xFFFFFF);
	}

	/** Formats 12345 as "12,345". */
	public static String group(long n) {
		String s = Long.toString(Math.abs(n));
		StringBuilder sb = new StringBuilder();
		int lead = s.length() % 3;
		if (lead > 0) {
			sb.append(s, 0, lead);
		}
		for (int i = lead; i < s.length(); i += 3) {
			if (sb.length() > 0) {
				sb.append(',');
			}
			sb.append(s, i, i + 3);
		}
		return (n < 0 ? "-" : "") + sb;
	}

	/** Short form like 1.2k, 3.4M for tight HUD space. */
	public static String compact(long n) {
		if (n < 10_000) {
			return group(n);
		}
		if (n < 1_000_000) {
			return trim(n / 1000.0) + "k";
		}
		if (n < 1_000_000_000) {
			return trim(n / 1_000_000.0) + "M";
		}
		return trim(n / 1_000_000_000.0) + "B";
	}

	private static String trim(double v) {
		if (v >= 100) {
			return Long.toString(Math.round(v));
		}
		String s = String.format(java.util.Locale.ROOT, "%.1f", v);
		return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
	}
}
