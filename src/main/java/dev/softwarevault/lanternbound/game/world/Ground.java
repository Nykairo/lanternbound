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
	/** The same water without its colours, made when it's first needed. */
	private Liquid drainedLiquid;
	private final boolean lava;
	/** Whether there is a hole or an edge anywhere to look at the sky through. */
	final boolean skyShows;
	private Picture land;
	/** The land without its colours, only there while a place is still waiting for them. */
	private Picture drained;
	/** World position of the picture's corner. */
	private int left;
	private int top;
	private List<int[]> puddles = List.of();
	/** How far the camera may go up or down past the map. */
	int beyond;

	Ground(MapData map, List<PropInstance> props) {
		this.map = map;
		this.props = new ArrayList<>(props);
		this.props.forEach(p -> p.grounded = true);
		boolean hot = false;
		boolean any = false;
		boolean open = false;
		for (Terrain t : map.ground) {
			any |= t.kind == Terrain.Kind.WATER;
			hot |= t == Terrain.LAVA;
			open |= t.kind == Terrain.Kind.VOID;
		}
		lava = hot;
		liquid = any ? Liquid.of(hot, map.set) : null;
		skyShows = open;
	}

	/** Something that always stood here is gone, and its shadow goes with it. */
	void forget(PropInstance prop) {
		if (props.remove(prop)) {
			land = null;
			drained = null;
		}
	}

	private void paint(int viewW, int viewH) {
		int mx = margin(viewW - map.width * Level.T);
		int my = margin(Math.max(viewH - map.height * Level.T, 2 * beyond));
		if (land != null && -left >= mx && -top >= my) {
			return;
		}
		GroundPainter p = new GroundPainter(map, mx, my);
		p.paint(props);
		int w = map.width * Level.T + 2 * mx;
		int h = map.height * Level.T + 2 * my;
		land = new Picture(w, h, p.out);
		drained = null;
		left = -mx;
		top = -my;
		puddles = p.puddles();
	}

	/** How much of the ground has to go on past the map on each side, in whole tiles. */
	private static int margin(int missing) {
		int need = Math.max(0, (missing + 1) / 2) + SPARE;
		return (need + Level.T - 1) / Level.T * Level.T;
	}

	/** @param wash how much of the place has its colours back, or null when all of it has */
	void draw(Canvas g, float camX, float camY, float time, Wash wash) {
		if (!g.seen()) {
			return;
		}
		paint(g.width(), g.height());
		boolean grey = wash != null && !wash.over();
		if (!grey) {
			drained = null;
		} else if (drained == null) {
			drained = Wash.drained(land);
		}
		if (liquid != null) {
			if (grey && !wash.flooding() && drainedLiquid == null) {
				drainedLiquid = Liquid.of(lava, "grey");
			}
			(grey && !wash.flooding() ? drainedLiquid : liquid).draw(g, puddles, camX, camY, time);
		}
		int u = Math.max(0, Noise.floor(camX - left));
		int v = Math.max(0, Noise.floor(camY - top));
		int w = Math.min(land.w - u, g.width() + 2);
		int h = Math.min(land.h - v, g.height() + 2);
		if (w > 0 && h > 0) {
			g.picture(grey ? drained : land, left + u - camX, top + v - camY, u, v, w, h);
			if (grey) {
				circles(g, wash, camX, camY, u, v, w, h);
			}
		}
	}

	private static final int ROW = 2;

	/** The coloured land shows through in circles, laid out in rows two pixels high. */
	private void circles(Canvas g, Wash wash, float camX, float camY, int u, int v, int w, int h) {
		for (int i = 0; i < wash.count(); i++) {
			int from = Math.max(v, Noise.floor(wash.top(i)) - top);
			int to = Math.min(v + h, Noise.floor(wash.bottom(i)) - top + 1);
			from -= Math.floorMod(from, ROW);
			for (int y = Math.max(from, 0); y < to; y += ROW) {
				float half = wash.half(i, y + top + ROW / 2f);
				int a = Math.max(u, Math.round(wash.x(i) - half) - left);
				int b = Math.min(u + w, Math.round(wash.x(i) + half) - left);
				if (b > a) {
					g.picture(land, left + a - camX, top + y - camY, a, y, b - a, Math.min(ROW, land.h - y));
				}
			}
		}
	}
}
