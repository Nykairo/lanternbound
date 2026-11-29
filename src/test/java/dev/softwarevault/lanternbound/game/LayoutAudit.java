package dev.softwarevault.lanternbound.game;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.gfx.LayoutProbe;

/**
 * Collects where text and boxes landed in one frame and points out what a player would
 * call broken: words on top of other words, words past the edge of the screen, words
 * hanging out of the box they belong in and words cut in half by a box drawn after them.
 * World text (names, damage numbers) is left out, and so is anything a higher scene in
 * the stack hides on purpose, like the HUD under an open menu.
 */
final class LayoutAudit implements LayoutProbe.Listener {
	static final class Text {
		final String s;
		final int layer;
		float x0;
		float y0;
		float x1;
		float y1;
		boolean cut;

		Text(String s, float x, float y, float w, float h, int layer) {
			this.s = s;
			this.layer = layer;
			x0 = x;
			y0 = y;
			x1 = x + w;
			y1 = y + h;
		}

		boolean near(Text o) {
			return s.equals(o.s) && layer == o.layer && Math.abs(x0 - o.x0) <= 2.5f && Math.abs(y0 - o.y0) <= 2.5f;
		}

		void merge(Text o) {
			x0 = Math.min(x0, o.x0);
			y0 = Math.min(y0, o.y0);
			x1 = Math.max(x1, o.x1);
			y1 = Math.max(y1, o.y1);
		}

		boolean touches(Box b) {
			return Math.min(x1, b.x1) - Math.max(x0, b.x0) > 0.5f && Math.min(y1, b.y1) - Math.max(y0, b.y0) > 0.5f;
		}

		boolean inside(Box b) {
			return x0 >= b.x0 - 0.5f && y0 >= b.y0 - 0.5f && x1 <= b.x1 + 0.5f && y1 <= b.y1 + 0.5f;
		}

		String label() {
			String one = s.replace('\n', ' ');
			return "\"" + (one.length() > 34 ? one.substring(0, 32) + ".." : one) + "\"";
		}
	}

	record Box(float x0, float y0, float x1, float y1, int layer) {
		float area() {
			return (x1 - x0) * (y1 - y0);
		}

		boolean holds(float x, float y) {
			return x >= x0 && x <= x1 && y >= y0 && y <= y1;
		}
	}

	private final List<Text> texts = new ArrayList<>();
	private final List<Box> panels = new ArrayList<>();

	void begin() {
		texts.clear();
		panels.clear();
	}

	@Override
	public void text(String text, float x, float y, float w, float h, int argb, boolean world, int layer) {
		if (world || (argb >>> 24) < 0x60 || text.isBlank()) {
			return;
		}
		Text t = new Text(text, x, y, w, h, layer);
		for (Text o : texts) {
			if (o.near(t)) {
				o.merge(t); // a shadow or an outline of the same words
				return;
			}
		}
		texts.add(t);
	}

	@Override
	public void panel(float x, float y, float w, float h, int layer) {
		Box b = new Box(x, y, x + w, y + h, layer);
		panels.add(b);
		for (int i = texts.size() - 1; i >= 0; i--) {
			Text t = texts.get(i);
			if (!t.touches(b)) {
				continue;
			}
			if (t.layer < layer || t.inside(b)) {
				texts.remove(i); // hidden on purpose: a menu over the HUD, a popup over its list
			} else {
				t.cut = true;
			}
		}
	}

	@Override
	public void cover(float x, float y, float w, float h, int layer) {
		Box b = new Box(x, y, x + w, y + h, layer);
		texts.removeIf(t -> t.layer < layer && t.touches(b));
	}

	List<String> problems(int width, int height) {
		List<String> out = new ArrayList<>();
		for (Text t : texts) {
			if (t.x0 < -0.5f || t.y0 < -0.5f || t.x1 > width + 0.5f || t.y1 > height + 0.5f) {
				out.add(t.label() + " runs off the screen");
			}
			if (t.cut) {
				out.add(t.label() + " is cut by a box drawn over it");
			}
			Box home = null;
			for (Box b : panels) {
				if (b.layer == t.layer && b.holds(t.x0 + 0.5f, t.y0 + 0.5f) && (home == null || b.area() < home.area())) {
					home = b;
				}
			}
			if (home != null && (t.x1 > home.x1 + 0.5f || t.y1 > home.y1 + 0.5f)) {
				out.add(t.label() + " hangs out of its box");
			}
		}
		for (int i = 0; i < texts.size(); i++) {
			for (int j = i + 1; j < texts.size(); j++) {
				Text a = texts.get(i);
				Text b = texts.get(j);
				float ox = Math.min(a.x1, b.x1) - Math.max(a.x0, b.x0);
				float oy = Math.min(a.y1, b.y1) - Math.max(a.y0, b.y0);
				if (ox > 0.5f && oy > 0.5f) {
					out.add(a.label() + " overlaps " + b.label());
				}
			}
		}
		return out;
	}
}
