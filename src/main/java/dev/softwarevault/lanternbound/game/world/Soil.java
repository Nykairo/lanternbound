package dev.softwarevault.lanternbound.game.world;

import dev.softwarevault.lanternbound.game.util.Noise;

/**
 * What every kind of ground looks like, pixel by pixel. Nothing here knows about tiles: a pebble or
 * a tuft sits where the noise puts it, so a wide field never shows a grid.
 *
 * <p>A pixel is either a tone (a small number, dark to light, that the painter may still shade) or a
 * finished colour (anything with alpha in it).
 */
final class Soil {
	/** Tones run from 0 to 16, four to a step of the ramp; this is the plain middle. */
	static final int MID = 8;
	private static final int[] PETALS = {0xFFE486AD, 0xFFFFE07A, 0xFFA87FD0, 0xFFFFFFFF, 0xFFEF7F62};
	private static final int[] EMBERS = {0xFF6A1717, 0xFFA32514, 0xFFD9481A, 0xFFF5862A};

	/** Little stamps: letters above m lighten, a to l darken, more the further away from m. */
	private static final String[][] TUFTS = {
			{".....", "q...q", ".p.p.", ".iji."},
			{"..q..", "p.o.q", ".onj.", "..i.."},
			{".....", ".p.q.", ".oij.", "....."},
			{".....", ".jj..", "..jj.", "....."},
			{"......", "..p...", "q.o.p.", ".ooij.", "..ii.."},
			{"...r...", "q..q.r.", ".p.p.q.", ".oponj.", "..iji.."},
			{".r..", "q.r.", ".pq.", ".oij", "..i."},
			{"......", ".q..q.", "..pp..", "..ij.."},
			{"..r....", "q.q..q.", ".pp.p..", ".oijoj.", "..i.i.."},
	};
	/** Clover and other small leaves, in twos and threes. */
	private static final String[][] LEAVES = {
			{".rq...", "rqpq..", ".pj.rq", "..iqpj", "....i."},
			{".qr.", "qrpp", ".pji", "..i."},
			{"..rq..", ".rqpj.", "rq.jqr", "pji.pj", ".i...i"},
	};
	/** Trodden earth: flat flecks a shade off, so that a path isn't one colour. */
	private static final String[][] FLECKS = {
			{".nnn.", "nnnnn", "..nn."},
			{"lll..", ".llll", "...l."},
			{"nn...", ".nnn."},
			{"..ll.", "lll.."},
			{"l.", "ll"},
			{".n", "nn"},
	};
	private static final String[][] PEBBLES = {
			{".rr.", "qooj", ".ih."},
			{"....", ".rq.", ".ih."},
			{".r..", "qoj.", ".hh."},
			{"....", "..q.", "..h."},
			{".rq..", "qpooj", "opooh", ".ihh."},
	};
	private static final String[][] BONES = {
			{"s.....s", "ssrrrss", "jjjjjjj", "s.....s", "......."},
			{".ss....", "..ss...", "...srj.", "....sss", ".....s."},
			{"..sss..", ".sssss.", ".shshs.", ".jsssj.", "..s.s.."},
			{"s.s.s.s", "s.s.s.s", "js.s.sj", ".js.sj.", "..jjj.."},
			{".......", "..srs..", "..jjj..", ".......", "......."},
			{"....ss.", "...ss..", ".jss...", "sss....", ".s....."},
	};

	private final int seed;
	private final int[][] tones = new int[Terrain.values().length][];
	/** Grown and worn by weather instead of laid by hand. */
	private final boolean cave;
	private final Noise.Cells cells = new Noise.Cells();
	/** Wide patches and smaller ones, the same for every ground, since only one of them is ever at a place. */
	private final Noise.Field wide;
	private final Noise.Field fine;

	/** Another hand that paints the same ground, for a second thread. */
	Soil(Soil other) {
		seed = other.seed;
		cave = other.cave;
		wide = other.wide;
		fine = other.fine;
		System.arraycopy(other.tones, 0, tones, 0, tones.length);
	}

	/** For the part of the world that starts at (left, top) and is w by h pixels. */
	Soil(String set, int seed, int left, int top, int w, int h) {
		this.seed = seed;
		wide = new Noise.Field(left, top, w, h, 56, seed + 10);
		fine = new Noise.Field(left, top, w, h, 17, seed + 11);
		for (Terrain t : Terrain.values()) {
			if (t.kind != Terrain.Kind.VOID) {
				tones[t.ordinal()] = Ramps.tones(Ramps.of(t.sprite, set));
			}
		}
		cave = switch (set) {
			case "mine", "cinder", "crystal", "void", "gulf", "rime", "rift" -> true;
			default -> false;
		};
	}

	int[] tones(Terrain t) {
		return tones[t.ordinal()];
	}

	/** The colour of a pixel, shifted so many tones up or down. */
	int color(Terrain t, int look, int shift) {
		if (look >>> 24 != 0) {
			return shift < -2 ? Ramps.mix(look, 0xFF1B1426, 0.3f) : look;
		}
		int[] r = tones[t.ordinal()];
		int i = look + shift;
		return r[i < 0 ? 0 : i >= r.length ? r.length - 1 : i];
	}

	/** Tone or colour of this ground at a pixel of the world. */
	int look(Terrain t, int x, int y) {
		return switch (t) {
			case GRASS, TALLGRASS -> grass(x, y);
			case FLOWERS -> flowers(x, y);
			case DIRT -> dirt(x, y);
			case PATH -> path(x, y);
			case COBBLE -> cobble(x, y);
			case SAND -> sand(x, y);
			case FARMLAND -> farmland(x, y);
			case PLANKS -> planks(x, y);
			case STONE -> cave ? rock(x, y) : slabs(x, y);
			case MOSS -> moss(x, y);
			case MUD -> mud(x, y);
			case SNOW -> snow(x, y);
			case ICE -> ice(x, y);
			case CRYSTAL -> crystal(x, y);
			case BONE -> bone(x, y);
			case ENDSTONE -> endstone(x, y);
			case ASH -> ash(x, y);
			case RIFT -> rift(x, y);
			case CARPET -> carpet(x, y);
			default -> MID;
		};
	}

	// --- helpers ------------------------------------------------------------------------

	/** Wide soft patches a shade lighter or darker, with smaller ones on top of them. */
	private int patches(int x, int y) {
		float rough = (Noise.unit(x, y >> 1, seed + 12) - 0.5f) * 0.05f;
		float n = wide.at(x, y) + rough;
		float m = fine.at(x, y) + rough;
		int t = n > 0.6f ? MID + 1 : n < 0.4f ? MID - 1 : MID;
		return m > 0.68f ? t + 1 : m < 0.32f ? t - 1 : t;
	}

	/** Stamps strewn on a loose grid, w by h pixels per place, so many of 256 places taken. 0 = nothing here. */
	private int stamp(String[][] shapes, int x, int y, int w, int h, int chance, int salt) {
		int cx = Math.floorDiv(x, w);
		int yy = y + ((cx & 1) == 0 ? 0 : h / 2);
		int cy = Math.floorDiv(yy, h);
		int r = Noise.hash(cx, cy, seed + salt);
		if ((r & 255) >= chance) {
			return 0;
		}
		String[] shape = shapes[(r >>> 9 & 63) % shapes.length];
		int sw = shape[0].length();
		int sh = shape.length;
		int dx = x - cx * w - (r >>> 16 & 255) * (w - sw) / 255;
		int dy = yy - cy * h - (r >>> 24) * (h - sh) / 255;
		if (dx < 0 || dy < 0 || dx >= sw || dy >= sh) {
			return 0;
		}
		char c = shape[dy].charAt((r & 256) == 0 ? dx : sw - 1 - dx);
		return c == '.' ? 0 : c - 'm';
	}

	// --- grounds ------------------------------------------------------------------------

	private int grass(int x, int y) {
		// the edge between a lighter and a darker patch is made of blades, not of a line
		float rough = (Noise.unit(x, y >> 1, seed + 12) - 0.5f) * 0.13f;
		float n = wide.at(x, y) + rough * 0.6f;
		float m = fine.at(x, y) + rough;
		int t = n > 0.6f ? MID + 1 : n < 0.4f ? MID - 1 : MID;
		t += m > 0.68f ? 1 : m < 0.32f ? -1 : 0;
		int s = stamp(TUFTS, x, y, 12, 9, 118, 14);
		if (s == 0) {
			s = stamp(LEAVES, x, y, 37, 27, 96, 15);
		}
		if (s == 0) {
			int r = Noise.hash(x, y, seed + 17) & 255;
			s = r == 0 ? 3 : r == 1 ? -2 : 0;
		}
		return t + s;
	}

	private int flowers(int x, int y) {
		int cx = Math.floorDiv(x, 9);
		int yy = y + (cx & 1) * 4;
		int cy = Math.floorDiv(yy, 8);
		int r = Noise.hash(cx, cy, seed + 21);
		if ((r & 7) < 5) {
			int dx = x - cx * 9 - 2 - (r >> 4 & 3);
			int dy = yy - cy * 8 - 2 - (r >> 6 & 1);
			int kind = (int) (Noise.smooth(cx * 9, cy * 8, 40, seed + 22) * 7.9f) + (r >> 9 & 1);
			int petal = PETALS[kind % PETALS.length];
			if (dx == 0 && dy == 0) {
				return petal == 0xFFFFE07A ? 0xFFE08A22 : 0xFFF6B93B;
			}
			if (Math.abs(dx) + Math.abs(dy) == 1) {
				return dy == 1 ? Ramps.mix(petal, 0xFF573585, 0.28f) : petal;
			}
			if (dx == 0 && dy == 2 || dx == -1 && dy == 2) {
				return MID - 6;
			}
		}
		return grass(x, y);
	}

	private int dirt(int x, int y) {
		int stone = stamp(PEBBLES, x, y, 14, 12, 92, 33);
		return patches(x, y) + (stone != 0 ? stone : stamp(FLECKS, x, y, 11, 6, 120, 34));
	}

	private int path(int x, int y) {
		int t = patches(x, y);
		int stone = stamp(PEBBLES, x, y, 14, 11, 96, 44);
		return t + (stone != 0 ? stone : stamp(FLECKS, x, y, 11, 6, 120, 45));
	}

	private int cobble(int x, int y) {
		// some of the stones are big ones that take the place of several
		cells.look(x, y, 10, 7.6f, 0.62f, seed + 50);
		float seam = cells.seam();
		if (seam < 1.5f) {
			return seam < 0.7f ? 2 : 4;
		}
		int shade = cells.id >>> 20 & 7;
		int t = shade == 0 ? MID - 2 : shade < 3 ? MID - 1 : shade >= 6 ? MID + 1 : MID;
		if (wide.at(x, y) < 0.38f) {
			t--;
		}
		return cells.dy < -1.5f ? t + 2 : cells.dy > 1.7f ? t - 2 : t;
	}

	private int slabs(int x, int y) {
		int row = Math.floorDiv(y, 13);
		int cut = row * 13 + rowJog(row);
		if (y < cut) {
			row--;
			cut = row * 13 + rowJog(row);
		}
		int dy = y - cut;
		int shift = Noise.hash(row, 7, seed + 61) & 31;
		int col = Math.floorDiv(x + shift, 19);
		int from = col * 19 - shift + colJog(col, row);
		if (x < from) {
			col--;
			from = col * 19 - shift + colJog(col, row);
		}
		int dx = x - from;
		int id = Noise.hash(col, row, seed + 62);
		int right = (col + 1) * 19 - shift + colJog(col + 1, row) - x;
		int down = (row + 1) * 13 + rowJog(row + 1) - y;
		if (dx == 0 || dy == 0) {
			return 3;
		}
		// a chipped corner now and then
		if ((dx == 1 && dy == 1 || right == 1 && down == 1) && (id & 3) != 0) {
			return 4;
		}
		int kind = id >>> 8 & 15;
		int t = kind < 3 ? MID - 1 : kind < 5 ? MID - 2 : kind > 12 ? MID + 1 : MID;
		if (wide.at(x, y) < 0.36f) {
			t--;
		}
		// a crack runs through one slab in eight
		if ((id >>> 12 & 7) == 0) {
			float line = ((id >>> 15 & 1) == 0 ? dx - 4 : 13 - dx) - dy * 0.8f - 2.2f * Noise.smooth(x, y, 4, seed + 64);
			if (line > -0.6f && line < 0.6f) {
				return t - 4;
			}
		}
		if (dy == 1 || dx == 1) {
			return t + 2;
		}
		if (down == 1 || right == 1) {
			return t - 2;
		}
		int r = Noise.hash(x, y, seed + 65) & 127;
		return r == 0 ? t - 2 : r == 1 ? t + 1 : t;
	}

	private int rowJog(int row) {
		return Noise.hash(row, 3, seed + 60) >>> 5 & 3;
	}

	private int colJog(int col, int row) {
		return Noise.hash(col, row, seed + 66) >>> 5 & 7;
	}

	/** The floor of a cave: worn plates with a few cracks between them. */
	private int rock(int x, int y) {
		float wx = x + 6 * Noise.smooth(x, y, 13, seed + 70);
		float wy = y + 5 * Noise.smooth(x, y, 11, seed + 71);
		cells.look(wx, wy, 36, 26, 0.9f, seed + 72);
		int t = patches(x, y) + (cells.id >>> 20 & 3) / 3;
		float seam = cells.seam();
		if (seam < 1.5f && Noise.smooth(x, y, 17, seed + 76) > 0.36f) {
			return t - 5;
		}
		if (seam < 2.9f && cells.dy < 0) {
			t += 2;
		} else if (seam < 2.9f) {
			t--;
		}
		return t + stamp(PEBBLES, x, y, 17, 14, 90, 77);
	}

	private int sand(int x, int y) {
		int t = patches(x, y);
		float wave = y + 2.4f * (float) Math.sin(x * 0.1f + 5 * Noise.smooth(x, y, 60, seed + 83)) + 9 * Noise.smooth(x, y, 48, seed + 84);
		float at = wave / 9f - Noise.floor(wave / 9f);
		if (at < 0.24f && Noise.smooth(x, y * 2, 15, seed + 85) > 0.5f) {
			return at < 0.12f ? t + 2 : t - 2;
		}
		return t + stamp(PEBBLES, x, y, 23, 17, 70, 86);
	}

	private int farmland(int x, int y) {
		int bend = (int) (1.9f * Noise.smooth(x, y >> 3, 17, seed + 90));
		int at = Math.floorMod(y + bend, 8);
		int clod = Noise.hash(Math.floorDiv(x + (y >> 3) * 5, 3), Math.floorDiv(y + bend, 8), seed + 91) & 7;
		return switch (at) {
			case 0 -> clod < 2 ? 5 : 3;
			case 1 -> clod == 0 ? MID : 5;
			case 2 -> clod < 5 ? MID + 4 : MID + 2;
			case 3 -> clod < 2 ? MID + 4 : MID + 3;
			case 6 -> clod == 7 ? MID - 2 : MID;
			case 7 -> clod < 3 ? 4 : MID - 2;
			default -> (Noise.hash(x, y, seed + 92) & 15) == 0 ? MID - 2 : MID + 1;
		};
	}

	/** Boards lying west to east; the painter turns the coordinates for a bridge that runs that way. */
	private int planks(int x, int y) {
		int row = Math.floorDiv(y, 5);
		int dy = y - row * 5;
		int shift = Noise.hash(row, 1, seed + 100) & 63;
		int board = Math.floorDiv(x + shift, 41);
		int dx = x + shift - board * 41;
		if (dy == 4) {
			return 2;
		}
		int id = Noise.hash(board, row, seed + 101);
		int t = MID + (id >>> 8 & 3) - 1;
		if (dx == 0) {
			return 3;
		}
		if (dy == 1 && (dx == 2 || dx == 39)) {
			return t - 4;
		}
		float grain = Noise.smooth(x * 0.2f, y * 1.7f, 2.4f, seed + 102);
		t += grain > 0.74f ? 1 : grain < 0.24f ? -1 : 0;
		return dy == 0 ? t + 1 : t;
	}

	private int moss(int x, int y) {
		int t = patches(x, y);
		// round cushions, lit from above
		cells.look(x, y, 21, 16, 0.9f, seed + 113);
		if ((cells.id >>> 20 & 7) < 4) {
			float size = 3.2f + (cells.id >>> 24 & 7) * 0.55f + 1.6f * Noise.smooth(x, y, 5, seed + 116);
			if (cells.near < size) {
				return cells.dy * 1.3f < -size * 0.45f ? t + 4 : cells.dy > size * 0.42f ? t : t + 2;
			}
			if (cells.near < size + 1.3f && cells.dy > 0) {
				return t - 4;
			}
		}
		return t + stamp(TUFTS, x, y, 14, 11, 90, 114);
	}

	private int mud(int x, int y) {
		int t = patches(x, y);
		cells.look(x, y, 30, 21, 0.9f, seed + 123);
		if ((cells.id >>> 20 & 7) < 4) {
			// a puddle, flat and dark, with a glint on it
			float size = 3 + (cells.id >>> 24 & 7) * 0.6f + 2 * Noise.smooth(x, y, 6, seed + 126);
			float d = (float) Math.sqrt(cells.dx * cells.dx * 0.55f + cells.dy * cells.dy * 3);
			if (d < size) {
				return d > size - 1.4f && cells.dy < 0 ? 0 : cells.dy > 0 && Math.abs(cells.dx + 2) < 2.5f && cells.dy < 1.2f ? MID + 3 : 3;
			}
			if (d < size + 1.6f && cells.dy > 0) {
				return t + 2;
			}
		}
		return t + stamp(PEBBLES, x, y, 19, 15, 70, 125);
	}

	private float drift(int x, int y) {
		return wide.at(x, y) * 0.7f + fine.at(x, y) * 0.3f;
	}

	private int snow(int x, int y) {
		float n = drift(x, y);
		int t = n > 0.57f ? MID + 3 : n < 0.42f ? MID + 1 : MID + 2;
		// the lower side of a drift lies in its own shade
		if (n > 0.57f && drift(x, y + 1) <= 0.57f) {
			t -= 3;
		}
		int r = Noise.hash(x, y, seed + 133) & 511;
		return r == 0 ? 16 : r < 3 ? t - 2 : t;
	}

	private int ice(int x, int y) {
		int t = patches(x, y);
		// light lies on it in slanting bands that come and go
		float slide = (x + y * 0.62f) / 74f + 0.9f * wide.at(x, y);
		float at = slide - Noise.floor(slide);
		if ((at < 0.12f || at > 0.16f && at < 0.19f) && Noise.smooth(x + y * 0.4f, y, 47, seed + 141) > 0.52f) {
			t += 2;
		}
		cells.look(x + 6 * Noise.smooth(x, y, 12, seed + 144), y, 52, 40, 0.95f, seed + 145);
		float seam = cells.seam();
		if (seam < 2.6f && Noise.smooth(x, y, 21, seed + 146) > 0.46f) {
			return seam < 1.1f ? t - 5 : t + 2;
		}
		return (Noise.hash(x, y, seed + 147) & 511) == 0 ? 16 : t;
	}

	private int crystal(int x, int y) {
		cells.look(x, y, 27, 19, 0.9f, seed + 150);
		int id = cells.id >>> 20 & 7;
		int t = (id == 0 ? MID - 4 : id < 4 ? MID - 3 : id == 7 ? MID - 1 : MID - 2) + (wide.at(x, y) > 0.55f ? 1 : 0);
		float seam = cells.seam();
		if (seam < 1.3f) {
			return cells.dy < 0 ? t + 3 : t - 2;
		}
		// every plate breaks the light along one line
		float side = cells.dx * ((cells.id >>> 5 & 1) == 0 ? 0.7f : -0.7f) + cells.dy;
		if (side < -1) {
			t++;
		}
		return (cells.id >>> 24 & 7) == 0 && Math.abs(cells.dx + 3) < 0.6f && Math.abs(cells.dy + 2) < 2 ? 14 : t;
	}

	private int bone(int x, int y) {
		int t = patches(x, y);
		int s = stamp(BONES, x, y, 21, 14, 96, 163);
		if (s != 0) {
			return t + s;
		}
		cells.look(x, y, 26, 18, 0.9f, seed + 164);
		if (cells.seam() < 1.2f && Noise.smooth(x, y, 15, seed + 165) > 0.42f) {
			return t - 3;
		}
		return (Noise.hash(x, y, seed + 166) & 63) == 0 ? t - 2 : t;
	}

	private int endstone(int x, int y) {
		int t = patches(x, y);
		int cx = Math.floorDiv(x, 29);
		int cy = Math.floorDiv(y, 22);
		int r = Noise.hash(cx, cy, seed + 173);
		if ((r & 7) < 4) {
			float rad = 1.6f + (r >>> 4 & 7) * 0.6f;
			float dx = x - cx * 29 - 7 - (r >>> 8 & 15) * 0.95f;
			float dy = (y - cy * 22 - 6 - (r >>> 12 & 15) * 0.65f) * 1.35f;
			float d = (float) Math.sqrt(dx * dx + dy * dy);
			if (d < rad) {
				return dx + dy < -rad * 0.35f ? t - 5 : t - 3;
			}
			if (d < rad + 1.2f) {
				return dx + dy > 0 ? t + 3 : t + 1;
			}
		}
		return t + stamp(PEBBLES, x, y, 16, 13, 60, 174);
	}

	private int ash(int x, int y) {
		int t = patches(x, y);
		cells.look(x + 6 * Noise.smooth(x, y, 12, seed + 183), y + 4 * Noise.smooth(x, y, 9, seed + 184), 40, 30, 0.95f, seed + 185);
		float seam = cells.seam();
		float heat = wide.at(x, y) * 0.7f + fine.at(x, y) * 0.3f;
		if (seam < 1.6f && heat > 0.52f) {
			return seam < 0.8f ? EMBERS[heat > 0.72f ? 3 : heat > 0.62f ? 2 : 1] : EMBERS[0];
		}
		if (seam < 1.3f) {
			return t - 4;
		}
		int r = Noise.hash(x, y, seed + 187) & 1023;
		if (r < 2) {
			return EMBERS[1 + r];
		}
		return t + stamp(PEBBLES, x, y, 17, 13, 80, 188) * 2 / 3;
	}

	private int rift(int x, int y) {
		float n = wide.at(x, y) * 0.76f + fine.at(x, y) * 0.24f;
		float at = n * 9f - Noise.floor(n * 9f);
		int t = n > 0.6f ? MID + 1 : n < 0.38f ? MID - 1 : MID;
		if (at < 0.1f) {
			return Noise.smooth(x, y, 13, seed + 192) > 0.35f ? t + 4 : t + 1;
		}
		if ((Noise.hash(x, y, seed + 193) & 1023) == 0) {
			return 0xFF71D5C2;
		}
		return at > 0.88f ? t - 1 : t;
	}

	/** Only the weave; the border runs around the whole carpet and is the painter's work. */
	private int carpet(int x, int y) {
		int dx = Math.floorMod(x, 16) - 8;
		int dy = Math.floorMod(y, 16) - 8;
		int d = Math.abs(dx) + Math.abs(dy);
		if (d == 7 || d <= 1) {
			return MID + 3;
		}
		return d == 6 || d == 8 ? MID - 2 : (x + y & 3) == 0 ? MID - 1 : MID;
	}
}
