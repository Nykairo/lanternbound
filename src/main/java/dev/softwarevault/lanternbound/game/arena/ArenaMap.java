package dev.softwarevault.lanternbound.game.arena;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.util.Rng;
import dev.softwarevault.lanternbound.game.world.Level;
import dev.softwarevault.lanternbound.game.world.MapData;
import dev.softwarevault.lanternbound.game.world.PropDef;
import dev.softwarevault.lanternbound.game.world.Props;
import dev.softwarevault.lanternbound.game.world.Terrain;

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
		return build(id, name, set, music, sky, dark, w, h, floor, wall, props, water, List.of(), seed);
	}

	/** One of the places an isle has for its patrols, see {@link Grounds}. */
	static MapData patrol(RegionDef region, String name, String sky, float dark, Grounds.Look look, boolean mirror, long seed) {
		char[][] grid = new char[Grounds.H][Grounds.W];
		List<String> pieces = Grounds.draw(look, grid, mirror, seed);
		smooth(grid, region.arenaFloor(), look.rim());
		return compose("patrol_" + region.id(), name, region.set(), region.music(), sky, dark, grid, region.arenaFloor(), look.rim(),
				region.arenaProps(), look.scatter(), pieces, new Rng(seed));
	}

	/** The same, with a few things that always stand where they are told to: "PROP X Y". */
	static MapData build(String id, String name, String set, String music, String sky, float dark,
			int w, int h, char floor, char wall, List<String> props, char water, List<String> pieces, long seed) {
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
		smooth(grid, floor, wall);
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
		return compose(id, name, set, music, sky, dark, grid, floor, wall, props, 14, pieces, rng);
	}

	static boolean walkable(char c) {
		return Terrain.of(c).walkable();
	}

	/** Makes sure one can walk about in it, and puts things on it. */
	private static MapData compose(String id, String name, String set, String music, String sky, float dark, char[][] grid, char floor, char wall,
			List<String> props, int scatter, List<String> pieces, Rng rng) {
		int h = grid.length;
		int w = grid[0].length;
		float cx = (w - 1) / 2f;
		float cy = (h - 1) / 2f;
		float rx = w / 2f - 2.2f;
		float ry = h / 2f - 2.2f;
		// one row up from the rim, and kept clear, so nobody starts a fight inside a wall
		int sx = Math.round(cx);
		int sy = h - 5;
		for (int y = sy - 1; y <= sy + 1; y++) {
			for (int x = sx - 1; x <= sx + 1; x++) {
				if (y >= 0 && y < h && x >= 0 && x < w && !walkable(grid[y][x])) {
					grid[y][x] = floor;
				}
			}
		}
		settle(grid, sx, sy);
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
		List<int[]> taken = new ArrayList<>();
		boolean[][] open = new boolean[h][w];
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				open[y][x] = Terrain.of(grid[y][x]).walkable();
			}
		}
		for (String piece : pieces) {
			String[] p = piece.split(" ");
			PropDef def = Props.get(p[0]);
			int x = Integer.parseInt(p[1]);
			int y = Integer.parseInt(p[2]);
			if (fits(open, def, x, y, sx, sy)) {
				lines.add("prop " + piece);
				taken.add(new int[] {x, y, def.sw() > 22 ? 3 : 2});
			}
		}
		for (int tries = 0; tries < 400 && placed < scatter && !props.isEmpty(); tries++) {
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
			if (!Props.exists(prop)) {
				continue;
			}
			// nothing stands on top of something else; big things need more room, and one above the other
			// they need more still, because they are taller than the ground they stand on
			int wide = Props.get(prop).sw() > 22 ? 3 : 2;
			boolean free = true;
			for (int[] o : taken) {
				int room = Math.max(wide, o[2]);
				free &= Math.abs(o[0] - x) >= room || Math.abs(o[1] - y) >= room + 2;
			}
			if (free && fits(open, Props.get(prop), x, y, sx, sy)) {
				lines.add("prop " + prop + " " + x + " " + y);
				taken.add(new int[] {x, y, wide});
				placed++;
			}
		}
		return MapData.parse(id, lines);
	}

	/** Fills one-tile dents in the rim and shaves off its spikes, so nobody gets knocked into a corner that pinches. */
	private static void smooth(char[][] grid, char floor, char wall) {
		boolean changed = true;
		for (int pass = 0; changed && pass < 12; pass++) {
			changed = false;
			for (int y = 1; y < grid.length - 1; y++) {
				for (int x = 1; x < grid[y].length - 1; x++) {
					int around = 0;
					for (int[] n : NEXT) {
						around += walkable(grid[y + n[1]][x + n[0]]) ? 1 : 0;
					}
					char now = walkable(grid[y][x]) ? around <= 1 ? wall : grid[y][x] : around >= 3 ? floor : grid[y][x];
					changed |= now != grid[y][x];
					grid[y][x] = now;
				}
			}
		}
	}

	/** Dead ends and islands of ground between the puddles go under, so all that is left can be walked to and out of. */
	private static void settle(char[][] grid, int startX, int startY) {
		boolean changed = true;
		while (changed) {
			changed = false;
			boolean[][] open = new boolean[grid.length][grid[0].length];
			for (int y = 0; y < grid.length; y++) {
				for (int x = 0; x < grid[y].length; x++) {
					open[y][x] = walkable(grid[y][x]);
				}
			}
			boolean[][] seen = reach(open, startX, startY);
			for (int y = 1; y < grid.length - 1; y++) {
				for (int x = 1; x < grid[y].length - 1; x++) {
					if (!open[y][x]) {
						continue;
					}
					int ways = 0;
					char other = 0;
					for (int[] n : NEXT) {
						ways += open[y + n[1]][x + n[0]] ? 1 : 0;
						other = open[y + n[1]][x + n[0]] ? other : grid[y + n[1]][x + n[0]];
					}
					if ((ways <= 1 || !seen[y][x]) && other != 0) {
						grid[y][x] = other;
						changed = true;
					}
				}
			}
		}
	}

	private static final int[][] NEXT = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

	/**
	 * Whether something solid can stand here without shutting off a corner: every open tile around it must keep
	 * two ways out, and all of them must still hang together. Takes the tiles it covers when it does fit.
	 */
	private static boolean fits(boolean[][] open, PropDef def, int tx, int ty, int startX, int startY) {
		if (!def.solid()) {
			return true;
		}
		int t = Level.T;
		int left = tx * t + t / 2 + def.sx();
		int top = ty * t + t + def.sy();
		List<int[]> shut = new ArrayList<>();
		for (int y = Math.max(0, ty - 3); y <= Math.min(open.length - 1, ty + 1); y++) {
			for (int x = Math.max(0, tx - 3); x <= Math.min(open[y].length - 1, tx + 3); x++) {
				float dx = x * t + t / 2f - Math.max(left, Math.min(x * t + t / 2f, left + def.sw()));
				float dy = y * t + t / 2f - Math.max(top, Math.min(y * t + t / 2f, top + def.sh()));
				if (open[y][x] && dx * dx + dy * dy < 36) {
					open[y][x] = false;
					shut.add(new int[] {x, y});
				}
			}
		}
		boolean ok = open[startY][startX] && roomy(open, tx, ty) && whole(open, startX, startY);
		if (!ok) {
			for (int[] s : shut) {
				open[s[1]][s[0]] = true;
			}
		}
		return ok;
	}

	private static boolean roomy(boolean[][] open, int tx, int ty) {
		for (int y = Math.max(1, ty - 4); y <= Math.min(open.length - 2, ty + 3); y++) {
			for (int x = Math.max(1, tx - 4); x <= Math.min(open[y].length - 2, tx + 4); x++) {
				int ways = 0;
				for (int[] n : NEXT) {
					ways += open[y + n[1]][x + n[0]] ? 1 : 0;
				}
				if (open[y][x] && ways < 2) {
					return false;
				}
			}
		}
		return true;
	}

	/** Whether every open tile can be walked to from the start. */
	private static boolean whole(boolean[][] open, int startX, int startY) {
		boolean[][] seen = reach(open, startX, startY);
		for (int y = 0; y < open.length; y++) {
			for (int x = 0; x < open[y].length; x++) {
				if (open[y][x] && !seen[y][x]) {
					return false;
				}
			}
		}
		return true;
	}

	private static boolean[][] reach(boolean[][] open, int startX, int startY) {
		boolean[][] seen = new boolean[open.length][open[0].length];
		ArrayDeque<int[]> todo = new ArrayDeque<>();
		seen[startY][startX] = true;
		todo.add(new int[] {startX, startY});
		while (!todo.isEmpty()) {
			int[] c = todo.poll();
			for (int[] n : NEXT) {
				int x = c[0] + n[0];
				int y = c[1] + n[1];
				if (y >= 0 && x >= 0 && y < open.length && x < open[y].length && open[y][x] && !seen[y][x]) {
					seen[y][x] = true;
					todo.add(new int[] {x, y});
				}
			}
		}
		return seen;
	}
}
