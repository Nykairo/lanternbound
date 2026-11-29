package dev.softwarevault.lanternbound.game.look;

/**
 * A Minecraft skin as plain pixels: 64x64, the old 64x32 layout, or a larger multiple of
 * either. {@code argb} holds width * height pixels, row by row.
 */
public record SkinImage(int width, int height, int[] argb, boolean slim) {
	public SkinImage {
		if (!fits(width, height) || argb == null || argb.length != width * height) {
			throw new IllegalArgumentException("not a skin: " + width + "x" + height);
		}
	}

	/** True for the sizes Minecraft accepts as a skin. */
	public static boolean fits(int width, int height) {
		return width >= 64 && width <= 1024 && width % 64 == 0 && (height == width || height * 2 == width);
	}

	/** Skins from before 1.8 have no second layer on the body and no separate left arm and leg. */
	public boolean legacy() {
		return height * 2 == width;
	}

	/** Pixels per skin pixel: 1 for normal skins, 2 or more for HD ones. */
	public int scale() {
		return width / 64;
	}

	int at(int x, int y) {
		return argb[y * width + x];
	}
}
