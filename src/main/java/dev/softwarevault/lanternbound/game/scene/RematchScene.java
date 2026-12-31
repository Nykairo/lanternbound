package dev.softwarevault.lanternbound.game.scene;

import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.arena.BossArena;
import dev.softwarevault.lanternbound.game.content.Rematch;
import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.entity.Boss;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.world.Vignette;

/** The board behind the rematch bell: everyone beaten so far, the best times, and who to ring for. */
public final class RematchScene extends Scene {
	private static final int ROW = 15;
	private static final int LIST_W = 176;

	private final WorldScene world;
	private final List<BossDef> bosses;
	private final ListCursor cursor = new ListCursor();

	/** @param pick the boss to start the list at, or "" for the first */
	public RematchScene(Game game, WorldScene world, String pick) {
		super(game);
		this.world = world;
		this.bosses = Rematch.beaten(game.save());
		for (int i = 0; i < bosses.size(); i++) {
			if (bosses.get(i).id().equals(pick)) {
				cursor.pick(i, bosses.size(), rows());
			}
		}
	}

	@Override
	public void enter() {
		game.audio().play("page", 0.5f, 1f);
	}

	private int[] rect() {
		int w = Math.min(372, game.viewWidth() - 12);
		int h = Math.min(228, game.viewHeight() - 12);
		return new int[] {(game.viewWidth() - w) / 2, (game.viewHeight() - h) / 2, w, h};
	}

	private int rows() {
		return Math.max(4, (rect()[3] - 48) / ROW);
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		Input in = game.input();
		if (in.pressed(Button.BACK)) {
			game.audio().play("back", 0.4f, 1f);
			close();
			return;
		}
		if (bosses.isEmpty()) {
			if (age > 0.12f && (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.clicked())) {
				close();
			}
			return;
		}
		int[] r = rect();
		boolean hit = cursor.tick(game, bosses.size(), rows(), r[0] + 8, r[1] + 26, LIST_W, ROW);
		if (age > 0.12f && (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || hit)) {
			game.audio().play("bell_ring", 0.8f, 1f);
			close();
			world.startArena(BossArena.rematch(bosses.get(cursor.index).id()));
		}
	}

	@Override
	public void render(Canvas g, float alpha) {
		Ui ui = game.ui();
		Font f = game.font();
		SaveGame save = game.save();
		int[] r = rect();
		g.rect(0, 0, g.width(), g.height(), 0x88080612);
		ui.panel(g, r[0], r[1], r[2], r[3], Ui.Style.NORMAL);
		f.shadow(g, "Ring for a rematch", r[0] + 10, r[1] + 9, Colors.GOLD_LIGHT);
		int all = Bosses.all().size();
		String count = bosses.size() + " of " + all + " bosses beaten";
		f.draw(g, count, r[0] + r[2] - 10 - f.width(count), r[1] + 9, Colors.TEXT_DIM);
		if (bosses.isEmpty()) {
			int y = r[1] + 34;
			for (String l : f.wrap("Nobody to call back yet. Every boss you beat on the road gets a rope on this bell, and comes back as strong "
					+ "as you are. There's a clock running, and a board for the best times.", r[2] - 28)) {
				f.draw(g, l, r[0] + 14, y, Colors.TEXT_DIM);
				y += Font.LINE;
			}
			return;
		}
		for (int i = 0; i < rows() && cursor.scroll + i < bosses.size(); i++) {
			BossDef b = bosses.get(cursor.scroll + i);
			int y = r[1] + 26 + i * ROW;
			boolean sel = cursor.scroll + i == cursor.index;
			if (sel) {
				game.ui().chosen(g, r[0] + 8, y, LIST_W, ROW - 1);
			}
			long best = Rematch.best(save, b.id());
			g.sprite(game.atlas().get("ui.medal." + Rematch.medal(b, best)), r[0] + 11, y, 1, Canvas.WHITE);
			String t = best > 0 ? Rematch.time(best) : "";
			f.shadow(g, Hud.clip(f, b.name(), LIST_W - 28 - f.width(t)), r[0] + 28, y + 4, sel ? Colors.GOLD_LIGHT : Colors.TEXT);
			f.draw(g, t, r[0] + 4 + LIST_W - f.width(t), y + 4, Colors.TEXT_DIM);
		}
		card(g, r, bosses.get(cursor.index), save);
		String hint = game.input().key(Button.CONFIRM) + " to ring   " + game.input().key(Button.BACK) + " to leave";
		f.draw(g, hint, r[0] + r[2] - 10 - f.width(hint), r[1] + r[3] - 13, Colors.TEXT_FAINT);
	}

	/** Who is on the other end of the rope, what they bring, and the times to beat. */
	private void card(Canvas g, int[] r, BossDef b, SaveGame save) {
		Font f = game.font();
		int x = r[0] + LIST_W + 18;
		int w = r[0] + r[2] - x - 10;
		int y = r[1] + 26;
		int cx = x + w / 2;
		// as tall as the panel leaves room for; whoever is taller still loses the tips of their horns
		int tall = r[3] - 110;
		Sprite s = game.atlas().get("boss." + b.id() + "." + Boss.breathing(game.time()));
		float under = Math.min(Math.min(w / 2f - 8, s.w() * 0.36f), 28);
		int foot = y + tall - 6 - Math.round(under * 0.72f);
		RegionDef home = Regions.get(b.region());
		if (g.seen()) {
			g.picture(Vignette.of(home.set(), home.arenaFloor(), w, tall, foot - y), x, y, 0, 0, w, tall);
		}
		Boss.disc(g, cx, foot - 1, under, 0x60000000);
		Sprite shown = s.within(cx, foot, x + 1, y + 1, x + w - 1, y + tall - 1);
		if (shown != null) {
			g.draw(shown, cx, foot);
		}
		g.frame(x, y, w, tall, 0xFF3D2F57);
		y += tall + 5;
		f.shadow(g, Hud.clip(f, b.title(), w), x, y, Colors.GOLD_LIGHT);
		f.draw(g, Hud.clip(f, Regions.get(b.region()).name(), w), x, y + 11, Colors.TEAL);
		String lv = "Comes back at level " + Rematch.level(b, save.hero.level);
		f.draw(g, Hud.clip(f, lv, w), x, y + 22, Colors.TEXT_DIM);
		y += 36;
		int mw = w / 3;
		for (int m = Rematch.GOLD; m >= Rematch.BRONZE; m--) {
			int mx = x + (Rematch.GOLD - m) * mw;
			g.sprite(game.atlas().get("ui.medal." + m), mx, y - 4, 1, Canvas.WHITE);
			String t = Rematch.time(Rematch.target(b, m) * 1000L);
			f.draw(g, t.substring(0, t.length() - 2), mx + 16, y, Colors.TEXT);
		}
		y += 16;
		int left = Rematch.PAID - Rematch.today(save, game.day());
		String pay = left > 0 ? left + " more pay" + (left == 1 ? "s" : "") + " well today" : "Just for the medal today";
		f.draw(g, Hud.clip(f, pay, w), x, y, left > 0 ? Colors.GREEN_LIGHT : Colors.TEXT_FAINT);
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
