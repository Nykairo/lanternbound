package dev.softwarevault.lanternbound.game.world;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.gfx.Picture;

/**
 * Colour coming back to a place that had none left. Everything is grey except inside these circles:
 * a small one round everybody who is awake, and one that starts at a lantern and doesn't stop.
 */
public final class Wash {
	/** Circles on the ground are seen from above at a slant, so they are this much lower than wide. */
	private static final float SLANT = 0.78f;

	/** Where a circle is, how wide it is now, how wide it wants to be and how many pixels a second that takes. */
	private static final class Circle {
		final String id;
		final float x;
		final float y;
		float r;
		float to;
		float pace = 34;

		Circle(String id, float x, float y, float r, float to) {
			this.id = id;
			this.x = x;
			this.y = y;
			this.r = r;
			this.to = to;
		}
	}

	private final List<Circle> circles = new ArrayList<>();
	private boolean flooding;
	private boolean over;

	/** Somebody has woken up, or something has: colour all around them from now on. Does nothing the second time. */
	public void wake(String id, float x, float y, float r, boolean atOnce) {
		for (Circle c : circles) {
			if (c.id.equals(id)) {
				return;
			}
		}
		circles.add(new Circle(id, x, y, atOnce ? r : 0, r));
	}

	/** The one that goes over everything, all the way to the farthest corner. */
	public void flood(float x, float y, float far) {
		Circle c = new Circle("", x, y, 6, far / SLANT + 20);
		c.pace = 150;
		circles.add(c);
		flooding = true;
	}

	public boolean flooding() {
		return flooding;
	}

	/** True once there is nothing grey left. */
	public boolean over() {
		return over;
	}

	public void tick(float dt) {
		for (Circle c : circles) {
			if (c.r < c.to) {
				c.r = Math.min(c.to, c.r + c.pace * dt);
				c.pace *= 1 + 0.35f * dt;
				over |= c.id.isEmpty() && c.r >= c.to;
			}
		}
	}

	/** Whether there is colour at this place on the ground. */
	public boolean covers(float x, float y) {
		for (Circle c : circles) {
			float dx = x - c.x;
			float dy = (y - c.y) / SLANT;
			if (dx * dx + dy * dy < c.r * c.r) {
				return true;
			}
		}
		return false;
	}

	int count() {
		return circles.size();
	}

	float x(int i) {
		return circles.get(i).x;
	}

	/** The first row of a circle, in the world. */
	float top(int i) {
		Circle c = circles.get(i);
		return c.y - c.r * SLANT;
	}

	float bottom(int i) {
		Circle c = circles.get(i);
		return c.y + c.r * SLANT;
	}

	/** Half the width of a circle in this row, with an edge that isn't quite even. */
	float half(int i, float y) {
		Circle c = circles.get(i);
		float dy = (y - c.y) / SLANT;
		float in = c.r * c.r - dy * dy;
		if (in <= 0) {
			return 0;
		}
		return Math.max(0, (float) (Math.sqrt(in) + Math.sin(y * 0.37 + c.x) * Math.min(3, c.r * 0.05)));
	}

	/** The same picture without its colours; the sprites that have a grey side are drawn with the same rule. */
	static Picture drained(Picture p) {
		int[] out = new int[p.argb.length];
		for (int i = 0; i < out.length; i++) {
			int c = p.argb[i];
			float k = ((c >> 16 & 255) * 0.3f + (c >> 8 & 255) * 0.55f + (c & 255) * 0.15f) / 255f;
			k = 0.16f + k * 0.72f;
			out[i] = c & 0xFF000000 | (int) (238 * k) << 16 | (int) (236 * k) << 8 | (int) (255 * k);
		}
		return new Picture(p.w, p.h, out);
	}
}
