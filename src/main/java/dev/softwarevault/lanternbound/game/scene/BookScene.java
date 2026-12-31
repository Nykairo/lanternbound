package dev.softwarevault.lanternbound.game.scene;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;

/**
 * An open book: a story as far as it has been told, a chapter to a page, to be leafed through.
 * It opens at the latest page.
 */
public final class BookScene extends Scene {
	/**
	 * @param now     true for the page that is still being written
	 * @param picture sprite that goes under the words if there is room, or ""
	 */
	public record Page(String heading, String text, boolean now, String picture) {
	}

	/** Half an open book: a heading (on the first half of a chapter only) and the lines that fit. */
	private record Leaf(String heading, List<String> lines, boolean now, boolean first, String picture) {
	}

	private final String title;
	private final List<Page> pages;
	private List<Leaf> leaves;
	private int builtFor = -1;
	private int scale = 1;
	private int spread;
	private float turning;
	private int turnWay;
	private boolean front;

	public BookScene(Game game, String title, List<Page> pages) {
		super(game);
		this.title = title;
		this.pages = List.copyOf(pages);
	}

	/** Opens it at the front instead of at the page that was written last. */
	BookScene fromTheFront() {
		front = true;
		return this;
	}

	@Override
	public void enter() {
		game.audio().play("page", 0.5f, 0.9f);
	}

	/** How tall a picture is with its frame. */
	private static final int PICTURE = 46;

	/** The height of a line; an empty one between two paragraphs is only half as tall. */
	private int high(String line) {
		return line.isEmpty() ? Font.LINE * scale / 2 : Font.LINE * scale;
	}

	/** How much of the cover shows round the pages. */
	private static final int IN = 7;

	private int[] rect() {
		int w = Math.min(404, game.viewWidth() - 12);
		int h = Math.min(228, game.viewHeight() - 16);
		return new int[] {(game.viewWidth() - w) / 2, (game.viewHeight() - h) / 2, w, h};
	}

	private void build() {
		int key = game.viewWidth() * 10_000 + game.viewHeight() + (game.settings().bigText ? 50_000_000 : 0);
		if (leaves != null && builtFor == key) {
			return;
		}
		boolean opened = leaves != null;
		builtFor = key;
		scale = game.settings().bigText ? 2 : 1;
		Font f = game.font();
		int[] r = rect();
		int w = (r[2] / 2 - 30) / scale;
		leaves = new ArrayList<>();
		for (Page p : pages) {
			List<String> lines = f.wrap(p.text(), w);
			int head = f.wrap(p.heading(), r[2] / 2 - 30).size() * Font.LINE + 10;
			boolean first = true;
			while (first || !lines.isEmpty()) {
				int most = r[3] - 44 - (first ? head : 0);
				int n = 0;
				int tall = 0;
				while (n < lines.size() && (n == 0 || tall + high(lines.get(n)) <= most)) {
					tall += high(lines.get(n++));
				}
				boolean room = tall + Font.LINE * scale + PICTURE + 8 < most;
				leaves.add(new Leaf(p.heading(), new ArrayList<>(lines.subList(0, n)), p.now(), first, n == lines.size() && room ? p.picture() : ""));
				lines = lines.subList(n, lines.size());
				first = false;
			}
		}
		if (!opened && !front) {
			spread = (leaves.size() - 1) / 2;
		}
		spread = Math.min(spread, (leaves.size() - 1) / 2);
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		build();
		turning = Math.max(0, turning - dt * 3.4f);
		Input in = game.input();
		if (age > 0.15f && (in.pressed(Button.BACK) || in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT))) {
			game.audio().play("back", 0.4f, 1f);
			close();
			return;
		}
		int[] r = rect();
		boolean inside = in.mouseIn(r[0], r[1], r[2], r[3]);
		if (in.clicked() && !inside) {
			close();
			return;
		}
		boolean right = in.mouseX() > r[0] + r[2] / 2f;
		int last = (leaves.size() - 1) / 2;
		if ((in.repeat(Button.RIGHT) || in.repeat(Button.DOWN) || in.scrolled() > 0 || in.clicked() && right) && spread < last) {
			turn(1);
		} else if ((in.repeat(Button.LEFT) || in.repeat(Button.UP) || in.scrolled() < 0 || in.clicked() && !right) && spread > 0) {
			turn(-1);
		}
	}

	private void turn(int way) {
		spread += way;
		turning = 1;
		turnWay = way;
		game.audio().play("page", 0.4f, way > 0 ? 1.05f : 0.95f);
	}

	@Override
	public void render(Canvas g, float alpha) {
		build();
		Font f = game.font();
		int[] r = rect();
		int x = r[0];
		int y = r[1];
		int w = r[2];
		int h = r[3];
		int mid = x + w / 2;
		g.rect(0, 0, g.width(), g.height(), 0x99080612);
		// the cover, the stack of pages, and the two that lie open
		g.rect(x + 3, y + 4, w, h, 0x60000000);
		// the end of a ribbon hangs out at the bottom
		g.sprite(game.atlas().get("ui.bookmark"), mid + 26, y + h - 14, 1, Canvas.WHITE);
		game.ui().sheet(g, "cover", x, y, w, h, Canvas.WHITE);
		for (int i = 3; i > 0; i--) {
			g.rect(x + IN - i, y + IN, w - IN * 2 + i * 2, h - IN * 2 + i, i % 2 == 0 ? 0xFFB8A27C : 0xFFDDCBA6);
		}
		game.ui().sheet(g, "page", x + IN, y + IN, w / 2 - IN, h - IN * 2, 0xFFF4E7CA);
		game.ui().sheet(g, "page", mid, y + IN, x + w - IN - mid, h - IN * 2, 0xFFF4E7CA);
		// it dips into the spine
		for (int i = 0; i < 9; i++) {
			int a = 70 - i * 8;
			g.rect(mid - 1 - i, y + IN, 1, h - IN * 2, a << 24 | 0x6A4A30);
			g.rect(mid + i, y + IN, 1, h - IN * 2, (a + 10) << 24 | 0x6A4A30);
		}
		leaf(g, spread * 2, x + 18, y + 14, w / 2 - 30, true);
		leaf(g, spread * 2 + 1, mid + 13, y + 14, w / 2 - 30, false);
		int foot = y + h - 17;
		f.draw(g, title, x + 18, foot, 0xFF8A6A50);
		String count = (spread + 1) + " / " + ((leaves.size() - 1) / 2 + 1);
		f.draw(g, count, x + w - 18 - f.width(count), foot, 0xFF8A6A50);
		if (turning > 0) {
			// the leaf that is just going over
			float t = 1 - turning;
			float open = (float) Math.cos(t * Math.PI) * turnWay;
			int lw = Math.round(Math.abs(open) * (w / 2f - IN - 1));
			int lx = open > 0 ? mid : mid - lw;
			int shade = Math.round(40 + 70 * (1 - Math.abs(open)));
			if (lw > 1) {
				game.ui().sheet(g, "page", lx, y + IN, lw, h - IN * 2, 0xFFE8D8B6);
				// it bends: darker towards the edge that is in the air
				for (int i = 0; i < 6; i++) {
					int from = lx + lw * i / 6;
					int a = Math.round(shade * (0.55f + 0.13f * (open > 0 ? i : 5 - i)));
					g.rect(from, y + IN, lx + lw * (i + 1) / 6 - from, h - IN * 2, a << 24 | 0x6A4A30);
				}
			}
		}
	}

	private void leaf(Canvas g, int i, int x, int y, int w, boolean left) {
		if (i >= leaves.size()) {
			return;
		}
		Font f = game.font();
		Leaf leaf = leaves.get(i);
		if (leaf.first()) {
			for (String l : f.wrap(leaf.heading(), w)) {
				f.draw(g, l, x, y, 0xFF8C5A10);
				y += Font.LINE;
			}
			g.sprite(game.atlas().get("ui.flourish"), x, y, 1, Canvas.WHITE);
			y += 10;
		}
		int ink = leaf.now() ? 0xFF6A3A18 : 0xFF3A2618;
		for (String l : leaf.lines()) {
			f.rich(g, l, x, y, scale, ink, Integer.MAX_VALUE, game.time(), false);
			y += high(l);
		}
		Sprite p = leaf.picture().isEmpty() ? null : game.atlas().find(leaf.picture());
		if (p != null) {
			// glued in, a little crooked frame and the colours of old print
			int[] r = rect();
			int px = x + (w - p.w()) / 2;
			int py = Math.max(y + 8, r[1] + r[3] - 26 - p.h() - (r[3] - 44 - PICTURE - (y - r[1])) / 3);
			g.rect(px - 2, py - 1, p.w() + 6, p.h() + 6, 0x30402010);
			g.rect(px - 3, py - 3, p.w() + 6, p.h() + 6, 0xFFFFF8E6);
			g.frame(px - 3, py - 3, p.w() + 6, p.h() + 6, 0xFFB89868);
			g.rect(px, py, p.w(), p.h(), 0xFFE2CFA8);
			g.sprite(p, px, py, 1, 0xFFF6E4CC);
			for (int k = 0; k < 4; k++) {
				// corners of brown paper hold it down
				int cx = k % 2 == 0 ? px - 4 : px + p.w();
				int cy = k < 2 ? py - 4 : py + p.h();
				g.rect(cx, cy, 4, 4, 0xFF8A6A50);
			}
		}
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
