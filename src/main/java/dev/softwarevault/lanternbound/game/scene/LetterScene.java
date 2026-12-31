package dev.softwarevault.lanternbound.game.scene;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.story.Script;
import dev.softwarevault.lanternbound.game.util.Mth;

/**
 * A letter, unfolded in front of the hero and read at its own pace. The words come from a label
 * "letter_ID" in the story files, one line of the paper after another; the last one is the name
 * at the bottom. What sort of paper it is depends on who wrote it.
 */
public final class LetterScene extends Scene {
	/** @param ribbon colour of the ribbon it was tied with, or 0 for none */
	private record Paper(int sheet, int edge, int ink, int ribbon, String seal, String kind) {
		Paper(int sheet, int edge, int ink, int ribbon, String seal) {
			this(sheet, edge, ink, ribbon, seal, "paper");
		}

		/** Dark paper has a line of something bright drawn round it. */
		boolean gilded() {
			return (sheet >> 8 & 0xFF) < (edge >> 8 & 0xFF);
		}
	}

	private static final Paper AMA = new Paper(0xFFEFE6D2, 0xFF9A8468, 0xFF2C3A66, 0xFF4A8AD0, "");
	private static final Paper VIGIL = new Paper(0xFFF2E6C8, 0xFFA88848, 0xFF4A3420, 0, "");
	private static final Paper LINNET = new Paper(0xFFF6EFE0, 0xFF9A8468, 0xFF1F3B2C, 0, "bird");
	private static final Paper POST = new Paper(0xFFF6EFE0, 0xFF9A8468, 0xFF3A2618, 0, "goose");
	/** What some people write on, for want of paper or because they have better. */
	private static final Map<String, Paper> OWN = Map.ofEntries(
			Map.entry("post_burlap", new Paper(0xFFDCBE84, 0xFF8A6A3C, 0xFF4A2E18, 0, "goose", "burlap")),
			Map.entry("post_grandmother", new Paper(0xFFAEC484, 0xFF5A7A3C, 0xFF24401C, 0, "", "leaf")),
			Map.entry("post_nix", new Paper(0xFFF2F0F8, 0xFFA8A0C0, 0xFF4A3A68, 0, "goose")),
			Map.entry("post_vey", new Paper(0xFFF2F0F8, 0xFFA8A0C0, 0xFF4A3A68, 0, "goose")),
			Map.entry("post_orrin", new Paper(0xFFEADFC4, 0xFFB08A40, 0xFF5A2A14, 0xFFB03A34, "goose")),
			Map.entry("post_lumen", new Paper(0xFFF4F0FF, 0xFFB8A8F0, 0xFF6A58C8, 0, "goose")),
			Map.entry("post_accord", new Paper(0xFFF2D8B8, 0xFFB05A30, 0xFF7A2A14, 0, "goose")),
			Map.entry("post_moon", new Paper(0xFFE6EAF8, 0xFF8C98C8, 0xFF3A4470, 0, "goose")),
			Map.entry("post_twelve", new Paper(0xFF2C2044, 0xFFC89A50, 0xFFFFE07A, 0, "goose")),
			Map.entry("post_hoar", new Paper(0xFFDCEFF8, 0xFF88B4D0, 0xFF35587A, 0, "")),
			Map.entry("post_nocturne", new Paper(0xFF1E1A38, 0xFF5A4E8C, 0xFFD8D4F0, 0, "")),
			Map.entry("post_sun", new Paper(0xFFFFEAA6, 0xFFE8A030, 0xFF8C4A10, 0, "goose")),
			Map.entry("post_posy", new Paper(0xFFFAF4E4, 0xFFB89868, 0xFF2F6B8C, 0, "goose")));
	/** Not paper at all: cut into the wall above a forge. */
	private static final Paper STONE = new Paper(0xFFA6A2B4, 0xFF3C384C, 0xFF241F30, 0, "", "stone");

	private final Paper paper;
	private final List<String> says = new ArrayList<>();
	private List<List<Row>> pages;
	private int builtFor = -1;
	private int scale = 1;
	private int page;
	private float reveal;
	private int length;
	private float fold;
	private boolean leaving;
	private final Runnable after;
	/** Letters from people who mattered have a tune of their own. */
	private boolean tune;

	/** One line on the paper: its words, whether they stand on the right, and the gap above. */
	private record Row(String text, boolean right, int gap) {
	}

	public LetterScene(Game game, String id) {
		this(game, id.startsWith("ama") ? AMA : id.equals("vigil") ? VIGIL : id.equals("tamsin") ? LINNET : id.equals("anvil") ? STONE : OWN.getOrDefault(id, POST),
				words(game, id), null);
		tune = paper == AMA || paper == VIGIL || paper == LINNET;
	}

	/** A letter whose words are made up on the spot, like the ones that come with the daily post. */
	public LetterScene(Game game, List<String> words, Runnable after) {
		this(game, POST, words, after);
	}

	private LetterScene(Game game, Paper paper, List<String> words, Runnable after) {
		super(game);
		this.paper = paper;
		this.says.addAll(words);
		this.after = after;
	}

	public static List<String> words(Game game, String id) {
		List<String> out = new ArrayList<>();
		for (Script.Line line : game.script().label("letter_" + id)) {
			if (line instanceof Script.Say say) {
				WorldScene w = game.world();
				out.add(w == null ? say.text() : w.story().expand(say.text()));
			}
		}
		return out;
	}

	@Override
	public void enter() {
		game.audio().play(paper == STONE ? "select" : "letter_open", 0.6f, 1f);
		if (tune && game.world() != null && game.world().songbookSong() == null) {
			game.music("letters");
		}
	}

	private int wide() {
		return Math.min(scale > 1 ? 330 : 226, game.viewWidth() - 24);
	}

	private int most() {
		return game.viewHeight() - 40;
	}

	/** Fits the words onto as many sheets as they need for the window as it is now. */
	private void build() {
		int key = game.viewWidth() * 10_000 + game.viewHeight() + (game.settings().bigText ? 50_000_000 : 0);
		if (pages != null && builtFor == key) {
			return;
		}
		builtFor = key;
		scale = game.settings().bigText ? 2 : 1;
		Font f = game.font();
		int w = (wide() - 32) / scale;
		pages = new ArrayList<>();
		List<Row> now = new ArrayList<>();
		int h = 0;
		int room = most() - 34;
		for (int i = 0; i < says.size(); i++) {
			boolean sign = i == says.size() - 1 && says.size() > 1;
			List<String> lines = f.wrap(says.get(i), w);
			int gap = i == 0 ? 0 : 5 * scale;
			for (int k = 0; k < lines.size(); k++) {
				int need = Font.LINE * scale + (k == 0 ? gap : 0);
				if (h + need > room && !now.isEmpty()) {
					pages.add(now);
					now = new ArrayList<>();
					h = 0;
				}
				now.add(new Row(lines.get(k), sign, k == 0 && !now.isEmpty() ? gap : 0));
				h += need;
			}
		}
		pages.add(now);
		page = Math.min(page, pages.size() - 1);
		start();
	}

	private void start() {
		reveal = 0;
		length = 0;
		for (Row r : pages.get(page)) {
			length += Font.visibleLength(r.text());
		}
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		build();
		fold = Mth.approach(fold, leaving ? 0 : 1, dt * 4.5f);
		if (leaving) {
			if (fold <= 0) {
				close();
				if (tune && game.world() != null) {
					game.world().startMusic();
				}
				if (after != null) {
					after.run();
				}
			}
			return;
		}
		if (fold < 1) {
			return;
		}
		reveal = Math.min(length, reveal + game.settings().charsPerSecond() * 1.15f * dt);
		Input in = game.input();
		if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.pressed(Button.BACK) || in.clicked()) {
			if (reveal < length) {
				reveal = length;
			} else if (page < pages.size() - 1) {
				page++;
				start();
				game.audio().play("page", 0.4f, 1.05f);
			} else {
				leaving = true;
				game.audio().play("page", 0.4f, 0.9f);
			}
		}
	}

	/** Whether every word of the last sheet is on the screen, for the tests. */
	public boolean read() {
		return pages != null && page == pages.size() - 1 && reveal >= length;
	}

	@Override
	public void render(Canvas g, float alpha) {
		build();
		Font f = game.font();
		g.rect(0, 0, g.width(), g.height(), Mth.withAlpha(0xFF0B0814, 0.55f * fold));
		List<Row> rows = pages.get(page);
		int h = 30;
		for (Row r : rows) {
			h += r.gap() + Font.LINE * scale;
		}
		h = Math.max(h, 92);
		int w = wide();
		// it opens from the fold in the middle
		int shown = Math.max(6, Math.round(h * Mth.easeOutCubic(fold)));
		int x = (g.width() - w) / 2;
		int y = (g.height() - shown) / 2 - 4;
		g.rect(x + 3, y + 3, w, shown, 0x60000000);
		boolean leaf = paper.kind().equals("leaf");
		game.ui().sheet(g, leaf ? "paper" : paper.kind(), x, y, w, shown, paper.sheet());
		if (leaf) {
			veins(g, x, y, w, shown);
		}
		if (paper.gilded() && shown > 20) {
			g.frame(x + 4, y + 4, w - 8, shown - 8, paper.edge());
			for (int k = 0; k < 4; k++) {
				g.rect(k % 2 == 0 ? x + 3 : x + w - 6, k < 2 ? y + 3 : y + shown - 6, 3, 3, paper.edge());
			}
		}
		// the creases of a sheet that was folded in three, and a little wear along them
		for (int k = paper.kind().equals("paper") ? 1 : 3; k < 3; k++) {
			int cy = y + shown * k / 3;
			g.rect(x + 1, cy, w - 2, 1, 0x26000000);
			g.rect(x + 1, cy + 1, w - 2, 1, paper.gilded() ? 0x14FFFFFF : 0x50FFFFFF);
		}
		if (paper.ribbon() != 0) {
			ribbon(g, x + w - 18, y, shown);
		}
		if (fold < 1) {
			return;
		}
		if (!paper.seal().isEmpty()) {
			Sprite s = game.atlas().get("ui.seal_" + paper.seal());
			g.sprite(s, x + w - s.w() - 7, y + 6, 1, Canvas.WHITE);
		}
		int left = (int) reveal;
		int ly = y + 14;
		for (Row r : rows) {
			ly += r.gap();
			float lx = r.right() ? x + w - 18 - f.width(r.text()) * scale : x + 16;
			f.rich(g, r.text(), lx, ly, scale, paper.ink(), Math.max(0, left), game.time(), false);
			left -= Font.visibleLength(r.text());
			ly += Font.LINE * scale;
		}
		if (reveal >= length) {
			int bob = Math.round((float) Math.sin(game.time() * 5));
			g.sprite(game.atlas().get("ui.next"), x + w / 2f - 3, y + shown - (paper.gilded() ? 14 : 9) + bob, 1, paper.gilded() ? 0xFFFFFFFF : 0xFF6A5040);
		}
	}

	/** A leaf has one long vein and many short ones that leave it on both sides. */
	private static void veins(Canvas g, int x, int y, int w, int h) {
		int mid = y + h / 2;
		g.rect(x + 2, mid, w - 4, 2, 0x5C6E9448);
		g.rect(x + 2, mid + 2, w - 4, 1, 0x50DCEBB4);
		for (int from = x - h / 4; from < x + w; from += 26) {
			for (int d = 3; d < h / 2 - 2; d += 2) {
				int vx = from + d / 2 + d / 4;
				if (vx > x + 2 && vx < x + w - 4) {
					g.rect(vx, mid - d, 2, 2, 0x406E9448);
					g.rect(vx, mid + 1 + d, 2, 2, 0x406E9448);
				}
			}
		}
	}

	/** The ribbon hangs over the top edge, untied. */
	private void ribbon(Canvas g, int x, int y, int h) {
		int c = paper.ribbon();
		int dark = Mth.lerpColor(c, 0xFF120D1C, 0.35f);
		int tall = Math.min(26, h);
		for (int i = -3; i < tall; i++) {
			int sway = Math.round((float) Math.sin(i * 0.22 + game.time() * 1.4) * i / 14f);
			g.rect(x + sway - 1, y + i, 6, 1, dark);
			g.rect(x + sway, y + i, 4, 1, i % 7 == 0 ? dark : c);
			g.rect(x + 8 - sway, y + i, 5, 1, dark);
			g.rect(x + 9 - sway, y + i, 3, 1, i % 6 == 0 ? dark : Mth.lerpColor(c, 0xFFFFFFFF, 0.15f));
		}
		// and the bow it was tied with sits on the edge
		g.draw(game.atlas().get("ui.bow"), x + 6, y, Mth.lerpColor(c, 0xFFFFFFFF, 0.2f));
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
