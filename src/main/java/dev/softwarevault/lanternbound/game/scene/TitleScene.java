package dev.softwarevault.lanternbound.game.scene;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.content.News;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.save.SaveStore;
import dev.softwarevault.lanternbound.game.story.Chapters;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.util.Rng;
import dev.softwarevault.lanternbound.game.world.Sky;

/** The title screen: three story slots under a sky full of rising lanterns. */
public final class TitleScene extends Scene {
	/** The same as mod_version in gradle.properties; a test keeps the two together. */
	public static final String VERSION = "1.6.0";

	private static final int LANTERNS = 22;
	private final SaveStore.Loaded[] slots = new SaveStore.Loaded[SaveStore.SLOTS];
	private final float[] lx = new float[LANTERNS];
	private final float[] ly = new float[LANTERNS];
	private final float[] ls = new float[LANTERNS];
	private int index;
	/** The last few arrows pressed, newest last, to catch the old code. */
	private final StringBuilder arrows = new StringBuilder();
	private static final String OLD_CODE = "UUDDLRLR";
	private float codeFlash;

	public TitleScene(Game game) {
		super(game);
		for (int i = 0; i < LANTERNS; i++) {
			lx[i] = beside(game.rng);
			ly[i] = game.rng.range(0f, 1.2f);
			ls[i] = game.rng.range(0.6f, 1.4f);
		}
	}

	/** Somewhere to the left or to the right, so that no lantern ever rises through the words in the middle. */
	static float beside(Rng rng) {
		float x = rng.range(0.01f, 0.26f);
		return rng.chance(0.5) ? x : 1 - x;
	}

	@Override
	public void enter() {
		reload();
		game.music("title");
	}

	void reload() {
		for (int i = 0; i < slots.length; i++) {
			slots[i] = game.loadSlot(i);
		}
	}

	private int entries() {
		return slots.length + 2;
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		for (int i = 0; i < LANTERNS; i++) {
			ly[i] -= dt * 0.018f * ls[i];
			if (ly[i] < -0.1f) {
				ly[i] = 1.1f;
				lx[i] = beside(game.rng);
			}
		}
		Input in = game.input();
		int[] news = newsRect();
		if (in.pressed(Button.QUESTS) || in.clicked() && in.mouseIn(news[0], news[1], news[2], news[3])) {
			openNews();
			return;
		}
		codeFlash = Math.max(0, codeFlash - dt);
		listenForCode(in);
		int n = entries();
		if (in.repeat(Button.UP)) {
			index = (index + n - 1) % n;
			game.audio().play("tick", 0.3f, 1.1f);
		} else if (in.repeat(Button.DOWN)) {
			index = (index + 1) % n;
			game.audio().play("tick", 0.3f, 1.1f);
		}
		boolean hit = false;
		for (int i = 0; i < n; i++) {
			int[] r = entryRect(i);
			if (in.hover(r[0], r[1], r[2], r[3])) {
				if (index != i) {
					game.audio().play("tick", 0.3f, 1.1f);
				}
				index = i;
				hit = in.clicked();
			}
		}
		if (in.pressed(Button.BACK)) {
			game.requestClose();
			return;
		}
		if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || hit) {
			game.audio().play("select", 0.5f, 1f);
			activate(index);
		}
	}

	/** Somebody with a story who hasn't seen yet what has changed since. */
	private boolean freshNews() {
		if (game.settings().newsRead.equals(VERSION)) {
			return false;
		}
		for (SaveStore.Loaded l : slots) {
			if (l != null && l.save() != null) {
				return true;
			}
		}
		return false;
	}

	private String newsLabel() {
		return "What's new in " + VERSION;
	}

	private int[] newsRect() {
		int w = Math.max(game.font().width(newsLabel()) + 22, 60);
		return new int[] {game.viewWidth() - 6 - w, game.viewHeight() - 26, w, 24};
	}

	private void openNews() {
		game.settings().newsRead = VERSION;
		game.settings().save();
		List<BookScene.Page> pages = new ArrayList<>();
		for (News.Item i : News.ITEMS) {
			pages.add(new BookScene.Page(i.heading(), i.text(), false, i.face().isEmpty() ? "" : "portrait." + i.face() + ".happy"));
		}
		game.push(new BookScene(game, "What's new", pages).fromTheFront());
	}

	/** Up, up, down, down, left, right, left, right: the lanterns wink, and a secret waits in the game. */
	private void listenForCode(Input in) {
		char c = in.pressed(Button.UP) ? 'U' : in.pressed(Button.DOWN) ? 'D' : in.pressed(Button.LEFT) ? 'L' : in.pressed(Button.RIGHT) ? 'R' : 0;
		if (c == 0) {
			return;
		}
		arrows.append(c);
		if (arrows.length() > OLD_CODE.length()) {
			arrows.deleteCharAt(0);
		}
		if (arrows.toString().equals(OLD_CODE)) {
			arrows.setLength(0);
			game.oldCode = true;
			codeFlash = 1.2f;
			game.audio().play("relight", 0.7f, 1.2f);
		}
	}

	private void activate(int i) {
		if (i == slots.length) {
			game.push(new SettingsScene(game));
			return;
		}
		if (i == slots.length + 1) {
			game.requestClose();
			return;
		}
		SaveStore.Loaded l = slots[i];
		int slot = i;
		switch (l.status()) {
			case EMPTY -> game.push(new ChoiceScene(game, "A new story", List.of("Play alone", "Play co-op (two heroes)"),
					pick -> game.push(new CreateScene(game, slot, pick == 1))));
			case OK, RECOVERED -> {
				SaveGame s = l.save();
				if (s.retired) {
					game.push(new MemorialScene(game, s, this::reload));
					return;
				}
				List<String> options = new ArrayList<>(List.of("Continue", "Delete this story"));
				if (s.coop != null) {
					options.add(1, "Partner card");
				}
				game.push(new ChoiceScene(game, s.hero.name + ", level " + s.hero.level, options, pick -> {
					String what = options.get(pick);
					if (what.equals("Continue")) {
						game.continueGame(s);
					} else if (what.equals("Partner card")) {
						game.push(new PartnerScene(game, s));
					} else {
						confirmDelete(slot, s.hero.name);
					}
				}));
			}
			case WRONG_ACCOUNT, DAMAGED -> game.push(new ChoiceScene(game, l.status() == SaveStore.Status.WRONG_ACCOUNT
					? "This story belongs to another account" : "This story can't be read", List.of("Leave it", "Delete it"), pick -> {
						if (pick == 1) {
							confirmDelete(slot, "this story");
						}
					}));
		}
	}

	private void confirmDelete(int slot, String name) {
		game.push(new ConfirmScene(game, "Delete " + name + " for good? This can't be undone.", "Delete", "Keep", () -> {
			game.deleteSlot(slot);
			reload();
			game.audio().play("delete", 0.5f, 1f);
		}));
	}

	private int[] entryRect(int i) {
		int w = 200;
		int x = (game.viewWidth() - w) / 2;
		int top = Math.max(70, game.viewHeight() / 2 - 22);
		if (i < slots.length) {
			return new int[] {x, top + i * 30, w, 27};
		}
		int bw = 97;
		int y = top + slots.length * 30 + 4;
		return new int[] {x + (i - slots.length) * (bw + 6), y, bw, 15};
	}

	private void lamplight(Canvas g, String what, float x, float y, int scale, float strength) {
		Sprite s = game.atlas().get(what);
		g.sprite(s, x - s.w() * scale / 2f, y - s.h() * scale / 2f, scale, Mth.withAlpha(0xFFFFC060, strength));
	}

	@Override
	public boolean opaque() {
		return true;
	}

	@Override
	public boolean rightClickLeaves() {
		return false;
	}

	@Override
	public void render(Canvas g, float alpha) {
		drawSky(g, game, game.time(), lx, ly, ls);
		if (codeFlash > 0 && !game.settings().calm) {
			g.rect(0, 0, g.width(), g.height(), Mth.withAlpha(Colors.GOLD_LIGHT, codeFlash * 0.22f));
		}
		Font f = game.font();
		Ui ui = game.ui();
		Sprite logo = game.atlas().get("title.logo");
		// twice as large where there is room for it, and never anything in between: its pixels are as big as all the others
		int scale = g.width() >= logo.w() * 2 + 60 && entryRect(0)[1] >= logo.h() * 2 + 34 ? 2 : 1;
		float left = (g.width() - logo.w() * scale) / 2f;
		float top = 10 + (float) Math.sin(game.time() * 1.3f) * 2;
		// the O is a lantern, and it is lit
		float flame = 0.86f + 0.08f * (float) Math.sin(game.time() * 6.1f) + 0.06f * (float) Math.sin(game.time() * 9.7f + 1);
		lamplight(g, "fx.glow_l", left + logo.ox() * scale, top + logo.oy() * scale, scale, 0.42f * flame);
		g.sprite(logo, left, top, scale, Canvas.WHITE);
		lamplight(g, "fx.glow_s", left + logo.ox() * scale, top + logo.oy() * scale, scale, 0.34f * flame);
		String under = "a story told in echoes";
		f.outline(g, under, (g.width() - f.width(under)) / 2f, Math.round(14 + logo.h() * scale), Colors.TEXT_DIM, 0xB0120D1C);

		for (int i = 0; i < slots.length; i++) {
			drawSlot(g, i, entryRect(i), index == i);
		}
		ui.button(g, entryRect(3)[0], entryRect(3)[1], entryRect(3)[2], 15, "Settings", index == 3, true);
		ui.button(g, entryRect(4)[0], entryRect(4)[1], entryRect(4)[2], 15, "Back to Minecraft", index == 4, true);

		// with an edge around the letters, because lanterns drift past behind them
		f.outline(g, "Signed in as " + game.core.platform.accountName(), 6, g.height() - 12, Colors.TEXT_FAINT, 0xB0120D1C);
		String status = game.core.platform.skyblockStatus();
		if (!status.isEmpty()) {
			f.outline(g, status, 6, g.height() - 22, Colors.TEAL, 0xB0120D1C);
		}
		int[] news = newsRect();
		boolean fresh = freshNews();
		if (fresh || game.input().mouseIn(news[0], news[1], news[2], news[3])) {
			// it glows a little until somebody has had a look
			float glow = fresh ? 0.75f + 0.25f * (float) Math.sin(game.time() * 2.4f) : 0.8f;
			String key = game.input().key(Button.QUESTS);
			int x = g.width() - 6 - f.width(newsLabel());
			f.outline(g, newsLabel(), x, g.height() - 23, Mth.withAlpha(fresh ? Colors.GOLD_LIGHT : Colors.TEXT, glow), 0xB0120D1C);
			ui.keycap(g, x - 3 - ui.keycapWidth(key), g.height() - 24, key);
		}
		String version = "v" + VERSION;
		f.outline(g, version, g.width() - 6 - f.width(version), g.height() - 12, Colors.TEXT_FAINT, 0xB0120D1C);
		if (age < OPENS) {
			ui.fade(g, 1 - age / OPENS);
		}
	}

	/** It comes up out of the dark, whether from Minecraft or from a story. */
	private static final float OPENS = 0.45f;

	private void drawSlot(Canvas g, int i, int[] r, boolean sel) {
		Font f = game.font();
		game.ui().panel(g, r[0], r[1], r[2], r[3], sel ? Ui.Style.SELECTED : Ui.Style.NORMAL);
		SaveStore.Loaded l = slots[i];
		String label = "Story " + (i + 1);
		switch (l.status()) {
			case EMPTY -> {
				f.shadow(g, label, r[0] + 10, r[1] + 5, Colors.TEXT_DIM);
				f.draw(g, "Empty. Start a new story here.", r[0] + 10, r[1] + 15, Colors.TEXT_FAINT);
			}
			case WRONG_ACCOUNT -> {
				f.shadow(g, label, r[0] + 10, r[1] + 5, Colors.TEXT_DIM);
				f.draw(g, "Belongs to another Minecraft account", r[0] + 10, r[1] + 15, Colors.RED_LIGHT);
			}
			case DAMAGED -> {
				f.shadow(g, label, r[0] + 10, r[1] + 5, Colors.TEXT_DIM);
				f.draw(g, "Damaged and no backup could be read", r[0] + 10, r[1] + 15, Colors.RED_LIGHT);
			}
			default -> {
				SaveGame s = l.save();
				String frame = sel ? "walkd" + ((int) (game.time() * 9) % Hero.WALK) : "idled0";
				Hero.paint(g, game, s.hero.look, frame, r[0] + 16, r[1] + 25, 1, s.retired ? 140 : 255, s.retired ? 1 : 0);
				String name = s.hero.name + (s.coop != null && !s.coop.partnerName.isEmpty() ? " & " + s.coop.partnerName : "");
				f.shadow(g, Hud.clip(f, name, r[2] - 70), r[0] + 30, r[1] + 5, sel ? Colors.GOLD_LIGHT : Colors.TEXT);
				String lvl = s.retired ? "at rest" : "Lv " + s.hero.level;
				f.draw(g, lvl, r[0] + r[2] - 8 - f.width(lvl), r[1] + 5, s.retired ? Colors.TEXT_DIM : Colors.GOLD_LIGHT);
				String line = s.retired ? "Their story is told" : Hud.clip(f, Chapters.name(s.world.chapter), r[2] - 90);
				f.draw(g, line, r[0] + 30, r[1] + 15, Colors.TEXT_DIM);
				String played = PauseScene.playTime(s.playSeconds);
				f.draw(g, played, r[0] + r[2] - 8 - f.width(played), r[1] + 15, Colors.TEXT_FAINT);
				if (l.status() == SaveStore.Status.RECOVERED) {
					g.sprite(game.atlas().get("ui.icon.mended"), r[0] + r[2] - 12, r[1] - 3, 1, Canvas.WHITE);
				}
			}
		}
	}

	/** The night sky shared by the title, the memorial and the credits. */
	static void drawSky(Canvas g, Game game, float time, float[] lx, float[] ly, float[] ls) {
		Sky.title(g, game.atlas(), time, lx, ly, ls);
	}
}
