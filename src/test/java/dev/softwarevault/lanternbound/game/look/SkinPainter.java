package dev.softwarevault.lanternbound.game.look;

/** Paints test skins part by part, like a skin editor with a bucket and a pencil. */
public final class SkinPainter {
	/** Where each part sits on the sheet: first layer, size, second layer. */
	public enum Part {
		HEAD(0, 0, 8, 8, 8, 32, 0),
		BODY(16, 16, 8, 12, 4, 16, 32),
		ARM_RIGHT(40, 16, 4, 12, 4, 40, 32),
		ARM_LEFT(32, 48, 4, 12, 4, 48, 48),
		LEG_RIGHT(0, 16, 4, 12, 4, 0, 32),
		LEG_LEFT(16, 48, 4, 12, 4, 0, 48);

		final int x;
		final int y;
		final int w;
		final int h;
		final int d;
		final int ox;
		final int oy;

		Part(int x, int y, int w, int h, int d, int ox, int oy) {
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
			this.d = d;
			this.ox = ox;
			this.oy = oy;
		}
	}

	/** A plain outfit: one colour per thing. */
	public record Outfit(int hair, int skin, int eyes, int shirt, int pants, int shoes) {
	}

	private final boolean legacy;
	private final boolean slim;
	private final int scale;
	private final int width;
	private final int height;
	private final int[] px;

	public SkinPainter(boolean legacy, boolean slim, int scale) {
		this.legacy = legacy;
		this.slim = slim;
		this.scale = scale;
		this.width = 64 * scale;
		this.height = (legacy ? 32 : 64) * scale;
		this.px = new int[width * height];
	}

	/** Someone in the given outfit, with whites around their eyes and a mouth. */
	public static SkinPainter person(Outfit o, boolean legacy, boolean slim, int scale) {
		SkinPainter p = new SkinPainter(legacy, slim, scale);
		p.sides(Part.HEAD, 0, 8, o.hair()).top(Part.HEAD, o.hair()).bottom(Part.HEAD, o.skin());
		p.face(2, 8, o.skin());
		p.facePixel(1, 4, 0xFFF4F4F4).facePixel(6, 4, 0xFFF4F4F4);
		p.facePixel(2, 4, o.eyes()).facePixel(5, 4, o.eyes());
		p.facePixel(3, 6, shade(o.skin(), 0.7f)).facePixel(4, 6, shade(o.skin(), 0.7f));
		for (Part limb : new Part[] {Part.BODY, Part.ARM_RIGHT, Part.ARM_LEFT}) {
			p.sides(limb, 0, 9, o.shirt()).top(limb, o.shirt());
		}
		p.sides(Part.BODY, 9, 12, o.pants()).bottom(Part.BODY, o.pants());
		for (Part arm : new Part[] {Part.ARM_RIGHT, Part.ARM_LEFT}) {
			p.sides(arm, 9, 12, o.skin()).bottom(arm, o.skin());
		}
		for (Part leg : new Part[] {Part.LEG_RIGHT, Part.LEG_LEFT}) {
			p.sides(leg, 0, 10, o.pants()).top(leg, o.pants());
			p.sides(leg, 10, 12, o.shoes()).bottom(leg, o.shoes());
		}
		return p;
	}

	static int shade(int argb, float f) {
		int r = Math.round(((argb >> 16) & 255) * f), g = Math.round(((argb >> 8) & 255) * f), b = Math.round((argb & 255) * f);
		return 0xFF000000 | r << 16 | g << 8 | b;
	}

	/** Rows [from, to) on all four sides of a part's first layer. */
	public SkinPainter sides(Part part, int from, int to, int argb) {
		if (skipped(part)) {
			return this;
		}
		int w = width(part);
		int[] xs = {part.x, part.x + part.d, part.x + part.d + w, part.x + 2 * part.d + w};
		int[] ws = {part.d, w, part.d, w};
		for (int side = 0; side < 4; side++) {
			fill(xs[side], part.y + part.d + from, ws[side], to - from, argb);
		}
		return this;
	}

	public SkinPainter top(Part part, int argb) {
		return skipped(part) ? this : fill(part.x + part.d, part.y, width(part), part.d, argb);
	}

	public SkinPainter bottom(Part part, int argb) {
		return skipped(part) ? this : fill(part.x + part.d + width(part), part.y, width(part), part.d, argb);
	}

	/** Rows [from, to) of the face. */
	public SkinPainter face(int from, int to, int argb) {
		return fill(8, 8 + from, 8, to - from, argb);
	}

	public SkinPainter facePixel(int col, int row, int argb) {
		return fill(8 + col, 8 + row, 1, 1, argb);
	}

	/** Rows [from, to) of the front of a part's second layer: a jacket, a hat brim, a sleeve. */
	public SkinPainter overlayFront(Part part, int from, int to, int argb) {
		return fill(part.ox + part.d, part.oy + part.d + from, width(part), to - from, argb);
	}

	/** Any rectangle, in skin pixels. */
	public SkinPainter fill(int x, int y, int w, int h, int argb) {
		for (int j = y * scale; j < (y + h) * scale; j++) {
			for (int i = x * scale; i < (x + w) * scale; i++) {
				if (i < width && j < height) {
					px[j * width + i] = argb;
				}
			}
		}
		return this;
	}

	public SkinImage image() {
		return new SkinImage(width, height, px.clone(), slim);
	}

	private int width(Part part) {
		return slim && (part == Part.ARM_RIGHT || part == Part.ARM_LEFT) ? 3 : part.w;
	}

	private boolean skipped(Part part) {
		return legacy && part.y >= 32;
	}
}
