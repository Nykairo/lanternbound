package dev.softwarevault.lanternbound.game.world;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import dev.softwarevault.lanternbound.game.util.Noise;

/**
 * Paints the ground of a whole map in one go. A map only says what lies on each tile; this decides
 * where one ground really ends and the next begins, so paths bend, shores wander and islands have
 * the ragged rims of something torn out of the earth. Holes are left where water moves or where the
 * sky shows.
 *
 * <p>The work is split into bands of rows, each done by a {@link Hand} of its own, so every core helps.
 */
final class GroundPainter {
	private static final int T = Level.T;
	private static final int INK = 0xFF1B1426;
	/** How tall the front of a wall is, in pixels. */
	private static final int ROCK_FACE = 15;
	private static final int HEDGE_FACE = 12;
	/** How much of the ground shows above the water on a northern shore. */
	private static final int BANK = 4;
	private static final int FAR = 60;
	private static final Terrain[] KINDS = Terrain.values();

	private final MapData map;
	private final Soil soil;
	private final int seed;
	/** World position of the picture's corner, and its size. */
	private final int left;
	private final int top;
	private final int w;
	private final int h;
	private final byte[] kind;
	final int[] out;
	private byte[] fall;
	private byte[] shore;
	/** Walls that were built by somebody stand straight. */
	private final boolean built;
	private final boolean home;
	private final boolean lava;
	private final boolean wet;
	private final boolean deep;

	/** @param mx how much ground to add left and right of the map, in pixels; my is above and below */
	GroundPainter(MapData map, int mx, int my) {
		this.map = map;
		this.seed = map.id.hashCode() & 0xFFFF;
		this.left = -mx;
		this.top = -my;
		this.w = map.width * T + 2 * mx;
		this.h = map.height * T + 2 * my;
		this.soil = new Soil(map.set, seed, left, top, w, h);
		this.kind = new byte[w * h];
		this.out = new int[w * h];
		this.home = map.set.equals("home");
		this.built = switch (map.set) {
			case "home", "mill", "still", "crypt", "market" -> true;
			default -> false;
		};
		boolean hot = false;
		boolean any = false;
		boolean dark = false;
		for (Terrain t : map.ground) {
			any |= t.kind == Terrain.Kind.WATER;
			hot |= t == Terrain.LAVA;
			dark |= t == Terrain.DEEP;
		}
		this.lava = hot;
		this.wet = any;
		this.deep = dark;
	}

	void paint(List<PropInstance> props) {
		bands(Hand::shape);
		fringe();
		fall = drops();
		shore = wet ? shores() : null;
		bands(Hand::color);
		shadows(props);
		blades();
	}

	private interface Work {
		void rows(Hand hand, int from, int to);
	}

	/** Splits the picture into bands of whole tile rows and has them all done at once. */
	private void bands(Work work) {
		int rows = (h + T - 1) / T;
		int n = Math.max(1, Math.min(rows, Runtime.getRuntime().availableProcessors()));
		IntStream.range(0, n).parallel().forEach(i ->
				work.rows(new Hand(), rows * i / n * T, Math.min(h, rows * (i + 1) / n * T)));
	}

	/** Where the liquid has to be drawn: pieces {x, y, w, h} of the world that never cover open sky. */
	List<int[]> puddles() {
		List<int[]> out = new ArrayList<>();
		int size = Liquid.SIZE;
		for (int by = 0; by < h; by += size) {
			for (int bx = 0; bx < w; bx += size) {
				boolean[] cell = new boolean[size / T * (size / T)];
				boolean any = false;
				boolean open = false;
				for (int y = by; y < Math.min(h, by + size); y++) {
					for (int x = bx; x < Math.min(w, bx + size); x++) {
						Terrain.Kind k = KINDS[kind[y * w + x]].kind;
						if (k == Terrain.Kind.WATER) {
							any = true;
							cell[(y - by) / T * (size / T) + (x - bx) / T] = true;
						} else {
							open |= k == Terrain.Kind.VOID;
						}
					}
				}
				if (!any) {
					continue;
				}
				if (!open) {
					out.add(new int[] {left + bx, top + by, size, size, 0, 0});
					continue;
				}
				for (int cy = 0; cy < size / T; cy++) {
					for (int cx = 0; cx < size / T; cx++) {
						int from = cx;
						while (cx < size / T && cell[cy * (size / T) + cx]) {
							cx++;
						}
						if (cx > from) {
							out.add(new int[] {left + bx + from * T, top + by + cy * T, (cx - from) * T, T, from * T, cy * T});
						}
					}
				}
			}
		}
		return out;
	}

	// --- shapes -------------------------------------------------------------------------

	/** What lies on a tile; past the edge of the map its outermost tiles go on. */
	private Terrain tile(int tx, int ty) {
		return map.ground[Math.max(0, Math.min(map.height - 1, ty)) * map.width + Math.max(0, Math.min(map.width - 1, tx))];
	}

	/** Whether all eight tiles around are the same, so nothing on this tile has an edge. */
	private boolean plain(int tx, int ty) {
		Terrain own = tile(tx, ty);
		for (int k = 0; k < 9; k++) {
			if (tile(tx + k % 3 - 1, ty + k / 3 - 1) != own) {
				return false;
			}
		}
		return true;
	}

	private static boolean straight(Terrain t) {
		return t == Terrain.PLANKS || t == Terrain.CARPET;
	}

	private static boolean leafy(Terrain t) {
		return t == Terrain.GRASS || t == Terrain.FLOWERS || t == Terrain.TALLGRASS || t == Terrain.MOSS;
	}

	/** Narrow things lean outward a little, so a path or a stream one tile wide holds together on a slant. */
	private static float lean(Terrain t) {
		return switch (t) {
			case PATH, WATER, DEEP, LAVA -> 0.09f;
			case DIRT, COBBLE -> 0.05f;
			case ROCKWALL, HEDGE, CLIFF -> 0.03f;
			case VOID -> -0.13f;
			default -> 0;
		};
	}

	/** Grass doesn't end in a line: single blades hang over whatever is next to it. */
	private void fringe() {
		for (int x = 0; x < w; x++) {
			for (int y = 1; y < h; y++) {
				int i = y * w + x;
				if (kind[i] == kind[i - w]) {
					continue;
				}
				Terrain up = KINDS[kind[i - w]];
				Terrain t = KINDS[kind[i]];
				if (straight(up) || straight(t)) {
					continue;
				}
				int r = Noise.hash(x, y >> 3, seed + 5) & 7;
				if (leafy(up) && !leafy(t) && t.kind != Terrain.Kind.WALL) {
					int len = r < 3 ? 0 : r < 5 ? 1 : r < 7 ? 2 : 3;
					for (int k = 0; k < len && y + k < h && kind[(y + k) * w + x] == t.ordinal(); k++) {
						kind[(y + k) * w + x] = (byte) up.ordinal();
					}
					y += len;
				} else if (leafy(t) && t.priority > up.priority && up.kind == Terrain.Kind.FLOOR) {
					int len = r < 4 ? 0 : r < 7 ? 1 : 2;
					for (int k = 1; k <= len && y - k >= 0 && kind[(y - k) * w + x] == up.ordinal(); k++) {
						kind[(y - k) * w + x] = (byte) t.ordinal();
					}
				}
			}
		}
	}

	/**
	 * How far a wall pixel is above the wall's foot (1 = the lowest), and how far a pixel of sky or
	 * water is below the ground above it (1 = right under the rim, 0 = nothing above).
	 */
	private byte[] drops() {
		byte[] d = new byte[w * h];
		for (int y = h - 1; y >= 0; y--) {
			for (int x = 0; x < w; x++) {
				int i = y * w + x;
				if (KINDS[kind[i]].kind == Terrain.Kind.WALL) {
					d[i] = (byte) (y == h - 1 ? FAR : Math.min(FAR, KINDS[kind[i + w]].kind == Terrain.Kind.WALL ? d[i + w] + 1 : 1));
				}
			}
		}
		for (int y = 1; y < h; y++) {
			for (int x = 0; x < w; x++) {
				int i = y * w + x;
				Terrain.Kind k = KINDS[kind[i]].kind;
				if (k == Terrain.Kind.VOID || k == Terrain.Kind.WATER) {
					Terrain.Kind over = KINDS[kind[i - w]].kind;
					boolean rim = over == Terrain.Kind.FLOOR || over == Terrain.Kind.WALL;
					d[i] = (byte) (rim ? 1 : d[i - w] == 0 ? 0 : Math.min(FAR, d[i - w] + 1));
				}
			}
		}
		return d;
	}

	/** How far every wet pixel is from the shore, in thirds of a pixel. Banks count as shore. */
	private byte[] shores() {
		byte[] d = new byte[w * h];
		for (int i = 0; i < d.length; i++) {
			boolean land = KINDS[kind[i]].kind != Terrain.Kind.WATER || fall[i] > 0 && fall[i] <= BANK;
			d[i] = (byte) (land ? 0 : 120);
		}
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				int i = y * w + x;
				if (d[i] == 0) {
					continue;
				}
				int v = d[i];
				v = x > 0 ? Math.min(v, d[i - 1] + 3) : v;
				if (y > 0) {
					v = Math.min(v, d[i - w] + 3);
					v = x > 0 ? Math.min(v, d[i - w - 1] + 4) : v;
					v = x < w - 1 ? Math.min(v, d[i - w + 1] + 4) : v;
				}
				d[i] = (byte) v;
			}
		}
		for (int y = h - 1; y >= 0; y--) {
			for (int x = w - 1; x >= 0; x--) {
				int i = y * w + x;
				if (d[i] == 0) {
					continue;
				}
				int v = d[i];
				v = x < w - 1 ? Math.min(v, d[i + 1] + 3) : v;
				if (y < h - 1) {
					v = Math.min(v, d[i + w] + 3);
					v = x > 0 ? Math.min(v, d[i + w - 1] + 4) : v;
					v = x < w - 1 ? Math.min(v, d[i + w + 1] + 4) : v;
				}
				d[i] = (byte) v;
			}
		}
		return d;
	}

	private Terrain at(int x, int y, Terrain beyond) {
		return x < 0 || y < 0 || x >= w || y >= h ? beyond : KINDS[kind[y * w + x]];
	}

	private boolean solid(int px, int py) {
		return at(px, py, Terrain.VOID).kind != Terrain.Kind.VOID;
	}

	private boolean walled(int px, int py) {
		return at(px, py, Terrain.VOID).kind == Terrain.Kind.WALL;
	}

	/** Which of two grounds lies higher. Walls tower over everything. */
	private static int height(Terrain t) {
		return t.kind == Terrain.Kind.WALL ? 20 : t.priority;
	}

	private static int shade(int argb, float much) {
		return Ramps.mix(argb, INK, much);
	}

	/** Water or sky on any side: this piece of floor is a bridge or a pier. */
	private boolean open(int tx, int ty) {
		for (int k = 0; k < 9; k++) {
			Terrain.Kind n = tile(tx + k % 3 - 1, ty + k / 3 - 1).kind;
			if (n == Terrain.Kind.WATER || n == Terrain.Kind.VOID) {
				return true;
			}
		}
		return false;
	}

	private int run(int tx, int ty, int dx, int dy, int most) {
		int n = 0;
		while (n < most && tile(tx + dx * (n + 1), ty + dy * (n + 1)) == Terrain.PLANKS) {
			n++;
		}
		return n;
	}

	/** Whether the boards here are walked over from west to east, so they have to lie north to south. */
	private boolean crossed(int tx, int ty) {
		int tall = 1 + run(tx, ty, 0, -1, 4) + run(tx, ty, 0, 1, 4);
		int wide = 1 + run(tx, ty, -1, 0, 9) + run(tx, ty, 1, 0, 9);
		return tall <= 3 && wide > tall;
	}

	/** Paints rows. Everything it needs to scribble on is its own, so several can work side by side. */
	private final class Hand {
		private final Soil soil = new Soil(GroundPainter.this.soil);
		private final Noise.Cells cells = new Noise.Cells();
		private final Terrain[] near = new Terrain[4];
		private final float[] pull = new float[4];

		void shape(int from, int to) {
			for (int py = from; py < to; py += T) {
				int ty = Math.floorDiv(py + top, T);
				for (int px = 0; px < w; px += T) {
					int tx = Math.floorDiv(px + left, T);
					Terrain own = tile(tx, ty);
					boolean whole = straight(own) || home || plain(tx, ty);
					for (int y = py; y < Math.min(to, py + T); y++) {
						for (int x = px; x < Math.min(w, px + T); x++) {
							kind[y * w + x] = (byte) (whole ? own : vote(x + left, y + top, own)).ordinal();
						}
					}
				}
			}
		}

		/** The four tiles around a pixel vote on it, the nearest loudest, on a map that is a little bent. */
		private Terrain vote(int x, int y, Terrain own) {
			float bend = built && own.kind == Terrain.Kind.WALL ? 0.2f : 1;
			float wx = x + 0.5f + bend * ((Noise.smooth(x, y, 14, seed + 1) - 0.5f) * 8 + (Noise.smooth(x, y, 5, seed + 2) - 0.5f) * 3);
			float wy = y + 0.5f + bend * ((Noise.smooth(x, y, 14, seed + 3) - 0.5f) * 8 + (Noise.smooth(x, y, 5, seed + 4) - 0.5f) * 3);
			float gx = wx / T - 0.5f;
			float gy = wy / T - 0.5f;
			int ix = Noise.floor(gx);
			int iy = Noise.floor(gy);
			float fx = gx - ix;
			float fy = gy - iy;
			near[0] = tile(ix, iy);
			near[1] = tile(ix + 1, iy);
			near[2] = tile(ix, iy + 1);
			near[3] = tile(ix + 1, iy + 1);
			pull[0] = (1 - fx) * (1 - fy);
			pull[1] = fx * (1 - fy);
			pull[2] = (1 - fx) * fy;
			pull[3] = fx * fy;
			Terrain best = own;
			float most = -1;
			float loudest = -1;
			for (int k = 0; k < 4; k++) {
				Terrain t = near[k];
				if (straight(t)) {
					continue;
				}
				float sum = lean(t);
				for (int j = 0; j < 4; j++) {
					if (near[j].blendsWith(t)) {
						sum += pull[j];
					}
				}
				// flowers and tall grass are grass too: the look wins first, then the nearest tile of it
				if (sum > most + 0.0001f || sum > most - 0.0001f && pull[k] > loudest) {
					most = sum;
					loudest = pull[k];
					best = t;
				}
			}
			return best;
		}

		void color(int from, int to) {
			for (int py = from; py < to; py += T) {
				int ty = Math.floorDiv(py + top, T);
				for (int px = 0; px < w; px += T) {
					boolean inner = plain(Math.floorDiv(px + left, T), ty);
					for (int y = py; y < Math.min(to, py + T); y++) {
						for (int x = px; x < Math.min(w, px + T); x++) {
							int i = y * w + x;
							Terrain t = KINDS[kind[i]];
							out[i] = switch (t.kind) {
								case FLOOR -> inner && !straight(t) ? soil.color(t, soil.look(t, x + left, y + top), 0) : floor(t, x, y);
								case WALL -> wall(t, x, y, fall[i]);
								case WATER -> inner ? lava ? 0 : depths(x + left, y + top) : liquid(x, y, fall[i], shore[i]);
								case VOID -> sky(x, y, fall[i]);
							};
						}
					}
				}
			}
		}

		// --- floors ---------------------------------------------------------------------

		private int floor(Terrain t, int px, int py) {
			int x = px + left;
			int y = py + top;
			if (straight(t)) {
				return laid(t, px, py, x, y);
			}
			int high = height(t);
			int shift = 0;
			Terrain down = at(px, py + 1, t);
			Terrain up = at(px, py - 1, t);
			if (height(down) < high && !down.blendsWith(t)) {
				shift = -4;
			} else if (height(at(px, py + 2, t)) < high && t.priority >= 4) {
				shift = -2;
			} else if (height(up) < high && !up.blendsWith(t)) {
				shift = 2;
			} else if (height(at(px - 1, py, t)) < high || height(at(px + 1, py, t)) < high) {
				shift = -2;
			}
			int c = soil.color(t, soil.look(t, x, y), shift);
			// shade under whatever stands higher
			for (int k = 1; k <= 5; k++) {
				Terrain over = at(px, py - k, t);
				if (over.kind == Terrain.Kind.WALL) {
					return shade(c, k <= 2 ? 0.5f : k <= 4 ? 0.32f : 0.16f);
				}
				if (k <= 2 && height(over) > high && over.kind == Terrain.Kind.FLOOR) {
					return shade(c, k == 1 ? 0.3f : 0.15f);
				}
			}
			if (walled(px - 1, py) || walled(px - 2, py)) {
				c = shade(c, 0.32f);
			} else if (walled(px + 1, py)) {
				c = shade(c, 0.22f);
			}
			return lava ? lit(c, px, py) : c;
		}

		/** Ground next to lava takes on its glow. */
		private int lit(int c, int px, int py) {
			for (int k = 1; k <= 5; k++) {
				if (at(px, py + k, null) == Terrain.LAVA || at(px, py - k, null) == Terrain.LAVA || at(px - k, py, null) == Terrain.LAVA
						|| at(px + k, py, null) == Terrain.LAVA) {
					return Ramps.mix(c, 0xFFD9481A, k == 1 ? 0.5f : k <= 3 ? 0.28f : 0.13f);
				}
			}
			return c;
		}

		/** Boards and carpets: they keep the straight edges somebody cut them to. */
		private int laid(Terrain t, int px, int py, int x, int y) {
			int tx = Math.floorDiv(x, T);
			int ty = Math.floorDiv(y, T);
			int dx = x - tx * T;
			int dy = y - ty * T;
			boolean u = tile(tx, ty - 1) != t;
			boolean d = tile(tx, ty + 1) != t;
			// how far in from the nearest edge of the whole piece, corners that bite in included
			int in = 99;
			in = tile(tx - 1, ty) != t ? Math.min(in, dx) : in;
			in = tile(tx + 1, ty) != t ? Math.min(in, T - 1 - dx) : in;
			in = u ? Math.min(in, dy) : in;
			in = d ? Math.min(in, T - 1 - dy) : in;
			in = tile(tx - 1, ty - 1) != t ? Math.min(in, Math.max(dx, dy)) : in;
			in = tile(tx + 1, ty - 1) != t ? Math.min(in, Math.max(T - 1 - dx, dy)) : in;
			in = tile(tx - 1, ty + 1) != t ? Math.min(in, Math.max(dx, T - 1 - dy)) : in;
			in = tile(tx + 1, ty + 1) != t ? Math.min(in, Math.max(T - 1 - dx, T - 1 - dy)) : in;
			int c;
			if (t == Terrain.CARPET) {
				c = switch (in) {
					case 0 -> soil.color(t, 0, 0);
					case 1 -> soil.color(t, 4, 0);
					case 2 -> 0xFFF2CB52;
					case 3 -> 0xFFA06D1A;
					case 4 -> soil.color(t, 2, 0);
					default -> soil.color(t, soil.look(t, x, y), 0);
				};
			} else {
				int look = crossed(tx, ty) ? soil.look(t, y, x) : soil.look(t, x, y);
				if (in == 0 && !(u && dy == 0 && tile(tx, ty - 1).kind == Terrain.Kind.WALL)) {
					look = dy == T - 1 && d ? 2 : 0;
				} else if (in <= 2 && open(tx, ty)) {
					// a bridge or a pier has a beam along its sides
					look = in == 1 ? 12 : 3;
				}
				c = soil.color(t, look, 0);
			}
			for (int k = 1; k <= 4; k++) {
				if (walled(px, py - k)) {
					return shade(c, k <= 2 ? 0.45f : 0.25f);
				}
			}
			return c;
		}

		// --- walls ----------------------------------------------------------------------

		private int wall(Terrain t, int px, int py, int foot) {
			int x = px + left;
			int y = py + top;
			int[] r = soil.tones(t);
			int tall = t == Terrain.HEDGE ? HEDGE_FACE : home ? T : ROCK_FACE;
			boolean edge = !inside(px - 1, py) || !inside(px + 1, py) || !inside(px, py - 1);
			if (foot <= tall) {
				int c = home ? boards(r, x, tall - foot) : t == Terrain.HEDGE ? leaves(r, x, y, tall - foot)
						: built ? bricks(r, x, y, tall - foot, tall) : boulders(r, x, y, tall - foot, tall);
				return edge ? shade(c, 0.6f) : foot == 1 ? shade(c, 0.5f) : c;
			}
			if (edge) {
				return shade(r[0], 0.55f);
			}
			if (home) {
				return Math.floorMod(x * 3 + Math.floorDiv(y, 5), 9) == 0 ? shade(r[4], 0.2f) : r[4];
			}
			if (!inside(px, py - 2)) {
				return r[14];
			}
			return t == Terrain.HEDGE ? crown(r, x, y) : built ? coping(r, x, y) : ridge(r, x, y);
		}

		/** Inside the wall, or past the end of the picture, where it goes on. */
		private boolean inside(int px, int py) {
			return at(px, py, Terrain.ROCKWALL).kind == Terrain.Kind.WALL;
		}

		/** The top of a rock wall: boulders side by side, lit from the upper left. */
		private int ridge(int[] r, int x, int y) {
			cells.look(x + 3 * Noise.smooth(x, y, 9, seed + 210), y, 21, 15, 0.85f, seed + 211);
			float seam = cells.seam();
			if (seam < 1.4f) {
				return r[1];
			}
			int t = 4 + (cells.id >>> 20 & 1);
			if (seam < 3 && cells.dx + cells.dy < 0) {
				t += 3;
			} else if (cells.dx + cells.dy < -4) {
				t += 1;
			} else if (seam < 3.4f) {
				t -= 1;
			}
			return r[t];
		}

		private int boulders(int[] r, int x, int y, int f, int tall) {
			if (f < 2) {
				return r[f == 0 ? 15 : 12];
			}
			cells.look(x, f + 2 * Noise.smooth(x, 0, 9, seed + 213) + (y >> 5) * 40, 15, 8.5f, 0.75f, seed + 212);
			if (cells.seam() < 1.5f) {
				return r[0];
			}
			int t = f < tall / 2 ? 8 : 6;
			if (cells.dy < -1.6f) {
				t += 4;
			} else if (cells.dy > 1.8f) {
				t -= 2;
			}
			return r[t + (cells.id >>> 20 & 1)];
		}

		/** The top of a wall somebody built: long flat stones with a joint now and then. */
		private int coping(int[] r, int x, int y) {
			int row = Math.floorDiv(y, 8);
			int along = x + (Noise.hash(row, 2, seed + 214) & 15);
			int joint = Math.floorMod(along, 18);
			int dy = y - row * 8;
			if (dy == 7 || joint == 0) {
				return r[2];
			}
			return dy == 0 || joint == 1 ? r[7] : r[5 + (Noise.hash(Math.floorDiv(along, 18), row, seed + 215) & 1)];
		}

		private int bricks(int[] r, int x, int y, int f, int tall) {
			if (f < 2) {
				return r[f == 0 ? 15 : 10];
			}
			int row = (f - 2) / 4;
			int dy = (f - 2) % 4;
			int along = x + (row & 1) * 5;
			if (dy == 3 || Math.floorMod(along, 10) == 0) {
				return r[2];
			}
			int id = Noise.hash(Math.floorDiv(along, 10), row + (y >> 4) * 5, seed + 216);
			int t = (f < tall / 2 ? 10 : 8) - (id & 1) - ((id >>> 4 & 7) == 0 ? 2 : 0);
			return r[dy == 0 ? t + 2 : t];
		}

		/** Indoors a wall is dark timber: a beam on top, boards, and a skirting where it meets the floor. */
		private int boards(int[] r, int x, int f) {
			if (f <= 2) {
				return r[f == 0 ? 16 : f == 1 ? 12 : 2];
			}
			if (f >= 13) {
				return r[f == 13 ? 12 : 6];
			}
			int board = Math.floorDiv(x, 7);
			int dx = x - board * 7;
			int t = 8 - (Noise.hash(board, 5, seed + 217) & 1);
			if (dx == 0) {
				return r[2];
			}
			return r[dx == 1 ? t + 1 : Noise.smooth(x * 2, f * 0.35f + board * 9, 2.2f, seed + 218) > 0.7f ? t - 1 : t];
		}

		/** The top of a hedge: round clumps with their own light and shadow, made of small leaves with theirs. */
		private int crown(int[] r, int x, int y) {
			// the edge of a clump is ragged, and only its lower right side lies in the shade of the next
			cells.look(x + 5 * Noise.smooth(x, y, 5, seed + 223), y + 4 * Noise.smooth(x, y, 5, seed + 224), 16, 12, 0.9f, seed + 220);
			float round = cells.dx / 8f + cells.dy / 4.8f;
			float seam = cells.seam();
			int t = Math.round(8.6f - round * 2.6f) - (seam < 2.2f && round > 0.1f ? 4 : seam < 1.3f ? 2 : 0);
			return r[Math.max(1, Math.min(15, t + leaf(x, y)))];
		}

		/** Where in a leaf this is: lit at its upper left, dark where the next one lies over it. */
		private int leaf(int x, int y) {
			cells.look(x, y, 4.4f, 3.5f, 0.85f, seed + 221);
			float at = cells.dx + cells.dy * 1.3f;
			return at < -1.7f ? 2 : at > 1.9f ? -2 : cells.seam() < 0.6f ? -1 : 0;
		}

		private int leaves(int[] r, int x, int y, int f) {
			int yy = f + (y >> 5) * 60;
			cells.look(x + 5 * Noise.smooth(x, yy, 5, seed + 223), yy + 4 * Noise.smooth(x, yy, 5, seed + 224), 13, 10, 0.85f, seed + 222);
			float round = cells.dx / 7f + cells.dy / 4.4f;
			boolean gap = cells.seam() < 2 && round > 0.1f;
			int t = (f < 3 ? 11 : f < 6 ? 8 : f < 9 ? 6 : 4) - Math.round(round * 1.5f);
			return r[Math.max(0, Math.min(15, (gap ? t - 3 : t) + leaf(x, yy)))];
		}

		// --- water ----------------------------------------------------------------------

		private int liquid(int px, int py, int under, int shore) {
			int x = px + left;
			int y = py + top;
			if (under > 0 && under <= BANK) {
				Terrain land = at(px, py - under, Terrain.DIRT);
				if (straight(land)) {
					return under <= 2 ? soil.color(Terrain.PLANKS, 4 - 2 * under, 0) : 0x90100C20;
				}
				if (land.kind == Terrain.Kind.WALL) {
					return 0xC0100C20;
				}
				Terrain bank = earthy(land) ? Terrain.DIRT : land;
				int tone = 8 - 2 * under + (Noise.smooth(x, y, 4, seed + 230) > 0.62f ? 2 : 0);
				return under == BANK ? shade(soil.color(bank, 0, 0), 0.25f) : soil.color(bank, tone, 0);
			}
			if (lava) {
				return shore <= 4 ? 0xFFFFC25A : shore <= 9 ? 0x80F5862A : 0;
			}
			int[] r = soil.tones(Terrain.WATER);
			float ripple = Noise.smooth(x, y, 6, seed + 231);
			if (shore <= 4) {
				return ripple < 0.24f ? 0x60E8F6FF : 0xD8E8F6FF;
			}
			int d = shore + Math.round((Noise.smooth(x, y, 11, seed + 232) - 0.5f) * 9);
			if (d <= 12) {
				return 0x68000000 | r[18] & 0xFFFFFF;
			}
			if (d <= 17 && ripple > 0.42f) {
				return 0x88D8EEFA;
			}
			if (d <= 27) {
				return 0x38000000 | r[16] & 0xFFFFFF;
			}
			return depths(x, y);
		}

		/** Deep water is the same water with the dark showing through. */
		private int depths(int x, int y) {
			if (!deep) {
				return 0;
			}
			float gx = (x + 6 * (Noise.smooth(x, y, 12, seed + 233) - 0.5f)) / T - 0.5f;
			float gy = (y + 6 * (Noise.smooth(x, y, 12, seed + 234) - 0.5f)) / T - 0.5f;
			int ix = Noise.floor(gx);
			int iy = Noise.floor(gy);
			float fx = gx - ix;
			float fy = gy - iy;
			float a = tile(ix, iy) == Terrain.DEEP ? 1 - fx : 0;
			a += tile(ix + 1, iy) == Terrain.DEEP ? fx : 0;
			float b = tile(ix, iy + 1) == Terrain.DEEP ? 1 - fx : 0;
			b += tile(ix + 1, iy + 1) == Terrain.DEEP ? fx : 0;
			float much = a * (1 - fy) + b * fy;
			return much > 0.62f ? 0x96000000 | soil.color(Terrain.DEEP, 2, 0) & 0xFFFFFF
					: much > 0.34f ? 0x50000000 | soil.color(Terrain.DEEP, 2, 0) & 0xFFFFFF : 0;
		}

		// --- sky ------------------------------------------------------------------------

		/** Past the rim: the torn earth an island hangs on, then nothing. */
		private int sky(int px, int py, int under) {
			if (under > 0) {
				Terrain land = at(px, py - under, Terrain.GRASS);
				if (straight(land)) {
					return under <= 3 ? soil.color(Terrain.PLANKS, under == 1 ? 6 : under == 2 ? 2 : 0, 0) : under == 4 ? INK : 0;
				}
				if (under < 34) {
					int depth = depth(px, py - under);
					if (under < depth) {
						return roots(land, px + left, py + top, under, depth);
					}
					if (under == depth) {
						return INK;
					}
				}
			}
			// a dark line all around, so the rim stands out against any sky
			return solid(px - 1, py) || solid(px + 1, py) || solid(px, py + 1) ? INK : 0;
		}

		/** How far the earth reaches down under the rim at this column. */
		private int depth(int px, int rimY) {
			int x = px + left;
			float d = 9 + 15 * Noise.smooth(x, rimY >> 5, 23, seed + 240) + 6 * Noise.smooth(x, 9, 5, seed + 241);
			// it narrows toward the ends of the island
			int side = Math.min(reach(px, rimY, -1), reach(px, rimY, 1));
			return Math.round(Math.min(d, 4 + 1.4f * side));
		}

		/** How many columns the rim goes on to one side, up to the number that matters. */
		private int reach(int px, int rimY, int dir) {
			int y = rimY;
			for (int n = 0; n < 18; n++) {
				int x = px + dir * (n + 1);
				int found = Integer.MIN_VALUE;
				for (int k = 0; k <= 3 && found == Integer.MIN_VALUE; k++) {
					found = rim(x, y + k) ? y + k : rim(x, y - k) ? y - k : found;
				}
				if (found == Integer.MIN_VALUE) {
					return n;
				}
				y = found;
			}
			return 18;
		}

		private boolean rim(int px, int py) {
			return solid(px, py) && !solid(px, py + 1);
		}

		private boolean earthy(Terrain t) {
			return leafy(t) || t == Terrain.PATH || t == Terrain.DIRT || t == Terrain.FARMLAND || t == Terrain.MUD;
		}

		private int roots(Terrain land, int x, int y, int under, int depth) {
			int[] r = soil.tones(earthy(land) ? Terrain.DIRT : land);
			if (under <= 2) {
				// the lip: loose soil, or the edge of the slab
				return r[under == 1 ? 7 : 5];
			}
			float low = under / (float) depth;
			// facets that hang down, each with a lit and a dark side
			cells.look(x, under * 0.8f + 3 * Noise.smooth(x, y, 9, seed + 243), 10, 12, 0.9f, seed + 242);
			int t = low < 0.4f ? 5 : low < 0.75f ? 3 : 2;
			t += cells.dx < -0.8f ? 2 : cells.dx > 1.5f ? -2 : 0;
			if (cells.seam() < 1.2f) {
				t -= 2;
			}
			return shade(r[Math.max(0, t)], low > 0.75f ? 0.3f : 0.12f);
		}
	}

	// --- what stands on the ground ----------------------------------------------------------

	/** Everything that stands here throws a short shadow to its lower right. Where two meet they don't add up. */
	private void shadows(List<PropInstance> props) {
		byte[] dark = new byte[w * h];
		for (PropInstance p : props) {
			PropDef d = p.def;
			float tall = p.tall();
			if (d.sw() >= 40 && tall > 24) {
				// a house or a stall: a strip along its foot and a slanted one beside it
				int x0 = Math.round(p.x + d.sx()) + 1;
				int x1 = Math.round(p.x + d.sx() + d.sw());
				int foot = Math.round(p.y);
				int up = Math.min(d.sh(), 26) * 3 / 5;
				for (int x = x0; x < x1 + 9; x++) {
					int out = Math.max(0, x - x1);
					int from = out == 0 ? foot - 2 : foot - up + out;
					int to = foot + 3 - Math.max(0, out - 5);
					for (int y = from; y <= to; y++) {
						darken(dark, x, y, out < 6 && y < to ? 34 : 18);
					}
				}
				continue;
			}
			// a crown is wider than the trunk under it, and so is its shadow
			boolean crown = d.sway() && tall > 30;
			float rx = crown ? p.wide() * 0.44f : d.sw() > 0 ? d.sw() / 2f + 3.5f : p.wide() * 0.32f;
			float ry = Math.max(2.2f, rx * (crown ? 0.42f : 0.38f));
			float cx = p.x + (d.sw() > 0 ? d.sx() + d.sw() / 2f : 0) + (crown ? 4 : 2.5f);
			float cy = p.y - (crown ? 0 : ry * 0.25f);
			for (int y = Noise.floor(cy - ry - 1); y <= cy + ry + 1; y++) {
				for (int x = Noise.floor(cx - rx - 1); x <= cx + rx + 1; x++) {
					float dx = (x + 0.5f - cx) / rx;
					float dy = (y + 0.5f - cy) / ry;
					float far = dx * dx + dy * dy + (crown ? (Noise.smooth(x, y, 4, seed + 260) - 0.5f) * 0.5f : 0);
					if (far < 1) {
						darken(dark, x, y, far < 0.55f ? 34 : 18);
					}
				}
			}
		}
		for (int i = 0; i < dark.length; i++) {
			if (dark[i] != 0 && out[i] >>> 24 == 255 && KINDS[kind[i]].kind == Terrain.Kind.FLOOR) {
				out[i] = shade(out[i], dark[i] / 100f);
			}
		}
	}

	private void darken(byte[] dark, int x, int y, int much) {
		int px = x - left;
		int py = y - top;
		if (px >= 0 && py >= 0 && px < w && py < h) {
			dark[py * w + px] = (byte) Math.max(dark[py * w + px], much);
		}
	}

	// --- things that grow over the edge of their pixel -------------------------------------

	/** Tall grass: single long blades, back to front. */
	private void blades() {
		int[] r = soil.tones(Terrain.GRASS);
		for (int y = 2; y < h; y += 2) {
			for (int x = 1; x < w - 1; x++) {
				if (kind[y * w + x] != Terrain.TALLGRASS.ordinal()) {
					continue;
				}
				int n = Noise.hash(x + left, y + top, seed + 250);
				if ((n & 15) > 4) {
					continue;
				}
				int len = 4 + (n >>> 4 & 3);
				int bent = (n >>> 6 & 1) == 0 ? 1 : -1;
				int tone = 10 + (n >>> 8 & 1);
				for (int k = 0; k < len && y - k >= 0; k++) {
					int at = (y - k) * w + x + (k >= len - 2 ? bent : 0);
					if (KINDS[kind[at]].kind == Terrain.Kind.FLOOR) {
						out[at] = r[k == 0 ? 2 : k == len - 1 ? tone + 3 : k < 2 ? 6 : tone];
					}
				}
			}
		}
	}
}
