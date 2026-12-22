package dev.softwarevault.lanternbound.game.world;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;

/**
 * Works out, once per map, which sprites every tile needs: its base, soft edges spilling
 * in from neighbours, cliff faces, shore foam. Drawing a frame is then a flat loop.
 */
final class GroundCache {
	private static final int T = Level.T;
	private static final int WATER_FRAMES = 3;

	private final int w;
	private final int h;
	private final Sprite[] base;
	private final Sprite[][] water;
	private final Sprite[][] overlays;

	GroundCache(Atlas atlas, MapData map) {
		this.w = map.width;
		this.h = map.height;
		base = new Sprite[w * h];
		water = new Sprite[w * h][];
		overlays = new Sprite[w * h][];
		String set = map.set;
		List<Sprite> layer = new ArrayList<>();
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				int i = y * w + x;
				Terrain t = map.at(x, y);
				int v = variant(x, y, t.variants);
				layer.clear();
				switch (t.kind) {
					case VOID -> {
						Terrain above = map.at(x, y - 1);
						if (above.kind != Terrain.Kind.VOID) {
							base[i] = find(atlas, set, "underside", variant(x, y, 3));
						}
					}
					case WALL -> {
						// past the last row the wall just carries on, so there it has no front to show
						boolean face = y + 1 < h && map.at(x, y + 1) != t;
						base[i] = find(atlas, set, t.sprite + (face ? "_face" : "_top"), v);
					}
					case WATER -> {
						Sprite[] frames = new Sprite[WATER_FRAMES];
						for (int f = 0; f < WATER_FRAMES; f++) {
							frames[f] = find(atlas, set, t.sprite, f);
						}
						water[i] = frames;
						addEdges(atlas, map, set, x, y, t, layer);
						int foam = 0;
						if (land(map.at(x, y - 1))) {
							foam |= 1;
						}
						if (land(map.at(x + 1, y))) {
							foam |= 2;
						}
						if (land(map.at(x, y + 1))) {
							foam |= 4;
						}
						if (land(map.at(x - 1, y))) {
							foam |= 8;
						}
						if (foam != 0) {
							Sprite s = atlas.find("te.foam." + foam);
							if (s != null) {
								layer.add(0, s);
							}
						}
					}
					default -> {
						base[i] = find(atlas, set, t.sprite, v);
						if (t == Terrain.FLOWERS) {
							layer.add(atlas.get("t.flowers." + variant(x + 7, y + 3, 4)));
						} else if (t == Terrain.TALLGRASS) {
							layer.add(atlas.get("t.tallgrass." + variant(x + 3, y + 9, 3)));
						}
						addEdges(atlas, map, set, x, y, t, layer);
					}
				}
				overlays[i] = layer.isEmpty() ? null : layer.toArray(new Sprite[0]);
			}
		}
	}

	private static boolean land(Terrain t) {
		return t.kind == Terrain.Kind.FLOOR;
	}

	/** Higher-priority neighbours spill a ragged edge onto this tile. */
	private static void addEdges(Atlas atlas, MapData map, String set, int x, int y, Terrain self, List<Sprite> out) {
		Terrain[] seen = new Terrain[8];
		int seenCount = 0;
		Terrain[] around = {
				map.at(x, y - 1), map.at(x + 1, y), map.at(x, y + 1), map.at(x - 1, y),
				map.at(x + 1, y - 1), map.at(x + 1, y + 1), map.at(x - 1, y + 1), map.at(x - 1, y - 1)};
		for (Terrain n : around) {
			if (n.kind != Terrain.Kind.FLOOR || n.priority <= self.priority || n.blendsWith(self)) {
				continue;
			}
			boolean dup = false;
			for (int k = 0; k < seenCount; k++) {
				dup |= seen[k].sprite.equals(n.sprite);
			}
			if (!dup) {
				seen[seenCount++] = n;
			}
		}
		// lower priorities first so the strongest edge ends on top
		for (int a = 0; a < seenCount; a++) {
			for (int b = a + 1; b < seenCount; b++) {
				if (seen[b].priority < seen[a].priority) {
					Terrain tmp = seen[a];
					seen[a] = seen[b];
					seen[b] = tmp;
				}
			}
		}
		for (int k = 0; k < seenCount; k++) {
			String sprite = seen[k].sprite;
			int mask = 0;
			mask |= same(around[0], sprite) ? 1 : 0;
			mask |= same(around[1], sprite) ? 2 : 0;
			mask |= same(around[2], sprite) ? 4 : 0;
			mask |= same(around[3], sprite) ? 8 : 0;
			if (mask != 0) {
				Sprite s = edge(atlas, set, "te", sprite, Integer.toString(mask));
				if (s != null) {
					out.add(s);
				}
			}
			// corners only where neither side already covers them
			if (same(around[4], sprite) && (mask & 3) == 0) {
				addCorner(atlas, set, sprite, "ne", out);
			}
			if (same(around[5], sprite) && (mask & 6) == 0) {
				addCorner(atlas, set, sprite, "se", out);
			}
			if (same(around[6], sprite) && (mask & 12) == 0) {
				addCorner(atlas, set, sprite, "sw", out);
			}
			if (same(around[7], sprite) && (mask & 9) == 0) {
				addCorner(atlas, set, sprite, "nw", out);
			}
		}
	}

	private static void addCorner(Atlas atlas, String set, String sprite, String corner, List<Sprite> out) {
		Sprite s = edge(atlas, set, "tc", sprite, corner);
		if (s != null) {
			out.add(s);
		}
	}

	private static boolean same(Terrain t, String sprite) {
		return t.kind == Terrain.Kind.FLOOR && t.sprite.equals(sprite);
	}

	private static Sprite edge(Atlas atlas, String set, String kind, String sprite, String key) {
		Sprite s = atlas.find(kind + "." + set + "." + sprite + "." + key);
		return s != null ? s : atlas.find(kind + "." + sprite + "." + key);
	}

	static Sprite find(Atlas atlas, String set, String sprite, int v) {
		Sprite s = atlas.find("t." + set + "." + sprite + "." + v);
		if (s == null) {
			s = atlas.find("t." + sprite + "." + v);
		}
		if (s == null) {
			s = atlas.find("t." + set + "." + sprite + ".0");
		}
		if (s == null) {
			s = atlas.get("t." + sprite + ".0");
		}
		return s;
	}

	private static int variant(int x, int y, int n) {
		if (n <= 1) {
			return 0;
		}
		int hsh = x * 73856093 ^ y * 19349663;
		hsh ^= hsh >>> 13;
		hsh *= 0x5bd1e995;
		hsh ^= hsh >>> 15;
		// favour the plain variant so the ground doesn't look noisy
		int r = Math.floorMod(hsh, 100);
		if (r < 55) {
			return 0;
		}
		return 1 + Math.floorMod(hsh >>> 8, n - 1);
	}

	void draw(Canvas g, float camX, float camY, float time) {
		edges(g, camX, camY);
		int x0 = Math.max(0, (int) Math.floor(camX / T));
		int y0 = Math.max(0, (int) Math.floor(camY / T));
		int x1 = Math.min(w - 1, (int) Math.floor((camX + g.width()) / T));
		int y1 = Math.min(h - 1, (int) Math.floor((camY + g.height()) / T));
		int frame = (int) (time * 2.2f) % WATER_FRAMES;
		for (int y = y0; y <= y1; y++) {
			float sy = y * T - camY;
			for (int x = x0; x <= x1; x++) {
				int i = y * w + x;
				float sx = x * T - camX;
				Sprite b = water[i] != null ? water[i][(frame + ((x * 7 + y * 3) % 5 == 0 ? 1 : 0)) % WATER_FRAMES] : base[i];
				if (b != null) {
					g.sprite(b, sx - b.ox(), sy - b.oy(), 1, Canvas.WHITE);
				}
				Sprite[] o = overlays[i];
				if (o != null) {
					for (Sprite s : o) {
						g.sprite(s, sx - s.ox(), sy - s.oy(), 1, Canvas.WHITE);
					}
				}
			}
		}
	}

	/**
	 * A map smaller than the screen (an arena on a big monitor) would leave bare void at
	 * its sides; repeat its outermost tiles there instead, so walls just carry on.
	 */
	private void edges(Canvas g, float camX, float camY) {
		int vx0 = (int) Math.floor(camX / T);
		int vy0 = (int) Math.floor(camY / T);
		int vx1 = (int) Math.floor((camX + g.width()) / T);
		int vy1 = (int) Math.floor((camY + g.height()) / T);
		if (vx0 >= 0 && vy0 >= 0 && vx1 < w && vy1 < h) {
			return;
		}
		for (int y = vy0; y <= vy1; y++) {
			for (int x = vx0; x <= vx1; x++) {
				if (x >= 0 && y >= 0 && x < w && y < h) {
					continue;
				}
				int i = Math.max(0, Math.min(h - 1, y)) * w + Math.max(0, Math.min(w - 1, x));
				Sprite b = water[i] != null ? water[i][0] : base[i];
				if (b != null) {
					g.sprite(b, x * T - camX - b.ox(), y * T - camY - b.oy(), 1, Canvas.WHITE);
				}
			}
		}
	}
}
