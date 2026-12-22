package dev.softwarevault.lanternbound.game.scene;

import java.time.ZoneId;
import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.content.Hats;
import dev.softwarevault.lanternbound.game.content.Mayors;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.util.Mth;

/**
 * Hats, at Milliner Toque's stall or on the stand at home. Everything can be tried on in the
 * mirror for free; the stall sells, the stand only has what is already yours.
 */
public final class HatScene extends Scene {
	private static final int ROW = 15;
	private static final int LIST_W = 178;

	private final boolean stall;
	private List<Hats.Hat> hats;
	/** 0 is going bareheaded, the hats follow. */
	private int index;
	private int scroll;
	private String message = "";
	private float messageTime;

	public HatScene(Game game, boolean stall) {
		super(game);
		this.stall = stall;
		fill();
		for (int i = 0; i < hats.size(); i++) {
			if (hats.get(i).id().equals(look().hat)) {
				index = i + 1;
			}
		}
		if (index == 0 && !hats.isEmpty()) {
			index = 1;
		}
	}

	private SaveGame.Look look() {
		return game.save().hero.look;
	}

	private void fill() {
		SaveGame s = game.save();
		hats = stall ? Hats.onSale(s, game.now(), ZoneId.systemDefault())
				: Hats.all().stream().filter(h -> Hats.owned(s, h.id())).toList();
	}

	@Override
	public void enter() {
		game.audio().play(stall ? "shop_bell" : "hat", 0.5f, 1f);
	}

	private Hats.Hat picked() {
		return index == 0 ? null : hats.get(index - 1);
	}

	private int price(Hats.Hat h) {
		return Mayors.price(game.core.perk(), h.price());
	}

	private int[] rect() {
		int w = Math.min(344, game.viewWidth() - 12);
		int h = Math.min(202, game.viewHeight() - 12);
		return new int[] {(game.viewWidth() - w) / 2, (game.viewHeight() - h) / 2, w, h};
	}

	private int rows() {
		return Math.max(4, (rect()[3] - 48) / ROW);
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		messageTime -= dt;
		Input in = game.input();
		if (in.pressed(Button.BACK)) {
			game.audio().play("back", 0.4f, 1f);
			close();
			return;
		}
		int n = hats.size() + 1;
		int before = index;
		if (in.repeat(Button.UP)) {
			index = (index + n - 1) % n;
		} else if (in.repeat(Button.DOWN)) {
			index = (index + 1) % n;
		}
		int[] r = rect();
		boolean hit = false;
		for (int i = 0; i < rows() && scroll + i < n; i++) {
			if (in.hover(r[0] + 8, r[1] + 26 + i * ROW, LIST_W, ROW)) {
				index = scroll + i;
				hit = true;
			}
		}
		if (index != before) {
			game.audio().play("tick", 0.3f, 1.1f);
		}
		scroll = Mth.clamp(scroll, Math.max(0, index - rows() + 1), index);
		if (age > 0.12f && (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.clicked() && hit)) {
			choose();
		}
	}

	private void choose() {
		SaveGame s = game.save();
		Hats.Hat h = picked();
		if (h == null) {
			if (look().hat.isEmpty()) {
				say("Your head is as bare as can be.");
				return;
			}
			look().hat = "";
			game.audio().play("hat", 0.5f, 0.9f);
			say("Hat off.");
		} else if (Hats.owned(s, h.id())) {
			boolean on = !look().hat.equals(h.id());
			look().hat = on ? h.id() : "";
			game.audio().play("hat", 0.6f, on ? 1f : 0.9f);
			say(on ? "It suits you." : "Hat off.");
		} else {
			int price = price(h);
			if (s.hero.glimmers < price) {
				game.audio().play("deny", 0.4f, 1f);
				say("Not enough glimmers.");
				return;
			}
			s.hero.glimmers -= price;
			s.world.flags.add(h.flag());
			look().hat = h.id();
			game.audio().play("buy", 0.6f, 1f);
			game.audio().play("hat", 0.5f, 1.05f);
			say("Yours! And already on.");
		}
		game.core.markDirty();
	}

	private void say(String text) {
		message = text;
		messageTime = 2f;
	}

	@Override
	public void render(Canvas g, float alpha) {
		Ui ui = game.ui();
		Font f = game.font();
		SaveGame s = game.save();
		int[] r = rect();
		g.rect(0, 0, g.width(), g.height(), 0x88080612);
		ui.panel(g, r[0], r[1], r[2], r[3], Ui.Style.NORMAL);
		f.shadow(g, stall ? "Toque's Hats" : "The hat stand", r[0] + 10, r[1] + 9, Colors.GOLD_LIGHT);
		String money = s.hero.glimmers + " glimmers";
		f.draw(g, money, r[0] + r[2] - 10 - f.width(money), r[1] + 9, Colors.GOLD);
		int n = hats.size() + 1;
		for (int i = 0; i < rows() && scroll + i < n; i++) {
			int at = scroll + i;
			int y = r[1] + 26 + i * ROW;
			boolean sel = at == index;
			if (sel) {
				g.rect(r[0] + 8, y, LIST_W, ROW - 1, 0x40F6B93B);
			}
			if (at == 0) {
				f.shadow(g, "No hat", r[0] + 32, y + 4, sel ? Colors.GOLD_LIGHT : Colors.TEXT_DIM);
				if (look().hat.isEmpty()) {
					mark(g, r[0] + 4 + LIST_W, y + 4, "on", Colors.GREEN_LIGHT);
				}
				continue;
			}
			Hats.Hat h = hats.get(at - 1);
			var small = game.atlas().get("hat." + h.id() + ".d0");
			g.sprite(small, r[0] + 20 - small.w() / 2f, y + 7 - small.h() / 2f, 1, Canvas.WHITE);
			boolean mine = Hats.owned(s, h.id());
			boolean afford = mine || s.hero.glimmers >= price(h);
			f.shadow(g, Hud.clip(f, h.name(), 108), r[0] + 32, y + 4, sel ? Colors.GOLD_LIGHT : afford ? Colors.TEXT : Colors.TEXT_FAINT);
			if (look().hat.equals(h.id())) {
				mark(g, r[0] + 4 + LIST_W, y + 4, "on", Colors.GREEN_LIGHT);
			} else if (mine) {
				mark(g, r[0] + 4 + LIST_W, y + 4, "yours", Colors.TEXT_DIM);
			} else {
				mark(g, r[0] + 4 + LIST_W, y + 4, String.valueOf(price(h)), afford ? Colors.GOLD : Colors.RED_LIGHT);
			}
		}
		mirror(g, r);
		if (messageTime > 0) {
			f.centered(g, message, r[0] + 8 + LIST_W / 2f, r[1] + r[3] - 14, Mth.withAlpha(Colors.GOLD_LIGHT, Math.min(1, messageTime)));
		} else if (stall) {
			f.draw(g, "More on festival days", r[0] + 10, r[1] + r[3] - 14, Colors.TEXT_FAINT);
		}
	}

	private void mark(Canvas g, int right, int y, String text, int color) {
		Font f = game.font();
		f.draw(g, text, right - f.width(text), y, color);
	}

	/** The hero turning round in front of a tall mirror, wearing whatever is picked. */
	private void mirror(Canvas g, int[] r) {
		Font f = game.font();
		int x = r[0] + LIST_W + 18;
		int w = r[0] + r[2] - x - 10;
		int y = r[1] + 26;
		int cx = x + w / 2;
		int h = 96;
		g.rect(cx - 41, y, 82, h, 0xFF6B4612);
		g.rect(cx - 40, y + 1, 80, h - 2, 0xFFD19B2C);
		g.rect(cx - 38, y + 3, 76, h - 6, 0xFF8C5A10);
		g.rect(cx - 37, y + 4, 74, h - 8, 0xFF3C4668);
		for (int i = 0; i < 5; i++) {
			// two pale streaks, the way a mirror catches the light
			g.rect(cx - 33 + i * 3, y + 60 - i * 12, 3, 12, 0x18FFFFFF);
			g.rect(cx + 8 + i * 3, y + 78 - i * 12, 5, 12, 0x12FFFFFF);
		}
		g.rect(cx - 37, y + h - 18, 74, 14, 0xFF4E3A3A);
		g.rect(cx - 26, y + h - 14, 52, 7, 0xFF8E3A44);
		g.rect(cx - 24, y + h - 13, 48, 5, 0xFFB04A50);
		SaveGame.Look shown = new SaveGame.Look();
		shown.copy(look());
		Hats.Hat pick = picked();
		shown.hat = pick == null ? "" : pick.id();
		String turn = "drul".substring((int) (age / 1.6f) % 4, (int) (age / 1.6f) % 4 + 1);
		Hero.paint(g, game, shown, "idle" + turn + (int) (age / 0.55f) % 2, cx, y + h - 10, 3, 255, 0);
		y += h + 6;
		if (pick == null) {
			f.shadow(g, "No hat", x, y, Colors.GOLD_LIGHT);
			for (String l : f.wrap(hats.isEmpty() ? "Nothing on the stand yet. Milliner Toque sells hats in Lanternvale." : "Just you, and your hair.", w)) {
				y += 11;
				f.draw(g, l, x, y, Colors.TEXT_DIM);
			}
			return;
		}
		f.shadow(g, Hud.clip(f, pick.name(), w), x, y, Colors.GOLD_LIGHT);
		for (String l : f.wrap(pick.blurb(), w)) {
			y += 10;
			f.draw(g, l, x, y + 2, Colors.TEXT_DIM);
		}
		if (pick.festival() != null) {
			y += 12;
			f.draw(g, Hud.clip(f, pick.festival().title, w), x, y + 2, Colors.ORANGE);
		}
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
