package dev.softwarevault.lanternbound.game.world;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.gfx.Picture;

/** A small piece of painted ground with the light on the middle of it, for showing somebody off in a frame. */
public final class Vignette {
	private static final int KEPT = 8;
	private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
	private static final int DARK = 0xFF0C0818;

	private static final Map<String, Picture> MADE = new LinkedHashMap<>(16, 0.75f, true) {
		private static final long serialVersionUID = 1;

		@Override
		protected boolean removeEldestEntry(Map.Entry<String, Picture> eldest) {
			return size() > KEPT;
		}
	};

	private Vignette() {
	}

	/**
	 * @param set   the tile set it is painted in
	 * @param floor what lies there, as a letter of the maps
	 * @param foot  how far down the light falls, where whoever is shown has their feet
	 */
	public static Picture of(String set, char floor, int w, int h, int foot) {
		return MADE.computeIfAbsent(set + floor + w + "x" + h + "/" + foot, k -> paint(set, floor, w, h, foot));
	}

	private static Picture paint(String set, char floor, int w, int h, int foot) {
		int across = (w + Level.T - 1) / Level.T;
		int down = (h + Level.T - 1) / Level.T;
		List<String> lines = new ArrayList<>(List.of("name Vignette", "set " + set, "size " + across + " " + down, "ground"));
		for (int y = 0; y < down; y++) {
			lines.add(String.valueOf(floor).repeat(across));
		}
		GroundPainter p = new GroundPainter(MapData.parse("vignette", lines), 0, 0);
		p.paint(List.of());
		int[] out = new int[w * h];
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				float dx = (x + 0.5f - w / 2f) / (w * 0.62f);
				float dy = (y + 0.5f - foot + h * 0.12f) / (h * 0.66f);
				float shade = Math.min(0.94f, 0.16f + (dx * dx + dy * dy) * 1.05f);
				// in twelve steps, with the change between them dithered
				float step = shade * 12;
				int s = (int) step;
				if (step - s > (BAYER[(y & 3) * 4 + (x & 3)] + 0.5f) / 16f) {
					s++;
				}
				out[y * w + x] = Ramps.mix(p.out[y * across * Level.T + x], DARK, s / 12f);
			}
		}
		return new Picture(w, h, out);
	}
}
