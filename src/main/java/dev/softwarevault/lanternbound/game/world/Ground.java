package dev.softwarevault.lanternbound.game.world;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Picture;
import dev.softwarevault.lanternbound.game.util.Noise;

/**
 * The ground of one map. It is painted once, the first time somebody looks at it, and after that a
 * whole screen of it is a single picture with moving water under its holes.
 */
final class Ground {
	/** Ground painted past the map's edge even when the view fits inside, for when the screen shakes. */
	private static final int SPARE = 16;

	private final MapData map;
	/** What has always stood here; its shadows are part of the picture. */
	private final List<PropInstance> props;
	private final Liquid liquid;
	/** Whether there is a hole or an edge anywhere to look at the sky through. */
	final boolean skyShows;
	private Picture land;
	/** World position of the picture's corner. */
	private int left;
	private int top;
	private List<int[]> puddles = List.of();
	/** How far the camera may go up past the map. */
	int above;

	Ground(MapData map, List<PropInstance> props) {
		this.map = map;
		this.props = new ArrayList<>(props);
		this.props.forEach(p -> p.grounded = true);
		boolean lava = false;
		boolean any = false;
		boolean open = false;
		for (Terrain t : map.ground) {
			any |= t.kind == Terrain.Kind.WATER;
			lava |= t == Terrain.LAVA;
			open |= t.kind == Terrain.Kind.VOID;
		}
		liquid = any ? Liquid.of(lava, map.set) : null;
		skyShows = open;
	}

	/** Something that always stood here is gone, and its shadow goes with it. */
	void forget(PropInstance prop) {
		if (props.remove(prop)) {
			land = null;
		}
	}

	private void paint(int viewW, int viewH) {
		int mx = margin(viewW - map.width * Level.T);
		int my = margin(Math.max(viewH - map.height * Level.T, 2 * above));
		if (land != null && -left >= mx && -top >= my) {
			return;
		}
		GroundPainter p = new GroundPainter(map, mx, my);
		p.paint(props);
		int w = map.width * Level.T + 2 * mx;
		int h = map.height * Level.T + 2 * my;
		land = new Picture(w, h, p.out);
		left = -mx;
		top = -my;
		puddles = p.puddles();
	}

	/** How much of the ground has to go on past the map on each side, in whole tiles. */
	private static int margin(int missing) {
		int need = Math.max(0, (missing + 1) / 2) + SPARE;
		return (need + Level.T - 1) / Level.T * Level.T;
	}

	void draw(Canvas g, float camX, float camY, float time) {
		if (!g.seen()) {
			return;
		}
		paint(g.width(), g.height());
		if (liquid != null) {
			liquid.draw(g, puddles, camX, camY, time);
		}
		int u = Math.max(0, Noise.floor(camX - left));
		int v = Math.max(0, Noise.floor(camY - top));
		int w = Math.min(land.w - u, g.width() + 2);
		int h = Math.min(land.h - v, g.height() + 2);
		if (w > 0 && h > 0) {
			g.picture(land, left + u - camX, top + v - camY, u, v, w, h);
		}
	}
}
