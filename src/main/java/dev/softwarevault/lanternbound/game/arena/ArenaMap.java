package dev.softwarevault.lanternbound.game.arena;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.util.Rng;
import dev.softwarevault.lanternbound.game.world.MapData;
import dev.softwarevault.lanternbound.game.world.Props;

/** Builds the rounded clearings patrols and boss fights happen in. */
final class ArenaMap {
	private ArenaMap() {
	}

	/**
	 * @param props scenery to scatter near the edges (solid ones never land in the middle)
	 * @param water a terrain char for a few puddles, or 0 for none
	 */
	static MapData build(String id, String name, String set, String music, String sky, float dark,
			int w, int h, char floor, char wall, List<String> props, char water, long seed) {
		Rng rng = new Rng(seed);
		char[][] grid = new char[h][w];
		float cx = (w - 1) / 2f;
		float cy = (h - 1) / 2f;
		float rx = w / 2f - 2.2f;
		float ry = h / 2f - 2.2f;
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				float dx = (x - cx) / rx;
				float dy = (y - cy) / ry;
				// a wobbly edge so it reads as a clearing, not a box
				float wobble = 0.08f * (float) Math.sin(x * 1.7 + seed % 7) + 0.06f * (float) Math.cos(y * 2.3 + seed % 5);
				float d = dx * dx + dy * dy;
				if (d < 1 - wobble) {
					grid[y][x] = floor;
				} else if (d < 1.55f) {
					grid[y][x] = wall;
				} else {
					grid[y][x] = wall == ' ' ? ' ' : wall;
				}
			}
		}
		if (water != 0) {
			for (int i = 0; i < 3; i++) {
				int px = Math.round(cx + rng.range(-rx * 0.7f, rx * 0.7f));
				int py = Math.round(cy + rng.range(-ry * 0.6f, ry * 0.6f));
				if (Math.abs(px - cx) < 4 && Math.abs(py - cy) < 3) {
					continue;
				}
				for (int y = py - 1; y <= py + 1; y++) {
					for (int x = px - 1; x <= px + 2; x++) {
						if (y >= 0 && y < h && x >= 0 && x < w && grid[y][x] == floor && rng.chance(0.8)) {
							grid[y][x] = water;
						}
					}
				}
			}
		}
		// one row up from the rim, and kept clear, so nobody starts a fight inside a wall
		int sx = Math.round(cx);
		int sy = h - 5;
		for (int y = sy - 1; y <= sy + 1; y++) {
			for (int x = sx - 1; x <= sx + 1; x++) {
				if (y >= 0 && y < h && x >= 0 && x < w) {
					grid[y][x] = floor;
				}
			}
		}
		List<String> lines = new ArrayList<>();
		lines.add("name " + name);
		lines.add("set " + set);
		lines.add("size " + w + " " + h);
		lines.add("dark " + dark);
		lines.add("sky " + sky);
		lines.add("music " + music);
		lines.add("ground");
		for (char[] row : grid) {
			lines.add(new String(row));
		}
		lines.add("things");
		lines.add("spawn start " + sx + " " + sy);
		lines.add("spawn boss " + Math.round(cx) + " " + Math.round(cy - 1));
		int placed = 0;
		for (int tries = 0; tries < 200 && placed < 14 && !props.isEmpty(); tries++) {
			int x = rng.nextInt(w);
			int y = rng.nextInt(h);
			if (grid[y][x] != floor) {
				continue;
			}
			float dx = (x - cx) / rx;
			float dy = (y - cy) / ry;
			float d = dx * dx + dy * dy;
			// keep the fighting space clear: scenery hugs the rim
			if (d < 0.55f || Math.abs(x - cx) < 2 && y > cy) {
				continue;
			}
			String prop = props.get(rng.nextInt(props.size()));
			if (Props.exists(prop)) {
				lines.add("prop " + prop + " " + x + " " + y);
				placed++;
			}
		}
		return MapData.parse(id, lines);
	}
}
