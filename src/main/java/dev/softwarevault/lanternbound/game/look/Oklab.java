package dev.softwarevault.lanternbound.game.look;

/**
 * Colours in Oklab, where distances and lightness match what the eye sees much better than
 * plain RGB does. {L, a, b}: L runs from 0 (black) to 1 (white).
 */
final class Oklab {
	private Oklab() {
	}

	static float[] of(int rgb) {
		double r = linear((rgb >> 16) & 255), g = linear((rgb >> 8) & 255), b = linear(rgb & 255);
		double l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
		double m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
		double s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
		return new float[] {
				(float) (0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s),
				(float) (1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s),
				(float) (0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s)};
	}

	/** Back to an opaque ARGB colour. Out-of-gamut colours are pulled in by lowering the chroma. */
	static int argb(float[] lab) {
		float chroma = 1;
		for (int tries = 0; tries < 12; tries++) {
			int c = tryArgb(lab[0], lab[1] * chroma, lab[2] * chroma);
			if (c != 0) {
				return c;
			}
			chroma *= 0.85f;
		}
		int grey = gamma(Math.max(0, Math.min(1, Math.pow(lab[0], 3))));
		return 0xFF000000 | grey << 16 | grey << 8 | grey;
	}

	/** The colour, or 0 when it lies outside sRGB. */
	private static int tryArgb(double L, double a, double b) {
		double l = cube(L + 0.3963377774 * a + 0.2158037573 * b);
		double m = cube(L - 0.1055613458 * a - 0.0638541728 * b);
		double s = cube(L - 0.0894841775 * a - 1.2914855480 * b);
		double r = 4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s;
		double g = -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s;
		double bl = -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s;
		double slack = 0.002;
		if (r < -slack || g < -slack || bl < -slack || r > 1 + slack || g > 1 + slack || bl > 1 + slack) {
			return 0;
		}
		return 0xFF000000 | gamma(r) << 16 | gamma(g) << 8 | gamma(bl);
	}

	static float distance(float[] x, float[] y) {
		float dl = x[0] - y[0], da = x[1] - y[1], db = x[2] - y[2];
		return (float) Math.sqrt(dl * dl + da * da + db * db);
	}

	static float chroma(float[] lab) {
		return (float) Math.hypot(lab[1], lab[2]);
	}

	/** The same hue and chroma at another lightness. */
	static float[] withLightness(float[] lab, float lightness) {
		return new float[] {lightness, lab[1], lab[2]};
	}

	private static double linear(int c) {
		double v = c / 255.0;
		return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
	}

	private static int gamma(double v) {
		v = Math.max(0, Math.min(1, v));
		double s = v <= 0.0031308 ? v * 12.92 : 1.055 * Math.pow(v, 1 / 2.4) - 0.055;
		return (int) Math.round(s * 255);
	}

	private static double cube(double v) {
		return v * v * v;
	}
}
